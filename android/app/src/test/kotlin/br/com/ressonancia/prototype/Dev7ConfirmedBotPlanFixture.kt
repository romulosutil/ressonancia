package br.com.ressonancia.prototype

import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.bot.BotPolicies
import br.com.ressonancia.core.model.CombatPhase
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.persistence.SaveSnapshot
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import org.junit.Assert.*
import java.io.File

/**
 * 0.6.0 Etapa 8, Passo 3 (regra de ouro 7): um save da dev.7 gravado no meio do turno, com o plano do humano e o plano do bot
 * (`bridge-7-elo-janela`, o [BotPlanner] da dev.7) já confirmados e sem resultado. A dev.8 resolve esse plano como está, sem replanejar
 * com a política nova: os eventos são os da resolução dos planos gravados, a telemetria guarda a versão antiga e o relatório não ganha
 * rastro de decisão. O turno seguinte já é planejado pela política do solo ([BotPolicies.SOLO_DEFAULT]).
 */
internal object Dev7ConfirmedBotPlanFixture {
    const val DEV7_POLICY = "bridge-7-elo-janela"

    /** [draft] (plano do humano ainda em rascunho) regravado como a dev.7 o deixaria no meio do turno: os dois planos confirmados. */
    fun saveConfirmedMidTurn(repo: SaveRepository, draft: SaveSnapshot, botHero: HeroId): SaveSnapshot {
        val combat = draft.adventure.activeCombat!!
        val human = botHero.partner()
        val withHuman = combat.updatePlan(human) { it.copy(isConfirmed = true) }
        // O que a dev.7 fazia em confirmActiveHeroPlan: o BotPlanner com a visão pública do humano.
        val dev7Plan = BotPlanner.plan(withHuman, botHero, withHuman.publicPartnerStateFor(botHero))
        assertEquals(DEV7_POLICY, dev7Plan.botPolicyVersion)
        assertTrue(dev7Plan.isConfirmed)
        val saved = draft.copy(
            adventure = draft.adventure.copy(activeCombat = withHuman.updatePlan(botHero) { dev7Plan }),
            pendingAnimationResult = null
        )
        assertTrue(repo.saveAtomic(saved).isSuccess)
        return saved
    }

    /** Abre [dir] na dev.8: o plano confirmado resolve igual e uma vez só; depois, o próximo turno usa a política nova. */
    fun assertResolvesAsSavedThenPlansWithTheSoloPolicy(dir: File, saved: SaveSnapshot, botHero: HeroId) {
        val s = saved.adventure.activeCombat!!
        val expected = GameEngine.resolveTurn(s, s.planRhen, s.planIlsa, autoDiscardExcessForHeroes = setOf(botHero))
        val restored = RessonanciaViewModel(SaveRepository(dir))
        val result = restored.uiState.value.activeTurnResolutionModal!!
        assertEquals("o plano da dev.7 não é replanejado", s.planFor(botHero), result.presentationStartState!!.planFor(botHero))
        assertEquals(expected.events, result.events)
        val report = restored.uiState.value.playtestReport!!
        assertEquals(DEV7_POLICY, report.naturalAttempts.flatMap { it.heroTurnLogs }.single { it.heroId == botHero }.botPolicyVersion)
        assertTrue("sem replanejamento, sem rastro de decisão", report.botDecisions.isEmpty())
        assertEquals(report, RessonanciaViewModel(SaveRepository(dir)).uiState.value.playtestReport)
        restored.confirmActiveHeroPlan()
        assertEquals("confirmar de novo não resolve outra vez", report, restored.uiState.value.playtestReport)

        // O turno seguinte: o bot planeja com a política do solo, que grava a versão nova.
        restored.dismissTurnResolutionModal()
        while (restored.uiState.value.activeCombat!!.phase == CombatPhase.AWAITING_EXCESS_DISCARD) {
            val combat = restored.uiState.value.activeCombat!!
            restored.chooseMandatoryExcessDiscard(combat.hero(combat.pendingExcessDiscardHero!!).hand.last().primaryPhysicalId)
        }
        val next = restored.uiState.value.activeCombat!!
        if (next.phase != CombatPhase.PLANNING) return
        val human = botHero.partner()
        if (next.hero(human).isFallen) restored.passTurnWhenHumanFallenInSolo() else restored.confirmActiveHeroPlan()
        val logs = restored.uiState.value.playtestReport!!.naturalAttempts.flatMap { it.heroTurnLogs }.filter { it.heroId == botHero }
        assertEquals(listOf(DEV7_POLICY, BotPolicies.SOLO_DEFAULT.version), logs.map { it.botPolicyVersion })
    }
}

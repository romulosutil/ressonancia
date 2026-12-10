package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.6.0 Etapa 8 (B8.4, regra de ouro 2): o ponto de leitura. [GameEngine.simulateBotTurnEndUntilDetonation] faz a fase dos inimigos e a
 * detonação dos golpes adiados e para: não revela a intenção seguinte nem compra (não chama a transição de turno). Em todos os estados de
 * decisão do `behavior-bot-utility` e de lutas J.2 (com o plano do próprio bot aplicado antes), o `rng` da cópia sai igual ao de entrada,
 * assim como o turno, os montes e as intenções anunciadas; os bônus do turno ainda estão lá (o ponto de leitura é antes das expirações).
 */
class UtilityReadPointTest {
    @Test
    fun readPointNeverTouchesTheRngNorTheNextTurn() {
        val states = utilityAdventureStates(BotUtilityDigestGoldenTest.BOT_SEEDS_DEFAULT.toLong()) + volteriaUtilityStates(20)
        var checked = 0
        var detonations = 0
        for (s in states) for (bot in HeroId.entries) {
            if (s.hero(bot).isFallen) continue
            val config = RulesetCatalogue.configFor(s)
            val plan = UtilityBotPlanner.plan(s, bot, config = config)
            val afterOwn = GameEngine.stateBeforePaidSlot(s, plan, plan.paidActions.size, config)
            val end = GameEngine.simulateBotTurnEndUntilDetonation(afterOwn, config)
            assertEquals("rng", s.rng, end.state.rng)
            assertEquals("turno", s.turnNumber, end.state.turnNumber)
            for (h in HeroId.entries) {
                assertEquals("monte de ${h.name}", afterOwn.hero(h).drawPile, end.state.hero(h).drawPile)
                assertEquals("descarte de ${h.name}", afterOwn.hero(h).discardPile, end.state.hero(h).discardPile)
            }
            assertEquals("intenções", afterOwn.enemies.map { it.currentIntention }, end.state.enemies.map { it.currentIntention })
            assertTrue("nenhum evento da transição de turno", end.events.none { it is CombatDomainEvent.TurnStarted || it is CombatDomainEvent.CardDrawn })
            assertTrue("marcas detonadas ou perdidas", end.state.enemies.all { it.delayedStrikes.isEmpty() } || end.state.phase != CombatPhase.PLANNING)
            if (end.events.any { it is CombatDomainEvent.DelayedStrikeDetonated }) detonations++
            checked++
        }
        println("READPOINT $checked estados conferidos; $detonations com detonação")
        assertTrue(checked > 300)
    }

    @Test
    fun turnBonusesAreStillThereAtTheReadingPoint() {
        val scene = UtilityScene()
        val fornalha = scene.stack(HeroId.RHEN, CardAbilityId.FORNALHA_AZUL, CardRank.BRONZE)
        val corte = scene.stack(HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardRank.BRONZE)
        val state = scene.state(
            rhenHand = listOf(fornalha, corte),
            ilsaHand = listOf(scene.stack(HeroId.ILSA, CardAbilityId.VEU_ESPELHADO, CardRank.BRONZE)),
            foes = listOf(UtilityScene.Foe(EnemyKind.SENTINELA_LASCA, hp = 60, intention = scene.hit(HeroId.RHEN, 8)))
        )
        val played = GameEngine.simulateOwnActionWithEventsForBot(state, HeroId.RHEN, "1",
            PlannedAction(ActionVerb.PLAY, fornalha.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.RHEN)), scene.config)
        val end = GameEngine.simulateBotTurnEndUntilDetonation(played.state, scene.config)
        assertTrue("o bônus próprio da Fornalha ainda está pendente no ponto de leitura", (end.state.selfNextAttackBonusFixed[HeroId.RHEN] ?: 0) > 0)
        assertTrue("a Postura ainda está ativa", end.state.rhen.postureDamageReductionPct > 0)
        val attacked = GameEngine.simulateOwnActionWithEventsForBot(state, HeroId.RHEN, "1",
            PlannedAction(ActionVerb.PLAY, corte.primaryPhysicalId, ActionTarget.EnemyTarget(state.enemies.first().instanceId)), scene.config)
        assertTrue("os eventos de jogo do passo vêm com ele", attacked.events.any { it is CombatDomainEvent.DamageDealtToEnemy })
    }
}

package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.collection.EntitlementSource
import br.com.ressonancia.core.collection.EntitlementStore
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.EnemyIntention
import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.core.replay.TelemetryRecorder
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.shop.CardGrant
import br.com.ressonancia.core.shop.Grant
import br.com.ressonancia.prototype.R
import br.com.ressonancia.prototype.ui.diorama.DioramaSceneComposer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * Regressões JVM de limpeza P31 (restos D4 em texto de release) e invariantes do P37 (chave estável do diorama).
 */
class P31AndP37RegressionTest {
    @Test
    fun homeResumeSummaryHidesTechnicalAttemptIds() {
        val legacy = homeResumeSummaryPt("Nova tentativa (attempt_2) com Vida cheia.")
        assertFalse(legacy.contains("attempt_"))
        assertFalse(legacy.contains("Vida cheia"))
        assertEquals("Combate em andamento (tentativa 2).", legacy)

        val inline = homeResumeSummaryPt("Ruínas (attempt_3)")
        assertFalse(inline.contains("attempt_"))
        assertEquals("Ruínas (tentativa 3)", inline)
    }

    @Test
    fun techniquesCollectionNoteHidesInternalDevTerms() {
        val note = techniquesCollectionNotePt()
        assertFalse(note.contains("paridade", ignoreCase = true))
        assertFalse(note.contains("5.0-J.4"))
    }

    @Test
    fun testLoanCardSourceHidesDebugWordingInRelease() {
        val store = object : EntitlementStore {
            override fun sourceOf(grant: Grant): EntitlementSource? =
                if (grant == CardGrant(CardAbilityId.CORTE_DO_OGRO)) EntitlementSource.TEST_LOAN else null
            override fun ownedCards(hero: HeroId): Set<CardAbilityId> = emptySet()
        }
        val releaseText = cardSourceLinePt(store, CardAbilityId.CORTE_DO_OGRO, debugBuild = false)
        assertFalse(releaseText.orEmpty().contains("só para teste", ignoreCase = true))
        assertEquals("Emprestada nesta versão", releaseText)
        assertEquals("Emprestada só para teste", cardSourceLinePt(store, CardAbilityId.CORTE_DO_OGRO, debugBuild = true))
    }

    @Test
    fun localDuoReportSummaryDoesNotClaimSoloHumanHero() {
        val report = PlaytestReport(
            appVersion = "0.7.0-beta.20",
            rulesetVersion = "5.0-J.4",
            contentVersion = "0.7.0",
            sessionId = "s1",
            adventureId = "a1",
            adventureSeed = 42L,
            mode = GameMode.LOCAL_DUO,
            humanHero = HeroId.RHEN,
            chosenRoute = null,
            chosenCampfire = null,
            naturalAttempts = emptyList(),
            referenceScenarioAttempts = emptyList()
        )
        val md = TelemetryRecorder.exportReportAsMarkdownSummary(report)
        assertFalse(md.contains("Herói humano no solo"))
        assertFalse(md.contains("attempt_"))
    }

    @Test
    fun dioramaPlanRemainsIdenticalWhenEnemyHpGuardOrStatusesChange() {
        val initial = GameEngine.setupCombat(
            combatId = "ruins_p37_stability",
            attemptId = "attempt_1",
            seed = 20261019L,
            enemiesToSpawn = listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO)
        )
        val mutatedEnemies = initial.enemies.mapIndexed { idx, enemy ->
            enemy.copy(
                hp = (enemy.hp - 15).coerceAtLeast(0),
                guard = enemy.guard + idx * 4,
                scorchStacks = idx + 1,
                isControlledThisTurn = true,
                currentIntention = EnemyIntention(
                    intentionId = enemy.currentIntention.intentionId,
                    titlePt = enemy.currentIntention.titlePt,
                    isCancelled = idx == 0
                )
            )
        }
        val planBefore = DioramaSceneComposer.planFor(R.drawable.bg_rastros_combat, initial.enemies, initial.combatId)
        val planAfter = DioramaSceneComposer.planFor(R.drawable.bg_rastros_combat, mutatedEnemies, initial.combatId)
        assertEquals(planBefore, planAfter)
    }
}

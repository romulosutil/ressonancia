package br.com.ressonancia.prototype.ui

import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.model.*
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class ImpactoInteractionTest {
    @get:Rule val compose = createComposeRule()
    @Test fun tappingSecondEnemyChoosesPrimaryAndConfirmedWaveSurvivesPendingPlaybackReload() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val repo = SaveRepository(File(ctx.cacheDir,"impacto-ui-${System.nanoTime()}").apply { mkdirs() })
        val vm = RessonanciaViewModel(repo)
        vm.startReferenceScenario("IMPACTO_GOLD", GameMode.LOCAL_DUO, HeroId.RHEN)
        vm.unlockDuoCombatPassScreen()
        vm.confirmActiveHeroPlan()
        vm.unlockDuoCombatPassScreen()
        compose.setContent { val state by vm.uiState.collectAsState(); RessonanciaTheme { CombatScreen(state,vm) } }
        val before = vm.uiState.value.activeCombat!!
        val impact = before.rhen.hand.first()
        compose.onNodeWithTag("card-art:IMPACTO_ALVORECER",useUnmergedTree=true).assertExists()
        compose.onNodeWithTag("hand-card:${impact.primaryPhysicalId}").performTouchInput { click(Offset(8f,height*.5f)) }
        compose.onNodeWithTag("enemy-sprite:${before.enemies.last().instanceId}").performClick()
        compose.runOnIdle {
            assertEquals(before.enemies,vm.uiState.value.activeCombat!!.enemies)
            assertEquals(before.rng,vm.uiState.value.activeCombat!!.rng)
            assertEquals(ActionTarget.EnemyTarget(before.enemies.last().instanceId),vm.uiState.value.activeCombat!!.planRhen.paidActions.first().target)
        }
        capture("planned-second-target")
        // Pausa o avanço automático do relógio para validar a persistência e idempotência antes da passagem automática ao turno 2.
        compose.mainClock.autoAdvance = false
        compose.runOnIdle { vm.confirmActiveHeroPlan() }
        compose.mainClock.advanceTimeByFrame()
        val result = vm.uiState.value.activeTurnResolutionModal!!
        val hits = result.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().filter { it.sourceLabelPt.startsWith("Impacto") }
        assertEquals(listOf(26,10),hits.map { it.receivedDamage })
        assertEquals(before.enemies.last().instanceId,hits.first().targetEnemyId)
        assertEquals(result,RessonanciaViewModel(repo).uiState.value.activeTurnResolutionModal)
        compose.runOnIdle { vm.confirmActiveHeroPlan() }
        assertEquals(result,vm.uiState.value.activeTurnResolutionModal)
        compose.mainClock.advanceTimeBy(120)
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        try {
            val folder = File(ctx.getExternalFilesDir(null),"impacto-evidence").apply { mkdirs() }
            File(folder,"confirmed-playback.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) }
        } finally { bitmap.recycle() }
    }
    @Test fun trainingMenuReadsCatalogueAndLaunchesEachRankAsAnExplicitExperiment() {
        val launched = mutableListOf<String>()
        compose.setContent { RessonanciaTheme {
            ReferenceScenariosScreen(onLaunchScenario = { code,mode,hero ->
                assertEquals(GameMode.SOLO_BOT,mode)
                assertEquals(HeroId.RHEN,hero)
                launched.add(code)
            }, onBack = {})
        } }
        for (rank in CardRank.entries) {
            val effect = br.com.ressonancia.core.content.RulesetCatalogue.cardDefinition(CardAbilityId.IMPACTO_ALVORECER, br.com.ressonancia.core.content.RulesetCatalogue.defaultRuleset).spec(rank).effectTextPt
            compose.onNodeWithText(effect,substring=true).performScrollTo().assertIsDisplayed()
            compose.onNodeWithTag("reference-scenario:IMPACTO_${rank.name}").performScrollTo().performClick()
        }
        assertEquals(listOf("IMPACTO_BRONZE","IMPACTO_SILVER","IMPACTO_GOLD"),launched)
        capture("training-menu")
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val folder = File(ctx.getExternalFilesDir(null),"impacto-evidence").apply { mkdirs() }
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        try { File(folder,"$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) } }
        finally { bitmap.recycle() }
    }
}

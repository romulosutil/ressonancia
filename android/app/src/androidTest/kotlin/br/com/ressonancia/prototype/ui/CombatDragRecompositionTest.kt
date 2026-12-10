package br.com.ressonancia.prototype.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

class CombatDragRecompositionTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun draggingAcross20StepsPreservesOverlayTagAndCleanRelease() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val saveDir = File(context.cacheDir, "drag-recomp-${System.nanoTime()}").apply { mkdirs() }
        val vm = RessonanciaViewModel(SaveRepository(saveDir))
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 20261020L)
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        val before = vm.uiState.value.activeCombat!!
        val heroId = vm.uiState.value.activeHumanPlannerHero()
        val cardId = before.hero(heroId).hand.first().primaryPhysicalId
        val planBefore = before.planFor(heroId)

        compose.setContent { CombatScreen(vm.uiState.value, vm) }

        compose.onNodeWithTag("combat-hand").assertIsDisplayed()
        compose.onNodeWithTag("plan-controls").assertIsDisplayed()

        compose.onNodeWithTag("hand-card:$cardId").performTouchInput {
            down(center)
            // Move past touch slop and across 20 coordinates outside valid drop zones.
            for (step in 1..20) {
                moveBy(Offset(-12f, -2f), delayMillis = 16L)
            }
            up()
        }
        compose.waitForIdle()

        assertEquals(planBefore, vm.uiState.value.activeCombat!!.planFor(heroId))
    }
}

package br.com.ressonancia.prototype.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.prototype.persistence.SaveRepository
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

class CombatTouchInteractionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun cancelledDropDoesNotChangePlanOrRng() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val saveDir = File(context.cacheDir, "drag-test-${System.nanoTime()}").apply { mkdirs() }
        val vm = RessonanciaViewModel(SaveRepository(saveDir))
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 20261020L)
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        val before = vm.uiState.value.activeCombat!!
        val heroId = vm.uiState.value.activeHumanPlannerHero()
        val cardId = before.hero(heroId).hand.first().primaryPhysicalId
        val planBefore = before.planFor(heroId)
        val rngBefore = before.rng
        compose.setContent { CombatScreen(vm.uiState.value, vm) }

        // End outside hand, enemy, ally and plan targets; the visual gesture is reversible.
        compose.onNodeWithTag("hand-card:$cardId").performTouchInput {
            swipe(start = center, end = center + Offset(-400f, 0f), durationMillis = 500)
        }
        assertEquals(planBefore, vm.uiState.value.activeCombat!!.planFor(heroId))
        assertEquals(rngBefore, vm.uiState.value.activeCombat!!.rng)
    }
}

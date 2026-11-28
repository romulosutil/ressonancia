package br.com.ressonancia.prototype.ui

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class DirectTargetInteractionTest {
    @get:Rule val compose = createComposeRule()

    private fun game(scenario: String = "VISUAL_COMBAT", hero: HeroId = HeroId.RHEN): RessonanciaViewModel {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val vm = RessonanciaViewModel(SaveRepository(File(context.cacheDir, "direct-ui-${System.nanoTime()}").apply { mkdirs() }))
        vm.startReferenceScenario(scenario, GameMode.SOLO_BOT, hero)
        compose.setContent {
            val state by vm.uiState.collectAsState()
            RessonanciaTheme { CombatScreen(state, vm) }
        }
        return vm
    }

    private fun select(id: String) {
        compose.onNodeWithTag("hand-card:$id").performTouchInput { click(Offset(8f, height * .5f)) }
    }

    private fun capture(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val directory = File(instrumentation.targetContext.getExternalFilesDir(null), "design-evidence").apply { mkdirs() }
        compose.onNodeWithTag("combat-hand").assertIsDisplayed()
        // Match the window-level capture used by reader/tip tests. Compose's
        // forced redraw can time out on the software emulator with large fonts.
        compose.waitForIdle()
        instrumentation.waitForIdleSync()
        Thread.sleep(700)
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        try {
            File(directory, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        } finally { bitmap.recycle() }
    }

    @Test fun directTargetAfterPostureKeepsMergedPhysicalAttackAndDoesNotApplyDamage() {
        val vm = game()
        val before = vm.uiState.value.activeCombat!!
        compose.onNodeWithTag("drop-slot:0").assertDoesNotExist()
        capture("rhen-hand")
        val posture = before.rhen.hand.first { it.abilityId == CardAbilityId.POSTURA_LEAO }
        select(posture.primaryPhysicalId)
        compose.onNodeWithTag("enemy-target-chip:${before.enemies.single().instanceId}").assertDoesNotExist()
        capture("alvo-rhen")
        compose.onNodeWithTag("battle-hero:RHEN").performClick()
        val current = vm.uiState.value.activeCombat!!
        val attack = GameEngine.preview(current, current.planRhen).simulatedHandAfterPlan.first { it.cardType == CardType.ATTACK }
        assertEquals(CardRank.SILVER, attack.rank)
        select(attack.primaryPhysicalId)
        compose.onNodeWithTag("enemy-target-chip:${before.enemies.single().instanceId}").assertIsDisplayed()
        capture("alvo-no-piso")
        compose.onNodeWithTag("enemy-sprite:${before.enemies.single().instanceId}").performClick()
        compose.onNodeWithTag("queued-action:1").assertIsDisplayed()
        compose.runOnIdle {
            val after = vm.uiState.value.activeCombat!!
            assertEquals(posture.primaryPhysicalId, after.planRhen.paidActions[0].originPhysicalCardId)
            assertEquals(attack.primaryPhysicalId, after.planRhen.paidActions[1].originPhysicalCardId)
            assertEquals(before.enemies, after.enemies)
            assertEquals(before.rng, after.rng)
        }
        capture("two-actions")
        compose.onNodeWithTag("queued-action:1").performClick()
        compose.onNodeWithTag("hand-card:${attack.primaryPhysicalId}").assertIsDisplayed()
        compose.runOnIdle { assertEquals(ActionVerb.PASS, vm.uiState.value.activeCombat!!.planRhen.normalizedPaidActions()[1].verb) }
    }

    @Test fun selectingAnotherCardThenDraggingUsesFreshTargetWithoutReservingASlot() {
        val vm = game("BRIDGE_PROMOTION")
        val before = vm.uiState.value.activeCombat!!
        select(before.rhen.hand.first().primaryPhysicalId)
        val attack = before.rhen.hand.first { it.abilityId == CardAbilityId.INVESTIDA_RUBRA }
        val targetId = before.enemies.last().instanceId
        val target = compose.onNodeWithTag("enemy-sprite:$targetId").fetchSemanticsNode().boundsInRoot
        val source = compose.onNodeWithTag("hand-card:${attack.primaryPhysicalId}").fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("hand-card:${attack.primaryPhysicalId}").performTouchInput {
            swipe(Offset(8f, height * .5f), target.center - source.topLeft, 600)
        }
        compose.runOnIdle {
            val after = vm.uiState.value.activeCombat!!
            assertEquals(attack.primaryPhysicalId, after.planRhen.paidActions.first().originPhysicalCardId)
            assertEquals(ActionTarget.EnemyTarget(targetId), after.planRhen.paidActions.first().target)
            assertEquals(before.enemies, after.enemies)
            assertEquals(before.rng, after.rng)
        }
    }

    @Test fun freeMoveFirstExplainsItsPurposeAndNeverUsesAPaidAction() {
        val vm = game()
        val before = vm.uiState.value.activeCombat!!
        compose.onNodeWithTag("combat-menu").performClick()
        compose.onNodeWithTag("combat-menu-move").performClick()
        compose.onNodeWithText("Mover grátis · escolha uma carta").assertIsDisplayed()
        val id = before.rhen.hand[2].primaryPhysicalId
        select(id)
        compose.onNodeWithTag("hand-insert:1").performClick()
        compose.runOnIdle {
            val after = vm.uiState.value.activeCombat!!
            assertEquals(id, after.planRhen.freeMove?.originPhysicalCardId)
            assertTrue(after.planRhen.normalizedPaidActions().all { it.verb == ActionVerb.PASS })
            assertEquals(before.enemies, after.enemies)
            assertEquals(before.rng, after.rng)
        }
    }

    @Test fun ilsaInspirationOnPartnerOpensReaderAndPreservesFirstDefense() {
        val vm = game("BRIDGE_PROMOTION", HeroId.ILSA)
        val before = vm.uiState.value.activeCombat!!
        capture("ilsa-hand")
        val veil = before.ilsa.hand.first { it.abilityId == CardAbilityId.VEU_ESPELHADO }
        select(veil.primaryPhysicalId)
        compose.onNodeWithTag("battle-hero:ILSA").performClick()
        val current = vm.uiState.value.activeCombat!!
        val elo = GameEngine.preview(current, current.planIlsa).simulatedHandAfterPlan.first { it.abilityId == CardAbilityId.ELO_INSPIRACAO }
        select(elo.primaryPhysicalId)
        capture("alvo-parceiro")
        compose.onNodeWithTag("battle-hero:RHEN").performClick()
        compose.onNodeWithText("Escolher para este turno").performScrollTo().performClick()
        compose.runOnIdle {
            val after = vm.uiState.value.activeCombat!!
            assertEquals(veil.primaryPhysicalId, after.planIlsa.paidActions[0].originPhysicalCardId)
            assertEquals(elo.primaryPhysicalId, after.planIlsa.paidActions[1].originPhysicalCardId)
            assertTrue(after.planIlsa.paidActions[1].target is ActionTarget.PromotionTargets)
            assertEquals(before.enemies, after.enemies)
        }
    }
}

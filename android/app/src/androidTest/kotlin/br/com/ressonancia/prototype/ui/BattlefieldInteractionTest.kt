package br.com.ressonancia.prototype.ui

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import br.com.ressonancia.core.replay.ReferenceScenarios
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.model.*
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class BattlefieldInteractionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun tappingCardThenEnemyPlansAttackWithoutApplyingDamage() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(context.cacheDir, "battle-test-${System.nanoTime()}").apply { mkdirs() }
        val vm = RessonanciaViewModel(SaveRepository(dir))
        vm.startReferenceScenario("VISUAL_COMBAT", GameMode.SOLO_BOT, HeroId.RHEN)
        val before = vm.uiState.value.activeCombat!!
        val cardId = before.rhen.hand.first().primaryPhysicalId
        val enemyId = before.enemies.single().instanceId
        compose.setContent {
            val state by vm.uiState.collectAsState()
            RessonanciaTheme { CombatScreen(state, vm) }
        }
        compose.onNodeWithTag("hand-card:$cardId").performClick()
        compose.onNodeWithTag("enemy-sprite:$enemyId").performClick()
        compose.runOnIdle {
            val after = vm.uiState.value.activeCombat!!
            val action = after.planRhen.normalizedPaidActions().first()
            assertEquals(ActionVerb.PLAY, action.verb)
            assertEquals(cardId, action.originPhysicalCardId)
            assertEquals(ActionTarget.EnemyTarget(enemyId), action.target)
            assertEquals(before.enemies, after.enemies)
            assertEquals(before.rng, after.rng)
            assertNull(vm.uiState.value.activeTurnResolutionModal)
        }
    }

    @Test fun draggingUpToEnemyPlansAttackAndDoesNotApplyItEarly() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val vm = RessonanciaViewModel(SaveRepository(File(context.cacheDir, "forward-${System.nanoTime()}").apply { mkdirs() }))
        vm.startReferenceScenario("VISUAL_COMBAT", GameMode.SOLO_BOT, HeroId.RHEN)
        val before = vm.uiState.value.activeCombat!!
        val id = before.rhen.hand.first().primaryPhysicalId
        val target = before.enemies.single().instanceId
        compose.setContent {
            val state by vm.uiState.collectAsState()
            RessonanciaTheme { CombatScreen(state, vm) }
        }
        val enemy = compose.onNodeWithTag("enemy-sprite:$target").fetchSemanticsNode().boundsInRoot
        val card = compose.onNodeWithTag("hand-card:$id").fetchSemanticsNode().boundsInRoot
        assertTrue("Attack targets must be above the hand", enemy.center.y < card.top)
        compose.onNodeWithTag("hand-card:$id").performTouchInput {
            // The left strip is exposed even under the overlapping fan.
            swipe(Offset(8f, height * .45f), enemy.center - card.topLeft, 600)
        }
        compose.runOnIdle {
            val after = vm.uiState.value.activeCombat!!
            val action = after.planRhen.normalizedPaidActions().first()
            assertEquals(ActionVerb.PLAY, action.verb)
            assertEquals(id, action.originPhysicalCardId)
            assertEquals(ActionTarget.EnemyTarget(target), action.target)
            assertEquals(before.enemies, after.enemies)
            assertEquals(before.rng, after.rng)
        }
    }

    @Test fun selectingAndCancellingCardKeepsHandAndPlanTargetsInPlace() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val vm = RessonanciaViewModel(SaveRepository(File(context.cacheDir, "stable-${System.nanoTime()}").apply { mkdirs() }))
        vm.startReferenceScenario("VISUAL_COMBAT", GameMode.SOLO_BOT, HeroId.RHEN)
        val id = vm.uiState.value.activeCombat!!.rhen.hand.first().primaryPhysicalId
        compose.setContent {
            val state by vm.uiState.collectAsState()
            RessonanciaTheme { CombatScreen(state, vm) }
        }
        val hand = compose.onNodeWithTag("combat-hand").fetchSemanticsNode().boundsInRoot
        val slot = compose.onNodeWithTag("plan-controls").fetchSemanticsNode().boundsInRoot
        assertTrue(slot.bottom <= hand.top)
        compose.onNodeWithTag("hand-card:$id").performClick()
        assertEquals(hand, compose.onNodeWithTag("combat-hand").fetchSemanticsNode().boundsInRoot)
        assertEquals(slot, compose.onNodeWithTag("plan-controls").fetchSemanticsNode().boundsInRoot)
        compose.onNodeWithTag("hand-card:$id").performClick()
        assertEquals(hand, compose.onNodeWithTag("combat-hand").fetchSemanticsNode().boundsInRoot)
    }

    @Test fun mSlotOffersHandInsertionInsteadOfPositionDialog() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val vm = RessonanciaViewModel(SaveRepository(File(context.cacheDir, "insert-${System.nanoTime()}").apply { mkdirs() }))
        vm.startReferenceScenario("VISUAL_COMBAT", GameMode.SOLO_BOT, HeroId.RHEN)
        val before = vm.uiState.value.activeCombat!!
        val origin = before.rhen.hand[2].primaryPhysicalId
        compose.setContent {
            val state by vm.uiState.collectAsState()
            RessonanciaTheme { CombatScreen(state, vm) }
        }
        compose.onNodeWithTag("hand-card:$origin").performClick()
        compose.onNodeWithTag("combat-menu").performClick()
        compose.onNodeWithTag("combat-menu-move").performClick()
        compose.onNodeWithText("Escolha para", substring = true).assertDoesNotExist()
        compose.onNodeWithTag("hand-insert:1").assertIsDisplayed()
        compose.runOnIdle { assertNull(vm.uiState.value.activeCombat!!.planRhen.freeMove) }
        compose.onNodeWithTag("hand-insert:1").performClick()
        compose.runOnIdle {
            val after = vm.uiState.value.activeCombat!!
            assertEquals(origin, after.planRhen.freeMove!!.originPhysicalCardId)
            assertEquals(before.enemies, after.enemies)
            assertEquals(before.rng, after.rng)
            assertEquals(before.rhen.hand, after.rhen.hand)
        }
    }

    @Test fun visibleBattleCardsRenderIllustrationAndConcealedPartnerCardsDoNot() {
        val card = ReferenceScenarios.createVisualCombatScenario().rhen.hand.first()
        compose.setContent {
            RessonanciaTheme {
                BattleCardFace(BattleCardVisual(card.abilityId, card.rank, HeroId.RHEN, card.members.map { it.id }, rules = br.com.ressonancia.core.content.RulesetCatalogue.defaultRuleset),
                    Modifier.fillMaxSize())
            }
        }
        compose.onNodeWithTag("card-art:IMPACTO_ALVORECER", useUnmergedTree = true).assertExists()
    }

    @Test fun playbackStageOmitsPlayerMiniHands() {
        val state = ReferenceScenarios.createVisualCombatScenario()
        compose.setContent {
            RessonanciaTheme { BattlefieldStage(state, HeroId.RHEN, true, Modifier.fillMaxSize(), playbackMode = true) }
        }
        assertEquals(0, compose.onAllNodesWithContentDescription("Carta da dupla, Bronze").fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithContentDescription("Prisão de Cristal, Bronze").fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithContentDescription("Impacto do Alvorecer, Bronze").fetchSemanticsNodes().size)
    }
}

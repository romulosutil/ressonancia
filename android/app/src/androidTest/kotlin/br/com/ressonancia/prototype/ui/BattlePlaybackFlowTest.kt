package br.com.ressonancia.prototype.ui

import android.graphics.Bitmap
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.ReferenceScenarios
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class BattlePlaybackFlowTest {
    @get:Rule val compose = createComposeRule()

    private fun result(): TurnResolutionResult {
        val start = ReferenceScenarios.createVisualCombatScenario()
        val enemy = ActionTarget.EnemyTarget(start.enemies.single().instanceId)
        fun card(hero: HeroId, ability: CardAbilityId, target: ActionTarget) = PlannedAction(ActionVerb.PLAY,
            start.hero(hero).hand.first { it.abilityId == ability }.primaryPhysicalId, target)
        return GameEngine.resolveTurn(start,
            HeroTurnPlan(HeroId.RHEN, paidActions = listOf(card(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, enemy))),
            HeroTurnPlan(HeroId.ILSA, paidActions = listOf(
                card(HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, ActionTarget.HeroTarget(HeroId.RHEN)),
                card(HeroId.ILSA, CardAbilityId.VEU_ESPELHADO, ActionTarget.HeroTarget(HeroId.RHEN)),
                card(HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, enemy))))
    }

    private fun snapshot(name: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val folder = File(context.getExternalFilesDir(null), "emulator-evidence").apply { mkdirs() }
        val width = context.resources.configuration.screenWidthDp
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        try {
            File(folder, "$name-${width}dp.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } finally {
            image.recycle()
        }
    }

    @Test fun longPlanKeepsBothButtonsVisibleAtLargeFontSize() {
        val state = ReferenceScenarios.createVisualCombatScenario()
        val actions = List(3) { index ->
            ActionPreviewDetail(
                slotLabel = "${index + 1}",
                verb = ActionVerb.PLAY,
                summaryPt = "Ataque contra o inimigo escolhido",
                warningsPt = List(6) { "O resultado desta jogada depende da ação anterior." }
            )
        }
        var confirmations = 0
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.5f)) {
                RessonanciaTheme {
                    PlanReviewAndConfirmModal(
                        state.rhen, br.com.ressonancia.core.content.RulesetCatalogue.configFor(state),
                        HeroTurnPlan(HeroId.RHEN), PlanPreview(HeroId.RHEN, state.rhen.hand, 0, actions),
                        onClearFreeMove = {}, onClearPaidSlot = {}, onClearFreeDiscard = {},
                        onConfirmFinal = { confirmations++ }, onDismiss = {}
                    )
                }
            }
        }
        compose.onNodeWithText("Editar").assertIsDisplayed()
        val confirmLayout = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("Confirmar ações", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(confirmLayout) }
        assertEquals(1, confirmLayout.single().lineCount)
        assertFalse(confirmLayout.single().hasVisualOverflow)
        compose.onNodeWithText("Confirmar ações").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1, confirmations) }
    }

    @Test fun fullPlaybackRevealsBothHeroesAndKeepsArenaStillBetweenAttackAndSupport() {
        val result = result()
        val frames = CombatPresentation.frames(result)
        val attacks = frames.filter { it.event is CombatDomainEvent.DamageDealtToEnemy && it.card != null }
        val guard = frames.first { it.event is CombatDomainEvent.GuardGainedByHero }
        val elo = frames.first { (it.event as? CombatDomainEvent.ActionExecuted)?.abilityId == CardAbilityId.ELO_INSPIRACAO }
        var index by mutableIntStateOf(attacks.first().index)
        compose.setContent {
            RessonanciaTheme {
                BattlePlaybackScreen(result, HeroId.RHEN, index, 1, true, {}, {}, {}, {}, {})
            }
        }
        val stage = compose.onNodeWithTag("battlefield-stage").fetchSemanticsNode().boundsInRoot
        val display = InstrumentationRegistry.getInstrumentation().targetContext.resources.configuration
        for (frame in attacks + listOf(guard, elo)) {
            compose.runOnIdle { index = frame.index }
            compose.onNodeWithTag("battle-effect-card").assertIsDisplayed()
            val bounds = compose.onNodeWithTag("battle-effect-card").fetchSemanticsNode().boundsInRoot
            assertTrue("The played card must fit vertically inside the arena", bounds.top >= stage.top && bounds.bottom <= stage.bottom)
            val slot = compose.onNodeWithTag("battle-card-slot").fetchSemanticsNode().boundsInRoot
            assertTrue("The played card must stay in its reserved slot",
                bounds.left >= slot.left && bounds.right <= slot.right && bounds.top >= slot.top && bounds.bottom <= slot.bottom)
            assertEquals("The played card sits at the horizontal center of the arena",
                stage.center.x, bounds.center.x, 2f)
            for (enemy in frame.before.enemies) {
                val enemyNode = compose.onNodeWithTag("enemy-sprite:${enemy.instanceId}")
                val sprite = enemyNode.fetchSemanticsNode().boundsInRoot
                val hud = compose.onNodeWithTag("enemy-life:${enemy.instanceId}").fetchSemanticsNode().boundsInRoot
                assertTrue("The card must clear each sprite and each intention plate",
                    bounds.top >= sprite.bottom && !bounds.overlaps(hud))
                if (enemy.kind == EnemyKind.KAEL && display.screenHeightDp in 560..600 && display.fontScale <= 1.2f) {
                    val visible = enemyNode.getBoundsInRoot()
                    assertTrue("Kael precisa ter altura para ler a pose no replay compacto", visible.bottom - visible.top >= 64.dp)
                }
            }
            assertEquals("Attack/support copy must not displace the arena", stage,
                compose.onNodeWithTag("battlefield-stage").fetchSemanticsNode().boundsInRoot)
            compose.onNodeWithText("${frame.card!!.heroId.displayName} · ${if (frame.card.heroId == HeroId.RHEN) "Em ação" else "Com você"}").assertIsDisplayed()
            val actor = compose.onNodeWithTag("battle-card-actor").fetchSemanticsNode().boundsInRoot
            assertTrue("The played card leaves the actor label clear", bounds.bottom <= actor.top)
            assertTrue("The played card and its actor label must not cover the heroes' status",
                actor.bottom <=
                    compose.onNodeWithTag("battle-hero:RHEN").fetchSemanticsNode().boundsInRoot.top)
            snapshot("played-${frame.card.abilityId}")
        }
    }

    @Test fun pauseSpeedAndSkipKeepTheConfirmedResultAndThePausedCardInPlace() {
        val result = result()
        val frames = CombatPresentation.frames(result)
        var index by mutableIntStateOf(frames.first { (it.event as? CombatDomainEvent.DamageDealtToEnemy)?.sourceHeroId == HeroId.ILSA }.index)
        var speed by mutableIntStateOf(1)
        var continued = false
        compose.mainClock.autoAdvance = false
        compose.setContent {
            RessonanciaTheme { BattlePlaybackScreen(result, HeroId.RHEN, index, speed, false,
                { index = it }, { speed = it }, { index = frames.size }, {}, { continued = true }) }
        }
        compose.mainClock.advanceTimeBy(250)
        compose.onNodeWithText("Pausar").performClick()
        compose.mainClock.advanceTimeByFrame()
        val pausedIndex = index
        val pausedCard = compose.onNodeWithTag("battle-effect-card").fetchSemanticsNode().boundsInRoot
        compose.mainClock.advanceTimeBy(1000)
        assertEquals(pausedIndex, index)
        assertEquals(pausedCard, compose.onNodeWithTag("battle-effect-card").fetchSemanticsNode().boundsInRoot)
        compose.onNodeWithText("1x").performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("2x").assertExists()
        snapshot("paused-coop")
        compose.onNodeWithText("Pular animação").performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Próximo turno").performClick()
        assertTrue(continued)
        assertEquals(result.nextState, CombatPresentation.stateAt(result, frames, index, true))
    }
}

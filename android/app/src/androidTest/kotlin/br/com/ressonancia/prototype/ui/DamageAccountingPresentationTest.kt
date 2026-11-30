package br.com.ressonancia.prototype.ui

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.ReferenceScenarios
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

class DamageAccountingPresentationTest {
    @get:Rule val compose = createComposeRule()

    @Test fun finalPlaybackLabelsEffectiveHpGuardAndExcessIndividually() {
        val base = ReferenceScenarios.createVisualCombatScenario()
        val first = base.enemies.single()
        val survivingMate = first.copy(instanceId = "surviving-mate", hp = 40, guard = 0)
        val state = base.copy(enemies = listOf(first.copy(hp = 3, guard = 2), survivingMate))
        val result = GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, state.rhen.hand.first().primaryPhysicalId,
                ActionTarget.EnemyTarget(first.instanceId)))), HeroTurnPlan(HeroId.ILSA))
        compose.setContent { RessonanciaTheme {
            BattlePlaybackScreen(result, HeroId.RHEN, CombatPresentation.frames(result).size, 1, true, {}, {}, {}, {}, {}, autoAdvanceNormalTurns = false)
        } }
        // The screen shows the engine's own accounting. The old literal "5 excesso" was a 10-damage attack (Corte Solar): since 5.0-T.1 the visual
        // scenario's Rhen attack is Impacto do Alvorecer (Bronze, 12 base damage), so 12 - 2 Guarda - 3 Vida = 7 excesso is the right number.
        // The expectation now comes from the ruleset instead of a literal, so a future card number change cannot make the test stale again.
        val rules = RulesetCatalogue.configFor(state)
        val raw = RulesetCatalogue.cardDefinition(rules.rhenAttackAbility, rules).ranks.getValue(CardRank.BRONZE).baseDamage
        val event = result.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single()
        assertEquals(raw, event.rawDamage)
        compose.onNodeWithText("3 em Vida · 2 na Guarda · ${raw - 3 - 2} excesso").assertIsDisplayed()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val folder = File(context.getExternalFilesDir(null), "telemetry-evidence").apply { mkdirs() }
        val config = context.resources.configuration
        File(folder, "damage-summary-${config.screenWidthDp}dp-font${config.fontScale}.png").outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test fun victoryPlaybackHidesNpcCardsAndReceiptAndShowsVictoryCrest() {
        val base = ReferenceScenarios.createVisualCombatScenario()
        val enemy = base.enemies.single()
        val state = base.copy(enemies = listOf(enemy.copy(hp = 3, guard = 2)))
        val result = GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, state.rhen.hand.first().primaryPhysicalId,
                ActionTarget.EnemyTarget(enemy.instanceId)))), HeroTurnPlan(HeroId.ILSA))
        assertEquals(CombatPhase.VICTORY, result.nextState.phase)
        compose.setContent { RessonanciaTheme {
            BattlePlaybackScreen(result, HeroId.RHEN, CombatPresentation.frames(result).size, 1, true, {}, {}, {}, {}, {})
        } }
        compose.onNodeWithTag("battle-victory-banner").assertIsDisplayed()
        compose.onNodeWithText("VITÓRIA!").assertIsDisplayed()
        compose.onNodeWithText("Vitória · Continuar").assertIsDisplayed()
        compose.onNodeWithTag("enemy-life:${enemy.instanceId}").assertDoesNotExist()
        compose.onNodeWithText("Vencido").assertDoesNotExist()
        compose.onNodeWithText("Sequência concluída").assertDoesNotExist()
        compose.onNodeWithText("em Vida ·", substring = true).assertDoesNotExist()
        compose.onNodeWithText("1x").assertDoesNotExist()
        compose.onNodeWithText("Histórico").performClick()
        compose.onNodeWithText("Rever turno 1").assertIsDisplayed()
    }
}

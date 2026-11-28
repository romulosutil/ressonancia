package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.ReferenceScenarios
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BattleCoopPlaybackTest {
    @get:Rule val compose = createComposeRule()

    @Test fun partnerPlayedCardIsRevealedWhileRemainingHandStaysConcealed() {
        showIlsaAttack(reduced = false, progress = .65f)
        compose.onNodeWithTag("battle-effect-card").assertIsDisplayed()
        compose.onNodeWithText("Ilsa · Com você").assertIsDisplayed()
        assertEquals(1, compose.onAllNodesWithTag("card-art:PRISAO_CRISTAL", useUnmergedTree = true)
            .fetchSemanticsNodes().size)
        assertTrue(compose.onAllNodesWithContentDescription("Carta da dupla, Bronze").fetchSemanticsNodes().isNotEmpty())
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.getExternalFilesDir(null), "design-evidence").apply { mkdirs() }
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        try {
            File(directory, "ilsa-played-and-backs.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        } finally { bitmap.recycle() }
    }

    @Test fun reducedMotionKeepsPartnerPlayedFaceAndActorVisibleAtEndOfBeat() {
        showIlsaAttack(reduced = true, progress = 1f)
        compose.onNodeWithTag("battle-effect-card").assertIsDisplayed()
        compose.onNodeWithText("Ilsa · Com você").assertIsDisplayed()
        assertEquals(1, compose.onAllNodesWithTag("card-art:PRISAO_CRISTAL", useUnmergedTree = true)
            .fetchSemanticsNodes().size)
    }

    private fun showIlsaAttack(reduced: Boolean, progress: Float) {
        val start = ReferenceScenarios.createVisualCombatScenario()
        val card = start.ilsa.hand.first { it.abilityId == CardAbilityId.PRISAO_CRISTAL }
        val plan = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.PLAY,
            card.primaryPhysicalId, ActionTarget.EnemyTarget(start.enemies.single().instanceId))))
        val result = GameEngine.resolveTurn(start, HeroTurnPlan(HeroId.RHEN), plan)
        val frame = CombatPresentation.frames(result).first {
            (it.event as? CombatDomainEvent.DamageDealtToEnemy)?.sourceHeroId == HeroId.ILSA
        }
        compose.setContent {
            RessonanciaTheme {
                BattlefieldStage(frame.after, HeroId.RHEN, reduced, Modifier.fillMaxSize(),
                    frame = frame, progress = { progress }, showHands = true)
            }
        }
    }
}

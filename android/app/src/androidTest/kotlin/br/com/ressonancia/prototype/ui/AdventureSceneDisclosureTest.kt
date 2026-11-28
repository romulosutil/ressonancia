package br.com.ressonancia.prototype.ui

import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.junit4.createComposeRule
import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.model.GameMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AdventureSceneDisclosureTest {
    @get:Rule val compose = createComposeRule()

    @Test fun consequenceIsReadBeforeChoiceCanBeCommitted() {
        val adventure = AdventureEngine.createNewAdventure("ui", "s1", 20261020L, GameMode.SOLO_BOT)
        val option = AdventureEngine.currentValidatedScene(adventure).options.first()
        var committed: String? = null
        compose.setContent {
            AdventureSceneScreen(
                adventure = adventure,
                onSelectOption = { committed = it },
                onUnlockDuoVotePass = {},
                onStartNewAdventureFromEnding = {},
                onReturnHome = {}
            )
        }
        compose.onNodeWithText("O que muda: ${option.mechanicalConsequencePt}").assertDoesNotExist()
        compose.onNodeWithText(option.labelPt).performClick()
        compose.onNodeWithText("O que muda: ${option.mechanicalConsequencePt}").assertExists()
        assertEquals(null, committed)
        compose.onNodeWithText("Confirmar escolha").performClick()
        assertEquals(option.optionId, committed)
    }
}

package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.model.PuzzleKind
import br.com.ressonancia.core.puzzle.PuzzleRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * 0.5.0 Provas at 360x640 dp (and 414 dp wide): the whole board and every control fit without scrolling, cells and buttons are at least
 * 48 dp, a tap on a cell sends the engine move, a ring turns. Written to run on an emulator or device.
 */
class ProvaScreensTest {
    @get:Rule val compose = createComposeRule()

    private fun atProva(kind: PuzzleKind, mode: GameMode = GameMode.SOLO_BOT): AdventureState {
        val base = AdventureEngine.createNewJourney("adv_prova_ui", "sess_ui", 20261019L, mode, HeroId.RHEN, provasEnabled = true)
        val (act, option, layout) = when (kind) {
            PuzzleKind.PANTANO -> Triple(1, "opt_j2_pantano", "pantano_a")
            PuzzleKind.SELOS -> Triple(3, "opt_j4_selos", "selos_a")
        }
        return base.copy(journey = base.journey!!.copy(actIndex = act, level = act + 1, phase = JourneyPhase.PUZZLE, currentOptionId = option,
            puzzle = PuzzleRules.start(kind, layout, act)))
    }

    @Composable private fun Phone(width: Dp, height: Dp, content: @Composable () -> Unit) =
        RessonanciaTheme { Box(Modifier.size(width, height)) { content() } }

    /** A screen wired to the real engine, like the ViewModel does (minus the save). */
    private fun show(kind: PuzzleKind, width: Dp = 360.dp, height: Dp = 640.dp): () -> AdventureState {
        var adventure by mutableStateOf(atProva(kind))
        compose.setContent {
            Phone(width, height) {
                ProvaScreen(
                    adventure = adventure,
                    onMove = { adventure = JourneyDirector.puzzleMove(adventure, it) },
                    onUndo = { adventure = JourneyDirector.puzzleUndo(adventure) },
                    onReset = { adventure = JourneyDirector.puzzleReset(adventure) },
                    onFinish = { giveUp -> adventure = JourneyDirector.puzzleFinish(adventure, giveUp) },
                    onReturnHome = {}
                )
            }
        }
        return { adventure }
    }

    private fun assertInside(tag: String) {
        val root = compose.onNodeWithTag("prova-screen").fetchSemanticsNode().boundsInRoot
        val node = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        assertTrue("$tag inside the screen: $node in $root", node.top >= root.top - .5f && node.bottom <= root.bottom + .5f &&
            node.left >= root.left - .5f && node.right <= root.right + .5f)
    }

    private fun assertMinSize(tag: String, min: Dp = 48.dp) {
        val b = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        val px = min.value * compose.density.density - .5f
        assertTrue("$tag must be at least $min: ${b.width}x${b.height}", b.width >= px && b.height >= px)
    }

    @Test fun theSwampFitsA360x640ScreenAndATapBurnsTheThorn() {
        val current = show(PuzzleKind.PANTANO)
        compose.onNodeWithTag("prova-title").assertTextContains("Travessia do Pântano")
        compose.onNodeWithTag("swamp-board").assertIsDisplayed()
        for (tag in listOf("swamp-board", "swamp-power:ember", "swamp-power:frost", "prova-undo", "prova-reset", "prova-hint", "prova-give-up", "prova-finish"))
            assertInside(tag)
        assertMinSize("swamp-cell:0:0")
        assertMinSize("swamp-cell:5:4")
        compose.onNodeWithTag("prova-finish").assertIsNotEnabled()
        compose.onNodeWithTag("prova-undo").assertIsNotEnabled()

        val thorn = JourneyDirector.currentPuzzle(current(), withHint = false)!!.cells.first { it.canBurn }
        compose.onNodeWithTag("swamp-cell:${thorn.row}:${thorn.col}").performClick()
        compose.waitForIdle()
        assertEquals(1, current().journey!!.puzzle!!.moves.size)
        compose.onNodeWithTag("prova-undo").assertIsEnabled().performClick()
        compose.waitForIdle()
        assertEquals(0, current().journey!!.puzzle!!.moves.size)

        // A water cell with Brasa selected still freezes it (the cell asks for Gelo de Ilsa).
        val water = JourneyDirector.currentPuzzle(current(), withHint = false)!!.cells.first { it.canFreeze }
        compose.onNodeWithTag("swamp-cell:${water.row}:${water.col}").performClick()
        compose.waitForIdle()
        assertEquals(br.com.ressonancia.core.model.PuzzleMoveKind.FREEZE, current().journey!!.puzzle!!.moves.single().kind)

        compose.onNodeWithTag("prova-hint").performClick()
        compose.onNodeWithTag("prova-hint-bubble").assertIsDisplayed()
    }

    @Test fun theSwampAlsoFitsA414WideScreen() {
        show(PuzzleKind.PANTANO, 414.dp, 736.dp)
        for (tag in listOf("swamp-board", "swamp-power:ember", "prova-finish")) assertInside(tag)
        assertMinSize("swamp-cell:2:2")
    }

    @Test fun theSealsFitA360x640ScreenAndARingTurns() {
        val current = show(PuzzleKind.SELOS)
        compose.onNodeWithTag("prova-title").assertTextContains("Selos da Sentinela")
        for (tag in listOf("seals-rings", "seals-creaks", "seal-ring-row:0", "seal-ring-row:2", "prova-hint", "prova-finish")) assertInside(tag)
        for (ring in 0..2) for (dir in listOf(-1, 1)) assertMinSize("seal-rotate:$ring:$dir")
        val before = JourneyDirector.currentPuzzle(current(), withHint = false)!!.ringOffsets
        compose.onNodeWithTag("seal-rotate:0:1").performClick()
        compose.waitForIdle()
        val after = JourneyDirector.currentPuzzle(current(), withHint = false)!!
        assertNotEquals(before, after.ringOffsets)
        assertEquals(1, after.turnsUsed)
        compose.onNodeWithTag("seals-creaks").assertTextContains("Rangidos 1 de ${after.turnLimit}", substring = true)
    }

    @Test fun sealsOutOfTurnsOfferOnlyTheSentinelFight() {
        val current = show(PuzzleKind.SELOS)
        val limit = JourneyDirector.currentPuzzle(current(), withHint = false)!!.turnLimit
        repeat(limit) {
            compose.onNodeWithTag("seal-rotate:0:1").performClick()
            compose.waitForIdle()
        }
        compose.onNodeWithTag("seals-awakened", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("prova-finish").assertIsEnabled().assertTextContains("Enfrentar a Sentinela").performClick()
        compose.waitForIdle()
        assertEquals(JourneyPhase.DECK, current().journey!!.phase)
    }
}

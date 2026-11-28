package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.chronicle.ChronicleCatalogue
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.SiteCatalogue
import br.com.ressonancia.core.model.CombatState
import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Etapa 4, Passo 4 em aparelho (360x640 dp): a Rede no topo da arena com o selo "Sobrecarga", a ajuda com a regra em uma frase, o códex
 * com Voltéria só para quem liberou e o botão "Voltéria (piloto)" na tela inicial. Escrito para rodar num emulador ou aparelho.
 */
class VolteriaArenaAndCodexTest {
    @get:Rule val compose = createComposeRule()

    @Composable private fun Phone(content: @Composable () -> Unit) {
        RessonanciaTheme(VolteriaVisualTheme) { Box(Modifier.size(360.dp, 640.dp)) { content() } }
    }

    private fun volteriaFight(rede: Int, overload: Boolean): CombatState {
        val mods = JourneyBalance.modifiersFor(1, emptyList(), 999, 999, eraId = EraCatalogue.FUTURO_VOLTERIA)
        val config = JourneyBalance.deriveConfig(RulesetCatalogue.localJourneyRuleset, mods)
        return GameEngine.setupCombat("v_arena", "a1", 3L, listOf(EnemyKind.DRONE_VARREDURA, EnemyKind.SEGURANCA_CROMADO), config = config)
            .copy(modifiers = mods, gridMeter = rede, overloadThisTurn = overload)
    }

    @Test fun theRedeMeterAndTheSobrecargaSealFitThePhoneAndOpenTheRule() {
        val combat = volteriaFight(rede = 3, overload = true)
        val rules = RulesetCatalogue.configFor(combat)
        compose.setContent {
            Phone {
                Column {
                    GridMeterStrip(combat, rules, onOpenHelp = {})
                }
            }
        }
        compose.onNodeWithTag("grid-meter").assertIsDisplayed().assertWidthIsAtLeast(300.dp)
        compose.onNodeWithTag("grid-meter-icon", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("overload-seal", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("grid-meter-segment:2:on", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("grid-meter-value", useUnmergedTree = true).assertExists()
    }

    @Test fun theHelpOpensOnTheRedeTabWithTheRuleInOneSentence() {
        val combat = volteriaFight(rede = 1, overload = false)
        val rules = RulesetCatalogue.configFor(combat)
        compose.setContent {
            Phone { ContextualHelpModal(rules = rules, onDismiss = {}, enemies = combat.enemies, initialOverload = true) }
        }
        compose.onNodeWithTag("help-topic-overload").assertIsDisplayed()
        compose.onNodeWithTag("help-overload-rule").assertIsDisplayed()
        compose.onNodeWithText(overloadRulePt(overloadRuleOf(rules)!!)).assertIsDisplayed()
    }

    @Test fun aFightWithoutTheEraRuleShowsNoRede() {
        val combat = GameEngine.setupCombat("p", "a1", 3L, listOf(EnemyKind.ECO_LOBO), config = RulesetCatalogue.localJourneyRuleset)
        compose.setContent { Phone { Column { GridMeterStrip(combat, RulesetCatalogue.configFor(combat), onOpenHelp = {}) } } }
        compose.onNodeWithTag("grid-meter").assertDoesNotExist()
    }

    @Test fun theCodexShowsVolteriaOnlyToWhoUnlockedItAndSaysThereIsSomethingNew() {
        val chronicle = Chronicle().record("anterior", ChronicleCatalogue.VILA_DESTINO, ChronicleCatalogue.VILA_PROTEGIDA)
        val unlocked = PlayerCollection(redeemedAchievementKeys = setOf(AchievementCatalogue.volteriaUnlockKey))
        compose.setContent { Phone { CodexDialog(codexViewOf(unlocked, emptyList(), chronicle, volteriaUnlocked = true), onClose = {}) } }
        compose.onNodeWithTag("codex-dialog").assertIsDisplayed()
        compose.onNodeWithTag("codex-era:${EraCatalogue.FUTURO_VOLTERIA}").assertIsDisplayed()
        compose.onNodeWithTag("codex-new:${SiteCatalogue.VILA}:${EraCatalogue.FUTURO_VOLTERIA}", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Distrito Velho").assertExists()
    }

    @Test fun theCodexWithoutVolteriaHasOnlyThePresente() {
        compose.setContent { Phone { CodexDialog(codexViewOf(PlayerCollection(), emptyList(), Chronicle(), volteriaUnlocked = false), onClose = {}) } }
        compose.onNodeWithTag("codex-era:${EraCatalogue.PRESENTE}").assertIsDisplayed()
        compose.onNodeWithTag("codex-era:${EraCatalogue.FUTURO_VOLTERIA}").assertDoesNotExist()
        compose.onNodeWithText("Distrito Velho").assertDoesNotExist()
    }

    @Test fun theTitleScreenShowsVolteriaPilotOnlyWhenUnlocked() {
        var opened = false
        val unlocked = RessonanciaUiState(collection = PlayerCollection(redeemedAchievementKeys = setOf(AchievementCatalogue.volteriaUnlockKey)))
        compose.setContent {
            RessonanciaTheme { Box(Modifier.size(360.dp, 640.dp)) {
                HomeScreen(unlocked, onContinueClick = {}, onNewAdventureClick = {}, onMoreClick = {}, onVolteriaClick = { opened = true })
            } }
        }
        compose.onNodeWithTag("home-volteria").performClick()
        assertTrue(opened)
    }

    @Test fun theTitleScreenHidesVolteriaFromWhoHasNotFinishedThePresente() {
        compose.setContent {
            RessonanciaTheme { Box(Modifier.size(360.dp, 640.dp)) {
                HomeScreen(RessonanciaUiState(), onContinueClick = {}, onNewAdventureClick = {}, onMoreClick = {}, onVolteriaClick = {})
            } }
        }
        compose.onNodeWithTag("home-volteria").assertDoesNotExist()
    }
}

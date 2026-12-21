package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * Lote 2, trilha A2, em 360 dp a 1,0× e 1,5× (escrito para rodar no aparelho; a JVM cobre as funções puras em
 * `PlanningGlossaryAndAccessibilityTest`):
 * UX-8 · a placa do inimigo é um botão "Escolher alvo" com uma frase só ("Eco-Lobo 1, 55 de 55, ataca Rhen com 12");
 * UX-6 · o botão do Supremo diz "Centelhas" e a fila nomeia o inimigo como o campo;
 * DS-2 · seis marcas no botão e o selo pintado quando o Supremo está pronto; DS-5 · aba da função e nome só onde a placa aparece inteira.
 */
class PlanningGlossaryUiTest {
    @get:Rule val compose = createComposeRule()

    private fun vm() = RessonanciaViewModel(SaveRepository(File(
        InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "a2-${System.nanoTime()}").apply { mkdirs() }))

    @Composable private fun Phone(fontScale: Float, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
            RessonanciaTheme { Box(Modifier.width(360.dp).fillMaxHeight()) { content() } }
        }
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        Thread.sleep(700)
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        val folder = File(instrumentation.targetContext.getExternalFilesDir(null), "a2-evidence").apply { mkdirs() }
        try { File(folder, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
        finally { bitmap.recycle() }
    }

    private fun villageVm(): RessonanciaViewModel = vm().apply {
        startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L)
        selectNarrativeOptionInSoloOrConfirm("vila")
    }

    @Test fun enemyPlateIsOneTargetButtonAtNormalFont() = enemyPlateIsOneTargetButton(1f)

    @Test fun enemyPlateIsOneTargetButtonAtLargeFont() = enemyPlateIsOneTargetButton(1.5f)

    private fun enemyPlateIsOneTargetButton(scale: Float) {
        val vm = villageVm()
        compose.setContent { val state by vm.uiState.collectAsState(); Phone(scale) { CombatScreen(state.settled(), vm) } }
        val combat = vm.uiState.value.activeCombat!!
        val labels = combatEnemyLabelsPt(combat.enemies)
        for (enemy in combat.enemies) {
            val node = compose.onNodeWithTag("enemy-life:${enemy.instanceId}").assertIsDisplayed().fetchSemanticsNode()
            assertEquals("Escolher alvo", node.config[SemanticsActions.OnClick].label)
            assertEquals(Role.Button, node.config.getOrNull(SemanticsProperties.Role))
            val spoken = node.config[SemanticsProperties.ContentDescription].joinToString(", ")
            val expected = "${labels.getValue(enemy.instanceId)}, ${enemy.hp} de ${enemy.maxHp}"
            assertTrue("$spoken começa com $expected", spoken.startsWith(expected))
            assertTrue("$spoken diz a intenção", spoken.contains(enemyIntentionSpokenPt(enemy, RulesetCatalogue.configFor(combat))))
            assertFalse("a seta não é lida: $spoken", spoken.contains("→"))
        }
        // R-4: one TalkBack stop per living enemy (the plate); the sprite and the lane keep the touch only, and no node reads "→".
        val targetStops = compose.onAllNodes(SemanticsMatcher("Escolher alvo") {
            it.config.getOrNull(SemanticsActions.OnClick)?.label == ENEMY_TARGET_CLICK_LABEL_PT
        }).fetchSemanticsNodes()
        assertEquals(combat.enemies.count { it.isAlive }, targetStops.size)
        compose.onAllNodes(SemanticsMatcher("inimigo que lê a seta") { node ->
            node.config.getOrNull(SemanticsProperties.TestTag).orEmpty().startsWith("enemy-") &&
                node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any { "→" in it }
        }).assertCountEquals(0)
        for (enemy in combat.enemies) compose.onNodeWithTag("enemy-sprite:${enemy.instanceId}").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        capture("ux8-placas-${(scale * 10).toInt()}")
    }

    @Test fun supremoSaysCentelhasAndQueueNamesTheEnemy() {
        val vm = villageVm()
        compose.setContent { val state by vm.uiState.collectAsState(); Phone(1.5f) { CombatScreen(state.settled(), vm) } }
        val combat = vm.uiState.value.activeCombat!!
        compose.onNodeWithTag("ultimate-progress", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Centelhas", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("combat-ultimate").assertHeightIsAtLeast(52.dp)
        compose.onNodeWithTag("combat-confirm").assertHeightIsAtLeast(52.dp)
        val attack = combat.rhen.hand.first { it.cardType == CardType.ATTACK }
        val enemy = combat.enemies.last()
        compose.runOnIdle {
            assertTrue(vm.setPlannedActionInFirstAvailablePaidSlot(
                PlannedAction(ActionVerb.PLAY, attack.primaryPhysicalId, ActionTarget.EnemyTarget(enemy.instanceId))).isValid)
        }
        val label = combatEnemyLabelsPt(combat.enemies).getValue(enemy.instanceId)
        compose.onNodeWithTag("queued-action:0").assertContentDescriptionContains(label, substring = true)
        compose.onAllNodesWithText("Alvo 2", useUnmergedTree = true).assertCountEquals(0)
        capture("ux6-centelhas-fila")
    }

    @Test fun readySupremoWearsThePaintedSeal() {
        val vm = villageVm()
        val base = vm.uiState.value
        val village = base.adventure!!.activeCombat!!
        val rules = RulesetCatalogue.configFor(village)
        val lit = village.updateHero(HeroId.RHEN) {
            it.copy(sparks = 0, ultimateState = UltimateState.READY, ultimateTurnsRemaining = rules.ultimateWindowTurns)
        }
        val state = base.copy(adventure = base.adventure!!.copy(activeCombat = lit))
        compose.setContent { Phone(1f) { CombatScreen(state.settled(), vm) } }
        val seal = compose.onNodeWithTag("ultimate-ready-seal", useUnmergedTree = true).fetchSemanticsNode()
        assertTrue(seal.config[UltimateSealStageKey] != UltimateSealStage.NONE)
        compose.onNodeWithTag("ultimate-progress", useUnmergedTree = true).assertDoesNotExist()
        capture("ds2-selo-supremo")
    }

    @Test fun fanShowsRoleTabsAndOnlyWholeNames() {
        val vm = villageVm()
        compose.setContent { val state by vm.uiState.collectAsState(); Phone(1f) { CombatScreen(state.settled(), vm) } }
        val hand = vm.uiState.value.activeCombat!!.rhen.hand
        hand.forEachIndexed { index, card ->
            val strip = compose.onNodeWithTag("hand-card:${card.primaryPhysicalId}").fetchSemanticsNode().boundsInRoot
            val tab = compose.onNodeWithTag("card-role-tab:${card.primaryPhysicalId}", useUnmergedTree = true)
                .assertExists().fetchSemanticsNode().boundsInRoot
            if (index < hand.lastIndex) assertTrue("a aba fica na faixa exposta: $tab / $strip", tab.right <= strip.right + 2f)
        }
        compose.onAllNodes(hasTestTag("card-title") and hasAnyAncestor(hasTestTag("combat-hand")), useUnmergedTree = true)
            .assertCountEquals(1)
        capture("ds5-leque")
    }
}

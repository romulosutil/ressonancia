package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlanAssistanceRules
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * Lote 1 (rodada 2 do time de gameplay), em 360 dp:
 * L1-1 · o chip junto ao ◎ mostra o `predictedReceivedDamage` do motor em cada alvo, com 2 e 3 inimigos, sem mudar o estado;
 * L1-3 · "Combinar" de 48 dp fora do menu, "Passar a vez" secundário com o plano vazio e "Lutar" com ação, a 1,0× e 1,5×;
 * os sinais de quem planejou primeiro aparecem na tela de passar o aparelho e junto ao retrato.
 */
class TargetNumberAndSignalsUiTest {
    @get:Rule val compose = createComposeRule()

    private fun vm() = RessonanciaViewModel(SaveRepository(File(
        InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "l1-${System.nanoTime()}").apply { mkdirs() }))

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
        val folder = File(instrumentation.targetContext.getExternalFilesDir(null), "l1-evidence").apply { mkdirs() }
        try { File(folder, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
        finally { bitmap.recycle() }
    }

    private fun select(id: String) {
        compose.onNodeWithTag("hand-card:$id").performTouchInput { click(Offset(8f, height * .5f)) }
    }

    private fun bounds(tag: String): Rect = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    /** Every ◎ carries exactly the engine's number for that enemy; nothing in the combat changes. */
    private fun assertChipsAreTheEngines(combat: CombatState, attack: HandStack) {
        val options = PlanAssistanceRules.evaluateCardOptions(combat, HeroId.RHEN, combat.planRhen, attack)
        assertEquals(combat.enemies.count { it.isAlive }, options.enemyTargetPreviews.size)
        for (preview in options.enemyTargetPreviews) {
            val expected = "◎ \u2212${preview.predictedReceivedDamage}" + if (preview.willDefeatEnemy) " · cai" else ""
            compose.onNodeWithTag("enemy-target-chip:${preview.enemyId}").assertIsDisplayed().assertTextEquals(expected)
                .assertContentDescriptionContains("${preview.predictedReceivedDamage} de dano", substring = true)
        }
    }

    @Test fun chipNumberIsThePredictedDamageOnEachOfTwoWolves() {
        val vm = vm()
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L)
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        compose.setContent { val state by vm.uiState.collectAsState(); Phone(1f) { CombatScreen(state.settled(), vm) } }
        val before = vm.uiState.value.activeCombat!!
        assertEquals(2, before.enemies.size)
        val attack = before.rhen.hand.first { it.cardType == CardType.ATTACK }
        select(attack.primaryPhysicalId)
        assertChipsAreTheEngines(before, attack)
        capture("l1-1-dois-lobos")
        compose.runOnIdle { assertEquals(before, vm.uiState.value.activeCombat) }
    }

    @Test fun threeEnemiesAtNormalFont() = chipNumberOnThreeEnemiesStaysInItsLane(1f)

    @Test fun threeEnemiesAtLargeFont() = chipNumberOnThreeEnemiesStaysInItsLane(1.5f)

    private fun chipNumberOnThreeEnemiesStaysInItsLane(scale: Float) {
        val vm = vm()
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L)
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        val base = vm.uiState.value
        val village = base.adventure!!.activeCombat!!
        val three = GameEngine.setupCombat("l1-3-inimigos", "attempt_1", 20261019L,
            listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), config = RulesetCatalogue.configFor(village))
        // The last wolf is one hit from falling: its chip says "cai" because the engine says so.
        val combat = three.copy(enemies = three.enemies.mapIndexed { i, e -> if (i == 2) e.copy(hp = 1) else e })
        val state = base.copy(adventure = base.adventure!!.copy(activeCombat = combat))
        compose.setContent { Phone(scale) { CombatScreen(state.settled(), vm) } }
        val attack = combat.rhen.hand.first { it.cardType == CardType.ATTACK }
        select(attack.primaryPhysicalId)
        assertChipsAreTheEngines(combat, attack)
        compose.onNodeWithTag("enemy-target-chip:${combat.enemies[2].instanceId}").assertTextContains("cai", substring = true)
        for (enemy in combat.enemies) {
            val lane = bounds("enemy-life:${enemy.instanceId}")
            val chip = bounds("enemy-target-chip:${enemy.instanceId}")
            assertTrue("Chip $chip must stay inside its lane $lane at $scale×", chip.left >= lane.left - .5f && chip.right <= lane.right + .5f)
        }
        capture("l1-1-tres-inimigos-${scale}x")
    }

    private fun signalsAndHonestConfirm(scale: Float) {
        val vm = vm()
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L)
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        compose.setContent { val state by vm.uiState.collectAsState(); Phone(scale) { CombatScreen(state.settled(), vm) } }
        val before = vm.uiState.value.activeCombat!!
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val signals = compose.onNodeWithTag("combat-signals").assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp).fetchSemanticsNode().boundsInRoot
        assertTrue("Combinar fits the 360 dp screen at $scale×: $signals", signals.left >= root.left && signals.right <= root.right + .5f)
        compose.onNodeWithTag("combat-confirm").assertTextContains("Passar a vez", substring = true)
            .assert(SemanticsMatcher.expectValue(CombatConfirmEmphasisKey, GameActionEmphasis.SECONDARY))
        compose.onNodeWithTag("action-budget", useUnmergedTree = true).assertContentDescriptionEquals("3 ações disponíveis")
        compose.onNodeWithText("Passar a vez", useUnmergedTree = true).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action ->
            val layouts = mutableListOf<TextLayoutResult>()
            assertTrue(action(layouts))
            assertFalse("Passar a vez must not be cut at $scale×", layouts.single().hasVisualOverflow)
        }
        capture("l1-3-passar-a-vez-${scale}x")
        // A planned action turns it into the gold "Lutar".
        val attack = before.rhen.hand.first { it.cardType == CardType.ATTACK }
        compose.runOnIdle {
            vm.setPlannedActionInFirstAvailablePaidSlot(
                PlannedAction(ActionVerb.PLAY, attack.primaryPhysicalId, ActionTarget.EnemyTarget(before.enemies.first().instanceId)))
        }
        compose.onNodeWithTag("combat-confirm").assertTextContains("Lutar", substring = true)
            .assert(SemanticsMatcher.expectValue(CombatConfirmEmphasisKey, GameActionEmphasis.PRIMARY))
        compose.onNodeWithTag("action-budget", useUnmergedTree = true).assertContentDescriptionEquals("2 ações disponíveis")
        val confirm = bounds("combat-confirm")
        assertTrue("Lutar fits the 360 dp screen at $scale×: $confirm", confirm.right <= root.right + .5f)
        // Combinar opens the signals straight from the main screen and shows how many were chosen.
        compose.onNodeWithTag("combat-signals").performClick()
        compose.onNodeWithTag("coop-ping:${PingType.ATTACK.name}").performScrollTo().performClick()
        compose.onNodeWithText("Concluir").performScrollTo().performClick()
        compose.onNodeWithTag("combat-signals").assertTextContains("Combinar · 1", substring = true)
            .assertContentDescriptionContains("1 sinal escolhido", substring = true)
        capture("l1-3-lutar-e-sinal-${scale}x")
        compose.runOnIdle { assertEquals(before.enemies, vm.uiState.value.activeCombat!!.enemies) }
    }

    @Test fun signalsButtonAndHonestConfirmAtNormalFont() = signalsAndHonestConfirm(1f)

    @Test fun signalsButtonAndHonestConfirmAtLargeFont() = signalsAndHonestConfirm(1.5f)

    @Test fun localDuoShowsTheFirstPlayersSignalsOnThePassScreenAndByThePortrait() {
        val vm = vm()
        vm.startReferenceScenario("VISUAL_COMBAT", GameMode.LOCAL_DUO, HeroId.RHEN)
        vm.unlockDuoCombatPassScreen()
        val first = vm.uiState.value.activeHumanPlannerHero()
        vm.togglePing(PingType.ATTACK)
        vm.togglePing(PingType.DEFEND)
        vm.confirmActiveHeroPlan()
        assertTrue(vm.uiState.value.activeCombat!!.awaitingPassDeviceScreen)
        compose.setContent { val state by vm.uiState.collectAsState(); Phone(1.5f) { CombatScreen(state.settled(), vm) } }
        compose.onNodeWithTag("pass-device-signals").performScrollTo().assertIsDisplayed()
            .assertTextContains("${first.displayName} sinalizou", substring = true)
            .assertTextContains(PingType.ATTACK.coopLabel, substring = true)
            .assertTextContains(PingType.DEFEND.coopLabel, substring = true)
        capture("l1-3-passe-com-sinais")
        compose.onNodeWithText("Sou ${first.partner().displayName} · Minha vez").performClick()
        val chip = compose.onNodeWithTag("partner-signal-chip").assertIsDisplayed()
            .assertContentDescriptionEquals("${first.displayName} sinalizou: ${PingType.ATTACK.coopLabel}, ${PingType.DEFEND.coopLabel}")
            .fetchSemanticsNode().boundsInRoot
        // A-2 (R2 review): the chip never covers a hero's name (the partner's is the anchor of "Apoiar" and of the Vida reading).
        for (hero in HeroId.entries) {
            val name = compose.onNodeWithTag("combat-hero-name:${hero.name}", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertFalse("partner-signal-chip $chip cobre o nome de ${hero.displayName} $name", chip.overlaps(name))
        }
        capture("l1-3-chip-do-parceiro")
    }
}

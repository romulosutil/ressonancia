package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.EnemyForecast
import br.com.ressonancia.core.rules.ForecastCaveat
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlanOutcomeRules
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * Rodada 2, lote 1, em 360 dp. L1-2: o fantasma "seu plano" nas barras do inimigo (`enemy-projected:<id>`), a linha "Cai antes de agir ·
 * evita N" e a ameaça anunciada na ficha de cada herói, todos com os números de GameEngine.planOutcome. L1-6: "Depois: …" na placa da
 * intenção, do EnemyForecast, fora para Kael. Nada disso muda o estado da luta.
 */
/**
 * The combat as after the enemies' entrance. The entrance runs on the stage idle clock (`withInfiniteAnimationFrameNanos`), which the
 * Compose test policy cancels, so in a test it never finishes and the wolves stay off the captures. Used by the L1 capture tests.
 */
internal fun RessonanciaUiState.settled(): RessonanciaUiState = copy(pendingEnemyEntranceAttemptId = null)

class PlanFieldUiTest {
    @get:Rule val compose = createComposeRule()

    private fun vm() = RessonanciaViewModel(SaveRepository(File(
        InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "l1-2-${System.nanoTime()}").apply { mkdirs() }))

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

    private fun bounds(tag: String): Rect = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    @Test fun ghostLineThreatAndForecastAreTheEnginesWithTwoWolves() {
        val vm = vm()
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L)
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        compose.setContent { val state by vm.uiState.collectAsState(); Phone(1f) { CombatScreen(state.settled(), vm) } }
        val start = vm.uiState.value.activeCombat!!
        // Empty plan: no ghost yet; the announced threat and the forecast are already there.
        for (enemy in start.enemies) compose.onAllNodesWithTag("enemy-projected:${enemy.instanceId}", useUnmergedTree = true).assertCountEquals(0)
        for (hero in HeroId.entries) {
            val threat = PlanOutcomeRules.announcedThreatOn(start, hero)
            if (threat.total > 0) compose.onNodeWithTag("hero-threat:${hero.name}", useUnmergedTree = true)
                .assertContentDescriptionContains("Golpes anunciados contra ${hero.displayName}: ${threat.total}", substring = true)
        }
        for (forecast in EnemyForecast.forecast(start)) compose.onNodeWithTag("enemy-forecast:${forecast.enemyInstanceId}", useUnmergedTree = true)
            .assertContentDescriptionContains("Próxima intenção prevista: ${forecast.next.titlePt}", substring = true)

        val attack = start.rhen.hand.first { it.cardType == CardType.ATTACK }
        val target = start.enemies.first().instanceId
        compose.runOnIdle {
            vm.setPlannedActionInFirstAvailablePaidSlot(PlannedAction(ActionVerb.PLAY, attack.primaryPhysicalId, ActionTarget.EnemyTarget(target)))
        }
        compose.waitForIdle()
        val planned = vm.uiState.value.activeCombat!!
        val outcome = GameEngine.planOutcome(planned, planned.planRhen)
        val field = enemyPlanFieldPt(outcome.enemy(target)!!)!!
        compose.onNodeWithTag("enemy-projected:$target", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("enemy-plan-line:$target", useUnmergedTree = true).assertIsDisplayed()
            .assertContentDescriptionEquals(field.descriptionPt).assertTextEquals(field.linePt)
        capture("l1-2-dois-lobos-plano")
        compose.runOnIdle { assertEquals("a prévia não muda a luta", planned, vm.uiState.value.activeCombat) }
    }

    @Test fun threeEnemiesAtNormalFont() = fallingEnemyOnThreeEnemies(1f)

    @Test fun threeEnemiesAtLargeFont() = fallingEnemyOnThreeEnemies(1.5f)

    private fun fallingEnemyOnThreeEnemies(scale: Float) {
        val vm = vm()
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L)
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        val base = vm.uiState.value
        val village = base.adventure!!.activeCombat!!
        val three = GameEngine.setupCombat("l1-2-tres", "attempt_1", 20261019L, List(3) { EnemyKind.ECO_LOBO },
            config = RulesetCatalogue.configFor(village))
        val weak = three.enemies[1].instanceId
        val attack = three.rhen.hand.first { it.cardType == CardType.ATTACK }
        val plan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, attack.primaryPhysicalId, ActionTarget.EnemyTarget(weak)), PlannedAction.pass(), PlannedAction.pass()))
        val combat = three.copy(enemies = three.enemies.map { if (it.instanceId == weak) it.copy(hp = 1) else it }, planRhen = plan)
        val outcome = GameEngine.planOutcome(combat, plan)
        assertTrue("o motor derruba o lobo antes de agir", outcome.enemy(weak)!!.fallsBeforeActing)
        val state = base.copy(adventure = base.adventure!!.copy(activeCombat = combat))
        compose.setContent { Phone(scale) { CombatScreen(state.settled(), vm) } }

        val line = enemyPlanFieldPt(outcome.enemy(weak)!!)!!
        assertTrue(line.linePt.startsWith("Seu plano: Cai antes de agir"))
        compose.onNodeWithTag("enemy-plan-line:$weak", useUnmergedTree = true).assertIsDisplayed().assertTextEquals(line.linePt)
        compose.onNodeWithTag("enemy-projected:$weak", useUnmergedTree = true).assertExists()
        // The fallen-before-acting wolf shows no forecast; the others keep theirs.
        compose.onAllNodesWithTag("enemy-forecast:$weak", useUnmergedTree = true).assertCountEquals(0)
        val labels = combat.enemies.map { bounds("enemy-life:${it.instanceId}") }
        for (i in labels.indices) for (j in i + 1 until labels.size) {
            val overlap = minOf(labels[i].right, labels[j].right) - maxOf(labels[i].left, labels[j].left)
            assertTrue("rótulos ${i} e ${j} não se sobrepõem a $scale×: ${labels[i]} × ${labels[j]}", overlap <= 2f) // adjacent lanes touch: 1 px of rounding
        }
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        for (enemy in combat.enemies) {
            val label = bounds("enemy-life:${enemy.instanceId}")
            assertTrue("rótulo dentro da tela a $scale×: $label", label.left >= root.left - .5f && label.right <= root.right + .5f)
        }
        capture("l1-2-tres-inimigos-${scale}x")
    }

    @Test fun kaelHasNoForecastLine() {
        val vm = vm()
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L)
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        val base = vm.uiState.value
        val village = base.adventure!!.activeCombat!!
        val kaelFight = GameEngine.setupCombat("l1-6-kael", "attempt_1", 20261019L, listOf(EnemyKind.KAEL),
            config = RulesetCatalogue.configFor(village))
        assertTrue(EnemyForecast.forecast(kaelFight).isEmpty())
        val state = base.copy(adventure = base.adventure!!.copy(activeCombat = kaelFight))
        compose.setContent { Phone(1.5f) { CombatScreen(state.settled(), vm) } }
        val kael = kaelFight.enemies.single().instanceId
        compose.onNodeWithTag("boss-bar:$kael", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithTag("enemy-forecast:$kael", useUnmergedTree = true).assertCountEquals(0)
        capture("l1-6-kael-sem-prenuncio")
    }

    /** Shows [combat] in the planning screen of a solo adventure, at [scale]. */
    private fun show(combat: CombatState, scale: Float) {
        val vm = vm()
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L)
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        val base = vm.uiState.value
        val state = base.copy(adventure = base.adventure!!.copy(activeCombat = combat))
        compose.setContent { Phone(scale) { CombatScreen(state.settled(), vm) } }
    }

    /** Every enemy with a forecast shows it; an uncertain one ends with its condition, never as certain. */
    private fun assertForecastLines(combat: CombatState) {
        val forecasts = EnemyForecast.forecast(combat)
        assertTrue(forecasts.isNotEmpty())
        for (f in forecasts) {
            val node = compose.onNodeWithTag("enemy-forecast:${f.enemyInstanceId}", useUnmergedTree = true).assertIsDisplayed()
            node.assertTextContains("Depois: ${f.next.titlePt}", substring = true)
            if (!f.isCertain) node.assertTextContains(" · se ", substring = true)
        }
    }

    @Test fun singleEliteAtNormalFont() = singleEliteWithItsCountdown(1f)

    @Test fun singleEliteAtLargeFont() = singleEliteWithItsCountdown(1.5f)

    /** One enemy: the elite with Carga 2, whose forecast depends on the Carga not being cut (CHARGE_CUT). */
    private fun singleEliteWithItsCountdown(scale: Float) {
        val elite = GameEngine.setupCombat("l1-6-elite", "attempt_1", 77L, listOf(EnemyKind.SENTINELA_ANCESTRAL), bossOpeningCharge = 2,
            config = RulesetCatalogue.rulesetJ5)
        show(elite, scale)
        assertForecastLines(elite)
        capture("l1-6-um-inimigo-elite-${scale}x")
    }

    @Test fun packCallAtNormalFont() = packCallIsConditional(1f)

    @Test fun packCallAtLargeFont() = packCallIsConditional(1.5f)

    /** Lobo Alfa and two wolves (5.0-J.5): the wolf that answers the next Chamado depends on the Alfa standing (CALLER_FALLS). */
    private fun packCallIsConditional(scale: Float) {
        val j5 = RulesetCatalogue.rulesetJ5
        var combat = GameEngine.setupCombat("l1-6-matilha", "attempt_1", 77L,
            listOf(EnemyKind.LOBO_ALFA, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), config = j5)
        // Pass turns until the engine says some wolf's next step depends on the Alfa (at most 4 turns; both heroes pass).
        var turn = 0
        while (EnemyForecast.forecast(combat).none { f -> f.alternatives.any { it.caveat == ForecastCaveat.CALLER_FALLS } } && turn < 4) {
            combat = GameEngine.resolveTurn(combat, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "l1-6-$turn",
                setOf(HeroId.RHEN, HeroId.ILSA), j5).nextState
            turn++
        }
        assertEquals(CombatPhase.PLANNING, combat.phase)
        show(combat, scale)
        assertForecastLines(combat)
        capture("l1-6-matilha-chamado-${scale}x")
    }
}

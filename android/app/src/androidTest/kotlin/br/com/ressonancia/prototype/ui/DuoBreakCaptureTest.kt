package br.com.ressonancia.prototype.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.DuoBreakRules
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.TurnPlaybackBuilder
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * Quebra em Dupla (5.0-J.5) na tela: dica, contador, "respondendo ao Chamado", prévia, sinal e o efeito da quebra, com imagens em
 * `files/quebra-em-dupla`. A fonte de 1,5x não pode cortar o contador.
 */
class DuoBreakCaptureTest {
    @get:Rule val compose = createComposeRule()
    private val j5 = RulesetCatalogue.rulesetJ5

    private fun snapshot(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        compose.waitForIdle()
        instrumentation.waitForIdleSync()
        Thread.sleep(250)
        val folder = File(instrumentation.targetContext.getExternalFilesDir(null), "quebra-em-dupla").apply { mkdirs() }
        File(folder, "$name.png").outputStream().use { deviceScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun vm() = RessonanciaViewModel(SaveRepository(File(
        InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "duo-break-${System.nanoTime()}").apply { mkdirs() }))

    /** A luta da vila no turno do primeiro Chamado, pelo fluxo real do app. */
    private fun villageCalling(): RessonanciaViewModel = vm().also { vm ->
        vm.setDuoBreakEnabled(true)
        vm.openJourneySetup()
        vm.startSetupJourney(GameMode.SOLO_BOT, HeroId.RHEN, 100L)
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j1_vila")
        vm.confirmJourneyDeck(emptyMap(), CardAbilityId.PONTE_FLAMEJANTE)
        vm.confirmActiveHeroPlan()
        vm.dismissTurnResolutionModal()
        while (vm.uiState.value.activeCombat!!.phase == CombatPhase.AWAITING_EXCESS_DISCARD) {
            val c = vm.uiState.value.activeCombat!!
            vm.chooseMandatoryExcessDiscard(c.hero(c.pendingExcessDiscardHero!!).hand.last().primaryPhysicalId)
        }
        assertNotNull(DuoBreakRules.chargedEnemy(vm.uiState.value.activeCombat!!))
    }

    private fun assertTextIsWhole(tag: String) {
        compose.onNodeWithTag(tag, useUnmergedTree = true).assertIsDisplayed().performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action ->
            val layouts = mutableListOf<TextLayoutResult>()
            assertTrue(action(layouts))
            val text = layouts.single()
            assertFalse("$tag cortado na altura", text.didOverflowHeight)
            assertFalse("$tag cortado na largura", text.didOverflowWidth)
            for (line in 0 until text.lineCount) assertFalse("$tag com reticências", text.isLineEllipsized(line))
        }
    }

    @Test fun villageTurnShowsCounterTipPreviewAndSignal() = villageTurn(1f, "")
    @Test fun villageTurnAtLargeFont() = villageTurn(1.5f, "-fonte15")

    private fun villageTurn(font: Float, suffix: String) {
        val vm = villageCalling()
        compose.setContent {
            val state by vm.uiState.collectAsState()
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, font)) {
                RessonanciaTheme { CombatScreen(state, vm) }
            }
        }
        val combat = vm.uiState.value.activeCombat!!
        val (alpha, wolf) = combat.enemies.map { it.instanceId }
        compose.onNodeWithText("Golpe carregado!", substring = true).assertIsDisplayed()
        assertTextIsWhole("enemy-break:$alpha")
        assertTextIsWhole("enemy-break:$wolf")
        val label = compose.onNodeWithTag("enemy-break:$alpha", useUnmergedTree = true).fetchSemanticsNode()
        assertTrue(label.config[SemanticsProperties.ContentDescription].single().contains("0 de 2 acertos"))
        val stage = compose.onNodeWithTag("battlefield-stage").getBoundsInRoot()
        val counter = compose.onNodeWithTag("enemy-break:$alpha", useUnmergedTree = true).getBoundsInRoot()
        assertTrue("contador dentro da arena", counter.top >= stage.top && counter.bottom <= stage.bottom)
        snapshot("01-vila-chamado$suffix")

        // Uma carta de ataque do próprio plano: a prévia aparece e o contador do inimigo não muda.
        val hit = combat.rhen.hand.firstOrNull { it.cardType == CardType.ATTACK }
        if (hit != null) {
            vm.setPlannedActionInFirstAvailablePaidSlot(
                PlannedAction(ActionVerb.PLAY, hit.primaryPhysicalId, ActionTarget.EnemyTarget(alpha)))
            compose.waitForIdle()
            assertTextIsWhole("own-break-preview")
            snapshot("02-vila-previa$suffix")
        }

        compose.onNodeWithTag("combat-menu").performClick()
        compose.onNodeWithText("Combinar").performClick()
        compose.onNodeWithTag("coop-ping:BREAK").performScrollTo().assertIsDisplayed()
        snapshot("03-sinal-quebrar$suffix")
    }

    private var seq = 0
    private fun stack(hero: HeroId, id: CardAbilityId): HandStack {
        val type = RulesetCatalogue.cardDefinition(id, j5).cardType
        return HandStack(id, type, CardRank.BRONZE, listOf(PhysicalCard("${hero.name.lowercase()}_${id.code}_cap${seq++}", hero, id, type)))
    }

    private fun broken(id: String, enemies: List<EnemyKind>, charge: Int = 0): TurnResolutionResult {
        val base = GameEngine.setupCombat("duo_break_$id", "a1", 77L, enemies, bossOpeningCharge = charge, config = j5)
        val start = base.copy(
            rhen = base.rhen.copy(hand = emptyList(), drawPile = emptyList()), ilsa = base.ilsa.copy(hand = emptyList(), drawPile = emptyList()))
        val turn = GameEngine.resolveTurn(start, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "t1").nextState.let {
            it.copy(
                rhen = it.rhen.copy(hand = listOf(CardAbilityId.GOLPE_DE_FORJA, CardAbilityId.CLAMOR_DA_FORJA, CardAbilityId.GOLPE_DE_FORJA).map { id -> stack(HeroId.RHEN, id) }),
                ilsa = it.ilsa.copy(hand = listOf(CardAbilityId.AGULHA_DE_CRISTAL, CardAbilityId.ELO_DE_RESSONANCIA, CardAbilityId.AGULHA_DE_CRISTAL).map { id -> stack(HeroId.ILSA, id) }))
        }
        val target = ActionTarget.EnemyTarget(turn.enemies.first().instanceId)
        fun plan(hero: HeroId) = HeroTurnPlan(hero, isConfirmed = true, paidActions = turn.hero(hero).hand.filterIndexed { i, _ -> i % 2 == 0 }
            .map { PlannedAction(ActionVerb.PLAY, it.primaryPhysicalId, target) } + PlannedAction.pass())
        return TurnPlaybackBuilder.withRebuiltPresentation(GameEngine.resolveTurn(turn, plan(HeroId.RHEN), plan(HeroId.ILSA), "break_$id"))
    }

    /** As lutas com mais texto na arena: três inimigos (faixas estreitas) e a Sentinela que cobre o Alfa. */
    @Test fun crowdedArenasKeepEveryLineWhole() {
        fun setup(id: String, enemies: List<EnemyKind>) = GameEngine.setupCombat("duo_break_$id", "a1", 77L, enemies, config = j5)
        val caravan = GameEngine.resolveTurn(setup("caravana", listOf(EnemyKind.LOBO_ALFA, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO)),
            HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "t1",
            autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA)).nextState
        val ravines = setup("ravinas", listOf(EnemyKind.LOBO_ALFA, EnemyKind.SENTINELA_LASCA))
        var current by mutableStateOf(caravan)
        var font by mutableFloatStateOf(1f)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, font)) {
                RessonanciaTheme { Box(Modifier.size(360.dp, 460.dp)) { BattlefieldStage(current, HeroId.RHEN, true) } }
            }
        }
        for ((name, state) in listOf("caravana" to caravan, "ravinas" to ravines)) for (scale in listOf(1f, 1.5f)) {
            compose.runOnIdle { current = state; font = scale }
            compose.waitForIdle()
            val labels = combatEnemyLabelsPt(state.enemies)
            snapshot("06-arena-$name" + if (scale > 1f) "-fonte15" else "")
            for (enemy in state.enemies) if (duoBreakLineFor(state, enemy, labels) != null) assertTextIsWhole("enemy-break:${enemy.instanceId}")
        }
    }

    @Test fun theBreakPlaysWithThePaintedSprites() {
        val cases = listOf(
            "matilha" to broken("matilha", listOf(EnemyKind.LOBO_ALFA, EnemyKind.ECO_LOBO)),
            "especial" to broken("especial", listOf(EnemyKind.SENTINELA_ANCESTRAL), charge = 2))
        var current by mutableStateOf(cases.first().second)
        var index by mutableIntStateOf(0)
        var font by mutableFloatStateOf(1f)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, font)) {
                RessonanciaTheme {
                    Box(Modifier.size(360.dp, 640.dp)) {
                        BattlePlaybackScreen(current, HeroId.RHEN, index, 1, false, {}, {}, {}, {}, {})
                    }
                }
            }
        }
        for ((name, result) in cases) for (scale in listOf(1f, 1.5f)) {
            val frames = CombatPresentation.frames(result)
            val frame = frames.first { it.event is CombatDomainEvent.EnemyBlowBroken }
            compose.runOnIdle { current = result; font = scale; index = 0 }
            compose.mainClock.advanceTimeByFrame()
            compose.runOnIdle { index = frame.index }
            compose.mainClock.advanceTimeBy(560)
            val suffix = if (scale > 1f) "-fonte15" else ""
            assertTextIsWhole("enemy-break:${result.presentationStartState!!.enemies.first().instanceId}")
            snapshot("04-quebra-$name$suffix")
        }
    }

    @Test fun theChargedSpecialKeepsItsCounterWholeInTheBossBar() {
        val state = GameEngine.setupCombat("duo_break_kael", "a1", 77L, listOf(EnemyKind.KAEL), bossOpeningCharge = 2, config = j5)
        val turn = generateSequence(state) { GameEngine.resolveTurn(it, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "t",
            autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA)).nextState }
            .take(6).first { DuoBreakRules.chargedEnemy(it) != null }
        val boss = turn.enemies.single()
        var font by mutableFloatStateOf(1f)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, font)) {
                RessonanciaTheme {
                    Box(Modifier.size(300.dp, 120.dp)) {
                        BossBarSlot(boss, turn.turnNumber, null, compact = true,
                            breakLine = duoBreakLineFor(turn, boss, combatEnemyLabelsPt(turn.enemies)), rules = j5)
                    }
                }
            }
        }
        for (scale in listOf(1f, 1.5f)) {
            compose.runOnIdle { font = scale }
            assertTextIsWhole("enemy-break:${boss.instanceId}")
            snapshot("05-kael-barra" + if (scale > 1f) "-fonte15" else "")
        }
    }
}

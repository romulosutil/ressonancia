package br.com.ressonancia.prototype.ui

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.model.ActionTarget
import br.com.ressonancia.core.model.ActionVerb
import br.com.ressonancia.core.model.CombatDomainEvent
import br.com.ressonancia.core.model.CombatPhase
import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.HeroTurnPlan
import br.com.ressonancia.core.model.PlannedAction
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.prototype.R
import br.com.ressonancia.prototype.ui.diorama.DioramaBiomeId
import br.com.ressonancia.prototype.ui.diorama.DioramaMood
import br.com.ressonancia.prototype.ui.diorama.DioramaSceneComposer
import br.com.ressonancia.prototype.ui.diorama.DioramaScenePlan
import br.com.ressonancia.prototype.ui.diorama.DioramaTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Visual validation of the Ruins 2.5D Diorama pilot across 3 distinct seeds and lens-attack depth. */
class DioramaRuinsVisualTest {
    @get:Rule val compose = createComposeRule()

    private fun capture(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        compose.waitForIdle()
        instrumentation.waitForIdleSync()
        Thread.sleep(160)
        val image = deviceScreenshot()
        val folder = File(instrumentation.targetContext.getExternalFilesDir(null), "diorama-ruinas").apply { mkdirs() }
        File(folder, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        image.recycle()
    }

    private fun findSeed(role: EnemyRole, enemyCount: Int, template: DioramaTemplate, mood: DioramaMood): Long {
        val poses = (0 until enemyCount).map { enemyGroundPose(it, enemyCount) }
        for (i in 1L..400L) {
            val seed = i * 7919L
            val plan = DioramaSceneComposer.compose(DioramaBiomeId.RUINS, role, poses, seed)
            if (plan.template == template && plan.mood == mood) return seed
        }
        error("No seed found for $template / $mood")
    }

    @Composable
    private fun DioramaStageHarness(
        state: br.com.ressonancia.core.model.CombatState,
        plan: DioramaScenePlan,
        reduced: Boolean,
        frame: BattleFrame? = null,
        progress: () -> Float = { 0f },
        title: String
    ) {
        RessonanciaTheme {
            val world = LocalWorldVisualTheme.current
            var groundBaseline by remember(plan.seed) { mutableFloatStateOf(0f) }
            Box(Modifier.fillMaxSize().background(world.background)) {
                BattleSceneBackdrop(
                    resource = R.drawable.bg_ato4_ruinas_sentinela,
                    label = title,
                    groundY = groundBaseline,
                    modifier = Modifier.fillMaxSize(),
                    reducedMotion = reduced,
                    dioramaPlan = plan
                )
                Column(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(world.background.copy(alpha = 0.55f), GameShapes.Panel)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(title, color = world.accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    BattlefieldStage(
                        state = state,
                        activeHeroId = HeroId.RHEN,
                        reducedMotionEnabled = reduced,
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        frame = frame,
                        progress = progress,
                        playbackMode = frame != null,
                        bossBarInStage = false,
                        backdropRes = R.drawable.bg_ato4_ruinas_sentinela,
                        dioramaPlan = plan,
                        onGroundBaseline = { if (it > 0f) groundBaseline = it }
                    )
                    // Lower hand area left unobstructed so screenshots prove continuous floor behind cards
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(144.dp)
                            .background(Color.Black.copy(alpha = 0.24f), GameShapes.Panel)
                            .padding(12.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Text("Área da mão de cartas sobre o piso contínuo", color = world.text.copy(alpha = 0.72f), fontSize = 12.sp)
                    }
                }
            }
        }
    }

    @Test
    fun seed1OpenCourtyardMistDawnWithThreeEnemies() {
        val state = GameEngine.setupCombat(
            "diorama-seed-1", "a4", 42L,
            listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO, EnemyKind.SENTINELA_LASCA)
        )
        val seed = findSeed(EnemyRole.COMUM, 3, DioramaTemplate.OPEN_COURTYARD, DioramaMood.MIST_DAWN)
        val plan = DioramaSceneComposer.planFor(R.drawable.bg_ato4_ruinas_sentinela, state.enemies, state.combatId, seed)!!
        compose.setContent {
            DioramaStageHarness(state, plan, reduced = false, title = "Ruínas · Pátio (Névoa)")
        }
        compose.onNodeWithTag("combat-background").assertIsDisplayed()
        assertTrue(plan.midProps.isNotEmpty())
        capture("diorama-ruins-seed1-courtyard")
    }

    @Test
    fun composerGuardrailsHoldAcross100Seeds() {
        val poses2 = listOf(enemyGroundPose(0, 2), enemyGroundPose(1, 2))
        val first = DioramaSceneComposer.compose(DioramaBiomeId.RUINS, EnemyRole.COMUM, poses2, seed = 20261130L)
        val same = DioramaSceneComposer.compose(DioramaBiomeId.RUINS, EnemyRole.COMUM, poses2, seed = 20261130L)
        assertEquals(first, same)

        val templates = mutableSetOf<DioramaTemplate>()
        val moods = mutableSetOf<DioramaMood>()
        for (i in 1L..100L) {
            val seed = i * 1_047_29L + 17L
            for (count in 1..3) {
                val poses = (0 until count).map { enemyGroundPose(it, count) }
                val role = if (count == 1 && i % 3L == 0L) EnemyRole.ELITE else EnemyRole.COMUM
                val plan = DioramaSceneComposer.compose(DioramaBiomeId.RUINS, role, poses, seed)
                val violations = DioramaSceneComposer.validate(plan, poses)
                assertTrue("Guardrail violations seed=$seed count=$count: $violations", violations.isEmpty())
                templates += plan.template
                moods += plan.mood
            }
        }
        assertEquals(DioramaTemplate.entries.toSet(), templates)
        assertEquals(DioramaMood.entries.toSet(), moods)

        val state = GameEngine.setupCombat("ruins-gate", "a4", 42L, listOf(EnemyKind.SENTINELA_LASCA))
        val ruinsPlan = DioramaSceneComposer.planFor(R.drawable.bg_ato4_ruinas_sentinela, state.enemies, state.combatId)
        assertNotNull(ruinsPlan)
        assertNotEquals(0L, ruinsPlan!!.seed)
        assertNull(DioramaSceneComposer.planFor(R.drawable.bg_vila_combat, state.enemies, state.combatId))
        assertNull(DioramaSceneComposer.planFor(R.drawable.bg_kael_arena_v2, state.enemies, state.combatId))
    }

    @Test
    fun seed2BrokenColonnadeEmberAshWithLensAttack() {
        val state = GameEngine.setupCombat(
            "diorama-seed-2", "a4", 99L,
            listOf(EnemyKind.ECO_LOBO, EnemyKind.SENTINELA_LASCA)
        )
        val turn = GameEngine.resolveTurn(
            state,
            HeroTurnPlan(HeroId.RHEN, paidActions = emptyList()),
            HeroTurnPlan(HeroId.ILSA, paidActions = emptyList())
        )
        val frame = CombatPresentation.frames(turn).first { it.event is CombatDomainEvent.DamageDealtToHero }
        val seed = findSeed(EnemyRole.COMUM, 2, DioramaTemplate.BROKEN_COLONNADE, DioramaMood.EMBER_ASH)
        val plan = DioramaSceneComposer.planFor(R.drawable.bg_ato4_ruinas_sentinela, state.enemies, state.combatId, seed)!!
        compose.mainClock.autoAdvance = false
        compose.setContent {
            DioramaStageHarness(
                state = frame.before,
                plan = plan,
                reduced = false,
                frame = frame,
                progress = { 0.54f },
                title = "Ruínas · Colunata (Brasa · Bote na lente)"
            )
        }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag("combat-background").assertIsDisplayed()
        capture("diorama-ruins-seed2-colonnade-attack")
    }

    @Test
    fun seed3AltarSanctumDeepEclipseWithEliteSentinel() {
        val base = GameEngine.setupCombat(
            "diorama-seed-3", "a4", 77L,
            listOf(EnemyKind.SENTINELA_ANCESTRAL)
        )
        val state = base.copy(enemies = base.enemies.map { it.copy(charge = 2) })
        val seed = findSeed(EnemyRole.ELITE, 1, DioramaTemplate.ALTAR_SANCTUM, DioramaMood.DEEP_ECLIPSE)
        val plan = DioramaSceneComposer.planFor(R.drawable.bg_ato4_ruinas_sentinela, state.enemies, state.combatId, seed)!!
        compose.setContent {
            DioramaStageHarness(state, plan, reduced = false, title = "Ruínas · Altar (Eclipse · Elite)")
        }
        compose.onNodeWithTag("combat-background").assertIsDisplayed()
        capture("diorama-ruins-seed3-altar-eclipse")
    }

    @Test
    fun reducedMotionKeepsFullSceneAndLightingStatic() {
        val state = GameEngine.setupCombat(
            "diorama-reduced", "a4", 12L,
            listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO)
        )
        val seed = findSeed(EnemyRole.COMUM, 2, DioramaTemplate.OPEN_COURTYARD, DioramaMood.MIST_DAWN)
        val plan = DioramaSceneComposer.planFor(R.drawable.bg_ato4_ruinas_sentinela, state.enemies, state.combatId, seed)!!
        compose.mainClock.autoAdvance = false
        compose.setContent {
            DioramaStageHarness(state, plan, reduced = true, title = "Ruínas · Movimento Reduzido")
        }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag("combat-background").assertIsDisplayed()
        capture("diorama-ruins-reduced-motion")
    }
}

package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.prototype.R
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * 0.4.0 enemy immersion at 360x640 dp (packages B, C, G): glow layer, Carga ring, special-intention telegraph (banner, vignette, markers),
 * ambient particles and the ash dissolve. Frames are driven with the manual test clock; screenshots go to
 * `files/immersion-evidence` of the app (the validation notes list how they were pulled).
 */
class EnemyImmersionVisualTest {
    @get:Rule val compose = createComposeRule()

    private fun capture(name: String) {
        compose.waitForIdle()
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        try {
            val folder = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "immersion-evidence").apply { mkdirs() }
            File(folder, "$name.png").outputStream().use { image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        } finally { image.recycle() }
    }

    private fun combat(vararg kinds: EnemyKind, charge: Int = 0, special: Boolean = false, hp: Map<Int, Int> = emptyMap()): CombatState {
        val setup = GameEngine.setupCombat("immersion-visual", "a1", 42L, kinds.toList())
        val enemies = setup.enemies.mapIndexed { index, enemy ->
            val carga = enemy.kind == EnemyKind.KAEL || enemy.kind == EnemyKind.SENTINELA_ANCESTRAL
            enemy.copy(hp = hp[index] ?: enemy.hp, charge = if (carga) charge else 0, currentIntention = if (special && carga) EnemyIntention(
                if (enemy.kind == EnemyKind.KAEL) "kael_juizo" else "sentinela_ancestral_marco",
                if (enemy.kind == EnemyKind.KAEL) "Juízo das Cinzas" else "Marco Ancestral", isSpecial = true,
                targetRule = IntentionTargetRule.HIGHEST_HP_AND_OTHER, damageComponents = listOf(
                    AnnouncedDamageComponent(HeroId.ILSA, 14), AnnouncedDamageComponent(HeroId.RHEN, 8))) else enemy.currentIntention)
        }
        return setup.copy(enemies = enemies)
    }

    private fun show(
        state: State<CombatState>, backdrop: Int, reduced: Boolean, telegraphs: Boolean = true,
        playEnemyArrival: Boolean = false
    ) {
        compose.setContent { RessonanciaTheme {
            val world = LocalWorldVisualTheme.current
            val style = world.assets.ambientParticleStyle(backdrop)
            var floorY by remember { mutableFloatStateOf(0f) }
            Box(Modifier.size(360.dp, 640.dp).background(world.background)) {
                BattleSceneBackdrop(backdrop, null, floorY, Modifier.fillMaxSize(), world.assets.combatGroundFraction(backdrop), reduced)
                Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Spacer(Modifier.height(44.dp))
                    BattlefieldStage(state.value, HeroId.RHEN, reduced, Modifier.fillMaxWidth().weight(1f),
                        ambient = style, telegraphs = telegraphs, floor = ArenaGround.of(backdrop),
                        onGroundBaseline = { floorY = it }, playEnemyArrival = playEnemyArrival)
                    Spacer(Modifier.height(190.dp))
                }
            }
        } }
    }

    @Test fun validHoverAndPartnerResonanceRemainVisibleWithoutMotionAtLargeFont() {
        val state = combat(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO)
        val id = state.enemies.first().instanceId
        val valid = mutableStateOf(false)
        val guarded = mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val density = androidx.compose.ui.platform.LocalDensity.current.density
            CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density, 1.5f)) {
                RessonanciaTheme {
                    // PixelCopy on API 26 retains the destination beneath translucent pixels.
                    // Provide the same opaque surface as the battle screen.
                    Box(Modifier.size(360.dp, 640.dp).background(LocalWorldVisualTheme.current.background)) {
                        val combat = if (guarded.value) state.copy(ilsa = state.ilsa.copy(guard = 8)) else state
                        BattlefieldStage(combat, HeroId.RHEN, true, Modifier.fillMaxSize(),
                            highlightedEnemyId = id, isValidHover = valid.value, partnerArmed = valid.value,
                            draggedElement = androidx.compose.ui.graphics.Color.Cyan)
                    }
                }
            }
        }
        // Allow measurement of the overhead labels and ground baseline to settle.
        compose.mainClock.advanceTimeBy(320)
        val portrait = compose.onNodeWithTag("battle-hero:ILSA").assertIsDisplayed()
        val sprite = compose.onNodeWithTag("enemy-sprite:$id").assertIsDisplayed()
        val beforePortrait = portrait.captureToImage().asAndroidBitmap()
        val beforeSprite = sprite.captureToImage().asAndroidBitmap()
        compose.runOnIdle { valid.value = true }
        compose.mainClock.advanceTimeBy(320)
        val afterPortrait = portrait.captureToImage().asAndroidBitmap()
        val afterSprite = sprite.captureToImage().asAndroidBitmap()
        assertFalse(beforePortrait.sameAs(afterPortrait))
        assertFalse(beforeSprite.sameAs(afterSprite))
        compose.mainClock.advanceTimeBy(800)
        val laterSprite = sprite.captureToImage().asAndroidBitmap()
        val laterPortrait = portrait.captureToImage().asAndroidBitmap()
        val folder = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "immersion-evidence")
        folder.mkdirs()
        for ((name, image) in listOf("alvo-parceiro" to afterSprite, "alvo-parceiro-estavel" to laterSprite,
            "retrato-parceiro" to afterPortrait, "retrato-parceiro-estavel" to laterPortrait)) {
            File(folder, "$name.png").outputStream().use { image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
        assertTrue("A iluminação do alvo deve permanecer estática", afterSprite.sameAs(laterSprite))
        assertTrue("O elo dos retratos deve permanecer estático", afterPortrait.sameAs(laterPortrait))
        compose.runOnIdle { guarded.value = true }
        compose.mainClock.advanceTimeBy(320)
        assertFalse(afterPortrait.sameAs(portrait.captureToImage().asAndroidBitmap()))
        compose.onNodeWithTag("ambient-particles").assertDoesNotExist()
    }

    @Test fun kaelCarga2ShowsTheRingAndTheGlowWithoutTheJuizoSignals() {
        val state = mutableStateOf(combat(EnemyKind.KAEL, charge = 2))
        compose.mainClock.autoAdvance = false
        show(state, R.drawable.bg_kael_arena_v2, reduced = false)
        compose.mainClock.advanceTimeBy(1500)
        val id = state.value.enemies.single().instanceId
        compose.onNodeWithTag("enemy-charge-ring:$id", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("ambient-particles", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("special-vignette", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("special-banner", useUnmergedTree = true).assertDoesNotExist()
        capture("kael-carga-2-de-3")
    }

    @Test fun juizoAnnouncedSweepsABannerOnceThenKeepsVignetteAndMarkers() {
        val state = mutableStateOf(combat(EnemyKind.KAEL, charge = 3, special = true))
        compose.mainClock.autoAdvance = false
        show(state, R.drawable.bg_kael_arena_v2, reduced = false)
        compose.mainClock.advanceTimeBy(900)
        compose.onNodeWithTag("special-banner", useUnmergedTree = true).assertExists()
        capture("kael-juizo-faixa")
        compose.mainClock.advanceTimeBy(1600)
        compose.onNodeWithTag("special-banner", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("special-vignette", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("special-target:ILSA", useUnmergedTree = true).assertExists()
            .assertContentDescriptionContains("alvo principal", substring = true)
        compose.onNodeWithTag("special-target:RHEN", useUnmergedTree = true).assertExists()
            .assertContentDescriptionContains("secundário", substring = true)
        capture("kael-juizo-vinheta-marcadores")
        // The banner plays once per reveal: more time and recomposition do not bring it back.
        compose.mainClock.advanceTimeBy(3000)
        compose.onNodeWithTag("special-banner", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun juizoUnderReducedMotionIsStaticAndHasNoParticles() {
        val state = mutableStateOf(combat(EnemyKind.KAEL, charge = 3, special = true))
        compose.mainClock.autoAdvance = false
        show(state, R.drawable.bg_kael_arena_v2, reduced = true)
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithTag("special-banner", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("special-vignette", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("ambient-particles", useUnmergedTree = true).assertDoesNotExist()
        capture("kael-juizo-movimento-reduzido-faixa")
        val before = compose.onRoot().captureToImage().asAndroidBitmap()
        compose.mainClock.advanceTimeBy(1200)
        val during = compose.onRoot().captureToImage().asAndroidBitmap()
        assertTrue("reduced motion draws a static scene (banner, vignette, glow, ring): no frame may change", before.sameAs(during))
        compose.mainClock.advanceTimeBy(2500)
        compose.onNodeWithTag("special-banner", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("special-vignette", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("special-target:ILSA", useUnmergedTree = true).assertExists()
        capture("kael-juizo-movimento-reduzido-vinheta")
        before.recycle(); during.recycle()
    }

    @Test fun cancelledJuizoDropsEveryTelegraphSignal() {
        val state = mutableStateOf(combat(EnemyKind.KAEL, charge = 3, special = true))
        compose.mainClock.autoAdvance = false
        show(state, R.drawable.bg_kael_arena_v2, reduced = false)
        compose.mainClock.advanceTimeBy(2600)
        compose.onNodeWithTag("special-vignette", useUnmergedTree = true).assertExists()
        compose.runOnIdle { state.value = state.value.copy(enemies = state.value.enemies.map {
            it.copy(isControlledThisTurn = true, currentIntention = it.currentIntention.copy(isCancelled = true)) }) }
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithTag("special-vignette", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("special-target:ILSA", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("special-target:RHEN", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun act4EliteShowsGlowRingAndEmbers() {
        val state = mutableStateOf(combat(EnemyKind.SENTINELA_ANCESTRAL, charge = 2))
        compose.mainClock.autoAdvance = false
        show(state, R.drawable.bg_ato4_ruinas_sentinela, reduced = false)
        compose.mainClock.advanceTimeBy(1800)
        compose.onNodeWithTag("ambient-particles", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("enemy-charge-ring:${state.value.enemies.single().instanceId}", useUnmergedTree = true).assertExists()
        capture("ato4-sentinela-ancestral-brilho")
    }

    @Test fun waitingWolvesGlowAndKeepTheirFloorAndTargetPositions() {
        val state = mutableStateOf(combat(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO))
        compose.mainClock.autoAdvance = false
        show(state, R.drawable.bg_ato2_estrada_brasas, reduced = false)
        compose.mainClock.advanceTimeBy(300)
        state.value.enemies.forEach { compose.onNodeWithTag("enemy-sprite:${it.instanceId}").assertExists() }
        val bounds = state.value.enemies.map { compose.onNodeWithTag("enemy-sprite:${it.instanceId}").fetchSemanticsNode().boundsInRoot }
        compose.mainClock.advanceTimeBy(1000)
        capture("lobos-brilho-a")
        compose.mainClock.advanceTimeBy(900)
        capture("lobos-brilho-b")
        state.value.enemies.forEachIndexed { i, enemy ->
            assertEquals("the resting figure keeps its target position", bounds[i],
                compose.onNodeWithTag("enemy-sprite:${enemy.instanceId}").fetchSemanticsNode().boundsInRoot)
        }
    }

    @Test fun wolvesApproachInSequenceAndTheirGroundEffectsSettle() {
        val state = mutableStateOf(combat(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO))
        compose.mainClock.autoAdvance = false
        show(state, R.drawable.bg_vila_combat, reduced = false, playEnemyArrival = true)
        val firstGround = compose.onNodeWithTag("enemy-ground-contact:${state.value.enemies[0].instanceId}", useUnmergedTree = true)
        val secondGround = compose.onNodeWithTag("enemy-ground-contact:${state.value.enemies[1].instanceId}", useUnmergedTree = true)
        compose.mainClock.advanceTimeBy(65)
        firstGround.assertExists()
        capture("matilha-01-rastro")
        compose.mainClock.advanceTimeBy(210)
        capture("matilha-02-aproximacao")
        compose.mainClock.advanceTimeBy(235)
        secondGround.assertExists()
        capture("matilha-03-contato")
        compose.mainClock.advanceTimeBy(370)
        firstGround.assertDoesNotExist()
        secondGround.assertDoesNotExist()
        capture("matilha-04-em-posicao")
    }

    @Test fun reducedMotionShowsThePackAlreadyGrounded() {
        val state = mutableStateOf(combat(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO))
        compose.mainClock.autoAdvance = false
        show(state, R.drawable.bg_vila_combat, reduced = true, playEnemyArrival = true)
        compose.mainClock.advanceTimeBy(96)
        for (enemy in state.value.enemies) {
            compose.onNodeWithTag("enemy-sprite:${enemy.instanceId}").assertExists()
            compose.onNodeWithTag("enemy-ground-contact:${enemy.instanceId}", useUnmergedTree = true).assertDoesNotExist()
        }
        capture("matilha-movimento-reduzido")
    }

    @Test fun defeatedEnemyDissolvesIntoAshThenKeepsTheFadedDefeatedLook() {
        val alive = combat(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO)
        val state = mutableStateOf(alive)
        compose.mainClock.autoAdvance = false
        show(state, R.drawable.bg_vila_combat, reduced = false)
        compose.mainClock.advanceTimeBy(200)
        val victim = alive.enemies[0].instanceId
        compose.runOnIdle { state.value = alive.copy(enemies = alive.enemies.mapIndexed { i, e -> if (i == 0) e.copy(hp = 0) else e }) }
        compose.mainClock.advanceTimeBy(200)
        capture("derrota-dissolve-a")
        compose.mainClock.advanceTimeBy(160)
        capture("derrota-dissolve-b")
        compose.mainClock.advanceTimeBy(1200)
        compose.onNodeWithText("Vencido", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("enemy-sprite:$victim").assertExists()
        capture("derrota-final")
    }

    @Test fun defeatUnderReducedMotionIsAPlainFade() {
        val alive = combat(EnemyKind.SENTINELA_LASCA)
        val state = mutableStateOf(alive)
        compose.mainClock.autoAdvance = false
        show(state, R.drawable.bg_rastros_combat, reduced = true)
        compose.mainClock.advanceTimeBy(200)
        compose.runOnIdle { state.value = alive.copy(enemies = alive.enemies.map { it.copy(hp = 0) }) }
        compose.mainClock.advanceTimeBy(300)
        capture("derrota-movimento-reduzido")
        compose.mainClock.advanceTimeBy(1200)
        compose.onNodeWithText("Vencido", useUnmergedTree = true).assertExists()
    }

    @Test fun enemyAlreadyDefeatedWhenTheScreenOpensStartsFaded() {
        val dead = combat(EnemyKind.SENTINELA_LASCA, hp = mapOf(0 to 0))
        val state = mutableStateOf(dead)
        compose.mainClock.autoAdvance = false
        show(state, R.drawable.bg_rastros_combat, reduced = false)
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("Vencido", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("enemy-charge-ring:${dead.enemies.single().instanceId}", useUnmergedTree = true).assertDoesNotExist()
    }

    private fun hitFrame(kind: EnemyKind): BattleFrame {
        val start = GameEngine.setupCombat("immersion-hit", "a1", 42L, listOf(kind))
        val attack = start.rhen.hand.first { it.cardType == CardType.ATTACK }
        val result = GameEngine.resolveTurn(start, HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, attack.primaryPhysicalId, ActionTarget.EnemyTarget(start.enemies[0].instanceId)))), HeroTurnPlan(HeroId.ILSA))
        return CombatPresentation.frames(result).first { it.event is CombatDomainEvent.DamageDealtToEnemy }
    }

    private fun showHit(frame: BattleFrame, progress: State<Float>, backdrop: Int, reduced: Boolean = false) {
        compose.setContent { RessonanciaTheme {
            val world = LocalWorldVisualTheme.current
            Box(Modifier.size(360.dp, 640.dp).background(world.background)) {
                BattleSceneBackdrop(backdrop, null, 0f, Modifier.fillMaxSize(), world.assets.combatGroundFraction(backdrop))
                Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Spacer(Modifier.height(44.dp))
                    BattlefieldStage(if (progress.value >= BATTLE_IMPACT) frame.after else frame.before, HeroId.RHEN, reduced,
                        Modifier.fillMaxWidth().weight(1f), frame = frame, progress = { progress.value }, motionRunning = false,
                        ambient = world.assets.ambientParticleStyle(backdrop))
                    Spacer(Modifier.height(190.dp))
                }
            }
        } }
    }

    private fun hitCapture(kind: EnemyKind, backdrop: Int, name: String, progressAt: Float = .66f) {
        val frame = hitFrame(kind)
        val progress = mutableFloatStateOf(progressAt)
        compose.mainClock.autoAdvance = false
        showHit(frame, progress, backdrop)
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithTag("enemy-sprite:${frame.after.enemies[0].instanceId}").assertExists()
        capture(name)
    }

    @Test fun woflHitRecoilsQuickly() = hitCapture(EnemyKind.ECO_LOBO, R.drawable.bg_vila_combat, "ferido-eco-lobo")
    @Test fun stoneHitBarelyMovesAndThrowsChips() = hitCapture(EnemyKind.SENTINELA_LASCA, R.drawable.bg_rastros_combat, "ferido-sentinela-lasca-lascas")
    @Test fun kaelHitStaggersWithSparks() = hitCapture(EnemyKind.KAEL, R.drawable.bg_kael_arena_v2, "kael-ferido-faiscas")

    private fun defeatCapture(kind: EnemyKind, backdrop: Int) {
        val alive = combat(kind, charge = 1)
        val state = mutableStateOf(alive)
        compose.mainClock.autoAdvance = false
        show(state, backdrop, reduced = false)
        compose.mainClock.advanceTimeBy(200)
        compose.runOnIdle { state.value = alive.copy(enemies = alive.enemies.map { it.copy(hp = 0) }) }
        val duration = EnemyVisualRegistry.of(kind).personality.defeat.durationMs
        compose.mainClock.advanceTimeBy((duration * .22).toLong())
        capture("derrota-${kind.name.lowercase()}-inicio")
        compose.mainClock.advanceTimeBy((duration * .38).toLong())
        capture("derrota-${kind.name.lowercase()}-meio")
        compose.mainClock.advanceTimeBy(duration.toLong())
        compose.onNodeWithText("Vencido", useUnmergedTree = true).assertExists()
    }

    @Test fun stoneDefeatCrumblesIntoBlocks() = defeatCapture(EnemyKind.SENTINELA_LASCA, R.drawable.bg_rastros_combat)
    @Test fun kaelDefeatShowsLightCracksFirst() = defeatCapture(EnemyKind.KAEL, R.drawable.bg_kael_arena_v2)
}

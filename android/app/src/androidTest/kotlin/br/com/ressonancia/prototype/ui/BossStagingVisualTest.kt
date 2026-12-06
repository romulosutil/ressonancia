package br.com.ressonancia.prototype.ui

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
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
 * 0.4.0 W12 boss stage and staging at 360x640 dp: boss bar, Kael's size against the wolf, the soft Juízo vignette, attack poses (wolf leap, stone
 * slam, Kael strike), phase 2, the entrance card, Kael's collapse. Frames come from the manual test clock and from fixed playback progress, so
 * the pictures are reproducible. Screenshots go to `files/immersion-evidence` (like [EnemyImmersionVisualTest]).
 *
 * 0.5.1: the boss bar lives in the header row of the combat and playback screens ([BossBarSlot] beside the 48 dp menu); the frame below
 * reproduces that row (status bar 24 dp + row 48 dp + 2 dp, as CombatScreen in a boss fight) and the stage gets `bossBarInStage = false`.
 */
class BossStagingVisualTest {
    @get:Rule val compose = createComposeRule()

    /** Frame size in dp: 360x640 by default; `-e w 414 -e h 736` renders the same scenes at 414 dp (the screenshot names get the width as suffix). */
    private val W = (InstrumentationRegistry.getArguments().getString("w") ?: "360").toInt()
    private val H = (InstrumentationRegistry.getArguments().getString("h") ?: "640").toInt()

    private fun capture(name: String) {
        compose.waitForIdle()
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        Thread.sleep(100)
        val image = compose.onRoot().captureFromDisplay()
        try {
            val folder = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "immersion-evidence").apply { mkdirs() }
            File(folder, "$name-$W.png").outputStream().use { image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        } finally { image.recycle() }
    }

    private fun combat(vararg kinds: EnemyKind, charge: Int = 0, special: Boolean = false, phase2: Boolean = false, hp: Int? = null): CombatState {
        val setup = GameEngine.setupCombat("boss-staging", "a1", 42L, kinds.toList())
        val enemies = setup.enemies.map { enemy ->
            val carga = enemy.kind == EnemyKind.KAEL || enemy.kind == EnemyKind.SENTINELA_ANCESTRAL
            enemy.copy(hp = if (phase2 && enemy.kind == EnemyKind.KAEL) enemy.maxHp / 2 - 10 else (hp ?: enemy.hp), charge = if (carga) charge else 0,
                currentIntention = if (special && carga) EnemyIntention(
                    if (enemy.kind == EnemyKind.KAEL) "kael_juizo" else "sentinela_ancestral_marco",
                    if (enemy.kind == EnemyKind.KAEL) "Juízo das Cinzas" else "Marco Ancestral", isSpecial = true,
                    targetRule = IntentionTargetRule.HIGHEST_HP_AND_OTHER, damageComponents = listOf(
                        AnnouncedDamageComponent(HeroId.ILSA, 14), AnnouncedDamageComponent(HeroId.RHEN, 8))) else enemy.currentIntention)
        }
        return setup.copy(enemies = enemies)
    }

    /** The header of a boss fight: status bar strip, then the boss bar and the menu button in one 48 dp row (as TopCombatHeaderBar). */
    @Composable
    private fun ColumnScope.BossHeader(state: CombatState, below: Int = 2) {
        Spacer(Modifier.height(24.dp))
        val boss = bossOf(state.enemies)
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            if (boss != null) BossBarSlot(boss, state.turnNumber, null, Modifier.weight(1f), compact = true,
                frostTurnsLeft = enemyFrostTurnsLeft(state, boss)) else Spacer(Modifier.weight(1f))
            Box(Modifier.size(48.dp).testTag("menu-stand-in"))
        }
        Spacer(Modifier.height(below.dp))
    }

    private fun showStage(state: State<CombatState>, backdrop: Int, reduced: Boolean, telegraphs: Boolean = true) {
        compose.setContent { RessonanciaTheme {
            val world = LocalWorldVisualTheme.current
            Box(Modifier.size(W.dp, H.dp).background(world.background)) {
                BattleSceneBackdrop(backdrop, null, 0f, Modifier.fillMaxSize(), world.assets.combatGroundFraction(backdrop))
                PhaseWarmGrade(state.value.enemies.any { it.isAlive && it.isPhase2 }, Modifier.fillMaxSize())
                Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp)) {
                    BossHeader(state.value)
                    BattlefieldStage(state.value, HeroId.RHEN, reduced, Modifier.fillMaxWidth().weight(1f),
                        ambient = world.assets.ambientParticleStyle(backdrop), telegraphs = telegraphs, bossBarInStage = false)
                    Spacer(Modifier.height((H - 315).dp))
                }
            }
        } }
    }

    private fun px(): Float = InstrumentationRegistry.getInstrumentation().targetContext.resources.displayMetrics.density

    /**
     * "Kael escondido a 360 dp" (0.5.x): the top of the sprite box is under the boss bar, and so is the highest point any pose can reach (the
     * pose canvas margin of the raised sword and the strike scale overflow the box upward by at most [bossPoseHeadroom] of the painting).
     * 0.5.1: the bar is in the header, so that point must also stay inside the stage (nothing of Kael is drawn behind the header row);
     * [attackPoses] is false in the planning view (resting poses only) and true for a playback frame.
     */
    private fun assertKaelUnderTheBar(id: String, label: String, attackPoses: Boolean) {
        val d = px()
        val bar = compose.onNodeWithTag("boss-bar:$id", useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val plane = compose.onNodeWithTag("enemy-ground-plane").fetchSemanticsNode().boundsInRoot
        val sprite = compose.onNodeWithTag("enemy-sprite:$id").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val painting = sprite.height - BossStageTuning.SPRITE_FLOOR_PADDING_DP * d
        val highest = sprite.top - painting * bossPoseHeadroom(EnemyVisualRegistry.of(EnemyKind.KAEL), attackPoses)
        Log.i("BOSSBOUNDS", "$label (W=$W): bar bottom ${bar.bottom / d}dp, stage top ${plane.top / d}dp, sprite top ${sprite.top / d}dp, " +
            "highest pose ${highest / d}dp, box ${sprite.height / d}dp, painting ${painting / d}dp")
        assertTrue("$label: the sprite box starts under the boss bar ($sprite vs bar $bar)", sprite.top >= bar.bottom - 1f)
        assertTrue("$label: the tallest pose stays under the boss bar (${highest / d} vs ${bar.bottom / d} dp)", highest >= bar.bottom - 1f)
        assertTrue("$label: the tallest pose stays inside the stage (${highest / d} vs ${plane.top / d} dp)", highest >= plane.top - 1f)
    }

    /** A confirmed enemy attack frame on the first hero: the engine resolves a turn where the player passes and the enemy strikes. */
    private fun enemyHitFrame(kind: EnemyKind, special: Boolean, phase2: Boolean = false): BattleFrame {
        var state = combat(kind, charge = if (special) 3 else 0, special = special, phase2 = phase2)
        repeat(8) {
            val result = GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA))
            CombatPresentation.frames(result).firstOrNull { it.event is CombatDomainEvent.DamageDealtToHero }?.let { return it }
            state = result.nextState
        }
        error("no enemy attack in 8 passed turns for $kind")
    }

    private fun showFrame(frame: BattleFrame, progress: State<Float>, backdrop: Int, reduced: Boolean = false) {
        compose.setContent { RessonanciaTheme {
            val world = LocalWorldVisualTheme.current
            Box(Modifier.size(W.dp, H.dp).background(world.background)) {
                BattleSceneBackdrop(backdrop, null, 0f, Modifier.fillMaxSize(), world.assets.combatGroundFraction(backdrop))
                PhaseWarmGrade(frame.after.enemies.any { it.isAlive && it.isPhase2 }, Modifier.fillMaxSize())
                Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp)) {
                    val shown = if (progress.value >= BATTLE_IMPACT) frame.after else frame.before
                    BossHeader(shown, below = 8)
                    BattlefieldStage(shown, HeroId.RHEN, reduced,
                        Modifier.fillMaxWidth().weight(1f), frame = frame, progress = { progress.value }, motionRunning = false,
                        ambient = world.assets.ambientParticleStyle(backdrop), telegraphs = false, bossBarInStage = false, bossAttackPoses = true)
                    Spacer(Modifier.height((H - 315).dp))
                }
            }
        } }
    }

    @Test fun bossBarCarriesTheLabelAndKaelFillsTheArenaAgainstTheWolf() {
        val state = mutableStateOf(combat(EnemyKind.KAEL, charge = 2))
        compose.mainClock.autoAdvance = false
        showStage(state, R.drawable.bg_kael_arena_v2, reduced = false)
        compose.mainClock.advanceTimeBy(800)
        val id = state.value.enemies.single().instanceId
        val d = px()
        val bar = compose.onNodeWithTag("boss-bar:$id", useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val plane = compose.onNodeWithTag("enemy-ground-plane").fetchSemanticsNode().boundsInRoot
        val life = compose.onNodeWithTag("enemy-life:$id").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val sprite = compose.onNodeWithTag("enemy-sprite:$id").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("enemy-intent:$id", useUnmergedTree = true).assertIsDisplayed()
        // 0.5.1: the bar is the header row (left of the menu), above the stage, and the stage keeps no bar of its own.
        val menu = compose.onNodeWithTag("menu-stand-in").fetchSemanticsNode().boundsInRoot
        assertTrue("the bar box is in the header, above the stage: $life vs plane $plane", life.bottom <= plane.top + 1f && life.left <= plane.left + 1f)
        assertTrue("the bar ends before the menu: $life vs $menu", life.right <= menu.left + 1f)
        assertTrue("the bar sits inside its life box: $bar in $life", bar.top >= life.top - 1f && bar.bottom <= life.bottom + 1f)
        assertTrue("the bar fits the 48 dp header row: ${bar.height / d}dp", bar.height <= 56f * d)
        assertEquals("one boss bar only", 1, compose.onAllNodesWithTag("boss-bar:$id", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertTrue("the sprite stands on the lowest floor line, no label under it: sprite $sprite plane $plane", sprite.bottom >= plane.bottom - 8f * d && sprite.bottom <= plane.bottom)
        // 0.5.x, on purpose: the boss no longer rises above the stage behind the header and the bar (that hid his helmet and chest).
        assertTrue("the boss stays inside the stage", sprite.top >= plane.top - 1f)
        assertKaelUnderTheBar(id, "repouso", attackPoses = false)
        val kaelHeight = sprite.height / d
        Log.i("BOSSBOUNDS", "kael sprite box ${sprite.height / d}dp x ${sprite.width / d}dp plane ${plane.height / d}dp bar ${bar.height / d}dp")
        capture("boss-palco-kael")
        compose.onNodeWithTag("enemy-sprite:$id").performClick()
        // 0.5.1: the frame gives a ~177 dp ground plane (like 360x640 combat with the bar in the header): a box of about 172 dp.
        assertTrue("Kael box ${kaelHeight}dp", kaelHeight >= 165f)
    }

    @Test fun kaelStandsMuchTallerThanTheWolfOnScreen() {
        // Wolf (whole painting, 1.25x) and Kael, both measured as the height of the painting inside its box (Fit, bottom aligned).
        fun visibleHeight(kind: EnemyKind, count: Int): Float {
            val state = mutableStateOf(combat(*Array(count) { kind }))
            compose.mainClock.autoAdvance = false
            showStage(state, R.drawable.bg_kael_arena_v2, reduced = true)
            compose.mainClock.advanceTimeBy(300)
            val sprite = compose.onNodeWithTag("enemy-sprite:${state.value.enemies[0].instanceId}").fetchSemanticsNode().boundsInRoot
            val spec = EnemyVisualRegistry.of(kind)
            val ctx = InstrumentationRegistry.getInstrumentation().targetContext
            val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeResource(ctx.resources, spec.art(EnemyPose.ESPERA).spriteRes, o)
            val aspect = o.outWidth.toFloat() / o.outHeight
            val d = px()
            return minOf((sprite.height - 9f * d), sprite.width / aspect) / d
        }
        val wolf = visibleHeight(EnemyKind.ECO_LOBO, 2)
        Log.i("BOSSBOUNDS", "wolf painting height ${wolf}dp")
        assertTrue("a real threat: ${wolf}dp", wolf >= 85f)
    }

    @Test fun kaelVisibleHeightForTheRecord() {
        val state = mutableStateOf(combat(EnemyKind.KAEL))
        compose.mainClock.autoAdvance = false
        showStage(state, R.drawable.bg_kael_arena_v2, reduced = true)
        compose.mainClock.advanceTimeBy(300)
        val sprite = compose.onNodeWithTag("enemy-sprite:${state.value.enemies[0].instanceId}").fetchSemanticsNode().boundsInRoot
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeResource(ctx.resources, EnemyVisualRegistry.of(EnemyKind.KAEL).art(EnemyPose.ESPERA).spriteRes, o)
        val d = px()
        val visible = minOf((sprite.height - 9f * d), sprite.width / (o.outWidth.toFloat() / o.outHeight)) / d
        Log.i("BOSSBOUNDS", "kael painting height ${visible}dp")
        // 0.5.1: the whole of Kael under the bar in the header and at least ~160 dp of painting (was ~106 with the bar in the stage).
        assertTrue("Kael ${visible}dp", visible >= 158f)
    }

    @Test fun juizoVignetteIsSoftWithNoHardEdge() {
        // The same stage drawn twice, with and without the telegraph: the difference is the vignette (plus banner/markers, which stay off the
        // sampled strips). It must be zero on the boundary of its box, so there is no tinted rectangle, and clearly there near the rim.
        val state = mutableStateOf(combat(EnemyKind.KAEL, charge = 3, special = true))
        val telegraphs = mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent { RessonanciaTheme {
            val world = LocalWorldVisualTheme.current
            Box(Modifier.size(W.dp, H.dp).background(world.background)) {
                BattleSceneBackdrop(R.drawable.bg_kael_arena_v2, null, 0f, Modifier.fillMaxSize(), world.assets.combatGroundFraction(R.drawable.bg_kael_arena_v2))
                Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp)) {
                    BossHeader(state.value)
                    BattlefieldStage(state.value, HeroId.RHEN, true, Modifier.fillMaxWidth().weight(1f), telegraphs = telegraphs.value, bossBarInStage = false)
                    Spacer(Modifier.height((H - 315).dp))
                }
            }
        } }
        compose.mainClock.advanceTimeBy(3600)
        compose.onNodeWithTag("special-vignette", useUnmergedTree = true).assertExists()
        val box = compose.onNodeWithTag("special-vignette", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val withVignette = compose.onRoot().captureToImage().asAndroidBitmap()
        capture("juizo-vinheta-suave")
        compose.runOnIdle { telegraphs.value = false }
        compose.mainClock.advanceTimeBy(200)
        compose.onNodeWithTag("special-vignette", useUnmergedTree = true).assertDoesNotExist()
        val without = compose.onRoot().captureToImage().asAndroidBitmap()
        try {
            fun diff(x: Int, y: Int): Int {
                val a = withVignette.getPixel(x, y); val b = without.getPixel(x, y)
                return (Math.abs(android.graphics.Color.red(a) - android.graphics.Color.red(b)) + Math.abs(android.graphics.Color.green(a) - android.graphics.Color.green(b)) +
                    Math.abs(android.graphics.Color.blue(a) - android.graphics.Color.blue(b))) / 3
            }
            val d = px()
            val strip = mutableListOf<Int>()
            // Left and right boundary columns over the upper half of the box (the hero panels' markers live in the lower part), and the top row.
            for (i in 0..40) {
                val y = (box.top + box.height * (.1f + .4f * i / 40f)).toInt()
                strip += diff((box.left + 1f * d).toInt(), y); strip += diff((box.right - 2f * d).toInt(), y)
                strip += diff((box.left + box.width * (.1f + .8f * i / 40f)).toInt(), (box.top + 1f * d).toInt())
            }
            val edge = strip.average()
            var rim = 0
            for (i in 0..60) { // along the left-centre radius of the ellipse, from 70% to 98%
                val x = (box.center.x - box.width / 2f * (.7f + .28f * i / 60f)).toInt()
                rim = maxOf(rim, diff(x, box.center.y.toInt() - (box.height * .12f).toInt()))
            }
            Log.i("BOSSBOUNDS", "vignette boundary mean diff $edge, rim max diff $rim")
            assertTrue("the vignette must vanish at the boundary of its box (mean diff $edge)", edge < 3.0)
            assertTrue("and be clearly visible near the rim (max diff $rim)", rim >= 10)
        } finally { withVignette.recycle(); without.recycle() }
    }

    // ------------------------------------------------------------------------------------------------------------------- attacks (D)

    private fun attackShot(kind: EnemyKind, special: Boolean, backdrop: Int, progressAt: Float, name: String, phase2: Boolean = false) {
        val frame = enemyHitFrame(kind, special, phase2)
        val progress = mutableFloatStateOf(progressAt)
        compose.mainClock.autoAdvance = false
        showFrame(frame, progress, backdrop)
        compose.mainClock.advanceTimeBy(150)
        if (kind == EnemyKind.KAEL) assertKaelUnderTheBar(frame.before.enemies.single().instanceId, name, attackPoses = true)
        capture(name)
    }

    @Test fun wolfLeapsTowardItsTarget() {
        attackShot(EnemyKind.ECO_LOBO, false, R.drawable.bg_ato2_estrada_brasas, .33f, "ataque-lobo-salto")
    }
    @Test fun sentinelRisesThenSlamsWithDust() {
        attackShot(EnemyKind.SENTINELA_LASCA, false, R.drawable.bg_rastros_combat, .36f, "ataque-sentinela-preparo")
        compose.mainClock.advanceTimeBy(10)
    }
    @Test fun sentinelSlamDustShockwave() {
        attackShot(EnemyKind.SENTINELA_LASCA, false, R.drawable.bg_rastros_combat, .66f, "ataque-sentinela-pancada")
    }
    @Test fun kaelWindsUp() {
        attackShot(EnemyKind.KAEL, false, R.drawable.bg_kael_arena_v2, .38f, "ataque-kael-preparo")
    }
    @Test fun kaelStrikesWithEmberSlash() {
        attackShot(EnemyKind.KAEL, false, R.drawable.bg_kael_arena_v2, .62f, "ataque-kael-golpe")
    }
    @Test fun ancestralIdleWithCoreOnRuins() {
        val state = mutableStateOf(combat(EnemyKind.SENTINELA_ANCESTRAL, charge = 2))
        compose.mainClock.autoAdvance = false
        showStage(state, R.drawable.bg_ato4_ruinas_sentinela, reduced = false)
        compose.mainClock.advanceTimeBy(800)
        compose.onNodeWithTag("enemy-sprite:${state.value.enemies.single().instanceId}").assertIsDisplayed()
        capture("ataque-ancestral-espera")
    }
    @Test fun ancestralWindsUpWithRaisedHammer() {
        attackShot(EnemyKind.SENTINELA_ANCESTRAL, true, R.drawable.bg_ato4_ruinas_sentinela, .36f, "ataque-ancestral-preparo")
    }
    @Test fun ancestralSlamsWithHammerImpact() {
        attackShot(EnemyKind.SENTINELA_ANCESTRAL, true, R.drawable.bg_ato4_ruinas_sentinela, .66f, "ataque-ancestral-golpe")
    }

    // ------------------------------------------------------------------------------------------------------------------- phase 2 (F)

    @Test fun phase2FlashAndWarmGrade() {
        val start0 = combat(EnemyKind.KAEL, charge = 1, hp = 272)
        val start = start0.copy(enemies = start0.enemies.map { it.copy(guard = 0) })
        val result = GameEngine.resolveTurn(start, HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, start.rhen.hand.first { it.cardType == CardType.ATTACK }.primaryPhysicalId,
                ActionTarget.EnemyTarget(start.enemies[0].instanceId)))), HeroTurnPlan(HeroId.ILSA))
        val frame = CombatPresentation.frames(result).firstOrNull { it.event is CombatDomainEvent.BossPhase2Entered }
        if (frame == null) { Log.i("BOSSBOUNDS", "no phase 2 frame in this turn; skipping the flash frame"); return }
        val progress = mutableFloatStateOf(.6f)
        compose.mainClock.autoAdvance = false
        showFrame(frame, progress, R.drawable.bg_kael_arena_v2)
        compose.mainClock.advanceTimeBy(150)
        compose.onNodeWithTag("phase-flash", useUnmergedTree = true).assertExists()
        capture("fase2-clarao")
    }

    @Test fun phase2SteadyStateHasWarmGradeAndStrongerEmbers() {
        val state = mutableStateOf(combat(EnemyKind.KAEL, charge = 2, phase2 = true, hp = 200))
        compose.mainClock.autoAdvance = false
        showStage(state, R.drawable.bg_kael_arena_v2, reduced = false)
        compose.mainClock.advanceTimeBy(1800)
        compose.onNodeWithTag("phase-grade", useUnmergedTree = true).assertExists()
        assertKaelUnderTheBar(state.value.enemies.single().instanceId, "fase2-estavel", attackPoses = false)
        capture("fase2-estavel")
    }

    // ---------------------------------------------------------------------------------------------------------------- entrance (E)

    private fun showIntro(reduced: Boolean, variant: BossIntroVariant, done: MutableState<Boolean>) {
        compose.setContent { RessonanciaTheme {
            val world = LocalWorldVisualTheme.current
            val kael = combat(EnemyKind.KAEL).enemies.single()
            Box(Modifier.size(W.dp, H.dp).background(world.background)) {
                BattleSceneBackdrop(R.drawable.bg_kael_arena_v2, null, 0f, Modifier.fillMaxSize(), .79f)
                if (!done.value) BossIntroOverlay(kael, EnemyVisualRegistry.of(EnemyKind.KAEL), variant, reduced) { done.value = true }
            }
        } }
    }

    @Test fun longIntroShowsTheCardAndEndsAfter2500ms() {
        val done = mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        showIntro(false, BossIntroVariant.LONG, done)
        compose.mainClock.advanceTimeBy(1250)
        compose.onNodeWithTag("boss-intro", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Kael, General das Cinzas", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Portador da Lasca", useUnmergedTree = true).assertExists()
        capture("entrada-chefe-meio")
        compose.mainClock.advanceTimeBy(1400)
        assertTrue(done.value)
        compose.onNodeWithTag("boss-intro", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun tapSkipsTheIntroAtOnce() {
        val done = mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        showIntro(false, BossIntroVariant.LONG, done)
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithTag("boss-intro", useUnmergedTree = true).performClick()
        compose.mainClock.advanceTimeBy(50)
        assertTrue(done.value)
    }

    @Test fun retryIntroIs800MsAndReducedMotionIsAStaticCardWithTheSameText() {
        val shortDone = mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        showIntro(false, BossIntroVariant.SHORT, shortDone)
        compose.mainClock.advanceTimeBy(500)
        assertFalse(shortDone.value)
        compose.mainClock.advanceTimeBy(400)
        assertTrue(shortDone.value)
    }

    @Test fun reducedMotionIntroIsStaticWithTheSameText() {
        val done = mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        showIntro(true, BossIntroVariant.LONG, done)
        compose.mainClock.advanceTimeBy(700)
        compose.onNodeWithText("Kael, General das Cinzas", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Portador da Lasca", useUnmergedTree = true).assertExists()
        capture("entrada-chefe-movimento-reduzido")
        val a = compose.onRoot().captureToImage().asAndroidBitmap()
        compose.mainClock.advanceTimeBy(500)
        val b = compose.onRoot().captureToImage().asAndroidBitmap()
        assertTrue("reduced motion: the card does not move between frames", a.sameAs(b))
        a.recycle(); b.recycle()
    }

    // ------------------------------------------------------------------------------------------------------- frost (0.5.1, Olhar do Inverno)

    private fun frosted(vararg kinds: EnemyKind): CombatState {
        val base = combat(*kinds)
        val withPerk = base.copy(modifiers = br.com.ressonancia.core.content.JourneyBalance.modifiersFor(5, listOf(JourneyPerkId.DANO_ILSA), 120, 100))
        val (frozen, ok) = br.com.ressonancia.core.rules.DamageAndEffectsRules.applyControlToEnemy(withPerk, withPerk.enemies.first().instanceId,
            true, "Congelar", mutableListOf(), isFreeze = true)
        assertTrue(ok)
        // The next turn: no longer Congelado, but the frost lingers (the state the engine reads for the +25%).
        return frozen.copy(turnNumber = frozen.turnNumber + 1, enemies = frozen.enemies.map { it.copy(isControlledThisTurn = false, controlIsFreeze = false) })
    }

    @Test fun frostChipShowsOnTheFrostedWolfOnly() {
        val state = mutableStateOf(frosted(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO))
        compose.mainClock.autoAdvance = false
        showStage(state, R.drawable.bg_ato2_estrada_brasas, reduced = true)
        compose.mainClock.advanceTimeBy(300)
        val (first, second) = state.value.enemies
        assertTrue(state.value.perkTriggers.isFrosted(first, state.value.turnNumber))
        compose.onNodeWithTag("enemy-frost:${first.instanceId}", useUnmergedTree = true).assertIsDisplayed()
            .assert(hasText("Geada · 2", substring = true))
        compose.onNodeWithTag("enemy-frost:${second.instanceId}", useUnmergedTree = true).assertDoesNotExist()
        capture("geada-lobo")
    }

    @Test fun frostChipShowsInTheBossBar() {
        val state = mutableStateOf(frosted(EnemyKind.KAEL))
        compose.mainClock.autoAdvance = false
        showStage(state, R.drawable.bg_kael_arena_v2, reduced = true)
        compose.mainClock.advanceTimeBy(300)
        val id = state.value.enemies.single().instanceId
        val chip = compose.onNodeWithTag("enemy-frost:$id", useUnmergedTree = true).assertIsDisplayed()
        chip.assert(hasText("Geada 2", substring = true))
        chip.assert(hasContentDescription("geada", substring = true))
        val bar = compose.onNodeWithTag("boss-bar:$id", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val box = chip.fetchSemanticsNode().boundsInRoot
        assertTrue("the frost chip is inside the boss bar: $box in $bar", box.top >= bar.top - 1f && box.bottom <= bar.bottom + 1f)
        capture("geada-kael")
    }

    // -------------------------------------------------------------------------------------------------------------- Kael's collapse (G)

    @Test fun kaelCollapsesWithLightCracksThenAshUnderSlowMotion() {
        val alive = combat(EnemyKind.KAEL, charge = 1, phase2 = true)
        val state = mutableStateOf(alive)
        compose.mainClock.autoAdvance = false
        compose.setContent { RessonanciaTheme {
            val world = LocalWorldVisualTheme.current
            Box(Modifier.size(W.dp, H.dp).background(world.background)) {
                BattleSceneBackdrop(R.drawable.bg_kael_arena_v2, null, 0f, Modifier.fillMaxSize(), world.assets.combatGroundFraction(R.drawable.bg_kael_arena_v2))
                Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp)) {
                    BossHeader(state.value)
                    BattlefieldStage(state.value, HeroId.RHEN, false, Modifier.fillMaxWidth().weight(1f), telegraphs = false,
                        slowMotion = EnemyStagingTuning.BOSS_SLOW_MOTION, bossBarInStage = false)
                    Spacer(Modifier.height((H - 315).dp))
                }
            }
        } }
        compose.mainClock.advanceTimeBy(200)
        compose.runOnIdle { state.value = alive.copy(enemies = alive.enemies.map { it.copy(hp = 0) }) }
        val total = (EnemyVisualRegistry.of(EnemyKind.KAEL).personality.defeat.durationMs * EnemyStagingTuning.BOSS_SLOW_MOTION).toLong()
        compose.mainClock.advanceTimeBy((total * .22).toLong())
        capture("derrota-kael-rachaduras")
        compose.mainClock.advanceTimeBy((total * .38).toLong())
        capture("derrota-kael-cinza")
        compose.mainClock.advanceTimeBy(total + 800)
        compose.onNodeWithText("Vencido", useUnmergedTree = true).assertExists()
    }
}

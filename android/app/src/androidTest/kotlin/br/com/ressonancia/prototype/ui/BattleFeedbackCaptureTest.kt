package br.com.ressonancia.prototype.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.filters.SdkSuppress
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.content.OverloadCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.ReferenceScenarios
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertTrue
import br.com.ressonancia.prototype.ui.vfx.ArcaneRingShader
import br.com.ressonancia.prototype.ui.vfx.CameraImpactShader
import br.com.ressonancia.prototype.ui.vfx.EtherealDistortionShader
import br.com.ressonancia.prototype.ui.vfx.FlameImpactShader
import br.com.ressonancia.prototype.ui.vfx.Prova25DRenderKit
import br.com.ressonancia.prototype.ui.vfx.VictoryAtmosphereShader
import br.com.ressonancia.prototype.ui.vfx.VfxCue
import br.com.ressonancia.prototype.ui.vfx.VfxEffectKind
import br.com.ressonancia.prototype.ui.vfx.VfxRenderKit
import br.com.ressonancia.prototype.ui.vfx.WardBarrierShader
import br.com.ressonancia.prototype.ui.vfx.CameraGuard
import br.com.ressonancia.prototype.ui.vfx.CameraStrike
import br.com.ressonancia.prototype.ui.vfx.drawVfxCue
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Exercises the real playback with deterministic engine results and exports its UI for review. */
class BattleFeedbackCaptureTest {
    @get:Rule val compose = createComposeRule()
    private val j4 = RulesetCatalogue.closedTestJourneyRuleset
    private val j2 = RulesetCatalogue.localJourneyRuleset

    private fun stack(hero: HeroId, ability: CardAbilityId, rank: CardRank, id: String, rules: RulesetConfig = j4): HandStack {
        val type = RulesetCatalogue.cardDefinition(ability, rules).cardType
        return HandStack(ability, type, rank, listOf(PhysicalCard(id, hero, ability, type)))
    }

    private fun play(stack: HandStack, enemy: EnemyCombatState) =
        PlannedAction(ActionVerb.PLAY, stack.primaryPhysicalId, ActionTarget.EnemyTarget(enemy.instanceId))

    private fun result(state: CombatState, rhen: List<PlannedAction> = emptyList(), ilsa: List<PlannedAction> = emptyList(),
        move: PlannedAction? = null): TurnResolutionResult = GameEngine.resolveTurn(state,
        HeroTurnPlan(HeroId.RHEN, freeMove = move, paidActions = rhen), HeroTurnPlan(HeroId.ILSA, paidActions = ilsa))

    private fun snapshot(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val folder = File(instrumentation.targetContext.getExternalFilesDir(null), "e3").apply { mkdirs() }
        compose.waitForIdle()
        // A Compose test-clock tick can finish before the system compositor presents it.
        instrumentation.waitForIdleSync()
        Thread.sleep(100)
        val image = deviceScreenshot()
        File(folder, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        if (InstrumentationRegistry.getArguments().getString("e3Capture") == "true") Thread.sleep(1300)
    }

    @Test
    @SdkSuppress(minSdkVersion = 33)
    fun androidCompilesTheTurbulentFireShader() {
        TurbulentFire()
    }

    @Test
    @SdkSuppress(minSdkVersion = 33)
    fun androidCompilesTheSilhouetteAndHorizonShaders() {
        val image = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        try {
            val texture = android.graphics.BitmapShader(image, android.graphics.Shader.TileMode.CLAMP,
                android.graphics.Shader.TileMode.CLAMP)
            br.com.ressonancia.prototype.ui.vfx.spriteLightShader(texture, 16f, 16f, 1f, .1f,
                ArenaLighting.RUINS.tint, ArenaLighting.CINDERS.tint)
            HorizonHeat(image.asImageBitmap(), 1f, 0f, 8f, 5f, 16f, .24f).at(.5f)
        } finally {
            image.recycle()
        }
    }

    @Test fun ruinsAndArcaneHorizonKeepTheirOwnLightWithReducedMotion() {
        val scene = mutableIntStateOf(br.com.ressonancia.prototype.R.drawable.bg_ato4_ruinas_sentinela)
        compose.mainClock.autoAdvance = false
        compose.setContent { RessonanciaTheme {
            Box(Modifier.size(360.dp, 640.dp)) {
                val density = LocalDensity.current
                BattleSceneBackdrop(scene.intValue, null, with(density) { 320.dp.toPx() },
                    Modifier.size(360.dp, 640.dp), reducedMotion = true)
            }
        } }
        compose.mainClock.advanceTimeByFrame()
        val background = compose.onNodeWithTag("combat-background")
        val mineral = background.captureToImage().asAndroidBitmap()
        snapshot("horizonte-ruinas")
        var previous = mineral
        for (site in VolteriaBackdrop.entries) {
            compose.runOnIdle { scene.intValue = site.res }
            compose.mainClock.advanceTimeByFrame()
            val arcane = background.captureToImage().asAndroidBitmap()
            assertTrue(site.sceneId, !previous.sameAs(arcane))
            snapshot("horizonte-" + site.sceneId)
            compose.mainClock.advanceTimeBy(1300)
            val settled = background.captureToImage().asAndroidBitmap()
            assertTrue(site.sceneId, arcane.sameAs(settled))
            settled.recycle()
            previous.recycle()
            previous = arcane
        }
        previous.recycle()
    }

    @Test fun softwareRelightingFollowsTheLightAndPreservesTransparentPixels() {
        val texture = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val result = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        try {
            android.graphics.Canvas(texture).drawRect(6f, 4f, 58f, 60f,
                android.graphics.Paint().apply { color = android.graphics.Color.DKGRAY })
            val size = Size(64f, 64f)
            for (mirror in listOf(1f, -1f)) {
                val lit = LitEnemyPainter(texture.asImageBitmap(), ArenaLighting.CINDERS, .3f, mirror, null)
                CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(android.graphics.Canvas(result)), size) {
                    with(lit) { draw(size) }
                }
                val left = android.graphics.Color.red(result.getPixel(9, 30))
                val right = android.graphics.Color.red(result.getPixel(55, 30))
                assertTrue("A luz acompanha a pose espelhada", (left - right) * mirror > 3f)
                assertTrue(android.graphics.Color.alpha(result.getPixel(2, 30)) == 0)
            }
        } finally {
            texture.recycle()
            result.recycle()
        }
    }

    @Test fun elementalCanvasFallbackPaintsFireAndIceInSoftware() {
        val bitmap = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888)
        val ink = ElementalInk()
        val size = Size(160f, 160f)
        val draw = CanvasDrawScope()
        val canvas = Canvas(android.graphics.Canvas(bitmap))
        try {
            draw.draw(Density(1f), LayoutDirection.Ltr, canvas, size) {
                drawFlameImpact(Offset(42f, 106f), 26f, 1f, .85f, false, ink, .41f)
                drawIceImpact(Offset(118f, 106f), 24f, -1f, .87f, false, ink, .51f)
            }
            val pixels = IntArray(160 * 160)
            bitmap.getPixels(pixels, 0, 160, 0, 0, 160, 160)
            assertTrue("O fallback desenha brasas e um núcleo quente", pixels.indices.any { i ->
                i % 160 < 78 && android.graphics.Color.alpha(pixels[i]) > 50 &&
                    android.graphics.Color.red(pixels[i]) > android.graphics.Color.blue(pixels[i]) + 30
            })
            assertTrue("A geada desenha facetas claras e névoa fria", pixels.indices.any { i ->
                i % 160 > 82 && android.graphics.Color.alpha(pixels[i]) > 50 &&
                    android.graphics.Color.blue(pixels[i]) > android.graphics.Color.red(pixels[i]) + 12
            })
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 33)
    fun androidCompilesTheCameraLensShader() {
        CameraImpactShader()
        FlameImpactShader()
        EtherealDistortionShader()
        VictoryAtmosphereShader()
        ArcaneRingShader()
        WardBarrierShader()
        val kit = Prova25DRenderKit(1f, useMaterial = true)
        check(kit.materialShaderAvailable)
    }

    @Test fun victoryAndGuardSoftwareFallbackPaintsWarmGoldAndCyan() {
        val kit = VfxRenderKit(1f)
        val width = 240
        val height = 320
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(android.graphics.Color.TRANSPARENT)
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(android.graphics.Canvas(bitmap)),
                Size(width.toFloat(), height.toFloat())) {
                drawVfxCue(VfxCue(VfxEffectKind.VICTORY_CELEBRATION, Offset(120f, 160f),
                    Offset(120f, 160f), 260f, 260f, progress = .35f, emphasized = true), kit)
            }
            val victoryPixels = IntArray(width * height)
            bitmap.getPixels(victoryPixels, 0, width, 0, 0, width, height)
            assertTrue("Vitória em software deve desenhar luz dourada quente", victoryPixels.any {
                android.graphics.Color.alpha(it) > 15 &&
                    android.graphics.Color.red(it) > android.graphics.Color.blue(it) + 25
            })

            bitmap.eraseColor(android.graphics.Color.TRANSPARENT)
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(android.graphics.Canvas(bitmap)),
                Size(width.toFloat(), height.toFloat())) {
                drawVfxCue(VfxCue(VfxEffectKind.GUARD_SHIELD, Offset(120f, 240f),
                    Offset(120f, 240f), 260f, 260f, progress = .66f), kit)
            }
            val guardPixels = IntArray(width * height)
            bitmap.getPixels(guardPixels, 0, width, 0, 0, width, height)
            assertTrue("Guarda em software deve desenhar cúpula ciano-azul", guardPixels.any {
                android.graphics.Color.alpha(it) > 15 &&
                    android.graphics.Color.blue(it) > android.graphics.Color.red(it) + 20
            })
        } finally {
            bitmap.recycle()
        }
    }

    @Test fun frontLensSoftwareFallbackPaintsDamageAndFullGuard() {
        val kit = VfxRenderKit(1f)
        val width = 240
        val height = 320
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            for (guard in listOf(CameraGuard.NONE, CameraGuard.ABSORBED)) {
                bitmap.eraseColor(android.graphics.Color.TRANSPARENT)
                CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(android.graphics.Canvas(bitmap)),
                    Size(width.toFloat(), height.toFloat())) {
                    drawVfxCue(VfxCue(VfxEffectKind.ENEMY_BOSS_CLEAVE, Offset(130f, 51f),
                        Offset(188f, 260f), 91f, 110f, progress = .64f,
                        cameraStrike = CameraStrike(HeroId.ILSA, guard)), kit)
                }
                val pixels = IntArray(width * height)
                bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
                assertTrue(pixels.any {
                    val red = android.graphics.Color.red(it)
                    val blue = android.graphics.Color.blue(it)
                    android.graphics.Color.alpha(it) > 18 && (if (guard == CameraGuard.NONE) red > blue + 25 else blue > red + 25)
                })
            }
        } finally {
            bitmap.recycle()
        }
    }

    @Test fun npcLensStrikesAndVictoryAt360Dp() = captureCameraStrikes(reduced = false)

    @Test fun npcHeroFeedbackWithReducedMotionAndLargeText() = captureCameraStrikes(reduced = true)

    private fun captureCameraStrikes(reduced: Boolean) {
        fun incoming(kind: EnemyKind, hero: HeroId, guard: Int): TurnResolutionResult {
            val state = GameEngine.setupCombat("lens-" + kind.name + guard, "lens", 42L, listOf(kind), config = j4)
            val enemy = state.enemies.single()
            return result(state.copy(
                enemies = listOf(enemy.copy(currentIntention = EnemyIntention(
                    intentionId = "lens-test", titlePt = "Investida", damageComponents = listOf(AnnouncedDamageComponent(hero, 16))
                ))),
                rhen = state.rhen.copy(guard = if (hero == HeroId.RHEN) guard else 0),
                ilsa = state.ilsa.copy(guard = if (hero == HeroId.ILSA) guard else 0)
            ))
        }
        val testCases = listOf(
            "eco-lobo" to incoming(EnemyKind.ECO_LOBO, HeroId.RHEN, 0),
            "sentinela" to incoming(EnemyKind.SENTINELA_LASCA, HeroId.ILSA, 0),
            "kael" to incoming(EnemyKind.KAEL, HeroId.RHEN, 0),
            "guarda" to incoming(EnemyKind.ECO_LOBO, HeroId.RHEN, 40),
            "guarda-parcial" to incoming(EnemyKind.SENTINELA_LASCA, HeroId.ILSA, 4)
        )
        val ready = ReferenceScenarios.createDoubleResonanceReadyScenario(config = j4)
        val lethal = ready.copy(enemies = listOf(ready.enemies.first().copy(hp = 1, guard = 0)))
        val target = ActionTarget.EnemyTarget(lethal.enemies.first().instanceId)
        val victory = result(lethal, listOf(PlannedAction(ActionVerb.ULTIMATE, target = target)),
            listOf(PlannedAction(ActionVerb.ULTIMATE, target = target)))
        assertTrue(victory.nextState.phase == CombatPhase.VICTORY)

        var turn by mutableStateOf(testCases.first().second)
        var index by mutableIntStateOf(CombatPresentation.frames(turn).first { it.event is CombatDomainEvent.DamageDealtToHero }.index)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, if (reduced) 1.5f else 1f)) {
                RessonanciaTheme {
                    Box(Modifier.size(360.dp, 640.dp)) {
                        BattlePlaybackScreen(turn, HeroId.RHEN, index, 1, reduced, {}, {}, {},
                            onPlaySoundCue = {}, onContinue = {})
                    }
                }
            }
        }
        val suffix = if (reduced) "-reduzido" else ""
        for ((name, result) in testCases) {
            val frame = CombatPresentation.frames(result).first { it.event is CombatDomainEvent.DamageDealtToHero }
            val hit = frame.event as CombatDomainEvent.DamageDealtToHero
            if (name == "guarda") assertTrue(hit.hpLost == 0 && hit.absorbedByGuard > 0)
            if (name == "guarda-parcial") assertTrue(hit.hpLost > 0 && hit.absorbedByGuard > 0)
            compose.runOnIdle { turn = result; index = frame.index }
            compose.mainClock.advanceTimeBy(if (reduced) 48L else (frame.durationMs * BATTLE_IMPACT).toLong() + 95L)
            val popup = compose.onNodeWithTag("impact-feedback").assertIsDisplayed().getBoundsInRoot()
            val hero = compose.onNodeWithTag("battle-hero:" + hit.targetHeroId.name).getBoundsInRoot()
            assertTrue("Números acima do herói", popup.bottom <= hero.top + 4.dp)
            val light = compose.onNodeWithTag("battle-camera-impact")
            if (reduced) light.assertDoesNotExist() else {
                val screen = compose.onNodeWithTag("battle-playback").getBoundsInRoot()
                val pov = light.getBoundsInRoot()
                assertTrue("A lente cobre o replay inteiro", pov == screen)
            }
            snapshot("lente-" + name + suffix)
        }
        compose.runOnIdle { turn = victory; index = CombatPresentation.frames(victory).size }
        compose.mainClock.advanceTimeBy(380)
        compose.onNodeWithTag("battle-completion-vfx").assertIsDisplayed()
        compose.onNodeWithTag("battle-victory-banner").assertIsDisplayed()
        compose.onNodeWithTag("enemy-life:${lethal.enemies.first().instanceId}").assertDoesNotExist()
        compose.onNodeWithText("Vitória · Continuar").assertIsDisplayed()
        snapshot("vitoria-lente" + suffix)
    }

    @Test fun confirmedActionsAt360Dp() = capture(reduced = false, font = 1f)

    @Test fun confirmedActionsWithReducedMotionAndLargeText() = capture(reduced = true, font = 1.5f)

    private fun capture(reduced: Boolean, font: Float) {
        val rhen = stack(HeroId.RHEN, CardAbilityId.GATILHO_CONTINUO, CardRank.GOLD, "gatilho")
        val ilsa = stack(HeroId.ILSA, CardAbilityId.NEVASCA_DE_DIAMANTES, CardRank.SILVER, "nevasca")
        val spar = GameEngine.setupCombat("e3-spar", "e3", 42L, listOf(EnemyKind.ECO_LOBO, EnemyKind.KAEL), config = j4)
        val wolf = spar.enemies.first().copy(hp = 1, guard = 0)
        val boss = spar.enemies.last()
        val techniques = result(spar.copy(initiative = HeroId.RHEN, enemies = listOf(wolf, boss),
            rhen = spar.rhen.copy(hand = listOf(rhen)), ilsa = spar.ilsa.copy(hand = listOf(ilsa))),
            listOf(play(rhen, wolf)), listOf(play(ilsa, boss)))
        val a = stack(HeroId.RHEN, CardAbilityId.CORTE_DO_OGRO, CardRank.BRONZE, "ogro-a")
        val b = stack(HeroId.RHEN, a.abilityId, CardRank.BRONZE, "ogro-b")
        val side = stack(HeroId.RHEN, CardAbilityId.CLAMOR_DA_FORJA, CardRank.BRONZE, "side")
        val elo = stack(HeroId.ILSA, CardAbilityId.ELO_DE_RESSONANCIA, CardRank.GOLD, "elo")
        val ranks = result(spar.copy(combatId = "e3-ranks", rhen = spar.rhen.copy(hand = listOf(a, side, b)),
            ilsa = spar.ilsa.copy(hand = listOf(elo))), ilsa = listOf(
            PlannedAction(ActionVerb.PLAY, elo.primaryPhysicalId, ActionTarget.PromotionTargets(listOf(a.primaryPhysicalId)))),
            move = PlannedAction(ActionVerb.FREE_MOVE, b.primaryPhysicalId, ActionTarget.MoveDestination(MoveTarget.AfterAnchor(a.primaryPhysicalId))))
        val ready = ReferenceScenarios.createDoubleResonanceReadyScenario(config = j4)
        val target = ActionTarget.EnemyTarget(ready.enemies.first().instanceId)
        val resonance = result(ready, listOf(PlannedAction(ActionVerb.ULTIMATE, target = target)),
            listOf(PlannedAction(ActionVerb.ULTIMATE, target = target)))
        val bridge = stack(HeroId.RHEN, CardAbilityId.PONTE_FLAMEJANTE, CardRank.BRONZE, "ponte")
        val transfer = result(spar.copy(combatId = "e3-bridge", rhen = spar.rhen.copy(hand = listOf(bridge))),
            listOf(PlannedAction(ActionVerb.BRIDGE, bridge.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.ILSA))))
        val kael = ReferenceScenarios.createKaelPhase2TransitionScenario(config = j2)
        val attack = stack(HeroId.RHEN, j2.rhenAttackAbility, CardRank.SILVER, "overload-atk", j2)
        val delayed = stack(HeroId.ILSA, CardAbilityId.SENTENCA_EM_CONTAGEM, CardRank.SILVER, "delayed", j2)
        val grid = result(kael.copy(combatId = "e3-grid", gridMeter = OverloadCatalogue.STANDARD_THRESHOLD - 1,
            modifiers = CombatModifiers(overloadVariantId = OverloadCatalogue.REDE_PADRAO)))
        val overload = result(kael.copy(gridMeter = OverloadCatalogue.STANDARD_THRESHOLD, overloadThisTurn = true,
            modifiers = CombatModifiers(overloadVariantId = OverloadCatalogue.REDE_PADRAO),
            rhen = kael.rhen.copy(hand = listOf(attack)), ilsa = kael.ilsa.copy(hand = listOf(delayed))),
            listOf(play(attack, kael.enemies.first())), listOf(play(delayed, kael.enemies.first())))

        var current by mutableStateOf(techniques)
        var index by mutableIntStateOf(0)
        var volteria by mutableStateOf(false)
        val suffix = if (reduced) "-reduzido" else ""
        val record = InstrumentationRegistry.getArguments().getString("e3Capture") == "true"
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, font)) {
                RessonanciaTheme(if (volteria) VolteriaVisualTheme else SolvarraVisualTheme) {
                    // Each shot uses the same playback controls and layout as an actual turn.
                    Box(Modifier.size(360.dp, 640.dp)) {
                        BattlePlaybackScreen(current, HeroId.RHEN, index, 1, reduced, {}, {}, {}, {}, {},
                            journeySceneId = if (volteria) VolteriaBackdrop.entries.first().sceneId else null)
                    }
                }
            }
        }
        fun shot(name: String, turn: TurnResolutionResult, time: Long, match: (BattleFrame) -> Boolean) {
            val frames = CombatPresentation.frames(turn)
            val frame = checkNotNull(frames.firstOrNull(match)) { "$name: ${frames.map { it.title }}" }
            compose.runOnIdle { current = turn; index = frame.index; volteria = turn == grid || turn == overload }
            if (record && !reduced) {
                repeat((time / 16).toInt()) {
                    compose.mainClock.advanceTimeByFrame()
                    Thread.sleep(16)
                }
            } else compose.mainClock.advanceTimeBy(if (reduced) 40 else time)
            if (reduced) compose.onNodeWithTag("ambient-particles").assertDoesNotExist()
            compose.onNodeWithText("Pular animação").assertIsDisplayed()
            if (frame.before.enemies.any { it.instanceId == wolf.instanceId }) {
                val wolfLabel = compose.onNodeWithTag("enemy-life:${wolf.instanceId}").getBoundsInRoot()
                val heroes = compose.onNodeWithTag("battle-hero:RHEN").getBoundsInRoot()
                assertTrue("Vida e intenção do Eco-Lobo ficam acima dos heróis", wolfLabel.bottom <= heroes.top)
                if (frame.event is CombatDomainEvent.HandMerged || frame.event is CombatDomainEvent.CardPromoted) {
                    val rankCard = compose.onNodeWithTag("battle-rank-card").getBoundsInRoot()
                    assertTrue("A carta de novo nível preserva Vida, Intenção e a faixa dos heróis",
                        (rankCard.top >= wolfLabel.bottom || rankCard.left >= wolfLabel.right) && rankCard.bottom <= heroes.top)
                    assertTrue("A arte de novo nível permanece visível em tela compacta", rankCard.bottom - rankCard.top >= 40.dp)
                }
            }
            snapshot(name + suffix)
        }
        shot("01-rhen-gatilho", techniques, 240L) { it.isHit && it.card?.abilityId == rhen.abilityId }
        compose.onNodeWithTag("technique-cut-in").assertIsDisplayed()
        val banner = compose.onNodeWithTag("technique-cut-in").getBoundsInRoot()
        if (reduced) {
            val bossNode = compose.onNodeWithTag("enemy-sprite:${boss.instanceId}").assertIsDisplayed()
            val figure = bossNode.getBoundsInRoot()
            assertTrue("Kael precisa conservar área visível com fonte ampliada: $figure", figure.bottom - figure.top >= 34.dp)
            compose.onNodeWithTag("battle-hero:RHEN").assertIsDisplayed()
            compose.onNodeWithTag("battle-hero:ILSA").assertIsDisplayed()
        }
        val arena = compose.onNodeWithTag("battlefield-stage").getBoundsInRoot()
        assertTrue("Faixa cinematográfica pertence à arena",
            banner.top >= arena.top && banner.bottom <= arena.bottom)
        val skip = compose.onNodeWithText("Pular animação").getBoundsInRoot()
        assertTrue("Faixa deixa o botão Pular animação livre", banner.bottom < skip.top)
        if (!reduced) {
            compose.mainClock.advanceTimeBy(350L)
            compose.onNodeWithTag("technique-cut-in").assertDoesNotExist()
            compose.onNodeWithTag("impact-feedback").assertIsDisplayed()
            snapshot("01b-impacto-brasa")
        }
        shot("02-transbordo", techniques, 210L) { it.event is CombatDomainEvent.MultiHitOverflow }
        shot("02b-gatilho-segundo-alvo", techniques, 890L) {
            it.card?.abilityId == rhen.abilityId && (it.event as? CombatDomainEvent.DamageDealtToEnemy)?.targetEnemyId == boss.instanceId
        }
        shot("03-ilsa-nevasca", techniques, 240L) { it.isHit && it.card?.abilityId == ilsa.abilityId }
        if (!reduced) {
            compose.mainClock.advanceTimeBy(350L)
            compose.onNodeWithTag("technique-cut-in").assertDoesNotExist()
            val face = compose.onNodeWithTag("battle-effect-card").getBoundsInRoot()
            assertTrue("A carta central precisa ter espaço para arte e título", face.bottom - face.top >= 96.dp)
            compose.onNode(hasTestTag("card-title") and hasAnyAncestor(hasTestTag("battle-effect-card")),
                useUnmergedTree = true).assertIsDisplayed()
            snapshot("03b-impacto-cristal")
        }
        shot("04-fusao-prata", ranks, 480L) { it.event is CombatDomainEvent.HandMerged }
        shot("05-elo-ouro", ranks, 390L) { it.event is CombatDomainEvent.CardPromoted }
        shot("06-ponte", transfer, 405L) { it.event is CombatDomainEvent.BridgeTransferred }
        val ultimateCue = techniqueCutInsByFrame(CombatPresentation.frames(resonance)).entries.first { it.value.ultimate }.key
        shot("07a-supremo", resonance, 240L) { it.index == ultimateCue }
        compose.onNodeWithTag("technique-cut-in").assertIsDisplayed()
        shot("07-ressonancia", resonance, 665L) { (it.event as? CombatDomainEvent.DamageDealtToEnemy)?.isResonance == true }
        shot("08-sobrecarga", grid, 580L) { it.event is CombatDomainEvent.OverloadStarted }
        shot("09-marca", overload, 460L) { it.event is CombatDomainEvent.DelayedStrikeMarked }
        shot("10-kael-fase2", overload, 570L) { it.event is CombatDomainEvent.BossPhase2Entered }
        shot("11-detonacao", overload, 440L) { it.event is CombatDomainEvent.DelayedStrikeDetonated }
    }
}

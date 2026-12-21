package br.com.ressonancia.prototype.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
internal fun rememberEnemyIdleClock(enabled: Boolean, stepMs: Int = 0): State<Float> {
    val owner = LocalLifecycleOwner.current
    val clock = remember { mutableFloatStateOf(0f) }
    var visible by remember(owner) { mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, _ -> visible = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(enabled, visible, stepMs) {
        if (!enabled || !visible) return@LaunchedEffect
        var previous = 0L
        val stepNanos = stepMs * 1_000_000L
        while (true) withInfiniteAnimationFrameNanos { now ->
            if (previous == 0L) previous = now
            else if (now - previous >= stepNanos) {
                clock.floatValue += (now - previous) / 1_000_000f / EnemySceneTuning.idlePeriodMs * (2 * PI).toFloat()
                previous = now
            }
        }
    }
    return clock
}

private val settledEnemyArrival = EnemyArrival()

/**
 * One enemy of the arena. Every kind goes through the same path: its [EnemyVisualSpec] (poses, framing, personality) decides the painting,
 * the glow, the Carga telegraph, the hit reaction and the defeat.
 *
 * [hurtSeconds] is the time since the confirmed hit that is playing on this enemy (null when it is not being hit).
 */
@Composable
internal fun EnemySceneSprite(
    enemy: EnemyCombatState,
    ground: EnemyGroundPose,
    idleClock: State<Float>,
    impactPose: () -> EnemyImpactPose,
    selected: Boolean,
    validHover: Boolean,
    selectable: Boolean,
    onClick: (() -> Unit)?,
    placement: Modifier,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    hurtSeconds: (() -> Float)? = null,
    hurtSeed: Long = 0L,
    /** Attack pose and movement of this enemy for the confirmed frame playing now ([AttackStaging.None] when it is not attacking). */
    staging: () -> AttackStaging = { AttackStaging.None },
    /** Slows the defeat of a boss together with the playback (slow motion); 1 = normal. */
    deathTimeScale: Float = 1f,
    motionRunning: Boolean = true,
    enemyLabel: String = enemy.kind.displayName,
    rules: RulesetConfig? = null,
    /** Quebra em Dupla (5.0-J.5): the announcement of this enemy for screen readers ([DuoBreakLine.descriptionPt]). */
    extraDescriptionPt: String? = null,
    floor: ArenaGround = ArenaGround.DIRT,
    lighting: ArenaLighting = ArenaLighting.VILLAGE,
    reflection: Color? = null,
    arrivalProgress: () -> Float = { 1f },
    arrivalFacing: Int = 1,
    oppositeRestFacing: Boolean = false,
    floorImpact: ArenaFloorImpact? = null,
    effectProgress: () -> Float = { 0f },
    cameraStrength: Float = 0f,
    cameraFocus: Float = .5f,
    shakeX: () -> Float = { 0f },
    shakeY: () -> Float = { 0f },
    hitTint: Color
) {
    val world = LocalWorldVisualTheme.current
    val contactFlash = LocalBattleImpactFlash.current
    val spec = world.assets.enemyVisualSpec(enemy.kind)
    val personality = spec.personality
    val phase = remember(enemy.instanceId) { enemyIdlePhase(enemy.instanceId) }
    val seed = remember(enemy.instanceId) { ArenaParticles.seedOf(enemy.instanceId) }
    // Defeat: the figure dissolves per its personality when the defeat is confirmed while this sprite is on screen (an enemy that is already
    // defeated when the screen opens starts at the final faded look, the same as before 0.4.0).
    val defeat = personality.defeat
    val deathTotal = EnemyDeathTuning.total(defeat.durationMs)
    val death = remember(enemy.instanceId) { Animatable(if (enemy.isAlive) 0f else deathTotal) }
    LaunchedEffect(enemy.isAlive, reducedMotion, motionRunning, deathTimeScale) {
        if (enemy.isAlive) death.snapTo(0f)
        else if (reducedMotion) death.snapTo(deathTotal)
        else if (motionRunning && death.value < deathTotal) {
            val remainingMs = ((deathTotal - death.value) * defeat.durationMs * deathTimeScale).toInt().coerceAtLeast(1)
            death.animateTo(deathTotal, tween(remainingMs, easing = LinearEasing))
        }
    }
    val attack = personality.attack.style
    val arrivalSample = remember { EnemyArrival() }
    val arrival = remember(arrivalProgress, arrivalFacing, attack) {
        { enemyArrival(arrivalProgress(), arrivalFacing, attack, arrivalSample) }
    }
    val attackPose = remember(staging) { derivedStateOf(structuralEqualityPolicy()) { staging().pose } }.value
    val attackFacing by remember(staging) { derivedStateOf(structuralEqualityPolicy()) { staging().facing } }
    val showsSlash by remember(staging) { derivedStateOf(structuralEqualityPolicy()) { staging().slash >= 0f } }
    val hasLanded by remember(staging) { derivedStateOf(structuralEqualityPolicy()) { staging().sinceImpact >= 0f } }
    val arrivalActive by remember(arrivalProgress) { derivedStateOf { arrivalProgress() < 1f } }
    val arriving by remember(arrivalProgress, arrivalFacing, attack) {
        derivedStateOf { attack == AttackStyle.ARC_LEAP && arrival().approaching }
    }
    val restFacing = if (oppositeRestFacing) -spec.framing.facing else spec.framing.facing
    val facing = attackFacing ?: if (arriving) arrivalFacing else restFacing
    val mirror = if (facing == spec.framing.facing) 1f else -1f
    val hurt by remember(enemy.isAlive, hurtSeconds, impactPose) {
        derivedStateOf(structuralEqualityPolicy()) { enemy.isAlive && hurtSeconds != null && impactPose().flash > 0f }
    }
    val phase2 = enemy.isAlive && enemy.isPhase2 && personality.glow.phase2Level != null
    // Pose swap (lote 5): rest -> wind-up during the anticipation -> strike at the impact -> rest, read from the playback's [AttackStaging]. In the
    // second phase the rest and the wind-up are the burning paintings, and a hit keeps the phase-2 rest (there is no hurt painting yet, and
    // falling back to the phase-1 rest would flicker the fire off on every blow). Under reduced motion this is the only change: a plain swap.
    val art = spec.art(when {
        hurt -> if (enemy.isPhase2) EnemyPose.FASE2_ESPERA else EnemyPose.FERIDO
        enemy.isAlive && attackPose != null -> if (enemy.isPhase2 && attackPose == EnemyPose.PREPARO) EnemyPose.FASE2_PREPARO else attackPose
        arriving -> EnemyPose.PREPARO
        enemy.isPhase2 -> EnemyPose.FASE2_ESPERA
        else -> EnemyPose.ESPERA
    })
    val bitmap = battleBitmapResource(art.spriteRes)
    val artwork = LocalBattleArtwork.current
    val lightShaderHolder = remember(enemy.instanceId) {
        if (android.os.Build.VERSION.SDK_INT >= 33) runCatching { br.com.ressonancia.prototype.ui.vfx.SpriteLightShaderHolder() }.getOrNull() else null
    }
    val bitmapShader = remember(artwork, bitmap) { artwork?.bitmapShader(bitmap.asAndroidBitmap()) }
    val painter = remember(bitmap, lighting, ground.depth, mirror, reflection, lightShaderHolder, bitmapShader) {
        LitEnemyPainter(bitmap, lighting, ground.depth, mirror, reflection, lightShaderHolder, bitmapShader)
    }
    val aspect = painter.intrinsicSize.let { if (it.isSpecified && it.height > 0f) it.width / it.height else .75f }
    val charge = cargaToShow(enemy, spec)
    val glowBitmap = art.glowRes?.let { battleBitmapResource(it) }
    val glowTint = remember(personality.glow.color) { ColorFilter.tint(personality.glow.color, BlendMode.SrcIn) }
    val rimColor = if (enemy.scorchStacks > 0) Color(0xFFFF893B) else hitTint
    val rimFilter = remember(rimColor) { ColorFilter.tint(rimColor, BlendMode.SrcIn) }
    val rimBrush = remember(rimColor) {
        Brush.radialGradient(listOf(rimColor.copy(alpha = .63f), rimColor.copy(alpha = .22f), Color.Transparent),
            center = Offset.Zero, radius = 1f)
    }
    val coreGlow = art.coreOverride ?: personality.carga?.core
    val coreBrush = remember(coreGlow) {
        coreGlow?.let { Brush.radialGradient(listOf(it.color, it.color.copy(alpha = .35f), Color.Transparent), Offset.Zero, 1f) }
    }
    val dissolve: () -> Float = { if (enemy.isAlive || reducedMotion) 0f else dissolveAfterCracks(death.value, defeat.crackFraction) }
    val glowSpec = glowBitmap?.let {
        EnemyGlowSpec(personality.glow, idleClock, phase, enemyGlowLevel(enemy, spec), reducedMotion,
            visibility = { if (enemy.isAlive) 1f else 1f - dissolveAfterCracks(death.value, defeat.crackFraction) },
            heat = { if (enemy.isAlive || reducedMotion) 0f else crackLevel(death.value, defeat.crackFraction) },
            boost = { if (enemy.isAlive) (if (phase2 || attackPose == EnemyPose.PREPARO) .3f else 0f) else if (reducedMotion) 0f else crackLevel(death.value, defeat.crackFraction) })
    }
    val deadAlpha = remember(death, deathTotal, reducedMotion) {
        { defeatedAlpha(death.value, deathTotal, reducedMotion) }
    }
    // Light cracks of a falling boss: build up during the lead-in, then fade with the dissolve.
    val cracks: () -> Float = {
        if (enemy.isAlive || reducedMotion || defeat.crackFraction <= 0f) 0f
        else (death.value / defeat.crackFraction).coerceIn(0f, 1f) * (1f - dissolveAfterCracks(death.value, defeat.crackFraction))
    }
    val density = LocalDensity.current.density
    val crackInk = remember(seed, density, defeat.crackFraction, spec.tint) {
        if (defeat.crackFraction <= 0f) null else EnemyCrackInk(seed, density, spec.tint?.ring ?: Color(0xFFFFC857))
    }
    val phase2Tint = remember { ColorFilter.lighting(Color(0xFFFFDACA), Color(0xFF1C0600)) }
    val camera = Modifier.graphicsLayer {
        val push = if (cameraStrength > 0f) arenaCameraPush(effectProgress()) * cameraStrength else 0f
        val floorInset = BossStageTuning.SPRITE_FLOOR_PADDING_DP.dp.toPx()
        transformOrigin = TransformOrigin(.5f, (1f - floorInset / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f))
        scaleX = 1f + .071f * push
        scaleY = scaleX
        translationX = (18f * (cameraFocus - .5f) * push + shakeX()).dp.toPx()
        translationY = shakeY().dp.toPx()
    }
    val poseBox = Modifier.fillMaxSize().padding(bottom = BossStageTuning.SPRITE_FLOOR_PADDING_DP.dp)
        .poseCanvas(art.extraTop, art.extraSide, aspect)
    Box(placement.zIndex(BattleLayer.GROUND).then(camera)) {
        val contactFraction = (art.contactX - .5f) * mirror * .45f
        Box(poseBox.testTag("enemy-shadow:${enemy.instanceId}").drawWithCache {
            val poseWidth = min(size.width, size.height * aspect) * ground.scale
            val poseHeight = poseWidth / aspect
            val paintedWidth = poseWidth / (1f + 2f * art.extraSide).coerceAtLeast(1f)
            val paintedHeight = poseHeight / (1f + art.extraTop).coerceAtLeast(1f)
            val shadow = Brush.radialGradient(
                0f to Color.Black.copy(alpha = .65f),
                .48f to Color.Black.copy(alpha = .36f),
                1f to Color.Transparent,
                center = Offset.Zero, radius = 1f
            )
            val reaction = floorImpact?.let { ArenaFloorReaction(it, 1.dp.toPx()) }
            val rimTint = floorImpact?.tint ?: spec.tint?.ring ?: world.secondary
            val rim = Brush.radialGradient(
                listOf(rimTint.copy(alpha = .23f), rimTint.copy(alpha = .096f), Color.Transparent),
                center = Offset.Zero, radius = 1f
            )
            // Lobo Alfa (5.0-J.5): the warm light behind the pack's leader; the same painting as the soldier, told apart by size and light.
            val leaderLight = spec.leaderLight?.let {
                Brush.radialGradient(0f to it.copy(alpha = .82f), .52f to it.copy(alpha = .44f), 1f to Color.Transparent,
                    center = Offset.Zero, radius = 1f)
            }
            val bounce = reflection?.let {
                Brush.radialGradient(listOf(it.copy(alpha = .46f), Color.Transparent), Offset.Zero, 1f)
            }
            val pawRadius = paintedWidth * .078f
            val pawHeight = min(3.4.dp.toPx(), pawRadius * .42f)
            val padY = 1.dp.toPx()
            val baseRadius = paintedWidth * .46f + 5.dp.toPx()
            val baseHeight = 7.dp.toPx()
            onDrawBehind {
                val entry = if (arrivalActive) arrival() else settledEnemyArrival
                val staging = staging()
                val impact = impactPose()
                val lift = ((staging.lift + entry.lift) / EnemyStagingTuning.LEAP_HOP_DP).coerceIn(0f, 1f)
                val floorTravel = impact.offset + staging.groundOffset + entry.groundOffset
                val feet = Offset(size.width / 2f + floorTravel.x.dp.toPx(), size.height + floorTravel.y.dp.toPx())
                val center = feet + Offset(contactFraction * paintedWidth, 0f)
                val recoilScale = 1f + kotlin.math.abs(impact.offset.x) * .004f
                val radius = baseRadius * recoilScale * (1f + lift * .25f + (staging.lensScale - 1f) * .64f)
                val opacity = entry.visibility * if (enemy.isAlive) 1f - maxOf(lift * .72f, (staging.lensScale - 1f) * .88f) else .12f * deadAlpha()
                val flat = min(baseHeight, radius * .22f)
                reaction?.draw(this, feet, paintedWidth * .85f, effectProgress())
                if (leaderLight != null && enemy.isAlive) {
                    drawArenaLightEllipse(leaderLight, Offset(center.x, center.y - paintedHeight * .46f),
                        paintedWidth * .74f, paintedHeight * .80f, opacity, BlendMode.Screen)
                    drawArenaLightEllipse(leaderLight, center, radius * 1.35f, flat * 3f, opacity, BlendMode.Screen)
                }
                drawEnemyCastShadow(shadow, center, paintedWidth, paintedHeight, lift, opacity * .84f, lighting.castDirection)
                if (bounce != null) drawArenaLightEllipse(bounce, center, radius * 1.2f, flat * 2.6f, opacity, BlendMode.Screen)
                val rimPulse = if (reaction != null) battleImpactPulse(effectProgress()) else 0f
                val rimAlpha = maxOf(if (phase2) .54f else 0f, rimPulse)
                if (rimAlpha > .01f) drawArenaLightEllipse(rim,
                    Offset(center.x, center.y - paintedHeight * .38f), paintedWidth * .60f, paintedHeight * .40f, rimAlpha)
                drawArenaLightEllipse(shadow, center, radius, flat * (1f + lift * .26f), opacity * .78f)
                drawArenaLightEllipse(shadow, center, baseRadius * .73f, flat * .58f, opacity * (1f - lift) * .78f)
                if (art.pawContacts.isNotEmpty() && enemy.isAlive && lift == 0f && paintedWidth > 0f) {
                    for (index in art.pawContacts.indices) {
                        val paw = art.pawContacts[index]
                        val pad = feet + Offset((paw.x - .5f) * paintedWidth * mirror, padY - paw.y * paintedHeight)
                        drawArenaLightEllipse(shadow, pad, pawRadius, pawHeight, opacity * .89f)
                        val contact = Size(pawRadius * 1.13f, pawHeight * .7f)
                        drawOval(world.shadow.copy(alpha = opacity * .51f), Offset(pad.x - contact.width / 2, pad.y - contact.height / 2), contact)
                    }
                }
            }
        })
    }
    // A poeira fica no piso durante o salto e cobre apenas a base da pintura em repouso.
    if (enemy.isAlive) Box(placement.zIndex(BattleLayer.SPRITES + .2f).then(camera)) {
        Box(poseBox.drawWithCache {
            val poseW = min(size.width, size.height * aspect) * ground.scale
            val poseH = poseW / aspect
            val width = poseW / (1f + 2f * art.extraSide).coerceAtLeast(1f)
            val height = poseH / (1f + art.extraTop).coerceAtLeast(1f)
            val mist = Brush.radialGradient(listOf(lighting.tint.copy(alpha = .20f),
                floor.debris.copy(alpha = .085f), Color.Transparent), Offset.Zero, 1f)
            onDrawBehind {
                val entry = if (arrivalActive) arrival() else settledEnemyArrival
                val travel = impactPose().offset + staging().groundOffset + entry.groundOffset
                val at = Offset(size.width * .5f + travel.x.dp.toPx(), size.height + travel.y.dp.toPx() - .035f * height)
                drawArenaLightEllipse(mist, at, width * .63f, height * .092f, entry.visibility)
            }
        })
    }
    val cargaProfile = personality.carga
    if (enemy.isAlive && (selected || selectable || charge > 0 && cargaProfile != null)) {
        val tint = when {
            selected && !validHover -> world.danger
            selected || selectable -> world.accent
            else -> cargaProfile?.ringColor ?: world.accent
        }
        Box(placement.zIndex(BattleLayer.RUNES).then(camera)) {
            val move = Modifier.align(Alignment.BottomCenter)
                .offset(y = (-BossStageTuning.SPRITE_FLOOR_PADDING_DP).dp)
                .fillMaxWidth(if (selected || selectable) .96f else .85f).height(if (selected || selectable) 58.dp else 48.dp)
                .graphicsLayer {
                    val entry = if (arrivalActive) arrival() else settledEnemyArrival
                    val travel = impactPose().offset + staging().groundOffset + entry.groundOffset
                    translationX = travel.x.dp.toPx()
                    translationY = travel.y.dp.toPx() + size.height * .5f
                    transformOrigin = TransformOrigin.Center
                    scaleY = .35f
                    rotationX = 55f
                    alpha = if (selected) 1f else entry.visibility * if (reducedMotion) 1f else .91f + .09f * kotlin.math.sin(idleClock.value)
                }
            GroundSigil(tint, charge, selected || selectable, move.then(
                if (charge > 0) Modifier.testTag("enemy-charge-ring:${enemy.instanceId}") else Modifier))
        }
    }
    Box(modifier.testTag("enemy-sprite:${enemy.instanceId}")
        // R-4 (UX-8): while the enemy can be chosen, its plate (or the boss bar) is the one TalkBack stop ("Escolher alvo"); the sprite
        // keeps the touch but leaves the accessibility tree. Otherwise (the replay) it is the enemy's only description, spoken in words.
        .then(if (onClick != null && enemy.isAlive) Modifier.clearAndSetSemantics {}.clickable(onClick = onClick)
            else Modifier.semantics { contentDescription = enemySpriteDescriptionPt(enemyLabel, enemy, rules, extraDescriptionPt) })
        .then(camera)) {
        Image(painter, null,
            contentScale = ContentScale.Fit, alignment = Alignment.BottomCenter,
            // The reddish phase-2 tint was the stand-in for the phase-2 painting: it stays only on a pose without its own phase-2 art (the strike).
            // A skin of Voltéria (B4.9) always wears its era's tint, also on the strike pose of its second phase.
            colorFilter = spec.tint?.colorFilter ?: if (phase2 && !spec.isPhase2Art(art)) phase2Tint else null,
            modifier = poseBox.graphicsLayer {
                val entry = if (arrivalActive) arrival() else settledEnemyArrival
                val movement = staging()
                val floorTravel = impactPose().offset + movement.groundOffset + entry.groundOffset
                val paintedHeight = min(size.height, size.width / aspect)
                val sink = if (enemy.isAlive || reducedMotion) 0f else defeat.sinkFraction * paintedHeight * death.value.coerceIn(0f, 1f)
                transformOrigin = TransformOrigin(.5f, 1f)
                scaleX = ground.scale * mirror * (movement.lensScale + movement.squash * .34f)
                val breath = if (enemy.isAlive && !reducedMotion && movement.pose == null && !arrivalActive)
                    .015f * kotlin.math.sin(idleClock.value + phase) else 0f
                scaleY = ground.scale * (movement.lensScale + breath - movement.squash)
                translationX = floorTravel.x.dp.toPx()
                translationY = (floorTravel.y - movement.lift - entry.lift).dp.toPx() +
                    (art.footPadding * paintedHeight + sink) * ground.scale
                alpha = entry.visibility * if (enemy.isAlive) 1f else deadAlpha()
                clip = false
            }.ashDissolve(defeat.coarseNoise, dissolve).drawWithContent {
                drawContent()
                if (glowSpec != null) {
                    drawEnemyGlow(glowBitmap!!, glowSpec, glowTint)
                    if (coreGlow != null && coreBrush != null) {
                        drawCoreGlow(
                            coreGlow, coreBrush, glowBitmap.width.toFloat() / glowBitmap.height,
                            idleClock.value, phase, charge, reducedMotion,
                            if (enemy.isAlive) 1f else 0f,
                            extraTop = art.extraTop, extraSide = art.extraSide,
                            usePoseCanvas = art.coreOverride != null
                        )
                    }
                }
                val flash = if (hurt && !reducedMotion) contactFlash() else 0f
                val scorch = if (enemy.isAlive && enemy.scorchStacks > 0) {
                    if (reducedMotion) .24f else .20f + .13f * kotlin.math.sin(idleClock.value * 4.3f + phase)
                } else 0f
                val focusGlow = staging().focusGlow
                if (flash + scorch + focusGlow > .01f) {
                    val strength = maxOf(flash, scorch, focusGlow)
                    if (glowBitmap != null) {
                        val ratio = min(size.width / glowBitmap.width, size.height / glowBitmap.height)
                        val w = (glowBitmap.width * ratio).roundToInt()
                        val h = (glowBitmap.height * ratio).roundToInt()
                        val left = ((size.width - w) / 2f).roundToInt()
                        drawImage(glowBitmap, dstOffset = androidx.compose.ui.unit.IntOffset(left, (size.height - h).roundToInt()),
                            dstSize = androidx.compose.ui.unit.IntSize(w, h), alpha = strength * .91f,
                            colorFilter = rimFilter, blendMode = BlendMode.Plus)
                    }
                    val rest = restCanvasRect(size.width, size.height, aspect, art.extraTop, art.extraSide)
                    val focus = Offset(rest.left + rest.width * (if (ground.x < .5f) .66f else .34f), rest.top + rest.height * .60f)
                    drawArenaLightEllipse(rimBrush, focus, rest.width * .19f, rest.height * .34f, strength * .43f, BlendMode.Screen)
                }
                val crack = cracks()
                if (crack > 0f) crackInk?.draw(this, aspect, crack)
            })
    }
    Box(placement.zIndex(BattleLayer.IMPACT).then(camera)) {
        if (enemy.isAlive && !reducedMotion) {
            if (showsSlash) {
                val vfxSprites = br.com.ressonancia.prototype.ui.vfx.rememberVfxSprites()
                val ink = remember(spec.tint?.ring, vfxSprites) { EnemySlashInk(spec.tint?.ring, vfxSprites) }
                Box(Modifier.fillMaxSize().graphicsLayer {
                    val offset = staging().groundOffset
                    translationX = offset.x.dp.toPx()
                    translationY = offset.y.dp.toPx()
                }.testTag("enemy-slash").drawWithCache {
                    onDrawBehind { ink.draw(this, staging().slash, facing) }
                })
            }
            if (hasLanded || arrivalActive) {
                val effectTag = if (hasLanded && attack == AttackStyle.GROUND_SLAM)
                    "enemy-shockwave" else "enemy-ground-contact:${enemy.instanceId}"
                Box(poseBox.testTag(effectTag).drawWithCache {
                    val outline = Stroke(1.6.dp.toPx())
                    val first = enemyArrival(0f, arrivalFacing, attack).groundOffset
                    val originPx = Offset(first.x.dp.toPx(), first.y.dp.toPx())
                    onDrawBehind {
                        val entry = if (arrivalActive) arrival() else settledEnemyArrival
                        val base = Offset(size.width / 2f, size.height)
                        if (arrivalActive) drawGroundContact(floor, base + originPx,
                            arrivalProgress() / .50f, .73f, arrivalFacing, outline)
                        drawGroundContact(floor, base, entry.contact, if (attack == AttackStyle.ARC_LEAP) .68f else 1f, arrivalFacing, outline)
                        val staging = staging()
                        if (staging.sinceImpact >= 0f) {
                            val landed = base + Offset(staging.contactOffset.x.dp.toPx(), staging.contactOffset.y.dp.toPx())
                            val strength = if (attack == AttackStyle.GROUND_SLAM) 1.35f else if (attack == AttackStyle.ARC_LEAP) .72f else .95f
                            drawGroundContact(floor, landed, staging.sinceImpact / EnemyStagingTuning.GROUND_CONTACT_SECONDS, strength, facing, outline)
                        }
                    }
                })
            }
        }
        // Phase 2 keeps the armour burning: aura embers at full Carga strength for as long as the phase lasts.
        val auraCharge = if (phase2 && cargaProfile != null) 3 else charge
        if (auraCharge > 0 && cargaProfile != null) ChargeSparks(auraCharge, cargaProfile.sparkKind, idleClock, seed, reducedMotion, Modifier.fillMaxSize(), particleTintOf(spec))
        if (!enemy.isAlive && !reducedMotion) ParticleBurst(defeat.particle, dissolve, seed, defeat.spreadX, Modifier.fillMaxSize(), particleTintOf(spec))
        val hurtParticle = personality.hurt.particle
        if (enemy.isAlive && hurt && !reducedMotion && hurtParticle != null && hurtSeconds != null)
            ParticleBurst(hurtParticle, { hurtSeconds() / ArenaParticles.BURST_SECONDS }, seed xor hurtSeed, 1f, Modifier.fillMaxSize(), particleTintOf(spec))
        val frost = enemy.isFrozen
        if (enemy.isAlive && (frost || enemy.scorchStacks > 0)) {
            val elemental = remember { ElementalInk() }
            Canvas(poseBox.testTag("elemental-status:${enemy.instanceId}")) {
                val rest = restCanvasRect(size.width, size.height, aspect, art.extraTop, art.extraSide)
                val extent = min(rest.width * .17f, 25.dp.toPx()).coerceAtLeast(1f)
                val entry = if (arrivalActive) arrival() else settledEnemyArrival
                val travel = impactPose().offset + staging().groundOffset + entry.groundOffset
                val foot = Offset(rest.center.x + travel.x.dp.toPx(), rest.bottom + travel.y.dp.toPx() - extent * .12f)
                val t = if (reducedMotion) 0f else clockSeconds(idleClock.value)
                if (enemy.scorchStacks > 0) {
                    drawFlameImpact(foot, extent * .83f, mirror, .70f, reducedMotion, elemental, t)
                }
                if (frost) {
                    val separation = if (enemy.scorchStacks > 0) extent * .70f else 0f
                    drawIceImpact(foot + Offset(separation, 0f), extent, -mirror, .79f, reducedMotion, elemental, t)
                }
            }
        }
    }
}

/**
 * Box of a pose painting whose canvas is the resting canvas plus margin ([PoseArt.extraTop] above, [PoseArt.extraSide] on each side). The resting
 * painting would be drawn Fit/BottomCenter in this box; the pose's box is that very rectangle grown by the margin, so the figure keeps the resting
 * scale, feet and anchor whatever the box shape. The layout size seen by the parent does not change (the margin overflows, like the boss's rise).
 * With no margin it is the identity.
 */
/**
 * R-4: what TalkBack reads on a sprite that is not a target (the replay): the plate's words plus the intention in words ("ataca Rhen
 * com 12", never the "→" of the screen) and the Quebra em Dupla line, if any.
 */
internal fun enemySpriteDescriptionPt(label: String, enemy: EnemyCombatState, rules: RulesetConfig?, extraPt: String? = null): String =
    if (!enemy.isAlive) enemyPlateDescriptionPt(label, enemy)
    else "${enemyPlateDescriptionPt(label, enemy)}, ${enemyIntentionSpokenPt(enemy, rules)}" + (extraPt?.let { ". $it" } ?: "")

internal fun Modifier.poseCanvas(extraTop: Float, extraSide: Float, poseAspect: Float): Modifier =
    if ((extraTop <= 0f && extraSide <= 0f) || poseAspect <= 0f) this else layout { measurable, constraints ->
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        if (w == Constraints.Infinity || h == Constraints.Infinity) {
            val p = measurable.measure(constraints)
            return@layout layout(p.width, p.height) { p.place(0, 0) }
        }
        // Aspect (width / height) of the resting canvas, from the pose canvas and its margins.
        val restAspect = poseAspect * (1f + extraTop) / (1f + 2f * extraSide)
        val restHeight = min(h.toFloat(), w / restAspect)
        val restWidth = restHeight * restAspect
        val boxWidth = (restWidth * (1f + 2f * extraSide)).roundToInt()
        val boxHeight = (restHeight * (1f + extraTop)).roundToInt()
        val p = measurable.measure(Constraints.fixed(boxWidth.coerceAtLeast(1), boxHeight.coerceAtLeast(1)))
        layout(w, h) { p.place(((w - boxWidth) / 2f).roundToInt(), h - boxHeight) }
    }

/**
 * "Escolher alvo" marker of a selectable enemy. It lives in the enemy's own lane of the stage (lanes never overlap), not on its sprite
 * (sprites are wider than their lane), so with three enemies the chips stay apart. [compact] shortens the label for narrow lanes.
 */
@Composable
internal fun EnemyTargetChip(enemyId: String, compact: Boolean, modifier: Modifier = Modifier, outcome: EnemyTargetOutcomePt? = null) {
    val world = LocalWorldVisualTheme.current
    // L1-1 (UX-2): with an aimed card the chip carries the engine's result ("◎ −8 · cai"); it shrinks to fit its lane, never wraps.
    Box(modifier.testTag("enemy-target-chip:$enemyId")
        .background(world.background.copy(alpha = .9f), GameShapes.Panel).padding(horizontal = 6.dp, vertical = 3.dp)
        .clearAndSetSemantics { contentDescription = enemyTargetChipDescriptionPt(outcome); text = AnnotatedString(enemyTargetChipTextPt(outcome, compact)) }) {
        WordSafeText(enemyTargetChipTextPt(outcome, compact), fontSize = if (compact) 11.sp else 12.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = world.accent, maxLines = 1)
    }
}

internal fun enemyTargetChipTextPt(outcome: EnemyTargetOutcomePt?, compact: Boolean): String =
    outcome?.let { "◎ ${it.shortPt}" } ?: if (compact) "◎" else "◎ Alvo"

internal fun enemyTargetChipDescriptionPt(outcome: EnemyTargetOutcomePt?): String =
    "Escolher alvo" + (outcome?.let { ", ${it.spokenPt}" } ?: "")

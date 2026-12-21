package br.com.ressonancia.prototype.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import br.com.ressonancia.core.content.EnemySkinCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.prototype.ui.diorama.DioramaMidPropsLayer
import br.com.ressonancia.prototype.ui.diorama.DioramaNearFrameLayer
import br.com.ressonancia.prototype.ui.diorama.DioramaSceneComposer
import br.com.ressonancia.prototype.ui.diorama.DioramaScenePlan
import kotlin.math.*
import kotlinx.coroutines.launch

internal object BattleLayer {
    const val DISTANCE = 0f
    const val RUINS = 1f
    const val GROUND = 2f
    const val SPRITES = 3f
    const val RUNES = 4f
    const val IMPACT = 5f
    const val NUMBERS = 6f
    const val HUD = 7f
    const val CARD = 8f
}

/** The same arena and target positions are used for planning and confirmed playback. */
@Composable
internal fun BattlefieldStage(
    state: CombatState,
    activeHeroId: HeroId,
    reducedMotionEnabled: Boolean,
    modifier: Modifier = Modifier,
    highlightedEnemyId: String? = null,
    isValidHover: Boolean = false,
    selectableEnemyIds: Set<String> = emptySet(),
    /** L1-1: the engine's result of the aimed card on each selectable enemy, shown on its ◎ chip. */
    enemyTargetOutcomes: Map<String, EnemyTargetOutcomePt> = emptyMap(),
    selectableHeroIds: Set<HeroId> = emptySet(),
    /** L1-3: the partner's public signals, as a chip by the partner's portrait (planning only). Null: no chip. */
    partnerSignal: PartnerSignalChipPt? = null,
    /** L1-2: what the own plan does to each enemy (ghost bars, "Cai antes de agir"); planning only, empty elsewhere. */
    enemyPlanFields: Map<String, EnemyPlanFieldPt> = emptyMap(),
    /** L1-6: the next step of each enemy's cycle ("Depois: Uivo"); planning only. */
    forecastLines: Map<String, ForecastLinePt> = emptyMap(),
    /** L1-2 (DS-1): the announced threat on each hero's card; planning only. */
    heroThreats: Map<HeroId, HeroThreatPt> = emptyMap(),
    onEnemyBounds: (String, Rect) -> Unit = { _, _ -> },
    onHeroBounds: (String, Rect) -> Unit = { _, _ -> },
    onArenaBounds: (Rect) -> Unit = {},
    onEnemyClick: ((String) -> Unit)? = null,
    onPartnerClick: (() -> Unit)? = null,
    onHeroClick: ((HeroId) -> Unit)? = null,
    frame: BattleFrame? = null,
    progress: () -> Float = { 0f },
    playbackMode: Boolean = false,
    motionRunning: Boolean = true,
    onGroundBaseline: (Float) -> Unit = {},
    /** Ambient embers/ash of the backdrop (0.4.0); drawn only with motion enabled. */
    ambient: AmbientParticleStyle = AmbientParticleStyle.NONE,
    /** Telegraph of a revealed special intention (banner, vignette, target markers): planning view only, never replayed over the turn playback. */
    telegraphs: Boolean = frame == null,
    /** Time scale for the confirmed defeat, including playback speed and slow motion. */
    slowMotion: Float = 1f,
    /**
     * Whether the boss bar is drawn at the top of the stage (0.4.0-0.5.0, and the remote room). 0.5.1: the combat and playback screens put it
     * in their header row ([BossBarSlot]) and pass false, so the boss stands on the whole height of the stage.
     */
    bossBarInStage: Boolean = true,
    /**
     * Whether attack poses can play here (the playback): the boss box then keeps room for the raised sword and the strike scale. In the
     * planning view (no confirmed frame) only the resting poses exist, so the boss is sized for those ([bossPoseHeadroom]).
     */
    bossAttackPoses: Boolean = frame != null,
    hitCount: Int = 1,
    floor: ArenaGround? = null,
    backdropRes: Int? = null,
    draggedElement: Color? = null,
    partnerArmed: Boolean = false,
    highlightedHeroId: HeroId? = null,
    playEnemyArrival: Boolean = false,
    visualOverlay: (@Composable BoxScope.() -> Unit)? = null,
    completionVictory: Boolean? = null,
    replayAnchors: BattleOverlayAnchors? = null,
    victoryCelebration: Boolean = false,
    dioramaPlan: DioramaScenePlan? = null,
    keepPlaybackSlotSpace: Boolean = false
) {
    val world = LocalWorldVisualTheme.current
    val rules = RulesetCatalogue.configFor(state)
    val resource = backdropRes ?: world.assets.combatBackgroundRes(state.enemies)
    val enemyKindsKey = remember(state.enemies) { state.enemies.map { it.kind } }
    val activeDiorama = dioramaPlan ?: remember(resource, state.combatId, enemyKindsKey) {
        DioramaSceneComposer.planFor(resource, state.enemies, state.combatId)
    }
    val lighting = activeDiorama?.mood?.lighting ?: ArenaLighting.of(resource)
    val groundMaterial = floor ?: ArenaGround.of(resource)
    val arrivalEnabled = playEnemyArrival && !reducedMotionEnabled && frame == null
    val screenHeight = LocalConfiguration.current.screenHeightDp
    val fontScaleNow = LocalDensity.current.fontScale
    var stageHeightPx by remember { mutableIntStateOf(0) }
    val compactArena = screenHeight <= 680 ||
        (stageHeightPx > 0 && with(LocalDensity.current) { stageHeightPx.toDp() } <= 470.dp)
    val compactText = compactArena && fontScaleNow > 1.2f
    val localAnchors = remember { BattleOverlayAnchors() }
    val effectAnchors = replayAnchors ?: localAnchors
    val bounds = effectAnchors.bounds
    val laneBounds = remember { mutableStateMapOf<String, Rect>() }
    val enemyLabels = remember(state.enemies) { combatEnemyLabelsPt(state.enemies) }
    /** L1-2/L1-6 readings belong to the planning view only: never over the confirmed playback. */
    fun <T> planningOnly(value: T?): T? = if (frame == null && !playbackMode) value else null
    fun record(key: String, coordinates: LayoutCoordinates) {
        val rect = coordinates.battleLayoutRect()
        if (bounds[key] != rect) bounds[key] = rect
    }
    fun reportEnemyDropBounds(enemy: EnemyCombatState) {
        val sprite = bounds["enemy:${enemy.instanceId}"]
        val lane = laneBounds[enemy.instanceId]
        val merged = when {
            !enemy.isAlive -> sprite
            sprite != null && lane != null -> Rect(
                left = minOf(sprite.left, lane.left),
                top = minOf(sprite.top, lane.top),
                right = maxOf(sprite.right, lane.right),
                bottom = maxOf(sprite.bottom, lane.bottom)
            )
            else -> sprite ?: lane
        }
        if (merged != null) onEnemyBounds(enemy.instanceId, merged)
    }
    val event = frame?.event
    val impact by remember(progress) { derivedStateOf { progress() >= BATTLE_IMPACT } }
    val enemyHit = (event as? CombatDomainEvent.DamageDealtToEnemy)?.targetEnemyId
    val enemyAttack = (event as? CombatDomainEvent.DamageDealtToHero)?.sourceEnemyId
    val idleClock = key(state.combatId, state.attemptId) {
        // A respiração e a poeira têm cadência própria. O impacto continua no relógio do replay.
        rememberEnemyIdleClock(!reducedMotionEnabled && motionRunning && state.enemies.any { it.isAlive },
            stepMs = if (arrivalEnabled) 16 else 32)
    }
    val ambientTick = remember(idleClock) {
        derivedStateOf(structuralEqualityPolicy()) { (clockSeconds(idleClock.value) * 24f).toInt() / 24f }
    }
    val ambientSeconds = remember(ambientTick) { { ambientTick.value } }
    val telegraph = if (telegraphs) specialTelegraph(state.enemies) else null
    val threat = arenaThreatTint(state, world.danger)
    val ambientStyle = when {
        activeDiorama != null -> activeDiorama.mood.ambientStyle
        groundMaterial == ArenaGround.GRID -> AmbientParticleStyle.GRID
        lighting == ArenaLighting.RUINS -> AmbientParticleStyle.DUST
        ambient != AmbientParticleStyle.NONE -> ambient
        else -> AmbientParticleStyle.DUST
    }
    val particleSeed = remember(state.combatId) { ArenaParticles.seedOf(state.combatId) }
    val density = LocalDensity.current.density
    val sfx = LocalEnemySfx.current
    val bossStage = state.enemies.any { world.assets.enemyVisualSpec(it.kind).role == EnemyRole.CHEFE }
    val labelHeights = remember(state.combatId, state.attemptId) { mutableStateMapOf<String, Int>() }
    var bossBarHeightPx by remember { mutableIntStateOf(0) }
    // The Juízo rumble sounds once when the special is revealed in the planning view (key = enemy, intention and turn).
    LaunchedEffect(telegraph?.enemyId, telegraph?.intentionId, state.turnNumber) {
        telegraph?.let { t -> state.enemies.firstOrNull { it.instanceId == t.enemyId }?.let { e ->
            world.assets.enemyVisualSpec(e.kind).personality.sounds.windup?.let(sfx) } }
    }
    // Heavy blows shake the whole stage a little (Kael's strikes; never under reduced motion).
    val attackerSpec = enemyAttack?.let { id -> state.enemies.firstOrNull { it.instanceId == id } }?.let { world.assets.enemyVisualSpec(it.kind) }
    val phase2Frame = (event as? CombatDomainEvent.BossPhase2Entered)
    val shake = attackerSpec?.personality?.attack?.shakeDp ?: if (phase2Frame != null) EnemyStagingTuning.SHAKE_MAX_DP else 0f
    val cameraStrength = remember(frame, reducedMotionEnabled) {
        if (reducedMotionEnabled) 0f else arenaCameraStrength(frame)
    }
    val cameraFocus = remember(frame) { arenaCameraFocusX(frame) }
    val shakeX = remember { Animatable(0f) }
    val shakeY = remember { Animatable(0f) }
    val shakeSize = if (frame?.isHit == true) maxOf(2.1f, shake) else shake
    var shakeStarted by remember(frame) { mutableStateOf(false) }
    LaunchedEffect(frame, impact, reducedMotionEnabled, motionRunning) {
        if (!impact || reducedMotionEnabled) {
            shakeX.snapTo(0f)
            shakeY.snapTo(0f)
        } else if (motionRunning && shakeSize > 0f && progress() < 1f) {
            if (!shakeStarted) {
                shakeX.snapTo((if (cameraFocus < .5f) 1f else -1f) * shakeSize)
                shakeY.snapTo(shakeSize * .35f)
                shakeStarted = true
            }
            kotlinx.coroutines.coroutineScope {
                launch { shakeX.animateTo(0f, spring(dampingRatio = .49f, stiffness = 790f)) }
                launch { shakeY.animateTo(0f, spring(dampingRatio = .52f, stiffness = 860f)) }
            }
        }
    }
    val floorImpact = remember(frame, reducedMotionEnabled) {
        if (reducedMotionEnabled) null else arenaFloorImpact(frame)
    }

    val tightBossLargeFont = bossStage && fontScaleNow > 1.2f && !victoryCelebration
    val compactHeroBar = !victoryCelebration && (compactText || tightBossLargeFont)
    val heroTextStyle = if (compactHeroBar) {
        LocalTextStyle.current.copy(platformStyle = PlatformTextStyle(includeFontPadding = false))
    } else {
        LocalTextStyle.current
    }

    Box(modifier.onSizeChanged { stageHeightPx = it.height }
        .then(if (replayAnchors == null) Modifier.onGloballyPositioned {
            val rect = it.battleLayoutRect()
            if (localAnchors.viewport != rect) localAnchors.viewport = rect
        } else Modifier)
        .testTag("battlefield-stage")) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(if (tightBossLargeFont) 2.dp else 4.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)
                .onGloballyPositioned {
                    val arenaRect = it.battleLayoutRect()
                    if (effectAnchors.arena != arenaRect) effectAnchors.arena = arenaRect
                    if (victoryCelebration) {
                        val victoryFloorY = arenaRect.top + arenaRect.height * 0.84f
                        if (effectAnchors.floorY != victoryFloorY) effectAnchors.floorY = victoryFloorY
                        onGroundBaseline(victoryFloorY)
                    }
                    onArenaBounds(it.boundsInRoot())
                }.testTag("enemy-ground-plane")) {
                val displayDensity = LocalDensity.current
                val fontScale = displayDensity.fontScale.coerceAtLeast(1f)
                val hasEnemyPlates = !victoryCelebration && state.enemies.any { world.assets.enemyVisualSpec(it.kind).role != EnemyRole.CHEFE }
                val bossBarBottom = when {
                    victoryCelebration || !bossStage || !bossBarInStage -> 0.dp
                    bossBarHeightPx > 0 -> with(displayDensity) { bossBarHeightPx.toDp() }
                    else -> BossStageTuning.BAR_ESTIMATE_DP.dp * fontScale
                }
                // Reserve a compact overhead band for non-boss NPC HUDs so every enemy stands grounded on the real floor.
                val labelBandHeight = if (hasEnemyPlates) {
                    val measured = state.enemies
                        .filter { world.assets.enemyVisualSpec(it.kind).role != EnemyRole.CHEFE }
                        .maxOfOrNull { labelHeights[it.instanceId] ?: 0 } ?: 0
                    val estimate = if (compactText) 56.dp else 48.dp
                    maxOf(estimate, with(displayDensity) { measured.toDp() }) + 6.dp
                } else 0.dp
                val bossArtTop = bossBarBottom.coerceAtMost(maxHeight)
                val enemyArtTop = (bossBarBottom + labelBandHeight).coerceAtMost((maxHeight - 1.dp).coerceAtLeast(0.dp))
                val spritesBottom = (maxHeight - BossStageTuning.FEET_ABOVE_PLANE_DP.dp).coerceAtLeast(enemyArtTop + 1.dp)
                val bossGroundSpace = (maxHeight - bossArtTop).coerceAtLeast(1.dp)
                val enemyGroundSpace = (spritesBottom - enemyArtTop).coerceAtLeast(1.dp)
                val artWidth = maxWidth.coerceAtLeast(1.dp)
                val laneWidth = maxWidth / state.enemies.size.coerceAtLeast(1)
                val artLaneWidth = artWidth / state.enemies.size.coerceAtLeast(1)
                val bossGap = if (bossBarInStage) BossStageTuning.BAR_GAP_DP else BossStageTuning.HEADER_GAP_DP
                fun feetFor(ground: EnemyGroundPose, boss: Boolean): Dp {
                    if (boss) return (maxHeight - BossStageTuning.FEET_ABOVE_PLANE_DP.dp).coerceAtLeast(bossArtTop)
                    val rearInset = minOf(enemyGroundSpace * .06f, 12.dp) * (1f - ground.depth)
                    return (spritesBottom - rearInset).coerceAtLeast(enemyArtTop + 1.dp)
                }
                val firstIsBoss = state.enemies.firstOrNull()?.let { world.assets.enemyVisualSpec(it.kind).role == EnemyRole.CHEFE } ?: false
                val footLine = with(LocalDensity.current) {
                    if (victoryCelebration) (maxHeight * 0.84f).toPx()
                    else (feetFor(enemyGroundPose(0, state.enemies.size), firstIsBoss) - BossStageTuning.SPRITE_FLOOR_PADDING_DP.dp).toPx()
                }
                if (!reducedMotionEnabled) AmbientParticles(ambientStyle, particleSeed, ambientSeconds, front = false,
                    modifier = Modifier.offset(y = bossArtTop).width(artWidth).height(bossGroundSpace)
                        .clipToBounds().zIndex(BattleLayer.RUINS))
                if (floorImpact != null && floorImpact.targetId == null) {
                    Box(Modifier.fillMaxSize().zIndex(BattleLayer.GROUND).drawWithCache {
                        val reaction = ArenaFloorReaction(floorImpact, 1.dp.toPx())
                        val contact = Offset(size.width * .5f, footLine)
                        val radius = size.width * .43f
                        onDrawBehind { reaction.draw(this, contact, radius, progress()) }
                    })
                }
                if (!victoryCelebration && activeDiorama != null) {
                    val rearFootY = feetFor(EnemyGroundPose(0.5f, EnemySceneTuning.rearGroundY), boss = false)
                    val frontFootY = feetFor(EnemyGroundPose(0.5f, EnemySceneTuning.frontGroundY), boss = false)
                    val maxUnit = (enemyGroundSpace * 0.62f).coerceAtLeast(36.dp)
                    val unitHeightDp = (artWidth / 2.4f * 0.82f).coerceIn(minOf(36.dp, maxUnit), maxUnit)
                    val propReflection = draggedElement?.takeIf { isValidHover } ?: floorImpact?.tint
                    DioramaMidPropsLayer(
                        plan = activeDiorama,
                        artWidth = artWidth,
                        rearFootY = rearFootY,
                        frontFootY = frontFootY,
                        unitHeightDp = unitHeightDp,
                        lighting = lighting,
                        reflection = propReflection,
                        reducedMotion = reducedMotionEnabled,
                        cameraStrength = cameraStrength,
                        cameraFocus = cameraFocus,
                        effectProgress = progress,
                        shakeX = { if (replayAnchors != null && enemyAttack != null) 0f else shakeX.value },
                        shakeY = { if (replayAnchors != null && enemyAttack != null) 0f else shakeY.value }
                    )
                    DioramaNearFrameLayer(
                        plan = activeDiorama,
                        reducedMotion = reducedMotionEnabled,
                        cameraStrength = cameraStrength,
                        cameraFocus = cameraFocus,
                        effectProgress = progress
                    )
                }
                if (!victoryCelebration) state.enemies.forEachIndexed { index, enemy ->
                    key(enemy.instanceId) {
                        val ground = enemyGroundPose(index, state.enemies.size)
                        val spec = world.assets.enemyVisualSpec(enemy.kind)
                        val spriteWidth = artLaneWidth * spec.framing.widthFraction
                        val isBoss = spec.role == EnemyRole.CHEFE
                        val footY = feetFor(ground, isBoss)
                        val displayScale = spec.framing.displayScale
                        val scaledHeight = (if (isBoss) bossGroundSpace else enemyGroundSpace) * EnemySceneTuning.spriteHeightFraction * displayScale
                        val spriteHeight = if (isBoss) {
                            bossSpriteBoxHeight(footY.value, bossArtTop.value, scaledHeight.value, bossPoseHeadroom(spec, bossAttackPoses), bossGap).dp
                        } else {
                            val restPainter = battleBitmapPainter(spec.art(EnemyPose.ESPERA).spriteRes)
                            val restAspect = restPainter.intrinsicSize.let {
                                if (it.isSpecified && it.height > 0f) it.width / it.height else 0.9f
                            }
                            val naturalFitHeight = spriteWidth / restAspect + BossStageTuning.SPRITE_FLOOR_PADDING_DP.dp
                            minOf(scaledHeight, naturalFitHeight).coerceIn(0.dp, (footY - enemyArtTop).coerceAtLeast(0.dp))
                        }
                        val villagePack = lighting == ArenaLighting.VILLAGE && state.enemies.size == 2 &&
                            (enemy.kind == EnemyKind.ECO_LOBO || enemy.kind == EnemyKind.LOBO_ALFA)
                        val inset = if (villagePack) .092f * (1f - ground.depth) else 0f
                        val artX = .5f + (ground.x - .5f) * (.76f + .24f * ground.depth) - inset
                        val x = (artWidth * artX - spriteWidth / 2).coerceIn(0.dp, (artWidth - spriteWidth).coerceAtLeast(0.dp))
                        val damage = event as? CombatDomainEvent.DamageDealtToEnemy
                        val hit = enemy.instanceId == enemyHit && damage != null && (damage.hpLost > 0 || damage.absorbedByGuard > 0)
                        val attacking = enemy.instanceId == enemyAttack && enemy.isAlive
                        val durationMs = frame?.durationMs ?: 600
                        val direction = if (ground.x < .5f) -1f else 1f
                        val recoilScale = spec.personality.hurt.recoilScale
                        val recoil = remember(progress, direction, hit, reducedMotionEnabled, recoilScale) {
                            val sample = derivedStateOf {
                                enemyImpactPose(if (hit) progress() else 0f, direction, hit, reducedMotionEnabled)
                                    .withRecoilScale(recoilScale)
                            }
                            val read: () -> EnemyImpactPose = { sample.value }
                            read
                        }
                        val hurtSeconds = remember(progress, hit, durationMs) {
                            if (hit) {
                                { (progress() - BATTLE_IMPACT) / (1f - BATTLE_IMPACT) * (durationMs / 1000f) }
                            } else null
                        }
                        val targetDirection = if ((event as? CombatDomainEvent.DamageDealtToHero)?.targetHeroId == HeroId.RHEN) -1 else 1
                        val sideRoom = if (targetDirection < 0) x.value else (artWidth - x - spriteWidth).value
                        val lensTravel = targetDirection * sideRoom.coerceIn(0f, 16f)
                        val staging = remember(progress, attacking, spec, lensTravel, reducedMotionEnabled, durationMs) {
                            val sample = derivedStateOf {
                                if (attacking) enemyAttackStaging(
                                    spec.personality.attack.style, progress(), lensTravel,
                                    reducedMotionEnabled, durationMs
                                ) else AttackStaging.None
                            }
                            val read: () -> AttackStaging = { sample.value }
                            read
                        }
                        val enemyLabel = enemyLabels.getValue(enemy.instanceId)
                        val breakLine = remember(state, enemy, enemyLabels, playbackMode, frame == null) {
                            duoBreakLineFor(state, enemy, enemyLabels, playback = playbackMode || frame != null)
                        }
                        val y = footY - spriteHeight
                        val placement = Modifier.offset(x = x, y = y)
                            .wrapContentSize(Alignment.TopStart, unbounded = true).size(spriteWidth, spriteHeight)
                        val laneX = (maxWidth * ground.x - laneWidth / 2).coerceIn(0.dp, (maxWidth - laneWidth).coerceAtLeast(0.dp))
                        val tight = state.enemies.size >= 3
                        Box(
                            Modifier.offset(x = laneX, y = bossBarBottom)
                                .width(laneWidth)
                                .height((maxHeight - bossBarBottom).coerceAtLeast(1.dp))
                                .zIndex(BattleLayer.DISTANCE)
                                .onGloballyPositioned {
                                    val rect = it.boundsInRoot()
                                    if (laneBounds[enemy.instanceId] != rect) {
                                        laneBounds[enemy.instanceId] = rect
                                        reportEnemyDropBounds(enemy)
                                    }
                                }
                                .then(
                                    // R-4: the wide lane only widens the touch; TalkBack's one stop is the plate below.
                                    if (onEnemyClick != null && enemy.isAlive) {
                                        Modifier.clearAndSetSemantics {}.clickable(
                                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                            indication = null
                                        ) { onEnemyClick(enemy.instanceId) }
                                    } else Modifier
                                )
                        )
                        EnemySceneSprite(enemy, ground, idleClock, recoil, highlightedEnemyId == enemy.instanceId,
                            isValidHover, enemy.instanceId in selectableEnemyIds, onEnemyClick?.let { { it(enemy.instanceId) } },
                            placement = placement,
                            modifier = placement.zIndex(BattleLayer.SPRITES + (if (attacking) .55f else 0f) + ground.depth * .25f).onGloballyPositioned {
                                record("enemy:${enemy.instanceId}", it)
                                reportEnemyDropBounds(enemy)
                                if (index == 0) {
                                    val floorY = it.battleLayoutRect().bottom - BossStageTuning.SPRITE_FLOOR_PADDING_DP * density
                                    if (effectAnchors.floorY != floorY) effectAnchors.floorY = floorY
                                    onGroundBaseline(floorY)
                                }
                            },
                            reducedMotion = reducedMotionEnabled, hurtSeconds = hurtSeconds, hurtSeed = (frame?.index ?: 0).toLong(),
                            staging = staging, deathTimeScale = slowMotion, motionRunning = motionRunning,
                            enemyLabel = enemyLabel, rules = rules, extraDescriptionPt = breakLine?.descriptionPt,
                            floor = groundMaterial, lighting = lighting,
                            reflection = draggedElement.takeIf { enemy.isAlive && highlightedEnemyId == enemy.instanceId && isValidHover },
                            arrivalProgress = {
                                if (arrivalEnabled && enemy.isAlive)
                                    ((clockSeconds(idleClock.value) * 1000f - index * ENEMY_ARRIVAL_STAGGER_MS) / ENEMY_ARRIVAL_MS).coerceIn(0f, 1f)
                                else 1f
                            },
                            arrivalFacing = if (ground.x <= .5f) 1 else -1,
                            oppositeRestFacing = villagePack && ground.depth == 0f,
                            floorImpact = floorImpact?.takeIf { it.targetId == enemy.instanceId },
                            effectProgress = progress, cameraStrength = cameraStrength, cameraFocus = cameraFocus,
                            shakeX = { if (replayAnchors != null && enemyAttack != null) 0f else shakeX.value },
                            shakeY = { if (replayAnchors != null && enemyAttack != null) 0f else shakeY.value },
                            hitTint = frame?.let(::battleSignature)?.tint ?: world.attack)
                        // Target chip sits at the feet (near the ground sigil) so the overhead HUD stays uncluttered.
                        if (enemy.instanceId in selectableEnemyIds && enemy.isAlive) Box(
                            Modifier.offset(x = laneX, y = (footY - 28.dp).coerceAtLeast(y)).width(laneWidth).zIndex(BattleLayer.HUD),
                            contentAlignment = Alignment.TopCenter
                        ) { EnemyTargetChip(enemy.instanceId, compact = laneWidth < 140.dp, outcome = enemyTargetOutcomes[enemy.instanceId]) }
                        if (isBoss) {
                            if (bossBarInStage) BossBarSlot(enemy, state.turnNumber, onEnemyClick?.let { { it(enemy.instanceId) } },
                                Modifier.align(Alignment.TopCenter).fillMaxWidth().zIndex(BattleLayer.HUD).onSizeChanged { bossBarHeightPx = it.height },
                                frostTurnsLeft = enemyFrostTurnsLeft(state, enemy), breakLine = breakLine, rules = rules,
                                plan = planningOnly(enemyPlanFields[enemy.instanceId]), forecast = planningOnly(forecastLines[enemy.instanceId]))
                        } else {
                            val measuredPx = labelHeights[enemy.instanceId] ?: 0
                            val measuredDp = if (measuredPx > 0) with(displayDensity) { measuredPx.toDp() }
                                else if (compactText) 54.dp else 46.dp
                            val labelTop = (y - measuredDp - 6.dp).coerceAtLeast(bossBarBottom)
                            Box(
                                Modifier.offset(x = laneX, y = labelTop).width(laneWidth).zIndex(BattleLayer.HUD)
                                    .onSizeChanged { labelHeights[enemy.instanceId] = it.height }
                                    .testTag("enemy-life:${enemy.instanceId}")
                                    // UX-8: one button for TalkBack, "Eco-Lobo 1, 55 de 55, ataca Rhen com 12" + "Escolher alvo".
                                    .then(if (onEnemyClick != null && enemy.isAlive) Modifier
                                        .clickable(onClickLabel = ENEMY_TARGET_CLICK_LABEL_PT, role = Role.Button) { onEnemyClick(enemy.instanceId) }
                                        .semantics { contentDescription = enemyPlateDescriptionPt(enemyLabel, enemy) }
                                        else Modifier),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                EnemyBattleLabel(
                                    enemy = enemy,
                                    label = enemyLabel,
                                    compact = compactArena || state.enemies.size > 1,
                                    turn = state.turnNumber,
                                    tight = tight,
                                    frostTurnsLeft = enemyFrostTurnsLeft(state, enemy),
                                    reducedMotion = reducedMotionEnabled,
                                    maxVisualWidth = if (state.enemies.size == 1) 188.dp else 168.dp,
                                    rules = rules,
                                    breakLine = breakLine,
                                    plan = planningOnly(enemyPlanFields[enemy.instanceId]),
                                    forecast = planningOnly(forecastLines[enemy.instanceId])
                                )
                            }
                        }
                    }
                }
                val mistHeight = (maxHeight * .28f).coerceAtMost(42.dp)
                val mistTop = with(LocalDensity.current) { (footLine.toDp() - mistHeight * .42f).coerceAtLeast(0.dp) }
                ArenaGroundMist(groundMaterial,
                    Modifier.offset(y = mistTop).fillMaxWidth().height(mistHeight).zIndex(BattleLayer.GROUND),
                    focusX = cameraFocus, clock = ambientSeconds,
                    compression = floorImpact?.let { { battleImpactPulse(progress()) } })
                if (!reducedMotionEnabled) AmbientParticles(ambientStyle, particleSeed xor 0x77a1L, ambientSeconds, front = true,
                    modifier = Modifier.offset(y = bossArtTop).width(artWidth).height(bossGroundSpace)
                        .clipToBounds().graphicsLayer {
                            val push = if (cameraStrength == 0f) 0f else arenaCameraPush(progress()) * cameraStrength
                            scaleX = 1f + push * .10f
                            scaleY = scaleX
                            translationX = (28f * (cameraFocus - .5f) * push).dp.toPx()
                        }.zIndex(BattleLayer.IMPACT).testTag("ambient-particles"))
                if (frame != null || victoryCelebration) {
                    if (visualOverlay != null) {
                        val overlayTop = bossArtTop.coerceAtMost((maxHeight - 64.dp).coerceAtLeast(0.dp))
                        val overlayHeight = (maxHeight - overlayTop).coerceAtLeast(1.dp)
                        Box(Modifier.offset(y = overlayTop).width(artWidth).height(overlayHeight)
                            .clipToBounds().zIndex(BattleLayer.HUD), content = visualOverlay)
                    }
                }
            }
            if (playbackMode && (frame != null || keepPlaybackSlotSpace)) {
                val cardSpace = when {
                    compactText && screenHeight <= 600 -> 58.dp
                    compactText -> 66.dp
                    screenHeight <= 600 -> 110.dp
                    compactArena -> 118.dp
                    else -> 148.dp
                }
                Box(Modifier.fillMaxWidth().height(cardSpace).zIndex(BattleLayer.CARD)) {
                    if (frame != null) {
                        BattleCardSlot(
                            frame = frame,
                            viewer = activeHeroId,
                            reduced = reducedMotionEnabled,
                            progress = progress,
                            modifier = Modifier.fillMaxSize(),
                            onCardBounds = { rect ->
                                if (rect == null) bounds.remove("card:active") else bounds["card:active"] = rect
                            }
                        )
                    }
                }
                if (frame != null) {
                    BattleTurnBanner(frame, activeHeroId, Modifier.zIndex(BattleLayer.HUD))
                } else {
                    Spacer(Modifier.fillMaxWidth().height(maxOf(24.dp, 17.dp * LocalDensity.current.fontScale + 7.dp)))
                }
            }

            Row(Modifier.fillMaxWidth().zIndex(BattleLayer.HUD), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(HeroId.RHEN, HeroId.ILSA).forEach { id ->
                    val hero = state.hero(id)
                    val heroEvent = event as? CombatDomainEvent.DamageDealtToHero
                    val isHurt = heroEvent?.targetHeroId == id && impact && (heroEvent.hpLost > 0 || heroEvent.absorbedByGuard > 0)
                    Column(Modifier.weight(1f)) {
                        val marker = telegraph?.markerFor(id) ?: TargetMarker.NONE
                        val hovered = highlightedHeroId == id
                        val isTarget = id in selectableHeroIds
                        val targetTint = when {
                            hovered && !isValidHover -> world.danger
                            hovered || isTarget -> world.defense
                            else -> null
                        }
                        val heroThreatTint = world.danger.takeIf { marker != TargetMarker.NONE }
                        Box(Modifier.fillMaxWidth()) {
                        val guardOnlyBlock = heroEvent != null && heroEvent.hpLost == 0 && heroEvent.absorbedByGuard > 0
                        val targetBgTint = when {
                            hovered && isValidHover -> world.defense.copy(alpha = 0.24f)
                            hovered && !isValidHover -> world.danger.copy(alpha = 0.18f)
                            isTarget -> world.defense.copy(alpha = 0.11f)
                            victoryCelebration -> world.background.copy(alpha = 0.56f)
                            else -> Color.Transparent
                        }
                        val heroVictoryBorder = if (victoryCelebration) world.gold.copy(alpha = if (hero.hp > 0) 0.42f else 0.16f) else null
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .testTag("battle-hero:${id.name}")
                                .onGloballyPositioned {
                                    record("hero:${id.name}", it)
                                    onHeroBounds(if (id == activeHeroId) "self" else "partner", it.boundsInRoot())
                                }
                                .graphicsLayer {
                                    val heroRecoil = if (isHurt && !reducedMotionEnabled) enemySpringImpulse(progress()) else 0f
                                    if (heroRecoil != 0f) {
                                        translationX = (if (id == HeroId.RHEN) -1f else 1f) * 2.dp.toPx() * heroRecoil
                                        translationY = 3.dp.toPx() * kotlin.math.abs(heroRecoil)
                                        val s = (1f - 0.055f * kotlin.math.abs(heroRecoil)).coerceIn(0.92f, 1.04f)
                                        scaleX = s
                                        scaleY = s
                                    } else {
                                        translationX = 0f
                                        translationY = 0f
                                        scaleX = 1f
                                        scaleY = 1f
                                    }
                                }
                                .background(targetBgTint, GameShapes.Panel)
                                .then(
                                    when {
                                        targetTint != null -> Modifier.border(if (hovered) 2.dp else 1.2.dp, targetTint.copy(alpha = if (hovered) 0.95f else 0.72f), GameShapes.Panel)
                                        heroVictoryBorder != null -> Modifier.border(1.dp, heroVictoryBorder, GameShapes.Panel)
                                        else -> Modifier
                                    }
                                )
                                .then(if (onHeroClick != null) Modifier.clickable { onHeroClick(id) }
                                    else if (id != activeHeroId && onPartnerClick != null) Modifier.clickable(onClick = onPartnerClick) else Modifier)
                                .padding(horizontal = if (victoryCelebration) 8.dp else 4.dp, vertical = if (victoryCelebration) 6.dp else if (compactHeroBar) 2.dp else 5.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Image(world.assets.heroPainter(id, avatar = true), null,
                                contentScale = ContentScale.Crop, modifier = Modifier.size(35.dp)
                                    .onGloballyPositioned { record("portrait:" + id.name, it) }
                                    .graphicsLayer {
                                        transformOrigin = TransformOrigin(.5f, 1f)
                                        translationX = if (isHurt && !reducedMotionEnabled) {
                                            (if (id == HeroId.RHEN) -1f else 1f) * 6.dp.toPx() * enemySpringImpulse(progress())
                                        } else 0f
                                    }
                                    .heroPortraitDepth(targetTint, hovered, heroThreatTint, if (id == HeroId.RHEN) world.attack else world.defense)
                                    .portraitLight(
                                        focus = if (id == (frame?.card?.heroId ?: activeHeroId))
                                            draggedElement ?: if (id == HeroId.RHEN) world.attack else world.defense else null,
                                        guard = hero.guard > 0,
                                        linked = partnerArmed || event is CombatDomainEvent.BridgeTransferred,
                                        hit = if (guardOnlyBlock) world.defense else world.attack,
                                        resonance = { if (reducedMotionEnabled) .72f else .61f + .31f * sin(idleClock.value * 2f) },
                                        impact = { if (!isHurt) 0f else if (reducedMotionEnabled) .64f
                                            else (1f - (progress() - BATTLE_IMPACT) / .28f).coerceIn(0f, 1f) }
                                    ).clip(CircleShape))
                            Column(Modifier.weight(1f)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    WordSafeText(id.displayName, color = world.text, fontWeight = FontWeight.Bold,
                                        fontSize = if (compactHeroBar) 13.5.sp else 16.sp,
                                        lineHeight = if (compactHeroBar) 15.sp else 18.5.sp,
                                        maxLines = 1, style = heroTextStyle.copy(fontFamily = GameDisplayFont), modifier = Modifier.weight(1f),
                                        textModifier = Modifier.testTag("combat-hero-name:${id.name}"))
                                    Text("${hero.hp}/${hero.maxHp}", color = world.text,
                                        fontSize = if (compactHeroBar) 10.5.sp else 12.5.sp,
                                        lineHeight = if (compactHeroBar) 12.sp else 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1, style = heroTextStyle)
                                }
                                val hp by animateFloatAsState(hero.hp.toFloat() / hero.maxHp,
                                    if (reducedMotionEnabled || !playbackMode) snap() else tween(170), label = "hero-health")
                                val guard by animateFloatAsState(hero.guard.toFloat(),
                                    if (reducedMotionEnabled || !playbackMode) snap() else tween(170), label = "hero-guard")
                                LinearProgressIndicator(progress = { hp }, color = world.recovery,
                                    trackColor = world.track, modifier = Modifier.fillMaxWidth().height(4.dp).drawWithContent {
                                        drawContent()
                                        val guardWidth = size.width * (guard / hero.maxHp).coerceIn(0f, 1f)
                                        if (guardWidth > 0f) drawLine(world.defense, Offset(0f, size.height * .5f),
                                            Offset(guardWidth, size.height * .5f), strokeWidth = size.height * .46f)
                                    })
                                if (victoryCelebration) {
                                    if (hero.hp <= 0) {
                                        Text("Caído", color = world.muted, fontSize = 11.sp)
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        RoleIcon(CardType.GUARD, Modifier.size(if (compactHeroBar) 11.dp else 13.dp), world.defense)
                                        Text("${hero.guard}", color = world.text,
                                            fontSize = if (compactHeroBar) 10.5.sp else 12.sp,
                                            lineHeight = if (compactHeroBar) 12.sp else 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1, style = heroTextStyle)
                                        if (playbackMode || id != activeHeroId) WordSafeText(
                                            heroBarUltimatePt(hero, rules),
                                            color = if (hero.sparks >= rules.sparkMeterMax) world.gold else world.accent,
                                            fontWeight = if (hero.sparks >= rules.sparkMeterMax) FontWeight.Bold else FontWeight.SemiBold,
                                            fontSize = if (compactHeroBar) 10.5.sp else 12.sp,
                                            lineHeight = if (compactHeroBar) 12.sp else 14.sp,
                                            maxLines = 1, style = heroTextStyle,
                                            // R-5: the anchor where the replay's Centelha mote lands (the meter's own text).
                                            modifier = Modifier.weight(1f, fill = false)
                                                .onGloballyPositioned { record(sparkMeterAnchorKey(id), it) }
                                                .semantics { contentDescription = ultimateStatusPt(hero, rules) })
                                        if (id in selectableHeroIds) WordSafeText("Alvo", color = world.defense,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = if (compactHeroBar) 10.5.sp else 12.sp,
                                            lineHeight = if (compactHeroBar) 12.sp else 14.sp,
                                            maxLines = 1, style = heroTextStyle)
                                    }
                                    // L1-2 (DS-1): what the enemies announced against this hero, as the engine sums it (own line: the row
                                    // above already holds Guarda, Supremo and "Alvo").
                                    planningOnly(heroThreats[id])?.let { threat ->
                                        HeroThreatLabel(id, threat, fontSize = if (compactHeroBar) 10.sp else 11.sp,
                                            lineHeight = if (compactHeroBar) 12.sp else 13.sp,
                                            modifier = Modifier.fillMaxWidth(), style = heroTextStyle)
                                    }
                                    // L1-3 (UX-3): the partner's public signals stay in sight, on their own line of the partner's card.
                                    // A-2 (R2 review): it no longer floats over the name, which anchors "Apoiar" and the Vida reading.
                                    if (partnerSignal != null && id != activeHeroId && planningOnly(partnerSignal) != null) Text(
                                        partnerSignal.shortPt, color = world.onAccent,
                                        fontSize = if (compactHeroBar) 10.sp else 11.sp, lineHeight = if (compactHeroBar) 12.sp else 13.sp,
                                        fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, style = heroTextStyle,
                                        modifier = Modifier.padding(top = 2.dp).background(world.accent.copy(alpha = .92f), GameShapes.Panel)
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                            .testTag("partner-signal-chip")
                                            .clearAndSetSemantics { contentDescription = partnerSignal.spokenPt })
                                }
                            }
                        }
                        if (marker != TargetMarker.NONE && telegraph != null) Text(marker.labelPt, color = Color.White, fontSize = 10.sp,
                            lineHeight = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                            modifier = Modifier.align(Alignment.TopEnd).offset(y = (-7).dp)
                                .background(world.danger.copy(alpha = if (marker == TargetMarker.PRIMARY) .95f else .78f), GameShapes.Panel)
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                .testTag("special-target:${id.name}")
                                .semantics { contentDescription = "${marker.describedAs}, ${telegraph.titlePt}" })
                        }
                    }
                }
            }
        }
        if (replayAnchors == null && threat != null) {
            ArenaThreatLight(threat, reducedMotionEnabled, ambientSeconds,
                Modifier.matchParentSize().zIndex(BattleLayer.IMPACT))
        }
        if (replayAnchors == null && phase2Frame != null && !reducedMotionEnabled) {
            PhaseFlash({ battleImpactPulse(progress()) }, Modifier.matchParentSize().zIndex(BattleLayer.IMPACT))
        }
        if (replayAnchors == null) {
            BattleReplayEffects(localAnchors, frame, progress, reducedMotionEnabled, hitCount, completionVictory, motionRunning)
        }
        if (telegraph != null) {
            SpecialVignette(idleClock, reducedMotionEnabled, Modifier.fillMaxSize())
            SpecialBanner(telegraph, state.turnNumber, reducedMotionEnabled, Modifier.fillMaxSize())
        }
    }
}

/** UX-6: the meter on the hero's card names its unit ("· Centelhas 2/6", "· Supremo pronto"), not "· 2/6 U". */
internal fun heroBarUltimatePt(hero: HeroCombatState, rules: RulesetConfig): String =
    if (hero.ultimateState == UltimateState.READY) "· Supremo pronto"
    else "· Centelhas ${hero.sparks.coerceAtMost(rules.sparkMeterMax)}/${rules.sparkMeterMax}"

@Composable
private fun EnemyBattleLabel(
    enemy: EnemyCombatState,
    label: String,
    compact: Boolean,
    turn: Int,
    tight: Boolean,
    frostTurnsLeft: Int?,
    reducedMotion: Boolean,
    maxVisualWidth: Dp,
    rules: RulesetConfig,
    /** Quebra em Dupla (5.0-J.5): counter, "respondendo ao Chamado" or who the Cobrir protects. Wraps; the label grows with it. */
    breakLine: DuoBreakLine? = null,
    /** L1-2: what the own plan does to this enemy (ghost on the bars, struck intention, "Seu plano" line). */
    plan: EnemyPlanFieldPt? = null,
    /** L1-6: the next step of its cycle, under the intention. */
    forecast: ForecastLinePt? = null
) {
    val world = LocalWorldVisualTheme.current
    val hudShadow = remember { Shadow(Color(0xFF020408), Offset(0f, 1.5f), 6f) }
    val labelTextStyle = LocalTextStyle.current.copy(
        shadow = hudShadow,
        platformStyle = PlatformTextStyle(includeFontPadding = false)
    )
    val scrimModifier = Modifier.drawWithCache {
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        val radius = maxOf(size.width * 0.68f, size.height * 1.05f).coerceAtLeast(1f)
        val wash = Brush.radialGradient(
            0f to Color(0xCC05070C),
            0.58f to Color(0x9905070C),
            0.86f to Color(0x4505070C),
            1f to Color.Transparent,
            center = center,
            radius = radius
        )
        onDrawBehind { drawRect(wash) }
    }
    if (!enemy.isAlive) {
        Row(
            Modifier.widthIn(max = maxVisualWidth).then(scrimModifier)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CombatGlyphIcon(CombatGlyph.DOWN, world.muted.copy(alpha = 0.72f), Modifier.size(12.dp))
            Text(
                text = "$label ·",
                color = world.muted.copy(alpha = 0.72f),
                fontFamily = GameDisplayFont,
                fontWeight = FontWeight.Medium,
                fontSize = if (tight) 11.sp else 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = labelTextStyle
            )
            Text(
                text = "Vencido",
                color = world.muted.copy(alpha = 0.68f),
                fontSize = 11.sp,
                maxLines = 1,
                style = labelTextStyle
            )
        }
        return
    }
    Column(
        Modifier.fillMaxWidth().widthIn(max = maxVisualWidth).then(scrimModifier)
            .padding(horizontal = if (tight) 1.dp else 7.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (tight) 2.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WordSafeText(
                text = label,
                color = world.text,
                fontWeight = FontWeight.Bold,
                fontSize = if (tight) 12.sp else if (compact) 14.5.sp else 15.5.sp,
                lineHeight = if (tight) 14.sp else if (compact) 16.5.sp else 18.sp,
                maxLines = 1,
                style = labelTextStyle.copy(fontFamily = GameDisplayFont),
                modifier = Modifier.weight(1f)
            )
            if (enemy.guard > 0) {
                RoleIcon(CardType.GUARD, Modifier.size(if (tight) 11.dp else 13.dp), world.defense)
                Text(
                    text = "${enemy.guard}",
                    color = world.defense,
                    fontSize = if (tight) 10.5.sp else 12.sp,
                    lineHeight = if (tight) 12.5.sp else 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    style = labelTextStyle
                )
            }
            Text(
                text = "${enemy.hp}/${enemy.maxHp}",
                color = world.text,
                fontSize = if (tight) 11.sp else 12.5.sp,
                lineHeight = if (tight) 13.sp else 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                style = labelTextStyle
            )
        }
        val maxHp = enemy.maxHp.coerceAtLeast(1)
        val hpFraction by animateFloatAsState(
            targetValue = (enemy.hp.toFloat() / maxHp).coerceIn(0f, 1f),
            animationSpec = if (reducedMotion) snap() else tween(180),
            label = "enemy-hp"
        )
        val guardFraction = (enemy.guard.toFloat() / maxHp).coerceIn(0f, 1f)
        val hpBarBrush = remember(world.secondary) {
            Brush.verticalGradient(
                listOf(
                    lerp(world.secondary, Color(0xFFFFE5B4), 0.22f),
                    world.secondary,
                    lerp(world.secondary, Color.Black, 0.20f)
                )
            )
        }
        val rimColor = remember(world.outline) { world.outline.copy(alpha = 0.42f) }
        // L1-2: the ghost of what the own plan takes away. The bar keeps the current value; the part the plan removes turns
        // ivory ([PlanGhostColor]): distinct from the life left and from the empty track, without a second bar.
        val projectedHp = plan?.outcome?.hpAfter?.coerceIn(0, maxHp)
        val projectedGuard = plan?.outcome?.guardAfter?.coerceAtLeast(0)
        val projectedHpFraction = projectedHp?.let { it.toFloat() / maxHp }
        val projectedGuardFraction = projectedGuard?.let { (it.toFloat() / maxHp).coerceIn(0f, 1f) }
        Canvas(Modifier.fillMaxWidth().height(5.dp)
            .then(if (plan == null) Modifier else Modifier.testTag("enemy-projected:${enemy.instanceId}"))) {
            val radius = CornerRadius(size.height * 0.5f, size.height * 0.5f)
            drawRoundRect(Color(0xD90A0D13), cornerRadius = radius)
            if (hpFraction > 0f) {
                drawRoundRect(
                    brush = hpBarBrush,
                    size = Size((size.width * hpFraction).coerceAtLeast(size.height * 0.7f), size.height),
                    cornerRadius = radius
                )
            }
            if (projectedHpFraction != null && projectedHpFraction < hpFraction) {
                val from = size.width * projectedHpFraction
                drawRect(PlanGhostColor, topLeft = Offset(from, 0f), size = Size(size.width * hpFraction - from, size.height))
            }
            if (guardFraction > 0f) {
                val guardWidth = (size.width * guardFraction).coerceAtLeast(size.height * 0.6f)
                drawLine(
                    color = world.defense,
                    start = Offset(0f, size.height * 0.5f),
                    end = Offset(guardWidth, size.height * 0.5f),
                    strokeWidth = size.height * 0.42f,
                    cap = StrokeCap.Round
                )
                if (projectedGuardFraction != null && projectedGuardFraction < guardFraction) {
                    val from = size.width * projectedGuardFraction
                    drawRect(PlanGhostColor, topLeft = Offset(from, size.height * 0.29f),
                        size = Size((guardWidth - from).coerceAtLeast(0f), size.height * 0.42f))
                }
            }
            drawRoundRect(rimColor, cornerRadius = radius, style = Stroke(0.6.dp.toPx()))
        }
        val intent = if (enemy.currentIntention.isCancelled) "Cancelado" else compactEnemyIntentionPt(enemy, rules)
        EnemyIntentionLine(enemy, intent, tight, Modifier.fillMaxWidth(), minimal = true, struckThrough = plan?.strikesIntention == true,
            spokenPt = enemyIntentionSpokenPt(enemy, rules))
        if (plan != null) EnemyPlanLine(enemy.instanceId, plan, if (tight) 10.5.sp else 11.5.sp, if (tight) 12.5.sp else 13.5.sp,
            Modifier.fillMaxWidth(), labelTextStyle)
        if (forecast != null && plan?.outcome?.fallsBeforeActing != true) EnemyForecastLine(enemy.instanceId, forecast,
            if (tight) 10.5.sp else 11.sp, if (tight) 12.5.sp else 13.sp, Modifier.fillMaxWidth(), labelTextStyle)
        if (breakLine != null) DuoBreakEnemyLine(enemy.instanceId, breakLine, if (tight) 11.sp else 12.sp, if (tight) 13.sp else 14.sp,
            Modifier.fillMaxWidth(), labelTextStyle)
        val plainStatuses = buildList {
            if (enemy.scorchStacks > 0) add("Brasa ${enemy.scorchStacks}")
            if (enemy.hasShatter) add("Estilhaçar")
            if (enemy.resistanceUntilEndOfTurn >= turn) add("Resistência")
        }
        val statuses = (plainStatuses + listOfNotNull(delayedMarkChipPt(enemy, tight))).joinToString(" · ")
        val frost = frostTurnsLeft?.let { if (tight) "Geada $it" else "Geada · $it" }
        val mark = delayedMarkDescriptionPt(enemy)
        if (statuses.isNotEmpty() || frost != null) Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            val statusIconSize = if (tight) 11.dp else 12.dp
            if (enemy.scorchStacks > 0) CombatGlyphIcon(CombatGlyph.EMBER, world.attack, Modifier.size(statusIconSize))
            if (enemy.hasShatter || frost != null) RoleIcon(CardType.CONTROL, Modifier.size(statusIconSize), world.control)
            if (mark != null) CombatGlyphIcon(CombatGlyph.HOURGLASS, world.accent, Modifier.size(statusIconSize))
            WordSafeText(
                text = buildAnnotatedString {
                    append(statuses)
                    if (frost != null) {
                        if (statuses.isNotEmpty()) append(" · ")
                        withStyle(SpanStyle(color = world.control)) { append(frost) }
                    }
                },
                fontSize = if (tight) 10.5.sp else 11.5.sp,
                lineHeight = if (tight) 12.5.sp else 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = world.accent,
                maxLines = 1,
                style = labelTextStyle,
                // One tag per node: the frost's when it shows (its tests read it), else the mark's.
                textModifier = (if (frostTurnsLeft != null) Modifier.testTag("enemy-frost:${enemy.instanceId}")
                else if (mark != null) Modifier.testTag("enemy-delayed-mark:${enemy.instanceId}") else Modifier)
                    .then(if (frostTurnsLeft == null && mark == null) Modifier else Modifier.semantics {
                        contentDescription = listOfNotNull(plainStatuses.joinToString(" · "), mark, frostTurnsLeft?.let(::frostDescriptionPt))
                            .filter { it.isNotEmpty() }.joinToString(". ")
                    })
            )
        }
    }
}

@Composable
internal fun BattleCardFace(card: BattleCardVisual, modifier: Modifier = Modifier, compact: Boolean = false, concealed: Boolean = false,
    /** 0.7.0 E1: nível anterior e avanço da troca de arte de uma carta que sobe de nível neste quadro ([rankUpArtBlend]). */
    artFromRank: CardRank? = null, artBlend: Float = 1f) {
    GameCardFace(card, modifier, compact, concealed, artFromRank = artFromRank, artBlend = artBlend)
}

/** O fundo tem pontos menores e lentos. O primeiro plano compartilha o orçamento e cobre só a arena. */
@Composable
private fun AmbientParticles(style: AmbientParticleStyle, seed: Long, clock: () -> Float, front: Boolean, modifier: Modifier = Modifier) {
    val sample = remember { ParticleSample() }
    val rearEmbers = style.emberSlots * 3 / 5
    val rearAsh = style.ashSlots * 3 / 5
    val embers = if (front) style.emberSlots - rearEmbers else rearEmbers
    val ash = if (front) style.ashSlots - rearAsh else rearAsh
    val scale = if (front) 2.35f else .63f
    val strength = if (front) .54f else .57f
    val tint = if (style == AmbientParticleStyle.GRID)
        (if (front) SolvarraVisualTheme.gold else VolteriaPalette.Cyan) else null
    val diffuse = remember(front, style) {
        if (front) {
            val color = when (style) {
                AmbientParticleStyle.DUST -> Color(0xFFC8C1B7)
                AmbientParticleStyle.GRID -> VolteriaPalette.Cyan
                else -> Color(0xFFFFAC63)
            }
            Brush.radialGradient(listOf(color.copy(alpha = .82f), color.copy(alpha = .25f),
                Color.Transparent), Offset.Zero, 1f)
        } else null
    }
    Canvas(modifier.graphicsLayer()) {
        val t = clock() * if (front) 1.34f else .72f
        val top = if (front) size.height * .68f else 0f
        val height = size.height - top
        drawArenaParticles(ParticleKind.EMBER_RISING, seed, embers, t, sample, 0f, top, size.width, height,
            tint = tint, particleScale = scale, opacity = strength, diffuseMote = diffuse)
        drawArenaParticles(ParticleKind.ASH_FALLING, seed xor 0x1234L, ash, t, sample, 0f, top, size.width, height,
            tint = tint, particleScale = scale, opacity = strength, diffuseMote = diffuse)
    }
}

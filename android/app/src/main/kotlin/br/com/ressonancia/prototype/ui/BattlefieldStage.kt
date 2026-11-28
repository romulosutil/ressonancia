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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import br.com.ressonancia.core.content.EnemySkinCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import kotlin.math.*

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
    selectableHeroIds: Set<HeroId> = emptySet(),
    onEnemyBounds: (String, Rect) -> Unit = { _, _ -> },
    onHeroBounds: (String, Rect) -> Unit = { _, _ -> },
    onEnemyClick: ((String) -> Unit)? = null,
    onPartnerClick: (() -> Unit)? = null,
    onHeroClick: ((HeroId) -> Unit)? = null,
    frame: BattleFrame? = null,
    progress: () -> Float = { 0f },
    showHands: Boolean = false,
    motionRunning: Boolean = true,
    onGroundBaseline: (Float) -> Unit = {},
    publicPartnerHand: List<PartnerCardPublicView>? = null,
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
    highlightedHeroId: HeroId? = null,
    playEnemyArrival: Boolean = false
) {
    val world = LocalWorldVisualTheme.current
    val rules = RulesetCatalogue.configFor(state)
    val groundMaterial = floor ?: ArenaGround.of(world.assets.combatBackgroundRes(state.enemies))
    val arrivalEnabled = playEnemyArrival && !reducedMotionEnabled && frame == null
    val compactArena = LocalConfiguration.current.screenHeightDp <= 680
    val bounds = remember { mutableStateMapOf<String, Rect>() }
    val enemyLabels = remember(state.enemies) { combatEnemyLabelsPt(state.enemies) }
    var stageOrigin by remember { mutableStateOf(Offset.Zero) }
    fun record(key: String, coordinates: LayoutCoordinates) { bounds[key] = coordinates.boundsInRoot() }
    val event = frame?.event
    val impact by remember(progress) { derivedStateOf { progress() >= BATTLE_IMPACT } }
    val enemyHit = (event as? CombatDomainEvent.DamageDealtToEnemy)?.targetEnemyId
    val enemyAttack = (event as? CombatDomainEvent.DamageDealtToHero)?.sourceEnemyId
    val idleClock = key(state.combatId, state.attemptId) {
        rememberEnemyIdleClock(!reducedMotionEnabled && motionRunning && state.enemies.any { it.isAlive })
    }
    val ambientTick = remember(idleClock) {
        derivedStateOf(structuralEqualityPolicy()) { (clockSeconds(idleClock.value) * 24f).toInt() / 24f }
    }
    val ambientSeconds = remember(ambientTick) { { ambientTick.value } }
    val telegraph = if (telegraphs) specialTelegraph(state.enemies) else null
    val threat = if (state.overloadThisTurn) VolteriaPalette.Magenta else phaseGradeTintOf(state.enemies)
        ?: world.danger.takeIf { state.enemies.any { enemy -> enemy.isAlive && enemy.isPhase2 } }
    val ambientStyle = when {
        groundMaterial == ArenaGround.GRID -> AmbientParticleStyle.GRID
        ambient != AmbientParticleStyle.NONE -> ambient
        else -> AmbientParticleStyle.DUST
    }
    val particleSeed = remember(state.combatId) { ArenaParticles.seedOf(state.combatId) }
    val density = LocalDensity.current.density
    val attackFrame = enemyAttack != null
    val sfx = LocalEnemySfx.current
    val bossStage = state.enemies.any { world.assets.enemyVisualSpec(it.kind).role == EnemyRole.CHEFE }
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
    val floorImpact = remember(frame, reducedMotionEnabled) {
        if (reducedMotionEnabled) null else arenaFloorImpact(frame)
    }

    Box(modifier.onGloballyPositioned { stageOrigin = it.positionInRoot() }.testTag("battlefield-stage")) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // While an enemy attacks the whole arena draws above the hero row, so a leaping wolf lands in front of the hero it targets.
            Column(Modifier.fillMaxWidth().weight(1f).zIndex(if (attackFrame) 2f else 0f)) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).testTag("enemy-ground-plane")) {
                    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
                    val hasStatuses = state.enemies.any { it.scorchStacks > 0 || it.hasShatter || it.resistanceUntilEndOfTurn >= state.turnNumber ||
                        enemyFrostTurnsLeft(state, it) != null }
                    // A boss has no label under its feet (name, Vida, Carga and intention live in the boss bar at the top), so the floor goes all the way down.
                    val labelSpace = (if (bossStage) 0.dp else if (hasStatuses) 90.dp else 70.dp) * fontScale
                    val groundSpace = (maxHeight - labelSpace).coerceAtLeast(50.dp)
                    val laneWidth = maxWidth / state.enemies.size.coerceAtLeast(1)
                    // The boss bar's measured height (an estimate until its first layout): the boss stands entirely below it.
                    // 0.5.1: with the bar in the screen header the limit is the top of the stage itself.
                    val bossBarBottom = if (!bossBarInStage) 0.dp else if (bossBarHeightPx > 0) with(LocalDensity.current) { bossBarHeightPx.toDp() }
                        else BossStageTuning.BAR_ESTIMATE_DP.dp * fontScale
                    val bossGap = if (bossBarInStage) BossStageTuning.BAR_GAP_DP else BossStageTuning.HEADER_GAP_DP
                    fun feetFor(ground: EnemyGroundPose, boss: Boolean): Dp {
                        if (boss) return groundSpace - BossStageTuning.FEET_ABOVE_PLANE_DP.dp
                        // A fileira traseira recua dentro do mesmo trecho transitável da rua.
                        val rearInset = minOf(groundSpace * .06f, 12.dp) * (1f - ground.depth)
                        return (groundSpace * .94f - rearInset).coerceIn(minOf(64.dp, groundSpace), groundSpace)
                    }
                    val firstIsBoss = state.enemies.firstOrNull()?.let { world.assets.enemyVisualSpec(it.kind).role == EnemyRole.CHEFE } ?: false
                    val footLine = with(LocalDensity.current) {
                        (feetFor(enemyGroundPose(0, state.enemies.size), firstIsBoss) - BossStageTuning.SPRITE_FLOOR_PADDING_DP.dp).toPx()
                    }
                    if (!reducedMotionEnabled) AmbientParticles(ambientStyle, particleSeed, ambientSeconds, front = false,
                        modifier = Modifier.fillMaxSize())
                    if (floorImpact != null && floorImpact.targetId == null) {
                        Box(Modifier.fillMaxSize().drawWithCache {
                            val reaction = ArenaFloorReaction(floorImpact, 1.dp.toPx())
                            val contact = Offset(size.width * .5f, footLine)
                            val radius = size.width * .43f
                            onDrawBehind { reaction.draw(this, contact, radius, progress()) }
                        })
                    }
                    state.enemies.forEachIndexed { index, enemy ->
                        key(enemy.instanceId) {
                            val ground = enemyGroundPose(index, state.enemies.size)
                            val spec = world.assets.enemyVisualSpec(enemy.kind)
                            val spriteWidth = laneWidth * spec.framing.widthFraction
                            val isBoss = spec.role == EnemyRole.CHEFE
                            val footY = feetFor(ground, isBoss)
                            // A scaled figure may rise a little above the ground plane (into the strip under the header badges); the feet stay on the floor line.
                            // A boss never does: its tallest pose stays under the boss bar (Kael was hidden behind the header and the bar at 360 dp).
                            val displayScale = spec.framing.displayScale
                            val scaledHeight = groundSpace * EnemySceneTuning.spriteHeightFraction * displayScale
                            val spriteHeight = if (isBoss)
                                bossSpriteBoxHeight(footY.value, bossBarBottom.value, scaledHeight.value, bossPoseHeadroom(spec, bossAttackPoses), bossGap).dp
                            else scaledHeight.coerceAtMost(footY + if (displayScale > 1f) spec.framing.riseDp.dp else 0.dp)
                            val artX = .5f + (ground.x - .5f) * (.76f + .24f * ground.depth)
                            val x = (maxWidth * artX - spriteWidth / 2).coerceIn(0.dp, (maxWidth - spriteWidth).coerceAtLeast(0.dp))
                            val damage = event as? CombatDomainEvent.DamageDealtToEnemy
                            val hit = enemy.instanceId == enemyHit && damage != null && (damage.hpLost > 0 || damage.absorbedByGuard > 0)
                            val attacking = enemy.instanceId == enemyAttack && frame != null && enemy.isAlive
                            val poseProgress = if (hit || attacking) progress() else 0f
                            val recoil = enemyImpactPose(poseProgress, if (ground.x < .5f) -1f else 1f, hit, reducedMotionEnabled)
                                .withRecoilScale(spec.personality.hurt.recoilScale)
                            // Time since the confirmed impact of the hit playing on this enemy (hit chips and sparks follow it).
                            val hurtSeconds = if (hit)
                                (poseProgress - BATTLE_IMPACT) / (1f - BATTLE_IMPACT) * ((frame?.durationMs ?: 600) / 1000f) else null
                            val attackStyle = spec.personality.attack.style
                            val staging = if (attacking) {
                                val heroKey = "hero:${(event as CombatDomainEvent.DamageDealtToHero).targetHeroId.name}"
                                val target = bounds[heroKey]
                                val me = bounds["enemy:${enemy.instanceId}"]
                                // The contact point is just in front of the portrait in the confirmed target's panel.
                                val toTarget = if (target != null && me != null)
                                    Offset((target.left - me.center.x) / density + 21f,
                                        ((target.top - me.bottom) / density + BossStageTuning.SPRITE_FLOOR_PADDING_DP + 4f).coerceAtLeast(0f))
                                    else Offset.Zero
                                enemyAttackStaging(attackStyle, poseProgress, toTarget, spec.framing.facing, reducedMotionEnabled, frame?.durationMs ?: 600)
                            } else AttackStaging.None
                            val enemyLabel = enemyLabels.getValue(enemy.instanceId)
                            EnemySceneSprite(enemy, ground, idleClock,
                                recoil, highlightedEnemyId == enemy.instanceId, isValidHover,
                                enemy.instanceId in selectableEnemyIds, onEnemyClick?.let { { it(enemy.instanceId) } },
                                // wrapContentSize(unbounded): a boss taller than the plane (it rises behind the header badges) must keep its size instead of being clamped by the plane's constraints.
                                modifier = Modifier.offset(x = x, y = footY - spriteHeight).wrapContentSize(Alignment.TopStart, unbounded = true).size(spriteWidth, spriteHeight)
                                    .zIndex(ground.zIndex).onGloballyPositioned {
                                        record("enemy:${enemy.instanceId}", it)
                                        onEnemyBounds(enemy.instanceId, it.boundsInRoot())
                                        if (index == 0) onGroundBaseline(
                                            it.boundsInRoot().bottom - BossStageTuning.SPRITE_FLOOR_PADDING_DP * density
                                        )
                                    },
                                reducedMotion = reducedMotionEnabled, hurtSeconds = hurtSeconds, hurtSeed = (frame?.index ?: 0).toLong(),
                                staging = staging, deathTimeScale = slowMotion, motionRunning = motionRunning,
                                enemyLabel = enemyLabel, floor = groundMaterial,
                                arrivalProgress = {
                                    if (arrivalEnabled && enemy.isAlive)
                                        ((clockSeconds(idleClock.value) * 1000f - index * ENEMY_ARRIVAL_STAGGER_MS) / ENEMY_ARRIVAL_MS).coerceIn(0f, 1f)
                                    else 1f
                                },
                                arrivalFacing = if (ground.x <= .5f) 1 else -1,
                                floorImpact = floorImpact?.takeIf { it.targetId == enemy.instanceId },
                                effectProgress = progress,
                                cameraStrength = cameraStrength,
                                cameraFocus = cameraFocus,
                                cameraShakeDp = if (reducedMotionEnabled) 0f else shake,
                                frameDurationMs = frame?.durationMs ?: 600)
                            val laneX = (maxWidth * ground.x - laneWidth / 2).coerceIn(0.dp, (maxWidth - laneWidth).coerceAtLeast(0.dp))
                            val tight = state.enemies.size >= 3
                            // The boss's chip sits at the feet (the top belongs to the boss bar).
                            if (enemy.instanceId in selectableEnemyIds && enemy.isAlive) Box(
                                Modifier.offset(x = laneX, y = if (isBoss) footY - 30.dp else (footY - spriteHeight).coerceAtLeast(0.dp)).width(laneWidth).zIndex(4f),
                                contentAlignment = Alignment.TopCenter
                            ) { EnemyTargetChip(enemy.instanceId, compact = laneWidth < 140.dp) }
                            if (isBoss) {
                                if (bossBarInStage) BossBarSlot(enemy, state.turnNumber, onEnemyClick?.let { { it(enemy.instanceId) } },
                                    Modifier.align(Alignment.TopCenter).fillMaxWidth().zIndex(6f).onSizeChanged { bossBarHeightPx = it.height },
                                    frostTurnsLeft = enemyFrostTurnsLeft(state, enemy))
                            } else {
                                val planeHeight = maxHeight
                                var labelHeight by remember { mutableIntStateOf(0) }
                                Box(Modifier.offset {
                                    // A mixed boss encounter leaves the full floor for the boss; its smaller enemies still need
                                    // room for HP and intention above the hero row, including taller text at font scale 1.5.
                                    val limit = (planeHeight.roundToPx() - labelHeight - 3.dp.roundToPx()).coerceAtLeast(0)
                                    IntOffset(laneX.roundToPx(), (footY + 3.dp).roundToPx().coerceIn(0, limit))
                                }.width(laneWidth).zIndex(2f + ground.zIndex)
                                    .onSizeChanged { labelHeight = it.height }
                                    .onGloballyPositioned { record("enemy-label:${enemy.instanceId}", it) }
                                    .testTag("enemy-life:${enemy.instanceId}")
                                    .then(if (onEnemyClick != null && enemy.isAlive) Modifier.clickable { onEnemyClick(enemy.instanceId) } else Modifier)) {
                                    EnemyBattleLabel(enemy, enemyLabel, compactArena || state.enemies.size > 1,
                                        state.turnNumber, tight, enemyFrostTurnsLeft(state, enemy))
                                }
                            }
                        }
                    }
                    val mistHeight = (maxHeight * .28f).coerceAtMost(42.dp)
                    val mistTop = with(LocalDensity.current) { (footLine.toDp() - mistHeight * .42f).coerceAtLeast(0.dp) }
                    ArenaGroundMist(groundMaterial,
                        Modifier.offset(y = mistTop).fillMaxWidth().height(mistHeight).zIndex(1.35f), focusX = cameraFocus,
                        compression = floorImpact?.let { { battleImpactPulse(progress()) } })
                    if (!reducedMotionEnabled) AmbientParticles(ambientStyle, particleSeed xor 0x77a1L, ambientSeconds, front = true,
                        modifier = Modifier.fillMaxSize().zIndex(1.5f).testTag("ambient-particles"))
                    if (threat != null) ArenaThreatLight(threat, reducedMotionEnabled, ambientSeconds,
                        Modifier.fillMaxSize().zIndex(1.6f))
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(HeroId.RHEN, HeroId.ILSA).forEach { id ->
                    val hero = state.hero(id)
                    val heroEvent = event as? CombatDomainEvent.DamageDealtToHero
                    val isHurt = heroEvent?.targetHeroId == id && impact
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
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .testTag("battle-hero:${id.name}")
                                .onGloballyPositioned {
                                    record("hero:${id.name}", it)
                                    onHeroBounds(if (id == activeHeroId) "self" else "partner", it.boundsInRoot())
                                }
                                .graphicsLayer {
                                    translationX = if (isHurt && !reducedMotionEnabled) {
                                        val value = progress()
                                        sin(value * 47f) * 6f * (1f - value)
                                    } else 0f
                                }
                                .then(if (isHurt) Modifier.background(world.attack.copy(alpha = .45f), GameShapes.Panel) else Modifier)
                                .then(if (onHeroClick != null) Modifier.clickable { onHeroClick(id) }
                                    else if (id != activeHeroId && onPartnerClick != null) Modifier.clickable(onClick = onPartnerClick) else Modifier)
                                .padding(horizontal = 4.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Image(world.assets.heroPainter(id, avatar = true), null,
                                contentScale = ContentScale.Crop, modifier = Modifier.size(35.dp)
                                    .heroPortraitDepth(targetTint, hovered, heroThreatTint, if (id == HeroId.RHEN) world.attack else world.defense)
                                    .clip(CircleShape))
                            Column(Modifier.weight(1f)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(id.displayName, color = world.text, fontWeight = FontWeight.Bold, fontSize = 15.sp, fontFamily = GameDisplayFont,
                                        maxLines = 1, modifier = Modifier.weight(1f))
                                    Text("${hero.hp}/${hero.maxHp}", color = world.text, fontSize = 10.sp, maxLines = 1)
                                }
                                LinearProgressIndicator(progress = { hero.hp.toFloat() / hero.maxHp }, color = world.recovery,
                                    trackColor = world.track, modifier = Modifier.fillMaxWidth().height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    RoleIcon(CardType.GUARD, Modifier.size(11.dp), world.defense)
                                    Text("${hero.guard}", color = world.text, fontSize = 10.sp)
                                    if (showHands || id != activeHeroId) Text(
                                        if (hero.ultimateState == UltimateState.READY) "· U pronto" else "· ${hero.sparks}/${rules.sparkMeterMax} U",
                                        color = if (hero.sparks >= rules.sparkMeterMax) world.gold else world.muted, fontSize = 10.sp,
                                        modifier = Modifier.semantics { contentDescription = ultimateStatusPt(hero, rules) })
                                    if (id in selectableHeroIds) Text("Alvo", color = world.defense, fontSize = 9.sp)
                                }
                            }
                        }
                        if (marker != TargetMarker.NONE && telegraph != null) Text(marker.labelPt, color = Color.White, fontSize = 9.sp,
                            fontWeight = FontWeight.Bold, maxLines = 1,
                            modifier = Modifier.align(Alignment.TopEnd).offset(y = (-7).dp)
                                .background(world.danger.copy(alpha = if (marker == TargetMarker.PRIMARY) .95f else .78f), GameShapes.Panel)
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                .testTag("special-target:${id.name}")
                                .semantics { contentDescription = "${marker.describedAs}, ${telegraph.titlePt}" })
                        }
                        if (showHands) BoxWithConstraints(Modifier.fillMaxWidth().height(70.dp)
                            .handTrayDepth(world.outline, null, false)
                            .onGloballyPositioned { record("hand:${id.name}", it) }) {
                            val publicHand = publicPartnerHand?.takeIf { id != activeHeroId }
                            val count = maxOf(1, publicHand?.size ?: hero.hand.size)
                            val width = 40.dp
                            val step = ((maxWidth - width) / maxOf(1, count - 1)).coerceIn(0.dp, 32.dp)
                            if (publicHand != null) publicHand.forEachIndexed { i, card ->
                                BattleCardFace(BattleCardVisual(null, card.rank, id, card.memberPhysicalIds, publicCardType = card.cardType, rules = rules),
                                    Modifier.offset(x = step * i).width(width).height(62.dp).testTag("public-partner-back:${card.primaryPhysicalId}"),
                                    compact = true, concealed = true)
                            } else hero.hand.forEachIndexed { i, stack ->
                                BattleCardFace(BattleCardVisual(stack.abilityId, stack.rank, id, stack.members.map { it.id }, rules = rules),
                                    Modifier.offset(x = step * i).width(width).height(62.dp),
                                    compact = true, concealed = id != activeHeroId)
                            }
                        }
                    }
                }
            }
        }
        if (telegraph != null) {
            SpecialVignette(idleClock, reducedMotionEnabled, Modifier.fillMaxSize())
            SpecialBanner(telegraph, state.turnNumber, reducedMotionEnabled, Modifier.fillMaxSize())
        }
        if (frame != null && phase2Frame != null && !reducedMotionEnabled)
            PhaseFlash({ battleImpactPulse(progress()) }, Modifier.fillMaxSize().zIndex(5f))
        if (frame != null) BattleEffects(frame, progress, bounds, stageOrigin, reducedMotionEnabled, activeHeroId, hitCount)
    }
}

@Composable
private fun EnemyBattleLabel(enemy: EnemyCombatState, label: String, compact: Boolean, turn: Int, tight: Boolean, frostTurnsLeft: Int?) {
    val world = LocalWorldVisualTheme.current
    Column(Modifier.fillMaxWidth().background(world.background.copy(alpha = .35f), GameShapes.Panel)
        .padding(horizontal = 5.dp, vertical = 3.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = world.text, fontWeight = FontWeight.Bold, fontFamily = GameDisplayFont, fontSize = if (compact) 14.sp else 17.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (enemy.isAlive) Text("${enemy.hp}/${enemy.maxHp}", color = world.muted, fontSize = 10.sp)
        }
        if (!enemy.isAlive) {
            Text("✓ Vencido", color = world.muted, fontSize = 11.sp)
            return@Column
        }
        LinearProgressIndicator(progress = { (enemy.hp.toFloat() / enemy.maxHp).coerceIn(0f, 1f) }, color = world.secondary,
            trackColor = world.track, modifier = Modifier.fillMaxWidth().height(6.dp))
        if (EnemySkinCatalogue.profileOf(enemy.kind) == EnemyKind.KAEL) Text("${if (enemy.isPhase2) "II · " else ""}⚡ ${enemy.charge}/3 Carga", color = world.secondary, fontSize = 10.sp)
        // With three lanes the move name is dropped ("⚔ 12 em Rhen"); the full text stays in the sprite's accessibility description.
        val intent = if (enemy.currentIntention.isCancelled) "Intenção cancelada" else formatAnimatedEnemyIntentionText(enemy)
            .let { if (tight) it.replace("${enemy.currentIntention.titlePt}: ", "") else it }
        Text(intent,
            color = if (enemy.currentIntention.isSpecial) world.accent else world.text,
            fontSize = if (tight) 10.sp else 11.sp, maxLines = 2, lineHeight = if (tight) 12.sp else 14.sp, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("enemy-intent:${enemy.instanceId}"))
        val plainStatuses = buildList {
            if (enemy.scorchStacks > 0) add("Brasa ${enemy.scorchStacks}")
            if (enemy.hasShatter) add("✧ Estilhaçar")
            if (enemy.resistanceUntilEndOfTurn >= turn) add("◇ Resistência")
        }
        // Sentença em Contagem (0.6.0 Etapa 5): the mark that detonates at the end of the turn, last in the chip.
        val statuses = (plainStatuses + listOfNotNull(delayedMarkChipPt(enemy, tight))).joinToString(" · ")
        // "Olhar do Inverno" (0.5.1): the lingering frost of Ilsa's Congelar, a faded snowflake in the same chip (read from the engine state).
        val frost = frostTurnsLeft?.let { if (tight) "Geada $it" else "Geada · $it" }
        val mark = delayedMarkDescriptionPt(enemy)
        if (statuses.isNotEmpty() || frost != null) Text(buildAnnotatedString {
            append(statuses)
            if (frost != null) {
                if (statuses.isNotEmpty()) append(" · ")
                withStyle(SpanStyle(color = world.control.copy(alpha = .78f))) { append(frost) }
            }
        }, fontSize = 10.sp, color = world.accent, maxLines = 2,
            // One tag per node: the frost's when it shows (its tests read it), else the mark's.
            modifier = (if (frostTurnsLeft != null) Modifier.testTag("enemy-frost:${enemy.instanceId}")
                else if (mark != null) Modifier.testTag("enemy-delayed-mark:${enemy.instanceId}") else Modifier)
                .then(if (frostTurnsLeft == null && mark == null) Modifier else Modifier.semantics {
                    contentDescription = listOfNotNull(plainStatuses.joinToString(" · "), mark, frostTurnsLeft?.let(::frostDescriptionPt))
                        .filter { it.isNotEmpty() }.joinToString(". ")
                }))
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
    val scale = if (front) 1.48f else .63f
    val strength = if (front) .87f else .57f
    val tint = if (style == AmbientParticleStyle.GRID)
        (if (front) SolvarraVisualTheme.gold else VolteriaPalette.Cyan) else null
    Canvas(modifier.graphicsLayer()) {
        val t = clock() * if (front) 1.34f else .72f
        val top = if (front) size.height * .25f else 0f
        val height = size.height - top
        drawArenaParticles(ParticleKind.EMBER_RISING, seed, embers, t, sample, 0f, top, size.width, height,
            tint = tint, particleScale = scale, opacity = strength)
        drawArenaParticles(ParticleKind.ASH_FALLING, seed xor 0x1234L, ash, t, sample, 0f, top, size.width, height,
            tint = tint, particleScale = scale, opacity = strength)
    }
}

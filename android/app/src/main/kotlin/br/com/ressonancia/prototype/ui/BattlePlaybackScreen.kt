package br.com.ressonancia.prototype.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.com.ressonancia.core.content.EnemySkinCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.prototype.ui.diorama.DioramaSceneComposer
import br.com.ressonancia.prototype.ui.diorama.DioramaScenePlan
import br.com.ressonancia.prototype.ui.vfx.LocalVfxRenderKit
import br.com.ressonancia.prototype.ui.vfx.VfxRenderKit
import br.com.ressonancia.prototype.ui.vfx.rememberVfxSprites
import br.com.ressonancia.prototype.ui.vfx.vfxTwoFrameFlash
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** How long a blessing badge floats over the arena (halved at 2x). */
internal const val PERK_BADGE_MS = 1200

internal fun shouldAutoAdvancePlayback(phase: CombatPhase, autoAdvanceNormalTurns: Boolean): Boolean =
    autoAdvanceNormalTurns && phase == CombatPhase.PLANNING

internal fun shouldCompleteAutoAdvanceAfterStep(
    nextIndex: Int,
    frameCount: Int,
    autoAdvance: Boolean
): Boolean = autoAdvance && nextIndex >= frameCount

internal fun resolvePlaybackDisplayFrame(
    frames: List<BattleFrame>,
    activeFrame: BattleFrame?,
    autoAdvance: Boolean
): BattleFrame? =
    activeFrame ?: if (autoAdvance) frames.lastOrNull { it.isFeatured } ?: frames.lastOrNull() else null

@Composable
internal fun BattlePlaybackScreen(
    result: TurnResolutionResult,
    activeHeroId: HeroId,
    activeStepIndex: Int,
    speedMultiplier: Int,
    reducedMotionEnabled: Boolean,
    onUpdateStepIndex: (Int) -> Unit,
    onToggleSpeedMultiplier: (Int) -> Unit,
    onSkipToEnd: () -> Unit,
    onPlaySoundCue: (PlaybackSoundCue) -> Unit,
    onContinue: () -> Unit,
    onConnection: (() -> Unit)? = null,
    publicPartnerHand: List<PartnerCardPublicView>? = null,
    journeySceneId: String? = null,
    sharedBackdrop: Boolean = false,
    dioramaPlanOverride: DioramaScenePlan? = null,
    playbackActive: Boolean = true,
    onBackdropCamera: ((() -> Offset) -> Unit)? = null,
    autoAdvanceNormalTurns: Boolean = true
) {
    val reduced = battleMotionReduced(reducedMotionEnabled, systemAnimationsOff())
    val world = LocalWorldVisualTheme.current
    val frames = remember(result.resultId, publicPartnerHand) { CombatPresentation.frames(result, publicPartnerHand.orEmpty()) }
    val enemyDamage = remember(result.resultId) { result.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>() }
    val index = CombatPresentation.nextFeaturedIndex(frames, activeStepIndex.coerceIn(0, frames.size))
    val frame = frames.getOrNull(index)
    val autoAdvance = shouldAutoAdvancePlayback(result.nextState.phase, autoAdvanceNormalTurns)
    val displayFrame = remember(frames, frame, autoAdvance) {
        resolvePlaybackDisplayFrame(frames, frame, autoAdvance)
    }
    var isPlaying by remember(result.resultId) { mutableStateOf(true) }
    var showDetails by remember(result.resultId) { mutableStateOf(false) }
    var autoContinued by remember(result.resultId) { mutableStateOf(false) }
    val latestContinue by rememberUpdatedState(onContinue)
    val hitCounts = remember(frames) { battleHitCounts(frames) }
    val hitCount = hitCounts.getOrElse(index) { 1 }
    val cutIns = remember(frames) { techniqueCutInsByFrame(frames) }
    val cutIn = cutIns[index]
    var elapsed by remember(result.resultId, index) { mutableFloatStateOf(0f) }
    var playedBeat by remember(result.resultId, index) { mutableIntStateOf(-1) }
    var windupPlayed by remember(result.resultId, index) { mutableStateOf(false) }
    val cues = remember(result.resultId, index) { frame?.let { enemyFrameCues(it) } ?: EnemyFrameCues() }
    val cutInDuration = when {
        reduced -> 400
        cutIn?.isHeroHighlight == true || cutIn?.isEnemySpecial == true -> TECHNIQUE_CUT_IN_DURATION_MS.toInt()
        else -> TECHNIQUE_CUT_IN_COMPACT_DURATION_MS.toInt()
    }
    val duration = ((frame?.durationMs ?: 1) * cues.slowMotion).toInt()
        .coerceAtLeast(if (cutIn != null) cutInDuration else 1)
    val bannerDuration = if (reduced) cutInDuration.toFloat() else
        minOf(cutInDuration.toFloat(), duration * BATTLE_IMPACT)
    val hitstop = if (reduced) 0 else when {
        frame?.card?.ultimate == true && frame.isHit -> 86
        (frame?.event as? CombatDomainEvent.DamageDealtToEnemy)?.isResonance == true -> 90
        frame?.isHit == true && frame.card?.rank == CardRank.GOLD -> 74
        frame?.isHit == true -> maxOf(55, cues.hitstopMs)
        else -> 0
    }
    val progress = remember(result.resultId, index, reduced, duration, hitstop) {
        { if (reduced) 1f else battleProgress(elapsed, duration, hitstop) }
    }
    val displayProgress = remember(frame, progress) {
        if (frame != null) progress else { { 1f } }
    }
    val backdropCamera = remember(frame, progress, reduced) {
        val strength = if (reduced) 0f else arenaCameraStrength(frame)
        val focus = arenaCameraFocusX(frame) - .5f
        {
            val push = if (strength == 0f) 0f else arenaCameraPush(progress()) * strength
            Offset(focus * push, push)
        }
    }
    if (playbackActive && onBackdropCamera != null) SideEffect { onBackdropCamera(backdropCamera) }
    val impactFlash = remember(result.resultId, index, reduced, duration) {
        {
            if (reduced) 0f else vfxTwoFrameFlash(elapsed - duration * BATTLE_IMPACT)
        }
    }
    val committed by remember(progress) { derivedStateOf { progress() >= BATTLE_IMPACT } }
    val visibleCutIn by remember(result.resultId, index, cutIn, bannerDuration) {
        derivedStateOf { cutIn?.takeIf { elapsed < bannerDuration } }
    }
    val resources = LocalContext.current.resources
    val assets = world.assets
    val preparedArtwork = LocalPreparedReplayArtwork.current?.takeIf {
        it.resultId == result.resultId && it.viewer == activeHeroId && publicPartnerHand == null
    }
    val artwork = preparedArtwork?.artwork ?: remember(resources, assets, result.resultId) { ReplayArtwork(resources) }
    if (preparedArtwork == null) {
        LaunchedEffect(artwork, frames, activeHeroId) {
            withContext(Dispatchers.IO) { artwork.prepare(assets, frames, cutIns.values, activeHeroId) }
        }
    }
    val latestSfx by rememberUpdatedState(LocalEnemySfx.current)
    val latestSound by rememberUpdatedState(onPlaySoundCue)
    val tacticalSfx by rememberUpdatedState(LocalBattleSfx.current)
    val stopTacticalSfx = LocalStopBattleSfx.current
    val latestUpdate by rememberUpdatedState(onUpdateStepIndex)
    val owner = LocalLifecycleOwner.current
    if (playbackActive) {
        DisposableEffect(owner) {
            val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_PAUSE) isPlaying = false }
            owner.lifecycle.addObserver(observer)
            onDispose { owner.lifecycle.removeObserver(observer) }
        }
        DisposableEffect(isPlaying, showDetails) {
            if (!isPlaying || showDetails) stopTacticalSfx()
            onDispose { stopTacticalSfx() }
        }
    }
    BackHandler(enabled = playbackActive) { isPlaying = false }
    LaunchedEffect(result.resultId, frame == null, autoAdvance, playbackActive, showDetails) {
        if (frame == null && autoAdvance && playbackActive && !showDetails && !autoContinued) {
            autoContinued = true
            latestContinue()
        }
    }
    LaunchedEffect(result.resultId, index, isPlaying, speedMultiplier, reduced, showDetails, playbackActive) {
        if (!playbackActive || !isPlaying || showDetails || frame == null) return@LaunchedEffect
        val count = if (reduced) 1 else hitCount
        fun playThrough(beat: Int) {
            while (playedBeat < beat) {
                playedBeat++
                val sound = battleSoundFor(frame, playedBeat)
                if (sound == null || !tacticalSfx(sound)) {
                    if (playedBeat == 0) latestSound(frame.step.soundCue)
                }
                if (playedBeat == 0) {
                    cues.impact?.let(latestSfx)
                    cues.fall?.let(latestSfx)
                }
            }
        }
        if (!windupPlayed) {
            cues.windup?.let(latestSfx)
            cutIn?.takeIf { it.isHeroHighlight || it.isEnemySpecial }?.let {
                tacticalSfx(BattleSound(BattleSoundKind.CUT_IN, heroSignature(it.heroId), it.rank, frameIndex = index))
            }
            windupPlayed = true
        }
        if (reduced) playThrough(0)
        val total = duration + hitstop
        var previous = withFrameNanos { it }
        while (elapsed < total) {
            val now = withFrameNanos { it }
            elapsed = (elapsed + (now - previous) / 1_000_000f * speedMultiplier.coerceAtLeast(1)).coerceAtMost(total.toFloat())
            previous = now
            if (!reduced) playThrough(battleBeatAt(battleProgress(elapsed, duration, hitstop), count))
        }
        val nextIndex = CombatPresentation.nextFeaturedIndex(frames, index + 1)
        if (shouldCompleteAutoAdvanceAfterStep(nextIndex, frames.size, autoAdvance)) {
            if (!autoContinued) {
                autoContinued = true
                latestContinue()
            }
        } else {
            latestUpdate(nextIndex)
        }
    }
    // Trigger blessings (0.5.0): each PerkTriggered of the turn floats its emblem when the playback reaches its step; a queue keeps two
    // close triggers apart, and nothing here waits for or blocks the playback cursor.
    val perkCues = remember(result.resultId) { perkTriggerCues(result) }
    val perkShown = remember(result.resultId) { mutableStateListOf<Int>() }
    val perkQueue = remember(result.resultId) { mutableStateListOf<PerkTriggerCue>() }
    LaunchedEffect(result.resultId, index, frame == null) {
        if (frame == null) return@LaunchedEffect
        for (cue in perkCues) if (cue.stepIndex <= index && cue.ordinal !in perkShown) { perkShown += cue.ordinal; perkQueue += cue }
    }
    val perkHead = perkQueue.firstOrNull()
    val perkMs = PERK_BADGE_MS / speedMultiplier.coerceAtLeast(1)
    var perkSoundOrdinal by remember(result.resultId) { mutableIntStateOf(-1) }
    var perkElapsed by remember(result.resultId, perkHead?.ordinal) { mutableFloatStateOf(0f) }
    LaunchedEffect(result.resultId, perkHead?.ordinal, isPlaying, showDetails, speedMultiplier, frame == null, playbackActive) {
        if (playbackActive && perkHead != null && isPlaying && !showDetails && frame != null) {
            if (perkSoundOrdinal != perkHead.ordinal) {
                latestSound(PlaybackSoundCue.PROMOTE)
                perkSoundOrdinal = perkHead.ordinal
            }
            var previous = withFrameNanos { it }
            while (perkElapsed < PERK_BADGE_MS) {
                val now = withFrameNanos { it }
                perkElapsed += (now - previous) / 1_000_000f * speedMultiplier.coerceAtLeast(1)
                previous = now
            }
            perkQueue.remove(perkHead)
        }
    }
    val state = remember(result, frames, index, committed) { CombatPresentation.stateAt(result, frames, index, committed) }
    val display = LocalConfiguration.current
    var groundBaseline by remember(result.resultId, display.screenWidthDp, display.screenHeightDp, display.fontScale) {
        mutableFloatStateOf(0f)
    }
    val replayAnchors = remember(result.resultId) { BattleOverlayAnchors() }
    val densityValue = LocalDensity.current.density
    val vfxSprites = rememberVfxSprites()
    val vfxKit = remember(densityValue, vfxSprites) { VfxRenderKit(densityValue, vfxSprites) }
    val enemyStrike = frame?.event as? CombatDomainEvent.DamageDealtToHero
    val impactStyle = enemyStrike?.let { strike ->
        frame.before.enemies.firstOrNull { it.instanceId == strike.sourceEnemyId }
            ?.let { world.assets.enemyVisualSpec(it.kind).personality.attack.style }
    }
    CompositionLocalProvider(LocalVfxRenderKit provides vfxKit) {
    Box(Modifier.fillMaxSize().then(if (sharedBackdrop) Modifier else Modifier.background(world.background)).testTag("battle-playback")
        .onGloballyPositioned {
            val rect = it.battleLayoutRect()
            if (replayAnchors.viewport != rect) replayAnchors.viewport = rect
        }) {
        Box(Modifier.fillMaxSize().graphicsLayer {
            if (!reduced && enemyStrike != null) {
                val since = (progress() - BATTLE_IMPACT) * duration / 1000f
                val heavy = impactStyle == AttackStyle.GROUND_SLAM
                val shake = stageShakeDp(if (heavy) 8f else 4f, since, false).dp.toPx()
                translationX = shake * (if (enemyStrike.targetHeroId == HeroId.RHEN) -.55f else .55f)
                translationY = shake * if (heavy) 1f else .34f
            }
        }) {
            val backdropRes = world.assets.combatBackdropRes(state.enemies, journeySceneId)
            val enemyKindsKey = remember(state.enemies) { state.enemies.map { it.kind } }
            val dioramaPlan = dioramaPlanOverride ?: remember(backdropRes, state.combatId, enemyKindsKey) {
                DioramaSceneComposer.planFor(backdropRes, state.enemies, state.combatId)
            }
            if (!sharedBackdrop) BattleSceneBackdrop(backdropRes, null, groundBaseline, Modifier.fillMaxSize(),
                world.assets.combatGroundFraction(backdropRes), reduced, dioramaPlan, backdropCamera)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(world.background.copy(alpha = .70f), world.background.copy(alpha = .13f), world.background.copy(alpha = .94f)))))
            PhaseWarmGrade(state.enemies.any { it.isAlive && it.isPhase2 }, Modifier.fillMaxSize(), phaseGradeTintOf(state.enemies))
            arenaThreatTint(state, world.danger)?.let { tint ->
                ArenaThreatLight(tint, reduced, { progress() * 3f }, Modifier.fillMaxSize())
            }
            val isVictoryComplete = frame == null && result.nextState.phase == CombatPhase.VICTORY
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(if (isVictoryComplete) 8.dp else 4.dp)) {
                // 0.5.1: in a local boss fight the boss bar takes the place of the turn label, so the boss stands on the whole stage. In a remote
                // room the "Conexão" button needs that width: the bar stays at the top of the stage there.
                val boss = bossOf(state.enemies) { world.assets.enemyVisualSpec(it) }
                val bossInHeader = boss != null && onConnection == null
                if (isVictoryComplete) {
                    Row(Modifier.fillMaxWidth().zIndex(BattleLayer.HUD),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { isPlaying = false; showDetails = true }) { Text("Histórico") }
                        if (onConnection != null) TextButton(onClick = { isPlaying = false; onConnection() },
                            modifier = Modifier.testTag("remote-connection")) { Text("Conexão") }
                    }
                } else {
                    Row(Modifier.fillMaxWidth().zIndex(BattleLayer.HUD).background(world.background.copy(alpha = .55f), GameShapes.Panel), verticalAlignment = Alignment.CenterVertically) {
                        if (boss != null && bossInHeader) BossBarSlot(boss, state.turnNumber, null, Modifier.weight(1f), compact = true,
                            frostTurnsLeft = enemyFrostTurnsLeft(state, boss))
                        else Text(
                            if (displayFrame == null) "Turno ${result.turnNumber} · Concluído"
                            else "Turno ${result.turnNumber} · Em combate",
                            fontSize = 15.sp,
                            color = world.accent, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
                        )
                        // Narrower buttons next to the boss bar (still 48 dp tall).
                        val buttonPadding = if (bossInHeader) PaddingValues(horizontal = 6.dp) else ButtonDefaults.TextButtonContentPadding
                        TextButton(onClick = { onToggleSpeedMultiplier(if (speedMultiplier == 1) 2 else 1) }, contentPadding = buttonPadding,
                            modifier = if (bossInHeader) Modifier.widthIn(min = 44.dp) else Modifier) { Text("${speedMultiplier}x") }
                        TextButton(onClick = { isPlaying = false; showDetails = true }, contentPadding = buttonPadding) { Text("Histórico") }
                        if (onConnection != null) TextButton(onClick = { isPlaying = false; onConnection() },
                            modifier = Modifier.testTag("remote-connection")) { Text("Conexão") }
                    }
                    // Sobrecarga (0.6.0 Etapa 4): the Rede follows the turn being played back (not tappable here).
                    GridMeterStrip(state, RulesetCatalogue.configFor(state), onOpenHelp = null, overloadPulse = {
                        if (reduced || frame?.event !is CombatDomainEvent.OverloadStarted) 0f else battleImpactPulse(progress())
                    })
                }
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    CompositionLocalProvider(LocalReplayArtwork provides artwork, LocalBattleImpactFlash provides impactFlash) {
                        BattlefieldStage(state, activeHeroId, reduced, Modifier.fillMaxSize(), frame = displayFrame,
                            progress = displayProgress, playbackMode = !isVictoryComplete,
                            keepPlaybackSlotSpace = autoAdvance,
                            motionRunning = playbackActive && (isPlaying || frame == null) && !showDetails,
                            onGroundBaseline = { if (!sharedBackdrop && groundBaseline == 0f && it > 0f) groundBaseline = it },
                            ambient = world.assets.ambientParticleStyle(backdropRes), backdropRes = backdropRes,
                            dioramaPlan = dioramaPlan,
                            slowMotion = cues.slowMotion / speedMultiplier.coerceAtLeast(1),
                            telegraphs = false, bossBarInStage = !bossInHeader, bossAttackPoses = true, hitCount = hitCount,
                            replayAnchors = replayAnchors,
                            victoryCelebration = isVictoryComplete,
                            visualOverlay = {
                                if (isVictoryComplete) {
                                    BattleVictoryCrest(
                                        result = result,
                                        reduced = reduced,
                                        modifier = Modifier.align(Alignment.Center).padding(horizontal = 16.dp).padding(bottom = 28.dp)
                                    )
                                } else if (frame != null) {
                                    perkHead?.let { cue ->
                                        key(cue.ordinal) {
                                            PerkTriggerBadge(cue, reduced, perkMs, Modifier.align(perkCueAlignment(cue, state)),
                                                running = isPlaying && !showDetails)
                                        }
                                    }
                                    visibleCutIn?.let { banner ->
                                        TechniqueCutInBanner(banner, reduced, Modifier.align(Alignment.TopCenter).padding(horizontal = 3.dp),
                                            entry = { (elapsed / TECHNIQUE_CUT_IN_ENTRY_MS).coerceIn(0f, 1f) },
                                            exit = { ((elapsed - (bannerDuration - 130f)) / 130f).coerceIn(0f, 1f) })
                                    }
                                }
                            })
                    }
                }
                // Reserve the same reading area for attacks and support so the arena cannot jump
                // when the next event adds a summary or wraps its title.
                val largeText = LocalDensity.current.fontScale > 1.2f
                val captionHeight = if (largeText) 58.dp else 44.dp
                if (!isVictoryComplete) {
                    GameSurface(color = world.surface, shape = GameShapes.Panel,
                        modifier = Modifier.fillMaxWidth().testTag("battle-caption-surface").then(
                            if (displayFrame == null && !autoAdvance) Modifier.heightIn(min = captionHeight) else Modifier.height(captionHeight)
                        )) {
                        AnimatedContent(displayFrame, transitionSpec = { gameSceneTransition(reduced, 145, animateSize = false) }, label = "battle-caption") { visibleFrame ->
                            Column(Modifier.departingScene(visibleFrame == displayFrame).verticalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (visibleFrame != null || !autoAdvance) {
                                    Text(visibleFrame?.titleFor(activeHeroId) ?: "Sequência concluída", fontSize = 15.sp, color = world.accent,
                                        fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("battle-caption-title").semantics { liveRegion = LiveRegionMode.Polite })
                                }
                                val failure = visibleFrame?.event as? CombatDomainEvent.ActionFailed
                                if (failure != null) {
                                    Text(failure.reason.explanationPt + if (failure.costSpent) " · Ação consumida" else "",
                                        color = world.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                } else if (visibleFrame != null && visibleFrame.summaryPt != null) {
                                    Text(visibleFrame.summaryPt!!, color = world.muted, fontSize = 11.sp, maxLines = 1,
                                        overflow = TextOverflow.Ellipsis)
                                }
                                if (visibleFrame == null && !autoAdvance) {
                                    Text("${enemyDamage.sumOf { it.hpLost }} em Vida · ${enemyDamage.sumOf { it.absorbedByGuard }} na Guarda · ${enemyDamage.sumOf { it.overkillDamage }} excesso",
                                        color = world.text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    confirmedClimaxSummaryPt(result)?.let { outcome ->
                                        Text(outcome, color = world.accent, fontSize = 11.sp, maxLines = 1,
                                            overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag("climax-outcome"))
                                    }
                                }
                            }
                        }
                    }
                }
                val showManualFinishControls = frame == null && !autoAdvance
                AnimatedContent(showManualFinishControls, transitionSpec = { gameSceneTransition(reduced, 150, animateSize = false) }, label = "battle-controls") { completed ->
                    Box(Modifier.fillMaxWidth().departingScene(completed == showManualFinishControls)) {
                        if (!completed) {
                            // A linha deixa espaço para a carta central e mantém os quatro alvos com 48 dp de altura.
                            val controlsActive = frame != null
                            val controlPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                            Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { isPlaying = false; onUpdateStepIndex(frames.lastOrNull { it.index < index && it.isFeatured }?.index ?: 0) },
                                    enabled = controlsActive && index > 0, modifier = Modifier.weight(1f).fillMaxHeight(), contentPadding = controlPadding) {
                                    WordSafeText("Anterior", fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1)
                                }
                                TextButton(onClick = { isPlaying = !isPlaying }, enabled = controlsActive, modifier = Modifier.weight(1f).fillMaxHeight(), contentPadding = controlPadding) {
                                    WordSafeText(if (isPlaying) "Pausar" else "Reproduzir", fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1)
                                }
                                TextButton(
                                    onClick = {
                                        isPlaying = false
                                        val nextIndex = CombatPresentation.nextFeaturedIndex(frames, index + 1)
                                        if (shouldCompleteAutoAdvanceAfterStep(nextIndex, frames.size, autoAdvance)) {
                                            if (!autoContinued) {
                                                autoContinued = true
                                                latestContinue()
                                            }
                                        } else {
                                            onUpdateStepIndex(nextIndex)
                                        }
                                    },
                                    enabled = controlsActive,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    contentPadding = controlPadding
                                ) {
                                    WordSafeText("Avançar", fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1)
                                }
                                GameOutlinedButton(
                                    onClick = {
                                        isPlaying = false
                                        onSkipToEnd()
                                        if (autoAdvance) {
                                            autoContinued = true
                                            latestContinue()
                                        }
                                    },
                                    modifier = Modifier.weight(1.18f).fillMaxHeight(), contentPadding = controlPadding
                                ) {
                                    WordSafeText("Pular animação", fontSize = 12.sp, lineHeight = 13.sp, textAlign = TextAlign.Center, maxLines = 2)
                                }
                            }
                        } else GameButton(onClick = onContinue, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                            Text(when (result.nextState.phase) {
                                CombatPhase.VICTORY -> "Vitória · Continuar"
                                CombatPhase.DEFEAT -> "Ver resultado"
                                CombatPhase.AWAITING_EXCESS_DISCARD -> "Escolher descarte"
                                else -> "Próximo turno"
                            }, fontWeight = FontWeight.Bold, fontSize = if (isVictoryComplete) 16.sp else 14.sp)
                        }
                    }
                }
            }
        }
        if (!reduced && frame?.event is CombatDomainEvent.BossPhase2Entered) {
            PhaseFlash({ battleImpactPulse(progress()) }, Modifier.matchParentSize().zIndex(BattleLayer.IMPACT))
        }
        CompositionLocalProvider(LocalBattleImpactFlash provides impactFlash) {
            BattleReplayEffects(replayAnchors, frame, progress, reduced, hitCount,
                completionVictory = (result.nextState.phase == CombatPhase.VICTORY).takeIf { frame == null },
                motionRunning = playbackActive && (isPlaying || frame == null) && !showDetails,
                edgeToEdge = true)
        }
    }
    if (showDetails && playbackActive) {
        var detailIndex by remember(result.resultId) { mutableIntStateOf(index) }
        TurnResolutionSequencerDialog(result, detailIndex, speedMultiplier, reduced, isHistoricalReview = true,
            onUpdateStepIndex = { detailIndex = it }, onToggleSpeedMultiplier = onToggleSpeedMultiplier,
            onSkipToEnd = { detailIndex = result.causeAndEffectSteps.size }, onPlaySoundCue = onPlaySoundCue,
            onContinue = { showDetails = false })
    }
    }
}

internal fun victorySubtitlePt(result: TurnResolutionResult): String {
    val turnsText = if (result.turnNumber == 1) "1 turno" else "${result.turnNumber} turnos"
    return when {
        result.events.any { it is CombatDomainEvent.DoubleResonanceTriggered } -> "Ressonância decisiva · $turnsText"
        result.nextState.enemies.any { EnemySkinCatalogue.profileOf(it.kind) == EnemyKind.KAEL } -> "Chefe vencido · $turnsText"
        result.nextState.rhen.hp > 0 && result.nextState.ilsa.hp > 0 -> "A dupla prevaleceu · $turnsText"
        else -> "Batalha vencida · $turnsText"
    }
}

@Composable
private fun BattleVictoryCrest(
    result: TurnResolutionResult,
    reduced: Boolean,
    modifier: Modifier = Modifier
) {
    val world = LocalWorldVisualTheme.current
    val largeText = LocalDensity.current.fontScale > 1.2f
    val entrance = remember(result.resultId) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(result.resultId, reduced) {
        if (reduced) {
            entrance.snapTo(1f)
        } else {
            entrance.snapTo(0f)
            entrance.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 320f))
        }
    }
    val shimmerState: State<Float> = if (reduced) {
        remember { mutableFloatStateOf(0.88f) }
    } else {
        val infinite = rememberInfiniteTransition(label = "victory-crest-shimmer")
        infinite.animateFloat(
            initialValue = 0.76f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "victory-crest-alpha"
        )
    }
    val subtitle = remember(result.resultId) { victorySubtitlePt(result) }

    Column(
        modifier = modifier
            .testTag("battle-victory-banner")
            .graphicsLayer {
                val p = entrance.value
                alpha = p.coerceIn(0f, 1f)
                val s = 0.88f + 0.12f * p
                scaleX = s
                scaleY = s
                translationY = (1f - p) * 14.dp.toPx()
            }
            .drawWithCache {
                val rx = (size.width * 0.68f).coerceAtLeast(1f)
                val ry = (size.height * 0.92f).coerceAtLeast(1f)
                val darkBackdrop = Brush.radialGradient(
                    0f to Color(0xCC0A0F16),
                    0.55f to Color(0x880A0F16),
                    1f to Color.Transparent,
                    center = Offset(size.width * 0.5f, size.height * 0.52f),
                    radius = maxOf(rx, ry)
                )
                val goldHalo = Brush.radialGradient(
                    0f to world.gold.copy(alpha = 0.24f),
                    0.6f to world.gold.copy(alpha = 0.08f),
                    1f to Color.Transparent,
                    center = Offset(size.width * 0.5f, size.height * 0.44f),
                    radius = rx * 0.85f
                )
                onDrawBehind {
                    drawOval(
                        brush = darkBackdrop,
                        topLeft = Offset(size.width * 0.5f - rx, size.height * 0.52f - ry),
                        size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f)
                    )
                    drawCircle(
                        brush = goldHalo,
                        radius = rx * 0.85f,
                        center = Offset(size.width * 0.5f, size.height * 0.44f),
                        alpha = shimmerState.value
                    )
                }
            }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (largeText) 6.dp else 8.dp)
    ) {
        Spacer(
            Modifier
                .size(width = 148.dp, height = 16.dp)
                .drawWithCache {
                    val cy = size.height * 0.5f
                    val cx = size.width * 0.5f
                    val gemR = 4.2.dp.toPx()
                    val wingGap = 13.dp.toPx()
                    val lineStroke = 1.dp.toPx()
                    val leftWingBrush = Brush.horizontalGradient(
                        listOf(Color.Transparent, world.gold.copy(alpha = 0.82f))
                    )
                    val rightWingBrush = Brush.horizontalGradient(
                        listOf(world.gold.copy(alpha = 0.82f), Color.Transparent)
                    )
                    val gemGlowBrush = Brush.radialGradient(
                        0f to Color(0xFFFFF5D8).copy(alpha = 0.72f),
                        0.45f to world.gold.copy(alpha = 0.28f),
                        1f to Color.Transparent,
                        center = Offset(cx, cy),
                        radius = gemR * 3.0f
                    )
                    val diamond = Path().apply {
                        moveTo(cx, cy - gemR)
                        lineTo(cx + gemR * 0.78f, cy)
                        lineTo(cx, cy + gemR)
                        lineTo(cx - gemR * 0.78f, cy)
                        close()
                    }
                    val diamondBrush = Brush.verticalGradient(
                        listOf(Color(0xFFFFF6DC), world.gold, Color(0xFFB37D2E))
                    )
                    onDrawBehind {
                        val shimmerAlpha = shimmerState.value
                        drawLine(
                            brush = leftWingBrush,
                            start = Offset(0f, cy),
                            end = Offset(cx - wingGap, cy),
                            strokeWidth = lineStroke,
                            alpha = shimmerAlpha
                        )
                        drawLine(
                            brush = rightWingBrush,
                            start = Offset(cx + wingGap, cy),
                            end = Offset(size.width, cy),
                            strokeWidth = lineStroke,
                            alpha = shimmerAlpha
                        )
                        drawCircle(
                            brush = gemGlowBrush,
                            radius = gemR * 3.0f,
                            center = Offset(cx, cy),
                            alpha = shimmerAlpha
                        )
                        drawPath(diamond, diamondBrush, alpha = 0.94f * shimmerAlpha)
                    }
                }
        )
        Text(
            text = "VITÓRIA!",
            fontFamily = GameDisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = if (largeText) 30.sp else 40.sp,
            letterSpacing = if (largeText) 2.sp else 4.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            style = LocalTextStyle.current.copy(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFFFF6DC), Color(0xFFE8BC62), Color(0xFFB98434))
                ),
                shadow = Shadow(color = Color(0xF0080A0E), offset = Offset(0f, 3f), blurRadius = 16f)
            ),
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            }
        )
        EloDivider(Modifier.width(if (largeText) 132.dp else 176.dp))
        Text(
            text = subtitle,
            fontFamily = GameReadingFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (largeText) 12.sp else 14.sp,
            color = world.text,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = LocalTextStyle.current.copy(
                shadow = Shadow(color = Color(0xE6080A0E), offset = Offset(0f, 1.5f), blurRadius = 8f)
            )
        )
    }
}

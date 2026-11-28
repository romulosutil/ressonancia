package br.com.ressonancia.prototype.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** How long a blessing badge floats over the arena (halved at 2x). */
internal const val PERK_BADGE_MS = 1200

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
    journeySceneId: String? = null
) {
    val reduced = battleMotionReduced(reducedMotionEnabled, systemAnimationsOff())
    val world = LocalWorldVisualTheme.current
    val frames = remember(result.resultId, publicPartnerHand) { CombatPresentation.frames(result, publicPartnerHand.orEmpty()) }
    val enemyDamage = remember(result.resultId) { result.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>() }
    val index = CombatPresentation.nextFeaturedIndex(frames, activeStepIndex.coerceIn(0, frames.size))
    val frame = frames.getOrNull(index)
    var isPlaying by remember(result.resultId) { mutableStateOf(true) }
    var showDetails by remember(result.resultId) { mutableStateOf(false) }
    val hitCounts = remember(frames) { battleHitCounts(frames) }
    val hitCount = hitCounts.getOrElse(index) { 1 }
    val cutIns = remember(frames) { techniqueCutInsByFrame(frames) }
    val cutIn = cutIns[index]
    var elapsed by remember(result.resultId, index) { mutableFloatStateOf(0f) }
    var playedBeat by remember(result.resultId, index) { mutableIntStateOf(-1) }
    var windupPlayed by remember(result.resultId, index) { mutableStateOf(false) }
    val cues = remember(result.resultId, index) { frame?.let { enemyFrameCues(it) } ?: EnemyFrameCues() }
    val cutInDuration = if (reduced) 400 else TECHNIQUE_CUT_IN_DURATION_MS.toInt()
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
    val impactFlash = remember(result.resultId, index, reduced, duration) {
        {
            val sinceContact = elapsed - duration * BATTLE_IMPACT
            if (reduced || sinceContact !in 0f..28f) 0f else 1f - sinceContact / 28f
        }
    }
    val committed by remember(progress) { derivedStateOf { progress() >= BATTLE_IMPACT } }
    val visibleCutIn by remember(result.resultId, index, cutIn, bannerDuration) {
        derivedStateOf { cutIn?.takeIf { elapsed < bannerDuration } }
    }
    val resources = LocalContext.current.resources
    val assets = world.assets
    val artwork = remember(resources, assets, result.resultId) { ReplayArtwork(resources) }
    LaunchedEffect(artwork, frames, activeHeroId) {
        withContext(Dispatchers.IO) { artwork.prepare(assets, frames, cutIns.values, activeHeroId) }
    }
    val latestSfx by rememberUpdatedState(LocalEnemySfx.current)
    val latestSound by rememberUpdatedState(onPlaySoundCue)
    val tacticalSfx by rememberUpdatedState(LocalBattleSfx.current)
    val stopTacticalSfx = LocalStopBattleSfx.current
    val latestUpdate by rememberUpdatedState(onUpdateStepIndex)
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_PAUSE) isPlaying = false }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    DisposableEffect(isPlaying, showDetails) {
        if (!isPlaying || showDetails) stopTacticalSfx()
        onDispose { stopTacticalSfx() }
    }
    BackHandler { isPlaying = false }
    LaunchedEffect(result.resultId, index, isPlaying, speedMultiplier, reduced, showDetails) {
        if (!isPlaying || showDetails || frame == null) return@LaunchedEffect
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
            cutIn?.let { tacticalSfx(BattleSound(BattleSoundKind.CUT_IN, heroSignature(it.heroId), it.rank, frameIndex = index)) }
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
        latestUpdate(CombatPresentation.nextFeaturedIndex(frames, index + 1))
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
    LaunchedEffect(result.resultId, perkHead?.ordinal, isPlaying, showDetails, speedMultiplier, frame == null) {
        if (perkHead != null && isPlaying && !showDetails && frame != null) {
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
    var groundBaseline by remember(result.resultId) { mutableFloatStateOf(0f) }
    Box(Modifier.fillMaxSize().background(world.background).testTag("battle-playback")) {
        val backdropRes = world.assets.combatBackdropRes(state.enemies, journeySceneId)
        BattleSceneBackdrop(backdropRes, null, groundBaseline, Modifier.fillMaxSize(),
            world.assets.combatGroundFraction(backdropRes), reducedMotion = reduced,
            motionRunning = isPlaying && !showDetails, cameraFrame = frame, cameraProgress = progress)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(world.background.copy(alpha = .70f), world.background.copy(alpha = .13f), world.background.copy(alpha = .94f)))))
        PhaseWarmGrade(state.enemies.any { it.isAlive && it.isPhase2 }, Modifier.fillMaxSize(), phaseGradeTintOf(state.enemies))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // 0.5.1: in a local boss fight the boss bar takes the place of the turn label, so the boss stands on the whole stage. In a remote
            // room the "Conexão" button needs that width: the bar stays at the top of the stage there.
            val boss = bossOf(state.enemies) { world.assets.enemyVisualSpec(it) }
            val bossInHeader = boss != null && onConnection == null
            Row(Modifier.fillMaxWidth().zIndex(1f).background(world.background.copy(alpha = .55f), GameShapes.Panel), verticalAlignment = Alignment.CenterVertically) {
                if (boss != null && bossInHeader) BossBarSlot(boss, state.turnNumber, null, Modifier.weight(1f), compact = true,
                    frostTurnsLeft = enemyFrostTurnsLeft(state, boss))
                else Text("Turno ${result.turnNumber} · ${if (frame == null) "Concluído" else "Em combate"}", fontSize = 15.sp,
                    color = world.accent, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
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
            Box(Modifier.fillMaxWidth().weight(1f)) {
                CompositionLocalProvider(LocalReplayArtwork provides artwork, LocalBattleImpactFlash provides impactFlash) {
                    BattlefieldStage(state, activeHeroId, reduced, Modifier.fillMaxSize(), frame = frame,
                        progress = progress, showHands = true, motionRunning = isPlaying && !showDetails,
                        onGroundBaseline = { groundBaseline = it }, publicPartnerHand = publicPartnerHand,
                        ambient = world.assets.ambientParticleStyle(backdropRes), floor = ArenaGround.of(backdropRes), slowMotion = cues.slowMotion / speedMultiplier.coerceAtLeast(1),
                        telegraphs = false, bossBarInStage = !bossInHeader, bossAttackPoses = true, hitCount = hitCount)
                }
                if (frame != null) perkHead?.let { cue ->
                    key(cue.ordinal) {
                        PerkTriggerBadge(cue, reduced, perkMs, Modifier.align(perkCueAlignment(cue, state)).zIndex(3f),
                            running = isPlaying && !showDetails)
                    }
                }
                visibleCutIn?.let { banner ->
                    if (!reduced) Box(Modifier.matchParentSize().zIndex(3.5f).drawWithCache {
                        val focus = Brush.radialGradient(
                            listOf(Color.Transparent, Color(0x90130B11)), center = size.center, radius = size.maxDimension * .65f
                        )
                        onDrawBehind {
                            val fadeIn = (elapsed / TECHNIQUE_CUT_IN_ENTRY_MS).coerceIn(0f, 1f)
                            val fadeOut = ((bannerDuration - elapsed) / 130f).coerceIn(0f, 1f)
                            drawRect(focus, alpha = fadeIn * fadeOut)
                        }
                    })
                    CompositionLocalProvider(LocalReplayArtwork provides artwork) {
                        TechniqueCutInBanner(banner, reduced, Modifier.align(Alignment.Center).padding(horizontal = 5.dp).zIndex(4f),
                            entry = { (elapsed / TECHNIQUE_CUT_IN_ENTRY_MS).coerceIn(0f, 1f) },
                            exit = { ((elapsed - (bannerDuration - 130f)) / 130f).coerceIn(0f, 1f) })
                    }
                }
            }
            // Reserve the same reading area for attacks and support so the arena cannot jump
            // when the next event adds a summary or wraps its title.
            val captionHeight = if (LocalDensity.current.fontScale > 1.2f) 112.dp else 96.dp
            GameSurface(color = world.surface, shape = GameShapes.Panel,
                modifier = Modifier.fillMaxWidth().height(captionHeight)) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(frame?.titleFor(activeHeroId) ?: "Sequência concluída", fontSize = 17.sp, color = world.accent,
                        fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    frame?.summaryPt?.let { summary ->
                        Text(summary, color = world.text, fontSize = 13.sp, maxLines = 2,
                            overflow = TextOverflow.Ellipsis)
                    }
                    val failure = frame?.event as? CombatDomainEvent.ActionFailed
                    if (failure != null) Text(failure.reason.explanationPt + if (failure.costSpent) " · Ação consumida" else "",
                        color = world.text, fontSize = 13.sp)
                    if (frame == null) Text("${enemyDamage.sumOf { it.hpLost }} em Vida · ${enemyDamage.sumOf { it.absorbedByGuard }} na Guarda · ${enemyDamage.sumOf { it.overkillDamage }} excesso",
                        color = world.text, fontSize = 12.sp)
                    if (frame == null) confirmedClimaxSummaryPt(result)?.let {
                        Text(it, color = world.accent, fontSize = 12.sp, modifier = Modifier.testTag("climax-outcome"))
                    }
                    if (frame == null && result.presentationStartState == null) Text("Resultado salvo na versão anterior · histórico disponível",
                        color = world.muted, fontSize = 11.sp)
                }
            }
            if (frame != null) {
                // Stable geometry when Pausar becomes Reproduzir, including large fonts.
                Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { isPlaying = false; onUpdateStepIndex(frames.lastOrNull { it.index < index && it.isFeatured }?.index ?: 0) },
                        enabled = index > 0, modifier = Modifier.weight(1f).fillMaxHeight(), contentPadding = PaddingValues(horizontal = 4.dp)) {
                        Text("Anterior", fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TextButton(onClick = { isPlaying = !isPlaying }, modifier = Modifier.weight(1f).fillMaxHeight(), contentPadding = PaddingValues(horizontal = 4.dp)) {
                        Text(if (isPlaying) "Pausar" else "Reproduzir", fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TextButton(onClick = { isPlaying = false; onUpdateStepIndex(CombatPresentation.nextFeaturedIndex(frames, index + 1)) },
                        modifier = Modifier.weight(1f).fillMaxHeight(), contentPadding = PaddingValues(horizontal = 4.dp)) {
                        Text("Avançar", fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                GameOutlinedButton(onClick = { isPlaying = false; onSkipToEnd() }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Pular animação") }
            } else GameButton(onClick = onContinue, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(when (result.nextState.phase) {
                    CombatPhase.VICTORY -> "Vitória · Continuar"
                    CombatPhase.DEFEAT -> "Ver resultado"
                    CombatPhase.AWAITING_EXCESS_DISCARD -> "Escolher descarte"
                    else -> "Próximo turno"
                }, fontWeight = FontWeight.Bold)
            }
        }
    }
    if (showDetails) {
        var detailIndex by remember(result.resultId) { mutableIntStateOf(index) }
        TurnResolutionSequencerDialog(result, detailIndex, speedMultiplier, reduced, isHistoricalReview = true,
            onUpdateStepIndex = { detailIndex = it }, onToggleSpeedMultiplier = onToggleSpeedMultiplier,
            onSkipToEnd = { detailIndex = result.causeAndEffectSteps.size }, onPlaySoundCue = onPlaySoundCue,
            onContinue = { showDetails = false })
    }
}

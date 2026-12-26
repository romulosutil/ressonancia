package br.com.ressonancia.prototype.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.model.PuzzleKind
import br.com.ressonancia.prototype.audio.NarrationPlaybackState
import kotlinx.coroutines.delay

/**
 * What a narrated screen needs from the app shell (MainActivity): the voice's playback state, the "Voz" preference, reduced motion and
 * the calls into [br.com.ressonancia.prototype.audio.SoundEffectsManager]. The default does nothing (UI tests, previews).
 */
internal data class NarrationHooks(
    val state: NarrationPlaybackState = NarrationPlaybackState(),
    val enabled: Boolean = true,
    val reducedMotion: Boolean = false,
    /** (scene key, raw resource, restart) = SoundEffectsManager.playNarration. */
    val onNarrate: (String, Int, Boolean) -> Unit = { _, _, _ -> },
    val onStop: () -> Unit = {},
    val onToggle: (Boolean) -> Unit = {},
    /** False enquanto um overlay (ex.: Prólogo) estiver aberto por cima da cena, evitando cortar a auto-narração do Ato 1. */
    val autoPlay: Boolean = true
)

/** Act scene id of the journey (JourneyAct.sceneId) -> its narration clip (Presente and Voltéria). */
internal fun journeySceneClipId(sceneId: String): String? = when (sceneId) {
    "taverna_do_elo" -> "j_taverna"
    "estrada_das_brasas" -> "j_estrada"
    "acampamento" -> "j_acampamento"
    "ruinas_da_sentinela" -> "j_ruinas"
    "portao_de_cinzas" -> "j_portao"
    "volteria_estacao" -> "v_estacao"
    "volteria_avenida_neon" -> "v_avenida"
    "volteria_oficina_maia" -> "v_oficina"
    "volteria_torre_transmissao" -> "v_torre"
    "volteria_coracao_rede" -> "v_coracao"
    else -> null
}

/**
 * The clip a journey step speaks: the act scene, the Prova intro (or failure line once the turns ran out), the blessing pick
 * and the end, across both Presente (Solvarra) and Futuro (Voltéria).
 */
internal fun journeyNarrationClipId(adventure: AdventureState): String? {
    val journey = adventure.journey ?: return null
    val presente = (adventure.journeyEraId() ?: EraCatalogue.PRESENTE) == EraCatalogue.PRESENTE
    return when (journey.phase) {
        JourneyPhase.SCENE -> journeySceneClipId(JourneyDirector.currentAct(adventure).sceneId)
        JourneyPhase.PUZZLE -> when (journey.puzzle?.kind) {
            PuzzleKind.PANTANO -> if (presente) "j_pantano" else "v_circuito"
            PuzzleKind.SELOS -> if (JourneyDirector.currentPuzzle(adventure, withHint = false)?.mustGiveUp == true) {
                if (presente) "j_selos_falha" else "v_antenas_falha"
            } else {
                if (presente) "j_selos" else "v_antenas"
            }
            null -> null
        }
        JourneyPhase.PERK_PICK -> if (presente) "j_bencao" else "v_bencao"
        JourneyPhase.FINISHED -> if (presente) "j_fim" else "v_fim"
        JourneyPhase.LOAN_PICK, JourneyPhase.POST_FIGHT_LOAN_PICK, JourneyPhase.MERCHANT, JourneyPhase.DECK, JourneyPhase.COMBAT -> null
    }
}

/** Where the caption is (ms into the clip) and how far the slow scene motion went (0 under reduced motion). */
internal data class NarrationPlayhead(val positionMs: Int, val progress: Float)

/**
 * The narrator clock shared by the classic scene and every journey screen: starts [clip] when the scene opens (if the voice is on),
 * follows the real playback position when it plays, keeps a quiet clock otherwise (so the caption still advances), and under reduced
 * motion changes the caption only when the next sentence starts. [stopOnLeave] stops this scene's voice when the screen goes away.
 */
@Composable
internal fun rememberNarrationPlayhead(
    sceneKey: String,
    clip: NarrationClip?,
    narration: NarrationPlaybackState,
    narrationEnabled: Boolean,
    reducedMotionEnabled: Boolean,
    onNarrate: (String, Int, Boolean) -> Unit,
    stopOnLeave: (() -> Unit)? = null,
    autoPlay: Boolean = true
): NarrationPlayhead {
    val duration = clip?.durationMs ?: 12000
    val quietMotion = remember(sceneKey) { Animatable(0f) }
    var lastVoiceProgress by remember(sceneKey) { mutableFloatStateOf(0f) }
    if (narration.key == sceneKey) SideEffect {
        lastVoiceProgress = (narration.positionMs.toFloat() / duration).coerceIn(0f, 1f)
    }
    LaunchedEffect(sceneKey, narrationEnabled, autoPlay) {
        if (clip != null && narrationEnabled && autoPlay) onNarrate(sceneKey, clip.resource, true)
    }
    if (stopOnLeave != null) {
        val playingKey by rememberUpdatedState(narration.key)
        val stop by rememberUpdatedState(stopOnLeave)
        DisposableEffect(sceneKey) { onDispose { if (playingKey == sceneKey) stop() } }
    }
    LaunchedEffect(sceneKey, reducedMotionEnabled, narration.key) {
        if (!reducedMotionEnabled && narration.key != sceneKey) {
            quietMotion.snapTo(lastVoiceProgress)
            quietMotion.animateTo(1f, tween((duration * (1f - lastVoiceProgress)).toInt().coerceAtLeast(1), easing = LinearEasing))
        }
    }
    // Reduced motion must not freeze the caption on its first sentence when no voice is playing: the clock keeps running (the image
    // does not move: progress is 0) and only changes state when the next sentence starts.
    var reducedCaptionMs by remember(sceneKey) { mutableIntStateOf(0) }
    LaunchedEffect(sceneKey, reducedMotionEnabled, narration.key) {
        if (reducedMotionEnabled && clip != null && narration.key != sceneKey) {
            var at = maxOf(reducedCaptionMs, (lastVoiceProgress * clip.durationMs).toInt())
            reducedCaptionMs = at
            while (true) {
                val next = clip.nextCaptionStartAfter(at) ?: break
                delay((next - at).toLong())
                at = next
                reducedCaptionMs = at
            }
        }
    }
    val position = when {
        narration.key == sceneKey -> narration.positionMs
        reducedMotionEnabled -> reducedCaptionMs
        else -> (quietMotion.value * duration).toInt()
    }
    val progress = if (reducedMotionEnabled) 0f else (position.toFloat() / duration).coerceIn(0f, 1f)
    return NarrationPlayhead(position, progress)
}

/**
 * The narrator line of a journey screen: the caption in sync with the voice, play/pause and the same "Voz ligada/desligada" switch as the
 * classic scenes. Speaks [clipId] when the screen opens and stops when it leaves. Without a clip, only [captionOnlyPt] (if any).
 */
@Composable
internal fun JourneyNarratorCard(
    narrator: JourneyNarrator,
    modifier: Modifier = Modifier,
    captionColor: androidx.compose.ui.graphics.Color = LocalWorldVisualTheme.current.text,
    maxCaptionLines: Int = 3
) {
    val world = LocalWorldVisualTheme.current
    GameSurface(
        color = world.background.copy(alpha = .86f),
        shape = GameShapes.Panel,
        border = BorderStroke(1.dp, world.accent.copy(alpha = .55f)),
        contentPadding = 8.dp,
        modifier = modifier.fillMaxWidth().testTag("journey-narrator")
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "NARRADOR",
                color = world.accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            JourneyNarratorCaption(
                narrator = narrator,
                modifier = Modifier.fillMaxWidth(),
                color = captionColor,
                maxLines = maxCaptionLines,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
internal fun JourneyNarratorBar(
    sceneKey: String,
    clipId: String?,
    hooks: NarrationHooks,
    modifier: Modifier = Modifier,
    captionColor: androidx.compose.ui.graphics.Color = LocalWorldVisualTheme.current.text,
    maxCaptionLines: Int = 3,
    /** Fallback caption when a step has no voice clip; null shows nothing then. */
    captionOnlyPt: String? = null
) {
    val world = LocalWorldVisualTheme.current
    val narrator = rememberJourneyNarrator(sceneKey, clipId, hooks)
    if (narrator == null) {
        if (captionOnlyPt != null) {
            GameSurface(
                color = world.background.copy(alpha = .86f),
                shape = GameShapes.Panel,
                border = BorderStroke(1.dp, world.accent.copy(alpha = .45f)),
                contentPadding = 8.dp,
                modifier = modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("NARRADOR", color = world.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text(
                        "“$captionOnlyPt”",
                        color = captionColor,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontStyle = FontStyle.Italic,
                        maxLines = maxCaptionLines + 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().testTag("narrator-caption-only")
                    )
                }
            }
        }
        return
    }
    GameSurface(
        color = world.background.copy(alpha = .86f),
        shape = GameShapes.Panel,
        border = BorderStroke(1.dp, world.accent.copy(alpha = .55f)),
        contentPadding = 8.dp,
        modifier = modifier.fillMaxWidth().testTag("journey-narrator")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("NARRADOR", color = world.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                JourneyNarratorCaption(
                    narrator = narrator,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 34.dp),
                    color = captionColor,
                    maxLines = maxCaptionLines,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
            JourneyNarratorControls(narrator, compactVoice = true)
        }
    }
}

/** One journey screen's narrator: the clip, where its caption is and whether this scene's voice is playing. */
internal class JourneyNarrator(val sceneKey: String, val clip: NarrationClip, val playhead: NarrationPlayhead, val playing: Boolean, val hooks: NarrationHooks)

/** Starts/follows the narration of [clipId] for [sceneKey] (see [rememberNarrationPlayhead]); null when the step has no voice. */
@Composable
internal fun rememberJourneyNarrator(sceneKey: String, clipId: String?, hooks: NarrationHooks): JourneyNarrator? {
    val clip = clipId?.let { NarrationAssets.clips[it] } ?: return null
    val playhead = rememberNarrationPlayhead(
        sceneKey, clip, hooks.state, hooks.enabled, hooks.reducedMotion, hooks.onNarrate, hooks.onStop, hooks.autoPlay
    )
    return JourneyNarrator(sceneKey, clip, playhead, hooks.state.key == sceneKey && hooks.state.isPlaying, hooks)
}

/** Legenda contextual para etapas da jornada que ainda não possuem clipe de voz dedicado. */
internal fun journeyFallbackCaptionPt(adventure: AdventureState): String? {
    val journey = adventure.journey ?: return null
    val presente = (adventure.journeyEraId() ?: EraCatalogue.PRESENTE) == EraCatalogue.PRESENTE
    return when (journey.phase) {
        JourneyPhase.LOAN_PICK -> "Uma técnica esquecida ecoa neste ato — escolham quem a leva até o fim."
        JourneyPhase.POST_FIGHT_LOAN_PICK -> "A vitória abriu uma lembrança da era. Escolham uma técnica emprestada."
        JourneyPhase.MERCHANT -> if (presente) "O mercador da estrada abre a mesa entre as cinzas. Aproveitem a pausa."
            else "No mercado suspenso, circuitos e técnicas mudam de mão em silêncio."
        JourneyPhase.DECK -> "Antes de cruzar o próximo portão, ajustem o baralho e a Ponte da dupla."
        else -> null
    }
}

/** The caption in sync with the voice (TalkBack reads it politely as it changes). */
@Composable
internal fun JourneyNarratorCaption(
    narrator: JourneyNarrator,
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = LocalWorldVisualTheme.current.text,
    maxLines: Int = 2,
    fontSize: TextUnit = 13.sp,
    lineHeight: TextUnit = 17.sp
) {
    Text("“${narrator.clip.captionAt(narrator.playhead.positionMs)}”", color = color, fontSize = fontSize, lineHeight = lineHeight,
        fontStyle = FontStyle.Italic, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
        modifier = modifier.testTag("narrator-caption").semantics { liveRegion = LiveRegionMode.Polite })
}

/** play/pause and the "Voz ligada/desligada" switch, both with 48 dp touch targets. [compactVoice] trims the switch's side padding. */
@Composable
internal fun JourneyNarratorControls(narrator: JourneyNarrator, compactVoice: Boolean = false) {
    val world = LocalWorldVisualTheme.current
    val hooks = narrator.hooks
    IconButton(onClick = { if (hooks.enabled) hooks.onNarrate(narrator.sceneKey, narrator.clip.resource, false) else hooks.onToggle(true) },
        modifier = Modifier.size(48.dp).testTag("narrator-play").semantics { contentDescription = if (narrator.playing) "Pausar mestre" else "Ouvir mestre" }) {
        UiGlyphIcon(if (narrator.playing) UiGlyph.PAUSE else UiGlyph.PLAY, world.accent, Modifier.size(15.dp))
    }
    TextButton(onClick = { hooks.onToggle(!hooks.enabled) },
        contentPadding = if (compactVoice) PaddingValues(horizontal = 6.dp) else ButtonDefaults.TextButtonContentPadding,
        modifier = Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp).testTag("narrator-voice")) {
        Text(if (hooks.enabled) "Voz ligada" else "Voz desligada", fontSize = 11.sp, maxLines = 1)
    }
}

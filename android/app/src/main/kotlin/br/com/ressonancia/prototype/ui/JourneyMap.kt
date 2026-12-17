package br.com.ressonancia.prototype.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.content.JourneyAct
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.model.PlaybackSoundCue
import br.com.ressonancia.prototype.ExcludeDialogFromScrollCapture
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal const val JOURNEY_TRAVEL_MS = 1250
internal const val JOURNEY_TRAVEL_ARRIVAL_HOLD_MS = 550L
private const val JOURNEY_TRAVEL_FADE_IN_MS = 180
private const val JOURNEY_TRAVEL_FADE_OUT_MS = 220

/** A UI cursor scoped above the routes, so finishing a fight can lead into the next scene. */
@Composable
internal fun rememberJourneyMapProgress(journeyId: String?, actIndex: Int?): MutableIntState =
    rememberSaveable(journeyId) { mutableIntStateOf(actIndex ?: 0) }

private fun journeyMapActDescription(index: Int, act: JourneyAct, current: Int, finished: Boolean): String {
    val state = when {
        finished || index < current -> "concluído"
        index == current -> "atual"
        else -> "adiante"
    }
    return "Ato ${index + 1}, ${act.titlePt.substringBefore(" — ")}, $state"
}

@Composable
internal fun JourneyMapStrip(
    adventure: AdventureState,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = battleMotionReduced(false, systemAnimationsOff()),
    showMap: Boolean = false,
    onOpen: () -> Unit = {}
) {
    val world = LocalWorldVisualTheme.current
    val journey = adventure.journey ?: return
    val acts = JourneyDirector.definitionOf(adventure).acts
    val finished = journey.phase == JourneyPhase.FINISHED
    val pulse = rememberMapPulse(!reducedMotion && !showMap && !finished)
    Box(
        modifier.fillMaxWidth().height(52.dp).testTag("journey-map")
            .clickable(role = Role.Button, onClickLabel = "Abrir mapa da jornada", onClick = onOpen)
    ) {
        JourneyMapArtwork(acts.size, journey.actIndex, finished, compact = true, pulse, Modifier.fillMaxSize())
        Row(Modifier.fillMaxSize().padding(end = 58.dp)) {
            acts.forEachIndexed { index, act ->
                Box(Modifier.weight(1f).height(48.dp).semantics(mergeDescendants = true) {
                    contentDescription = journeyMapActDescription(index, act, journey.actIndex, finished)
                })
            }
        }
        Row(
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)
                .background(world.background.copy(alpha = .72f), GameShapes.Button)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                "Mapa",
                color = world.text,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            UiGlyphIcon(UiGlyph.CHEVRON_RIGHT, world.text, Modifier.size(11.dp), strokeWidthDp = 1.6.dp)
        }
    }
}

@Composable
internal fun JourneyMapDialog(adventure: AdventureState, reducedMotion: Boolean, onDismiss: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    val journey = adventure.journey ?: return
    val definition = JourneyDirector.definitionOf(adventure)
    val acts = definition.acts
    val finished = journey.phase == JourneyPhase.FINISHED
    val pulse = rememberMapPulse(!reducedMotion && !finished)
    val completed = if (finished) acts.size else journey.actIndex
    val blessings = remember(journey.perks) {
        journey.perks.mapNotNull { id -> JourneyBalance.perks.firstOrNull { it.id == id } }
    }
    val choices = remember(journey.choices, acts) {
        journey.choices.associate { it.actIndex to acts.getOrNull(it.actIndex)?.options
            ?.firstOrNull { option -> option.optionId == it.optionId }?.labelPt }
    }
    Dialog(onDismissRequest = onDismiss) {
        GameDialogMotion(reducedMotion)
        ExcludeDialogFromScrollCapture()
        GameSurface(Modifier.fillMaxWidth().testTag("journey-map-expanded"), color = world.background) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Mapa da jornada", color = world.accent, fontFamily = GameDisplayFont,
                        fontSize = 20.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f).semantics { heading() })
                    TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Fechar") }
                }
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        if (finished) "Jornada concluída" else "$completed de ${acts.size} atos concluídos",
                        color = world.text, fontSize = 13.sp
                    )
                    JourneyMapArtwork(acts.size, journey.actIndex, finished, compact = false, pulse, Modifier.fillMaxWidth().height(124.dp))
                    acts.forEachIndexed { index, act ->
                        val description = journeyMapActDescription(index, act, journey.actIndex, finished)
                        val active = index == journey.actIndex && !finished
                        Column(Modifier.semantics(mergeDescendants = true) { contentDescription = description }) {
                            Text(description, color = if (active) world.accent else world.text,
                                fontSize = 13.sp, lineHeight = 17.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                            choices[index]?.let { Text(it, color = world.muted, fontSize = 12.sp, lineHeight = 16.sp) }
                        }
                    }
                    if (blessings.isNotEmpty()) {
                        Text("Bênçãos", color = world.accent, fontFamily = GameDisplayFont, fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() })
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            blessings.forEach { PerkEmblem(it, 24.dp, Modifier.testTag("journey-map-blessing:${it.id.name}"), describe = false) }
                            Text(blessings.joinToString(" · ") { it.namePt }, color = world.text, fontSize = 13.sp, lineHeight = 17.sp,
                                modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun JourneyMapTraversal(
    adventure: AdventureState,
    from: Int,
    onPlaySoundCue: (PlaybackSoundCue) -> Unit,
    onFinish: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val journey = adventure.journey ?: return
    val acts = JourneyDirector.definitionOf(adventure).acts
    val destination = journey.actIndex.coerceIn(acts.indices)
    val progress = remember(destination) { Animatable(0f) }
    val surfaceAlpha = remember(destination) { Animatable(0f) }
    val eased = remember(progress) { mutableFloatStateOf(0f) }
    val quiet = remember { mutableFloatStateOf(0f) }
    val owner = LocalLifecycleOwner.current
    val finish by rememberUpdatedState(onFinish)
    val cue by rememberUpdatedState(onPlaySoundCue)
    var cued by remember(progress) { mutableStateOf(false) }
    var finished by remember(destination) { mutableStateOf(false) }
    LaunchedEffect(owner, progress) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (finished) return@repeatOnLifecycle
            if (surfaceAlpha.value < 1f && progress.value < 1f) {
                launch { surfaceAlpha.animateTo(1f, tween(JOURNEY_TRAVEL_FADE_IN_MS)) }
            }
            if (progress.value < 1f) {
                if (!cued) {
                    cued = true
                    cue(PlaybackSoundCue.DRAW)
                }
                val remaining = (JOURNEY_TRAVEL_MS * (1f - progress.value)).roundToInt().coerceAtLeast(1)
                progress.animateTo(1f, tween(remaining, easing = LinearEasing)) {
                    eased.floatValue = value * value * (3f - 2f * value)
                }
            }
            delay(JOURNEY_TRAVEL_ARRIVAL_HOLD_MS)
            surfaceAlpha.animateTo(0f, tween(JOURNEY_TRAVEL_FADE_OUT_MS))
            finished = true
            finish()
        }
    }
    Dialog(onDismissRequest = onFinish) {
        GameDialogMotion(reducedMotion = true)
        ExcludeDialogFromScrollCapture()
        GameSurface(
            Modifier.fillMaxWidth().testTag("journey-map-travel")
                .graphicsLayer {
                    val a = surfaceAlpha.value
                    alpha = a
                    val s = 0.96f + 0.04f * a
                    scaleX = s
                    scaleY = s
                }
                .clickable(role = Role.Button, onClickLabel = "Pular travessia", onClick = onFinish),
            color = world.background
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(actShortName(acts[destination].titlePt), color = world.accent, fontFamily = GameDisplayFont,
                    fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
                JourneyMapArtwork(
                    acts.size, destination, finished = false, compact = false, pulse = quiet,
                    modifier = Modifier.fillMaxWidth().height(124.dp), from = from.coerceIn(0, destination - 1), travel = eased
                )
                Text("Ato ${destination + 1} de ${acts.size} · Toque para pular", color = world.text, fontSize = 13.sp, modifier = Modifier.align(Alignment.End))
            }
        }
    }
}

@Composable
internal fun rememberMapPulse(running: Boolean): FloatState {
    val owner = LocalLifecycleOwner.current
    val phase = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(owner, running) {
        if (!running) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var last = 0L
            while (true) {
                withInfiniteAnimationFrameNanos { now ->
                    if (last == 0L) {
                        last = now
                    } else if (now - last >= 33_000_000L) {
                        phase.floatValue = (phase.floatValue + (now - last) / 6_800_000_000f) % 1f
                        last = now
                    }
                }
            }
        }
    }
    return phase
}

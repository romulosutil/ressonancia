package br.com.ressonancia.prototype.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.model.CombatDomainEvent
import br.com.ressonancia.core.model.CombatState
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.TurnResolutionResult

/**
 * A trigger blessing that acted in a confirmed turn (CombatDomainEvent.PerkTriggered, offline journeys only), placed on the playback
 * step it belongs to. The playback builder does not turn these events into steps, so the app pairs each one with the step of the
 * confirmed event that came right before it in the engine's log (the hit that carried the bonus, the blow Luz-fátua survived, the
 * bridge that gave the Guarda). [ordinal] is its order in the turn.
 */
internal data class PerkTriggerCue(val event: CombatDomainEvent.PerkTriggered, val stepIndex: Int, val ordinal: Int)

internal fun perkTriggerCues(result: TurnResolutionResult): List<PerkTriggerCue> {
    val triggers = result.events.filterIsInstance<CombatDomainEvent.PerkTriggered>()
    if (triggers.isEmpty()) return emptyList()
    val steps = result.causeAndEffectSteps
    val claimed = BooleanArray(steps.size)
    var lastStep = 0
    val cues = mutableListOf<PerkTriggerCue>()
    for (event in result.events) {
        if (event is CombatDomainEvent.PerkTriggered) {
            cues += PerkTriggerCue(event, lastStep, cues.size)
            continue
        }
        val step = steps.indices.firstOrNull { !claimed[it] && steps[it].confirmedEvent == event } ?: continue
        claimed[step] = true
        lastStep = step
    }
    return cues
}

/** Where the badge floats over the arena: above the enemy hit (damage blessings) or over the hero (Luz-fátua, Ponte Protetora). */
internal fun perkCueAlignment(cue: PerkTriggerCue, state: CombatState): Alignment {
    val enemies = state.enemies
    val target = cue.event.targetEnemyId?.let { id -> enemies.indexOfFirst { it.instanceId == id } } ?: -1
    if (target >= 0) {
        val x = -.75f + 1.5f * (target + .5f) / enemies.size.coerceAtLeast(1)
        return BiasAlignment(x, -.35f)
    }
    return BiasAlignment(if (cue.event.heroId == HeroId.RHEN) -.55f else .55f, .45f)
}

/** The blessing's emblem, name and detail floating up for ~1.2 s (a still badge under reduced motion). Never takes input. */
@Composable
internal fun PerkTriggerBadge(cue: PerkTriggerCue, reducedMotion: Boolean, durationMs: Int, modifier: Modifier = Modifier, running: Boolean = true) {
    val world = LocalWorldVisualTheme.current
    val perk = JourneyBalance.perk(cue.event.perkId)
    val color = perkAffinityColor(perk.affinity)
    val t = remember(cue.ordinal) { Animatable(0f) }
    LaunchedEffect(cue.ordinal, reducedMotion, running, durationMs) {
        if (reducedMotion) t.snapTo(.5f)
        else if (running) t.animateTo(1f, tween((durationMs * (1f - t.value)).toInt().coerceAtLeast(1), easing = LinearEasing))
    }
    val p = t.value
    val alpha = if (reducedMotion) 1f else when {
        p < .15f -> p / .15f
        p > .8f -> ((1f - p) / .2f).coerceIn(0f, 1f)
        else -> 1f
    }
    Row(modifier
        .graphicsLayer { this.alpha = alpha; translationY = if (reducedMotion) 0f else -28.dp.toPx() * p; val s = if (reducedMotion) 1f else .9f + .1f * (p / .15f).coerceAtMost(1f); scaleX = s; scaleY = s }
        .widthIn(max = 230.dp)
        .background(Color(0xE60E151D), RoundedCornerShape(10.dp))
        .border(1.5.dp, color, RoundedCornerShape(10.dp))
        .padding(horizontal = 8.dp, vertical = 5.dp)
        .semantics(mergeDescendants = true) {
            contentDescription = "Bênção ${cue.event.perkNamePt} (${cue.event.heroId.displayName}): ${cue.event.detailPt}"
            liveRegion = LiveRegionMode.Polite
        }
        .testTag("perk-trigger:${cue.event.perkId.code}"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        PerkEmblem(perk, 32.dp, describe = false)
        Column {
            Text(cue.event.perkNamePt, color = color, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(cue.event.detailPt, color = world.text, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

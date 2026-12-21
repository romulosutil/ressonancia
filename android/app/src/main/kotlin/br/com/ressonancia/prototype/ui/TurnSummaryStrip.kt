package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.model.TurnResolutionResult
import br.com.ressonancia.core.rules.TurnSummary

/** UX-4: test tag of the end-of-turn strip (planning screen) and of its line in the replay's finished caption. */
internal const val TURN_SUMMARY_STRIP_TAG = "turn-summary-strip"

/**
 * UX-4 (rodada 3, Lote 2): the one or two lines at the end of a turn's replay, read from [TurnSummary] (core; no sum of its own here):
 * "Causaram 26 · evitaram 12 (Eco-Lobo 1 caiu antes) · Guarda segurou 6". Parts at zero are left out. The enemies that fell before
 * acting are named by their plate ([combatEnemyLabelsPt], the name the planning screen shows). Null = no strip: no summary (old save,
 * excess-discard continuation, remote), an empty turn, or nothing among the three parts.
 */
internal fun turnSummaryStripPt(summary: TurnSummary?, enemyLabels: Map<String, String>, botChangedPlanPt: String? = null): String? {
    if ((summary == null || summary.isEmpty) && botChangedPlanPt == null) return null
    val parts = buildList {
        if (summary == null || summary.isEmpty) return@buildList
        if (summary.damageDealt > 0) add("causaram ${summary.damageDealt}")
        if (summary.avoidedDamage > 0) {
            val fell = summary.fellBeforeActing.map { enemyLabels[it] ?: "Inimigo" }
            val note = when (fell.size) {
                0 -> ""
                1 -> " (${fell[0]} caiu antes)"
                else -> " (${fell.dropLast(1).joinToString(", ")} e ${fell.last()} caíram antes)"
            }
            add("evitaram ${summary.avoidedDamage}$note")
        }
        if (summary.guardAbsorbed > 0) add("Guarda segurou ${summary.guardAbsorbed}")
    }.let { if (botChangedPlanPt != null) it + botChangedPlanPt else it }
    if (parts.isEmpty()) return null
    return parts.joinToString(" · ").replaceFirstChar { it.uppercase() }
}

/**
 * The strip of a confirmed local [result]; null when the core cannot summarize it ([TurnSummary.of]) and there is no note.
 * [botChangedPlanPt]: MOB-2 / R4-2, the discreet "Ilsa mudou de plano" when the solo bot broke its announcement ([botChangedPlanPt] in
 * CoopSignals), last in the strip.
 */
internal fun turnSummaryStripPt(result: TurnResolutionResult, botChangedPlanPt: String? = null): String? {
    val start = result.presentationStartState ?: return botChangedPlanPt
    return turnSummaryStripPt(TurnSummary.of(result), combatEnemyLabelsPt(start.enemies), botChangedPlanPt)
}

/** What TalkBack reads for the strip: the turn and the same parts, without the "·". */
internal fun turnSummarySpokenPt(turnNumber: Int, stripPt: String): String =
    "Resumo do turno $turnNumber: ${stripPt.replace(" · ", "; ")}."

/**
 * UX-4: the strip itself, over the planning screen right after the replay. It never waits for anything and has no timer: the screen
 * hides it on the next touch; a tap on it opens [onOpenReview] ("Rever último turno"). No art, no motion: a plain panel.
 */
@Composable
internal fun TurnSummaryStrip(stripPt: String, turnNumber: Int, onOpenReview: () -> Unit, modifier: Modifier = Modifier) {
    val world = LocalWorldVisualTheme.current
    GameSurface(
        color = world.surface.copy(alpha = .94f),
        border = BorderStroke(1.dp, world.accent.copy(alpha = .55f)),
        contentPadding = 0.dp,
        modifier = modifier
            .testTag(TURN_SUMMARY_STRIP_TAG)
            .semantics(mergeDescendants = true) {
                contentDescription = turnSummarySpokenPt(turnNumber, stripPt)
                liveRegion = LiveRegionMode.Polite
            }
            .heightIn(min = 48.dp)
            .clickable(onClickLabel = "Rever turno", role = Role.Button, onClick = onOpenReview)
    ) {
        Text(
            stripPt, color = world.text, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).clearAndSetSemantics {}
        )
    }
}

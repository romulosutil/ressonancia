package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.content.EnemySkinCatalogue
import br.com.ressonancia.core.content.OverloadRule
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.CombatState
import br.com.ressonancia.core.model.EnemyCombatState
import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.core.rules.OverloadRules

// ---------------------------------------------------------------------------------------------------------------------------------
// Sobrecarga in the arena (0.6.0 Etapa 4, W-1): the public Rede meter, the "Sobrecarga" seal and the rule in one sentence. Every number
// comes from the fight's state ([CombatState.gridMeter]) and the era's rule ([RulesetConfig.overload]); nothing is computed here.
// ---------------------------------------------------------------------------------------------------------------------------------

/** Reflexos de duas fontes no asfalto molhado. Ganham largura ao se aproximar da dupla. */
internal class VolteriaFloorLight {
    private fun reflection(tint: Color) = Brush.radialGradient(
        listOf(tint.copy(alpha = .34f), tint.copy(alpha = .09f), Color.Transparent), Offset.Zero, 1f)
    private val cyan = reflection(VolteriaPalette.Cyan)
    private val neon = reflection(VolteriaPalette.Magenta)

    fun draw(scope: DrawScope, width: Float, horizon: Float, depth: Float) = with(scope) {
        for (i in 1..9) {
            val distance = i * i / 100f
            val y = horizon + depth * distance
            val spread = width * (.06f + .13f * distance)
            val ripple = depth * (.012f + .025f * distance)
            val drift = width * .025f * kotlin.math.sin(i * 3.7f)
            drawArenaLightEllipse(cyan, Offset(width * (.66f + .17f * distance) + drift, y),
                spread, ripple, .85f, BlendMode.Screen)
            drawArenaLightEllipse(neon, Offset(width * (.32f - .18f * distance) - drift, y + ripple),
                spread * .85f, ripple * .70f, .66f, BlendMode.Screen)
        }
    }
}

/** The seal of a Sobrecarga turn and the name of the help tab. */
internal const val OVERLOAD_SEAL_PT = "Sobrecarga"
internal const val GRID_METER_LABEL_PT = "Rede"
internal const val OVERLOAD_HELP_TITLE_PT = "Rede e Sobrecarga"

/** The rule acting in the fight of [rules], or null (no Rede: the meter and the help tab do not exist). */
internal fun overloadRuleOf(rules: RulesetConfig): OverloadRule? = OverloadRules.ruleOf(rules)

/** The Sobrecarga rule in one sentence, with the numbers of [rule]. */
internal fun overloadRulePt(rule: OverloadRule): String =
    "A Rede sobe a cada turno e, ao chegar a ${rule.threshold}, o turno seguinte é de Sobrecarga: a primeira carta de Ataque de cada " +
        "herói causa +${rule.attackBonusPct}% de dano e toda Guarda que os heróis ganham perde 1/${rule.guardLossDivisor}, arredondando para baixo."

/** How the pair plays around it, without a number. */
internal const val OVERLOAD_TIP_PT =
    "Combinem o turno de Sobrecarga: guardem o Ataque mais forte de cada um para ele e não contem com muita Guarda nesse turno."

/** What TalkBack reads on the meter: "Rede 2 de 3. Toque para ver a regra." or, in a Sobrecarga turn, the seal first ([withHelp]: tappable). */
internal fun gridMeterDescriptionPt(combat: CombatState, rule: OverloadRule, withHelp: Boolean = true): String {
    val value = combat.gridMeter ?: 0
    val lead = if (combat.overloadThisTurn) "$OVERLOAD_SEAL_PT neste turno. " else ""
    return "$lead$GRID_METER_LABEL_PT $value de ${rule.threshold}." + if (withHelp) " Toque para ver a regra." else ""
}

/**
 * The public Rede meter, at the top of the arena: a lightning bolt, "Rede" and one segment per step up to the threshold, in cyan, a shape
 * apart from the enemies' Carga ring. In a Sobrecarga turn the "Sobrecarga" seal lights in magenta. Draws nothing in a fight without the
 * era rule ([CombatState.gridMeter] null). [onOpenHelp] opens the rule in the contextual help (null: not tappable, the turn's playback).
 * Fits 360 dp: one row, no wrapping.
 */
@Composable
internal fun GridMeterStrip(combat: CombatState, rules: RulesetConfig, onOpenHelp: (() -> Unit)?, modifier: Modifier = Modifier,
    overloadPulse: () -> Float = { 0f }) {
    val value = combat.gridMeter ?: return
    val rule = overloadRuleOf(rules) ?: return
    val threshold = rule.threshold ?: return
    val world = LocalWorldVisualTheme.current
    val cyan = VolteriaPalette.Cyan
    val magenta = VolteriaPalette.Magenta
    Row(
        modifier.fillMaxWidth().heightIn(min = 36.dp)
            .background(world.background.copy(alpha = .78f), GameShapes.Panel)
            .border(1.dp, if (combat.overloadThisTurn) magenta else cyan.copy(alpha = .7f), GameShapes.Panel)
            .then(if (onOpenHelp != null) Modifier.clickable(role = Role.Button, onClickLabel = "Ver a regra da Sobrecarga", onClick = onOpenHelp)
                else Modifier)
            .semantics(mergeDescendants = true) {
                contentDescription = gridMeterDescriptionPt(combat, rule, withHelp = onOpenHelp != null)
                liveRegion = LiveRegionMode.Polite
            }
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("grid-meter"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LightningIcon(cyan, Modifier.size(16.dp).testTag("grid-meter-icon"))
        Text(GRID_METER_LABEL_PT, color = cyan, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            for (i in 0 until threshold) {
                val full = i < value
                Box(Modifier.width(18.dp).height(9.dp)
                    .background(if (full) cyan else Color.Transparent, GameShapes.Button)
                    .border(1.dp, cyan.copy(alpha = if (full) 1f else .55f), GameShapes.Button)
                    .testTag("grid-meter-segment:$i:${if (full) "on" else "off"}"))
            }
        }
        Text("$value/$threshold", color = world.text, fontSize = 12.sp, maxLines = 1, modifier = Modifier.testTag("grid-meter-value"))
        Box(Modifier.weight(1f))
        if (combat.overloadThisTurn) {
            Row(Modifier.graphicsLayer { alpha = .88f + .12f * overloadPulse() }
                .background(magenta, GameShapes.Button).padding(horizontal = 8.dp, vertical = 3.dp).testTag("overload-seal"),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                LightningIcon(Color.White, Modifier.size(12.dp))
                Text(OVERLOAD_SEAL_PT, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Clip)
            }
        }
        if (onOpenHelp != null) Text("?", color = cyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

/** A lightning bolt (vector drawing, not text). */
@Composable
internal fun LightningIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val bolt = Path().apply {
            moveTo(w * .62f, 0f); lineTo(w * .14f, h * .56f); lineTo(w * .46f, h * .56f)
            lineTo(w * .34f, h); lineTo(w * .86f, h * .40f); lineTo(w * .54f, h * .40f); close()
        }
        drawPath(bolt, color)
    }
}

/** The example of a special in the help of the intentions (core text), quoted only where that enemy is. */
internal const val KAEL_SPECIAL_EXAMPLE_PT = " (ex.: Juízo das Cinzas de Kael)"

/**
 * The help of the intentions ([summary], the catalogue's text) for a fight against [enemies]: the example of Kael's special stays only
 * where Kael himself is; a skin of Kael (the Aurora) quotes its own special by its own name; any other fight drops the example. An empty
 * list (no fight known) keeps the text as it is.
 */
internal fun intentionsHelpPt(summary: String, enemies: List<EnemyCombatState>): String {
    if (enemies.isEmpty() || enemies.any { it.kind == EnemyKind.KAEL } || KAEL_SPECIAL_EXAMPLE_PT !in summary) return summary
    val skin = enemies.firstOrNull { EnemySkinCatalogue.isSkin(it.kind) && EnemySkinCatalogue.profileOf(it.kind) == EnemyKind.KAEL }
    val title = skin?.let { EnemySkinCatalogue.intentionTitlePt(it.kind, KAEL_SPECIAL_INTENTION_ID, "") }?.takeIf { it.isNotBlank() }
    val example = title?.let { " (ex.: $it)" } ?: ""
    return summary.replace(KAEL_SPECIAL_EXAMPLE_PT, example)
}

/** The profile intention id of Kael's special (the one a skin renames, [EnemySkinCatalogue]). */
private const val KAEL_SPECIAL_INTENTION_ID = "kael_juizo"

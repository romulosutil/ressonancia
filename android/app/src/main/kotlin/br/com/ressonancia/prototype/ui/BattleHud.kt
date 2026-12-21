package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.model.CardType
import br.com.ressonancia.core.model.EnemyCombatState
import br.com.ressonancia.core.content.RulesetConfig

/** A luz ocupa a borda da miniatura, deixando os olhos e a leitura de Vida livres. */
internal fun Modifier.portraitLight(focus: Color?, guard: Boolean, linked: Boolean, hit: Color,
    resonance: () -> Float, impact: () -> Float) = drawWithCache {
    val radius = size.minDimension * .5f
    val at = size.center
    fun halo(color: Color) = Brush.radialGradient(
        .0f to Color.Transparent, .70f to Color.Transparent, .88f to color.copy(alpha = .42f),
        .96f to color, 1f to Color.Transparent, center = at, radius = radius.coerceAtLeast(1f))
    val directional = focus?.let { Brush.radialGradient(listOf(it, it.copy(alpha = .24f), Color.Transparent),
        Offset(size.width * .17f, size.height * .19f), (radius * 1.48f).coerceAtLeast(1f)) }
    val edge = Stroke(2.4.dp.toPx())
    val protection = if (guard) halo(Color(0xFFB1EEFF)) else null
    val echo = if (linked) halo(Color(0xFFFFDB99)) else null
    val contact = halo(hit)
    onDrawWithContent {
        drawContent()
        if (directional != null && radius > edge.width)
            drawCircle(directional, radius - edge.width / 2f, at, style = edge, blendMode = BlendMode.Screen)
        if (protection != null) drawCircle(protection, radius, at, alpha = .71f)
        if (echo != null) drawCircle(echo, radius, at, alpha = resonance(), blendMode = BlendMode.Screen)
        val level = impact()
        if (level > 0f) drawCircle(contact, radius, at, alpha = level, blendMode = BlendMode.Screen)
    }
}

/** Metal escuro e cantos chanfrados acompanham o desenho pintado das cartas. */
internal fun Modifier.intentPlate(base: Color, metal: Color) = drawWithCache {
    val w = size.width
    val h = size.height
    val cut = minOf(5.dp.toPx(), h * .23f, w * .12f)
    val shape = Path().apply {
        moveTo(cut, .5f)
        lineTo(w - cut, .5f)
        lineTo(w - .5f, cut)
        lineTo(w - .5f, h - cut)
        lineTo(w - cut, h - .5f)
        lineTo(cut, h - .5f)
        lineTo(.5f, h - cut)
        lineTo(.5f, cut)
        close()
    }
    val face = Brush.verticalGradient(listOf(lerp(base, metal, .12f).copy(alpha = .95f), base.copy(alpha = .98f)))
    val edge = Brush.verticalGradient(listOf(metal.copy(alpha = .85f), metal.copy(alpha = .39f), metal.copy(alpha = .69f)))
    val pen = Stroke(.8.dp.toPx())
    onDrawBehind {
        drawPath(shape, face)
        drawPath(shape, edge, style = pen)
        for (i in 1..3) {
            val x = cut + i * pen.width * 1.7f
            val y = cut * .72f
            drawLine(metal, Offset(x, y + cut * .38f), Offset(x + cut * .46f, y), pen.width * .57f, alpha = .49f)
            drawLine(metal, Offset(w - x, h - y - cut * .38f), Offset(w - x - cut * .46f, h - y), pen.width * .57f, alpha = .49f)
        }
    }
}

internal enum class CombatGlyph { HOURGLASS, EMBER, CHARGE, DOWN, PREVIOUS, NEXT, PAUSE }

@Composable
internal fun CombatGlyphIcon(glyph: CombatGlyph, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.drawWithCache {
        val outline = Path().apply {
            when (glyph) {
                CombatGlyph.HOURGLASS -> {
                    moveTo(4f, 3f); lineTo(16f, 3f); lineTo(14f, 6f); lineTo(11f, 10f)
                    lineTo(14f, 14f); lineTo(16f, 17f); lineTo(4f, 17f); lineTo(6f, 14f)
                    lineTo(9f, 10f); lineTo(6f, 6f); close()
                }
                CombatGlyph.EMBER -> {
                    moveTo(10f, 18f); cubicTo(2f, 17f, 3f, 10f, 7f, 8f)
                    cubicTo(6f, 12f, 11f, 9f, 9f, 2f); cubicTo(15f, 6f, 19f, 15f, 10f, 18f); close()
                }
                CombatGlyph.CHARGE -> {
                    moveTo(11f, 2f); lineTo(5f, 11f); lineTo(9f, 11f)
                    lineTo(8f, 18f); lineTo(16f, 8f); lineTo(11f, 8f); close()
                }
                CombatGlyph.DOWN -> {
                    moveTo(2.8f, 10.7f); lineTo(8f, 15.7f); lineTo(17.4f, 5.1f)
                }
                CombatGlyph.PREVIOUS -> {
                    moveTo(14f, 3f); lineTo(4f, 10f); lineTo(14f, 17f); close()
                }
                CombatGlyph.NEXT -> {
                    moveTo(6f, 3f); lineTo(16f, 10f); lineTo(6f, 17f); close()
                }
                CombatGlyph.PAUSE -> {
                    moveTo(6f, 4f); lineTo(6f, 16f); moveTo(14f, 4f); lineTo(14f, 16f)
                }
            }
        }
        val wash = Brush.linearGradient(listOf(lerp(tint, Color(0xFFFFF1CD), .66f), tint, lerp(tint, Color.Black, .38f)),
            start = Offset(3f, 2f), end = Offset(17f, 19f))
        val dark = Stroke(2.75f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val line = Stroke(1.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        onDrawBehind {
            scale(size.width / 20f, size.height / 20f, Offset.Zero) {
                drawPath(outline, Color(0xF30B090C), style = dark)
                drawPath(outline, wash, style = line)
                when (glyph) {
                    CombatGlyph.HOURGLASS -> {
                        for (i in 0..2) drawLine(tint, Offset(7f + i, 15.6f), Offset(8.7f + i, 13.8f), .63f, alpha = .78f)
                    }
                    CombatGlyph.EMBER -> {
                        drawLine(tint, Offset(10f, 16f), Offset(12f, 12f), .7f)
                        drawLine(tint, Offset(12.9f, 15.4f), Offset(14f, 13.1f), .7f)
                    }
                    CombatGlyph.CHARGE -> {
                        drawLine(tint, Offset(9f, 9.2f), Offset(10f, 7.4f), .7f)
                        drawLine(tint, Offset(10.4f, 12.3f), Offset(12.6f, 9.8f), .7f)
                    }
                    else -> Unit
                }
            }
        }
    }) {}
}

@Composable
internal fun EnemyIntentionLine(
    enemy: EnemyCombatState,
    text: String,
    tight: Boolean,
    modifier: Modifier = Modifier,
    minimal: Boolean = false,
    compactLargeFont: Boolean = false,
    /** L1-2: the own plan makes this intention not happen (the enemy falls first or is cancelled); the plate shows it struck through. */
    struckThrough: Boolean = false,
    /** UX-6: what TalkBack reads instead of the compact text ("ataca Rhen com 12" for "12 → Rhen"); null reads [text] as it is. */
    spokenPt: String? = null
) {
    val world = LocalWorldVisualTheme.current
    val intention = enemy.currentIntention
    val role = when {
        enemy.isControlledThisTurn || intention.isCancelled -> CardType.CONTROL
        intention.damageComponents.isNotEmpty() -> CardType.ATTACK
        intention.guardGain > 0 -> CardType.GUARD
        else -> CardType.INSPIRATION
    }
    val metal = if (role == CardType.GUARD || role == CardType.CONTROL) Color(0xFFC6DEEB) else Color(0xFFF2CD8C)
    val iconSize = when {
        compactLargeFont -> 13.dp
        tight -> 13.dp
        else -> 14.dp
    }
    val textShadow = if (minimal) Shadow(Color(0xFF020408), Offset(0f, 1.5f), 6f) else Shadow.None
    val baseStyle = LocalTextStyle.current.copy(
        shadow = textShadow,
        platformStyle = if (compactLargeFont || minimal) PlatformTextStyle(includeFontPadding = false) else null,
        textDecoration = if (struckThrough) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
    )
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (minimal) 3.dp else 4.dp)
    ) {
        RoleIcon(role, Modifier.size(iconSize), metal)
        WordSafeText(
            text = text,
            color = if (struckThrough) world.muted else if (intention.isSpecial) world.accent else world.text,
            fontWeight = FontWeight.SemiBold,
            fontSize = when {
                compactLargeFont -> 10.5.sp
                tight -> 11.sp
                minimal -> 12.sp
                else -> 12.5.sp
            },
            lineHeight = when {
                compactLargeFont -> 12.sp
                tight -> 13.sp
                minimal -> 14.sp
                else -> 15.sp
            },
            maxLines = if (minimal || compactLargeFont) 1 else 2,
            style = baseStyle,
            modifier = Modifier.weight(1f),
            textModifier = Modifier.testTag("enemy-intent:${enemy.instanceId}")
                .then(if (spokenPt == null) Modifier else Modifier.semantics { contentDescription = spokenPt })
        )
    }
}

/**
 * UX-6 / UX-8: the enemy's intention as TalkBack says it, from the same state the plate shows (no new rule): "ataca Rhen com 12" for
 * "12 → Rhen", "ganha 6 de Guarda", "intenção cancelada". The number is the announced one (`AnnouncedDamageComponent.basePlusFuriaDamage`), as on
 * the plate; a special already weakened says so ("enfraquecido", or the cut of the 5.0-J.5).
 */
internal fun enemyIntentionSpokenPt(enemy: EnemyCombatState, rules: RulesetConfig?): String {
    val intention = enemy.currentIntention
    if (enemy.isControlledThisTurn || intention.isCancelled) return "intenção cancelada"
    val cut = specialCutPctPt(enemy, rules)
    val parts = buildList {
        intention.damageComponents.forEach { comp ->
            add("ataca ${comp.targetHeroId.displayName} com ${comp.basePlusFuriaDamage}" +
                (if (comp.appliesSoot) " e aplica Fuligem" else "") +
                when {
                    cut != null -> ", corte de $cut"
                    intention.isSpecial && enemy.specialMitigationPoints > 0 -> ", enfraquecido"
                    else -> ""
                })
        }
        if (intention.guardGain > 0) add("ganha ${intention.guardGain} de Guarda")
        if (intention.permanentAttackBuffGain > 0) add("fortalece os próximos golpes em ${intention.permanentAttackBuffGain}")
        if (intention.immediateChargeGain > 0) add("ganha ${intention.immediateChargeGain} de Carga")
    }
    return parts.joinToString(", ").ifEmpty { intention.titlePt }
}

/**
 * UX-8: the start of the enemy plate's single TalkBack sentence, "Eco-Lobo 1, 55 de 55" (and its Guarda when it has some). The plate is
 * one merged button: its intention line adds "ataca Rhen com 12" ([enemyIntentionSpokenPt]), so the whole reads
 * "Eco-Lobo 1, 55 de 55, ataca Rhen com 12".
 */
internal fun enemyPlateDescriptionPt(label: String, enemy: EnemyCombatState): String =
    if (!enemy.isAlive) "$label, vencido"
    else "$label, ${enemy.hp} de ${enemy.maxHp}" + if (enemy.guard > 0) ", ${enemy.guard} de Guarda" else ""

/** UX-8: what the enemy plate does when tapped, for TalkBack ("Toque duas vezes para escolher alvo"). */
internal const val ENEMY_TARGET_CLICK_LABEL_PT = "Escolher alvo"

/**
 * L1-2: "Seu plano: −8 · −6 Guarda" or "Seu plano: Cai antes de agir · evita 12" under the enemy's bars (tag `enemy-plan-line:<id>`).
 * The values are the engine's [br.com.ressonancia.core.rules.EnemyPlanOutcome]; TalkBack reads the full sentence.
 */
@Composable
internal fun EnemyPlanLine(enemyId: String, plan: EnemyPlanFieldPt, fontSize: TextUnit, lineHeight: TextUnit,
    modifier: Modifier = Modifier, style: TextStyle = LocalTextStyle.current) {
    val world = LocalWorldVisualTheme.current
    Box(modifier.testTag("enemy-plan-line:$enemyId").clearAndSetSemantics {
        contentDescription = plan.descriptionPt; text = AnnotatedString(plan.linePt) }) {
        WordSafeText(plan.linePt, color = if (plan.strikesIntention) world.recovery else world.accent, fontSize = fontSize,
            lineHeight = lineHeight, fontWeight = FontWeight.SemiBold, maxLines = 2, style = style)
    }
}

/** L1-6: "Depois: Golpe Pesado" on the intention plate (tag `enemy-forecast:<id>`), conditional when the forecast is not certain. */
@Composable
internal fun EnemyForecastLine(enemyId: String, forecast: ForecastLinePt, fontSize: TextUnit, lineHeight: TextUnit,
    modifier: Modifier = Modifier, style: TextStyle = LocalTextStyle.current,
    /** Wraps rather than shrinks (art direction: whole text at large font). On the S25 Ultra at 1,5x, 3 enemies keep room above the sprites. */
    maxLines: Int = if (forecast.certain) 2 else 3) {
    val world = LocalWorldVisualTheme.current
    Box(modifier.testTag("enemy-forecast:$enemyId").clearAndSetSemantics {
        contentDescription = forecast.descriptionPt; text = AnnotatedString(forecast.shortPt) }) {
        WordSafeText(forecast.shortPt, color = if (forecast.charged) world.accent else world.text.copy(alpha = .82f),
            fontSize = fontSize, lineHeight = lineHeight, fontWeight = FontWeight.Medium, maxLines = maxLines,
            style = style.copy(fontStyle = if (forecast.certain) FontStyle.Normal else FontStyle.Italic))
    }
}

/** L1-2 (DS-1): the announced threat on a hero's card ("24 anunciado · 2 inimigos"), tag `hero-threat:<HERO>`. */
@Composable
internal fun HeroThreatLabel(heroId: br.com.ressonancia.core.model.HeroId, threat: HeroThreatPt, fontSize: TextUnit, lineHeight: TextUnit,
    modifier: Modifier = Modifier, style: TextStyle = LocalTextStyle.current) {
    val world = LocalWorldVisualTheme.current
    Row(modifier.testTag("hero-threat:${heroId.name}").clearAndSetSemantics {
        contentDescription = threat.descriptionPt; text = AnnotatedString(threat.shortPt) },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        RoleIcon(CardType.ATTACK, Modifier.size(11.dp), world.danger)
        WordSafeText(threat.shortPt, color = world.danger, fontSize = fontSize, lineHeight = lineHeight,
            fontWeight = FontWeight.SemiBold, maxLines = 1, style = style, modifier = Modifier.weight(1f, fill = false))
    }
}

/** Halo luminoso no piso (sem linhas wireframe ou zigue-zagues). A camada do palco faz a projeção sobre o piso. */
@Composable
internal fun GroundSigil(tint: Color, charge: Int, aimed: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier.drawWithCache {
        val center = size.center
        val r = (minOf(size.width, size.height) / 2f * if (aimed) .96f else (.58f + charge * .12f)).coerceAtLeast(1f)
        val pool = Brush.radialGradient(
            0.00f to tint.copy(alpha = if (aimed) .24f else .14f),
            0.48f to tint.copy(alpha = if (aimed) .12f else .06f),
            0.74f to tint.copy(alpha = if (aimed) .58f else .42f),
            0.88f to tint.copy(alpha = if (aimed) .28f else .18f),
            1.00f to Color.Transparent,
            center = center,
            radius = r
        )
        val innerRing = Brush.radialGradient(
            0.00f to Color.Transparent,
            0.46f to tint.copy(alpha = .08f),
            0.62f to Color(0xFFFFF4D2).copy(alpha = if (aimed) .42f else .24f),
            0.76f to Color.Transparent,
            center = center,
            radius = r
        )
        onDrawBehind {
            drawCircle(pool, r, center, blendMode = BlendMode.Screen)
            drawCircle(innerRing, r, center, blendMode = BlendMode.Screen)
        }
    }) {}
}

package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.em

internal enum class GameActionEmphasis { PRIMARY, SECONDARY }

@Composable
internal fun EloDivider(modifier: Modifier = Modifier) {
    val accent = LocalWorldVisualTheme.current.accent
    Canvas(modifier.height(10.dp)) {
        val center = Offset(size.width / 2, size.height / 2)
        val radius = 3.dp.toPx()
        drawLine(Brush.horizontalGradient(listOf(accent.copy(alpha = 0f), accent.copy(alpha = .6f))),
            Offset(0f, center.y), Offset(center.x - radius * 3, center.y), .7.dp.toPx())
        drawLine(Brush.horizontalGradient(listOf(accent.copy(alpha = .6f), accent.copy(alpha = 0f))),
            Offset(center.x + radius * 3, center.y), Offset(size.width, center.y), .7.dp.toPx())
        drawPath(Path().apply {
            moveTo(center.x, center.y - radius); lineTo(center.x + radius, center.y)
            lineTo(center.x, center.y + radius); lineTo(center.x - radius, center.y); close()
        }, accent)
    }
}

/** The same fine frame for narrative choices, readers, help and playback panels. */
@Composable
internal fun GameSurface(
    modifier: Modifier = Modifier,
    shape: Shape = GameShapes.Panel,
    color: Color = LocalWorldVisualTheme.current.surface,
    contentColor: Color = LocalWorldVisualTheme.current.text,
    border: BorderStroke? = null,
    shadowElevation: Dp = 0.dp,
    contentPadding: Dp = 6.dp,
    content: @Composable () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    Surface(modifier = modifier, shape = shape, color = color, contentColor = contentColor, shadowElevation = shadowElevation) {
        Box(Modifier.paintedMaterial(world.assets.slatePanelRes).gameFrame((border?.brush as? SolidColor)?.value ?: world.outline, shape,
            selected = border?.width?.let { it >= 2.dp } == true,
            detailed = false,
            brush = border?.brush?.takeUnless { it is SolidColor }).padding(contentPadding)) { content() }
    }
}

@Composable
internal fun GamePanel(
    modifier: Modifier = Modifier,
    shape: Shape = GameShapes.Panel,
    colors: CardColors = CardDefaults.cardColors(containerColor = LocalWorldVisualTheme.current.surface),
    border: BorderStroke? = null,
    /** Stretch the framed content to the card's height (cards of one row that must share the same frame height). */
    fillHeight: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val world = LocalWorldVisualTheme.current
    Card(modifier = modifier, shape = shape, colors = colors) {
        Column((if (fillHeight) Modifier.fillMaxHeight() else Modifier).paintedMaterial(world.assets.slatePanelRes).gameFrame((border?.brush as? SolidColor)?.value ?: world.outline, shape,
            selected = border?.width?.let { it >= 2.dp } == true, detailed = false,
            brush = border?.brush?.takeUnless { it is SolidColor }).padding(6.dp), content = content)
    }
}

@Composable
internal fun GameButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = GameShapes.Button,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    border: BorderStroke? = null,
    emphasis: GameActionEmphasis = GameActionEmphasis.PRIMARY,
    content: @Composable RowScope.() -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val primary = emphasis == GameActionEmphasis.PRIMARY
    val compact = contentPadding.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr) < 10.dp
    val safePadding = if (compact) PaddingValues(horizontal = 12.dp, vertical = 12.dp)
        else PaddingValues(horizontal = 22.dp, vertical = 16.dp)
    Button(onClick = onClick, enabled = enabled,
        modifier = modifier.heightIn(min = 60.dp).paintedMaterial(if (primary) world.assets.primaryButtonRes else world.assets.slatePanelRes,
            button = primary, alpha = if (enabled) 1f else .35f),
        shape = shape, colors = colors.copy(containerColor = Color.Transparent, disabledContainerColor = Color.Transparent,
            contentColor = if (primary) world.onParchment else world.text, disabledContentColor = world.muted), contentPadding = safePadding, border = border,
        content = { Row(Modifier.width(IntrinsicSize.Max), horizontalArrangement = Arrangement.Center,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            ProvideTextStyle(LocalTextStyle.current.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center, lineHeight = 1.25.em)) { content() }
        } })
}

@Composable
internal fun GameOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = GameShapes.Button,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(contentColor = LocalWorldVisualTheme.current.text),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val compact = contentPadding.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr) < 10.dp
    OutlinedButton(onClick = onClick, enabled = enabled,
        modifier = modifier.heightIn(min = 56.dp).paintedMaterial(world.assets.slatePanelRes, alpha = if (enabled) .68f else .25f).gameFrame(if (enabled) (border?.brush as? SolidColor)?.value ?: world.muted.copy(alpha = .65f)
            else world.muted.copy(alpha = .18f), shape,
            detailed = false, brush = if (enabled) border?.brush?.takeUnless { it is SolidColor } else null),
        shape = shape, colors = colors, border = null,
        contentPadding = if (compact) PaddingValues(8.dp) else PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        content = { Row(Modifier.width(IntrinsicSize.Max), horizontalArrangement = Arrangement.Center,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            ProvideTextStyle(LocalTextStyle.current.copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                lineHeight = 1.25.em)) { content() }
        } })
}

@Composable
internal fun GameFilterChip(selected: Boolean, onClick: () -> Unit, label: @Composable () -> Unit,
    modifier: Modifier = Modifier, enabled: Boolean = true) {
    val world = LocalWorldVisualTheme.current
    Surface(modifier = modifier.heightIn(min = 56.dp)
        .selectable(selected = selected, enabled = enabled, role = Role.Checkbox, onClick = onClick),
        shape = GameShapes.Button, color = Color.Transparent,
        contentColor = if (selected) world.accent else if (enabled) world.text else world.muted) {
        Box(Modifier.paintedMaterial(world.assets.slatePanelRes, alpha = if (enabled) .85f else .35f)
            .gameFrame(if (selected) world.accent else world.outline, selected = selected, detailed = false)
            .padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
            Box(Modifier.width(IntrinsicSize.Max)) {
                ProvideTextStyle(MaterialTheme.typography.labelLarge.copy(lineHeight = 1.3.em,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)) { label() }
            }
        }
    }
}

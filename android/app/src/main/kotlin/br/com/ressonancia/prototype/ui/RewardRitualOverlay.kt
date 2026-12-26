package br.com.ressonancia.prototype.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.collection.CombatGrade
import br.com.ressonancia.prototype.R
import br.com.ressonancia.prototype.ui.vfx.drawVfxSprite
import br.com.ressonancia.prototype.ui.vfx.rememberVfxRenderKit
import kotlinx.coroutines.launch

/**
 * Dados exibidos no ritual visual reutilizável de recompensa/compra (Onda 1).
 * Usado ao comprar cartas/pacotes/cosméticos, resgatar Contratos Diários/Streak/Passe e concluir jornadas.
 */
data class RewardRitualData(
    val eyebrowPt: String,
    val titlePt: String,
    val subtitlePt: String,
    val badgeTextPt: String? = null,
    val primaryActionPt: String = "Continuar",
    val secondaryActionPt: String? = null,
    val accentColorHex: Long = 0xFFE9B949L,
    val isDiamondPurchase: Boolean = false
)

/**
 * Ritual celebratório reutilizável com sprites pintados e shader AGSL.
 * Segue estritamente `docs/VFX_GUIDE.md` e `VfxStyleGuardrailTest`: usa [rememberVfxRenderKit],
 * `vfx_blessing_seal`, `emberBurst`, `arcaneAura` e `hitSparks`, sem geometria vetorial chapada.
 */
@Composable
fun RewardRitualOverlay(
    data: RewardRitualData,
    reducedMotion: Boolean = false,
    onPrimaryAction: () -> Unit,
    onSecondaryAction: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val vfxKit = rememberVfxRenderKit()
    val progress = remember(data.titlePt) { Animatable(if (reducedMotion) 1f else 0f) }
    val scope = rememberCoroutineScope()
    val accent = Color(data.accentColorHex)

    LaunchedEffect(data.titlePt, reducedMotion) {
        if (reducedMotion) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(1f, tween(durationMillis = 820, easing = FastOutSlowInEasing))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(world.background.copy(alpha = 0.88f))
            .clickable {
                if (progress.value < 0.99f) {
                    scope.launch { progress.snapTo(1f) }
                } else {
                    onDismiss()
                }
            }
            .testTag("reward-ritual-overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Camada de sprites pintados e aura (zero geometria vetorial chapada).
        Canvas(Modifier.fillMaxSize()) {
            val t = progress.value
            val sprites = vfxKit.sprites ?: return@Canvas
            val cx = size.width * 0.5f
            val cy = size.height * 0.44f
            val center = Offset(cx, cy)
            val auraSize = size.minDimension * (0.62f + 0.18f * t)
            drawVfxSprite(
                image = sprites.arcaneAura,
                center = center,
                widthPx = auraSize,
                alpha = (0.55f * (1f - t * 0.25f)).coerceIn(0f, 1f)
            )
            if (t > 0.15f) {
                val burstProgress = ((t - 0.15f) / 0.85f).coerceIn(0f, 1f)
                drawVfxSprite(
                    image = sprites.emberBurst,
                    center = center,
                    widthPx = size.minDimension * (0.45f + 0.45f * burstProgress),
                    alpha = (0.85f * (1f - burstProgress * 0.55f)).coerceIn(0f, 1f)
                )
            }
            if (t in 0.2f..0.95f) {
                drawVfxSprite(
                    image = sprites.hitSparks,
                    center = center,
                    widthPx = size.minDimension * (0.35f + 0.3f * t),
                    alpha = ((1f - t) * 0.9f).coerceIn(0f, 1f)
                )
            }
        }

        GameSurface(
            color = world.surfaceRaised.copy(alpha = 0.95f),
            border = BorderStroke(1.5.dp, accent),
            shape = GameShapes.Panel,
            contentPadding = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    val t = progress.value
                    val s = 0.82f + 0.18f * t
                    scaleX = s
                    scaleY = s
                    rotationY = if (reducedMotion) 0f else (1f - t) * 28f
                    alpha = t.coerceIn(0.15f, 1f)
                }
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = data.eyebrowPt.uppercase(),
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                )

                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(96.dp)) {
                    Image(
                        painter = painterResource(R.drawable.vfx_blessing_seal),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    Image(
                        painter = painterResource(
                            if (data.isDiamondPurchase) R.drawable.ic_currency_diamond
                            else R.drawable.ic_role_bridge_painted
                        ),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(44.dp)
                    )
                }

                if (data.badgeTextPt != null) {
                    GameSurface(
                        color = accent.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
                        contentPadding = 6.dp
                    ) {
                        Text(
                            text = data.badgeTextPt,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            fontFamily = GameDisplayFont
                        )
                    }
                }

                WordSafeText(
                    data.titlePt,
                    color = world.text,
                    fontSize = 20.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFamily = GameDisplayFont),
                    textAlign = TextAlign.Center
                )
                WordSafeText(
                    data.subtitlePt,
                    color = world.muted,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (data.secondaryActionPt != null && onSecondaryAction != null) {
                        GameOutlinedButton(
                            onClick = onSecondaryAction,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            WordSafeText(data.secondaryActionPt, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    GameButton(
                        onClick = onPrimaryAction,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("reward-ritual-confirm")
                    ) {
                        WordSafeText(data.primaryActionPt, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/** Cor semântica para selos de Nota S / A / B / C. */
fun combatGradeAccent(grade: CombatGrade): Color = when (grade) {
    CombatGrade.S -> Color(0xFFFACC15L)
    CombatGrade.A -> Color(0xFF38BDF8L)
    CombatGrade.B -> Color(0xFFD97736L)
    CombatGrade.C -> Color(0xFF9CA3AFL)
}

/** Faixa compacta de fundo em degradê para cartões de Nota S/A/B/C e destaques. */
fun rewardBannerBrush(accent: Color, surface: Color): Brush =
    Brush.horizontalGradient(listOf(accent.copy(alpha = 0.20f), surface.copy(alpha = 0.92f)))

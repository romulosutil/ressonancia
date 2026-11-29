package br.com.ressonancia.prototype.ui.vfx

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import br.com.ressonancia.core.puzzle.GridPos
import br.com.ressonancia.core.puzzle.PuzzleSnapshot
import br.com.ressonancia.core.puzzle.SwampCell
import br.com.ressonancia.core.puzzle.SwampCellView
import br.com.ressonancia.prototype.ui.DuoGold
import br.com.ressonancia.prototype.ui.IlsaFrost
import br.com.ressonancia.prototype.ui.RhenEmber
import br.com.ressonancia.prototype.ui.VolteriaPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

internal enum class SwampTileFxKind { FREEZE, BURN, MELT }

@RequiresApi(33)
private class ProvaMaterialShader {
    private val shader = RuntimeShader("""
        uniform float phase;
        uniform float mode;
        half4 main(float2 p) {
            float2 q = p - 0.5;
            float grain = fract(sin(dot(floor(p * 280.0), float2(12.9898, 78.233))) * 43758.54);
            if (mode > 0.5) {
                float a = (0.017 + grain * 0.12) * (1.0 - smoothstep(0.22, 0.50, length(q)));
                return half4(a * 0.83, a * 0.70, a * 0.56, a);
            }
            float warp = sin(p.y * 23.0 + sin(p.x * 9.0) + phase) + sin(p.x * 24.0 - phase);
            float line = 1.0 - smoothstep(0.014, 0.23, abs(warp * 0.57));
            float fade = 1.0 - smoothstep(0.26, 0.50, max(abs(q.x), abs(q.y)));
            float a = fade * (0.035 + line * 0.40);
            return half4(a * 0.48, a * 0.88, a, a);
        }
    """.trimIndent())
    private val brush = ShaderBrush(shader)

    fun draw(scope: DrawScope, top: Offset, area: Size, clock: Float, metal: Boolean) {
        shader.setFloatUniform("phase", clock * VFX_TAU)
        shader.setFloatUniform("mode", if (metal) 1f else 0f)
        scope.translate(top.x, top.y) {
            scope.scale(area.width, area.height, Offset.Zero) {
                drawRect(brush, size = Size(1f, 1f), topLeft = Offset.Zero, blendMode = BlendMode.Screen)
            }
        }
    }
}

/**
 * Kit pré-alocado para renderização 2.5D das Provas (Travessia do Pântano / Circuito e Selos / Antenas).
 * Mantém caminhos, traços e gradientes fora do [DrawScope] para rodar a 60 fps sem alocações por quadro.
 */
internal class Prova25DRenderKit(val density: Float, useMaterial: Boolean = false) {
    val pathA = Path()
    val pathB = Path()
    val pathC = Path()
    val hairline = Stroke(0f)
    fun stroke(width: Float): Stroke = CachedVfxStrokes[width]

    private val material = if (useMaterial && Build.VERSION.SDK_INT >= 33) runCatching { ProvaMaterialShader() }.getOrNull() else null
    val materialShaderAvailable: Boolean get() = material != null

    fun drawMaterial(scope: DrawScope, top: Offset, size: Size, clock: Float, metal: Boolean = false): Boolean {
        if (Build.VERSION.SDK_INT < 33 || material == null || !scope.drawContext.canvas.nativeCanvas.isHardwareAccelerated) return false
        material.draw(scope, top, size, clock, metal)
        return true
    }

    val stonePlate = Brush.linearGradient(listOf(Color(0xFF968164), Color(0xFF4C4238), Color(0xFF241F1B)),
        Offset.Zero, Offset(1f, 1f))
    val circuitPlate = Brush.linearGradient(listOf(Color(0xFF66718A), Color(0xFF273047), Color(0xFF101423)),
        Offset.Zero, Offset(1f, 1f))
    val bronzeSweep = Brush.sweepGradient(listOf(Color(0xFFC9AD7A), Color(0xFF493327), Color(0xFFBA9561),
        Color(0xFFDCC8A0), Color(0xFF5F4739), Color(0xFFC9AD7A)), Offset.Zero)
    val chromeSweep = Brush.sweepGradient(listOf(Color(0xFFA6C1D0), Color(0xFF2C3850), Color(0xFF737A9C),
        Color(0xFFD1E1ED), Color(0xFF413A5D), Color(0xFFA6C1D0)), Offset.Zero)
    val ambientMist = Brush.radialGradient(listOf(Color(0x26CBD8DC), Color.Transparent), center = Offset.Zero, radius = 1f)

    val thinStroke = stroke(1.3f * density)
    val medStroke = stroke(2.4f * density)
    val glowStroke = stroke(6.5f * density)

    val floorShadow = Brush.radialGradient(
        0.00f to Color(0xCC06040A),
        0.58f to Color(0x6606040A),
        1.00f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    val emberRadial = Brush.radialGradient(
        0.00f to VfxPalette.RhenCore.copy(alpha = 0.92f),
        0.40f to VfxPalette.RhenMid.copy(alpha = 0.65f),
        0.78f to VfxPalette.RhenEdge.copy(alpha = 0.24f),
        1.00f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    val frostRadial = Brush.radialGradient(
        0.00f to VfxPalette.IlsaCore.copy(alpha = 0.90f),
        0.42f to VfxPalette.IlsaCyan.copy(alpha = 0.58f),
        0.80f to VfxPalette.IlsaDeepCyan.copy(alpha = 0.20f),
        1.00f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    val goldRadial = Brush.radialGradient(
        0.00f to VfxPalette.CardGoldHot.copy(alpha = 0.92f),
        0.42f to VfxPalette.CardGold.copy(alpha = 0.55f),
        0.78f to VfxPalette.CardGoldDeep.copy(alpha = 0.20f),
        1.00f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    val magentaRadial = Brush.radialGradient(
        0.00f to Color(0xFFFFECFA),
        0.44f to VolteriaPalette.Magenta.copy(alpha = 0.62f),
        0.80f to VolteriaPalette.Cyan.copy(alpha = 0.18f),
        1.00f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    val beaconColumnGrad = Brush.verticalGradient(
        0.00f to Color.Transparent,
        0.65f to VfxPalette.CardGold.copy(alpha = 0.34f),
        1.00f to VfxPalette.CardGoldHot.copy(alpha = 0.62f),
        startY = -1f,
        endY = 0f
    )

    val cyanBeamGrad = Brush.verticalGradient(
        0.00f to Color.Transparent,
        0.65f to VolteriaPalette.Cyan.copy(alpha = 0.34f),
        1.00f to VfxPalette.IlsaCore.copy(alpha = 0.65f),
        startY = -1f,
        endY = 0f
    )

    val stoneTopGrad = Brush.linearGradient(
        listOf(Color(0xFFA79E8D), Color(0xFF7B7364), Color(0xFF5D564A)),
        start = Offset.Zero,
        end = Offset(1f, 1f)
    )

    val iceTopGrad = Brush.linearGradient(
        listOf(Color(0xFFF3FCFF), Color(0xFFAEE2FA), Color(0xFF6AB2D8)),
        start = Offset.Zero,
        end = Offset(1f, 1f)
    )

    val ashTopGrad = Brush.linearGradient(
        listOf(Color(0xFF58514A), Color(0xFF393430), Color(0xFF282320)),
        start = Offset.Zero,
        end = Offset(1f, 1f)
    )

    val waterPitGrad = Brush.radialGradient(
        0.00f to Color(0xFF286878),
        0.62f to Color(0xFF123642),
        1.00f to Color(0xFF07161C),
        center = Offset(0.5f, 0.55f),
        radius = 0.72f
    )

    val mudPitGrad = Brush.radialGradient(
        0.00f to Color(0xFF3D2A1B),
        0.62f to Color(0xFF23170F),
        1.00f to Color(0xFF100A06),
        center = Offset(0.5f, 0.55f),
        radius = 0.72f
    )
}

/**
 * Hit-test radial puro no astrolábio dos Selos/Antenas.
 * Retorna `(ring, direction)` onde `ring` é `0` (externo/Brasa), `1` (meio/Elo) ou `2` (interno/Gelo),
 * e `direction` é `-1` (metade esquerda = anti-horário) ou `+1` (metade direita = horário).
 */
internal fun sealRingHitTest(tap: Offset, canvasSize: Size): Pair<Int, Int>? {
    val minDim = min(canvasSize.width, canvasSize.height)
    if (minDim <= 0f) return null
    val c = Offset(canvasSize.width * 0.5f, canvasSize.height * 0.5f)
    val radius = minDim * 0.5f * 0.92f
    val normDist = hypot(tap.x - c.x, tap.y - c.y) / radius
    if (normDist < 0.19f || normDist > 1.05f) return null
    val ring = when {
        normDist >= 0.72f -> 0
        normDist >= 0.46f -> 1
        else -> 2
    }
    val direction = if (tap.x >= c.x) 1 else -1
    return ring to direction
}

/** Renderiza uma célula 2.5D do Pântano (Solvarra) ou do Circuito (Voltéria), incluindo relevo, sombra e marcos. */
internal fun DrawScope.drawSwampTile25D(
    view: SwampCellView,
    t: Float,
    seed: Float,
    pathGlow: Color,
    volteriaLook: Boolean,
    kit: Prova25DRenderKit,
    joins: Int = 0
) {
    val w = size.width
    val h = size.height
    val inset = w * 0.018f
    val faceW = (w - inset * 2f).coerceAtLeast(1f)
    val extrude = h * 0.13f
    val faceH = (h - inset * 2f - extrude).coerceAtLeast(1f)
    val corner = CornerRadius(w * 0.047f)
    val topLeft = Offset(inset, inset)
    val faceSize = Size(faceW, faceH)

    if (joins != 0) {
        val bed = when (view.type) {
            SwampCell.WATER -> if (volteriaLook) VolteriaPalette.Indigo else Color(0xFF123642)
            SwampCell.STONE -> if (volteriaLook) VolteriaPalette.Asphalt else Color(0xFF6F6658)
            else -> Color.Transparent
        }
        if (joins and 1 != 0) drawRect(bed, Offset(w * .49f, h * .20f), Size(w * .51f + 1f, h * .56f))
        if (joins and 2 != 0) drawRect(bed, Offset(w * .15f, h * .52f), Size(w * .70f, h * .48f + 1f))
        if (joins and 4 != 0) drawRect(bed, Offset(0f, h * .20f), Size(w * .51f, h * .56f))
        if (joins and 8 != 0) drawRect(bed, Offset(w * .15f, 0f), Size(w * .70f, h * .54f))
    }
    if (volteriaLook) {
        drawCircuitTile25D(view, t, seed, topLeft, faceSize, extrude, corner, kit)
    } else {
        drawSolvarraSwampTile25D(view, t, seed, topLeft, faceSize, extrude, corner, kit)
    }

    // Luz no topo quando conectada à Partida.
    if (view.reachable && view.type.passable) {
        drawRoundRect(
            color = pathGlow.copy(alpha = 0.17f),
            topLeft = topLeft,
            size = faceSize,
            cornerRadius = corner,
            blendMode = BlendMode.Screen
        )
        drawRoundRect(
            color = pathGlow.copy(alpha = 0.42f),
            topLeft = topLeft,
            size = faceSize,
            cornerRadius = corner,
            style = kit.stroke((w * 0.025f).coerceAtLeast(1f)),
            blendMode = BlendMode.Plus
        )
    }

    val faceCenter = Offset(w * .5f, h * .46f)
    val metal = if (volteriaLook) VolteriaPalette.Cyan else DuoGold
    if (view.isRelic) {
        val jewel = faceCenter - Offset(0f, h * (.12f + sin(t * VFX_TAU) * .035f))
        drawUnitRadial(if (volteriaLook) kit.magentaRadial else kit.goldRadial, faceCenter + Offset(0f, h * .23f),
            w * .29f, h * .12f, .74f, BlendMode.Screen)
        for (side in -1..1 step 2) rotate(side * (22f + 8f * sin(t * VFX_TAU)), jewel) {
            drawOval(metal, jewel - Offset(w * .32f, h * .12f), Size(w * .64f, h * .24f),
                style = kit.thinStroke, alpha = .78f, blendMode = BlendMode.Screen)
        }
        drawProvaGem(kit, jewel, w * .22f, if (volteriaLook) VolteriaPalette.Magenta else DuoGold, .97f)
    }
    if (view.isStart) {
        val altar = kit.pathA
        altar.rewind()
        for (i in 0 until 6) {
            val a = i * VFX_TAU / 6f
            val x = faceCenter.x + cos(a) * w * .34f
            val y = faceCenter.y + sin(a) * h * .26f
            if (i == 0) altar.moveTo(x, y) else altar.lineTo(x, y)
        }
        altar.close()
        drawPath(altar, Color(0xFF302822))
        drawPath(altar, metal, style = kit.thinStroke)
        drawOval(metal, faceCenter - Offset(w * .23f, h * .14f), Size(w * .46f, h * .28f), style = kit.thinStroke)
        drawProvaGem(kit, faceCenter + Offset(-w * .13f, -.02f * h), w * .10f, RhenEmber, 1f)
        drawProvaGem(kit, faceCenter + Offset(w * .13f, -.02f * h), w * .10f, IlsaFrost, 1f)
        drawProvaStar(kit.pathC, faceCenter, w * .09f, Color(0xFFFFF1BC), .91f)
    }
    if (view.isExit) {
        val base = Offset(w * .50f, h * .79f)
        val foot = w * .34f
        val lintel = h * .60f
        drawUnitRadial(kit.floorShadow, base, w * .42f, h * .10f, .9f)
        val arch = kit.pathA
        arch.rewind()
        arch.moveTo(base.x - foot, base.y)
        arch.lineTo(base.x - foot * .90f, base.y - lintel * .62f)
        arch.quadraticTo(base.x, base.y - lintel * 1.35f, base.x + foot * .90f, base.y - lintel * .62f)
        arch.lineTo(base.x + foot, base.y)
        drawPath(arch, Color(0xFF201C25), style = kit.stroke(w * .18f))
        drawPath(arch, if (volteriaLook) VolteriaPalette.Chrome else Color(0xFF927A59), style = kit.stroke(w * .10f))
        drawPath(arch, metal, style = kit.stroke(w * .023f), blendMode = BlendMode.Screen)
        drawLine(metal, base - Offset(foot, 0f), base + Offset(foot, 0f), w * .05f, StrokeCap.Round)
        drawUnitRadial(if (volteriaLook) kit.frostRadial else kit.goldRadial,
            base - Offset(0f, h * .30f), w * .24f, h * .39f, .95f, BlendMode.Screen)
        drawProvaStar(kit.pathC, base - Offset(0f, h * .59f), w * .10f, metal, .97f)
    }
}

internal fun DrawScope.drawProvaGem(kit: Prova25DRenderKit, c: Offset, r: Float, tint: Color, alpha: Float) {
    val top = c - Offset(0f, r * 1.32f)
    val left = c - Offset(r * .82f, 0f)
    val right = c + Offset(r * .82f, 0f)
    val bottom = c + Offset(0f, r)
    val seam = c + Offset(-r * .14f, r * .07f)
    drawFacet(kit.pathB, top, left, seam, lerp(tint, Color.White, .52f), alpha)
    drawFacet(kit.pathB, top, seam, right, tint, alpha)
    drawFacet(kit.pathB, left, bottom, seam, lerp(tint, Color.Black, .21f), alpha)
    drawFacet(kit.pathB, right, seam, bottom, lerp(tint, Color.Black, .57f), alpha)
    drawLine(Color.White, top, seam, r * .10f, StrokeCap.Round, alpha = .71f * alpha, blendMode = BlendMode.Plus)
}

private fun DrawScope.drawFacet(path: Path, a: Offset, b: Offset, c: Offset, tint: Color, alpha: Float = 1f) {
    path.rewind()
    path.moveTo(a.x, a.y)
    path.lineTo(b.x, b.y)
    path.lineTo(c.x, c.y)
    path.close()
    drawPath(path, tint, alpha = alpha)
}

private fun DrawScope.drawSolvarraSwampTile25D(
    view: SwampCellView,
    t: Float,
    seed: Float,
    tl: Offset,
    sz: Size,
    extrude: Float,
    corner: CornerRadius,
    kit: Prova25DRenderKit
) {
    val w = size.width
    val h = size.height
    when (view.type) {
        SwampCell.STONE -> {
            // Sombra de encaixe + face frontal 2.5D + laje superior.
            drawRoundRect(Color(0x99060409), tl + Offset(0f, extrude * 0.55f), Size(sz.width, sz.height + extrude * 0.65f), corner)
            drawRoundRect(Color(0xFF423C33), tl + Offset(0f, extrude), sz, corner)
            translate(tl.x, tl.y) {
                scale(sz.width, sz.height, Offset.Zero) {
                    drawRoundRect(kit.stoneTopGrad, Offset.Zero, Size(1f, 1f), CornerRadius(0.12f))
                }
            }
            drawLine(Color.White.copy(alpha = 0.24f), tl + Offset(sz.width * 0.12f, 1f), tl + Offset(sz.width * 0.88f, 1f), (w * 0.025f).coerceAtLeast(1f))
            val rockSeed = (seed * 1000).toInt()
            for (i in 0 until 9) {
                val x = w * (.08f + .79f * vfxHashUnit(rockSeed, i, 9))
                val y = h * (.08f + .63f * vfxHashUnit(rockSeed, i, 7))
                val tip = Offset(x + w * .084f, y + h * .039f)
                drawLine(if (i % 3 == 0) Color(0xFF707849) else Color(0xFF4B4437),
                    Offset(x, y), tip, w * .028f, StrokeCap.Round, alpha = .65f)
                drawLine(Color(0xFFD8C49D), Offset(x, y + 1f), tip + Offset(0f, 1f), w * .013f, alpha = .31f)
            }
        }
        SwampCell.WATER -> {
            // Bacia rebaixada com sombra interna no topo e cáusticas suaves.
            val pitSize = Size(sz.width, sz.height + extrude * 0.85f)
            translate(tl.x, tl.y) {
                scale(pitSize.width, pitSize.height, Offset.Zero) {
                    drawRoundRect(kit.waterPitGrad, Offset.Zero, Size(1f, 1f), CornerRadius(0.12f))
                }
            }
            drawRoundRect(Color(0xAA030A0E), tl, Size(sz.width, extrude * 0.7f), corner)
            drawRoundRect(Color(0xFF3E7E8F).copy(alpha = 0.45f), tl, pitSize, corner, style = kit.stroke((w * 0.022f).coerceAtLeast(1f)))
            if (!kit.drawMaterial(this, tl, pitSize, t)) for (i in 0 until 4) {
                val phase = (t + i * .25f + seed) % 1f
                drawOval(
                    color = Color(0xFFB5ECFA).copy(alpha = 0.36f * (1f - phase)),
                    topLeft = Offset(w * (0.34f + seed * 0.2f) - w * (0.08f + 0.28f * phase), h * 0.48f - h * (0.04f + 0.14f * phase)),
                    size = Size(w * (0.16f + 0.56f * phase), h * (0.08f + 0.28f * phase)),
                    style = kit.stroke((w * 0.022f).coerceAtLeast(1f)),
                    blendMode = BlendMode.Screen
                )
            }
        }
        SwampCell.ICE -> {
            // Bloco de cristal 2.5D elevado com face frontal translúcida e brilho aditivo.
            drawUnitRadial(kit.frostRadial, tl + Offset(sz.width * 0.5f, sz.height * 0.6f), sz.width * 0.62f, sz.height * 0.55f, 0.38f, BlendMode.Screen)
            drawRoundRect(Color(0xFF3B6E8C), tl + Offset(0f, extrude), sz, corner)
            translate(tl.x, tl.y) {
                scale(sz.width, sz.height, Offset.Zero) {
                    drawRoundRect(kit.iceTopGrad, Offset.Zero, Size(1f, 1f), CornerRadius(0.12f))
                }
            }
            val p = Offset(w * .46f, h * .44f)
            for (i in 0 until 5) {
                val a = i * VFX_TAU / 5f + seed
                val b = a + .94f
                drawFacet(kit.pathA, p, p + Offset(cos(a) * w * .48f, sin(a) * h * .35f),
                    p + Offset(cos(b) * w * .48f, sin(b) * h * .35f),
                    lerp(Color(0xFF3E86AD), Color(0xFFF0FDFF), i / 5f), .7f)
            }
            drawProvaGem(kit, Offset(w * .76f, h * .37f), w * .10f, Color(0xFFBDEEFF), .93f)
            drawProvaGem(kit, Offset(w * .19f, h * .62f), w * .09f, Color(0xFF79BFFC), .93f)
            drawUnitRadial(kit.frostRadial, Offset(w * .5f, h * .70f), w * .46f, h * .19f, .42f, BlendMode.Screen)
        }
        SwampCell.THORN -> {
            // Base escura + moita 2.5D em relevo com vinhas orgânicas e espinhos claros.
            drawRoundRect(Color(0xFF171E10), tl + Offset(0f, extrude), sz, corner)
            drawRoundRect(Color(0xFF2D3B1E), tl, sz, corner)
            drawUnitRadial(kit.floorShadow, tl + Offset(sz.width * 0.5f, sz.height * 0.72f), sz.width * 0.44f, sz.height * 0.24f, 0.70f)
            val vine = kit.pathA
            for (i in 0 until 7) {
                val y = h * (.22f + i * .084f)
                val start = Offset(w * .07f, if (i % 2 == 0) y else h * .87f - y)
                val end = Offset(w * .93f, h * .89f - start.y)
                val a = Offset(w * (.17f + seed * .12f), y - h * (if (i % 2 == 0) .2f else -.18f))
                val b = Offset(w * .69f, h * .79f - a.y * .4f)
                vine.rewind()
                vine.moveTo(start.x, start.y)
                vine.cubicTo(a.x, a.y, b.x, b.y, end.x, end.y)
                drawPath(vine, Color(0xFF11130E), style = kit.stroke(w * .078f))
                drawPath(vine, if (i % 2 == 0) Color(0xFF9B8050) else Color(0xFF756547), style = kit.stroke(w * .036f))
                for (k in 1..4) {
                    val tip = vfxCubicBezier(start, a, b, end, k / 5f)
                    val dir = if ((i + k) % 2 == 0) -1f else 1f
                    drawFacet(kit.pathB, tip - Offset(w * .024f, 0f), tip + Offset(w * .035f, 0f),
                        tip + Offset(w * .066f, dir * h * .13f), Color(0xFFB59D72))
                }
            }
        }
        SwampCell.ASH -> {
            drawRoundRect(Color(0xFF1E1A18), tl + Offset(0f, extrude), sz, corner)
            translate(tl.x, tl.y) {
                scale(sz.width, sz.height, Offset.Zero) {
                    drawRoundRect(kit.ashTopGrad, Offset.Zero, Size(1f, 1f), CornerRadius(0.12f))
                }
            }
            for (i in 0 until 7) {
                val x = w * (.12f + i * .115f)
                val point = Offset(x, h * (.5f + .16f * sin(i * 2.2f + seed)))
                val end = point + Offset(w * .12f, h * -.18f)
                drawLine(Color(0xFF1C1719), point, end, w * .065f, StrokeCap.Round)
                drawLine(RhenEmber, point, end, w * .018f, alpha = .36f + .26f * sin(t * VFX_TAU + i), blendMode = BlendMode.Plus)
            }
            drawUnitRadial(kit.ambientMist, Offset(w * .47f, h * .30f), w * .24f, h * .29f, .7f)
            val glow = (0.38f + 0.38f * sin((t + seed) * VFX_TAU)).coerceIn(0f, 1f)
            drawUnitRadial(kit.emberRadial, Offset(w * 0.58f, h * 0.56f), w * 0.14f, h * 0.09f, glow * 0.72f, BlendMode.Plus)
            drawUnitRadial(kit.emberRadial, Offset(w * 0.32f, h * 0.36f), w * 0.10f, h * 0.07f, (0.85f - glow) * 0.65f, BlendMode.Plus)
        }
        SwampCell.MUD -> {
            val c = Offset(w * (.44f + seed * .11f), h * (.48f + seed * .08f))
            val dark = Color(0xFF211711)
            val silt = lerp(Color(0xFF372B20), Color(0xFF594636), seed)
            drawRect(lerp(dark, silt, .32f))
            val basin = kit.pathA
            basin.rewind()
            val roughness = (seed * 191f).toInt()
            for (i in 0 until 13) {
                val theta = i / 13f * VFX_TAU
                val edge = .79f + vfxHashUnit(roughness, i, 6) * .24f
                val point = c + Offset(cos(theta) * w * .48f, sin(theta) * h * .37f) * edge
                if (i == 0) basin.moveTo(point.x, point.y) else basin.lineTo(point.x, point.y)
            }
            basin.close()
            drawPath(basin, silt, style = kit.stroke(w * .06f), alpha = .72f)
            drawPath(basin, dark)
            drawUnitRadial(kit.goldRadial, c - Offset(w * .12f, h * .11f), w * .31f, h * .16f,
                .11f + seed * .13f, BlendMode.Screen)
            for (i in 0..2) {
                val bubble = (t + seed + i * .29f) % 1f
                val p = c + Offset(w * (.045f + i * .074f), -h * (.057f + i * .07f))
                drawOval(silt, p, Size(w * (.07f + .051f * bubble), h * (.043f + .033f * bubble)),
                    style = kit.thinStroke, alpha = .7f * (1f - bubble))
            }
        }
    }
}

private fun DrawScope.drawCircuitTile25D(
    view: SwampCellView,
    t: Float,
    seed: Float,
    tl: Offset,
    sz: Size,
    extrude: Float,
    corner: CornerRadius,
    kit: Prova25DRenderKit
) {
    val w = size.width
    val h = size.height
    val p = VolteriaPalette
    when (view.type) {
        SwampCell.STONE -> {
            drawRoundRect(Color(0xFF15192B), tl + Offset(0f, extrude), sz, corner)
            drawRoundRect(lerp(p.Asphalt, p.Chrome, 0.22f), tl, sz, corner)
            for (i in 0 until 4) {
                val y = h * (.17f + i * .17f)
                val a = Offset(0f, y)
                val b = Offset(w * (.26f + seed * .23f), y)
                val c = Offset(b.x + w * .25f, y - h * .12f)
                val d = Offset(w, c.y)
                val trace = if (i % 2 == 0) Color(0xFFBA875C) else p.Cyan
                drawLine(trace, a, b, w * .018f, alpha = .74f)
                drawLine(trace, b, c, w * .018f, alpha = .74f)
                drawLine(trace, c, d, w * .018f, alpha = .74f)
                drawUnitRadial(kit.frostRadial, b, w * .073f, h * .07f, .49f + .40f * sin(t * VFX_TAU + i), BlendMode.Plus)
            }
        }
        SwampCell.WATER -> {
            val pitSize = Size(sz.width, sz.height + extrude * 0.85f)
            drawRoundRect(p.Indigo, tl, pitSize, corner)
            drawRoundRect(Color(0xAA070A18), tl, Size(sz.width, extrude * 0.65f), corner)
            val cy = tl.y + pitSize.height * 0.52f
            drawLine(p.Cyan.copy(alpha = 0.65f), Offset(tl.x + sz.width * 0.1f, cy), Offset(tl.x + sz.width * 0.38f, cy - h * 0.05f), (w * 0.055f).coerceAtLeast(1.4f), StrokeCap.Round)
            drawLine(p.Cyan.copy(alpha = 0.65f), Offset(tl.x + sz.width * 0.62f, cy + h * 0.05f), Offset(tl.x + sz.width * 0.9f, cy), (w * 0.055f).coerceAtLeast(1.4f), StrokeCap.Round)
            val spark = 0.45f + 0.55f * sin((t + seed) * VFX_TAU)
            drawUnitRadial(kit.frostRadial, Offset(tl.x + sz.width * 0.5f, cy), w * 0.16f * spark, w * 0.16f * spark, 0.85f, BlendMode.Plus)
        }
        SwampCell.ICE -> {
            drawRoundRect(lerp(p.Indigo, p.Cyan, 0.25f), tl + Offset(0f, extrude), sz, corner)
            drawRoundRect(lerp(p.Indigo, p.Cyan, 0.34f), tl, sz, corner)
            val cy = tl.y + sz.height * 0.5f
            drawLine(p.Cyan, Offset(tl.x + sz.width * 0.06f, cy), Offset(tl.x + sz.width * 0.94f, cy), (w * 0.18f).coerceAtLeast(3f), StrokeCap.Round, alpha = 0.34f, blendMode = BlendMode.Screen)
            drawLine(p.Cyan, Offset(tl.x + sz.width * 0.06f, cy), Offset(tl.x + sz.width * 0.94f, cy), (w * 0.07f).coerceAtLeast(2f), StrokeCap.Round, blendMode = BlendMode.Screen)
            drawLine(Color.White, Offset(tl.x + sz.width * 0.10f, cy), Offset(tl.x + sz.width * 0.90f, cy), (w * 0.025f).coerceAtLeast(1f), StrokeCap.Round, alpha = 0.90f, blendMode = BlendMode.Plus)
        }
        SwampCell.THORN -> {
            drawRoundRect(Color(0xFF141824), tl + Offset(0f, extrude), sz, corner)
            drawRoundRect(lerp(p.Asphalt, Color.Black, 0.28f), tl, sz, corner)
            val centerPt = Offset(tl.x + sz.width * 0.5f, tl.y + sz.height * 0.5f)
            drawUnitRadial(kit.magentaRadial, centerPt, w * 0.34f, w * 0.34f, 0.55f + 0.30f * sin(t * VFX_TAU), BlendMode.Screen)
            for (strand in 0 until 3) {
                val arc = kit.pathA
                arc.rewind()
                for (i in 0..7) {
                    val x = w * (.10f + i * .115f)
                    val y = h * (.24f + strand * .19f + .09f * sin(i * 7.2f + t * VFX_TAU + seed))
                    if (i == 0) arc.moveTo(x, y) else arc.lineTo(x, y)
                }
                drawPath(arc, p.Magenta, style = kit.glowStroke, alpha = .49f, blendMode = BlendMode.Screen)
                drawPath(arc, Color(0xFFFFD8F3), style = kit.thinStroke, alpha = .85f, blendMode = BlendMode.Plus)
            }
        }
        SwampCell.ASH -> {
            drawRoundRect(Color(0xFF1A1F2B), tl + Offset(0f, extrude), sz, corner)
            drawRoundRect(p.Asphalt, tl, sz, corner)
            val centerPt = Offset(tl.x + sz.width * 0.5f, tl.y + sz.height * 0.5f)
            drawCircle(p.Chrome, w * 0.16f, centerPt)
            drawCircle(p.Indigo, w * 0.06f, centerPt)
            drawLine(p.Chrome.copy(alpha = 0.65f), Offset(tl.x + sz.width * 0.1f, centerPt.y), Offset(tl.x + sz.width * 0.34f, centerPt.y), (w * 0.035f).coerceAtLeast(1f))
            drawLine(p.Chrome.copy(alpha = 0.65f), Offset(tl.x + sz.width * 0.66f, centerPt.y), Offset(tl.x + sz.width * 0.9f, centerPt.y), (w * 0.035f).coerceAtLeast(1f))
        }
        SwampCell.MUD -> {
            val c = Offset(w * .50f, h * .48f)
            drawRect(Color(0xFF101426))
            val vent = kit.pathA
            vent.rewind()
            vent.moveTo(w * .11f, h * .39f)
            vent.lineTo(w * .32f, h * .20f)
            vent.lineTo(w * .84f, h * .20f)
            vent.lineTo(w * .90f, h * .58f)
            vent.lineTo(w * .73f, h * .78f)
            vent.lineTo(w * .17f, h * .78f)
            vent.close()
            drawPath(vent, Color(0xFF090D1A))
            drawPath(vent, p.Chrome, style = kit.stroke(w * .035f), alpha = .27f + seed * .12f)
            for (i in 0..3) {
                val trace = c + Offset((i - 1.5f) * w * .11f, h * .09f)
                drawLine(p.Cyan, trace, trace - Offset(w * .16f, h * .24f), w * .027f,
                    alpha = .22f + .10f * sin(t * VFX_TAU + i + seed))
            }
        }
    }
}

/**
 * Desenha conexões de calor/vapor pulsantes entre qualquer Espinheiro e seus vizinhos de Gelo que derreteriam ao queimar.
 * Elimina a necessidade de texto longo explicando a interferência.
 */
internal fun DrawScope.drawSwampMeltLinks25D(
    snapshot: PuzzleSnapshot,
    emberSelected: Boolean,
    cellPx: Float,
    t: Float,
    volteriaLook: Boolean,
    kit: Prova25DRenderKit
) {
    val baseAlpha = if (emberSelected) 0.92f else 0.44f
    val linkColor = if (volteriaLook) VolteriaPalette.Magenta else VfxPalette.RhenMid
    val hotColor = if (volteriaLook) Color(0xFFFFECFA) else VfxPalette.RhenCore
    for (cell in snapshot.cells) {
        if (!cell.canBurn || cell.meltsIfBurned.isEmpty()) continue
        val from = Offset((cell.col + 0.5f) * cellPx, (cell.row + 0.46f) * cellPx)
        for (targetPos in cell.meltsIfBurned) {
            val to = Offset((targetPos.col + 0.5f) * cellPx, (targetPos.row + 0.46f) * cellPx)
            val mid = Offset((from.x + to.x) * 0.5f, (from.y + to.y) * 0.5f - cellPx * 0.22f)
            val arc = kit.pathA
            arc.rewind()
            arc.moveTo(from.x, from.y)
            arc.quadraticTo(mid.x, mid.y, to.x, to.y)
            val pulse = 0.65f + 0.35f * sin(t * VFX_TAU)
            drawPath(arc, linkColor, alpha = baseAlpha * 0.45f * pulse, style = kit.stroke(cellPx * 0.14f), blendMode = BlendMode.Screen)
            drawPath(arc, hotColor, alpha = baseAlpha * 0.90f * pulse, style = kit.stroke(cellPx * 0.045f), blendMode = BlendMode.Plus)
            drawUnitRadial(kit.emberRadial, to, cellPx * .42f, cellPx * .32f, baseAlpha * .63f * pulse, BlendMode.Screen)
            for (i in 0..2) {
                val steam = to + Offset((i - 1) * cellPx * .17f, cellPx * (-.13f - t * .23f))
                drawUnitRadial(kit.ambientMist, steam, cellPx * .19f, cellPx * .37f, baseAlpha * pulse)
            }
        }
    }
}

/** Trilha energética 2.5D com 3 camadas aditivas e orbes luminosos viajando da Partida até a Saída/Relíquia. */
internal fun DrawScope.drawSwampTrail25D(
    trail: List<GridPos>,
    cell: Float,
    color: Color,
    progress: Float,
    t: Float,
    reducedMotion: Boolean,
    kit: Prova25DRenderKit
) {
    if (trail.size < 2 || progress <= 0.01f) return
    val path = kit.pathA
    path.rewind()
    val first = trail[0]
    path.moveTo((first.col + 0.5f) * cell, (first.row + 0.46f) * cell)
    val total = (trail.size - 1) * progress
    for (i in 1 until trail.size) {
        val f = (total - (i - 1)).coerceIn(0f, 1f)
        if (f <= 0f) break
        val a = trail[i - 1]
        val b = trail[i]
        val ax = (a.col + 0.5f) * cell
        val ay = (a.row + 0.46f) * cell
        val bx = (b.col + 0.5f) * cell
        val by = (b.row + 0.46f) * cell
        path.lineTo(ax + (bx - ax) * f, ay + (by - ay) * f)
    }
    val w = cell * 0.13f
    drawPath(path, color, alpha = 0.30f, style = kit.stroke(w * 2.8f), blendMode = BlendMode.Screen)
    drawPath(path, color, alpha = 0.78f, style = kit.stroke(w), blendMode = BlendMode.Screen)
    drawPath(path, Color(0xFFFFFAE6), alpha = 0.94f, style = kit.stroke(w * 0.42f), blendMode = BlendMode.Plus)

    if (!reducedMotion && progress >= 0.95f) {
        for (orb in 0 until 3) {
            val u = ((t + orb / 3f) % 1f) * (trail.size - 1)
            val idx = u.toInt().coerceIn(0, trail.size - 2)
            val frac = u - idx
            val a = trail[idx]
            val b = trail[idx + 1]
            val pos = Offset(
                x = ((a.col + 0.5f) + (b.col - a.col) * frac) * cell,
                y = ((a.row + 0.46f) + (b.row - a.row) * frac) * cell
            )
            drawUnitRadial(kit.goldRadial, pos, cell * 0.18f, cell * 0.18f, 0.78f, BlendMode.Plus)
        }
    }
}

/** Efeito 2.5D ao transformar uma célula (congelar, queimar ou derreter). */
internal fun DrawScope.drawSwampTileFx25D(
    fx: SwampTileFxKind,
    p: Float,
    seed: Float,
    kit: Prova25DRenderKit,
    cell: Size = size
) {
    if (p >= 1f) return
    val fade = (1f - p).coerceIn(0f, 1f)
    val exp = vfxEaseOutExpo(p)
    val c = Offset(cell.width * 0.5f, cell.height * 0.46f)
    when (fx) {
        SwampTileFxKind.BURN -> {
            drawUnitRadial(kit.emberRadial, c, cell.width * (0.28f + 0.40f * exp), cell.width * (0.22f + 0.32f * exp), fade * 0.85f, BlendMode.Screen)
            drawUnitRadial(kit.goldRadial, c, cell.width * (0.16f + 0.24f * exp), cell.height * (0.10f + 0.14f * exp), fade * 0.60f, BlendMode.Plus)
            for (i in 0 until 12) {
                val a = i * (VFX_TAU / 12f) + seed
                val dist = cell.width * (0.14f + 0.42f * exp)
                val pos = Offset(c.x + cos(a) * dist, c.y + sin(a) * dist * 0.75f + cell.height * 0.18f * p * p)
                val tail = Offset(c.x + cos(a) * dist * 0.55f, c.y + sin(a) * dist * 0.45f)
                drawLine(VfxPalette.RhenMid, tail, pos, cell.width * 0.040f, StrokeCap.Round, alpha = fade * 0.72f, blendMode = BlendMode.Screen)
                drawProvaStar(kit.pathB, pos, cell.width * 0.048f * fade, VfxPalette.RhenCore, fade)
            }
        }
        SwampTileFxKind.FREEZE -> {
            val sweepX = cell.width * (-0.3f + 1.6f * p)
            drawUnitRadial(kit.frostRadial, Offset(sweepX, c.y), cell.width * 0.32f, cell.height * 0.55f, fade * 0.65f, BlendMode.Screen)
            drawUnitRadial(kit.frostRadial, c, cell.width * (0.24f + 0.42f * exp), cell.height * (0.16f + 0.26f * exp), fade * 0.75f, BlendMode.Screen)
            for (i in 0 until 8) {
                val a = i * (VFX_TAU / 8f) + p * 1.6f
                val d = cell.width * (0.18f + 0.28f * exp)
                drawProvaStar(kit.pathB, Offset(c.x + cos(a) * d, c.y + sin(a) * d * 0.82f), cell.width * 0.07f * fade, VfxPalette.IlsaCore, fade)
            }
        }
        SwampTileFxKind.MELT -> {
            for (i in -1..1) {
                val x = c.x + i * cell.width * 0.18f
                val y = c.y - cell.height * 0.38f * p
                drawUnitRadial(kit.frostRadial, Offset(x, y), cell.width * (0.12f + 0.10f * p), cell.width * (0.10f + 0.08f * p), fade * 0.55f, BlendMode.Screen)
            }
        }
    }
}

internal fun DrawScope.drawProvaFrame(volteria: Boolean, kit: Prova25DRenderKit) {
    val edge = if (volteria) VolteriaPalette.Cyan else Color(0xFFD0A86A)
    val rim = kit.density * 5f
    val w = size.width
    val h = size.height
    val path = kit.pathA
    path.rewind()
    path.moveTo(-rim, rim * 1.5f)
    path.lineTo(rim * 1.5f, -rim)
    path.lineTo(w - rim, -rim)
    path.lineTo(w + rim, rim)
    path.lineTo(w + rim, h - rim)
    path.lineTo(w - rim, h + rim)
    path.lineTo(rim, h + rim)
    path.lineTo(-rim, h - rim)
    path.close()
    drawPath(path, Color(0xFF08090E), style = kit.stroke(rim * 2.2f))
    drawPath(path, if (volteria) Color(0xFF333B52) else Color(0xFF5D4B37), style = kit.stroke(rim * 1.4f))
    drawPath(path, edge, style = kit.thinStroke, alpha = .77f)
    for (row in 0..1) for (col in 0..1) {
        val c = Offset(w * col, h * row)
        drawProvaGem(kit, c, rim * 1.26f, edge, .92f)
        if (volteria) drawUnitRadial(kit.frostRadial, c, rim * 3f, rim * 2f, .40f, BlendMode.Screen)
        else drawUnitRadial(kit.floorShadow, c, rim * 2f, rim * 2f, .28f)
    }
}

internal fun DrawScope.drawProvaPowerFlight(
    origin: Offset, target: Offset, cellSize: Float, freeze: Boolean, progress: Float, kit: Prova25DRenderKit
) {
    val t = (progress / .46f).coerceAtMost(1f)
    val tint = if (freeze) IlsaFrost else RhenEmber
    val brush = if (freeze) kit.frostRadial else kit.emberRadial
    if (t < 1f) {
        val flight = vfxEaseInOutCubic(t)
        val path = kit.pathA
        val ribbon = kit.pathB
        path.rewind()
        ribbon.rewind()
        var tip = origin
        val segs = 14
        val maxHW = 5.5f * kit.density
        for (i in 0..segs) {
            val local = i / segs.toFloat()
            val arcT = flight * (.44f + local * .56f)
            val sample = vfxArcSample25D(origin, target, origin.y, target.y, arcT, 32f * kit.density, 22f * kit.density)
            tip = sample.screen
            val normal = Offset(-sample.tangent.y, sample.tangent.x)
            val hw = maxHW * local * sample.scale
            val top = tip + normal * hw
            if (i == 0) {
                path.moveTo(tip.x, tip.y)
                ribbon.moveTo(top.x, top.y)
            } else {
                path.lineTo(tip.x, tip.y)
                ribbon.lineTo(top.x, top.y)
            }
        }
        for (i in segs downTo 0) {
            val local = i / segs.toFloat()
            val arcT = flight * (.44f + local * .56f)
            val sample = vfxArcSample25D(origin, target, origin.y, target.y, arcT, 32f * kit.density, 22f * kit.density)
            val normal = Offset(-sample.tangent.y, sample.tangent.x)
            val hw = maxHW * local * sample.scale
            val bottom = sample.screen - normal * hw
            ribbon.lineTo(bottom.x, bottom.y)
        }
        ribbon.close()
        drawPath(ribbon, tint, alpha = .52f, blendMode = BlendMode.Screen)
        drawPath(path, Color.White, style = kit.thinStroke, alpha = .78f, blendMode = BlendMode.Plus)
        drawUnitRadial(brush, tip, cellSize * .44f, cellSize * .38f, .86f, BlendMode.Screen)
        return
    }
    val age = ((progress - .46f) / .54f).coerceIn(0f, 1f)
    translate(target.x - cellSize * .5f, target.y - cellSize * .46f) {
        drawSwampTileFx25D(if (freeze) SwampTileFxKind.FREEZE else SwampTileFxKind.BURN, age, .3f, kit,
            Size(cellSize, cellSize))
    }
}

internal fun DrawScope.drawProvaTurnArrow(direction: Int, color: Color, kit: Prova25DRenderKit) {
    val c = center
    val r = size.minDimension * .30f
    if (direction == 0) {
        drawProvaGem(kit, c, r, color, .94f)
        return
    }
    val sweep = direction * 277f
    val start = if (direction > 0) -32f else 212f
    val bounds = c - Offset(r, r)
    drawArc(Color(0xFF241B20), start, sweep, false, bounds, Size(r * 2, r * 2),
        style = kit.stroke(r * .43f))
    drawArc(color, start, sweep, false, bounds, Size(r * 2, r * 2),
        style = kit.stroke(r * .27f))
    drawArc(lerp(color, Color.White, .55f), start, sweep, false, bounds - Offset(0f, r * .04f), Size(r * 2, r * 2),
        style = kit.stroke(r * .085f))
    val theta = (start + sweep) / 180f * PI.toFloat()
    val end = c + Offset(cos(theta) * r, sin(theta) * r)
    val tangent = Offset(-sin(theta), cos(theta)) * direction.toFloat()
    val normal = Offset(cos(theta), sin(theta))
    drawFacet(kit.pathA, end + tangent * (r * .48f), end - normal * (r * .36f),
        end + normal * (r * .39f), lerp(color, Color.White, .29f))
}

internal fun DrawScope.drawIntegrityPlate(turns: Int, fraction: Float, tint: Color, volteria: Boolean, kit: Prova25DRenderKit) {
    val plate = kit.pathA
    plate.rewind()
    plate.moveTo(.02f, .25f); plate.lineTo(.16f, .04f); plate.lineTo(.87f, .04f)
    plate.lineTo(.98f, .26f); plate.lineTo(.96f, .75f); plate.lineTo(.82f, .96f)
    plate.lineTo(.13f, .96f); plate.lineTo(.02f, .72f); plate.close()
    scale(size.width, size.height, Offset.Zero) {
        drawPath(plate, if (volteria) kit.circuitPlate else kit.stonePlate)
        drawPath(plate, if (volteria) VolteriaPalette.Chrome else DuoGold, style = kit.hairline, alpha = .52f)
    }
    drawFissures(center, size.minDimension * .57f, turns, fraction, tint, kit)
}

private fun DrawScope.drawFissures(center: Offset, radius: Float, count: Int, fraction: Float, tint: Color, kit: Prova25DRenderKit) {
    val fissure = kit.pathC
    for (i in 0 until count.coerceAtMost(8)) {
        val a = i * 2.399f + .40f
        val r0 = radius * .21f
        val r1 = radius * (.42f + .51f * fraction)
        fissure.rewind()
        fissure.moveTo(center.x + cos(a) * r0, center.y + sin(a) * r0)
        for (point in 1..4) {
            val r = vfxLerp(r0, r1, point / 4f)
            val theta = a + .14f * sin(i * 2.2f + point * 2f)
            fissure.lineTo(center.x + cos(theta) * r, center.y + sin(theta) * r)
        }
        drawPath(fissure, Color(0xFF100D15), style = kit.stroke(radius * .033f), alpha = .82f)
        drawPath(fissure, tint, style = kit.stroke(radius * .009f), alpha = .76f, blendMode = BlendMode.Plus)
    }
}

/** Monumento concêntrico com anéis capazes de girar pelo toque direto. */
internal fun DrawScope.drawSealAstrolabe25D(
    ringAnglesDeg: FloatArray,
    ringOffsets: List<Int>,
    ringColors: List<Color>,
    crackFraction: Float,
    turnsUsed: Int,
    danger: Boolean,
    aligned: Boolean,
    burst: Float,
    gearPulse: Float,
    dangerLight: Float,
    touchedRing: Int,
    volteriaLook: Boolean,
    topGlow: Color,
    reducedMotion: Boolean,
    kit: Prova25DRenderKit
) {
    val radius = size.minDimension * .46f
    if (radius <= 0f) return
    val c = center
    val deep = if (volteriaLook) Color(0xFF101626) else Color(0xFF241C19)
    val metal = if (volteriaLook) VolteriaPalette.Chrome else Color(0xFFCC9C63)
    val sweep = if (volteriaLook) kit.chromeSweep else kit.bronzeSweep
    val glow = if (volteriaLook) kit.frostRadial else kit.goldRadial
    drawUnitRadial(kit.floorShadow, c + Offset(0f, radius * .085f), radius * 1.12f, radius * 1.08f, .92f)
    drawCircle(deep, radius * 1.035f, c + Offset(0f, radius * .033f))
    drawCircle(metal, radius * 1.02f, c, style = kit.thinStroke)
    var alignedCount = 0
    for (ring in 0..2) {
        val outer = when (ring) { 0 -> 1f; 1 -> .71f; else -> .45f }
        val inner = when (ring) { 0 -> .73f; 1 -> .47f; else -> .21f }
        val mid = radius * (inner + outer) * .5f
        val width = radius * (outer - inner)
        val color = ringColors[ring]
        val isAligned = Math.floorMod(ringOffsets.getOrElse(ring) { 1 }, 6) == 0
        if (isAligned) alignedCount++
        val angle = ringAnglesDeg[ring]
        drawCircle(deep, mid, c + Offset(0f, radius * .025f), style = kit.stroke(width * 1.1f))
        translate(c.x, c.y) {
            drawCircle(sweep, mid, Offset.Zero, style = kit.stroke(width))
        }
        drawCircle(metal, radius * outer - width * .09f, c, style = kit.thinStroke, alpha = .63f)
        drawCircle(deep, radius * inner + width * .10f, c, style = kit.thinStroke)
        if (touchedRing == ring && (reducedMotion || gearPulse > 0f)) {
            drawCircle(topGlow, mid, c, style = kit.stroke(width * .95f), alpha = if (reducedMotion) .25f else gearPulse * .43f, blendMode = BlendMode.Screen)
        }
        rotate(angle, c) {
            for (tooth in 0 until 18) {
                val theta = tooth * VFX_TAU / 18f
                val dir = Offset(cos(theta), sin(theta))
                val across = Offset(-dir.y, dir.x) * (radius * .034f)
                val base = c + dir * (radius * inner + width * .115f)
                val tip = base - dir * (radius * .038f)
                val toothPath = kit.pathA
                toothPath.rewind()
                toothPath.moveTo(base.x - across.x, base.y - across.y)
                toothPath.lineTo(base.x + across.x, base.y + across.y)
                toothPath.lineTo(tip.x + across.x * .66f, tip.y + across.y * .66f)
                toothPath.lineTo(tip.x - across.x * .66f, tip.y - across.y * .66f)
                toothPath.close()
                drawPath(toothPath, lerp(deep, metal, .61f))
                drawPath(toothPath, metal, style = kit.thinStroke, alpha = .52f)
            }
            for (sector in 0 until 6) {
                val theta = -PI.toFloat() * .5f + sector * VFX_TAU / 6f
                val p = c + Offset(cos(theta), sin(theta)) * mid
                val marked = sector == 0
                if (marked && isAligned) drawUnitRadial(glow, p, width * .83f, width * .83f, .93f, BlendMode.Screen)
                rotate(sector * 60f, p) {
                    drawSealRune(kit, (sector + ring * 2) % 6, p, width * if (marked) .29f else .21f,
                        if (marked) lerp(color, Color.White, if (isAligned) .52f else .22f) else metal.copy(alpha = .64f))
                }
            }
        }
    }
    if (!kit.drawMaterial(this, c - Offset(radius, radius), Size(radius * 2f, radius * 2f), 0f, metal = true)) {
        for (i in 0 until 42) {
            val angle = vfxHashUnit(73, i, 1) * VFX_TAU
            val r = radius * (.24f + .74f * vfxHashUnit(73, i, 3))
            val point = c + Offset(cos(angle), sin(angle)) * r
            drawLine(metal, point, point + Offset(kit.density * 1.7f, 0f), kit.density * .55f, alpha = .35f)
        }
    }
    if (!aligned) {
        val dangerPulse = if (danger && !reducedMotion) .40f + .54f * dangerLight else .35f
        val crackTint = (if (volteriaLook) VolteriaPalette.Magenta else RhenEmber).copy(alpha = dangerPulse)
        drawFissures(c, radius, turnsUsed, crackFraction, crackTint, kit)
    }
    val clasp = kit.pathA
    val top = c - Offset(0f, radius * .995f)
    clasp.rewind()
    clasp.moveTo(top.x - radius * .18f, top.y)
    clasp.lineTo(top.x - radius * .15f, top.y - radius * .056f)
    clasp.lineTo(top.x + radius * .15f, top.y - radius * .056f)
    clasp.lineTo(top.x + radius * .18f, top.y)
    clasp.lineTo(top.x + radius * .09f, top.y + radius * .16f)
    clasp.lineTo(top.x - radius * .09f, top.y + radius * .16f)
    clasp.close()
    drawPath(clasp, deep)
    drawPath(clasp, metal, style = kit.medStroke)
    drawProvaGem(kit, top + Offset(0f, radius * .044f), radius * .07f, topGlow, .95f)

    val beamHeight = radius * (.10f + alignedCount * .27f)
    drawUnitRadial(glow, top + Offset(0f, beamHeight * .55f), radius * .12f, beamHeight * .68f,
        .24f + alignedCount * .20f, BlendMode.Screen)
    drawLine(topGlow, top + Offset(0f, radius * .10f), top + Offset(0f, beamHeight), radius * .022f,
        StrokeCap.Round, alpha = .24f + alignedCount * .22f, blendMode = BlendMode.Plus)

    drawCircle(deep, radius * .19f, c)
    drawCircle(metal, radius * .17f, c, style = kit.medStroke)
    drawUnitRadial(glow, c, radius * .19f, radius * .19f, .24f + .24f * alignedCount, BlendMode.Plus)
    drawProvaGem(kit, c, radius * .113f, lerp(metal, topGlow, alignedCount / 3f), .96f)
    if (!reducedMotion && gearPulse > 0f) {
        for (i in 0 until 12) {
            val angle = i * VFX_TAU / 12f + .35f
            val spread = radius * ((if (i % 2 == 0) .47f else .72f) + (1f - gearPulse) * .12f)
            val point = c + Offset(cos(angle), sin(angle)) * spread
            drawProvaStar(kit.pathB, point, radius * .048f * gearPulse, metal, gearPulse)
        }
    }
    if (aligned) {
        val emission = if (reducedMotion) .35f else .35f + .55f * (1f - burst) * sin(burst * PI.toFloat())
        drawUnitRadial(glow, c, radius * (.41f + .65f * burst), radius * (.41f + .65f * burst), emission, BlendMode.Screen)
        for (i in 0..1) {
            drawCircle(topGlow, radius * (.28f + (i + burst) * .30f), c, style = kit.thinStroke,
                alpha = emission, blendMode = BlendMode.Plus)
        }
    }
}

internal fun DrawScope.drawSealRune(kit: Prova25DRenderKit, symbol: Int, c: Offset, radius: Float, tint: Color) {
    val path = kit.pathC
    path.rewind()
    path.moveTo(c.x - radius * .72f, c.y + radius * .46f)
    path.lineTo(c.x - radius * .27f, c.y - radius * .76f)
    path.lineTo(c.x + radius * .51f, c.y - radius * ((symbol % 3 + 1) * .23f))
    path.lineTo(c.x + radius * .68f, c.y + radius * .66f)
    path.lineTo(c.x + radius * (if (symbol % 2 == 0) -.51f else .14f), c.y + radius * .26f)
    if (symbol % 2 == 0) path.close()
    drawPath(path, Color(0xFF20171F), style = kit.stroke(radius * .22f))
    translate(0f, radius * -.06f) {
        drawPath(path, tint, style = kit.stroke(radius * .13f))
    }
}

private fun DrawScope.drawProvaStar(@Suppress("UNUSED_PARAMETER") path: Path, center: Offset, radius: Float, color: Color, alpha: Float) {
    if (radius <= 0.4f || alpha <= 0.01f) return
    val a = alpha.coerceIn(0f, 1f)
    drawCircle(color.copy(alpha = a * 0.34f), radius * 1.9f, center, blendMode = BlendMode.Screen)
    drawCircle(lerp(color, Color.White, 0.55f).copy(alpha = a * 0.88f), radius * 0.52f, center, blendMode = BlendMode.Plus)
}

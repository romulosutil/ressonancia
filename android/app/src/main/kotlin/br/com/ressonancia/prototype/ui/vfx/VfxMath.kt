package br.com.ressonancia.prototype.ui.vfx

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/**
 * Amostra espacial projetada em perspectiva 2.5D ao longo de uma trajetória Bézier.
 *
 * @property screen Posição em coordenadas de tela do elemento voador (inclui elevação de arco).
 * @property ground Ponto correspondente projetado no plano do chão para ancorar a sombra.
 * @property scale Fator de escala de perspectiva (decresce do primeiro plano até o alvo no fundo).
 * @property depthZ Profundidade normalizada (`0f` = primeiro plano junto à carta, `1f` = plano do alvo).
 * @property tangent Vetor tangente unitário na direção do movimento.
 */
internal data class VfxPoint25D(
    val screen: Offset,
    val ground: Offset,
    val scale: Float,
    val depthZ: Float,
    val tangent: Offset
)

/** Curva Back com leve overshoot ao final, ideal para elevação tátil da carta ativada. */
internal fun vfxEaseOutBack(t: Float, overshoot: Float = 1.70158f): Float {
    val u = t.coerceIn(0f, 1f) - 1f
    return 1f + (overshoot + 1f) * u * u * u + overshoot * u * u
}

/** Aceleração exponencial para disparar projéteis com sensação de arrancada e peso. */
internal fun vfxEaseInExpo(t: Float): Float {
    val u = t.coerceIn(0f, 1f)
    return if (u <= 0f) 0f else 2f.pow(10f * u - 10f)
}

/** Desaceleração exponencial rápida para ondas de choque e dispersão de faíscas no impacto. */
internal fun vfxEaseOutExpo(t: Float): Float {
    val u = t.coerceIn(0f, 1f)
    return if (u >= 1f) 1f else 1f - 2f.pow(-10f * u)
}

/** Suavização cúbica de saída para trajetórias e dissipação de halos. */
internal fun vfxEaseOutCubic(t: Float): Float {
    val u = 1f - t.coerceIn(0f, 1f)
    return 1f - u * u * u
}

/** Suavização cúbica simétrica para fitas etéreas e arcos contínuos. */
internal fun vfxEaseInOutCubic(t: Float): Float {
    val u = t.coerceIn(0f, 1f)
    return if (u < 0.5f) 4f * u * u * u else 1f - (-2f * u + 2f).pow(3) / 2f
}

/**
 * Resposta de mola subamortecida para números flutuantes: salta rápido acima de `1f`
 * e assenta suavemente em `1f` sem vibrar em excesso.
 */
internal fun vfxSpringPop(t: Float, frequency: Float = 13.5f, damping: Float = 5.4f): Float {
    val u = t.coerceIn(0f, 1f)
    if (u <= 0f) return 0f
    if (u >= 1f) return 1f
    val decay = exp(-damping * u)
    val wave = cos(frequency * u) + (damping / frequency) * sin(frequency * u)
    return (1f - decay * wave).coerceAtLeast(0f)
}

/**
 * Flash nítido de 2 frames (~34 ms a 60 fps) imediatamente após o contato do golpe.
 * Mantém pico no primeiro frame e cai linearmente no segundo.
 */
internal fun vfxTwoFrameFlash(elapsedSinceImpactMs: Float, windowMs: Float = 34f): Float {
    if (elapsedSinceImpactMs < 0f || elapsedSinceImpactMs > windowMs || windowMs <= 0f) return 0f
    return (1f - elapsedSinceImpactMs / windowMs).coerceIn(0f, 1f)
}

/** Escala de profundidade 2.5D interpolada do primeiro plano (`z = 0`) ao plano de fundo (`z = 1`). */
internal fun vfxPerspectiveScale(depthZ: Float, nearScale: Float = 1.08f, farScale: Float = 0.62f): Float {
    val z = depthZ.coerceIn(0f, 1f)
    return nearScale + (farScale - nearScale) * z
}

/** Avalia um ponto em uma curva Bézier quadrática `P0 -> P1 -> P2`. */
internal fun vfxQuadraticBezier(p0: Offset, p1: Offset, p2: Offset, t: Float): Offset {
    val u = t.coerceIn(0f, 1f)
    val inv = 1f - u
    return Offset(
        x = inv * inv * p0.x + 2f * inv * u * p1.x + u * u * p2.x,
        y = inv * inv * p0.y + 2f * inv * u * p1.y + u * u * p2.y
    )
}

/** Tangente unitária da curva Bézier quadrática em `t`. */
internal fun vfxQuadraticTangent(p0: Offset, p1: Offset, p2: Offset, t: Float): Offset {
    val u = t.coerceIn(0f, 1f)
    val dx = 2f * (1f - u) * (p1.x - p0.x) + 2f * u * (p2.x - p1.x)
    val dy = 2f * (1f - u) * (p1.y - p0.y) + 2f * u * (p2.y - p1.y)
    val len = hypot(dx, dy).coerceAtLeast(1e-4f)
    return Offset(dx / len, dy / len)
}

/** Avalia um ponto em uma curva Bézier cúbica `P0 -> P1 -> P2 -> P3`. */
internal fun vfxCubicBezier(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = t.coerceIn(0f, 1f)
    val inv = 1f - u
    val inv2 = inv * inv
    val u2 = u * u
    return Offset(
        x = inv2 * inv * p0.x + 3f * inv2 * u * p1.x + 3f * inv * u2 * p2.x + u2 * u * p3.x,
        y = inv2 * inv * p0.y + 3f * inv2 * u * p1.y + 3f * inv * u2 * p2.y + u2 * u * p3.y
    )
}

/** Tangente unitária da curva Bézier cúbica em `t`. */
internal fun vfxCubicTangent(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = t.coerceIn(0f, 1f)
    val inv = 1f - u
    val dx = 3f * inv * inv * (p1.x - p0.x) + 6f * inv * u * (p2.x - p1.x) + 3f * u * u * (p3.x - p2.x)
    val dy = 3f * inv * inv * (p1.y - p0.y) + 6f * inv * u * (p2.y - p1.y) + 3f * u * u * (p3.y - p2.y)
    val len = hypot(dx, dy).coerceAtLeast(1e-4f)
    return Offset(dx / len, dy / len)
}

/**
 * Amostra completa em perspectiva 2.5D de um projétil que parte da carta/ator até o alvo.
 * Combina arco Bézier elevado, projeção no chão e redução gradual no eixo Z.
 */
internal fun vfxArcSample25D(
    origin: Offset,
    target: Offset,
    groundOriginY: Float,
    groundTargetY: Float,
    t: Float,
    arcHeightPx: Float,
    lateralBendPx: Float
): VfxPoint25D {
    val u = t.coerceIn(0f, 1f)
    val depth = vfxEaseOutCubic(u)
    val mid = Offset((origin.x + target.x) * 0.5f + lateralBendPx, (origin.y + target.y) * 0.5f - arcHeightPx)
    val screen = vfxQuadraticBezier(origin, mid, target, u)
    val tangent = vfxQuadraticTangent(origin, mid, target, u)
    val groundStart = Offset(origin.x, groundOriginY)
    val groundEnd = Offset(target.x, groundTargetY)
    val groundControl = Offset((origin.x + target.x) * 0.5f + lateralBendPx * 0.55f, (groundOriginY + groundTargetY) * 0.5f)
    val ground = vfxQuadraticBezier(groundStart, groundControl, groundEnd, u)
    val scale = vfxPerspectiveScale(depth)
    return VfxPoint25D(
        screen = screen,
        ground = ground,
        scale = scale,
        depthZ = depth,
        tangent = tangent
    )
}

/** Valor determinístico em `0f..1f` para variar partículas sem alterar o RNG mecânico. */
internal fun vfxHashUnit(seed: Int, index: Int, salt: Int): Float {
    var h = seed xor (index * 0x45d9f3b) xor (salt * 0x27d4eb2d)
    h = (h xor (h ushr 16)) * 0x45d9f3b
    h = (h xor (h ushr 16)) * 0x45d9f3b
    h = h xor (h ushr 16)
    return ((h and 0x7FFFFFFF) % 10_000) / 10_000f
}

internal fun vfxLerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)

internal const val VFX_TAU = (2.0 * PI).toFloat()

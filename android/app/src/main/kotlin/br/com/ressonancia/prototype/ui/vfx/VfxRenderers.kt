package br.com.ressonancia.prototype.ui.vfx

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import br.com.ressonancia.prototype.ui.BATTLE_REVEAL_END
import br.com.ressonancia.prototype.ui.battleBeatAt
import br.com.ressonancia.prototype.ui.battlePulseAt
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Brilho dourado perimetral e pulso de ativação sobre a carta em destaque no palco.
 * Durante a antecipação (`0f..0.44f`), um feixe dourado varre a moldura e motes luminosos
 * suaves nascem nos cantos sem bloquear ou esconder a arte ilustrada da carta.
 */
internal fun Modifier.vfxActiveCardGoldPulse(
    active: Boolean,
    progress: () -> Float,
    accentTint: Color = VfxPalette.CardGold,
    reducedMotion: Boolean = false
): Modifier {
    if (!active) return this
    return drawWithCache {
        val corner = CornerRadius(8.dp.toPx())
        val outerStroke = Stroke(4.5.dp.toPx())
        val innerStroke = Stroke(1.4.dp.toPx())
        val sweepBrush = Brush.radialGradient(
            0f to VfxPalette.CardGoldHot.copy(alpha = 0.72f),
            0.42f to accentTint.copy(alpha = 0.44f),
            1f to Color.Transparent,
            center = Offset.Zero,
            radius = 1f
        )
        val cornerBloom = Brush.radialGradient(
            0f to VfxPalette.CardGoldHot.copy(alpha = 0.85f),
            0.34f to accentTint.copy(alpha = 0.42f),
            1f to Color.Transparent,
            center = Offset.Zero,
            radius = 1f
        )
        onDrawWithContent {
            drawContent()
            val p = progress().coerceIn(0f, 1f)
            val pulseWindow = if (reducedMotion) .6f else 1f - (p / .56f).coerceIn(0f, 1f)
            if (pulseWindow <= .01f) return@onDrawWithContent
            if (reducedMotion) {
                drawRoundRect(
                    color = accentTint.copy(alpha = 0.36f),
                    cornerRadius = corner,
                    style = innerStroke
                )
                return@onDrawWithContent
            }

            val sweep = (p / BATTLE_REVEAL_END.coerceAtLeast(0.18f)).coerceIn(0f, 1.8f)
            val beamCenter = Offset(
                x = size.width * (-0.25f + sweep * 0.85f),
                y = size.height * (1.10f - sweep * 0.68f)
            )
            drawUnitRadial(sweepBrush, beamCenter, size.width * .68f, size.height * .48f, pulseWindow * .36f, BlendMode.Screen)
            drawRoundRect(accentTint, cornerRadius = corner, style = outerStroke, alpha = pulseWindow * .20f, blendMode = BlendMode.Screen)
            drawRoundRect(VfxPalette.CardGoldHot, cornerRadius = corner, style = innerStroke, alpha = pulseWindow * .46f, blendMode = BlendMode.Screen)
            val glintAlpha = sin(pulseWindow * PI.toFloat()).coerceIn(0f, 1f)
            val inset = 4.dp.toPx()
            for (i in 0..3) {
                val c = Offset(if (i % 2 == 0) inset else size.width - inset, if (i < 2) inset else size.height - inset)
                val r = (5.5f + 3.0f * sin(p * 12f + i * 1.4f)).dp.toPx() * glintAlpha
                if (r > 0.5f) {
                    drawUnitRadial(cornerBloom, c, r * 1.5f, r * 1.5f, glintAlpha * 0.58f, BlendMode.Screen)
                    drawUnitRadial(cornerBloom, c, r * 0.55f, r * 0.55f, glintAlpha * 0.72f, BlendMode.Plus)
                }
            }
        }
    }
}

/** Desenha qualquer [VfxCue] na camada de sobreposição do palco. */
internal fun DrawScope.drawVfxCue(cue: VfxCue, kit: VfxRenderKit) {
    when (cue.kind) {
        VfxEffectKind.RHEN_FLAME_STRIKE -> drawRhenFlameStrike(cue, kit)
        VfxEffectKind.ILSA_RESONANCE_WAVE -> drawIlsaResonanceWave(cue, kit)
        VfxEffectKind.DUET_RESONANCE -> drawDuetResonance(cue, kit)
        VfxEffectKind.ENEMY_BEAST_CLAW, VfxEffectKind.ENEMY_HEAVY_SLAM,
        VfxEffectKind.ENEMY_BOSS_CLEAVE -> drawCameraStrike(cue, kit)
        VfxEffectKind.ILSA_CRYSTAL -> drawCrystalStrike(cue, kit)
        VfxEffectKind.BRIDGE_TRANSFER -> drawBridgeArc(cue, kit)
        VfxEffectKind.RANK_ARRIVAL -> drawRankConvergence(cue, kit)
        VfxEffectKind.GUARD_SHIELD -> drawGuardShieldVfx(cue, kit)
        VfxEffectKind.HEAL_RESTORE -> drawHealRestoreVfx(cue, kit)
        VfxEffectKind.VICTORY_CELEBRATION -> drawVictoryCelebrationVfx(cue, kit)
        VfxEffectKind.SEQUENCE_COMPLETE -> drawSequenceCompleteVfx(cue, kit)
        VfxEffectKind.BLOW_BROKEN -> drawBlowBroken(cue, kit)
    }
}

/**
 * Efeito 1 — Rhen (Ataque Flamejante 2.5D):
 * - Voo em arco Bézier com fita afilada de chama, escala Z decrescente, sombra no chão e brasas suaves.
 * - Impacto térmico por AGSL (sem estouro em branco chapado), lâmina crescente pintada, onda térmica no piso e faíscas afiladas.
 */
internal fun DrawScope.drawRhenFlameStrike(cue: VfxCue, kit: VfxRenderKit) {
    val p = cue.progress.coerceIn(0f, 1f)
    val impact = cue.impactProgress
    val dp = kit.density
    val sideSign = if (cue.origin.x <= cue.target.x) 1f else -1f
    val arcHeight = maxOf(56f * dp, (cue.origin.y - cue.target.y) * 0.24f)
    val lateralBend = sideSign * 34f * dp

    if (!cue.reducedMotion && p < impact) {
        val rawFlight = (p / impact).coerceIn(0f, 1f)
        val flightT = (rawFlight * 0.48f + vfxEaseInExpo(rawFlight) * 0.52f).coerceIn(0f, 1f)
        val head = vfxArcSample25D(
            origin = cue.origin,
            target = cue.target,
            groundOriginY = cue.groundOriginY,
            groundTargetY = cue.groundTargetY,
            t = flightT,
            arcHeightPx = arcHeight,
            lateralBendPx = lateralBend
        )

        val elevation = (head.ground.y - head.screen.y).coerceAtLeast(0f)
        val shadowShrink = 1f / (1f + elevation * 0.0045f)
        val shadowRx = 26f * dp * head.scale * shadowShrink
        drawUnitRadial(kit.floorShadow, head.ground, shadowRx, shadowRx * 0.30f, 0.72f * shadowShrink)

        // Fita afilada de fogo (zero largura na cauda, volume na cabeça).
        drawBezierFlameTrail(
            cue = cue,
            kit = kit,
            headT = flightT,
            arcHeight = arcHeight,
            lateralBend = lateralBend
        )

        // Cabeça do projétil flamejante em camadas suaves (sem branco sólido estourado).
        val headRadius = 21f * dp * head.scale
        drawUnitRadial(kit.emberAura, head.screen, headRadius * 1.55f, headRadius * 1.40f, 0.58f, BlendMode.Screen)
        drawUnitRadial(kit.flameRadial, head.screen, headRadius * 0.92f, headRadius * 0.88f, 0.76f, BlendMode.Screen)
        drawUnitRadial(kit.softMoteEmber, head.screen, headRadius * 0.52f, headRadius * 0.48f, 0.85f, BlendMode.Plus)

        // Brasas e faíscas direcionais soltas ao longo do rastro.
        for (i in 0 until 16) {
            val trailAge = (i / 16f) * 0.36f
            val sampleT = (flightT - trailAge * (0.35f + 0.65f * flightT)).coerceAtLeast(0f)
            if (sampleT <= 0.01f && flightT < 0.08f) continue
            val pt = vfxArcSample25D(
                cue.origin, cue.target, cue.groundOriginY, cue.groundTargetY,
                sampleT, arcHeight, lateralBend
            )
            val jitterX = (vfxHashUnit(cue.seed, i, 1) - 0.5f) * 26f * dp * pt.scale * (0.4f + trailAge * 2.2f)
            val jitterY = (vfxHashUnit(cue.seed, i, 2) - 0.5f) * 22f * dp * pt.scale - trailAge * 28f * dp
            val pos = pt.screen + Offset(jitterX, jitterY)
            val sparkLen = (7f + 10f * vfxHashUnit(cue.seed, i, 3)) * dp * pt.scale
            val fade = (1f - trailAge / 0.36f).coerceIn(0f, 1f)
            drawSoftLightMote(
                kit = kit,
                center = pos,
                radius = (2.6f + 1.8f * vfxHashUnit(cue.seed, i, 7)) * dp * pt.scale,
                radialBrush = kit.softMoteEmber,
                coreColor = VfxPalette.RhenCore,
                alpha = fade * 0.85f,
                streak = -pt.tangent * sparkLen
            )
        }
        return
    }

    // --- Fase de Impacto (0.56 .. 1.00) ---
    val count = if (cue.reducedMotion) 1 else cue.hitCount.coerceIn(1, 4)
    val beat = battleBeatAt(p, count).coerceAtLeast(0)
    val rawPulse = if (cue.reducedMotion) 0.72f else battlePulseAt(p, beat, count)
    if (rawPulse <= 0.005f && cue.flashStrength <= 0.005f) return

    val hitCenter = cue.target + Offset(
        x = if (cue.reducedMotion) 0f else (if (beat % 2 == 0) 1f else -1f) * 7f * dp * (beat % 2),
        y = 0f
    )
    val footing = Offset(hitCenter.x, cue.groundTargetY)
    val impactRadius = (if (cue.emphasized) 48f else 36f) * dp * (1f + beat * 0.08f)

    // Sombra quente/escura de contato no piso.
    drawUnitRadial(kit.floorShadow, footing, impactRadius * 1.1f, impactRadius * 0.28f, rawPulse * 0.55f)

    // Onda térmica orgânica no piso 2.5D (substitui drawOval branco chapado).
    val shockT = if (cue.reducedMotion) 0.4f else vfxEaseOutExpo(1f - rawPulse)
    val shockRx = impactRadius * (0.65f + shockT * 1.30f)
    kit.drawArcaneRingOrFallback(
        scope = this,
        center = footing,
        rx = shockRx,
        ry = shockRx * 0.34f,
        rotation = beat * 0.8f + shockT * 1.2f,
        alpha = rawPulse * 0.72f,
        primary = VfxPalette.RhenMid,
        secondary = VfxPalette.RhenCore
    )

    // Shader AGSL de impacto térmico orgânico (API 33+ HW) ou fallback em gradiente radial.
    kit.drawFlameShaderOrFallback(
        scope = this,
        center = hitCenter,
        radius = impactRadius * 1.18f,
        clock = (1f - rawPulse) * 1.4f + beat * 0.35f,
        pulse = rawPulse
    )

    // Impacto pintado em camadas: explosão de brasa + arco de corte flamejante varrido.
    val sprites = kit.sprites
    val slashSide = if (beat % 2 == 0) sideSign else -sideSign
    val slashAngle = (-22f + (1f - rawPulse) * 28f) * slashSide
    if (sprites != null) {
        val age = (1f - rawPulse).coerceIn(0f, 1f)
        val burstScale = 2.15f + 0.55f * vfxEaseOutExpo(age)
        drawVfxSprite(
            image = sprites.emberBurst,
            center = hitCenter,
            widthPx = impactRadius * burstScale,
            rotationDeg = beat * 38f + slashSide * 12f,
            flipX = slashSide,
            alpha = rawPulse * 0.88f,
            blendMode = BlendMode.SrcOver
        )
        drawVfxSprite(
            image = sprites.emberBurst,
            center = hitCenter,
            widthPx = impactRadius * burstScale * 0.92f,
            rotationDeg = beat * 38f + slashSide * 12f,
            flipX = slashSide,
            alpha = rawPulse * 0.44f,
            blendMode = BlendMode.Screen
        )
    }
    drawFlameSlashArc(
        kit = kit,
        center = hitCenter,
        radius = impactRadius * 1.38f,
        side = slashSide,
        angleDeg = slashAngle,
        pulse = rawPulse
    )

    // Flash direcional suave com faíscas pintadas (sem linhas-bastão artificiais).
    if (!cue.reducedMotion && cue.flashStrength > 0.01f) {
        val f = cue.flashStrength.coerceIn(0f, 1f)
        drawUnitRadial(kit.flameRadial, hitCenter, impactRadius * 1.35f, impactRadius * 0.96f, f * 0.48f, BlendMode.Screen)
        if (sprites != null) {
            drawVfxSprite(
                image = sprites.hitSparks,
                center = hitCenter,
                widthPx = impactRadius * (2.05f + 0.35f * (1f - rawPulse)),
                rotationDeg = slashAngle * 0.6f,
                flipX = slashSide,
                alpha = f * 0.72f,
                blendMode = BlendMode.Screen
            )
        }
    }

    // Fumaça residual + brasas orgânicas dispersas (sem fileira geométrica de pontos).
    if (!cue.reducedMotion) {
        val age = (1f - rawPulse).coerceIn(0f, 1f)
        val expAge = vfxEaseOutExpo(age)
        val residual = ((p - impact) / (1f - impact)).coerceIn(0f, 1f)
        val smoke = hitCenter + Offset(-13f * sideSign * dp, (-9f - 36f * residual) * dp)
        drawUnitRadial(
            kit.floorShadow, smoke, impactRadius * (.49f + residual), impactRadius * (.51f + residual),
            sin(residual * PI.toFloat()) * .36f
        )
        val sparkCount = if (sprites != null) 8 else 14
        for (i in 0 until sparkCount) {
            val baseAngle = vfxHashUnit(cue.seed + beat * 31, i, 4) * VFX_TAU
            val speed = impactRadius * (0.55f + 1.25f * vfxHashUnit(cue.seed + beat * 31, i, 5))
            val vx = cos(baseAngle) * speed
            val vy = sin(baseAngle) * speed * 0.78f - 22f * dp
            val pos = Offset(
                x = hitCenter.x + vx * expAge,
                y = hitCenter.y + vy * expAge + 32f * dp * age * age
            )
            val sparkAlpha = rawPulse * (0.45f + 0.45f * vfxHashUnit(cue.seed, i, 6))
            drawSoftLightMote(
                kit = kit,
                center = pos,
                radius = (1.8f + 1.5f * vfxHashUnit(cue.seed, i, 9)) * dp,
                radialBrush = kit.softMoteEmber,
                coreColor = VfxPalette.RhenCore,
                alpha = sparkAlpha
            )
        }
    }
}

private fun DrawScope.drawBezierFlameTrail(
    cue: VfxCue,
    kit: VfxRenderKit,
    headT: Float,
    arcHeight: Float,
    lateralBend: Float
) {
    val tailT = (headT - 0.40f).coerceAtLeast(0f)
    if (headT - tailT < 0.02f) return
    val dp = kit.density
    val segments = 14
    val outer = kit.ribbonPath
    val core = kit.primaryPath
    outer.rewind()
    core.rewind()
    for (s in 0..segments) {
        val local = s / segments.toFloat()
        val u = vfxLerp(tailT, headT, local)
        val pt = vfxArcSample25D(cue.origin, cue.target, cue.groundOriginY, cue.groundTargetY, u, arcHeight, lateralBend)
        val normal = Offset(-pt.tangent.y, pt.tangent.x)
        // Afilamento orgânico: 0 na ponta traseira, crescendo até a cabeça.
        val taper = local * local * sin((0.12f + 0.88f * local) * PI.toFloat() * 0.65f)
        val halfW = 7.5f * dp * pt.scale * taper
        val top = pt.screen + normal * halfW
        if (s == 0) {
            outer.moveTo(top.x, top.y)
            core.moveTo(pt.screen.x, pt.screen.y)
        } else {
            outer.lineTo(top.x, top.y)
            core.lineTo(pt.screen.x, pt.screen.y)
        }
    }
    for (s in segments downTo 0) {
        val local = s / segments.toFloat()
        val u = vfxLerp(tailT, headT, local)
        val pt = vfxArcSample25D(cue.origin, cue.target, cue.groundOriginY, cue.groundTargetY, u, arcHeight, lateralBend)
        val normal = Offset(-pt.tangent.y, pt.tangent.x)
        val taper = local * local * sin((0.12f + 0.88f * local) * PI.toFloat() * 0.65f)
        val halfW = 7.5f * dp * pt.scale * taper
        val bottom = pt.screen - normal * halfW
        outer.lineTo(bottom.x, bottom.y)
    }
    outer.close()
    drawPath(outer, VfxPalette.RhenEdge, alpha = 0.46f, blendMode = BlendMode.Screen)
    drawPath(outer, VfxPalette.RhenMid, alpha = 0.54f, blendMode = BlendMode.Screen)
    drawPath(core, VfxPalette.RhenCore, alpha = 0.68f, style = kit.thinStroke, blendMode = BlendMode.Plus)
}

private fun DrawScope.drawFlameSlashArc(
    kit: VfxRenderKit,
    center: Offset,
    radius: Float,
    side: Float,
    angleDeg: Float,
    pulse: Float
) {
    val sprites = kit.sprites
    if (sprites != null) {
        val sweep = (0.38f + 0.62f * vfxEaseOutExpo((1f - pulse) * 1.9f)).coerceIn(0f, 1f)
        val w = radius * 2.45f
        val h = radius * 2.15f
        drawVfxSweepSprite(
            image = sprites.flameSlash,
            center = center,
            widthPx = w,
            heightPx = h,
            sweep = sweep,
            rotationDeg = angleDeg,
            flipX = side,
            alpha = pulse * 0.92f,
            blendMode = BlendMode.SrcOver
        )
        drawVfxSweepSprite(
            image = sprites.flameSlash,
            center = center,
            widthPx = w,
            heightPx = h,
            sweep = sweep,
            rotationDeg = angleDeg,
            flipX = side,
            alpha = pulse * 0.56f,
            blendMode = BlendMode.Screen
        )
        return
    }
    val body = kit.secondaryPath
    val innerEdge = kit.primaryPath
    translate(center.x, center.y) {
        rotate(angleDeg * side, Offset.Zero) {
            scale(radius * side, radius, Offset.Zero) {
                body.rewind()
                body.moveTo(-1.05f, 0.46f)
                body.cubicTo(-0.18f, 0.86f, 0.78f, 0.28f, 0.98f, -0.78f)
                body.cubicTo(0.68f, 0.14f, -0.08f, 0.68f, -1.05f, 0.46f)
                body.close()

                innerEdge.rewind()
                innerEdge.moveTo(-0.92f, 0.48f)
                innerEdge.cubicTo(-0.16f, 0.80f, 0.74f, 0.24f, 0.92f, -0.66f)
                innerEdge.cubicTo(0.66f, 0.16f, -0.10f, 0.70f, -0.92f, 0.48f)
                innerEdge.close()

                drawPath(body, kit.slashGradientRhen, alpha = pulse * 0.62f, blendMode = BlendMode.Screen)
                drawPath(innerEdge, kit.slashGradientRhen, alpha = pulse * 0.76f, blendMode = BlendMode.Plus)
            }
        }
    }
}

/**
 * Efeito 2 — Ilsa (Onda de Ressonância Etérea 2.5D):
 * - 3 fitas translúcidas fluidas (ribbons) em curvas Bézier cúbicas 2.5D com espessura afilada.
 * - Onda de distorção (AGSL API 33+ / fallback radial) + anéis orgânicos FBM no plano 2.5D.
 * - Motes bokeh luminosos (#7DF9FF e #FFD700) envolvendo o inimigo ou aliado.
 */
internal fun DrawScope.drawIlsaResonanceWave(cue: VfxCue, kit: VfxRenderKit) {
    val p = cue.progress.coerceIn(0f, 1f)
    val dp = kit.density
    val impact = cue.impactProgress
    val footing = Offset(cue.target.x, cue.groundTargetY)
    val baseRadius = (if (cue.emphasized) 44f else 34f) * dp
    val dir = cue.target - cue.origin
    val dist = hypot(dir.x, dir.y)
    val hasTravel = !cue.reducedMotion && dist > 14f * dp

    if (hasTravel) {
        val travelProgress = vfxEaseInOutCubic((p / (impact + 0.18f)).coerceIn(0f, 1f))
        val fadeOut = if (p <= impact) 1f else (1f - (p - impact) / (1f - impact)).coerceIn(0f, 1f)
        val reach = travelProgress
        for (ribbonIdx in 0 until 3) {
            val isGold = ribbonIdx == 1
            val waveSign = when (ribbonIdx) {
                0 -> -1f
                1 -> 1f
                else -> -0.55f
            }
            val c1 = Offset(
                x = vfxLerp(cue.origin.x, cue.target.x, 0.30f) + waveSign * (44f + ribbonIdx * 14f) * dp,
                y = vfxLerp(cue.origin.y, cue.target.y, 0.25f) - (38f + ribbonIdx * 10f) * dp
            )
            val c2 = Offset(
                x = vfxLerp(cue.origin.x, cue.target.x, 0.72f) - waveSign * (36f + ribbonIdx * 11f) * dp,
                y = vfxLerp(cue.origin.y, cue.target.y, 0.78f) - (16f + ribbonIdx * 8f) * dp
            )
            val maxWidth = (if (isGold) 6.5f else 9.5f) * dp
            drawCubicRibbon25D(
                kit = kit,
                p0 = cue.origin,
                p1 = c1,
                p2 = c2,
                p3 = cue.target,
                startT = (reach - .58f - ribbonIdx * .046f).coerceAtLeast(0f),
                endT = (reach - ribbonIdx * .046f * sin(reach * PI.toFloat())).coerceAtLeast(0f),
                maxHalfWidth = maxWidth,
                outerColor = if (isGold) VfxPalette.IlsaGold else VfxPalette.IlsaCyan,
                coreColor = if (isGold) VfxPalette.CardGoldHot else VfxPalette.IlsaCore,
                alpha = (0.76f - ribbonIdx * 0.12f) * fadeOut
            )
        }
        val tipPt = vfxArcSample25D(
            cue.origin, cue.target, cue.groundOriginY, cue.groundTargetY,
            travelProgress, 34f * dp, 0f
        )
        drawUnitRadial(kit.etherealRadial, tipPt.ground, 20f * dp * tipPt.scale, 6f * dp * tipPt.scale, 0.42f * fadeOut, BlendMode.Screen)
    }

    val arrivalPulse = when {
        cue.reducedMotion -> 0.74f
        p < impact -> ((p - impact * 0.45f) / (impact * 0.55f)).coerceIn(0f, 1f) * 0.52f
        else -> (1f - (p - impact) / (1f - impact)).coerceIn(0f, 1f)
    }
    if (arrivalPulse <= 0.01f) return

    val expand = if (cue.reducedMotion) 0.35f else vfxEaseOutExpo(1f - arrivalPulse)
    val rx = baseRadius * (0.85f + expand * 0.85f)
    val ry = rx * 0.36f

    kit.drawEtherealShaderOrFallback(
        scope = this,
        center = cue.target,
        rx = baseRadius * (0.95f + expand * 0.72f),
        ry = baseRadius * (0.85f + expand * 0.62f),
        clock = p * 2.8f,
        pulse = arrivalPulse
    )

    drawRunicOrbit25D(
        kit = kit,
        center = footing,
        rx = rx,
        ry = ry,
        rotation = p * 1.45f,
        alpha = arrivalPulse,
        cyanTint = VfxPalette.IlsaCyan,
        goldTint = VfxPalette.IlsaGold
    )

    val sprites = kit.sprites
    if (sprites != null) {
        val auraSpan = baseRadius * (2.55f + expand * 1.15f)
        drawVfxSprite(
            image = sprites.arcaneAura,
            center = cue.target,
            widthPx = auraSpan,
            rotationDeg = p * 110f,
            alpha = arrivalPulse * 0.72f,
            blendMode = BlendMode.Screen,
            tint = VfxPalette.IlsaCyan
        )
        drawVfxSprite(
            image = sprites.arcaneAura,
            center = cue.target,
            widthPx = auraSpan * 0.74f,
            rotationDeg = -p * 85f,
            flipX = -1f,
            alpha = arrivalPulse * 0.44f,
            blendMode = BlendMode.Screen,
            tint = VfxPalette.IlsaGold
        )
    } else if (!cue.reducedMotion) {
        val swirlOffset = sin(p * 8f) * 8f * dp
        drawCubicRibbon25D(
            kit = kit,
            p0 = cue.target + Offset(-baseRadius * 0.95f, 10f * dp),
            p1 = cue.target + Offset(-baseRadius * 0.45f, -baseRadius * 0.75f + swirlOffset),
            p2 = cue.target + Offset(baseRadius * 0.45f, baseRadius * 0.55f - swirlOffset),
            p3 = cue.target + Offset(baseRadius * 0.95f, -12f * dp),
            startT = 0f,
            endT = 1f,
            maxHalfWidth = 5.5f * dp,
            outerColor = VfxPalette.IlsaCyan,
            coreColor = VfxPalette.IlsaCore,
            alpha = arrivalPulse * 0.74f
        )
    }

    val dustCount = when {
        cue.reducedMotion -> 6
        sprites != null -> 9
        else -> 18
    }
    for (i in 0 until dustCount) {
        val orbit = i * 2.399963f + p * 3.8f
        val lift = if (cue.reducedMotion) 0.35f else (p * 0.95f + vfxHashUnit(cue.seed, i, 8) * 0.35f) % 1f
        val radial = baseRadius * (0.38f + 0.75f * vfxHashUnit(cue.seed, i, 9)) * (0.8f + 0.35f * sin(lift * PI.toFloat()))
        val pos = Offset(
            x = cue.target.x + cos(orbit) * radial,
            y = footing.y - lift * baseRadius * 1.75f + sin(orbit) * radial * 0.28f
        )
        val isGold = i % 3 == 0
        val moteRadius = (2.6f + 3.0f * vfxHashUnit(cue.seed, i, 10)) * dp * (0.65f + 0.35f * arrivalPulse)
        val moteAlpha = arrivalPulse * sin(lift.coerceIn(0.05f, 0.95f) * PI.toFloat())
        drawSoftLightMote(
            kit = kit,
            center = pos,
            radius = moteRadius,
            radialBrush = if (isGold) kit.softMoteGold else kit.softMoteCyan,
            coreColor = if (isGold) VfxPalette.CardGoldHot else VfxPalette.IlsaCore,
            alpha = moteAlpha
        )
    }
}

/**
 * Ressonância Dupla: combina o arco flamejante de Rhen e as fitas etéreas de Ilsa
 * convergindo no alvo com detonação mista dourada/ciano/brasa.
 */
internal fun DrawScope.drawDuetResonance(cue: VfxCue, kit: VfxRenderKit) {
    if (!cue.reducedMotion) {
        val episode = sin(cue.progress * PI.toFloat())
        drawRect(Color.Black, alpha = .22f * episode)
        drawUnitRadial(kit.goldRadial, cue.target, size.width * .62f, size.height * .33f, episode * .36f, BlendMode.Screen)
    }
    val secondary = cue.secondaryOrigin ?: cue.origin
    drawRhenFlameStrike(cue.copy(emphasized = true), kit)
    drawIlsaResonanceWave(cue.copy(origin = secondary, emphasized = true), kit)
}

/** Efeito visual de Guarda / Escudo com cúpula luminosa AGSL, anel orgânico no piso e motes ascendentes. */
internal fun DrawScope.drawGuardShieldVfx(cue: VfxCue, kit: VfxRenderKit) {
    val p = cue.progress.coerceIn(0f, 1f)
    val dp = kit.density
    val dist = hypot(cue.target.x - cue.origin.x, cue.target.y - cue.origin.y)
    if (!cue.reducedMotion && dist > 18f * dp && p < cue.impactProgress) {
        val travel = vfxEaseInOutCubic((p / cue.impactProgress).coerceIn(0f, 1f))
        drawCubicRibbon25D(
            kit = kit,
            p0 = cue.origin,
            p1 = Offset(vfxLerp(cue.origin.x, cue.target.x, 0.35f), minOf(cue.origin.y, cue.target.y) - 42f * dp),
            p2 = Offset(vfxLerp(cue.origin.x, cue.target.x, 0.70f), minOf(cue.origin.y, cue.target.y) - 24f * dp),
            p3 = cue.target,
            startT = (travel - 0.55f).coerceAtLeast(0f),
            endT = travel,
            maxHalfWidth = 6.5f * dp,
            outerColor = VfxPalette.GuardGlow,
            coreColor = VfxPalette.GuardGainText,
            alpha = 0.80f
        )
    }

    val pulse = if (cue.reducedMotion) 0.72f else {
        if (p < cue.impactProgress) (p / cue.impactProgress).coerceIn(0f, 1f) * 0.45f
        else (1f - (p - cue.impactProgress) / (1f - cue.impactProgress)).coerceIn(0f, 1f)
    }
    if (pulse <= 0.01f) return

    val age = if (cue.reducedMotion) 0.35f else ((p - cue.impactProgress) / (1f - cue.impactProgress)).coerceIn(0f, 1f)
    val r = (28f + (1f - pulse) * 10f) * dp
    kit.drawWardBarrierOrFallback(
        scope = this,
        center = cue.target,
        rx = r * 1.25f,
        ry = r * 1.15f,
        age = age,
        pulse = pulse,
        fullBlock = true
    )
    kit.sprites?.let { sprites ->
        drawVfxSprite(
            image = sprites.arcaneAura,
            center = cue.target,
            widthPx = r * 2.55f,
            rotationDeg = p * 84f,
            alpha = pulse * 0.56f,
            blendMode = BlendMode.Screen,
            tint = VfxPalette.GuardGlow
        )
    }
    drawRunicOrbit25D(
        kit = kit,
        center = cue.target + Offset(0f, r * 0.65f),
        rx = r * 1.25f,
        ry = r * 0.36f,
        rotation = p * 1.1f,
        alpha = pulse * 0.80f,
        cyanTint = VfxPalette.GuardGlow,
        goldTint = VfxPalette.GuardGainText
    )

    if (!cue.reducedMotion) {
        for (i in 0 until 8) {
            val angle = i * (VFX_TAU / 8f) + p * 2.2f
            val lift = ((1f - pulse) + i * 0.12f) % 1f
            val pos = Offset(
                x = cue.target.x + cos(angle) * r * 0.85f,
                y = cue.target.y + r * 0.5f - lift * r * 1.5f
            )
            drawSoftLightMote(kit, pos, 3.0f * dp, kit.softMoteGuard, VfxPalette.GuardGainText, pulse * 0.80f)
        }
    }
}

/** Efeito visual de Cura / Recuperação com coluna esmeralda e motes bokeh ascendentes suaves. */
internal fun DrawScope.drawHealRestoreVfx(cue: VfxCue, kit: VfxRenderKit) {
    val p = cue.progress.coerceIn(0f, 1f)
    val dp = kit.density
    val pulse = if (cue.reducedMotion) 0.72f else sin(p * PI.toFloat()).coerceIn(0f, 1f)
    if (pulse <= 0.01f) return
    val r = 28f * dp
    drawUnitRadial(kit.healRadial, cue.target, r * 1.35f, r * 1.65f, pulse * 0.72f, BlendMode.Screen)
    drawRunicOrbit25D(
        kit = kit,
        center = cue.target + Offset(0f, r * 0.72f),
        rx = r * 1.15f,
        ry = r * 0.32f,
        rotation = -p * 1.3f,
        alpha = pulse * 0.82f,
        cyanTint = VfxPalette.HealGlow,
        goldTint = VfxPalette.CardGold
    )
    val count = if (cue.reducedMotion) 5 else 14
    for (i in 0 until count) {
        val phase = (p + i * 0.17f) % 1f
        val x = cue.target.x + sin(phase * VFX_TAU + i) * r * 0.72f
        val y = cue.target.y + r * 0.7f - phase * r * 1.9f
        val moteR = (2.6f + (i % 3) * 1.1f) * dp
        val isGold = i % 3 == 0
        drawSoftLightMote(
            kit = kit,
            center = Offset(x, y),
            radius = moteR,
            radialBrush = if (isGold) kit.softMoteGold else kit.softMoteHeal,
            coreColor = if (isGold) VfxPalette.CardGoldHot else VfxPalette.HealText,
            alpha = pulse * sin(phase * PI.toFloat())
        )
    }
}

/**
 * Celebração visual de Vitória com atmosfera volumétrica AGSL (God Rays sem bordas retas),
 * piscina de luz quente no piso das ruínas e motes bokeh dourados/âmbar com paralaxe de profundidade.
 */
internal fun DrawScope.drawVictoryCelebrationVfx(cue: VfxCue, kit: VfxRenderKit) {
    val p = cue.progress.coerceIn(0f, 1f)
    val dp = kit.density
    val center = cue.target
    val floorCenter = Offset(center.x, cue.groundTargetY)
    val entryFade = if (cue.emphasized && !cue.reducedMotion) (p / 0.18f).coerceIn(0.22f, 1f) else 1f
    val fade = (if (cue.reducedMotion) 0.68f else (0.72f + 0.28f * sin(p * VFX_TAU)).coerceIn(0.50f, 1f)) * entryFade
    val radius = minOf(size.width, size.height) * 0.42f

    // Atmosfera volumétrica dourada + piscina difusa de luz no chão (sem anéis duros nem trapézios).
    kit.drawVictoryAtmosphereOrFallback(
        scope = this,
        floorCenter = floorCenter,
        radius = radius,
        clock = p,
        fade = fade,
        reducedMotion = cue.reducedMotion
    )

    // 24 motes de luz dourada/marfim/âmbar com variação de tamanho (bokeh próximo vs poeira distante).
    val total = if (cue.reducedMotion) 9 else 24
    for (i in 0 until total) {
        val phase = if (cue.reducedMotion) (i / total.toFloat()) else (p + vfxHashUnit(cue.seed, i, 21)) % 1f
        val depthLayer = i % 3 // 0 = fundo distante, 1 = meio, 2 = bokeh suave próximo
        val xSpread = (vfxHashUnit(cue.seed, i, 22) - 0.5f) * size.width * 0.78f
        val sway = if (cue.reducedMotion) 0f else sin(phase * VFX_TAU + i * 1.1f) * (8f + depthLayer * 5f) * dp
        val px = center.x + xSpread + sway
        val py = floorCenter.y - phase * size.height * (0.70f + depthLayer * 0.06f)
        val alpha = sin(phase * PI.toFloat()) * fade * viewportFade(Offset(px, py), 28f * dp) *
            when (depthLayer) { 2 -> 0.52f; 1 -> 0.76f; else -> 0.88f }
        val baseSize = when (depthLayer) {
            2 -> 6.5f + 4.5f * vfxHashUnit(cue.seed, i, 23)
            1 -> 3.0f + 2.4f * vfxHashUnit(cue.seed, i, 23)
            else -> 1.6f + 1.4f * vfxHashUnit(cue.seed, i, 23)
        } * dp
        val isWarmAmber = i % 4 == 0
        val brush = if (isWarmAmber) kit.softMoteEmber else kit.softMoteGold
        val core = if (isWarmAmber) VfxPalette.RhenCore else VfxPalette.CardGoldHot
        if (depthLayer == 2) {
            // Bokeh fora de foco: halo amplo e núcleo bem suave.
            drawUnitRadial(brush, Offset(px, py), baseSize * 1.8f, baseSize * 1.8f, alpha * 0.65f, BlendMode.Screen)
        } else {
            drawSoftLightMote(kit, Offset(px, py), baseSize, brush, core, alpha)
        }
    }
}

private fun DrawScope.drawCrystalStrike(cue: VfxCue, kit: VfxRenderKit) {
    val dp = kit.density
    val t = ((cue.progress - cue.impactProgress) / (1f - cue.impactProgress)).coerceIn(0f, 1f)
    if (!cue.reducedMotion && cue.progress < cue.impactProgress) {
        val flight = vfxEaseInOutCubic(cue.progress / cue.impactProgress)
        val point = vfxArcSample25D(cue.origin, cue.target, cue.groundOriginY, cue.groundTargetY, flight, 28f * dp, 12f * dp)
        drawCubicRibbon25D(
            kit = kit,
            p0 = cue.origin,
            p1 = Offset(vfxLerp(cue.origin.x, cue.target.x, 0.35f) + 18f * dp, minOf(cue.origin.y, cue.target.y) - 34f * dp),
            p2 = Offset(vfxLerp(cue.origin.x, cue.target.x, 0.72f) - 10f * dp, minOf(cue.origin.y, cue.target.y) - 18f * dp),
            p3 = cue.target,
            startT = (flight - 0.35f).coerceAtLeast(0f),
            endT = flight,
            maxHalfWidth = 4.2f * dp * point.scale,
            outerColor = VfxPalette.IlsaDeepCyan,
            coreColor = VfxPalette.IlsaCore,
            alpha = 0.78f
        )
        drawSoftLightMote(kit, point.screen, 7.5f * dp * point.scale, kit.softMoteCyan, VfxPalette.IlsaCore, 0.92f)
        return
    }
    val alpha = if (cue.reducedMotion) .75f else 1f - t
    drawUnitRadial(kit.etherealRadial, cue.target, (48f + 22f * t) * dp, (36f + 24f * t) * dp, alpha * 0.68f, BlendMode.Screen)
    val sprites = kit.sprites
    if (sprites != null) {
        val exp = if (cue.reducedMotion) 0.45f else vfxEaseOutExpo(t)
        val crystalSpan = (128f + 46f * exp) * dp
        val rot = (vfxHashUnit(cue.seed, 1, 59) - 0.5f) * 28f
        drawVfxSprite(
            image = sprites.iceShatter,
            center = cue.target,
            widthPx = crystalSpan,
            rotationDeg = rot,
            alpha = alpha * 0.94f,
            blendMode = BlendMode.SrcOver
        )
        drawVfxSprite(
            image = sprites.iceShatter,
            center = cue.target,
            widthPx = crystalSpan * 0.90f,
            rotationDeg = rot + 18f,
            flipX = -1f,
            alpha = alpha * 0.50f,
            blendMode = BlendMode.Screen
        )
        return
    }
    val count = if (cue.reducedMotion) 5 else 11
    for (i in 0 until count) {
        val angle = i * 2.399963f + vfxHashUnit(cue.seed, i, 59) * 0.55f
        val spread = (14f + 42f * vfxEaseOutExpo(t)) * dp
        val point = cue.target + Offset(cos(angle) * spread, sin(angle) * spread * .74f)
        drawSoftLightMote(kit, point, 4.2f * dp, kit.softMoteCyan, VfxPalette.IlsaCore, alpha * 0.72f)
    }
}

/**
 * Quebra em Dupla (5.0-J.5): a luz de Rhen e a de Ilsa se encontram no inimigo e o golpe carregado estilhaça. Só sprites pintados e luzes
 * macias do [kit]; com movimento reduzido, um único quadro do estilhaço.
 */
private fun DrawScope.drawBlowBroken(cue: VfxCue, kit: VfxRenderKit) {
    val dp = kit.density
    if (!cue.reducedMotion && cue.progress < cue.impactProgress) {
        val flight = vfxEaseInOutCubic(cue.progress / cue.impactProgress)
        val rhen = vfxArcSample25D(cue.origin, cue.target, cue.groundOriginY, cue.groundTargetY, flight, 30f * dp, -14f * dp)
        drawSoftLightMote(kit, rhen.screen, 9f * dp * rhen.scale, kit.softMoteEmber, VfxPalette.RhenCore, 0.94f)
        val partner = cue.secondaryOrigin ?: return
        val ilsa = vfxArcSample25D(partner, cue.target, cue.groundOriginY, cue.groundTargetY, flight, 30f * dp, 14f * dp)
        drawSoftLightMote(kit, ilsa.screen, 9f * dp * ilsa.scale, kit.softMoteCyan, VfxPalette.IlsaCore, 0.94f)
        return
    }
    val t = ((cue.progress - cue.impactProgress) / (1f - cue.impactProgress)).coerceIn(0f, 1f)
    val exp = if (cue.reducedMotion) 0.5f else vfxEaseOutExpo(t)
    val alpha = if (cue.reducedMotion) .8f else 1f - t * t
    drawUnitRadial(kit.goldRadial, cue.target, (62f + 46f * exp) * dp, (50f + 40f * exp) * dp, alpha * 0.66f, BlendMode.Screen)
    val sprites = kit.sprites ?: return
    val rot = (vfxHashUnit(cue.seed, 1, 71) - 0.5f) * 24f
    drawVfxSprite(image = sprites.emberBurst, center = cue.target, widthPx = (120f + 66f * exp) * dp, rotationDeg = rot - 12f,
        alpha = alpha * 0.74f, blendMode = BlendMode.Screen)
    drawVfxSprite(image = sprites.iceShatter, center = cue.target, widthPx = (148f + 72f * exp) * dp, rotationDeg = rot,
        alpha = alpha * 0.96f)
    drawVfxSprite(image = sprites.hitSparks, center = cue.target, widthPx = (104f + 92f * exp) * dp, rotationDeg = rot + 31f,
        alpha = alpha * 0.82f, blendMode = BlendMode.Screen)
}

private fun DrawScope.drawBridgeArc(cue: VfxCue, kit: VfxRenderKit) {
    val dp = kit.density
    if (!cue.reducedMotion && cue.progress < cue.impactProgress) {
        val t = vfxEaseInOutCubic(cue.progress / cue.impactProgress)
        val mid = Offset((cue.origin.x + cue.target.x) * 0.5f, minOf(cue.origin.y, cue.target.y) - 68f * dp)
        drawCubicRibbon25D(
            kit = kit,
            p0 = cue.origin,
            p1 = vfxLerpOffset(cue.origin, mid, 0.55f),
            p2 = vfxLerpOffset(mid, cue.target, 0.45f),
            p3 = cue.target,
            startT = (t - 0.52f).coerceAtLeast(0f),
            endT = t,
            maxHalfWidth = 5.5f * dp,
            outerColor = VfxPalette.IlsaCyan,
            coreColor = VfxPalette.CardGoldHot,
            alpha = 0.86f
        )
        val tip = vfxQuadraticBezier(cue.origin, mid, cue.target, t)
        drawSoftLightMote(kit, tip, 7f * dp, kit.softMoteGold, VfxPalette.CardGoldHot, 0.90f)
        return
    }
    val age = ((cue.progress - cue.impactProgress) / (1f - cue.impactProgress)).coerceIn(0f, 1f)
    val alpha = if (cue.reducedMotion) .64f else 1f - age
    drawUnitRadial(kit.goldRadial, cue.target, (38f + 17f * age) * dp, 21f * dp, alpha * 0.78f, BlendMode.Screen)
    kit.sprites?.let { sprites ->
        drawVfxSprite(
            image = sprites.arcaneAura,
            center = cue.target,
            widthPx = (78f + 36f * age) * dp,
            rotationDeg = age * 95f,
            alpha = alpha * 0.62f,
            blendMode = BlendMode.Screen,
            tint = VfxPalette.CardGoldHot
        )
    }
    drawRunicOrbit25D(kit, cue.target, (24f + 22f * age) * dp, (9f + 4f * age) * dp,
        age * 1.4f, alpha, VfxPalette.IlsaCyan, VfxPalette.CardGold)
}

private fun DrawScope.drawRankConvergence(cue: VfxCue, kit: VfxRenderKit) {
    if (cue.reducedMotion || cue.progress >= cue.impactProgress) return
    val t = vfxEaseInOutCubic(cue.progress / cue.impactProgress)
    val dp = kit.density
    val fade = sin(t * PI.toFloat()).coerceIn(0f, 1f)
    kit.sprites?.let { sprites ->
        drawVfxSprite(
            image = sprites.arcaneAura,
            center = cue.target,
            widthPx = (92f - 28f * t) * dp,
            rotationDeg = -t * 140f,
            alpha = fade * 0.56f,
            blendMode = BlendMode.Screen,
            tint = VfxPalette.CardGold
        )
    }
    for (side in -1..1 step 2) {
        val from = cue.target + Offset(side * 46f * dp, 20f * dp)
        val ctrl = from - Offset(side * 24f * dp, 30f * dp)
        drawCubicRibbon25D(
            kit = kit,
            p0 = from,
            p1 = ctrl,
            p2 = vfxLerpOffset(ctrl, cue.target, 0.55f),
            p3 = cue.target,
            startT = (t - 0.55f).coerceAtLeast(0f),
            endT = t,
            maxHalfWidth = 3.8f * dp,
            outerColor = VfxPalette.CardGold,
            coreColor = VfxPalette.CardGoldHot,
            alpha = fade * 0.85f
        )
        val tip = vfxQuadraticBezier(from, ctrl, cue.target, t)
        drawSoftLightMote(kit, tip, 5.5f * dp, kit.softMoteGold, VfxPalette.CardGoldHot, fade * 0.88f)
    }
}

/** Impacto frontal orgânico na lente, sem fios nem hexágonos wireframe. */
private fun DrawScope.drawCameraStrike(cue: VfxCue, kit: VfxRenderKit) {
    val strike = cue.cameraStrike ?: return
    if (cue.reducedMotion || cue.progress < cue.impactProgress) return
    val age = ((cue.progress - cue.impactProgress) / (1f - cue.impactProgress)).coerceIn(0f, 1f)
    val pulse = (1f - age) * (1f - age)
    if (pulse < .008f) return
    val dp = kit.density
    val extent = size.minDimension
    val lens = Offset(size.width * (.5f + strike.side * .14f), size.height * .41f)
    val heavy = cue.kind == VfxEffectKind.ENEMY_HEAVY_SLAM
    val boss = cue.kind == VfxEffectKind.ENEMY_BOSS_CLEAVE
    val fullGuard = strike.guard == CameraGuard.ABSORBED
    val barrier = strike.guard != CameraGuard.NONE
    val edge = cue.accentOverride ?: VfxPalette.EnemyCrimson
    val hot = cue.accentOverride ?: if (heavy) VfxPalette.EnemySeismic else VfxPalette.EnemyClaw
    val core = if (cue.accentOverride != null) VfxPalette.VolteriaEnemyCore else VfxPalette.EnemyCore
    val aura = if (fullGuard) kit.guardRadial else if (cue.accentOverride != null) kit.volteriaMagentaRadial else kit.enemyCrimsonRadial
    val moteBrush = when {
        barrier -> kit.softMoteGuard
        cue.accentOverride != null -> kit.softMoteCyan
        heavy -> kit.softMoteGold
        else -> kit.softMoteEmber
    }
    val damagePulse = if (barrier) pulse * ((age - .09f) * 7f).coerceIn(0f, 1f) else pulse
    val focusSide = Offset(size.width * (.5f + strike.side * .55f), lens.y)
    drawUnitRadial(
        aura, focusSide, extent * .72f, size.height * .45f,
        (if (fullGuard) .40f * pulse else .58f * damagePulse), BlendMode.Screen
    )

    // Pulso de impacto pintado na borda superior do cartão do herói atingido (preserva legibilidade do nome).
    val sprites = kit.sprites
    val portraitHit = cue.target + Offset(0f, -12f * dp)
    drawUnitRadial(aura, cue.target, 34f * dp, 24f * dp, pulse * .62f, BlendMode.Screen)
    if (sprites != null) {
        val sparkSpan = (60f + 22f * vfxEaseOutExpo(age)) * dp
        val sparkTint = if (barrier) VfxPalette.GuardGainText else cue.accentOverride
        drawVfxSprite(
            image = sprites.hitSparks,
            center = portraitHit,
            widthPx = sparkSpan,
            rotationDeg = strike.side * 22f + age * 14f,
            flipX = strike.side,
            alpha = pulse * 0.28f,
            blendMode = BlendMode.SrcOver,
            tint = sparkTint
        )
        drawVfxSprite(
            image = sprites.hitSparks,
            center = portraitHit,
            widthPx = sparkSpan,
            rotationDeg = strike.side * 22f + age * 14f,
            flipX = strike.side,
            alpha = pulse * 0.88f,
            blendMode = BlendMode.Screen,
            tint = sparkTint
        )
    } else {
        for (s in 0 until 6) {
            val ang = -PI.toFloat() * 0.5f + (s - 2.5f) * 0.42f + strike.side * 0.25f
            val dist = (10f + 20f * vfxEaseOutExpo(age)) * dp
            val pos = portraitHit + Offset(cos(ang) * dist, sin(ang) * dist * 0.65f)
            drawSoftLightMote(
                kit, pos, 2.2f * dp, moteBrush,
                if (barrier) VfxPalette.GuardGainText else core,
                pulse * 0.78f
            )
        }
    }

    if (heavy) {
        val travel = vfxEaseOutCubic((age * 4f).coerceAtMost(1f))
        val floor = Offset(cue.origin.x, cue.groundOriginY)
        val shock = vfxQuadraticBezier(floor, Offset(lens.x, floor.y + size.height * .13f), lens, travel)
        val width = extent * (.09f + .48f * travel)
        drawUnitRadial(aura, shock, width, width * (.31f + .36f * travel), pulse * .78f, BlendMode.Screen)
        drawRunicOrbit25D(kit, shock, width, width * (.25f + .24f * travel), age * 1.2f, pulse * .62f,
            if (barrier) VfxPalette.IlsaCyan else hot, core)
    }
    if (!fullGuard) {
        if (heavy || boss) {
            kit.drawCameraImpact(this, lens, extent * .68f, age, damagePulse * .64f, hot)
        }
        if (sprites != null) {
            when {
                heavy -> {
                    val slamW = extent * (0.78f + 0.26f * vfxEaseOutExpo(age))
                    drawVfxSprite(
                        image = sprites.seismicImpact,
                        center = lens,
                        widthPx = slamW,
                        heightPx = slamW * 0.86f,
                        flipX = strike.side,
                        alpha = damagePulse * 0.95f,
                        blendMode = BlendMode.SrcOver
                    )
                    drawVfxSprite(
                        image = sprites.hitSparks,
                        center = lens,
                        widthPx = extent * (0.48f + 0.16f * age),
                        rotationDeg = -14f * strike.side,
                        alpha = damagePulse * 0.56f,
                        blendMode = BlendMode.Screen
                    )
                }
                boss -> {
                    val scaleMotion = 0.84f + 0.24f * vfxEaseOutExpo(age * 1.8f)
                    val rot = (-18f + 16f * vfxEaseOutExpo(age * 1.6f)) * strike.side
                    drawVfxSprite(
                        image = sprites.bossCleave,
                        center = lens,
                        widthPx = extent * 0.96f * scaleMotion,
                        heightPx = extent * 0.88f * scaleMotion,
                        rotationDeg = rot,
                        flipX = strike.side,
                        alpha = damagePulse * 0.96f,
                        blendMode = BlendMode.SrcOver,
                        tint = cue.accentOverride
                    )
                    drawVfxSprite(
                        image = sprites.bossCleave,
                        center = lens,
                        widthPx = extent * 0.96f * scaleMotion,
                        heightPx = extent * 0.88f * scaleMotion,
                        rotationDeg = rot,
                        flipX = strike.side,
                        alpha = damagePulse * 0.60f,
                        blendMode = BlendMode.Screen,
                        tint = cue.accentOverride
                    )
                }
                else -> {
                    val sweep = (0.38f + 0.62f * vfxEaseOutExpo(age * 2.4f)).coerceIn(0f, 1f)
                    drawVfxSweepSprite(
                        image = sprites.beastClaw,
                        center = lens,
                        widthPx = extent * 0.84f,
                        heightPx = extent * 0.84f,
                        sweep = sweep,
                        rotationDeg = 6f * strike.side,
                        flipX = strike.side,
                        alpha = damagePulse * 0.96f,
                        blendMode = BlendMode.SrcOver,
                        tint = cue.accentOverride
                    )
                    drawVfxSweepSprite(
                        image = sprites.beastClaw,
                        center = lens,
                        widthPx = extent * 0.84f,
                        heightPx = extent * 0.84f,
                        sweep = sweep,
                        rotationDeg = 6f * strike.side,
                        flipX = strike.side,
                        alpha = damagePulse * 0.48f,
                        blendMode = BlendMode.Screen,
                        tint = cue.accentOverride
                    )
                }
            }
        } else {
            if (heavy) drawLensCracks(lens, strike.side, extent, damagePulse, kit, core)
            else {
                val radius = extent * if (boss) .76f else .48f
                val count = if (boss) 1 else 3
                for (i in 0 until count) {
                    val lane = (i - (count - 1) / 2f) * extent * .086f
                    drawLensCut(
                        center = lens + Offset(lane, -lane * .51f),
                        side = strike.side,
                        radius = radius,
                        maxHalfWidth = (if (boss) 9.5f else 3.8f + i * 0.9f) * dp,
                        age = age,
                        alpha = damagePulse,
                        edge = edge,
                        hot = hot,
                        core = core,
                        kit = kit
                    )
                }
            }
        }
        if (boss) drawUnitRadial(
            aura, lens, extent * .56f, extent * .50f,
            cue.flashStrength * if (barrier) .14f else .46f, BlendMode.Screen
        )
    }
    if (barrier) drawLensGuard(lens, extent * .34f, age, pulse, fullGuard, kit)

    if (sprites != null) {
        if (barrier) {
            drawVfxSprite(
                image = sprites.arcaneAura,
                center = lens,
                widthPx = extent * (0.62f + 0.14f * age),
                rotationDeg = age * 75f,
                alpha = pulse * 0.52f,
                blendMode = BlendMode.Screen,
                tint = VfxPalette.GuardGlow
            )
        }
        if (!fullGuard) {
            drawVfxSprite(
                image = sprites.hitSparks,
                center = lens,
                widthPx = extent * (0.42f + 0.34f * vfxEaseOutCubic(age)),
                rotationDeg = 18f * strike.side + age * 20f,
                flipX = strike.side,
                alpha = pulse * 0.54f,
                blendMode = BlendMode.Screen,
                tint = if (barrier) VfxPalette.GuardGainText else cue.accentOverride
            )
        }
        for (i in 0 until 6) {
            val theta = vfxHashUnit(cue.seed, i, 41) * VFX_TAU
            val speed = extent * (.22f + .44f * vfxHashUnit(cue.seed, i, 43))
            val expansion = vfxEaseOutCubic(age)
            val point = lens + Offset(cos(theta) * speed * expansion, sin(theta) * speed * expansion + age * age * extent * .12f)
            val opacity = pulse * viewportFade(point, extent * .09f)
            drawSoftLightMote(
                kit = kit,
                center = point,
                radius = 2.0f * dp,
                radialBrush = moteBrush,
                coreColor = if (barrier) VfxPalette.GuardGainText else core,
                alpha = opacity * 0.80f
            )
        }
        return
    }

    for (i in 0 until 18) {
        val theta = vfxHashUnit(cue.seed, i, 41) * VFX_TAU
        val speed = extent * (.19f + .55f * vfxHashUnit(cue.seed, i, 43))
        val expansion = vfxEaseOutCubic(age)
        val point = lens + Offset(cos(theta) * speed * expansion, sin(theta) * speed * expansion + age * age * extent * .15f)
        val edgeFade = viewportFade(point, extent * .09f)
        val opacity = pulse * edgeFade
        if (heavy || barrier) {
            val width = (2.2f + 4.8f * age) * dp
            val shard = kit.secondaryPath
            val length = width * (1f + 1.5f * age)
            val direction = Offset(cos(theta), sin(theta))
            val normal = Offset(-direction.y, direction.x)
            val tip = point + direction * length
            val left = point + normal * width * .42f
            val right = point - normal * width * .62f - direction * width * .24f
            shard.rewind()
            shard.moveTo(tip.x, tip.y); shard.lineTo(left.x, left.y); shard.lineTo(right.x, right.y); shard.close()
            drawPath(shard, if (barrier) VfxPalette.GuardGlow else hot, alpha = opacity * .62f, blendMode = BlendMode.Screen)
            drawLine(
                if (barrier) VfxPalette.GuardText else core, left, tip, kit.density,
                StrokeCap.Round, alpha = opacity * .72f, blendMode = BlendMode.Plus
            )
        } else {
            val dir = Offset(cos(theta), sin(theta))
            drawSoftLightMote(
                kit = kit,
                center = point,
                radius = 2.4f * dp,
                radialBrush = moteBrush,
                coreColor = core,
                alpha = opacity,
                streak = -dir * (6f * dp * (1f - age * 0.5f))
            )
        }
    }
}

private fun DrawScope.viewportFade(point: Offset, feather: Float): Float =
    (minOf(point.x, size.width - point.x, point.y, size.height - point.y) / feather).coerceIn(0f, 1f)

/** Rasgo orgânico afilado em crescente (zero largura nas duas pontas), sem pontas de bastão laser. */
private fun DrawScope.drawLensCut(
    center: Offset,
    side: Float,
    radius: Float,
    maxHalfWidth: Float,
    age: Float,
    alpha: Float,
    edge: Color,
    hot: Color,
    core: Color,
    kit: VfxRenderKit
) {
    val start = center + Offset(-side * radius, -radius * .72f)
    val end = center + Offset(side * radius, radius * .71f)
    val control = center + Offset(side * radius * .18f, -radius * .27f)
    val sweep = .56f + vfxEaseOutExpo(age * 2.5f) * .44f
    val segments = 20
    val outerPoly = kit.ribbonPath
    val corePoly = kit.primaryPath
    outerPoly.rewind()
    corePoly.rewind()

    for (i in 0..segments) {
        val local = i / segments.toFloat()
        val t = local * sweep
        val pt = vfxQuadraticBezier(start, control, end, t)
        val tan = vfxQuadraticTangent(start, control, end, t)
        val normal = Offset(-tan.y, tan.x)
        val profile = sin(PI.toFloat() * local).coerceAtLeast(0f)
        val hw = maxHalfWidth * profile * profile * viewportFade(pt, kit.density * 24f)
        val edgePt = pt + normal * hw
        if (i == 0) outerPoly.moveTo(edgePt.x, edgePt.y) else outerPoly.lineTo(edgePt.x, edgePt.y)
    }
    for (i in segments downTo 0) {
        val local = i / segments.toFloat()
        val t = local * sweep
        val pt = vfxQuadraticBezier(start, control, end, t)
        val tan = vfxQuadraticTangent(start, control, end, t)
        val normal = Offset(-tan.y, tan.x)
        val profile = sin(PI.toFloat() * local).coerceAtLeast(0f)
        val hw = maxHalfWidth * profile * profile * viewportFade(pt, kit.density * 24f)
        val edgePt = pt - normal * hw
        outerPoly.lineTo(edgePt.x, edgePt.y)
    }
    outerPoly.close()

    for (i in 0..segments) {
        val local = i / segments.toFloat()
        val t = local * sweep
        val pt = vfxQuadraticBezier(start, control, end, t)
        val tan = vfxQuadraticTangent(start, control, end, t)
        val normal = Offset(-tan.y, tan.x)
        val profile = sin(PI.toFloat() * local).coerceAtLeast(0f)
        val hw = maxHalfWidth * 0.34f * profile * profile * viewportFade(pt, kit.density * 24f)
        val edgePt = pt + normal * hw
        if (i == 0) corePoly.moveTo(edgePt.x, edgePt.y) else corePoly.lineTo(edgePt.x, edgePt.y)
    }
    for (i in segments downTo 0) {
        val local = i / segments.toFloat()
        val t = local * sweep
        val pt = vfxQuadraticBezier(start, control, end, t)
        val tan = vfxQuadraticTangent(start, control, end, t)
        val normal = Offset(-tan.y, tan.x)
        val profile = sin(PI.toFloat() * local).coerceAtLeast(0f)
        val hw = maxHalfWidth * 0.34f * profile * profile * viewportFade(pt, kit.density * 24f)
        val edgePt = pt - normal * hw
        corePoly.lineTo(edgePt.x, edgePt.y)
    }
    corePoly.close()

    drawPath(outerPoly, edge, alpha = alpha * .34f, blendMode = BlendMode.Screen)
    drawPath(outerPoly, hot, alpha = alpha * .64f, blendMode = BlendMode.Screen)
    drawPath(corePoly, core, alpha = alpha * .84f, blendMode = BlendMode.Plus)
}

private fun DrawScope.drawLensCracks(lens: Offset, side: Float, radius: Float, alpha: Float, kit: VfxRenderKit, ink: Color) {
    drawUnitRadial(kit.emberAura, lens, radius * 0.42f, radius * 0.34f, alpha * 0.36f, BlendMode.Screen)
    val path = kit.primaryPath
    for (i in 0 until 6) {
        val theta = -.85f + i * .34f + (vfxHashUnit(77, i, 1) - 0.5f) * 0.16f
        val start = lens + Offset(side * radius * .06f, (i - 2.5f) * radius * .022f)
        var prev = start
        for (step in 1..4) {
            val span = radius * step * .064f
            val next = Offset(
                start.x + side * span * cos(theta + sin(i + step * 2.1f) * .22f),
                start.y + span * sin(theta + cos(i - step * 2.7f) * .32f)
            )
            val taper = (1f - (step - 1) / 4f) * viewportFade(next, kit.density * 24f)
            if (taper > 0.02f) {
                path.rewind()
                path.moveTo(prev.x, prev.y)
                path.lineTo(next.x, next.y)
                drawPath(path, Color(0xFF201728), style = kit.stroke(kit.density * 2.0f * taper), alpha = alpha * .50f * taper)
                drawPath(path, ink, style = kit.stroke(kit.density * 1.0f * taper), alpha = alpha * .52f * taper, blendMode = BlendMode.Screen)
            }
            prev = next
        }
    }
}

private fun DrawScope.drawLensGuard(lens: Offset, radius: Float, age: Float, pulse: Float, full: Boolean, kit: VfxRenderKit) {
    val alpha = pulse * if (full) 1f else (1f - age * 2.6f).coerceIn(0f, 1f)
    if (alpha <= 0.01f) return
    kit.drawWardBarrierOrFallback(
        scope = this,
        center = lens,
        rx = radius * 1.24f,
        ry = radius * 1.16f,
        age = age,
        pulse = alpha,
        fullBlock = full
    )
    drawRunicOrbit25D(
        kit, lens, radius * .92f, radius * .70f, age * 1.3f, alpha * .74f,
        VfxPalette.IlsaCyan, VfxPalette.GuardText
    )
}

/** Pulso discreto de conclusão da sequência do turno (quando a luta ainda prossegue). */
internal fun DrawScope.drawSequenceCompleteVfx(cue: VfxCue, kit: VfxRenderKit) {
    val p = cue.progress.coerceIn(0f, 1f)
    val dp = kit.density
    val pulse = if (cue.reducedMotion) 0.5f else (1f - vfxEaseOutCubic(p))
    if (pulse <= 0.01f) return
    val floorCenter = Offset(cue.target.x, cue.groundTargetY)
    val rx = minOf(size.width, size.height) * (0.24f + (1f - pulse) * 0.28f)
    drawRunicOrbit25D(
        kit = kit,
        center = floorCenter,
        rx = rx,
        ry = rx * 0.28f,
        rotation = p * 1.8f,
        alpha = pulse * 0.60f,
        cyanTint = VfxPalette.IlsaCyan,
        goldTint = VfxPalette.CardGold
    )
    if (!cue.reducedMotion) {
        for (i in 0 until 10) {
            val angle = i * (VFX_TAU / 10f) + p * 2.5f
            val pos = Offset(
                x = floorCenter.x + cos(angle) * rx * 0.85f,
                y = floorCenter.y + sin(angle) * rx * 0.24f - (1f - pulse) * 28f * dp
            )
            drawSoftLightMote(kit, pos, 2.6f * dp, kit.softMoteGold, VfxPalette.CardGoldHot, pulse * 0.74f)
        }
    }
}

/**
 * Constrói uma fita translúcida afilada ao longo de uma curva Bézier cúbica
 * usando dois passos (ida pela borda externa, volta pela borda interna) sem alocar listas.
 */
private fun DrawScope.drawCubicRibbon25D(
    kit: VfxRenderKit,
    p0: Offset,
    p1: Offset,
    p2: Offset,
    p3: Offset,
    startT: Float,
    endT: Float,
    maxHalfWidth: Float,
    outerColor: Color,
    coreColor: Color,
    alpha: Float
) {
    if (alpha <= 0.01f || endT - startT < 0.02f) return
    val segments = 18
    val ribbon = kit.ribbonPath
    val core = kit.primaryPath
    ribbon.rewind()
    core.rewind()

    for (s in 0..segments) {
        val local = s / segments.toFloat()
        val t = vfxLerp(startT, endT, local)
        val pt = vfxCubicBezier(p0, p1, p2, p3, t)
        val tan = vfxCubicTangent(p0, p1, p2, p3, t)
        val normal = Offset(-tan.y, tan.x)
        val taper = sin(local * PI.toFloat()).coerceAtLeast(0.02f)
        val scaleZ = vfxPerspectiveScale(t)
        val half = maxHalfWidth * taper * scaleZ
        val top = pt + normal * half
        if (s == 0) {
            ribbon.moveTo(top.x, top.y)
            core.moveTo(pt.x, pt.y)
        } else {
            ribbon.lineTo(top.x, top.y)
            core.lineTo(pt.x, pt.y)
        }
    }

    for (s in segments downTo 0) {
        val local = s / segments.toFloat()
        val t = vfxLerp(startT, endT, local)
        val pt = vfxCubicBezier(p0, p1, p2, p3, t)
        val tan = vfxCubicTangent(p0, p1, p2, p3, t)
        val normal = Offset(-tan.y, tan.x)
        val taper = sin(local * PI.toFloat()).coerceAtLeast(0.02f)
        val scaleZ = vfxPerspectiveScale(t)
        val half = maxHalfWidth * taper * scaleZ
        val bottom = pt - normal * half
        ribbon.lineTo(bottom.x, bottom.y)
    }
    ribbon.close()

    drawPath(ribbon, outerColor, alpha = alpha * 0.40f, blendMode = BlendMode.Screen)
    drawPath(core, outerColor, alpha = alpha * 0.56f, style = kit.glowStroke, blendMode = BlendMode.Screen)
    drawPath(core, coreColor, alpha = alpha * 0.78f, style = kit.thinStroke, blendMode = BlendMode.Plus)
}

/** Anel etéreo/rúnico orgânico em perspectiva 2.5D (AGSL FBM em GPU, gradiente suave em software). */
private fun DrawScope.drawRunicOrbit25D(
    kit: VfxRenderKit,
    center: Offset,
    rx: Float,
    ry: Float,
    rotation: Float,
    alpha: Float,
    cyanTint: Color,
    goldTint: Color
) {
    kit.drawArcaneRingOrFallback(
        scope = this,
        center = center,
        rx = rx,
        ry = ry,
        rotation = rotation,
        alpha = alpha,
        primary = cyanTint,
        secondary = goldTint
    )
}

/** Mote óptico suave (bokeh + núcleo luminoso, com rastro opcional para faíscas cinéticas). */
private fun DrawScope.drawSoftLightMote(
    kit: VfxRenderKit,
    center: Offset,
    radius: Float,
    radialBrush: Brush,
    coreColor: Color,
    alpha: Float,
    streak: Offset = Offset.Zero
) {
    if (radius <= 0.4f || alpha <= 0.01f) return
    val a = alpha.coerceIn(0f, 1f)
    if (streak != Offset.Zero) {
        val tail = center + streak
        drawLine(
            color = coreColor,
            start = tail,
            end = center,
            strokeWidth = (radius * 0.72f).coerceAtLeast(1f),
            cap = StrokeCap.Round,
            alpha = a * 0.48f,
            blendMode = BlendMode.Screen
        )
    }
    drawUnitRadial(radialBrush, center, radius * 2.4f, radius * 2.4f, a * 0.68f, BlendMode.Screen)
    drawCircle(coreColor, radius = radius * 0.44f, center = center, alpha = a * 0.85f, blendMode = BlendMode.Plus)
}

private fun vfxLerpOffset(a: Offset, b: Offset, t: Float): Offset =
    Offset(vfxLerp(a.x, b.x, t), vfxLerp(a.y, b.y, t))

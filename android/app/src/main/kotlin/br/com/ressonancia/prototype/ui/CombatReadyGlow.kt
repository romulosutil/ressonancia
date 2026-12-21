package br.com.ressonancia.prototype.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.HeroCombatState
import br.com.ressonancia.core.model.UltimateState
import br.com.ressonancia.prototype.R
import br.com.ressonancia.prototype.ui.vfx.drawVfxSprite
import br.com.ressonancia.prototype.ui.vfx.rememberVfxRenderKit

/**
 * DS-2 (2): true in the turn the Supremo lights up. The engine opens the window at the start of that turn with
 * [RulesetConfig.ultimateWindowTurns] turns left ([br.com.ressonancia.core.rules.GameEngine], "Light up U"), so a full window means
 * "lit this turn". Pure: the screen only reads the hero state.
 */
internal fun ultimateLitThisTurn(hero: HeroCombatState, rules: RulesetConfig): Boolean =
    hero.ultimateState == UltimateState.READY && hero.ultimateTurnsRemaining >= rules.ultimateWindowTurns

/** How the seal over the Supremo button is drawn now. */
internal enum class UltimateSealStage { NONE, LIGHTING, RESTING }

/**
 * DS-2 (2): no seal while the Supremo is not ready; the lighting (aura and seal landing) only in the turn it lights up, with motion on,
 * and only once ([alreadyLit], R-14: switching heroes in a local duo does not light it again); otherwise the final state at once
 * (reduced motion shows only the final state).
 */
internal fun ultimateSealStage(
    ready: Boolean,
    litThisTurn: Boolean,
    reducedMotion: Boolean,
    alreadyLit: Boolean = false
): UltimateSealStage = when {
    !ready -> UltimateSealStage.NONE
    litThisTurn && !reducedMotion && !alreadyLit -> UltimateSealStage.LIGHTING
    else -> UltimateSealStage.RESTING
}

/** R-14: the key under which the screen remembers that [hero]'s seal already lit in [turnNumber]. */
internal fun ultimateSealPlayKey(hero: Any, turnNumber: Int): String = "$hero:$turnNumber"

/** Test hook: the seal stage drawn over the Supremo button. */
internal val UltimateSealStageKey = SemanticsPropertyKey<UltimateSealStage>("UltimateSealStage")

/** Size of the seal at rest on the button's corner. */
private val RestingSealSize: Dp = 20.dp

/**
 * DS-2 (2): replaces the 1 dp rim of the Supremo button. In the turn the Supremo lights up, one painted `vfx_blessing_seal` lands over
 * the button inside a turning `vfx_arcane_aura` (sprites from [rememberVfxRenderKit], no vector geometry) and settles on the top corner,
 * where it stays while the Supremo is ready. Reduced motion or a later turn: only that final state. Draws over the button and never
 * takes its touches or its TalkBack text.
 */
@Composable
internal fun UltimateReadySeal(
    ready: Boolean,
    litThisTurn: Boolean,
    reducedMotion: Boolean,
    motionRunning: Boolean,
    tint: Color,
    /** Restarts the lighting when it changes (the hero whose button this is). */
    key: Any?,
    modifier: Modifier = Modifier,
    /** R-14: this hero's lighting already played this turn (remembered by the screen); shows the final state. */
    alreadyLit: Boolean = false,
    /** Called when the lighting reaches its final state, so the screen remembers it. */
    onLit: () -> Unit = {}
) {
    val stage = ultimateSealStage(ready, litThisTurn, reducedMotion, alreadyLit)
    if (stage == UltimateSealStage.NONE) return
    val progress = remember(key, stage) { Animatable(if (stage == UltimateSealStage.LIGHTING) 0f else 1f) }
    LaunchedEffect(progress, motionRunning) {
        if (motionRunning && progress.value < 1f) progress.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
        if (stage == UltimateSealStage.LIGHTING && progress.value >= 1f) onLit()
    }
    val kit = rememberVfxRenderKit()
    BoxWithConstraints(modifier.testTag("ultimate-ready-seal").semantics { set(UltimateSealStageKey, stage) }) {
        val buttonWidth = maxWidth
        val buttonHeight = maxHeight
        // Aura: the painted arcane ring turns and fades while the seal lands (only during the lighting).
        val aura = kit.sprites?.arcaneAura
        if (aura != null && stage == UltimateSealStage.LIGHTING) Canvas(Modifier.fillMaxSize()) {
            val t = progress.value
            if (t < 1f) drawVfxSprite(
                image = aura,
                center = center,
                widthPx = size.minDimension * (1.25f + .35f * t),
                rotationDeg = 140f * t,
                alpha = (if (t < .25f) t / .25f else (1f - t) / .75f) * .82f,
                blendMode = BlendMode.Screen,
                tint = tint
            )
        }
        // The seal: big and centred at the start of the lighting, small on the top-end corner at rest.
        val rest = RestingSealSize
        val restX = buttonWidth - rest * .78f
        val restY = -rest * .22f
        Image(
            painter = painterResource(R.drawable.vfx_blessing_seal),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.align(Alignment.TopStart).offset(x = restX, y = restY).size(rest).graphicsLayer {
                val t = progress.value
                val startScale = (minOf(buttonWidth, buttonHeight) * .92f) / rest
                val scale = startScale + (1f - startScale) * t
                scaleX = scale
                scaleY = scale
                // Starts at the button centre and travels to the corner.
                val fromX = (buttonWidth / 2 - rest / 2 - restX).toPx()
                val fromY = (buttonHeight / 2 - rest / 2 - restY).toPx()
                translationX = fromX * (1f - t)
                translationY = fromY * (1f - t)
                alpha = if (t < .12f) t / .12f else 1f
            }
        )
    }
}

package br.com.ressonancia.prototype.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics

internal fun gameSceneTransition(
    reduced: Boolean,
    durationMs: Int,
    direction: Int = 0,
    animateSize: Boolean = true
): ContentTransform {
    if (reduced) return ContentTransform(EnterTransition.None, ExitTransition.None, sizeTransform = null)
    val next = fadeIn(tween(durationMs)) + scaleIn(tween(durationMs), initialScale = .984f) +
        slideInVertically(tween(durationMs)) { direction * it / 70 }
    val previous = fadeOut(tween(durationMs - 30)) + scaleOut(tween(durationMs), targetScale = 1.012f) +
        slideOutVertically(tween(durationMs)) { -direction * it / 86 }
    return ContentTransform(next, previous, targetContentZIndex = 1f, sizeTransform = if (animateSize) SizeTransform(clip = false) else null)
}

internal fun Modifier.departingScene(active: Boolean): Modifier = if (active) this else clearAndSetSemantics {}
    .pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }

@Composable
internal fun GameDialogMotion(reducedMotion: Boolean) {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    val reduced = battleMotionReduced(reducedMotion, systemAnimationsOff())
    SideEffect { window?.setWindowAnimations(if (reduced) 0 else android.R.style.Animation_Dialog) }
}

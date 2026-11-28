package br.com.ressonancia.prototype

import android.os.Build
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView

/**
 * D4-FIX (0.7.0-beta.2): desliga a "captura de tela longa" ("Capturar mais") sobre a árvore Compose desta [View].
 *
 * O `ComposeScrollCaptureCallback` do Compose UI 1.7.x derruba o app em `onScrollCaptureImageRequest` ("LayoutNode should be
 * attached to an owner") quando o nó rolável sai da árvore durante a captura (crash F1-303 da verificação D4). No Compose 1.7 não há
 * chave pública para desligar o recurso: a `AndroidComposeView` cria o seu `ScrollCapture` sempre que a API é >= 31 e responde em
 * `onScrollCaptureSearch` sem consultar a própria dica. Por isso a dica vai num **ancestral**: `ViewGroup.dispatchScrollCaptureSearch`
 * pula todos os filhos quando o grupo tem [View.SCROLL_CAPTURE_HINT_EXCLUDE_DESCENDANTS], e o `onScrollCaptureSearch` da Compose nunca
 * é chamado. A captura de tela normal continua; só o "Capturar mais" deixa de ser oferecido para esta janela.
 */
internal fun View.excludeDescendantsFromScrollCapture() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        scrollCaptureHint = scrollCaptureHint or View.SCROLL_CAPTURE_HINT_EXCLUDE_DESCENDANTS
    }
}

/**
 * D4-15: estende o guarda da captura longa às janelas próprias de `Dialog` e `AlertDialog` do Compose.
 */
@Composable
internal fun ExcludeDialogFromScrollCapture() {
    val view = LocalView.current
    SideEffect {
        view.rootView.excludeDescendantsFromScrollCapture()
        (view.parent as? View)?.excludeDescendantsFromScrollCapture()
    }
}

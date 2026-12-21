package br.com.ressonancia.prototype

import android.graphics.Point
import android.graphics.Rect
import android.os.Build
import android.view.ScrollCaptureTarget
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.CountDownLatch

/**
 * D4-FIX (0.7.0-beta.2), defeito 1 da verificação D4: o "Capturar mais" do sistema derrubava o app dentro do
 * `ComposeScrollCaptureCallback` do Compose 1.7 ("LayoutNode should be attached to an owner"). O guarda põe
 * [View.SCROLL_CAPTURE_HINT_EXCLUDE_DESCENDANTS] na view de conteúdo da [MainActivity]; aqui se trava que a dica está lá e que a busca
 * de alvo de rolagem que o sistema faz (`dispatchScrollCaptureSearch` a partir da DecorView, como o `ViewRootImpl`) não devolve alvo
 * nenhum — em especial nenhum da `AndroidComposeView`. Um controle com conteúdo rolável prova que, sem o guarda, a Compose devolveria
 * o alvo (o teste não passa por vacuidade). Só faz sentido em API >= 31, onde existe a captura longa.
 */
class ScrollCaptureGuardTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun search(root: View): List<ScrollCaptureTarget> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return emptyList()
        val found = mutableListOf<ScrollCaptureTarget>()
        root.dispatchScrollCaptureSearch(Rect(0, 0, root.width, root.height), Point(0, 0)) { found += it }
        return found
    }

    private fun List<ScrollCaptureTarget>.composeTargets() =
        filter { Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && it.containingView.javaClass.name.contains("AndroidComposeView") }

    @Test fun mainActivityExcludesComposeFromLongScreenshot() {
        assumeTrue("Captura longa existe a partir da API 31", Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        // R-6: sem o pedido de exportação (PR-2), que abriria um diálogo por cima num aparelho com jornada concluída ou no D7.
        val intent = android.content.Intent(androidx.test.core.app.ApplicationProvider.getApplicationContext(), MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_EXPORT_PROMPT, false)
        ActivityScenario.launch<MainActivity>(intent).use { scenario ->
            scenario.onActivity { activity ->
                val content = activity.findViewById<View>(android.R.id.content)
                assertTrue("A view de conteúdo precisa da dica EXCLUDE_DESCENDANTS",
                    content.scrollCaptureHint and View.SCROLL_CAPTURE_HINT_EXCLUDE_DESCENDANTS != 0)
                assertEquals("Nenhum alvo de captura longa na janela da MainActivity", emptyList<ScrollCaptureTarget>(),
                    search(activity.window.decorView))
            }
        }
    }

    @Test fun guardStopsTheComposeScrollCaptureSearchThatWouldOtherwiseAnswer() {
        assumeTrue("Captura longa existe a partir da API 31", Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        compose.setContent {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { Box(Modifier.fillMaxWidth().height(4000.dp)) }
        }
        compose.waitForIdle()
        compose.runOnUiThread {
            val activity = compose.activity
            val decor = activity.window.decorView
            // Controle: sem o guarda, a AndroidComposeView responde com o próprio alvo (é ele que derrubava o app).
            assertTrue("Sem o guarda a Compose deveria oferecer a captura longa", search(decor).composeTargets().isNotEmpty())
            activity.findViewById<View>(android.R.id.content).excludeDescendantsFromScrollCapture()
            assertEquals("Com o guarda, nenhum alvo", emptyList<ScrollCaptureTarget>(), search(decor))
        }
    }

    @Test fun dialogWithGuardExcludesComposeFromLongScreenshot() {
        assumeTrue("ScrollCapture API existe a partir do Android 12 (API 31)", Build.VERSION.SDK_INT >= 31)
        val useGuard = androidx.compose.runtime.mutableStateOf(false)
        val guardApplied = CountDownLatch(1)
        var dialogRoot: View? = null
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val cv = androidx.compose.ui.platform.ComposeView(activity)
                cv.setContent {
                    androidx.compose.ui.window.Dialog(onDismissRequest = {}) {
                        if (useGuard.value) {
                            ExcludeDialogFromScrollCapture()
                            SideEffect { guardApplied.countDown() }
                        }
                        dialogRoot = androidx.compose.ui.platform.LocalView.current.rootView
                        Column(Modifier.fillMaxWidth().height(120.dp).verticalScroll(rememberScrollState())) {
                            Box(Modifier.fillMaxWidth().height(600.dp))
                        }
                    }
                }
                activity.setContentView(cv)
            }
            val instrumentation = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
            instrumentation.waitForIdleSync()
            var unguardedTargets: List<ScrollCaptureTarget> = emptyList()
            scenario.onActivity {
                val root = dialogRoot ?: error("Dialog rootView não anexada")
                unguardedTargets = search(root).composeTargets()
            }
            assertTrue("Sem ExcludeDialogFromScrollCapture o Dialog expõe alvo da Compose", unguardedTargets.isNotEmpty())

            compose.runOnIdle { useGuard.value = true }
            compose.waitUntil(timeoutMillis = 8_000) { guardApplied.count == 0L }
            instrumentation.waitForIdleSync()
            var guardedTargets: List<ScrollCaptureTarget> = emptyList()
            scenario.onActivity {
                val root = dialogRoot ?: error("Dialog rootView não anexada")
                guardedTargets = search(root)
            }
            assertEquals("Com ExcludeDialogFromScrollCapture nenhum alvo no Dialog", emptyList<ScrollCaptureTarget>(), guardedTargets)
        }
    }
}

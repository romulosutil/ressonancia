package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.ressonancia.core.model.AdventureNodeId
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.prototype.ExcludeDialogFromScrollCapture
import br.com.ressonancia.prototype.economy.EconomyReport
import br.com.ressonancia.prototype.export.ReportExporter
import br.com.ressonancia.prototype.persistence.CollectionProfile
import br.com.ressonancia.prototype.telemetry.AnotherJourneyAnswer
import br.com.ressonancia.prototype.telemetry.ExportPromptTrigger
import br.com.ressonancia.prototype.telemetry.ProductTelemetryStore
import br.com.ressonancia.prototype.telemetry.TesterFeedbackCatalogue
import br.com.ressonancia.prototype.telemetry.TesterFeedbackStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * PR-2: where the export request may open. Never in a fight or in the middle of a scene: the first-journey request opens on the end of the
 * journey (or of the classic adventure) or at home; the D7 one only at home.
 */
internal fun exportPromptAllowedOn(state: RessonanciaUiState, trigger: ExportPromptTrigger): Boolean {
    val adventure = state.adventure
    val atEnd = state.currentScreen == AppScreen.ADVENTURE_SCENE && adventure != null &&
        (adventure.journey?.phase == JourneyPhase.FINISHED || (adventure.journey == null && adventure.currentNode == AdventureNodeId.ENCERRAMENTO))
    return when (trigger) {
        ExportPromptTrigger.FIRST_JOURNEY -> atEnd || state.currentScreen == AppScreen.HOME
        ExportPromptTrigger.D7 -> state.currentScreen == AppScreen.HOME
    }
}

internal fun exportPromptTitlePt(trigger: ExportPromptTrigger): String = when (trigger) {
    ExportPromptTrigger.FIRST_JOURNEY -> "Primeira jornada concluída"
    ExportPromptTrigger.D7 -> "Uma semana de Ressonância"
}

internal const val EXPORT_PROMPT_BODY_PT = "Responda 3 perguntas e exporte o relatório do teste. Nada sai do aparelho sozinho: " +
    "você escolhe com quem compartilhar."

/** R-16: shown after "Responder e exportar" when this session has no report yet (the same notice as "Opções e relatório"). */
internal const val EXPORT_PROMPT_NO_REPORT_PT = "Respostas guardadas neste aparelho. Nenhum relatório registrado nesta sessão ainda: " +
    "exporte depois em Opções · Exportar relatório de feedback."

/**
 * PR-2: asks the tester, once per trigger ([TesterFeedbackStore.dueTrigger]), to answer the 3 fixed questions and export the report.
 * "Agora não" (or Back) closes it for good. The answers go to the tester feedback file (outside the save) and into the exported report;
 * nothing is sent by itself (no `INTERNET`). Reads the product log ([ProductTelemetryStore]) and never changes the game state.
 * R-16: the file is read and written on [Dispatchers.IO] (the store keeps the temp + fsync + atomic move), and the export comes after
 * the answers are saved. The caller turns the request off for instrumented tests (R-6, `RessonanciaAppRoot(exportPromptEnabled)`).
 */
@Composable
internal fun ExportFeedbackPromptHost(uiState: RessonanciaUiState, storageDir: File) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Until the file is read (off the main thread) there is no request.
    var feedbackStore by remember(storageDir) { mutableStateOf<TesterFeedbackStore?>(null) }
    LaunchedEffect(storageDir) {
        feedbackStore = withContext(Dispatchers.IO) { runCatching { TesterFeedbackStore.obtain(storageDir) }.getOrNull() }
    }
    var handled by remember { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    var noReportNotice by remember { mutableStateOf(false) }
    if (noReportNotice) ExportFeedbackNoReportNotice(onClose = { noReportNotice = false })
    val store = feedbackStore ?: return
    if (saving) return
    val adventure = uiState.adventure
    // Without the product log of the process (tests, previews) there is nothing to measure the triggers by: no request.
    val trigger = remember(store, uiState.currentScreen, adventure?.adventureId, adventure?.journey?.phase, adventure?.currentNode, handled) {
        runCatching { ProductTelemetryStore.currentLog()?.let { store.dueTrigger(it) } }.getOrNull()?.takeIf { exportPromptAllowedOn(uiState, it) }
    } ?: return
    ExportFeedbackDialog(
        trigger = trigger,
        onNotNow = {
            saving = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) { store.dismiss(trigger) }
                } finally {
                    handled++
                    saving = false
                }
            }
        },
        onSubmit = { another, decided, missing ->
            saving = true
            val report = uiState.playtestReport
            val economy = EconomyReport.from(CollectionProfile(collection = uiState.collection, ledger = uiState.diamondLedger))
            scope.launch {
                try {
                    // The answers first, then the files (which read them back through TesterFeedbackStore.currentLog()).
                    val written = withContext(Dispatchers.IO) {
                        store.answer(trigger, another, decided, missing)
                        report?.let { runCatching { ReportExporter.writeExportFiles(storageDir, it, economy) }.isSuccess } ?: false
                    }
                    if (report == null) noReportNotice = true
                    else if (written) ReportExporter.shareReportAsText(context, report, economy)
                } finally {
                    handled++
                    saving = false
                }
            }
        }
    )
}

@Composable
private fun ExportFeedbackNoReportNotice(onClose: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        ExcludeDialogFromScrollCapture()
        GameSurface(color = world.surfaceRaised, border = BorderStroke(1.dp, world.accent),
            modifier = Modifier.fillMaxWidth(.94f).testTag("export-feedback-no-report")) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(EXPORT_PROMPT_NO_REPORT_PT, color = world.text, fontSize = 14.sp, lineHeight = 19.sp)
                GameButton(onClick = onClose, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export-feedback-no-report-ok")) {
                    Text("Entendi", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun ExportFeedbackDialog(
    trigger: ExportPromptTrigger,
    onNotNow: () -> Unit,
    onSubmit: (AnotherJourneyAnswer?, String, String) -> Unit
) {
    val world = LocalWorldVisualTheme.current
    var another by rememberSaveable(trigger) { mutableStateOf<AnotherJourneyAnswer?>(null) }
    var decided by rememberSaveable(trigger) { mutableStateOf("") }
    var missing by rememberSaveable(trigger) { mutableStateOf("") }
    val max = TesterFeedbackCatalogue.MAX_ANSWER_CHARS
    // R-6: Back counts as "Agora não" (the request does not come back); a tap outside does nothing, so a stray touch never loses it.
    Dialog(onDismissRequest = onNotNow, properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true, usePlatformDefaultWidth = false)) {
        ExcludeDialogFromScrollCapture()
        GameSurface(color = world.surfaceRaised, border = BorderStroke(1.dp, world.accent),
            modifier = Modifier.fillMaxWidth(.94f).testTag("export-feedback-prompt")) {
            Column(Modifier.padding(14.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(exportPromptTitlePt(trigger), color = world.accent, fontFamily = GameDisplayFont, fontWeight = FontWeight.Bold,
                    fontSize = 20.sp, modifier = Modifier.semantics { heading() })
                Text(EXPORT_PROMPT_BODY_PT, color = world.text, fontSize = 14.sp, lineHeight = 19.sp)
                Text(TesterFeedbackCatalogue.QUESTION_ANOTHER_JOURNEY_PT, color = world.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AnotherJourneyAnswer.entries.forEach { option ->
                        GameFilterChip(selected = another == option, onClick = { another = if (another == option) null else option },
                            label = { Text(option.labelPt, fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier.weight(1f).testTag("export-feedback-another:${option.name}"))
                    }
                }
                Text(TesterFeedbackCatalogue.QUESTION_DECIDED_WITH_PARTNER_PT, color = world.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                OutlinedTextField(decided, { decided = it.take(max) }, minLines = 2, maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("export-feedback-decided"))
                Text(TesterFeedbackCatalogue.QUESTION_MISSING_PT, color = world.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                OutlinedTextField(missing, { missing = it.take(max) }, minLines = 2, maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("export-feedback-missing"))
                GameButton(onClick = { onSubmit(another, decided, missing) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export-feedback-submit")) {
                    Text("Responder e exportar", fontWeight = FontWeight.Bold)
                }
                GameOutlinedButton(onClick = onNotNow, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export-feedback-not-now")) {
                    Text("Agora não")
                }
            }
        }
    }
}

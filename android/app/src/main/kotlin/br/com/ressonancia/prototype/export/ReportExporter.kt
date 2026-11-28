package br.com.ressonancia.prototype.export

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.prototype.economy.EconomyReport
import br.com.ressonancia.core.replay.TelemetryRecorder
import java.io.File

object ReportExporter {

    /** The core report as JSON, plus the top-level "economia" object (balance, totals, ledger) when [economy] is given. */
    fun reportJson(report: PlaytestReport, economy: EconomyReport? = null): String {
        val base = TelemetryRecorder.exportReportAsJson(report)
        return economy?.mergeIntoJson(base) ?: base
    }

    fun reportMarkdown(report: PlaytestReport, economy: EconomyReport? = null): String {
        val base = TelemetryRecorder.exportReportAsMarkdownSummary(report)
        return if (economy == null) base else base.trimEnd() + "\n\n" + economy.markdownSection()
    }

    data class ExportedReportFiles(
        val jsonFile: File,
        val markdownFile: File,
        val jsonContent: String,
        val markdownContent: String
    )

    fun writeExportFiles(storageDir: File, report: PlaytestReport, economy: EconomyReport? = null): ExportedReportFiles {
        val exportsDir = File(storageDir, "exports").apply { mkdirs() }
        val jsonContent = reportJson(report, economy)
        val markdownContent = reportMarkdown(report, economy)

        val jsonFile = File(exportsDir, "relatorio_${report.sessionId}.json")
        val mdFile = File(exportsDir, "relatorio_${report.sessionId}.md")

        jsonFile.writeText(jsonContent, Charsets.UTF_8)
        mdFile.writeText(markdownContent, Charsets.UTF_8)

        return ExportedReportFiles(
            jsonFile = jsonFile,
            markdownFile = mdFile,
            jsonContent = jsonContent,
            markdownContent = markdownContent
        )
    }

    fun shareReportAsText(context: Context, report: PlaytestReport, economy: EconomyReport? = null) {
        val jsonContent = reportJson(report, economy)
        val mdContent = reportMarkdown(report, economy)
        val combined = "$mdContent\n\n---\n\n```json\n$jsonContent\n```"

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Relatório de Teste Ressonância (${report.rulesetVersion})")
            putExtra(Intent.EXTRA_TEXT, combined)
        }
        val chooser = Intent.createChooser(sendIntent, "Exportar relatório de feedback").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun copyReportToClipboard(context: Context, report: PlaytestReport, economy: EconomyReport? = null): Boolean {
        return runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val jsonContent = reportJson(report, economy)
            clipboard.setPrimaryClip(ClipData.newPlainText("Relatório Ressonância JSON", jsonContent))
            true
        }.getOrDefault(false)
    }
}

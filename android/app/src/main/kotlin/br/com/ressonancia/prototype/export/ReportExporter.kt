package br.com.ressonancia.prototype.export

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.prototype.economy.EconomyReport
import br.com.ressonancia.core.replay.ProductTelemetrySummary
import br.com.ressonancia.core.replay.TelemetryRecorder
import br.com.ressonancia.prototype.telemetry.ProductTelemetryStore
import br.com.ressonancia.prototype.telemetry.TesterFeedbackLog
import br.com.ressonancia.prototype.telemetry.TesterFeedbackStore
import java.io.File

object ReportExporter {

    /**
     * L1-4: o relatório exportado leva o resumo de ritmo e retenção do aparelho ([PlaytestReport.productTelemetry]); só aqui, nunca no
     * save. [product] null (sem registro: testes, prévias) deixa o relatório como era.
     */
    private fun withProduct(report: PlaytestReport, product: ProductTelemetrySummary?): PlaytestReport =
        if (product == null) report else report.copy(productTelemetry = product)

    /**
     * The core report as JSON, plus the top-level "economia" object (balance, totals, ledger) when [economy] is given.
     * PR-2: [feedback] (as respostas do testador, arquivo próprio fora do save) entra como o objeto `respostasDoTestador` no topo do JSON
     * e como uma seção no fim do Markdown. Null ou vazio deixa o relatório como era.
     */
    fun reportJson(
        report: PlaytestReport,
        economy: EconomyReport? = null,
        product: ProductTelemetrySummary? = ProductTelemetryStore.currentSummary(),
        feedback: TesterFeedbackLog? = TesterFeedbackStore.currentLog()
    ): String {
        val base = TelemetryRecorder.exportReportAsJson(withProduct(report, product))
        return TesterFeedbackStore.mergeIntoJson(economy?.mergeIntoJson(base) ?: base, feedback)
    }

    fun reportMarkdown(
        report: PlaytestReport,
        economy: EconomyReport? = null,
        product: ProductTelemetrySummary? = ProductTelemetryStore.currentSummary(),
        feedback: TesterFeedbackLog? = TesterFeedbackStore.currentLog()
    ): String {
        val base = TelemetryRecorder.exportReportAsMarkdownSummary(withProduct(report, product))
        val withEconomy = if (economy == null) base else base.trimEnd() + "\n\n" + economy.markdownSection()
        val section = TesterFeedbackStore.markdownSection(feedback)
        return if (section.isEmpty()) withEconomy else withEconomy.trimEnd() + "\n\n" + section
    }

    data class ExportedReportFiles(
        val jsonFile: File,
        val markdownFile: File,
        val jsonContent: String,
        val markdownContent: String
    )

    fun writeExportFiles(storageDir: File, report: PlaytestReport, economy: EconomyReport? = null): ExportedReportFiles {
        val exportsDir = File(storageDir, "exports").apply { mkdirs() }
        val product = ProductTelemetryStore.currentSummary()
        val feedback = TesterFeedbackStore.currentLog() ?: TesterFeedbackStore.load(storageDir).takeUnless { it.isEmpty }
        val jsonContent = reportJson(report, economy, product, feedback)
        val markdownContent = reportMarkdown(report, economy, product, feedback)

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

    /**
     * C-1: teto do texto posto no `EXTRA_TEXT` (bytes UTF-8), bem abaixo do limite de ~1 MB da transação do Binder, que é dividido com o
     * resto do Intent. Acima dele, o texto leva só o Markdown e aponta para o JSON completo gravado em `exports/`.
     */
    const val SHARE_TEXT_MAX_BYTES = 400_000

    /** O texto compartilhado: Markdown + JSON; se passar de [SHARE_TEXT_MAX_BYTES], só o Markdown com o aviso. */
    fun shareText(
        report: PlaytestReport,
        economy: EconomyReport? = null,
        product: ProductTelemetrySummary? = null,
        feedback: TesterFeedbackLog? = null
    ): String {
        val mdContent = reportMarkdown(report, economy, product, feedback)
        val combined = "$mdContent\n\n---\n\n```json\n${reportJson(report, economy, product, feedback)}\n```"
        if (combined.toByteArray(Charsets.UTF_8).size <= SHARE_TEXT_MAX_BYTES) return combined
        val note = "\n\n---\n\nO JSON completo ficou grande demais para compartilhar como texto; ele está em " +
            "`exports/relatorio_${report.sessionId}.json` no aparelho."
        val md = mdContent.trimEnd()
        val limit = SHARE_TEXT_MAX_BYTES - note.toByteArray(Charsets.UTF_8).size
        // Um Markdown que sozinho passe do teto (não acontece hoje) é cortado por caracteres, com folga para os de vários bytes.
        val safeMd = if (md.toByteArray(Charsets.UTF_8).size <= limit) md else md.take(limit / 4)
        return safeMd + note
    }

    /** Abre o compartilhamento. Uma falha (texto grande demais, nenhum app, sistema recusou) nunca derruba o jogo: devolve false. */
    fun shareReportAsText(context: Context, report: PlaytestReport, economy: EconomyReport? = null): Boolean = runCatching {
        val combined = shareText(report, economy, ProductTelemetryStore.currentSummary(), TesterFeedbackStore.currentLog())
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Relatório de Teste Ressonância (${report.rulesetVersion})")
            putExtra(Intent.EXTRA_TEXT, combined)
        }
        val chooser = Intent.createChooser(sendIntent, "Exportar relatório de feedback").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)

    fun copyReportToClipboard(context: Context, report: PlaytestReport, economy: EconomyReport? = null): Boolean {
        return runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val jsonContent = reportJson(report, economy)
            clipboard.setPrimaryClip(ClipData.newPlainText("Relatório Ressonância JSON", jsonContent))
            true
        }.getOrDefault(false)
    }
}

package br.com.ressonancia.prototype.telemetry

import br.com.ressonancia.core.replay.ProductJourneyStatus
import br.com.ressonancia.core.replay.ProductTelemetryLog
import br.com.ressonancia.core.replay.TelemetryRecorder
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** PR-2: o momento em que o app pede ao testador que exporte o relatório. Cada um aparece uma vez por aparelho. */
@Serializable
enum class ExportPromptTrigger(val labelPt: String) {
    /** A primeira jornada (ou aventura clássica) concluída que o registro de produto viu. */
    FIRST_JOURNEY("fim da 1ª jornada"),
    /** Uma sessão no dia [TesterFeedbackCatalogue.D7_DAY] depois da primeira abertura, ou mais tarde. */
    D7("D7")
}

/** O que o testador fez com o pedido. */
@Serializable
enum class ExportPromptOutcome(val labelPt: String) { ANSWERED("respondido"), NOT_NOW("agora não") }

/** "Quer outra jornada?" */
@Serializable
enum class AnotherJourneyAnswer(val labelPt: String) { SIM("Sim"), TALVEZ("Talvez"), NAO("Não") }

@Serializable
data class ExportPromptRecord(
    val trigger: ExportPromptTrigger,
    val shownAtEpochMs: Long,
    /** Dia local (epoch day) do pedido. */
    val shownDay: Long,
    val outcome: ExportPromptOutcome
)

/** As 3 perguntas fixas do PR-2, respondidas num pedido. Texto livre com teto [TesterFeedbackCatalogue.MAX_ANSWER_CHARS]. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class TesterFeedbackAnswer(
    val trigger: ExportPromptTrigger,
    val answeredAtEpochMs: Long,
    /** Data local ISO (aaaa-mm-dd). */
    val answeredDate: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val wantsAnotherJourney: AnotherJourneyAnswer? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val decidedWithPartner: String = "",
    @EncodeDefault(EncodeDefault.Mode.NEVER) val missing: String = ""
)

/**
 * PR-2: o registro das respostas do testador, num arquivo próprio do aparelho ([TesterFeedbackStore.FILE_NAME]), ao lado do registro de
 * produto e fora do save. Campos novos entram com `@EncodeDefault(NEVER)` e a leitura ignora chaves desconhecidas, então um arquivo de
 * qualquer versão é lido pelas outras.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class TesterFeedbackLog(
    val schemaVersion: Int = TesterFeedbackCatalogue.SCHEMA_VERSION,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val prompts: List<ExportPromptRecord> = emptyList(),
    @EncodeDefault(EncodeDefault.Mode.NEVER) val answers: List<TesterFeedbackAnswer> = emptyList()
) {
    val isEmpty: Boolean get() = prompts.isEmpty() && answers.isEmpty()
}

/** Números e textos fixos do pedido de exportação (PR-2). */
object TesterFeedbackCatalogue {
    const val SCHEMA_VERSION = 1

    /** O dia do retorno D7, o mesmo de [TelemetryRecorder.retentionMark] com n = 7. */
    const val D7_DAY = 7

    /** Teto de cada resposta livre (caracteres). */
    const val MAX_ANSWER_CHARS = 500

    /** Teto de pedidos e de respostas guardados no arquivo (só há 2 gatilhos; o teto protege de um arquivo adulterado). */
    const val MAX_RECORDS = 20

    const val QUESTION_ANOTHER_JOURNEY_PT = "Quer outra jornada?"
    const val QUESTION_DECIDED_WITH_PARTNER_PT = "O que você decidiu junto com o parceiro?"
    const val QUESTION_MISSING_PT = "O que faltou?"
}

/**
 * PR-2: guarda os pedidos de exportação e as respostas. Só lê e grava este arquivo; nunca devolve nada ao jogo (nenhuma regra, RNG,
 * bot ou prévia lê daqui) e nunca envia nada: as respostas só saem do aparelho na exportação manual ([ReportExporter]).
 * Uma falha de leitura recomeça vazio; uma falha de gravação mantém a memória e devolve false, sem derrubar o jogo.
 * O construtor, [dismiss] e [answer] tocam o disco (leitura; temporário + fsync + troca atômica, sob a trava): a UI os chama no
 * `Dispatchers.IO` (R-16).
 */
class TesterFeedbackStore(
    private val storageDir: File,
    private val wallClockMs: () -> Long = System::currentTimeMillis,
    private val epochDayOf: (Long) -> Long = ::localEpochDayOf
) {
    private val lock = Any()
    private var log: TesterFeedbackLog = load(storageDir)

    /** A pasta deste registro, para [obtain] comparar. */
    internal val dir: File = storageDir.absoluteFile

    fun log(): TesterFeedbackLog = synchronized(lock) { log }

    /** O pedido devido agora, segundo o registro de produto ([product]), ou null. */
    fun dueTrigger(product: ProductTelemetryLog): ExportPromptTrigger? = synchronized(lock) {
        dueTrigger(product, log, epochDayOf(wallClockMs()))
    }

    /** "Agora não": o pedido de [trigger] não volta. */
    fun dismiss(trigger: ExportPromptTrigger): Boolean = record(trigger, ExportPromptOutcome.NOT_NOW, null)

    /** Grava as respostas do pedido de [trigger]; o pedido não volta. Textos acima do teto são cortados. */
    fun answer(
        trigger: ExportPromptTrigger,
        wantsAnotherJourney: AnotherJourneyAnswer?,
        decidedWithPartner: String,
        missing: String
    ): Boolean {
        val now = wallClockMs()
        val answer = TesterFeedbackAnswer(
            trigger = trigger,
            answeredAtEpochMs = now,
            answeredDate = TelemetryRecorder.isoDateOf(epochDayOf(now)),
            wantsAnotherJourney = wantsAnotherJourney,
            decidedWithPartner = decidedWithPartner.trim().take(TesterFeedbackCatalogue.MAX_ANSWER_CHARS),
            missing = missing.trim().take(TesterFeedbackCatalogue.MAX_ANSWER_CHARS)
        )
        return record(trigger, ExportPromptOutcome.ANSWERED, answer)
    }

    private fun record(trigger: ExportPromptTrigger, outcome: ExportPromptOutcome, answer: TesterFeedbackAnswer?): Boolean = synchronized(lock) {
        val now = wallClockMs()
        log = log.copy(
            prompts = (log.prompts + ExportPromptRecord(trigger, now, epochDayOf(now), outcome)).takeLast(TesterFeedbackCatalogue.MAX_RECORDS),
            answers = (if (answer == null) log.answers else log.answers + answer).takeLast(TesterFeedbackCatalogue.MAX_RECORDS)
        )
        save(storageDir, log)
    }

    companion object {
        /** Ao lado de `ressonancia_product_log_v1.json` e do save, nunca dentro dele. */
        const val FILE_NAME = "ressonancia_tester_feedback_v1.json"

        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        private val prettyJson = Json { prettyPrint = true; encodeDefaults = true }

        /**
         * O pedido devido: o da 1ª jornada, assim que o registro de produto tem uma jornada concluída; o do D7, a partir do dia
         * [TesterFeedbackCatalogue.D7_DAY] depois da primeira abertura, nunca no mesmo dia de outro pedido. Cada um só uma vez.
         */
        fun dueTrigger(product: ProductTelemetryLog, feedback: TesterFeedbackLog, today: Long): ExportPromptTrigger? {
            val shown = feedback.prompts.map { it.trigger }.toSet()
            if (ExportPromptTrigger.FIRST_JOURNEY !in shown && product.journeys.any { it.status == ProductJourneyStatus.COMPLETED }) {
                return ExportPromptTrigger.FIRST_JOURNEY
            }
            val first = product.firstOpenDay
            if (ExportPromptTrigger.D7 !in shown && first != null && today >= first + TesterFeedbackCatalogue.D7_DAY &&
                feedback.prompts.none { it.shownDay == today }) {
                return ExportPromptTrigger.D7
            }
            return null
        }

        fun load(storageDir: File): TesterFeedbackLog {
            val file = File(storageDir, FILE_NAME)
            if (!file.isFile) return TesterFeedbackLog()
            return runCatching { json.decodeFromString<TesterFeedbackLog>(file.readText(Charsets.UTF_8)) }.getOrDefault(TesterFeedbackLog())
        }

        /** Temporário, fsync e troca atômica, como o registro de produto. */
        fun save(storageDir: File, log: TesterFeedbackLog): Boolean {
            val file = File(storageDir, FILE_NAME)
            val temp = File(storageDir, "$FILE_NAME.tmp")
            return runCatching {
                if (!storageDir.exists()) storageDir.mkdirs()
                FileOutputStream(temp).use { out ->
                    out.write(json.encodeToString(log).toByteArray(Charsets.UTF_8))
                    out.flush()
                    out.fd.sync()
                }
                Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
                true
            }.getOrElse {
                runCatching { if (temp.isFile) temp.delete() }
                false
            }
        }

        /** O objeto `respostasDoTestador` acrescentado no topo do JSON exportado (perguntas fixas + pedidos + respostas). */
        fun mergeIntoJson(reportJson: String, feedback: TesterFeedbackLog?): String {
            if (feedback == null || feedback.isEmpty) return reportJson
            return runCatching {
                val root = prettyJson.parseToJsonElement(reportJson) as JsonObject
                val section = JsonObject(mapOf(
                    "perguntas" to prettyJson.encodeToJsonElement(listOf(
                        TesterFeedbackCatalogue.QUESTION_ANOTHER_JOURNEY_PT,
                        TesterFeedbackCatalogue.QUESTION_DECIDED_WITH_PARTNER_PT,
                        TesterFeedbackCatalogue.QUESTION_MISSING_PT
                    )),
                    "registro" to prettyJson.encodeToJsonElement(TesterFeedbackLog.serializer(), feedback)
                ))
                prettyJson.encodeToString(JsonObject.serializer(), JsonObject(root + (JSON_KEY to section)))
            }.getOrDefault(reportJson)
        }

        const val JSON_KEY = "respostasDoTestador"

        /** A seção Markdown das respostas; vazia quando não há pedido nem resposta. */
        fun markdownSection(feedback: TesterFeedbackLog?): String {
            if (feedback == null || feedback.isEmpty) return ""
            return buildString {
                appendLine("## Respostas do testador (registro local deste aparelho)")
                appendLine()
                if (feedback.prompts.isNotEmpty()) {
                    appendLine("- **Pedidos de exportação:** " + feedback.prompts.joinToString(" · ") {
                        "${it.trigger.labelPt} (${it.outcome.labelPt}, ${TelemetryRecorder.isoDateOf(it.shownDay)})"
                    })
                }
                if (feedback.answers.isEmpty()) appendLine("- Nenhuma resposta registrada.")
                feedback.answers.forEach { a ->
                    appendLine()
                    appendLine("### ${a.answeredDate} · ${a.trigger.labelPt}")
                    appendLine("- **${TesterFeedbackCatalogue.QUESTION_ANOTHER_JOURNEY_PT}** ${a.wantsAnotherJourney?.labelPt ?: "sem resposta"}")
                    appendLine("- **${TesterFeedbackCatalogue.QUESTION_DECIDED_WITH_PARTNER_PT}** ${a.decidedWithPartner.ifBlank { "sem resposta" }}")
                    appendLine("- **${TesterFeedbackCatalogue.QUESTION_MISSING_PT}** ${a.missing.ifBlank { "sem resposta" }}")
                }
            }
        }

        @Volatile
        private var processInstance: TesterFeedbackStore? = null

        /**
         * O registro do processo para [storageDir] (um só, mesmo com a Activity recriada). R-6: outra pasta (um teste com pasta
         * própria) ganha o seu registro, lido dela, e passa a ser o do processo; a pasta real do aparelho nunca responde por ela.
         * Lê o arquivo: chamar fora da thread principal (R-16).
         */
        fun obtain(storageDir: File): TesterFeedbackStore {
            val dir = storageDir.absoluteFile
            processInstance?.takeIf { it.dir == dir }?.let { return it }
            return synchronized(this) {
                processInstance?.takeIf { it.dir == dir } ?: TesterFeedbackStore(storageDir).also { processInstance = it }
            }
        }

        /** O registro do processo para a exportação, ou null (testes, prévias, nada registrado). */
        fun currentLog(): TesterFeedbackLog? = processInstance?.log()?.takeUnless { it.isEmpty }
    }
}

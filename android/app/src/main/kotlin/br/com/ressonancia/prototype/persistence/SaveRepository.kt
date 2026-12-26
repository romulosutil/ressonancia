package br.com.ressonancia.prototype.persistence

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.TurnResolutionResult
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.core.replay.ProductTelemetryLog
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

@Serializable
data class AppPreferencesSnapshot(
    val reducedMotionEnabled: Boolean = false,
    val soundEffectsEnabled: Boolean = true,
    val musicAmbienceEnabled: Boolean = true,
    val narrationEnabled: Boolean = true,
    val playbackSpeedMultiplier: Int = 1,
    val firstMatchTips: FirstMatchTipsProgress = FirstMatchTipsProgress(),
    /**
     * "Regras de teste (T.3 candidato)" for NEW local adventures. Off by default. It lives only in this preferences file (never in
     * the save snapshot, so a T.2 save keeps its exact bytes) and never changes an adventure already in progress.
     */
    val playtestRulesEnabled: Boolean = false,
    /** "Conjunto 5.0-J.4 (padrão do Teste Fechado #1)" para NOVAS jornadas locais (só arquivo de preferências). */
    val j4TechniquesEnabled: Boolean = true,
    /** Interruptor do debug para o modo aberto das jornadas. Desligado por padrão para preservar a economia. */
    val j4UnlockAllTechniquesForTest: Boolean = false,
    /** "Quebra em Dupla (teste)" (5.0-J.5) para NOVAS jornadas locais de Solvarra. Desligado por padrão; só em debug. */
    val duoBreakEnabled: Boolean = false,
    /** A dica do primeiro golpe carregado já foi vista neste aparelho (uma vez, em qualquer rota). */
    val seenDuoBreakTip: Boolean = false,
    val seenSolvarraPrologue: Boolean = false,
    val seenVolteriaPrologue: Boolean = false,
    /** MOB-5: vibração curta no replay (acerto Ouro, Supremo, Ressonância, Quebra, morte e dano na Vida). Só neste arquivo; ligada por padrão. */
    val hapticsEnabled: Boolean = true,
    /**
     * MOB-2 (Lote 2, T): chave de debug "Bot avisa antes (bridge-10, teste)". Desligada por padrão; release ignora. Só neste arquivo, e
     * [EncodeDefault] NEVER a deixa fora dele enquanto desligada: as preferências de hoje continuam com os mesmos bytes.
     */
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val botAnnouncesFirst: Boolean = false
)

@Serializable
data class SaveSnapshot(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    /** Ruleset of [adventure] (not of the build): writers pass adventure.rulesetVersion/contentVersion. */
    val rulesetVersion: String = RulesetCatalogue.defaultRuleset.rulesetVersion,
    val contentVersion: String = RulesetCatalogue.defaultRuleset.contentVersion,
    val lastCommitId: String,
    val savedAtEpochMs: Long,
    val adventure: AdventureState,
    val pendingAnimationResult: TurnResolutionResult? = null,
    val pendingPlaybackStepIndex: Int = 0,
    val lastCompletedTurnResult: TurnResolutionResult? = null,
    val playtestReport: PlaytestReport,
    val reducedMotionEnabled: Boolean = false,
    val soundEffectsEnabled: Boolean = true,
    val musicAmbienceEnabled: Boolean = true,
    val narrationEnabled: Boolean = true,
    val playbackSpeedMultiplier: Int = 1,
    val firstMatchTips: FirstMatchTipsProgress = FirstMatchTipsProgress(),
    val victoryProgress: VictoryProgress = VictoryProgress()
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

sealed class SaveLoadOutcome {
    data object NoSaveFound : SaveLoadOutcome()
    data class Loaded(val snapshot: SaveSnapshot) : SaveLoadOutcome()
    data class IncompatibleSave(
        val savedSchemaVersion: Int?,
        val savedRulesetVersion: String?,
        val savedContentVersion: String?,
        val salvagedReport: PlaytestReport?,
        val messagePt: String
    ) : SaveLoadOutcome()
    data class CorruptedSave(val messagePt: String) : SaveLoadOutcome()
}

open class SaveRepository(
    private val storageDir: File,
    @Volatile
    var writeFailureInjector: (() -> Throwable?)? = null
) {

    @Volatile
    var simulateWriteFailure: Boolean = false

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val saveFile: File
        get() = File(storageDir, "ressonancia_save_v1.json")

    private val tempFile: File
        get() = File(storageDir, "ressonancia_save_v1.json.tmp")

    private val reportFile: File
        get() = File(storageDir, "ressonancia_latest_report.json")

    private val reportTempFile: File
        get() = File(storageDir, "ressonancia_latest_report.json.tmp")

    private val prefsFile: File
        get() = File(storageDir, "ressonancia_prefs_v1.json")

    private val prefsTempFile: File
        get() = File(storageDir, "ressonancia_prefs_v1.json.tmp")

    init {
        if (!storageDir.exists()) {
            storageDir.mkdirs()
        }
    }

    fun hasSaveFile(): Boolean = saveFile.exists() && saveFile.length() > 0L

    @Synchronized
    fun savePreferencesAtomic(prefs: AppPreferencesSnapshot): Result<Unit> {
        return runCatching {
            if (!storageDir.exists() && !storageDir.mkdirs()) {
                throw IOException("Não foi possível criar o diretório de preferências: $storageDir")
            }
            val bytes = json.encodeToString(prefs).toByteArray(Charsets.UTF_8)
            writeAndSyncTempFile(prefsTempFile, bytes)
            if (simulateWriteFailure) {
                throw IOException("Falha simulada ao gravar preferências.")
            }
            writeFailureInjector?.invoke()?.let { throw it }
            replaceFileAtomically(prefsTempFile, prefsFile)
        }.onFailure {
            if (prefsTempFile.isFile) {
                runCatching { prefsTempFile.delete() }
            }
        }
    }

    @Synchronized
    fun loadPreferencesOrDefault(): AppPreferencesSnapshot {
        if (!prefsFile.exists()) return AppPreferencesSnapshot()
        return runCatching {
            json.decodeFromString<AppPreferencesSnapshot>(prefsFile.readText(Charsets.UTF_8))
        }.getOrDefault(AppPreferencesSnapshot())
    }

    /**
     * Atomically writes the snapshot to a temporary file, flushes/syncs to disk,
     * and replaces the main save file using an atomic filesystem move (never copying directly over the main file).
     * If writing or moving fails at any stage, the previous valid save file remains completely intact.
     */
    @Synchronized
    open fun saveAtomic(snapshot: SaveSnapshot): Result<Unit> {
        return runCatching {
            if (!storageDir.exists() && !storageDir.mkdirs()) {
                throw IOException("Não foi possível criar o diretório de salvamento: $storageDir")
            }
            val payloadBytes = json.encodeToString(snapshot).toByteArray(Charsets.UTF_8)
            val reportBytes = json.encodeToString(snapshot.playtestReport).toByteArray(Charsets.UTF_8)

            // 1. Write and fsync both temporary files before touching any target file
            writeAndSyncTempFile(tempFile, payloadBytes)
            writeAndSyncTempFile(reportTempFile, reportBytes)

            // 2. Check fault injection after temp files are written so we also verify temp cleanup + intact main save
            if (simulateWriteFailure) {
                throw IOException("Falha simulada de gravação antes da substituição atômica.")
            }
            writeFailureInjector?.invoke()?.let { throw it }

            // 3. Atomically replace the main save file and standalone report file without copyTo fallback
            replaceFileAtomically(tempFile, saveFile)
            replaceFileAtomically(reportTempFile, reportFile)
        }.onFailure {
            if (tempFile.isFile) {
                runCatching { tempFile.delete() }
            }
            if (reportTempFile.isFile) {
                runCatching { reportTempFile.delete() }
            }
        }
    }

    private fun writeAndSyncTempFile(targetTempFile: File, bytes: ByteArray) {
        if (simulateWriteFailure) {
            throw IOException("Falha simulada ao gravar arquivo temporário: ${targetTempFile.name}")
        }
        FileOutputStream(targetTempFile).use { fos ->
            fos.write(bytes)
            fos.flush()
            fos.fd.sync()
        }
    }

    protected open fun replaceFileAtomically(sourceTempFile: File, targetFile: File) {
        Files.move(
            sourceTempFile.toPath(),
            targetFile.toPath(),
            StandardCopyOption.REPLACE_EXISTING,
            StandardCopyOption.ATOMIC_MOVE
        )
    }

    /**
     * Loads the save file without silently deleting incompatible files (§4.1).
     */
    @Synchronized
    fun load(): SaveLoadOutcome {
        if (!saveFile.exists()) {
            return SaveLoadOutcome.NoSaveFound
        }
        return try {
            val rawText = saveFile.readText(Charsets.UTF_8)
            val snapshot = json.decodeFromString<SaveSnapshot>(rawText)
            val currentRuleset = RulesetCatalogue.defaultRuleset.rulesetVersion
            val currentContent = RulesetCatalogue.defaultRuleset.contentVersion

            // Any supported ruleset continues under its own rules (a T.1 save stays T.1), and so do the local test candidates
            // (5.0-T.3-cand4 and 5.0-J.5, chosen on purpose at creation: they never turn into another one); only unknown ones are refused.
            if (snapshot.schemaVersion != SaveSnapshot.CURRENT_SCHEMA_VERSION ||
                !RulesetCatalogue.isLocallyPlayable(snapshot.rulesetVersion, snapshot.contentVersion) ||
                snapshot.adventure.rulesetVersion != snapshot.rulesetVersion ||
                snapshot.adventure.contentVersion != snapshot.contentVersion
            ) {
                SaveLoadOutcome.IncompatibleSave(
                    savedSchemaVersion = snapshot.schemaVersion,
                    savedRulesetVersion = snapshot.rulesetVersion,
                    savedContentVersion = snapshot.contentVersion,
                    salvagedReport = snapshot.playtestReport,
                    messagePt = "O jogo salvo usa uma versão diferente de regras (${snapshot.rulesetVersion} / conteúdo ${snapshot.contentVersion}) " +
                        "que este aplicativo não sabe continuar (regras atuais: $currentRuleset / $currentContent; também continua " +
                        "${(RulesetCatalogue.supportedRulesets.keys + RulesetCatalogue.localPlaytestRulesets.keys).filter { it != currentRuleset }.joinToString()}). " +
                        "O arquivo não foi apagado automaticamente; você pode exportar o relatório anterior ou iniciar uma nova aventura."
                )
            } else {
                SaveLoadOutcome.Loaded(snapshot)
            }
        } catch (e: Exception) {
            val salvagedReport = loadStandaloneReportOrNull()
            if (salvagedReport != null) {
                SaveLoadOutcome.IncompatibleSave(
                    savedSchemaVersion = null,
                    savedRulesetVersion = salvagedReport.rulesetVersion,
                    savedContentVersion = salvagedReport.contentVersion,
                    salvagedReport = salvagedReport,
                    messagePt = "O arquivo salvo é incompatível com o schema atual, mas o relatório de teste continua disponível para exportação."
                )
            } else {
                SaveLoadOutcome.CorruptedSave(
                    messagePt = "Não foi possível ler o arquivo salvo local (${e.message ?: "formato inválido"})."
                )
            }
        }
    }

    fun loadStandaloneReportOrNull(): PlaytestReport? {
        if (!reportFile.exists()) return null
        return runCatching {
            json.decodeFromString<PlaytestReport>(reportFile.readText(Charsets.UTF_8))
        }.getOrNull()
    }

    // --- L1-4: registro de produto (ritmo e retenção) num arquivo próprio, fora do save da jornada ---

    private val productLogFile: File
        get() = File(storageDir, PRODUCT_LOG_FILE_NAME)

    private val productLogTempFile: File
        get() = File(storageDir, "$PRODUCT_LOG_FILE_NAME.tmp")

    /** Trava própria: a gravação em segundo plano do registro nunca espera (nem faz esperar) o save da jornada. */
    private val productLogLock = Any()

    /**
     * Grava o registro de produto (temporário + fsync + troca atômica). Não passa pelos injetores de falha do save: é medição, não estado
     * do jogo, e uma falha aqui só perde a medição.
     */
    fun saveProductLogAtomic(log: ProductTelemetryLog): Result<Unit> = synchronized(productLogLock) {
        runCatching {
            if (!storageDir.exists() && !storageDir.mkdirs()) {
                throw IOException("Não foi possível criar o diretório do registro de produto: $storageDir")
            }
            FileOutputStream(productLogTempFile).use { fos ->
                fos.write(json.encodeToString(log).toByteArray(Charsets.UTF_8))
                fos.flush()
                fos.fd.sync()
            }
            // Files.move direto (não o replaceFileAtomically aberto a testes de falha do save).
            Files.move(productLogTempFile.toPath(), productLogFile.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            Unit
        }.onFailure {
            if (productLogTempFile.isFile) runCatching { productLogTempFile.delete() }
        }
    }

    /** O registro de produto, ou null se não existe ou não pôde ser lido (um arquivo ilegível nunca derruba o jogo). */
    fun loadProductLogOrNull(): ProductTelemetryLog? = synchronized(productLogLock) {
        if (!productLogFile.isFile) null
        else runCatching { json.decodeFromString<ProductTelemetryLog>(productLogFile.readText(Charsets.UTF_8)) }.getOrNull()
    }

    companion object {
        /** L1-4: o arquivo do registro de produto, ao lado do save e das preferências (nunca dentro do save). */
        const val PRODUCT_LOG_FILE_NAME = "ressonancia_product_log_v1.json"
    }

    /** Profile survives a new adventure and can be read even when combat rules changed. */
    @Synchronized
    fun loadVictoryProgressOrDefault(): VictoryProgress = runCatching {
        if (!saveFile.exists()) VictoryProgress() else {
            val element = json.parseToJsonElement(saveFile.readText(Charsets.UTF_8)).jsonObject["victoryProgress"]
            element?.let { json.decodeFromJsonElement<VictoryProgress>(it) } ?: VictoryProgress()
        }
    }.getOrDefault(VictoryProgress())
}

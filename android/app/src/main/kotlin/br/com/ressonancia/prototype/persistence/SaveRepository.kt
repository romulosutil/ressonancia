package br.com.ressonancia.prototype.persistence

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.TurnResolutionResult
import br.com.ressonancia.core.replay.PlaytestReport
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
    /** Interruptor do debug para o modo aberto das jornadas. As cartas e Pontes emprestadas ficam em memória. */
    val j4UnlockAllTechniquesForTest: Boolean = true,
    val seenSolvarraPrologue: Boolean = false,
    val seenVolteriaPrologue: Boolean = false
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

    private var lastSavedReport: PlaytestReport? = null

    private val json = Json {
        prettyPrint = false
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
            val shouldWriteReport = snapshot.playtestReport != lastSavedReport || !reportFile.exists()
            val reportBytes = if (shouldWriteReport) {
                json.encodeToString(snapshot.playtestReport).toByteArray(Charsets.UTF_8)
            } else {
                null
            }

            // 1. Write and fsync temporary file(s) before touching any target file
            writeAndSyncTempFile(tempFile, payloadBytes)
            if (reportBytes != null) {
                writeAndSyncTempFile(reportTempFile, reportBytes)
            }

            // 2. Check fault injection after temp files are written so we also verify temp cleanup + intact main save
            if (simulateWriteFailure) {
                throw IOException("Falha simulada de gravação antes da substituição atômica.")
            }
            writeFailureInjector?.invoke()?.let { throw it }

            // 3. Atomically replace the main save file and (if changed) standalone report file without copyTo fallback
            replaceFileAtomically(tempFile, saveFile)
            if (reportBytes != null) {
                replaceFileAtomically(reportTempFile, reportFile)
                lastSavedReport = snapshot.playtestReport
            }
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
            syncFileDescriptor(fos)
        }
    }

    protected open fun syncFileDescriptor(fos: FileOutputStream) {
        fos.fd.sync()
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

            // Any supported ruleset continues under its own rules (a T.1 save stays T.1), and so does the local test candidate
            // (5.0-T.3-cand4, chosen on purpose at creation: it never turns into T.2); only unknown ones are refused.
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

    /** Profile survives a new adventure and can be read even when combat rules changed. */
    @Synchronized
    fun loadVictoryProgressOrDefault(): VictoryProgress = runCatching {
        if (!saveFile.exists()) VictoryProgress() else {
            val element = json.parseToJsonElement(saveFile.readText(Charsets.UTF_8)).jsonObject["victoryProgress"]
            element?.let { json.decodeFromJsonElement<VictoryProgress>(it) } ?: VictoryProgress()
        }
    }.getOrDefault(VictoryProgress())
}

@file:OptIn(ExperimentalSerializationApi::class)

package br.com.ressonancia.prototype.persistence

import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.collection.PlayerCollection
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Where a Diamond credit/debit came from. Only [GAME], [ACHIEVEMENT], [ADJUST] and [SHOP] exist (no ads, no money). */
@Serializable
enum class LedgerOrigin(val labelPt: String) {
    /** A journey discovery paid once per profile (0.6.0: `ach:` key); v1 files also hold the old `reward:{victoryId}` lines. */
    GAME("jogo"),
    /** One-off achievement (first victory over Kael, first "Em uníssono"). */
    ACHIEVEMENT("conquista"),
    /** Manual/support correction, and the 0.6.0 migration line (`migration:v1-v2`, amount 0). */
    ADJUST("ajuste"),
    /** Spent in the card shop (negative amount). */
    SHOP("loja")
}

/**
 * One append-only line of the Diamond ledger. [entryId] is deterministic (`ach:{eraId}:{siteId}:{variantId}:{kind}` since 0.6.0, with
 * [reason] `{kind of the event}·{victoryId}` saying which victory discovered it; `oneoff:{achievementId}`; `shop:{purchaseId}`;
 * `migration:v1-v2`; the v1 files' `reward:{victoryId}`, kept as they were), so replaying the same event never duplicates a line. No
 * timestamp: the file is reproducible.
 */
@Serializable
data class LedgerEntry(val entryId: String, val origin: LedgerOrigin, val amount: Int, val reason: String)

/**
 * What `ressonancia_collection_v2.json` holds: the device profile (collection, balance, redeemed discoveries), its ledger and the
 * profile's [Chronicle], committed together.
 *
 * The Crônica lives in the SAME file (not a sibling one): one atomic write ([CollectionRepository.saveAtomic]) carries the collection,
 * the ledger and the Crônica, so a crash can never leave a journey's pivots written without its Diamantes (or the reverse), and the
 * `.bak` / `.corrupt` / read-only guarantees of the collection cover the Crônica with no second recovery path. Schema 1
 * (`ressonancia_collection_v1.json`) had no Crônica; [CollectionV1ToV2] migrates it to an empty one.
 *
 * [codexSeen] (0.6.0 Etapa 4, B4.3): the codex keys this profile has seen and that paid nothing, in ascending order with no repeats: the
 * `SCENE` key of every echo variant shown, and, in an era without payment (Voltéria in pilot), the `FIGHT`/`BONUS`/`ENDING` keys won
 * there. It is NOT [PlayerCollection.redeemedAchievementKeys] (keys paid in Diamantes): keeping the two apart leaves the author's D5 (pay
 * or not, later, what was discovered in the pilot) open. Same file and same atomic write as the rest. Empty by default, and
 * [EncodeDefault] NEVER keeps it out of the file while empty, so a v2 file written before this field loads and is written again with the
 * same bytes (no new schema).
 */
@Serializable
data class CollectionProfile(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val collection: PlayerCollection = PlayerCollection(),
    val ledger: List<LedgerEntry> = emptyList(),
    val chronicle: Chronicle = Chronicle(),
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val codexSeen: List<String> = emptyList(),
    /** Onda 2: registros de vitória/bestiário unificados no perfil (e sincronizados na nuvem); omitido enquanto vazio. */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val victoryProgress: VictoryProgress = VictoryProgress()
) {
    /** [codexSeen] plus [keys], in ascending order with no repeats (the same set always gives the same list). */
    fun withCodexSeen(keys: Collection<String>): CollectionProfile {
        val next = (codexSeen + keys).distinct().sorted()
        return if (next == codexSeen) this else copy(codexSeen = next)
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 2

        /**
         * Schema assumed when the file has no `schemaVersion` key. Every collection file ever written (0.3.0 onwards) carries the key
         * (`encodeDefaults = true`), so a missing key can only be an older hand-edited/partial file: it is read as schema 1 and goes
         * through the migration chain like any schema-1 file. A missing key is never "newer" and never an empty profile.
         */
        const val SCHEMA_WHEN_MISSING = 1
    }
}

/**
 * Result of [CollectionRepository.load]; never an exception. No variant ever wrote an empty profile over a newer file or over a
 * file that a valid `.bak` could restore.
 */
sealed class CollectionLoad {
    abstract val profile: CollectionProfile

    /** No collection file at all (fresh profile, nothing written) or a valid file in the current schema. */
    data class Loaded(override val profile: CollectionProfile) : CollectionLoad()

    /**
     * Older schema upgraded by [CollectionMigrations]; the migrated profile was written. From the v1 file (`fromSchema = 1`): the v2 file
     * is created and the v1 file stays as it was (never written, renamed or deleted). From an older v2 file: that file became the `.bak`.
     */
    data class Migrated(override val profile: CollectionProfile, val fromSchema: Int) : CollectionLoad()

    /**
     * Written by a newer app. Nothing was written (no `.bak`, no `.corrupt`) and the repository stays read-only for the session.
     * [profile] is what could be read ignoring unknown fields ([profileReadable]) or an empty profile kept only in memory.
     */
    data class NewerSchemaReadOnly(
        override val profile: CollectionProfile,
        val fileSchema: Int,
        val profileReadable: Boolean
    ) : CollectionLoad()

    /**
     * The file was unreadable and the last good copy was restored: the v2 `.bak`, or, with [fromLegacyV1], the v1 file (or its `.bak`)
     * migrated again (the v2 file and its `.bak` were unusable, or the v1 file itself was unreadable and its `.bak` was good).
     * [corruptCopy] holds the bad bytes (for an unreadable v1 file it is the v1 file itself, kept untouched); when it is null the bad
     * bytes could not be preserved, so nothing was written and the repository is read-only for the session.
     * [v2Lost]: um arquivo v2 existia e ficou ilegível (o v1 voltou no lugar dele, e o que foi ganho depois da migração pode ter se
     * perdido). Falso quando nunca houve v2: o v1 estava ilegível e a coleção veio da cópia de reserva do v1.
     */
    data class RestoredFromBackup(
        override val profile: CollectionProfile,
        val corruptCopy: File?,
        val fromLegacyV1: Boolean = false,
        val v2Lost: Boolean = false
    ) : CollectionLoad()

    /**
     * The file was unreadable and there was no valid copy (v2 `.bak`, v1 file, v1 `.bak`): a fresh profile. [corruptCopy] holds the bad
     * bytes (the v1 file itself when only an unreadable v1 existed); when it is null they could not be preserved (or could not even be
     * read), so nothing was written and the repository is read-only for the session.
     */
    data class StartedFresh(override val profile: CollectionProfile, val corruptCopy: File?) : CollectionLoad()
}

/** What [CollectionRepository.saveAtomic] fails with while the collection is read-only. No file is touched. */
class CollectionReadOnlyException : IOException("A coleção está em somente leitura nesta sessão.")

/**
 * Device profile storage (jornada-0.3.0 section 1.5): its own file, never inside the adventure save, so the bytes of
 * `ressonancia_save_v1.json` are untouched. Same atomic pattern as [SaveRepository]: write a .tmp, fsync, ATOMIC_MOVE over the
 * target; on any failure the previous valid file stays intact and the .tmp is removed.
 *
 * Since 0.6.0 the profile is `ressonancia_collection_v2.json` ([FILE_NAME]). The 0.3.0-0.5.x file `ressonancia_collection_v1.json`
 * ([LEGACY_V1_FILE_NAME]) and its `.bak` are only READ (to migrate, or as the last good copy when the v2 file and its `.bak` are
 * unusable): never written, renamed, moved or deleted, and no `.corrupt` copy is made of them (the untouched v1 file is its own copy).
 *
 * Files next to the v2 file:
 * - `.bak`: the LAST GOOD COPY. Before each successful write replaces the main file, the current main file (if it is valid, in
 *   the current schema or migratable) is copied to `.bak` atomically (`.bak.tmp` + move).
 * - `.corrupt`, `.corrupt.1`, `.corrupt.2`, ...: bytes of unreadable files, one per occurrence; an existing copy is never
 *   overwritten.
 */
open class CollectionRepository(
    private val storageDir: File,
    @Volatile var writeFailureInjector: (() -> Throwable?)? = null,
    private val migrations: CollectionMigrations = CollectionMigrations.DEFAULT,
    /** Test hook: a non-null result for a file makes reading it fail as an I/O error would (the file is not touched). */
    @Volatile var readFailureInjector: ((File) -> Throwable?)? = null
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val file: File get() = File(storageDir, FILE_NAME)
    private val tempFile: File get() = File(storageDir, "$FILE_NAME.tmp")
    val backupFile: File get() = File(storageDir, "$FILE_NAME.bak")
    private val backupTempFile: File get() = File(storageDir, "$FILE_NAME.bak.tmp")
    private val corruptTempFile: File get() = File(storageDir, "$FILE_NAME.corrupt.tmp")

    /** The v1 file (read only). */
    val legacyV1File: File get() = File(storageDir, LEGACY_V1_FILE_NAME)
    /** The v1 `.bak` the 0.6.0 stage-0 code kept (read only). */
    val legacyV1BackupFile: File get() = File(storageDir, "$LEGACY_V1_FILE_NAME.bak")

    @Volatile
    private var readOnly: Boolean = false

    /** True after [load] found a newer file (or could not preserve an unreadable one): every [saveAtomic] fails without writing. */
    val isReadOnly: Boolean get() = readOnly

    /**
     * Reads `schemaVersion` first, then, for the v2 file:
     * - current schema and valid: [CollectionLoad.Loaded];
     * - newer schema: nothing written, read-only session ([CollectionLoad.NewerSchemaReadOnly]);
     * - older schema with a full migration path: migrated and written ([CollectionLoad.Migrated]);
     * - anything else (broken JSON, non-numeric schema, older schema without a path, invalid values such as negative Diamantes,
     *   decoding errors): the bad bytes go to a new `.corrupt` copy, then the v2 `.bak` is restored if valid
     *   ([CollectionLoad.RestoredFromBackup]); without it, the v1 file (or its `.bak`) is migrated again if valid
     *   ([CollectionLoad.RestoredFromBackup] with `fromLegacyV1`); only without any valid copy a fresh profile starts
     *   ([CollectionLoad.StartedFresh]). A newer v1 file found on that path makes the session read-only instead.
     *
     * With no v2 file ([loadWithoutCurrentFile]): a valid v1 file is migrated and the v2 file written ([CollectionLoad.Migrated] with
     * `fromSchema = 1`); a newer v1 file is [CollectionLoad.NewerSchemaReadOnly]; an unreadable v1 file falls back to the v1 `.bak`, then
     * to a fresh profile; no file at all is [CollectionLoad.Loaded] with a fresh profile and nothing written. The v1 files are never
     * written on any path. On both paths, a v1 file that exists but could not even be read (I/O, not unreadable content) makes the
     * session read-only with nothing written (corruptCopy null): the profile in memory is the v1 `.bak` migrated, or an empty one.
     */
    @Synchronized
    fun load(): CollectionLoad {
        readOnly = false
        if (!file.exists()) return loadWithoutCurrentFile()
        val bytes = readOrNull(file)
        return when (val inspection = bytes?.let(::inspect) ?: Inspection.Unreadable) {
            is Inspection.Valid ->
                if (inspection.fromSchema == CollectionProfile.CURRENT_SCHEMA_VERSION) CollectionLoad.Loaded(inspection.profile)
                else {
                    // The old file is valid (migratable), so saveAtomic keeps it as the .bak before replacing it. If this write fails,
                    // the migrated profile stays in memory and the next commit writes it.
                    saveAtomic(inspection.profile)
                    CollectionLoad.Migrated(inspection.profile, inspection.fromSchema)
                }
            is Inspection.Newer -> readOnlyNewer(inspection.fileSchema, inspection.profile)
            Inspection.Unreadable -> recoverFromUnreadable(bytes)
        }
    }

    private fun readOnlyNewer(fileSchema: Int, profile: CollectionProfile?): CollectionLoad {
        readOnly = true
        return CollectionLoad.NewerSchemaReadOnly(
            profile = profile ?: CollectionProfile(),
            fileSchema = fileSchema,
            profileReadable = profile != null
        )
    }

    /**
     * No v2 file. A valid v1 file (or, when it is missing or unreadable, a valid v1 `.bak`) is migrated and written as the v2 file; the
     * v1 files are left exactly as they were. If this write fails, the migrated profile stays in memory and the next commit writes it
     * (the v1 file is still there, so the next start migrates again). When the v1 file could not even be read (I/O), nothing is
     * written: the session is read-only with the best copy that could be read (the v1 `.bak` migrated, or an empty profile), so a
     * v2 file written now can never hide the v1 file from the next start.
     */
    private fun loadWithoutCurrentFile(): CollectionLoad = when (val legacy = inspectLegacy()) {
        is Legacy.Found -> when {
            legacy.readFailed -> {
                readOnly = true
                CollectionLoad.RestoredFromBackup(legacy.profile, corruptCopy = null, fromLegacyV1 = true)
            }
            else -> {
                saveAtomic(legacy.profile)
                if (legacy.source == legacyV1File || !legacyV1File.exists()) CollectionLoad.Migrated(legacy.profile, legacy.fromSchema)
                // The v1 file was unreadable: its bad bytes stay in the untouched v1 file, which is the "corrupt copy".
                else CollectionLoad.RestoredFromBackup(legacy.profile, corruptCopy = legacyV1File, fromLegacyV1 = true)
            }
        }
        is Legacy.Newer -> readOnlyNewer(legacy.fileSchema, legacy.profile)
        is Legacy.Absent -> when {
            !legacy.anyFile -> CollectionLoad.Loaded(CollectionProfile())
            // A v1 file that could not even be read (I/O): do not write a fresh profile that would hide it.
            legacy.readFailed -> {
                readOnly = true
                CollectionLoad.StartedFresh(CollectionProfile(), corruptCopy = null)
            }
            else -> {
                val fresh = CollectionProfile()
                saveAtomic(fresh)
                CollectionLoad.StartedFresh(fresh, corruptCopy = legacyV1File.takeIf { it.exists() } ?: legacyV1BackupFile)
            }
        }
    }

    private fun recoverFromUnreadable(badBytes: ByteArray?): CollectionLoad {
        val backupBytes = if (backupFile.isFile) readOrNull(backupFile) else null
        val backup = backupBytes?.let(::inspect) as? Inspection.Valid
        // No good v2 copy: the v1 file (never written since the migration) is the last good copy left.
        val legacy = if (backup == null) inspectLegacy() else null
        // A v1 file that could not even be read (I/O) may be the newest good copy: nothing at all is written (not even a .corrupt
        // copy), the session is read-only with the best copy that could be read, and the next start reads the v1 file again.
        if (legacy != null && legacy.readFailed) {
            readOnly = true
            return when (legacy) {
                is Legacy.Found -> CollectionLoad.RestoredFromBackup(legacy.profile, corruptCopy = null, fromLegacyV1 = true, v2Lost = true)
                else -> CollectionLoad.StartedFresh(CollectionProfile(), corruptCopy = null)
            }
        }
        val corruptCopy = badBytes?.let(::preserveCopy)
        // An unusable .bak (broken, or written by a newer app) would be replaced by the next save: keep its bytes too.
        val badBackupKept = when {
            backup != null || !backupFile.exists() -> true
            backupBytes == null -> false
            else -> preserveCopy(backupBytes) != null
        }
        val canWrite = corruptCopy != null && badBackupKept
        if (backup != null) {
            if (canWrite) saveAtomic(backup.profile) else readOnly = true
            return CollectionLoad.RestoredFromBackup(backup.profile, corruptCopy)
        }
        // A newer v1 is not overwritten by an empty profile either: read-only session (only the .corrupt copies above were written).
        return when (legacy) {
            is Legacy.Found -> {
                if (canWrite) saveAtomic(legacy.profile) else readOnly = true
                CollectionLoad.RestoredFromBackup(legacy.profile, corruptCopy, fromLegacyV1 = true, v2Lost = true)
            }
            is Legacy.Newer -> readOnlyNewer(legacy.fileSchema, legacy.profile)
            is Legacy.Absent, null -> {
                val fresh = CollectionProfile()
                if (canWrite) saveAtomic(fresh) else readOnly = true
                CollectionLoad.StartedFresh(fresh, corruptCopy)
            }
        }
    }

    private sealed class Legacy {
        /** True when a v1 file could not be read at all (I/O, not unreadable content): nothing may be written over it this session. */
        open val readFailed: Boolean get() = false

        /** A valid v1 file (or v1 `.bak`, [source]) migrated to the current schema; [readFailed]: the v1 file itself could not be read. */
        data class Found(val profile: CollectionProfile, val fromSchema: Int, val source: File, override val readFailed: Boolean) : Legacy()
        data class Newer(val fileSchema: Int, val profile: CollectionProfile?) : Legacy()
        /** No usable v1 copy. [anyFile]: some v1 file existed; [readFailed]: one of them could not be read at all (I/O). */
        data class Absent(val anyFile: Boolean, override val readFailed: Boolean) : Legacy()
    }

    /** Looks at the v1 file, then (if that is missing or unreadable) at the v1 `.bak`. Read only; never throws. */
    private fun inspectLegacy(): Legacy {
        var anyFile = false
        var readFailed = false
        for (candidate in listOf(legacyV1File, legacyV1BackupFile)) {
            if (!candidate.exists()) continue
            anyFile = true
            val bytes = if (candidate.isFile) readOrNull(candidate) else null
            if (bytes == null) {
                readFailed = true
                continue
            }
            when (val inspection = inspect(bytes)) {
                is Inspection.Valid -> return Legacy.Found(inspection.profile, inspection.fromSchema, candidate, readFailed)
                is Inspection.Newer -> return Legacy.Newer(inspection.fileSchema, inspection.profile)
                Inspection.Unreadable -> Unit
            }
        }
        return Legacy.Absent(anyFile, readFailed)
    }

    /** The bytes of [target], or null when it cannot be read (I/O, permission, or [readFailureInjector]). */
    private fun readOrNull(target: File): ByteArray? = runCatching {
        readFailureInjector?.invoke(target)?.let { throw it }
        target.readBytes()
    }.getOrNull()

    /** With [isReadOnly] this fails with [CollectionReadOnlyException] and touches no file. */
    @Synchronized
    open fun saveAtomic(profile: CollectionProfile): Result<Unit> {
        if (readOnly) return Result.failure(CollectionReadOnlyException())
        return runCatching {
            if (!storageDir.exists() && !storageDir.mkdirs()) {
                throw IOException("Não foi possível criar o diretório da coleção: $storageDir")
            }
            val bytes = json.encodeToString(profile).toByteArray(Charsets.UTF_8)
            writeSynced(tempFile, bytes)
            writeFailureInjector?.invoke()?.let { throw it }
            backUpCurrentFileIfValid()
            replaceFileAtomically(tempFile, file)
        }.onFailure {
            if (tempFile.isFile) runCatching { tempFile.delete() }
            if (backupTempFile.isFile) runCatching { backupTempFile.delete() }
        }
    }

    protected open fun replaceFileAtomically(source: File, target: File) {
        Files.move(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    /** The current main file becomes the `.bak` only when it is a good copy; a broken main file never replaces a good `.bak`. */
    private fun backUpCurrentFileIfValid() {
        if (!file.isFile) return
        val current = readOrNull(file) ?: return
        if (inspect(current) !is Inspection.Valid) return
        writeSynced(backupTempFile, current)
        replaceFileAtomically(backupTempFile, backupFile)
    }

    /** Writes [bytes] to the first free `.corrupt[.n]` name (never overwriting). Null when it could not be written. */
    private fun preserveCopy(bytes: ByteArray): File? = runCatching {
        if (!storageDir.exists() && !storageDir.mkdirs()) throw IOException("Diretório da coleção indisponível: $storageDir")
        val target = nextCorruptFile()
        writeSynced(corruptTempFile, bytes)
        if (target.exists()) throw IOException("Cópia já existe: ${target.name}")
        // No REPLACE_EXISTING: an earlier copy is never overwritten.
        Files.move(corruptTempFile.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE)
        target
    }.onFailure {
        if (corruptTempFile.isFile) runCatching { corruptTempFile.delete() }
    }.getOrNull()

    private fun nextCorruptFile(): File {
        for (index in 0 until MAX_CORRUPT_COPIES) {
            val candidate = corruptFile(storageDir, index)
            if (!candidate.exists()) return candidate
        }
        throw IOException("Cópias de arquivos ilegíveis demais em $storageDir")
    }

    private fun writeSynced(target: File, bytes: ByteArray) {
        FileOutputStream(target).use { out ->
            out.write(bytes)
            out.flush()
            out.fd.sync()
        }
    }

    private sealed class Inspection {
        /** Current schema, or older and migrated: [profile] is in the current schema. */
        data class Valid(val profile: CollectionProfile, val fromSchema: Int) : Inspection()
        /** Newer schema; [profile] is what the current model could read (unknown keys ignored), or null. */
        data class Newer(val fileSchema: Int, val profile: CollectionProfile?) : Inspection()
        data object Unreadable : Inspection()
    }

    /** Looks at `schemaVersion` alone first, then decodes. Never throws. */
    private fun inspect(bytes: ByteArray): Inspection {
        val root = runCatching { json.parseToJsonElement(bytes.toString(Charsets.UTF_8)) as? JsonObject }.getOrNull()
            ?: return Inspection.Unreadable
        val schema = when (val raw = root[CollectionMigrations.SCHEMA_KEY]) {
            null -> CollectionProfile.SCHEMA_WHEN_MISSING
            // Only a bare integer counts: "1", 1.5, null, objects and arrays are unreadable (never "newer").
            is JsonPrimitive -> if (raw.isString) return Inspection.Unreadable else raw.intOrNull ?: return Inspection.Unreadable
            else -> return Inspection.Unreadable
        }
        val current = CollectionProfile.CURRENT_SCHEMA_VERSION
        if (schema > current) return Inspection.Newer(schema, decodeOrNull(root))
        val upgraded = if (schema == current) root else migrations.migrate(root, schema, current) ?: return Inspection.Unreadable
        val profile = decodeOrNull(JsonObject(upgraded + (CollectionMigrations.SCHEMA_KEY to JsonPrimitive(current))))
            ?: return Inspection.Unreadable
        return Inspection.Valid(profile, schema)
    }

    /** Null on any decoding error, including the model's own checks (e.g. negative Diamantes in [PlayerCollection]). */
    private fun decodeOrNull(document: JsonObject): CollectionProfile? =
        runCatching { json.decodeFromJsonElement<CollectionProfile>(document) }.getOrNull()

    companion object {
        /** The profile file since 0.6.0 (schema 2). */
        const val FILE_NAME = "ressonancia_collection_v2.json"
        /** The 0.3.0-0.5.x profile file (schema 1): read to migrate, never written. */
        const val LEGACY_V1_FILE_NAME = "ressonancia_collection_v1.json"
        private const val MAX_CORRUPT_COPIES = 1000

        /** `.corrupt` for [index] 0, then `.corrupt.1`, `.corrupt.2`, ... */
        fun corruptFile(storageDir: File, index: Int): File =
            File(storageDir, if (index == 0) "$FILE_NAME.corrupt" else "$FILE_NAME.corrupt.$index")
    }
}

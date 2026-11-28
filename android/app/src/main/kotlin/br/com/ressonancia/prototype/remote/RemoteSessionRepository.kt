package br.com.ressonancia.prototype.remote

import br.com.ressonancia.core.model.HeroTurnPlan
import br.com.ressonancia.core.remote.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

@Serializable
data class RemoteSession(
    val baseUrl: String,
    val token: String,
    val registration: RoomRegistration,
    val code: String? = null,
    val registered: Boolean = false,
    val pendingCommand: RemoteCommand? = null,
    val draftContext: String? = null,
    val draft: HeroTurnPlan? = null,
    val playbackResultId: String? = null,
    val playbackStepIndex: Int = 0,
    val readResultId: String? = null,
    val firstMatchTips: br.com.ressonancia.prototype.persistence.FirstMatchTipsProgress = br.com.ressonancia.prototype.persistence.FirstMatchTipsProgress()
)

/** Kept outside Android backup and independent from the offline adventure/profile. */
class RemoteSessionRepository(private val directory: File) {
    private val file get() = File(directory, "remote-session.json")
    fun load(): RemoteSession? = if (file.exists()) RemoteProtocol.json.decodeFromString(file.readText()) else null
    @Synchronized fun save(session: RemoteSession) {
        check(directory.exists() || directory.mkdirs()) { "Falha ao criar armazenamento remoto." }
        val temp = File(directory, "remote-session.tmp")
        try {
            FileOutputStream(temp).use { it.write(RemoteProtocol.json.encodeToString(session).toByteArray()); it.fd.sync() }
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally { temp.delete() }
    }
    fun forget() { check(!file.exists() || file.delete()) { "Falha ao remover credencial local." } }
    fun export(view: RemoteRoomView): File {
        directory.mkdirs()
        // Only the already filtered wire view, never credentials or local/authoritative save.
        return File(directory, "relatorio-remoto-${view.code}.json").also {
            it.writeText(RemoteProtocol.json.encodeToString(view))
        }
    }
}

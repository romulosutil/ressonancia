package br.com.ressonancia.prototype

import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.remote.*
import br.com.ressonancia.prototype.remote.*
import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files

class RemoteSessionTest {
    @Test fun pendingRequestCredentialAndDraftSurviveRepositoryRecreation() {
        val dir = Files.createTempDirectory("remote-session").toFile()
        val repo = RemoteSessionRepository(dir)
        val plan = HeroTurnPlan(HeroId.ILSA, pings = listOf(PingType.BRIDGE))
        val command = RemoteCommand("abcdefghijklmnop", "context", 14, RemoteCommandKind.CONFIRM, plan)
        val session = RemoteSession("https://example.com", "a".repeat(64), RoomRegistration("abcdefghijklmnop"),
            "ABCDEFGH", true, command, "context", plan)
        repo.save(session)
        assertEquals(session, RemoteSessionRepository(dir).load())
        assertFalse(dir.resolve("remote-session.tmp").exists())
        repo.forget()
        assertNull(repo.load())
    }
    @Test fun creatingRoomCanResumeWithoutHavingReceivedCodeYet() {
        val dir = Files.createTempDirectory("remote-create").toFile()
        val session = RemoteSession("http://10.0.2.2:8080", "b".repeat(64), RoomRegistration("request_without_response"))
        RemoteSessionRepository(dir).save(session)
        val restored = RemoteSessionRepository(dir).load()!!
        assertNull(restored.code); assertFalse(restored.registered)
        assertEquals(session.registration.requestId, restored.registration.requestId)
        assertEquals(session.token, restored.token)
    }
    @Test fun internetRequiresHttpsAndUrlsCannotSmugglePathsCredentialsOrQueries() {
        assertEquals("https://example.com", RemoteHttpClient.normalizeUrl(" https://example.com/ "))
        listOf("http://127.0.0.1:8080", "http://10.0.2.2:8080", "http://192.168.1.2:8080", "http://172.16.1.2:8080").forEach {
            assertEquals(it, RemoteHttpClient.normalizeUrl(it))
        }
        listOf("http://example.com", "ftp://example.com", "https://user:secret@example.com", "https://example.com/path", "https://example.com?token=x", "http://172.32.1.2").forEach {
            try { RemoteHttpClient.normalizeUrl(it); fail("accepted $it") } catch (_: IllegalArgumentException) { }
        }
    }
}

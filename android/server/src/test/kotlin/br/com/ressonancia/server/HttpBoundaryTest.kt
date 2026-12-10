package br.com.ressonancia.server

import br.com.ressonancia.core.remote.*
import org.junit.Assert.*
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URI
import java.nio.file.Files

class HttpBoundaryTest {
    private fun request(server: RemoteServer, method: String, path: String, body: String? = null, contentType: String = "application/json"): Pair<Int, String> {
        val conn = URI("http://127.0.0.1:${server.port}$path").toURL().openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method; conn.connectTimeout = 3000; conn.readTimeout = 3000
            conn.setRequestProperty("Authorization", "Bearer ${"a".repeat(64)}")
            if (body != null) { conn.doOutput = true; conn.setRequestProperty("Content-Type", contentType); conn.outputStream.use { it.write(body.toByteArray()) } }
            val status = conn.responseCode
            assertEquals("no-store", conn.getHeaderField("Cache-Control"))
            return status to (if (status < 400) conn.inputStream else conn.errorStream).bufferedReader().use { it.readText() }
        } finally { conn.disconnect() }
    }
    @Test fun malformedRequestsAndOversizedBodiesCannotReachRoomState() {
        val store = RoomStore(Files.createTempDirectory("http-boundary"))
        RemoteServer(RoomService(store), port = 0).use { server ->
            server.start()
            assertEquals(200, request(server, "GET", "/health").first)
            assertEquals(404, request(server, "GET", "/remote-data").first)
            assertEquals(404, request(server, "POST", "/v1/rooms/../join", "{}").first)
            assertEquals(400, request(server, "POST", "/v1/rooms", "{bad").first)
            assertEquals(400, request(server, "POST", "/v1/rooms", "{\"requestId\":\"abcdefghijklmnop\",\"seed\":5}").first)
            assertEquals(413, request(server, "POST", "/v1/rooms", " ".repeat(32769)).first)
            assertEquals(415, request(server, "POST", "/v1/rooms", "{}", "text/plain").first)
            assertTrue(store.loadAll().isEmpty())
        }
    }
    @Test fun pollAndCommandRequestsHaveBoundedRate() {
        RemoteServer(RoomService(RoomStore(Files.createTempDirectory("http-rate"))), port = 0, requestLimit = 2).use { server ->
            server.start()
            assertEquals(200, request(server, "GET", "/health").first)
            assertEquals(200, request(server, "GET", "/health").first)
            assertEquals(429, request(server, "GET", "/health").first)
        }
    }

    @Test fun conditionalGetReturns304WithEmptyBodyAndSkipsPlaybackProjection() {
        val store = RoomStore(Files.createTempDirectory("http-etag"))
        val service = RoomService(store)
        val rhenToken = "a".repeat(64)
        val ilsaToken = "b".repeat(64)
        val created = service.create(rhenToken, RoomRegistration("req-create-etag-0001", br.com.ressonancia.core.model.HeroId.RHEN))
        val code = created.code
        service.join(code, ilsaToken, RoomRegistration("req-join-etag-00001", br.com.ressonancia.core.model.HeroId.ILSA))
        fun send(token: String, kind: RemoteCommandKind, option: String? = null, plan: br.com.ressonancia.core.model.HeroTurnPlan? = null) {
            val v = service.view(code, token)
            service.command(code, token, RemoteCommand(java.util.UUID.randomUUID().toString(), v.context, v.revision, kind, plan, option, null, v.result?.resultId))
        }
        send(rhenToken, RemoteCommandKind.VOTE, option = "opt_rota_vila")
        send(ilsaToken, RemoteCommandKind.VOTE, option = "opt_rota_vila")
        send(rhenToken, RemoteCommandKind.CONFIRM)
        send(ilsaToken, RemoteCommandKind.CONFIRM)

        RemoteServer(service, port = 0).use { server ->
            server.start()
            fun rawGet(token: String, ifNoneMatch: String? = null, viewLevel: String? = RemoteProtocol.VIEW_LEVEL.toString()): Triple<Int, String?, ByteArray> {
                val conn = URI("http://127.0.0.1:${server.port}/v1/rooms/$code").toURL().openConnection() as HttpURLConnection
                try {
                    conn.requestMethod = "GET"; conn.connectTimeout = 3000; conn.readTimeout = 3000
                    conn.setRequestProperty("Authorization", "Bearer $token")
                    if (viewLevel != null) conn.setRequestProperty(RemoteProtocol.VIEW_HEADER, viewLevel)
                    if (ifNoneMatch != null) conn.setRequestProperty("If-None-Match", ifNoneMatch)
                    val status = conn.responseCode
                    assertEquals("no-store", conn.getHeaderField("Cache-Control"))
                    assertTrue(conn.getHeaderField("Vary")?.contains(LegacyViewCompat.VIEW_HEADER) == true)
                    val body = if (status == 304) ByteArray(0)
                        else (if (status < 400) conn.inputStream else conn.errorStream)?.use { it.readBytes() } ?: ByteArray(0)
                    return Triple(status, conn.getHeaderField("ETag"), body)
                } finally { conn.disconnect() }
            }

            // 1. Initial GET without If-None-Match returns 200 OK with strong ETag and full body.
            val (status1, etag1, body1) = rawGet(rhenToken)
            assertEquals(200, status1)
            assertNotNull(etag1)
            assertTrue("Expected strong quoted ETag, got $etag1", etag1!!.startsWith("\"") && etag1.endsWith("\""))
            assertTrue(body1.isNotEmpty())

            // 2. Repeated GET with matching If-None-Match returns 304 with 0 bytes and skips playback build.
            val buildsAfterFirst = service.playbackBuildCount
            val (status304, etag304, body304) = rawGet(rhenToken, ifNoneMatch = etag1)
            assertEquals(304, status304)
            assertEquals(etag1, etag304)
            assertEquals(0, body304.size)
            assertEquals(buildsAfterFirst, service.playbackBuildCount)

            // 3. GET without If-None-Match still returns 200 OK with full view.
            val (statusUnconditional, etagUnconditional, bodyUnconditional) = rawGet(rhenToken, ifNoneMatch = null)
            assertEquals(200, statusUnconditional)
            assertEquals(etag1, etagUnconditional)
            assertArrayEquals(body1, bodyUnconditional)

            // 4. Different viewLevel produces a distinct ETag (no cross-level 304 collision).
            val (statusLegacy, etagLegacy, _) = rawGet(rhenToken, ifNoneMatch = etag1, viewLevel = null)
            assertEquals(200, statusLegacy)
            assertNotEquals(etag1, etagLegacy)

            // 5. RemoteHttpClient.viewIfChanged handles 200, 304, and subsequent revision updates.
            val client = RemoteHttpClient("http://127.0.0.1:${server.port}", rhenToken)
            val firstPoll = client.viewIfChanged(code, null)
            assertNotNull(firstPoll.view)
            assertEquals(etag1, firstPoll.etag)
            val idlePoll = client.viewIfChanged(code, firstPoll.etag)
            assertNull(idlePoll.view)
            assertEquals(etag1, idlePoll.etag)

            // Mutate room via ACK_RESULT -> old ETag must return 200 OK with updated view and new ETag.
            send(rhenToken, RemoteCommandKind.ACK_RESULT)
            val updatedPoll = client.viewIfChanged(code, firstPoll.etag)
            assertNotNull(updatedPoll.view)
            assertNotEquals(firstPoll.etag, updatedPoll.etag)
            assertTrue(updatedPoll.view!!.ownResultAck)
        }
    }
}

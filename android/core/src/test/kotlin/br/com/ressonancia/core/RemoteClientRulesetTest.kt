package br.com.ressonancia.core

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.remote.RemoteHttpClient
import br.com.ressonancia.core.remote.RoomRegistration
import com.sun.net.httpserver.HttpServer
import org.junit.Assert.*
import org.junit.Test
import java.net.InetSocketAddress

/**
 * The 0.2.4 client accepts views of every supported ruleset (a T.1 room on a 0.2.1/0.2.3 server keeps playing)
 * and still refuses unknown rules. New rooms are asked with T.2.
 */
class RemoteClientRulesetTest {
    private val recorded = javaClass.getResourceAsStream("/compat/server-0.2.2-views/combat-planning.json")!!
        .use { it.readBytes().toString(Charsets.UTF_8) }

    private fun serving(body: String, block: (RemoteHttpClient) -> Unit) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            val bytes = body.toByteArray(Charsets.UTF_8)
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        try { block(RemoteHttpClient("http://127.0.0.1:${server.address.port}", "a".repeat(64))) } finally { server.stop(0) }
    }

    @Test fun viewsOfT1AndT2RoomsDecodeAndUnknownRulesAreRefused() {
        assertTrue(recorded.contains("\"rulesetVersion\":\"5.0-T.1\""))
        serving(recorded) { assertEquals("5.0-T.1", it.view("ABCDEFGH").rulesetVersion) }
        serving(recorded.replace("\"5.0-T.1\"", "\"5.0-T.2\"")) { assertEquals("5.0-T.2", it.view("ABCDEFGH").rulesetVersion) }
        serving(recorded.replace("\"5.0-T.1\"", "\"5.0-T.9\"")) { client ->
            val e = assertThrows(IllegalStateException::class.java) { client.view("ABCDEFGH") }
            assertEquals("Regras ou conteúdo incompatíveis.", e.message)
        }
        serving(recorded.replace("\"contentVersion\":\"0.2.0\"", "\"contentVersion\":\"0.1.0\"")) { client ->
            assertThrows(IllegalStateException::class.java) { client.view("ABCDEFGH") }
        }
    }

    @Test fun newRoomsAreRequestedWithTheCurrentDefaultRuleset() {
        val registration = RoomRegistration("a".repeat(16))
        assertEquals("5.0-T.2", registration.rulesetVersion)
        assertEquals(RulesetCatalogue.defaultRuleset.contentVersion, registration.contentVersion)
    }
}

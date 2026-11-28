package br.com.ressonancia.core

import br.com.ressonancia.core.remote.RemoteProtocol
import br.com.ressonancia.core.remote.RemoteRoomView
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

/** New app + 0.2.2 server: views recorded from the 0.2.2 server must decode with the current classes, losing nothing. */
class OldServerViewDecodeTest {
    private val fixtures = listOf("combat-planning", "combat-with-playback", "scene-after-combat")

    @Test fun viewsFromThe022ServerDecodeStrictlyAndRoundTripWithoutLoss() {
        for (name in fixtures) {
            val text = javaClass.getResourceAsStream("/compat/server-0.2.2-views/$name.json")!!.use { it.readBytes().toString(Charsets.UTF_8) }
            for (json in listOf(RemoteProtocol.json, RemoteProtocol.clientJson)) {
                val view = json.decodeFromString(RemoteRoomView.serializer(), text)
                val back = Json.parseToJsonElement(RemoteProtocol.json.encodeToString(RemoteRoomView.serializer(), view))
                assertTrue("$name perdeu dados", contains(back, Json.parseToJsonElement(text)))
            }
        }
    }

    @Test fun clientDecodingIgnoresUnknownKeysButStrictJsonDoesNot() {
        val text = javaClass.getResourceAsStream("/compat/server-0.2.2-views/combat-planning.json")!!.use { it.readBytes().toString(Charsets.UTF_8) }
        val obj = Json.parseToJsonElement(text).jsonObject
        val combat = obj.getValue("combat").jsonObject
        val preview = combat.getValue("preview").jsonObject
        val future = JsonObject(obj + ("someFutureField" to JsonPrimitive(true)) + ("combat" to JsonObject(combat +
            ("preview" to JsonObject(preview + ("futureList" to JsonArray(listOf(JsonPrimitive(1))))))))).toString()
        assertEquals(RemoteProtocol.clientJson.decodeFromString(RemoteRoomView.serializer(), text),
            RemoteProtocol.clientJson.decodeFromString(RemoteRoomView.serializer(), future))
        assertThrows(kotlinx.serialization.SerializationException::class.java) {
            RemoteProtocol.json.decodeFromString(RemoteRoomView.serializer(), future)
        }
    }

    private fun contains(big: JsonElement, small: JsonElement): Boolean = when (small) {
        is JsonObject -> big is JsonObject && small.all { (k, v) -> big[k]?.let { contains(it, v) } == true }
        is JsonArray -> big is JsonArray && big.size == small.size && small.indices.all { contains(big[it], small[it]) }
        else -> big == small
    }
}

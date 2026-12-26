package br.com.ressonancia.server

import br.com.ressonancia.core.collection.CombatGrade
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.remote.RemoteProtocol
import br.com.ressonancia.core.wave2.*
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.net.HttpURLConnection
import java.net.URL

class Wave2ServerTest {

    @get:Rule
    val folders = TemporaryFolder()

    private fun request(url: String, method: String = "GET", token: String? = null, body: String? = null): Pair<Int, String> {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = method
        if (!token.isNullOrBlank()) conn.setRequestProperty("Authorization", "Bearer $token")
        if (body != null) {
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        conn.disconnect()
        return code to text
    }

    @Test
    fun `wave2 endpoints handle time, auth, cloud merge conflict, billing guard and daily leaderboard`() {
        val dir = folders.newFolder("w2_server").toPath()
        var nowMs = 20_500L * TrustedClock.MS_PER_DAY + 1_000L
        val fakeVerifier = object : PurchaseVerifier {
            override fun verify(request: PurchaseVerificationRequest): PurchaseVerificationResponse =
                if (request.purchaseToken == "valid_tok") {
                    PurchaseVerificationResponse(ReceiptVerificationStatus.VERIFIED, request.productId, "OK", "ORD-1")
                } else {
                    PurchaseVerificationResponse(ReceiptVerificationStatus.INVALID_RECEIPT, request.productId, "Inválido")
                }
        }
        val wave2 = Wave2Service(dir.resolve("wave2"), clockMs = { nowMs }, timeHmacSecret = "test_secret", purchaseVerifier = fakeVerifier)
        RemoteServer(RoomService(RoomStore(dir)), host = "127.0.0.1", port = 0, wave2 = wave2).use { server ->
            server.start()
            val base = "http://127.0.0.1:${server.port}"

            // 1. Server Time com assinatura HMAC
            val (tCode, tBody) = request("$base/v1/time")
            assertEquals(200, tCode)
            val timeSnap = RemoteProtocol.json.decodeFromString<ServerTimeSnapshot>(tBody)
            assertEquals(20_500L, timeSnap.serverEpochDay)
            assertNotNull(timeSnap.hmacSha256)

            // 2. Registro de dispositivo
            val (aCode, aBody) = request("$base/v1/auth/device", "POST")
            assertEquals(200, aCode)
            val auth = RemoteProtocol.json.decodeFromString<DeviceAuthResponse>(aBody)
            assertTrue(auth.token.length >= 32)

            // 3. Cloud profile inicialmente ausente -> PUT v1 -> conflito 409 em baseVersion 0 -> PUT v2
            assertEquals(404, request("$base/v1/cloud/profile", token = auth.token).first)
            val p1 = CloudProfilePayload(PlayerCollection(unlocked = mapOf(HeroId.RHEN to setOf(CardAbilityId.CORTE_SOLAR)), diamonds = 60))
            val (put1Code, put1Body) = request("$base/v1/cloud/profile", "PUT", auth.token, RemoteProtocol.json.encodeToString(CloudSyncRequest(0, p1)))
            assertEquals(200, put1Code)
            val rec1 = RemoteProtocol.json.decodeFromString<CloudProfileRecord>(put1Body)
            assertEquals(1L, rec1.version)

            val (confCode, _) = request("$base/v1/cloud/profile", "PUT", auth.token, RemoteProtocol.json.encodeToString(CloudSyncRequest(0, p1)))
            assertEquals(409, confCode)

            val p2 = CloudProfilePayload(PlayerCollection(unlocked = mapOf(HeroId.ILSA to setOf(CardAbilityId.LANCA_DE_CRISTAL)), diamonds = 80))
            val (put2Code, put2Body) = request("$base/v1/cloud/profile", "PUT", auth.token, RemoteProtocol.json.encodeToString(CloudSyncRequest(1, p2)))
            assertEquals(200, put2Code)
            val rec2 = RemoteProtocol.json.decodeFromString<CloudProfileRecord>(put2Body)
            assertEquals(2L, rec2.version)
            assertEquals(setOf(CardAbilityId.CORTE_SOLAR), rec2.payload.collection.unlocked[HeroId.RHEN])
            assertEquals(setOf(CardAbilityId.LANCA_DE_CRISTAL), rec2.payload.collection.unlocked[HeroId.ILSA])

            // 4. Billing verify idempotente
            val reqOk = PurchaseVerificationRequest(BillingProductCatalogue.PRODUCT_ELO_PASS_GOLDEN, "valid_tok")
            val (b1Code, b1Body) = request("$base/v1/billing/verify", "POST", auth.token, RemoteProtocol.json.encodeToString(reqOk))
            assertEquals(200, b1Code)
            assertEquals(ReceiptVerificationStatus.VERIFIED, RemoteProtocol.json.decodeFromString<PurchaseVerificationResponse>(b1Body).status)

            val (b2Code, b2Body) = request("$base/v1/billing/verify", "POST", auth.token, RemoteProtocol.json.encodeToString(reqOk))
            assertEquals(200, b2Code)
            assertEquals(ReceiptVerificationStatus.ALREADY_CONSUMED, RemoteProtocol.json.decodeFromString<PurchaseVerificationResponse>(b2Body).status)

            // 5. Desafio Diário e placar
            val (dcCode, dcBody) = request("$base/v1/daily/challenge")
            assertEquals(200, dcCode)
            val challenge = RemoteProtocol.json.decodeFromString<DailyChallengeDefinition>(dcBody)
            assertEquals(20_500L, challenge.epochDay)

            val sub = DailyScoreSubmission(20_500L, CombatGrade.S, 3, 1450, "RhenTester")
            val (sCode, sBody) = request("$base/v1/daily/scores", "POST", auth.token, RemoteProtocol.json.encodeToString(sub))
            assertEquals(200, sCode)
            val board = RemoteProtocol.json.decodeFromString<List<DailyLeaderboardEntry>>(sBody)
            assertEquals(1, board.size)
            assertEquals(1, board.first().rank)
            assertEquals("RhenTester", board.first().displayAlias)
        }
    }

    @Test
    fun `unconfigured billing verifier refuses fake receipts with 503`() {
        val dir = folders.newFolder("w2_unconf").toPath()
        val svc = Wave2Service(dir)
        val auth = svc.registerDevice()
        val (status, resp) = svc.verifyPurchase(
            auth.token,
            PurchaseVerificationRequest(BillingProductCatalogue.PRODUCT_ELO_PASS_GOLDEN, "any_token")
        )
        assertEquals(503, status)
        assertEquals(ReceiptVerificationStatus.BILLING_NOT_CONFIGURED, resp.status)
    }

    @Test
    fun `google play developer api v3 verifier validates inapp and subscription responses`() {
        val mockApi = com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 8)
        mockApi.createContext("/") { ex ->
            val path = ex.requestURI.path
            val body = when {
                path.contains("/products/elo_pass_golden/tokens/good_inapp") ->
                    """{"purchaseState":0,"orderId":"GPA.1234"}"""
                path.contains("/products/elo_pass_golden/tokens/bad_inapp") ->
                    """{"purchaseState":1}"""
                path.contains("/subscriptionsv2/tokens/good_sub") ->
                    """{"subscriptionState":"SUBSCRIPTION_STATE_ACTIVE","latestOrderId":"GPA.SUB.9"}"""
                else -> """{"error":"not_found"}"""
            }
            val code = if (body.contains("error")) 404 else 200
            val bytes = body.toByteArray(Charsets.UTF_8)
            ex.responseHeaders.set("Content-Type", "application/json")
            ex.sendResponseHeaders(code, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }
        }
        mockApi.start()
        try {
            val base = "http://127.0.0.1:${mockApi.address.port}"
            val verifier = GooglePlayPurchaseVerifier(accessTokenProvider = { "oauth_tok" }, apiBaseUrl = base)
            val okInapp = verifier.verify(PurchaseVerificationRequest(BillingProductCatalogue.PRODUCT_ELO_PASS_GOLDEN, "good_inapp"))
            assertEquals(ReceiptVerificationStatus.VERIFIED, okInapp.status)
            assertEquals("GPA.1234", okInapp.serverOrderId)

            val badInapp = verifier.verify(PurchaseVerificationRequest(BillingProductCatalogue.PRODUCT_ELO_PASS_GOLDEN, "bad_inapp"))
            assertEquals(ReceiptVerificationStatus.INVALID_RECEIPT, badInapp.status)

            val okSub = verifier.verify(PurchaseVerificationRequest(BillingProductCatalogue.PRODUCT_CLUB_SUPER_NARRATOR, "good_sub"))
            assertEquals(ReceiptVerificationStatus.VERIFIED, okSub.status)
            assertEquals("GPA.SUB.9", okSub.serverOrderId)
        } finally {
            mockApi.stop(0)
        }
    }
}

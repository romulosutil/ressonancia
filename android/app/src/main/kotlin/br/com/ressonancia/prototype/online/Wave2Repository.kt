package br.com.ressonancia.prototype.online

import br.com.ressonancia.core.remote.RemoteProtocol
import br.com.ressonancia.core.wave2.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

@Serializable
data class Wave2LocalState(
    val serverBaseUrl: String = "",
    val deviceId: String? = null,
    val deviceToken: String? = null,
    val lastServerTime: ServerTimeSnapshot? = null,
    val lastCloudSyncEpochMs: Long = 0L,
    val lastKnownCloudVersion: Long = 0L,
    val cachedLeaderboard: List<DailyLeaderboardEntry> = emptyList(),
    val lastSyncMessagePt: String? = null
)

sealed class CloudSyncResult {
    data class Synced(val record: CloudProfileRecord, val messagePt: String) : CloudSyncResult()
    data class Offline(val messagePt: String) : CloudSyncResult()
    data class Error(val messagePt: String) : CloudSyncResult()
}

/**
 * Repositório offline-first da Onda 2 (armazenado fora do backup automático do Android em `noBackupFilesDir/wave2/`).
 * Orquestra relógio confiável, registro de dispositivo, sincronização de nuvem com re-merge em `409 CONFLICT`
 * e Desafio Diário com placar.
 */
class Wave2Repository(
    private val directory: File,
    private val client: Wave2Client = Wave2Client(),
    private val allowLoopbackHttp: Boolean = false,
    private val monotonicClockMs: () -> Long = { System.nanoTime() / 1_000_000L },
    private val localEpochDayProvider: () -> Long = { java.time.LocalDate.now(java.time.ZoneId.systemDefault()).toEpochDay() }
) {
    private val file: File get() = File(directory, "wave2-state.json")
    private var anchorMonotonicMs: Long? = null
    private var state: Wave2LocalState = load()

    val currentState: Wave2LocalState get() = state

    private fun load(): Wave2LocalState {
        if (!file.exists()) return Wave2LocalState()
        return runCatching { RemoteProtocol.json.decodeFromString<Wave2LocalState>(file.readText()) }
            .getOrDefault(Wave2LocalState())
    }

    @Synchronized
    private fun save(next: Wave2LocalState) {
        directory.mkdirs()
        val tmp = File(directory, "wave2-state.tmp")
        try {
            FileOutputStream(tmp).use {
                it.write(RemoteProtocol.json.encodeToString(next).toByteArray(Charsets.UTF_8))
                it.fd.sync()
            }
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            state = next
        } finally {
            tmp.delete()
        }
    }

    fun configureServerUrl(rawUrl: String): Boolean {
        val clean = if (rawUrl.isBlank()) "" else client.validateBaseUrl(rawUrl, allowLoopbackHttp) ?: return false
        save(state.copy(serverBaseUrl = clean, deviceId = if (clean != state.serverBaseUrl) null else state.deviceId,
            deviceToken = if (clean != state.serverBaseUrl) null else state.deviceToken))
        return true
    }

    fun effectiveEpochDay(maxEpochDaySeen: Long): Long =
        TrustedClock.effectiveEpochDay(
            localEpochDay = localEpochDayProvider(),
            maxEpochDaySeen = maxEpochDaySeen,
            serverSnapshot = state.lastServerTime,
            anchorMonotonicMs = anchorMonotonicMs,
            nowMonotonicMs = monotonicClockMs()
        )

    fun refreshServerTime(): Pair<ServerTimeSnapshot?, String> {
        val base = state.serverBaseUrl.ifBlank {
            return null to "Nenhum servidor configurado. Usando proteção monotônica local."
        }
        return when (val out = client.fetchServerTime(base)) {
            is Wave2HttpOutcome.Ok -> {
                anchorMonotonicMs = monotonicClockMs()
                save(state.copy(lastServerTime = out.value, lastSyncMessagePt = "Relógio sincronizado com o servidor."))
                out.value to "Relógio sincronizado (dia ${out.value.serverEpochDay})."
            }
            is Wave2HttpOutcome.Unavailable -> null to out.messagePt
            is Wave2HttpOutcome.Failure -> null to out.messagePt
            is Wave2HttpOutcome.Conflict, is Wave2HttpOutcome.NotFound -> null to "Resposta inesperada do servidor."
        }
    }

    private fun ensureAuthToken(baseUrl: String): String? {
        state.deviceToken?.takeIf { it.isNotBlank() }?.let { return it }
        val authOut = client.registerDevice(baseUrl)
        if (authOut is Wave2HttpOutcome.Ok) {
            save(state.copy(deviceId = authOut.value.deviceId, deviceToken = authOut.value.token))
            return authOut.value.token
        }
        return null
    }

    fun syncProfile(localPayload: CloudProfilePayload): CloudSyncResult {
        val base = state.serverBaseUrl.ifBlank {
            return CloudSyncResult.Offline("Configure o endereço HTTPS do servidor para ativar o Cloud Save.")
        }
        val token = ensureAuthToken(base)
            ?: return CloudSyncResult.Offline("Não foi possível autenticar com o servidor agora. Seu save local continua intacto.")

        val baseVersion = maxOf(state.lastKnownCloudVersion, localPayload.collection.meta.cloudSyncVersion)
        return when (val first = client.putCloudProfile(base, token, CloudSyncRequest(baseVersion, localPayload))) {
            is Wave2HttpOutcome.Ok -> {
                save(
                    state.copy(
                        lastCloudSyncEpochMs = first.value.updatedAtMs,
                        lastKnownCloudVersion = first.value.version,
                        lastSyncMessagePt = "Nuvem sincronizada (v${first.value.version})."
                    )
                )
                CloudSyncResult.Synced(first.value, "Perfil sincronizado na nuvem (v${first.value.version}).")
            }
            is Wave2HttpOutcome.Conflict -> {
                val merged = CloudProfileMerger.merge(
                    local = localPayload,
                    remote = first.serverRecord.payload,
                    preferLocalBalances = true
                )
                when (val retry = client.putCloudProfile(base, token, CloudSyncRequest(first.serverRecord.version, merged))) {
                    is Wave2HttpOutcome.Ok -> {
                        save(
                            state.copy(
                                lastCloudSyncEpochMs = retry.value.updatedAtMs,
                                lastKnownCloudVersion = retry.value.version,
                                lastSyncMessagePt = "Conflito resolvido e nuvem sincronizada (v${retry.value.version})."
                            )
                        )
                        CloudSyncResult.Synced(retry.value, "Conflito mesclado sem perdas (v${retry.value.version}).")
                    }
                    is Wave2HttpOutcome.Unavailable -> CloudSyncResult.Offline(retry.messagePt)
                    is Wave2HttpOutcome.Failure -> CloudSyncResult.Error(retry.messagePt)
                    else -> CloudSyncResult.Error("Falha ao concluir mesclagem na nuvem.")
                }
            }
            is Wave2HttpOutcome.Unavailable -> CloudSyncResult.Offline(first.messagePt)
            is Wave2HttpOutcome.Failure -> CloudSyncResult.Error(first.messagePt)
            is Wave2HttpOutcome.NotFound -> CloudSyncResult.Error(first.messagePt)
        }
    }

    fun fetchLeaderboard(epochDay: Long? = null): Pair<List<DailyLeaderboardEntry>, String?> {
        val base = state.serverBaseUrl.ifBlank { return state.cachedLeaderboard to null }
        return when (val out = client.fetchDailyLeaderboard(base, epochDay)) {
            is Wave2HttpOutcome.Ok -> {
                save(state.copy(cachedLeaderboard = out.value))
                out.value to null
            }
            is Wave2HttpOutcome.Unavailable -> state.cachedLeaderboard to out.messagePt
            is Wave2HttpOutcome.Failure -> state.cachedLeaderboard to out.messagePt
            else -> state.cachedLeaderboard to null
        }
    }

    fun submitDailyScore(submission: DailyScoreSubmission): Pair<List<DailyLeaderboardEntry>, String> {
        val base = state.serverBaseUrl.ifBlank {
            return state.cachedLeaderboard to "Pontuação salva localmente. Configure o servidor para enviar ao placar."
        }
        val token = ensureAuthToken(base)
            ?: return state.cachedLeaderboard to "Sem conexão para enviar ao placar agora."
        return when (val out = client.submitDailyScore(base, token, submission)) {
            is Wave2HttpOutcome.Ok -> {
                save(state.copy(cachedLeaderboard = out.value))
                out.value to "Pontuação registrada no placar do dia!"
            }
            is Wave2HttpOutcome.Unavailable -> state.cachedLeaderboard to out.messagePt
            is Wave2HttpOutcome.Failure -> state.cachedLeaderboard to out.messagePt
            else -> state.cachedLeaderboard to "Resposta inesperada ao enviar placar."
        }
    }

    fun verifyPurchaseWithServer(request: PurchaseVerificationRequest): PurchaseVerificationResponse {
        val base = state.serverBaseUrl.ifBlank {
            return PurchaseVerificationResponse(
                status = ReceiptVerificationStatus.BILLING_NOT_CONFIGURED,
                productId = request.productId,
                messagePt = "Servidor de verificação ainda não configurado."
            )
        }
        val token = ensureAuthToken(base) ?: return PurchaseVerificationResponse(
            status = ReceiptVerificationStatus.BILLING_NOT_CONFIGURED,
            productId = request.productId,
            messagePt = "Não foi possível autenticar para validar o recibo."
        )
        return when (val out = client.verifyPurchase(base, token, request)) {
            is Wave2HttpOutcome.Ok -> out.value
            is Wave2HttpOutcome.Unavailable -> PurchaseVerificationResponse(
                status = ReceiptVerificationStatus.BILLING_NOT_CONFIGURED,
                productId = request.productId,
                messagePt = out.messagePt
            )
            else -> PurchaseVerificationResponse(
                status = ReceiptVerificationStatus.INVALID_RECEIPT,
                productId = request.productId,
                messagePt = "Não foi possível validar o recibo agora."
            )
        }
    }
}

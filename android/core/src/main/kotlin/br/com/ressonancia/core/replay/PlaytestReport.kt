@file:OptIn(ExperimentalSerializationApi::class)

package br.com.ressonancia.core.replay

import br.com.ressonancia.core.bot.utility.BotDecisionTrace
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.narrator.NarratorDecisionRecord
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@Serializable
data class HeroTurnTelemetry(
    val turnNumber: Int,
    val heroId: HeroId,
    val eligibleForTwoSparksMeta: Boolean,
    val sparksGainedBySource: List<String>,
    val sparksRefusedByTurnCap: Int,
    val careerSparksAfterTurn: Int,
    val rhenBrasaPctAfterTurn: Int,
    val ultimateReadyAtStart: Boolean,
    val ultimateUsed: Boolean,
    val resonanceTriggeredInTurn: Boolean,
    val cardsPlayedWithRank: List<String>,
    val bridgeSent: Boolean,
    val promotionsAttempted: Int,
    val promotionsValid: Int,
    val promotionsInvalid: Int,
    val exiledCardsCount: Int,
    val damageDealtToEnemyHp: Int,
    val damageDealtToEnemyGuard: Int,
    val damageTakenHp: Int,
    val damageAbsorbedByOwnGuard: Int,
    val failedActionsWithReasons: List<String>,
    val planningDurationMs: Long = 0L,
    val overkillDamageToEnemy: Int = 0,
    val overkillDamageTaken: Int = 0,
    val damageAccountingVersion: Int = DamageAccounting.LEGACY_VERSION,
    val botPolicyVersion: String? = null
)

@Serializable
data class SharedTurnDamageTelemetry(
    val turnNumber: Int,
    val damageToEnemyHp: Int,
    val damageToEnemyGuard: Int,
    val overkillDamage: Int,
    val damageAccountingVersion: Int = DamageAccounting.LEGACY_VERSION
)

/**
 * Sobrecarga (W-1) in one confirmed turn of a fight with the era rule: whether [turnNumber] was a Sobrecarga turn, the Rede after its
 * step 7 ([gridMeterAfter]), whether the next turn starts in Sobrecarga, and each Guarda gain the Sobrecarga cut ("Ilsa 12→8 (Véu
 * Espelhado)"). Report only: read from the turn's confirmed events and states, never by a rule.
 */
@Serializable
data class OverloadTurnTelemetry(
    val turnNumber: Int,
    val overloadTurn: Boolean,
    val gridMeterAfter: Int,
    val nextTurnOverload: Boolean,
    val guardReductionsPt: List<String> = emptyList()
)

@Serializable
data class CombatAttemptReport(
    val combatId: String,
    val attemptId: String,
    val isReferenceScenario: Boolean,
    val scenarioName: String? = null,
    val combatSeed: Long,
    val outcome: String, // "VICTORY", "DEFEAT", "IN_PROGRESS"
    val totalTurns: Int,
    val resonanceTriggered: Boolean,
    val rhenFirstUltimateReadyTurn: Int? = null,
    val rhenFirstUltimateUsedTurn: Int? = null,
    val rhenUltimateExpiredCount: Int = 0,
    val ilsaFirstUltimateReadyTurn: Int? = null,
    val ilsaFirstUltimateUsedTurn: Int? = null,
    val ilsaUltimateExpiredCount: Int = 0,
    val heroTurnLogs: List<HeroTurnTelemetry> = emptyList(),
    val sharedTurnDamageLogs: List<SharedTurnDamageTelemetry> = emptyList(),
    /**
     * 0.6.0 Etapa 4: the Rede and the Sobrecarga turn by turn (fights with an era rule only). [EncodeDefault] NEVER keeps it out of every
     * report and save of a fight without the rule, byte for byte.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val overloadLogs: List<OverloadTurnTelemetry> = emptyList()
)

@Serializable
data class PlaytestReport(
    val appVersion: String = "0.1.0",
    val rulesetVersion: String = RulesetCatalogue.defaultRuleset.rulesetVersion,
    val contentVersion: String = RulesetCatalogue.defaultRuleset.contentVersion,
    val sessionId: String,
    val adventureId: String,
    val adventureSeed: Long,
    val mode: GameMode,
    val humanHero: HeroId,
    val chosenRoute: String? = null,
    val chosenCampfire: String? = null,
    val committedChoices: List<CommittedChoiceRecord> = emptyList(),
    val naturalAttempts: List<CombatAttemptReport> = emptyList(),
    val referenceScenarioAttempts: List<CombatAttemptReport> = emptyList(),
    /**
     * 0.6.0 Etapa 7 (B7.12): the decisions of the journey's prepared scenes, copied from
     * [br.com.ressonancia.core.model.JourneyState.narratorDecisions] (ids of the catalogue only, nothing personal). [EncodeDefault] NEVER
     * keeps it out of every report without decisions (classic adventures, saves made before Etapa 7), byte for byte.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val narratorDecisions: List<NarratorDecisionRecord> = emptyList(),
    /**
     * 0.6.0 Etapa 8 (B8.12): the short trace of each paid decision of the solo bot under `bridge-8-utilidade` (an explanation, never a
     * rule; never in the wire plan nor on screen). [EncodeDefault] NEVER keeps it out of every report without it, byte for byte.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val botDecisions: List<BotDecisionTrace> = emptyList(),
    /**
     * L1-4 (MOB-1 ≡ PR-1): ritmo e retenção deste aparelho, posto aqui só na exportação (o registro vive num arquivo próprio, nunca no
     * save da jornada). [EncodeDefault] NEVER mantém fora, byte a byte, todo relatório e todo save sem ele.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val productTelemetry: ProductTelemetrySummary? = null
)

// --- L1-4 (MOB-1 ≡ PR-1): ritmo e retenção, só local -----------------------------------------------------------------------------------
//
// O registro de produto vive num arquivo próprio do aparelho (nunca no save da jornada nem no protocolo remoto) e só entra no relatório
// no momento da exportação, em [PlaytestReport.productTelemetry]. Nada daqui é lido por RNG, regra, bot ou prévia: são medições de
// relógio da sessão humana, como [HeroTurnTelemetry.planningDurationMs] (GDD §15). Sem rede, sem dado pessoal (só datas e ids do jogo).

/** Números da telemetria de produto (não são números de jogo; ficam aqui para não se espalharem pelo app). */
object ProductTelemetryCatalogue {
    const val LOG_SCHEMA_VERSION = 1
    /** Voltar ao app antes deste intervalo continua a mesma sessão (rotação, troca rápida de app, tela de compartilhar). */
    const val SESSION_RESUME_GAP_MS = 30L * 60L * 1000L
    /** Jornada sem atividade por este tempo conta como abandonada no resumo (MOB-1: "última tela antes de 24 h sem retomar"). */
    const val INACTIVE_ABANDON_MS = 24L * 60L * 60L * 1000L
    /** Os dias de retorno medidos (D1/D3/D7, PR-1). */
    val RETENTION_DAYS = listOf(1, 3, 7)
    /** Tetos do arquivo: o registro nunca cresce sem limite (os mais antigos saem primeiro; os contadores continuam). */
    const val MAX_SESSIONS = 200
    const val MAX_JOURNEYS = 100
    const val MAX_FIGHTS = 300
    const val MAX_PASS_WAITS_PER_JOURNEY = 200

    /**
     * C-1: janela do registro bruto que vai no texto exportado (o resumo é sempre calculado sobre o arquivo inteiro). 20 lutas cobrem
     * cerca de 4 jornadas de 5 atos, o ciclo entre duas exportações de um testador; 12 turnos cobrem as lutas da jornada (comuns 3-5,
     * elite 4-6, Kael 6-8), e os mais recentes ficam numa luta mais longa. Pior caso medido, com todas as listas cheias e números de 9
     * dígitos: 20 × 12 turnos × ~600 B por turno indentado ≈ 145 KB, mais jornadas, sessões e dias ≈ 65 KB. O teste
     * [br.com.ressonancia.core.replay.ProductTelemetryReportTest] exige menos de 250 KB, metade do orçamento de ~500 KB.
     */
    const val EXPORT_MAX_FIGHTS = 20
    const val EXPORT_MAX_TURNS_PER_FIGHT = 12
    const val EXPORT_MAX_JOURNEYS = 20
    const val EXPORT_MAX_PASS_WAITS_PER_JOURNEY = 50
    const val EXPORT_MAX_SESSIONS = 50
}

@Serializable
enum class RetentionMark { RETURNED, NOT_RETURNED, PENDING }

@Serializable
enum class ProductJourneyStatus { STARTED, COMPLETED, ABANDONED }

@Serializable
enum class ProductFightOutcome { STARTED, VICTORY, DEFEAT, ABANDONED }

/** Uma sessão do app em primeiro plano. [startDay]: dia local (epoch day) do início. [foregroundMs]: tempo em primeiro plano (monotônico). */
@Serializable
data class AppSessionRecord(
    val startEpochMs: Long,
    val startDay: Long,
    val endEpochMs: Long? = null,
    val foregroundMs: Long = 0L,
    /** O processo morreu em primeiro plano: a sessão foi fechada na abertura seguinte com o último instante gravado. */
    val recovered: Boolean = false
)

/**
 * Um turno confirmado de uma luta. [planningWallMs]: tempo com a tela de planejamento aberta neste turno (sem reprodução, telas de passe,
 * descarte, outras telas nem app em segundo plano). [rhenPlanningMs]/[ilsaPlanningMs]: o [HeroTurnTelemetry.planningDurationMs] do
 * relatório, só dos heróis humanos (null para o herói do bot); no solo ele inclui a reprodução do turno anterior. [replayWallMs] é o
 * tempo de relógio entre o início da reprodução e o fim (último quadro, "Pular" ou fechar); null se a reprodução não terminou à vista
 * (app fechado no meio). [replaySkipped]: o jogador tocou em "Pular"; [replayStepsSeen] diz em que quadro.
 */
@Serializable
data class TurnPaceRecord(
    val turnNumber: Int,
    val planningWallMs: Long? = null,
    val rhenPlanningMs: Long? = null,
    val ilsaPlanningMs: Long? = null,
    val replayWallMs: Long? = null,
    val replaySkipped: Boolean = false,
    val replaySpeed: Int = 1,
    val replayStepsSeen: Int = 0,
    val replayStepsTotal: Int = 0
)

/** Uma tentativa de luta natural (cenários de referência ficam de fora). [actIndex]: ato da jornada (0-based); null fora de jornada. */
@Serializable
data class FightPaceRecord(
    val journeyKey: String,
    val combatId: String,
    val attemptId: String,
    val mode: GameMode,
    val actIndex: Int? = null,
    val startedAtEpochMs: Long,
    val outcome: ProductFightOutcome = ProductFightOutcome.STARTED,
    val endedAtEpochMs: Long? = null,
    val turns: List<TurnPaceRecord> = emptyList(),
    /** Passes do aparelho na dupla dentro desta luta (tela "Passe o aparelho" até o desbloqueio) e a espera somada. */
    val devicePasses: Int = 0,
    val devicePassWaitMs: Long = 0L
)

/**
 * Uma jornada (ou aventura clássica) iniciada neste aparelho. [journeyKey] é o adventureId do save. [stage]: onde ela está ("ato 2" na
 * jornada, o código do nó na aventura clássica). [lastScreen]: a última tela vista (ponto de abandono). ABANDONED: outra jornada a
 * substituiu antes do fim; a inatividade de 24 h é calculada só no resumo, sem mudar o registro (ela ainda pode ser retomada).
 */
@Serializable
data class ProductJourneyRecord(
    val journeyKey: String,
    val definitionId: String? = null,
    val rulesetVersion: String,
    val mode: GameMode,
    val humanHero: HeroId,
    val startedAtEpochMs: Long,
    val startedDay: Long,
    val status: ProductJourneyStatus = ProductJourneyStatus.STARTED,
    val actIndex: Int? = null,
    val actsTotal: Int? = null,
    val stage: String,
    val lastScreen: String,
    val lastActivityEpochMs: Long,
    val endedAtEpochMs: Long? = null,
    val fightsStarted: Int = 0,
    val fightsWon: Int = 0,
    val fightsLost: Int = 0,
    /** Cada espera na tela de passar o aparelho (luta e voto), em ms, na ordem. */
    val devicePassWaitsMs: List<Long> = emptyList()
)

/** O arquivo do registro de produto (`ressonancia_product_log_v1.json`). Contadores sobrevivem aos tetos das listas. */
@Serializable
data class ProductTelemetryLog(
    val schemaVersion: Int = ProductTelemetryCatalogue.LOG_SCHEMA_VERSION,
    val firstOpenEpochMs: Long? = null,
    val firstOpenDay: Long? = null,
    val activeDays: List<Long> = emptyList(),
    val sessionCount: Int = 0,
    val lastSeenEpochMs: Long? = null,
    val sessions: List<AppSessionRecord> = emptyList(),
    val journeys: List<ProductJourneyRecord> = emptyList(),
    val fights: List<FightPaceRecord> = emptyList()
)

/** O resumo calculado no aparelho na hora da exportação, com o registro bruto ([log]) junto. Datas em ISO (dia local). */
@Serializable
data class ProductTelemetrySummary(
    val computedAtEpochMs: Long,
    val firstOpenDate: String? = null,
    val activeDates: List<String> = emptyList(),
    val sessionCount: Int = 0,
    val medianSessionMs: Long? = null,
    val totalForegroundMs: Long = 0L,
    val d1: RetentionMark = RetentionMark.PENDING,
    val d3: RetentionMark = RetentionMark.PENDING,
    val d7: RetentionMark = RetentionMark.PENDING,
    val journeysStarted: Int = 0,
    val journeysCompleted: Int = 0,
    val journeysAbandoned: Int = 0,
    val journeysInactive24h: Int = 0,
    val journeysInProgress: Int = 0,
    /** Abandonos (substituída ou 24 h sem retomar) por onde pararam: "ato 2 · COMBAT" → 1. */
    val abandonedAt: Map<String, Int> = emptyMap(),
    val journeysByMode: Map<String, Int> = emptyMap(),
    val fightsStarted: Int = 0,
    val fightsWon: Int = 0,
    val fightsLost: Int = 0,
    val fightsAbandoned: Int = 0,
    val turnsMeasured: Int = 0,
    val medianPlanningMs: Long? = null,
    val replaysMeasured: Int = 0,
    val replaysSkipped: Int = 0,
    val replaySkipRatePct: Int? = null,
    val medianReplayWallMs: Long? = null,
    val devicePasses: Int = 0,
    val medianDevicePassWaitMs: Long? = null,
    /** C-1: só a janela mais recente do registro bruto ([TelemetryRecorder.exportWindowOf]); os agregados acima cobrem o arquivo inteiro. */
    val log: ProductTelemetryLog = ProductTelemetryLog(),
    /** Quantos itens do registro bruto ficaram fora de [log] por causa da janela de exportação. */
    val rawSessionsOmitted: Int = 0,
    val rawJourneysOmitted: Int = 0,
    val rawFightsOmitted: Int = 0
)

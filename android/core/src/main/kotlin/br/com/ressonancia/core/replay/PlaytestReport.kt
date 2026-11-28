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
    val botDecisions: List<BotDecisionTrace> = emptyList()
)

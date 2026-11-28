@file:OptIn(ExperimentalSerializationApi::class)

package br.com.ressonancia.core.remote

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.CardActionEvaluation
import br.com.ressonancia.core.rules.HandMergeOpportunity
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Protocol versions (0.3.0):
 * - 2 = classic rooms (5.0-T.1/T.2): what every app up to 0.2.4 speaks. Still served exactly as before.
 * - 3 = adds journey rooms (5.0-J.1): commands DECK and MERCHANT_DONE and the `journey` part of the view.
 *
 * A server serves both. A classic room always answers `protocolVersion = 2` (so an installed 0.2.x app keeps accepting it) and a
 * journey room answers 3. A journey room is refused (409 VERSION, nothing changed) to a client that registered with protocol 2 or
 * that sends a view level below [JOURNEY_VIEW_LEVEL]. A 0.3.0 app creates journey rooms only; it still resumes classic rooms it
 * already sits in.
 */
object RemoteProtocol {
    const val VERSION = 3
    /** Oldest protocol a server/client still speaks (classic rooms). */
    const val MIN_COMPATIBLE_VERSION = 2
    /** Protocol of classic rooms: the value their views carry. */
    const val CLASSIC_VERSION = 2
    /** Protocol a journey room requires. */
    const val JOURNEY_VERSION = 3
    /** Strict: the server reads registrations/commands with it, and rooms are stored with it. */
    val json = Json { encodeDefaults = true; ignoreUnknownKeys = false }
    /**
     * The client reads server responses with it: a newer server may add fields (0.2.2 broke on that),
     * and those are ignored instead of failing the whole view. Unknown enum values on fields with a
     * default/null are coerced. Sending still uses [json], so commands keep their exact shape.
     */
    val clientJson = Json { encodeDefaults = true; ignoreUnknownKeys = true; coerceInputValues = true }
    /** Request header with the view shape this client understands. Absent = 2 (0.2.2, strict decoding). */
    const val VIEW_HEADER = "X-Ressonancia-View"
    /** 2 = frozen 0.2.2 shape (no header), 3 = 0.2.3/0.2.4 view, 4 = 0.3.0 view (adds the journey part). */
    const val VIEW_LEVEL = 4
    /** Smallest view level that may sit in a journey room. */
    const val JOURNEY_VIEW_LEVEL = 4
}

@Serializable
data class RoomRegistration(
    val requestId: String,
    val hero: HeroId = HeroId.RHEN,
    val protocolVersion: Int = RemoteProtocol.VERSION,
    /** Rules asked for a new room (current default); joining requires the room's own ruleset. */
    val rulesetVersion: String = RulesetCatalogue.defaultRuleset.rulesetVersion,
    val contentVersion: String = RulesetCatalogue.defaultRuleset.contentVersion
) {
    companion object {
        /** A journey room (create or join): rules 5.0-J.1 over protocol 3. */
        fun journey(requestId: String, hero: HeroId) = RoomRegistration(requestId, hero, RemoteProtocol.JOURNEY_VERSION,
            RulesetCatalogue.remoteJourneyRuleset.rulesetVersion, RulesetCatalogue.remoteJourneyRuleset.contentVersion)
    }
}

/** DECK and MERCHANT_DONE exist only in journey rooms (protocol 3); a classic room answers them with a 409. */
@Serializable
enum class RemoteCommandKind { DRAFT, CONFIRM, VOTE, ACK_RESULT, DISCARD, ADVANCE, RETRY, DECK, MERCHANT_DONE }

@Serializable
data class RemoteCommand(
    val requestId: String,
    val context: String,
    val expectedRevision: Long,
    val kind: RemoteCommandKind,
    val plan: HeroTurnPlan? = null,
    val optionId: String? = null,
    val physicalCardId: String? = null,
    val resultId: String? = null,
    /**
     * DECK: the 3 abilities of the sender's hero (the Pontes are implicit). Journey only; never encoded when null, so the commands
     * of classic rooms keep the exact shape a 0.2.x server reads strictly.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val deck: List<CardAbilityId>? = null,
    /** DECK and MERCHANT_DONE: the collectible abilities of the sender's hero this device has unlocked (the base three are implicit). */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val owned: List<CardAbilityId>? = null
)

/** Deliberately contains no CombatState, seed, RNG, partner plan or future draw pile. */
@Serializable
data class RemoteCombatView(
    val combatId: String,
    val attemptId: String,
    val turnNumber: Int,
    val phase: CombatPhase,
    val initiative: HeroId,
    val ownHero: HeroCombatState,
    val ownPlan: HeroTurnPlan,
    val partner: PartnerPublicState,
    val enemies: List<EnemyCombatState>,
    val preview: PlanPreview,
    val mustDiscard: Boolean,
    val cardEvaluations: List<CardActionEvaluation> = emptyList(),
    val mergeOpportunities: List<HandMergeOpportunity> = emptyList(),
    val bridgeNotes: List<String> = emptyList(),
    val bridgeBonusDamageFixed: Int = 0,
    /** Journey fights (5.0-J.1): level, Vida máx. and blessings the numbers shown were derived with. Absent in classic rooms. */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val modifiers: CombatModifiers? = null
)

/** Presentation DTO. Partner hand/decks/plans and both future draw piles remain absent. */
@Serializable
data class RemoteBattleSnapshot(
    val combatId: String,
    val attemptId: String,
    val turnNumber: Int,
    val phase: CombatPhase,
    val initiative: HeroId,
    val ownHero: HeroCombatState,
    val partner: PartnerPublicState,
    val enemies: List<EnemyCombatState>,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val modifiers: CombatModifiers? = null
)

@Serializable
data class RemotePlayback(
    val resultId: String,
    val turnNumber: Int,
    val start: RemoteBattleSnapshot,
    val end: RemoteBattleSnapshot,
    val events: List<CombatDomainEvent>,
    val headlines: List<String>,
    val steps: List<CauseAndEffectEntry>,
    val contribution: TurnContributionSummary
)

@Serializable
data class RemoteAdventureInfo(
    val adventureId: String,
    val rhenHp: Int,
    val rhenMaxHp: Int,
    val ilsaHp: Int,
    val ilsaMaxHp: Int,
    val route: RouteChoice?,
    val campfire: CampfireChoice?
)

/**
 * Public state of a journey room (5.0-J.1). An explicit list, like the rest of the view: no seed, no RNG. Reward ids are the ones the
 * engine queued with the (secret) seed segment removed, so both devices derive the same stable id and the seed stays on the server.
 * [owned] is what each device last reported (DECK / MERCHANT_DONE): the partner's deck screen shows it and the engine validates with it.
 */
@Serializable
data class RemoteJourneyView(
    val definitionId: String,
    val actIndex: Int,
    val level: Int,
    val phase: JourneyPhase,
    val perks: List<JourneyPerkId> = emptyList(),
    val pendingPerkOffer: List<JourneyPerkId> = emptyList(),
    val pendingLoanCandidates: List<CardAbilityId> = emptyList(),
    val loaned: Map<HeroId, List<CardAbilityId>> = emptyMap(),
    val decks: Map<HeroId, List<CardAbilityId>> = emptyMap(),
    val owned: Map<HeroId, Set<CardAbilityId>> = emptyMap(),
    val choices: List<JourneyChoiceRecord> = emptyList(),
    val currentOptionId: String? = null,
    val kaelChargeDelta: Int = 0,
    val restBridgeBonus: Int = 0,
    val merchantPending: Boolean = false,
    val lastLevelUp: LevelUpRecord? = null,
    val rewardEvents: List<JourneyRewardEvent> = emptyList(),
    /** DECK step: heroes whose deck is confirmed (the fight starts when both are). */
    val deckConfirmed: Set<HeroId> = emptySet(),
    /** MERCHANT step: heroes who left the shop (the journey goes on when both did). */
    val merchantDone: Set<HeroId> = emptySet()
) {
    /** The engine-side state this view describes, so the journey screens and the engine's own text builders run unchanged on the client. */
    fun toJourneyState() = JourneyState(definitionId = definitionId, actIndex = actIndex, level = level, phase = phase, perks = perks,
        pendingPerkOffer = pendingPerkOffer, pendingLoanCandidates = pendingLoanCandidates, loaned = loaned, decks = decks, owned = owned,
        choices = choices, currentOptionId = currentOptionId, kaelChargeDelta = kaelChargeDelta, restBridgeBonus = restBridgeBonus,
        merchantPending = merchantPending, lastLevelUp = lastLevelUp, rewardEvents = rewardEvents)
}

@Serializable
data class RemoteTurnSummary(val resultId: String, val turnNumber: Int, val lines: List<String>)

@Serializable
data class RemoteRoomView(
    val code: String,
    val revision: Long,
    val context: String,
    val hero: HeroId,
    val partnerJoined: Boolean,
    val rulesetVersion: String,
    val contentVersion: String,
    val protocolVersion: Int = RemoteProtocol.VERSION,
    val scene: ValidatedScene,
    val narrativeLeader: HeroId,
    val ownVote: String? = null,
    val partnerVoted: Boolean = false,
    val combat: RemoteCombatView? = null,
    val result: RemoteTurnSummary? = null,
    val awaitingResultAck: Boolean = false,
    val ownResultAck: Boolean = false,
    val history: List<RemoteTurnSummary> = emptyList(),
    val combatSummaries: List<CombatResultSummary> = emptyList(),
    val playback: RemotePlayback? = null,
    val adventureInfo: RemoteAdventureInfo? = null,
    /** Journey rooms only (protocol 3). Never encoded when absent: a classic room's view keeps its exact shape. */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val journey: RemoteJourneyView? = null
)

@Serializable
data class RemoteError(val code: String, val message: String)

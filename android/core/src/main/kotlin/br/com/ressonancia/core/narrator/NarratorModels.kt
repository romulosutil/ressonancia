package br.com.ressonancia.core.narrator

import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyAct
import br.com.ressonancia.core.content.JourneyConsequence
import br.com.ressonancia.core.content.JourneyOption
import br.com.ressonancia.core.content.ThreatCatalogue
import br.com.ressonancia.core.model.JourneyChoiceRecord
import br.com.ressonancia.core.model.JourneyPerkId
import kotlinx.serialization.Serializable

/**
 * What a decision of the Narrador is about (Etapa 7, B7.2): [SCENE] once per act, when the journey enters the act; [PERK_OFFER] once per
 * act that offers blessings, when the act ends. The post-fight loan (D6) is a rule of the catalogue, not a decision.
 */
@Serializable
enum class NarratorDecisionKind { SCENE, PERK_OFFER }

/**
 * Who proposed a decision. [OFFLINE] is the only provider of this version ([OfflineNarrator]); [AI] is F (server) and no path of `main`
 * creates it.
 */
@Serializable
enum class NarratorProviderId { OFFLINE, AI }

/**
 * What a provider proposes (B7.3): ids only. By construction there is no field for damage, reward, Diamantes, achievement key, unlock,
 * seed, Vida, level or price, and no free text (generated lines are F); a test pins the exact list of fields.
 *
 * - [sceneId]: the act's [JourneyAct.sceneId].
 * - [optionIds]: the options shown, in display order (this version neither hides nor invents an option).
 * - [encounters]: optionId -> encounterId (`enc_{combatKey}`) for each option with a fight.
 * - [modifierId]: the Sobrecarga variant of the act ([br.com.ressonancia.core.content.OverloadCatalogue]), at most one; null without one.
 * - [provaLayouts]: optionId -> layoutId for each option whose Prova is played.
 * - [perkOffer]: the blessings offered ([NarratorDecisionKind.PERK_OFFER] only).
 * - [lineIds]: prepared lines (none in this version). [facts]: facts of [NarratorFactCatalogue] (empty in this version).
 */
@Serializable
data class NarratorProposal(
    val sceneId: String,
    val optionIds: List<String> = emptyList(),
    val encounters: Map<String, String> = emptyMap(),
    val modifierId: String? = null,
    val provaLayouts: Map<String, String> = emptyMap(),
    val perkOffer: List<JourneyPerkId> = emptyList(),
    val lineIds: List<String> = emptyList(),
    val facts: List<String> = emptyList()
)

/**
 * One decision as the journey applies it (B7.8), written to [br.com.ressonancia.core.model.JourneyState.narratorDecisions] in the same
 * transition that enters the act (or opens the blessing offer), before anything reads it. The fight (Sobrecarga variant and seed), the Prova
 * (layout, in the preview and in the commit) and the blessing offer read it from there; a second request for the same [decisionId] returns
 * it unchanged.
 *
 * [provider] is the provider that was asked; [fallbackReason] is null when its proposal was accepted, else the validator's code (or
 * `provider_error`), and the content is then the [OfflineNarrator]'s for the same context (`offline_rejected:{code}` when even that was
 * refused, which a test proves never happens with the catalogue). [threatCost] is the largest threat of an option of the act with the
 * modifier (report only). [promptHash] is always null offline.
 */
@Serializable
data class NarratorDecisionRecord(
    val decisionId: String,
    val kind: NarratorDecisionKind,
    val actIndex: Int,
    val contentVersion: String,
    val eraId: String,
    val sceneId: String,
    val optionIds: List<String> = emptyList(),
    val encounters: Map<String, String> = emptyMap(),
    val threatCost: Int = 0,
    val modifierId: String? = null,
    val provaLayouts: Map<String, String> = emptyMap(),
    val perkOffer: List<JourneyPerkId> = emptyList(),
    val lineIds: List<String> = emptyList(),
    val facts: List<String> = emptyList(),
    val provider: NarratorProviderId = NarratorProviderId.OFFLINE,
    val fallbackReason: String? = null,
    val promptHash: String? = null
) {
    /** The proposal this record applies (what the validator saw). */
    fun proposal(): NarratorProposal = NarratorProposal(sceneId, optionIds, encounters, modifierId, provaLayouts, perkOffer, lineIds, facts)
}

/** The answer of [br.com.ressonancia.core.adventure.SceneValidator] to a [NarratorProposal]: the whole proposal or nothing (B7.6). */
sealed interface NarratorValidation {
    data object Accepted : NarratorValidation
    data class Rejected(val reason: String) : NarratorValidation
}

/** The stable reason codes of a refused proposal (B7.6, B7.7); they go to [NarratorDecisionRecord.fallbackReason]. */
object NarratorRejection {
    const val SCENE_MISMATCH = "scene_mismatch"
    const val OPTIONS_MISMATCH = "options_mismatch"
    const val ENCOUNTER_NOT_AUTHORIZED = "encounter_not_authorized"
    const val OVER_BUDGET = "over_budget"
    const val MODIFIER_NOT_AUTHORIZED = "modifier_not_authorized"
    const val LAYOUT_NOT_AUTHORIZED = "layout_not_authorized"
    const val PERK_OFFER_INVALID = "perk_offer_invalid"
    const val LINE_NOT_AUTHORIZED = "line_not_authorized"
    const val FACT_NOT_AUTHORIZED = "fact_not_authorized"
    const val ACHIEVEMENT_KEY_FORBIDDEN = "achievement_key_forbidden"
    const val PROVIDER_ERROR = "provider_error"
    /** Prefix of the reason when even the [OfflineNarrator]'s proposal was refused: `offline_rejected:{code}`. */
    const val OFFLINE_REJECTED_PREFIX = "offline_rejected:"

    /** Every code the validator itself returns, in the order it checks them. */
    val validatorCodes: List<String> = listOf(
        ACHIEVEMENT_KEY_FORBIDDEN, SCENE_MISMATCH, OPTIONS_MISMATCH, ENCOUNTER_NOT_AUTHORIZED, MODIFIER_NOT_AUTHORIZED, OVER_BUDGET,
        LAYOUT_NOT_AUTHORIZED, PERK_OFFER_INVALID, LINE_NOT_AUTHORIZED, FACT_NOT_AUTHORIZED
    )
}

/**
 * The facts a proposal may name (eras-e-economia §2.4: the Narrador picks among the catalogue's and never creates one). Empty in this
 * version: pivots still come only from the confirmed choice ([JourneyConsequence.SetPivot]).
 */
object NarratorFactCatalogue {
    val facts: List<String> = emptyList()

    fun has(factId: String): Boolean = factId in facts
}

/** What a provider may know of the journey so far: no seed, no fight, no profile. */
data class NarratorJourneySummary(
    val definitionId: String,
    val titlePt: String,
    val actCount: Int,
    val level: Int,
    val provasEnabled: Boolean,
    val choices: List<JourneyChoiceRecord>,
    /** The frozen Crônica the journey started with (pivotId -> outcomeId). */
    val chronicleOutcomes: Map<String, String>
)

/**
 * What a provider reads to make one decision (B7.1). Read only, built by the engine ([NarratorTurn.contextFor]); it carries neither the
 * journey's seed nor any combat state (a test pins the exact list of fields and proves that two seeds give the same context).
 *
 * - [act]: the act as this journey plays it (with its echoes); [options]: the options it shows ([JourneyOption.visibleWith] the Provas).
 * - [provaLayouts]: optionId -> the layouts its Prova may use ([br.com.ressonancia.core.content.JourneyProva.layoutPool]), only for the
 *   options whose Prova is played in this journey.
 * - [overloadVariants]: the Sobrecarga variants of the era ([EraCatalogue.overloadVariantIdsOf]); empty in an era without Sobrecarga.
 * - [offerablePerks]: the blessings the level-up may offer, in catalogue order; [takenPerks]: the ones the group already has.
 * - [confirmedPivots]: pivotId -> outcomeId confirmed by this journey's choices so far.
 */
data class NarratorContext(
    val decisionId: String,
    val kind: NarratorDecisionKind,
    val actIndex: Int,
    val definitionId: String,
    val eraId: String,
    val contentVersion: String,
    val act: JourneyAct,
    val options: List<JourneyOption>,
    val provaLayouts: Map<String, List<String>>,
    val overloadVariants: List<String>,
    val offerablePerks: List<JourneyPerkId>,
    val takenPerks: List<JourneyPerkId>,
    val confirmedPivots: Map<String, String>,
    val journeySummary: NarratorJourneySummary
) {
    /** The variant the era's fights run with ([EraCatalogue.overloadVariantIdOf]): the [OfflineNarrator]'s choice. */
    val eraModifierId: String? get() = EraCatalogue.overloadVariantIdOf(eraId)

    /** The act's target in [ThreatCatalogue], or null when the catalogue has no entry for this definition and act (B7.5 b). */
    val threatBudget: Int? get() = ThreatCatalogue.budgetOf(definitionId, actIndex)

    /**
     * The authored fight of [option] in this journey: the first of [authoredCombatsOf] (the catalogue has one per option). Not the fight of
     * the current outcome: a Prova still undecided has its fight here too (the seals, the antennas).
     */
    fun authoredCombatOf(option: JourneyOption): JourneyConsequence.Combat? = authoredCombatsOf(option).firstOrNull()

    /** Every authored fight of [option] in this journey ([Companion.authoredCombatsOf], with its Prova when it is played here). */
    fun authoredCombatsOf(option: JourneyOption): List<JourneyConsequence.Combat> =
        authoredCombatsOf(option, provaPlayed = option.optionId in provaLayouts)

    /** optionId -> encounterId of every option with a fight, in option order: the only encounters this act authorizes. */
    val authoredEncounters: Map<String, String>
        get() = options.mapNotNull { o -> authoredCombatOf(o)?.let { o.optionId to encounterIdOf(it) } }.toMap()

    /** True when some option of the act leads to a fight. */
    val hasFight: Boolean get() = options.any { authoredCombatOf(it) != null }

    companion object {
        /** The encounter id of [combat] in a proposal: `enc_{combatKey}` (the one the scene of the fight already shows). */
        fun encounterIdOf(combat: JourneyConsequence.Combat): String = "enc_${combat.combatKey}"

        /**
         * The single rule of an option's authored fights: the distinct [JourneyConsequence.Combat]s among its consequences and, when its
         * Prova is played ([provaPlayed]), the Prova's branches (the same set [br.com.ressonancia.core.content.AchievementCatalogue.engineKeysOf]
         * reads), in that order. The validator, the [OfflineNarrator] and the report all read it.
         */
        fun authoredCombatsOf(option: JourneyOption, provaPlayed: Boolean): List<JourneyConsequence.Combat> {
            val prova = option.prova?.takeIf { provaPlayed }
            val all = option.consequences + (prova?.let { it.onSuccess + it.onFailure + it.onRelic } ?: emptyList())
            return all.filterIsInstance<JourneyConsequence.Combat>().distinct()
        }
    }
}

/**
 * A source of decisions (B7.1). It only reads [NarratorContext] and answers ids ([NarratorProposal]); the engine validates, records and
 * applies. A provider never runs inside a transition with I/O: an asynchronous one (the AI provider of the future, F) would hand
 * its proposal in as data before the transition (B7.7; not implemented).
 */
interface NarratorProvider {
    val id: NarratorProviderId

    fun propose(context: NarratorContext): NarratorProposal
}

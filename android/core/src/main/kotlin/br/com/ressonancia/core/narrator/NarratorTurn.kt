package br.com.ressonancia.core.narrator

import br.com.ressonancia.core.adventure.SceneValidator
import br.com.ressonancia.core.chronicle.ChronicleRules
import br.com.ressonancia.core.chronicle.EchoRules
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.JourneyPerkId
import kotlin.coroutines.cancellation.CancellationException

/**
 * One decision of the Narrador (B7.7): provider -> validator -> record -> fallback. The engine calls [decide] (the [OfflineNarrator], the
 * only source of decisions of `main`) in the transition that enters an act (`createNewJourney`, `advanceToNextAct`) or opens the blessing
 * offer (`finishAct`), and reads the record afterwards; a test provider exercises the internal [decide] with a [NarratorProvider] directly on
 * a state (only the core's tests reach it). No global injection, no `var`.
 *
 * 1. A record with the same [decisionId] already in the state: the state is returned unchanged and the provider is not called.
 * 2. The provider proposes; anything it throws (an exception or an `Error` such as `TODO()`) becomes [NarratorRejection.PROVIDER_ERROR],
 *    except a [VirtualMachineError] or a [CancellationException], which are rethrown.
 * 3. [SceneValidator] checks the proposal.
 * 4. Refused: the [OfflineNarrator]'s proposal for the same context is used. It passes with the catalogue (a test proves it); at run time the
 *    journey never breaks, so if it did not, it is recorded anyway with `offline_rejected:{code}`.
 * 5. The [NarratorDecisionRecord] is appended to the state, and only then returned.
 */
object NarratorTurn {
    /** `{adventureId}:act{n}:scene` or `{adventureId}:act{n}:perks` (n from 1), made by the engine, never by the provider. */
    fun decisionId(adventureId: String, actIndex: Int, kind: NarratorDecisionKind): String =
        "$adventureId:act${actIndex + 1}:" + when (kind) {
            NarratorDecisionKind.SCENE -> "scene"
            NarratorDecisionKind.PERK_OFFER -> "perks"
        }

    /** The blessings the level-up may offer, in catalogue order (relics are won, never offered). */
    fun offerablePerks(): List<JourneyPerkId> = JourneyPerkId.entries.filter { it.offered }

    /**
     * What a provider reads for decision [kind] of act [actIndex] (the current one by default) of journey [adventure]. Built from the
     * definition, the frozen Crônica and the journey's choices and blessings; never from the seed or a fight.
     */
    fun contextFor(adventure: AdventureState, kind: NarratorDecisionKind, actIndex: Int = adventure.journey!!.actIndex): NarratorContext {
        val j = requireNotNull(adventure.journey) { "Não é uma jornada." }
        val definition = JourneyCatalogue.definition(j.definitionId)
        val act = EchoRules.effectiveAct(adventure, actIndex)
        val options = act.options.filter { it.visibleWith(j.provasEnabled) }
        val eraId = definition.eraIdOf(actIndex)
        return NarratorContext(
            decisionId = decisionId(adventure.adventureId, actIndex, kind),
            kind = kind,
            actIndex = actIndex,
            definitionId = definition.id,
            eraId = eraId,
            contentVersion = "${adventure.rulesetVersion}/${definition.id}",
            act = act,
            options = options,
            provaLayouts = if (!j.provasEnabled) emptyMap() else options.mapNotNull { o -> o.prova?.let { o.optionId to it.layoutPool } }.toMap(),
            overloadVariants = EraCatalogue.overloadVariantIdsOf(eraId),
            offerablePerks = offerablePerks(),
            takenPerks = j.perks,
            confirmedPivots = ChronicleRules.confirmedPivots(adventure).associate { it.pivotId to it.outcomeId },
            journeySummary = NarratorJourneySummary(
                definitionId = definition.id,
                titlePt = definition.titlePt,
                actCount = definition.acts.size,
                level = j.level,
                provasEnabled = j.provasEnabled,
                choices = j.choices,
                chronicleOutcomes = j.chronicleSnapshot.outcomes
            )
        )
    }

    /** The recorded decision [kind] of act [actIndex], or null (a save made before Etapa 7, or a decision not taken yet). */
    fun recorded(adventure: AdventureState, actIndex: Int, kind: NarratorDecisionKind): NarratorDecisionRecord? {
        val j = adventure.journey ?: return null
        val id = decisionId(adventure.adventureId, actIndex, kind)
        return j.narratorDecisions.firstOrNull { it.decisionId == id }
    }

    /**
     * Records decision [kind] of the current act of [adventure] with the [OfflineNarrator] (steps 1, 4 and 5 above: its proposal is
     * validated and recorded); a state that is not a journey is returned unchanged. The only entry of `main`.
     */
    fun decide(adventure: AdventureState, kind: NarratorDecisionKind): AdventureState = decideWith(adventure, kind, null)

    /** Records decision [kind] of the current act of [adventure] asked to [provider] (steps 1-5 above). Only the core's tests call it. */
    internal fun decide(adventure: AdventureState, kind: NarratorDecisionKind, provider: NarratorProvider): AdventureState =
        decideWith(adventure, kind, provider)

    private fun decideWith(adventure: AdventureState, kind: NarratorDecisionKind, provider: NarratorProvider?): AdventureState {
        val j = adventure.journey ?: return adventure
        if (recorded(adventure, j.actIndex, kind) != null) return adventure
        val record = recordFor(contextFor(adventure, kind, j.actIndex), adventure.seed, provider)
        return adventure.copy(journey = j.copy(narratorDecisions = j.narratorDecisions + record))
    }

    /**
     * The record the [OfflineNarrator] makes for decision [kind] of act [actIndex], without writing it: what a save made before Etapa 7
     * reads for its current act (B7.11; identical to the record the engine would have written).
     */
    fun offlineRecord(adventure: AdventureState, kind: NarratorDecisionKind, actIndex: Int): NarratorDecisionRecord =
        recordFor(contextFor(adventure, kind, actIndex), adventure.seed, null)

    /**
     * Steps 2-4 for [context] of the journey of seed [journeySeed] (the seed only reaches the [OfflineNarrator]). [provider] null means the
     * [OfflineNarrator] itself: its proposal is validated (and recorded with `offline_rejected:{code}` if refused) but never replaced.
     */
    internal fun recordFor(context: NarratorContext, journeySeed: Long, provider: NarratorProvider? = null): NarratorDecisionRecord {
        val kind = context.kind
        val actIndex = context.actIndex
        var reason: String? = null
        var proposal: NarratorProposal? = null
        if (provider != null) {
            val offered = try {
                provider.propose(context)
            } catch (e: Throwable) {
                if (e is VirtualMachineError || e is CancellationException) throw e
                null
            }
            if (offered == null) reason = NarratorRejection.PROVIDER_ERROR
            else when (val v = SceneValidator.validate(offered, context)) {
                NarratorValidation.Accepted -> proposal = offered
                is NarratorValidation.Rejected -> reason = v.reason
            }
        }
        if (proposal == null) {
            val offline = OfflineNarrator.propose(context, journeySeed)
            val check = SceneValidator.validate(offline, context)
            if (check is NarratorValidation.Rejected) reason = NarratorRejection.OFFLINE_REJECTED_PREFIX + check.reason
            proposal = offline
        }
        return NarratorDecisionRecord(
            decisionId = context.decisionId,
            kind = kind,
            actIndex = actIndex,
            contentVersion = context.contentVersion,
            eraId = context.eraId,
            sceneId = proposal.sceneId,
            optionIds = proposal.optionIds,
            encounters = proposal.encounters,
            threatCost = SceneValidator.threatCostOf(proposal, context),
            modifierId = proposal.modifierId,
            provaLayouts = proposal.provaLayouts,
            perkOffer = proposal.perkOffer,
            lineIds = proposal.lineIds,
            facts = proposal.facts,
            provider = provider?.id ?: OfflineNarrator.id,
            fallbackReason = reason,
            promptHash = null
        )
    }
}

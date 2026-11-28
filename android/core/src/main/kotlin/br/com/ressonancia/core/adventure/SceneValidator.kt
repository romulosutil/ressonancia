package br.com.ressonancia.core.adventure

import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.ThreatCatalogue
import br.com.ressonancia.core.model.AdventureNodeId
import br.com.ressonancia.core.model.SceneProposal
import br.com.ressonancia.core.model.ValidatedScene
import br.com.ressonancia.core.narrator.NarratorContext
import br.com.ressonancia.core.narrator.NarratorDecisionKind
import br.com.ressonancia.core.narrator.NarratorFactCatalogue
import br.com.ressonancia.core.narrator.NarratorProposal
import br.com.ressonancia.core.narrator.NarratorRejection
import br.com.ressonancia.core.narrator.NarratorValidation

/**
 * The only gate between a proposal and the engine (GDD §3.2). [validate] of a [SceneProposal] keeps the options whose effect the engine
 * knows and sets the source badge (unchanged since 0.1). [validate] of a [NarratorProposal] (Etapa 7, B7.6) accepts the whole proposal or
 * refuses it with a stable code ([NarratorRejection]); it never accepts a part.
 */
object SceneValidator {
    private val JOURNEY_NODES = setOf(AdventureNodeId.JOURNEY_SCENE, AdventureNodeId.JOURNEY_COMBAT, AdventureNodeId.JOURNEY_END)

    fun validate(proposal: SceneProposal): ValidatedScene {
        val validOptions = proposal.options.filter { PreparedAdventureDirector.isValidEffect(it.effectId) }
        return ValidatedScene(
            sceneId = proposal.sceneId,
            titlePt = proposal.titlePt,
            narrativeTextPt = proposal.narrativeTextPt,
            sourceBadgePt = if (proposal.sceneId in JOURNEY_NODES) "Jornada com cenas preparadas" else "Aventura de teste com cenas preparadas",
            options = validOptions,
            encounterProposal = proposal.encounterProposal
        )
    }

    /**
     * B7.6: [proposal] is accepted only if every id belongs to what [context] authorizes for its act and its threat fits the act's budget
     * ([ThreatCatalogue]). Checked in the order of [NarratorRejection.validatorCodes]; the first failure is the reason.
     */
    fun validate(proposal: NarratorProposal, context: NarratorContext): NarratorValidation {
        val scene = context.kind == NarratorDecisionKind.SCENE
        fun reject(code: String) = NarratorValidation.Rejected(code)

        // The Narrador never creates a key (eras §2.4): no string of a proposal may even look like one.
        if (stringsOf(proposal).any { s -> FORBIDDEN_PREFIXES.any { s.startsWith(it) } }) return reject(NarratorRejection.ACHIEVEMENT_KEY_FORBIDDEN)

        if (proposal.sceneId != context.act.sceneId) return reject(NarratorRejection.SCENE_MISMATCH)

        // The options in the catalogue's order: the order the screen shows and the record keeps (B7.3).
        val optionsOk = if (scene) proposal.optionIds == context.options.map { it.optionId } else proposal.optionIds.isEmpty()
        if (!optionsOk) return reject(NarratorRejection.OPTIONS_MISMATCH)

        val encountersOk = if (scene) proposal.encounters == context.authoredEncounters else proposal.encounters.isEmpty()
        if (!encountersOk) return reject(NarratorRejection.ENCOUNTER_NOT_AUTHORIZED)

        if (!modifierAuthorized(proposal.modifierId, context)) return reject(NarratorRejection.MODIFIER_NOT_AUTHORIZED)

        if (scene) context.threatBudget?.let { target ->
            val ceiling = ThreatCatalogue.ceilingOf(target)
            val modifierCost = ThreatCatalogue.modifierCostOrNull(proposal.modifierId) ?: return reject(NarratorRejection.MODIFIER_NOT_AUTHORIZED)
            // Per fight of each option (B7.5 d), every authored one: no floor, so the cheaper routes of an act stay valid.
            val over = context.options.any { o -> context.authoredCombatsOf(o).any { ThreatCatalogue.encounterCost(it.enemies) + modifierCost > ceiling } }
            if (over) return reject(NarratorRejection.OVER_BUDGET)
        }

        val layoutsOk = if (scene) proposal.provaLayouts.keys == context.provaLayouts.keys &&
            proposal.provaLayouts.all { (optionId, layoutId) -> layoutId in context.provaLayouts.getValue(optionId) } else proposal.provaLayouts.isEmpty()
        if (!layoutsOk) return reject(NarratorRejection.LAYOUT_NOT_AUTHORIZED)

        if (!perkOfferValid(proposal, context)) return reject(NarratorRejection.PERK_OFFER_INVALID)

        // No catalogue of prepared lines in the core yet: any line id is outside it.
        if (proposal.lineIds.isNotEmpty()) return reject(NarratorRejection.LINE_NOT_AUTHORIZED)

        if (proposal.facts.any { !NarratorFactCatalogue.has(it) }) return reject(NarratorRejection.FACT_NOT_AUTHORIZED)

        return NarratorValidation.Accepted
    }

    /**
     * The modifier of a scene: one of the era's variants (none in an era without Sobrecarga), and exactly the era's one where it could not
     * act or the act has no budget entry (B7.5 b, c). A blessing offer carries none.
     */
    private fun modifierAuthorized(modifierId: String?, context: NarratorContext): Boolean {
        if (context.kind != NarratorDecisionKind.SCENE) return modifierId == null
        val inEra = if (context.overloadVariants.isEmpty()) modifierId == null else modifierId in context.overloadVariants
        if (!inEra) return false
        if (!context.hasFight || context.threatBudget == null) return modifierId == context.eraModifierId
        return true
    }

    /** B7.6: distinct offerable blessings not taken yet, exactly `min(PERK_OFFER_SIZE, left)` of them; nothing in a scene. */
    private fun perkOfferValid(proposal: NarratorProposal, context: NarratorContext): Boolean {
        val offer = proposal.perkOffer
        if (context.kind == NarratorDecisionKind.SCENE) return offer.isEmpty()
        val left = context.offerablePerks.filter { it.offered && it !in context.takenPerks }
        return offer.distinct().size == offer.size && offer.size == minOf(JourneyBalance.PERK_OFFER_SIZE, left.size) && offer.all { it in left }
    }

    /**
     * The threat of the act with [proposal]'s modifier: the largest `cost(encounter) + cost(modifier)` among its options with a fight, 0 when
     * none has one (report only, B7.8). An encounter the catalogue does not authorize counts nothing.
     */
    fun threatCostOf(proposal: NarratorProposal, context: NarratorContext): Int {
        val modifierCost = ThreatCatalogue.modifierCostOrNull(proposal.modifierId) ?: 0
        return proposal.encounters.mapNotNull { (optionId, encounterId) ->
            val option = context.options.firstOrNull { it.optionId == optionId } ?: return@mapNotNull null
            context.authoredCombatOf(option)?.takeIf { NarratorContext.encounterIdOf(it) == encounterId }
                ?.let { ThreatCatalogue.encounterCost(it.enemies) + modifierCost }
        }.maxOrNull() ?: 0
    }

    /** The prefixes of the achievement keys ([AchievementCatalogue]): `ach:` and `oneoff:`. */
    private val FORBIDDEN_PREFIXES = listOf("${AchievementCatalogue.KEY_PREFIX}:", AchievementCatalogue.ONEOFF_PREFIX)

    private fun stringsOf(p: NarratorProposal): List<String> =
        listOf(p.sceneId) + p.optionIds + p.encounters.keys + p.encounters.values + listOfNotNull(p.modifierId) +
            p.provaLayouts.keys + p.provaLayouts.values + p.perkOffer.map { it.code } + p.lineIds + p.facts
}

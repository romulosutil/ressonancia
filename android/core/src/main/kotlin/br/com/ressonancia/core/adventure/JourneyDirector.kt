package br.com.ressonancia.core.adventure

import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.chronicle.EchoRules
import br.com.ressonancia.core.collection.CombatGradeCalculator
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckRules
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.EnemySkinCatalogue
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyAct
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyConsequence
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.JourneyOption
import br.com.ressonancia.core.content.JourneyProva
import br.com.ressonancia.core.content.ProvaSkin
import br.com.ressonancia.core.content.PuzzleCatalogue
import br.com.ressonancia.core.content.RiftEscalationCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.content.SynergyRules
import br.com.ressonancia.core.content.VictoryRewardKind
import br.com.ressonancia.core.content.OverloadCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.narrator.NarratorDecisionKind
import br.com.ressonancia.core.narrator.NarratorDecisionRecord
import br.com.ressonancia.core.narrator.NarratorSeeds
import br.com.ressonancia.core.narrator.NarratorTurn
import br.com.ressonancia.core.puzzle.PuzzleRules
import br.com.ressonancia.core.puzzle.PuzzleSnapshot
import br.com.ressonancia.core.rules.DeterministicRng
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.HeroGuardRules

/**
 * Engine of the 0.3.0 journey (ruleset 5.0-J.1; jornada-0.3.0 sections 2-4). Data-driven: the acts, options and consequences are a
 * [JourneyDefinition]; every number is in [JourneyBalance]. [AdventureEngine] delegates here whenever [AdventureState.journey] is set,
 * so the app keeps one entry point (create / currentValidatedScene / commitChoice / submitDuoSceneVote / confirmCombatVictoryAndAdvance /
 * retryCurrentCombatWithFullHp) and adds the journey-only ones below (deck, owned cards).
 *
 * Flow of an act: SCENE (pick an option) -> [PUZZLE] -> [LOAN_PICK] -> [MERCHANT] -> [DECK -> COMBAT -> [POST_FIGHT_LOAN_PICK]] -> level
 * up -> PERK_PICK -> next act's SCENE; the last act ends in FINISHED. POST_FIGHT_LOAN_PICK (B5.9) only follows a won fight that is not the
 * last one, in an era that lends after fights (Voltéria). PUZZLE (0.5.0) only exists in journeys with [JourneyState.provasEnabled]. Every step is pure, deterministic (same journey + same commands = same state) and idempotent by command id.
 */
object JourneyDirector {
    const val EFFECT_OPTION = "EFFECT_JOURNEY_OPTION"
    const val EFFECT_LOAN = "EFFECT_JOURNEY_LOAN"
    const val EFFECT_MERCHANT_DONE = "EFFECT_JOURNEY_MERCHANT_DONE"
    const val EFFECT_DECK = "EFFECT_JOURNEY_DECK"
    const val EFFECT_PERK = "EFFECT_JOURNEY_PERK"
    const val EFFECT_POST_FIGHT_LOAN = "EFFECT_JOURNEY_POST_FIGHT_LOAN"
    const val EFFECT_PREFIX = "EFFECT_JOURNEY_"

    const val OPT_DECK_CONFIRM = "opt_journey_deck"
    const val OPT_MERCHANT_DONE = "opt_journey_merchant_done"
    const val LOAN_PREFIX = "loan_"
    const val PERK_PREFIX = "perk_"
    /** Option id of a post-fight loan card (B5.9): `postloan_{code}`. */
    const val POST_LOAN_PREFIX = "postloan_"

    /** B5.9: the line of the post-fight loan step (the app shows it above the two cards). */
    const val POST_FIGHT_LOAN_PROMPT_PT = "Prêmio da luta: escolha uma técnica de Voltéria emprestada até o fim da jornada."

    /** B5.9: the preview of a fight that lends after the victory (Voltéria, every fight but the last). */
    const val POST_FIGHT_LOAN_PREVIEW_PT = "Prêmio da luta: cada herói escolhe uma técnica de Voltéria emprestada até o fim da jornada"

    // ------------------------------------------------------------------ creation and queries

    fun create(
        adventureId: String,
        sessionId: String,
        seed: Long,
        mode: GameMode,
        humanHero: HeroId,
        definition: JourneyDefinition,
        config: RulesetConfig,
        owned: Map<HeroId, Set<CardAbilityId>>?,
        decks: DeckSelection?,
        provasEnabled: Boolean = false,
        /** The profile's Crônica: its [Chronicle.snapshot] is frozen in [JourneyState.chronicleSnapshot]; nothing changes it afterwards. */
        chronicle: Chronicle = Chronicle(),
        riftLevel: Int = 0,
        trialCardId: CardAbilityId? = null,
        metaRewardsEnabled: Boolean = false
    ): AdventureState {
        require(config.collectibleAbilities.isNotEmpty()) { "A jornada exige um ruleset com cartas colecionáveis (5.0-J.1)." }
        JourneyCatalogue.register(definition) // a state stores only the id; synthetic definitions (tests, future worlds) resolve through the registry
        val clampedRift = riftLevel.coerceIn(RiftEscalationCatalogue.MIN_RIFT_LEVEL, RiftEscalationCatalogue.MAX_RIFT_LEVEL)
        val trialOwner = trialCardId?.let { CollectionCatalogue.ownerOf(it) }
        val initialLoaned = if (trialCardId != null && trialOwner != null && trialCardId in config.collectibleAbilities) {
            mapOf(trialOwner to listOf(trialCardId))
        } else {
            emptyMap()
        }
        val initialLoanedBridges = if (trialCardId != null && trialOwner == null && trialCardId in config.collectibleAbilities) {
            listOf(trialCardId)
        } else {
            emptyList()
        }
        val base = JourneyState(
            definitionId = definition.id,
            owned = owned ?: emptyMap(),
            provasEnabled = provasEnabled,
            chronicleSnapshot = chronicle.snapshot(),
            loaned = initialLoaned,
            loanedBridges = initialLoanedBridges,
            riftLevel = clampedRift,
            trialCardId = trialCardId?.takeIf { it in config.collectibleAbilities },
            metaRewardsEnabled = metaRewardsEnabled
        )
        val withDecks = decks?.let { sel ->
            val withAbilities = HeroId.entries.fold(base) { j, h ->
                val chosen = sel.forHero(h, config)
                if (validate(j, h, chosen, config).isEmpty()) j.copy(decks = j.decks + (h to chosen)) else j
            }
            // Ponte da dupla: kept only when this ruleset has it and the profile unlocked it (else the base Ponte, the field's default).
            if (validateBridgeOf(withAbilities, sel.bridgeAbility, config).isEmpty()) withAbilities.copy(bridgeAbility = sel.bridgeAbility)
            else withAbilities
        } ?: base
        val created = AdventureState(
            rulesetVersion = config.rulesetVersion,
            contentVersion = config.contentVersion,
            adventureId = adventureId,
            sessionId = sessionId,
            seed = seed,
            rng = DeterministicRng.create(seed),
            mode = mode,
            humanHero = humanHero,
            currentNode = AdventureNodeId.JOURNEY_SCENE,
            narrativeLeader = HeroId.ILSA, // Ilsa leads the first choice; the leadership alternates after each completed choice
            duoVoteState = DuoNarrativeVoteState(currentVoter = HeroId.ILSA),
            rhenHp = config.rhenMaxHp,
            rhenMaxHp = config.rhenMaxHp,
            ilsaHp = config.ilsaMaxHp,
            ilsaMaxHp = config.ilsaMaxHp,
            resumeSummaryTextPt = "Início da jornada: ${definition.acts.first().titlePt}.",
            journey = withDecks
        )
        // Etapa 7 (B7.2): the scene of act 1 is decided and recorded in the same transition that creates the journey.
        return NarratorTurn.decide(created, NarratorDecisionKind.SCENE)
    }

    /**
     * Etapa 7 (B7.8): decision [kind] of act [actIndex] (0-based) as this journey applies it: the recorded one or, when there is none (a
     * save made before Etapa 7), the [br.com.ressonancia.core.narrator.OfflineNarrator]'s recomputed, which is identical. Every consumer
     * (fight, Prova, blessing offer, previews) reads it here.
     */
    fun decisionFor(adventure: AdventureState, actIndex: Int, kind: NarratorDecisionKind): NarratorDecisionRecord =
        NarratorTurn.recorded(adventure, actIndex, kind) ?: NarratorTurn.offlineRecord(adventure, kind, actIndex)

    /** The Sobrecarga variant of act [actIndex]'s fights, read from the act's scene decision (B7.8: one origin for fight and preview). */
    private fun overloadVariantOfAct(adventure: AdventureState, actIndex: Int): String? =
        decisionFor(adventure, actIndex, NarratorDecisionKind.SCENE).modifierId

    fun definitionOf(adventure: AdventureState): JourneyDefinition =
        JourneyCatalogue.definition(requireNotNull(adventure.journey) { "Não é uma jornada." }.definitionId)

    /**
     * The current act as this journey plays it: the definition's act plus the echoes active in the journey's frozen Crônica
     * ([EchoRules.effectiveAct], eras-e-economia §3.3). Every reading of the act's options and scene goes through here, so an option an
     * echo creates is shown, accepted and resolved like the others; without an active echo it is the definition's act.
     */
    fun currentAct(adventure: AdventureState): JourneyAct = effectiveAct(adventure, adventure.journey!!.actIndex)

    /** Act [actIndex] (0-based) as this journey plays it ([currentAct] for any act: the end screen lists the choices with it). */
    fun effectiveAct(adventure: AdventureState, actIndex: Int): JourneyAct = EchoRules.effectiveAct(adventure, actIndex)

    /** The option picked in the current act, or null before the pick. */
    fun currentOption(adventure: AdventureState): JourneyOption? {
        val j = adventure.journey ?: return null
        return currentAct(adventure).options.firstOrNull { it.optionId == j.currentOptionId }
    }

    /** The options of the current act this journey shows: "Decifrar os selos" and the like only with Provas (remote rooms never see them). */
    fun visibleOptions(adventure: AdventureState): List<JourneyOption> {
        val j = adventure.journey ?: return emptyList()
        return currentAct(adventure).options.filter { it.visibleWith(j.provasEnabled) }
    }

    /** The option's Prova when this journey plays it (offline journeys only), else null (the 0.3.0 consequences apply directly). */
    private fun provaOf(j: JourneyState, option: JourneyOption): JourneyProva? = option.prova?.takeIf { j.provasEnabled }

    /**
     * The consequences [option] has in this journey: the 0.3.0 list, or, for a Prova, the branch its outcome picked (nothing while the
     * Prova is in progress).
     */
    private fun effectiveConsequences(j: JourneyState, option: JourneyOption): List<JourneyConsequence> {
        val prova = provaOf(j, option) ?: return option.consequences
        val outcome = j.puzzle?.takeIf { it.actIndex == j.actIndex }?.outcome ?: return emptyList()
        return prova.consequencesFor(outcome)
    }

    private fun combatOf(j: JourneyState, option: JourneyOption?): JourneyConsequence.Combat? =
        option?.let { effectiveConsequences(j, it).filterIsInstance<JourneyConsequence.Combat>().firstOrNull() }

    /**
     * The fight of the current act, if any: [JourneyOption.combat] for the 0.3.0 options, or the fight a Prova outcome leads to
     * ("Decifrar os selos" out of turns -> the Sentinela Ancestral). Prefer this over `currentOption(...)?.combat`.
     */
    fun currentCombat(adventure: AdventureState): JourneyConsequence.Combat? {
        val j = adventure.journey ?: return null
        return combatOf(j, currentOption(adventure))
    }

    /** True when the group is playing the last act (or has finished it). */
    fun isLastAct(adventure: AdventureState): Boolean = adventure.journey!!.actIndex == definitionOf(adventure).acts.size - 1

    /** Rewards still to be applied to the profile (the app applies them all, idempotently, whenever it saves). */
    fun rewardEvents(adventure: AdventureState): List<JourneyRewardEvent> = adventure.journey?.rewardEvents ?: emptyList()

    /** The three blessings on offer (empty outside the PERK_PICK step). */
    fun perkOffer(adventure: AdventureState) = (adventure.journey?.pendingPerkOffer ?: emptyList()).map { JourneyBalance.perk(it) }

    /** The cards of the open loan offer (empty outside the LOAN_PICK step). */
    fun loanOffer(adventure: AdventureState): List<CardAbilityId> = adventure.journey?.pendingLoanCandidates ?: emptyList()

    /** B5.9: the post-fight loan offer of the hero of the turn (null outside the POST_FIGHT_LOAN_PICK step). */
    fun postFightLoanOffer(adventure: AdventureState): PostFightLoanOffer? =
        adventure.journey?.takeIf { it.phase == JourneyPhase.POST_FIGHT_LOAN_PICK }?.pendingPostFightLoans?.firstOrNull()

    /** B5.9: the hero who picks now in the POST_FIGHT_LOAN_PICK step (Rhen first, then Ilsa), or null. */
    fun postFightLoanHero(adventure: AdventureState): HeroId? = postFightLoanOffer(adventure)?.hero

    /** B5.9: the cards the hero of the turn may pick (1 or 2, catalogue definitions via [RulesetCatalogue.cardDefinition]); empty outside the step. */
    fun postFightLoanCandidates(adventure: AdventureState): List<CardAbilityId> = postFightLoanOffer(adventure)?.candidates ?: emptyList()

    /** B5.10: the Pontes lent to the pair in this journey (selectable on the deck screen; never in the collection). */
    fun loanedBridges(adventure: AdventureState): List<CardAbilityId> = adventure.journey?.loanedBridges ?: emptyList()

    /** Kael's opening Carga with the choices made so far (clamped to 0..3). */
    fun kaelOpeningCharge(journey: JourneyState): Int =
        (JourneyBalance.KAEL_BASE_OPENING_CHARGE + journey.kaelChargeDelta).coerceIn(0, 3)

    /** True for an enemy that opens its fight with [kaelOpeningCharge]: Kael and the skins of his profile (the Aurora Perpétua, B4.4). */
    fun takesOpeningCharge(kind: EnemyKind): Boolean = EnemySkinCatalogue.profileOf(kind) == EnemyKind.KAEL

    /**
     * The enemy of [definition] whose opening Carga the route moves ([JourneyConsequence.KaelOpeningCharge]): the first one of Kael's
     * profile in its fights (Kael in the first world, the Aurora Perpétua in Voltéria); Kael when the journey has none.
     */
    fun openingChargeBoss(definition: JourneyDefinition): EnemyKind =
        definition.acts.asSequence().flatMap { it.options.asSequence() }
            .flatMap { o -> (o.consequences + (o.prova?.let { it.onSuccess + it.onFailure + it.onRelic } ?: emptyList())).asSequence() }
            .filterIsInstance<JourneyConsequence.Combat>().flatMap { it.enemies.asSequence() }
            .firstOrNull { takesOpeningCharge(it) } ?: EnemyKind.KAEL

    /** " Kael abre o combate com Carga N." in the last act (the boss of the journey's own name), "" before it. */
    fun openingChargeLinePt(adventure: AdventureState): String {
        val j = adventure.journey ?: return ""
        if (!isLastAct(adventure)) return ""
        return " ${EnemySkinCatalogue.shortNamePt(openingChargeBoss(definitionOf(adventure)))} abre o combate com Carga ${kaelOpeningCharge(j)}."
    }

    /** True when the achievements of this journey's era pay Diamantes ([EraCatalogue.isPayable]; Voltéria does not, B4.3). */
    fun eraPays(adventure: AdventureState): Boolean = EraCatalogue.isPayable(definitionOf(adventure).eraId)

    /** Modifiers of a fight of the current act (what [CombatState.modifiers] carries). */
    fun modifiersForCurrentAct(adventure: AdventureState): CombatModifiers {
        val j = adventure.journey!!
        return JourneyBalance.modifiersFor(
            j.actIndex + 1, j.perks, adventure.rhenMaxHp, adventure.ilsaMaxHp, j.lastStandSpent,
            definitionOf(adventure).eraIdOf(j.actIndex), overloadVariantOfAct(adventure, j.actIndex)
        ).copy(announcePerks = j.provasEnabled)
    }

    /** Tells the director which cards the profile owns now (after a purchase at the merchant, for example). */
    fun withOwnedCards(adventure: AdventureState, owned: Map<HeroId, Set<CardAbilityId>>): AdventureState {
        val j = adventure.journey ?: return adventure
        return adventure.copy(journey = j.copy(owned = owned))
    }

    // ------------------------------------------------------------------ decks

    /** Base + unlocked + loaned in this journey (+ optional temporary test-loan cards); never persisted to the save. */
    private fun allowedFor(
        j: JourneyState,
        hero: HeroId,
        config: RulesetConfig,
        owned: Map<HeroId, Set<CardAbilityId>>? = null,
        extraLoaned: Set<CardAbilityId> = emptySet()
    ): Set<CardAbilityId> {
        val heroExtra = if (extraLoaned.isEmpty()) emptySet() else extraLoaned.filter {
            val owner = CollectionCatalogue.ownerOf(it)
            owner == null || owner == hero
        }
        return CollectionCatalogue.baseAbilities(hero, config).toSet() + ((owned ?: j.owned)[hero] ?: emptySet()) +
            j.loanedFor(hero) + j.loanedBridges + heroExtra
    }

    /** The cards [hero] may bring to the next fight: the base three, the unlocked ones and the ones loaned in this journey. */
    fun availableAbilities(
        adventure: AdventureState,
        hero: HeroId,
        owned: Map<HeroId, Set<CardAbilityId>>? = null,
        extraLoaned: Set<CardAbilityId> = emptySet()
    ): List<CardAbilityId> {
        val j = adventure.journey!!
        val config = RulesetCatalogue.configFor(adventure)
        val allowed = allowedFor(j, hero, config, owned, extraLoaned)
        val base = CollectionCatalogue.baseAbilities(hero, config)
        return CollectionCatalogue.ownedAbilities(hero, config).filter { it in allowed && (it in config.journeyAbilities || it in base) }
    }

    private fun validate(
        j: JourneyState,
        hero: HeroId,
        abilities: List<CardAbilityId>,
        config: RulesetConfig,
        owned: Map<HeroId, Set<CardAbilityId>>? = null,
        extraLoaned: Set<CardAbilityId> = emptySet()
    ): List<String> =
        DeckRules.validate(hero, abilities, config, allowedFor(j, hero, config, owned, extraLoaned))

    /** Why [abilities] cannot be [hero]'s deck now (empty = valid). Unlocked cards = [owned] (or what the director last learned) + this journey's loans. */
    fun validateDeck(
        adventure: AdventureState,
        hero: HeroId,
        abilities: List<CardAbilityId>,
        owned: Map<HeroId, Set<CardAbilityId>>? = null,
        extraLoaned: Set<CardAbilityId> = emptySet()
    ): List<String> =
        validate(adventure.journey!!, hero, abilities, RulesetCatalogue.configFor(adventure), owned, extraLoaned)

    /** The deck of [hero] the deck screen starts with: the last one played if still valid, else the base three. */
    fun effectiveDeck(adventure: AdventureState, hero: HeroId, extraLoaned: Set<CardAbilityId> = emptySet()): List<CardAbilityId> {
        val j = adventure.journey!!
        val config = RulesetCatalogue.configFor(adventure)
        val stored = j.decks[hero]
        return if (stored != null && validate(j, hero, stored, config, extraLoaned = extraLoaned).isEmpty()) stored
        else CollectionCatalogue.baseAbilities(hero, config)
    }

    private fun validateBridgeOf(
        j: JourneyState,
        bridge: CardAbilityId,
        config: RulesetConfig,
        owned: Map<HeroId, Set<CardAbilityId>>? = null,
        extraLoaned: Set<CardAbilityId> = emptySet()
    ): List<String> =
        DeckRules.validateBridge(bridge, config, HeroId.entries.associateWith { allowedFor(j, it, config, owned, extraLoaned) })

    /**
     * Why [bridge] cannot be the Ponte da dupla of this journey (empty = valid): it must be a Ponte of the save's ruleset
     * ([RulesetCatalogue.cardsFor]) and owned or loaned, including temporary test loans.
     */
    fun validateBridge(
        adventure: AdventureState,
        bridge: CardAbilityId,
        owned: Map<HeroId, Set<CardAbilityId>>? = null,
        extraLoaned: Set<CardAbilityId> = emptySet()
    ): List<String> =
        validateBridgeOf(adventure.journey!!, bridge, RulesetCatalogue.configFor(adventure), owned, extraLoaned)

    /** The Pontes the pair may pick for the next fight (the base Ponte first). One entry = nothing to choose. */
    fun availableBridges(
        adventure: AdventureState,
        owned: Map<HeroId, Set<CardAbilityId>>? = null,
        extraLoaned: Set<CardAbilityId> = emptySet()
    ): List<CardAbilityId> {
        val j = adventure.journey!!
        val config = RulesetCatalogue.configFor(adventure)
        return DeckRules.availableBridges(config, HeroId.entries.associateWith { allowedFor(j, it, config, owned, extraLoaned) })
    }

    /** The Ponte da dupla of the next fight: the one stored in the journey if still valid, else the base Ponte. */
    fun effectiveBridge(adventure: AdventureState, extraLoaned: Set<CardAbilityId> = emptySet()): CardAbilityId {
        val j = adventure.journey ?: return RulesetCatalogue.defaultBridgeAbility
        val stored = j.bridgeAbility
        return if (validateBridge(adventure, stored, extraLoaned = extraLoaned).isEmpty()) stored else RulesetCatalogue.defaultBridgeAbility
    }

    /** Catalogue name of the Ponte da dupla of this journey (texts of scenes, blessings and options). */
    fun bridgeNamePt(adventure: AdventureState, extraLoaned: Set<CardAbilityId> = emptySet()): String =
        RulesetCatalogue.cardDefinition(effectiveBridge(adventure, extraLoaned), RulesetCatalogue.configFor(adventure)).namePt

    /**
     * Records [bridge] as the Ponte da dupla for the next fight (step DECK; one choice for the pair, the same Ponte in both decks).
     * An invalid Ponte ([validateBridge]) leaves the state unchanged. Idempotent by [commandId].
     */
    fun selectBridge(
        adventure: AdventureState,
        bridge: CardAbilityId,
        commandId: String,
        owned: Map<HeroId, Set<CardAbilityId>>? = null,
        extraLoaned: Set<CardAbilityId> = emptySet()
    ): AdventureState {
        val j = adventure.journey ?: return adventure
        if (commandId in adventure.confirmedCommandIds) return adventure
        if (j.phase != JourneyPhase.DECK) return adventure
        if (validateBridge(adventure, bridge, owned, extraLoaned).isNotEmpty()) return adventure
        val j2 = (if (owned != null) j.copy(owned = owned) else j)
        return adventure.copy(
            journey = j2.copy(bridgeAbility = bridge),
            confirmedCommandIds = adventure.confirmedCommandIds + commandId
        )
    }

    /** Synergy lines for the chosen decks (deck screen). */
    fun synergyLines(adventure: AdventureState, extraLoaned: Set<CardAbilityId> = emptySet()): List<String> =
        SynergyRules.pairsFor(effectiveDeck(adventure, HeroId.RHEN, extraLoaned), effectiveDeck(adventure, HeroId.ILSA, extraLoaned))
            .map { it.textPt }

    /**
     * Records [abilities] as [hero]'s deck for the next fight (step DECK). Invalid decks (not exactly 3 distinct own abilities that
     * are unlocked or loaned) leave the state unchanged; [validateDeck] gives the reasons. [owned] (optional) refreshes what the
     * director knows the profile owns. Idempotent by [commandId].
     */
    fun selectDeck(
        adventure: AdventureState,
        hero: HeroId,
        abilities: List<CardAbilityId>,
        commandId: String,
        owned: Map<HeroId, Set<CardAbilityId>>? = null,
        extraLoaned: Set<CardAbilityId> = emptySet()
    ): AdventureState {
        val j = adventure.journey ?: return adventure
        if (commandId in adventure.confirmedCommandIds) return adventure
        if (j.phase != JourneyPhase.DECK) return adventure
        val config = RulesetCatalogue.configFor(adventure)
        if (validate(j, hero, abilities, config, owned, extraLoaned).isNotEmpty()) return adventure
        val j2 = (if (owned != null) j.copy(owned = owned) else j)
        return adventure.copy(
            journey = j2.copy(decks = j2.decks + (hero to abilities.toList())),
            confirmedCommandIds = adventure.confirmedCommandIds + commandId
        )
    }

    /** Starts the fight with the decks selected (pre-filled with the last ones). Same as picking the deck scene's only option. */
    fun confirmDeck(
        adventure: AdventureState,
        commandId: String,
        owned: Map<HeroId, Set<CardAbilityId>>? = null,
        extraLoaned: Set<CardAbilityId> = emptySet()
    ): AdventureState {
        val j = adventure.journey ?: return adventure
        if (commandId in adventure.confirmedCommandIds) return adventure
        if (j.phase != JourneyPhase.DECK) return adventure
        val withOwned = if (owned != null) adventure.copy(journey = j.copy(owned = owned)) else adventure
        return startFight(
            withOwned.copy(confirmedCommandIds = withOwned.confirmedCommandIds + commandId),
            RulesetCatalogue.configFor(withOwned),
            extraLoaned = extraLoaned
        )
    }

    // ------------------------------------------------------------------ scenes

    fun validatedScene(adventure: AdventureState, config: RulesetConfig = RulesetCatalogue.configFor(adventure)): ValidatedScene =
        SceneValidator.validate(propose(adventure, config))

    fun propose(
        adventure: AdventureState,
        config: RulesetConfig = RulesetCatalogue.configFor(adventure),
        extraLoaned: Set<CardAbilityId> = emptySet()
    ): SceneProposal {
        val j = adventure.journey ?: throw IllegalArgumentException("Não é uma jornada.")
        val act = currentAct(adventure)
        return when (j.phase) {
            JourneyPhase.SCENE -> actScene(adventure, j, act, config, bridgeNamePt(adventure, extraLoaned))
            JourneyPhase.PUZZLE -> puzzleScene(adventure, j, act)
            JourneyPhase.LOAN_PICK -> loanScene(adventure, j, act)
            JourneyPhase.MERCHANT -> SceneProposal(
                sceneId = AdventureNodeId.JOURNEY_SCENE,
                titlePt = "Mercador — ${act.titlePt}",
                narrativeTextPt = "O mercador estende a mesa de cartas e relíquias. Compre o que quiser com seus Diamantes; quando terminar, a dupla segue viagem.",
                options = listOf(
                    SceneOptionProposal(
                        optionId = OPT_MERCHANT_DONE,
                        labelPt = "Seguir viagem",
                        narrativeDescriptionPt = "Fechar a loja e continuar.",
                        mechanicalConsequencePt = "Encerra a visita ao mercador. Cartas compradas ficam na coleção.",
                        effectId = EFFECT_MERCHANT_DONE
                    )
                )
            )
            JourneyPhase.DECK -> deckScene(adventure, j, act, config, extraLoaned)
            JourneyPhase.PERK_PICK -> perkScene(adventure, j, act, bridgeNamePt(adventure, extraLoaned))
            JourneyPhase.POST_FIGHT_LOAN_PICK -> postFightLoanScene(adventure, j, act)
            JourneyPhase.COMBAT -> {
                val fight = currentCombat(adventure)
                SceneProposal(
                    sceneId = AdventureNodeId.JOURNEY_COMBAT,
                    titlePt = "Combate — ${fight?.encounterTitlePt ?: act.titlePt}",
                    narrativeTextPt = act.narrativePt,
                    encounterProposal = fight?.let { EncounterProposal("enc_${it.combatKey}", it.enemies) }
                )
            }
            JourneyPhase.FINISHED -> {
                val ending = definitionOf(adventure).ending
                SceneProposal(
                    sceneId = AdventureNodeId.JOURNEY_END,
                    titlePt = ending.titlePt,
                    narrativeTextPt = ending.leadPt +
                        "Com ${definitionOf(adventure).acts.size} atos vencidos (Vida final Rhen ${adventure.rhenHp}/${adventure.rhenMaxHp}, Ilsa ${adventure.ilsaHp}/${adventure.ilsaMaxHp}), " +
                        ending.closingPt
                )
            }
        }
    }

    private fun levelConfig(adventure: AdventureState, j: JourneyState, config: RulesetConfig, level: Int = j.actIndex + 1): RulesetConfig =
        JourneyBalance.deriveConfig(config, JourneyBalance.modifiersFor(
            level, j.perks, adventure.rhenMaxHp, adventure.ilsaMaxHp,
            eraId = definitionOf(adventure).eraIdOf(j.actIndex), overloadVariantId = overloadVariantOfAct(adventure, j.actIndex)
        ))

    /** The encounter in the preview: names (and plural) of the kind, numbers of its profile (a skin of Voltéria has its profile's, B4.4). */
    private fun enemiesPt(enemies: List<EnemyKind>, cfg: RulesetConfig): String =
        enemies.groupBy { it }.entries.joinToString(" + ") { (kind, list) ->
            val profile = EnemySkinCatalogue.profileOf(kind)
            val hp = when (profile) {
                EnemyKind.ECO_LOBO -> cfg.ecoLoboMaxHp
                EnemyKind.SENTINELA_LASCA -> cfg.sentinelaMaxHp
                EnemyKind.SENTINELA_ANCESTRAL -> cfg.ancestralMaxHp
                EnemyKind.KAEL -> cfg.kaelMaxHp
                EnemyKind.LOBO_ALFA -> requireNotNull(cfg.duoBreak) { "Lobo Alfa fora do 5.0-J.5" }.alphaMaxHp
                else -> error("Inimigo sem perfil calibrado: $kind")
            }
            when {
                profile == EnemyKind.KAEL -> "${kind.displayName} ($hp de Vida; Fase 2 aos ${cfg.kaelPhase2ThresholdHp})"
                list.size == 1 -> "${kind.displayName} ($hp de Vida)"
                else -> "${list.size} ${EnemySkinCatalogue.pluralPt(kind)} ($hp de Vida cada)"
            }
        }

    private fun consequencePt(adventure: AdventureState, j: JourneyState, option: JourneyOption, cfg: RulesetConfig, bridgeName: String): String {
        val echo = EchoRules.echoOfOption(definitionOf(adventure), j.actIndex, j.chronicleSnapshot, option.optionId)
        val lead = echo?.let { "$ECHO_NOTE_PREFIX_PT${it.notePt} · " } ?: ""
        val prova = provaOf(j, option) ?: return lead + (consequenceListPt(adventure, option.consequences, cfg, bridgeName).ifEmpty { listOf(NOTHING_HAPPENS_PT) })
            .joinToString(" · ") + "."
        return lead + provaConsequencePt(adventure, j, option, prova, cfg, bridgeName)
    }

    /** The lead of the preview of an option an echo created or changed (rule 4 of eras-e-economia §3.3); the echo's [br.com.ressonancia.core.chronicle.EchoRule.notePt] follows. */
    const val ECHO_NOTE_PREFIX_PT = "Eco da Crônica: "

    /** The preview of an option with no mechanical consequence (an echo's way through, ex.: the rota de manutenção). */
    const val NOTHING_HAPPENS_PT = "Sem luta e sem prêmio"

    /** The stakes of a Prova, shown before the confirmation like every other consequence (provas-e-bencaos-0.5 section 2). */
    private fun provaConsequencePt(adventure: AdventureState, j: JourneyState, option: JourneyOption, prova: JourneyProva, cfg: RulesetConfig, bridgeName: String): String {
        // B7.8: the layout of the act's scene decision, the same one the commit plays (preview and effect never diverge).
        val layoutId = provaLayoutOf(adventure, j.actIndex, option)
        fun branch(list: List<JourneyConsequence>) = consequenceListPt(adventure, list, cfg, bridgeName).joinToString(" · ")
        val skin = prova.skin
        return when (prova.kind) {
            PuzzleKind.PANTANO -> {
                val layout = PuzzleCatalogue.swampLayout(layoutId)
                val rules = skin?.let { "${it.titlePt}. ${it.fill(it.previewRulesPt, ice = layout.iceCharges, ember = layout.emberCharges)}" }
                    ?: ("Travessia do Pântano. Ilsa congela a Água (${layout.iceCharges} cargas de Gelo) e Rhen queima o Espinheiro " +
                        "(${layout.emberCharges} cargas de Brasa); queimar derrete o Gelo vizinho, então a ordem importa. Desfazer e recomeçar são livres")
                "Prova sem luta: $rules" +
                    " · Atravessou: ninguém perde Vida · ${branch(prova.onSuccess)}" +
                    (if (prova.onRelic.isNotEmpty()) " · Com a relíquia: ${branch(prova.onRelic)}" else "") +
                    " · Desistir: ${branch(prova.onFailure)}."
            }
            PuzzleKind.SELOS -> {
                val layout = PuzzleCatalogue.sealsLayout(layoutId)
                val limit = br.com.ressonancia.core.puzzle.SealsSolver.distance(layout.offsets) + PuzzleCatalogue.SEALS_TURN_SLACK
                val rules = skin?.let { "${it.titlePt}. ${it.fill(it.previewRulesPt, turns = limit)}" }
                    ?: "Selos da Sentinela. Três anéis engrenados, até $limit giros e sem desfazer"
                // B4.3: numa era sem pagamento a luta da elite não paga, então não há Diamantes a perder ao alinhar.
                val aligned = if (eraPays(adventure)) SEALS_ALIGNED_PAID_ERA_PT else SEALS_ALIGNED_UNPAID_ERA_PT
                "Prova: $rules" +
                    " · $aligned · ${branch(prova.onSuccess)}" +
                    " · ${skin?.failurePreviewPt ?: "Esgotou os giros: a Sentinela desperta"} · ${branch(prova.onFailure)} · ${skin?.failureNoLoanPt ?: "sem carta emprestada"}."
            }
        }
    }

    private fun consequenceListPt(adventure: AdventureState, consequences: List<JourneyConsequence>, cfg: RulesetConfig, bridgeName: String): List<String> {
        val parts = mutableListOf<String>()
        for (c in consequences) when (c) {
            is JourneyConsequence.HpLossPct -> {
                val r = adventure.rhenMaxHp * c.pct / 100
                val i = adventure.ilsaMaxHp * c.pct / 100
                parts += "Sem luta · Cada herói perde ${c.pct}% da Vida máx. (Rhen -$r, Ilsa -$i; nunca abaixo de 1)"
            }
            is JourneyConsequence.LoanChoice -> {
                val names = c.candidates.mapNotNull { RulesetCatalogue.cardDefinitionOrNull(it)?.namePt }
                parts += "Empresta 1 carta à escolha entre ${names.size} (${names.joinToString(" ou ")}) até o fim da jornada"
            }
            is JourneyConsequence.Heal ->
                parts += if (c.full) "Restaura toda a Vida dos dois heróis (Rhen ${adventure.rhenMaxHp}/${adventure.rhenMaxHp}, Ilsa ${adventure.ilsaMaxHp}/${adventure.ilsaMaxHp}), inclusive Caídos"
                else "Cura ${JourneyBalance.PARTIAL_HEAL_PCT}% da Vida máx. de cada herói (Rhen +${healAmount(adventure.rhenMaxHp)}, Ilsa +${healAmount(adventure.ilsaMaxHp)})"
            JourneyConsequence.BridgeBonus -> parts += "+${JourneyBalance.REST_BRIDGE_BONUS_FIXED} de dano fixo em $bridgeName até o fim da jornada"
            is JourneyConsequence.LoanBridge -> {
                val name = RulesetCatalogue.cardDefinitionOrNull(c.bridge)?.namePt ?: c.bridge.code
                parts += "Empresta a $name como Ponte da dupla até o fim da jornada (escolham no deck; a Ponte em uso não troca sozinha)"
            }
            JourneyConsequence.OpenMerchant -> parts += "Abre a loja do mercador"
            is JourneyConsequence.KaelOpeningCharge -> {
                val boss = EnemySkinCatalogue.shortNamePt(openingChargeBoss(definitionOf(adventure)))
                parts += if (c.delta < 0) "$boss começa o combate final com ${-c.delta} de Carga a menos" else "$boss começa o combate final com +${c.delta} de Carga"
            }
            is JourneyConsequence.Combat -> {
                val eraId = definitionOf(adventure).eraIdOf(adventure.journey!!.actIndex)
                parts += "Encontro contra ${enemiesPt(c.enemies, cfg)} · ${fightRewardPt(c.reward, eraPays(adventure), eraId)}" +
                    (if (lendsAfterThisFight(adventure)) " · $POST_FIGHT_LOAN_PREVIEW_PT" else "") + overloadVariantPreviewPt(adventure)
            }
            is JourneyConsequence.BonusReward -> parts += bonusRewardPt(c.kind, eraPays(adventure), definitionOf(adventure).eraIdOf(adventure.journey!!.actIndex))
            is JourneyConsequence.GrantPerk -> {
                val perk = JourneyBalance.perk(c.perk)
                parts += "Ganha a bênção-relíquia ${perk.namePt} (${perk.descriptionFor(bridgeName).removeSuffix(".").replaceFirstChar { it.lowercase() }})"
            }
            is JourneyConsequence.SetPivot -> Unit // the Crônica is not a mechanical consequence: no text
        }
        return parts
    }

    /**
     * B7.8: " · {nome}: {regra}" of the Sobrecarga variant of the act when its scene decision runs the fights with a variant other than the
     * era's (ex.: "Rede instável: Sobrecarga com a Rede em 2, +15% no primeiro Ataque"), so the change shows before the confirmation
     * (GDD §3.1); "" with the era's variant, so the preview is the one of before.
     */
    private fun overloadVariantPreviewPt(adventure: AdventureState): String {
        val j = adventure.journey ?: return ""
        val variant = overloadVariantOfAct(adventure, j.actIndex)
        if (variant == null || variant == EraCatalogue.overloadVariantIdOf(definitionOf(adventure).eraIdOf(j.actIndex))) return ""
        return " · ${OverloadCatalogue.linePt(variant)}"
    }

    /** B7.8: the layout of [option]'s Prova in act [actIndex], from the act's scene decision. */
    private fun provaLayoutOf(adventure: AdventureState, actIndex: Int, option: JourneyOption): String =
        decisionFor(adventure, actIndex, NarratorDecisionKind.SCENE).provaLayouts[option.optionId]
            ?: error("A decisão da cena do ato ${actIndex + 1} não tem layout para a Prova de ${option.optionId}")

    /** O trecho da prévia de uma luta numa era sem pagamento (B4.3: Voltéria em piloto). */
    const val FIGHT_UNPAID_ERA_PT = "sem Diamantes nesta versão"

    /** O desfecho "alinhou" da prévia de uma Prova de selos numa era que paga: abre mão da luta e dos Diamantes da elite. */
    const val SEALS_ALIGNED_PAID_ERA_PT = "Alinhou: sem luta e sem os Diamantes da elite"

    /** O mesmo desfecho numa era sem pagamento (B4.3: Voltéria em piloto): a elite não pagaria nada, então só "sem luta". */
    const val SEALS_ALIGNED_UNPAID_ERA_PT = "Alinhou: sem luta"

    /** O trecho da prévia do bônus do ato numa era sem pagamento (B4.3). */
    const val BONUS_UNPAID_ERA_PT = "bônus do ato sem Diamantes nesta versão"

    /**
     * O trecho da prévia que promete os Diamantes de uma luta ("N Diamantes pela vitória"), com o valor do catálogo. O motor não sabe
     * do perfil: a tela troca exatamente este trecho pelo que vale para quem joga (rota já descoberta não paga de novo). Numa era sem
     * pagamento ([eraPays] false) não há promessa: [FIGHT_UNPAID_ERA_PT].
     */
    fun fightRewardPt(kind: VictoryRewardKind, eraPays: Boolean = true, eraId: String = EraCatalogue.PRESENTE): String =
        if (eraPays) "${CollectionCatalogue.rewardFor(kind, eraId)} Diamantes pela vitória" else FIGHT_UNPAID_ERA_PT

    /** O trecho da prévia que promete o bônus do ato ("+N Diamantes extras ao concluir o ato"); a tela o troca como [fightRewardPt]. */
    fun bonusRewardPt(kind: VictoryRewardKind, eraPays: Boolean = true, eraId: String = EraCatalogue.PRESENTE): String =
        if (eraPays) "+${CollectionCatalogue.rewardFor(kind, eraId)} Diamantes extras ao concluir o ato" else BONUS_UNPAID_ERA_PT

    private fun healAmount(maxHp: Int) = maxHp * JourneyBalance.PARTIAL_HEAL_PCT / 100

    private fun actScene(adventure: AdventureState, j: JourneyState, act: JourneyAct, config: RulesetConfig, bridgeName: String): SceneProposal {
        val cfg = levelConfig(adventure, j, config)
        val opening = openingChargeLinePt(adventure)
        val status = " (Nível ${j.actIndex + 1} · Vida: Rhen ${adventure.rhenHp}/${adventure.rhenMaxHp}, Ilsa ${adventure.ilsaHp}/${adventure.ilsaMaxHp})"
        return SceneProposal(
            sceneId = AdventureNodeId.JOURNEY_SCENE,
            titlePt = act.titlePt,
            narrativeTextPt = act.narrativePt + status + opening,
            options = act.options.filter { it.visibleWith(j.provasEnabled) }.map { o ->
                SceneOptionProposal(
                    optionId = o.optionId,
                    labelPt = o.labelPt,
                    narrativeDescriptionPt = o.narrativeFor(bridgeName),
                    mechanicalConsequencePt = consequencePt(adventure, j, o, cfg, bridgeName),
                    effectId = EFFECT_OPTION
                )
            }
        )
    }

    /** The Prova in progress: no options (the UI drives it with the puzzle commands below and reads [currentPuzzle]). */
    private fun puzzleScene(adventure: AdventureState, j: JourneyState, act: JourneyAct): SceneProposal {
        val kind = j.puzzle?.kind
        val skin = currentProvaSkin(adventure)
        val (title, text) = if (kind != null && skin != null) skin.titlePt to skin.scenePt else when (kind) {
            PuzzleKind.PANTANO -> "Travessia do Pântano" to "A névoa esconde o atalho. Pedra firme, água parada, espinheiros e lama funda: Ilsa congela, Rhen queima. " +
                "Mas o vapor de cada espinheiro derrete o gelo ao lado — queime primeiro, congele depois. Algo reluz sob a lama."
            PuzzleKind.SELOS -> "Selos da Sentinela" to "Três anéis de pedra guardam o portão das ruínas: Brasa, Elo e Gelo. Cada giro arrasta o anel vizinho " +
                "no sentido contrário, e cada rangido ecoa no pátio onde a Sentinela dorme."
            null -> act.titlePt to act.narrativePt
        }
        return SceneProposal(sceneId = AdventureNodeId.JOURNEY_SCENE, titlePt = "$title — ${act.titlePt}", narrativeTextPt = text)
    }

    private fun loanScene(adventure: AdventureState, j: JourneyState, act: JourneyAct): SceneProposal = SceneProposal(
        sceneId = AdventureNodeId.JOURNEY_SCENE,
        titlePt = "Carta emprestada — ${act.titlePt}",
        narrativeTextPt = "Entre os destroços, uma técnica esquecida responde ao chamado do Elo. Escolha uma carta para levar até o fim da jornada: " +
            "ela entra no deck como as desbloqueadas e some depois. Só a loja a torna sua para sempre.",
        options = j.pendingLoanCandidates.map { card ->
            val def = RulesetCatalogue.cardDefinitionOrNull(card)
            val owner = CollectionCatalogue.ownerOf(card)
            SceneOptionProposal(
                optionId = LOAN_PREFIX + card.code,
                labelPt = def?.namePt ?: card.code,
                narrativeDescriptionPt = def?.flavorTextPt ?: "",
                mechanicalConsequencePt = "Empresta ${def?.namePt ?: card.code}${owner?.let { " (${it.displayName})" } ?: ""} até o fim da jornada. ${def?.synergyPt ?: ""}".trim(),
                effectId = EFFECT_LOAN
            )
        }
    )

    /** B5.9: the post-fight loan of the hero of the turn: one option per card (no vote: only that hero's player confirms). */
    private fun postFightLoanScene(adventure: AdventureState, j: JourneyState, act: JourneyAct): SceneProposal {
        val offer = j.pendingPostFightLoans.firstOrNull()
        return SceneProposal(
            sceneId = AdventureNodeId.JOURNEY_SCENE,
            titlePt = "Prêmio da luta — ${act.titlePt}",
            narrativeTextPt = POST_FIGHT_LOAN_PROMPT_PT + (offer?.let { " Vez de ${it.hero.displayName}." } ?: "") +
                " Ela entra no deck como as desbloqueadas e some no fim da jornada; não entra na coleção.",
            options = offer?.candidates.orEmpty().map { card ->
                val def = RulesetCatalogue.cardDefinitionOrNull(card)
                SceneOptionProposal(
                    optionId = POST_LOAN_PREFIX + card.code,
                    labelPt = def?.namePt ?: card.code,
                    narrativeDescriptionPt = def?.flavorTextPt ?: "",
                    mechanicalConsequencePt = "Empresta ${def?.namePt ?: card.code} (${offer!!.hero.displayName}) até o fim da jornada. ${def?.synergyPt ?: ""}".trim(),
                    effectId = EFFECT_POST_FIGHT_LOAN
                )
            }
        )
    }

    private fun deckScene(adventure: AdventureState, j: JourneyState, act: JourneyAct, config: RulesetConfig, extraLoaned: Set<CardAbilityId>): SceneProposal {
        val fight = currentCombat(adventure)
        val cfg = levelConfig(adventure, j, config)
        fun names(h: HeroId) = effectiveDeck(adventure, h, extraLoaned).joinToString(", ") { RulesetCatalogue.cardDefinitionOrNull(it)?.namePt ?: it.code }
        val synergies = synergyLines(adventure, extraLoaned)
        return SceneProposal(
            sceneId = AdventureNodeId.JOURNEY_SCENE,
            titlePt = "Decks — ${fight?.encounterTitlePt ?: act.titlePt}",
            narrativeTextPt = "Antes da luta, confira os decks: 3 habilidades por herói e ${bridgeCopiesPt(adventure, extraLoaned)}. " +
                "Rhen: ${names(HeroId.RHEN)}. Ilsa: ${names(HeroId.ILSA)}." +
                (if (synergies.isNotEmpty()) " Combinações: " + synergies.joinToString(" ") else ""),
            options = listOf(
                SceneOptionProposal(
                    optionId = OPT_DECK_CONFIRM,
                    labelPt = "Confirmar decks e lutar",
                    narrativeDescriptionPt = "Levar estes decks para a luta; repetir a luta usa os mesmos.",
                    mechanicalConsequencePt = fight?.let { "Inicia o combate contra ${enemiesPt(it.enemies, cfg)}." } ?: "Inicia o combate.",
                    effectId = EFFECT_DECK
                )
            )
        )
    }

    /** "as 3 Pontes Flamejantes" (the J.1 text, unchanged) or "as 3 cópias da <Ponte>" for another Ponte da dupla. */
    private fun bridgeCopiesPt(adventure: AdventureState, extraLoaned: Set<CardAbilityId>): String =
        if (effectiveBridge(adventure, extraLoaned) == RulesetCatalogue.defaultBridgeAbility) "as 3 Pontes Flamejantes"
        else "as 3 cópias da ${bridgeNamePt(adventure, extraLoaned)}"

    private fun perkScene(adventure: AdventureState, j: JourneyState, act: JourneyAct, bridgeName: String): SceneProposal {
        val up = j.lastLevelUp
        val levelText = up?.let { "Nível ${it.newLevel}! Rhen +${it.rhenHpGain} de Vida máx. (${adventure.rhenMaxHp}), Ilsa +${it.ilsaHpGain} (${adventure.ilsaMaxHp}); a cura é igual ao ganho. " } ?: ""
        return SceneProposal(
            sceneId = AdventureNodeId.JOURNEY_SCENE,
            titlePt = "Bênção da jornada — ${act.titlePt}",
            narrativeTextPt = levelText + "O Elo se fortalece: a dupla escolhe 1 de ${j.pendingPerkOffer.size} bênçãos, válida até o fim da jornada.",
            options = j.pendingPerkOffer.map { id ->
                val perk = JourneyBalance.perk(id)
                SceneOptionProposal(
                    optionId = PERK_PREFIX + id.code,
                    labelPt = perk.namePt,
                    narrativeDescriptionPt = if (perk.cooperative) "Bênção de dupla: só rende quando os dois cooperam." else "Bênção da jornada.",
                    mechanicalConsequencePt = perk.descriptionFor(bridgeName),
                    effectId = EFFECT_PERK
                )
            }
        )
    }

    // ------------------------------------------------------------------ commands

    /**
     * Applies the confirmed [option] of the current step. [base] already carries the bookkeeping [AdventureEngine.commitChoice] does
     * (choice record, leader alternation, vote reset, command id), so this only changes the journey and what it implies.
     */
    internal fun commit(base: AdventureState, option: SceneOptionProposal, config: RulesetConfig): AdventureState {
        val j = base.journey ?: return base
        return when (j.phase) {
            JourneyPhase.SCENE -> commitActOption(base, j, option.optionId, config)
            JourneyPhase.LOAN_PICK -> {
                val card = j.pendingLoanCandidates.firstOrNull { LOAN_PREFIX + it.code == option.optionId } ?: return base
                val owner = CollectionCatalogue.ownerOf(card) ?: return base
                val j2 = j.copy(
                    pendingLoanCandidates = emptyList(),
                    loaned = j.loaned + (owner to (j.loanedFor(owner) + card).distinct())
                )
                nextStep(base.copy(resumeSummaryTextPt = "Carta emprestada: ${RulesetCatalogue.cardDefinitionOrNull(card)?.namePt ?: card.code}."), j2, config)
            }
            JourneyPhase.MERCHANT -> nextStep(base, j.copy(merchantPending = false), config)
            JourneyPhase.DECK -> startFight(base, config)
            JourneyPhase.PERK_PICK -> commitPerk(base, j, option.optionId)
            // B5.9: AdventureEngine sends this step to commitPostFightLoanOption (no vote, no leader change); never reached.
            JourneyPhase.POST_FIGHT_LOAN_PICK, JourneyPhase.PUZZLE, JourneyPhase.COMBAT, JourneyPhase.FINISHED -> base
        }
    }

    private fun commitActOption(base: AdventureState, j: JourneyState, optionId: String, config: RulesetConfig): AdventureState {
        val option = currentAct(base).options.firstOrNull { it.optionId == optionId && it.visibleWith(j.provasEnabled) } ?: return base
        val jj = j.copy(choices = j.choices + JourneyChoiceRecord(j.actIndex, option.optionId), currentOptionId = option.optionId)
        val prova = provaOf(j, option)
        if (prova != null) {
            // Offline Prova: nothing is applied yet; puzzleFinish applies the branch of the outcome, once.
            val layoutId = provaLayoutOf(base, j.actIndex, option) // B7.8: the layout the act's scene decision recorded
            return base.copy(
                currentNode = AdventureNodeId.JOURNEY_SCENE,
                journey = jj.copy(phase = JourneyPhase.PUZZLE, puzzle = PuzzleRules.start(prova.kind, layoutId, j.actIndex)),
                resumeSummaryTextPt = "${currentAct(base).titlePt}: ${option.labelPt} (prova em andamento)."
            )
        }
        val (a, applied) = applyConsequences(base, jj, option.consequences)
        return nextStep(a.copy(resumeSummaryTextPt = "${currentAct(base).titlePt}: ${option.labelPt}."), applied, config)
    }

    /** Applies the immediate part of [consequences] (fights and bonus rewards are read later from the effective consequences). */
    private fun applyConsequences(base: AdventureState, j: JourneyState, consequences: List<JourneyConsequence>): Pair<AdventureState, JourneyState> {
        var a = base
        var jj = j
        for (c in consequences) when (c) {
            is JourneyConsequence.HpLossPct -> a = a.copy(
                rhenHp = maxOf(1, a.rhenHp - a.rhenMaxHp * c.pct / 100),
                ilsaHp = maxOf(1, a.ilsaHp - a.ilsaMaxHp * c.pct / 100)
            )
            is JourneyConsequence.Heal -> a = if (c.full) a.copy(rhenHp = a.rhenMaxHp, ilsaHp = a.ilsaMaxHp) else a.copy(
                rhenHp = minOf(a.rhenMaxHp, maxOf(0, a.rhenHp) + healAmount(a.rhenMaxHp)),
                ilsaHp = minOf(a.ilsaMaxHp, maxOf(0, a.ilsaHp) + healAmount(a.ilsaMaxHp))
            )
            JourneyConsequence.BridgeBonus -> jj = jj.copy(restBridgeBonus = maxOf(jj.restBridgeBonus, JourneyBalance.REST_BRIDGE_BONUS_FIXED))
            is JourneyConsequence.LoanBridge -> {
                val unlocked = jj.owned.values.any { c.bridge in it }
                if (!unlocked && c.bridge !in jj.loanedBridges) jj = jj.copy(loanedBridges = jj.loanedBridges + c.bridge)
            }
            JourneyConsequence.OpenMerchant -> jj = jj.copy(merchantPending = true)
            is JourneyConsequence.KaelOpeningCharge -> jj = jj.copy(kaelChargeDelta = jj.kaelChargeDelta + c.delta)
            is JourneyConsequence.LoanChoice -> {
                val owned = jj.owned
                val open = c.candidates.filter { card ->
                    val owner = CollectionCatalogue.ownerOf(card)
                    owner != null && card !in (owned[owner] ?: emptySet()) && card !in jj.loanedFor(owner)
                }
                jj = jj.copy(pendingLoanCandidates = open)
            }
            is JourneyConsequence.GrantPerk -> if (c.perk !in jj.perks) jj = jj.copy(perks = jj.perks + c.perk)
            // SetPivot is the Crônica's (ChronicleRules reads it from the content): the journey state never changes with it.
            is JourneyConsequence.Combat, is JourneyConsequence.BonusReward, is JourneyConsequence.SetPivot -> Unit
        }
        return a to jj
    }

    /** What follows an option or a sub-step, in this order: loan, merchant, deck + fight (if the option has one), end of the act. */
    private fun nextStep(a: AdventureState, j: JourneyState, config: RulesetConfig): AdventureState {
        val option = currentAct(a).options.firstOrNull { it.optionId == j.currentOptionId }
        return when {
            j.pendingLoanCandidates.isNotEmpty() -> a.copy(currentNode = AdventureNodeId.JOURNEY_SCENE, journey = j.copy(phase = JourneyPhase.LOAN_PICK))
            j.merchantPending -> a.copy(currentNode = AdventureNodeId.JOURNEY_SCENE, journey = j.copy(phase = JourneyPhase.MERCHANT))
            combatOf(j, option) != null -> {
                // Deck pending: both decks pre-filled with the last valid ones (or the base three).
                val staged = a.copy(journey = j)
                val decks = HeroId.entries.associateWith { effectiveDeck(staged, it) }
                a.copy(currentNode = AdventureNodeId.JOURNEY_SCENE, journey = j.copy(phase = JourneyPhase.DECK, decks = decks))
            }
            else -> finishAct(a, j, config)
        }
    }

    /** B7.10: the seed of the act's fight, from the journey's seed and the slot of the act's scene decision ([NarratorSeeds]). */
    private fun combatSeedFor(adventureSeed: Long, decision: NarratorDecisionRecord): Long = NarratorSeeds.combatSeed(adventureSeed, decision)

    fun victoryId(adventure: AdventureState, actIndex: Int, key: String): String =
        "journey:${adventure.adventureId}:${adventure.seed}:act${actIndex + 1}:$key"

    private fun buildCombat(
        a: AdventureState,
        config: RulesetConfig,
        attemptNumber: Int,
        fullHp: Boolean,
        retry: Boolean,
        extraLoaned: Set<CardAbilityId> = emptySet()
    ): CombatState {
        val j = a.journey!!
        val option = currentOption(a) ?: error("Jornada sem opção escolhida")
        val fight = combatOf(j, option) ?: error("A opção ${option.optionId} não tem luta")
        // Offline journeys (the ones with Provas) announce trigger blessings; remote rooms keep the 0.3.0 event set.
        // The era of the act brings its rule (Sobrecarga) by the same path as the level and the blessings; the variant is the one the act's
        // scene decision recorded (B7.8), and the seed comes from the journey and that decision's slot (B7.10), never from the provider.
        val decision = decisionFor(a, j.actIndex, NarratorDecisionKind.SCENE)
        val eraId = definitionOf(a).eraIdOf(j.actIndex)
        val mods = JourneyBalance.modifiersFor(j.actIndex + 1, j.perks, a.rhenMaxHp, a.ilsaMaxHp, j.lastStandSpent, eraId, decision.modifierId)
            .copy(announcePerks = j.provasEnabled)
        val baseCfg = JourneyBalance.deriveConfig(config, mods)
        val riftSpec = RiftEscalationCatalogue.specOf(j.riftLevel)
        val cfg = if (j.riftLevel > 0) {
            baseCfg.copy(
                ecoLoboMaxHp = RiftEscalationCatalogue.scaleEnemyHp(baseCfg.ecoLoboMaxHp, j.riftLevel),
                sentinelaMaxHp = RiftEscalationCatalogue.scaleEnemyHp(baseCfg.sentinelaMaxHp, j.riftLevel),
                ancestralMaxHp = RiftEscalationCatalogue.scaleEnemyHp(baseCfg.ancestralMaxHp, j.riftLevel),
                kaelMaxHp = RiftEscalationCatalogue.scaleEnemyHp(baseCfg.kaelMaxHp, j.riftLevel),
                kaelPhase2ThresholdHp = RiftEscalationCatalogue.scaleEnemyHp(baseCfg.kaelPhase2ThresholdHp, j.riftLevel),
                furiaStartTurn = riftSpec.furyStartTurnOverride ?: baseCfg.furiaStartTurn
            )
        } else {
            baseCfg
        }
        val deck = DeckSelection(HeroId.entries.associateWith { effectiveDeck(a, it, extraLoaned) }, bridgeAbility = effectiveBridge(a, extraLoaned))
        val nodeSeed = combatSeedFor(a.seed, decision)
        val seed = if (retry && cfg.retryVariesSeed) AdventureEngine.retrySeedFor(nodeSeed, attemptNumber) else nodeSeed
        val bossCharge = if (fight.enemies.any { takesOpeningCharge(it) }) {
            (kaelOpeningCharge(j) + riftSpec.bossOpeningChargeBonus).coerceIn(0, 3)
        } else 0
        val effectiveRhenMax = RiftEscalationCatalogue.applyScarPenalty(a.rhenMaxHp, j.scarStacks, j.riftLevel)
        val effectiveIlsaMax = RiftEscalationCatalogue.applyScarPenalty(a.ilsaMaxHp, j.scarStacks, j.riftLevel)
        var combat = GameEngine.setupCombat(
            combatId = "combat_${a.adventureId}_j${j.actIndex + 1}_${fight.combatKey}",
            attemptId = "attempt_$attemptNumber",
            seed = seed,
            enemiesToSpawn = fight.enemies,
            rhenStartHp = (if (fullHp) effectiveRhenMax else a.rhenHp).coerceAtMost(effectiveRhenMax),
            ilsaStartHp = (if (fullHp) effectiveIlsaMax else a.ilsaHp).coerceAtMost(effectiveIlsaMax),
            bridgeBonusDamageFixed = JourneyBalance.bridgeBonusFixed(j.restBridgeBonus, j.perks),
            bossOpeningCharge = bossCharge,
            heroOpeningSparks = JourneyBalance.startSparks(j.perks),
            config = cfg,
            deck = deck
        ).copy(modifiers = mods)
        val guard = JourneyBalance.startGuard(j.perks)
        // Escudo do Alvorecer: through the central Guarda gain, without an event (it never emitted one; the fight starts at Rede 0).
        if (guard > 0) for (h in HeroId.entries) if (!combat.hero(h).isFallen) {
            combat = HeroGuardRules.grantGuard(combat, h, guard, JourneyBalance.perk(JourneyPerkId.GUARDA_INICIAL).namePt, eventsOut = null, config = cfg)
        }
        return combat
    }

    private fun startFight(a: AdventureState, config: RulesetConfig, extraLoaned: Set<CardAbilityId> = emptySet()): AdventureState {
        val j = a.journey!!
        val decks = HeroId.entries.associateWith { effectiveDeck(a, it, extraLoaned) }
        val staged = a.copy(journey = j.copy(decks = decks, bridgeAbility = effectiveBridge(a, extraLoaned)))
        val combat = buildCombat(staged, config, a.attemptCounter, fullHp = false, retry = false, extraLoaned = extraLoaned)
        val fight = currentCombat(staged)!!
        return staged.copy(
            currentNode = AdventureNodeId.JOURNEY_COMBAT,
            activeCombat = combat,
            journey = staged.journey!!.copy(phase = JourneyPhase.COMBAT),
            resumeSummaryTextPt = "Combate em andamento: ${fight.encounterTitlePt}."
        )
    }

    private fun appendRewards(j: JourneyState, events: List<JourneyRewardEvent>): JourneyState {
        val known = j.rewardEvents.map { it.victoryId }.toSet()
        val fresh = events.filter { it.victoryId !in known }.distinctBy { it.victoryId }
        return if (fresh.isEmpty()) j else j.copy(rewardEvents = j.rewardEvents + fresh)
    }

    /** End of the act: bonus rewards, then either the end of the journey or the level up with its blessing offer. */
    private fun finishAct(a: AdventureState, j: JourneyState, config: RulesetConfig): AdventureState {
        val option = currentAct(a).options.firstOrNull { it.optionId == j.currentOptionId }
        val bonus = option?.let { effectiveConsequences(j, it) }.orEmpty().filterIsInstance<JourneyConsequence.BonusReward>()
            .map { JourneyRewardEvent(victoryId(a, j.actIndex, "bonus_${it.rewardKey}"), it.kind) }
        var jj = appendRewards(j, bonus)
        if (isLastAct(a.copy(journey = jj))) {
            jj = appendRewards(jj, listOf(JourneyRewardEvent("journey:${a.adventureId}:${a.seed}:complete", VictoryRewardKind.JOURNEY_COMPLETE)))
            return a.copy(
                currentNode = AdventureNodeId.JOURNEY_END,
                activeCombat = null,
                journey = jj.copy(phase = JourneyPhase.FINISHED, merchantPending = false, pendingLoanCandidates = emptyList(), pendingPostFightLoans = emptyList()),
                resumeSummaryTextPt = "Jornada concluída."
            )
        }
        val newLevel = j.actIndex + 2
        val rhenMax = a.rhenMaxHp + JourneyBalance.RHEN_HP_PER_LEVEL
        val ilsaMax = a.ilsaMaxHp + JourneyBalance.ILSA_HP_PER_LEVEL
        val leveled = a.copy(
            rhenMaxHp = rhenMax,
            ilsaMaxHp = ilsaMax,
            rhenHp = minOf(rhenMax, maxOf(0, a.rhenHp) + JourneyBalance.RHEN_HP_PER_LEVEL),
            ilsaHp = minOf(ilsaMax, maxOf(0, a.ilsaHp) + JourneyBalance.ILSA_HP_PER_LEVEL),
            activeCombat = null
        )
        val levelUp = LevelUpRecord(newLevel, JourneyBalance.RHEN_HP_PER_LEVEL, JourneyBalance.ILSA_HP_PER_LEVEL)
        val withLevel = jj.copy(level = newLevel, lastLevelUp = levelUp, merchantPending = false, pendingLoanCandidates = emptyList(), pendingPostFightLoans = emptyList())
        // No blessing left to offer: no decision, and the next act starts (as before).
        if (NarratorTurn.offerablePerks().none { it !in withLevel.perks }) return advanceToNextAct(leveled, withLevel)
        // Etapa 7 (B7.2): the offer is the Narrador's decision, recorded in this transition; the step copies it from the record.
        val decided = NarratorTurn.decide(leveled.copy(journey = withLevel), NarratorDecisionKind.PERK_OFFER)
        val rawOffer = decisionFor(decided, j.actIndex, NarratorDecisionKind.PERK_OFFER).perkOffer
        val riftSpec = RiftEscalationCatalogue.specOf(withLevel.riftLevel)
        val offer = if (riftSpec.retryReducesPerkOffer && withLevel.retriesUsedInRun > 0 && rawOffer.size > 2) {
            rawOffer.take(2)
        } else rawOffer
        if (offer.isEmpty()) return advanceToNextAct(decided, decided.journey!!)
        return decided.copy(
            currentNode = AdventureNodeId.JOURNEY_SCENE,
            journey = decided.journey!!.copy(phase = JourneyPhase.PERK_PICK, pendingPerkOffer = offer),
            resumeSummaryTextPt = "Nível $newLevel alcançado. Escolha uma bênção."
        )
    }

    private fun commitPerk(base: AdventureState, j: JourneyState, optionId: String): AdventureState {
        val id = j.pendingPerkOffer.firstOrNull { PERK_PREFIX + it.code == optionId } ?: return base
        var a = base
        if (id == JourneyPerkId.VIDA_MAXIMA) {
            val gain = JourneyBalance.PERK_MAX_HP
            a = a.copy(
                rhenMaxHp = a.rhenMaxHp + gain, ilsaMaxHp = a.ilsaMaxHp + gain,
                rhenHp = minOf(a.rhenMaxHp + gain, maxOf(0, a.rhenHp) + gain),
                ilsaHp = minOf(a.ilsaMaxHp + gain, maxOf(0, a.ilsaHp) + gain)
            )
        }
        return advanceToNextAct(a, j.copy(perks = j.perks + id, pendingPerkOffer = emptyList()))
    }

    private fun advanceToNextAct(a: AdventureState, j: JourneyState): AdventureState {
        val next = j.actIndex + 1
        val def = definitionOf(a)
        val entered = a.copy(
            currentNode = AdventureNodeId.JOURNEY_SCENE,
            journey = j.copy(actIndex = next, level = next + 1, phase = JourneyPhase.SCENE, currentOptionId = null, pendingPerkOffer = emptyList(), puzzle = null),
            resumeSummaryTextPt = "Próximo ato: ${def.act(next).titlePt}."
        )
        // Etapa 7 (B7.2): the scene of the act is decided and recorded in the same transition that enters it.
        return NarratorTurn.decide(entered, NarratorDecisionKind.SCENE)
    }

    // ------------------------------------------------------------------ provas (0.5.0)

    /**
     * Snapshot of the current Prova for the UI (null outside the PUZZLE step of a journey with Provas; still available, with the
     * outcome, until the next act starts). [hintSpeaker]: who voices the partner hint (default: the bot's hero in solo, the hero whose
     * power the move uses in the local duo). [withHint] false skips the solver.
     */
    fun currentPuzzle(adventure: AdventureState, hintSpeaker: HeroId? = defaultHintSpeaker(adventure), withHint: Boolean = true): PuzzleSnapshot? {
        val j = adventure.journey ?: return null
        val p = j.puzzle?.takeIf { it.actIndex == j.actIndex } ?: return null
        return PuzzleSnapshot.of(p, hintSpeaker, withHint, currentProvaSkin(adventure))
    }

    /** The skin of the Prova of the option picked in this act ([JourneyProva.skin]), or null (the Presente's texts). */
    private fun currentProvaSkin(adventure: AdventureState): ProvaSkin? = currentOption(adventure)?.prova?.skin

    fun defaultHintSpeaker(adventure: AdventureState): HeroId? =
        if (adventure.mode == GameMode.SOLO_BOT) adventure.humanHero.partner() else null

    private fun withPuzzle(adventure: AdventureState, commandId: String?, change: (PuzzleState) -> PuzzleState): AdventureState {
        val j = adventure.journey ?: return adventure
        if (j.phase != JourneyPhase.PUZZLE) return adventure
        if (commandId != null && commandId in adventure.confirmedCommandIds) return adventure
        val p = j.puzzle ?: return adventure
        if (p.outcome != null) return adventure
        val next = change(p)
        if (next == p) return adventure
        return adventure.copy(
            journey = j.copy(puzzle = next),
            confirmedCommandIds = if (commandId != null) adventure.confirmedCommandIds + commandId else adventure.confirmedCommandIds
        )
    }

    /** Plays [move] (freeze / burn / rotate). Illegal moves (no charge, wrong cell, no turns left) leave the state unchanged. Idempotent by [commandId]. */
    fun puzzleMove(adventure: AdventureState, move: PuzzleMove, commandId: String? = null): AdventureState =
        withPuzzle(adventure, commandId) { PuzzleRules.apply(it, move) }

    /** Undoes the last step (swamp only; the seals have no undo). Idempotent by [commandId]. */
    fun puzzleUndo(adventure: AdventureState, commandId: String? = null): AdventureState =
        withPuzzle(adventure, commandId) { PuzzleRules.undo(it) }

    /** Back to the layout's start (swamp only). Idempotent by [commandId]. */
    fun puzzleReset(adventure: AdventureState, commandId: String? = null): AdventureState =
        withPuzzle(adventure, commandId) { PuzzleRules.reset(it) }

    /**
     * Ends the Prova and applies its outcome exactly once: [giveUp] false finishes successfully when possible (swamp: a path exists,
     * the relic counts if connected; seals: aligned, or out of turns -> the Sentinela wakes up); [giveUp] true takes the failure
     * branch (swamp: the 0.3.0 Vida loss; seals: the elite fight). Then the act goes on as usual (loan, fight, level up). Calling it
     * again, or when nothing can be finished yet, returns the state unchanged.
     */
    fun puzzleFinish(
        adventure: AdventureState,
        giveUp: Boolean,
        commandId: String? = null,
        config: RulesetConfig = RulesetCatalogue.configFor(adventure)
    ): AdventureState {
        val j = adventure.journey ?: return adventure
        if (j.phase != JourneyPhase.PUZZLE) return adventure
        if (commandId != null && commandId in adventure.confirmedCommandIds) return adventure
        val p = j.puzzle ?: return adventure
        if (p.outcome != null) return adventure
        val option = currentOption(adventure) ?: return adventure
        val prova = provaOf(j, option) ?: return adventure
        val outcome = PuzzleRules.outcomeFor(p, giveUp) ?: return adventure
        val finished = j.copy(
            puzzle = p.copy(outcome = outcome),
            provaResults = j.provaResults + ProvaResultRecord(j.actIndex, p.kind, p.layoutId, outcome, p.moves.size)
        )
        val stamped = adventure.copy(
            confirmedCommandIds = if (commandId != null) adventure.confirmedCommandIds + commandId else adventure.confirmedCommandIds
        )
        val (a, applied) = applyConsequences(stamped, finished, prova.consequencesFor(outcome))
        val summary = prova.skin?.outcomeSummaryPt?.get(outcome) ?: when (outcome) {
            PuzzleOutcome.CROSSED -> "Pântano atravessado sem perder Vida."
            PuzzleOutcome.CROSSED_WITH_RELIC -> "Pântano atravessado com a relíquia: Luz-fátua."
            PuzzleOutcome.GAVE_UP -> "A dupla atravessou o pântano no fôlego."
            PuzzleOutcome.SEALS_ALIGNED -> "Selos alinhados: o portão cedeu sem luta."
            PuzzleOutcome.SENTINEL_AWAKENED -> "Os selos rangeram demais: a Sentinela Ancestral desperta."
        }
        return nextStep(a.copy(resumeSummaryTextPt = summary), applied, config)
    }

    // ------------------------------------------------------------------ fights

    /** Win of the journey's fight: recovers Fallen heroes, queues the Diamantes (once per victory id) and ends the act. Idempotent by [commitId]. */
    fun confirmVictory(
        adventure: AdventureState,
        commitId: String,
        config: RulesetConfig,
        /** 0.6.0 Etapa 8 (B8.9): the policy of the solo bot's post-fight loan pick; bridge-7 by default (every caller of before). */
        botPolicy: BotPolicyId = BotPolicyId.BRIDGE_7
    ): AdventureState {
        if (commitId in adventure.confirmedCommandIds) return adventure
        val j = adventure.journey ?: return adventure
        val combat = adventure.activeCombat ?: return adventure
        if (combat.phase != CombatPhase.VICTORY || j.phase != JourneyPhase.COMBAT) return adventure
        val fight = currentCombat(adventure) ?: return adventure

        val trackMeta = j.metaRewardsEnabled || j.riftLevel > 0
        val riftSpec = RiftEscalationCatalogue.specOf(j.riftLevel)
        val recoveredRhen = if (combat.rhen.hp <= 0) {
            riftSpec.fallenRecoveryPctOverride ?: (adventure.rhenMaxHp * config.fallenPostVictoryRecoveryPct / 100)
        } else combat.rhen.hp
        val recoveredIlsa = if (combat.ilsa.hp <= 0) {
            riftSpec.fallenRecoveryPctOverride ?: (adventure.ilsaMaxHp * config.fallenPostVictoryRecoveryPct / 100)
        } else combat.ilsa.hp
        val summary = CombatResultSummary(
            combatId = combat.combatId,
            attemptId = combat.attemptId,
            nodeId = AdventureNodeId.JOURNEY_COMBAT,
            victory = true,
            turnsTaken = combat.turnNumber,
            rhenEndHp = recoveredRhen,
            ilsaEndHp = recoveredIlsa
        )
        val a = adventure.copy(
            rhenHp = recoveredRhen,
            ilsaHp = recoveredIlsa,
            duoVoteState = DuoNarrativeVoteState(currentVoter = adventure.narrativeLeader),
            combatSummaries = adventure.combatSummaries + summary,
            activeCombat = null,
            confirmedCommandIds = adventure.confirmedCommandIds + commitId
        )
        // Luz-fátua is once per journey: a confirmed victory in which it saved someone spends it (a retried defeat is discarded, see retry).
        val spent = j.lastStandSpent || combat.perkTriggers.lastStandUsed
        val jUpdated = if (trackMeta) {
            val fallenCount = (if (combat.rhen.hp <= 0) 1 else 0) + (if (combat.ilsa.hp <= 0) 1 else 0)
            val maxHpSum = (adventure.rhenMaxHp + adventure.ilsaMaxHp).coerceAtLeast(1)
            val hpPctRemaining = ((recoveredRhen + recoveredIlsa) * 100 / maxHpSum).coerceIn(0, 100)
            val isBoss = fight.reward == VictoryRewardKind.BOSS
            val isElite = fight.reward == VictoryRewardKind.ELITE
            val gradeResult = CombatGradeCalculator.evaluate(
                turnsTaken = combat.turnNumber,
                targetTurns = CombatGradeCalculator.defaultTargetTurns(isElite = isElite, isBoss = isBoss),
                heroHpPctRemaining = hpPctRemaining,
                fallenCount = fallenCount,
                retriesUsedInFight = j.retriesUsedInCurrentFight,
                resonanceCount = if (combat.resonanceTriggeredThisCombat) 1 else 0,
                duoBreakCount = combat.duoBreak.brokenEnemyIds.size,
                isElite = isElite,
                isBoss = isBoss,
                eloStreak = j.eloStreak,
                riftLevel = j.riftLevel
            )
            // Pote da Jornada: 50% das Cinzas dos Atos 1–2 ficam retidas até fechar o Ato 5 (anti-farm).
            val holdInPot = if (j.actIndex <= 1) gradeResult.totalEmbers / 2 else 0
            val nextStreak = if (j.retriesUsedInCurrentFight == 0) j.eloStreak + 1 else 0
            j.copy(
                lastStandSpent = spent,
                eloStreak = nextStreak,
                retriesUsedInCurrentFight = 0,
                emberPot = j.emberPot + holdInPot,
                lastCombatGrade = gradeResult.grade,
                lastCombatEmbersEarned = gradeResult.totalEmbers - holdInPot
            )
        } else if (spent != j.lastStandSpent) {
            j.copy(lastStandSpent = true)
        } else {
            j
        }
        val jj = appendRewards(jUpdated,
            listOf(JourneyRewardEvent(victoryId(adventure, j.actIndex, fight.combatKey), fight.reward)))
        // B5.9 (D6): a won fight that is not the last, in an era that lends, offers each hero a card of the era before the act ends.
        if (lendsAfterThisFight(a.copy(journey = jj))) {
            val offers = postFightOffersFor(a, jj, config)
            if (offers.isNotEmpty()) return advancePostFightLoans(a, jj.copy(pendingPostFightLoans = offers), config, botPolicy)
        }
        return finishAct(a, jj, config)
    }

    // ------------------------------------------------------------------ post-fight loan (B5.9, D6)

    /** True when the fight of the current act lends a card after the victory: an era with [EraCatalogue.lendsAfterFights], not the last act. */
    private fun lendsAfterThisFight(adventure: AdventureState): Boolean {
        val j = adventure.journey ?: return false
        return EraCatalogue.lendsAfterFights(definitionOf(adventure).eraIdOf(j.actIndex)) && !isLastAct(adventure)
    }

    /**
     * The offers of the won fight of the current act, Rhen first, then Ilsa ([JourneyBalance.offerPostFightLoans]): a Caído hero is offered
     * too; a hero with nothing left (all owned or loaned, or the ruleset does not list them) gets no entry.
     */
    private fun postFightOffersFor(a: AdventureState, j: JourneyState, config: RulesetConfig): List<PostFightLoanOffer> {
        val eraId = definitionOf(a).eraIdOf(j.actIndex)
        return listOf(HeroId.RHEN, HeroId.ILSA).mapNotNull { h ->
            val outOfRuleset = JourneyBalance.postFightLoanPool(h, eraId).filter { it !in config.journeyAbilities }
            val excluded = (j.owned[h] ?: emptySet()) + j.loanedFor(h) + outOfRuleset
            JourneyBalance.offerPostFightLoans(a.seed, j.actIndex, h, excluded, eraId).takeIf { it.isNotEmpty() }?.let { PostFightLoanOffer(h, it) }
        }
    }

    /**
     * Lends [card] to [hero] until the end of the journey (never the collection). [intoDeck] (the bot's hero in solo): the card also takes
     * the deck slot of its [br.com.ressonancia.core.content.CardDefinition.alternativeTo] (the base card itself, or an earlier card that
     * took that slot), so the bot plays it; a deck that would not be valid stays as it was.
     */
    private fun lend(j: JourneyState, hero: HeroId, card: CardAbilityId, intoDeck: Boolean, config: RulesetConfig): JourneyState {
        val withLoan = j.copy(loaned = j.loaned + (hero to (j.loanedFor(hero) + card).distinct()))
        if (!intoDeck) return withLoan
        val alt = RulesetCatalogue.cardDefinition(card, config).alternativeTo ?: return withLoan
        val deck = withLoan.decks[hero] ?: CollectionCatalogue.baseAbilities(hero, config)
        if (card in deck) return withLoan
        val slot = deck.indexOfFirst { it == alt || RulesetCatalogue.cardDefinition(it, config).alternativeTo == alt }
        if (slot < 0) return withLoan
        val next = deck.toMutableList().also { it[slot] = card }
        return if (validate(withLoan, hero, next, config).isEmpty()) withLoan.copy(decks = withLoan.decks + (hero to next)) else withLoan
    }

    /**
     * Opens the next pick of [j]'s pending post-fight loans, or ends the act when none is left. In solo the bot's hero picks at once
     * ([JourneyBalance.botPostFightLoanPick]) and the card goes into its deck ([lend]); the human hero's pick waits in
     * [JourneyPhase.POST_FIGHT_LOAN_PICK], with the local duo's voter set to that hero.
     */
    private fun advancePostFightLoans(a: AdventureState, j: JourneyState, config: RulesetConfig, botPolicy: BotPolicyId): AdventureState {
        var jj = j
        var botLine = ""
        while (true) {
            val head = jj.pendingPostFightLoans.firstOrNull()
                ?: return finishAct(a.copy(duoVoteState = DuoNarrativeVoteState(currentVoter = a.narrativeLeader)), jj, config)
            if (a.mode == GameMode.SOLO_BOT && head.hero != a.humanHero) {
                val card = JourneyBalance.botPostFightLoanPick(
                    head.hero, head.candidates, botPolicy, jj.decks[head.hero] ?: CollectionCatalogue.baseAbilities(head.hero, config), jj.loanedFor(head.hero).size, config
                ) ?: head.candidates.first()
                jj = lend(jj, head.hero, card, intoDeck = true, config = config).copy(pendingPostFightLoans = jj.pendingPostFightLoans.drop(1))
                botLine = "${head.hero.displayName} levou ${RulesetCatalogue.cardDefinitionOrNull(card)?.namePt ?: card.code}. "
                continue
            }
            return a.copy(
                currentNode = AdventureNodeId.JOURNEY_SCENE,
                duoVoteState = DuoNarrativeVoteState(currentVoter = head.hero),
                journey = jj.copy(phase = JourneyPhase.POST_FIGHT_LOAN_PICK),
                resumeSummaryTextPt = "${botLine}Prêmio da luta: ${head.hero.displayName} escolhe uma técnica de Voltéria."
            )
        }
    }

    /**
     * B5.9: [hero] borrows [card] from its post-fight offer (step POST_FIGHT_LOAN_PICK, [hero] must be the hero of the turn and [card] one
     * of its candidates), until the end of the journey; then the next hero picks, or the act ends. No vote and no change of the narrative
     * leader. Anything else leaves the state unchanged. Idempotent by [commandId]; replaying a pick already made changes nothing (the turn
     * has moved on).
     */
    fun commitPostFightLoan(
        adventure: AdventureState,
        hero: HeroId,
        card: CardAbilityId,
        commandId: String,
        config: RulesetConfig = RulesetCatalogue.configFor(adventure),
        botPolicy: BotPolicyId = BotPolicyId.BRIDGE_7
    ): AdventureState {
        if (commandId in adventure.confirmedCommandIds) return adventure
        val j = adventure.journey ?: return adventure
        if (j.phase != JourneyPhase.POST_FIGHT_LOAN_PICK) return adventure
        val head = j.pendingPostFightLoans.firstOrNull() ?: return adventure
        if (head.hero != hero || card !in head.candidates) return adventure
        val j2 = lend(j, hero, card, intoDeck = false, config = config).copy(pendingPostFightLoans = j.pendingPostFightLoans.drop(1))
        val stamped = adventure.copy(
            confirmedCommandIds = adventure.confirmedCommandIds + commandId,
            resumeSummaryTextPt = "Prêmio da luta: ${RulesetCatalogue.cardDefinitionOrNull(card)?.namePt ?: card.code} emprestada a ${hero.displayName}."
        )
        return advancePostFightLoans(stamped, j2, config, botPolicy)
    }

    /** [commitPostFightLoan] for the hero of the turn by option id (`postloan_{code}`): the path of [AdventureEngine.commitChoice]. */
    fun commitPostFightLoanOption(
        adventure: AdventureState,
        optionId: String,
        commandId: String,
        config: RulesetConfig = RulesetCatalogue.configFor(adventure),
        botPolicy: BotPolicyId = BotPolicyId.BRIDGE_7
    ): AdventureState {
        val offer = postFightLoanOffer(adventure) ?: return adventure
        val card = offer.candidates.firstOrNull { POST_LOAN_PREFIX + it.code == optionId } ?: return adventure
        return commitPostFightLoan(adventure, offer.hero, card, commandId, config, botPolicy)
    }

    /**
     * "Repetir com Vida cheia": a new attempt of the same fight with the same decks, full Vida and (J.1) a derived seed. Rewards are not
     * touched. The discarded attempt does not spend Luz-fátua: only a confirmed victory commits it ([confirmVictory]).
     */
    fun retry(
        adventure: AdventureState,
        commandId: String,
        config: RulesetConfig,
        extraLoaned: Set<CardAbilityId> = emptySet()
    ): AdventureState {
        if (commandId in adventure.confirmedCommandIds) return adventure
        val j = adventure.journey ?: return adventure
        val prev = adventure.activeCombat ?: return adventure
        if (j.phase != JourneyPhase.COMBAT) return adventure
        val trackMeta = j.metaRewardsEnabled || j.riftLevel > 0
        val riftSpec = RiftEscalationCatalogue.specOf(j.riftLevel)
        if (riftSpec.retriesAllowed != null && j.retriesUsedInRun >= riftSpec.retriesAllowed) return adventure
        val defeated = if (prev.phase == CombatPhase.DEFEAT) CombatResultSummary(
            combatId = prev.combatId,
            attemptId = prev.attemptId,
            nodeId = AdventureNodeId.JOURNEY_COMBAT,
            victory = false,
            turnsTaken = prev.turnNumber,
            rhenEndHp = prev.rhen.hp,
            ilsaEndHp = prev.ilsa.hp
        ) else null
        val next = adventure.attemptCounter + 1
        val nextScars = if (trackMeta && riftSpec.retryScarHpPenaltyPct > 0) j.scarStacks + 1 else j.scarStacks
        val jAfterRetry = if (trackMeta) j.copy(
            eloStreak = 0,
            retriesUsedInRun = j.retriesUsedInRun + 1,
            retriesUsedInCurrentFight = j.retriesUsedInCurrentFight + 1,
            scarStacks = nextScars
        ) else j
        val effRhenMax = RiftEscalationCatalogue.applyScarPenalty(adventure.rhenMaxHp, nextScars, j.riftLevel)
        val effIlsaMax = RiftEscalationCatalogue.applyScarPenalty(adventure.ilsaMaxHp, nextScars, j.riftLevel)
        val staged = if (trackMeta) adventure.copy(rhenHp = effRhenMax, ilsaHp = effIlsaMax, journey = jAfterRetry)
        else adventure.copy(rhenHp = adventure.rhenMaxHp, ilsaHp = adventure.ilsaMaxHp)
        val combat = buildCombat(staged, config, next, fullHp = true, retry = true, extraLoaned = extraLoaned)
        val fightTitle = currentCombat(adventure)?.encounterTitlePt
        val retryNote = when {
            !trackMeta -> ""
            nextScars > j.scarStacks -> " · Cicatriz −${riftSpec.retryScarHpPenaltyPct}% HP máx."
            else -> " · Chama do Elo apagada"
        }
        val retrySummaryPt = if (fightTitle != null) {
            "Combate em andamento: $fightTitle (tentativa $next$retryNote)."
        } else {
            "Combate em andamento (tentativa $next$retryNote)."
        }
        return staged.copy(
            attemptCounter = next,
            combatSummaries = if (defeated != null) adventure.combatSummaries + defeated else adventure.combatSummaries,
            activeCombat = combat,
            confirmedCommandIds = adventure.confirmedCommandIds + commandId,
            resumeSummaryTextPt = retrySummaryPt
        )
    }
}

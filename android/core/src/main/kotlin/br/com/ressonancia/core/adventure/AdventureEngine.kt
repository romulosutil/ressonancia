package br.com.ressonancia.core.adventure

import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.DeterministicRng
import br.com.ressonancia.core.rules.GameEngine

interface AdventureDirector {
    fun propose(adventure: AdventureState): SceneProposal
}

object PreparedAdventureDirector : AdventureDirector {
    private val validEffects = setOf(
        "EFFECT_ROTA_VILA",
        "EFFECT_ROTA_RASTROS",
        "EFFECT_FOGUEIRA_DESCANSAR",
        "EFFECT_FOGUEIRA_PONTE",
        "EFFECT_INICIAR_KAEL"
    )

    override fun propose(adventure: AdventureState): SceneProposal = propose(adventure, RulesetCatalogue.configFor(adventure))

    /** Mechanical texts come from the adventure state and the central catalogue, never from fixed numbers. */
    fun propose(adventure: AdventureState, config: RulesetConfig, extraLoaned: Set<CardAbilityId> = emptySet()): SceneProposal {
        if (adventure.journey != null) return JourneyDirector.propose(adventure, config, extraLoaned)
        // The classic arc always plays the base Ponte (no deck screen); its name comes from the catalogue, not from the text.
        val bridgeName = RulesetCatalogue.cardDefinition(RulesetCatalogue.defaultBridgeAbility, config).namePt
        return when (adventure.currentNode) {
            AdventureNodeId.TAVERNA_DO_ELO -> SceneProposal(
                sceneId = AdventureNodeId.TAVERNA_DO_ELO,
                titlePt = "Taverna do Elo — O Chamado das Cinzas",
                narrativeTextPt = "O Sino do Alvorecer rachou no alto da serra, e cinzas frias sopram até a entrada da Taverna do Elo. " +
                    "Rhen ajusta o aço quente da forja enquanto Ilsa observa os fios de luz que ligam suas Faíscas. " +
                    "Dois sinais urgentes chegam ao mesmo tempo: uivos de Ecos cercam as casas da vila, enquanto rastros pesados de armadura seguem para a encosta do Portão de Cinzas.",
                isPreparedScene = true,
                options = listOf(
                    SceneOptionProposal(
                        optionId = "opt_rota_vila",
                        labelPt = "Proteger a vila",
                        narrativeDescriptionPt = "Acudir os moradores imediatamente e conter a matilha antes que alcance as oficinas.",
                        mechanicalConsequencePt = "Define rota=vila · Encontro contra 2 Eco-Lobos (${config.ecoLoboMaxHp} de Vida cada).",
                        effectId = "EFFECT_ROTA_VILA"
                    ),
                    SceneOptionProposal(
                        optionId = "opt_rota_rastros",
                        labelPt = "Seguir os rastros",
                        narrativeDescriptionPt = "Subir pela trilha de pedra para interceptar a guarda avançada de Kael.",
                        mechanicalConsequencePt = "Define rota=rastros · Encontro contra Sentinela de Lasca (${config.sentinelaMaxHp} de Vida) + Eco-Lobo (${config.ecoLoboMaxHp} de Vida), nessa ordem.",
                        effectId = "EFFECT_ROTA_RASTROS"
                    )
                )
            )

            AdventureNodeId.ENCONTRO_ROTA -> {
                val route = adventure.chosenRoute ?: RouteChoice.VILA
                val enemies = when (route) {
                    RouteChoice.VILA -> listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO)
                    RouteChoice.RASTROS -> listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO)
                }
                val text = when (route) {
                    RouteChoice.VILA -> "Nas vielas próximas à forja, dois Eco-Lobos formados por fuligem e brasa bloqueiam a passagem."
                    RouteChoice.RASTROS -> "Na subida nebulosa da serra, uma Sentinela de Lasca ergue seu escudo acompanhada por um Eco-Lobo."
                }
                SceneProposal(
                    sceneId = AdventureNodeId.ENCONTRO_ROTA,
                    titlePt = "Encontro — ${route.displayName}",
                    narrativeTextPt = text,
                    isPreparedScene = true,
                    encounterProposal = EncounterProposal(
                        encounterId = "enc_${route.code}",
                        enemies = enemies
                    )
                )
            }

            AdventureNodeId.FOGUEIRA -> {
                val routeText = when (adventure.chosenRoute) {
                    RouteChoice.VILA -> "Com a vila em segurança após derrotar a matilha de Eco-Lobos,"
                    RouteChoice.RASTROS -> "Após quebrar a linha da Sentinela de Lasca na trilha da serra,"
                    null -> "Após o primeiro combate,"
                }
                SceneProposal(
                    sceneId = AdventureNodeId.FOGUEIRA,
                    titlePt = "Fogueira antes do Portão",
                    narrativeTextPt = "$routeText Rhen e Ilsa encontram um abrigo de pedra diante da subida final para o Portão de Cinzas. " +
                        "Resta pouco tempo antes de enfrentar Kael, General das Cinzas (Vida atual: Rhen ${adventure.rhenHp}/${adventure.rhenMaxHp}, Ilsa ${adventure.ilsaHp}/${adventure.ilsaMaxHp}).",
                    isPreparedScene = true,
                    options = listOf(
                        SceneOptionProposal(
                            optionId = "opt_fogueira_descansar",
                            labelPt = "Descansar",
                            narrativeDescriptionPt = "Recuperar o fôlego e fechar todas as feridas antes da batalha decisiva.",
                            mechanicalConsequencePt = "Restaura completamente a Vida dos dois heróis (Rhen ${adventure.rhenMaxHp}/${adventure.rhenMaxHp}, Ilsa ${adventure.ilsaMaxHp}/${adventure.ilsaMaxHp}), inclusive Caídos · Nenhum bônus ofensivo." +
                                (if (config.campfireRestOpeningSparks > 0) " · Cada herói começa o combate contra Kael com ${config.campfireRestOpeningSparks} Centelha(s)." else ""),
                            effectId = "EFFECT_FOGUEIRA_DESCANSAR"
                        ),
                        SceneOptionProposal(
                            optionId = "opt_fogueira_ponte",
                            labelPt = "Preparar a Ponte",
                            narrativeDescriptionPt = "Forjar e alinhar o fio compartilhado entre as Faíscas para amplificar a ${bridgeName}.",
                            mechanicalConsequencePt = "Cura +${config.campfirePrepareHealAmount} de Vida em cada herói (até a Vida máxima, inclusive Caídos) · +${config.campfirePrepareBridgeBonusFixed} de dano fixo por carta ${bridgeName} jogada contra Kael.",
                            effectId = "EFFECT_FOGUEIRA_PONTE"
                        )
                    )
                )
            }

            AdventureNodeId.PORTAO_DE_CINZAS -> {
                val routeDesc = when (adventure.chosenRoute) {
                    RouteChoice.VILA -> "Rota escolhida: Proteger a vila (2 Eco-Lobos derrotados)."
                    RouteChoice.RASTROS -> "Rota escolhida: Seguir os rastros (Sentinela de Lasca + Eco-Lobo derrotados)."
                    null -> ""
                }
                val prepDesc = when (adventure.chosenCampfire) {
                    CampfireChoice.DESCANSAR -> "Preparação na fogueira: Descansar (Vida totalmente restaurada)."
                    CampfireChoice.PREPARAR_PONTE -> "Preparação na fogueira: Preparar a Ponte (+${config.campfirePrepareHealAmount} de Vida e +${config.campfirePrepareBridgeBonusFixed} de dano fixo nas cartas de Ponte)."
                    null -> ""
                }
                // Opening state the route/campfire give the fight (empty text in T.1/T.2, where both are zero).
                val opening = AdventureEngine.kaelOpeningFor(adventure, config)
                val openingPt = buildString {
                    if (opening.bossCharge > 0) append(" Kael abre o combate com Carga ${opening.bossCharge}.")
                    if (opening.heroSparks > 0) append(" Cada herói abre o combate com ${opening.heroSparks} Centelha(s).")
                }
                SceneProposal(
                    sceneId = AdventureNodeId.PORTAO_DE_CINZAS,
                    titlePt = "Portão de Cinzas — Kael Aguarda",
                    narrativeTextPt = "Sob a torre do sino rachado, Kael, General das Cinzas, apoia sua espada colossal no lajedo. " +
                        "$routeDesc $prepDesc " +
                        "Rhen (${adventure.rhenHp}/${adventure.rhenMaxHp} de Vida) e Ilsa (${adventure.ilsaHp}/${adventure.ilsaMaxHp} de Vida) avançam juntos.",
                    isPreparedScene = true,
                    options = listOf(
                        SceneOptionProposal(
                            optionId = "opt_iniciar_kael",
                            labelPt = "Confirmar preparação e enfrentar Kael",
                            narrativeDescriptionPt = "Cruzar o Portão de Cinzas e iniciar o confronto contra o General das Cinzas.",
                            mechanicalConsequencePt = "Inicia o combate contra Kael (${config.kaelMaxHp} de Vida; Fase 2 aos ${config.kaelPhase2ThresholdHp}) com a Vida atual (${adventure.rhenHp}/${adventure.ilsaHp})" +
                                (if (adventure.bridgeBonusDamageFixed > 0) " e +${adventure.bridgeBonusDamageFixed} de dano fixo em ${bridgeName}." else ".") + openingPt,
                            effectId = "EFFECT_INICIAR_KAEL"
                        )
                    ),
                    encounterProposal = EncounterProposal(
                        encounterId = "enc_kael",
                        enemies = listOf(EnemyKind.KAEL)
                    )
                )
            }

            AdventureNodeId.COMBATE_KAEL -> SceneProposal(
                sceneId = AdventureNodeId.COMBATE_KAEL,
                titlePt = "Combate — Kael, General das Cinzas",
                narrativeTextPt = "As brasas do sino rachado cercam a arena.",
                isPreparedScene = true,
                encounterProposal = EncounterProposal(
                    encounterId = "enc_kael",
                    enemies = listOf(EnemyKind.KAEL)
                )
            )

            // Journey nodes (0.3.0) are handled by JourneyDirector above; a classic adventure never reaches them.
            AdventureNodeId.JOURNEY_SCENE, AdventureNodeId.JOURNEY_COMBAT, AdventureNodeId.JOURNEY_END ->
                throw IllegalStateException("Nó de jornada sem JourneyState: ${adventure.currentNode}")

            AdventureNodeId.ENCERRAMENTO -> {
                val routeMemory = when (adventure.chosenRoute) {
                    RouteChoice.VILA -> "Antes de subir a serra, a dupla escolheu **Proteger a vila**, salvando as oficinas do ataque dos dois Eco-Lobos."
                    RouteChoice.RASTROS -> "Desde a saída da Taverna, a dupla escolheu **Seguir os rastros**, superando a Sentinela de Lasca e o Eco-Lobo na encosta."
                    null -> "A dupla abriu caminho até o alto da serra."
                }
                val campfireMemory = when (adventure.chosenCampfire) {
                    CampfireChoice.DESCANSAR -> "Na fogueira, optaram por **Descansar**, chegando ao Portão de Cinzas com as forças inteiramente renovadas."
                    CampfireChoice.PREPARAR_PONTE -> "Na fogueira, optaram por **Preparar a Ponte**, canalizando +${config.campfirePrepareBridgeBonusFixed} de dano em cada ${bridgeName} durante o duelo final."
                    null -> ""
                }
                val turnsTotal = adventure.combatSummaries.filter { it.victory }.sumOf { it.turnsTaken }
                SceneProposal(
                    sceneId = AdventureNodeId.ENCERRAMENTO,
                    titlePt = "Alvorecer sobre o Portão de Cinzas",
                    narrativeTextPt = "A armadura de cinzas de Kael se desfaz em fagulhas silenciosas diante de Rhen e Ilsa. " +
                        "$routeMemory $campfireMemory " +
                        "Com Kael derrotado (total de $turnsTotal turnos nas vitórias do arco; Vida final Rhen ${adventure.rhenHp}/${adventure.rhenMaxHp}, Ilsa ${adventure.ilsaHp}/${adventure.ilsaMaxHp}), " +
                        "a Ordem do Elo registra o feito deste primeiro arco em Solvarra.",
                    isPreparedScene = true,
                    options = emptyList()
                )
            }
        }
    }

    fun isValidEffect(effectId: String): Boolean = effectId in validEffects || effectId.startsWith(JourneyDirector.EFFECT_PREFIX)
}

object AdventureEngine {

    fun createNewAdventure(
        adventureId: String,
        sessionId: String,
        seed: Long,
        mode: GameMode,
        humanHero: HeroId = HeroId.RHEN,
        config: RulesetConfig = RulesetCatalogue.defaultRuleset
    ): AdventureState {
        val rng = DeterministicRng.create(seed)
        return AdventureState(
            rulesetVersion = config.rulesetVersion,
            contentVersion = config.contentVersion,
            adventureId = adventureId,
            sessionId = sessionId,
            seed = seed,
            rng = rng,
            mode = mode,
            humanHero = humanHero,
            currentNode = AdventureNodeId.TAVERNA_DO_ELO,
            narrativeLeader = HeroId.ILSA, // GDD §3.1: "Ilsa lidera a primeira escolha; a liderança alterna a cada escolha concluída"
            duoVoteState = DuoNarrativeVoteState(currentVoter = HeroId.ILSA),
            rhenHp = config.rhenMaxHp,
            rhenMaxHp = config.rhenMaxHp,
            ilsaHp = config.ilsaMaxHp,
            ilsaMaxHp = config.ilsaMaxHp,
            resumeSummaryTextPt = "Início na Taverna do Elo."
        )
    }

    /**
     * New journey (0.3.0, ruleset 5.0-J.1 by default): [definition] acts with level-up, blessings, loaned cards and a deck before each
     * fight. [owned] = cards unlocked in the profile's collection (used to filter loans and validate decks; base cards are implicit),
     * [decks] = the decks the deck screen starts with (invalid ones fall back to the base three). The definition is registered by id.
     */
    fun createNewJourney(
        adventureId: String,
        sessionId: String,
        seed: Long,
        mode: GameMode,
        humanHero: HeroId = HeroId.RHEN,
        definition: JourneyDefinition = JourneyCatalogue.world1,
        config: RulesetConfig = RulesetCatalogue.localJourneyRuleset,
        owned: Map<HeroId, Set<CardAbilityId>>? = null,
        decks: DeckSelection? = null,
        /** 0.5.0: offline journeys pass true (Provas); remote rooms keep the default false (0.3.0 content). */
        provasEnabled: Boolean = false,
        /**
         * 0.6.0: the profile's Crônica; the journey freezes its snapshot ([JourneyState.chronicleSnapshot]) and never reads the profile's
         * one again. Remote rooms keep the default (empty), so their state and saves are unchanged.
         */
        chronicle: Chronicle = Chronicle(),
        riftLevel: Int = 0,
        trialCardId: CardAbilityId? = null,
        metaRewardsEnabled: Boolean = false
    ): AdventureState = JourneyDirector.create(
        adventureId, sessionId, seed, mode, humanHero, definition, config, owned, decks, provasEnabled, chronicle, riftLevel, trialCardId, metaRewardsEnabled
    )

    fun currentValidatedScene(
        adventure: AdventureState,
        config: RulesetConfig = RulesetCatalogue.configFor(adventure),
        extraLoaned: Set<CardAbilityId> = emptySet()
    ): ValidatedScene {
        val proposal = PreparedAdventureDirector.propose(adventure, config, extraLoaned)
        return SceneValidator.validate(proposal)
    }

    private fun resolveSceneOption(scene: ValidatedScene, chosenOptionId: String): SceneOptionProposal? {
        val normalized = chosenOptionId.trim().lowercase()
        if (normalized.isEmpty()) return null
        return scene.options.firstOrNull { opt ->
            val optId = opt.optionId.lowercase()
            optId == normalized ||
                optId.endsWith("_$normalized") ||
                (normalized == "preparar_ponte" && optId == "opt_fogueira_ponte")
        }
    }

    /**
     * Submits a vote in LOCAL_DUO mode for a scene with multiple choices (Taverna or Fogueira).
     * First voter is narrativeLeader; after first vote, sets awaitingPassDeviceForVote = true.
     * After second vote, resolves coincidence or tie-break by narrativeLeader and commits the choice!
     */
    fun submitDuoSceneVote(
        adventure: AdventureState,
        voter: HeroId,
        optionId: String,
        commitId: String,
        config: RulesetConfig = RulesetCatalogue.configFor(adventure),
        /** 0.6.0 Etapa 8 (B8.9): policy of the solo bot's post-fight loan pick that may follow; bridge-7 by default. */
        botPolicy: BotPolicyId = BotPolicyId.BRIDGE_7
    ): AdventureState {
        if (commitId in adventure.confirmedCommandIds) return adventure
        val scene = currentValidatedScene(adventure, config)
        val matchedOption = resolveSceneOption(scene, optionId) ?: return adventure
        val canonicalOptionId = matchedOption.optionId

        // B5.9: the post-fight loan has no vote; only the player of the hero of the turn confirms it.
        if (adventure.journey?.phase == JourneyPhase.POST_FIGHT_LOAN_PICK) {
            if (voter != JourneyDirector.postFightLoanHero(adventure)) return adventure
            return JourneyDirector.commitPostFightLoanOption(adventure, canonicalOptionId, commitId, config, botPolicy)
        }

        if (scene.options.size <= 1) {
            return commitChoice(
                adventure = adventure,
                chosenOptionId = canonicalOptionId,
                commitId = commitId,
                rhenVote = canonicalOptionId,
                ilsaVote = canonicalOptionId,
                config = config
            )
        }

        val currentVote = adventure.duoVoteState
        val updatedVote = when (voter) {
            HeroId.RHEN -> currentVote.copy(rhenVoteOptionId = canonicalOptionId)
            HeroId.ILSA -> currentVote.copy(ilsaVoteOptionId = canonicalOptionId)
        }

        val rhenVote = updatedVote.rhenVoteOptionId
        val ilsaVote = updatedVote.ilsaVoteOptionId

        if (rhenVote == null || ilsaVote == null) {
            val nextVoter = voter.partner()
            return adventure.copy(
                duoVoteState = updatedVote.copy(
                    currentVoter = nextVoter,
                    awaitingPassDeviceForVote = true
                ),
                confirmedCommandIds = adventure.confirmedCommandIds + commitId
            )
        }

        val winningOptionId = if (rhenVote == ilsaVote) {
            rhenVote
        } else {
            when (adventure.narrativeLeader) { HeroId.RHEN -> rhenVote; HeroId.ILSA -> ilsaVote }
        }

        return commitChoice(
            adventure = adventure,
            chosenOptionId = winningOptionId,
            commitId = commitId,
            rhenVote = rhenVote,
            ilsaVote = ilsaVote,
            config = config
        )
    }

    fun unlockDuoVotePassScreen(adventure: AdventureState): AdventureState =
        adventure.copy(
            duoVoteState = adventure.duoVoteState.copy(awaitingPassDeviceForVote = false)
        )

    /**
     * Commits a confirmed choice in the adventure graph, applying its mechanical consequence exactly once.
     */
    fun commitChoice(
        adventure: AdventureState,
        chosenOptionId: String,
        commitId: String,
        rhenVote: String? = null,
        ilsaVote: String? = null,
        config: RulesetConfig = RulesetCatalogue.configFor(adventure),
        /** 0.6.0 Etapa 8 (B8.9): policy of the solo bot's post-fight loan pick that may follow; bridge-7 by default. */
        botPolicy: BotPolicyId = BotPolicyId.BRIDGE_7
    ): AdventureState {
        if (commitId in adventure.confirmedCommandIds ||
            adventure.committedChoices.any { it.commitId == commitId }
        ) {
            return adventure
        }

        val scene = currentValidatedScene(adventure, config)
        val option = resolveSceneOption(scene, chosenOptionId) ?: return adventure

        // B5.9: the post-fight loan is confirmed by the hero of the turn, with no vote and no change of the narrative leader.
        if (adventure.journey?.phase == JourneyPhase.POST_FIGHT_LOAN_PICK) {
            return JourneyDirector.commitPostFightLoanOption(adventure, option.optionId, commitId, config, botPolicy)
        }

        if (adventure.journey != null) {
            // Journey (0.3.0): same bookkeeping as below (record, leader alternation, vote reset, command id), the effect is data-driven.
            val leader = if (scene.options.size > 1) adventure.narrativeLeader.partner() else adventure.narrativeLeader
            val tied = rhenVote != null && ilsaVote != null && rhenVote != ilsaVote
            val base = adventure.copy(
                narrativeLeader = leader,
                duoVoteState = DuoNarrativeVoteState(currentVoter = leader),
                committedChoices = adventure.committedChoices + CommittedChoiceRecord(
                    commitId = commitId,
                    sceneId = adventure.currentNode,
                    chosenOptionId = option.optionId,
                    chosenEffectId = option.effectId,
                    rhenVoteOptionId = rhenVote,
                    ilsaVoteOptionId = ilsaVote,
                    narrativeLeader = adventure.narrativeLeader,
                    tieBrokenByLeader = tied
                ),
                confirmedCommandIds = adventure.confirmedCommandIds + commitId
            )
            return JourneyDirector.commit(base, option, config)
        }

        val tieBroken = rhenVote != null && ilsaVote != null && rhenVote != ilsaVote
        val record = CommittedChoiceRecord(
            commitId = commitId,
            sceneId = adventure.currentNode,
            chosenOptionId = option.optionId,
            chosenEffectId = option.effectId,
            rhenVoteOptionId = rhenVote,
            ilsaVoteOptionId = ilsaVote,
            narrativeLeader = adventure.narrativeLeader,
            tieBrokenByLeader = tieBroken
        )

        // Alternate narrative leader only when a multi-option narrative decision completes (§3.1)
        val nextLeader = if (scene.options.size > 1) {
            adventure.narrativeLeader.partner()
        } else {
            adventure.narrativeLeader
        }
        val resetVoteState = DuoNarrativeVoteState(currentVoter = nextLeader)

        return when (option.effectId) {
            "EFFECT_ROTA_VILA" -> {
                val route = RouteChoice.VILA
                val combatSeed = combatSeedForNode(adventure.seed, AdventureNodeId.ENCONTRO_ROTA)
                val combat = GameEngine.setupCombat(
                    combatId = "combat_${adventure.adventureId}_rota_vila",
                    attemptId = "attempt_${adventure.attemptCounter}",
                    seed = combatSeed,
                    enemiesToSpawn = listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO),
                    rhenStartHp = adventure.rhenHp,
                    ilsaStartHp = adventure.ilsaHp,
                    bridgeBonusDamageFixed = 0,
                    config = config
                )
                adventure.copy(
                    currentNode = AdventureNodeId.ENCONTRO_ROTA,
                    chosenRoute = route,
                    narrativeLeader = nextLeader,
                    duoVoteState = resetVoteState,
                    committedChoices = adventure.committedChoices + record,
                    activeCombat = combat,
                    confirmedCommandIds = adventure.confirmedCommandIds + commitId,
                    resumeSummaryTextPt = "Rota escolhida: Proteger a vila (Encontro contra 2 Eco-Lobos)."
                )
            }

            "EFFECT_ROTA_RASTROS" -> {
                val route = RouteChoice.RASTROS
                val combatSeed = combatSeedForNode(adventure.seed, AdventureNodeId.ENCONTRO_ROTA)
                val combat = GameEngine.setupCombat(
                    combatId = "combat_${adventure.adventureId}_rota_rastros",
                    attemptId = "attempt_${adventure.attemptCounter}",
                    seed = combatSeed,
                    enemiesToSpawn = listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO),
                    rhenStartHp = adventure.rhenHp,
                    ilsaStartHp = adventure.ilsaHp,
                    bridgeBonusDamageFixed = 0,
                    config = config
                )
                adventure.copy(
                    currentNode = AdventureNodeId.ENCONTRO_ROTA,
                    chosenRoute = route,
                    narrativeLeader = nextLeader,
                    duoVoteState = resetVoteState,
                    committedChoices = adventure.committedChoices + record,
                    activeCombat = combat,
                    confirmedCommandIds = adventure.confirmedCommandIds + commitId,
                    resumeSummaryTextPt = "Rota escolhida: Seguir os rastros (Encontro contra Sentinela + Eco-Lobo)."
                )
            }

            "EFFECT_FOGUEIRA_DESCANSAR" -> {
                adventure.copy(
                    currentNode = AdventureNodeId.PORTAO_DE_CINZAS,
                    chosenCampfire = CampfireChoice.DESCANSAR,
                    rhenHp = adventure.rhenMaxHp,
                    ilsaHp = adventure.ilsaMaxHp,
                    bridgeBonusDamageFixed = 0,
                    narrativeLeader = nextLeader,
                    duoVoteState = resetVoteState,
                    committedChoices = adventure.committedChoices + record,
                    confirmedCommandIds = adventure.confirmedCommandIds + commitId,
                    resumeSummaryTextPt = "Rota: ${adventure.chosenRoute?.displayName ?: "-"} · Fogueira: Descansar (Vida ${adventure.rhenMaxHp}/${adventure.ilsaMaxHp})."
                )
            }

            "EFFECT_FOGUEIRA_PONTE" -> {
                val healedRhen = minOf(adventure.rhenMaxHp, maxOf(0, adventure.rhenHp) + config.campfirePrepareHealAmount)
                val healedIlsa = minOf(adventure.ilsaMaxHp, maxOf(0, adventure.ilsaHp) + config.campfirePrepareHealAmount)
                adventure.copy(
                    currentNode = AdventureNodeId.PORTAO_DE_CINZAS,
                    chosenCampfire = CampfireChoice.PREPARAR_PONTE,
                    rhenHp = healedRhen,
                    ilsaHp = healedIlsa,
                    bridgeBonusDamageFixed = config.campfirePrepareBridgeBonusFixed,
                    narrativeLeader = nextLeader,
                    duoVoteState = resetVoteState,
                    committedChoices = adventure.committedChoices + record,
                    confirmedCommandIds = adventure.confirmedCommandIds + commitId,
                    resumeSummaryTextPt = "Rota: ${adventure.chosenRoute?.displayName ?: "-"} · Fogueira: Preparar a Ponte (+${config.campfirePrepareBridgeBonusFixed} em Ponte; Vida $healedRhen/$healedIlsa)."
                )
            }

            "EFFECT_INICIAR_KAEL" -> {
                val combatSeed = combatSeedForNode(adventure.seed, AdventureNodeId.COMBATE_KAEL)
                val opening = kaelOpeningFor(adventure, config)
                val combat = GameEngine.setupCombat(
                    combatId = "combat_${adventure.adventureId}_kael",
                    attemptId = "attempt_${adventure.attemptCounter}",
                    seed = combatSeed,
                    enemiesToSpawn = listOf(EnemyKind.KAEL),
                    rhenStartHp = adventure.rhenHp,
                    ilsaStartHp = adventure.ilsaHp,
                    bridgeBonusDamageFixed = adventure.bridgeBonusDamageFixed,
                    bossOpeningCharge = opening.bossCharge,
                    heroOpeningSparks = opening.heroSparks,
                    config = config
                )
                adventure.copy(
                    currentNode = AdventureNodeId.COMBATE_KAEL,
                    // The gate vote is consumed by this commit; no vote may linger into the fight (PT1-10).
                    duoVoteState = resetVoteState,
                    committedChoices = adventure.committedChoices + record,
                    activeCombat = combat,
                    confirmedCommandIds = adventure.confirmedCommandIds + commitId,
                    resumeSummaryTextPt = "Combate contra Kael em andamento (${adventure.chosenRoute?.displayName ?: "-"}, ${adventure.chosenCampfire?.displayName ?: "-"})."
                )
            }

            else -> adventure
        }
    }

    /**
     * Commits victory at the end of an adventure combat, recovering any Fallen hero to floor(25% maxHp)
     * before advancing to the next node (§10). Idempotent by commitId.
     */
    fun confirmCombatVictoryAndAdvance(
        adventure: AdventureState,
        commitId: String,
        config: RulesetConfig = RulesetCatalogue.configFor(adventure),
        /** 0.6.0 Etapa 8 (B8.9): policy of the solo bot's post-fight loan pick; bridge-7 by default (every caller of before). */
        botPolicy: BotPolicyId = BotPolicyId.BRIDGE_7
    ): AdventureState {
        if (commitId in adventure.confirmedCommandIds) return adventure
        if (adventure.journey != null) return JourneyDirector.confirmVictory(adventure, commitId, config, botPolicy)
        val combat = adventure.activeCombat ?: return adventure
        if (combat.phase != CombatPhase.VICTORY) return adventure

        val recoveredRhenHp = if (combat.rhen.hp <= 0) {
            (adventure.rhenMaxHp * config.fallenPostVictoryRecoveryPct) / 100
        } else {
            combat.rhen.hp
        }
        val recoveredIlsaHp = if (combat.ilsa.hp <= 0) {
            (adventure.ilsaMaxHp * config.fallenPostVictoryRecoveryPct) / 100
        } else {
            combat.ilsa.hp
        }

        val summary = CombatResultSummary(
            combatId = combat.combatId,
            attemptId = combat.attemptId,
            nodeId = adventure.currentNode,
            victory = true,
            turnsTaken = combat.turnNumber,
            rhenEndHp = recoveredRhenHp,
            ilsaEndHp = recoveredIlsaHp
        )

        val nextNode = when (adventure.currentNode) {
            AdventureNodeId.ENCONTRO_ROTA -> AdventureNodeId.FOGUEIRA
            AdventureNodeId.COMBATE_KAEL -> AdventureNodeId.ENCERRAMENTO
            else -> AdventureNodeId.ENCERRAMENTO
        }

        val nextSummaryPt = when (nextNode) {
            AdventureNodeId.FOGUEIRA -> "Encontro vencido (${combat.turnNumber} turnos). Na fogueira com Vida Rhen $recoveredRhenHp/${adventure.rhenMaxHp}, Ilsa $recoveredIlsaHp/${adventure.ilsaMaxHp}."
            AdventureNodeId.ENCERRAMENTO -> "Kael derrotado em ${combat.turnNumber} turnos! Arco concluído."
            else -> adventure.resumeSummaryTextPt
        }

        return adventure.copy(
            currentNode = nextNode,
            rhenHp = recoveredRhenHp,
            ilsaHp = recoveredIlsaHp,
            duoVoteState = DuoNarrativeVoteState(currentVoter = adventure.narrativeLeader),
            combatSummaries = adventure.combatSummaries + summary,
            activeCombat = null,
            confirmedCommandIds = adventure.confirmedCommandIds + commitId,
            resumeSummaryTextPt = nextSummaryPt
        )
    }

    /**
     * Retries the current fight with full HP, same ruleset, new attemptId, preserving route and campfire choices/bonuses (§10).
     *
     * Seed: with [RulesetConfig.retryVariesSeed] false (T.1/T.2) the new attempt repeats the previous combat's seed exactly
     * (`prevCombat.rng.initialSeed`). With it true (T.3-cand2, R1) it gets [retrySeedFor] of the node's own combat seed and the
     * new attempt number, so a repeated fight deals a different deck/intention sequence yet stays a pure function of the
     * adventure (same adventure + same commands = same seeds; no clock, no global RNG). The base is the node seed
     * ([combatSeedForNode]), not `prevCombat.rng.initialSeed`, because from the 2nd retry on that field already holds a
     * derived seed and chaining would make attempt N depend on the path taken. Reference scenarios and nodes without a node
     * seed fall back to the previous combat's seed as base.
     */
    fun retryCurrentCombatWithFullHp(
        adventure: AdventureState,
        commandId: String,
        config: RulesetConfig = RulesetCatalogue.configFor(adventure),
        extraLoaned: Set<CardAbilityId> = emptySet()
    ): AdventureState {
        if (commandId in adventure.confirmedCommandIds) return adventure
        if (adventure.journey != null) return JourneyDirector.retry(adventure, commandId, config, extraLoaned = extraLoaned)
        val prevCombat = adventure.activeCombat ?: return adventure

        val defeatedSummary = if (prevCombat.phase == CombatPhase.DEFEAT) {
            CombatResultSummary(
                combatId = prevCombat.combatId,
                attemptId = prevCombat.attemptId,
                nodeId = adventure.currentNode,
                victory = false,
                turnsTaken = prevCombat.turnNumber,
                rhenEndHp = prevCombat.rhen.hp,
                ilsaEndHp = prevCombat.ilsa.hp
            )
        } else {
            null
        }

        val nextAttemptNumber = adventure.attemptCounter + 1
        val nextAttemptId = "attempt_$nextAttemptNumber"
        val enemies = prevCombat.enemies.map { it.kind }
        val retrySeed = if (config.retryVariesSeed) {
            val nodeBase = if (!prevCombat.isReferenceScenario &&
                (adventure.currentNode == AdventureNodeId.ENCONTRO_ROTA || adventure.currentNode == AdventureNodeId.COMBATE_KAEL)) {
                combatSeedForNode(adventure.seed, adventure.currentNode)
            } else prevCombat.rng.initialSeed
            retrySeedFor(nodeBase, nextAttemptNumber)
        } else prevCombat.rng.initialSeed

        // The repeated Kael fight reopens exactly like the first one (same route Carga and campfire sparks); nothing else changes.
        val opening = if (EnemyKind.KAEL in enemies) kaelOpeningFor(adventure, config) else KaelOpening.NONE
        val newCombat = GameEngine.setupCombat(
            combatId = prevCombat.combatId,
            attemptId = nextAttemptId,
            seed = retrySeed,
            enemiesToSpawn = enemies,
            rhenStartHp = adventure.rhenMaxHp,
            ilsaStartHp = adventure.ilsaMaxHp,
            bridgeBonusDamageFixed = adventure.bridgeBonusDamageFixed,
            isReferenceScenario = prevCombat.isReferenceScenario,
            scenarioName = prevCombat.scenarioName,
            bossOpeningCharge = opening.bossCharge,
            heroOpeningSparks = opening.heroSparks,
            config = config
        )

        // D4-13: T.1/T.2 clássicos (fora de cenários de referência) preservam a string original para manter
        // os goldens congelados duo-5.0-T.1/T.2-seeds-1-200.txt idênticos; a tela inicial formata qualquer legado.
        val preserveFrozenClassicDigest = !prevCombat.isReferenceScenario &&
            (config.rulesetVersion == RulesetCatalogue.rulesetT1.rulesetVersion ||
                config.rulesetVersion == RulesetCatalogue.rulesetT2.rulesetVersion)
        val retrySummaryPt = when {
            preserveFrozenClassicDigest -> "Nova tentativa ($nextAttemptId) com Vida cheia."
            prevCombat.scenarioName != null -> "${prevCombat.scenarioName} (tentativa $nextAttemptNumber)."
            else -> "Combate em andamento (tentativa $nextAttemptNumber)."
        }

        return adventure.copy(
            rhenHp = adventure.rhenMaxHp,
            ilsaHp = adventure.ilsaMaxHp,
            attemptCounter = nextAttemptNumber,
            combatSummaries = if (defeatedSummary != null) adventure.combatSummaries + defeatedSummary else adventure.combatSummaries,
            activeCombat = newCombat,
            confirmedCommandIds = adventure.confirmedCommandIds + commandId,
            resumeSummaryTextPt = retrySummaryPt
        )
    }

    /** Start-of-fight state that the route and campfire choices give the Kael fight (T.3 knobs; zeros in T.1/T.2). */
    data class KaelOpening(val bossCharge: Int, val heroSparks: Int) {
        companion object { val NONE = KaelOpening(0, 0) }
    }

    /**
     * Single source of the Kael opening: used by the first Kael fight (EFFECT_INICIAR_KAEL) and by every retry of it,
     * so a repeated fight never loses the route Carga or the campfire sparks.
     */
    fun kaelOpeningFor(adventure: AdventureState, config: RulesetConfig): KaelOpening = KaelOpening(
        bossCharge = when (adventure.chosenRoute) {
            RouteChoice.RASTROS -> config.kaelOpeningChargeRastros
            RouteChoice.VILA -> config.kaelOpeningChargeVila
            null -> 0
        },
        heroSparks = if (adventure.chosenCampfire == CampfireChoice.DESCANSAR) config.campfireRestOpeningSparks else 0
    )

    /**
     * Seed of attempt [attemptNumber] (>= 2) of a fight whose first attempt used [baseSeed]: one SplitMix64 step over the base
     * seed displaced by the attempt number times the odd golden-ratio constant. Deterministic and well spread, so consecutive
     * attempts do not get neighbouring seeds.
     */
    fun retrySeedFor(baseSeed: Long, attemptNumber: Int): Long =
        DeterministicRng.nextLong(DeterministicRng.create(baseSeed + attemptNumber.toLong() * -0x61c8864680b583ebL)).first

    fun combatSeedForNode(adventureSeed: Long, nodeId: AdventureNodeId): Long =
        when (nodeId) {
            AdventureNodeId.ENCONTRO_ROTA -> adventureSeed xor 0x1A2B3C4DL
            AdventureNodeId.COMBATE_KAEL -> adventureSeed xor 0x5E6F7081L
            else -> adventureSeed
        }
}

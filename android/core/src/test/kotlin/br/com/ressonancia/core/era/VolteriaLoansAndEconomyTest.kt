package br.com.ressonancia.core.era

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.chronicle.CodexRules
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.AchievementKind
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.Era
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.SiteCatalogue
import br.com.ressonancia.core.content.VictoryRewardKind
import br.com.ressonancia.core.model.*
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Etapa 5, Passo 4 (core): o empréstimo pós-luta de Voltéria (B5.9, D6), a Alvorada Dupla pela oficina (B5.10), o orçamento de Voltéria
 * (B5.12), o resgate por chave (B5.13, parte do core) e a marca de visita do Presente (B5.14, P8).
 */
class VolteriaLoansAndEconomyTest {
    private val volteria = JourneyCatalogue.volteria
    private val world = JourneyCatalogue.world1
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private var n = 0
    private fun cid() = "t_${n++}"

    private fun create(
        seed: Long = 7L,
        mode: GameMode = GameMode.LOCAL_DUO,
        human: HeroId = HeroId.RHEN,
        definition: br.com.ressonancia.core.content.JourneyDefinition = volteria,
        owned: Map<HeroId, Set<CardAbilityId>>? = null,
        provas: Boolean = false
    ): AdventureState = AdventureEngine.createNewJourney("adv_$seed", "s_$seed", seed, mode, human, definition, RulesetCatalogue.localJourneyRuleset, owned,
        provasEnabled = provas)

    /** Wins the fight without playing it (state surgery), with the Vida given (0 = Caído). */
    private fun win(a: AdventureState, rhenHp: Int? = null, ilsaHp: Int? = null, commit: String = cid()): AdventureState {
        val c = a.activeCombat!!
        val won = c.copy(phase = CombatPhase.VICTORY, rhen = c.rhen.copy(hp = rhenHp ?: c.rhen.hp), ilsa = c.ilsa.copy(hp = ilsaHp ?: c.ilsa.hp))
        return AdventureEngine.confirmCombatVictoryAndAdvance(a.copy(activeCombat = won), commit)
    }

    /** Commits [optionId] and goes on until the fight is on (loans: first; merchant: done; deck: confirm). */
    private fun toFight(a: AdventureState, optionId: String): AdventureState {
        var x = AdventureEngine.commitChoice(a, optionId, cid())
        var guard = 0
        while (x.journey!!.phase != JourneyPhase.COMBAT && guard++ < 10) x = when (x.journey!!.phase) {
            JourneyPhase.LOAN_PICK -> AdventureEngine.commitChoice(x, JourneyDirector.LOAN_PREFIX + x.journey!!.pendingLoanCandidates.first().code, cid())
            JourneyPhase.DECK -> AdventureEngine.commitChoice(x, JourneyDirector.OPT_DECK_CONFIRM, cid())
            else -> error("fase inesperada ${x.journey!!.phase}")
        }
        return x
    }

    /** Ends the act from any step after the fight: post-fight loans (first card), blessing (first). */
    private fun closeAct(a: AdventureState): AdventureState {
        var x = a
        val act = x.journey!!.actIndex
        var guard = 0
        while (x.journey!!.actIndex == act && x.journey!!.phase != JourneyPhase.FINISHED && guard++ < 20) x = when (x.journey!!.phase) {
            JourneyPhase.POST_FIGHT_LOAN_PICK -> AdventureEngine.commitChoice(x, JourneyDirector.POST_LOAN_PREFIX + JourneyDirector.postFightLoanCandidates(x).first().code, cid())
            JourneyPhase.PERK_PICK -> AdventureEngine.commitChoice(x, JourneyDirector.PERK_PREFIX + x.journey!!.pendingPerkOffer.first().code, cid())
            JourneyPhase.LOAN_PICK -> AdventureEngine.commitChoice(x, JourneyDirector.LOAN_PREFIX + x.journey!!.pendingLoanCandidates.first().code, cid())
            JourneyPhase.MERCHANT -> AdventureEngine.commitChoice(x, JourneyDirector.OPT_MERCHANT_DONE, cid())
            JourneyPhase.DECK, JourneyPhase.SCENE, JourneyPhase.COMBAT, JourneyPhase.PUZZLE -> {
                val opt = AdventureEngine.currentValidatedScene(x).options.firstOrNull()?.optionId ?: error("sem opção em ${x.journey!!.phase}")
                if (x.journey!!.phase == JourneyPhase.COMBAT) win(x) else AdventureEngine.commitChoice(x, opt, cid())
            }
            JourneyPhase.FINISHED -> x
        }
        return x
    }

    private fun voltCards(h: HeroId) = JourneyBalance.postFightLoanPool(h)

    private fun sceneText(a: AdventureState): String = AdventureEngine.currentValidatedScene(a).options.joinToString(" | ") { it.mechanicalConsequencePt }

    // ---------------------------------------------------------------- B5.9: oferta

    @Test fun theOfferIsPureDeterministicAndDrawsTwoOfTheHerosOwnVolteriaCards() {
        for (h in HeroId.entries) {
            val pool = voltCards(h)
            assertEquals(6, pool.size)
            assertTrue(pool.all { RulesetCatalogue.cardDefinitionOrNull(it)!!.eraId == EraCatalogue.FUTURO_VOLTERIA && CollectionCatalogue.ownerOf(it) == h })
            assertFalse("a Alvorada (Ponte) não entra na oferta pós-luta", CardAbilityId.ALVORADA_DUPLA in pool)
            for (seed in 1L..40L) for (act in 0..3) {
                val o = JourneyBalance.offerPostFightLoans(seed, act, h, emptySet())
                assertEquals(JourneyBalance.POST_FIGHT_LOAN_OFFER_SIZE, o.size)
                assertEquals(o.distinct(), o)
                assertTrue(pool.containsAll(o))
                assertEquals("mesma semente, mesma oferta", o, JourneyBalance.offerPostFightLoans(seed, act, h, emptySet()))
            }
            // Pool com 1 carta: oferece 1; vazio: nada.
            assertEquals(listOf(pool.last()), JourneyBalance.offerPostFightLoans(3L, 0, h, pool.dropLast(1)))
            assertTrue(JourneyBalance.offerPostFightLoans(3L, 0, h, pool).isEmpty())
        }
        // As sementes variam a oferta (não é sempre o mesmo par).
        assertTrue((1L..40L).map { JourneyBalance.offerPostFightLoans(it, 0, HeroId.RHEN, emptySet()).toSet() }.distinct().size > 3)
    }

    @Test fun aWonFightOfVolteriaOpensThePostFightLoanRhenFirstThenIlsaAndTheCardsAreLoanedNotOwned() {
        val start = create()
        val fight = toFight(start, "opt_v1_mercado")
        val won = win(fight)
        val j = won.journey!!
        assertEquals(JourneyPhase.POST_FIGHT_LOAN_PICK, j.phase)
        assertEquals(AdventureNodeId.JOURNEY_SCENE, won.currentNode)
        assertEquals(listOf(HeroId.RHEN, HeroId.ILSA), j.pendingPostFightLoans.map { it.hero })
        for (offer in j.pendingPostFightLoans) assertEquals(JourneyBalance.offerPostFightLoans(start.seed, 0, offer.hero, emptySet()), offer.candidates)
        assertEquals(HeroId.RHEN, JourneyDirector.postFightLoanHero(won))
        assertEquals(HeroId.RHEN, won.duoVoteState.currentVoter)
        // A cena: o texto do prêmio e as duas cartas do herói da vez.
        val scene = AdventureEngine.currentValidatedScene(won)
        assertTrue(scene.narrativeTextPt, scene.narrativeTextPt.startsWith(JourneyDirector.POST_FIGHT_LOAN_PROMPT_PT))
        assertEquals(j.pendingPostFightLoans.first().candidates.map { JourneyDirector.POST_LOAN_PREFIX + it.code }, scene.options.map { it.optionId })
        // O voto de 1 de 1 só vale do herói da vez; nenhum líder alterna.
        val leader = won.narrativeLeader
        val rhenCard = j.pendingPostFightLoans[0].candidates[1]
        assertEquals("Ilsa não confirma pela vez de Rhen", won, AdventureEngine.submitDuoSceneVote(won, HeroId.ILSA, JourneyDirector.POST_LOAN_PREFIX + rhenCard.code, cid()))
        val afterRhen = AdventureEngine.submitDuoSceneVote(won, HeroId.RHEN, JourneyDirector.POST_LOAN_PREFIX + rhenCard.code, cid())
        assertEquals(leader, afterRhen.narrativeLeader)
        assertEquals(HeroId.ILSA, JourneyDirector.postFightLoanHero(afterRhen))
        assertEquals(HeroId.ILSA, afterRhen.duoVoteState.currentVoter)
        assertEquals(listOf(rhenCard), afterRhen.journey!!.loanedFor(HeroId.RHEN))
        val ilsaCard = JourneyDirector.postFightLoanCandidates(afterRhen).first()
        val done = AdventureEngine.commitChoice(afterRhen, JourneyDirector.POST_LOAN_PREFIX + ilsaCard.code, cid())
        assertEquals(JourneyPhase.PERK_PICK, done.journey!!.phase)
        assertEquals(leader, done.narrativeLeader)
        assertEquals(leader, done.duoVoteState.currentVoter)
        assertTrue(done.journey!!.pendingPostFightLoans.isEmpty())
        assertEquals(listOf(ilsaCard), done.journey!!.loanedFor(HeroId.ILSA))
        // Emprestada, não possuída: a coleção que o diretor conhece não muda e a carta entra no deck da próxima luta.
        assertEquals(start.journey!!.owned, done.journey!!.owned)
        assertTrue(rhenCard in JourneyDirector.availableAbilities(done, HeroId.RHEN))
        assertTrue(ilsaCard in JourneyDirector.availableAbilities(done, HeroId.ILSA))
        // Duo: os decks não trocam sozinhos.
        assertEquals(fight.journey!!.decks, done.journey!!.decks)
    }

    @Test fun thePendingLoanSurvivesSaveAndLoadAndTheCommitIsIdempotent() {
        val won = win(toFight(create(seed = 21L), "opt_v1_sinal"))
        val text = json.encodeToString(AdventureState.serializer(), won)
        assertTrue(text.contains("pendingPostFightLoans"))
        val loaded = json.decodeFromString(AdventureState.serializer(), text)
        assertEquals(won, loaded)
        assertEquals(JourneyDirector.postFightLoanOffer(won), JourneyDirector.postFightLoanOffer(loaded))
        val card = JourneyDirector.postFightLoanCandidates(loaded).first()
        val a = JourneyDirector.commitPostFightLoan(won, HeroId.RHEN, card, "pick_rhen")
        val b = JourneyDirector.commitPostFightLoan(loaded, HeroId.RHEN, card, "pick_rhen")
        assertEquals("mesmo resultado antes e depois de salvar e carregar", a, b)
        assertEquals("mesmo id: nada muda", a, JourneyDirector.commitPostFightLoan(a, HeroId.RHEN, card, "pick_rhen"))
        assertEquals("a vez já passou: outro id para Rhen não empresta de novo", a, JourneyDirector.commitPostFightLoan(a, HeroId.RHEN, card, "pick_rhen_2"))
        assertEquals("carta fora da oferta", a, JourneyDirector.commitPostFightLoan(a, HeroId.ILSA, CardAbilityId.CANHAO_DE_FORJA, "x"))
        assertEquals(listOf(card), a.journey!!.loanedFor(HeroId.RHEN))
        // Confirmar a vitória duas vezes não reabre nem duplica a oferta.
        val fight = toFight(create(seed = 22L), "opt_v1_mercado")
        val once = win(fight, commit = "win")
        assertEquals(once, AdventureEngine.confirmCombatVictoryAndAdvance(once, "win"))
        // Salvar no meio (depois da escolha de Rhen) e carregar continua na vez de Ilsa.
        val mid = json.decodeFromString(AdventureState.serializer(), json.encodeToString(AdventureState.serializer(), a))
        assertEquals(HeroId.ILSA, JourneyDirector.postFightLoanHero(mid))
    }

    @Test fun theFinalFightThePresenteAndThePathsWithoutAFightLendNothing() {
        // Presente: a vitória vai direto à bênção, sem campo novo no save.
        val presente = win(toFight(create(definition = world), "opt_j1_vila"))
        assertEquals(JourneyPhase.PERK_PICK, presente.journey!!.phase)
        val text = json.encodeToString(AdventureState.serializer(), presente)
        assertFalse(text.contains("pendingPostFightLoans"))
        assertFalse(text.contains("loanedBridges"))
        assertFalse(sceneText(create(definition = world)).contains(JourneyDirector.POST_FIGHT_LOAN_PREVIEW_PT))
        // Voltéria: a prévia da luta comum promete o prêmio; a da luta final, não; a luta final termina a jornada.
        assertTrue(sceneText(create()).contains(JourneyDirector.POST_FIGHT_LOAN_PREVIEW_PT))
        var a = closeAct(win(toFight(create(seed = 5L), "opt_v1_mercado")))
        a = closeAct(win(toFight(a, "opt_v2_bonde")))
        a = closeAct(AdventureEngine.commitChoice(a, "opt_v3_descansar", cid()))
        a = closeAct(win(toFight(a, "opt_v4_executor")))
        assertEquals(4, a.journey!!.actIndex)
        assertFalse(sceneText(a).contains(JourneyDirector.POST_FIGHT_LOAN_PREVIEW_PT))
        val end = win(toFight(a, "opt_v5_aurora"))
        assertEquals(JourneyPhase.FINISHED, end.journey!!.phase)
        assertTrue(end.journey!!.pendingPostFightLoans.isEmpty())
        // Três lutas não finais = 3 técnicas para cada herói (+ a da torre de Rhen, a primeira da LoanChoice do Executor).
        assertEquals(3, end.journey!!.loanedFor(HeroId.ILSA).count { it in voltCards(HeroId.ILSA) })
        assertEquals(3, end.journey!!.loanedFor(HeroId.RHEN).count { it in voltCards(HeroId.RHEN) })
        // Sem luta (circuito sem Provas: perda de Vida), sem prêmio.
        val noFight = AdventureEngine.commitChoice(closeAct(win(toFight(create(seed = 6L), "opt_v1_mercado"))), "opt_v2_circuito", cid())
        assertTrue(noFight.journey!!.pendingPostFightLoans.isEmpty())
        assertTrue(noFight.journey!!.phase != JourneyPhase.POST_FIGHT_LOAN_PICK)
    }

    @Test fun aFallenHeroIsOfferedTooAndAnEmptyPoolSkipsTheHero() {
        val fallen = win(toFight(create(seed = 9L), "opt_v1_mercado"), rhenHp = 0)
        assertEquals(listOf(HeroId.RHEN, HeroId.ILSA), fallen.journey!!.pendingPostFightLoans.map { it.hero })
        // Rhen já tem todas as técnicas dele: só Ilsa escolhe.
        val rhenOwnsAll = mapOf(HeroId.RHEN to voltCards(HeroId.RHEN).toSet())
        val onlyIlsa = win(toFight(create(seed = 9L, owned = rhenOwnsAll), "opt_v1_mercado"))
        assertEquals(listOf(HeroId.ILSA), onlyIlsa.journey!!.pendingPostFightLoans.map { it.hero })
        // Os dois têm tudo: a vitória vai direto à bênção.
        val all = HeroId.entries.associateWith { voltCards(it).toSet() }
        assertEquals(JourneyPhase.PERK_PICK, win(toFight(create(seed = 9L, owned = all), "opt_v1_mercado")).journey!!.phase)
        // Uma só carta sobrando: oferta de 1.
        val one = mapOf(HeroId.RHEN to voltCards(HeroId.RHEN).drop(1).toSet())
        val single = win(toFight(create(seed = 9L, owned = one), "opt_v1_mercado")).journey!!.pendingPostFightLoans.first()
        assertEquals(HeroId.RHEN to listOf(voltCards(HeroId.RHEN).first()), single.hero to single.candidates)
    }

    @Test fun inSoloTheBotsHeroPicksTheFirstInCatalogueOrderAndPlaysIt() {
        for (human in HeroId.entries) {
            val bot = human.partner()
            val fight = toFight(create(seed = 31L, mode = GameMode.SOLO_BOT, human = human), "opt_v1_mercado")
            val won = win(fight)
            assertEquals(JourneyPhase.POST_FIGHT_LOAN_PICK, won.journey!!.phase)
            assertEquals("só o humano espera", human, JourneyDirector.postFightLoanHero(won))
            val done = AdventureEngine.commitChoice(won, JourneyDirector.POST_LOAN_PREFIX + JourneyDirector.postFightLoanCandidates(won).first().code, cid())
            assertEquals(JourneyPhase.PERK_PICK, done.journey!!.phase)
            val offer = JourneyBalance.offerPostFightLoans(31L, 0, bot, emptySet())
            val pick = offer.minBy { CollectionCatalogue.collectibleAbilities(bot).indexOf(it) }
            assertEquals(listOf(pick), done.journey!!.loanedFor(bot))
            // A carta do bot entra no deck dele no lugar do alternativeTo.
            val alt = RulesetCatalogue.cardDefinitionOrNull(pick)!!.alternativeTo!!
            val before = fight.journey!!.decks[bot]!!
            val after = done.journey!!.decks[bot]!!
            assertEquals(before.map { if (it == alt) pick else it }, after)
            assertTrue(JourneyDirector.validateDeck(done, bot, after).isEmpty())
            // O deck do humano não troca.
            assertEquals(fight.journey!!.decks[human], done.journey!!.decks[human])
        }
    }

    @Test fun theAntennasPreviewSaysWithoutTheTowerTechniqueAndThePresenteSealsKeepTheirText() {
        var a = closeAct(win(toFight(create(seed = 4L, provas = true), "opt_v1_mercado")))
        a = closeAct(win(toFight(a, "opt_v2_bonde")))
        a = closeAct(AdventureEngine.commitChoice(a, "opt_v3_descansar", cid()))
        val antennas = AdventureEngine.currentValidatedScene(a).options.single { it.optionId == "opt_v4_antenas" }.mechanicalConsequencePt
        assertTrue(antennas, antennas.contains("sem a técnica da torre"))
        assertFalse(antennas, antennas.contains("sem carta emprestada"))
        val skin = volteria.act(3).options.single { it.optionId == "opt_v4_antenas" }.prova!!.skin!!
        assertTrue(skin.giveUpConsequencePt.contains("sem a técnica da torre"))
        // Presente: os Selos continuam dizendo "sem carta emprestada".
        val seals = world.act(3).options.single { it.optionId == "opt_j4_selos" }
        assertNull(seals.prova!!.skin)
    }

    // ---------------------------------------------------------------- B5.10: Alvorada pela oficina

    @Test fun calibratingTheBridgeInVolteriaLendsTheAlvoradaWithoutHealingAndItIsSelectable() {
        var a = closeAct(win(toFight(create(seed = 12L), "opt_v1_mercado")))
        a = closeAct(win(toFight(a, "opt_v2_bonde"), rhenHp = 30, ilsaHp = 20))
        assertEquals(2, a.journey!!.actIndex)
        val option = AdventureEngine.currentValidatedScene(a).options.single { it.optionId == "opt_v3_ponte" }
        assertTrue(option.mechanicalConsequencePt, option.mechanicalConsequencePt.contains("Alvorada Dupla"))
        assertFalse("sem a cura parcial", option.mechanicalConsequencePt.contains("Cura"))
        assertTrue(option.mechanicalConsequencePt.contains("+${JourneyBalance.REST_BRIDGE_BONUS_FIXED} de dano fixo"))
        val hp = a.rhenHp to a.ilsaHp
        val calibrated = AdventureEngine.commitChoice(a, "opt_v3_ponte", cid())
        val j = calibrated.journey!!
        assertEquals(listOf(CardAbilityId.ALVORADA_DUPLA), j.loanedBridges)
        assertEquals(JourneyBalance.REST_BRIDGE_BONUS_FIXED, j.restBridgeBonus)
        assertEquals("a Ponte escolhida não troca sozinha", CardAbilityId.PONTE_FLAMEJANTE, j.bridgeAbility)
        // A cura do ato 3 é só a do level up: a opção não cura nada por conta própria.
        assertEquals(JourneyPhase.PERK_PICK, j.phase)
        assertEquals(minOf(calibrated.rhenMaxHp, hp.first + JourneyBalance.RHEN_HP_PER_LEVEL), calibrated.rhenHp)
        assertEquals(minOf(calibrated.ilsaMaxHp, hp.second + JourneyBalance.ILSA_HP_PER_LEVEL), calibrated.ilsaHp)
        val perkFree = closeAct(calibrated)
        // Selecionável no deck do ato 4 e usada na luta.
        val deck = AdventureEngine.commitChoice(perkFree, "opt_v4_executor", cid()).let {
            AdventureEngine.commitChoice(it, JourneyDirector.LOAN_PREFIX + it.journey!!.pendingLoanCandidates.first().code, cid())
        }
        assertEquals(JourneyPhase.DECK, deck.journey!!.phase)
        assertTrue(CardAbilityId.ALVORADA_DUPLA in JourneyDirector.availableBridges(deck))
        assertTrue(JourneyDirector.validateBridge(deck, CardAbilityId.ALVORADA_DUPLA).isEmpty())
        assertEquals(CardAbilityId.PONTE_FLAMEJANTE, JourneyDirector.effectiveBridge(deck))
        val chosen = JourneyDirector.selectBridge(deck, CardAbilityId.ALVORADA_DUPLA, cid())
        assertEquals(CardAbilityId.ALVORADA_DUPLA, chosen.journey!!.bridgeAbility)
        val fight = AdventureEngine.commitChoice(chosen, JourneyDirector.OPT_DECK_CONFIRM, cid())
        for (h in HeroId.entries) {
            val hs = fight.activeCombat!!.hero(h)
            val bridges = (hs.hand.flatMap { it.members } + hs.drawPile + hs.discardPile).filter { it.cardType == CardType.BRIDGE }
            assertEquals(3, bridges.size)
            assertTrue(bridges.all { it.abilityId == CardAbilityId.ALVORADA_DUPLA })
        }
        // Nunca na coleção.
        assertEquals(create(seed = 12L).journey!!.owned, fight.journey!!.owned)
    }

    @Test fun thePresenteCalibrationIsUnchanged() {
        val ponte = world.act(2).options.single { it.optionId == "opt_j3_ponte" }
        assertEquals(listOf(br.com.ressonancia.core.content.JourneyConsequence.Heal(full = false), br.com.ressonancia.core.content.JourneyConsequence.BridgeBonus), ponte.consequences)
        assertTrue(volteria.act(2).options.single { it.optionId == "opt_v3_ponte" }.consequences.none { it is br.com.ressonancia.core.content.JourneyConsequence.Heal })
    }

    // ---------------------------------------------------------------- B5.12: orçamento

    @Test fun theVolteriaKeysHaveTheirOwnValuesAndThePresenteKeepsItsBudget() {
        val byVariant = AchievementCatalogue.volteria.filter { !AchievementCatalogue.isVisit(it) }.associate { "${it.siteId}:${it.variantId}:${it.kind}" to it.amount }
        assertEquals(10, byVariant["vila:mercado:FIGHT"]); assertEquals(10, byVariant["vila:sinal:FIGHT"])
        assertEquals(10, byVariant["ponte_brasas:bonde:FIGHT"]); assertEquals(10, byVariant["ponte_brasas:bonde:BONUS"])
        assertEquals(25, byVariant["ruinas_sentinela:executor:FIGHT"])
        assertEquals(35, byVariant["sino:aurora:FIGHT"]); assertEquals(30, byVariant["sino:final_aurora:ENDING"])
        val echoes = AchievementCatalogue.volteria.filter { it.kind == AchievementKind.SCENE && !AchievementCatalogue.isVisit(it) }
        assertEquals(5, echoes.size)
        assertTrue(echoes.all { it.amount == CollectionCatalogue.VOLTERIA_REWARD_ECHO_SCENE && it.amount == 5 })
        assertTrue(AchievementCatalogue.volteria.filter { AchievementCatalogue.isVisit(it) }.all { it.amount == 0 })
        assertEquals(155, AchievementCatalogue.budget(EraCatalogue.FUTURO_VOLTERIA))
        assertEquals(13, AchievementCatalogue.eraCards(EraCatalogue.FUTURO_VOLTERIA).size)
        assertEquals(RulesetCatalogue.volteriaAbilities, AchievementCatalogue.eraCards(EraCatalogue.FUTURO_VOLTERIA).toSet())
        assertEquals(520, AchievementCatalogue.eraCardCost(EraCatalogue.FUTURO_VOLTERIA))
        // O Presente: P e C de antes.
        assertEquals(90, AchievementCatalogue.budget(EraCatalogue.PRESENTE))
        assertEquals(260, AchievementCatalogue.shopCost())
        // A prévia de Voltéria continua sem prometer Diamantes (era sem pagamento), e os valores do Presente são os de sempre.
        assertEquals(CollectionCatalogue.REWARD_COMMON, CollectionCatalogue.rewardFor(VictoryRewardKind.COMMON, EraCatalogue.PRESENTE))
        assertEquals(CollectionCatalogue.VOLTERIA_REWARD_BOSS, CollectionCatalogue.rewardFor(VictoryRewardKind.BOSS, EraCatalogue.FUTURO_VOLTERIA))
    }

    // ---------------------------------------------------------------- B5.14: P8

    @Test fun thePresenteRecordsItsVisitMarksWorthZeroAndKeepsP90() {
        for (site in SiteCatalogue.sites) {
            val key = AchievementCatalogue.visitKeyOf(EraCatalogue.PRESENTE, site.id)
            if (site.inEra(EraCatalogue.PRESENTE) == null) assertNull(site.id, key)
            else {
                assertEquals("ach:presente:${site.id}:visita:SCENE", key)
                assertEquals(0, AchievementCatalogue.byKey(key!!)!!.amount)
            }
        }
        assertEquals(90, AchievementCatalogue.budget(EraCatalogue.PRESENTE))
        // A Ponte das Brasas feita pelo Pântano fica "vista" ao confirmar a escolha do ato.
        var a = closeAct(win(toFight(create(definition = world), "opt_j1_vila")))
        a = AdventureEngine.commitChoice(a, "opt_j2_pantano", cid())
        val seen = CodexRules.seenKeys(a)
        assertTrue(seen.toString(), "ach:presente:ponte_brasas:visita:SCENE" in seen)
        assertTrue("ach:presente:vila:visita:SCENE" in seen)
        // A marca não paga e o Presente não grava chave de luta como "vista" (ela é paga).
        val paid = PlayerCollection().redeemKey("ach:presente:ponte_brasas:visita:SCENE")
        assertEquals(0, paid.granted); assertNull(paid.line)
        assertTrue(seen.none { it.endsWith(":FIGHT") })
    }

    // ---------------------------------------------------------------- B5.13: resgate por chave

    /** Uma tabela de eras de teste com Voltéria pagante (o catálogo real não muda). */
    private val volteriaPays = EraCatalogue.payabilityOf(EraCatalogue.eras.map { if (it.id == EraCatalogue.FUTURO_VOLTERIA) it.copy(payable = true) else it })

    @Test fun aKeyIsCreditedOnceByKeyWhenItsEraPays() {
        val key = AchievementCatalogue.keyOf(EraCatalogue.FUTURO_VOLTERIA, SiteCatalogue.VILA, "mercado", AchievementKind.FIGHT)
        // Com o catálogo real (Voltéria sem pagamento), nada.
        val dormant = PlayerCollection(diamonds = 3).redeemKey(key)
        assertEquals(0, dormant.granted); assertNull(dormant.line); assertEquals(PlayerCollection(diamonds = 3), dormant.collection)
        // Pagante: crédito, marca de resgate e a linha do livro-razão, num passo.
        val once = PlayerCollection(diamonds = 3).redeemKey(key, volteriaPays)
        assertEquals(10, once.granted)
        assertEquals(13, once.collection.diamonds)
        assertTrue(once.collection.isRedeemed(key))
        assertEquals(key, once.line!!.entryId)
        assertEquals(10, once.line!!.amount)
        // Idempotente: a segunda chamada não paga nem gera linha.
        val twice = once.collection.redeemKey(key, volteriaPays)
        assertEquals(0, twice.granted); assertNull(twice.line); assertEquals(once.collection, twice.collection)
        val batch = PlayerCollection().redeemKeys(listOf(key, key), volteriaPays)
        assertEquals(10, batch.granted); assertEquals(1, batch.lines.size)
        // Marca de visita (valor 0), chave avulsa e chave desconhecida: nada.
        for (k in listOf(AchievementCatalogue.visitKeyOf(EraCatalogue.FUTURO_VOLTERIA, SiteCatalogue.OFICINA_MAIA)!!,
            AchievementCatalogue.ONEOFF_PREFIX + AchievementCatalogue.ONEOFF_FIRST_KAEL_VICTORY, "ach:futuro_volteria:nada:nada:FIGHT")) {
            val r = PlayerCollection().redeemKey(k, volteriaPays)
            assertEquals(k, 0, r.granted); assertNull(k, r.line); assertEquals(PlayerCollection(), r.collection)
        }
        // A chave de eco (SCENE de eco) paga pelo resgate por chave: nenhum evento de recompensa a paga.
        val echo = AchievementCatalogue.volteria.first { it.kind == AchievementKind.SCENE && !AchievementCatalogue.isVisit(it) }
        assertEquals(CollectionCatalogue.VOLTERIA_REWARD_ECHO_SCENE, PlayerCollection().redeemKey(echo.key, volteriaPays).granted)
    }

    @Test fun fightThenCreditAndCreditThenFightPayOnce() {
        val event = JourneyRewardEvent("journey:v:1:act1:mercado", VictoryRewardKind.COMMON)
        val key = AchievementCatalogue.keyFor(event, volteria)!!.key
        // Luta paga e depois crédito.
        val fought = PlayerCollection().grantDiscovery(event, volteria, volteriaPays)
        assertEquals(10, fought.granted)
        val thenCredit = fought.collection.redeemKey(key, volteriaPays)
        assertEquals(0, thenCredit.granted); assertNull(thenCredit.line)
        assertEquals(10, thenCredit.collection.diamonds)
        // Crédito e depois luta.
        val credited = PlayerCollection().redeemKey(key, volteriaPays)
        assertEquals(10, credited.granted)
        val thenFight = credited.collection.applyRewardEvents(listOf(event), volteria, volteriaPays)
        assertEquals(0, thenFight.granted); assertTrue(thenFight.paid.isEmpty())
        assertEquals(10, thenFight.collection.diamonds)
        assertEquals("as duas ordens chegam ao mesmo perfil", thenCredit.collection, thenFight.collection)
        // A tela de descoberta lê a chave como paga.
        val d = credited.collection.discoveryOf(event, volteria, volteriaPays)
        assertTrue(d.alreadyRedeemed); assertTrue(d.eraPays); assertEquals(0, d.payable)
        // Com o catálogo real a luta de Voltéria continua sem pagar.
        assertEquals(0, PlayerCollection().grantDiscovery(event, volteria).granted)
        assertTrue(Era(EraCatalogue.FUTURO_VOLTERIA, 1, null).payable)
        assertFalse(EraCatalogue.isPayable(EraCatalogue.FUTURO_VOLTERIA))
    }

    @Test fun theRetroactiveCreditOfAWholeVolteriaCodexPaysTheBudgetOnce() {
        // Toda chave de Voltéria em codexSeen, resgatada por chave: paga P(volteria) exatamente, uma vez.
        val keys = AchievementCatalogue.volteria.map { it.key }
        val first = PlayerCollection().redeemKeys(keys, volteriaPays)
        assertEquals(AchievementCatalogue.budget(EraCatalogue.FUTURO_VOLTERIA), first.granted)
        assertEquals(AchievementCatalogue.volteria.count { it.amount > 0 }, first.lines.size)
        assertEquals(first.lines.map { it.entryId }, first.lines.map { it.entryId }.distinct())
        assertEquals(0, first.collection.redeemKeys(keys, volteriaPays).granted)
        assertNotNull(first.collection)
    }
}

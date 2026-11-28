package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.JourneyAct
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyConsequence
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.JourneyOption
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.VictoryRewardKind
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.DeckPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.OwnedPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.Scenario
import br.com.ressonancia.core.playtest.Profile
import br.com.ressonancia.core.rules.DamageAndEffectsRules
import br.com.ressonancia.core.rules.GameEngine
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 0.3.0 journey engine (5.0-J.1): flow, level-up, blessings, loans, decks, rewards, determinism and saves. */
class JourneyEngineTest {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private val jsonLean = Json { encodeDefaults = false; ignoreUnknownKeys = true }
    private var n = 0
    private fun cid() = "t_${n++}"

    // ---------------------------------------------------------------- scripted flow helpers

    private fun newJourney(seed: Long = 1L, mode: GameMode = GameMode.SOLO_BOT, owned: Map<HeroId, Set<CardAbilityId>>? = null, def: JourneyDefinition = JourneyCatalogue.world1) =
        AdventureEngine.createNewJourney("t_$seed", "s_$seed", seed, mode, HeroId.RHEN, def, owned = owned)

    private fun commit(a: AdventureState, option: String) = AdventureEngine.commitChoice(a, option, cid())

    /** The fight is won without playing it (state surgery is allowed in a test): the engine then confirms it like a real victory. */
    private fun win(a: AdventureState, rhenHp: Int? = null, ilsaHp: Int? = null): AdventureState {
        val c = a.activeCombat!!
        val won = c.copy(phase = CombatPhase.VICTORY, rhen = c.rhen.copy(hp = rhenHp ?: c.rhen.hp), ilsa = c.ilsa.copy(hp = ilsaHp ?: c.ilsa.hp))
        return AdventureEngine.confirmCombatVictoryAndAdvance(a.copy(activeCombat = won), cid())
    }

    /** Plays the rest of the current act with the default decisions (first loan, merchant done, deck confirm, fight won, first non-Vida blessing). */
    private fun finishAct(start: AdventureState, pickPerk: (List<JourneyPerkId>) -> JourneyPerkId = { o -> o.first { it != JourneyPerkId.VIDA_MAXIMA } }): AdventureState {
        var a = start
        val act = a.journey!!.actIndex
        while (a.journey!!.actIndex == act && a.journey!!.phase != JourneyPhase.FINISHED) {
            val j = a.journey!!
            a = when (j.phase) {
                JourneyPhase.LOAN_PICK -> commit(a, JourneyDirector.LOAN_PREFIX + j.pendingLoanCandidates.first().code)
                JourneyPhase.MERCHANT -> commit(a, JourneyDirector.OPT_MERCHANT_DONE)
                JourneyPhase.DECK -> commit(a, JourneyDirector.OPT_DECK_CONFIRM)
                JourneyPhase.COMBAT -> win(a)
                JourneyPhase.PERK_PICK -> commit(a, JourneyDirector.PERK_PREFIX + pickPerk(j.pendingPerkOffer).code)
                else -> error("fase inesperada ${j.phase}")
            }
        }
        return a
    }

    private fun playAct(a: AdventureState, optionId: String, pickPerk: (List<JourneyPerkId>) -> JourneyPerkId = { o -> o.first { it != JourneyPerkId.VIDA_MAXIMA } }) =
        finishAct(commit(a, optionId), pickPerk)

    private val world1Path = listOf("opt_j1_vila", "opt_j2_caravana", "opt_j3_descansar", "opt_j4_ravinas")

    private fun atKaelGate(path: List<String> = world1Path, seed: Long = 1L): AdventureState =
        path.fold(newJourney(seed)) { a, o -> playAct(a, o) }

    // ---------------------------------------------------------------- end to end

    @Test fun world1PlaysEndToEndSoloAndDuoOver50SeedsWithoutViolations() {
        val scenarios = listOf(GameMode.SOLO_BOT, GameMode.LOCAL_DUO).flatMap { mode ->
            listOf(
                Scenario(Profile.BOT to Profile.BOT, mode, DeckPolicy.DEFAULT, OwnedPolicy.BASE),
                Scenario(Profile.BOT to Profile.BOT, mode, DeckPolicy.RANDOM, OwnedPolicy.ALL)
            )
        }
        val results = JourneyPlaytestHarness.run(scenarios, seeds = 50, seedStart = 1L, threads = 4)
        assertEquals(200, results.size)
        val violations = results.flatMap { it.violations }
        assertTrue("violações: ${violations.take(5)}", violations.isEmpty())
        val unfinished = results.filterNot { it.completed }
        assertTrue("jornadas sem terminar: ${unfinished.take(3).map { "${it.scenario.label}#${it.seed}" }}", unfinished.isEmpty())
        // every route of the first world is reached by someone
        val taken = results.flatMap { it.finalAdventure.journey!!.choices.map { c -> c.optionId } }.toSet()
        // (0.5.0: options that only exist with Provas, like "Decifrar os selos", are not offered here: these journeys are the 0.3.0 ones.)
        val routes = JourneyCatalogue.world1.acts.flatMap { a -> a.options.filter { it.visibleWith(false) }.map { it.optionId } }
        assertTrue("opções nunca escolhidas: ${routes - taken}", taken.containsAll(routes))
        assertTrue("opção só com Provas apareceu numa jornada sem Provas", "opt_j4_selos" !in taken)
    }

    @Test fun sameSeedSameDigestAndDifferentSeedsDiffer() {
        val sc = Scenario(Profile.BOT to Profile.BOT, GameMode.LOCAL_DUO, DeckPolicy.RANDOM, OwnedPolicy.ALL)
        val a = JourneyPlaytestHarness.runJourney(7L, sc)
        val b = JourneyPlaytestHarness.runJourney(7L, sc)
        assertEquals(a.digest, b.digest)
        assertEquals(a.finalAdventure, b.finalAdventure)
        assertNotEquals(a.digest, JourneyPlaytestHarness.runJourney(8L, sc).digest)
    }

    @Test fun reloadingTheSaveBeforeEveryStepDoesNotChangeTheJourney() {
        for (mode in GameMode.entries) {
            val sc = Scenario(Profile.BOT to Profile.BOT, mode, DeckPolicy.RANDOM, OwnedPolicy.ALL)
            for (seed in 1L..6L) {
                val direct = JourneyPlaytestHarness.runJourney(seed, sc)
                val reloaded = JourneyPlaytestHarness.runJourney(seed, sc, roundTrip = true)
                assertEquals("${sc.label}#$seed", direct.digest, reloaded.digest)
                assertTrue(reloaded.violations.isEmpty())
            }
        }
    }

    private fun synthetic(id: String, acts: Int): JourneyDefinition {
        fun wolves(n: Int, key: String) = JourneyConsequence.Combat(key, List(n) { EnemyKind.ECO_LOBO }, VictoryRewardKind.COMMON, "Matilha $key")
        val list = (1..acts).map { i ->
            when {
                i == acts -> JourneyAct("final", "Final", "O fim.", listOf(
                    JourneyOption("opt_${id}_final", "Enfrentar a guarda", "A última luta.", listOf(
                        JourneyConsequence.Combat("final", listOf(EnemyKind.SENTINELA_ANCESTRAL, EnemyKind.ECO_LOBO), VictoryRewardKind.ELITE, "Guarda final")
                    ))
                ))
                i % 3 == 2 -> JourneyAct("descanso$i", "Descanso $i", "Fôlego.", listOf(
                    JourneyOption("opt_${id}_full$i", "Descansar", "Tudo.", listOf(JourneyConsequence.Heal(true))),
                    JourneyOption("opt_${id}_shop$i", "Mercador", "Loja.", listOf(JourneyConsequence.Heal(false), JourneyConsequence.OpenMerchant)),
                    JourneyOption("opt_${id}_swamp$i", "Pântano", "Lama.", listOf(
                        JourneyConsequence.HpLossPct(10), JourneyConsequence.LoanChoice(listOf(CardAbilityId.BRADO_RUBRO, CardAbilityId.GEADA_PROTETORA))
                    ))
                ))
                else -> JourneyAct("ato$i", "Ato $i", "Luta $i.", listOf(
                    JourneyOption("opt_${id}_a$i", "Lobos", "Dois.", listOf(wolves(2, "a$i"))),
                    JourneyOption("opt_${id}_b$i", "Muitos lobos", "Três.", listOf(wolves(3, "b$i"), JourneyConsequence.BonusReward("b$i", VictoryRewardKind.CARAVAN)))
                ))
            }
        }
        return JourneyDefinition(id, "Sintética $acts atos", list)
    }

    @Test fun syntheticThreeAndSixActJourneysPlayToTheEnd() {
        for (acts in listOf(3, 6)) {
            val def = synthetic("sint$acts", acts)
            for (mode in GameMode.entries) for (seed in 1L..8L) {
                val r = JourneyPlaytestHarness.runJourney(seed, Scenario(Profile.BOT to Profile.BOT, mode, DeckPolicy.RANDOM, OwnedPolicy.ALL), def)
                assertTrue("$acts atos $mode #$seed: ${r.violations.take(3)}", r.violations.isEmpty())
                assertTrue("$acts atos $mode #$seed não terminou", r.completed)
                val j = r.finalAdventure.journey!!
                assertEquals(acts - 1, j.perks.size)
                assertEquals(acts, j.choices.size)
                assertEquals(80 + (acts - 1) * 10 + (if (JourneyPerkId.VIDA_MAXIMA in j.perks) 6 else 0), r.finalAdventure.rhenMaxHp)
            }
        }
    }

    @Test fun definitionsAcceptThreeToSixActsOnly() {
        val one = synthetic("x", 3).acts.first()
        for (bad in listOf(2, 7)) {
            val ex = runCatching { JourneyDefinition("bad$bad", "Ruim", List(bad) { one }) }.exceptionOrNull()
            assertTrue("$bad atos devia recusar", ex is IllegalArgumentException)
        }
        for (ok in 3..6) JourneyDefinition("ok$ok", "Bom", List(ok) { i -> one.copy(options = one.options.map { it.copy(optionId = "${it.optionId}_$i") }) })
    }

    // ---------------------------------------------------------------- level-up, blessings

    @Test fun levelUpRaisesVidaMaxAndHealsByTheGain() {
        var a = newJourney()
        assertEquals(80 to 60, a.rhenMaxHp to a.ilsaMaxHp)
        a = commit(a, "opt_j1_vila")
        assertEquals(JourneyPhase.DECK, a.journey!!.phase)
        a = commit(a, JourneyDirector.OPT_DECK_CONFIRM)
        assertEquals(JourneyPhase.COMBAT, a.journey!!.phase)
        a = win(a, rhenHp = 50, ilsaHp = 30)
        assertEquals(JourneyPhase.PERK_PICK, a.journey!!.phase)
        assertEquals(90 to 68, a.rhenMaxHp to a.ilsaMaxHp)
        assertEquals("cura = ganho", 60 to 38, a.rhenHp to a.ilsaHp)
        assertEquals(LevelUpRecord(2, 10, 8), a.journey!!.lastLevelUp)
        assertEquals(2, a.journey!!.level)
        assertEquals(0, a.journey!!.actIndex)
        a = commit(a, JourneyDirector.PERK_PREFIX + a.journey!!.pendingPerkOffer.first { it != JourneyPerkId.VIDA_MAXIMA }.code)
        assertEquals(1, a.journey!!.actIndex)
        assertEquals(JourneyPhase.SCENE, a.journey!!.phase)
        assertEquals(2, a.journey!!.level)
    }

    @Test fun levelFiveHeroesHave120And92AndNoLevelUpAfterTheLastAct() {
        val gate = atKaelGate()
        assertEquals(120 to 92, gate.rhenMaxHp to gate.ilsaMaxHp)
        assertEquals(4, gate.journey!!.perks.size)
        assertEquals(5, gate.journey!!.level)
        val end = finishAct(commit(gate, "opt_j5_kael"))
        assertEquals(JourneyPhase.FINISHED, end.journey!!.phase)
        assertEquals(AdventureNodeId.JOURNEY_END, end.currentNode)
        assertEquals(120 to 92, end.rhenMaxHp to end.ilsaMaxHp)
        assertNull(end.activeCombat)
    }

    @Test fun vidaMaximaBlessingAddsSixAndHealsSix() {
        var a = commit(newJourney(), "opt_j1_vila")
        a = commit(a, JourneyDirector.OPT_DECK_CONFIRM)
        a = win(a, rhenHp = 40, ilsaHp = 40)
        // force the blessing into the offer to test its effect
        a = a.copy(journey = a.journey!!.copy(pendingPerkOffer = listOf(JourneyPerkId.VIDA_MAXIMA, JourneyPerkId.DANO_RHEN, JourneyPerkId.GUARDA_INICIAL)))
        val before = a.rhenHp to a.ilsaHp
        a = commit(a, JourneyDirector.PERK_PREFIX + JourneyPerkId.VIDA_MAXIMA.code)
        assertEquals(96 to 74, a.rhenMaxHp to a.ilsaMaxHp)
        assertEquals(before.first + 6 to before.second + 6, a.rhenHp to a.ilsaHp)
    }

    @Test fun perkOfferIsDeterministicDistinctAndNeverRepeatsATakenPerk() {
        val offers = mutableSetOf<List<JourneyPerkId>>()
        for (seed in 1L..40L) {
            val x = JourneyBalance.offerPerks(seed, 0, emptyList())
            assertEquals(x, JourneyBalance.offerPerks(seed, 0, emptyList()))
            assertEquals(3, x.size)
            assertEquals(3, x.distinct().size)
            offers += x
            val taken = x.take(2)
            val next = JourneyBalance.offerPerks(seed, 1, taken)
            assertTrue(next.none { it in taken })
            assertEquals(3, next.size)
        }
        assertTrue("a oferta devia variar com a seed", offers.size > 5)
        // the same offer reaches the state, and a replay of the same journey sees the same three
        fun offerOf(seed: Long): List<JourneyPerkId> {
            var a = commit(newJourney(seed), "opt_j1_vila")
            a = commit(a, JourneyDirector.OPT_DECK_CONFIRM)
            return win(a).journey!!.pendingPerkOffer
        }
        assertEquals(offerOf(5L), offerOf(5L))
        assertEquals(JourneyBalance.offerPerks(5L, 0, emptyList()), offerOf(5L))
        assertEquals(listOf("Vida máx.").size, 1)
    }

    @Test fun everyPerkIsDescribedOnceWithItsNumbersAndTheCatalogueCoversTheEnum() {
        assertEquals(JourneyPerkId.entries.toSet(), JourneyBalance.perks.map { it.id }.toSet())
        assertTrue(JourneyBalance.perks.all { it.namePt.isNotBlank() && it.descriptionPt.isNotBlank() })
        // 0.5.0: "Martelo e Bigorna" (dano_dupla) became a duo trigger, so it is cooperative too.
        assertEquals(setOf(JourneyPerkId.DANO_DUPLA, JourneyPerkId.DUPLA_GELO_E_BRASA, JourneyPerkId.DUPLA_PONTE_PROTETORA), JourneyBalance.perks.filter { it.cooperative }.map { it.id }.toSet())
    }

    @Test fun duoPerkVoteFollowsTheNarrativeLeaderAndSoloPicksDirectly() {
        var a = commit(newJourney(mode = GameMode.LOCAL_DUO), "opt_j1_vila") // commit path works for a duo adventure too
        a = commit(a, JourneyDirector.OPT_DECK_CONFIRM)
        a = win(a)
        val offer = a.journey!!.pendingPerkOffer
        val leader = a.narrativeLeader
        val first = a.duoVoteState.currentVoter
        val optA = JourneyDirector.PERK_PREFIX + offer[0].code
        val optB = JourneyDirector.PERK_PREFIX + offer[1].code
        a = AdventureEngine.submitDuoSceneVote(a, first, optA, cid())
        assertTrue(a.duoVoteState.awaitingPassDeviceForVote)
        a = AdventureEngine.unlockDuoVotePassScreen(a)
        a = AdventureEngine.submitDuoSceneVote(a, first.partner(), optB, cid())
        val leaderVote = if (leader == first) offer[0] else offer[1]
        assertEquals(listOf(leaderVote), a.journey!!.perks)
        assertEquals(leader.partner(), a.narrativeLeader)
        assertEquals(1, a.journey!!.actIndex)
    }

    // ---------------------------------------------------------------- act consequences

    @Test fun swampCostsFifteenPercentAndLoansOneCardOfTwo() {
        var a = playAct(newJourney(), "opt_j1_vila")
        val rhen = a.rhenHp; val ilsa = a.ilsaHp
        a = commit(a, "opt_j2_pantano")
        assertEquals(JourneyPhase.LOAN_PICK, a.journey!!.phase)
        assertEquals(rhen - a.rhenMaxHp * 15 / 100, a.rhenHp)
        assertEquals(ilsa - a.ilsaMaxHp * 15 / 100, a.ilsaHp)
        assertEquals(setOf(CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.NEVASCA_FINA), a.journey!!.pendingLoanCandidates.toSet())
        val scene = AdventureEngine.currentValidatedScene(a)
        assertEquals(2, scene.options.size)
        a = commit(a, JourneyDirector.LOAN_PREFIX + CardAbilityId.NEVASCA_FINA.code)
        assertEquals(mapOf(HeroId.ILSA to listOf(CardAbilityId.NEVASCA_FINA)), a.journey!!.loaned)
        assertEquals(JourneyPhase.PERK_PICK, a.journey!!.phase) // no fight in the swamp
        assertTrue(a.journey!!.rewardEvents.none { it.kind == VictoryRewardKind.CARAVAN })
    }

    @Test fun loanCandidatesAlreadyOwnedAreDroppedAndAnEmptyLoanIsSkipped() {
        val ownsOne = HeroId.entries.associateWith { CollectionCatalogue.baseAbilities(it).toSet() } + (HeroId.RHEN to (CollectionCatalogue.baseAbilities(HeroId.RHEN).toSet() + CardAbilityId.LAMINA_ASCENDENTE))
        var a = playAct(newJourney(owned = ownsOne), "opt_j1_vila")
        a = commit(a, "opt_j2_pantano")
        assertEquals(listOf(CardAbilityId.NEVASCA_FINA), a.journey!!.pendingLoanCandidates)
        val ownsBoth = HeroId.entries.associateWith { CollectionCatalogue.ownedAbilities(it).toSet() }
        var b = playAct(newJourney(owned = ownsBoth), "opt_j1_vila")
        b = commit(b, "opt_j2_pantano")
        assertEquals(JourneyPhase.PERK_PICK, b.journey!!.phase)
        assertTrue(b.journey!!.loaned.isEmpty())
    }

    @Test fun restOptionsFullPartialBridgeAndMerchant() {
        val low = playAct(newJourney(), "opt_j1_vila").let { it.copy(rhenHp = 10, ilsaHp = 0) }
        val atCamp = playAct(low, "opt_j2_caravana").let { it.copy(rhenHp = 10, ilsaHp = 0) }
        // an act without a fight ends right away: the level-up (+10/+8 Vida máx., healed by the gain) follows the rest
        val full = commit(atCamp, "opt_j3_descansar")
        assertEquals(atCamp.rhenMaxHp + 10 to atCamp.ilsaMaxHp + 8, full.rhenMaxHp to full.ilsaMaxHp)
        assertEquals(full.rhenMaxHp to full.ilsaMaxHp, full.rhenHp to full.ilsaHp)
        val ponte = commit(atCamp, "opt_j3_ponte")
        assertEquals(10 + atCamp.rhenMaxHp * 40 / 100 + 10, ponte.rhenHp)
        assertEquals(0 + atCamp.ilsaMaxHp * 40 / 100 + 8, ponte.ilsaHp)
        assertEquals(JourneyBalance.REST_BRIDGE_BONUS_FIXED, ponte.journey!!.restBridgeBonus)
        val shop = commit(atCamp, "opt_j3_mercador")
        assertEquals(JourneyPhase.MERCHANT, shop.journey!!.phase)
        assertTrue(shop.journey!!.merchantPending)
        assertEquals("a loja abre antes do fim do ato (sem subir de nível ainda)", 10 + atCamp.rhenMaxHp * 40 / 100, shop.rhenHp)
        assertEquals(atCamp.rhenMaxHp, shop.rhenMaxHp)
        val after = commit(shop, JourneyDirector.OPT_MERCHANT_DONE)
        assertEquals(JourneyPhase.PERK_PICK, after.journey!!.phase)
        assertFalse(after.journey!!.merchantPending)
    }

    @Test fun bridgeBonusAndStartingBlessingsReachTheFightAndStayAfterARetry() {
        var a = playAct(newJourney(), "opt_j1_vila")
        a = playAct(a, "opt_j2_caravana")
        a = commit(a, "opt_j3_ponte")
        a = a.copy(journey = a.journey!!.copy(pendingPerkOffer = listOf(JourneyPerkId.PONTE_FORTE, JourneyPerkId.GUARDA_INICIAL, JourneyPerkId.CENTELHA_INICIAL)))
        a = commit(a, JourneyDirector.PERK_PREFIX + JourneyPerkId.PONTE_FORTE.code)
        a = a.copy(journey = a.journey!!.copy(perks = a.journey!!.perks + listOf(JourneyPerkId.GUARDA_INICIAL, JourneyPerkId.CENTELHA_INICIAL)))
        a = commit(commit(a, "opt_j4_ravinas"), JourneyDirector.OPT_DECK_CONFIRM)
        val c = a.activeCombat!!
        assertEquals(JourneyBalance.REST_BRIDGE_BONUS_FIXED + JourneyBalance.PERK_BRIDGE_FIXED, c.bridgeBonusDamageFixed)
        for (h in HeroId.entries) {
            assertEquals(JourneyBalance.PERK_START_GUARD, c.hero(h).guard)
            assertEquals(JourneyBalance.PERK_START_SPARKS, c.hero(h).sparks)
        }
        val retried = AdventureEngine.retryCurrentCombatWithFullHp(a, cid()).activeCombat!!
        assertEquals(c.bridgeBonusDamageFixed, retried.bridgeBonusDamageFixed)
        for (h in HeroId.entries) { assertEquals(JourneyBalance.PERK_START_GUARD, retried.hero(h).guard); assertEquals(1, retried.hero(h).sparks) }
        assertEquals(c.modifiers, retried.modifiers)
    }

    @Test fun kaelOpeningChargeFollowsTheRoutes() {
        fun kaelCharge(a1: String, a4: String): Int {
            val gate = playAct(playAct(playAct(playAct(newJourney(), a1), "opt_j2_caravana"), "opt_j3_descansar"), a4)
            val fight = commit(commit(gate, "opt_j5_kael"), JourneyDirector.OPT_DECK_CONFIRM)
            return fight.activeCombat!!.enemies.single().charge
        }
        assertEquals(1, kaelCharge("opt_j1_vila", "opt_j4_sentinela"))
        assertEquals(0, kaelCharge("opt_j1_rastros", "opt_j4_sentinela"))
        assertEquals(2, kaelCharge("opt_j1_vila", "opt_j4_ravinas"))
        assertEquals(1, kaelCharge("opt_j1_rastros", "opt_j4_ravinas"))
        // the retry of Kael reopens like the first fight
        val gate = atKaelGate(listOf("opt_j1_vila", "opt_j2_caravana", "opt_j3_descansar", "opt_j4_ravinas"))
        val k = commit(commit(gate, "opt_j5_kael"), JourneyDirector.OPT_DECK_CONFIRM)
        assertEquals(2, AdventureEngine.retryCurrentCombatWithFullHp(k, cid()).activeCombat!!.enemies.single().charge)
    }

    @Test fun enemiesScaleByActLevelWithExplicitNumbers() {
        // act 1 (level 1), act 2 (level 2) and the elite of act 4 (level 4) read the table
        var a = commit(newJourney(), "opt_j1_vila"); a = commit(a, JourneyDirector.OPT_DECK_CONFIRM)
        val s1 = JourneyBalance.enemyScale(1)
        assertEquals(listOf(s1.ecoLoboMaxHp, s1.ecoLoboMaxHp), a.activeCombat!!.enemies.map { it.maxHp })
        a = finishAct(a)
        a = commit(a, "opt_j2_caravana"); a = commit(a, JourneyDirector.OPT_DECK_CONFIRM)
        val s2 = JourneyBalance.enemyScale(2)
        assertEquals(List(3) { s2.ecoLoboMaxHp }, a.activeCombat!!.enemies.map { it.maxHp })
        assertEquals(s2.ecoLoboBiteDamage, RulesetCatalogue.configFor(a.activeCombat!!).ecoLoboBiteDamage)
        a = finishAct(a)
        a = playAct(a, "opt_j3_descansar")
        a = commit(a, "opt_j4_sentinela"); a = commit(a, JourneyDirector.LOAN_PREFIX + a.journey!!.pendingLoanCandidates.first().code)
        a = commit(a, JourneyDirector.OPT_DECK_CONFIRM)
        val ancestral = a.activeCombat!!.enemies.first()
        assertEquals(EnemyKind.SENTINELA_ANCESTRAL, ancestral.kind)
        assertEquals(JourneyBalance.enemyScale(4).ancestralMaxHp, ancestral.maxHp)
        assertTrue(ancestral.kind.isBossOrElite)
        assertEquals(EnemyKind.ECO_LOBO, a.activeCombat!!.enemies[1].kind)
        assertEquals("elite: 10 Diamantes", VictoryRewardKind.ELITE, JourneyDirector.currentOption(a)!!.combat!!.reward)
    }

    @Test fun kaelBossNumbersAndPhaseTwoThresholdAgreeAtEveryLevel() {
        val gate = atKaelGate()
        val k = commit(commit(gate, "opt_j5_kael"), JourneyDirector.OPT_DECK_CONFIRM).activeCombat!!
        val kael = k.enemies.single()
        val cfg = RulesetCatalogue.configFor(k)
        assertEquals(JourneyBalance.kaelLevel5.maxHp, kael.maxHp)
        assertEquals(kael.maxHp / 2, cfg.kaelPhase2ThresholdHp)
        assertEquals(cfg.kaelMaxHp, kael.maxHp)
        assertFalse(kael.isPhase2)
        assertTrue(kael.copy(hp = cfg.kaelPhase2ThresholdHp).isPhase2)
        assertFalse(kael.copy(hp = cfg.kaelPhase2ThresholdHp + 1).isPhase2)
        for (level in 1..8) {
            val c = JourneyBalance.levelConfig(RulesetCatalogue.journeyRuleset, level)
            assertEquals("limiar da Fase 2 no nível $level", c.kaelMaxHp / 2, c.kaelPhase2ThresholdHp)
        }
        assertEquals(RulesetCatalogue.journeyRuleset.kaelMaxHp / 2, RulesetCatalogue.journeyRuleset.kaelPhase2ThresholdHp)
        assertTrue(AdventureEngine.currentValidatedScene(gate).options.single().mechanicalConsequencePt.contains("Fase 2 aos ${cfg.kaelPhase2ThresholdHp}"))
    }

    @Test fun sentinelaAncestralHasItsOwnCycleAndSpecial() {
        val gate = atKaelGate(listOf("opt_j1_vila", "opt_j2_caravana", "opt_j3_descansar", "opt_j4_sentinela"), seed = 3L)
        // rebuild a fight against the elite
        var a = playAct(playAct(playAct(newJourney(3L), "opt_j1_vila"), "opt_j2_caravana"), "opt_j3_descansar")
        a = commit(a, "opt_j4_sentinela"); a = commit(a, JourneyDirector.LOAN_PREFIX + a.journey!!.pendingLoanCandidates.first().code)
        a = commit(a, JourneyDirector.OPT_DECK_CONFIRM)
        assertNotNull(gate)
        var s = a.activeCombat!!
        val cfg = RulesetCatalogue.configFor(s)
        val seen = mutableListOf<String>()
        repeat(5) {
            val e = s.enemies.first { it.kind == EnemyKind.SENTINELA_ANCESTRAL }
            seen += "${e.currentIntention.intentionId}@c${e.charge}"
            val pass = { h: HeroId -> HeroTurnPlan(h, isConfirmed = true) }
            // heroes pass; keep them alive with a huge Vida so only the intention logic is observed
            val tough = s.copy(rhen = s.rhen.copy(hp = 9999, maxHp = 9999), ilsa = s.ilsa.copy(hp = 9999, maxHp = 9999))
            s = GameEngine.resolveTurn(tough, pass(HeroId.RHEN), pass(HeroId.ILSA), "anc_${it}", autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = cfg).nextState
        }
        assertEquals(listOf("sentinela_ancestral_escudo@c0", "sentinela_ancestral_golpe@c1", "sentinela_ancestral_golpe@c2", "sentinela_ancestral_marco@c3", "sentinela_ancestral_escudo@c1"), seen)
        val marco = cfg.ancestralMarkPrimaryDamage
        assertEquals(JourneyBalance.enemyScale(4).ancestralMarkPrimaryDamage, marco)
    }

    // ---------------------------------------------------------------- decks and loans

    @Test fun deckIsPrefilledSelectableValidatedAndReusedByTheRetry() {
        var a = commit(newJourney(), "opt_j1_vila")
        assertEquals(JourneyPhase.DECK, a.journey!!.phase)
        assertEquals(AdventureNodeId.JOURNEY_SCENE, a.currentNode)
        for (h in HeroId.entries) assertEquals(CollectionCatalogue.baseAbilities(h), JourneyDirector.effectiveDeck(a, h))
        // base profile: only the base three are selectable
        val corte = listOf(CardAbilityId.CORTE_SOLAR, CardAbilityId.POSTURA_LEAO, CardAbilityId.INVESTIDA_RUBRA)
        assertTrue(JourneyDirector.validateDeck(a, HeroId.RHEN, corte).isNotEmpty())
        assertEquals("deck inválido não muda nada", a, JourneyDirector.selectDeck(a, HeroId.RHEN, corte, cid()))
        assertEquals(a, JourneyDirector.selectDeck(a, HeroId.RHEN, corte.take(2), cid()))
        // the profile owns Corte Solar: now it validates
        val owned = HeroId.entries.associateWith { CollectionCatalogue.ownedAbilities(it).toSet() }
        assertTrue(JourneyDirector.validateDeck(a, HeroId.RHEN, corte, owned).isEmpty())
        a = JourneyDirector.selectDeck(a, HeroId.RHEN, corte, cid(), owned)
        assertEquals(corte, a.journey!!.decks[HeroId.RHEN])
        val ilsaDeck = listOf(CardAbilityId.LANCA_DE_CRISTAL, CardAbilityId.NEVASCA_FINA, CardAbilityId.GEADA_PROTETORA)
        a = JourneyDirector.selectDeck(a, HeroId.ILSA, ilsaDeck, cid())
        assertEquals(ilsaDeck, a.journey!!.decks[HeroId.ILSA])
        a = commit(a, JourneyDirector.OPT_DECK_CONFIRM)
        val c = a.activeCombat!!
        fun abilities(h: HeroId) = (c.hero(h).hand.flatMap { it.members } + c.hero(h).drawPile + c.hero(h).discardPile).map { it.abilityId }.toSet() - CardAbilityId.PONTE_FLAMEJANTE
        // all 12 cards of a hero are there (Ponte may have crossed: count by owner)
        val all = HeroId.entries.flatMap { h -> c.hero(h).hand.flatMap { it.members } + c.hero(h).drawPile + c.hero(h).discardPile }
        assertEquals(24, all.size)
        for (h in HeroId.entries) {
            assertEquals(12, all.count { it.owner == h })
            assertEquals(3, all.count { it.owner == h && it.abilityId == CardAbilityId.PONTE_FLAMEJANTE })
            assertEquals(a.journey!!.decks[h]!!.toSet(), all.filter { it.owner == h }.map { it.abilityId }.toSet() - CardAbilityId.PONTE_FLAMEJANTE)
            assertTrue(all.filter { it.owner == h }.all { it.id.startsWith("${h.name.lowercase()}_") })
        }
        assertNotNull(abilities(HeroId.RHEN))
        // retry: same decks, same physical ids and owners
        val r = AdventureEngine.retryCurrentCombatWithFullHp(a, cid()).activeCombat!!
        fun idsOf(s: CombatState) = HeroId.entries.flatMap { h -> s.hero(h).hand.flatMap { it.members } + s.hero(h).drawPile + s.hero(h).discardPile }.map { it.id to it.owner }.toSet()
        assertEquals(idsOf(c), idsOf(r))
        assertEquals("attempt_2", r.attemptId)
        assertNotEquals("a repetição varia a seed (J.1)", c.rng.initialSeed, r.rng.initialSeed)
        assertEquals(AdventureEngine.retryCurrentCombatWithFullHp(a, "again"), AdventureEngine.retryCurrentCombatWithFullHp(a, "again"))
    }

    @Test fun deckCommandsOutsideTheDeckStepAreIgnoredAndIdempotent() {
        val a = newJourney()
        val deck = CollectionCatalogue.baseAbilities(HeroId.RHEN)
        assertEquals(a, JourneyDirector.selectDeck(a, HeroId.RHEN, deck, "x"))
        assertEquals(a, JourneyDirector.confirmDeck(a, "y"))
        val atDeck = commit(a, "opt_j1_vila")
        val started = JourneyDirector.confirmDeck(atDeck, "go")
        assertEquals(JourneyPhase.COMBAT, started.journey!!.phase)
        assertEquals(started, JourneyDirector.confirmDeck(started, "go"))
        assertEquals(started, JourneyDirector.confirmDeck(started, "go2")) // not in the deck step any more
        assertEquals(AdventureNodeId.JOURNEY_COMBAT, started.currentNode)
    }

    @Test fun loanedCardIsPlayableOnlyInThatJourney() {
        var a = playAct(newJourney(11L), "opt_j1_vila")
        a = commit(a, "opt_j2_pantano")
        a = commit(a, JourneyDirector.LOAN_PREFIX + CardAbilityId.LAMINA_ASCENDENTE.code)
        a = finishAct(a)
        a = playAct(a, "opt_j3_descansar")
        a = commit(a, "opt_j4_ravinas") // deck step
        val withLoan = listOf(CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.POSTURA_LEAO, CardAbilityId.INVESTIDA_RUBRA)
        assertTrue(JourneyDirector.availableAbilities(a, HeroId.RHEN).contains(CardAbilityId.LAMINA_ASCENDENTE))
        assertTrue(JourneyDirector.validateDeck(a, HeroId.RHEN, withLoan).isEmpty())
        a = JourneyDirector.selectDeck(a, HeroId.RHEN, withLoan, cid())
        assertEquals(withLoan, a.journey!!.decks[HeroId.RHEN])
        a = commit(a, JourneyDirector.OPT_DECK_CONFIRM)
        val played = a.activeCombat!!.rhen.let { (it.hand.flatMap { s -> s.members } + it.drawPile).map { c -> c.abilityId } }
        assertTrue(CardAbilityId.LAMINA_ASCENDENTE in played)
        // another journey of the same profile: the loan is gone
        var b = commit(newJourney(12L), "opt_j1_vila")
        assertFalse(CardAbilityId.LAMINA_ASCENDENTE in JourneyDirector.availableAbilities(b, HeroId.RHEN))
        assertTrue(JourneyDirector.validateDeck(b, HeroId.RHEN, withLoan).any { it.contains("não foi desbloqueada") })
        assertEquals(b, JourneyDirector.selectDeck(b, HeroId.RHEN, withLoan, cid()))
        // and the other hero's loan never opens a card of the wrong hero
        b = commit(b, JourneyDirector.OPT_DECK_CONFIRM)
        assertTrue(a.journey!!.loaned.values.flatten().all { it in CollectionCatalogue.collectibleAbilities(CollectionCatalogue.ownerOf(it)!!) })
    }

    // ---------------------------------------------------------------- rewards

    @Test fun rewardEventsAreStableAndIdempotentAcrossRetriesAndReapplication() {
        var a = commit(newJourney(21L), "opt_j1_vila")
        a = commit(a, JourneyDirector.OPT_DECK_CONFIRM)
        // two lost attempts, then the win
        repeat(2) { a = AdventureEngine.retryCurrentCombatWithFullHp(a.copy(activeCombat = a.activeCombat!!.copy(phase = CombatPhase.DEFEAT)), cid()) }
        assertEquals("attempt_3", a.activeCombat!!.attemptId)
        assertTrue("derrotas não pagam", JourneyDirector.rewardEvents(a).isEmpty())
        assertEquals(2, a.combatSummaries.count { !it.victory })
        a = win(a)
        val events = JourneyDirector.rewardEvents(a)
        assertEquals(listOf(JourneyRewardEvent("journey:t_21:21:act1:vila", VictoryRewardKind.COMMON)), events)
        // confirming again changes nothing
        val again = AdventureEngine.confirmCombatVictoryAndAdvance(a, "never-seen-but-no-combat")
        assertEquals(a, again)
        val wallet = PlayerCollection()
        val once = wallet.applyRewardEvents(events, JourneyCatalogue.world1)
        assertEquals(CollectionCatalogue.REWARD_COMMON, once.granted)
        val twice = once.collection.applyRewardEvents(events)
        assertEquals(0, twice.granted)
        assertEquals(once.collection, twice.collection)
        // the whole journey: reading the full list on every save pays each victory once
        val finished = finishAct(commit(atKaelGate(listOf("opt_j1_rastros", "opt_j2_caravana", "opt_j3_mercador", "opt_j4_sentinela"), 22L), "opt_j5_kael"))
        val all = JourneyDirector.rewardEvents(finished)
        val kinds = all.map { it.kind }
        assertEquals(listOf(VictoryRewardKind.COMMON, VictoryRewardKind.COMMON, VictoryRewardKind.CARAVAN, VictoryRewardKind.ELITE, VictoryRewardKind.BOSS, VictoryRewardKind.JOURNEY_COMPLETE).sortedBy { it.name }, kinds.sortedBy { it.name })
        val expected = CollectionCatalogue.REWARD_COMMON * 2 + CollectionCatalogue.REWARD_CARAVAN + CollectionCatalogue.REWARD_ELITE +
            CollectionCatalogue.REWARD_BOSS + CollectionCatalogue.REWARD_ENDING
        assertEquals(5 + 5 + 10 + 10 + 25 + 5, expected)
        val paid = PlayerCollection().applyRewardEvents(all, JourneyCatalogue.world1)
        assertEquals(expected, paid.granted)
        assertEquals(0, paid.collection.applyRewardEvents(all).granted)
        assertEquals(all.map { it.victoryId }.distinct().size, all.size)
    }

    // ---------------------------------------------------------------- blessings in the engine (preview == resolution)

    private val allPerks = listOf(
        JourneyPerkId.DANO_RHEN, JourneyPerkId.DANO_ILSA, JourneyPerkId.DANO_DUPLA, JourneyPerkId.ESTILHACAR_FORTE,
        JourneyPerkId.ELO_BRONZE, JourneyPerkId.DUPLA_GELO_E_BRASA, JourneyPerkId.DUPLA_PONTE_PROTETORA,
        JourneyPerkId.PONTE_FORTE, JourneyPerkId.GUARDA_INICIAL, JourneyPerkId.CENTELHA_INICIAL
    )

    /** A fight of act 2 (3 wolves) with [perks] as if the group had picked them. */
    private fun fightWith(perks: List<JourneyPerkId>, seed: Long): AdventureState {
        var a = playAct(newJourney(seed), "opt_j1_vila")
        a = commit(a, "opt_j2_caravana")
        a = a.copy(journey = a.journey!!.copy(perks = perks))
        return commit(a, JourneyDirector.OPT_DECK_CONFIRM)
    }

    @Test fun blessedDamageIsTheSameInThePreviewAndInTheResolution() {
        var compared = 0
        var blessedAboveBase = 0
        for (seed in 1L..12L) for (perks in listOf(emptyList(), allPerks)) {
            val a = fightWith(perks, seed)
            var state = a.activeCombat!!
            val target = state.enemies.first()
            // wound and mark the target so Brasa/Chamuscar/Estilhaçar/Gelo e Brasa all weigh in; with blessings, also arm Brasa Rancorosa
            // and freeze the target (Olhar do Inverno), so the 0.5.0 triggers are compared too
            state = state.copy(enemies = state.enemies.map {
                if (it.instanceId == target.instanceId) it.copy(scorchStacks = 2, hasShatter = true, followupArmed = perks.isNotEmpty(), guard = 5,
                    isControlledThisTurn = perks.isNotEmpty(), controlIsFreeze = perks.isNotEmpty()) else it
            })
            if (perks.isNotEmpty()) state = state.copy(perkTriggers = PerkTriggerState(grudgeArmed = true))
            for (hero in HeroId.entries) {
                for (stack in state.hero(hero).hand.filter { !it.inTransit && RulesetCatalogue.cardDefinition(it.abilityId, RulesetCatalogue.configFor(state)).spec(it.rank).baseDamage > 0 }) {
                    val own = HeroTurnPlan(hero, paidActions = listOf(
                        PlannedAction(ActionVerb.PLAY, stack.primaryPhysicalId, ActionTarget.EnemyTarget(target.instanceId)), PlannedAction.pass(), PlannedAction.pass()), isConfirmed = true)
                    val other = HeroTurnPlan(hero.partner(), isConfirmed = true)
                    val preview = GameEngine.preview(state, own).actionPreviews.first { it.slotLabel == "1" }
                    val res = GameEngine.resolveTurn(state, if (hero == HeroId.RHEN) own else other, if (hero == HeroId.ILSA) own else other, "cmp_$compared")
                    val hit = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().first { it.sourceHeroId == hero }
                    assertEquals("prévia = resolução (seed $seed, $hero, ${stack.abilityId} ${stack.rank}, bênçãos=${perks.size})", hit.receivedDamage, preview.predictedDamage)
                    compared++
                    if (perks.isNotEmpty() && preview.modifierBreakdownPt.any { it.startsWith("Brasa Rancorosa") || it.startsWith("Olhar do Inverno") || it.startsWith("Gelo e Brasa") }) blessedAboveBase++
                    // same function as the bot's: the preview helper and the rules function agree
                    val viaHelper = GameEngine.previewCardHitAgainstEnemy(state, hero, stack, state.enemies.first { it.instanceId == target.instanceId })!!
                    assertEquals(hit.receivedDamage, viaHelper.receivedDamage)
                }
            }
        }
        assertTrue("comparou ${compared} golpes", compared > 60)
        assertTrue("a bênção de dano apareceu na prévia", blessedAboveBase > 20)
    }

    @Test fun damageBlessingsJoinTheOffensiveSumAndRespectItsCap() {
        val base = fightWith(emptyList(), 2L).activeCombat!!
        val blessed = fightWith(listOf(JourneyPerkId.DANO_RHEN, JourneyPerkId.DANO_DUPLA), 2L).activeCombat!!
        val target = base.enemies.first()
        val plain = DamageAndEffectsRules.computeHeroHitAgainstEnemy(base, HeroId.RHEN, target, 40, true, false, false)
        assertEquals(0, plain.offensivePctApplied)
        // 0.5.0: Brasa Rancorosa only pays once armed (Rhen lost Vida to an enemy), on an Attack card
        assertEquals(0, DamageAndEffectsRules.computeHeroHitAgainstEnemy(blessed, HeroId.RHEN, blessed.enemies.first(), 40, true, false, false).offensivePctApplied)
        val armed = blessed.copy(perkTriggers = PerkTriggerState(grudgeArmed = true))
        val bless = DamageAndEffectsRules.computeHeroHitAgainstEnemy(armed, HeroId.RHEN, armed.enemies.first(), 40, true, false, false)
        assertEquals(JourneyBalance.PERK_GRUDGE_NEXT_ATTACK_PCT, bless.offensivePctApplied)
        assertEquals(40 * (100 + JourneyBalance.PERK_GRUDGE_NEXT_ATTACK_PCT) / 100, bless.rawDamage)
        assertTrue(bless.breakdownPt.any { it.startsWith("Brasa Rancorosa +${JourneyBalance.PERK_GRUDGE_NEXT_ATTACK_PCT}%") })
        assertEquals(0, DamageAndEffectsRules.computeHeroHitAgainstEnemy(armed, HeroId.RHEN, armed.enemies.first(), 40, false, false, false).offensivePctApplied)
        // Martelo e Bigorna: Ilsa's hit on the enemy Rhen already hit this turn
        val e = blessed.enemies.first()
        val hammered = blessed.copy(perkTriggers = PerkTriggerState(hitsTurn = blessed.turnNumber, firstHitterByEnemy = mapOf(e.instanceId to HeroId.RHEN)))
        assertEquals(JourneyBalance.PERK_SECOND_HIT_SAME_TARGET_PCT, DamageAndEffectsRules.computeHeroHitAgainstEnemy(hammered, HeroId.ILSA, e, 40, false, false, false).offensivePctApplied)
        assertEquals(0, DamageAndEffectsRules.computeHeroHitAgainstEnemy(hammered, HeroId.RHEN, e, 40, false, false, false).offensivePctApplied)
        // fixed reactions and Ressonância never take the blessing
        assertEquals(0, DamageAndEffectsRules.computeHeroHitAgainstEnemy(armed, HeroId.RHEN, armed.enemies.first(), 40, false, false, false, isFixedReactionOrResonance = true).offensivePctApplied)
        assertEquals(0, DamageAndEffectsRules.computeHeroHitAgainstEnemy(hammered, HeroId.ILSA, e, 40, false, false, false, isFixedReactionOrResonance = true).offensivePctApplied)
        // cap: a huge modifier is clamped by the ruleset cap
        val huge = blessed.copy(modifiers = blessed.modifiers!!.copy(rhenDamagePct = 500))
        assertEquals(RulesetCatalogue.configFor(huge).offensivePctCap, DamageAndEffectsRules.computeHeroHitAgainstEnemy(huge, HeroId.RHEN, huge.enemies.first(), 40, true, false, false).offensivePctApplied)
    }

    @Test fun shatterAndEloBlessingsChangeTheDerivedConfigOnlyForThatFight() {
        val plain = fightWith(emptyList(), 3L).activeCombat!!
        val blessed = fightWith(listOf(JourneyPerkId.ESTILHACAR_FORTE, JourneyPerkId.ELO_BRONZE), 3L).activeCombat!!
        val base = RulesetCatalogue.journeyRuleset
        assertEquals(base.shatterBonusPct, RulesetCatalogue.configFor(plain).shatterBonusPct)
        assertEquals(JourneyBalance.PERK_SHATTER_BONUS_PCT, RulesetCatalogue.configFor(blessed).shatterBonusPct)
        assertEquals(50 to 60, base.shatterBonusPct to RulesetCatalogue.configFor(blessed).shatterBonusPct)
        fun eloBronze(s: CombatState) = RulesetCatalogue.cardDefinition(CardAbilityId.ELO_INSPIRACAO, RulesetCatalogue.configFor(s)).spec(CardRank.BRONZE)
        assertEquals(8, eloBronze(plain).rhenNextAttackBonusFixed)
        assertEquals(10, eloBronze(blessed).rhenNextAttackBonusFixed)
        assertTrue(eloBronze(blessed).effectTextPt.contains("+10"))
        // the shatter really hits for 60%
        val target = blessed.enemies.first().copy(hasShatter = true)
        val hit = DamageAndEffectsRules.computeHeroHitAgainstEnemy(blessed, HeroId.RHEN, target, 20, true, false, false)
        assertEquals(60, hit.offensivePctApplied)
        assertEquals(base, RulesetCatalogue.configForVersion(base.rulesetVersion)) // the registry entry is untouched
    }

    private fun craftedHand(state: CombatState, hero: HeroId, ability: CardAbilityId, type: CardType, rank: CardRank): Pair<CombatState, HandStack> {
        val prefix = hero.name.lowercase() + "_" + ability.code
        val members = (1..2).map { PhysicalCard("${prefix}_$it", hero, ability, type) }
        val ids = members.map { it.id }.toSet()
        val stack = HandStack(ability, type, rank, members)
        val next = state.updateHero(hero) { h ->
            h.copy(
                hand = listOf(stack) + h.hand.mapNotNull { s -> if (s.members.any { it.id in ids }) null else s },
                drawPile = h.drawPile.filterNot { it.id in ids }, discardPile = h.discardPile.filterNot { it.id in ids }
            )
        }
        return next to stack
    }

    @Test fun geloEBrasaArmsOnIlsaFreezeAndIsConsumedByRhensNextAttack() {
        var s = fightWith(listOf(JourneyPerkId.DUPLA_GELO_E_BRASA), 4L).activeCombat!!
        val target = s.enemies.first().instanceId
        s = craftedHand(s, HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, CardType.CONTROL, CardRank.SILVER).first
        val (withRhen, impacto) = craftedHand(s, HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardType.ATTACK, CardRank.SILVER)
        s = withRhen
        val prisao = s.ilsa.hand.first { it.abilityId == CardAbilityId.PRISAO_CRISTAL }
        // turn 1: Ilsa freezes the target, Rhen passes
        val ilsaPlan = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.PLAY, prisao.primaryPhysicalId, ActionTarget.EnemyTarget(target)), PlannedAction.pass(), PlannedAction.pass()), isConfirmed = true)
        val t1 = GameEngine.resolveTurn(s, HeroTurnPlan(HeroId.RHEN, isConfirmed = true), ilsaPlan, "gb1", autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA))
        s = t1.nextState
        assertTrue("Ilsa congelou", t1.events.filterIsInstance<CombatDomainEvent.StatusAppliedToEnemy>().any { it.statusNamePt == "Congelar" })
        assertTrue(s.enemies.first { it.instanceId == target }.followupArmed)
        assertFalse(s.enemies.filter { it.instanceId != target }.any { it.followupArmed })
        // turn 2: Rhen's Attack gets +10% on the armed target, and the mark is consumed
        val armedEnemy = s.enemies.first { it.instanceId == target }
        val withMark = DamageAndEffectsRules.computeHeroHitAgainstEnemy(s, HeroId.RHEN, armedEnemy, 18, true, false, false)
        val without = DamageAndEffectsRules.computeHeroHitAgainstEnemy(s, HeroId.RHEN, armedEnemy.copy(followupArmed = false), 18, true, false, false)
        assertEquals(JourneyBalance.PERK_FREEZE_FOLLOWUP_PCT, withMark.offensivePctApplied - without.offensivePctApplied)
        assertTrue(withMark.breakdownPt.any { it.startsWith("Gelo e Brasa +10%") })
        // not for Ilsa's attacks, not for a non-Attack card of Rhen
        assertEquals(0, DamageAndEffectsRules.computeHeroHitAgainstEnemy(s, HeroId.ILSA, armedEnemy, 18, true, false, false).offensivePctApplied - without.offensivePctApplied)
        assertEquals(0, DamageAndEffectsRules.computeHeroHitAgainstEnemy(s, HeroId.RHEN, armedEnemy, 18, false, false, false).offensivePctApplied - 0)
        val rhenImpacto = s.rhen.hand.first { it.abilityId == CardAbilityId.IMPACTO_ALVORECER }.also { assertEquals(impacto.primaryPhysicalId, it.primaryPhysicalId) }
        val rhenPlan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, rhenImpacto.primaryPhysicalId, ActionTarget.EnemyTarget(target)), PlannedAction.pass(), PlannedAction.pass()), isConfirmed = true)
        val prev = GameEngine.preview(s, rhenPlan).actionPreviews.first { it.slotLabel == "1" }
        val t2 = GameEngine.resolveTurn(s, rhenPlan, HeroTurnPlan(HeroId.ILSA, isConfirmed = true), "gb2")
        assertEquals(t2.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().first { it.sourceHeroId == HeroId.RHEN }.receivedDamage, prev.predictedDamage)
        assertTrue(prev.modifierBreakdownPt.any { it.startsWith("Gelo e Brasa") })
        assertFalse(t2.nextState.enemies.first { it.instanceId == target }.followupArmed)
        // without the blessing nothing arms
        var plain = fightWith(emptyList(), 4L).activeCombat!!
        plain = craftedHand(plain, HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, CardType.CONTROL, CardRank.SILVER).first
        val pr = plain.ilsa.hand.first { it.abilityId == CardAbilityId.PRISAO_CRISTAL }
        val pPlan = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.PLAY, pr.primaryPhysicalId, ActionTarget.EnemyTarget(plain.enemies.first().instanceId)), PlannedAction.pass(), PlannedAction.pass()), isConfirmed = true)
        assertTrue(GameEngine.resolveTurn(plain, HeroTurnPlan(HeroId.RHEN, isConfirmed = true), pPlan, "gb0").nextState.enemies.none { it.followupArmed })
    }

    @Test fun ponteProtetoraGivesTheReceiverGuardInPreviewAndResolution() {
        var s = fightWith(listOf(JourneyPerkId.DUPLA_PONTE_PROTETORA), 5L).activeCombat!!
        s = craftedHand(s, HeroId.RHEN, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE, CardRank.BRONZE).first
        // 2 members with the same id prefix would collide with the real Pontes; use the real first Ponte instead
        s = fightWith(listOf(JourneyPerkId.DUPLA_PONTE_PROTETORA), 5L).activeCombat!!
        val ponte = s.rhen.hand.firstOrNull { it.abilityId == CardAbilityId.PONTE_FLAMEJANTE } ?: run {
            val c = s.rhen.drawPile.first { it.abilityId == CardAbilityId.PONTE_FLAMEJANTE }
            s = s.updateHero(HeroId.RHEN) { it.copy(hand = listOf(HandStack(c.abilityId, c.cardType, CardRank.BRONZE, listOf(c))) + it.hand, drawPile = it.drawPile - c) }
            s.rhen.hand.first()
        }
        val plan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.BRIDGE, ponte.primaryPhysicalId, ActionTarget.None), PlannedAction.pass(), PlannedAction.pass()), isConfirmed = true)
        val res = GameEngine.resolveTurn(s, plan, HeroTurnPlan(HeroId.ILSA, isConfirmed = true), "pp")
        val gain = res.events.filterIsInstance<CombatDomainEvent.GuardGainedByHero>().single { it.sourcePt == "Ponte Protetora" }
        assertEquals(HeroId.ILSA, gain.heroId)
        assertEquals(JourneyBalance.PERK_BRIDGE_RECEIVED_GUARD, gain.amount)
        assertTrue(res.events.filterIsInstance<CombatDomainEvent.BridgeTransferred>().size == 1)
    }

    // ---------------------------------------------------------------- saves

    @Test fun midJourneyAndMidCombatStatesSurviveASaveRoundTrip() {
        val states = mutableListOf<AdventureState>()
        var a = newJourney(31L, GameMode.LOCAL_DUO)
        states += a
        a = commit(a, "opt_j1_rastros"); states += a            // deck step
        a = commit(a, JourneyDirector.OPT_DECK_CONFIRM); states += a // fight, with modifiers
        // a couple of turns in, with every blessing armed
        a = a.copy(journey = a.journey!!.copy(perks = allPerks, loaned = mapOf(HeroId.ILSA to listOf(CardAbilityId.NEVASCA_FINA)), owned = mapOf(HeroId.RHEN to setOf(CardAbilityId.CORTE_SOLAR))))
        var combat = a.activeCombat!!.copy(modifiers = JourneyBalance.modifiersFor(1, allPerks, a.rhenMaxHp, a.ilsaMaxHp))
        repeat(2) { t ->
            val r = GameEngine.resolveTurn(combat, BotPlanner.plan(combat, HeroId.RHEN), BotPlanner.plan(combat, HeroId.ILSA), "rt$t", autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA))
            combat = r.nextState
        }
        combat = combat.copy(enemies = combat.enemies.map { it.copy(followupArmed = true) })
        a = a.copy(activeCombat = combat); states += a
        a = win(a.copy(activeCombat = combat.copy(phase = CombatPhase.VICTORY))); states += a // perk step, rewards, level-up record
        for (s in states) {
            assertEquals(s, json.decodeFromString(AdventureState.serializer(), json.encodeToString(AdventureState.serializer(), s)))
            assertEquals(s, jsonLean.decodeFromString(AdventureState.serializer(), jsonLean.encodeToString(AdventureState.serializer(), s)))
            s.activeCombat?.let { c -> assertEquals(c, json.decodeFromString(CombatState.serializer(), json.encodeToString(CombatState.serializer(), c))) }
        }
        val text = json.encodeToString(AdventureState.serializer(), states[3])
        assertTrue(text.contains("\"modifiers\"") && text.contains("\"followupArmed\"") && text.contains("\"journey\""))
        // resume: the reloaded combat plays on exactly like the in-memory one
        val reloaded = json.decodeFromString(CombatState.serializer(), json.encodeToString(CombatState.serializer(), states[3].activeCombat!!))
        val plansR = BotPlanner.plan(states[3].activeCombat!!, HeroId.RHEN) to BotPlanner.plan(states[3].activeCombat!!, HeroId.ILSA)
        val x = GameEngine.resolveTurn(states[3].activeCombat!!, plansR.first, plansR.second, "next", autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA))
        val y = GameEngine.resolveTurn(reloaded, plansR.first, plansR.second, "next", autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA))
        assertEquals(x.nextState, y.nextState)
    }

    @Test fun classicAdventuresNeverSerializeTheJourneyFields() {
        for (rules in listOf(RulesetCatalogue.rulesetT1, RulesetCatalogue.rulesetT2)) {
            var a = AdventureEngine.createNewAdventure("c", "s", 5L, GameMode.SOLO_BOT, config = rules)
            a = AdventureEngine.commitChoice(a, "opt_rota_vila", "r", config = rules)
            val text = json.encodeToString(AdventureState.serializer(), a)
            for (field in listOf("journey", "modifiers", "followupArmed", "SENTINELA_ANCESTRAL", "JOURNEY_")) assertFalse("$field em ${rules.rulesetVersion}", text.contains(field))
            assertNull(a.journey)
            assertNull(a.activeCombat!!.modifiers)
            assertEquals(rules, RulesetCatalogue.configFor(a.activeCombat!!))
        }
    }

    @Test fun journeyScenesCarryTheirConsequenceBeforeConfirmationAndOnlyValidEffects() {
        val a = newJourney()
        val scene = AdventureEngine.currentValidatedScene(a)
        assertEquals(2, scene.options.size)
        assertEquals(listOf("Proteger a vila", "Seguir os rastros"), scene.options.map { it.labelPt })
        assertTrue(scene.options[0].mechanicalConsequencePt.contains("2 Eco-Lobos (${JourneyBalance.enemyScale(1).ecoLoboMaxHp} de Vida cada)"))
        assertTrue(scene.options[1].mechanicalConsequencePt.contains("Sentinela de Lasca (${JourneyBalance.enemyScale(1).sentinelaMaxHp} de Vida)"))
        assertTrue(scene.options[1].mechanicalConsequencePt.contains("1 de Carga a menos"))
        assertTrue(scene.options.all { it.mechanicalConsequencePt.endsWith(".") })
        // the scene is a pure function of the state
        assertEquals(scene, AdventureEngine.currentValidatedScene(a))
        assertEquals(AdventureNodeId.JOURNEY_SCENE, scene.sceneId)
        // act 2 shows its numbers too
        val act2 = AdventureEngine.currentValidatedScene(playAct(a, "opt_j1_vila"))
        assertTrue(act2.options[0].mechanicalConsequencePt.contains("3 Eco-Lobos (${JourneyBalance.enemyScale(2).ecoLoboMaxHp} de Vida cada)"))
        assertTrue(act2.options[0].mechanicalConsequencePt.contains("Diamantes extras"))
        assertTrue(act2.options[1].mechanicalConsequencePt.contains("15% da Vida máx."))
    }

    @Test fun commitsAreIdempotentAndForeignOptionsAreIgnored() {
        val a = newJourney()
        assertEquals(a, AdventureEngine.commitChoice(a, "opt_j3_descansar", "z1")) // option of another act
        val b = AdventureEngine.commitChoice(a, "opt_j1_vila", "z2")
        assertEquals(b, AdventureEngine.commitChoice(b, "opt_j1_vila", "z2"))
        assertEquals(b, AdventureEngine.commitChoice(b, "opt_j1_rastros", "z2"))
        assertEquals(1, b.committedChoices.size)
        assertEquals(HeroId.RHEN, b.narrativeLeader) // alternated after a 2-option scene
        assertEquals(1, b.journey!!.choices.size)
    }

    @Test fun retryResumeSummaryUsesPlayerFacingPortugueseWithoutInternalIdOrFullHpClaim() {
        // 1) Jornada J.4 via JourneyDirector.retry
        val j0 = AdventureEngine.createNewJourney(
            adventureId = "j-retry-summary",
            sessionId = "sess-retry",
            seed = 42L,
            mode = br.com.ressonancia.core.model.GameMode.LOCAL_DUO,
            config = br.com.ressonancia.core.content.RulesetCatalogue.closedTestJourneyRuleset
        )
        val j1 = AdventureEngine.commitChoice(j0, "opt_j1_vila", "c-vila")
        val j2 = if (j1.journey?.phase == br.com.ressonancia.core.model.JourneyPhase.DECK) {
            AdventureEngine.commitChoice(j1, br.com.ressonancia.core.adventure.JourneyDirector.OPT_DECK_CONFIRM, "c-deck")
        } else j1
        val jCombat = j2.activeCombat!!
        val jDefeated = j2.copy(
            rhenHp = 0,
            ilsaHp = 0,
            activeCombat = jCombat.copy(
                phase = br.com.ressonancia.core.model.CombatPhase.DEFEAT,
                rhen = jCombat.rhen.copy(hp = 0),
                ilsa = jCombat.ilsa.copy(hp = 0)
            )
        )
        val jRetried = AdventureEngine.retryCurrentCombatWithFullHp(jDefeated, "cmd-retry-j")
        val jSummary = jRetried.resumeSummaryTextPt
        assertTrue(jSummary, jSummary.contains("Combate em andamento"))
        assertTrue(jSummary, jSummary.contains("tentativa 2"))
        org.junit.Assert.assertFalse(jSummary, jSummary.contains("attempt_"))
        org.junit.Assert.assertFalse(jSummary, jSummary.contains("Vida cheia"))

        // 2) Modo clássico T.3-cand4 via AdventureEngine.retryCurrentCombatWithFullHp
        val t3Start = AdventureEngine.createNewAdventure(
            adventureId = "adv-retry-t3",
            sessionId = "sess-t3",
            seed = 20261019L,
            mode = br.com.ressonancia.core.model.GameMode.SOLO_BOT,
            humanHero = HeroId.RHEN,
            config = br.com.ressonancia.core.content.RulesetCatalogue.rulesetT3Cand4
        )
        val t3Fight = AdventureEngine.commitChoice(t3Start, "opt_rota_vila", "cmd-rota-t3")
        val t3Combat = t3Fight.activeCombat!!
        val t3Defeated = t3Fight.copy(
            rhenHp = 0,
            ilsaHp = 0,
            activeCombat = t3Combat.copy(
                phase = br.com.ressonancia.core.model.CombatPhase.DEFEAT,
                rhen = t3Combat.rhen.copy(hp = 0),
                ilsa = t3Combat.ilsa.copy(hp = 0)
            )
        )
        val t3Retried = AdventureEngine.retryCurrentCombatWithFullHp(t3Defeated, "cmd-retry-t3")
        val t3Summary = t3Retried.resumeSummaryTextPt
        assertTrue(t3Summary, t3Summary.contains("tentativa 2"))
        org.junit.Assert.assertFalse(t3Summary, t3Summary.contains("attempt_"))
        org.junit.Assert.assertFalse(t3Summary, t3Summary.contains("Vida cheia"))
    }
}

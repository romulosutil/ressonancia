package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.Achievement
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.AchievementKind
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyAct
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
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Economia por descoberta (eras-e-economia §2, B): o catálogo de conquistas do Presente, o orçamento r = P/C, a chave de cada evento que
 * o motor emite (todas as rotas de mundo1, com e sem Provas, os dois ramos de cada Prova) e as brechas de §2.4 no pagamento.
 */
class AchievementCatalogueTest {
    private val world = JourneyCatalogue.world1
    private val era = AchievementCatalogue.ERA_PRESENTE
    // B5.14: the Presente's visit marks (SCENE, worth 0) are codex keys, not route keys: no reward event maps to them.
    private val routeKeys get() = AchievementCatalogue.presente.filter { it.kind != null && it.kind != AchievementKind.SCENE }

    // ---------------------------------------------------------------- catálogo e orçamento

    @Test fun budgetOfThePresenteFitsTheBandReadingTheShopFromTheCatalogue() {
        val p = AchievementCatalogue.budget(era)
        assertEquals(AchievementCatalogue.presente.sumOf { it.amount }, p)
        val forSale = CollectionCatalogue.forSale(RulesetCatalogue.rulesetJ2)
        val c = AchievementCatalogue.shopCost(RulesetCatalogue.rulesetJ2)
        assertEquals(CollectionCatalogue.FIRST_PURCHASE_PRICE + (forSale.size - 1) * CollectionCatalogue.CARD_PRICE, c)
        assertEquals("o padrão é o ruleset da loja local", c, AchievementCatalogue.shopCost())
        // Valores fixados (relatório da Etapa 3): uma mudança silenciosa no catálogo de conquistas ou na loja quebra aqui, não só na faixa de r.
        assertEquals("P(presente) lido do catálogo", 90, p)
        assertEquals("C(presente) lido do catálogo", 260, c)
        val r = p.toDouble() / c
        println("presente: P=$p C=$c r=$r à venda=${forSale.map { it.code }}")
        assertTrue("r = $p/$c = $r fora de 0,25..0,35", r in 0.25..0.35)
        // As cartas que falharam na paridade voltando à venda (decisão pendente do autor) também ficam na faixa.
        val j2 = RulesetCatalogue.rulesetJ2
        // 0.6.0 Etapa 5: only the Presente cards out of the shop (the técnicas de Voltéria are unsold too, but belong to the budget of
        // their own era, eras-e-economia §2.2).
        val presentUnsold = j2.unsoldAbilities.filter { RulesetCatalogue.cardDefinition(it, j2).eraId == EraCatalogue.PRESENTE }.toSet()
        assertEquals(setOf(CardAbilityId.RUNA_DA_FISSURA, CardAbilityId.PONTE_DE_GEADA), presentUnsold)
        val all = j2.copy(collectibleAbilities = j2.collectibleAbilities + presentUnsold, unsoldAbilities = j2.unsoldAbilities - presentUnsold)
        val cAll = AchievementCatalogue.shopCost(all)
        assertTrue("com tudo à venda: r = $p/$cAll", (p.toDouble() / cAll) in 0.25..0.35)
        // Era sem catálogo: nada.
        assertEquals(0, AchievementCatalogue.budget("passado_molde"))
        assertTrue(AchievementCatalogue.achievementsOf("passado_molde").isEmpty())
        // (a) Etapa 4: as chaves de Voltéria não mexem no P do Presente.
        assertEquals(AchievementCatalogue.presente.sumOf { it.amount }, AchievementCatalogue.budget(era))
        assertTrue(AchievementCatalogue.presente.none { it.eraId != era })
    }

    @Test fun keysAreUniqueWellFormedAndPricedFromTheCatalogueConstants() {
        assertEquals(AchievementCatalogue.presente.size, AchievementCatalogue.presente.map { it.key }.distinct().size)
        // B5.14 (P8): one visit mark per site of the Presente, worth 0, never mapped by a reward event.
        val visits = AchievementCatalogue.presente.filter { AchievementCatalogue.isVisit(it) }
        assertEquals(br.com.ressonancia.core.content.SiteCatalogue.sites.filter { it.inEra(era) != null }.map { "ach:presente:${it.id}:visita:SCENE" }, visits.map { it.key })
        assertTrue(visits.all { it.amount == 0 && it.actNumber == null && it.engineKey == null })
        val all = AchievementCatalogue.presente - visits.toSet()
        val routeFormat = Regex("^ach:presente:[a-z_]+:[a-z_]+:(FIGHT|BONUS|ENDING)$")
        for (a in all) {
            assertEquals(era, a.eraId)
            assertTrue("${a.key} sem valor", a.amount > 0)
            assertEquals(a, AchievementCatalogue.byKey(a.key))
            if (a.kind == null) {
                assertTrue(a.key, Regex("^oneoff:[a-z_]+$").matches(a.key))
                assertNull(a.engineKey)
            } else {
                assertTrue(a.key, routeFormat.matches(a.key))
                assertEquals(AchievementCatalogue.keyOf(era, a.siteId, a.variantId, a.kind!!), a.key)
                assertNotNull(a.engineKey)
            }
        }
        assertEquals(listOf(AchievementCatalogue.ONEOFF_FIRST_KAEL_VICTORY, AchievementCatalogue.ONEOFF_FIRST_UNISON).map { "oneoff:$it" },
            all.filter { it.kind == null }.map { it.key })
        assertEquals(1, all.count { it.kind == AchievementKind.ENDING })
        assertNull(AchievementCatalogue.byKey("ach:presente:vila:vila:BOSS"))
        // O valor de cada chave é o que a cena promete ("N Diamantes pela vitória"): o mesmo número do catálogo para o evento do motor.
        for (act in world.acts.indices) for (o in world.act(act).options) for (c in branchesOf(o, provas = true).flatten().distinct()) {
            val id = when (c) {
                is JourneyConsequence.Combat -> c.combatKey to c.reward
                is JourneyConsequence.BonusReward -> AchievementCatalogue.BONUS_PREFIX + c.rewardKey to c.kind
                else -> null
            } ?: continue
            val a = AchievementCatalogue.keyForVictoryId("journey:x:1:act${act + 1}:${id.first}", world)!!
            assertEquals(a.key, CollectionCatalogue.rewardFor(id.second), a.amount)
        }
        assertEquals(CollectionCatalogue.rewardFor(VictoryRewardKind.JOURNEY_COMPLETE), AchievementCatalogue.keyForVictoryId("journey:x:1:complete")!!.amount)
        assertEquals(CollectionCatalogue.REWARD_ENDING, CollectionCatalogue.rewardFor(VictoryRewardKind.JOURNEY_COMPLETE))
    }

    // ---------------------------------------------------------------- todas as rotas

    /** Each consequence list [option] can apply: the 0.3.0 one, or (with Provas) every branch of its Prova. */
    private fun branchesOf(option: JourneyOption, provas: Boolean): List<List<JourneyConsequence>> {
        val prova = option.prova?.takeIf { provas } ?: return listOf(option.consequences)
        return listOf(prova.onSuccess, prova.onSuccess + prova.onRelic, prova.onFailure)
    }

    /** Every route of [def] (visible options of each act, every Prova branch), as the list of branches taken, one per act. */
    private fun routes(def: JourneyDefinition, provas: Boolean): List<List<Pair<JourneyAct, List<JourneyConsequence>>>> =
        def.acts.fold(listOf(emptyList())) { acc, act ->
            val choices = act.options.filter { it.visibleWith(provas) }.flatMap { branchesOf(it, provas) }.map { act to it }
            acc.flatMap { prefix -> choices.map { prefix + it } }
        }

    /** The victory ids the engine emits for [route], with the engine's own id function (local) and the remote form (no seed). */
    private fun idsOf(adv: AdventureState, route: List<Pair<JourneyAct, List<JourneyConsequence>>>): List<String> {
        val local = route.flatMapIndexed { i, (_, cs) ->
            cs.mapNotNull {
                when (it) {
                    is JourneyConsequence.Combat -> JourneyDirector.victoryId(adv, i, it.combatKey)
                    is JourneyConsequence.BonusReward -> JourneyDirector.victoryId(adv, i, AchievementCatalogue.BONUS_PREFIX + it.rewardKey)
                    else -> null
                }
            }
        } + "journey:${adv.adventureId}:${adv.seed}:complete"
        return local + local.map { it.replace(":${adv.seed}:", ":") }
    }

    @Test fun everyRouteOfWorld1WithAndWithoutProvasEmitsOnlyIdsWithAKey() {
        val adv = JourneyScript().create(42L, provas = false)
        val reached = mutableSetOf<String>()
        for (provas in listOf(false, true)) {
            val all = routes(world, provas)
            assertTrue(all.size >= if (provas) 2 * 4 * 3 * 4 else 2 * 2 * 3 * 2)
            for (route in all) {
                val ids = idsOf(adv, route)
                val keys = ids.map { id -> AchievementCatalogue.keyForVictoryId(id, world) ?: error("sem chave: $id (provas=$provas)") }
                reached += keys.map { it.key }
                // the remote form of an id has the same key as the local one
                val half = ids.size / 2
                assertEquals(keys.take(half), keys.drop(half))
                // a route never maps two different engine events to the same key
                assertEquals(ids.take(half).toString(), half, keys.take(half).map { it.key }.distinct().size)
            }
        }
        assertEquals("toda chave de rota é alcançável e só elas", routeKeys.map { it.key }.toSet(), reached)
    }

    @Test fun realJourneysPlayedByTheBotOnlyEmitEventsWithAKey() {
        val sc = Scenario(Profile.BOT to Profile.BOT, GameMode.SOLO_BOT, DeckPolicy.DEFAULT, OwnedPolicy.BASE)
        val played = mutableMapOf<String, Int>()
        for ((config, provas) in listOf(RulesetCatalogue.rulesetJ1 to false, RulesetCatalogue.rulesetJ1 to true,
            RulesetCatalogue.rulesetJ2 to false, RulesetCatalogue.rulesetJ2 to true)) {
            var provasPlayed = 0
            for (seed in 1L..4L) {
                val r = JourneyPlaytestHarness.runJourney(seed, sc, provas = provas, config = config)
                val label = "${config.rulesetVersion}/provas=$provas#$seed"
                assertTrue("$label: ${r.violations.take(3)}", r.violations.isEmpty())
                assertTrue(label, r.completed)
                val events = r.finalAdventure.journey!!.rewardEvents
                for (e in events) assertNotNull("$label: ${e.victoryId} sem chave", AchievementCatalogue.keyFor(e, world))
                val keys = events.map { AchievementCatalogue.keyFor(it, world)!! }
                val paid = PlayerCollection().applyRewardEvents(events, world)
                assertEquals(label, keys.distinctBy { it.key }.sumOf { it.amount }, paid.granted)
                assertEquals(label, 0, paid.collection.applyRewardEvents(events, world).granted)
                provasPlayed += r.finalAdventure.journey!!.provaResults.size
                played[label] = events.size
            }
            if (provas) assertTrue("${config.rulesetVersion}: nenhuma Prova jogada nas seeds", provasPlayed > 0)
        }
        println("eventos por jornada: $played")
    }

    @Test fun unknownOrForeignEventsHaveNoKeyAndLocalAndRemoteIdsShareTheKey() {
        for (id in listOf(
            "journey:x:1:act9:foo", "c1:a1", "journey:x:1:act2:vila", "journey:x:1:act1:foo", "journey:x:1:act1:bonus_vila",
            "journey:x:1:act01:vila", "journey:x:1:act0:vila", "journey:x:1:actA:vila", "journey::complete", "journey:complete", "act1:vila",
            "reward:journey:x:1:act1:vila", "journey:x:1:act5:sentinela", "journey:x:1:act4:kael", "oneoff:first_unison", ""
        )) assertNull(id, AchievementCatalogue.keyForVictoryId(id, world))
        assertNull(AchievementCatalogue.keyFor(JourneyRewardEvent("c1:a1", VictoryRewardKind.COMMON), world))
        // the same ids pay nothing in a definition outside the catalogue (a synthetic journey has no authored keys)
        val synthetic = world.copy(id = "sintetica_sem_catalogo")
        assertNull(AchievementCatalogue.keyForVictoryId("journey:x:1:act1:vila", synthetic))
        assertNull(AchievementCatalogue.keyForVictoryId("journey:x:1:complete", synthetic))
        // local (with seed) and remote (without) -> the same key; the id is read from the end, whatever the adventure id holds
        val pairs = listOf(
            "journey:jr_7:7:act2:caravana" to "journey:jr_7:act2:caravana",
            "journey:jr_7:7:act2:bonus_caravana" to "journey:jr_7:act2:bonus_caravana",
            "journey:jr_7:-99:complete" to "journey:jr_7:complete",
            "journey:remote_a:b:c:3:act4:sentinela" to "journey:remote_a:b:c:act4:sentinela"
        )
        for ((local, remote) in pairs) {
            val a = AchievementCatalogue.keyForVictoryId(local, world)
            assertNotNull(local, a)
            assertEquals(local, a, AchievementCatalogue.keyForVictoryId(remote, world))
        }
        assertEquals("ach:presente:ponte_brasas:caravana:BONUS", AchievementCatalogue.keyForVictoryId("journey:j:1:act2:bonus_caravana")!!.key)
        assertEquals("ach:presente:sino:final_kael:ENDING", AchievementCatalogue.keyForVictoryId("journey:j:1:complete")!!.key)
        assertEquals("ach:presente:ruinas_sentinela:sentinela:FIGHT", AchievementCatalogue.keyForVictoryId("journey:j:1:act4:sentinela")!!.key)
    }

    // ---------------------------------------------------------------- §2.4 no pagamento

    private val routeA = listOf("opt_j1_vila", "opt_j2_caravana", "opt_j3_descansar", "opt_j4_sentinela", "opt_j5_kael")
    private val routeB = listOf("opt_j1_rastros", "opt_j2_pantano", "opt_j3_ponte", "opt_j4_ravinas", "opt_j5_kael")

    private fun eventsOf(seed: Long, path: List<String>, provas: Boolean = false, puzzleSuccess: Boolean = true): List<JourneyRewardEvent> {
        val s = JourneyScript("p$seed")
        val end = s.play(s.create(seed, provas), path, puzzleSuccess)
        assertEquals(JourneyPhase.FINISHED, end.journey!!.phase)
        return end.journey!!.rewardEvents
    }

    private fun sumOf(keys: List<Achievement>) = keys.distinctBy { it.key }.sumOf { it.amount }

    @Test fun onlyCatalogueKeysPayAndEachKeyPaysOncePerProfile() {
        val a1 = eventsOf(1L, routeA)
        val a2 = eventsOf(2L, routeA)
        assertTrue("jornadas diferentes, ids diferentes", a1.map { it.victoryId }.intersect(a2.map { it.victoryId }.toSet()).isEmpty())
        val first = PlayerCollection().applyRewardEvents(a1, world)
        val expectedA = sumOf(a1.map { AchievementCatalogue.keyFor(it, world)!! })
        assertEquals(CollectionCatalogue.REWARD_COMMON * 2 + CollectionCatalogue.REWARD_CARAVAN + CollectionCatalogue.REWARD_ELITE +
            CollectionCatalogue.REWARD_BOSS + CollectionCatalogue.REWARD_ENDING, expectedA)
        assertEquals(expectedA, first.granted)
        assertEquals(a1, first.paid.map { it.first })
        // the same route in another journey: nothing new
        val second = first.collection.applyRewardEvents(a2, world)
        assertEquals(0, second.granted)
        assertTrue(second.paid.isEmpty())
        assertEquals(first.collection, second.collection)
        // replaying the same list: 0
        assertEquals(0, first.collection.applyRewardEvents(a1, world).granted)
        // the same journey seen by a remote room (ids without the seed): 0
        val remote = a1.map { it.copy(victoryId = it.victoryId.replace(":1:", ":")) }
        assertTrue(remote.all { ":1:" !in it.victoryId })
        assertEquals(0, first.collection.applyRewardEvents(remote, world).granted)
        // ... and paid first remotely, the local list pays nothing again
        val viaRemote = PlayerCollection().applyRewardEvents(remote, world)
        assertEquals(expectedA, viaRemote.granted)
        assertEquals(0, viaRemote.collection.applyRewardEvents(a1, world).granted)
        // another route pays only what is new for this profile (rastros, ravinas), never the route twice
        val b = eventsOf(3L, routeB)
        val third = first.collection.applyRewardEvents(b, world)
        assertEquals(CollectionCatalogue.REWARD_COMMON * 2, third.granted)
        assertEquals(listOf("ach:presente:vila:rastros:FIGHT", "ach:presente:ruinas_sentinela:ravinas:FIGHT"), third.paid.map { it.second.key })
        // the profile now has every route key of the Presente: P minus the oneoff (the app pays those)
        assertEquals(AchievementCatalogue.budget(era) - AchievementCatalogue.presente.filter { it.kind == null }.sumOf { it.amount },
            third.collection.diamonds)
        assertEquals(routeKeys.map { it.key }.sorted(), third.collection.redeemedAchievementKeys.toList())
    }

    @Test fun twoEventsOfOneListWithTheSameKeyPayOnceAndUnknownOnesNever() {
        val events = listOf(
            JourneyRewardEvent("journey:jA:1:act1:vila", VictoryRewardKind.COMMON),
            JourneyRewardEvent("journey:jB:2:act1:vila", VictoryRewardKind.COMMON),
            JourneyRewardEvent("journey:jA:act1:vila", VictoryRewardKind.COMMON),
            JourneyRewardEvent("journey:jA:1:act9:foo", VictoryRewardKind.BOSS),
            JourneyRewardEvent("c1:a1", VictoryRewardKind.BOSS)
        )
        val paid = PlayerCollection().applyRewardEvents(events, world)
        assertEquals(CollectionCatalogue.REWARD_COMMON, paid.granted)
        assertEquals(listOf(events[0].victoryId), paid.paid.map { it.first.victoryId })
        assertEquals(setOf("ach:presente:vila:vila:FIGHT"), paid.collection.redeemedAchievementKeys)
        assertTrue("um id sem chave nunca vira chave", paid.collection.legacyRedeemedIds.isEmpty())
        val unknownOnly = PlayerCollection().applyRewardEvents(events.drop(3), world)
        assertEquals(0, unknownOnly.granted)
        assertEquals(PlayerCollection(), unknownOnly.collection)
        // discoveryOf: the one function the UI and the payment share
        val fresh = PlayerCollection().discoveryOf(events[0], world)
        assertEquals(CollectionCatalogue.REWARD_COMMON, fresh.payable)
        val known = paid.collection.discoveryOf(events[1], world)
        assertTrue(known.alreadyRedeemed)
        assertEquals(0, known.payable)
        assertEquals(fresh.achievement, known.achievement)
        val none = paid.collection.discoveryOf(events[4], world)
        assertNull(none.achievement)
        assertEquals(0, none.payable)
        assertTrue(paid.collection.isRedeemed("ach:presente:vila:vila:FIGHT"))
    }

    @Test fun provaBranchesPayTheSameFightKeyAndLoansAreNotInTheBudget() {
        // the seals failed -> the same Sentinela fight as "Enfrentar": the same key; aligned -> no fight, no key
        val viaFight = eventsOf(4L, routeA)
        val sealsFailed = eventsOf(5L, listOf("opt_j1_vila", "opt_j2_pantano", "opt_j3_descansar", "opt_j4_selos", "opt_j5_kael"), provas = true, puzzleSuccess = false)
        val sealsAligned = eventsOf(6L, listOf("opt_j1_vila", "opt_j2_pantano", "opt_j3_descansar", "opt_j4_selos", "opt_j5_kael"), provas = true, puzzleSuccess = true)
        val sentinela = "ach:presente:ruinas_sentinela:sentinela:FIGHT"
        fun keys(es: List<JourneyRewardEvent>) = es.map { AchievementCatalogue.keyFor(it, world)!!.key }
        assertTrue(sentinela in keys(viaFight))
        assertTrue(sentinela in keys(sealsFailed))
        assertTrue(sentinela !in keys(sealsAligned))
        val paidByFight = PlayerCollection().applyRewardEvents(viaFight, world).collection
        assertEquals(0, paidByFight.applyRewardEvents(sealsFailed.filter { "act4" in it.victoryId }, world).granted)
        // a loan never emits a reward event, and no achievement comes from a LoanChoice
        val s = JourneyScript("loan")
        var a = s.playAct(s.create(9L, provas = false), "opt_j1_vila")
        a = s.commit(a, "opt_j2_pantano")
        assertEquals(JourneyPhase.LOAN_PICK, a.journey!!.phase)
        val before = a.journey!!.rewardEvents
        a = s.step(a)
        assertEquals(before, a.journey!!.rewardEvents)
        assertTrue(a.journey!!.loaned.values.flatten().isNotEmpty())
        val loanActs = world.acts.withIndex().filter { (_, act) -> act.options.any { o -> branchesOf(o, true).flatten().any { it is JourneyConsequence.LoanChoice } } }
        assertTrue(loanActs.isNotEmpty())
        for (a2 in routeKeys) assertTrue(a2.key, a2.engineKey == AchievementCatalogue.COMPLETE_SEGMENT ||
            a2.engineKey in AchievementCatalogue.engineKeysOf(world.act(a2.actNumber!! - 1)))
    }

    // ---------------------------------------------------------------- Voltéria (Etapa 4, Passo 2: B4.3 e B4.7)

    private val volteria = JourneyCatalogue.volteria
    private val volteriaEra = AchievementCatalogue.ERA_VOLTERIA

    @Test fun volteriaKeysAreWellFormedOnCatalogueSitesAndTheEraIsNotPayable() {
        val all = AchievementCatalogue.volteria
        assertEquals(all.size, all.map { it.key }.distinct().size)
        val format = Regex("^ach:futuro_volteria:[a-z_]+:[a-z_]+:(FIGHT|BONUS|ENDING|SCENE)$")
        for (a in all) {
            assertEquals(volteriaEra, a.eraId)
            assertTrue(a.key, format.matches(a.key))
            // B5.12: as marcas de visita valem 0; as variantes de eco (SCENE) têm valor próprio; as rotas têm valor.
            if (AchievementCatalogue.isVisit(a)) assertEquals(a.key, 0, a.amount)
            else if (a.kind == AchievementKind.SCENE) assertEquals(a.key, CollectionCatalogue.VOLTERIA_REWARD_ECHO_SCENE, a.amount)
            else assertTrue("${a.key} sem valor", a.amount > 0)
            assertEquals(a, AchievementCatalogue.byKey(a.key))
            assertNotNull("${a.key}: local fora do catálogo central", br.com.ressonancia.core.content.SiteCatalogue.site(a.siteId))
            assertNotNull("${a.key}: local sem nome em Voltéria", br.com.ressonancia.core.content.SiteCatalogue.site(a.siteId)!!.inEra(volteriaEra))
            assertTrue(a.key, !AchievementCatalogue.isPayable(a))
        }
        assertTrue("sem conquistas avulsas próprias", all.none { it.kind == null })
        assertEquals(listOf("ach:futuro_volteria:sino:final_aurora:ENDING"), all.filter { it.kind == AchievementKind.ENDING }.map { it.key })
        // payable = false lido do catálogo de eras; o Presente continua pagando.
        assertTrue(!br.com.ressonancia.core.content.EraCatalogue.era(volteriaEra).payable)
        assertTrue(br.com.ressonancia.core.content.EraCatalogue.era(era).payable)
        assertTrue(!AchievementCatalogue.paysIn(volteria))
        assertTrue(AchievementCatalogue.paysIn(world))
        assertEquals(volteriaEra, AchievementCatalogue.eraOf(volteria))
        // Os sítios da chave e o local do ato (cena) são os mesmos no catálogo central.
        for (a in all.filter { it.actNumber != null }) {
            val site = br.com.ressonancia.core.content.SiteCatalogue.siteOfScene(volteriaEra, volteria.act(a.actNumber!! - 1).sceneId)
            assertEquals(a.key, a.siteId, site?.id)
        }
        assertEquals("sino", br.com.ressonancia.core.content.SiteCatalogue.siteOfScene(volteriaEra, volteria.acts.last().sceneId)!!.id)
    }

    @Test fun everyRouteOfVolteriaWithAndWithoutProvasEmitsOnlyIdsWithAKey() {
        val adv = JourneyScript().create(42L, provas = false)
        val reached = mutableSetOf<String>()
        for (provas in listOf(false, true)) {
            val all = routes(volteria, provas)
            assertTrue(all.size >= if (provas) 2 * 4 * 3 * 4 else 2 * 2 * 3 * 1)
            for (route in all) {
                val ids = idsOf(adv, route)
                val keys = ids.map { id -> AchievementCatalogue.keyForVictoryId(id, volteria) ?: error("sem chave: $id (provas=$provas)") }
                reached += keys.map { it.key }
                val half = ids.size / 2
                assertEquals(keys.take(half), keys.drop(half))
                assertEquals(ids.take(half).toString(), half, keys.take(half).map { it.key }.distinct().size)
                assertTrue(keys.all { it.eraId == volteriaEra })
            }
        }
        // As chaves de cena (Passo 3) não saem de evento de recompensa: o códex as grava ao sair da cena (VolteriaEchoesTest).
        assertEquals("toda chave de Voltéria é alcançável e só elas", AchievementCatalogue.volteria.filter { it.kind != AchievementKind.SCENE }.map { it.key }.toSet(), reached)
        // Um id de Voltéria nunca vira chave do Presente (e vice-versa): o catálogo escolhe a era pela definição.
        assertNull(AchievementCatalogue.keyForVictoryId("journey:x:1:act1:mercado", world))
        assertNull(AchievementCatalogue.keyForVictoryId("journey:x:1:act1:vila", volteria))
        assertEquals("ach:futuro_volteria:sino:final_aurora:ENDING", AchievementCatalogue.keyForVictoryId("journey:x:1:complete", volteria)!!.key)
    }

    @Test fun nothingOfVolteriaCreditsDiamantesNorRecordsARedeemedKey() {
        val sc = Scenario(Profile.BOT to Profile.BOT, GameMode.SOLO_BOT, DeckPolicy.DEFAULT, OwnedPolicy.BASE)
        for (provas in listOf(false, true)) for (seed in 1L..3L) {
            val r = JourneyPlaytestHarness.runJourney(seed, sc, definition = volteria, provas = provas, config = RulesetCatalogue.localJourneyRuleset)
            val label = "volteria/provas=$provas#$seed"
            assertTrue("$label: ${r.violations.take(3)}", r.violations.isEmpty())
            assertTrue(label, r.completed)
            val events = r.finalAdventure.journey!!.rewardEvents
            assertTrue(label, events.isNotEmpty())
            for (e in events) {
                val d = PlayerCollection().discoveryOf(e, volteria)
                assertNotNull("$label: ${e.victoryId} sem chave", d.achievement)
                assertTrue(label, !d.eraPays)
                assertEquals(label, 0, d.payable)
            }
            val start = PlayerCollection(diamonds = 7)
            val paid = start.applyRewardEvents(events, volteria)
            assertEquals(label, 0, paid.granted)
            assertTrue(label, paid.paid.isEmpty())
            assertEquals("$label: nada vai para redeemedAchievementKeys", start, paid.collection)
            for (e in events) assertEquals(label, 0, start.grantDiscovery(e, volteria).granted)
        }
        // Um perfil que já pagou o Presente continua igual depois de Voltéria.
        val presentePaid = PlayerCollection().applyRewardEvents(eventsOf(11L, routeA), world).collection
        val volteriaEvents = AchievementCatalogue.volteria.filter { it.kind != AchievementKind.SCENE }.map { a ->
            JourneyRewardEvent(if (a.kind == AchievementKind.ENDING) "journey:v:1:complete" else "journey:v:1:act${a.actNumber}:${a.engineKey}", VictoryRewardKind.COMMON)
        }
        assertEquals(presentePaid, presentePaid.applyRewardEvents(volteriaEvents, volteria).collection)
    }

    /**
     * (d) B5.12 (Etapa 5): C(volteria) é o custo de catálogo das cartas com o eraId da era (13 × 40, à venda ou não, sem o desconto da
     * primeira compra), e P(volteria) a soma das chaves dela, os dois lidos do catálogo.
     */
    @Test fun budgetOfVolteriaFitsTheBand() {
        val p = AchievementCatalogue.budget(volteriaEra)
        val c = AchievementCatalogue.eraCardCost(volteriaEra)
        assertEquals(AchievementCatalogue.eraCards(volteriaEra).size * CollectionCatalogue.CARD_PRICE, c)
        assertEquals(AchievementCatalogue.volteria.sumOf { it.amount }, p)
        // Valores fixados (B5.12): uma mudança silenciosa no catálogo quebra aqui, não só na faixa de r.
        assertEquals("P(volteria) lido do catálogo", 155, p)
        assertEquals("C(volteria) lido do catálogo", 520, c)
        val r = p.toDouble() / c
        println("volteria: P=$p C=$c r=$r")
        assertTrue("r(volteria) = $p/$c = $r fora de 0,25..0,35", r in 0.25..0.35)
        assertTrue("folga até 160 para o final da lembrança (0.7)", 160.0 / c in 0.25..0.35)
    }

    @Test fun redeemedKeysAreSerializedInAscendingOrderWhateverTheInsertionOrder() {
        val json = Json { encodeDefaults = true }
        val kaelFirst = PlayerCollection()
            .grantDiscovery(JourneyRewardEvent("journey:j:1:act5:kael", VictoryRewardKind.BOSS), world).collection
            .grantDiscovery(JourneyRewardEvent("journey:j:1:act1:vila", VictoryRewardKind.COMMON), world).collection
            .grantDiscovery(JourneyRewardEvent("journey:j:1:act2:caravana", VictoryRewardKind.COMMON), world).collection
        val text = json.encodeToString(PlayerCollection.serializer(), kaelFirst)
        val sorted = kaelFirst.redeemedAchievementKeys.sorted()
        assertEquals(sorted, kaelFirst.redeemedAchievementKeys.toList())
        assertTrue(text, text.contains(sorted.joinToString(",") { "\"$it\"" }))
        assertEquals(kaelFirst, json.decodeFromString(PlayerCollection.serializer(), text))
        assertTrue(!text.contains("rewardedVictoryIds"))
    }
}

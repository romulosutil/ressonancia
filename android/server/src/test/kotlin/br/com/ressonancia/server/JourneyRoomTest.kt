package br.com.ressonancia.server

import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyConsequence
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.remote.*
import br.com.ressonancia.core.rules.GameEngine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.*
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URI
import java.nio.file.Files
import java.security.SecureRandom
import java.util.UUID

/**
 * Journey rooms (5.0-J.1, protocol 3): two simulated phones play a whole journey over real HTTP, bot-driven, through the loan, the
 * merchant, the decks, the blessings, a defeat + retry and a server restart in the middle of two-person steps. Protocol-2 clients are
 * refused with a clear message and nothing changes; classic rooms keep their exact behaviour.
 */
class JourneyRoomTest {
    private val tokens = mapOf(HeroId.RHEN to "a".repeat(64), HeroId.ILSA to "b".repeat(64))
    private fun id() = UUID.randomUUID().toString()
    private fun service(store: RoomStore) = RoomService(store, object : SecureRandom() { override fun nextLong(): Long = 20261019L })
    private fun store(name: String) = RoomStore(Files.createTempDirectory(name))
    private fun expect(code: String, status: Int? = null, block: () -> Unit): RoomException =
        try { block(); fail("Expected $code"); throw AssertionError() } catch (e: RoomException) {
            assertEquals(code, e.code); status?.let { assertEquals(it, e.status) }; e
        }

    private fun journeyRoom(s: RoomService): String {
        val code = s.create(tokens.getValue(HeroId.RHEN), RoomRegistration.journey(id(), HeroId.RHEN)).code
        s.join(code, tokens.getValue(HeroId.ILSA), RoomRegistration.journey(id(), HeroId.ILSA))
        return code
    }
    private fun send(s: RoomService, code: String, hero: HeroId, kind: RemoteCommandKind, option: String? = null,
        deck: List<CardAbilityId>? = null, owned: List<CardAbilityId>? = null, plan: HeroTurnPlan? = null): RemoteRoomView {
        val v = s.view(code, tokens.getValue(hero))
        return s.command(code, tokens.getValue(hero), RemoteCommand(id(), v.context, v.revision, kind, plan, option, null, v.result?.resultId, deck, owned))
    }
    private fun base(hero: HeroId) = CollectionCatalogue.baseAbilities(hero)
    private fun walkToDeck(s: RoomService, code: String) {
        // Act 1: both vote the first option -> straight to the deck step (no loan, no merchant).
        val option = s.view(code, tokens.getValue(HeroId.RHEN)).scene.options.first().optionId
        for (hero in HeroId.entries) send(s, code, hero, RemoteCommandKind.VOTE, option = option)
        assertEquals(JourneyPhase.DECK, s.view(code, tokens.getValue(HeroId.RHEN)).journey!!.phase)
    }

    // ------------------------------------------------------------------------------------------------ the whole journey

    @Test fun twoPhonesPlayAWholeJourneyOverHttpWithRestartsRetryMerchantDecksAndBlessings() {
        val st = store("journey-full"); var s = service(st)
        var server = RemoteServer(s, port = 0, requestLimit = 1_000_000).also { it.start() }
        var clients = tokens.mapValues { RemoteHttpClient("http://127.0.0.1:${server.port}", it.value) }
        fun restart() {
            server.close(); s = service(st); server = RemoteServer(s, port = 0, requestLimit = 1_000_000).also { it.start() }
            clients = tokens.mapValues { RemoteHttpClient("http://127.0.0.1:${server.port}", it.value) }
        }
        try {
            val created = clients.getValue(HeroId.RHEN).create(RoomRegistration.journey(id(), HeroId.RHEN))
            val code = created.code
            assertEquals(RemoteProtocol.JOURNEY_VERSION, created.protocolVersion)
            assertEquals(RulesetCatalogue.remoteJourneyRuleset.rulesetVersion, created.rulesetVersion)
            assertEquals(JourneyPhase.SCENE, created.journey!!.phase)
            assertFalse(created.partnerJoined)
            val joined = clients.getValue(HeroId.ILSA).join(code, RoomRegistration.journey(id(), HeroId.ILSA))
            assertTrue(joined.partnerJoined); assertEquals(HeroId.ILSA, joined.hero)

            fun view(hero: HeroId) = clients.getValue(hero).view(code)
            fun issue(hero: HeroId, kind: RemoteCommandKind, option: String? = null, plan: HeroTurnPlan? = null, card: String? = null,
                deck: List<CardAbilityId>? = null, owned: List<CardAbilityId>? = null): RemoteRoomView {
                val v = view(hero)
                val command = RemoteCommand(id(), v.context, v.revision, kind, plan, option, card, v.result?.resultId, deck, owned)
                val response = clients.getValue(hero).command(code, command)
                assertEquals(response, clients.getValue(hero).command(code, command)) // lost response: the same request answers the same view
                return response
            }
            fun authoritative() = st.loadAll().single()

            val definition = JourneyCatalogue.world1
            fun wanted(actIndex: Int, option: (List<JourneyConsequence>) -> Boolean) =
                (definition.act(actIndex).options.firstOrNull { option(it.consequences) } ?: definition.act(actIndex).options.first()).optionId
            // Loan acts take the loan option; act 3 visits the merchant; the rest take the first option.
            fun optionFor(actIndex: Int): String = when (actIndex) {
                1, 3 -> wanted(actIndex) { c -> c.any { it is JourneyConsequence.LoanChoice } }
                2 -> wanted(actIndex) { c -> c.any { it is JourneyConsequence.OpenMerchant } }
                else -> definition.act(actIndex).options.first().optionId
            }

            var retried = false
            var restartedInDeck = false
            var restartedInMerchant = false
            var merchantSeen = false
            var loanSeen = false
            val perksSeen = mutableListOf<JourneyPerkId>()
            val phasesSeen = linkedSetOf<JourneyPhase>()
            var steps = 0
            while (true) {
                check(steps++ < 900) { "A jornada não terminou: ${view(HeroId.RHEN).journey}" }
                val v = view(HeroId.RHEN)
                val j = v.journey!!
                phasesSeen += j.phase
                if (j.phase == JourneyPhase.FINISHED) break
                if (v.awaitingResultAck) {
                    for (hero in HeroId.entries) if (!view(hero).ownResultAck) issue(hero, RemoteCommandKind.ACK_RESULT)
                    continue
                }
                if (v.combat != null) {
                    assertEquals(JourneyPhase.COMBAT, j.phase)
                    assertEquals("o combate leva o nível do ato", j.actIndex + 1, v.combat!!.modifiers!!.level)
                    assertEquals(j.actIndex + 1, view(HeroId.ILSA).combat!!.modifiers!!.level)
                    val combat = authoritative().adventure.activeCombat!!
                    when (combat.phase) {
                        CombatPhase.PLANNING -> {
                            // Physical IDs are opaque and every card keeps its owner (12 + 12), deck of the journey included.
                            val cards = listOf(combat.rhen, combat.ilsa).flatMap { h -> h.hand.flatMap { it.members } + h.drawPile + h.discardPile + h.exilePile.map { it.physicalCard } }
                            if (combat.turnNumber == 1) {
                                assertEquals(24, cards.map { it.id }.distinct().size)
                                assertEquals(12, cards.count { it.owner == HeroId.RHEN }); assertEquals(12, cards.count { it.owner == HeroId.ILSA })
                                assertTrue(cards.all { it.id.matches(Regex("[a-f0-9-]{36}")) })
                                assertEquals(3, cards.count { it.owner == HeroId.RHEN && it.abilityId == CardAbilityId.PONTE_FLAMEJANTE })
                            }
                            if (!retried && combat.turnNumber == 1) {
                                // A defeat in the first fight: the same decks, full Vida, a new attempt, the owners preserved.
                                val room = authoritative()
                                val beaten = combat.copy(phase = CombatPhase.DEFEAT, rhen = combat.rhen.copy(hp = 0), ilsa = combat.ilsa.copy(hp = 0))
                                st.save(room.copy(adventure = room.adventure.copy(activeCombat = beaten)))
                                restart()
                                assertEquals(CombatPhase.DEFEAT, view(HeroId.RHEN).combat!!.phase)
                                val defeatView = view(HeroId.ILSA)
                                val after = issue(HeroId.RHEN, RemoteCommandKind.RETRY)
                                assertEquals("attempt_2", after.combat!!.attemptId)
                                assertEquals(CombatPhase.PLANNING, after.combat!!.phase)
                                assertEquals(JourneyPhase.COMBAT, after.journey!!.phase)
                                val next = authoritative().adventure.activeCombat!!
                                assertEquals(room.adventure.journey!!.decks, authoritative().adventure.journey!!.decks)
                                val nextCards = listOf(next.rhen, next.ilsa).flatMap { h -> h.hand.flatMap { it.members } + h.drawPile }
                                assertEquals(12, nextCards.count { it.owner == HeroId.RHEN }); assertEquals(12, nextCards.count { it.owner == HeroId.ILSA })
                                assertTrue(nextCards.none { it.id.startsWith("rhen_") || it.id.startsWith("ilsa_") })
                                // The other seat presses Repeat too: the step already happened, so nothing is applied twice.
                                val late = clients.getValue(HeroId.ILSA).command(code,
                                    RemoteCommand(id(), defeatView.context, defeatView.revision, RemoteCommandKind.RETRY))
                                assertEquals("attempt_2", late.combat!!.attemptId)
                                assertEquals(after.combat!!.turnNumber, late.combat!!.turnNumber)
                                assertEquals(2, authoritative().adventure.attemptCounter)
                                retried = true
                                continue
                            }
                            for (hero in listOf(HeroId.ILSA, HeroId.RHEN)) {
                                val current = authoritative().adventure.activeCombat!!
                                if (!current.planFor(hero).isConfirmed) issue(hero, RemoteCommandKind.CONFIRM,
                                    plan = BotPlanner.plan(current, hero).copy(isConfirmed = false, botPolicyVersion = null))
                            }
                        }
                        CombatPhase.AWAITING_EXCESS_DISCARD -> {
                            val hero = combat.pendingExcessDiscardHero!!
                            issue(hero, RemoteCommandKind.DISCARD, card = GameEngine.chooseBotExcessDiscardStack(combat.hero(hero).hand).primaryPhysicalId)
                        }
                        CombatPhase.VICTORY -> {
                            issue(HeroId.ILSA, RemoteCommandKind.ADVANCE)
                            // Repeating the same step from the other seat (both pressed Continue) is accepted without a second effect.
                            val again = RemoteCommand(id(), v.context, v.revision, RemoteCommandKind.ADVANCE)
                            assertEquals(view(HeroId.RHEN), clients.getValue(HeroId.RHEN).command(code, again))
                        }
                        CombatPhase.DEFEAT -> issue(HeroId.RHEN, RemoteCommandKind.RETRY)
                    }
                    continue
                }
                when (j.phase) {
                    JourneyPhase.SCENE, JourneyPhase.LOAN_PICK, JourneyPhase.PERK_PICK -> {
                        val options = v.scene.options.map { it.optionId }
                        val chosen = when (j.phase) {
                            JourneyPhase.SCENE -> optionFor(j.actIndex)
                            JourneyPhase.LOAN_PICK -> { loanSeen = true; assertEquals(j.pendingLoanCandidates.map { JourneyDirector.LOAN_PREFIX + it.code }, options); options.first() }
                            else -> { assertEquals(j.pendingPerkOffer.map { JourneyDirector.PERK_PREFIX + it.code }, options); options.first() }
                        }
                        if (j.phase == JourneyPhase.PERK_PICK) perksSeen += j.pendingPerkOffer.first()
                        if (j.phase == JourneyPhase.SCENE && j.actIndex == 0 && options.size > 1) {
                            // Divergent votes: the leader's decides, and each seat only ever sees its own vote before the room decides.
                            val other = options.first { it != chosen }
                            val first = issue(HeroId.RHEN, RemoteCommandKind.VOTE, option = other)
                            assertEquals(other, first.ownVote); assertNull(view(HeroId.ILSA).ownVote); assertTrue(view(HeroId.ILSA).partnerVoted)
                            val leader = v.narrativeLeader
                            val decided = issue(HeroId.ILSA, RemoteCommandKind.VOTE, option = chosen)
                            assertEquals(if (leader == HeroId.RHEN) other else chosen, decided.journey!!.currentOptionId)
                        } else for (hero in HeroId.entries) issue(hero, RemoteCommandKind.VOTE, option = chosen)
                    }
                    JourneyPhase.MERCHANT -> {
                        merchantSeen = true
                        // Rhen "buys" Corte Solar on his own device and leaves; the journey waits for Ilsa, surviving a server restart.
                        val bought = listOf(CardAbilityId.CORTE_SOLAR)
                        val one = issue(HeroId.RHEN, RemoteCommandKind.MERCHANT_DONE, owned = bought)
                        assertEquals(JourneyPhase.MERCHANT, one.journey!!.phase)
                        assertEquals(setOf(HeroId.RHEN), one.journey!!.merchantDone)
                        assertEquals(setOf(CardAbilityId.CORTE_SOLAR), one.journey!!.owned[HeroId.RHEN])
                        assertEquals(setOf(HeroId.RHEN), view(HeroId.ILSA).journey!!.merchantDone)
                        if (!restartedInMerchant) { restart(); restartedInMerchant = true; assertEquals(setOf(HeroId.RHEN), view(HeroId.ILSA).journey!!.merchantDone) }
                        val rhenAgain = RemoteCommand(id(), one.context, one.revision, RemoteCommandKind.MERCHANT_DONE, owned = bought)
                        val e = try { clients.getValue(HeroId.RHEN).command(code, rhenAgain); null } catch (e: RemoteHttpException) { e }
                        assertNotNull("sair duas vezes do mercador é recusado", e)
                        val both = issue(HeroId.ILSA, RemoteCommandKind.MERCHANT_DONE, owned = emptyList())
                        // The merchant act has no fight of its own: the journey goes on to the level-up blessing (or the deck, if the option had a fight).
                        assertTrue(both.journey!!.phase == JourneyPhase.PERK_PICK || both.journey!!.phase == JourneyPhase.DECK)
                        assertTrue(both.journey!!.merchantDone.isEmpty())
                        assertEquals(setOf(CardAbilityId.CORTE_SOLAR), both.journey!!.owned[HeroId.RHEN])
                    }
                    JourneyPhase.DECK -> {
                        fun deckOf(hero: HeroId): List<CardAbilityId> {
                            val journey = view(hero).journey!!
                            val extra = journey.loaned[hero].orEmpty().firstOrNull()
                                ?: journey.owned[hero].orEmpty().firstOrNull()
                            return if (extra != null) base(hero).take(2) + extra else base(hero)
                        }
                        val rhenDeck = deckOf(HeroId.RHEN)
                        val ownedRhen = if (merchantSeen) listOf(CardAbilityId.CORTE_SOLAR) else emptyList()
                        val first = issue(HeroId.RHEN, RemoteCommandKind.DECK, deck = rhenDeck, owned = ownedRhen)
                        assertEquals(JourneyPhase.DECK, first.journey!!.phase)
                        assertEquals(setOf(HeroId.RHEN), first.journey!!.deckConfirmed)
                        assertEquals(rhenDeck.toSet(), first.journey!!.decks[HeroId.RHEN]!!.toSet())
                        assertNull(first.combat)
                        // The other phone sees it, and a restart in the middle of the two-person step loses nothing.
                        assertEquals(setOf(HeroId.RHEN), view(HeroId.ILSA).journey!!.deckConfirmed)
                        if (!restartedInDeck) { restart(); restartedInDeck = true; assertEquals(setOf(HeroId.RHEN), view(HeroId.ILSA).journey!!.deckConfirmed) }
                        val second = issue(HeroId.ILSA, RemoteCommandKind.DECK, deck = deckOf(HeroId.ILSA), owned = emptyList())
                        assertEquals(JourneyPhase.COMBAT, second.journey!!.phase)
                        assertNotNull(second.combat); assertTrue(second.journey!!.deckConfirmed.isEmpty())
                        assertEquals(JourneyPhase.COMBAT, view(HeroId.RHEN).journey!!.phase)
                    }
                    else -> fail("fase inesperada ${j.phase}")
                }
            }

            // ---- the end: both phones can pay their own profile, once, with the same ids; the seed never left the server
            val finalRhen = view(HeroId.RHEN); val finalIlsa = view(HeroId.ILSA)
            assertEquals(JourneyPhase.FINISHED, finalRhen.journey!!.phase)
            assertEquals(AdventureNodeId.JOURNEY_END, finalRhen.scene.sceneId)
            assertTrue(retried && restartedInDeck && restartedInMerchant && merchantSeen && loanSeen)
            assertEquals(definition.acts.size, finalRhen.journey!!.actIndex + 1)
            // PUZZLE (0.5.0 Provas) exists only in offline journeys: a remote room never enters it.
            // PUZZLE and POST_FIGHT_LOAN_PICK (B5.9, Voltéria) are offline only: a room never enters them.
            assertEquals(JourneyPhase.entries.toSet() - JourneyPhase.PUZZLE - JourneyPhase.POST_FIGHT_LOAN_PICK, phasesSeen)
            assertEquals(finalRhen.journey!!.perks, perksSeen)
            assertEquals(finalRhen.journey!!.rewardEvents, finalIlsa.journey!!.rewardEvents)
            val adv = authoritative().adventure
            val engineEvents = JourneyDirector.rewardEvents(adv)
            assertEquals(engineEvents.size, finalRhen.journey!!.rewardEvents.size)
            assertEquals(engineEvents.map { it.kind }, finalRhen.journey!!.rewardEvents.map { it.kind })
            val wire = RemoteProtocol.json.encodeToString(RemoteRoomView.serializer(), finalRhen)
            assertFalse("a seed não pode vazar", wire.contains(":${adv.seed}:") || wire.contains("initialSeed"))
            assertTrue(finalRhen.journey!!.rewardEvents.all { it.victoryId.startsWith("journey:${adv.adventureId}:") })
            val mine = PlayerCollection().applyRewardEvents(finalRhen.journey!!.rewardEvents)
            val partner = PlayerCollection().applyRewardEvents(finalIlsa.journey!!.rewardEvents)
            assertTrue(mine.granted > 0); assertEquals(mine.collection.diamonds, partner.collection.diamonds)
            assertEquals(0, mine.collection.applyRewardEvents(finalRhen.journey!!.rewardEvents).granted) // idempotent
            // Nothing is left to do at the end: only the old protocol-2 doorway is still closed.
            assertEquals(emptySet<HeroId>(), finalRhen.journey!!.deckConfirmed)
            val file = Files.readString(st.directory.resolve("$code.json"))
            assertTrue(file.contains("\"journey\""))
        } finally { server.close() }
    }

    // ------------------------------------------------------------------------------------------------ validation

    @Test fun deckAndMerchantCommandsAreValidatedByTheEnginesRulesAndAreIdempotent() {
        val st = store("journey-validate"); val s = service(st)
        val code = journeyRoom(s)
        val rhen = tokens.getValue(HeroId.RHEN)
        // Wrong step: no deck or merchant before their steps; a vote is refused where another command rules.
        expect("CONFLICT") { send(s, code, HeroId.RHEN, RemoteCommandKind.DECK, deck = base(HeroId.RHEN)) }
        expect("CONFLICT") { send(s, code, HeroId.RHEN, RemoteCommandKind.MERCHANT_DONE, owned = emptyList()) }
        walkToDeck(s, code)
        expect("CONFLICT") { send(s, code, HeroId.RHEN, RemoteCommandKind.VOTE, option = JourneyDirector.OPT_DECK_CONFIRM) }
        val before = s.view(code, rhen).revision
        val bad = listOf(
            "sem deck" to { send(s, code, HeroId.RHEN, RemoteCommandKind.DECK) },
            "dois" to { send(s, code, HeroId.RHEN, RemoteCommandKind.DECK, deck = base(HeroId.RHEN).take(2)) },
            "quatro" to { send(s, code, HeroId.RHEN, RemoteCommandKind.DECK, deck = base(HeroId.RHEN) + CardAbilityId.CORTE_SOLAR, owned = listOf(CardAbilityId.CORTE_SOLAR)) },
            "repetida" to { send(s, code, HeroId.RHEN, RemoteCommandKind.DECK, deck = List(3) { base(HeroId.RHEN).first() }) },
            "ponte" to { send(s, code, HeroId.RHEN, RemoteCommandKind.DECK, deck = base(HeroId.RHEN).take(2) + CardAbilityId.PONTE_FLAMEJANTE) },
            "da outra" to { send(s, code, HeroId.RHEN, RemoteCommandKind.DECK, deck = base(HeroId.RHEN).take(2) + CardAbilityId.PRISAO_CRISTAL) },
            "não desbloqueada" to { send(s, code, HeroId.RHEN, RemoteCommandKind.DECK, deck = base(HeroId.RHEN).take(2) + CardAbilityId.CORTE_SOLAR) },
            "relato de carta alheia" to { send(s, code, HeroId.RHEN, RemoteCommandKind.DECK, deck = base(HeroId.RHEN),
                owned = listOf(CardAbilityId.LANCA_DE_CRISTAL)) },
            "relato de carta base" to { send(s, code, HeroId.RHEN, RemoteCommandKind.DECK, deck = base(HeroId.RHEN), owned = base(HeroId.RHEN)) }
        )
        for ((name, attempt) in bad) { expect("INVALID", 400) { attempt() }; assertEquals(name, before, s.view(code, rhen).revision) }
        // A good deck with a card the device says it owns; the same request twice changes nothing more.
        val deck = base(HeroId.RHEN).take(2) + CardAbilityId.CORTE_SOLAR
        val view = s.view(code, rhen)
        val command = RemoteCommand(id(), view.context, view.revision, RemoteCommandKind.DECK, deck = deck, owned = listOf(CardAbilityId.CORTE_SOLAR))
        val once = s.command(code, rhen, command)
        assertEquals(once, s.command(code, rhen, command))
        assertEquals(before + 1, once.revision)
        expect("CONFLICT") { s.command(code, rhen, command.copy(deck = base(HeroId.RHEN))) } // same ID, other content
        expect("CONFLICT") { send(s, code, HeroId.RHEN, RemoteCommandKind.DECK, deck = base(HeroId.RHEN)) } // already confirmed
        // Ilsa's deck is hers: she cannot confirm Rhen's, and the fight starts only when both decks are in.
        assertNull(once.combat)
        val started = send(s, code, HeroId.ILSA, RemoteCommandKind.DECK, deck = base(HeroId.ILSA), owned = emptyList())
        assertEquals(JourneyPhase.COMBAT, started.journey!!.phase)
        val fight = st.loadAll().single().adventure.activeCombat!!
        assertEquals(3, fight.rhen.let { h -> (h.hand.flatMap { it.members } + h.drawPile).count { it.abilityId == CardAbilityId.CORTE_SOLAR } })
        // The fight is running: no more DECK or MERCHANT_DONE.
        expect("CONFLICT") { send(s, code, HeroId.ILSA, RemoteCommandKind.DECK, deck = base(HeroId.ILSA)) }
        expect("CONFLICT") { send(s, code, HeroId.ILSA, RemoteCommandKind.MERCHANT_DONE, owned = emptyList()) }
    }

    @Test fun aClassicRoomRefusesJourneyCommandsAndKeepsItsExactShape() {
        val st = store("journey-classic"); val s = service(st)
        val reg = RoomRegistration(id(), HeroId.RHEN, protocolVersion = RemoteProtocol.CLASSIC_VERSION)
        val code = s.create(tokens.getValue(HeroId.RHEN), reg, viewLevel = 2).code
        s.join(code, tokens.getValue(HeroId.ILSA), RoomRegistration(id(), HeroId.ILSA, protocolVersion = 2), viewLevel = 2)
        expect("CONFLICT") { send(s, code, HeroId.RHEN, RemoteCommandKind.DECK, deck = base(HeroId.RHEN)) }
        expect("CONFLICT") { send(s, code, HeroId.RHEN, RemoteCommandKind.MERCHANT_DONE, owned = emptyList()) }
        for (level in listOf(2, 3, 4)) {
            val v = s.view(code, tokens.getValue(HeroId.RHEN), level)
            assertEquals("a sala clássica continua respondendo protocolo 2", 2, v.protocolVersion)
            assertNull(v.journey); assertEquals("5.0-T.2", v.rulesetVersion)
            val wire = LegacyViewCompat.encode(v, level)
            assertFalse(wire.contains("\"journey\"")); assertFalse(wire.contains("\"modifiers\""))
        }
        // Files of classic rooms do not grow either.
        send(s, code, HeroId.RHEN, RemoteCommandKind.VOTE, option = "opt_rota_vila")
        val file = Files.readString(st.directory.resolve("$code.json"))
        assertFalse(file.contains("deckConfirmed")); assertFalse(file.contains("merchantDone")); assertFalse(file.contains("\"journey\""))
        // And an existing classic room keeps opening after a restart, for an old client and for a new one.
        val again = service(st)
        assertEquals(2, again.view(code, tokens.getValue(HeroId.ILSA), 2).protocolVersion)
        assertEquals("opt_rota_vila", again.view(code, tokens.getValue(HeroId.RHEN), 4).ownVote)
    }

    // ------------------------------------------------------------------------------------------------ compatibility

    @Test fun aProtocol2ClientIsRefusedClearlyAndNothingChanges() {
        val st = store("journey-v2"); val s = service(st)
        val code = journeyRoom(s)
        val rhen = tokens.getValue(HeroId.RHEN)
        val revision = s.view(code, rhen).revision
        val bytes = Files.readAllBytes(st.directory.resolve("$code.json"))
        fun refused(block: () -> Unit) {
            val e = expect("VERSION", 409, block)
            // Same opening as every ruleset conflict, so installed apps show it as written; says what to do.
            assertTrue(e.message, e.message.startsWith("Esta sala usa as regras 5.0-J.1"))
            assertTrue(e.message, e.message.contains("0.3.0") && e.message.contains("Atualize"))
        }
        // Old view levels (no header = 2, 0.2.3/0.2.4 = 3), seated or not.
        for (level in listOf(2, 3)) {
            refused { s.view(code, rhen, level) }
            refused { s.view(code, tokens.getValue(HeroId.ILSA), level) }
            val v = s.view(code, rhen)
            refused { s.command(code, rhen, RemoteCommand(id(), v.context, v.revision, RemoteCommandKind.VOTE, optionId = v.scene.options.first().optionId), level) }
        }
        // A protocol-2 registration (what every 0.2.x app sends) cannot create or join a journey room.
        refused { s.create("c".repeat(64), RoomRegistration(id(), HeroId.RHEN, protocolVersion = 2, rulesetVersion = "5.0-J.1", contentVersion = "0.3.0")) }
        refused { s.create("c".repeat(64), RoomRegistration.journey(id(), HeroId.RHEN), viewLevel = 3) }
        refused { s.join(code, "c".repeat(64), RoomRegistration(id(), HeroId.ILSA, protocolVersion = 2), 2) }
        refused { s.join(code, "c".repeat(64), RoomRegistration(id(), HeroId.ILSA, protocolVersion = 2), 3) }
        refused { s.join(code, "c".repeat(64), RoomRegistration.journey(id(), HeroId.ILSA), 3) }
        assertEquals(revision, s.view(code, rhen).revision)
        assertArrayEquals(bytes, Files.readAllBytes(st.directory.resolve("$code.json")))
        assertEquals(1, st.loadAll().size)
        // The current client is not affected.
        assertEquals(JourneyPhase.SCENE, s.view(code, rhen, 4).journey!!.phase)
        // A protocol no server speaks is still a plain version error.
        expect("VERSION") { s.create("d".repeat(64), RoomRegistration(id(), protocolVersion = 1)) }
        expect("VERSION") { s.create("d".repeat(64), RoomRegistration(id(), protocolVersion = 4)) }
    }

    @Test fun httpHeadersDecideWhoMayEnterAJourneyRoomAndClassicClientsAreServedAsBefore() {
        val st = store("journey-http"); val s = service(st)
        RemoteServer(s, port = 0, requestLimit = 100_000).use { server ->
            server.start()
            val base = "http://127.0.0.1:${server.port}"
            val rhen = RemoteHttpClient(base, tokens.getValue(HeroId.RHEN))
            val code = rhen.create(RoomRegistration.journey(id(), HeroId.RHEN)).code
            fun get(token: String, path: String, header: String?): Pair<Int, String> {
                val conn = URI("$base$path").toURL().openConnection() as HttpURLConnection
                try {
                    conn.setRequestProperty("Authorization", "Bearer $token")
                    header?.let { conn.setRequestProperty(RemoteProtocol.VIEW_HEADER, it) }
                    val status = conn.responseCode
                    return status to (if (status in 200..299) conn.inputStream else conn.errorStream).use { it.readBytes().toString(Charsets.UTF_8) }
                } finally { conn.disconnect() }
            }
            for (header in listOf(null, "2", "3")) {
                val (status, body) = get(tokens.getValue(HeroId.RHEN), "/v1/rooms/$code", header)
                assertEquals(409, status)
                assertEquals("VERSION", Json.parseToJsonElement(body).jsonObject.getValue("code").toString().trim('"'))
                assertTrue(body, body.contains("Esta sala usa as regras 5.0-J.1"))
                assertFalse(body.contains("\"journey\""))
            }
            val (status, body) = get(tokens.getValue(HeroId.RHEN), "/v1/rooms/$code", "4")
            assertEquals(200, status); assertTrue(body.contains("\"journey\"")); assertTrue(body.contains("\"protocolVersion\":3"))
            // A protocol-2 client creating the classic room of its own app version: served exactly as before.
            val oldClient = RemoteHttpClient(base, "d".repeat(64))
            val classic = oldClient.create(RoomRegistration(id(), HeroId.ILSA, protocolVersion = 2))
            assertEquals(2, classic.protocolVersion); assertEquals("5.0-T.2", classic.rulesetVersion); assertNull(classic.journey)
            val (cs, cb) = get("d".repeat(64), "/v1/rooms/${classic.code}", null)
            assertEquals(200, cs); assertTrue(cb.contains("\"protocolVersion\":2")); assertFalse(cb.contains("\"journey\""))
            val health = URI("$base/health").toURL().readText()
            assertTrue(health, health.contains("\"protocolVersion\":3") && health.contains("\"minProtocolVersion\":2"))
        }
    }

    @Test fun theJourneyViewKeepsTheSeedPartnerHandsAndOpponentVotesPrivate() {
        val st = store("journey-privacy"); val s = service(st)
        val code = journeyRoom(s)
        val option = s.view(code, tokens.getValue(HeroId.RHEN)).scene.options.last().optionId
        val voted = send(s, code, HeroId.RHEN, RemoteCommandKind.VOTE, option = option)
        assertEquals(option, voted.ownVote)
        val partnerView = s.view(code, tokens.getValue(HeroId.ILSA))
        assertNull(partnerView.ownVote); assertTrue(partnerView.partnerVoted)
        val wire = RemoteProtocol.json.encodeToString(RemoteRoomView.serializer(), partnerView)
        assertFalse(wire.contains("rhenVoteOptionId") || wire.contains("ilsaVoteOptionId") || wire.contains("duoVoteState"))
        assertFalse(wire.contains("initialSeed") || wire.contains("currentState") || wire.contains("\"seed\""))
        // Same journey, two seats: public journey state is identical, only the seat differs.
        assertEquals(voted.journey, partnerView.journey)
    }
}

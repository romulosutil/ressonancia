package br.com.ressonancia.server

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.remote.*
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files
import java.security.SecureRandom
import java.util.UUID

/** 0.2.4 server: T.1 rooms (created by 0.2.3 apps or stored by the 0.2.3 server) keep playing; new apps create T.2 rooms. */
class RulesetRoomsTest {
    private val owner = "a".repeat(64)
    private val partner = "b".repeat(64)
    private val t1 = RulesetCatalogue.rulesetT1
    private val t2 = RulesetCatalogue.rulesetT2
    private fun id() = UUID.randomUUID().toString()
    private fun reg(hero: HeroId, rules: RulesetConfig) =
        RoomRegistration(id(), hero, rulesetVersion = rules.rulesetVersion, contentVersion = rules.contentVersion)
    private fun service(store: RoomStore) = RoomService(store, object : SecureRandom() { override fun nextLong(): Long = 20261019L })
    private fun store(name: String) = RoomStore(Files.createTempDirectory(name))
    private fun expect(code: String, block: () -> Unit): RoomException =
        try { block(); fail("Expected $code"); throw AssertionError() } catch (e: RoomException) { assertEquals(code, e.code); e }
    private fun send(s: RoomService, code: String, token: String, kind: RemoteCommandKind, plan: HeroTurnPlan? = null,
        option: String? = null): RemoteRoomView {
        val v = s.view(code, token)
        return s.command(code, token, RemoteCommand(id(), v.context, v.revision, kind, plan, option, null, v.result?.resultId))
    }

    @Test fun creationUsesTheRequestedSupportedRulesetAndRefusesUnknownOnes() {
        val st = store("rules-create"); val s = service(st)
        assertEquals("5.0-T.1", s.create(owner, reg(HeroId.RHEN, t1)).rulesetVersion) // 0.2.3 app
        assertEquals("5.0-T.2", s.create("c".repeat(64), reg(HeroId.RHEN, t2)).rulesetVersion)
        assertEquals("5.0-T.2", s.create("d".repeat(64), RoomRegistration(id())).rulesetVersion) // this app's default
        assertEquals(listOf("5.0-T.1", "5.0-T.2", "5.0-T.2"), st.loadAll().map { it.adventure.rulesetVersion }.sorted())
        val unknown = expect("VERSION") { s.create("e".repeat(64), RoomRegistration(id(), rulesetVersion = "5.0-T.9")) }
        assertEquals(409, unknown.status); assertTrue(unknown.message.contains("Atualize o servidor"))
        expect("VERSION") { s.create("e".repeat(64), RoomRegistration(id(), rulesetVersion = "5.0-T.2", contentVersion = "0.1.0")) }
        assertEquals(3, st.loadAll().size)
    }

    /** 0.6.0/0.7.0: the local journey rulesets (J.2 e J.4) never reach a remote room, neither as a journey nor as a classic room. */
    @Test fun theLocalJourneyRulesetIsRefusedByRemoteRooms() {
        val st = store("rules-j2"); val s = service(st)
        for (localRuleset in listOf(RulesetCatalogue.localJourneyRuleset, RulesetCatalogue.closedTestJourneyRuleset)) {
            assertNotEquals(RulesetCatalogue.remoteJourneyRuleset.rulesetVersion, localRuleset.rulesetVersion)
            assertTrue(RulesetCatalogue.isSupported(localRuleset.rulesetVersion, localRuleset.contentVersion))
            val created = expect("VERSION") { s.create(owner, reg(HeroId.RHEN, localRuleset)) }
            assertEquals(409, created.status)
            assertTrue(created.message, created.message.contains(localRuleset.rulesetVersion) &&
                created.message.contains(RulesetCatalogue.remoteJourneyRuleset.rulesetVersion))
        }
        assertEquals(0, st.loadAll().size)
        val t2Room = s.create(owner, reg(HeroId.RHEN, t2)).code
        for (localRuleset in listOf(RulesetCatalogue.localJourneyRuleset, RulesetCatalogue.closedTestJourneyRuleset)) {
            expect("VERSION") { s.join(t2Room, partner, reg(HeroId.ILSA, localRuleset)) }
        }
        assertFalse(s.view(t2Room, owner).partnerJoined)
        assertEquals(1, st.loadAll().size)
    }

    @Test fun theFreeSeatOnlyAcceptsTheRoomsRuleset() {
        val s = service(store("rules-join"))
        val t1Room = s.create(owner, reg(HeroId.RHEN, t1)).code
        val refused = expect("VERSION") { s.join(t1Room, partner, reg(HeroId.ILSA, t2)) }
        assertEquals(409, refused.status)
        assertTrue(refused.message, refused.message.startsWith("Esta sala usa as regras 5.0-T.1"))
        // Newer app in an older room: updating cannot help, a new room is needed.
        assertTrue(refused.message, refused.message.contains("regras anteriores") && refused.message.contains("Crie uma sala nova neste aparelho"))
        assertFalse(refused.message, refused.message.contains("Atualize"))
        assertFalse(s.view(t1Room, owner).partnerJoined) // nothing was taken
        assertEquals("5.0-T.1", s.join(t1Room, partner, reg(HeroId.ILSA, t1)).rulesetVersion)

        val t2Room = s.create("c".repeat(64), reg(HeroId.RHEN, t2)).code
        val older = expect("VERSION") { s.join(t2Room, "d".repeat(64), reg(HeroId.ILSA, t1)) } // 0.2.3 app in a T.2 room
        assertTrue(older.message, older.message.startsWith("Esta sala usa as regras 5.0-T.2"))
        assertTrue(older.message, older.message.contains("Atualize este aplicativo"))
        assertFalse(older.message, older.message.contains("sala nova"))
        expect("VERSION") { s.join(t2Room, "d".repeat(64), RoomRegistration(id(), rulesetVersion = "5.0-T.9")) }
        assertEquals("5.0-T.2", s.join(t2Room, "d".repeat(64), reg(HeroId.ILSA, t2)).rulesetVersion)
    }

    @Test fun aStoredT1RoomReloadsAndPlaysUnderT1WhileT2RoomsUseT2() {
        for ((rules, wolfHp, bite) in listOf(Triple(t1, 35, 8), Triple(t2, 55, 12))) {
            val st = store("rules-play")
            var s = service(st)
            val code = s.create(owner, reg(HeroId.RHEN, rules)).code
            s.join(code, partner, reg(HeroId.ILSA, rules))
            s = service(st) // restart: the stored room is loaded again, not marked unavailable
            for (token in listOf(owner, partner)) send(s, code, token, RemoteCommandKind.VOTE, option = "opt_rota_vila")
            val view = s.view(code, owner)
            assertEquals(rules.rulesetVersion, view.rulesetVersion)
            assertEquals(listOf(wolfHp, wolfHp), view.combat!!.enemies.map { it.maxHp })
            assertEquals(listOf(bite, bite), view.combat!!.enemies.map { it.currentIntention.damageComponents.single().basePlusFuriaDamage })

            val start = st.loadAll().single().adventure.activeCombat!!
            assertEquals(rules.rulesetVersion, start.rulesetVersion)
            // Both pass: each wolf's announced bite lands, so the hit shows the ruleset's number.
            val rhen = HeroTurnPlan(HeroId.RHEN)
            val ilsa = HeroTurnPlan(HeroId.ILSA)
            send(s, code, owner, RemoteCommandKind.CONFIRM, rhen)
            val resolved = send(s, code, partner, RemoteCommandKind.CONFIRM, ilsa)
            // The server resolves with the room's own ruleset, identical to the engine with that config.
            val expected = GameEngine.resolveTurn(start, rhen.copy(isConfirmed = true), ilsa.copy(isConfirmed = true),
                resolved.result!!.resultId, config = rules)
            assertEquals(expected.nextState, st.loadAll().single().adventure.activeCombat)
            val hits = expected.events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>()
            assertEquals(listOf(bite, bite), hits.map { it.rawDamage })
        }
    }

    /** T2-REMOTO R1: a copy of a room under another valid room name (e.g. a backup) never rolls it back on restart. */
    @Test fun aFileNamedForAnotherCodeNeverReplacesTheRealRoomOnRestart() {
        val st = store("rules-dup"); var s = service(st)
        val code = s.create(owner, reg(HeroId.RHEN, t2)).code
        s.join(code, partner, reg(HeroId.ILSA, t2))
        val copyName = if (code == "ZZZZZZZZ") "YYYYYYYY" else "ZZZZZZZZ" // sorts after any other code
        val copy = st.directory.resolve("$copyName.json")
        Files.copy(st.directory.resolve("$code.json"), copy)
        val copyBytes = Files.readAllBytes(copy)
        val voted = send(s, code, owner, RemoteCommandKind.VOTE, option = "opt_rota_vila")
        assertEquals(2L, voted.revision)

        s = service(st) // restart
        val after = s.view(code, owner)
        assertEquals(2L, after.revision)
        assertEquals("opt_rota_vila", after.ownVote)
        assertEquals(listOf(code), st.loadAll().map { it.code })
        // The stray copy is set aside like an unreadable room: kept intact, its name reserved and explained.
        assertFalse(Files.exists(copy))
        assertArrayEquals(copyBytes, Files.readAllBytes(st.directory.resolve("$copyName.json.invalid")))
        assertEquals(410, expect("ROOM_UNAVAILABLE") { s.view(copyName, owner) }.status)
        assertEquals(2L, service(st).view(code, owner).revision) // and on the next restart too
    }

    @Test fun roomsWithAnUnknownRulesetStayReservedAndUnavailable() {
        val st = store("rules-unknown"); val s = service(st)
        val code = s.create(owner, reg(HeroId.RHEN, t1)).code
        val file = st.directory.resolve("$code.json")
        Files.writeString(file, Files.readString(file).replace("\"5.0-T.1\"", "\"5.0-T.9\""))
        val e = expect("ROOM_UNAVAILABLE") { service(st).view(code, owner) }
        assertEquals(410, e.status)
    }
}

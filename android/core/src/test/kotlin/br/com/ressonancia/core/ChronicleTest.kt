package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.chronicle.ChronicleCatalogue
import br.com.ressonancia.core.chronicle.ChronicleCatalogue.CARAVANA
import br.com.ressonancia.core.chronicle.ChronicleCatalogue.SENTINELA
import br.com.ressonancia.core.chronicle.ChronicleCatalogue.VILA_DESTINO
import br.com.ressonancia.core.chronicle.ChronicleRules
import br.com.ressonancia.core.chronicle.PivotWrite
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyConsequence
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

/**
 * Crônica (eras-e-economia §4, B): escrita idempotente por jornada e pivô, "Reescrever", pivôs declarados no conteúdo e derivados só do
 * que foi confirmado, cópia congelada no save da jornada (sem efeito no motor) e saves sem pivô byte a byte iguais aos de antes do campo.
 */
class ChronicleTest {
    /** O mesmo formato do save do app (SaveRepository: encodeDefaults = true). */
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private val world = JourneyCatalogue.world1

    private fun sha(text: String) = MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

    // ---------------------------------------------------------------- modelo

    @Test fun recordIsIdempotentPerJourneyAndPivotAndAnotherJourneyRewritesTheOutcome() {
        val c0 = Chronicle()
        assertTrue(c0.isEmpty)
        val c1 = c0.record("a1", CARAVANA, "SALVA")
        assertEquals(mapOf(CARAVANA to "SALVA"), c1.outcomes)
        assertEquals(setOf("a1:$CARAVANA"), c1.writes)
        assertEquals("a mesma jornada não reescreve o mesmo pivô", c1, c1.record("a1", CARAVANA, "PERDIDA"))
        val c2 = c1.record("a2", CARAVANA, "PERDIDA")
        assertEquals("guarda o último confirmado", "PERDIDA", c2.outcomes[CARAVANA])
        assertEquals(listOf("a1:$CARAVANA", "a2:$CARAVANA"), c2.writes.toList())
        assertEquals(c2, c2.recordAll(listOf(PivotWrite("a1", CARAVANA, "SALVA"), PivotWrite("a2", CARAVANA, "SALVA"))))
        val c3 = c2.recordAll(listOf(PivotWrite("a3", VILA_DESTINO, "RASTROS"), PivotWrite("a3", CARAVANA, "SALVA")))
        assertEquals(mapOf(CARAVANA to "SALVA", VILA_DESTINO to "RASTROS"), c3.outcomes)
        // serialização determinística: chaves e escritas em ordem crescente, seja qual for a ordem de escrita
        val reversed = Chronicle().record("z", VILA_DESTINO, "PROTEGIDA").record("b", SENTINELA, "VENCIDA").record("a", CARAVANA, "SALVA")
        assertEquals(listOf(CARAVANA, SENTINELA, VILA_DESTINO), reversed.outcomes.keys.toList())
        assertEquals(listOf("a:$CARAVANA", "b:$SENTINELA", "z:$VILA_DESTINO"), reversed.writes.toList())
        val text = json.encodeToString(Chronicle.serializer(), reversed)
        assertTrue(text, text.indexOf(CARAVANA) < text.indexOf(SENTINELA) && text.indexOf(SENTINELA) < text.indexOf(VILA_DESTINO))
        assertEquals(reversed, json.decodeFromString(Chronicle.serializer(), text))
        assertEquals(Chronicle(), json.decodeFromString(Chronicle.serializer(), "{}"))
    }

    @Test fun rewrittenClearsTheOutcomesKeepsTheWritesAndSnapshotKeepsOnlyTheOutcomes() {
        val c = Chronicle().record("a1", VILA_DESTINO, "PROTEGIDA").record("a1", CARAVANA, "SALVA")
        val snap = c.snapshot()
        assertEquals(c.outcomes, snap.outcomes)
        assertTrue(snap.writes.isEmpty())
        val r = c.rewritten()
        assertTrue(r.outcomes.isEmpty())
        assertEquals(c.writes, r.writes)
        assertFalse(r.isEmpty)
        assertEquals("depois de reescrever, a cópia de uma jornada nova é vazia", Chronicle(), r.snapshot())
        // uma jornada antiga retomada depois de "Reescrever" não traz o resultado de volta
        assertEquals(r, r.record("a1", VILA_DESTINO, "PROTEGIDA"))
        // ... mas uma jornada nova escreve
        assertEquals(mapOf(VILA_DESTINO to "RASTROS"), r.record("a2", VILA_DESTINO, "RASTROS").outcomes)
    }

    // ---------------------------------------------------------------- conteúdo

    @Test fun pivotsAreDeclaredByTheContentExactlyAsAuthored() {
        fun pivotsOf(list: List<JourneyConsequence>) = list.filterIsInstance<JourneyConsequence.SetPivot>().map { it.pivotId to it.outcomeId }
        val options = world.acts.flatMap { it.options }.associateBy { it.optionId }
        val expected0 = mapOf(
            "opt_j1_vila" to listOf(VILA_DESTINO to "PROTEGIDA"),
            "opt_j1_rastros" to listOf(VILA_DESTINO to "RASTROS"),
            "opt_j2_caravana" to listOf(CARAVANA to "SALVA"),
            "opt_j2_pantano" to listOf(CARAVANA to "PERDIDA"),
            "opt_j3_descansar" to emptyList(), "opt_j3_ponte" to emptyList(), "opt_j3_mercador" to emptyList(),
            "opt_j4_sentinela" to listOf(SENTINELA to "VENCIDA"),
            "opt_j4_ravinas" to listOf(SENTINELA to "CONTORNADA"),
            "opt_j4_selos" to listOf(SENTINELA to "VENCIDA"),
            "opt_j5_kael" to emptyList()
        )
        assertEquals(expected0.keys, options.keys)
        for ((id, pivots) in expected0) assertEquals(id, pivots, pivotsOf(options.getValue(id).consequences))
        val pantano = options.getValue("opt_j2_pantano").prova!!
        assertEquals(listOf(CARAVANA to "PERDIDA"), pivotsOf(pantano.onSuccess))
        assertEquals(listOf(CARAVANA to "PERDIDA"), pivotsOf(pantano.onFailure))
        assertEquals("a relíquia soma ao sucesso, sem repetir o pivô", emptyList<Pair<String, String>>(), pivotsOf(pantano.onRelic))
        val selos = options.getValue("opt_j4_selos").prova!!
        assertEquals(listOf(SENTINELA to "SELADA"), pivotsOf(selos.onSuccess))
        assertEquals(listOf(SENTINELA to "VENCIDA"), pivotsOf(selos.onFailure))
        // todo pivô do conteúdo existe no catálogo, com um resultado dele, e todo resultado do catálogo é alcançável
        val declared = options.values.flatMap { o -> pivotsOf(o.consequences + (o.prova?.let { it.onSuccess + it.onFailure + it.onRelic } ?: emptyList())) }.toSet()
        for ((pivot, outcome) in declared) {
            val p = ChronicleCatalogue.pivot(pivot) ?: error("pivô fora do catálogo: $pivot")
            assertTrue("$pivot=$outcome", outcome in p.outcomes)
        }
        for (p in ChronicleCatalogue.presentePivots) {
            assertEquals(p.outcomes.toSet(), p.outcomeLabelsPt.keys)
            assertTrue(p.labelPt.isNotBlank() && p.outcomeLabelsPt.values.all { it.isNotBlank() })
            for (o in p.outcomes) assertTrue("${p.id}=$o inalcançável", (p.id to o) in declared)
        }
        assertEquals(listOf(VILA_DESTINO, CARAVANA, SENTINELA), ChronicleCatalogue.presentePivots.map { it.id })
    }

    @Test fun outcomeLabelsTellTheChoiceNeverAFightResultAndKeepTheIds() {
        // O pivô é gravado ao confirmar a opção, antes de a luta dela ser vencida: o rótulo descreve a escolha, não o desfecho.
        val labels = ChronicleCatalogue.presentePivots.associate { it.id to it.outcomeLabelsPt }
        assertEquals("A dupla foi defender a vila", labels.getValue(VILA_DESTINO).getValue(ChronicleCatalogue.VILA_PROTEGIDA))
        assertEquals("A dupla escoltou a caravana", labels.getValue(CARAVANA).getValue(ChronicleCatalogue.CARAVANA_SALVA))
        assertEquals("A dupla enfrentou a Sentinela", labels.getValue(SENTINELA).getValue(ChronicleCatalogue.SENTINELA_VENCIDA))
        for (label in labels.values.flatMap { it.values }) for (claim in listOf("vencid", "protegid", "salv", "derrot"))
            assertFalse("\"$label\" promete \"$claim\"", label.lowercase().contains(claim))
        // Os IDs gravados nos arquivos não mudam.
        assertEquals(listOf("PROTEGIDA", "RASTROS", "SALVA", "PERDIDA", "VENCIDA", "CONTORNADA", "SELADA"),
            ChronicleCatalogue.presentePivots.flatMap { it.outcomes })
    }

    // ---------------------------------------------------------------- derivação do que foi confirmado

    @Test fun confirmedPivotsFollowOnlyConfirmedChoicesAndProvaBranches() {
        val s = JourneyScript("cp")
        val start = s.create(31L, provas = true)
        assertTrue("nada antes de confirmar", ChronicleRules.confirmedPivots(start).isEmpty())
        val adv = start.adventureId
        val afterVila = s.commit(start, "opt_j1_vila")
        assertEquals(listOf(PivotWrite(adv, VILA_DESTINO, "PROTEGIDA")), ChronicleRules.confirmedPivots(afterVila))
        // the scene of act 2 (nothing confirmed there yet)
        var act2 = afterVila
        while (act2.journey!!.actIndex == 0) act2 = s.step(act2)
        assertEquals(JourneyPhase.SCENE, act2.journey!!.phase)
        assertEquals(listOf(PivotWrite(adv, VILA_DESTINO, "PROTEGIDA")), ChronicleRules.confirmedPivots(act2))
        // the swamp Prova in progress confirms nothing; its end (either branch) confirms the caravan lost
        val inProva = s.commit(act2, "opt_j2_pantano")
        assertEquals(JourneyPhase.PUZZLE, inProva.journey!!.phase)
        assertEquals(listOf(PivotWrite(adv, VILA_DESTINO, "PROTEGIDA")), ChronicleRules.confirmedPivots(inProva))
        for (success in listOf(true, false)) {
            val done = s.finishPuzzle(inProva, success)
            assertEquals(success, done.journey!!.provaResults.single().outcome.success)
            assertEquals(listOf(PivotWrite(adv, VILA_DESTINO, "PROTEGIDA"), PivotWrite(adv, CARAVANA, "PERDIDA")), ChronicleRules.confirmedPivots(done))
        }
        // the seals: aligned -> SELADA, failed -> VENCIDA
        for ((success, outcome) in listOf(true to "SELADA", false to "VENCIDA")) {
            val sc = JourneyScript("selos$success")
            val gate = sc.play(sc.create(32L, provas = true), listOf("opt_j1_rastros", "opt_j2_caravana", "opt_j3_descansar"))
            val id = gate.adventureId
            val prefix = listOf(PivotWrite(id, VILA_DESTINO, "RASTROS"), PivotWrite(id, CARAVANA, "SALVA"))
            assertEquals(prefix, ChronicleRules.confirmedPivots(gate))
            val seals = sc.commit(gate, "opt_j4_selos")
            assertEquals(prefix, ChronicleRules.confirmedPivots(seals))
            val done = sc.finishPuzzle(seals, success)
            assertEquals(success, done.journey!!.provaResults.single().outcome.success)
            assertEquals(prefix + PivotWrite(id, SENTINELA, outcome), ChronicleRules.confirmedPivots(done))
            // and the rest of the journey (and its end) keeps them, in the order of the choices
            var end = done
            while (end.journey!!.actIndex == 3) end = sc.step(end)
            end = sc.playAct(end, "opt_j5_kael")
            assertEquals(JourneyPhase.FINISHED, end.journey!!.phase)
            assertEquals(prefix + PivotWrite(id, SENTINELA, outcome), ChronicleRules.confirmedPivots(end))
        }
        // without Provas (J.1, remote-like rules): the 0.3.0 lists
        val j1 = JourneyScript("j1")
        val j1End = j1.play(j1.create(33L, provas = false, config = RulesetCatalogue.rulesetJ1),
            listOf("opt_j1_vila", "opt_j2_pantano", "opt_j3_mercador", "opt_j4_ravinas", "opt_j5_kael"))
        val j1Id = j1End.adventureId
        assertEquals(listOf(PivotWrite(j1Id, VILA_DESTINO, "PROTEGIDA"), PivotWrite(j1Id, CARAVANA, "PERDIDA"), PivotWrite(j1Id, SENTINELA, "CONTORNADA")),
            ChronicleRules.confirmedPivots(j1End))
        assertTrue("não é jornada", ChronicleRules.confirmedPivots(AdventureEngine.createNewAdventure("x", "y", 1L, GameMode.SOLO_BOT)).isEmpty())
    }

    @Test fun givingUpHalfwayKeepsWhatWasAlreadyConfirmed() {
        val s = JourneyScript("gu")
        val midway = s.play(s.create(34L, provas = false), listOf("opt_j1_rastros", "opt_j2_caravana", "opt_j3_ponte"))
        val inFight = s.step(s.commit(midway, "opt_j4_sentinela")).let { a -> var x = a; while (x.journey!!.phase != JourneyPhase.COMBAT) x = s.step(x); x }
        val id = inFight.adventureId
        val confirmed = listOf(PivotWrite(id, VILA_DESTINO, "RASTROS"), PivotWrite(id, CARAVANA, "SALVA"), PivotWrite(id, SENTINELA, "VENCIDA"))
        assertEquals(confirmed, ChronicleRules.confirmedPivots(inFight))
        // the profile writes the journey's pivots after each persisted step: abandoning the journey here leaves them in the Crônica
        var profile = Chronicle()
        for (state in listOf(midway, inFight)) profile = profile.recordAll(ChronicleRules.confirmedPivots(state))
        assertEquals(mapOf(CARAVANA to "SALVA", SENTINELA to "VENCIDA", VILA_DESTINO to "RASTROS"), profile.outcomes)
        assertEquals("reaplicar não muda nada", profile, profile.recordAll(ChronicleRules.confirmedPivots(inFight)))
        // a defeat with "Repetir" does not unconfirm anything
        val retried = AdventureEngine.retryCurrentCombatWithFullHp(inFight.copy(activeCombat = inFight.activeCombat!!.copy(phase = CombatPhase.DEFEAT)), s.id())
        assertEquals(confirmed, ChronicleRules.confirmedPivots(retried))
    }

    // ---------------------------------------------------------------- cópia congelada no save

    private val someChronicle = Chronicle()
        .record("old_1", VILA_DESTINO, "RASTROS").record("old_1", CARAVANA, "PERDIDA").record("old_2", SENTINELA, "SELADA")

    private val route = listOf("opt_j1_vila", "opt_j2_pantano", "opt_j3_mercador", "opt_j4_selos", "opt_j5_kael")

    @Test fun theSnapshotIsFrozenAtCreationAndTheEngineNeverReadsIt() {
        val s = JourneyScript("fz")
        val start = s.create(41L, provas = true, chronicle = someChronicle)
        assertEquals(someChronicle.snapshot(), start.journey!!.chronicleSnapshot)
        assertTrue(start.journey!!.chronicleSnapshot.writes.isEmpty())
        val end = s.play(start, route)
        assertEquals(JourneyPhase.FINISHED, end.journey!!.phase)
        assertEquals("nada no motor muda a cópia", someChronicle.snapshot(), end.journey!!.chronicleSnapshot)
        // the same commands with another Crônica (or none): the very same journey, only the frozen copy differs
        for (other in listOf(Chronicle(), someChronicle.rewritten(), Chronicle().record("x", CARAVANA, "SALVA"))) {
            val t = JourneyScript("fz")
            val otherEnd = t.play(t.create(41L, provas = true, chronicle = other), route)
            assertEquals(other.snapshot(), otherEnd.journey!!.chronicleSnapshot)
            assertEquals(end.copy(journey = end.journey!!.copy(chronicleSnapshot = Chronicle())),
                otherEnd.copy(journey = otherEnd.journey!!.copy(chronicleSnapshot = Chronicle())))
        }
        // a Crônica changed by another journey after the start never reaches this one: the step from a saved state is the same
        val saved = s.play(s.create(42L, provas = true, chronicle = someChronicle), route.take(2))
        val profileLater = someChronicle.record("other", CARAVANA, "SALVA").rewritten()
        assertNotEquals(someChronicle.snapshot(), profileLater.snapshot())
        val reloaded = json.decodeFromString(AdventureState.serializer(), json.encodeToString(AdventureState.serializer(), saved))
        val u1 = JourneyScript("same"); val u2 = JourneyScript("same")
        assertEquals(u1.playAct(saved, "opt_j3_descansar"), u2.playAct(reloaded, "opt_j3_descansar"))
        assertEquals(someChronicle.snapshot(), u1.playAct(saved, "opt_j3_descansar").journey!!.chronicleSnapshot)
    }

    @Test fun recreatingWithTheSameSnapshotAndCommandsReplaysTheSameJson() {
        fun run(): String {
            val s = JourneyScript("rp")
            return json.encodeToString(AdventureState.serializer(), s.play(s.create(43L, provas = true, chronicle = someChronicle), route, puzzleSuccess = false))
        }
        val a = run()
        assertEquals(a, run())
        assertTrue(a.contains("\"chronicleSnapshot\""))
        // the save carries the copy, and loads it back
        val loaded = json.decodeFromString(AdventureState.serializer(), a)
        assertEquals(someChronicle.snapshot(), loaded.journey!!.chronicleSnapshot)
        assertEquals(a, json.encodeToString(AdventureState.serializer(), loaded))
    }

    /**
     * SHA-256 do JSON (formato do save) de uma jornada J.1 (solo, sem Provas, como as salas remotas) e de uma J.2 (dupla, com Provas), a
     * meio do primeiro ato e com a luta aberta, gerados ANTES do campo `chronicleSnapshot` e da consequência SetPivot existirem. Criadas
     * com a Crônica vazia, as duas têm de continuar exatamente esses bytes.
     */
    private val j1SaveSha256BeforeTheField = "621c1725fb22b723d446a14fbc58c27543624e19c1eac2149ed3c67ff648e6d5"
    private val j2SaveSha256BeforeTheField = "064aed1151f04f8eda1fc8c444834b69461280d99bb4c7c7e352b4d71e3c3bd4"

    private fun midJourney(chronicle: Chronicle?): Pair<AdventureState, AdventureState> {
        fun create(id: String, sid: String, seed: Long, mode: GameMode, config: br.com.ressonancia.core.content.RulesetConfig, provas: Boolean) =
            if (chronicle == null) AdventureEngine.createNewJourney(id, sid, seed, mode, HeroId.RHEN, config = config,
                owned = CollectionCatalogue.initialUnlocked, decks = DeckSelection.default(), provasEnabled = provas)
            else AdventureEngine.createNewJourney(id, sid, seed, mode, HeroId.RHEN, config = config,
                owned = CollectionCatalogue.initialUnlocked, decks = DeckSelection.default(), provasEnabled = provas, chronicle = chronicle)
        var j1 = create("jc_save", "sc_save", 5L, GameMode.SOLO_BOT, RulesetCatalogue.rulesetJ1, false)
        j1 = AdventureEngine.commitChoice(j1, "opt_j1_rastros", "c1")
        j1 = AdventureEngine.commitChoice(j1, JourneyDirector.OPT_DECK_CONFIRM, "c2")
        var j2 = create("jc_save2", "sc_save2", 7L, GameMode.LOCAL_DUO, RulesetCatalogue.localJourneyRuleset, true)
        j2 = AdventureEngine.commitChoice(j2, "opt_j1_vila", "c1")
        j2 = AdventureEngine.commitChoice(j2, JourneyDirector.OPT_DECK_CONFIRM, "c2")
        return j1 to j2
    }

    @Test fun savesWithoutPivotsAreByteIdenticalToTheSchemaBeforeTheField() {
        // default parameter, the empty Crônica, and a rewritten one (writes only): all three freeze the empty copy
        for (chronicle in listOf(null, Chronicle(), someChronicle.rewritten())) {
            val (j1, j2) = midJourney(chronicle)
            // Etapa 7 (B7.9): os bytes de antes são conferidos sobre a projeção sem `journey.narratorDecisions` (a mesma do digest das
            // jornadas): o registro das decisões é gravado em todo save novo e é o único campo que a projeção zera.
            assertTrue(j1.journey!!.narratorDecisions.isNotEmpty() && j2.journey!!.narratorDecisions.isNotEmpty())
            val t1 = json.encodeToString(AdventureState.serializer(), br.com.ressonancia.core.playtest.JourneyPlaytestHarness.digestProjection(j1))
            val t2 = json.encodeToString(AdventureState.serializer(), br.com.ressonancia.core.playtest.JourneyPlaytestHarness.digestProjection(j2))
            assertFalse(t1.contains("chronicleSnapshot"))
            assertFalse(t2.contains("chronicleSnapshot"))
            println("j1SaveSha256=${sha(t1)} bytes=${t1.length} j2SaveSha256=${sha(t2)} bytes=${t2.length}")
            assertEquals(j1SaveSha256BeforeTheField, sha(t1))
            assertEquals(j2SaveSha256BeforeTheField, sha(t2))
        }
        // with pivots the copy is in the save, and only it differs
        val (p1, _) = midJourney(someChronicle)
        val withCopy = json.encodeToString(AdventureState.serializer(), p1)
        assertTrue(withCopy.contains("\"chronicleSnapshot\""))
        assertEquals(midJourney(null).first, p1.copy(journey = p1.journey!!.copy(chronicleSnapshot = Chronicle())))
    }

    @Test fun anOldSaveWithoutTheFieldLoadsWithTheEmptySnapshot() {
        val s = JourneyScript("old")
        val state = s.play(s.create(44L, provas = true, chronicle = someChronicle), route.take(2))
        val text = json.encodeToString(AdventureState.serializer(), state)
        val root = json.parseToJsonElement(text).jsonObject
        val journeyObj = root.getValue("journey").jsonObject
        assertTrue("chronicleSnapshot" in journeyObj)
        val old = JsonObject(root + ("journey" to JsonObject(journeyObj - "chronicleSnapshot"))).toString()
        val loaded = json.decodeFromString(AdventureState.serializer(), old)
        assertEquals(Chronicle(), loaded.journey!!.chronicleSnapshot)
        assertEquals(state.journey!!.copy(chronicleSnapshot = Chronicle()), loaded.journey)
        assertEquals(state.copy(journey = loaded.journey), loaded)
    }
}

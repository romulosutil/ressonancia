package br.com.ressonancia.core.narrator

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.model.JourneyState
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness
import br.com.ressonancia.core.remote.RemoteAdventureInfo
import br.com.ressonancia.core.remote.RemoteJourneyView
import br.com.ressonancia.core.remote.RemoteProtocol
import br.com.ressonancia.core.remote.RemoteRoomView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Etapa 7: o provedor `AI` nunca é criado em `main` (B7.1); o fio fica igual com e sem registros no estado (B7.13); um save da dev.6 em
 * cada fase carrega e termina a jornada com o mesmo resultado, gravando só a próxima decisão; e o arquivo da dev.7 relido por um
 * decodificador que não conhece o campo continua jogável (B7.11).
 */
class NarratorWireAndSavesTest {
    private val androidRoot: File = generateSequence(File(System.getProperty("user.dir")).absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle.kts").exists() }

    /**
     * B7.1: nenhum caminho de `main` cria o provedor `AI`. A garantia é de tipo: a sobrecarga de [NarratorTurn.decide] que recebe um
     * [NarratorProvider] é `internal` (só os testes do core a veem; o app e o servidor só têm `decide(adventure, kind)`, que usa o
     * [OfflineNarrator]), e o [OfflineNarrator] não é um [NarratorProvider]. A busca nas fontes de produção (Kotlin e Java, todo source set
     * que não é de teste) confere o resto: ninguém nomeia o id `AI`, o resolve por nome nem implementa a interface, nem num objeto anônimo.
     */
    @Test fun noPathOfMainCreatesTheAiProvider() {
        val sources = listOf("core", "app", "server").flatMap { m ->
            File(androidRoot, "$m/src").listFiles().orEmpty().filter { it.isDirectory && it.name != "test" && it.name != "androidTest" }
                .flatMap { set -> set.walkTopDown().filter { it.isFile && (it.extension == "kt" || it.extension == "java") }.toList() }
        }
        assertTrue("fontes de main não encontradas", sources.any { it.name == "OfflineNarrator.kt" })
        assertTrue("fontes do app não encontradas", sources.any { it.name == "RessonanciaViewModel.kt" })
        val forbidden = listOf(
            "usa NarratorProviderId.AI" to Regex("""NarratorProviderId\s*\.\s*AI\b"""),
            "resolve NarratorProviderId por nome" to
                Regex("""NarratorProviderId\s*\.\s*(valueOf\s*\(|entries\b|values\s*\()|enumValueOf\s*<\s*NarratorProviderId\s*>"""),
            "define um AiNarrator" to Regex("""(class|object)\s+AiNarrator"""),
            "implementa NarratorProvider" to Regex("""(class|object)\s+\w+[^{=]*?:\s*NarratorProvider\b"""),
            "implementa NarratorProvider num objeto anônimo" to Regex("""object\s*:\s*NarratorProvider\b"""),
            "implementa NarratorProvider em Java" to Regex("""(implements|extends)\s+[\w.,\s]*\bNarratorProvider\b|new\s+NarratorProvider\s*\(""")
        )
        for (f in sources) {
            val text = f.readText(Charsets.UTF_8)
            for ((what, re) in forbidden) assertFalse("${f.name} $what", re.containsMatchIn(text))
        }
        // O motor só decide com o offline, que não é um provedor da interface.
        assertEquals(NarratorProviderId.OFFLINE, OfflineNarrator.id)
        assertFalse((OfflineNarrator as Any) is NarratorProvider)
        // Na JVM, um membro internal tem o nome mudado (`decide$core...`): o único `decide` público é o de dois parâmetros, sem provedor.
        val decide = NarratorTurn::class.java.declaredMethods.filter { it.name == "decide" }
        assertTrue(decide.any { it.parameterCount == 2 && java.lang.reflect.Modifier.isPublic(it.modifiers) })
        assertTrue("decide com provedor é público", decide.none { m -> m.parameterTypes.any { it == NarratorProvider::class.java } })
    }

    /** A vista da sala como o servidor a monta (RoomService.journeyView), com os campos explícitos da vista da jornada. */
    private fun roomViewOf(adv: AdventureState): RemoteRoomView {
        val j = adv.journey!!
        val journey = RemoteJourneyView(j.definitionId, j.actIndex, j.level, j.phase, j.perks, j.pendingPerkOffer, j.pendingLoanCandidates,
            j.loaned, j.decks, j.owned, j.choices, j.currentOptionId, j.kaelChargeDelta, j.restBridgeBonus, j.merchantPending, j.lastLevelUp,
            j.rewardEvents.map { it.copy(victoryId = it.victoryId.replaceFirst(":${adv.seed}:", ":")) })
        return RemoteRoomView("ABCDEFGH", 7, "journey/${j.actIndex}/${j.phase}", adv.humanHero, true, adv.rulesetVersion, adv.contentVersion,
            protocolVersion = RemoteProtocol.JOURNEY_VERSION, scene = AdventureEngine.currentValidatedScene(adv), narrativeLeader = adv.narrativeLeader,
            adventureInfo = RemoteAdventureInfo(adv.adventureId, adv.rhenHp, adv.rhenMaxHp, adv.ilsaHp, adv.ilsaMaxHp, null, null),
            combatSummaries = adv.combatSummaries, journey = journey)
    }

    @Test fun theWireIsTheSameWithAndWithoutRecords() {
        // Sala remota: o primeiro mundo, sem Provas, ruleset remoto, dupla.
        val path = listOf("opt_j1_rastros", "opt_j2_caravana", "opt_j3_mercador", "opt_j4_sentinela", "opt_j5_kael")
        var views = 0
        NarratorTestSupport.Driver(path).playToEnd(
            NarratorTestSupport.newJourney(9L, definition = JourneyCatalogue.world1, provas = false, mode = GameMode.LOCAL_DUO, config = RulesetCatalogue.remoteJourneyRuleset)
        ) { a ->
            assertTrue(a.journey!!.narratorDecisions.isNotEmpty())
            val stripped = a.copy(journey = a.journey!!.copy(narratorDecisions = emptyList()))
            assertEquals(RemoteProtocol.json.encodeToString(RemoteRoomView.serializer(), roomViewOf(stripped)),
                RemoteProtocol.json.encodeToString(RemoteRoomView.serializer(), roomViewOf(a)))
            views++
            a
        }
        assertTrue(views > 10)
        assertFalse(RemoteJourneyView.serializer().descriptor.let { d -> (0 until d.elementsCount).any { d.getElementName(it).contains("narrator", ignoreCase = true) } })
    }

    /**
     * B7.11: um save da dev.6 (o mesmo JSON sem a chave das decisões) tirado em cada fase carrega, termina a jornada com o mesmo resultado
     * da jornada sem interrupção e grava como primeiro registro o da próxima decisão (nada é preenchido para trás).
     */
    @Test fun aDev6SaveInEveryPhaseLoadsAndEndsLikeTheUninterruptedJourney() {
        val seed = 41L
        val path = NarratorTestSupport.volteriaAllPhases
        val snapshots = mutableListOf<Pair<AdventureState, Int>>()
        val driver = NarratorTestSupport.Driver(path)
        val reference = driver.playToEnd(NarratorTestSupport.newJourney(seed)) { a -> snapshots += a to driver.n; a }
        val phases = listOf(JourneyPhase.SCENE, JourneyPhase.PUZZLE, JourneyPhase.LOAN_PICK, JourneyPhase.MERCHANT, JourneyPhase.DECK,
            JourneyPhase.COMBAT, JourneyPhase.POST_FIGHT_LOAN_PICK, JourneyPhase.PERK_PICK)
        for (phase in phases) {
            // A primeira e a última vez que a jornada passa pela fase (meio do ato 1 e de um ato adiante).
            val picks = snapshots.filter { it.first.journey!!.phase == phase }.let { listOf(it.first(), it.last()) }.distinct()
            for ((state, n) in picks) {
                val dev6 = NarratorTestSupport.asDev6Save(state)
                assertTrue(dev6.journey!!.narratorDecisions.isEmpty())
                assertEquals(state.journey!!.copy(narratorDecisions = emptyList()), dev6.journey)
                // Ler a cena não grava nada.
                AdventureEngine.currentValidatedScene(dev6)
                val resumed = NarratorTestSupport.Driver(path, n).playToEnd(dev6)
                val label = "$phase no ato ${state.journey!!.actIndex + 1}"
                assertEquals(label, JourneyPlaytestHarness.digestProjection(reference), JourneyPlaytestHarness.digestProjection(resumed))
                val already = state.journey!!.narratorDecisions.size
                assertEquals("$label: só as decisões seguintes", reference.journey!!.narratorDecisions.drop(already), resumed.journey!!.narratorDecisions)
            }
        }
    }

    /** B7.11: o arquivo da dev.7 relido por um decodificador para o qual o campo é desconhecido (como a dev.6) continua jogável. */
    @Test fun aDev7SaveReadByADecoderThatDoesNotKnowTheFieldStillPlays() {
        val seed = 43L
        val path = NarratorTestSupport.volteriaAllPhases
        val driver = NarratorTestSupport.Driver(path)
        val mid = mutableListOf<Pair<AdventureState, Int>>()
        val reference = driver.playToEnd(NarratorTestSupport.newJourney(seed)) { a -> mid += a to driver.n; a }
        val (state, n) = mid[mid.size / 2]
        val text = NarratorTestSupport.saveJson.encodeToString(AdventureState.serializer(), state)
        assertTrue(text.contains("\"narratorDecisions\""))
        // Para o decodificador, a chave vira um campo que ele não conhece (ignoreUnknownKeys = true, como a dev.6 lê).
        val unknown = text.replace("\"narratorDecisions\"", "\"narratorDecisionsDeUmaVersaoNova\"")
        val loaded = NarratorTestSupport.saveJson.decodeFromString(AdventureState.serializer(), unknown)
        assertEquals(state.journey!!.copy(narratorDecisions = emptyList()), loaded.journey)
        val resumed = NarratorTestSupport.Driver(path, n).playToEnd(loaded)
        assertEquals(JourneyPlaytestHarness.digestProjection(reference), JourneyPlaytestHarness.digestProjection(resumed))
        // Um JourneyState sem o campo (dev.6) e o da dev.7 sem registros têm o mesmo JSON (NEVER).
        val empty = JourneyState(definitionId = JourneyCatalogue.VOLTERIA_ID)
        assertFalse(NarratorTestSupport.saveJson.encodeToString(JourneyState.serializer(), empty).contains("narratorDecisions"))
    }
}

package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.narrator.NarratorDecisionKind
import br.com.ressonancia.core.narrator.NarratorDecisionRecord
import br.com.ressonancia.core.narrator.NarratorProviderId
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.core.replay.TelemetryRecorder
import br.com.ressonancia.prototype.export.ReportExporter
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.SaveLoadOutcome
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.persistence.SaveSnapshot
import br.com.ressonancia.prototype.ui.AppScreen
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Etapa 7, Passo 2 (B7.11, B7.12): o app grava o registro de cada decisão das cenas preparadas pela escrita atômica de hoje, no mesmo save
 * da transição que o criou, e só depois a tela recebe a cena nova. Reabrir não cria registro; um save da dev.6 (sem o campo) no meio do
 * ato carrega e grava só a próxima decisão. O relatório (JSON e Markdown) lista as decisões, com o provedor offline chamado de
 * "cenas preparadas".
 */
class NarratorDecisionsViewModelTest {
    @get:Rule val folders = TemporaryFolder()

    /** Um save gravado com sucesso e a aventura que a tela mostrava no instante da escrita (antes de receber a nova). */
    private data class Saved(val snapshot: SaveSnapshot, val onScreen: AdventureState?)

    /** A escrita atômica de hoje, que anota cada save e o que a tela mostrava naquele momento. */
    private class RecordingSaveRepository(dir: File) : SaveRepository(dir) {
        var vm: RessonanciaViewModel? = null
        val saves = mutableListOf<Saved>()

        override fun saveAtomic(snapshot: SaveSnapshot): Result<Unit> {
            val onScreen = vm?.uiState?.value?.adventure
            return super.saveAtomic(snapshot).also { if (it.isSuccess) saves += Saved(snapshot, onScreen) }
        }
    }

    private fun recordingVm(dir: File): Pair<RessonanciaViewModel, RecordingSaveRepository> {
        val repo = RecordingSaveRepository(dir)
        val vm = RessonanciaViewModel(repo, CollectionRepository(dir))
        repo.vm = vm
        return vm to repo
    }

    private val seed = 20261019L
    private val route = mapOf(0 to "opt_j1_vila", 1 to "opt_j2_caravana", 2 to "opt_j3_mercador", 3 to "opt_j4_sentinela", 4 to "opt_j5_kael")

    private fun RessonanciaViewModel.adventure() = uiState.value.adventure!!
    private fun RessonanciaViewModel.journey() = adventure().journey!!
    private fun RessonanciaViewModel.records() = journey().narratorDecisions
    private fun Saved.records() = snapshot.adventure.journey!!.narratorDecisions

    /** A luta ativa jogada pelo bot para os dois heróis, até vitória ou derrota. */
    private fun playCombatToEnd(vm: RessonanciaViewModel, hero: HeroId) {
        var safety = 0
        while (vm.uiState.value.activeCombat!!.phase == CombatPhase.PLANNING && safety++ < 60) {
            val state = vm.uiState.value.activeCombat!!
            assertTrue(vm.updateActiveHeroPlan { BotPlanner.plan(state, hero).copy(isConfirmed = false) })
            vm.confirmActiveHeroPlan()
            vm.dismissTurnResolutionModal()
            while (vm.uiState.value.activeCombat!!.phase == CombatPhase.AWAITING_EXCESS_DISCARD) {
                val combat = vm.uiState.value.activeCombat!!
                vm.chooseMandatoryExcessDiscard(combat.hero(combat.pendingExcessDiscardHero!!).hand.last().primaryPhysicalId)
            }
        }
    }

    /** Um passo da jornada solo do Presente pela rota sem Provas, como o jogador faria na tela. */
    private fun step(vm: RessonanciaViewModel) {
        val adv = vm.adventure()
        val journey = adv.journey!!
        if (adv.activeCombat != null) {
            playCombatToEnd(vm, adv.humanHero)
            if (vm.uiState.value.activeCombat!!.phase == CombatPhase.VICTORY) vm.confirmVictoryAndContinueAdventure()
            else vm.retryCurrentFightWithFullHp()
            return
        }
        when (journey.phase) {
            JourneyPhase.SCENE -> vm.selectNarrativeOptionInSoloOrConfirm(route.getValue(journey.actIndex))
            JourneyPhase.LOAN_PICK -> vm.selectNarrativeOptionInSoloOrConfirm(JourneyDirector.LOAN_PREFIX + journey.pendingLoanCandidates.first().code)
            JourneyPhase.MERCHANT -> vm.finishJourneyMerchant()
            JourneyPhase.DECK -> vm.confirmJourneyDeck(HeroId.entries.associateWith { JourneyDirector.effectiveDeck(adv, it) })
            JourneyPhase.POST_FIGHT_LOAN_PICK -> vm.confirmPostFightLoan(JourneyDirector.postFightLoanCandidates(adv).first())
            JourneyPhase.PERK_PICK -> vm.selectNarrativeOptionInSoloOrConfirm(JourneyDirector.PERK_PREFIX + journey.pendingPerkOffer.first().code)
            else -> fail("etapa inesperada ${journey.phase}")
        }
    }

    private fun playUntil(vm: RessonanciaViewModel, done: (RessonanciaViewModel) -> Boolean) {
        var guard = 0
        while (!done(vm)) {
            assertTrue("a jornada não chegou ao ponto esperado", guard++ < 300)
            step(vm)
        }
    }

    private fun atActScene(actIndex: Int): (RessonanciaViewModel) -> Boolean =
        { it.journey().actIndex == actIndex && it.journey().phase == JourneyPhase.SCENE }

    private fun idOf(adventureId: String, act: Int, kind: String) = "$adventureId:act$act:$kind"

    // --- Ordem de gravação ------------------------------------------------------------------------------------------------------

    @Test fun aNewJourneyWritesTheAct1RecordInItsFirstSaveBeforeTheScreenGetsTheScene() {
        val (vm, repo) = recordingVm(folders.newFolder("new"))
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, seed)
        val first = repo.saves.single()
        val adventureId = first.snapshot.adventure.adventureId
        val records = first.records()
        assertEquals(listOf(idOf(adventureId, 1, "scene")), records.map { it.decisionId })
        val record = records.single()
        assertEquals(NarratorDecisionKind.SCENE, record.kind)
        assertEquals(NarratorProviderId.OFFLINE, record.provider)
        assertNull(record.fallbackReason)
        assertTrue("o ato 1 tem a vila", "opt_j1_vila" in record.optionIds)
        assertNull("no instante da escrita, a tela ainda não tinha a jornada", first.onScreen)
        // Depois da escrita, a tela tem a cena e o mesmo registro; o relatório gravado também.
        assertEquals(AppScreen.ADVENTURE_SCENE, vm.uiState.value.currentScreen)
        assertEquals(records, vm.records())
        assertEquals(records, first.snapshot.playtestReport.narratorDecisions)
        assertEquals(records, vm.uiState.value.playtestReport!!.narratorDecisions)
        // O arquivo em disco é o desse save.
        val loaded = (repo.load() as SaveLoadOutcome.Loaded).snapshot
        assertEquals(records, loaded.adventure.journey!!.narratorDecisions)
    }

    @Test fun aFailedFirstSaveNeverShowsTheSceneNorItsDecision() {
        val dir = folders.newFolder("fail")
        val repo = RecordingSaveRepository(dir).apply { simulateWriteFailure = true }
        val vm = RessonanciaViewModel(repo, CollectionRepository(dir))
        repo.vm = vm
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, seed)
        assertTrue(repo.saves.isEmpty())
        assertNull("sem save, a tela não recebe a jornada nem o registro", vm.uiState.value.adventure)
        assertNotNull(vm.uiState.value.statusToastMessage)
    }

    @Test fun enteringTheNextActWritesItsRecordInTheSameSaveAsTheTransition() {
        val (vm, repo) = recordingVm(folders.newFolder("advance"))
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, seed)
        val adventureId = vm.adventure().adventureId
        playUntil(vm, atActScene(1))

        // Nenhum save perde, repete ou reescreve um registro: cada um começa com os registros do anterior.
        for ((prev, next) in repo.saves.zipWithNext()) {
            assertEquals(prev.records(), next.records().take(prev.records().size))
            assertEquals(next.records().size, next.records().map { it.decisionId }.toSet().size)
        }

        // A oferta de bênçãos do ato 1: o save que a abre já tem o registro, e a oferta é a gravada.
        val perksId = idOf(adventureId, 1, "perks")
        val perksSave = repo.saves.first { s -> s.records().any { it.decisionId == perksId } }
        val perks = perksSave.records().single { it.decisionId == perksId }
        assertEquals(NarratorDecisionKind.PERK_OFFER, perks.kind)
        assertEquals(JourneyPhase.PERK_PICK, perksSave.snapshot.adventure.journey!!.phase)
        assertEquals(perks.perkOffer, perksSave.snapshot.adventure.journey!!.pendingPerkOffer)
        assertNotEquals("a tela ainda não mostrava a oferta", JourneyPhase.PERK_PICK, perksSave.onScreen!!.journey!!.phase)
        assertTrue(perksSave.onScreen.journey!!.narratorDecisions.none { it.decisionId == perksId })

        // A entrada do ato 2: o mesmo save que muda o ato grava a decisão da cena nova, antes de a tela recebê-la.
        val sceneId = idOf(adventureId, 2, "scene")
        val enterSave = repo.saves.first { s -> s.records().any { it.decisionId == sceneId } }
        assertEquals(1, enterSave.snapshot.adventure.journey!!.actIndex)
        assertEquals(enterSave, repo.saves.first { it.snapshot.adventure.journey!!.actIndex == 1 })
        assertEquals(0, enterSave.onScreen!!.journey!!.actIndex)
        assertTrue(enterSave.onScreen.journey!!.narratorDecisions.none { it.decisionId == sceneId })
        assertEquals(listOf(idOf(adventureId, 1, "scene"), perksId, sceneId), enterSave.records().map { it.decisionId })
        assertEquals(enterSave.records(), vm.records())
        assertEquals(enterSave.records(), enterSave.snapshot.playtestReport.narratorDecisions)
    }

    // --- Reabrir e saves antigos ------------------------------------------------------------------------------------------------

    @Test fun reopeningTheAppInTheMiddleOfAnActCreatesNoRecord() {
        val dir = folders.newFolder("reopen")
        val (vm, _) = recordingVm(dir)
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, seed)
        playUntil(vm) { it.journey().phase == JourneyPhase.DECK }
        val before = vm.records()
        assertEquals(1, before.size)

        val (reopened, repo2) = recordingVm(dir)
        assertTrue("reabrir não grava nada", repo2.saves.isEmpty())
        assertEquals(before, reopened.records())
        assertEquals(before, reopened.uiState.value.playtestReport!!.narratorDecisions)
        reopened.reloadFromDisk()
        reopened.continueSavedAdventure()
        assertTrue("reabrir e tocar em Continuar não grava nada", repo2.saves.isEmpty())
        assertEquals(before, reopened.records())

        // O próximo passo do mesmo ato (o deck e a luta) também não cria registro.
        step(reopened)
        assertEquals(JourneyPhase.COMBAT, reopened.journey().phase)
        assertEquals(before, repo2.saves.single().records())
        assertEquals(before, reopened.records())
    }

    /** O JSON do save sem a chave das decisões, como a dev.6 o escreveria (na jornada e no relatório). */
    private val prettyJson = Json { prettyPrint = true }
    private val lenientJson = Json { ignoreUnknownKeys = true }

    private fun stripToDev6(file: File) {
        val json = prettyJson
        val root = json.parseToJsonElement(file.readText(Charsets.UTF_8)).jsonObject
        fun JsonObject.without(key: String) = JsonObject(this - key)
        fun JsonObject.edit(key: String, change: (JsonObject) -> JsonElement) = JsonObject(this + (key to change(getValue(key).jsonObject)))
        val stripped = root
            .edit("adventure") { adv -> adv.edit("journey") { it.without("narratorDecisions") } }
            .edit("playtestReport") { it.without("narratorDecisions") }
        val text = json.encodeToString(JsonObject.serializer(), stripped)
        assertFalse(text.contains("narratorDecisions"))
        file.writeText(text, Charsets.UTF_8)
    }

    @Test fun aDev6SaveInTheMiddleOfAnActLoadsAndRecordsOnlyTheNextDecision() {
        // Referência: a mesma jornada sem interrupção, até a cena do ato 2.
        val (reference, _) = recordingVm(folders.newFolder("reference"))
        reference.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, seed)
        playUntil(reference, atActScene(1))
        val referenceId = reference.adventure().adventureId

        val dir = folders.newFolder("dev6")
        val (vm, _) = recordingVm(dir)
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, seed)
        playUntil(vm) { it.journey().phase == JourneyPhase.DECK }
        val adventureId = vm.adventure().adventureId
        stripToDev6(File(dir, "ressonancia_save_v1.json"))

        val (loaded, repo) = recordingVm(dir)
        assertTrue("carregar não grava nada", repo.saves.isEmpty())
        assertEquals(JourneyPhase.DECK, loaded.journey().phase)
        assertTrue("o save da dev.6 não tem registros e nada é preenchido ao carregar", loaded.records().isEmpty())
        assertTrue(loaded.uiState.value.playtestReport!!.narratorDecisions.isEmpty())
        loaded.continueSavedAdventure()
        assertTrue(repo.saves.isEmpty())

        playUntil(loaded, atActScene(1))
        val firstWithRecord = repo.saves.indexOfFirst { it.records().isNotEmpty() }
        assertTrue(firstWithRecord >= 0)
        // Até a próxima decisão (a oferta de bênçãos do fim do ato 1), nenhum save tem registro.
        assertTrue(repo.saves.take(firstWithRecord).all { it.records().isEmpty() })
        val next = repo.saves[firstWithRecord]
        assertEquals(listOf(idOf(adventureId, 1, "perks")), next.records().map { it.decisionId })
        assertEquals(JourneyPhase.PERK_PICK, next.snapshot.adventure.journey!!.phase)
        // Nada retroativo: o ato 1 nunca ganha o registro da cena; o que vem depois é igual ao da jornada sem interrupção.
        assertTrue(loaded.records().none { it.decisionId == idOf(adventureId, 1, "scene") })
        fun normalized(records: List<NarratorDecisionRecord>, id: String) = records.map { it.copy(decisionId = it.decisionId.removePrefix(id)) }
        assertEquals(normalized(reference.records().drop(1), referenceId), normalized(loaded.records(), adventureId))
        assertEquals(loaded.records(), loaded.uiState.value.playtestReport!!.narratorDecisions)
    }

    // --- Relatório --------------------------------------------------------------------------------------------------------------

    @Test fun theReportListsTheDecisionsInJsonAndMarkdownAsPreparedScenes() {
        val (vm, _) = recordingVm(folders.newFolder("report"))
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, seed)
        playUntil(vm, atActScene(1))
        val records = vm.records()
        assertEquals(3, records.size)
        val report = vm.uiState.value.playtestReport!!
        assertEquals(records, report.narratorDecisions)

        val json = ReportExporter.reportJson(report, vm.economyReport())
        assertTrue(json.contains("\"narratorDecisions\""))
        records.forEach { assertTrue(it.decisionId, json.contains("\"${it.decisionId}\"")) }
        val decoded = lenientJson.decodeFromString(PlaytestReport.serializer(), json)
        assertEquals(records, decoded.narratorDecisions)

        val markdown = ReportExporter.reportMarkdown(report, vm.economyReport())
        println(markdown.substringAfter("## ${TelemetryRecorder.NARRATOR_SECTION_TITLE_PT}").substringBefore("\n\n## "))
        assertTrue(markdown.contains("## Decisões do mestre (cenas preparadas)"))
        val section = markdown.substringAfter("## Decisões do mestre (cenas preparadas)\n").substringBefore("\n\n")
        val lines = section.lines().filter { it.isNotBlank() }
        assertEquals("uma linha por decisão", records.size, lines.size)
        assertTrue(lines.all { it.startsWith("- **Ato ") && it.contains("(cenas preparadas)") })
        assertTrue(lines[0].startsWith("- **Ato 1 · cena** (cenas preparadas) · cena `${records[0].sceneId}`"))
        val vila = records[0].encounters.getValue("opt_j1_vila")
        assertTrue(lines[0], lines[0].contains("`opt_j1_vila` (encontro `$vila`, custo "))
        assertTrue(lines[0], lines[0].contains("custo máximo ${records[0].threatCost}"))
        assertTrue("o Presente não tem Rede", lines[0].contains("Rede: sem variante"))
        assertTrue(lines[1], lines[1].startsWith("- **Ato 1 · oferta de bênçãos** (cenas preparadas)"))
        assertTrue(lines[1], lines[1].contains("bênçãos ofertadas: " + records[1].perkOffer.joinToString(", ") { "`${it.code}`" }))
        assertTrue(lines.none { it.contains("motivo do fallback") })
        // GDD §3.2: a decisão offline nunca é apresentada como Narrador nem como IA.
        assertFalse(section.contains("Narrador"))
        assertFalse(Regex("\\bIA\\b").containsMatchIn(section))
    }

    @Test fun volteriaShowsItsRedeAndAClassicAdventureReportHasNoDecisions() {
        val (vm, _) = recordingVm(folders.newFolder("volteria"))
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, seed, JourneyCatalogue.volteria)
        val record = vm.records().single()
        assertNotNull(record.modifierId)
        val markdown = ReportExporter.reportMarkdown(vm.uiState.value.playtestReport!!)
        assertTrue(markdown, markdown.contains("Rede: Rede padrão (`${record.modifierId}`)"))
        assertTrue(markdown.contains("- **Ato 1 · cena** (cenas preparadas) · cena `${record.sceneId}`"))

        // A aventura clássica não tem jornada: nem a chave no JSON, nem a seção no Markdown.
        val (classic, _) = recordingVm(folders.newFolder("classic"))
        classic.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, seed)
        val report = classic.uiState.value.playtestReport!!
        assertTrue(report.narratorDecisions.isEmpty())
        assertFalse(ReportExporter.reportJson(report).contains("narratorDecisions"))
        assertFalse(ReportExporter.reportMarkdown(report).contains(TelemetryRecorder.NARRATOR_SECTION_TITLE_PT))
    }
}

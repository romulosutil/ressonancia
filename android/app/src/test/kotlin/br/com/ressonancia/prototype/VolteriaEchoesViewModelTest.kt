package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.chronicle.ChronicleCatalogue
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.AchievementKind
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.VictoryRewardKind
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.prototype.economy.ProfileEconomy
import br.com.ressonancia.prototype.economy.VolteriaAccess
import br.com.ressonancia.prototype.persistence.CollectionLoad
import br.com.ressonancia.prototype.persistence.CollectionProfile
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.LedgerEntry
import br.com.ressonancia.prototype.persistence.LedgerOrigin
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.persistence.SaveSnapshot
import br.com.ressonancia.prototype.ui.CHANGES_VOLTERIA_IF_PROVA_PT
import br.com.ressonancia.prototype.ui.CHANGES_VOLTERIA_PT
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import br.com.ressonancia.prototype.ui.volteriaChangesPt
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Etapa 4, Passo 3 no app: o registro de "visto" (`codexSeen`, separado das chaves pagas) gravado pelo ViewModel na transição confirmada,
 * de forma atômica e idempotente; um perfil v2 sem o campo carrega e grava os mesmos bytes; "Isto muda Voltéria" só para quem liberou
 * Voltéria (B4.2); a jornada em curso ignora a Crônica reescrita; a sala remota não grava nada no códex.
 */
class VolteriaEchoesViewModelTest {
    @get:Rule val folders = TemporaryFolder()

    private fun vm(dir: File) = RessonanciaViewModel(SaveRepository(dir), CollectionRepository(dir))

    private fun chronicleOf(vararg facts: Pair<String, String>): Chronicle =
        facts.fold(Chronicle()) { c, (pivot, outcome) -> c.record("presente_anterior", pivot, outcome) }

    private val volteriaRoute = mapOf(0 to "opt_v1_mercado", 1 to "opt_v2_bonde", 2 to "opt_v3_descansar", 3 to "opt_v4_executor", 4 to "opt_v5_aurora")
    private val presenteRoute = mapOf(0 to "opt_j1_vila", 1 to "opt_j2_caravana", 2 to "opt_j3_descansar", 3 to "opt_j4_sentinela", 4 to "opt_j5_kael")

    /**
     * Engine-only fast forward of a journey of [definition] with the frozen Crônica [chronicle], following [route], until [stop] holds
     * (fights won by state surgery, the first loan/blessing taken).
     */
    private fun advance(definition: JourneyDefinition, chronicle: Chronicle, route: Map<Int, String>, stop: (AdventureState) -> Boolean): AdventureState {
        var adv = AdventureEngine.createNewJourney("adv_e_${definition.id}", "sess_e", 20261103L, GameMode.SOLO_BOT, HeroId.RHEN, definition,
            RulesetCatalogue.localJourneyRuleset, provasEnabled = true, chronicle = chronicle)
        var guard = 0
        while (!stop(adv) && guard++ < 200) {
            val j = adv.journey!!
            adv = when (j.phase) {
                JourneyPhase.SCENE -> AdventureEngine.commitChoice(adv, route.getValue(j.actIndex), "fx_c$guard")
                JourneyPhase.LOAN_PICK, JourneyPhase.PERK_PICK, JourneyPhase.POST_FIGHT_LOAN_PICK ->
                    AdventureEngine.commitChoice(adv, AdventureEngine.currentValidatedScene(adv).options.first().optionId, "fx_o$guard")
                JourneyPhase.MERCHANT -> AdventureEngine.commitChoice(adv, JourneyDirector.OPT_MERCHANT_DONE, "fx_m$guard")
                JourneyPhase.DECK -> JourneyDirector.confirmDeck(adv, "fx_d$guard")
                JourneyPhase.COMBAT -> JourneyDirector.confirmVictory(adv.copy(activeCombat = adv.activeCombat!!.copy(phase = CombatPhase.VICTORY)),
                    "fx_v$guard", RulesetCatalogue.configFor(adv))
                JourneyPhase.PUZZLE, JourneyPhase.FINISHED -> error("fixture: ${j.phase}")
            }
        }
        assertTrue("fixture não chegou ao ponto pedido", stop(adv))
        return adv
    }

    private fun atScene(definition: JourneyDefinition, chronicle: Chronicle, act: Int, route: Map<Int, String> = volteriaRoute) =
        advance(definition, chronicle, route) { it.journey!!.actIndex == act && it.journey!!.phase == JourneyPhase.SCENE }

    private fun atLastFightWon(definition: JourneyDefinition, chronicle: Chronicle, route: Map<Int, String>): AdventureState {
        val adv = advance(definition, chronicle, route) { it.journey!!.actIndex == definition.acts.lastIndex && it.journey!!.phase == JourneyPhase.COMBAT }
        return adv.copy(activeCombat = adv.activeCombat!!.copy(phase = CombatPhase.VICTORY))
    }

    private fun saved(dir: File, adv: AdventureState, profile: CollectionProfile? = null): RessonanciaViewModel {
        profile?.let { assertTrue(CollectionRepository(dir).saveAtomic(it).isSuccess) }
        val report = PlaytestReport(rulesetVersion = adv.rulesetVersion, contentVersion = adv.contentVersion, sessionId = adv.sessionId,
            adventureId = adv.adventureId, adventureSeed = adv.seed, mode = adv.mode, humanHero = adv.humanHero)
        assertTrue(SaveRepository(dir).saveAtomic(SaveSnapshot(rulesetVersion = adv.rulesetVersion, contentVersion = adv.contentVersion,
            lastCommitId = "fixture", savedAtEpochMs = 0L, adventure = adv, playtestReport = report)).isSuccess)
        return vm(dir).also { it.continueSavedAdventure() }
    }

    private fun fileOf(dir: File) = CollectionRepository(dir).file

    // ---------------------------------------------------------------- codexSeen

    @Test fun theSceneKeyIsRecordedOnlyAtTheConfirmedTransitionAndNeverAsAPaidKey() {
        val dir = folders.newFolder("cena")
        val c = chronicleOf(ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_PROTEGIDA)
        val vm = saved(dir, atScene(JourneyCatalogue.volteria, c, 0))
        // A praça com a estátua está na tela, mas nada foi confirmado: nada visto ainda.
        assertTrue(JourneyDirector.currentAct(vm.uiState.value.adventure!!).narrativePt.contains("estátua"))
        assertTrue(vm.uiState.value.codexSeen.isEmpty())
        assertFalse(fileOf(dir).isFile && fileOf(dir).readText().contains("codexSeen"))
        vm.selectNarrativeOptionInSoloOrConfirm("opt_v1_mercado")
        assertEquals("opt_v1_mercado", vm.uiState.value.adventure!!.journey!!.choices.single().optionId)
        // A variante da praça e a marca de visita do Distrito Velho (a dupla passou por lá).
        assertEquals(listOf("ach:futuro_volteria:vila:praca_estatua:SCENE", "ach:futuro_volteria:vila:visita:SCENE"), vm.uiState.value.codexSeen)
        assertTrue("nada de Voltéria nas chaves pagas", vm.uiState.value.collection.redeemedAchievementKeys.isEmpty())
        assertEquals(0, vm.uiState.value.collection.diamonds)
        // Gravado no mesmo arquivo da coleção; um processo novo lê o mesmo.
        val reloaded = CollectionRepository(dir).load()
        assertTrue(reloaded is CollectionLoad.Loaded)
        assertEquals(listOf("ach:futuro_volteria:vila:praca_estatua:SCENE", "ach:futuro_volteria:vila:visita:SCENE"), reloaded.profile.codexSeen)
        assertTrue(reloaded.profile.collection.redeemedAchievementKeys.isEmpty())
    }

    @Test fun aWholeVolteriaJourneyGoesToTheCodexIdempotentlyAndNothingToTheRedeemedKeys() {
        val dir = folders.newFolder("inteira")
        val c = chronicleOf(ChronicleCatalogue.SENTINELA to ChronicleCatalogue.SENTINELA_VENCIDA, ChronicleCatalogue.CARAVANA to ChronicleCatalogue.CARAVANA_SALVA)
        val vm = saved(dir, atLastFightWon(JourneyCatalogue.volteria, c, volteriaRoute))
        vm.confirmVictoryAndContinueAdventure()
        assertEquals(JourneyPhase.FINISHED, vm.uiState.value.adventure!!.journey!!.phase)
        val expected = listOf(
            "ach:futuro_volteria:oficina_maia:visita:SCENE",
            "ach:futuro_volteria:ponte_brasas:bonde:BONUS",
            "ach:futuro_volteria:ponte_brasas:bonde:FIGHT",
            "ach:futuro_volteria:ponte_brasas:mercado_suspenso:SCENE",
            "ach:futuro_volteria:ponte_brasas:visita:SCENE",
            "ach:futuro_volteria:ruinas_sentinela:executor:FIGHT",
            "ach:futuro_volteria:ruinas_sentinela:marcas_sentinela:SCENE",
            "ach:futuro_volteria:ruinas_sentinela:visita:SCENE",
            "ach:futuro_volteria:sino:aurora:FIGHT",
            "ach:futuro_volteria:sino:final_aurora:ENDING",
            "ach:futuro_volteria:sino:visita:SCENE",
            "ach:futuro_volteria:vila:mercado:FIGHT",
            "ach:futuro_volteria:vila:visita:SCENE"
        )
        assertEquals(expected, vm.uiState.value.codexSeen)
        assertEquals("lista ordenada, sem repetição", expected.sorted().distinct(), vm.uiState.value.codexSeen)
        assertTrue(vm.uiState.value.codexSeen.all { AchievementCatalogue.byKey(it) != null && !AchievementCatalogue.isPayable(AchievementCatalogue.byKey(it)!!) })
        assertTrue(vm.uiState.value.collection.redeemedAchievementKeys.isEmpty())
        assertEquals(0, vm.uiState.value.collection.diamonds)
        assertTrue(vm.uiState.value.diamondLedger.none { it.origin == LedgerOrigin.GAME || it.origin == LedgerOrigin.ACHIEVEMENT })
        // Idempotente: reabrir (processo novo) e sincronizar de novo não reescreve o arquivo.
        val bytes = fileOf(dir).readBytes()
        val again = vm(dir)
        again.reloadFromDisk()
        assertEquals(expected, again.uiState.value.codexSeen)
        assertArrayEquals(bytes, fileOf(dir).readBytes())
    }

    /** B5.14 (P8, Etapa 5): o Presente paga como antes e só grava no códex as marcas de visita (valor 0), nunca chave paga ou eco. */
    @Test fun thePresentePaysAsBeforeAndRecordsOnlyItsVisitMarksInTheCodex() {
        val dir = folders.newFolder("presente")
        val vm = saved(dir, atLastFightWon(JourneyCatalogue.world1, chronicleOf(), presenteRoute))
        vm.confirmVictoryAndContinueAdventure()
        assertTrue(vm.uiState.value.collection.diamonds > 0)
        assertTrue(AchievementCatalogue.volteriaUnlockKey in vm.uiState.value.collection.redeemedAchievementKeys)
        val seen = vm.uiState.value.codexSeen
        assertTrue(seen.toString(), seen.isNotEmpty() && seen.all { it.startsWith("ach:presente:") && it.endsWith(":visita:SCENE") })
        assertTrue(seen.all { AchievementCatalogue.byKey(it)!!.amount == 0 })
    }

    @Test fun theProfileEconomyRecordsTheCodexAtomicallyAndOnlyWhenSomethingIsNew() {
        val dir = folders.newFolder("economia")
        val repo = CollectionRepository(dir)
        val economy = ProfileEconomy(repo, CollectionProfile(collection = PlayerCollection(diamonds = 12)))
        assertTrue(economy.recordCodexSeen(emptyList()))
        assertFalse("nada novo, nada gravado", fileOf(dir).exists())
        assertTrue(economy.recordCodexSeen(listOf("ach:futuro_volteria:vila:rota_manutencao:SCENE", "ach:futuro_volteria:vila:mercado:FIGHT")))
        val bytes = fileOf(dir).readBytes()
        assertEquals(listOf("ach:futuro_volteria:vila:mercado:FIGHT", "ach:futuro_volteria:vila:rota_manutencao:SCENE"), economy.profile.codexSeen)
        assertEquals("os Diamantes ficam como estavam", 12, economy.collection.diamonds)
        assertTrue(economy.recordCodexSeen(listOf("ach:futuro_volteria:vila:mercado:FIGHT")))
        assertArrayEquals(bytes, fileOf(dir).readBytes())
        // Coleção somente leitura: falha sem mudar o perfil.
        val failing = ProfileEconomy(CollectionRepository(folders.newFolder("falha")).also { it.writeFailureInjector = { java.io.IOException("disco") } })
        assertFalse(failing.recordCodexSeen(listOf("ach:futuro_volteria:vila:mercado:FIGHT")))
        assertTrue(failing.profile.codexSeen.isEmpty())
    }

    @Test fun theRemoteRoomNeverWritesTheCodex() {
        val dir = folders.newFolder("remoto")
        val vm = vm(dir)
        val events = AchievementCatalogue.volteria.filter { it.kind != AchievementKind.SCENE }.map { a ->
            JourneyRewardEvent(if (a.kind == AchievementKind.ENDING) "journey:r:complete" else "journey:r:act${a.actNumber}:${a.engineKey}", VictoryRewardKind.COMMON)
        }
        vm.applyRemoteJourneyRewards(events, JourneyCatalogue.VOLTERIA_ID)
        assertTrue(vm.uiState.value.codexSeen.isEmpty())
        assertEquals(0, vm.uiState.value.collection.diamonds)
    }

    // ---------------------------------------------------------------- bytes do perfil v2

    /** The exact shape of `ressonancia_collection_v2.json` written by the Etapa 3 code (before codexSeen). */
    @Serializable
    private data class CollectionProfileEtapa3(
        val schemaVersion: Int,
        val collection: PlayerCollection,
        val ledger: List<LedgerEntry>,
        val chronicle: Chronicle
    )

    @Test fun aV2ProfileWithoutTheFieldLoadsAndIsWrittenWithTheSameBytes() {
        val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }
        val collection = PlayerCollection(diamonds = 37, redeemedAchievementKeys = setOf("ach:presente:vila:vila:FIGHT"))
        val ledger = listOf(LedgerEntry("ach:presente:vila:vila:FIGHT", LedgerOrigin.GAME, 37, "COMMON·journey:a:1:act1:vila"))
        val chronicle = Chronicle().record("a", ChronicleCatalogue.VILA_DESTINO, ChronicleCatalogue.VILA_PROTEGIDA)
        val etapa3 = json.encodeToString(CollectionProfileEtapa3(CollectionProfile.CURRENT_SCHEMA_VERSION, collection, ledger, chronicle)).toByteArray(Charsets.UTF_8)
        val dir = folders.newFolder("bytes")
        fileOf(dir).writeBytes(etapa3)
        val load = CollectionRepository(dir).load()
        assertTrue(load is CollectionLoad.Loaded)
        assertTrue(load.profile.codexSeen.isEmpty())
        assertEquals(CollectionProfile(collection = collection, ledger = ledger, chronicle = chronicle), load.profile)
        assertArrayEquals("carregar não reescreve", etapa3, fileOf(dir).readBytes())
        assertTrue(CollectionRepository(dir).saveAtomic(load.profile).isSuccess)
        assertArrayEquals("gravar de novo dá os mesmos bytes", etapa3, fileOf(dir).readBytes())
        // Com algo visto, o campo aparece; sem nada, some de novo do arquivo.
        val seen = load.profile.withCodexSeen(listOf("ach:futuro_volteria:vila:praca_estatua:SCENE"))
        assertTrue(CollectionRepository(dir).saveAtomic(seen).isSuccess)
        assertTrue(fileOf(dir).readText().contains("\"codexSeen\""))
        assertEquals(seen, CollectionRepository(dir).load().profile)
        assertEquals(load.profile, seen.copy(codexSeen = emptyList()))
    }

    // ---------------------------------------------------------------- acesso (B4.2) e "Isto muda Voltéria"

    @Test fun onlyAProfileThatHasVolteriaSeesWhatThePresenteChangesThere() {
        val locked = PlayerCollection()
        val finished = PlayerCollection(redeemedAchievementKeys = setOf(AchievementCatalogue.volteriaUnlockKey))
        assertEquals("ach:presente:sino:final_kael:ENDING", AchievementCatalogue.volteriaUnlockKey)
        assertFalse(VolteriaAccess.isUnlocked(locked, playtestRulesEnabled = false))
        assertTrue(VolteriaAccess.isUnlocked(locked, playtestRulesEnabled = true))
        assertTrue(VolteriaAccess.isUnlocked(finished, playtestRulesEnabled = false))

        val presente = AdventureEngine.createNewJourney("adv_p", "s", 3L, GameMode.SOLO_BOT, HeroId.RHEN, JourneyCatalogue.world1,
            RulesetCatalogue.localJourneyRuleset, provasEnabled = true)
        for (unlocked in listOf(false, true)) for (o in AdventureEngine.currentValidatedScene(presente).options) {
            val line = volteriaChangesPt(presente, o.optionId, unlocked)
            if (!unlocked) assertNull("sem Voltéria, nada de Voltéria: ${o.optionId}", line)
            else assertNotNull(o.optionId, line)
        }
        assertEquals("${CHANGES_VOLTERIA_PT}o Distrito Velho ganha uma praça com a estátua da dupla.", volteriaChangesPt(presente, "opt_j1_vila", true))
        assertEquals("${CHANGES_VOLTERIA_PT}abre a rota de manutenção no Distrito Velho.", volteriaChangesPt(presente, "opt_j1_rastros", true))
        // O motor não muda: a linha da prévia é a mesma para todos; a frase vem do catálogo do eco.
        val vila = AdventureEngine.currentValidatedScene(presente).options.single { it.optionId == "opt_j1_vila" }
        assertFalse(vila.mechanicalConsequencePt.contains("Voltéria"))
        // Ato 4 com Provas: os selos só mudam Voltéria se a Sentinela despertar; contornar não muda.
        val act4 = presente.copy(journey = presente.journey!!.copy(actIndex = 3, level = 4))
        assertEquals("${CHANGES_VOLTERIA_IF_PROVA_PT}a base da Torre de Transmissão guarda as marcas da luta contra a Sentinela.", volteriaChangesPt(act4, "opt_j4_selos", true))
        assertNull(volteriaChangesPt(act4, "opt_j4_ravinas", true))
        assertNotNull(volteriaChangesPt(act4, "opt_j4_sentinela", true))
        // Em Voltéria nada diz "Isto muda Voltéria".
        val volteria = AdventureEngine.createNewJourney("adv_v", "s", 3L, GameMode.SOLO_BOT, HeroId.RHEN, JourneyCatalogue.volteria,
            RulesetCatalogue.localJourneyRuleset, provasEnabled = true, chronicle = chronicleOf(ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_RASTROS))
        for (o in AdventureEngine.currentValidatedScene(volteria).options) assertNull(volteriaChangesPt(volteria, o.optionId, true))
    }

    @Test fun theViewModelUnlocksVolteriaWithTheEndingKeyOrTheTestRules() {
        val fresh = vm(folders.newFolder("fresco"))
        assertFalse(fresh.uiState.value.volteriaUnlocked)
        fresh.setPlaytestRulesEnabled(true)
        assertTrue(fresh.uiState.value.volteriaUnlocked)
        fresh.setPlaytestRulesEnabled(false)
        assertFalse(fresh.uiState.value.volteriaUnlocked)
        val dir = folders.newFolder("concluido")
        assertTrue(CollectionRepository(dir).saveAtomic(CollectionProfile(collection = PlayerCollection(redeemedAchievementKeys = setOf(AchievementCatalogue.volteriaUnlockKey)))).isSuccess)
        assertTrue(vm(dir).uiState.value.volteriaUnlocked)
    }

    // ---------------------------------------------------------------- Crônica congelada

    @Test fun aJourneyInProgressKeepsItsFrozenChronicleWhenTheProfileRewritesIt() {
        val dir = folders.newFolder("congelada")
        val c = chronicleOf(ChronicleCatalogue.CARAVANA to ChronicleCatalogue.CARAVANA_SALVA)
        val vm = saved(dir, atScene(JourneyCatalogue.volteria, c, 1), CollectionProfile(chronicle = c))
        fun options(v: RessonanciaViewModel) = AdventureEngine.currentValidatedScene(v.uiState.value.adventure!!).options.map { it.optionId }
        assertTrue("opt_v2_mercado_suspenso" in options(vm))
        assertTrue(vm.rewriteChronicle())
        assertTrue(vm.uiState.value.chronicle.outcomes.isEmpty())
        assertTrue("a jornada em curso ignora a Crônica reescrita", "opt_v2_mercado_suspenso" in options(vm))
        val reopened = vm(dir).also { it.continueSavedAdventure() }
        assertTrue("opt_v2_mercado_suspenso" in options(reopened))
        // A opção do eco é aceita pelo caminho do app e leva à loja.
        reopened.selectNarrativeOptionInSoloOrConfirm("opt_v2_mercado_suspenso")
        assertEquals(JourneyPhase.MERCHANT, reopened.uiState.value.adventure!!.journey!!.phase)
        assertTrue("ach:futuro_volteria:ponte_brasas:mercado_suspenso:SCENE" in reopened.uiState.value.codexSeen)
    }
}

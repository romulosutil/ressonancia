package br.com.ressonancia.prototype

import br.com.ressonancia.core.bot.BotPolicies
import br.com.ressonancia.core.bot.BotPlanOutcome
import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.bot.utility.AnnouncementOutcome
import br.com.ressonancia.prototype.ui.offeredPings
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.AvoidedBlow
import br.com.ressonancia.core.rules.AvoidedBlowReason
import br.com.ressonancia.core.rules.TurnSummary
import br.com.ressonancia.prototype.persistence.AppPreferencesSnapshot
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.ui.PlaytestRules
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import br.com.ressonancia.prototype.ui.botAnnouncementChipPt
import br.com.ressonancia.prototype.ui.botAnnouncementLinesPt
import br.com.ressonancia.prototype.ui.botChangedPlanPt
import br.com.ressonancia.prototype.ui.coopHint
import br.com.ressonancia.prototype.ui.coopHintPt
import br.com.ressonancia.prototype.ui.combatEnemyLabelsPt
import br.com.ressonancia.prototype.ui.partnerSignalChipPt
import br.com.ressonancia.prototype.ui.turnSummarySpokenPt
import br.com.ressonancia.prototype.ui.turnSummaryStripPt
import br.com.ressonancia.prototype.ui.withOfferedPings
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Lote 2, trilha E: UX-4 (a faixa do fim do turno, lida do `TurnSummary` do core) e MOB-2 (a chave de debug "Bot avisa antes", que liga a
 * bridge-10 no solo). JVM; a tela e o chip no aparelho ficam no teste instrumentado `TurnSummaryAndBotAnnounceUiTest`.
 */
class TurnSummaryStripAndBotAnnounceTest {
    @get:Rule val folders = TemporaryFolder()

    // ---- UX-4: texto da faixa

    private fun summary(dealt: Int = 0, avoided: List<AvoidedBlow> = emptyList(), guard: Int = 0, hpLost: Int = 0) = TurnSummary(
        turnNumber = 3, damageDealt = dealt, damageDealtByHero = mapOf(HeroId.RHEN to dealt, HeroId.ILSA to 0), damageDealtWithoutHero = 0,
        announcedDamage = avoided.sumOf { it.announcedDamage } + hpLost + guard, avoided = avoided, guardAbsorbed = guard,
        guardAbsorbedByHero = mapOf(HeroId.RHEN to guard, HeroId.ILSA to 0), heroHpLost = hpLost
    )

    private fun blow(id: String, reason: AvoidedBlowReason, damage: Int) = AvoidedBlow(id, EnemyKind.ECO_LOBO, reason, damage, setOf(HeroId.RHEN))
    private val labels = mapOf("e1" to "Lobo 1", "e2" to "Lobo 2", "e3" to "Lobo 3")

    @Test fun stripHasTheThreePartsAndNamesWhoFellByThePlate() {
        assertEquals("Causaram 26 · evitaram 12 (Lobo 1 caiu antes) · Guarda segurou 6",
            turnSummaryStripPt(summary(26, listOf(blow("e1", AvoidedBlowReason.FELL, 12)), guard = 6), labels))
        assertEquals("Resumo do turno 3: Causaram 26; evitaram 12 (Lobo 1 caiu antes); Guarda segurou 6.",
            turnSummarySpokenPt(3, "Causaram 26 · evitaram 12 (Lobo 1 caiu antes) · Guarda segurou 6"))
    }

    @Test fun partsAtZeroAreLeftOutAndTheFirstOneIsCapitalized() {
        assertEquals("Causaram 14", turnSummaryStripPt(summary(14), labels))
        assertEquals("Evitaram 8", turnSummaryStripPt(summary(avoided = listOf(blow("e2", AvoidedBlowReason.CONTROLLED, 8))), labels))
        assertEquals("Guarda segurou 5", turnSummaryStripPt(summary(guard = 5, hpLost = 7), labels))
        assertEquals("Causaram 9 · Guarda segurou 3", turnSummaryStripPt(summary(9, guard = 3), labels))
        // Caiu sem golpe anunciado (intenção sem dano): nada evitado, nada a nomear.
        assertEquals("Causaram 30", turnSummaryStripPt(summary(30, listOf(blow("e1", AvoidedBlowReason.FELL, 0))), labels))
    }

    @Test fun severalFallsAreJoinedAndOnlyFallsAreNamed() {
        val avoided = listOf(blow("e1", AvoidedBlowReason.FELL, 12), blow("e2", AvoidedBlowReason.CONTROLLED, 8), blow("e3", AvoidedBlowReason.FELL, 10))
        assertEquals("Causaram 40 · evitaram 30 (Lobo 1 e Lobo 3 caíram antes)", turnSummaryStripPt(summary(40, avoided), labels))
        assertEquals("Evitaram 12 (Inimigo caiu antes)", turnSummaryStripPt(summary(avoided = listOf(blow("x", AvoidedBlowReason.FELL, 12))), labels))
    }

    @Test fun noSummaryOrNothingToSayMeansNoStrip() {
        assertNull(turnSummaryStripPt(null, labels))
        assertNull("turno vazio", turnSummaryStripPt(summary(), labels))
        assertNull("só Vida perdida: nenhuma das três partes", turnSummaryStripPt(summary(hpLost = 9), labels))
    }

    // ---- telas montadas com o motor real

    private fun vm(dir: File, debug: Boolean = true) =
        RessonanciaViewModel(SaveRepository(dir), CollectionRepository(dir), debugToolsEnabled = debug)

    private fun RessonanciaViewModel.combat() = uiState.value.activeCombat!!

    private fun RessonanciaViewModel.villageFight(): RessonanciaViewModel = apply {
        openJourneySetup()
        startSetupJourney(GameMode.SOLO_BOT, HeroId.RHEN, 100L)
        selectNarrativeOptionInSoloOrConfirm("opt_j1_vila")
        confirmJourneyDeck(emptyMap(), CardAbilityId.PONTE_FLAMEJANTE)
        assertEquals(CombatPhase.PLANNING, combat().phase)
    }

    private fun closeTurn(vm: RessonanciaViewModel) {
        vm.dismissTurnResolutionModal()
        while (vm.combat().phase == CombatPhase.AWAITING_EXCESS_DISCARD) {
            val c = vm.combat()
            vm.chooseMandatoryExcessDiscard(c.hero(c.pendingExcessDiscardHero!!).hand.last().primaryPhysicalId)
        }
    }

    /** The bot's plan the ViewModel must produce for [combat] with [policy]: the human (empty plan) confirmed first, as in confirmActiveHeroPlan. */
    private fun expectedBotPlan(combat: CombatState, policy: BotPolicyId): HeroTurnPlan {
        val updated = combat.updatePlan(HeroId.RHEN) { it.withOfferedPings(combat).copy(isConfirmed = true) }
        return BotPolicies.planWithTrace(policy, updated, HeroId.ILSA, updated.publicPartnerStateFor(HeroId.ILSA)).plan
    }

    @Test fun stripOfARealTurnIsTheCoresSummaryWithThePlateNames() {
        val vm = vm(folders.newFolder("strip")).villageFight()
        vm.confirmActiveHeroPlan()
        val result = vm.uiState.value.activeTurnResolutionModal!!
        val start = result.presentationStartState!!
        val summary = TurnSummary.of(result)
        assertNotNull(summary)
        assertEquals(turnSummaryStripPt(summary, combatEnemyLabelsPt(start.enemies)), turnSummaryStripPt(result))
        assertNotNull("o bot agiu: a faixa tem o que dizer", turnSummaryStripPt(result))
        assertNull("sem início do turno (save antigo): sem faixa", turnSummaryStripPt(result.copy(presentationStartState = null)))
        closeTurn(vm)
        assertEquals("a faixa do planejamento lê o mesmo resultado", result.resultId, vm.uiState.value.lastCompletedTurnResult?.resultId)
    }

    // ---- MOB-2: chave desligada = hoje

    @Test fun keyOffIsTodaysSoloBotByteForByte() {
        assertFalse("desligada por padrão", AppPreferencesSnapshot().botAnnouncesFirst)
        val json = Json { encodeDefaults = true }
        assertFalse("desligada, a chave não entra no arquivo de preferências",
            json.encodeToString(AppPreferencesSnapshot()).contains("botAnnouncesFirst"))
        assertTrue(json.encodeToString(AppPreferencesSnapshot(botAnnouncesFirst = true)).contains("\"botAnnouncesFirst\":true"))

        val vm = vm(folders.newFolder("off")).villageFight()
        assertFalse(vm.uiState.value.botAnnouncesFirst)
        repeat(2) {
            vm.syncSoloBotAnnouncement()
            val combat = vm.combat()
            if (combat.phase != CombatPhase.PLANNING) return@repeat
            assertTrue("sem anúncio, o plano aberto do bot fica vazio", combat.planFor(HeroId.ILSA).pings.isEmpty())
            assertNull("sem chip", botAnnouncementChipPt(combat.publicPartnerStateFor(HeroId.RHEN)))
            val config = RulesetCatalogue.configFor(combat)
            assertEquals(BotPolicies.soloDefaultFor(config), BotPolicies.soloPolicyFor(config, botAnnouncesFirst = false))
            val expected = expectedBotPlan(combat, BotPolicies.soloDefaultFor(config))
            vm.confirmActiveHeroPlan()
            val start = vm.uiState.value.activeTurnResolutionModal!!.presentationStartState!!
            assertEquals("o plano do bot é o de hoje (soloDefaultFor)", expected, start.planIlsa)
            assertNotEquals(BotPolicyId.UTILITY_10.version, start.planIlsa.botPolicyVersion)
            closeTurn(vm)
        }
    }

    // ---- MOB-2: chave ligada = anúncio no plano aberto e cumprimento na confirmação

    @Test fun keyOnAnnouncesInTheOpenPlanAndKeepsItOnConfirmation() {
        val dir = folders.newFolder("on")
        val vm = vm(dir)
        vm.setBotAnnouncesFirst(true)
        assertTrue(vm.uiState.value.botAnnouncesFirst)
        vm.villageFight()
        var announcedTurns = 0
        repeat(3) { turn ->
            vm.syncSoloBotAnnouncement()
            val combat = vm.combat()
            if (combat.phase != CombatPhase.PLANNING) return@repeat
            val config = RulesetCatalogue.configFor(combat)
            val policy = BotPolicies.soloPolicyFor(config, botAnnouncesFirst = true)
            assertEquals(BotPolicyId.UTILITY_10, policy)
            val announced = BotPolicies.announce(policy, combat, HeroId.ILSA, config)
            assertEquals("turno ${turn + 1}: o anúncio está no plano aberto do bot", announced, combat.planFor(HeroId.ILSA).pings)
            assertFalse(combat.planFor(HeroId.ILSA).isConfirmed)
            assertTrue(announced.size <= 2 && PingType.BREAK !in announced)
            if (announced.isNotEmpty()) {
                announcedTurns++
                val chip = botAnnouncementChipPt(combat.publicPartnerStateFor(HeroId.RHEN))!!
                assertTrue(chip.shortPt, chip.shortPt.startsWith("Ilsa pretende: "))
                assertTrue(chip.spokenPt, chip.spokenPt.startsWith("Ilsa, o bot, pretende "))
            }
            vm.syncSoloBotAnnouncement()
            assertEquals("idempotente", announced, vm.combat().planFor(HeroId.ILSA).pings)

            val expected = expectedBotPlan(vm.combat(), policy)
            vm.confirmActiveHeroPlan()
            val start = vm.uiState.value.activeTurnResolutionModal!!.presentationStartState!!
            assertEquals("a confirmação usa a mesma política", expected, start.planIlsa)
            assertEquals("bridge-10-anuncia", start.planIlsa.botPolicyVersion)
            assertEquals("o bot cumpre no plano o que anunciou", announced, start.planIlsa.pings)
            closeTurn(vm)
        }
        assertTrue("o bot anunciou em algum turno", announcedTurns > 0)

        // Só no arquivo de preferências: uma nova sessão em debug volta com a chave ligada.
        assertTrue(vm(dir).uiState.value.botAnnouncesFirst)
    }

    @Test fun turningTheKeyOffClearsALeftoverAnnouncement() {
        val vm = vm(folders.newFolder("toggle"))
        vm.villageFight()
        vm.setBotAnnouncesFirst(true)
        val announced = vm.combat().planFor(HeroId.ILSA).pings
        assertTrue("ligar já publica o anúncio", announced.isNotEmpty())
        vm.setBotAnnouncesFirst(false)
        assertTrue(vm.combat().planFor(HeroId.ILSA).pings.isEmpty())
    }

    @Test fun botChipSaysWhatTheBotWillDoAndWhoSendsThePonte() {
        val vm = vm(folders.newFolder("chip")).villageFight()
        val withSignals = vm.combat().updatePlan(HeroId.ILSA) { it.copy(pings = listOf(PingType.BRIDGE, PingType.ATTACK)) }
        val chip = botAnnouncementChipPt(withSignals.publicPartnerStateFor(HeroId.RHEN))!!
        assertEquals("Ilsa pretende: Ponte → você +1", chip.shortPt)
        assertEquals("Ilsa, o bot, pretende enviar uma Ponte para você e atacar. Pode mudar se a luta mudar.", chip.spokenPt)
        // A dupla local continua com o chip da L1-3.
        assertEquals("Vamos de Ponte? +1", partnerSignalChipPt(withSignals.publicPartnerStateFor(HeroId.RHEN))!!.shortPt)
        assertNull(botAnnouncementChipPt(vm.combat().publicPartnerStateFor(HeroId.RHEN)))
    }

    // ---- R4-2 / R4-3: anúncio descumprido e dica da Ponte

    @Test fun brokenAnnouncementIsADiscreetNoteAtTheEndOfTheStrip() {
        assertNull(botChangedPlanPt("Ilsa", kept = null))
        assertNull(botChangedPlanPt("Ilsa", kept = true))
        assertEquals("Ilsa mudou de plano", botChangedPlanPt("Ilsa", kept = false))
        assertEquals("Causaram 14 · Ilsa mudou de plano", turnSummaryStripPt(summary(14), labels, "Ilsa mudou de plano"))
        assertEquals("só a nota, sem resumo", "Ilsa mudou de plano", turnSummaryStripPt(null, labels, "Ilsa mudou de plano"))
        assertEquals("Ilsa mudou de plano", turnSummaryStripPt(summary(), labels, "Ilsa mudou de plano"))
    }

    @Test fun keptFlagComesFromTheCoresOutcome() {
        val vm = vm(folders.newFolder("hook"))
        val plan = HeroTurnPlan(HeroId.ILSA)
        assertNull("sem plano do bot", vm.soloBotAnnouncementKept(null))
        assertNull("fora da bridge-10", vm.soloBotAnnouncementKept(BotPlanOutcome(plan, emptyList())))
        assertEquals(true, vm.soloBotAnnouncementKept(BotPlanOutcome(plan, emptyList(),
            AnnouncementOutcome(listOf(PingType.ATTACK), listOf(PingType.ATTACK), emptyList()))))
        assertEquals(false, vm.soloBotAnnouncementKept(BotPlanOutcome(plan, emptyList(),
            AnnouncementOutcome(listOf(PingType.BRIDGE, PingType.ATTACK), listOf(PingType.ATTACK), listOf(PingType.BRIDGE)))))
    }

    /**
     * R4-2 no fluxo real: o humano sinaliza "Ponte"/"Supremo pronto" (o caso em que a coordenação passa à frente da promessa). Em cada turno
     * o VM marca o resultado como "mudou de plano" exatamente quando o core diz `announcementKept == false`, e a faixa ganha a nota.
     */
    @Test fun brokenAnnouncementMarksTheTurnAndKeptDoesNot() {
        var kept = 0
        var broken = 0
        for (seed in 100L..129L) {
            val vm = vm(folders.newFolder("flow$seed"))
            vm.setBotAnnouncesFirst(true)
            vm.openJourneySetup()
            vm.startSetupJourney(GameMode.SOLO_BOT, HeroId.RHEN, seed)
            vm.selectNarrativeOptionInSoloOrConfirm("opt_j1_vila")
            vm.confirmJourneyDeck(emptyMap(), CardAbilityId.PONTE_FLAMEJANTE)
            for (turn in 1..4) {
                vm.syncSoloBotAnnouncement()
                val c0 = vm.combat()
                if (c0.phase != CombatPhase.PLANNING) break
                offeredPings(c0).filter { it == PingType.BRIDGE || it == PingType.ULTIMATE_READY }.forEach { vm.togglePing(it) }
                val c = vm.combat()
                val updated = c.updatePlan(HeroId.RHEN) { it.withOfferedPings(c).copy(isConfirmed = true) }
                val outcome = BotPolicies.planWithTrace(BotPolicyId.UTILITY_10, updated, HeroId.ILSA, updated.publicPartnerStateFor(HeroId.ILSA))
                vm.confirmActiveHeroPlan()
                val result = vm.uiState.value.activeTurnResolutionModal!!
                assertEquals("plan.pings continua com o anúncio inteiro", c.planFor(HeroId.ILSA).pings, result.presentationStartState!!.planIlsa.pings)
                if (outcome.announcementKept == false) {
                    broken++
                    assertTrue(outcome.announcement!!.broken.isNotEmpty())
                    assertEquals(result.resultId, vm.uiState.value.botChangedPlanResultId)
                    assertTrue(turnSummaryStripPt(result, botChangedPlanPt("Ilsa", kept = false))!!.endsWith("Ilsa mudou de plano"))
                } else {
                    kept++
                    assertNotEquals(result.resultId, vm.uiState.value.botChangedPlanResultId)
                }
                closeTurn(vm)
            }
            if (kept > 0 && broken > 0) break
        }
        assertTrue("houve turno cumprido", kept > 0)
        assertTrue("houve turno descumprido", broken > 0)
    }

    @Test fun ponteHintAgreesWithTheBotsChipAndPanelSaysPretende() {
        assertEquals("Ilsa pretende enviar uma Ponte para você.", coopHintPt(PingType.BRIDGE, listOf(PingType.BRIDGE), "Ilsa"))
        assertEquals(PingType.BRIDGE.coopHint, coopHintPt(PingType.BRIDGE, listOf(PingType.ATTACK), "Ilsa"))
        assertEquals(PingType.ATTACK.coopHint, coopHintPt(PingType.ATTACK, listOf(PingType.BRIDGE), "Ilsa"))
        val vm = vm(folders.newFolder("panel")).villageFight()
        val withSignals = vm.combat().updatePlan(HeroId.ILSA) { it.copy(pings = listOf(PingType.FREEZE, PingType.BRIDGE)) }
        assertEquals(listOf("Ilsa pretende: Congelar", "Ilsa pretende: Ponte → você"),
            botAnnouncementLinesPt(withSignals.publicPartnerStateFor(HeroId.RHEN)))
    }

    // ---- MOB-2: release

    @Test fun releaseHasNoKey() {
        val dir = folders.newFolder("release")
        SaveRepository(dir).savePreferencesAtomic(AppPreferencesSnapshot(botAnnouncesFirst = true))
        val vm = vm(dir, debug = false)
        assertFalse("release ignora o arquivo", vm.uiState.value.botAnnouncesFirst)
        vm.setBotAnnouncesFirst(true)
        assertFalse("release não liga", vm.uiState.value.botAnnouncesFirst)
        vm.villageFight()
        vm.syncSoloBotAnnouncement()
        assertTrue(vm.combat().planFor(HeroId.ILSA).pings.isEmpty())
        val config = RulesetCatalogue.configFor(vm.combat())
        val expected = expectedBotPlan(vm.combat(), BotPolicies.soloDefaultFor(config))
        vm.confirmActiveHeroPlan()
        assertEquals(expected, vm.uiState.value.activeTurnResolutionModal!!.presentationStartState!!.planIlsa)

        // A opção só existe dentro do bloco de debug da tela Mais.
        val more = listOf(File("src/main/kotlin/br/com/ressonancia/prototype/ui/HomeAndAdventureScreens.kt"),
            File("app/src/main/kotlin/br/com/ressonancia/prototype/ui/HomeAndAdventureScreens.kt")).first { it.isFile }.readText()
        val debugBlock = more.substringAfter("Text(\"Para sessões de teste\"").substringBefore("more-seed")
        val header = more.indexOf("Text(\"Para sessões de teste\"")
        val debugIf = more.lastIndexOf("if (showDebugTools) {", header)
        assertTrue("o cabeçalho de teste fica dentro de if (showDebugTools)", debugIf in 0 until header &&
            more.substring(debugIf, header).count { it == '}' } == 0)
        assertTrue(debugBlock.contains("PlaytestRules.BOT_ANNOUNCE_TOGGLE_LABEL"))
        assertEquals(1, Regex("BOT_ANNOUNCE_TOGGLE_LABEL").findAll(more).count())
        assertEquals("Bot avisa antes (bridge-10, teste)", PlaytestRules.BOT_ANNOUNCE_TOGGLE_LABEL)
    }
}

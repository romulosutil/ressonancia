package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.chronicle.ChronicleCatalogue
import br.com.ressonancia.core.chronicle.ChronicleRules
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.Achievement
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.VictoryRewardKind
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CombatPhase
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.model.JourneyRewardEvent
import br.com.ressonancia.core.remote.RemoteAdventureInfo
import br.com.ressonancia.core.remote.RemoteJourneyView
import br.com.ressonancia.core.remote.RemoteProtocol
import br.com.ressonancia.core.remote.RemoteRoomView
import br.com.ressonancia.prototype.economy.DiscoveryView
import br.com.ressonancia.prototype.economy.ProfileEconomy
import br.com.ressonancia.prototype.economy.ShopPricing
import br.com.ressonancia.prototype.economy.ShopStatus
import br.com.ressonancia.prototype.persistence.CollectionLoad
import br.com.ressonancia.prototype.persistence.CollectionProfile
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.LedgerOrigin
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.remote.RemoteJourney
import br.com.ressonancia.prototype.ui.CHRONICLE_UNDECIDED_PT
import br.com.ressonancia.prototype.ui.CollectionNoticesPt
import br.com.ressonancia.prototype.ui.DISCOVERY_RULE_PT
import br.com.ressonancia.prototype.ui.EARN_DIAMONDS_PT
import br.com.ressonancia.prototype.ui.JourneyEndRewardTexts
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import br.com.ressonancia.prototype.ui.VictoryRewardTexts
import br.com.ressonancia.prototype.ui.canRewriteChronicle
import br.com.ressonancia.prototype.ui.chronicleEntriesPt
import br.com.ressonancia.prototype.ui.collectionNoticeFor
import br.com.ressonancia.prototype.ui.diamondsPt
import br.com.ressonancia.prototype.ui.journeyEndRewardTextsPt
import br.com.ressonancia.prototype.ui.BONUS_ALREADY_DISCOVERED_PT
import br.com.ressonancia.prototype.ui.FIGHT_ALREADY_DISCOVERED_PT
import br.com.ressonancia.prototype.ui.optionConsequencePt
import br.com.ressonancia.prototype.ui.optionDiscoveryHintPt
import br.com.ressonancia.prototype.ui.remoteRewardRetryKey
import br.com.ressonancia.prototype.ui.victoryRewardTextsPt
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.security.MessageDigest

/**
 * 0.6.0 stage 3 in the app: what the screens promise is what the profile gets (one discovery pays once per profile, whatever the
 * journey), and the Crônica is written only from confirmed, saved steps of LOCAL journeys, in the collection file, idempotently.
 * Every amount comes from [AchievementCatalogue]; no number is typed here.
 */
class DiscoveryAndChronicleViewModelTest {
    @get:Rule val folders = TemporaryFolder()

    private fun vm(dir: File, repo: CollectionRepository = CollectionRepository(dir)) = RessonanciaViewModel(SaveRepository(dir), repo)

    private fun RessonanciaViewModel.journey() = uiState.value.adventure!!.journey!!

    /** The catalogue's achievement for an engine key of the first world ("vila", "bonus_caravana", "complete"...). */
    private fun ach(engineKey: String): Achievement = AchievementCatalogue.presente.first { it.engineKey == engineKey }

    private fun sha256(f: File) = MessageDigest.getInstance("SHA-256").digest(f.readBytes()).joinToString("") { "%02x".format(it) }

    private val routeA = mapOf(0 to "opt_j1_vila", 1 to "opt_j2_caravana", 2 to "opt_j3_mercador", 3 to "opt_j4_sentinela", 4 to "opt_j5_kael")
    private val routeB = mapOf(0 to "opt_j1_rastros", 1 to "opt_j2_caravana", 2 to "opt_j3_mercador", 3 to "opt_j4_ravinas", 4 to "opt_j5_kael")

    /** Plays the active fight with the bot for the human hero too, until the end state (victory or defeat). */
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

    /** One fight seen in the victory dialog: before the victory is confirmed, and the same dialog state read after the payment. */
    private data class Victory(val fightKey: String, val bonusKey: String?, val before: VictoryRewardTexts, val after: VictoryRewardTexts)

    private data class Played(val victories: Map<Int, Victory>, val end: JourneyEndRewardTexts, val adventure: AdventureState, val noticesSeen: List<String>)

    /** A whole solo journey by [route] (no purchase at the merchant), recording what the victory dialogs and the end screen say. */
    private fun playJourney(vm: RessonanciaViewModel, seed: Long, route: Map<Int, String>, hero: HeroId = HeroId.RHEN): Played {
        vm.startNewJourney(GameMode.SOLO_BOT, hero, seed)
        val victories = mutableMapOf<Int, Victory>()
        val notices = mutableListOf<String>()
        var guard = 0
        while (vm.journey().phase != JourneyPhase.FINISHED && guard++ < 500) {
            val adv = vm.uiState.value.adventure!!
            val j = adv.journey!!
            vm.uiState.value.journeyNotice?.let(notices::add)
            if (adv.activeCombat != null) {
                playCombatToEnd(vm, hero)
                val ended = vm.uiState.value.adventure!!
                if (ended.activeCombat!!.phase == CombatPhase.VICTORY) {
                    val option = JourneyDirector.currentOption(ended)!!
                    val bonus = option.consequences.filterIsInstance<br.com.ressonancia.core.content.JourneyConsequence.BonusReward>()
                        .firstOrNull()?.let { AchievementCatalogue.BONUS_PREFIX + it.rewardKey }
                    val before = victoryRewardTextsPt(ended, vm.uiState.value.collection, vm.uiState.value.diamondLedger)!!
                    vm.confirmVictoryAndContinueAdventure()
                    val after = victoryRewardTextsPt(ended, vm.uiState.value.collection, vm.uiState.value.diamondLedger)!!
                    victories[j.actIndex] = Victory(option.combat!!.combatKey, bonus, before, after)
                } else vm.retryCurrentFightWithFullHp()
                continue
            }
            when (j.phase) {
                JourneyPhase.SCENE -> vm.selectNarrativeOptionInSoloOrConfirm(route.getValue(j.actIndex))
                JourneyPhase.LOAN_PICK -> vm.selectNarrativeOptionInSoloOrConfirm(JourneyDirector.LOAN_PREFIX + j.pendingLoanCandidates.first().code)
                JourneyPhase.MERCHANT -> vm.finishJourneyMerchant()
                JourneyPhase.DECK -> vm.confirmJourneyDeck(HeroId.entries.associateWith { JourneyDirector.effectiveDeck(adv, it) })
                JourneyPhase.PERK_PICK -> vm.selectNarrativeOptionInSoloOrConfirm(JourneyDirector.PERK_PREFIX + j.pendingPerkOffer.first().code)
                else -> fail("etapa inesperada ${j.phase}")
            }
        }
        assertEquals(JourneyPhase.FINISHED, vm.journey().phase)
        vm.uiState.value.journeyNotice?.let(notices::add)
        val adv = vm.uiState.value.adventure!!
        return Played(victories, journeyEndRewardTextsPt(adv, vm.uiState.value.collection, vm.uiState.value.diamondLedger), adv, notices)
    }

    private fun gameLines(vm: RessonanciaViewModel) = vm.uiState.value.diamondLedger.filter { it.origin == LedgerOrigin.GAME }
    private fun achievementLinesTotal(vm: RessonanciaViewModel) = vm.uiState.value.diamondLedger.filter { it.origin == LedgerOrigin.ACHIEVEMENT }.sumOf { it.amount }

    // --- Payment promised on screen = payment made ----------------------------------------------------------------------------

    @Test fun `a repeated route says already discovered and pays nothing, a new route pays only what is new, the ending pays once`() {
        val dir = folders.newFolder("routes")
        val vm = vm(dir)
        val known = "Já descoberto, sem Diamantes"

        // 1st journey, route A: every fight and the caravana bonus are new, with the catalogue's amounts; after the confirmation the
        // same dialog says "recebidos".
        val first = playJourney(vm, 11L, routeA)
        assertEquals(routeA.size - 1, first.victories.size) // the merchant act has no fight
        for ((_, v) in first.victories) {
            val amount = ach(v.fightKey).amount
            assertEquals("Recompensa: +${diamondsPt(amount)} (descoberta nova)", v.before.headline)
            assertEquals("Recompensa: +${diamondsPt(amount)} recebidos (descoberta nova)", v.after.headline)
            assertTrue(v.before.detail.endsWith(DISCOVERY_RULE_PT))
            if (v.bonusKey != null) {
                assertEquals("Bônus do ato: +${diamondsPt(ach(v.bonusKey).amount)} (descoberta nova), ao concluir o ato.", v.before.bonus)
                assertEquals("Bônus do ato: +${diamondsPt(ach(v.bonusKey).amount)} recebidos (descoberta nova).", v.after.bonus)
            } else assertNull(v.before.bonus)
        }
        val routeAValue = listOf("vila", "caravana", "bonus_caravana", "sentinela", "kael", AchievementCatalogue.COMPLETE_SEGMENT).sumOf { ach(it).amount }
        assertEquals(routeAValue, gameLines(vm).sumOf { it.amount })
        assertEquals("+${diamondsPt(routeAValue)} nesta jornada · saldo ${diamondsPt(vm.uiState.value.diamonds)}", first.end.headline)
        assertNull(first.end.known)
        assertEquals("Final da jornada: +${diamondsPt(ach(AchievementCatalogue.COMPLETE_SEGMENT).amount)} recebidos (descoberta nova)", first.end.ending)
        assertTrue(first.noticesSeen.any { it.contains("◆ por descoberta nova") })

        // On the next journey's first scene, the option already discovered says it does not pay again; the other one says nothing
        // more than its catalogue amount.
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, 12L)
        val scene = vm.uiState.value.adventure!!
        val sceneOptions = AdventureEngine.currentValidatedScene(scene).options.associateBy { it.optionId }
        val vila = sceneOptions.getValue("opt_j1_vila")
        val rastros = sceneOptions.getValue("opt_j1_rastros")
        assertEquals(vila.mechanicalConsequencePt.replace(JourneyDirector.fightRewardPt(VictoryRewardKind.COMMON), FIGHT_ALREADY_DISCOVERED_PT),
            optionConsequencePt(scene, vila, vm.uiState.value.collection))
        assertEquals(rastros.mechanicalConsequencePt, optionConsequencePt(scene, rastros, vm.uiState.value.collection))

        // 2nd journey, the same route A: nothing is new. The dialogs say so before and after, the GAME lines do not change and the
        // balance only moves by a one-off feat (if one happened now for the first time).
        val balance = vm.uiState.value.diamonds
        val lines = gameLines(vm)
        val feats = achievementLinesTotal(vm)
        val second = playJourney(vm, 22L, routeA)
        for ((_, v) in second.victories) {
            assertEquals(known, v.before.headline)
            assertEquals(known, v.after.headline)
            assertEquals(DISCOVERY_RULE_PT, v.before.detail)
            if (v.bonusKey != null) assertEquals("Bônus do ato: já descoberto, sem Diamantes.", v.before.bonus)
        }
        assertEquals(lines, gameLines(vm))
        assertEquals(balance + (achievementLinesTotal(vm) - feats), vm.uiState.value.diamonds)
        assertEquals("+${diamondsPt(0)} nesta jornada · saldo ${diamondsPt(vm.uiState.value.diamonds)}", second.end.headline)
        assertEquals("5 caminhos já descobertos, sem Diamantes", second.end.known)
        assertEquals("Final da jornada: já descoberto, sem Diamantes", second.end.ending)
        assertTrue(second.noticesSeen.none { it.contains("por descoberta nova") })

        // 3rd journey, route B: rastros and ravinas are new (the catalogue's amounts); caravana, its bonus, Kael and the ending are not.
        val third = playJourney(vm, 33L, routeB)
        val newOnes = listOf("rastros", "ravinas")
        for ((_, v) in third.victories) {
            if (v.fightKey in newOnes) assertEquals("Recompensa: +${diamondsPt(ach(v.fightKey).amount)} (descoberta nova)", v.before.headline)
            else assertEquals(known, v.before.headline)
        }
        val newValue = newOnes.sumOf { ach(it).amount }
        assertEquals(lines.size + newOnes.size, gameLines(vm).size)
        assertEquals(routeAValue + newValue, gameLines(vm).sumOf { it.amount })
        assertEquals("+${diamondsPt(newValue)} nesta jornada · saldo ${diamondsPt(vm.uiState.value.diamonds)}", third.end.headline)
        assertEquals("3 caminhos já descobertos, sem Diamantes", third.end.known)
        assertEquals("Final da jornada: já descoberto, sem Diamantes", third.end.ending)
        // The ending was paid once, by the first journey, in the whole profile.
        assertEquals(1, gameLines(vm).count { it.entryId == ach(AchievementCatalogue.COMPLETE_SEGMENT).key })

        // The Crônica followed the choices: the last journey's outcomes win, and each journey froze the one it started with.
        assertEquals(
            mapOf(
                ChronicleCatalogue.CARAVANA to ChronicleCatalogue.CARAVANA_SALVA,
                ChronicleCatalogue.SENTINELA to ChronicleCatalogue.SENTINELA_CONTORNADA,
                ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_RASTROS
            ),
            vm.uiState.value.chronicle.outcomes
        )
        val afterFirst = mapOf(
            ChronicleCatalogue.CARAVANA to ChronicleCatalogue.CARAVANA_SALVA,
            ChronicleCatalogue.SENTINELA to ChronicleCatalogue.SENTINELA_VENCIDA,
            ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_PROTEGIDA
        )
        assertTrue(first.adventure.journey!!.chronicleSnapshot.outcomes.isEmpty())
        assertEquals(afterFirst, second.adventure.journey!!.chronicleSnapshot.outcomes)
        assertEquals(afterFirst, third.adventure.journey!!.chronicleSnapshot.outcomes)
    }

    @Test fun `screen texts promise discoveries, never a paid completed journey, and use no jargon`() {
        val texts = listOf(EARN_DIAMONDS_PT, DISCOVERY_RULE_PT, CollectionNoticesPt.RESTORED_FROM_V1, CollectionNoticesPt.RESTORED_FROM_V1_NOT_SAVED,
            CollectionNoticesPt.RESTORED_FROM_RESERVE, CollectionNoticesPt.RESTORED_FROM_RESERVE_NOT_SAVED, FIGHT_ALREADY_DISCOVERED_PT,
            BONUS_ALREADY_DISCOVERED_PT, CHRONICLE_UNDECIDED_PT) + chronicleEntriesPt(Chronicle()).flatMap { listOf(it.label, it.outcome) } +
            ChronicleCatalogue.presentePivots.flatMap { it.outcomeLabelsPt.values }
        for (t in texts) for (bad in listOf("ach:", "chave", "ledger", "pivô", "jornada concluída", "+20"))
            assertFalse("\"$t\" contém \"$bad\"", t.lowercase().contains(bad))
        assertTrue(EARN_DIAMONDS_PT.contains("uma vez por perfil"))
        // An unreadable v2 collection recovered from the file of before the update says Diamantes earned since may be lost.
        assertEquals(CollectionNoticesPt.RESTORED_FROM_V1,
            collectionNoticeFor(CollectionLoad.RestoredFromBackup(CollectionProfile(), File("x.corrupt"), fromLegacyV1 = true, v2Lost = true)))
        assertEquals(CollectionNoticesPt.RESTORED_FROM_V1_NOT_SAVED,
            collectionNoticeFor(CollectionLoad.RestoredFromBackup(CollectionProfile(), null, fromLegacyV1 = true, v2Lost = true)))
        // Sem v2 perdido (só o v1 ilegível, com a cópia de reserva boa): nunca "cópia anterior à atualização".
        assertEquals(CollectionNoticesPt.RESTORED_FROM_RESERVE,
            collectionNoticeFor(CollectionLoad.RestoredFromBackup(CollectionProfile(), File("v1.json"), fromLegacyV1 = true)))
        assertEquals(CollectionNoticesPt.RESTORED_FROM_RESERVE_NOT_SAVED,
            collectionNoticeFor(CollectionLoad.RestoredFromBackup(CollectionProfile(), null, fromLegacyV1 = true)))
        assertEquals(CollectionNoticesPt.RESTORED_FROM_BACKUP, collectionNoticeFor(CollectionLoad.RestoredFromBackup(CollectionProfile(), File("x.corrupt"))))
    }

    @Test fun `the option preview never promises Diamantes this profile already discovered`() {
        val vm = vm(folders.newFolder("preview"))
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, 31L)
        val start = vm.uiState.value.adventure!!
        val acts = JourneyCatalogue.definition(start.journey!!.definitionId).acts.indices
        fun atAct(i: Int) = start.copy(journey = start.journey!!.copy(actIndex = i, level = i + 1, phase = JourneyPhase.SCENE))
        val everything = PlayerCollection(redeemedAchievementKeys = AchievementCatalogue.presente.map { it.key }.toSet())
        var fights = 0
        for (i in acts) {
            val adventure = atAct(i)
            for (option in AdventureEngine.currentValidatedScene(adventure).options) {
                val fight = JourneyDirector.visibleOptions(adventure).first { it.optionId == option.optionId }.combat
                // Perfil sem descobertas: o texto do motor como está, com o valor do catálogo.
                assertEquals(option.mechanicalConsequencePt, optionConsequencePt(adventure, option, PlayerCollection()))
                assertEquals(option.mechanicalConsequencePt, optionConsequencePt(adventure, option, null))
                val known = optionConsequencePt(adventure, option, everything)
                if (fight == null) {
                    assertEquals(option.mechanicalConsequencePt, known)
                    continue
                }
                fights++
                // Tudo descoberto: uma frase só, sem número de Diamantes, no lugar da promessa da luta (e do bônus do ato).
                assertTrue(option.mechanicalConsequencePt, option.mechanicalConsequencePt.contains(JourneyDirector.fightRewardPt(fight.reward)))
                assertFalse(known, known.contains("Diamantes pela vitória"))
                assertFalse(known, known.contains("Diamantes extras"))
                assertEquals(known, 1, Regex(Regex.escape(" · $FIGHT_ALREADY_DISCOVERED_PT")).findAll(known).count())
                assertTrue(known, known.contains("Encontro contra "))
                assertNull(optionDiscoveryHintPt(adventure.copy(journey = adventure.journey!!.copy(phase = JourneyPhase.DECK)), option.optionId, everything))
            }
        }
        assertTrue(fights >= 5)

        // Caravana (ato 2): luta e bônus do ato são descobertas separadas; só a já descoberta perde o número.
        val act2 = atAct(1)
        val caravana = AdventureEngine.currentValidatedScene(act2).options.first { it.optionId == "opt_j2_caravana" }
        val fightOnly = PlayerCollection(redeemedAchievementKeys = setOf(ach("caravana").key))
        val bonusOnly = PlayerCollection(redeemedAchievementKeys = setOf(ach("bonus_caravana").key))
        val fightReward = JourneyDirector.fightRewardPt(VictoryRewardKind.COMMON)
        val bonusReward = JourneyDirector.bonusRewardPt(VictoryRewardKind.CARAVAN)
        assertTrue(caravana.mechanicalConsequencePt.contains(fightReward) && caravana.mechanicalConsequencePt.contains(bonusReward))
        assertEquals(caravana.mechanicalConsequencePt.replace(fightReward, FIGHT_ALREADY_DISCOVERED_PT), optionConsequencePt(act2, caravana, fightOnly))
        assertEquals(caravana.mechanicalConsequencePt.replace(bonusReward, BONUS_ALREADY_DISCOVERED_PT), optionConsequencePt(act2, caravana, bonusOnly))
        assertTrue(optionConsequencePt(act2, caravana, everything).contains(" · $FIGHT_ALREADY_DISCOVERED_PT · "))
    }

    @Test fun `a v2 file that cannot be read is recovered from the v1 file with the honest notice`() {
        val dir = folders.newFolder("from_v1")
        File(dir, CollectionRepository.LEGACY_V1_FILE_NAME).writeText("""{"schemaVersion":1,"collection":{"diamonds":30},"ledger":[]}""")
        File(dir, CollectionRepository.FILE_NAME).writeText("nao e json")
        // Um v2 existia e se perdeu: só aqui a mensagem fala da cópia anterior à atualização.
        assertTrue((loadCopyOf(dir, "from_v1_load") as CollectionLoad.RestoredFromBackup).v2Lost)
        val vm = vm(dir)
        assertEquals(30, vm.uiState.value.diamonds)
        assertEquals(CollectionNoticesPt.RESTORED_FROM_V1, vm.uiState.value.collectionNotice)
    }

    /** O `load()` de uma cópia dos arquivos de [from] (v2, v1 e as cópias) numa pasta nova [name]: olha a origem sem mexer em [from]. */
    private fun loadCopyOf(from: File, name: String): CollectionLoad {
        val to = folders.newFolder(name)
        from.listFiles().orEmpty().filter { it.isFile }.forEach { it.copyTo(File(to, it.name)) }
        return CollectionRepository(to).load()
    }

    @Test fun `with no v2 ever written, an unreadable v1 restored from its reserve copy never says the update lost anything`() {
        val dir = folders.newFolder("no_v2_bad_v1")
        File(dir, CollectionRepository.LEGACY_V1_FILE_NAME).writeText("v1 estragado")
        File(dir, CollectionRepository.LEGACY_V1_FILE_NAME + ".bak").writeText("""{"schemaVersion":1,"collection":{"diamonds":30},"ledger":[]}""")
        assertTrue((loadCopyOf(dir, "no_v2_load") as CollectionLoad.RestoredFromBackup).let { it.fromLegacyV1 && !it.v2Lost })
        val vm = vm(dir)
        assertEquals(30, vm.uiState.value.diamonds)
        assertEquals(CollectionNoticesPt.RESTORED_FROM_RESERVE, vm.uiState.value.collectionNotice)
        assertFalse(vm.uiState.value.collectionNotice!!.contains("atualização"))
        // O v1 ilegível fica como estava: ele é a cópia dos bytes ruins.
        assertEquals("v1 estragado", File(dir, CollectionRepository.LEGACY_V1_FILE_NAME).readText())

        // O v1 que nem pôde ser lido (falha de leitura, não conteúdo ruim): mesma origem, sessão sem gravação.
        val ioDir = folders.newFolder("no_v2_v1_io")
        File(ioDir, CollectionRepository.LEGACY_V1_FILE_NAME).writeText("""{"schemaVersion":1,"collection":{"diamonds":99},"ledger":[]}""")
        File(ioDir, CollectionRepository.LEGACY_V1_FILE_NAME + ".bak").writeText("""{"schemaVersion":1,"collection":{"diamonds":30},"ledger":[]}""")
        val repo = CollectionRepository(ioDir, readFailureInjector = { f ->
            if (f.name == CollectionRepository.LEGACY_V1_FILE_NAME) IOException("leitura falhou") else null
        })
        val ioVm = vm(ioDir, repo)
        assertEquals(30, ioVm.uiState.value.diamonds)
        assertEquals(CollectionNoticesPt.RESTORED_FROM_RESERVE_NOT_SAVED, ioVm.uiState.value.collectionNotice)
        assertFalse(File(ioDir, CollectionRepository.FILE_NAME).exists())
    }

    // --- Crônica -----------------------------------------------------------------------------------------------------------------

    @Test fun `the chronicle is written only after the choice is confirmed and saved, in the collection file, and resuming writes nothing`() {
        val dir = folders.newFolder("confirmed")
        val vm = vm(dir)
        vm.startNewJourney(GameMode.LOCAL_DUO, HeroId.RHEN, 5L)
        assertTrue(vm.uiState.value.chronicle.isEmpty)
        assertTrue(vm.journey().chronicleSnapshot.outcomes.isEmpty())
        // The first vote is not a decision: nothing is written.
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j1_vila")
        assertTrue(vm.uiState.value.adventure!!.duoVoteState.awaitingPassDeviceForVote)
        assertTrue(vm.uiState.value.chronicle.isEmpty)
        assertTrue(CollectionRepository(dir).load().profile.chronicle.isEmpty)
        // The second vote confirms the leader's option (vila): written, saved, in the same v2 file as the collection.
        vm.unlockDuoNarrativeVotePassScreen()
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j1_rastros")
        assertEquals(JourneyPhase.DECK, vm.journey().phase)
        val expected = mapOf(ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_PROTEGIDA)
        assertEquals(expected, vm.uiState.value.chronicle.outcomes)
        val file = File(dir, CollectionRepository.FILE_NAME)
        val onDisk = CollectionRepository(dir).load()
        assertTrue(onDisk is CollectionLoad.Loaded)
        assertEquals(CollectionProfile.CURRENT_SCHEMA_VERSION, onDisk.profile.schemaVersion)
        assertEquals(expected, onDisk.profile.chronicle.outcomes)
        assertTrue(dir.listFiles().orEmpty().map { it.name }.filter { "collection" in it }.all { it.startsWith(CollectionRepository.FILE_NAME) })
        // The journey's own snapshot never changes: it froze the empty Crônica it started with.
        assertTrue(vm.journey().chronicleSnapshot.outcomes.isEmpty())

        // Resuming (a new ViewModel on the same files) and reloading re-read the same choices: nothing is written again.
        val hash = sha256(file)
        val resumed = vm(dir)
        assertEquals(expected, resumed.uiState.value.chronicle.outcomes)
        resumed.reloadFromDisk()
        assertEquals(hash, sha256(file))
        assertEquals(expected, CollectionRepository(dir).load().profile.chronicle.outcomes)
    }

    @Test fun `a failed write of the chronicle does not stop the journey and the next saved step writes it`() {
        val dir = folders.newFolder("failed")
        val repo = CollectionRepository(dir)
        val vm = vm(dir, repo)
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, 9L)
        repo.writeFailureInjector = { IOException("falha simulada") }
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j1_vila")
        assertEquals(JourneyPhase.DECK, vm.journey().phase)
        assertTrue(vm.uiState.value.chronicle.isEmpty)
        repo.writeFailureInjector = null
        vm.confirmJourneyDeck(HeroId.entries.associateWith { JourneyDirector.effectiveDeck(vm.uiState.value.adventure!!, it) })
        assertEquals(mapOf(ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_PROTEGIDA), vm.uiState.value.chronicle.outcomes)
        assertEquals(vm.uiState.value.chronicle, CollectionRepository(dir).load().profile.chronicle)
    }

    @Test fun `a journey freezes the profile's chronicle, another choice rewrites it, and a change of the profile mid-journey does not reach it`() {
        val dir = folders.newFolder("frozen")
        val vm = vm(dir)
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, 1L)
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j1_vila")
        val protegida = mapOf(ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_PROTEGIDA)
        assertEquals(protegida, vm.uiState.value.chronicle.outcomes)

        // A new journey freezes what the profile holds now (outcomes only).
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, 2L)
        val frozen = vm.journey().chronicleSnapshot
        assertEquals(Chronicle(outcomes = protegida), frozen)
        // It picks differently: the profile's result is rewritten, the journey's snapshot is not.
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j1_rastros")
        assertEquals(mapOf(ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_RASTROS), vm.uiState.value.chronicle.outcomes)
        assertEquals(frozen, vm.journey().chronicleSnapshot)

        // The profile's Crônica changes from outside in the middle of the journey (rewritten): the journey keeps its snapshot, and
        // resuming it does not bring its old outcome back.
        assertTrue(vm.rewriteChronicle())
        assertTrue(vm.uiState.value.chronicle.outcomes.isEmpty())
        assertEquals(frozen, vm.journey().chronicleSnapshot)
        val resumed = vm(dir)
        assertEquals(frozen, resumed.journey().chronicleSnapshot)
        assertTrue(resumed.uiState.value.chronicle.outcomes.isEmpty())
        assertTrue(CollectionRepository(dir).load().profile.chronicle.outcomes.isEmpty())
    }

    @Test fun `rewriting the chronicle keeps Diamantes, redeemed discoveries, cards and ledger, and is refused while read-only`() {
        val dir = folders.newFolder("rewrite")
        val vm = vm(dir)
        val events = listOf(
            JourneyRewardEvent("journey:adv_x:1:act1:vila", VictoryRewardKind.COMMON),
            JourneyRewardEvent("journey:adv_x:1:act2:caravana", VictoryRewardKind.COMMON),
            JourneyRewardEvent("journey:adv_x:1:act2:bonus_caravana", VictoryRewardKind.CARAVAN)
        )
        assertTrue(vm.applyRewardEvents(events).granted > 0)
        assertEquals(ShopStatus.PURCHASED, vm.purchaseCard(CardAbilityId.CORTE_SOLAR, "compra").status)
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, 3L)
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j1_vila")
        assertTrue(canRewriteChronicle(vm.uiState.value.chronicle, readOnly = false))
        val before = CollectionRepository(dir).load().profile

        assertTrue(vm.rewriteChronicle())
        val after = CollectionRepository(dir).load().profile
        assertEquals(before.collection, after.collection)
        assertEquals(before.ledger, after.ledger)
        assertTrue(after.chronicle.outcomes.isEmpty())
        assertEquals(before.chronicle.writes, after.chronicle.writes)
        assertEquals(after.chronicle, vm.uiState.value.chronicle)
        assertTrue(chronicleEntriesPt(after.chronicle).all { it.outcome == CHRONICLE_UNDECIDED_PT && !it.decided })
        // Nothing left to rewrite: the button is off and a second call writes nothing.
        assertFalse(canRewriteChronicle(after.chronicle, readOnly = false))
        val hash = sha256(File(dir, CollectionRepository.FILE_NAME))
        assertTrue(vm.rewriteChronicle())
        assertEquals(hash, sha256(File(dir, CollectionRepository.FILE_NAME)))

        // A collection written by a newer app is read-only: the Crônica is shown but cannot be rewritten, and no file changes.
        val newerDir = folders.newFolder("rewrite_newer")
        val newer = File(newerDir, CollectionRepository.FILE_NAME)
        newer.writeText("""{"schemaVersion":99,"collection":{"diamonds":10},"ledger":[],"chronicle":{"outcomes":{"vila.destino":"RASTROS"},"writes":["a:vila.destino"]}}""")
        val bytes = newer.readBytes()
        val repo = CollectionRepository(newerDir)
        val economy = ProfileEconomy(repo, repo.load().profile)
        assertEquals("RASTROS", economy.profile.chronicle.outcomes[ChronicleCatalogue.VILA_DESTINO])
        assertFalse(canRewriteChronicle(economy.profile.chronicle, readOnly = economy.isReadOnly))
        assertFalse(economy.rewriteChronicle())
        assertFalse(economy.recordChronicle(listOf(br.com.ressonancia.core.chronicle.PivotWrite("b", ChronicleCatalogue.CARAVANA, ChronicleCatalogue.CARAVANA_SALVA))))
        assertEquals("RASTROS", economy.profile.chronicle.outcomes[ChronicleCatalogue.VILA_DESTINO])
        assertTrue(newer.readBytes().contentEquals(bytes))
    }

    // --- Engine-driven journeys (no ViewModel) --------------------------------------------------------------------------------------

    /** A journey driven by the engine up to the won fight of act 1 by [option]: VICTORY on screen, not confirmed yet. */
    private fun wonAct1Fight(adventureId: String, option: String): AdventureState {
        var adv = AdventureEngine.createNewJourney(adventureId, "s", 77L, GameMode.SOLO_BOT)
        adv = AdventureEngine.commitChoice(adv, option, "c1")
        assertEquals(JourneyPhase.DECK, adv.journey!!.phase)
        adv = JourneyDirector.confirmDeck(adv, "d1")
        assertEquals(JourneyPhase.COMBAT, adv.journey!!.phase)
        return adv.copy(activeCombat = adv.activeCombat!!.copy(phase = CombatPhase.VICTORY))
    }

    private fun confirmed(won: AdventureState) = JourneyDirector.confirmVictory(won, "v1", RulesetCatalogue.configFor(won))

    // --- Update in the middle of a journey / end of journey ----------------------------------------------------------------------

    @Test fun `a journey in progress at the update says received for what it paid in v1, and its end counts it`() {
        val won = wonAct1Fight("adv_upd", "opt_j1_vila")
        val after = confirmed(won)
        val vila = after.journey!!.rewardEvents.single()
        val amount = ach("vila").amount
        // The 0.5.x app paid this victory (v1 line `reward:{victoryId}`) before the update; the v1 file is migrated on the next start.
        val dir = folders.newFolder("update_mid_journey")
        File(dir, CollectionRepository.LEGACY_V1_FILE_NAME).writeText(
            """{"schemaVersion":1,"collection":{"diamonds":$amount,"rewardedVictoryIds":["${vila.victoryId}"]},""" +
                """"ledger":[{"entryId":"reward:${vila.victoryId}","origin":"GAME","amount":$amount,"reason":"${vila.kind.name}"}]}"""
        )
        val load = CollectionRepository(dir).load()
        assertTrue(load is CollectionLoad.Migrated)
        val profile = load.profile
        assertEquals(setOf(ach("vila").key), profile.collection.redeemedAchievementKeys.toSet())
        assertTrue(DiscoveryView.paidBy(profile, vila.victoryId))
        assertEquals("reward:${vila.victoryId}", DiscoveryView.paidEntry(profile, vila.victoryId)!!.entryId)

        // The journey that paid it: "recebidos" (not "já descoberto"), and "nesta jornada" includes it.
        assertEquals("Recompensa: +${diamondsPt(amount)} recebidos (descoberta nova)",
            victoryRewardTextsPt(won, profile.collection, profile.ledger)!!.headline)
        val end = journeyEndRewardTextsPt(after, profile.collection, profile.ledger)
        assertEquals("+${diamondsPt(amount)} nesta jornada · saldo ${diamondsPt(amount)}", end.headline)
        assertNull(end.known)
        assertNull(end.pending)

        // Another journey by the same fight: already discovered, the v1 line is not its own.
        val other = wonAct1Fight("adv_other", "opt_j1_vila")
        assertEquals("Já descoberto, sem Diamantes", victoryRewardTextsPt(other, profile.collection, profile.ledger)!!.headline)
        assertFalse(DiscoveryView.paidBy(profile, confirmed(other).journey!!.rewardEvents.single().victoryId))
        assertEquals("1 caminho já descoberto, sem Diamantes", journeyEndRewardTextsPt(confirmed(other), profile.collection, profile.ledger).known)
    }

    @Test fun `the journey end counts only what was credited and tells the discoveries not credited yet apart`() {
        val after = confirmed(wonAct1Fight("adv_pending", "opt_j1_vila"))
        val amount = ach("vila").amount
        // A read-only collection (written by a newer app): the step's payment cannot be written.
        val dir = folders.newFolder("pending")
        File(dir, CollectionRepository.FILE_NAME).writeText("""{"schemaVersion":99,"collection":{"diamonds":10},"ledger":[]}""")
        val repo = CollectionRepository(dir)
        val economy = ProfileEconomy(repo, repo.load().profile)
        assertFalse(economy.applyRewardEvents(JourneyDirector.rewardEvents(after), JourneyCatalogue.world1).saved)
        val texts = journeyEndRewardTextsPt(after, economy.collection, economy.profile.ledger)
        assertEquals("+${diamondsPt(0)} nesta jornada · saldo ${diamondsPt(economy.collection.diamonds)}", texts.headline)
        assertEquals("+${diamondsPt(amount)} ainda não creditados", texts.pending)
        // The same with a profile whose ledger simply lacks the lines (memory only).
        val bare = journeyEndRewardTextsPt(after, PlayerCollection(), emptyList())
        assertEquals("+${diamondsPt(0)} nesta jornada · saldo ${diamondsPt(0)}", bare.headline)
        assertEquals(texts.pending, bare.pending)

        // Once written, the same journey counts it in the headline and nothing is pending.
        val paid = ProfileEconomy(CollectionRepository(folders.newFolder("pending_ok")))
        assertEquals(amount, paid.applyRewardEvents(JourneyDirector.rewardEvents(after), JourneyCatalogue.world1).granted)
        val credited = journeyEndRewardTextsPt(after, paid.collection, paid.profile.ledger)
        assertEquals("+${diamondsPt(amount)} nesta jornada · saldo ${diamondsPt(amount)}", credited.headline)
        assertNull(credited.pending)
    }

    // --- Remote rooms ------------------------------------------------------------------------------------------------------------

    /** The room's view of [adv] as the server sends it (protocol 3) to seat [hero]: what [RemoteJourney.adventureOf] reads. */
    private fun roomViewOf(adv: AdventureState, hero: HeroId = HeroId.RHEN): RemoteRoomView {
        val j = adv.journey!!
        val journey = RemoteJourneyView(j.definitionId, j.actIndex, j.level, j.phase, j.perks, j.pendingPerkOffer, j.pendingLoanCandidates,
            j.loaned, j.decks, j.owned, j.choices, j.currentOptionId, j.kaelChargeDelta, j.restBridgeBonus, j.merchantPending, j.lastLevelUp,
            j.rewardEvents, emptySet(), emptySet())
        return RemoteRoomView("ABCDEFGH", 7, "journey/${j.actIndex}/${j.phase}", hero, true, adv.rulesetVersion, adv.contentVersion,
            protocolVersion = RemoteProtocol.JOURNEY_VERSION, scene = AdventureEngine.currentValidatedScene(adv), narrativeLeader = adv.narrativeLeader,
            adventureInfo = RemoteAdventureInfo(adv.adventureId, adv.rhenHp, adv.rhenMaxHp, adv.ilsaHp, adv.ilsaMaxHp, null, null),
            combatSummaries = adv.combatSummaries, journey = journey)
    }

    /** A room's journey driven by the engine (as the server does) through act 1 by [firstOption], its fight won. */
    private fun roomJourneyPastAct1(adventureId: String, firstOption: String): AdventureState {
        var adv = AdventureEngine.createNewJourney(adventureId, "s", 20261019L, GameMode.LOCAL_DUO)
        var guard = 0
        while (adv.journey!!.actIndex == 0 && guard++ < 20) {
            val j = adv.journey!!
            adv = when (j.phase) {
                JourneyPhase.SCENE -> AdventureEngine.commitChoice(adv, firstOption, "c$guard")
                JourneyPhase.LOAN_PICK, JourneyPhase.PERK_PICK ->
                    AdventureEngine.commitChoice(adv, AdventureEngine.currentValidatedScene(adv).options.first().optionId, "c$guard")
                JourneyPhase.DECK -> JourneyDirector.confirmDeck(adv, "d$guard")
                JourneyPhase.COMBAT -> JourneyDirector.confirmVictory(
                    adv.copy(activeCombat = adv.activeCombat!!.copy(phase = CombatPhase.VICTORY)), "v$guard", RulesetCatalogue.configFor(adv))
                else -> error("etapa inesperada ${j.phase}")
            }
        }
        assertTrue(adv.journey!!.rewardEvents.isNotEmpty())
        return adv
    }

    @Test fun `a remote journey never reads nor writes the local chronicle`() {
        val dir = folders.newFolder("remote")
        val vm = vm(dir)
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, 4L)
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j1_vila")
        val chronicle = vm.uiState.value.chronicle
        assertEquals(mapOf(ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_PROTEGIDA), chronicle.outcomes)
        val file = File(dir, CollectionRepository.FILE_NAME)
        fun chronicleOnDisk() = Json.parseToJsonElement(file.readText()).jsonObject.getValue("chronicle")
        val chronicleBefore = chronicleOnDisk()

        // The room went the other way (rastros) and won its fight. The real remote path: the screens read the room's view through
        // RemoteJourney.adventureOf, and RemoteJourneyHost pays its reward events with applyRemoteJourneyRewards.
        val room = roomViewOf(roomJourneyPastAct1("remote_q", "opt_j1_rastros"))
        val remoteAdventure = RemoteJourney.adventureOf(room)!!
        // The remote journey carries no Crônica, even with a non-empty local one...
        assertEquals(Chronicle(), remoteAdventure.journey!!.chronicleSnapshot)
        // ...although its confirmed choices hold another outcome of the same pivot: writing them would show below.
        assertTrue(ChronicleRules.confirmedPivots(remoteAdventure)
            .any { it.pivotId == ChronicleCatalogue.VILA_DESTINO && it.outcomeId == ChronicleCatalogue.VILA_RASTROS })

        val balance = vm.uiState.value.diamonds
        val journey = room.journey!!
        vm.applyRemoteJourneyRewards(journey.rewardEvents, journey.definitionId)
        // Diamantes are paid to this profile; the Crônica, in memory and in the file, is untouched.
        assertEquals(balance + ach("rastros").amount, vm.uiState.value.diamonds)
        assertEquals(chronicle, vm.uiState.value.chronicle)
        assertEquals(chronicleBefore, chronicleOnDisk())
        assertEquals(chronicle, CollectionRepository(dir).load().profile.chronicle)
        assertTrue(vm.uiState.value.chronicle.writes.none { it.startsWith("remote_q") })
        // Applied again on every poll: nothing new, the file is byte for byte the same.
        val hash = sha256(file)
        repeat(2) { vm.applyRemoteJourneyRewards(journey.rewardEvents, journey.definitionId) }
        assertEquals(hash, sha256(file))
        // Resuming the local journey afterwards brings no remote pivot either.
        vm.reloadFromDisk()
        assertEquals(chronicle, vm.uiState.value.chronicle)
        assertEquals(hash, sha256(file))
    }

    @Test fun `a remote payment whose write failed is retried in the room when the profile changes, with an honest notice`() {
        val dir = folders.newFolder("remote_retry")
        val repo = CollectionRepository(dir)
        val vm = vm(dir, repo)
        val remote = listOf(JourneyRewardEvent("journey:remote_w:act1:rastros", VictoryRewardKind.COMMON))
        repo.writeFailureInjector = { IOException("falha simulada") }
        vm.applyRemoteJourneyRewards(remote, JourneyCatalogue.WORLD1_ID)
        assertEquals(0, vm.uiState.value.diamonds)
        // The room is not saved on this device: no promise of "continuing this journey", the discovery itself still counts.
        val notice = vm.uiState.value.journeyNotice!!
        assertTrue(notice, notice.contains("A descoberta continua valendo"))
        assertTrue(notice, notice.contains("próxima jornada que passar por ela"))
        assertFalse(notice, notice.contains("ao continuar esta jornada"))
        // A failed write changes nothing: the room's effect key stays the same, so a failure never loops.
        val key = remoteRewardRetryKey(vm.uiState.value)
        vm.applyRemoteJourneyRewards(remote, JourneyCatalogue.WORLD1_ID)
        assertEquals(key, remoteRewardRetryKey(vm.uiState.value))
        // The collection writes again (here a one-off feat): the key changes, the room's effect runs again and pays the discovery.
        repo.writeFailureInjector = null
        assertTrue(vm.grantAchievement(ShopPricing.ACHIEVEMENT_FIRST_UNISON).granted > 0)
        assertNotEquals(key, remoteRewardRetryKey(vm.uiState.value))
        val balance = vm.uiState.value.diamonds
        vm.applyRemoteJourneyRewards(remote, JourneyCatalogue.WORLD1_ID)
        assertEquals(balance + ach("rastros").amount, vm.uiState.value.diamonds)
        assertEquals(vm.uiState.value.collection, CollectionRepository(dir).load().profile.collection)
    }

    @Test fun `a local step whose adventure save fails writes no chronicle`() {
        val dir = folders.newFolder("save_failed")
        val saves = SaveRepository(dir)
        val vm = RessonanciaViewModel(saves, CollectionRepository(dir))
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, 6L)
        val file = File(dir, CollectionRepository.FILE_NAME)
        fun collectionHash() = file.takeIf { it.exists() }?.let(::sha256)
        val before = collectionHash()

        saves.writeFailureInjector = { IOException("falha simulada do save da aventura") }
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j1_vila")
        // The step was not saved: the journey did not move, and neither the Crônica in memory nor the collection file changed.
        assertEquals(JourneyPhase.SCENE, vm.journey().phase)
        assertTrue(vm.journey().choices.isEmpty())
        assertTrue(vm.uiState.value.chronicle.isEmpty)
        assertEquals(before, collectionHash())
        // A new start from the files finds no confirmed choice either.
        assertTrue(RessonanciaViewModel(SaveRepository(dir), CollectionRepository(dir)).uiState.value.chronicle.isEmpty)
        assertEquals(before, collectionHash())

        // Once the save works, the same choice is saved, then written.
        saves.writeFailureInjector = null
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j1_vila")
        assertEquals(JourneyPhase.DECK, vm.journey().phase)
        assertEquals(mapOf(ChronicleCatalogue.VILA_DESTINO to ChronicleCatalogue.VILA_PROTEGIDA), vm.uiState.value.chronicle.outcomes)
        assertEquals(vm.uiState.value.chronicle, CollectionRepository(dir).load().profile.chronicle)
    }
}

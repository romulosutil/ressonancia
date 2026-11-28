package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.chronicle.ChronicleRules
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.ActionTarget
import br.com.ressonancia.core.model.ActionVerb
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.model.MoveTarget
import br.com.ressonancia.core.model.PlannedAction
import br.com.ressonancia.prototype.economy.ShopStatus
import br.com.ressonancia.prototype.export.ReportExporter
import br.com.ressonancia.prototype.persistence.CollectionLoad
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.LedgerOrigin
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.ui.AppScreen
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Valida o fluxo completo de serialização que o R8/ProGuard precisa preservar no build `release`:
 * migração de coleção v1→v2 (com Crônica/Códex), início de jornada `5.0-J.4`, turno completo com
 * eventos polimórficos, salvamento/retomada atômica, compra de técnica aprovada na loja e exportação
 * do relatório JSON/Markdown.
 */
class ReleaseSerializationSmokeTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun v1MigrationTurnSaveResumePurchaseAndReportExportWorkEndToEndInReleaseMode() {
        val dir = tempFolder.newFolder("release_smoke")
        val v1Fixture = requireNotNull(
            javaClass.getResourceAsStream("/collection-v1/perfil-jornadas-repetidas.json")
        ) { "fixture perfil-jornadas-repetidas.json ausente" }.use { it.readBytes() }
        File(dir, CollectionRepository.LEGACY_V1_FILE_NAME).writeBytes(v1Fixture)

        // 1. Primeira carga migra v1 -> v2 preservando saldo (200 ◆), compras e descobertas.
        val colRepo1 = CollectionRepository(dir)
        val migrationOutcome = colRepo1.load()
        assertTrue("esperava CollectionLoad.Migrated, veio $migrationOutcome", migrationOutcome is CollectionLoad.Migrated)
        assertTrue(File(dir, CollectionRepository.FILE_NAME).isFile)
        assertEquals(200, migrationOutcome.profile.collection.diamonds)

        // 2. ViewModel em modo release (debugToolsEnabled = false) inicia jornada 5.0-J.4.
        val saveRepo1 = SaveRepository(dir)
        val colRepo2 = CollectionRepository(dir)
        val vm1 = RessonanciaViewModel(
            saveRepository = saveRepo1,
            collectionRepository = colRepo2,
            seedGenerator = { 20261124L },
            debugToolsEnabled = false
        )
        assertFalse(vm1.uiState.value.debugToolsEnabled)

        vm1.openJourneySetup()
        vm1.startSetupJourney(GameMode.SOLO_BOT, HeroId.RHEN, customSeed = 9999L)
        val advStart = vm1.uiState.value.adventure!!
        assertEquals("5.0-J.4", advStart.rulesetVersion)
        assertEquals(20261124L, advStart.seed)
        assertTrue("narratorDecisions deve registrar a cena do ato 1", advStart.journey!!.narratorDecisions.isNotEmpty())

        // 3. Escolhe a 1ª opção da cena do Ato 1 e confirma o deck usando técnicas emprestadas (TEST_LOAN).
        val act1Option = AdventureEngine.currentValidatedScene(advStart).options.first().optionId
        vm1.selectNarrativeOptionInSoloOrConfirm(act1Option)
        assertEquals(JourneyPhase.DECK, vm1.uiState.value.adventure!!.journey!!.phase)

        val loaned = vm1.testLoanedCardsFor(vm1.uiState.value.adventure)
        assertEquals(RulesetCatalogue.rulesetJ4.journeyAbilities, loaned)
        val j4Decks = mapOf(
            HeroId.RHEN to listOf(
                CardAbilityId.GATILHO_CONTINUO,
                CardAbilityId.DESPERTAR_RUBRO,
                CardAbilityId.MURALHA_RUBRA
            ),
            HeroId.ILSA to listOf(
                CardAbilityId.SENTENCA_DA_AURORA,
                CardAbilityId.AGULHA_DE_CRISTAL,
                CardAbilityId.VEU_ESPELHADO
            )
        )
        vm1.confirmJourneyDeck(j4Decks)
        assertEquals(AppScreen.COMBAT, vm1.uiState.value.currentScreen)

        val combatBeforeTurn = vm1.uiState.value.activeCombat!!
        val firstCard = combatBeforeTurn.rhen.hand.first()
        val enemyId = combatBeforeTurn.enemies.first().instanceId

        // Planeja um movimento grátis (MoveTarget) e uma ação paga (EnemyTarget) antes de confirmar o turno.
        assertTrue(vm1.setFreeMoveAction(MoveTarget.ToStart, firstCard.primaryPhysicalId).isValid)
        val movedHandCard = vm1.uiState.value.activeCombat!!.rhen.hand.first()
        assertTrue(
            vm1.setPlannedActionInSlot(
                0,
                PlannedAction(ActionVerb.PLAY, movedHandCard.primaryPhysicalId, ActionTarget.EnemyTarget(enemyId))
            ).isValid
        )
        vm1.confirmActiveHeroPlan()

        val afterTurn = vm1.uiState.value
        val modal = afterTurn.activeTurnResolutionModal
        assertNotNull("Modal de resolução do turno deve estar ativo", modal)
        assertEquals(2, afterTurn.activeCombat!!.turnNumber)
        assertTrue("Eventos polimórficos devem ser gravados", modal!!.events.isNotEmpty())

        // 4. Simula reinício do app (re-leitura fria do disco: SaveSnapshot + CollectionProfile + Chronicle).
        val vm2 = RessonanciaViewModel(
            saveRepository = SaveRepository(dir),
            collectionRepository = CollectionRepository(dir),
            debugToolsEnabled = false
        )
        val resumed = vm2.uiState.value
        assertTrue(resumed.hasValidSave)
        assertEquals(2, resumed.activeCombat!!.turnNumber)
        assertEquals(afterTurn.activeCombat!!.rng, resumed.activeCombat!!.rng)
        assertEquals(modal.resultId, resumed.activeTurnResolutionModal!!.resultId)
        vm2.dismissTurnResolutionModal()

        // Grava pivô na Crônica/Códex em um fluxo real de reload e checa compra na loja.
        val aptCard = CollectionCatalogue.shopTechniqueAbilities(HeroId.RHEN).first()
        val purchase = vm2.purchaseCard(aptCard, "smoke_buy_${aptCard.code}")
        assertEquals(ShopStatus.PURCHASED, purchase.status)
        assertTrue(purchase.charged in listOf(CollectionCatalogue.FIRST_PURCHASE_PRICE, CollectionCatalogue.CARD_PRICE))

        // Recarrega coleção do disco novamente para provar que PurchaseRecord, SkuId, LedgerOrigin e Chronicle sobrevivem.
        val reloadedCol = CollectionRepository(dir).load()
        assertTrue(reloadedCol is CollectionLoad.Loaded)
        assertTrue(reloadedCol.profile.collection.isUnlocked(aptCard))
        assertTrue(reloadedCol.profile.ledger.any { it.origin == LedgerOrigin.SHOP && it.reason.contains(aptCard.code) })
        val expectedPivots = ChronicleRules.confirmedPivots(resumed.adventure!!)
        assertTrue("Ato 1 deveria ter gravado pelo menos um pivô na Crônica", expectedPivots.isNotEmpty())
        assertTrue(expectedPivots.all { reloadedCol.profile.chronicle.outcomes[it.pivotId] == it.outcomeId })
        assertTrue(expectedPivots.all { it.writeKey in reloadedCol.profile.chronicle.writes })

        // 5. Exporta o relatório JSON e Markdown e valida a estrutura JSON gerada.
        val report = vm2.uiState.value.playtestReport!!
        val economy = vm2.economyReport()
        val exported = ReportExporter.writeExportFiles(dir, report, economy)
        assertTrue(exported.jsonFile.isFile && exported.jsonFile.length() > 0L)
        assertTrue(exported.markdownFile.isFile && exported.markdownFile.length() > 0L)

        val jsonRoot = Json.parseToJsonElement(exported.jsonContent).jsonObject
        assertEquals("5.0-J.4", jsonRoot["rulesetVersion"]!!.jsonPrimitive.content)
        assertTrue("Seção economia presente no JSON exportado", jsonRoot.containsKey("economia"))
        assertTrue("Decisões do narrador presentes no JSON exportado", jsonRoot["narratorDecisions"]!!.jsonArray.isNotEmpty())
        assertTrue(exported.markdownContent.contains("5.0-J.4"))
    }
}

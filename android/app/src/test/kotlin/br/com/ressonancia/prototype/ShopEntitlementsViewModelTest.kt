package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.collection.CollectionEntitlements
import br.com.ressonancia.core.collection.EntitlementSource
import br.com.ressonancia.core.collection.EntitlementStore
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.collection.PurchaseRecord
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CombatPhase
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.core.shop.CardGrant
import br.com.ressonancia.core.shop.ShopCatalogue
import br.com.ressonancia.core.shop.SkuId
import br.com.ressonancia.prototype.economy.EconomyReport
import br.com.ressonancia.prototype.economy.ProfileEntitlements
import br.com.ressonancia.prototype.economy.PurchaseReportLine
import br.com.ressonancia.prototype.economy.ShopPricing
import br.com.ressonancia.prototype.economy.ShopStatus
import br.com.ressonancia.prototype.economy.VolteriaAccess
import br.com.ressonancia.prototype.economy.deckOwnershipOf
import br.com.ressonancia.prototype.persistence.CollectionProfile
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.LedgerEntry
import br.com.ressonancia.prototype.persistence.LedgerOrigin
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.persistence.SaveSnapshot
import br.com.ressonancia.prototype.ui.CARD_SOURCE_BASE_PT
import br.com.ressonancia.prototype.ui.CARD_SOURCE_DIAMONDS_PT
import br.com.ressonancia.prototype.ui.CARD_SOURCE_LOAN_PT
import br.com.ressonancia.prototype.ui.OPEN_ERAS_PT
import br.com.ressonancia.prototype.ui.RessonanciaUiState
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import br.com.ressonancia.prototype.ui.cardSourceLinePt
import br.com.ressonancia.prototype.ui.openErasLinePt
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Etapa 6, Passo 2 (B6.6, B6.9, B6.10, B6.11) no app: a compra de hoje passa pelo `Sku` e grava o registro sem mudar o que o jogador vê ou
 * paga (mesma linha do livro-razão, mesmos status); a carta emprestada continua comprável no mercador e passa a "Comprada com Diamantes";
 * um arquivo da dev.5 carrega e compra igual; um arquivo da dev.6 lido sem o campo novo mantém as cartas; o detalhe mostra a fonte; a linha
 * de eras só aparece com Voltéria; o relatório traz o `skuId`.
 */
class ShopEntitlementsViewModelTest {
    @get:Rule val folders = TemporaryFolder()

    private fun vm(dir: File) = RessonanciaViewModel(SaveRepository(dir), CollectionRepository(dir))

    private fun seed(dir: File, profile: CollectionProfile) = assertTrue(CollectionRepository(dir).saveAtomic(profile).isSuccess)

    private fun seeded(dir: File, diamonds: Int, collection: PlayerCollection = PlayerCollection(diamonds = diamonds)): RessonanciaViewModel {
        seed(dir, CollectionProfile(collection = collection, ledger = listOf(LedgerEntry("adjust:teste", LedgerOrigin.ADJUST, diamonds, "saldo de teste"))))
        return vm(dir)
    }

    private fun skuOf(card: CardAbilityId) = SkuId(ShopCatalogue.CARD_PREFIX + card.code)

    private fun shopLines(vm: RessonanciaViewModel) = vm.uiState.value.diamondLedger.filter { it.origin == LedgerOrigin.SHOP }

    private fun collectionFile(dir: File) = File(dir, CollectionRepository.FILE_NAME)

    // ---- B6.6: a compra pelo Sku ------------------------------------------------------------------------------------------------

    @Test fun aPurchaseGoesThroughTheSkuWithTheSameLedgerLineAndRecordsIt() {
        val dir = folders.newFolder("sku")
        val vm = seeded(dir, 60)
        val card = CardAbilityId.CORTE_SOLAR
        val result = vm.purchaseCard(card, "p1")
        assertEquals(ShopStatus.PURCHASED, result.status)
        assertEquals(CollectionCatalogue.FIRST_PURCHASE_PRICE, result.charged)
        // A linha do livro-razão é a de sempre: shop:{purchaseId}, SHOP, -cobrado, carta:{code}.
        assertEquals(listOf(LedgerEntry("shop:p1", LedgerOrigin.SHOP, -result.charged, "carta:${card.code}")), shopLines(vm))
        val record = vm.uiState.value.collection.purchases.single()
        assertEquals(PurchaseRecord("p1", skuOf(card), result.charged), record)
        assertEquals("o registro cobra o mesmo valor da linha, com o sinal trocado", -shopLines(vm).single().amount, record.charged)
        assertEquals(EntitlementSource.DIAMONDS, vm.uiState.value.profileStore.sourceOf(CardGrant(card)))
        assertEquals("p1", vm.uiState.value.profileStore.entitlementOf(CardGrant(card))!!.purchaseId)
        // O mesmo commit: reaberto, o arquivo tem o débito, a carta, o id, o registro e a linha.
        val reopened = vm(dir)
        assertEquals(60 - result.charged, reopened.uiState.value.diamonds)
        assertTrue(reopened.uiState.value.collection.isUnlocked(card))
        assertEquals(listOf(record), reopened.uiState.value.collection.purchases)
        assertEquals(shopLines(vm), shopLines(reopened))
    }

    @Test fun theSamePurchaseIdTwiceChargesOnceEvenAfterTheAppClosed() {
        val dir = folders.newFolder("same_id")
        val vm = seeded(dir, 100)
        assertEquals(ShopStatus.PURCHASED, vm.purchaseCard(CardAbilityId.CORTE_SOLAR, "same").status)
        val balance = vm.uiState.value.diamonds
        assertEquals(ShopStatus.ALREADY_PROCESSED, vm.purchaseCard(CardAbilityId.CORTE_SOLAR, "same").status)
        assertEquals(ShopStatus.ALREADY_PROCESSED, vm.purchaseCard(CardAbilityId.LANCA_DE_CRISTAL, "same").status)
        // O app fechou entre os dois toques: o processo novo lê o id do arquivo e não cobra.
        val reopened = vm(dir)
        val again = reopened.purchaseCard(CardAbilityId.CORTE_SOLAR, "same")
        assertEquals(ShopStatus.ALREADY_PROCESSED, again.status)
        assertEquals(0, again.charged)
        assertEquals(balance, reopened.uiState.value.diamonds)
        assertEquals(1, reopened.uiState.value.collection.purchases.size)
        assertEquals(1, shopLines(reopened).size)
        // Os status de hoje continuam: já possuída, base fora da venda, Voltéria fora da loja (sem tocar o arquivo).
        val bytes = collectionFile(dir).readBytes()
        assertEquals(ShopStatus.ALREADY_OWNED, reopened.purchaseCard(CardAbilityId.CORTE_SOLAR, "other").status)
        assertEquals(ShopStatus.NOT_FOR_SALE, reopened.purchaseCard(CardAbilityId.POSTURA_LEAO, "base").status)
        assertEquals(ShopStatus.NOT_FOR_SALE, reopened.purchaseCard(CardAbilityId.GAIOLA_DE_PRISMAS, "volteria").status)
        assertTrue(collectionFile(dir).readBytes().contentEquals(bytes))
    }

    // ---- B6.5 b / B6.9: a carta emprestada comprada no mercador da jornada --------------------------------------------------------

    /** Avança só pelo motor até o mercador do Presente, passando pelo pântano (empréstimo de uma carta à venda) sem Provas. */
    private fun atMerchantWithALoan(): AdventureState {
        val route = mapOf(0 to "opt_j1_vila", 1 to "opt_j2_pantano", 2 to "opt_j3_mercador")
        var adv = AdventureEngine.createNewJourney("adv_shop", "sess_shop", 20261103L, GameMode.SOLO_BOT, HeroId.RHEN, JourneyCatalogue.world1,
            RulesetCatalogue.localJourneyRuleset, provasEnabled = false)
        var guard = 0
        while (adv.journey!!.phase != JourneyPhase.MERCHANT && guard++ < 100) {
            val j = adv.journey!!
            adv = when (j.phase) {
                JourneyPhase.SCENE -> AdventureEngine.commitChoice(adv, route.getValue(j.actIndex), "fx_c$guard")
                JourneyPhase.LOAN_PICK, JourneyPhase.PERK_PICK ->
                    AdventureEngine.commitChoice(adv, AdventureEngine.currentValidatedScene(adv).options.first().optionId, "fx_o$guard")
                JourneyPhase.DECK -> JourneyDirector.confirmDeck(adv, "fx_d$guard")
                JourneyPhase.COMBAT -> JourneyDirector.confirmVictory(adv.copy(activeCombat = adv.activeCombat!!.copy(phase = CombatPhase.VICTORY)),
                    "fx_v$guard", RulesetCatalogue.configFor(adv))
                else -> error("fixture: ${j.phase}")
            }
        }
        assertEquals(JourneyPhase.MERCHANT, adv.journey!!.phase)
        return adv
    }

    private fun savedJourney(dir: File, adv: AdventureState): RessonanciaViewModel {
        val report = PlaytestReport(rulesetVersion = adv.rulesetVersion, contentVersion = adv.contentVersion, sessionId = adv.sessionId,
            adventureId = adv.adventureId, adventureSeed = adv.seed, mode = adv.mode, humanHero = adv.humanHero)
        assertTrue(SaveRepository(dir).saveAtomic(SaveSnapshot(rulesetVersion = adv.rulesetVersion, contentVersion = adv.contentVersion,
            lastCommitId = "fixture", savedAtEpochMs = 0L, adventure = adv, playtestReport = report)).isSuccess)
        return vm(dir).also { it.continueSavedAdventure() }
    }

    @Test fun aLoanedCardBoughtAtTheJourneyMerchantIsChargedUnlockedAndReadsAsBoughtWithDiamantes() {
        val dir = folders.newFolder("merchant_loan")
        seed(dir, CollectionProfile(collection = PlayerCollection(diamonds = 100),
            ledger = listOf(LedgerEntry("adjust:teste", LedgerOrigin.ADJUST, 100, "saldo de teste"))))
        val vm = savedJourney(dir, atMerchantWithALoan())
        val state = vm.uiState.value
        assertEquals(JourneyPhase.MERCHANT, state.adventure!!.journey!!.phase)
        val loaned = state.adventure!!.journey!!.loaned.values.flatten().single()
        assertTrue("o Presente empresta carta que está à venda", CollectionCatalogue.isForSale(loaned))

        // Antes da compra: a jornada diz LOAN, a coleção não tem a carta, e o mercador mantém o preço e o botão.
        val journeyRights = state.journeyStore!!
        assertEquals(EntitlementSource.LOAN, journeyRights.sourceOf(CardGrant(loaned)))
        assertEquals(CARD_SOURCE_LOAN_PT, cardSourceLinePt(journeyRights, loaned))
        assertNull("a coleção nunca vê empréstimo", state.profileStore.sourceOf(CardGrant(loaned)))
        assertNull(cardSourceLinePt(state.profileStore, loaned))
        val price = ShopPricing.priceOf(state.collection, loaned)
        assertNotNull("o empréstimo não esconde o botão de compra", price)
        val balance = state.diamonds

        val bought = vm.purchaseCard(loaned, "m1")
        assertEquals(ShopStatus.PURCHASED, bought.status)
        assertEquals(price, bought.charged)
        val after = vm.uiState.value
        assertEquals(balance - price!!, after.diamonds)
        assertTrue(after.collection.isUnlocked(loaned))
        assertEquals(PurchaseRecord("m1", skuOf(loaned), price), after.collection.purchases.single())
        // Emprestada e comprada no mesmo mercador: o direito mais durável vence.
        assertEquals(EntitlementSource.DIAMONDS, after.journeyStore!!.sourceOf(CardGrant(loaned)))
        assertEquals(CARD_SOURCE_DIAMONDS_PT, cardSourceLinePt(after.journeyStore!!, loaned))
        assertEquals(CARD_SOURCE_DIAMONDS_PT, cardSourceLinePt(after.profileStore, loaned))
        assertEquals("a jornada continua com o empréstimo dela", listOf(loaned), after.adventure!!.journey!!.loaned.values.flatten())
        assertEquals(ShopStatus.ALREADY_OWNED, vm.purchaseCard(loaned, "m2").status)

        // B6.5 a: depois do mercador, JourneyState.owned (a cópia que vai para o save) concorda com a posse que a tela de deck lê.
        vm.finishJourneyMerchant()
        val next = vm.uiState.value
        assertEquals(deckOwnershipOf(next.journeyStore!!).unlocked, next.adventure!!.journey!!.owned)
        assertTrue(loaned in next.adventure!!.journey!!.owned.values.flatten())
    }

    @Test fun theDeckOwnershipOfAJourneyIsTheCollectionPlusTheLoanAsBefore() {
        val adv = atMerchantWithALoan()
        val journey = adv.journey!!
        val collection = PlayerCollection(diamonds = 0).unlock(CardAbilityId.CORTE_SOLAR)
        val own = deckOwnershipOf(br.com.ressonancia.prototype.economy.ProfileEntitlements.ofJourney(collection, journey))
        // O que a tela recebia antes: unlockedFor de cada herói, journey.loaned e as Pontes emprestadas.
        assertEquals(HeroId.entries.associateWith { collection.unlockedFor(it) }, own.unlocked)
        assertEquals(journey.loaned.mapValues { it.value.toSet() }.filterValues { it.isNotEmpty() }, own.loaned)
        assertEquals(journey.loanedBridges.toSet(), own.loanedBridges)
        // Uma Ponte emprestada à dupla aparece só nas Pontes, e a Coleção aberta pelo início não vê empréstimo.
        val withBridge = journey.copy(loanedBridges = listOf(CardAbilityId.ALVORADA_DUPLA))
        val ownBridge = deckOwnershipOf(br.com.ressonancia.prototype.economy.ProfileEntitlements.ofJourney(collection, withBridge))
        assertEquals(setOf(CardAbilityId.ALVORADA_DUPLA), ownBridge.loanedBridges)
        assertTrue(ownBridge.loaned.values.none { CardAbilityId.ALVORADA_DUPLA in it })
        val home = deckOwnershipOf(br.com.ressonancia.prototype.economy.ProfileEntitlements.ofCollection(collection))
        assertTrue(home.loaned.isEmpty() && home.loanedBridges.isEmpty())
    }

    // ---- B6.4: compatibilidade dev.5 ↔ dev.6 -------------------------------------------------------------------------------------

    /** Um perfil como a dev.5 grava: uma compra de antes da etapa (carta, id e linha), sem `purchases` no arquivo. */
    private fun dev5Profile(): CollectionProfile = CollectionProfile(
        collection = PlayerCollection(diamonds = 40, purchaseIds = setOf("old")).unlock(CardAbilityId.CORTE_SOLAR),
        ledger = listOf(
            LedgerEntry("adjust:teste", LedgerOrigin.ADJUST, 60, "saldo de teste"),
            LedgerEntry("shop:old", LedgerOrigin.SHOP, -CollectionCatalogue.FIRST_PURCHASE_PRICE, "carta:${CardAbilityId.CORTE_SOLAR.code}")
        )
    )

    @Test fun aDev5FileLoadsIdenticallyAndAPurchaseIsMadeOnTopOfIt() {
        val dir = folders.newFolder("dev5")
        seed(dir, dev5Profile())
        val dev5Text = collectionFile(dir).readText()
        assertFalse("o arquivo da dev.5 não tem o campo novo", dev5Text.contains("\"purchases\""))
        val vm = vm(dir)
        assertEquals(dev5Profile().collection, vm.uiState.value.collection)
        // A compra antiga continua: DIAMONDS, com legacy:{code} (não há registro), e o relatório usa o id da própria linha.
        val old = vm.uiState.value.profileStore.entitlementOf(CardGrant(CardAbilityId.CORTE_SOLAR))!!
        assertEquals(EntitlementSource.DIAMONDS, old.source)
        assertEquals(CollectionEntitlements.LEGACY_PURCHASE_PREFIX + CardAbilityId.CORTE_SOLAR.code, old.purchaseId)

        val bought = vm.purchaseCard(CardAbilityId.LANCA_DE_CRISTAL, "new")
        assertEquals(ShopStatus.PURCHASED, bought.status)
        assertEquals("não é a primeira compra do perfil", CollectionCatalogue.CARD_PRICE, bought.charged)
        assertEquals(0, vm.uiState.value.diamonds)
        assertEquals(listOf(PurchaseRecord("new", skuOf(CardAbilityId.LANCA_DE_CRISTAL), CollectionCatalogue.CARD_PRICE)),
            vm.uiState.value.collection.purchases)
        assertEquals(EntitlementSource.DIAMONDS, vm.uiState.value.profileStore.sourceOf(CardGrant(CardAbilityId.CORTE_SOLAR)))
        assertEquals(listOf(
            PurchaseReportLine("old", skuOf(CardAbilityId.CORTE_SOLAR).value, "DIAMONDS", CollectionCatalogue.FIRST_PURCHASE_PRICE, 40),
            PurchaseReportLine("new", skuOf(CardAbilityId.LANCA_DE_CRISTAL).value, "DIAMONDS", CollectionCatalogue.CARD_PRICE, 0)
        ), vm.economyReport().purchases)
    }

    @Test fun aDev6FileReadWithoutTheNewFieldKeepsEveryCard() {
        val dir = folders.newFolder("dev6")
        val vm = seeded(dir, 60)
        assertEquals(ShopStatus.PURCHASED, vm.purchaseCard(CardAbilityId.CORTE_SOLAR, "p1").status)
        val dev6Text = collectionFile(dir).readText()
        assertTrue(dev6Text.contains("\"purchases\""))
        // O que a dev.5 faz ao regravar (ignoreUnknownKeys): o campo novo some, o resto fica.
        val json = Json { ignoreUnknownKeys = true }
        val root = json.parseToJsonElement(dev6Text).jsonObject
        val collection = root.getValue("collection").jsonObject
        val dev5Rewrite = JsonObject(root + ("collection" to JsonObject(collection - "purchases")))
        collectionFile(dir).writeText(dev5Rewrite.toString())

        val reread = vm(dir)
        val c = reread.uiState.value.collection
        assertTrue("a carta continua: unlocked é a verdade da posse", c.isUnlocked(CardAbilityId.CORTE_SOLAR))
        assertTrue(c.purchases.isEmpty())
        assertEquals(setOf("p1"), c.purchaseIds)
        assertEquals(40, reread.uiState.value.diamonds)
        assertEquals(EntitlementSource.DIAMONDS, reread.uiState.value.profileStore.sourceOf(CardGrant(CardAbilityId.CORTE_SOLAR)))
        assertEquals(CARD_SOURCE_DIAMONDS_PT, cardSourceLinePt(reread.uiState.value.profileStore, CardAbilityId.CORTE_SOLAR))
        // Sem o registro, o relatório usa o id da linha shop:p1 e deriva o Sku do motivo carta:{code}.
        assertEquals(listOf(PurchaseReportLine("p1", skuOf(CardAbilityId.CORTE_SOLAR).value, "DIAMONDS", 20, 40)), reread.economyReport().purchases)
        // E a mesma compra não cobra de novo.
        assertEquals(ShopStatus.ALREADY_PROCESSED, reread.purchaseCard(CardAbilityId.CORTE_SOLAR, "p1").status)
    }

    // ---- B6.9: fonte no detalhe e linha das eras -------------------------------------------------------------------------------

    @Test fun theCardDetailShowsTheSourceOfAnOwnedCardOnly() {
        val vm = seeded(folders.newFolder("detail"), 60)
        val rights = vm.uiState.value.profileStore
        assertEquals(CARD_SOURCE_BASE_PT, cardSourceLinePt(rights, CardAbilityId.IMPACTO_ALVORECER))
        assertEquals(CARD_SOURCE_BASE_PT, cardSourceLinePt(rights, RulesetCatalogue.defaultBridgeAbility))
        assertNull("à venda e não possuída: o texto de hoje", cardSourceLinePt(rights, CardAbilityId.CORTE_SOLAR))
        assertNull("Voltéria fora da loja: o texto de hoje", cardSourceLinePt(rights, CardAbilityId.GAIOLA_DE_PRISMAS))
        vm.purchaseCard(CardAbilityId.CORTE_SOLAR, "d1")
        assertEquals(CARD_SOURCE_DIAMONDS_PT, cardSourceLinePt(vm.uiState.value.profileStore, CardAbilityId.CORTE_SOLAR))
        assertEquals("Carta inicial", CARD_SOURCE_BASE_PT)
        assertEquals("Comprada com Diamantes", CARD_SOURCE_DIAMONDS_PT)
        assertEquals("Emprestada até o fim desta jornada", CARD_SOURCE_LOAN_PT)
        assertNull("sem jornada, não há posse de jornada", vm.uiState.value.journeyStore)
    }

    @Test fun theOpenErasLineShowsOnlyForAProfileWithVolteria() {
        val fresh = vm(folders.newFolder("eras_none"))
        assertFalse(fresh.uiState.value.volteriaUnlocked)
        assertNull(openErasLinePt(fresh.uiState.value.volteriaUnlocked))
        assertNull(VolteriaAccess.sourceOf(fresh.uiState.value.collection, false))

        val ending = vm(folders.newFolder("eras_ending").also {
            seed(it, CollectionProfile(collection = PlayerCollection(redeemedAchievementKeys = setOf(AchievementCatalogue.volteriaUnlockKey))))
        })
        assertTrue(ending.uiState.value.volteriaUnlocked)
        assertEquals("Eras abertas: Presente · Voltéria (grátis nesta versão)", openErasLinePt(ending.uiState.value.volteriaUnlocked))
        assertEquals(OPEN_ERAS_PT, openErasLinePt(true))
        // O acesso é o WorldGrant de Voltéria com fonte PILOT (derivada, nunca gravada no arquivo).
        assertEquals(EntitlementSource.PILOT, ending.uiState.value.profileStore.sourceOf(VolteriaAccess.grant))
        assertEquals(EntitlementSource.PILOT, VolteriaAccess.sourceOf(ending.uiState.value.collection, false))

        fresh.setPlaytestRulesEnabled(true)
        assertTrue(fresh.uiState.value.volteriaUnlocked)
        assertEquals(OPEN_ERAS_PT, openErasLinePt(fresh.uiState.value.volteriaUnlocked))
    }

    // ---- B6.10: relatório local com o skuId --------------------------------------------------------------------------------------

    @Test fun theLocalReportListsEachPurchaseWithItsSkuSourceChargeAndBalanceAfter() {
        val vm = seeded(folders.newFolder("report"), 100)
        vm.purchaseCard(CardAbilityId.CORTE_SOLAR, "r1")
        vm.purchaseCard(CardAbilityId.LANCA_DE_CRISTAL, "r2")
        val report = vm.economyReport()
        assertEquals(listOf(
            PurchaseReportLine("r1", "card:${CardAbilityId.CORTE_SOLAR.code}", "DIAMONDS", 20, 80),
            PurchaseReportLine("r2", "card:${CardAbilityId.LANCA_DE_CRISTAL.code}", "DIAMONDS", 40, 40)
        ), report.purchases)
        assertEquals(report.diamondBalance, report.purchases.last().balanceAfter)
        val economia = Json.parseToJsonElement(report.mergeIntoJson("""{"appVersion":"x"}""")).jsonObject.getValue("economia").jsonObject
        val lines = economia.getValue("purchases").jsonArray
        assertEquals(2, lines.size)
        assertEquals("\"card:${CardAbilityId.CORTE_SOLAR.code}\"", lines[0].jsonObject.getValue("skuId").toString())
        val markdown = report.markdownSection()
        assertTrue(markdown, markdown.contains("`r1` · card:${CardAbilityId.CORTE_SOLAR.code} · DIAMONDS · cobrado 20 · saldo depois 80"))
        assertTrue(markdown, markdown.contains("`r2` · card:${CardAbilityId.LANCA_DE_CRISTAL.code}"))
    }

    @Test fun theBalanceAfterIsCountedBackwardsFromTheCurrentBalance() {
        // Um perfil migrado da v1 pode ter saldo que a soma das linhas não explica: o relatório conta de trás para frente.
        val profile = CollectionProfile(
            collection = PlayerCollection(diamonds = 75, purchaseIds = setOf("a")).unlock(CardAbilityId.CORTE_SOLAR).unlock(CardAbilityId.BRADO_RUBRO),
            ledger = listOf(
                LedgerEntry("shop:a", LedgerOrigin.SHOP, -20, "carta:${CardAbilityId.CORTE_SOLAR.code}"),
                LedgerEntry("oneoff:x", LedgerOrigin.ACHIEVEMENT, 10, "x")
            )
        )
        val lines = EconomyReport.from(profile).purchases
        assertEquals(PurchaseReportLine("a", "card:${CardAbilityId.CORTE_SOLAR.code}", "DIAMONDS", 20, 65), lines[0])
        // Uma carta comprada sem linha nem registro sai com legacy:{code}, sem cobrado nem saldo.
        assertEquals(PurchaseReportLine("legacy:${CardAbilityId.BRADO_RUBRO.code}", "card:${CardAbilityId.BRADO_RUBRO.code}", "DIAMONDS", null, null), lines[1])
        assertEquals(2, lines.size)
        // Um registro órfão (sem a carta) não dá direito: fonte nula no relatório.
        val orphan = profile.copy(collection = PlayerCollection(diamonds = 75,
            purchases = listOf(PurchaseRecord("o", SkuId("card:${CardAbilityId.NEVASCA_FINA.code}"), 40))))
        assertEquals(listOf(PurchaseReportLine("o", "card:${CardAbilityId.NEVASCA_FINA.code}", null, 40, null)),
            EconomyReport.from(orphan.copy(ledger = emptyList())).purchases)
    }
}

/** A posse do perfil que as telas leem ([ProfileEntitlements.ofCollection], o mesmo caminho da Coleção e do mercador). */
private val RessonanciaUiState.profileStore: CollectionEntitlements get() = ProfileEntitlements.ofCollection(collection)

/** A posse da jornada local em curso, como as telas da jornada a montam ([ProfileEntitlements.ofJourney]); null sem jornada. */
private val RessonanciaUiState.journeyStore: EntitlementStore?
    get() = adventure?.journey?.let { ProfileEntitlements.ofJourney(collection, it) }

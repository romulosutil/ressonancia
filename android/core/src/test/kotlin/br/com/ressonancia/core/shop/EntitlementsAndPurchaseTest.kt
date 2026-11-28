package br.com.ressonancia.core.shop

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.collection.CollectionEntitlements
import br.com.ressonancia.core.collection.EntitlementSource
import br.com.ressonancia.core.collection.EntitlementStore
import br.com.ressonancia.core.collection.JourneyEntitlements
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.collection.PurchaseRecord
import br.com.ressonancia.core.collection.PurchaseStatus
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckRules
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyState
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Etapa 6, Passo 1 (B6.3, B6.4, B6.5, B6.6 no core): direitos derivados do estado salvo, empréstimo só na jornada, piloto derivado e
 * nunca gravado, a compra pelo [SkuId] com o [PurchaseRecord] e a compatibilidade do arquivo nos dois sentidos.
 */
class EntitlementsAndPurchaseTest {
    /** O mesmo Json do app (CollectionRepository): `encodeDefaults` ligado e campos desconhecidos ignorados. */
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val corte = CardAbilityId.CORTE_SOLAR
    private val corteSku = ShopCatalogue.cardSkuId(corte)
    private val volteria = EraCatalogue.FUTURO_VOLTERIA

    private val allCards = CardAbilityId.entries
    private val allGrants: List<Grant> = allCards.map { CardGrant(it) } + EraCatalogue.eras.map { WorldGrant(it.id) }

    private fun everything(): PlayerCollection {
        var c = PlayerCollection(redeemedAchievementKeys = setOf(AchievementCatalogue.volteriaUnlockKey))
        for (h in HeroId.entries) for (id in CollectionCatalogue.collectibleAbilities(h)) c = c.unlock(id)
        for (id in CollectionCatalogue.collectibleBridgeAbilities) c = c.unlock(id)
        return c
    }

    private fun journeyOf(c: PlayerCollection, definition: br.com.ressonancia.core.content.JourneyDefinition = JourneyCatalogue.volteria): AdventureState =
        AdventureEngine.createNewJourney("adv_e6", "s_e6", 11L, GameMode.LOCAL_DUO, HeroId.RHEN, definition, RulesetCatalogue.localJourneyRuleset,
            HeroId.entries.associateWith { c.unlockedFor(it) })

    // ---- direitos derivados (B6.4) ---------------------------------------------------------------------------------------------

    @Test fun baseCardsAndTheBasePonteAreBase() {
        val e = CollectionEntitlements(PlayerCollection())
        for (h in HeroId.entries) for (id in CollectionCatalogue.baseAbilities(h)) {
            assertEquals(EntitlementSource.BASE, e.sourceOf(CardGrant(id)))
            assertNull("carta inicial não tem compra", e.entitlementOf(CardGrant(id))!!.purchaseId)
        }
        assertEquals(EntitlementSource.BASE, e.sourceOf(CardGrant(CardAbilityId.PONTE_FLAMEJANTE)))
        assertEquals(EntitlementSource.BASE, e.sourceOf(WorldGrant(EraCatalogue.PRESENTE)))
        for (h in HeroId.entries) assertEquals(PlayerCollection().unlockedFor(h), e.ownedCards(h))
        // Nada além da base num perfil novo.
        for (id in CollectionCatalogue.forSale()) assertFalse(id.code, e.owns(CardGrant(id)))
    }

    @Test fun boughtCardIsDiamondsWithTheRecordOrLegacy() {
        val bought = PlayerCollection(diamonds = 100).purchase(corteSku, "p1")
        assertEquals(PurchaseStatus.PURCHASED, bought.status)
        val e = CollectionEntitlements(bought.collection).entitlementOf(CardGrant(corte))!!
        assertEquals(EntitlementSource.DIAMONDS, e.source)
        assertEquals("p1", e.purchaseId)

        // Compra de antes da etapa (assinatura antiga, sem registro): DIAMONDS com legacy:{code}.
        val old = PlayerCollection(diamonds = 100).purchase(corte, "p_old", 20)
        assertTrue(old.collection.purchases.isEmpty())
        val legacy = CollectionEntitlements(old.collection).entitlementOf(CardGrant(corte))!!
        assertEquals(EntitlementSource.DIAMONDS, legacy.source)
        assertEquals("legacy:corte_solar", legacy.purchaseId)

        // Um APK anterior que regrava o arquivo apaga o registro, nunca a carta: continua DIAMONDS, agora legacy.
        val rewritten = bought.collection.copy(purchases = emptyList())
        assertEquals("legacy:corte_solar", CollectionEntitlements(rewritten).entitlementOf(CardGrant(corte))!!.purchaseId)
    }

    @Test fun aBoughtPonteIsOwnedByBothHeroes() {
        val c = PlayerCollection().unlock(CardAbilityId.ALVORADA_DUPLA)
        val e = CollectionEntitlements(c)
        assertEquals(EntitlementSource.DIAMONDS, e.sourceOf(CardGrant(CardAbilityId.ALVORADA_DUPLA)))
        for (h in HeroId.entries) assertTrue(h.name, CardAbilityId.ALVORADA_DUPLA in e.ownedCards(h))
        assertEquals("legacy:alvorada_dupla", e.entitlementOf(CardGrant(CardAbilityId.ALVORADA_DUPLA))!!.purchaseId)
    }

    @Test fun anOrphanRecordGivesNoRight() {
        val c = PlayerCollection(purchaseIds = setOf("p9"), purchases = listOf(PurchaseRecord("p9", corteSku, 40)))
        val e = CollectionEntitlements(c)
        assertFalse(e.owns(CardGrant(corte)))
        assertNull(e.sourceOf(CardGrant(corte)))
        assertFalse(corte in e.ownedCards(HeroId.RHEN))
        assertEquals(c.purchases, e.orphanRecords())
        // Com a carta em unlocked, o mesmo registro deixa de ser órfão.
        assertTrue(CollectionEntitlements(c.unlock(corte)).orphanRecords().isEmpty())
    }

    // ---- LOAN, PILOT, STORE/SUBSCRIPTION (B6.3) ----------------------------------------------------------------------------------

    @Test fun collectionNeverReturnsLoanNorPilotForACard() {
        val profiles = listOf(PlayerCollection(), everything(), PlayerCollection().unlock(corte))
        for (c in profiles) for (playtest in listOf(false, true)) {
            val e = CollectionEntitlements(c, playtest)
            for (g in allGrants) assertTrue("$g: LOAN na coleção", e.sourceOf(g) != EntitlementSource.LOAN)
            for (id in allCards) assertTrue("$id: PILOT para carta", e.sourceOf(CardGrant(id)) != EntitlementSource.PILOT)
        }
        // Mesmo com a jornada emprestando a carta, a coleção não vê o empréstimo.
        val a = journeyOf(PlayerCollection())
        val j = a.journey!!.copy(loaned = mapOf(HeroId.RHEN to listOf(CardAbilityId.CANHAO_DE_FORJA)), loanedBridges = listOf(CardAbilityId.ALVORADA_DUPLA))
        val base = CollectionEntitlements(PlayerCollection())
        assertEquals(EntitlementSource.LOAN, JourneyEntitlements(base, j).sourceOf(CardGrant(CardAbilityId.CANHAO_DE_FORJA)))
        assertNull(base.sourceOf(CardGrant(CardAbilityId.CANHAO_DE_FORJA)))
        assertNull(base.sourceOf(CardGrant(CardAbilityId.ALVORADA_DUPLA)))
    }

    @Test fun pilotIsDerivedAndNeverWritten() {
        val world = WorldGrant(volteria)
        assertNull(CollectionEntitlements(PlayerCollection()).sourceOf(world))
        val unlocked = PlayerCollection(redeemedAchievementKeys = setOf(AchievementCatalogue.volteriaUnlockKey))
        assertEquals(EntitlementSource.PILOT, CollectionEntitlements(unlocked).sourceOf(world))
        assertEquals(EntitlementSource.PILOT, CollectionEntitlements(PlayerCollection(), playtestRulesEnabled = true).sourceOf(world))
        // O dia em que o mundo for vendido (D2): o piloto deixa de ser fonte pelo catálogo, sem nada gravado no arquivo.
        assertNull(CollectionEntitlements(unlocked, false) { true }.sourceOf(world))
        // Nada de piloto (nem de direito) no arquivo.
        val text = json.encodeToString(PlayerCollection.serializer(), unlocked)
        assertFalse(text, "PILOT" in text.uppercase())
        assertFalse(text, "purchases" in text)
        assertEquals(json.encodeToString(PlayerCollection.serializer(), PlayerCollection(redeemedAchievementKeys = unlocked.redeemedAchievementKeys)), text)
    }

    @Test fun storeAndSubscriptionAreNeverCreated() {
        val never = setOf(EntitlementSource.STORE, EntitlementSource.SUBSCRIPTION)
        val a = journeyOf(everything())
        val j = a.journey!!.copy(loaned = mapOf(HeroId.ILSA to listOf(CardAbilityId.GAIOLA_DE_PRISMAS)), loanedBridges = listOf(CardAbilityId.ALVORADA_DUPLA))
        val stores: List<EntitlementStore> = listOf(PlayerCollection(), everything()).flatMap { c ->
            listOf(false, true).flatMap { p -> listOf(CollectionEntitlements(c, p), JourneyEntitlements(CollectionEntitlements(c, p), j)) }
        }
        for (s in stores) for (g in allGrants) {
            assertTrue("$g", s.sourceOf(g) !in never)
            assertTrue("$g", s.entitlementOf(g)?.source !in never)
        }
        // Nenhum caminho do código os cria: só a declaração do enum os menciona.
        val word = Regex("""\b(STORE|SUBSCRIPTION)\b""")
        val files = ShopCatalogueTest.mainSources()
        assertTrue(files.any { it.name == "Entitlement.kt" })
        for (f in files.filter { it.name != "Entitlement.kt" }) assertNull("${f.path} usa STORE/SUBSCRIPTION", word.find(f.readText()))
    }

    // ---- jornada (B6.5) ----------------------------------------------------------------------------------------------------------

    @Test fun loanIsOnlyInTheJourneyAndBuyingItMakesItDiamonds() {
        val c = PlayerCollection(diamonds = 100)
        val a = journeyOf(c, JourneyCatalogue.world1)
        val j = a.journey!!.copy(loaned = mapOf(HeroId.RHEN to listOf(corte)), loanedBridges = listOf(CardAbilityId.ALVORADA_DUPLA))
        val inJourney = JourneyEntitlements(CollectionEntitlements(c), j)
        assertEquals(EntitlementSource.LOAN, inJourney.sourceOf(CardGrant(corte)))
        assertEquals(EntitlementSource.LOAN, inJourney.sourceOf(CardGrant(CardAbilityId.ALVORADA_DUPLA)))
        assertEquals(EntitlementSource.BASE, inJourney.sourceOf(CardGrant(CardAbilityId.IMPACTO_ALVORECER)))
        assertNull(inJourney.entitlementOf(CardGrant(corte))!!.purchaseId)
        assertNull(inJourney.sourceOf(WorldGrant(volteria)))

        // A compra lê a posse da coleção: a carta emprestada continua comprável no mercador (B6.5 b).
        val bought = c.purchase(corteSku, "merchant:1")
        assertEquals(PurchaseStatus.PURCHASED, bought.status)
        val after = JourneyEntitlements(CollectionEntitlements(bought.collection), j)
        // Emprestada e comprada: o direito mais durável vence.
        assertEquals(EntitlementSource.DIAMONDS, after.sourceOf(CardGrant(corte)))
        assertEquals("merchant:1", after.entitlementOf(CardGrant(corte))!!.purchaseId)
    }

    @Test fun journeyOwnershipComesFromTheCollectionAndMatchesTheDeckScreen() {
        val c = PlayerCollection(diamonds = 100).purchase(corteSku, "p1").collection
        val a0 = journeyOf(c)
        val j0 = a0.journey!!
        // O app preenche JourneyState.owned com unlockedFor: igual à posse da coleção.
        val col = CollectionEntitlements(c)
        for (h in HeroId.entries) assertEquals(h.name, col.ownedCards(h), j0.owned[h])

        val loaned = mapOf(HeroId.RHEN to listOf(CardAbilityId.CANHAO_DE_FORJA), HeroId.ILSA to listOf(CardAbilityId.FIO_CONDUTOR))
        val a = a0.copy(journey = j0.copy(loaned = loaned, loanedBridges = listOf(CardAbilityId.ALVORADA_DUPLA)))
        val je = JourneyEntitlements(col, a.journey!!)
        val config = RulesetCatalogue.configFor(a)
        for (h in HeroId.entries) {
            val base = CollectionCatalogue.baseAbilities(h)
            val fromStore = CollectionCatalogue.ownedAbilities(h).filter { it in je.ownedCards(h) && (it in config.journeyAbilities || it in base) }
            assertEquals(h.name, JourneyDirector.availableAbilities(a, h), fromStore)
        }
        assertEquals(JourneyDirector.availableBridges(a), DeckRules.availableBridges(config, HeroId.entries.associateWith { je.ownedCards(it) }))
        assertTrue(CardAbilityId.ALVORADA_DUPLA in JourneyDirector.availableBridges(a))

        // A posse de verdade vem da coleção, nunca da cópia da jornada: com `owned` velho (vazio), a carta comprada continua possuída.
        val stale = JourneyEntitlements(col, a.journey!!.copy(owned = emptyMap()))
        assertEquals(EntitlementSource.DIAMONDS, stale.sourceOf(CardGrant(corte)))
        assertTrue(corte in stale.ownedCards(HeroId.RHEN))
    }

    // ---- compra pelo SkuId (B6.6, parte do core) ---------------------------------------------------------------------------------

    @Test fun purchaseBySkuRecordsAndChargesTodaysPrice() {
        val start = PlayerCollection(diamonds = 100)
        val first = start.purchase(corteSku, "p1")
        assertEquals(PurchaseStatus.PURCHASED, first.status)
        assertEquals(CollectionCatalogue.FIRST_PURCHASE_PRICE, first.charged)
        assertEquals(start.diamonds - first.charged, first.collection.diamonds)
        assertTrue(first.collection.isUnlocked(corte))
        assertEquals(setOf("p1"), first.collection.purchaseIds)
        assertEquals(listOf(PurchaseRecord("p1", corteSku, first.charged)), first.collection.purchases)

        val second = first.collection.purchase(ShopCatalogue.cardSkuId(CardAbilityId.LANCA_DE_CRISTAL), "p2")
        assertEquals(PurchaseStatus.PURCHASED, second.status)
        assertEquals(CollectionCatalogue.CARD_PRICE, second.charged)
        assertEquals(listOf("p1", "p2"), second.collection.purchases.map { it.purchaseId })
        // O registro guarda o valor cobrado (a linha shop:{purchaseId} do app terá -charged).
        for (r in second.collection.purchases) assertTrue(r.charged > 0)
        assertEquals(start.diamonds, second.collection.diamonds + second.collection.purchases.sumOf { it.charged })
    }

    @Test fun samePurchaseIdNeverChargesTwice() {
        val once = PlayerCollection(diamonds = 100).purchase(corteSku, "p1").collection
        val again = once.purchase(corteSku, "p1")
        assertEquals(PurchaseStatus.ALREADY_PROCESSED, again.status)
        assertEquals(0, again.charged)
        assertEquals(once, again.collection)
        // Mesmo id para outro Sku (toque repetido depois de trocar de carta): também já processado, sem cobrar.
        val other = once.purchase(ShopCatalogue.cardSkuId(CardAbilityId.LANCA_DE_CRISTAL), "p1")
        assertEquals(PurchaseStatus.ALREADY_PROCESSED, other.status)
        assertEquals(once, other.collection)
        // O app fechado no meio relê o arquivo e repete a compra: o registro relido ainda recusa.
        val reread = json.decodeFromString(PlayerCollection.serializer(), json.encodeToString(PlayerCollection.serializer(), once))
        assertEquals(PurchaseStatus.ALREADY_PROCESSED, reread.purchase(corteSku, "p1").status)
        assertEquals(1, reread.purchases.size)
    }

    @Test fun skuPurchaseRefusesWhatIsNotForSaleWithoutCharging() {
        val c = PlayerCollection(diamonds = 1000)
        val refused = listOf(
            SkuId("card:nao_existe"),
            SkuId("card:" + CardAbilityId.IMPACTO_ALVORECER.code), // carta base: não tem Sku
            ShopCatalogue.pack(volteria, HeroId.RHEN)!!.id, // RealMoney
            ShopCatalogue.world(volteria)!!.id, // RealMoney
            ShopCatalogue.cardSkuId(CardAbilityId.RUNA_DA_FISSURA), // onSale = false (paridade)
            ShopCatalogue.cardSkuId(CardAbilityId.CANHAO_DE_FORJA), // onSale = false (Voltéria)
            ShopCatalogue.cardSkuId(CardAbilityId.ALVORADA_DUPLA)
        )
        for (id in refused) {
            val o = c.purchase(id, "x:$id")
            assertEquals(id.value, PurchaseStatus.NOT_FOR_SALE, o.status)
            assertEquals(0, o.charged)
            assertEquals(c, o.collection)
        }
    }

    @Test fun skuPurchaseKeepsTheOrderOfStates() {
        // ALREADY_PROCESSED vem antes de NOT_FOR_SALE.
        val done = PlayerCollection(diamonds = 100, purchaseIds = setOf("p1"))
        assertEquals(PurchaseStatus.ALREADY_PROCESSED, done.purchase(SkuId("card:nao_existe"), "p1").status)
        // NOT_FOR_SALE vem antes de ALREADY_OWNED e de INSUFFICIENT_DIAMONDS.
        val poorOwner = PlayerCollection(diamonds = 0).unlock(CardAbilityId.RUNA_DA_FISSURA)
        assertEquals(PurchaseStatus.NOT_FOR_SALE, poorOwner.purchase(ShopCatalogue.cardSkuId(CardAbilityId.RUNA_DA_FISSURA), "p2").status)
        // ALREADY_OWNED vem antes de INSUFFICIENT_DIAMONDS, e não cobra.
        val owner = PlayerCollection(diamonds = 0).unlock(corte)
        val owned = owner.purchase(corteSku, "p3")
        assertEquals(PurchaseStatus.ALREADY_OWNED, owned.status)
        assertEquals(owner, owned.collection)
        // Sem saldo: nada muda, o saldo nunca fica negativo.
        val poor = PlayerCollection(diamonds = CollectionCatalogue.FIRST_PURCHASE_PRICE - 1)
        val no = poor.purchase(corteSku, "p4")
        assertEquals(PurchaseStatus.INSUFFICIENT_DIAMONDS, no.status)
        assertEquals(poor, no.collection)
    }

    @Test fun oldSignatureGivesTheSameResult() {
        val cases = listOf(
            PlayerCollection(diamonds = 100),
            PlayerCollection(diamonds = 100, purchaseIds = setOf("p0")),
            PlayerCollection(diamonds = 10),
            PlayerCollection(diamonds = 100).unlock(corte),
            PlayerCollection(diamonds = 100, purchaseIds = setOf("p1"))
        )
        val cards = CollectionCatalogue.forSale() + listOf(CardAbilityId.RUNA_DA_FISSURA, CardAbilityId.CANHAO_DE_FORJA, CardAbilityId.IMPACTO_ALVORECER)
        for (c in cases) for (card in cards) {
            val old = c.purchase(card, "p1", c.nextPriceFor(card))
            val bySku = c.purchase(ShopCatalogue.cardSkuId(card), "p1")
            assertEquals("$card", old.status, bySku.status)
            assertEquals("$card", old.charged, bySku.charged)
            // A única diferença é o registro novo (acréscimo); a assinatura antiga não grava registro.
            assertEquals("$card", old.collection, bySku.collection.copy(purchases = c.purchases))
            assertEquals(c.purchases, old.collection.purchases)
        }
    }

    // ---- arquivo (B6.4) ----------------------------------------------------------------------------------------------------------

    /** Os campos do PlayerCollection da dev.5, na mesma ordem: o decodificador de um APK anterior a esta etapa. */
    @Serializable
    private data class PlayerCollectionDev5(
        val unlocked: Map<HeroId, Set<CardAbilityId>> = CollectionCatalogue.initialUnlocked,
        val diamonds: Int = 0,
        val lastDeck: Map<HeroId, List<CardAbilityId>> = emptyMap(),
        val redeemedAchievementKeys: Set<String> = emptySet(),
        val legacyRedeemedIds: Set<String> = emptySet(),
        val purchaseIds: Set<String> = emptySet(),
        val lastBridge: CardAbilityId = CardAbilityId.PONTE_FLAMEJANTE
    )

    @Test fun roundTripWithAndWithoutPurchases() {
        val without = PlayerCollection(diamonds = 55, purchaseIds = setOf("p0")).unlock(corte)
        val textWithout = json.encodeToString(PlayerCollection.serializer(), without)
        assertFalse("lista vazia fica fora do arquivo", "purchases" in textWithout)
        assertEquals(without, json.decodeFromString(PlayerCollection.serializer(), textWithout))

        val with = PlayerCollection(diamonds = 100).purchase(corteSku, "p1").collection
        val textWith = json.encodeToString(PlayerCollection.serializer(), with)
        assertTrue("purchases" in textWith)
        assertTrue("\"skuId\":\"card:corte_solar\"" in textWith)
        assertEquals(with, json.decodeFromString(PlayerCollection.serializer(), textWith))
    }

    @Test fun aDev5FileLoadsIdentical() {
        val dev5 = PlayerCollectionDev5(
            unlocked = PlayerCollection().unlock(corte).unlocked, diamonds = 45, purchaseIds = setOf("p0"),
            redeemedAchievementKeys = setOf(AchievementCatalogue.volteriaUnlockKey)
        )
        val text = json.encodeToString(PlayerCollectionDev5.serializer(), dev5)
        val loaded = json.decodeFromString(PlayerCollection.serializer(), text)
        assertTrue(loaded.purchases.isEmpty())
        assertEquals("o arquivo da dev.5 relido e regravado sai byte a byte igual", text, json.encodeToString(PlayerCollection.serializer(), loaded))
        assertEquals("legacy:corte_solar", CollectionEntitlements(loaded).entitlementOf(CardGrant(corte))!!.purchaseId)
        // E dá para comprar em cima dele.
        val bought = loaded.purchase(ShopCatalogue.cardSkuId(CardAbilityId.LANCA_DE_CRISTAL), "p1")
        assertEquals(PurchaseStatus.PURCHASED, bought.status)
        assertEquals(CollectionCatalogue.CARD_PRICE, bought.charged)
    }

    @Test fun aDev6FileReadByTheDev5DecoderKeepsEveryCard() {
        val dev6 = PlayerCollection(diamonds = 200).purchase(corteSku, "p1").collection
            .purchase(ShopCatalogue.cardSkuId(CardAbilityId.LANCA_DE_CRISTAL), "p2").collection
        val text = json.encodeToString(PlayerCollection.serializer(), dev6)
        val old = json.decodeFromString(PlayerCollectionDev5.serializer(), text)
        assertEquals(dev6.unlocked, old.unlocked)
        assertEquals(dev6.diamonds, old.diamonds)
        assertEquals(dev6.purchaseIds, old.purchaseIds)
        // O APK anterior regrava sem o campo: perde só os registros; as cartas seguem compradas (agora legacy).
        val rewritten = json.decodeFromString(PlayerCollection.serializer(), json.encodeToString(PlayerCollectionDev5.serializer(), old))
        assertTrue(rewritten.purchases.isEmpty())
        val e = CollectionEntitlements(rewritten)
        assertEquals(EntitlementSource.DIAMONDS, e.sourceOf(CardGrant(corte)))
        assertEquals(EntitlementSource.DIAMONDS, e.sourceOf(CardGrant(CardAbilityId.LANCA_DE_CRISTAL)))
        assertEquals(PurchaseStatus.ALREADY_PROCESSED, rewritten.purchase(corteSku, "p1").status)
    }
}

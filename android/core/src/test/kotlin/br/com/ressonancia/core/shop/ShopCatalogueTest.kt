package br.com.ressonancia.core.shop

import br.com.ressonancia.core.collection.CollectionEntitlements
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.HeroId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Etapa 6, Passo 1 (B6.1, B6.2, B6.7): a vitrine derivada do catálogo central, validada por teste. */
class ShopCatalogueTest {
    private val volteria = EraCatalogue.FUTURO_VOLTERIA

    /** Manifesto dos ids (B6.7): um id que muda ou some quebra aqui, de propósito (o relatório e o livro-razão leem estes ids). */
    @Test fun skuIdsAreStable() {
        val expected = listOf(
            "card:corte_solar", "card:lamina_ascendente", "card:brado_rubro", "card:bigorna_firme",
            "card:canhao_de_forja", "card:nucleo_giratorio", "card:queda_da_bigorna", "card:martelo_do_colosso", "card:fornalha_azul",
            "card:ultimo_compasso",
            "card:lanca_de_cristal", "card:nevasca_fina", "card:geada_protetora", "card:runa_da_fissura",
            "card:gaiola_de_prismas", "card:sentenca_em_contagem", "card:fio_condutor", "card:ignicao_compartilhada", "card:colmeia_de_luz",
            "card:espelho_reverso",
            "card:ponte_de_geada", "card:alvorada_dupla",
            "card:onda_do_sol_nascente", "card:despertar_rubro", "card:fortaleza_da_terra",
            "card:gatilho_continuo", "card:cruz_do_amanhecer", "card:guarda_larga",
            "card:corte_do_ogro", "card:lamina_de_ferro_negro", "card:vontade_do_rei",
            "card:nevasca_de_diamantes", "card:sentenca_da_aurora", "card:relicario_de_cristal",
            "card:dragao_do_crepusculo", "card:guardiao_rubi", "card:pacto_antigo",
            "card:transmutacao_de_batalha", "card:muralha_alquimica", "card:troca_equivalente",
            "pack:futuro_volteria:rhen", "pack:futuro_volteria:ilsa",
            "pack:tecnicas:furia_de_ki", "pack:tecnicas:lamina_lendaria", "pack:tecnicas:grande_rota",
            "pack:tecnicas:gelo_sagrado", "pack:tecnicas:invocacoes", "pack:tecnicas:alquimia",
            "world:futuro_volteria"
        )
        assertEquals(expected, ShopCatalogue.skus.map { it.id.value })
        assertEquals("ids únicos", ShopCatalogue.skus.size, ShopCatalogue.skus.map { it.id }.toSet().size)
        for (sku in ShopCatalogue.skus) assertEquals(sku, ShopCatalogue.byId(sku.id))
        assertNull(ShopCatalogue.byId(SkuId("card:nao_existe")))
    }

    @Test fun cardSkuIdUsesTheLedgerCode() {
        for (sku in ShopCatalogue.cardSkus) {
            val card = sku.cardId!!
            // A linha do livro-razão de hoje escreve "carta:{code}"; o Sku usa o mesmo code.
            assertEquals("card:" + card.code, sku.id.value)
            assertEquals(sku, ShopCatalogue.forCard(card))
        }
        for (hero in HeroId.entries) for (base in CollectionCatalogue.baseAbilities(hero)) assertNull(ShopCatalogue.forCard(base))
        assertNull(ShopCatalogue.forCard(CardAbilityId.PONTE_FLAMEJANTE))
    }

    @Test fun diamondSkusOnlyGrantCardsThatAreSidegrades() {
        for (sku in ShopCatalogue.skus.filter { it.price is SkuPrice.Diamonds }) {
            assertEquals(SkuKind.CARD, sku.kind)
            assertTrue(sku.id.value, sku.grants.all { it is CardGrant })
            val def = RulesetCatalogue.cardDefinitionOrNull(sku.cardId!!)!!
            assertNotNull("${sku.id}: sem alternativeTo", def.alternativeTo)
            assertFalse("${sku.id}: sem tradeoffTextPt", def.tradeoffTextPt.isNullOrBlank())
            assertEquals(CollectionCatalogue.CARD_PRICE, (sku.price as SkuPrice.Diamonds).amount)
        }
    }

    @Test fun worldAndCharacterNeverCostDiamondsAndEachSkuHasOneCurrency() {
        for (sku in ShopCatalogue.skus) {
            if (sku.kind == SkuKind.WORLD || sku.kind == SkuKind.CHARACTER) assertTrue(sku.id.value, sku.price is SkuPrice.RealMoney)
            // Uma moeda por Sku: o preço é exatamente uma das duas variantes.
            assertTrue(sku.id.value, (sku.price is SkuPrice.Diamonds) != (sku.price is SkuPrice.RealMoney))
            val price = sku.price
            if (price is SkuPrice.RealMoney) {
                assertNull("preço em reais é T: ainda sem valor", price.priceCents)
                assertFalse("moeda real não está à venda nesta versão", sku.onSale)
            }
        }
        // Variante visual, personagem, cosmético e Narrador não ganham Sku nesta etapa (F).
        assertTrue(ShopCatalogue.skus.none { it.kind in setOf(SkuKind.CHARACTER, SkuKind.COSMETIC, SkuKind.NARRATOR_SUBSCRIPTION) })
    }

    @Test fun cardsOnSaleAreExactlyTodaysShop() {
        assertEquals(CollectionCatalogue.forSale(), ShopCatalogue.cardSkus.filter { it.onSale }.map { it.cardId })
        for (sku in ShopCatalogue.cardSkus) assertEquals(sku.id.value, CollectionCatalogue.isForSale(sku.cardId!!), sku.onSale)
        // Um Sku CARD por carta colecionável (era ou técnica) que existe (à venda ou não), cada um com a era da carta (null em Técnicas).
        val collectible = HeroId.entries.flatMap { CollectionCatalogue.collectibleAbilities(it) } +
            CollectionCatalogue.collectibleBridgeAbilities +
            HeroId.entries.flatMap { CollectionCatalogue.j4TechniqueAbilities(it) }
        assertEquals(collectible, ShopCatalogue.cardSkus.map { it.cardId })
        for (sku in ShopCatalogue.cardSkus) assertEquals(RulesetCatalogue.cardDefinitionOrNull(sku.cardId!!)!!.eraId, sku.eraId)
    }

    @Test fun noVolteriaCardIsOnSale() {
        val eraCards = AchievementCatalogue.eraCards(volteria)
        assertEquals(13, eraCards.size)
        for (card in eraCards) assertFalse(card.code, ShopCatalogue.forCard(card)!!.onSale)
        assertTrue(ShopCatalogue.skus.filter { it.eraId == volteria }.none { it.onSale })
    }

    @Test fun packsListExactlyTheCardsOfTheirEraAndHero() {
        assertEquals(2 + CollectionCatalogue.j4TechniquePacks.size, ShopCatalogue.packSkus.size)
        for (hero in HeroId.entries) {
            val pack = ShopCatalogue.pack(volteria, hero)!!
            assertEquals("pack:futuro_volteria:" + hero.name.lowercase(), pack.id.value)
            assertEquals(SkuKind.THEME_PACK, pack.kind)
            val expected = AchievementCatalogue.eraCards(volteria).filter { CollectionCatalogue.ownerOf(it) == hero }
            assertEquals(6, expected.size)
            assertEquals(expected.map { CardGrant(it) }, pack.grants)
            assertFalse("a Alvorada Dupla não entra em pacote de herói", CardGrant(CardAbilityId.ALVORADA_DUPLA) in pack.grants)
            assertEquals(SkuPrice.RealMoney(null), pack.price)
            assertFalse(pack.onSale)
            assertEquals(volteria, pack.eraId)
        }
        for (techPack in CollectionCatalogue.j4TechniquePacks) {
            val pack = ShopCatalogue.techniquePack(techPack.packId)!!
            assertEquals("pack:tecnicas:" + techPack.packId, pack.id.value)
            assertEquals(SkuKind.THEME_PACK, pack.kind)
            assertEquals(3, techPack.abilities.size)
            assertEquals(techPack.abilities.map { CardGrant(it) }, pack.grants)
            assertEquals(SkuPrice.RealMoney(null), pack.price)
            assertFalse(pack.onSale)
            assertNull(pack.eraId)
        }
    }

    @Test fun worldHasTheEraAndItsPonte() {
        assertEquals(1, ShopCatalogue.worldSkus.size)
        val world = ShopCatalogue.world(volteria)!!
        assertEquals(SkuKind.WORLD, world.kind)
        assertEquals(listOf(WorldGrant(volteria), CardGrant(CardAbilityId.ALVORADA_DUPLA)), world.grants)
        val eraPontes = AchievementCatalogue.eraCards(volteria).filter { it in CollectionCatalogue.collectibleBridgeAbilities }
        assertEquals(eraPontes.map { CardGrant(it) }, world.grants.filterIsInstance<CardGrant>())
        assertEquals(SkuPrice.RealMoney(null), world.price)
        assertFalse(world.onSale)
        assertFalse(ShopCatalogue.isWorldOnSale(volteria))
        assertNull("a era base não tem mundo à venda", ShopCatalogue.world(EraCatalogue.PRESENTE))
    }

    @Test fun everyGrantIsListedInTheContents() {
        for (sku in ShopCatalogue.skus) for (g in sku.grants) {
            val shown = when (g) {
                is CardGrant -> RulesetCatalogue.cardDefinitionOrNull(g.cardId)!!.namePt
                is WorldGrant -> ShopCatalogue.eraNamePt(g.eraId)
            }
            assertTrue("${sku.id}: \"$shown\" fora de \"${sku.contentsPt}\"", shown in sku.contentsPt)
        }
    }

    @Test fun chargeForReadsTodaysPrice() {
        val fresh = PlayerCollection(diamonds = 0)
        val corte = ShopCatalogue.forCard(CardAbilityId.CORTE_SOLAR)!!
        assertEquals(fresh.nextPriceFor(CardAbilityId.CORTE_SOLAR), corte.chargeFor(fresh))
        assertEquals(CollectionCatalogue.FIRST_PURCHASE_PRICE, corte.chargeFor(fresh))
        val veteran = fresh.copy(purchaseIds = setOf("p0"))
        assertEquals(CollectionCatalogue.CARD_PRICE, corte.chargeFor(veteran))
        // Fora da venda, pacote e mundo: não se compram com Diamantes.
        assertNull(ShopCatalogue.forCard(CardAbilityId.RUNA_DA_FISSURA)!!.chargeFor(fresh))
        assertNull(ShopCatalogue.forCard(CardAbilityId.CANHAO_DE_FORJA)!!.chargeFor(fresh))
        assertNull(ShopCatalogue.pack(volteria, HeroId.RHEN)!!.chargeFor(fresh))
        assertNull(ShopCatalogue.world(volteria)!!.chargeFor(fresh))
    }

    @Test fun missingGrantsOfPackAndWorld() {
        val rhenPack = ShopCatalogue.pack(volteria, HeroId.RHEN)!!
        val world = ShopCatalogue.world(volteria)!!
        val fresh = CollectionEntitlements(PlayerCollection())
        assertEquals(rhenPack.grants, ShopCatalogue.missingGrants(rhenPack, fresh))
        assertEquals(world.grants, ShopCatalogue.missingGrants(world, fresh))
        assertTrue(ShopCatalogue.fullPriceApplies(rhenPack, fresh))

        // Posse parcial: falta só o resto, e o preço cheio deixa de valer (B6.2, revisão GD 03/11).
        val one = CollectionEntitlements(PlayerCollection().unlock(CardAbilityId.CANHAO_DE_FORJA))
        assertEquals(rhenPack.grants - CardGrant(CardAbilityId.CANHAO_DE_FORJA), ShopCatalogue.missingGrants(rhenPack, one))
        assertFalse(ShopCatalogue.fullPriceApplies(rhenPack, one))

        // Tudo do pacote: nada falta (= já possuído).
        var all = PlayerCollection()
        for (g in rhenPack.grants) all = all.unlock((g as CardGrant).cardId)
        assertTrue(ShopCatalogue.missingGrants(rhenPack, CollectionEntitlements(all)).isEmpty())

        // Mundo: Voltéria liberada pelas regras de hoje (piloto) mais a Alvorada Dupla possuída = nada falta.
        val pilot = PlayerCollection(redeemedAchievementKeys = setOf(AchievementCatalogue.volteriaUnlockKey))
        assertEquals(listOf<Grant>(CardGrant(CardAbilityId.ALVORADA_DUPLA)), ShopCatalogue.missingGrants(world, CollectionEntitlements(pilot)))
        assertTrue(ShopCatalogue.missingGrants(world, CollectionEntitlements(pilot.unlock(CardAbilityId.ALVORADA_DUPLA))).isEmpty())
    }

    /**
     * B6.7: nenhuma função de `main` monta um Sku fora do catálogo nem liga `onSale`. O construtor e o `copy` são internos ao core; aqui
     * se confere que, dentro do core e do app, só o ShopCatalogue chama o construtor e que ninguém escreve `onSale = true`.
     */
    @Test fun onlyTheCatalogueBuildsSkus() {
        val construct = Regex("""\bSku\(""")
        val turnOn = Regex("""onSale\s*=\s*true""")
        val files = mainSources()
        assertTrue("fontes de main não encontradas", files.any { it.name == "ShopCatalogue.kt" })
        for (f in files) {
            val text = f.readText()
            if (f.name != "ShopCatalogue.kt") assertNull("${f.path} constrói um Sku", construct.find(text))
            assertNull("${f.path} liga onSale", turnOn.find(text))
        }
    }

    /**
     * B6.4 (c) e B6.6: em `main`, só o próprio PlayerCollection chama `unlock()` (posse sem débito) e a assinatura antiga
     * `purchase(cardId, purchaseId, price)` (preço do chamador, 0 incluído, sem PurchaseRecord). Fora dele, toda chamada `purchase(` passa
     * um `SkuId` (`ShopCatalogue.cardSkuId(...)`, `SkuId(...)` ou um valor `skuId`) ou é uma das fachadas do app que compram pelo `Sku`
     * (`ShopPricing.purchase`, `economy.purchase` do ProfileEconomy). Uma chamada nova que não se encaixe falha aqui e pede revisão.
     */
    @Test fun onlyPlayerCollectionUnlocksOrBuysByCard() {
        val unlockCall = Regex("""(?<!fun )\bunlock\(""")
        val purchaseCall = Regex("""(?:(\w+)\s*\.\s*)?(?<!fun )\bpurchase\(\s*([^,)]*)""")
        val appFacades = setOf("ShopPricing", "economy")
        fun passesSkuId(arg: String) =
            arg.startsWith("ShopCatalogue.cardSkuId(") || arg.startsWith("SkuId(") || arg.contains("skuId", ignoreCase = true)
        val files = mainSources()
        assertTrue("fontes de main não encontradas", files.any { it.name == "PlayerCollection.kt" })
        for (f in files.filter { it.name != "PlayerCollection.kt" }) {
            val text = f.readText()
            assertNull("${f.path} chama unlock()", unlockCall.find(text)?.value)
            for (m in purchaseCall.findAll(text)) {
                val receiver = m.groupValues[1]
                val firstArg = m.groupValues[2].trim()
                assertTrue("${f.path} compra por carta fora do Sku: ${m.value}", receiver in appFacades || passesSkuId(firstArg))
            }
        }
    }

    companion object {
        /** Os .kt de `main` do core e do app (o diretório de trabalho do teste é `android/core`, ou a raiz). */
        fun mainSources(): List<File> {
            val roots = listOf(
                "src/main/kotlin", "../app/src/main/kotlin",
                "core/src/main/kotlin", "app/src/main/kotlin",
                "android/core/src/main/kotlin", "android/app/src/main/kotlin"
            ).map { File(it) }.filter { it.isDirectory }
            return roots.flatMap { r -> r.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList() }.distinctBy { it.canonicalPath }
        }
    }
}

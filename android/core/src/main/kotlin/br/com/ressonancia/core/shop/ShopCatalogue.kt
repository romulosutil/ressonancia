package br.com.ressonancia.core.shop

import br.com.ressonancia.core.collection.EntitlementStore
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.HeroId

/**
 * A vitrine do jogo (B6.2), pura e derivada do catálogo central: não tem lista própria de cartas nem número próprio. Cada carta
 * colecionável ([CollectionCatalogue.collectibleAbilities] e [CollectionCatalogue.collectibleBridgeAbilities]) vira um `Sku`
 * [SkuKind.CARD] a [CollectionCatalogue.CARD_PRICE], à venda só quando [CollectionCatalogue.isForSale]. Cada era além da base com cartas
 * próprias ganha, só como dado (moeda real, preço T, cobrança F, [Sku.onSale] falso), um pacote temático por herói com exatamente as cartas
 * dele na era e um `Sku` [SkuKind.WORLD] com a era e as Pontes dela (vitrine de cartas-mundos §6.1). Variante visual, personagem,
 * cosmético e Narrador não têm `Sku` (F).
 */
object ShopCatalogue {
    const val CARD_PREFIX = "card:"
    const val PACK_PREFIX = "pack:"
    const val WORLD_PREFIX = "world:"
    private const val ID_SEPARATOR = ":"

    /** A era que todo perfil já tem ([br.com.ressonancia.core.collection.EntitlementSource.BASE]); não tem pacote nem mundo à venda. */
    const val BASE_ERA = EraCatalogue.PRESENTE

    /** Nomes das eras nos textos da vitrine (Voltéria é um futuro de Solvarra, não outro mundo: eras §1, item 3). */
    const val ERA_NAME_PRESENTE_PT = "Presente"
    const val ERA_NAME_VOLTERIA_PT = "Voltéria"
    private const val PACK_NAME_LINK_PT = " em "
    private const val CONTENTS_LEAD_PT = ": "
    private const val CONTENTS_SEPARATOR_PT = ", "
    private const val WORLD_ERA_LEAD_PT = "acesso à era "

    fun cardSkuId(cardId: CardAbilityId): SkuId = SkuId(CARD_PREFIX + cardId.code)

    fun packSkuId(eraId: String, hero: HeroId): SkuId = SkuId(PACK_PREFIX + eraId + ID_SEPARATOR + hero.name.lowercase())

    const val TECHNIQUE_LINE_ID: String = "tecnicas"

    fun techniquePackSkuId(packId: String): SkuId = SkuId(PACK_PREFIX + TECHNIQUE_LINE_ID + ID_SEPARATOR + packId)

    fun worldSkuId(eraId: String): SkuId = SkuId(WORLD_PREFIX + eraId)

    /** O nome da era [eraId] nos textos da vitrine; o próprio id para uma era sem nome registrado. */
    fun eraNamePt(eraId: String): String = when (eraId) {
        EraCatalogue.PRESENTE -> ERA_NAME_PRESENTE_PT
        EraCatalogue.FUTURO_VOLTERIA -> ERA_NAME_VOLTERIA_PT
        else -> eraId
    }

    private fun cardNamePt(cardId: CardAbilityId): String = RulesetCatalogue.cardDefinitionOrNull(cardId)?.namePt ?: cardId.code

    private fun eraOfCard(cardId: CardAbilityId): String? {
        val def = RulesetCatalogue.cardDefinitionOrNull(cardId) ?: return BASE_ERA
        return if (def.lineId != null) def.eraId else def.eraId ?: BASE_ERA
    }

    private fun cardSku(cardId: CardAbilityId): Sku = Sku(
        id = cardSkuId(cardId),
        kind = SkuKind.CARD,
        grants = listOf(CardGrant(cardId)),
        price = SkuPrice.Diamonds(CollectionCatalogue.CARD_PRICE),
        eraId = eraOfCard(cardId),
        contentsPt = cardNamePt(cardId),
        onSale = CollectionCatalogue.isForSale(cardId)
    )

    /** As eras além da base que têm cartas próprias no catálogo (hoje só Voltéria), na ordem da linha do tempo. */
    private val sellableEras: List<String> =
        EraCatalogue.eras.sortedBy { it.order }.map { it.id }.filter { it != BASE_ERA && AchievementCatalogue.eraCards(it).isNotEmpty() }

    private fun packSku(eraId: String, hero: HeroId, cards: List<CardAbilityId>): Sku = Sku(
        id = packSkuId(eraId, hero),
        kind = SkuKind.THEME_PACK,
        grants = cards.map { CardGrant(it) },
        price = SkuPrice.RealMoney(null),
        eraId = eraId,
        contentsPt = hero.displayName + PACK_NAME_LINK_PT + eraNamePt(eraId) + CONTENTS_LEAD_PT + cards.joinToString(CONTENTS_SEPARATOR_PT) { cardNamePt(it) },
        onSale = false
    )

    private fun worldSku(eraId: String, bridges: List<CardAbilityId>): Sku = Sku(
        id = worldSkuId(eraId),
        kind = SkuKind.WORLD,
        grants = listOf<Grant>(WorldGrant(eraId)) + bridges.map { CardGrant(it) },
        price = SkuPrice.RealMoney(null),
        eraId = eraId,
        contentsPt = eraNamePt(eraId) + CONTENTS_LEAD_PT + (listOf(WORLD_ERA_LEAD_PT + eraNamePt(eraId)) + bridges.map { cardNamePt(it) })
            .joinToString(CONTENTS_SEPARATOR_PT),
        onSale = false
    )

    /** Um `Sku` [SkuKind.CARD] por carta colecionável (era ou linha Técnicas), na ordem do catálogo. */
    val cardSkus: List<Sku> =
        (
            HeroId.entries.flatMap { CollectionCatalogue.collectibleAbilities(it) } +
                CollectionCatalogue.collectibleBridgeAbilities +
                HeroId.entries.flatMap { CollectionCatalogue.j4TechniqueAbilities(it) }
            ).map { cardSku(it) }

    /**
     * Os pacotes temáticos: por era vendável e por herói (Voltéria), mais os 6 pacotes da linha Técnicas (3 cartas do mesmo herói cada).
     * Uma Ponte da era (sem dono) não entra em pacote de herói: ela vem com o mundo.
     */
    val packSkus: List<Sku> = sellableEras.flatMap { era ->
        val cards = AchievementCatalogue.eraCards(era)
        HeroId.entries.mapNotNull { hero ->
            cards.filter { CollectionCatalogue.ownerOf(it) == hero }.takeIf { it.isNotEmpty() }?.let { packSku(era, hero, it) }
        }
    } + CollectionCatalogue.j4TechniquePacks.map { pack ->
        val listPt = pack.abilities.joinToString(", ") { cardNamePt(it) }
        Sku(
            id = techniquePackSkuId(pack.packId),
            kind = SkuKind.THEME_PACK,
            grants = pack.abilities.map { CardGrant(it) },
            price = SkuPrice.RealMoney(null),
            eraId = null,
            contentsPt = "Pacote ${pack.namePt} (${pack.heroId.displayName}): $listPt.",
            onSale = false
        )
    }

    /** O mundo de cada era vendável: o [WorldGrant] da era e as Pontes dela (B6.2 c, revisão GD 03/11). */
    val worldSkus: List<Sku> = sellableEras.map { era ->
        worldSku(era, AchievementCatalogue.eraCards(era).filter { it in CollectionCatalogue.collectibleBridgeAbilities })
    }

    /** Toda a vitrine: cartas, pacotes, mundos. */
    val skus: List<Sku> = cardSkus + packSkus + worldSkus

    private val byIdIndex: Map<SkuId, Sku> = skus.associateBy { it.id }

    init {
        require(byIdIndex.size == skus.size) { "Id de Sku repetido no catálogo." }
    }

    fun byId(id: SkuId): Sku? = byIdIndex[id]

    /** O `Sku` [SkuKind.CARD] de [cardId], ou null (carta base ou Ponte base: nunca vendidas). */
    fun forCard(cardId: CardAbilityId): Sku? = byIdIndex[cardSkuId(cardId)]

    /** O `Sku` [SkuKind.WORLD] de [eraId], ou null (a era base, ou uma era sem cartas próprias). */
    fun world(eraId: String): Sku? = byIdIndex[worldSkuId(eraId)]

    /** O pacote de [hero] na era [eraId], ou null. */
    fun pack(eraId: String, hero: HeroId): Sku? = byIdIndex[packSkuId(eraId, hero)]

    fun techniquePack(packId: String): Sku? = byIdIndex[techniquePackSkuId(packId)]

    /**
     * Preço proporcional em Diamantes de um pacote de técnicas J.4 (`60 ◆` cheio = `20 ◆` por carta faltante).
     * Cartas já possuídas abatem o preço automaticamente; retorna `null` se o pacote não existir ou `0` se todas já forem possuídas.
     */
    fun diamondBundlePrice(packId: String, collection: br.com.ressonancia.core.collection.PlayerCollection): Int? {
        val pack = CollectionCatalogue.j4TechniquePacks.firstOrNull { it.packId == packId } ?: return null
        val missing = pack.abilities.count { !collection.isUnlocked(it) }
        if (missing == 0) return 0
        return missing * br.com.ressonancia.core.content.MetaEconomyCatalogue.TECHNIQUE_BUNDLE_PER_MISSING_DIAMONDS
    }

    /** True quando o mundo de [eraId] está à venda (nunca nesta versão: preço T, cobrança F). */
    fun isWorldOnSale(eraId: String): Boolean = world(eraId)?.onSale == true

    /** O que [sku] ainda daria a quem tem [entitlements] ("o pacote cobra só o que falta", cartas-mundos §6.1), na ordem do `Sku`. */
    fun missingGrants(sku: Sku, entitlements: EntitlementStore): List<Grant> = sku.grants.filterNot { entitlements.owns(it) }

    /**
     * Regra para quando houver venda (B6.2, revisão GD 03/11): [missingGrants] vazio = já possuído; enquanto o preço proporcional for F, um
     * `Sku` com posse parcial não pode ser vendido pelo preço cheio. True só quando nada de [sku] é possuído ainda.
     */
    fun fullPriceApplies(sku: Sku, entitlements: EntitlementStore): Boolean = missingGrants(sku, entitlements).size == sku.grants.size
}

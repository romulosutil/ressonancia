package br.com.ressonancia.core.collection

import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardType
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.shop.CardGrant
import br.com.ressonancia.core.shop.Grant
import br.com.ressonancia.core.shop.ShopCatalogue
import br.com.ressonancia.core.shop.WorldGrant

/**
 * A posse do perfil, derivada da [collection] salva (B6.4), sem nada gravado além do que já existe:
 * - carta inicial do herói ou a Ponte base → [EntitlementSource.BASE];
 * - carta em [PlayerCollection.unlocked] → [EntitlementSource.DIAMONDS], com o `purchaseId` do [PurchaseRecord] do `Sku` dela, ou
 *   `legacy:{code}` quando a compra é de antes da Etapa 6 (ou um APK anterior apagou o registro). Um registro sem a carta em `unlocked`
 *   (órfão, [orphanRecords]) não dá direito;
 * - a era base → [EntitlementSource.BASE]; Voltéria → [EntitlementSource.PILOT] quando liberada pelas regras de hoje (o final do Presente
 *   resgatado, ou [playtestRulesEnabled]) e enquanto o mundo dela não estiver à venda. O piloto nunca é gravado: quando o mundo for
 *   vendido, ele deixa de ser fonte pelo catálogo.
 *
 * Nunca devolve [EntitlementSource.LOAN] (o empréstimo é da jornada: [JourneyEntitlements]) nem [EntitlementSource.PILOT] para carta.
 * A checagem "já possuída" da compra e o "Na coleção · 3 cópias" leem só daqui (B6.5 b).
 */
class CollectionEntitlements internal constructor(
    val collection: PlayerCollection,
    private val playtestRulesEnabled: Boolean,
    /** Se o mundo de uma era está à venda ([ShopCatalogue.isWorldOnSale]); um teste injeta outro valor para provar a regra (a) da B6.4. */
    private val worldOnSale: (String) -> Boolean,
    private val config: RulesetConfig?
) : EntitlementStore {

    internal constructor(
        collection: PlayerCollection,
        playtestRulesEnabled: Boolean,
        worldOnSale: (String) -> Boolean
    ) : this(collection, playtestRulesEnabled, worldOnSale, null)

    constructor(collection: PlayerCollection, playtestRulesEnabled: Boolean = false) :
        this(collection, playtestRulesEnabled, ShopCatalogue::isWorldOnSale, null)

    companion object {
        /** O `purchaseId` de uma carta comprada sem [PurchaseRecord]: `legacy:{code}`. */
        const val LEGACY_PURCHASE_PREFIX = "legacy:"

        /** 0.7.0 (B4): cria direitos do perfil considerando o kit base de [config], sem alterar os construtores originais. */
        fun withConfig(
            collection: PlayerCollection,
            config: RulesetConfig?,
            playtestRulesEnabled: Boolean = false
        ): CollectionEntitlements = CollectionEntitlements(collection, playtestRulesEnabled, ShopCatalogue::isWorldOnSale, config)

        /** True quando [cardId] é de todo perfil: a base de um herói ou uma Ponte fora das colecionáveis (a Ponte Flamejante). */
        fun isBaseCard(cardId: CardAbilityId): Boolean {
            if (RulesetCatalogue.cardDefinitionOrNull(cardId)?.cardType == CardType.BRIDGE) return cardId !in CollectionCatalogue.collectibleBridgeAbilities
            return HeroId.entries.any { cardId in CollectionCatalogue.baseAbilities(it) }
        }

        /** B4 (0.7.0): inclui o kit base do [config] (no J.4, direito derivado e nunca gravado no save). */
        fun isBaseCard(cardId: CardAbilityId, config: RulesetConfig?): Boolean =
            isBaseCard(cardId) || (config != null && HeroId.entries.any { cardId in CollectionCatalogue.baseAbilities(it, config) })
    }

    override fun sourceOf(grant: Grant): EntitlementSource? = when (grant) {
        is CardGrant -> cardSource(grant.cardId)
        is WorldGrant -> worldSource(grant.eraId)
    }

    override fun entitlementOf(grant: Grant): Entitlement? {
        val source = sourceOf(grant) ?: return null
        val purchaseId = if (source == EntitlementSource.DIAMONDS && grant is CardGrant) purchaseIdOf(grant.cardId) else null
        return Entitlement(grant, source, purchaseId)
    }

    /** O mesmo conjunto que [PlayerCollection.unlockedFor] (e, quando [config] estiver presente, o kit base derivado do ruleset). */
    override fun ownedCards(hero: HeroId): Set<CardAbilityId> =
        if (config?.baseKitJ4 == true) collection.unlockedFor(hero) + CollectionCatalogue.baseAbilities(hero, config)
        else collection.unlockedFor(hero)

    /** Os registros de compra cuja carta não está em `unlocked`: não dão direito, só aparecem no relatório. */
    fun orphanRecords(): List<PurchaseRecord> = collection.purchases.filter { r ->
        val card = ShopCatalogue.byId(r.skuId)?.cardId
        card == null || cardSource(card) != EntitlementSource.DIAMONDS
    }

    private fun cardSource(cardId: CardAbilityId): EntitlementSource? = when {
        isBaseCard(cardId, config) -> EntitlementSource.BASE
        collection.isUnlocked(cardId) -> EntitlementSource.DIAMONDS
        else -> null
    }

    private fun purchaseIdOf(cardId: CardAbilityId): String {
        val skuId = ShopCatalogue.cardSkuId(cardId)
        return collection.purchases.firstOrNull { it.skuId == skuId }?.purchaseId ?: (LEGACY_PURCHASE_PREFIX + cardId.code)
    }

    private fun worldSource(eraId: String): EntitlementSource? = when {
        eraId == ShopCatalogue.BASE_ERA -> EntitlementSource.BASE
        !worldOnSale(eraId) && unlockedByTodaysRules(eraId) -> EntitlementSource.PILOT
        else -> null
    }

    /** B4.2 (a regra de `VolteriaAccess` no app): Voltéria abre para quem resgatou o final do Presente, ou com "Regras de teste". */
    private fun unlockedByTodaysRules(eraId: String): Boolean =
        eraId == EraCatalogue.FUTURO_VOLTERIA && (playtestRulesEnabled || collection.isRedeemed(AchievementCatalogue.volteriaUnlockKey))
}

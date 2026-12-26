@file:OptIn(ExperimentalSerializationApi::class)

package br.com.ressonancia.core.collection

import br.com.ressonancia.core.content.Achievement
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckRules
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.EraPayability
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardType
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyRewardEvent
import br.com.ressonancia.core.shop.ShopCatalogue
import br.com.ressonancia.core.shop.SkuId
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

enum class PurchaseStatus {
    /** Bought now: Diamantes charged, card unlocked, [PurchaseOutcome.collection] is the new state. */
    PURCHASED,
    /** The same purchase id was already processed: nothing changes (a retried tap / replayed write). */
    ALREADY_PROCESSED,
    /** Not enough Diamantes: nothing changes. */
    INSUFFICIENT_DIAMONDS,
    /** The card is already unlocked: nothing changes, nothing is charged. */
    ALREADY_OWNED,
    /** Base card, Ponte or unknown: not for sale. */
    NOT_FOR_SALE
}

data class PurchaseOutcome(val collection: PlayerCollection, val status: PurchaseStatus, val charged: Int)

/**
 * What a reward event is worth for this profile (eras-e-economia §2): its [achievement] (null = no key, it never pays) and whether the
 * profile already redeemed it. The same value drives the payment and the UI ("descoberta nova" / "já descoberto").
 */
data class Discovery(
    val achievement: Achievement?,
    val alreadyRedeemed: Boolean,
    /** False when the achievement's era pays nothing (B4.3: Voltéria in pilot; [AchievementCatalogue.isPayable]). */
    val eraPays: Boolean = achievement != null && AchievementCatalogue.isPayable(achievement)
) {

    /** Diamantes this event would pay now: the achievement's amount if it is new and its era pays, else 0. */
    val payable: Int get() = if (achievement == null || alreadyRedeemed || !eraPays) 0 else achievement.amount
}

/** [granted] is 0 when the event has no key or its key was already redeemed (idempotent). */
data class DiscoveryOutcome(val collection: PlayerCollection, val achievement: Achievement?, val granted: Int)

/** Result of a list of reward events: the new collection, the Diamantes of this call and the events that redeemed a key now (in order). */
data class DiscoveryBatch(val collection: PlayerCollection, val granted: Int, val paid: List<Pair<JourneyRewardEvent, Achievement>>)

/**
 * The ledger line a key credit writes (B5.13), in the app's shape: [entryId] = the achievement key (the same id the fight's payment writes,
 * so the app's append-once never keeps two lines for one key), [amount] in Diamantes and [reason] (`{kind}·codex`).
 */
data class RedemptionLine(val entryId: String, val amount: Int, val reason: String)

/** One key credit: the new collection, the achievement (null = unknown key), the Diamantes granted now and the ledger line (null when 0). */
data class KeyRedemption(val collection: PlayerCollection, val achievement: Achievement?, val granted: Int, val line: RedemptionLine?)

/** A batch of key credits ([PlayerCollection.redeemKeys]): the new collection, the Diamantes of this call and one line per key paid now. */
data class KeyRedemptionBatch(val collection: PlayerCollection, val granted: Int, val lines: List<RedemptionLine>)

/**
 * Profile of the device (jornada-0.3.0 section 1.5): unlocked cards, Diamantes and the last deck of each hero. Pure and
 * serializable; the app persists it in its own file, never inside the adventure save. Every operation returns a new value and is
 * deterministic.
 *
 * - [redeemedAchievementKeys]: achievement keys already paid ([AchievementCatalogue]); a key pays once per profile, whatever journey,
 *   attempt or device (local or remote id) brings it. Kept in ascending order (normalized on insertion) so the file is deterministic.
 * - [legacyRedeemedIds]: v1 victory ids with no achievement key (ex.: the classic adventure's `{combatId}:{attemptId}`), kept only for
 *   the audit; they never pay. Ascending order.
 * - [purchaseIds]: purchases already processed (a retried confirmation never charges twice).
 * - [purchases]: B6.4, one [PurchaseRecord] per purchase made through the `Sku` ([purchase] by [SkuId]), in purchase order. It is an
 *   addition: [unlocked] stays the truth of ownership ([CollectionEntitlements] derives the rights), so an older APK that rewrites the file
 *   without this field loses only the records, never a card. [EncodeDefault] NEVER keeps it out of the file while empty: a dev.5 profile
 *   and one with no purchase by `Sku` serialize byte-identical to before.
 */
@Serializable
data class PlayerCollection(
    val unlocked: Map<HeroId, Set<CardAbilityId>> = CollectionCatalogue.initialUnlocked,
    val diamonds: Int = 0,
    val lastDeck: Map<HeroId, List<CardAbilityId>> = emptyMap(),
    val redeemedAchievementKeys: Set<String> = emptySet(),
    val legacyRedeemedIds: Set<String> = emptySet(),
    val purchaseIds: Set<String> = emptySet(),
    val lastBridge: CardAbilityId = CardAbilityId.PONTE_FLAMEJANTE,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val purchases: List<PurchaseRecord> = emptyList(),
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val meta: MetaProgressionState = MetaProgressionState()
) {
    init {
        require(diamonds >= 0) { "Diamantes não podem ser negativos ($diamonds)." }
    }

    companion object {
        /** The reason of a key credit's ledger line: `{kind}·codex` ([redeemKey]). */
        const val REDEMPTION_REASON_SEPARATOR = "·"
        const val REDEMPTION_REASON_CODEX = "codex"
    }

    /** Unlocked abilities of [heroId]: the base three are always included, even in a hand-edited profile. */
    fun unlockedFor(heroId: HeroId): Set<CardAbilityId> =
        CollectionCatalogue.baseAbilities(heroId).toSet() + (unlocked[heroId] ?: emptySet())

    /** Unlocked abilities of [heroId] under [config] (includes the ruleset's derived base kit, e.g. J.4). */
    fun unlockedFor(heroId: HeroId, config: RulesetConfig): Set<CardAbilityId> =
        CollectionCatalogue.baseAbilities(heroId, config).toSet() + (unlocked[heroId] ?: emptySet())

    fun isUnlocked(abilityId: CardAbilityId): Boolean {
        if (RulesetCatalogue.cardDefinitionOrNull(abilityId)?.cardType == CardType.BRIDGE) {
            // A Ponte has no owner: the base one is always unlocked, a collectible one once either hero bought it.
            return abilityId !in CollectionCatalogue.collectibleBridgeAbilities || unlocked.values.any { abilityId in it }
        }
        val owner = CollectionCatalogue.ownerOf(abilityId) ?: return false
        return abilityId in unlockedFor(owner)
    }

    /** True when the achievement [key] was already paid to this profile. */
    fun isRedeemed(key: String): Boolean = key in redeemedAchievementKeys

    /**
     * What [event] of a journey of [definition] is worth now (the one function the payment and the UI use). [payability]: which eras pay
     * (the catalogue's; a test injects another table, B5.13).
     */
    fun discoveryOf(event: JourneyRewardEvent, definition: JourneyDefinition, payability: EraPayability = EraCatalogue.payability): Discovery {
        val achievement = AchievementCatalogue.keyFor(event, definition)
        return Discovery(achievement, achievement != null && isRedeemed(achievement.key), achievement != null && AchievementCatalogue.isPayable(achievement, payability))
    }

    /**
     * Pays [event] once per achievement key: a new key adds its amount and is recorded; a key already redeemed, an event with no key or a
     * key of an era that pays nothing (B4.3: never recorded in [redeemedAchievementKeys] either) leaves the collection unchanged with
     * `granted = 0`.
     */
    fun grantDiscovery(event: JourneyRewardEvent, definition: JourneyDefinition, payability: EraPayability = EraCatalogue.payability): DiscoveryOutcome {
        val d = discoveryOf(event, definition, payability)
        val achievement = d.achievement
        if (achievement == null || d.alreadyRedeemed || !d.eraPays) return DiscoveryOutcome(this, achievement, 0)
        val redeemed = (redeemedAchievementKeys + achievement.key).sorted().toSet()
        return DiscoveryOutcome(copy(diamonds = diamonds + achievement.amount, redeemedAchievementKeys = redeemed), achievement, achievement.amount)
    }

    /**
     * Applies the reward events of a journey ([br.com.ressonancia.core.model.AdventureState.journey] `rewardEvents`) in order. Safe to call
     * with the whole list every time the adventure is saved or resumed: a key already redeemed pays 0, and two events of the list that map
     * to the same key pay once. [definition] defaults to the first world (the only one; remote rooms play it too).
     */
    fun applyRewardEvents(
        events: List<JourneyRewardEvent>,
        definition: JourneyDefinition = JourneyCatalogue.world1,
        payability: EraPayability = EraCatalogue.payability
    ): DiscoveryBatch {
        var collection = this
        var granted = 0
        val paid = mutableListOf<Pair<JourneyRewardEvent, Achievement>>()
        for (e in events) {
            val one = collection.grantDiscovery(e, definition, payability)
            if (one.granted > 0 || one.collection != collection) paid += e to one.achievement!!
            collection = one.collection
            granted += one.granted
        }
        return DiscoveryBatch(collection, granted, paid)
    }

    /**
     * B5.13: credits achievement [key] by key, in one pure step: when it is a route or scene key of the catalogue
     * ([AchievementCatalogue.byKey], `kind` not null: the one-off feats keep their own path in the app), its era pays ([payability]), its
     * value is > 0 and it is not redeemed yet, the Diamantes are added, the key goes to [redeemedAchievementKeys] (the same mark the fight's
     * payment, [grantDiscovery], writes and reads, so "fight then credit" and "credit then fight" pay once) and the ledger line comes back
     * with `entryId` = the key. Anything else (unknown key, era that does not pay, visit mark worth 0, key already redeemed) returns this
     * collection unchanged with `granted = 0` and no line. Idempotent: the second call finds the key redeemed. This is the retroactive
     * credit of the pilot (D5: the keys already in the codex pay once when the era becomes payable) and the permanent way the echo SCENE
     * keys get paid (no reward event pays them).
     */
    fun redeemKey(key: String, payability: EraPayability = EraCatalogue.payability): KeyRedemption {
        val achievement = AchievementCatalogue.byKey(key)
        if (achievement?.kind == null || achievement.amount <= 0 || isRedeemed(key) || !AchievementCatalogue.isPayable(achievement, payability)) {
            return KeyRedemption(this, achievement, 0, null)
        }
        val redeemed = (redeemedAchievementKeys + key).sorted().toSet()
        val line = RedemptionLine(key, achievement.amount, "${achievement.kind.name}$REDEMPTION_REASON_SEPARATOR$REDEMPTION_REASON_CODEX")
        return KeyRedemption(copy(diamonds = diamonds + achievement.amount, redeemedAchievementKeys = redeemed), achievement, achievement.amount, line)
    }

    /** [redeemKey] for each of [keys] in order (the codex's seen keys): one line per key paid now; a repeated key pays once. */
    fun redeemKeys(keys: Collection<String>, payability: EraPayability = EraCatalogue.payability): KeyRedemptionBatch {
        var collection = this
        var granted = 0
        val lines = mutableListOf<RedemptionLine>()
        for (k in keys) {
            val one = collection.redeemKey(k, payability)
            one.line?.let { lines += it }
            collection = one.collection
            granted += one.granted
        }
        return KeyRedemptionBatch(collection, granted, lines)
    }

    /**
     * The price the shop should show for [cardId] right now: [CollectionCatalogue.FIRST_PURCHASE_PRICE] while this profile has not
     * bought anything yet, [CollectionCatalogue.CARD_PRICE] afterwards; null when the card is not for sale. The `Sku` overload
     * `purchase(skuId, purchaseId)` (B6.6, the shop's path) charges it through [br.com.ressonancia.core.shop.Sku.chargeFor]; only the old
     * signature `purchase(cardId, purchaseId, price)` does NOT apply it by itself (a caller that passes no price pays
     * [CollectionCatalogue.priceOf]).
     */
    fun nextPriceFor(cardId: CardAbilityId): Int? {
        val regular = CollectionCatalogue.priceOf(cardId) ?: return null
        return if (purchaseIds.isEmpty()) minOf(CollectionCatalogue.FIRST_PURCHASE_PRICE, regular) else regular
    }

    /**
     * Buys [cardId] for [price] (default: the catalogue price). Idempotent by [purchaseId]; never lets the balance go below zero; a
     * card already unlocked is never charged. The purchase id is recorded only when the purchase happens. A card that is not
     * collectible is never for sale, whatever [price] says. [price] must not be negative.
     *
     * B6.6: the old signature, kept with the same result. It takes the price from the caller (0 included) and writes no
     * [PurchaseRecord], so in `main` only the `Sku` overload below calls it; it stays public for the tests. A new caller in `main` would
     * sell a card at any price outside the [ShopCatalogue] (`ShopCatalogueTest.onlyPlayerCollectionUnlocksOrBuysByCard` checks it).
     */
    fun purchase(cardId: CardAbilityId, purchaseId: String, price: Int? = CollectionCatalogue.priceOf(cardId)): PurchaseOutcome {
        require(price == null || price >= 0) { "Preço negativo: $price." }
        if (purchaseId in purchaseIds) return PurchaseOutcome(this, PurchaseStatus.ALREADY_PROCESSED, 0)
        if (CollectionCatalogue.priceOf(cardId) == null || price == null) return PurchaseOutcome(this, PurchaseStatus.NOT_FOR_SALE, 0)
        if (isUnlocked(cardId)) return PurchaseOutcome(this, PurchaseStatus.ALREADY_OWNED, 0)
        if (diamonds < price) return PurchaseOutcome(this, PurchaseStatus.INSUFFICIENT_DIAMONDS, 0)
        val bought = unlock(cardId).copy(diamonds = diamonds - price, purchaseIds = purchaseIds + purchaseId)
        return PurchaseOutcome(bought, PurchaseStatus.PURCHASED, price)
    }

    /**
     * B6.6: buys the `Sku` [skuId] of [ShopCatalogue] (only the id: the price and [br.com.ressonancia.core.shop.Sku.onSale] come from the
     * catalogue, never from the caller). Same order of states as [purchase] by card: [PurchaseStatus.ALREADY_PROCESSED] →
     * [PurchaseStatus.NOT_FOR_SALE] (unknown id, real money, not on sale, or a card [CollectionCatalogue.isForSale] refuses) →
     * [PurchaseStatus.ALREADY_OWNED] (read from the collection: a card lent by a journey is still for sale) →
     * [PurchaseStatus.INSUFFICIENT_DIAMONDS]. Charges [br.com.ressonancia.core.shop.Sku.chargeFor] and, in the same new value, unlocks the card,
     * debits it, records [purchaseId] and appends the [PurchaseRecord]. Anything but [PurchaseStatus.PURCHASED] returns this collection
     * unchanged and charges nothing.
     */
    fun purchase(skuId: SkuId, purchaseId: String): PurchaseOutcome {
        if (purchaseId in purchaseIds) return PurchaseOutcome(this, PurchaseStatus.ALREADY_PROCESSED, 0)
        val sku = ShopCatalogue.byId(skuId)
        val cardId = sku?.cardId
        val price = sku?.chargeFor(this)
        if (cardId == null || price == null) return PurchaseOutcome(this, PurchaseStatus.NOT_FOR_SALE, 0)
        val outcome = purchase(cardId, purchaseId, price)
        if (outcome.status != PurchaseStatus.PURCHASED) return outcome
        return outcome.copy(collection = outcome.collection.copy(purchases = purchases + PurchaseRecord(purchaseId, skuId, outcome.charged)))
    }

    /**
     * Compra um pacote de técnicas J.4 com **preço proporcional em Diamantes** (`20 ◆` por carta faltante, `60 ◆` cheio).
     * Idempotente por [purchaseId]; não cobra cartas já possuídas nem permite saldo negativo.
     * Mantém todas as chamadas de [unlock] dentro de [PlayerCollection], respeitando `ShopCatalogueTest`.
     */
    fun purchaseBundleWithDiamonds(packId: String, purchaseId: String): PurchaseOutcome {
        if (purchaseId in purchaseIds) return PurchaseOutcome(this, PurchaseStatus.ALREADY_PROCESSED, 0)
        val pack = CollectionCatalogue.j4TechniquePacks.firstOrNull { it.packId == packId }
            ?: return PurchaseOutcome(this, PurchaseStatus.NOT_FOR_SALE, 0)
        val missing = pack.abilities.filter { !isUnlocked(it) }
        if (missing.isEmpty()) return PurchaseOutcome(this, PurchaseStatus.ALREADY_OWNED, 0)
        val price = ShopCatalogue.diamondBundlePrice(packId, this)
            ?: return PurchaseOutcome(this, PurchaseStatus.NOT_FOR_SALE, 0)
        if (diamonds < price) return PurchaseOutcome(this, PurchaseStatus.INSUFFICIENT_DIAMONDS, 0)
        var updated = this
        for (card in missing) {
            updated = updated.unlock(card)
        }
        val skuId = ShopCatalogue.techniquePackSkuId(packId)
        val finalCollection = updated.copy(
            diamonds = diamonds - price,
            purchaseIds = purchaseIds + purchaseId,
            purchases = purchases + PurchaseRecord(purchaseId, skuId, price)
        )
        return PurchaseOutcome(finalCollection, PurchaseStatus.PURCHASED, price)
    }

    /**
     * Unlocks a collectible card for free (journey choice). Idempotent; base cards and Ponte are ignored. B6.4 (c): public for the app's
     * tests, but in `main` only [purchase] calls it; a new caller would make the card read as "Comprada com Diamantes"
     * ([CollectionEntitlements]) with no debit (`ShopCatalogueTest.onlyPlayerCollectionUnlocksOrBuysByCard` checks it).
     */
    fun unlock(cardId: CardAbilityId): PlayerCollection {
        if (cardId in CollectionCatalogue.collectibleBridgeAbilities) {
            val newUnlocked = unlocked.toMutableMap()
            for (h in HeroId.entries) {
                newUnlocked[h] = unlockedFor(h) + cardId
            }
            return copy(unlocked = newUnlocked)
        }
        val owner = CollectionCatalogue.ownerOf(cardId) ?: return this
        if (cardId in unlockedFor(owner)) return this
        return copy(unlocked = unlocked + (owner to (unlockedFor(owner) + cardId)))
    }

    fun setLastBridge(bridge: CardAbilityId): PlayerCollection {
        require(isUnlocked(bridge)) { "Ponte não desbloqueada: ${bridge.code}" }
        return copy(lastBridge = bridge)
    }

    /** Remembers the deck the hero played with. Throws [IllegalArgumentException] if it is not 3 distinct, unlocked, own abilities. */
    fun setLastDeck(heroId: HeroId, abilities: List<CardAbilityId>, config: RulesetConfig = RulesetCatalogue.localJourneyRuleset): PlayerCollection {
        val errors = validateDeck(heroId, abilities, config)
        require(errors.isEmpty()) { "Deck inválido: " + errors.joinToString(" ") }
        return copy(lastDeck = lastDeck + (heroId to abilities.toList()))
    }

    /** Why [abilities] cannot be played by [heroId] with this collection (empty = ok). */
    fun validateDeck(heroId: HeroId, abilities: List<CardAbilityId>, config: RulesetConfig = RulesetCatalogue.localJourneyRuleset): List<String> =
        DeckRules.validate(heroId, abilities, config, unlockedFor(heroId, config))

    /**
     * The deck a hero starts the deck screen with: the last deck if it is still valid, else the base three. Never throws and
     * never returns a deck that [DeckRules] would refuse.
     */
    fun deckFor(heroId: HeroId, config: RulesetConfig = RulesetCatalogue.localJourneyRuleset): List<CardAbilityId> {
        val last = lastDeck[heroId]
        return if (last != null && validateDeck(heroId, last, config).isEmpty()) last else CollectionCatalogue.baseAbilities(heroId, config)
    }

    /** Both heroes' pre-filled decks, ready to pass as the deck parameter of the combat setup. */
    fun deckSelection(config: RulesetConfig = RulesetCatalogue.localJourneyRuleset): DeckSelection =
        DeckSelection(
            abilities = HeroId.entries.associateWith { deckFor(it, config) },
            bridgeAbility = if (isUnlocked(lastBridge)) lastBridge else CardAbilityId.PONTE_FLAMEJANTE
        )
}

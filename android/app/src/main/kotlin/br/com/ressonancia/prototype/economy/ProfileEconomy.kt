package br.com.ressonancia.prototype.economy

import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.chronicle.PivotWrite
import br.com.ressonancia.core.collection.CollectionEntitlements
import br.com.ressonancia.core.collection.CombatGradeResult
import br.com.ressonancia.core.collection.EntitlementSource
import br.com.ressonancia.core.collection.MetaActionOutcome
import br.com.ressonancia.core.collection.MetaActionStatus
import br.com.ressonancia.core.collection.MetaProgressionEngine
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.collection.PurchaseOutcome
import br.com.ressonancia.core.collection.PurchaseRecord
import br.com.ressonancia.core.collection.PurchaseStatus
import br.com.ressonancia.core.collection.SavedDeckPreset
import br.com.ressonancia.core.wave2.CloudProfileMerger
import br.com.ressonancia.core.wave2.CloudProfilePayload
import br.com.ressonancia.core.wave2.CloudProfileRecord
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.CosmeticSlot
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.EraPayability
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyRewardEvent
import br.com.ressonancia.core.shop.CardGrant
import br.com.ressonancia.core.shop.ShopCatalogue
import br.com.ressonancia.core.shop.Sku
import br.com.ressonancia.core.shop.SkuId
import br.com.ressonancia.prototype.persistence.CollectionProfile
import br.com.ressonancia.prototype.persistence.VictoryProgress
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.LedgerEntry
import br.com.ressonancia.prototype.persistence.LedgerOrigin
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/**
 * Shop facade over the core (B6.6, Etapa 6): a carta é vendida pelo `Sku` `card:{code}` do [ShopCatalogue]. O preço mostrado é
 * [Sku.chargeFor], que lê [PlayerCollection.nextPriceFor] (primeira compra a [CollectionCatalogue.FIRST_PURCHASE_PRICE], depois
 * [CollectionCatalogue.CARD_PRICE]); a compra passa só o id do `Sku` ao core, que resolve o preço e o `onSale` no catálogo e grava o
 * [br.com.ressonancia.core.collection.PurchaseRecord] no mesmo valor do débito e do desbloqueio. Os números ficam só em
 * [CollectionCatalogue]; este objeto guarda os ids das conquistas avulsas.
 */
object ShopPricing {
    // Um id só para cada conquista avulsa: o do catálogo do core (que as conta em P). ShopPricingIdsTest falha se divergirem.
    const val ACHIEVEMENT_FIRST_KAEL_VICTORY = AchievementCatalogue.ONEOFF_FIRST_KAEL_VICTORY
    const val ACHIEVEMENT_FIRST_UNISON = AchievementCatalogue.ONEOFF_FIRST_UNISON

    fun isFirstPurchase(collection: PlayerCollection): Boolean = collection.purchaseIds.isEmpty()

    /** O `Sku` de carta de [cardId] (`card:{code}`), ou null para carta base e Ponte base (nunca vendidas). */
    fun skuOf(cardId: CardAbilityId): Sku? = ShopCatalogue.forCard(cardId)

    /** What [cardId] costs this profile right now, or null when it is not for sale (read from its `Sku`: [Sku.chargeFor]). */
    fun priceOf(collection: PlayerCollection, cardId: CardAbilityId): Int? = skuOf(cardId)?.chargeFor(collection)

    /**
     * Buys [cardId] through its `Sku` id (`card:{code}`, B6.6). The core keeps its own checks, in today's order (replayed id, not for
     * sale, already owned read from the collection, balance), and records the purchase.
     */
    fun purchase(collection: PlayerCollection, cardId: CardAbilityId, purchaseId: String): PurchaseOutcome =
        collection.purchase(ShopCatalogue.cardSkuId(cardId), purchaseId)
}

/** [READ_ONLY]: the collection could not be written this session (see [CollectionRepository.isReadOnly]); nothing was charged. */
enum class ShopStatus { PURCHASED, ALREADY_PROCESSED, INSUFFICIENT_DIAMONDS, ALREADY_OWNED, NOT_FOR_SALE, SAVE_FAILED, READ_ONLY }

/** [balance] is the balance after the call (unchanged unless [status] is PURCHASED). */
data class PurchaseResult(val status: ShopStatus, val charged: Int, val balance: Int)

/** [granted] Diamantes added by this call (0 when everything was already paid); [saved] false when the write failed. */
data class RewardResult(val granted: Int, val saved: Boolean)

/**
 * The device profile in memory plus its commit rule: every change is written atomically first and becomes visible only if the
 * write succeeded (the same debit + unlock + ledger line live in one file, so a crash never splits them). Not thread-safe: call
 * it from the main thread (the ViewModel does).
 */
class ProfileEconomy(
    private val repository: CollectionRepository?,
    initial: CollectionProfile = CollectionProfile(),
    /** Which eras pay Diamantes: the catalogue's ([EraCatalogue.payability]); a test injects Voltéria as paying (B5.13). */
    private val payability: EraPayability = EraCatalogue.payability
) {
    var profile: CollectionProfile = initial
        private set

    val collection: PlayerCollection get() = profile.collection

    /** The repository refuses every write this session (newer file, or an unreadable file that could not be preserved). */
    val isReadOnly: Boolean get() = repository?.isReadOnly == true

    /** Writes first; [profile] changes only when the write succeeded (a read-only repository always fails, touching no file). */
    private fun commit(candidate: CollectionProfile): Boolean {
        if (repository != null && repository.saveAtomic(candidate).isFailure) return false
        profile = candidate
        return true
    }

    private fun List<LedgerEntry>.appendOnce(entry: LedgerEntry): List<LedgerEntry> =
        if (any { it.entryId == entry.entryId }) this else this + entry

    /**
     * Compra [cardId] pelo `Sku` dele ([ShopPricing.purchase]). Um commit só grava o débito, o desbloqueio, o [purchaseId], o
     * [br.com.ressonancia.core.collection.PurchaseRecord] e a linha `shop:{purchaseId}` do livro-razão (inalterada desde a 0.3.0: origem
     * SHOP, `-charged`, motivo `carta:{code}`).
     */
    fun purchase(cardId: CardAbilityId, purchaseId: String): PurchaseResult {
        val before = collection
        val outcome = ShopPricing.purchase(before, cardId, purchaseId)
        val status = when (outcome.status) {
            PurchaseStatus.PURCHASED -> ShopStatus.PURCHASED
            PurchaseStatus.ALREADY_PROCESSED -> ShopStatus.ALREADY_PROCESSED
            PurchaseStatus.INSUFFICIENT_DIAMONDS -> ShopStatus.INSUFFICIENT_DIAMONDS
            PurchaseStatus.ALREADY_OWNED -> ShopStatus.ALREADY_OWNED
            PurchaseStatus.NOT_FOR_SALE -> ShopStatus.NOT_FOR_SALE
        }
        if (status != ShopStatus.PURCHASED) return PurchaseResult(status, 0, before.diamonds)
        val entry = LedgerEntry(EconomyReport.SHOP_ENTRY_PREFIX + purchaseId, LedgerOrigin.SHOP, -outcome.charged,
            EconomyReport.SHOP_REASON_CARD_PREFIX + cardId.code)
        val candidate = profile.copy(collection = outcome.collection, ledger = profile.ledger.appendOnce(entry))
        return if (commit(candidate)) PurchaseResult(ShopStatus.PURCHASED, outcome.charged, candidate.collection.diamonds)
        else PurchaseResult(if (isReadOnly) ShopStatus.READ_ONLY else ShopStatus.SAVE_FAILED, 0, before.diamonds)
    }

    /** Compra proporcional de pacote de técnicas J.4 em Diamantes (20 ◆ por carta faltante), atômica e idempotente. */
    fun purchaseBundle(packId: String, purchaseId: String): PurchaseResult {
        val before = collection
        val outcome = before.purchaseBundleWithDiamonds(packId, purchaseId)
        val status = when (outcome.status) {
            PurchaseStatus.PURCHASED -> ShopStatus.PURCHASED
            PurchaseStatus.ALREADY_PROCESSED -> ShopStatus.ALREADY_PROCESSED
            PurchaseStatus.INSUFFICIENT_DIAMONDS -> ShopStatus.INSUFFICIENT_DIAMONDS
            PurchaseStatus.ALREADY_OWNED -> ShopStatus.ALREADY_OWNED
            PurchaseStatus.NOT_FOR_SALE -> ShopStatus.NOT_FOR_SALE
        }
        if (status != ShopStatus.PURCHASED) return PurchaseResult(status, 0, before.diamonds)
        val entry = LedgerEntry(
            EconomyReport.SHOP_ENTRY_PREFIX + purchaseId,
            LedgerOrigin.SHOP,
            -outcome.charged,
            "pacote:$packId"
        )
        val candidate = profile.copy(collection = outcome.collection, ledger = profile.ledger.appendOnce(entry))
        return if (commit(candidate)) PurchaseResult(ShopStatus.PURCHASED, outcome.charged, candidate.collection.diamonds)
        else PurchaseResult(if (isReadOnly) ShopStatus.READ_ONLY else ShopStatus.SAVE_FAILED, 0, before.diamonds)
    }

    private fun commitMetaOutcome(outcome: MetaActionOutcome): MetaActionOutcome {
        if (outcome.status != MetaActionStatus.SUCCESS) return outcome
        val candidate = profile.copy(collection = outcome.collection)
        return if (commit(candidate)) outcome
        else MetaActionOutcome(collection, MetaActionStatus.INVALID, messagePt = "Não foi possível salvar agora.")
    }

    fun ensureDailyState(epochDay: Long) {
        val next = MetaProgressionEngine.ensureDailyState(collection, epochDay)
        if (next != collection) commit(profile.copy(collection = next))
    }

    fun recordCombatMeta(
        grantId: String,
        epochDay: Long,
        gradeResult: CombatGradeResult,
        embersToCreditNow: Int,
        usedCardsByHero: Map<HeroId, List<CardAbilityId>>,
        bridgesPlayed: Int,
        resonancesTriggered: Int
    ): MetaActionOutcome = commitMetaOutcome(
        MetaProgressionEngine.recordCombatVictory(
            collection, grantId, epochDay, gradeResult, embersToCreditNow, usedCardsByHero, bridgesPlayed, resonancesTriggered
        )
    )

    fun recordActAdvanced(grantId: String, epochDay: Long) {
        val next = MetaProgressionEngine.recordActAdvanced(collection, grantId, epochDay)
        if (next != collection) commit(profile.copy(collection = next))
    }

    fun recordProvaCompleted(grantId: String, epochDay: Long, optimal: Boolean = false): MetaActionOutcome =
        commitMetaOutcome(MetaProgressionEngine.recordProvaCompleted(collection, grantId, epochDay, optimal))

    fun recordJourneyCompleted(grantId: String, eraId: String, riftLevel: Int, emberPotReleased: Int): MetaActionOutcome =
        commitMetaOutcome(MetaProgressionEngine.recordJourneyCompleted(collection, grantId, eraId, riftLevel, emberPotReleased))

    fun claimDailyStreak(epochDay: Long): MetaActionOutcome =
        commitMetaOutcome(MetaProgressionEngine.claimDailyStreak(collection, epochDay))

    fun claimDailyContract(contractId: String): MetaActionOutcome =
        commitMetaOutcome(MetaProgressionEngine.claimDailyContract(collection, contractId))

    fun claimEloPassMilestone(level: Int): MetaActionOutcome =
        commitMetaOutcome(MetaProgressionEngine.claimEloPassMilestone(collection, level, premium = false))

    fun purchaseCosmetic(cosmeticId: String): MetaActionOutcome =
        commitMetaOutcome(MetaProgressionEngine.purchaseCosmetic(collection, cosmeticId))

    fun equipCosmetic(slot: CosmeticSlot, cosmeticId: String?): MetaActionOutcome =
        commitMetaOutcome(MetaProgressionEngine.equipCosmetic(collection, slot, cosmeticId))

    fun unlockExtraDeckSlot(): MetaActionOutcome =
        commitMetaOutcome(MetaProgressionEngine.unlockExtraDeckSlot(collection))

    fun recordChronicleCycle(cycleKey: String): MetaActionOutcome =
        commitMetaOutcome(MetaProgressionEngine.recordChronicleCycle(collection, cycleKey))

    fun saveDeckPreset(heroId: HeroId, preset: SavedDeckPreset): MetaActionOutcome =
        commitMetaOutcome(MetaProgressionEngine.saveDeckPreset(collection, heroId, preset))

    fun claimEloPassMilestone(level: Int, premium: Boolean): MetaActionOutcome =
        commitMetaOutcome(MetaProgressionEngine.claimEloPassMilestone(collection, level, premium = premium))

    fun activateEloPassPremium(grantId: String): MetaActionOutcome =
        commitMetaOutcome(MetaProgressionEngine.activateEloPassPremium(collection, grantId))

    fun activateClubSuperNarrator(grantId: String): MetaActionOutcome =
        commitMetaOutcome(MetaProgressionEngine.activateClubSuperNarrator(collection, grantId))

    fun setParentalPurchaseGuard(enabled: Boolean): Boolean {
        val next = MetaProgressionEngine.setParentalPurchaseGuard(collection, enabled)
        return commit(profile.copy(collection = next))
    }

    fun applyTrustedEpochDay(trustedEpochDay: Long) {
        val next = MetaProgressionEngine.applyTrustedEpochDay(collection, trustedEpochDay)
        if (next != collection) commit(profile.copy(collection = next))
    }

    fun mergeVictoryProgress(progress: VictoryProgress): VictoryProgress {
        val current = profile.victoryProgress
        val mergedConfirmed = current.confirmedVictoryIds + progress.confirmedVictoryIds
        val mergedUnlocked = current.unlockedAchievementIds + progress.unlockedAchievementIds
        if (mergedConfirmed == current.confirmedVictoryIds && mergedUnlocked == current.unlockedAchievementIds) {
            return current
        }
        val merged = current.copy(
            confirmedVictoryIds = mergedConfirmed,
            unlockedAchievementIds = mergedUnlocked,
            lastVictoryId = progress.lastVictoryId ?: current.lastVictoryId,
            lastUnlockedAchievementIds = progress.lastUnlockedAchievementIds.ifEmpty { current.lastUnlockedAchievementIds }
        )
        return if (commit(profile.copy(victoryProgress = merged))) merged else progress
    }

    fun toCloudPayload(): CloudProfilePayload = CloudProfilePayload(
        collection = collection,
        chronicleOutcomes = profile.chronicle.outcomes,
        codexSeen = profile.codexSeen,
        confirmedVictoryIds = profile.victoryProgress.confirmedVictoryIds,
        unlockedVictoryAchievementIds = profile.victoryProgress.unlockedAchievementIds
    )

    fun applyCloudSyncedRecord(record: CloudProfileRecord): Boolean {
        val merged = CloudProfileMerger.merge(
            local = toCloudPayload(),
            remote = record.payload,
            preferLocalBalances = true
        )
        val nextMeta = merged.collection.meta.copy(
            cloudSyncVersion = maxOf(merged.collection.meta.cloudSyncVersion, record.version),
            lastCloudSyncEpochMs = maxOf(merged.collection.meta.lastCloudSyncEpochMs, record.updatedAtMs)
        )
        val mergedVictory = profile.victoryProgress.copy(
            confirmedVictoryIds = profile.victoryProgress.confirmedVictoryIds + merged.confirmedVictoryIds,
            unlockedAchievementIds = profile.victoryProgress.unlockedAchievementIds + merged.unlockedVictoryAchievementIds
        )
        val candidate = profile.copy(
            collection = merged.collection.copy(meta = nextMeta),
            chronicle = profile.chronicle.copy(outcomes = merged.chronicleOutcomes),
            codexSeen = merged.codexSeen,
            victoryProgress = mergedVictory
        )
        return commit(candidate)
    }

    /**
     * Pays the discoveries (achievement keys, eras-e-economia §2) of a journey of [definition] not yet redeemed by this profile, in order,
     * through [PlayerCollection.applyRewardEvents]: a key pays once per profile, whatever journey, attempt or device brings it. Each key
     * paid now gets one ledger line `LedgerEntry(key, GAME, amount, "{kind}·{victoryId}")` (the victory that discovered it; see
     * [DiscoveryView]). One write for the whole batch; replaying the same events (or another journey of the same route) pays 0.
     */
    fun applyRewardEvents(events: List<JourneyRewardEvent>, definition: JourneyDefinition): RewardResult {
        val batch = collection.applyRewardEvents(events, definition, payability)
        if (batch.paid.isEmpty()) return RewardResult(0, true)
        val ledger = batch.paid.fold(profile.ledger) { lines, (event, achievement) ->
            lines.appendOnce(LedgerEntry(achievement.key, LedgerOrigin.GAME, achievement.amount, DiscoveryView.reasonFor(event)))
        }
        val candidate = profile.copy(collection = batch.collection, ledger = ledger)
        return if (commit(candidate)) RewardResult(batch.granted, true) else RewardResult(0, false)
    }

    /**
     * B5.13 (D5): the codex credit. Each key of [CollectionProfile.codexSeen] whose era pays now, worth > 0 and not redeemed yet, is paid
     * once by key through the collection's own redemption ([PlayerCollection.redeemKeys]): the Diamantes, the key in
     * [PlayerCollection.redeemedAchievementKeys] (so a fight of the same route pays nothing afterwards, and a fight already paid makes the
     * credit pay nothing) and one ledger line per key with `entryId` = the key ([appendOnce]), all in ONE atomic write. This is the
     * retroactive credit of the pilot's discoveries and the permanent way the echo SCENE keys of Voltéria get paid (no reward event pays
     * them). While no era of a seen key pays (Voltéria today: `payable = false`) it writes nothing. A visit mark (worth 0) never makes a
     * line. Idempotent: the second call finds every key redeemed. [RewardResult.saved] false when a credit was due and the write failed;
     * nothing changed then and the next call retries (the keys stay in the codex).
     */
    fun creditCodexKeys(): RewardResult {
        val batch = collection.redeemKeys(profile.codexSeen, payability)
        if (batch.lines.isEmpty()) return RewardResult(0, true)
        val ledger = batch.lines.fold(profile.ledger) { lines, line ->
            lines.appendOnce(LedgerEntry(line.entryId, LedgerOrigin.GAME, line.amount, line.reason))
        }
        val candidate = profile.copy(collection = batch.collection, ledger = ledger)
        return if (commit(candidate)) RewardResult(batch.granted, true) else RewardResult(0, false)
    }

    /** Hook for the one-off achievements (use the [ShopPricing] ids). Paid once per [achievementId]; repeated calls are no-ops. */
    fun grantAchievement(achievementId: String, amount: Int = CollectionCatalogue.ACHIEVEMENT_BONUS): RewardResult {
        val entryId = AchievementCatalogue.ONEOFF_PREFIX + achievementId
        if (profile.ledger.any { it.entryId == entryId } || amount <= 0) return RewardResult(0, true)
        val candidate = profile.copy(
            collection = collection.copy(diamonds = collection.diamonds + amount),
            ledger = profile.ledger + LedgerEntry(entryId, LedgerOrigin.ACHIEVEMENT, amount, achievementId)
        )
        return if (commit(candidate)) RewardResult(amount, true) else RewardResult(0, false)
    }

    /**
     * Writes the confirmed pivots of a LOCAL journey to the profile's Crônica ([Chronicle.recordAll], idempotent by
     * `{adventureId}:{pivotId}`), in the same atomic write as the collection (the Crônica lives in the same file). Nothing is written
     * when the Crônica would not change, so calling it again after every step, on resume or on a reload is free. False only when a
     * change was due and the write failed (read-only included): the profile stays as it was and the next call retries (the writes
     * are derived from the journey state, nothing is lost). Remote journeys never call it.
     */
    fun recordChronicle(writes: List<PivotWrite>): Boolean {
        val next = profile.chronicle.recordAll(writes)
        if (next == profile.chronicle) return true
        return commit(profile.copy(chronicle = next))
    }

    /**
     * Records [keys] as seen in the codex ([CollectionProfile.codexSeen], B4.3): the `SCENE` keys of echo variants shown and the keys won in
     * an era without payment. Never [PlayerCollection.redeemedAchievementKeys] and never Diamantes. Atomic (same file as the collection) and
     * idempotent: nothing is written when every key is already there, so calling it again after every step, on resume or on a reload is
     * free. False only when a change was due and the write failed (read-only included); the next call retries (the keys are derived from
     * the journey state, nothing is lost).
     */
    fun recordCodexSeen(keys: Collection<String>): Boolean {
        val next = profile.withCodexSeen(keys)
        if (next == profile) return true
        return commit(next)
    }

    /**
     * "Reescrever a Crônica" ([Chronicle.rewritten]): back to the start of the timeline. Only the Crônica changes: Diamantes, cards,
     * decks, redeemed discoveries and the ledger stay exactly as they are. A journey that already wrote does not write again when
     * resumed (its writes are kept). True when there was nothing to rewrite or the write succeeded.
     */
    fun rewriteChronicle(): Boolean {
        val next = profile.chronicle.rewritten()
        if (next == profile.chronicle) return true
        return commit(profile.copy(chronicle = next))
    }

    /** Remembers the deck the hero played with. False when the deck is invalid for this collection or the write failed. */
    fun saveLastDeck(
        heroId: HeroId,
        abilities: List<CardAbilityId>,
        config: RulesetConfig = RulesetCatalogue.localJourneyRuleset
    ): Boolean {
        val next = runCatching { collection.setLastDeck(heroId, abilities, config) }.getOrNull() ?: return false
        if (next == collection) return true
        return commit(profile.copy(collection = next))
    }

    /**
     * Remembers the decks of [decks] and the pair's Ponte ([bridge], null keeps the last one) in ONE atomic write: the next deck screen and
     * the next new journey start from them. Like [saveLastDeck], each part is checked on its own: a deck this collection cannot keep (a
     * loaned card) or a Ponte it has not unlocked is left as it was, and the rest is written. False when nothing valid was given or the
     * write failed.
     */
    fun saveDeckChoice(
        decks: Map<HeroId, List<CardAbilityId>>,
        bridge: CardAbilityId?,
        config: RulesetConfig = RulesetCatalogue.localJourneyRuleset
    ): Boolean {
        var valid = 0
        var next = decks.entries.fold(collection) { c, (hero, abilities) ->
            runCatching { c.setLastDeck(hero, abilities, config) }.getOrNull()?.also { valid++ } ?: c
        }
        if (bridge != null) next = runCatching { next.setLastBridge(bridge) }.getOrNull()?.also { valid++ } ?: next
        if (valid == 0) return false
        if (next == collection) return true
        return commit(profile.copy(collection = next))
    }
}

/**
 * Pure reads of the profile for the screens that tell "descoberta nova" from "já descoberto" (the amounts themselves come from
 * [PlayerCollection.discoveryOf]). A discovery's ledger line keeps, in its reason, the victory id that redeemed it, so the UI can say
 * whether a key was paid by THIS journey or by an earlier one.
 */
object DiscoveryView {
    /** Separator between the event kind and the victory id in the reason of a discovery line. */
    const val REASON_SEPARATOR = "·"

    /** The reason of the ledger line of a discovery paid by [event]: `{kind}·{victoryId}`. */
    fun reasonFor(event: JourneyRewardEvent): String = "${event.kind.name}$REASON_SEPARATOR${event.victoryId}"

    /** Prefix of the v1 ledger lines (`reward:{victoryId}`), kept as they were by the migration: the victory that paid them. */
    const val LEGACY_V1_ENTRY_PREFIX = "reward:"

    /** The entry id of the v1 line victory [victoryId] would have written: `reward:{victoryId}`. */
    fun legacyEntryIdFor(victoryId: String): String = LEGACY_V1_ENTRY_PREFIX + victoryId

    /**
     * The ledger line (origin GAME) of the discovery that victory [victoryId] paid, or null when that victory paid nothing: a 0.6.0
     * line (reason `{kind}·{victoryId}`) or a v1 line `reward:{victoryId}` (a journey in progress at the update paid it before).
     */
    fun paidEntry(profile: CollectionProfile, victoryId: String): LedgerEntry? = paidEntry(profile.ledger, victoryId)

    /** [paidEntry] over the ledger alone (what the screens hold: [br.com.ressonancia.prototype.ui.RessonanciaUiState.diamondLedger]). */
    fun paidEntry(ledger: List<LedgerEntry>, victoryId: String): LedgerEntry? = ledger.firstOrNull {
        it.origin == LedgerOrigin.GAME && (it.reason.endsWith(REASON_SEPARATOR + victoryId) || it.entryId == legacyEntryIdFor(victoryId))
    }

    /** True when victory [victoryId] is the one that redeemed a discovery of this profile (it paid Diamantes). */
    fun paidBy(profile: CollectionProfile, victoryId: String): Boolean = paidEntry(profile, victoryId) != null

    /** The reason suffix of a codex credit's line ([PlayerCollection.redeemKey]: `{kind}·codex`). */
    private val CODEX_REASON_SUFFIX = PlayerCollection.REDEMPTION_REASON_SEPARATOR + PlayerCollection.REDEMPTION_REASON_CODEX

    /**
     * B5.13: the ledger line (origin GAME) of the codex credit of achievement [key] ([ProfileEconomy.creditCodexKeys]), or null. That line
     * names no victory, so it is found by the key (its entry id) and the `·codex` reason, never by [paidEntry].
     */
    fun codexCreditOf(ledger: List<LedgerEntry>, key: String): LedgerEntry? =
        ledger.firstOrNull { it.origin == LedgerOrigin.GAME && it.entryId == key && it.reason.endsWith(CODEX_REASON_SUFFIX) }
}

/**
 * B6.10: uma compra no relatório local (modelo 0.3 §5.2): o [purchaseId], o `Sku` ([skuId]), a fonte do direito que ela deu hoje
 * ([source], o nome de [EntitlementSource]; null quando a carta não está na coleção, um registro órfão que não dá direito), o que foi
 * cobrado ([charged]) e o saldo logo depois ([balanceAfter]). [charged] e [balanceAfter] são null só quando nem a linha `shop:` do
 * livro-razão existe (a compra sai então com `legacy:{code}`). Nenhum dado pessoal.
 */
@Serializable
data class PurchaseReportLine(
    val purchaseId: String,
    val skuId: String,
    val source: String?,
    val charged: Int?,
    val balanceAfter: Int?
)

/** The "economia" section of the exported test report: balance, totals by origin and the whole ledger. */
@Serializable
data class EconomyReport(
    val diamondBalance: Int,
    val earnedTotal: Int,
    val spentTotal: Int,
    val earnedByOrigin: Map<String, Int>,
    val unlockedCards: Map<String, List<String>>,
    val purchasesMade: Int,
    /** B6.10: as compras com `Sku`, fonte, cobrado e saldo depois, na ordem do livro-razão ([purchaseLinesOf]). */
    val purchases: List<PurchaseReportLine> = emptyList(),
    /** Discoveries already paid to this profile (ascending). */
    val redeemedAchievementKeys: List<String>,
    /** v1 victory ids with no discovery key, kept only for the audit (ascending). */
    val legacyRedeemedIds: List<String>,
    val ledger: List<LedgerEntry>
) {
    fun markdownSection(): String = buildString {
        appendLine("## Economia")
        appendLine()
        appendLine("- **Saldo de Diamantes:** $diamondBalance (ganhos $earnedTotal · gastos $spentTotal)")
        appendLine("- **Ganhos por origem:** " + earnedByOrigin.entries.joinToString { "${it.key} ${it.value}" }.ifEmpty { "nenhum" })
        appendLine("- **Compras:** $purchasesMade · **Cartas liberadas:** " +
            unlockedCards.entries.joinToString("; ") { "${it.key}: ${it.value.joinToString()}" })
        appendLine("- **Compras por item:**" + if (purchases.isEmpty()) " nenhuma" else "")
        for (p in purchases) appendLine("  - `${p.purchaseId}` · ${p.skuId} · ${p.source ?: REPORT_NO_RIGHT_PT} · " +
            "cobrado ${p.charged ?: REPORT_UNKNOWN_PT} · saldo depois ${p.balanceAfter ?: REPORT_UNKNOWN_PT}")
        appendLine("- **Lançamentos:**" + if (ledger.isEmpty()) " nenhum" else "")
        for (e in ledger) appendLine("  - `${e.entryId}` · ${e.origin.labelPt} · ${if (e.amount >= 0) "+" else ""}${e.amount} · ${e.reason}")
    }

    /** [reportJson] with an extra top-level `"economia"` object. Falls back to the original text if it is not a JSON object. */
    fun mergeIntoJson(reportJson: String): String = runCatching {
        val root = PRETTY.parseToJsonElement(reportJson) as JsonObject
        val merged = JsonObject(root + ("economia" to PRETTY.encodeToJsonElement(serializer(), this)))
        PRETTY.encodeToString(JsonObject.serializer(), merged)
    }.getOrDefault(reportJson)

    companion object {
        private val PRETTY = Json { prettyPrint = true; encodeDefaults = true }

        /** Prefixo do `entryId` da linha de compra do livro-razão ([ProfileEconomy.purchase]: `shop:{purchaseId}`). */
        const val SHOP_ENTRY_PREFIX = "shop:"
        /** Prefixo do motivo dessa linha (`carta:{code}`), de onde sai o `card:{code}` de uma compra sem registro. */
        const val SHOP_REASON_CARD_PREFIX = "carta:"
        private const val REPORT_NO_RIGHT_PT = "sem direito"
        private const val REPORT_UNKNOWN_PT = "?"

        /**
         * B6.10: uma linha por compra, na ordem do livro-razão. Para cada linha `shop:{purchaseId}`: o `skuId` do
         * [br.com.ressonancia.core.collection.PurchaseRecord] de mesmo id, ou, numa compra de antes da Etapa 6 sem registro, `card:{code}`
         * derivado do motivo `carta:{code}`; o cobrado do registro, ou o valor da linha com o sinal trocado. O [PurchaseReportLine.balanceAfter]
         * é calculado de trás para frente (o saldo atual menos os lançamentos posteriores), nunca somando o livro-razão desde o começo: num
         * perfil migrado da v1 o saldo foi preservado sem estorno e a soma das linhas pode não bater (eras §2.5). Depois das linhas, um
         * registro sem linha (não deveria existir: os dois vão no mesmo commit) e, por fim, cada carta comprada sem linha nem registro, com
         * `legacy:{code}` (B6.4). A fonte é a de hoje ([CollectionEntitlements]): DIAMONDS, ou null para um registro órfão
         * ([CollectionEntitlements.orphanRecords]).
         */
        fun purchaseLinesOf(profile: CollectionProfile): List<PurchaseReportLine> {
            val collection = profile.collection
            val rights = CollectionEntitlements(collection)
            val records = collection.purchases.associateBy { it.purchaseId }
            // Um registro dá direito (DIAMONDS) salvo se for órfão: a mesma regra do core ([CollectionEntitlements.orphanRecords]).
            val orphans = rights.orphanRecords().toSet()
            fun sourceOf(record: PurchaseRecord): String? = if (record in orphans) null else EntitlementSource.DIAMONDS.name
            // Uma compra de antes da Etapa 6, sem registro: a fonte de hoje da carta do `Sku` derivado do motivo.
            fun sourceOf(skuId: SkuId): String? = ShopCatalogue.byId(skuId)?.cardId?.let { rights.sourceOf(CardGrant(it)) }?.name
            val ledger = profile.ledger
            // Saldo depois da linha i = saldo atual - soma das linhas depois de i.
            val after = IntArray(ledger.size)
            var balance = collection.diamonds
            for (i in ledger.indices.reversed()) {
                after[i] = balance
                balance -= ledger[i].amount
            }
            val lines = mutableListOf<PurchaseReportLine>()
            ledger.forEachIndexed { i, e ->
                if (e.origin != LedgerOrigin.SHOP || !e.entryId.startsWith(SHOP_ENTRY_PREFIX)) return@forEachIndexed
                val purchaseId = e.entryId.removePrefix(SHOP_ENTRY_PREFIX)
                val record = records[purchaseId]
                val skuId = record?.skuId ?: e.reason.takeIf { it.startsWith(SHOP_REASON_CARD_PREFIX) }
                    ?.let { SkuId(ShopCatalogue.CARD_PREFIX + it.removePrefix(SHOP_REASON_CARD_PREFIX)) } ?: return@forEachIndexed
                val source = if (record != null) sourceOf(record) else sourceOf(skuId)
                lines += PurchaseReportLine(purchaseId, skuId.value, source, record?.charged ?: -e.amount, after[i])
            }
            val listed = lines.map { it.purchaseId }.toSet()
            for (r in collection.purchases) if (r.purchaseId !in listed) {
                lines += PurchaseReportLine(r.purchaseId, r.skuId.value, sourceOf(r), r.charged, null)
            }
            val listedSkus = lines.map { it.skuId }.toSet()
            for (sku in ShopCatalogue.cardSkus) {
                val card = sku.cardId ?: continue
                if (sku.id.value in listedSkus || rights.sourceOf(CardGrant(card)) != EntitlementSource.DIAMONDS) continue
                lines += PurchaseReportLine(CollectionEntitlements.LEGACY_PURCHASE_PREFIX + card.code, sku.id.value,
                    EntitlementSource.DIAMONDS.name, null, null)
            }
            return lines
        }

        fun from(profile: CollectionProfile): EconomyReport {
            val earned = profile.ledger.filter { it.amount > 0 }
            return EconomyReport(
                diamondBalance = profile.collection.diamonds,
                earnedTotal = earned.sumOf { it.amount },
                spentTotal = -profile.ledger.filter { it.amount < 0 }.sumOf { it.amount },
                earnedByOrigin = earned.groupBy { it.origin.labelPt }.mapValues { (_, v) -> v.sumOf { it.amount } },
                unlockedCards = HeroId.entries.associate { hero ->
                    hero.displayName to profile.collection.unlockedFor(hero).map { it.code }.sorted()
                },
                purchasesMade = profile.collection.purchaseIds.size,
                purchases = purchaseLinesOf(profile),
                redeemedAchievementKeys = profile.collection.redeemedAchievementKeys.sorted(),
                legacyRedeemedIds = profile.collection.legacyRedeemedIds.sorted(),
                ledger = profile.ledger
            )
        }
    }
}

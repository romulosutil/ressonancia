package br.com.ressonancia.prototype.persistence

import br.com.ressonancia.core.content.AchievementCatalogue
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * One upgrade of the raw collection document (the JSON object of the collection file) from schema `n` to `n + 1`.
 * A step only reshapes the document; the chain itself writes the new `schemaVersion` after each step, so a step cannot forget it.
 * A step may throw: the loader then treats the file as unreadable (never as an empty profile written over it).
 */
fun interface CollectionMigrationStep {
    fun migrate(document: JsonObject): JsonObject
}

/**
 * Migration chain of the collection file, one step per schema (`n -> n + 1`), applied in order up to
 * [CollectionProfile.CURRENT_SCHEMA_VERSION]. A file with an older schema and no complete path is unreadable (it goes through the
 * `.corrupt` copy and the `.bak` restore in [CollectionRepository.load]), never an empty profile written directly.
 *
 * 0.6.0: [DEFAULT] holds `1 -> 2` ([CollectionV1ToV2]), the only schema change so far.
 */
class CollectionMigrations(steps: Map<Int, CollectionMigrationStep>) {
    private val steps: Map<Int, CollectionMigrationStep> = steps.toMap()

    /**
     * Applies `fromSchema -> fromSchema + 1 -> ... -> toSchema`. Returns null when [fromSchema] is above [toSchema], when a step is
     * missing or when a step throws.
     */
    fun migrate(document: JsonObject, fromSchema: Int, toSchema: Int): JsonObject? {
        if (fromSchema > toSchema) return null
        var current = document
        for (schema in fromSchema until toSchema) {
            val step = steps[schema] ?: return null
            val next = runCatching { step.migrate(current) }.getOrNull() ?: return null
            current = JsonObject(next + (SCHEMA_KEY to JsonPrimitive(schema + 1)))
        }
        return current
    }

    companion object {
        const val SCHEMA_KEY = "schemaVersion"

        /** The chain the app uses: `1 -> 2`. */
        val DEFAULT = CollectionMigrations(mapOf(1 to CollectionV1ToV2))
    }
}

/**
 * Schema 1 -> 2 (eras-e-economia §2.5, 0.6.0): from "paid victory ids" to "redeemed achievement keys". Pure and deterministic, JSON to
 * JSON, no clock:
 * - the victory ids of `collection.rewardedVictoryIds` plus the ids of the ledger lines `reward:{victoryId}` are translated with
 *   [AchievementCatalogue.keyForVictoryId]; the translated ones become `collection.redeemedAchievementKeys` (unique, ascending), the
 *   others (ex.: the classic adventure's `{combatId}:{attemptId}`) `collection.legacyRedeemedIds` (ascending, audit only, never pay);
 *   `rewardedVictoryIds` is removed. Several journeys of the same route give one key; local and remote ids give the same key.
 * - Diamantes, cards, decks, Ponte and purchases are kept as they are. No refund: whoever repeated journeys keeps the balance.
 * - every old ledger line is kept exactly (same order, same values); one line [LEDGER_ENTRY_ID] (ADJUST, 0) is appended, once, listing
 *   what was marked ([reasonFor]).
 *
 * Idempotent: applied to its own output it changes nothing (the keys/ids already there are merged, the migration line is not repeated).
 * Throws on a document whose shape is wrong (the loader then treats the file as unreadable, never as an empty profile).
 */
object CollectionV1ToV2 : CollectionMigrationStep {
    const val LEDGER_ENTRY_ID = "migration:v1-v2"
    private const val COLLECTION = "collection"
    private const val LEDGER = "ledger"
    private const val REWARDED_V1 = "rewardedVictoryIds"
    private const val REDEEMED_KEYS = "redeemedAchievementKeys"
    private const val LEGACY_IDS = "legacyRedeemedIds"
    private const val REWARD_LINE_PREFIX = "reward:"

    override fun migrate(document: JsonObject): JsonObject {
        val collection = when (val raw = document[COLLECTION]) {
            null -> JsonObject(emptyMap())
            is JsonObject -> raw
            else -> error("collection não é um objeto")
        }
        val ledger = when (val raw = document[LEDGER]) {
            null -> JsonArray(emptyList())
            is JsonArray -> raw
            else -> error("ledger não é uma lista")
        }
        val victoryIds = strings(collection[REWARDED_V1]) + ledger.mapNotNull { line ->
            val entryId = ((line as? JsonObject ?: error("linha do ledger não é um objeto"))["entryId"] as? JsonPrimitive)
                ?.takeIf { it.isString }?.contentOrNull
            entryId?.takeIf { it.startsWith(REWARD_LINE_PREFIX) }?.removePrefix(REWARD_LINE_PREFIX)
        }
        val marked = sortedSetOf<String>()
        val legacy = sortedSetOf<String>()
        for (id in victoryIds) {
            val achievement = AchievementCatalogue.keyForVictoryId(id)
            if (achievement != null) marked += achievement.key else legacy += id
        }
        val keys = (strings(collection[REDEEMED_KEYS]) + marked).toSortedSet()
        val legacyIds = (strings(collection[LEGACY_IDS]) + legacy).toSortedSet()
        val migratedCollection = JsonObject(
            (collection - REWARDED_V1) + mapOf(
                REDEEMED_KEYS to JsonArray(keys.map(::JsonPrimitive)),
                LEGACY_IDS to JsonArray(legacyIds.map(::JsonPrimitive))
            )
        )
        val alreadyMigrated = ledger.any { (it as JsonObject)["entryId"] == JsonPrimitive(LEDGER_ENTRY_ID) }
        val migratedLedger = if (alreadyMigrated) ledger else JsonArray(ledger + JsonObject(mapOf(
            "entryId" to JsonPrimitive(LEDGER_ENTRY_ID),
            "origin" to JsonPrimitive(LedgerOrigin.ADJUST.name),
            "amount" to JsonPrimitive(0),
            "reason" to JsonPrimitive(reasonFor(marked.toList(), legacy.toList()))
        )))
        return JsonObject(document + mapOf(COLLECTION to migratedCollection, LEDGER to migratedLedger))
    }

    /** `v1->v2; marcadas: {keys}; legado: {ids}` (both ascending, comma separated; `nenhuma`/`nenhum` when empty). No date. */
    fun reasonFor(markedKeys: List<String>, legacyIds: List<String>): String =
        "v1->v2; marcadas: ${markedKeys.joinToString(",").ifEmpty { "nenhuma" }}; legado: ${legacyIds.joinToString(",").ifEmpty { "nenhum" }}"

    /** A JSON list of strings (missing = empty); anything else throws. */
    private fun strings(element: JsonElement?): List<String> = when (element) {
        null -> emptyList()
        is JsonArray -> element.map { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content ?: error("id não é texto: $it") }
        else -> error("lista esperada: $element")
    }
}

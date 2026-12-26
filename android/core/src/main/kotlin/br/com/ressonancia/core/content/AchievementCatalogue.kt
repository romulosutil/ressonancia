package br.com.ressonancia.core.content

import br.com.ressonancia.core.chronicle.EchoCatalogue
import br.com.ressonancia.core.chronicle.EchoRules
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyRewardEvent

/**
 * What an achievement of a route pays for (eras-e-economia §2.1): a fight won, a bonus of the option, a final of the journey, or a
 * [SCENE]: the variant an echo of the Crônica makes (§3.3 rule 6), or the visit mark of a site in the codex
 * ([AchievementCatalogue.visitKeyOf]). A visit mark is worth 0 (it enters P without changing it) and is seen, never paid; an echo variant
 * has its era's value ([AchievementCatalogue.echoSceneAmountOf], B5.12), paid only by key once the era pays (B5.13).
 */
enum class AchievementKind { FIGHT, BONUS, ENDING, SCENE }

/**
 * One authored achievement of an era (eras-e-economia §2.1, B): the only thing that pays Diamantes for a journey, once per profile.
 * [key] is `ach:{eraId}:{siteId}:{variantId}:{kind}` (no journey id: a new journey by the same route pays nothing again), or
 * `oneoff:{id}` for the feats the app pays ([kind] null, no [siteId]/[variantId]). [actNumber] (1-based) and [engineKey] say which
 * reward event of the engine maps to it: the last segment of the victory id (`act{n}:{engineKey}`, or `complete` for the ending, whose
 * [actNumber] is null). [amount] comes from the constants of [CollectionCatalogue].
 */
data class Achievement(
    val key: String,
    val eraId: String,
    val siteId: String,
    val variantId: String,
    val kind: AchievementKind?,
    val amount: Int,
    val actNumber: Int?,
    val engineKey: String?
)

/**
 * The authored achievements of each era and the budget they make (eras-e-economia §2.2, B): P = sum of the keys of the era, C = what the
 * era's shop sells, r = P/C in 0,25..0,35. Only keys of this catalogue pay: a reward event that maps to none ([keyFor] null) pays nothing
 * and never creates a key. Pure; nothing here depends on a profile.
 */
object AchievementCatalogue {
    const val ERA_PRESENTE = EraCatalogue.PRESENTE
    const val ERA_VOLTERIA = EraCatalogue.FUTURO_VOLTERIA
    const val KEY_PREFIX = "ach"
    const val ONEOFF_PREFIX = "oneoff:"
    /** Last segment of the victory id of the journey's end (`journey:{adventureId}[:{seed}]:complete`). */
    const val COMPLETE_SEGMENT = "complete"
    /** Prefix of the engine key of a [JourneyConsequence.BonusReward] (`bonus_{rewardKey}`). */
    const val BONUS_PREFIX = "bonus_"
    private const val VICTORY_PREFIX = "journey:"

    /** Ids of the feats the app pays as `oneoff:{id}` (the ledger keeps doing it; listed here because they are part of P). */
    const val ONEOFF_FIRST_KAEL_VICTORY = "first_kael_victory"
    const val ONEOFF_FIRST_UNISON = "first_unison"

    fun keyOf(eraId: String, siteId: String, variantId: String, kind: AchievementKind): String = "$KEY_PREFIX:$eraId:$siteId:$variantId:${kind.name}"

    private fun route(siteId: String, variantId: String, kind: AchievementKind, amount: Int, actNumber: Int?, engineKey: String, eraId: String = ERA_PRESENTE) =
        Achievement(keyOf(eraId, siteId, variantId, kind), eraId, siteId, variantId, kind, amount, actNumber, engineKey)

    private fun oneoff(id: String) = Achievement("$ONEOFF_PREFIX$id", ERA_PRESENTE, "", "", null, CollectionCatalogue.ACHIEVEMENT_BONUS, null, null)

    /** Value of a visit mark ([visitKeysOf]) and of an echo SCENE key of an era without its own value: 0 (it enters P, P does not change). */
    const val SCENE_AMOUNT = 0

    /**
     * Value of the echo SCENE keys of era [eraId] (B5.12): Voltéria's [CollectionCatalogue.VOLTERIA_REWARD_ECHO_SCENE], separate from the
     * visit marks (always [SCENE_AMOUNT]); [SCENE_AMOUNT] for any other era. Summing variants that exclude each other is coherent: the
     * Crônica keeps the last confirmed outcome and can be rewritten.
     */
    fun echoSceneAmountOf(eraId: String): Int =
        if (eraId == ERA_VOLTERIA) CollectionCatalogue.VOLTERIA_REWARD_ECHO_SCENE else SCENE_AMOUNT

    /**
     * The codex keys of the echo variants set in era [eraId] ([EchoCatalogue], in its order): `ach:{eraId}:{siteId}:{variantId}:SCENE`,
     * worth [echoSceneAmountOf]. No reward event maps to them ([Achievement.actNumber] and [Achievement.engineKey] null): the app records them
     * as seen when the act's scene is left ([EchoRules.seenSceneKeys]) and, once the era pays, credits them by key
     * ([br.com.ressonancia.core.collection.PlayerCollection.redeemKey], B5.13).
     */
    private fun sceneKeysOf(eraId: String): List<Achievement> = EchoCatalogue.echoes.filter { it.target.eraId == eraId }.map { e ->
        Achievement(keyOf(eraId, e.target.siteId, e.variantId, AchievementKind.SCENE), eraId, e.target.siteId, e.variantId,
            AchievementKind.SCENE, echoSceneAmountOf(eraId), null, null)
    }

    /** The variant of a visit mark of the codex ([visitKeyOf]); no echo variant may use it. */
    const val VISIT_VARIANT = "visita"

    /**
     * The visit marks of era [eraId] (one per site of [SiteCatalogue] that exists in it, in its order): `ach:{eraId}:{siteId}:visita:SCENE`,
     * worth [SCENE_AMOUNT] (they enter P without changing it) and never paid. They say only "the pair has been here", so a site with no
     * fight on the route taken (the Oficina de Maia, the Avenida by the circuit, the Torre with the antennas tuned) is "visto" in the codex
     * once its act's choice is confirmed. No reward event maps to them ([Achievement.actNumber] and [Achievement.engineKey] null).
     */
    private fun visitKeysOf(eraId: String): List<Achievement> = SiteCatalogue.sites.filter { it.inEra(eraId) != null }.map { site ->
        Achievement(keyOf(eraId, site.id, VISIT_VARIANT, AchievementKind.SCENE), eraId, site.id, VISIT_VARIANT, AchievementKind.SCENE,
            SCENE_AMOUNT, null, null)
    }

    /**
     * The Presente (the first world, [JourneyCatalogue.world1]), in a fixed order: route keys by act, the ending, then the feats. The
     * variant is the fight (its combatKey), not the option: the Sentinela won by "Enfrentar" or after the seals failed is the same discovery
     * (the same fight and prize), so the key depends only on the reward event and the definition.
     */
    val presente: List<Achievement> = listOf(
        route("vila", "vila", AchievementKind.FIGHT, CollectionCatalogue.REWARD_COMMON, 1, "vila"),
        route("vila", "rastros", AchievementKind.FIGHT, CollectionCatalogue.REWARD_COMMON, 1, "rastros"),
        route("ponte_brasas", "caravana", AchievementKind.FIGHT, CollectionCatalogue.REWARD_COMMON, 2, "caravana"),
        route("ponte_brasas", "caravana", AchievementKind.BONUS, CollectionCatalogue.REWARD_CARAVAN, 2, BONUS_PREFIX + "caravana"),
        route("ruinas_sentinela", "sentinela", AchievementKind.FIGHT, CollectionCatalogue.REWARD_ELITE, 4, "sentinela"),
        route("ruinas_sentinela", "ravinas", AchievementKind.FIGHT, CollectionCatalogue.REWARD_COMMON, 4, "ravinas"),
        route("sino", "kael", AchievementKind.FIGHT, CollectionCatalogue.REWARD_BOSS, 5, "kael"),
        route("sino", "final_kael", AchievementKind.ENDING, CollectionCatalogue.REWARD_ENDING, null, COMPLETE_SEGMENT),
        oneoff(ONEOFF_FIRST_KAEL_VICTORY),
        oneoff(ONEOFF_FIRST_UNISON)
    ) + sceneKeysOf(ERA_PRESENTE) +
        // B5.14 (P8): the Presente's visit marks (worth 0), so a site with no fight on the route taken (the Ponte das Brasas by the swamp)
        // is "visto" in the codex once its act's choice is confirmed. P(presente) stays 90.
        visitKeysOf(ERA_PRESENTE)

    /**
     * B4.2: the key that unlocks Voltéria for a profile (the Presente's ending, redeemed once the first world was finished). Read from
     * [presente], never typed again.
     */
    val volteriaUnlockKey: String = presente.single { it.kind == AchievementKind.ENDING }.key

    /**
     * Voltéria ([JourneyCatalogue.volteria], B4.3 and B4.7), in the same fixed order. The keys exist with the Presente's values by kind of
     * fight, but the era is not payable ([EraCatalogue.isPayable]): none of them credits Diamantes until the era has cards on sale
     * (Etapa 5). One ending only (the "final da lembrança" depends on the Passado, 0.7). No one-off feat: the feats are the Presente's.
     */
    val volteria: List<Achievement> = listOf(
        // B5.12: Voltéria's own values (CollectionCatalogue.VOLTERIA_REWARD_*); P = 155 with the echo scenes.
        route(SiteCatalogue.VILA, "mercado", AchievementKind.FIGHT, CollectionCatalogue.VOLTERIA_REWARD_COMMON, 1, "mercado", ERA_VOLTERIA),
        route(SiteCatalogue.VILA, "sinal", AchievementKind.FIGHT, CollectionCatalogue.VOLTERIA_REWARD_COMMON, 1, "sinal", ERA_VOLTERIA),
        route(SiteCatalogue.PONTE_BRASAS, "bonde", AchievementKind.FIGHT, CollectionCatalogue.VOLTERIA_REWARD_COMMON, 2, "bonde", ERA_VOLTERIA),
        route(SiteCatalogue.PONTE_BRASAS, "bonde", AchievementKind.BONUS, CollectionCatalogue.VOLTERIA_REWARD_CARAVAN, 2, BONUS_PREFIX + "bonde", ERA_VOLTERIA),
        route(SiteCatalogue.RUINAS_SENTINELA, "executor", AchievementKind.FIGHT, CollectionCatalogue.VOLTERIA_REWARD_ELITE, 4, "executor", ERA_VOLTERIA),
        route(SiteCatalogue.SINO, "aurora", AchievementKind.FIGHT, CollectionCatalogue.VOLTERIA_REWARD_BOSS, 5, "aurora", ERA_VOLTERIA),
        route(SiteCatalogue.SINO, "final_aurora", AchievementKind.ENDING, CollectionCatalogue.VOLTERIA_REWARD_ENDING, null, COMPLETE_SEGMENT, ERA_VOLTERIA)
    ) + sceneKeysOf(ERA_VOLTERIA) + visitKeysOf(ERA_VOLTERIA)

    /** The era of each journey definition with authored achievements (a definition outside this map has no keys: it pays nothing). */
    private val eraOfDefinition: Map<String, String> = mapOf(
        JourneyCatalogue.WORLD1_ID to ERA_PRESENTE,
        JourneyCatalogue.VOLTERIA_ID to ERA_VOLTERIA
    )

    private val byEra: Map<String, List<Achievement>> = mapOf(ERA_PRESENTE to presente, ERA_VOLTERIA to volteria)

    private val byKeyIndex: Map<String, Achievement> = byEra.values.flatten().associateBy { it.key }

    init {
        require(byKeyIndex.size == byEra.values.sumOf { it.size }) { "Chave de conquista repetida no catálogo." }
        require(EchoCatalogue.echoes.none { it.variantId == VISIT_VARIANT }) { "Variante de eco com o nome da marca de visita." }
    }

    /**
     * The visit mark of site [siteId] in era [eraId] ([visitKeysOf]), or null when the era has none (or the site does not exist in it, like
     * the Oficina de Maia in the Presente). B5.14: the Presente has them too since Etapa 5.
     */
    fun visitKeyOf(eraId: String, siteId: String): String? =
        keyOf(eraId, siteId, VISIT_VARIANT, AchievementKind.SCENE).takeIf { byKeyIndex.containsKey(it) }

    /** True when [achievement] is a visit mark of the codex ([visitKeysOf]), not an echo variant. */
    fun isVisit(achievement: Achievement): Boolean = achievement.kind == AchievementKind.SCENE && achievement.variantId == VISIT_VARIANT

    fun achievementsOf(eraId: String): List<Achievement> = byEra[eraId] ?: emptyList()

    /** The era whose achievements a journey of [definition] earns, or null (a definition without keys). */
    fun eraOf(definition: JourneyDefinition): String? = eraOfDefinition[definition.id]

    /**
     * True when [achievement] credits Diamantes now: its era is payable ([EraCatalogue.isPayable], read from the catalogue). B4.3: no key
     * of Voltéria pays while the era has no card on sale; the key still exists (it is a discovery, only seen).
     */
    fun isPayable(achievement: Achievement, payability: EraPayability = EraCatalogue.payability): Boolean = payability.pays(achievement.eraId)

    /**
     * True when a journey of [definition] may pay, the one-off feats included: its era ([JourneyDefinition.eraId]) is payable. B4.3: the
     * Aurora is not a "first victory over Kael" and a Ressonância Dupla in Voltéria is not a paid "first unison".
     */
    fun paysIn(definition: JourneyDefinition): Boolean = EraCatalogue.isPayable(definition.eraId)

    /** P of [eraId]: the sum of its achievements, in list order. */
    fun budget(eraId: String): Int = achievementsOf(eraId).fold(0) { acc, a -> acc + a.amount }

    /**
     * C: what buying every card on sale in [config]'s shop costs ([CollectionCatalogue.forSale]: heroes' cards and Pontes); the first one
     * at [CollectionCatalogue.FIRST_PURCHASE_PRICE], the others at [CollectionCatalogue.CARD_PRICE].
     */
    fun shopCost(config: RulesetConfig = RulesetCatalogue.rulesetJ2): Int {
        val n = CollectionCatalogue.forSale(config).size
        return if (n == 0) 0 else minOf(CollectionCatalogue.FIRST_PURCHASE_PRICE, CollectionCatalogue.CARD_PRICE) + (n - 1) * CollectionCatalogue.CARD_PRICE
    }

    /**
     * Custo da vitrine vigente do `5.0-J.4` usando os 6 pacotes proporcionais de técnicas (`60 ◆` cada = `360 ◆`)
     * + as 7 cartas clássicas da era (`20 + 6×40 = 260 ◆`) = `620 ◆`.
     * Somado ao orçamento do Presente (`90 ◆`) + Escada da Fenda (`100 ◆`) = `190 ◆`, resulta em `r = 190/620 ≈ 0,306`
     * (dentro da faixa alvo `0,25–0,35` e 100% em múltiplos limpos de `20 ◆`, sem saldo encalhado).
     */
    fun bundleShopCost(config: RulesetConfig = RulesetCatalogue.rulesetJ4): Int {
        val allForSale = CollectionCatalogue.forSale(config)
        val techniqueIds = HeroId.entries.flatMap { CollectionCatalogue.j4TechniqueAbilities(it) }.toSet()
        val nonTechniqueCount = allForSale.count { it !in techniqueIds }
        val nonTechniqueCost = if (nonTechniqueCount == 0) 0
        else minOf(CollectionCatalogue.FIRST_PURCHASE_PRICE, CollectionCatalogue.CARD_PRICE) + (nonTechniqueCount - 1) * CollectionCatalogue.CARD_PRICE
        val fullPacksCount = CollectionCatalogue.j4TechniquePacks.count { pack -> pack.abilities.all { it in allForSale } }
        return nonTechniqueCost + fullPacksCount * MetaEconomyCatalogue.TECHNIQUE_BUNDLE_FULL_DIAMONDS
    }

    /** Orçamento total do Presente incluindo as primeiras conclusões da Escada da Fenda (graus 1..10). */
    fun presenteBudgetWithRifts(): Int = budget(ERA_PRESENTE) + RiftEscalationCatalogue.totalFirstClearDiamonds

    /**
     * B5.12: the catalogue cost of the cards of era [eraId] (C of an era whose cards are not on sale yet): every collectible card
     * ([CollectionCatalogue.collectibleAbilities] and the Pontes) whose [CardDefinition.eraId] is [eraId], on sale or not, at
     * [CollectionCatalogue.CARD_PRICE] each, with no first-purchase discount (that one belongs to the profile and is already in the
     * Presente's C, eras-e-economia §2.2). The Presente's C stays [shopCost].
     */
    fun eraCardCost(eraId: String): Int = eraCards(eraId).size * CollectionCatalogue.CARD_PRICE

    /** The collectible cards of era [eraId] in catalogue order (Rhen, Ilsa, then the Pontes). */
    fun eraCards(eraId: String): List<CardAbilityId> =
        (HeroId.entries.flatMap { CollectionCatalogue.collectibleAbilities(it) } + CollectionCatalogue.collectibleBridgeAbilities)
            .filter { RulesetCatalogue.cardDefinitionOrNull(it)?.let { d -> d.lineId == null && d.eraId == eraId } == true }

    fun byKey(key: String): Achievement? = byKeyIndex[key]

    /** The achievement [event] is worth in a journey of [definition], or null (no key: it pays nothing). Only the victory id decides. */
    fun keyFor(event: JourneyRewardEvent, definition: JourneyDefinition): Achievement? = keyForVictoryId(event.victoryId, definition)

    /**
     * The achievement of [victoryId] in [definition], or null. Total and pure. The id is read from the END (the adventure id may contain
     * anything): `...:complete` is the ending; `...:act{n}:{key}` is act n's fight (key = the combatKey of a [JourneyConsequence.Combat] of
     * that act, Prova branches included) or bonus (`bonus_{rewardKey}` of a [JourneyConsequence.BonusReward] of that act). Local ids
     * (`journey:{adventureId}:{seed}:...`) and remote ones (the same without the seed) give the same key. The act and the key must exist
     * in [definition] and in the era's table; anything else (unknown key, wrong act, classic `{combatId}:{attemptId}` ids) is null.
     */
    fun keyForVictoryId(victoryId: String, definition: JourneyDefinition = JourneyCatalogue.world1): Achievement? {
        if (!victoryId.startsWith(VICTORY_PREFIX)) return null
        val era = eraOfDefinition[definition.id] ?: return null
        val parts = victoryId.split(':')
        val achievements = achievementsOf(era)
        if (parts.last() == COMPLETE_SEGMENT) {
            if (parts.size < 3 || parts[1].isEmpty()) return null // journey:{adventureId}[:{seed}]:complete
            return achievements.firstOrNull { it.kind == AchievementKind.ENDING }
        }
        if (parts.size < 4 || parts[1].isEmpty()) return null // journey:{adventureId}[:{seed}]:act{n}:{key}
        val engineKey = parts.last()
        val actSegment = parts[parts.size - 2]
        val actNumber = actSegment.removePrefix("act").toIntOrNull() ?: return null
        if (actSegment != "act$actNumber" || actNumber !in 1..definition.acts.size) return null
        if (engineKey !in engineKeysOf(definition, actNumber - 1)) return null
        return achievements.firstOrNull { it.kind != null && it.actNumber == actNumber && it.engineKey == engineKey }
    }

    /** Every reward key act [act] can emit: its fights' combatKeys and `bonus_{rewardKey}`, from the 0.3.0 lists and every Prova branch. */
    fun engineKeysOf(act: JourneyAct): Set<String> = engineKeysOf(act.options)

    /**
     * Every reward key act [actIndex] of [definition] can emit with any Crônica: the options of the definition and the ones its echoes can
     * create or put in place ([EchoRules.possibleOptions]).
     */
    fun engineKeysOf(definition: JourneyDefinition, actIndex: Int): Set<String> = engineKeysOf(EchoRules.possibleOptions(definition, actIndex))

    private fun engineKeysOf(options: List<JourneyOption>): Set<String> {
        val all = options.flatMap { o ->
            o.consequences + (o.prova?.let { it.onSuccess + it.onFailure + it.onRelic } ?: emptyList())
        }
        return all.mapNotNull {
            when (it) {
                is JourneyConsequence.Combat -> it.combatKey
                is JourneyConsequence.BonusReward -> BONUS_PREFIX + it.rewardKey
                else -> null
            }
        }.toSortedSet()
    }
}

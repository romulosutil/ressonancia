package br.com.ressonancia.core.content

import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.HeroId

/**
 * What a won fight (or a journey choice) pays in Diamantes. Amounts live in [CollectionCatalogue]; the engine/UI never repeat them. Since
 * 0.6.0 a reward event pays only through its achievement key ([AchievementCatalogue.keyFor]), once per profile.
 */
enum class VictoryRewardKind {
    /** Luta comum. */
    COMMON,
    /** Luta de elite (ex.: Sentinela Ancestral). */
    ELITE,
    /** Chefe (Kael). */
    BOSS,
    /**
     * O final da jornada (o evento `journey:...:complete`). Paga a conquista ENDING do final ([AchievementCatalogue]), uma vez por
     * perfil; desde a 0.6.0 "jornada concluída" não paga mais por jornada.
     */
    JOURNEY_COMPLETE,
    /** Opção "Escoltar a caravana". */
    CARAVAN
}

/**
 * Central numbers of the collection and the shop (jornada-0.3.0 sections 3-4, marks B: default rule, not balance-validated).
 * Preview, bot, shop and UI read from here.
 */
object CollectionCatalogue {
    const val REWARD_COMMON = 5
    const val REWARD_ELITE = 10
    const val REWARD_BOSS = 25
    /**
     * The ENDING achievement of a journey (B; eras-e-economia §2.2), paid once per profile: "+20 por jornada concluída" no longer exists.
     * Budget of the Presente ([AchievementCatalogue.budget]): P = 5+5+5+10+10+5+25+5 (route keys + ending) + 10+10 (the two oneoff) = 90.
     * C = what the 5.0-J.2 shop sells (7 cards: the 6 of 0.3.0 + Bigorna Firme; first one at [FIRST_PURCHASE_PRICE]) = 20 + 6×40 = 260,
     * so r = P/C = 0,346 (target band 0,25..0,35). With the two cards that failed the sidegrade parity back on sale (C = 340): r = 0,265.
     * The ending went 20 -> 5 (the minimal cut: one key; acts 1-2 still pay the 20 of the first purchase at the merchant of act 3, and no
     * fight number changes). The catalogue test reads C from the ruleset, never a fixed number.
     */
    const val REWARD_ENDING = 5
    const val REWARD_CARAVAN = 10
    /** Price of one collectible card, in Diamantes. */
    const val CARD_PRICE = 40
    /** Price of the FIRST card a profile buys (T: fits the merchant of act 3); see [br.com.ressonancia.core.collection.PlayerCollection.nextPriceFor]. */
    const val FIRST_PURCHASE_PRICE = 20
    /** One-time achievement payout in Diamantes (T): first victory over Kael and first "Em uníssono". */
    const val ACHIEVEMENT_BONUS = 10

    /**
     * B5.12: the values of Voltéria's keys (eras-e-economia §2.2), its own table so the Presente's ([REWARD_COMMON]...) never moves.
     * P(volteria) = 10+10 (act 1) + 10+10 (act 2, fight and bonus) + 25 (Executor) + 35 (Aurora) + 30 (ending) + 5×5 (the echo scenes) = 155;
     * the visit marks stay 0. C(volteria) = 13 técnicas × [CARD_PRICE] = 520 (catalogue cost, no first-purchase discount), so
     * r = 155/520 = 0,298. Room up to 160 for the "final da lembrança" (0.7).
     */
    const val VOLTERIA_REWARD_COMMON = 10
    const val VOLTERIA_REWARD_CARAVAN = 10
    const val VOLTERIA_REWARD_ELITE = 25
    const val VOLTERIA_REWARD_BOSS = 35
    const val VOLTERIA_REWARD_ENDING = 30
    /** B5.12: each echo variant's SCENE key of Voltéria (seen, then credited by key once the era pays, B5.13). */
    const val VOLTERIA_REWARD_ECHO_SCENE = 5

    /** What [kind] is worth in era [eraId] (the Presente's table for any era without its own). */
    fun rewardFor(kind: VictoryRewardKind, eraId: String): Int =
        if (eraId != EraCatalogue.FUTURO_VOLTERIA) rewardFor(kind) else when (kind) {
            VictoryRewardKind.COMMON -> VOLTERIA_REWARD_COMMON
            VictoryRewardKind.ELITE -> VOLTERIA_REWARD_ELITE
            VictoryRewardKind.BOSS -> VOLTERIA_REWARD_BOSS
            VictoryRewardKind.JOURNEY_COMPLETE -> VOLTERIA_REWARD_ENDING
            VictoryRewardKind.CARAVAN -> VOLTERIA_REWARD_CARAVAN
        }

    fun rewardFor(kind: VictoryRewardKind): Int = when (kind) {
        VictoryRewardKind.COMMON -> REWARD_COMMON
        VictoryRewardKind.ELITE -> REWARD_ELITE
        VictoryRewardKind.BOSS -> REWARD_BOSS
        VictoryRewardKind.JOURNEY_COMPLETE -> REWARD_ENDING
        VictoryRewardKind.CARAVAN -> REWARD_CARAVAN
    }

    /** Unlocked from the start; also the default deck (in this order, the same order T.2 builds the deck). */
    fun baseAbilities(heroId: HeroId): List<CardAbilityId> = when (heroId) {
        HeroId.RHEN -> listOf(CardAbilityId.IMPACTO_ALVORECER, CardAbilityId.POSTURA_LEAO, CardAbilityId.INVESTIDA_RUBRA)
        HeroId.ILSA -> listOf(CardAbilityId.PRISAO_CRISTAL, CardAbilityId.ELO_INSPIRACAO, CardAbilityId.VEU_ESPELHADO)
    }

    /**
     * 0.7.0 (5.0-J.4, B4): kit base de 3 ações de nível 1 por herói no J.4. Direito derivado do ruleset, nunca gravado no save.
     * Rhen: Golpe de Forja, Muralha Rubra, Clamor da Forja. Ilsa: Agulha de Cristal, Elo de Ressonância, Véu Espelhado.
     */
    fun j4BaseAbilities(heroId: HeroId): List<CardAbilityId> = when (heroId) {
        HeroId.RHEN -> listOf(CardAbilityId.GOLPE_DE_FORJA, CardAbilityId.MURALHA_RUBRA, CardAbilityId.CLAMOR_DA_FORJA)
        HeroId.ILSA -> listOf(CardAbilityId.AGULHA_DE_CRISTAL, CardAbilityId.ELO_DE_RESSONANCIA, CardAbilityId.VEU_ESPELHADO)
    }

    /** Cartas iniciais de [heroId] sob [config] (kit novo quando [RulesetConfig.baseKitJ4] estiver ligado). */
    fun baseAbilities(heroId: HeroId, config: RulesetConfig): List<CardAbilityId> =
        if (config.baseKitJ4) j4BaseAbilities(heroId) else baseAbilities(heroId)

    /** As cartas iniciais do kit antigo que viraram alternativas na coleção quando [RulesetConfig.baseKitJ4] está ativo. */
    val j4ReplacedBaseIds: Set<CardAbilityId> = setOf(
        CardAbilityId.IMPACTO_ALVORECER, CardAbilityId.POSTURA_LEAO,
        CardAbilityId.INVESTIDA_RUBRA, CardAbilityId.PRISAO_CRISTAL
    )

    /**
     * The collectible Pontes of the catalogue (owner: the pair). Like [collectibleAbilities], this is the catalogue of cards that exist
     * beyond the base ones (it defines the owner and the unlock bookkeeping), NOT the shop: what is for sale comes from the local journey
     * ruleset ([isForSale], [priceOf]), the one source of truth. Each unlock gives the 3 physical copies.
     */
    val collectibleBridgeAbilities: List<CardAbilityId> = listOf(CardAbilityId.PONTE_DE_GEADA, CardAbilityId.ALVORADA_DUPLA)

    /**
     * The non-base cards of [heroId] in the catalogue (for sale or not; [ownerOf] reads it). For sale = [shopAbilities]; a card that left
     * the shop stays here, so a profile that unlocked it keeps it (and its owner).
     */
    fun collectibleAbilities(heroId: HeroId): List<CardAbilityId> = when (heroId) {
        HeroId.RHEN -> listOf(
            CardAbilityId.CORTE_SOLAR, CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.BRADO_RUBRO, CardAbilityId.BIGORNA_FIRME,
            // 0.6.0 Etapa 5: técnicas de Voltéria (out of the shop; only loaned in the Voltéria journey).
            CardAbilityId.CANHAO_DE_FORJA, CardAbilityId.NUCLEO_GIRATORIO, CardAbilityId.QUEDA_DA_BIGORNA, CardAbilityId.MARTELO_DO_COLOSSO,
            CardAbilityId.FORNALHA_AZUL, CardAbilityId.ULTIMO_COMPASSO
        )
        HeroId.ILSA -> listOf(
            CardAbilityId.LANCA_DE_CRISTAL, CardAbilityId.NEVASCA_FINA, CardAbilityId.GEADA_PROTETORA, CardAbilityId.RUNA_DA_FISSURA,
            // 0.6.0 Etapa 5: técnicas de Voltéria (out of the shop; only loaned in the Voltéria journey).
            CardAbilityId.GAIOLA_DE_PRISMAS, CardAbilityId.SENTENCA_EM_CONTAGEM, CardAbilityId.FIO_CONDUTOR, CardAbilityId.IGNICAO_COMPARTILHADA,
            CardAbilityId.COLMEIA_DE_LUZ, CardAbilityId.ESPELHO_REVERSO
        )
    }

    /**
     * 0.7.0 Etapa 1 (5.0-J.4, B10): pacote comercial da linha Técnicas (3 habilidades do mesmo herói).
     */
    data class TechniquePack(
        val packId: String,
        val namePt: String,
        val heroId: HeroId,
        val abilities: List<CardAbilityId>
    )

    val j4TechniquePacks: List<TechniquePack> = listOf(
        TechniquePack(
            packId = "furia_de_ki",
            namePt = "Fúria de Ki",
            heroId = HeroId.RHEN,
            abilities = listOf(CardAbilityId.ONDA_DO_SOL_NASCENTE, CardAbilityId.DESPERTAR_RUBRO, CardAbilityId.FORTALEZA_DA_TERRA)
        ),
        TechniquePack(
            packId = "lamina_lendaria",
            namePt = "Lâmina Lendária",
            heroId = HeroId.RHEN,
            abilities = listOf(CardAbilityId.GATILHO_CONTINUO, CardAbilityId.CRUZ_DO_AMANHECER, CardAbilityId.GUARDA_LARGA)
        ),
        TechniquePack(
            packId = "grande_rota",
            namePt = "Grande Rota",
            heroId = HeroId.RHEN,
            abilities = listOf(CardAbilityId.CORTE_DO_OGRO, CardAbilityId.LAMINA_DE_FERRO_NEGRO, CardAbilityId.VONTADE_DO_REI)
        ),
        TechniquePack(
            packId = "gelo_sagrado",
            namePt = "Gelo Sagrado",
            heroId = HeroId.ILSA,
            abilities = listOf(CardAbilityId.NEVASCA_DE_DIAMANTES, CardAbilityId.SENTENCA_DA_AURORA, CardAbilityId.RELICARIO_DE_CRISTAL)
        ),
        TechniquePack(
            packId = "invocacoes",
            namePt = "Invocações",
            heroId = HeroId.ILSA,
            abilities = listOf(CardAbilityId.DRAGAO_DO_CREPUSCULO, CardAbilityId.GUARDIAO_RUBI, CardAbilityId.PACTO_ANTIGO)
        ),
        TechniquePack(
            packId = "alquimia",
            namePt = "Alquimia",
            heroId = HeroId.ILSA,
            abilities = listOf(CardAbilityId.TRANSMUTACAO_DE_BATALHA, CardAbilityId.MURALHA_ALQUIMICA, CardAbilityId.TROCA_EQUIVALENTE)
        )
    )

    /**
     * 0.7.0 Etapa 1 (5.0-J.4, B10): técnicas dos 6 pacotes da linha Técnicas (fora da loja nesta versão; liberadas em teste apenas por
     * empréstimo em memória).
     */
    fun j4TechniqueAbilities(heroId: HeroId): List<CardAbilityId> =
        j4TechniquePacks.filter { it.heroId == heroId }.flatMap { it.abilities }

    /** Every non-Ponte ability of the hero, base first. */
    fun ownedAbilities(heroId: HeroId): List<CardAbilityId> = baseAbilities(heroId) + collectibleAbilities(heroId)

    /**
     * Habilidades do herói na coleção/deck sob [config]. No J.4 ([RulesetConfig.baseKitJ4]) começa com o kit base novo
     * (direito derivado), depois as antigas iniciais substituídas (se o perfil as tiver), as colecionáveis e as técnicas J.4.
     */
    fun ownedAbilities(heroId: HeroId, config: RulesetConfig): List<CardAbilityId> =
        if (!config.baseKitJ4) ownedAbilities(heroId)
        else (j4BaseAbilities(heroId) + baseAbilities(heroId).filter { it in j4ReplacedBaseIds } + collectibleAbilities(heroId) + j4TechniqueAbilities(heroId)).distinct()

    /** The hero a card belongs to; null for Ponte Flamejante (shared, always in the deck). */
    fun ownerOf(abilityId: CardAbilityId): HeroId? = HeroId.entries.firstOrNull {
        abilityId in ownedAbilities(it) || abilityId in j4BaseAbilities(it) || abilityId in j4TechniqueAbilities(it)
    }

    /** Unlocked on a new profile: the base three of each hero. */
    val initialUnlocked: Map<HeroId, Set<CardAbilityId>> get() = HeroId.entries.associateWith { baseAbilities(it).toSet() }

    private fun isSellableCatalogCard(abilityId: CardAbilityId): Boolean =
        abilityId in collectibleBridgeAbilities ||
            ownerOf(abilityId)?.let { abilityId in collectibleAbilities(it) || abilityId in j4TechniqueAbilities(it) } == true

    /**
     * True when [abilityId] is for sale / unlockable now: listed in [RulesetCatalogue.closedTestJourneyRuleset]'s
     * [RulesetConfig.collectibleAbilities] (the one source of truth; a card that failed the sidegrade parity is out of it) and a
     * collectible card or approved técnica of the catalogue (never a base card or the base Ponte).
     */
    fun isForSale(abilityId: CardAbilityId): Boolean = isForSale(abilityId, RulesetCatalogue.closedTestJourneyRuleset)

    /** [isForSale] for the shop of [config] (the budget test reads the 5.0-J.2 shop through it). */
    fun isForSale(abilityId: CardAbilityId, config: RulesetConfig): Boolean =
        abilityId in config.collectibleAbilities && isSellableCatalogCard(abilityId)

    /** Every card on sale in the shop of [config], in catalogue order (Rhen, Ilsa, Pontes, then J.4 Técnicas). */
    fun forSale(config: RulesetConfig = RulesetCatalogue.closedTestJourneyRuleset): List<CardAbilityId> =
        (HeroId.entries.flatMap { collectibleAbilities(it) } + collectibleBridgeAbilities + HeroId.entries.flatMap { j4TechniqueAbilities(it) })
            .filter { isForSale(it, config) }

    /** The cards of [heroId] on sale, in catalogue order. */
    fun shopAbilities(heroId: HeroId): List<CardAbilityId> = collectibleAbilities(heroId).filter { isForSale(it) }

    /** As técnicas J.4 de [heroId] aprovadas na paridade e à venda na loja de Diamantes. */
    fun shopTechniqueAbilities(heroId: HeroId): List<CardAbilityId> = j4TechniqueAbilities(heroId).filter { isForSale(it) }

    /** The Pontes on sale, in catalogue order. */
    val shopBridgeAbilities: List<CardAbilityId> get() = collectibleBridgeAbilities.filter { isForSale(it) }

    /** Price in Diamantes of [abilityId], or null when it is not for sale (base card, base Ponte, or a card out of the shop). */
    fun priceOf(abilityId: CardAbilityId): Int? = if (isForSale(abilityId)) CARD_PRICE else null
}

/**
 * Placeholder for the future (F) rewarded-ad bonus after a fight or journey result (GDD 13.1). No UI, no SDK, no network and
 * no charge in 0.3.0: the app only ever uses [NoBonusOffers].
 */
interface BonusOfferPolicy {
    /** A bonus to offer after [victoryId], or null (always null in 0.3.0). */
    fun offerAfterResult(victoryId: String, kind: VictoryRewardKind): BonusOffer?
}

/** A bonus the player could take (future). [extraDiamonds] would be added through the same idempotent reward path. */
data class BonusOffer(val id: String, val extraDiamonds: Int)

object NoBonusOffers : BonusOfferPolicy {
    override fun offerAfterResult(victoryId: String, kind: VictoryRewardKind): BonusOffer? = null
}

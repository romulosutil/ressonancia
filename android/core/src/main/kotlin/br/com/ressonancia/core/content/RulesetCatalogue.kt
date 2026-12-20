package br.com.ressonancia.core.content

import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.effects.HeroTargetSpec
import kotlinx.serialization.Serializable

@Serializable
data class CardRankSpec(
    val rank: CardRank,
    val baseDamage: Int = 0,
    val hitsAllEnemies: Boolean = false,
    val removesGuardBeforeHit: Boolean = false,
    val scorchStacksToApply: Int = 0,
    val appliesFreeze: Boolean = false,
    val secondaryEnemyDamage: Int = 0,
    val appliesStun: Boolean = false,
    val appliesShatter: Boolean = false,
    val selfGuardGain: Int = 0,
    val allyGuardGain: Int = 0,
    val allHeroesGuardGain: Int = 0,
    val veilReflectionAmount: Int = 0,
    val appliesVeilDebuffProtection: Boolean = false,
    val appliesProvoke: Boolean = false,
    val postureDamageReductionPct: Int = 0,
    val postureCounterAttack: Int = 0,
    val appliesPostureDebuffImmunity: Boolean = false,
    val rhenNextAttackBonusFixed: Int = 0,
    val promotionMaxTargets: Int = 0,
    val promotionOnlyBronzeTargets: Boolean = false,
    val exilesEntireStackOnPlay: Boolean = false,
    val effectTextPt: String,
    val targetSummaryPt: String,
    // 0.6.0 Etapa 5 (técnicas de Voltéria). Zero in every older card, so their compiled ops stay the same.
    /** OP-1 Sincronia (B5.3): +N fixed on the card's hit if a card or the Supremo of the partner already hit that enemy this turn. */
    val syncBonusFixed: Int = 0,
    /** OP-4 (B5.5): Carga removed from the primary target when it is a living boss or elite. */
    val bossChargeReduction: Int = 0,
    /** P-2 (B5.6, POSTURE only): +N fixed on the hero's own next Attack card this turn. */
    val selfNextAttackBonusFixed: Int = 0,
    /** OP-3 golpe adiado (B5.4): damage of a mark on the primary target that detonates at the start of the end of the turn. */
    val delayedDamage: Int = 0,
    /** OP-3: after the delayed hit, the target (if it still stands) gets Estilhaçar. Requires [delayedDamage]. */
    val delayedAppliesShatter: Boolean = false,
    /** OP-2 golpes múltiplos (0.7.0, R3): quantidade de golpes de [baseDamage] com soma por alvo e transbordo. */
    val hits: Int = 1
)

@Serializable
data class CardDefinition(
    val abilityId: CardAbilityId,
    val namePt: String,
    val cardType: CardType,
    val flavorTextPt: String,
    val copiesPerDeck: Int = 3,
    val ranks: Map<CardRank, CardRankSpec>,
    val keywordsUsed: List<String> = emptyList(),
    val supplementaryRulePt: String? = null,
    /** Catalogue-only (never part of AdventureState/CombatState): what the card prepares for / takes from the partner. See [SynergyRules]. */
    val synergyTags: Set<SynergyTag> = emptySet(),
    /** One sentence for the deck/collection screens saying how the card works with the partner's cards. No numbers (they live in the ranks). */
    val synergyPt: String? = null,
    val allyGuardTarget: HeroTargetSpec = HeroTargetSpec.PARTNER,
    val alternativeTo: CardAbilityId? = null,
    val tradeoffTextPt: String? = null,
    val rarity: CardRarity = CardRarity.COMMON,
    /** Era the card belongs to (B5.1; [EraCatalogue] id), ou null para cartas da linha Técnicas (B10). */
    val eraId: String? = EraCatalogue.PRESENTE,
    /** A Ponte that only exists for one pair (B5.8): [DeckRules.validateBridge] refuses it for any other pair. null = any pair. */
    val bridgePair: Set<HeroId>? = null,
    /** Linha comercial/organizacional fora das eras (B10: `"tecnicas"` para os 6 pacotes de técnicas; null para Presente e Voltéria). */
    val lineId: String? = null,
    /** Pacote dentro da linha Técnicas (`"furia_de_ki"`, `"lamina_lendaria"`, etc.); null fora dela. */
    val packId: String? = null,
    /** True para as 18 técnicas de pacote: dispara cut-in no playback quando [RulesetConfig.techniqueCutIn] = true (B9). */
    val isTechniquePack: Boolean = false
) {
    fun spec(rank: CardRank): CardRankSpec = ranks.getValue(rank)
}

@Serializable
data class UltimateDefinition(
    val ultimateId: UltimateId,
    val heroId: HeroId,
    val namePt: String,
    val flavorTextPt: String,
    val effectTextPt: String,
    val baseDamage: Int,
    val hitsAllEnemies: Boolean,
    val removesGuardBeforeHit: Boolean,
    val bossChargeReduction: Int = 0,
    val allHeroesGuardGain: Int = 0
)

/**
 * Rhen's Ímpeto (E1): +1 Centelha at the start of Rhen's turn if Rhen dealt damage to an enemy with a card or Supremo in the
 * turn before (Ressonância and reactions such as Postura/Véu counter-damage do not count). The Centelha goes through the normal
 * gain rules (Caído, Supremo pronto, 2-per-turn cap, 6/6 meter), so it counts in the cap and feeds the Brasa Crescente.
 * Rhen Caído never gains it.
 */
@Serializable
enum class RhenImpetoMode {
    /** No Ímpeto (T.1/T.2). */
    OFF,
    /** Every turn that follows a turn in which Rhen dealt damage. */
    EVERY_TURN,
    /** At most once every 2 turns: not in the turn right after a turn in which the Ímpeto was granted. */
    EVERY_OTHER_TURN
}

/**
 * Quebra em Dupla (docs/quebra-em-dupla-5.0-J.5.md; numbers T). The xBreak fields are the N of "Quebra N": how many cards of the pair, at
 * least one of each hero, break that enemy's charged blow. The numbers of each group level come from [JourneyBalance.duoBreakScales]
 * (applied by [JourneyBalance.levelConfig]); [encounters] replaces the composition of a fight of the journey by its combat key.
 */
@Serializable
data class DuoBreakConfig(
    val alphaMaxHp: Int,
    val alphaBiteDamage: Int,
    /** Added to the own Mordida/Golpe of each enemy that attacks in the Chamado da Matilha, the Alfa included. */
    val packCallBonus: Int,
    val alphaBreak: Int,
    val sentinelaHeavyStrikeDamage: Int,
    val sentinelaBreak: Int,
    val ancestralBreak: Int,
    val kaelBreak: Int,
    val encounters: Map<String, JourneyEncounterOverride>
)

/** One fight of a journey under a ruleset with [RulesetConfig.duoBreak]: who fights and, when given, its title and the text of the option. */
@Serializable
data class JourneyEncounterOverride(val enemies: List<EnemyKind>, val titlePt: String? = null, val scenePt: String? = null)

@Serializable
data class RulesetConfig(
    val rulesetVersion: String = "5.0-B.3",
    val contentVersion: String = "0.1.0",
    val rhenMaxHp: Int = 80,
    val ilsaMaxHp: Int = 60,
    val initialInitiative: HeroId = HeroId.ILSA,
    val handTargetPositions: Int = 6,
    val paidActionsPerTurn: Int = 3,
    val freeMovesPerTurn: Int = 1,
    val sparkMeterMax: Int = 6,
    val sparkTurnCapPerHero: Int = 2,
    val ultimateWindowTurns: Int = 2,
    val ultimateExpiredResetSparks: Int = 3,
    val rhenBrasaPctPerSpark: Int = 5,
    val rhenBrasaMaxPct: Int = 30,
    val ilsaCalmariaSparks: Int = 1,
    val fixedBonusCap: Int = 15,
    val offensivePctCap: Int = 100,
    val defensiveReductionPctCap: Int = 60,
    val scorchPctPerStack: Int = 10,
    val scorchMaxStacks: Int = 3,
    val scorchDurationTurns: Int = 2,
    val shatterBonusPct: Int = 50,
    val resistanceFutureTurnsAfterApplication: Int = 2, // T, T+1, T+2
    val resonanceFixedDamage: Int = 50,
    val rhenUltimateDamage: Int = 60,
    val campfirePrepareHealAmount: Int = 20,
    val campfirePrepareBridgeBonusFixed: Int = 4,
    val fallenPostVictoryRecoveryPct: Int = 25,
    val furiaStartTurn: Int = 10,
    val furiaDamagePerTurn: Int = 4,
    val specialMitigationPctPerChargeRemoved: Int = 20,
    val specialMitigationMaxPoints: Int = 2,
    val ecoLoboMaxHp: Int = 35,
    val ecoLoboBiteDamage: Int = 8,
    val ecoLoboComplementaryTargets: Boolean = true,
    val ecoLoboHowlBuff: Int = 3,
    val sentinelaMaxHp: Int = 45,
    val sentinelaGuardGain: Int = 10,
    val sentinelaStrikeDamage: Int = 8,
    /** Sentinela Ancestral (0.3.0, elite of the journey; only 5.0-J.1 spawns it, scaled per level by JourneyBalance). Defaults = act 4 numbers. */
    val ancestralMaxHp: Int = 230,
    val ancestralGuardGain: Int = 16,
    val ancestralStrikeDamage: Int = 16,
    /** Especial "Marco Ancestral" (Carga 3): primary target / the other hero. */
    val ancestralMarkPrimaryDamage: Int = 24,
    val ancestralMarkSecondaryDamage: Int = 11,
    val kaelMaxHp: Int = 540,
    val kaelPhase2ThresholdHp: Int = kaelMaxHp / 2,
    // Kael intentions (phase 1 / phase 2), before Fúria. Same values as 5.0-B.3/5.0-T.1.
    val kaelJudgmentPrimaryDamage: Int = 18,
    val kaelJudgmentPrimaryDamagePhase2: Int = 21,
    val kaelJudgmentSecondaryDamage: Int = 8,
    val kaelJudgmentSecondaryDamagePhase2: Int = 11,
    val kaelBladeDamage: Int = 12,
    val kaelBladeDamagePhase2: Int = 15,
    val kaelSweepDamage: Int = 7,
    val kaelSweepDamagePhase2: Int = 10,
    val kaelWallGuard: Int = 15,
    val kaelWallGuardPhase2: Int = 20,
    val kaelWallDamagePhase2: Int = 4,
    val kaelColdEmberDamage: Int = 6,
    val kaelColdEmberDamagePhase2: Int = 9,
    val kaelDoubleChargeDamage: Int = 5,
    val kaelDoubleChargeDamagePhase2: Int = 8,
    val rhenAttackAbility: CardAbilityId = CardAbilityId.CORTE_SOLAR,
    // Ilsa's Supremo (Reescrever Destino). Same values T.1/T.2 always had.
    val ilsaUltimateDamage: Int = 30,
    val ilsaUltimateBossChargeReduction: Int = 2,
    val ilsaUltimateGuardGain: Int = 15,
    // T.3 candidate knobs (CONFIG-NOVA, D1 §3). Every default is the T.1/T.2 behaviour, so T.1/T.2 stay byte-identical.
    /** Pack offset: the second wolf (odd ordinal) starts its Mordida/Mordida/Uivo cycle at this step (0 = both in lockstep). */
    val ecoLoboSecondWolfCycleOffset: Int = 0,
    /** Who Kael's Lâmina Cinzenta (phase 2 only) aims at. */
    val kaelBladeTargetRulePhase2: IntentionTargetRule = IntentionTargetRule.HIGHEST_HP,
    /** Who the Sentinela's second Golpe (cycle step 2) aims at. */
    val sentinelaSecondStrikeTargetRule: IntentionTargetRule = IntentionTargetRule.HIGHEST_HP,
    /** Kael's Carga at the start of the fight after the "rastros" / "vila" route (0 = GDD §9.2 "Carga zero na abertura"). */
    val kaelOpeningChargeRastros: Int = 0,
    val kaelOpeningChargeVila: Int = 0,
    /** Sparks each hero starts the Kael fight with after choosing "Descansar" at the campfire (0 = none). */
    val campfireRestOpeningSparks: Int = 0,
    // T.3-cand2 knobs (CONFIG-NOVA / REGRA-NOVA, authorised by the author). Every default is the T.2 behaviour.
    /**
     * R1: when true, "Tentar de novo" (AdventureEngine.retryCurrentCombatWithFullHp) deals the new attempt a seed derived
     * deterministically from the node's combat seed and the attempt number, instead of repeating the same seed (false = T.1/T.2).
     */
    val retryVariesSeed: Boolean = false,
    /** E1: Rhen's Ímpeto, see [RhenImpetoMode]. OFF in T.1/T.2. */
    val rhenImpetoMode: RhenImpetoMode = RhenImpetoMode.OFF,
    /**
     * Card/Supremo definitions that replace the base table for this ruleset only (empty in B.3/T.1/T.2, so they read the
     * exact base table). Read through [RulesetCatalogue.cardDefinition]/[RulesetCatalogue.ultimateDefinition], never directly.
     * RulesetConfig is a code-side catalogue entry: it is not part of SaveSnapshot, StoredRoom, the wire protocol or any digest
     * (those only record rulesetVersion/contentVersion), so these fields do not change any serialized format.
     */
    val cardOverrides: Map<CardAbilityId, CardDefinition> = emptyMap(),
    val ultimateOverrides: Map<HeroId, UltimateDefinition> = emptyMap(),
    /**
     * Abilities beyond each hero's base three that a deck of this ruleset may contain (collection/journey, 0.3.0) AND that are for sale /
     * unlockable: the one source of truth of "à venda" ([CollectionCatalogue.priceOf] reads it from the local journey ruleset). Empty in
     * T.1/T.2 and every candidate, so they list and play only the classic cards. Code-side catalogue data like [cardOverrides].
     */
    val collectibleAbilities: Set<CardAbilityId> = emptySet(),
    /**
     * 0.6.0: cards of this ruleset that are NOT for sale (they failed the sidegrade parity, cartas-mundos §7.1) but still exist in it: a
     * profile that unlocked one before keeps it and may still bring it to a deck; nobody can buy it. Never overlaps
     * [collectibleAbilities]. Code-side catalogue data, not serialized.
     */
    val unsoldAbilities: Set<CardAbilityId> = emptySet(),
    /**
     * Sobrecarga of the era of this fight (W-1, B4.5), or null (every ruleset of the catalogue: Presente, T.1/T.2, remote rooms). Only
     * [JourneyBalance.deriveConfig] sets it, from [br.com.ressonancia.core.model.CombatModifiers.overloadVariantId]; read through
     * [br.com.ressonancia.core.rules.OverloadRules]. Code-side catalogue data like [cardOverrides], not serialized.
     */
    val overload: OverloadRule? = null,
    // 0.7.0 Etapa 1 (5.0-J.4): regras novas desligadas por padrão para preservar T.1/T.2/J.1/J.2 byte a byte.
    /** R1: 1 Inspiração por herói por turno em vez de 1 por dupla (CE-6). */
    val inspirationLimitPerHero: Boolean = false,
    /** R3: golpes múltiplos OP-2 somam por alvo e transbordam pela regra do menor k. */
    val multiHitSumsPerTarget: Boolean = false,
    /** R6: técnicas de pacote mostram anúncio cut-in no playback do app. */
    val techniqueCutIn: Boolean = false,
    /** R7: bônus fixo do atacante entra apenas no alvo principal em ondas e "em cada inimigo". */
    val fixedBonusMainTargetOnly: Boolean = false,
    /** B4: substitui o kit inicial pelo kit base do J.4 como direito derivado (Elo de Inspiração sai do J.4). */
    val baseKitJ4: Boolean = false,
    /** B6: extensões EXT-1, EXT-3, EXT-4 e EXT-5 do compilador aceitas apenas no J.4. */
    val compilerJ4Extensions: Boolean = false,
    /** R2: textos e UI referem-se ao "parceiro" sem nome fixo de herói. */
    val partnerNeutralCopy: Boolean = false,
    /** Quebra em Dupla (5.0-J.5): charged blows, the Lobo Alfa, the new cycle of the Sentinela and the encounters. null everywhere else. */
    val duoBreak: DuoBreakConfig? = null
) {
    /** Abilities beyond the base three that a deck of this ruleset may carry once unlocked: for sale + kept-but-unsold. */
    /** J.4 also allows the four abilities that its new starter decks replaced. */
    val journeyAbilities: Set<CardAbilityId>
        get() = collectibleAbilities + unsoldAbilities + if (baseKitJ4) CollectionCatalogue.j4ReplacedBaseIds else emptySet()

    init {
        cardOverrides.forEach { (id, def) -> require(def.abilityId == id) { "cardOverrides[$id] define ${def.abilityId}" } }
        ultimateOverrides.forEach { (hero, def) -> require(def.heroId == hero) { "ultimateOverrides[$hero] define ${def.heroId}" } }
        require(unsoldAbilities.none { it in collectibleAbilities }) { "unsoldAbilities e collectibleAbilities se sobrepõem" }
    }
}

object RulesetCatalogue {
    // T: local experiment explicitly selected for this APK. B.3 remains reproducible.
    /** 5.0-T.1 (APK 0.2.0-0.2.3). Frozen: saves and remote rooms created with it end under these numbers. */
    val rulesetT1 = RulesetConfig(
        rulesetVersion = "5.0-T.1",
        contentVersion = "0.2.0",
        rhenAttackAbility = CardAbilityId.IMPACTO_ALVORECER
    )

    /**
     * 5.0-T.2 (APK 0.2.4): PT3 playtest "pacote A". Pack HP up, Resonance 100 and every enemy/Kael damage
     * number x1.5 rounded half-up (Math.round), written as explicit numbers (no runtime multiplier).
     * Same cards, hero HP, Kael HP and guard values as T.1, so content stays 0.2.0.
     */
    val rulesetT2 = rulesetT1.copy(
        rulesetVersion = "5.0-T.2",
        ecoLoboMaxHp = 55, // T.1: 35
        sentinelaMaxHp = 70, // T.1: 45
        resonanceFixedDamage = 100, // T.1: 50
        furiaDamagePerTurn = 6, // T.1: 4
        ecoLoboBiteDamage = 12, // T.1: 8
        ecoLoboHowlBuff = 5, // T.1: 3 (4.5 rounded up; PT3 scaled bite+howl together: 1st howl equal, 2nd 22 vs 21)
        sentinelaStrikeDamage = 12, // T.1: 8
        kaelJudgmentPrimaryDamage = 27, // T.1: 18
        kaelJudgmentPrimaryDamagePhase2 = 32, // T.1: 21
        kaelJudgmentSecondaryDamage = 12, // T.1: 8
        kaelJudgmentSecondaryDamagePhase2 = 17, // T.1: 11
        kaelBladeDamage = 18, // T.1: 12
        kaelBladeDamagePhase2 = 23, // T.1: 15
        kaelSweepDamage = 11, // T.1: 7
        kaelSweepDamagePhase2 = 15, // T.1: 10
        kaelWallDamagePhase2 = 6, // T.1: 4
        kaelColdEmberDamage = 9, // T.1: 6
        kaelColdEmberDamagePhase2 = 14, // T.1: 9
        kaelDoubleChargeDamage = 8, // T.1: 5
        kaelDoubleChargeDamagePhase2 = 12 // T.1: 8
    )


    /** Release order of two supported versions (negative when [a] is older), from the registry order; null if unknown. */
    fun compareRulesetVersions(a: String, b: String): Int? {
        val order = supportedRulesets.keys.toList()
        val ia = order.indexOf(a)
        val ib = order.indexOf(b)
        return if (ia < 0 || ib < 0) null else ia.compareTo(ib)
    }

    /** Only for creating something new (adventure, remote room, reference scenario). */
    val defaultRuleset: RulesetConfig = rulesetT2

    fun rulesetFor(rulesetVersion: String): RulesetConfig? = supportedRulesets[rulesetVersion]

    fun rulesetFor(rulesetVersion: String, contentVersion: String): RulesetConfig? =
        supportedRulesets[rulesetVersion]?.takeIf { it.contentVersion == contentVersion }

    fun isSupported(rulesetVersion: String, contentVersion: String): Boolean = rulesetFor(rulesetVersion, contentVersion) != null

    /**
     * 5.0-T.3-cand (D1 "T.3-mínimo" M1-M8, under measurement; NOT supported, NOT the default). Written as explicit numbers on
     * top of T.2. Kael damage is the T.1 numbers x1.75 (Math.round by number). Content stays 0.2.0: no card or Supremo changes.
     */
    val rulesetT3Cand = rulesetT2.copy(
        rulesetVersion = "5.0-T.3-cand",
        // M1: heavier, de-synchronised pack
        ecoLoboMaxHp = 65, // T.2: 55
        ecoLoboSecondWolfCycleOffset = 1, // T.2: 0
        // M2: Kael x1.75
        kaelJudgmentPrimaryDamage = 32, kaelJudgmentPrimaryDamagePhase2 = 37, // T.2: 27 / 32
        kaelJudgmentSecondaryDamage = 14, kaelJudgmentSecondaryDamagePhase2 = 19, // T.2: 12 / 17
        kaelBladeDamage = 21, kaelBladeDamagePhase2 = 26, // T.2: 18 / 23
        kaelSweepDamage = 12, kaelSweepDamagePhase2 = 18, // T.2: 11 / 15
        kaelColdEmberDamage = 11, kaelColdEmberDamagePhase2 = 16, // T.2: 9 / 14
        kaelDoubleChargeDamage = 9, kaelDoubleChargeDamagePhase2 = 14, // T.2: 8 / 12
        kaelWallDamagePhase2 = 7, // T.2: 6
        furiaDamagePerTurn = 7, // T.2: 6
        // M3: Fúria from turn 7
        furiaStartTurn = 7, // T.2/T.1: 10
        // M4: Resonance 130
        resonanceFixedDamage = 130, // T.2: 100
        // M5: Resistência through T+3
        resistanceFutureTurnsAfterApplication = 3, // T.2: 2
        // M6: less predictable targets
        kaelBladeTargetRulePhase2 = IntentionTargetRule.LOWEST_HP, // T.2: HIGHEST_HP
        sentinelaSecondStrikeTargetRule = IntentionTargetRule.LOWEST_HP, // T.2: HIGHEST_HP
        // M7: the route changes the Kael fight
        kaelOpeningChargeRastros = 1, kaelOpeningChargeVila = 0, // T.2: 0 / 0
        // M8: campfire dilemma
        campfirePrepareHealAmount = 10, // T.2: 20
        campfirePrepareBridgeBonusFixed = 2, // T.2: 4
        campfireRestOpeningSparks = 1 // T.2: 0
    )

    /**
     * Legacy versions kept only so old fixtures resolve explicitly: 5.0-B.x (the pre-T builds) always played with the
     * numbers of T.1 in this engine (the former silent fallback), and that mapping is now written per known version.
     */
    private val legacyEngineRulesets: Map<String, RulesetConfig> = mapOf(
        "5.0-B.2" to rulesetT1,
        "5.0-B.3" to rulesetT1
    )

    /**
     * Rules of an existing combat/adventure: always the version recorded in it, never the creation default.
     * Resolution: supported, then candidate, then explicit legacy. An unknown version throws (never T.1 by silence).
     */
    fun configFor(state: CombatState): RulesetConfig {
        val base = configForVersion(state.rulesetVersion)
        // Journey fights (5.0-J.1) carry their level, hero Vida máx. and perks: every reader (preview, bot, resolution, texts) gets the same derived config.
        val mods = state.modifiers ?: return base
        if (derivedConfigs.size > 512) derivedConfigs.clear() // bounded: a handful of (version, modifiers) pairs exist in practice
        return derivedConfigs.getOrPut(state.rulesetVersion to mods) { JourneyBalance.deriveConfig(base, mods) }
    }

    private val derivedConfigs = java.util.concurrent.ConcurrentHashMap<Pair<String, CombatModifiers>, RulesetConfig>()

    fun configFor(adventure: AdventureState): RulesetConfig = configForVersion(adventure.rulesetVersion)

    fun configForVersion(rulesetVersion: String, candidates: Map<String, RulesetConfig> = candidateRulesets): RulesetConfig =
        supportedRulesets[rulesetVersion] ?: candidates[rulesetVersion] ?: legacyEngineRulesets[rulesetVersion]
            ?: throw IllegalArgumentException(
                "Versão de regras desconhecida: \"$rulesetVersion\" (suportadas: ${supportedRulesets.keys}; candidatas: ${candidates.keys})"
            )

    /** Keyword help texts with the numbers of [config] (Chamuscar and Estilhaçar quote the scorchX and shatterX fields). */
    fun keywordExplanationsPt(config: RulesetConfig): Map<String, String> {
        // Resistência lasts T..T+n after a control; "os n turnos seguintes" is spelled out (dois in T.1/T.2, três in T.3-cand).
        val resistTurns = turnCountWordPt(config.resistanceFutureTurnsAfterApplication)
        return mapOf(
            "Guarda" to "Absorve dano antes da Vida. A Guarda dos heróis termina no início do próximo turno.",
            "Chamuscar" to "O alvo recebe ${config.scorchPctPerStack}% mais dano por acúmulo, por ${config.scorchDurationTurns} turnos. Máximo de ${config.scorchMaxStacks} acúmulos. Reaplicar renova a duração.",
            "Provocar" to "Os inimigos precisam mirar o herói que provocou, durante o tempo indicado pela carta.",
            "Congelar" to "Cancela uma intenção do inimigo. Ele já fica resistente a novo controle comum até o fim dos $resistTurns turnos seguintes. A Ressonância ignora essa resistência.",
            "Atordoar" to "Cancela uma intenção do inimigo e concede Resistência até o fim dos $resistTurns turnos seguintes. Não acumula cancelamentos com Congelar e respeita a mesma Resistência.",
            "Estilhaçar" to "A próxima carta de Ataque usada nesse alvo causa ${config.shatterBonusPct}% mais dano.",
            "Inspirada" to "A carta foi promovida e não pode se fundir neste turno.",
            "Exílio" to "A carta e as cópias fundidas ficam fora do combate até ele terminar.",
            "Em trânsito" to "A carta acabou de chegar pela Ponte. Não pode ser usada, movida nem reenviada até o fim do turno.",
            "Fuligem" to "Remove o movimento grátis do herói no próximo turno.",
            // 0.6.0 Etapa 5 (OP-1): only the Voltéria cards quote it.
            "Sincronia" to "Bônus fixo do golpe quando a dupla já atingiu o mesmo inimigo neste turno com uma carta ou o Supremo, mesmo que a Guarda tenha absorvido tudo. Ressonância e reações não contam. A prévia mostra os dois valores."
        )
    }

    /** Small counts spelled out for texts ("dois", "três"); larger ones fall back to digits. */
    fun turnCountWordPt(n: Int): String = when (n) {
        1 -> "um"; 2 -> "dois"; 3 -> "três"; 4 -> "quatro"; 5 -> "cinco"
        else -> n.toString()
    }

    /** Base card table shared by every shipped ruleset. Read it only through [cardDefinition]/[cardsFor] (config-aware). */
    private val baseCards: Map<CardAbilityId, CardDefinition> = mapOf(
        CardAbilityId.IMPACTO_ALVORECER to CardDefinition(
            abilityId = CardAbilityId.IMPACTO_ALVORECER,
            namePt = "Impacto do Alvorecer",
            cardType = CardType.ATTACK,
            flavorTextPt = "O amanhecer chega com o primeiro impacto.",
            synergyTags = setOf(SynergyTag.SETS_STUN, SynergyTag.BENEFITS_FROM_SHATTER, SynergyTag.BENEFITS_FROM_FREEZE, SynergyTag.BENEFITS_FROM_PARTNER_BUFF),
            synergyPt = "A onda atinge os inimigos que Ilsa não controla; Estilhaçar de Ilsa e o Elo reforçam o golpe principal.",
            keywordsUsed = listOf("Atordoar"),
            supplementaryRulePt = "Técnica experimental: substitui Corte Solar neste teste, com três cópias. A onda não atinge o alvo principal novamente. Não remove Guarda nem aplica Chamuscar.",
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, baseDamage = 12,
                    effectTextPt = "Cause 12 de dano a um inimigo.",
                    targetSummaryPt = "1 ação · Escolha 1 inimigo · Valores base"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, baseDamage = 18, secondaryEnemyDamage = 6,
                    effectTextPt = "Cause 18 de dano ao inimigo escolhido e 6 a cada outro inimigo.",
                    targetSummaryPt = "1 ação · Escolha o alvo principal · Onda nos demais"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, baseDamage = 26, secondaryEnemyDamage = 10, appliesStun = true,
                    effectTextPt = "Cause 26 de dano ao inimigo escolhido e 10 a cada outro inimigo. Aplique Atordoar ao alvo principal, respeitando Resistência.",
                    targetSummaryPt = "1 ação · Escolha o alvo principal · Atordoar só nele"
                )
            )
        ),
        CardAbilityId.CORTE_SOLAR to CardDefinition(
            abilityId = CardAbilityId.CORTE_SOLAR,
            namePt = "Corte Solar",
            cardType = CardType.ATTACK,
            flavorTextPt = "A lâmina risca o céu em brasa.",
            synergyTags = setOf(SynergyTag.SETS_SCORCH, SynergyTag.BENEFITS_FROM_SHATTER, SynergyTag.BENEFITS_FROM_PARTNER_BUFF),
            synergyPt = "Chamuscar deixa o alvo mais frágil para os golpes de Ilsa; Estilhaçar e o Elo reforçam o corte.",
            keywordsUsed = listOf("Chamuscar", "Guarda"),
            alternativeTo = CardAbilityId.IMPACTO_ALVORECER,
            tradeoffTextPt = "Troca: ganha Chamuscar e remoção de Guarda no Ouro; perde o dano em onda e o Atordoar do Impacto.",
            rarity = CardRarity.COMMON,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE,
                    baseDamage = 10,
                    effectTextPt = "Cause 10 de dano a um inimigo.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER,
                    baseDamage = 16,
                    scorchStacksToApply = 1,
                    effectTextPt = "Cause 16 de dano a um inimigo e aplique 1 acúmulo de Chamuscar.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD,
                    baseDamage = 26,
                    removesGuardBeforeHit = true,
                    scorchStacksToApply = 2,
                    effectTextPt = "Remova a Guarda de um inimigo antes do golpe. Cause 26 de dano e aplique 2 acúmulos de Chamuscar.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                )
            )
        ),
        CardAbilityId.POSTURA_LEAO to CardDefinition(
            abilityId = CardAbilityId.POSTURA_LEAO,
            namePt = "Postura do Leão",
            cardType = CardType.POSTURE,
            flavorTextPt = "Fiquem atrás de mim.",
            synergyTags = setOf(SynergyTag.DRAWS_ATTACKS),
            synergyPt = "Atrai os golpes para Rhen, e a Guarda de Ilsa cobre quem está na frente.",
            keywordsUsed = listOf("Provocar"),
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE,
                    appliesProvoke = true,
                    postureDamageReductionPct = 20,
                    effectTextPt = "Até o fim deste turno, os inimigos miram você e você recebe 20% menos dano.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER,
                    appliesProvoke = true,
                    postureDamageReductionPct = 35,
                    postureCounterAttack = 8,
                    effectTextPt = "Até o fim deste turno, os inimigos miram você. Receba 35% menos dano e contra-ataque com 8 de dano a cada golpe recebido.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD,
                    appliesProvoke = true,
                    postureDamageReductionPct = 35,
                    postureCounterAttack = 14,
                    appliesPostureDebuffImmunity = true,
                    effectTextPt = "Até o fim deste turno, os inimigos miram você. Receba 35% menos dano, fique imune a efeitos negativos e contra-ataque com 14 de dano a cada golpe recebido.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                )
            )
        ),
        CardAbilityId.INVESTIDA_RUBRA to CardDefinition(
            abilityId = CardAbilityId.INVESTIDA_RUBRA,
            namePt = "Investida Rubra",
            cardType = CardType.ATTACK,
            flavorTextPt = "O primeiro passo já é um golpe.",
            synergyTags = setOf(SynergyTag.BENEFITS_FROM_SHATTER, SynergyTag.BENEFITS_FROM_FREEZE, SynergyTag.BENEFITS_FROM_PARTNER_BUFF),
            synergyPt = "Aproveita o alvo Estilhaçado por Ilsa e bate nos demais enquanto ela cancela uma intenção.",
            keywordsUsed = listOf("Guarda"),
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE,
                    baseDamage = 8,
                    selfGuardGain = 4,
                    effectTextPt = "Cause 8 de dano a um inimigo e ganhe 4 de Guarda.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER,
                    baseDamage = 12,
                    selfGuardGain = 8,
                    effectTextPt = "Cause 12 de dano a um inimigo e ganhe 8 de Guarda.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD,
                    baseDamage = 18,
                    hitsAllEnemies = true,
                    selfGuardGain = 10,
                    effectTextPt = "Cause 18 de dano a todos os inimigos e ganhe 10 de Guarda.",
                    targetSummaryPt = "1 ação · Todos os inimigos · Valores base"
                )
            )
        ),
        CardAbilityId.PRISAO_CRISTAL to CardDefinition(
            abilityId = CardAbilityId.PRISAO_CRISTAL,
            namePt = "Prisão de Cristal",
            cardType = CardType.CONTROL,
            flavorTextPt = "O silêncio também pode prender.",
            synergyTags = setOf(SynergyTag.SETS_FREEZE, SynergyTag.SETS_SHATTER, SynergyTag.BENEFITS_FROM_SCORCH, SynergyTag.BENEFITS_FROM_ALLY_GUARD),
            synergyPt = "Congela e, no Ouro, Estilhaça: o próximo Ataque de Rhen aproveita. Chamuscar de Rhen aumenta o dano.",
            keywordsUsed = listOf("Congelar", "Estilhaçar"),
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE,
                    baseDamage = 8,
                    effectTextPt = "Cause 8 de dano a um inimigo.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER,
                    baseDamage = 10,
                    appliesFreeze = true,
                    effectTextPt = "Cause 10 de dano a um inimigo e congele-o.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD,
                    baseDamage = 14,
                    appliesFreeze = true,
                    appliesShatter = true,
                    effectTextPt = "Cause 14 de dano a um inimigo. Aplique Congelar e Estilhaçar.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                )
            )
        ),
        CardAbilityId.ELO_INSPIRACAO to CardDefinition(
            abilityId = CardAbilityId.ELO_INSPIRACAO,
            namePt = "Elo de Inspiração",
            cardType = CardType.INSPIRATION,
            flavorTextPt = "Sua faísca ainda pode crescer.",
            synergyTags = setOf(SynergyTag.PROMOTES_PARTNER, SynergyTag.BUFFS_PARTNER_ATTACK),
            synergyPt = "Só atua em Rhen: reforça o próximo Ataque dele ou promove as cartas dele.",
            keywordsUsed = listOf("Inspirada", "Exílio"),
            supplementaryRulePt = "A dupla pode usar 1 Elo de Inspiração por turno. As cartas promovidas ficam Inspiradas e não se fundem neste turno.",
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE,
                    rhenNextAttackBonusFixed = 4,
                    effectTextPt = "A próxima carta de Ataque de Rhen jogada neste turno causa +4 de dano.",
                    targetSummaryPt = "1 ação · Rhen · Neste turno"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER,
                    promotionMaxTargets = 1,
                    promotionOnlyBronzeTargets = true,
                    effectTextPt = "Promova 1 carta Bronze de Rhen para Prata.",
                    targetSummaryPt = "1 ação · 1 carta Bronze de Rhen"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD,
                    promotionMaxTargets = 2,
                    promotionOnlyBronzeTargets = false,
                    exilesEntireStackOnPlay = true,
                    effectTextPt = "Promova até 2 cartas de Rhen em 1 rank, até Ouro. Envie esta carta e suas cópias fundidas ao Exílio até o fim do combate.",
                    targetSummaryPt = "1 ação · Até 2 cartas de Rhen · Exila esta pilha"
                )
            )
        ),
        CardAbilityId.VEU_ESPELHADO to CardDefinition(
            abilityId = CardAbilityId.VEU_ESPELHADO,
            namePt = "Véu Espelhado",
            cardType = CardType.GUARD,
            flavorTextPt = "A luz toma o lado de quem protege.",
            synergyTags = setOf(SynergyTag.GIVES_ALLY_GUARD),
            synergyPt = "Dá Guarda a Rhen enquanto a Postura atrai os golpes.",
            keywordsUsed = listOf("Guarda"),
            allyGuardTarget = HeroTargetSpec.CHOSEN_HERO,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE,
                    allyGuardGain = 8,
                    effectTextPt = "Conceda 8 de Guarda a um aliado.",
                    targetSummaryPt = "1 ação · 1 herói · Até o próximo início"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER,
                    allyGuardGain = 12,
                    veilReflectionAmount = 4,
                    effectTextPt = "Conceda 12 de Guarda a um herói. Até o início do próximo turno, ele devolve 4 de dano por golpe direto recebido, mesmo quando a Guarda absorve tudo, se continuar de pé.",
                    targetSummaryPt = "1 ação · 1 herói · Até o próximo início"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD,
                    allHeroesGuardGain = 12,
                    appliesVeilDebuffProtection = true,
                    effectTextPt = "Conceda 12 de Guarda a cada herói. Até o início do próximo turno, cada um anula o próximo efeito negativo que receber.",
                    targetSummaryPt = "1 ação · Os dois heróis · Até o próximo início"
                )
            )
        ),
        CardAbilityId.PONTE_FLAMEJANTE to CardDefinition(
            abilityId = CardAbilityId.PONTE_FLAMEJANTE,
            namePt = "Ponte Flamejante",
            cardType = CardType.BRIDGE,
            flavorTextPt = "Sua chama alcança o outro lado.",
            synergyTags = setOf(SynergyTag.BRIDGE),
            synergyPt = "Atravessa a Ponte: a carta muda de mão e a dupla decide como usá-la.",
            keywordsUsed = listOf("Chamuscar", "Em trânsito"),
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE,
                    baseDamage = 9,
                    effectTextPt = "Cause 9 de dano a um inimigo. Esta carta também pode ser enviada à sua dupla.",
                    targetSummaryPt = "1 ação · Jogar em 1 inimigo ou Enviar à dupla"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER,
                    baseDamage = 15,
                    effectTextPt = "Cause 15 de dano a um inimigo. Esta carta também pode ser enviada à sua dupla.",
                    targetSummaryPt = "1 ação · Jogar em 1 inimigo ou Enviar à dupla"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD,
                    baseDamage = 24,
                    scorchStacksToApply = 1,
                    effectTextPt = "Cause 24 de dano a um inimigo e aplique 1 acúmulo de Chamuscar. Esta carta também pode ser enviada à sua dupla.",
                    targetSummaryPt = "1 ação · Jogar em 1 inimigo ou Enviar à dupla"
                )
            )
        ),
        // ---- 0.3.0 (5.0-J.1): alternative cards unlocked through the collection. Alternatives, not upgrades: each one trades something
        // a base card has (stun, freeze, a big single hit, a full-area Gold) for a niche. They use only effects the shared damage
        // branch of the engine resolves. Listed only by rulesets with RulesetConfig.collectibleAbilities (see cardsFor).
        CardAbilityId.LAMINA_ASCENDENTE to CardDefinition(
            abilityId = CardAbilityId.LAMINA_ASCENDENTE,
            namePt = "Lâmina Ascendente",
            cardType = CardType.ATTACK,
            flavorTextPt = "O golpe sobe e a brasa se espalha.",
            synergyTags = setOf(SynergyTag.BENEFITS_FROM_SHATTER, SynergyTag.BENEFITS_FROM_FREEZE, SynergyTag.BENEFITS_FROM_PARTNER_BUFF),
            synergyPt = "Golpeia o alvo Estilhaçado por Ilsa e espalha a onda nos outros inimigos enquanto ela congela um.",
            keywordsUsed = listOf("Guarda"),
            supplementaryRulePt = "Alternativa ao Impacto do Alvorecer: golpe menor no alvo e onda maior nos demais, sem Atordoar. A onda não atinge o alvo principal novamente.",
            alternativeTo = CardAbilityId.IMPACTO_ALVORECER,
            tradeoffTextPt = "Troca: ganha golpe menor no alvo e onda maior nos demais com remoção de Guarda no Ouro; perde o dano base concentrado e o Atordoar do Impacto.",
            rarity = CardRarity.COMMON,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, baseDamage = 9, secondaryEnemyDamage = 4,
                    effectTextPt = "Cause 9 de dano ao inimigo escolhido e 4 a cada outro inimigo.",
                    targetSummaryPt = "1 ação · Escolha o alvo principal · Onda nos demais"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, baseDamage = 13, secondaryEnemyDamage = 8,
                    effectTextPt = "Cause 13 de dano ao inimigo escolhido e 8 a cada outro inimigo.",
                    targetSummaryPt = "1 ação · Escolha o alvo principal · Onda nos demais"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, baseDamage = 18, secondaryEnemyDamage = 14, removesGuardBeforeHit = true,
                    effectTextPt = "Remova a Guarda do inimigo escolhido antes do golpe. Cause 18 de dano a ele e 14 a cada outro inimigo.",
                    targetSummaryPt = "1 ação · Escolha o alvo principal · Onda nos demais"
                )
            )
        ),
        CardAbilityId.BRADO_RUBRO to CardDefinition(
            abilityId = CardAbilityId.BRADO_RUBRO,
            namePt = "Brado Rubro",
            cardType = CardType.GUARD,
            flavorTextPt = "Um grito para a dupla inteira.",
            synergyTags = setOf(SynergyTag.GIVES_ALLY_GUARD),
            synergyPt = "Dá Guarda a Ilsa para ela controlar os inimigos sem se expor.",
            keywordsUsed = listOf("Guarda"),
            supplementaryRulePt = "Alternativa à Investida Rubra: dano pequeno e Guarda para Rhen e para a dupla. Se a dupla estiver Caída, só Rhen ganha Guarda.",
            alternativeTo = CardAbilityId.INVESTIDA_RUBRA,
            tradeoffTextPt = "Troca: ganha Guarda para a dupla; perde parte do dano direto da Investida Rubra.",
            rarity = CardRarity.COMMON,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, baseDamage = 4, selfGuardGain = 3, allyGuardGain = 3,
                    effectTextPt = "Cause 4 de dano a um inimigo. Você e sua dupla ganham 3 de Guarda.",
                    targetSummaryPt = "1 ação · 1 inimigo · Guarda para os dois"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, baseDamage = 6, selfGuardGain = 6, allyGuardGain = 6,
                    effectTextPt = "Cause 6 de dano a um inimigo. Você e sua dupla ganham 6 de Guarda.",
                    targetSummaryPt = "1 ação · 1 inimigo · Guarda para os dois"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, baseDamage = 8, selfGuardGain = 9, allyGuardGain = 9,
                    effectTextPt = "Cause 8 de dano a um inimigo. Você e sua dupla ganham 9 de Guarda.",
                    targetSummaryPt = "1 ação · 1 inimigo · Guarda para os dois"
                )
            )
        ),
        CardAbilityId.LANCA_DE_CRISTAL to CardDefinition(
            abilityId = CardAbilityId.LANCA_DE_CRISTAL,
            namePt = "Lança de Cristal",
            cardType = CardType.ATTACK,
            flavorTextPt = "O gelo abre o que a armadura fecha.",
            synergyTags = setOf(SynergyTag.SETS_SHATTER, SynergyTag.BENEFITS_FROM_SCORCH),
            synergyPt = "Rompe a Guarda e, no Ouro, deixa o alvo Estilhaçado: o próximo Ataque de Rhen causa dano extra.",
            keywordsUsed = listOf("Guarda", "Estilhaçar"),
            supplementaryRulePt = "Alternativa à Prisão de Cristal: rompe a Guarda do alvo em vez de congelar. No Ouro, deixa o alvo Estilhaçado para o próximo Ataque.",
            alternativeTo = CardAbilityId.PRISAO_CRISTAL,
            tradeoffTextPt = "Troca: ganha remoção de Guarda em todos os ranks e Estilhaçar no Ouro; perde o Congelar da Prisão de Cristal.",
            rarity = CardRarity.COMMON,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, baseDamage = 7, removesGuardBeforeHit = true,
                    effectTextPt = "Remova a Guarda de um inimigo antes do golpe. Cause 7 de dano.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, baseDamage = 10, removesGuardBeforeHit = true,
                    effectTextPt = "Remova a Guarda de um inimigo antes do golpe. Cause 10 de dano.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, baseDamage = 14, removesGuardBeforeHit = true, appliesShatter = true,
                    effectTextPt = "Remova a Guarda de um inimigo antes do golpe. Cause 14 de dano e aplique Estilhaçar.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                )
            )
        ),
        CardAbilityId.NEVASCA_FINA to CardDefinition(
            abilityId = CardAbilityId.NEVASCA_FINA,
            namePt = "Nevasca Fina",
            cardType = CardType.CONTROL,
            flavorTextPt = "Poucos flocos, em todos os lugares.",
            synergyTags = setOf(SynergyTag.SETS_FREEZE, SynergyTag.BENEFITS_FROM_SCORCH, SynergyTag.BENEFITS_FROM_ALLY_GUARD),
            synergyPt = "Congela o alvo no Ouro e fere todos: Rhen termina o grupo com golpes em área.",
            keywordsUsed = listOf("Congelar"),
            supplementaryRulePt = "Alternativa à Prisão de Cristal: dano em todos os inimigos, sem Estilhaçar. No Ouro, congela só o alvo escolhido, respeitando Resistência.",
            alternativeTo = CardAbilityId.PRISAO_CRISTAL,
            tradeoffTextPt = "Troca: ganha dano em todos os inimigos; perde o foco em alvo único e o Estilhaçar no Ouro da Prisão de Cristal.",
            rarity = CardRarity.COMMON,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, baseDamage = 6, secondaryEnemyDamage = 5,
                    effectTextPt = "Cause 6 de dano ao inimigo escolhido e 5 a cada outro inimigo.",
                    targetSummaryPt = "1 ação · Escolha o alvo principal · Onda nos demais"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, baseDamage = 8, secondaryEnemyDamage = 8,
                    effectTextPt = "Cause 8 de dano ao inimigo escolhido e 8 a cada outro inimigo.",
                    targetSummaryPt = "1 ação · Escolha o alvo principal · Onda nos demais"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, baseDamage = 10, secondaryEnemyDamage = 10, appliesFreeze = true,
                    effectTextPt = "Cause 10 de dano ao inimigo escolhido e 10 a cada outro inimigo. Congele o alvo principal, respeitando Resistência.",
                    targetSummaryPt = "1 ação · Escolha o alvo principal · Congelar só nele"
                )
            )
        ),
        CardAbilityId.GEADA_PROTETORA to CardDefinition(
            abilityId = CardAbilityId.GEADA_PROTETORA,
            namePt = "Geada Protetora",
            cardType = CardType.GUARD,
            flavorTextPt = "A geada cobre quem está ao lado.",
            synergyTags = setOf(SynergyTag.GIVES_ALLY_GUARD, SynergyTag.BENEFITS_FROM_SCORCH),
            synergyPt = "Protege Rhen com Guarda, junto da Postura do Leão, e fere o inimigo que Rhen chamuscou.",
            keywordsUsed = listOf("Guarda"),
            supplementaryRulePt = "Alternativa ao Véu Espelhado: fere um inimigo e protege a dupla, sem refletir dano. Se a dupla estiver Caída, a Guarda se perde.",
            alternativeTo = CardAbilityId.VEU_ESPELHADO,
            tradeoffTextPt = "Troca: ganha dano direto e Guarda garantida para a dupla; perde o reflexo de dano e a proteção contra efeitos do Véu Espelhado.",
            rarity = CardRarity.COMMON,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, baseDamage = 6, allyGuardGain = 6,
                    effectTextPt = "Cause 6 de dano a um inimigo e conceda 6 de Guarda à sua dupla.",
                    targetSummaryPt = "1 ação · 1 inimigo · Guarda para a dupla"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, baseDamage = 8, allyGuardGain = 9,
                    effectTextPt = "Cause 8 de dano a um inimigo e conceda 9 de Guarda à sua dupla.",
                    targetSummaryPt = "1 ação · 1 inimigo · Guarda para a dupla"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, baseDamage = 10, allyGuardGain = 14,
                    effectTextPt = "Cause 10 de dano a um inimigo e conceda 14 de Guarda à sua dupla.",
                    targetSummaryPt = "1 ação · 1 inimigo · Guarda para a dupla"
                )
            )
        ),
        CardAbilityId.BIGORNA_FIRME to CardDefinition(
            abilityId = CardAbilityId.BIGORNA_FIRME,
            namePt = "Bigorna Firme",
            cardType = CardType.POSTURE,
            flavorTextPt = "Firme como pedra, inabalável como ferro.",
            synergyTags = setOf(SynergyTag.GIVES_ALLY_GUARD),
            synergyPt = "Protege a si e a Ilsa com Guarda direta, sem precisar que os inimigos ataquem.",
            keywordsUsed = listOf("Guarda"),
            supplementaryRulePt = "Alternativa à Postura do Leão: concede redução de dano e Guarda para Rhen e para a dupla. Não possui Provocar nem contra-ataque.",
            alternativeTo = CardAbilityId.POSTURA_LEAO,
            tradeoffTextPt = "Troca: ganha proteção própria maior e Guarda para a dupla; perde Provocar e o contra-ataque da Postura do Leão.",
            rarity = CardRarity.COMMON,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE,
                    postureDamageReductionPct = 30,
                    selfGuardGain = 4,
                    effectTextPt = "Até o fim do turno, Rhen recebe 30% menos dano e ganha 4 de Guarda.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER,
                    postureDamageReductionPct = 40,
                    selfGuardGain = 6,
                    allyGuardGain = 4,
                    effectTextPt = "Até o fim do turno, Rhen recebe 40% menos dano e ganha 6 de Guarda. Ilsa ganha 4 de Guarda.",
                    targetSummaryPt = "1 ação · Rhen e Ilsa · Até o fim do turno"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD,
                    postureDamageReductionPct = 50,
                    appliesPostureDebuffImmunity = true,
                    allHeroesGuardGain = 8,
                    effectTextPt = "Rhen sofre 50% menos dano e fica imune a efeitos negativos. Cada herói ganha 8 de Guarda.",
                    targetSummaryPt = "1 ação · Os dois heróis · Até o fim do turno"
                )
            )
        ),
        CardAbilityId.RUNA_DA_FISSURA to CardDefinition(
            abilityId = CardAbilityId.RUNA_DA_FISSURA,
            namePt = "Runa da Fissura",
            cardType = CardType.INSPIRATION,
            flavorTextPt = "Uma rachadura no destino de quem se opõe.",
            synergyTags = setOf(SynergyTag.SETS_SHATTER, SynergyTag.BENEFITS_FROM_SCORCH),
            synergyPt = "Estilhaça um inimigo: a próxima carta de Ataque usada nele causa mais dano.",
            keywordsUsed = listOf("Estilhaçar"),
            supplementaryRulePt = "Alternativa ao Elo de Inspiração: aplica Estilhaçar e causa dano direto. Não promove cartas. Conta como a Inspiração do turno.",
            alternativeTo = CardAbilityId.ELO_INSPIRACAO,
            tradeoffTextPt = "Troca: ganha preparar o alvo para o próximo Ataque desde o Bronze; perde toda promoção e o Exílio do Ouro.",
            rarity = CardRarity.RARE,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE,
                    baseDamage = 0,
                    appliesShatter = true,
                    effectTextPt = "Aplique Estilhaçar a um inimigo.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER,
                    baseDamage = 4,
                    appliesShatter = true,
                    effectTextPt = "Cause 4 de dano e aplique Estilhaçar a um inimigo.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD,
                    baseDamage = 6,
                    appliesShatter = true,
                    rhenNextAttackBonusFixed = 4,
                    effectTextPt = "Cause 6 de dano e aplique Estilhaçar a um inimigo. O próximo Ataque de Rhen no turno: +4.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                )
            )
        ),
        CardAbilityId.PONTE_DE_GEADA to CardDefinition(
            abilityId = CardAbilityId.PONTE_DE_GEADA,
            namePt = "Ponte de Geada",
            cardType = CardType.BRIDGE,
            flavorTextPt = "O frio cristaliza a passagem e firma o chão.",
            synergyTags = setOf(SynergyTag.BRIDGE, SynergyTag.SETS_FREEZE),
            synergyPt = "Garante Guarda a quem joga e pode congelar o inimigo no Ouro, mantendo o controle do combate.",
            keywordsUsed = listOf("Guarda", "Congelar", "Em trânsito"),
            supplementaryRulePt = "Alternativa à Ponte Flamejante: causa dano e concede Guarda a quem jogou. No Ouro, Congela o alvo respeitando Resistência. Pode ser enviada à dupla.",
            alternativeTo = CardAbilityId.PONTE_FLAMEJANTE,
            tradeoffTextPt = "Troca: ganha Guarda desde o Bronze e Congelar no Ouro; perde cerca de um terço do dano e o Chamuscar.",
            rarity = CardRarity.RARE,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE,
                    baseDamage = 7,
                    selfGuardGain = 3,
                    effectTextPt = "Cause 7 de dano a um inimigo e ganhe 3 de Guarda. Pode ir à dupla.",
                    targetSummaryPt = "1 ação · Jogar em 1 inimigo ou Enviar à dupla"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER,
                    baseDamage = 11,
                    selfGuardGain = 5,
                    effectTextPt = "Cause 11 de dano a um inimigo e ganhe 5 de Guarda. Pode ir à dupla.",
                    targetSummaryPt = "1 ação · Jogar em 1 inimigo ou Enviar à dupla"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD,
                    baseDamage = 16,
                    selfGuardGain = 6,
                    appliesFreeze = true,
                    effectTextPt = "Cause 16 de dano e congele o alvo (respeita Resistência). Ganhe 6 de Guarda. Pode ir à dupla.",
                    targetSummaryPt = "1 ação · Jogar em 1 inimigo ou Enviar à dupla"
                )
            )
        ),
        // ---- 0.7.0 Etapa 1 (ruleset 5.0-J.4, B4): kit base novo de Rhen e Ilsa ----
        CardAbilityId.GOLPE_DE_FORJA to CardDefinition(
            abilityId = CardAbilityId.GOLPE_DE_FORJA,
            namePt = "Golpe de Forja",
            cardType = CardType.ATTACK,
            flavorTextPt = "A bigorna ensinou o peso do corte.",
            synergyTags = setOf(SynergyTag.BENEFITS_FROM_SHATTER, SynergyTag.BENEFITS_FROM_PARTNER_BUFF),
            synergyPt = "Aproveita o alvo Estilhaçado e o bônus do parceiro para abrir o combate com força.",
            keywordsUsed = listOf("Sincronia", "Guarda"),
            supplementaryRulePt = "Kit base do J.4 para Rhen.",
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, baseDamage = 12,
                    effectTextPt = "Cause 12 de dano a um inimigo.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, baseDamage = 16, syncBonusFixed = 4,
                    effectTextPt = "Cause 16 de dano a um inimigo; Sincronia +4.",
                    targetSummaryPt = "1 ação · 1 inimigo · Sincronia"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, baseDamage = 24, removesGuardBeforeHit = true, syncBonusFixed = 6,
                    effectTextPt = "Remova a Guarda de um inimigo antes do golpe. Cause 24 de dano; Sincronia +6.",
                    targetSummaryPt = "1 ação · 1 inimigo · Sincronia"
                )
            )
        ),
        CardAbilityId.MURALHA_RUBRA to CardDefinition(
            abilityId = CardAbilityId.MURALHA_RUBRA,
            namePt = "Muralha Rubra",
            cardType = CardType.POSTURE,
            flavorTextPt = "Os golpes param no ferro antes de passar.",
            synergyTags = setOf(SynergyTag.DRAWS_ATTACKS),
            synergyPt = "Atrai os ataques para Rhen enquanto a Guarda do parceiro segura a linha.",
            keywordsUsed = listOf("Provocar", "Guarda"),
            supplementaryRulePt = "Kit base do J.4 para Rhen.",
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, appliesProvoke = true, selfGuardGain = 5,
                    effectTextPt = "Até o fim deste turno, os inimigos miram você e você ganha 5 de Guarda.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, appliesProvoke = true, postureDamageReductionPct = 25,
                    selfGuardGain = 6, postureCounterAttack = 6,
                    effectTextPt = "Até o fim deste turno, os inimigos miram você. Receba 25% menos dano, ganhe 6 de Guarda e contra-ataque com 6 de dano a cada golpe recebido.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, appliesProvoke = true, postureDamageReductionPct = 35,
                    selfGuardGain = 8, postureCounterAttack = 12, appliesPostureDebuffImmunity = true,
                    effectTextPt = "Até o fim deste turno, os inimigos miram você. Receba 35% menos dano, ganhe 8 de Guarda, fique imune a efeitos negativos e contra-ataque com 12 de dano a cada golpe recebido.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                )
            )
        ),
        CardAbilityId.CLAMOR_DA_FORJA to CardDefinition(
            abilityId = CardAbilityId.CLAMOR_DA_FORJA,
            namePt = "Clamor da Forja",
            cardType = CardType.INSPIRATION,
            flavorTextPt = "O som do martelo chama o próximo golpe da dupla.",
            synergyTags = setOf(SynergyTag.BUFFS_PARTNER_ATTACK, SynergyTag.GIVES_ALLY_GUARD),
            synergyPt = "Prepara o próximo Ataque do parceiro e cobre quem vai à frente.",
            keywordsUsed = listOf("Guarda"),
            supplementaryRulePt = "Kit base do J.4 para Rhen. Conta como a Inspiração de Rhen no turno.",
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, rhenNextAttackBonusFixed = 7,
                    effectTextPt = "A próxima carta de Ataque do parceiro jogada neste turno causa +7 de dano.",
                    targetSummaryPt = "1 ação · Parceiro · Neste turno"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, rhenNextAttackBonusFixed = 9, allyGuardGain = 4,
                    effectTextPt = "A próxima carta de Ataque do parceiro jogada neste turno causa +9 de dano. O parceiro ganha 4 de Guarda.",
                    targetSummaryPt = "1 ação · Parceiro · Neste turno"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, rhenNextAttackBonusFixed = 11, allyGuardGain = 6,
                    effectTextPt = "A próxima carta de Ataque do parceiro jogada neste turno causa +11 de dano. O parceiro ganha 6 de Guarda.",
                    targetSummaryPt = "1 ação · Parceiro · Neste turno"
                )
            )
        ),
        CardAbilityId.AGULHA_DE_CRISTAL to CardDefinition(
            abilityId = CardAbilityId.AGULHA_DE_CRISTAL,
            namePt = "Agulha de Cristal",
            cardType = CardType.ATTACK,
            flavorTextPt = "Um estilete claro acerta o ponto exato.",
            synergyTags = setOf(SynergyTag.SETS_FREEZE, SynergyTag.SETS_SHATTER, SynergyTag.BENEFITS_FROM_PARTNER_BUFF, SynergyTag.BENEFITS_FROM_SCORCH),
            synergyPt = "Ganha com o bônus do parceiro e, no Ouro, congela e estilhaça para o próximo Ataque dele.",
            keywordsUsed = listOf("Sincronia", "Congelar", "Estilhaçar"),
            supplementaryRulePt = "Kit base do J.4 para Ilsa.",
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, baseDamage = 8,
                    effectTextPt = "Cause 8 de dano a um inimigo.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, baseDamage = 11, syncBonusFixed = 3,
                    effectTextPt = "Cause 11 de dano a um inimigo; Sincronia +3.",
                    targetSummaryPt = "1 ação · 1 inimigo · Sincronia"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, baseDamage = 15, appliesFreeze = true, appliesShatter = true,
                    effectTextPt = "Cause 15 de dano a um inimigo. Aplique Congelar e Estilhaçar.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                )
            )
        ),
        CardAbilityId.ELO_DE_RESSONANCIA to CardDefinition(
            abilityId = CardAbilityId.ELO_DE_RESSONANCIA,
            namePt = "Elo de Ressonância",
            cardType = CardType.INSPIRATION,
            flavorTextPt = "A frequência da dupla responde ao toque de qualquer um.",
            synergyTags = setOf(SynergyTag.PROMOTES_PARTNER, SynergyTag.BUFFS_PARTNER_ATTACK),
            synergyPt = "Atua no parceiro: reforça o próximo Ataque ou promove uma carta até Ouro.",
            keywordsUsed = listOf("Inspirada"),
            supplementaryRulePt = "Kit base do J.4 para Ilsa; substitui o Elo de Inspiração. Cada herói resolve uma Inspiração por turno.",
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, rhenNextAttackBonusFixed = 8,
                    effectTextPt = "A próxima carta de Ataque do parceiro jogada neste turno causa +8 de dano.",
                    targetSummaryPt = "1 ação · Parceiro · Neste turno"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, promotionMaxTargets = 1, promotionOnlyBronzeTargets = false,
                    effectTextPt = "Promova 1 carta do parceiro que não seja Ouro.",
                    targetSummaryPt = "1 ação · 1 carta do parceiro abaixo de Ouro"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, promotionMaxTargets = 1, promotionOnlyBronzeTargets = false, rhenNextAttackBonusFixed = 6,
                    effectTextPt = "Promova 1 carta do parceiro que não seja Ouro. A próxima carta de Ataque do parceiro jogada neste turno causa +6 de dano.",
                    targetSummaryPt = "1 ação · 1 carta do parceiro abaixo de Ouro"
                )
            )
        ),
        // ---- 0.7.0 Etapa 1, Passo 2 (ruleset 5.0-J.4): técnicas da linha Técnicas ----
        CardAbilityId.GATILHO_CONTINUO to CardDefinition(
            abilityId = CardAbilityId.GATILHO_CONTINUO,
            namePt = "Gatilho Contínuo",
            cardType = CardType.ATTACK,
            flavorTextPt = "A lâmina dispara em cadência até o alvo ceder e o corte seguir adiante.",
            synergyTags = setOf(SynergyTag.BENEFITS_FROM_SHATTER, SynergyTag.BENEFITS_FROM_PARTNER_BUFF),
            synergyPt = "Aproveita Sincronia alta depois do golpe do parceiro e abre Estilhaçar em múltiplos alvos.",
            keywordsUsed = listOf("Sincronia", "Guarda"),
            supplementaryRulePt = "Cada golpe soma no alvo pelo menor número de acertos que o abate; sobrando golpes, transbordam para o próximo inimigo vivo (sem bônus fixo).",
            alternativeTo = CardAbilityId.GOLPE_DE_FORJA,
            tradeoffTextPt = "Troca: multiplica os golpes com Sincronia alta, remove Guarda no Ouro e transborda ao abater; perde o dano único alto sem depender da Sincronia.",
            rarity = CardRarity.RARE,
            eraId = null,
            lineId = "tecnicas",
            packId = "lamina_lendaria",
            isTechniquePack = true,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, hits = 2, baseDamage = 4, syncBonusFixed = 6,
                    effectTextPt = "Desfere 2×4 de dano em um inimigo (soma por alvo e transborda); Sincronia +6.",
                    targetSummaryPt = "1 ação · 1 inimigo · Sincronia"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, hits = 3, baseDamage = 4, syncBonusFixed = 10,
                    effectTextPt = "Desfere 3×4 de dano em um inimigo (soma por alvo e transborda); Sincronia +10.",
                    targetSummaryPt = "1 ação · 1 inimigo · Sincronia"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, hits = 4, baseDamage = 5, removesGuardBeforeHit = true, syncBonusFixed = 12,
                    effectTextPt = "Remova a Guarda de um inimigo antes do golpe. Desfere 4×5 de dano (soma por alvo e transborda); Sincronia +12.",
                    targetSummaryPt = "1 ação · 1 inimigo · Sincronia"
                )
            )
        ),
        CardAbilityId.ONDA_DO_SOL_NASCENTE to CardDefinition(
            abilityId = CardAbilityId.ONDA_DO_SOL_NASCENTE,
            namePt = "Onda do Sol Nascente",
            cardType = CardType.ATTACK,
            flavorTextPt = "Um arco incandescente rasga a arena e explode no fim do turno.",
            synergyTags = setOf(SynergyTag.SETS_SHATTER, SynergyTag.BENEFITS_FROM_PARTNER_BUFF),
            synergyPt = "Prepara Estilhaçar no Ouro para os golpes do parceiro e recebe bônus fixos do usuário na marcação.",
            keywordsUsed = listOf("Estilhaçar", "Guarda"),
            supplementaryRulePt = "Alternativa ao Golpe de Forja: a marca detona no fim do turno após a ação inimiga; consome bônus e Sobrecarga ao jogar, sem usar Estilhaçar nem abrir Sincronia. A Guarda do alvo absorve na detonação.",
            alternativeTo = CardAbilityId.GOLPE_DE_FORJA,
            tradeoffTextPt = "Troca: maior teto de dano no fim do turno, pequena Guarda própria e Estilhaçar adiado no Ouro; perde o golpe imediato e o alvo pode erguer Guarda antes da detonação.",
            rarity = CardRarity.RARE,
            eraId = null,
            lineId = "tecnicas",
            packId = "furia_de_ki",
            isTechniquePack = true,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, delayedDamage = 16, selfGuardGain = 1,
                    effectTextPt = "Marque um inimigo e ganhe 1 de Guarda neste turno. No fim do turno, ele sofre 16 de dano.",
                    targetSummaryPt = "1 ação · 1 inimigo · No fim do turno"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, delayedDamage = 22, selfGuardGain = 1,
                    effectTextPt = "Marque um inimigo e ganhe 1 de Guarda neste turno. No fim do turno, ele sofre 22 de dano.",
                    targetSummaryPt = "1 ação · 1 inimigo · No fim do turno"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, delayedDamage = 31, selfGuardGain = 1, delayedAppliesShatter = true,
                    effectTextPt = "Marque um inimigo e ganhe 1 de Guarda neste turno. No fim do turno, ele sofre 31 de dano e fica com Estilhaçar.",
                    targetSummaryPt = "1 ação · 1 inimigo · No fim do turno"
                )
            )
        ),
        CardAbilityId.DESPERTAR_RUBRO to CardDefinition(
            abilityId = CardAbilityId.DESPERTAR_RUBRO,
            namePt = "Despertar Rubro",
            cardType = CardType.INSPIRATION,
            flavorTextPt = "Uma coluna rubra sobe da lâmina e aquece os golpes dos dois aliados.",
            synergyTags = setOf(SynergyTag.BUFFS_PARTNER_ATTACK),
            synergyPt = "Prepara bônus fixo para o próximo Ataque do parceiro e do usuário no mesmo turno.",
            keywordsUsed = listOf("Guarda"),
            allyGuardTarget = HeroTargetSpec.PARTNER,
            alternativeTo = CardAbilityId.CLAMOR_DA_FORJA,
            tradeoffTextPt = "Troca: divide o bônus entre o parceiro e você (resolve mesmo se o parceiro cair); o teto só no parceiro é menor que o Clamor da Forja.",
            rarity = CardRarity.RARE,
            eraId = null,
            lineId = "tecnicas",
            packId = "furia_de_ki",
            isTechniquePack = true,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, rhenNextAttackBonusFixed = 4, selfNextAttackBonusFixed = 3,
                    effectTextPt = "O próximo Ataque do parceiro neste turno ganha +4 de dano e o seu próximo Ataque ganha +3.",
                    targetSummaryPt = "1 ação · Você e o parceiro · Este turno"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, rhenNextAttackBonusFixed = 5, selfNextAttackBonusFixed = 4,
                    effectTextPt = "O próximo Ataque do parceiro neste turno ganha +5 de dano e o seu próximo Ataque ganha +4.",
                    targetSummaryPt = "1 ação · Você e o parceiro · Este turno"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, rhenNextAttackBonusFixed = 6, selfNextAttackBonusFixed = 5, allyGuardGain = 4,
                    effectTextPt = "O próximo Ataque do parceiro neste turno ganha +6 de dano e o seu ganha +5. O parceiro ganha 4 de Guarda.",
                    targetSummaryPt = "1 ação · Você e o parceiro · Este turno"
                )
            )
        ),
        CardAbilityId.FORTALEZA_DA_TERRA to CardDefinition(
            abilityId = CardAbilityId.FORTALEZA_DA_TERRA,
            namePt = "Fortaleza da Terra",
            cardType = CardType.POSTURE,
            flavorTextPt = "Os pés afundam na pedra e o aço segura a investida inteira.",
            synergyTags = setOf(SynergyTag.DRAWS_ATTACKS),
            synergyPt = "Atrai os golpes para você e reduz o dano para manter o parceiro intacto no turno.",
            keywordsUsed = listOf("Provocar", "Guarda"),
            alternativeTo = CardAbilityId.MURALHA_RUBRA,
            tradeoffTextPt = "Troca: redução percentual mais alta desde a Prata e imunidade no Ouro; perde o contra-ataque e tem menos Guarda no Bronze que a Muralha Rubra.",
            rarity = CardRarity.COMMON,
            eraId = null,
            lineId = "tecnicas",
            packId = "furia_de_ki",
            isTechniquePack = true,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, appliesProvoke = true, postureDamageReductionPct = 10, selfGuardGain = 3,
                    effectTextPt = "Até o fim deste turno, os inimigos miram você. Receba 10% menos dano e ganhe 3 de Guarda.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, appliesProvoke = true, postureDamageReductionPct = 30, selfGuardGain = 4,
                    effectTextPt = "Até o fim deste turno, os inimigos miram você. Receba 30% menos dano e ganhe 4 de Guarda.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, appliesProvoke = true, postureDamageReductionPct = 40, selfGuardGain = 6, appliesPostureDebuffImmunity = true,
                    effectTextPt = "Até o fim deste turno, os inimigos miram você. Receba 40% menos dano, ganhe 6 de Guarda e fique imune a efeitos negativos.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                )
            )
        ),
        CardAbilityId.CRUZ_DO_AMANHECER to CardDefinition(
            abilityId = CardAbilityId.CRUZ_DO_AMANHECER,
            namePt = "Cruz do Amanhecer",
            cardType = CardType.INSPIRATION,
            flavorTextPt = "Dois cortes cruzam o ar e abrem o caminho para o golpe do parceiro.",
            synergyTags = setOf(SynergyTag.BUFFS_PARTNER_ATTACK),
            synergyPt = "Gera um acerto para abrir Sincronia do parceiro enquanto fortalece o próximo Ataque dele.",
            keywordsUsed = listOf("Guarda", "Sincronia"),
            allyGuardTarget = HeroTargetSpec.PARTNER,
            alternativeTo = CardAbilityId.CLAMOR_DA_FORJA,
            tradeoffTextPt = "Troca: causa dano imediato (abre Sincronia e resolve mesmo com o parceiro Caído); entrega menos bônus puro que o Clamor da Forja.",
            rarity = CardRarity.COMMON,
            eraId = null,
            lineId = "tecnicas",
            packId = "lamina_lendaria",
            isTechniquePack = true,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, baseDamage = 4, rhenNextAttackBonusFixed = 3,
                    effectTextPt = "Cause 4 de dano a um inimigo. O próximo Ataque do parceiro neste turno ganha +3 de dano.",
                    targetSummaryPt = "1 ação · 1 inimigo e o parceiro"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, baseDamage = 5, rhenNextAttackBonusFixed = 5,
                    effectTextPt = "Cause 5 de dano a um inimigo. O próximo Ataque do parceiro neste turno ganha +5 de dano.",
                    targetSummaryPt = "1 ação · 1 inimigo e o parceiro"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, baseDamage = 7, rhenNextAttackBonusFixed = 7, allyGuardGain = 4,
                    effectTextPt = "Cause 7 de dano a um inimigo. O próximo Ataque do parceiro neste turno ganha +7 de dano e ele ganha 4 de Guarda.",
                    targetSummaryPt = "1 ação · 1 inimigo e o parceiro"
                )
            )
        ),
        CardAbilityId.GUARDA_LARGA to CardDefinition(
            abilityId = CardAbilityId.GUARDA_LARGA,
            namePt = "Guarda Larga",
            cardType = CardType.POSTURE,
            flavorTextPt = "A prancha larga da espada bloqueia de lado e devolve no giro.",
            synergyTags = setOf(SynergyTag.DRAWS_ATTACKS),
            synergyPt = "Pune inimigos em sequência enquanto protege o parceiro dos ataques do turno.",
            keywordsUsed = listOf("Provocar", "Guarda"),
            alternativeTo = CardAbilityId.MURALHA_RUBRA,
            tradeoffTextPt = "Troca: contra-ataque maior desde o Bronze contra vários golpes; dá menos Guarda fixa e tem redução menor que a Muralha Rubra.",
            rarity = CardRarity.RARE,
            eraId = null,
            lineId = "tecnicas",
            packId = "lamina_lendaria",
            isTechniquePack = true,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, appliesProvoke = true, selfGuardGain = 1, postureDamageReductionPct = 20, postureCounterAttack = 8,
                    effectTextPt = "Ganhe 1 de Guarda neste turno. Até o fim deste turno, os inimigos miram você; receba 20% menos dano e contra-ataque com 8 de dano a cada golpe recebido.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, appliesProvoke = true, selfGuardGain = 2, postureDamageReductionPct = 30, postureCounterAttack = 12,
                    effectTextPt = "Ganhe 2 de Guarda neste turno. Até o fim deste turno, os inimigos miram você; receba 30% menos dano e contra-ataque com 12 de dano a cada golpe recebido.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, appliesProvoke = true, selfGuardGain = 3, postureDamageReductionPct = 40, postureCounterAttack = 18, appliesPostureDebuffImmunity = true,
                    effectTextPt = "Ganhe 3 de Guarda neste turno. Até o fim deste turno, os inimigos miram você; receba 40% menos dano, contra-ataque com 18 de dano a cada golpe recebido e fique imune a efeitos negativos.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                )
            )
        ),
        CardAbilityId.CORTE_DO_OGRO to CardDefinition(
            abilityId = CardAbilityId.CORTE_DO_OGRO,
            namePt = "Corte do Ogro",
            cardType = CardType.ATTACK,
            flavorTextPt = "Um corte seco parte o escudo ao meio antes de tocar o alvo.",
            synergyTags = setOf(SynergyTag.BENEFITS_FROM_SHATTER, SynergyTag.BENEFITS_FROM_PARTNER_BUFF),
            synergyPt = "Quebra a Guarda inimiga já no Bronze para liberar golpes limpos do parceiro e aproveita bônus fixos no Ouro.",
            keywordsUsed = listOf("Guarda"),
            alternativeTo = CardAbilityId.GOLPE_DE_FORJA,
            tradeoffTextPt = "Troca: remove a Guarda já no Bronze e supera no corte puro de Ouro; causa menos dano sem escudo inimigo no Bronze/Prata e não tem Sincronia.",
            rarity = CardRarity.RARE,
            eraId = null,
            lineId = "tecnicas",
            packId = "grande_rota",
            isTechniquePack = true,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, removesGuardBeforeHit = true, baseDamage = 11,
                    effectTextPt = "Remova a Guarda de um inimigo antes do golpe. Cause 11 de dano.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, removesGuardBeforeHit = true, baseDamage = 16,
                    effectTextPt = "Remova a Guarda de um inimigo antes do golpe. Cause 16 de dano.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, removesGuardBeforeHit = true, baseDamage = 30,
                    effectTextPt = "Remova a Guarda de um inimigo antes do golpe. Cause 30 de dano.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                )
            )
        ),
        CardAbilityId.LAMINA_DE_FERRO_NEGRO to CardDefinition(
            abilityId = CardAbilityId.LAMINA_DE_FERRO_NEGRO,
            namePt = "Lâmina de Ferro Negro",
            cardType = CardType.POSTURE,
            flavorTextPt = "O gume escurece como ferro temperado e devolve o choque a quem acerta.",
            synergyTags = setOf(SynergyTag.DRAWS_ATTACKS),
            synergyPt = "Combina Provocar, Guarda alta e reflexão em si, deixando o parceiro livre para atacar ou promover.",
            keywordsUsed = listOf("Provocar", "Guarda"),
            supplementaryRulePt = "Alternativa à Muralha Rubra: reflexão soma o papel defensivo à própria Postura; vale sempre a maior reflexão ativa no herói (sem somar com o Véu).",
            alternativeTo = CardAbilityId.MURALHA_RUBRA,
            tradeoffTextPt = "Troca: ganha reflexão em todos os ranks e mais Guarda pessoal na Prata e no Ouro; perde o contra-ataque e tem menos redução de dano que a Muralha Rubra.",
            rarity = CardRarity.RARE,
            eraId = null,
            lineId = "tecnicas",
            packId = "grande_rota",
            isTechniquePack = true,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, appliesProvoke = true, selfGuardGain = 4, veilReflectionAmount = 5,
                    effectTextPt = "Até o fim deste turno, os inimigos miram você. Ganhe 4 de Guarda e reflexão de 5.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, appliesProvoke = true, postureDamageReductionPct = 10, selfGuardGain = 10, veilReflectionAmount = 5,
                    effectTextPt = "Até o fim deste turno, os inimigos miram você. Receba 10% menos dano, ganhe 10 de Guarda e reflexão de 5.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, appliesProvoke = true, postureDamageReductionPct = 20, selfGuardGain = 13, veilReflectionAmount = 9, appliesPostureDebuffImmunity = true,
                    effectTextPt = "Até o fim deste turno, os inimigos miram você. Receba 20% menos dano, ganhe 13 de Guarda, reflexão de 9 e fique imune a efeitos negativos.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                )
            )
        ),
        CardAbilityId.VONTADE_DO_REI to CardDefinition(
            abilityId = CardAbilityId.VONTADE_DO_REI,
            namePt = "Vontade do Rei",
            cardType = CardType.INSPIRATION,
            flavorTextPt = "A ponta da espada ergue uma pressão que verga até os chefes.",
            synergyTags = setOf(SynergyTag.SETS_STUN, SynergyTag.BUFFS_PARTNER_ATTACK),
            synergyPt = "Corta a Carga de chefes e elites para ganhar fôlego enquanto potencializa o próximo Ataque do parceiro.",
            keywordsUsed = listOf("Atordoar"),
            alternativeTo = CardAbilityId.CLAMOR_DA_FORJA,
            tradeoffTextPt = "Troca: reduz Carga desde o Bronze e aplica Atordoar no Ouro (resolve mesmo se o parceiro cair); dá menos bônus fixo e não concede Guarda ao parceiro.",
            rarity = CardRarity.SIGNATURE,
            eraId = null,
            lineId = "tecnicas",
            packId = "grande_rota",
            isTechniquePack = true,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, rhenNextAttackBonusFixed = 4, bossChargeReduction = 1,
                    effectTextPt = "O próximo Ataque do parceiro neste turno ganha +4 de dano. Se o inimigo escolhido for chefe ou elite, reduza 1 de Carga dele.",
                    targetSummaryPt = "1 ação · 1 inimigo e o parceiro"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, rhenNextAttackBonusFixed = 6, bossChargeReduction = 1,
                    effectTextPt = "O próximo Ataque do parceiro neste turno ganha +6 de dano. Se o inimigo escolhido for chefe ou elite, reduza 1 de Carga dele.",
                    targetSummaryPt = "1 ação · 1 inimigo e o parceiro"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, rhenNextAttackBonusFixed = 5, appliesStun = true, bossChargeReduction = 1,
                    effectTextPt = "O próximo Ataque do parceiro neste turno ganha +5 de dano. Aplique Atordoar ao inimigo escolhido (respeitando Resistência) e, se for chefe ou elite, reduza 1 de Carga dele.",
                    targetSummaryPt = "1 ação · 1 inimigo e o parceiro"
                )
            )
        ),
        CardAbilityId.NEVASCA_DE_DIAMANTES to CardDefinition(
            abilityId = CardAbilityId.NEVASCA_DE_DIAMANTES,
            namePt = "Nevasca de Diamantes",
            cardType = CardType.ATTACK,
            flavorTextPt = "Cristais cintilantes varrem a frente inteira em um vendaval gelado.",
            synergyTags = setOf(SynergyTag.SETS_FREEZE, SynergyTag.SETS_SHATTER, SynergyTag.BENEFITS_FROM_PARTNER_BUFF),
            synergyPt = "Espalha dano em área para abrir Sincronia em vários inimigos e aplica Congelar e Estilhaçar no rank alto.",
            keywordsUsed = listOf("Congelar", "Estilhaçar", "Sincronia", "Guarda"),
            alternativeTo = CardAbilityId.AGULHA_DE_CRISTAL,
            tradeoffTextPt = "Troca: acerta todos os outros alvos em onda, ganha pequena Guarda própria na Prata/Ouro e mantém Congelar e Estilhaçar no Ouro; tem menos dano no alvo principal e não tem Sincronia fixa.",
            rarity = CardRarity.RARE,
            eraId = null,
            lineId = "tecnicas",
            packId = "gelo_sagrado",
            isTechniquePack = true,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, baseDamage = 7, secondaryEnemyDamage = 3,
                    effectTextPt = "Cause 7 de dano a um inimigo e uma onda de 3 de dano nos outros inimigos.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, baseDamage = 10, secondaryEnemyDamage = 5, selfGuardGain = 1,
                    effectTextPt = "Cause 10 de dano a um inimigo, uma onda de 5 de dano nos outros inimigos e ganhe 1 de Guarda neste turno.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, baseDamage = 13, secondaryEnemyDamage = 7, selfGuardGain = 1, appliesFreeze = true, appliesShatter = true,
                    effectTextPt = "Cause 13 de dano a um inimigo, aplique Congelar e Estilhaçar ao alvo principal, uma onda de 7 de dano nos outros inimigos e ganhe 1 de Guarda neste turno.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                )
            )
        ),
        CardAbilityId.SENTENCA_DA_AURORA to CardDefinition(
            abilityId = CardAbilityId.SENTENCA_DA_AURORA,
            namePt = "Sentença da Aurora",
            cardType = CardType.INSPIRATION,
            flavorTextPt = "Luzes coloridas descem do alto e selam o alvo até o encerramento do turno.",
            synergyTags = setOf(SynergyTag.SETS_SHATTER),
            synergyPt = "Aplica Estilhaçar no fim do turno para preparar o próximo ataque pesado do parceiro no turno seguinte.",
            keywordsUsed = listOf("Estilhaçar"),
            supplementaryRulePt = "Alternativa ao Elo de Ressonância: ocupa a janela de Inspiração do herói para marcar o alvo até o fim do turno (sem congelar bônus de Ataque, como em Controle).",
            alternativeTo = CardAbilityId.ELO_DE_RESSONANCIA,
            tradeoffTextPt = "Troca: substitui o bônus imediato e as promoções por dano adiado com Estilhaçar no fim do turno (útil mesmo se o parceiro estiver Caído).",
            rarity = CardRarity.RARE,
            eraId = null,
            lineId = "tecnicas",
            packId = "gelo_sagrado",
            isTechniquePack = true,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, delayedDamage = 8,
                    effectTextPt = "Marque um inimigo. No fim do turno, ele sofre 8 de dano.",
                    targetSummaryPt = "1 ação · 1 inimigo · No fim do turno"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, delayedDamage = 10, delayedAppliesShatter = true,
                    effectTextPt = "Marque um inimigo. No fim do turno, ele sofre 10 de dano e fica com Estilhaçar.",
                    targetSummaryPt = "1 ação · 1 inimigo · No fim do turno"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, delayedDamage = 15, delayedAppliesShatter = true,
                    effectTextPt = "Marque um inimigo. No fim do turno, ele sofre 15 de dano e fica com Estilhaçar.",
                    targetSummaryPt = "1 ação · 1 inimigo · No fim do turno"
                )
            )
        ),
        CardAbilityId.RELICARIO_DE_CRISTAL to CardDefinition(
            abilityId = CardAbilityId.RELICARIO_DE_CRISTAL,
            namePt = "Relicário de Cristal",
            cardType = CardType.GUARD,
            flavorTextPt = "Um prisma espesso envolve o aliado para segurar a pior investida.",
            synergyTags = setOf(SynergyTag.GIVES_ALLY_GUARD),
            synergyPt = "Concentra Guarda alta no parceiro para ele segurar Provocar ou ataques pesados do turno.",
            keywordsUsed = listOf("Guarda"),
            allyGuardTarget = HeroTargetSpec.PARTNER,
            alternativeTo = CardAbilityId.VEU_ESPELHADO,
            tradeoffTextPt = "Troca: concentra Guarda no parceiro e ganha reflexão no Ouro; só mira o parceiro (não se protege nem protege a dupla inteira e não anula efeito negativo).",
            rarity = CardRarity.COMMON,
            eraId = null,
            lineId = "tecnicas",
            packId = "gelo_sagrado",
            isTechniquePack = true,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, allyGuardGain = 5,
                    effectTextPt = "O parceiro ganha 5 de Guarda neste turno.",
                    targetSummaryPt = "1 ação · O parceiro"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, allyGuardGain = 8,
                    effectTextPt = "O parceiro ganha 8 de Guarda neste turno.",
                    targetSummaryPt = "1 ação · O parceiro"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, allyGuardGain = 13, veilReflectionAmount = 2,
                    effectTextPt = "O parceiro ganha 13 de Guarda e reflexão de 2 neste turno.",
                    targetSummaryPt = "1 ação · O parceiro"
                )
            )
        ),
        CardAbilityId.DRAGAO_DO_CREPUSCULO to CardDefinition(
            abilityId = CardAbilityId.DRAGAO_DO_CREPUSCULO,
            namePt = "Dragão do Crepúsculo",
            cardType = CardType.ATTACK,
            flavorTextPt = "Uma silhueta colossal de energia condensa acima do alvo e cai no apagar do turno.",
            synergyTags = setOf(SynergyTag.SETS_SHATTER, SynergyTag.BENEFITS_FROM_PARTNER_BUFF),
            synergyPt = "Recebe bônus fixos do usuário na marcação e entrega Estilhaçar ao fim do turno para os ataques futuros do parceiro.",
            keywordsUsed = listOf("Estilhaçar", "Guarda"),
            supplementaryRulePt = "Alternativa à Agulha de Cristal: a marca detona no fim do turno; consome bônus e Sobrecarga ao jogar, não usa Estilhaçar nem abre Sincronia, e o Estilhaçar aplicado fica para o turno seguinte.",
            alternativeTo = CardAbilityId.AGULHA_DE_CRISTAL,
            tradeoffTextPt = "Troca: maior teto de dano adiado, Guarda própria ao marcar e Estilhaçar já na Prata; perde o impacto imediato e o Congelar no Ouro, além de ficar sujeito à Guarda erguida pelo inimigo.",
            rarity = CardRarity.SIGNATURE,
            eraId = null,
            lineId = "tecnicas",
            packId = "invocacoes",
            isTechniquePack = true,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, delayedDamage = 13, selfGuardGain = 2,
                    effectTextPt = "Marque um inimigo e ganhe 2 de Guarda neste turno. No fim do turno, ele sofre 13 de dano.",
                    targetSummaryPt = "1 ação · 1 inimigo · No fim do turno"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, delayedDamage = 18, selfGuardGain = 2, delayedAppliesShatter = true,
                    effectTextPt = "Marque um inimigo e ganhe 2 de Guarda neste turno. No fim do turno, ele sofre 18 de dano e fica com Estilhaçar.",
                    targetSummaryPt = "1 ação · 1 inimigo · No fim do turno"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, delayedDamage = 25, selfGuardGain = 3, delayedAppliesShatter = true,
                    effectTextPt = "Marque um inimigo e ganhe 3 de Guarda neste turno. No fim do turno, ele sofre 25 de dano e fica com Estilhaçar.",
                    targetSummaryPt = "1 ação · 1 inimigo · No fim do turno"
                )
            )
        ),
        CardAbilityId.GUARDIAO_RUBI to CardDefinition(
            abilityId = CardAbilityId.GUARDIAO_RUBI,
            namePt = "Guardião Rubi",
            cardType = CardType.GUARD,
            flavorTextPt = "Um reflexo rubi envolve o aliado e devolve o impacto aos atacantes.",
            synergyTags = setOf(SynergyTag.GIVES_ALLY_GUARD),
            synergyPt = "Amplia a reflexão no parceiro com Provocar para devolver cada golpe recebido pelos inimigos.",
            keywordsUsed = listOf("Guarda"),
            allyGuardTarget = HeroTargetSpec.PARTNER,
            alternativeTo = CardAbilityId.VEU_ESPELHADO,
            tradeoffTextPt = "Troca: entrega reflexão desde o Bronze e mais alta na Prata/Ouro; concede menos Guarda que o Véu Espelhado, só mira o parceiro e não anula efeito negativo.",
            rarity = CardRarity.RARE,
            eraId = null,
            lineId = "tecnicas",
            packId = "invocacoes",
            isTechniquePack = true,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, allyGuardGain = 5, veilReflectionAmount = 3,
                    effectTextPt = "O parceiro ganha 5 de Guarda e reflexão de 3 neste turno.",
                    targetSummaryPt = "1 ação · O parceiro"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, allyGuardGain = 8, veilReflectionAmount = 5,
                    effectTextPt = "O parceiro ganha 8 de Guarda e reflexão de 5 neste turno.",
                    targetSummaryPt = "1 ação · O parceiro"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, allyGuardGain = 11, veilReflectionAmount = 7,
                    effectTextPt = "O parceiro ganha 11 de Guarda e reflexão de 7 neste turno.",
                    targetSummaryPt = "1 ação · O parceiro"
                )
            )
        ),
        CardAbilityId.PACTO_ANTIGO to CardDefinition(
            abilityId = CardAbilityId.PACTO_ANTIGO,
            namePt = "Pacto Antigo",
            cardType = CardType.INSPIRATION,
            flavorTextPt = "Mãos unidas firmam um voto rápido que fortalece ataque e defesa.",
            synergyTags = setOf(SynergyTag.BUFFS_PARTNER_ATTACK, SynergyTag.GIVES_ALLY_GUARD),
            synergyPt = "Impulsiona o próximo Ataque do parceiro enquanto dá Guarda a ele no mesmo movimento.",
            keywordsUsed = listOf("Guarda"),
            allyGuardTarget = HeroTargetSpec.PARTNER,
            alternativeTo = CardAbilityId.ELO_DE_RESSONANCIA,
            tradeoffTextPt = "Troca: junta bônus fixo alto e Guarda para o parceiro em todos os ranks; não promove cartas na mão.",
            rarity = CardRarity.COMMON,
            eraId = null,
            lineId = "tecnicas",
            packId = "invocacoes",
            isTechniquePack = true,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, rhenNextAttackBonusFixed = 5, allyGuardGain = 3,
                    effectTextPt = "O próximo Ataque do parceiro neste turno ganha +5 de dano e ele ganha 3 de Guarda.",
                    targetSummaryPt = "1 ação · O parceiro"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, rhenNextAttackBonusFixed = 8, allyGuardGain = 4,
                    effectTextPt = "O próximo Ataque do parceiro neste turno ganha +8 de dano e ele ganha 4 de Guarda.",
                    targetSummaryPt = "1 ação · O parceiro"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, rhenNextAttackBonusFixed = 11, allyGuardGain = 6,
                    effectTextPt = "O próximo Ataque do parceiro neste turno ganha +11 de dano e ele ganha 6 de Guarda.",
                    targetSummaryPt = "1 ação · O parceiro"
                )
            )
        ),
        CardAbilityId.TRANSMUTACAO_DE_BATALHA to CardDefinition(
            abilityId = CardAbilityId.TRANSMUTACAO_DE_BATALHA,
            namePt = "Transmutação de Batalha",
            cardType = CardType.ATTACK,
            flavorTextPt = "As palmas tocam o chão e erguem pontas de pedra sob toda a fila inimiga.",
            synergyTags = setOf(SynergyTag.BENEFITS_FROM_PARTNER_BUFF),
            synergyPt = "Remove a Guarda de todo o grupo inimigo na Prata e no Ouro e abre Sincronia contra múltiplos alvos.",
            keywordsUsed = listOf("Guarda", "Sincronia"),
            alternativeTo = CardAbilityId.AGULHA_DE_CRISTAL,
            tradeoffTextPt = "Troca: atinge todos os inimigos por igual, ganha Guarda própria e quebra Guarda em área com bônus de Sincronia na Prata e no Ouro; causa menos dano base e não aplica Congelar nem Estilhaçar.",
            rarity = CardRarity.RARE,
            eraId = null,
            lineId = "tecnicas",
            packId = "alquimia",
            isTechniquePack = true,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, baseDamage = 6, hitsAllEnemies = true, selfGuardGain = 3,
                    effectTextPt = "Cause 6 de dano em todos os inimigos e ganhe 3 de Guarda neste turno.",
                    targetSummaryPt = "1 ação · Todos os inimigos · Valores base"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, removesGuardBeforeHit = true, baseDamage = 10, syncBonusFixed = 2, hitsAllEnemies = true, selfGuardGain = 5,
                    effectTextPt = "Remova a Guarda de cada alvo antes do golpe. Cause 10 de dano em todos os inimigos (+2 com Sincronia) e ganhe 5 de Guarda neste turno.",
                    targetSummaryPt = "1 ação · Todos os inimigos · Valores base"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, removesGuardBeforeHit = true, baseDamage = 14, syncBonusFixed = 4, hitsAllEnemies = true, selfGuardGain = 7,
                    effectTextPt = "Remova a Guarda de cada alvo antes do golpe. Cause 14 de dano em todos os inimigos (+4 com Sincronia) e ganhe 7 de Guarda neste turno.",
                    targetSummaryPt = "1 ação · Todos os inimigos · Valores base"
                )
            )
        ),
        CardAbilityId.MURALHA_ALQUIMICA to CardDefinition(
            abilityId = CardAbilityId.MURALHA_ALQUIMICA,
            namePt = "Muralha Alquímica",
            cardType = CardType.GUARD,
            flavorTextPt = "Uma parede mineral brota em torno dos dois heróis e purifica a pressão.",
            synergyTags = setOf(SynergyTag.GIVES_ALLY_GUARD),
            synergyPt = "Protege toda a dupla com Guarda e limpa efeitos negativos cedo na Prata para manter as ações do turno.",
            keywordsUsed = listOf("Guarda"),
            alternativeTo = CardAbilityId.VEU_ESPELHADO,
            tradeoffTextPt = "Troca: protege a dupla inteira desde o Bronze e anula efeitos negativos já na Prata; dá menos Guarda em um único herói e não tem reflexão.",
            rarity = CardRarity.RARE,
            eraId = null,
            lineId = "tecnicas",
            packId = "alquimia",
            isTechniquePack = true,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, allHeroesGuardGain = 3,
                    effectTextPt = "Cada herói ganha 3 de Guarda neste turno.",
                    targetSummaryPt = "1 ação · Toda a dupla"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, allHeroesGuardGain = 4, appliesVeilDebuffProtection = true,
                    effectTextPt = "Cada herói ganha 4 de Guarda neste turno e anula 1 efeito negativo recebido hoje.",
                    targetSummaryPt = "1 ação · Toda a dupla"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, allHeroesGuardGain = 12, appliesVeilDebuffProtection = true,
                    effectTextPt = "Cada herói ganha 12 de Guarda neste turno e anula 1 efeito negativo recebido hoje.",
                    targetSummaryPt = "1 ação · Toda a dupla"
                )
            )
        ),
        CardAbilityId.TROCA_EQUIVALENTE to CardDefinition(
            abilityId = CardAbilityId.TROCA_EQUIVALENTE,
            namePt = "Troca Equivalente",
            cardType = CardType.INSPIRATION,
            flavorTextPt = "Para ganhar duas forças de uma vez, a própria pilha paga o preço.",
            synergyTags = setOf(SynergyTag.PROMOTES_PARTNER),
            synergyPt = "Promove até duas cartas do parceiro em um único turno ao preço do Exílio da pilha no Ouro.",
            keywordsUsed = listOf("Exílio"),
            alternativeTo = CardAbilityId.ELO_DE_RESSONANCIA,
            tradeoffTextPt = "Troca: promove cartas do parceiro desde o Bronze e até duas cartas a partir da Prata; exige o Exílio da pilha no Ouro e não soma bônus de Ataque.",
            rarity = CardRarity.SIGNATURE,
            eraId = null,
            lineId = "tecnicas",
            packId = "alquimia",
            isTechniquePack = true,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, promotionMaxTargets = 1, promotionOnlyBronzeTargets = true,
                    effectTextPt = "Promova 1 carta Bronze do parceiro na mão até o fim do combate.",
                    targetSummaryPt = "1 ação · 1 carta Bronze do parceiro"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, promotionMaxTargets = 2, promotionOnlyBronzeTargets = true,
                    effectTextPt = "Promova até 2 cartas Bronze do parceiro na mão até o fim do combate.",
                    targetSummaryPt = "1 ação · Até 2 cartas Bronze do parceiro"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, promotionMaxTargets = 2, promotionOnlyBronzeTargets = false, exilesEntireStackOnPlay = true,
                    effectTextPt = "Promova até 2 cartas do parceiro que não sejam Ouro. Esta pilha vai para o Exílio após o uso.",
                    targetSummaryPt = "1 ação · Até 2 cartas do parceiro"
                )
            )
        )
    ) + volteriaCards()

    /**
     * 0.6.0 Etapa 5: the first lot of técnicas de Voltéria (cartas-mundos §4.2 with the B5.2a adjustments; numbers B/T, to validate in
     * Etapa 9). Era futuro_volteria, listed only by J.2 ([journeyOnlyAbilities]) and out of the shop ([RulesetConfig.unsoldAbilities]):
     * they reach a deck only as a loan of the Voltéria journey. Each one is an alternative (sidegrade) of a card of the same hero and type.
     */
    // A function, not a property: baseCards (declared above) is initialized first and calls it.
    private fun volteriaCards(): Map<CardAbilityId, CardDefinition> = mapOf(
        CardAbilityId.CANHAO_DE_FORJA to CardDefinition(
            abilityId = CardAbilityId.CANHAO_DE_FORJA,
            namePt = "Canhão de Forja",
            cardType = CardType.ATTACK,
            flavorTextPt = "Carregar é fundir: a lâmina vira cano.",
            synergyTags = setOf(SynergyTag.BENEFITS_FROM_SHATTER, SynergyTag.BENEFITS_FROM_PARTNER_BUFF),
            synergyPt = "A Ignição Compartilhada de Ilsa o leva ao Ouro; a Sentença em Contagem deixa o alvo Estilhaçado para ele.",
            keywordsUsed = listOf("Guarda"),
            supplementaryRulePt = "Alternativa ao Impacto do Alvorecer: fraco no Bronze, o maior golpe único do set no Ouro. Sem onda e sem Atordoar.",
            alternativeTo = CardAbilityId.IMPACTO_ALVORECER,
            tradeoffTextPt = "Troca: ganha o maior golpe único do set em Ouro e quebra de Guarda; perde a onda, o Atordoar e quase todo o valor no Bronze (carregar é fundir).",
            rarity = CardRarity.RARE,
            eraId = EraCatalogue.FUTURO_VOLTERIA,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, baseDamage = 6,
                    effectTextPt = "Cause 6 de dano a um inimigo.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, baseDamage = 12,
                    effectTextPt = "Cause 12 de dano a um inimigo.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, baseDamage = 32, removesGuardBeforeHit = true,
                    effectTextPt = "Remova a Guarda de um inimigo antes do golpe. Cause 32 de dano.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                )
            )
        ),
        CardAbilityId.NUCLEO_GIRATORIO to CardDefinition(
            abilityId = CardAbilityId.NUCLEO_GIRATORIO,
            namePt = "Núcleo Giratório",
            cardType = CardType.ATTACK,
            flavorTextPt = "A brasa gira na ponta da lâmina até furar o escudo.",
            synergyTags = setOf(SynergyTag.SETS_SCORCH, SynergyTag.BENEFITS_FROM_SHATTER, SynergyTag.BENEFITS_FROM_PARTNER_BUFF),
            synergyPt = "Abre a Guarda para a Gaiola de Prismas ou a Sentença em Contagem de Ilsa baterem cheias.",
            keywordsUsed = listOf("Guarda", "Chamuscar"),
            supplementaryRulePt = "Alternativa ao Impacto do Alvorecer: remove a Guarda do alvo em todos os ranks e aplica Chamuscar na Prata e no Ouro. Sem onda e sem Atordoar.",
            alternativeTo = CardAbilityId.IMPACTO_ALVORECER,
            tradeoffTextPt = "Troca: ganha quebra de Guarda desde o Bronze e Chamuscar; perde a onda, o Atordoar e dano bruto do Impacto.",
            rarity = CardRarity.COMMON,
            eraId = EraCatalogue.FUTURO_VOLTERIA,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, baseDamage = 8, removesGuardBeforeHit = true,
                    effectTextPt = "Remova a Guarda de um inimigo antes do golpe. Cause 8 de dano.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, baseDamage = 12, removesGuardBeforeHit = true, scorchStacksToApply = 1,
                    effectTextPt = "Remova a Guarda de um inimigo antes do golpe. Cause 12 de dano e aplique 1 acúmulo de Chamuscar.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, baseDamage = 18, removesGuardBeforeHit = true, scorchStacksToApply = 2,
                    effectTextPt = "Remova a Guarda de um inimigo antes do golpe. Cause 18 de dano e aplique 2 acúmulos de Chamuscar.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                )
            )
        ),
        CardAbilityId.QUEDA_DA_BIGORNA to CardDefinition(
            abilityId = CardAbilityId.QUEDA_DA_BIGORNA,
            namePt = "Queda da Bigorna",
            cardType = CardType.ATTACK,
            flavorTextPt = "Do alto do viaduto, a lâmina cai como martelo.",
            synergyTags = setOf(SynergyTag.SETS_SCORCH, SynergyTag.BENEFITS_FROM_SHATTER, SynergyTag.BENEFITS_FROM_FREEZE, SynergyTag.BENEFITS_FROM_PARTNER_BUFF),
            synergyPt = "O Chamuscar soma em cada golpe de Ilsa, inclusive na Sentença em Contagem do fim do turno.",
            keywordsUsed = listOf("Chamuscar"),
            supplementaryRulePt = "Alternativa à Investida Rubra: Chamuscar no alvo e onda nos demais desde a Prata, sem Guarda própria. A onda não atinge o alvo principal novamente.",
            alternativeTo = CardAbilityId.INVESTIDA_RUBRA,
            tradeoffTextPt = "Troca: ganha Chamuscar e onda desde a Prata; perde toda a Guarda própria.",
            rarity = CardRarity.COMMON,
            eraId = EraCatalogue.FUTURO_VOLTERIA,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, baseDamage = 10, scorchStacksToApply = 1,
                    effectTextPt = "Cause 10 de dano a um inimigo e aplique 1 acúmulo de Chamuscar.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, baseDamage = 12, secondaryEnemyDamage = 4, scorchStacksToApply = 1,
                    effectTextPt = "Cause 12 de dano ao inimigo escolhido e 4 a cada outro inimigo. Aplique 1 acúmulo de Chamuscar ao alvo principal.",
                    targetSummaryPt = "1 ação · Escolha o alvo principal · Onda nos demais"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, baseDamage = 16, secondaryEnemyDamage = 8, scorchStacksToApply = 2,
                    effectTextPt = "Cause 16 de dano ao inimigo escolhido e 8 a cada outro inimigo. Aplique 2 acúmulos de Chamuscar ao alvo principal.",
                    targetSummaryPt = "1 ação · Escolha o alvo principal · Onda nos demais"
                )
            )
        ),
        CardAbilityId.MARTELO_DO_COLOSSO to CardDefinition(
            abilityId = CardAbilityId.MARTELO_DO_COLOSSO,
            namePt = "Martelo do Colosso",
            cardType = CardType.ATTACK,
            flavorTextPt = "Um martelo de brasa do tamanho da avenida.",
            synergyTags = setOf(SynergyTag.BENEFITS_FROM_FREEZE, SynergyTag.BENEFITS_FROM_PARTNER_BUFF, SynergyTag.GIVES_ALLY_GUARD),
            synergyPt = "O Ouro dá Guarda à dupla; Ilsa congela o que sobrar do grupo.",
            keywordsUsed = listOf("Guarda"),
            supplementaryRulePt = "Alternativa à Investida Rubra: golpe em todos os inimigos desde o Bronze; no Ouro, a Guarda vai para os dois heróis.",
            alternativeTo = CardAbilityId.INVESTIDA_RUBRA,
            tradeoffTextPt = "Troca: ganha área desde o Bronze e Guarda para a dupla no Ouro; perde o golpe concentrado (fraco contra chefe sozinho).",
            rarity = CardRarity.SIGNATURE,
            eraId = EraCatalogue.FUTURO_VOLTERIA,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, baseDamage = 5, hitsAllEnemies = true, selfGuardGain = 3,
                    effectTextPt = "Cause 5 de dano a todos os inimigos e ganhe 3 de Guarda.",
                    targetSummaryPt = "1 ação · Todos os inimigos · Valores base"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, baseDamage = 8, hitsAllEnemies = true, selfGuardGain = 5,
                    effectTextPt = "Cause 8 de dano a todos os inimigos e ganhe 5 de Guarda.",
                    targetSummaryPt = "1 ação · Todos os inimigos · Valores base"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, baseDamage = 13, hitsAllEnemies = true, allHeroesGuardGain = 8,
                    effectTextPt = "Cause 13 de dano a todos os inimigos. Cada herói ganha 8 de Guarda.",
                    targetSummaryPt = "1 ação · Todos os inimigos · Guarda para os dois"
                )
            )
        ),
        CardAbilityId.FORNALHA_AZUL to CardDefinition(
            abilityId = CardAbilityId.FORNALHA_AZUL,
            namePt = "Fornalha Azul",
            cardType = CardType.POSTURE,
            flavorTextPt = "A chama da lâmina passa do laranja ao azul.",
            synergyTags = setOf(SynergyTag.BUFFS_OWN_ATTACK),
            synergyPt = "O Fio Condutor de Ilsa e a Fornalha somam bônus no mesmo golpe, até o teto de bônus fixo.",
            supplementaryRulePt = "Alternativa à Postura do Leão: protege só Rhen, sem Provocar nem contra-ataque, e reforça o próximo Ataque dele. Com outra Postura no mesmo turno vale a maior redução, sem somar.",
            alternativeTo = CardAbilityId.POSTURA_LEAO,
            tradeoffTextPt = "Troca: ganha dano no próprio golpe seguinte; perde Provocar e contra-ataque (não protege quem está atrás).",
            rarity = CardRarity.SIGNATURE,
            eraId = EraCatalogue.FUTURO_VOLTERIA,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, postureDamageReductionPct = 10, selfNextAttackBonusFixed = 4,
                    effectTextPt = "Até o fim do turno, Rhen recebe 10% menos dano. O próximo Ataque de Rhen neste turno: +4.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, postureDamageReductionPct = 20, selfNextAttackBonusFixed = 6,
                    effectTextPt = "Até o fim do turno, Rhen recebe 20% menos dano. O próximo Ataque de Rhen neste turno: +6.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, postureDamageReductionPct = 20, appliesPostureDebuffImmunity = true, selfNextAttackBonusFixed = 8,
                    effectTextPt = "Até o fim do turno, Rhen recebe 20% menos dano e fica imune a efeitos negativos. O próximo Ataque de Rhen neste turno: +8.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                )
            )
        ),
        CardAbilityId.ULTIMO_COMPASSO to CardDefinition(
            abilityId = CardAbilityId.ULTIMO_COMPASSO,
            namePt = "Último Compasso",
            cardType = CardType.POSTURE,
            flavorTextPt = "No último instante, a lâmina devolve o golpe.",
            synergyTags = setOf(SynergyTag.DRAWS_ATTACKS),
            synergyPt = "O Véu ou o Espelho de Ilsa e o contra-ataque disparam juntos no mesmo golpe.",
            keywordsUsed = listOf("Provocar"),
            supplementaryRulePt = "Alternativa à Postura do Leão: contra-ataque maior e já no Bronze; redução de dano só no Ouro e sem imunidade.",
            alternativeTo = CardAbilityId.POSTURA_LEAO,
            tradeoffTextPt = "Troca: ganha contra-ataque maior e já no Bronze; perde a redução de dano (Rhen perde mais Vida) e a imunidade.",
            rarity = CardRarity.RARE,
            eraId = EraCatalogue.FUTURO_VOLTERIA,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, appliesProvoke = true, postureCounterAttack = 6,
                    effectTextPt = "Até o fim deste turno, os inimigos miram você. Contra-ataque com 6 de dano a cada golpe recebido.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, appliesProvoke = true, postureCounterAttack = 15,
                    effectTextPt = "Até o fim deste turno, os inimigos miram você. Contra-ataque com 15 de dano a cada golpe recebido.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, appliesProvoke = true, postureDamageReductionPct = 15, postureCounterAttack = 22,
                    effectTextPt = "Até o fim deste turno, os inimigos miram você. Receba 15% menos dano e contra-ataque com 22 de dano a cada golpe recebido.",
                    targetSummaryPt = "1 ação · Você mesmo · Até o fim do turno"
                )
            )
        ),
        CardAbilityId.GAIOLA_DE_PRISMAS to CardDefinition(
            abilityId = CardAbilityId.GAIOLA_DE_PRISMAS,
            namePt = "Gaiola de Prismas",
            cardType = CardType.CONTROL,
            flavorTextPt = "Um cubo de prismas fecha as arestas do alvo.",
            synergyTags = setOf(SynergyTag.SETS_STUN, SynergyTag.BENEFITS_FROM_SCORCH, SynergyTag.BENEFITS_FROM_ALLY_GUARD),
            synergyPt = "A Carga cortada torna a Postura de Rhen e a Ressonância mais seguras.",
            keywordsUsed = listOf("Atordoar"),
            supplementaryRulePt = "Alternativa à Prisão de Cristal: corta a Carga de chefe ou elite e, da Prata em diante, Atordoa. Depois de um Especial anunciado e não cancelado, cada ponto de Carga cortado enfraquece o golpe, como no Supremo de Ilsa. Inimigo comum não tem Carga.",
            alternativeTo = CardAbilityId.PRISAO_CRISTAL,
            tradeoffTextPt = "Troca: ganha corte de Carga contra chefes e elites; perde o Estilhaçar, um pouco de dano e o gatilho Congelado (Olhar do Inverno).",
            rarity = CardRarity.RARE,
            eraId = EraCatalogue.FUTURO_VOLTERIA,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, baseDamage = 5, bossChargeReduction = 1,
                    effectTextPt = "Cause 5 de dano a um inimigo. Se for chefe ou elite, reduza 1 de Carga dele.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, baseDamage = 6, appliesStun = true, bossChargeReduction = 1,
                    effectTextPt = "Cause 6 de dano a um inimigo e aplique Atordoar, respeitando Resistência. Se for chefe ou elite, reduza 1 de Carga dele.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, baseDamage = 8, appliesStun = true, bossChargeReduction = 2,
                    effectTextPt = "Cause 8 de dano a um inimigo e aplique Atordoar, respeitando Resistência. Se for chefe ou elite, reduza 2 de Carga dele.",
                    targetSummaryPt = "1 ação · 1 inimigo · Valores base"
                )
            )
        ),
        CardAbilityId.SENTENCA_EM_CONTAGEM to CardDefinition(
            abilityId = CardAbilityId.SENTENCA_EM_CONTAGEM,
            namePt = "Sentença em Contagem",
            cardType = CardType.CONTROL,
            flavorTextPt = "Os fios contam em silêncio; no fim, a sentença se cumpre.",
            synergyTags = setOf(SynergyTag.SETS_SHATTER, SynergyTag.BENEFITS_FROM_SCORCH, SynergyTag.BENEFITS_FROM_ALLY_GUARD),
            synergyPt = "O Estilhaçar do fim do turno arma o primeiro golpe de Rhen no turno seguinte.",
            keywordsUsed = listOf("Estilhaçar"),
            supplementaryRulePt = "Alternativa à Prisão de Cristal: a marca detona no fim do turno, depois das ações dos inimigos, e não cancela a intenção deste turno. Os bônus de Ilsa contam ao marcar; a Guarda e o Chamuscar do alvo, na detonação. Não usa o Estilhaçar do alvo, e o Estilhaçar que aplica vale para o próximo Ataque. Não é golpe direto: não dispara reflexão nem contra-ataque.",
            alternativeTo = CardAbilityId.PRISAO_CRISTAL,
            tradeoffTextPt = "Troca: ganha mais dano e um Estilhaçar que chega ao próximo turno; perde o Congelar (não cancela a intenção deste turno).",
            rarity = CardRarity.SIGNATURE,
            eraId = EraCatalogue.FUTURO_VOLTERIA,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, delayedDamage = 10,
                    effectTextPt = "Marque um inimigo. No fim do turno, ele sofre 10 de dano.",
                    targetSummaryPt = "1 ação · 1 inimigo · No fim do turno"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, delayedDamage = 15, delayedAppliesShatter = true,
                    effectTextPt = "Marque um inimigo. No fim do turno, ele sofre 15 de dano e fica com Estilhaçar.",
                    targetSummaryPt = "1 ação · 1 inimigo · No fim do turno"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, delayedDamage = 22, delayedAppliesShatter = true,
                    effectTextPt = "Marque um inimigo. No fim do turno, ele sofre 22 de dano e fica com Estilhaçar.",
                    targetSummaryPt = "1 ação · 1 inimigo · No fim do turno"
                )
            )
        ),
        CardAbilityId.FIO_CONDUTOR to CardDefinition(
            abilityId = CardAbilityId.FIO_CONDUTOR,
            namePt = "Fio Condutor",
            cardType = CardType.INSPIRATION,
            flavorTextPt = "Um fio dourado leva a energia de Ilsa até a lâmina.",
            synergyTags = setOf(SynergyTag.BUFFS_PARTNER_ATTACK, SynergyTag.GIVES_ALLY_GUARD),
            synergyPt = "Melhor em quem bate muito numa ação: Canhão de Forja e Martelo do Colosso.",
            keywordsUsed = listOf("Guarda"),
            supplementaryRulePt = "Alternativa ao Elo de Inspiração: só reforça o próximo Ataque de Rhen e, da Prata em diante, dá Guarda a ele. Não promove cartas. Conta como a Inspiração do turno.",
            alternativeTo = CardAbilityId.ELO_INSPIRACAO,
            tradeoffTextPt = "Troca: ganha bônus imediato maior, sem Exílio; perde toda promoção (não leva cartas ao Ouro nem gera fusões).",
            rarity = CardRarity.COMMON,
            eraId = EraCatalogue.FUTURO_VOLTERIA,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, rhenNextAttackBonusFixed = 10,
                    effectTextPt = "A próxima carta de Ataque de Rhen jogada neste turno causa +10 de dano.",
                    targetSummaryPt = "1 ação · Rhen · Neste turno"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, rhenNextAttackBonusFixed = 12, allyGuardGain = 4,
                    effectTextPt = "A próxima carta de Ataque de Rhen jogada neste turno causa +12 de dano. Rhen ganha 4 de Guarda.",
                    targetSummaryPt = "1 ação · Rhen · Neste turno"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, rhenNextAttackBonusFixed = 14, allyGuardGain = 6,
                    effectTextPt = "A próxima carta de Ataque de Rhen jogada neste turno causa +14 de dano. Rhen ganha 6 de Guarda.",
                    targetSummaryPt = "1 ação · Rhen · Neste turno"
                )
            )
        ),
        CardAbilityId.IGNICAO_COMPARTILHADA to CardDefinition(
            abilityId = CardAbilityId.IGNICAO_COMPARTILHADA,
            namePt = "Ignição Compartilhada",
            cardType = CardType.INSPIRATION,
            flavorTextPt = "Ilsa gira a chave e solta o limitador de Rhen.",
            synergyTags = setOf(SynergyTag.PROMOTES_PARTNER, SynergyTag.BUFFS_PARTNER_ATTACK),
            synergyPt = "Leva o Canhão de Forja ou o Martelo do Colosso ao Ouro um turno antes.",
            keywordsUsed = listOf("Inspirada"),
            supplementaryRulePt = "Alternativa ao Elo de Inspiração: promove desde o Bronze e não vai ao Exílio. As cartas promovidas ficam Inspiradas e não se fundem neste turno. Conta como a Inspiração do turno.",
            alternativeTo = CardAbilityId.ELO_INSPIRACAO,
            tradeoffTextPt = "Troca: ganha promoção desde o Bronze e não vai ao Exílio no Ouro; perde o bônus de dano do Elo Bronze e a promoção dupla do Ouro.",
            rarity = CardRarity.RARE,
            eraId = EraCatalogue.FUTURO_VOLTERIA,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, promotionMaxTargets = 1, promotionOnlyBronzeTargets = true,
                    effectTextPt = "Promova 1 carta Bronze de Rhen para Prata.",
                    targetSummaryPt = "1 ação · 1 carta Bronze de Rhen"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, promotionMaxTargets = 1,
                    effectTextPt = "Promova 1 carta de Rhen em 1 rank, até Ouro.",
                    targetSummaryPt = "1 ação · 1 carta de Rhen abaixo de Ouro"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, promotionMaxTargets = 1, rhenNextAttackBonusFixed = 4,
                    effectTextPt = "Promova 1 carta de Rhen em 1 rank, até Ouro. A próxima carta de Ataque de Rhen jogada neste turno causa +4 de dano.",
                    targetSummaryPt = "1 ação · 1 carta de Rhen abaixo de Ouro"
                )
            )
        ),
        CardAbilityId.COLMEIA_DE_LUZ to CardDefinition(
            abilityId = CardAbilityId.COLMEIA_DE_LUZ,
            namePt = "Colmeia de Luz",
            cardType = CardType.GUARD,
            flavorTextPt = "Hexágonos de luz se fecham sobre a dupla.",
            synergyTags = setOf(SynergyTag.GIVES_ALLY_GUARD),
            synergyPt = "Cobre os dois quando a Postura de Rhen não está na mão.",
            keywordsUsed = listOf("Guarda"),
            supplementaryRulePt = "Alternativa ao Véu Espelhado: Guarda para os dois heróis em todos os ranks, sem reflexão e sem proteção contra efeito negativo.",
            alternativeTo = CardAbilityId.VEU_ESPELHADO,
            tradeoffTextPt = "Troca: ganha cobertura dos dois desde o Bronze; perde Guarda concentrada, a reflexão e a proteção contra efeito negativo do Véu.",
            rarity = CardRarity.COMMON,
            eraId = EraCatalogue.FUTURO_VOLTERIA,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, allHeroesGuardGain = 5,
                    effectTextPt = "Conceda 5 de Guarda a cada herói.",
                    targetSummaryPt = "1 ação · Os dois heróis · Até o próximo início"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, allHeroesGuardGain = 8,
                    effectTextPt = "Conceda 8 de Guarda a cada herói.",
                    targetSummaryPt = "1 ação · Os dois heróis · Até o próximo início"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, allHeroesGuardGain = 14,
                    effectTextPt = "Conceda 14 de Guarda a cada herói.",
                    targetSummaryPt = "1 ação · Os dois heróis · Até o próximo início"
                )
            )
        ),
        CardAbilityId.ESPELHO_REVERSO to CardDefinition(
            abilityId = CardAbilityId.ESPELHO_REVERSO,
            namePt = "Espelho Reverso",
            cardType = CardType.GUARD,
            flavorTextPt = "O golpe bate no espelho e volta para quem o lançou.",
            synergyTags = setOf(SynergyTag.GIVES_ALLY_GUARD),
            synergyPt = "Junto com o Último Compasso de Rhen, cada golpe inimigo volta duas vezes.",
            keywordsUsed = listOf("Guarda"),
            allyGuardTarget = HeroTargetSpec.CHOSEN_HERO,
            supplementaryRulePt = "Alternativa ao Véu Espelhado: pouca Guarda e devolução alta. Com o Véu no mesmo herói vale a maior devolução, sem somar.",
            alternativeTo = CardAbilityId.VEU_ESPELHADO,
            tradeoffTextPt = "Troca: ganha devolução alta; perde Guarda e a proteção dupla do Ouro.",
            rarity = CardRarity.RARE,
            eraId = EraCatalogue.FUTURO_VOLTERIA,
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, allyGuardGain = 4, veilReflectionAmount = 5,
                    effectTextPt = "Conceda 4 de Guarda a um herói. Até o início do próximo turno, ele devolve 5 de dano por golpe direto recebido, mesmo quando a Guarda absorve tudo, se continuar de pé.",
                    targetSummaryPt = "1 ação · 1 herói · Até o próximo início"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, allyGuardGain = 6, veilReflectionAmount = 8,
                    effectTextPt = "Conceda 6 de Guarda a um herói. Até o início do próximo turno, ele devolve 8 de dano por golpe direto recebido, mesmo quando a Guarda absorve tudo, se continuar de pé.",
                    targetSummaryPt = "1 ação · 1 herói · Até o próximo início"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, allyGuardGain = 8, veilReflectionAmount = 12,
                    effectTextPt = "Conceda 8 de Guarda a um herói. Até o início do próximo turno, ele devolve 12 de dano por golpe direto recebido, mesmo quando a Guarda absorve tudo, se continuar de pé.",
                    targetSummaryPt = "1 ação · 1 herói · Até o próximo início"
                )
            )
        ),
        CardAbilityId.ALVORADA_DUPLA to CardDefinition(
            abilityId = CardAbilityId.ALVORADA_DUPLA,
            namePt = "Alvorada Dupla",
            cardType = CardType.BRIDGE,
            flavorTextPt = "A lâmina de brasa atravessa o anel de fios: um só clarão.",
            synergyTags = setOf(SynergyTag.BRIDGE, SynergyTag.SETS_SHATTER),
            synergyPt = "Assinatura Rhen+Ilsa: jogue depois de o parceiro bater no mesmo alvo.",
            keywordsUsed = listOf("Sincronia", "Estilhaçar", "Em trânsito"),
            supplementaryRulePt = "Alternativa à Ponte Flamejante, só da dupla Rhen e Ilsa: rende mais quando a dupla já bateu no mesmo alvo neste turno. Como toda Ponte, não recebe bônus de Ataque nem consome Estilhaçar. Pode ser enviada à dupla.",
            alternativeTo = CardAbilityId.PONTE_FLAMEJANTE,
            tradeoffTextPt = "Troca: ganha pico quando a dupla bate no mesmo alvo e Estilhaçar no Ouro; perde dano sem coordenação e o Chamuscar.",
            rarity = CardRarity.SIGNATURE,
            eraId = EraCatalogue.FUTURO_VOLTERIA,
            bridgePair = setOf(HeroId.RHEN, HeroId.ILSA),
            ranks = mapOf(
                CardRank.BRONZE to CardRankSpec(
                    rank = CardRank.BRONZE, baseDamage = 7, syncBonusFixed = 5,
                    effectTextPt = "Cause 7 de dano a um inimigo; Sincronia +5. Pode ir à dupla.",
                    targetSummaryPt = "1 ação · Jogar em 1 inimigo ou Enviar à dupla"
                ),
                CardRank.SILVER to CardRankSpec(
                    rank = CardRank.SILVER, baseDamage = 12, syncBonusFixed = 6,
                    effectTextPt = "Cause 12 de dano a um inimigo; Sincronia +6. Pode ir à dupla.",
                    targetSummaryPt = "1 ação · Jogar em 1 inimigo ou Enviar à dupla"
                ),
                CardRank.GOLD to CardRankSpec(
                    rank = CardRank.GOLD, baseDamage = 19, appliesShatter = true, syncBonusFixed = 8,
                    effectTextPt = "Cause 19 de dano a um inimigo e aplique Estilhaçar; Sincronia +8. Pode ir à dupla.",
                    targetSummaryPt = "1 ação · Jogar em 1 inimigo ou Enviar à dupla"
                )
            )
        )
    )

    /** 0.6.0 Etapa 5 (B5.1): the técnicas de Voltéria, catalogue order. Only J.2 lists them, always out of the shop. */
    val volteriaAbilities: Set<CardAbilityId> = setOf(
        CardAbilityId.CANHAO_DE_FORJA, CardAbilityId.NUCLEO_GIRATORIO, CardAbilityId.QUEDA_DA_BIGORNA, CardAbilityId.MARTELO_DO_COLOSSO,
        CardAbilityId.FORNALHA_AZUL, CardAbilityId.ULTIMO_COMPASSO,
        CardAbilityId.GAIOLA_DE_PRISMAS, CardAbilityId.SENTENCA_EM_CONTAGEM, CardAbilityId.FIO_CONDUTOR, CardAbilityId.IGNICAO_COMPARTILHADA,
        CardAbilityId.COLMEIA_DE_LUZ, CardAbilityId.ESPELHO_REVERSO,
        CardAbilityId.ALVORADA_DUPLA
    )

    /** Cartas exclusivas do ruleset 5.0-J.4 (kit base novo). Ocultas em T.1/T.2/J.1/J.2. */
    private val j4BaseOnlyAbilities: Set<CardAbilityId> = setOf(
        CardAbilityId.GOLPE_DE_FORJA, CardAbilityId.MURALHA_RUBRA, CardAbilityId.CLAMOR_DA_FORJA,
        CardAbilityId.AGULHA_DE_CRISTAL, CardAbilityId.ELO_DE_RESSONANCIA
    )

    /** 0.7.0 Etapa 1 (5.0-J.4, B10): técnicas da linha Técnicas, exclusivas do J.4 e fora da loja nesta versão. */
    val j4TechniqueAbilities: Set<CardAbilityId> = setOf(
        CardAbilityId.GATILHO_CONTINUO,
        CardAbilityId.ONDA_DO_SOL_NASCENTE,
        CardAbilityId.DESPERTAR_RUBRO,
        CardAbilityId.FORTALEZA_DA_TERRA,
        CardAbilityId.CRUZ_DO_AMANHECER,
        CardAbilityId.GUARDA_LARGA,
        CardAbilityId.CORTE_DO_OGRO,
        CardAbilityId.LAMINA_DE_FERRO_NEGRO,
        CardAbilityId.VONTADE_DO_REI,
        CardAbilityId.NEVASCA_DE_DIAMANTES,
        CardAbilityId.SENTENCA_DA_AURORA,
        CardAbilityId.RELICARIO_DE_CRISTAL,
        CardAbilityId.DRAGAO_DO_CREPUSCULO,
        CardAbilityId.GUARDIAO_RUBI,
        CardAbilityId.PACTO_ANTIGO,
        CardAbilityId.TRANSMUTACAO_DE_BATALHA,
        CardAbilityId.MURALHA_ALQUIMICA,
        CardAbilityId.TROCA_EQUIVALENTE
    )

    /** Abilities that exist only for rulesets with [RulesetConfig.collectibleAbilities] (J.1): hidden from [cardsFor] of every other one. */
    private val journeyOnlyAbilities: Set<CardAbilityId> = setOf(
        CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.BRADO_RUBRO,
        CardAbilityId.LANCA_DE_CRISTAL, CardAbilityId.NEVASCA_FINA, CardAbilityId.GEADA_PROTETORA,
        CardAbilityId.BIGORNA_FIRME, CardAbilityId.RUNA_DA_FISSURA, CardAbilityId.PONTE_DE_GEADA
    ) + volteriaAbilities + j4TechniqueAbilities


    /** The table T.1/T.2 and every candidate read: [baseCards] without the journey-only cards and without the J.4-only cards. */
    private val classicCards: Map<CardAbilityId, CardDefinition> = baseCards - journeyOnlyAbilities - j4BaseOnlyAbilities

    /**
     * 5.0-T.3-cand2 (the "T.3-cand v2": T.3-cand corrected by its measurement, still under study; NOT supported, NOT the default).
     * Built on T.2 with explicit numbers. Differences from the T.3-cand ([rulesetT3Cand], which stays as it was measured):
     * M1a only (no wolf offset), Fúria from T8, Carga 2 on the rastros route, Descansar keeps its +1 Centelha with the Ponte healing 10
     * and the Ponte bonus still 4, no M6; plus R1 (retry seed varies), E1 (Ímpeto of Rhen every other turn), E2 (Elo) and E3 (Investida),
     * the last two as card overrides. Content 0.3.0-cand2 because cards changed (T.1/T.2/T.3-cand stay 0.2.0).
     */
    val rulesetT3Cand2 = rulesetT3Cand.copy(
        rulesetVersion = "5.0-T.3-cand2",
        contentVersion = "0.3.0-cand2",
        // M1a only: heavier pack, wolves stay in lockstep (M1b dropped: it made the village pressure worse)
        ecoLoboSecondWolfCycleOffset = 0, // T.3-cand: 1
        // M3: Fúria from turn 8 (T.3-cand: 7)
        furiaStartTurn = 8,
        // M6 dropped: back to the T.2 targets
        kaelBladeTargetRulePhase2 = IntentionTargetRule.HIGHEST_HP, // T.3-cand: LOWEST_HP
        sentinelaSecondStrikeTargetRule = IntentionTargetRule.HIGHEST_HP, // T.3-cand: LOWEST_HP
        // M7: Carga 2 on the rastros (T.3-cand: 1); vila stays 0
        kaelOpeningChargeRastros = 2,
        // M8: Descansar +1 Centelha (M8c), Ponte heals 10 (T.2: 20) and its fixed bonus stays 4 (T.3-cand: 2)
        campfirePrepareHealAmount = 10,
        campfirePrepareBridgeBonusFixed = 4,
        campfireRestOpeningSparks = 1,
        // R1 and E1
        retryVariesSeed = true,
        rhenImpetoMode = RhenImpetoMode.EVERY_OTHER_TURN,
        // E2 (Elo: Bronze +8, Prata promotes any non-Ouro card) and E3 (Investida Prata/Ouro remove the Guarda before the hit)
        cardOverrides = mapOf(
            CardAbilityId.ELO_INSPIRACAO to baseCards.getValue(CardAbilityId.ELO_INSPIRACAO).let { def ->
                def.copy(ranks = def.ranks + mapOf(
                    CardRank.BRONZE to def.spec(CardRank.BRONZE).copy( // base: +4
                        rhenNextAttackBonusFixed = 8,
                        effectTextPt = "A próxima carta de Ataque de Rhen jogada neste turno causa +8 de dano."
                    ),
                    CardRank.SILVER to def.spec(CardRank.SILVER).copy( // base: only a Bronze card
                        promotionOnlyBronzeTargets = false,
                        effectTextPt = "Promova 1 carta de Rhen em 1 rank, até Ouro.",
                        targetSummaryPt = "1 ação · 1 carta de Rhen abaixo de Ouro"
                    )
                ))
            },
            CardAbilityId.INVESTIDA_RUBRA to baseCards.getValue(CardAbilityId.INVESTIDA_RUBRA).let { def ->
                def.copy(ranks = def.ranks + mapOf(
                    CardRank.SILVER to def.spec(CardRank.SILVER).copy(
                        removesGuardBeforeHit = true,
                        effectTextPt = "Remova a Guarda de um inimigo antes do golpe. Cause 12 de dano e ganhe 8 de Guarda."
                    ),
                    CardRank.GOLD to def.spec(CardRank.GOLD).copy(
                        removesGuardBeforeHit = true,
                        effectTextPt = "Remova a Guarda de todos os inimigos antes do golpe. Cause 18 de dano a todos os inimigos e ganhe 10 de Guarda."
                    )
                ))
            }
        )
    )

    /**
     * 5.0-T.3-cand3 (the "T.3-cand v3", still under study; NOT supported, NOT the default). Author's decision over [rulesetT3Cand2]
     * (which stays exactly as it was measured): no Ímpeto (E1) and no new Investida (E3); the Elo (E2: Bronze +8, Prata promotes any
     * non-Ouro card) is kept; Kael gets +5.6% of Vida (570, Fase 2 at 285) and the Eco-Lobo has 70. Everything else is the v2 (Kael x1,75
     * intention numbers, Fúria from T8, Ressonância 130, Resistência T+3, default targets, Carga 2 on the rastros and 0 on the vila,
     * Descansar +1 Centelha, Ponte heals 10 with bonus 4, retry seed varies). Content 0.3.0-cand3 because the Elo card changed.
     */
    val rulesetT3Cand3 = rulesetT3Cand2.copy(
        rulesetVersion = "5.0-T.3-cand3",
        contentVersion = "0.3.0-cand3",
        // Eco-Lobo 70 (v2: 65)
        ecoLoboMaxHp = 70,
        // Kael +5.6% of Vida (T.2/v2: 540). The Fase 2 threshold is a default computed at construction (kaelMaxHp / 2), which
        // copy() does NOT recompute, so it is set explicitly (half of 570).
        kaelMaxHp = 570,
        kaelPhase2ThresholdHp = 285,
        // E1 dropped: no Ímpeto
        rhenImpetoMode = RhenImpetoMode.OFF,
        // E3 dropped: only the Elo override (E2) stays
        cardOverrides = rulesetT3Cand2.cardOverrides - CardAbilityId.INVESTIDA_RUBRA
    )

    /**
     * 5.0-T.3-cand4 (the "T.3-cand v4", still under study; NOT supported, NOT the default). Author's decision over [rulesetT3Cand3]
     * (which stays exactly as it was measured): Kael opens the fight with Carga 3 after the "rastros" route (the v3 had 2; the vila
     * stays 0) and the Ressonância Dupla deals 140 (the v3 had 130). Nothing else changes. Content 0.3.0-cand4.
     */
    val rulesetT3Cand4 = rulesetT3Cand3.copy(
        rulesetVersion = "5.0-T.3-cand4",
        contentVersion = "0.3.0-cand4",
        kaelOpeningChargeRastros = 3,
        resonanceFixedDamage = 140
    )

    /**
     * 5.0-J.1 (APK 0.3.0, "Jornada"): T.2 numbers + the Elo of the T.3-cand4 (Bronze +8, Prata promotes any non-Ouro card) +
     * [RulesetConfig.retryVariesSeed]. Nothing else of the candidates (no Ímpeto, no Kael/Eco-Lobo changes): per-level enemy numbers
     * belong to the journey definition, not here. Lets decks pick the five collectible cards (and Corte Solar) before each fight.
     * Written as explicit differences over [rulesetT2]; T.1/T.2 stay byte-identical. Not the default: the app asks for it by name
     * through [journeyRuleset].
     */
    val rulesetJ1 = rulesetT2.copy(
        rulesetVersion = "5.0-J.1",
        contentVersion = "0.3.0",
        retryVariesSeed = true, // T.2: false
        cardOverrides = rulesetT3Cand4.cardOverrides.filterKeys { it == CardAbilityId.ELO_INSPIRACAO },
        collectibleAbilities = setOf(
            CardAbilityId.CORTE_SOLAR, CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.BRADO_RUBRO,
            CardAbilityId.LANCA_DE_CRISTAL, CardAbilityId.NEVASCA_FINA, CardAbilityId.GEADA_PROTETORA
        )
    )

    /**
     * 5.0-J.2 (APK 0.6.0): offline local journey only. J.1 + the three Presente cards (Bigorna Firme, Runa da Fissura, Ponte de Geada),
     * whose numbers are B. Only the ones that passed the sidegrade parity (cartas-mundos §7.1; evidence in
     * entregas/evidencias-0.6.0/sidegrade-presente.md, SidegradeParityHarness) are for sale; the others stay in the ruleset as
     * [RulesetConfig.unsoldAbilities] (code, tests and goldens keep them; a profile that already unlocked one keeps playing it).
     */
    val rulesetJ2 = rulesetJ1.copy(
        rulesetVersion = "5.0-J.2",
        contentVersion = "0.6.0",
        // Bigorna Firme passou nos três critérios da paridade (1, 2 e 3): à venda.
        collectibleAbilities = rulesetJ1.collectibleAbilities + setOf(CardAbilityId.BIGORNA_FIRME),
        unsoldAbilities = setOf(
            // Runa da Fissura: FALHOU nos critérios (2) e (3) — derrota nov+nov na 1ª tentativa de Kael +9,8 pp [7,5; 12,1] contra o Elo
            // (limites 3 e 5 pp). Destrava (rodado à parte): Prata `baseDamage` 4 -> 0 passou nos três (Δ derrota Kael nov+nov +1,0 pp).
            CardAbilityId.RUNA_DA_FISSURA,
            // Ponte de Geada: FALHOU no critério (2) — mediana de turnos em Kael +0,82 (nov+nov) e +0,74 (bot+bot), limite 0,5, e derrota
            // nov+nov -5,0 pp (limite 3). Nenhum ajuste de um número rodado à parte passou (mais dano encurta a luta mas baixa ainda mais a
            // derrota; menos Guarda acerta a derrota mas não os turnos). O mais perto: Prata `baseDamage` 11 -> 18 com Bronze
            // `selfGuardGain` 3 -> 0 (dois números: Kael bot+bot +0,51 turno, derrota nov+nov -3,4 pp), ainda fora por pouco.
            CardAbilityId.PONTE_DE_GEADA
        ) +
            // 0.6.0 Etapa 5 (D5.b, B5.1): the técnicas de Voltéria exist in J.2 with their price (catalogue cost of the era) but stay out of
            // the shop until the sidegrade parity of Etapa 9; they reach a deck only as a loan of the Voltéria journey.
            // Etapa 9, paridade de 05/11/2026 (bridge-8, 3.000 jornadas por braço e dupla, veredito pela D1-A; evidência em
            // entregas/evidencias-0.6.0/etapa-9-medicao/sidegrade-volteria.md e sidegrade-volteria-ajustes.md; tabela da trava em
            // SidegradeVerdicts). PS-1 A: nenhuma sai daqui nesta etapa. Todo ajuste citado é T, rodado à parte (SIDEGRADE_ADJUST) e não
            // aplicado (PS-5 A). 8 das 9 que falham caem na derrota nov+nov na 1ª tentativa da Aurora (limites 3 pp no (2) e 5 pp no (3)); a Queda
            // cai nos turnos dessa mesma luta (-0,71). "Menor ajuste testado": só as variantes rodadas (até 6 de um número e 3 de dois por carta,
            // escolhidas sem registro prévio); um passo menor não testado pode destravar também.
            // - Canhão de Forja: FALHOU em (2) e (3) — Aurora nov+nov +12,1 pp [10,2; 14,1] contra o Impacto. Nenhum ajuste de um número
            //   testado destrava; o menor testado que destrava tem dois: Bronze `baseDamage` 6 -> 12 com Prata 12 -> 15 (+2,6 pp) ou 12 -> 18 (+0,7 pp). O Bronze 12
            //   empata com o Impacto Bronze e acaba com a exceção "carregar é fundir" nesse rank (T, não aplicado).
            // - Núcleo Giratório: FALHOU em (2) e (3) — Aurora nov+nov +15,2 pp [13,3; 17,1]. Menor ajuste testado que destrava: Bronze `baseDamage` 8 -> 12
            //   (-0,8 pp); com ele o Núcleo Bronze passa a dominar o Impacto Bronze (12 de dano e quebra de Guarda) (T, não aplicado).
            // - Queda da Bigorna: FALHOU em (2) — mediana de turnos na Aurora nov+nov -0,71 [-0,75; -0,66] (limite 0,5; C melhor).
            //   Nenhum ajuste de um número testado destrava; o menor testado tem dois: Bronze `scorchStacksToApply` 1 -> 0 e `selfGuardGain` 0 -> 4
            //   (Aurora nov+nov +1,4 pp), que deixam a Queda Bronze dominando a Investida Bronze (T, não aplicado).
            // - Martelo do Colosso: FALHOU em (2) e (3) — Aurora nov+nov +5,1 pp [3,6; 6,8]. Menor ajuste testado que
            //   destrava: Bronze `selfGuardGain` 3 -> 5 (+2,9 pp); 3 -> 4 não foi testado (T, não aplicado).
            // - Fornalha Azul: apta pela paridade de 05/11/2026, ainda fora da venda (PS-1 A). Marca "pouco uso" em bot+bot (0,34).
            // - Último Compasso: apta pela paridade de 05/11/2026, ainda fora da venda (PS-1 A).
            // - Gaiola de Prismas: FALHOU em (2) e (3) — Aurora nov+nov -19,5 pp [-21,1; -17,9] e +0,74 turno (C melhor na derrota).
            //   Nenhum ajuste testado destrava (6 de um número e 3 de dois).
            // - Sentença em Contagem: FALHOU em (2) e (3) — Aurora nov+nov +40,4 pp [38,2; 42,6]; elite nov+nov +0,72 turno e +5,9 pp.
            //   Nenhum ajuste testado destrava (6 de um número e 3 de dois). Marca "pouco uso" em nov+nov (0,04: o NOVATO quase não a joga).
            // - Fio Condutor: apta pela paridade de 05/11/2026, ainda fora da venda (PS-1 A).
            // - Ignição Compartilhada: apta pela paridade de 05/11/2026, ainda fora da venda (PS-1 A).
            // - Colmeia de Luz: FALHOU em (2) e (3) — Aurora nov+nov -5,5 pp [-6,7; -4,4] (C melhor). Menor ajuste testado que destrava:
            //   Bronze `allHeroesGuardGain` 5 -> 3 (-2,2 pp) (T, não aplicado).
            // - Espelho Reverso: FALHOU em (2) e (3) — Aurora nov+nov +8,4 pp [7,1; 9,6]. Nenhum ajuste de um número testado destrava; o menor
            //   testado tem dois: Bronze `allyGuardGain` 4 -> 8 e Prata 6 -> 12 (+2,2 pp), que deixam o Espelho dominando o Véu no Bronze e na
            //   Prata (T, não aplicado).
            // - Alvorada Dupla: FALHOU pela PS-3 A — em (i), catálogo do bot, e em (ii), (g) = (h) = 0, cai no (2) e no (3) de nov+nov:
            //   Aurora -5,6 pp [-7,4; -3,8] (C melhor); os critérios de bot+bot passam nas duas. Menor ajuste testado que destrava em
            //   (i) e (ii): Bronze `syncBonusFixed` 5 -> 3 (-1,6 pp); 5 -> 4 não foi testado (T, não aplicado).
            volteriaAbilities
    )

    /**
     * 5.0-J.4 (0.7.0 Etapa 1, B1–B4): técnicas com hype de Rhen e Ilsa e novo kit base. Local apenas ("Técnicas (versão final, em teste)" em
     * Regras de teste); J.2 continua o padrão e J.1 continua o remoto. T.1/T.2/J.1/J.2 ficam congelados.
     */
    private val j4AlternativeRemap: Map<CardAbilityId, CardAbilityId> = mapOf(
        CardAbilityId.IMPACTO_ALVORECER to CardAbilityId.GOLPE_DE_FORJA,
        CardAbilityId.INVESTIDA_RUBRA to CardAbilityId.GOLPE_DE_FORJA,
        CardAbilityId.CORTE_SOLAR to CardAbilityId.GOLPE_DE_FORJA,
        CardAbilityId.LAMINA_ASCENDENTE to CardAbilityId.GOLPE_DE_FORJA,
        CardAbilityId.CANHAO_DE_FORJA to CardAbilityId.GOLPE_DE_FORJA,
        CardAbilityId.NUCLEO_GIRATORIO to CardAbilityId.GOLPE_DE_FORJA,
        CardAbilityId.QUEDA_DA_BIGORNA to CardAbilityId.GOLPE_DE_FORJA,
        CardAbilityId.MARTELO_DO_COLOSSO to CardAbilityId.GOLPE_DE_FORJA,
        CardAbilityId.POSTURA_LEAO to CardAbilityId.MURALHA_RUBRA,
        CardAbilityId.BIGORNA_FIRME to CardAbilityId.MURALHA_RUBRA,
        CardAbilityId.FORNALHA_AZUL to CardAbilityId.MURALHA_RUBRA,
        CardAbilityId.ULTIMO_COMPASSO to CardAbilityId.MURALHA_RUBRA,
        CardAbilityId.BRADO_RUBRO to CardAbilityId.CLAMOR_DA_FORJA,
        CardAbilityId.PRISAO_CRISTAL to CardAbilityId.AGULHA_DE_CRISTAL,
        CardAbilityId.LANCA_DE_CRISTAL to CardAbilityId.AGULHA_DE_CRISTAL,
        CardAbilityId.NEVASCA_FINA to CardAbilityId.AGULHA_DE_CRISTAL,
        CardAbilityId.GAIOLA_DE_PRISMAS to CardAbilityId.AGULHA_DE_CRISTAL,
        CardAbilityId.SENTENCA_EM_CONTAGEM to CardAbilityId.AGULHA_DE_CRISTAL,
        CardAbilityId.GEADA_PROTETORA to CardAbilityId.VEU_ESPELHADO,
        CardAbilityId.COLMEIA_DE_LUZ to CardAbilityId.VEU_ESPELHADO,
        CardAbilityId.ESPELHO_REVERSO to CardAbilityId.VEU_ESPELHADO,
        CardAbilityId.RUNA_DA_FISSURA to CardAbilityId.ELO_DE_RESSONANCIA,
        CardAbilityId.FIO_CONDUTOR to CardAbilityId.ELO_DE_RESSONANCIA,
        CardAbilityId.IGNICAO_COMPARTILHADA to CardAbilityId.ELO_DE_RESSONANCIA
    )

    private val j4TradeoffForReplacedBase: Map<CardAbilityId, String> = mapOf(
        CardAbilityId.IMPACTO_ALVORECER to "Troca: ganha onda nos demais inimigos na Prata e no Ouro e Atordoar no Ouro; perde a Sincronia e a remoção de Guarda do Golpe de Forja.",
        CardAbilityId.POSTURA_LEAO to "Troca: ganha redução maior de dano e contra-ataque maior na Prata e no Ouro; perde a Guarda em si da Muralha Rubra.",
        CardAbilityId.INVESTIDA_RUBRA to "Troca: ganha Guarda própria e acerto em todos no Ouro; perde dano no alvo único, remoção de Guarda e Sincronia.",
        CardAbilityId.PRISAO_CRISTAL to "Troca: ganha Congelar já na Prata; perde a Sincronia na Prata e parte do dano da Agulha."
    )

    private fun toPartnerCopyPt(text: String): String = text
        .replace("A próxima carta de Ataque de Rhen jogada", "A próxima carta de Ataque do parceiro jogada")
        .replace("O próximo Ataque de Rhen no turno", "O próximo Ataque do parceiro no turno")
        .replace("Rhen ganha ", "O parceiro ganha ")
        .replace("Promova 1 carta Bronze de Rhen", "Promova 1 carta Bronze do parceiro")
        .replace("Promova 1 carta de Rhen", "Promova 1 carta do parceiro")
        .replace("carta de Rhen abaixo de Ouro", "carta do parceiro abaixo de Ouro")
        .replace("carta Bronze de Rhen", "carta Bronze do parceiro")
        .replace("de Rhen até a lâmina", "do parceiro até a lâmina")
        .replace("reforça o próximo Ataque de Rhen", "reforça o próximo Ataque do parceiro")
        .replace("dá Guarda a ele", "dá Guarda ao parceiro")
        .replace("Rhen no turno", "o parceiro no turno")

    val rulesetJ4 = rulesetJ2.copy(
        rulesetVersion = "5.0-J.4",
        contentVersion = "0.7.0",
        rhenAttackAbility = CardAbilityId.GOLPE_DE_FORJA,
        inspirationLimitPerHero = true,
        multiHitSumsPerTarget = true,
        techniqueCutIn = true,
        fixedBonusMainTargetOnly = true,
        baseKitJ4 = true,
        compilerJ4Extensions = true,
        partnerNeutralCopy = true,
        // 0.7.0 Etapa B -> Bloco D (entregas/evidencias-0.7.0/bloco-d-medicao/sidegrade-tecnicas-j4.md, 02/12/2026,
        // D1-A com bridge-8-utilidade, 2.400 jornadas por braço/dupla): após os ajustes T da P29, todas as 18 técnicas
        // passaram nos critérios D1-A e estão liberadas na loja de Diamantes do 5.0-J.4.
        collectibleAbilities = rulesetJ2.collectibleAbilities + j4TechniqueAbilities,
        // As alternativas base do kit substituído permanecem fora da loja em 5.0-J.4; nenhuma das 18 técnicas falhou na medição vigente.
        unsoldAbilities = rulesetJ2.unsoldAbilities + setOf(
            CardAbilityId.IMPACTO_ALVORECER,
            CardAbilityId.POSTURA_LEAO,
            CardAbilityId.INVESTIDA_RUBRA,
            CardAbilityId.PRISAO_CRISTAL
        ),
        cardOverrides = buildMap {
            val partnerTextIds = setOf(CardAbilityId.RUNA_DA_FISSURA, CardAbilityId.FIO_CONDUTOR, CardAbilityId.IGNICAO_COMPARTILHADA)
            for (id in (j4AlternativeRemap.keys + partnerTextIds).distinct()) {
                var def = baseCards.getValue(id)
                j4AlternativeRemap[id]?.let { newAlt -> def = def.copy(alternativeTo = newAlt) }
                j4TradeoffForReplacedBase[id]?.let { trade -> def = def.copy(tradeoffTextPt = trade) }
                if (id in partnerTextIds) {
                    def = def.copy(
                        supplementaryRulePt = def.supplementaryRulePt?.let(::toPartnerCopyPt),
                        ranks = def.ranks.mapValues { (_, spec) ->
                            spec.copy(
                                effectTextPt = toPartnerCopyPt(spec.effectTextPt),
                                targetSummaryPt = toPartnerCopyPt(spec.targetSummaryPt)
                            )
                        }
                    )
                }
                put(id, def)
            }
        }
    )

    /**
     * 5.0-J.5 "Quebra em Dupla" (docs/quebra-em-dupla-5.0-J.5.md): the J.4 with charged blows, the Lobo Alfa and new encounters of Solvarra.
     * A local test candidate: not supported by the server, not the default of any mode, until it passes §9 of the contract.
     */
    val rulesetJ5 = rulesetJ4.copy(
        rulesetVersion = "5.0-J.5",
        contentVersion = "0.8.0",
        duoBreak = JourneyBalance.duoBreakConfig(
            level = 1,
            encounters = mapOf(
                "vila" to JourneyEncounterOverride(listOf(EnemyKind.LOBO_ALFA, EnemyKind.ECO_LOBO)),
                "caravana" to JourneyEncounterOverride(listOf(EnemyKind.LOBO_ALFA, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO)),
                "ravinas" to JourneyEncounterOverride(
                    enemies = listOf(EnemyKind.LOBO_ALFA, EnemyKind.SENTINELA_LASCA),
                    titlePt = "O Alfa e a Sentinela nas ravinas",
                    scenePt = "Descer pelas ravinas e evitar a elite. Um Lobo Alfa caça ali sob a guarda de uma Sentinela de Lasca, e Kael já estará alerta."
                )
            )
        )
    )

    /** Local journeys (solo with bot, duo on same device) baseline 5.0-J.2 (saves e Voltéria). */
    val localJourneyRuleset: RulesetConfig get() = rulesetJ2

    /** Ruleset padrão offline para novas jornadas de Solvarra no Teste Fechado #1 e para a vitrine ativa (5.0-J.4). */
    val closedTestJourneyRuleset: RulesetConfig get() = rulesetJ4

    /** Remote matches remain on 5.0-J.1. */
    val remoteJourneyRuleset: RulesetConfig get() = rulesetJ1

    /** Backward-compatible pointer to localJourneyRuleset. */
    val journeyRuleset: RulesetConfig get() = localJourneyRuleset

    /** Every ruleset this build can play to the end (saves, remote rooms, views), oldest first. Unknown versions are refused. */
    val supportedRulesets: Map<String, RulesetConfig> =
        listOf(rulesetT1, rulesetT2, rulesetJ1, rulesetJ2, rulesetJ4).associateBy { it.rulesetVersion }

    /**
     * Candidate rulesets (5.0-T.3-cand..cand4 and 5.0-J.5, under study): the engine, bot, harness and tests resolve them
     * by version like any other, but they are NOT in [supportedRulesets], so [isSupported]/[rulesetFor] refuse them: they can't create
     * an adventure/room through the app or server, and nothing announces them to a client. A version can't be
     * in both registries.
     */
    val candidateRulesets: Map<String, RulesetConfig> =
        listOf(rulesetT3Cand, rulesetT3Cand2, rulesetT3Cand3, rulesetT3Cand4, rulesetJ5).associateBy { it.rulesetVersion }

    init {
        require(candidateRulesets.keys.none { it in supportedRulesets }) { "candidateRulesets não pode repetir versão suportada" }
    }

    /**
     * Candidate a person may choose on purpose in debug for a LOCAL session (solo with bot, pair on one device) to test by hand:
     * 5.0-T.3-cand4 and 5.0-J.5. Stays out of [supportedRulesets], so [isSupported], [rulesetFor] and [defaultRuleset] are unchanged and the
     * server, remote rooms and remote client keep refusing it. Only the app's local save/resume path asks [isLocallyPlayable].
     */
    val localPlaytestRulesets: Map<String, RulesetConfig> = listOf(rulesetT3Cand4, rulesetJ5).associateBy { it.rulesetVersion }

    init {
        require(localPlaytestRulesets.keys.all { it in candidateRulesets && it !in supportedRulesets }) {
            "localPlaytestRulesets só pode listar candidatas não suportadas"
        }
    }

    /** True for a ruleset that is a local test candidate (not a supported one): the app labels it "Regras de teste". */
    fun isLocalPlaytestRuleset(rulesetVersion: String): Boolean = rulesetVersion in localPlaytestRulesets

    /** Ruleset+content of a save/adventure the app can play on this device: supported, or an explicit local test candidate. */
    fun isLocallyPlayable(rulesetVersion: String, contentVersion: String): Boolean =
        isSupported(rulesetVersion, contentVersion) ||
            localPlaytestRulesets[rulesetVersion]?.contentVersion == contentVersion

    /** Cards of [config]: the base table with the ruleset's overrides. Journey-only cards are listed only when [RulesetConfig.collectibleAbilities] is not empty (J.1). T.1/T.2 (no overrides) return the classic table itself. */
    fun cardsFor(config: RulesetConfig): Map<CardAbilityId, CardDefinition> {
        val extra = config.journeyAbilities
        val table = if (extra.isEmpty()) {
            classicCards
        } else {
            classicCards + extra.mapNotNull { id -> baseCards[id]?.let { id to it } }
        }
        val withKit = if (!config.baseKitJ4) table else table + j4BaseOnlyAbilities.associateWith { baseCards.getValue(it) } - CardAbilityId.ELO_INSPIRACAO
        return if (config.cardOverrides.isEmpty()) withKit else withKit + config.cardOverrides
    }

    fun cardDefinition(abilityId: CardAbilityId, config: RulesetConfig): CardDefinition =
        config.cardOverrides[abilityId] ?: baseCards.getValue(abilityId)

    /** Base definition of an ability with no ruleset (catalogue-only data: names, synergy tags). Numbers must come from [cardDefinition]. */
    fun cardDefinitionOrNull(abilityId: CardAbilityId): CardDefinition? = baseCards[abilityId]

    /** Supremos of [config], one per hero. */
    fun ultimatesFor(config: RulesetConfig): Map<HeroId, UltimateDefinition> =
        HeroId.entries.associateWith { ultimateDefinition(it, config) }

    fun ultimateDefinition(heroId: HeroId, config: RulesetConfig): UltimateDefinition =
        config.ultimateOverrides[heroId] ?: when (heroId) {
            HeroId.RHEN -> UltimateDefinition(
                ultimateId = UltimateId.SOL_ABSOLUTO,
                heroId = HeroId.RHEN,
                namePt = "Sol Absoluto",
                flavorTextPt = "Que o amanhecer atravesse as cinzas.",
                effectTextPt = "Remova a Guarda de um inimigo antes do golpe. Cause ${config.rhenUltimateDamage} de dano.",
                baseDamage = config.rhenUltimateDamage,
                hitsAllEnemies = false,
                removesGuardBeforeHit = true
            )
            HeroId.ILSA -> UltimateDefinition(
                ultimateId = UltimateId.REESCREVER_DESTINO,
                heroId = HeroId.ILSA,
                namePt = "Reescrever Destino",
                flavorTextPt = "A história ainda pode mudar.",
                effectTextPt = "Cause ${config.ilsaUltimateDamage} de dano a todos os inimigos. Reduza em ${config.ilsaUltimateBossChargeReduction} a Carga de cada chefe ou elite e conceda ${config.ilsaUltimateGuardGain} de Guarda aos dois heróis.",
                baseDamage = config.ilsaUltimateDamage,
                hitsAllEnemies = true,
                removesGuardBeforeHit = false,
                bossChargeReduction = config.ilsaUltimateBossChargeReduction,
                allHeroesGuardGain = config.ilsaUltimateGuardGain
            )
        }

    /**
     * The 12-card deck of [heroId]. With [deck] == null this is exactly the fixed T.1/T.2 deck (rhenAttackAbility, Postura,
     * Investida / Prisão, Elo, Véu + 3 Pontes). With a [DeckSelection] it is the 3 chosen abilities of the hero (validated, in the
     * order given) + 3 Pontes. Physical ids are always `{hero}_{code}_{n}`.
     */
    /** The Ponte of the fixed T.1/T.2 deck and of a new profile; the base Ponte, always unlocked. */
    val defaultBridgeAbility: CardAbilityId = CardAbilityId.PONTE_FLAMEJANTE

    /**
     * Texts written for the base Ponte (journey options, blessings, help) name it by its catalogue name ("Ponte Flamejante"). With another
     * Ponte da dupla (Ponte de Geada, J.2) they name that one instead; with the base Ponte the text is returned untouched, so every T.1,
     * T.2 and J.1 text stays identical.
     */
    fun withBridgeNamePt(text: String, bridgeNamePt: String): String {
        val baseName = cardDefinitionOrNull(defaultBridgeAbility)?.namePt ?: return text
        return if (bridgeNamePt == baseName) text else text.replace(baseName, bridgeNamePt)
    }

    fun buildInitialDeckFor(heroId: HeroId, config: RulesetConfig, deck: DeckSelection? = null): List<PhysicalCard> {
        require(cardDefinition(config.rhenAttackAbility, config).cardType == CardType.ATTACK) {
            "O espaço de Ataque de Rhen só aceita outra técnica de Ataque."
        }
        val bridgeAbility = deck?.bridgeAbility ?: defaultBridgeAbility
        // The Ponte of the pair must be a Ponte of this ruleset (Ponte de Geada exists only where cardsFor lists it).
        require(bridgeAbility in cardsFor(config) && cardDefinition(bridgeAbility, config).cardType == CardType.BRIDGE) {
            "A Ponte ${bridgeAbility.code} não existe nas regras ${config.rulesetVersion}."
        }
        val personalAbilities = if (deck != null) {
            val chosen = deck.forHero(heroId, config)
            val errors = DeckRules.validate(heroId, chosen, config)
            require(errors.isEmpty()) { "Deck inválido: " + errors.joinToString(" ") }
            chosen + bridgeAbility
        } else if (config.baseKitJ4) {
            CollectionCatalogue.baseAbilities(heroId, config) + bridgeAbility
        } else when (heroId) {
            HeroId.RHEN -> listOf(
                config.rhenAttackAbility,
                CardAbilityId.POSTURA_LEAO,
                CardAbilityId.INVESTIDA_RUBRA,
                bridgeAbility
            )
            HeroId.ILSA -> listOf(
                CardAbilityId.PRISAO_CRISTAL,
                CardAbilityId.ELO_INSPIRACAO,
                CardAbilityId.VEU_ESPELHADO,
                bridgeAbility
            )
        }
        val prefix = heroId.name.lowercase()
        val result = mutableListOf<PhysicalCard>()
        for (ability in personalAbilities) {
            val def = cardDefinition(ability, config)
            for (copyIndex in 1..def.copiesPerDeck) {
                result.add(
                    PhysicalCard(
                        id = "${prefix}_${ability.code}_$copyIndex",
                        owner = heroId,
                        abilityId = ability,
                        cardType = def.cardType
                    )
                )
            }
        }
        return result
    }
}

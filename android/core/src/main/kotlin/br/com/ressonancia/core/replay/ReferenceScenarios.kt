package br.com.ressonancia.core.replay

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine


/**
 * Reference scenarios separated from the natural adventure campaign, per GDD §2.2, §7.2, and §14.
 */
object ReferenceScenarios {
    // Every scenario creates something new, so [config] defaults to the creation ruleset; it is then used for the whole scenario.

    /** Prepared ranks for explicit testing, preserving twelve unique physical cards per hero. */
    fun createImpactoScenario(
        rank: CardRank = CardRank.GOLD,
        seed: Long = 20261023L,
        config: RulesetConfig = RulesetCatalogue.defaultRuleset
    ): CombatState {
        val base = GameEngine.setupCombat("ref_impacto_${rank.name.lowercase()}", "ref_attempt_1", seed,
            listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO), isReferenceScenario = true,
            scenarioName = "Treino experimental: Impacto do Alvorecer ${rank.displayName} · sem recompensas", config = config)
        val deck = RulesetCatalogue.buildInitialDeckFor(HeroId.RHEN, config)
        val impactMembers = deck.filter { it.abilityId == CardAbilityId.IMPACTO_ALVORECER }.take(rank.stars)
        val impact = HandStack(CardAbilityId.IMPACTO_ALVORECER, CardType.ATTACK, rank, impactMembers)
        val remaining = deck.filterNot { it.id in impactMembers.map { c -> c.id } }
        val extraAbilities = listOf(CardAbilityId.POSTURA_LEAO, CardAbilityId.PONTE_FLAMEJANTE,
            CardAbilityId.INVESTIDA_RUBRA, CardAbilityId.POSTURA_LEAO, CardAbilityId.INVESTIDA_RUBRA)
        val used = impactMembers.map { it.id }.toMutableSet()
        val hand = listOf(impact) + extraAbilities.map { ability ->
            val card = remaining.first { it.abilityId == ability && it.id !in used }
            used.add(card.id)
            HandStack(ability, card.cardType, CardRank.BRONZE, listOf(card))
        }
        return base.copy(rhen = base.rhen.copy(hand = hand, drawPile = deck.filterNot { it.id in used }, discardPile = emptyList()))
    }


    /** A legal six-position hand with separated pairs, isolated from natural cadence metrics. */
    fun createVisualCombatScenario(
        seed: Long = 20261021L,
        config: RulesetConfig = RulesetCatalogue.defaultRuleset
    ): CombatState {
        val rhenAttack = config.rhenAttackAbility
        val base = GameEngine.setupCombat("ref_combate_visual", "ref_attempt_1", seed, listOf(EnemyKind.KAEL),
            isReferenceScenario = true, scenarioName = "Teste visual: fusão e impacto", config = config)
        fun prepared(heroId: HeroId, abilities: List<CardAbilityId>): HeroCombatState {
            val deck = RulesetCatalogue.buildInitialDeckFor(heroId, config)
            val used = mutableSetOf<String>()
            val hand = abilities.map { ability ->
                val card = deck.first { it.abilityId == ability && it.id !in used }
                used.add(card.id)
                HandStack(card.abilityId, card.cardType, CardRank.BRONZE, listOf(card))
            }
            return base.hero(heroId).copy(hand = hand, drawPile = deck.filterNot { it.id in used }, discardPile = emptyList())
        }
        return base.copy(
            rhen = prepared(HeroId.RHEN, listOf(rhenAttack, CardAbilityId.POSTURA_LEAO, rhenAttack,
                CardAbilityId.PONTE_FLAMEJANTE, CardAbilityId.INVESTIDA_RUBRA, CardAbilityId.POSTURA_LEAO)),
            ilsa = prepared(HeroId.ILSA, listOf(CardAbilityId.PRISAO_CRISTAL, CardAbilityId.ELO_INSPIRACAO, CardAbilityId.VEU_ESPELHADO,
                CardAbilityId.PRISAO_CRISTAL, CardAbilityId.PONTE_FLAMEJANTE, CardAbilityId.ELO_INSPIRACAO))
        )
    }

    fun createDoubleResonanceReadyScenario(
        seed: Long = 20261019L,
        config: RulesetConfig = RulesetCatalogue.defaultRuleset
    ): CombatState {
        val base = GameEngine.setupCombat(
            combatId = "ref_supremo_ressonancia",
            attemptId = "ref_attempt_1",
            seed = seed,
            enemiesToSpawn = listOf(EnemyKind.KAEL),
            isReferenceScenario = true,
            scenarioName = "Cenário de Referência: Supremos Prontos e Ressonância Dupla",
            config = config
        )
        val kaelWithSpecial = base.enemies.first().copy(
            charge = 3,
            guard = 15,
            currentIntention = EnemyIntention(
                intentionId = "kael_juizo",
                titlePt = "Juízo das Cinzas",
                isSpecial = true,
                targetRule = IntentionTargetRule.HIGHEST_HP_AND_OTHER,
                damageComponents = listOf(
                    AnnouncedDamageComponent(HeroId.RHEN, config.kaelJudgmentPrimaryDamage),
                    AnnouncedDamageComponent(HeroId.ILSA, config.kaelJudgmentSecondaryDamage)
                )
            )
        )
        return base.copy(
            rhen = base.rhen.copy(
                sparks = config.sparkMeterMax,
                careerSparksGained = 6,
                ultimateState = UltimateState.READY,
                ultimateTurnsRemaining = 2,
                firstUltimateReadyTurn = 1
            ),
            ilsa = base.ilsa.copy(
                sparks = config.sparkMeterMax,
                careerSparksGained = 6,
                ultimateState = UltimateState.READY,
                ultimateTurnsRemaining = 2,
                firstUltimateReadyTurn = 1
            ),
            enemies = listOf(kaelWithSpecial)
        )
    }

    fun createBridgeAndPromotionScenario(
        seed: Long = 20261019L,
        config: RulesetConfig = RulesetCatalogue.defaultRuleset
    ): CombatState {
        val rhenAttack = config.rhenAttackAbility
        val base = GameEngine.setupCombat(
            combatId = "ref_ponte_promocao",
            attemptId = "ref_attempt_1",
            seed = seed,
            enemiesToSpawn = listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO),
            isReferenceScenario = true,
            scenarioName = "Cenário de Referência: Ponte Flamejante e Elo de Inspiração",
            config = config
        )
        val rhenHand = listOf(
            HandStack(
                abilityId = CardAbilityId.PONTE_FLAMEJANTE,
                cardType = CardType.BRIDGE,
                rank = CardRank.BRONZE,
                members = listOf(PhysicalCard("rhen_ponte_flamejante_1", HeroId.RHEN, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE))
            ),
            HandStack(
                abilityId = rhenAttack,
                cardType = CardType.ATTACK,
                rank = CardRank.BRONZE,
                members = listOf(PhysicalCard("rhen_${rhenAttack.code}_1", HeroId.RHEN, rhenAttack, CardType.ATTACK))
            ),
            HandStack(
                abilityId = rhenAttack,
                cardType = CardType.ATTACK,
                rank = CardRank.SILVER,
                members = listOf(
                    PhysicalCard("rhen_${rhenAttack.code}_2", HeroId.RHEN, rhenAttack, CardType.ATTACK),
                    PhysicalCard("rhen_${rhenAttack.code}_3", HeroId.RHEN, rhenAttack, CardType.ATTACK)
                )
            ),
            HandStack(
                abilityId = CardAbilityId.POSTURA_LEAO,
                cardType = CardType.POSTURE,
                rank = CardRank.SILVER,
                members = listOf(
                    PhysicalCard("rhen_postura_leao_1", HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardType.POSTURE),
                    PhysicalCard("rhen_postura_leao_2", HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardType.POSTURE)
                )
            ),
            HandStack(
                abilityId = CardAbilityId.INVESTIDA_RUBRA,
                cardType = CardType.ATTACK,
                rank = CardRank.BRONZE,
                members = listOf(PhysicalCard("rhen_investida_rubra_1", HeroId.RHEN, CardAbilityId.INVESTIDA_RUBRA, CardType.ATTACK))
            ),
            HandStack(
                abilityId = CardAbilityId.POSTURA_LEAO,
                cardType = CardType.POSTURE,
                rank = CardRank.BRONZE,
                members = listOf(PhysicalCard("rhen_postura_leao_3", HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardType.POSTURE))
            )
        )
        val ilsaHand = listOf(
            HandStack(
                abilityId = CardAbilityId.PONTE_FLAMEJANTE,
                cardType = CardType.BRIDGE,
                rank = CardRank.BRONZE,
                members = listOf(PhysicalCard("ilsa_ponte_flamejante_1", HeroId.ILSA, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE))
            ),
            HandStack(
                abilityId = CardAbilityId.ELO_INSPIRACAO,
                cardType = CardType.INSPIRATION,
                rank = CardRank.SILVER,
                members = listOf(
                    PhysicalCard("ilsa_elo_inspiracao_1", HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION),
                    PhysicalCard("ilsa_elo_inspiracao_2", HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION)
                )
            ),
            HandStack(
                abilityId = CardAbilityId.PRISAO_CRISTAL,
                cardType = CardType.CONTROL,
                rank = CardRank.GOLD,
                members = listOf(
                    PhysicalCard("ilsa_prisao_cristal_1", HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, CardType.CONTROL),
                    PhysicalCard("ilsa_prisao_cristal_2", HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, CardType.CONTROL),
                    PhysicalCard("ilsa_prisao_cristal_3", HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, CardType.CONTROL)
                )
            ),
            HandStack(
                abilityId = CardAbilityId.VEU_ESPELHADO,
                cardType = CardType.GUARD,
                rank = CardRank.SILVER,
                members = listOf(
                    PhysicalCard("ilsa_veu_espelhado_1", HeroId.ILSA, CardAbilityId.VEU_ESPELHADO, CardType.GUARD),
                    PhysicalCard("ilsa_veu_espelhado_2", HeroId.ILSA, CardAbilityId.VEU_ESPELHADO, CardType.GUARD)
                )
            ),
            HandStack(
                abilityId = CardAbilityId.ELO_INSPIRACAO,
                cardType = CardType.INSPIRATION,
                rank = CardRank.BRONZE,
                members = listOf(PhysicalCard("ilsa_elo_inspiracao_3", HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION))
            ),
            HandStack(
                abilityId = CardAbilityId.VEU_ESPELHADO,
                cardType = CardType.GUARD,
                rank = CardRank.BRONZE,
                members = listOf(PhysicalCard("ilsa_veu_espelhado_3", HeroId.ILSA, CardAbilityId.VEU_ESPELHADO, CardType.GUARD))
            )
        )
        return base.copy(
            rhen = base.rhen.copy(hand = rhenHand, drawPile = emptyList()),
            ilsa = base.ilsa.copy(hand = ilsaHand, drawPile = emptyList())
        )
    }

    fun createKaelPhase2TransitionScenario(
        seed: Long = 20261019L,
        config: RulesetConfig = RulesetCatalogue.defaultRuleset
    ): CombatState {
        val base = GameEngine.setupCombat(
            combatId = "ref_kael_fase2",
            attemptId = "ref_attempt_1",
            seed = seed,
            enemiesToSpawn = listOf(EnemyKind.KAEL),
            bridgeBonusDamageFixed = 4,
            isReferenceScenario = true,
            scenarioName = "Cenário de Referência: Kael Transição para Fase 2",
            config = config
        )
        val kaelNearPhase2 = base.enemies.first().copy(
            hp = config.kaelPhase2ThresholdHp + 5,
            charge = 2
        )
        return base.copy(
            enemies = listOf(kaelNearPhase2)
        )
    }
}

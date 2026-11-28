package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.CardDefinition
import br.com.ressonancia.core.content.CardRankSpec
import br.com.ressonancia.core.content.OverloadRule
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.effects.LegacyCardCompiler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * 0.7.0 Etapa 1, Passo 2 (B5 / R3 / R7): golpes múltiplos OP-2 (soma por alvo pelo menor k, bônus fixo e remoção de Guarda apenas no alvo
 * principal, Estilhaçar no alvo, transbordo direito -> esquerdo, parada na vitória, abertura de Sincronia em cada alvo, prévia == resolução)
 * e regra R7 nas ondas e em "todos os inimigos" (preservando o 5.0-J.2 idêntico).
 */
class MultiHitAndR7Test {
    private val j2 = RulesetCatalogue.rulesetJ2
    private val j4 = RulesetCatalogue.rulesetJ4

    private fun stack(hero: HeroId, id: CardAbilityId, rank: CardRank, idx: Int = 1, config: br.com.ressonancia.core.content.RulesetConfig = j4): HandStack {
        val type = RulesetCatalogue.cardDefinition(id, config).cardType
        return HandStack(id, type, rank, listOf(PhysicalCard("${hero.name.lowercase()}_${id.code}_$idx", hero, id, type)))
    }

    private fun twoWolvesCombat(config: br.com.ressonancia.core.content.RulesetConfig = j4): CombatState {
        val base = GameEngine.setupCombat("mh_r7", "a1", 55L, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), config = config)
        return base.copy(enemies = base.enemies.mapIndexed { idx, e -> e.copy(hp = 40, maxHp = 40, guard = 0, positionIndex = idx) })
    }

    @Test
    fun multiHitSumsPerTargetPreservingScorch() {
        val card = stack(HeroId.RHEN, CardAbilityId.GATILHO_CONTINUO, CardRank.BRONZE)
        val noScorchBase = twoWolvesCombat()
        val e0 = noScorchBase.enemies[0].instanceId
        val stateNoScorch = noScorchBase.copy(
            rhen = noScorchBase.rhen.copy(hand = listOf(card), drawPile = emptyList(), discardPile = emptyList()),
            ilsa = noScorchBase.ilsa.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList())
        )
        val stateWithScorch = stateNoScorch.copy(
            enemies = stateNoScorch.enemies.mapIndexed { idx, enemy -> if (idx == 0) enemy.copy(scorchStacks = 2, scorchTurnsRemaining = 2) else enemy }
        )

        val resNoScorch = GameEngine.resolveTurn(
            stateNoScorch,
            HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, card.primaryPhysicalId, ActionTarget.EnemyTarget(e0)))),
            HeroTurnPlan(HeroId.ILSA),
            "mh_no_scorch",
            config = j4
        )
        val resWithScorch = GameEngine.resolveTurn(
            stateWithScorch,
            HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, card.primaryPhysicalId, ActionTarget.EnemyTarget(e0)))),
            HeroTurnPlan(HeroId.ILSA),
            "mh_with_scorch",
            config = j4
        )

        val dmgNo = resNoScorch.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single { it.sourceHeroId == HeroId.RHEN }
        val dmgYes = resWithScorch.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single { it.sourceHeroId == HeroId.RHEN }
        assertEquals(8, dmgNo.receivedDamage)
        val expectedWithScorch = (8 * (100 + 2 * j4.scorchPctPerStack)) / 100
        assertEquals(expectedWithScorch, dmgYes.receivedDamage)
        assertTrue(dmgYes.receivedDamage > dmgNo.receivedDamage)
    }

    @Test
    fun leastKLeavesExactKillingSumOnPrimaryAndEmitsMultiHitOverflow() {
        val base = twoWolvesCombat()
        val e0 = base.enemies[0].copy(hp = 6, maxHp = 40, guard = 0)
        val e1 = base.enemies[1].copy(hp = 30, maxHp = 40, guard = 0)
        val silver = stack(HeroId.RHEN, CardAbilityId.GATILHO_CONTINUO, CardRank.SILVER) // 3x4
        val state = base.copy(
            enemies = listOf(e0, e1),
            rhen = base.rhen.copy(hand = listOf(silver), drawPile = emptyList(), discardPile = emptyList()),
            ilsa = base.ilsa.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList())
        )
        val res = GameEngine.resolveTurn(
            state,
            HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, silver.primaryPhysicalId, ActionTarget.EnemyTarget(e0.instanceId)))),
            HeroTurnPlan(HeroId.ILSA),
            "mh_least_k",
            config = j4
        )

        val hits = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().filter { it.sourceHeroId == HeroId.RHEN }
        assertEquals(2, hits.size)
        // k=2 (2*4=8 >= 6), sobra 1 golpe (4) para e1
        assertEquals(e0.instanceId, hits[0].targetEnemyId)
        assertEquals(8, hits[0].receivedDamage)
        assertEquals(0, res.nextState.enemies[0].hp)
        assertEquals(e1.instanceId, hits[1].targetEnemyId)
        assertEquals(4, hits[1].receivedDamage)

        val overflow = res.events.filterIsInstance<CombatDomainEvent.MultiHitOverflow>().single()
        assertEquals(e0.instanceId, overflow.fromEnemyId)
        assertEquals(e1.instanceId, overflow.toEnemyId)
        assertEquals(1, overflow.remainingHits)
    }

    @Test
    fun fixedBonusesCapAndRemoveGuardApplyOnlyOnPrimaryTarget() {
        val base = twoWolvesCombat()
        val e0 = base.enemies[0].copy(hp = 15, maxHp = 40, guard = 10)
        val e1 = base.enemies[1].copy(hp = 30, maxHp = 40, guard = 5)
        val gold = stack(HeroId.RHEN, CardAbilityId.GATILHO_CONTINUO, CardRank.GOLD) // 4x5; RG; S+12
        val state = base.copy(
            enemies = listOf(e0, e1),
            syncTracking = true,
            partnerHitsThisTurn = SyncHitLog(base.turnNumber, listOf(SyncHit(HeroId.ILSA, e0.instanceId))),
            rhen = base.rhen.copy(
                hand = listOf(gold), drawPile = emptyList(), discardPile = emptyList(),
                nextAttackBonusFixed = 6
            ),
            selfNextAttackBonusFixed = mapOf(HeroId.RHEN to 4), // 6 + 4 + 12 Sincronia = 22 -> teto 15
            ilsa = base.ilsa.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList())
        )
        val res = GameEngine.resolveTurn(
            state,
            HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, gold.primaryPhysicalId, ActionTarget.EnemyTarget(e0.instanceId)))),
            HeroTurnPlan(HeroId.ILSA),
            "mh_fixed_rg",
            config = j4
        )

        val guardRemoved = res.events.filterIsInstance<CombatDomainEvent.GuardRemovedBeforeHit>()
        assertEquals(listOf(e0.instanceId), guardRemoved.map { it.targetEnemyId })

        val hits = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().filter { it.sourceHeroId == HeroId.RHEN }
        assertEquals(2, hits.size)
        // Alvo principal: k=1 (5 + teto 15 = 20 >= 15 vida após RG); sobram 3 golpes (15) em e1 sem RG e sem bônus fixo
        assertEquals(20, hits[0].receivedDamage)
        assertEquals(15, hits[1].receivedDamage)
        assertEquals(5, hits[1].absorbedByGuard)
        assertEquals(10, hits[1].hpLost)
        assertEquals(20, res.nextState.enemies[1].hp)
        assertEquals(0, res.nextState.enemies[1].guard)
    }

    @Test
    fun r7RestrictsFixedBonusToMainTargetInWavesAndAllEnemiesInJ4WhilePreservingJ2() {
        // 1) Lâmina Ascendente (Attack + SplashOthers wave): bônus fixo em e0 nos dois rulesets, mas em e1 só no J.2 (e % vale nos dois)
        for (cfg in listOf(j2, j4)) {
            val base = twoWolvesCombat(cfg)
            val lamina = stack(HeroId.RHEN, CardAbilityId.LAMINA_ASCENDENTE, CardRank.BRONZE, config = cfg) // 9; onda 4
            val e0 = base.enemies[0].copy(hp = 40, guard = 0)
            val e1 = base.enemies[1].copy(hp = 40, guard = 0, scorchStacks = 2, scorchTurnsRemaining = 2)
            val state = base.copy(
                enemies = listOf(e0, e1),
                rhen = base.rhen.copy(hand = listOf(lamina), drawPile = emptyList(), discardPile = emptyList(), nextAttackBonusFixed = 6),
                ilsa = base.ilsa.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList())
            )
            val res = GameEngine.resolveTurn(
                state,
                HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, lamina.primaryPhysicalId, ActionTarget.EnemyTarget(e0.instanceId)))),
                HeroTurnPlan(HeroId.ILSA),
                "r7_wave_${cfg.rulesetVersion}",
                config = cfg
            )
            val hits = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().filter { it.sourceHeroId == HeroId.RHEN }
            assertEquals(15, hits[0].receivedDamage) // 9 + 6 em ambos
            val waveExpected = if (cfg.fixedBonusMainTargetOnly) {
                (4 * (100 + 2 * cfg.scorchPctPerStack)) / 100 // sem fixo, com Chamuscar
            } else {
                ((4 + 6) * (100 + 2 * cfg.scorchPctPerStack)) / 100 // J.2 antigo
            }
            assertEquals("onda em ${cfg.rulesetVersion}", waveExpected, hits[1].receivedDamage)
        }

        // 2) Investida Rubra Ouro (ALL_ENEMIES): J.2 leva +6 em todos, J.4 leva +6 só no alvo principal (e % vale em todos)
        for (cfg in listOf(j2, j4)) {
            val base = twoWolvesCombat(cfg)
            val investida = stack(HeroId.RHEN, CardAbilityId.INVESTIDA_RUBRA, CardRank.GOLD, config = cfg) // 18 em todos
            val e0 = base.enemies[0].copy(hp = 60, guard = 0)
            val e1 = base.enemies[1].copy(hp = 60, guard = 0, scorchStacks = 2, scorchTurnsRemaining = 2)
            val state = base.copy(
                enemies = listOf(e0, e1),
                rhen = base.rhen.copy(hand = listOf(investida), drawPile = emptyList(), discardPile = emptyList(), nextAttackBonusFixed = 6),
                ilsa = base.ilsa.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList())
            )
            val res = GameEngine.resolveTurn(
                state,
                HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, investida.primaryPhysicalId, ActionTarget.EnemyTarget(e0.instanceId)))),
                HeroTurnPlan(HeroId.ILSA),
                "r7_all_${cfg.rulesetVersion}",
                config = cfg
            )
            val hits = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().filter { it.sourceHeroId == HeroId.RHEN }
            assertEquals(24, hits[0].receivedDamage)
            val secondExpected = if (cfg.fixedBonusMainTargetOnly) {
                (18 * (100 + 2 * cfg.scorchPctPerStack)) / 100
            } else {
                ((18 + 6) * (100 + 2 * cfg.scorchPctPerStack)) / 100
            }
            assertEquals("todos os inimigos em ${cfg.rulesetVersion}", secondExpected, hits[1].receivedDamage)
        }
    }

    @Test
    fun shatterBoostsTargetSumAndIsConsumedAtEndOfCard() {
        val base = twoWolvesCombat()
        val silver = stack(HeroId.RHEN, CardAbilityId.GATILHO_CONTINUO, CardRank.SILVER) // 3x4 = 12
        val e0 = base.enemies[0].copy(hp = 30, hasShatter = true)
        val e1 = base.enemies[1].copy(hp = 30, hasShatter = false)
        val state = base.copy(
            enemies = listOf(e0, e1),
            rhen = base.rhen.copy(hand = listOf(silver), drawPile = emptyList(), discardPile = emptyList()),
            ilsa = base.ilsa.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList())
        )
        val res = GameEngine.resolveTurn(
            state,
            HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, silver.primaryPhysicalId, ActionTarget.EnemyTarget(e0.instanceId)))),
            HeroTurnPlan(HeroId.ILSA),
            "mh_shatter",
            config = j4
        )
        val hit = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single { it.sourceHeroId == HeroId.RHEN }
        val expected = (12 * (100 + j4.shatterBonusPct)) / 100
        assertEquals(expected, hit.receivedDamage)
        assertFalse(res.nextState.enemies[0].hasShatter)
    }

    @Test
    fun overflowFollowsRightThenWrapsLeftSkippingDeadAndStopsOnVictory() {
        val base = GameEngine.setupCombat("mh_wrap", "a1", 71L, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), config = j4)
        val silver = stack(HeroId.RHEN, CardAbilityId.GATILHO_CONTINUO, CardRank.SILVER) // 3x4
        // Trio [E0(vivo 30), E1(baixo 4), E2(morto 0)]: ao mirar E1, k=1 abate E1, pula E2 morto e volta para E0 à esquerda
        val e0 = base.enemies[0].copy(hp = 30, maxHp = 30, guard = 0, positionIndex = 0)
        val e1 = base.enemies[1].copy(hp = 4, maxHp = 30, guard = 0, positionIndex = 1)
        val e2Dead = base.enemies[2].copy(hp = 0, maxHp = 30, guard = 0, positionIndex = 2)
        val wrapState = base.copy(
            enemies = listOf(e0, e1, e2Dead),
            rhen = base.rhen.copy(hand = listOf(silver), drawPile = emptyList(), discardPile = emptyList()),
            ilsa = base.ilsa.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList())
        )
        val wrapRes = GameEngine.resolveTurn(
            wrapState,
            HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, silver.primaryPhysicalId, ActionTarget.EnemyTarget(e1.instanceId)))),
            HeroTurnPlan(HeroId.ILSA),
            "mh_wrap_res",
            config = j4
        )
        val wrapHits = wrapRes.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().filter { it.sourceHeroId == HeroId.RHEN }
        assertEquals(listOf(e1.instanceId, e0.instanceId), wrapHits.map { it.targetEnemyId })
        assertEquals(listOf(4, 8), wrapHits.map { it.receivedDamage })

        // Inimigo único com 3 de Vida: k=1 vence e a carta encerra sem transbordo nem erro
        val soloState = wrapState.copy(enemies = listOf(e1.copy(hp = 3)))
        val soloRes = GameEngine.resolveTurn(
            soloState,
            HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, silver.primaryPhysicalId, ActionTarget.EnemyTarget(e1.instanceId)))),
            HeroTurnPlan(HeroId.ILSA),
            "mh_solo_win",
            config = j4
        )
        assertEquals(CombatPhase.VICTORY, soloRes.nextState.phase)
        assertEquals(0, soloRes.events.filterIsInstance<CombatDomainEvent.MultiHitOverflow>().size)
    }

    @Test
    fun partnerSyncOpensOnEveryTargetHitByMultiHit() {
        val base = twoWolvesCombat()
        val e0 = base.enemies[0].copy(hp = 6, maxHp = 40)
        val e1 = base.enemies[1].copy(hp = 40, maxHp = 40)
        // Iniciativa é de Ilsa; colocamos Rhen com iniciativa ou Rhen age no slot 1 e Ilsa no slot 2!
        val gatilho = stack(HeroId.RHEN, CardAbilityId.GATILHO_CONTINUO, CardRank.SILVER) // 3x4 -> mata e0 (8), sobra 1x4 em e1
        val agulhaPrata = stack(HeroId.ILSA, CardAbilityId.AGULHA_DE_CRISTAL, CardRank.SILVER) // 11; S+3
        val state = base.copy(
            initiative = HeroId.RHEN,
            syncTracking = true,
            enemies = listOf(e0, e1),
            rhen = base.rhen.copy(hand = listOf(gatilho), drawPile = emptyList(), discardPile = emptyList()),
            ilsa = base.ilsa.copy(hand = listOf(agulhaPrata), drawPile = emptyList(), discardPile = emptyList())
        )
        val res = GameEngine.resolveTurn(
            state,
            HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, gatilho.primaryPhysicalId, ActionTarget.EnemyTarget(e0.instanceId)))),
            HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.PLAY, agulhaPrata.primaryPhysicalId, ActionTarget.EnemyTarget(e1.instanceId)))),
            "mh_opens_sync",
            config = j4
        )
        val ilsaHit = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single { it.sourceHeroId == HeroId.ILSA }
        assertEquals(14, ilsaHit.receivedDamage) // 11 base + 3 Sincronia porque Rhen acertou e1 no transbordo
    }

    @Test
    fun previewMatchesResolutionOnPrimaryTargetForAllRanksAndModifiers() {
        val overload = OverloadRule(id = "test_overload", threshold = 3, attackBonusPct = 50, guardLossDivisor = 3, risePerTurn = 1)
        val baseConfig = j4.copy(overload = overload)
        for (rank in CardRank.entries) {
            val base = twoWolvesCombat(baseConfig)
            val card = stack(HeroId.RHEN, CardAbilityId.GATILHO_CONTINUO, rank, config = baseConfig)
            val lowTarget = base.enemies[0].copy(hp = 7, guard = 6, hasShatter = true)
            val state = base.copy(
                syncTracking = true,
                overloadThisTurn = true,
                partnerHitsThisTurn = SyncHitLog(base.turnNumber, listOf(SyncHit(HeroId.ILSA, lowTarget.instanceId))),
                enemies = listOf(lowTarget, base.enemies[1]),
                rhen = base.rhen.copy(hand = listOf(card), drawPile = emptyList(), discardPile = emptyList(), nextAttackBonusFixed = 5),
                ilsa = base.ilsa.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList())
            )
            val plan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
                PlannedAction(ActionVerb.PLAY, card.primaryPhysicalId, ActionTarget.EnemyTarget(lowTarget.instanceId))
            ))
            val preview = GameEngine.preview(state, plan, baseConfig).actionPreviews[0]
            val spec = RulesetCatalogue.cardDefinition(CardAbilityId.GATILHO_CONTINUO, baseConfig).spec(rank)
            assertTrue("${rank}: breakdown deve citar ${spec.hits}×${spec.baseDamage}: ${preview.modifierBreakdownPt}",
                preview.modifierBreakdownPt.any { it.contains("${spec.hits}×${spec.baseDamage}") })

            val eval = PlanAssistanceRules.evaluateCardOptions(state, HeroId.RHEN, HeroTurnPlan(HeroId.RHEN), card, baseConfig)
            val enemyEval = eval.enemyTargetPreviews.first { it.enemyId == lowTarget.instanceId }
            assertEquals("avaliação do card == prévia em $rank", preview.predictedDamage, enemyEval.predictedReceivedDamage)
            assertTrue("${rank}: enemyEval deve citar ${spec.hits}×${spec.baseDamage}",
                enemyEval.modifierBreakdownPt.any { it.contains("${spec.hits}×${spec.baseDamage}") })

            val res = GameEngine.resolveTurn(state, plan, HeroTurnPlan(HeroId.ILSA), "mh_prev_$rank", config = baseConfig)
            val primaryHit = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()
                .first { it.sourceHeroId == HeroId.RHEN && it.targetEnemyId == lowTarget.instanceId }
            assertEquals("prévia == resolução em $rank", preview.predictedDamage, primaryHit.receivedDamage)
        }
    }

    @Test
    fun hitsAboveOneRefusedOutsideJ4OrWhenCombinedWithIncompatibleFields() {
        val multiSpec = CardRankSpec(rank = CardRank.BRONZE, hits = 2, baseDamage = 4, effectTextPt = "2×4", targetSummaryPt = "1 ação")
        val card = CardDefinition(CardAbilityId.GATILHO_CONTINUO, "Sintética", CardType.ATTACK, "", ranks = mapOf(CardRank.BRONZE to multiSpec))
        assertTrue(LegacyCardCompiler.compile(card, CardRank.BRONZE, j4).isNotEmpty())
        for (badCfg in listOf(null, j2)) {
            try {
                LegacyCardCompiler.compile(card, CardRank.BRONZE, badCfg)
                fail("config=${badCfg?.rulesetVersion} deveria recusar hits > 1")
            } catch (e: IllegalArgumentException) {
                assertTrue(e.message.orEmpty().contains("hits"))
            }
        }
        val badCombos = listOf(
            CardType.GUARD to multiSpec,
            CardType.INSPIRATION to multiSpec,
            CardType.ATTACK to multiSpec.copy(hitsAllEnemies = true),
            CardType.ATTACK to multiSpec.copy(secondaryEnemyDamage = 2),
            CardType.ATTACK to multiSpec.copy(delayedDamage = 5)
        )
        for ((type, s) in badCombos) {
            try {
                LegacyCardCompiler.compile(card.copy(cardType = type, ranks = mapOf(CardRank.BRONZE to s)), CardRank.BRONZE, j4)
                fail("$type deveria recusar")
            } catch (e: IllegalArgumentException) {
                assertTrue(e.message.orEmpty().contains("hits"))
            }
        }
    }
}

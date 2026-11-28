package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.DamageAndEffectsRules
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.effects.EffectOp
import br.com.ressonancia.core.rules.effects.HeroTargetSpec
import br.com.ressonancia.core.rules.effects.LegacyCardCompiler
import org.junit.Assert.*
import org.junit.Test

/**
 * Testes unitários das três cartas novas do Presente (0.6.0, ruleset J.2):
 * - Bigorna Firme (RHEN / POSTURE, alternativa a Postura do Leão)
 * - Runa da Fissura (ILSA / INSPIRATION, alternativa a Elo de Inspiração)
 * - Ponte de Geada (PONTE / BRIDGE, alternativa a Ponte Flamejante)
 */
class PresentCardsRulesTest {

    private val config = RulesetCatalogue.rulesetJ2

    private fun fixture(
        rhenCard: PhysicalCard? = null,
        rhenRank: CardRank = CardRank.BRONZE,
        ilsaCard: PhysicalCard? = null,
        ilsaRank: CardRank = CardRank.BRONZE,
        enemies: List<EnemyKind> = listOf(EnemyKind.SENTINELA_LASCA)
    ): CombatState {
        val base = GameEngine.setupCombat(
            combatId = "present_test",
            attemptId = "a1",
            seed = 42L,
            enemiesToSpawn = enemies,
            config = config
        )
        val rHand = if (rhenCard != null) listOf(HandStack(rhenCard.abilityId, rhenCard.cardType, rhenRank, listOf(rhenCard))) else emptyList()
        val iHand = if (ilsaCard != null) listOf(HandStack(ilsaCard.abilityId, ilsaCard.cardType, ilsaRank, listOf(ilsaCard))) else emptyList()
        return base.copy(
            rhen = base.rhen.copy(hand = rHand, drawPile = emptyList(), discardPile = emptyList()),
            ilsa = base.ilsa.copy(hand = iHand, drawPile = emptyList(), discardPile = emptyList())
        )
    }

    // =========================================================================
    // 1. BIGORNA FIRME
    // =========================================================================

    @Test
    fun testBigornaBronzeCompilationAndExecution() {
        val ops = LegacyCardCompiler.compile(CardAbilityId.BIGORNA_FIRME, CardRank.BRONZE, config)
        val postureOp = ops.filterIsInstance<EffectOp.Posture>().single()
        assertEquals(30, postureOp.reductionPct)
        assertFalse("Sem Provocar", postureOp.provoke)
        assertEquals("Sem contra-ataque", 0, postureOp.counterAttack)
        assertFalse("Sem imunidade a debuffs no Bronze", postureOp.debuffImmunity)

        val guardOp = ops.filterIsInstance<EffectOp.GainGuard>().single()
        assertEquals(4, guardOp.amount)
        assertEquals(HeroTargetSpec.SELF, guardOp.target)

        val card = PhysicalCard("bigorna_b", HeroId.RHEN, CardAbilityId.BIGORNA_FIRME, CardType.POSTURE)
        val state = fixture(rhenCard = card, rhenRank = CardRank.BRONZE)
        val planR = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, card.id)))
        val res = GameEngine.resolveTurn(state, planR, HeroTurnPlan(HeroId.ILSA), "res1", config = config)

        val guardEvents = res.events.filterIsInstance<CombatDomainEvent.GuardGainedByHero>()
        assertEquals(1, guardEvents.size)
        assertEquals(HeroId.RHEN, guardEvents[0].heroId)
        assertEquals(4, guardEvents[0].amount)
    }

    @Test
    fun testBigornaSilverCompilationAndExecution() {
        val ops = LegacyCardCompiler.compile(CardAbilityId.BIGORNA_FIRME, CardRank.SILVER, config)
        val postureOp = ops.filterIsInstance<EffectOp.Posture>().single()
        assertEquals(40, postureOp.reductionPct)
        assertFalse(postureOp.provoke)
        assertEquals(0, postureOp.counterAttack)

        val guardOps = ops.filterIsInstance<EffectOp.GainGuard>()
        assertEquals(2, guardOps.size)
        assertEquals(6, guardOps.first { it.target == HeroTargetSpec.SELF }.amount)
        assertEquals(4, guardOps.first { it.target == HeroTargetSpec.PARTNER }.amount)

        val card = PhysicalCard("bigorna_s", HeroId.RHEN, CardAbilityId.BIGORNA_FIRME, CardType.POSTURE)
        val state = fixture(rhenCard = card, rhenRank = CardRank.SILVER)
        val planR = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, card.id)))
        val res = GameEngine.resolveTurn(state, planR, HeroTurnPlan(HeroId.ILSA), "res2", config = config)

        val guardEvents = res.events.filterIsInstance<CombatDomainEvent.GuardGainedByHero>()
        assertEquals(2, guardEvents.size)
        assertEquals(6, guardEvents.first { it.heroId == HeroId.RHEN }.amount)
        assertEquals(4, guardEvents.first { it.heroId == HeroId.ILSA }.amount)
    }

    @Test
    fun testBigornaGoldCompilationAndExecution() {
        val ops = LegacyCardCompiler.compile(CardAbilityId.BIGORNA_FIRME, CardRank.GOLD, config)
        val postureOp = ops.filterIsInstance<EffectOp.Posture>().single()
        assertEquals(50, postureOp.reductionPct)
        assertTrue("Imunidade a debuffs no Ouro", postureOp.debuffImmunity)
        assertFalse(postureOp.provoke)
        assertEquals(0, postureOp.counterAttack)

        val guardOp = ops.filterIsInstance<EffectOp.GainGuard>().single()
        assertEquals(8, guardOp.amount)
        assertEquals(HeroTargetSpec.ALL_STANDING_HEROES, guardOp.target)

        val card = PhysicalCard("bigorna_g", HeroId.RHEN, CardAbilityId.BIGORNA_FIRME, CardType.POSTURE)
        val state = fixture(rhenCard = card, rhenRank = CardRank.GOLD)
        val planR = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, card.id)))
        val res = GameEngine.resolveTurn(state, planR, HeroTurnPlan(HeroId.ILSA), "res3", config = config)

        val guardEvents = res.events.filterIsInstance<CombatDomainEvent.GuardGainedByHero>()
        assertEquals(2, guardEvents.size)
        assertEquals(8, guardEvents.first { it.heroId == HeroId.RHEN }.amount)
        assertEquals(8, guardEvents.first { it.heroId == HeroId.ILSA }.amount)
    }

    // =========================================================================
    // 2. RUNA DA FISSURA
    // =========================================================================

    @Test
    fun testRunaBronzeAppliesShatterNoDamageCountsAsInspirationNoPromotion() {
        val card = PhysicalCard("runa_1", HeroId.ILSA, CardAbilityId.RUNA_DA_FISSURA, CardType.INSPIRATION)
        val targetEnemy = "enemy_target"
        val state = fixture(ilsaCard = card, ilsaRank = CardRank.BRONZE).let { s ->
            s.copy(enemies = listOf(s.enemies.first().copy(instanceId = targetEnemy)))
        }
        val planI = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, card.id, ActionTarget.EnemyTarget(targetEnemy))
        ))
        val res = GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN), planI, "res_runa_b", config = config)

        // Sem dano
        val dmgEvents = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()
        assertTrue("Runa Bronze não causa dano", dmgEvents.isEmpty())

        // Inimigo ganhou Estilhaçar
        val statusEvents = res.events.filterIsInstance<CombatDomainEvent.StatusAppliedToEnemy>()
        assertTrue("Deve aplicar Estilhaçar", statusEvents.any { it.statusNamePt == "Estilhaçar" })

        // Não foi exilada (permanece no ciclo do herói)
        assertFalse("Runa não possui Exílio", res.nextState.ilsa.exilePile.any { it.physicalCard.id == card.id })
        val allIlsaCards = res.nextState.ilsa.hand.flatMap { it.members } + res.nextState.ilsa.drawPile + res.nextState.ilsa.discardPile
        assertTrue("Runa permanece no ciclo (não foi exilada)", allIlsaCards.any { it.id == card.id })
        assertTrue("Nenhuma carta foi exilada", res.events.filterIsInstance<CombatDomainEvent.StackExiled>().isEmpty())
    }

    @Test
    fun testRunaSilverDamageAndShatter() {
        val card = PhysicalCard("runa_2", HeroId.ILSA, CardAbilityId.RUNA_DA_FISSURA, CardType.INSPIRATION)
        val targetEnemy = "enemy_target"
        val state = fixture(ilsaCard = card, ilsaRank = CardRank.SILVER).let { s ->
            s.copy(enemies = listOf(s.enemies.first().copy(instanceId = targetEnemy, guard = 0)))
        }
        val planI = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, card.id, ActionTarget.EnemyTarget(targetEnemy))
        ))
        val res = GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN), planI, "res_runa_s", config = config)

        val dmgEvent = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single()
        assertEquals(4, dmgEvent.receivedDamage)
        val statusEvents = res.events.filterIsInstance<CombatDomainEvent.StatusAppliedToEnemy>()
        assertTrue(statusEvents.any { it.statusNamePt == "Estilhaçar" })
    }

    @Test
    fun testRunaGoldDamageShatterAndRhenAttackBonus() {
        val runaCard = PhysicalCard("runa_3", HeroId.ILSA, CardAbilityId.RUNA_DA_FISSURA, CardType.INSPIRATION)
        val rhenAttack = PhysicalCard("ataque_rhen", HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardType.ATTACK)
        val targetEnemy = "enemy_target"
        val state = fixture(
            rhenCard = rhenAttack,
            rhenRank = CardRank.BRONZE,
            ilsaCard = runaCard,
            ilsaRank = CardRank.GOLD
        ).let { s ->
            s.copy(initiative = HeroId.ILSA, enemies = listOf(s.enemies.first().copy(instanceId = targetEnemy, guard = 0)))
        }

        // Ilsa joga Runa Ouro (6 dano + Estilhaçar + concede +4 de ataque a Rhen).
        // Rhen joga Impacto Bronze (baseDamage 10, com +4 = 14; com Estilhaçar do alvo = 14 * 1.5 = 21).
        val planI = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, runaCard.id, ActionTarget.EnemyTarget(targetEnemy))
        ))
        val planR = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, rhenAttack.id, ActionTarget.EnemyTarget(targetEnemy))
        ))
        val res = GameEngine.resolveTurn(state, planR, planI, "res_runa_g", config = config)

        val dmgEvents = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()
        assertEquals(2, dmgEvents.size)
        // Dano da Runa Ouro
        assertEquals(6, dmgEvents[0].receivedDamage)
        // Dano do Impacto Bronze (base 12) de Rhen com bônus (+4) e Estilhaçar ((12 + 4) * 1.5 = 24)
        assertEquals(24, dmgEvents[1].receivedDamage)
    }

    @Test
    fun testRunaCanBePlayedWithPartnerFallen() {
        val card = PhysicalCard("runa_fallen", HeroId.ILSA, CardAbilityId.RUNA_DA_FISSURA, CardType.INSPIRATION)
        val state = fixture(ilsaCard = card, ilsaRank = CardRank.BRONZE).let { s ->
            s.copy(rhen = s.rhen.copy(hp = 0))
        }
        val action = PlannedAction(ActionVerb.PLAY, card.id, ActionTarget.EnemyTarget(state.enemies.first().instanceId))
        val validation = GameEngine.validatePlannedAction(state, HeroId.ILSA, HeroTurnPlan(HeroId.ILSA), 0, action, config)
        assertTrue("Runa da Fissura pode ser jogada com parceiro caído: ${validation.messagePt}", validation.isValid)
    }

    @Test
    fun testInspirationLimitEnforcedForRuna() {
        val runa1 = PhysicalCard("runa_a", HeroId.ILSA, CardAbilityId.RUNA_DA_FISSURA, CardType.INSPIRATION)
        val runa2 = PhysicalCard("runa_b", HeroId.ILSA, CardAbilityId.RUNA_DA_FISSURA, CardType.INSPIRATION)
        val targetEnemy = "enemy_target"
        val state = fixture().let { s ->
            val hand = listOf(
                HandStack(runa1.abilityId, runa1.cardType, CardRank.BRONZE, listOf(runa1)),
                HandStack(runa2.abilityId, runa2.cardType, CardRank.BRONZE, listOf(runa2))
            )
            s.copy(
                ilsa = s.ilsa.copy(hand = hand),
                enemies = listOf(s.enemies.first().copy(instanceId = targetEnemy))
            )
        }
        val planI = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, runa1.id, ActionTarget.EnemyTarget(targetEnemy)),
            PlannedAction(ActionVerb.PLAY, runa2.id, ActionTarget.EnemyTarget(targetEnemy))
        ))
        val res = GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN), planI, "res_limit", config = config)

        // Primeira ação executa com sucesso, segunda falha pelo limite de 1 Inspiração por turno
        val actions = res.events.filterIsInstance<CombatDomainEvent.ActionExecuted>()
        val failures = res.events.filterIsInstance<CombatDomainEvent.ActionFailed>()
        assertEquals(1, actions.size)
        assertEquals(1, failures.size)
        assertEquals(ActionFailureReason.INSPIRATION_LIMIT_EXCEEDED, failures[0].reason)
    }

    // =========================================================================
    // 3. PONTE DE GEADA
    // =========================================================================

    @Test
    fun testPonteDeGeadaBronzeDamageAndSelfGuard() {
        val card = PhysicalCard("geada_b", HeroId.RHEN, CardAbilityId.PONTE_DE_GEADA, CardType.BRIDGE)
        val targetEnemy = "enemy_target"
        val state = fixture(rhenCard = card, rhenRank = CardRank.BRONZE).let { s ->
            s.copy(enemies = listOf(s.enemies.first().copy(instanceId = targetEnemy, guard = 0)))
        }
        val planR = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, card.id, ActionTarget.EnemyTarget(targetEnemy))
        ))
        val res = GameEngine.resolveTurn(state, planR, HeroTurnPlan(HeroId.ILSA), "res_geada_b", config = config)

        val dmg = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single()
        assertEquals(7, dmg.receivedDamage)
        val guard = res.events.filterIsInstance<CombatDomainEvent.GuardGainedByHero>().single()
        assertEquals(HeroId.RHEN, guard.heroId)
        assertEquals(3, guard.amount)
    }

    @Test
    fun testPonteDeGeadaSilverDamageAndSelfGuard() {
        val card = PhysicalCard("geada_s", HeroId.ILSA, CardAbilityId.PONTE_DE_GEADA, CardType.BRIDGE)
        val targetEnemy = "enemy_target"
        val state = fixture(ilsaCard = card, ilsaRank = CardRank.SILVER).let { s ->
            s.copy(enemies = listOf(s.enemies.first().copy(instanceId = targetEnemy, guard = 0)))
        }
        val planI = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, card.id, ActionTarget.EnemyTarget(targetEnemy))
        ))
        val res = GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN), planI, "res_geada_s", config = config)

        val dmg = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single()
        assertEquals(11, dmg.receivedDamage)
        val guard = res.events.filterIsInstance<CombatDomainEvent.GuardGainedByHero>().single()
        assertEquals(HeroId.ILSA, guard.heroId)
        assertEquals(5, guard.amount)
    }

    @Test
    fun testPonteDeGeadaGoldDamageGuardAndFreeze() {
        val card = PhysicalCard("geada_g", HeroId.RHEN, CardAbilityId.PONTE_DE_GEADA, CardType.BRIDGE)
        val targetEnemy = "enemy_target"
        val state = fixture(rhenCard = card, rhenRank = CardRank.GOLD).let { s ->
            s.copy(enemies = listOf(s.enemies.first().copy(instanceId = targetEnemy, guard = 0, resistanceUntilEndOfTurn = 0)))
        }
        val planR = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, card.id, ActionTarget.EnemyTarget(targetEnemy))
        ))
        val res = GameEngine.resolveTurn(state, planR, HeroTurnPlan(HeroId.ILSA), "res_geada_g", config = config)

        val dmg = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single()
        assertEquals(16, dmg.receivedDamage)
        val guard = res.events.filterIsInstance<CombatDomainEvent.GuardGainedByHero>().single()
        assertEquals(HeroId.RHEN, guard.heroId)
        assertEquals(6, guard.amount)
        val freezeStatus = res.events.filterIsInstance<CombatDomainEvent.StatusAppliedToEnemy>().firstOrNull { it.statusNamePt == "Congelar" }
        assertNotNull("Deve aplicar Congelar", freezeStatus)
    }

    @Test
    fun testPonteDeGeadaSendBridgeAcross() {
        val card = PhysicalCard("geada_send", HeroId.RHEN, CardAbilityId.PONTE_DE_GEADA, CardType.BRIDGE)
        val partnerCard = PhysicalCard("geada_recv", HeroId.ILSA, CardAbilityId.PONTE_DE_GEADA, CardType.BRIDGE)
        val state = fixture(
            rhenCard = card,
            rhenRank = CardRank.BRONZE,
            ilsaCard = partnerCard,
            ilsaRank = CardRank.BRONZE
        )
        // Rhen envia a carta da ponte para Ilsa
        val planR = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.BRIDGE, card.id)
        ))
        val res = GameEngine.resolveTurn(state, planR, HeroTurnPlan(HeroId.ILSA), "res_send", config = config)

        // A carta cruza a ponte
        val bridgeEvents = res.events.filterIsInstance<CombatDomainEvent.BridgeTransferred>()
        assertTrue("Deve haver evento de travessia da ponte", bridgeEvents.isNotEmpty())
    }

    @Test
    fun testSharedBridgeEnforcementInSetupCombat() {
        val deck = DeckSelection(
            abilities = mapOf(
                HeroId.RHEN to listOf(CardAbilityId.IMPACTO_ALVORECER, CardAbilityId.POSTURA_LEAO, CardAbilityId.INVESTIDA_RUBRA),
                HeroId.ILSA to listOf(CardAbilityId.PRISAO_CRISTAL, CardAbilityId.ELO_INSPIRACAO, CardAbilityId.VEU_ESPELHADO)
            ),
            bridgeAbility = CardAbilityId.PONTE_DE_GEADA
        )
        val combat = GameEngine.setupCombat(
            combatId = "test_shared",
            attemptId = "a1",
            seed = 1L,
            enemiesToSpawn = listOf(EnemyKind.ECO_LOBO),
            config = config,
            deck = deck
        )
        val rhenBridges = combat.rhen.drawPile.filter { it.abilityId == CardAbilityId.PONTE_DE_GEADA }
        val ilsaBridges = combat.ilsa.drawPile.filter { it.abilityId == CardAbilityId.PONTE_DE_GEADA }
        assertEquals(3, rhenBridges.size + combat.rhen.hand.count { it.abilityId == CardAbilityId.PONTE_DE_GEADA })
        assertEquals(3, ilsaBridges.size + combat.ilsa.hand.count { it.abilityId == CardAbilityId.PONTE_DE_GEADA })
    }
}

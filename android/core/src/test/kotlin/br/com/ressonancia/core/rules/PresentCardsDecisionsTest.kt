package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.6.0 Etapa 2 (cartas do Presente, J.2): prévia = resolução para Bigorna, Runa e Ponte de Geada em cada rank, as decisões B do
 * prompt e o caso-limite Runa Bronze + Impacto do Alvorecer Ouro. Todos os números são lidos do catálogo (nada fixo no teste).
 */
class PresentCardsDecisionsTest {

    private val config = RulesetCatalogue.rulesetJ2
    private fun spec(a: CardAbilityId, r: CardRank) = RulesetCatalogue.cardDefinition(a, config).spec(r)
    private fun type(a: CardAbilityId) = RulesetCatalogue.cardDefinition(a, config).cardType

    private var nextId = 0
    private fun stack(owner: HeroId, a: CardAbilityId, rank: CardRank): HandStack {
        val card = PhysicalCard("${owner.name.lowercase()}_t${nextId++}", owner, a, type(a))
        return HandStack(a, type(a), rank, listOf(card))
    }

    /** One fight of J.2 with the given hands (draw/discard empty), enemies with Guarda [enemyGuard] and the initiative of Ilsa. */
    private fun fight(
        rhenHand: List<HandStack> = emptyList(),
        ilsaHand: List<HandStack> = emptyList(),
        enemies: List<EnemyKind> = listOf(EnemyKind.SENTINELA_LASCA),
        enemyGuard: Int = 0,
        bridgeBonus: Int = 0
    ): CombatState {
        val base = GameEngine.setupCombat(
            combatId = "presente", attemptId = "a1", seed = 11L, enemiesToSpawn = enemies,
            bridgeBonusDamageFixed = bridgeBonus, config = config
        )
        return base.copy(
            initiative = HeroId.ILSA,
            rhen = base.rhen.copy(hand = rhenHand, drawPile = emptyList(), discardPile = emptyList()),
            ilsa = base.ilsa.copy(hand = ilsaHand, drawPile = emptyList(), discardPile = emptyList()),
            enemies = base.enemies.map { it.copy(guard = enemyGuard, resistanceUntilEndOfTurn = 0, hasShatter = false, scorchStacks = 0) }
        )
    }

    private fun play(s: HandStack, target: ActionTarget) = PlannedAction(ActionVerb.PLAY, s.primaryPhysicalId, target)

    private fun resolve(state: CombatState, rhen: List<PlannedAction> = emptyList(), ilsa: List<PlannedAction> = emptyList()) =
        GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN, paidActions = rhen), HeroTurnPlan(HeroId.ILSA, paidActions = ilsa),
            "res_${nextId++}", config = config)

    // ------------------------------------------------------------------ prévia = resolução

    /** The damage the assistance (and the plan preview) predicts for the chosen enemy is the damage the engine applies. */
    @Test
    fun previewEqualsResolutionForEveryRankOfThePresentCards() {
        val cases = listOf(
            HeroId.ILSA to CardAbilityId.RUNA_DA_FISSURA,
            HeroId.RHEN to CardAbilityId.PONTE_DE_GEADA,
            HeroId.ILSA to CardAbilityId.PONTE_DE_GEADA,
            HeroId.RHEN to CardAbilityId.BIGORNA_FIRME
        )
        var compared = 0
        for ((actor, ability) in cases) for (rank in CardRank.entries) for (guard in listOf(0, 6)) for (bonus in listOf(0, config.campfirePrepareBridgeBonusFixed)) {
            val s = stack(actor, ability, rank)
            val state = if (actor == HeroId.RHEN) fight(rhenHand = listOf(s), enemyGuard = guard, bridgeBonus = bonus)
                else fight(ilsaHand = listOf(s), enemyGuard = guard, bridgeBonus = bonus)
            val enemy = state.enemies.first()
            val where = "$actor ${ability.code} $rank guarda=$guard ponte+$bonus"
            val evaluation = PlanAssistanceRules.evaluateCardOptions(state, actor, HeroTurnPlan(actor), s, config)
            assertTrue("$where: ${evaluation.playInvalidReasonPt}", evaluation.canPlay)
            val predicted = evaluation.enemyTargetPreviews.single { it.enemyId == enemy.instanceId }
            val hit = GameEngine.previewCardHitAgainstEnemy(state, actor, s, enemy, config)

            val action = play(s, ActionTarget.EnemyTarget(enemy.instanceId))
            val planPreview = GameEngine.preview(state, HeroTurnPlan(actor, paidActions = listOf(action)), config)
            val result = if (actor == HeroId.RHEN) resolve(state, rhen = listOf(action)) else resolve(state, ilsa = listOf(action))
            val dealt = result.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()
            if (spec(ability, rank).baseDamage == 0) {
                assertNull("$where: sem golpe previsto", hit)
                assertEquals(where, 0, predicted.predictedReceivedDamage)
                assertTrue("$where: sem dano aplicado: $dealt", dealt.isEmpty())
                // A carta sem dano mostra o próprio texto (nunca "Causa 0").
                assertEquals(where, spec(ability, rank).effectTextPt, evaluation.playConsequencePt)
            } else {
                val applied = dealt.first()
                assertEquals(where, enemy.instanceId, applied.targetEnemyId)
                assertEquals("$where: prévia × resolução", applied.receivedDamage, predicted.predictedReceivedDamage)
                assertEquals(where, applied.receivedDamage, hit!!.receivedDamage)
                assertEquals(where, applied.hpLost, predicted.predictedHpLost)
                assertEquals(where, applied.absorbedByGuard, predicted.predictedGuardAbsorbed)
                assertTrue("$where: ${evaluation.playConsequencePt}", evaluation.playConsequencePt.startsWith("Causa ${applied.receivedDamage} "))
                assertTrue("$where: resumo da prévia do plano", planPreview.actionPreviews.isNotEmpty())
            }
            compared++
        }
        assertEquals(4 * 3 * 2 * 2, compared)
    }

    // ------------------------------------------------------------------ decisões B

    @Test
    fun eloAndRunaInTheSameTurnAreRefusedBothWays() {
        val elo = stack(HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, CardRank.BRONZE)
        val runa = stack(HeroId.ILSA, CardAbilityId.RUNA_DA_FISSURA, CardRank.BRONZE)
        val rhenAttack = stack(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardRank.BRONZE)
        val state = fight(rhenHand = listOf(rhenAttack), ilsaHand = listOf(elo, runa))
        val enemy = ActionTarget.EnemyTarget(state.enemies.first().instanceId)
        val playElo = play(elo, ActionTarget.HeroTarget(HeroId.RHEN))
        val playRuna = play(runa, enemy)

        // Validation, Elo first: the Runa names the shared limit.
        val runaAfterElo = GameEngine.validatePlannedAction(state, HeroId.ILSA, HeroTurnPlan(HeroId.ILSA, paidActions = listOf(playElo)), 1, playRuna, config)
        assertFalse(runaAfterElo.isValid)
        assertEquals(ActionFailureReason.INSPIRATION_LIMIT_EXCEEDED, runaAfterElo.failureReason)
        assertEquals("Limite de 1 Inspiração por turno já atingido no plano.", runaAfterElo.messagePt)
        // Validation, Runa first: the Elo keeps its historical text.
        val eloAfterRuna = GameEngine.validatePlannedAction(state, HeroId.ILSA, HeroTurnPlan(HeroId.ILSA, paidActions = listOf(playRuna)), 1, playElo, config)
        assertFalse(eloAfterRuna.isValid)
        assertEquals(ActionFailureReason.ELO_LIMIT_EXCEEDED, eloAfterRuna.failureReason)
        assertEquals(ActionFailureReason.ELO_LIMIT_EXCEEDED.explanationPt, eloAfterRuna.messagePt)

        // Assistance texts.
        val runaEval = PlanAssistanceRules.evaluateCardOptions(state, HeroId.ILSA, HeroTurnPlan(HeroId.ILSA, paidActions = listOf(playElo)), runa, config)
        assertEquals("Limite de 1 Inspiração por turno já atingido no plano.", runaEval.playInvalidReasonPt)
        val eloEval = PlanAssistanceRules.evaluateCardOptions(state, HeroId.ILSA, HeroTurnPlan(HeroId.ILSA, paidActions = listOf(playRuna)), elo, config)
        assertEquals("Limite de 1 Elo de Inspiração por turno já atingido no plano.", eloEval.playInvalidReasonPt)

        // Resolution (a plan that skipped validation): the second Inspiration fails, the first one resolves.
        for ((first, second, reason) in listOf(
            Triple(playElo, playRuna, ActionFailureReason.INSPIRATION_LIMIT_EXCEEDED),
            Triple(playRuna, playElo, ActionFailureReason.ELO_LIMIT_EXCEEDED)
        )) {
            val result = resolve(state, ilsa = listOf(first, second))
            val executed = result.events.filterIsInstance<CombatDomainEvent.ActionExecuted>().filter { it.heroId == HeroId.ILSA }
            assertEquals(listOf(first.originPhysicalCardId), executed.map { it.originPhysicalCardId })
            val failed = result.events.filterIsInstance<CombatDomainEvent.ActionFailed>().single()
            assertEquals(second.originPhysicalCardId, failed.originPhysicalCardId)
            assertEquals(reason, failed.reason)
        }
    }

    @Test
    fun runaGoldWithRhenFallenDealsDamageAndShattersButSkipsThePlusFour() {
        val runa = stack(HeroId.ILSA, CardAbilityId.RUNA_DA_FISSURA, CardRank.GOLD)
        val gold = spec(CardAbilityId.RUNA_DA_FISSURA, CardRank.GOLD)
        assertTrue(gold.rhenNextAttackBonusFixed > 0 && gold.baseDamage > 0 && gold.appliesShatter)
        val state = fight(ilsaHand = listOf(runa)).let { it.copy(rhen = it.rhen.copy(hp = 0)) }
        assertTrue(state.rhen.isFallen)
        val enemyId = state.enemies.first().instanceId
        val action = play(runa, ActionTarget.EnemyTarget(enemyId))
        assertTrue(GameEngine.validatePlannedAction(state, HeroId.ILSA, HeroTurnPlan(HeroId.ILSA), 0, action, config).isValid)

        val result = resolve(state, ilsa = listOf(action))
        assertTrue(result.events.none { it is CombatDomainEvent.ActionFailed })
        assertEquals(gold.baseDamage, result.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single().receivedDamage)
        assertTrue(result.nextState.enemies.single { it.instanceId == enemyId }.hasShatter)
        // The bonus lives until the end of the turn: read it right after the action (same engine path, own copy of the state).
        val afterAction = GameEngine.simulateOwnActionForBot(state, HeroId.ILSA, "1", action, config)
        assertEquals("Rhen Caído não recebe o +${gold.rhenNextAttackBonusFixed}", 0, afterAction.rhen.nextAttackBonusFixed)
        assertTrue(afterAction.eloResolvedThisTurn)
        // Standing Rhen does get it (control).
        val standing = GameEngine.simulateOwnActionForBot(fight(ilsaHand = listOf(runa)), HeroId.ILSA, "1", action, config)
        assertEquals(gold.rhenNextAttackBonusFixed, standing.rhen.nextAttackBonusFixed)
    }

    @Test
    fun ponteDeGeadaTakesThePreparedBridgeBonusLikeAnyPonte() {
        val bonus = config.campfirePrepareBridgeBonusFixed
        assertTrue(bonus > 0)
        for (ability in listOf(CardAbilityId.PONTE_DE_GEADA, CardAbilityId.PONTE_FLAMEJANTE)) for (rank in CardRank.entries) {
            val s = stack(HeroId.RHEN, ability, rank)
            val target = { st: CombatState -> ActionTarget.EnemyTarget(st.enemies.first().instanceId) }
            val plain = fight(rhenHand = listOf(s), enemies = listOf(EnemyKind.KAEL))
            val prepared = fight(rhenHand = listOf(s), enemies = listOf(EnemyKind.KAEL), bridgeBonus = bonus)
            val without = resolve(plain, rhen = listOf(play(s, target(plain)))).events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().first()
            val with = resolve(prepared, rhen = listOf(play(s, target(prepared)))).events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().first()
            assertEquals("${ability.code} $rank", spec(ability, rank).baseDamage, without.rawDamage)
            assertEquals("${ability.code} $rank: Ponte preparada", spec(ability, rank).baseDamage + bonus, with.rawDamage)
        }
    }

    @Test
    fun ilsaFreezeWithPonteDeGeadaGoldArmsGeloEBrasa() {
        val mods = JourneyBalance.modifiersFor(level = 1, perks = listOf(JourneyPerkId.DUPLA_GELO_E_BRASA), rhenMaxHp = config.rhenMaxHp, ilsaMaxHp = config.ilsaMaxHp)
        assertTrue(mods.freezeFollowupPct > 0)
        assertTrue(spec(CardAbilityId.PONTE_DE_GEADA, CardRank.GOLD).appliesFreeze)
        for (actor in HeroId.entries) {
            val s = stack(actor, CardAbilityId.PONTE_DE_GEADA, CardRank.GOLD)
            val state = (if (actor == HeroId.ILSA) fight(ilsaHand = listOf(s), enemies = listOf(EnemyKind.KAEL)) else fight(rhenHand = listOf(s), enemies = listOf(EnemyKind.KAEL)))
                .copy(modifiers = mods)
            val enemyId = state.enemies.first().instanceId
            val action = play(s, ActionTarget.EnemyTarget(enemyId))
            val result = if (actor == HeroId.ILSA) resolve(state, ilsa = listOf(action)) else resolve(state, rhen = listOf(action))
            assertTrue("$actor: Congelar", result.events.filterIsInstance<CombatDomainEvent.StatusAppliedToEnemy>().any { it.statusNamePt == "Congelar" })
            // Like any Congelar: armed only when Ilsa froze (the blessing is "Ilsa congela, Rhen aproveita").
            val armed = result.nextState.enemies.single { it.instanceId == enemyId }.followupArmed
            assertEquals("$actor arma Gelo e Brasa?", actor == HeroId.ILSA, armed)
        }
    }

    @Test
    fun runaBronzeTargetsAnEnemy() {
        val runa = stack(HeroId.ILSA, CardAbilityId.RUNA_DA_FISSURA, CardRank.BRONZE)
        val state = fight(ilsaHand = listOf(runa), enemies = listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO))
        val evaluation = PlanAssistanceRules.evaluateCardOptions(state, HeroId.ILSA, HeroTurnPlan(HeroId.ILSA), runa, config)
        assertTrue(evaluation.canPlay)
        assertEquals("um alvo inimigo por inimigo vivo", state.enemies.map { it.instanceId }, evaluation.enemyTargetPreviews.map { it.enemyId })
        assertTrue("não é carta com alvo de herói", evaluation.allyTargetHeroIds.isEmpty())
        assertFalse(evaluation.playConsequencePt.contains("Causa 0"))
        // The chosen (second) enemy gets the Estilhaçar, the other one does not.
        val second = state.enemies[1].instanceId
        val result = resolve(state, ilsa = listOf(play(runa, ActionTarget.EnemyTarget(second))))
        assertEquals(listOf(false, true), result.nextState.enemies.map { it.hasShatter })
        assertTrue(result.events.none { it is CombatDomainEvent.DamageDealtToEnemy })
    }

    // ------------------------------------------------------------------ caso-limite

    /** Runa Bronze (Estilhaçar) then Impacto do Alvorecer Ouro on the same enemy: the real damage is base × (100 + Estilhaçar%) / 100. */
    @Test
    fun runaBronzeThenImpactoGoldUsesCatalogueNumbers() {
        val runa = stack(HeroId.ILSA, CardAbilityId.RUNA_DA_FISSURA, CardRank.BRONZE)
        val impacto = stack(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardRank.GOLD)
        val base = spec(CardAbilityId.IMPACTO_ALVORECER, CardRank.GOLD).baseDamage
        val expected = base * (100 + config.shatterBonusPct) / 100
        val state = fight(rhenHand = listOf(impacto), ilsaHand = listOf(runa), enemies = listOf(EnemyKind.KAEL))
        val enemy = state.enemies.single()
        assertTrue("o golpe não pode matar o alvo: ${enemy.hp} ≤ $expected", enemy.hp > expected)
        val target = ActionTarget.EnemyTarget(enemy.instanceId)
        // Ilsa holds the initiative: her slot 1 (Runa) resolves before Rhen's slot 1 (Impacto).
        val result = resolve(state, rhen = listOf(play(impacto, target)), ilsa = listOf(play(runa, target)))
        val hit = result.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single()
        assertEquals(HeroId.RHEN, hit.sourceHeroId)
        assertEquals(expected, hit.receivedDamage)
        assertEquals("Vida perdida de verdade", expected, hit.hpLost)
        assertEquals(enemy.hp - expected, hit.remainingHp)
        assertFalse("o Ataque consumiu o Estilhaçar", result.nextState.enemies.single().hasShatter)
    }
}

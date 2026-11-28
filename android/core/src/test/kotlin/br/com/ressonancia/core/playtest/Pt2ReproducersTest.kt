package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.ReferenceScenarios
import br.com.ressonancia.core.rules.DamageAndEffectsRules
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlanAssistanceRules
import br.com.ressonancia.core.rules.TurnPlaybackBuilder
import org.junit.Assert.*
import org.junit.Test

/**
 * PT2/PT3/PT1 reproducers kept as regressions (they failed before the playtest fixes of 26/10/2026).
 */
class Pt2ReproducersTest {
    private val pass = PlannedAction.pass()
    private fun card(owner: HeroId, ability: CardAbilityId, n: Int) =
        PhysicalCard("${owner.name.lowercase()}_${ability.code}_$n", owner, ability, RulesetCatalogue.cardDefinition(ability, RulesetCatalogue.defaultRuleset).cardType)
    private fun stack(c: PhysicalCard, rank: CardRank = CardRank.BRONZE) = HandStack(c.abilityId, c.cardType, rank, listOf(c))
    private fun wolfCombat(): CombatState = GameEngine.setupCombat("pt2", "a1", 7L, listOf(EnemyKind.ECO_LOBO))
    private fun passPlan(h: HeroId) = HeroTurnPlan(h, isConfirmed = true)
    private fun ultimates(kael: String) = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.ULTIMATE, null, ActionTarget.EnemyTarget(kael)), pass, pass)) to
        HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.ULTIMATE, null, ActionTarget.EnemyTarget(kael)), pass, pass))

    // PT2-1 — Ressonância: a reprodução mostrava a Vida perdida duas vezes.
    @Test fun pt2_1_resonancePlaybackShowsHpLossOnce() {
        val s = ReferenceScenarios.createDoubleResonanceReadyScenario()
        val (rhen, ilsa) = ultimates(s.enemies.single().instanceId)
        val res = GameEngine.resolveTurn(s, rhen, ilsa)
        val hit = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single { it.isResonance }
        val shown = TurnPlaybackBuilder.buildCauseAndEffectTimeline(res.events, RulesetCatalogue.defaultRuleset).filter {
            it.confirmedEvent is CombatDomainEvent.DoubleResonanceTriggered ||
                (it.confirmedEvent as? CombatDomainEvent.DamageDealtToEnemy)?.isResonance == true
        }.sumOf { it.damageToHp }
        assertEquals("Vida mostrada na reprodução da Ressonância", hit.hpLost, shown)
        assertEquals(hit.hpLost + hit.absorbedByGuard, res.contributionSummary.resonanceDamage)
    }

    // PT2-1b — Ressonância que derruba Kael: números reais e sem 'Atordoar' não aplicado.
    @Test fun pt2_1b_resonanceKillingBlowSummaryUsesRealNumbers() {
        val base = ReferenceScenarios.createDoubleResonanceReadyScenario()
        val s = base.copy(enemies = listOf(base.enemies.single().copy(hp = 100)))
        val (rhen, ilsa) = ultimates(s.enemies.single().instanceId)
        val res = GameEngine.resolveTurn(s, rhen, ilsa)
        val hit = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single { it.isResonance }
        val trig = res.events.filterIsInstance<CombatDomainEvent.DoubleResonanceTriggered>().single()
        assertEquals(CombatPhase.VICTORY, res.nextState.phase)
        assertTrue("o golpe teve excesso", hit.overkillDamage > 0)
        assertFalse(trig.stunned)
        assertEquals("resonanceDamage do resumo de contribuição", hit.hpLost + hit.absorbedByGuard, res.contributionSummary.resonanceDamage)
        assertTrue("manchete não deve afirmar Atordoar não aplicado: ${res.headlineSummariesPt}",
            res.headlineSummariesPt.none { it.contains("cancelada por Atordoar") })
        assertFalse(res.contributionSummary.agencyHeadlinePt.contains("Atordoar"))
        val step = res.causeAndEffectSteps.single { it.confirmedEvent is CombatDomainEvent.DoubleResonanceTriggered }
        assertFalse(step.effectSummaryPt.contains("Atordoar"))
        assertFalse(step.cancelledIntention)
    }

    // PT2-2 — Número no botão de alvo == prévia do plano == resolução (Brasa ganha no M).
    @Test fun pt2_2_targetButtonDamageEqualsPlanPreviewAndResolution() {
        val s0 = wolfCombat()
        val p1 = card(HeroId.RHEN, CardAbilityId.POSTURA_LEAO, 1)
        val inv = card(HeroId.RHEN, CardAbilityId.INVESTIDA_RUBRA, 1)
        val p2 = card(HeroId.RHEN, CardAbilityId.POSTURA_LEAO, 2)
        val imp = card(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, 1)
        val s = s0.copy(rhen = s0.rhen.copy(hand = listOf(stack(p1), stack(inv), stack(p2), stack(imp)), careerSparksGained = 1))
        val wolf = s.enemies.single().instanceId
        val plan = HeroTurnPlan(HeroId.RHEN, freeMove = PlannedAction(ActionVerb.FREE_MOVE, p2.id, ActionTarget.MoveDestination(MoveTarget.AfterAnchor(p1.id))))
        val impStack = GameEngine.preview(s, plan).simulatedHandAfterPlan.single { it.containsPhysicalId(imp.id) }
        val shown = PlanAssistanceRules.evaluateCardOptions(s, HeroId.RHEN, plan, impStack).enemyTargetPreviews.single { it.enemyId == wolf }.predictedReceivedDamage
        val full = plan.copy(paidActions = listOf(PlannedAction(ActionVerb.PLAY, imp.id, ActionTarget.EnemyTarget(wolf)), pass, pass))
        val planPreview = GameEngine.preview(s, full).actionPreviews.single { it.slotLabel == "1" }.predictedDamage
        val dealt = GameEngine.resolveTurn(s, full, passPlan(HeroId.ILSA)).events
            .filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().first { it.sourceHeroId == HeroId.RHEN && !it.isReaction }.receivedDamage
        assertEquals("prévia do plano == resolução (invariante mantido)", planPreview, dealt)
        assertEquals("botão '🎯 Atacar' == resolução", dealt, shown)
    }

    // PT2-2 (substituição) — jogar a carta que tinha um movimento pago usa o rank antes daquele slot.
    @Test fun pt2_2b_replacingOwnPaidMoveUsesRankBeforeThatSlot() {
        val s0 = wolfCombat()
        val i1 = card(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, 1)
        val inv = card(HeroId.RHEN, CardAbilityId.INVESTIDA_RUBRA, 1)
        val i2 = card(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, 2)
        val s = s0.copy(rhen = s0.rhen.copy(hand = listOf(stack(i1), stack(inv), stack(i2))))
        val wolf = s.enemies.single().instanceId
        val plan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PAID_MOVE, i2.id, ActionTarget.MoveDestination(MoveTarget.ToStart)), pass, pass))
        val merged = GameEngine.preview(s, plan).simulatedHandAfterPlan.single { it.containsPhysicalId(i2.id) }
        assertEquals("o movimento pago funde em Prata", CardRank.SILVER, merged.rank)
        val eval = PlanAssistanceRules.evaluateCardOptions(s, HeroId.RHEN, plan, merged)
        assertEquals("a jogada substitui o slot do movimento", 0, eval.nextOpenPaidSlotIndex)
        assertEquals(CardRank.BRONZE, eval.rank)
        val replaced = plan.copy(paidActions = listOf(PlannedAction(ActionVerb.PLAY, i2.id, ActionTarget.EnemyTarget(wolf)), pass, pass))
        val previewed = GameEngine.preview(s, replaced).actionPreviews.single { it.slotLabel == "1" }
        assertEquals(CardRank.BRONZE, previewed.resolvedRank)
        assertEquals(previewed.predictedDamage, eval.enemyTargetPreviews.single().predictedReceivedDamage)
    }

    // PT2-3 — Selo de fusão do M sobre a mão do início do turno (o M resolve antes das ações pagas) + aviso.
    @Test fun pt2_3_freeMoveMergeBadgeMatchesResolutionWhenPaidActionsArePlanned() {
        val s0 = wolfCombat()
        val v1 = card(HeroId.ILSA, CardAbilityId.VEU_ESPELHADO, 1)
        val x = card(HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, 1)
        val v2 = card(HeroId.ILSA, CardAbilityId.VEU_ESPELHADO, 2)
        val y = card(HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, 1)
        val s = s0.copy(ilsa = s0.ilsa.copy(hand = listOf(stack(v1), stack(x), stack(v2), stack(y))))
        val plan = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.PLAY, v1.id, ActionTarget.HeroTarget(HeroId.ILSA)), pass, pass))
        val v2Stack = GameEngine.preview(s, plan).simulatedHandAfterPlan.single { it.containsPhysicalId(v2.id) }
        val eval = PlanAssistanceRules.evaluateCardOptions(s, HeroId.ILSA, plan, v2Stack)
        assertTrue(eval.canFreeMove)
        val toStart = eval.moveDestinations.single { it.moveTarget == MoveTarget.ToStart }
        val full = plan.copy(freeMove = PlannedAction(ActionVerb.FREE_MOVE, v2.id, ActionTarget.MoveDestination(MoveTarget.ToStart)))
        val res = GameEngine.resolveTurn(s, passPlan(HeroId.RHEN), full)
        val m = res.events.filterIsInstance<CombatDomainEvent.ActionExecuted>().single { it.heroId == HeroId.ILSA && it.slotLabel == "M" }
        val slot1 = res.events.filterIsInstance<CombatDomainEvent.ActionExecuted>().single { it.heroId == HeroId.ILSA && it.slotLabel == "1" }
        assertEquals(CardRank.SILVER, slot1.resolvedRank)
        assertEquals("selo 'fusão' do destino == fusão na resolução", m.precedingHandMergesCount > 0, toStart.triggersMerge)
        assertNotNull("a oferta avisa que muda a ação 1", toStart.breaksOwnActionPt)
        assertTrue(toStart.breaksOwnActionPt!!.contains("ação 1"))
        val guidance = PlanAssistanceRules.findMergeOpportunitiesInHand(s, HeroId.ILSA, plan)
        assertTrue("oportunidade de fusão do M lida na mão inicial", guidance.any { it.canUseFreeMove && v2.id in listOfNotNull(it.originPhysicalCardId, it.anchorPhysicalCardId) })
    }

    // PT2-3 (pago) — destinos do movimento pago ao substituir o próprio movimento: mão antes do slot.
    @Test fun pt2_3b_paidMoveBadgeWhenReplacingOwnPaidMove() {
        val s0 = wolfCombat()
        val i1 = card(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, 1)
        val inv = card(HeroId.RHEN, CardAbilityId.INVESTIDA_RUBRA, 1)
        val i2 = card(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, 2)
        val s = s0.copy(rhen = s0.rhen.copy(hand = listOf(stack(i1), stack(inv), stack(i2)), hasSootCurrentTurn = true))
        val plan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PAID_MOVE, i2.id, ActionTarget.MoveDestination(MoveTarget.ToStart)), pass, pass))
        val merged = GameEngine.preview(s, plan).simulatedHandAfterPlan.single { it.containsPhysicalId(i2.id) }
        val eval = PlanAssistanceRules.evaluateCardOptions(s, HeroId.RHEN, plan, merged)
        assertFalse(eval.canFreeMove)
        assertTrue(eval.canPaidMove)
        val toStart = eval.paidMoveDestinations.single { it.moveTarget == MoveTarget.ToStart }
        assertTrue("substituir pelo mesmo movimento ainda funde", toStart.triggersMerge)
        assertEquals(eval.paidMoveDestinations, eval.moveDestinations)
    }

    // PT2-4 — Ponte não é oferecida nem aceita para parceiro Caído; plano antigo falha sem perder a carta.
    @Test fun pt2_4_bridgeIsNotOfferedTowardsFallenPartner() {
        val s0 = wolfCombat()
        val ponte = card(HeroId.RHEN, CardAbilityId.PONTE_FLAMEJANTE, 1)
        val s = s0.copy(rhen = s0.rhen.copy(hand = listOf(stack(ponte))), ilsa = s0.ilsa.copy(hp = 0))
        val plan = HeroTurnPlan(HeroId.RHEN)
        val eval = PlanAssistanceRules.evaluateCardOptions(s, HeroId.RHEN, plan, s.rhen.hand.single())
        assertFalse(eval.canSendBridge)
        assertTrue(eval.bridgeInvalidReasonPt!!.contains("Caído"))
        val action = PlannedAction(ActionVerb.BRIDGE, ponte.id, ActionTarget.HeroTarget(HeroId.ILSA))
        assertFalse(GameEngine.validatePlannedAction(s, HeroId.RHEN, plan, 0, action).isValid)
        val saved = plan.copy(paidActions = listOf(action, pass, pass))
        assertFalse(GameEngine.validatePlan(s, saved).isValid)
        // A plan confirmed in an older save still resolves: fails with cost, card stays with its owner.
        val res = GameEngine.resolveTurn(s, saved, passPlan(HeroId.ILSA))
        assertEquals(ActionFailureReason.PARTNER_FALLEN_BRIDGE, res.events.filterIsInstance<CombatDomainEvent.ActionFailed>().single().reason)
        assertTrue(res.nextState.rhen.hand.any { it.containsPhysicalId(ponte.id) })
        assertTrue(res.nextState.ilsa.hand.none { it.containsPhysicalId(ponte.id) })
    }

    // PT2-5 — validador recusa Elo com Rhen Caído.
    @Test fun pt2_5_validatorRejectsEloWhenRhenIsFallen() {
        val s0 = wolfCombat()
        val elo = card(HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, 1)
        val s = s0.copy(rhen = s0.rhen.copy(hp = 0), ilsa = s0.ilsa.copy(hand = listOf(stack(elo))),
            planRhen = HeroTurnPlan(HeroId.RHEN, isConfirmed = true))
        val action = PlannedAction(ActionVerb.PLAY, elo.id, ActionTarget.HeroTarget(HeroId.RHEN))
        val eval = PlanAssistanceRules.evaluateCardOptions(s, HeroId.ILSA, HeroTurnPlan(HeroId.ILSA), s.ilsa.hand.single())
        assertFalse(eval.canPlay)
        val res = GameEngine.resolveTurn(s, s.planRhen, HeroTurnPlan(HeroId.ILSA, paidActions = listOf(action, pass, pass)))
        assertEquals(ActionFailureReason.TARGET_HERO_FALLEN, res.events.filterIsInstance<CombatDomainEvent.ActionFailed>().single().reason)
        val v = GameEngine.validatePlannedAction(s, HeroId.ILSA, HeroTurnPlan(HeroId.ILSA), 0, action)
        assertFalse("validador deveria recusar", v.isValid)
        assertEquals(ActionFailureReason.TARGET_HERO_FALLEN, v.failureReason)
    }

    // PT2-6 — descarte obrigatório só do herói pendente e de carta da mão; recusa não grava o comando.
    @Test fun pt2_6_excessDiscardOnlyFromPendingHero() {
        val s0 = wolfCombat()
        val ab = listOf(CardAbilityId.PRISAO_CRISTAL, CardAbilityId.ELO_INSPIRACAO)
        val ilsaHand = (1..7).map { i ->
            val a = when (i) { 5, 7 -> CardAbilityId.VEU_ESPELHADO; 6 -> CardAbilityId.PONTE_FLAMEJANTE; else -> ab[i % 2] }
            stack(card(HeroId.ILSA, a, 10 + i))
        }
        val s = s0.copy(phase = CombatPhase.AWAITING_EXCESS_DISCARD, pendingExcessDiscardHero = HeroId.ILSA,
            ilsa = s0.ilsa.copy(hand = ilsaHand))
        val rhenCard = s.rhen.hand.first().primaryPhysicalId
        val res = GameEngine.resolveMandatoryExcessDiscard(s, HeroId.RHEN, rhenCard, "excess_wrong_hero")
        assertEquals("mão de Rhen (não pendente) não deve mudar", s.rhen.hand, res.nextState.rhen.hand)
        assertEquals(s, res.nextState)
        val missing = GameEngine.resolveMandatoryExcessDiscard(s, HeroId.ILSA, "nao_existe", "excess_missing")
        assertEquals(s, missing.nextState)
        assertFalse("excess_missing" in missing.nextState.confirmedCommandIds)
        val ok = GameEngine.resolveMandatoryExcessDiscard(s, HeroId.ILSA, ilsaHand.first().primaryPhysicalId, "excess_ok")
        assertEquals(6, ok.nextState.ilsa.hand.size)
    }

    // PT2-7 — Brasa vem do catálogo central.
    @Test fun pt2_7_brasaComesFromRulesetConfig() {
        val cfg = RulesetCatalogue.defaultRuleset.copy(rhenBrasaPctPerSpark = 10, rhenBrasaMaxPct = 60)
        val s0 = wolfCombat()
        val s = s0.copy(rhen = s0.rhen.copy(careerSparksGained = 2))
        val hit = DamageAndEffectsRules.computeHeroHitAgainstEnemy(s, HeroId.RHEN, s.enemies.single(), 10,
            isAttackCard = true, isBridgeCard = false, removesGuardBeforeHit = false, config = cfg)
        assertEquals("10 × (1 + 2×10%)", 12, hit.rawDamage)
        assertEquals(10, s.rhen.brasaBonusPct(RulesetCatalogue.defaultRuleset))
    }

    // PT2-7b — textos da Fogueira seguem a Vida máxima e o catálogo.
    @Test fun pt2_7b_campfireTextFollowsAdventureMaxHp() {
        val cfg = RulesetCatalogue.defaultRuleset.copy(rhenMaxHp = 90, campfirePrepareHealAmount = 10, campfirePrepareBridgeBonusFixed = 6)
        val adv = AdventureEngine.createNewAdventure("a", "s", 1L, GameMode.LOCAL_DUO, config = cfg).copy(currentNode = AdventureNodeId.FOGUEIRA)
        val opts = AdventureEngine.currentValidatedScene(adv, cfg).options
        val rest = opts.first { it.optionId == "opt_fogueira_descansar" }.mechanicalConsequencePt
        val bridge = opts.first { it.optionId == "opt_fogueira_ponte" }.mechanicalConsequencePt
        assertTrue(rest, rest.contains("Rhen 90/90"))
        assertTrue(bridge, bridge.contains("+10 de Vida") && bridge.contains("+6 de dano fixo"))
        val rested = AdventureEngine.commitChoice(adv, "opt_fogueira_descansar", "c1", config = cfg)
        assertTrue(rested.resumeSummaryTextPt, rested.resumeSummaryTextPt.contains("Vida 90/60"))
        val prepared = AdventureEngine.commitChoice(adv, "opt_fogueira_ponte", "c2", config = cfg)
        assertTrue(prepared.resumeSummaryTextPt, prepared.resumeSummaryTextPt.contains("+6 em Ponte"))
    }
}

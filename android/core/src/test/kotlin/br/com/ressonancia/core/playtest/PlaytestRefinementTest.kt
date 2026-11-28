package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.EnemyRules
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlanAssistanceRules
import br.com.ressonancia.core.rules.TurnPlaybackBuilder
import org.junit.Assert.*
import org.junit.Test

/** PT1-9/PT1-10, PT3-4/PT3-7/PT3-10/PT3-11 and PT2-8 regressions. */
class PlaytestRefinementTest {
    private val pass = PlannedAction.pass()
    private fun card(owner: HeroId, ability: CardAbilityId, n: Int) =
        PhysicalCard("${owner.name.lowercase()}_${ability.code}_$n", owner, ability, RulesetCatalogue.cardDefinition(ability, RulesetCatalogue.defaultRuleset).cardType)
    private fun stack(rank: CardRank, vararg c: PhysicalCard) = HandStack(c.first().abilityId, c.first().cardType, rank, c.toList())
    private fun b(c: PhysicalCard) = stack(CardRank.BRONZE, c)
    private fun wolfCombat(): CombatState = GameEngine.setupCombat("rf", "a1", 7L, listOf(EnemyKind.ECO_LOBO))
    private fun kaelCombat(): CombatState = GameEngine.setupCombat("rf", "a1", 11L, listOf(EnemyKind.KAEL))

    // PT1-9 / PT2-5 — validação pública do plano inteiro (mesma regra que a assistência usa).
    @Test fun validatePlanRejectsWhatTheAssistanceMarksUnavailable() {
        val s0 = wolfCombat()
        val wolf = s0.enemies.single().instanceId
        val imp = card(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, 1)
        val post = card(HeroId.RHEN, CardAbilityId.POSTURA_LEAO, 1)
        val s = s0.copy(rhen = s0.rhen.copy(hand = listOf(b(imp), b(post))))
        val play = PlannedAction(ActionVerb.PLAY, imp.id, ActionTarget.EnemyTarget(wolf))
        val moveAfter = PlannedAction(ActionVerb.PAID_MOVE, imp.id, ActionTarget.MoveDestination(MoveTarget.ToStart))
        // Paid move of a card that already left the hand in an earlier slot.
        val bad = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(play, moveAfter, pass))
        val v = GameEngine.validatePlan(s, bad)
        assertFalse(v.isValid)
        assertEquals(ActionFailureReason.ORIGIN_ALREADY_SCHEDULED, v.failureReason)
        assertTrue(v.messagePt!!.startsWith("Ação 2"))
        // Same card played twice.
        assertFalse(GameEngine.validatePlan(s, HeroTurnPlan(HeroId.RHEN, paidActions = listOf(play, play, pass))).isValid)
        // M then play the same card is legal (M resolves first).
        val mThenPlay = HeroTurnPlan(HeroId.RHEN, freeMove = PlannedAction(ActionVerb.FREE_MOVE, imp.id, ActionTarget.MoveDestination(MoveTarget.AfterAnchor(post.id))),
            paidActions = listOf(play, pass, pass))
        assertTrue(GameEngine.validatePlan(s, mThenPlay).isValid)
        // Dead/unknown enemy target, repeated ping.
        assertFalse(GameEngine.validatePlan(s, HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, imp.id, ActionTarget.EnemyTarget("x")), pass, pass))).isValid)
        assertFalse(GameEngine.validatePlan(s, HeroTurnPlan(HeroId.RHEN, pings = listOf(PingType.ATTACK, PingType.ATTACK))).isValid)
        assertTrue(GameEngine.validatePlan(s, HeroTurnPlan(HeroId.RHEN)).isValid)
    }

    @Test fun validatorRejectsEloSilverWithoutEligibleTargetAndVeilOnFallenHero() {
        val s0 = wolfCombat()
        val e1 = card(HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, 1)
        val e2 = card(HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, 2)
        val veil = card(HeroId.ILSA, CardAbilityId.VEU_ESPELHADO, 1)
        val rImp = card(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, 1)
        val rImp2 = card(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, 2)
        val s = s0.copy(
            ilsa = s0.ilsa.copy(hand = listOf(stack(CardRank.SILVER, e1, e2), b(veil))),
            rhen = s0.rhen.copy(hand = listOf(stack(CardRank.SILVER, rImp, rImp2)))
        )
        val plan = HeroTurnPlan(HeroId.ILSA)
        val noTarget = PlannedAction(ActionVerb.PLAY, e1.id, ActionTarget.PromotionTargets(emptyList()))
        val silverTarget = PlannedAction(ActionVerb.PLAY, e1.id, ActionTarget.PromotionTargets(listOf(rImp.id)))
        assertFalse(GameEngine.validatePlannedAction(s, HeroId.ILSA, plan, 0, noTarget).isValid)
        assertFalse("Elo Prata só promove Bronze", GameEngine.validatePlannedAction(s, HeroId.ILSA, plan, 0, silverTarget).isValid)
        assertFalse(PlanAssistanceRules.evaluateCardOptions(s, HeroId.ILSA, plan, s.ilsa.hand.first()).canPlay)
        val fallenRhen = s.copy(rhen = s.rhen.copy(hp = 0))
        val veilOnRhen = PlannedAction(ActionVerb.PLAY, veil.id, ActionTarget.HeroTarget(HeroId.RHEN))
        assertFalse(GameEngine.validatePlannedAction(fallenRhen, HeroId.ILSA, plan, 0, veilOnRhen).isValid)
        assertTrue(GameEngine.validatePlannedAction(s, HeroId.ILSA, plan, 0, veilOnRhen).isValid)
    }

    // Política única: um slot legal quando escolhido continua aceito se só falhar por consequência de ações
    // próprias (aqui o M funde o Elo Bronze já planejado); a oferta do M avisa e a resolução falha com custo.
    @Test fun ownPlanConsequenceIsWarnedButNotRejected() {
        val s0 = wolfCombat()
        val e1 = card(HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, 1)
        val x = card(HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, 1)
        val e2 = card(HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, 2)
        val r1 = card(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, 1)
        val s = s0.copy(ilsa = s0.ilsa.copy(hand = listOf(b(e1), b(x), b(e2))), rhen = s0.rhen.copy(hand = listOf(b(r1))))
        val plan = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.PLAY, e1.id, ActionTarget.HeroTarget(HeroId.RHEN)), pass, pass))
        assertTrue(GameEngine.validatePlan(s, plan).isValid)
        val e2Stack = GameEngine.preview(s, plan).simulatedHandAfterPlan.single { it.containsPhysicalId(e2.id) }
        val offer = PlanAssistanceRules.evaluateCardOptions(s, HeroId.ILSA, plan, e2Stack).moveDestinations.single { it.moveTarget == MoveTarget.ToStart }
        assertTrue(offer.triggersMerge)
        assertNotNull("a oferta do M avisa que o Elo muda", offer.breaksOwnActionPt)
        val withMove = plan.copy(freeMove = PlannedAction(ActionVerb.FREE_MOVE, e2.id, ActionTarget.MoveDestination(MoveTarget.ToStart)))
        assertTrue("rascunho com a oferta continua aceito", GameEngine.validatePlan(s, withMove).isValid)
        val res = GameEngine.resolveTurn(s, HeroTurnPlan(HeroId.RHEN, isConfirmed = true), withMove)
        assertTrue(res.events.any { it is CombatDomainEvent.PromotionInvalid })
    }

    // PT3-10 — Atordoar do Rhen conta como controle no resumo de contribuição.
    @Test fun rhenStunCountsAsCancelledIntention() {
        val s0 = kaelCombat()
        val kael = s0.enemies.single()
        val ids = (1..3).map { card(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, it) }
        val s = s0.copy(rhen = s0.rhen.copy(hand = listOf(stack(CardRank.GOLD, *ids.toTypedArray()))),
            enemies = listOf(kael.copy(resistanceUntilEndOfTurn = 0)))
        val plan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, ids.first().id, ActionTarget.EnemyTarget(kael.instanceId)), pass, pass))
        val res = GameEngine.resolveTurn(s, plan, HeroTurnPlan(HeroId.ILSA, isConfirmed = true))
        assertTrue(res.events.any { it is CombatDomainEvent.StatusAppliedToEnemy && it.statusNamePt == "Atordoar" })
        assertEquals(1, res.contributionSummary.rhen.intentionsCancelled)
        assertEquals(0, res.contributionSummary.ilsa.intentionsCancelled)
        val synthetic = listOf(
            CombatDomainEvent.ActionExecuted(HeroId.ILSA, "1", ActionVerb.PLAY, "p", CardAbilityId.PRISAO_CRISTAL, CardRank.SILVER, "x"),
            CombatDomainEvent.StatusAppliedToEnemy("k", "Kael", "Congelar", "d")
        )
        assertEquals(1, TurnPlaybackBuilder.buildContributionSummary(synthetic).ilsa.intentionsCancelled)
    }

    // PT3-11 / PT2-7 — intenções de Kael vêm do catálogo, com os mesmos números de antes.
    @Test fun kaelIntentionNumbersComeFromTheCatalogueWithLegacyValues() {
        val c = RulesetCatalogue.rulesetT1
        assertEquals(listOf(18, 21, 8, 11, 12, 15, 7, 10, 15, 20, 4, 6, 9, 5, 8), listOf(
            c.kaelJudgmentPrimaryDamage, c.kaelJudgmentPrimaryDamagePhase2, c.kaelJudgmentSecondaryDamage, c.kaelJudgmentSecondaryDamagePhase2,
            c.kaelBladeDamage, c.kaelBladeDamagePhase2, c.kaelSweepDamage, c.kaelSweepDamagePhase2, c.kaelWallGuard, c.kaelWallGuardPhase2,
            c.kaelWallDamagePhase2, c.kaelColdEmberDamage, c.kaelColdEmberDamagePhase2, c.kaelDoubleChargeDamage, c.kaelDoubleChargeDamagePhase2))
        assertEquals(listOf(5, 30), listOf(c.rhenBrasaPctPerSpark, c.rhenBrasaMaxPct))
        val s = kaelCombat()
        val kael = s.enemies.single().copy(charge = 3)
        val bumped = c.copy(kaelJudgmentPrimaryDamage = 40)
        val (normal, _) = EnemyRules.revealNextIntention(kael, s.rhen, s.ilsa, s.initiative, 1, s.rng, c)
        val (custom, _) = EnemyRules.revealNextIntention(kael, s.rhen, s.ilsa, s.initiative, 1, s.rng, bumped)
        assertEquals(18, normal.currentIntention.damageComponents.first().basePlusFuriaDamage)
        assertEquals(40, custom.currentIntention.damageComponents.first().basePlusFuriaDamage)
    }

    // PT3-4 — aviso público: o alvo do Elo Prata pode se fundir antes (Rhen tem outra carta do mesmo tipo).
    @Test fun eloWarnsWhenTargetMayFuseFirst() {
        val s0 = wolfCombat()
        val e1 = card(HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, 1)
        val e2 = card(HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, 2)
        val r1 = card(HeroId.RHEN, CardAbilityId.POSTURA_LEAO, 1)
        val r2 = card(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, 1)
        val r3 = card(HeroId.RHEN, CardAbilityId.POSTURA_LEAO, 2)
        val r4 = card(HeroId.RHEN, CardAbilityId.PONTE_FLAMEJANTE, 1)
        val s = s0.copy(ilsa = s0.ilsa.copy(hand = listOf(stack(CardRank.SILVER, e1, e2))),
            rhen = s0.rhen.copy(hand = listOf(b(r1), b(r2), b(r3), b(r4))))
        val eval = PlanAssistanceRules.evaluateCardOptions(s, HeroId.ILSA, HeroTurnPlan(HeroId.ILSA), s.ilsa.hand.single())
        assertTrue(eval.canPlay)
        assertNotNull("Postura 1 tem par público do mesmo tipo", eval.promotionTargetPreviews.single { it.physicalCardId == r1.id }.fusionRiskPt)
        assertNull("Ponte sem outra Ponte não pode fundir", eval.promotionTargetPreviews.single { it.physicalCardId == r4.id }.fusionRiskPt)
        assertTrue(eval.warningsPt.any { it.startsWith("Elo:") })
        val plan = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.PLAY, e1.id, ActionTarget.PromotionTargets(listOf(r1.id))), pass, pass))
        assertTrue(GameEngine.preview(s, plan).actionPreviews.single { it.slotLabel == "1" }.warningsPt.any { it.contains("fundir antes do Elo") })
        val safe = plan.copy(paidActions = listOf(PlannedAction(ActionVerb.PLAY, e1.id, ActionTarget.PromotionTargets(listOf(r4.id))), pass, pass))
        assertTrue(GameEngine.preview(s, safe).actionPreviews.single { it.slotLabel == "1" }.warningsPt.isEmpty())
    }

    // PT2-8 / PT3-7 — ping Ponte do parceiro + própria Ponte na borda: aviso na oferta e na prévia.
    @Test fun partnerBridgePingWarnsAboutOwnEdgeBridge() {
        val s0 = wolfCombat()
        val wolf = s0.enemies.single().instanceId
        val ip = card(HeroId.ILSA, CardAbilityId.PONTE_FLAMEJANTE, 1)
        val ix = card(HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, 1)
        val rp = card(HeroId.RHEN, CardAbilityId.PONTE_FLAMEJANTE, 1)
        val base = s0.copy(initiative = HeroId.RHEN,
            ilsa = s0.ilsa.copy(hand = listOf(b(ip), b(ix))),
            rhen = s0.rhen.copy(hand = listOf(b(rp))))
        val pinged = base.copy(planRhen = HeroTurnPlan(HeroId.RHEN, pings = listOf(PingType.BRIDGE)))
        val ilsaPonte = pinged.ilsa.hand.first()
        val eval = PlanAssistanceRules.evaluateCardOptions(pinged, HeroId.ILSA, HeroTurnPlan(HeroId.ILSA), ilsaPonte)
        assertNotNull(eval.playWarningPt)
        assertTrue(eval.warningsPt.any { it.contains("sinalizou Ponte") })
        assertNull("sem ping não há aviso", PlanAssistanceRules.evaluateCardOptions(base, HeroId.ILSA, HeroTurnPlan(HeroId.ILSA), ilsaPonte).playWarningPt)
        val plan = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.PLAY, ip.id, ActionTarget.EnemyTarget(wolf)), pass, pass))
        assertTrue(GameEngine.preview(pinged, plan).actionPreviews.single { it.slotLabel == "1" }.warningsPt.any { it.contains("Em trânsito") })
        // The warned risk is real: the partner's Ponte lands first and the planned play fails.
        val rhenPlan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.BRIDGE, rp.id, ActionTarget.HeroTarget(HeroId.ILSA)), pass, pass))
        val res = GameEngine.resolveTurn(pinged, rhenPlan, plan)
        assertEquals(ActionFailureReason.ORIGIN_IN_TRANSIT, res.events.filterIsInstance<CombatDomainEvent.ActionFailed>().single().reason)
    }

    // PT1-10 — o voto do Portão não permanece durante Kael (fluxo remoto grava votos antes do commit).
    @Test fun gateVoteIsClearedWhenKaelStarts() {
        val adv = AdventureEngine.createNewAdventure("v", "s", 3L, GameMode.LOCAL_DUO).copy(currentNode = AdventureNodeId.PORTAO_DE_CINZAS)
        val voted = adv.copy(duoVoteState = adv.duoVoteState.copy(rhenVoteOptionId = "opt_iniciar_kael", ilsaVoteOptionId = "opt_iniciar_kael"))
        val next = AdventureEngine.commitChoice(voted, "opt_iniciar_kael", "gate", "opt_iniciar_kael", "opt_iniciar_kael")
        assertEquals(AdventureNodeId.COMBATE_KAEL, next.currentNode)
        assertNull(next.duoVoteState.rhenVoteOptionId)
        assertNull(next.duoVoteState.ilsaVoteOptionId)
        assertEquals(1, next.committedChoices.size)
        // Local single-option gate path is unchanged apart from the cleared vote.
        val local = AdventureEngine.submitDuoSceneVote(adv, adv.duoVoteState.currentVoter, "opt_iniciar_kael", "gate_local")
        assertEquals(AdventureNodeId.COMBATE_KAEL, local.currentNode)
        assertEquals(adv.duoVoteState, local.duoVoteState)
    }
}

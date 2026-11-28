package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.*
import org.junit.Assert.*
import org.junit.Test

class ContractRulesTest {

    private fun card(id: String, owner: HeroId, ability: CardAbilityId, type: CardType) =
        PhysicalCard(id = id, owner = owner, abilityId = ability, cardType = type)

    private fun stack(
        ability: CardAbilityId,
        type: CardType,
        rank: CardRank = CardRank.BRONZE,
        members: List<PhysicalCard>,
        inspired: Boolean = false,
        inTransit: Boolean = false
    ) = HandStack(
        abilityId = ability,
        cardType = type,
        rank = rank,
        members = members,
        inspired = inspired,
        inTransit = inTransit
    )

    @Test
    fun case01_drawMergesAndContinuesDrawingWithZeroSparks() {
        val base = GameEngine.setupCombat(
            combatId = "c1",
            attemptId = "a1",
            seed = 42L,
            enemiesToSpawn = listOf(EnemyKind.ECO_LOBO)
        )
        // Put 8 physical cards in Rhen's draw pile where the first two are CORTE_SOLAR (will merge into 1 position)
        val drawCards = listOf(
            card("r_cs_1", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK),
            card("r_cs_2", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK),
            card("r_pl_1", HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardType.POSTURE),
            card("r_ir_1", HeroId.RHEN, CardAbilityId.INVESTIDA_RUBRA, CardType.ATTACK),
            card("r_pf_1", HeroId.RHEN, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE),
            card("r_pl_2", HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardType.POSTURE),
            card("r_ir_2", HeroId.RHEN, CardAbilityId.INVESTIDA_RUBRA, CardType.ATTACK)
        )
        val stateBeforeDraw = base.updateHero(HeroId.RHEN) {
            it.copy(
                hand = emptyList(),
                drawPile = drawCards,
                discardPile = emptyList(),
                sparks = 0,
                careerSparksGained = 0
            )
        }
        val events = mutableListOf<CombatDomainEvent>()
        val afterDraw = HandAndMergeRules.drawToTargetPositions(stateBeforeDraw, HeroId.RHEN, events)
        val rhen = afterDraw.rhen

        // 7 cards drawn so that after 1 merge (2 cards -> 1 Silver stack) hand reaches 6 positions
        assertEquals(6, rhen.hand.size)
        assertEquals(CardRank.SILVER, rhen.hand.first().rank)
        assertEquals(listOf("r_cs_1", "r_cs_2"), rhen.hand.first().members.map { it.id })
        assertEquals(0, rhen.sparks)
        assertEquals(0, rhen.careerSparksGained)
        assertEquals(
            listOf(CombatDomainEvent.CardDrawn::class, CombatDomainEvent.HandMerged::class, CombatDomainEvent.CardDrawn::class),
            events.take(3).map { it::class }
        )
        val merge = events[1] as CombatDomainEvent.HandMerged
        assertEquals(listOf("r_cs_2"), merge.cardMotion!!.physicalCardIds)
        assertEquals(CardMotionEndpoint(CardMotionZone.HAND, HeroId.RHEN, handIndex = 1), merge.cardMotion!!.from)
        assertEquals(CardMotionEndpoint(CardMotionZone.HAND, HeroId.RHEN, handIndex = 0), merge.cardMotion!!.to)
        val secondDraw = events[2] as CombatDomainEvent.CardDrawn
        assertEquals(listOf("r_cs_2"), secondDraw.cardMotion!!.physicalCardIds)
        assertEquals(CardMotionEndpoint(CardMotionZone.DRAW_PILE, HeroId.RHEN), secondDraw.cardMotion!!.from)
        assertEquals(CardMotionEndpoint(CardMotionZone.HAND, HeroId.RHEN, handIndex = 1), secondDraw.cardMotion!!.to)
        val timeline = TurnPlaybackBuilder.buildCauseAndEffectTimeline(events, RulesetCatalogue.defaultRuleset)
        assertEquals(listOf(CardMovementAnimationKind.DRAW, CardMovementAnimationKind.DRAW, CardMovementAnimationKind.MERGE), timeline.take(3).map { it.cardMovementKind })
        assertEquals(secondDraw.cardMotion, timeline.first { it.physicalCardIds == listOf("r_cs_2") }.cardMotion)
    }

    @Test
    fun case02_exhaustedDrawAndDiscardStopsBelowSixWithoutDuplicates() {
        val base = GameEngine.setupCombat("c2", "a1", 42L, listOf(EnemyKind.ECO_LOBO))
        val onlyThreeCards = listOf(
            card("r_cs_1", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK),
            card("r_pl_1", HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardType.POSTURE),
            card("r_ir_1", HeroId.RHEN, CardAbilityId.INVESTIDA_RUBRA, CardType.ATTACK)
        )
        val stateBefore = base.updateHero(HeroId.RHEN) {
            it.copy(hand = emptyList(), drawPile = onlyThreeCards, discardPile = emptyList())
        }
        val events = mutableListOf<CombatDomainEvent>()
        val after = HandAndMergeRules.drawToTargetPositions(stateBefore, HeroId.RHEN, events)
        val allIds = after.rhen.hand.flatMap { it.members.map { m -> m.id } }

        assertEquals(3, after.rhen.hand.size)
        assertEquals(3, allIds.distinct().size)
    }

    @Test
    fun case03_singleMoveCascadeGrantsOnlyOneSpark() {
        val base = GameEngine.setupCombat("c3", "a1", 42L, listOf(EnemyKind.ECO_LOBO))
        // Hand setup where moving index 2 to index 0 causes TWO cascading merges:
        // [Postura Silver, Corte Bronze, Postura Bronze, Corte Bronze]
        // Moving Postura Bronze (idx 2) to after Postura Silver (idx 0):
        // -> Postura Silver + Postura Bronze merge into Postura Gold
        // -> Now Corte Bronze (was idx 1) and Corte Bronze (was idx 3) become adjacent and merge into Corte Silver!
        val hand = listOf(
            stack(
                CardAbilityId.POSTURA_LEAO, CardType.POSTURE, CardRank.SILVER,
                listOf(
                    card("r_pl_1", HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardType.POSTURE),
                    card("r_pl_2", HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardType.POSTURE)
                )
            ),
            stack(
                CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE,
                listOf(card("r_cs_1", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK))
            ),
            stack(
                CardAbilityId.POSTURA_LEAO, CardType.POSTURE, CardRank.BRONZE,
                listOf(card("r_pl_3", HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardType.POSTURE))
            ),
            stack(
                CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE,
                listOf(card("r_cs_2", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK))
            )
        )
        val state = base.updateHero(HeroId.RHEN) {
            it.copy(hand = hand, sparks = 0, sparksGainedThisTurn = 0, careerSparksGained = 0)
        }
        val rhenPlan = HeroTurnPlan(
            heroId = HeroId.RHEN,
            freeMove = PlannedAction(
                verb = ActionVerb.FREE_MOVE,
                originPhysicalCardId = "r_pl_3",
                target = ActionTarget.MoveDestination(MoveTarget.AfterAnchor("r_pl_1"))
            )
        )
        val preview = GameEngine.preview(state, rhenPlan)
        assertEquals(2, preview.simulatedHandAfterPlan.size)
        assertEquals(CardRank.GOLD, preview.simulatedHandAfterPlan[0].rank)
        assertEquals(CardRank.SILVER, preview.simulatedHandAfterPlan[1].rank)
        // Must grant only 1 Spark despite 2 merges in cascade
        assertEquals(1, preview.predictedSparksGainedOwnActions)
        val resolved = GameEngine.resolveTurn(state, rhenPlan, HeroTurnPlan(HeroId.ILSA), "c3_motion")
        val moveEvent = resolved.events.filterIsInstance<CombatDomainEvent.ActionExecuted>().first { it.verb == ActionVerb.FREE_MOVE }
        assertEquals(CardMotionEndpoint(CardMotionZone.HAND, HeroId.RHEN, handIndex = 2), moveEvent.cardMotion!!.from)
        assertEquals(CardMotionEndpoint(CardMotionZone.HAND, HeroId.RHEN, handIndex = 1), moveEvent.cardMotion!!.to)
        assertEquals(2, moveEvent.precedingHandMergesCount)
        assertTrue(resolved.events.indexOfFirst { it is CombatDomainEvent.HandMerged } < resolved.events.indexOf(moveEvent))
        val moveStep = resolved.causeAndEffectSteps.first { it.cardMotion == moveEvent.cardMotion }
        assertTrue(resolved.causeAndEffectSteps.filter { it.cardMovementKind == CardMovementAnimationKind.MERGE }.take(2).all { moveStep.stepIndex < it.stepIndex })
    }

    @Test
    fun case04_bridgeMergedPreservesPhysicalOwnersAndGrantsOneSparkEachAndBlocksInTransit() {
        val base = GameEngine.setupCombat("c4", "a1", 42L, listOf(EnemyKind.KAEL))
        val rhenBridge = card("rhen_ponte_1", HeroId.RHEN, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE)
        val ilsaBridge = card("ilsa_ponte_1", HeroId.ILSA, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE)

        val state = base
            .updateHero(HeroId.RHEN) {
                it.copy(
                    hand = listOf(stack(CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE, CardRank.BRONZE, listOf(rhenBridge))),
                    sparks = 0,
                    careerSparksGained = 0
                )
            }
            .updateHero(HeroId.ILSA) {
                it.copy(
                    hand = listOf(stack(CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE, CardRank.BRONZE, listOf(ilsaBridge))),
                    sparks = 0,
                    careerSparksGained = 0
                )
            }

        // Ilsa sends her Bridge to Rhen in Action 1; Rhen tries to play the merged Bridge in Action 1 (must fail due to Em trânsito!)
        val planIlsa = HeroTurnPlan(
            heroId = HeroId.ILSA,
            paidActions = listOf(
                PlannedAction(ActionVerb.BRIDGE, "ilsa_ponte_1", ActionTarget.HeroTarget(HeroId.RHEN)),
                PlannedAction.pass(),
                PlannedAction.pass()
            )
        )
        val planRhen = HeroTurnPlan(
            heroId = HeroId.RHEN,
            paidActions = listOf(
                PlannedAction(ActionVerb.PLAY, "rhen_ponte_1", ActionTarget.EnemyTarget("kael_1")),
                PlannedAction.pass(),
                PlannedAction.pass()
            )
        )

        val res = GameEngine.resolveTurn(state, planRhen, planIlsa, "res_c4")
        val bridgeEv = res.events.filterIsInstance<CombatDomainEvent.BridgeTransferred>().single()
        assertTrue(bridgeEv.mergedWithReceiverBridge)
        assertEquals(CardRank.SILVER, bridgeEv.resultingRank)
        assertEquals(listOf("ilsa_ponte_1", "rhen_ponte_1"), bridgeEv.memberIds)
        assertEquals(listOf("ilsa_ponte_1"), bridgeEv.cardMotion!!.physicalCardIds)
        assertEquals(CardMotionEndpoint(CardMotionZone.HAND, HeroId.ILSA, handIndex = 0), bridgeEv.cardMotion!!.from)
        assertEquals(CardMotionEndpoint(CardMotionZone.HAND, HeroId.RHEN, handIndex = 0), bridgeEv.cardMotion!!.to)
        assertEquals(bridgeEv.cardMotion, res.causeAndEffectSteps.first { it.cardMovementKind == CardMovementAnimationKind.BRIDGE_SEND }.cardMotion)
        val bridgeMergeIndex = res.events.indexOfFirst { it is CombatDomainEvent.HandMerged && it.heroId == HeroId.RHEN }
        val transferIndex = res.events.indexOf(bridgeEv)
        val bridgeActionIndex = res.events.indexOfFirst { it is CombatDomainEvent.ActionExecuted && it.verb == ActionVerb.BRIDGE }
        assertTrue(bridgeMergeIndex in 0 until transferIndex)
        assertTrue(transferIndex < bridgeActionIndex)
        val bridgeStep = res.causeAndEffectSteps.first { it.cardMotion == bridgeEv.cardMotion }
        val receiverMergeStep = res.causeAndEffectSteps.first { it.cardMovementKind == CardMovementAnimationKind.MERGE && it.actorHeroId == HeroId.RHEN }
        assertTrue(bridgeStep.stepIndex < receiverMergeStep.stepIndex)
        assertEquals(listOf("ilsa_ponte_1"), bridgeStep.physicalCardIds)
        assertTrue(bridgeStep.effectSummaryPt.contains("ilsa_ponte_1"))
        assertFalse(bridgeStep.effectSummaryPt.contains("rhen_ponte_1"))
        assertFalse(bridgeStep.effectSummaryPt.contains("Prata"))
        assertTrue(receiverMergeStep.effectSummaryPt.contains("rhen_ponte_1"))
        assertEquals(CardMovementAnimationKind.NONE, res.causeAndEffectSteps.first {
            it.actorHeroId == HeroId.ILSA && it.slotLabel == "1" && it.causeTitlePt.contains("Ponte Flamejante")
        }.cardMovementKind)

        // Both gained 1 Spark from the Bridge merge
        val sparkEvents = res.events.filterIsInstance<CombatDomainEvent.SparkGained>()
            .filter { it.sourcePt.contains("Ponte") }
        assertEquals(2, sparkEvents.size)

        // Rhen's attempt to play the merged stack failed with ORIGIN_IN_TRANSIT
        val failedEv = res.events.filterIsInstance<CombatDomainEvent.ActionFailed>().single()
        assertEquals(HeroId.RHEN, failedEv.heroId)
        assertEquals(ActionFailureReason.ORIGIN_IN_TRANSIT, failedEv.reason)
        assertTrue(failedEv.costSpent)

        // Verify physical card owners are preserved in the merged stack
        val mergedInHand = res.nextState.rhen.findStackByPhysicalId("rhen_ponte_1")!!
        val owners = mergedInHand.members.associate { it.id to it.owner }
        assertEquals(HeroId.ILSA, owners["ilsa_ponte_1"])
        assertEquals(HeroId.RHEN, owners["rhen_ponte_1"])

        // And when that mixed stack is discarded, each card returns to its original owner's discard pile
        val afterReturn = HandAndMergeRules.returnStackToOwnersDiscard(res.nextState, mergedInHand)
        assertTrue(afterReturn.ilsa.discardPile.any { it.id == "ilsa_ponte_1" && it.owner == HeroId.ILSA })
        assertTrue(afterReturn.rhen.discardPile.any { it.id == "rhen_ponte_1" && it.owner == HeroId.RHEN })
    }

    @Test
    fun case05_mergedOriginFollowsPhysicalIdAndSecondUseFailsWithCost() {
        val base = GameEngine.setupCombat("c5", "a1", 42L, listOf(EnemyKind.KAEL))
        val cs1 = card("r_cs_1", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val cs2 = card("r_cs_2", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val pl1 = card("r_pl_1", HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardType.POSTURE)

        // Hand: [cs1, pl1, cs2]. Free Move moves cs2 after cs1 -> merges into Silver [cs1, cs2].
        // Paid Action 1 plays cs2 (which is now absorbed into the Silver stack!) -> resolves as Silver Corte Solar!
        // Paid Action 2 tries to play cs1 -> fails with cost because the stack already left the hand!
        val state = base.updateHero(HeroId.RHEN) {
            it.copy(
                hand = listOf(
                    stack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE, listOf(cs1)),
                    stack(CardAbilityId.POSTURA_LEAO, CardType.POSTURE, CardRank.BRONZE, listOf(pl1)),
                    stack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE, listOf(cs2))
                )
            )
        }
        val planRhen = HeroTurnPlan(
            heroId = HeroId.RHEN,
            freeMove = PlannedAction(
                verb = ActionVerb.FREE_MOVE,
                originPhysicalCardId = "r_cs_2",
                target = ActionTarget.MoveDestination(MoveTarget.AfterAnchor("r_cs_1"))
            ),
            paidActions = listOf(
                PlannedAction(ActionVerb.PLAY, "r_cs_2", ActionTarget.EnemyTarget("kael_1")),
                PlannedAction(ActionVerb.PLAY, "r_cs_1", ActionTarget.EnemyTarget("kael_1")),
                PlannedAction.pass()
            )
        )
        val res = GameEngine.resolveTurn(state, planRhen, HeroTurnPlan(HeroId.ILSA), "res_c5")

        val playExec = res.events.filterIsInstance<CombatDomainEvent.ActionExecuted>()
            .first { it.heroId == HeroId.RHEN && it.verb == ActionVerb.PLAY }
        assertEquals(CardRank.SILVER, playExec.resolvedRank)

        val failEv = res.events.filterIsInstance<CombatDomainEvent.ActionFailed>().single()
        assertEquals(HeroId.RHEN, failEv.heroId)
        assertEquals("2", failEv.slotLabel)
        assertEquals(ActionFailureReason.ORIGIN_NOT_IN_HAND, failEv.reason)
        assertTrue(failEv.costSpent)
    }

    @Test
    fun case06_missingAnchorMovesToEndOfHandAndChecksMerges() {
        val base = GameEngine.setupCombat("c6", "a1", 42L, listOf(EnemyKind.KAEL))
        val cs1 = card("r_cs_1", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val pl1 = card("r_pl_1", HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardType.POSTURE)
        val cs2 = card("r_cs_2", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)

        val state = base.updateHero(HeroId.RHEN) {
            it.copy(
                hand = listOf(
                    stack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE, listOf(cs1)),
                    stack(CardAbilityId.POSTURA_LEAO, CardType.POSTURE, CardRank.BRONZE, listOf(pl1)),
                    stack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE, listOf(cs2))
                )
            )
        }

        // Move cs1 after a missing anchor "missing_card_id" -> moves cs1 to the end of hand (after cs2),
        // where it merges with cs2 into Silver!
        val planRhen = HeroTurnPlan(
            heroId = HeroId.RHEN,
            freeMove = PlannedAction(
                verb = ActionVerb.FREE_MOVE,
                originPhysicalCardId = "r_cs_1",
                target = ActionTarget.MoveDestination(MoveTarget.AfterAnchor("missing_card_id"))
            )
        )
        val preview = GameEngine.preview(state, planRhen)
        assertEquals(2, preview.simulatedHandAfterPlan.size)
        assertEquals(CardAbilityId.POSTURA_LEAO, preview.simulatedHandAfterPlan[0].abilityId)
        assertEquals(CardAbilityId.CORTE_SOLAR, preview.simulatedHandAfterPlan[1].abilityId)
        assertEquals(CardRank.SILVER, preview.simulatedHandAfterPlan[1].rank)
        assertEquals(1, preview.predictedSparksGainedOwnActions)
    }

    @Test
    fun case07_eloTargetLeftHandSpendsCardAndActionAndRecordsInvalidPromotionWithoutSubstitution() {
        val base = GameEngine.setupCombat("c7", "a1", 42L, listOf(EnemyKind.KAEL))
        val cs1 = card("r_cs_1", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val cs2 = card("r_cs_2", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val elo1 = card("i_elo_1", HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION)
        val elo2 = card("i_elo_2", HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION)

        // Initiative is Rhen so Rhen plays cs1 in Action 1 BEFORE Ilsa plays Elo Silver targeting cs1 in Action 1.
        // Rhen also has cs2 in hand, which must NOT be substituted!
        val state = base.copy(initiative = HeroId.RHEN)
            .updateHero(HeroId.RHEN) {
                it.copy(
                    hand = listOf(
                        stack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE, listOf(cs1)),
                        stack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE, listOf(cs2))
                    )
                )
            }
            .updateHero(HeroId.ILSA) {
                it.copy(
                    hand = listOf(
                        stack(CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION, CardRank.SILVER, listOf(elo1, elo2))
                    )
                )
            }

        val planRhen = HeroTurnPlan(
            heroId = HeroId.RHEN,
            paidActions = listOf(
                PlannedAction(ActionVerb.PLAY, "r_cs_1", ActionTarget.EnemyTarget("kael_1")),
                PlannedAction.pass(),
                PlannedAction.pass()
            )
        )
        val planIlsa = HeroTurnPlan(
            heroId = HeroId.ILSA,
            paidActions = listOf(
                PlannedAction(ActionVerb.PLAY, "i_elo_1", ActionTarget.PromotionTargets(listOf("r_cs_1"))),
                PlannedAction.pass(),
                PlannedAction.pass()
            )
        )

        val res = GameEngine.resolveTurn(state, planRhen, planIlsa, "res_c7")
        val invalidPromo = res.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().single()
        assertEquals("r_cs_1", invalidPromo.targetPhysicalCardId)
        assertEquals(ActionFailureReason.PROMOTION_TARGET_NOT_IN_HAND, invalidPromo.reason)
        // cs2 was NOT promoted as a substitute
        assertTrue(res.events.filterIsInstance<CombatDomainEvent.CardPromoted>().isEmpty())
        // Elo cards were spent to discard
        assertTrue(res.nextState.ilsa.discardPile.union(res.nextState.ilsa.drawPile).any { it.id == "i_elo_1" })
    }

    @Test
    fun case08_eloGoldPromotesOnlyValidTargetsExilesEntireStackAndFutureUninspireGrantsZeroSparks() {
        val base = GameEngine.setupCombat("c8", "a1", 42L, listOf(EnemyKind.KAEL))
        val cs1 = card("r_cs_1", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val cs2 = card("r_cs_2", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val cs3 = card("r_cs_3", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val elo1 = card("i_elo_1", HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION)
        val elo2 = card("i_elo_2", HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION)
        val elo3 = card("i_elo_3", HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION)

        // Rhen has [cs1 (Bronze), cs2+cs3 (Silver)]. Because cs1 is Bronze and adjacent to Silver, wait:
        // If Rhen starts with [cs1 (Bronze), pl1 (Bronze), cs2 (Bronze)] and plays pl1 in Action 1 (with Initiative Rhen),
        // while Ilsa plays Elo Gold targeting ["r_pl_1", "r_cs_1"]:
        // - r_pl_1 already left hand (invalid)
        // - r_cs_1 is still in hand: wait — if pl1 left hand, cs1 and cs2 merged into Silver [cs1, cs2]!
        // In Elo Gold, a Silver stack CAN still be promoted by 1 rank to Gold!
        // Let's also test un-inspiring merge at next turn start:
        // Suppose Rhen has [cs1 (Bronze, Inspired), cs2 (Silver)] at end of turn -> at next turn start,
        // Inspired is removed, cs1 and cs2 merge into Gold, granting 0 Sparks!
        val pl1 = card("r_pl_1", HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardType.POSTURE)
        val state = base.copy(initiative = HeroId.ILSA)
            .updateHero(HeroId.RHEN) {
                it.copy(
                    hand = listOf(
                        stack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE, listOf(cs1)),
                        stack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.SILVER, listOf(cs2, cs3), inspired = true),
                        stack(CardAbilityId.POSTURA_LEAO, CardType.POSTURE, CardRank.BRONZE, listOf(pl1))
                    ),
                    drawPile = emptyList(),
                    discardPile = emptyList(),
                    sparks = 0,
                    careerSparksGained = 0
                )
            }
            .updateHero(HeroId.ILSA) {
                it.copy(
                    hand = listOf(
                        stack(CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION, CardRank.GOLD, listOf(elo1, elo2, elo3))
                    ),
                    drawPile = emptyList(),
                    discardPile = emptyList()
                )
            }

        // Ilsa plays Elo Gold targeting "r_cs_1" (valid) and "non_existent_card" (invalid)
        val planIlsa = HeroTurnPlan(
            heroId = HeroId.ILSA,
            paidActions = listOf(
                PlannedAction(ActionVerb.PLAY, "i_elo_1", ActionTarget.PromotionTargets(listOf("r_cs_1", "non_existent_card"))),
                PlannedAction.pass(),
                PlannedAction.pass()
            )
        )
        val res = GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN), planIlsa, "res_c8")

        // 1 valid promotion (r_cs_1 Bronze -> Silver), 1 invalid promotion ("non_existent_card")
        assertEquals(1, res.events.filterIsInstance<CombatDomainEvent.CardPromoted>().size)
        assertEquals(1, res.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().size)

        // Entire Elo Gold stack (3 physical cards) exiled with turnNumber = 1
        assertEquals(3, res.nextState.ilsa.exilePile.size)
        assertTrue(res.nextState.ilsa.exilePile.all { it.exiledAtTurn == 1 })
        assertTrue(res.nextState.ilsa.discardPile.isEmpty())
        val exile = res.events.filterIsInstance<CombatDomainEvent.StackExiled>().single()
        assertEquals(listOf("i_elo_1", "i_elo_2", "i_elo_3"), exile.cardMotion!!.physicalCardIds)
        assertEquals(CardMotionEndpoint(CardMotionZone.ACTION_SLOT, HeroId.ILSA, slotLabel = "1"), exile.cardMotion!!.from)
        assertEquals(CardMotionEndpoint(CardMotionZone.EXILE_PILE, HeroId.ILSA), exile.cardMotion!!.to)
        assertEquals(exile.cardMotion, res.causeAndEffectSteps.first { it.cardMovementKind == CardMovementAnimationKind.EXILE }.cardMotion)
        assertTrue(res.events.indexOfFirst { it is CombatDomainEvent.ActionExecuted && it.abilityId == CardAbilityId.ELO_INSPIRACAO } < res.events.indexOf(exile))
        val eloActionStep = res.causeAndEffectSteps.first { it.cardMovementKind == CardMovementAnimationKind.PLAY && it.actorHeroId == HeroId.ILSA && it.slotLabel == "1" }
        val promotedStep = res.causeAndEffectSteps.first { it.cardMovementKind == CardMovementAnimationKind.PROMOTE }
        assertTrue(res.events.indexOfFirst { it is CombatDomainEvent.CardPromoted } < res.events.indexOfFirst { it is CombatDomainEvent.ActionExecuted && it.abilityId == CardAbilityId.ELO_INSPIRACAO })
        assertTrue(eloActionStep.stepIndex < promotedStep.stepIndex)
        assertTrue(promotedStep.stepIndex < res.causeAndEffectSteps.first { it.cardMovementKind == CardMovementAnimationKind.EXILE }.stepIndex)

        // At start of Turn 2, Inspired was removed from r_cs_1 (now Silver) and r_cs_2 (Silver),
        // causing them to merge into Gold Corte Solar at start of Turn 2 with 0 Sparks gained by Rhen!
        val uninspiredEv = res.events.filterIsInstance<CombatDomainEvent.InspiredExpiredAndMerged>()
            .first { it.heroId == HeroId.RHEN }
        assertTrue(uninspiredEv.mergesCount > 0)
        assertEquals(0, res.nextState.rhen.sparks)
        assertEquals(0, res.nextState.rhen.careerSparksGained)
        assertEquals(CardRank.GOLD, res.nextState.rhen.hand.first().rank)
    }

    @Test
    fun case09_brasaAtCapDeals13_20_33OnCorteSolarLeavesSupremoAt60AndRefusedSparkDoesNotIncreasePassive() {
        val base = GameEngine.setupCombat("c9", "a1", 42L, listOf(EnemyKind.KAEL))
        // Rhen has 5 career sparks (+25%) and already gained 2 sparks this turn (at turn cap of 2!).
        // A 3rd spark attempt in the same turn is refused by the turn cap and must NOT increase careerSparksGained to 6!
        var state = base.updateHero(HeroId.RHEN) {
            it.copy(sparks = 5, sparksGainedThisTurn = 2, careerSparksGained = 5)
        }
        val events = mutableListOf<CombatDomainEvent>()
        state = HandAndMergeRules.grantSparkIfEligible(state, HeroId.RHEN, "Terceira fusão no turno", events)
        assertEquals(5, state.rhen.careerSparksGained)
        assertEquals(25, state.rhen.brasaBonusPct(RulesetCatalogue.defaultRuleset))
        assertEquals(1, state.rhen.sparksRefusedByCapThisCombat)

        // Now give Rhen 6 career sparks (+30% Brasa cap) and test Corte Solar Bronze (10 -> 13), Silver (16 -> 20), Gold (26 -> 33),
        // and Supremo Sol Absoluto (remains 60) against Kael with 0 Scorch and 0 Guard.
        val kaelZeroGuard = state.enemies.first().copy(guard = 0, scorchStacks = 0)
        state = state.copy(enemies = listOf(kaelZeroGuard)).updateHero(HeroId.RHEN) {
            it.copy(careerSparksGained = 6, ultimateState = UltimateState.READY, ultimateTurnsRemaining = 2)
        }
        assertEquals(30, state.rhen.brasaBonusPct(RulesetCatalogue.defaultRuleset))

        val csCard = card("r_cs_1", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val hitBronze = GameEngine.previewCardHitAgainstEnemy(
            state, HeroId.RHEN,
            stack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE, listOf(csCard)),
            kaelZeroGuard
        )!!
        val hitSilver = GameEngine.previewCardHitAgainstEnemy(
            state, HeroId.RHEN,
            stack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.SILVER, listOf(csCard)),
            kaelZeroGuard
        )!!
        val hitGold = GameEngine.previewCardHitAgainstEnemy(
            state, HeroId.RHEN,
            stack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.GOLD, listOf(csCard)),
            kaelZeroGuard
        )!!

        assertEquals(13, hitBronze.receivedDamage)
        assertEquals(20, hitSilver.receivedDamage)
        assertEquals(33, hitGold.receivedDamage)

        // Check Supremo Sol Absoluto preview & execution: stays 60
        val ultPlan = HeroTurnPlan(
            heroId = HeroId.RHEN,
            paidActions = listOf(
                PlannedAction(ActionVerb.ULTIMATE, null, ActionTarget.EnemyTarget("kael_1")),
                PlannedAction.pass(),
                PlannedAction.pass()
            )
        )
        val ultPreview = GameEngine.preview(state, ultPlan)
        assertEquals(60, ultPreview.actionPreviews.first().predictedDamage)
    }

    @Test
    fun case10_guardRemovalBeforeDamageOnCorteGoldAndSolAbsoluto() {
        val base = GameEngine.setupCombat("c10", "a1", 42L, listOf(EnemyKind.KAEL))
        val cs1 = card("r_cs_1", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val cs2 = card("r_cs_2", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val cs3 = card("r_cs_3", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)

        // Kael has 20 Guard and 340 HP.
        // Action 1: Corte Solar Gold removes 20 Guard BEFORE dealing 26 HP damage -> Kael HP becomes 314, Guard 0.
        val kaelWithGuard = base.enemies.first().copy(hp = 340, guard = 20)
        val state1 = base.copy(enemies = listOf(kaelWithGuard)).updateHero(HeroId.RHEN) {
            it.copy(
                hand = listOf(stack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.GOLD, listOf(cs1, cs2, cs3))),
                careerSparksGained = 0
            )
        }
        val events1 = mutableListOf<CombatDomainEvent>()
        val afterCorteGold = DamageAndEffectsRules.applyDamageToEnemy(
            state = state1,
            sourceHeroId = HeroId.RHEN,
            sourceLabelPt = "Corte Solar (Ouro)",
            targetEnemyId = "kael_1",
            baseDamage = 26,
            isAttackCard = true,
            isBridgeCard = false,
            removesGuardBeforeHit = true,
            isFixedReactionOrResonance = false,
            isReaction = false,
            isResonance = false,
            eventsOut = events1
        )
        assertEquals(0, afterCorteGold.enemies.first().guard)
        assertEquals(340 - 26, afterCorteGold.enemies.first().hp)

        // Sol Absoluto against Kael with 25 Guard -> removes 25 Guard BEFORE dealing 40 HP damage
        val state2 = afterCorteGold.copy(
            enemies = listOf(afterCorteGold.enemies.first().copy(hp = 300, guard = 25))
        )
        val events2 = mutableListOf<CombatDomainEvent>()
        val afterSolAbsoluto = DamageAndEffectsRules.applyDamageToEnemy(
            state = state2,
            sourceHeroId = HeroId.RHEN,
            sourceLabelPt = "Sol Absoluto",
            targetEnemyId = "kael_1",
            baseDamage = 40,
            isAttackCard = false,
            isBridgeCard = false,
            removesGuardBeforeHit = true,
            isFixedReactionOrResonance = false,
            isReaction = false,
            isResonance = false,
            eventsOut = events2
        )
        assertEquals(0, afterSolAbsoluto.enemies.first().guard)
        assertEquals(260, afterSolAbsoluto.enemies.first().hp)
    }

    @Test
    fun case11_defenseAndGuardAbsorption18With35PctBecomes11AndGuard8Leaves3HpLoss() {
        val hit = DamageAndEffectsRules.computeHitNumbers(
            baseDamage = 18,
            defenderReductionPctSum = 35,
            config = RulesetCatalogue.defaultRuleset,
            defenderGuard = 8
        )
        assertEquals(18, hit.rawDamage)
        assertEquals(11, hit.receivedDamage)
        assertEquals(8, hit.absorbedByGuard)
        assertEquals(3, hit.hpLost)
    }

    @Test
    fun case12_reactionsTriggerWhenGuardAbsorbsAllPositiveHitAndReactionDoesNotTriggerAnotherReaction() {
        val base = GameEngine.setupCombat("c12", "a1", 42L, listOf(EnemyKind.ECO_LOBO), config = RulesetCatalogue.rulesetT1)
        // Rhen has 20 Guard, Veil reflection 4, and Posture Silver counter-attack 8.
        // Eco-Lobo hits Rhen for 8 -> Guard absorbs all 8 (0 HP lost),
        // but receivedDamage > 0 and Rhen is standing, so BOTH reactions trigger (4 + 8 = 12 damage to Eco-Lobo)!
        val state = base.updateHero(HeroId.RHEN) {
            it.copy(
                hp = 80,
                guard = 20,
                hasProvoke = true,
                postureDamageReductionPct = 0,
                postureCounterAttack = 8,
                veilReflection = 4
            )
        }
        val events = mutableListOf<CombatDomainEvent>()
        val afterEnemies = EnemyRules.resolveEnemyActions(state, events)

        val heroHit = events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>().single()
        assertEquals(8, heroHit.receivedDamage)
        assertEquals(8, heroHit.absorbedByGuard)
        assertEquals(0, heroHit.hpLost)

        val reactionHits = events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()
            .filter { it.isReaction }
        assertEquals(2, reactionHits.size)
        assertEquals(4, reactionHits[0].receivedDamage)
        assertEquals(8, reactionHits[1].receivedDamage)
        assertEquals(35 - 12, afterEnemies.enemies.first().hp)
    }

    @Test
    fun case13_resistanceAppliedOnTurnTProtectsThroughTurnTPlus2AndAllowsCommonControlOnlyOnTurnTPlus3() {
        var state = GameEngine.setupCombat("c13", "a1", 42L, listOf(EnemyKind.KAEL)).copy(turnNumber = 1)
        val events = mutableListOf<CombatDomainEvent>()

        // Apply Freeze on Turn 1 (T=1)
        val (s1, appliedT1) = DamageAndEffectsRules.applyControlToEnemy(
            state = state,
            targetEnemyId = "kael_1",
            ignoreResistance = false,
            controlLabelPt = "Congelar",
            eventsOut = events
        )
        assertTrue(appliedT1)
        assertEquals(3, s1.enemies.first().resistanceUntilEndOfTurn) // protects T=1, T+1=2, T+2=3

        // Attempt common Freeze on Turn 2 (T+1): blocked
        val (_, appliedT2) = DamageAndEffectsRules.applyControlToEnemy(
            state = s1.copy(turnNumber = 2),
            targetEnemyId = "kael_1",
            ignoreResistance = false,
            controlLabelPt = "Congelar",
            eventsOut = events
        )
        assertFalse(appliedT2)

        // Attempt common Freeze on Turn 3 (T+2): still blocked!
        val (_, appliedT3) = DamageAndEffectsRules.applyControlToEnemy(
            state = s1.copy(turnNumber = 3),
            targetEnemyId = "kael_1",
            ignoreResistance = false,
            controlLabelPt = "Congelar",
            eventsOut = events
        )
        assertFalse(appliedT3)

        // Attempt common Freeze on Turn 4 (T+3): succeeds!
        val (s4, appliedT4) = DamageAndEffectsRules.applyControlToEnemy(
            state = s1.copy(turnNumber = 4),
            targetEnemyId = "kael_1",
            ignoreResistance = false,
            controlLabelPt = "Congelar",
            eventsOut = events
        )
        assertTrue(appliedT4)
        assertEquals(6, s4.enemies.first().resistanceUntilEndOfTurn)
    }

    @Test
    fun case14_kaelPhase2TransitionPreservesAnnouncedIntentionNumbersAndUsesPhase2OnNextReveal() {
        val base = GameEngine.setupCombat("c14", "a1", 42L, listOf(EnemyKind.KAEL), config = RulesetCatalogue.rulesetT1)
        val kael = base.enemies.first().copy(
            hp = RulesetCatalogue.rulesetT1.kaelPhase2ThresholdHp + 5,
            charge = 0,
            currentIntention = EnemyIntention(
                intentionId = "kael_lamina_cinzenta",
                titlePt = "Lâmina Cinzenta",
                isSpecial = false,
                targetRule = IntentionTargetRule.HIGHEST_HP,
                damageComponents = listOf(AnnouncedDamageComponent(HeroId.RHEN, 12))
            )
        )
        val cs1 = card("r_cs_1", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val state = base.copy(enemies = listOf(kael)).updateHero(HeroId.RHEN) {
            it.copy(hand = listOf(stack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE, listOf(cs1))))
        }

        // Rhen hits Kael for 10, crossing the configured half-HP threshold.
        // Kael's already-announced intention for Turn 1 must STILL deal 12 (Phase 1 value), NOT 15!
        val planRhen = HeroTurnPlan(
            heroId = HeroId.RHEN,
            paidActions = listOf(
                PlannedAction(ActionVerb.PLAY, "r_cs_1", ActionTarget.EnemyTarget("kael_1")),
                PlannedAction.pass(),
                PlannedAction.pass()
            )
        )
        val res = GameEngine.resolveTurn(state, planRhen, HeroTurnPlan(HeroId.ILSA), "res_c14")
        val kaelHitThisTurn = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>().single()
        assertEquals(12, kaelHitThisTurn.rawDamage)

        // And the NEXT revealed intention (Turn 2) uses Phase 2 numbers!
        val nextKael = res.nextState.enemies.first()
        assertTrue(nextKael.isPhase2)
        val nextIntention = nextKael.currentIntention
        when (nextIntention.intentionId) {
            "kael_lamina_cinzenta" -> assertEquals(15, nextIntention.damageComponents.first().basePlusFuriaDamage)
            "kael_varredura" -> assertEquals(10, nextIntention.damageComponents.first().basePlusFuriaDamage)
            "kael_muralha" -> {
                assertEquals(20, nextIntention.guardGain)
                assertEquals(4, nextIntention.damageComponents.first().basePlusFuriaDamage)
            }
            "kael_brasa_fria" -> assertEquals(9, nextIntention.damageComponents.first().basePlusFuriaDamage)
            "kael_carga_dobrada" -> assertEquals(8, nextIntention.damageComponents.first().basePlusFuriaDamage)
        }
    }

    @Test
    fun case15_chargeReducedAfterSpecialAnnouncementKeepsSpecialAnnouncedDeals10And4AndResetsCharge() {
        val base = GameEngine.setupCombat("c15", "a1", 42L, listOf(EnemyKind.KAEL))
        val kaelSpecial = base.enemies.first().copy(
            charge = 3,
            specialMitigationPoints = 0,
            currentIntention = EnemyIntention(
                intentionId = "kael_juizo",
                titlePt = "Juízo das Cinzas",
                isSpecial = true,
                targetRule = IntentionTargetRule.HIGHEST_HP_AND_OTHER,
                damageComponents = listOf(
                    AnnouncedDamageComponent(HeroId.RHEN, 18),
                    AnnouncedDamageComponent(HeroId.ILSA, 8)
                )
            )
        )
        // Suppose 2 points of Charge were removed after announcement (e.g. by Reescrever Destino, without Guard for pure damage check)
        val kaelMitigated = kaelSpecial.copy(charge = 1, specialMitigationPoints = 2)
        val state = base.copy(enemies = listOf(kaelMitigated))
            .updateHero(HeroId.RHEN) { it.copy(guard = 0, postureDamageReductionPct = 0) }
            .updateHero(HeroId.ILSA) { it.copy(guard = 0, postureDamageReductionPct = 0) }

        val events = mutableListOf<CombatDomainEvent>()
        val afterEnemy = EnemyRules.resolveEnemyActions(state, events)
        val hits = events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>()

        assertEquals(2, hits.size)
        // 18 with 40% mitigation -> floor(18 * 0.60) = 10
        assertEquals(10, hits[0].receivedDamage)
        // 8 with 40% mitigation -> floor(8 * 0.60) = 4
        assertEquals(4, hits[1].receivedDamage)
        // Charge resets to 0 after executing Special
        assertEquals(0, afterEnemy.enemies.first().charge)
    }

    @Test
    fun case16_combinedSpecialMitigation40PctPlusPosture35PctCapsAt60Pct() {
        // Mitigation 40% + Posture 35% = 75% -> capped at 60% (single reduction, not multiplicative!)
        // On 18: floor(18 * (1 - 0.60)) = floor(18 * 0.40) = 7 (whereas multiplicative would be floor(floor(18*0.6)*0.65) = 6)
        val hit = DamageAndEffectsRules.computeHitNumbers(
            baseDamage = 18,
            defenderReductionPctSum = 40 + 35,
            config = RulesetCatalogue.defaultRuleset,
            defenderGuard = 0
        )
        assertEquals(60, hit.defensiveReductionPctApplied)
        assertEquals(7, hit.receivedDamage)
    }

    @Test
    fun case17_ultimateAndCalmariaTimingAndBlocking() {
        // Part A: If Ilsa ends Turn 1 with 5 Sparks and nobody lost HP in Turn 1:
        // At start of Turn 2: U check happens first (5 < 6 -> U stays INACTIVE), then Calmaria grants +1 Spark (5 -> 6).
        // Therefore U does NOT light up on Turn 2; it lights up on Turn 3!
        val base = GameEngine.setupCombat("c17", "a1", 42L, listOf(EnemyKind.ECO_LOBO))
        val noDamageEnemy = base.enemies.first().copy(
            currentIntention = EnemyIntention("uivo", "Uivo", permanentAttackBuffGain = 3)
        )
        val stateT1 = base.copy(enemies = listOf(noDamageEnemy))
            .updateHero(HeroId.ILSA) { it.copy(sparks = 5, ultimateState = UltimateState.INACTIVE) }

        val resT1 = GameEngine.resolveTurn(stateT1, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "res_c17_t1")
        assertEquals(6, resT1.nextState.ilsa.sparks)
        assertEquals(UltimateState.INACTIVE, resT1.nextState.ilsa.ultimateState)

        // Now resolve Turn 2 -> at start of Turn 3, Ilsa already had 6 Sparks at end of Turn 2, so U lights up!
        val resT2 = GameEngine.resolveTurn(resT1.nextState, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "res_c17_t2")
        assertEquals(UltimateState.READY, resT2.nextState.ilsa.ultimateState)
        assertEquals(2, resT2.nextState.ilsa.ultimateTurnsRemaining)

        // Part B: Using U resets meter to 0 and blocks any new Spark gains for the rest of that turn
        val vc1 = card("i_ve_1", HeroId.ILSA, CardAbilityId.VEU_ESPELHADO, CardType.GUARD)
        val vc2 = card("i_ve_2", HeroId.ILSA, CardAbilityId.VEU_ESPELHADO, CardType.GUARD)
        val pc1 = card("i_pc_1", HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, CardType.CONTROL)
        val stateT3 = resT2.nextState.updateHero(HeroId.ILSA) {
            it.copy(
                hand = listOf(
                    stack(CardAbilityId.VEU_ESPELHADO, CardType.GUARD, CardRank.BRONZE, listOf(vc1)),
                    stack(CardAbilityId.PRISAO_CRISTAL, CardType.CONTROL, CardRank.BRONZE, listOf(pc1)),
                    stack(CardAbilityId.VEU_ESPELHADO, CardType.GUARD, CardRank.BRONZE, listOf(vc2))
                )
            )
        }
        val planIlsaT3 = HeroTurnPlan(
            heroId = HeroId.ILSA,
            paidActions = listOf(
                PlannedAction(ActionVerb.ULTIMATE, null, ActionTarget.EnemyTarget("eco_lobo_1")),
                PlannedAction(
                    ActionVerb.PAID_MOVE,
                    "i_ve_2",
                    ActionTarget.MoveDestination(MoveTarget.AfterAnchor("i_ve_1"))
                ),
                PlannedAction.pass()
            )
        )
        // Use Kael so combat doesn't end on Ultimate
        val stateT3Boss = stateT3.copy(
            enemies = listOf(
                EnemyCombatState(
                    instanceId = "kael_1",
                    kind = EnemyKind.KAEL,
                    maxHp = 340,
                    hp = 340,
                    positionIndex = 0,
                    currentIntention = EnemyIntention("muralha", "Muralha", guardGain = 15)
                )
            )
        )
        val resT3 = GameEngine.resolveTurn(stateT3Boss, HeroTurnPlan(HeroId.RHEN), planIlsaT3, "res_c17_t3")
        // Move in Action 2 after Ultimate in Action 1 was blocked from granting a Spark!
        assertTrue(resT3.events.filterIsInstance<CombatDomainEvent.SparkGainRefused>().any {
            it.heroId == HeroId.ILSA && it.reasonPt.contains("Supremo")
        })

        // Part C: If Ultimate is READY (2 turns remaining) and not used for 2 consecutive turns,
        // it expires at the end of the 2nd turn and resets the meter from 6 to 3 while preserving Rhen's careerSparksGained!
        val stateExpireStart = stateT3Boss.updateHero(HeroId.RHEN) {
            it.copy(
                sparks = 6,
                careerSparksGained = 6,
                ultimateState = UltimateState.READY,
                ultimateTurnsRemaining = 2
            )
        }
        val afterExpireT1 = GameEngine.resolveTurn(
            stateExpireStart,
            HeroTurnPlan(HeroId.RHEN),
            HeroTurnPlan(HeroId.ILSA),
            "res_c17_exp1"
        )
        assertEquals(UltimateState.READY, afterExpireT1.nextState.rhen.ultimateState)
        assertEquals(1, afterExpireT1.nextState.rhen.ultimateTurnsRemaining)

        val afterExpireT2 = GameEngine.resolveTurn(
            afterExpireT1.nextState,
            HeroTurnPlan(HeroId.RHEN),
            HeroTurnPlan(HeroId.ILSA),
            "res_c17_exp2"
        )
        assertEquals(UltimateState.INACTIVE, afterExpireT2.nextState.rhen.ultimateState)
        assertEquals(0, afterExpireT2.nextState.rhen.ultimateTurnsRemaining)
        assertEquals(3, afterExpireT2.nextState.rhen.sparks)
        assertEquals(6, afterExpireT2.nextState.rhen.careerSparksGained) // Brasa passive history preserved!
        assertEquals(1, afterExpireT2.nextState.rhen.ultimateExpiredCount)
    }

    @Test
    fun case18_doubleResonanceTriggersOnlyAfterSecondUltimateIgnoresResistanceAndUsesSecondUltimateTarget() {
        val base = GameEngine.setupCombat("c18", "a1", 42L, listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.KAEL),
            config = RulesetCatalogue.rulesetT1)
        val sentinela = base.enemies[0].copy(hp = 45, guard = 0, resistanceUntilEndOfTurn = 5)
        val kael = base.enemies[1].copy(hp = 340, guard = 0, resistanceUntilEndOfTurn = 5) // Active Resistance!

        val state = base.copy(
            initiative = HeroId.ILSA,
            enemies = listOf(sentinela, kael)
        ).updateHero(HeroId.ILSA) {
            it.copy(ultimateState = UltimateState.READY, ultimateTurnsRemaining = 2, sparks = 8)
        }.updateHero(HeroId.RHEN) {
            it.copy(ultimateState = UltimateState.READY, ultimateTurnsRemaining = 2, sparks = 8)
        }

        // First Ultimate (Ilsa) targets sentinela_lasca_1; Second Ultimate (Rhen) targets kael_2.
        // Per GDD §7.1 step 5: "Se ambos indicaram alvos principais diferentes, usar o alvo principal válido do segundo Supremo."
        val planIlsa = HeroTurnPlan(
            heroId = HeroId.ILSA,
            paidActions = listOf(
                PlannedAction(ActionVerb.ULTIMATE, null, ActionTarget.EnemyTarget("sentinela_lasca_1")),
                PlannedAction.pass(),
                PlannedAction.pass()
            )
        )
        val planRhen = HeroTurnPlan(
            heroId = HeroId.RHEN,
            paidActions = listOf(
                PlannedAction(ActionVerb.ULTIMATE, null, ActionTarget.EnemyTarget("kael_2")),
                PlannedAction.pass(),
                PlannedAction.pass()
            )
        )

        val res = GameEngine.resolveTurn(state, planRhen, planIlsa, "res_c18")
        val resEv = res.events.filterIsInstance<CombatDomainEvent.DoubleResonanceTriggered>().single()
        assertEquals("kael_2", resEv.targetEnemyId)
        assertEquals(50, resEv.fixedDamage)
        assertTrue(resEv.stunned) // Ignored Kael's active Resistance!
        // Kael took: 30 (Ilsa Ult) + 60 (Rhen Ult) + 50 (Resonance) = 140 damage, and was Stunned so did not act!
        assertEquals(340 - 140, res.nextState.enemies[1].hp)
    }

    @Test
    fun case19_defeatRetryRestoresFullHpKeepsSameSeedAndPreservesChoices() {
        var adv = AdventureEngine.createNewAdventure("adv1", "sess1", 20261019L, GameMode.SOLO_BOT, HeroId.RHEN)
        adv = AdventureEngine.commitChoice(adv, "opt_rota_vila", "cmd_rota")
        val initialCombat = adv.activeCombat!!
        val initialRhenHandIds = initialCombat.rhen.hand.flatMap { it.members.map { m -> m.id } }

        // Simulate defeat with low/zero HP
        val defeatedCombat = initialCombat.copy(
            phase = CombatPhase.DEFEAT,
            rhen = initialCombat.rhen.copy(hp = 0),
            ilsa = initialCombat.ilsa.copy(hp = 0)
        )
        adv = adv.copy(rhenHp = 0, ilsaHp = 0, activeCombat = defeatedCombat)

        // Retry current combat with full HP
        val retriedAdv = AdventureEngine.retryCurrentCombatWithFullHp(adv, "cmd_retry_1")
        val retriedCombat = retriedAdv.activeCombat!!

        assertEquals(80, retriedAdv.rhenHp)
        assertEquals(60, retriedAdv.ilsaHp)
        assertEquals(80, retriedCombat.rhen.hp)
        assertEquals(60, retriedCombat.ilsa.hp)
        assertEquals(RouteChoice.VILA, retriedAdv.chosenRoute)
        assertEquals("attempt_2", retriedCombat.attemptId)
        assertEquals(initialCombat.rng.initialSeed, retriedCombat.rng.initialSeed)
        // Same combat seed produces identical initial hand order!
        assertEquals(initialRhenHandIds, retriedCombat.rhen.hand.flatMap { it.members.map { m -> m.id } })
    }

    @Test
    fun case20_determinismSameSnapshotRngVersionAndCommandsProduceIdenticalStateAndEvents() {
        val stateA = GameEngine.setupCombat("c20", "a1", 99999L, listOf(EnemyKind.KAEL))
        val stateB = GameEngine.setupCombat("c20", "a1", 99999L, listOf(EnemyKind.KAEL))
        assertEquals(stateA, stateB)

        val planRhen = BotPlanner.plan(stateA, HeroId.RHEN)
        val planIlsa = BotPlanner.plan(stateA, HeroId.ILSA)

        val resA = GameEngine.resolveTurn(stateA, planRhen, planIlsa, "res_det")
        val resB = GameEngine.resolveTurn(stateB, planRhen, planIlsa, "res_det")

        assertEquals(resA.nextState, resB.nextState)
        assertEquals(resA.events, resB.events)
    }

    @Test
    fun case21_idempotencyDoubleConfirmDoesNotDuplicateDamageHealBonusOrTransition() {
        var adv = AdventureEngine.createNewAdventure("adv21", "sess21", 12345L, GameMode.SOLO_BOT, HeroId.RHEN)
        adv = AdventureEngine.commitChoice(adv, "opt_rota_rastros", "commit_route_1")
        val afterFirstCommit = adv
        // Duplicate commit with same commitId must be a no-op
        val afterDuplicateCommit = AdventureEngine.commitChoice(adv, "opt_rota_vila", "commit_route_1")
        assertEquals(afterFirstCommit, afterDuplicateCommit)

        // Same for turn resolution with same resultId
        val combat = adv.activeCombat!!
        val planR = BotPlanner.plan(combat, HeroId.RHEN)
        val planI = BotPlanner.plan(combat, HeroId.ILSA)
        val turnRes1 = GameEngine.resolveTurn(combat, planR, planI, "turn_res_1")
        val turnRes2 = GameEngine.resolveTurn(turnRes1.nextState, planR, planI, "turn_res_1")
        assertEquals(turnRes1.nextState, turnRes2.nextState)
        assertTrue(turnRes2.events.isEmpty())
    }

    @Test
    fun case22_botPlansWithoutSecretAccessRespectsLimitsAndProducesLegalFallbackWhenNoAttack() {
        val base = GameEngine.setupCombat("c22", "a1", 20261019L, listOf(EnemyKind.KAEL))
        // Give Ilsa only non-attack / non-damage cards (e.g. 2 Elo Bronze when Rhen is Fallen, and 1 Véu Bronze)
        val elo1 = card("i_elo_1", HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION)
        val veu1 = card("i_veu_1", HeroId.ILSA, CardAbilityId.VEU_ESPELHADO, CardType.GUARD)
        val state = base.updateHero(HeroId.RHEN) { it.copy(hp = 0) }
            .updateHero(HeroId.ILSA) {
                it.copy(
                    hand = listOf(
                        stack(CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION, CardRank.BRONZE, listOf(elo1)),
                        stack(CardAbilityId.VEU_ESPELHADO, CardType.GUARD, CardRank.BRONZE, listOf(veu1))
                    )
                )
            }

        val planA = BotPlanner.plan(state, HeroId.ILSA)
        val planB = BotPlanner.plan(state, HeroId.ILSA)
        assertEquals(planA, planB) // 100% repeatable
        assertTrue(planA.pings.size <= 2)

        // Verify all chosen actions are legal
        for ((idx, act) in planA.normalizedPaidActions().withIndex()) {
            val validation = GameEngine.validatePlannedAction(state, HeroId.ILSA, planA, idx, act)
            assertTrue("Bot action $idx must be valid: ${validation.messagePt}", validation.isValid)
        }
    }

    @Test
    fun case23_adventureRoutesCampfireAndEndingRecallSavedFacts() {
        // Route 1: Vila + Preparar a Ponte (using Local Duo voting with tie-break)
        var adv = AdventureEngine.createNewAdventure("adv23", "sess23", 20261019L, GameMode.LOCAL_DUO)
        // First choice leader is Ilsa (§3.1). Ilsa votes RASTROS, Rhen votes VILA -> Ilsa's vote (RASTROS) wins!
        adv = AdventureEngine.submitDuoSceneVote(adv, HeroId.ILSA, "opt_rota_rastros", "vote_1_ilsa")
        assertTrue(adv.duoVoteState.awaitingPassDeviceForVote)
        adv = AdventureEngine.unlockDuoVotePassScreen(adv)
        adv = AdventureEngine.submitDuoSceneVote(adv, HeroId.RHEN, "opt_rota_vila", "vote_1_rhen")

        assertEquals(RouteChoice.RASTROS, adv.chosenRoute)
        assertEquals(HeroId.RHEN, adv.narrativeLeader) // Leadership alternated to Rhen!
        assertEquals(
            listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO),
            adv.activeCombat!!.enemies.map { it.kind }
        )

        // Simulate winning the encounter with Rhen Fallen (0 HP) and Ilsa at 30 HP -> Rhen recovers to 25% of 80 = 20 HP!
        val wonEncounter = adv.activeCombat!!.copy(
            phase = CombatPhase.VICTORY,
            rhen = adv.activeCombat!!.rhen.copy(hp = 0),
            ilsa = adv.activeCombat!!.ilsa.copy(hp = 30)
        )
        adv = adv.copy(activeCombat = wonEncounter)
        adv = AdventureEngine.confirmCombatVictoryAndAdvance(adv, "commit_win_enc")
        assertEquals(AdventureNodeId.FOGUEIRA, adv.currentNode)
        assertEquals(20, adv.rhenHp)
        assertEquals(30, adv.ilsaHp)

        // Second choice (Campfire): Rhen is now leader. Rhen votes PREPARAR_PONTE, Ilsa votes DESCANSAR -> Rhen wins!
        adv = AdventureEngine.submitDuoSceneVote(adv, HeroId.RHEN, "opt_fogueira_ponte", "vote_2_rhen")
        adv = AdventureEngine.unlockDuoVotePassScreen(adv)
        adv = AdventureEngine.submitDuoSceneVote(adv, HeroId.ILSA, "opt_fogueira_descansar", "vote_2_ilsa")

        assertEquals(CampfireChoice.PREPARAR_PONTE, adv.chosenCampfire)
        assertEquals(40, adv.rhenHp) // 20 + 20
        assertEquals(50, adv.ilsaHp) // 30 + 20
        assertEquals(4, adv.bridgeBonusDamageFixed)
        assertEquals(AdventureNodeId.PORTAO_DE_CINZAS, adv.currentNode)

        // Start Kael fight
        adv = AdventureEngine.commitChoice(adv, "opt_iniciar_kael", "commit_start_kael")
        assertEquals(AdventureNodeId.COMBATE_KAEL, adv.currentNode)
        assertEquals(4, adv.activeCombat!!.bridgeBonusDamageFixed)

        // Win Kael fight and check ending scene text recalls both choices
        val wonKael = adv.activeCombat!!.copy(phase = CombatPhase.VICTORY)
        adv = adv.copy(activeCombat = wonKael)
        adv = AdventureEngine.confirmCombatVictoryAndAdvance(adv, "commit_win_kael")
        assertEquals(AdventureNodeId.ENCERRAMENTO, adv.currentNode)

        val endingScene = AdventureEngine.currentValidatedScene(adv)
        assertTrue(endingScene.narrativeTextPt.contains("Seguir os rastros"))
        assertTrue(endingScene.narrativeTextPt.contains("Preparar a Ponte"))

        // Also verify Route VILA + Campfire DESCANSAR restores full HP (80/60) even when a hero was Fallen in Encounter 1
        var advVila = AdventureEngine.createNewAdventure("adv23_vila", "sess23_v", 20261019L, GameMode.SOLO_BOT, HeroId.RHEN)
        advVila = AdventureEngine.commitChoice(advVila, "opt_rota_vila", "commit_vila")
        assertEquals(RouteChoice.VILA, advVila.chosenRoute)
        assertEquals(listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), advVila.activeCombat!!.enemies.map { it.kind })

        // Suppose Ilsa fell (0 HP -> recovers to 25% of 60 = 15 HP post-victory) and Rhen ended with 12 HP
        val wonVilaEncounter = advVila.activeCombat!!.copy(
            phase = CombatPhase.VICTORY,
            rhen = advVila.activeCombat!!.rhen.copy(hp = 12),
            ilsa = advVila.activeCombat!!.ilsa.copy(hp = 0)
        )
        advVila = advVila.copy(activeCombat = wonVilaEncounter)
        advVila = AdventureEngine.confirmCombatVictoryAndAdvance(advVila, "commit_win_vila_enc")
        assertEquals(AdventureNodeId.FOGUEIRA, advVila.currentNode)
        assertEquals(12, advVila.rhenHp)
        assertEquals(15, advVila.ilsaHp)

        // Choose Descansar -> restores full HP (80/60) with 0 Bridge bonus
        advVila = AdventureEngine.commitChoice(advVila, "opt_fogueira_descansar", "commit_descansar")
        assertEquals(CampfireChoice.DESCANSAR, advVila.chosenCampfire)
        assertEquals(80, advVila.rhenHp)
        assertEquals(60, advVila.ilsaHp)
        assertEquals(0, advVila.bridgeBonusDamageFixed)
        assertEquals(AdventureNodeId.PORTAO_DE_CINZAS, advVila.currentNode)

        advVila = AdventureEngine.commitChoice(advVila, "opt_iniciar_kael", "commit_kael_vila")
        assertEquals(AdventureNodeId.COMBATE_KAEL, advVila.currentNode)
        assertEquals(80, advVila.activeCombat!!.rhen.hp)
        assertEquals(60, advVila.activeCombat!!.ilsa.hp)

        val wonVilaKael = advVila.activeCombat!!.copy(phase = CombatPhase.VICTORY)
        advVila = advVila.copy(activeCombat = wonVilaKael)
        advVila = AdventureEngine.confirmCombatVictoryAndAdvance(advVila, "commit_win_vila_kael")
        assertEquals(AdventureNodeId.ENCERRAMENTO, advVila.currentNode)
        val vilaEnding = AdventureEngine.currentValidatedScene(advVila)
        assertTrue(vilaEnding.narrativeTextPt.contains("Proteger a vila"))
        assertTrue(vilaEnding.narrativeTextPt.contains("Descansar"))
    }

    @Test
    fun case24_fullCampaignPlayabilitySimulationBothRoutesAndKael() {
        for (routeOption in listOf("opt_rota_vila", "opt_rota_rastros")) {
            for (campfireOption in listOf("opt_fogueira_descansar", "opt_fogueira_ponte")) {
                val comboLabel = "${routeOption}_$campfireOption"
                var adv = AdventureEngine.createNewAdventure(
                    adventureId = "sim_$comboLabel",
                    sessionId = "sim_sess_$comboLabel",
                    seed = 20261019L,
                    mode = GameMode.SOLO_BOT,
                    humanHero = HeroId.RHEN
                )
                adv = AdventureEngine.commitChoice(adv, routeOption, "c_route_$comboLabel")
                assertEquals(AdventureNodeId.ENCONTRO_ROTA, adv.currentNode)

                var encCombat = adv.activeCombat!!
                var safetyTurns = 0
                while (encCombat.phase == CombatPhase.PLANNING && safetyTurns < 30) {
                    val (pRhen, pIlsa) = buildTacticalCoopPlans(encCombat)
                    encCombat = GameEngine.resolveTurn(
                        state = encCombat,
                        planRhen = pRhen,
                        planIlsa = pIlsa,
                        resultId = "enc_${comboLabel}_t_${encCombat.turnNumber}",
                        autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA)
                    ).nextState
                    safetyTurns++
                }
                assertEquals("Encounter on $comboLabel must end in VICTORY", CombatPhase.VICTORY, encCombat.phase)

                adv = adv.copy(activeCombat = encCombat)
                adv = AdventureEngine.confirmCombatVictoryAndAdvance(adv, "c_enc_win_$comboLabel")
                assertEquals(AdventureNodeId.FOGUEIRA, adv.currentNode)

                val rhenHpBeforeCampfire = adv.rhenHp
                val ilsaHpBeforeCampfire = adv.ilsaHp
                adv = AdventureEngine.commitChoice(adv, campfireOption, "c_camp_$comboLabel")
                assertEquals(AdventureNodeId.PORTAO_DE_CINZAS, adv.currentNode)

                if (campfireOption == "opt_fogueira_descansar") {
                    assertEquals(80, adv.rhenHp)
                    assertEquals(60, adv.ilsaHp)
                    assertEquals(0, adv.bridgeBonusDamageFixed)
                } else {
                    assertEquals(minOf(80, rhenHpBeforeCampfire + 20), adv.rhenHp)
                    assertEquals(minOf(60, ilsaHpBeforeCampfire + 20), adv.ilsaHp)
                    assertEquals(4, adv.bridgeBonusDamageFixed)
                }

                adv = AdventureEngine.commitChoice(adv, "opt_iniciar_kael", "c_kael_$comboLabel")
                assertEquals(AdventureNodeId.COMBATE_KAEL, adv.currentNode)

                var kaelCombat = adv.activeCombat!!
                var kaelSafety = 0
                while (kaelCombat.phase == CombatPhase.PLANNING && kaelSafety < 35) {
                    val (pRhen, pIlsa) = buildTacticalCoopPlans(kaelCombat)
                    kaelCombat = GameEngine.resolveTurn(
                        state = kaelCombat,
                        planRhen = pRhen,
                        planIlsa = pIlsa,
                        resultId = "kael_${comboLabel}_t_${kaelCombat.turnNumber}",
                        autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA)
                    ).nextState
                    kaelSafety++
                }
                assertEquals(
                    "Kael combat on $comboLabel must end in VICTORY (ended at turn ${kaelCombat.turnNumber}, Kael HP=${kaelCombat.enemies.first().hp}, Rhen HP=${kaelCombat.rhen.hp}, Ilsa HP=${kaelCombat.ilsa.hp})",
                    CombatPhase.VICTORY,
                    kaelCombat.phase
                )

                adv = adv.copy(activeCombat = kaelCombat)
                adv = AdventureEngine.confirmCombatVictoryAndAdvance(adv, "c_kael_win_$comboLabel")
                assertEquals("Must advance to ENCERRAMENTO on $comboLabel", AdventureNodeId.ENCERRAMENTO, adv.currentNode)
                assertNull(adv.activeCombat)
                assertEquals(2, adv.combatSummaries.size)
                assertTrue(adv.combatSummaries.all { it.victory })

                val endingScene = AdventureEngine.currentValidatedScene(adv)
                val expectedRouteSnippet = if (routeOption == "opt_rota_vila") "Proteger a vila" else "Seguir os rastros"
                val expectedCampfireSnippet = if (campfireOption == "opt_fogueira_descansar") "Descansar" else "Preparar a Ponte"
                assertTrue(endingScene.narrativeTextPt.contains(expectedRouteSnippet))
                assertTrue(endingScene.narrativeTextPt.contains(expectedCampfireSnippet))
            }
        }
    }

    @Test
    fun case25_sootBlocksFreeMoveNextTurnAndIsPreventedByPostureGoldOrVeilGold() {
        val base = GameEngine.setupCombat("c25", "a1", 42L, listOf(EnemyKind.KAEL))
        val brasaFriaIntention = EnemyIntention(
            intentionId = "kael_brasa_fria",
            titlePt = "Brasa Fria",
            isSpecial = false,
            targetRule = IntentionTargetRule.LOWEST_HP,
            damageComponents = listOf(AnnouncedDamageComponent(HeroId.ILSA, 6, appliesSoot = true))
        )
        val kael = base.enemies.first().copy(currentIntention = brasaFriaIntention)

        // 1. Without debuff protection, Brasa Fria applies Fuligem (hasSootNextTurn -> hasSootCurrentTurn on Turn 2),
        // removing Ilsa's free move (M) on Turn 2 while still allowing paid move!
        val state1 = base.copy(enemies = listOf(kael))
        val resT1 = GameEngine.resolveTurn(state1, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "res_c25_t1")
        val stateT2 = resT1.nextState
        assertTrue("Ilsa must have Fuligem active on Turn 2", stateT2.ilsa.hasSootCurrentTurn)

        val ilsaHandT2 = stateT2.ilsa.hand
        val freeMoveAttempt = PlannedAction(
            verb = ActionVerb.FREE_MOVE,
            originPhysicalCardId = ilsaHandT2[1].primaryPhysicalId,
            target = ActionTarget.MoveDestination(MoveTarget.ToStart)
        )
        val freeMoveValidation = GameEngine.validatePlannedAction(
            state = stateT2,
            heroId = HeroId.ILSA,
            currentPlan = HeroTurnPlan(HeroId.ILSA),
            slotIndex = null,
            candidateAction = freeMoveAttempt
        )
        assertFalse("Free move must be blocked by Fuligem", freeMoveValidation.isValid)
        assertEquals(ActionFailureReason.FREE_MOVE_UNAVAILABLE_SOOT, freeMoveValidation.failureReason)

        val paidMoveAttempt = PlannedAction(
            verb = ActionVerb.PAID_MOVE,
            originPhysicalCardId = ilsaHandT2[1].primaryPhysicalId,
            target = ActionTarget.MoveDestination(MoveTarget.ToStart)
        )
        val paidMoveValidation = GameEngine.validatePlannedAction(
            state = stateT2,
            heroId = HeroId.ILSA,
            currentPlan = HeroTurnPlan(HeroId.ILSA),
            slotIndex = 0,
            candidateAction = paidMoveAttempt
        )
        assertTrue("Paid move must remain legal under Fuligem", paidMoveValidation.isValid)

        // 2. Véu Espelhado Ouro grants consumable debuff protection (veilDebuffProtection) that blocks Fuligem and is consumed
        val stateWithVeilGold = base.copy(enemies = listOf(kael)).updateHero(HeroId.ILSA) {
            it.copy(guard = 12, veilDebuffProtection = true)
        }
        val eventsVeil = mutableListOf<CombatDomainEvent>()
        val afterVeilEnemy = EnemyRules.resolveEnemyActions(stateWithVeilGold, eventsVeil)
        assertFalse("Fuligem must be blocked by Véu Espelhado Ouro", afterVeilEnemy.ilsa.hasSootNextTurn)
        assertFalse("Consumable veilDebuffProtection must be consumed after blocking Fuligem", afterVeilEnemy.ilsa.veilDebuffProtection)

        // 3. Postura do Leão Ouro grants turn-long debuff immunity (postureDebuffImmunity) to Rhen
        val kaelTargetingRhen = kael.copy(
            currentIntention = brasaFriaIntention.copy(
                damageComponents = listOf(AnnouncedDamageComponent(HeroId.RHEN, 6, appliesSoot = true))
            )
        )
        val stateWithPostureGold = base.copy(enemies = listOf(kaelTargetingRhen)).updateHero(HeroId.RHEN) {
            it.copy(hp = 40, hasProvoke = true, postureDamageReductionPct = 35, postureDebuffImmunity = true)
        }
        val eventsPosture = mutableListOf<CombatDomainEvent>()
        val afterPostureEnemy = EnemyRules.resolveEnemyActions(stateWithPostureGold, eventsPosture)
        assertFalse("Fuligem must be blocked by Postura do Leão Ouro immunity", afterPostureEnemy.rhen.hasSootNextTurn)
        assertTrue("Posture debuff immunity remains active for the turn", afterPostureEnemy.rhen.postureDebuffImmunity)
    }

    @Test
    fun case26_causeAndEffectAndContributionBreakdownReflectEngineEventsAndPhysicalCardIds() {
        val base = GameEngine.setupCombat("c26", "a1", 42L, listOf(EnemyKind.KAEL))
        val cs1 = card("r_cs_1", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val pc1 = card("i_pc_1", HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, CardType.CONTROL)
        val pc2 = card("i_pc_2", HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, CardType.CONTROL)
        val kaelNearPhase2 = base.enemies.first().copy(hp = RulesetCatalogue.defaultRuleset.kaelPhase2ThresholdHp + 5, guard = 5)

        val state = base.copy(enemies = listOf(kaelNearPhase2))
            .updateHero(HeroId.RHEN) {
                it.copy(hand = listOf(stack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE, listOf(cs1))))
            }
            .updateHero(HeroId.ILSA) {
                it.copy(hand = listOf(stack(CardAbilityId.PRISAO_CRISTAL, CardType.CONTROL, CardRank.SILVER, listOf(pc1, pc2))))
            }

        val planRhen = HeroTurnPlan(
            heroId = HeroId.RHEN,
            paidActions = listOf(
                PlannedAction(ActionVerb.PLAY, "r_cs_1", ActionTarget.EnemyTarget("kael_1")),
                PlannedAction.pass(),
                PlannedAction.pass()
            )
        )
        val planIlsa = HeroTurnPlan(
            heroId = HeroId.ILSA,
            paidActions = listOf(
                PlannedAction(ActionVerb.PLAY, "i_pc_1", ActionTarget.EnemyTarget("kael_1")),
                PlannedAction.pass(),
                PlannedAction.pass()
            )
        )

        val res = GameEngine.resolveTurn(state, planRhen, planIlsa, "res_c26")
        assertTrue(res.causeAndEffectSteps.isNotEmpty())
        assertTrue(res.causeAndEffectSteps.any { "r_cs_1" in it.physicalCardIds })
        assertTrue(res.causeAndEffectSteps.any { "i_pc_1" in it.physicalCardIds })
        assertTrue(res.causeAndEffectSteps.any { it.enemyAnimationState == EnemyVisualAnimationState.PHASE_2_TRANSITION })
        assertTrue(res.causeAndEffectSteps.any { it.cancelledIntention && it.enemyAnimationState == EnemyVisualAnimationState.CONTROLLED })

        val contrib = res.contributionSummary
        assertTrue(contrib.rhen.totalOffensiveOutput > 0)
        assertTrue(contrib.ilsa.totalOffensiveOutput > 0)
        assertEquals(1, contrib.ilsa.intentionsCancelled)
        assertTrue(contrib.agencyHeadlinePt.contains("Cooperação Ativa"))
    }

    @Test
    fun case27_planAssistanceRulesIdentifyOneTapMergesAndExplicitInvalidReasonsWithoutConsumingRng() {
        val base = GameEngine.setupCombat("c27", "a1", 42L, listOf(EnemyKind.KAEL))
        val cs1 = card("r_cs_1", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val pl1 = card("r_pl_1", HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardType.POSTURE)
        val cs2 = card("r_cs_2", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val transitBridge = card("i_pf_1", HeroId.ILSA, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE)

        val state = base.updateHero(HeroId.RHEN) {
            it.copy(
                hand = listOf(
                    stack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE, listOf(cs1)),
                    stack(CardAbilityId.POSTURA_LEAO, CardType.POSTURE, CardRank.BRONZE, listOf(pl1)),
                    stack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE, listOf(cs2)),
                    stack(CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE, CardRank.BRONZE, listOf(transitBridge), inTransit = true)
                )
            )
        }
        val rngBefore = state.rng
        val emptyPlan = HeroTurnPlan(HeroId.RHEN)

        val mergeOps = PlanAssistanceRules.findMergeOpportunitiesInHand(state, HeroId.RHEN, emptyPlan)
        assertTrue(mergeOps.isNotEmpty())
        assertTrue(mergeOps.any { it.originPhysicalCardId == "r_cs_2" && it.resultingRank == CardRank.SILVER && it.canUseFreeMove })

        val transitEval = PlanAssistanceRules.evaluateCardOptions(state, HeroId.RHEN, emptyPlan, state.rhen.hand[3])
        assertFalse(transitEval.canPlay)
        assertTrue(transitEval.playInvalidReasonPt!!.contains("Em trânsito"))
        assertFalse(transitEval.canFreeMove)
        assertFalse(transitEval.canFreeDiscard)

        // Verify RNG was not mutated or consumed
        assertEquals(rngBefore, state.rng)
    }

    @Test
    fun case28_agencyExplorationProbeQuantifiesActiveVsPassiveKael24SimulationMatrix() {
        val metrics = br.com.ressonancia.core.replay.AgencyExplorationProbe.run24SimulationComparison(config = RulesetCatalogue.rulesetT1)
        assertEquals(3, metrics.size)
        val active = metrics.first { it.modeLabel == "DUPLA_ATIVA" }
        val rhenPassive = metrics.first { it.modeLabel == "RHEN_PASSIVO_BOT_ILSA" }
        val ilsaPassive = metrics.first { it.modeLabel == "ILSA_PASSIVA_BOT_RHEN" }

        assertEquals(8, active.kaelWins)
        assertEquals(12, rhenPassive.kaelWins + ilsaPassive.kaelWins) // B.3 fixture with bridge-4 public-risk reservations
        // Passive hero has 0 actions per turn and 0 Resonance, proving the Bot carries while the passive hero acts only as an HP pool
        assertEquals(0.0, rhenPassive.avgHumanActionCountPerTurn, 0.001)
        assertEquals(0.0, ilsaPassive.avgHumanActionCountPerTurn, 0.001)
        assertEquals(0, rhenPassive.resonanceRateCount)
        assertEquals(0, ilsaPassive.resonanceRateCount)
        // B.3 changes tempo; this agency probe must not assume the bot always wins faster.
        // Preserve the actual agency contract: a passive hero performs no actions or Resonance.
        assertTrue("Active duo can complete at least as often as each passive policy", active.kaelWins >= rhenPassive.kaelWins && active.kaelWins >= ilsaPassive.kaelWins)
    }

    private fun buildTacticalCoopPlans(state: CombatState): Pair<HeroTurnPlan, HeroTurnPlan> {
        val baseRhen = BotPlanner.plan(state, HeroId.RHEN)
        val baseIlsa = BotPlanner.plan(state, HeroId.ILSA)

        val rhenFreeMove = baseRhen.freeMove
        val ilsaFreeMove = baseIlsa.freeMove

        val rhenSimHand = GameEngine.preview(state, HeroTurnPlan(HeroId.RHEN, freeMove = rhenFreeMove)).simulatedHandAfterPlan
        val ilsaSimHand = GameEngine.preview(state, HeroTurnPlan(HeroId.ILSA, freeMove = ilsaFreeMove)).simulatedHandAfterPlan

        val livingEnemies = state.enemies.filter { it.isAlive }
        if (livingEnemies.isEmpty()) {
            return HeroTurnPlan(HeroId.RHEN, isConfirmed = true) to HeroTurnPlan(HeroId.ILSA, isConfirmed = true)
        }
        val mainEnemy = livingEnemies.minWith(compareByDescending<EnemyCombatState> { it.hp }.thenBy { it.positionIndex })
        val focusEnemy = livingEnemies.minWith(compareBy<EnemyCombatState> { it.hp }.thenBy { it.positionIndex })
        val enemyHasOffensiveIntention = livingEnemies.any {
            it.currentIntention.damageComponents.isNotEmpty() && !it.isControlledThisTurn && !it.currentIntention.isCancelled
        }

        val bothCanResonateNow = state.rhen.ultimateState == UltimateState.READY && state.ilsa.ultimateState == UltimateState.READY

        // Build Ilsa's tactical plan
        val ilsaPaid = mutableListOf<PlannedAction>()
        val ilsaUsedIds = mutableSetOf<String>()
        var ilsaUsedUlt = false
        var ilsaUsedVeil = false
        var ilsaFrozeMain = false

        if (!state.ilsa.isFallen) {
            for (slot in 0..2) {
                val act: PlannedAction = when {
                    state.ilsa.ultimateState == UltimateState.READY && !ilsaUsedUlt &&
                        (bothCanResonateNow || state.ilsa.ultimateTurnsRemaining <= 1 || mainEnemy.hp <= 80 || state.rhen.sparks >= 6) -> {
                        ilsaUsedUlt = true
                        PlannedAction(ActionVerb.ULTIMATE, null, ActionTarget.EnemyTarget(mainEnemy.instanceId))
                    }

                    enemyHasOffensiveIntention && !ilsaFrozeMain &&
                        mainEnemy.resistanceUntilEndOfTurn < state.turnNumber &&
                        ilsaSimHand.any { it.abilityId == CardAbilityId.PRISAO_CRISTAL && it.rank.stars >= 2 && it.primaryPhysicalId !in ilsaUsedIds && !it.inTransit } -> {
                        val prisao = ilsaSimHand.filter {
                            it.abilityId == CardAbilityId.PRISAO_CRISTAL && it.rank.stars >= 2 && it.primaryPhysicalId !in ilsaUsedIds && !it.inTransit
                        }.maxBy { it.rank.stars }
                        ilsaUsedIds.add(prisao.primaryPhysicalId)
                        ilsaFrozeMain = true
                        PlannedAction(ActionVerb.PLAY, prisao.primaryPhysicalId, ActionTarget.EnemyTarget(mainEnemy.instanceId))
                    }

                    enemyHasOffensiveIntention && !ilsaFrozeMain && !ilsaUsedVeil &&
                        ilsaSimHand.any { it.abilityId == CardAbilityId.VEU_ESPELHADO && it.primaryPhysicalId !in ilsaUsedIds && !it.inTransit } -> {
                        val veu = ilsaSimHand.filter {
                            it.abilityId == CardAbilityId.VEU_ESPELHADO && it.primaryPhysicalId !in ilsaUsedIds && !it.inTransit
                        }.maxBy { it.rank.stars }
                        ilsaUsedIds.add(veu.primaryPhysicalId)
                        ilsaUsedVeil = true
                        val targetHero = if (veu.rank == CardRank.GOLD) {
                            HeroId.ILSA
                        } else if (!state.rhen.isFallen && (state.rhen.hp <= state.ilsa.hp + 15 || state.rhen.hand.any { it.abilityId == CardAbilityId.POSTURA_LEAO })) {
                            HeroId.RHEN
                        } else {
                            HeroId.ILSA
                        }
                        PlannedAction(ActionVerb.PLAY, veu.primaryPhysicalId, ActionTarget.HeroTarget(targetHero))
                    }

                    else -> {
                        val offensiveCards = ilsaSimHand.filter {
                            it.primaryPhysicalId !in ilsaUsedIds && !it.inTransit &&
                                (it.abilityId == CardAbilityId.PRISAO_CRISTAL ||
                                    it.abilityId == CardAbilityId.PONTE_FLAMEJANTE)
                        }.sortedWith(
                            compareByDescending<HandStack> { stack ->
                                GameEngine.previewCardHitAgainstEnemy(state, HeroId.ILSA, stack, focusEnemy)?.receivedDamage ?: 0
                            }.thenByDescending { it.rank.stars }
                        )
                        val chosen = offensiveCards.firstOrNull()
                        if (chosen != null) {
                            ilsaUsedIds.add(chosen.primaryPhysicalId)
                            PlannedAction(ActionVerb.PLAY, chosen.primaryPhysicalId, ActionTarget.EnemyTarget(focusEnemy.instanceId))
                        } else {
                            PlannedAction.pass()
                        }
                    }
                }
                ilsaPaid.add(act)
            }
        } else {
            repeat(3) { ilsaPaid.add(PlannedAction.pass()) }
        }

        // Build Rhen's tactical plan
        val rhenPaid = mutableListOf<PlannedAction>()
        val rhenUsedIds = mutableSetOf<String>()
        var rhenUsedUlt = false
        var rhenUsedPosture = false

        if (!state.rhen.isFallen) {
            for (slot in 0..2) {
                val act: PlannedAction = when {
                    state.rhen.ultimateState == UltimateState.READY && !rhenUsedUlt &&
                        (bothCanResonateNow || ilsaUsedUlt || state.rhen.ultimateTurnsRemaining <= 1 || mainEnemy.hp <= 90 || state.ilsa.sparks >= 6) -> {
                        rhenUsedUlt = true
                        PlannedAction(ActionVerb.ULTIMATE, null, ActionTarget.EnemyTarget(mainEnemy.instanceId))
                    }

                    enemyHasOffensiveIntention && !ilsaFrozeMain && !rhenUsedPosture &&
                        rhenSimHand.any { it.abilityId == CardAbilityId.POSTURA_LEAO && it.primaryPhysicalId !in rhenUsedIds && !it.inTransit } -> {
                        val postura = rhenSimHand.filter {
                            it.abilityId == CardAbilityId.POSTURA_LEAO && it.primaryPhysicalId !in rhenUsedIds && !it.inTransit
                        }.maxBy { it.rank.stars }
                        rhenUsedIds.add(postura.primaryPhysicalId)
                        rhenUsedPosture = true
                        PlannedAction(ActionVerb.PLAY, postura.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.RHEN))
                    }

                    else -> {
                        val offensiveCards = rhenSimHand.filter {
                            it.primaryPhysicalId !in rhenUsedIds && !it.inTransit &&
                                (it.abilityId == CardAbilityId.CORTE_SOLAR ||
                                    it.abilityId == CardAbilityId.INVESTIDA_RUBRA ||
                                    it.abilityId == CardAbilityId.PONTE_FLAMEJANTE)
                        }.sortedWith(
                            compareByDescending<HandStack> { stack ->
                                val baseHit = GameEngine.previewCardHitAgainstEnemy(state, HeroId.RHEN, stack, focusEnemy)?.receivedDamage ?: 0
                                val scorchBonus = if (stack.abilityId == CardAbilityId.INVESTIDA_RUBRA && focusEnemy.scorchStacks < 4) 6 else 0
                                baseHit + scorchBonus
                            }.thenByDescending { it.rank.stars }
                        )
                        val chosen = offensiveCards.firstOrNull()
                        if (chosen != null) {
                            rhenUsedIds.add(chosen.primaryPhysicalId)
                            PlannedAction(ActionVerb.PLAY, chosen.primaryPhysicalId, ActionTarget.EnemyTarget(focusEnemy.instanceId))
                        } else {
                            PlannedAction.pass()
                        }
                    }
                }
                rhenPaid.add(act)
            }
        } else {
            repeat(3) { rhenPaid.add(PlannedAction.pass()) }
        }

        val rhenPlan = sanitizePlanWithEngineValidation(
            state = state,
            heroId = HeroId.RHEN,
            freeMove = rhenFreeMove,
            paidActions = rhenPaid
        )
        val ilsaPlan = sanitizePlanWithEngineValidation(
            state = state,
            heroId = HeroId.ILSA,
            freeMove = ilsaFreeMove,
            paidActions = ilsaPaid
        )
        return rhenPlan to ilsaPlan
    }

    private fun sanitizePlanWithEngineValidation(
        state: CombatState,
        heroId: HeroId,
        freeMove: PlannedAction?,
        paidActions: List<PlannedAction>
    ): HeroTurnPlan {
        var plan = HeroTurnPlan(heroId = heroId, isConfirmed = true)
        if (freeMove != null) {
            val v = GameEngine.validatePlannedAction(state, heroId, plan, null, freeMove)
            if (v.isValid) {
                plan = plan.copy(freeMove = freeMove)
            }
        }
        val validPaid = mutableListOf<PlannedAction>()
        for (slot in 0..2) {
            val candidate = paidActions.getOrElse(slot) { PlannedAction.pass() }
            val tempPlan = plan.copy(paidActions = validPaid + List(3 - validPaid.size) { PlannedAction.pass() })
            val v = GameEngine.validatePlannedAction(state, heroId, tempPlan, slot, candidate)
            if (v.isValid) {
                validPaid.add(candidate)
            } else {
                validPaid.add(PlannedAction.pass())
            }
        }
        val anyPlayed = validPaid.any { it.verb != ActionVerb.PASS }
        val simHand = GameEngine.preview(state, plan.copy(paidActions = validPaid)).simulatedHandAfterPlan
        val freeDiscard = if (!anyPlayed && simHand.size >= 6) {
            simHand.filter { !it.inTransit }.minByOrNull { it.rank.stars }?.primaryPhysicalId
        } else {
            null
        }
        return plan.copy(paidActions = validPaid, freeDiscardPhysicalCardId = freeDiscard, isConfirmed = true)
    }
}

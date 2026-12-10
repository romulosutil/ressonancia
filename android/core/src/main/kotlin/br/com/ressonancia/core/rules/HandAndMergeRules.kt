package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*

object HandAndMergeRules {

    /**
     * Stabilizes adjacent merges from left to right.
     * After each merge, restarts scan from index 0 until no adjacent pair can merge.
     * Preserves physical card IDs and owners in the left stack.
     */
    fun stabilizeMerges(
        heroId: HeroId,
        hand: List<HandStack>,
        fromDrawOrUninspire: Boolean,
        eventsOut: MutableList<CombatDomainEvent>
    ): Pair<List<HandStack>, Int> {
        val current = hand.toMutableList()
        var mergesCount = 0

        var mergedInPass = true
        while (mergedInPass) {
            mergedInPass = false
            for (i in 0 until current.size - 1) {
                val left = current[i]
                val right = current[i + 1]
                if (left.abilityId == right.abilityId &&
                    left.canMergeAutomatically &&
                    right.canMergeAutomatically
                ) {
                    val newRank = CardRank.fromStars(minOf(3, left.rank.stars + right.rank.stars))
                    val mergedMembers = left.members + right.members
                    val mergedStack = HandStack(
                        abilityId = left.abilityId,
                        cardType = left.cardType,
                        rank = newRank,
                        members = mergedMembers,
                        inspired = false,
                        inTransit = left.inTransit || right.inTransit
                    )
                    current[i] = mergedStack
                    current.removeAt(i + 1)
                    mergesCount++
                    eventsOut.add(
                        CombatDomainEvent.HandMerged(
                            heroId = heroId,
                            abilityId = mergedStack.abilityId,
                            resultingRank = mergedStack.rank,
                            memberIds = mergedStack.members.map { it.id },
                            fromDrawOrUninspire = fromDrawOrUninspire,
                            cardMotion = CardMotion(
                                physicalCardIds = right.members.map { it.id },
                                from = CardMotionEndpoint(CardMotionZone.HAND, heroId, handIndex = i + 1),
                                to = CardMotionEndpoint(CardMotionZone.HAND, heroId, handIndex = i)
                            )
                        )
                    )
                    mergedInPass = true
                    break // Restart scan from index 0
                }
            }
        }

        return current.toList() to mergesCount
    }

    /**
     * Draws one physical card at a time to the right of the hero's hand,
     * resolving merges/cascades after each card drawn before drawing the next,
     * until hand reaches targetPositions or both drawPile and discardPile are empty.
     * Draw merges grant 0 Sparks.
     */
    fun drawToTargetPositions(
        state: CombatState,
        heroId: HeroId,
        eventsOut: MutableList<CombatDomainEvent>,
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): CombatState {
        var currentState = state
        var hero = currentState.hero(heroId)
        if (hero.isFallen) return currentState

        while (hero.hand.size < config.handTargetPositions) {
            if (hero.drawPile.isEmpty()) {
                if (hero.discardPile.isEmpty()) {
                    break
                }
                val (shuffled, nextRng) = DeterministicRng.shuffle(currentState.rng, hero.discardPile)
                hero = hero.copy(drawPile = shuffled, discardPile = emptyList())
                currentState = currentState.copy(rng = nextRng).updateHero(heroId) { hero }
                eventsOut.add(CombatDomainEvent.DeckReshuffled(heroId, shuffled.size))
            }

            val drawnCard = hero.drawPile.first()
            val remainingDraw = hero.drawPile.drop(1)
            val newStack = HandStack(
                abilityId = drawnCard.abilityId,
                cardType = drawnCard.cardType,
                rank = CardRank.BRONZE,
                members = listOf(drawnCard),
                inspired = false,
                inTransit = false
            )
            val (stabilizedHand, mergesTriggered) = stabilizeMerges(
                heroId = heroId,
                hand = hero.hand + newStack,
                fromDrawOrUninspire = true,
                eventsOut = eventsOut
            )
            hero = hero.copy(
                hand = stabilizedHand,
                drawPile = remainingDraw
            )
            currentState = currentState.updateHero(heroId) { hero }
            eventsOut.add(
                CombatDomainEvent.CardDrawn(
                    heroId = heroId,
                    physicalCardId = drawnCard.id,
                    abilityId = drawnCard.abilityId,
                    mergesTriggered = mergesTriggered,
                    cardMotion = CardMotion(
                        physicalCardIds = listOf(drawnCard.id),
                        from = CardMotionEndpoint(CardMotionZone.DRAW_PILE, heroId),
                        to = CardMotionEndpoint(
                            CardMotionZone.HAND,
                            heroId,
                            handIndex = hero.hand.size
                        )
                    )
                )
            )
        }

        return currentState
    }

    /**
     * Returns all physical cards in a stack as individual cards to their respective owners' discard piles.
     * Ranks, Inspired, and In-Transit states are discarded upon leaving the hand.
     */
    fun returnStackToOwnersDiscard(state: CombatState, stack: HandStack): CombatState {
        val members = stack.members
        if (members.isEmpty()) return state
        val firstOwner = members[0].owner
        var singleOwner = true
        for (i in 1 until members.size) {
            if (members[i].owner != firstOwner) {
                singleOwner = false
                break
            }
        }
        if (singleOwner) {
            return state.updateHero(firstOwner) { ownerState ->
                ownerState.copy(discardPile = ownerState.discardPile + members)
            }
        }
        val rhenMembers = ArrayList<PhysicalCard>(members.size)
        val ilsaMembers = ArrayList<PhysicalCard>(members.size)
        for (member in members) {
            when (member.owner) {
                HeroId.RHEN -> rhenMembers.add(member)
                HeroId.ILSA -> ilsaMembers.add(member)
            }
        }
        return state.copy(
            rhen = if (rhenMembers.isEmpty()) state.rhen else state.rhen.copy(discardPile = state.rhen.discardPile + rhenMembers),
            ilsa = if (ilsaMembers.isEmpty()) state.ilsa else state.ilsa.copy(discardPile = state.ilsa.discardPile + ilsaMembers)
        )
    }

    /**
     * Exiles all physical cards in a stack to their respective owners' exile piles, recording the turn number.
     */
    fun exileStack(
        state: CombatState,
        stack: HandStack,
        turnNumber: Int,
        eventsOut: MutableList<CombatDomainEvent>,
        sourceHeroId: HeroId? = null,
        sourceSlotLabel: String? = null
    ): CombatState {
        var currentState = state
        for (member in stack.members) {
            currentState = currentState.updateHero(member.owner) { ownerState ->
                ownerState.copy(
                    exilePile = ownerState.exilePile + ExiledCardRecord(
                        physicalCard = member,
                        exiledAtTurn = turnNumber
                    )
                )
            }
        }
        eventsOut.add(
            CombatDomainEvent.StackExiled(
                heroId = stack.members.first().owner,
                abilityId = stack.abilityId,
                memberIds = stack.members.map { it.id },
                turnNumber = turnNumber,
                cardMotion = if (sourceHeroId != null && sourceSlotLabel != null) {
                    CardMotion(
                        physicalCardIds = stack.members.map { it.id },
                        from = CardMotionEndpoint(CardMotionZone.ACTION_SLOT, sourceHeroId, slotLabel = sourceSlotLabel),
                        to = CardMotionEndpoint(
                            CardMotionZone.EXILE_PILE,
                            heroId = stack.members.map { it.owner }.distinct().singleOrNull()
                        ),
                        destinationOwnerByPhysicalCardId = stack.members.associate { it.id to it.owner }
                    )
                } else null
            )
        )
        return currentState
    }

    /**
     * Grants 1 Spark to heroId if eligible according to §6.2 and §7.2.
     * Refused gains do NOT increment careerSparksGained (so Rhen's Brasa Crescente does not increase).
     */
    fun grantSparkIfEligible(
        state: CombatState,
        heroId: HeroId,
        sourcePt: String,
        eventsOut: MutableList<CombatDomainEvent>,
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): CombatState {
        val hero = state.hero(heroId)
        if (hero.isFallen) {
            eventsOut.add(
                CombatDomainEvent.SparkGainRefused(
                    heroId = heroId,
                    sourcePt = sourcePt,
                    refusedByTurnCap = false,
                    reasonPt = "Herói Caído não recebe Centelhas."
                )
            )
            return state
        }
        if (hero.usedUltimateThisTurn) {
            eventsOut.add(
                CombatDomainEvent.SparkGainRefused(
                    heroId = heroId,
                    sourcePt = sourcePt,
                    refusedByTurnCap = false,
                    reasonPt = "Uso do Supremo bloqueia novos ganhos neste turno."
                )
            )
            return state
        }
        if (hero.ultimateState == UltimateState.READY) {
            eventsOut.add(
                CombatDomainEvent.SparkGainRefused(
                    heroId = heroId,
                    sourcePt = sourcePt,
                    refusedByTurnCap = false,
                    reasonPt = "Supremo pronto não acumula Centelhas excedentes."
                )
            )
            return state
        }
        if (hero.sparksGainedThisTurn >= config.sparkTurnCapPerHero) {
            eventsOut.add(
                CombatDomainEvent.SparkGainRefused(
                    heroId = heroId,
                    sourcePt = sourcePt,
                    refusedByTurnCap = true,
                    reasonPt = "Teto de ${config.sparkTurnCapPerHero} Centelhas no turno atingido."
                )
            )
            return state.updateHero(heroId) {
                it.copy(sparksRefusedByCapThisCombat = it.sparksRefusedByCapThisCombat + 1)
            }
        }
        if (hero.sparks >= config.sparkMeterMax) {
            eventsOut.add(
                CombatDomainEvent.SparkGainRefused(
                    heroId = heroId,
                    sourcePt = sourcePt,
                    refusedByTurnCap = false,
                    reasonPt = "Medidor de Centelhas já atingiu ${config.sparkMeterMax}/${config.sparkMeterMax}."
                )
            )
            return state
        }

        val updatedHero = hero.copy(
            sparks = hero.sparks + 1,
            sparksGainedThisTurn = hero.sparksGainedThisTurn + 1,
            careerSparksGained = hero.careerSparksGained + 1
        )
        eventsOut.add(
            CombatDomainEvent.SparkGained(
                heroId = heroId,
                sourcePt = sourcePt,
                newSparks = updatedHero.sparks,
                careerSparks = updatedHero.careerSparksGained
            )
        )
        return state.updateHero(heroId) { updatedHero }
    }
}

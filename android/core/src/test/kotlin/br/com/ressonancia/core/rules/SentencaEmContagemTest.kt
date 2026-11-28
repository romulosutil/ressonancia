package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.CardDefinition
import br.com.ressonancia.core.content.CardRankSpec
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.effects.EffectOp
import br.com.ressonancia.core.rules.effects.LegacyCardCompiler
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * 0.6.0 Etapa 5, Passo 2: a Sentença em Contagem e a OP-3 golpe adiado (B5.4). Cobre: números por rank e ops compiladas; a marca com os
 * bônus do atacante congelados ao jogar e os do alvo lidos na detonação; o ponto da detonação (começo do fim do turno, na ordem de
 * aplicação, antes do descarte e da transição); alvo morto, dono Caído, derrota já decidida, vitória pela detonação e Fase 2 da Aurora;
 * Estilhaçar do alvo nem usado nem consumido e o próprio aplicado depois; sem reflexão, contra-ataque nem Sincronia; prévia "N no fim do
 * turno" = resolução; alvo inimigo em CardPlayTargets/PlanAssistanceRules; effectId determinístico e efeito uma vez através de salvar e
 * carregar (inclusive na pausa de descarte por excesso).
 */
class SentencaEmContagemTest {
    private val j2 = RulesetCatalogue.rulesetJ2
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private val sentenca = CardAbilityId.SENTENCA_EM_CONTAGEM
    private val numbers = mapOf(CardRank.BRONZE to (10 to false), CardRank.SILVER to (15 to true), CardRank.GOLD to (22 to true))

    // ------------------------------------------------------------------ fixtures

    private var seq = 0

    private fun stack(owner: HeroId, ability: CardAbilityId, rank: CardRank): HandStack {
        val def = RulesetCatalogue.cardDefinition(ability, j2)
        val card = PhysicalCard("${owner.name.lowercase()}_${ability.code}_s${seq++}", owner, ability, def.cardType)
        return HandStack(ability, def.cardType, rank, listOf(card))
    }

    /** A J.2 fight with empty piles, no Guarda and every enemy intention cancelled (the enemies do nothing), unless [enemiesAct]. */
    private fun fight(
        enemies: List<EnemyKind> = listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO),
        rhenHand: List<HandStack> = emptyList(),
        ilsaHand: List<HandStack> = emptyList(),
        overload: Boolean = false,
        enemiesAct: Boolean = false,
        deck: DeckSelection? = null
    ): CombatState {
        val mods = JourneyBalance.modifiersFor(1, emptyList(), 999, 999, eraId = EraCatalogue.FUTURO_VOLTERIA)
        val config = if (overload) JourneyBalance.deriveConfig(j2, mods) else j2
        val base = GameEngine.setupCombat("sc", "a1", 7L, enemies, config = config, deck = deck)
            .let { if (overload) it.copy(modifiers = mods, overloadThisTurn = true) else it }
        return base.copy(
            rhen = base.rhen.copy(hand = rhenHand, drawPile = emptyList(), discardPile = emptyList(), sparks = 0, careerSparksGained = 0),
            ilsa = base.ilsa.copy(hand = ilsaHand, drawPile = emptyList(), discardPile = emptyList(), sparks = 0, careerSparksGained = 0),
            enemies = base.enemies.map {
                val e = it.copy(guard = 0)
                if (enemiesAct) e else e.copy(currentIntention = e.currentIntention.copy(isCancelled = true))
            }
        )
    }

    private fun cfg(s: CombatState): RulesetConfig = RulesetCatalogue.configFor(s)

    /** Plays [stack] of [hero] right now through the engine's one card-play path (no turn, no enemy action). */
    private fun play(s: CombatState, hero: HeroId, stack: HandStack, target: ActionTarget, events: MutableList<CombatDomainEvent> = mutableListOf()): CombatState {
        val config = cfg(s)
        val def = RulesetCatalogue.cardDefinition(stack.abilityId, config)
        val ops = LegacyCardCompiler.compile(def, stack.rank)
        return GameEngine.resolveCardPlayEffect(s, hero, "1", stack.primaryPhysicalId, s.hero(hero).hand.indexOf(stack), stack, def, ops, target, events, config)
    }

    private fun plan(hero: HeroId, vararg actions: PlannedAction) = HeroTurnPlan(hero, paidActions = actions.toList())
    private fun playAction(stack: HandStack, target: ActionTarget) = PlannedAction(ActionVerb.PLAY, stack.primaryPhysicalId, target)
    private fun enemy(s: CombatState, i: Int = 0) = ActionTarget.EnemyTarget(s.enemies[i].instanceId)

    private fun resolve(
        s: CombatState,
        rhen: HeroTurnPlan = HeroTurnPlan(HeroId.RHEN),
        ilsa: HeroTurnPlan = HeroTurnPlan(HeroId.ILSA),
        autoDiscard: Set<HeroId> = setOf(HeroId.RHEN, HeroId.ILSA),
        resultId: String = "sc_${seq++}"
    ): TurnResolutionResult = GameEngine.resolveTurn(s, rhen, ilsa, resultId, autoDiscardExcessForHeroes = autoDiscard, config = cfg(s))

    private fun detonations(events: List<CombatDomainEvent>) = events.filterIsInstance<CombatDomainEvent.DelayedStrikeDetonated>()

    /** The damage event right after each detonation (the delayed hit itself). */
    private fun delayedHits(events: List<CombatDomainEvent>): List<CombatDomainEvent.DamageDealtToEnemy> =
        events.withIndex().filter { it.value is CombatDomainEvent.DelayedStrikeDetonated }.map { (i, _) ->
            events.drop(i + 1).filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().first()
        }

    private fun marks(s: CombatState) = s.enemies.flatMap { it.delayedStrikes }

    // ------------------------------------------------------------------ catálogo e compilador

    @Test fun theCardHasTheNumbersOfTheSection42AndCompilesToOneMark() {
        val def = RulesetCatalogue.cardDefinition(sentenca, j2)
        assertEquals(CardType.CONTROL, def.cardType)
        assertEquals(CardAbilityId.PRISAO_CRISTAL, def.alternativeTo)
        assertEquals(CardRarity.SIGNATURE, def.rarity)
        assertEquals(EraCatalogue.FUTURO_VOLTERIA, def.eraId)
        assertEquals(HeroId.ILSA, CollectionCatalogue.ownerOf(sentenca))
        assertTrue(sentenca in RulesetCatalogue.volteriaAbilities)
        assertEquals(13, RulesetCatalogue.volteriaAbilities.size)
        assertTrue(sentenca in j2.unsoldAbilities && sentenca !in j2.collectibleAbilities)
        assertFalse(CollectionCatalogue.isForSale(sentenca))
        for (config in listOf(RulesetCatalogue.rulesetT1, RulesetCatalogue.rulesetT2, RulesetCatalogue.rulesetJ1) + RulesetCatalogue.candidateRulesets.values.filter { !it.baseKitJ4 })
            assertFalse(config.rulesetVersion, sentenca in RulesetCatalogue.cardsFor(config))
        assertTrue(def.tradeoffTextPt!!.startsWith("Troca: "))
        assertTrue("sinergia sem dígitos", Regex("[0-9]").find(def.synergyPt!!) == null)
        val prisao = RulesetCatalogue.cardDefinition(CardAbilityId.PRISAO_CRISTAL, j2)
        for ((rank, n) in numbers) {
            val spec = def.spec(rank)
            assertEquals(rank.name, n.first, spec.delayedDamage)
            assertEquals(rank.name, n.second, spec.delayedAppliesShatter)
            assertEquals(rank.name, 0, spec.baseDamage)
            assertTrue(rank.name, spec.effectTextPt.contains("No fim do turno, ele sofre ${n.first} de dano"))
            assertEquals(rank.name, listOf(EffectOp.MarkDelayedStrike(n.first, n.second)), LegacyCardCompiler.compile(def, rank).drop(1))
            assertEquals(rank.name, "Announce", LegacyCardCompiler.compile(def, rank).first()::class.simpleName)
            // Not dominated by the Prisão: more damage, only later (and without the Congelar).
            assertTrue(rank.name, spec.delayedDamage > prisao.spec(rank).baseDamage)
        }
    }

    @Test fun theNewFieldsCompileOnlyOnAHitCard() {
        fun spec(f: (CardRankSpec) -> CardRankSpec) = f(CardRankSpec(rank = CardRank.BRONZE, effectTextPt = "x", targetSummaryPt = "1 ação"))
        fun card(type: CardType, s: CardRankSpec) = CardDefinition(CardAbilityId.CORTE_SOLAR, "Sintética", type, "", ranks = mapOf(CardRank.BRONZE to s))
        fun refused(field: String, type: CardType, s: CardRankSpec) {
            try {
                fail("$type com $field compilou: ${LegacyCardCompiler.compile(card(type, s), CardRank.BRONZE)}")
            } catch (e: IllegalArgumentException) {
                assertTrue(e.message, e.message.orEmpty().contains(field))
            }
        }
        refused("delayedDamage", CardType.POSTURE, spec { it.copy(postureDamageReductionPct = 10, delayedDamage = 5) })
        refused("delayedDamage", CardType.GUARD, spec { it.copy(allyGuardGain = 4, delayedDamage = 5) })
        refused("delayedDamage", CardType.INSPIRATION, spec { it.copy(rhenNextAttackBonusFixed = 3, delayedDamage = 5) })
        refused("delayedDamage", CardType.ATTACK, spec { it.copy(baseDamage = 5, hitsAllEnemies = true, delayedDamage = 5) })
        refused("delayedAppliesShatter", CardType.CONTROL, spec { it.copy(baseDamage = 5, delayedAppliesShatter = true) })
        // A card with an immediate hit and a mark (the Corte Silencioso of 0.8): the mark comes after every immediate effect.
        val both = LegacyCardCompiler.compile(card(CardType.ATTACK, spec { it.copy(baseDamage = 4, appliesStun = true, delayedDamage = 8) }), CardRank.BRONZE)
        assertEquals(listOf("Announce", "Damage", "Stun", "MarkDelayedStrike", "ConsumeAttackBonuses"), both.map { it::class.simpleName })
        // The op asks for an enemy target (the Bronze has no immediate damage at all).
        val bronze = LegacyCardCompiler.compile(sentenca, CardRank.BRONZE, j2)
        assertEquals(PlayTargetKind.CHOSEN_ENEMY, CardPlayTargets.kindOf(bronze))
        assertTrue(CardPlayTargets.choosesEnemy(CardPlayTargets.kindOf(sentenca, CardRank.BRONZE, j2)))
    }

    // ------------------------------------------------------------------ a marca

    @Test fun playingMarksTheTargetWithoutImmediateDamageWithADeterministicEffectId() {
        for ((rank, n) in numbers) {
            val st = stack(HeroId.ILSA, sentenca, rank)
            val s0 = fight(ilsaHand = listOf(st))
            val events = mutableListOf<CombatDomainEvent>()
            val s1 = play(s0, HeroId.ILSA, st, enemy(s0, 1), events)
            assertTrue(rank.name, events.none { it is CombatDomainEvent.DamageDealtToEnemy })
            assertEquals(rank.name, s0.enemies.map { it.hp }, s1.enemies.map { it.hp })
            val mark = s1.enemies[1].delayedStrikes.single()
            assertEquals(DelayedStrike("delayed:t1:1:${st.primaryPhysicalId}", HeroId.ILSA, "Sentença em Contagem (${rank.displayName})", n.first,
                appliesShatter = n.second, order = 1, markedOnTurn = 1), mark)
            val marked = events.filterIsInstance<CombatDomainEvent.DelayedStrikeMarked>().single()
            assertEquals(mark.effectId, marked.effectId)
            assertEquals(s0.enemies[1].instanceId, marked.targetEnemyId)
            assertEquals(n.first, marked.baseDamage)
            assertEquals(n.second, marked.appliesShatter)
            // Same fight, same play: the same id.
            assertEquals(mark, play(s0, HeroId.ILSA, st, enemy(s0, 1)).enemies[1].delayedStrikes.single())
        }
    }

    @Test fun eachRankDetonatesItsNumberAtTheEndOfTheTurnAndThenShatters() {
        for ((rank, n) in numbers) {
            val st = stack(HeroId.ILSA, sentenca, rank)
            val s0 = fight(ilsaHand = listOf(st))
            val res = resolve(s0, ilsa = plan(HeroId.ILSA, playAction(st, enemy(s0))))
            val hit = delayedHits(res.events).single()
            assertEquals(rank.name, n.first, hit.rawDamage)
            assertEquals(rank.name, n.first, hit.hpLost)
            assertEquals(rank.name, HeroId.ILSA, hit.sourceHeroId)
            assertFalse(hit.isReaction || hit.isResonance)
            assertEquals(rank.name, s0.enemies[0].hp - n.first, res.nextState.enemies[0].hp)
            assertEquals(rank.name, n.second, res.nextState.enemies[0].hasShatter)
            assertTrue(rank.name, marks(res.nextState).isEmpty())
            // Ordering inside the turn: mark (action), detonation, damage, Estilhaçar, then the next turn starts.
            val kinds = res.events.map { it::class.simpleName }
            val detonated = kinds.indexOf("DelayedStrikeDetonated")
            assertTrue(kinds.indexOf("DelayedStrikeMarked") in 0 until detonated)
            assertTrue(detonated < kinds.indexOf("TurnStarted"))
            if (n.second) {
                val shatter = res.events.indexOfFirst { it is CombatDomainEvent.StatusAppliedToEnemy && it.statusNamePt == "Estilhaçar" }
                assertTrue(rank.name, shatter > res.events.indexOf(hit))
            }
            assertEquals(2, res.nextState.turnNumber)
        }
    }

    /** B5.4: the detonation is the first thing of the end of the turn: Postura and bonuses are still on, Chamuscar not yet decremented. */
    @Test fun theDetonationReadsTheTargetAsItIsAfterTheEnemiesActedAndBeforeTheEndOfTurnExpires() {
        val st = stack(HeroId.ILSA, sentenca, CardRank.BRONZE)
        // Chamuscar with 1 turn left: the decrement of the end of the turn would clear it; the detonation still sees it.
        val s0 = fight(ilsaHand = listOf(st)).let { s ->
            s.copy(enemies = s.enemies.mapIndexed { i, e -> if (i == 0) e.copy(scorchStacks = 2, scorchTurnsRemaining = 1) else e })
        }
        val res = resolve(s0, ilsa = plan(HeroId.ILSA, playAction(st, enemy(s0))))
        assertEquals(12, delayedHits(res.events).single().rawDamage) // 10 × 1,2
        assertEquals(0, res.nextState.enemies[0].scorchStacks)
        // Guarda gained by the enemy in its own action is on the target when the mark detonates.
        val guarded = fight(ilsaHand = listOf(st), enemiesAct = true).let { s ->
            s.copy(enemies = s.enemies.mapIndexed { i, e ->
                if (i == 0) e.copy(currentIntention = EnemyIntention("g", "Escudo", guardGain = 6)) else e.copy(currentIntention = e.currentIntention.copy(isCancelled = true))
            })
        }
        val r2 = resolve(guarded, ilsa = plan(HeroId.ILSA, playAction(st, enemy(guarded))))
        val hit = delayedHits(r2.events).single()
        assertEquals(6, hit.absorbedByGuard)
        assertEquals(4, hit.hpLost)
    }

    // ------------------------------------------------------------------ ordem, alvo morto, vitória

    @Test fun twoMarksDetonateInTheOrderTheyWereAppliedNotInTheOrderOfTheEnemies() {
        val a = stack(HeroId.ILSA, sentenca, CardRank.BRONZE)
        val b = stack(HeroId.ILSA, sentenca, CardRank.SILVER)
        val s0 = fight(ilsaHand = listOf(a, b))
        // Slot 1 marks the enemy on the right, slot 2 the one on the left.
        val res = resolve(s0, ilsa = plan(HeroId.ILSA, playAction(a, enemy(s0, 2)), playAction(b, enemy(s0, 0))))
        val order = detonations(res.events)
        assertEquals(listOf(s0.enemies[2].instanceId, s0.enemies[0].instanceId), order.map { it.targetEnemyId })
        assertEquals(listOf("delayed:t1:1:${a.primaryPhysicalId}", "delayed:t1:2:${b.primaryPhysicalId}"), order.map { it.effectId })
        assertEquals(listOf(10, 15), delayedHits(res.events).map { it.rawDamage })
        // Two marks on the same enemy: both land, in order, and the second sees the first one's Estilhaçar without using it.
        val c = stack(HeroId.ILSA, sentenca, CardRank.SILVER)
        val d = stack(HeroId.ILSA, sentenca, CardRank.BRONZE)
        val s1 = fight(ilsaHand = listOf(c, d))
        val r1 = resolve(s1, ilsa = plan(HeroId.ILSA, playAction(c, enemy(s1, 0)), playAction(d, enemy(s1, 0))))
        assertEquals(listOf(15, 10), delayedHits(r1.events).map { it.rawDamage })
        assertTrue(r1.nextState.enemies[0].hasShatter)
        assertEquals(s1.enemies[0].hp - 25, r1.nextState.enemies[0].hp)
    }

    /**
     * Auditoria: a ordem de uma marca só cresce dentro do turno. Marca 1 no inimigo da esquerda, marca 2 no da direita; o da esquerda
     * morre (e leva a marca 1); a terceira marca, no do meio, é a 3 (não repete a 2 da marca viva) e detona depois da 2, embora o inimigo
     * do meio venha antes do da direita na mesa.
     */
    @Test fun aMarkAppliedAfterAMarkedEnemyDiedNeverRepeatsAnOrderAndDetonatesLast() {
        val s0 = fight()
        fun mark(s: CombatState, enemyIndex: Int, physicalId: String): CombatState {
            val m = DelayedStrikeRules.newMark(s, HeroId.ILSA, CardType.CONTROL, "Sentença em Contagem (Bronze)", 10 + enemyIndex,
                appliesShatter = false, originPhysicalCardId = physicalId, config = j2)
            return DelayedStrikeRules.applyMark(s, s.enemies[enemyIndex].instanceId, m, mutableListOf())
        }
        val two = mark(mark(s0, 0, "ilsa_a"), 2, "ilsa_b")
        assertEquals(2, two.delayedStrikesMarkedThisTurn)
        val killed = DamageAndEffectsRules.applyDamageToEnemy(two, HeroId.RHEN, "teste", s0.enemies[0].instanceId, 999, isAttackCard = true,
            isBridgeCard = false, removesGuardBeforeHit = false, isFixedReactionOrResonance = false, isReaction = false, isResonance = false,
            eventsOut = mutableListOf(), config = j2)
        assertFalse(killed.enemies[0].isAlive)
        assertEquals(listOf(2), marks(killed).map { it.order })
        val three = mark(killed, 1, "ilsa_c")
        val third = three.enemies[1].delayedStrikes.single()
        assertEquals(3, third.order)
        assertEquals("delayed:t1:3:ilsa_c", third.effectId)
        assertEquals(marks(three).size, marks(three).map { it.order }.toSet().size)
        assertEquals(listOf("delayed:t1:2:ilsa_b", "delayed:t1:3:ilsa_c"), DelayedStrikeRules.marksInOrder(three).map { it.second.effectId })
        val events = mutableListOf<CombatDomainEvent>()
        val out = DelayedStrikeRules.detonateAll(three, events, j2)
        assertEquals(listOf(s0.enemies[2].instanceId, s0.enemies[1].instanceId), detonations(events).map { it.targetEnemyId })
        assertEquals(listOf(12, 11), delayedHits(events).map { it.rawDamage })
        // The count goes back to 0 with the turn (never serialized at the default), even when every marked target already died.
        assertEquals(0, out.delayedStrikesMarkedThisTurn)
        assertEquals(0, DelayedStrikeRules.detonateAll(killed.copy(enemies = killed.enemies.map { it.copy(delayedStrikes = emptyList()) }), mutableListOf(), j2)
            .delayedStrikesMarkedThisTurn)
        assertFalse(json.encodeToString(CombatState.serializer(), out).contains("delayedStrikesMarkedThisTurn"))
    }

    @Test fun aDeadTargetLosesItsMarkAndNothingDetonates() {
        val st = stack(HeroId.ILSA, sentenca, CardRank.GOLD)
        val s0 = fight(ilsaHand = listOf(st))
        val marked = play(s0, HeroId.ILSA, st, enemy(s0, 1))
        val events = mutableListOf<CombatDomainEvent>()
        val killed = DamageAndEffectsRules.applyDamageToEnemy(marked, HeroId.RHEN, "teste", s0.enemies[1].instanceId, 999, isAttackCard = true,
            isBridgeCard = false, removesGuardBeforeHit = false, isFixedReactionOrResonance = false, isReaction = false, isResonance = false, eventsOut = events, config = j2)
        assertFalse(killed.enemies[1].isAlive)
        assertTrue("a marca some com o alvo", killed.enemies[1].delayedStrikes.isEmpty())
        val res = resolve(killed)
        assertTrue(detonations(res.events).isEmpty())
        assertEquals(killed.enemies.map { it.hp }, res.nextState.enemies.map { it.hp })
        // In a real turn: Ilsa marks (initiative), Rhen kills the target in the same slot; nothing detonates.
        val impacto = stack(HeroId.RHEN, CardAbilityId.CANHAO_DE_FORJA, CardRank.GOLD)
        val s1 = fight(ilsaHand = listOf(st), rhenHand = listOf(impacto), enemies = listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO))
            .let { s -> s.copy(enemies = s.enemies.map { it.copy(hp = 20) }) }
        val r1 = resolve(s1, rhen = plan(HeroId.RHEN, playAction(impacto, enemy(s1, 0))), ilsa = plan(HeroId.ILSA, playAction(st, enemy(s1, 0))))
        assertTrue(r1.events.any { it is CombatDomainEvent.DelayedStrikeMarked })
        assertFalse(r1.nextState.enemies[0].isAlive)
        assertTrue(detonations(r1.events).isEmpty())
    }

    @Test fun aDetonationThatDefeatsTheLastEnemyWinsTheFightAndTheOtherMarksAreLost() {
        val a = stack(HeroId.ILSA, sentenca, CardRank.BRONZE)
        val b = stack(HeroId.ILSA, sentenca, CardRank.SILVER)
        val s0 = fight(ilsaHand = listOf(a, b), enemies = listOf(EnemyKind.ECO_LOBO)).let { s ->
            s.copy(enemies = s.enemies.map { it.copy(hp = 8) })
        }
        val res = resolve(s0, ilsa = plan(HeroId.ILSA, playAction(a, enemy(s0)), playAction(b, enemy(s0))))
        assertEquals(CombatPhase.VICTORY, res.nextState.phase)
        assertEquals(1, detonations(res.events).size)
        assertTrue(res.events.last() is CombatDomainEvent.CombatEnded && (res.events.last() as CombatDomainEvent.CombatEnded).victory)
        assertTrue(marks(res.nextState).isEmpty())
        // The fight ended in the end of the turn: no transition to the next one (as any victory before step 7).
        assertEquals(1, res.nextState.turnNumber)
        assertTrue(res.events.none { it is CombatDomainEvent.TurnStarted })
    }

    @Test fun aCaidoOwnerStillDetonatesButADefeatDecidedByTheEnemiesDetonatesNothing() {
        val st = stack(HeroId.ILSA, sentenca, CardRank.BRONZE)
        val s0 = fight(ilsaHand = listOf(st))
        val marked = play(s0, HeroId.ILSA, st, enemy(s0))
        val fallenOwner = marked.copy(ilsa = marked.ilsa.copy(hp = 0))
        val res = resolve(fallenOwner)
        assertEquals(1, detonations(res.events).size)
        assertEquals(s0.enemies[0].hp - 10, res.nextState.enemies[0].hp)
        // Rhen at 1 Vida, Ilsa Caída: the wolf's bite ends the fight in defeat during the enemies' actions.
        val doomed = fight(enemiesAct = true).let { s ->
            s.copy(enemies = s.enemies.mapIndexed { i, e ->
                if (i == 1) e.copy(currentIntention = EnemyIntention("m", "Mordida", targetRule = IntentionTargetRule.NONE,
                    damageComponents = listOf(AnnouncedDamageComponent(HeroId.RHEN, 30))))
                else e.copy(currentIntention = e.currentIntention.copy(isCancelled = true))
            })
        }
        val doomedMarked = play(doomed.copy(ilsa = doomed.ilsa.copy(hand = listOf(st))), HeroId.ILSA, st, enemy(doomed))
            .let { it.copy(rhen = it.rhen.copy(hp = 1, guard = 0), ilsa = it.ilsa.copy(hp = 0)) }
        val lost = resolve(doomedMarked)
        assertEquals("pré-condição: derrota nas ações dos inimigos", CombatPhase.DEFEAT, lost.nextState.phase)
        assertTrue(detonations(lost.events).isEmpty())
        assertEquals(doomedMarked.enemies[0].hp, lost.nextState.enemies[0].hp)
    }

    @Test fun aDetonationCanTakeTheAuroraToPhase2ThroughTheCentralFunction() {
        val st = stack(HeroId.ILSA, sentenca, CardRank.BRONZE)
        val s0 = fight(ilsaHand = listOf(st), enemies = listOf(EnemyKind.AURORA_PERPETUA)).let { s ->
            s.copy(enemies = s.enemies.map { it.copy(hp = it.maxHp / 2 + 5) })
        }
        assertFalse(s0.enemies[0].isPhase2)
        val res = resolve(s0, ilsa = plan(HeroId.ILSA, playAction(st, enemy(s0))))
        val phase2 = res.events.indexOfFirst { it is CombatDomainEvent.BossPhase2Entered }
        assertTrue(phase2 > res.events.indexOfFirst { it is CombatDomainEvent.DelayedStrikeDetonated })
        assertTrue(res.nextState.enemies[0].isPhase2)
        assertEquals(s0.enemies[0].maxHp / 2 - 5, res.nextState.enemies[0].hp)
    }

    // ------------------------------------------------------------------ Estilhaçar, reações, Sincronia

    @Test fun itNeitherUsesNorConsumesTheTargetsShatterAndAppliesItsOwnAfterTheHit() {
        val st = stack(HeroId.ILSA, sentenca, CardRank.BRONZE)
        val s0 = fight(ilsaHand = listOf(st)).let { s -> s.copy(enemies = s.enemies.mapIndexed { i, e -> if (i == 0) e.copy(hasShatter = true) else e }) }
        val res = resolve(s0, ilsa = plan(HeroId.ILSA, playAction(st, enemy(s0))))
        assertEquals("sem o +% do Estilhaçar", 10, delayedHits(res.events).single().rawDamage)
        assertTrue("o Estilhaçar do alvo continua para o próximo Ataque", res.nextState.enemies[0].hasShatter)
        // The Prata's own Estilhaçar is for the next Attack card: Rhen's first Attack of the next turn gets it and spends it.
        val prata = stack(HeroId.ILSA, sentenca, CardRank.SILVER)
        val canhao = stack(HeroId.RHEN, CardAbilityId.CANHAO_DE_FORJA, CardRank.BRONZE)
        val s1 = fight(ilsaHand = listOf(prata), rhenHand = listOf(canhao))
        val t1 = resolve(s1, ilsa = plan(HeroId.ILSA, playAction(prata, enemy(s1))))
        assertTrue(t1.nextState.enemies[0].hasShatter)
        val s2 = t1.nextState.copy(enemies = t1.nextState.enemies.map { it.copy(currentIntention = it.currentIntention.copy(isCancelled = true)) },
            rhen = t1.nextState.rhen.copy(hand = listOf(canhao)))
        val t2 = resolve(s2, rhen = plan(HeroId.RHEN, playAction(canhao, enemy(s2))))
        val rhenHit = t2.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().first { it.sourceHeroId == HeroId.RHEN }
        assertEquals(6 * (100 + j2.shatterBonusPct) / 100, rhenHit.rawDamage)
        assertFalse(t2.nextState.enemies[0].hasShatter)
    }

    @Test fun itIsNotADirectHitNoReflectionNoCounterAttackAndNoSync() {
        // The enemies bite Rhen, who has a Véu reflection and a counter-attack; Ilsa's mark detonates after them.
        fun turn(withMark: Boolean): TurnResolutionResult {
            val st = stack(HeroId.ILSA, sentenca, CardRank.GOLD)
            val s0 = fight(ilsaHand = listOf(st), enemiesAct = true, enemies = listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO)).let { s ->
                s.copy(
                    rhen = s.rhen.copy(veilReflection = 5, postureCounterAttack = 6, hasProvoke = true, hp = 200),
                    enemies = s.enemies.map { it.copy(hp = 200, currentIntention = EnemyIntention("m", "Mordida", targetRule = IntentionTargetRule.NONE,
                        damageComponents = listOf(AnnouncedDamageComponent(HeroId.RHEN, 4)))) }
                )
            }
            return resolve(s0, ilsa = if (withMark) plan(HeroId.ILSA, playAction(st, enemy(s0))) else HeroTurnPlan(HeroId.ILSA))
        }
        val with = turn(true)
        val without = turn(false)
        fun reactions(r: TurnResolutionResult) = r.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().filter { it.isReaction }
        assertTrue("pré-condição: houve reação aos golpes inimigos", reactions(without).isNotEmpty())
        assertEquals(reactions(without).map { it.rawDamage to it.targetEnemyId }, reactions(with).map { it.rawDamage to it.targetEnemyId })
        assertEquals(1, with.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().size - without.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().size)
        assertTrue(with.events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>().size == without.events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>().size)

        // Sincronia: a fight with the tracking on; the detonation of Ilsa never counts as "Ilsa hit this enemy".
        val st = stack(HeroId.ILSA, sentenca, CardRank.BRONZE)
        val tracked = fight(ilsaHand = listOf(st), deck = DeckSelection.default().withBridge(CardAbilityId.ALVORADA_DUPLA))
        assertTrue(tracked.syncTracking)
        val marked = play(tracked.copy(ilsa = tracked.ilsa.copy(hand = listOf(st))), HeroId.ILSA, st, enemy(tracked))
        val events = mutableListOf<CombatDomainEvent>()
        val detonated = DelayedStrikeRules.detonateAll(marked, events, j2)
        assertEquals(1, detonations(events).size)
        assertEquals(marked.partnerHitsThisTurn, detonated.partnerHitsThisTurn)
        assertFalse(DamageAndEffectsRules.partnerHitThisTurn(detonated, HeroId.RHEN, tracked.enemies[0].instanceId))
    }

    // ------------------------------------------------------------------ bônus: atacante ao jogar, alvo na detonação

    @Test fun attackerBonusesAreFrozenAtPlayAndTargetOnesReadAtTheDetonation() {
        val st = stack(HeroId.ILSA, sentenca, CardRank.BRONZE)
        val blessed = JourneyBalance.modifiersFor(1, emptyList(), 999, 999).copy(ilsaDamagePct = 20)
        val s0 = fight(ilsaHand = listOf(st)).copy(modifiers = blessed)
        val marked = play(s0, HeroId.ILSA, st, enemy(s0))
        val mark = marked.enemies[0].delayedStrikes.single()
        assertEquals("a bênção de Ilsa congela na marca", 20, mark.frozenOffensivePct)
        assertEquals("Controle: sem parte fixa", 0, mark.frozenFixedBonus)
        // The blessing leaves before the end of the turn: the mark keeps what it froze.
        val events = mutableListOf<CombatDomainEvent>()
        val out = DelayedStrikeRules.detonateAll(marked.copy(modifiers = blessed.copy(ilsaDamagePct = 0)), events, j2)
        assertEquals(12, delayedHits(events).single().rawDamage)
        assertTrue(marks(out).isEmpty())
        // And a mark written without the blessing does not get one that arrives later.
        val plain = play(fight(ilsaHand = listOf(st)), HeroId.ILSA, st, enemy(s0))
        val e2 = mutableListOf<CombatDomainEvent>()
        DelayedStrikeRules.detonateAll(plain.copy(modifiers = blessed), e2, j2)
        assertEquals(10, delayedHits(e2).single().rawDamage)
        // Target side at the detonation: Olhar do Inverno on a target Congelado now.
        val frost = JourneyBalance.modifiersFor(1, emptyList(), 999, 999).copy(frozenTargetIlsaPct = 25, announcePerks = true)
        val frozen = plain.copy(modifiers = frost, enemies = plain.enemies.mapIndexed { i, e -> if (i == 0) e.copy(isControlledThisTurn = true, controlIsFreeze = true) else e })
        val e3 = mutableListOf<CombatDomainEvent>()
        DelayedStrikeRules.detonateAll(frozen, e3, j2)
        assertEquals(12, delayedHits(e3).single().rawDamage) // 10 × 1,25
        assertTrue(e3.any { it is CombatDomainEvent.PerkTriggered && it.perkId == JourneyPerkId.DANO_ILSA })
        // Martelo e Bigorna: Rhen hit first this turn, but the mark neither gets the bonus nor writes the hit order.
        val hammer = JourneyBalance.modifiersFor(1, emptyList(), 999, 999).copy(secondHitSameTargetPct = 30)
        val rhenFirst = plain.copy(modifiers = hammer, perkTriggers = PerkTriggerState(hitsTurn = 1, firstHitterByEnemy = mapOf(plain.enemies[0].instanceId to HeroId.RHEN)))
        val e4 = mutableListOf<CombatDomainEvent>()
        val afterHammer = DelayedStrikeRules.detonateAll(rhenFirst, e4, j2)
        assertEquals(10, delayedHits(e4).single().rawDamage)
        assertEquals(rhenFirst.perkTriggers, afterHammer.perkTriggers)
    }

    // ------------------------------------------------------------------ prévia

    /** Para cada rank, com e sem Sobrecarga (a Sentença não é Ataque e não a recebe): a prévia "N no fim do turno" é a detonação. */
    @Test fun previewSaysNAtTheEndOfTheTurnAndEqualsTheResolution() {
        var checks = 0
        for (overload in listOf(false, true)) for ((rank, n) in numbers) {
            val st = stack(HeroId.ILSA, sentenca, rank)
            val s0 = fight(ilsaHand = listOf(st), overload = overload).let { s ->
                s.copy(enemies = s.enemies.mapIndexed { i, e -> if (i == 0) e.copy(guard = 6, scorchStacks = 1, scorchTurnsRemaining = 2) else e })
            }
            val config = cfg(s0)
            val where = "$rank sobrecarga=$overload"
            val eval = PlanAssistanceRules.evaluateCardOptions(s0, HeroId.ILSA, HeroTurnPlan(HeroId.ILSA), st, config)
            assertTrue(where, eval.canPlay)
            val main = eval.enemyTargetPreviews.single { it.enemyId == s0.enemies[0].instanceId }
            assertEquals(where, 0, main.predictedReceivedDamage)
            val expected = (n.first * (100 + config.scorchPctPerStack)) / 100
            assertEquals(where, expected, main.delayedDamage)
            assertNull(where, main.syncDamage)
            assertTrue(where + ": " + eval.playConsequencePt, eval.playConsequencePt.startsWith("$expected no fim do turno em ${s0.enemies[0].kind.displayName}"))
            assertEquals(where, n.second, eval.playConsequencePt.contains("Estilhaçar"))
            assertFalse(where, main.modifierBreakdownPt.any { it.startsWith("Sobrecarga") })
            val res = resolve(s0, ilsa = plan(HeroId.ILSA, playAction(st, enemy(s0))))
            val hit = delayedHits(res.events).single()
            assertEquals(where, main.delayedDamage, hit.receivedDamage)
            assertEquals(where, expected - 6, hit.hpLost)
            assertEquals(where, GameEngine.previewDelayedStrikeAgainstEnemy(s0, HeroId.ILSA, st, s0.enemies[0], config)!!.receivedDamage, hit.receivedDamage)
            // The plan preview names it too, without an immediate damage number.
            val planPreview = GameEngine.preview(s0, plan(HeroId.ILSA, playAction(st, enemy(s0))), config).actionPreviews.first()
            assertTrue(where, planPreview.isValidInPreview)
            assertNull(where, planPreview.predictedDamage)
            checks++
        }
        assertEquals(6, checks)
        // A card without the op has no delayed value.
        val prisao = stack(HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, CardRank.BRONZE)
        val s = fight(ilsaHand = listOf(prisao))
        assertTrue(PlanAssistanceRules.evaluateCardOptions(s, HeroId.ILSA, HeroTurnPlan(HeroId.ILSA), prisao, j2).enemyTargetPreviews.all { it.delayedDamage == null })
        assertNull(GameEngine.previewDelayedStrikeAgainstEnemy(s, HeroId.ILSA, prisao, s.enemies[0], j2))
    }

    // ------------------------------------------------------------------ uma vez: salvar e carregar, pausa de descarte

    @Test fun savingAndLoadingBetweenPlayAndDetonationResolvesItOnce() {
        val st = stack(HeroId.ILSA, sentenca, CardRank.SILVER)
        val s0 = fight(ilsaHand = listOf(st))
        val marked = play(s0, HeroId.ILSA, st, enemy(s0))
        val text = json.encodeToString(CombatState.serializer(), marked)
        assertTrue(text.contains("delayedStrikes"))
        val loaded = json.decodeFromString(CombatState.serializer(), text)
        assertEquals(marked, loaded)
        val res = resolve(loaded, resultId = "turno_1")
        assertEquals(1, detonations(res.events).size)
        assertEquals(s0.enemies[0].hp - 15, res.nextState.enemies[0].hp)
        // The same command again (a retry or a reload that replays it): nothing.
        val again = GameEngine.resolveTurn(res.nextState, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "turno_1", config = j2)
        assertTrue(again.events.isEmpty())
        // The state after the detonation carries no mark, so a reloaded fight never detonates it again.
        val after = json.decodeFromString(CombatState.serializer(), json.encodeToString(CombatState.serializer(), res.nextState))
        assertFalse(json.encodeToString(CombatState.serializer(), res.nextState).contains("delayedStrikes"))
        val next = resolve(after.copy(enemies = after.enemies.map { it.copy(currentIntention = it.currentIntention.copy(isCancelled = true)) }))
        assertTrue(detonations(next.events).isEmpty())
        assertEquals(after.enemies[0].hp, next.nextState.enemies[0].hp)
        // A fight without the card never writes the field.
        assertFalse(json.encodeToString(CombatState.serializer(), resolve(fight()).nextState).contains("delayedStrikes"))
    }

    @Test fun theExcessDiscardPauseComesAfterTheDetonationAndTheResumeNeverRepeatsIt() {
        val st = stack(HeroId.ILSA, sentenca, CardRank.BRONZE)
        val others = listOf(CardAbilityId.PRISAO_CRISTAL, CardAbilityId.ELO_INSPIRACAO, CardAbilityId.VEU_ESPELHADO, CardAbilityId.LANCA_DE_CRISTAL,
            CardAbilityId.NEVASCA_FINA, CardAbilityId.GEADA_PROTETORA, CardAbilityId.RUNA_DA_FISSURA).map { stack(HeroId.ILSA, it, CardRank.BRONZE) }
        val s0 = fight(ilsaHand = listOf(st) + others)
        val res = resolve(s0, ilsa = plan(HeroId.ILSA, playAction(st, enemy(s0))), autoDiscard = emptySet())
        assertEquals(CombatPhase.AWAITING_EXCESS_DISCARD, res.nextState.phase)
        assertEquals(HeroId.ILSA, res.nextState.pendingExcessDiscardHero)
        assertEquals(1, detonations(res.events).size)
        val hpAfter = s0.enemies[0].hp - 10
        assertEquals(hpAfter, res.nextState.enemies[0].hp)
        assertTrue(marks(res.nextState).isEmpty())
        // The app is closed and reopened at the pause, then the player discards: the turn completes without a second detonation.
        val reloaded = json.decodeFromString(CombatState.serializer(), json.encodeToString(CombatState.serializer(), res.nextState))
        val resumed = GameEngine.resolveMandatoryExcessDiscard(reloaded, HeroId.ILSA, others.last().primaryPhysicalId, "descarte_1", j2)
        assertEquals(CombatPhase.PLANNING, resumed.nextState.phase)
        assertEquals(2, resumed.nextState.turnNumber)
        assertTrue(detonations(resumed.events).isEmpty())
        assertEquals(hpAfter, resumed.nextState.enemies[0].hp)
    }

    @Test fun theBotPlaysAFightWithTheSentencaWithoutBreakingAnything() {
        val sel = DeckSelection(mapOf(HeroId.RHEN to CollectionCatalogue.baseAbilities(HeroId.RHEN),
            HeroId.ILSA to listOf(sentenca, CardAbilityId.ELO_INSPIRACAO, CardAbilityId.VEU_ESPELHADO)), CardAbilityId.PONTE_FLAMEJANTE)
        var detonated = 0
        for (seed in 1L..8L) {
            var s = GameEngine.setupCombat("bot$seed", "a", seed, listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO), config = j2, deck = sel)
            var turns = 0
            while (s.phase == CombatPhase.PLANNING && turns < 40) {
                val public = s.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
                val rhenPlan = br.com.ressonancia.core.bot.BotPlanner.plan(public, HeroId.RHEN, config = j2)
                // Ilsa plays every Sentença she holds on the first living enemy (the bot's own choice for it is Passo 3).
                val ilsaHand = public.ilsa.hand.filter { it.abilityId == sentenca && !it.inTransit }.take(3)
                val ilsaPlan = if (ilsaHand.isNotEmpty() && !public.ilsa.isFallen) {
                    val target = ActionTarget.EnemyTarget(public.enemies.first { it.isAlive }.instanceId)
                    HeroTurnPlan(HeroId.ILSA, paidActions = ilsaHand.map { playAction(it, target) })
                } else br.com.ressonancia.core.bot.BotPlanner.plan(public, HeroId.ILSA, config = j2)
                val r = GameEngine.resolveTurn(public, rhenPlan, ilsaPlan, "b${turns++}", autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = j2)
                detonated += detonations(r.events).size
                // Every mark of a turn is resolved within it.
                assertTrue(r.nextState.phase != CombatPhase.PLANNING || marks(r.nextState).isEmpty())
                s = r.nextState
            }
        }
        assertTrue("detonações: $detonated", detonated > 3)
    }

    @Test fun marksAreEmptyAndTheEffectIdFormatIsStable() {
        assertEquals("delayed:t3:2:ilsa_x", DelayedStrikeRules.effectIdOf(3, 2, "ilsa_x"))
        val s = fight()
        assertTrue(DelayedStrikeRules.marksInOrder(s).isEmpty())
        val events = mutableListOf<CombatDomainEvent>()
        assertEquals(s, DelayedStrikeRules.detonateAll(s, events, j2))
        assertTrue(events.isEmpty())
        assertNotNull(RulesetCatalogue.cardDefinition(sentenca, j2).supplementaryRulePt)
    }
}

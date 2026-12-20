package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyConsequence
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.content.withEncounters
import br.com.ressonancia.core.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lutas do 5.0-J.5 montadas com o motor real: mãos e Vida trocadas, o resto (revelação, ciclo, config do nível) vem das regras. */
internal object DuoBreakFixtures {
    val j5: RulesetConfig = RulesetCatalogue.rulesetJ5
    private var seq = 0

    fun stack(hero: HeroId, id: CardAbilityId, rank: CardRank = CardRank.BRONZE): HandStack {
        val type = RulesetCatalogue.cardDefinition(id, j5).cardType
        return HandStack(id, type, rank, listOf(PhysicalCard("${hero.name.lowercase()}_${id.code}_db${seq++}", hero, id, type)))
    }

    fun forja(rank: CardRank = CardRank.BRONZE) = stack(HeroId.RHEN, CardAbilityId.GOLPE_DE_FORJA, rank)
    fun agulha(rank: CardRank = CardRank.BRONZE) = stack(HeroId.ILSA, CardAbilityId.AGULHA_DE_CRISTAL, rank)

    /** Os inimigos da luta [combatKey] de Solvarra no 5.0-J.5. */
    fun encounter(combatKey: String): List<EnemyKind> = JourneyCatalogue.world1.acts
        .map { it.withEncounters(j5.duoBreak!!.encounters) }
        .flatMap { it.options }.flatMap { it.consequences }.filterIsInstance<JourneyConsequence.Combat>()
        .first { it.combatKey == combatKey }.enemies

    fun fight(
        enemies: List<EnemyKind>,
        level: Int = 1,
        openingCharge: Int = 0,
        rhenHp: Int = 5000,
        ilsaHp: Int = 4000,
        ruleset: RulesetConfig = j5
    ): CombatState {
        val mods = JourneyBalance.modifiersFor(level, emptyList(), rhenHp, ilsaHp)
        val base = GameEngine.setupCombat("duo_break", "a1", 77L, enemies, bossOpeningCharge = openingCharge,
            config = JourneyBalance.deriveConfig(ruleset, mods)).copy(modifiers = mods)
        return base.copy(
            rhen = base.rhen.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList()),
            ilsa = base.ilsa.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList())
        )
    }

    fun pass(state: CombatState): TurnResolutionResult =
        GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "t${state.turnNumber}")

    /** Vila do nível [level] no turno do primeiro Chamado (turno 2). */
    fun calling(level: Int = 1, enemies: List<EnemyKind> = listOf(EnemyKind.LOBO_ALFA, EnemyKind.ECO_LOBO)): CombatState {
        val state = pass(fight(enemies, level)).nextState
        check(state.alpha().currentIntention.intentionId == "lobo_alfa_chamado")
        return state
    }

    /** [boss] com o Especial anunciado no turno 2 (Vida trocada antes do anúncio, para cair na fase certa). */
    fun special(boss: EnemyKind, level: Int, hp: Int? = null): CombatState {
        val s = fight(listOf(boss), level, openingCharge = 2)
        val state = pass(if (hp == null) s else s.copy(enemies = s.enemies.map { it.copy(hp = hp) })).nextState
        check(state.enemies.single().currentIntention.isSpecial)
        return state
    }

    fun CombatState.alpha(): EnemyCombatState = enemies.first { it.kind == EnemyKind.LOBO_ALFA }
    fun CombatState.enemy(id: String): EnemyCombatState = enemies.first { it.instanceId == id }
    fun CombatState.edit(id: String, f: (EnemyCombatState) -> EnemyCombatState): CombatState =
        copy(enemies = enemies.map { if (it.instanceId == id) f(it) else it })

    /** O mesmo executor da resolução, uma carta de cada vez: [stack] entra sozinha na mão de [hero] e é jogada em [targetId]. */
    fun CombatState.play(hero: HeroId, stack: HandStack, targetId: String): BotSimulationStep =
        GameEngine.simulateOwnActionWithEventsForBot(updateHero(hero) { it.copy(hand = listOf(stack)) }, hero, "1",
            PlannedAction(ActionVerb.PLAY, stack.primaryPhysicalId, ActionTarget.EnemyTarget(targetId)), RulesetCatalogue.configFor(this))

    fun CombatState.ultimate(hero: HeroId, targetId: String): BotSimulationStep =
        GameEngine.simulateOwnActionWithEventsForBot(updateHero(hero) { it.copy(ultimateState = UltimateState.READY, ultimateTurnsRemaining = 2) },
            hero, "1", PlannedAction(ActionVerb.ULTIMATE, null, ActionTarget.EnemyTarget(targetId)), RulesetCatalogue.configFor(this))

    /** [rhen] golpes de Rhen e depois [ilsa] de Ilsa no inimigo [id]. */
    fun CombatState.hits(id: String, rhen: Int, ilsa: Int): BotSimulationStep {
        val events = mutableListOf<CombatDomainEvent>()
        var s = this
        repeat(rhen) { val r = s.play(HeroId.RHEN, forja(), id); s = r.state; events += r.events }
        repeat(ilsa) { val r = s.play(HeroId.ILSA, agulha(), id); s = r.state; events += r.events }
        return BotSimulationStep(s, events)
    }

    fun enemyTurn(state: CombatState): List<CombatDomainEvent> =
        mutableListOf<CombatDomainEvent>().also { EnemyRules.resolveEnemyActions(state, it) }

    fun List<CombatDomainEvent>.breaks() = filterIsInstance<CombatDomainEvent.EnemyBlowBroken>()
    fun List<CombatDomainEvent>.blows() = filterIsInstance<CombatDomainEvent.DamageDealtToHero>()
}

class DuoBreakRulesTest {
    private val f = DuoBreakFixtures

    @Test
    fun oneHitFromEachHeroBreaksThresholdTwo() = with(f) {
        val s0 = calling()
        val alpha = s0.alpha().instanceId
        assertEquals(alpha, DuoBreakRules.chargedEnemy(s0)!!.instanceId)
        assertEquals(BreakProgress(2, 0, mapOf(HeroId.RHEN to 0, HeroId.ILSA to 0), broken = false, available = true), DuoBreakRules.progress(s0, alpha))

        val first = s0.play(HeroId.RHEN, forja(), alpha)
        assertTrue(first.events.breaks().isEmpty())
        assertFalse(first.state.alpha().currentIntention.isCancelled)

        val second = first.state.play(HeroId.ILSA, agulha(), alpha)
        val ev = second.events.breaks().single()
        assertEquals(alpha, ev.enemyId)
        assertEquals("Chamado da Matilha", ev.intentionTitlePt)
        assertEquals(HeroId.ILSA, ev.finishingHeroId)
        assertFalse(ev.isSpecial)
        assertEquals(listOf("eco_lobo_2"), ev.dispersedEnemyIds)
        assertTrue(second.state.alpha().currentIntention.isCancelled)
        assertTrue(second.state.alpha().hasShatter)
        assertTrue(DuoBreakRules.progress(second.state, alpha)!!.broken)
        assertTrue(enemyTurn(second.state).blows().isEmpty())
        // A prévia da carta que completa a contagem e a resolução inteira usam a mesma regra.
        val rhenCard = forja(); val ilsaCard = agulha()
        val ready = s0.copy(rhen = s0.rhen.copy(hand = listOf(rhenCard)), ilsa = s0.ilsa.copy(hand = listOf(ilsaCard)))
        fun plan(h: HeroId, c: HandStack) = HeroTurnPlan(h, paidActions = listOf(PlannedAction(ActionVerb.PLAY, c.primaryPhysicalId, ActionTarget.EnemyTarget(alpha))))
        val turn = GameEngine.resolveTurn(ready, plan(HeroId.RHEN, rhenCard), plan(HeroId.ILSA, ilsaCard), "full")
        assertEquals(1, turn.events.breaks().size)
        assertTrue(turn.events.blows().isEmpty())
        assertTrue(turn.causeAndEffectSteps.any { it.targetEnemyId == alpha && it.causeTitlePt.contains("Chamado da Matilha") })
        assertTrue(turn.headlineSummariesPt.any { it.contains("quebr") })
    }

    @Test
    fun sameHeroAloneNeverBreaks() = with(f) {
        val s = calling(); val id = s.alpha().instanceId
        val r = s.hits(id, rhen = 3, ilsa = 0)
        assertTrue(r.events.breaks().isEmpty())
        assertFalse(r.state.alpha().currentIntention.isCancelled)
        assertEquals(3, DuoBreakRules.progress(r.state, id)!!.hits)
        assertEquals(mapOf(HeroId.RHEN to 3, HeroId.ILSA to 0), DuoBreakRules.progress(r.state, id)!!.byHero)
    }

    @Test
    fun guardAbsorbedHitCounts() = with(f) {
        val s = calling(); val id = s.alpha().instanceId
        val r = s.edit(id) { it.copy(guard = 500) }.hits(id, 1, 1)
        assertEquals(s.alpha().hp, r.state.alpha().hp)
        assertEquals(1, r.events.breaks().size)
    }

    @Test
    fun reflectionResonanceAndDelayedStrikeDoNotCount() = with(f) {
        // Reflexão e contra-ataque, na vez dos inimigos.
        val s = calling(); val id = s.alpha().instanceId
        val guarded = s.copy(
            rhen = s.rhen.copy(veilReflection = 5, postureCounterAttack = 5),
            ilsa = s.ilsa.copy(veilReflection = 5, postureCounterAttack = 5)
        )
        val events = mutableListOf<CombatDomainEvent>()
        val after = EnemyRules.resolveEnemyActions(guarded, events)
        assertTrue(events.any { it is CombatDomainEvent.DamageDealtToEnemy && it.isReaction })
        assertEquals(s.duoBreak, after.duoBreak)
        assertTrue(after.duoBreak.hits.isEmpty() && after.duoBreak.pendingEnemyIds.isEmpty())

        // Golpe adiado: nem a marca nem a detonação contam.
        val marked = s.play(HeroId.RHEN, stack(HeroId.RHEN, CardAbilityId.ONDA_DO_SOL_NASCENTE), id).state
        assertTrue(marked.alpha().delayedStrikes.isNotEmpty())
        val boom = mutableListOf<CombatDomainEvent>()
        val detonated = DelayedStrikeRules.detonateAll(marked, boom, RulesetCatalogue.configFor(marked))
        assertTrue(boom.any { it is CombatDomainEvent.DamageDealtToEnemy })
        assertEquals(0, DuoBreakRules.progress(detonated, id)!!.hits)

        // Ressonância: dois Supremos contam 2; o terceiro golpe, da Ressonância, não fecha a Quebra 3.
        val big = calling(2).let { c -> c.copy(enemies = c.enemies.map { it.copy(hp = 900, maxHp = 900) }) }
        assertEquals(3, DuoBreakRules.progress(big, id)!!.threshold)
        val u1 = big.ultimate(HeroId.RHEN, id)
        val u2 = u1.state.ultimate(HeroId.ILSA, id)
        assertTrue(u2.events.any { it is CombatDomainEvent.DoubleResonanceTriggered && it.targetEnemyId == id })
        assertEquals(2, DuoBreakRules.progress(u2.state, id)!!.hits)
        assertTrue((u1.events + u2.events).breaks().isEmpty())
    }

    @Test
    fun multiHitCardCountsOnce() = with(f) {
        val s = calling(); val id = s.alpha().instanceId
        val r = s.play(HeroId.RHEN, stack(HeroId.RHEN, CardAbilityId.GATILHO_CONTINUO), id)
        assertEquals(1, DuoBreakRules.progress(r.state, id)!!.hits)
    }

    @Test
    fun areaCardCountsOncePerEnemy() = with(f) {
        val s = calling(2, encounter("caravana")); val id = s.alpha().instanceId
        val r = s.play(HeroId.ILSA, stack(HeroId.ILSA, CardAbilityId.NEVASCA_DE_DIAMANTES), id)
        assertEquals(s.enemies.map { BreakHit(HeroId.ILSA, it.instanceId, 1) }.toSet(), r.state.duoBreak.hits.toSet())
        assertTrue(r.state.duoBreak.pendingEnemyIds.isEmpty())
    }

    @Test
    fun ultimateCounts() = with(f) {
        val s = calling(); val id = s.alpha().instanceId
        val ult = s.ultimate(HeroId.RHEN, id)
        assertEquals(1, DuoBreakRules.progress(ult.state, id)!!.hits)
        assertEquals(1, ult.state.play(HeroId.ILSA, agulha(), id).events.breaks().size)
    }

    @Test
    fun finishingCardDoesNotGetItsOwnShatterButNextAttackDoes() = with(f) {
        val s = calling(); val id = s.alpha().instanceId
        fun BotSimulationStep.damage() = events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single().receivedDamage
        val one = s.play(HeroId.ILSA, agulha(), id)
        val finishing = one.state.play(HeroId.RHEN, forja(), id)
        assertEquals(1, finishing.events.breaks().size)
        assertEquals(s.play(HeroId.RHEN, forja(), id).damage(), finishing.damage())
        val next = finishing.state.play(HeroId.ILSA, agulha(), id)
        val bonus = RulesetCatalogue.configFor(s).shatterBonusPct
        assertEquals(one.damage() * (100 + bonus) / 100, next.damage())
        assertFalse(next.state.alpha().hasShatter)
    }

    private fun specialBlow(s: CombatState, rhen: Int, ilsa: Int): List<Int> = with(f) {
        val id = s.enemies.single().instanceId
        val r = s.hits(id, rhen, ilsa)
        val ev = r.events.breaks().single()
        assertTrue(ev.isSpecial)
        assertTrue(ev.dispersedEnemyIds.isEmpty())
        assertFalse(r.state.enemies.single().currentIntention.isCancelled)
        assertEquals(s.enemies.single().charge, r.state.enemies.single().charge)
        assertTrue(r.state.enemies.single().hasShatter)
        enemyTurn(r.state).blows().map { it.receivedDamage }
    }

    @Test
    fun specialLosesFortyPercentAndKeepsCharge() = with(f) {
        val phase1 = special(EnemyKind.KAEL, 5)
        assertEquals(5, DuoBreakRules.progress(phase1, phase1.enemies.single().instanceId)!!.threshold)
        assertEquals(listOf(30, 13), enemyTurn(phase1).blows().map { it.receivedDamage })
        assertEquals(listOf(18, 7), specialBlow(phase1, 3, 2))
        val phase2 = special(EnemyKind.KAEL, 5, hp = 300)
        assertEquals(listOf(37, 19), enemyTurn(phase2).blows().map { it.receivedDamage })
        assertEquals(listOf(22, 11), specialBlow(phase2, 2, 3))
        val mark = special(EnemyKind.SENTINELA_ANCESTRAL, 4)
        assertEquals(3, DuoBreakRules.progress(mark, mark.enemies.single().instanceId)!!.threshold)
        assertEquals(listOf(30, 15), enemyTurn(mark).blows().map { it.receivedDamage })
        assertEquals(listOf(18, 9), specialBlow(mark, 2, 1))
    }

    @Test
    fun breakAndRewriteDestinyNeverExceedFortyPercent() = with(f) {
        val s = special(EnemyKind.KAEL, 5); val id = s.enemies.single().instanceId
        val breakThenUltimate = s.hits(id, 3, 2).state.ultimate(HeroId.ILSA, id).state
        val hitsThenUltimate = s.hits(id, 3, 1).state.ultimate(HeroId.ILSA, id)
        assertEquals(1, hitsThenUltimate.events.breaks().size)
        for (state in listOf(breakThenUltimate, hitsThenUltimate.state)) {
            assertEquals(2, state.enemies.single().specialMitigationPoints)
            assertEquals(1, state.enemies.single().charge)
            assertEquals(listOf(18, 7), enemyTurn(state).blows().map { it.receivedDamage })
        }
    }

    @Test
    fun frozenAlphaBrokenStillDisperses() = with(f) {
        val s = calling(); val id = s.alpha().instanceId
        val frozen = s.play(HeroId.ILSA, agulha(CardRank.GOLD), id).state
        assertTrue(frozen.alpha().isControlledThisTurn)
        assertFalse(frozen.enemy("eco_lobo_2").currentIntention.isCancelled)
        val broken = frozen.play(HeroId.RHEN, forja(), id)
        assertEquals(listOf("eco_lobo_2"), broken.events.breaks().single().dispersedEnemyIds)
        assertTrue(enemyTurn(broken.state).blows().isEmpty())
    }

    @Test
    fun frozenBossBrokenOnlyGetsShatter() = with(f) {
        val s = special(EnemyKind.KAEL, 5); val id = s.enemies.single().instanceId
        val frozen = DamageAndEffectsRules.applyControlToEnemy(s, id, false, "Congelar", mutableListOf()).first
        val broken = frozen.hits(id, 3, 2)
        assertTrue("não havia golpe para enfraquecer", broken.events.breaks().single().wasAlreadyCancelled)
        val kael = broken.state.enemies.single()
        assertEquals(0, kael.specialMitigationPoints)
        assertEquals(frozen.enemies.single().charge, kael.charge)
        assertTrue(kael.hasShatter)
        assertTrue(enemyTurn(broken.state).blows().isEmpty())
    }

    @Test
    fun breakIgnoresAndDoesNotGrantResistance() = with(f) {
        val s = calling(); val id = s.alpha().instanceId
        val resistant = s.edit(id) { it.copy(resistanceUntilEndOfTurn = 9) }.hits(id, 1, 1)
        assertEquals(1, resistant.events.breaks().size)
        assertTrue(resistant.state.alpha().currentIntention.isCancelled)
        assertEquals(9, resistant.state.alpha().resistanceUntilEndOfTurn)
        val plain = s.hits(id, 1, 1).state.alpha()
        assertEquals(0, plain.resistanceUntilEndOfTurn)
        assertFalse(plain.isControlledThisTurn)
    }

    @Test
    fun fallenHeroDisablesBreak() = with(f) {
        val s = calling().let { it.copy(ilsa = it.ilsa.copy(hp = 0)) }; val id = s.alpha().instanceId
        assertFalse(DuoBreakRules.progress(s, id)!!.available)
        val r = s.hits(id, 3, 0)
        assertTrue(r.events.breaks().isEmpty())
        assertFalse(r.state.alpha().currentIntention.isCancelled)
    }

    @Test
    fun noBreakWhenHeroFallsMidTurn() = with(f) {
        val s = calling(); val id = s.alpha().instanceId
        val ilsaHit = s.hits(id, 0, 1).state
        val fallen = ilsaHit.copy(ilsa = ilsaHit.ilsa.copy(hp = 0))
        val r = fallen.hits(id, 1, 0)
        assertEquals(2, DuoBreakRules.progress(r.state, id)!!.hits)
        assertTrue(r.events.breaks().isEmpty())
        // E o turno segue até o fim: quem ficou de pé leva os golpes redirecionados.
        val end = pass(r.state)
        assertEquals(3, end.nextState.turnNumber)
        assertEquals(CombatPhase.PLANNING, end.nextState.phase)
        assertEquals(setOf(HeroId.RHEN), end.events.blows().map { it.targetHeroId }.toSet())
    }

    @Test
    fun breaksOncePerTurn() = with(f) {
        val s = calling().let { it.edit(it.alpha().instanceId) { a -> a.copy(hp = 900, maxHp = 900) } }; val id = s.alpha().instanceId
        val r = s.hits(id, 3, 3)
        assertEquals(1, r.events.breaks().size)
        assertEquals(6, DuoBreakRules.progress(r.state, id)!!.hits)
    }

    @Test
    fun countResetsNextTurn() = with(f) {
        val s = calling(); val id = s.alpha().instanceId
        val next = pass(s.hits(id, 1, 0).state).nextState
        assertEquals(DuoBreakState(turnNumber = 3), next.duoBreak)
        assertNull("a Mordida não é carregada", DuoBreakRules.progress(next, id))
        assertNull(DuoBreakRules.chargedEnemy(next))
        // Uma contagem de outro turno lê como vazia.
        assertNotNull(DuoBreakRules.progress(s, id))
        val stale = s.copy(duoBreak = s.duoBreak.copy(turnNumber = 1))
        assertNull(DuoBreakRules.progress(stale, id))
        assertNull(DuoBreakRules.callerOf(stale, "eco_lobo_2"))
    }
}

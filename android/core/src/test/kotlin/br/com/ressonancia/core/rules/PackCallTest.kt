package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Chamado da Matilha e Cobrir (5.0-J.5, §3 do contrato da Quebra em Dupla). */
class PackCallTest {
    private val f = DuoBreakFixtures

    private fun caravanCall() = f.calling(2, f.encounter("caravana"))

    @Test
    fun packCallTurns() = with(f) {
        var s = fight(encounter("caravana"), 2)
        val calls = mutableListOf<Int>()
        while (s.turnNumber <= 9) {
            val turn = s.turnNumber
            val call = s.alpha().currentIntention
            if (call.intentionId == "lobo_alfa_chamado") {
                calls += turn
                assertEquals("Chamado da Matilha", call.titlePt)
                assertEquals(3, DuoBreakRules.progress(s, s.alpha().instanceId)!!.threshold)
                val pack = s.enemies.drop(1)
                assertTrue(pack.all { it.currentIntention.intentionId == "matilha_resposta" && DuoBreakRules.callerOf(s, it.instanceId) == s.alpha().instanceId })
            }
            val r = pass(s)
            if (turn == 2) assertEquals(List(3) { HeroId.ILSA to 15 }, r.events.blows().map { it.targetHeroId to it.receivedDamage })
            if (turn == 5) assertEquals(listOf(HeroId.ILSA to 15, HeroId.ILSA to 20, HeroId.ILSA to 20), r.events.blows().map { it.targetHeroId to it.receivedDamage })
            s = r.nextState
        }
        assertEquals(listOf(2, 5, 8), calls)
    }

    @Test
    fun respondersKeepTheirCycle() = with(f) {
        val t1 = fight(encounter("caravana"), 2)
        val t2 = pass(t1).nextState
        assertEquals(t1.enemies.drop(1).map { it.cycleStep }, t2.enemies.drop(1).map { it.cycleStep })
        val t3 = pass(t2).nextState
        // O mesmo que teriam feito no turno 2 se ninguém tivesse chamado.
        val cfg = RulesetCatalogue.configFor(t1)
        for (wolf in t1.enemies.drop(1)) {
            val expected = EnemyRules.revealNextIntention(wolf, t3.rhen, t3.ilsa, t3.initiative, 3, t3.rng, cfg).first
            assertEquals(expected.currentIntention, t3.enemy(wolf.instanceId).currentIntention)
            assertEquals(expected.cycleStep, t3.enemy(wolf.instanceId).cycleStep)
        }
        assertFalse(t3.enemies.any { DuoBreakRules.callerOf(t3, it.instanceId) != null })
    }

    @Test
    fun killingAlphaDisperses() = with(f) {
        val s = caravanCall().let { it.edit(it.alpha().instanceId) { a -> a.copy(hp = 5) } }
        val id = s.alpha().instanceId
        val single = s.play(HeroId.RHEN, forja(), id)
        assertFalse(single.state.alpha().isAlive)
        assertTrue("derrubar não é quebrar", single.events.breaks().isEmpty())
        assertEquals(CombatDomainEvent.PackDispersed(id, HeroId.RHEN, listOf("eco_lobo_2", "eco_lobo_3")),
            single.events.filterIsInstance<CombatDomainEvent.PackDispersed>().single())
        assertTrue(enemyTurn(single.state).blows().isEmpty())
        // Carta de área: derruba o Alfa e acerta os aliados na mesma ação.
        val area = s.play(HeroId.ILSA, stack(HeroId.ILSA, CardAbilityId.NEVASCA_DE_DIAMANTES), id)
        assertFalse(area.state.alpha().isAlive)
        assertTrue(area.state.enemies.drop(1).all { it.isAlive && it.currentIntention.isCancelled })
        assertTrue(enemyTurn(area.state).blows().isEmpty())
        // No turno seguinte a matilha sem líder volta ao próprio ciclo.
        val next = pass(single.state).nextState
        assertTrue(next.enemies.drop(1).all { it.currentIntention.intentionId.startsWith("eco_lobo_") && !it.currentIntention.isCancelled })
    }

    /** A Ressonância Dupla não conta para a quebra, mas pode derrubar o Alfa numa ação cujo acerto foi em outro inimigo. */
    @Test
    fun alphaKilledByDamageThatDoesNotCountStillDisperses() = with(f) {
        val s = caravanCall()
        val config = RulesetCatalogue.configFor(s)
        val dead = s.edit(s.alpha().instanceId) { it.copy(hp = 0) }
        for (hit in listOf(dead, DuoBreakRules.recordHit(dead, "eco_lobo_2"))) {
            val events = mutableListOf<CombatDomainEvent>()
            val settled = DuoBreakRules.settleAction(hit, HeroId.RHEN, events, config)
            assertTrue(settled.enemies.drop(1).all { it.currentIntention.isCancelled })
            assertTrue(events.breaks().isEmpty())
            assertTrue(enemyTurn(settled).blows().isEmpty())
        }
    }

    /** §3.1: só derrubar o Alfa antes da vez dos inimigos desfaz o ataque. No contra-ataque já é tarde. */
    @Test
    fun alphaKilledByReflectionDoesNotDisperse() = with(f) {
        val s = caravanCall().let { it.edit(it.alpha().instanceId) { a -> a.copy(hp = 1) } }
            .let { it.copy(ilsa = it.ilsa.copy(veilReflection = 5)) }
        val events = enemyTurn(s)
        assertTrue(events.any { it is CombatDomainEvent.EnemyDefeated && it.enemyId == s.alpha().instanceId })
        assertEquals(listOf("lobo_alfa_1", "eco_lobo_2", "eco_lobo_3"), events.blows().map { it.sourceEnemyId })
        assertTrue(events.none { it is CombatDomainEvent.PackDispersed })
    }

    @Test
    fun killingResponderRemovesOnlyItsHit() = with(f) {
        val s = caravanCall().edit("eco_lobo_2") { it.copy(hp = 5) }
        val r = s.play(HeroId.RHEN, forja(), "eco_lobo_2").state
        assertFalse(r.enemy("eco_lobo_2").isAlive)
        assertEquals(listOf("lobo_alfa_1", "eco_lobo_3"), enemyTurn(r).blows().map { it.sourceEnemyId })
    }

    @Test
    fun freezingAlphaKeepsResponses() = with(f) {
        val s = caravanCall()
        val frozen = DamageAndEffectsRules.applyControlToEnemy(s, s.alpha().instanceId, false, "Congelar", mutableListOf()).first
        assertEquals(listOf("eco_lobo_2" to 15, "eco_lobo_3" to 15), enemyTurn(frozen).blows().map { it.sourceEnemyId to it.receivedDamage })
    }

    @Test
    fun provokeRedirectsWholePack() = with(f) {
        val s = caravanCall()
        assertEquals(setOf(HeroId.ILSA), enemyTurn(s).blows().map { it.targetHeroId }.toSet())
        val provoked = s.copy(rhen = s.rhen.copy(hasProvoke = true))
        assertEquals(List(3) { HeroId.RHEN }, enemyTurn(provoked).blows().map { it.targetHeroId })
    }

    @Test
    fun preyTieUsesInitiative() = with(f) {
        for (initiative in HeroId.entries) {
            val t1 = fight(encounter("caravana"), 2, rhenHp = 4000, ilsaHp = 4000).let { s ->
                s.copy(initiative = initiative.partner(), enemies = s.enemies.map { it.copy(currentIntention = it.currentIntention.copy(isCancelled = true)) })
            }
            val t2 = pass(t1).nextState
            assertEquals(initiative, t2.initiative)
            assertEquals(List(3) { initiative }, t2.enemies.map { it.currentIntention.damageComponents.single().targetHeroId })
        }
    }

    @Test
    fun coverGuardsOtherEnemyOrSelf() = with(f) {
        fun guards(s: CombatState) = enemyTurn(s).filterIsInstance<CombatDomainEvent.GuardGainedByEnemy>().map { it.enemyId to it.newGuard }
        val s = fight(encounter("ravinas"), 4)
        val cover = s.enemy("sentinela_lasca_2").currentIntention
        assertEquals("sentinela_cobrir", cover.intentionId)
        assertEquals("Cobrir", cover.titlePt)
        assertEquals("lobo_alfa_1", DuoBreakRules.guardTargetOf(s, "sentinela_lasca_2"))
        assertEquals(listOf("lobo_alfa_1" to 18), guards(s))
        assertEquals("o alvo caiu antes", listOf("sentinela_lasca_2" to 18), guards(s.edit("lobo_alfa_1") { it.copy(hp = 0) }))
        val alone = fight(listOf(EnemyKind.SENTINELA_LASCA), 4)
        assertNull(DuoBreakRules.guardTargetOf(alone, "sentinela_lasca_1"))
        assertEquals(listOf("sentinela_lasca_1" to 18), guards(alone))
    }

    @Test
    fun neverTwoChargedBlows() = with(f) {
        val heavyTurns = mutableListOf<Int>()
        for ((key, level) in listOf("vila" to 1, "rastros" to 1, "caravana" to 2, "ravinas" to 4, "sentinela" to 4, "kael" to 5)) {
            var s = fight(encounter(key), level, rhenHp = 100_000, ilsaHp = 90_000)
            var seen = 0
            repeat(12) {
                val charged = s.enemies.filter { DuoBreakRules.progress(s, it.instanceId) != null }
                assertTrue("$key turno ${s.turnNumber}: ${charged.map { it.currentIntention.titlePt }}", charged.size <= 1)
                seen += charged.size
                if (key == "ravinas" && charged.any { it.currentIntention.intentionId == "sentinela_golpe_pesado" }) heavyTurns += s.turnNumber
                s = pass(s).nextState
            }
            assertEquals("$key deve chegar ao turno 13", 13, s.turnNumber)
            assertTrue("$key sem golpe carregado", seen > 0)
        }
        assertEquals(listOf(4, 9), heavyTurns)
    }
}

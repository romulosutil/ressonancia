package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.content.BotUtilityCatalogue.Consideration
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.model.CardAbilityId.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.6.0 Etapa 8 (B8.4, OP-1): a Sincronia esperada (h) só existe com um inimigo vivo, parceiro de pé com sinal Atacar ou Supremo pronto e o
 * registro de Sincronia ligado; ela cresce com `p` = janelas pagas do parceiro antes do slot ÷ ações pagas (com a Iniciativa do parceiro,
 * s+1 janelas; sem ela, s); em qualquer outro caso vale 0 em todos os planos avaliados. Ela não muda o estado simulado.
 */
class UtilitySyncTest {
    private val s = UtilityScene()

    private fun state(
        enemies: Int = 1, partnerInitiative: Boolean = true, pings: List<PingType> = listOf(PingType.ATTACK),
        tracking: Boolean = true, partnerHp: Int? = null, partnerUltimateReady: Boolean = false
    ): Pair<CombatState, HandStack> {
        val alvorada = s.stack(HeroId.ILSA, ALVORADA_DUPLA, CardRank.SILVER)
        val foes = List(enemies) { UtilityScene.Foe(EnemyKind.SENTINELA_LASCA, hp = 90, intention = s.hit(HeroId.RHEN, 4)) }
        var st = s.state(
            rhenHand = listOf(s.stack(HeroId.RHEN, IMPACTO_ALVORECER, CardRank.BRONZE)),
            ilsaHand = listOf(alvorada),
            foes = foes, initiative = if (partnerInitiative) HeroId.RHEN else HeroId.ILSA, syncTracking = tracking, rhenHp = partnerHp
        )
        if (partnerUltimateReady) st = st.updateHero(HeroId.RHEN) { it.copy(ultimateState = UltimateState.READY, ultimateTurnsRemaining = 2) }
        return s.withPartnerPlan(st, HeroId.RHEN, pings = pings) to alvorada
    }

    /** (h) of the evaluated plan that plays only the Alvorada, in [slot]. */
    private fun syncAt(r: UtilityBotPlanner.Result, alvorada: HandStack, slot: Int): Long =
        r.evaluated.filter { p -> p.paidActions.withIndex().all { (i, a) -> if (i == slot) a.originPhysicalCardId == alvorada.primaryPhysicalId else a.verb == ActionVerb.PASS } }
            .maxOf { it.value(Consideration.SYNC) }

    @Test
    fun expectedSyncGrowsWithThePartnerWindowsBeforeTheSlot() {
        val (st, alv) = state()
        val r = UtilityBotPlanner.planDetailed(st, HeroId.ILSA)
        val h = (0..2).map { syncAt(r, alv, it) }
        println("SYNC com a Iniciativa do parceiro: h por slot $h")
        assertTrue("h > 0 e crescente: $h", h[0] > 0 && h[0] < h[1] && h[1] < h[2])
        val (st2, alv2) = state(partnerInitiative = false)
        val r2 = UtilityBotPlanner.planDetailed(st2, HeroId.ILSA)
        val h2 = (0..2).map { syncAt(r2, alv2, it) }
        println("SYNC sem a Iniciativa do parceiro: h por slot $h2")
        assertEquals("slot 1 sem janela antes", 0L, h2[0])
        assertTrue(h2[1] > 0 && h2[1] < h2[2])
        // A ready Supremo of the partner is public too.
        val (st3, _) = state(pings = emptyList(), partnerUltimateReady = true)
        assertTrue(UtilityBotPlanner.planDetailed(st3, HeroId.ILSA).evaluated.any { it.value(Consideration.SYNC) > 0 })
    }

    @Test
    fun noExpectedSyncInAnyOtherCase() {
        val cases = listOf(
            "dois inimigos" to state(enemies = 2).first,
            "sem sinal Atacar" to state(pings = listOf(PingType.DEFEND)).first,
            "sem registro de Sincronia" to state(tracking = false).first,
            "parceiro Caído" to state(partnerHp = 0).first
        )
        for ((label, st) in cases) {
            val r = UtilityBotPlanner.planDetailed(st, HeroId.ILSA)
            assertTrue("h ≠ 0 com $label", r.evaluated.all { it.value(Consideration.SYNC) == 0L })
        }
    }
}

package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.model.CardAbilityId.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.6.0 Etapa 8 (B8.2): o portão de queda é ordem lexicográfica, não descarte. (1) Um plano com mais utilidade e uma queda perde para um
 * plano sem queda (uma só ação paga, para não caberem os dois). (2) O Elo comum cede o slot: com ele, as três ações que salvam os dois
 * heróis (Véu no Rhen, Espelho na Ilsa, Colmeia nos dois) não cabem; o bridge-8 deixa a promoção de fora.
 */
class UtilityFallGateTest {
    private val s = UtilityScene()

    @Test
    fun fewerFallsBeatsMoreUtility() {
        val oneSlot = s.config.copy(paidActionsPerTurn = 1)
        val scene = UtilityScene(oneSlot)
        val uc = scene.stack(HeroId.RHEN, ULTIMO_COMPASSO, CardRank.BRONZE)
        val big = scene.stack(HeroId.RHEN, CORTE_SOLAR, CardRank.GOLD)
        val state = scene.state(
            rhenHand = listOf(big, uc),
            ilsaHand = listOf(scene.stack(HeroId.ILSA, VEU_ESPELHADO, CardRank.BRONZE)),
            foes = listOf(
                UtilityScene.Foe(EnemyKind.ECO_LOBO, hp = 60, intention = scene.hit(HeroId.ILSA, 10)),
                UtilityScene.Foe(EnemyKind.SENTINELA_LASCA, hp = 40, intention = scene.idle())
            ),
            ilsaHp = 5
        )
        val r = UtilityBotPlanner.planDetailed(state, HeroId.RHEN, config = oneSlot)
        println("GATE uma ação: ${r.plan.describe()} | avaliados " + r.evaluated.joinToString { "${it.paidActions.first().originPhysicalCardId}:q=${it.falls}:U=${it.utility}" })
        assertEquals(uc.primaryPhysicalId, r.plan.paidActions.single().originPhysicalCardId)
        assertEquals(0, r.chosen!!.falls)
        assertTrue("um plano com queda tinha mais utilidade", r.evaluated.any { it.falls > 0 && it.utility > r.chosen!!.utility })
    }

    @Test
    fun commonPromotionYieldsItsSlotWhenItCostsAFall() {
        val elo = s.stack(HeroId.ILSA, ELO_INSPIRACAO, CardRank.SILVER)
        val veu1 = s.stack(HeroId.ILSA, VEU_ESPELHADO, CardRank.BRONZE)
        val colmeia = s.stack(HeroId.ILSA, COLMEIA_DE_LUZ, CardRank.BRONZE)
        val espelho = s.stack(HeroId.ILSA, ESPELHO_REVERSO, CardRank.BRONZE)
        val state = s.state(
            rhenHand = listOf(s.stack(HeroId.RHEN, IMPACTO_ALVORECER, CardRank.BRONZE), s.stack(HeroId.RHEN, POSTURA_LEAO, CardRank.SILVER)),
            ilsaHand = listOf(veu1, elo, colmeia, espelho),
            foes = listOf(
                UtilityScene.Foe(EnemyKind.ECO_LOBO, hp = 60, intention = s.hit(HeroId.RHEN, 16)),
                UtilityScene.Foe(EnemyKind.ECO_LOBO, hp = 60, intention = s.hit(HeroId.ILSA, 16)),
                UtilityScene.Foe(EnemyKind.SENTINELA_LASCA, hp = 60, intention = s.hit(HeroId.RHEN, 5))
            ),
            rhenHp = 10, ilsaHp = 10
        )
        val r = UtilityBotPlanner.planDetailed(state, HeroId.ILSA)
        val b7 = s.bridge7(state, HeroId.ILSA)
        println("GATE Elo cede: bridge-7 ${b7.describe()} | bridge-8 ${r.plan.describe()} quedas=${r.chosen!!.falls} faltou=${r.chosen!!.coordinationMissing}")
        for (p in r.evaluated.filter { it.paidActions.none { a -> a.verb == ActionVerb.PASS } }) println("GATE avaliado: ${p.paidActions.joinToString { "${it.originPhysicalCardId}->${it.target}" }} q=${p.falls} falta=${p.coordinationMissing}")
        assertEquals("ninguém cai", 0, r.chosen!!.falls)
        assertEquals("a promoção saiu do plano", -1, r.plan.slotOf(elo))
        assertEquals("coordenação não colocada, abaixo das quedas na ordem", 1, r.chosen!!.coordinationMissing)
        val withPromotion = r.evaluated.filter { p -> p.paidActions.any { it.originPhysicalCardId == elo.primaryPhysicalId } }
        assertTrue("planos com a promoção foram avaliados", withPromotion.isNotEmpty())
        assertTrue("todo plano com a promoção tem queda", withPromotion.all { it.falls > 0 })
        assertTrue("sem promoção, não há pedido", r.plan.promotionRequest == null)
    }
}

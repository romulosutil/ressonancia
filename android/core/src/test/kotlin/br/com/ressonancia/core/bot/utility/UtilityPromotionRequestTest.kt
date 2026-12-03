package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.model.CardAbilityId.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.6.0 Etapa 8 (B8.14): o pedido de promoção público do parceiro é um filtro de candidatos. O bot não joga nem envia uma carta física
 * citada no pedido num slot que resolva antes da ação pedida (com a Iniciativa do parceiro, slots < N; sem ela, slots ≤ N). Pedido inválido
 * ou parceiro Caído: sem filtro. O cenário (7) da B8.8 está em [UtilityP11ScenariosTest].
 */
class UtilityPromotionRequestTest {
    private val s = UtilityScene()

    private fun scene(initiative: HeroId, actionNumber: Int, ilsaHp: Int? = null, citeOther: Boolean = false): Pair<CombatState, HandStack> {
        val x = s.stack(HeroId.RHEN, IMPACTO_ALVORECER, CardRank.BRONZE)
        val base = s.state(
            rhenHand = listOf(x, s.stack(HeroId.RHEN, CORTE_SOLAR, CardRank.BRONZE), s.stack(HeroId.RHEN, INVESTIDA_RUBRA, CardRank.BRONZE)),
            ilsaHand = listOf(s.stack(HeroId.ILSA, ELO_INSPIRACAO, CardRank.SILVER), s.stack(HeroId.ILSA, VEU_ESPELHADO, CardRank.BRONZE)),
            foes = listOf(UtilityScene.Foe(EnemyKind.SENTINELA_LASCA, hp = 120, intention = s.hit(HeroId.RHEN, 6))),
            initiative = initiative, ilsaHp = ilsaHp
        )
        val cited = if (citeOther) "carta_que_nao_existe" else x.primaryPhysicalId
        return s.withPartnerPlan(base, HeroId.ILSA, request = PromotionRequest(actionNumber, listOf(cited))) to x
    }

    @Test
    fun withPartnerInitiativeTheCitedCardWaitsUntilTheRequestedAction() {
        for (n in 1..3) {
            val (st, x) = scene(HeroId.ILSA, n)
            val slot = s.bridge8(st, HeroId.RHEN).plan.slotOf(x)
            println("REQUEST Iniciativa da Ilsa, ação $n: X no slot ${slot + 1}")
            assertTrue("X antes da ação $n da Ilsa (slot ${slot + 1})", slot == -1 || slot + 1 >= n)
        }
    }

    @Test
    fun withoutPartnerInitiativeTheRequestedSlotItselfIsBefore() {
        for (n in 1..3) {
            val (st, x) = scene(HeroId.RHEN, n)
            val slot = s.bridge8(st, HeroId.RHEN).plan.slotOf(x)
            println("REQUEST Iniciativa do Rhen, ação $n: X no slot ${slot + 1}")
            assertTrue("X até a ação $n (slot ${slot + 1})", slot == -1 || slot + 1 > n)
        }
    }

    @Test
    fun invalidRequestOrFallenPartnerFiltersNothing() {
        val (invalid, x1) = scene(HeroId.ILSA, 3, citeOther = true)
        assertEquals("pedido inválido: X é a melhor carta e vai no slot 1", 0, s.bridge8(invalid, HeroId.RHEN).plan.slotOf(x1))
        val (fallen, x2) = scene(HeroId.ILSA, 3, ilsaHp = 0)
        assertEquals("parceira Caída: sem filtro", 0, s.bridge8(fallen, HeroId.RHEN).plan.slotOf(x2))
        val (ok, x3) = scene(HeroId.ILSA, 3)
        assertEquals("pedido válido na ação 3: X só no slot 3", 2, s.bridge8(ok, HeroId.RHEN).plan.slotOf(x3))
    }

    @Test
    fun theCitedPonteIsNotSentBeforeTheRequestedAction() {
        val ponte = s.stack(HeroId.RHEN, PONTE_FLAMEJANTE, CardRank.BRONZE)
        val base = s.state(
            rhenHand = listOf(ponte, s.stack(HeroId.RHEN, IMPACTO_ALVORECER, CardRank.BRONZE)),
            ilsaHand = listOf(s.stack(HeroId.ILSA, PONTE_FLAMEJANTE, CardRank.BRONZE), s.stack(HeroId.ILSA, ELO_INSPIRACAO, CardRank.SILVER)),
            foes = listOf(UtilityScene.Foe(EnemyKind.SENTINELA_LASCA, hp = 120, intention = s.hit(HeroId.RHEN, 6))),
            initiative = HeroId.RHEN
        )
        val free = s.bridge8(base, HeroId.RHEN).plan
        val sendFree = free.paidActions.indexOfFirst { it.verb == ActionVerb.BRIDGE }
        val requested = s.withPartnerPlan(base, HeroId.ILSA, request = PromotionRequest(2, listOf(ponte.primaryPhysicalId)))
        val plan = s.bridge8(requested, HeroId.RHEN).plan
        val send = plan.paidActions.indexOfFirst { it.verb == ActionVerb.BRIDGE && it.originPhysicalCardId == ponte.primaryPhysicalId }
        println("REQUEST Ponte citada: sem pedido envio no slot ${sendFree + 1}; com pedido (ação 2) no slot ${send + 1}: ${plan.describe()}")
        assertTrue("a Ponte citada não sai até a ação 2 (Iniciativa do Rhen)", send == -1 || send + 1 > 2)
        assertTrue("nem é jogada antes", plan.paidActions.take(2).none { it.originPhysicalCardId == ponte.primaryPhysicalId })
    }

    @Test
    fun freeMoveDoesNotMergeACitedCardEvenByMovingAnotherStackOrBridgeToEdge() {
        // Caso 1: duas cópias de Corte Solar separadas por Postura; Rhen poderia fundir com FREE_MOVE, mas Corte Solar A está no pedido da Ilsa.
        val corteA = s.stack(HeroId.RHEN, CORTE_SOLAR, CardRank.BRONZE)
        val postura = s.stack(HeroId.RHEN, POSTURA_LEAO, CardRank.BRONZE)
        val corteB = s.stack(HeroId.RHEN, CORTE_SOLAR, CardRank.BRONZE)
        val baseMerge = s.state(
            rhenHand = listOf(corteA, postura, corteB),
            ilsaHand = listOf(s.stack(HeroId.ILSA, ELO_INSPIRACAO, CardRank.SILVER)),
            foes = listOf(UtilityScene.Foe(EnemyKind.SENTINELA_LASCA, hp = 90, intention = s.hit(HeroId.RHEN, 6))),
            initiative = HeroId.ILSA
        )
        val freeWithoutReq = s.bridge8(baseMerge, HeroId.RHEN).plan.freeMove
        assertTrue("sem pedido, o movimento grátis funde os dois Cortes", freeWithoutReq != null)

        val reqOnCorte = s.withPartnerPlan(baseMerge, HeroId.ILSA, request = PromotionRequest(2, listOf(corteA.primaryPhysicalId)))
        val planNoMerge = s.bridge8(reqOnCorte, HeroId.RHEN).plan
        assertEquals("P17: movimento grátis não pode fundir a carta pedida (nem movendo a outra cópia)", null, planNoMerge.freeMove)

        // Caso 2: outra fusão (Impacts) que NÃO toca na carta pedida continua permitida.
        val impA = s.stack(HeroId.RHEN, IMPACTO_ALVORECER, CardRank.BRONZE)
        val impB = s.stack(HeroId.RHEN, IMPACTO_ALVORECER, CardRank.BRONZE)
        val baseOther = s.state(
            rhenHand = listOf(corteA, impA, postura, impB),
            ilsaHand = listOf(s.stack(HeroId.ILSA, ELO_INSPIRACAO, CardRank.SILVER)),
            foes = listOf(UtilityScene.Foe(EnemyKind.SENTINELA_LASCA, hp = 90, intention = s.hit(HeroId.RHEN, 6))),
            initiative = HeroId.ILSA
        )
        val reqOther = s.withPartnerPlan(baseOther, HeroId.ILSA, request = PromotionRequest(3, listOf(corteA.primaryPhysicalId)))
        val planOther = s.bridge8(reqOther, HeroId.RHEN).plan
        assertTrue("P17: fusão de cartas fora do pedido continua permitida", planOther.freeMove != null)

        // Caso 3: fallback de mover Ponte para a borda (índice 0) não pode fundir a carta pedida ao tirá-la do meio.
        val ponte = s.stack(HeroId.RHEN, PONTE_FLAMEJANTE, CardRank.BRONZE)
        val baseBridge = s.state(
            rhenHand = listOf(corteA, ponte, corteB),
            ilsaHand = listOf(s.stack(HeroId.ILSA, PONTE_FLAMEJANTE, CardRank.BRONZE), s.stack(HeroId.ILSA, ELO_INSPIRACAO, CardRank.SILVER)),
            foes = listOf(UtilityScene.Foe(EnemyKind.SENTINELA_LASCA, hp = 90, intention = s.hit(HeroId.RHEN, 6))),
            initiative = HeroId.ILSA
        )
        val reqBridge = s.withPartnerPlan(
            baseBridge,
            HeroId.ILSA,
            pings = listOf(PingType.BRIDGE),
            request = PromotionRequest(2, listOf(corteA.primaryPhysicalId))
        )
        val planBridge = s.bridge8(reqBridge, HeroId.RHEN).plan
        assertEquals("P17: fallback de borda da Ponte não pode disparar fusão da carta pedida", null, planBridge.freeMove)
    }
}

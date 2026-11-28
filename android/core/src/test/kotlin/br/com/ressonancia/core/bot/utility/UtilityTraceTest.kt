package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.6.0 Etapa 8 (B8.12, Implementação 04/11): o rastro explica a decisão sem enganar.
 * - "U do plano" é a utilidade do plano escolhido; "U até esta ação" é a do prefixo até o slot, com o resto passado (um plano avaliado);
 * - a margem é contra o melhor plano avaliado da **mesma classe** (quedas, coordenação, atraso) que **não** faz a ação (mesmo verbo, carta
 *   física e alvo) em slot nenhum; sem esse plano, a margem é nula (nunca um 0 de enchimento);
 * - PASS não tem linha.
 * Antes, a margem comparava com o melhor plano com outra ação **naquele slot**, quase sempre o mesmo plano reordenado: "margem 0".
 */
class UtilityTraceTest {
    private val states: List<CombatState> by lazy { utilityAdventureStates(4) + volteriaUtilityStates(10) }

    private fun sameAction(a: PlannedAction, b: PlannedAction) =
        a.verb == b.verb && a.originPhysicalCardId == b.originPhysicalCardId && a.target == b.target

    private fun sameClass(a: UtilityBotPlanner.PlanSummary, b: UtilityBotPlanner.PlanSummary) =
        a.falls == b.falls && a.coordinationMissing == b.coordinationMissing && a.promotionDelay == b.promotionDelay

    private fun made(actions: List<PlannedAction>) = actions.filter { it.verb != ActionVerb.PASS }

    /** Same actions made, in another order. */
    private fun isReordering(a: List<PlannedAction>, b: List<PlannedAction>): Boolean {
        val x = made(a); val y = made(b)
        return x != y && x.size == y.size && x.all { p -> y.count { sameAction(it, p) } == x.count { sameAction(it, p) } }
    }

    @Test
    fun theMarginIsAgainstTheBestPlanOfTheSameClassWithoutTheActionAndNeverZeroByReordering() {
        var traces = 0
        var nullMargins = 0
        var reorderCases = 0
        var fixedByTheNewMargin = 0
        var example: String? = null
        for (state in states) for (bot in HeroId.entries) {
            if (state.hero(bot).isFallen) continue
            val r = UtilityBotPlanner.planDetailed(state, bot, config = RulesetCatalogue.configFor(state))
            val chosen = r.chosen ?: continue
            assertEquals(chosen.paidActions, r.plan.paidActions)
            // No PASS line; one line per action made, in slot order.
            assertEquals(made(chosen.paidActions).size, r.traces.size)
            assertEquals(chosen.paidActions.withIndex().filter { it.value.verb != ActionVerb.PASS }.map { it.index + 1 }, r.traces.map { it.slot })
            for (t in r.traces) {
                traces++
                val slot = t.slot - 1
                val action = chosen.paidActions[slot]
                assertEquals(action.verb, t.verb)
                assertEquals(action.originPhysicalCardId, t.originPhysicalCardId)
                assertEquals("U do plano", chosen.utility, t.utility)
                // U até esta ação = the evaluated plan made of the chosen prefix, the rest passed.
                val prefix = chosen.paidActions.take(slot + 1) + List(chosen.paidActions.size - slot - 1) { PlannedAction.pass() }
                val prefixPlans = r.evaluated.filter { it.paidActions == prefix }
                assertTrue("prefixo avaliado (T${state.turnNumber} ${bot.name})", prefixPlans.isNotEmpty())
                assertTrue(prefixPlans.all { it.utility == t.prefixUtility })
                // Margin, recomputed independently.
                val without = r.evaluated.filter { sameClass(it, chosen) && it.paidActions.none { a -> sameAction(a, action) } }
                val expected = without.maxOfOrNull { it.utility }?.let { chosen.utility - it }
                assertEquals("margem (T${state.turnNumber} ${bot.name} ação ${t.slot})", expected, t.marginOverSecond)
                if (t.marginOverSecond == null) nullMargins++
                // The old margin: the best evaluated plan (class first) with another action in this slot.
                val oldSecond = r.evaluated.filter { it.paidActions[slot] != action }
                    .minWithOrNull(compareBy<UtilityBotPlanner.PlanSummary> { it.falls }.thenBy { it.coordinationMissing }
                        .thenBy { it.promotionDelay }.thenByDescending { it.utility })
                if (oldSecond != null && sameClass(oldSecond, chosen) && oldSecond.utility == chosen.utility &&
                    isReordering(oldSecond.paidActions, chosen.paidActions)
                ) {
                    // The action could go in another slot: the old trace said "margem 0" because of the same plan reordered.
                    reorderCases++
                    assertTrue("o plano reordenado contém a ação", oldSecond.paidActions.any { sameAction(it, action) })
                    if (t.marginOverSecond != 0L) {
                        fixedByTheNewMargin++
                        if (example == null) example = "antes: margem 0 (contra ${oldSecond.paidActions.joinToString(" | ") { "${it.verb} ${it.originPhysicalCardId ?: ""}" }}); " +
                            "depois: ${t.linePt()}"
                    }
                }
            }
        }
        println("TRACE linhas $traces; margens nulas $nullMargins; casos de reordenação (margem 0 antes) $reorderCases; não-zero agora $fixedByTheNewMargin")
        example?.let { println("TRACE exemplo de reordenação: $it") }
        assertTrue(traces > 100)
        assertTrue("há planos em que a ação poderia ir em outro slot", reorderCases > 0)
        assertTrue("a margem deixa de ser 0 por reordenação", fixedByTheNewMargin > 0)
    }

    /** A hand-made plan in which the action can go in either slot: two attacks on one enemy, nothing to make the order matter. */
    @Test
    fun aReorderableTwoAttackPlanHasNoZeroMarginFromTheReordering() {
        val s = UtilityScene()
        val state = s.state(
            rhenHand = listOf(s.stack(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardRank.BRONZE)),
            ilsaHand = listOf(
                s.stack(HeroId.ILSA, CardAbilityId.LANCA_DE_CRISTAL, CardRank.BRONZE),
                s.stack(HeroId.ILSA, CardAbilityId.RUNA_DA_FISSURA, CardRank.BRONZE)
            ),
            foes = listOf(UtilityScene.Foe(EnemyKind.ECO_LOBO, hp = 200, intention = s.idle()))
        )
        val r = s.bridge8(state, HeroId.ILSA)
        val chosen = r.chosen!!
        for (t in r.traces) {
            println("TRACE cena: ${t.linePt()}")
            val action = chosen.paidActions[t.slot - 1]
            // Every evaluated reordering of the chosen plan contains the action: it is never the plan of the margin.
            val reorderings = r.evaluated.filter { sameClass(it, chosen) && isReordering(it.paidActions, chosen.paidActions) }
            assertTrue(reorderings.all { p -> p.paidActions.any { sameAction(it, action) } })
            if (reorderings.any { it.utility == chosen.utility }) assertNotEquals("margem 0 por reordenação", 0L, t.marginOverSecond)
        }
    }
}

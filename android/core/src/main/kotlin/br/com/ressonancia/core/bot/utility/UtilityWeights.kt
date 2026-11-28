package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.content.BotUtilityCatalogue
import br.com.ressonancia.core.content.BotUtilityCatalogue.Consideration

/**
 * 0.6.0 Etapa 9 (B9.10, regra de ouro 2): os pesos das considerações e a margem de histerese que um planejamento do
 * [UtilityBotPlanner] usa. O padrão é o catálogo ([BotUtilityCatalogue.weight] e [BotUtilityCatalogue.HYSTERESIS_MARGIN]): é o que
 * [UtilityBotPlanner.plan], [UtilityBotPlanner.planDetailed] e `BotPolicies` usam, sempre.
 *
 * `internal`: invisível ao módulo `:app` na compilação. Só a medição (código de teste do `:core`) passa outro valor, por
 * [UtilityBotPlanner.planDetailedWithWeights], para a variante "(g) = (h) = 0" da P19. Nenhum número de medição mora aqui: o 0 vive no
 * harness, em `src/test`. Nada disto vai para save, fio ou [br.com.ressonancia.core.model.HeroTurnPlan].
 */
internal class UtilityWeights(
    weightOf: (Consideration) -> Long = BotUtilityCatalogue::weight,
    /** Margem de quase-empate da histerese (B8.6), na unidade da utilidade. */
    val hysteresisMargin: Long = BotUtilityCatalogue.HYSTERESIS_MARGIN
) {
    /** Lido uma vez por consideração, na ordem do enum (inteiros, como o catálogo). */
    private val table: LongArray = LongArray(Consideration.entries.size) { weightOf(Consideration.entries[it]) }

    fun weight(c: Consideration): Long = table[c.ordinal]

    companion object {
        /** Os números do catálogo: o bot do app. */
        val CATALOGUE = UtilityWeights()
    }
}

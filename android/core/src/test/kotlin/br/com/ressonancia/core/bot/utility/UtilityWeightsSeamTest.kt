package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.content.BotUtilityCatalogue
import br.com.ressonancia.core.content.BotUtilityCatalogue.Consideration
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.HeroId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 0.6.0 Etapa 9, Passo 1 (B9.10, regra de ouro 2): a costura interna dos pesos do `bridge-8-utilidade`.
 * - O padrão é o catálogo, nas 9 considerações e na margem de histerese.
 * - Com o padrão, o caminho interno planeja exatamente como o de produção (plano, escolhido, rastro).
 * - Uma variante só troca o peso: a utilidade do escolhido é Σ peso da variante × valor, com os mesmos valores lidos.
 * - Nem o app nem `BotPolicies` conhecem o parâmetro novo (varredura do código).
 * Os 2 goldens da Etapa 8 (`behavior-bot-utility`, `journey-volteria-utility`) idênticos, na bateria, provam o padrão de ponta a ponta.
 */
class UtilityWeightsSeamTest {

    @Test fun defaultIsTheCatalogueForTheNineConsiderationsAndTheMargin() {
        assertEquals(9, Consideration.entries.size)
        for (w in listOf(UtilityWeights(), UtilityWeights.CATALOGUE)) {
            for (c in Consideration.entries) assertEquals(c.code, BotUtilityCatalogue.weight(c), w.weight(c))
            assertEquals(BotUtilityCatalogue.HYSTERESIS_MARGIN, w.hysteresisMargin)
        }
    }

    @Test fun internalPathWithTheCatalogueIsTheProductionPlanner() {
        val states = volteriaUtilityStates(10)
        assertTrue(states.size > 20)
        for (s in states) for (h in HeroId.entries) {
            val cfg = RulesetCatalogue.configFor(s)
            val prod = UtilityBotPlanner.planDetailed(s, h, config = cfg)
            val seam = UtilityBotPlanner.planDetailedWithWeights(s, h, s.publicPartnerStateFor(h), cfg, UtilityWeights.CATALOGUE)
            assertEquals(prod.plan, seam.plan)
            assertEquals(prod.chosen, seam.chosen)
            assertEquals(prod.traces, seam.traces)
            assertEquals(prod.simulations, seam.simulations)
        }
    }

    @Test fun aVariantOnlyChangesTheWeights() {
        val zeroGh = UtilityWeights({ c -> if (c == Consideration.FOCUS || c == Consideration.SYNC) 0L else BotUtilityCatalogue.weight(c) })
        val states = volteriaUtilityStates(5)
        var differentPlans = 0
        for (s in states) for (h in HeroId.entries) {
            val cfg = RulesetCatalogue.configFor(s)
            val r = UtilityBotPlanner.planDetailedWithWeights(s, h, s.publicPartnerStateFor(h), cfg, zeroGh)
            for (p in r.evaluated) assertEquals(Consideration.entries.sumOf { zeroGh.weight(it) * p.value(it) }, p.utility)
            if (r.plan != UtilityBotPlanner.plan(s, h, config = cfg)) differentPlans++
        }
        println("B9.10: estados em que (g) = (h) = 0 mudou o plano: $differentPlans de ${states.size * 2}")
    }

    @Test fun neitherTheAppNorBotPoliciesSeeTheNewParameter() {
        val roots = listOf("../app/src", "app/src", "android/app/src").map { File(it) }.filter { it.isDirectory }
        assertTrue("android/app/src não encontrado (cwd=${File(".").absolutePath})", roots.isNotEmpty())
        val forbidden = listOf("UtilityWeights", "planDetailedWithWeights")
        for (f in roots.flatMap { r -> r.walkTopDown().filter { it.isFile && it.extension in setOf("kt", "java") }.toList() }) {
            val text = f.readText()
            for (w in forbidden) assertTrue("${f.path} usa $w", w !in text)
        }
        val policies = coreMainSources("bot").filter { it.name == "BotPolicies.kt" }.single().readText()
        for (w in forbidden) assertTrue("BotPolicies usa $w", w !in policies)
        // O tipo e a entrada são internos (invisíveis ao :app na compilação).
        val seam = coreMainSources("bot/utility")
        assertTrue(seam.single { it.name == "UtilityWeights.kt" }.readText().contains("internal class UtilityWeights"))
        assertTrue(seam.single { it.name == "UtilityBotPlanner.kt" }.readText().contains("internal fun planDetailedWithWeights"))
    }
}

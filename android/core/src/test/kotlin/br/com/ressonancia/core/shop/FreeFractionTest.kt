package br.com.ressonancia.core.shop

import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.collection.PurchaseStatus
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.EraCatalogue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * B6.8 (T, revisão GD 03/11): a fração grátis ≈ 30%, medida por simulação de um perfil que não paga e descobre tudo, lendo os `Sku`.
 * Ele recebe P(Presente) e depois P(Voltéria) (a moeda é uma só, o saldo passa de uma era para a outra) e compra `Sku` [SkuKind.CARD]
 * enquanto o saldo der. No Presente a compra é a de verdade ([PlayerCollection.purchase] pelo [SkuId], ao preço de [Sku.chargeFor], com o
 * desconto da primeira compra). Voltéria hoje não paga nem vende: a parte dela é uma PROJEÇÃO do dia em que a era pagar e vender (D5,
 * Etapa 9), com uma lista de preços montada aqui, a partir de [Sku.price]; nada em `main` liga `onSale` (B6.7).
 *
 * Assere: r = P/C de cada era na faixa; a fração por contagem acumulada na faixa; e que a contagem acumulada não depende da ordem.
 * Registra sem asserir (na saída do teste) a contagem por era, com e sem a sobra da era anterior.
 */
class FreeFractionTest {
    private val band = 0.25..0.35
    private val presente = EraCatalogue.PRESENTE
    private val volteria = EraCatalogue.FUTURO_VOLTERIA

    /** As cartas à venda do Presente, na ordem do catálogo. */
    private val presenteSkus: List<Sku> = ShopCatalogue.cardSkus.filter { it.onSale && it.eraId == presente }

    /** As cartas da era de Voltéria (todas fora da venda hoje), na ordem do catálogo. */
    private val volteriaSkus: List<Sku> = ShopCatalogue.cardSkus.filter { it.eraId == volteria }

    /** Lista de preços da projeção, montada dentro do teste a partir do preço de catálogo do Sku. */
    private val projectedPrices: Map<SkuId, Int> = volteriaSkus.associate { it.id to (it.price as SkuPrice.Diamonds).amount }

    private data class EraRun(val bought: Int, val total: Int, val leftover: Int) {
        val fraction: Double get() = bought.toDouble() / total
    }

    /** Compra de verdade no Presente: cada Sku na ordem dada, enquanto o saldo der. */
    private fun buyPresente(start: PlayerCollection, skus: List<Sku>): Pair<PlayerCollection, Int> {
        var c = start
        var bought = 0
        for ((i, sku) in skus.withIndex()) {
            val price = sku.chargeFor(c)!!
            if (c.diamonds < price) continue
            val o = c.purchase(sku.id, "sim:${sku.id}:$i")
            assertEquals(PurchaseStatus.PURCHASED, o.status)
            assertEquals(price, o.charged)
            c = o.collection
            bought++
        }
        return c to bought
    }

    /** A projeção de Voltéria: o saldo dado compra cada Sku da era ao preço da lista, enquanto der. */
    private fun buyProjected(balance: Int, skus: List<Sku>): Pair<Int, Int> {
        var b = balance
        var bought = 0
        for (sku in skus) {
            val price = projectedPrices.getValue(sku.id)
            if (b < price) continue
            b -= price
            bought++
        }
        return b to bought
    }

    private data class Simulation(val presente: EraRun, val volteriaWithLeftover: EraRun, val volteriaAlone: EraRun) {
        val cumulativeBought: Int get() = presente.bought + volteriaWithLeftover.bought
        val cumulativeTotal: Int get() = presente.total + volteriaWithLeftover.total
        val cumulativeFraction: Double get() = cumulativeBought.toDouble() / cumulativeTotal
    }

    private fun simulate(reverse: Boolean): Simulation {
        val pSkus = if (reverse) presenteSkus.reversed() else presenteSkus
        val vSkus = if (reverse) volteriaSkus.reversed() else volteriaSkus
        val (afterPresente, boughtP) = buyPresente(PlayerCollection(diamonds = AchievementCatalogue.budget(presente)), pSkus)
        val pRun = EraRun(boughtP, pSkus.size, afterPresente.diamonds)
        val pV = AchievementCatalogue.budget(volteria)
        val (leftWith, boughtWith) = buyProjected(afterPresente.diamonds + pV, vSkus)
        val (leftAlone, boughtAlone) = buyProjected(pV, vSkus)
        return Simulation(pRun, EraRun(boughtWith, vSkus.size, leftWith), EraRun(boughtAlone, vSkus.size, leftAlone))
    }

    /** C do Presente lido dos Sku: comprar tudo o que está à venda, ao preço de [Sku.chargeFor], com saldo de sobra. */
    private fun presenteCostFromSkus(): Int {
        val enough = presenteSkus.sumOf { (it.price as SkuPrice.Diamonds).amount }
        var c = PlayerCollection(diamonds = enough)
        var cost = 0
        for ((i, sku) in presenteSkus.withIndex()) {
            val o = c.purchase(sku.id, "cost:$i")
            assertEquals(PurchaseStatus.PURCHASED, o.status)
            cost += o.charged
            c = o.collection
        }
        return cost
    }

    private fun fmt(x: Double): String = String.format(Locale.ROOT, "%.3f", x)

    @Test fun freeFractionIsAboutThirtyPercent() {
        // As listas vêm do catálogo: 7 cartas à venda no Presente, as 13 da era de Voltéria (Runa e Ponte de Geada, fora da venda, não entram).
        assertEquals(CollectionCatalogue.forSale(br.com.ressonancia.core.content.RulesetCatalogue.rulesetJ2), presenteSkus.map { it.cardId })
        assertEquals(AchievementCatalogue.eraCards(volteria), volteriaSkus.map { it.cardId })
        assertTrue("Voltéria não está à venda: a parte dela é projeção", volteriaSkus.none { it.onSale })

        // (1) Valor por era: r = P/C, com C lido dos Sku e conferido contra o catálogo.
        val cPresente = presenteCostFromSkus()
        assertEquals(AchievementCatalogue.shopCost(), cPresente)
        val cVolteria = volteriaSkus.sumOf { projectedPrices.getValue(it.id) }
        assertEquals(AchievementCatalogue.eraCardCost(volteria), cVolteria)
        val pPresente = AchievementCatalogue.budget(presente)
        val pVolteria = AchievementCatalogue.budget(volteria)
        val rPresente = pPresente.toDouble() / cPresente
        val rVolteria = pVolteria.toDouble() / cVolteria
        assertTrue("r(Presente) = ${fmt(rPresente)}", rPresente in band)
        assertTrue("r(Voltéria) = ${fmt(rVolteria)}", rVolteria in band)

        // (2) e (3): fração por contagem acumulada na faixa, igual nas duas ordens.
        val forward = simulate(reverse = false)
        val backward = simulate(reverse = true)
        assertTrue("acumulado = ${forward.cumulativeBought}/${forward.cumulativeTotal}", forward.cumulativeFraction in band)
        assertEquals("a contagem acumulada não depende da ordem", forward.cumulativeBought, backward.cumulativeBought)
        assertEquals(forward.cumulativeTotal, backward.cumulativeTotal)

        // Registro, sem asserir (a contagem por era é escolha de quem joga: B6.8).
        println("B6.8 r(Presente) = $pPresente/$cPresente = ${fmt(rPresente)}; r(Voltéria) = $pVolteria/$cVolteria = ${fmt(rVolteria)}")
        for ((label, s) in listOf("ordem do catálogo" to forward, "ordem inversa" to backward)) {
            println("B6.8 [$label] Presente: ${s.presente.bought} de ${s.presente.total} (${fmt(s.presente.fraction)}), sobra ${s.presente.leftover}")
            println("B6.8 [$label] Voltéria com a sobra: ${s.volteriaWithLeftover.bought} de ${s.volteriaWithLeftover.total} " +
                "(${fmt(s.volteriaWithLeftover.fraction)}), sobra final ${s.volteriaWithLeftover.leftover}")
            println("B6.8 [$label] Voltéria sem a sobra: ${s.volteriaAlone.bought} de ${s.volteriaAlone.total} " +
                "(${fmt(s.volteriaAlone.fraction)}), sobra ${s.volteriaAlone.leftover}")
            println("B6.8 [$label] acumulado por contagem: ${s.cumulativeBought} de ${s.cumulativeTotal} (${fmt(s.cumulativeFraction)})")
        }
    }

    /**
     * 0.6.0 Etapa 9 (B9.15, PA-1 opção A): a fração grátis de Voltéria com só as técnicas APTAS à venda (a tabela da trava de venda,
     * [SidegradeVerdicts]), REGISTRADA SEM ASSERIR (as asserções de hoje, acima, não mudam). Eras §2.2: C = cartas compráveis × preço.
     * Imprime r(Voltéria) = P/C com C = aptas × [CollectionCatalogue.CARD_PRICE] e com o desconto da primeira compra
     * ([CollectionCatalogue.FIRST_PURCHASE_PRICE]), a tabela para 13..10 aptas, a contagem acumulada (Presente + Voltéria) com as aptas
     * nas duas ordens e o caso de quem não paga enquanto Voltéria tem `payable = false`. Vai para o relatório da etapa.
     */
    @Test fun freeFractionWithTheAptTechniquesIsRecorded() {
        val apt = SidegradeVerdicts.volteriaApt()
        val pV = AchievementCatalogue.budget(volteria)
        val price = CollectionCatalogue.CARD_PRICE
        val first = CollectionCatalogue.FIRST_PURCHASE_PRICE
        fun r(n: Int, discount: Boolean): String {
            if (n == 0) return "indefinido (C = 0)"
            val c = if (discount) first + (n - 1) * price else n * price
            return "$pV/$c = ${fmt(pV.toDouble() / c)}${if (pV.toDouble() / c in band) "" else " (fora da faixa)"}"
        }
        println("B9.15 aptas de Voltéria (tabela da trava, D1-A): ${apt.size} ${apt.map { it.code }}" +
            if (SidegradeVerdicts.volteria.isEmpty()) " — tabela de Voltéria ainda vazia (Passo 2 da Etapa 9)" else "")
        println("B9.15 r(Voltéria) com as aptas a $price: ${r(apt.size, false)}; com a 1ª compra a $first: ${r(apt.size, true)}")
        for (n in 13 downTo 10) println("B9.15 tabela: $n aptas → ${r(n, false)}; com a 1ª compra: ${r(n, true)}")

        val aptSkus = volteriaSkus.filter { it.cardId in apt }
        for ((label, reverse) in listOf("ordem do catálogo" to false, "ordem inversa" to true)) {
            val pSkus = if (reverse) presenteSkus.reversed() else presenteSkus
            val vSkus = if (reverse) aptSkus.reversed() else aptSkus
            val (afterPresente, boughtP) = buyPresente(PlayerCollection(diamonds = AchievementCatalogue.budget(presente)), pSkus)
            val (_, boughtV) = buyProjected(afterPresente.diamonds + pV, vSkus)
            val total = pSkus.size + vSkus.size
            println("B9.15 [$label] acumulado por contagem com as aptas: ${boughtP + boughtV} de $total (${fmt((boughtP + boughtV).toDouble() / total)})")
            // Voltéria vendendo por ◆ sem pagar (payable = false): quem não paga só tem o P do Presente.
            println("B9.15 [$label] sem Voltéria pagar: $boughtP de ${pSkus.size + vSkus.size} (${fmt(boughtP.toDouble() / (pSkus.size + vSkus.size))}); " +
                "com as 13: $boughtP de ${pSkus.size + volteriaSkus.size} (${fmt(boughtP.toDouble() / (pSkus.size + volteriaSkus.size))})")
        }
    }
}

package br.com.ressonancia.core.shop

import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.playtest.SidegradeParity
import br.com.ressonancia.core.shop.SidegradeVerdicts.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 0.6.0 Etapa 9 (B9.14): a trava de venda. Uma carta só fica à venda com `PASSA` na paridade de sidegrade, pelos números medidos
 * (eras §2.3: "nenhuma carta é vendida sem passar nela"). As únicas exceções são as 5 já vendidas antes da regra que falham na D1-A,
 * numa lista exata ([SidegradeVerdicts.soldBeforeTheRule]), até a D1. Uma carta nova à venda sem veredito falha; um número mudado
 * depois da medição (o resumo [SidegradeVerdicts.numbersDigest] não bate) também.
 */
class SidegradeSaleGateTest {

    /** O que a loja vende hoje: o catálogo da coleção e os `Sku` de carta com `onSale` (os dois têm de concordar). */
    private fun onSale(): Set<CardAbilityId> {
        val fromCatalogue = CollectionCatalogue.forSale().toSet()
        val fromSkus = ShopCatalogue.cardSkus.filter { it.onSale }.mapNotNull { it.cardId }.toSet()
        assertEquals(fromCatalogue, fromSkus)
        return fromCatalogue
    }

    /** As violações da trava para um conjunto à venda (vazio = passa). Função pura, para o teste negativo abaixo. */
    private fun gateViolations(sold: Set<CardAbilityId>): List<String> = sold.sortedBy { it.ordinal }.mapNotNull { card ->
        val e = SidegradeVerdicts.entryOf(card)
        when {
            e == null -> "${card.code} à venda sem veredito de paridade"
            e.outcome == Outcome.PASSA && e.numbersDigest != SidegradeVerdicts.numbersDigest(card, SidegradeVerdicts.measuredRulesetFor(card)) ->
                "${card.code}: os números mudaram depois da medição de ${e.date} (${e.evidence}); o PASSA não vale até uma medição nova"
            e.outcome == Outcome.PASSA -> null
            card in SidegradeVerdicts.soldBeforeTheRule -> null
            else -> "${card.code} à venda com ${e.outcome} (${e.evidence}, ${e.date})"
        }
    }

    /**
     * Auditoria da Etapa 9 (B4): a trava vale para TODO `Sku` à venda, não só os de carta. Cada [CardGrant] de um `Sku` com [isOnSale]
     * (carta, pacote temático ou mundo com as suas Pontes) passa pelas mesmas regras de [gateViolations].
     */
    private fun skuViolations(skus: List<Sku>, isOnSale: (Sku) -> Boolean = { it.onSale }): List<String> =
        skus.filter(isOnSale).flatMap { sku ->
            gateViolations(sku.grants.filterIsInstance<CardGrant>().map { it.cardId }.toSet()).map { "${sku.id.value}: $it" }
        }

    @Test fun noCardIsSoldWithoutPassing() {
        val sold = onSale()
        assertEquals(emptyList<String>(), gateViolations(sold))
        // PS-1 A (Etapa 9): nenhuma técnica de Voltéria à venda, nem as aptas. Se o autor escolher a PS-1 B, esta linha muda com ela.
        assertTrue(sold.none { it in RulesetCatalogue.volteriaAbilities })
        // 0.7.0 Etapa B: apenas as técnicas do 5.0-J.4 aprovadas na D1-A vão à venda; nenhuma reprovada pode ter onSale = true.
        assertEquals(SidegradeVerdicts.tecnicasJ4Apt().toSet(), sold.filter { it in RulesetCatalogue.j4TechniqueAbilities }.toSet())
        assertTrue(SidegradeVerdicts.tecnicasJ4.filter { it.outcome == Outcome.FALHA }.none { it.card in sold })
    }

    @Test fun noSkuOnSaleGrantsACardWithoutPassing() {
        // Cartas, pacotes e mundos: hoje só há `Sku` de carta à venda (pacotes e mundos são dado, `onSale = false`).
        assertEquals(emptyList<String>(), skuViolations(ShopCatalogue.skus))
        // Negativo: se os pacotes e os mundos fossem postos à venda como estão, a trava pegaria as cartas sem PASSA que eles levam.
        assertTrue(skuViolations(ShopCatalogue.packSkus + ShopCatalogue.worldSkus, isOnSale = { true }).isNotEmpty())
    }

    @Test fun theExceptionListIsExact() {
        val sold = onSale()
        val failingOnSale = sold.filter { SidegradeVerdicts.entryOf(it)?.outcome == Outcome.FALHA }.toSet()
        assertEquals("a lista de exceção é exatamente a das já vendidas que falham", SidegradeVerdicts.soldBeforeTheRule, failingOnSale)
        for (c in SidegradeVerdicts.soldBeforeTheRule) {
            assertTrue(c.code, c !in RulesetCatalogue.volteriaAbilities)
            assertTrue(c.code, c !in RulesetCatalogue.j4TechniqueAbilities)
        }
    }

    @Test fun everyVerdictIsForTheNumbersMeasured() {
        val root = SidegradeParity.projectRoot()
        assertEquals("uma linha por carta", SidegradeVerdicts.all.size, SidegradeVerdicts.all.map { it.card }.toSet().size)
        val wrong = mutableListOf<String>()
        for (e in SidegradeVerdicts.all) {
            val ruleset = SidegradeVerdicts.measuredRulesetFor(e.card)
            assertEquals(e.card.code, ruleset.rulesetVersion, e.rulesetVersion)
            assertTrue("${e.card.code}: evidência ${e.evidence} não existe", File(root, e.evidence).isFile)
            assertTrue(e.date.matches(Regex("""\d{4}-\d{2}-\d{2}""")))
            val now = SidegradeVerdicts.numbersDigest(e.card, ruleset)
            if (now != e.numbersDigest) wrong += "${e.card.code}: tabela ${e.numbersDigest}, catálogo $now"
        }
        assertEquals("números mudaram depois da medição (refaça a medição antes de mudar a tabela)", emptyList<String>(), wrong)
        // O Presente medido em 01/11 é o conjunto dos 9 pares do harness.
        assertEquals(SidegradeParity.pairs(SidegradeParity.Era.PRESENTE).map { it.alt }, SidegradeVerdicts.presente.map { it.card })
        // Voltéria medida no Passo 2 da Etapa 9 é o conjunto dos 13 pares do harness.
        assertEquals(SidegradeParity.pairs(SidegradeParity.Era.VOLTERIA).map { it.alt }, SidegradeVerdicts.volteria.map { it.card })
        // Técnicas J.4 medidas na Etapa B são o conjunto dos 18 pares do harness.
        assertEquals(SidegradeParity.pairs(SidegradeParity.Era.TECNICAS_J4).map { it.alt }, SidegradeVerdicts.tecnicasJ4.map { it.card })
    }

    @Test fun theGateRejectsANewCardOnSaleWithoutVerdictAndAChangedNumber() {
        // Uma técnica de Voltéria ou carta reprovada do Presente posta à venda fora das exceções: a trava pega.
        assertTrue(gateViolations(onSale() + CardAbilityId.CANHAO_DE_FORJA).any { it.startsWith("canhao_de_forja") })
        assertTrue(gateViolations(onSale() + CardAbilityId.RUNA_DA_FISSURA).any { it.startsWith("runa_da_fissura") })
        // Um número mudado depois da medição muda o resumo (e derrubaria o PASSA).
        val changed = SidegradeParity.Change(CardAbilityId.BIGORNA_FIRME, br.com.ressonancia.core.model.CardRank.SILVER, "selfGuardGain", 99)
        assertTrue(SidegradeVerdicts.numbersDigest(CardAbilityId.BIGORNA_FIRME) !=
            SidegradeVerdicts.numbersDigest(CardAbilityId.BIGORNA_FIRME, changed.apply(SidegradeVerdicts.measuredRuleset)))
        val changedTech = SidegradeParity.Change(CardAbilityId.GATILHO_CONTINUO, br.com.ressonancia.core.model.CardRank.BRONZE, "baseDamage", 99)
        assertTrue(SidegradeVerdicts.numbersDigest(CardAbilityId.GATILHO_CONTINUO, RulesetCatalogue.rulesetJ4) !=
            SidegradeVerdicts.numbersDigest(CardAbilityId.GATILHO_CONTINUO, changedTech.apply(RulesetCatalogue.rulesetJ4)))
        // O resumo também vê a carta-base: mudar o Postura do Leão muda o da Bigorna.
        val base = SidegradeParity.Change(CardAbilityId.POSTURA_LEAO, br.com.ressonancia.core.model.CardRank.BRONZE, "postureDamageReductionPct", 1)
        assertTrue(SidegradeVerdicts.numbersDigest(CardAbilityId.BIGORNA_FIRME) !=
            SidegradeVerdicts.numbersDigest(CardAbilityId.BIGORNA_FIRME, base.apply(SidegradeVerdicts.measuredRuleset)))
    }

    /** Ajuda para quem atualiza a tabela depois de uma medição nova: imprime o resumo de hoje de cada carta com `alternativeTo`. */
    @Test fun printTodaysDigests() {
        for (c in CardAbilityId.entries) {
            val def = RulesetCatalogue.cardDefinitionOrNull(c) ?: continue
            if (def.alternativeTo == null) continue
            println("B9.14 ${c.code} ${SidegradeVerdicts.numbersDigest(c, SidegradeVerdicts.measuredRulesetFor(c))}")
        }
    }
}

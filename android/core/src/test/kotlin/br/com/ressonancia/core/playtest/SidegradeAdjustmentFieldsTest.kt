package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.content.CardRankSpec
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.playtest.SidegradeParity.Adjustment
import br.com.ressonancia.core.playtest.SidegradeParity.Change
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * 0.6.0 Etapa 9, Passo 1 (B9.12): os campos que `SIDEGRADE_ADJUST` aceita são os números de [CardRankSpec] pelo nome real (os
 * booleanos como 0/1). Para cada um: o ajuste muda só a cópia do `RulesetConfig` (o catálogo fica igual) e `originalValue` lê o catálogo.
 */
class SidegradeAdjustmentFieldsTest {
    private val config = SidegradeParity.config

    @Test fun everyNumericFieldOfCardRankSpecIsAdjustable() {
        val declared = CardRankSpec::class.java.declaredFields
            .filter { !java.lang.reflect.Modifier.isStatic(it.modifiers) && (it.type == Int::class.javaPrimitiveType || it.type == Boolean::class.javaPrimitiveType) }
            .map { it.name }.toSet()
        assertEquals("um campo numérico novo no CardRankSpec tem de entrar em CardSpecFields", declared, CardSpecFields.all.map { it.name }.toSet())
        // Os nomes que a revisão GD pediu, pelos nomes reais.
        for (n in listOf("syncBonusFixed", "bossChargeReduction", "selfNextAttackBonusFixed", "delayedDamage", "postureCounterAttack",
            "veilReflectionAmount", "appliesStun", "appliesShatter", "delayedAppliesShatter", "appliesProvoke")) CardSpecFields.of(n)
    }

    @Test fun eachFieldChangesOnlyTheCopyAndOriginalValueReadsTheCatalogue() {
        val card = CardAbilityId.SENTENCA_EM_CONTAGEM
        val rank = CardRank.SILVER
        val catalogueSpec = RulesetCatalogue.cardDefinition(card, config).spec(rank)
        val catalogueBefore = RulesetCatalogue.cardDefinition(card, config)
        for (field in CardSpecFields.all) {
            val original = field.get(catalogueSpec)
            val value = if (field.isBoolean) 1 - original else original + 7
            val change = Change(card, rank, field.name, value)
            val adjusted = change.apply(config)
            val spec = RulesetCatalogue.cardDefinition(card, adjusted).spec(rank)
            assertEquals(field.name, value, field.get(spec))
            for (other in CardSpecFields.all.filter { it !== field }) assertEquals("${field.name} mexeu em ${other.name}", other.get(catalogueSpec), other.get(spec))
            assertEquals("outro rank intacto", RulesetCatalogue.cardDefinition(card, config).spec(CardRank.GOLD), RulesetCatalogue.cardDefinition(card, adjusted).spec(CardRank.GOLD))
            assertEquals("${field.name}: originalValue lê o catálogo", original, change.originalValue())
            assertEquals("o catálogo não mudou", catalogueBefore, RulesetCatalogue.cardDefinition(card, config))
            assertTrue(config.cardOverrides.isEmpty() || card !in config.cardOverrides)
            // Parse do texto da variável.
            assertEquals(change, Change.parse("${card.code}:SILVER:${field.name}=$value"))
        }
    }

    @Test fun booleanFieldsAcceptOnlyZeroOrOneAndUnknownFieldsFail() {
        try { Change(CardAbilityId.GAIOLA_DE_PRISMAS, CardRank.SILVER, "appliesStun", 2).apply(config); fail("booleano com 2") } catch (_: IllegalArgumentException) {}
        try { Change.parse("gaiola_de_prismas:SILVER:naoExiste=1"); fail("campo inexistente") } catch (_: IllegalStateException) {}
        val two = Adjustment.parse("gaiola_de_prismas:BRONZE:bossChargeReduction=0+gaiola_de_prismas:GOLD:appliesStun=0")
        val cfg = two.apply(config)
        assertEquals(0, RulesetCatalogue.cardDefinition(CardAbilityId.GAIOLA_DE_PRISMAS, cfg).spec(CardRank.BRONZE).bossChargeReduction)
        assertEquals(false, RulesetCatalogue.cardDefinition(CardAbilityId.GAIOLA_DE_PRISMAS, cfg).spec(CardRank.GOLD).appliesStun)
        assertNotEquals(cfg, config)
        try { Adjustment.parse("gaiola_de_prismas:BRONZE:baseDamage=0+fio_condutor:BRONZE:baseDamage=0"); fail("duas cartas") } catch (_: IllegalArgumentException) {}
    }
}

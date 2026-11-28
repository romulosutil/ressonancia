package br.com.ressonancia.core

import br.com.ressonancia.core.content.CardRankSpec
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A1-03: every integer written in the card/ultimate/keyword texts of the catalogue must come from the numeric
 * fields next to it (CardRankSpec / UltimateDefinition / RulesetConfig), for every supported ruleset. Only tests:
 * a divergence is listed, never fixed here (the texts are UI copy, owned by a content decision).
 */
class CatalogueTextNumbersContractTest {
    /** Supported rulesets and the candidates under study (T.3-cand, T.3-cand2: their card overrides and Resistência text are checked too). */
    private val everyRuleset get() = RulesetCatalogue.supportedRulesets.values + RulesetCatalogue.candidateRulesets.values

    private fun ints(text: String): List<Int> = Regex("[0-9]+").findAll(text).map { it.value.toInt() }.toList()

    /** Numbers a rank may legitimately quote. 1 is allowed everywhere as a structural count ("1 inimigo", "1 ação", "1 rank"). */
    private fun allowed(s: CardRankSpec): Set<Int> = setOf(1, s.baseDamage, s.secondaryEnemyDamage, s.scorchStacksToApply, s.selfGuardGain,
        s.allyGuardGain, s.allHeroesGuardGain, s.veilReflectionAmount, s.postureDamageReductionPct, s.postureCounterAttack,
        s.rhenNextAttackBonusFixed, s.promotionMaxTargets,
        // 0.6.0 Etapa 5 (técnicas de Voltéria): every new numeric field joins the contract.
        s.syncBonusFixed, s.bossChargeReduction, s.selfNextAttackBonusFixed, s.delayedDamage,
        // 0.7.0 OP-2 (golpes múltiplos).
        s.hits).filter { it != 0 }.toSet()

    private fun required(s: CardRankSpec): Map<String, Int> = listOf(
        "baseDamage" to s.baseDamage, "secondaryEnemyDamage" to s.secondaryEnemyDamage, "selfGuardGain" to s.selfGuardGain,
        "allyGuardGain" to s.allyGuardGain, "allHeroesGuardGain" to s.allHeroesGuardGain, "veilReflectionAmount" to s.veilReflectionAmount,
        "postureDamageReductionPct" to s.postureDamageReductionPct, "postureCounterAttack" to s.postureCounterAttack,
        "rhenNextAttackBonusFixed" to s.rhenNextAttackBonusFixed,
        "syncBonusFixed" to s.syncBonusFixed, "bossChargeReduction" to s.bossChargeReduction,
        "selfNextAttackBonusFixed" to s.selfNextAttackBonusFixed, "delayedDamage" to s.delayedDamage,
        "hits" to if (s.hits > 1) s.hits else 0
    ).filter { it.second != 0 }.toMap()

    @Test
    fun cardRankTextsQuoteTheirOwnNumbers() {
        val problems = mutableListOf<String>()
        for (config in everyRuleset) for ((ability, def) in RulesetCatalogue.cardsFor(config)) for ((rank, s) in def.ranks) {
            val where = "${config.rulesetVersion} $ability/$rank"
            val text = s.effectTextPt
            val found = ints(text)
            for ((field, value) in required(s)) if (value !in found) problems += "$where: $field=$value não aparece em \"$text\""
            for (n in found) if (n !in allowed(s)) problems += "$where: texto cita $n sem campo correspondente em \"$text\""
            if (s.scorchStacksToApply > 0 && !text.contains("${s.scorchStacksToApply} acúmulo")) problems += "$where: Chamuscar ${s.scorchStacksToApply} ausente"
            if (s.promotionMaxTargets > 0 && !Regex("(Promova|até) ${s.promotionMaxTargets} carta").containsMatchIn(text)) problems += "$where: alvos de promoção ${s.promotionMaxTargets} ausentes"
            // Mechanic flags must be named in the text.
            val flags = listOf(
                s.hitsAllEnemies to "todos os inimigos", s.removesGuardBeforeHit to "Remova a Guarda", s.appliesFreeze to "ongel",
                s.appliesStun to "Atordoar", s.appliesShatter to "Estilhaçar", s.appliesProvoke to "miram você",
                s.appliesPostureDebuffImmunity to "imune", s.appliesVeilDebuffProtection to "anula", s.exilesEntireStackOnPlay to "Exílio",
                (s.scorchStacksToApply > 0) to "Chamuscar",
                (s.syncBonusFixed > 0) to "Sincronia", (s.bossChargeReduction > 0) to "de Carga",
                // OP-3 (Passo 2): the golpe adiado says when it lands, and its Estilhaçar is named.
                (s.delayedDamage > 0) to "No fim do turno", s.delayedAppliesShatter to "Estilhaçar"
            )
            for ((on, needle) in flags) if (on && !text.contains(needle)) problems += "$where: efeito \"$needle\" ausente em \"$text\""
            // targetSummaryPt: only "1" and the promotion target count.
            for (n in ints(s.targetSummaryPt)) if (n != 1 && n != s.promotionMaxTargets) problems += "$where: resumo de alvo cita $n em \"${s.targetSummaryPt}\""
        }
        assertTrue("Divergências texto x número nas cartas:\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun ultimateTextsQuoteTheirNumbersForEverySupportedRuleset() {
        for (config in everyRuleset) {
            val rhen = RulesetCatalogue.ultimateDefinition(HeroId.RHEN, config)
            assertEquals(config.rulesetVersion, config.rhenUltimateDamage, rhen.baseDamage)
            assertEquals(config.rulesetVersion, listOf(config.rhenUltimateDamage), ints(rhen.effectTextPt))
            val ilsa = RulesetCatalogue.ultimateDefinition(HeroId.ILSA, config)
            assertEquals(config.rulesetVersion, listOf(ilsa.baseDamage, ilsa.bossChargeReduction, ilsa.allHeroesGuardGain), ints(ilsa.effectTextPt))
        }
    }

    @Test
    fun keywordTextsQuoteTheRulesetNumbersForEverySupportedRuleset() {
        val words = mapOf(1 to "um", 2 to "dois", 3 to "três")
        for (config in everyRuleset) {
            val k = RulesetCatalogue.keywordExplanationsPt(config)
            val v = config.rulesetVersion
            assertEquals(v, listOf(config.scorchPctPerStack, config.scorchDurationTurns, config.scorchMaxStacks), ints(k.getValue("Chamuscar")))
            assertEquals(v, listOf(config.shatterBonusPct), ints(k.getValue("Estilhaçar")))
            val resist = words.getValue(config.resistanceFutureTurnsAfterApplication)
            // The number comes from resistanceFutureTurnsAfterApplication, never a fixed "dois" (D1 §8.5).
            for (other in words.values.filter { it != resist }) assertTrue("$v cita \"$other turnos seguintes\"", !k.getValue("Congelar").contains("$other turnos seguintes") && !k.getValue("Atordoar").contains("$other turnos seguintes"))
            assertTrue("$v Congelar: \"$resist turnos seguintes\"", k.getValue("Congelar").contains("$resist turnos seguintes"))
            assertTrue("$v Atordoar: \"$resist turnos seguintes\"", k.getValue("Atordoar").contains("$resist turnos seguintes"))
            for ((name, text) in k) if (name !in setOf("Chamuscar", "Estilhaçar")) assertEquals("$v $name sem inteiros soltos", emptyList<Int>(), ints(text))
        }
    }
}

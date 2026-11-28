package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.bot.utility.UtilityWeights
import br.com.ressonancia.core.content.BotUtilityCatalogue
import br.com.ressonancia.core.content.BotUtilityCatalogue.Consideration
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.JourneyConsequence
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardAbilityId.*
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.playtest.SidegradeParity.BotVariant
import br.com.ressonancia.core.playtest.SidegradeParity.Duo
import br.com.ressonancia.core.playtest.SidegradeParity.Era
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * 0.6.0 Etapa 9, Passo 1 (B9.1–B9.5, B9.10): a estrutura do harness de paridade por era, sem rodar a medição. Pares e perfis de cada era,
 * coleção, políticas, duplas, saídas e os perfis-variante do bot.
 */
class SidegradeParityStructureTest {

    @Test fun presentPairsAreExactlyTheNineOf0111InTheSameOrder() {
        // A ordem e os ids de entregas/evidencias-0.6.0/sidegrade-paridade.csv (01/11).
        val expected = listOf(
            "corte_solar_vs_impacto_alvorecer", "lamina_ascendente_vs_impacto_alvorecer", "brado_rubro_vs_investida_rubra",
            "lanca_de_cristal_vs_prisao_cristal", "nevasca_fina_vs_prisao_cristal", "geada_protetora_vs_veu_espelhado",
            "bigorna_firme_vs_postura_leao", "runa_da_fissura_vs_elo_inspiracao", "ponte_de_geada_vs_ponte_flamejante"
        )
        assertEquals(expected, SidegradeParity.pairs(Era.PRESENTE).map { it.id })
    }

    @Test fun volteriaPairsAreTheThirteenOfB93() {
        val expected = mapOf(
            CANHAO_DE_FORJA to IMPACTO_ALVORECER, NUCLEO_GIRATORIO to IMPACTO_ALVORECER,
            QUEDA_DA_BIGORNA to INVESTIDA_RUBRA, MARTELO_DO_COLOSSO to INVESTIDA_RUBRA,
            FORNALHA_AZUL to POSTURA_LEAO, ULTIMO_COMPASSO to POSTURA_LEAO,
            GAIOLA_DE_PRISMAS to PRISAO_CRISTAL, SENTENCA_EM_CONTAGEM to PRISAO_CRISTAL,
            FIO_CONDUTOR to ELO_INSPIRACAO, IGNICAO_COMPARTILHADA to ELO_INSPIRACAO,
            COLMEIA_DE_LUZ to VEU_ESPELHADO, ESPELHO_REVERSO to VEU_ESPELHADO,
            ALVORADA_DUPLA to PONTE_FLAMEJANTE
        )
        val pairs = SidegradeParity.pairs(Era.VOLTERIA)
        assertEquals(13, pairs.size)
        assertEquals(expected, pairs.associate { it.alt to it.base })
        assertEquals("na ordem do catálogo", CardAbilityId.entries.filter { it in expected.keys }, pairs.map { it.alt })
        assertTrue("todas novas (fora do J.1)", pairs.all { it.isNew })
        assertTrue("nenhuma à venda hoje (PS-1 A)", pairs.none { it.onSale })
        // O defeito latente da Etapa 2: nenhuma carta de Voltéria cai nos pares do Presente, e vice-versa.
        assertTrue(SidegradeParity.pairs(Era.PRESENTE).none { it.alt in expected.keys })
    }

    @Test fun j4TechniquePairsAreAll18TechniquesAgainstJ4BaseKit() {
        val pairs = SidegradeParity.pairs(Era.TECNICAS_J4)
        assertEquals(18, pairs.size)
        assertEquals(RulesetCatalogue.j4TechniqueAbilities, pairs.map { it.alt }.toSet())
        val j4BaseSet = HeroId.entries.flatMap { CollectionCatalogue.baseAbilities(it, RulesetCatalogue.rulesetJ4) }.toSet()
        for (p in pairs) {
            assertTrue("${p.alt.code}: base ${p.base.code} deve ser do kit base J.4", p.base in j4BaseSet)
            assertEquals(CollectionCatalogue.ownerOf(p.alt), p.owner)
            assertTrue(p.isNew)
        }
        val owned = SidegradeParity.ownedFor(SidegradeParity.collectionPairs(Era.TECNICAS_J4), RulesetCatalogue.rulesetJ4)
        for (h in HeroId.entries) {
            assertTrue(CollectionCatalogue.baseAbilities(h, RulesetCatalogue.rulesetJ4).all { it in owned.getValue(h) })
            assertTrue(CollectionCatalogue.j4TechniqueAbilities(h).all { it in owned.getValue(h) })
        }
    }

    private fun combatKeysOfAct(def: JourneyDefinition, act: Int): Set<String> =
        def.acts[act - 1].options.flatMap { o -> o.consequences.filterIsInstance<JourneyConsequence.Combat>() }.map { it.combatKey }.toSet()

    @Test fun encounterKeysExistInTheJourneyOfTheirEraAtTheirAct() {
        for (era in Era.entries) for (enc in era.encounters) {
            assertTrue("${era.code}: a luta ${enc.combatKey} sumiu do ato ${enc.act} de ${era.definition.id}",
                enc.combatKey in combatKeysOfAct(era.definition, enc.act))
        }
        assertEquals(listOf("sinal", "bonde", "executor", "aurora", "mercado"), Era.VOLTERIA.encounters.map { it.combatKey })
        assertEquals(listOf("rastros", "caravana", "sentinela", "kael"), Era.PRESENTE.encounters.map { it.combatKey })
        assertEquals("4 perfis no critério, o mercado só relatório", 4, Era.VOLTERIA.encounters.count { it.role.inCriteria })
        assertEquals(Era.VOLTERIA, Era.parse("futuro_volteria"))
        assertEquals(Era.PRESENTE, Era.parse(null))
    }

    @Test fun collectionPerEraHasNoVolteriaCardInThePresentAndEveryAlternativeInVolteria() {
        val present = SidegradeParity.ownedFor(SidegradeParity.collectionPairs(Era.PRESENTE))
        val volteria = SidegradeParity.ownedFor(SidegradeParity.collectionPairs(Era.VOLTERIA))
        val presentAlts = SidegradeParity.pairs(Era.PRESENTE).map { it.alt }.toSet()
        val volteriaAlts = SidegradeParity.pairs(Era.VOLTERIA).map { it.alt }.toSet()
        for (h in HeroId.entries) {
            val base = CollectionCatalogue.baseAbilities(h).toSet()
            val own = { alts: Set<CardAbilityId> -> alts.filter { CollectionCatalogue.ownerOf(it) == h || CollectionCatalogue.ownerOf(it) == null }.toSet() }
            assertEquals(base + own(presentAlts), present.getValue(h))
            assertEquals(base + own(presentAlts) + own(volteriaAlts), volteria.getValue(h))
        }
        // Lâmina, Nevasca (ato 2) e Brado, Lança (ato 4): a jornada de Voltéria as empresta; com a coleção da era, ninguém precisa.
        for (c in listOf(LAMINA_ASCENDENTE, NEVASCA_FINA, BRADO_RUBRO, LANCA_DE_CRISTAL, ALVORADA_DUPLA))
            assertTrue(c.code, c in volteria.getValue(CollectionCatalogue.ownerOf(c) ?: HeroId.RHEN))
    }

    @Test fun settingsPerEraFollowPb6AndB95() {
        val p = SidegradeParity.Settings.fromEnv { null }
        assertEquals(Era.PRESENTE, p.era)
        assertEquals(BotPolicyId.BRIDGE_7, p.competentPolicy)
        assertEquals(listOf(Duo.NOV, Duo.COMP), p.duos)
        assertEquals(1000, p.seedsNov); assertEquals(1000, p.seedsComp)
        assertEquals(Profile.NOVATO to Profile.NOVATO, p.pairOf(Duo.NOV))
        assertEquals(Profile.BOT to Profile.BOT, p.pairOf(Duo.COMP))
        assertNull("Presente: o rótulo de 01/11 (o do cenário)", p.seedLabelFor(Duo.COMP))

        val v = SidegradeParity.Settings.fromEnv { if (it == "SIDEGRADE_ERA") "futuro_volteria" else null }
        assertEquals(Era.VOLTERIA, v.era)
        assertEquals(BotPolicyId.UTILITY_8, v.competentPolicy)
        assertEquals(Duo.entries.toList(), v.duos)
        assertEquals(Profile.BOT_UTILITY to Profile.BOT_UTILITY, v.pairOf(Duo.COMP))
        assertEquals(Profile.NOVATO to Profile.BOT_UTILITY, v.pairOf(Duo.NOV_BOT))
        assertEquals(Profile.BOT_UTILITY to Profile.NOVATO, v.pairOf(Duo.BOT_NOV))
        assertEquals(GameMode.SOLO_BOT, Duo.NOV_BOT.mode); assertEquals(HeroId.RHEN, Duo.NOV_BOT.humanHero)
        assertEquals(HeroId.ILSA, Duo.BOT_NOV.humanHero); assertEquals(GameMode.LOCAL_DUO, Duo.COMP.mode)
        assertTrue(Duo.NOV.inVerdict && Duo.COMP.inVerdict && !Duo.NOV_BOT.inVerdict && !Duo.BOT_NOV.inVerdict)
        // Voltéria: o rótulo das seeds não leva o perfil, então as configurações do bot da P19 saem pareadas.
        assertEquals(v.seedLabelFor(Duo.COMP), v.copy(botVariant = BotVariant.G0H0).seedLabelFor(Duo.COMP))
        assertEquals(Profile.BOT_UTILITY_G0H0, v.copy(botVariant = BotVariant.G0H0).botProfile)
        // Diagnóstico: SIDEGRADE_BOT_POLICY força a outra política.
        val forced = SidegradeParity.Settings.fromEnv { if (it == "SIDEGRADE_BOT_POLICY") "bridge-8-utilidade" else null }
        assertEquals(Profile.BOT_UTILITY, forced.botProfile)
        for (s in listOf(p, v, forced) + BotVariant.entries.map { v.copy(botVariant = it) }) SidegradeParity.checkBotProfiles(s)
    }

    @Test fun variantProfilesDeclareThePolicyAndUseTheHarnessWeights() {
        for (pr in listOf(Profile.BOT_UTILITY_G0H0, Profile.BOT_UTILITY_G0H0M0, Profile.BOT_UTILITY_CAT)) {
            assertTrue(pr.code, pr.isBot)
            assertEquals(pr.code, BotPolicyId.UTILITY_8, pr.botPolicy)
        }
        assertNull(Profile.BOT_UTILITY.utilityWeights)
        assertNull(Profile.NOVATO.botPolicy)
        val g0h0 = Profile.BOT_UTILITY_G0H0.utilityWeights!!
        val g0h0m0 = Profile.BOT_UTILITY_G0H0M0.utilityWeights!!
        val cat = Profile.BOT_UTILITY_CAT.utilityWeights!!
        for (c in Consideration.entries) {
            val zero = c == Consideration.FOCUS || c == Consideration.SYNC
            assertEquals(c.code, if (zero) 0L else BotUtilityCatalogue.weight(c), g0h0.weight(c))
            assertEquals(c.code, if (zero) 0L else BotUtilityCatalogue.weight(c), g0h0m0.weight(c))
            assertEquals(c.code, BotUtilityCatalogue.weight(c), cat.weight(c))
        }
        assertEquals(BotUtilityCatalogue.HYSTERESIS_MARGIN, g0h0.hysteresisMargin)
        assertEquals(0L, g0h0m0.hysteresisMargin)
        assertEquals(BotUtilityCatalogue.HYSTERESIS_MARGIN, cat.hysteresisMargin)
        assertTrue(UtilityWeights.CATALOGUE.let { w -> Consideration.entries.all { w.weight(it) == BotUtilityCatalogue.weight(it) } })
        // Os perfis antigos não mudam de ordinal (o enum só cresce no fim).
        assertEquals(10, Profile.BOT_UTILITY.ordinal)
        assertEquals(listOf(Profile.BOT_UTILITY_G0H0, Profile.BOT_UTILITY_G0H0M0, Profile.BOT_UTILITY_CAT), Profile.entries.drop(11))
    }

    /**
     * B9.10 (Revisão GD 04/11): o caminho das variantes (o parâmetro interno do planejador) com os pesos do catálogo joga exatamente como o
     * `BOT_UTILITY` de produção: as mesmas lutas, evento a evento, numa rodada reduzida de Voltéria em bot+bot.
     */
    @Test fun variantPathWithCatalogueWeightsPlaysLikeBotUtility() {
        val label = "etapa9/teste/costura"
        fun journeys(p: Profile) = (1L..2L).map { seed ->
            JourneyPlaytestHarness.runJourney(seed, JourneyPlaytestHarness.Scenario(p to p, GameMode.LOCAL_DUO, seedLabel = label),
                definition = Era.VOLTERIA.definition, config = SidegradeParity.config)
        }
        val prod = journeys(Profile.BOT_UTILITY)
        val seam = journeys(Profile.BOT_UTILITY_CAT)
        for ((a, b) in prod.zip(seam)) {
            assertTrue(a.violations.isEmpty() && b.violations.isEmpty())
            assertEquals("mesmas lutas", a.combats.map { "${it.act}/${it.combatKey}/${it.attempt}/${it.outcome}/${it.turns}/${it.eventsSha}" },
                b.combats.map { "${it.act}/${it.combatKey}/${it.attempt}/${it.outcome}/${it.turns}/${it.eventsSha}" })
            assertEquals(JourneyPlaytestHarness.digestProjection(a.finalAdventure), JourneyPlaytestHarness.digestProjection(b.finalAdventure))
        }
    }

    @Test fun outputsNeverGoToThe0111Folder() {
        val root = SidegradeParity.projectRoot()
        val p = SidegradeParity.Settings()
        assertEquals(File(root, "entregas/evidencias-0.6.0/etapa-9-medicao/presente-bridge7").canonicalFile,
            SidegradeParityEvidence.outputDir(p, root).canonicalFile)
        assertEquals(File(root, "entregas/evidencias-0.6.0/etapa-9-medicao").canonicalFile,
            SidegradeParityEvidence.outputDir(SidegradeParity.Settings(era = Era.VOLTERIA), root).canonicalFile)
        assertEquals(File(root, "entregas/evidencias-0.7.0/etapa-b-medicao").canonicalFile,
            SidegradeParityEvidence.outputDir(SidegradeParity.Settings(era = Era.TECNICAS_J4), root).canonicalFile)
        assertEquals("sidegrade-", SidegradeParityEvidence.csvPrefix(Era.PRESENTE))
        assertEquals("sidegrade-volteria-", SidegradeParityEvidence.csvPrefix(Era.VOLTERIA))
        assertEquals("sidegrade-tecnicas-j4-", SidegradeParityEvidence.csvPrefix(Era.TECNICAS_J4))
        try {
            SidegradeParityEvidence.outputDir(p.copy(outDir = "entregas/evidencias-0.6.0"), root)
            fail("a pasta de 01/11 não pode receber saída")
        } catch (e: IllegalStateException) {
            assertTrue(e.message!!.contains("regra de ouro 5"))
        }
        assertFalse(SidegradeParityEvidence.outputDir(p.copy(outDir = "entregas/evidencias-0.6.0/etapa-9-medicao/x"), root).canonicalFile ==
            SidegradeParityEvidence.legacyDir(root).canonicalFile)
    }
}

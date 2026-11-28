package br.com.ressonancia.core.era

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.EraRule
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.OverloadCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

/**
 * Era como dado (Etapa 4, Passo 1, B4.1/B4.5): o catálogo de eras e de variantes da Sobrecarga, a era da jornada e do ato, o caminho da
 * regra até a luta (modifiersFor -> CombatModifiers -> deriveConfig, sem `when` na definição) e a paridade dos saves J.1/J.2 do Presente,
 * byte a byte iguais aos de antes dos campos novos.
 */
class EraCatalogueTest {
    /** O mesmo formato do save do app (SaveRepository: encodeDefaults = true). */
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    private fun sha(text: String) = MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

    @Test fun theCatalogueHasThePresentWithoutRuleAndVolteriaWithTheStandardRede() {
        val presente = EraCatalogue.era(EraCatalogue.PRESENTE)
        assertEquals(0, presente.order)
        assertNull(presente.rule)
        val volteria = EraCatalogue.era(EraCatalogue.FUTURO_VOLTERIA)
        assertEquals(1, volteria.order)
        assertEquals(EraRule.Overload(OverloadCatalogue.REDE_PADRAO), volteria.rule)
        assertNull(EraCatalogue.overloadVariantIdOf(EraCatalogue.PRESENTE))
        assertEquals(OverloadCatalogue.REDE_PADRAO, EraCatalogue.overloadVariantIdOf(EraCatalogue.FUTURO_VOLTERIA))
        assertThrows(IllegalArgumentException::class.java) { EraCatalogue.era("passado_molde") }
    }

    @Test fun theOverloadNumbersLiveInOnePlaceAndTheTwoOtherVariantsAreOnlyData() {
        val padrao = OverloadCatalogue.variant(OverloadCatalogue.REDE_PADRAO)
        assertEquals(3, padrao.threshold)
        assertEquals(25, padrao.attackBonusPct)
        assertEquals(3, padrao.guardLossDivisor)
        assertEquals(1, padrao.risePerTurn)
        // Passo 2: as torções por inimigo são dos inimigos de Voltéria (Aurora na Fase 2, Segurança Cromado), com os números do catálogo.
        assertEquals(mapOf(br.com.ressonancia.core.model.EnemyKind.AURORA_PERPETUA to OverloadCatalogue.PHASE2_RISE_PER_TURN), padrao.phase2RiseByKind)
        assertEquals(mapOf(br.com.ressonancia.core.model.EnemyKind.SEGURANCA_CROMADO to OverloadCatalogue.OVERLOAD_INTENT_GUARD_BONUS), padrao.overloadIntentGuardBonusByKind)
        assertEquals(2, OverloadCatalogue.PHASE2_RISE_PER_TURN)
        assertEquals(5, OverloadCatalogue.OVERLOAD_INTENT_GUARD_BONUS)
        val instavel = OverloadCatalogue.variant(OverloadCatalogue.REDE_INSTAVEL)
        assertEquals(2, instavel.threshold)
        assertEquals(15, instavel.attackBonusPct)
        assertEquals(padrao.phase2RiseByKind, instavel.phase2RiseByKind)
        assertEquals(padrao.overloadIntentGuardBonusByKind, instavel.overloadIntentGuardBonusByKind)
        val apagao = OverloadCatalogue.variant(OverloadCatalogue.REDE_APAGAO)
        assertNull(apagao.threshold)
        assertFalse(apagao.enabled)
        // B4.3: Voltéria não paga; o Presente paga.
        assertTrue(EraCatalogue.isPayable(EraCatalogue.PRESENTE))
        assertFalse(EraCatalogue.isPayable(EraCatalogue.FUTURO_VOLTERIA))
        assertFalse(EraCatalogue.isPayable("passado_molde"))
    }

    @Test fun aJourneyIsOfThePresentByDefaultAndAnActInheritsOrOverridesTheEra() {
        assertEquals(EraCatalogue.PRESENTE, JourneyCatalogue.world1.eraId)
        assertTrue(JourneyCatalogue.world1.acts.all { it.eraId == null })
        assertTrue(JourneyCatalogue.world1.acts.indices.all { JourneyCatalogue.world1.eraIdOf(it) == EraCatalogue.PRESENTE })
        val future = JourneyCatalogue.world1.copy(id = "era_test_inherit", eraId = EraCatalogue.FUTURO_VOLTERIA)
        assertEquals(EraCatalogue.FUTURO_VOLTERIA, future.eraIdOf(0))
        val mixed = JourneyCatalogue.world1.copy(
            id = "era_test_override",
            acts = JourneyCatalogue.world1.acts.mapIndexed { i, a -> if (i == 0) a.copy(eraId = EraCatalogue.FUTURO_VOLTERIA) else a }
        )
        assertEquals(EraCatalogue.FUTURO_VOLTERIA, mixed.eraIdOf(0))
        assertEquals(EraCatalogue.PRESENTE, mixed.eraIdOf(1))
        assertThrows(IllegalArgumentException::class.java) { JourneyCatalogue.world1.copy(id = "era_test_bad", eraId = "nenhuma") }
        assertThrows(IllegalArgumentException::class.java) {
            JourneyDefinition("era_test_bad_act", "x", JourneyCatalogue.world1.acts.mapIndexed { i, a -> if (i == 0) a.copy(eraId = "nenhuma") else a })
        }
    }

    @Test fun theRuleReachesTheConfigThroughTheModifiersOnly() {
        val presente = JourneyBalance.modifiersFor(1, emptyList(), 140, 140)
        assertNull(presente.overloadVariantId)
        assertNull(JourneyBalance.deriveConfig(RulesetCatalogue.localJourneyRuleset, presente).overload)
        val volteria = JourneyBalance.modifiersFor(1, emptyList(), 140, 140, eraId = EraCatalogue.FUTURO_VOLTERIA)
        assertEquals(OverloadCatalogue.REDE_PADRAO, volteria.overloadVariantId)
        assertEquals(
            OverloadCatalogue.variant(OverloadCatalogue.REDE_PADRAO),
            JourneyBalance.deriveConfig(RulesetCatalogue.localJourneyRuleset, volteria).overload
        )
        // rede_apagao: a variante existe como dado, mas não liga a regra (sem Rede na luta).
        val apagao = volteria.copy(overloadVariantId = OverloadCatalogue.REDE_APAGAO)
        assertNull(JourneyBalance.deriveConfig(RulesetCatalogue.localJourneyRuleset, apagao).overload)
        // Nenhum ruleset do catálogo traz a regra por conta própria.
        for (cfg in listOf<RulesetConfig>(RulesetCatalogue.rulesetT1, RulesetCatalogue.rulesetJ1, RulesetCatalogue.localJourneyRuleset)) {
            assertNull(cfg.rulesetVersion, cfg.overload)
        }
    }

    private fun fightOf(definition: JourneyDefinition, config: RulesetConfig = RulesetCatalogue.localJourneyRuleset): AdventureState {
        var a = AdventureEngine.createNewJourney(
            "era_fight", "se_fight", 7L, GameMode.LOCAL_DUO, HeroId.RHEN, definition = definition,
            config = config, owned = CollectionCatalogue.initialUnlocked, decks = DeckSelection.default(), provasEnabled = true
        )
        a = AdventureEngine.commitChoice(a, "opt_j1_vila", "c1")
        a = AdventureEngine.commitChoice(a, JourneyDirector.OPT_DECK_CONFIRM, "c2")
        return a
    }

    @Test fun aFightOfAnEraWithOverloadStartsWithRedeZeroAndAPresentFightHasNoRede() {
        val future = fightOf(JourneyCatalogue.world1.copy(id = "era_test_volteria_fight", eraId = EraCatalogue.FUTURO_VOLTERIA))
        val c = future.activeCombat!!
        assertEquals(0, c.gridMeter)
        assertFalse(c.overloadThisTurn)
        assertEquals(OverloadCatalogue.REDE_PADRAO, c.modifiers!!.overloadVariantId)
        assertNotNull(RulesetCatalogue.configFor(c).overload)

        val present = fightOf(JourneyCatalogue.world1).activeCombat!!
        assertNull(present.gridMeter)
        assertNull(present.modifiers!!.overloadVariantId)
        assertNull(RulesetCatalogue.configFor(present).overload)

        // Mesma luta, mesma seed: a era só acrescenta a Rede (nada mais muda no início da luta).
        assertEquals(present, c.copy(gridMeter = null, modifiers = c.modifiers!!.copy(overloadVariantId = null)))
    }

    /** Estado com uma luta aberta (ato 1, vila), no formato do save; com Provas no J.2 (local), sem no J.1 (como as salas remotas). */
    private fun midJourney(config: RulesetConfig, provas: Boolean): AdventureState {
        var a = AdventureEngine.createNewJourney("era_save", "se_save", 7L, GameMode.LOCAL_DUO, HeroId.RHEN,
            config = config, owned = CollectionCatalogue.initialUnlocked, decks = DeckSelection.default(), provasEnabled = provas)
        a = AdventureEngine.commitChoice(a, "opt_j1_vila", "c1")
        a = AdventureEngine.commitChoice(a, JourneyDirector.OPT_DECK_CONFIRM, "c2")
        return a
    }

    /**
     * SHA-256 do JSON (formato do save) de [midJourney] gravado ANTES de `gridMeter`, `overloadThisTurn`, `overloadAttackBonusSpentBy`,
     * `CombatModifiers.overloadVariantId` e das eras existirem (bateria da refatoração da Guarda central, Passo 1.A).
     */
    private val j1SaveSha256BeforeEras = "81ad68536887484a5ed7ffea24923bf5c63b79eb3453db98ccc9e4278cb1e5c7"
    private val j2SaveSha256BeforeEras = "3eab676508f9d709634bc7b2844dd4ee4c566e0c35dcb109bcb66d6470490b39"

    @Test fun presentSavesJ1AndJ2AreByteIdenticalToTheSchemaBeforeTheEras() {
        for ((cfg, provas, expected) in listOf(
            Triple(RulesetCatalogue.rulesetJ1, false, j1SaveSha256BeforeEras),
            Triple(RulesetCatalogue.localJourneyRuleset, true, j2SaveSha256BeforeEras)
        )) {
            // Etapa 7 (B7.9): os bytes de antes são conferidos sobre a projeção sem `journey.narratorDecisions` (a mesma do digest das
            // jornadas): o registro das decisões (que tem o próprio `eraId`) é gravado em todo save novo e é o único campo que ela zera.
            val mid = midJourney(cfg, provas)
            assertTrue(mid.journey!!.narratorDecisions.isNotEmpty())
            val text = json.encodeToString(AdventureState.serializer(), br.com.ressonancia.core.playtest.JourneyPlaytestHarness.digestProjection(mid))
            for (field in listOf("gridMeter", "overloadThisTurn", "overloadAttackBonusSpentBy", "overloadVariantId", "eraId")) {
                assertFalse("${cfg.rulesetVersion}: $field", text.contains(field))
            }
            assertEquals(cfg.rulesetVersion, expected, sha(text))
        }
    }

    @Test fun anOverloadSaveRoundTripsAndAnOldSaveWithoutTheFieldsLoadsWithoutRede() {
        val future = fightOf(JourneyCatalogue.world1.copy(id = "era_test_volteria_save", eraId = EraCatalogue.FUTURO_VOLTERIA))
        val text = json.encodeToString(AdventureState.serializer(), future)
        assertTrue(text.contains("\"gridMeter\":0"))
        assertTrue(text.contains("\"overloadVariantId\":\"rede_padrao\""))
        assertEquals(future, json.decodeFromString(AdventureState.serializer(), text))

        // Um save de antes dos campos (sem gridMeter nem a variante) carrega como luta sem Rede.
        val root = json.parseToJsonElement(text).jsonObject
        val combat = root.getValue("activeCombat").jsonObject
        val mods = combat.getValue("modifiers").jsonObject
        val old = JsonObject(root + ("activeCombat" to JsonObject(combat - "gridMeter" + ("modifiers" to JsonObject(mods - "overloadVariantId"))))).toString()
        val loaded = json.decodeFromString(AdventureState.serializer(), old).activeCombat!!
        assertNull(loaded.gridMeter)
        assertNull(loaded.modifiers!!.overloadVariantId)
        assertNull(RulesetCatalogue.configFor(loaded).overload)
    }
}

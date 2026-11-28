package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckRules
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.ContextualHelpTopic
import br.com.ressonancia.core.rules.GameEngine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

/**
 * Ponte da dupla na jornada (eras-e-economia §2.6, D): a Ponte escolhida chega ao estado da jornada, à luta (as 3 cópias em cada deck), à
 * repetição e aos textos; uma Ponte fora do ruleset do save, ou não desbloqueada, é recusada; e um save com a Ponte base serializa igual
 * ao de antes do campo (byte a byte), enquanto um save antigo, sem o campo, carrega com a Ponte base.
 */
class JourneyBridgeTest {
    /** O mesmo formato do save do app (SaveRepository: encodeDefaults = true). */
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private var n = 0
    private fun cid() = "b_${n++}"

    /** Perfil com tudo comprado: a Ponte de Geada fica na lista de cada herói, como faz PlayerCollection.unlock. */
    private val ownedAll: Map<HeroId, Set<CardAbilityId>> =
        HeroId.entries.associateWith { CollectionCatalogue.ownedAbilities(it).toSet() + CollectionCatalogue.collectibleBridgeAbilities }
            // 0.6.0 Etapa 5: the técnicas de Voltéria (Alvorada Dupla included) never enter a collection; they are only loaned.
            .mapValues { (_, cards) -> cards - RulesetCatalogue.volteriaAbilities }
    private val ownedBase: Map<HeroId, Set<CardAbilityId>> = CollectionCatalogue.initialUnlocked

    private fun journey(
        config: RulesetConfig = RulesetCatalogue.localJourneyRuleset,
        owned: Map<HeroId, Set<CardAbilityId>>? = ownedAll,
        bridge: CardAbilityId = CardAbilityId.PONTE_DE_GEADA,
        provas: Boolean = true,
        seed: Long = 11L
    ): AdventureState = AdventureEngine.createNewJourney(
        "jb_$seed", "sb_$seed", seed, GameMode.LOCAL_DUO, HeroId.RHEN, config = config, owned = owned,
        decks = DeckSelection.default().withBridge(bridge), provasEnabled = provas
    )

    /** Primeiro ato pela vila: vai direto ao passo de deck. */
    private fun atDeck(a: AdventureState): AdventureState {
        val d = AdventureEngine.commitChoice(a, "opt_j1_vila", cid())
        assertEquals(JourneyPhase.DECK, d.journey!!.phase)
        return d
    }

    private fun bridgesOf(c: CombatState): Map<HeroId, List<CardAbilityId>> = HeroId.entries.associateWith { h ->
        HeroId.entries.flatMap { holder -> c.hero(holder).hand.flatMap { it.members } + c.hero(holder).drawPile + c.hero(holder).discardPile }
            .filter { it.owner == h && it.cardType == CardType.BRIDGE }.map { it.abilityId }
    }

    @Test fun ponteDeGeadaChosenAtTheStartReachesEveryFightAndTheRetry() {
        val a = journey()
        assertEquals(CardAbilityId.PONTE_DE_GEADA, a.journey!!.bridgeAbility)
        val fight = AdventureEngine.commitChoice(atDeck(a), JourneyDirector.OPT_DECK_CONFIRM, cid())
        val c = fight.activeCombat!!
        for ((h, bridges) in bridgesOf(c)) assertEquals("$h", List(3) { CardAbilityId.PONTE_DE_GEADA }, bridges)
        assertEquals("Ponte de Geada", GameEngine.bridgeNameInPlay(c, RulesetCatalogue.configFor(c)))
        // a repetição usa a mesma Ponte (mesmos IDs físicos e donos)
        val r = AdventureEngine.retryCurrentCombatWithFullHp(fight, cid()).activeCombat!!
        assertEquals(bridgesOf(c), bridgesOf(r))
        // e o save leva a escolha (o campo aparece só fora do padrão)
        val saved = json.encodeToString(AdventureState.serializer(), fight)
        assertTrue(saved.contains("\"bridgeAbility\":\"PONTE_DE_GEADA\""))
        assertEquals(fight, json.decodeFromString(AdventureState.serializer(), saved))
    }

    @Test fun theBridgeCanBeChangedOnlyAtTheDeckStepAndOnlyToAValidOne() {
        val start = journey(bridge = CardAbilityId.PONTE_FLAMEJANTE)
        assertEquals(CardAbilityId.PONTE_FLAMEJANTE, start.journey!!.bridgeAbility)
        assertEquals("fora do passo de deck nada muda", start, JourneyDirector.selectBridge(start, CardAbilityId.PONTE_DE_GEADA, cid()))
        val deck = atDeck(start)
        assertEquals(listOf(CardAbilityId.PONTE_FLAMEJANTE, CardAbilityId.PONTE_DE_GEADA), JourneyDirector.availableBridges(deck))
        val geada = JourneyDirector.selectBridge(deck, CardAbilityId.PONTE_DE_GEADA, "pick")
        assertEquals(CardAbilityId.PONTE_DE_GEADA, JourneyDirector.effectiveBridge(geada))
        assertEquals("idempotente pelo id", geada, JourneyDirector.selectBridge(geada, CardAbilityId.PONTE_FLAMEJANTE, "pick"))
        assertEquals("só Pontes", geada, JourneyDirector.selectBridge(geada, CardAbilityId.IMPACTO_ALVORECER, cid()))
        val c = JourneyDirector.confirmDeck(geada, cid()).activeCombat!!
        for ((h, bridges) in bridgesOf(c)) assertEquals("$h", List(3) { CardAbilityId.PONTE_DE_GEADA }, bridges)
        // Perfil sem a Geada: recusada na criação e no passo de deck.
        val base = atDeck(journey(owned = ownedBase))
        assertEquals(CardAbilityId.PONTE_FLAMEJANTE, base.journey!!.bridgeAbility)
        assertEquals(listOf(CardAbilityId.PONTE_FLAMEJANTE), JourneyDirector.availableBridges(base))
        assertTrue(JourneyDirector.validateBridge(base, CardAbilityId.PONTE_DE_GEADA).any { "desbloqueada" in it })
        assertEquals(base, JourneyDirector.selectBridge(base, CardAbilityId.PONTE_DE_GEADA, cid()))
        // ...mas aceita se o app informar a compra feita agora (owned atualizado)
        assertTrue(JourneyDirector.validateBridge(base, CardAbilityId.PONTE_DE_GEADA, ownedAll).isEmpty())
    }

    @Test fun aBridgeOutsideTheSaveRulesetIsRefusedAndJ1AlwaysPlaysTheBasePonte() {
        val j1 = journey(config = RulesetCatalogue.rulesetJ1)
        assertEquals("J.1 não tem a Ponte de Geada", CardAbilityId.PONTE_FLAMEJANTE, j1.journey!!.bridgeAbility)
        val deck = atDeck(j1)
        assertEquals(listOf(CardAbilityId.PONTE_FLAMEJANTE), JourneyDirector.availableBridges(deck, ownedAll))
        assertTrue(JourneyDirector.validateBridge(deck, CardAbilityId.PONTE_DE_GEADA, ownedAll).any { "não existe nas regras 5.0-J.1" in it })
        assertEquals(deck, JourneyDirector.selectBridge(deck, CardAbilityId.PONTE_DE_GEADA, cid(), ownedAll))
        // um estado J.1 adulterado com a Geada cai na Ponte base na luta
        val forged = deck.copy(journey = deck.journey!!.copy(bridgeAbility = CardAbilityId.PONTE_DE_GEADA))
        assertEquals(CardAbilityId.PONTE_FLAMEJANTE, JourneyDirector.effectiveBridge(forged))
        val c = JourneyDirector.confirmDeck(forged, cid()).activeCombat!!
        for ((h, bridges) in bridgesOf(c)) assertEquals("$h", List(3) { CardAbilityId.PONTE_FLAMEJANTE }, bridges)
        assertTrue(DeckRules.validateBridge(CardAbilityId.PONTE_DE_GEADA, RulesetCatalogue.rulesetJ1).isNotEmpty())
        assertEquals(listOf(CardAbilityId.PONTE_FLAMEJANTE), DeckRules.availableBridges(RulesetCatalogue.rulesetJ1, ownedAll))
    }

    @Test fun testLoanedBridgesKeepTheirPhysicalCardsAcrossConfirmationSaveAndRetry() {
        val solvarra = atDeck(journey(config = RulesetCatalogue.rulesetJ4, owned = ownedBase))
        val volteria = AdventureEngine.createNewJourney(
            "jb_volteria", "sb_volteria", 11L, GameMode.SOLO_BOT, HeroId.RHEN,
            definition = JourneyCatalogue.volteria, config = RulesetCatalogue.rulesetJ2
        ).let { AdventureEngine.commitChoice(it, "opt_v1_mercado", cid()) }

        for ((deck, bridge) in listOf(solvarra to CardAbilityId.PONTE_DE_GEADA, volteria to CardAbilityId.ALVORADA_DUPLA)) {
            assertEquals(JourneyPhase.DECK, deck.journey!!.phase)
            val loans = setOf(bridge)
            val name = RulesetCatalogue.cardDefinition(bridge, RulesetCatalogue.configFor(deck)).namePt
            assertEquals(listOf(CardAbilityId.PONTE_FLAMEJANTE, bridge), JourneyDirector.availableBridges(deck, extraLoaned = loans))
            assertTrue(JourneyDirector.validateBridge(deck, bridge, extraLoaned = loans).isEmpty())
            val selected = JourneyDirector.selectBridge(deck, bridge, cid(), extraLoaned = loans)
            val resumedDeck = json.decodeFromString(AdventureState.serializer(), json.encodeToString(AdventureState.serializer(), selected))
            assertEquals(bridge, JourneyDirector.effectiveBridge(resumedDeck, loans))
            assertEquals(name, JourneyDirector.bridgeNamePt(resumedDeck, loans))
            assertTrue(name in AdventureEngine.currentValidatedScene(resumedDeck, extraLoaned = loans).narrativeTextPt)
            assertEquals(CardAbilityId.PONTE_FLAMEJANTE, JourneyDirector.effectiveBridge(resumedDeck))

            val started = JourneyDirector.confirmDeck(resumedDeck, cid(), extraLoaned = loans)
            assertEquals(bridge, started.journey!!.bridgeAbility)
            assertEquals(deck.journey!!.owned, started.journey!!.owned)
            assertEquals(deck.journey!!.loaned, started.journey!!.loaned)
            assertEquals(deck.journey!!.loanedBridges, started.journey!!.loanedBridges)
            val resumed = json.decodeFromString(AdventureState.serializer(), json.encodeToString(AdventureState.serializer(), started))
            assertEquals(started, resumed)
            val retry = AdventureEngine.retryCurrentCombatWithFullHp(resumed, cid(), extraLoaned = loans)
            val fallback = AdventureEngine.retryCurrentCombatWithFullHp(resumed, cid())
            fun physicalBridges(combat: CombatState): Set<PhysicalCard> = HeroId.entries.flatMap { holder ->
                val hero = combat.hero(holder)
                hero.hand.flatMap { it.members } + hero.drawPile + hero.discardPile
            }.filter { it.cardType == CardType.BRIDGE }.toSet()

            val physical = physicalBridges(started.activeCombat!!)
            assertEquals(6, physical.map { it.id }.distinct().size)
            assertEquals(physical, physicalBridges(retry.activeCombat!!))
            for (hero in HeroId.entries) {
                assertEquals(List(3) { bridge }, bridgesOf(resumed.activeCombat!!).getValue(hero))
                assertEquals(List(3) { CardAbilityId.PONTE_FLAMEJANTE }, bridgesOf(fallback.activeCombat!!).getValue(hero))
            }
        }
    }

    /** Estado J.1 (solo, com Provas desligadas, como as salas remotas) a meio da jornada e com uma luta aberta. */
    private fun j1MidJourney(): AdventureState {
        var a = AdventureEngine.createNewJourney("jb_save", "sb_save", 5L, GameMode.SOLO_BOT, HeroId.RHEN,
            config = RulesetCatalogue.rulesetJ1, owned = ownedBase, decks = DeckSelection.default())
        a = AdventureEngine.commitChoice(a, "opt_j1_vila", "c1")
        a = AdventureEngine.commitChoice(a, JourneyDirector.OPT_DECK_CONFIRM, "c2")
        return a
    }

    /**
     * SHA-256 do JSON (formato do save) de [j1MidJourney] gerado ANTES do campo `bridgeAbility` existir no esquema (o campo marcado como
     * `@Transient` só para gravar este valor). Com a Ponte base o save tem de continuar exatamente esses bytes.
     */
    private val j1SaveSha256BeforeTheField = "1c271a7296f359f752176cfab0390875f811428670900b00e0fcd377071eec67"

    @Test fun aJ1SaveWithTheBasePonteIsByteIdenticalToTheSchemaBeforeTheField() {
        // Etapa 7 (B7.9): os bytes de antes são conferidos sobre a projeção sem `journey.narratorDecisions` (a mesma do digest das
        // jornadas): o registro das decisões é gravado em todo save novo e é o único campo que a projeção zera.
        val mid = j1MidJourney()
        assertTrue(mid.journey!!.narratorDecisions.isNotEmpty())
        val text = json.encodeToString(AdventureState.serializer(), br.com.ressonancia.core.playtest.JourneyPlaytestHarness.digestProjection(mid))
        assertFalse(text.contains("bridgeAbility"))
        val sha = MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
        println("j1SaveSha256=$sha bytes=${text.length}")
        assertEquals(j1SaveSha256BeforeTheField, sha)
    }

    @Test fun anOldSaveWithoutTheFieldLoadsWithTheBasePonte() {
        val geada = AdventureEngine.commitChoice(atDeck(journey()), JourneyDirector.OPT_DECK_CONFIRM, cid())
        val text = json.encodeToString(AdventureState.serializer(), geada)
        // Remove o campo como se o save fosse de antes dele.
        val root = json.parseToJsonElement(text).jsonObject
        val journeyObj = root.getValue("journey").jsonObject
        assertTrue("bridgeAbility" in journeyObj)
        val old = JsonObject(root + ("journey" to JsonObject(journeyObj - "bridgeAbility"))).toString()
        val loaded = json.decodeFromString(AdventureState.serializer(), old)
        assertEquals(CardAbilityId.PONTE_FLAMEJANTE, loaded.journey!!.bridgeAbility)
        assertEquals(geada.journey!!.copy(bridgeAbility = CardAbilityId.PONTE_FLAMEJANTE), loaded.journey)
        // a luta já aberta no save segue com as cartas físicas que tem; a próxima usa a Ponte base
        assertEquals(geada.activeCombat, loaded.activeCombat)
    }

    @Test fun textsNameTheBridgeInPlayAndStayIdenticalWithTheBasePonte() {
        val geadaDeck = atDeck(journey())
        val flameDeck = atDeck(journey(bridge = CardAbilityId.PONTE_FLAMEJANTE))
        val geadaText = JourneyDirector.validatedScene(geadaDeck).narrativeTextPt
        val flameText = JourneyDirector.validatedScene(flameDeck).narrativeTextPt
        assertTrue(flameText, flameText.contains("3 habilidades por herói e as 3 Pontes Flamejantes."))
        assertTrue(geadaText, geadaText.contains("3 habilidades por herói e as 3 cópias da Ponte de Geada."))
        assertEquals("Ponte de Geada", JourneyDirector.bridgeNamePt(geadaDeck))
        // bênçãos e opção "Preparar a Ponte" nomeiam a Ponte da dupla
        val forte = JourneyBalance.perk(JourneyPerkId.PONTE_FORTE)
        assertEquals(forte.descriptionPt, forte.descriptionFor("Ponte Flamejante"))
        assertEquals("A Ponte de Geada causa +${JourneyBalance.PERK_BRIDGE_FIXED} de dano fixo.", forte.descriptionFor("Ponte de Geada"))
        val protetora = JourneyBalance.perk(JourneyPerkId.DUPLA_PONTE_PROTETORA).descriptionFor("Ponte de Geada")
        assertFalse(protetora, protetora.contains("Flamejante"))
        val prep = br.com.ressonancia.core.content.JourneyCatalogue.world1.acts.flatMap { it.options }.single { it.optionId == "opt_j3_ponte" }
        assertEquals(prep.narrativePt, prep.narrativeFor("Ponte Flamejante"))
        assertTrue(prep.narrativeFor("Ponte de Geada").endsWith("amplificar a Ponte de Geada."))
        // ajuda contextual
        assertEquals("Ponte Flamejante", ContextualHelpTopic.PONTE.titlePt("Ponte Flamejante"))
        assertEquals("Ponte de Geada", ContextualHelpTopic.PONTE.titlePt("Ponte de Geada"))
        val cfg = RulesetCatalogue.localJourneyRuleset
        assertEquals(ContextualHelpTopic.PONTE.tacticalTipPt(cfg), ContextualHelpTopic.PONTE.tacticalTipPt(cfg, "Ponte Flamejante"))
        assertFalse(ContextualHelpTopic.PONTE.tacticalTipPt(cfg, "Ponte de Geada").contains("Flamejante"))
        assertNotEquals(geadaText, flameText)
    }

    @Test fun deckRulesListOnlyTheRulesetAbilities() {
        val j1 = RulesetCatalogue.rulesetJ1
        assertFalse(CardAbilityId.BIGORNA_FIRME in DeckRules.abilitiesFor(HeroId.RHEN, j1))
        assertFalse(CardAbilityId.RUNA_DA_FISSURA in DeckRules.abilitiesFor(HeroId.ILSA, j1))
        for (h in HeroId.entries) {
            assertTrue(DeckRules.abilitiesFor(h, j1).containsAll(CollectionCatalogue.baseAbilities(h)))
            // a regra é a mesma do validador
            for (a in CollectionCatalogue.ownedAbilities(h)) {
                val deck = listOf(a) + CollectionCatalogue.baseAbilities(h).filter { it != a }.take(2)
                assertEquals("$a em J.1", a in DeckRules.abilitiesFor(h, j1), DeckRules.validate(h, deck, j1).isEmpty())
            }
        }
    }
}

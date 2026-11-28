package br.com.ressonancia.core.rules

import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.CardDefinition
import br.com.ressonancia.core.content.CardRankSpec
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckRules
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.effects.EffectOp
import br.com.ressonancia.core.rules.effects.HeroTargetSpec
import br.com.ressonancia.core.rules.effects.LegacyCardCompiler
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * 0.6.0 Etapa 5, Passo 1: as 12 técnicas de Voltéria sem golpe adiado (6 de Rhen, Gaiola, Fio, Ignição, Colmeia, Espelho e Alvorada Dupla),
 * com as ops novas OP-1 (Sincronia), OP-4 (corte de Carga em carta), P-2 (bônus do próximo Ataque em si) e a Guarda ao parceiro em
 * Inspiração (B5.1–B5.8, números da B5.2a). Cobre: números por carta e rank lidos do estado depois de jogar; prévia = resolução com e sem
 * Sobrecarga; as regras da Sincronia; OP-4 nos dois casos do Atordoar; Fornalha + Fio no teto; Postura repetida; não dominância; Espelho;
 * Alvorada (par, decks e envio); zona única com o bot.
 */
class VolteriaCardsTest {
    private val j2 = RulesetCatalogue.rulesetJ2
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private val volteriaMods: CombatModifiers = JourneyBalance.modifiersFor(1, emptyList(), 999, 999, eraId = EraCatalogue.FUTURO_VOLTERIA)

    private val rhenCards = listOf(
        CardAbilityId.CANHAO_DE_FORJA, CardAbilityId.NUCLEO_GIRATORIO, CardAbilityId.QUEDA_DA_BIGORNA,
        CardAbilityId.MARTELO_DO_COLOSSO, CardAbilityId.FORNALHA_AZUL, CardAbilityId.ULTIMO_COMPASSO
    )
    private val ilsaCards = listOf(
        CardAbilityId.GAIOLA_DE_PRISMAS, CardAbilityId.FIO_CONDUTOR, CardAbilityId.IGNICAO_COMPARTILHADA,
        CardAbilityId.COLMEIA_DE_LUZ, CardAbilityId.ESPELHO_REVERSO
    )
    private val allNew = rhenCards + ilsaCards + CardAbilityId.ALVORADA_DUPLA

    // ------------------------------------------------------------------ fixtures

    private var cardSeq = 0

    private fun stack(owner: HeroId, ability: CardAbilityId, rank: CardRank): HandStack {
        val def = RulesetCatalogue.cardDefinition(ability, j2)
        val card = PhysicalCard("${owner.name.lowercase()}_${ability.code}_t${cardSeq++}", owner, ability, def.cardType)
        return HandStack(ability, def.cardType, rank, listOf(card))
    }

    /**
     * A J.2 fight with empty piles and the given hands. [overload] = a Voltéria fight (journey modifiers of the era) in a Sobrecarga turn.
     * [deck] = the starting decks (a Ponte with Sincronia turns the tracking on).
     */
    private fun fight(
        enemies: List<EnemyKind> = listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO),
        rhenHand: List<HandStack> = emptyList(),
        ilsaHand: List<HandStack> = emptyList(),
        overload: Boolean = false,
        deck: DeckSelection? = null
    ): CombatState {
        val config = if (overload) JourneyBalance.deriveConfig(j2, volteriaMods) else j2
        val base = GameEngine.setupCombat("vt", "a1", 7L, enemies, config = config, deck = deck)
            .let { if (overload) it.copy(modifiers = volteriaMods, overloadThisTurn = true) else it }
        return base.copy(
            rhen = base.rhen.copy(hand = rhenHand, drawPile = emptyList(), discardPile = emptyList(), sparks = 0, careerSparksGained = 0),
            ilsa = base.ilsa.copy(hand = ilsaHand, drawPile = emptyList(), discardPile = emptyList(), sparks = 0, careerSparksGained = 0),
            enemies = base.enemies.map { it.copy(guard = 0) }
        )
    }

    private fun cfg(s: CombatState): RulesetConfig = RulesetCatalogue.configFor(s)

    /** Plays [stack] of [hero] right now through the engine's one card-play path (no turn, no enemy action). */
    private fun play(s: CombatState, hero: HeroId, stack: HandStack, target: ActionTarget, events: MutableList<CombatDomainEvent> = mutableListOf()): CombatState {
        val config = cfg(s)
        val def = RulesetCatalogue.cardDefinition(stack.abilityId, config)
        val ops = LegacyCardCompiler.compile(def, stack.rank)
        return GameEngine.resolveCardPlayEffect(s, hero, "1", stack.primaryPhysicalId, s.hero(hero).hand.indexOf(stack), stack, def, ops, target, events, config)
    }

    private fun plan(hero: HeroId, vararg actions: PlannedAction) = HeroTurnPlan(hero, paidActions = actions.toList())
    private fun playAction(stack: HandStack, target: ActionTarget) = PlannedAction(ActionVerb.PLAY, stack.primaryPhysicalId, target)
    private fun enemy(s: CombatState, i: Int = 0) = ActionTarget.EnemyTarget(s.enemies[i].instanceId)

    private fun resolve(s: CombatState, rhen: HeroTurnPlan = HeroTurnPlan(HeroId.RHEN), ilsa: HeroTurnPlan = HeroTurnPlan(HeroId.ILSA)): TurnResolutionResult =
        GameEngine.resolveTurn(s, rhen, ilsa, "vt_${cardSeq++}", autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = cfg(s))

    private fun cardHits(events: List<CombatDomainEvent>, hero: HeroId) =
        events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().filter { it.sourceHeroId == hero && !it.isReaction && !it.isResonance }

    // ------------------------------------------------------------------ catálogo

    @Test fun theTwelveCardsAreJ2OnlyOutOfTheShopWithTheirOwnersAndEra() {
        // Passo 2 added the 13th, the Sentença em Contagem (SentencaEmContagemTest).
        assertEquals(allNew.toSet() + CardAbilityId.SENTENCA_EM_CONTAGEM, RulesetCatalogue.volteriaAbilities)
        for (config in listOf(RulesetCatalogue.rulesetT1, RulesetCatalogue.rulesetT2, RulesetCatalogue.rulesetJ1) + RulesetCatalogue.candidateRulesets.values.filter { !it.baseKitJ4 })
            assertTrue(config.rulesetVersion, allNew.none { it in RulesetCatalogue.cardsFor(config) })
        for (id in allNew) {
            val def = RulesetCatalogue.cardDefinition(id, j2)
            assertTrue(id.code, id in RulesetCatalogue.cardsFor(j2))
            assertTrue(id.code, id in j2.unsoldAbilities && id !in j2.collectibleAbilities)
            assertFalse(id.code, CollectionCatalogue.isForSale(id))
            assertNull(id.code, CollectionCatalogue.priceOf(id))
            assertEquals(id.code, EraCatalogue.FUTURO_VOLTERIA, def.eraId)
            assertTrue(id.code, def.ranks.keys == CardRank.entries.toSet())
        }
        for (id in rhenCards) assertEquals(id.code, HeroId.RHEN, CollectionCatalogue.ownerOf(id))
        for (id in ilsaCards) assertEquals(id.code, HeroId.ILSA, CollectionCatalogue.ownerOf(id))
        assertNull(CollectionCatalogue.ownerOf(CardAbilityId.ALVORADA_DUPLA))
        assertTrue(CardAbilityId.ALVORADA_DUPLA in CollectionCatalogue.collectibleBridgeAbilities)
        // Every older card stays of the Presente; the shop of the Presente is unchanged.
        for ((id, def) in RulesetCatalogue.cardsFor(j2)) if (id !in RulesetCatalogue.volteriaAbilities) assertEquals(id.code, EraCatalogue.PRESENTE, def.eraId)
        assertEquals(7, CollectionCatalogue.forSale(j2).size)
        // Alternativa (mesmo dono e tipo), raridade, troca e sinergia (§4.3, sem dígitos).
        val expected = mapOf(
            CardAbilityId.CANHAO_DE_FORJA to (CardAbilityId.IMPACTO_ALVORECER to CardRarity.RARE),
            CardAbilityId.NUCLEO_GIRATORIO to (CardAbilityId.IMPACTO_ALVORECER to CardRarity.COMMON),
            CardAbilityId.QUEDA_DA_BIGORNA to (CardAbilityId.INVESTIDA_RUBRA to CardRarity.COMMON),
            CardAbilityId.MARTELO_DO_COLOSSO to (CardAbilityId.INVESTIDA_RUBRA to CardRarity.SIGNATURE),
            CardAbilityId.FORNALHA_AZUL to (CardAbilityId.POSTURA_LEAO to CardRarity.SIGNATURE),
            CardAbilityId.ULTIMO_COMPASSO to (CardAbilityId.POSTURA_LEAO to CardRarity.RARE),
            CardAbilityId.GAIOLA_DE_PRISMAS to (CardAbilityId.PRISAO_CRISTAL to CardRarity.RARE),
            CardAbilityId.FIO_CONDUTOR to (CardAbilityId.ELO_INSPIRACAO to CardRarity.COMMON),
            CardAbilityId.IGNICAO_COMPARTILHADA to (CardAbilityId.ELO_INSPIRACAO to CardRarity.RARE),
            CardAbilityId.COLMEIA_DE_LUZ to (CardAbilityId.VEU_ESPELHADO to CardRarity.COMMON),
            CardAbilityId.ESPELHO_REVERSO to (CardAbilityId.VEU_ESPELHADO to CardRarity.RARE),
            CardAbilityId.ALVORADA_DUPLA to (CardAbilityId.PONTE_FLAMEJANTE to CardRarity.SIGNATURE)
        )
        for ((id, alt) in expected) {
            val def = RulesetCatalogue.cardDefinition(id, j2)
            assertEquals(id.code, alt.first, def.alternativeTo)
            assertEquals(id.code, alt.second, def.rarity)
            assertEquals(id.code, RulesetCatalogue.cardDefinition(alt.first, j2).cardType, def.cardType)
            assertTrue(id.code, def.tradeoffTextPt!!.startsWith("Troca: "))
            assertTrue(id.code, Regex("[0-9]").find(def.synergyPt!!) == null)
        }
        assertEquals("O Fio Condutor de Ilsa e a Fornalha somam bônus no mesmo golpe, até o teto de bônus fixo.",
            RulesetCatalogue.cardDefinition(CardAbilityId.FORNALHA_AZUL, j2).synergyPt)
        assertFalse("B5.2a: a troca da Ignição não diz mais \"Ouro já na Prata\"",
            RulesetCatalogue.cardDefinition(CardAbilityId.IGNICAO_COMPARTILHADA, j2).tradeoffTextPt!!.contains("Ouro já na Prata"))
    }

    /** Os números da §4.2 com a B5.2a, campo a campo (o contrato texto × número é o CatalogueTextNumbersContractTest). */
    @Test fun catalogueNumbersAreThoseOfTheSection42WithTheB52aAdjustments() {
        fun s(id: CardAbilityId, r: CardRank) = RulesetCatalogue.cardDefinition(id, j2).spec(r)
        fun each(id: CardAbilityId, f: (CardRankSpec) -> Any) = CardRank.entries.map { f(s(id, it)) }
        assertEquals(listOf(6, 12, 32), each(CardAbilityId.CANHAO_DE_FORJA) { it.baseDamage })
        assertEquals(listOf(false, false, true), each(CardAbilityId.CANHAO_DE_FORJA) { it.removesGuardBeforeHit })
        assertEquals(listOf(Triple(8, true, 0), Triple(12, true, 1), Triple(18, true, 2)),
            each(CardAbilityId.NUCLEO_GIRATORIO) { Triple(it.baseDamage, it.removesGuardBeforeHit, it.scorchStacksToApply) })
        assertEquals(listOf(Triple(10, 0, 1), Triple(12, 4, 1), Triple(16, 8, 2)),
            each(CardAbilityId.QUEDA_DA_BIGORNA) { Triple(it.baseDamage, it.secondaryEnemyDamage, it.scorchStacksToApply) })
        assertEquals(listOf(Triple(5, 3, 0), Triple(8, 5, 0), Triple(13, 0, 8)),
            each(CardAbilityId.MARTELO_DO_COLOSSO) { Triple(it.baseDamage, it.selfGuardGain, it.allHeroesGuardGain) })
        assertTrue(each(CardAbilityId.MARTELO_DO_COLOSSO) { it.hitsAllEnemies }.all { it == true })
        assertEquals(listOf(Triple(10, 4, false), Triple(20, 6, false), Triple(20, 8, true)),
            each(CardAbilityId.FORNALHA_AZUL) { Triple(it.postureDamageReductionPct, it.selfNextAttackBonusFixed, it.appliesPostureDebuffImmunity) })
        assertTrue(each(CardAbilityId.FORNALHA_AZUL) { !it.appliesProvoke && it.postureCounterAttack == 0 }.all { it == true })
        // B5.2a: Último Compasso P "Provocar; contra-ataque 15"; O "Provocar; 15% menos dano; contra-ataque 22".
        assertEquals(listOf(Triple(true, 0, 6), Triple(true, 0, 15), Triple(true, 15, 22)),
            each(CardAbilityId.ULTIMO_COMPASSO) { Triple(it.appliesProvoke, it.postureDamageReductionPct, it.postureCounterAttack) })
        // B5.2a: Gaiola B "5 e reduza 1 de Carga"; P "6, Atordoar e reduza 1"; O "8, Atordoar e reduza 2".
        assertEquals(listOf(Triple(5, false, 1), Triple(6, true, 1), Triple(8, true, 2)),
            each(CardAbilityId.GAIOLA_DE_PRISMAS) { Triple(it.baseDamage, it.appliesStun, it.bossChargeReduction) })
        // B5.2a: Fio B +10; P +12 e 4 de Guarda ao parceiro; O +14 e 6.
        assertEquals(listOf(10 to 0, 12 to 4, 14 to 6), each(CardAbilityId.FIO_CONDUTOR) { it.rhenNextAttackBonusFixed to it.allyGuardGain })
        // Ignição: os números da §4.2 (a Prata igual ao Elo Prata do J.2).
        assertEquals(listOf(Triple(1, true, 0), Triple(1, false, 0), Triple(1, false, 4)),
            each(CardAbilityId.IGNICAO_COMPARTILHADA) { Triple(it.promotionMaxTargets, it.promotionOnlyBronzeTargets, it.rhenNextAttackBonusFixed) })
        assertTrue(each(CardAbilityId.IGNICAO_COMPARTILHADA) { !it.exilesEntireStackOnPlay }.all { it == true })
        // B5.2a: Colmeia O 14 a cada herói, sem proteção contra efeito negativo.
        assertEquals(listOf(5, 8, 14), each(CardAbilityId.COLMEIA_DE_LUZ) { it.allHeroesGuardGain })
        assertTrue(each(CardAbilityId.COLMEIA_DE_LUZ) { !it.appliesVeilDebuffProtection }.all { it == true })
        assertEquals(listOf(4 to 5, 6 to 8, 8 to 12), each(CardAbilityId.ESPELHO_REVERSO) { it.allyGuardGain to it.veilReflectionAmount })
        assertEquals(listOf(Triple(7, 5, false), Triple(12, 6, false), Triple(19, 8, true)),
            each(CardAbilityId.ALVORADA_DUPLA) { Triple(it.baseDamage, it.syncBonusFixed, it.appliesShatter) })
        assertEquals(setOf(HeroId.RHEN, HeroId.ILSA), RulesetCatalogue.cardDefinition(CardAbilityId.ALVORADA_DUPLA, j2).bridgePair)
    }

    /** A cartas-mundos §4.2 traz os números da B5.2a com a nota "ajuste Etapa 5" (o documento e o catálogo não divergem). */
    @Test fun cartasMundosSection42CarriesTheB52aNumbers() {
        val doc = listOf(File("../../docs/cartas-mundos-0.6.md"), File("../docs/cartas-mundos-0.6.md"), File("docs/cartas-mundos-0.6.md"))
            .firstOrNull { it.isFile } ?: error("docs/cartas-mundos-0.6.md não encontrado (cwd=${File(".").absolutePath})")
        val lines = doc.readLines()
        // The §4.2 table comes before the §4.3 one (art), which repeats the id in its first column.
        fun row(id: String) = lines.first { it.startsWith("| `$id` |") }
        assertTrue(row("colmeia_de_luz").contains("O: 14 de Guarda a cada herói"))
        assertTrue(row("gaiola_de_prismas").contains("B: 5 e reduza 1 de Carga do alvo (chefe ou elite). P: 6, Atordoar e reduza 1 de Carga. O: 8, Atordoar e reduza 2 de Carga"))
        assertTrue(row("fio_condutor").contains("B: o próximo Ataque do parceiro neste turno +10. P: +12 e 4 de Guarda ao parceiro. O: +14 e 6 de Guarda ao parceiro"))
        assertTrue(row("ultimo_compasso").contains("P: Provocar; contra-ataque 15. O: Provocar; 15% menos dano; contra-ataque 22"))
        assertFalse(row("ignicao_compartilhada").contains("Ouro já na Prata"))
        for (id in listOf("colmeia_de_luz", "gaiola_de_prismas", "fio_condutor", "ultimo_compasso", "ignicao_compartilhada"))
            assertTrue("$id sem a nota", row(id).contains("ajuste Etapa 5"))
    }

    // ------------------------------------------------------------------ números depois de jogar, por carta e rank

    @Test fun everyRankOfTheRhenAttacksDealsItsNumbers() {
        // [base, onda (ou todos), remove Guarda, Chamuscar, Guarda de Rhen, Guarda de Ilsa]
        data class E(val dmg: Int, val others: Int, val removes: Boolean, val scorch: Int, val rhenGuard: Int, val ilsaGuard: Int)
        val table = mapOf(
            CardAbilityId.CANHAO_DE_FORJA to listOf(E(6, 0, false, 0, 0, 0), E(12, 0, false, 0, 0, 0), E(32, 0, true, 0, 0, 0)),
            CardAbilityId.NUCLEO_GIRATORIO to listOf(E(8, 0, true, 0, 0, 0), E(12, 0, true, 1, 0, 0), E(18, 0, true, 2, 0, 0)),
            CardAbilityId.QUEDA_DA_BIGORNA to listOf(E(10, 0, false, 1, 0, 0), E(12, 4, false, 1, 0, 0), E(16, 8, false, 2, 0, 0)),
            CardAbilityId.MARTELO_DO_COLOSSO to listOf(E(5, 5, false, 0, 3, 0), E(8, 8, false, 0, 5, 0), E(13, 13, false, 0, 8, 8))
        )
        for ((id, ranks) in table) for ((i, e) in ranks.withIndex()) {
            val rank = CardRank.entries[i]
            val st = stack(HeroId.RHEN, id, rank)
            val s0 = fight(rhenHand = listOf(st)).let { s -> s.copy(enemies = s.enemies.mapIndexed { idx, en -> if (idx == 0) en.copy(guard = 5) else en }) }
            val events = mutableListOf<CombatDomainEvent>()
            val s1 = play(s0, HeroId.RHEN, st, enemy(s0), events)
            val where = "${id.code} $rank"
            val hits = cardHits(events, HeroId.RHEN)
            val main = hits.first { it.targetEnemyId == s0.enemies[0].instanceId }
            assertEquals(where, e.dmg, main.rawDamage)
            assertEquals(where, e.removes, events.any { it is CombatDomainEvent.GuardRemovedBeforeHit })
            if (!e.removes) assertEquals("$where: a Guarda absorve", minOf(5, e.dmg), main.absorbedByGuard)
            val others = hits.filter { it.targetEnemyId != s0.enemies[0].instanceId }
            if (e.others > 0) {
                assertEquals(where, 2, others.size)
                assertTrue(where, others.all { it.rawDamage == e.others })
            } else assertTrue(where, others.isEmpty())
            assertEquals(where, e.scorch, s1.enemies[0].scorchStacks)
            assertEquals(where, e.rhenGuard, s1.rhen.guard)
            assertEquals(where, e.ilsaGuard, s1.ilsa.guard)
        }
    }

    @Test fun everyRankOfTheRhenPosturesSetsItsNumbers() {
        data class E(val reduction: Int, val counter: Int, val provoke: Boolean, val immune: Boolean, val own: Int)
        val table = mapOf(
            CardAbilityId.FORNALHA_AZUL to listOf(E(10, 0, false, false, 4), E(20, 0, false, false, 6), E(20, 0, false, true, 8)),
            CardAbilityId.ULTIMO_COMPASSO to listOf(E(0, 6, true, false, 0), E(0, 15, true, false, 0), E(15, 22, true, false, 0))
        )
        for ((id, ranks) in table) for ((i, e) in ranks.withIndex()) {
            val rank = CardRank.entries[i]
            val st = stack(HeroId.RHEN, id, rank)
            val s0 = fight(rhenHand = listOf(st))
            val s1 = play(s0, HeroId.RHEN, st, ActionTarget.HeroTarget(HeroId.RHEN))
            val where = "${id.code} $rank"
            assertEquals(where, e.reduction, s1.rhen.postureDamageReductionPct)
            assertEquals(where, e.counter, s1.rhen.postureCounterAttack)
            assertEquals(where, e.provoke, s1.rhen.hasProvoke)
            assertEquals(where, e.immune, s1.rhen.postureDebuffImmunity)
            assertEquals(where, e.own, s1.selfNextAttackBonusFixed[HeroId.RHEN] ?: 0)
            assertEquals("$where: o bônus é de Rhen, não do parceiro", 0, s1.rhen.nextAttackBonusFixed)
            assertEquals(where, 0, s1.rhen.guard)
        }
    }

    @Test fun everyRankOfTheIlsaCardsSetsItsNumbers() {
        for (rank in CardRank.entries) {
            val where = rank.name
            // Gaiola: dano, Atordoar e corte de Carga (evento de Carga com o nome da carta) num chefe com Carga 3.
            val gaiola = stack(HeroId.ILSA, CardAbilityId.GAIOLA_DE_PRISMAS, rank)
            val g0 = fight(enemies = listOf(EnemyKind.KAEL), ilsaHand = listOf(gaiola)).let { s -> s.copy(enemies = s.enemies.map { it.copy(charge = 3) }) }
            val ge = mutableListOf<CombatDomainEvent>()
            val g1 = play(g0, HeroId.ILSA, gaiola, enemy(g0), ge)
            val spec = RulesetCatalogue.cardDefinition(CardAbilityId.GAIOLA_DE_PRISMAS, j2).spec(rank)
            assertEquals("gaiola $where", spec.baseDamage, cardHits(ge, HeroId.ILSA).single().rawDamage)
            assertEquals("gaiola $where", spec.appliesStun, g1.enemies[0].isControlledThisTurn)
            val cut = ge.filterIsInstance<CombatDomainEvent.BossChargeChanged>().single { it.reasonPt.startsWith("Gaiola de Prismas") }
            assertEquals("gaiola $where", spec.bossChargeReduction, cut.oldCharge - cut.newCharge)
            assertEquals("gaiola $where", "Gaiola de Prismas removeu ${spec.bossChargeReduction} de Carga", cut.reasonPt)

            // Fio: bônus no próximo Ataque de Rhen e Guarda para Rhen.
            val fio = stack(HeroId.ILSA, CardAbilityId.FIO_CONDUTOR, rank)
            val f0 = fight(ilsaHand = listOf(fio))
            val f1 = play(f0, HeroId.ILSA, fio, ActionTarget.HeroTarget(HeroId.RHEN))
            assertEquals("fio $where", listOf(10, 12, 14)[rank.ordinal], f1.rhen.nextAttackBonusFixed)
            assertEquals("fio $where", listOf(0, 4, 6)[rank.ordinal], f1.rhen.guard)
            assertEquals("fio $where", 0, f1.ilsa.guard)
            assertTrue("fio $where: conta como a Inspiração do turno", f1.eloResolvedThisTurn)

            // Ignição: promove 1 carta (Bronze no Bronze; até Ouro na Prata e no Ouro); Ouro +4 no próximo Ataque. Sem Exílio.
            val target = stack(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, if (rank == CardRank.BRONZE) CardRank.BRONZE else CardRank.SILVER)
            val ign = stack(HeroId.ILSA, CardAbilityId.IGNICAO_COMPARTILHADA, rank)
            val i0 = fight(rhenHand = listOf(target), ilsaHand = listOf(ign))
            val i1 = play(i0, HeroId.ILSA, ign, ActionTarget.PromotionTargets(listOf(target.primaryPhysicalId)))
            assertEquals("ignição $where", target.rank.promoteByOne(), i1.rhen.hand.single().rank)
            assertTrue("ignição $where", i1.rhen.hand.single().inspired)
            assertEquals("ignição $where", listOf(0, 0, 4)[rank.ordinal], i1.rhen.nextAttackBonusFixed)
            assertFalse("ignição $where", LegacyCardCompiler.compile(CardAbilityId.IGNICAO_COMPARTILHADA, rank, j2).any { it is EffectOp.ExileStackOnPlay })
            if (rank == CardRank.BRONZE) {
                // O Bronze só promove Bronze.
                val silver = stack(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardRank.SILVER)
                val ign2 = stack(HeroId.ILSA, CardAbilityId.IGNICAO_COMPARTILHADA, rank)
                val x = play(fight(rhenHand = listOf(silver), ilsaHand = listOf(ign2)), HeroId.ILSA, ign2, ActionTarget.PromotionTargets(listOf(silver.primaryPhysicalId)))
                assertEquals(CardRank.SILVER, x.rhen.hand.single().rank)
            }

            // Colmeia: Guarda a cada herói.
            val col = stack(HeroId.ILSA, CardAbilityId.COLMEIA_DE_LUZ, rank)
            val c1 = play(fight(ilsaHand = listOf(col)), HeroId.ILSA, col, ActionTarget.None)
            assertEquals("colmeia $where", listOf(5, 8, 14)[rank.ordinal], c1.rhen.guard)
            assertEquals("colmeia $where", listOf(5, 8, 14)[rank.ordinal], c1.ilsa.guard)
            assertFalse("colmeia $where: sem proteção (B5.2a)", c1.rhen.veilDebuffProtection || c1.ilsa.veilDebuffProtection)

            // Espelho: Guarda e devolução no herói escolhido.
            val esp = stack(HeroId.ILSA, CardAbilityId.ESPELHO_REVERSO, rank)
            val e1 = play(fight(ilsaHand = listOf(esp)), HeroId.ILSA, esp, ActionTarget.HeroTarget(HeroId.RHEN))
            assertEquals("espelho $where", listOf(4, 6, 8)[rank.ordinal], e1.rhen.guard)
            assertEquals("espelho $where", listOf(5, 8, 12)[rank.ordinal], e1.rhen.veilReflection)
            assertEquals("espelho $where", 0, e1.ilsa.guard)
        }
    }

    @Test fun everyRankOfTheAlvoradaDealsItsNumbersAndGoldShatters() {
        for (rank in CardRank.entries) {
            val st = stack(HeroId.RHEN, CardAbilityId.ALVORADA_DUPLA, rank)
            val s0 = fight(rhenHand = listOf(st), deck = DeckSelection.default().withBridge(CardAbilityId.ALVORADA_DUPLA))
            val events = mutableListOf<CombatDomainEvent>()
            val s1 = play(s0, HeroId.RHEN, st, enemy(s0), events)
            assertEquals(rank.name, listOf(7, 12, 19)[rank.ordinal], cardHits(events, HeroId.RHEN).single().rawDamage)
            assertEquals(rank.name, rank == CardRank.GOLD, s1.enemies[0].hasShatter)
        }
    }

    // ------------------------------------------------------------------ prévia = resolução

    /** Para cada carta nova e rank, com e sem Sobrecarga: o dano previsto em cada inimigo é o da resolução; a Guarda é a do ganho central. */
    @Test fun previewEqualsResolutionForEveryNewCardAndRankWithAndWithoutOverload() {
        var damageChecks = 0
        var guardChecks = 0
        for (overload in listOf(false, true)) for (id in allNew) for (rank in CardRank.entries) {
            val owner = CollectionCatalogue.ownerOf(id) ?: HeroId.RHEN
            val st = stack(owner, id, rank)
            val promoTarget = stack(owner.partner(), if (owner == HeroId.ILSA) CardAbilityId.IMPACTO_ALVORECER else CardAbilityId.PRISAO_CRISTAL, CardRank.BRONZE)
            val hands = if (owner == HeroId.RHEN) listOf(st) to listOf(promoTarget) else listOf(promoTarget) to listOf(st)
            val s0 = fight(rhenHand = hands.first, ilsaHand = hands.second, overload = overload,
                enemies = if (id == CardAbilityId.GAIOLA_DE_PRISMAS) listOf(EnemyKind.KAEL, EnemyKind.ECO_LOBO) else listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO))
                .let { s -> s.copy(enemies = s.enemies.mapIndexed { i, e -> if (i == 0) e.copy(guard = 6, scorchStacks = 1, scorchTurnsRemaining = 2) else e }) }
            val config = cfg(s0)
            val where = "${id.code} $rank sobrecarga=$overload"
            val ops = LegacyCardCompiler.compile(id, rank, config)
            val eval = PlanAssistanceRules.evaluateCardOptions(s0, owner, HeroTurnPlan(owner), st, config)
            val target: ActionTarget = when {
                ops.any { it is EffectOp.Promote } -> ActionTarget.PromotionTargets(listOf(promoTarget.primaryPhysicalId))
                ops.any { it is EffectOp.Damage } -> enemy(s0)
                ops.any { it is EffectOp.GainGuard && it.target == HeroTargetSpec.CHOSEN_HERO } -> ActionTarget.HeroTarget(owner.partner())
                else -> ActionTarget.HeroTarget(owner)
            }
            val res = resolve(s0, rhen = if (owner == HeroId.RHEN) plan(HeroId.RHEN, playAction(st, target)) else HeroTurnPlan(HeroId.RHEN),
                ilsa = if (owner == HeroId.ILSA) plan(HeroId.ILSA, playAction(st, target)) else HeroTurnPlan(HeroId.ILSA))
            val hits = cardHits(res.events, owner)
            val damage = ops.filterIsInstance<EffectOp.Damage>().firstOrNull()
            if (damage != null) {
                val main = eval.enemyTargetPreviews.single { it.enemyId == s0.enemies[0].instanceId }
                assertEquals(where, main.predictedReceivedDamage, hits.first { it.targetEnemyId == s0.enemies[0].instanceId }.receivedDamage)
                assertEquals(where, main.predictedHpLost, hits.first { it.targetEnemyId == s0.enemies[0].instanceId }.hpLost)
                damageChecks++
                for (other in s0.enemies.drop(1)) {
                    val event = hits.firstOrNull { it.targetEnemyId == other.instanceId } ?: continue
                    val predicted = if (damage.target == br.com.ressonancia.core.rules.effects.EnemyTargetSpec.ALL_ENEMIES) {
                        eval.enemyTargetPreviews.single { it.enemyId == other.instanceId }.predictedReceivedDamage
                    } else GameEngine.previewCardHitAgainstEnemy(s0, owner, st, other, config, isSecondaryTarget = true)!!.receivedDamage
                    assertEquals("$where onda", predicted, event.receivedDamage)
                    damageChecks++
                }
            } else {
                assertTrue("$where: sem dano", hits.isEmpty())
            }
            // Guarda: the resolution gives exactly the central gain the preview quotes (Sobrecarga included).
            val guardEvents = res.events.filterIsInstance<CombatDomainEvent.GuardGainedByHero>().filter { it.sourcePt.startsWith(RulesetCatalogue.cardDefinition(id, j2).namePt) }
            for (op in ops.filterIsInstance<EffectOp.GainGuard>()) {
                val expected = HeroGuardRules.guardGainFor(s0, op.amount, config)
                assertTrue("$where Guarda ${op.amount} -> $expected: $guardEvents", guardEvents.any { it.amount == expected })
                if (overload && damage == null && expected != op.amount) assertTrue("$where: ${eval.playConsequencePt}", eval.playConsequencePt.contains("Sobrecarga: $expected de Guarda"))
                guardChecks++
            }
        }
        assertTrue("checagens de dano: $damageChecks", damageChecks >= 40)
        assertTrue("checagens de Guarda: $guardChecks", guardChecks >= 20)
    }

    // ------------------------------------------------------------------ Sincronia (OP-1)

    private val alvoradaDeck = DeckSelection.default().withBridge(CardAbilityId.ALVORADA_DUPLA)

    @Test fun syncCountsWhenThePartnerHitFirstEvenIfTheGuardAbsorbedItAndThePreviewShowsBothValues() {
        for (rank in CardRank.entries) {
            val alv = stack(HeroId.RHEN, CardAbilityId.ALVORADA_DUPLA, rank)
            val prisao = stack(HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, CardRank.BRONZE)
            val s0 = fight(rhenHand = listOf(alv), ilsaHand = listOf(prisao), deck = alvoradaDeck)
                .let { s -> s.copy(enemies = s.enemies.mapIndexed { i, e -> if (i == 0) e.copy(guard = 40) else e }) }
            assertTrue(s0.syncTracking)
            val spec = RulesetCatalogue.cardDefinition(CardAbilityId.ALVORADA_DUPLA, j2).spec(rank)
            val preview = PlanAssistanceRules.evaluateCardOptions(s0, HeroId.RHEN, HeroTurnPlan(HeroId.RHEN), alv, j2)
                .enemyTargetPreviews.single { it.enemyId == s0.enemies[0].instanceId }
            assertEquals(rank.name, spec.baseDamage, preview.predictedReceivedDamage)
            assertEquals(rank.name, spec.baseDamage + spec.syncBonusFixed, preview.syncDamage)
            // Ilsa has the Iniciativa: her Prisão (absorbed whole by the Guarda) resolves before Rhen's Alvorada.
            val res = resolve(s0, rhen = plan(HeroId.RHEN, playAction(alv, enemy(s0))), ilsa = plan(HeroId.ILSA, playAction(prisao, enemy(s0))))
            val ilsaHit = cardHits(res.events, HeroId.ILSA).single()
            assertEquals("a Guarda absorveu tudo", ilsaHit.receivedDamage, ilsaHit.absorbedByGuard)
            assertEquals(rank.name, preview.syncDamage, cardHits(res.events, HeroId.RHEN).single().receivedDamage)
        }
        // Without the partner's hit: the plain value of the preview.
        val alv = stack(HeroId.RHEN, CardAbilityId.ALVORADA_DUPLA, CardRank.BRONZE)
        val s0 = fight(rhenHand = listOf(alv), deck = alvoradaDeck)
        val res = resolve(s0, rhen = plan(HeroId.RHEN, playAction(alv, enemy(s0))))
        assertEquals(7, cardHits(res.events, HeroId.RHEN).single().receivedDamage)
    }

    @Test fun syncCountsTheSupremoOfThePartnerAndThePonteSentToTheOtherHero() {
        // Ilsa's Supremo hits every enemy first; Rhen's Alvorada then gets its Sincronia.
        val alv = stack(HeroId.RHEN, CardAbilityId.ALVORADA_DUPLA, CardRank.SILVER)
        val s0 = fight(rhenHand = listOf(alv), deck = alvoradaDeck).let { it.copy(ilsa = it.ilsa.copy(ultimateState = UltimateState.READY)) }
        val res = resolve(s0, rhen = plan(HeroId.RHEN, playAction(alv, enemy(s0))), ilsa = plan(HeroId.ILSA, PlannedAction(ActionVerb.ULTIMATE, null, enemy(s0))))
        assertEquals(12 + 6, cardHits(res.events, HeroId.RHEN).single().rawDamage)
        // The Alvorada played by Ilsa (an Ponte of Rhen sent to her) reads Rhen as the partner: Rhen's card hit first.
        val impacto = stack(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardRank.BRONZE)
        val sent = stack(HeroId.RHEN, CardAbilityId.ALVORADA_DUPLA, CardRank.BRONZE)
        val s1 = fight(rhenHand = listOf(impacto), ilsaHand = listOf(sent), deck = alvoradaDeck).copy(initiative = HeroId.RHEN)
        val res1 = resolve(s1, rhen = plan(HeroId.RHEN, playAction(impacto, enemy(s1))), ilsa = plan(HeroId.ILSA, playAction(sent, enemy(s1))))
        assertEquals(7 + 5, cardHits(res1.events, HeroId.ILSA).single().rawDamage)
    }

    @Test fun ownHitReactionsAndResonanceNeverCountForTheSync() {
        // Own hit: Rhen hits the target and then plays the Alvorada on it: no Sincronia.
        val impacto = stack(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardRank.BRONZE)
        val alv = stack(HeroId.RHEN, CardAbilityId.ALVORADA_DUPLA, CardRank.BRONZE)
        val s0 = fight(rhenHand = listOf(impacto, alv), deck = alvoradaDeck)
        val res = resolve(s0, rhen = plan(HeroId.RHEN, playAction(impacto, enemy(s0)), playAction(alv, enemy(s0))))
        assertEquals(listOf(12, 7), cardHits(res.events, HeroId.RHEN).map { it.rawDamage })

        // Reactions: the Espelho/Véu reflection and the counter-attack of a turn with no card hit leave the log empty.
        val esp = stack(HeroId.ILSA, CardAbilityId.ESPELHO_REVERSO, CardRank.GOLD)
        val leao = stack(HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardRank.SILVER)
        val s1 = fight(enemies = listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), rhenHand = listOf(leao), ilsaHand = listOf(esp), deck = alvoradaDeck)
        val res1 = resolve(s1, rhen = plan(HeroId.RHEN, playAction(leao, ActionTarget.HeroTarget(HeroId.RHEN))),
            ilsa = plan(HeroId.ILSA, playAction(esp, ActionTarget.HeroTarget(HeroId.RHEN))))
        assertTrue("houve reação", res1.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().any { it.isReaction })
        assertTrue(res1.nextState.partnerHitsThisTurn.hits.isEmpty())

        // Same flags as EnemyRules (reaction) and the Ressonância (no hero): nothing is recorded.
        val s2 = fight(deck = alvoradaDeck)
        val target = s2.enemies[0].instanceId
        val afterReaction = DamageAndEffectsRules.applyDamageToEnemy(s2, HeroId.ILSA, "Reflexão", target, 12, isAttackCard = false, isBridgeCard = false,
            removesGuardBeforeHit = false, isFixedReactionOrResonance = true, isReaction = true, isResonance = false, eventsOut = mutableListOf(), config = j2)
        val afterResonance = DamageAndEffectsRules.applyDamageToEnemy(afterReaction, null, "Ressonância Dupla", target, 20, isAttackCard = false, isBridgeCard = false,
            removesGuardBeforeHit = false, isFixedReactionOrResonance = true, isReaction = false, isResonance = true, eventsOut = mutableListOf(), config = j2)
        assertEquals(SyncHitLog(), afterResonance.partnerHitsThisTurn)
        assertFalse(DamageAndEffectsRules.partnerHitThisTurn(afterResonance, HeroId.RHEN, target))
        // A card hit of 0 received damage does not count either (only ≥ 1 before the Guarda).
        val tracked = DamageAndEffectsRules.applyDamageToEnemy(s2, HeroId.ILSA, "carta", target, 3, isAttackCard = false, isBridgeCard = false,
            removesGuardBeforeHit = false, isFixedReactionOrResonance = false, isReaction = false, isResonance = false, eventsOut = mutableListOf(),
            config = j2, countsForSync = true)
        assertTrue(DamageAndEffectsRules.partnerHitThisTurn(tracked, HeroId.RHEN, target))
        assertFalse("o próprio golpe não conta", DamageAndEffectsRules.partnerHitThisTurn(tracked, HeroId.ILSA, target))
        assertFalse("outro turno", DamageAndEffectsRules.partnerHitThisTurn(tracked.copy(turnNumber = 2), HeroId.RHEN, target))
    }

    @Test fun syncJoinsTheFixedBonusCap() {
        val alv = stack(HeroId.RHEN, CardAbilityId.ALVORADA_DUPLA, CardRank.GOLD)
        val prisao = stack(HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, CardRank.BRONZE)
        // Ponte preparada +12 and Sincronia +8 = 20, capped at 15.
        val s0 = fight(rhenHand = listOf(alv), ilsaHand = listOf(prisao), deck = alvoradaDeck).copy(bridgeBonusDamageFixed = 12)
        val preview = PlanAssistanceRules.evaluateCardOptions(s0, HeroId.RHEN, HeroTurnPlan(HeroId.RHEN), alv, j2).enemyTargetPreviews[0]
        assertEquals(19 + 12, preview.predictedReceivedDamage)
        assertEquals(19 + j2.fixedBonusCap, preview.syncDamage)
        val res = resolve(s0, rhen = plan(HeroId.RHEN, playAction(alv, enemy(s0))), ilsa = plan(HeroId.ILSA, playAction(prisao, enemy(s0))))
        assertEquals(19 + j2.fixedBonusCap, cardHits(res.events, HeroId.RHEN).single().rawDamage)
        val withSync = s0.copy(partnerHitsThisTurn = SyncHitLog(s0.turnNumber, listOf(SyncHit(HeroId.ILSA, s0.enemies[0].instanceId))))
        val hit = GameEngine.previewCardHitAgainstEnemy(withSync, HeroId.RHEN, alv, withSync.enemies[0], j2)!!
        assertEquals(j2.fixedBonusCap, hit.fixedBonusApplied)
        assertTrue(hit.breakdownPt.toString(), "Sincronia +8" in hit.breakdownPt && "Ponte preparada +12" in hit.breakdownPt)
        // The bot reads the preview without Sincronia (conservative, B5.3).
        assertEquals(19 + 12, GameEngine.previewCardHitAgainstEnemy(s0, HeroId.RHEN, alv, s0.enemies[0], j2)!!.rawDamage)
    }

    @Test fun aFightWithoutASyncCardKeepsTheStateOfBefore() {
        var s = GameEngine.setupCombat("plain", "a1", 5L, listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO), config = j2)
        assertFalse(s.syncTracking)
        var turns = 0
        while (s.phase == CombatPhase.PLANNING && turns < 8) {
            val public = s.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
            s = GameEngine.resolveTurn(public, BotPlanner.plan(public, HeroId.RHEN, config = j2), BotPlanner.plan(public, HeroId.ILSA, config = j2),
                "p${turns++}", autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = j2).nextState
            assertEquals(SyncHitLog(), s.partnerHitsThisTurn)
            assertTrue(s.selfNextAttackBonusFixed.isEmpty())
            val saved = json.encodeToString(CombatState.serializer(), s)
            for (key in listOf("syncTracking", "partnerHitsThisTurn", "selfNextAttackBonusFixed")) assertFalse(key, saved.contains("\"$key\""))
        }
        // With the Alvorada in the decks the tracking is on and a card hit is written.
        val impacto = stack(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardRank.BRONZE)
        val t0 = fight(rhenHand = listOf(impacto), deck = alvoradaDeck)
        val t1 = play(t0, HeroId.RHEN, impacto, enemy(t0))
        assertEquals(SyncHitLog(1, listOf(SyncHit(HeroId.RHEN, t0.enemies[0].instanceId))), t1.partnerHitsThisTurn)
        assertEquals(t1, json.decodeFromString(CombatState.serializer(), json.encodeToString(CombatState.serializer(), t1)))
    }

    // ------------------------------------------------------------------ OP-4 (Gaiola)

    private fun bossFight(stack: HandStack, special: Boolean, resistant: Boolean = false, kind: EnemyKind = EnemyKind.KAEL): CombatState =
        fight(enemies = listOf(kind), ilsaHand = listOf(stack)).let { s ->
            s.copy(enemies = s.enemies.map {
                it.copy(charge = 3, currentIntention = it.currentIntention.copy(isSpecial = special, isCancelled = false),
                    resistanceUntilEndOfTurn = if (resistant) s.turnNumber + 1 else 0)
            })
        }

    @Test fun gaiolaCutsNothingOnACommonEnemyAndTurnsTheCutIntoMitigationAfterAnAnnouncedEspecial() {
        val g = stack(HeroId.ILSA, CardAbilityId.GAIOLA_DE_PRISMAS, CardRank.GOLD)
        val wolf = fight(enemies = listOf(EnemyKind.ECO_LOBO), ilsaHand = listOf(g))
        val we = mutableListOf<CombatDomainEvent>()
        val w1 = play(wolf, HeroId.ILSA, g, enemy(wolf), we)
        assertTrue(we.none { it is CombatDomainEvent.BossChargeChanged })
        assertEquals(0, w1.enemies[0].charge)
        assertEquals(0, w1.enemies[0].specialMitigationPoints)
        // Bronze (no Atordoar) on a boss with an announced Especial: 1 point removed, 1 point of mitigation.
        val b = stack(HeroId.ILSA, CardAbilityId.GAIOLA_DE_PRISMAS, CardRank.BRONZE)
        val b1 = play(bossFight(b, special = true), HeroId.ILSA, b, ActionTarget.EnemyTarget("kael_1"))
        assertEquals(2, b1.enemies[0].charge)
        assertEquals(1, b1.enemies[0].specialMitigationPoints)
        // Without an Especial the cut only lowers the Carga.
        val b2 = play(bossFight(b, special = false), HeroId.ILSA, b, ActionTarget.EnemyTarget("kael_1"))
        assertEquals(2, b2.enemies[0].charge)
        assertEquals(0, b2.enemies[0].specialMitigationPoints)
        // An elite is cut too.
        val e1 = play(bossFight(b, special = false, kind = EnemyKind.EXECUTOR_CROMO), HeroId.ILSA, b, ActionTarget.EnemyTarget("executor_cromo_1"))
        assertEquals(2, e1.enemies[0].charge)
    }

    @Test fun gaiolaWithASuccessfulStunOnlyCutsAndWithAStunBlockedByResistanceTheCutBecomesMitigation() {
        val g = stack(HeroId.ILSA, CardAbilityId.GAIOLA_DE_PRISMAS, CardRank.GOLD)
        // Atordoar bem-sucedido: cancela a intenção e a Carga já cai para 2; o corte de 2 leva a 0, sem mitigação.
        val ok = mutableListOf<CombatDomainEvent>()
        val s1 = play(bossFight(g, special = true), HeroId.ILSA, g, ActionTarget.EnemyTarget("kael_1"), ok)
        assertTrue(s1.enemies[0].currentIntention.isCancelled)
        assertEquals(0, s1.enemies[0].charge)
        assertEquals(0, s1.enemies[0].specialMitigationPoints)
        val changes = ok.filterIsInstance<CombatDomainEvent.BossChargeChanged>()
        assertEquals(listOf(3 to 2, 2 to 0), changes.map { it.oldCharge to it.newCharge })
        // Ordem: dano, Atordoar, corte de Carga.
        val order = ok.map { it::class.simpleName }
        assertTrue(order.toString(), order.indexOf("DamageDealtToEnemy") < order.indexOf("StatusAppliedToEnemy"))
        assertTrue(ok.indexOfLast { it is CombatDomainEvent.BossChargeChanged } > ok.indexOfFirst { it is CombatDomainEvent.StatusAppliedToEnemy })
        // Atordoar barrado pela Resistência: a intenção segue e o corte vira mitigação (2 pontos, o máximo).
        val blocked = mutableListOf<CombatDomainEvent>()
        val s2 = play(bossFight(g, special = true, resistant = true), HeroId.ILSA, g, ActionTarget.EnemyTarget("kael_1"), blocked)
        assertTrue(blocked.any { it is CombatDomainEvent.ControlBlockedByResistance })
        assertFalse(s2.enemies[0].currentIntention.isCancelled)
        assertEquals(1, s2.enemies[0].charge)
        assertEquals(j2.specialMitigationMaxPoints, s2.enemies[0].specialMitigationPoints)
    }

    @Test fun theSupremoOfIlsaStillCutsTheCargaAsBefore() {
        val s0 = fight(enemies = listOf(EnemyKind.KAEL)).let { s ->
            s.copy(ilsa = s.ilsa.copy(ultimateState = UltimateState.READY),
                enemies = s.enemies.map { it.copy(charge = 3, currentIntention = it.currentIntention.copy(isSpecial = true)) })
        }
        val res = resolve(s0, ilsa = plan(HeroId.ILSA, PlannedAction(ActionVerb.ULTIMATE, null, enemy(s0))))
        val cut = res.events.filterIsInstance<CombatDomainEvent.BossChargeChanged>().single { it.reasonPt.startsWith("Reescrever Destino") }
        assertEquals("Reescrever Destino removeu 2 de Carga", cut.reasonPt)
        assertEquals(3 to 1, cut.oldCharge to cut.newCharge)
        assertEquals(2, cut.specialMitigationPoints)
    }

    // ------------------------------------------------------------------ P-2 (Fornalha) e Postura repetida

    @Test fun fornalhaAndFioAddUpOnTheSameBlowUpToTheCapWithBothLabels() {
        val fio = stack(HeroId.ILSA, CardAbilityId.FIO_CONDUTOR, CardRank.GOLD)
        val forn = stack(HeroId.RHEN, CardAbilityId.FORNALHA_AZUL, CardRank.GOLD)
        val canhao = stack(HeroId.RHEN, CardAbilityId.CANHAO_DE_FORJA, CardRank.BRONZE)
        val s0 = fight(rhenHand = listOf(forn, canhao), ilsaHand = listOf(fio))
        // Ilsa (Iniciativa) Fio +14; Rhen Fornalha +8, then the Canhão: 6 + min(15, 22).
        val res = resolve(s0, rhen = plan(HeroId.RHEN, playAction(forn, ActionTarget.HeroTarget(HeroId.RHEN)), playAction(canhao, enemy(s0))),
            ilsa = plan(HeroId.ILSA, playAction(fio, ActionTarget.HeroTarget(HeroId.RHEN))))
        assertEquals(6 + j2.fixedBonusCap, cardHits(res.events, HeroId.RHEN).single().rawDamage)
        // The same blow, step by step: both labels, the cap, and both bonuses spent by the Canhão.
        val s1 = play(play(s0, HeroId.ILSA, fio, ActionTarget.HeroTarget(HeroId.RHEN)), HeroId.RHEN, forn, ActionTarget.HeroTarget(HeroId.RHEN))
        val hit = GameEngine.previewCardHitAgainstEnemy(s1, HeroId.RHEN, canhao, s1.enemies[0], j2)!!
        assertEquals(j2.fixedBonusCap, hit.fixedBonusApplied)
        assertTrue(hit.breakdownPt.toString(), "Elo +14" in hit.breakdownPt && "Fornalha +8" in hit.breakdownPt)
        val s2 = play(s1, HeroId.RHEN, canhao, enemy(s1))
        assertEquals(0, s2.rhen.nextAttackBonusFixed)
        assertTrue(s2.selfNextAttackBonusFixed.isEmpty())
        // Preview = resolution for the own bonus: the Canhão after the Fornalha in the own plan (no partner card).
        val solo = fight(rhenHand = listOf(forn, canhao))
        val ownPlan = plan(HeroId.RHEN, playAction(forn, ActionTarget.HeroTarget(HeroId.RHEN)))
        val predicted = PlanAssistanceRules.evaluateCardOptions(solo, HeroId.RHEN, ownPlan, canhao, j2).enemyTargetPreviews.single { it.enemyId == solo.enemies[0].instanceId }
        val soloRes = resolve(solo, rhen = plan(HeroId.RHEN, playAction(forn, ActionTarget.HeroTarget(HeroId.RHEN)), playAction(canhao, enemy(solo))))
        assertEquals(6 + 8, predicted.predictedReceivedDamage)
        assertEquals(predicted.predictedReceivedDamage, cardHits(soloRes.events, HeroId.RHEN).single().receivedDamage)
        // A Ponte never gets it; it ends with the turn.
        val onlyForn = resolve(fight(rhenHand = listOf(forn)), rhen = plan(HeroId.RHEN, playAction(forn, ActionTarget.HeroTarget(HeroId.RHEN))))
        assertTrue(onlyForn.nextState.selfNextAttackBonusFixed.isEmpty())
        val alv = stack(HeroId.RHEN, CardAbilityId.ALVORADA_DUPLA, CardRank.BRONZE)
        val withForn = play(fight(rhenHand = listOf(forn, alv)), HeroId.RHEN, forn, ActionTarget.HeroTarget(HeroId.RHEN))
        val be = mutableListOf<CombatDomainEvent>()
        val afterBridge = play(withForn, HeroId.RHEN, alv, enemy(withForn), be)
        assertEquals(7, cardHits(be, HeroId.RHEN).single().rawDamage)
        assertEquals(8, afterBridge.selfNextAttackBonusFixed[HeroId.RHEN])
    }

    @Test fun fornalhaAndPosturaDoLeaoInTheSameTurnKeepTheLargestReductionNotTheSum() {
        val forn = stack(HeroId.RHEN, CardAbilityId.FORNALHA_AZUL, CardRank.SILVER)
        val leao = stack(HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardRank.SILVER)
        val s0 = fight(rhenHand = listOf(forn, leao))
        val me = ActionTarget.HeroTarget(HeroId.RHEN)
        for (order in listOf(listOf(forn, leao), listOf(leao, forn))) {
            val s = order.fold(s0) { acc, st -> play(acc, HeroId.RHEN, st, me) }
            assertEquals(35, s.rhen.postureDamageReductionPct)
            assertEquals(8, s.rhen.postureCounterAttack)
            assertTrue(s.rhen.hasProvoke)
            assertEquals(6, s.selfNextAttackBonusFixed[HeroId.RHEN])
        }
        // Fornalha Ouro (20%, imune) + Postura Bronze (20%): 20%, not 40%; the immunity stays.
        val fornO = stack(HeroId.RHEN, CardAbilityId.FORNALHA_AZUL, CardRank.GOLD)
        val leaoB = stack(HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardRank.BRONZE)
        val s = play(play(fight(rhenHand = listOf(fornO, leaoB)), HeroId.RHEN, fornO, me), HeroId.RHEN, leaoB, me)
        assertEquals(20, s.rhen.postureDamageReductionPct)
        assertTrue(s.rhen.postureDebuffImmunity)
        // Último Compasso + Postura do Leão: the larger counter-attack, not the sum.
        val comp = stack(HeroId.RHEN, CardAbilityId.ULTIMO_COMPASSO, CardRank.SILVER)
        val c = play(play(fight(rhenHand = listOf(comp, leao)), HeroId.RHEN, comp, me), HeroId.RHEN, leao, me)
        assertEquals(15, c.rhen.postureCounterAttack)
        assertEquals(35, c.rhen.postureDamageReductionPct)
    }

    // ------------------------------------------------------------------ Espelho (P-1)

    @Test fun espelhoReflectsTheLargestActiveValueWithoutAddingTheVeu() {
        val veu = stack(HeroId.ILSA, CardAbilityId.VEU_ESPELHADO, CardRank.SILVER)
        val espB = stack(HeroId.ILSA, CardAbilityId.ESPELHO_REVERSO, CardRank.BRONZE)
        val espO = stack(HeroId.ILSA, CardAbilityId.ESPELHO_REVERSO, CardRank.GOLD)
        val rhen = ActionTarget.HeroTarget(HeroId.RHEN)
        val a = play(play(fight(ilsaHand = listOf(veu, espB)), HeroId.ILSA, veu, rhen), HeroId.ILSA, espB, rhen)
        assertEquals(5, a.rhen.veilReflection)
        val b = play(play(fight(ilsaHand = listOf(espO, veu)), HeroId.ILSA, espO, rhen), HeroId.ILSA, veu, rhen)
        assertEquals(12, b.rhen.veilReflection)
        // In a real turn: each direct bite on Rhen comes back once, with 12.
        val leao = stack(HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardRank.BRONZE)
        val s0 = fight(enemies = listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), rhenHand = listOf(leao), ilsaHand = listOf(espO, veu))
        val res = resolve(s0, rhen = plan(HeroId.RHEN, playAction(leao, rhen)), ilsa = plan(HeroId.ILSA, playAction(espO, rhen), playAction(veu, rhen)))
        val bites = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>().filter { it.targetHeroId == HeroId.RHEN && it.receivedDamage > 0 }
        val reflections = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().filter { it.isReaction && it.sourceLabelPt.startsWith("Reflexão") }
        assertTrue("houve mordida", bites.isNotEmpty())
        assertEquals(bites.size, reflections.size)
        assertTrue(reflections.all { it.rawDamage == 12 })
    }

    // ------------------------------------------------------------------ Alvorada Dupla (B5.8)

    @Test fun alvoradaIsAPonteOfExactlyTheRhenIlsaPairInBothDecksAndCanBeSent() {
        // Par exato.
        assertTrue(DeckRules.validateBridge(CardAbilityId.ALVORADA_DUPLA, j2).isEmpty())
        assertTrue(DeckRules.validateBridge(CardAbilityId.ALVORADA_DUPLA, j2, pair = setOf(HeroId.RHEN)).any { "só vale para a dupla Rhen e Ilsa" in it })
        assertTrue(DeckRules.validateBridge(CardAbilityId.PONTE_FLAMEJANTE, j2, pair = setOf(HeroId.RHEN)).isEmpty())
        // Fora da coleção: desbloqueio exigido como toda Ponte colecionável; fora do J.1.
        assertTrue(DeckRules.validateBridge(CardAbilityId.ALVORADA_DUPLA, j2, CollectionCatalogue.initialUnlocked).any { "desbloqueada" in it })
        assertTrue(DeckRules.validateBridge(CardAbilityId.ALVORADA_DUPLA, RulesetCatalogue.rulesetJ1).any { "não existe nas regras 5.0-J.1" in it })
        // Mesmo ID nos dois decks, 3 cópias cada, donos e IDs físicos de cada herói.
        val c = GameEngine.setupCombat("alv", "a1", 9L, listOf(EnemyKind.ECO_LOBO), config = j2, deck = alvoradaDeck)
        for (h in HeroId.entries) {
            val bridges = (c.hero(h).hand.flatMap { it.members } + c.hero(h).drawPile).filter { it.cardType == CardType.BRIDGE }
            assertEquals(List(3) { CardAbilityId.ALVORADA_DUPLA }, bridges.map { it.abilityId })
            assertEquals((1..3).map { "${h.name.lowercase()}_alvorada_dupla_$it" }.toSet(), bridges.map { it.id }.toSet())
            assertTrue(bridges.all { it.owner == h })
        }
        assertEquals("Alvorada Dupla", GameEngine.bridgeNameInPlay(c, j2))
        assertTrue(c.syncTracking)
        // Enviável: Rhen envia a Alvorada; ela chega Em trânsito à mão de Ilsa e o dono continua Rhen.
        val alv = stack(HeroId.RHEN, CardAbilityId.ALVORADA_DUPLA, CardRank.BRONZE)
        val s0 = fight(rhenHand = listOf(alv), deck = alvoradaDeck)
        val res = resolve(s0, rhen = plan(HeroId.RHEN, PlannedAction(ActionVerb.BRIDGE, alv.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.ILSA))))
        val sent = res.events.filterIsInstance<CombatDomainEvent.BridgeTransferred>().single()
        assertEquals(HeroId.RHEN to HeroId.ILSA, sent.fromHero to sent.toHero)
        val arrived = res.nextState.ilsa.hand.flatMap { it.members }.single { it.id == alv.primaryPhysicalId }
        assertEquals(HeroId.RHEN, arrived.owner)
        // Como toda Ponte: não recebe o bônus de Ataque nem consome o Estilhaçar.
        val shattered = fight(rhenHand = listOf(alv), deck = alvoradaDeck).let { s ->
            s.copy(rhen = s.rhen.copy(nextAttackBonusFixed = 8), enemies = s.enemies.map { it.copy(hasShatter = true) })
        }
        val be = mutableListOf<CombatDomainEvent>()
        val after = play(shattered, HeroId.RHEN, alv, enemy(shattered), be)
        assertEquals(7, cardHits(be, HeroId.RHEN).single().rawDamage)
        assertTrue(after.enemies[0].hasShatter)
        assertEquals(8, after.rhen.nextAttackBonusFixed)
    }

    // ------------------------------------------------------------------ não dominância (B5.2a)

    /** The components a rank offers, all "more is better" (a restriction or a cost counts as its absence). */
    private fun components(def: CardDefinition, rank: CardRank): Map<String, Int> {
        val s = def.spec(rank)
        fun b(v: Boolean) = if (v) 1 else 0
        val chosen = def.allyGuardTarget == HeroTargetSpec.CHOSEN_HERO
        return mapOf(
            "dano no alvo" to s.baseDamage,
            "dano nos outros" to if (s.hitsAllEnemies) s.baseDamage else s.secondaryEnemyDamage,
            "remove Guarda" to b(s.removesGuardBeforeHit),
            "Chamuscar" to s.scorchStacksToApply,
            "Congelar" to b(s.appliesFreeze),
            "Atordoar" to b(s.appliesStun),
            "Estilhaçar" to b(s.appliesShatter),
            "Guarda própria/escolhida" to s.selfGuardGain + s.allHeroesGuardGain + if (chosen) s.allyGuardGain else 0,
            "Guarda do outro" to s.allHeroesGuardGain + if (chosen) 0 else s.allyGuardGain,
            "reflexão" to s.veilReflectionAmount,
            "anula efeito" to b(s.appliesVeilDebuffProtection),
            "Provocar" to b(s.appliesProvoke),
            "redução" to s.postureDamageReductionPct,
            "contra-ataque" to s.postureCounterAttack,
            "imunidade" to b(s.appliesPostureDebuffImmunity),
            "bônus do parceiro" to s.rhenNextAttackBonusFixed,
            "bônus próprio" to s.selfNextAttackBonusFixed,
            "Sincronia" to s.syncBonusFixed,
            "corte de Carga" to s.bossChargeReduction,
            // OP-3 (Passo 2): the golpe adiado and its Estilhaçar.
            "dano adiado" to s.delayedDamage,
            "Estilhaçar adiado" to b(s.delayedAppliesShatter),
            "alvos de promoção" to s.promotionMaxTargets,
            "promove além do Bronze" to b(s.promotionMaxTargets > 0 && !s.promotionOnlyBronzeTargets),
            "sem Exílio" to b(!s.exilesEntireStackOnPlay)
        )
    }

    /**
     * B5.2a: no rank of a new card is dominated component by component by the same rank of its alternativeTo in J.2 (equal is not
     * dominated). Known exception, by design of the §4.2 and kept by the B5.2a: the Canhão de Forja Bronze and Prata ("carregar é fundir":
     * weak while it charges, the largest single blow of the set at Ouro). The list is exact, so a new domination fails here.
     */
    @Test fun noRankOfANewCardIsDominatedByItsAlternative() {
        val byDesign = setOf(CardAbilityId.CANHAO_DE_FORJA to CardRank.BRONZE, CardAbilityId.CANHAO_DE_FORJA to CardRank.SILVER)
        val dominated = mutableSetOf<Pair<CardAbilityId, CardRank>>()
        for (id in allNew) for (rank in CardRank.entries) {
            val def = RulesetCatalogue.cardDefinition(id, j2)
            val a = components(def, rank)
            val b = components(RulesetCatalogue.cardDefinition(def.alternativeTo!!, j2), rank)
            if (a.keys.all { b.getValue(it) >= a.getValue(it) } && a.keys.any { b.getValue(it) > a.getValue(it) }) dominated += id to rank
        }
        assertEquals(byDesign, dominated)
    }

    // ------------------------------------------------------------------ compilador

    @Test fun theNewFieldsCompileOnlyWhereTheyAreConsumed() {
        fun spec(f: (CardRankSpec) -> CardRankSpec) = f(CardRankSpec(rank = CardRank.BRONZE, effectTextPt = "x", targetSummaryPt = "1 ação"))
        fun card(type: CardType, s: CardRankSpec) = CardDefinition(CardAbilityId.CORTE_SOLAR, "Sintética", type, "", ranks = mapOf(CardRank.BRONZE to s))
        fun refused(field: String, type: CardType, s: CardRankSpec) {
            try {
                fail("$type com $field compilou: ${LegacyCardCompiler.compile(card(type, s), CardRank.BRONZE)}")
            } catch (e: IllegalArgumentException) {
                assertTrue(e.message, e.message.orEmpty().contains(field))
            }
        }
        refused("syncBonusFixed", CardType.POSTURE, spec { it.copy(postureDamageReductionPct = 10, syncBonusFixed = 3) })
        refused("syncBonusFixed", CardType.BRIDGE, spec { it.copy(appliesShatter = true, syncBonusFixed = 3) })
        refused("syncBonusFixed", CardType.INSPIRATION, spec { it.copy(rhenNextAttackBonusFixed = 3, syncBonusFixed = 3) })
        refused("bossChargeReduction", CardType.GUARD, spec { it.copy(allyGuardGain = 4, bossChargeReduction = 1) })
        refused("bossChargeReduction", CardType.ATTACK, spec { it.copy(baseDamage = 5, hitsAllEnemies = true, bossChargeReduction = 1) })
        refused("selfNextAttackBonusFixed", CardType.ATTACK, spec { it.copy(baseDamage = 5, selfNextAttackBonusFixed = 3) })
        refused("selfNextAttackBonusFixed", CardType.INSPIRATION, spec { it.copy(rhenNextAttackBonusFixed = 3, selfNextAttackBonusFixed = 3) })
        // Where they are consumed: Sincronia before the Damage, corte de Carga after the statuses, P-2 after the Postura, Guarda in Inspiração.
        val alv = LegacyCardCompiler.compile(CardAbilityId.ALVORADA_DUPLA, CardRank.GOLD, j2)
        assertEquals(alv.indexOfFirst { it is EffectOp.Damage } - 1, alv.indexOfFirst { it is EffectOp.SyncBonusFixed })
        val gaiola = LegacyCardCompiler.compile(CardAbilityId.GAIOLA_DE_PRISMAS, CardRank.GOLD, j2)
        assertEquals(listOf("Announce", "Damage", "Stun", "ReduceBossCharge"), gaiola.map { it::class.simpleName })
        val forn = LegacyCardCompiler.compile(CardAbilityId.FORNALHA_AZUL, CardRank.GOLD, j2)
        assertEquals(EffectOp.SelfNextAttackFixed(8), forn[1])
        val fio = LegacyCardCompiler.compile(CardAbilityId.FIO_CONDUTOR, CardRank.SILVER, j2)
        assertEquals(EffectOp.GainGuard(4, HeroTargetSpec.PARTNER), fio.filterIsInstance<EffectOp.GainGuard>().single())
        assertTrue("o Fio exige o parceiro de pé", fio.any { it is EffectOp.RequireHeroStanding && it.target == HeroTargetSpec.PARTNER })
        assertEquals(PlayTargetKind.CHOSEN_ENEMY, CardPlayTargets.kindOf(listOf(EffectOp.ReduceBossCharge(1))))
    }

    // ------------------------------------------------------------------ zona única

    /** Com as cartas novas nos decks, jogadas pelo bot: cada carta física está em uma só zona, o multiconjunto do deck não muda, e o dono também não. */
    @Test fun everyPhysicalCardStaysInExactlyOneZoneWithTheNewCards() {
        val selections = listOf(
            DeckSelection(mapOf(HeroId.RHEN to listOf(CardAbilityId.CANHAO_DE_FORJA, CardAbilityId.FORNALHA_AZUL, CardAbilityId.MARTELO_DO_COLOSSO),
                HeroId.ILSA to listOf(CardAbilityId.GAIOLA_DE_PRISMAS, CardAbilityId.FIO_CONDUTOR, CardAbilityId.COLMEIA_DE_LUZ)), CardAbilityId.ALVORADA_DUPLA),
            DeckSelection(mapOf(HeroId.RHEN to listOf(CardAbilityId.NUCLEO_GIRATORIO, CardAbilityId.ULTIMO_COMPASSO, CardAbilityId.QUEDA_DA_BIGORNA),
                // Passo 2: the Sentença in the deck, so its marks and detonations go through the same zone check.
                HeroId.ILSA to listOf(CardAbilityId.IGNICAO_COMPARTILHADA, CardAbilityId.ESPELHO_REVERSO, CardAbilityId.SENTENCA_EM_CONTAGEM)), CardAbilityId.ALVORADA_DUPLA)
        )
        val played = mutableSetOf<CardAbilityId>()
        var turnsChecked = 0
        for ((i, sel) in selections.withIndex()) for (seed in 1L..6L) {
            var s = GameEngine.setupCombat("zone$i$seed", "a", seed,
                if (seed % 2 == 0L) listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO) else listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.KAEL),
                config = j2, deck = sel)
            fun zones(st: CombatState) = HeroId.entries.flatMap { h ->
                val hs = st.hero(h); hs.hand.flatMap { it.members } + hs.drawPile + hs.discardPile + hs.exilePile.map { it.physicalCard }
            }
            val initial = zones(s).map { it.id }.sorted()
            assertEquals(24, initial.size)
            var turns = 0
            while (s.phase == CombatPhase.PLANNING && turns < 40) {
                val public = s.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
                val r = GameEngine.resolveTurn(public, BotPlanner.plan(public, HeroId.RHEN, config = j2), BotPlanner.plan(public, HeroId.ILSA, config = j2),
                    "z${turns++}", autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = j2)
                r.events.filterIsInstance<CombatDomainEvent.ActionExecuted>().forEach { e -> e.abilityId?.let(played::add) }
                s = r.nextState
                val now = zones(s)
                assertEquals("deck $i seed $seed turno $turns", initial, now.map { it.id }.sorted())
                assertTrue(now.all { it.id.startsWith(it.owner.name.lowercase() + "_") })
                turnsChecked++
            }
        }
        assertTrue(turnsChecked > 20)
        assertTrue("o bot jogou cartas novas: $played", played.intersect(allNew.toSet()).isNotEmpty())
    }
}

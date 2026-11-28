package br.com.ressonancia.core

import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.playtest.CoopPlaytestHarness
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.Scenario
import br.com.ressonancia.core.playtest.Profile
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import java.util.concurrent.Callable
import java.util.concurrent.Executors

/**
 * 0.6.0 Etapa 5, Passo 3 (B5.16): o bot joga as técnicas de Voltéria pelos ramos do `alternativeTo` delas, por acréscimo. Prova:
 * - em [FIGHTS] lutas simuladas por carta nova (bot+bot, encontros de Voltéria com a Sobrecarga, deck-base com só a carta trocada pelo
 *   seu `alternativeTo`), o bot joga cada carta nova ao menos uma vez (a contagem vai para o relatório da etapa);
 * - decisões pontuais: Gaiola e Sentença pegam o alvo da regra da Prisão; Ignição promove e publica o pedido; Fio vai para Rhen;
 *   Colmeia e Espelho entram na defesa do Véu; Fornalha e Último Compasso na da Postura;
 * - solo em Voltéria com técnicas de Voltéria no deck dos dois heróis (o do bot incluído) conclui sem exceção.
 * Decks sem carta nova seguem idênticos: quem prova são os goldens bot-, behavior-, duo- e journey- (não mudam).
 */
class VolteriaBotTest {
    private val base = RulesetCatalogue.localJourneyRuleset

    private fun def(a: CardAbilityId) = RulesetCatalogue.cardDefinition(a, base)

    /** The deck of the pair with only [card] swapped for its alternativeTo (Ponte: the pair's Ponte), like the sidegrade harness. */
    private fun deckWith(card: CardAbilityId): DeckSelection {
        val d = def(card)
        val alt = d.alternativeTo!!
        if (d.cardType == CardType.BRIDGE) return DeckSelection.default().withBridge(card)
        val owner = CollectionCatalogue.ownerOf(card)!!
        return DeckSelection.default().with(owner, CollectionCatalogue.baseAbilities(owner).map { if (it == alt) card else it })
    }

    /** The encounters of Voltéria at the level of their act (the Aurora with the opening Carga), cycled by seed. */
    private val encounters: List<Triple<List<EnemyKind>, Int, Int>> = listOf(
        Triple(listOf(EnemyKind.DRONE_VARREDURA, EnemyKind.DRONE_VARREDURA), 1, 0),
        Triple(listOf(EnemyKind.SEGURANCA_CROMADO, EnemyKind.DRONE_VARREDURA), 1, 0),
        Triple(List(3) { EnemyKind.DRONE_VARREDURA }, 2, 0),
        Triple(listOf(EnemyKind.EXECUTOR_CROMO, EnemyKind.DRONE_VARREDURA), 4, 0),
        Triple(listOf(EnemyKind.AURORA_PERPETUA), 5, JourneyBalance.KAEL_BASE_OPENING_CHARGE)
    )

    private fun volteriaFight(seed: Long, deck: DeckSelection): CombatState {
        val (kinds, level, charge) = encounters[(seed % encounters.size).toInt()]
        val rhenMax = 80 + (level - 1) * JourneyBalance.RHEN_HP_PER_LEVEL
        val ilsaMax = 60 + (level - 1) * JourneyBalance.ILSA_HP_PER_LEVEL
        val mods = JourneyBalance.modifiersFor(level, emptyList(), rhenMax, ilsaMax, eraId = EraCatalogue.FUTURO_VOLTERIA)
        return GameEngine.setupCombat("vbot_$seed", "a1", seed, kinds, bossOpeningCharge = charge,
            config = JourneyBalance.deriveConfig(base, mods), deck = deck).copy(modifiers = mods)
    }

    private data class Count(val played: Int, val fightsWithPlay: Int, val sent: Int, val victories: Int)

    @Test
    fun botPlaysEveryVolteriaTechniqueInTwoHundredFights() {
        val cards = RulesetCatalogue.volteriaAbilities.toList()
        assertEquals(13, cards.size)
        val pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors().coerceIn(1, 8))
        val started = System.nanoTime()
        val counts = try {
            cards.map { card ->
                pool.submit(Callable {
                    val deck = deckWith(card)
                    var played = 0; var fightsWithPlay = 0; var sent = 0; var victories = 0
                    for (seed in 1L..FIGHTS) {
                        val start = volteriaFight(seed, deck)
                        var inFight = 0
                        val f = CoopPlaytestHarness.fight(start, Profile.BOT to Profile.BOT, RulesetCatalogue.configFor(start), Random(seed)) { _, ev ->
                            for (e in ev) {
                                if (e is CombatDomainEvent.ActionExecuted && e.verb == ActionVerb.PLAY && e.abilityId == card) inFight++
                                if (e is CombatDomainEvent.ActionExecuted && e.verb == ActionVerb.BRIDGE && e.abilityId == card) sent++
                            }
                        }
                        played += inFight
                        if (inFight > 0) fightsWithPlay++
                        if (f.state.phase == CombatPhase.VICTORY) victories++
                    }
                    card to Count(played, fightsWithPlay, sent, victories)
                })
            }.map { it.get() }
        } finally {
            pool.shutdown()
        }
        // Reference only (not asserted): the same seeds with the base decks, how often each alternativeTo is played.
        val basePlayed = sortedMapOf<String, Int>()
        for (seed in 1L..FIGHTS) {
            val start = volteriaFight(seed, DeckSelection.default())
            CoopPlaytestHarness.fight(start, Profile.BOT to Profile.BOT, RulesetCatalogue.configFor(start), Random(seed)) { _, ev ->
                for (e in ev) if (e is CombatDomainEvent.ActionExecuted && e.verb == ActionVerb.PLAY) e.abilityId?.let { basePlayed.merge(it.code, 1, Int::plus) }
            }
        }
        val seconds = (System.nanoTime() - started) / 1e9
        println("B5.16: carta nova -> vezes jogada em $FIGHTS lutas (bot+bot, encontros de Voltéria; %.1f s)".format(seconds))
        println("| carta | jogadas | lutas em que jogou | envios (Ponte) | vitórias | alternativeTo no deck-base (jogadas) |")
        for ((card, c) in counts) {
            val alt = def(card).alternativeTo!!
            println("| ${card.code} | ${c.played} | ${c.fightsWithPlay} | ${c.sent} | ${c.victories} | ${alt.code} ${basePlayed[alt.code] ?: 0} |")
        }
        val never = counts.filter { it.second.played == 0 }.map { it.first.code }
        assertTrue("o bot nunca jogou: $never", never.isEmpty())
    }

    // ------------------------------------------------------------------ decisões pontuais

    private var nextId = 0
    private fun stack(owner: HeroId, a: CardAbilityId, rank: CardRank): HandStack {
        val type = def(a).cardType
        return HandStack(a, type, rank, listOf(PhysicalCard("${owner.name.lowercase()}_vb${nextId++}", owner, a, type)))
    }

    /** A J.2 fight with the given hands (draw/discard empty), no Resistance, Ilsa holding the initiative. */
    private fun state(rhen: List<HandStack>, ilsa: List<HandStack>, enemies: List<EnemyKind> = listOf(EnemyKind.ECO_LOBO, EnemyKind.SENTINELA_LASCA)): CombatState {
        val s = GameEngine.setupCombat("vbot_pt", "a1", 7L, enemies, config = base)
        return s.copy(
            initiative = HeroId.ILSA,
            rhen = s.rhen.copy(hand = rhen, drawPile = emptyList(), discardPile = emptyList()),
            ilsa = s.ilsa.copy(hand = ilsa, drawPile = emptyList(), discardPile = emptyList()),
            enemies = s.enemies.map { it.copy(resistanceUntilEndOfTurn = 0) }
        )
    }

    private fun firstPlay(plan: HeroTurnPlan): PlannedAction? = plan.paidActions.firstOrNull { it.verb == ActionVerb.PLAY }

    @Test
    fun gaiolaAndSentencaTakeThePrisaoTarget() {
        val attack = stack(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardRank.BRONZE)
        val prisaoState = state(listOf(attack), listOf(stack(HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, CardRank.SILVER)))
        val prisaoTarget = (firstPlay(BotPlanner.plan(prisaoState, HeroId.ILSA, config = base))!!.target as ActionTarget.EnemyTarget).enemyInstanceId
        for ((card, rank) in listOf(CardAbilityId.GAIOLA_DE_PRISMAS to CardRank.SILVER, CardAbilityId.GAIOLA_DE_PRISMAS to CardRank.GOLD,
            CardAbilityId.SENTENCA_EM_CONTAGEM to CardRank.BRONZE, CardAbilityId.SENTENCA_EM_CONTAGEM to CardRank.GOLD)) {
            val s = stack(HeroId.ILSA, card, rank)
            val plan = BotPlanner.plan(state(listOf(attack), listOf(s)), HeroId.ILSA, config = base)
            val play = firstPlay(plan)
            assertNotNull("${card.code} $rank: jogada", play)
            assertEquals("${card.code} $rank: carta", s.primaryPhysicalId, play!!.originPhysicalCardId)
            assertEquals("${card.code} $rank: alvo da regra da Prisão", prisaoTarget, (play.target as ActionTarget.EnemyTarget).enemyInstanceId)
            // Only a control (Gaiola Prata/Ouro: Atordoar) signals Congelar, like the Prisão; the Sentença does not cancel the intention.
            assertEquals("${card.code} $rank: ping", card == CardAbilityId.GAIOLA_DE_PRISMAS, PingType.FREEZE in plan.pings)
            assertEquals(BotPlanner.POLICY_VERSION, plan.botPolicyVersion)
        }
    }

    @Test
    fun ignicaoPromotesAndPublishesTheRequestAndFioGoesToRhen() {
        val rhenHand = listOf(stack(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardRank.BRONZE), stack(HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardRank.BRONZE))
        for (rank in CardRank.entries) {
            val ignicao = stack(HeroId.ILSA, CardAbilityId.IGNICAO_COMPARTILHADA, rank)
            val plan = BotPlanner.plan(state(rhenHand, listOf(ignicao)), HeroId.ILSA, config = base)
            val play = firstPlay(plan)
            assertEquals("Ignição $rank", ignicao.primaryPhysicalId, play?.originPhysicalCardId)
            val targets = (play!!.target as ActionTarget.PromotionTargets).targetPhysicalCardIds
            assertEquals("Ignição $rank: o Ataque primeiro", listOf(rhenHand[0].primaryPhysicalId), targets)
            assertEquals("Ignição $rank: pedido de promoção", targets, plan.promotionRequest?.targetPhysicalCardIds)
        }
        for (rank in CardRank.entries) {
            val fio = stack(HeroId.ILSA, CardAbilityId.FIO_CONDUTOR, rank)
            val plan = BotPlanner.plan(state(rhenHand, listOf(fio)), HeroId.ILSA, config = base)
            val play = firstPlay(plan)
            assertEquals("Fio $rank", fio.primaryPhysicalId, play?.originPhysicalCardId)
            assertEquals("Fio $rank: em Rhen", ActionTarget.HeroTarget(HeroId.RHEN), play!!.target)
            assertNull("Fio $rank não promove", plan.promotionRequest)
        }
        // Without an Attack in Rhen's public hand the Fio waits, like the Elo Bronze.
        val fio = stack(HeroId.ILSA, CardAbilityId.FIO_CONDUTOR, CardRank.GOLD)
        val noAttack = BotPlanner.plan(state(listOf(rhenHand[1]), listOf(fio)), HeroId.ILSA, config = base)
        assertNull("Fio sem Ataque de Rhen", firstPlay(noAttack))
    }

    @Test
    fun defensiveTechniquesJoinTheDefenseOfTheirAlternative() {
        // A hit that knocks Ilsa down (a little more than her Vida, so any Guarda reduces the loss); only the defense card is in hand.
        fun threatened(rhen: List<HandStack>, ilsa: List<HandStack>): CombatState {
            val s = state(rhen, ilsa, listOf(EnemyKind.ECO_LOBO))
            val wolf = s.enemies.single()
            val hit = EnemyIntention("teste_golpe", "Golpe", damageComponents = listOf(
                AnnouncedDamageComponent(targetHeroId = HeroId.ILSA, basePlusFuriaDamage = 22)
            ))
            return s.copy(ilsa = s.ilsa.copy(hp = 20), enemies = listOf(wolf.copy(currentIntention = hit)))
        }
        for (rank in CardRank.entries) {
            val colmeia = stack(HeroId.ILSA, CardAbilityId.COLMEIA_DE_LUZ, rank)
            val c = firstPlay(BotPlanner.plan(threatened(emptyList(), listOf(colmeia)), HeroId.ILSA, config = base))
            assertEquals("Colmeia $rank", colmeia.primaryPhysicalId, c?.originPhysicalCardId)
            val espelho = stack(HeroId.ILSA, CardAbilityId.ESPELHO_REVERSO, rank)
            val e = firstPlay(BotPlanner.plan(threatened(emptyList(), listOf(espelho)), HeroId.ILSA, config = base))
            assertEquals("Espelho $rank", espelho.primaryPhysicalId, e?.originPhysicalCardId)
            assertEquals("Espelho $rank: na Ilsa ameaçada", ActionTarget.HeroTarget(HeroId.ILSA), e!!.target)
        }
        // Rhen under the hit: the Fornalha (reduction on Rhen) and the Último Compasso Ouro (Provocar + reduction) defend him.
        fun rhenThreatened(rhen: List<HandStack>): CombatState {
            val s = state(rhen, emptyList(), listOf(EnemyKind.ECO_LOBO))
            val hit = EnemyIntention("teste_golpe", "Golpe", damageComponents = listOf(
                AnnouncedDamageComponent(targetHeroId = HeroId.RHEN, basePlusFuriaDamage = 32)
            ))
            return s.copy(rhen = s.rhen.copy(hp = 30), enemies = listOf(s.enemies.single().copy(currentIntention = hit)))
        }
        for ((card, rank) in listOf(CardAbilityId.FORNALHA_AZUL to CardRank.BRONZE, CardAbilityId.FORNALHA_AZUL to CardRank.GOLD,
            CardAbilityId.ULTIMO_COMPASSO to CardRank.GOLD)) {
            val s = stack(HeroId.RHEN, card, rank)
            val p = firstPlay(BotPlanner.plan(rhenThreatened(listOf(s)), HeroId.RHEN, config = base))
            assertEquals("${card.code} $rank", s.primaryPhysicalId, p?.originPhysicalCardId)
            assertEquals("${card.code} $rank: em si", ActionTarget.HeroTarget(HeroId.RHEN), p!!.target)
        }
    }

    // ------------------------------------------------------------------ solo em Voltéria

    @Test
    fun soloVolteriaWithVolteriaTechniquesInTheBotDeckFinishesWithoutException() {
        val decks = listOf(
            DeckSelection(mapOf(
                HeroId.RHEN to listOf(CardAbilityId.CANHAO_DE_FORJA, CardAbilityId.FORNALHA_AZUL, CardAbilityId.QUEDA_DA_BIGORNA),
                HeroId.ILSA to listOf(CardAbilityId.GAIOLA_DE_PRISMAS, CardAbilityId.IGNICAO_COMPARTILHADA, CardAbilityId.COLMEIA_DE_LUZ)
            ), CardAbilityId.ALVORADA_DUPLA),
            DeckSelection(mapOf(
                HeroId.RHEN to listOf(CardAbilityId.NUCLEO_GIRATORIO, CardAbilityId.ULTIMO_COMPASSO, CardAbilityId.MARTELO_DO_COLOSSO),
                HeroId.ILSA to listOf(CardAbilityId.SENTENCA_EM_CONTAGEM, CardAbilityId.FIO_CONDUTOR, CardAbilityId.ESPELHO_REVERSO)
            ), CardAbilityId.ALVORADA_DUPLA)
        )
        // The collection of the test (the journey does not loan yet: Passo 4): the base cards, the decks' técnicas and the Alvorada.
        val owned = HeroId.entries.associateWith { h ->
            (CollectionCatalogue.baseAbilities(h) + decks.flatMap { it.forHero(h) } + CardAbilityId.ALVORADA_DUPLA).toSet()
        }
        val played = sortedMapOf<String, Int>()
        var journeys = 0; var completed = 0
        for ((i, deck) in decks.withIndex()) for (seed in 1L..SOLO_SEEDS) {
            val scenario = Scenario(Profile.BOT to Profile.BOT, GameMode.SOLO_BOT, deckOverride = deck, ownedOverride = owned, tag = "b516-$i")
            val r = JourneyPlaytestHarness.runJourney(seed, scenario, definition = JourneyCatalogue.volteria, config = base)
            journeys++
            if (r.completed) completed++
            // A journey may end in defeats (balance, not this step); any other violation is a bug.
            val bugs = r.violations.filter { !it.contains("derrotas demais") }
            assertTrue("seed=$seed deck=$i: ${bugs.take(3)}", bugs.isEmpty())
            assertTrue("seed=$seed deck=$i: houve luta", r.combats.isNotEmpty())
            for (c in r.combats) for ((k, v) in c.played) played.merge(k, v, Int::plus)
        }
        println("B5.16 solo Voltéria: $completed/$journeys jornadas concluídas; jogadas por carta: $played")
        val volteriaCodes = RulesetCatalogue.volteriaAbilities.map { it.code }.toSet()
        assertTrue("nenhuma técnica de Voltéria jogada no solo", played.keys.any { it in volteriaCodes })
    }

    private companion object {
        const val FIGHTS = 200L
        const val SOLO_SEEDS = 6L
    }
}

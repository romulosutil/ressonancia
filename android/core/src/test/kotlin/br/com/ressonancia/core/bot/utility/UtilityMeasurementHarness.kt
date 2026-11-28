package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.content.BotUtilityCatalogue
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.playtest.CoopPlaytestHarness
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.DeckPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.OwnedPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.Scenario
import br.com.ressonancia.core.playtest.PlayerProfiles
import br.com.ressonancia.core.playtest.Profile
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.effects.EffectOp
import br.com.ressonancia.core.rules.effects.LegacyCardCompiler
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.Random
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.math.sqrt

/**
 * 0.6.0 Etapa 8, Passo 2: medição `bridge-7-elo-janela` × `bridge-8-utilidade` com as mesmas sementes pareadas. É SIMULAÇÃO (perfis de
 * bot e o substituto "novato" do harness), não partida com pessoas.
 *
 * Opt-in: só roda com `BOT_MEASURE=1` (sem a variável o teste é ignorado; a bateria padrão não fica mais lenta). Grava em
 * `<raiz>/entregas/evidencias-0.6.0/etapa-8-medicao/<rodada>/` (`BOT_MEASURE_ROUND`, padrão "rodada-0"): `tabelas.md` e CSVs. O teste só
 * falha por erro de execução ou se o laço próprio de luta divergir do [CoopPlaytestHarness.fight]; os critérios são calculados e escritos.
 *
 * Partes (`BOT_MEASURE_PARTS`, padrão todas: `cards,journeys,nov`):
 * - **cards:** 200 lutas por carta de Voltéria no formato da etapa-5 §7 (o mesmo do `VolteriaBotTest`: os 5 encontros de Voltéria com a
 *   Sobrecarga, ciclados pela semente; deck-base com só a carta trocada pelo `alternativeTo`; `Random(seed)` da luta), com `bot+bot` e
 *   as duas orientações de `nov+bot`. Mede vitória/derrota, turnos, Vida perdida, jogadas por carta, as métricas da P11 com os
 *   denominadores do contrato, as "só relatório" e as simulações por turno do bridge-8.
 * - **journeys:** as 600 jornadas de Voltéria do golden (três Crônicas × solo e dupla × sem e com Provas × 50) e as jornadas J.2 com
 *   Provas dos cenários de bot do golden `journey-5.0-J.2-provas` (50 sementes), `bot+bot`.
 * - **nov:** `nov+bot` (novato no herói humano, bot no outro: o solo real), jornadas J.2 (primeiro mundo) e Voltéria com Provas,
 *   ≥ 1.000 sementes por orientação (`BOT_MEASURE_NOV_SEEDS`), 1ª tentativa de cada luta, diferença pareada com IC95.
 *
 * Pareamento: nas lutas, a mesma semente e o mesmo `Random`; nas jornadas, o mesmo [Scenario.seedLabel] nos dois braços (o rótulo leva o
 * código do perfil), então o sorteio da jornada e de cada luta é o mesmo até as decisões divergirem.
 */
class UtilityMeasurementHarness {
    @Test
    fun measureBridge7AgainstUtility8() {
        assumeTrue("medição da Etapa 8 é opt-in: defina ${Measure.ENV}=1", System.getenv(Measure.ENV) == "1")
        Measure.runAll()
    }
}

internal object Measure {
    const val ENV = "BOT_MEASURE"
    private val POLICIES = listOf(Profile.BOT, Profile.BOT_UTILITY)
    private fun pol(p: Profile) = if (p == Profile.BOT) "b7" else "b8"
    private val threads = Runtime.getRuntime().availableProcessors()
    private val base: RulesetConfig get() = RulesetCatalogue.localJourneyRuleset

    // ------------------------------------------------------------------------------------------------ accumulators

    /** Uma luta (para as diferenças pareadas). */
    data class Row(val key: String, val defeat: Boolean, val victory: Boolean, val turns: Int, val hpLossPct: Double,
                   val hpLossHuman: Int, val hpLossBot: Int, val fallsHuman: Int, val fallsBot: Int)

    class Acc {
        var fights = 0; var wins = 0; var defeats = 0; var timeouts = 0; var turns = 0L
        var hpLoss = 0L; var hpMax = 0L
        var hpLossHuman = 0L; var hpLossBot = 0L; var fallsHuman = 0; var fallsBot = 0
        val plays = sortedMapOf<String, Int>(); var cardSends = 0
        // P11 (só ações dos heróis pilotados por bot)
        var ucFightsInHand = 0; var ucPlaysBP = 0
        var fornalhaPlays = 0; var fornalhaConsumed = 0
        var sentencaMarks = 0; var sentencaLost = 0; var sentencaLostByPartner = 0
        var gaiolaPlays = 0; var gaiolaEligible = 0; var gaiolaOnChargedBoss = 0
        var fioPOPlays = 0; var fioPOThreat = 0
        var alvoradaPlays = 0; var alvoradaSync = 0
        var ignicaoOuroPlays = 0; var ignicaoOuroConsumed = 0
        // só relatório
        var provokePlays = 0; var provokeWithPartnerStrike = 0
        var guardToPartner = 0L; var guardToPartnerEvents = 0
        var requests = 0; var requestsTrampled = 0; var freeMoveMergedRequested = 0
        /** Pedidos que o bot viu ao planejar (o parceiro planejou antes: humano no solo; Iniciativa do parceiro na dupla de bots). */
        var requestsVisible = 0; var requestsTrampledVisible = 0
        // simulações do bridge-8
        var plannings = 0; var sims = 0L; var simMax = 0; var capped = 0
        val rows = mutableListOf<Row>()

        fun add(o: Acc) {
            fights += o.fights; wins += o.wins; defeats += o.defeats; timeouts += o.timeouts; turns += o.turns
            hpLoss += o.hpLoss; hpMax += o.hpMax; hpLossHuman += o.hpLossHuman; hpLossBot += o.hpLossBot
            fallsHuman += o.fallsHuman; fallsBot += o.fallsBot
            o.plays.forEach { (k, v) -> plays.merge(k, v, Int::plus) }; cardSends += o.cardSends
            ucFightsInHand += o.ucFightsInHand; ucPlaysBP += o.ucPlaysBP
            fornalhaPlays += o.fornalhaPlays; fornalhaConsumed += o.fornalhaConsumed
            sentencaMarks += o.sentencaMarks; sentencaLost += o.sentencaLost; sentencaLostByPartner += o.sentencaLostByPartner
            gaiolaPlays += o.gaiolaPlays; gaiolaEligible += o.gaiolaEligible; gaiolaOnChargedBoss += o.gaiolaOnChargedBoss
            fioPOPlays += o.fioPOPlays; fioPOThreat += o.fioPOThreat
            alvoradaPlays += o.alvoradaPlays; alvoradaSync += o.alvoradaSync
            ignicaoOuroPlays += o.ignicaoOuroPlays; ignicaoOuroConsumed += o.ignicaoOuroConsumed
            provokePlays += o.provokePlays; provokeWithPartnerStrike += o.provokeWithPartnerStrike
            guardToPartner += o.guardToPartner; guardToPartnerEvents += o.guardToPartnerEvents
            requests += o.requests; requestsTrampled += o.requestsTrampled; freeMoveMergedRequested += o.freeMoveMergedRequested
            requestsVisible += o.requestsVisible; requestsTrampledVisible += o.requestsTrampledVisible
            plannings += o.plannings; sims += o.sims; simMax = maxOf(simMax, o.simMax); capped += o.capped
            rows += o.rows
        }
    }

    // ------------------------------------------------------------------------------------------------ per-turn analysis

    private fun strikeOn(s: CombatState, h: HeroId): Boolean = s.enemies.any { e ->
        e.isAlive && !e.isControlledThisTurn && !e.currentIntention.isCancelled &&
            e.currentIntention.damageComponents.any { it.targetHeroId == h && it.basePlusFuriaDamage > 0 }
    }

    private fun cardType(a: CardAbilityId, config: RulesetConfig): CardType = RulesetCatalogue.cardDefinition(a, config).cardType

    /**
     * Lê um turno resolvido: [before] (estado antes), os planos (null nas jornadas, onde o harness não os expõe), os eventos e quais heróis
     * são bot. Só leitura; nada da luta muda.
     */
    fun analyzeTurn(
        before: CombatState, plans: Map<HeroId, HeroTurnPlan>?, ev: List<CombatDomainEvent>, config: RulesetConfig,
        bots: Set<HeroId>, acc: Acc, fight: FightFlags
    ) {
        val executed = ev.withIndex().filter { it.value is CombatDomainEvent.ActionExecuted }
        fun actorBefore(index: Int): HeroId? =
            (ev.subList(0, index).lastOrNull { it is CombatDomainEvent.ActionExecuted } as CombatDomainEvent.ActionExecuted?)?.heroId
        for ((i, raw) in executed) {
            val e = raw as CombatDomainEvent.ActionExecuted
            if (e.verb == ActionVerb.BRIDGE && e.abilityId != null) acc.cardSends++
            if (e.verb != ActionVerb.PLAY || e.abilityId == null) continue
            acc.plays.merge(e.abilityId.code, 1, Int::plus)
            if (e.heroId !in bots) continue
            val hero = e.heroId
            val partner = hero.partner()
            val rank = e.resolvedRank ?: CardRank.BRONZE
            val later = ev.subList(i + 1, ev.size)
            fun laterAttackBy(h: HeroId) = later.any {
                it is CombatDomainEvent.ActionExecuted && it.heroId == h && it.verb == ActionVerb.PLAY && it.abilityId != null &&
                    cardType(it.abilityId, config) == CardType.ATTACK
            }
            when (e.abilityId) {
                CardAbilityId.ULTIMO_COMPASSO -> if (rank != CardRank.GOLD) acc.ucPlaysBP++
                CardAbilityId.FORNALHA_AZUL -> { acc.fornalhaPlays++; if (laterAttackBy(hero)) acc.fornalhaConsumed++ }
                CardAbilityId.GAIOLA_DE_PRISMAS -> {
                    acc.gaiolaPlays++
                    val charged = before.enemies.filter { it.isAlive && it.kind.isBossOrElite && it.charge >= 1 }.map { it.instanceId }.toSet()
                    if (charged.isNotEmpty()) {
                        acc.gaiolaEligible++
                        val target = plans?.get(hero)?.paidActions?.firstOrNull {
                            it.verb == ActionVerb.PLAY && it.originPhysicalCardId == e.originPhysicalCardId
                        }?.target
                        // Sem o plano (jornadas): o alvo é o do 1º dano da Gaiola.
                        val targetId = (target as? ActionTarget.EnemyTarget)?.enemyInstanceId
                            ?: (later.firstOrNull { it is CombatDomainEvent.DamageDealtToEnemy && it.sourceHeroId == hero } as CombatDomainEvent.DamageDealtToEnemy?)?.targetEnemyId
                        if (targetId in charged) acc.gaiolaOnChargedBoss++
                    }
                }
                CardAbilityId.FIO_CONDUTOR -> if (rank != CardRank.BRONZE) {
                    acc.fioPOPlays++; if (strikeOn(before, HeroId.RHEN)) acc.fioPOThreat++
                }
                CardAbilityId.ALVORADA_DUPLA -> {
                    acc.alvoradaPlays++
                    val hit = later.takeWhile { it !is CombatDomainEvent.ActionExecuted }
                        .firstOrNull { it is CombatDomainEvent.DamageDealtToEnemy && it.sourceHeroId == hero } as CombatDomainEvent.DamageDealtToEnemy?
                    val partnerHit = hit != null && ev.subList(0, i).any {
                        it is CombatDomainEvent.DamageDealtToEnemy && it.sourceHeroId == partner && !it.isReaction && !it.isResonance &&
                            it.targetEnemyId == hit.targetEnemyId
                    }
                    if (partnerHit) acc.alvoradaSync++
                }
                CardAbilityId.IGNICAO_COMPARTILHADA -> if (rank == CardRank.GOLD) {
                    acc.ignicaoOuroPlays++; if (laterAttackBy(partner)) acc.ignicaoOuroConsumed++
                }
                else -> Unit
            }
            val ops = LegacyCardCompiler.compile(e.abilityId, rank, config)
            if (ops.any { it is EffectOp.Posture && it.provoke }) {
                acc.provokePlays++; if (strikeOn(before, partner)) acc.provokeWithPartnerStrike++
            }
        }
        // Sentença (golpe adiado): marca do bot que não detonou no mesmo turno (o alvo morreu antes).
        val detonated = ev.filterIsInstance<CombatDomainEvent.DelayedStrikeDetonated>().map { it.effectId }.toSet()
        for ((mi, m) in ev.withIndex()) if (m is CombatDomainEvent.DelayedStrikeMarked && m.ownerHeroId in bots) {
            acc.sentencaMarks++
            if (m.effectId !in detonated) {
                acc.sentencaLost++
                val kill = ev.subList(mi + 1, ev.size).firstOrNull {
                    it is CombatDomainEvent.DamageDealtToEnemy && it.targetEnemyId == m.targetEnemyId && it.remainingHp <= 0
                } as CombatDomainEvent.DamageDealtToEnemy?
                if (kill?.sourceHeroId == m.ownerHeroId.partner()) acc.sentencaLostByPartner++
            }
        }
        // Guarda dada pelo bot ao parceiro: GuardGainedByHero do parceiro cuja ação mais recente é do bot.
        for ((i, x) in ev.withIndex()) if (x is CombatDomainEvent.GuardGainedByHero && x.amount > 0) {
            val actor = actorBefore(i)
            if (actor != null && actor in bots && x.heroId == actor.partner()) { acc.guardToPartner += x.amount; acc.guardToPartnerEvents++ }
        }
        // Último Compasso em Bronze/Prata na mão de um bot (para o denominador "por luta em que esteve na mão").
        for (h in bots) if (!before.hero(h).isFallen && before.hero(h).hand.any { it.abilityId == CardAbilityId.ULTIMO_COMPASSO && it.rank != CardRank.GOLD })
            fight.ucInHand = true
        // Pedido de promoção do parceiro atropelado pelo bot (B8.14) e movimento grátis que fundiu carta pedida.
        if (plans != null) for (bot in bots) {
            val requester = bot.partner()
            val req = plans.getValue(requester).promotionRequest ?: continue
            if (before.hero(requester).isFallen || before.hero(bot).isFallen) continue
            acc.requests++
            val requested = req.targetPhysicalCardIds.flatMap { id ->
                before.hero(bot).hand.firstOrNull { st -> st.members.any { it.id == id } }?.members?.map { it.id } ?: listOf(id)
            }.toSet()
            val partnerInit = before.initiative == requester
            val trampled = plans.getValue(bot).paidActions.withIndex().any { (idx, a) ->
                val slot = idx + 1
                val beforeRequest = if (partnerInit) slot < req.actionSlotNumber else slot <= req.actionSlotNumber
                beforeRequest && (a.verb == ActionVerb.PLAY || a.verb == ActionVerb.BRIDGE) && a.originPhysicalCardId in requested
            }
            if (trampled) acc.requestsTrampled++
            val visible = if (bots.size == 1) true else before.initiative == requester
            if (visible) { acc.requestsVisible++; if (trampled) acc.requestsTrampledVisible++ }
            if (plans.getValue(bot).freeMove?.verb == ActionVerb.FREE_MOVE) {
                val firstPaid = ev.indexOfFirst { it is CombatDomainEvent.ActionExecuted && it.slotLabel != "M" }.let { if (it < 0) ev.size else it }
                if (ev.subList(0, firstPaid).any { it is CombatDomainEvent.HandMerged && it.heroId == bot && it.memberIds.any { m -> m in requested } })
                    acc.freeMoveMergedRequested++
            }
        }
    }

    class FightFlags { var ucInHand = false; val falls = IntArray(2); val hpLoss = IntArray(2) }

    private fun idx(h: HeroId) = if (h == HeroId.RHEN) 0 else 1

    private fun tallyHeroes(ev: List<CombatDomainEvent>, f: FightFlags) {
        for (x in ev) when (x) {
            is CombatDomainEvent.HeroFallen -> f.falls[idx(x.heroId)]++
            is CombatDomainEvent.DamageDealtToHero -> f.hpLoss[idx(x.targetHeroId)] += x.hpLost
            else -> Unit
        }
    }

    // ------------------------------------------------------------------------------------------------ own fight loop (= CoopPlaytestHarness.fight)

    private fun planOne(profile: Profile, s: CombatState, hero: HeroId, config: RulesetConfig, rnd: Random, acc: Acc): HeroTurnPlan {
        if (profile == Profile.BOT_UTILITY && !s.hero(hero).isFallen) {
            val r = UtilityBotPlanner.planDetailed(s, hero, config = config)
            acc.plannings++; acc.sims += r.simulations; acc.simMax = maxOf(acc.simMax, r.simulations); if (r.capped) acc.capped++
            return r.plan
        }
        return PlayerProfiles.plan(profile, s, hero, config, rnd)
    }

    /** Mesma ordem do [CoopPlaytestHarness.planTurn]: solo (um bot) = humano primeiro; senão a Iniciativa primeiro. */
    private fun planTurn(state: CombatState, pair: Pair<Profile, Profile>, config: RulesetConfig, rnd: Random, acc: Acc): Pair<HeroTurnPlan, HeroTurnPlan> {
        val prof = mapOf(HeroId.RHEN to pair.first, HeroId.ILSA to pair.second)
        val bots = prof.filterValues { it.isBot }.keys
        val first = if (bots.size == 1) bots.first().partner() else state.initiative
        val second = first.partner()
        var s = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
        val p1 = planOne(prof.getValue(first), s, first, config, rnd, acc)
        s = s.updatePlan(first) { HeroTurnPlan(first, pings = p1.pings, promotionRequest = p1.promotionRequest, isConfirmed = true) }
        val p2 = planOne(prof.getValue(second), s, second, config, rnd, acc)
        return if (first == HeroId.RHEN) p1 to p2 else p2 to p1
    }

    fun fight(start: CombatState, pair: Pair<Profile, Profile>, config: RulesetConfig, rnd: Random, acc: Acc, key: String): CombatState {
        val bots = HeroId.entries.filter { (if (it == HeroId.RHEN) pair.first else pair.second).isBot }.toSet()
        var state = start
        var turns = 0
        val flags = FightFlags()
        while (state.phase == CombatPhase.PLANNING && turns < CoopPlaytestHarness.TURN_CAP) {
            val (pr, pi) = planTurn(state, pair, config, rnd, acc)
            val r = GameEngine.resolveTurn(state, pr, pi, "pt3_${state.combatId}_${state.attemptId}_${turns}",
                autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = config)
            turns++
            analyzeTurn(state, mapOf(HeroId.RHEN to pr, HeroId.ILSA to pi), r.events, config, bots, acc, flags)
            tallyHeroes(r.events, flags)
            state = r.nextState
        }
        val defeat = state.phase == CombatPhase.DEFEAT
        val victory = state.phase == CombatPhase.VICTORY
        acc.fights++; acc.turns += turns
        if (victory) acc.wins++ else if (defeat) acc.defeats++ else acc.timeouts++
        if (flags.ucInHand) acc.ucFightsInHand++
        val loss = flags.hpLoss.sum(); val max = start.rhen.maxHp + start.ilsa.maxHp
        acc.hpLoss += loss; acc.hpMax += max
        val human = HeroId.entries.firstOrNull { it !in bots && bots.size == 1 }
        val hl = human?.let { flags.hpLoss[idx(it)] } ?: 0; val bl = human?.let { flags.hpLoss[idx(it.partner())] } ?: 0
        val hf = human?.let { flags.falls[idx(it)] } ?: 0; val bf = human?.let { flags.falls[idx(it.partner())] } ?: 0
        acc.hpLossHuman += hl; acc.hpLossBot += bl; acc.fallsHuman += hf; acc.fallsBot += bf
        acc.rows += Row(key, defeat, victory, turns, 100.0 * loss / max, hl, bl, hf, bf)
        return state
    }

    // ------------------------------------------------------------------------------------------------ part 1: 200 fights per card

    private fun def(a: CardAbilityId) = RulesetCatalogue.cardDefinition(a, base)

    private fun deckWith(card: CardAbilityId): DeckSelection {
        val d = def(card)
        val alt = d.alternativeTo!!
        if (d.cardType == CardType.BRIDGE) return DeckSelection.default().withBridge(card)
        val owner = CollectionCatalogue.ownerOf(card)!!
        return DeckSelection.default().with(owner, CollectionCatalogue.baseAbilities(owner).map { if (it == alt) card else it })
    }

    /** Os encontros de Voltéria do `VolteriaBotTest` (etapa-5 §7), ciclados pela semente. */
    private val encounters: List<Triple<List<EnemyKind>, Int, Int>> = listOf(
        Triple(listOf(EnemyKind.DRONE_VARREDURA, EnemyKind.DRONE_VARREDURA), 1, 0),
        Triple(listOf(EnemyKind.SEGURANCA_CROMADO, EnemyKind.DRONE_VARREDURA), 1, 0),
        Triple(List(3) { EnemyKind.DRONE_VARREDURA }, 2, 0),
        Triple(listOf(EnemyKind.EXECUTOR_CROMO, EnemyKind.DRONE_VARREDURA), 4, 0),
        Triple(listOf(EnemyKind.AURORA_PERPETUA), 5, JourneyBalance.KAEL_BASE_OPENING_CHARGE)
    )
    private val encounterNames = listOf("drones", "seguranca+drone", "3 drones", "executor+drone", "aurora")

    private fun volteriaFight(seed: Long, deck: DeckSelection): CombatState {
        val (kinds, level, charge) = encounters[(seed % encounters.size).toInt()]
        val rhenMax = 80 + (level - 1) * JourneyBalance.RHEN_HP_PER_LEVEL
        val ilsaMax = 60 + (level - 1) * JourneyBalance.ILSA_HP_PER_LEVEL
        val mods = JourneyBalance.modifiersFor(level, emptyList(), rhenMax, ilsaMax, eraId = EraCatalogue.FUTURO_VOLTERIA)
        return GameEngine.setupCombat("vbot_$seed", "a1", seed, kinds, bossOpeningCharge = charge,
            config = JourneyBalance.deriveConfig(base, mods), deck = deck).copy(modifiers = mods)
    }

    /** Duplas do formato por carta: rótulo, perfis (Rhen, Ilsa) dado o bot. */
    private val cardDuos: List<Pair<String, (Profile) -> Pair<Profile, Profile>>> = listOf(
        "bot+bot" to { p -> p to p },
        "nov(R)+bot(I)" to { p -> Profile.NOVATO to p },
        "bot(R)+nov(I)" to { p -> p to Profile.NOVATO }
    )

    class CardCell(val card: CardAbilityId?, val duo: String, val policy: Profile, val acc: Acc)

    fun runCards(fights: Long): List<CardCell> {
        val cards: List<CardAbilityId?> = RulesetCatalogue.volteriaAbilities.toList() + listOf(null) // null = deck-base (referência)
        val pool = Executors.newFixedThreadPool(threads)
        try {
            val jobs = cards.flatMap { card ->
                cardDuos.flatMap { (duo, pairOf) ->
                    POLICIES.map { policy ->
                        pool.submit(Callable {
                            val deck = card?.let { deckWith(it) } ?: DeckSelection.default()
                            val acc = Acc()
                            for (seed in 1L..fights) {
                                val start = volteriaFight(seed, deck)
                                val cfg = RulesetCatalogue.configFor(start)
                                val end = fight(start, pairOf(policy), cfg, Random(seed), acc, encounterNames[(seed % encounters.size).toInt()])
                                // Auto-conferência (só a 1ª semente de cada célula): o laço próprio = o CoopPlaytestHarness.fight.
                                if (seed == 1L) {
                                    val ref = CoopPlaytestHarness.fight(start, pairOf(policy), cfg, Random(seed))
                                    assertEquals("laço próprio ≠ CoopPlaytestHarness.fight ($card $duo ${policy.code})", ref.state, end)
                                }
                            }
                            CardCell(card, duo, policy, acc)
                        })
                    }
                }
            }
            return jobs.map { it.get() }
        } finally { pool.shutdown() }
    }

    // ------------------------------------------------------------------------------------------------ part 2/3: journeys

    class FightRec(val key: String, val attempt: Int, val outcome: String, val turns: Int, val hpLoss: Int, val maxHp: Int,
                   val hpLossHuman: Int, val hpLossBot: Int, val fallsHuman: Int, val fallsBot: Int)

    class JourneyOut(val set: String, val group: String, val policy: Profile, val seed: Long, val completed: Boolean, val attempts: Int,
                     val turns: Int, val fights: List<FightRec>, val played: Map<String, Int>, val loans: List<CardAbilityId>,
                     val violations: List<String>, val acc: Acc)

    private class JourneyJob(val set: String, val group: String, val policy: Profile, val scenario: Scenario, val provas: Boolean,
                             val config: RulesetConfig, val definition: br.com.ressonancia.core.content.JourneyDefinition,
                             val chronicle: br.com.ressonancia.core.chronicle.Chronicle)

    private fun runJourneys(jobs: List<JourneyJob>, seeds: LongRange): List<JourneyOut> {
        val pool = Executors.newFixedThreadPool(threads)
        try {
            val futures = jobs.flatMap { j ->
                seeds.map { seed ->
                    pool.submit(Callable {
                        val acc = Acc()
                        val bots = HeroId.entries.filter { (if (it == HeroId.RHEN) j.scenario.pair.first else j.scenario.pair.second).isBot }.toSet()
                        val flags = mutableMapOf<String, FightFlags>()
                        val r = JourneyPlaytestHarness.runJourney(seed, j.scenario, definition = j.definition, provas = j.provas, config = j.config,
                            chronicle = j.chronicle,
                            onTurn = { act, key, attempt, before, events ->
                                val f = flags.getOrPut("$act/$key/$attempt") { FightFlags() }
                                analyzeTurn(before, null, events, RulesetCatalogue.configFor(before), bots, acc, f)
                                tallyHeroes(events, f)
                            })
                        val human = if (bots.size == 1) HeroId.entries.first { it !in bots } else null
                        val fights = r.combats.map { c ->
                            val f = flags["${c.act}/${c.combatKey}/${c.attempt}"] ?: FightFlags()
                            FightRec("${c.act}:${c.combatKey}", c.attempt, c.outcome, c.turns, c.hpLossRhen + c.hpLossIlsa, c.maxRhen + c.maxIlsa,
                                human?.let { f.hpLoss[idx(it)] } ?: 0, human?.let { f.hpLoss[idx(it.partner())] } ?: 0,
                                human?.let { f.falls[idx(it)] } ?: 0, human?.let { f.falls[idx(it.partner())] } ?: 0)
                        }
                        val played = sortedMapOf<String, Int>().also { m -> r.combats.forEach { c -> c.played.forEach { (k, v) -> m.merge(k, v, Int::plus) } } }
                        val adv = r.finalAdventure
                        val loans = if (j.scenario.mode == GameMode.SOLO_BOT) adv.journey?.loanedFor(adv.humanHero.partner()).orEmpty() else emptyList()
                        JourneyOut(j.set, j.group, j.policy, seed, r.completed, r.totalAttempts, r.combats.sumOf { it.turns }, fights, played, loans,
                            r.violations, acc)
                    })
                }
            }
            return futures.map { it.get() }
        } finally { pool.shutdown() }
    }

    private fun volteriaChronicles() = volteriaGoldenChronicles()

    /** As 600 jornadas de Voltéria do golden e as J.2 com Provas dos cenários de bot do golden, bot+bot, pareadas pelo rótulo do bridge-7. */
    fun runBotJourneys(): List<JourneyOut> {
        val chronicles = volteriaChronicles()
        val jobs = mutableListOf<JourneyJob>()
        for ((tag, chronicle) in chronicles) for (mode in listOf(GameMode.SOLO_BOT, GameMode.LOCAL_DUO)) for (provas in listOf(false, true)) {
            val seedLabel = Scenario(Profile.BOT to Profile.BOT, mode, DeckPolicy.DEFAULT, OwnedPolicy.BASE, tag = tag).baseLabel
            for (p in POLICIES) {
                val sc = Scenario(p to p, mode, DeckPolicy.DEFAULT, OwnedPolicy.BASE, tag = tag, seedLabel = seedLabel)
                val group = "${if (mode == GameMode.SOLO_BOT) "solo" else "dupla"}/${if (provas) "provas" else "sem-provas"}/$tag"
                jobs += JourneyJob("volteria-600", group, p, sc, provas, base, JourneyCatalogue.volteria, chronicle)
            }
        }
        val presentDeck = DeckSelection(
            mapOf(
                HeroId.RHEN to listOf(CardAbilityId.IMPACTO_ALVORECER, CardAbilityId.BIGORNA_FIRME, CardAbilityId.INVESTIDA_RUBRA),
                HeroId.ILSA to listOf(CardAbilityId.PRISAO_CRISTAL, CardAbilityId.RUNA_DA_FISSURA, CardAbilityId.VEU_ESPELHADO)
            ),
            bridgeAbility = CardAbilityId.PONTE_DE_GEADA
        )
        val presentCards = listOf(CardAbilityId.BIGORNA_FIRME, CardAbilityId.RUNA_DA_FISSURA, CardAbilityId.PONTE_DE_GEADA)
        val presentOwned = HeroId.entries.associateWith { h ->
            CollectionCatalogue.baseAbilities(h).toSet() + presentCards.filter { CollectionCatalogue.ownerOf(it) == h || CollectionCatalogue.ownerOf(it) == null }
        }
        fun j2(p: Profile, mode: GameMode, decks: DeckPolicy, owned: OwnedPolicy, fixed: Boolean) =
            if (fixed) Scenario(p to p, mode, decks, owned, deckOverride = presentDeck, ownedOverride = presentOwned, tag = "j2deck")
            else Scenario(p to p, mode, decks, owned)
        for ((mode, decks, owned, fixed) in listOf(
            Quad(GameMode.SOLO_BOT, DeckPolicy.DEFAULT, OwnedPolicy.BASE, true),
            Quad(GameMode.LOCAL_DUO, DeckPolicy.DEFAULT, OwnedPolicy.BASE, true),
            Quad(GameMode.LOCAL_DUO, DeckPolicy.RANDOM, OwnedPolicy.ALL, false)
        )) {
            val seedLabel = j2(Profile.BOT, mode, decks, owned, fixed).baseLabel
            for (p in POLICIES) {
                val sc = j2(p, mode, decks, owned, fixed).copy(seedLabel = seedLabel)
                jobs += JourneyJob("j2-provas", seedLabel.substringAfter('/'), p, sc, true, RulesetCatalogue.rulesetJ2, JourneyCatalogue.world1,
                    br.com.ressonancia.core.chronicle.Chronicle())
            }
        }
        return runJourneys(jobs, 1L..50L)
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    /** nov+bot: novato no herói humano, bot no outro (o solo real), J.2 e Voltéria com Provas, nas duas orientações. */
    fun runNovJourneys(seeds: Long): List<JourneyOut> {
        val jobs = mutableListOf<JourneyJob>()
        for ((world, def, cfg) in listOf(
            Triple("j2", JourneyCatalogue.world1, RulesetCatalogue.rulesetJ2),
            Triple("volteria", JourneyCatalogue.volteria, base)
        )) for (human in HeroId.entries) {
            val orient = if (human == HeroId.RHEN) "nov(R)+bot(I)" else "bot(R)+nov(I)"
            for (p in POLICIES) {
                val pair = if (human == HeroId.RHEN) Profile.NOVATO to p else p to Profile.NOVATO
                val sc = Scenario(pair, GameMode.SOLO_BOT, DeckPolicy.DEFAULT, OwnedPolicy.BASE,
                    seedLabel = "medicao-etapa8/$world/$orient", forcedHumanHero = human)
                jobs += JourneyJob("nov+bot", "$world/$orient", p, sc, true, cfg, def, br.com.ressonancia.core.chronicle.Chronicle())
            }
        }
        return runJourneys(jobs, 1L..seeds)
    }

    // ------------------------------------------------------------------------------------------------ statistics

    data class Ci(val n: Int, val mean: Double, val lo: Double, val hi: Double) {
        fun fmt(d: Int = 2) = if (n == 0) "—" else "${f(mean, d)} [${f(lo, d)}; ${f(hi, d)}]"
    }

    /** Média das diferenças pareadas com IC95 normal (1,96 × erro-padrão). */
    fun pairedCi(d: DoubleArray): Ci {
        val n = d.size
        if (n == 0) return Ci(0, Double.NaN, Double.NaN, Double.NaN)
        val mean = d.average()
        val sd = if (n > 1) sqrt(d.sumOf { (it - mean) * (it - mean) } / (n - 1)) else 0.0
        val se = sd / sqrt(n.toDouble())
        return Ci(n, mean, mean - 1.96 * se, mean + 1.96 * se)
    }

    fun f(x: Double, d: Int = 2): String = if (x.isNaN()) "—" else "%.${d}f".format(java.util.Locale.ROOT, x).replace('.', ',')
    fun pct(num: Number, den: Number, d: Int = 1): String = if (den.toDouble() == 0.0) "— (0)" else "${f(100.0 * num.toDouble() / den.toDouble(), d)}% (${num}/${den})"

    // ------------------------------------------------------------------------------------------------ run + write

    fun projectRoot(): File {
        var dir: File? = File(Measure::class.java.protectionDomain.codeSource.location.toURI()).absoluteFile
        while (dir != null) {
            if (File(dir, "AGENTS.md").isFile && File(dir, "android").isDirectory) return dir
            dir = dir.parentFile
        }
        error("raiz do projeto não encontrada")
    }

    fun runAll() {
        val round = System.getenv("BOT_MEASURE_ROUND") ?: "rodada-0"
        val parts = (System.getenv("BOT_MEASURE_PARTS") ?: "cards,journeys,nov").split(',').map { it.trim() }.toSet()
        val fights = System.getenv("BOT_MEASURE_FIGHTS")?.toLong() ?: 200L
        val novSeeds = System.getenv("BOT_MEASURE_NOV_SEEDS")?.toLong() ?: 1000L
        val out = File(projectRoot(), "entregas/evidencias-0.6.0/etapa-8-medicao/$round").apply { mkdirs() }
        val md = StringBuilder()
        md.appendLine("# Medição da Etapa 8 — $round (gerado por `UtilityMeasurementHarness`; simulação, não partida com pessoas)")
        md.appendLine()
        md.appendLine("Catálogo: `${BotUtilityCatalogue.VERSION}`, BEAM_WIDTH ${BotUtilityCatalogue.BEAM_WIDTH}, teto ${BotUtilityCatalogue.MAX_SIMULATIONS_PER_TURN}, " +
            "pesos a..h = " + BotUtilityCatalogue.Consideration.entries.joinToString(", ") { "${it.code} ${BotUtilityCatalogue.weight(it)}" } + ".")
        md.appendLine()
        val timing = StringBuilder()
        if ("cards" in parts) {
            val t0 = System.nanoTime()
            val cells = runCards(fights)
            timing.appendLine("cards: ${f((System.nanoTime() - t0) / 1e9, 1)} s")
            writeCards(cells, fights, md, out)
        }
        if ("journeys" in parts) {
            val t0 = System.nanoTime()
            val js = runBotJourneys()
            timing.appendLine("journeys: ${f((System.nanoTime() - t0) / 1e9, 1)} s")
            writeBotJourneys(js, md, out)
        }
        if ("nov" in parts) {
            val t0 = System.nanoTime()
            val js = runNovJourneys(novSeeds)
            timing.appendLine("nov: ${f((System.nanoTime() - t0) / 1e9, 1)} s")
            writeNov(js, novSeeds, md, out)
        }
        md.appendLine("## Tempos"); md.appendLine(); md.appendLine("```"); md.append(timing); md.appendLine("```")
        File(out, "tabelas.md").writeText(md.toString())
        println(md)
    }

    // ---- cards
    private fun writeCards(cells: List<CardCell>, fights: Long, md: StringBuilder, out: File) {
        fun cell(card: CardAbilityId?, duo: String, p: Profile) = cells.first { it.card == card && it.duo == duo && it.policy == p }.acc
        val cards = RulesetCatalogue.volteriaAbilities.toList()
        md.appendLine("## 1. Formato \"$fights lutas por carta\" (etapa-5 §7)")
        md.appendLine()
        for ((duo, _) in cardDuos) {
            md.appendLine("### $duo — vitória, derrota, turnos, Vida perdida e jogadas da carta")
            md.appendLine()
            md.appendLine("| Carta | Vitória b7 | Vitória b8 | Derrota b7 | Derrota b8 | Δ derrota pp [IC95] | Turnos b7 | Turnos b8 | Δ turnos [IC95] | Vida perdida % b7 | b8 | Jogadas b7 | b8 | Envios b7 | b8 |")
            md.appendLine("|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|")
            for (card in cards + listOf(null)) {
                val a = cell(card, duo, Profile.BOT); val b = cell(card, duo, Profile.BOT_UTILITY)
                val dDef = pairedCi(DoubleArray(a.rows.size) { 100.0 * ((if (b.rows[it].defeat) 1 else 0) - (if (a.rows[it].defeat) 1 else 0)) })
                val dT = pairedCi(DoubleArray(a.rows.size) { (b.rows[it].turns - a.rows[it].turns).toDouble() })
                val name = card?.code ?: "(deck-base)"
                val pa = card?.let { a.plays[it.code] ?: 0 }?.toString() ?: "—"; val pb = card?.let { b.plays[it.code] ?: 0 }?.toString() ?: "—"
                md.appendLine("| $name | ${pct(a.wins, a.fights)} | ${pct(b.wins, b.fights)} | ${pct(a.defeats, a.fights)} | ${pct(b.defeats, b.fights)} | ${dDef.fmt(1)} | " +
                    "${f(a.turns.toDouble() / a.fights)} | ${f(b.turns.toDouble() / b.fights)} | ${dT.fmt(2)} | ${f(100.0 * a.hpLoss / a.hpMax, 1)} | ${f(100.0 * b.hpLoss / b.hpMax, 1)} | " +
                    "$pa | $pb | ${a.cardSends} | ${b.cardSends} |")
            }
            md.appendLine()
        }
        // P11 (bot+bot é o formato da etapa-5 §7 e o critério; nov+bot mostra o bot no dono da carta)
        md.appendLine("### Métricas da P11 (denominadores do contrato)")
        md.appendLine()
        md.appendLine("| Métrica | Dupla | bridge-7 | bridge-8 | Δ (b8 − b7) [IC95, não pareado] | Melhor é | Critério |")
        md.appendLine("|---|---|---|---|---|---|---|")
        val csv = StringBuilder("metric,duo,policy,num,den,value\n")
        fun total(duo: String, p: Profile) = Acc().also { t -> cells.filter { it.duo == duo && it.policy == p && it.card != null }.forEach { t.add(it.acc) } }
        data class M(val name: String, val higher: Boolean?, val num: (Acc) -> Number, val den: (Acc) -> Number, val ratio: Boolean = true)
        val metrics = listOf(
            M("Último Compasso: jogadas B/P por luta com ele (B/P) na mão", true, { it.ucPlaysBP }, { it.ucFightsInHand }, ratio = false),
            M("Fornalha: bônus consumido por Ataque do Rhen no mesmo turno", true, { it.fornalhaConsumed }, { it.fornalhaPlays }),
            M("Sentença: marca perdida (alvo morto antes da detonação)", false, { it.sentencaLost }, { it.sentencaMarks }),
            M("Gaiola: em chefe/elite com Carga ≥ 1, quando havia um vivo", true, { it.gaiolaOnChargedBoss }, { it.gaiolaEligible }),
            M("Fio P/O: jogado em turno com golpe anunciado no Rhen", true, { it.fioPOThreat }, { it.fioPOPlays }),
            M("Alvorada: resolveu com Sincronia (só relatório)", null, { it.alvoradaSync }, { it.alvoradaPlays }),
            M("Ignição Ouro: +4 consumido no mesmo turno (só relatório)", null, { it.ignicaoOuroConsumed }, { it.ignicaoOuroPlays })
        )
        for (duo in cardDuos.map { it.first }) {
            val a = total(duo, Profile.BOT); val b = total(duo, Profile.BOT_UTILITY)
            for (m in metrics) {
                fun v(x: Acc) = if (m.den(x).toDouble() == 0.0) Double.NaN else m.num(x).toDouble() / m.den(x).toDouble()
                fun show(x: Acc) = if (m.ratio) pct(m.num(x), m.den(x)) else "${f(v(x), 3)} (${m.num(x)}/${m.den(x)})"
                val va = v(a); val vb = v(b)
                val verdict = when {
                    m.higher == null -> "só relatório"
                    duo != "bot+bot" -> "(informativo)"
                    va.isNaN() || vb.isNaN() -> "sem amostra"
                    (m.higher == true && vb > va) || (m.higher == false && vb < va) -> "PASSOU"
                    else -> "FALHOU"
                }
                val diff = if (!m.ratio || va.isNaN() || vb.isNaN()) "—" else {
                    val na = m.den(a).toDouble(); val nb = m.den(b).toDouble()
                    val se = sqrt(va * (1 - va) / na + vb * (1 - vb) / nb) * 100
                    val d = (vb - va) * 100
                    "${f(d, 1)} pp [${f(d - 1.96 * se, 1)}; ${f(d + 1.96 * se, 1)}]"
                }
                md.appendLine("| ${m.name} | $duo | ${show(a)} | ${show(b)} | $diff | ${when (m.higher) { true -> "maior"; false -> "menor"; null -> "—" }} | $verdict |")
                csv.appendLine("\"${m.name}\",$duo,b7,${m.num(a)},${m.den(a)},${f(va, 4).replace(',', '.')}")
                csv.appendLine("\"${m.name}\",$duo,b8,${m.num(b)},${m.den(b)},${f(vb, 4).replace(',', '.')}")
            }
        }
        md.appendLine()
        for (duo in cardDuos.map { it.first }) {
            val a = total(duo, Profile.BOT); val b = total(duo, Profile.BOT_UTILITY)
            if (a.sentencaLost + b.sentencaLost > 0)
                md.appendLine("Sentença perdida com o golpe final do PARCEIRO ($duo): b7 ${a.sentencaLostByPartner}/${a.sentencaLost}, b8 ${b.sentencaLostByPartner}/${b.sentencaLost}.")
        }
        md.appendLine()
        md.appendLine("### Só relatório (PB-5) e simulações por turno")
        md.appendLine()
        md.appendLine("| Dupla | Política | Vida perdida humano / bot (média por luta) | Quedas humano / bot (por luta) | Provocar do bot (com golpe no parceiro) | Guarda dada ao parceiro (total; vezes) | Pedidos de promoção do parceiro (atropelados) [vistos pelo bot ao planejar (atropelados)] | Mov. grátis fundiu carta pedida | Simulações por turno (média / máx; teto atingido) |")
        md.appendLine("|---|---|---|---|---|---|---|---|---|")
        for (duo in cardDuos.map { it.first }) for (p in POLICIES) {
            val t = total(duo, p)
            val hum = if (duo == "bot+bot") "—" else "${f(t.hpLossHuman.toDouble() / t.fights)} / ${f(t.hpLossBot.toDouble() / t.fights)}"
            val fal = if (duo == "bot+bot") "—" else "${f(t.fallsHuman.toDouble() / t.fights, 3)} / ${f(t.fallsBot.toDouble() / t.fights, 3)}"
            val sims = if (t.plannings == 0) "—" else "${f(t.sims.toDouble() / t.plannings, 1)} / ${t.simMax}; ${t.capped} de ${t.plannings}"
            md.appendLine("| $duo | ${pol(p)} | $hum | $fal | ${t.provokePlays} (${t.provokeWithPartnerStrike}) | ${t.guardToPartner}; ${t.guardToPartnerEvents} | ${t.requests} (${t.requestsTrampled}) [${t.requestsVisible} (${t.requestsTrampledVisible})] | ${t.freeMoveMergedRequested} | $sims |")
        }
        md.appendLine()
        // Jogadas por carta (todas as cartas) no deck de cada carta de Voltéria: só bot+bot, para o formato da etapa-5 §7.
        File(out, "p11.csv").writeText(csv.toString())
        val rows = StringBuilder("card,duo,policy,encounter,seedIndex,defeat,victory,turns,hpLossPct,hpLossHuman,hpLossBot,fallsHuman,fallsBot\n")
        for (c in cells) c.acc.rows.forEachIndexed { i, r ->
            rows.appendLine("${c.card?.code ?: "base"},${c.duo},${pol(c.policy)},${r.key},${i + 1},${r.defeat},${r.victory},${r.turns},${f(r.hpLossPct, 2).replace(',', '.')},${r.hpLossHuman},${r.hpLossBot},${r.fallsHuman},${r.fallsBot}")
        }
        File(out, "lutas-por-carta.csv").writeText(rows.toString())
        val plays = StringBuilder("card_deck,duo,policy,ability,plays\n")
        for (c in cells) c.acc.plays.forEach { (k, v) -> plays.appendLine("${c.card?.code ?: "base"},${c.duo},${pol(c.policy)},$k,$v") }
        File(out, "jogadas-por-carta.csv").writeText(plays.toString())
    }

    // ---- bot journeys
    private fun firstAttempt(js: List<JourneyOut>) = js.flatMap { j -> j.fights.filter { it.attempt == 1 }.map { j.seed to it } }

    private fun writeBotJourneys(js: List<JourneyOut>, md: StringBuilder, out: File) {
        md.appendLine("## 2. Jornadas bot+bot (conjuntos dos goldens)")
        md.appendLine()
        md.appendLine("| Conjunto | Grupo | Jornadas | Concluídas b7 | b8 | Lutas jogadas por jornada (com repetições) b7 | b8 | Turnos por jornada b7 | b8 | Derrota 1ª tentativa b7 | b8 | Vida perdida % (1ª tent.) b7 | b8 | Violações b7/b8 |")
        md.appendLine("|---|---|---|---|---|---|---|---|---|---|---|---|---|---|")
        val csv = StringBuilder("set,group,policy,seed,completed,attempts,turns,violations\n")
        for ((key, list) in js.groupBy { it.set to it.group }) {
            val a = list.filter { it.policy == Profile.BOT }; val b = list.filter { it.policy == Profile.BOT_UTILITY }
            fun fa(x: List<JourneyOut>) = firstAttempt(x).map { it.second }
            fun def(x: List<JourneyOut>) = fa(x).let { pct(it.count { r -> r.outcome == "D" }, it.size) }
            fun loss(x: List<JourneyOut>) = fa(x).let { f(100.0 * it.sumOf { r -> r.hpLoss } / it.sumOf { r -> r.maxHp }.coerceAtLeast(1), 1) }
            md.appendLine("| ${key.first} | ${key.second} | ${a.size} | ${a.count { it.completed }} | ${b.count { it.completed }} | " +
                "${f(a.map { it.attempts }.average())} | ${f(b.map { it.attempts }.average())} | ${f(a.map { it.turns }.average(), 1)} | ${f(b.map { it.turns }.average(), 1)} | " +
                "${def(a)} | ${def(b)} | ${loss(a)} | ${loss(b)} | ${a.sumOf { it.violations.size }}/${b.sumOf { it.violations.size }} |")
            for (j in list) csv.appendLine("${j.set},${j.group},${pol(j.policy)},${j.seed},${j.completed},${j.attempts},${j.turns},${j.violations.size}")
        }
        md.appendLine()
        // Por luta (1ª tentativa), somando os grupos de cada conjunto.
        for (set in js.map { it.set }.distinct()) {
            md.appendLine("### $set — por luta, 1ª tentativa (todos os grupos)")
            md.appendLine()
            md.appendLine("| Luta | n b7 / b8 | Vitória b7 | b8 | Derrota b7 | b8 | Turnos b7 | b8 | Vida perdida % b7 | b8 |")
            md.appendLine("|---|---|---|---|---|---|---|---|---|---|")
            val sj = js.filter { it.set == set }
            val fa = firstAttempt(sj.filter { it.policy == Profile.BOT }).map { it.second }.groupBy { it.key }
            val fb = firstAttempt(sj.filter { it.policy == Profile.BOT_UTILITY }).map { it.second }.groupBy { it.key }
            for (k in (fa.keys + fb.keys).sorted()) {
                val a = fa[k].orEmpty(); val b = fb[k].orEmpty()
                md.appendLine("| $k | ${a.size} / ${b.size} | ${pct(a.count { it.outcome == "V" }, a.size)} | ${pct(b.count { it.outcome == "V" }, b.size)} | " +
                    "${pct(a.count { it.outcome == "D" }, a.size)} | ${pct(b.count { it.outcome == "D" }, b.size)} | ${f(a.map { it.turns }.average())} | ${f(b.map { it.turns }.average())} | " +
                    "${f(100.0 * a.sumOf { it.hpLoss } / a.sumOf { it.maxHp }.coerceAtLeast(1), 1)} | ${f(100.0 * b.sumOf { it.hpLoss } / b.sumOf { it.maxHp }.coerceAtLeast(1), 1)} |")
            }
            md.appendLine()
            // Jogadas por carta e empréstimos do bot no solo.
            val pa = sortedMapOf<String, Int>(); val pb = sortedMapOf<String, Int>()
            sj.filter { it.policy == Profile.BOT }.forEach { j -> j.played.forEach { (c, n) -> pa.merge(c, n, Int::plus) } }
            sj.filter { it.policy == Profile.BOT_UTILITY }.forEach { j -> j.played.forEach { (c, n) -> pb.merge(c, n, Int::plus) } }
            md.appendLine("Jogadas por carta ($set): " + (pa.keys + pb.keys).sorted().joinToString("; ") { "$it ${pa[it] ?: 0}→${pb[it] ?: 0}" })
            md.appendLine()
            val la = sortedMapOf<String, Int>(); val lb = sortedMapOf<String, Int>()
            sj.filter { it.policy == Profile.BOT }.forEach { j -> j.loans.forEach { la.merge(it.code, 1, Int::plus) } }
            sj.filter { it.policy == Profile.BOT_UTILITY }.forEach { j -> j.loans.forEach { lb.merge(it.code, 1, Int::plus) } }
            if (la.isNotEmpty() || lb.isNotEmpty())
                md.appendLine("Empréstimos do bot no solo ($set): " + (la.keys + lb.keys).sorted().joinToString("; ") { "$it ${la[it] ?: 0}→${lb[it] ?: 0}" })
            md.appendLine()
            val ta = Acc().also { t -> sj.filter { it.policy == Profile.BOT }.forEach { t.add(it.acc) } }
            val tb = Acc().also { t -> sj.filter { it.policy == Profile.BOT_UTILITY }.forEach { t.add(it.acc) } }
            md.appendLine("Provocar do bot com golpe no parceiro ($set): b7 ${ta.provokeWithPartnerStrike}/${ta.provokePlays}, b8 ${tb.provokeWithPartnerStrike}/${tb.provokePlays}; " +
                "Guarda dada ao parceiro: b7 ${ta.guardToPartner}, b8 ${tb.guardToPartner}.")
            md.appendLine()
        }
        File(out, "jornadas-bot.csv").writeText(csv.toString())
    }

    // ---- nov+bot
    private fun writeNov(js: List<JourneyOut>, seeds: Long, md: StringBuilder, out: File) {
        md.appendLine("## 3. nov+bot (novato no herói humano, bot no outro), jornadas com Provas, $seeds sementes por orientação, 1ª tentativa")
        md.appendLine()
        md.appendLine("Critério (B): derrota piora se o limite inferior do IC95 da diferença pareada (b8 − b7) > 2 pp; derrota b7 < 2% = sem poder de medida (vale Vida perdida e quedas); média de turnos não sobe mais que 0,3; derrota caindo mais de 5 pp = PB-1 (não recalibrar).")
        md.appendLine()
        md.appendLine("| Grupo | Luta | Pares | Derrota b7 | b8 | Δ derrota pp [IC95] | Turnos b7 | b8 | Δ turnos [IC95] | Δ Vida perdida humano [IC95] | Δ Vida perdida bot [IC95] | Δ quedas humano ×100 [IC95] | Δ quedas bot ×100 [IC95] | Derrota | Turnos |")
        md.appendLine("|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|")
        val csv = StringBuilder("group,fight,seed,policy,outcome,turns,hpLossHuman,hpLossBot,fallsHuman,fallsBot\n")
        for (group in js.map { it.group }.distinct()) {
            val a = js.filter { it.group == group && it.policy == Profile.BOT }.associateBy { it.seed }
            val b = js.filter { it.group == group && it.policy == Profile.BOT_UTILITY }.associateBy { it.seed }
            for (j in a.values + b.values) for (r in j.fights.filter { it.attempt == 1 })
                csv.appendLine("$group,${r.key},${j.seed},${pol(j.policy)},${r.outcome},${r.turns},${r.hpLossHuman},${r.hpLossBot},${r.fallsHuman},${r.fallsBot}")
            val keys = (a.values + b.values).flatMap { j -> j.fights.map { it.key } }.distinct().sortedBy { it.substringBefore(':').toInt() * 1000 + it.length }
            for (k in keys) {
                val pairs = a.keys.mapNotNull { s ->
                    val x = a[s]?.fights?.firstOrNull { it.key == k && it.attempt == 1 }; val y = b[s]?.fights?.firstOrNull { it.key == k && it.attempt == 1 }
                    if (x != null && y != null) x to y else null
                }
                val unpaired = (a.values.count { j -> j.fights.any { it.key == k && it.attempt == 1 } } + b.values.count { j -> j.fights.any { it.key == k && it.attempt == 1 } }) - 2 * pairs.size
                if (pairs.isEmpty()) continue
                fun ci(g: (FightRec) -> Double) = pairedCi(DoubleArray(pairs.size) { g(pairs[it].second) - g(pairs[it].first) })
                val dDef = ci { if (it.outcome == "D") 100.0 else 0.0 }
                val dT = ci { it.turns.toDouble() }
                val dHH = ci { it.hpLossHuman.toDouble() }; val dHB = ci { it.hpLossBot.toDouble() }
                val dFH = ci { 100.0 * it.fallsHuman }; val dFB = ci { 100.0 * it.fallsBot }
                val defA = pairs.count { it.first.outcome == "D" }; val defB = pairs.count { it.second.outcome == "D" }
                val defAPct = 100.0 * defA / pairs.size
                val verdictDef = when {
                    defAPct < 2.0 -> "sem poder (b7 < 2%)" + if (dDef.mean < -5.0) "; PB-1" else ""
                    dDef.lo > 2.0 -> "FALHOU"
                    dDef.mean < -5.0 -> "PASSOU; PB-1 (cai > 5 pp)"
                    else -> "PASSOU"
                }
                val verdictT = if (dT.mean > 0.3) "FALHOU" else "PASSOU"
                md.appendLine("| $group | $k | ${pairs.size}${if (unpaired > 0) " (+$unpaired sem par)" else ""} | ${pct(defA, pairs.size)} | ${pct(defB, pairs.size)} | ${dDef.fmt(1)} | " +
                    "${f(pairs.map { it.first.turns }.average())} | ${f(pairs.map { it.second.turns }.average())} | ${dT.fmt(2)} | ${dHH.fmt(1)} | ${dHB.fmt(1)} | ${dFH.fmt(1)} | ${dFB.fmt(1)} | $verdictDef | $verdictT |")
            }
        }
        md.appendLine()
        md.appendLine("### nov+bot por grupo: jornadas, Vida perdida e quedas do humano e do bot (1ª tentativa), Provocar e Guarda do bot")
        md.appendLine()
        md.appendLine("| Grupo | Política | Jornadas concluídas | Lutas jogadas por jornada (com repetições) | Vida perdida humano / bot por luta | Quedas humano / bot por luta | Provocar do bot (com golpe no humano) | Guarda dada ao humano | Violações |")
        md.appendLine("|---|---|---|---|---|---|---|---|---|")
        for (group in js.map { it.group }.distinct()) for (p in POLICIES) {
            val l = js.filter { it.group == group && it.policy == p }
            val fa = l.flatMap { j -> j.fights.filter { it.attempt == 1 } }
            val t = Acc().also { a -> l.forEach { a.add(it.acc) } }
            md.appendLine("| $group | ${pol(p)} | ${l.count { it.completed }}/${l.size} | ${f(l.map { it.attempts }.average())} | " +
                "${f(fa.map { it.hpLossHuman }.average())} / ${f(fa.map { it.hpLossBot }.average())} | ${f(fa.map { it.fallsHuman }.average(), 3)} / ${f(fa.map { it.fallsBot }.average(), 3)} | " +
                "${t.provokePlays} (${t.provokeWithPartnerStrike}) | ${t.guardToPartner} | ${l.sumOf { it.violations.size }} |")
        }
        md.appendLine()
        File(out, "nov-bot-lutas.csv").writeText(csv.toString())
    }
}

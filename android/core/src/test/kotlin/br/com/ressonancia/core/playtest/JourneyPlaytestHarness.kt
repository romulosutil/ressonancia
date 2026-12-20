package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import java.util.Random
import java.util.concurrent.Callable
import java.util.concurrent.Executors

/**
 * Jornada 0.3.0 (ruleset 5.0-J.1) — harness de simulação. Roda jornadas completas com substitutos heurísticos de jogadores
 * ([Profile]: BOT = BotPlanner de produção, NOVATO, COOP...), escolhas de rota/bênção/empréstimo/deck sorteadas com seed.
 * NUNCA equivale a teste com humanos. Mede por luta (turnos, Vida perdida, derrotas) e por ato, para a calibração dos números
 * de [JourneyBalance].
 *
 * Linha de comando (task Gradle `journeyPlaytest`):
 *   ./gradlew --offline :core:journeyPlaytest -PjourneyOut=build/reports/journey -PjourneySeeds=100 -PjourneySeedStart=1 \
 *       -PjourneyPairs=bot+bot,nov+nov -PjourneyModes=solo,duo -PjourneyDecks=default,random -PjourneyOwned=base,all
 * Também roda via [JourneyPlaytestHarnessTest] com PT_JOURNEY=1. Saída: combats.csv, journeys.csv e summary.md em <saída>.
 */
object JourneyPlaytestHarness {
    const val MAX_ATTEMPTS = 6
    const val STEP_CAP = 400

    enum class DeckPolicy { DEFAULT, RANDOM }
    enum class OwnedPolicy { BASE, ALL }

    data class Scenario(
        val pair: Pair<Profile, Profile>,
        val mode: GameMode,
        val decks: DeckPolicy = DeckPolicy.DEFAULT,
        val owned: OwnedPolicy = OwnedPolicy.BASE,
        /**
         * Sonda de bênçãos (calibração): se não for nulo, ao chegar na tela de deck do último ato as bênçãos da jornada são trocadas
         * por este conjunto (vazio = "nenhuma"), com a Vida máx. de Vigor do Elo ajustada. Tudo antes do chefe é idêntico ao da jornada
         * sem sonda (mesma seed, mesmo sorteio), então a diferença entre dois conjuntos é o efeito isolado das bênçãos na luta de Kael.
         */
        val kaelPerks: Set<JourneyPerkId>? = null,
        /**
         * Decks fixos (0.6.0): se não for nulo, em toda tela de deck os dois decks e a Ponte da dupla são escolhidos por
         * [JourneyDirector.selectDeck]/[JourneyDirector.selectBridge], pelo caminho do app. Fica FORA do rótulo: os dois braços da
         * paridade de sidegrade (carta-base e alternativa) têm o mesmo rótulo e, portanto, o mesmo sorteio.
         */
        val deckOverride: DeckSelection? = null,
        /** Coleção desbloqueada (0.6.0): substitui a de [owned] quando não for nula. Fora do rótulo, como [deckOverride]. */
        val ownedOverride: Map<HeroId, Set<CardAbilityId>>? = null,
        /** Sufixo do rótulo (vazio = rótulo de antes, sem mudança): distingue cenários novos nos goldens (ex.: "j2deck"). */
        val tag: String = "",
        /**
         * 0.6.0 Etapa 8, Passo 2 (opcional; nulo = como antes): o rótulo que semeia os sorteios no lugar de [baseLabel]. Fica FORA do rótulo:
         * os braços bridge-7 e bridge-8 da medição usam o mesmo, para as sementes serem pareadas (o rótulo leva o código do perfil).
         */
        val seedLabel: String? = null,
        /**
         * 0.6.0 Etapa 8, Passo 2 (opcional; nulo = como antes): no solo, o herói humano fixo (o sorteio dele ainda é consumido, então o
         * resto da jornada sorteia igual). Serve para pôr o novato no herói humano e o bot no outro (`nov+bot`).
         */
        val forcedHumanHero: HeroId? = null
    ) {
        /** O rótulo que semeia os sorteios: [seedLabel] ou, por padrão, [baseLabel] (jornadas de antes, sem mudança). */
        val rngLabel get() = seedLabel ?: baseLabel
        /** Rótulo-base (sem a sonda): é ele que semeia o sorteio, para os braços da sonda serem pareados. */
        val baseLabel get() = "${pair.first.code}+${pair.second.code}/${if (mode == GameMode.SOLO_BOT) "solo" else "duo"}/${decks.name.lowercase()}/${owned.name.lowercase()}" +
            (if (tag.isEmpty()) "" else "/$tag")
        val label get() = baseLabel + (kaelPerks?.let { "/kael=" + (it.joinToString("+") { p -> p.code }.ifEmpty { "nenhuma" }) } ?: "")
    }

    data class CombatLog(
        val scenario: String, val seed: Long, val act: Int, val combatKey: String, val attempt: Int, val outcome: String,
        val turns: Int, val hpLossRhen: Int, val hpLossIlsa: Int, val rhenEnd: Int, val ilsaEnd: Int,
        val perks: String, val deckRhen: String, val deckIlsa: String,
        /** Vida máx. dos heróis na luta (para a "Vida perdida %" da calibração). */
        val maxRhen: Int = 0, val maxIlsa: Int = 0,
        /** Cartas jogadas na luta (ActionExecuted PLAY por abilityId.code). Fora de [csv] e do digest. */
        val played: Map<String, Int> = emptyMap(),
        /** SHA-256 de todos os eventos de domínio da luta (em ordem). Fora de [csv] e do digest da jornada. */
        val eventsSha: String = "",
        /** PerkTriggered da luta por perkId.code. Fora de [csv] e do digest. */
        val perkEvents: Map<String, Int> = emptyMap(),
        /** 0.6.0 (fora de [csv] e do digest): turno do 1º Supremo usado na luta (o mais cedo entre os dois heróis), ou null. */
        val firstUltimateUsedTurn: Int? = null,
        /** 0.6.0 (fora de [csv] e do digest): a Ressonância disparou na luta, e o dano total dela. */
        val resonance: Boolean = false,
        val resonanceDamage: Int = 0,
        /** 0.6.0 (fora de [csv] e do digest): Vida de cada herói no início da luta (Vida na chegada). */
        val startRhen: Int = 0,
        val startIlsa: Int = 0
    ) {
        fun csv() = listOf(scenario, seed, act, combatKey, attempt, outcome, turns, hpLossRhen, hpLossIlsa, rhenEnd, ilsaEnd, perks, deckRhen, deckIlsa, maxRhen, maxIlsa).joinToString(",")
        companion object { const val HEADER = "scenario,seed,act,combat,attempt,outcome,turns,hpLossRhen,hpLossIlsa,rhenEnd,ilsaEnd,perks,deckRhen,deckIlsa,maxRhen,maxIlsa" }
    }

    data class JourneyResult(
        val scenario: Scenario, val seed: Long, val completed: Boolean, val combats: List<CombatLog>, val violations: List<String>,
        val digest: String, val finalAdventure: AdventureState, val totalAttempts: Int
    ) {
        fun csv() = listOf(scenario.label, seed, completed, totalAttempts, combats.sumOf { it.turns }, violations.size,
            finalAdventure.journey?.perks?.joinToString("|") { it.code } ?: "", finalAdventure.journey?.choices?.joinToString("|") { it.optionId } ?: "", digest.take(16)).joinToString(",")
        companion object { const val HEADER = "scenario,seed,completed,attempts,turns,violations,perks,choices,digest" }
    }

    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    /** Plays one journey from start to end (or until the safety caps). Pure function of its arguments. */
    fun runJourney(
        seed: Long,
        scenario: Scenario,
        definition: JourneyDefinition = JourneyCatalogue.world1,
        maxAttemptsPerFight: Int = MAX_ATTEMPTS,
        /** Saves and reloads the adventure (JSON) before every step, like the app does on resume: the run must not notice. */
        roundTrip: Boolean = false,
        hook: ((AdventureState) -> Unit)? = null,
        /** 0.5.0: play the offline journey (Provas on; the hint solver plays them). */
        provas: Boolean = false,
        config: RulesetConfig = RulesetCatalogue.rulesetJ1,
        /**
         * 0.6.0 (opcional): transforma o RulesetConfig de cada luta (o derivado do ato) antes de jogá-la. Só para simulações à parte
         * (ex.: um ajuste de número proposto, sem gravá-lo no catálogo); nulo = a luta usa o config do save, como sempre.
         */
        fightConfig: ((RulesetConfig) -> RulesetConfig)? = null,
        /** 0.6.0 (opcional, só leitura): observador por turno de cada luta (ato, chave da luta, tentativa, estado antes, eventos). */
        onTurn: ((act: Int, combatKey: String, attempt: Int, before: CombatState, events: List<CombatDomainEvent>) -> Unit)? = null,
        /** 0.6.0 (Etapa 4): a Crônica do perfil, congelada no início da jornada (os ecos a leem); vazia = como antes. */
        chronicle: br.com.ressonancia.core.chronicle.Chronicle = br.com.ressonancia.core.chronicle.Chronicle(),
        /**
         * 5.0-J.5 (opcional): troca o estado inicial e o config de cada tentativa, depois de [fightConfig]. É preciso o estado porque a Vida dos
         * inimigos e o anúncio do turno 1 já saem prontos da montagem da luta ([LevelTuning]).
         */
        fightSetup: ((CombatState, RulesetConfig) -> Pair<CombatState, RulesetConfig>)? = null
    ): JourneyResult {
        val rnd = Random(seed * 1_000_003L + scenario.rngLabel.hashCode())
        val owned: Map<HeroId, Set<CardAbilityId>>? = scenario.ownedOverride ?:
            if (scenario.owned == OwnedPolicy.ALL) HeroId.entries.associateWith { h ->
                CollectionCatalogue.ownedAbilities(h).filter { it in config.collectibleAbilities || it in CollectionCatalogue.baseAbilities(h) }.toSet()
            } else null
        val human = (if (rnd.nextBoolean()) HeroId.RHEN else HeroId.ILSA).let { drawn -> scenario.forcedHumanHero ?: drawn }
        var adv = AdventureEngine.createNewJourney("jr_$seed", "js_$seed", seed, scenario.mode, human, definition, config, owned, provasEnabled = provas, chronicle = chronicle)
        val violations = mutableListOf<String>()
        val logs = mutableListOf<CombatLog>()
        var cmd = 0
        var attemptsTotal = 0
        fun v(msg: String) { violations += "seed=$seed ${scenario.label} act=${adv.journey?.actIndex} phase=${adv.journey?.phase}: $msg" }
        fun id(kind: String) = "${kind}_${cmd++}"
        // 0.6.0 Etapa 8 (B8.9): a política do empréstimo pós-luta do bot no solo é a do perfil do herói do bot (bridge-7 para os de antes).
        val botHero = human.partner()
        val loanPolicy = (if (botHero == HeroId.RHEN) scenario.pair.first else scenario.pair.second).botPolicy
            ?: br.com.ressonancia.core.bot.BotPolicyId.BRIDGE_7

        fun vote(optionId: String) {
            val scene = AdventureEngine.currentValidatedScene(adv)
            if (scenario.mode == GameMode.SOLO_BOT) {
                adv = AdventureEngine.commitChoice(adv, optionId, id("c"))
            } else if (scene.options.size == 1) {
                adv = AdventureEngine.submitDuoSceneVote(adv, adv.duoVoteState.currentVoter, optionId, id("v"))
            } else {
                val first = adv.duoVoteState.currentVoter
                adv = AdventureEngine.submitDuoSceneVote(adv, first, optionId, id("v"))
                if (!adv.duoVoteState.awaitingPassDeviceForVote) v("1º voto não pediu a troca de aparelho")
                adv = AdventureEngine.unlockDuoVotePassScreen(adv)
                // 1 in 3 the second player disagrees: the narrative leader breaks the tie (and the harness checks the leader rule).
                val others = scene.options.map { it.optionId }.filter { it != optionId }
                val second = if (others.isNotEmpty() && rnd.nextInt(3) == 0) others[rnd.nextInt(others.size)] else optionId
                val leaderBefore = adv.narrativeLeader
                adv = AdventureEngine.submitDuoSceneVote(adv, first.partner(), second, id("v"))
                if (adv.narrativeLeader == leaderBefore) v("o líder narrativo não alternou depois de uma escolha de várias opções")
            }
        }

        var steps = 0
        while (adv.journey!!.phase != JourneyPhase.FINISHED) {
            if (++steps > STEP_CAP) { v("passos demais sem terminar"); break }
            if (roundTrip) adv = json.decodeFromString(AdventureState.serializer(), json.encodeToString(AdventureState.serializer(), adv))
            checkInvariants(adv, ::v)
            hook?.invoke(adv)
            val j = adv.journey!!
            when (j.phase) {
                JourneyPhase.SCENE, JourneyPhase.LOAN_PICK, JourneyPhase.PERK_PICK, JourneyPhase.MERCHANT -> {
                    val scene = AdventureEngine.currentValidatedScene(adv)
                    if (scene.options.isEmpty()) { v("cena sem opções"); break }
                    val before = adv
                    vote(scene.options[rnd.nextInt(scene.options.size)].optionId)
                    if (adv == before) { v("voto sem progresso"); break }
                }
                JourneyPhase.DECK -> {
                    if (scenario.decks == DeckPolicy.RANDOM) for (h in HeroId.entries) {
                        val avail = JourneyDirector.availableAbilities(adv, h)
                        val pick = avail.shuffled(rnd).take(3)
                        val next = JourneyDirector.selectDeck(adv, h, pick, id("deck"))
                        if (next == adv) v("deck válido recusado: $h $pick ${JourneyDirector.validateDeck(adv, h, pick)}") else adv = next
                    }
                    scenario.deckOverride?.let { sel ->
                        for (h in HeroId.entries) {
                            val chosen = sel.forHero(h, config)
                            val next = JourneyDirector.selectDeck(adv, h, chosen, id("deck"))
                            if (next == adv) v("deck fixo recusado: $h $chosen ${JourneyDirector.validateDeck(adv, h, chosen)}") else adv = next
                        }
                        val next = JourneyDirector.selectBridge(adv, sel.bridgeAbility, id("ponte"))
                        if (next == adv) v("Ponte fixa recusada: ${sel.bridgeAbility} ${JourneyDirector.validateBridge(adv, sel.bridgeAbility)}") else adv = next
                    }
                    // Luz-fátua is once per journey (0.5.0): its arm holds the relic from act 2 on (as if won in the swamp), so the
                    // Kael number includes the journeys that already spent it before the gate.
                    if (scenario.kaelPerks?.contains(JourneyPerkId.LUZ_FATUA) == true && j.actIndex in 1 until definition.acts.lastIndex && JourneyPerkId.LUZ_FATUA !in adv.journey!!.perks)
                        adv = adv.copy(journey = adv.journey!!.copy(perks = adv.journey!!.perks + JourneyPerkId.LUZ_FATUA))
                    if (scenario.kaelPerks != null && j.actIndex == definition.acts.lastIndex && adv.journey!!.perks != scenario.kaelPerks.toList()) adv = withKaelPerks(adv, scenario.kaelPerks)
                    val before = adv
                    vote(JourneyDirector.OPT_DECK_CONFIRM)
                    if (adv == before || adv.activeCombat == null) { v("deck não iniciou a luta"); break }
                }
                JourneyPhase.COMBAT -> {
                    var attempt = 0
                    val fightKey = JourneyDirector.currentCombat(adv)!!.combatKey
                    val actNo = j.actIndex + 1
                    while (true) {
                        attempt++; attemptsTotal++
                        val cfg0 = RulesetCatalogue.configFor(adv.activeCombat!!)
                        val cfg1 = fightConfig?.invoke(cfg0) ?: cfg0
                        val (start, cfg) = fightSetup?.invoke(adv.activeCombat!!, cfg1) ?: (adv.activeCombat!! to cfg1)
                        val att = attempt
                        val observer: ((CombatState, List<CombatDomainEvent>) -> Unit)? = onTurn?.let { o -> { b, e -> o(actNo, fightKey, att, b, e) } }
                        val f = CoopPlaytestHarness.fight(start, scenario.pair, cfg, Random(seed * 31L + actNo * 7919L + attempt * 104729L + scenario.rngLabel.hashCode()), onTurn = observer)
                        val firstU = listOfNotNull(f.state.rhen.firstUltimateUsedTurn, f.state.ilsa.firstUltimateUsedTurn).minOrNull()
                        val outcome = when (f.state.phase) { CombatPhase.VICTORY -> "V"; CombatPhase.DEFEAT -> "D"; else -> "T" }
                        val jj = adv.journey!!
                        logs += CombatLog(scenario.label, seed, actNo, fightKey, attempt, outcome, f.turns, f.m.hpLoss[0], f.m.hpLoss[1], f.state.rhen.hp, f.state.ilsa.hp,
                            jj.perks.joinToString("|") { it.code }, jj.decks[HeroId.RHEN].orEmpty().joinToString("|") { it.code }, jj.decks[HeroId.ILSA].orEmpty().joinToString("|") { it.code }, f.state.rhen.maxHp, f.state.ilsa.maxHp,
                            f.m.playedByAbility.toMap(), f.m.eventsShaHex(), f.m.perkTriggered.toMap(),
                            firstU, f.state.resonanceTriggeredThisCombat, f.m.resDmg, start.rhen.hp, start.ilsa.hp)
                        checkCombatEnd(f.state, adv, ::v)
                        adv = adv.copy(activeCombat = f.state)
                        if (f.state.phase == CombatPhase.VICTORY) {
                            val cid = id("win")
                            adv = AdventureEngine.confirmCombatVictoryAndAdvance(adv, cid, botPolicy = loanPolicy)
                            val again = AdventureEngine.confirmCombatVictoryAndAdvance(adv, cid, botPolicy = loanPolicy)
                            if (again != adv) v("confirmar a vitória duas vezes mudou o estado")
                            break
                        }
                        if (f.state.phase == CombatPhase.PLANNING) v("luta parou no limite de turnos (${f.turns})")
                        if (attempt >= maxAttemptsPerFight) { v("derrotas demais em $fightKey"); break }
                        val rid = id("retry")
                        adv = AdventureEngine.retryCurrentCombatWithFullHp(adv, rid)
                        if (AdventureEngine.retryCurrentCombatWithFullHp(adv, rid) != adv) v("repetir duas vezes mudou o estado")
                        if (adv.activeCombat == null || adv.activeCombat!!.phase != CombatPhase.PLANNING) { v("repetir não gerou luta nova"); break }
                    }
                    if (adv.journey!!.phase == JourneyPhase.COMBAT) break // gave up
                }
                JourneyPhase.POST_FIGHT_LOAN_PICK -> {
                    // B5.9 (Voltéria): the player of the hero of the turn picks one of its cards (the bot's hero already picked in solo).
                    val offer = JourneyDirector.postFightLoanOffer(adv)
                    if (offer == null || offer.candidates.isEmpty()) { v("prêmio da luta sem oferta"); break }
                    if (scenario.mode == GameMode.SOLO_BOT && offer.hero != adv.humanHero) v("prêmio da luta esperando o herói do bot")
                    val before = adv
                    adv = JourneyDirector.commitPostFightLoan(adv, offer.hero, offer.candidates[rnd.nextInt(offer.candidates.size)], id("pfl"), botPolicy = loanPolicy)
                    if (adv == before) { v("prêmio da luta sem progresso"); break }
                }
                JourneyPhase.PUZZLE -> {
                    // Provas (0.5.0, offline journeys): the partner hint plays the Prova; it must always reach an outcome.
                    var guard = 0
                    while (adv.journey!!.phase == JourneyPhase.PUZZLE && guard++ < 40) {
                        val hint = JourneyDirector.currentPuzzle(adv, adv.humanHero.partner())?.hint
                        adv = when (hint?.action) {
                            br.com.ressonancia.core.puzzle.PuzzleHintAction.MOVE -> JourneyDirector.puzzleMove(adv, hint.move!!, id("pz"))
                            br.com.ressonancia.core.puzzle.PuzzleHintAction.FINISH -> JourneyDirector.puzzleFinish(adv, giveUp = false, commandId = id("pzf"))
                            else -> JourneyDirector.puzzleFinish(adv, giveUp = true, commandId = id("pzf"))
                        }
                    }
                    if (adv.journey!!.phase == JourneyPhase.PUZZLE) { v("prova sem desfecho"); break }
                }
                JourneyPhase.FINISHED -> Unit
            }
        }
        val completed = adv.journey!!.phase == JourneyPhase.FINISHED
        if (completed) checkFinished(adv, definition, logs, scenario.kaelPerks == null, ::v)
        val digestInput = json.encodeToString(AdventureState.serializer(), digestProjection(adv)) + logs.joinToString("\n") { it.csv() }
        val digest = MessageDigest.getInstance("SHA-256").digest(digestInput.toByteArray()).joinToString("") { "%02x".format(it) }
        return JourneyResult(scenario, seed, completed, logs, violations, digest, adv, attemptsTotal)
    }

    /**
     * Etapa 7 (B7.9): o estado sobre o qual o digest da jornada é calculado: o próprio estado com `journey.narratorDecisions` vazio, e mais
     * nada mudado. Motivo: o registro das decisões do Narrador é gravado em toda jornada e, sem a projeção, mudaria os 5 goldens de jornada
     * só por existir. Com ela, os arquivos de antes continuam provando, byte a byte, que Vida, cartas, lutas, recompensas, ecos e chaves não
     * mudaram (quem consome o registro deixa marca fora dele: layout em provaResults, bênçãos em perks, variante e semente nas lutas do CSV).
     * O registro tem golden próprio (narrator-decisions-5.0-seeds-1-50.txt) e a prova de consumo no mesmo teste (NarratorDecisionsGoldenTest).
     */
    fun digestProjection(adv: AdventureState): AdventureState =
        adv.journey?.let { adv.copy(journey = it.copy(narratorDecisions = emptyList())) } ?: adv

    /** Troca as bênçãos da jornada por [perks] (sonda de calibração), ajustando a Vida máx. de Vigor do Elo e mantendo a Vida atual. */
    private fun withKaelPerks(adv: AdventureState, perks: Set<JourneyPerkId>): AdventureState {
        val j = adv.journey!!
        val had = if (JourneyPerkId.VIDA_MAXIMA in j.perks) JourneyBalance.PERK_MAX_HP else 0
        val has = if (JourneyPerkId.VIDA_MAXIMA in perks) JourneyBalance.PERK_MAX_HP else 0
        val d = has - had
        return adv.copy(
            rhenMaxHp = adv.rhenMaxHp + d, ilsaMaxHp = adv.ilsaMaxHp + d,
            rhenHp = (adv.rhenHp + maxOf(0, d)).coerceAtMost(adv.rhenMaxHp + d), ilsaHp = (adv.ilsaHp + maxOf(0, d)).coerceAtMost(adv.ilsaMaxHp + d),
            journey = j.copy(perks = perks.toList())
        )
    }

    // ---------------------------------------------------------------- invariants

    private fun checkInvariants(adv: AdventureState, v: (String) -> Unit) {
        val j = adv.journey ?: return v("sem JourneyState")
        val def = JourneyCatalogue.definition(j.definitionId)
        if (j.actIndex !in def.acts.indices) v("actIndex fora da jornada: ${j.actIndex}")
        if (adv.rhenHp !in 0..adv.rhenMaxHp || adv.ilsaHp !in 0..adv.ilsaMaxHp) v("Vida fora de 0..máx: ${adv.rhenHp}/${adv.rhenMaxHp} ${adv.ilsaHp}/${adv.ilsaMaxHp}")
        val vidaPerks = if (JourneyPerkId.VIDA_MAXIMA in j.perks) JourneyBalance.PERK_MAX_HP else 0
        val levelsGained = if (j.phase == JourneyPhase.PERK_PICK) j.actIndex + 1 else j.actIndex
        val expectRhenMax = 80 + levelsGained * JourneyBalance.RHEN_HP_PER_LEVEL + vidaPerks
        val expectIlsaMax = 60 + levelsGained * JourneyBalance.ILSA_HP_PER_LEVEL + vidaPerks
        if (adv.rhenMaxHp != expectRhenMax || adv.ilsaMaxHp != expectIlsaMax) v("Vida máx. ${adv.rhenMaxHp}/${adv.ilsaMaxHp} ≠ esperada $expectRhenMax/$expectIlsaMax")
        if ((adv.activeCombat != null) != (j.phase == JourneyPhase.COMBAT)) v("activeCombat incoerente com a fase")
        val expectedNode = when (j.phase) { JourneyPhase.COMBAT -> AdventureNodeId.JOURNEY_COMBAT; JourneyPhase.FINISHED -> AdventureNodeId.JOURNEY_END; else -> AdventureNodeId.JOURNEY_SCENE }
        if (adv.currentNode != expectedNode) v("nó ${adv.currentNode} ≠ $expectedNode")
        if (j.perks.distinct().size != j.perks.size) v("bênção repetida")
        if (j.rewardEvents.map { it.victoryId }.distinct().size != j.rewardEvents.size) v("evento de recompensa duplicado")
        if (j.phase == JourneyPhase.PERK_PICK && j.pendingPerkOffer.size != JourneyBalance.PERK_OFFER_SIZE) v("oferta de bênçãos ≠ 3")
        if ((j.phase == JourneyPhase.POST_FIGHT_LOAN_PICK) != j.pendingPostFightLoans.isNotEmpty()) v("prêmio da luta pendente fora do passo (ou passo sem oferta)")
        for (h in HeroId.entries) {
            val loaned = j.loanedFor(h)
            if (loaned.any { CollectionCatalogue.ownerOf(it) != h }) v("empréstimo no herói errado")
        }
        adv.activeCombat?.let { c ->
            val mods = c.modifiers ?: return v("combate da jornada sem modifiers")
            if (mods.level != j.actIndex + 1) v("nível do combate ${mods.level} ≠ ato ${j.actIndex + 1}")
            if (c.rhen.maxHp != adv.rhenMaxHp || c.ilsa.maxHp != adv.ilsaMaxHp) v("Vida máx. do combate ≠ da aventura")
        }
    }

    private fun checkCombatEnd(state: CombatState, adv: AdventureState, v: (String) -> Unit) {
        // Physical cards: every id exists exactly once, the prefix names the original owner (Ponte keeps it while crossing), 24 in total.
        val ids = mutableListOf<PhysicalCard>()
        for (h in HeroId.entries) {
            val hs = state.hero(h)
            ids += hs.hand.flatMap { it.members } + hs.drawPile + hs.discardPile + hs.exilePile.map { it.physicalCard }
        }
        if (ids.size != 24 || ids.map { it.id }.distinct().size != 24) v("cartas físicas ≠ 24 únicas (${ids.size})")
        for (c in ids) if (!c.id.startsWith(c.owner.name.lowercase() + "_")) v("id ${c.id} não começa com o dono ${c.owner}")
        // Ponte da dupla (D): every Ponte card of the fight (by type) carries one and the same id.
        val bridgeIds = ids.filter { it.cardType == CardType.BRIDGE }.map { it.abilityId }.distinct()
        if (bridgeIds.size != 1) v("Pontes diferentes no mesmo combate: $bridgeIds")
        for (h in HeroId.entries) {
            val abilities = ids.filter { it.owner == h && it.cardType != CardType.BRIDGE }.map { it.abilityId }.toSet()
            val deck = adv.journey!!.decks[h].orEmpty().toSet()
            if (abilities != deck) v("habilidades do combate de $h $abilities ≠ deck $deck")
            if (ids.count { it.owner == h && it.cardType == CardType.BRIDGE } != 3) v("$h não tem 3 Pontes")
        }
    }

    private fun checkFinished(adv: AdventureState, def: JourneyDefinition, logs: List<CombatLog>, perksFree: Boolean, v: (String) -> Unit) {
        val j = adv.journey!!
        val wins = logs.filter { it.outcome == "V" }
        val events = j.rewardEvents.map { it.victoryId }
        if (j.rewardEvents.none { it.kind == br.com.ressonancia.core.content.VictoryRewardKind.JOURNEY_COMPLETE }) v("sem recompensa de jornada concluída")
        val combatRewards = j.rewardEvents.count { it.kind in setOf(br.com.ressonancia.core.content.VictoryRewardKind.COMMON, br.com.ressonancia.core.content.VictoryRewardKind.ELITE, br.com.ressonancia.core.content.VictoryRewardKind.BOSS) }
        if (combatRewards != wins.size) v("recompensas de luta $combatRewards ≠ vitórias ${wins.size}")
        if (events.distinct().size != events.size) v("ids de vitória repetidos")
        if (perksFree && j.perks.count { it.offered } != def.acts.size - 1) v("bênçãos ${j.perks.size} ≠ ${def.acts.size - 1}")
        if (adv.rhenMaxHp < 80 + (def.acts.size - 1) * JourneyBalance.RHEN_HP_PER_LEVEL) v("Vida máx. final baixa")
    }

    // ---------------------------------------------------------------- reporting

    private fun q(xs: List<Int>, p: Double): String = if (xs.isEmpty()) "—" else xs.sorted()[((xs.size - 1) * p).toInt()].toString()
    private fun pct(n: Int, d: Int) = if (d == 0) "—" else String.format(Locale.ROOT, "%.1f%%", 100.0 * n / d)
    private fun f1(x: Double) = String.format(Locale.ROOT, "%.1f", x)

    /** Per scenario × combat (act and key): count, turns (median p10-p90), 1st-attempt defeat %, Vida perdida média (R/I), whole-journey completion. */
    fun renderSummary(results: List<JourneyResult>): String {
        val sb = StringBuilder("# Jornada 0.3.0 — resumo da simulação\n\n")
        sb.appendLine("Números em uso (conferência): ${JourneyBalance.enemyScales.joinToString(" ") { it.toString().substringAfter("(").removeSuffix(")") }} · ${JourneyBalance.kaelLevel5}")
        sb.appendLine()
        sb.appendLine("Jornadas: ${results.size} · concluídas ${pct(results.count { it.completed }, results.size)} · violações ${results.sumOf { it.violations.size }}")
        sb.appendLine()
        sb.appendLine("| cenário | ato | luta | N (1ª tentativa) | turnos mediana (p10–p90) | derrota na 1ª | Vida perdida R/I (média) | jornadas c/ ≥1 derrota na luta |")
        sb.appendLine("|---|---|---|---|---|---|---|---|")
        for ((label, rs) in results.groupBy { it.scenario.label }) {
            val logs = rs.flatMap { it.combats }
            for ((key, group) in logs.groupBy { it.act to it.combatKey }.toSortedMap(compareBy({ it.first }, { it.second }))) {
                val first = group.filter { it.attempt == 1 }
                val turns = first.map { it.turns }
                val lost = group.groupBy { it.seed }.count { (_, l) -> l.any { it.outcome != "V" } }
                sb.appendLine("| $label | ${key.first} | ${key.second} | ${first.size} | ${q(turns, .5)} (${q(turns, .1)}–${q(turns, .9)}) | ${pct(first.count { it.outcome != "V" }, first.size)} | " +
                    "${f1(first.map { it.hpLossRhen }.average())}/${f1(first.map { it.hpLossIlsa }.average())} | ${pct(lost, group.map { it.seed }.distinct().size)} |")
            }
        }
        return sb.toString()
    }

    /** Linha de comando: <saída> <seeds> <seedInicial> <pares> <modos> <decks> <coleção> [threads] [ruído|default] [sonda de bênçãos: off|all|códigos]. */
    @JvmStatic
    fun main(args: Array<String>) {
        val out = File(args[0]).apply { mkdirs() }
        val seeds = args[1].toInt(); val start = args[2].toLong()
        val pairs = args[3].split(',').map { p -> p.split('+').let { Profile.of(it[0]) to Profile.of(it[1]) } }
        val modes = args[4].split(',').map { if (it == "duo") GameMode.LOCAL_DUO else GameMode.SOLO_BOT }
        val decks = args[5].split(',').map { DeckPolicy.valueOf(it.uppercase()) }
        val owned = args[6].split(',').map { OwnedPolicy.valueOf(it.uppercase()) }
        val threads = args.getOrNull(7)?.toInt() ?: Runtime.getRuntime().availableProcessors()
        // Ruído dos perfis (fração de ações aleatórias): "default" mantém o de cada perfil (5%); ex.: 0.2 = 20% (régua dos T3V*).
        args.getOrNull(8)?.takeIf { it != "default" && it.isNotBlank() }?.let { Profile.noiseOverride = it.toDouble() }
        // Sonda de bênçãos (opcional, arg 9): "all" = nenhuma + cada bênção sozinha; ou lista de códigos separados por vírgula ("nenhuma" para o conjunto vazio).
        val probe: List<Set<JourneyPerkId>?> = when (val a = args.getOrNull(9)) {
            null, "", "off" -> listOf(null)
            "all" -> listOf<Set<JourneyPerkId>?>(emptySet()) + JourneyPerkId.entries.map { setOf(it) }
            else -> a.split(',').map { c -> if (c == "nenhuma") emptySet() else setOf(JourneyPerkId.entries.first { it.code == c }) }
        }
        val scenarios = pairs.flatMap { p -> modes.flatMap { m -> decks.flatMap { d -> owned.flatMap { o -> probe.map { k -> Scenario(p, m, d, o, kaelPerks = k) } } } } }
        val results = run(scenarios, seeds, start, threads)
        File(out, "combats.csv").writeText(CombatLog.HEADER + "\n" + results.flatMap { it.combats }.joinToString("\n") { it.csv() } + "\n")
        File(out, "journeys.csv").writeText(JourneyResult.HEADER + "\n" + results.joinToString("\n") { it.csv() } + "\n")
        val summary = renderSummary(results)
        File(out, "summary.md").writeText(summary)
        println(summary)
        results.flatMap { it.violations }.take(10).forEach { println("VIOLAÇÃO: $it") }
    }

    fun run(
        scenarios: List<Scenario>, seeds: Int, seedStart: Long, threads: Int,
        /** Journeys with Provas (the app's offline path: Provas on, PerkTriggered announced). Default off = the 0.3.0 runs, unchanged. */
        provas: Boolean = false,
        config: RulesetConfig = RulesetCatalogue.rulesetJ1,
        /** 0.6.0 (Etapa 4): a jornada jogada (o primeiro mundo por padrão, como antes). */
        definition: JourneyDefinition = JourneyCatalogue.world1,
        /** 0.6.0 (Etapa 4): a Crônica congelada de cada cenário (vazia por padrão, como antes). */
        chronicleOf: (Scenario) -> br.com.ressonancia.core.chronicle.Chronicle = { br.com.ressonancia.core.chronicle.Chronicle() },
        /** 0.6.0 Etapa 8 (opcional, só leitura): observador de cada turno (estado antes, eventos), chamado de várias threads. */
        onTurn: ((before: CombatState, events: List<CombatDomainEvent>) -> Unit)? = null
    ): List<JourneyResult> {
        val pool = Executors.newFixedThreadPool(maxOf(1, threads))
        try {
            val jobs = scenarios.flatMap { sc ->
                (seedStart until seedStart + seeds).map { s ->
                    pool.submit(Callable {
                        runJourney(s, sc, definition = definition, provas = provas, config = config, chronicle = chronicleOf(sc),
                            onTurn = onTurn?.let { o -> { _, _, _, before, events -> o(before, events) } })
                    })
                }
            }
            return jobs.map { it.get() }
        } finally { pool.shutdown() }
    }
}

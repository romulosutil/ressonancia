package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import java.io.File

/**
 * 0.6.0 Etapa 8: estados montados à mão para os testes do `bridge-8-utilidade` (ruleset J.2, o das técnicas de Voltéria). Mãos sem
 * monte nem descarte, nenhum inimigo com Resistência, intenções anunciadas escritas à mão.
 */
internal class UtilityScene(val config: RulesetConfig = RulesetCatalogue.localJourneyRuleset) {
    private var nextId = 0

    fun stack(owner: HeroId, ability: CardAbilityId, rank: CardRank, cardConfig: RulesetConfig = config): HandStack {
        val type = RulesetCatalogue.cardDefinition(ability, cardConfig).cardType
        return HandStack(ability, type, rank, listOf(PhysicalCard("${owner.name.lowercase()}_u${nextId++}", owner, ability, type)))
    }

    /** A single-target hit of [damage] on [target] (not special). */
    fun hit(target: HeroId, damage: Int, id: String = "scn_golpe"): EnemyIntention = EnemyIntention(
        intentionId = id, titlePt = "Golpe", targetRule = IntentionTargetRule.HIGHEST_HP,
        damageComponents = listOf(AnnouncedDamageComponent(target, damage))
    )

    /** An intention with no damage (a Guarda of 0): nobody is hit. */
    fun idle(): EnemyIntention = EnemyIntention(intentionId = "scn_espera", titlePt = "Espera")

    data class Foe(val kind: EnemyKind, val hp: Int, val intention: EnemyIntention, val maxHp: Int = hp, val charge: Int = 0, val guard: Int = 0)

    fun state(
        rhenHand: List<HandStack>,
        ilsaHand: List<HandStack>,
        foes: List<Foe>,
        initiative: HeroId = HeroId.ILSA,
        rhenHp: Int? = null,
        ilsaHp: Int? = null,
        syncTracking: Boolean = false
    ): CombatState {
        val s = GameEngine.setupCombat("u_scn", "a1", 11L, foes.map { it.kind }, config = config)
        return s.copy(
            initiative = initiative,
            rhen = s.rhen.copy(hand = rhenHand, drawPile = emptyList(), discardPile = emptyList(), hp = rhenHp ?: s.rhen.maxHp),
            ilsa = s.ilsa.copy(hand = ilsaHand, drawPile = emptyList(), discardPile = emptyList(), hp = ilsaHp ?: s.ilsa.maxHp),
            enemies = s.enemies.mapIndexed { i, e ->
                val f = foes[i]
                e.copy(hp = f.hp, maxHp = f.maxHp, guard = f.guard, charge = f.charge, currentIntention = f.intention, resistanceUntilEndOfTurn = 0)
            },
            syncTracking = syncTracking
        )
    }

    /** The partner's public signals and request, as a confirmed plan of the partner (what the solo human publishes before the bot plans). */
    fun withPartnerPlan(state: CombatState, partner: HeroId, pings: List<PingType> = emptyList(), request: PromotionRequest? = null): CombatState =
        state.updatePlan(partner) { HeroTurnPlan(partner, pings = pings, promotionRequest = request, isConfirmed = true) }

    fun bridge7(state: CombatState, bot: HeroId): HeroTurnPlan = BotPlanner.plan(state, bot, config = RulesetCatalogue.configFor(state))
    fun bridge8(state: CombatState, bot: HeroId): UtilityBotPlanner.Result =
        UtilityBotPlanner.planDetailed(state, bot, config = RulesetCatalogue.configFor(state))
}

internal fun HeroTurnPlan.slotOf(stack: HandStack): Int = paidActions.indexOfFirst { it.verb == ActionVerb.PLAY && it.originPhysicalCardId == stack.primaryPhysicalId }

internal fun HeroTurnPlan.describe(): String = paidActions.joinToString(" | ") { "${it.verb} ${it.originPhysicalCardId ?: ""} ${it.target}" }

/** Source files of a package of the core (main), for the source scans of B8.7 and rule 3. */
internal fun coreMainSources(relativePackageDir: String): List<File> {
    val roots = listOf("src/main/kotlin", "core/src/main/kotlin", "android/core/src/main/kotlin").map { File(it) }
    val root = roots.firstOrNull { it.isDirectory } ?: error("src/main/kotlin do core não encontrado (cwd=${File(".").absolutePath})")
    val dir = File(root, "br/com/ressonancia/core/$relativePackageDir")
    return if (dir.isDirectory) dir.walkTopDown().filter { it.isFile && it.extension == "kt" }.sortedBy { it.path }.toList() else emptyList()
}

/**
 * The decision states of the solo T.2 adventures of `behavior-bot-utility` (both bots on the bridge-8, the golden's scenario), first
 * [seeds] seeds, both routes, campfire "descansar": the public state each bot plans from, turn by turn.
 */
internal fun utilityAdventureStates(seeds: Long, config: br.com.ressonancia.core.content.RulesetConfig = RulesetCatalogue.rulesetT2): List<CombatState> {
    val out = mutableListOf<CombatState>()
    for (seed in 1L..seeds) for (route in listOf("vila", "rastros")) {
        var adv = br.com.ressonancia.core.adventure.AdventureEngine.createNewAdventure("dg", "dg", seed, GameMode.SOLO_BOT, HeroId.ILSA, config)
        adv = br.com.ressonancia.core.adventure.AdventureEngine.commitChoice(adv, "opt_rota_$route", "route", config = config)
        for (fight in listOf("enc", "kael")) {
            var combat = adv.activeCombat!!
            var n = 0
            while (combat.phase == CombatPhase.PLANNING && n < 60) {
                val public = combat.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
                out += public
                combat = GameEngine.resolveTurn(public, UtilityBotPlanner.plan(public, HeroId.RHEN, config = config),
                    UtilityBotPlanner.plan(public, HeroId.ILSA, config = config), "${fight}_${n++}",
                    autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = config).nextState
            }
            if (combat.phase != CombatPhase.VICTORY) break
            adv = br.com.ressonancia.core.adventure.AdventureEngine.confirmCombatVictoryAndAdvance(adv.copy(activeCombat = combat), "win_$fight", config)
            if (fight == "enc") {
                adv = br.com.ressonancia.core.adventure.AdventureEngine.commitChoice(adv, "opt_fogueira_descansar", "camp", config = config)
                adv = br.com.ressonancia.core.adventure.AdventureEngine.commitChoice(adv, "opt_iniciar_kael", "kael", config = config)
            }
        }
    }
    return out
}

/**
 * Decision states of J.2 fights with técnicas de Voltéria in both decks (Sincronia, golpe adiado, Fornalha...), on the encounters of
 * Voltéria, both bots on the bridge-8: [fights] fights, turn by turn.
 */
internal fun volteriaUtilityStates(fights: Int): List<CombatState> {
    val config = RulesetCatalogue.localJourneyRuleset
    val decks = listOf(
        br.com.ressonancia.core.content.DeckSelection.default()
            .with(HeroId.RHEN, listOf(CardAbilityId.IMPACTO_ALVORECER, CardAbilityId.FORNALHA_AZUL, CardAbilityId.INVESTIDA_RUBRA))
            .with(HeroId.ILSA, listOf(CardAbilityId.SENTENCA_EM_CONTAGEM, CardAbilityId.IGNICAO_COMPARTILHADA, CardAbilityId.COLMEIA_DE_LUZ))
            .withBridge(CardAbilityId.ALVORADA_DUPLA),
        br.com.ressonancia.core.content.DeckSelection.default()
            .with(HeroId.RHEN, listOf(CardAbilityId.CANHAO_DE_FORJA, CardAbilityId.ULTIMO_COMPASSO, CardAbilityId.MARTELO_DO_COLOSSO))
            .with(HeroId.ILSA, listOf(CardAbilityId.GAIOLA_DE_PRISMAS, CardAbilityId.FIO_CONDUTOR, CardAbilityId.ESPELHO_REVERSO)),
        br.com.ressonancia.core.content.DeckSelection.default()
    )
    val encounters = listOf(
        listOf(EnemyKind.DRONE_VARREDURA, EnemyKind.DRONE_VARREDURA),
        listOf(EnemyKind.SEGURANCA_CROMADO, EnemyKind.DRONE_VARREDURA),
        List(3) { EnemyKind.DRONE_VARREDURA },
        listOf(EnemyKind.EXECUTOR_CROMO, EnemyKind.DRONE_VARREDURA),
        listOf(EnemyKind.AURORA_PERPETUA)
    )
    val out = mutableListOf<CombatState>()
    for (i in 0 until fights) {
        var combat = GameEngine.setupCombat("vu_$i", "a1", 100L + i, encounters[i % encounters.size], config = config, deck = decks[i % decks.size])
        var n = 0
        while (combat.phase == CombatPhase.PLANNING && n < 40) {
            val public = combat.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
            out += public
            val cfg = RulesetCatalogue.configFor(public)
            combat = GameEngine.resolveTurn(public, UtilityBotPlanner.plan(public, HeroId.RHEN, config = cfg),
                UtilityBotPlanner.plan(public, HeroId.ILSA, config = cfg), "vu_${i}_${n++}",
                autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = cfg).nextState
        }
    }
    return out
}

/** The three frozen Chronicles of the Voltéria golden (label → Chronicle), as in `VolteriaDigestGoldenTest`. */
internal fun volteriaGoldenChronicles(): List<Pair<String, br.com.ressonancia.core.chronicle.Chronicle>> {
    fun chronicleOf(vararg facts: Pair<String, String>) =
        facts.fold(br.com.ressonancia.core.chronicle.Chronicle()) { c, (pivot, outcome) -> c.record("golden_presente", pivot, outcome) }
    val cc = br.com.ressonancia.core.chronicle.ChronicleCatalogue
    return listOf(
        "cronica-vazia" to br.com.ressonancia.core.chronicle.Chronicle(),
        "caravana-salva+vila-rastros" to chronicleOf(cc.CARAVANA to cc.CARAVANA_SALVA, cc.VILA_DESTINO to cc.VILA_RASTROS),
        "caravana-perdida+vila-protegida+sentinela-vencida" to chronicleOf(
            cc.CARAVANA to cc.CARAVANA_PERDIDA, cc.VILA_DESTINO to cc.VILA_PROTEGIDA, cc.SENTINELA to cc.SENTINELA_VENCIDA
        )
    )
}

package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.core.replay.TelemetryRecorder
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlanAssistanceRules
import br.com.ressonancia.core.rules.TurnPlaybackBuilder
import kotlinx.serialization.json.Json
import kotlin.random.Random

enum class PlayerProfile { RANDOM, GREEDY, BRIDGE_HEAVY, NEVER_COOP, MERGE_ALWAYS }
enum class VotePolicy { AGREE, DISAGREE, RANDOM }

data class Violation(val invariant: String, val seed: Long, val detail: String)

class PlaytestStats {
    val counters = sortedMapOf<String, Long>()
    val violations = mutableListOf<Violation>()
    val frictions = mutableListOf<Violation>()
    fun inc(key: String, n: Long = 1) { counters[key] = (counters[key] ?: 0L) + n }
    fun violation(inv: String, seed: Long, detail: String) { violations += Violation(inv, seed, detail); inc("violation.$inv") }
    fun friction(kind: String, seed: Long, detail: String) { frictions += Violation(kind, seed, detail); inc("friction.$kind") }
}

/** Seed-derived run configuration shared by the PT2 campaign and the per-ruleset digest regression. */
fun pt2RunConfig(seedStart: Long, index: Int): RunConfig {
    val profiles = PlayerProfile.entries
    return RunConfig(
        seed = seedStart + index,
        rhen = profiles[index % profiles.size],
        ilsa = profiles[(index / profiles.size) % profiles.size],
        vote = VotePolicy.entries[(index / 25) % VotePolicy.entries.size],
        routeIdx = index % 2,
        campIdx = (index / 2) % 2,
        midCombatRestart = index % 13 == 5
    )
}

data class RunConfig(
    val seed: Long,
    val rhen: PlayerProfile,
    val ilsa: PlayerProfile,
    val vote: VotePolicy,
    val routeIdx: Int,
    val campIdx: Int,
    val midCombatRestart: Boolean,
    val maxRetriesPerNode: Int = 2
) {
    fun profile(h: HeroId) = if (h == HeroId.RHEN) rhen else ilsa
}

data class RunResult(val config: RunConfig, val outcome: String, val commands: Int, val turns: Int, val route: RouteChoice?, val campfire: CampfireChoice?, val digest: String = "",
    /** SHA-256 of the confirmed events, HP and turn counters only (independent of the save format). */
    val behaviorDigest: String = "")

object PlaytestJson {
    // Same configuration as SaveRepository in :app.
    val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }
}

/** [ruleset] only picks the rules of the new adventure; everything after reads the adventure's own version. */
class DuoPlaytestRun(private val cfg: RunConfig, private val stats: PlaytestStats,
    private val ruleset: RulesetConfig = RulesetCatalogue.defaultRuleset) {
    private val seed = cfg.seed
    private val rng = Random(seed * 7919L + 17L)
    private val sim = DuoAppSimulator(
        AdventureEngine.createNewAdventure("adv_$seed", "sess_$seed", seed, GameMode.LOCAL_DUO, config = ruleset)
    )
    private val commands = mutableListOf<DuoCommand>()
    private val statesAfter = mutableListOf<AdventureState>()
    private val retriesPerNode = mutableMapOf<AdventureNodeId, Int>()
    private var restartDone = false
    private var turnsResolved = 0
    private var stepIndex = 0
    private val behavior = java.security.MessageDigest.getInstance("SHA-256")

    private class AttemptTrack(val startRhen: Int, val startIlsa: Int, var last: CombatState, var resolvedTurns: Int = 0)
    private val attempts = linkedMapOf<String, AttemptTrack>()

    private val registry: Map<String, PhysicalCard> =
        (RulesetCatalogue.buildInitialDeckFor(HeroId.RHEN, ruleset) + RulesetCatalogue.buildInitialDeckFor(HeroId.ILSA, ruleset)).associateBy { it.id }

    private fun v(inv: String, detail: String) = stats.violation(inv, seed, "step=$stepIndex node=${sim.adventure.currentNode} " +
        "turn=${sim.adventure.activeCombat?.turnNumber} attempt=${sim.adventure.activeCombat?.attemptId} :: $detail")
    private fun f(kind: String, detail: String) = stats.friction(kind, seed, "node=${sim.adventure.currentNode} turn=${sim.adventure.activeCombat?.turnNumber} :: $detail")

    fun run(): RunResult {
        stats.inc("adventures")
        stats.inc("adventures.${cfg.rhen}+${cfg.ilsa}")
        var outcome = "UNKNOWN"
        var guard = 0
        checkInvariants(null)
        loop@ while (true) {
            if (++guard > 6000) { v("SOFTLOCK_STEP_CAP", "mais de 6000 comandos sem terminar"); outcome = "SOFTLOCK"; break }
            val adv = sim.adventure
            val combat = adv.activeCombat
            if (sim.pendingResult != null) { exec(DuoCommand.AckPlayback); continue }
            if (combat == null) {
                if (adv.currentNode == AdventureNodeId.ENCERRAMENTO) { outcome = "VICTORY"; break }
                val scene = AdventureEngine.currentValidatedScene(adv)
                if (scene.options.isEmpty()) { v("SOFTLOCK_SCENE_WITHOUT_OPTIONS", "cena ${scene.sceneId} sem opções e sem combate"); outcome = "SOFTLOCK"; break }
                if (adv.duoVoteState.awaitingPassDeviceForVote) { exec(DuoCommand.UnlockVote); continue }
                val voter = adv.duoVoteState.currentVoter
                val option = chooseVote(scene.options.map { it.optionId }, voter, adv)
                val commitId = "choice_${adv.adventureId}_${adv.currentNode.code}_${adv.committedChoices.size + 1}_${voter.name.lowercase()}"
                val before = sim.adventure
                exec(DuoCommand.Vote(voter, option, commitId))
                if (sim.adventure == before) { v("SOFTLOCK_VOTE_NO_PROGRESS", "voto $voter/$option não mudou o estado"); outcome = "SOFTLOCK"; break }
                continue
            }
            when (combat.phase) {
                CombatPhase.VICTORY -> exec(DuoCommand.ConfirmVictory("victory_${combat.combatId}_${combat.attemptId}"))
                CombatPhase.DEFEAT -> {
                    stats.inc("defeats")
                    val used = retriesPerNode[adv.currentNode] ?: 0
                    val retryId = "retry_${combat.combatId}_attempt_${adv.attemptCounter + 1}"
                    if (used < cfg.maxRetriesPerNode) {
                        retriesPerNode[adv.currentNode] = used + 1
                        exec(DuoCommand.Retry(retryId))
                    } else {
                        val probe = AdventureEngine.retryCurrentCombatWithFullHp(adv, retryId)
                        val pc = probe.activeCombat
                        if (pc == null || pc.phase != CombatPhase.PLANNING || pc.rhen.hp != adv.rhenMaxHp || pc.ilsa.hp != adv.ilsaMaxHp) {
                            v("DEFEAT_NOT_RECOVERABLE", "retry não produziu combate novo com Vida cheia")
                        }
                        outcome = "DEFEAT_TREATABLE"; break@loop
                    }
                }
                CombatPhase.AWAITING_EXCESS_DISCARD -> {
                    val pending = combat.pendingExcessDiscardHero
                    if (pending == null) { v("SOFTLOCK_EXCESS_WITHOUT_HERO", "AWAITING_EXCESS_DISCARD sem herói pendente"); outcome = "SOFTLOCK"; break@loop }
                    val hand = combat.hero(pending).hand
                    if (hand.size <= RulesetCatalogue.configFor(combat).handTargetPositions) { v("EXCESS_WITHOUT_EXCESS", "$pending com ${hand.size} posições") }
                    if (hand.isEmpty()) { v("SOFTLOCK_EXCESS_EMPTY_HAND", "$pending sem cartas para descartar"); outcome = "SOFTLOCK"; break@loop }
                    stats.inc("excessDiscards")
                    if (combat.hero(pending).isFallen) stats.inc("excessDiscards.fallenHero")
                    val choice = if (cfg.profile(pending) == PlayerProfile.RANDOM) hand.random(rng) else GameEngine.chooseBotExcessDiscardStack(hand)
                    val cardId = if (rng.nextInt(4) == 0) choice.members.last().id else choice.primaryPhysicalId
                    val commandId = "excess_${combat.combatId}_${combat.attemptId}_t${combat.turnNumber}_${pending.name}_$cardId"
                    val beforeSize = hand.size
                    exec(DuoCommand.ExcessDiscard(pending, cardId, commandId))
                    val after = sim.adventure.activeCombat!!
                    if (after.phase == CombatPhase.AWAITING_EXCESS_DISCARD && after.pendingExcessDiscardHero == pending &&
                        after.hero(pending).hand.size >= beforeSize) {
                        v("SOFTLOCK_EXCESS_NO_PROGRESS", "descarte de $cardId não reduziu a mão de $pending"); outcome = "SOFTLOCK"; break@loop
                    }
                }
                CombatPhase.PLANNING -> {
                    if (combat.turnNumber > 150) { v("SOFTLOCK_TURN_CAP", "combate passou de 150 turnos"); outcome = "SOFTLOCK"; break@loop }
                    if (cfg.midCombatRestart && !restartDone && combat.turnNumber == 3 && !combat.awaitingPassDeviceScreen) {
                        restartDone = true
                        stats.inc("midCombatRestarts")
                        exec(DuoCommand.Retry("retry_${combat.combatId}_attempt_${adv.attemptCounter + 1}"))
                        continue@loop
                    }
                    if (combat.awaitingPassDeviceScreen) { exec(DuoCommand.UnlockCombatPass); continue@loop }
                    val hero = combat.activePlannerInDuo
                    if (combat.hero(hero).isFallen) { v("ACTIVE_PLANNER_FALLEN", "planejador ativo $hero está Caído"); outcome = "SOFTLOCK"; break@loop }
                    if (combat.planFor(hero).isConfirmed) { v("ACTIVE_PLANNER_ALREADY_CONFIRMED", "plano de $hero já confirmado"); outcome = "SOFTLOCK"; break@loop }
                    val offered = planHero(hero)
                    checkPreviewAgainstIsolatedResolution(hero, offered)
                    val turnBefore = combat.turnNumber
                    exec(DuoCommand.ConfirmPlan(hero))
                    val res = sim.lastResolution
                    if (res != null) {
                        turnsResolved++
                        afterResolution(res, turnBefore)
                    }
                }
            }
        }
        if (outcome == "VICTORY") checkFinalScene()
        checkReport()
        checkDeterministicReplay()
        stats.inc("outcome.$outcome")
        stats.inc("turnsResolved", turnsResolved.toLong())
        stats.inc("commands", commands.size.toLong())
        val digestInput = PlaytestJson.json.encodeToString(AdventureState.serializer(), sim.adventure) +
            (sim.report?.let { PlaytestJson.json.encodeToString(PlaytestReport.serializer(), it) } ?: "")
        val digest = java.security.MessageDigest.getInstance("SHA-256").digest(digestInput.toByteArray()).joinToString("") { "%02x".format(it) }
        val adv = sim.adventure
        behavior.update("$outcome:$turnsResolved:${commands.size}:${adv.chosenRoute}:${adv.chosenCampfire}:${adv.rhenHp}/${adv.ilsaHp}/${adv.bridgeBonusDamageFixed}".toByteArray())
        val behaviorDigest = behavior.digest().joinToString("") { "%02x".format(it) }
        return RunResult(cfg, outcome, commands.size, turnsResolved, adv.chosenRoute, adv.chosenCampfire, digest, behaviorDigest)
    }

    // ---------------------------------------------------------------- votes
    private fun chooseVote(options: List<String>, voter: HeroId, adv: AdventureState): String {
        if (options.size == 1) return options.single()
        val intended = options[(if (adv.currentNode == AdventureNodeId.TAVERNA_DO_ELO) cfg.routeIdx else cfg.campIdx) % options.size]
        val other = options.first { it != intended }
        return when (cfg.vote) {
            VotePolicy.AGREE -> intended
            VotePolicy.DISAGREE -> if (voter == adv.narrativeLeader) intended else other
            VotePolicy.RANDOM -> options.random(rng)
        }.also { if (cfg.vote == VotePolicy.DISAGREE) stats.inc("votes.disagree") }
    }

    // ---------------------------------------------------------------- planning
    private data class Applied(val offer: Offer, val slotLabel: String?)

    private fun planHero(hero: HeroId): List<Applied> {
        val profile = cfg.profile(hero)
        val applied = mutableListOf<Applied>()
        stats.inc("heroTurns")
        for (step in 0 until 10) {
            val combat = sim.adventure.activeCombat!!
            val offers = DuoOfferEnumerator.offers(combat, hero)
            stats.inc("offers.enumerated", offers.size.toLong())
            if (step == 0) {
                val useful = offers.count { it.kind == OfferKind.PLAY || it.kind == OfferKind.BRIDGE || it.kind == OfferKind.ULTIMATE }
                if (useful == 0) {
                    stats.inc("ux.deadHeroTurns")
                    val h = combat.hero(hero)
                    f("DEAD_TURN", "$hero sem Jogar/Ponte/U oferecidos; mão=${h.hand.map { "${it.abilityId.code}:${it.rank}${if (it.inTransit) ":T" else ""}" }} " +
                        "monte=${h.drawPile.size} descarte=${h.discardPile.size} exílio=${h.exilePile.size}")
                    if (h.hand.isEmpty()) stats.inc("ux.emptyHandTurns")
                }
                if (combat.hero(hero.partner()).isFallen && offers.any { it.kind == OfferKind.BRIDGE }) stats.inc("ux.bridgeOfferedWhilePartnerFallen")
                if (rng.nextInt(4) == 0) probeNonOffered(combat, hero)
            }
            val pick = choose(profile, offers, combat, hero) ?: break
            val res = DuoOfferEnumerator.apply(combat, hero, pick)
            stats.inc("offers.applied")
            stats.inc("offers.applied.${pick.kind}")
            if (!res.validation.isValid || res.plan == null) {
                v("OFFERED_ACTION_REJECTED", "$hero ${pick.kind} ${pick.action} rejeitada: ${res.validation.messagePt} (${res.validation.failureReason})")
                break
            }
            val slotLabel = when (pick.kind) {
                OfferKind.FREE_MOVE -> "M"
                OfferKind.FREE_DISCARD -> null
                else -> (res.plan.normalizedPaidActions().indexOfFirst { it == pick.action } + 1).takeIf { it > 0 }?.toString()
            }
            val planBefore = combat.planFor(hero)
            exec(DuoCommand.DraftPlan(hero, res.plan))
            if (pick.kind != OfferKind.FREE_DISCARD) {
                applied.removeAll { it.slotLabel == slotLabel }
                checkAppliedOfferNow(hero, pick, slotLabel, res.plan, applied, planBefore)
                applied += Applied(pick, slotLabel)
            }
            if (pick.evalPredictedDamage != null && slotLabel != null) {
                val pv = GameEngine.preview(sim.adventure.activeCombat!!, res.plan)
                val d = pv.actionPreviews.firstOrNull { it.slotLabel == slotLabel }
                stats.inc("prev.evalVsPlan.checked")
                if (d?.predictedDamage != null && d.predictedDamage != pick.evalPredictedDamage) {
                    stats.inc("prev.evalVsPlan.diff")
                    val idx = slotLabel.toInt() - 1
                    val prefix = res.plan.copy(paidActions = res.plan.normalizedPaidActions().mapIndexed { i, a -> if (i < idx) a else PlannedAction.pass() })
                    val c0 = sim.adventure.activeCombat!!
                    val prefixGains = GameEngine.preview(c0, prefix).predictedSparksGainedOwnActions
                    val reason = when {
                        hero == HeroId.RHEN && pick.stack?.cardType == CardType.ATTACK && prefixGains > 0 -> "brasaFromEarlierOwnMerge"
                        res.plan.normalizedPaidActions().take(idx).any { it.verb == ActionVerb.PLAY || it.verb == ActionVerb.ULTIMATE } -> "earlierOwnHitOrStatus"
                        res.plan.freeMove != null -> "freeMoveChangedStack"
                        else -> "other"
                    }
                    stats.inc("prev.evalVsPlan.diff.$reason")
                    f("EVAL_TARGET_DAMAGE_DIFFERS_FROM_PLAN_PREVIEW.$reason", "$hero ${pick.stack?.abilityId}:${pick.stack?.rank} slot $slotLabel botão de alvo=${pick.evalPredictedDamage} " +
                        "prévia do plano=${d.predictedDamage}; plano=${res.plan.normalizedPaidActions().map { "${it.verb}:${it.originPhysicalCardId}" }} M=${res.plan.freeMove?.originPhysicalCardId}")
                }
            }
        }
        return applied
    }

    private fun choose(profile: PlayerProfile, offers: List<Offer>, combat: CombatState, hero: HeroId): Offer? {
        if (offers.isEmpty()) return null
        return when (profile) {
            PlayerProfile.RANDOM -> if (rng.nextInt(100) < 15) null else offers.random(rng)
            PlayerProfile.GREEDY -> greedy(offers, combat, hero)
            PlayerProfile.BRIDGE_HEAVY -> offers.filter { it.kind == OfferKind.BRIDGE }.randomOrNull(rng) ?: greedy(offers, combat, hero)
            PlayerProfile.NEVER_COOP -> greedy(offers.filter {
                it.kind != OfferKind.BRIDGE && it.ability != CardAbilityId.ELO_INSPIRACAO &&
                    (!ruleset.baseKitJ4 || (it.ability != CardAbilityId.ELO_DE_RESSONANCIA && it.ability != CardAbilityId.CLAMOR_DA_FORJA)) &&
                    !(it.ability == CardAbilityId.VEU_ESPELHADO && (it.action?.target as? ActionTarget.HeroTarget)?.heroId != hero)
            }, combat, hero)
            PlayerProfile.MERGE_ALWAYS ->
                offers.filter { it.kind == OfferKind.FREE_MOVE && it.moveOption?.triggersMerge == true }.randomOrNull(rng)
                    ?: offers.filter { it.kind == OfferKind.PAID_MOVE && it.moveOption?.triggersMerge == true }.randomOrNull(rng)
                    ?: greedy(offers, combat, hero)
        }
    }

    private fun greedy(offers: List<Offer>, combat: CombatState, hero: HeroId): Offer? {
        if (offers.isEmpty()) return null
        offers.filter { it.kind == OfferKind.FREE_MOVE && it.moveOption?.grantsSpark == true }.randomOrNull(rng)?.let { return it }
        offers.filter { it.kind == OfferKind.ULTIMATE }.randomOrNull(rng)?.let { return it }
        val h = combat.hero(hero)
        if (h.hp * 100 < h.maxHp * 45) {
            offers.filter {
                it.kind == OfferKind.PLAY && (
                    it.ability == CardAbilityId.POSTURA_LEAO ||
                        it.ability == CardAbilityId.VEU_ESPELHADO ||
                        (ruleset.baseKitJ4 && it.ability == CardAbilityId.MURALHA_RUBRA)
                    )
            }.randomOrNull(rng)?.let { return it }
        }
        offers.filter { it.kind == OfferKind.PLAY && it.evalPredictedDamage != null }
            .maxByOrNull { it.evalPredictedDamage!! }?.let { return it }
        offers.filter {
            it.kind == OfferKind.PLAY && if (ruleset.baseKitJ4) {
                it.ability == CardAbilityId.ELO_DE_RESSONANCIA || it.ability == CardAbilityId.CLAMOR_DA_FORJA
            } else {
                it.ability == CardAbilityId.ELO_INSPIRACAO
            }
        }.randomOrNull(rng)?.let { return it }
        offers.filter { it.kind == OfferKind.PLAY }.randomOrNull(rng)?.let { if (rng.nextBoolean()) return it }
        val plan = combat.planFor(hero)
        if (plan.freeDiscardPhysicalCardId == null && rng.nextInt(5) == 0) {
            offers.filter { it.kind == OfferKind.FREE_DISCARD }.minByOrNull { it.stack!!.rank.stars }?.let { return it }
        }
        return null
    }

    /** Actions the assistance does not offer, submitted anyway through the same setters (validator vs assistance). */
    private fun probeNonOffered(combat: CombatState, hero: HeroId) {
        val plan = combat.planFor(hero)
        val planningHand = GameEngine.preview(combat, plan).simulatedHandAfterPlan
        val firstEnemy = combat.enemies.firstOrNull { it.isAlive }?.instanceId ?: ""
        val candidates = mutableListOf<Pair<String, PlannedAction>>()
        for (stack in planningHand) {
            val eval = PlanAssistanceRules.evaluateCardOptions(combat, hero, plan, stack)
            if (!eval.canPlay) candidates += "PLAY(${eval.playInvalidReasonPt})" to PlannedAction(ActionVerb.PLAY, stack.primaryPhysicalId, ActionTarget.EnemyTarget(firstEnemy))
            if (!eval.canSendBridge) candidates += "BRIDGE(${eval.bridgeInvalidReasonPt})" to PlannedAction(ActionVerb.BRIDGE, stack.primaryPhysicalId, ActionTarget.HeroTarget(hero.partner()))
        }
        // Cards of the real hand that the own plan already consumes (non-primary members included).
        val inPlanning = planningHand.flatMap { s -> s.members.map { it.id } }.toSet()
        for (stack in combat.hero(hero).hand) for (m in stack.members) if (m.id !in inPlanning) {
            candidates += "PLAY(consumida pelo plano)" to PlannedAction(ActionVerb.PLAY, m.id, ActionTarget.EnemyTarget(firstEnemy))
        }
        for ((label, action) in candidates) {
            stats.inc("probe.nonOffered")
            val r = DuoPlanSetters.setInFirstAvailable(combat, hero, action)
            if (r.validation.isValid && r.plan != null) {
                stats.inc("probe.nonOffered.accepted")
                val iso = isolatedResolution(combat, hero, r.plan)
                val slot = (r.plan.normalizedPaidActions().indexOfFirst { it == action } + 1).toString()
                val failed = iso.events.filterIsInstance<CombatDomainEvent.ActionFailed>().firstOrNull { it.heroId == hero && it.slotLabel == slot }
                if (failed != null) {
                    f("VALIDATOR_ACCEPTS_NON_OFFERED_FAILING_ACTION", "$hero $label ${action.verb} ${action.originPhysicalCardId} aceito por validatePlannedAction no slot $slot e falha sem interferência: ${failed.reason}")
                } else {
                    stats.inc("probe.nonOffered.acceptedAndWorks")
                }
            }
        }
    }

    private fun slotWindow(ev: List<CombatDomainEvent>, hero: HeroId, label: String): Pair<CombatDomainEvent, List<CombatDomainEvent>>? {
        val endIdx = ev.indexOfFirst { it is CombatDomainEvent.TurnStarted }.let { if (it == -1) ev.size else it }
        val mi = ev.indexOfFirst {
            (it is CombatDomainEvent.ActionExecuted && it.heroId == hero && it.slotLabel == label) ||
                (it is CombatDomainEvent.ActionFailed && it.heroId == hero && it.slotLabel == label)
        }
        if (mi == -1 || mi >= endIdx) return null
        val next = (mi + 1 until endIdx).firstOrNull { i ->
            val e = ev[i]
            (e is CombatDomainEvent.ActionExecuted && e.heroId == hero) || (e is CombatDomainEvent.ActionFailed && e.heroId == hero) ||
                e is CombatDomainEvent.DamageDealtToHero || e is CombatDomainEvent.GuardGainedByEnemy
        } ?: endIdx
        return ev[mi] to ev.subList(mi, next)
    }

    /** Right after an offered command enters the draft: resolve the draft alone (partner passing). */
    private fun checkAppliedOfferNow(hero: HeroId, pick: Offer, slotLabel: String?, plan: HeroTurnPlan, earlier: List<Applied>, planBefore: HeroTurnPlan) {
        val c = sim.adventure.activeCombat!!
        val iso = isolatedResolution(c, hero, plan)
        val pv = GameEngine.preview(c, plan)
        val ended = iso.events.any { it is CombatDomainEvent.CombatEnded }
        stats.inc("offer.isoChecks")
        val planText = "M=${plan.freeMove?.let { "${it.originPhysicalCardId}->${it.target}" }} pagos=${plan.normalizedPaidActions().map { "${it.verb}:${it.originPhysicalCardId}" }}"
        if (slotLabel != null) {
            val w = slotWindow(iso.events, hero, slotLabel)
            val failed = w?.first as? CombatDomainEvent.ActionFailed
            if (w == null && !ended) v("OFFERED_ACTION_NOT_EXECUTED", "$hero ${pick.kind} slot $slotLabel sem evento; $planText")
            if (failed != null) {
                v("OFFERED_ACTION_FAILS_WITHOUT_INTERFERENCE", "$hero ${pick.kind} ${pick.action?.originPhysicalCardId} slot $slotLabel falhou sozinho: ${failed.reason}; $planText")
            }
            val promised = pick.moveOption?.triggersMerge
            if (promised != null && w != null && failed == null) {
                stats.inc("prev.mergeChecks")
                // Move merges are emitted before the ActionExecuted marker (precedingHandMergesCount).
                val merged = ((w.first as? CombatDomainEvent.ActionExecuted)?.precedingHandMergesCount ?: 0) > 0
                if (promised != merged) {
                    stats.inc("prev.mergeMismatch.${pick.kind}")
                    val paidBefore = planBefore.normalizedPaidActions().count { it.verb != ActionVerb.PASS }
                    val replaced = pick.kind == OfferKind.PAID_MOVE && planBefore.normalizedPaidActions().any { it.originPhysicalCardId == pick.action?.originPhysicalCardId && it.verb != ActionVerb.PASS }
                    stats.inc("prev.mergeMismatch.${pick.kind}.paidBefore=${paidBefore > 0}.replacedSameCard=$replaced.hadM=${planBefore.freeMove != null}")
                    f("MOVE_MERGE_BADGE_WRONG", "$hero ${pick.kind} ${pick.stack?.abilityId} destino '${pick.moveOption!!.labelPt}' prometia fusão=$promised, resolução (sem parceiro) fundiu=$merged; $planText")
                }
            }
        }
        val isoBefore by lazy { isolatedResolution(c, hero, planBefore) }
        for (a in earlier) {
            val lbl = a.slotLabel ?: continue
            if (lbl == slotLabel) continue
            val failed = slotWindow(iso.events, hero, lbl)?.first as? CombatDomainEvent.ActionFailed ?: continue
            // Already failing before this offer entered the draft: not caused by the offer.
            if (slotWindow(isoBefore.events, hero, lbl)?.first is CombatDomainEvent.ActionFailed) {
                stats.inc("offer.breaksEarlier.preexisting")
                continue
            }
            val warned = pv.actionPreviews.firstOrNull { it.slotLabel == lbl }?.isValidInPreview == false
            stats.inc("offer.breaksEarlier.previewWarns=$warned")
            // Offer-side warning (assistance): move destination, play or bridge warning shown before choosing.
            val offerWarning = when (pick.kind) {
                OfferKind.FREE_MOVE, OfferKind.PAID_MOVE -> pick.moveOption?.breaksOwnActionPt
                OfferKind.PLAY -> pick.evaluation?.playWarningPt
                OfferKind.BRIDGE -> pick.evaluation?.bridgeWarningPt
                else -> null
            }
            stats.inc("offer.breaksEarlier.offerWarns=${offerWarning != null}")
            val kind = if (offerWarning != null) "OFFER_BREAKS_OWN_EARLIER_ACTION.warned" else "OFFER_BREAKS_OWN_EARLIER_ACTION.unwarned"
            f(kind, "$hero nova ${pick.kind} ${pick.action?.originPhysicalCardId} (slot ${slotLabel ?: "-"}) faz a ação já planejada no slot $lbl (${a.offer.kind} ${a.offer.action?.originPhysicalCardId}) falhar: ${failed.reason}; prévia do plano avisa=$warned; aviso na oferta=${offerWarning ?: "nenhum"}; $planText")
        }
    }

    private fun isolatedResolution(combat: CombatState, hero: HeroId, plan: HeroTurnPlan): TurnResolutionResult {
        val partnerPass = HeroTurnPlan(hero.partner(), isConfirmed = true)
        val rPlan = if (hero == HeroId.RHEN) plan else partnerPass
        val iPlan = if (hero == HeroId.ILSA) plan else partnerPass
        return GameEngine.resolveTurn(combat, rPlan, iPlan, "pt2_iso_${combat.combatId}_${combat.attemptId}_${combat.turnNumber}_$hero")
    }

    // ---------------------------------------------------------------- preview == resolution
    private fun checkPreviewAgainstIsolatedResolution(hero: HeroId, applied: List<Applied>) {
        val combat = sim.adventure.activeCombat!!
        val plan = combat.planFor(hero)
        val pv = GameEngine.preview(combat, plan)
        val iso = isolatedResolution(combat, hero, plan)
        val ev = iso.events
        stats.inc("prev.planChecks")
        val endIdx = ev.indexOfFirst { it is CombatDomainEvent.TurnStarted }.let { if (it == -1) ev.size else it }
        fun markerIdx(label: String) = ev.indexOfFirst {
            (it is CombatDomainEvent.ActionExecuted && it.heroId == hero && it.slotLabel == label) ||
                (it is CombatDomainEvent.ActionFailed && it.heroId == hero && it.slotLabel == label)
        }
        val combatEndIdx = ev.indexOfFirst { it is CombatDomainEvent.CombatEnded }
        val actionsByLabel = buildMap<String, PlannedAction> {
            plan.freeMove?.let { put("M", it) }
            plan.normalizedPaidActions().forEachIndexed { i, a -> put((i + 1).toString(), a) }
        }
        for (d in pv.actionPreviews) {
            val action = actionsByLabel[d.slotLabel] ?: continue
            if (action.verb == ActionVerb.PASS) continue
            val mi = markerIdx(d.slotLabel)
            if (mi == -1) {
                // Combat ended before this slot (victory) or hero fell: nothing executed.
                if (combatEndIdx == -1 && !iso.nextState.hero(hero).isFallen) {
                    v("PREVIEW_SLOT_NOT_EXECUTED", "$hero slot ${d.slotLabel} ${action.verb} sem evento de execução nem fim de combate")
                }
                continue
            }
            stats.inc("prev.slotChecks")
            val failed = ev[mi] as? CombatDomainEvent.ActionFailed
            if (d.isValidInPreview != (failed == null)) {
                v("PREVIEW_VALIDITY_MISMATCH", "$hero slot ${d.slotLabel} ${action.verb} prévia válida=${d.isValidInPreview} resolução falhou=${failed?.reason}")
            }
            val wasOffered = applied.any { it.slotLabel == d.slotLabel && it.offer.action == action }
            // window of this hero action
            val nextMarker = (mi + 1 until endIdx).firstOrNull { i ->
                val e = ev[i]
                (e is CombatDomainEvent.ActionExecuted && e.heroId == hero) || (e is CombatDomainEvent.ActionFailed && e.heroId == hero) ||
                    e is CombatDomainEvent.DamageDealtToHero || e is CombatDomainEvent.GuardGainedByEnemy
            } ?: endIdx
            val window = ev.subList(mi, nextMarker)
            val pd = d.predictedDamage
            if (pd != null && failed == null) {
                stats.inc("prev.damageChecks")
                val hits = window.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().filter { it.sourceHeroId == hero && !it.isReaction && !it.isResonance }
                val requested = (action.target as? ActionTarget.EnemyTarget)?.enemyInstanceId
                val exact = hits.firstOrNull { it.targetEnemyId == requested }
                when {
                    hits.isEmpty() -> v("PREVIEW_DAMAGE_WITHOUT_HIT", "$hero slot ${d.slotLabel} prévia $pd mas nenhum golpe resolvido")
                    exact != null && exact.receivedDamage != pd ->
                        v("PREVIEW_DAMAGE_MISMATCH", "$hero slot ${d.slotLabel} ${action.verb} prévia=$pd resolvido=${exact.receivedDamage} (${exact.sourceLabelPt})")
                    exact == null && hits.none { it.receivedDamage == pd } ->
                        v("PREVIEW_DAMAGE_MISMATCH", "$hero slot ${d.slotLabel} ${action.verb} prévia=$pd resolvidos=${hits.map { it.receivedDamage }}")
                }
            }
            if (action.target is ActionTarget.PromotionTargets && failed == null && wasOffered) {
                val invalid = window.filterIsInstance<CombatDomainEvent.PromotionInvalid>()
                if (invalid.isNotEmpty()) {
                    f("OFFERED_PROMOTION_INVALID_WITHOUT_INTERFERENCE", "$hero slot ${d.slotLabel} alvos ${(action.target as ActionTarget.PromotionTargets).targetPhysicalCardIds} -> ${invalid.map { it.reason }}")
                }
            }
        }
        val gains = ev.subList(0, endIdx).filterIsInstance<CombatDomainEvent.SparkGained>().count { it.heroId == hero && it.sourcePt != "Calmaria" }
        stats.inc("prev.sparkChecks")
        if (gains != pv.predictedSparksGainedOwnActions) {
            v("PREVIEW_SPARKS_MISMATCH", "$hero prévia +${pv.predictedSparksGainedOwnActions} Centelhas, resolução +$gains")
        }
    }

    // ---------------------------------------------------------------- execution + invariants
    private fun exec(cmd: DuoCommand) {
        stepIndex++
        sim.apply(cmd)
        commands += cmd
        checkIdempotency(cmd)
        trackAttempts()
        checkInvariants(cmd)
        maybeSaveAndResume(cmd)
        statesAfter += sim.adventure
    }

    private fun checkIdempotency(cmd: DuoCommand) {
        val adv = sim.adventure
        when (cmd) {
            is DuoCommand.Vote -> {
                stats.inc("idem.checks")
                val again = AdventureEngine.submitDuoSceneVote(adv, cmd.voter, cmd.optionId, cmd.commitId)
                if (again != adv) v("IDEMPOTENCY_VOTE", "reenviar ${cmd.commitId} alterou a aventura")
            }
            is DuoCommand.ConfirmPlan -> sim.lastResolution?.let { r ->
                stats.inc("idem.checks")
                val (pr, pi) = sim.lastResolutionPlans!!
                val again = GameEngine.resolveTurn(r.nextState, pr, pi, r.resultId)
                if (again.nextState != r.nextState || again.events.isNotEmpty()) v("IDEMPOTENCY_TURN", "reconfirmar ${r.resultId} reaplicou efeitos (${again.events.size} eventos)")
                // Re-resolving the same pre-turn state must give the identical result (determinism of resolution).
                val pre = sim.lastPreTurnCombat!!
                val twin = GameEngine.resolveTurn(pre, pr, pi, r.resultId)
                if (twin.nextState != r.nextState || twin.events != r.events) v("DETERMINISM_TURN", "mesma entrada de turno produziu resultado diferente")
            }
            is DuoCommand.ExcessDiscard -> sim.lastExcessResult?.let { r ->
                stats.inc("idem.checks")
                val again = GameEngine.resolveMandatoryExcessDiscard(r.nextState, cmd.hero, cmd.physicalCardId, cmd.commandId)
                if (again.nextState != r.nextState || again.events.isNotEmpty()) v("IDEMPOTENCY_EXCESS", "repetir ${cmd.commandId} reaplicou descarte")
            }
            is DuoCommand.ConfirmVictory -> {
                stats.inc("idem.checks")
                if (AdventureEngine.confirmCombatVictoryAndAdvance(adv, cmd.commitId) != adv) v("IDEMPOTENCY_VICTORY", "reconfirmar vitória alterou a aventura")
            }
            is DuoCommand.Retry -> {
                stats.inc("idem.checks")
                if (AdventureEngine.retryCurrentCombatWithFullHp(adv, cmd.commandId) != adv) v("IDEMPOTENCY_RETRY", "repetir ${cmd.commandId} criou outra tentativa")
                val c = adv.activeCombat
                if (c == null || c.phase != CombatPhase.PLANNING || c.rhen.hp != adv.rhenMaxHp || c.ilsa.hp != adv.ilsaMaxHp || c.turnNumber != 1) {
                    v("RETRY_STATE", "nova tentativa não começou no turno 1 com Vida cheia")
                }
            }
            else -> Unit
        }
    }

    private fun trackAttempts() {
        val c = sim.adventure.activeCombat ?: return
        val key = "${c.combatId}|${c.attemptId}"
        val t = attempts[key]
        if (t == null) attempts[key] = AttemptTrack(c.rhen.hp, c.ilsa.hp, c) else t.last = c
        if (sim.lastResolution != null) attempts[key]!!.resolvedTurns++
    }

    private fun checkInvariants(cmd: DuoCommand?) {
        val adv = sim.adventure
        stats.inc("inv.checks")
        if (adv.rhenHp !in 0..adv.rhenMaxHp || adv.ilsaHp !in 0..adv.ilsaMaxHp) v("HP_OUT_OF_RANGE", "aventura Rhen ${adv.rhenHp} Ilsa ${adv.ilsaHp}")
        val c = adv.activeCombat ?: return
        if (c.rhen.hp != adv.rhenHp || c.ilsa.hp != adv.ilsaHp) v("HP_DESYNC", "aventura ${adv.rhenHp}/${adv.ilsaHp} combate ${c.rhen.hp}/${c.ilsa.hp} após $cmd")
        // Card conservation & ownership
        val seen = HashMap<String, Int>()
        fun see(card: PhysicalCard, where: String) {
            seen[card.id] = (seen[card.id] ?: 0) + 1
            val reg = registry[card.id]
            if (reg == null) v("CARD_UNKNOWN", "${card.id} em $where")
            else if (reg != card) v("CARD_MUTATED", "${card.id} em $where: $card != $reg")
        }
        for (h in HeroId.entries) {
            val hs = c.hero(h)
            for (s in hs.hand) {
                if (s.members.isEmpty()) v("STACK_EMPTY", "pilha vazia na mão de $h")
                if (s.members.any { it.abilityId != s.abilityId || it.cardType != s.cardType }) v("STACK_MIXED", "pilha ${s.abilityId} de $h com membros ${s.members}")
                s.members.forEach { see(it, "mão $h") }
            }
            hs.drawPile.forEach { see(it, "monte $h"); if (it.owner != h) v("PILE_WRONG_OWNER", "${it.id} (dono ${it.owner}) no monte de $h") }
            hs.discardPile.forEach { see(it, "descarte $h"); if (it.owner != h) v("PILE_WRONG_OWNER", "${it.id} (dono ${it.owner}) no descarte de $h") }
            hs.exilePile.forEach { see(it.physicalCard, "exílio $h"); if (it.physicalCard.owner != h) v("PILE_WRONG_OWNER", "${it.physicalCard.id} no exílio de $h") }
            if (hs.hp !in 0..hs.maxHp) v("HP_OUT_OF_RANGE", "$h ${hs.hp}/${hs.maxHp}")
            if (hs.sparks !in 0..ruleset.sparkMeterMax) v("SPARKS_OUT_OF_RANGE", "$h ${hs.sparks}")
        }
        val dup = seen.filterValues { it != 1 }
        val missing = registry.keys - seen.keys
        if (dup.isNotEmpty()) v("CARD_DUPLICATED", "$dup após $cmd")
        if (missing.isNotEmpty()) v("CARD_LOST", "$missing após $cmd")
        stats.inc("inv.cardsChecked", seen.size.toLong())
        for (e in c.enemies) if (e.hp !in 0..e.maxHp) v("ENEMY_HP_OUT_OF_RANGE", "${e.instanceId} ${e.hp}")
        when (c.phase) {
            CombatPhase.PLANNING -> {
                if (c.enemies.none { it.isAlive }) v("PHASE_INCONSISTENT", "PLANNING sem inimigos vivos")
                if (c.rhen.isFallen && c.ilsa.isFallen) v("PHASE_INCONSISTENT", "PLANNING com os dois Caídos")
                val turnStart = c.planRhen.normalizedPaidActions().all { it.verb == ActionVerb.PASS } && c.planIlsa.normalizedPaidActions().all { it.verb == ActionVerb.PASS } &&
                    c.planRhen.freeMove == null && c.planIlsa.freeMove == null
                for (h in HeroId.entries) {
                    val hs = c.hero(h)
                    if (hs.hand.size > ruleset.handTargetPositions) v("HAND_OVER_LIMIT_IN_PLANNING", "$h com ${hs.hand.size} posições")
                    if (turnStart && hs.hand.any { it.inTransit }) v("IN_TRANSIT_AT_TURN_START", "$h")
                    if (turnStart && hs.hand.any { it.inspired }) v("INSPIRED_AT_TURN_START", "$h")
                    if (hs.isFallen && !c.planFor(h).isConfirmed) v("FALLEN_PLAN_OPEN", "$h Caído com plano aberto")
                }
                if (c.hero(c.activePlannerInDuo).isFallen) v("ACTIVE_PLANNER_FALLEN", "${c.activePlannerInDuo}")
            }
            CombatPhase.VICTORY -> if (c.enemies.any { it.isAlive }) v("PHASE_INCONSISTENT", "VICTORY com inimigo vivo")
            CombatPhase.DEFEAT -> if (!(c.rhen.isFallen && c.ilsa.isFallen)) v("PHASE_INCONSISTENT", "DEFEAT com herói de pé")
            CombatPhase.AWAITING_EXCESS_DISCARD -> if (c.pendingExcessDiscardHero == null) v("PHASE_INCONSISTENT", "excesso sem herói")
        }
    }

    private fun afterResolution(res: TurnResolutionResult, turnBefore: Int) {
        val next = res.nextState
        behavior.update(res.events.joinToString("|").toByteArray())
        behavior.update("#${next.phase}:${next.turnNumber}:${next.rhen.hp}:${next.ilsa.hp};".toByteArray())
        if (next.phase == CombatPhase.PLANNING && next.turnNumber != turnBefore + 1) v("SOFTLOCK_TURN_NO_PROGRESS", "turno $turnBefore → ${next.turnNumber}")
        stats.inc("turns.byPhase.${next.phase}")
        for (fail in res.events.filterIsInstance<CombatDomainEvent.ActionFailed>()) {
            stats.inc("real.actionFailed.${fail.reason}")
        }
        for (r in res.events.filterIsInstance<CombatDomainEvent.DoubleResonanceTriggered>()) {
            stats.inc("real.resonance")
            val hit = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().lastOrNull { it.isResonance && it.targetEnemyId == r.targetEnemyId }
            val alive = next.enemies.firstOrNull { it.instanceId == r.targetEnemyId }?.isAlive == true
            if (!r.stunned && res.headlineSummariesPt.any { it.startsWith("Ressonância Dupla!") && it.contains("cancelada por Atordoar") }) {
                f("RESONANCE_HEADLINE_CLAIMS_STUN", "Ressonância em ${r.targetNamePt} sem Atordoar aplicado (alvo vivo depois=$alive, fase=${next.phase}), mas o resumo afirma intenção cancelada")
            }
            val timeline = TurnPlaybackBuilder.buildCauseAndEffectTimeline(res.events, ruleset)
            val shownHp = timeline.filter { it.targetEnemyId == r.targetEnemyId && (it.confirmedEvent is CombatDomainEvent.DoubleResonanceTriggered ||
                (it.confirmedEvent as? CombatDomainEvent.DamageDealtToEnemy)?.isResonance == true) }.sumOf { it.damageToHp }
            if (hit != null && shownHp != hit.hpLost) {
                stats.inc("real.resonance.playbackHpMismatch")
                f("RESONANCE_PLAYBACK_HP_WRONG", "${r.targetNamePt}: reprodução mostra −$shownHp Vida nos passos da Ressonância; Vida realmente perdida ${hit.hpLost} (Guarda ${hit.absorbedByGuard}, excesso ${hit.overkillDamage})")
            }
            if (hit != null && res.contributionSummary.resonanceDamage != hit.hpLost + hit.absorbedByGuard) {
                stats.inc("real.resonance.contributionMismatch")
                f("RESONANCE_CONTRIBUTION_WRONG", "resumo de contribuição resonanceDamage=${res.contributionSummary.resonanceDamage}; golpe real Vida ${hit.hpLost} + Guarda ${hit.absorbedByGuard} (excesso ${hit.overkillDamage})")
            }
        }
        // PT3-4: Elo promotion that failed because the target changed rank — did the plan preview warn?
        val start = res.presentationStartState
        val rankFails = res.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>()
            .filter { it.reason == ActionFailureReason.PROMOTION_TARGET_RANK_INCOMPATIBLE }
        if (start != null && rankFails.isNotEmpty()) {
            val warned = GameEngine.preview(start, start.planIlsa).actionPreviews.any { p -> p.warningsPt.any { it.contains("fundir antes do Elo") } }
            stats.inc("real.eloRankIncompatible.previewWarned=$warned", rankFails.size.toLong())
        }
        // Partner bridge into a hero's own planned stack (ORIGIN_IN_TRANSIT) — duo friction.
        for (fail in res.events.filterIsInstance<CombatDomainEvent.ActionFailed>().filter { it.reason == ActionFailureReason.ORIGIN_IN_TRANSIT }) {
            val partnerBridged = res.events.filterIsInstance<CombatDomainEvent.BridgeTransferred>().any { it.toHero == fail.heroId }
            stats.inc("duo.inTransitFailure.partnerBridgedThisTurn=$partnerBridged")
            if (partnerBridged) f("PARTNER_BRIDGE_LOCKS_PLANNED_CARD", "${fail.heroId} slot ${fail.slotLabel} ${fail.verb} ${fail.originPhysicalCardId}: Ponte do parceiro fundiu na pilha e deixou-a Em trânsito; ação gasta")
        }
        for (b in res.events.filterIsInstance<CombatDomainEvent.BridgeTransferred>()) {
            val receiverFallenAtStart = sim.lastPreTurnCombat!!.hero(b.toHero).isFallen
            if (receiverFallenAtStart) {
                stats.inc("duo.bridgeToFallenPartner")
                f("BRIDGE_SENT_TO_FALLEN_PARTNER", "${b.fromHero} enviou Ponte ${b.memberIds} para ${b.toHero} Caído: cartas presas na mão de quem não age")
            }
        }
        // Playback/timeline must cover every action marker of the turn.
        try {
            TurnPlaybackBuilder.buildCauseAndEffectTimeline(res.events, ruleset)
        } catch (e: Exception) { v("PLAYBACK_CRASH", "${e::class.simpleName}: ${e.message}") }
        // Both heroes standing and nothing at all planned: idle turn.
        val pre = sim.lastPreTurnCombat!!
        val allPass = HeroId.entries.filter { !pre.hero(it).isFallen }.all { h ->
            val p = pre.planFor(h); p.freeMove == null && p.normalizedPaidActions().all { it.verb == ActionVerb.PASS }
        }
        if (allPass) stats.inc("ux.turnsWithNoActionPlanned")
        // Telemetry: career sparks after turn = state career minus Calmaria granted at the opening of T+1.
        val telemetry = sim.report!!.naturalAttempts.first { it.combatId == pre.combatId && it.attemptId == pre.attemptId }
            .heroTurnLogs.filter { it.turnNumber == turnBefore }
        for (t in telemetry) {
            val ts = res.events.indexOfFirst { it is CombatDomainEvent.TurnStarted }
            val calmNext = if (ts == -1) 0 else res.events.subList(ts, res.events.size).filterIsInstance<CombatDomainEvent.SparkGained>().count { it.heroId == t.heroId }
            val expected = next.hero(t.heroId).careerSparksGained - calmNext
            if (t.careerSparksAfterTurn != expected) v("REPORT_CAREER_SPARKS", "${t.heroId} T$turnBefore relatório ${t.careerSparksAfterTurn} estado $expected")
            if (t.heroId == HeroId.RHEN && t.rhenBrasaPctAfterTurn != minOf(30, t.careerSparksAfterTurn * 5)) v("REPORT_BRASA", "${t.rhenBrasaPctAfterTurn}")
        }
    }

    // ---------------------------------------------------------------- save / resume
    private fun maybeSaveAndResume(cmd: DuoCommand) {
        val adv = sim.adventure
        val c = adv.activeCombat
        val category = when {
            cmd is DuoCommand.Vote && adv.duoVoteState.awaitingPassDeviceForVote -> "midVote"
            cmd is DuoCommand.UnlockVote -> "voteUnlocked"
            cmd is DuoCommand.DraftPlan -> if (rng.nextInt(3) == 0) "partialPlan" else null
            cmd is DuoCommand.ConfirmPlan && sim.pendingResult == null -> "firstPlanConfirmed"
            cmd is DuoCommand.ConfirmPlan && sim.pendingResult != null -> "afterResolutionBeforePlayback"
            c?.phase == CombatPhase.AWAITING_EXCESS_DISCARD -> "awaitingExcessDiscard"
            c?.phase == CombatPhase.DEFEAT -> "defeat"
            cmd is DuoCommand.Retry -> "afterRetry"
            c?.phase == CombatPhase.VICTORY -> "victoryPending"
            cmd is DuoCommand.ConfirmVictory -> "afterVictory"
            else -> if (rng.nextInt(10) == 0) "random" else null
        } ?: return
        val json = PlaytestJson.json
        stats.inc("save.$category")
        val advText = json.encodeToString(AdventureState.serializer(), adv)
        val advBack = json.decodeFromString(AdventureState.serializer(), advText)
        if (advBack != adv) v("SAVE_ROUNDTRIP_ADVENTURE", "$category: ${diffHint(adv, advBack)}")
        if (json.encodeToString(AdventureState.serializer(), advBack) != advText) v("SAVE_JSON_UNSTABLE", category)
        val pending = sim.pendingResult
        val pendingBack = pending?.let {
            val t = json.encodeToString(TurnResolutionResult.serializer(), it)
            json.decodeFromString(TurnResolutionResult.serializer(), t).also { b -> if (b != it) v("SAVE_ROUNDTRIP_RESULT", "$category: resultado da resolução mudou ao retomar") }
        }
        val rep = sim.report
        val repBack = rep?.let {
            val t = json.encodeToString(PlaytestReport.serializer(), it)
            json.decodeFromString(PlaytestReport.serializer(), t).also { b -> if (b != it) v("SAVE_ROUNDTRIP_REPORT", category) }
        }
        // Resume from the decoded save (what the app does after process death).
        sim.adventure = advBack
        sim.pendingResult = pendingBack
        sim.report = repBack
        if (c != null && c.phase == CombatPhase.PLANNING && !c.awaitingPassDeviceScreen) {
            val h = c.activePlannerInDuo
            if (!c.hero(h).isFallen && GameEngine.preview(c, c.planFor(h)) != advBack.activeCombat!!.let { cb -> GameEngine.preview(cb, cb.planFor(h)) }) {
                v("SAVE_PREVIEW_CHANGED", "$category: prévia do plano mudou após retomar")
            }
        }
    }

    private fun diffHint(a: AdventureState, b: AdventureState): String {
        val ca = a.activeCombat; val cb = b.activeCombat
        return buildList {
            if (a.copy(activeCombat = null) != b.copy(activeCombat = null)) add("campos da aventura")
            if (ca != null && cb != null) {
                if (ca.rhen != cb.rhen) add("rhen")
                if (ca.ilsa != cb.ilsa) add("ilsa")
                if (ca.enemies != cb.enemies) add("inimigos")
                if (ca.planRhen != cb.planRhen) add("planRhen")
                if (ca.planIlsa != cb.planIlsa) add("planIlsa")
                if (ca.rng != cb.rng) add("rng")
            }
        }.joinToString()
    }

    // ---------------------------------------------------------------- end checks
    private fun checkFinalScene() {
        val adv = sim.adventure
        val victories = adv.combatSummaries.filter { it.victory }
        if (victories.none { it.nodeId == AdventureNodeId.COMBATE_KAEL }) v("END_WITHOUT_KAEL_VICTORY", "encerramento sem vitória sobre Kael")
        if (adv.chosenRoute == null || adv.chosenCampfire == null) v("END_WITHOUT_CHOICES", "rota=${adv.chosenRoute} fogueira=${adv.chosenCampfire}")
        val scene = AdventureEngine.currentValidatedScene(adv)
        val turns = victories.sumOf { it.turnsTaken }
        if (!scene.narrativeTextPt.contains("total de $turns turnos")) v("END_TEXT_TURNS", "texto não traz $turns turnos")
        stats.inc("route.${adv.chosenRoute}")
        stats.inc("campfire.${adv.chosenCampfire}")
        val tie = adv.committedChoices.count { it.tieBrokenByLeader }
        stats.inc("votes.tieBrokenByLeader", tie.toLong())
    }

    private fun checkReport() {
        val report = sim.report ?: return
        stats.inc("report.checks")
        for (att in report.naturalAttempts) {
            val t = attempts["${att.combatId}|${att.attemptId}"]
            if (t == null) { v("REPORT_UNKNOWN_ATTEMPT", "${att.combatId}/${att.attemptId}"); continue }
            val last = t.last
            val enemyLost = last.enemies.sumOf { it.maxHp - it.hp }
            val reported = att.heroTurnLogs.sumOf { it.damageDealtToEnemyHp } + att.sharedTurnDamageLogs.sumOf { it.damageToEnemyHp }
            if (enemyLost != reported) v("REPORT_ENEMY_DAMAGE", "${att.combatId}/${att.attemptId}: Vida perdida pelos inimigos=$enemyLost relatório=$reported")
            for ((h, start) in listOf(HeroId.RHEN to t.startRhen, HeroId.ILSA to t.startIlsa)) {
                val taken = att.heroTurnLogs.filter { it.heroId == h }.sumOf { it.damageTakenHp }
                val actual = start - last.hero(h).hp
                if (taken != actual) v("REPORT_DAMAGE_TAKEN", "${att.attemptId} $h relatório=$taken estado=$actual")
            }
            val label = when (last.phase) { CombatPhase.VICTORY -> "VICTORY"; CombatPhase.DEFEAT -> "DEFEAT"; else -> "IN_PROGRESS" }
            if (att.outcome != label) v("REPORT_OUTCOME", "${att.attemptId} relatório=${att.outcome} estado=$label")
            if (att.heroTurnLogs.size != 2 * t.resolvedTurns) v("REPORT_TURN_LOGS", "${att.attemptId} logs=${att.heroTurnLogs.size} turnos=${t.resolvedTurns}")
            if (att.totalTurns != last.turnNumber) {
                stats.inc("report.totalTurnsStale")
                f("REPORT_TOTAL_TURNS_STALE", "${att.combatId}/${att.attemptId} relatório totalTurns=${att.totalTurns} estado final turno=${last.turnNumber} fase=${last.phase}")
            }
        }
        for (s in sim.adventure.combatSummaries.filter { it.victory }) {
            val att = report.naturalAttempts.firstOrNull { it.combatId == s.combatId && it.attemptId == s.attemptId }
            if (att == null || att.outcome != "VICTORY" || att.totalTurns != s.turnsTaken) v("REPORT_SUMMARY_MISMATCH", "$s vs ${att?.outcome}/${att?.totalTurns}")
        }
        val md = TelemetryRecorder.exportReportAsMarkdownSummary(report)
        if (!md.contains("Partidas Naturais da Aventura (${report.naturalAttempts.size})")) v("REPORT_MARKDOWN", "contagem de tentativas ausente")
        if (report.committedChoices != sim.adventure.committedChoices) v("REPORT_CHOICES", "escolhas do relatório diferem da aventura")
    }

    private fun checkDeterministicReplay() {
        stats.inc("replay.runs")
        val replay = DuoAppSimulator(AdventureEngine.createNewAdventure("adv_$seed", "sess_$seed", seed, GameMode.LOCAL_DUO, config = ruleset))
        for ((i, cmd) in commands.withIndex()) {
            replay.apply(cmd)
            if (replay.adventure != statesAfter[i]) {
                v("DETERMINISM_REPLAY", "comando #$i $cmd divergiu: ${diffHint(statesAfter[i], replay.adventure)}")
                return
            }
        }
        if (replay.report != sim.report) v("DETERMINISM_REPORT", "relatório do replay difere")
        else if (replay.report != null && TelemetryRecorder.exportReportAsJson(replay.report!!) != TelemetryRecorder.exportReportAsJson(sim.report!!)) {
            v("DETERMINISM_REPORT_JSON", "JSON do relatório difere")
        }
        stats.inc("replay.commandsCompared", commands.size.toLong())
    }
}

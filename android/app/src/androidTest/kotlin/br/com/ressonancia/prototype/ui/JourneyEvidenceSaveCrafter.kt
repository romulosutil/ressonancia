package br.com.ressonancia.prototype.ui

import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.prototype.persistence.*
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Development tool, NOT a regression test (0.5.0 evidence): with `-e craft true` it overwrites the REAL save of the installed app with a
 * journey at a chosen step, built through the real director/engine, so the installed app can be screenshotted there. Without the
 * argument it does nothing. Back up files/ressonancia_data first and restore it afterwards (it also writes ressonancia_prefs_v1.json).
 *
 * Arguments: state = scene | pantano | selos | perk | end | fight | deck (0.5.1); act (scene/fight/deck, 0..4); option (fight: the act option to commit);
 * perks (comma separated JourneyPerkId codes); moves (pantano "b:r:c,f:r:c"; selos "r:ring:dir"); hpPercent (fight: enemies' Vida);
 * autoTurn (fight: both plans by the bot, confirmed, so the app resolves and plays the turn on resume); seekPerk (fight: advance whole
 * bot turns until the next one has a PerkTriggered, max 15); seekPhase2 (same, until BossPhase2Entered); seekEvent (same, until an event of
 * that simple class name, e.g. DamageDealtToHero); reduced (true/false).
 */
class JourneyEvidenceSaveCrafter {
    @Test fun craftJourneySave() {
        val args = InstrumentationRegistry.getArguments()
        assumeTrue(args.getString("craft") == "true")
        val state = args.getString("state") ?: "scene"
        val reduced = args.getString("reduced") == "true"
        val perks = (args.getString("perks") ?: "").split(",").filter { it.isNotBlank() }
            .map { code -> JourneyPerkId.entries.first { it.code == code.trim() } }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val real = SaveRepository(File(context.filesDir, "ressonancia_data"))
        val scratchDir = File(context.cacheDir, "craftj-${System.nanoTime()}").apply { mkdirs() }
        val scratchRepo = SaveRepository(scratchDir)
        val vm = RessonanciaViewModel(scratchRepo)
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L)
        val saved = (scratchRepo.load() as SaveLoadOutcome.Loaded).snapshot
        var adv = saved.adventure
        var cmd = 0
        fun atAct(a: AdventureState, act: Int) = a.copy(journey = a.journey!!.copy(actIndex = act, level = act + 1, phase = JourneyPhase.SCENE,
            currentOptionId = null, perks = perks))
        fun commit(a: AdventureState, optionId: String) = AdventureEngine.commitChoice(a, optionId, "craft_c${cmd++}")
        var pending: TurnResolutionResult? = null

        when (state) {
            "scene" -> adv = atAct(adv, (args.getString("act") ?: "0").toInt())
            "pantano", "selos" -> {
                val act = if (state == "pantano") 1 else 3
                adv = commit(atAct(adv, act), if (state == "pantano") "opt_j2_pantano" else "opt_j4_selos")
                check(adv.journey!!.phase == JourneyPhase.PUZZLE) { "not a Prova: ${adv.journey!!.phase}" }
                // "solve:exit[:n]" / "solve:relic[:n]" = the first n moves of the solver's shortest solution (all when n is absent).
                val spec = args.getString("moves") ?: ""
                val moves: List<PuzzleMove> = if (spec.startsWith("solve:")) {
                    val p = spec.split(":")
                    val goal = if (p[1] == "relic") br.com.ressonancia.core.puzzle.SwampSolver.Goal.RELIC_AND_EXIT else br.com.ressonancia.core.puzzle.SwampSolver.Goal.EXIT
                    val all = br.com.ressonancia.core.puzzle.SwampSolver.solve(br.com.ressonancia.core.puzzle.PuzzleRules.swampBoard(adv.journey!!.puzzle!!), goal)!!
                    android.util.Log.i("CRAFTJ", "solution $goal = $all")
                    if (p.size > 2) all.take(p[2].toInt()) else all
                } else spec.split(",").filter { it.isNotBlank() }.map { m ->
                    val p = m.trim().split(":")
                    when (p[0]) {
                        "b" -> PuzzleMove.burn(p[1].toInt(), p[2].toInt())
                        "f" -> PuzzleMove.freeze(p[1].toInt(), p[2].toInt())
                        else -> PuzzleMove.rotate(p[1].toInt(), p[2].toInt())
                    }
                }
                for (move in moves) {
                    val m = move
                    val next = JourneyDirector.puzzleMove(adv, move, "craft_m${cmd++}")
                    check(next != adv) { "illegal move $m" }
                    adv = next
                }
            }
            "perk" -> adv = adv.copy(journey = adv.journey!!.copy(actIndex = 0, level = 2, phase = JourneyPhase.PERK_PICK, perks = perks,
                pendingPerkOffer = listOf(JourneyPerkId.DANO_RHEN, JourneyPerkId.DANO_ILSA, JourneyPerkId.DANO_DUPLA),
                lastLevelUp = LevelUpRecord(2, 10, 8)))
            "end" -> {
                val choices = listOf("opt_j1_vila", "opt_j2_pantano", "opt_j3_descansar", "opt_j4_selos", "opt_j5_kael")
                    .mapIndexed { i, o -> JourneyChoiceRecord(i, o) }
                adv = adv.copy(currentNode = AdventureNodeId.JOURNEY_END, activeCombat = null, journey = adv.journey!!.copy(
                    actIndex = 4, level = 5, phase = JourneyPhase.FINISHED, choices = choices, currentOptionId = "opt_j5_kael",
                    perks = perks.ifEmpty { listOf(JourneyPerkId.DANO_DUPLA, JourneyPerkId.LUZ_FATUA, JourneyPerkId.DANO_ILSA, JourneyPerkId.VIDA_MAXIMA) },
                    provaResults = listOf(
                        ProvaResultRecord(1, PuzzleKind.PANTANO, "pantano_a", PuzzleOutcome.CROSSED_WITH_RELIC, 5),
                        ProvaResultRecord(3, PuzzleKind.SELOS, "selos_a", PuzzleOutcome.SEALS_ALIGNED, 6))))
            }
            // 0.5.1 evidence: stop at the deck screen before the fight of the act.
            "deck" -> {
                adv = commit(atAct(adv, (args.getString("act") ?: "4").toInt()), args.getString("option") ?: "opt_j5_kael")
                var guard = 0
                while (adv.journey!!.phase != JourneyPhase.DECK && guard++ < 6)
                    adv = commit(adv, JourneyDirector.propose(adv).options.first().optionId)
                check(adv.journey!!.phase == JourneyPhase.DECK) { "no deck: ${adv.journey!!.phase}" }
            }
            "fight" -> {
                adv = commit(atAct(adv, (args.getString("act") ?: "4").toInt()), args.getString("option") ?: "opt_j5_kael")
                var guard = 0
                while (adv.journey!!.phase != JourneyPhase.COMBAT && guard++ < 6) {
                    adv = when (adv.journey!!.phase) {
                        JourneyPhase.DECK -> JourneyDirector.confirmDeck(adv, "craft_d${cmd++}")
                        else -> commit(adv, JourneyDirector.propose(adv).options.first().optionId)
                    }
                }
                check(adv.journey!!.phase == JourneyPhase.COMBAT) { "no fight: ${adv.journey!!.phase}" }
                val hpPercent = (args.getString("hpPercent") ?: "100").toInt()
                var combat = adv.activeCombat!!
                combat = combat.copy(enemies = combat.enemies.map { it.copy(hp = (it.maxHp * hpPercent / 100).coerceAtLeast(1)) })
                fun planned(c: CombatState) = c.updatePlan(HeroId.RHEN) { BotPlanner.plan(c, HeroId.RHEN).copy(isConfirmed = true) }
                    .let { c2 -> c2.updatePlan(HeroId.ILSA) { BotPlanner.plan(c2, HeroId.ILSA).copy(isConfirmed = true) } }
                val seekPerk = args.getString("seekPerk") == "true"
                val seekPhase2 = args.getString("seekPhase2") == "true"
                val seekEvent = args.getString("seekEvent")
                if (args.getString("autoTurn") == "true" || seekPerk || seekPhase2 || seekEvent != null) {
                    var turns = 0
                    while (true) {
                        val p = planned(combat)
                        val res = GameEngine.resolveTurn(p, p.planRhen, p.planIlsa, autoDiscardExcessForHeroes = setOf(HeroId.ILSA))
                        val hit = (!seekPerk || res.events.any { it is CombatDomainEvent.PerkTriggered }) &&
                            (!seekPhase2 || res.events.any { it is CombatDomainEvent.BossPhase2Entered }) &&
                            (seekEvent == null || res.events.any { it::class.simpleName == seekEvent })
                        if (hit || turns++ >= 15) { combat = p; pending = res; break }
                        val all = GameEngine.resolveTurn(p, p.planRhen, p.planIlsa, autoDiscardExcessForHeroes = setOf(HeroId.ILSA, HeroId.RHEN))
                        if (all.nextState.phase != CombatPhase.PLANNING) { combat = p; pending = res; break }
                        combat = all.nextState
                    }
                    check(!seekPerk || pending!!.events.any { it is CombatDomainEvent.PerkTriggered }) { "no PerkTriggered within 15 turns" }
                    check(!seekPhase2 || pending!!.events.any { it is CombatDomainEvent.BossPhase2Entered }) { "no phase 2 within 15 turns" }
                }
                adv = adv.copy(activeCombat = combat, rhenHp = combat.rhen.hp, ilsaHp = combat.ilsa.hp)
            }
            else -> error("unknown state $state")
        }
        val snapshot = saved.copy(adventure = adv, pendingAnimationResult = null, lastCompletedTurnResult = null, reducedMotionEnabled = reduced,
            narrationEnabled = true, firstMatchTips = saved.firstMatchTips.copy(adventureId = adv.adventureId, dismissed = true))
        assertTrue(real.saveAtomic(snapshot).isSuccess)
        assertTrue(real.savePreferencesAtomic(real.loadPreferencesOrDefault().copy(reducedMotionEnabled = reduced,
            firstMatchTips = snapshot.firstMatchTips)).isSuccess)
        android.util.Log.i("CRAFTJ", "state=$state phase=${adv.journey?.phase} act=${adv.journey?.actIndex} turn=${adv.activeCombat?.turnNumber} " +
            "perkEvents=${pending?.events?.filterIsInstance<CombatDomainEvent.PerkTriggered>()?.map { it.perkNamePt }} " +
            "phase2=${pending?.events?.any { it is CombatDomainEvent.BossPhase2Entered }} events=${pending?.events?.map { it::class.simpleName }?.distinct()} enemies=${adv.activeCombat?.enemies?.map { "${it.kind}:${it.hp}/${it.maxHp}" }}")
        scratchDir.deleteRecursively()
    }
}

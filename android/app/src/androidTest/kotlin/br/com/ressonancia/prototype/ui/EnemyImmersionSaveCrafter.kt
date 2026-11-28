package br.com.ressonancia.prototype.ui

import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.prototype.persistence.*
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Development tool, NOT a regression test: with `-e craft true` it overwrites the REAL save of the installed app with a combat in a
 * chosen state, so the real app (real frames, real device rendering) can be screenshotted and profiled. Without the argument it does
 * nothing. Back up files/ressonancia_data first and restore it byte for byte afterwards (it also writes ressonancia_prefs_v1.json).
 *
 * Arguments: kinds (KAEL | SENTINELA_ANCESTRAL | SENTINELA_LASCA | ECO_LOBO, comma separated), act (0..4 = journey act, -1 = classic),
 * charge (0..3), special (true: the Juízo / Marco Ancestral is announced), hpPercent (default 100), reduced (true/false).
 */
class EnemyImmersionSaveCrafter {
    @Test fun craftCombatSave() {
        val args = InstrumentationRegistry.getArguments()
        assumeTrue(args.getString("craft") == "true")
        val kinds = (args.getString("kinds") ?: "KAEL").split(",").map { EnemyKind.valueOf(it.trim()) }
        val act = (args.getString("act") ?: "-1").toInt()
        val charge = (args.getString("charge") ?: "0").toInt()
        val special = args.getString("special") == "true"
        val hpPercent = (args.getString("hpPercent") ?: "100").toInt()
        val reduced = args.getString("reduced") == "true"
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val real = SaveRepository(File(context.filesDir, "ressonancia_data"))
        val scratchDir = File(context.cacheDir, "craft-${System.nanoTime()}").apply { mkdirs() }
        val scratchRepo = SaveRepository(scratchDir)
        val vm = RessonanciaViewModel(scratchRepo)
        if (act >= 0) vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L)
        else { vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L); vm.selectNarrativeOptionInSoloOrConfirm("opt_rota_vila") }
        val saved = (scratchRepo.load() as SaveLoadOutcome.Loaded).snapshot
        val setup = GameEngine.setupCombat("craft", "a1", 42L, kinds)
        val enemies = setup.enemies.map { enemy ->
            val hp = (enemy.maxHp * hpPercent / 100).coerceAtLeast(1)
            val intention = if (special && (enemy.kind == EnemyKind.KAEL || enemy.kind == EnemyKind.SENTINELA_ANCESTRAL)) EnemyIntention(
                if (enemy.kind == EnemyKind.KAEL) "kael_juizo" else "sentinela_ancestral_marco",
                if (enemy.kind == EnemyKind.KAEL) "Juízo das Cinzas" else "Marco Ancestral", isSpecial = true,
                targetRule = IntentionTargetRule.HIGHEST_HP_AND_OTHER, damageComponents = listOf(
                    AnnouncedDamageComponent(HeroId.RHEN, 14), AnnouncedDamageComponent(HeroId.ILSA, 8)))
            else enemy.currentIntention
            enemy.copy(hp = hp, charge = if ((enemy.kind == EnemyKind.KAEL || enemy.kind == EnemyKind.SENTINELA_ANCESTRAL)) charge else 0, currentIntention = intention)
        }
        var adventure = saved.adventure.copy(activeCombat = setup.copy(enemies = enemies))
        if (act >= 0) adventure = adventure.copy(journey = adventure.journey!!.copy(actIndex = act, level = act + 1, phase = JourneyPhase.COMBAT))
        val snapshot = saved.copy(adventure = adventure, pendingAnimationResult = null, reducedMotionEnabled = reduced,
            firstMatchTips = saved.firstMatchTips.copy(adventureId = adventure.adventureId, dismissed = true))
        assertTrue(real.saveAtomic(snapshot).isSuccess)
        assertTrue(real.savePreferencesAtomic(real.loadPreferencesOrDefault().copy(reducedMotionEnabled = reduced,
            firstMatchTips = snapshot.firstMatchTips)).isSuccess)
        scratchDir.deleteRecursively()
    }
}

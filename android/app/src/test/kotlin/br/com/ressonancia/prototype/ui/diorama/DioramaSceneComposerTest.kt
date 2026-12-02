package br.com.ressonancia.prototype.ui.diorama

import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.prototype.R
import br.com.ressonancia.prototype.ui.EnemyRole
import br.com.ressonancia.prototype.ui.enemyGroundPose
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DioramaSceneComposerTest {

    @Test
    fun composeIsDeterministicForSameSeedAndVariesAcrossSeeds() {
        val poses = listOf(enemyGroundPose(0, 2), enemyGroundPose(1, 2))
        val first = DioramaSceneComposer.compose(DioramaBiomeId.RUINS, EnemyRole.COMUM, poses, seed = 20261130L)
        val same = DioramaSceneComposer.compose(DioramaBiomeId.RUINS, EnemyRole.COMUM, poses, seed = 20261130L)
        assertEquals(first, same)

        val variants = (1L..24L).map { s ->
            DioramaSceneComposer.compose(DioramaBiomeId.RUINS, EnemyRole.COMUM, poses, seed = s * 7919L)
        }.toSet()
        assertTrue("Expected distinct layouts across seeds, got ${variants.size}", variants.size >= 6)
    }

    @Test
    fun allFiveSpatialGuardrailsHoldAcross100SeedsForOneToThreeEnemiesAndElite() {
        for (seedIndex in 1L..100L) {
            val seed = seedIndex * 1_047_29L + 17L
            for (count in 1..3) {
                val poses = (0 until count).map { enemyGroundPose(it, count) }
                val role = if (count == 1 && seedIndex % 3L == 0L) EnemyRole.ELITE else EnemyRole.COMUM
                val plan = DioramaSceneComposer.compose(DioramaBiomeId.RUINS, role, poses, seed)
                val violations = DioramaSceneComposer.validate(plan, poses)
                assertTrue(
                    "Guardrail violations for seed=$seed count=$count role=$role: $violations",
                    violations.isEmpty()
                )
            }
        }
    }

    @Test
    fun allTemplatesAndMoodsAreReachableAcrossSeeds() {
        val poses = listOf(enemyGroundPose(0, 2), enemyGroundPose(1, 2))
        val plans = (1L..80L).map {
            DioramaSceneComposer.compose(DioramaBiomeId.RUINS, EnemyRole.COMUM, poses, seed = it * 31337L)
        } + (1L..30L).map {
            DioramaSceneComposer.compose(DioramaBiomeId.RUINS, EnemyRole.ELITE, listOf(enemyGroundPose(0, 1)), seed = it * 9973L)
        }

        val templates = plans.map { it.template }.toSet()
        val moods = plans.map { it.mood }.toSet()
        assertEquals(DioramaTemplate.entries.toSet(), templates)
        assertEquals(DioramaMood.entries.toSet(), moods)
    }

    @Test
    fun planForActivatesOnlyForRuinsBackdrops() {
        val ruinsState = GameEngine.setupCombat(
            "ruins-test",
            "a4",
            42L,
            listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO)
        )
        val ruinsPlan = DioramaSceneComposer.planFor(R.drawable.bg_ato4_ruinas_sentinela, ruinsState.enemies, ruinsState.combatId)
        val rastrosPlan = DioramaSceneComposer.planFor(R.drawable.bg_rastros_combat, ruinsState.enemies, ruinsState.combatId)
        assertNotNull(ruinsPlan)
        assertNotNull(rastrosPlan)
        assertEquals(ruinsPlan, rastrosPlan)
        assertNotEquals(0L, ruinsPlan!!.seed)

        assertNull(DioramaSceneComposer.planFor(R.drawable.bg_vila_combat, ruinsState.enemies, ruinsState.combatId))
        assertNull(DioramaSceneComposer.planFor(R.drawable.bg_kael_arena_v2, ruinsState.enemies, ruinsState.combatId))
    }

    @Test
    fun altarSanctumPlacesColdBraziersSymmetricallyInRuins() {
        val poses = listOf(enemyGroundPose(0, 1))
        val altarPlans = (1L..40L).mapNotNull { i ->
            DioramaSceneComposer.compose(DioramaBiomeId.RUINS, EnemyRole.ELITE, poses, seed = i * 7919L)
                .takeIf { it.template == DioramaTemplate.ALTAR_SANCTUM }
        }
        assertTrue("Expected ALTAR_SANCTUM plans", altarPlans.isNotEmpty())
        assertTrue(
            "Expected braziers placed in ALTAR_SANCTUM",
            altarPlans.all { plan -> plan.midProps.count { it.partId == DioramaRuinsCatalogue.propBrazierCold.id } == 2 }
        )
    }
}

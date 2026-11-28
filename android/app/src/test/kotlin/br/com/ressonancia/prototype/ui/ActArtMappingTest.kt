package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.prototype.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 0.3.3: art per journey act (scene, merchant, combat) and the Sentinela Ancestral sprite. Presentation only, no rules. */
class ActArtMappingTest {
    private val assets = SolvarraVisualAssets
    private val acts = JourneyCatalogue.world1.acts

    @Test
    fun acts2to4UseTheirOwnBackdropForSceneAndCombat() {
        val expected = mapOf(
            1 to R.drawable.bg_ato2_estrada_brasas,
            2 to R.drawable.bg_ato3_acampamento,
            3 to R.drawable.bg_ato4_ruinas_sentinela
        )
        expected.forEach { (index, res) ->
            val sceneId = acts[index].sceneId
            assertEquals("cena do ato ${index + 1}", res, assets.journeySceneBackgroundRes(sceneId))
            assertEquals("luta do ato ${index + 1}", res, assets.combatBackdropRes(emptyList(), sceneId))
        }
    }

    @Test
    fun acts1And5AndClassicAdventuresKeepTheirImages() {
        assertEquals(assets.homeBackgroundRes, assets.journeySceneBackgroundRes(acts[0].sceneId))
        assertEquals(R.drawable.bg_kael_arena_v2, assets.journeySceneBackgroundRes(acts[4].sceneId))
        // Combat of acts 1 and 5 and of classic adventures (no scene id) still follow the enemies.
        listOf(null, acts[0].sceneId, acts[4].sceneId).forEach {
            assertEquals(assets.combatBackgroundRes(emptyList()), assets.combatBackdropRes(emptyList(), it))
        }
        assertEquals(R.drawable.bg_vila_combat, assets.combatBackdropRes(emptyList(), null))
    }

    @Test
    fun sentinelaAncestralHasItsOwnArtAndTheLascaKeepsItsOwn() {
        assertEquals(R.drawable.sprite_sentinela_ancestral, assets.enemySpriteRes(EnemyKind.SENTINELA_ANCESTRAL))
        assertEquals(R.drawable.enemy_sentinela_ancestral_portrait, assets.enemyPortraitRes(EnemyKind.SENTINELA_ANCESTRAL))
        // 0.5 (lote 5), on purpose: the Lasca rests on the v2 painting its new wind-up pose was made from (was the 0.1.10 repaint).
        assertEquals(R.drawable.sprite_sentinela_v2, assets.enemySpriteRes(EnemyKind.SENTINELA_LASCA))
        assertEquals(R.drawable.enemy_sentinela_lasca, assets.enemyPortraitRes(EnemyKind.SENTINELA_LASCA))
        assertNotEquals(assets.enemySpriteRes(EnemyKind.SENTINELA_LASCA), assets.enemySpriteRes(EnemyKind.SENTINELA_ANCESTRAL))
    }

    @Test
    fun blockSpritesScaleByKindAndTheWholePaintingWolfAndTheBossFillTheArena() {
        // 0.4.0 W12, on purpose: the wolf was pinned at 1.0 when it was a 7-piece rig; as a whole painting it read as too small, so it now stands 1.25x (and the Lasca, which must stay the bigger of the two, 1.3x instead of 1.1x).
        assertEquals(1.25f, enemyDisplayScale(EnemyKind.ECO_LOBO), 0f)
        assertTrue(enemyDisplayScale(EnemyKind.KAEL) > enemyDisplayScale(EnemyKind.SENTINELA_ANCESTRAL))
        // The elite is the biggest non-boss figure, the Lasca golem is taller than a wolf but smaller than the elite.
        assertTrue(enemyDisplayScale(EnemyKind.SENTINELA_LASCA) > enemyDisplayScale(EnemyKind.ECO_LOBO))
        assertTrue(enemyDisplayScale(EnemyKind.SENTINELA_ANCESTRAL) > enemyDisplayScale(EnemyKind.SENTINELA_LASCA))
    }

    @Test
    fun actAndOlderCombatArtReachTheHandAndOtherArtKeepsTheOldFraction() {
        listOf(R.drawable.bg_ato2_estrada_brasas, R.drawable.bg_ato3_acampamento, R.drawable.bg_ato4_ruinas_sentinela,
            R.drawable.bg_kael_arena_v2, R.drawable.bg_vila_combat, R.drawable.bg_rastros_combat).forEach {
            assertTrue(assets.combatGroundFraction(it) < .79f)
        }
        assertEquals(.79f, assets.combatGroundFraction(R.drawable.bg_tavern_heroes), 0f)
    }
}

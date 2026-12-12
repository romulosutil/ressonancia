package br.com.ressonancia.prototype.ui

import androidx.compose.ui.graphics.luminance
import br.com.ressonancia.core.model.CardRank
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class CardRankVisualDistinctionTest {
    @Test fun bronzeSilverAndGoldHaveDistinctFiltersRimsAndThemeTokens() {
        val bronzeFilter = paintedRankFilter(CardRank.BRONZE)
        val silverFilter = paintedRankFilter(CardRank.SILVER)
        val goldFilter = paintedRankFilter(CardRank.GOLD)

        assertNotEquals(bronzeFilter, goldFilter)
        assertNotEquals(bronzeFilter, silverFilter)
        assertNotEquals(silverFilter, goldFilter)

        val bronzeRim = rankRimColor(CardRank.BRONZE)
        val silverRim = rankRimColor(CardRank.SILVER)
        val goldRim = rankRimColor(CardRank.GOLD)

        assertNotEquals(bronzeRim, goldRim)
        assertNotEquals(bronzeRim, silverRim)
        assertNotEquals(silverRim, goldRim)

        // Gold must be clearly brighter than Bronze so the player spots it immediately on the fan.
        assertTrue(
            "Gold rim luminance (${goldRim.luminance()}) must substantially exceed Bronze (${bronzeRim.luminance()})",
            goldRim.luminance() - bronzeRim.luminance() > 0.35f
        )
        assertTrue(
            "Theme gold (${SolvarraVisualTheme.gold.luminance()}) must clearly exceed theme bronze (${SolvarraVisualTheme.bronze.luminance()})",
            SolvarraVisualTheme.gold.luminance() - SolvarraVisualTheme.bronze.luminance() > 0.35f
        )
        // Silver must remain cooler (higher blue relative to red) than Bronze and Gold.
        assertTrue(silverRim.blue >= silverRim.red)
        assertTrue(abs(goldRim.red - goldRim.blue) > 0.4f)
    }

    @Test fun paintedAndRimRankFiltersReturnCachedInstancesPerRank() {
        for (rank in CardRank.entries) {
            assertSame(
                "paintedRankFilter($rank) must return the same cached instance",
                paintedRankFilter(rank),
                paintedRankFilter(rank)
            )
            assertSame(
                "rankRimColorFilter($rank) must return the same cached instance",
                rankRimColorFilter(rank),
                rankRimColorFilter(rank)
            )
        }

        val bronzeRimFilter = rankRimColorFilter(CardRank.BRONZE)
        val silverRimFilter = rankRimColorFilter(CardRank.SILVER)
        val goldRimFilter = rankRimColorFilter(CardRank.GOLD)

        assertNotEquals(bronzeRimFilter, silverRimFilter)
        assertNotEquals(bronzeRimFilter, goldRimFilter)
        assertNotEquals(silverRimFilter, goldRimFilter)
    }
}

package br.com.ressonancia.prototype

import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.prototype.economy.ProfileEconomy
import br.com.ressonancia.prototype.economy.ShopPricing
import br.com.ressonancia.prototype.persistence.CollectionRepository
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * P3 (Etapa 4, passo 0): as conquistas avulsas têm um id só. O que o app paga ([ShopPricing] + [ProfileEconomy.grantAchievement]) é
 * exatamente o que o catálogo do core conta em P ([AchievementCatalogue], chaves `oneoff:`), com a mesma chave e o mesmo valor.
 */
class ShopPricingIdsTest {
    @get:Rule val folders = TemporaryFolder()

    private val appIds = listOf(ShopPricing.ACHIEVEMENT_FIRST_KAEL_VICTORY, ShopPricing.ACHIEVEMENT_FIRST_UNISON)

    @Test fun `the app one-off ids are the catalogue ones`() {
        assertEquals(AchievementCatalogue.ONEOFF_FIRST_KAEL_VICTORY, ShopPricing.ACHIEVEMENT_FIRST_KAEL_VICTORY)
        assertEquals(AchievementCatalogue.ONEOFF_FIRST_UNISON, ShopPricing.ACHIEVEMENT_FIRST_UNISON)
        // Nenhuma conquista avulsa só de um lado: as chaves `oneoff:` do catálogo são as do app, nem mais nem menos.
        val catalogueKeys = AchievementCatalogue.presente.map { it.key }.filter { it.startsWith(AchievementCatalogue.ONEOFF_PREFIX) }
        assertEquals(catalogueKeys.sorted(), appIds.map { AchievementCatalogue.ONEOFF_PREFIX + it }.sorted())
    }

    @Test fun `granting a one-off writes the catalogue key with the catalogue amount`() {
        val repo = CollectionRepository(folders.newFolder("oneoff"))
        val economy = ProfileEconomy(repo, repo.load().profile)
        for (id in appIds) {
            val achievement = AchievementCatalogue.presente.single { it.key == AchievementCatalogue.ONEOFF_PREFIX + id }
            assertEquals(achievement.amount, economy.grantAchievement(id).granted)
            assertEquals(1, economy.profile.ledger.count { it.entryId == achievement.key && it.amount == achievement.amount })
        }
    }
}

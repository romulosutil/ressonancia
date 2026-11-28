package br.com.ressonancia.prototype.persistence

import br.com.ressonancia.core.model.*
import kotlinx.serialization.Serializable

/** Local, earned records. Never changes combat power or grants commercial rights. */
enum class VictoryAchievement(val titlePt: String, val descriptionPt: String) {
    VILA_PROTEGIDA("Vila protegida", "Vençam os Eco-Lobos na rota da vila."),
    RASTROS_REVELADOS("Rastros revelados", "Vençam o encontro da rota dos rastros."),
    KAEL_DERROTADO("Cinzas superadas", "Derrotem Kael e abram seu registro no bestiário."),
    SELO_VILA("Selo da Vila", "Concluam a aventura depois de proteger a vila."),
    SELO_RASTROS("Selo dos Rastros", "Concluam a aventura depois de seguir os rastros."),
    EM_UNISSONO("Em uníssono", "Vençam uma luta em que a dupla realizou Ressonância.")
}

@Serializable
data class VictoryProgress(
    val confirmedVictoryIds: Set<String> = emptySet(),
    val unlockedAchievementIds: Set<String> = emptySet(),
    val lastVictoryId: String? = null,
    val lastUnlockedAchievementIds: Set<String> = emptySet()
) {
    val victories: Int get() = confirmedVictoryIds.size
    val achievements: List<VictoryAchievement> get() = VictoryAchievement.entries.filter { it.name in unlockedAchievementIds }
    val lastAchievements: List<VictoryAchievement> get() = VictoryAchievement.entries.filter { it.name in lastUnlockedAchievementIds }
    val kaelBestiaryUnlocked: Boolean get() = VictoryAchievement.KAEL_DERROTADO.name in unlockedAchievementIds

    fun nextGoalPt(adventure: AdventureState? = null): String {
        if (adventure?.currentNode in setOf(AdventureNodeId.ENCONTRO_ROTA, AdventureNodeId.FOGUEIRA, AdventureNodeId.PORTAO_DE_CINZAS)) {
            val route = adventure?.chosenRoute
            val seal = if (route == RouteChoice.RASTROS) VictoryAchievement.SELO_RASTROS else VictoryAchievement.SELO_VILA
            if (route != null && seal.name !in unlockedAchievementIds) {
                return "Próximo selo: vençam Kael pela rota ${if (route == RouteChoice.RASTROS) "dos rastros" else "da vila"}."
            }
        }
        return when {
        VictoryAchievement.SELO_VILA.name !in unlockedAchievementIds -> "Próximo selo: vençam Kael pela rota da vila."
        VictoryAchievement.SELO_RASTROS.name !in unlockedAchievementIds -> "Próximo selo: descubram a rota dos rastros e vençam Kael."
        VictoryAchievement.EM_UNISSONO.name !in unlockedAchievementIds -> "Próximo feito: vençam uma luta com Ressonância Dupla."
        else -> "Os dois caminhos estão no diário. Experimentem o outro herói ou joguem em dupla local."
        }
    }

    /** Award in the same snapshot commit as the confirmed result, before playback. */
    fun recordConfirmedVictory(adventure: AdventureState): VictoryProgress {
        val combat = adventure.activeCombat ?: return this
        if (combat.isReferenceScenario || adventure.adventureId.startsWith("ref_adv_") || combat.phase != CombatPhase.VICTORY) return this
        val victoryId = "${combat.combatId}:${combat.attemptId}"
        if (victoryId in confirmedVictoryIds) return this
        val earned = buildSet {
            if (adventure.currentNode == AdventureNodeId.ENCONTRO_ROTA) {
                when (adventure.chosenRoute) {
                    RouteChoice.VILA -> add(VictoryAchievement.VILA_PROTEGIDA.name)
                    RouteChoice.RASTROS -> add(VictoryAchievement.RASTROS_REVELADOS.name)
                    null -> Unit
                }
            }
            if (adventure.currentNode == AdventureNodeId.COMBATE_KAEL) {
                add(VictoryAchievement.KAEL_DERROTADO.name)
                when (adventure.chosenRoute) {
                    RouteChoice.VILA -> add(VictoryAchievement.SELO_VILA.name)
                    RouteChoice.RASTROS -> add(VictoryAchievement.SELO_RASTROS.name)
                    null -> Unit
                }
            }
            // Journey (0.3.0): beating Kael in any journey opens his bestiary entry. The route seals belong to the classic adventure.
            if (adventure.journey != null && combat.enemies.any { it.kind == EnemyKind.KAEL }) add(VictoryAchievement.KAEL_DERROTADO.name)
            if (combat.resonanceTriggeredThisCombat) add(VictoryAchievement.EM_UNISSONO.name)
        }
        return copy(
            confirmedVictoryIds = confirmedVictoryIds + victoryId,
            unlockedAchievementIds = unlockedAchievementIds + earned,
            lastVictoryId = victoryId,
            lastUnlockedAchievementIds = earned - unlockedAchievementIds
        )
    }
}

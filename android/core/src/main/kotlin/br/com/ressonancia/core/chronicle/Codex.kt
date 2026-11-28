package br.com.ressonancia.core.chronicle

import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.SiteCatalogue
import br.com.ressonancia.core.model.AdventureState

/** Pure derivations of the codex (eras-e-economia §4) from a journey: what it showed that pays nothing. Nothing here changes a state. */
object CodexRules {
    /**
     * The codex keys journey [adventure] has already seen that pay no Diamantes (B4.3): the `SCENE` key of every echo variant of an act
     * whose choice was confirmed ([EchoRules.seenSceneKeys]), the visit mark of the site of each such act ([visitedSiteKeys]) and, when the
     * journey's era pays nothing ([AchievementCatalogue.paysIn] false: Voltéria in pilot), the `FIGHT`/`BONUS`/`ENDING` key of each reward
     * event it recorded (a confirmed victory, a finished act, the end). Echo scenes first, then the visits, then the reward keys, no repeats
     * (the profile keeps them sorted). Derived only from the saved journey, so the app can write it after every step, on resume or on a
     * reload, idempotently; remote journeys never call it.
     */
    fun seenKeys(adventure: AdventureState): List<String> {
        val j = adventure.journey ?: return emptyList()
        val definition = JourneyCatalogue.definitionOrNull(j.definitionId) ?: return emptyList()
        val unpaid = if (AchievementCatalogue.paysIn(definition)) emptyList()
        else j.rewardEvents.mapNotNull { AchievementCatalogue.keyFor(it, definition)?.key }
        return (EchoRules.seenSceneKeys(adventure) + visitedSiteKeys(adventure) + unpaid).distinct()
    }

    /**
     * The visit marks ([AchievementCatalogue.visitKeyOf]) of the sites journey [adventure] has passed by: the site of each act whose choice
     * was confirmed (the record only exists after the confirmation, so a scene still on screen is not a visit), in the order of the choices,
     * no repeats. An act outside the codex (the Presente's camp) or an era without visit marks adds nothing.
     */
    fun visitedSiteKeys(adventure: AdventureState): List<String> {
        val j = adventure.journey ?: return emptyList()
        val definition = JourneyCatalogue.definitionOrNull(j.definitionId) ?: return emptyList()
        return j.choices.map { it.actIndex }.distinct().filter { it in definition.acts.indices }.mapNotNull { i ->
            val eraId = definition.eraIdOf(i)
            SiteCatalogue.siteOfScene(eraId, definition.act(i).sceneId)?.let { AchievementCatalogue.visitKeyOf(eraId, it.id) }
        }.distinct()
    }
}

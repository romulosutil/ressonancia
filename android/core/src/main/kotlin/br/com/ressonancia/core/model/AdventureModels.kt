@file:OptIn(ExperimentalSerializationApi::class)

package br.com.ressonancia.core.model

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@Serializable
enum class AdventureNodeId(val code: String, val titlePt: String) {
    TAVERNA_DO_ELO("taverna_do_elo", "Taverna do Elo"),
    ENCONTRO_ROTA("encontro_rota", "Encontro da Rota"),
    FOGUEIRA("fogueira", "Fogueira na Clareira"),
    PORTAO_DE_CINZAS("portao_de_cinzas", "Portão de Cinzas"),
    COMBATE_KAEL("combate_kael", "Kael, General das Cinzas"),
    ENCERRAMENTO("encerramento", "Encerramento do Arco"),

    // 0.3.0 journey (ruleset 5.0-J.1). The graph is data (JourneyDefinition); these three only tell the UI which family of screen to open.
    // The exact step lives in AdventureState.journey.phase (scene, loan, merchant, deck, perk).
    /** Any non-combat journey step: act scene, loan pick, merchant, deck pending, perk pick. See [JourneyPhase]. */
    JOURNEY_SCENE("journey_scene", "Jornada"),
    /** A journey fight is in progress (activeCombat != null). */
    JOURNEY_COMBAT("journey_combat", "Combate da jornada"),
    /** The journey is over (victory over the last act). */
    JOURNEY_END("journey_end", "Fim da jornada")
}

@Serializable
data class SceneOptionProposal(
    val optionId: String,
    val labelPt: String,
    val narrativeDescriptionPt: String,
    val mechanicalConsequencePt: String,
    val effectId: String
)

@Serializable
data class EncounterProposal(
    val encounterId: String,
    val enemies: List<EnemyKind>
)

@Serializable
data class SceneProposal(
    val sceneId: AdventureNodeId,
    val titlePt: String,
    val narrativeTextPt: String,
    val isPreparedScene: Boolean = true,
    val options: List<SceneOptionProposal> = emptyList(),
    val encounterProposal: EncounterProposal? = null
)

@Serializable
data class ValidatedScene(
    val sceneId: AdventureNodeId,
    val titlePt: String,
    val narrativeTextPt: String,
    val sourceBadgePt: String = "Aventura de teste com cenas preparadas",
    val options: List<SceneOptionProposal> = emptyList(),
    val encounterProposal: EncounterProposal? = null
)

@Serializable
data class CommittedChoiceRecord(
    val commitId: String,
    val sceneId: AdventureNodeId,
    val chosenOptionId: String,
    val chosenEffectId: String,
    val rhenVoteOptionId: String? = null,
    val ilsaVoteOptionId: String? = null,
    val narrativeLeader: HeroId,
    val tieBrokenByLeader: Boolean = false
)

@Serializable
data class CombatResultSummary(
    val combatId: String,
    val attemptId: String,
    val nodeId: AdventureNodeId,
    val victory: Boolean,
    val turnsTaken: Int,
    val rhenEndHp: Int,
    val ilsaEndHp: Int
)

@Serializable
data class DuoNarrativeVoteState(
    val currentVoter: HeroId = HeroId.ILSA,
    val awaitingPassDeviceForVote: Boolean = false,
    val rhenVoteOptionId: String? = null,
    val ilsaVoteOptionId: String? = null
)

@Serializable
data class AdventureState(
    val rulesetVersion: String,
    val contentVersion: String,
    val adventureId: String,
    val sessionId: String,
    val seed: Long,
    val rng: DeterministicRngSnapshot,
    val mode: GameMode,
    val humanHero: HeroId = HeroId.RHEN, // used in SOLO_BOT
    val currentNode: AdventureNodeId = AdventureNodeId.TAVERNA_DO_ELO,
    val narrativeLeader: HeroId = HeroId.ILSA, // Ilsa leads the first choice; alternates after each completed choice
    val duoVoteState: DuoNarrativeVoteState = DuoNarrativeVoteState(currentVoter = HeroId.ILSA),
    val rhenHp: Int = 80,
    val rhenMaxHp: Int = 80,
    val ilsaHp: Int = 60,
    val ilsaMaxHp: Int = 60,
    val chosenRoute: RouteChoice? = null,
    val chosenCampfire: CampfireChoice? = null,
    val bridgeBonusDamageFixed: Int = 0,
    val committedChoices: List<CommittedChoiceRecord> = emptyList(),
    val combatSummaries: List<CombatResultSummary> = emptyList(),
    val activeCombat: CombatState? = null,
    val attemptCounter: Int = 1,
    val confirmedCommandIds: Set<String> = emptySet(),
    val resumeSummaryTextPt: String = "A dupla aguarda na Taverna do Elo.",
    /**
     * 0.3.0 journey (5.0-J.1). null for every T.1/T.2 adventure; [EncodeDefault] NEVER keeps it out of their serialized form, so
     * saves, remote rooms and the digest goldens are byte-identical to before this field existed.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val journey: JourneyState? = null
)

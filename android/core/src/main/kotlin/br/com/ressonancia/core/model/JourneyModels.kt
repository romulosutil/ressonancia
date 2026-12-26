@file:OptIn(ExperimentalSerializationApi::class)

package br.com.ressonancia.core.model

import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.collection.CombatGrade
import br.com.ressonancia.core.content.VictoryRewardKind
import br.com.ressonancia.core.narrator.NarratorDecisionRecord
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

/**
 * Where a journey adventure (ruleset 5.0-J.1) is, inside the act. The UI picks the screen from this; the matching
 * [AdventureNodeId] is JOURNEY_SCENE for every non-combat step, JOURNEY_COMBAT while [AdventureState.activeCombat] is set and
 * JOURNEY_END at the end.
 */
@Serializable
enum class JourneyPhase {
    /** The scene of the act: 1-3 options with their consequence shown before the confirmation. */
    SCENE,
    /**
     * 0.5.0 Prova (offline journeys only, [JourneyState.provasEnabled]): a short deterministic puzzle ([JourneyState.puzzle]). The UI
     * drives it with JourneyDirector.puzzleMove / puzzleUndo / puzzleReset / puzzleFinish and draws JourneyDirector.currentPuzzle.
     */
    PUZZLE,
    /** Pick 1 of [JourneyState.pendingLoanCandidates] to borrow until the end of the journey. */
    LOAN_PICK,
    /** The merchant of the act: the app opens the shop, then confirms "continuar". */
    MERCHANT,
    /** Deck pending: both heroes' decks are pre-filled; confirm (or change them) before the fight starts. */
    DECK,
    /** The fight of the act. */
    COMBAT,
    /**
     * B5.9 (D6, eras with [br.com.ressonancia.core.content.Era.postFightLoans]: Voltéria): after a confirmed victory in a fight that is not
     * the journey's last, each hero picks 1 of the cards of [JourneyState.pendingPostFightLoans] (Rhen first, then Ilsa), loaned until the
     * end of the journey. Each pick is confirmed by the player of that hero, with no vote; the bot's hero picks by itself in solo.
     */
    POST_FIGHT_LOAN_PICK,
    /** After the level-up: pick 1 of [JourneyState.pendingPerkOffer]. */
    PERK_PICK,
    /** Victory over the last act. [JourneyState.rewardEvents] holds everything the profile still has to receive. */
    FINISHED
}

/**
 * Blessings of the journey (jornada-0.3.0 section 2; identities in provas-e-bencaos-0.5 section 3). Numbers:
 * [br.com.ressonancia.core.content.JourneyBalance]. The saved [code] never changes. [offered] = false keeps a blessing out of the
 * level-up draw (relics are only won, ex.: [LUZ_FATUA] from the swamp Prova).
 */
@Serializable
enum class JourneyPerkId(val code: String, val offered: Boolean = true) {
    DANO_RHEN("dano_rhen"),
    DANO_ILSA("dano_ilsa"),
    DANO_DUPLA("dano_dupla"),
    VIDA_MAXIMA("vida_maxima"),
    PONTE_FORTE("ponte_forte"),
    ESTILHACAR_FORTE("estilhacar_forte"),
    CENTELHA_INICIAL("centelha_inicial"),
    GUARDA_INICIAL("guarda_inicial"),
    ELO_BRONZE("elo_bronze"),
    /** Duo: when Ilsa freezes a target, Rhen's next Attack on it deals extra damage. */
    DUPLA_GELO_E_BRASA("dupla_gelo_e_brasa"),
    /** Duo: a Ponte received gives the receiver Guarda. */
    DUPLA_PONTE_PROTETORA("dupla_ponte_protetora"),
    /** Relic of the swamp Prova (0.5.0, never offered): once per journey, the first hero who would fall stays at 1 Vida. */
    LUZ_FATUA("luz_fatua", offered = false)
}

@Serializable
data class JourneyChoiceRecord(val actIndex: Int, val optionId: String)

/**
 * A confirmed win (or journey completion) the profile may be paid for. Append-only in [JourneyState.rewardEvents]; the app applies the
 * list with [br.com.ressonancia.core.collection.PlayerCollection.applyRewardEvents], which pays the achievement the event maps to
 * ([br.com.ressonancia.core.content.AchievementCatalogue.keyFor]) once per profile, so reading the list again (resume, retry, replay,
 * another journey by the same route) never pays twice. The id never depends on the attempt number.
 */
@Serializable
data class JourneyRewardEvent(val victoryId: String, val kind: VictoryRewardKind)

@Serializable
data class LevelUpRecord(val newLevel: Int, val rhenHpGain: Int, val ilsaHpGain: Int)

/** B5.9: the post-fight loan offer of one hero ([JourneyState.pendingPostFightLoans]): 1 or 2 of the era's cards of [hero]. */
@Serializable
data class PostFightLoanOffer(val hero: HeroId, val candidates: List<CardAbilityId>)

/**
 * State of a journey (jornada-0.3.0). Lives in [AdventureState.journey] (null in T.1/T.2). Pure data: the rules are in
 * [br.com.ressonancia.core.adventure.JourneyDirector]; the numbers in [br.com.ressonancia.core.content.JourneyBalance].
 */
@Serializable
data class JourneyState(
    val definitionId: String,
    /** 0-based index of the current act. The group level of the act is actIndex + 1. */
    val actIndex: Int = 0,
    /** Group level (= number of the act in progress; raised when an act is completed). */
    val level: Int = 1,
    val phase: JourneyPhase = JourneyPhase.SCENE,
    val perks: List<JourneyPerkId> = emptyList(),
    val pendingPerkOffer: List<JourneyPerkId> = emptyList(),
    val pendingLoanCandidates: List<CardAbilityId> = emptyList(),
    /** Cards borrowed until the end of the journey (never persisted in the collection). */
    val loaned: Map<HeroId, List<CardAbilityId>> = emptyMap(),
    /** Deck each hero played with last (and plays next unless changed): 3 abilities, the Pontes are implicit. */
    val decks: Map<HeroId, List<CardAbilityId>> = emptyMap(),
    /** Cards unlocked in the collection, as the caller last told us (for loan filtering and deck validation). Base cards are implicit. */
    val owned: Map<HeroId, Set<CardAbilityId>> = emptyMap(),
    val choices: List<JourneyChoiceRecord> = emptyList(),
    /** Option picked in the current act (its fight, rewards and consequences are read from the definition). */
    val currentOptionId: String? = null,
    /** Sum of the route deltas of Kael's opening Carga (rastros -1, ravinas +1). */
    val kaelChargeDelta: Int = 0,
    /** Fixed damage on Ponte Flamejante cards from "Preparar a Ponte" (perks come on top). */
    val restBridgeBonus: Int = 0,
    val merchantPending: Boolean = false,
    val lastLevelUp: LevelUpRecord? = null,
    val rewardEvents: List<JourneyRewardEvent> = emptyList(),
    /**
     * 0.5.0: offline journeys (solo with bot, duo on one device) have Provas. False for remote rooms and every save made before
     * 0.5.0, which keep the 0.3.0 options and consequences; [EncodeDefault] NEVER keeps it (and the two fields below) out of their
     * serialized form, so those saves, rooms and digests are byte-identical.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val provasEnabled: Boolean = false,
    /** The Prova of the current act (layout + moves applied + outcome once finished). Cleared when the next act starts. */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val puzzle: PuzzleState? = null,
    /** Every finished Prova of the journey (for the report). */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val provaResults: List<ProvaResultRecord> = emptyList(),
    /**
     * "Luz-fátua" is once per journey: true after a confirmed victory in which it saved a hero. A lost attempt that is retried is
     * discarded with everything else of that attempt ("Repetir com Vida cheia" restarts the fight), so it does not spend the relic.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val lastStandSpent: Boolean = false,
    /**
     * Ponte da dupla (D, eras-e-economia §2.6): the one Ponte both decks carry (3 copies each) in every fight of this journey. The default
     * is the base Ponte; [EncodeDefault] NEVER keeps it out of the serialized form while it is the default, so every J.1 save, remote room
     * and digest stays byte-identical, and a save written before this field loads with the base Ponte.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val bridgeAbility: CardAbilityId = CardAbilityId.PONTE_FLAMEJANTE,
    /**
     * Crônica (eras-e-economia §4, B): the copy of the profile's Crônica frozen when the journey started (outcomes only). A Crônica changed
     * elsewhere (another journey, "Reescrever a Crônica") never reaches a journey in progress, and the report replays with this copy.
     * Nothing in the engine reads it yet. The default is the empty Crônica; [EncodeDefault] NEVER keeps it out of the serialized form while
     * empty, so every J.1/J.2 save without pivots, remote room and digest stays byte-identical, and a save written before this field loads
     * with the empty one.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val chronicleSnapshot: Chronicle = Chronicle(),
    /**
     * B5.9: the post-fight loan still to be picked, one entry per hero in pick order (Rhen, then Ilsa; a hero with no candidate has no
     * entry). The head is the hero of the turn of [JourneyPhase.POST_FIGHT_LOAN_PICK]. Empty outside that step; [EncodeDefault] NEVER
     * keeps it out of every save, room and digest while empty, so a save of the Presente is byte-identical and the pick survives save/load.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val pendingPostFightLoans: List<PostFightLoanOffer> = emptyList(),
    /**
     * B5.10: Pontes lent to the pair until the end of the journey ("Calibrar a Ponte" in Voltéria lends the Alvorada Dupla). The deck screen
     * may pick one as the Ponte da dupla; the stored [bridgeAbility] never changes by itself. Never persisted in the collection.
     * [EncodeDefault] NEVER: empty in every journey without the loan, so their saves and digests keep their exact bytes.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val loanedBridges: List<CardAbilityId> = emptyList(),
    /**
     * Etapa 7 (B7.8): every decision of the Narrador of this journey, in the order it was made (each act's scene, then its blessing offer),
     * written by the engine in the transition that enters the act or opens the offer, before anything reads it. The fight, the Prova and
     * the offer read it from here. Never sent over the wire (the remote journey view lists its fields). [EncodeDefault] NEVER: empty in
     * every save made before Etapa 7, which loads unchanged (its current act is read from the [br.com.ressonancia.core.narrator.OfflineNarrator]
     * recomputed, identical; the first record is the next decision).
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val narratorDecisions: List<NarratorDecisionRecord> = emptyList(),
    /** Grau da Escada da Fenda (0 = Jornada Padrão, 1..10 = Ascensão). */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val riftLevel: Int = 0,
    /** Chama do Elo: vitórias limpas seguidas na jornada (zera ao repetir luta). */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val eloStreak: Int = 0,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val retriesUsedInRun: Int = 0,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val retriesUsedInCurrentFight: Int = 0,
    /** Cicatrizes acumuladas por retry em Fendas >= 3 (−15% HP máx. por pilha, piso 50%). */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val scarStacks: Int = 0,
    /** Pote da Jornada: 50% das Cinzas dos Atos 1–2 retidas até fechar o Ato 5 (anti-farm). */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val emberPot: Int = 0,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val lastCombatGrade: CombatGrade? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val lastCombatEmbersEarned: Int = 0,
    /** Carta em Teste desta jornada (1 técnica elegível emprestada até o fim da run). */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val trialCardId: CardAbilityId? = null,
    /** Liga Nota S/A/B/C, Chama do Elo, Pote da Jornada e custos de retry (false em saves/goldens/remoto legados). */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val metaRewardsEnabled: Boolean = false
) {
    fun loanedFor(heroId: HeroId): List<CardAbilityId> = loaned[heroId] ?: emptyList()

    fun hasPerk(perk: JourneyPerkId): Boolean = perk in perks
}

/**
 * Per-fight modifiers (5.0-J.1). Everything the engine reads from a journey while resolving a fight, in one serializable value
 * stored in [CombatState.modifiers]. Percentages join the offensive sum (so they respect `offensivePctCap`); 0 means "no effect".
 */
@Serializable
data class CombatModifiers(
    /** Group level of the fight: selects the enemy numbers ([br.com.ressonancia.core.content.JourneyBalance.enemyScale]). */
    val level: Int = 1,
    val rhenMaxHp: Int = 0,
    val ilsaMaxHp: Int = 0,
    val rhenDamagePct: Int = 0,
    val ilsaDamagePct: Int = 0,
    /** Absolute Estilhaçar bonus replacing the ruleset's (0 = keep). */
    val shatterBonusPct: Int = 0,
    /** Extra fixed damage of the Bronze Elo de Inspiração. */
    val eloBronzeBonusFixed: Int = 0,
    /** "Gelo e Brasa": extra % on Rhen's next Attack on an enemy Ilsa froze. */
    val freezeFollowupPct: Int = 0,
    /** "Ponte Protetora": Guarda the receiver of a Ponte gets. */
    val bridgeReceivedGuard: Int = 0,
    // 0.5.0 trigger blessings. EncodeDefault NEVER keeps them out of the serialized form while 0/false, so fights without them
    // (and every older save) keep their exact shape. Per-fight trigger state lives in CombatState.perkTriggers.
    /** "Brasa Rancorosa": % on Rhen's next Attack card after he loses Vida to an enemy. */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val grudgeNextAttackPct: Int = 0,
    /** "Olhar do Inverno": % on Ilsa's hits against a Congelado enemy. */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val frozenTargetIlsaPct: Int = 0,
    /** "Olhar do Inverno" (0.5.1): turns the frost lingers after the turn of the Congelar (0 = only while Congelado, the 0.5.0 rule). */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val frozenTargetIlsaLingerTurns: Int = 0,
    /** "Martelo e Bigorna": % on the second hero's first hit on an enemy the partner already hit this turn. */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val secondHitSameTargetPct: Int = 0,
    /** "Luz-fátua" still available in this fight (the relic is held and not spent in this journey): a blow that would fell a hero who still had the catalogue's minimum % of Vida leaves 1 Vida (JourneyBalance.lastStandHolds). */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val lastStand: Boolean = false,
    /**
     * Emit CombatDomainEvent.PerkTriggered (offline journeys only: the journeys with Provas). Remote rooms keep the 0.3.0 event set,
     * so installed 0.3.0/0.4.0 clients never receive an event subtype they cannot decode. The blessings act the same either way.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val announcePerks: Boolean = false,
    /**
     * Sobrecarga of the era of the fight (W-1, B4.1/B4.5): the variant id of [br.com.ressonancia.core.content.OverloadCatalogue], written
     * by [br.com.ressonancia.core.content.JourneyBalance.modifiersFor] from the era of the act; [br.com.ressonancia.core.content.JourneyBalance.deriveConfig]
     * turns it into the config's rule. null = an era without Sobrecarga ([EncodeDefault] NEVER: every Presente save, remote room and
     * digest keeps its exact bytes).
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val overloadVariantId: String? = null
) {
    fun damagePctFor(heroId: HeroId?): Int = when (heroId) {
        HeroId.RHEN -> rhenDamagePct
        HeroId.ILSA -> ilsaDamagePct
        null -> 0
    }
}

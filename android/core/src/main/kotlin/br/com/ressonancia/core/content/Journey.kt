package br.com.ressonancia.core.content

import br.com.ressonancia.core.chronicle.ChronicleCatalogue
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.model.CombatModifiers
import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.core.model.JourneyPerkId
import br.com.ressonancia.core.model.PuzzleKind
import br.com.ressonancia.core.model.PuzzleOutcome
import br.com.ressonancia.core.puzzle.PuzzleTerms
import br.com.ressonancia.core.puzzle.SwampCell
import br.com.ressonancia.core.rules.DeterministicRng
import java.util.concurrent.ConcurrentHashMap

/**
 * What one option of an act does (jornada-0.3.0 section 2). The journey is data: the [br.com.ressonancia.core.adventure.JourneyDirector]
 * reads these consequences, shows them before the confirmation and applies them once. Numbers come from [JourneyBalance].
 */
sealed interface JourneyConsequence {
    /** The option leads to a fight. [reward] is paid once per confirmed victory (never by attempt). */
    data class Combat(
        val combatKey: String,
        val enemies: List<EnemyKind>,
        val reward: VictoryRewardKind = VictoryRewardKind.COMMON,
        val encounterTitlePt: String
    ) : JourneyConsequence

    /** Each hero loses [pct]% of the Vida máx. (never below 1). */
    data class HpLossPct(val pct: Int) : JourneyConsequence

    /** Borrow 1 of [candidates] until the end of the journey (candidates the profile already owns are dropped). */
    data class LoanChoice(val candidates: List<CardAbilityId>) : JourneyConsequence

    /** Extra Diamantes paid once when the act is completed (ex.: "Escoltar a caravana"). */
    data class BonusReward(val rewardKey: String, val kind: VictoryRewardKind) : JourneyConsequence

    /** Vida: everyone to the max (Caídos included) or [JourneyBalance.PARTIAL_HEAL_PCT]% of the Vida máx. */
    data class Heal(val full: Boolean) : JourneyConsequence

    /** +[JourneyBalance.REST_BRIDGE_BONUS_FIXED] fixed damage on every card of the Ponte da dupla until the end of the journey. */
    data object BridgeBonus : JourneyConsequence

    /**
     * B5.10: lends [bridge] (a Ponte) to the pair until the end of the journey: it becomes selectable as the Ponte da dupla on the deck
     * screen ([br.com.ressonancia.core.model.JourneyState.loanedBridges]); the Ponte in use does not change by itself. Ignored when the
     * profile already unlocked it.
     */
    data class LoanBridge(val bridge: CardAbilityId) : JourneyConsequence

    /** The merchant opens (the app shows the shop before the act ends). */
    data object OpenMerchant : JourneyConsequence

    /** Moves Kael's opening Carga (rastros -1, ravinas +1). */
    data class KaelOpeningCharge(val delta: Int) : JourneyConsequence

    /** Adds a blessing (relics are won, never drawn; ex.: Luz-fátua). Ignored if the group already has it. */
    data class GrantPerk(val perk: JourneyPerkId) : JourneyConsequence

    /**
     * Crônica (eras-e-economia §4, B): confirming this option (or this Prova branch) sets [pivotId] to [outcomeId] in the profile's
     * Crônica. No effect on the journey state (the engine ignores it, so saves and digests are unchanged) and no text in the
     * consequence line; [br.com.ressonancia.core.chronicle.ChronicleRules.confirmedPivots] collects it after the confirmation.
     */
    data class SetPivot(val pivotId: String, val outcomeId: String) : JourneyConsequence
}

/**
 * The Prova an option opens in offline journeys (provas-e-bencaos-0.5 section 2). The outcome picks which consequence list is
 * applied (once): [onSuccess] (+ [onRelic] when the relic was collected) or [onFailure] (gave up / out of turns).
 */
data class JourneyProva(
    val kind: PuzzleKind,
    val onSuccess: List<JourneyConsequence>,
    val onFailure: List<JourneyConsequence>,
    val onRelic: List<JourneyConsequence> = emptyList(),
    /**
     * The layouts this Prova draws from ([PuzzleCatalogue.pickLayoutId]); null = the Presente's of [kind]. B4.6: Voltéria plays the same
     * rules on other boards.
     */
    val layoutIds: List<String>? = null,
    /** Another skin for the same rules (names and texts only, B4.6); null = the Presente's Pântano and Selos texts. */
    val skin: ProvaSkin? = null
) {
    init {
        layoutIds?.forEach { if (kind == PuzzleKind.PANTANO) PuzzleCatalogue.swampLayout(it) else PuzzleCatalogue.sealsLayout(it) }
    }

    /** The pool of layouts of this Prova. */
    val layoutPool: List<String> get() = layoutIds ?: PuzzleCatalogue.layoutIds(kind)

    fun consequencesFor(outcome: PuzzleOutcome): List<JourneyConsequence> = when {
        outcome == PuzzleOutcome.CROSSED_WITH_RELIC -> onSuccess + onRelic
        outcome.success -> onSuccess
        else -> onFailure
    }
}

/**
 * The texts of a Prova played with another skin (B4.6: "outro layout e outra pele", no new rule). The numbers stay the rules' own and are
 * filled in by [fill]: `{gelo}` and `{brasa}` (the swamp's charges), `{giros}` (the seals' turn limit) and `{perda}` (% of the Vida máx.
 * lost by giving up the swamp). [outcomeSummaryPt] has one line per outcome the Prova's kind can have.
 */
data class ProvaSkin(
    val titlePt: String,
    /** Narration of the Prova's scene while it is played. */
    val scenePt: String,
    /** The rules in the preview of the option, after "Prova sem luta: {titlePt}. " (swamp) or "Prova: {titlePt}. " (seals). */
    val previewRulesPt: String,
    /** The rules on the Prova's screen. */
    val rulesPt: String,
    val finishLabelPt: String,
    /** Swamp only: the finish label when the relic comes along. */
    val finishWithRelicLabelPt: String? = null,
    val giveUpLabelPt: String,
    /** Seals only: the only way on when the turns ran out. */
    val forcedGiveUpLabelPt: String? = null,
    val giveUpConsequencePt: String,
    /** Seals only: the lead of the failure branch in the preview ("Esgotou os giros: …"). */
    val failurePreviewPt: String? = null,
    /** Seals only: the end of the failure branch in the preview: what the fight does not bring ("sem carta emprestada" by default). */
    val failureNoLoanPt: String? = null,
    val outcomeSummaryPt: Map<PuzzleOutcome, String>,
    /** The words of the board and of the partner's hints in this skin (cells, powers, rings); the Presente's by default. */
    val terms: PuzzleTerms = PuzzleTerms.PRESENTE
) {
    fun fill(text: String, ice: Int = 0, ember: Int = 0, turns: Int = 0): String = text
        .replace("{gelo}", ice.toString()).replace("{brasa}", ember.toString()).replace("{giros}", turns.toString())
        .replace("{perda}", PuzzleCatalogue.SWAMP_GIVE_UP_HP_LOSS_PCT.toString())
}

data class JourneyOption(
    val optionId: String,
    val labelPt: String,
    val narrativePt: String,
    /**
     * What the option does in the 0.3.0 rules (remote rooms, old saves, journeys without Provas). For an option that only exists with
     * Provas ([requiresProvas]) it is the failure branch, so [combat] still names the fight the option can lead to.
     */
    val consequences: List<JourneyConsequence>,
    /** With [br.com.ressonancia.core.model.JourneyState.provasEnabled], confirming the option starts this Prova instead. */
    val prova: JourneyProva? = null,
    /** Shown (and accepted) only when the journey has Provas: remote rooms and old saves never see it. */
    val requiresProvas: Boolean = false
) {
    val combat: JourneyConsequence.Combat? get() = consequences.filterIsInstance<JourneyConsequence.Combat>().firstOrNull()

    fun visibleWith(provasEnabled: Boolean): Boolean = !requiresProvas || provasEnabled

    /** [narrativePt] naming [bridgeNamePt], the Ponte da dupla of the journey (identical to [narrativePt] with the base Ponte). */
    fun narrativeFor(bridgeNamePt: String): String = RulesetCatalogue.withBridgeNamePt(narrativePt, bridgeNamePt)
}

/** One act: a scene with 1-3 options. The group level of the act is its position (1-based). */
data class JourneyAct(
    /** Art/narration key of the scene (ex.: "taverna_do_elo"). */
    val sceneId: String,
    val titlePt: String,
    val narrativePt: String,
    val options: List<JourneyOption>,
    /**
     * Era of this act ([EraCatalogue]); null = the era of the journey ([JourneyDefinition.eraId]). B4.1: every journey of this version
     * has one era; the field lets a Fenda between eras (0.7) fit without changing the format.
     */
    val eraId: String? = null
)

private fun List<JourneyConsequence>.withEncounters(encounters: Map<String, JourneyEncounterOverride>): List<JourneyConsequence> = map { c ->
    val o = (c as? JourneyConsequence.Combat)?.let { encounters[it.combatKey] } ?: return@map c
    c.copy(enemies = o.enemies, encounterTitlePt = o.titlePt ?: c.encounterTitlePt)
}

/**
 * This option with the fights of [encounters] (5.0-J.5; by combat key) in place of its own, in every branch. Keys, rewards and every other
 * consequence stay; the option itself when none of its fights is there.
 */
fun JourneyOption.withEncounters(encounters: Map<String, JourneyEncounterOverride>): JourneyOption {
    val branches = listOf(consequences) + listOfNotNull(prova?.onSuccess, prova?.onFailure, prova?.onRelic)
    val mine = branches.flatten().filterIsInstance<JourneyConsequence.Combat>().mapNotNull { encounters[it.combatKey] }
    if (mine.isEmpty()) return this
    return copy(
        narrativePt = mine.firstNotNullOfOrNull { it.scenePt } ?: narrativePt,
        consequences = consequences.withEncounters(encounters),
        prova = prova?.let {
            it.copy(
                onSuccess = it.onSuccess.withEncounters(encounters), onFailure = it.onFailure.withEncounters(encounters),
                onRelic = it.onRelic.withEncounters(encounters)
            )
        }
    )
}

/** This act with the fights of [encounters]; the act itself when none of them is fought here. */
fun JourneyAct.withEncounters(encounters: Map<String, JourneyEncounterOverride>): JourneyAct {
    val changed = options.map { it.withEncounters(encounters) }
    return if (changed.indices.all { changed[it] === options[it] }) this else copy(options = changed)
}

/**
 * The end of a journey: [titlePt], then "[leadPt]Com N atos vencidos (Vida final …), [closingPt]". [DEFAULT] is the first world's text,
 * unchanged.
 */
data class JourneyEnding(val titlePt: String, val leadPt: String, val closingPt: String) {
    companion object {
        val DEFAULT = JourneyEnding(
            titlePt = "Alvorecer sobre o Portão de Cinzas",
            leadPt = "A armadura de cinzas de Kael se desfaz em fagulhas silenciosas diante de Rhen e Ilsa. ",
            closingPt = "a Ordem do Elo registra a jornada pelas Cinzas de Solvarra."
        )
    }
}

data class JourneyDefinition(
    val id: String,
    val titlePt: String,
    val acts: List<JourneyAct>,
    /** Era of the journey ([EraCatalogue]); the Presente by default. Its rule reaches each fight through [JourneyBalance.modifiersFor]. */
    val eraId: String = EraCatalogue.PRESENTE,
    /** The end screen's text ([JourneyEnding.DEFAULT], the first world's, when not given). */
    val ending: JourneyEnding = JourneyEnding.DEFAULT
) {
    init {
        require(acts.size in MIN_ACTS..MAX_ACTS) { "Uma jornada tem de $MIN_ACTS a $MAX_ACTS atos (recebeu ${acts.size})." }
        require(acts.all { it.options.size in 1..3 }) { "Cada ato tem de 1 a 3 opções." }
        val ids = acts.flatMap { a -> a.options.map { it.optionId } }
        require(ids.distinct().size == ids.size) { "Ids de opção repetidos em $id." }
        require(EraCatalogue.has(eraId)) { "Era desconhecida em $id: $eraId." }
        require(acts.all { a -> a.eraId == null || EraCatalogue.has(a.eraId) }) { "Ato de $id com era desconhecida." }
    }

    fun act(index: Int): JourneyAct = acts[index]

    /** The era of act [index] (0-based): its own, or the journey's. */
    fun eraIdOf(index: Int): String = acts[index].eraId ?: eraId

    companion object {
        const val MIN_ACTS = 3
        const val MAX_ACTS = 6
    }
}

/** Registry of journeys by id (a [br.com.ressonancia.core.model.JourneyState] stores only the id). The first world ships as [world1]. */
object JourneyCatalogue {
    const val WORLD1_ID = "mundo1"
    /** Voltéria (0.6.0 Etapa 4, B4.1): the era futuro_volteria, offline only (remote rooms play the first world). */
    const val VOLTERIA_ID = "volteria"

    /** The seals Prova failed: the elite fight, with its reward, and no loan. */
    private val sentinelAwakenedFight = JourneyConsequence.Combat(
        "sentinela", listOf(EnemyKind.SENTINELA_ANCESTRAL, EnemyKind.ECO_LOBO), VictoryRewardKind.ELITE, "A Sentinela Ancestral desperta"
    )

    // Pivots of the Crônica (B): the content declares them; the engine ignores them.
    private val pivotCaravanLost = JourneyConsequence.SetPivot(ChronicleCatalogue.CARAVANA, ChronicleCatalogue.CARAVANA_PERDIDA)
    /** The Sentinela fought: by "Enfrentar" or because the seals failed (the same fight, the same fact). */
    private val pivotSentinelFought = JourneyConsequence.SetPivot(ChronicleCatalogue.SENTINELA, ChronicleCatalogue.SENTINELA_VENCIDA)

    private val registry = ConcurrentHashMap<String, JourneyDefinition>()

    /** First world (jornada-0.3.0 section 2): five acts, group level = act number. */
    val world1: JourneyDefinition = JourneyDefinition(
        id = WORLD1_ID,
        titlePt = "Primeiro mundo — as Cinzas de Solvarra",
        acts = listOf(
            JourneyAct(
                sceneId = "taverna_do_elo",
                titlePt = "Taverna do Elo — O Chamado das Cinzas",
                narrativePt = "O Sino do Alvorecer rachou no alto da serra, e cinzas frias sopram até a entrada da Taverna do Elo. " +
                    "Rhen ajusta o aço quente da forja enquanto Ilsa observa os fios de luz que ligam suas Faíscas. " +
                    "Dois sinais urgentes chegam ao mesmo tempo: uivos de Ecos cercam as casas da vila, enquanto rastros pesados de armadura seguem para a encosta do Portão de Cinzas.",
                options = listOf(
                    JourneyOption(
                        optionId = "opt_j1_vila",
                        labelPt = "Proteger a vila",
                        narrativePt = "Acudir os moradores imediatamente e conter a matilha antes que alcance as oficinas.",
                        consequences = listOf(
                            JourneyConsequence.Combat("vila", listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), VictoryRewardKind.COMMON, "Matilha na vila"),
                            JourneyConsequence.SetPivot(ChronicleCatalogue.VILA_DESTINO, ChronicleCatalogue.VILA_PROTEGIDA)
                        )
                    ),
                    JourneyOption(
                        optionId = "opt_j1_rastros",
                        labelPt = "Seguir os rastros",
                        narrativePt = "Subir pela trilha de pedra para interceptar a guarda avançada de Kael.",
                        consequences = listOf(
                            JourneyConsequence.Combat("rastros", listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO), VictoryRewardKind.COMMON, "Guarda avançada nos rastros"),
                            JourneyConsequence.KaelOpeningCharge(-1),
                            JourneyConsequence.SetPivot(ChronicleCatalogue.VILA_DESTINO, ChronicleCatalogue.VILA_RASTROS)
                        )
                    )
                )
            ),
            JourneyAct(
                sceneId = "estrada_das_brasas",
                titlePt = "Estrada das Brasas",
                narrativePt = "A estrada para o norte brilha com brasas que não apagam. Uma caravana de mercadores, presa entre carroças viradas, pede escolta contra os Ecos. " +
                    "Mais adiante, um pântano de névoa esconde um atalho antigo — e algo que reluz sob a lama.",
                options = listOf(
                    JourneyOption(
                        optionId = "opt_j2_caravana",
                        labelPt = "Escoltar a caravana",
                        narrativePt = "Proteger os mercadores até o próximo marco. A caravana agradece com mais do que palavras.",
                        consequences = listOf(
                            JourneyConsequence.Combat("caravana", listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), VictoryRewardKind.COMMON, "Matilha sobre a caravana"),
                            JourneyConsequence.BonusReward("caravana", VictoryRewardKind.CARAVAN),
                            JourneyConsequence.SetPivot(ChronicleCatalogue.CARAVANA, ChronicleCatalogue.CARAVANA_SALVA)
                        )
                    ),
                    JourneyOption(
                        optionId = "opt_j2_pantano",
                        labelPt = "Atravessar o pântano",
                        narrativePt = "Ir pelo atalho de lama e névoa. Custa o fôlego, mas ninguém precisa lutar.",
                        consequences = listOf(
                            JourneyConsequence.HpLossPct(JourneyBalance.SWAMP_HP_LOSS_PCT),
                            JourneyConsequence.LoanChoice(listOf(CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.NEVASCA_FINA)),
                            pivotCaravanLost
                        ),
                        prova = JourneyProva(
                            kind = PuzzleKind.PANTANO,
                            onSuccess = listOf(JourneyConsequence.LoanChoice(listOf(CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.NEVASCA_FINA)), pivotCaravanLost),
                            onRelic = listOf(JourneyConsequence.GrantPerk(JourneyPerkId.LUZ_FATUA)),
                            onFailure = listOf(
                                JourneyConsequence.HpLossPct(PuzzleCatalogue.SWAMP_GIVE_UP_HP_LOSS_PCT),
                                JourneyConsequence.LoanChoice(listOf(CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.NEVASCA_FINA)),
                                pivotCaravanLost
                            )
                        )
                    )
                )
            ),
            JourneyAct(
                sceneId = "acampamento",
                titlePt = "Acampamento antes das Ruínas",
                narrativePt = "Uma clareira abrigada, com brasas de uma fogueira antiga ainda quentes. Do outro lado do vale, as Ruínas da Sentinela recortam o céu cinzento. " +
                    "Há tempo para um só cuidado antes de seguir.",
                options = listOf(
                    JourneyOption(
                        optionId = "opt_j3_descansar",
                        labelPt = "Descansar",
                        narrativePt = "Recuperar o fôlego e fechar todas as feridas antes de seguir.",
                        consequences = listOf(JourneyConsequence.Heal(full = true))
                    ),
                    JourneyOption(
                        optionId = "opt_j3_ponte",
                        labelPt = "Preparar a Ponte",
                        narrativePt = "Forjar e alinhar o fio compartilhado entre as Faíscas para amplificar a Ponte Flamejante.",
                        consequences = listOf(JourneyConsequence.Heal(full = false), JourneyConsequence.BridgeBonus)
                    ),
                    JourneyOption(
                        optionId = "opt_j3_mercador",
                        labelPt = "Visitar o mercador",
                        narrativePt = "Um mercador de cartas e relíquias acampa à beira da trilha. Curar o essencial e ver o que ele traz.",
                        consequences = listOf(JourneyConsequence.Heal(full = false), JourneyConsequence.OpenMerchant)
                    )
                )
            ),
            JourneyAct(
                sceneId = "ruinas_da_sentinela",
                titlePt = "Ruínas da Sentinela",
                narrativePt = "Colunas partidas cercam um pátio de pedra. No centro, uma Sentinela Ancestral — mais velha e mais pesada que as de Lasca — guarda a passagem para o Portão de Cinzas. " +
                    "Há um desvio pelas ravinas, mais longo e menos vigiado.",
                options = listOf(
                    JourneyOption(
                        optionId = "opt_j4_sentinela",
                        labelPt = "Enfrentar a Sentinela Ancestral",
                        narrativePt = "Quebrar a guarda da elite e pegar emprestada uma técnica esquecida entre as ruínas.",
                        consequences = listOf(
                            JourneyConsequence.LoanChoice(listOf(CardAbilityId.BRADO_RUBRO, CardAbilityId.LANCA_DE_CRISTAL)),
                            JourneyConsequence.Combat("sentinela", listOf(EnemyKind.SENTINELA_ANCESTRAL, EnemyKind.ECO_LOBO), VictoryRewardKind.ELITE, "Sentinela Ancestral"),
                            pivotSentinelFought
                        )
                    ),
                    JourneyOption(
                        optionId = "opt_j4_ravinas",
                        labelPt = "Contornar pelas ravinas",
                        narrativePt = "Descer pelas ravinas, evitar a elite e chegar ao Portão de Cinzas — com Kael já alerta.",
                        consequences = listOf(
                            JourneyConsequence.Combat("ravinas", listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), VictoryRewardKind.COMMON, "Matilha nas ravinas"),
                            JourneyConsequence.KaelOpeningCharge(+1),
                            JourneyConsequence.SetPivot(ChronicleCatalogue.SENTINELA, ChronicleCatalogue.SENTINELA_CONTORNADA)
                        )
                    ),
                    JourneyOption(
                        optionId = "opt_j4_selos",
                        labelPt = "Decifrar os selos",
                        narrativePt = "Girar os três anéis de pedra do portão até os selos se alinharem — sem acordar a Sentinela.",
                        consequences = listOf(sentinelAwakenedFight, pivotSentinelFought),
                        prova = JourneyProva(
                            kind = PuzzleKind.SELOS,
                            onSuccess = listOf(
                                JourneyConsequence.KaelOpeningCharge(PuzzleCatalogue.SEALS_KAEL_CHARGE_DELTA),
                                JourneyConsequence.LoanChoice(listOf(CardAbilityId.BRADO_RUBRO, CardAbilityId.LANCA_DE_CRISTAL)),
                                JourneyConsequence.SetPivot(ChronicleCatalogue.SENTINELA, ChronicleCatalogue.SENTINELA_SELADA)
                            ),
                            onFailure = listOf(sentinelAwakenedFight, pivotSentinelFought)
                        ),
                        requiresProvas = true
                    )
                )
            ),
            JourneyAct(
                sceneId = "portao_de_cinzas",
                titlePt = "Portão de Cinzas — Kael Aguarda",
                narrativePt = "Sob a torre do sino rachado, Kael, General das Cinzas, apoia sua espada colossal no lajedo. " +
                    "O caminho que a dupla escolheu até aqui decide como ele abre o combate.",
                options = listOf(
                    JourneyOption(
                        optionId = "opt_j5_kael",
                        labelPt = "Enfrentar Kael",
                        narrativePt = "Cruzar o Portão de Cinzas e iniciar o confronto final contra o General das Cinzas.",
                        consequences = listOf(
                            JourneyConsequence.Combat("kael", listOf(EnemyKind.KAEL), VictoryRewardKind.BOSS, "Kael, General das Cinzas")
                        )
                    )
                )
            )
        )
    )

    // ---------------------------------------------------------------- Voltéria (0.6.0 Etapa 4, B4.1, B4.6, B4.7)

    /** The antennas Prova failed: the elite fight, with its reward, and no loan (the seals' rule). */
    private val executorAwakenedFight = JourneyConsequence.Combat(
        "executor", listOf(EnemyKind.EXECUTOR_CROMO, EnemyKind.DRONE_VARREDURA), VictoryRewardKind.ELITE, "O Executor Cromo desperta"
    )

    /** Prova do Circuito (act 2): the swamp's rules on the circuit boards. */
    private val circuitSkin = ProvaSkin(
        titlePt = "Prova do Circuito",
        scenePt = "O túnel de manutenção zumbe sob o viaduto. Cabos soltos, contatos queimados e poças de água eletrizada: Ilsa redireciona, " +
            "Rhen solda. Mas cada solda curto-circuita o fio ao lado — solde primeiro, redirecione depois. Algo reluz entre os cabos.",
        previewRulesPt = "Ilsa redireciona os fios ({gelo} cargas de Elo) e Rhen solda os contatos ({brasa} cargas de Brasa); soldar um contato " +
            "curto-circuita o fio vizinho, então a ordem importa. Desfazer e recomeçar são livres",
        rulesPt = "Ilsa redireciona os fios soltos (Elo, {gelo} cargas); Rhen solda os contatos (Brasa, {brasa} cargas). " +
            "Soldar um contato curto-circuita o fio vizinho, que volta a ficar solto: solde primeiro, redirecione depois. " +
            "O piso alagado nunca passa. Ligue a Entrada à Saída; a Relíquia vem junto se estiver ligada à Entrada.",
        finishLabelPt = "Atravessar",
        finishWithRelicLabelPt = "Atravessar com a relíquia",
        giveUpLabelPt = "Atravessar no fôlego",
        giveUpConsequencePt = "Desistir da prova: cada herói perde {perda}% da Vida máx. (nunca abaixo de 1).",
        outcomeSummaryPt = mapOf(
            PuzzleOutcome.CROSSED to "Túnel atravessado sem perder Vida.",
            PuzzleOutcome.CROSSED_WITH_RELIC to "Túnel atravessado com a relíquia: Luz-fátua.",
            PuzzleOutcome.GAVE_UP to "A dupla atravessou o túnel no fôlego."
        ),
        terms = PuzzleTerms(
            boardNamePt = "Circuito",
            startPt = "Entrada",
            exitPt = "Saída",
            relicCellPt = "Relíquia entre os cabos",
            cellNamesPt = mapOf(
                SwampCell.STONE to "Piso firme",
                SwampCell.WATER to "Fio solto",
                SwampCell.ICE to "Fio ligado",
                SwampCell.THORN to "Contato queimado",
                SwampCell.ASH to "Contato soldado",
                SwampCell.MUD to "Piso alagado"
            ),
            emberPowerPt = "Brasa de Rhen",
            frostPowerPt = "Elo de Ilsa",
            burnTargetPt = "o contato",
            burnVerbPt = "solda",
            burnFirstPersonPt = "soldo",
            burnImperativePt = "solde",
            freezeTargetPt = "o fio",
            freezeVerbPt = "redireciona",
            freezeFirstPersonPt = "redireciono",
            freezeImperativePt = "redirecione",
            burnFirstReasonPt = "antes de redirecionar ao lado: o curto soltaria o fio",
            neighboursUndonePt = "o curto solta {n} fio vizinho",
            orderTipPt = "Solde primeiro, redirecione depois."
        )
    )

    /** Prova das Antenas (act 4): the seals' rules on the antenna rings. */
    private val antennaSkin = ProvaSkin(
        titlePt = "Prova das Antenas",
        scenePt = "Três anéis de antena giram no alto da torre: Brasa, Elo e Gelo. Cada giro arrasta o anel vizinho no sentido contrário, " +
            "e cada chiado de estática desce até a base, onde o Executor Cromo espera.",
        previewRulesPt = "Três anéis de antena engrenados, até {giros} giros e sem desfazer",
        rulesPt = "Três anéis de antena (Brasa, Elo, Gelo). Girar um anel um passo gira o(s) vizinho(s) um passo no sentido contrário. " +
            "Ponha os três sinais no topo em até {giros} giros. Não há como desfazer: cada giro é um chiado que pode acordar o Executor.",
        finishLabelPt = "Calar a torre",
        giveUpLabelPt = "Desistir das antenas",
        forcedGiveUpLabelPt = "Enfrentar o Executor",
        // B5.9: the Executor's fight lends a técnica after the victory like every fight of Voltéria; what it does not bring is the tower's.
        giveUpConsequencePt = "O Executor Cromo desperta: luta contra a elite (Executor Cromo + Drone de Varredura), sem a técnica da torre.",
        failurePreviewPt = "Esgotou os giros: o Executor desperta",
        failureNoLoanPt = "sem a técnica da torre",
        outcomeSummaryPt = mapOf(
            PuzzleOutcome.SEALS_ALIGNED to "Antenas sintonizadas: a torre se calou sem luta.",
            PuzzleOutcome.SENTINEL_AWAKENED to "As antenas chiaram demais: o Executor Cromo desperta."
        ),
        terms = PuzzleTerms(
            ringsBoardNamePt = "Antenas",
            sealPt = "sinal",
            sealsAlignedPt = "Os três sinais estão no topo. A torre vai se calar.",
            sealsOutOfTurnsPt = "Acabaram os giros. Prepare-se: o Executor acordou.",
            sealsCarefulPt = "Devagar: cada chiado conta.",
            turnNoisesPt = "Chiados",
            sealsAwakenedPt = "O Executor desperta!"
        )
    )

    /**
     * Voltéria (cartas-mundos §2.2; eras-e-economia §3): a future of Solvarra on the same timeline, five acts with the first world's
     * engine, levels and Vida by act (group level = act number). Its enemies are skins of the calibrated ones ([EnemySkinCatalogue]) and
     * its fights run with the era's Sobrecarga. No pivot of the Crônica is written here (B4.1: Voltéria only reads the Presente, from
     * Passo 3 on). Its achievements exist but pay nothing while the era is not payable (B4.3).
     */
    val volteria: JourneyDefinition = JourneyDefinition(
        id = VOLTERIA_ID,
        titlePt = "Voltéria (piloto) — a cidade que queima memórias",
        eraId = EraCatalogue.FUTURO_VOLTERIA,
        ending = JourneyEnding(
            titlePt = "Amanhecer no Coração da Rede",
            leadPt = "Os anéis de luz da Aurora Perpétua se apagam um a um, e pela primeira vez em muito tempo Voltéria amanhece num dia diferente. ",
            closingPt = "a Ordem do Elo registra a jornada pelo futuro de Solvarra."
        ),
        acts = listOf(
            JourneyAct(
                sceneId = "volteria_estacao",
                titlePt = "Distrito Velho — Chegada pela Fenda",
                narrativePt = "A Fenda deixa Rhen e Ilsa numa estação de trem magnético que nenhum dos dois conhece. A chuva escorre pelo neon, " +
                    "e Rhen ataca uma catraca que pisca sem parar antes de perceber que ela não é um Eco. Acima dos trilhos, Voltéria repete " +
                    "o mesmo anúncio calmo: hoje é o dia perfeito. Drones de varredura descem sobre o Mercado Suspenso, e um sinal de Lasca " +
                    "pulsa no fundo do distrito.",
                options = listOf(
                    JourneyOption(
                        optionId = "opt_v1_mercado",
                        labelPt = "Defender o Mercado Suspenso",
                        narrativePt = "Ficar com os feirantes e derrubar os drones antes que varram as barracas penduradas sobre os trilhos.",
                        consequences = listOf(
                            JourneyConsequence.Combat("mercado", listOf(EnemyKind.DRONE_VARREDURA, EnemyKind.DRONE_VARREDURA), VictoryRewardKind.COMMON, "Drones sobre o Mercado Suspenso")
                        )
                    ),
                    JourneyOption(
                        optionId = "opt_v1_sinal",
                        labelPt = "Seguir o sinal da Lasca",
                        narrativePt = "Correr pelos trilhos atrás do pulso de Lasca e pegar a patrulha antes que ela avise a Rede.",
                        consequences = listOf(
                            JourneyConsequence.Combat("sinal", listOf(EnemyKind.SEGURANCA_CROMADO, EnemyKind.DRONE_VARREDURA), VictoryRewardKind.COMMON, "Patrulha no sinal da Lasca"),
                            JourneyConsequence.KaelOpeningCharge(-1)
                        )
                    )
                )
            ),
            JourneyAct(
                sceneId = "volteria_avenida_neon",
                titlePt = "Avenida de Neon",
                narrativePt = "O viaduto do trem magnético corta a cidade sobre o leito seco de um rio antigo. Um bonde de carga, cheio de gente " +
                    "que não sabe para onde vai, trava sob um enxame de drones. Por baixo do viaduto, um túnel de manutenção zumbe com fios soltos.",
                options = listOf(
                    JourneyOption(
                        optionId = "opt_v2_bonde",
                        labelPt = "Escoltar o bonde",
                        narrativePt = "Proteger o bonde até a próxima estação. Quem viaja nele agradece com mais do que palavras.",
                        consequences = listOf(
                            JourneyConsequence.Combat("bonde", listOf(EnemyKind.DRONE_VARREDURA, EnemyKind.DRONE_VARREDURA, EnemyKind.DRONE_VARREDURA), VictoryRewardKind.COMMON, "Enxame sobre o bonde"),
                            JourneyConsequence.BonusReward("bonde", VictoryRewardKind.CARAVAN)
                        )
                    ),
                    JourneyOption(
                        optionId = "opt_v2_circuito",
                        labelPt = "Atravessar o túnel de manutenção",
                        narrativePt = "Ir pelo túnel de cabos e contatos. Custa o fôlego, mas ninguém precisa lutar.",
                        consequences = listOf(
                            JourneyConsequence.HpLossPct(JourneyBalance.SWAMP_HP_LOSS_PCT),
                            JourneyConsequence.LoanChoice(listOf(CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.NEVASCA_FINA))
                        ),
                        prova = JourneyProva(
                            kind = PuzzleKind.PANTANO,
                            onSuccess = listOf(JourneyConsequence.LoanChoice(listOf(CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.NEVASCA_FINA))),
                            onRelic = listOf(JourneyConsequence.GrantPerk(JourneyPerkId.LUZ_FATUA)),
                            onFailure = listOf(
                                JourneyConsequence.HpLossPct(PuzzleCatalogue.SWAMP_GIVE_UP_HP_LOSS_PCT),
                                JourneyConsequence.LoanChoice(listOf(CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.NEVASCA_FINA))
                            ),
                            layoutIds = PuzzleCatalogue.circuitLayouts.map { it.id },
                            skin = circuitSkin
                        )
                    )
                )
            ),
            JourneyAct(
                sceneId = "volteria_oficina_maia",
                titlePt = "Oficina de Maia",
                narrativePt = "Num terraço coberto por um toldo remendado, Maia conserta drones apagados com as mãos sujas de graxa, e Teo vigia a " +
                    "escada com uma lanterna. Ninguém aqui repete o dia perfeito: a oficina lembra. Há tempo para um só cuidado antes da Torre de Transmissão.",
                options = listOf(
                    JourneyOption(
                        optionId = "opt_v3_descansar",
                        labelPt = "Descansar",
                        narrativePt = "Dormir sob o zumbido dos geradores e fechar todas as feridas antes de seguir.",
                        consequences = listOf(JourneyConsequence.Heal(full = true))
                    ),
                    JourneyOption(
                        optionId = "opt_v3_ponte",
                        labelPt = "Calibrar a Ponte",
                        // B5.10 (T): +4 on the Ponte and the Alvorada Dupla lent as the Ponte da dupla, WITHOUT the partial heal (with it the
                        // option would dominate the Mercado Cinza, which also heals). The text names the Ponte of the journey (narrativeFor).
                        narrativePt = "Maia ajusta o fio entre as Faíscas com um transformador velho para amplificar a Ponte Flamejante e " +
                            "monta, na bancada, uma Ponte que só a dupla atravessa. Sem tempo para curar as feridas.",
                        consequences = listOf(JourneyConsequence.BridgeBonus, JourneyConsequence.LoanBridge(CardAbilityId.ALVORADA_DUPLA))
                    ),
                    JourneyOption(
                        optionId = "opt_v3_mercado",
                        labelPt = "Visitar o Mercado Cinza",
                        narrativePt = "Teo leva a dupla a um mercado escondido entre antenas. Curar o essencial e ver o que vendem.",
                        consequences = listOf(JourneyConsequence.Heal(full = false), JourneyConsequence.OpenMerchant)
                    )
                )
            ),
            JourneyAct(
                sceneId = "volteria_torre_transmissao",
                titlePt = "Torre de Transmissão",
                narrativePt = "A escadaria da torre sobe em espiral até as antenas que espalham o dia perfeito pela cidade. Na base, o Executor Cromo, " +
                    "um segurança de elite com uma Lasca no peito, guarda o elevador. No alto, três anéis de antena giram engrenados, fora de sintonia.",
                options = listOf(
                    JourneyOption(
                        optionId = "opt_v4_executor",
                        labelPt = "Enfrentar o Executor Cromo",
                        narrativePt = "Quebrar a blindagem da elite e pegar emprestada uma técnica guardada na torre.",
                        consequences = listOf(
                            JourneyConsequence.LoanChoice(listOf(CardAbilityId.BRADO_RUBRO, CardAbilityId.LANCA_DE_CRISTAL)),
                            JourneyConsequence.Combat("executor", listOf(EnemyKind.EXECUTOR_CROMO, EnemyKind.DRONE_VARREDURA), VictoryRewardKind.ELITE, "Executor Cromo")
                        )
                    ),
                    JourneyOption(
                        optionId = "opt_v4_antenas",
                        labelPt = "Sintonizar as antenas",
                        narrativePt = "Girar os três anéis de antena até a torre se calar — sem acordar o Executor.",
                        consequences = listOf(executorAwakenedFight),
                        prova = JourneyProva(
                            kind = PuzzleKind.SELOS,
                            onSuccess = listOf(
                                JourneyConsequence.KaelOpeningCharge(PuzzleCatalogue.SEALS_KAEL_CHARGE_DELTA),
                                JourneyConsequence.LoanChoice(listOf(CardAbilityId.BRADO_RUBRO, CardAbilityId.LANCA_DE_CRISTAL))
                            ),
                            onFailure = listOf(executorAwakenedFight),
                            layoutIds = PuzzleCatalogue.antennaLayouts.map { it.id },
                            skin = antennaSkin
                        ),
                        requiresProvas = true
                    )
                )
            ),
            JourneyAct(
                sceneId = "volteria_coracao_rede",
                titlePt = "Coração da Rede — Aurora Perpétua",
                narrativePt = "No centro da cidade, uma Lasca enorme pulsa como bateria dentro de um anel de luz. À sua volta, a Aurora Perpétua abre " +
                    "um rosto sereno feito de painéis e repete, com voz de estação: hoje é o dia perfeito. Rhen e Ilsa reconhecem o anel do Sino. " +
                    "O caminho que a dupla escolheu até aqui decide como ela abre o combate.",
                options = listOf(
                    JourneyOption(
                        optionId = "opt_v5_aurora",
                        labelPt = "Enfrentar a Aurora Perpétua",
                        narrativePt = "Entrar no anel de luz e lembrar à cidade o que ela esqueceu.",
                        consequences = listOf(
                            JourneyConsequence.Combat("aurora", listOf(EnemyKind.AURORA_PERPETUA), VictoryRewardKind.BOSS, "Aurora Perpétua, a Mente da Rede")
                        )
                    )
                )
            )
        )
    )

    init {
        register(world1)
        register(volteria)
    }

    fun register(definition: JourneyDefinition) {
        registry[definition.id] = definition
    }

    fun definition(id: String): JourneyDefinition =
        registry[id] ?: throw IllegalArgumentException("Jornada desconhecida: \"$id\" (registradas: ${registry.keys.sorted()})")

    fun definitionOrNull(id: String): JourneyDefinition? = registry[id]
}

/** Who a blessing belongs to (the offer card's colour and the hero the arena shows it over). */
enum class PerkAffinity(val labelPt: String) { RHEN("Rhen"), ILSA("Ilsa"), DUPLA("Dupla") }

/** A blessing of the journey with the sentence the offer screen shows (numbers filled from [JourneyBalance]). */
data class JourneyPerk(
    val id: JourneyPerkId,
    val namePt: String,
    val descriptionPt: String,
    /** Only valid while the two heroes cooperate (duo perks that trigger on a combo). */
    val cooperative: Boolean = false,
    val affinity: PerkAffinity = PerkAffinity.DUPLA,
    /** One evocative line of lore (offer card, report). */
    val lorePt: String = "",
    /** Stable key of the emblem the app maps to an icon/drawable. */
    val emblemKey: String = "",
    /** A trigger blessing: the engine emits CombatDomainEvent.PerkTriggered whenever it acts. */
    val trigger: Boolean = false,
    /** Won, never drawn (relics). */
    val relic: Boolean = false
) {
    /** [descriptionPt] naming [bridgeNamePt], the Ponte da dupla of the journey (identical to [descriptionPt] with the base Ponte). */
    fun descriptionFor(bridgeNamePt: String): String = RulesetCatalogue.withBridgeNamePt(descriptionPt, bridgeNamePt)
}

/**
 * Every number of the journey in one place (marks B: default rule, not balance-validated; the simulation harness
 * `JourneyPlaytestHarness` exists to tune them). Preview, bot and UI read the effects through the combat config
 * ([deriveConfig]) and [CombatModifiers], never from copies of these constants.
 */
object JourneyBalance {
    // ---- level up (section 2) ----
    const val RHEN_HP_PER_LEVEL = 10
    const val ILSA_HP_PER_LEVEL = 8
    fun hpGainFor(heroId: br.com.ressonancia.core.model.HeroId): Int =
        if (heroId == br.com.ressonancia.core.model.HeroId.RHEN) RHEN_HP_PER_LEVEL else ILSA_HP_PER_LEVEL

    // ---- act consequences ----
    /** "Atravessar o pântano": % of the Vida máx. each hero loses. */
    const val SWAMP_HP_LOSS_PCT = 15
    /** "Preparar a Ponte" / "Visitar o mercador": partial heal, % of the Vida máx. */
    const val PARTIAL_HEAL_PCT = 40
    /** "Preparar a Ponte": fixed damage on the Ponte da dupla until the end of the journey. */
    const val REST_BRIDGE_BONUS_FIXED = 4
    /** Kael's Carga at the start of the fight before the route deltas (rastros -1, ravinas +1); the result is clamped to 0..3. */
    const val KAEL_BASE_OPENING_CHARGE = 1

    // ---- post-fight loan (B5.9, D6) ----
    /** Cards of the era each hero is offered after a won fight that is not the last (1 when only one is left, none when none is). */
    const val POST_FIGHT_LOAN_OFFER_SIZE = 2
    private const val POST_FIGHT_LOAN_SALT = 0x3C6EF372FE94F82BL

    /**
     * The cards of era [eraId] that [hero] may borrow after a won fight: [hero]'s collectible cards of that era
     * ([CardDefinition.eraId]), never a Ponte (the Alvorada comes by the workshop, B5.10), in catalogue order.
     */
    fun postFightLoanPool(hero: br.com.ressonancia.core.model.HeroId, eraId: String = EraCatalogue.FUTURO_VOLTERIA): List<CardAbilityId> =
        CollectionCatalogue.collectibleAbilities(hero).filter { RulesetCatalogue.cardDefinitionOrNull(it)?.eraId == eraId }

    /**
     * B5.9: the post-fight loan offer of [hero] after the won fight of act [actIndex] (0-based): [POST_FIGHT_LOAN_OFFER_SIZE] of
     * [postFightLoanPool] not in [excluded] (owned or already loaned), drawn like [offerPerks] (SplitMix64 + Fisher–Yates over the catalogue
     * order, the first ones). The seed is the journey's (never the attempt's), salted by act and hero, so the same journey offers the same
     * cards after any retry, save or load. Fewer left = fewer offered (1 or none).
     */
    fun offerPostFightLoans(
        journeySeed: Long,
        actIndex: Int,
        hero: br.com.ressonancia.core.model.HeroId,
        excluded: Collection<CardAbilityId>,
        eraId: String = EraCatalogue.FUTURO_VOLTERIA
    ): List<CardAbilityId> {
        val pool = postFightLoanPool(hero, eraId).filter { it !in excluded }
        if (pool.isEmpty()) return emptyList()
        val rng = DeterministicRng.create(
            journeySeed xor POST_FIGHT_LOAN_SALT xor ((actIndex + 1).toLong() * -0x61c8864680b583ebL) xor ((hero.ordinal + 1).toLong() * 0x2545F4914F6CDD1DL)
        )
        return DeterministicRng.shuffle(rng, pool).first.take(POST_FIGHT_LOAN_OFFER_SIZE)
    }

    /** B5.9 (solo): the card the bot's hero takes from its offer: the first of [candidates] in catalogue order. */
    fun botPostFightLoanPick(hero: br.com.ressonancia.core.model.HeroId, candidates: List<CardAbilityId>): CardAbilityId? {
        val order = CollectionCatalogue.collectibleAbilities(hero)
        return candidates.minByOrNull { order.indexOf(it).let { i -> if (i < 0) Int.MAX_VALUE else i } }
    }

    /**
     * 0.6.0 Etapa 8 (B8.9): [botPostFightLoanPick] by bot policy. [BotPolicyId.BRIDGE_7] keeps the first in catalogue order (goldens).
     * [BotPolicyId.UTILITY_8] picks by variety: (1) a candidate whose place in the bot's [deck] (the slot of its `alternativeTo`) still holds
     * the base card itself, so the técnica takes a new place instead of replacing an earlier loan ([JourneyDirector] `lend`); (2) among the
     * tied ones, in catalogue order, the one at [loanedCount] mod their number (rotation). Deterministic; reads no seed.
     */
    fun botPostFightLoanPick(
        hero: br.com.ressonancia.core.model.HeroId,
        candidates: List<CardAbilityId>,
        policy: br.com.ressonancia.core.bot.BotPolicyId,
        deck: List<CardAbilityId>,
        loanedCount: Int,
        config: RulesetConfig = RulesetCatalogue.localJourneyRuleset
    ): CardAbilityId? {
        if (policy == br.com.ressonancia.core.bot.BotPolicyId.BRIDGE_7) return botPostFightLoanPick(hero, candidates)
        if (candidates.isEmpty()) return null
        val order = CollectionCatalogue.collectibleAbilities(hero)
        val inCatalogueOrder = candidates.sortedBy { order.indexOf(it).let { i -> if (i < 0) Int.MAX_VALUE else i } }
        val newPlace = inCatalogueOrder.filter { card -> RulesetCatalogue.cardDefinition(card, config).alternativeTo?.let { it in deck } == true }
        val tied = newPlace.ifEmpty { inCatalogueOrder }
        return tied[loanedCount.mod(tied.size)]
    }

    // ---- blessings ----
    const val PERK_OFFER_SIZE = 3
    const val PERK_MAX_HP = 6
    const val PERK_BRIDGE_FIXED = 3
    const val PERK_SHATTER_BONUS_PCT = 60
    const val PERK_START_SPARKS = 1
    const val PERK_START_GUARD = 8
    const val PERK_ELO_BRONZE_BONUS_FIXED = 2
    const val PERK_FREEZE_FOLLOWUP_PCT = 10
    const val PERK_BRIDGE_RECEIVED_GUARD = 4
    /** "Brasa Rancorosa" (dano_rhen, 0.5.0): Rhen's next Attack card after he loses Vida to an enemy (does not stack). */
    const val PERK_GRUDGE_NEXT_ATTACK_PCT = 25
    /** "Olhar do Inverno" (dano_ilsa, 0.5.0): Ilsa's hits on a Congelado enemy (or one with lingering frost, 0.5.1). */
    const val PERK_FROZEN_TARGET_ILSA_PCT = 25
    /**
     * "Olhar do Inverno" (0.5.1): turns the frost of Ilsa's Congelar lingers after the turn of the freeze (the bonus still applies).
     * 0.5.0 had 0 (Congelado this turn only: -0.2 pp, almost never triggered); 2 measured -2.2 pp (calibração §13).
     */
    const val PERK_FROZEN_TARGET_ILSA_LINGER_TURNS = 2
    /** "Martelo e Bigorna" (dano_dupla, 0.5.0): the second hero's first hit on an enemy the partner already hit this turn. */
    const val PERK_SECOND_HIT_SAME_TARGET_PCT = 20
    /** "Luz-fátua" (relic, 0.5.0): the Vida the first hero who would fall keeps, once per journey (orchestrator decision after the 0.5.0 probe). */
    const val PERK_LAST_STAND_HP = 1
    /**
     * "Luz-fátua" (0.5.1): it only holds a hero who still had at least this % of the Vida máx. before the blow (a blow that would fell
     * a steady hero, not the last of a slow bleed). 0 was the 0.5.0 rule (-6.8 pp on Kael for nov+nov, above the 5 pp limit); 20 measured
     * -3.0 pp (calibração §13: 15% -4.3, 25% -2.1, 30% -1.2, 40% 0).
     */
    const val PERK_LAST_STAND_MIN_HP_PCT = 20

    /** Luz-fátua (single rule, read by the only hero-damage path): would it hold a hero at [hp] of [maxHp] who would lose [hpLost]? */
    fun lastStandHolds(hp: Int, maxHp: Int, hpLost: Int): Boolean =
        hp > 0 && hpLost >= hp && hp * 100 >= PERK_LAST_STAND_MIN_HP_PCT * maxHp

    val perks: List<JourneyPerk> = listOf(
        JourneyPerk(
            JourneyPerkId.DANO_RHEN, "Brasa Rancorosa",
            "Quando Rhen perde Vida para um inimigo, o próximo Ataque dele causa +$PERK_GRUDGE_NEXT_ATTACK_PCT% (não acumula).",
            affinity = PerkAffinity.RHEN, lorePt = "Toda ferida vira carvão; todo carvão vira um golpe que não esquece.",
            emblemKey = "perk_brasa_rancorosa", trigger = true
        ),
        JourneyPerk(
            JourneyPerkId.DANO_ILSA, "Olhar do Inverno",
            "Golpes de Ilsa em alvo Congelado, ou ainda com geada (até $PERK_FROZEN_TARGET_ILSA_LINGER_TURNS turnos depois do Congelar), causam +$PERK_FROZEN_TARGET_ILSA_PCT%.",
            affinity = PerkAffinity.ILSA, lorePt = "O que o gelo prende, os olhos de Ilsa leem até a última rachadura, mesmo depois que ele derrete.",
            emblemKey = "perk_olhar_do_inverno", trigger = true
        ),
        JourneyPerk(
            JourneyPerkId.DANO_DUPLA, "Martelo e Bigorna",
            "Quando os dois atingem o mesmo inimigo no mesmo turno, o primeiro golpe do segundo herói nele causa +$PERK_SECOND_HIT_SAME_TARGET_PCT%.",
            cooperative = true, affinity = PerkAffinity.DUPLA, lorePt = "Um segura, o outro bate: assim a Ordem do Elo forjou suas lâminas.",
            emblemKey = "perk_martelo_e_bigorna", trigger = true
        ),
        JourneyPerk(
            JourneyPerkId.VIDA_MAXIMA, "Vigor do Elo", "+$PERK_MAX_HP de Vida máx. para os dois heróis (e cura de $PERK_MAX_HP agora).",
            affinity = PerkAffinity.DUPLA, lorePt = "O fio entre as Faíscas pulsa, e cada coração passa a bater pelos dois.", emblemKey = "perk_vigor_do_elo"
        ),
        JourneyPerk(
            JourneyPerkId.PONTE_FORTE, "Ponte Incandescente", "A Ponte Flamejante causa +$PERK_BRIDGE_FIXED de dano fixo.",
            affinity = PerkAffinity.DUPLA, lorePt = "A ponte entre os dois arde tão quente que queima quem ousa cruzá-la.", emblemKey = "perk_ponte_incandescente"
        ),
        JourneyPerk(
            JourneyPerkId.ESTILHACAR_FORTE, "Cristal Quebradiço", "Estilhaçar dá +$PERK_SHATTER_BONUS_PCT% em vez do bônus padrão.",
            affinity = PerkAffinity.ILSA, lorePt = "Ilsa canta uma nota fina, e o cristal esquece como ser inteiro.", emblemKey = "perk_cristal_quebradico"
        ),
        JourneyPerk(
            JourneyPerkId.CENTELHA_INICIAL, "Centelha Desperta", "Cada herói começa cada luta com +$PERK_START_SPARKS Centelha.",
            affinity = PerkAffinity.DUPLA, lorePt = "Antes do primeiro golpe, as Faíscas já se reconhecem no escuro.", emblemKey = "perk_centelha_desperta"
        ),
        JourneyPerk(
            JourneyPerkId.GUARDA_INICIAL, "Escudo do Alvorecer",
            "Cada herói começa cada luta com $PERK_START_GUARD de Guarda, que vale só no primeiro turno (a Guarda zera ao virar o turno).",
            affinity = PerkAffinity.DUPLA, lorePt = "A primeira luz do Sino ainda protege quem marcha sob ela.", emblemKey = "perk_escudo_do_alvorecer"
        ),
        JourneyPerk(
            JourneyPerkId.ELO_BRONZE, "Elo Reforçado", "O Elo de Inspiração Bronze dá +$PERK_ELO_BRONZE_BONUS_FIXED de dano a mais ao próximo Ataque de Rhen.",
            affinity = PerkAffinity.RHEN, lorePt = "Um elo de bronze martelado três vezes não se parte no quarto golpe.", emblemKey = "perk_elo_reforcado"
        ),
        JourneyPerk(
            JourneyPerkId.DUPLA_GELO_E_BRASA, "Gelo e Brasa",
            "Quando Ilsa congela um alvo, o próximo Ataque de Rhen nele causa +$PERK_FREEZE_FOLLOWUP_PCT%.", cooperative = true,
            affinity = PerkAffinity.DUPLA, lorePt = "O gelo de Ilsa trinca; a brasa de Rhen entra pela fenda.", emblemKey = "perk_gelo_e_brasa", trigger = true
        ),
        JourneyPerk(
            JourneyPerkId.DUPLA_PONTE_PROTETORA, "Ponte Protetora",
            "Quem recebe uma Ponte Flamejante ganha $PERK_BRIDGE_RECEIVED_GUARD de Guarda.", cooperative = true,
            affinity = PerkAffinity.DUPLA, lorePt = "Cada chama enviada leva junto um pedaço de escudo.", emblemKey = "perk_ponte_protetora", trigger = true
        ),
        JourneyPerk(
            JourneyPerkId.LUZ_FATUA, "Luz-fátua",
            "Uma vez por jornada, o golpe que derrubaria um herói que ainda tinha pelo menos $PERK_LAST_STAND_MIN_HP_PCT% da Vida o deixa com $PERK_LAST_STAND_HP de Vida; depois a luz se apaga.",
            affinity = PerkAffinity.DUPLA, lorePt = "A luz que dançava sob a lama arde uma única vez entre a morte e quem ainda estava de pé, e se apaga.",
            emblemKey = "perk_luz_fatua", trigger = true, relic = true
        )
    )

    private val perkById = perks.associateBy { it.id }

    init {
        require(perkById.size == JourneyPerkId.entries.size) { "JourneyBalance.perks deve descrever cada JourneyPerkId uma vez." }
    }

    fun perk(id: JourneyPerkId): JourneyPerk = perkById.getValue(id)

    private const val PERK_SALT = 0x6A09E667F3BCC908L

    /**
     * The blessings offered after completing act [actIndex] (0-based): [PERK_OFFER_SIZE] distinct ones not yet [taken], drawn
     * with a deterministic shuffle seeded by the journey seed and the act, so the same journey always offers the same three.
     */
    fun offerPerks(journeySeed: Long, actIndex: Int, taken: Collection<JourneyPerkId>): List<JourneyPerkId> {
        // Relics (offered = false) are never drawn; the pool order of the drawable ones is the 0.3.0 one, so the draws are unchanged.
        val pool = JourneyPerkId.entries.filter { it.offered && it !in taken }
        val rng = DeterministicRng.create(journeySeed xor PERK_SALT xor ((actIndex + 1).toLong() * -0x61c8864680b583ebL))
        return DeterministicRng.shuffle(rng, pool).first.take(PERK_OFFER_SIZE)
    }

    /**
     * The combat modifiers of the blessings [perks] at group [level]; [rhenMaxHp]/[ilsaMaxHp] are the current Vida máx.
     * [lastStandSpent]: Luz-fátua already saved someone in this journey ([br.com.ressonancia.core.model.JourneyState.lastStandSpent]).
     * [eraId]: the era of the act; its rule ([EraCatalogue], Sobrecarga) travels in [CombatModifiers.overloadVariantId].
     * [overloadVariantId] (Etapa 7, B7.8): the Sobrecarga variant of the act as the Narrador's decision recorded it; the era's by default,
     * so every caller that does not pass it gets exactly the value of before.
     */
    fun modifiersFor(
        level: Int,
        perks: Collection<JourneyPerkId>,
        rhenMaxHp: Int,
        ilsaMaxHp: Int,
        lastStandSpent: Boolean = false,
        eraId: String = EraCatalogue.PRESENTE,
        overloadVariantId: String? = EraCatalogue.overloadVariantIdOf(eraId)
    ): CombatModifiers {
        fun has(p: JourneyPerkId) = p in perks
        return CombatModifiers(
            level = level,
            rhenMaxHp = rhenMaxHp,
            ilsaMaxHp = ilsaMaxHp,
            // 0.5.0: the three damage blessings are triggers now (no flat %); rhenDamagePct/ilsaDamagePct stay 0 (still read for fights saved before).
            shatterBonusPct = if (has(JourneyPerkId.ESTILHACAR_FORTE)) PERK_SHATTER_BONUS_PCT else 0,
            eloBronzeBonusFixed = if (has(JourneyPerkId.ELO_BRONZE)) PERK_ELO_BRONZE_BONUS_FIXED else 0,
            freezeFollowupPct = if (has(JourneyPerkId.DUPLA_GELO_E_BRASA)) PERK_FREEZE_FOLLOWUP_PCT else 0,
            bridgeReceivedGuard = if (has(JourneyPerkId.DUPLA_PONTE_PROTETORA)) PERK_BRIDGE_RECEIVED_GUARD else 0,
            grudgeNextAttackPct = if (has(JourneyPerkId.DANO_RHEN)) PERK_GRUDGE_NEXT_ATTACK_PCT else 0,
            frozenTargetIlsaPct = if (has(JourneyPerkId.DANO_ILSA)) PERK_FROZEN_TARGET_ILSA_PCT else 0,
            frozenTargetIlsaLingerTurns = if (has(JourneyPerkId.DANO_ILSA)) PERK_FROZEN_TARGET_ILSA_LINGER_TURNS else 0,
            secondHitSameTargetPct = if (has(JourneyPerkId.DANO_DUPLA)) PERK_SECOND_HIT_SAME_TARGET_PCT else 0,
            lastStand = has(JourneyPerkId.LUZ_FATUA) && !lastStandSpent,
            overloadVariantId = overloadVariantId
        )
    }

    /** Fixed damage on Ponte cards at the start of a fight: the rest bonus of the journey plus the blessing. */
    fun bridgeBonusFixed(restBridgeBonus: Int, perks: Collection<JourneyPerkId>): Int =
        restBridgeBonus + if (JourneyPerkId.PONTE_FORTE in perks) PERK_BRIDGE_FIXED else 0

    fun startSparks(perks: Collection<JourneyPerkId>): Int = if (JourneyPerkId.CENTELHA_INICIAL in perks) PERK_START_SPARKS else 0

    fun startGuard(perks: Collection<JourneyPerkId>): Int = if (JourneyPerkId.GUARDA_INICIAL in perks) PERK_START_GUARD else 0

    // ---- enemies by group level (section 2: explicit derived numbers, no hidden multiplier) ----
    data class EnemyScale(
        val level: Int,
        val ecoLoboMaxHp: Int, val ecoLoboBiteDamage: Int, val ecoLoboHowlBuff: Int,
        val sentinelaMaxHp: Int, val sentinelaGuardGain: Int, val sentinelaStrikeDamage: Int,
        val ancestralMaxHp: Int, val ancestralGuardGain: Int, val ancestralStrikeDamage: Int,
        val ancestralMarkPrimaryDamage: Int, val ancestralMarkSecondaryDamage: Int
    )

    /**
     * Calibrated in docs/jornada-0.3.0-calibracao.md (simulation, 1000 seeds; NOT human playtests). Only the rows the first world
     * fights matter: level 1 (vila: 2 Eco-Lobos; rastros: Sentinela + Eco-Lobo), level 2 (caravana: 3 Eco-Lobos), level 4 (ravinas:
     * 2 Eco-Lobos; Sentinela Ancestral + Eco-Lobo) and Kael at level 5. Levels 3 and 5 are kept monotone for custom journeys. The
     * Eco-Lobo bite grows 12 -> 22 while the heroes grow 140 -> 212 Vida, so the Vida perdida % of the simulated pairs does not fall from act to act (degrau Kael/ato 4 about 1.1).
     */
    val enemyScales: List<EnemyScale> = listOf(
        EnemyScale(1, 90, 12, 5, 90, 10, 14, 120, 10, 10, 16, 7),
        EnemyScale(2, 90, 12, 5, 92, 11, 15, 150, 12, 12, 18, 8),
        EnemyScale(3, 98, 16, 5, 96, 12, 16, 190, 14, 16, 20, 10),
        EnemyScale(4, 108, 22, 4, 104, 13, 17, 230, 14, 26, 30, 15),
        EnemyScale(5, 116, 24, 4, 112, 14, 18, 260, 16, 28, 33, 16)
    )

    fun enemyScale(level: Int): EnemyScale = enemyScales[level.coerceIn(1, enemyScales.size) - 1]

    /**
     * Numbers of the Quebra em Dupla by group level (5.0-J.5, §5 of docs/quebra-em-dupla-5.0-J.5.md; T, not simulated yet): the Lobo Alfa and
     * the Sentinela's new cycle. Only a ruleset with [RulesetConfig.duoBreak] reads them; every other number of the level stays [enemyScales].
     */
    data class DuoBreakScale(
        val level: Int,
        val alphaMaxHp: Int, val alphaBiteDamage: Int, val packCallBonus: Int, val alphaBreak: Int,
        val coverGuard: Int, val strikeDamage: Int, val heavyStrikeDamage: Int, val sentinelaBreak: Int
    )

    val duoBreakScales: List<DuoBreakScale> = listOf(
        DuoBreakScale(1, 120, 12, 4, 2, 14, 14, 20, 2),
        DuoBreakScale(2, 120, 12, 3, 3, 15, 15, 21, 2),
        DuoBreakScale(3, 130, 16, 4, 3, 16, 16, 23, 3),
        DuoBreakScale(4, 144, 22, 4, 3, 18, 17, 25, 3),
        DuoBreakScale(5, 155, 24, 4, 3, 20, 18, 26, 3)
    )

    /** "Quebra N" of the Especiais (T): Marco Ancestral and Juízo das Cinzas, at any level. */
    const val ANCESTRAL_BREAK = 3
    const val KAEL_BREAK = 5

    fun duoBreakScale(level: Int): DuoBreakScale = duoBreakScales[level.coerceIn(1, duoBreakScales.size) - 1]

    fun duoBreakConfig(level: Int, encounters: Map<String, JourneyEncounterOverride>): DuoBreakConfig {
        val s = duoBreakScale(level)
        return DuoBreakConfig(
            alphaMaxHp = s.alphaMaxHp, alphaBiteDamage = s.alphaBiteDamage, packCallBonus = s.packCallBonus, alphaBreak = s.alphaBreak,
            sentinelaHeavyStrikeDamage = s.heavyStrikeDamage, sentinelaBreak = s.sentinelaBreak,
            ancestralBreak = ANCESTRAL_BREAK, kaelBreak = KAEL_BREAK, encounters = encounters
        )
    }

    /**
     * Kael at group level 5 (the boss of the first world); other levels keep the ruleset's Kael. Phase 2 is at half the Vida (the engine's rule,
     * `maxHp / 2`). Calibrated: about 6 turns for competent pairs and 8 for nov+nov, nov+nov first-attempt defeat about 7-9%.
     */
    data class KaelScale(
        val maxHp: Int,
        val judgmentPrimary: Int, val judgmentPrimaryPhase2: Int,
        val judgmentSecondary: Int, val judgmentSecondaryPhase2: Int,
        val blade: Int, val bladePhase2: Int,
        val sweep: Int, val sweepPhase2: Int,
        val wallDamagePhase2: Int,
        val coldEmber: Int, val coldEmberPhase2: Int,
        val doubleCharge: Int, val doubleChargePhase2: Int
    )

    const val KAEL_LEVEL = 5
    val kaelLevel5 = KaelScale(
        maxHp = 640,
        judgmentPrimary = 30, judgmentPrimaryPhase2 = 37,
        judgmentSecondary = 13, judgmentSecondaryPhase2 = 19,
        blade = 20, bladePhase2 = 27,
        sweep = 12, sweepPhase2 = 17,
        wallDamagePhase2 = 7,
        coldEmber = 10, coldEmberPhase2 = 15,
        doubleCharge = 8, doubleChargePhase2 = 14
    )

    /** [base] with the enemy numbers of group [level]. The Kael Fase 2 threshold is always half of his Vida máx. (the engine's rule). */
    fun levelConfig(base: RulesetConfig, level: Int): RulesetConfig {
        val s = enemyScale(level)
        val ofLevel = base.copy(
            ecoLoboMaxHp = s.ecoLoboMaxHp, ecoLoboBiteDamage = s.ecoLoboBiteDamage, ecoLoboHowlBuff = s.ecoLoboHowlBuff,
            sentinelaMaxHp = s.sentinelaMaxHp, sentinelaGuardGain = s.sentinelaGuardGain, sentinelaStrikeDamage = s.sentinelaStrikeDamage,
            ancestralMaxHp = s.ancestralMaxHp, ancestralGuardGain = s.ancestralGuardGain, ancestralStrikeDamage = s.ancestralStrikeDamage,
            ancestralMarkPrimaryDamage = s.ancestralMarkPrimaryDamage, ancestralMarkSecondaryDamage = s.ancestralMarkSecondaryDamage,
            kaelPhase2ThresholdHp = base.kaelMaxHp / 2
        )
        val withEnemies = base.duoBreak?.let { rule ->
            val d = duoBreakScale(level)
            ofLevel.copy(sentinelaGuardGain = d.coverGuard, sentinelaStrikeDamage = d.strikeDamage, duoBreak = duoBreakConfig(level, rule.encounters))
        } ?: ofLevel
        if (level < KAEL_LEVEL) return withEnemies
        val k = kaelLevel5
        return withEnemies.copy(
            kaelMaxHp = k.maxHp, kaelPhase2ThresholdHp = k.maxHp / 2,
            kaelJudgmentPrimaryDamage = k.judgmentPrimary, kaelJudgmentPrimaryDamagePhase2 = k.judgmentPrimaryPhase2,
            kaelJudgmentSecondaryDamage = k.judgmentSecondary, kaelJudgmentSecondaryDamagePhase2 = k.judgmentSecondaryPhase2,
            kaelBladeDamage = k.blade, kaelBladeDamagePhase2 = k.bladePhase2,
            kaelSweepDamage = k.sweep, kaelSweepDamagePhase2 = k.sweepPhase2,
            kaelWallDamagePhase2 = k.wallDamagePhase2,
            kaelColdEmberDamage = k.coldEmber, kaelColdEmberDamagePhase2 = k.coldEmberPhase2,
            kaelDoubleChargeDamage = k.doubleCharge, kaelDoubleChargeDamagePhase2 = k.doubleChargePhase2
        )
    }

    /**
     * The config a journey fight runs with: level enemy numbers, hero Vida máx. and the blessings that change a ruleset number
     * (Estilhaçar, Elo Bronze), plus the Sobrecarga of the era ([CombatModifiers.overloadVariantId] -> [RulesetConfig.overload]; a variant
     * that never overloads leaves it null). Pure and deterministic; [RulesetCatalogue.configFor] calls it for every state with modifiers.
     */
    fun deriveConfig(base: RulesetConfig, mods: CombatModifiers): RulesetConfig {
        var c = levelConfig(base, mods.level)
        mods.overloadVariantId?.let { OverloadCatalogue.variant(it) }?.takeIf { it.enabled }?.let { c = c.copy(overload = it) }
        if (mods.rhenMaxHp > 0) c = c.copy(rhenMaxHp = mods.rhenMaxHp)
        if (mods.ilsaMaxHp > 0) c = c.copy(ilsaMaxHp = mods.ilsaMaxHp)
        if (mods.shatterBonusPct > 0) c = c.copy(shatterBonusPct = mods.shatterBonusPct)
        if (mods.eloBronzeBonusFixed > 0) {
            val eloId = if (c.baseKitJ4) CardAbilityId.ELO_DE_RESSONANCIA else CardAbilityId.ELO_INSPIRACAO
            val elo = RulesetCatalogue.cardDefinition(eloId, c)
            val bronze = elo.spec(CardRank.BRONZE)
            val bonus = bronze.rhenNextAttackBonusFixed + mods.eloBronzeBonusFixed
            val whoText = if (c.partnerNeutralCopy) "do parceiro" else "de Rhen"
            val stronger = elo.copy(ranks = elo.ranks + (CardRank.BRONZE to bronze.copy(
                rhenNextAttackBonusFixed = bonus,
                effectTextPt = "A próxima carta de Ataque $whoText jogada neste turno causa +$bonus de dano."
            )))
            c = c.copy(cardOverrides = c.cardOverrides + (eloId to stronger))
        }
        return c
    }
}

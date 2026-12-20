package br.com.ressonancia.core.chronicle

import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.AchievementKind
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyAct
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyConsequence
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.JourneyOption
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.SiteCatalogue
import br.com.ressonancia.core.content.withEncounters
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.CardAbilityId

/**
 * What an echo reads (eras-e-economia §3.3, B): a fact of the Crônica. Only the frozen copy of a journey
 * ([br.com.ressonancia.core.model.JourneyState.chronicleSnapshot]) is ever passed in, so a Crônica changed elsewhere never reaches a
 * journey in progress, and a pivot not decided yet never holds (the act keeps its default variant).
 */
sealed interface EchoCondition {
    fun holdsIn(snapshot: Chronicle): Boolean

    /** The pivot [pivotId] has the outcome [outcomeId] (one map lookup by key; nothing iterates the Crônica). */
    data class PivotIs(val pivotId: String, val outcomeId: String) : EchoCondition {
        override fun holdsIn(snapshot: Chronicle): Boolean = snapshot.outcomes[pivotId] == outcomeId
    }
}

/**
 * Where an echo acts: the act set at site [siteId] ([SiteCatalogue]) in era [eraId]; [optionId] names the option a
 * [EchoEffect.ReplaceOption] replaces (null for the other effects). The act is found through its scene ([SiteCatalogue.siteOfScene]),
 * never by its position, so the same echo fits any journey that passes by that site in that era.
 */
data class EchoTarget(val eraId: String, val siteId: String, val optionId: String? = null)

/** What an active echo does to its act (eras-e-economia §3.3). None of them changes a fight number (rule 5 does not apply). */
sealed interface EchoEffect {
    /** A new option at the end of the act. */
    data class AddOption(val option: JourneyOption) : EchoEffect

    /** Only the scene: [narrativePt] replaces the act's narration (the options stay the same). */
    data class SceneVariant(val narrativePt: String) : EchoEffect

    /** [option] takes the place of the option [EchoTarget.optionId] of the act. */
    data class ReplaceOption(val option: JourneyOption) : EchoEffect
}

/**
 * One causal echo (eras-e-economia §3.3, B4.8): "if [condition] holds in the frozen Crônica, then at [target] [effect] happens". Data of
 * the content: the engine never tests an option or a pivot by id. [variantId] names the variant the echo makes, so it has its own codex key
 * `ach:{eraId}:{siteId}:{variantId}:SCENE` ([AchievementCatalogue], worth 0). [notePt] follows "Eco da Crônica: " in the preview of an
 * option the echo creates or changes; [changesPt] follows "Isto muda Voltéria: " in the preview of the option that decides the pivot
 * (rule 4), shown only to a profile that has the target era (rule 7; the app decides that, the engine does not know the profile).
 */
data class EchoRule(
    val id: String,
    val variantId: String,
    val condition: EchoCondition.PivotIs,
    val target: EchoTarget,
    val effect: EchoEffect,
    val notePt: String,
    val changesPt: String
) {
    /** The option this echo creates or changes, or null for a scene variant. */
    val option: JourneyOption? get() = when (effect) {
        is EchoEffect.AddOption -> effect.option
        is EchoEffect.ReplaceOption -> effect.option
        is EchoEffect.SceneVariant -> null
    }
}

/**
 * The echoes of this version (B4.8): all from the Presente to Voltéria, read from the frozen Crônica. Fixed order (it is the order they are
 * applied in). None of them writes a pivot: an echo reads facts and never creates one (rule 2).
 */
object EchoCatalogue {
    const val E1_MERCADO_SUSPENSO = "E1"
    const val E2_BONDE_VAZIO = "E2"
    const val E3_PRACA_ESTATUA = "E3"
    const val E4_ROTA_MANUTENCAO = "E4"
    const val E5_MARCAS_SENTINELA = "E5"

    private const val VOLTERIA = EraCatalogue.FUTURO_VOLTERIA

    val echoes: List<EchoRule> = listOf(
        // E1: the id and the variant keep the name "mercado_suspenso" (codex key and saves); on screen it is the Feira da Caravana, so it
        // never clashes with the Mercado Suspenso of act 1, which exists whatever the Crônica.
        EchoRule(
            id = E1_MERCADO_SUSPENSO,
            variantId = "mercado_suspenso",
            condition = EchoCondition.PivotIs(ChronicleCatalogue.CARAVANA, ChronicleCatalogue.CARAVANA_SALVA),
            target = EchoTarget(VOLTERIA, SiteCatalogue.PONTE_BRASAS),
            effect = EchoEffect.AddOption(
                JourneyOption(
                    optionId = "opt_v2_mercado_suspenso",
                    labelPt = "Visitar a Feira da Caravana",
                    narrativePt = "Sob o viaduto, a Feira da Caravana arma suas barracas com o brasão da caravana que a dupla escoltou em " +
                        "Solvarra. Os feirantes cuidam das feridas e abrem a loja, sem luta.",
                    consequences = listOf(JourneyConsequence.Heal(full = false), JourneyConsequence.OpenMerchant)
                )
            ),
            notePt = "a caravana que vocês escoltaram virou a Feira da Caravana, sob o viaduto",
            changesPt = "a caravana vira a Feira da Caravana, com loja aberta sob o viaduto da Avenida de Neon"
        ),
        EchoRule(
            id = E2_BONDE_VAZIO,
            variantId = "bonde_vazio",
            condition = EchoCondition.PivotIs(ChronicleCatalogue.CARAVANA, ChronicleCatalogue.CARAVANA_PERDIDA),
            target = EchoTarget(VOLTERIA, SiteCatalogue.PONTE_BRASAS),
            effect = EchoEffect.SceneVariant(
                "O viaduto do trem magnético corta a cidade sobre o leito seco de um rio antigo. Um bonde de carga, com poucos passageiros, " +
                    "trava sob um enxame de drones; atrás dele, os vagões que um dia levaram mercadores seguem vazios, com as portas batendo " +
                    "a cada solavanco. — Por aqui passava uma caravana — murmura Ilsa. Ninguém em Voltéria se lembra dela. Por baixo do " +
                    "viaduto, um túnel de manutenção zumbe com fios soltos."
            ),
            notePt = "a caravana ficou para trás em Solvarra, e o bonde segue vazio",
            changesPt = "o bonde da Avenida de Neon segue vazio"
        ),
        EchoRule(
            id = E3_PRACA_ESTATUA,
            variantId = "praca_estatua",
            condition = EchoCondition.PivotIs(ChronicleCatalogue.VILA_DESTINO, ChronicleCatalogue.VILA_PROTEGIDA),
            target = EchoTarget(VOLTERIA, SiteCatalogue.VILA),
            effect = EchoEffect.SceneVariant(
                "A Fenda deixa Rhen e Ilsa numa estação de trem magnético que nenhum dos dois conhece. A chuva escorre pelo neon, " +
                    "e Rhen ataca uma catraca que pisca sem parar antes de perceber que ela não é um Eco. Na praça redonda em frente à " +
                    "estação, ao lado do velho poço de pedra, uma estátua gasta mostra uma espada e um fio de luz, lado a lado. " +
                    "— Somos nós — diz Ilsa, baixinho. Acima dos trilhos, Voltéria repete o mesmo anúncio calmo: hoje é o dia perfeito. " +
                    "Drones de varredura descem sobre o Mercado Suspenso, e um sinal de Lasca pulsa no fundo do distrito."
            ),
            notePt = "a vila que vocês defenderam ergueu uma estátua da dupla",
            changesPt = "o Distrito Velho ganha uma praça com a estátua da dupla"
        ),
        EchoRule(
            id = E4_ROTA_MANUTENCAO,
            variantId = "rota_manutencao",
            condition = EchoCondition.PivotIs(ChronicleCatalogue.VILA_DESTINO, ChronicleCatalogue.VILA_RASTROS),
            target = EchoTarget(VOLTERIA, SiteCatalogue.VILA),
            effect = EchoEffect.AddOption(
                JourneyOption(
                    optionId = "opt_v1_manutencao",
                    labelPt = "Pegar a rota de manutenção",
                    narrativePt = "Uma trilha de serviço corre por baixo dos trilhos, marcada com a mesma pedra dos rastros que a dupla " +
                        "seguiu até Kael. Dá para atravessar o distrito sem luta e recolher uma técnica guardada nos dutos.",
                    consequences = listOf(
                        JourneyConsequence.LoanChoice(listOf(CardAbilityId.FORNALHA_AZUL, CardAbilityId.FIO_CONDUTOR))
                    )
                )
            ),
            notePt = "os rastros que vocês seguiram abriram uma rota de manutenção",
            changesPt = "abre a rota de manutenção no Distrito Velho"
        ),
        EchoRule(
            id = E5_MARCAS_SENTINELA,
            variantId = "marcas_sentinela",
            condition = EchoCondition.PivotIs(ChronicleCatalogue.SENTINELA, ChronicleCatalogue.SENTINELA_VENCIDA),
            target = EchoTarget(VOLTERIA, SiteCatalogue.RUINAS_SENTINELA),
            // The pivot is written when the option is confirmed, before the fight: the scene shows the marks of the fight, never who won it.
            effect = EchoEffect.SceneVariant(
                "A escadaria da torre sobe em espiral até as antenas que espalham o dia perfeito pela cidade. Na base, o concreto guarda " +
                    "marcas que ninguém consertou: lajes rachadas por golpes pesados e uma faixa de gelo que nunca derreteu, onde um dia " +
                    "dois heróis enfrentaram uma Sentinela. Ao lado delas, o Executor Cromo, um segurança de elite com uma Lasca no peito, " +
                    "guarda o elevador. No alto, três anéis de antena giram engrenados, fora de sintonia."
            ),
            notePt = "a luta contra a Sentinela deixou marcas na base da torre",
            changesPt = "a base da Torre de Transmissão guarda as marcas da luta contra a Sentinela"
        )
    )

    private val byId: Map<String, EchoRule> = echoes.associateBy { it.id }

    init {
        require(byId.size == echoes.size) { "Ids de eco repetidos." }
        require(echoes.map { it.target.siteId to it.variantId }.distinct().size == echoes.size) { "Variante de eco repetida no mesmo local." }
        for (e in echoes) {
            require(EraCatalogue.has(e.target.eraId)) { "Eco ${e.id} com era desconhecida." }
            require(SiteCatalogue.site(e.target.siteId)?.inEra(e.target.eraId) != null) { "Eco ${e.id} num local que não existe na era." }
            val pivot = ChronicleCatalogue.pivot(e.condition.pivotId)
            require(pivot != null && e.condition.outcomeId in pivot.outcomes) { "Eco ${e.id} lê um pivô desconhecido." }
            require((e.effect is EchoEffect.ReplaceOption) == (e.target.optionId != null)) { "Eco ${e.id}: só a troca de opção aponta uma opção." }
            require(e.notePt.isNotBlank() && e.changesPt.isNotBlank()) { "Eco ${e.id} sem texto." }
        }
    }

    fun echo(id: String): EchoRule? = byId[id]
}

/**
 * The single place where echoes are evaluated (eras-e-economia §3.3). Pure: the same definition, act and frozen Crônica always give the
 * same act. Everything that reads the options of an act (engine, Crônica, achievement keys, screens) goes through [effectiveAct], so an
 * option an echo creates is shown, accepted and resolved like the others.
 */
object EchoRules {
    /** The site of act [actIndex] of [definition] in its era, or null (an act outside the codex, like the Presente's camp). */
    private fun siteIdOf(definition: JourneyDefinition, actIndex: Int): String? =
        SiteCatalogue.siteOfScene(definition.eraIdOf(actIndex), definition.act(actIndex).sceneId)?.id

    /** The echoes that point at act [actIndex] of [definition], whatever the Crônica, in catalogue order. */
    fun echoesAt(definition: JourneyDefinition, actIndex: Int, catalogue: List<EchoRule> = EchoCatalogue.echoes): List<EchoRule> {
        val siteId = siteIdOf(definition, actIndex) ?: return emptyList()
        val eraId = definition.eraIdOf(actIndex)
        return catalogue.filter { it.target.eraId == eraId && it.target.siteId == siteId }
    }

    /** The echoes active at act [actIndex] with the frozen Crônica [snapshot], in catalogue order (a pivot not decided activates none). */
    fun activeEchoes(
        definition: JourneyDefinition,
        actIndex: Int,
        snapshot: Chronicle,
        catalogue: List<EchoRule> = EchoCatalogue.echoes
    ): List<EchoRule> = echoesAt(definition, actIndex, catalogue).filter { it.condition.holdsIn(snapshot) }

    /** [act] with [echoes] applied in order (a scene variant replaces the narration; options are added or replaced in place). */
    fun applyEchoes(act: JourneyAct, echoes: List<EchoRule>): JourneyAct = echoes.fold(act) { a, e ->
        when (val effect = e.effect) {
            is EchoEffect.AddOption -> a.copy(options = a.options + effect.option)
            is EchoEffect.SceneVariant -> a.copy(narrativePt = effect.narrativePt)
            is EchoEffect.ReplaceOption -> a.copy(options = a.options.map { if (it.optionId == e.target.optionId) effect.option else it })
        }
    }

    /**
     * "Ato efetivo": act [actIndex] of [definition] plus the echoes active in the frozen Crônica [snapshot]. With no active echo it is the
     * definition's act itself (the Presente, every remote room and every journey started with an empty Crônica play exactly as before).
     */
    fun effectiveAct(
        definition: JourneyDefinition,
        actIndex: Int,
        snapshot: Chronicle,
        catalogue: List<EchoRule> = EchoCatalogue.echoes
    ): JourneyAct {
        val act = definition.act(actIndex)
        val active = activeEchoes(definition, actIndex, snapshot, catalogue)
        return if (active.isEmpty()) act else applyEchoes(act, active)
    }

    /** The effective act [actIndex] of the journey [adventure], read from its own frozen Crônica, with the fights of its ruleset (5.0-J.5). */
    fun effectiveAct(adventure: AdventureState, actIndex: Int): JourneyAct {
        val j = requireNotNull(adventure.journey) { "Não é uma jornada." }
        val act = effectiveAct(JourneyCatalogue.definition(j.definitionId), actIndex, j.chronicleSnapshot)
        val encounters = RulesetCatalogue.configFor(adventure).duoBreak?.encounters ?: return act
        return act.withEncounters(encounters)
    }

    /** The active echo that created or changed option [optionId] of act [actIndex], or null (a definition option, untouched). */
    fun echoOfOption(definition: JourneyDefinition, actIndex: Int, snapshot: Chronicle, optionId: String): EchoRule? =
        activeEchoes(definition, actIndex, snapshot).lastOrNull { it.option?.optionId == optionId }

    /**
     * Every option act [actIndex] can ever show: the definition's and each one an echo of that act can create or put in place, whatever the
     * Crônica (ids in first-seen order, no repeats). What the act can emit (reward keys) is read from here.
     */
    fun possibleOptions(definition: JourneyDefinition, actIndex: Int, catalogue: List<EchoRule> = EchoCatalogue.echoes): List<JourneyOption> =
        (definition.act(actIndex).options + echoesAt(definition, actIndex, catalogue).mapNotNull { it.option }).distinctBy { it.optionId }

    /**
     * Echoes of era [targetEraId] that confirming [option] decides (the "Isto muda …" line, rule 4): those whose pivot outcome is set by
     * the consequences [option] has in a journey with [provasEnabled]. [EchoDecision.always] is false when only some outcomes of its Prova
     * set it (ex.: the seals failed). In catalogue order, no repeats.
     */
    fun echoesDecidedBy(option: JourneyOption, provasEnabled: Boolean, targetEraId: String): List<EchoDecision> {
        val prova = option.prova?.takeIf { provasEnabled }
        val branches = if (prova == null) listOf(option.consequences) else listOf(prova.onSuccess + prova.onRelic, prova.onFailure)
        val pivotsByBranch = branches.map { b -> b.filterIsInstance<JourneyConsequence.SetPivot>().map { it.pivotId to it.outcomeId } }
        return EchoCatalogue.echoes.filter { it.target.eraId == targetEraId }.mapNotNull { e ->
            val fact = e.condition.pivotId to e.condition.outcomeId
            val hits = pivotsByBranch.count { fact in it }
            if (hits == 0) null else EchoDecision(e, always = hits == pivotsByBranch.size)
        }
    }

    /** The codex key of the variant [echo] makes: `ach:{eraId}:{siteId}:{variantId}:SCENE`. */
    fun sceneKeyOf(echo: EchoRule): String = AchievementCatalogue.keyOf(echo.target.eraId, echo.target.siteId, echo.variantId, AchievementKind.SCENE)

    /**
     * The codex keys of the echo variants journey [adventure] has shown and moved on from: for each act with a confirmed choice (the record
     * only exists after the confirmation), the echoes active there with its frozen Crônica. In the order of the choices, no repeats. Empty
     * for anything that is not a journey of a registered definition.
     */
    fun seenSceneKeys(adventure: AdventureState): List<String> {
        val j = adventure.journey ?: return emptyList()
        val definition = JourneyCatalogue.definitionOrNull(j.definitionId) ?: return emptyList()
        return j.choices.map { it.actIndex }.distinct().filter { it in definition.acts.indices }
            .flatMap { activeEchoes(definition, it, j.chronicleSnapshot) }.map { sceneKeyOf(it) }.distinct()
    }
}

/** An echo that confirming an option decides; [always] false when only some outcomes of its Prova do. */
data class EchoDecision(val echo: EchoRule, val always: Boolean)

package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.model.PartnerPublicState
import br.com.ressonancia.core.model.PingType
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.rules.ContextualHelpTopic

/** Public intentions invite coordination; they never promise a resolved effect. */
internal val PingType.coopLabel: String
    get() = when (this) {
        PingType.ATTACK -> "Vou atacar"
        PingType.DEFEND -> "Vou proteger"
        PingType.FREEZE -> "Vou tentar congelar"
        PingType.BRIDGE -> "Vamos de Ponte?"
        PingType.ULTIMATE_READY -> "Meu Supremo está pronto!"
        PingType.HEAL -> "Cura · em breve"
        PingType.BREAK -> displayName
    }

internal val PingType.coopHint: String
    get() = when (this) {
        PingType.ATTACK -> "Prepare uma abertura para o ataque."
        PingType.DEFEND -> "Pode contar com meu apoio."
        PingType.FREEZE -> "Quero impedir a próxima ação inimiga."
        PingType.BRIDGE -> "Deixe uma Ponte na borda para receber."
        PingType.ULTIMATE_READY -> "Se o seu também estiver pronto, vamos juntos!"
        PingType.HEAL -> "Ainda não há cartas de cura nesta aventura."
        PingType.BREAK -> description
    }

/**
 * L1-3 (UX-3): the partner's public signals as short lines ("Vou atacar", "Pede Elo na ação 2"). Only what [PartnerPublicState] already
 * shows; the partner's secret plan is never read. Empty when the partner has not signalled anything.
 */
internal fun partnerSignalLinesPt(partner: PartnerPublicState): List<String> = buildList {
    partner.pings.forEach { add(it.coopLabel) }
    partner.promotionRequest?.let { add("Pede Elo na ação ${it.actionSlotNumber}") }
}

/** The chip by the partner's portrait: the first signal and how many more; TalkBack reads all of them. */
internal data class PartnerSignalChipPt(val shortPt: String, val spokenPt: String)

internal fun partnerSignalChipPt(partner: PartnerPublicState): PartnerSignalChipPt? {
    val lines = partnerSignalLinesPt(partner)
    if (lines.isEmpty()) return null
    val more = if (lines.size > 1) " +${lines.size - 1}" else ""
    return PartnerSignalChipPt(lines.first() + more, "${partner.heroId.displayName} sinalizou: ${lines.joinToString(", ")}")
}

/** [bridgeNamePt]: the Ponte the pair plays in this fight (the Ponte topic is titled by it); null keeps the catalogue title. */
internal fun ContextualHelpTopic.coopTitle(bridgeNamePt: String? = null): String =
    when (this) {
        ContextualHelpTopic.SLOT_U -> "Supremos em dupla"
        ContextualHelpTopic.ESTADOS -> "Proteção e controle"
        else -> bridgeNamePt?.let { titlePt(it) } ?: titlePt
    }

/** [enemies]: the fight's, so the intentions' example names a special that is really there ([intentionsHelpPt]); empty keeps the text. */
internal fun ContextualHelpTopic.coopSummary(rules: RulesetConfig, enemies: List<br.com.ressonancia.core.model.EnemyCombatState> = emptyList()): String =
    when (this) {
        ContextualHelpTopic.PONTE -> "Envie uma Ponte para a borda esquerda da mão do parceiro. Ela chega Em trânsito: só poderá agir no próximo turno. Ao sair da mão, cada cópia vai para o descarte de quem começou com ela."
        ContextualHelpTopic.SLOT_U -> summaryPt(rules).replace("Slot U", "Supremo")
        ContextualHelpTopic.INTENCOES -> intentionsHelpPt(summaryPt(rules), enemies)
        else -> summaryPt(rules)
    }

internal fun ContextualHelpTopic.coopTip(rules: RulesetConfig, bridgeNamePt: String? = null): String =
    when (this) {
        ContextualHelpTopic.ESTADOS -> "Congelar impede a próxima ação inimiga. Depois, o inimigo resiste a novos controles até o fim dos ${rules.resistanceFutureTurnsAfterApplication} turnos seguintes. Fuligem tira seu M grátis no próximo turno; Postura Ouro ou Véu Ouro podem impedir esse efeito."
        else -> bridgeNamePt?.let { tacticalTipPt(rules, it) } ?: tacticalTipPt(rules)
    }

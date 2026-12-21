package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.model.PingType

/**
 * Rodada 3, correção R4-2 (MOB-2, `bridge-10-anuncia`): o que o plano final fez com o anúncio do início do turno. O plano continua carregando
 * [announced] em `pings` (o que o humano viu e o que a telemetria grava); este resultado diz ao app quais sinais o plano MANTÉM ([kept]) e
 * quais DESCUMPRE ([broken]), lidos por [UtilityCoordination.keptSignals], a mesma leitura que montou o anúncio. Só existe no resultado do
 * planejamento (nunca em save, fio ou [br.com.ressonancia.core.model.HeroTurnPlan]); nas outras políticas é null.
 */
data class AnnouncementOutcome(
    val announced: List<PingType>,
    /** Sinais anunciados que o plano mantém, na ordem do anúncio. */
    val kept: List<PingType>,
    /** Sinais anunciados que o plano descumpre ("mudou de plano"), na ordem do anúncio. */
    val broken: List<PingType>
) {
    /** True quando o plano mantém todos os sinais anunciados (também quando nada foi anunciado). */
    val isKept: Boolean get() = broken.isEmpty()

    companion object {
        /** Nada anunciado (bot Caído). */
        val NONE = AnnouncementOutcome(emptyList(), emptyList(), emptyList())
    }
}

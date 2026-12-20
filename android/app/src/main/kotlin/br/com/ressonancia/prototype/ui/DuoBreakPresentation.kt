package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.BreakProgress
import br.com.ressonancia.core.rules.DuoBreakRules
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.availableIn

/*
 * Quebra em Dupla (5.0-J.5, docs/quebra-em-dupla-5.0-J.5.md §6) na tela. Nada aqui decide regra: a contagem, quem responde ao Chamado e quem o
 * Cobrir protege vêm de DuoBreakRules; a prévia vem do motor simulando o próprio plano. Fora do 5.0-J.5 tudo devolve nulo ou a lista antiga.
 */

internal const val DUO_BREAK_TIP_KEY = "duo-break"
private const val BROKEN_PT = "Golpe quebrado"

// ------------------------------------------------------------------------------------------------------------------- sinal

/** The charged blow the pair can still break: announced, not broken, both heroes standing. */
private fun openChargedBlow(state: CombatState): Pair<EnemyCombatState, BreakProgress>? {
    val enemy = DuoBreakRules.chargedEnemy(state) ?: return null
    val progress = DuoBreakRules.progress(state, enemy.instanceId) ?: return null
    return (enemy to progress).takeIf { progress.available && !progress.broken }
}

/** Os sinais que a tela oferece agora: os do ruleset da luta, com "Quebrar" só enquanto há um golpe carregado por quebrar. */
internal fun offeredPings(state: CombatState): List<PingType> {
    val pings = PingType.availableIn(RulesetCatalogue.configFor(state))
    return if (PingType.BREAK in pings && openChargedBlow(state) == null) pings - PingType.BREAK else pings
}

/** The plan without a "Quebrar" that is no longer valid in [state] (the enemy changed since it was chosen). Other signals stay. */
internal fun HeroTurnPlan.withOfferedPings(state: CombatState): HeroTurnPlan =
    if (PingType.BREAK in pings && PingType.BREAK !in offeredPings(state)) copy(pings = pings - PingType.BREAK) else this

// ------------------------------------------------------------------------------------------------------------------- contador e anúncio

private fun hitsPt(n: Int) = if (n == 1) "1 acerto" else "$n acertos"

private fun missingPt(p: BreakProgress): String {
    val absent = HeroId.entries.filter { (p.byHero[it] ?: 0) == 0 }
    if (absent.isNotEmpty()) return "falta " + absent.joinToString(" e ") { it.displayName }
    val left = (p.threshold - p.hits).coerceAtLeast(1)
    return (if (left == 1) "falta " else "faltam ") + hitsPt(left)
}

/** "Quebra 2/3 · falta Ilsa"; "Golpe quebrado" depois da quebra; nulo com um herói Caído, quando não há quebra possível. */
internal fun duoBreakCounterPt(progress: BreakProgress): String? = when {
    progress.broken -> BROKEN_PT
    !progress.available -> null
    else -> "Quebra ${progress.hits.coerceAtMost(progress.threshold)}/${progress.threshold} · ${missingPt(progress)}"
}

/** A linha da Quebra em Dupla sob a intenção de um inimigo. [descriptionPt] é a frase inteira para leitores de tela. */
internal data class DuoBreakLine(val textPt: String, val descriptionPt: String, val charged: Boolean)

/**
 * O que [enemy] mostra do anúncio: o contador do golpe carregado, "respondendo ao Chamado" ou quem o Cobrir protege. [labels] são os nomes da
 * arena ([combatEnemyLabelsPt]). Na reprodução ([playback]) a contagem parcial não aparece: os eventos do turno não a trazem e a tela não conta
 * cartas, então fica só o N anunciado até o motor confirmar a quebra.
 */
internal fun duoBreakLineFor(state: CombatState, enemy: EnemyCombatState, labels: Map<String, String>, playback: Boolean = false): DuoBreakLine? {
    if (!enemy.isAlive || RulesetCatalogue.configFor(state).duoBreak == null) return null
    val progress = DuoBreakRules.progress(state, enemy.instanceId)
    if (progress != null) {
        val counter = duoBreakCounterPt(progress) ?: return null
        val title = enemy.currentIntention.titlePt
        if (progress.broken) return DuoBreakLine(counter, "$title: golpe quebrado pela dupla", charged = true)
        val rule = "Golpe carregado: $title. Quebra com ${hitsPt(progress.threshold)} no mesmo turno, pelo menos um de cada herói"
        if (playback) return DuoBreakLine("Golpe carregado · Quebra ${progress.threshold}", rule, charged = true)
        return DuoBreakLine(counter, "$rule. ${progress.hits.coerceAtMost(progress.threshold)} de ${hitsPt(progress.threshold)}, ${missingPt(progress)}", charged = true)
    }
    if (enemy.isControlledThisTurn || enemy.currentIntention.isCancelled) return null
    DuoBreakRules.callerOf(state, enemy.instanceId)?.let { caller ->
        return DuoBreakLine("respondendo ao Chamado", "Respondendo ao Chamado de ${labels[caller] ?: "Lobo Alfa"}", charged = false)
    }
    if (enemy.currentIntention.intentionId != DuoBreakRules.SENTINELA_COVER) return null
    // Se o protegido caiu antes, a própria Sentinela recebe a Guarda (§3.2).
    val protectedId = DuoBreakRules.guardTargetOf(state, enemy.instanceId)?.takeIf { id -> state.enemies.any { it.instanceId == id && it.isAlive } }
    val protectedName = protectedId?.let { labels[it] }
    return if (protectedName == null) DuoBreakLine("protege a si mesma", "A Guarda vai para ela mesma", charged = false)
        else DuoBreakLine("protege $protectedName", "A Guarda vai para $protectedName", charged = false)
}

// ------------------------------------------------------------------------------------------------------------------- prévia do próprio plano

/**
 * "Seu plano: 2 de 3 acertos. O resto depende de Ilsa." Os acertos são a diferença entre o estado com o próprio plano simulado pelo motor e o
 * estado confirmado: o que já estava confirmado não entra de novo, e o plano do parceiro nunca é lido. Nulo sem golpe carregado por quebrar ou
 * com o plano vazio (o contador do inimigo já basta).
 */
internal fun ownBreakPreviewPt(state: CombatState, ownPlan: HeroTurnPlan): String? {
    val (enemy, before) = openChargedBlow(state) ?: return null
    if (ownPlan.normalizedPaidActions().all { it.verb == ActionVerb.PASS }) return null
    val simulated = GameEngine.stateBeforePaidSlot(state, ownPlan, ownPlan.normalizedPaidActions().size)
    val after = DuoBreakRules.progress(simulated, enemy.instanceId)
        ?: return "Seu plano derruba ${enemy.kind.displayName} antes do golpe carregado."
    val hero = ownPlan.heroId
    val partner = hero.partner().displayName
    val own = ((after.byHero[hero] ?: 0) - (before.byHero[hero] ?: 0)).coerceAtLeast(0)
    val lead = "Seu plano: ${own.coerceAtMost(before.threshold)} de ${before.threshold} acertos."
    return when {
        after.broken -> "$lead Com os que já contaram, o golpe quebra."
        own >= before.threshold -> "$lead Falta pelo menos uma carta de $partner."
        else -> "$lead O resto depende de $partner."
    }
}

// ------------------------------------------------------------------------------------------------------------------- dica única

/** A dica do primeiro golpe carregado que a pessoa vê, em qualquer rota. Vale uma vez por aparelho e não depende das dicas da primeira partida. */
internal fun duoBreakTip(state: RessonanciaUiState): FirstMatchTip? {
    if (state.seenDuoBreakTip) return null
    val combat = state.activeCombat ?: return null
    if (combat.phase != CombatPhase.PLANNING || combat.awaitingPassDeviceScreen || state.activeTurnResolutionModal != null) return null
    if (openChargedBlow(combat) == null || combat.planFor(state.activeHumanPlannerHero()).isConfirmed) return null
    return FirstMatchTip(DUO_BREAK_TIP_KEY, "Golpe carregado!",
        "Acertem este inimigo juntos, com pelo menos uma carta de cada um, para quebrar o golpe. Use o sinal Quebrar para chamar seu parceiro.")
}

// ------------------------------------------------------------------------------------------------------------------- componentes

/** A linha sob a intenção. Quebra em quantas linhas a fonte pedir: o contador nunca é cortado nem recebe reticências. */
@Composable
internal fun DuoBreakEnemyLine(enemyId: String, line: DuoBreakLine, fontSize: TextUnit, lineHeight: TextUnit, modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current) {
    val world = LocalWorldVisualTheme.current
    Text(line.textPt, color = if (line.charged) world.accent else world.text, fontSize = fontSize, lineHeight = lineHeight,
        fontWeight = if (line.charged) FontWeight.Bold else FontWeight.SemiBold,
        style = style.copy(platformStyle = PlatformTextStyle(includeFontPadding = false)),
        modifier = modifier.testTag("enemy-break:$enemyId").semantics { contentDescription = line.descriptionPt })
}

/** A prévia da quebra sobre a fila de ações. */
@Composable
internal fun OwnBreakPreviewLine(textPt: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        Text(textPt, color = LocalWorldVisualTheme.current.accent, fontSize = 12.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().testTag("own-break-preview"))
    }
}

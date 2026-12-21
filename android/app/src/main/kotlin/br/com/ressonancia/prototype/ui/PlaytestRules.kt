package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.AdventureState

/**
 * "Regras de teste" (5.0-T.3-cand4) for LOCAL adventures only. Which ruleset a new local adventure uses is decided here and
 * nowhere else; rooms/servers keep asking [RulesetCatalogue.defaultRuleset] / [RulesetCatalogue.isSupported].
 */
internal object PlaytestRules {
    const val BADGE_TAG = "playtest-rules-badge"
    const val TOGGLE_TAG = "setting-toggle:playtest-rules"
    const val TOGGLE_LABEL = "Regras de teste (T.3)"
    const val TOGGLE_DETAIL = "Kael mais forte e Juízo mais cedo nos rastros. Para sessões de teste."
    const val J4_TOGGLE_TAG = "setting-toggle:j4-techniques"
    const val J4_TOGGLE_LABEL = "Conjunto 5.0-J.4 (padrão)"
    const val J4_TOGGLE_DETAIL = "Kit base novo e 18 técnicas. Desligue só para comparar com o 5.0-J.2."
    const val J4_LOAN_TOGGLE_TAG = "setting-toggle:j4-unlock-all"
    const val J4_LOAN_TOGGLE_LABEL = "Liberar cartas e Pontes para teste"
    const val J4_LOAN_TOGGLE_DETAIL = "Ativo por padrão no Teste Fechado; só em memória, nunca vira posse."
    const val DUO_BREAK_TOGGLE_TAG = "setting-toggle:duo-break"
    const val DUO_BREAK_TOGGLE_LABEL = "Quebra em Dupla (teste)"
    const val DUO_BREAK_TOGGLE_DETAIL = "Regras novas, só em jornadas novas de Solvarra neste aparelho."
    /** MOB-2 (T): o bot do solo publica os sinais antes de o jogador planejar (bridge-10) e cumpre o que anunciou. Só em debug. */
    const val BOT_ANNOUNCE_TOGGLE_TAG = "setting-toggle:bot-announces-first"
    const val BOT_ANNOUNCE_TOGGLE_LABEL = "Bot avisa antes (bridge-10, teste)"
    const val BOT_ANNOUNCE_TOGGLE_DETAIL = "No solo, o parceiro mostra o que vai fazer antes de você planejar."
    const val BADGE_LABEL = "Regras de teste"

    /** A candidata original T.3 que fica selecionável na tela Regras de teste. */
    val cand4: RulesetConfig get() = RulesetCatalogue.rulesetT3Cand4

    /** O ruleset J.4 de técnicas ("Técnicas (versão final, em teste)"). */
    val j4: RulesetConfig get() = RulesetCatalogue.rulesetJ4

    /** Retrocompatibilidade: o candidato T.3. */
    val candidate: RulesetConfig get() = cand4

    /** Ruleset of a NEW local adventure from the saved preference (off = the default, T.2). */
    fun forNewAdventure(playtestRulesEnabled: Boolean): RulesetConfig =
        if (playtestRulesEnabled) candidate else RulesetCatalogue.defaultRuleset

    /** Ruleset de uma nova jornada local considerando também a chave J.4 (T.3 e J.4 são mutuamente exclusivas na UI). */
    fun forNewAdventure(playtestRulesEnabled: Boolean, j4TechniquesEnabled: Boolean): RulesetConfig = when {
        playtestRulesEnabled -> candidate
        j4TechniquesEnabled -> j4
        else -> RulesetCatalogue.defaultRuleset
    }

    /** A candidata "Quebra em Dupla" (docs/quebra-em-dupla-5.0-J.5.md): mesmo catálogo de cartas do J.4. */
    val duoBreak: RulesetConfig get() = RulesetCatalogue.rulesetJ5

    /** O mesmo com a Quebra em Dupla, que vale sobre o J.4 (e nunca fica ligada junto do T.3). */
    fun forNewAdventure(playtestRulesEnabled: Boolean, j4TechniquesEnabled: Boolean, duoBreakEnabled: Boolean): RulesetConfig =
        if (duoBreakEnabled && !playtestRulesEnabled) duoBreak else forNewAdventure(playtestRulesEnabled, j4TechniquesEnabled)

    /**
     * "Recomeçar a aventura" starts over under the SAME rules as the adventure being restarted: a test-candidate adventure stays
     * a test-candidate one, whatever the preference says now; anything else restarts under the default (as it always did).
     */
    fun forRestart(current: AdventureState): RulesetConfig =
        RulesetCatalogue.localPlaytestRulesets[current.rulesetVersion]
            ?.takeIf { it.contentVersion == current.contentVersion }
            ?: RulesetCatalogue.defaultRuleset

    fun isActive(rulesetVersion: String): Boolean = RulesetCatalogue.isLocalPlaytestRuleset(rulesetVersion)

    /** Short text with the ruleset id, for badges/menus/reports ("Regras de teste · 5.0-T.3-cand4"). */
    fun labelFor(rulesetVersion: String): String = "$BADGE_LABEL · $rulesetVersion"
}

/** Discreet, permanent marker shown only while a test-candidate adventure/combat is running; draws nothing for T.1/T.2. */
@Composable
internal fun PlaytestRulesBadge(rulesetVersion: String, modifier: Modifier = Modifier) {
    if (!PlaytestRules.isActive(rulesetVersion)) return
    val world = LocalWorldVisualTheme.current
    GameSurface(
        color = world.warningSurface.copy(alpha = .9f),
        border = BorderStroke(1.dp, world.secondary.copy(alpha = .7f)),
        contentPadding = 2.dp,
        modifier = modifier.testTag(PlaytestRules.BADGE_TAG)
    ) {
        Text(
            PlaytestRules.labelFor(rulesetVersion),
            color = world.text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
        )
    }
}

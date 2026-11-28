package br.com.ressonancia.core.content

import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardType
import kotlinx.serialization.Serializable

/**
 * What a card prepares for the partner (SETS_*, GIVES_*, ...) or takes advantage of (BENEFITS_FROM_*). Catalogue-only data used by
 * the deck and collection screens ([SynergyRules]); no rule reads it, so tags never change how a fight resolves.
 */
@Serializable
enum class SynergyTag {
    /** Leaves the target Estilhaçado: the next Attack card on it deals extra damage. */
    SETS_SHATTER,
    /** Congelar: cancels one enemy intention. */
    SETS_FREEZE,
    /** Atordoar: cancels one enemy intention. */
    SETS_STUN,
    /** Chamuscar: every hit on the target deals more damage. */
    SETS_SCORCH,
    /** Grants Guarda to the partner. */
    GIVES_ALLY_GUARD,
    /** Provocar: enemies aim at this hero. */
    DRAWS_ATTACKS,
    /** Promotes the partner's cards. */
    PROMOTES_PARTNER,
    /** Raises the partner's next Attack card. */
    BUFFS_PARTNER_ATTACK,
    /** Ponte Flamejante: crosses to the partner. */
    BRIDGE,
    /** An Attack card: benefits from a target Estilhaçado by the partner. */
    BENEFITS_FROM_SHATTER,
    /** Hits several enemies: benefits from the partner cancelling one intention. */
    BENEFITS_FROM_FREEZE,
    /** Damage card: benefits from a target Chamuscado by the partner. */
    BENEFITS_FROM_SCORCH,
    /** Controlling card: the partner's Guarda lets the hero stay out front. */
    BENEFITS_FROM_ALLY_GUARD,
    /** An Attack card of the partner's target of Elo de Inspiração. */
    BENEFITS_FROM_PARTNER_BUFF,
    /** 0.6.0 Etapa 5: raises the hero's own next Attack card (Fornalha Azul). No pair rule reads it yet: the card's synergyPt says it. */
    BUFFS_OWN_ATTACK
}

/** A cross-hero synergy between a Rhen card and an Ilsa card of the chosen decks, with the sentence the deck screen shows. */
@Serializable
data class SynergyPair(val cardA: CardAbilityId, val cardB: CardAbilityId, val textPt: String)

/**
 * Pure helper for the deck screen: which cards of the two chosen 3-ability decks (Ponte aside) work with each other.
 * [SynergyPair.cardA] is always Rhen's card and [SynergyPair.cardB] Ilsa's. Deterministic order: Rhen's deck order, then Ilsa's,
 * then rule order. The text only names the cards and the keywords (numbers are on the cards themselves).
 */
object SynergyRules {
    private data class Rule(
        val ilsaProvides: Boolean, // true: Ilsa's card gives the tag, Rhen's card benefits; false: the reverse
        val provides: SynergyTag,
        val benefits: SynergyTag,
        val text: (rhen: String, ilsa: String) -> String
    )

    private val rules = listOf(
        Rule(true, SynergyTag.SETS_SHATTER, SynergyTag.BENEFITS_FROM_SHATTER) { r, i ->
            "$i deixa o alvo Estilhaçado: o próximo Ataque de Rhen, $r, causa dano extra nele."
        },
        Rule(true, SynergyTag.SETS_FREEZE, SynergyTag.BENEFITS_FROM_FREEZE) { r, i ->
            "$i congela um inimigo e cancela a intenção dele; $r atinge os outros com segurança."
        },
        Rule(true, SynergyTag.BUFFS_PARTNER_ATTACK, SynergyTag.BENEFITS_FROM_PARTNER_BUFF) { r, i ->
            "$i fortalece ou promove as cartas de Rhen; $r é um Ataque que aproveita."
        },
        Rule(false, SynergyTag.SETS_SCORCH, SynergyTag.BENEFITS_FROM_SCORCH) { r, i ->
            "$r deixa o alvo Chamuscado: $i causa mais dano nele."
        },
        Rule(false, SynergyTag.GIVES_ALLY_GUARD, SynergyTag.BENEFITS_FROM_ALLY_GUARD) { r, i ->
            "$r dá Guarda a Ilsa: $i controla os inimigos sem se expor."
        },
        Rule(true, SynergyTag.GIVES_ALLY_GUARD, SynergyTag.DRAWS_ATTACKS) { r, i ->
            "$r atrai os golpes para Rhen e $i cobre Rhen com Guarda."
        }
    )

    /** Synergy pairs between the abilities of Rhen's deck and Ilsa's deck. Ponte cards (any [CardType.BRIDGE]) and unknown abilities are ignored. */
    fun pairsFor(deckRhen: List<CardAbilityId>, deckIlsa: List<CardAbilityId>): List<SynergyPair> {
        val out = mutableListOf<SynergyPair>()
        fun notBridge(a: CardAbilityId) = RulesetCatalogue.cardDefinitionOrNull(a)?.cardType != CardType.BRIDGE
        for (r in deckRhen.filter(::notBridge).distinct()) {
            val rDef = RulesetCatalogue.cardDefinitionOrNull(r) ?: continue
            for (i in deckIlsa.filter(::notBridge).distinct()) {
                val iDef = RulesetCatalogue.cardDefinitionOrNull(i) ?: continue
                for (rule in rules) {
                    val ok = if (rule.ilsaProvides) rule.provides in iDef.synergyTags && rule.benefits in rDef.synergyTags
                    else rule.provides in rDef.synergyTags && rule.benefits in iDef.synergyTags
                    if (ok) out += SynergyPair(r, i, rule.text(rDef.namePt, iDef.namePt))
                }
            }
        }
        return out
    }
}

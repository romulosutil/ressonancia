package br.com.ressonancia.core.content

import br.com.ressonancia.core.model.EnemyKind
import kotlinx.serialization.Serializable

/**
 * The rule an era imposes on its fights (eras-e-economia §3.1; W-1 of cartas-mundos §4.4). It reaches a fight by the same path as the
 * group level and the blessings: [JourneyBalance.modifiersFor] writes it into [br.com.ressonancia.core.model.CombatModifiers] and
 * [JourneyBalance.deriveConfig] turns it into [RulesetConfig.overload]. The engine never asks which journey or era it is.
 */
sealed interface EraRule {
    /** Sobrecarga: the era's fights run with the public Rede meter of the variant [variantId] of [OverloadCatalogue]. */
    data class Overload(val variantId: String) : EraRule
}

/**
 * One era of the timeline (eras-e-economia §3.1, B4.1): [order] places it on the line (Presente 0, Voltéria 1); [rule] is the era's fight
 * rule, null = none (the Presente plays exactly as before eras existed). [payable] false (B4.3): the era's achievement keys exist in
 * [AchievementCatalogue] with their value, but no key of the era and no one-off achievement won in it pays Diamantes while the era has
 * no card on sale (Voltéria: its 13 técnicas exist with their catalogue cost, B5.12, but stay out of the shop, D5.b); its discoveries are only
 * seen, and are credited once by key when the era pays (B5.13).
 */
data class Era(
    val id: String,
    val order: Int,
    val rule: EraRule?,
    val payable: Boolean = true,
    /**
     * B5.9 (D6): a confirmed victory in a fight that is not the journey's last lends each hero 1 of 2 cards of this era
     * ([JourneyBalance.offerPostFightLoans]), until the end of the journey. False = no post-fight loan (the Presente).
     */
    val postFightLoans: Boolean = false
)

/**
 * Which eras pay Diamantes (B5.13). The game reads [EraCatalogue.payability] (the catalogue's [Era.payable]); a test injects another table
 * ([EraCatalogue.payabilityOf]) to prove the credit of an era that does not pay yet (Voltéria) without touching the catalogue.
 */
fun interface EraPayability {
    fun pays(eraId: String): Boolean
}

/** The eras of the timeline. A [JourneyDefinition] names its era by id ([JourneyDefinition.eraId], [JourneyAct.eraId]). */
object EraCatalogue {
    const val PRESENTE = "presente"
    const val FUTURO_VOLTERIA = "futuro_volteria"

    val eras: List<Era> = listOf(
        Era(PRESENTE, order = 0, rule = null),
        // B4.3 / D5.b: Voltéria pays no Diamantes while its cards are out of the shop (C(volteria) = 520 is their catalogue cost, B5.12).
        // B5.9: Voltéria lends its técnicas after each won fight that is not the last (D6).
        Era(FUTURO_VOLTERIA, order = 1, rule = EraRule.Overload(OverloadCatalogue.REDE_PADRAO), payable = false, postFightLoans = true)
    )

    private val byId = eras.associateBy { it.id }

    init {
        require(byId.size == eras.size) { "Ids de era repetidos." }
        require(eras.map { it.order }.distinct().size == eras.size) { "Duas eras na mesma posição da linha do tempo." }
        for (era in eras) (era.rule as? EraRule.Overload)?.let { OverloadCatalogue.variant(it.variantId) }
    }

    fun has(id: String): Boolean = id in byId

    fun era(id: String): Era = byId[id] ?: throw IllegalArgumentException("Era desconhecida: \"$id\" (registradas: ${eras.map { it.id }})")

    /** True when the achievements of era [eraId] pay Diamantes ([Era.payable]); an unknown era pays nothing. */
    fun isPayable(eraId: String): Boolean = byId[eraId]?.payable == true

    /** The catalogue's payability ([isPayable]): what the game uses. */
    val payability: EraPayability = EraPayability { isPayable(it) }

    /** The payability of another table of eras (tests: Voltéria payable); an era missing from [eras] pays nothing. */
    fun payabilityOf(eras: List<Era>): EraPayability {
        val paying = eras.filter { it.payable }.map { it.id }.toSet()
        return EraPayability { it in paying }
    }

    /** True when the won fights of era [eraId] lend a card of the era ([Era.postFightLoans]); an unknown era lends nothing. */
    fun lendsAfterFights(eraId: String): Boolean = byId[eraId]?.postFightLoans == true

    /** The Sobrecarga variant of the fights of era [eraId], or null when the era has no Sobrecarga. */
    fun overloadVariantIdOf(eraId: String): String? = (era(eraId).rule as? EraRule.Overload)?.variantId

    /**
     * Etapa 7 (B7.6): the Sobrecarga variants a scene of era [eraId] may run with: every variant of [OverloadCatalogue] in an era with
     * Sobrecarga (its default, [overloadVariantIdOf], included), none in an era without it.
     */
    fun overloadVariantIdsOf(eraId: String): List<String> =
        if (overloadVariantIdOf(eraId) == null) emptyList() else OverloadCatalogue.variants.map { it.id }
}

/**
 * One Sobrecarga variant (cartas-mundos §2.2, B4.5). Rede starts at 0; at step 7 of an ordinary turn it becomes `min(threshold, Rede + s)`
 * and at step 7 of a Sobrecarga turn `s − 1`, with `s` = [risePerTurn] (or the Fase 2 twist of [phase2RiseByKind]). A turn that starts
 * with Rede ≥ [threshold] is a Sobrecarga turn: the first Attack card of each hero gets [attackBonusPct] in the offensive % sum (inside the
 * cap) and every Guarda gain of a hero `g` becomes `g − ⌊g / guardLossDivisor⌋`. Serializable only because [RulesetConfig] is (the
 * config itself is never written to a save, the wire or a digest).
 */
@Serializable
data class OverloadRule(
    val id: String,
    /** null = the variant never overloads (rede_apagao): the fight runs with no Rede at all. */
    val threshold: Int?,
    val attackBonusPct: Int,
    val guardLossDivisor: Int,
    val risePerTurn: Int,
    /**
     * Twist by enemy kind (data, B4.4): while a living enemy of that kind is in Fase 2 the Rede rises by this value instead of
     * [risePerTurn] (the largest one wins). Read in the order of the fight's enemies, never by iterating the map.
     */
    val phase2RiseByKind: Map<EnemyKind, Int> = emptyMap(),
    /** Twist by enemy kind (data, B4.4): extra Guarda on the Guarda intention of that kind revealed for a Sobrecarga turn (never another turn). */
    val overloadIntentGuardBonusByKind: Map<EnemyKind, Int> = emptyMap()
) {
    val enabled: Boolean get() = threshold != null
}

/**
 * The Sobrecarga variants and every Sobrecarga number (one place, B4.5): threshold, +%, Guarda fraction, rise per turn, the Fase 2 rise of
 * the Aurora and the +Guarda of the Segurança Cromado. Only [REDE_PADRAO] is used in this version; [REDE_INSTAVEL] and [REDE_APAGAO] are
 * data for the Narrador (Etapa 7). The twists by enemy kind (B4.4) belong to the enemies of Voltéria, so every variant that overloads
 * carries them ([REDE_APAGAO] never overloads and has none).
 */
object OverloadCatalogue {
    const val REDE_PADRAO = "rede_padrao"
    const val REDE_INSTAVEL = "rede_instavel"
    const val REDE_APAGAO = "rede_apagao"

    const val STANDARD_THRESHOLD = 3
    const val STANDARD_ATTACK_BONUS_PCT = 25
    const val UNSTABLE_THRESHOLD = 2
    const val UNSTABLE_ATTACK_BONUS_PCT = 15
    /** "Perde um terço, arredondando para baixo": a gain g becomes g − ⌊g / 3⌋. */
    const val GUARD_LOSS_DIVISOR = 3
    const val RISE_PER_TURN = 1
    /** Fase 2 of the Aurora Perpétua: the Rede rises +2 per turn (Sobrecarga every two turns). */
    const val PHASE2_RISE_PER_TURN = 2
    /** Segurança Cromado: +5 on its Guarda intention revealed for a Sobrecarga turn. */
    const val OVERLOAD_INTENT_GUARD_BONUS = 5

    /** Aurora Perpétua in Fase 2: the Rede rises [PHASE2_RISE_PER_TURN] per turn. */
    val PHASE2_RISE_BY_KIND: Map<EnemyKind, Int> = mapOf(EnemyKind.AURORA_PERPETUA to PHASE2_RISE_PER_TURN)
    /** Segurança Cromado: [OVERLOAD_INTENT_GUARD_BONUS] on its Guarda intention revealed for a Sobrecarga turn. */
    val OVERLOAD_INTENT_GUARD_BONUS_BY_KIND: Map<EnemyKind, Int> = mapOf(EnemyKind.SEGURANCA_CROMADO to OVERLOAD_INTENT_GUARD_BONUS)

    val variants: List<OverloadRule> = listOf(
        OverloadRule(
            REDE_PADRAO, threshold = STANDARD_THRESHOLD, attackBonusPct = STANDARD_ATTACK_BONUS_PCT,
            guardLossDivisor = GUARD_LOSS_DIVISOR, risePerTurn = RISE_PER_TURN,
            phase2RiseByKind = PHASE2_RISE_BY_KIND, overloadIntentGuardBonusByKind = OVERLOAD_INTENT_GUARD_BONUS_BY_KIND
        ),
        OverloadRule(
            REDE_INSTAVEL, threshold = UNSTABLE_THRESHOLD, attackBonusPct = UNSTABLE_ATTACK_BONUS_PCT,
            guardLossDivisor = GUARD_LOSS_DIVISOR, risePerTurn = RISE_PER_TURN,
            phase2RiseByKind = PHASE2_RISE_BY_KIND, overloadIntentGuardBonusByKind = OVERLOAD_INTENT_GUARD_BONUS_BY_KIND
        ),
        OverloadRule(REDE_APAGAO, threshold = null, attackBonusPct = 0, guardLossDivisor = GUARD_LOSS_DIVISOR, risePerTurn = RISE_PER_TURN)
    )

    private val byId = variants.associateBy { it.id }

    init {
        require(byId.size == variants.size) { "Ids de variante da Sobrecarga repetidos." }
        require(variants.all { it.guardLossDivisor > 0 && it.risePerTurn >= 1 }) { "Variante da Sobrecarga com número inválido." }
    }

    fun variant(id: String): OverloadRule =
        byId[id] ?: throw IllegalArgumentException("Variante da Sobrecarga desconhecida: \"$id\" (registradas: ${variants.map { it.id }})")

    /** Etapa 7 (B7.8): the name of each variant in the preview of a fight that runs with a variant other than the era's. */
    private val NAMES_PT: Map<String, String> = mapOf(
        REDE_PADRAO to "Rede padrão",
        REDE_INSTAVEL to "Rede instável",
        REDE_APAGAO to "Rede apagada"
    )

    init {
        require(variants.all { it.id in NAMES_PT }) { "Variante da Sobrecarga sem nome." }
    }

    fun namePt(id: String): String = NAMES_PT[variant(id).id]!!

    /** The rule of variant [id] in one clause, with its numbers ("Sobrecarga com a Rede em 2, +15% no primeiro Ataque"). */
    fun previewPt(id: String): String {
        val v = variant(id)
        val threshold = v.threshold ?: return "sem Sobrecarga nesta luta"
        return "Sobrecarga com a Rede em $threshold, +${v.attackBonusPct}% no primeiro Ataque"
    }

    /** "{namePt}: {previewPt}": the line a fight's preview gains when its act runs with variant [id] instead of the era's (B7.8). */
    fun linePt(id: String): String = "${namePt(id)}: ${previewPt(id)}"
}

package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.content.CardRankSpec
import java.security.MessageDigest

/**
 * 0.6.0 Etapa 9 (B9.12, B9.14): os campos numéricos de [CardRankSpec], pelo nome real, com leitura e cópia alterada. Os booleanos
 * (`appliesStun`, `appliesShatter`, `delayedAppliesShatter`, `appliesProvoke`…) valem 0/1. Só código de teste:
 * - [SidegradeParity.Change] troca um deles numa cópia do `RulesetConfig` (ajuste rodado à parte, nada gravado no catálogo);
 * - a trava de venda resume os números de uma carta ([digest]) para o veredito valer só para os números medidos.
 *
 * Os textos (`effectTextPt`, `targetSummaryPt`) e o `rank` ficam fora: não são números de jogo.
 * `SidegradeAdjustmentFieldsTest.everyNumericFieldOfCardRankSpecIsAdjustable` confere, por reflexão Java, que todo campo `Int`/`Boolean`
 * do [CardRankSpec] está aqui (um campo novo no catálogo quebra o teste até entrar).
 */
internal object CardSpecFields {
    class Field(val name: String, val isBoolean: Boolean, val get: (CardRankSpec) -> Int, private val put: (CardRankSpec, Int) -> CardRankSpec) {
        fun set(spec: CardRankSpec, value: Int): CardRankSpec {
            if (isBoolean) require(value == 0 || value == 1) { "campo booleano $name aceita só 0 ou 1 (veio $value)" }
            return put(spec, value)
        }
    }

    private fun int(name: String, get: (CardRankSpec) -> Int, put: (CardRankSpec, Int) -> CardRankSpec) = Field(name, false, get, put)
    private fun bool(name: String, get: (CardRankSpec) -> Boolean, put: (CardRankSpec, Boolean) -> CardRankSpec) =
        Field(name, true, { if (get(it)) 1 else 0 }, { s, v -> put(s, v == 1) })

    /** Na ordem da declaração de [CardRankSpec]. */
    val all: List<Field> = listOf(
        int("baseDamage", { it.baseDamage }) { s, v -> s.copy(baseDamage = v) },
        bool("hitsAllEnemies", { it.hitsAllEnemies }) { s, v -> s.copy(hitsAllEnemies = v) },
        bool("removesGuardBeforeHit", { it.removesGuardBeforeHit }) { s, v -> s.copy(removesGuardBeforeHit = v) },
        int("scorchStacksToApply", { it.scorchStacksToApply }) { s, v -> s.copy(scorchStacksToApply = v) },
        bool("appliesFreeze", { it.appliesFreeze }) { s, v -> s.copy(appliesFreeze = v) },
        int("secondaryEnemyDamage", { it.secondaryEnemyDamage }) { s, v -> s.copy(secondaryEnemyDamage = v) },
        bool("appliesStun", { it.appliesStun }) { s, v -> s.copy(appliesStun = v) },
        bool("appliesShatter", { it.appliesShatter }) { s, v -> s.copy(appliesShatter = v) },
        int("selfGuardGain", { it.selfGuardGain }) { s, v -> s.copy(selfGuardGain = v) },
        int("allyGuardGain", { it.allyGuardGain }) { s, v -> s.copy(allyGuardGain = v) },
        int("allHeroesGuardGain", { it.allHeroesGuardGain }) { s, v -> s.copy(allHeroesGuardGain = v) },
        int("veilReflectionAmount", { it.veilReflectionAmount }) { s, v -> s.copy(veilReflectionAmount = v) },
        bool("appliesVeilDebuffProtection", { it.appliesVeilDebuffProtection }) { s, v -> s.copy(appliesVeilDebuffProtection = v) },
        bool("appliesProvoke", { it.appliesProvoke }) { s, v -> s.copy(appliesProvoke = v) },
        int("postureDamageReductionPct", { it.postureDamageReductionPct }) { s, v -> s.copy(postureDamageReductionPct = v) },
        int("postureCounterAttack", { it.postureCounterAttack }) { s, v -> s.copy(postureCounterAttack = v) },
        bool("appliesPostureDebuffImmunity", { it.appliesPostureDebuffImmunity }) { s, v -> s.copy(appliesPostureDebuffImmunity = v) },
        int("rhenNextAttackBonusFixed", { it.rhenNextAttackBonusFixed }) { s, v -> s.copy(rhenNextAttackBonusFixed = v) },
        int("promotionMaxTargets", { it.promotionMaxTargets }) { s, v -> s.copy(promotionMaxTargets = v) },
        bool("promotionOnlyBronzeTargets", { it.promotionOnlyBronzeTargets }) { s, v -> s.copy(promotionOnlyBronzeTargets = v) },
        bool("exilesEntireStackOnPlay", { it.exilesEntireStackOnPlay }) { s, v -> s.copy(exilesEntireStackOnPlay = v) },
        int("syncBonusFixed", { it.syncBonusFixed }) { s, v -> s.copy(syncBonusFixed = v) },
        int("bossChargeReduction", { it.bossChargeReduction }) { s, v -> s.copy(bossChargeReduction = v) },
        int("selfNextAttackBonusFixed", { it.selfNextAttackBonusFixed }) { s, v -> s.copy(selfNextAttackBonusFixed = v) },
        int("delayedDamage", { it.delayedDamage }) { s, v -> s.copy(delayedDamage = v) },
        bool("delayedAppliesShatter", { it.delayedAppliesShatter }) { s, v -> s.copy(delayedAppliesShatter = v) },
        int("hits", { it.hits }) { s, v -> s.copy(hits = v) }
    )

    private val byName: Map<String, Field> = all.associateBy { it.name }

    fun of(name: String): Field = byName[name] ?: error("campo de ajuste não suportado: $name (campos: ${all.joinToString { it.name }})")

    /** Os números de um rank, em texto estável ("campo=valor" na ordem de [all]); mantém compatível o digest da 0.6.0 quando `hits == 1`. */
    fun numbers(spec: CardRankSpec): String = all
        .filter { it.name != "hits" || it.get(spec) != 1 }
        .joinToString(";") { "${it.name}=${it.get(spec)}" }

    /** SHA-256 (hex) dos números de todos os ranks dados, na ordem dos ranks. */
    fun digest(specs: List<CardRankSpec>): String {
        val text = specs.sortedBy { it.rank.ordinal }.joinToString("\n") { "${it.rank}:${numbers(it)}" }
        return MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
    }
}

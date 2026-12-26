package br.com.ressonancia.core.content

import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.core.model.HeroId
import kotlin.math.abs

enum class BanterTrigger {
    BRIDGE_SENT,
    DOUBLE_RESONANCE,
    BOSS_PHASE_2,
    DUO_BREAK,
    HERO_LOW_HP,
    HERO_FALLEN,
    ULTIMATE_CAST,
    ENEMY_DEFEATED
}

/**
 * Fala curta contextual de combate (<= 65 caracteres, fiel ao `guia_de_textos_do_jogo.md`).
 * Selecionada deterministicamente sem consumir `DeterministicRng` e sem revelar cartas secretas do parceiro.
 */
data class BanterLine(
    val id: String,
    val speakerNamePt: String,
    val heroId: HeroId? = null,
    val enemyKind: EnemyKind? = null,
    val textPt: String
)

object CombatBanterCatalogue {
    private val rhenBridge = listOf(
        BanterLine("b_rhen_br_1", "Rhen", heroId = HeroId.RHEN, textPt = "Segura essa brasa!"),
        BanterLine("b_rhen_br_2", "Rhen", heroId = HeroId.RHEN, textPt = "Fio quente indo pra você!")
    )
    private val ilsaBridge = listOf(
        BanterLine("b_ilsa_br_1", "Ilsa", heroId = HeroId.ILSA, textPt = "Fio alinhado, vai com tudo!"),
        BanterLine("b_ilsa_br_2", "Ilsa", heroId = HeroId.ILSA, textPt = "Minha faísca está com você!")
    )
    private val rhenUltimate = listOf(
        BanterLine("b_rhen_ult_1", "Rhen", heroId = HeroId.RHEN, textPt = "Que o alvorecer parta as cinzas!"),
        BanterLine("b_rhen_ult_2", "Rhen", heroId = HeroId.RHEN, textPt = "Agora! Toda a brasa de Solvarra!")
    )
    private val ilsaUltimate = listOf(
        BanterLine("b_ilsa_ult_1", "Ilsa", heroId = HeroId.ILSA, textPt = "Vou reescrever este instante!"),
        BanterLine("b_ilsa_ult_2", "Ilsa", heroId = HeroId.ILSA, textPt = "Gelo e fio, fechem a brecha!")
    )
    private val doubleResonance = listOf(
        BanterLine("b_res_1", "Rhen & Ilsa", heroId = HeroId.RHEN, textPt = "Os dois tons... agora!"),
        BanterLine("b_res_2", "Rhen & Ilsa", heroId = HeroId.ILSA, textPt = "Sino inteiro! Em uníssono!")
    )
    private val duoBreak = listOf(
        BanterLine("b_brk_1", "Rhen", heroId = HeroId.RHEN, textPt = "Quebramos a guarda dele!"),
        BanterLine("b_brk_2", "Ilsa", heroId = HeroId.ILSA, textPt = "No ritmo certo! Abre o golpe!")
    )
    private val enemyDefeated = listOf(
        BanterLine("b_def_1", "Rhen", heroId = HeroId.RHEN, textPt = "Menos um no caminho!"),
        BanterLine("b_def_2", "Ilsa", heroId = HeroId.ILSA, textPt = "Eco desfeito. Próximo alvo!")
    )
    private val heroLowHpRhen = listOf(
        BanterLine("b_low_r_1", "Ilsa", heroId = HeroId.ILSA, textPt = "Aguenta, Rhen! Eu cubro a frente!")
    )
    private val heroLowHpIlsa = listOf(
        BanterLine("b_low_i_1", "Rhen", heroId = HeroId.RHEN, textPt = "Ilsa, fica atrás de mim!")
    )
    private val heroFallenRhen = listOf(
        BanterLine("b_fal_r_1", "Ilsa", heroId = HeroId.ILSA, textPt = "Rhen! Não acaba aqui!")
    )
    private val heroFallenIlsa = listOf(
        BanterLine("b_fal_i_1", "Rhen", heroId = HeroId.RHEN, textPt = "Ilsa! Eu seguro até o fim!")
    )
    private val kaelPhase2 = listOf(
        BanterLine("b_kael_p2_1", "Kael", enemyKind = EnemyKind.KAEL, textPt = "Dois tons... o Sino nunca respondeu a mim."),
        BanterLine("b_kael_p2_2", "Kael", enemyKind = EnemyKind.KAEL, textPt = "Mostrem se essa chama aguenta a cinza!")
    )
    private val auroraPhase2 = listOf(
        BanterLine("b_aur_p2_1", "Aurora", enemyKind = EnemyKind.AURORA_PERPETUA, textPt = "Ciclo rompido. Reiniciando o dia perfeito!")
    )

    fun pick(
        trigger: BanterTrigger,
        heroId: HeroId? = null,
        enemyKind: EnemyKind? = null,
        turnNumber: Int = 1
    ): BanterLine? {
        val pool = when (trigger) {
            BanterTrigger.BRIDGE_SENT -> if (heroId == HeroId.ILSA) ilsaBridge else rhenBridge
            BanterTrigger.ULTIMATE_CAST -> if (heroId == HeroId.ILSA) ilsaUltimate else rhenUltimate
            BanterTrigger.DOUBLE_RESONANCE -> doubleResonance
            BanterTrigger.DUO_BREAK -> duoBreak
            BanterTrigger.ENEMY_DEFEATED -> enemyDefeated
            BanterTrigger.HERO_LOW_HP -> if (heroId == HeroId.ILSA) heroLowHpIlsa else heroLowHpRhen
            BanterTrigger.HERO_FALLEN -> if (heroId == HeroId.ILSA) heroFallenIlsa else heroFallenRhen
            BanterTrigger.BOSS_PHASE_2 -> if (enemyKind == EnemyKind.AURORA_PERPETUA) auroraPhase2 else kaelPhase2
        }
        if (pool.isEmpty()) return null
        return pool[abs(turnNumber) % pool.size]
    }
}

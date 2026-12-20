package br.com.ressonancia.core.content

import br.com.ressonancia.core.model.EnemyKind

/**
 * A skin of an enemy (B4.4, cartas-mundos §2.2): an [EnemyKind] with its own name that plays exactly like [profile], a calibrated enemy
 * (same intentions, cycle, targets, Carga, Fase 2 and numbers by level; no number field of its own). Only the names on screen change:
 * the kind's [EnemyKind.displayName], [shortNamePt], [pluralPt] and the intention names of [intentionTitlesPt] (keyed by the profile's
 * intention id, which stays the same). The twists of the era are data of the era rule ([OverloadRule]), never of the skin.
 */
data class EnemySkin(
    val kind: EnemyKind,
    val profile: EnemyKind,
    /** The name before the epithet, for the sentences of the journey ("Aurora começa o combate final com…"). */
    val shortNamePt: String,
    /** "N {plural}" in the preview of an encounter. */
    val pluralPt: String,
    /** Name on screen of each intention of the profile, by the profile's intention id. */
    val intentionTitlesPt: Map<String, String>
)

/**
 * The skins of the enemies and the one function that tells a kind's profile ([profileOf]). Every rule that depends on who the enemy is
 * (intentions, Vida máx., the wolf pack roles, Fase 2, opening Carga, the encounter preview) reads the profile; names come from here.
 * A kind without a skin is its own profile and keeps its own names.
 */
object EnemySkinCatalogue {
    val skins: List<EnemySkin> = listOf(
        EnemySkin(
            EnemyKind.DRONE_VARREDURA, EnemyKind.ECO_LOBO, shortNamePt = "Drone", pluralPt = "Drones de Varredura",
            intentionTitlesPt = mapOf("eco_lobo_mordida" to "Disparo de Varredura", "eco_lobo_uivo" to "Sincronizar")
        ),
        EnemySkin(
            EnemyKind.SEGURANCA_CROMADO, EnemyKind.SENTINELA_LASCA, shortNamePt = "Segurança", pluralPt = "Seguranças Cromados",
            intentionTitlesPt = mapOf("sentinela_guarda" to "Escudo Cromado", "sentinela_golpe" to "Bastão de Choque")
        ),
        EnemySkin(
            EnemyKind.EXECUTOR_CROMO, EnemyKind.SENTINELA_ANCESTRAL, shortNamePt = "Executor", pluralPt = "Executores Cromo",
            intentionTitlesPt = mapOf(
                "sentinela_ancestral_escudo" to "Blindagem do Executor",
                "sentinela_ancestral_golpe" to "Golpe Cromado",
                "sentinela_ancestral_marco" to "Sentença Cromada"
            )
        ),
        // The Aurora's names are the table of cartas-mundos §2.2. Pulso de Fuligem keeps the Brasa Fria's numbers and effect (B4.4: the
        // Fuligem twist is postponed).
        EnemySkin(
            EnemyKind.AURORA_PERPETUA, EnemyKind.KAEL, shortNamePt = "Aurora", pluralPt = "Auroras Perpétuas",
            intentionTitlesPt = mapOf(
                "kael_lamina_cinzenta" to "Lâmina de Dados",
                "kael_varredura" to "Varredura de Feixe",
                "kael_muralha" to "Firewall",
                "kael_brasa_fria" to "Pulso de Fuligem",
                "kael_carga_dobrada" to "Reinicialização",
                "kael_juizo" to "Dia Perfeito"
            )
        )
    )

    private val byKind: Map<EnemyKind, EnemySkin> = skins.associateBy { it.kind }

    init {
        require(byKind.size == skins.size) { "Pele de inimigo repetida." }
        require(skins.none { it.profile in byKind }) { "O perfil de uma pele tem de ser um inimigo calibrado, não outra pele." }
        require(skins.all { it.profile.isBossOrElite == it.kind.isBossOrElite }) { "Pele e perfil com papel (chefe/elite) diferente." }
    }

    /** The calibrated enemy [kind] plays as: its skin's profile, or [kind] itself. */
    fun profileOf(kind: EnemyKind): EnemyKind = byKind[kind]?.profile ?: kind

    fun isSkin(kind: EnemyKind): Boolean = kind in byKind

    fun skinOf(kind: EnemyKind): EnemySkin? = byKind[kind]

    /** "Kael", "Aurora": the name before the epithet ([EnemyKind.displayName] up to the comma, for a kind without a skin). */
    fun shortNamePt(kind: EnemyKind): String = byKind[kind]?.shortNamePt ?: kind.displayName.substringBefore(",")

    /** "Eco-Lobos", "Drones de Varredura" ([EnemyKind.displayName] + "s", for a kind without a skin: the text of before). */
    fun pluralPt(kind: EnemyKind): String = byKind[kind]?.pluralPt ?: if (kind == EnemyKind.LOBO_ALFA) "Lobos Alfa" else "${kind.displayName}s"

    /** The name on screen of the profile's intention [intentionId] for [kind]: the skin's, or [profileTitlePt]. */
    fun intentionTitlePt(kind: EnemyKind, intentionId: String, profileTitlePt: String): String =
        byKind[kind]?.intentionTitlesPt?.get(intentionId) ?: profileTitlePt
}

package br.com.ressonancia.core.content

/** How a [Site] looks in one era: its name on screen and the scene ([JourneyAct.sceneId]) of the act set there. */
data class SiteInEra(val namePt: String, val sceneId: String)

/**
 * A place of the timeline (eras-e-economia §3.2, B4.7): it exists in several eras and keeps one visual [anchorPt] the eye recognizes in
 * all of them (the fixed `[ANC:local]` block of the art guide). [id] is the `siteId` of the achievement keys
 * (`ach:{eraId}:{siteId}:…`), so the codex can line up a site across eras. [eras] lists the eras where it appears, in timeline order.
 */
data class Site(val id: String, val anchorPt: String, val eras: Map<String, SiteInEra>) {
    fun inEra(eraId: String): SiteInEra? = eras[eraId]
}

/**
 * The central catalogue of sites (B4.7). The Taverna do Elo stays out of the codex in this version: no act of Voltéria matches it without
 * ambiguity (its era names are kept in eras-e-economia §3.2 for later).
 */
object SiteCatalogue {
    const val VILA = "vila"
    const val PONTE_BRASAS = "ponte_brasas"
    const val OFICINA_MAIA = "oficina_maia"
    const val RUINAS_SENTINELA = "ruinas_sentinela"
    const val SINO = "sino"

    private fun eras(presente: SiteInEra?, volteria: SiteInEra?): Map<String, SiteInEra> = buildMap {
        presente?.let { put(EraCatalogue.PRESENTE, it) }
        volteria?.let { put(EraCatalogue.FUTURO_VOLTERIA, it) }
    }

    /** In codex order (the order of the acts). */
    val sites: List<Site> = listOf(
        Site(
            VILA, "A praça redonda com o poço de pedra no centro",
            eras(SiteInEra("Vila de Solvarra", "taverna_do_elo"), SiteInEra("Distrito Velho", "volteria_estacao"))
        ),
        Site(
            PONTE_BRASAS, "O arco e o leito seco do rio",
            eras(SiteInEra("Ponte das Brasas", "estrada_das_brasas"), SiteInEra("Avenida de Neon", "volteria_avenida_neon"))
        ),
        Site(
            OFICINA_MAIA, "A bancada sob o toldo remendado",
            eras(presente = null, volteria = SiteInEra("Oficina de Maia", "volteria_oficina_maia"))
        ),
        Site(
            RUINAS_SENTINELA, "A silhueta da escadaria",
            eras(SiteInEra("Ruínas da Sentinela", "ruinas_da_sentinela"), SiteInEra("Torre de Transmissão", "volteria_torre_transmissao"))
        ),
        Site(
            SINO, "O anel",
            eras(SiteInEra("Sino do Alvorecer", "portao_de_cinzas"), SiteInEra("Coração da Rede", "volteria_coracao_rede"))
        )
    )

    private val byId: Map<String, Site> = sites.associateBy { it.id }

    init {
        require(byId.size == sites.size) { "Local repetido no catálogo." }
        require(sites.all { s -> s.eras.keys.all { EraCatalogue.has(it) } }) { "Local com era desconhecida." }
    }

    fun site(id: String): Site? = byId[id]

    /** The site of the act with [sceneId] in [eraId], or null (an act outside the codex, like the Presente's camp). */
    fun siteOfScene(eraId: String, sceneId: String): Site? = sites.firstOrNull { it.inEra(eraId)?.sceneId == sceneId }
}

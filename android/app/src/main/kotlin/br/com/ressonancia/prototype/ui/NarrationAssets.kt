package br.com.ressonancia.prototype.ui

import br.com.ressonancia.prototype.R

internal object NarrationAssets {
    val clips: Map<String, NarrationClip> = mapOf(
        "tavern" to NarrationClip("tavern", R.raw.narr_tavern, 10700, listOf(
            NarrationLine(0, 2027, "O Sino do Alvorecer se partiu."),
            NarrationLine(2307, 5187, "Rhen e Ilsa, seus caminhos se cruzam agora."),
            NarrationLine(5467, 7109, "A vila pede socorro."),
            NarrationLine(7389, 10397, "Nas montanhas, as cinzas guardam outra pista."),
        )),
        "camp_vila" to NarrationClip("camp_vila", R.raw.narr_camp_vila, 9600, listOf(
            NarrationLine(0, 2987, "Os Ecos recuaram. A vila respira outra vez."),
            NarrationLine(3267, 5272, "Diante da fogueira, escolham."),
            NarrationLine(5552, 9221, "Recuperar as forças... ou preparar a Ponte para o que virá."),
        )),
        "camp_rastros" to NarrationClip("camp_rastros", R.raw.narr_camp_rastros, 10100, listOf(
            NarrationLine(0, 3563, "A Sentinela caiu. O rastro de cinzas leva ao portão."),
            NarrationLine(3843, 5848, "Diante da fogueira, escolham."),
            NarrationLine(6128, 9797, "Recuperar as forças... ou preparar a Ponte para o que virá."),
        )),
        "gate_rest" to NarrationClip("gate_rest", R.raw.narr_gate_rest, 7100, listOf(
            NarrationLine(0, 1813, "As feridas se fecharam."),
            NarrationLine(2093, 4440, "Sob o sino partido, Kael aguarda."),
            NarrationLine(4720, 6789, "Duas Faíscas... um só destino."),
        )),
        "gate_bridge" to NarrationClip("gate_bridge", R.raw.narr_gate_bridge, 7300, listOf(
            NarrationLine(0, 1728, "A Ponte está preparada."),
            NarrationLine(2008, 4355, "Sob o sino partido, Kael aguarda."),
            NarrationLine(4635, 7003, "Confiem no elo que os trouxe até aqui."),
        )),
        "end_vila" to NarrationClip("end_vila", R.raw.narr_end_vila, 8500, listOf(
            NarrationLine(0, 1024, "Kael caiu."),
            NarrationLine(1304, 4632, "Na vila que vocês protegeram, o sino torna a soar."),
            NarrationLine(4912, 8197, "Esta vitória nasceu da coragem de lutar juntos."),
        )),
        "end_rastros" to NarrationClip("end_rastros", R.raw.narr_end_rastros, 7900, listOf(
            NarrationLine(0, 1024, "Kael caiu."),
            NarrationLine(1304, 3523, "O caminho das cinzas termina aqui."),
            NarrationLine(3803, 7600, "Vocês seguiram o rastro... e encontraram a força do próprio elo."),
        )),
        "j_taverna" to NarrationClip("j_taverna", R.raw.narr_j_taverna, 12500, listOf(
            NarrationLine(0, 2752, "O Sino do Alvorecer rachou no alto da serra."),
            NarrationLine(3032, 5955, "Rhen e Ilsa sentem as cinzas frias chegando."),
            NarrationLine(6235, 8603, "Na vila, os Ecos cercam as casas."),
            NarrationLine(8883, 12125, "Rastros pesados sobem rumo ao Portão de Cinzas."),
        )),
        "j_estrada" to NarrationClip("j_estrada", R.raw.narr_j_estrada, 11400, listOf(
            NarrationLine(0, 3413, "A estrada para o norte arde com brasas que não apagam."),
            NarrationLine(3693, 6808, "Uma caravana, cercada pelos Ecos, pede escolta."),
            NarrationLine(7088, 11099, "Adiante, um atalho cruza o pântano... e algo reluz sob a lama."),
        )),
        "j_acampamento" to NarrationClip("j_acampamento", R.raw.narr_j_acampamento, 11900, listOf(
            NarrationLine(0, 3755, "Uma clareira abrigada, com brasas antigas ainda quentes."),
            NarrationLine(4035, 8216, "Do outro lado do vale, as Ruínas da Sentinela recortam o céu."),
            NarrationLine(8496, 11611, "Há tempo para um só cuidado. Escolham com calma."),
        )),
        "j_ruinas" to NarrationClip("j_ruinas", R.raw.narr_j_ruinas, 10800, listOf(
            NarrationLine(0, 2987, "Colunas partidas cercam um pátio de pedra."),
            NarrationLine(3267, 6595, "No centro, a Sentinela Ancestral guarda a passagem."),
            NarrationLine(6875, 10459, "Pelas ravinas, o caminho é mais longo... e menos vigiado."),
        )),
        "j_portao" to NarrationClip("j_portao", R.raw.narr_j_portao, 10400, listOf(
            NarrationLine(0, 2752, "Sob a torre do sino rachado, Kael aguarda."),
            NarrationLine(3032, 6061, "O General das Cinzas apoia a espada na pedra."),
            NarrationLine(6341, 10075, "O caminho que vocês escolheram decide como ele vai lutar."),
        )),
        "j_pantano" to NarrationClip("j_pantano", R.raw.narr_j_pantano, 12100, listOf(
            NarrationLine(0, 3307, "Na névoa, o gelo de Ilsa abre caminho sobre a água."),
            NarrationLine(3587, 6061, "A brasa de Rhen queima os espinheiros."),
            NarrationLine(6341, 9605, "Mas o fogo derrete o gelo... pensem na ordem."),
            NarrationLine(9885, 11784, "E, sob a lama, algo reluz."),
        )),
        "j_selos" to NarrationClip("j_selos", R.raw.narr_j_selos, 12000, listOf(
            NarrationLine(0, 2816, "Três anéis de pedra guardam a passagem."),
            NarrationLine(3096, 5997, "Girar um anel faz o vizinho girar ao contrário."),
            NarrationLine(6277, 8240, "Cada giro range na pedra."),
            NarrationLine(8520, 11720, "Alinhem os selos antes que a Sentinela desperte."),
        )),
        "j_selos_falha" to NarrationClip("j_selos_falha", R.raw.narr_j_selos_falha, 5300, listOf(
            NarrationLine(0, 2432, "Os selos rangem uma última vez..."),
            NarrationLine(2712, 5016, "A Sentinela Ancestral desperta."),
        )),
        "j_bencao" to NarrationClip("j_bencao", R.raw.narr_j_bencao, 5100, listOf(
            NarrationLine(0, 1920, "O elo entre vocês cresce."),
            NarrationLine(2200, 4739, "Escolham uma bênção para levar adiante."),
        )),
        "j_fim" to NarrationClip("j_fim", R.raw.narr_j_fim, 8800, listOf(
            NarrationLine(0, 1024, "Kael caiu."),
            NarrationLine(1304, 4504, "No alto da serra, o Sino do Alvorecer volta a soar."),
            NarrationLine(4784, 8432, "As cinzas assentam... e o elo de vocês segue mais forte."),
        )),
    )
}

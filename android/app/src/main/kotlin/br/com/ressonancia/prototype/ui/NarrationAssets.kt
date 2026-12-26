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
        "v_estacao" to NarrationClip("v_estacao", R.raw.narr_v_estacao, 16000, listOf(
            NarrationLine(0, 4437, "A Fenda deixa vocês numa estação que nenhum mapa de Solvarra conhece."),
            NarrationLine(4717, 10755, "A chuva escorre pelo neon enquanto Rhen e Ilsa escutam o mesmo anúncio calmo: hoje é o dia perfeito."),
            NarrationLine(11035, 15664, "Drones cercam o Mercado Suspenso, e um sinal de Lasca pulsa nos trilhos."),
        )),
        "v_avenida" to NarrationClip("v_avenida", R.raw.narr_v_avenida, 12700, listOf(
            NarrationLine(0, 4011, "O viaduto corta a avenida sobre o leito seco de um rio antigo."),
            NarrationLine(4291, 7811, "Um bonde de carga trava sob um enxame de drones."),
            NarrationLine(8091, 12400, "Por baixo dos pilares, um túnel de manutenção zumbe com fios soltos."),
        )),
        "v_oficina" to NarrationClip("v_oficina", R.raw.narr_v_oficina, 14400, listOf(
            NarrationLine(0, 4928, "Sob um toldo remendado, Maia conserta drones enquanto Teo vigia a escada."),
            NarrationLine(5208, 10093, "Ninguém nesta oficina repete o dia perfeito: aqui, a cidade ainda lembra."),
            NarrationLine(10373, 14021, "Há tempo para um só cuidado antes da Torre de Transmissão."),
        )),
        "v_torre" to NarrationClip("v_torre", R.raw.narr_v_torre, 12300, listOf(
            NarrationLine(0, 5248, "A escadaria em espiral sobe rumo às antenas que espalham o mesmo dia pela cidade."),
            NarrationLine(5528, 8579, "Na base, o Executor Cromo guarda o elevador."),
            NarrationLine(8859, 11931, "No alto, três anéis giram fora de sintonia."),
        )),
        "v_coracao" to NarrationClip("v_coracao", R.raw.narr_v_coracao, 12700, listOf(
            NarrationLine(0, 4757, "No centro da cidade, uma Lasca gigante pulsa dentro de um anel de luz."),
            NarrationLine(5037, 8323, "A Aurora Perpétua repete que hoje é o dia perfeito."),
            NarrationLine(8603, 12400, "Rhen e Ilsa reconhecem o anel do Sino no coração da Rede."),
        )),
        "v_circuito" to NarrationClip("v_circuito", R.raw.narr_v_circuito, 14000, listOf(
            NarrationLine(0, 5056, "No túnel sob o viaduto, Ilsa redireciona os fios e Rhen solda os contatos."),
            NarrationLine(5336, 10819, "Mas cada solda põe em curto o fio ao lado: soldem primeiro, redirecionem depois."),
            NarrationLine(11099, 13637, "E, entre os cabos, algo antigo reluz."),
        )),
        "v_antenas" to NarrationClip("v_antenas", R.raw.narr_v_antenas, 10900, listOf(
            NarrationLine(0, 3733, "Três anéis de antena giram engrenados no topo da torre."),
            NarrationLine(4013, 6915, "Girar um anel faz o vizinho girar ao contrário."),
            NarrationLine(7195, 10608, "Alinhem os três sinais antes que o Executor desperte."),
        )),
        "v_antenas_falha" to NarrationClip("v_antenas_falha", R.raw.narr_v_antenas_falha, 5000, listOf(
            NarrationLine(0, 2347, "As antenas chiam uma última vez..."),
            NarrationLine(2627, 4675, "O Executor Cromo desperta."),
        )),
        "v_bencao" to NarrationClip("v_bencao", R.raw.narr_v_bencao, 5800, listOf(
            NarrationLine(0, 2304, "O sinal do elo se firma na Rede."),
            NarrationLine(2584, 5421, "Escolham uma bênção para atravessar Voltéria."),
        )),
        "v_fim" to NarrationClip("v_fim", R.raw.narr_v_fim, 12300, listOf(
            NarrationLine(0, 2987, "Os anéis da Aurora Perpétua se apagam um a um."),
            NarrationLine(3267, 7939, "Pela primeira vez em muito tempo, Voltéria amanhece num dia diferente."),
            NarrationLine(8219, 11952, "E o elo de vocês atravessa o tempo inteiro outra vez."),
        )),
        "prologo_solvarra" to NarrationClip("prologo_solvarra", R.raw.narr_prologo_solvarra, 20100, listOf(
            NarrationLine(0, 5227, "O Sino do Alvorecer rachou no alto da serra, soltando cinzas e Ecos sobre Solvarra."),
            NarrationLine(5507, 13400, "Rhen, ferreiro da brasa, e Ilsa, guardiã do gelo, descobrem que suas Faíscas só despertam o Supremo quando agem em sintonia."),
            NarrationLine(13680, 19760, "Unidos pela Ponte e pelo Elo, atravessem os cinco atos e enfrentem Kael no Portão de Cinzas."),
        )),
        "prologo_volteria" to NarrationClip("prologo_volteria", R.raw.narr_prologo_volteria, 17800, listOf(
            NarrationLine(0, 5504, "Uma Fenda no tempo lança Rhen e Ilsa séculos à frente, nas ruas de neon de Voltéria."),
            NarrationLine(5784, 11565, "Aqui, a Rede apaga memórias num eterno dia perfeito, e cada turno carrega a Sobrecarga."),
            NarrationLine(11845, 17435, "No Coração da Rede, a Aurora Perpétua guarda a Lasca que um dia foi o Sino do Alvorecer."),
        )),
    )
}

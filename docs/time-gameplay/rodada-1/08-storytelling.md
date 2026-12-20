# Rodada 1 · Storytelling: roteiro e coesão

20/12/2026 · diagnóstico só de leitura. Nada foi editado no código. Marcas D/B/T/F como no GDD 5.0. Tudo o que está em §c é **proposta B**: toda lore nova depende do aval do autor.

## (a) Mapa atual: a história como o jogador a vive

| Momento | O que o jogador vive | O que fica solto |
|---|---|---|
| Prólogo (`PrologueScreen.kt:76-90`) | Sino rachou, Ecos, Kael no fim | Por que Kael? O que é a Ordem? |
| Ato 1 Taverna (`Journey.kt:268-290`) | Vila ou rastros | Os heróis não falam nem preferem um lado |
| Ato 2 Estrada (`:296-329`) | Caravana ou pântano | Abandonar a caravana não é dito, mas vira fato (`Chronicle.kt:95`) |
| Ato 3 Acampamento (`:334-355`) | Gestão de recurso | Nenhum momento entre os dois |
| Ato 4 Ruínas (`:360-399`) | Risco contra Carga de Kael | Por que a Sentinela guarda o caminho dele? |
| Ato 5 Portão | "General das Cinzas", "Portador da Lasca" (`EnemyVisualSpec.kt:271`) | Kael não diz, não quer e não tem passado |
| Fim (`Journey.kt:205-208`) | Armadura se desfaz; números de Vida | A rota não é lembrada; o problema parece resolvido |
| Diário (`VictoryJournalScreen.kt:78`) | Única pista sobre Kael, após vencer | Chega tarde para dar peso à luta |
| Voltéria (`Journey.kt:511-666`, `Echo.kt`) | Fenda, Aurora, Maia, Teo, 5 ecos | Ninguém abriu a Fenda no fim de Solvarra |

**Leitura:** Solvarra é uma fila de dilemas de recurso com cenário. Os heróis não opinam, Kael não tem motivo e as escolhas só pesam em Voltéria (ecos E1–E5), que nem todos abrem. É o lado narrativo da gameplay "vazia".

## (b) Incoerências, com evidência

1. **O fim de Solvarra fecha o problema que Voltéria precisa aberto (grave).** Os textos dizem "No alto da serra, o Sino do Alvorecer volta a soar" (`NarrationAssets.kt:91`) e "o sino torna a soar" (`:35`). Voltéria parte de "a Lasca que um dia foi o Sino" (`NarrationAssets.kt:146`, `PrologueScreen.kt:70`) e de Lascas queimadas como bateria (eras §3.1). Nenhum texto do fim abre a Fenda (`Journey.kt:205-208`), mas o prólogo de Voltéria diz "Ao atravessar a Fenda" (`PrologueScreen.kt:60`).
2. **Kael não tem identidade (grave).** Ele aparece como "General das Cinzas" com "guarda avançada" (`Journey.kt:284, 404`), o que sugere um exército. Também é "Portador da Lasca" (`EnemyVisualSpec.kt:271`), termo que o GDD usa para os heróis (`game_design_document.md:46`). E a "armadura de cinzas se desfaz em fagulhas" (`Journey.kt:207`), como um Eco. Ele é homem, Eco ou general? O jogador só recebe uma pista no diário, depois de vencer (`VictoryJournalScreen.kt:78`).
3. **A relação entre os heróis se contradiz (grave).** "Rhen e Ilsa, seus caminhos se cruzam agora" (`NarrationAssets.kt:9`) indica que acabaram de se conhecer. Mas "Ilsa observa os fios de luz que ligam suas Faíscas" (`Journey.kt:269`) indica um vínculo antigo. O prólogo diz que eles "descobrem" a sintonia (`NarrationAssets.kt:140`). O GDD diz que a Ordem forma duplas (`game_design_document.md:46`). Em Solvarra os dois nunca falam; as únicas falas estão nos ecos de Voltéria (`Echo.kt:115, 130`).
4. **A identidade da Ilsa muda de fonte para fonte.** Ela é "estudiosa que fortalece e controla Faíscas" (GDD:46), "guardiã do gelo" (`NarrationAssets.kt:140`), "tece o gelo" (`PrologueScreen.kt:83`) e "estudiosa do cristal e do gelo" (`cartas-base-e-estilos.md:382`). Mas cartas-mundos §3.1 diz "fios marfim-dourados; cristal e gelo só no efeito" (`cartas-mundos-0.6.md:108`).
5. **Escolhas sem retorno dentro de Solvarra.** O GDD §3.1 exige "Recordar rota/preparação" no encerramento (`game_design_document.md:100`), e o arco clássico fazia isso (`AdventureEngine.kt:172-178`). A jornada perdeu esse retorno: o fim é igual para todos (`JourneyDirector.kt:466-474`). A frase "Deixada para trás no caminho do pântano" (`Chronicle.kt:95`) registra um abandono que a opção nunca anunciou (`Journey.kt:312`).
6. **O texto promete regras que não existem.** "Faíscas só despertam o Supremo quando agem em sintonia" (`NarrationAssets.kt:140`) e "Cada combo alimenta o Supremo dos dois" (`PrologueScreen.kt:83`) não batem com a regra: cada herói carrega o próprio medidor pelas próprias fusões. O guia proíbe ambientação que promete vantagem (`guia_de_textos_do_jogo.md:9`). O próprio guia diz "Ao chegar a 8" (`:202`) contra "seis Centelhas" (`:123`, GDD:31).
7. **Mecânica e comércio dentro da narração.** "Com 5 atos vencidos (Vida final Rhen x/y…)" aparece no texto do fim (`JourneyDirector.kt:472`), e "Só a loja a torna sua para sempre" na cena do empréstimo (`JourneyDirector.kt:670`).
8. **Documentos contra "herói nunca muda de roupa"** (ROADMAP:149): "Formas… com outra roupa" (`cartas-base-e-estilos.md:377`), Rhen · Voltéria com óculos de solda (`cartas-mundos-0.6.md:105, 337`). "Caídos num mundo futurista" (`:13`) convive com a correção (`:49`).
9. **Detalhes.** "Ruínas da Lasca" rotula a luta do ato 1 (`WorldVisualAssets.kt:260`); "uma fogueira até enfrentar Kael" é o arco clássico (`HowToPlayGuide.kt:43`); o Teo do app "vigia a escada" (`Journey.kt:588`), o dos documentos "rouba a Lasca" (`cartas-mundos-0.6.md:319`).

## (c) Proposta de roteiro (B)

### Premissa em 3 frases

1. O Sino do Alvorecer foi fundido para soar em dois tons. Desde que rachou, cada Lasca repete uma lembrança, e as lembranças viram Ecos.
2. Rhen e Ilsa, recém-unidos pela Ordem do Elo, precisam chegar ao Portão de Cinzas. Lá, Kael, um Portador que perdeu a dupla e tentou tocar o Sino sozinho, guarda a maior Lasca para não perder a voz que ela repete.
3. Vencer Kael não conserta o Sino. A Lasca dele abre uma Fenda para Voltéria, o futuro que queima essas Lascas, repete um dia perfeito e esqueceu o que a dupla fez.

**Tema: lembrar contra repetir.** Ele já é o conflito de Voltéria (`cartas-mundos-0.6.md:51`). Kael passa a ser o primeiro caso: repete a dor em vez de seguir. A Aurora repete o dia perfeito. A dupla lembra e segue junta.

### Por que cooperar (razão narrativa)

A **Ressonância** é o Sino tocando de novo em dois tons. A direção de arte já descreve esse clímax como "duas fontes luminosas que se encontram num pulso de sino" (`direcao_de_arte.md:201`). Kael é o espelho: um tom só, e o Sino rachou. Se a Quebra em Dupla (`5.0-J.5`) for adotada, o golpe carregado ganha a mesma leitura ("dois tons racham o Eco"), mas só no texto da regra, sem prometer nada fora dela.

### Arco dos heróis

- **Rhen**, ferreiro impulsivo, protege o que está à frente e aprende a esperar o fio de Ilsa (o Elo promove as cartas dele: a mecânica já conta isso).
- **Ilsa**, estudiosa dos fios do Elo (gelo e cristal como efeito), pensa na causa, entende Kael e toca a Lasca no fim. Aprende a arriscar no presente.
- **Kael** é a dupla que não houve. Não muda; a derrota faz a Lasca soar em dois tons.

### Função de cada ato

| Ato | Função | Gancho com a escolha |
|---|---|---|
| 1 Taverna | Apresenta a dupla discordando | Cada opção é a voz de um herói, e o voto em dupla vira posição pessoal |
| 2 Estrada | Custo moral | Mostrar que o pântano deixa a caravana sozinha |
| 3 Acampamento | Laço e revelação sobre Kael | Uma fala lembra a escolha dos atos 1 e 2 |
| 4 Ruínas | Os guardiões são da Ordem e foram tomados pela Lasca | Selos = chave da Ordem; Ilsa conhece |
| 5 Portão | Kael fala; a abertura da luta tem causa narrativa | A Carga muda porque vocês fizeram algo |
| Fim | Lembra a rota e abre a Fenda | Ponte direta para Voltéria |

### Cenas-chave reescritas

Frases curtas, com a consequência mecânica fora do texto, como hoje (`mechanicalConsequencePt`). Nenhuma promete regra.

**ST-1 · Prólogo de Solvarra.** Entra em `PrologueScreen.kt:76-90` e no clipe `prologo_solvarra` (`NarrationAssets.kt:138-142`). Esforço **M** (regravar a voz Kokoro). Sem dependência de regra.
> *O Sino Rachado.* No alto da serra, o Sino do Alvorecer rachou. Ele foi fundido para soar em dois tons. Agora cada Lasca repete uma lembrança, e as lembranças viram Ecos.
> *Dois tons.* A Ordem do Elo acaba de unir Rhen, ferreiro de brasa, e Ilsa, estudiosa dos fios de luz. Quando os dois soltam o Supremo juntos, as Faíscas soam como o Sino: é a Ressonância.
> *O Portão de Cinzas.* Kael, um Portador que perdeu a dupla, guarda a maior Lasca. Algumas escolhas do caminho mudam como ele abre a luta.

**ST-2 · Taverna (ato 1).** Entra em `Journey.kt:268-290` (`narrativePt` das opções) e no clipe `j_taverna`. Esforço **P** (texto) a **M** (voz). Dependência com game design: aceitar que cada opção carregue a voz de um herói, sem mudar o voto.
> Cinzas frias chegam à Taverna do Elo. Rhen e Ilsa foram unidos pela Ordem há três dias e ainda discordam em quase tudo. Uivos cercam a vila. Pegadas de armadura sobem para o Portão de Cinzas.
> *Proteger a vila:* "Ninguém fica para trás", diz Rhen. Conter a matilha antes que alcance as oficinas.
> *Seguir os rastros:* "Os rastros levam a quem chama os Ecos", diz Ilsa. A vila terá de resistir sozinha.

**ST-3 · Acampamento (ato 3), com variante pela escolha.** Entra em `Journey.kt:334-335` e numa nova regra de eco **dentro da mesma jornada** (Presente → Presente). Esforço **M**. Dependência com backend: hoje o eco lê só a Crônica congelada no início (`Echo.kt:22-28`), então é preciso uma condição que leia os pivôs já confirmados na jornada em curso. A eras §3.3 regra 1 já prevê esses fatos.
> Brasas antigas ainda quentes. Rhen afia a espada. Ilsa lê um caderno da Ordem.
> *(vila)* "Você teria deixado a vila?", pergunta Rhen. "Teria", diz Ilsa. "E você teria deixado Kael escapar." *(rastros: as falas se invertem.)*
> "Aqui diz que Kael era Portador. A dupla dele caiu no dia em que o Sino rachou."
> *(caravana perdida)* Atrás de vocês, a estrada está escura. Nenhuma fogueira da caravana.

Para ST-2 sair coerente, a opção do pântano ganha a frase "A caravana seguirá sem escolta." (`Journey.kt:312`, esforço **P**).

**ST-4 · Portão e entrada de Kael (ato 5).** Entra em `Journey.kt:404-405` e no clipe `j_portao`. A causa da Carga vira uma frase por fato, em `JourneyDirector.openingChargeLinePt` (`:226-230`). Esforço **M**.
> Sob a torre do sino rachado, Kael apoia a espada no lajedo. A armadura é de cinza. Dentro dela, uma Lasca pulsa com a voz de alguém.
> "Uma Faísca basta. Eu toquei o Sino sozinho. Ele rachou, e eu fiquei. Voltem para a sua Ordem."
> Causa da Carga: *rastros:* "A guarda avançada não voltou: Kael não teve tempo de se preparar." *Selos:* "Os selos da Ordem se fecharam atrás de vocês." *Ravinas:* "As Sentinelas avisaram Kael."

Uma fala opcional na Fase 2 (`CombatPresentation.kt:139`, só para Kael), esforço **P**: "Dois tons… o Sino nunca respondeu a mim."

**ST-5 · Fim de Solvarra e ponte para Voltéria.** Entra em `JourneyEnding` (`Journey.kt:203-211`), na montagem do fim (`JourneyDirector.kt:466-474`, movendo a "Vida final" para o painel de resultado) e no clipe `j_fim`. Esforço **M**. Dependência com backend: o fim precisa ganhar linhas por pivô, como dado.
> A armadura de Kael se desfaz em cinza. No chão fica a Lasca, quente como brasa. Ela repete um som que vocês nunca ouviram: o Sino em dois tons.
> *(vila)* A vila acende as lanternas para a dupla. *(rastros)* A vila resistiu sozinha e conta isso a quem passa.
> *(caravana salva)* A caravana chega ao norte com o brasão da dupla nas carroças. *(perdida)* Da caravana, ninguém teve notícia.
> Ilsa toca a Lasca. Ela abre uma Fenda. Do outro lado, luz fria e um anúncio calmo: hoje é o dia perfeito.

As linhas de pivô são exatamente as que os ecos E1–E4 leem, então Voltéria passa a confirmar o que o fim prometeu.

**ST-6 · Voltéria, ato 1.** Em `Journey.kt:524` e no eco E3 (`Echo.kt:127`), esforço **P**: "A Fenda deixa Rhen e Ilsa numa estação… A Lasca de Kael ainda está morna na mão de Ilsa."

### Escolhas → consequência narrativa

| Pivô (já existe) | Em Solvarra (novo) | Fim de Solvarra (novo) | Voltéria (existe) |
|---|---|---|---|
| `vila.destino` | Falas invertidas no acampamento (ST-3) | Lanternas ou "resistiu sozinha" | E3 estátua / E4 rota de manutenção |
| `ponte_brasas.caravana` | Estrada escura (ST-3) | Brasão ou "ninguém teve notícia" | E1 Feira / E2 bonde vazio |
| `ruinas_sentinela.sentinela` | Causa da Carga de Kael (ST-4) | — | E5 marcas na torre |

Os IDs, os números e as consequências mecânicas ficam como estão; só entram texto e uma condição de leitura. A Crônica continua sendo escrita apenas pela escolha confirmada.

## (d) O que NÃO mexer

- IDs de opção, pivô, eco, `variantId` e chaves do Códex (saves e Diamantes dependem deles), além de números, consequências e ordem dos atos.
- Arco clássico `5.0-T.1/T.2` (`AdventureEngine.kt`): está congelado. Atenção: `resumeSummaryTextPt` é estado salvo. Antes de mudar um texto que vai para ele, conferir os goldens.
- Aparência dos heróis, nomes originais, ausência de citação a obras e o aviso "cenas preparadas" (nada de IA).
- Os ecos E1–E5 e as falas de Voltéria: já são o melhor texto do jogo; só ganham a amarração de ST-6.
- A frase de ambientação nunca promete regra (corrigir ST-1 é justamente isso).

## Futuro (F)

O amigo da Era do Molde (CE-13), a cena de troca de dupla "a Lasca só leva dois" (CE-14), o nome e a história do parceiro de Kael, o Teo roubando a Lasca (`teo_deve_favor`), os finais múltiplos da Aurora (`sino_temperado`), as falas variáveis do Super Narrador e a revisão da ideia de "Formas guardadas na Lasca" contra a regra da roupa. As incoerências 4, 8 e 9 pedem só alinhar documentos, sem código.

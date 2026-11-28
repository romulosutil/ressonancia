# APK 0.5.0 — Provas, bênçãos com identidade, voz na jornada e poses do lote 5

30/10/2026. Resposta ao retorno do autor sobre a 0.4.0: (1) a voz do narrador sumiu; (2) os desvios dos atos e os poderes estão genéricos; (3) entraram as imagens do lote 5. Esta etapa fecha o conteúdo do primeiro mundo antes de loja e cartas para a Play Store.

Marcas: D direção definida, B regra padrão sem validação de balanceamento, T hipótese para teste.

## 1. Diagnóstico

- **Voz (bug).** Desde a 0.3.0 o padrão é **Nova jornada**, cujas telas (`JourneySceneScreen`, bênção, empréstimo, fim) nunca chamam `playNarration`. A voz só existia na aventura clássica (Taverna, Fogueira, Portão, Encerramento). Os textos da jornada nunca foram gravados.
- **"Puzzles" genéricos.** Os desvios sem luta são só números: "Atravessar o pântano" = perder 15% da Vida. Não há decisão nem habilidade do jogador.
- **Poderes genéricos.** Três das onze bênçãos são "+X% de dano" sem condição; nenhuma bênção aparece no combate quando age.

## 2. Provas (D: existem; B: números)

Uma **Prova** é um quebra-cabeça curto, determinístico, de tabuleiro pequeno, que usa a identidade dos heróis: **brasa de Rhen** e **gelo de Ilsa**. Vive no motor puro (`core`), com estado salvo (retomada no meio), desfazer exato e camada visual separada. Layouts são **autorais** (3 por prova, escolhidos pela semente da jornada) e um teste resolve cada um por busca exaustiva.

Só jornadas **offline** (solo com bot e dupla no mesmo aparelho) têm Provas: `JourneyState.provasEnabled = true` em jornadas novas do app. Salas remotas e saves antigos mantêm o conteúdo 0.3.0 (flag falsa, opções iguais), então **servidor e protocolo não mudam** (continua o 0.3.0). Na dupla local, os dois jogam a mesma tela: cada um usa o poder do seu herói.

### 2.1 Travessia do Pântano (ato 2, opção "Atravessar o pântano")

- Grade 5×6. Células: **Pedra** (passa), **Água** (Ilsa congela → **Gelo**, passa), **Espinheiro** (Rhen queima → **Cinza**, passa), **Lama funda** (nunca passa). Uma célula de **Partida** no topo, uma **Saída** embaixo e uma **Relíquia** ("algo que reluz sob a lama").
- **Interferência (o coração da prova):** queimar um Espinheiro derrete o Gelo ortogonalmente vizinho de volta a Água (vapor). A ordem importa: queime primeiro, congele depois.
- Cargas por layout (ex.: Gelo 3, Brasa 2). Desfazer um passo e Recomeçar são livres.
- "Atravessar" fica ativo quando há caminho ortogonal Partida→Saída. A Relíquia é coletada se estiver ligada à Partida nesse momento.
- **Resultado:** atravessou → **sem perda de Vida** + escolha de empréstimo (como antes). Com a Relíquia → também a bênção-relíquia **Luz-fátua**. **Desistir** → perda de 15% (a regra antiga) + empréstimo.
- Requisitos de layout (testados): a Saída tem solução; a Relíquia tem solução que usa todas as cargas e **falha** na ordem ingênua (congelar antes de queimar ao lado).
- **Dica do parceiro** (utility AI): o solver avalia os próximos lances e o herói parceiro diz, em uma frase, o melhor lance — priorizando Relíquia+Saída, depois Saída. Em solo o bot dá a dica; na dupla ela é opcional.

### 2.2 Selos da Sentinela (ato 4, nova terceira opção "Decifrar os selos")

- Três anéis de pedra (externo **Brasa**, meio **Elo**, interno **Gelo**), 6 posições cada; cada anel tem um selo marcado. Meta: os três selos no topo (o entalhe do portão).
- **Engrenagem:** girar um anel 1 passo gira o(s) vizinho(s) 1 passo no sentido contrário. Vetores mod 6: externo (1,−1,0), meio (−1,1,−1), interno (0,−1,1); os dois sentidos são permitidos. A matriz é unimodular: toda configuração tem solução.
- **Giros limitados:** ótimo (BFS) + 2. Sem desfazer: cada giro é um rangido que pode acordar a Sentinela.
- **Resultado:** alinhou → passa **sem luta**, Kael começa com **−1 de Carga**, e a dupla pega emprestada a técnica das ruínas (Brado Rubro / Lança de Cristal). Sem os Diamantes de elite. Esgotou os giros → a **Sentinela Ancestral desperta**: luta da elite (Ancestral + Eco-Lobo, recompensa de elite), sem empréstimo.
- Layouts: ótimo entre 4 e 6 giros (testado).

## 3. Bênçãos com identidade (D: nomes e gatilhos; B: números)

Os códigos salvos (`JourneyPerkId.code`) não mudam; mudam nome, efeito e apresentação. Cada bênção tem **afinidade** (Rhen, Ilsa ou Dupla), **emblema** e uma **linha de lenda**. As três de dano plano viram gatilhos:

| Código | Nome | Efeito (B) |
|---|---|---|
| dano_rhen | **Brasa Rancorosa** | Quando Rhen sofre dano de inimigo, o próximo Ataque dele causa +25% (não acumula). |
| dano_ilsa | **Olhar do Inverno** | Golpes de Ilsa em alvo Congelado, ou ainda com geada (até 2 turnos depois do Congelar), causam +25%. (0.5.0: só no turno do Congelar.) |
| dano_dupla | **Martelo e Bigorna** | Quando os dois atingem o mesmo inimigo no mesmo turno, o segundo golpe causa +20%. |
| relíquia (nova, não sorteada) | **Luz-fátua** | Uma vez **por jornada**, o golpe que derrubaria um herói que ainda tinha pelo menos **20% da Vida máx.** o deixa com 1 de Vida; gasta só quando a vitória daquela luta é confirmada. (0.5.0: qualquer herói que cairia, sem o piso de 20%.) |

As demais mantêm o efeito e ganham lenda e emblema. Quando uma bênção de gatilho age, o motor emite um evento e a arena mostra o emblema e o nome sobre o herói. Prévia, bot e combate usam a mesma função de dano. Os números vêm de `JourneyBalance` e passam pela calibração por simulação (nenhuma bênção isolada move a derrota nov+nov no Kael em mais de 5 pp). Resultado da 0.5.0 ([calibração §13](jornada-0.3.0-calibracao.md)): Brasa Rancorosa −1,1 pp, Olhar do Inverno −0,2 pp, Martelo e Bigorna −1,7 pp; **Luz-fátua −6,8 pp**, acima do limite mesmo uma vez por jornada.

**Ajuste do motor (após a 0.5.0, §13.1 da calibração; simulação, não playtest).** Duas regras D novas, cada uma com um número B no catálogo:

- **Luz-fátua** (D: só segura quem ainda estava firme; B: `PERK_LAST_STAND_MIN_HP_PCT = 20`). A sonda mostrou que quase todo o efeito vinha de heróis já sangrando na Fase 2 de Kael (só na Fase 1: −0,1 pp). Com o piso de 20% da Vida máx. antes do golpe: **−2,9 pp** [−3,7; −2,2], dentro do limite. Curva medida: 0% −6,8; 15% −4,3; 20% −3,0; 25% −2,1; 30% −1,2; 40% 0. Continua uma vez por jornada, gasta só na vitória confirmada, sem regra especial para chefe. Golpe em herói abaixo do piso não a gasta: ela fica para depois. Fora do chefe ela quase não age na simulação: os pares simulados não perdem nenhuma luta dos atos 2–4 (0 derrotas com ou sem a relíquia), e nos 3.004 combates desses atos do `nov+nov` ela segurou um herói em 2. Seu valor fora do chefe é de seguro, e precisa de playtest humano (**T**).
- **Olhar do Inverno** (D: a geada fica no alvo; B: `PERK_FROZEN_TARGET_ILSA_LINGER_TURNS = 2`, bônus mantido em 25%). O gatilho de 0.5.0 exigia Congelar e golpear no mesmo turno. Agora vale enquanto o alvo está Congelado ou até 2 turnos depois do Congelar (a mesma janela da Resistência que o Congelar cria). Resultado: **−2,1 pp** [−2,9; −1,4], −0,28 turno no novato, −0,12 no `coop` e −0,14 no `bot`, na faixa de Brasa Rancorosa (−1,1) e Martelo e Bigorna (−1,7). Também medidos: geada de 1 turno −1,2 pp; 1 turno com 35% −1,9 pp; incluir alvo Estilhaçado (sem geada) −0,45 pp.
  Na tela (0.5.1): o chip de estados do inimigo mostra "❄ Geada · N" enquanto a geada vale (N conta o turno atual; "❄N" na barra de chefe), lido do mesmo estado do motor (`perkTriggers.frostUntilTurnByEnemy`). Sem a bênção não aparece.

Nenhuma bênção isolada passa de 5 pp na sonda. Os números continuam **B** até o playtest humano.

## 4. Voz na jornada (D)

Mesmo narrador local (Kokoro `pm_santa`, offline). Clipes novos: um por ato (`j_taverna`, `j_estrada`, `j_acampamento`, `j_ruinas`, `j_portao`), as provas (`j_pantano`, `j_selos`, `j_selos_falha`), a bênção (`j_bencao`) e o fim (`j_fim`). A cena do ato toca o clipe ao abrir, com legenda sincronizada e o mesmo botão "Voz ligada/desligada".

## 5. Poses do lote 5 (D)

Kael: repouso, preparo, golpe, Fase 2 e Fase 2 preparando, e a arte de entrada. Eco-Lobo: bote. Sentinela de Lasca: martelo erguido. Recorte do verde com remoção de franja e alinhamento pelos pés ao sprite de repouso, para a troca de pose não pular. A Sentinela Ancestral (E3) não foi gerada e segue com a pose única.

## 6. Fora desta etapa

Loja de Diamantes com dinheiro, cartas novas para a Play Store, Provas no multiplayer remoto.

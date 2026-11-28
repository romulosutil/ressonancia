# Cartas base e pacotes de estilo — Rhen, Ilsa e o terceiro herói

Rascunho de design, 04/11/2026. **Destino: a versão final do jogo** (decisão CE-1), junto com animação e ilustração novas; as versões de teste continuam com as cartas de hoje. Só documento: nada aqui está no código, e nada foi medido. Todos os números são **B** (recorte padrão sem balanceamento) até passar pela simulação. Vale junto com o [GDD 5.0](../game_design_document.md) §5 e [cartas e mundos](cartas-mundos-0.6.md). Onde este texto diverge deles, a divergência está dita e depende do sim do autor. A §8 registra a revisão de game design (04/11/2026), feita contra o código do motor, e o que ela mudou.

## 1. A premissa

A narrativa base é genérica: Rhen, o ferreiro, e Ilsa, a estudiosa, em Solvarra. A loja traz **estilos**: o mesmo herói com outra roupa, outros poderes e 3 técnicas novas, numa fantasia de gênero da cultura pop (futurista, lutador de aura, espadachim do tempo...).

Regras do pedido do autor:

| Id | Regra | Estado |
|---|---|---|
| E1 | Cada herói começa com 3 cartas base, ações normais de nível 1: Ataque, Defesa e Suporte | D (pedido) |
| E2 | 1 pacote = 3 cartas | D (pedido) |
| E3 | Rhen e Ilsa têm 3 pacotes de estilo cada | D (pedido) |
| E4 | Um terceiro herói comprável vem com 2 pacotes | D (pedido) |
| E5 | **Todo herói novo comba com Rhen ou com Ilsa.** É premissa do jogo | D (pedido) |

As regras que já valem e continuam valendo:
- carta nova é alternativa da mesma função, nunca versão mais forte (`alternativeTo`);
- nada aleatório é pago: o pacote mostra as 3 cartas antes da compra;
- a dupla tem sempre 2 heróis;
- personagens e técnicas são originais. A fantasia de gênero orienta o desenho, nunca uma obra: nenhum nome, golpe, roupa ou silhueta reconhecível de franquia aparece no app, na loja ou na arte (arte das cartas, §PI).

## 2. A gramática do combo (o que faz a E5 funcionar)

Para qualquer herói combar com Rhen ou Ilsa, as cartas nunca leem "o Rhen" ou "a Ilsa". Elas leem **o parceiro** e **estados genéricos**. Toda carta faz uma de duas coisas:

| Papel | O que faz | Operações do motor |
|---|---|---|
| **Prepara** | deixa algo pronto para o parceiro | bônus no próximo Ataque do parceiro, Promover, Estilhaçar, Chamuscar, Guarda no parceiro, Provocar |
| **Aproveita** | rende mais com o que o parceiro deixou | Sincronia (+N se o parceiro já acertou aquele inimigo no turno), dano sobre Chamuscar e Estilhaçar |

Regras de construção (**B**, para todo herói e pacote):
- **G1.** A carta de Suporte mira "o parceiro", nunca um herói pelo nome. No motor, o efeito já mira o parceiro; o "só Rhen" de hoje é texto e nome de campo.
- **G2.** O kit base de cada herói tem pelo menos uma carta que **Prepara** e uma que **Aproveita**.
- **G3.** Nenhuma carta testa a identidade do parceiro ("se o parceiro é Rhen..."). Ela só testa estados.
- **G4.** Todo pacote de estilo mantém os 3 papéis: uma alternativa de Ataque, uma de Defesa e uma de Suporte. Quem compra troca uma carta por outra da mesma função; o deck continua com 12.
- **G5.** O limite de Inspiração passa a ser **1 por herói por turno** (hoje é 1 para a dupla). Sem isso, a carta de Suporte de um herói bloqueia a do outro e a premissa não fecha. É mudança de regra: ver CE-6.

## 3. As cartas base

Cada carta custa 1 ação e entra com 3 cópias. O Bronze é a ação pura de nível 1; a fusão (Prata, Ouro) acrescenta o detalhe. Abreviações: **G** = Guarda; **RG** = remover a Guarda antes do golpe; **S+N** = Sincronia.

### Rhen — o que segura a linha (Vida 80)

| Carta | Tipo | Papel | Bronze | Prata | Ouro |
|---|---|---|---|---|---|
| **Golpe de Forja** | Ataque | Aproveita | 12 de dano | 16; S+4 | RG; 24; S+6 |
| **Muralha Rubra** | Defesa (Postura) | Prepara | Provocar e 5 G em si | Provocar, −25% de dano recebido, 6 G, contra-ataque 6 | Provocar, −35%, 8 G, contra-ataque 12, imunidade a efeito negativo |
| **Brado de Forja** | Suporte (Inspiração) | Prepara | +7 no próximo Ataque do parceiro | +9; 4 G no parceiro | +11; 6 G no parceiro |

### Ilsa — a que abre o caminho (Vida 60)

| Carta | Tipo | Papel | Bronze | Prata | Ouro |
|---|---|---|---|---|---|
| **Agulha de Cristal** | Ataque | Aproveita | 8 de dano | 11; S+3 | 15, Congelar e Estilhaçar (+50% no próximo Ataque naquele alvo) |
| **Véu Espelhado** (mantido) | Defesa (Guarda) | Prepara | 8 G a um herói | 12 G a um herói e reflexão 4 | 12 G em cada herói e anula o próximo efeito negativo de cada um |
| **Elo de Ressonância** | Suporte (Inspiração) | Prepara | +8 no próximo Ataque do parceiro | Promover 1 carta do parceiro que não seja Ouro | Promover 1 carta do parceiro que não seja Ouro e +6 no próximo Ataque dele (sem Exílio) |

Leitura rápida:
- **Rhen + Ilsa:** a Ilsa dá o Elo; o Rhen abre o alvo com o Golpe; a Agulha Prata aproveita a Sincronia. No Ouro, a Agulha congela e estilhaça para o Rhen fechar.
- **Herói novo + Rhen:** o Rhen Provoca e dá o Brado; o novo aproveita.
- **Herói novo + Ilsa:** a Ilsa promove e dá bônus; o novo aproveita.

### O que muda em relação às cartas de hoje

| Hoje (inicial) | Proposta | O que muda |
|---|---|---|
| Impacto do Alvorecer (R, Ataque) | Golpe de Forja | Mesmo Bronze (12). Sai a onda e o Atordoar; entra a Sincronia. Impacto, Corte Solar e Lâmina Ascendente viram alternativas |
| Postura do Leão (R, Postura) | Muralha Rubra | O Bronze ganha Guarda: bloqueio visível no nível 1 |
| Investida Rubra (R, Ataque) | Brado de Forja | **Maior mudança:** o Rhen troca o segundo Ataque por um Suporte. Perde dano próprio, e a Brasa Crescente rende menos (3 Ataques em 12 cartas). O Brado rende mais quando o Rhen joga antes do parceiro, o que depende da Iniciativa. **Medir antes da CE-1** |
| Prisão de Cristal (I, Controle) | Agulha de Cristal | Vira Ataque, para receber bônus do parceiro; ganha a Sincronia na Prata; o Congelar desce para o Ouro |
| Véu Espelhado (I, Guarda) | Véu Espelhado | Sem mudança. Um "Véu de Cristal" com Ouro menor seria só um Véu pior |
| Elo de Inspiração (I, Inspiração) | Elo de Ressonância | É o Elo do J.2 com a G1 (mira o parceiro) e outro Ouro: 1 promoção e +6, em vez de 2 promoções com Exílio. Substitui o Elo de hoje; não fica como alternativa |

**Impacto técnico (para a etapa que implementar):**
- trocar as cartas iniciais muda os 13 goldens e a calibração da jornada. Isso pede um ruleset novo (por exemplo `5.0-J.4`), com os antigos congelados e as metas de turnos por luta refeitas na simulação;
- a G5 (Inspiração por herói) entra no mesmo ruleset, com campo novo em `@EncodeDefault(NEVER)` para o fio remoto não mudar;
- o bot hoje supõe que só a Ilsa joga Inspiração (`UtilityCoordination.kt:180`) e precisa aprender o Brado;
- as cartas de hoje não somem: viram alternativas na coleção de quem já as tem.

## 4. Pacotes de estilo — o cardápio

> **Substituída pela §12 (04/11/2026).** O autor recusou heróis com roupa nova: o herói é sempre o mesmo, e cada carta é uma técnica com inspiração de anime e hype. Esta seção fica como histórico do raciocínio.


Um pacote é **um estilo de herói**: a variante visual "Herói · Estilo" mais 3 técnicas, uma por função (G4). Cada carta também se compra avulsa por 40 ◆; o pacote inteiro, com a variante visual, é em reais (o mesmo modelo dos pacotes temáticos de hoje, que descontam o que a pessoa já tem).

Foram 5 opções por herói. A coluna "Arte: nunca" diz o que **não** pode aparecer, para o estilo ficar no gênero e longe de uma obra.

### Rhen

| # | Estilo | Fantasia | Assinatura | Arte: nunca |
|---|---|---|---|---|
| **R-A** ✔ | **Rhen Neon** | futurista: armadura de placas, lâmina de plasma | fraco no Bronze, pico no Ouro | — (linha de Voltéria) |
| **R-B** ✔ | **Rhen Punho de Aura** | lutador de artes marciais, aura de energia, golpe carregado | golpe adiado: explode no fim do turno | esfera de energia entre as mãos; cabelo que muda de cor; quimono laranja |
| **R-C** ✔ | **Rhen Espadachim do Tempo** | viajante do tempo, espada curva, técnicas em dupla | **técnica dupla**: Sincronia alta | cabelo espetado ruivo; bandana; portal azul |
| R-D | Rhen Lâmina-Gatilho | mercenário de jaqueta, espada que dispara | disparo: quebra a Guarda e queima | cicatriz na testa; jaqueta com gola de pelo; lâmina com cano de revólver |
| R-E | Rhen Corsário | capitão pirata, luta de punhos, tripulação | acerta todos e protege todos | chapéu de palha; membros que esticam; cicatriz sob o olho |

### Ilsa

| # | Estilo | Fantasia | Assinatura | Arte: nunca |
|---|---|---|---|---|
| I-A | Ilsa Neon | hacker de hologramas | desligar o inimigo: Atordoar e tirar Carga | — (linha de Voltéria) |
| **I-B** ✔ | **Ilsa Invocadora** | convoca um espírito de gelo | o espírito ataca no fim do turno | invocação com selo no chão de uma obra; criatura reconhecível |
| **I-C** ✔ | **Ilsa Guardiã Celeste** | heroína mágica, estrelas e barreiras | proteção: Guarda em todos e anular efeito negativo | tiara com lua; uniforme de marinheiro; varinha de coração |
| I-D | Ilsa Leitora de Tempestades | navegadora que lê o clima | controle em área | bastão de clima (a Ilsa não usa cajado); tatuagem de mapa no ombro |
| **I-E** ✔ | **Ilsa Alquimista Inventora** | cápsulas e engenhocas | a melhor preparadora: promoção desde o Bronze | cápsula numerada com logotipo; cabelo azul com laço |

**Escolha do autor (04/11/2026, CE-2 fechada):** Rhen **R-A, R-B, R-C** e Ilsa **I-B, I-C, I-E** (✔). As cartas completas estão na §7. R-D, R-E, I-A e I-D ficam para uma segunda leva. Os seis cobrem as três assinaturas que o motor já tem: golpe adiado, Sincronia e promoção.

## 5. O terceiro herói — 2 pacotes

**Proposta:** o herói comprável vem com o **pacote 1 = kit base** (3 cartas, as ações de nível 1 dele, entregues com a compra) e o **pacote 2 = o primeiro estilo** dele (3 alternativas, vendido à parte ou junto). Isso fecha com cartas-mundos, onde Teo e Maia já têm 3 cartas base + 3 alternativas.

| Opção | Quem | Vida e passiva | Com o Rhen | Com a Ilsa | Risco |
|---|---|---|---|---|---|
| **T-1 (recomendada)** | **Teo "Estalo" Varga**, duelista veloz | 70; Contratempo: +4 se o parceiro já atingiu o alvo | o Rhen Provoca e dá Brado; o Teo fecha | a Ilsa promove e dá bônus; o Teo fecha | dois atacantes com o Rhen, mas o Brado de Forja (§3) agora dá suporte |
| T-2 | **Maia Corvo**, sucateira | 65; cura e Enfraquecer | dupla tanque + cura, muito sólida | duas suportes, pouco dano | traz a primeira cura do jogo: muda a calibração das lutas |
| T-3 | Herói novo, a definir | — | — | — | começa do zero, sem o esboço de cartas-mundos |

**Escolha do autor (04/11/2026, CE-3 fechada):** Teo. As 6 cartas dele estão na §9.

O Teo foi a recomendação porque a passiva dele **já é** a gramática do combo (G2): rende com qualquer parceiro que acerte antes. É a prova mais barata da E5. A revisão confirmou no código que a Sincronia conta acertos de qualquer carta de dano direto do parceiro, com uma condição: o registro só liga quando algum deck inicial tem carta com Sincronia (`GameEngine.kt:153-155`). Com o Golpe e a Agulha da §3, ele liga sempre.

## 6. Decisões em aberto

| Id | Decisão | Opções |
|---|---|---|
Decisões do autor em 04/11/2026:

| Id | Decisão | Resposta do autor |
|---|---|---|
| CE-1 | Trocar as cartas iniciais pelas da §3? | **Só na versão final.** Este desenho inteiro entra na versão final, junto com animação e ilustração novas. As versões de teste continuam com as cartas de hoje |
| CE-2 | Quais 3 estilos de cada herói | R-A, R-B, R-C · I-B, I-C, I-E |
| CE-3 | Terceiro herói | Teo (§9) |
| CE-4 | Onde os estilos entram na economia | **Linha "Estilos" fora das eras.** Não contam no r de nenhuma era; pacote em reais, com a variante visual; cada carta também avulsa a 40 ◆. As eras e o teste dos 30% não mudam |
| CE-5 | Rhen Neon reaproveita Voltéria? | Cartas novas, como na §7 |
| CE-6 | Limite de Inspiração | **1 por herói por turno** (G5) |
| CE-7 | Sincronia e o teto de 15 | Continua dentro do teto |
| CE-9 | O estilo ninja substitui as alternativas neon do Teo? | Substitui. Combo Suspenso, Seguimento Relâmpago e Duplo de Neon saem do plano |
| CE-10 | Ponte combinada Ilsa+Teo | Criar (§9, Trilho de Cristal) |
| CE-11 | Golpe adiado com parte imediata | Os bônus do atacante entram só na parte imediata |
| CE-12 | Dois heróis Provocando no mesmo turno | Vale o último a Provocar |

Como a CE-1 manda tudo para a versão final, as regras novas (CE-6, CE-11, CE-12, OP-2, S-1) também são alvo da versão final: nada muda no motor das versões de teste. O que fica para medir quando o ruleset final existir:
- **CE-8:** o Exílio da pilha é custo ou ganho? A força do Ajuste Fino Ouro depende disso.
- **O Brado no lugar da Investida:** o dano do Rhen.
- **A dupla Ilsa + Teo sem Provocar:** se a Ilsa (60) aguenta.

A paridade de sidegrade (Etapa 9) entra antes de qualquer venda.

## 7. As 18 cartas de estilo (B)

> **Substituída pela §12 (04/11/2026).** O autor recusou heróis com roupa nova: o herói é sempre o mesmo, e cada carta é uma técnica com inspiração de anime e hype. Esta seção fica como histórico do raciocínio.


Mesma convenção da §3: 1 ação, 3 cópias, Bronze → Prata → Ouro pela fusão. "No lugar de" é o `alternativeTo`: a carta base da mesma função que ela substitui no deck. "Troca" é o rascunho do `tradeoffText`. **adiado** = golpe que detona no fim do turno. Um asterisco (\*) marca carta que pede uma extensão do compilador de cartas (lista na §7.1).

### R-A · Rhen Neon — "fraco no Bronze, pico no Ouro"

| Carta | No lugar de | Bronze | Prata | Ouro | Troca |
|---|---|---|---|---|---|
| **Lâmina de Plasma** | Golpe de Forja | RG; 7 | RG; 13 | RG; 27 | Quebra a Guarda desde o Bronze e tem Ouro alto; perde a Sincronia e bate pouco antes de fundir |
| **Placa Defletora**\* | Muralha Rubra | Provocar; 4 G; reflexão 3 | Provocar; 9 G; reflexão 5 | Provocar; −20%; 12 G; reflexão 9; imunidade | Pune inimigos de vários golpes e dá mais Guarda; perde o contra-ataque e parte da redução |
| **Pulso de Rede** | Brado de Forja | +3 no próximo Ataque do parceiro | +6 | +12 | Pico no Ouro; fraco antes de fundir e nunca dá Guarda |

### R-B · Rhen Punho de Aura — "o golpe carregado"

| Carta | No lugar de | Bronze | Prata | Ouro | Troca |
|---|---|---|---|---|---|
| **Feixe de Aura** | Golpe de Forja | adiado; 13 | adiado; 18 | adiado; 26 e Estilhaçar | Mais dano, mas só no fim do turno: não para a ação do inimigo neste turno, se perde quando o alvo cai antes, **não usa o Estilhaçar do alvo e não abre a Sincronia do parceiro**. O Estilhaçar do Ouro serve ao próximo turno. Os bônus do parceiro valem (ficam gravados na marca) |
| **Guarda do Mestre** | Muralha Rubra | Provocar; contra-ataque 8 | Provocar; −15%; contra-ataque 12 | Provocar; −25%; contra-ataque 18; imunidade | Responde a cada golpe; não dá Guarda nenhuma |
| **Grito de Aura**\* | Brado de Forja | Chamuscar 1 no inimigo escolhido; +4 no próximo Ataque do parceiro | Chamuscar 2; +5 | Chamuscar 2; +6; 4 G no parceiro | O Chamuscar fica 2 turnos e vale para os dois heróis; menos bônus fixo |

### R-C · Rhen Espadachim do Tempo — "a técnica dupla"

| Carta | No lugar de | Bronze | Prata | Ouro | Troca |
|---|---|---|---|---|---|
| **Corte Paralelo** | Golpe de Forja | 7; S+8 | 11; S+11 | RG; 18; S+13 | Com o parceiro antes, bate mais que o Golpe; sozinho, bem menos. Como a Sincronia entra no teto de bônus fixo (15), não soma bem com o bônus do parceiro |
| **Hora Parada** | Muralha Rubra | −15% em si; 6 G no parceiro | −20% em si; 9 G no parceiro | Provocar; −30%; 10 G em cada herói; imunidade | Protege quem está ao lado; só Provoca no Ouro |
| **Toque do Relógio** | Brado de Forja | 4 de dano; +3 no próximo Ataque do parceiro | 5 de dano; +5 | 7 de dano; +7; 4 G no parceiro | O golpe leve conta como acerto e **abre a Sincronia do parceiro** naquele inimigo; dá menos bônus fixo |

### I-B · Ilsa Invocadora — "o espírito ataca depois"

| Carta | No lugar de | Bronze | Prata | Ouro | Troca |
|---|---|---|---|---|---|
| **Lobo da Geada** | Agulha de Cristal | adiado; 10 | adiado; 14 e Estilhaçar | adiado; 19 e Estilhaçar; 4 G no parceiro | Mais dano, mas no fim do turno: não usa o Estilhaçar do alvo, não abre a Sincronia, e o Estilhaçar que põe serve ao **próximo** turno; perde o Congelar do Ouro |
| **Asas do Espírito** | Véu Espelhado | 6 G no parceiro; reflexão 3 | 9 G no parceiro; reflexão 5 | 12 G no parceiro; reflexão 7 | Reflete desde o Bronze; menos Guarda e nunca em si nem em área |
| **Pacto Frio** | Elo de Ressonância | +5 no próximo Ataque do parceiro; 3 G nele | +8; 4 G nele | +11; 6 G nele | Nunca promove; protege o parceiro enquanto dá bônus |

### I-C · Ilsa Guardiã Celeste — "a proteção"

| Carta | No lugar de | Bronze | Prata | Ouro | Troca |
|---|---|---|---|---|---|
| **Feixe Estelar** | Agulha de Cristal | 7; S+4 | 10; S+5; 3 G em si | 14; S+6; Estilhaçar | Sincronia desde o Bronze e Guarda própria; perde o Congelar |
| **Barreira de Estrelas** | Véu Espelhado | 5 G em cada herói | 7 G em cada herói; anula 1 efeito negativo de cada um | 10 G em cada herói; anula 1 efeito negativo de cada um | Cobre os dois desde o Bronze; menos Guarda por herói e Ouro menor que o do Véu |
| **Juramento** | Elo de Ressonância | +3 no próximo Ataque do parceiro; 3 G nele | Promover 1 carta Bronze do parceiro; 4 G nele | Promover 1 carta do parceiro que não seja Ouro; 6 G nele | Protege enquanto promove; promove só Bronze na Prata e troca o +6 do Ouro por Guarda |

### I-E · Ilsa Alquimista Inventora — "a melhor preparadora"

| Carta | No lugar de | Bronze | Prata | Ouro | Troca |
|---|---|---|---|---|---|
| **Cápsula Explosiva** | Agulha de Cristal | 6; Chamuscar 1 | 9; Chamuscar 1; onda de 3 | 12; Chamuscar 2; onda de 6 | Espalha e queima, o que serve aos dois; menos dano no alvo, sem Sincronia nem Congelar. A onda consome o Estilhaçar dos outros inimigos com pouco dano |
| **Escudo Dobrável** | Véu Espelhado | 10 G no parceiro | 14 G no parceiro | 18 G no parceiro; reflexão 4 | A maior Guarda, só no parceiro; nunca em si nem em área |
| **Ajuste Fino** | Elo de Ressonância | Promover 1 carta Bronze do parceiro | Promover até 2 cartas Bronze do parceiro | Promover até 2 cartas do parceiro que não sejam Ouro; a pilha vai para o Exílio | Promove desde o Bronze e em dobro; nunca dá bônus fixo, e o Ouro custa a pilha (CE-8) |

### Parentes em Voltéria

| Estilo | Parente | Diferença |
|---|---|---|
| Lâmina de Plasma | Canhão de Forja (6 / 12 / RG 32) | quebra a Guarda desde o Bronze; Ouro menor |
| Lobo da Geada | Sentença em Contagem (Controle, adiado 10 / 15 / 22) | é Ataque (recebe bônus do parceiro); Ouro menor, com Guarda |
| Pacto Frio | Fio Condutor (+10 / +12 / +14, só no Rhen) | mira o parceiro; bônus menor, Guarda desde o Bronze |
| Ajuste Fino | Ignição Compartilhada (promove 1) | promove 2 na Prata; Ouro com Exílio |
| Guarda do Mestre | Último Compasso (contra-ataque 6 / 15 / 22) | redução da Prata em diante |

### 7.1 O que o motor faz hoje (respostas da revisão, com o código)

| Pergunta | Resposta |
|---|---|
| O golpe adiado recebe os bônus de Ataque? | **Sim**, se a carta for Ataque: os bônus do atacante (parceiro, próprio, Brasa, Sobrecarga) ficam gravados na marca e o teto de 15 vale na detonação (`DelayedStrikeRules.kt:37-39`, `DamageAndEffectsRules.kt:249-257, 283-291`). O Estilhaçar do alvo **não** é usado e o golpe **não** conta para a Sincronia (`DelayedStrikeRules.kt:12-13, 120`) |
| O limite de Inspiração é por herói? | **Não**, é um booleano da dupla (`CombatModels.kt:381`, `EffectInterpreter.kt:96-97`, `GameEngine.kt:1598`). Daí a G5 e a CE-6 |
| Chamuscar sem dano é possível? | Em Ataque e Controle, sim. Em Inspiração, o compilador recusa (`LegacyCardCompiler.kt:364`). O Grito de Aura precisa da extensão |
| Dano de qualquer carta abre a Sincronia? | Sim, qualquer dano direto, inclusive onda e carta que não é Ataque, se passar ≥ 1 antes da Guarda (`EffectInterpreter.kt:191, 214, 308`, `DamageAndEffectsRules.kt:382`). O golpe adiado não conta |
| A Sincronia entra no teto de bônus fixo? | Sim (`DamageAndEffectsRules.kt:69, 130-131`). Ver CE-7 |

**Extensões do compilador** que as cartas com \* pedem. As operações existem; o compilador de cartas é que recusa a combinação:
- reflexão numa Postura (`LegacyCardCompiler.kt:307`): Placa Defletora;
- Chamuscar numa Inspiração (`:364`): Grito de Aura.

As outras combinações recusadas (Guarda em si, bônus próprio e Guarda em cada herói numa Inspiração; reflexão na proteção da dupla; proteção contra efeito negativo num herói escolhido) foram tiradas das cartas na revisão.

## 8. Revisão de game design (04/11/2026)

Feita por um revisor independente, contra o GDD e o código do motor, com aritmética sobre a fórmula central de dano. Sem simulação. O que mudou:

| Severidade | Achado | Correção |
|---|---|---|
| Alta | O limite de Inspiração é da dupla: o Brado do Rhen bloquearia o Elo da Ilsa | G5 e CE-6 (Inspiração por herói num ruleset novo) |
| Alta | 7 cartas usavam combinações que o compilador recusa | 5 refeitas sem a combinação; 2 marcadas com \* (§7.1) |
| Alta | Corte Paralelo perdia do Golpe de Forja na Prata e no Ouro | Prata 11 com S+11; Ouro RG 18 com S+13 |
| Alta | Lâmina de Plasma Ouro sempre ≥ Golpe Ouro | Ouro RG 27 |
| Alta | A Ilsa base não tinha carta que Aproveita (G2) | Agulha Prata com S+3 |
| Alta | A Agulha Prata com Estilhaçar fazia ciclo com a próxima Agulha da própria Ilsa (11 + 16 + 16 por turno, sem o parceiro) | Estilhaçar só no Ouro, junto com o Congelar |
| Alta | As cartas de hoje dominariam ou seriam dominadas pelas novas | Golpe Bronze 12 (= Impacto); Véu Espelhado mantido; Elo de Ressonância substitui o Elo, sem ficar como alternativa |
| Média | Ajuste Fino, Juramento, Pacto Frio e Escudo Dobrável eram melhores que o Elo/Véu em algum rank, sem custo | números refeitos (§7) |
| Média | Placa Defletora perdia da Muralha; Guarda do Mestre Bronze era muito melhor | Placa com mais Guarda; Guarda do Mestre sem redução no Bronze |
| Média | Hora Parada Provocava e punha a Guarda no parceiro, que não seria atacado | sem Provocar no Bronze e na Prata, com redução em si |
| Média | Toque do Relógio só abre Sincronia se o parceiro tiver carta com Sincronia | agora a Agulha e o Golpe têm; números refeitos |
| Média | Golpes adiados não usam Estilhaçar nem abrem Sincronia | dito na troca; Feixe 13 / 18 / 26 |
| Média | Brado no lugar da Investida: menos dano do Rhen, Brasa rende menos, depende da Iniciativa | medir antes da CE-1 |
| Baixa | A onda da Cápsula consome o Estilhaçar dos outros inimigos | dito na troca |

Sem ciclo degenerado de promoção: só a Ilsa promove. Com a G5, a cadeia Elo → Brado Ouro → Agulha custa 3 ações por +11 e precisa ser medida. Nenhuma carta passa do teto de redução de 60%: Posturas repetidas ficam com o maior valor, sem somar.

## 9. Teo "Estalo" Varga — os 2 pacotes (B)

> **Substituída pela §12 (04/11/2026).** O autor recusou heróis com roupa nova: o herói é sempre o mesmo, e cada carta é uma técnica com inspiração de anime e hype. Esta seção fica como histórico do raciocínio.


A ficha, a passiva, o Supremo e a Rajada vêm de [cartas-mundos](cartas-mundos-0.6.md) §3.2 e não mudam. O Teo é um mensageiro de parkour de Voltéria, com Vida 70, próteses de corrida, faixa vinho e estalos elétricos só nos pés e nos punhos. Este documento muda duas coisas. O kit base ganha uma carta de Suporte (G4). O segundo pacote deixa de ser as alternativas neon e passa a ser o primeiro **estilo** do Teo (CE-9).

| Ficha | Valor |
|---|---|
| Papel | finalizador: bate depois do parceiro e aproveita o que ele abriu |
| Passiva, **Contratempo** | a primeira carta de **Ataque** do Teo no turno que atinge um inimigo já atingido pelo parceiro neste turno recebe +4 fixos no primeiro golpe nesse inimigo (a mesma conta da Sincronia, dentro do teto de 15). O dano do Impulso e da Chuva não gasta a passiva, porque não são Ataque |
| Supremo, **Tempestade de Mil Passos** | remove a Guarda do alvo principal e desfere 8 golpes de 7 (56), com transbordo |
| Iniciativa | abre o herói de menor Vida máxima: Ilsa (60) antes do Teo (70), Teo antes do Rhen (80) |

### Pacote 1 · Kit base do Teo (vem com o personagem)

| Carta | Tipo | Papel | Bronze | Prata | Ouro |
|---|---|---|---|---|---|
| **Rajada de Estalos**\*\* | Ataque | Aproveita | 3 golpes de 4 | 4 golpes de 4 | 5 golpes de 5 |
| **Passo Fantasma** | Defesa (Postura) | — | −30% de dano recebido em si; 3 G em si | −40%; +3 no próprio próximo Ataque | −50%; imunidade a efeito negativo; +5 no próprio próximo Ataque |
| **Impulso de Mensageiro** | Suporte (Inspiração) | Prepara | +5 no próximo Ataque do parceiro | 3 de dano; +7 no próximo Ataque do parceiro | 5 de dano e Estilhaçar no inimigo escolhido; +6 no próximo Ataque do parceiro |

Na Rajada, os golpes que sobram quando o alvo cai saltam para o próximo inimigo vivo (transbordo). **Regra proposta para a OP-2** (a revisão mostrou que, golpe a golpe, o arredondamento para baixo apaga o Chamuscar: 4 × 1,1 = 4):
- somar os golpes que caem no mesmo alvo e aplicar a fórmula de dano **uma vez** sobre a soma;
- os bônus fixos (Contratempo, Brado, Elo) entram uma vez, no primeiro alvo;
- o Chamuscar e o Brasa entram como % sobre a soma de cada alvo;
- o Estilhaçar do alvo vale para toda a soma nele e é consumido no fim da carta.

É a referência 12 / 16 / 25 de cartas-mundos, igual ao Golpe de Forja no total, sem quebrar a Guarda e com transbordo. Com o Contratempo: 16 / 20 / 29, contra o Golpe com Sincronia 16 / 20 / 30.

\*\* A Rajada pede a **OP-2** (golpes múltiplos com transbordo), que não existe no motor. O Teo inteiro também pede a **S-1** (o herói como assento, `HeroId` + `HeroDefinition`), prevista para a 0.8. Os dois ficam no ruleset novo, com os antigos congelados.

O dano do Impulso na Prata e no Ouro conta como acerto, e por isso também abre a Sincronia das cartas do parceiro (Golpe de Forja e Agulha Prata, Corte Paralelo, Feixe Estelar). O Estilhaçar fica só no Ouro, para não repetir o ciclo que a revisão achou na Agulha.

**Como o Teo comba (E5):**

| Dupla | O parceiro prepara | O Teo aproveita | O Teo prepara | Ponte combinada |
|---|---|---|---|---|
| **Rhen + Teo** | o Golpe de Forja abre o alvo para o Contratempo; o Brado põe +7 na Rajada; a Muralha Provoca e tira os golpes do Teo | Rajada com +4 do Contratempo, e o transbordo limpa a sala | o Impulso põe +5 a +7 no Golpe de Forja e abre a Sincronia dele | Forja Relâmpago (cartas-mundos) |
| **Ilsa + Teo** | o Elo promove a Rajada (cada rank traz mais golpes); a Agulha abre o alvo; o Véu protege o Teo | Rajada com Contratempo, sobre o Estilhaçar da Agulha Ouro | o Impulso abre a Sincronia da Agulha Prata | Trilho de Cristal (abaixo) |

Conta do teto (15 de bônus fixo): a Rajada com Contratempo (+4) e Brado Bronze (+7) leva +11; com o Brado Ouro (+11), +15. Somando o bônus próprio do Passo Fantasma Ouro (+5), chega a 20, e o teto corta para 15. O mesmo vale para Elo Bronze (+8) + Contratempo + Passo Ouro = 17 → 15. O teto segura tudo. O pico achado na revisão é o Golpe Ouro do Rhen com o Impulso Ouro (Estilhaçar) e o Brasa em 30%, cerca de 64: custa dois Ouros e fica dentro dos tetos. A Chuva de Lâminas não faz ciclo, porque nenhuma carta tem Sincronia em área.

**Iniciativa:** a regra "menor Vida abre" ainda não está no código (a Ilsa é fixa, `RulesetCatalogue.kt:108`) e entra com a S-1. Como a Iniciativa alterna a cada turno, o Teo não perde o papel de finalizador: quando ele abre, joga Impulso ou Passo na ação 1 e a Rajada na ação 2. O custo é só o turno 1 da dupla com o Rhen, em que a Rajada na ação 1 fica sem Brado nem Contratempo.

**Ponto fraco da dupla Ilsa + Teo:** ninguém Provoca no kit base, e a única Guarda da dupla vem do Véu e do Passo. Por isso o Passo Bronze ganhou 3 G. Medir no playtest se a Ilsa (60) aguenta.

### Pacote 2 · Teo Sombra Veloz (estilo ninja)

**Fantasia:** o mesmo mensageiro, de capuz e lenço, como um ninja de telhado em telhado. A faixa vinho dele vira o lenço; os estalos ciano viram rastros de sombra com faísca. **Assinatura:** o corte que aparece depois e a isca que puxa os golpes.

**Arte: nunca:** bandana com placa de metal na testa; sinais de mão antes do golpe; roupa laranja; espiral; olhos vermelhos com marcas; máscara na metade do rosto com cabelo prateado; clones idênticos em fileira fazendo a mesma pose. Sempre: próteses, faixa vinho e energia só nos pés e nos punhos.

| Carta | No lugar de | Bronze | Prata | Ouro | Troca |
|---|---|---|---|---|---|
| **Corte Silencioso**† | Rajada de Estalos | 4 agora; adiado 8 no mesmo alvo | 6 agora; adiado 10 | 8 agora; adiado 16 e Estilhaçar | Bate duas vezes no mesmo alvo e prepara o próximo turno; sem transbordo, e a parte adiada não usa o Estilhaçar nem abre a Sincronia. Bônus do parceiro e Contratempo valem só na parte imediata |
| **Clone de Fumaça**‡ | Passo Fantasma | Provocar; −20% | Provocar; −30% | Provocar; −40%; imunidade | Atrai os golpes e protege o parceiro; perde a esquiva maior, a Guarda do Bronze e o bônus de Ataque. Com o Rhen, compete com a Muralha: vale o último a Provocar no turno |
| **Chuva de Lâminas**\* | Impulso de Mensageiro | 2 de dano em cada inimigo; +2 no próximo Ataque do parceiro | 3 em cada inimigo; +4 | 4 em cada inimigo; +6 | Abre a Sincronia do parceiro **em todos os inimigos** de uma vez; menos bônus fixo e sem Estilhaçar |

\* Pede extensão do compilador: dano em todos numa Inspiração (`LegacyCardCompiler.kt:362`).

† O compilador já aceita dano imediato e golpe adiado na mesma carta. Mas hoje os bônus do atacante entram **nas duas partes**: no Bronze, com Brado +7, seriam 11 + 15 = 26, contra 19 da Rajada (`LegacyCardCompiler.kt:233-270`, `DamageAndEffectsRules.kt:249-257`). A regra nova, no ruleset novo, é que os bônus do atacante entram só na parte imediata (CE-11). O Atordoar do Ouro de cartas-mundos virou Estilhaçar, porque o golpe adiado hoje só aceita Estilhaçar opcional.

‡ O motor só reconhece Provocar do Rhen (`EnemyRules.kt:532`). O Clone precisa da S-1 e da regra para dois heróis Provocando (CE-12).

### Ponte combinada Ilsa + Teo · Trilho de Cristal (CE-10)

**Fantasia:** a Ilsa congela um trilho de cristal no ar, e o Teo corre por ele e cai sobre o alvo. Mesmo ID nos dois decks, legal só para o par exato (`bridgePair`), como a Alvorada Dupla e a Forja Relâmpago. Vem com o personagem, como a Forja.

| Carta | No lugar de | Bronze | Prata | Ouro | Troca |
|---|---|---|---|---|---|
| **Trilho de Cristal**\*\* (Ponte) | Ponte Flamejante | 6 de dano; S+3; 4 G no parceiro | 2 golpes de 5; S+4; 6 G no parceiro | 3 golpes de 5; S+5; Congelar no alvo principal; 8 G em cada herói | Fecha o ponto fraco da dupla, que é a defesa: dá Guarda em todo rank e congela no Ouro; bate menos que a Ponte Flamejante (9 / 15 / 24) e não Chamusca. Pode ser enviada |

\*\* A Prata e o Ouro usam a OP-2 (golpes múltiplos). Com a regra proposta na §9, os golpes no mesmo alvo somam antes da fórmula, e a Sincronia entra uma vez.

As três Pontes combinadas ficam com identidades diferentes:

| Ponte | Dupla | Identidade |
|---|---|---|
| Alvorada Dupla | Rhen + Ilsa | Sincronia e Estilhaçar: o golpe conjunto |
| Forja Relâmpago | Rhen + Teo | golpes múltiplos e Chamuscar: limpar a sala |
| Trilho de Cristal | Ilsa + Teo | Guarda e Congelar: proteger a dupla mais frágil |

### O que o Teo pede ao motor

| Item | Estado | Onde |
|---|---|---|
| S-1: herói como assento, `partner()` derivado da dupla | não existe; plano da 0.8 | cartas-mundos §4.4 |
| OP-2: golpes múltiplos com transbordo | não existe | cartas-mundos OP-2 |
| G5: Inspiração por herói | não existe (CE-6) | §2 |
| Contratempo: passiva com a conta da Sincronia | a Sincronia existe (`SyncBonusFixed`); falta a passiva como dado | §7.1 |
| Provocar de qualquer herói, com "vale o último a Provocar" | só o Rhen Provoca hoje (`EnemyRules.kt:532`) | CE-12 |
| Golpe adiado sem os bônus do atacante na parte adiada | hoje os bônus entram nas duas partes | CE-11 |
| Chuva de Lâminas | dano em todos numa Inspiração: o compilador recusa | acima |
| Bot jogando o Teo | o bot por utilidade lê as operações, sem ID de carta; falta a política por papel da S-1 | ROADMAP, Etapa 8 |

## 10. Lore: a dupla que viaja pelo tempo (B)

Pedido do autor (04/11/2026): a dupla viaja pelo tempo, conhecendo amigos em cada era, com a dinâmica de um JRPG clássico de viagem no tempo. Essa obra é referência **interna** do autor. Pela regra de PI do projeto (D), nenhum nome, personagem, lugar ou cena dela aparece no jogo. O que se importa é a **dinâmica do gênero**, e a maior parte dela já existe em [eras e economia](eras-e-economia-0.6.md).

### O que já existe e vira a espinha da história

| Dinâmica | Onde já está |
|---|---|
| Uma linha do tempo só, com eras em ordem: Era do Molde (passado), Presente (Solvarra), Voltéria (um futuro) | eras §3 |
| A Lasca do Sino do Alvorecer abre a Fenda; viajar é seguir a memória guardada nela | eras :107 |
| O que se faz no passado muda o futuro (o Sino temperado na Era do Molde enfraquece Kael e dá à Aurora um final próprio) | eras §4, pivôs da Crônica |
| O mundo lembra: a Crônica guarda o que a dupla já fez | eras §4 |
| Finais diferentes e recomeçar com memória ("Reescrever a Crônica") | eras §4 |

### O que este documento acrescenta

1. **Amigos de cada era.** Cada era tem um amigo nativo que entra para o elenco:
   - **Voltéria:** o Teo. Ele aparece de graça na história como o mensageiro que rouba a Lasca e depois deve um favor à dupla (`teo_deve_favor`, cartas-mundos). A compra do personagem é que deixa jogar com ele. A Maia também é de Voltéria.
   - **Era do Molde:** um amigo nativo, a criar. Ele seria o quarto herói jogável.
   - Os amigos mudam o ponto de vista. Rhen e Ilsa vieram do Presente; o Teo conhece o futuro que eles temem.
2. **"A Lasca só leva dois de cada vez."** É a razão, dentro da história, da regra D de que a dupla tem sempre 2 heróis. Quem fica fora segue na história como personagem de cena, sem efeito de regra. É por isso que todo amigo precisa combar com Rhen ou com Ilsa (E5): ele sempre viaja ao lado de um dos dois.
3. **Técnicas em dupla.** Cada par de amigos tem uma Ponte combinada própria, a técnica que só aqueles dois sabem fazer juntos: Alvorada Dupla (Rhen + Ilsa), Forja Relâmpago (Rhen + Teo) e Trilho de Cristal (Ilsa + Teo). Cada amigo novo traz uma Ponte com cada herói base. A técnica nasce na história quando os dois lutam juntos pela primeira vez, mas a carta vem com a compra, sem nada a desbloquear jogando.
4. **Estilos como "Formas guardadas na Lasca".** A Lasca guarda o tempo do Sino e a memória de quem já lutou perto dele. Um estilo é o herói vestindo uma dessas Formas: a mesma pessoa, com outra roupa e outra técnica. Isso explica o crossover sem criar linhas paralelas (eras §3 continua valendo: uma linha só). A Forma não muda Vida, passiva nem Supremo, como a variante "Herói · Mundo".
5. **O problema que atravessa as eras.** Voltéria queima as Lascas do Sino como bateria, e a Aurora é um Eco gigante do "dia perfeito". A causa está no passado (o Sino ainda é um molde) e o sintoma no futuro. A viagem é a investigação dessa causa, e cada amigo carrega uma peça dela.

### Rhen e Ilsa nessa história

Os dois não mudam de identidade. O Rhen é o ferreiro do fogo na lâmina; a Ilsa é a estudiosa do cristal e do gelo, sem cajado. A dinâmica da obra de referência entra pela estrutura (dupla, viagem, amigos, técnicas em dupla, consequências entre eras), não pelos personagens.

**Não importar:**
- a princesa que foge numa feira;
- o pingente que reage ao portal;
- o herói que morre e é trazido de volta;
- um lugar fora do tempo com um velho que guia;
- uma máquina do tempo voadora;
- um parasita que desperta no planeta numa data marcada;
- nomes de eras ou anos da obra.

A Ilsa não vira princesa, e o Rhen não vira um herói calado de cabelo espetado.

### Aberto

| Id | Pendência |
|---|---|
| CE-13 | O amigo nativo da Era do Molde: quem é e com que papel (cura? controle?), para completar a premissa "um amigo por era" |
| CE-15 | Aprovação da arte das 24 cartas de estilo e das 8 folhas, carta a carta, no painel (§11) |
| CE-14 | Se "a Lasca só leva dois" for aceita, a cena de troca de dupla (quem fica e por quê) entra nas cenas preparadas do mestre; texto no [guia de textos](../guia_de_textos_do_jogo.md) |

## 11. Arte das cartas de estilo (Google Flow)

> **Substituída pela §12 (04/11/2026).** O autor recusou heróis com roupa nova: o herói é sempre o mesmo, e cada carta é uma técnica com inspiração de anime e hype. Esta seção fica como histórico do raciocínio.


Painel de aprovação, privado do autor: <https://claude.ai/artifact/ExaiiYBDBAePq3bCcCa4FU>. Ele traz as 24 cartas (Rhen 9, Ilsa 9, Teo 6) e 8 folhas de personagem. Cada item tem a mecânica, o conceito em português, o gesto, o prompt EN pronto para colar, o que anexar no Flow e o nome do arquivo. As decisões (Aprovar, Ajustar, Recusar e nota) ficam gravadas no painel, e o Claude as lê de lá.

- **Ordem:** em cada pacote, primeiro a **folha da Forma** (o herói na roupa do estilo, de frente e de 3/4); depois as 3 cartas, com essa folha anexada. O Teo começa pela folha de modelo dele, porque ainda não tem folha aprovada (cartas-mundos §4.3: "fichas a virar folhas de modelo antes de qualquer carta").
- **Blocos fixos:** `[E-en]`, `[EV-en]`, `[A-en]`, `[Z-en]` e `[F-en]` estão colados por extenso, palavra por palavra. Os blocos das Formas são **novos (B)**: cada um guarda o rosto, o cabelo e a pele do herói e troca só a roupa, mantendo as âncoras (o fogo do Rhen só na lâmina; a trança e o manto petróleo da Ilsa; as próteses e a faixa vinho do Teo). Eles valem a partir da aprovação da folha.
- **Estilo de mundo:** Rhen Neon e os dois pacotes do Teo usam o `[EV-en]` (noite neon de Voltéria); os outros, o `[E-en]` de Solvarra.
- **Arquivos:** cartas em `assets-staging/cartas/art_<id>.jpg`; folhas em `assets-staging/herois/<herói>/forma_<herói>_<estilo>.jpg`.
- **PI:** cada bloco de Forma termina com a lista do "nunca" do estilo (§4). Nenhum prompt cita obra, personagem ou golpe.
- **Não feito:** nenhuma imagem foi gerada; o Claude não abre o Flow. A fidelidade de cada resultado é aprovada pelo autor.

## 12. Técnicas com hype: o set aprovado (04/11/2026)

**Aprovado pelo autor (D):**
- O herói é sempre o mesmo, com a mesma roupa e o mesmo rosto.
- Cada pacote é uma família de poderes, e cada carta é uma técnica de RPG com uma inspiração de anime que se reconhece.
- A coluna "Inspiração" é **referência interna**. No app, na loja e na arte valem só o nome original e uma cena que lembra o gesto, adaptada ao herói: o fogo do Rhen só na lâmina, a Ilsa sem cajado, a energia do Teo só nos pés e nos punhos.
- As regras e os números são do Claude, por decisão do autor, feitos com a skill de card game. Todos são **B**, para medir na simulação.

Esta seção é a fonte única dos números dos contratos `docs/prompts-0.7.0/etapa-1-tecnicas-rhen-ilsa.md` e `docs/prompts-0.8.0/etapa-1-teo.md`.

Convenções: 1 ação, 3 cópias, Bronze / Prata / Ouro pela fusão.
- **G** = Guarda.
- **RG** = remover a Guarda antes do golpe.
- **S+N** = Sincronia: +N se o parceiro já atingiu esse inimigo neste turno, dentro do teto de 15.
- **adiado** = detona no fim do turno (OP-3).
- **N×X** = N golpes de X no mesmo alvo, com transbordo (OP-2).
- **EXT-n** = extensão do compilador, listada no fim da seção.

### Kit base (as 3 ações de nível 1; §3)

| id | Herói | Nome | Tipo | Bronze | Prata | Ouro |
|---|---|---|---|---|---|---|
| `golpe_de_forja` | Rhen | Golpe de Forja | Ataque | 12 | 16; S+4 | RG; 24; S+6 |
| `muralha_rubra` | Rhen | Muralha Rubra | Postura | Provocar; 5 G em si | Provocar; −25%; 6 G em si; contra-ataque 6 | Provocar; −35%; 8 G em si; contra-ataque 12; imunidade |
| `clamor_da_forja` | Rhen | Clamor da Forja (era "Brado de Forja" na §3; renomeado para não confundir com o Brado Rubro) | Inspiração | +7 no próximo Ataque do parceiro | +9; 4 G no parceiro | +11; 6 G no parceiro |
| `agulha_de_cristal` | Ilsa | Agulha de Cristal | Ataque | 8 | 11; S+3 | 15; Congelar; Estilhaçar |
| `veu_espelhado` | Ilsa | Véu Espelhado (já existe) | Guarda | 8 G a um herói | 12 G a um herói; reflexão 4 | 12 G em cada herói; anula 1 efeito negativo de cada um |
| `elo_de_ressonancia` | Ilsa | Elo de Ressonância | Inspiração | +8 no próximo Ataque do parceiro | promover 1 carta do parceiro que não seja Ouro | promover 1 carta do parceiro que não seja Ouro; +6 no próximo Ataque dele |

### Rhen

| Pacote | id | Inspiração (interna) | Nome | Tipo · no lugar de | Bronze | Prata | Ouro | Ext. |
|---|---|---|---|---|---|---|---|---|
| Fúria de Ki | `onda_do_sol_nascente` | Getsuga Tenshō (onda lançada pelo corte) | Onda do Sol Nascente | Ataque · Golpe de Forja | adiado 13 | adiado 18 | adiado 26; Estilhaçar | — |
| Fúria de Ki | `despertar_rubro` | Bankai / a espada que desperta | Despertar Rubro | Inspiração · Clamor da Forja | +4 no parceiro e +3 no próprio próximo Ataque | +5 e +4 | +6 e +5; 4 G no parceiro | EXT-1 |
| Fúria de Ki | `fortaleza_da_terra` | "Força Terra" | Fortaleza da Terra | Postura · Muralha Rubra | Provocar; −10%; 3 G em si | Provocar; −30%; 4 G em si | Provocar; −40%; 6 G em si; imunidade | — |
| Lâmina Lendária | `gatilho_continuo` | Renzokuken | Gatilho Contínuo | Ataque · Golpe de Forja | 2×4; S+6 | 3×4; S+10 | RG; 4×5; S+12 | OP-2 |
| Lâmina Lendária | `cruz_do_amanhecer` | técnica dupla em X | Cruz do Amanhecer | Inspiração · Clamor da Forja | 4 de dano; +3 no parceiro | 5 de dano; +5 | 7 de dano; +7; 4 G no parceiro | — |
| Lâmina Lendária | `guarda_larga` | bloqueio com a espada gigante | Guarda Larga | Postura · Muralha Rubra | Provocar; contra-ataque 8 | Provocar; −15%; contra-ataque 12 | Provocar; −25%; contra-ataque 18; imunidade | — |
| Grande Rota | `corte_do_ogro` | Oni Giri | Corte do Ogro | Ataque · Golpe de Forja | RG; 7 | RG; 13 | RG; 27 | — |
| Grande Rota | `lamina_de_ferro_negro` | Haki do Armamento na lâmina | Lâmina de Ferro Negro | Postura · Muralha Rubra | Provocar; 4 G em si; reflexão 3 | Provocar; 9 G em si; reflexão 5 | Provocar; −20%; 12 G em si; reflexão 9; imunidade | EXT-3 |
| Grande Rota | `vontade_do_rei` | Haki do Rei pela espada | Vontade do Rei | Inspiração · Clamor da Forja | +4 no parceiro; −1 de Carga do inimigo escolhido (chefe ou elite) | +6; −1 de Carga | +5; Atordoar o inimigo escolhido; −1 de Carga | EXT-4 |

### Ilsa

| Pacote | id | Inspiração (interna) | Nome | Tipo · no lugar de | Bronze | Prata | Ouro | Ext. |
|---|---|---|---|---|---|---|---|---|
| Gelo Sagrado | `nevasca_de_diamantes` | Pó de Diamante | Nevasca de Diamantes | Ataque · Agulha de Cristal | 5; onda de 4 | 7; onda de 6; Congelar no alvo principal | 9; onda de 8; Congelar e Estilhaçar no alvo principal | — |
| Gelo Sagrado | `sentenca_da_aurora` | Execução Aurora | Sentença da Aurora | Inspiração · Elo de Ressonância | adiado 8 | adiado 10; Estilhaçar | adiado 15; Estilhaçar | EXT-5 |
| Gelo Sagrado | `relicario_de_cristal` | Esquife de Gelo | Relicário de Cristal | Guarda · Véu Espelhado | 10 G no parceiro | 14 G no parceiro | 18 G no parceiro; reflexão 4 | — |
| Invocações | `dragao_do_crepusculo` | Bahamut | Dragão do Crepúsculo | Ataque · Agulha de Cristal | adiado 10 | adiado 14; Estilhaçar | adiado 20; Estilhaçar | — |
| Invocações | `guardiao_rubi` | Carbuncle (Luz Rubi) | Guardião Rubi | Guarda · Véu Espelhado | 6 G no parceiro; reflexão 3 | 9 G no parceiro; reflexão 5 | 12 G no parceiro; reflexão 7 | — |
| Invocações | `pacto_antigo` | a invocadora que reza | Pacto Antigo | Inspiração · Elo de Ressonância | +5 no parceiro; 3 G nele | +8; 4 G | +11; 6 G | — |
| Alquimia | `transmutacao_de_batalha` | palmas da transmutação | Transmutação de Batalha | Ataque · Agulha de Cristal | 4 em cada inimigo | RG; 6 em cada inimigo | RG; 9 em cada inimigo | — |
| Alquimia | `muralha_alquimica` | muralha transmutada | Muralha Alquímica | Guarda · Véu Espelhado | 5 G em cada herói | 7 G em cada herói; anula 1 efeito negativo de cada um | 12 G em cada herói; anula 1 efeito negativo de cada um | — |
| Alquimia | `troca_equivalente` | troca equivalente | Troca Equivalente | Inspiração · Elo de Ressonância | promover 1 carta Bronze do parceiro | promover até 2 cartas Bronze do parceiro | promover até 2 cartas do parceiro que não sejam Ouro; a pilha vai para o Exílio (o "preço" da troca) | — |

### Teo

Ficha: Vida 70; passiva Contratempo. Supremo, Tempestade de Mil Passos: remove a Guarda do alvo principal e desfere 8 golpes de 7, com transbordo.

| Pacote | id | Inspiração (interna) | Nome | Tipo · no lugar de | Bronze | Prata | Ouro | Ext. |
|---|---|---|---|---|---|---|---|---|
| Velocidade (base) | `mil_estalos` | barragem "Ora ora ora" | Mil Estalos | Ataque · base | 3×4 | 4×4 | 5×5 | OP-2 |
| Velocidade (base) | `passo_fantasma` | imagem residual | Passo Fantasma | Postura · base | −30%; 3 G em si | −40%; +3 no próprio próximo Ataque | −50%; imunidade; +5 no próprio próximo Ataque | — |
| Velocidade (base) | `passo_relampago` | passo relâmpago | Passo Relâmpago | Inspiração · base | +5 no próximo Ataque do parceiro | 3 de dano; +7 | 5 de dano; Estilhaçar; +6 | — |
| Ninja | `revoada_eletrica` | Chidori | Revoada Elétrica | Ataque · Mil Estalos | RG; 8 | RG; 13 | RG; 24 | — |
| Ninja | `clone_de_fumaca` | Kage Bunshin | Clone de Fumaça | Postura · Passo Fantasma | Provocar; −20% | Provocar; −30% | Provocar; −40%; imunidade | PROV |
| Ninja | `chuva_de_laminas` | chuva de kunais | Chuva de Lâminas | Inspiração · Passo Relâmpago | 2 em cada inimigo; +2 no parceiro | 3 em cada; +4 | 4 em cada; +6 | EXT-6 |

Pontes da dupla com o Teo:
- `forja_relampago` (Rhen + Teo), com os números de cartas-mundos §4.2;
- `trilho_de_cristal` (Ilsa + Teo), §9.

### Regras novas

Todas entram no ruleset novo `5.0-J.4`; T.1, T.2, J.1 e J.2 ficam congelados.

| Id | Regra | Por quê |
|---|---|---|
| R1 | **Inspiração: 1 por herói por turno** (CE-6) | o Rhen e o Teo agora têm Suporte |
| R2 | **Elo e Suportes miram "o parceiro"** (G1) | qualquer herói comba com qualquer um |
| R3 | **OP-2, golpes múltiplos.** No alvo, fica o menor número k de golpes (de 1 a N) cujo dano, com os bônus, cobre a Guarda e a Vida dele; os k golpes somam antes da fórmula de dano, para o arredondamento não apagar o Chamuscar. Os N−k restantes vão ao próximo inimigo vivo à direita, voltando à esquerda, e somam lá do mesmo jeito. Os bônus fixos (Sincronia, Contratempo, bônus do parceiro e próprio) entram uma vez, no alvo principal; a % e o Chamuscar valem em cada alvo; remover a Guarda vale só no alvo principal. O Estilhaçar do alvo vale para a soma nele e é consumido no fim da carta. Cada alvo atingido conta como acerto para a Sincronia do parceiro | §9 e revisões |
| R4 | **Provocar vale para qualquer herói; com dois, vale o último a Provocar no turno** (CE-12) | Clone de Fumaça (0.8) |
| R5 | **Golpe adiado com parte imediata:** o bônus do atacante entra só na parte imediata (CE-11) | nenhuma carta do set usa hoje; fica para quando usar |
| R7 | **Bônus fixo só no alvo principal.** Em cartas de onda ou "em cada inimigo", o bônus fixo do atacante (parceiro, próprio, Sincronia) entra só no alvo principal; a onda e os outros alvos levam o dano base, com % e Chamuscar | sem isso, o Clamor Ouro somava +11 em cada inimigo da Transmutação e da Nevasca |
| R6 | **Anúncio da técnica (hype):** toda técnica de pacote mostra o nome em letras grandes por um instante ao resolver (cut-in), como as Assinaturas. Sem som obrigatório, sem bloquear o toque, e curto com movimento reduzido | o hype que o autor pediu |

### Extensões do compilador

| Id | O que passa a aceitar | Carta |
|---|---|---|
| EXT-1 | bônus no próprio próximo Ataque numa Inspiração | Despertar Rubro |
| EXT-3 | reflexão numa Postura | Lâmina de Ferro Negro |
| EXT-4 | Atordoar e reduzir Carga numa Inspiração | Vontade do Rei |
| EXT-5 | golpe adiado numa Inspiração, sem bônus de Ataque, como numa carta de Controle | Sentença da Aurora |
| EXT-6 | dano em todos os inimigos numa Inspiração | Chuva de Lâminas |
| PROV | Provocar fora do Rhen (R4) | Clone de Fumaça |

### Revisão de game design do set (04/11/2026)

Feita antes dos contratos, com as contas pela fórmula central e sem simulação. O que mudou acima:
- **Muralha Alquímica Ouro:** perdia do Véu Ouro em tudo. Passou para 12 G em cada herói.
- **Gatilho Contínuo:** empatava ou perdia do Golpe de Forja na Prata e no Ouro. Passou para S+10 e S+12.
- **Vontade do Rei:** o Atordoar na Prata virava controle de graça. Foi para o Ouro, e a Prata ficou com +6 e Carga.
- **Despertar Rubro:** o total de bônus passava o do Clamor. Agora soma igual, com menos Guarda.
- **Sentença da Aurora:** o Bronze era fraco contra o Elo. Ficou 8 / 10 / 15.
- **Revoada Elétrica:** perdia do Mil Estalos sem Guarda no alvo. Ficou 8 / 13 / 24.
- **Nevasca de Diamantes:** repetia a Nevasca Fina, que tinha números melhores. Agora Congela já na Prata e Estilhaça no Ouro.
- **Fortaleza da Terra:** punha Guarda no parceiro enquanto Provocava, uma decisão falsa. Virou a Postura de muita redução e pouca Guarda, sem a EXT-2. A EXT-2 já existia no compilador.
- **R3:** somar os golpes contradizia o transbordo; vale a regra do menor k.
- **R7:** nova.
- **Brado de Forja:** renomeado para Clamor da Forja.

**Decisões B do Claude** (o autor delegou as regras):
- o deck continua com 3 habilidades livres, e "no lugar de" é a carta de comparação (paridade, dominância, empréstimo e fallback), sem impor uma carta por função;
- o Elo de Inspiração não entra no J.4, porque o Elo de Ressonância o substitui;
- o Brado Rubro compara com o Clamor da Forja;
- a R7 fica valendo;
- o save da 0.8 mantém as chaves `rhen`/`ilsa` como assentos.

### Arte: prompts v4 (05/11/2026)

O primeiro teste do autor no Flow, a Onda do Sol Nascente, saiu "sem conexão". Rhen fiel, mas o fogo ficou preso na lâmina, o alvo cortado na borda e sem a leitura do golpe. Os 24 prompts do painel mudaram:
- **A ação vem primeiro**, aberta por uma frase-título da técnica. Os blocos fixos de estilo, técnica e zonas vêm depois, palavra por palavra, e o fecho repetido saiu.
- **Três tempos em cada ação:** origem no herói → caminho numa linha contínua → impacto num alvo **inteiro dentro do quadro**, a ~70% da largura. Nos suportes, a linha termina na mão de um aliado que entra pela borda (só a mão e o antebraço).
- **Onda do Sol Nascente:** braços à frente, uma esfera de fogo na ponta da lâmina e um feixe reto, mais largo que os ombros, até a explosão no inimigo.
- **Guarda Invertida → Guarda Larga** (nota do autor: a lâmina invertida não serve à espada larga de dois gumes do Rhen). Agora ele bloqueia com o lado chato da espada, como um escudo, e gira para o contra-ataque. A mecânica não muda.

### Rhen só com poderes de espada (05/11/2026, D)

Decisão do autor, depois do segundo teste da Onda no Flow. Quando o prompt pedia "esfera e feixe", o modelo puxava o golpe para as mãos e escondia a espada, quebrando a regra do fogo só na lâmina. **Toda técnica do Rhen nasce da espada.** Quatro mudaram a origem do poder; nomes e mecânicas ficam como estavam:
- **Onda do Sol Nascente:** do feixe pelas mãos para uma lua crescente de fogo lançada pelo corte;
- **Despertar Rubro:** da aura do corpo para a coluna de fogo da espada erguida;
- **Braço de Ferro Negro → Lâmina de Ferro Negro:** só a lâmina endurece;
- **Vontade do Rei:** a pressão sai da ponta da espada apontada.

A Ilsa e o Teo continuam como estão: as mãos e os punhos são a fonte natural do poder deles.

### Para medir na simulação (antes de qualquer venda)

- O kit base do J.4 contra o J.2: turnos por luta nas metas de sempre (comuns 3–5, elite 4–6, Kael 6–8) e derrota da dupla. Em especial, o Brado no lugar da Investida.
- Nenhum rank de técnica dominado, componente a componente, pela carta base que ela substitui (teste de catálogo, como na Etapa 5).
- CE-8: o Exílio da Troca Equivalente Ouro é custo ou ganho.
- A dupla Ilsa + Teo, sem Provocar no kit base.
- A paridade de sidegrade de cada técnica (o harness da Etapa 9), antes de vender.

### Estado após 0.7.0 Etapa 1 (24/11/2026)

Os números B desta §12 para Rhen e Ilsa (6 cartas do kit base e 18 técnicas) foram implementados no ruleset opt-in `5.0-J.4` e medidos em simulação pareada (`1.000` pares por luta, relatório em [etapa-1-medicao.md](../entregas/evidencias-0.7.0/etapa-1-medicao.md) e consolidação em [etapa-1-relatorio.md](../entregas/evidencias-0.7.0/etapa-1-relatorio.md)):

- **Sem "ajuste 0.7 Etapa 1":** no perfil `bot+bot`, todas as 5 lutas de Solvarra ficaram dentro das metas (Vila `3,30`, Rastros `3,39`, Caravana `4,59`, Sentinela Ancestral `5,19`, Kael `6,74`; `0,0%` de derrota; `1.000/1.000` jornadas completas com `14,76` turnos médios vs `13,43` no `5.0-J.2`), `bot(R)+nov(I)` manteve os 5 encontros nas metas e `nov(R)+bot(I)` fechou Kael mais rápido que no J.2 (`8,19` vs `8,24`). O teste de dominância em catálogo passou com nenhum rank dominado pela carta de comparação. Nenhum número B precisou de ajuste.
- **Clamor da Forja no lugar da Investida Rubra:** medido em `5.0-J.4` (`bot+bot`: dano do Rhen cai `-15,6` a `-43,8`, Kael `397,4 → 353,5`; dano da Ilsa sobe `+15,8` a `+37,8`, Kael `167,5 → 205,2`).
- **CE-8 (Exílio da Troca Equivalente Ouro):** medido em `bot+bot` (`757×` Sentinela natural, `920×` Kael natural e `1.000/1.000` forçado Ouro), com `Δ` turnos `0,000 [0,000; 0,000]` e `Δ` derrota `0,0%` nos 4 braços — em Solvarra os combates terminam em 5–7 turnos antes que cópias descartadas retornem após reembaralhamento.
- **Artes integradas (8 de 18 técnicas):** `art_onda_do_sol_nascente.jpg`, `art_despertar_rubro.jpg`, `art_fortaleza_da_terra.jpg`, `art_gatilho_continuo.jpg`, `art_vontade_do_rei.jpg`, `art_nevasca_de_diamantes.jpg`, `art_sentenca_da_aurora.jpg` e `art_relicario_de_cristal.jpg` (`840×1080`, `7:9`). Observação pendente para decisão do autor: `art_despertar_rubro.jpg` mostra Rhen disparando com as mãos nuas e a espada embainhada na cintura, divergindo da decisão de 05/11/2026 ("toda técnica do Rhen nasce da espada"). As outras 10 técnicas e as 5 cartas base novas do J.4 seguem com arte provisória.
- **Ainda pendente de §12:** Teo e dupla Ilsa + Teo (`0.8.0 · Etapa 1`) e a paridade de sidegrade das 18 técnicas antes de qualquer venda.

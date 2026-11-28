# Arte das cartas: técnicas de anime

04/11/2026 · para o autor gerar as ilustrações das cartas no Google Flow · integração no app é do desenvolvedor

Pedido do autor (**D**): "As imagens das cartas precisam remeter a poderes de animes, até os movimentos corporais."

Este documento é a fonte vigente da **pose, do enquadramento e do efeito** das ilustrações de carta. Ele complementa, sem substituir:

- [direcao_de_arte.md](../direcao_de_arte.md) §1, §3 e §5: traço, paleta, personagens e anatomia da carta;
- [guia-assets-google-flow.md](guia-assets-google-flow.md) §1, §2.2–2.3, §4.0, §4.1 e §4.6: princípios, blocos fixos de Rhen e Ilsa, bloco de estilo, specs da carta e formato do prompt;
- [cartas-mundos-0.6.md](cartas-mundos-0.6.md) §4.2–4.3: arquétipos e blocos de Voltéria (`[EV]`, `[RV]`, `[IV]`).

Quando este documento e os anteriores divergirem sobre pose ou enquadramento de carta, vale este. Figurino, rosto, cabelo, paleta e traço continuam vindo do guia e da direção de arte.

Marcas: **D** direção definida · **B** padrão sem validação · **T** hipótese a testar. Nada aqui foi gerado no Flow nem conferido no aparelho.

---

## 1 Princípio

As artes falam a **linguagem visual de técnica de anime de ação (shonen)**. Mudam a pose, a câmera e o efeito. **Não muda o traço**: continua o estilo pintado de Solvarra (guia §4.0), com contorno marrom escuro e sombras em massas.

O que entra em toda carta:

| Elemento | Como aparece |
|---|---|
| **O corpo inteiro conta o golpe** | Base aberta, torção de quadril, braço estendido até o fim. Peso visível: o pé que empurra, o joelho que dobra. |
| **Escorço** | O punho, a palma ou a ponta da lâmina vêm em direção à câmera e ficam grandes em primeiro plano. |
| **Ar deslocado** | Cabelo, trança, avental e manto jogados pelo movimento. A roupa mostra de onde o golpe veio. |
| **Carregamento** | Antes do disparo: anéis de energia, mãos em concha, gesto de selo, poeira subindo, chão rachando. |
| **Linhas de velocidade e rastro** | Pinceladas retas ou em arco atrás do movimento. Imagens residuais tênues em golpes rápidos. |
| **Quadro de impacto** | Clarão em leque no ponto de contato, fundo escurecido e silhueta recortada. Reservado aos golpes mais fortes. |
| **Onda de choque** | Anel que corre pelo chão ou pelo ar a partir do impacto. |
| **Câmera de ação** | Câmera baixa (de baixo para cima), diagonal holandesa (quadro inclinado até cerca de 15°, **B**) ou escorço frontal. |

**Uma ação só por carta.** O instante escolhido é o pico do golpe ou o último quadro do carregamento. Não misturar duas fases.

### 1.1 Assinaturas que não mudam

- **Rhen:** o fogo continua **só na lâmina** (guia §2.2). A "aura" dele é ar deslocado, poeira, tremor de calor e fagulhas que saem da espada. Nunca chamas sobre o corpo. A espada mantém a silhueta física.
- **Ilsa:** fios, órbitas e círculos de luz marfim e dourada (guia §2.3). Os fios podem envolver o corpo dela. Cores frias só no efeito das cartas de gelo e cristal. A trança pode voar com o vento, mas continua trança. Sem cajado: a lança de cristal é energia, não arma de mão.
- **Voltéria:** mesmos limites, com as variantes de [cartas-mundos-0.6.md](cartas-mundos-0.6.md) §3.1 (plasma de forja laranja; linhas de dados douradas; prisma ciano).

As duas assinaturas ganham **escala de técnica de anime**: o arco de brasa atravessa o quadro, o fio de Ilsa vira uma rede que prende, o cristal vira uma lança.

---

## 2 Regra de propriedade intelectual (D)

**Remeter ao gênero, nunca a uma obra.** Vale o princípio 2 do guia.

- Não citar, no prompt nem neste documento, nomes de anime, mangá, personagens, golpes famosos, estúdios, diretores ou artistas.
- Não escrever "no estilo de". Descrever o gesto, o corpo e a luz.
- Não copiar pose icônica de uma obra conhecida. Se a pose lembra demais uma cena famosa, mude o ângulo ou o braço.
- O gerador tende a recusar ou a copiar quando recebe nome de obra. Descrever o movimento evita os dois.
- Anime costuma ter onomatopeias desenhadas. **Proibido**: o fecho "sem texto" vale também para elas.

Se a palavra "anime" puxar a imagem para outro traço (olhos enormes, cor chapada sem contorno marrom), tire a palavra do prompt e mantenha só as descrições de gesto. O bloco `[A]` abaixo foi escrito para funcionar com ou sem ela.

---

## 3 Legibilidade na carta

As specs do guia §4.1 continuam valendo. Muda só a regra de enquadramento.

| Parâmetro | Valor |
|---|---|
| Janela de arte | 7:9, entrega **840 × 1080 px**; gerar em 3:4 retrato |
| Área segura | **x 12–88%** e **y 8–82%** da imagem |
| Leitura na mão | Rosto, gesto e foco do efeito **nos 60% da esquerda** |
| Cantos | Os dois cantos superiores **escuros e vazios**; canto superior esquerdo quieto (ícone de função) |
| Base | 82–100% com pouco detalhe (placa do nome) |
| Ação | Uma só; um foco luminoso |
| Fundo | Simples, 2–3 massas de cor frias |
| **Enquadramento (novo)** | **Plano americano** (dos joelhos para cima) ou **corpo inteiro em escorço**. Substitui "busto/mãos em primeiro plano". |
| **Rosto (novo, B)** | Legível: a cabeça ocupa pelo menos cerca de 10% da altura da imagem. Conferir na mão a 64 px de largura. |
| **Direção do golpe** | O herói fica à esquerda ou no centro-esquerda. O golpe vai para a direita ou em direção à câmera. O rastro pode ocupar a direita. |
| **Arcos verticais** | Golpes que sobem ou descem não entram nos cantos superiores. O arco fecha antes de 10% do topo. |
| Reuso | Mesma imagem nos 3 ranks; Pontes com a mesma imagem nos dois decks |

**Pontes (D vigente):** composição neutra, sem rosto nem figurino de dono (direção de arte §5.4). A linguagem de anime entra pelos antebraços e mãos em escorço, pelo arremesso e pelo rastro. **Alvorada Dupla** é a exceção já proposta em cartas-mundos §4.2: os dois heróis em pose conjunta, ainda **D pendente do autor**.

---

## 4 Vocabulário de gestos de técnica

Doze gestos genéricos. Cada carta usa um. O código (G1–G12) aparece na tabela da §5.

| Código | Gesto | Movimento do corpo |
|---|---|---|
| **G1** | Disparo carregado de duas mãos | Pés bem afastados, joelho da frente dobrado. O tronco torce para trás no carregamento e se projeta no disparo. As duas mãos juntas (em concha ou no punho da arma) estendidas à frente. O recuo empurra os pés para trás e levanta poeira. Cabelo e roupa jogados para trás. |
| **G2** | Golpe ascendente com salto | Sai de um agachamento. As pernas explodem, o corpo sobe em diagonal, joelho da frente erguido, perna de trás estendida. O braço varre de baixo para cima até acima da cabeça. A roupa é puxada para baixo pelo salto. |
| **G3** | Investida em linha reta com rastro | Corpo inclinado quase na horizontal. A perna de trás, toda estendida, empurra o chão. Ombro ou ponta da arma à frente. Rastro reto e imagens residuais atrás. Chão rachando onde o pé saiu. |
| **G4** | Postura defensiva com aura-escudo | Base larga e baixa, joelhos dobrados, peito aberto. Arma cravada ou palma empurrando à frente. Queixo baixo, olhar fixo. Ar deslocado em anel, cabelo erguido pela pressão. |
| **G5** | Selo de mão de conjuração | Passo curto, cotovelos na altura do peito. Dedos entrelaçados ou dois dedos erguidos diante do rosto. Olhar concentrado. Roupa e cabelo sobem de baixo para cima, levados pela energia. |
| **G6** | Prisão geométrica que se fecha | Um braço estendido com a palma aberta; a mão se fecha como quem aperta. O outro braço recuado como contrapeso. As formas geométricas se fecham sobre o alvo seguindo o gesto. |
| **G7** | Arremesso de lança de energia | Passo largo de arremessador. O braço de trás passa acima do ombro e solta. Tronco em torção total. O braço livre aponta o alvo. A lança vem em escorço. |
| **G8** | Golpe de martelo descendente | Arma erguida com as duas mãos acima da cabeça, costas arqueadas, depois a descida com o corpo todo. No ar ou a partir do chão. Cratera, lascas e onda de choque no impacto. |
| **G9** | Giro com lâmina ou leque | O corpo gira em espiral sobre o pé de apoio, braço estendido. A lâmina ou a energia desenha um arco largo. Cabelo, avental ou manto giram junto. Serve a cortes em arco, desvios e contra-ataques. |
| **G10** | Marca e contagem à distância | Corpo ereto e parado. Braço estendido apontando dois dedos ao alvo, o outro junto ao corpo. Só a roupa e o cabelo se mexem. A energia se move; o corpo, não. |
| **G11** | Grito de poder (despertar) | Pés afastados, arma erguida ou punhos fechados. Cabeça para a frente ou para trás num grito, coluna arqueada. Ar empurrado em anel, pedrinhas flutuando, chão rachando. |
| **G12** | Passe ao parceiro (golpe a dois) | Corpo de lado, braço estendido em direção ao parceiro fora do quadro ou a outra mão em cena. O outro braço puxa para trás como quem lança. A energia viaja entre as duas pontas. |

---

## 5 As 29 cartas

Fonte do que cada carta faz: `RulesetCatalogue.kt` (o texto aqui resume; os números valem lá). Estado da arte: `WorldVisualAssets.kt`. **Refazer** = tem arte própria hoje; **nova** = usa arte provisória de outra carta.

### 5.1 Presente · Rhen (7)

| ID | Nome | O que faz | Gesto | Movimento do corpo | Efeito de energia | Câmera | Status |
|---|---|---|---|---|---|---|---|
| `impacto_alvorecer` | Impacto do Alvorecer | Ataque: 12 a 26 num alvo; onda nos outros desde a Prata; Atordoar no Ouro | G8 | Salto curto; cai sobre o joelho da frente e crava a espada no chão com as duas mãos; tronco curvado sobre a lâmina | Meia-cúpula de brasa nascendo do impacto como um sol; onda de choque correndo pelo chão para a direita; lascas de pedra no ar | Baixa, quase no chão; holandesa leve | refazer |
| `corte_solar` | Corte Solar | Ataque: 10 a 26; Chamuscar desde a Prata; remove Guarda no Ouro | G9 | Passo largo à frente, quadril torcido; a espada termina o corte do ombro ao quadril oposto; braço livre jogado para trás | Meia-lua de brasa riscando o quadro em diagonal; fagulhas curtas; linhas de velocidade no arco | 3/4 frontal; holandesa 15° seguindo a diagonal | refazer |
| `postura_leao` | Postura do Leão | Postura: inimigos miram Rhen; 20–35% menos dano; contra-ataque desde a Prata | G4 | Base larga e baixa; espada cravada na diagonal à frente; braço esquerdo aberto para trás, protegendo quem está atrás; boca aberta num rugido | A brasa da lâmina se abre atrás dele em leque, como uma juba; anel de ar no chão; poeira erguida | Baixa e frontal | refazer |
| `investida_rubra` | Investida Rubra | Ataque com Guarda própria; atinge todos no Ouro | G3 | Corpo quase horizontal; perna de trás estendida empurrando; ombro e espada atravessada à frente como aríete | Rastro reto de brasa atrás, duas imagens residuais tênues; chão rachando; lâmina incandescente na frente | Escorço: ombro e lâmina em direção à câmera; altura da cintura | refazer |
| `lamina_ascendente` | Lâmina Ascendente | Ataque com onda em todos; remove Guarda no Ouro | G2 | Sai do agachamento num salto; corpo em diagonal subindo; espada varre de baixo até acima da cabeça | Arco laranja subindo e uma onda menor atrás; fagulhas caindo | De baixo para cima; holandesa leve | refazer |
| `brado_rubro` | Brado Rubro | Guarda: pouco dano e Guarda para Rhen e a dupla | G11 | Pés afastados; espada erguida na vertical; punho esquerdo fechado no peito; grito com a cabeça para a frente | Da lâmina erguida desce uma cúpula translúcida de brasa sobre ele e uma silhueta aliada; anel de choque no chão (sem fogo no corpo) | Baixa e frontal | refazer |
| `bigorna_firme` | Bigorna Firme | Postura: 30–50% menos dano e Guarda; Guarda à dupla desde a Prata | G4 | Afunda numa base larga; espada cravada na vertical; as duas mãos sobre o pomo; queixo baixo, olhar para cima; corpo compacto e imóvel | Chão rachando em estrela; cúpula baixa de calor tremendo em volta; fagulhas batendo nela e se desfazendo | Frontal, baixa, quase simétrica | nova |

### 5.2 Presente · Ilsa (7)

| ID | Nome | O que faz | Gesto | Movimento do corpo | Efeito de energia | Câmera | Status |
|---|---|---|---|---|---|---|---|
| `prisao_cristal` | Prisão de Cristal | Controle: dano; Congelar desde a Prata; Estilhaçar no Ouro | G6 | Passo à frente; braço direito estendido, dedos se fechando como quem aperta; braço esquerdo recuado; trança para trás | Cristais azul-claros convergindo em facetas sobre uma silhueta escura; fios dourados ligando a mão aos cristais | 3/4 frontal, levemente baixa; mão em escorço | refazer |
| `elo_inspiracao` | Elo de Inspiração | Inspiração: bônus ou promoção das cartas de Rhen | G12 | Gira o tronco; as duas mãos trazem dois fios do peito para a frente; manto e trança em movimento circular | Dois fios marfim e dourados se unem num duplo laço que segue para a direita, para fora do quadro | 3/4 na altura do peito; holandesa leve | refazer |
| `veu_espelhado` | Véu Espelhado | Guarda; devolve dano na Prata; Guarda e proteção aos dois no Ouro | G4 | Passo firme à frente; palma empurrando o ar; outro braço protegendo atrás; manto jogado para trás | Plano azul translúcido e facetado abrindo da palma; faíscas onde um golpe bate | Palma em escorço para a câmera; rosto visível atrás do escudo | refazer |
| `lanca_de_cristal` | Lança de Cristal | Ataque: remove Guarda; Estilhaçar no Ouro | G7 | Passo largo de arremesso; braço direito passa acima do ombro e solta; tronco torcido; braço esquerdo aponta o alvo; trança chicoteando | Haste de cristal azul-gelo em escorço atravessando um escudo que se parte; rastro de gelo | Baixa, 3/4; Ilsa à esquerda | refazer |
| `nevasca_fina` | Nevasca Fina | Controle: dano em todos; Congelar o alvo no Ouro | G9 | Gira sobre o pé de apoio; braços abertos em leque, palmas para fora; trança e manto em espiral | Flocos finos e fios de gelo num leque largo para a direita; um só foco de luz nas mãos | 3/4, levemente de cima | refazer |
| `geada_protetora` | Geada Protetora | Guarda: dano e Guarda à dupla | G4 | Desliza de joelho à frente de uma silhueta aliada; uma palma bate no chão; o outro braço abre para proteger | Parede de geada facetada subindo em arco sobre o aliado; lascas de gelo disparando para fora | Baixa, rente ao chão | refazer |
| `runa_da_fissura` | Runa da Fissura | Inspiração: Estilhaçar; dano desde a Prata; +4 no Ataque de Rhen no Ouro | G5 | Passo curto; mão esquerda em selo diante do peito; mão direita risca no ar uma linha quebrada; roupa sobe com a energia | Traço dourado em zigue-zague (forma abstrata, não legível) que vira rachadura brilhante na armadura de uma silhueta | Frontal, leve contra-plongée | nova |

### 5.3 Presente · Pontes (2)

| ID | Nome | O que faz | Gesto | Movimento do corpo | Efeito de energia | Câmera | Status |
|---|---|---|---|---|---|---|---|
| `ponte_flamejante` | Ponte Flamejante | Ponte: dano; Chamuscar no Ouro; pode ir à dupla | G12 | Só antebraços e mãos, sem figurino de dono: a da esquerda arremessa uma esfera de brasa; a da direita, aberta e tensa, recebe | Fio de fogo contínuo entre as duas mãos; rastro com linhas de velocidade | Escorço: mão da esquerda grande em primeiro plano | refazer |
| `ponte_de_geada` | Ponte de Geada | Ponte: dano e Guarda; Congelar no Ouro; pode ir à dupla | G12 | Só mãos e antebraços neutros: a da esquerda bate a palma no chão; a da direita se apoia na ponta do arco | Ponte de cristal de gelo em arco entre as duas mãos; geada se espalhando no chão | Baixa, rente ao chão | nova |

### 5.4 Voltéria · Rhen (6)

| ID | Nome | O que faz | Gesto | Movimento do corpo | Efeito de energia | Câmera | Status |
|---|---|---|---|---|---|---|---|
| `canhao_de_forja` | Canhão de Forja | Ataque: fraco no Bronze; remove Guarda e 32 no Ouro | G1 | Base muito aberta; quadril e ombros torcidos; as duas mãos no punho; espada na horizontal apontada para a câmera como um cano; pés deslizando com o recuo | Anéis de calor ao longo da lâmina; núcleo amarelo crescendo na ponta; feixe reto de brasa vindo para a câmera | Frontal baixa; escorço extremo da ponta | nova |
| `nucleo_giratorio` | Núcleo Giratório | Ataque: remove Guarda desde o Bronze; Chamuscar desde a Prata | G3 | Estocada longa; corpo lançado à frente; perna de trás estendida; braço da espada esticado; outro braço para trás | Esfera de brasa girando na ponta, com anéis de forja; escudo hexagonal ciano rachando; faíscas em espiral | 3/4 lateral baixa; linhas convergindo no contato | nova |
| `queda_da_bigorna` | Queda da Bigorna | Ataque com Chamuscar; onda nos outros desde a Prata | G8 | Cai do alto em diagonal; as duas mãos no punho; espada para baixo como martelo; joelhos dobrados; cabelo e avental jogados para cima | Rastro de brasa só na lâmina; telhado neon rachando em luz no ponto de impacto; onda de choque | De baixo para cima; holandesa 15° | nova |
| `martelo_do_colosso` | Martelo do Colosso | Ataque em todos com Guarda própria; Guarda à dupla no Ouro | G8 | De 3/4 de costas, rosto de perfil sobre o ombro; espada erguida com as duas mãos começando a descer | Martelo de ferreiro colossal e translúcido de brasa acima dele, repetindo o gesto e descendo sobre a avenida | Baixa, atrás de Rhen; Rhen no terço esquerdo | nova |
| `fornalha_azul` | Fornalha Azul | Postura: menos dano e bônus no próximo Ataque de Rhen | G11 | Pés afastados; espada erguida à frente com as duas mãos; cabeça jogada para trás num grito de esforço; coluna arqueada | A chama da lâmina passa de laranja a azul-branca do punho à ponta; ar tremendo de calor; ondas no asfalto molhado (sem fogo no corpo) | Baixa e frontal | nova |
| `ultimo_compasso` | Último Compasso | Postura: inimigos miram Rhen; contra-ataque forte | G9 | Gira no último instante sobre o pé de apoio; corpo em espiral; a lâmina desvia; outro braço aberto; sorriso confiante de lado | Arco largo de faíscas laranja em volta dele; feixe magenta quebrado e devolvido | 3/4; holandesa 15° | nova |

### 5.5 Voltéria · Ilsa (6)

| ID | Nome | O que faz | Gesto | Movimento do corpo | Efeito de energia | Câmera | Status |
|---|---|---|---|---|---|---|---|
| `gaiola_de_prismas` | Gaiola de Prismas | Controle: dano e menos Carga de chefe ou elite; Atordoar desde a Prata | G6 | Braço direito estendido; a mão aberta gira e fecha em punho; outro braço puxado para trás; corpo em 3/4; olhar atento | Cubo de prismas ciano fechando as arestas sobre uma silhueta de drone; fios dourados nas arestas | 3/4 frontal; mão em escorço | nova |
| `sentenca_em_contagem` | Sentença em Contagem | Controle: marca; dano no fim do turno; Estilhaçar desde a Prata | G10 | Ereta e imóvel; braço estendido apontando dois dedos ao alvo distante; outro braço junto ao corpo; só manto e trança se mexem | Anel de fios dourados em volta do alvo com marcas abstratas que se apagam uma a uma (sem número) | 3/4 baixa; braço em escorço | nova |
| `fio_condutor` | Fio Condutor | Inspiração: +10 a +14 no próximo Ataque de Rhen; Guarda a ele desde a Prata | G12 | Passo largo para a direita; braço estendido com a palma aberta; outro braço puxado para trás como quem lança; tronco torcido | Um fio dourado grosso saindo da palma para fora do quadro à direita, faíscas viajando nele | Lateral baixa | nova |
| `ignicao_compartilhada` | Ignição Compartilhada | Inspiração: promove uma carta de Rhen; +4 no Ouro | G5 | Dedos entrelaçados diante do peito, as mãos girando como quem destrava uma chave; cotovelos abertos; manto subindo; sorriso discreto | Círculo dourado abrindo em engrenagens de luz atrás das mãos; um raio partindo para a direita | Frontal, plano americano | nova |
| `colmeia_de_luz` | Colmeia de Luz | Guarda: 5 a 14 de Guarda a cada herói | G4 | Pés firmes; braços erguidos e abertos acima da cabeça, palmas para cima, como quem sustenta um teto; queixo erguido | Cúpula de hexágonos ciano e dourados se fechando sobre ela e uma silhueta aliada | Baixa, contra-plongée; cúpula dentro da área segura | nova |
| `espelho_reverso` | Espelho Reverso | Guarda: pouca Guarda; devolve dano por golpe direto | G9 | Pivota sobre o pé da frente; palma varre em diagonal; quadril torcido; trança em arco | Espelho facetado ciano em ângulo devolvendo um feixe magenta; faíscas no ponto de reflexão | Holandesa; rosto visível atrás do espelho | nova |

### 5.6 Voltéria · Golpe combinado (1)

| ID | Nome | O que faz | Gesto | Movimento do corpo | Efeito de energia | Câmera | Status |
|---|---|---|---|---|---|---|---|
| `alvorada_dupla` | Alvorada Dupla | Ponte da dupla: dano com Sincronia; Estilhaçar no Ouro | G12 | Pose final a dois: Rhen termina um corte ascendente; Ilsa, de costas para ele, segura com as duas mãos estendidas um anel de fios que a lâmina atravessa | Um só clarão em X no centro-esquerda; fagulhas e fios se espalhando | Baixa e frontal | nova (D pendente: pose conjunta) |

---

## 6 Prompts para o Google Flow

### 6.1 Blocos curtos

Seguem a convenção do guia §4.6 e de cartas-mundos §4.3: o bloco fixo é colado **palavra por palavra** no lugar da sigla. Não reescreva os blocos.

| Sigla | O que colar |
|---|---|
| `[E]` / `[E-en]` | Bloco de estilo do guia §4.0 (PT / EN) |
| `[EV]` / `[EV-en]` | Estilo Voltéria (cartas-mundos §4.3): o `[E]` com a frase da paleta trocada. EN: "Palette: futuristic megacity at night: indigo #1B1F3B, cyan #3FD6E0 and magenta #D9479A neon in signs that are only abstract light shapes, chrome #9AA6B2, wet asphalt; ember orange #F28A38 and gold #FFD879 are the only warm lights." |
| `[R]` / `[R-en]` | Bloco do Rhen, guia §2.2 |
| `[I]` / `[I-en]` | Bloco da Ilsa, guia §2.3 |
| `[RV]` / `[RV-en]` | `[R]` + "óculos de solda levantados na testa, faixa refletiva laranja no avental, luvas de soldador, fita de borracha no cabo da espada". EN: `[R-en]` + "welding goggles pushed up on the forehead, orange reflective stripe on the apron, welder gloves, rubber tape on the sword grip". |
| `[IV]` / `[IV-en]` | `[I]` + "losango dourado bordado em fibra óptica, anéis finos de projeção nos dedos". EN: `[I-en]` + "gold diamond motif embroidered in glowing optical fiber, thin projection rings on the fingers". |
| `[A]` / `[A-en]` | Bloco de técnica (abaixo, novo) |
| `[Z]` / `[Z-en]` | Zonas da carta (abaixo, novo) |
| `[F]` / `[F-en]` | Fecho do guia §4.6 |

**`[A]` PT:**
> Linguagem de técnica de anime de ação: o corpo inteiro conta o golpe, com base aberta, torção de quadril e braço estendido até o fim; escorço forte da mão ou da lâmina em direção à câmera; cabelo e roupa jogados pelo deslocamento de ar; linhas de velocidade e rastro do movimento pintados como pinceladas; onda de choque no ponto de impacto. Mesmo traço, contorno marrom escuro e sombras em massas do bloco de estilo. Sem onomatopeias, sem letras de efeito sonoro.

**`[A-en]`:**
> Action-anime technique language: the whole body sells the move, wide stance, hip twist and fully extended arm; strong foreshortening of the hand or blade toward the camera; hair and clothes whipped by the air displacement; speed lines and motion trail painted as brush strokes; shockwave at the point of impact. Same line work, dark brown outlines and simple shadow shapes as the style block. No onomatopoeia, no sound-effect lettering.

**`[Z]` PT:**
> Assunto dentro de 12–88% da largura e 8–82% da altura; rosto, gesto e foco luminoso nos 60% da esquerda; os dois cantos superiores e o canto superior esquerdo escuros e vazios; os 18% de baixo com pouco detalhe; cabeça com pelo menos 10% da altura da imagem.

**`[Z-en]`:**
> Subject inside 12–88% of the width and 8–82% of the height; face, gesture and luminous focus in the left 60%; both top corners and the top-left corner dark and empty; lower 18% low in detail; head at least 10% of the image height.

**`[F]`** "Sem texto, sem letras, sem números, sem logotipo, sem marca d'água, sem moldura, sem interface." · **`[F-en]`** "No text, no letters, no numbers, no logos, no watermark, no frame, no UI."

**Referências a anexar no Flow:** `@rhen_ref_frente @rhen_ref_3q` (Rhen) e `@ilsa_ref_frente @ilsa_ref_3q` (Ilsa), as vistas aprovadas das folhas (guia §3). Pontes não levam referência de herói.

**Idioma:** o guia usa EN como padrão. As duas versões dizem o mesmo; cole uma só.

### 6.2 Presente · Rhen

**`impacto_alvorecer` · Impacto do Alvorecer**
- **PT:** [E] [A] Ilustração de carta, retrato 3:4. Personagem: [R]. Ação: Rhen acabou de cair de um salto curto sobre o joelho da frente e crava a espada no chão com as duas mãos, tronco curvado sobre a lâmina, avental e cabelo erguidos pelo ar que sobe; do ponto de impacto nasce uma meia-cúpula de brasa como um sol, e uma onda de choque corre pelo chão para a direita levantando lascas de pedra. Enquadramento: corpo inteiro, câmera baixa quase no chão, holandesa leve; [Z]. Fundo: céu frio de alvorada e colinas em névoa, duas ou três massas frias. Paleta: brasa laranja e dourado no impacto, névoa azul-acinzentada no fundo. Referência: fiel às imagens anexadas, rosto, cabelo, avental e ombreiras. [F]
- **EN:** [E-en] [A-en] Card illustration, 3:4 portrait. Character: [R-en]. Action: Rhen has just landed from a short jump onto his front knee and drives the sword into the ground with both hands, torso bent over the blade, apron and hair lifted by rising air; a half-dome of embers rises from the impact like a sunrise, and a shockwave runs along the ground to the right, throwing stone chips. Framing: full body, low camera almost at ground level, slight Dutch angle; [Z-en]. Background: cold dawn sky and misty hills, two or three cool color masses. Palette: ember orange and gold at the impact, blue-grey mist behind. Reference: faithful to the attached images, face, hair, apron and pauldrons. [F-en]

**`corte_solar` · Corte Solar**
- **PT:** [E] [A] Ilustração de carta, retrato 3:4. Personagem: [R]. Ação: Rhen dá um passo largo à frente com o quadril torcido e termina um corte diagonal do ombro direito ao quadril esquerdo, braço da espada estendido, braço livre jogado para trás; uma meia-lua de brasa laranja com núcleo amarelo risca o quadro em diagonal, com fagulhas curtas e linhas de velocidade seguindo o arco. Enquadramento: plano americano, 3/4 frontal, holandesa de 15° acompanhando a diagonal; [Z]. Fundo: céu frio simples, duas ou três massas. Paleta: brasa laranja no arco, azul-acinzentado no fundo. Referência: fiel às imagens anexadas. [F]
- **EN:** [E-en] [A-en] Card illustration, 3:4 portrait. Character: [R-en]. Action: Rhen takes a long step forward, hips twisted, finishing a diagonal slash from right shoulder to left hip, sword arm extended, free arm thrown back; a crescent of orange embers with a yellow core cuts across the frame diagonally, short sparks and speed lines following the arc. Framing: knees-up shot, three-quarter front view, 15° Dutch angle following the diagonal; [Z-en]. Background: simple cold sky, two or three color masses. Palette: ember orange in the arc, blue-grey behind. Reference: faithful to the attached images. [F-en]

**`postura_leao` · Postura do Leão**
- **PT:** [E] [A] Ilustração de carta, retrato 3:4. Personagem: [R]. Ação: Rhen em base larga e baixa, joelhos dobrados, espada cravada na diagonal à frente com a mão direita, braço esquerdo aberto para trás protegendo quem está atrás dele, peito aberto, boca aberta num rugido, olhar direto para a câmera; a brasa da lâmina se abre atrás dele em leque, como uma juba, e um anel de ar empurrado levanta poeira do chão. Enquadramento: corpo inteiro, câmera baixa e frontal; [Z]. Fundo: ruína de pedra em névoa fria, duas ou três massas. Paleta: brasa e dourado no leque, cinza-azulado no fundo. Referência: fiel às imagens anexadas. [F]
- **EN:** [E-en] [A-en] Card illustration, 3:4 portrait. Character: [R-en]. Action: Rhen in a wide low stance, knees bent, sword planted diagonally in front with his right hand, left arm opened back to shield whoever stands behind him, chest open, mouth open in a roar, eyes straight at the camera; the blade's embers fan out behind him like a mane, and a ring of pushed air lifts dust from the ground. Framing: full body, low frontal camera; [Z-en]. Background: stone ruin in cold mist, two or three color masses. Palette: ember and gold in the fan, bluish grey behind. Reference: faithful to the attached images. [F-en]

**`investida_rubra` · Investida Rubra**
- **PT:** [E] [A] Ilustração de carta, retrato 3:4. Personagem: [R]. Ação: Rhen investe em linha reta em direção à câmera, corpo inclinado quase na horizontal, perna de trás toda estendida empurrando o chão, ombro e espada atravessada à frente como um aríete; atrás dele, um rastro reto de brasa e duas imagens residuais tênues; o chão racha onde o pé saiu. Enquadramento: corpo inteiro em escorço, ombro e lâmina grandes em primeiro plano, câmera na altura da cintura; [Z]. Fundo: estrada de terra e céu frio, duas ou três massas. Paleta: brasa laranja na lâmina e no rastro, névoa no fundo. Referência: fiel às imagens anexadas. [F]
- **EN:** [E-en] [A-en] Card illustration, 3:4 portrait. Character: [R-en]. Action: Rhen charges in a straight line toward the camera, body leaning almost horizontal, back leg fully extended pushing off, shoulder and sword held across in front like a ram; behind him a straight ember trail and two faint afterimages; the ground cracks where his foot left. Framing: foreshortened full body, shoulder and blade large in the foreground, camera at waist height; [Z-en]. Background: dirt road and cold sky, two or three color masses. Palette: ember orange on the blade and trail, mist behind. Reference: faithful to the attached images. [F-en]

**`lamina_ascendente` · Lâmina Ascendente**
- **PT:** [E] [A] Ilustração de carta, retrato 3:4. Personagem: [R]. Ação: Rhen sai de um agachamento num salto, corpo subindo em diagonal, joelho da frente erguido, perna de trás estendida, espada varrendo de baixo para cima até acima da cabeça, avental puxado para baixo pelo salto; um arco laranja sobe com a lâmina e uma onda menor segue atrás, fagulhas caindo. O arco fecha antes do topo. Enquadramento: corpo inteiro, câmera de baixo para cima, holandesa leve; [Z]. Fundo: céu frio e rochas em névoa, duas ou três massas. Paleta: brasa laranja e dourado no arco. Referência: fiel às imagens anexadas. [F]
- **EN:** [E-en] [A-en] Card illustration, 3:4 portrait. Character: [R-en]. Action: Rhen springs out of a crouch into a jump, body rising diagonally, front knee raised, back leg extended, sword sweeping from low to above his head, apron pulled down by the jump; an orange arc rises with the blade and a smaller wave follows behind, sparks falling. The arc ends before the top edge. Framing: full body, low upward camera, slight Dutch angle; [Z-en]. Background: cold sky and misty rocks, two or three color masses. Palette: ember orange and gold in the arc. Reference: faithful to the attached images. [F-en]

**`brado_rubro` · Brado Rubro**
- **PT:** [E] [A] Ilustração de carta, retrato 3:4. Personagem: [R]. Ação: Rhen com os pés afastados ergue a espada na vertical com o braço direito, punho esquerdo fechado junto ao peito, e grita com a cabeça para a frente; da lâmina erguida desce uma cúpula translúcida de brasa avermelhada sobre ele e sobre uma silhueta aliada ao fundo à direita; um anel de choque corre pelo chão e pedrinhas flutuam. Sem fogo no corpo. Enquadramento: plano americano, câmera baixa e frontal; [Z]. Fundo: campo aberto em névoa fria, duas ou três massas. Paleta: brasa avermelhada na cúpula, azul-acinzentado no fundo. Referência: fiel às imagens anexadas. [F]
- **EN:** [E-en] [A-en] Card illustration, 3:4 portrait. Character: [R-en]. Action: Rhen, feet apart, raises the sword vertically with his right arm, left fist clenched at his chest, and shouts with his head thrust forward; from the raised blade a translucent dome of reddish embers comes down over him and over an ally silhouette in the background on the right; a shock ring runs across the ground and small stones float. No fire on his body. Framing: knees-up shot, low frontal camera; [Z-en]. Background: open field in cold mist, two or three color masses. Palette: reddish embers in the dome, blue-grey behind. Reference: faithful to the attached images. [F-en]

**`bigorna_firme` · Bigorna Firme**
- **PT:** [E] [A] Ilustração de carta, retrato 3:4. Personagem: [R]. Ação: Rhen afunda numa base larga e imóvel, joelhos dobrados, espada cravada na vertical à frente, as duas mãos sobrepostas no pomo, queixo baixo e olhar para cima; o chão racha em estrela sob os pés; uma cúpula baixa de calor tremendo o envolve e fagulhas cinzentas de golpes inimigos se desfazem ao tocar nela. Enquadramento: corpo inteiro, câmera frontal e baixa, quase simétrica; [Z]. Fundo: pedra escura e névoa fria, duas ou três massas. Paleta: brasa laranja só na lâmina, cinza-azulado em volta. Referência: fiel às imagens anexadas. [F]
- **EN:** [E-en] [A-en] Card illustration, 3:4 portrait. Character: [R-en]. Action: Rhen sinks into a wide immovable stance, knees bent, sword planted vertically in front, both hands stacked on the pommel, chin low and eyes looking up; the ground cracks in a star under his feet; a low dome of shimmering heat surrounds him and grey sparks from enemy blows break apart on contact. Framing: full body, low frontal camera, almost symmetrical; [Z-en]. Background: dark stone and cold mist, two or three color masses. Palette: ember orange on the blade only, bluish grey around. Reference: faithful to the attached images. [F-en]

### 6.3 Presente · Ilsa

**`prisao_cristal` · Prisão de Cristal**
- **PT:** [E] [A] Ilustração de carta, retrato 3:4. Personagem: [I]. Ação: Ilsa dá um passo à frente com o braço direito estendido e a palma aberta para o alvo, dedos se fechando como quem aperta, braço esquerdo recuado junto ao quadril, trança jogada para trás; cristais azul-claros convergem em facetas sobre uma silhueta escura genérica à direita, e fios dourados ligam a mão dela aos cristais. Enquadramento: plano americano, 3/4 frontal, câmera levemente baixa, mão em escorço; [Z]. Fundo: ruína fria em névoa, duas ou três massas. Paleta: azul-cristal só no efeito, fios dourados, roupa petróleo e marfim. Referência: fiel às imagens anexadas, rosto, trança e losango. [F]
- **EN:** [E-en] [A-en] Card illustration, 3:4 portrait. Character: [I-en]. Action: Ilsa steps forward, right arm extended with the palm open toward the target, fingers closing as if squeezing, left arm pulled back at her hip, braid thrown back; pale blue crystals converge in facets over a generic dark silhouette on the right, and gold threads link her hand to the crystals. Framing: knees-up shot, three-quarter front view, slightly low camera, hand foreshortened; [Z-en]. Background: cold ruin in mist, two or three color masses. Palette: crystal blue in the effect only, gold threads, petrol and ivory clothing. Reference: faithful to the attached images, face, braid and diamond motif. [F-en]

**`elo_inspiracao` · Elo de Inspiração**
- **PT:** [E] [A] Ilustração de carta, retrato 3:4. Personagem: [I]. Ação: Ilsa gira o tronco e traz com as duas mãos abertas dois fios de luz da altura do peito para a frente, manto e trança em movimento circular; os fios marfim e dourados se encontram num duplo laço que segue para a direita, para fora do quadro, em direção a um parceiro que não aparece. Enquadramento: plano americano, 3/4 na altura do peito, holandesa leve; [Z]. Fundo: interior quente de taverna desfocado em duas massas escuras. Paleta: marfim e dourado nos fios. Referência: fiel às imagens anexadas. [F]
- **EN:** [E-en] [A-en] Card illustration, 3:4 portrait. Character: [I-en]. Action: Ilsa twists her torso and, with both open hands, draws two threads of light from chest height forward, coat and braid moving in a circle; the ivory-gold threads meet in a double loop that travels to the right and out of frame, toward an unseen partner. Framing: knees-up shot, three-quarter view at chest height, slight Dutch angle; [Z-en]. Background: warm tavern interior blurred into two dark masses. Palette: ivory and gold in the threads. Reference: faithful to the attached images. [F-en]

**`veu_espelhado` · Véu Espelhado**
- **PT:** [E] [A] Ilustração de carta, retrato 3:4. Personagem: [I]. Ação: Ilsa dá um passo firme à frente e empurra o ar com a palma aberta, o outro braço protegendo atrás, manto jogado para trás pelo empurrão; da palma se abre um plano azul translúcido e facetado, de contorno luminoso, e faíscas saltam onde um golpe bate nele. O rosto dela aparece através do escudo. Enquadramento: plano americano, palma em escorço em direção à câmera; [Z]. Fundo: céu noturno frio, duas ou três massas. Paleta: azul translúcido só no escudo, dourado no contorno. Referência: fiel às imagens anexadas. [F]
- **EN:** [E-en] [A-en] Card illustration, 3:4 portrait. Character: [I-en]. Action: Ilsa plants a firm step forward and pushes the air with her open palm, other arm guarding behind, coat thrown back by the push; a translucent faceted blue plane with a glowing outline opens from her palm, and sparks fly where a blow hits it. Her face shows through the shield. Framing: knees-up shot, palm foreshortened toward the camera; [Z-en]. Background: cold night sky, two or three color masses. Palette: translucent blue in the shield only, gold outline. Reference: faithful to the attached images. [F-en]

**`lanca_de_cristal` · Lança de Cristal**
- **PT:** [E] [A] Ilustração de carta, retrato 3:4. Personagem: [I]. Ação: Ilsa, à esquerda, em passo largo de arremesso, solta uma lança de energia com o braço direito acima do ombro, tronco torcido, braço esquerdo apontando o alvo, trança chicoteando; a haste de cristal azul-gelo vem em escorço e atravessa um escudo genérico que se parte em cacos, deixando rastro de gelo e linhas de velocidade. Não é cajado: é energia. Enquadramento: corpo inteiro, câmera baixa em 3/4; [Z]. Fundo: céu frio e pedra, duas ou três massas. Paleta: azul-gelo só na lança, roupa petróleo e marfim. Referência: fiel às imagens anexadas. [F]
- **EN:** [E-en] [A-en] Card illustration, 3:4 portrait. Character: [I-en]. Action: Ilsa, on the left, in a long throwing stride, releases an energy lance with her right arm over the shoulder, torso twisted, left arm pointing at the target, braid whipping; the ice-blue crystal shaft comes foreshortened and pierces a generic shield that breaks into shards, leaving an ice trail and speed lines. Not a staff: pure energy. Framing: full body, low three-quarter camera; [Z-en]. Background: cold sky and stone, two or three color masses. Palette: ice blue on the lance only, petrol and ivory clothing. Reference: faithful to the attached images. [F-en]

**`nevasca_fina` · Nevasca Fina**
- **PT:** [E] [A] Ilustração de carta, retrato 3:4. Personagem: [I]. Ação: Ilsa gira sobre o pé de apoio com os braços abertos em leque e as palmas para fora, trança e manto girando em espiral; flocos finos e fios de gelo se espalham num leque largo para a direita, com um só foco de luz nas mãos. Enquadramento: corpo inteiro, 3/4, câmera levemente de cima; [Z]. Fundo: campo coberto de neve e céu cinza, duas ou três massas. Paleta: branco e azul-gelo no efeito, dourado nas mãos. Referência: fiel às imagens anexadas. [F]
- **EN:** [E-en] [A-en] Card illustration, 3:4 portrait. Character: [I-en]. Action: Ilsa spins on her pivot foot, arms spread like a fan, palms out, braid and coat swirling in a spiral; fine snowflakes and ice threads scatter in a wide fan to the right, with a single light focus at her hands. Framing: full body, three-quarter view, camera slightly above; [Z-en]. Background: snowy field and grey sky, two or three color masses. Palette: white and ice blue in the effect, gold at the hands. Reference: faithful to the attached images. [F-en]

**`geada_protetora` · Geada Protetora**
- **PT:** [E] [A] Ilustração de carta, retrato 3:4. Personagem: [I]. Ação: Ilsa desliza de joelho à frente de uma silhueta aliada à direita, uma palma batendo no chão, o outro braço aberto para protegê-la, manto se abrindo no deslizamento; do chão sobe uma parede de geada facetada em arco sobre o aliado, e lascas de gelo disparam para fora, contra o inimigo. Enquadramento: corpo inteiro, câmera baixa rente ao chão; [Z]. Fundo: chão de pedra gelado e névoa, duas ou três massas. Paleta: azul-claro translúcido na geada, roupa petróleo e marfim. Referência: fiel às imagens anexadas. [F]
- **EN:** [E-en] [A-en] Card illustration, 3:4 portrait. Character: [I-en]. Action: Ilsa slides on one knee in front of an ally silhouette on the right, one palm slamming the ground, the other arm spread to shield the ally, coat flaring from the slide; a faceted frost wall rises from the ground in an arc over the ally, and ice shards shoot outward at the enemy. Framing: full body, low camera close to the ground; [Z-en]. Background: frozen stone floor and mist, two or three color masses. Palette: translucent pale blue in the frost, petrol and ivory clothing. Reference: faithful to the attached images. [F-en]

**`runa_da_fissura` · Runa da Fissura**
- **PT:** [E] [A] Ilustração de carta, retrato 3:4. Personagem: [I]. Ação: Ilsa em passo curto, a mão esquerda num selo diante do peito com dois dedos erguidos, a mão direita estendida riscando no ar uma linha quebrada; manto e trança sobem de baixo para cima com a energia; o traço dourado em zigue-zague, forma abstrata sem letra nem símbolo legível, vira uma rachadura brilhante na armadura de uma silhueta escura à direita. Enquadramento: plano americano, frontal, leve contra-plongée, rosto em destaque; [Z]. Fundo: pedra antiga em névoa fria, duas ou três massas. Paleta: dourado no traço e na rachadura. Referência: fiel às imagens anexadas. [F]
- **EN:** [E-en] [A-en] Card illustration, 3:4 portrait. Character: [I-en]. Action: Ilsa in a short step, left hand in a seal before her chest with two fingers raised, right hand extended drawing a broken line in the air; coat and braid lift upward with the energy; the gold zigzag stroke, an abstract shape with no letter or readable symbol, becomes a glowing crack in the armor of a dark silhouette on the right. Framing: knees-up shot, frontal, slight low angle, face prominent; [Z-en]. Background: ancient stone in cold mist, two or three color masses. Palette: gold in the stroke and the crack. Reference: faithful to the attached images. [F-en]

### 6.4 Presente · Pontes

Sem personagem nomeado e sem referência de herói. Antebraços e mãos sem figurino de dono.

**`ponte_flamejante` · Ponte Flamejante**
- **PT:** [E] [A] Ilustração de carta, retrato 3:4. Personagem: nenhum rosto; só dois antebraços e mãos neutros, com mangas simples de tecido escuro. Ação: a mão da esquerda, grande em primeiro plano, arremessa uma esfera de brasa num arco veloz; a mão da direita, aberta e de dedos tensos, se prepara para receber; um fio de fogo contínuo liga as duas, com rastro e linhas de velocidade. Enquadramento: escorço forte da mão da esquerda; [Z]. Fundo: escuro e frio, duas massas. Paleta: brasa laranja e dourado no fio. [F]
- **EN:** [E-en] [A-en] Card illustration, 3:4 portrait. Character: no face; only two neutral forearms and hands with plain dark cloth sleeves. Action: the left hand, large in the foreground, hurls an ember sphere in a fast arc; the right hand, open with tense fingers, readies to catch it; a continuous thread of fire links the two, with a trail and speed lines. Framing: strong foreshortening of the left hand; [Z-en]. Background: dark and cold, two color masses. Palette: ember orange and gold in the thread. [F-en]

**`ponte_de_geada` · Ponte de Geada**
- **PT:** [E] [A] Ilustração de carta, retrato 3:4. Personagem: nenhum rosto; só duas mãos e antebraços neutros, com mangas simples de tecido escuro. Ação: a mão da esquerda bate a palma no chão e dela corre uma ponte de cristal de gelo em arco até a mão da direita, que se apoia na ponta do arco; geada se espalha pelo chão a partir da palma. Enquadramento: câmera baixa rente ao chão, mão da esquerda em escorço; [Z]. Fundo: chão de pedra e névoa fria, duas massas. Paleta: azul-gelo translúcido e brilho dourado no ponto de contato. [F]
- **EN:** [E-en] [A-en] Card illustration, 3:4 portrait. Character: no face; only two neutral hands and forearms with plain dark cloth sleeves. Action: the left hand slams its palm on the ground and an arched bridge of ice crystal runs from it to the right hand, which rests on the end of the arc; frost spreads across the ground from the palm. Framing: low camera close to the ground, left hand foreshortened; [Z-en]. Background: stone floor and cold mist, two color masses. Palette: translucent ice blue with a gold glow at the contact point. [F-en]

### 6.5 Voltéria · Rhen

**`canhao_de_forja` · Canhão de Forja**
- **PT:** [EV] [A] Ilustração de carta, retrato 3:4. Personagem: [RV]. Ação: Rhen em base muito aberta, joelho da frente dobrado, quadril e ombros torcidos, segura o punho com as duas mãos e aponta a espada na horizontal para a câmera como um cano; os pés deslizam para trás com o recuo; anéis de calor correm pela lâmina, um núcleo amarelo cresce na ponta e um feixe reto de brasa laranja sai em direção à câmera, um pouco para a direita; cabelo e avental jogados para trás. Enquadramento: corpo inteiro, câmera frontal e baixa, escorço extremo da ponta da lâmina; [Z]. Fundo: viaduto neon desfocado em duas massas. Referência: fiel às imagens anexadas. [F]
- **EN:** [EV-en] [A-en] Card illustration, 3:4 portrait. Character: [RV-en]. Action: Rhen in a very wide stance, front knee bent, hips and shoulders twisted, grips the hilt with both hands and aims the sword horizontally at the camera like a cannon barrel; his feet slide back with the recoil; heat rings run along the blade, a yellow core grows at the tip and a straight beam of orange embers fires toward the camera, slightly right; hair and apron blown back. Framing: full body, low frontal camera, extreme foreshortening of the blade tip; [Z-en]. Background: blurred neon overpass in two masses. Reference: faithful to the attached images. [F-en]

**`nucleo_giratorio` · Núcleo Giratório**
- **PT:** [EV] [A] Ilustração de carta, retrato 3:4. Personagem: [RV]. Ação: Rhen numa estocada longa, corpo lançado à frente, perna de trás estendida, braço da espada todo esticado e o outro braço para trás como contrapeso; na ponta da lâmina gira uma esfera de brasa com anéis de forja concêntricos, perfurando um escudo hexagonal ciano que racha; faíscas em espiral. Enquadramento: corpo inteiro, 3/4 lateral baixa, linhas de velocidade convergindo no ponto de contato; [Z]. Fundo: vitrine apagada e rua molhada, duas massas. Referência: fiel às imagens anexadas. [F]
- **EN:** [EV-en] [A-en] Card illustration, 3:4 portrait. Character: [RV-en]. Action: Rhen in a long lunge, body thrown forward, back leg extended, sword arm fully stretched and the other arm back as a counterweight; at the blade tip spins an ember sphere with concentric forge rings, drilling into a cyan hexagonal shield that cracks; sparks spiral out. Framing: full body, low three-quarter side view, speed lines converging on the contact point; [Z-en]. Background: dark shop window and wet street, two masses. Reference: faithful to the attached images. [F-en]

**`queda_da_bigorna` · Queda da Bigorna**
- **PT:** [EV] [A] Ilustração de carta, retrato 3:4. Personagem: [RV]. Ação: Rhen cai do alto em diagonal com as duas mãos no punho e a espada apontada para baixo como um martelo, joelhos dobrados, cabelo e avental jogados para cima pela queda; o rastro de brasa sai só da lâmina; embaixo, um telhado neon racha em luz no ponto de impacto e uma onda de choque se abre. Rhen no centro-esquerda, sem entrar nos cantos superiores. Enquadramento: corpo inteiro, câmera de baixo para cima, holandesa de 15°; [Z]. Fundo: céu noturno índigo, duas massas. Referência: fiel às imagens anexadas. [F]
- **EN:** [EV-en] [A-en] Card illustration, 3:4 portrait. Character: [RV-en]. Action: Rhen drops diagonally from above, both hands on the hilt and the sword pointed down like a hammer, knees bent, hair and apron blown upward by the fall; the ember trail comes from the blade only; below, a neon rooftop cracks into light at the impact point and a shockwave opens. Rhen in the center-left, clear of the top corners. Framing: full body, low upward camera, 15° Dutch angle; [Z-en]. Background: indigo night sky, two masses. Reference: faithful to the attached images. [F-en]

**`martelo_do_colosso` · Martelo do Colosso**
- **PT:** [EV] [A] Ilustração de carta, retrato 3:4. Personagem: [RV]. Ação: Rhen de 3/4 de costas no terço esquerdo, pés firmados, rosto de perfil sobre o ombro, ergue a espada com as duas mãos acima da cabeça e começa a descê-la; acima dele, um martelo de ferreiro colossal e translúcido de brasa repete o mesmo gesto e desce sobre a avenida, com um anel de onda de choque. Martelo dominante, dentro da área segura. Enquadramento: corpo inteiro, câmera baixa atrás de Rhen; [Z]. Fundo: avenida neon em duas massas. Referência: fiel às imagens anexadas. [F]
- **EN:** [EV-en] [A-en] Card illustration, 3:4 portrait. Character: [RV-en]. Action: Rhen seen three-quarter from behind in the left third, feet planted, face in profile over his shoulder, raises the sword with both hands above his head and starts bringing it down; above him a colossal translucent blacksmith hammer of embers repeats the same motion and comes down on the avenue, with a shockwave ring. Hammer dominant, inside the safe area. Framing: full body, low camera behind Rhen; [Z-en]. Background: neon avenue in two masses. Reference: faithful to the attached images. [F-en]

**`fornalha_azul` · Fornalha Azul**
- **PT:** [EV] [A] Ilustração de carta, retrato 3:4. Personagem: [RV]. Ação: Rhen com os pés afastados ergue a espada à frente com as duas mãos, cabeça jogada para trás num grito de esforço, coluna arqueada; a chama da lâmina passa de laranja a azul-branca do punho à ponta; o ar treme de calor em volta dele, fagulhas sobem e ondas concêntricas se abrem no asfalto molhado. Sem fogo no corpo. Enquadramento: plano americano, câmera baixa e frontal; [Z]. Fundo: rua escurecida, duas massas. Referência: fiel às imagens anexadas. [F]
- **EN:** [EV-en] [A-en] Card illustration, 3:4 portrait. Character: [RV-en]. Action: Rhen, feet apart, raises the sword in front of him with both hands, head thrown back in a shout of effort, spine arched; the blade's flame shifts from orange to blue-white from hilt to tip; the air shimmers with heat around him, sparks rise and concentric ripples spread across the wet asphalt. No fire on his body. Framing: knees-up shot, low frontal camera; [Z-en]. Background: darkened street, two masses. Reference: faithful to the attached images. [F-en]

**`ultimo_compasso` · Último Compasso**
- **PT:** [EV] [A] Ilustração de carta, retrato 3:4. Personagem: [RV]. Ação: Rhen gira no último instante sobre o pé de apoio, corpo em espiral, a lâmina varrendo para desviar um feixe magenta que vem da direita, o outro braço aberto, sorriso confiante de lado; um arco largo de faíscas laranja o envolve e o feixe magenta se quebra e volta. Enquadramento: corpo inteiro, 3/4, holandesa de 15°; [Z]. Fundo: beco neon desfocado, duas massas. Referência: fiel às imagens anexadas. [F]
- **EN:** [EV-en] [A-en] Card illustration, 3:4 portrait. Character: [RV-en]. Action: Rhen spins at the last instant on his pivot foot, body in a spiral, blade sweeping to deflect a magenta beam coming from the right, other arm open, confident side smile; a wide arc of orange sparks surrounds him and the magenta beam breaks and bounces back. Framing: full body, three-quarter view, 15° Dutch angle; [Z-en]. Background: blurred neon alley, two masses. Reference: faithful to the attached images. [F-en]

### 6.6 Voltéria · Ilsa

**`gaiola_de_prismas` · Gaiola de Prismas**
- **PT:** [EV] [A] Ilustração de carta, retrato 3:4. Personagem: [IV]. Ação: Ilsa em 3/4, olhar atento, estende o braço direito e a mão aberta gira e se fecha em punho, o outro braço puxado para trás; um cubo de prismas ciano fecha as arestas em volta de uma silhueta de drone à direita, com fios dourados de dados correndo nas arestas. Enquadramento: plano americano, 3/4 frontal, mão em escorço; [Z]. Fundo: muro de concreto e neon desfocado, duas massas. Referência: fiel às imagens anexadas. [F]
- **EN:** [EV-en] [A-en] Card illustration, 3:4 portrait. Character: [IV-en]. Action: Ilsa in three-quarter view, watchful eyes, extends her right arm and her open hand turns and closes into a fist, the other arm pulled back; a cube of cyan prisms closes its edges around a drone silhouette on the right, gold data threads running along the edges. Framing: knees-up shot, three-quarter front view, hand foreshortened; [Z-en]. Background: concrete wall and blurred neon, two masses. Reference: faithful to the attached images. [F-en]

**`sentenca_em_contagem` · Sentença em Contagem**
- **PT:** [EV] [A] Ilustração de carta, retrato 3:4. Personagem: [IV]. Ação: Ilsa ereta e imóvel aponta dois dedos a um alvo distante com o braço estendido, o outro braço junto ao corpo; só o manto e a trança se mexem; em volta do alvo, um anel de fios dourados mostra marcas abstratas que se apagam uma a uma, sem número. Expressão calma e séria. Enquadramento: plano americano, câmera baixa em 3/4, braço em escorço; [Z]. Fundo: telhado à noite, duas massas. Referência: fiel às imagens anexadas. [F]
- **EN:** [EV-en] [A-en] Card illustration, 3:4 portrait. Character: [IV-en]. Action: Ilsa, upright and still, points two fingers at a distant target with her arm extended, other arm close to her body; only her coat and braid move; around the target a ring of gold threads shows abstract marks fading out one by one, no numbers. Calm, serious expression. Framing: knees-up shot, low three-quarter camera, arm foreshortened; [Z-en]. Background: rooftop at night, two masses. Reference: faithful to the attached images. [F-en]

**`fio_condutor` · Fio Condutor**
- **PT:** [EV] [A] Ilustração de carta, retrato 3:4. Personagem: [IV]. Ação: Ilsa dá um passo largo para a direita com o braço estendido e a palma aberta, o outro braço puxado para trás como quem lança, tronco torcido; um único fio dourado grosso sai da palma e segue para fora do quadro à direita, com faíscas viajando nele como linhas holográficas. Enquadramento: corpo inteiro, câmera lateral baixa; [Z]. Fundo: passarela neon desfocada, duas massas. Referência: fiel às imagens anexadas. [F]
- **EN:** [EV-en] [A-en] Card illustration, 3:4 portrait. Character: [IV-en]. Action: Ilsa takes a long step to the right with her arm extended and palm open, other arm pulled back as if throwing, torso twisted; a single thick gold thread leaves her palm and runs out of frame on the right, sparks travelling along it like holographic lines. Framing: full body, low side camera; [Z-en]. Background: blurred neon walkway, two masses. Reference: faithful to the attached images. [F-en]

**`ignicao_compartilhada` · Ignição Compartilhada**
- **PT:** [EV] [A] Ilustração de carta, retrato 3:4. Personagem: [IV]. Ação: Ilsa entrelaça os dedos diante do peito num selo e gira as mãos como quem destrava uma chave, cotovelos abertos, manto subindo com a energia, sorriso discreto; atrás das mãos, um círculo dourado se abre em engrenagens de luz e um raio parte para a direita, para o parceiro fora do quadro. Enquadramento: plano americano, frontal e próximo; [Z]. Fundo: oficina escura com neon frio, duas massas. Referência: fiel às imagens anexadas. [F]
- **EN:** [EV-en] [A-en] Card illustration, 3:4 portrait. Character: [IV-en]. Action: Ilsa interlocks her fingers before her chest in a seal and twists her hands as if unlocking a key, elbows out, coat lifting with the energy, faint smile; behind her hands a gold circle opens into gears of light and a beam leaves to the right, toward the partner out of frame. Framing: knees-up shot, frontal and close; [Z-en]. Background: dark workshop with cold neon, two masses. Reference: faithful to the attached images. [F-en]

**`colmeia_de_luz` · Colmeia de Luz**
- **PT:** [EV] [A] Ilustração de carta, retrato 3:4. Personagem: [IV]. Ação: Ilsa com os pés firmes ergue os braços abertos acima da cabeça, palmas para cima, como quem sustenta um teto, queixo erguido; uma cúpula de hexágonos ciano e dourados se fecha sobre ela e sobre uma silhueta aliada ao fundo à direita. A cúpula fica dentro da área segura, longe dos cantos superiores. Enquadramento: corpo inteiro, câmera baixa em contra-plongée; [Z]. Fundo: praça neon desfocada, duas massas. Referência: fiel às imagens anexadas. [F]
- **EN:** [EV-en] [A-en] Card illustration, 3:4 portrait. Character: [IV-en]. Action: Ilsa, feet planted, raises her open arms above her head, palms up, as if holding up a ceiling, chin lifted; a dome of cyan and gold hexagons closes over her and an ally silhouette in the background on the right. The dome stays inside the safe area, away from the top corners. Framing: full body, low upward camera; [Z-en]. Background: blurred neon square, two masses. Reference: faithful to the attached images. [F-en]

**`espelho_reverso` · Espelho Reverso**
- **PT:** [EV] [A] Ilustração de carta, retrato 3:4. Personagem: [IV]. Ação: Ilsa pivota sobre o pé da frente e varre a palma em diagonal, quadril torcido, trança em arco; um espelho facetado ciano, em ângulo, devolve um feixe magenta, com faíscas no ponto de reflexão. O rosto concentrado aparece atrás do espelho. Enquadramento: plano americano, holandesa; [Z]. Fundo: túnel de metrô com neon frio, duas massas. Referência: fiel às imagens anexadas. [F]
- **EN:** [EV-en] [A-en] Card illustration, 3:4 portrait. Character: [IV-en]. Action: Ilsa pivots on her front foot and sweeps her palm diagonally, hips twisted, braid arcing; an angled faceted cyan mirror sends a magenta beam back, sparks at the point of reflection. Her focused face shows behind the mirror. Framing: knees-up shot, Dutch angle; [Z-en]. Background: subway tunnel with cold neon, two masses. Reference: faithful to the attached images. [F-en]

### 6.7 Voltéria · Alvorada Dupla

Só depois de o autor aprovar a pose conjunta. Se um dos dois sair do modelo, gerar cada herói separado e juntar localmente (guia §3.7).

**`alvorada_dupla` · Alvorada Dupla**
- **PT:** [EV] [A] Ilustração de carta, retrato 3:4. Personagens: [RV] e [IV]. Ação: pose final a dois; Rhen, à esquerda, termina um corte ascendente com a lâmina de brasa atravessando um anel de fios dourados que Ilsa, de costas para ele, segura com as duas mãos estendidas; um só clarão em X no centro-esquerda, fagulhas e fios se espalhando. Os dois rostos legíveis. Enquadramento: plano americano dos dois, câmera baixa e frontal; [Z]. Fundo: horizonte de neon ao amanhecer, duas massas. Referência: fiel às imagens anexadas dos dois heróis. [F]
- **EN:** [EV-en] [A-en] Card illustration, 3:4 portrait. Characters: [RV-en] and [IV-en]. Action: a joint finishing pose; Rhen, on the left, completes a rising slash with his ember blade passing through a ring of gold threads that Ilsa, back to back with him, holds out with both hands; a single X-shaped flash in the center-left, sparks and threads scattering. Both faces readable. Framing: knees-up shot of both, low frontal camera; [Z-en]. Background: neon skyline at dawn, two masses. Reference: faithful to the attached images of both heroes. [F-en]

---

## 7 Checklist extra (soma-se ao guia §7)

- [ ] O corpo conta o golpe: dá para dizer de onde o golpe veio e para onde vai, sem ler o nome.
- [ ] Um só instante (pico ou fim do carregamento); uma ação só.
- [ ] Rosto legível a 64 px de largura; cabeça com cerca de 10% da altura ou mais.
- [ ] Rosto, gesto e foco nos 60% da esquerda; arcos fora dos cantos superiores.
- [ ] Traço igual ao do guia §4.0. Rejeite olhos enormes, cor chapada sem contorno marrom ou rosto de outro estilo.
- [ ] Rhen sem chamas no corpo; Ilsa com trança; figurino igual à folha.
- [ ] Sem onomatopeia, letra de efeito ou símbolo legível.
- [ ] Nenhuma pose que lembre de imediato uma cena famosa.

---

## 8 Ordem de produção sugerida

Provisórias primeiro: hoje elas mostram a arte de outra carta. Depois, refazer as 13 que já têm arte própria.

| # | Lote | Cartas | Por quê |
|---|---|---|---|
| 1 | Piloto (2) | `canhao_de_forja` (Rhen) e `gaiola_de_prismas` (Ilsa) | Testa a linguagem de anime nos dois heróis antes do lote grande. Aprovar com o checklist antes de seguir. |
| 2 | Presente novas (3) | `bigorna_firme`, `runa_da_fissura`, `ponte_de_geada` | Paleta de Solvarra já resolvida; fecham as provisórias do Presente. |
| 3 | Voltéria · Rhen (5) | `nucleo_giratorio`, `queda_da_bigorna`, `martelo_do_colosso`, `fornalha_azul`, `ultimo_compasso` | Mesmo herói e mesma paleta do piloto: menos deriva. |
| 4 | Voltéria · Ilsa (5) | `sentenca_em_contagem`, `fio_condutor`, `ignicao_compartilhada`, `colmeia_de_luz`, `espelho_reverso` | Idem. |
| 5 | Golpe combinado (1) | `alvorada_dupla` | Depende da decisão do autor sobre a pose conjunta. |
| 6 | Refazer · deck inicial (7) | `impacto_alvorecer`, `postura_leao`, `investida_rubra`, `prisao_cristal`, `elo_inspiracao`, `veu_espelhado`, `ponte_flamejante` | São as cartas mais vistas. |
| 7 | Refazer · alternativas (6) | `corte_solar`, `lamina_ascendente`, `brado_rubro`, `lanca_de_cristal`, `nevasca_fina`, `geada_protetora` | Já estão em 840 × 1080; trocar por consistência. |

Entrega e nomes seguem o guia §5 (`art_<habilidade>.png`, staging em `assets-staging/cartas/`). O desenvolvedor liga cada arte em `WorldVisualAssets.kt` e só tira `isProvisionalArt` quando o autor marcar `_final`.

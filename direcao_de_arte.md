# Direção de arte de Projeto Ressonância

Versão 3 · 21 de outubro de 2026 · Alinhada ao GDD 5.0

A seção 12 registra o design system vigente do APK 0.1.6. As descrições anteriores de metal, forja e paleta pertencem ao ensaio de Solvarra; não são uma exigência para mundos futuros.

A estética de Solvarra segue a fantasia medieval estilizada das últimas imagens de `conceito visual`: contornos visíveis, personagens expressivos, sombras em massas simples e magia dourada. O mundo comunica amizade, aventura e superação. Este guia consolida personagens, cenários e interface, com especificação mais detalhada para as cartas do MVP Android em retrato.

O traço estilizado e a mão de seis cartas sobrepostas foram escolhidos pelo autor. Moldura, diagramação e acabamento seguem essa direção. O [GDD vigente 5.0](game_design_document.md) é a fonte das mecânicas; números e layouts dos mockups anteriores não substituem seus valores. O primeiro APK usa cenas preparadas e as cartas básicas, conforme o [contrato de implementação](INICIO_DESENVOLVIMENTO_ANDROID.md).

## 1 Referências e linguagem visual

Referência principal de desenho e personagens: [dupla na entrada da taverna](conceito%20visual/Two_heroes_standing_at_tavern_2K_20261019160844.jpg). Referência complementar de luz e acabamento: [dupla ao pôr do sol](conceito%20visual/Two_heroes_stand_outside_tavern_2K_20261019160823.jpg). A primeira orienta a identidade; a segunda orienta a atmosfera. Variações de roupa ou rosto entre as imagens não devem ser combinadas numa mesma personagem.

- **Contorno:** marrom muito escuro; espessura maior na silhueta e menor nos detalhes internos. O desenho permanece reconhecível sem textura.
- **Volume:** cor base, sombra e luz localizada. Sombras com bordas definidas; gradientes suaves apenas na atmosfera e na emissão de magia.
- **Proporção:** jovens adultos com anatomia estilizada e mãos expressivas. Rostos legíveis, sem proporções chibi.
- **Composição:** um gesto principal e um foco luminoso. Fundos têm menos contraste que rostos, mãos e armas.
- **Acabamento:** metal desenhado, couro fosco, tecido em dobras amplas. Texturas discretas, sem ruído fotográfico.

A intensidade vem das poses, diagonais e expressões. Ornamentos e partículas entram somente quando ajudam a reconhecer o golpe.

**Cartas com técnica de anime (D, 04/11/2026):** as ilustrações de carta usam a linguagem de técnica de anime de ação: o corpo inteiro conta o golpe, com escorço, carregamento, linhas de velocidade e onda de choque. O traço e a paleta acima não mudam. Gestos, enquadramento e prompts de cada carta: [docs/arte-cartas-anime.md](docs/arte-cartas-anime.md).

## 2 Paleta e materiais

| Uso | Cor inicial | Aplicação |
|---|---|---|
| Tinta | `#202B36` | Painéis sólidos, contorno e fundos da interface |
| Névoa | `#8297A5` | Distância, ruínas e áreas frias |
| Marfim | `#F4E7C9` | Texto principal, detalhes de tecido e ponte |
| Brasa | `#F28A38` | Espada de Rhen, calor e impactos |
| Luz do Elo | `#FFD879` | Fios mágicos, conexão e inspiração |
| Petróleo | `#28575B` | Roupa de Ilsa e superfícies secundárias |
| Bronze | `#A96C43` | Moldura do rank I |
| Prata | `#B6C7D4` | Moldura do rank II |
| Ouro | `#D8AD4A` | Moldura do rank III |

Estes valores iniciam a produção; contraste e reprodução devem ser conferidos nas telas finais. Nenhuma informação de jogo depende apenas da cor. A interface usa superfícies limpas; textura de madeira, pedra e couro fica sobretudo nas ilustrações e no hub.

## 3 Personagens

### Rhen Solbrand

Silhueta firme e angular, cabelo ruivo curto e revolto, pele clara aquecida pela luz, sobrancelhas marcadas e expressão impulsiva. Armadura de cobre e aço escurecido sobre couro marrom; avental curto de ferreiro como elemento reconhecível. A espada mantém uma silhueta física clara mesmo quando coberta de brasa.

Sua magia forma cunhas, arcos de corte e fagulhas curtas. O fogo é laranja com núcleo amarelo claro, concentrado na lâmina. A animação usa antecipação evidente, golpe rápido e recuperação com peso.

### Ilsa Marévia

Silhueta alongada, pele morena, cabelo castanho escuro trançado, expressão atenta e calma. Roupa principal em petróleo e marfim, com acabamento dourado e um motivo de losango. Mãos e direção do olhar conduzem a leitura do feitiço.

Sua magia forma fios, órbitas e círculos abertos. A luz é marfim e dourada, com movimento contínuo e controlado. Cores frias podem aparecer no efeito específico de uma carta, como o escudo ou o cristal, preservando roupa e identidade.

### Consistência de produção

Antes de produzir o conjunto de ilustrações, fixar uma folha de modelo de cada herói: frente, perfil, costas, cinco expressões, mãos, arma e amostras de roupa. Manter rosto, idade aparente, tom de pele, penteado e peças de roupa entre cartas e cenas. Variações de rank não mudam o figurino.

## 4 Cenários e inimigos

Solvarra combina madeira, pedra clara, telhas, estandartes simples e vegetação. A Taverna do Elo usa luz âmbar, janelas acesas e formas acolhedoras. Sino e rachadura aparecem como motivos de mundo, com destaque reservado aos momentos narrativos adequados.

Organizar os cenários em três planos: elementos próximos escuros, área da ação com contraste moderado e distância fria com névoa. O espaço atrás dos personagens deve permitir reconhecer suas silhuetas. Nas cartas, reduzir o cenário a duas ou três massas de cor.

Ecos usam cinza, carvão, bordas quebradas e pequenos focos de brasa. Lobos e soldados precisam ser reconhecíveis pela forma antes dos detalhes. Kael combina peso e ameaça com a mesma linguagem de contorno dos heróis. Combate sem sangue e sem violência gráfica, conforme o tom do GDD.

## 5 Direção das cartas

### 5.1 Conceito

**Ilustrações de golpes em placas finas de metal trabalhado pela Ordem do Elo.** A face tem uma janela de arte ampla, cantos levemente chanfrados e um painel escuro de informação. O metal traz o vínculo com a forja; fios e pequenos motivos de arco trazem a cooperação.

A ornamentação fica nos cantos e ocupa pouco espaço. A imagem, o símbolo de função e o rank precisam sobreviver à redução. Evitar molduras barrocas, joias de raridade, caveiras decorativas e brilho permanente em toda a borda.

### 5.2 Anatomia da carta ampliada

Proporção inicial **2:3**, com matriz de composição de **720 × 1080 px**. Essa matriz orienta o desenho e a exportação; o tamanho na tela é responsivo.

| Região | Área aproximada | Conteúdo |
|---|---|---|
| Cabeçalho | 12% da altura | Rank à esquerda; símbolo do tipo à direita |
| Janela de arte | 58% | Personagem ou gesto da habilidade, um foco visual |
| Nome | 10% | Nome completo, até duas linhas |
| Efeito | 20% | Efeito do rank atual e palavras-chave |

Moldura de aproximadamente 3% da largura, margem interna de 5% e fundo sólido no texto. Os percentuais orientam a hierarquia; podem ser ajustados para acomodar efeitos longos sem reduzir a fonte. Nome e regras são camadas de interface editáveis, separadas da ilustração.

Não imprimir custo de mana. No combate, o custo de jogar é apresentado pela ação de **1 PA**, conforme o GDD. HP pertence aos heróis e inimigos, sem um número de vida inventado para a carta.

### 5.3 Função e rank

A **função** aparece no símbolo superior direito e numa pequena aba colorida. O **rank** aparece nas estrelas superiores esquerdas e no metal da moldura. Os dois códigos ocupam lugares diferentes e permanecem independentes.

| Função | Cor da aba | Símbolo desenhado |
|---|---|---|
| Ataque | Vermelho `#B8433F` | Lâmina diagonal |
| Controle | Roxo `#7856A5` | Raio anguloso |
| Postura e Guarda | Azul `#3E78AD` | Escudo sólido |
| Inspiração | Amarelo `#E4B849` | Centelha de quatro pontas |
| Recuperação | Verde `#46856A` | Coração com pequeno sinal de restauração |
| Ponte | Marfim `#F4E7C9` | Dois elos entrelaçados; filete duplo |
| Golpe Supremo | Dourado `#D8AD4A` | Chama, acompanhada do identificador U |

Os símbolos seguem o vocabulário do GDD, redesenhados com espessura uniforme. Emojis servem apenas à documentação. Na arte final, usar ícones próprios, legíveis em uma cor e com rótulos de acessibilidade.

| Rank | Moldura | Identificação redundante | Acabamento |
|---|---|---|---|
| I | Bronze | Uma estrela; nome Bronze no detalhe | Aro simples com um pequeno entalhe |
| II | Prata | Duas estrelas; nome Prata no detalhe | Mesmo aro com dois pequenos entalhes |
| III | Ouro | Três estrelas; nome Ouro no detalhe | Mesmo aro com três pequenos entalhes |

O dourado do rank III é uma borda; o amarelo de Inspiração é uma aba com símbolo. O Supremo é reconhecido pela chama, pelo U e pela posição externa à grade. Uma carta Ouro continua sendo a mesma habilidade em rank maior, sem sugerir raridade comercial.

### 5.4 Ilustração e reconhecimento

Cada habilidade recebe **uma ilustração base compartilhada pelos três ranks**. Preservar pose, recorte, rosto, arma e fundo. O rank muda moldura, estrelas e efeito descrito. Um realce breve pode acompanhar a transformação, sem alterar a identidade da carta.

Mostrar o corpo contando o golpe: plano americano ou corpo inteiro em escorço, com o rosto legível (vigente desde 04/11/2026, ver [arte-cartas-anime.md](docs/arte-cartas-anime.md); substitui "busto, mãos ou arma em primeiro plano"). As composições da §5.5 valem pelo elemento de reconhecimento; pose e câmera seguem aquele documento. Evitar uma cena completa com personagens pequenos. O assunto deve ocupar cerca de dois terços da janela de arte. Reservar áreas silenciosas atrás dos símbolos.

Cartas pessoais podem mostrar seu herói. As duas cartas-ponte usam composições neutras de mãos, energia e proteção, com **a mesma imagem nos dois decks**. Não criar uma Ponte Flamejante visualmente diferente para cada dono.

### 5.5 Primeiras cartas de referência

| Carta | Composição | Elemento para reconhecimento |
|---|---|---|
| Corte Solar | Rhen de busto em um corte diagonal; fundo frio simples | Arco laranja da espada e expressão determinada |
| Elo de Inspiração | Ilsa com as mãos abertas conduzindo dois fios que se encontram | Duplo laço de luz; rosto e mãos visíveis |
| Véu Espelhado | Mão de Ilsa projetando um plano azul translúcido | Escudo largo e facetado, com contorno luminoso |
| Ponte Flamejante | Duas mãos conectadas por um fio de fogo | Conexão contínua entre as duas extremidades |
| Ponte Guardiã | Dois arcos de proteção ligados por um fio central | Par de barreiras conectadas |
| Prisão de Cristal | Cristais claros fechando uma silhueta genérica | Facetas convergentes e espaço central preso |
| Bálsamo Sereno | Mãos envolvendo um pequeno foco luminoso | Gesto de acolhimento e recuperação |

A imagem identifica a habilidade; o texto informa o que seu rank faz. Prisão de Cristal, por exemplo, só aplica Congelar a partir do rank II, embora o cristal já seja seu motivo visual no rank I.

### 5.6 Texto e valores

Nome em uma serifada de desenho simples, com peso forte e boa altura de letras. Regras e números em uma fonte sem serifa humanista. Ambas devem suportar português completo. Evitar letras góticas, fontes estreitas e parágrafos em caixa alta. A escolha de famílias e o licenciamento ficam para a preparação dos arquivos de produção.

No detalhe ampliado, iniciar testes com corpo de 16 sp, nome de 20 sp e entrelinha de 1,3. Permitir ampliação de texto e rolagem; efeitos longos não podem encolher para caber numa altura fixa.

Exemplo do **Corte Solar**, com os valores base atuais do GDD:

| Rank | Texto de referência |
|---|---|
| Bronze | 10 de dano. |
| Prata | 16 de dano. Aplica Chamuscar ×1. |
| Ouro | Remove a Guarda do alvo antes do golpe. Causa 26 de dano e aplica Chamuscar ×2. |

Exemplo do **Elo de Inspiração Prata**: “Promove 1 carta ★ do Rhen para ★★.” No Ouro, explicitar os dois alvos possíveis, o limite de rank e o Exílio. Regras globais como o limite de um Elo por turno ficam acessíveis no detalhe da habilidade.

Separar **valor base**, **modificadores conhecidos** e **prévia do plano**. Com as regras atuais, Corte Solar Ouro tem base 26; Brasa Crescente de +30% e Chamuscar de +10%, sem outros modificadores, produzem 36 após arredondar para baixo. O número calculado recebe o rótulo “Prévia”. Não atualizar a impressão base com uma estimativa sem identificação.

## 6 Cartas na interface de combate

### 6.1 Três escalas de leitura

| Contexto | Conteúdo visível | Tratamento |
|---|---|---|
| Grade do jogador | Arte, símbolo e estrelas; nome curto somente se couber | Miniatura sem parágrafo de regras |
| Carta selecionada | Nome, rank, efeito atual e alvos | Detalhe ampliado acima da grade ou em painel inferior |
| Coleção | Arte completa, nome, regras e comparação dos ranks | Leitura sem pressão do turno |

A mão tem **seis posições em leque, juntas e sobrepostas**, mantendo uma única ordem lógica da esquerda para a direita e as adjacências das fusões. Essa é a composição aprovada, substituindo o estudo anterior sem sobreposição. Destacar a carta da borda da Ponte; o slot U fica fora da sequência. Não transformar a mão em duas linhas nem adotar o experimento de quatro cartas.

As medidas de 52,7 dp por carta do antigo estudo de 360 dp referem-se à composição histórica sem sobreposição, não à largura da arte no leque. Na composição atual, priorizar símbolo, estrelas e área de toque acessível; regras completas ficam na carta ampliada. Não prometer leitura de um parágrafo na miniatura.

Validar o leque em 320, 360 e 414 de largura lógica, com texto ampliado e em aparelho. A sobreposição visual não pode tornar uma carta impossível de consultar: oferecer navegação anterior/próxima e alternativa acessível por lista. Buscar alvos de toque de 48 dp quando possível, sem confundir a área exposta de arte com o alvo efetivo. O detalhe cresce ou rola. Mãos temporariamente maiores que seis também precisam manter todas as posições acessíveis.

### 6.2 Informação do parceiro

O parceiro vê ordem, tipo e rank, além dos estados Inspirada e Em trânsito necessários à seleção de alvos legais, conforme o GDD 5.0. Usar placas neutras com símbolo, estrelas e selos de estado. Ocultar arte, nome, números e ícone exclusivo da habilidade. Pedidos públicos de promoção podem apontar as cartas e a ação pretendida, sem revelar o restante do plano.

A grade do parceiro mantém a mesma ordem de posições. Não oferecer uma ampliação que revele conteúdo oculto. A definição dos alvos de Elo e Ponte deve funcionar com a informação permitida e com os pings previstos.

### 6.3 Estados visuais

| Estado | Aparência e informação |
|---|---|
| Disponível | Metal fosco, ilustração com contraste normal |
| Selecionada | Pequena elevação, contorno marfim e painel de detalhe |
| Planejada | Marcador numerado sobreposto, com alvo descrito na lista do plano |
| Alvo válido | Contorno contínuo e símbolo de confirmação |
| Alvo inválido | Contorno tracejado e motivo escrito; vermelho é apoio |
| Inspirada | Selo temporário de centelha e indicação “Não funde neste turno” no detalhe |
| Em trânsito | Selo de elos e bloqueio; detalhe informa a duração e as ações indisponíveis |
| No Exílio | Sai da grade; aparece na área de Exílio com nome e explicação |

Usar selos de estado na borda inferior, preservando tipo e rank no cabeçalho. Se houver mais de um estado, um marcador abre a lista completa. Na visão do parceiro, mostrar somente os estados públicos autorizados pelo GDD vigente, sem nomes ou números ocultos.

Uma fusão prevista aparece como contorno de prévia até a resolução. O efeito de sucesso e as novas estrelas representam uma transformação efetiva. Assim, o acabamento visual não confunde intenção com resultado confirmado.

## 7 Interface e movimento

Painéis em tinta azul escura, texto marfim, divisórias finas e botões de formas simples. Usar metal nos contornos e pequenos detalhes do Elo; manter as áreas de leitura planas. O fundo ilustrado pode aparecer no combate, mas nunca atrás de texto essencial sem superfície de apoio.

Reservar o maior destaque ao alvo, à intenção inimiga, à carta selecionada e ao botão de confirmação. Carga, PA e Centelhas usam símbolos e números distintos. Centelhas pertencem ao herói; não viram uma raridade impressa nas cartas. A janela do Supremo mostra os avisos de ativação e expiração do GDD.

Para fusão, propor uma sequência local de 250–400 ms: aproximação das cartas, contato com som de metal, recomposição da moldura e atualização das estrelas. Bronze, prata e ouro podem ter timbres progressivamente mais claros. Fusão de compra não deve emitir o sinal de ganho de Centelha. Promoção usa fios de Ilsa e o selo Inspirada, distinguindo-a de uma fusão.

Na transferência pela ponte, um fio liga origem e destino, seguido do selo Em trânsito. A Ressonância Dupla recebe o clímax visual: duas fontes luminosas que se encontram num pulso de sino. Manter versões com movimento reduzido, sem tremor, flashes fortes ou partículas contínuas.

## 8 Arquivos de produção e validação

O APK 0.1 usa seis habilidades pessoais, uma Ponte e dois Supremos: até **9 ilustrações base**, aplicadas a 21 faces de rank e dois Supremos. Não é necessário produzir arte final de todo o catálogo antes de testar o jogo. As 16 ilustrações/44 faces do antigo MVP ficam como escopo candidato de expansão. Reaproveitar arte entre ranks; sinalizar ilustrações provisórias no registro de validação.

Separar ilustração sem texto, moldura por rank, símbolo por função, nome, regras e selos de estado. Entregar matrizes em camadas e exportações recortadas no mesmo enquadramento. Nomes de exemplo: `corte-solar-arte-v1`, `moldura-bronze-v1` e `icone-ataque-v1`.

A primeira prancha de conceito está em [cartas conceito v1](conceito%20visual/cards/cartas-conceito-v1.png). Foi criada com a ferramenta integrada imagegen; o [prompt completo](conceito%20visual/cards/prompt-prancha-v1.txt) registra a composição. A prancha explora acabamento e hierarquia; texto, ícones e molduras devem ser reconstruídos como elementos editáveis para a interface.

Antes de aprovar os arquivos de produção, conferir:

- Reconhecimento de Corte Solar nos três ranks, sem depender de ler o nome.
- Distinção entre Inspiração, carta Ouro, Ponte e Supremo, inclusive em tons de cinza.
- Leitura de símbolos e estrelas com seis posições visíveis em 320 e 360 dp.
- Ausência de vazamento de arte, nome ou números na grade do parceiro.
- Leitura integral do Elo Ouro com texto ampliado, sem corte ou redução automática de fonte.
- Diferença perceptível entre fusão, promoção, prévia e trânsito.
- Consistência de rostos, mãos, roupas, luz e espessura de contorno.
- Contraste dos textos e estados, navegação por toque e rótulos para leitor de tela.

A legibilidade e o conforto de interação precisam ser validados em uma tela funcional e em aparelhos Android. A prancha de conceito serve à decisão estética.

## 9 Mockups históricos da tela de combate

A primeira aplicação da direção de arte usa o turno 4 contra Kael e uma tela de referência de 360 × 792 px. Há duas composições: [Detalhe em foco](conceito%20visual/combate/tela-combate-detalhe-v1.png), com o efeito da carta selecionada sempre visível, e [Arte em foco](conceito%20visual/combate/tela-combate-arte-v1.png), com um cenário maior e o detalhe aberto ao tocar.

As duas preservam seis posições em linha, informações limitadas a tipo e rank na grade da parceira e slot U separado. A consulta de uma carta não a joga nem monta uma ação. O Supremo pode ser consultado mesmo indisponível; o estado ilustrado tem 4 de 8 Centelhas.

A renderização foi conferida em larguras de 360 e 320 px: as seis áreas de carta medem aproximadamente 52,7 e 48,2 px, respectivamente, sem transbordamento horizontal de texto. A seleção das cartas e a abertura do detalhe do Supremo foram verificadas. Essa conferência avalia o mockup em navegador; o teste em aparelho Android continua necessário.

A ilustração de [Kael no cenário](conceito%20visual/combate/kael-cenario-v1.png) foi criada com a ferramenta integrada imagegen; o [prompt](conceito%20visual/combate/prompt-kael-cenario-v1.txt) fica junto do arquivo. Os recortes de Rhen em Postura do Leão e Investida Rubra são provisórios para a composição da tela. Cada habilidade deverá receber sua própria ilustração antes do teste de reconhecimento das cartas.

## 10 Refinamento com cena imersiva e mão aprovada

A direção visual mais recente preserva a [mão de seis cartas em leque](conceito%20visual/combate/tela-mao-leque-v3.png), aprovada pelo autor. A [tela refinada](conceito%20visual/combate/tela-combate-imersivo-v4.png) usa o cenário vertical no fundo inteiro e reduz as superfícies dos indicadores. A geometria, a ordem e os alvos de toque das cartas continuam iguais aos da mão aprovada. O toque abre a arte e os poderes para leitura.

O primeiro APK mantém Rhen e Ilsa com conjuntos básicos. O mestre de aventuras faz parte da direção do produto; sua primeira execução usa cenas preparadas e a integração de IA conectada entra depois. Novos personagens e técnicas vendidas dependem de validação posterior. Pulso Astral é referência visual de expansão, fora da mão inicial e sem loja no APK.

A escrita segue o [guia de textos do jogo](guia_de_textos_do_jogo.md): nomes evocativos, efeitos com verbo, alvo e duração, e explicações acessíveis na carta aberta. A [revisão de textos da tela](conceito%20visual/combate/tela-combate-textos-v5.png) distingue escolher uma ação de confirmar o turno; a [leitura da carta](conceito%20visual/combate/tela-carta-textos-v5.png) mostra efeito, custo, ambientação e palavra-chave sem acrescentar painéis sobre o cenário.

## 11 Inimigos, cenários de encontro e áudio local (atualização do APK 0.1)

Para dar identidade própria a cada encontro do arco **"O Sino Partido de Solvarra"** e eliminar o uso de Kael como cenário único de todas as lutas, foram produzidos retratos e fundos dedicados com a paleta de Solvarra, além de um conjunto de efeitos sonoros e ambiência offline em `res/raw/`.

### 11.1 Retratos de inimigos e cenários de combate

| Ativo (`res/drawable-nodpi/` e `conceito visual/combate/`) | Encontro / Uso | Origem e status |
|---|---|---|
| [`enemy_eco_lobo.jpg`](conceito%20visual/combate/enemy_eco_lobo.jpg) | Retrato do **Eco-Lobo** (Cena 1: patrulha de Ecos na vila) | Ilustração original gerada com `imagegen` seguindo a paleta de cinza-ardósia, carvão e fissuras de brasa · **Integrado no APK 0.1** |
| [`enemy_sentinela_lasca.jpg`](conceito%20visual/combate/enemy_sentinela_lasca.jpg) | Retrato do **Sentinela de Lasca** (Cena 2: Rota dos Rastros) | Ilustração original gerada com `imagegen` com placas de pedra e bronze rachado do Sino e núcleo de energia · **Integrado no APK 0.1** |
| [`enemy_kael_portrait.jpg`](conceito%20visual/combate/enemy_kael_portrait.jpg) | Retrato dedicado de **Kael, Portador da Lasca** (Cena 4: Chefe) | Recorte focal de alta legibilidade derivado de `kael-cenario-v1.png` · **Integrado no APK 0.1** |
| [`bg_vila_combat.jpg`](conceito%20visual/combate/bg_vila_combat.jpg) | Cenário de fundo 9:16 para **Vila de Solvarra — Arredores da Taverna** (encontro com Eco-Lobos) | Ilustração original gerada com `imagegen` (rua de pedra sob névoa, lanternas âmbar e torre do sino ao fundo) · **Integrado no APK 0.1** |
| [`bg_rastros_combat.jpg`](conceito%20visual/combate/bg_rastros_combat.jpg) | Cenário de fundo 9:16 para **Rota dos Rastros — Ruínas da Lasca** (encontro com Sentinela de Lasca e Eco-Lobo) | Ilustração original gerada com `imagegen` (monólitos partidos, fissuras de ressonância e vale de cinzas) · **Integrado no APK 0.1** |
| [`bg_kael_cenario_v1.jpg`](conceito%20visual/combate/kael-cenario-v1.png) | Cenário de fundo 9:16 exclusivo da **Câmara do Sino Partido** (encontro final contra Kael) | Ilustração original de Kael no cenário · **Restrito ao encontro contra Kael** |
| [`art_ilsa_source.jpg`](android/app/src/main/res/drawable-nodpi/art_ilsa_source.jpg) | Ilsa: seleção, retrato, Prisão de Cristal, Supremo e versos | Cópia da ilustração original, com recorte proporcional em Compose desde a 0.1.13; substitui o recorte deformado `art_ilsa_provisorio.jpg` · **Provisório sinalizado** |

O enquadramento de Ilsa e os ajustes de alinhamento da 0.1.13 estão registrados em [retrato e alinhamento](docs/retrato-e-alinhamento-0.1.13.md).

### 11.2 Estados visuais animados dos inimigos e das cartas

- **Inimigos (`AnimatedEnemyHudCard`):** apresentam animações leves de respiração em espera (`IDLE`), brilho pulsante de preparação de intenção (`PREPARE_INTENTION`), postura de Guarda (`GUARD_UP`), impacto de dano (`HIT_IMPACT`), cristalização/bloqueio em controle (`CONTROLLED` por `Congelar` ou `Atordoar`), transição de Fase 2 de Kael (`PHASE_2_TRANSITION` ao atingir `<= 170` de Vida) e derrota (`DEFEATED`). Quando a opção **Movimento reduzido** está ativa, todas as oscilações contínuas cessam e os estados são comunicados por molduras, selos e cores estáticas de alto contraste.
- **Cartas e Sequenciador de Turno (`TurnResolutionSequencerDialog`):** o leque destaca cartas selecionadas (elevação suave) e pares com fusão disponível (`✨ Funde`). Na resolução ou retomada de turno salvo, cada passo confirmado pelo motor (`CauseAndEffectEntry`) apresenta a causa, o efeito numérico exato, os IDs físicos (`physicalCardIds`) e o tipo de movimento (`Compra`, `Movimento`, `Fusão`, `Promoção`, `Ponte`, `Carta Jogada`, `Supremo / Exílio`, `Descarte`).

### 11.3 Áudio local offline (`res/raw/`)

O pacote de áudio funciona 100% offline, sintetizado em PCM 16-bit (`22.050 Hz` mono) com timbres metálicos, cristalinos e harmônicos inspirados na forja de Rhen e nos fios de Ilsa:
- **Interação e cartas:** `sfx_select.wav` (toque/seleção), `sfx_confirm.wav` (confirmação de plano/ação), `sfx_draw.wav` (compra), `sfx_merge.wav` (fusão metálica ascendente), `sfx_bridge.wav` (travessia da Ponte Flamejante), `sfx_promote.wav` (promoção de Elo de Inspiração).
- **Combate e desfecho:** `sfx_attack.wav` (golpe físico/brasa), `sfx_defense.wav` (Guarda/Postura/Véu), `sfx_control.wav` (cristal/controle), `sfx_ultimate.wav` (Supremo e Ressonância Dupla), `sfx_victory.wav` (vitória), `sfx_defeat.wav` (derrota) e `amb_solvarra_loop.wav` (ambiência sutil contínua).
- **Conformidade de plataforma:** gerenciado por `SoundEffectsManager`, respeita `AudioManager.ringerMode`, volume de mídia do Android, preferências persistentes de efeitos e ambiência, e pausa imediatamente em `ON_PAUSE`/`ON_STOP`.



## 12 Design system entre mundos — APK 0.1.6

A identidade permanente é a organização da informação: arte da habilidade, função, rank, estado e seleção ocupam posições próprias. Solvarra é o primeiro tema; outros mundos podem mudar pigmentos e ilustrações sem mudar o significado dos controles. A implementação inicia essa separação em `WorldVisualTheme` e `LocalWorldVisualTheme`, com cores semânticas e metais por rank; `RessonanciaTheme` recebe o tema. Não há seletor ou geração de mundos nesta entrega. Os cenários e o catálogo de arte do arco atual continuam locais e específicos de Solvarra; as telas antigas ainda contêm usos da paleta deste arco.

### Padrões compartilhados

- Cartas e painéis com cantos chanfrados; carta usa duplo filete discreto e entalhes de canto. Sem símbolos de heráldica, madeira ou pedra na estrutura do componente.
- Rank: metal Bronze/Prata/Ouro e uma, duas ou três estrelas. Seleção: contorno claro e elevação temporária. Oportunidade de fusão não colore permanentemente todas as bordas de amarelo.
- Função: aba/ícone na coluna esquerda e nome textual nas faces maiores. Ataque usa lâminas cruzadas; Postura/Guarda, escudo; Controle, cristal; Inspiração, energia; Ponte, elos. Cor reforça um desenho distinto. O ícone de Controle indica a família e não promete Congelar no Bronze.
- Uma face compartilhada entre leque, miniaturas do plano e reprodução (`GameCardFace`). Miniaturas muito pequenas mostram arte e moldura, sem texto espremido. O leitor mantém as regras completas e o símbolo da mesma família.
- Versos da dupla: retrato comum do dono, contraste reduzido, função e estrelas públicas. Não inferir a habilidade oculta pelo desenho. Ao jogar, revelar a arte e o nome reais; não usar versos para uma carta já jogada.
- Tipografia e contornos deixam as ilustrações conduzirem a tela. Números de dano permanecem no catálogo e no leitor/prévia do motor; a face pequena não usa um número de base solto que poderia ser confundido com dano calculado.

### Planejamento por alvo

Carta → alvo → Lutar é o caminho principal, por toque ou arrasto. A UI usa a primeira ação livre, sem espaços pagos vazios como destino de arrasto. O resumo de 48 dp aparece somente quando há uma jogada e contém apenas jogadas preparadas, miniatura, número da ação, alvo e desfazer. Mover grátis continua separado; a alternativa por toque abre encaixes na mão. Os três tempos de ação e a alternância do motor permanecem iguais. Desfazer conserva os números das ações seguintes; não altera silenciosamente a ordem da dupla. O painel Plano mantém revisão, avisos e retirada de ações.

A seleção de uma carta impede confirmar enquanto o alvo/encaixe está pendente; cancelar libera a confirmação. Um novo arrasto limpa a seleção transitória anterior. As áreas de toque acompanham as faixas expostas do leque, separadas da ilustração completa; a área de uma carta não deve ficar sob a vizinha, nem mudar de largura ao selecionar. Nenhum desses gestos aplica dano real, muda RNG ou troca IDs físicos.

O cabeçalho contém herói/turno, quem age primeiro, Combinar e Menu. Ajuda, sons e opções estão no Menu, com rótulos em português. Vida, Guarda e progresso de U ficam junto ao herói. A lista acessível fica no Menu e o leitor abre após selecionar a carta. A orientação da mão oferece Mover grátis antes da primeira jogada.

### Fontes e limites

Cinco vetores de Lorc / [Game-icons.net](https://game-icons.net/), CC BY 3.0, convertidos em VectorDrawable e coloridos pelo tema. Fontes e alterações estão em `assets/ICON_CREDITS.txt`, disponíveis também nos detalhes de configurações. SVGs originais acompanham o APK. As artes provisórias de Postura, Investida e Prisão não foram promovidas a arte final por esta revisão.

Testes e capturas reais desta entrega estão em `entregas/VALIDACAO-APK-0.1.6.md`; não tratar esta especificação como evidência de teste em telefone.

## 13 Refinamento e migração completa — APK 0.1.7

`WorldVisualTheme.kt` passa a ser a fonte de pigmentos de todas as telas: início, modo/herói, aventura, passagem do aparelho, combate, cartas, ajuda, revisão, reprodução, configurações e relatório. Superfícies, texto secundário, trilhos de Vida, seleção, alerta e todos os papéis do Material derivam do mundo ativo. Texto em controles preenchidos escolhe preto ou branco pelo contraste com o preenchimento. As barras do sistema acompanham o fundo; o XML fornece somente o fallback de abertura.

`WorldVisualAssets` separa recursos de arte da estrutura dos componentes. O tema fornece fundos, retratos, sprites, ilustrações e as imagens das opções narrativas. `SolvarraVisualAssets` conserva os recursos offline atuais, inclusive os provisórios identificados. A iconografia de função permanece parte da linguagem comum do jogo. A troca de tema é uma capacidade técnica; esta entrega não acrescenta seletor nem outro mundo jogável.

### Molduras e hierarquia

- Silhueta comum com chanfros nos cantos superior esquerdo e inferior direito e curvas suaves nos outros dois. Material, painéis, botões, cartas e alvos usam a mesma família geométrica.
- Contorno de espessura fina com variação de luz, filete interno discreto e pequenos acentos de canto. Miniaturas e controles baixos omitem detalhes para preservar leitura. O desenho é cacheado e fica dentro dos limites medidos; não desloca nem intercepta alvos de toque.
- Rank mantém seu metal; função mantém ícone e rótulo; seleção usa contorno mais definido. Cor de alerta, defesa, controle e recuperação é semântica, sem referências diretas à antiga paleta.
- A escolha de modo e herói usa superfícies discretas, retratos e indicação ✓/○, além de estado selecionado para acessibilidade. A opção narrativa selecionada muda a superfície e mostra ✓ antes da confirmação.
- A abertura usa um divisor de elo delicado, texto de áudio sem emojis e ações com níveis visuais próprios. A cena e as ilustrações continuam conduzindo a composição.
- No leitor, opções de alvo ocupam a largura disponível em linhas separadas. Nomes como Sentinela de Lasca e Eco-Lobo não disputam uma linha estreita; a rolagem conserva acesso aos controles com fonte ampliada.

O leque aprovado, IDs/donos das cartas, ordem das ações, motor de dano, prévia, RNG, bot e salvamento permanecem os mesmos. Resultados efetivamente executados e limitações ficam em `entregas/VALIDACAO-APK-0.1.7.md`.

## 14 Referências de card game e aprendizado — APK 0.1.8

As onze imagens trazidas pelo autor orientam materiais, hierarquia e componentes. A aplicação em Solvarra usa trilhos e cantos gravados em metal, selo de função, estrelas em um emblema de rank, placa de nome com serif de sistema e painel de efeito separado da ilustração. Moldura e ornamentos reduzem detalhes nas miniaturas. O leitor informa “1 AÇÃO · VALORES BASE” e conserva a prévia do motor abaixo.

Não incorporar mana, ataque/Vida de criatura, nomes, números ou efeitos impressos nas referências. Cada carta de Ressonância é uma técnica; função, rank e seleção precisam continuar distintos. As imagens enviadas ficam na documentação, fora do APK. A arte local e os três tratamentos provisórios continuam identificados.

O primeiro aprendizado acontece por convites discretos para abrir dicas de acordo com a carta e o estado da partida. Dica aberta não confirma comando. Progresso por herói, dispensa e reinício nas opções ficam salvos. A passagem do aparelho conserva a privacidade. Especificação completa, referências e relação entre dicas e GDD em [design system de cartas e dicas](docs/design-system-cartas-e-dicas.md); resultados executados em [validação 0.1.8](entregas/VALIDACAO-APK-0.1.8.md).


## 15 Acabamento pintado propagado — APK 0.1.9

O autor rejeitou o acabamento simplificado da 0.1.8 por não seguir as referências enviadas e autorizou propagar o novo conceito após ver os assets pintados. Esta seção substitui a direção de molduras simplificadas das seções anteriores; não altera as regras do GDD 5.0.

Quatro materiais locais — moldura arqueada, pergaminho, botão dourado e painel de ardósia — foram gerados com imagegen integrado usando os prints como referência. Relevo, filigranas e pequenas gemas fazem parte da arte; nomes, ranks, estados, regras e valores permanecem vivos na UI. A arte da técnica aparece por trás da abertura transparente da moldura. Painéis preservam os cantos e estendem a região central durante a renderização.

A propagação cobre os componentes compartilhados de abertura, heróis, aventura, passagem, combate, leitor, fila, reprodução, ajuda, dicas, opções e relatório; cabeçalho e indicadores da arena recebem o mesmo material. Tipografia de abertura e ações principais usa serif de sistema; regras e indicadores pequenos preservam leitura sem serifa. Desabilitado, selecionado e impacto continuam distintos. Pergaminho fica reservado ao efeito base e às explicações; os centros têm textura discreta e rolagem para texto ampliado.

[Assets e prompts](docs/arte-ui-0.1.9.md) registram os arquivos usados. Capturas reais e limites ficam em [validação 0.1.9](entregas/VALIDACAO-APK-0.1.9.md). As ilustrações provisórias das três técnicas continuam identificadas; esta revisão não adiciona conteúdo de combate.


## 16 Hierarquia, margens e presença — APK 0.1.10

22 de outubro de 2026. A revisão responde aos oito pontos do autor: apenas a ação principal fica dourada; botões crescem; seletores de várias linhas passam a acompanhar o conteúdo; molduras reservam margem; carta preserva proporção, placa de nome medida e estrelas regulares; heróis ganham retratos maiores; dicas são frases sem modal; oponentes passam a pinturas com iluminação e enquadramento mais próximos da arena.

A reprodução reserva espaço estável para título e resumo, com rolagem para detalhes adicionais. A arena não deve saltar ao trocar ataque por apoio. Vencidos têm indicação discreta e deixam de mostrar intenção ativa. A flutuação ociosa foi removida; investida e impacto continuam associados aos eventos confirmados.

[Especificação e prompts](docs/acabamento-ui-0.1.10.md) e [validação](entregas/VALIDACAO-APK-0.1.10.md). A forma modal das dicas das seções anteriores foi substituída; progresso por herói, privacidade e ausência de comandos do motor permanecem.

## 17 Montagem parada e organização do combate — APK 0.1.17

23 de outubro de 2026. Após rejeitar a primeira revisão por descaracterizar o jogo, o autor aprovou gerar o app a partir da prévia que recupera o acabamento pintado. Molduras arqueadas, filigranas, gemas, ardósia, pergaminho e botão dourado continuam sendo os materiais de Solvarra. A organização simplificada não autoriza substituir essas pinturas por painéis lisos.

O canto superior esquerdo exposto da carta recebe o ícone de função. As estrelas de rank são removidas; Bronze, Prata e Ouro ficam na cor do metal da moldura, com texto de rank disponível no leitor e na acessibilidade. Títulos usam Alegreya; regras e indicadores usam Alegreya Sans, empacotadas offline com suas licenças. A inclinação do leque é limitada a três graus para manter os símbolos dentro da faixa exposta ao toque.

O cabeçalho do combate contém um único botão de menu/ajuda. Turno, iniciativa, Combinar, movimento grátis, mão em lista e opções ficam nesse menu. O card separado de movimento grátis e o rótulo “Sua mão · 3 ações disponíveis” saem da tela. Três losangos junto ao botão principal indicam as ações disponíveis. Rhen e Ilsa usam indicadores compactos; cada oponente recebe Vida e intenção abaixo dos pés.

**[Histórico: o rig de 7 recortes foi aposentado na 0.4.0; o lobo é a pintura inteira `sprite_eco_lobo_v2` com ficha visual, brilho e salto de ataque — ver `docs/imersao-inimigos-0.4.md`.]** O Eco-Lobo conserva a anatomia e os pixels da referência estática aprovada: sete recortes independentes, sem esticar partes, com sombra em cada sola. A posição do chão pintado acompanha a altura medida dos pés. A pose de repouso fica imóvel; nova animação de cabeça, patas e cauda exige preparar sobreposições e validar juntas. Investida, recuo e flash continuam ligados a eventos confirmados. Esta seção substitui as indicações anteriores de estrelas, cabeçalho expandido e idle articulado do lobo.

[Origem e montagem](docs/revisao-combate-rig-parado.md) · [validação do app](entregas/VALIDACAO-APK-0.1.17.md). Motor, catálogo, regras e política do bot permanecem os mesmos.

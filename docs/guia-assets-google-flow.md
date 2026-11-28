# Guia de assets com Google Flow — Ressonância 0.3.0

28 de outubro de 2026 · para o autor gerar arte no Google Flow · integração no app é do desenvolvedor

Fonte das decisões visuais: [direcao_de_arte.md](../direcao_de_arte.md) (§1–5, §11), [assets-combate-visual.md](assets-combate-visual.md), [arte-ui-0.1.9.md](arte-ui-0.1.9.md), [retrato-e-alinhamento-0.1.13.md](retrato-e-alinhamento-0.1.13.md), [jornada-0.3.0.md](jornada-0.3.0.md) e `WorldVisualAssets.kt`. Prioridade número 1: **o herói tem de parecer a mesma pessoa em toda imagem**.

Marcas: **D** direção definida, **B** padrão sem validação, **T** hipótese a testar. Valores de pixel e hex abaixo marcados "aprox." saem de leitura das imagens atuais; confirme com conta-gotas na ficha aprovada.

---

## 0. O que foi verificado sobre o Flow (consultado em 28/10/2026)

| Fato | Fonte oficial |
|---|---|
| Criar imagem: abrir projeto, clicar no nome do modelo, escolher **Image**, definir preferências (inclui "Image aspect ratio" e número de saídas), escrever o prompt, opcionalmente adicionar *ingredients*, **Generate**. Também existe o modo **Agent**. | https://support.google.com/flow/answer/16729550 |
| Reutilizar imagens como referência: em uma imagem, **More › Add to Prompt**; versões antigas vão ao projeto por **History › Save to Project**; personagens nomeados entram digitando **@Nome** no prompt. | idem |
| Editar não apaga o original; versões ficam em History/Stack. Há ferramenta **Crop**. | idem |
| Modelos de imagem listados: Nano Banana Pro (padrão no Ultra), Nano Banana 2 Lite (padrão gratuito), Nano Banana 2.1. A caixa de prompt mostra modelo, resolução e custo em créditos. | https://support.google.com/flow/answer/16352836 |
| Ativos da biblioteca podem ser citados com `@`; imagens servem de ingredientes/quadros; geração de imagem gratuita no Flow. | https://blog.google/innovation-and-ai/models-and-research/google-labs/flow-updates-february-2026/ (25/02/2026) |
| Download pela UI: **More › Download** (para vídeo, "escolha o tipo de arquivo"). | https://support.google.com/flow/answer/16935308 |

**Não verificado** (a página oficial não diz; confira na própria tela do Flow antes de planejar): lista de proporções de imagem disponíveis, resolução em pixels da saída, formato do arquivo baixado (PNG/JPG/WebP), limite de imagens de referência por prompt, fundo transparente, upscaling de imagem, termos de uso comercial e marca d'água. Este guia trata consistência como **técnica genérica** (imagem de referência + bloco de prompt fixo + aprovação), sem depender de nenhum desses itens. Não confie em "seed": o Flow não documenta controle de seed.

---

## 1. Princípios

1. **Nada de texto, números, letras, runas legíveis, logotipos ou marcas d'água dentro da imagem.** O app desenha nomes, números, estrelas, rank, moldura e botões como camadas de UI. Todo prompt termina com a linha "sem texto".
2. **Somente designs originais.** Não cite personagens, filmes, jogos, estúdios ou artistas como alvo de estilo. Descreva forma, cor, material e luz. O estilo é o de Solvarra (§4.0).
   > **Aviso (04/11/2026):** as cartas agora remetem a técnicas de anime ([arte-cartas-anime.md](arte-cartas-anime.md)). Isso remete ao **gênero**, nunca a uma obra: descreva o gesto, não a fonte. Nenhum nome de anime, personagem, golpe famoso, estúdio ou artista entra no prompt.
3. **Consistência vale mais que novidade.** Uma imagem "mais bonita" com outro rosto/cabelo/roupa é rejeitada. Variar pose, ângulo, expressão e efeito; nunca figurino, penteado, idade, proporção ou paleta. Variação de rank não muda figurino (`direcao_de_arte.md` §3).
4. **Sem sangue e sem violência gráfica** (tom do GDD). Combate é energia, luz, brasa e cristal.
5. **Provisório x final.** Salve toda geração aprovada com sufixo no nome: `_prov` (usável para teste, ainda pode ser trocada) ou `_final` (ficha de herói aprovada e imagem integrada). O dev mantém `isProvisionalArt = true` até você declarar `_final`. Nada de `_final` sem passar pelo checklist da §7.
6. **Uma imagem = uma função.** Sem moldura de carta, sem painel, sem botão, sem barra de vida na imagem; o app já tem esses materiais.
7. Registre cada aceite: arquivo, prompt usado, imagens de referência, data. Sem registro não há como repetir.

---

## 2. Fichas fixas

Fonte: `direcao_de_arte.md` §2–4, `bg_tavern_heroes.jpg`, `art_rhen_provisorio.png`, sprites de inimigos.

> **Atenção às referências atuais.** Use como referência de herói **`bg_tavern_heroes.jpg`** e **`art_rhen_provisorio.png`** (Rhen ruivo, armadura de cobre e avental; Ilsa de manto petróleo e faixa marfim). **Não use `art_ilsa_source.jpg` como referência de aparência**: nela Rhen tem cabelo castanho escuro e armadura mais pesada, e Ilsa usa manto azul-acinzentado, divergindo da direção de arte. Isso é exatamente a inconsistência que este guia quer eliminar.

### 2.1 Paleta comum (hex, da direção de arte)

Tinta `#202B36` · Névoa `#8297A5` · Marfim `#F4E7C9` · Brasa `#F28A38` · Luz do Elo `#FFD879` · Petróleo `#28575B` · Bronze `#A96C43` · Prata `#B6C7D4` · Ouro `#D8AD4A`. Contorno de todos: marrom muito escuro (aprox. `#2A1A12`).

### 2.2 Rhen Solbrand

| Item | Ficha (D) |
|---|---|
| Silhueta | Firme e angular, ombros largos, ombreiras grandes arredondadas de cobre, postura de peso à frente. |
| Proporção | Jovem adulto, cerca de 7,5 cabeças; cabeça média, queixo marcado, mãos grandes e expressivas. Sem chibi. |
| Cabelo / rosto | Ruivo-cobre curto e revolto (aprox. `#A8481F`), pele clara aquecida (aprox. `#E2B48F`), sobrancelhas grossas e baixas, olhos verde-acinzentados, expressão impulsiva. |
| Figurino | Gibão de couro marrom (aprox. `#6B4326`) sob armadura de **cobre** (aprox. `#B5673A`) e aço escurecido (aprox. `#3A3F46`): duas ombreiras, braçadeiras, cinto largo; **avental longo de ferreiro, do peito aos joelhos**, com bolso no peito (peça-assinatura); braçadeira de aço no antebraço esquerdo e de couro no direito. |
| Arma / elemento | Espada larga de lâmina reta com guarda de cobre; fogo laranja `#F28A38` com núcleo amarelo `#FFD879` **concentrado na lâmina**; fagulhas curtas, cunhas e arcos de corte. |
| Expressões | Determinado (base), irritado/impulsivo, surpreso, sorriso confiante de lado, esforço. |
| Nunca mudar | Cabelo ruivo curto; avental de ferreiro; ombreiras de cobre; fogo só na lâmina (não no corpo); sem capa, sem elmo, sem cicatriz nova, sem barba. |

**Bloco PT (copiar e colar):**
> Rhen Solbrand, jovem guerreiro de cerca de 22 anos, ombros largos e silhueta angular, cabelo ruivo-cobre curto e revolto, pele clara, sobrancelhas grossas, olhos verde-acinzentados, expressão determinada e impulsiva. Gibão de couro marrom sob armadura de cobre e aço escurecido com duas ombreiras grandes arredondadas, braçadeiras e cinto largo, e um avental longo de ferreiro, do peito aos joelhos, com bolso no peito; braçadeira de aço no antebraço esquerdo e de couro no direito. Espada larga reta com guarda de cobre; fogo laranja com núcleo amarelo claro somente na lâmina. Sem capa, sem elmo, sem barba.

**Bloco EN:**
> Rhen Solbrand, a young warrior around 22, broad shoulders and angular silhouette, short messy copper-red hair, fair skin, thick low eyebrows, grey-green eyes, determined impulsive expression. Brown leather jerkin under copper and darkened-steel armor with two large rounded pauldrons, vambraces and a wide belt, plus a long blacksmith apron from chest to knees with a chest pocket; steel vambrace on the left forearm, leather bracer on the right. Straight broadsword with a copper guard; orange fire with a pale yellow core on the blade only. No cape, no helmet, no beard.

### 2.3 Ilsa Marévia

| Item | Ficha (D) |
|---|---|
| Silhueta | Alongada e fluida, manto longo até os joelhos, ombros estreitos; um pouco mais baixa que Rhen (cerca de 92–95%, confirmar na ficha). |
| Proporção | Jovem adulta, cerca de 8 cabeças; mãos finas, gesto conduz o olhar. Sem chibi. |
| Cabelo / rosto | Castanho muito escuro (aprox. `#3A2418`), **trançado**; pele morena (aprox. `#A9704B`); olhos escuros, expressão atenta e calma. |
| Figurino | Manto/casaco longo **petróleo** `#28575B` com painel frontal **marfim** `#F4E7C9`, acabamento **dourado** `#D8AD4A` e **motivo de losango** (peça-assinatura); cinto com bolsas pequenas. |
| Elemento | Fios, órbitas e círculos abertos de luz marfim e dourada (`#FFD879`). Cores frias (azul-cristal, gelo) **só no efeito** da carta, nunca na roupa. |
| Expressões | Atenta (base), calma e concentrada, preocupada, sorriso discreto, determinação serena. |
| Nunca mudar | Trança; manto petróleo com marfim e losango dourado; pele morena; efeito de luz sempre dourado-marfim (exceto gelo/cristal nas cartas de gelo); sem chapéu, sem cajado, sem cabelo solto. |

**Bloco PT:**
> Ilsa Marévia, jovem maga de cerca de 21 anos, silhueta alongada, pele morena, cabelo castanho muito escuro em uma trança longa, olhos escuros, expressão atenta e calma. Manto longo petróleo com painel frontal marfim, acabamento dourado e um motivo de losango dourado, cinto com bolsas pequenas. Mãos finas conduzindo fios e órbitas de luz marfim e dourada. Sem chapéu, sem cajado, sem cabelo solto.

**Bloco EN:**
> Ilsa Marévia, a young mage around 21, elongated silhouette, brown skin, very dark brown hair in one long braid, dark eyes, attentive calm expression. Long deep teal-green (petrol) coat with an ivory front panel, gold trim and a gold diamond motif, belt with small pouches. Slender hands guiding threads and orbits of ivory-gold light. No hat, no staff, no loose hair.

### 2.4 Kael, Portador da Lasca (chefe do ato 5)

Sprite de referência: `sprite_kael_v2.png`.
- **Silhueta:** colosso blindado, ombreiras gigantes, capa rasgada comprida, espada grande apoiada à frente; leitura em preto contra fundo claro.
- **Paleta:** ferro negro (aprox. `#2A2530`), capa bordô rasgada (aprox. `#5A1F2A`), brasa nos recortes e fissuras `#F28A38`, olhos/visor `#E8602C`.
- **Peças:** elmo fechado com espinhos/coroa, gorjal, capa esfarrapada, espada de lâmina escura com fissuras de brasa.
- **Expressão:** nenhuma (elmo fechado); a ameaça vem da postura. **Nunca mudar:** elmo fechado com espinhos, capa bordô rasgada, espada de brasa, sem rosto visível.
- **PT:** Kael, cavaleiro colossal de armadura de ferro negro com ombreiras enormes, elmo fechado espinhoso com olhos incandescentes laranja, capa bordô rasgada, grande espada escura com fissuras de brasa; postura pesada e ameaçadora; sem sangue.
- **EN:** Kael, a colossal knight in black iron armor with huge pauldrons, spiked closed helmet with glowing orange eyes, torn burgundy cape, large dark greatsword with ember cracks; heavy menacing stance; no blood.

### 2.5 Eco-Lobo

Sprite de referência: `sprite_eco_lobo_v2.png`.
- **Silhueta:** lobo grande em marcha de caça, cabeça baixa, cauda longa em curva, quatro patas visíveis.
- **Paleta:** pelo carvão `#2B2B30` a cinza `#4A4A52`; fissuras de lava `#F28A38` com núcleo `#FFD879`; olhos e presas incandescentes.
- **Nunca mudar:** pelo cinza-carvão rachado com veios de brasa; olhos laranja; ausência de sangue.
- **PT:** lobo grande de cinzas, pelo carvão com fissuras de lava laranja pelo corpo, olhos e presas incandescentes, postura de caça com cabeça baixa, cauda longa curva, quatro patas visíveis.
- **EN:** large ash wolf, charcoal fur cracked with glowing orange lava fissures across the body, glowing eyes and fangs, stalking pose head low, long curved tail, all four paws visible.

### 2.6 Sentinela (e Sentinela Ancestral, elite do ato 4)

Sprite de referência: `sprite_sentinela_v2.png`.
- **Silhueta:** golem humanoide largo e quadrado, elmo com dois chifres, martelo numa mão, escudo de pedra na outra.
- **Paleta:** pedra azul-acinzentada (aprox. `#7C93A8`), placas de bronze (aprox. `#B5773A`), veios `#F28A38` com núcleo `#FFD879`.
- **Nunca mudar:** elmo com chifres, escudo de pedra com sulcos geométricos, martelo, veios de brasa entre as placas.
- **Ancestral (mesma ficha, mais velha):** maior (cerca de +15% de altura), placas de bronze mais oxidadas e mais numerosas, chifre quebrado, veios mais densos e um núcleo mais brilhante no peito, musgo seco e sulcos abstratos (não legíveis) na pedra. Silhueta idêntica à da Sentinela comum para o jogador reconhecer a família.
- **PT:** golem guardião de pedra azul-acinzentada e placas de bronze, elmo com dois chifres, martelo grande e escudo de pedra com sulcos geométricos, veios de brasa laranja entre as placas, postura de três quartos.
- **EN:** stone guardian golem of blue-grey rock and bronze plates, two-horned helmet, large hammer and a stone shield with geometric grooves, glowing orange ember veins between the plates, three-quarter stance.

---

## 3. Fluxo para padronizar o herói

1. **Folha de modelo (uma por herói), neutra.** Fundo liso cinza-claro `#D9D9D9`, luz difusa, sem cenário. Gerar com o bloco PT/EN da ficha e a referência `bg_tavern_heroes.jpg` (+ `art_rhen_provisorio.png` para Rhen). Pedir **uma imagem por vista**, não tudo numa prancha, porque modelos de imagem erram menos com uma figura por vez:
   - corpo inteiro: **frente**, **3/4**, **costas** (mesma altura, mesma luz);
   - rosto: neutro + 4 expressões da ficha;
   - detalhe: mão com a arma/efeito; amostra de roupa (peça-assinatura).
2. **Aprovar** com o checklist da §7 e salvar no projeto do Flow (Save to Project). Dar nome claro ao ativo (`rhen_ref_frente`, `rhen_ref_3q`, `rhen_ref_costas`, ...).
3. **Gerar sempre a partir da folha.** Em cada prompt: anexar 2–3 vistas aprovadas (via Add to Prompt ou `@nome`, verificado na §0) **e** colar o bloco do personagem **sem alterar uma palavra**. O estilo vem do bloco de estilo da §4.0, também fixo.
4. **Mudar uma coisa por vez** (pose *ou* ângulo *ou* cenário). Mudanças em cascata derivam o rosto.
5. **Iterar por edição, não por regeneração.** Se a imagem está 90% certa, edite/refaça só o trecho errado (o Flow guarda o original no History). Regenerar do zero joga fora a consistência.
6. **Deriva em cadeia:** nunca use uma imagem gerada como única referência da próxima. Volte sempre à folha aprovada; imagens derivadas acumulam erro.
7. **Dupla na mesma cena** (Rhen + Ilsa): anexar as duas folhas. Se um dos dois sair fora do modelo, gerar a cena com cada um separadamente e juntar localmente, ou reservar a dupla só para a abertura/tela inicial.
8. **Congelar:** quando a folha estiver aprovada, copie as imagens e os prompts para `assets-staging/herois/<nome>/` e marque `_final`. A folha só muda por decisão registrada.

### Rejeite a imagem se (off-model)

- cabelo de outra cor/comprimento (Rhen não ruivo; Ilsa sem trança ou cabelo solto);
- Rhen sem avental ou sem ombreiras de cobre; fogo no corpo em vez de só na lâmina;
- Ilsa sem losango dourado, manto fora do petróleo/marfim, pele clara demais;
- idade, rosto ou proporção diferentes (mais infantil/chibi, mais velho, traços novos);
- contorno fino/fotorrealista ou textura de foto; estilo diferente do bloco da §4.0;
- mãos com dedos a mais/menos, arma com guarda diferente;
- texto, runa legível, logotipo ou marca d'água em qualquer ponto;
- elemento em cima das áreas reservadas da UI (§4/§5).

---

## 4. Prompts-base por tipo de asset

### 4.0 Bloco de estilo (colar em TODO prompt)

**PT:**
> Ilustração de fantasia medieval estilizada, pintada à mão, jovens adultos com anatomia estilizada e rostos legíveis (sem proporções chibi). Contornos marrom muito escuros, mais grossos na silhueta e finos nos detalhes internos. Cor base, sombra e luz localizada, sombras em massas simples de borda definida; gradientes suaves somente na atmosfera e na emissão de magia. Metal desenhado, couro fosco, tecido em dobras amplas, texturas discretas sem ruído fotográfico. Paleta quente de Solvarra: âmbar e brasa laranja `#F28A38`, magia dourada `#FFD879`, névoa azul-acinzentada `#8297A5`, marfim `#F4E7C9`. Um gesto principal e um foco luminoso; fundo com menos contraste que rosto, mãos e arma. Sem sangue. **Sem texto, sem letras, sem números, sem logotipo, sem marca d'água, sem moldura, sem interface.**

**EN:**
> Stylized medieval fantasy hand-painted illustration, young adults with stylized anatomy and readable faces (no chibi proportions). Very dark brown outlines, thicker on the silhouette and thinner on inner details. Flat base color, localized light and crisp-edged simple shadow shapes; soft gradients only in atmosphere and magic glow. Drawn metal, matte leather, broad cloth folds, subtle textures with no photographic noise. Warm palette: amber and ember orange #F28A38, golden magic #FFD879, blue-grey mist #8297A5, ivory #F4E7C9. One main gesture and one luminous focus; background lower in contrast than face, hands and weapon. No blood. **No text, no letters, no numbers, no logos, no watermark, no frame, no UI.**

### 4.1 Ilustração de carta

> **Vigente para cartas (04/11/2026):** gestos, enquadramento e prompts prontos das 29 cartas estão em [arte-cartas-anime.md](arte-cartas-anime.md). As specs desta seção (janela, área segura, zonas, leitura na mão) continuam valendo. O template e o briefing abaixo ficam como histórico do lote 0.3.1.

**Como o app usa (`GameCardFace`):** carta 2:3; a arte é desenhada numa janela de **91% × 78%** da face (proporção **7:9**, ≈ 0,78), deslocada 4,5%/4,5%, com `ContentScale.Crop` e **alinhamento superior**; a moldura pintada cobre as bordas. Abertura visível útil: cerca de 82% da largura × 70% da altura, com **arco arredondado no topo** (cantos superiores cortados) e a placa do nome começando em ~78% da altura da face.

| Parâmetro | Valor |
|---|---|
| Proporção de geração | **3:4 retrato** (a mais próxima de 7:9 que costuma existir; confirme na lista do Flow). O app apara cerca de 4% da base. |
| Entrega | **840 × 1080 px** (7:9). Hoje as artes têm 276 × 288 px e ficam borradas na carta ampliada. |
| Área segura (assunto) | Dentro de **x 12–88%** e **y 8–82%** da imagem. Cantos superiores (~10% cada) livres: o arco corta. |
| Zonas quietas | Canto superior esquerdo (~18% × 15%): o ícone de função fica ali. Base 82–100%: coberta pela moldura/placa, sem detalhe importante. |
| Composição | **Plano americano ou corpo inteiro em escorço**, com rosto legível (cabeça com cerca de 10% da altura ou mais, B); o corpo conta o golpe ([arte-cartas-anime.md](arte-cartas-anime.md) §3); **um foco luminoso**; fundo reduzido a 2–3 massas de cor frias. Substitui "busto, mãos ou arma em primeiro plano" desde 04/11/2026. |
| Reuso | Mesma imagem nos 3 ranks; Pontes: mesma imagem nos dois decks, composição neutra de mãos/energia. |
| **Leitura na mão** | Na mão, as cartas se sobrepõem da esquerda para a direita: de cada carta só fica visível a **metade esquerda** (~45%). Ponha rosto, gesto e o foco do efeito **nos 60% da esquerda**; a direita pode ter fundo ou o rastro do efeito. (Lição do lote 1: Lança de Cristal com a Ilsa na borda direita ficaria escondida.) |
| **Proporção no Flow** | Escolha **3:4** (ou a mais próxima) nas preferências antes de gerar; o lote 1 saiu em 9:16 (1536 × 2752) e o recorte para 7:9 jogou fora 28% da altura. |

**Template (PT):**
> [Bloco de estilo]. Ilustração de carta, retrato 3:4, [ENQUADRAMENTO: busto de Rhen / mãos de Ilsa / arma], [GESTO E EFEITO DA CARTA]. Assunto centralizado no terço superior-médio; canto superior esquerdo e os cantos superiores livres e escuros; metade inferior com menos detalhe. Fundo frio simples em duas ou três massas. Personagem fiel às imagens de referência anexadas. Sem texto, sem moldura.

**Template (EN):**
> [Style block]. Card illustration, 3:4 portrait, [FRAMING: bust of Rhen / Ilsa's hands / weapon], [GESTURE AND EFFECT]. Subject centered in the upper-middle; top-left corner and both top corners empty and dark; lower half lower in detail. Simple cool background in two or three color masses. Character faithful to the attached reference images. No text, no frame.

**As 6 cartas novas (briefing de gesto; prompts completos = template + linha):**

| Carta | Dono | Gesto e efeito (D) | Observação visual |
|---|---|---|---|
| Lâmina Ascendente | Rhen | Corte de baixo para cima, arco laranja subindo e uma onda menor atrás | Diagonal ascendente; rosto determinado visível |
| Brado Rubro | Rhen | Rhen grita/ergue a espada, aura brasa-avermelhada protegendo a ele e um aliado ao fundo | Guarda: forma de escudo de brasa translúcido, sem texto |
| Lança de Cristal | Ilsa | Ilsa lança uma haste de cristal azul-gelo que atravessa um escudo quebrado | Cristal azul só no efeito; roupa mantém petróleo/marfim |
| Nevasca Fina | Ilsa | Mãos abertas espalhando flocos e fios de gelo em área larga | Muitos pontos pequenos, mas um só foco nas mãos |
| Geada Protetora | Ilsa | Ilsa cobre uma silhueta aliada com um véu de geada facetado | Mão e rosto visíveis; escudo claro e translúcido |
| Corte Solar (refazer, opcional) | Rhen | Corte diagonal, busto, arco laranja | Já existe em 276×288; refazer em 840×1080 por consistência |

### 4.2 Fundos dos 5 atos (retrato 9:16)

**Como o app usa:** `ContentScale.Crop` na tela inteira. Em telefones compridos (cerca de 20:9) a tela mostra só **~80% da largura** da imagem 9:16: o assunto vai no centro. Em combate, inimigos ficam no meio-alto, os cartões/mão ocupam a faixa inferior e o HUD fica no topo; na cena narrada, as **opções ocupam os 46% inferiores** sobre um degradê escuro. Tela inicial usa o fundo a 65% de opacidade com botões por cima.

| Zona (altura da imagem) | Conteúdo |
|---|---|
| 0–12% | Céu/teto limpo e calmo (HUD, selos, títulos) |
| 12–55% | **Área focal** do cenário e, no combate, dos inimigos: contraste moderado, sem pontos brilhantes concorrendo |
| 55–62% | Linha do chão onde pisam os sprites (superfície plana e legível) |
| 62–100% | Primeiro plano escuro, simples, sem detalhe fino: será coberto por mão, botões e degradê |
| Laterais (10% de cada lado) | Podem ser cortadas: nada essencial |

Cenário **vazio**: sem personagens, sem criaturas, sem texto. Três planos: perto escuro, ação em contraste moderado, distância fria com névoa.

**Comum (PT):** [Bloco de estilo]. Cenário vertical 9:16 vazio, três planos (primeiro plano escuro e simples, área central iluminada com chão plano a ~58% da altura, distância fria com névoa). Topo calmo e limpo. Centro-baixo com pouco detalhe. Sem personagens, sem criaturas, sem texto.

**Comum (EN):** [Style block]. Empty vertical 9:16 environment, three planes (dark simple foreground, lit central action area with a flat ground line at ~58% of the height, cold hazy distance). Calm clean top. Low detail in the lower-center. No characters, no creatures, no text.

| Ato | Cena | Linha específica (adicionar ao comum) | Existente reaproveitável (provisório) |
|---|---|---|---|
| 1 | Taverna do Elo | Entrada de taverna de madeira e pedra clara ao entardecer, janelas âmbar acesas, torre com sino rachado à distância, rua de pedra com névoa baixa. | `bg_vila_combat.jpg`; `bg_tavern_heroes.jpg` tem os heróis embutidos, não serve como cenário vazio |
| 2 | Estrada das Brasas | Estrada de terra entre colinas, braseiros e brasas flutuando, pântano raso ao lado, céu laranja-fumaça, carroça abandonada ao fundo. | nenhum |
| 3 | Acampamento | Clareira com fogueira central apagada em brasas, tendas simples, lanternas, árvores escuras, luz quente e calma; sensação de descanso. | nenhum |
| 4 | Ruínas da Sentinela | Ruínas de pedra e bronze com monólitos rachados, fissuras de brasa no chão, estátua guardiã quebrada ao fundo, vale cinzento. | `bg_rastros_combat.jpg` (Ruínas da Lasca) |
| 5 | Portão de Cinzas | Portão em ruínas diante de plateia de pedra, brasa no céu violeta-laranja, espaço central grande para o chefe. | `bg_kael_arena_v2.png` |

### 4.3 Mapa da jornada de Solvarra

Tela 9:16 com o caminho serpenteando **de baixo para cima**; os 5 atos são lugares reconhecíveis. **Sem texto**: o app põe marcadores, nomes e estado (concluído / atual / bloqueado).

| Ato | Posição aproximada do marcador (x, y da imagem) | Lugar a desenhar |
|---|---|---|
| 1 | 30%, 86% | Vila com taverna e torre do sino rachado |
| 2 | 68%, 68% | Estrada com brasas e pântano |
| 3 | 32%, 50% | Clareira com fogueira e tendas |
| 4 | 66%, 32% | Ruínas com guardião de pedra |
| 5 | 50%, 13% | Portão de cinzas sob céu rubro |

**PT:** [Bloco de estilo]. Mapa ilustrado vertical 9:16 do mundo de Solvarra visto de cima em perspectiva suave, um único caminho de terra serpenteando de baixo para cima ligando cinco lugares distintos, na ordem: vila com taverna de telhado marrom e torre com sino rachado; estrada com brasas e pântano; clareira com fogueira e tendas; ruínas de pedra e bronze com um guardião de pedra; portão em ruínas sob céu laranja-violeta. Pergaminho/terreno em tons quentes, névoa fria nas bordas. Deixar 8% de margem limpa em todos os lados e áreas planas ao redor de cada lugar para marcadores. Sem texto, sem letras, sem rosa dos ventos, sem legendas, sem personagens.

**EN:** [Style block]. Vertical 9:16 illustrated map of the world of Solvarra in a soft top-down perspective, one winding dirt path from bottom to top linking five distinct places in order: village with a brown-roofed tavern and a tower with a cracked bell; road with embers and a shallow swamp; clearing with a campfire and tents; stone-and-bronze ruins with a stone guardian; ruined gate under an orange-violet sky. Warm terrain tones, cold mist at the edges. Keep an 8% clean margin on all sides and flat open areas around each place for UI markers. No text, no letters, no compass rose, no labels, no characters.

### 4.4 Sprites de inimigos

**Como o app usa:** `ContentScale.Fit`, alinhado ao **centro da base**; pivô de animação no pé; o app aplica respiração, avanço e tingimento de impacto. O sprite precisa ser **uma peça única limpa**, pés/patas visíveis, margem de segurança de cerca de 6% em todos os lados.

| Parâmetro | Valor |
|---|---|
| Proporção | 2:3 retrato (inimigo em pé) ou 3:4 (lobo/quadrúpede) |
| Fundo | **Cor chapada #00FF00** (verde puro), sem sombra no chão, sem gradiente, sem cenário. O Flow não documenta fundo transparente; o desenvolvedor recorta o verde e confere alfa real. Para heróis (Ilsa tem manto verde-petróleo) e para qualquer criatura com verde na paleta (ex.: bronze oxidado da Sentinela Ancestral), use magenta `#FF00FF`. |
| Pose | Três quartos, corpo inteiro, **membros e arma separados da silhueta do corpo** (não cruzar espada/braço sobre o torso) para facilitar rig; mãos, patas e cauda inteiras dentro do quadro. |
| Luz | Neutra, vinda do alto-esquerda; sombras de pintura sobre o corpo, sem sombra projetada. |

**Template (PT):** [Bloco de estilo, sem a frase de cenário]. Sprite de jogo de **[INIMIGO, ficha §2]**, corpo inteiro em três quartos, pose neutra de espera, todos os membros e a arma visíveis e separados, margem de segurança em todos os lados. Fundo verde chapado #00FF00 uniforme, sem chão, sem sombra projetada, sem cenário. Sem texto.

**Template (EN):** [Style block, minus scenery]. Game sprite of **[ENEMY, sheet §2]**, full body three-quarter view, neutral idle pose, all limbs and the weapon visible and separated from the torso silhouette, safe margin on all sides. Uniform flat #00FF00 green background, no floor, no cast shadow, no scenery. No text.

**Peças para animação (opcional, só se for rigar como o Eco-Lobo `eco_wolf_rig_*`):** gerar a mesma criatura "desmontada" num fundo chapado (corpo, cabeça, cada perna, cauda, mandíbula), cada peça inteira e sem sobreposição, a partir do sprite aprovado como referência; não é necessário para a Sentinela Ancestral na 0.3.0 (usa animação em bloco como os outros inimigos).

### 4.5 Fundo da tela inicial

**Como o app usa:** `bg_tavern_heroes.jpg` (1536 × 2752) em tela cheia, 65% de opacidade, botões em coluna por cima, sem rolagem.

**Composição:** dupla Rhen + Ilsa na entrada da Taverna do Elo, **ocupando a faixa 22–58% da altura**, centrada; **0–18%** livre para título e saldo; **60–100%** calmo e escuro (botões Continuar, Nova jornada, Coleção e loja, Diário, Mais). Luz de entardecer âmbar, janelas acesas, torre com sino rachado atrás.

**PT:** [Bloco de estilo] + [Bloco PT de Rhen] + [Bloco PT de Ilsa]. Cena vertical 9:16: os dois heróis lado a lado na entrada da Taverna do Elo ao entardecer, olhando para o horizonte, Rhen à direita com a espada flamejante abaixada, Ilsa à esquerda conduzindo um fio de luz dourada. Torre com sino rachado ao fundo. Heróis na faixa central (22–58% da altura), topo limpo, terço inferior escuro e simples (degrau de pedra e sombra). Sem texto.

**EN:** [Style block] + [Rhen EN block] + [Ilsa EN block]. Vertical 9:16 scene: both heroes side by side at the entrance of the Tavern of the Link at dusk, looking at the horizon, Rhen on the right with the flaming sword lowered, Ilsa on the left guiding a thread of golden light. Tower with a cracked bell behind. Heroes in the central band (22–58% of the height), clean top, dark simple bottom third (stone step and shadow). No text.

### 4.6 Como pedir um prompt (autor → Claude)

Fluxo combinado: você envia a imagem-base, o Claude inspeciona e escreve o prompt pronto para colar no Flow. Você cola no Flow, anexa as mesmas imagens de referência e devolve o resultado para aprovação (§7).

**O que enviar em cada pedido (modelo de mensagem):**

```
Tipo: carta | fundo de ato | mapa | sprite de inimigo | tela inicial | folha de herói
Alvo: nome da carta, número/nome do ato, nome do inimigo (ex.: "carta Lâmina Ascendente", "ato 3 Acampamento")
Referência(s): imagem-base anexada (e quais herói/inimigo ela representa; indicar se é a folha aprovada)
Manter: o que não pode mudar (ex.: "avental e cabelo do Rhen", "mesma luz da imagem anexada")
Mudar: o que deve ser diferente (pose, ângulo, cenário, efeito)
Estado: provisório (_prov) ou final (_final)
Idioma do prompt: EN (padrão) ou PT
```

**O que o Claude faz antes de escrever:** olha a imagem anexada e compara com a ficha da §2; avisa se a referência está fora do modelo (ex.: `art_ilsa_source.jpg`) e pede outra; descreve o que vê (cor real do cabelo, peças, luz) para preencher os campos; devolve **um prompt EN + o equivalente PT**, a lista de imagens a anexar no Flow e as zonas de segurança do tipo pedido. O Claude não consegue abrir o Flow nem enviar nada para ele, e não garante que o resultado saia fiel: a aprovação continua sendo sua, pelo checklist.

**Campos dos templates** (o Claude preenche; a parte fixa nunca é reescrita):

| Campo | Conteúdo | Fixo ou variável |
|---|---|---|
| `{estilo}` | Bloco de estilo da §4.0 | Fixo |
| `{personagem}` | Bloco do personagem da §2 (Rhen, Ilsa, Kael, Eco-Lobo, Sentinela), palavra por palavra | **Fixo** |
| `{ação}` | Gesto, pose e efeito; uma ação só | Variável |
| `{cenário}` | Lugar, hora, clima; para carta, 2–3 massas de cor | Variável |
| `{enquadramento}` | Plano (busto, corpo inteiro, mãos), ângulo e zonas livres da §4 | Variável (zonas fixas por tipo) |
| `{paleta}` | Cores dominantes do momento, sempre dentro da §2.1; efeito frio só nas cartas de gelo | Variável (limitada) |
| `{referência}` | "Fiel às imagens anexadas: {o que copiar}" | Variável |
| `{fecho}` | "Sem texto, sem letras, sem números, sem logotipo, sem marca d'água, sem moldura, sem interface." | Fixo |

**Templates (EN, para colar no Flow depois de preenchidos):**

*Carta*
> {estilo} Card illustration, 3:4 portrait. Character: {personagem}. Action: {ação}. Framing: {enquadramento}; subject inside the central 76% width and between 8% and 82% height; both top corners and the top-left corner empty and dark; lower 18% low in detail. Background: {cenário}, two or three cool color masses. Palette: {paleta}. Reference: faithful to the attached images, {referência}. {fecho}

*Fundo de ato*
> {estilo} Empty vertical 9:16 environment, no characters, no creatures. Setting: {cenário}. Three planes: dark simple foreground, lit central action area, cold hazy distance; flat ground line at about 58% of the height; calm clean top 12%; low detail below 62%; nothing essential in the outer 10% of each side. Palette: {paleta}. Reference: {referência}. {fecho}

*Mapa*
> {estilo} Vertical 9:16 illustrated map of {cenário}, soft top-down perspective, one winding path from bottom to top linking the five places in order: {lista dos 5 lugares com a descrição da §4.3}. Keep an 8% clean margin and flat open ground around each place for UI markers. Palette: {paleta}. {fecho} No compass rose, no labels, no characters.

*Sprite de inimigo*
> {estilo} Game sprite of {personagem}. Pose: {ação}, full body three-quarter view, all limbs and the weapon visible and separated from the torso silhouette, about 6% safe margin on all sides. Framing: {enquadramento}. Uniform flat #00FF00 green background, no floor, no cast shadow, no scenery. Palette: {paleta}. Reference: {referência}. {fecho}

*Tela inicial*
> {estilo} Vertical 9:16 key art. Characters: {personagem Rhen} and {personagem Ilsa}. Action: {ação}. Setting: {cenário}. Framing: heroes in the central band between 22% and 58% of the height, clean top 18%, dark simple lower third. Palette: {paleta}. Reference: {referência}. {fecho}

*Folha de herói (uma vista por geração)*
> {estilo} Character reference sheet view of {personagem}: {vista: front / three-quarter / back / face expression X / hand and weapon / costume swatch}, full body in a neutral standing pose unless a close-up is requested, plain flat light-grey #D9D9D9 background, even diffuse light, no scenery, no props beyond the weapon. Reference: {referência}. {fecho}

**Regra de ouro:** se a mensagem do autor mudar o rosto, o cabelo, o figurino ou a paleta de um herói, o Claude **não aplica** e pergunta (a ficha só muda por decisão registrada, §3.8). Se faltar a imagem-base, o Claude pede antes de escrever o prompt.

---

## 5. Especificação técnica de entrega

| Tipo | Proporção | Entregar (px) | Formato | Peso alvo | Estado atual (referência) | Nome |
|---|---|---|---|---|---|---|
| Ilustração de carta | 7:9 (aceita 3:4) | 840 × 1080 | **PNG** (ou WebP sem perdas) | ≤ 700 KB | 276 × 288 (`art_corte_solar.png`), `art_impacto_alvorecer.png` 1024 × 1536 (2,8 MB) | `art_<habilidade>.png` |
| Retrato de herói | 2:3 | 1024 × 1536 | PNG ou JPG q90 | ≤ 900 KB | `art_rhen_provisorio.png` 645 × 688; `art_ilsa_source.jpg` 768 × 1376 | `art_<heroi>_retrato.png` |
| Fundo de ato / mapa / tela inicial | 9:16 | **1080 × 1920** | **JPG q82–88** (ou WebP) | ≤ 600 KB (mapa e início ≤ 900 KB) | combate 768 × 1376 JPG (0,8–0,9 MB); `bg_kael_arena_v2.png` 864 × 1821 PNG (2,3 MB); `bg_tavern_heroes.jpg` 1536 × 2752 (**2,6 MB**) | `bg_<lugar>.jpg` |
| Sprite de inimigo | 2:3 ou 3:4 | 1024 × 1536 (alfa final) | **PNG com alfa** (dev recorta o verde) | ≤ 2 MB | `sprite_*_v2.png` 1024–1142 × 1378–1536, 1,7–2,2 MB | `sprite_<inimigo>.png` |
| Folha de modelo de herói | por vista | 1024 × 1536 | PNG | n/a (não vai no APK) | n/a | `ref_<heroi>_<vista>.png` |

- **Não entregar em 4K nem em tamanho gigante.** Todos os recursos vão dentro do APK; 5 fundos a 2,7 MB cada já pesam 13 MB. Recomende-se **comprimir** os fundos: o `bg_tavern_heroes.jpg` de 2,6 MB deve cair para ≈ 700–900 KB em 1080 × 1920 JPG q85 sem diferença visível em tela de telefone. Sprites têm alfa e ficam em PNG; reduzir paleta (quantização) só com aprovação visual.
- Se o Flow baixar numa proporção/pixel diferente, **entregue como saiu**, sem esticar nem reduzir por conta própria; o dev recorta e redimensiona preservando a geometria (como em `ArtCrop`, `retrato-e-alinhamento-0.1.13.md`). Não gere "só uma parte" para recortar depois: gere a imagem completa.
- **Nomes** (minúsculas, `a–z`, `0–9`, `_`; exigência do Android, igual aos drawables atuais): `art_lamina_ascendente.png`, `art_brado_rubro.png`, `art_lanca_cristal.png`, `art_nevasca_fina.png`, `art_geada_protetora.png`, `bg_ato1_taverna.jpg`, `bg_ato2_estrada_brasas.jpg`, `bg_ato3_acampamento.jpg`, `bg_ato4_ruinas_sentinela.jpg`, `bg_ato5_portao_cinzas.jpg`, `bg_mapa_solvarra.jpg`, `sprite_sentinela_ancestral.png`, `bg_inicio_taverna.jpg`. Versões: `_v2`, `_v3` no fim se refizer; `_prov`/`_final` só na pasta de staging (§1.5).
- **Onde soltar (sugestão, não existe ainda):** `assets-staging/` na raiz do projeto, fora de `android/`:
  `assets-staging/herois/rhen/`, `.../ilsa/` (folhas e prompts), `assets-staging/cartas/`, `assets-staging/fundos/`, `assets-staging/inimigos/`, mais `assets-staging/REGISTRO.md` (arquivo, prompt, referências, data, `_prov`/`_final`).
- **Fluxo com o desenvolvedor:** você entrega em `assets-staging/` e avisa; o dev converte/comprime, copia para `res/drawable-nodpi/`, liga em `WorldVisualAssets.kt`, confere a imagem na carta/tela no Android e **só vira `isProvisionalArt` para `false` quando você marcar `_final`**. Você não edita `android/`.
- **Direitos:** guarde o prompt e as referências de cada imagem e confira nos termos do Flow se o uso comercial e a marca d'água permitem distribuição (não verificado aqui). Não é bloqueio para o protótipo local.

---

## 6. Ordem de geração para a 0.3.0

| # | O quê | Por quê | Estado |
|---|---|---|---|
| 1 | **Folhas de modelo de Rhen e Ilsa** (frente, 3/4, costas, 5 expressões, mão/arma, roupa) | Desbloqueia tudo; sem elas, cada carta nasce com um herói diferente. Fazer, aprovar e congelar antes de qualquer outra coisa. | Feito (aprovadas e usadas como referência) |
| 2 | **6 ilustrações de cartas** (Lâmina Ascendente, Brado Rubro, Lança de Cristal, Nevasca Fina, Geada Protetora + Corte Solar em alta) | Aparecem em toda luta e na loja; hoje são provisórias ou 276 × 288. Usam os heróis, então ganham mais com a ficha. Entregue 1 por herói para teste de consistência antes de fazer o resto. | Feito na 0.3.1 (6 cartas novas) |
| 3 | **Fundos dos atos 2, 3 e 4** | Não têm arte própria; atos 1 e 5 reaproveitam `bg_vila_combat`, `bg_kael_arena_v2` e o ato 4 pode usar `bg_rastros_combat` provisoriamente. Cada ato novo é visto por quem joga a jornada inteira. | Feito na 0.3.3 (1080×1920 JPG, cena, mercador e luta do ato) |
| 4 | **Sentinela Ancestral** (sprite + retrato) | Só um inimigo novo; gerar **a partir do sprite da Sentinela** como referência (§2.6) para manter a família. Provisório aceitável: Sentinela atual até a arte ficar pronta. | Sprite feito na 0.3.3 (952×1536, fundo magenta removido); o retrato do app é um recorte do sprite, sem imagem separada |
| 5 | **Mapa de Solvarra** | Dá sentido de jornada, mas a jornada funciona com a tela de cena atual; depende de a UI do mapa existir. | Pendente (próximo) |
| 6 | **Fundos dos atos 1 e 5 refeitos** + **tela inicial comprimida/refeita** | Consistência visual do conjunto e redução de peso (`bg_tavern_heroes.jpg` 2,6 MB). Não bloqueiam a 0.3.0. | Pendente |
| 7 | Retratos de herói (2:3) para seleção/avatar | Hoje há recortes provisórios; fazer depois das fichas, com o rosto bem visível no terço superior. | Feito na 0.3.2 (retratos 2:3 de Rhen e Ilsa) |

**Estado em 28/10/2026 (0.3.3):** folhas de modelo, as 13 ilustrações de carta, os retratos dos dois heróis, os **fundos dos atos 2, 3 e 4** (`bg_ato2_estrada_brasas.jpg`, `bg_ato3_acampamento.jpg`, `bg_ato4_ruinas_sentinela.jpg`) e o **sprite da Sentinela Ancestral** (`sprite_sentinela_ancestral.png`) estão prontos e no app. Toda arte de herói vem das folhas aprovadas; só a tela inicial mantém a arte original (`bg_tavern_heroes.jpg`, referência canônica). **Falta:** mapa de Solvarra (§4.3), refazer os fundos dos atos 1 e 5 (hoje `bg_vila_combat`/`bg_tavern_heroes` e `bg_kael_arena_v2`) e comprimir a tela inicial (2,6 MB).

---

## 7. Checklist de aprovação (por imagem)

**Todas**
- [ ] Sem texto, números, runas legíveis, logotipo, marca d'água, moldura ou UI dentro da imagem.
- [ ] Sem personagem, estilo ou logotipo reconhecível de franquia; design original.
- [ ] Sem sangue ou violência gráfica; tom amigável e aventureiro.
- [ ] Estilo igual ao bloco da §4.0 (contorno marrom escuro, sombras em massas, magia dourada).
- [ ] Anotado no `REGISTRO.md`: arquivo, prompt, referências usadas, data, `_prov` ou `_final`.

**Herói / personagem**
- [ ] Cabelo, pele, olhos, idade aparente e proporção iguais à folha aprovada.
- [ ] Peça-assinatura presente (Rhen: avental e ombreiras de cobre; Ilsa: trança e losango dourado).
- [ ] Cores do figurino dentro da paleta da §2; efeito de Rhen só na lâmina; efeito de Ilsa dourado-marfim (gelo só nas cartas de gelo).
- [ ] Mãos corretas (cinco dedos), arma igual à da ficha, rosto legível reduzido a 64 px de largura.
- [ ] Ao lado da folha, parece a mesma pessoa em 2 segundos.

**Carta**
- [ ] Assunto dentro da área segura (x 12–88%, y 8–82%); cantos superiores livres; canto superior esquerdo quieto.
- [ ] Um único foco luminoso; reconhecível em miniatura de 64 px de largura sem ler o nome.
- [ ] Efeito reconhecível sem depender do nome (Lâmina Ascendente sobe; Brado Rubro protege; Lança de Cristal fura; Nevasca Fina cobre área; Geada Protetora cobre o aliado).
- [ ] Mesma ilustração serve aos 3 ranks (sem detalhes que mudem de significado por rank).

**Fundo / mapa**
- [ ] 9:16, cenário vazio, sem personagens.
- [ ] Topo 0–12% calmo; área focal em 12–55%; chão a ~55–62%; primeiro plano escuro e simples.
- [ ] Nada essencial nos 10% laterais.
- [ ] Mapa: caminho contínuo, cinco lugares distintos e nas posições da §4.3, áreas planas para marcadores.
- [ ] Peso ≤ meta da §5 após compressão.

**Sprite de inimigo**
- [ ] Fundo chapado #00FF00 uniforme, sem sombra no chão nem cenário.
- [ ] Corpo inteiro, membros/arma separáveis, margem de segurança ~6%.
- [ ] Mesma família de silhueta e paleta da ficha (Sentinela Ancestral reconhecível como Sentinela).

**Integração (dev)**
- [ ] Alfa real conferido (canto com alfa 0), sem halo verde nas bordas.
- [ ] Conferido na tela Android real/emulador em 320, 360 e 414 dp; recorte de carta e retrato como esperado.
- [ ] `isProvisionalArt` trocado só para arte `_final` e registrado na validação.

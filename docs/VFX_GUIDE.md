# Guia Técnico de VFX & Juiciness 2.5D — Projeto Ressonância

> Skill permanente e guia de implementação visual para efeitos especiais, partículas, shaders AGSL e *game feel* no Android (Jetpack Compose `Canvas`). Alinhado à [Direção de Arte](../direcao_de_arte.md) e ao [GDD 5.0](../game_design_document.md).

---

## 1. Direção de Arte e Restrições Visuais

### 1.1 Proibição de Gráficos Genéricos e Formas Vetoriais Duras ("CorelDraw")
- **É terminantemente proibido** usar emojis Unicode (`🔥`, `✨`, `🛡️`, `❤️`) como elementos visuais em tela ou em efeitos de combate.
- **É proibido** usar ícones padrão de sistema (`Icons.Default.*`, `Icons.Filled.*`) nos efeitos de batalha.
- **É proibido** desenhar formas geométricas duras, chapadas ou blocadas sem acabamento ("efeito CorelDraw"), especificamente:
  - estrelas vetoriais de 4 pontas chapadas (`Path` de 8 vértices) — usar sempre **motes ópticos suaves** (`Brush.radialGradient` em camadas `Screen`/`Plus`);
  - grades wireframe ou hexágonos rígidos em barreiras de Guarda (`drawLensGuard` usa `WardBarrierShader` Fresnel suave com onda de impacto);
  - trapézios/cones retos de luz em leque ou quadriláteros no céu — usar **raios volumétricos FBM por AGSL** (`VictoryAtmosphereShader`) ou lavagens elípticas rotacionadas (`ArenaHorizonLight`);
  - quadrados (`drawRect`) como partículas de arena (`ArenaParticles` usa motes radiais suaves sem alocação por quadro);
  - grades CAD em perspectiva (`seams`/`grain`) sobre pisos pintados de Solvarra (`STONE`, `DIRT`, `ASH`);
  - traços uniformes de largura constante ou arcos `drawArc` duros — usar **fitas Bézier afiladas** (`0` nas pontas) e **`ArcaneRingShader`** com FBM periódico sem costura polar;
  - selos, medalhões, relicários, explosões e versos de carta sintetizados com círculos concêntricos `drawCircle(..., style = Stroke)` + raios `drawLine` chapados — usar sempre **`rememberVfxRenderKit()`** com os sprites `vfx_*.webp` (`vfx_arcane_aura`, `vfx_ember_burst`, `vfx_hit_sparks`), molduras pintadas (`ui_solvarra_card_frame_approved` / `ic_role_bridge_painted`) ou um asset `512×512` WebP RGBA dedicado com contorno `#2A1A12` (ex.: `vfx_blessing_seal.webp`).
- Toda faísca, partícula, trilha, anel rúnico e escudo deve apresentar **contraste entre núcleo luminoso e borda saturada**, variação de espessura/escala ao longo do tempo e bordas que esmaecem organicamente até zero.
- **Controle de estouro aditivo:** reservar `BlendMode.Plus` para núcleos finos com alfa moderado (`<= 0.72`) e usar `BlendMode.Screen` para camadas volumétricas/atmosféricas, evitando discos brancos chapados sobre a arte.

### 1.2 Estética do Projeto (Fantasia Medieval Ilustrada)
- **Identidade:** Solvarra (forja, pedra, brasa e luz âmbar) e Voltéria (grade etérea e energia arcana), com molduras metálicas trabalhadas (Bronze, Prata e Ouro envelhecido) e contornos limpos.
- **Alto Contraste por Camadas Aditivas:**
  1. **Camada Externa (Aura / Bloom):** `BlendMode.Screen` com opacidade moderada (`0.28f..0.55f`) e cor saturada da assinatura elemental.
  2. **Camada Média (Corpo Elemental):** Gradiente radial ou linear saturado (`BlendMode.Screen` ou `BlendMode.SrcOver`) definindo a silhueta do golpe ou da fita.
  3. **Núcleo Incandescente (Core):** Branco quente / amarelo pálido / ciano claro com `BlendMode.Plus`, fazendo sobreposições brilharem naturalmente sem "lavar" o fundo escuro da arena.
- **Gradientes Suaves e Sombra no Piso:** Todo efeito com presença espacial projeta uma **sombra elíptica suave** no chão (`Color(0xB4000610)` → `Transparent`) para ancorar o volume no cenário.

### 1.3 Perspectiva 2.5D Obrigatória
Todo projétil, fita ou trilha que parte das cartas/retratos (parte inferior, primeiro plano) em direção aos inimigos ou aliados no cenário (centro/fundo) deve simular profundidade real:
1. **Trajetória em Arco Bézier (Quadrática ou Cúbica):** nunca deslocar em linha reta linear. O ponto de controle eleva o arco (`arcHeightPx`) e adiciona curvatura lateral sutil (`lateralBendPx`) proporcional à distância.
2. **Escala no Eixo Z (`vfxPerspectiveScale`):** interpolar a escala do projétil e da espessura de trilha entre `z = 0` (perto da carta: `1.08f`) e `z = 1` (plano do alvo no fundo: `0.62f`) usando suavização cúbica/exponencial.
3. **Sombra Projetada no Chão (`sample.ground`):** projetar uma elipse escura (ou luminosa no caso de magia etérea) sobre a linha interpolada do piso (`groundOriginY` → `groundTargetY`), cuja largura/opacidade encolhe conforme a altura do arco aumenta (`1f / (1f + elevation * 0.008f)`).

---

## 2. Assinaturas Elementais e Juiciness

### 2.1 Rhen — Fogo e Combate Físico (`RHEN_FLAME_STRIKE`)
- **Paleta Canônica:**
  - Núcleo incandescente: `#FFF8E7`
  - Corpo flamejante: `#FF8C00`
  - Borda saturada / corte externo: `#D9381E`
  - Brasa residual: `#7A160B`
- **Coreografia Completa:**
  1. **Antecipação na Carta (`0.00 .. 0.24`):** elevação com *overshoot* (`vfxEaseOutBack`) + pulso dourado perimetral correndo pela moldura (`Modifier.vfxActiveCardGoldPulse`).
  2. **Voo 2.5D (`0.22 .. 0.56`):** arco Bézier acelerado por curva exponencial suavizada (`vfxEaseInExpo` mesclado ao avanço), trilha de fogo em 3 camadas, redução gradual de escala Z, sombra projetada no piso e **18 brasas/faíscas direcionais** tangentes à curva.
  3. **Impacto (`0.56 .. 1.00`):**
     - **Hitstop:** pausa controlada no relógio do replay (`55..90 ms` conforme peso/rank).
     - **Flash de Impacto de 2 Frames (~34 ms):** clarão direcional aditivo (`vfxTwoFrameFlash`) no instante do contato.
     - **Arco de Corte Flamejante + Onda de Choque:** lâmina curva afilada em Bézier + elipse de onda de choque no plano 2.5D (`vfxEaseOutExpo`).
     - **Explosão de Faíscas + Tremor:** 20 faíscas afiladas com gravidade + recuo/tremor amortecido no alvo e no palco.

### 2.2 Ilsa — Magia Etérea e Ressonância (`ILSA_RESONANCE_WAVE`)
- **Paleta Canônica:**
  - Núcleo cristalino/etéreo: `#F2FFFF`
  - Ciano luminoso principal: `#7DF9FF`
  - Aura fria / profundidade: `#36C8F5`
  - Fios de ressonância dourados: `#FFD700`
- **Coreografia Completa:**
  1. **Fitas Translúcidas Fluidas (*Ribbons*):** 3 fitas contínuas geradas por normais ao longo de curvas Bézier cúbicas 2.5D, com perfil de espessura afilado nas pontas (senoide suave) e brilho `BlendMode.Screen` + fio central `BlendMode.Plus`.
  2. **Onda de Distorção & Anéis Rúnicos Suaves:** anéis rúnicos abertos inclinados em perspectiva 2.5D (`ry = rx * 0.34f`) com glifos losangulares orbitais e onda de distorção por **AGSL `EtherealDistortionShader`** em Android 13+ acelerado por hardware (com fallback radial suave em APIs 26–32).
  3. **Poeira Estelar:** 22 partículas em formato de estrela de 4 pontas afiladas e pontos de luz (`#7DF9FF` e `#FFD700`) subindo em espiral suave ao redor do inimigo ou aliado (apoio, promoção e ponte).

### 2.3 Interface, Guarda, Cura e Conclusão (Juiciness)
- **Pulso Dourado na Carta Ativada (`Modifier.vfxActiveCardGoldPulse`):** brilho perimetral em gradiente varrido (`#FFF8E7` → `#FFD700`) com faíscas nos cantos durante a janela de antecipação.
- **Guarda / Escudo (`GUARD_SHIELD`):** cúpula/escudo curvo facetado em ciano-prata (`#7DF9FF` / `#BBE9FC`) + anel protetor no piso e partículas ascendentes.
- **Cura / Recuperação (`HEAL_RESTORE`):** coluna luminosa verde-esmeralda (`#5CE6A8` / `#E8FFF4`) e dourado (`#FFD700`) com partículas ascendentes suaves (pronta para cartas de recuperação e efeitos futuros).
- **Números Flutuantes com Física de Mola (`VfxFloatingNumbersOverlay`):**
  - Escala inicial com *spring pop* (`vfxSpringPop` com overshoot e assentamento amortecido), elevação curva suave e sombra de alto contraste.
  - Tipografia distinta por categoria: **Dano** (`#FFE1C7` / brilho `#FF8C00`), **Guarda perdida/absorvida** (`#BBE9FC`), **Guarda ganha** (`#C7F4E3`), **Cura** (`#8FFFD0`) e **Bloqueado** (`#D6DCE5`).
- **Conclusão de Sequência & Vitória (`VfxCompletionOverlay`):**
  - Vitória: feixes de luz dourada em leque (`BlendMode.Screen`), anel duplo de ressonância no piso 2.5D e chuva ascendente de poeira estelar dourada/ciano e brasas.
  - Fim de sequência do turno: pulso dourado discreto fechando o ritmo sem atrasar o botão de ação.

---

## 3. Arquitetura de Código e Performance (60 fps)

### 3.1 Estrutura do Pacote `br.com.ressonancia.prototype.ui.vfx`
| Arquivo | Responsabilidade |
|---|---|
| `VfxMath.kt` | Curvas de *easing* (`vfxEaseOutBack`, `vfxEaseInExpo`, `vfxEaseOutExpo`, `vfxSpringPop`, `vfxTwoFrameFlash`), Bézier 2.5D, escala Z e hashes determinísticos. |
| `VfxModels.kt` | Paleta canônica (`VfxPalette`), enum `VfxEffectKind`, `VfxCue`, `VfxPopupKind` e `VfxFloatingNumber`. |
| `VfxShaders.kt` | Shaders AGSL (`VictoryAtmosphereShader`, `ArcaneRingShader`, `WardBarrierShader`, `FlameImpactShader`, `EtherealDistortionShader`, `CameraImpactShader` com FBM 3-oitavas sem costura polar, `@RequiresApi(33)`) e `VfxRenderKit` com recursos pré-alocados, sprites pintados opcionais (`VfxSprites`) e fallbacks Canvas suaves. |
| `VfxSprites.kt` | Carregamento único e desenho zero-alocação (`drawVfxSprite`, `drawVfxSweepSprite`) dos 8 sprites 2D pintados (`vfx_*.webp`) e mapeamento dos 5 ícones de função em relevo (`ic_role_*_painted.webp`). |
| `VfxRenderers.kt` | Renderizadores puros em `DrawScope` para cada assinatura combinando sprites pintados (`vfx_*.webp`), fitas Bézier 2.5D, shaders AGSL, poeira estelar, escudos, vitória e `Modifier.vfxActiveCardGoldPulse`. |
| `VfxEngine.kt` | Mapeia `BattleFrame` e âncoras medidas (`card:active`, `enemy:*`, `hero:*`, `hand:*`) em `VfxCue?` e `List<VfxFloatingNumber>`. |
| `VfxCanvasOverlay.kt` | Composables `VfxCanvasOverlay`, `VfxFloatingNumbersOverlay` e `VfxCompletionOverlay` sobrepostos à arena sem bloquear toques. |

### 3.2 Pipeline de Sprites Pintados e Ícones em Relevo (`vfx_*.webp` e `ic_role_*_painted.webp`)
1. **Substituição de geometria sintética por assets pictóricos:** impactos de combate e HUD usam texturas WebP com canal alfa pré-decodificadas via `BattleArtwork` / `rememberVfxSprites()` (`drawable-nodpi/`):
   - `vfx_flame_slash.webp`, `vfx_ember_burst.webp` — golpe e explosão de brasa de Rhen;
   - `vfx_ice_shatter.webp` — estilhaços cristalinos da *Nevasca de Diamantes* (Ilsa);
   - `vfx_arcane_aura.webp`, `vfx_blessing_seal.webp` — vórtice arcano de Ilsa, Guarda, Ponte e o selo medalhão dourado de Solvarra na revelação de bênçãos e abertura;
   - `vfx_boss_cleave.webp`, `vfx_beast_claw.webp`, `vfx_seismic_impact.webp`, `vfx_hit_sparks.webp` — golpes frontais de chefe, fera, sentinela e faíscas de impacto no retrato;
   - `ic_role_{attack,defense,control,inspiration,bridge}_painted.webp` — selos de função em relevo metálico/cristalino (512→128 WebP lossless com contorno `#2A1A12`);
   - `ic_perk_*.webp` (12 medalhões pintados das bênçãos em `PerkEmblems.kt`) e `ic_currency_diamond.webp` (diamante pintado de Ressonância em `DiamondBalanceChip`).
2. **Processamento reproduzível:** [`scripts/process_vfx_assets.py`](../scripts/process_vfx_assets.py) extrai transparência sem halos (un-premultiply de fundo preto ou flood-fill de fundo branco em `vfx_seismic_impact`), gera a folha de inspeção e permite troca 1-para-1 em `drawable-nodpi/` por novos exports do Google Flow sem alterar código Kotlin.
3. **Carregamento obrigatório em produção e fallback de teste:** telas reais e overlays devem chamar `rememberVfxRenderKit()` (nunca `VfxRenderKit(density)` sem sprites). `VfxRenderKit(density, sprites = null)` é exclusivo para testes unitários/software sem recursos gráficos carregados, garantido pelo teste estático `VfxStyleGuardrailTest`.

### 3.3 Regras Obrigatórias de 60 fps e Compatibilidade
1. **Zero Alocação no `DrawScope`:** `Path`, `Stroke`, `Brush` e `RuntimeShader` devem viver em `VfxRenderKit` dentro de `remember(density)` — nunca instanciar dentro da lambda de `Canvas`.
2. **Amostragem Pura pelo Relógio (`progress` / `clock`):** todos os efeitos são funções puras do cursor do replay (`0f..1f`) e do `seed` do quadro. Pausar, retroceder ou rodar em `2x` permanece determinístico e sem acúmulo de estado mutável fora do relógio.
3. **Dual-Path AGSL + Fallback Canvas:** verificar sempre `Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawContext.canvas.nativeCanvas.isHardwareAccelerated && shader != null`. Em APIs 26–32 ou renderização por software (ex.: testes unitários/instrumentados em `Bitmap`), usar automaticamente o fallback em gradientes radiais e arcos suaves.
4. **Acessibilidade e Movimento Reduzido (`reducedMotion`):** quando ativo, suprimir tremores, flashes de 2 frames, partículas contínuas e projéteis longos, exibindo apenas o estado final legível do impacto.
5. **Motor Puro Intocado (`:core`):** a camada `ui.vfx` consome somente eventos confirmados (`TurnResolutionResult` / `BattleFrame`) e nunca altera dano, ordem de turnos, RNG ou regras do GDD.

## 4. Composição do replay em tela inteira

O fundo, os controles, a carta em destaque e a arena compartilham a mesma janela do replay. A camada de efeitos é irmã do conteúdo com margens, fica acima dele e permite que os toques cheguem aos controles. Quando o palco é composto sozinho, ele hospeda a mesma camada na sua raiz.

A borda superior da carta ativa, os retratos, as bandejas e os inimigos são medidos no layout. Cada âncora é convertida subtraindo a origem da camada de desenho. A trajetória usa essas coordenadas mesmo quando cruza a altura do chão ou vem da mão. A Ponte usa os IDs das cartas físicas para localizar a saída e a recepção no estado confirmado. A margem de leitura é aplicada apenas ao texto flutuante, cujo halo é desenhado atrás da tipografia no canvas inteiro.

### Impactos frontais dos NPCs

A pose de preparo comprime o sprite e ilumina olhos ou núcleo. No contato, a fera chega a 1,38×, o pesado a 1,28× e o chefe a 1,32×. A sombra se abre no chão e a volta ao repouso usa a mesma posição inicial.

- **Eco-Lobo e drones.** Três garras afiladas atravessam a lente. O lado da tela acompanha Rhen à esquerda e Ilsa à direita.
- **Sentinelas.** A onda sísmica vem do contato no chão, abre trincas sutis na lente e lança estilhaços para a frente.
- **Kael e Aurora Perpétua.** Corte diagonal amplo, pausa de impacto do replay e clarão real de cerca de dois quadros. O calor de Solvarra e a luz magenta/ciano de Voltéria usam a paleta do atacante.
- **Guarda.** Um bloqueio completo deixa a barreira ciano-prata interceptar o golpe. Quando o dano alcança Vida, a barreira perde intensidade, solta fragmentos e revela o golpe. Um traço luminoso liga o contato ao retrato, com números acima do painel atingido.
- **Movimento reduzido.** A pose do ataque, a indicação estática no retrato e o resultado numerado comunicam o golpe. O relógio omite tremor, avanço frontal, trincas e clarões de lente.

\`CameraImpactShader\` desenha uma ondulação cromática procedural de primeiro plano, com anéis sobrepostos no fallback Canvas. \`ProvaMaterialShader\` desenha cáusticas na água e granulação leve no astrolábio. Ambos são preparados fora do desenho, usam a GPU a partir da API 33 e têm fallback por software. Os caminhos e traços do fallback são reaproveitados.

### Provas de Solvarra e Voltéria

- **Pântano e Circuito.** A moldura recortada envolve lajes, bacias e trilhas. Células adjacentes do mesmo material podem compartilhar as bordas visuais. Cada terreno tem textura e relevo próprios. Partida, Saída e Relíquia usam altar, arco e cristal facetado. Um arco de calor e vapor sobre o gelo indica a consequência de queimar o vizinho.
- **Poderes.** O tabuleiro acompanha o movimento registrado no jogo. O projétil parte do poder de Rhen ou Ilsa e chega à célula confirmada. As partículas podem passar da célula para as vizinhas.
- **Selos e Antenas.** O monumento usa metal, engrenagens chanfradas, runas por setor, fecho superior e núcleo luminoso. As fissuras se destacam nos últimos giros. O toque direto usa a geometria dos três anéis e o controle exibe setas desenhadas e contagem de passos.
- **Cache de desenho.** \`Prova25DRenderKit\` guarda caminhos, pincéis e traços. Os desenhos compartilham a paleta de espessuras preparada antes da renderização e reutilizam a geometria pelo relógio. A cadência de 60 fps é meta de desempenho e deve ser medida em aparelho.

### Passagens de tela

Planejamento e replay fazem uma transição curta de 200 ms sobre uma única pintura de fundo. Carta, legenda e botão final passam entre estados em 120–150 ms. A navegação usa 220 ms e as fases da Jornada usam 210 ms. Estados que estão saindo cedem toque e leitura aos novos. Com movimento reduzido ou animações do sistema desligadas, a troca de conteúdo é imediata.

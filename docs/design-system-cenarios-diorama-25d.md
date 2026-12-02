# Design System de Cenários — Diorama 2.5D (Foundations v0.1 · Piloto Ruínas)

29 de novembro de 2026 · Apresentação Android (`:app`) · Alinhado ao [GDD 5.0](../game_design_document.md) e à [Direção de Arte](../direcao_de_arte.md)

> **Escopo:** especificação de arquitetura visual e composição procedural de cenários de combate para o módulo de apresentação (`:app`). **Não altera regras, números, RNG de combate ou qualquer arquivo do motor puro (`:core`).**

---

## 1. Diagnóstico e Princípio Diretor (*North Star*)

### Por que o modelo anterior desconecta cenário e NPCs

As pinturas atuais (ex.: `bg_ato4_ruinas_sentinela`, `bg_vila_combat`, `bg_kael_arena_v2`) funcionam como ilustrações fechadas, mas sofrem de cinco problemas estruturais na relação com os inimigos:

1. **Escala quebrada entre arquitetura e NPC:** portas, barris e degraus são desenhados numa escala incompatível com a altura dos sprites (lobos maiores que portas ou chefes sem área de apoio proporcional).
2. **Ângulo de câmera incompatível:** o cenário das Ruínas é visto de cima (~45°), enquanto os sprites de `EnemyVisualRegistry` (`ECO_LOBO`, `SENTINELA_LASCA`, `SENTINELA_ANCESTRAL`, `KAEL`) são pintados próximos à linha do olho.
3. **Paisagem de corredor em vez de pátio de combate:** composições estreitas de 1 ponto de fuga deixam pouco chão útil para 1 a 3 inimigos.
4. **Plano único sem oclusão física:** tudo fica atrás do inimigo; nenhum elemento do cenário passa na frente das patas nem divide espaço com ele.
5. **Corte seco no rodapé em telas altas:** em `BattleSceneBackdrop.kt`, a pintura é ancorada a partir de `baseline - imageHeight * groundFraction`; em telas alongadas (ex.: Galaxy S25 Ultra `1440×3120 px`), a arte termina acima da mão de cartas sobre uma faixa escura.

### Princípio Diretor

> **Câmera em primeira pessoa do dono do celular.**
> O palco preenche toda a largura e estende o piso continuamente até a borda inferior da tela, sob os retratos de Rhen e Ilsa e a mão de cartas. Todo cenário é construído **de dentro para fora a partir da escala do NPC (`1u`)**, com peças modulares sob a mesma luz, névoa e ordenação de profundidade (*Y-sorting*), para que cada ataque (`AttackStaging.lensScale`) pareça avançar fisicamente contra quem segura o aparelho.

---

## 2. Tradução: Design System de Produto → DS de Diorama 2.5D

Toda a disciplina de Design System de interface se traduz diretamente para cenários 2.5D no mobile:

| Conceito em DS de Produto | Equivalente no DS de Diorama 2.5D | Papel prático no Ressonância |
|---|---|---|
| **Grid base (`4dp / 8dp`)** | **Régua espacial `1u`** + projeção `3:1` | Garante proporção real entre NPCs, pilares, degraus e ruínas. |
| **Tokens primitivos** | **Câmera, achatamento, curva de escala, paralaxe e névoa** | Impede misturar ângulos de perspectiva ou intensidades de luz. |
| **Tokens semânticos** | **Bioma + Clima/Humor (`MoodToken`) + Planos Z** | Muda atmosfera, horário e luz sem repintar peças. |
| **Componentes & Variantes** | **Kit modular WebP** (`sky`, `floor`, `decal`, `landmark`, `midProp`, `nearFrame`) | Peças pintadas com iluminação neutra, combináveis com espelhamento e escala. |
| **Auto-Layout & Slots** | **`DioramaSceneComposer(seed)` + Templates + Guardrails** | Reserva o espaço dos NPCs e do HUD antes de distribuir props de forma randômica e determinística. |
| **Lint / Accessibility Checks** | **5 Guardrails Espaciais** (testáveis na JVM) | Impede prop cobrindo rosto/barra de vida, corredor de ataque obstruído ou luz invertida. |

---

## 3. Foundations Espaciais (Câmera, Projeção e Régua `1u`)

### 3.1 Câmera e Projeção Travadas

- **Enquadramento:** *edge-to-edge* na tela de combate (sem moldura flutuante de "ilha"). O chão começa no horizonte médio e segue contínuo até `100%` da altura da tela.
- **Ângulo de câmera:** **2.5D raso (~18° a 22° acima do plano do chão)**. A linha do horizonte cai aproximadamente na altura do peito/ombro dos inimigos comuns, permitindo usar **100% dos sprites atuais de `EnemyVisualRegistry`** sem parecerem "recortes colados".
- **Token de achatamento no chão (`groundEllipseRatio = 3:1`):** toda forma circular vista no piso (sombra de contato, poça, runa, anel de Carga, base de coluna) tem altura igual a `1/3` da largura (`ry = rx * 0.33f`), consistente com o `ry = rx * 0.34f` já usado nos anéis rúnicos do [VFX_GUIDE.md](VFX_GUIDE.md).

### 3.2 Régua de Escala `1u` (ancorada nos NPCs reais)

No jogo, **a unidade de referência não é o pixel da tela — é o NPC**.

| Entidade / Peça | Altura visual de referência (`u`) | Origem / Observação |
|---|---|---|
| **Inimigo comum padrão (`ECO_LOBO`)** | **`1.00u`** | `EnemyFraming(displayScale = 1.25f)` em `EnemyVisualSpec.kt` |
| **Sentinela de Lasca (`SENTINELA_LASCA`)** | **`1.15u`** | `EnemyFraming(displayScale = 1.3f)` |
| **Sentinela Ancestral (`SENTINELA_ANCESTRAL`)** | **`1.45u`** | Elite — `EnemyFraming(displayScale = 1.5f)` |
| **Chefe (`KAEL`)** | **`1.80u`** | Chefe — ocupa até o limite abaixo da `BossBarSlot` |
| Bloco caído / degrau quebrado | `0.30u – 0.40u` | Passa na altura das patas; nunca tapa o torso |
| Braseiro frio / urna de pedra | `0.50u – 0.60u` | Prop médio de apoio lateral |
| Pilar quebrado baixo | `0.80u – 0.95u` | Útil para compor atrás ou nas laterais |
| Pilar quebrado alto | `1.35u – 1.55u` | Restrito às bordas externas (`x < 0.18` ou `x > 0.82`) |
| Arco de ruína / pórtico de fundo | `2.20u – 2.60u` | Marco focal de fundo (`landmark`), nunca no plano médio |
| Estátua ou monólito distante | `2.60u – 3.00u` | Marco focal em névoa aérea mais densa |

### 3.3 Anatomia Vertical da Tela Retrato

O mesmo contrato deve funcionar de `360×640 dp` (inclusive com `font_scale = 1.5×`) até aparelhos altos como o Galaxy S25 Ultra (`1440×3120 px`):

```text
  0% ┌──────────────────────────────────────────────┐
     │  CÉU / ABÓBADA SILENCIOSA (baixo contraste)  │  ← BossBarSlot, nomes, HP e intenções
 24% ├──────────────────────────────────────────────┤
     │  HORIZONTE & MARCO FOCAL  (z = 0.00 .. 0.35) │  ← Névoa aérea forte, paralaxe 0.45×
 42% ├──────────────────────────────────────────────┤
     │    [Prop]    (NPC trás)       [Prop]         │  ← rearGroundY (0.88f, scale 0.88×)
     │        (NPC frente)     (NPC frente)         │  ← frontGroundY (0.95f, scale 1.00×)
 72% ├──────────────────────────────────────────────┤  ← Pátio ativo: Y-sorting real + luz unificada
     │  PISO CONTÍNUO ATÉ A LENTE (vinheta suave)   │  ← Corredor livre para o bote até 1.38×
     │  [FG Esq]   [Rhen]          [Ilsa]  [FG Dir] │  ← Retratos e mão de cartas sobre o piso
100% └──────────────────────────────────────────────┘  ← Zero faixa preta cortada no rodapé
```

- **`0%–24%` (Zona Silenciosa do HUD):** céu, névoa ou pedra distante sem linhas duras nem brilho alto. Garante leitura da barra de Kael/Aurora e das placas de inimigos sem caixas opacas pesadas.
- **`24%–42%` (Horizonte e Marco Focal):** define a silhueta do lugar (arco quebrado, estátua antiga) já atenuada por `aerialVeil`.
- **`42%–72%` (Pátio Ativo):** conectado às constantes de `EnemySceneTuning` (`rearGroundY = 0.88f`, `frontGroundY = 0.95f`, `rearScale = 0.88f`, `frontScale = 1.0f`). Props médios e NPCs compartilham esta faixa.
- **`72%–100%` (Rampa até a Lente):** o piso não termina em borda; ele continua por baixo dos retratos e da mão de cartas com escurecimento progressivo (vinheta) para preservar a legibilidade das cartas. Nos cantos inferiores extremos (`left < 14%` ou `right > 86%`), molduras desfocadas/escuras de primeiro plano ancoram a sensação de câmera em primeira pessoa.

---

## 4. Arquitetura de Tokens em 3 Camadas

### Camada 1 — Primitivos Espaciais e de Câmera (`DioramaPrimitives`)

| Token | Valor v0.1 | Uso |
|---|---|---|
| `projection.ellipseRatio` | `0.33f` (`3:1`) | Achatamento de sombras, runas e bases no piso |
| `depth.rearScale` | `0.88f` | Escala na linha traseira (alinhada a `EnemySceneTuning`) |
| `depth.frontScale` | `1.00f` | Escala na linha frontal |
| `attack.lensPeakScale` | `1.38f` (fera) / `1.28f` (pesado) / `1.32f` (chefe) | Picos de `EnemyStaging.kt` / `VFX_GUIDE.md` quando o NPC avança na lente |
| `parallax.sky` | `0.15f` | Deslocamento relativo ao vetor `camera()` durante golpes |
| `parallax.horizon` | `0.45f` | Marcos focais e horizonte |
| `parallax.stage` | `1.00f` | Piso ativo, decals, props médios e NPCs |
| `parallax.nearLens` | `1.60f` | Fragmentos de primeiro plano nos cantos |
| `aerialVeil.min` / `max` | `0.025f` .. `0.120f` | Mesma função `aerialVeil(depth)` de `ArenaLighting.kt` |

### Camada 2 — Tokens Semânticos do Bioma Piloto (`RUINS`) e Humores (`MoodToken`)

Base herdada dos arquivos atuais para manter continuidade visual com o restante do jogo:
- **Luz base (`ArenaLighting.RUINS`):** `#ACCBDB` com fonte à esquerda (`sourceX = 0.31f`, `castDirection = +1f`).
- **Material do chão (`ArenaGround.STONE`):** detrito `#9D8F82`, luz `#D4BDA0`, sombra de vinheta `#20202B`.
- **Partículas padrão:** `AmbientParticleStyle.DUST`.

Sobre o **mesmo kit de peças WebP das Ruínas**, o compositor sorteia (ou escolhe pelo papel do encontro) 1 entre **3 MoodTokens**:

| MoodToken | Quando usar | Luz chave (`keyLight`) | Horizonte / Névoa | Acento no chão / partículas |
|---|---|---|---|---|
| **`MIST_DAWN`** | Encontros comuns (padrão) | `#ACCBDB` (`sourceX = 0.31f`) | Névoa mineral azul-acinzentada | Poeira fria iluminada em feixes suaves |
| **`EMBER_ASH`** | Encontros próximos ao Ato 5 / variação | `#E6B89C` (`sourceX = 0.28f`) | Cinza quente com leve bruma âmbar | Brilho sutil de fenda aquecida no piso; brasas raras |
| **`DEEP_ECLIPSE`** | Elite (`SENTINELA_ANCESTRAL`) ou seed rara | `#8EBCE0` (`sourceX = 0.68f`) | Azul-petróleo profundo `#182330` | Realce frio nas bordas de pedra; contraste dramático de silhueta |

### Camada 3 — Catálogo Modular do Kit Piloto (`RUINS`, 14 peças WebP)

Todas as dimensões abaixo seguem o padrão leve para APK mobile (WebP lossless ou com alfa limpo em `drawable-nodpi/`). O `anchorFootY` é a fração vertical onde o objeto toca o piso real.

| ID do Asset | Papel espacial | Tam. alvo (px) | Altura em `u` | `anchorFootY` | Espelha X? | Notas de uso |
|---|---|---|---|---|---|---|
| `ruins_sky_vault` | `sky` | `1080×960` | — | — | Sim | Céu nublado frio e silhuetas muito distantes; sem alto contraste |
| `ruins_sky_breach` | `sky` | `1080×960` | — | — | Sim | Abertura de nuvens deixando entrar feixe diagonal suave |
| `ruins_floor_base` | `floor` | `1080×1400` | — | `0.00f` (topo do pátio) | Sim | Lajes de pedra quebradas em perspectiva ~20°, desenhadas para sangrar até a borda inferior |
| `ruins_decal_crack` | `decal` | `512×256` | — | `0.50f` | Sim | Fenda orgânica no piso (nunca grade reta) |
| `ruins_decal_rune_ring` | `decal` | `640×240` | — | `0.50f` | Não | Círculo rúnico antigo achatado em `3:1` no centro do pátio |
| `ruins_decal_moss_slabs` | `decal` | `512×256` | — | `0.50f` | Sim | Lajes com musgo/areia que quebram repetição do `floor_base` |
| `ruins_landmark_arch` | `landmark` | `760×720` | `2.40u` | `0.94f` | Sim | Pórtico partido de fundo; gera profundidade sem competir com HUD |
| `ruins_landmark_sentinel_statue` | `landmark` | `640×780` | `2.80u` | `0.95f` | Sim | Estátua caída/monólito da Sentinela ao fundo (forte em `ALTAR_SANCTUM`) |
| `ruins_prop_pillar_short` | `midProp` | `320×440` | `0.85u` | `0.93f` | Sim | Pilar partido na altura da cintura do NPC; participa do Y-sorting |
| `ruins_prop_pillar_tall` | `midProp` | `340×680` | `1.45u` | `0.94f` | Sim | Pilar alto para enquadrar laterais externas (`x < 0.16` ou `x > 0.84`) |
| `ruins_prop_rubble_cluster` | `midProp` | `380×240` | `0.35u` | `0.88f` | Sim | Conjunto baixo de pedras caídas; pode ficar levemente à frente do pé de um NPC traseiro |
| `ruins_prop_brazier_cold` | `midProp` | `280×320` | `0.55u` | `0.92f` | Não | Braseiro ritual apagado (ou com brasa fraca em `EMBER_ASH`) |
| `ruins_fg_left_slab` | `nearFrame` | `360×480` | — | `1.00f` | Não | Canto inferior esquerdo próximo da câmera; escurecido e desfocado |
| `ruins_fg_right_stones` | `nearFrame` | `360×440` | — | `1.00f` | Não | Canto inferior direito próximo da câmera; nunca invade área tocável de cartas |

> **Orçamento de memória e APK:** 14 WebPs otimizados para o piloto inteiro somam menos que 2 fundos `1080×1920` tradicionais, mas geram dezenas de combinações distintas.

---

## 5. Motor de Composição Procedural (`DioramaSceneComposer`)

### 5.1 Contrato Puro (Kotlin sem Android)

O compositor recebe apenas dados de apresentação e a `seed` do combate (ou hash derivado de `combatId` + `attemptId`), sem tocar no RNG do motor:

```text
Entrada: (biomeId = RUINS, encounterRole, enemyPoses: List<EnemyGroundPose>, seed: Long)
Saída:   DioramaScenePlan(
             template, mood, skyRes, floorRes, flipFloor,
             decals: List<PlacedLayer>,
             horizonProps: List<PlacedLayer>,   // vão para o cache estático (Passada 0)
             midProps: List<PlacedLayer>,       // entram no Y-sorting com NPCs (Passada 1)
             nearFrames: List<PlacedLayer>      // primeiro plano / lente (Passada 2)
         )
```

- **100% determinístico:** mesma `seed` produz exatamente o mesmo cenário na luta, na retomada de save, no replay e no relatório.
- **Zero acoplamento com regras:** se o usuário trocar o algoritmo ou desativar em configuração, o combate continua idêntico.

### 5.2 Os 3 Templates de Palco (Ruínas)

| Template | Melhor para | Estrutura espacial |
|---|---|---|
| **`OPEN_COURTYARD`** | 2–3 inimigos comuns (ex.: Sentinelas + Eco-Lobo) | Pátio largo e limpo no centro; marco focal deslocado para `x ≈ 0.25` ou `0.75`; 2–3 props médios distribuídos fora dos slots. |
| **`BROKEN_COLONNADE`** | 1–2 inimigos | Par de pilares em profundidade diagonal guiando o olho até o centro; fenda longitudinal no chão apontando na direção do jogador. |
| **`ALTAR_SANCTUM`** | Elite (`SENTINELA_ANCESTRAL`) | `ruins_decal_rune_ring` centralizado sob o inimigo; `ruins_landmark_sentinel_statue` atrás fora da linha de fogo da barra; braseiros simétricos nas laterais. |

### 5.3 Os 5 Guardrails Espaciais (Lint Automático do DS)

Todo `DioramaScenePlan` gerado precisa passar por 5 regras verificáveis em teste unitário JVM:

1. **Zona de exclusão do NPC:** cada slot em `enemyGroundPose(index, count)` reserva uma caixa de pegada no chão (`footprintRadiusX`, `footprintDepthY`). Nenhum `midProp` pode invadir essa elipse nem esconder o foco do inimigo.
2. **Zona silenciosa de HUD & Silhueta:** nenhum elemento de `horizonProps` ou `midProps` com contraste alto pode cruzar a banda `0%..24%` da altura ou ficar exatamente atrás da região da cabeça/focinho do NPC (para não fundir silhuetas).
3. **Corredor de ataque livre até a lente:** o cone entre o `footY` de cada inimigo e a borda inferior da tela (onde ficam Rhen/Ilsa e para onde o NPC avança com `lensScale`) fica **100% livre** de `midProps` altos (`> 0.40u`). Só pedras baixas nas bordas laterais são permitidas.
4. **Contrapeso de composição:** se o marco focal principal estiver à esquerda (`x < 0.45`), o compositor obriga ao menos um prop de peso médio na metade direita (`x > 0.60`), evitando um lado vazio e outro pesado.
5. **Luz fiel ao espelhamento:** toda peça colocada com `flipX = true` repassa `mirror = -1f` para o `LitEnemyPainter` (igual aos inimigos espelhados), garantindo que a borda iluminada aponte sempre para `MoodToken.sourceX`.

---

## 6. Contrato de Renderização Mobile e Integração no App

Mapeamento direto sobre a arquitetura existente em `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/`:

### Pipeline em 3 Passadas (protegendo a meta P37 de 60 fps)

1. **Passada 0 — Bake Estático (1× por combate em `ImageBitmap` offscreen):**
   - Ao preparar a cena da luta, compõe em cache: `skyplate` + `ruins_floor_base` (estendendo até 100% da altura) + `decals` no chão + `landmark`/`horizonProps` já tratados com `aerialVeil` e a luz do `MoodToken` + gradiente de vinheta inferior.
   - Durante o combate a 60 fps, todo esse fundo custa apenas **1 único `drawImage`** com deslocamento sutil de paralaxe (zero recomposição e zero alocação no `DrawScope`, conforme `VFX_GUIDE.md`).
2. **Passada 1 — Palco Dinâmico Y-Sorted (`BattleLayer.SPRITES`):**
   - Reúne os **NPCs vivos** e os **2 a 4 `midProps`** daquele plano numa única lista ordenada por `footY` crescente (de trás para frente).
   - **Luz e reflexo unificados:** os `midProps` usam o **mesmo `LitEnemyPainter`** (shader AGSL `spriteLightShader` em API 33+ e `ComposeShader` fallback em API 26–32). Quando uma carta de brasa, gelo ou Ponte ilumina a arena, **o pilar e a pedra ao lado do inimigo recebem o mesmo reflexo que o corpo dele**.
   - **Avanço de ataque na lente:** quando um NPC executa `AttackStaging` (`lensScale > 1.0f`), seu `zIndex` sobe temporariamente acima dos `midProps` para ele saltar/avançar sem colisão visual até a câmera, voltando ao seu `footY` no retorno.
3. **Passada 2 — Primeiro Plano e VFX:**
   - `nearFrames` nos cantos extremos com `parallax.nearLens` (`1.6×`), abaixo da camada de cartas/retratos (`BattleLayer.CARD` / `HUD`), mantendo toques e visibilidade intactos.
   - `AmbientParticles`, `ArenaFloorReaction` e `VfxCanvasOverlay` operam exatamente como hoje sobre o chão contínuo.

### Acessibilidade, Compatibilidade e Segurança

- **Movimento reduzido (`reducedMotionEnabled`):** desliga paralaxe, tremor (`stageShakeDp = 0f`) e partículas contínuas; preserva iluminação do `MoodToken`, sombras de contato, névoa aérea e profundidade entre props e NPCs.
- **Telas pequenas e fonte grande (`360×640 dp`, `font_scale = 1.5×`):** a zona silenciosa `0%..24%` e o piso contínuo até `100%` eliminam quebras por razão de aspecto e não competem com `labelBandHeight` nem `BossBarSlot` em `BattlefieldStage.kt`.
- **Feature flag de piloto:** o novo compositor entra inicialmente restrito ao bioma `RUINS` atrás de um toggle de desenvolvimento/teste, permitindo comparação A/B direta contra `bg_ato4_ruinas_sentinela` antes de expandir para Vila, Estrada, Portão e Voltéria.

---

## 7. Guia de Produção de Arte Modular (Google Flow / IA)

Para que peças geradas separadamente se encaixem sem aspecto de colagem, **toda geração do kit piloto precisa seguir 6 regras fixas**:

1. **Estilo único:** mesmo traço marrom escuro (`#2A1A12`), massas de cor limpas e sem ruído fotográfico de [direcao_de_arte.md](../direcao_de_arte.md). **Nunca** citar nomes de jogos, animes ou artistas; **sempre** terminar sem texto.
2. **Câmera travada (~20°):** mesma elevação baixa em todas as peças. Rejeitar qualquer prop visto muito de cima (plongée) ou perfeitamente de frente sem perspectiva na base.
3. **Iluminação difusa neutra:** props e pisos **não** podem ter sombra projetada desenhada no chão nem foco de luz forte vindo de um lado só; a direção da luz e as sombras pertencem ao motor (`LitEnemyPainter`).
4. **Recorte limpo e base plana:** props médios gerados isolados sobre fundo sólido uniforme para extração de alfa limpa (seguindo a mesma disciplina de `scripts/process_vfx_assets.py`), com base inteira visível para medir `anchorFootY`.
5. **Piso sangrado:** `ruins_floor_base` deve ser um pátio contínuo de lajes quebradas que avança em perspectiva até a borda inferior inteira da imagem, **sem bordas laterais fechadas nem paredes bloqueando a frente**.
6. **Templates de prompt para a Etapa 2:**
   - **Skyplate (`ruins_sky_vault`):** *"Stylized 2D fantasy painted sky and distant misty mountain ridge behind ancient stone ruins, low-contrast desaturated cold slate blue and mist, soft diffused overcast light, dark brown clean linework, no foreground objects, no characters, wide top area calm and empty for UI, no text."*
   - **Floor (`ruins_floor_base`):** *"Stylized 2D game battleground floor of ancient weathered stone slabs and cracks with patches of moss and sand, shallow 20-degree low-angle perspective expanding wide toward the bottom edge of the frame, neutral even lighting with no cast shadows, muted slate and warm stone tones, clean dark brown line art, open courtyard with no walls blocking the foreground, no characters, no text."*
   - **MidProp (`ruins_prop_*`):** *"Single isolated ancient stone [broken pillar / low rubble pile / cold iron ritual brazier] asset for a 2.5D RPG diorama, shallow 20-degree camera angle matching eye-level ground perspective, full base visible, stylized hand-painted look with dark brown outlines and flat cel-shaded masses, strictly neutral diffuse lighting with zero cast shadow on the ground, centered on a solid flat magenta background, no characters, no text."*
   - **NearFrame (`ruins_fg_*`):** *"Stylized 2D foreground framing element of dark weathered ruin stone edges at the extreme bottom corner, slightly soft out-of-focus silhouette, dark slate tones, clean edges on solid flat background, leaving 85 percent of frame empty, no text."*

---

## 8. Plano da Etapa 2 (Piloto Ruínas) e Critérios de Aceite

### Sequência de execução recomendada

1. **Produção e recorte do kit (`14` peças das Ruínas):** gerar no Flow, extrair alfa limpo e validar proporção `1u` lado a lado com `sprite_sentinela_v2`, `sprite_sentinela_ancestral` e `sprite_eco_lobo_repouso`.
2. **Motor de composição (`DioramaSceneComposer.kt` em `:app`):** implementar os 3 templates, os 3 `MoodToken`s das Ruínas e os 5 Guardrails, com **suíte unitária JVM cobrindo determinismo e 100 seeds sem violação**.
3. **Renderizador em 3 passadas (`DioramaBackdrop.kt` + integração em `BattlefieldStage.kt`):** cache offscreen da Passada 0, Y-sorting de `midProps` + NPCs com `LitEnemyPainter` na Passada 1 e `nearFrames` na Passada 2, atrás de toggle de piloto.
4. **Validação visual e de desempenho:** comparar **3 seeds distintas** nas Ruínas (ex.: 2 Sentinelas + 1 Lobo, e `SENTINELA_ANCESTRAL`) em emulador (`360×640 dp`, fonte `1,5×`, API 26 e 36) e no Galaxy S25 Ultra (`1440×3120 px`).

### Critérios objetivos de aprovação (DoD do Piloto)

- [x] **Zero faixa cortada no rodapé** no Galaxy S25 Ultra e no emulador `360×640 dp`: o piso vai continuamente até a mão de cartas.
- [x] **Escala coerente (`1u`):** `SENTINELA_LASCA`, `ECO_LOBO` e `SENTINELA_ANCESTRAL` parecem fisicamente do tamanho certo ao lado de pilares, braseiros e pedras.
- [x] **Profundidade e ataque na lente:** props médios ficam ora atrás, ora à frente dos pés dos NPCs traseiros; durante o golpe (`lensScale`), o atacante avança livre na frente do cenário em direção ao jogador.
- [x] **Mesma luz e clima:** ao comparar `MIST_DAWN`, `EMBER_ASH` e `DEEP_ECLIPSE`, NPCs e props mudam juntos de atmosfera e reagem ao mesmo reflexo de ataque.
- [x] **Desempenho preservado (P37):** Bake estático Passada 0 offscreen sem alocações no `DrawScope`.
- [x] **Motor intocado:** `:core` e `:server` sem nenhuma alteração, 100% dos digests preservados.

---

## 9. Expansão Multi-Bioma v1.0 (Vila, Estrada, Portão/Kael e Voltéria)

A partir da refatoração para `DioramaBiomeCatalogue` + `DioramaRegistry`, cada bioma registra seu catálogo próprio mantendo o mesmo contrato de 14 peças WebP pintadas individualmente (ou 17 em Voltéria para preservar uma âncora de marco focal por ato):

1. **`RUINS` (v1.0 concluído — 14 peças pintadas):** `MIST_DAWN`, `EMBER_ASH`, `DEEP_ECLIPSE` — incluindo `ruins_prop_brazier_cold` simétrico em `ALTAR_SANCTUM` e props/cantos pintados dedicados.
2. **`VILLAGE` (`bg_vila_combat` — 14 peças):** `VILLAGE_AMBER`, `VILLAGE_DUSK`, `VILLAGE_MIST`; paleta madeira/pedra clara/telhas quentes de Solvarra; marco de sino e fachada de taverna.
3. **`ROAD` (`bg_ato2_estrada_brasas` — 14 peças):** `ROAD_SUNSET`, `ROAD_ASH_WIND`, `ROAD_TWILIGHT`; estrada aberta de terra/cascalho, ponte incendiada e marco de estrada.
4. **`GATE_KAEL` (`bg_kael_arena_v2`, `bg_kael_combat` — 14 peças):** `GATE_ASH_GLOW`, `GATE_SCORCHED`, `GATE_JUDGMENT`; topo `0%–24%` silencioso/escuro para preservar `BossBarSlot` e headroom de `KAEL` (`1.80u`).
5. **`VOLTERIA` (`bg_volteria_*` — 17 peças para os 5 atos):** `VOLTERIA_RAIN_CYAN`, `VOLTERIA_NEON_MAGENTA`, `VOLTERIA_CORE_OVERLOAD`; paleta estrita Índigo `#1B1F3B`, Ciano `#3FD6E0`, Magenta `#D9479A`, Cromo `#9AA6B2`, Asfalto `#2E3440` (sem Brasa `#F28A38` nem Ouro do Elo `#FFD879`), mantendo 1 landmark âncora dedicado para cada ato (`estacao`, `viaduto`, `oficina`, `torre`, `coracao`).

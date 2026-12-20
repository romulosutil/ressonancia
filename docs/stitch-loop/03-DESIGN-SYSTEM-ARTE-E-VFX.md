# Design System, Direção de Arte, VFX e Diorama 2.5D

> **Resumo para o Stitch Loop:** Toda tela, efeito e cena do app deve parecer fantasia medieval/arcana ilustrada e pintada à mão — **nunca** vetor geométrico chapado ("efeito CorelDraw"), emoji Unicode ou ícone padrão genérico em combate.

---

## 1. Identidade Visual das Eras

- **Presente — Solvarra (`SolvarraVisualTheme`):** fantasia medieval sombria e acolhedora (forja, pedra, brasa, luz âmbar). Contornos em marrom muito escuro (`#2A1A12`), sombras em massas definidas e magia dourada/brasa. Cartas seguem linguagem de **técnica de anime de ação** (`docs/arte-cartas-anime.md`): corpo inteiro ou plano americano em escorço contando o golpe.
- **Futuro — Voltéria (`VolteriaVisualTheme`):** megacidade neon índigo/ciano/magenta/cromo (`VolteriaVisuals.kt`). As cores dos heróis (Brasa `#F28A38` de Rhen e Luz do Elo `#FFD879` de Ilsa), das funções e dos ranks permanecem as de Solvarra.

---

## 2. Tokens Reais de Cor, Tipografia e Glifos

### Paleta de tema (`WorldVisualTheme.kt` e `VolteriaVisuals.kt`)

| Token | Solvarra (Hex) | Voltéria (Hex) | Uso |
|---|---|---|---|
| `background` | `#101A24` | `#1B1F3B` (`Indigo`) | Fundo base das superfícies |
| `surface` | `#F0192835` | `lerp(Indigo, #2E3440, 0.55)` a `0.94f` | Painéis, diálogos e cartões |
| `text` | `#F4EDDC` | `#F4EDDC` | Texto principal marfim |
| `muted` | `#ABBBC7` | `#9AA6B2` (`Chrome`) | Texto secundário |
| `accent` | `#F2D18B` | `#3FD6E0` (`Cyan`) | Destaque primário e Supremo |
| `secondary` | `#F2A561` | `#D9479A` (`Magenta`) | Destaque secundário |
| `recovery` | `#8ED5B0` | `#8ED5B0` | Cura e recuperação |
| `attack` | `#E37C6B` | `#E37C6B` | Função Ataque |
| `defense` | `#83C5E9` | `#83C5E9` | Função Postura / Guarda |
| `control` | `#B6A4F2` | `#B6A4F2` | Função Controle |
| `inspiration` | `#F0CE78` | `#F0CE78` | Função Inspiração |
| `bridge` | `#9AD9CB` | `#9AD9CB` | Função Ponte |
| `bronze` / `silver` / `gold` | `#A85B38` / `#C8E2F4` / `#FFD94A` | (iguais) | Ranks I, II e III |

### Tipografia (`GameTypography.kt`)
- **Títulos e display (`GameDisplayFont`):** `Alegreya` (`displayLarge/Medium/Small`, `headline*`, `title*`).
- **Leitura e rótulos (`GameReadingFont`):** `Alegreya Sans Regular` (`body*`, `label*`).
- **Regras de legibilidade:** evitar caixa alta em parágrafos; nunca reduzir a fonte de texto longo para caber em altura fixa sem rolagem; usar `WordSafeText` e `FittedCardTitle` onde há risco de quebra de palavra.

### Glifos vetoriais mínimos permitidos na UI (`UiGlyphs.kt`)
Apenas os 7 glifos mínimos de UI (`UiGlyph`) são desenhados em `Canvas` para substituir caracteres Unicode inconsistentes entre aparelhos: `CHECK`, `RADIO_UNSELECTED`, `HELP_QUESTION`, `CHEVRON_RIGHT`, `LEVEL_UP_ARROW`, `PLAY`, `PAUSE`.

---

## 3. Cartas, Medalhões e Ativos Pintados (`res/drawable-nodpi/`)

- **Cartas (`2:3`, artes `840×1080` em `art_*.jpg`):** janela de arte limpa sem texto embutido; nome, rank e efeito são camadas Compose editáveis.
- **Arte por nível (`CardTierArt.kt`):** cartas com variantes Bronze/Prata/Ouro trocam a ilustração na promoção/fusão e exibem prévia dos 3 níveis no detalhe da Coleção.
- **Ícones de função pintados (`256×256` WebP RGBA):** `ic_role_{attack,defense,control,inspiration,bridge}_painted.webp`.
- **Medalhões das 12 bênçãos (`256×256` WebP RGBA, `PerkEmblems.kt`):** `ic_perk_*.webp` (ex.: `brasa_rancorosa`, `olhar_do_inverno`, `martelo_e_bigorna`, `luz_fatua`, etc.).
- **Selo e moeda:** `vfx_blessing_seal.webp` (abertura e tela de Bênçãos) e `ic_currency_diamond.webp` (`DiamondBalanceChip`).
- **Molduras de carta:** `ui_solvarra_card_frame_approved.webp`, `ui_solvarra_card_frame_rim.webp`, `ui_solvarra_slate.webp`.

---

## 4. Regras Obrigatórias de VFX & Guardrail Anti-"CorelDraw" (`docs/VFX_GUIDE.md`)

### Proibições estritas (verificadas por `VfxStyleGuardrailTest`)
- **Proibido** usar emojis Unicode (`🔥`, `✨`, `🛡`, `❤`, `⚔`, `⭐`) na UI ou combate.
- **Proibido** usar `Icons.Default.*` ou `Icons.Filled.*` nos efeitos de batalha ou telas de prêmio.
- **Proibido** sintetizar gráficos com geometria dura/chapada ("CorelDraw"):
  - estrelas de 4 pontas de `Path` chapado (usar motes ópticos com `Brush.radialGradient`);
  - grades wireframe/hexágonos rígidos em barreiras (usar `WardBarrierShader` Fresnel suave);
  - trapézios/cones retos de luz ou `drawRect` como partícula;
  - grades CAD sobre pisos pintados;
  - selos, medalhões, explosões ou versos de carta com `drawCircle(..., style = Stroke)` + `drawLine` (usar sempre `rememberVfxRenderKit()` e os sprites `vfx_*.webp` / molduras `ui_solvarra_*`).
- **Obrigatório em produção:** chamar `rememberVfxRenderKit()` (nunca `VfxRenderKit(density)` sem sprites; `sprites = null` é exclusivo para testes unitários/software).

### Assinaturas elementais, 2.5D e regra de 60 fps (`ui/vfx/`)
- **Rhen (`RHEN_FLAME_STRIKE`):** `#FFF8E7` (núcleo), `#FF8C00` (corpo), `#D9381E` (borda), `#7A160B` (brasa); antecipação com *overshoot* (`vfxEaseOutBack`) + pulso dourado na carta, voo em arco Bézier 2.5D com escala Z (`1.08f → 0.62f`) e sombra no piso, hitstop (`55..90 ms`), flash de 2 quadros (`~34 ms`) e choque.
- **Ilsa (`ILSA_RESONANCE_WAVE`):** `#F2FFFF` (núcleo), `#7DF9FF` (ciano), `#36C8F5` (aura), `#FFD700` (fios); fitas Bézier contínuas, anéis inclinados (`ry = rx * 0.34f`) com `EtherealDistortionShader` / `ArcaneRingShader` e poeira estelar.
- **Regras de 60 fps:**
  1. **Zero alocação dentro de `DrawScope`** (`Path`, `Stroke`, `Brush` e `RuntimeShader` pré-alocados em `VfxRenderKit` via `remember(density)`).
  2. **Amostragem pura pelo relógio:** tudo é função determinística de `progress` (`0f..1f`) e `seed`.
  3. **Dual-path AGSL + Fallback:** verificar `Build.VERSION.SDK_INT >= 33 && isHardwareAccelerated && shader != null`, com fallback Canvas suave para APIs 26–32 e renderização por software.
  4. **Movimento reduzido (`reducedMotion`):** suprimir tremor, flash de 2 quadros, partículas contínuas e projéteis longos.

---

## 5. Design System de Cenários Diorama 2.5D (`docs/design-system-cenarios-diorama-25d.md`)

Aplicado em `ui/diorama/` (piloto Ruínas v1.0 com 14 peças WebP pintadas; multi-bioma via `DioramaBiomeCatalogue`):
- **Câmera:** 2.5D rasa (`18°–22°`), *edge-to-edge* com piso contínuo até o rodapé (sem faixa preta cortada em telas altas) e projeção `3:1` (`ellipseRatio = 0.33f`) para sombras e runas no chão.
- **Régua espacial `1u` ancorada nos NPCs:** `ECO_LOBO = 1.00u`, `SENTINELA_LASCA = 1.15u`, `SENTINELA_ANCESTRAL = 1.45u`, `KAEL = 1.80u`.
- **Bandas verticais (`360×640 dp` até `1440×3120 px`):**
  - `0%–24%`: Zona silenciosa do HUD (sem alto contraste atrás da `BossBar` e intenções).
  - `24%–42%`: Horizonte e marcos focais com `aerialVeil`.
  - `42%–72%`: Pátio ativo com *Y-sorting* real entre NPCs e props médios sob o mesmo `LitEnemyPainter`.
  - `72%–100%`: Rampa contínua até a lente com vinheta para leitura da mão e corredor central livre para o bote até a câmera (`1.38×`).
- **5 Guardrails espaciais (testados em 100 seeds na JVM e aparelho):** exclusão de NPCs (`enemyVisualX`), visibilidade `1b` na fileira de trás, HUD limpo, corredor de ataque desobstruído e contrapeso/espelhamento coerente.

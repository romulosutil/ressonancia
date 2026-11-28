# Acabamento pintado de Solvarra — 0.1.9

21 de outubro de 2026 · substitui o tratamento visual simplificado da 0.1.8

O autor rejeitou o acabamento anterior por não seguir os prints. Os contornos geométricos foram substituídos por materiais pintados: metal com relevo, filigranas, pedras pequenas, pergaminho e ardósia. A propagação foi autorizada pelo autor após ver os novos assets.

## Assets incorporados

Produzidos com o **imagegen integrado**, usando os prints 5, 10 e 11 como referências visuais. São arquivos locais, empacotados para uso offline. Os exemplos enviados continuam em `docs/referencias-card-game/`; as regras impressas nesses exemplos não foram adotadas.

| Asset | Arquivo no app | Uso |
|---|---|---|
| Moldura arqueada | [ui_solvarra_card_frame.png](../android/app/src/main/res/drawable-nodpi/ui_solvarra_card_frame.png) | Leque, fila, versos, reprodução e carta aberta |
| Pergaminho | [ui_solvarra_parchment.png](../android/app/src/main/res/drawable-nodpi/ui_solvarra_parchment.png) | Efeito base e explicações das dicas |
| Botão dourado | [ui_solvarra_button.png](../android/app/src/main/res/drawable-nodpi/ui_solvarra_button.png) | Ações principais em todas as telas |
| Ardósia com metal | [ui_solvarra_slate.png](../android/app/src/main/res/drawable-nodpi/ui_solvarra_slate.png) | Painéis, botões secundários, seletores, cabeçalho, indicadores, ajuda, histórico e opções |

A transparência foi conferida nos PNGs. O centro da moldura é uma abertura real com alpha zero; a arte da técnica aparece por trás. Os nomes, estrelas, estados, valores e regras são componentes de texto/ícone da UI. O fundo de uma carta oculta continua usando apenas o retrato comum do dono e as informações públicas.

## Propagação e hierarquia

`WorldVisualAssets` fornece os quatro materiais. `paintedMaterial` desenha os painéis em nove regiões durante a renderização para preservar tamanho e proporção dos cantos, sem esticar as filigranas junto com a área central. Não foram recortadas imagens de referência para compor a interface.

`GameSurface`, `GamePanel`, `GameButton`, `GameOutlinedButton` e `GameFilterChip` compartilham esse acabamento. Cabeçalho e indicadores da arena também o utilizam. Estados selecionados mantêm contorno e semântica; botões desabilitados conservam o bloqueio e perdem intensidade. O brilho de impacto dos heróis permanece visível sob o material.

O pergaminho mantém textura discreta no centro e texto escuro. As regiões de leitura crescem e rolam; o texto não é deformado junto da imagem. A moldura da carta usa proporção de retrato no leitor, com a mesma face da mão e nome vivo na placa inferior. O título da abertura e as ações principais passam a usar serif de sistema, conservando fontes sem serifa nos textos de regra e indicadores pequenos.

As cenas, a passagem do aparelho, os planos, a ajuda, a reprodução e o relatório usam os componentes compartilhados. Não há nova regra de dano, número de balanceamento, alteração do bot, RNG, ID/dono ou schema de save. As dicas implementadas na 0.1.8 permanecem.

## Prompts enviados ao imagegen integrado

### Moldura de carta

Referências: `05-moldura-metal.png`, `10-atlas-ui.png`. Transparência solicitada: sim.

> Create ONE production-ready fantasy card-game FRAME OVERLAY PNG, portrait 2:3 aspect ratio, transparent background. Reference images are visual style references only, not edit targets; closely follow their painted antique gold filigree, burnished bronze and dark iron craftsmanship, highlights, inset bevels, elegant curled metal and tiny purple/amber jewel details. This must look like a richly painted TCG asset, absolutely NOT a flat vector outline or an app wireframe. Delicate finely engraved ornament, modest metal thickness: outer rail 5% of width, no massive chunky slabs. Composition precise for game use: frame occupies nearly whole canvas x=2%..98%, y=1%..99%. A huge truly TRANSPARENT artwork aperture x=9%..91%, y=6%..76%, round arch at its top, straight bottom. A lower name plaque x=8%..92%, y=78%..94%, painted smooth dark slate within bronze ornamental edging, blank and clean to put two lines of live text on it. Small metal crest centered between art and name plaque. Tiny bright gemstones at corners only. Outer surroundings and artwork aperture must have REAL ALPHA transparency, not black/grey/checkerboard, no background behind it. No illustration, no characters, NO letters, NO runes, NO numbers, NO symbols for cost/attack/health, no logos, no watermark. Frame only, flush front-facing, symmetrical, clear crisp painted detail that remains recognisable at 100px width. Keep every edge inside canvas.

### Pergaminho

Referências: `10-atlas-ui.png`, `11-anatomia-ui.png`. Transparência solicitada: sim.

> Create ONE finished fantasy card-game UI parchment panel asset PNG, wide horizontal 3:2 aspect ratio, transparent outside. Visual style directly follows reference's warm parchment rules containers and finely engraved antique gold/bronze metal decoration: richly hand-painted medieval fantasy TCG craftsmanship, subtle bevel and soft contact shadows, not flat vector or plain rectangle. Single rectangular parchment sheet fills x=2..98% y=2..98% of canvas with softly irregular organic corners, slim bronze rim and four delicate engraved gold botanical corner flourishes. Inner central 80% of surface is pale warm ivory parchment, very subtle quiet paper texture and VERY CLEAN low contrast so app can overlay dark small rules text. Edges aged slightly darker, no heavy dirt, NO cracks across reading area. Richest detail restricted to 7% perimeter. No buttons, no scrollbar, no objects, no labels or text, NO writing, NO letters, no numbers, no icons, no watermark. Exact front view, no perspective, one single panel only, transparent alpha beyond perimeter, no mockup sheet or presentation.

### Botão principal

Referência: `10-atlas-ui.png`. Transparência solicitada: sim.

> Generate ONE production fantasy RPG card-game primary button blank asset, horizontal 4:1 ratio, transparent background. Closely match the reference's ornate antique gold and bronze name banners. A refined slim forged gilded bronze border, delicately engraved curled filigree at left and right end, very small centered diamond accent at top and bottom. Warm smooth amber gold inset face, clean central 75% so real dark UI text can be overlaid. Clearly dimensional bevels, painted highlights, soft metal reflections, deep narrow dark creases, tasteful fine detail. Elegant premium TCG fantasy style, NOT flat material design, NOT oversized chunky rough stone. Silhouette mostly rectangular with gently curved ornate ends, artwork fills 98% of canvas with little empty margin. Actual alpha transparency outside. NO writing, NO text, NO letters, NO numbers, no icon, no watermark, single button only.

### Painel de ardósia

Referências: `10-atlas-ui.png`, `11-anatomia-ui.png`. Transparência solicitada: sim.

> ONE single production fantasy TCG slate UI panel, horizontal 3:2 aspect ratio, truly transparent outside. Follow the reference's dark slate rule panels and old gold scrollwork exactly in material vocabulary: painted midnight charcoal slate with quiet subtle surface, thin burnished bronze/gold double bevel rim, small refined acanthus engraving at FOUR CORNERS, a tiny diamond at top center, gentle realistic painted highlights on metal. Delicate, elegant craftsmanship, not rough chunky stones, not riveted industrial slabs. Large blank calm very dark slate center occupying 85% for real light interface text. The main panel reaches x=1%..99% and y=1%..99% of canvas; minimal outer padding. Straight rectangle with gently rounded ornamental corner silhouette. Surface must not contain cracks or high contrast grain in the central text area. No text, no runes, no letters, no numbers, no icons, no labels, no UI demo, no watermark, single front-facing asset only. High fidelity hand-painted card game artwork, NOT vector outline or Material UI.

## Evidências e limites

A galeria de materiais dos testes usa os componentes de produção, não uma imagem de tela gerada. Capturas, versão do APK, assinatura e resultados efetivamente executados ficam em [VALIDACAO-APK-0.1.9](../entregas/VALIDACAO-APK-0.1.9.md).

Postura, Investida e Prisão continuam com ilustrações provisórias identificadas. Não houve geração de técnicas novas, alteração das ilustrações dos heróis, teste em telefone físico ou validação de compreensão com jogadores nesta revisão.

# Prompts do Google Flow — Lote 3 (fundos dos atos 2–4 e Sentinela Ancestral)

28/10/2026. Guia: `docs/guia-assets-google-flow.md` §4.2 (fundos) e §4.4 (sprites). O Flow tem devolvido 9:16 (1536 × 2752), que é o formato certo para fundos.

## Referências desta pasta

Envie ao Flow e dê os nomes:
- `fundos/referencias/bg_rastros_combat.jpg` → **@fundo_estilo** (estilo e perspectiva que o combate já usa: vista elevada de três quartos, clareira plana no centro, monólitos nas laterais, névoa)
- `fundos/referencias/bg_vila_combat.jpg` → **@fundo_vila** (opcional, segunda referência de estilo)
- `inimigos/referencias/sprite_sentinela_v2.png` → **@sentinela**

**Como os fundos são usados:** os inimigos ficam de pé no **centro da imagem, entre 30% e 60% da altura**; a mão de cartas e os botões cobrem os **38% de baixo**; o topo (12%) recebe o cabeçalho. Por isso cada fundo é uma **clareira vazia e plana no centro**, com detalhe nas laterais e no horizonte.

---

## F2 · Ato 2, Estrada das Brasas → `bg_ato2_estrada_brasas.jpg`
Anexar: @fundo_estilo

```
Stylized medieval fantasy hand-painted background, very dark brown outlines, flat base colors with crisp simple shadow shapes, soft gradients only in mist and glow, subtle textures with no photographic noise. Same rendering style and camera as the attached reference image.

Empty vertical 9:16 battle background, elevated three-quarter view looking down onto a wide flat stretch of dirt road in the center of the image, between 30% and 62% of the height, where creatures will stand. A road between low hills at dusk: smoldering braziers and drifting embers along the roadside, a shallow swamp with dark reeds on the right side, an abandoned cart with a broken wheel on the left edge, a smoky orange sky with blue-grey haze on the horizon. Three planes: dark simple foreground at the bottom, lit flat road in the middle, cold hazy distance at the top. Calm, clean top 12%. Low detail in the bottom 38%. Nothing essential in the outer 10% of each side. Palette: ember orange #F28A38, amber, blue-grey mist #8297A5, dark ink #202B36.

No characters, no creatures, no text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

## F3 · Ato 3, Acampamento → `bg_ato3_acampamento.jpg`
Anexar: @fundo_estilo

```
Stylized medieval fantasy hand-painted background, very dark brown outlines, flat base colors with crisp simple shadow shapes, soft gradients only in mist and glow, subtle textures with no photographic noise. Same rendering style and camera as the attached reference image.

Empty vertical 9:16 background, elevated three-quarter view looking down onto a flat forest clearing in the center of the image, between 30% and 62% of the height. A quiet camp at night: a low campfire of glowing embers slightly off-center, two simple canvas tents at the left and right edges, a few hanging lanterns, logs used as seats, dark pine trees around, warm calm light near the fire and cool blue night beyond; a feeling of rest and safety. Three planes: dark simple foreground at the bottom, warm lit clearing in the middle, cool dark forest and sky at the top. Calm, clean top 12%. Low detail in the bottom 38%. Nothing essential in the outer 10% of each side. Palette: warm amber and ember #F28A38 near the fire, golden #FFD879 lantern light, deep night blue, blue-grey mist #8297A5.

No characters, no creatures, no text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

## F4 · Ato 4, Ruínas da Sentinela → `bg_ato4_ruinas_sentinela.jpg`
Anexar: @fundo_estilo

```
Stylized medieval fantasy hand-painted background, very dark brown outlines, flat base colors with crisp simple shadow shapes, soft gradients only in mist and glow, subtle textures with no photographic noise. Same rendering style and camera as the attached reference image.

Empty vertical 9:16 battle background, elevated three-quarter view looking down onto a wide flat stone courtyard in the center of the image, between 30% and 62% of the height. Ancient ruins of grey stone and oxidized bronze: cracked monoliths and broken pillars along the left and right sides, glowing orange ember cracks running across the paving stones, the toppled remains of a giant horned stone guardian statue in the background, a grey valley with mist and dark mountains on the horizon under an overcast dusk sky. Grander and older than the attached reference, clearly a different place. Three planes: dark simple foreground at the bottom, lit flat courtyard in the middle, cold hazy distance at the top. Calm, clean top 12%. Low detail in the bottom 38%. Nothing essential in the outer 10% of each side. Palette: stone grey, oxidized bronze, ember orange #F28A38 cracks, blue-grey mist #8297A5.

No characters, no creatures, no text, no letters, no runes, no numbers, no logos, no watermark, no frame, no UI.
```

## S1 · Sentinela Ancestral (elite do ato 4) → `sprite_sentinela_ancestral.png`
Anexar: @sentinela

Fundo **magenta**, não verde: o bronze oxidado tem tons esverdeados e o verde de recorte comeria a armadura.

```
Stylized fantasy game sprite, very dark brown thick outline on the silhouette and thinner inner lines, flat base colors with crisp simple shadow shapes, glow only on the ember veins. Same rendering style, silhouette family and pose as the attached sentinel sprite.

Game sprite of the Ancestral Sentinel, an older and larger elder version of the attached stone guardian golem: same broad square humanoid silhouette, two-horned helmet but the right horn broken off, large stone hammer in its right hand, tall stone shield with geometric grooves in its left hand. Blue-grey cracked rock body with MORE and heavier bronze plates, the bronze darkened and oxidized with verdigris patches, denser glowing orange ember veins between the plates and a brighter molten core glowing in the chest, patches of dry moss and abstract carved grooves on the stone (not letters, not runes). About 15% bulkier than the attached sentinel. Full body three-quarter view, neutral heavy idle stance, hammer and shield separated from the torso silhouette, both feet fully visible, about 6% safe margin on all sides.

Uniform flat magenta #FF00FF background, no floor, no cast shadow, no scenery. No text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

---

## Rejeite se

- Fundo com personagem, criatura, texto ou runa legível; centro cheio de objetos (os inimigos precisam de chão livre); ponto muito brilhante no centro competindo com os inimigos.
- Perspectiva diferente da do @fundo_estilo (câmera ao nível do chão, vista de cima total).
- Sentinela Ancestral que não parece da mesma família (sem chifres, sem escudo, sem martelo), com fundo que não seja magenta liso, sombra no chão ou partes cortadas na borda.

## Depois

Salve como F2, F3, F4 e S1 em `assets-staging/fundos/referencias/` (os fundos) e `assets-staging/inimigos/referencias/` (a Sentinela) e me avise. Eu reviso, recorto o magenta, comprimo e ligo no app (fundo por ato e a elite do ato 4).

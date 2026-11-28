# Prompts do Google Flow — Lote 4 (retratos dos heróis + 7 cartas base)

28/10/2026. **Prioridade sobre o lote 3:** os heróis aparecem em todas as telas. Hoje a seleção de herói, os retratos do combate e as 7 cartas base usam arte antiga ou fora do modelo.

## Inventário (o que cada imagem substitui)

| Prompt | Arquivo novo | Substitui | Onde aparece |
|---|---|---|---|
| P1 | `art_rhen_retrato.jpg` | `art_rhen_provisorio.png` | Seleção de herói, retrato/avatar no combate, cenas, diário |
| P2 | `art_ilsa_retrato.jpg` | recorte de `art_ilsa_source.jpg` (fora do modelo) | idem |
| K1 | `art_impacto_alvorecer.jpg` | arte em outro estilo, sem avental | Carta base do Rhen |
| K2 | `art_postura_leao.jpg` | `art_rhen_provisorio` (repetida) | Carta base do Rhen |
| K3 | `art_investida_rubra.jpg` | `art_rhen_provisorio` (repetida) | Carta base do Rhen |
| K4 | `art_prisao_cristal.jpg` | recorte de `art_ilsa_source` | Carta base da Ilsa |
| K5 | `art_elo_inspiracao.jpg` | Ilsa com cabelo claro, 276 × 288 | Carta base da Ilsa |
| K6 | `art_veu_espelhado.jpg` | Ilsa com cabelo claro, 276 × 288 | Carta base da Ilsa |
| K7 | `art_ponte_flamejante.jpg` | 276 × 288 | Carta dos dois heróis |

A tela inicial (`bg_tavern_heroes.jpg`) continua: é a referência de onde as folhas saíram.

## Antes de gerar

- Anexe as folhas aprovadas: `@rhen_frente`, `@rhen_3q`, `@rhen_rosto`, `@ilsa_frente`, `@ilsa_3q`, `@ilsa_rosto` (pastas `herois/rhen/` e `herois/ilsa/`).
- Proporção: **2:3** para retratos e **3:4** para cartas, ou a mais próxima. Se vier 9:16, eu recorto.
- Cartas: rosto, gesto e foco do efeito nos **60% da esquerda**; canto superior esquerdo escuro e vazio.
- Salve como P1, P2, K1…K7 em `herois/referencias/`.

---

## P1 · Retrato do Rhen → `art_rhen_retrato.jpg`
Anexar: @rhen_frente, @rhen_3q, @rhen_rosto

```
Stylized medieval fantasy hand-painted illustration, young adults with stylized anatomy and readable faces (no chibi proportions). Very dark brown outlines, thicker on the silhouette and thinner on inner details. Flat base color, localized light and crisp-edged simple shadow shapes; soft gradients only in atmosphere and magic glow. Drawn metal, matte leather, subtle textures with no photographic noise.

Character portrait, 2:3 vertical. Rhen Solbrand exactly as in the attached reference sheet: short messy copper-red hair, grey-green eyes, thick low eyebrows, copper-brown riveted pauldrons, long dark blacksmith apron with chest pocket, wide belt, steel vambrace on the LEFT forearm and leather bracer on the right, straight broadsword with copper crossguard and fire on the blade only. Waist-up, three-quarter view, body turned slightly to the viewer's right, head turned toward the viewer, confident determined half-smile, sword resting on his right shoulder with the flaming blade behind him. Framing: face centered horizontally, eyes at about 25% of the height, head between 10% and 38% of the height, generous space around the head so the face can also be cropped into a circle. Background: soft, low-contrast tavern entrance at dusk with warm amber windows, out of focus, darker than the character.

No text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

## P2 · Retrato da Ilsa → `art_ilsa_retrato.jpg`
Anexar: @ilsa_frente, @ilsa_3q, @ilsa_rosto

```
Stylized medieval fantasy hand-painted illustration, young adults with stylized anatomy and readable faces (no chibi proportions). Very dark brown outlines, thicker on the silhouette and thinner on inner details. Flat base color, localized light and crisp-edged simple shadow shapes; soft gradients only in atmosphere and magic glow. Broad cloth folds, subtle textures with no photographic noise.

Character portrait, 2:3 vertical. Ilsa Marévia exactly as in the attached reference sheet: warm brown skin, very dark brown hair in one long braid over her left shoulder, dark eyes, petrol teal coat with gold trim and gold diamond motif on the high collar, ivory front panel, wide bell sleeves over white inner sleeves, brown sash with gold diamond pattern. Waist-up, three-quarter view, body turned slightly to the viewer's left, head turned toward the viewer, calm attentive expression with a subtle smile, one hand raised at chest height holding a small orbit of ivory-gold light. Framing: face centered horizontally, eyes at about 25% of the height, head between 10% and 38% of the height, generous space around the head so the face can also be cropped into a circle. Background: soft, low-contrast tavern porch at dusk with warm amber windows, out of focus, darker than the character.

No text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

---

Bloco comum das cartas (já incluído em cada prompt): estilo, "3:4 portrait", regra dos 60% da esquerda, cantos superiores escuros.

## K1 · Impacto do Alvorecer (Rhen, ataque) → `art_impacto_alvorecer.jpg`
Anexar: @rhen_frente, @rhen_3q, @rhen_rosto

```
Stylized medieval fantasy hand-painted illustration, young adults with stylized anatomy and readable faces (no chibi proportions). Very dark brown outlines, thicker on the silhouette and thinner on inner details. Flat base color, localized light and crisp-edged simple shadow shapes; soft gradients only in atmosphere and magic glow. Warm palette: ember orange #F28A38, dawn gold #FFD879, blue-grey mist #8297A5. One main gesture and one luminous focus. No blood.

Card illustration, 3:4 portrait. Character: Rhen Solbrand exactly as in the attached reference sheet (short messy copper-red hair, copper-brown riveted pauldrons, long dark blacksmith apron with chest pocket, steel vambrace on the LEFT forearm, straight broadsword with copper crossguard, fire on the blade only). Action: he brings the flaming sword down in a two-handed overhead strike that hits the ground, releasing a bright dawn-gold shockwave ring with orange sparks spreading outward; fierce shout. Framing: waist-up, slight high angle, his face and the impact point in the left 60% of the image; both top corners and the top-left corner empty and dark; lower 18% low in detail. Background: dark ruins at dawn in two or three cool color masses.

No text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

## K2 · Postura do Leão (Rhen, postura/provocar) → `art_postura_leao.jpg`
Anexar: @rhen_frente, @rhen_3q, @rhen_rosto

```
Stylized medieval fantasy hand-painted illustration, young adults with stylized anatomy and readable faces (no chibi proportions). Very dark brown outlines, thicker on the silhouette and thinner on inner details. Flat base color, localized light and crisp-edged simple shadow shapes; soft gradients only in atmosphere and magic glow. Warm palette: ember orange #F28A38, golden #FFD879, blue-grey mist #8297A5. One main gesture and one luminous focus. No blood.

Card illustration, 3:4 portrait. Character: Rhen Solbrand exactly as in the attached reference sheet (short messy copper-red hair, copper-brown riveted pauldrons, long dark blacksmith apron with chest pocket, steel vambrace on the LEFT forearm, straight broadsword with copper crossguard, fire on the blade only). Action: a firm defensive guard stance, feet planted, sword held diagonally across his body, chin up with a challenging stare at the viewer as if daring enemies to attack him; behind his shoulders a faint abstract aura of embers shaped like a lion's mane. Framing: waist-up, front three-quarter view, face and sword in the left 60% of the image; both top corners and the top-left corner empty and dark; lower 18% low in detail. Background: dusk battlefield haze in two or three cool color masses.

No text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

## K3 · Investida Rubra (Rhen, ataque + guarda) → `art_investida_rubra.jpg`
Anexar: @rhen_frente, @rhen_3q, @rhen_rosto

```
Stylized medieval fantasy hand-painted illustration, young adults with stylized anatomy and readable faces (no chibi proportions). Very dark brown outlines, thicker on the silhouette and thinner on inner details. Flat base color, localized light and crisp-edged simple shadow shapes; soft gradients only in atmosphere and magic glow. Warm palette: deep ember red and orange #F28A38, golden #FFD879, blue-grey mist #8297A5. One main gesture and one luminous focus. No blood.

Card illustration, 3:4 portrait. Character: Rhen Solbrand exactly as in the attached reference sheet (short messy copper-red hair, copper-brown riveted pauldrons, long dark blacksmith apron with chest pocket, steel vambrace on the LEFT forearm, straight broadsword with copper crossguard, fire on the blade only). Action: charging forward toward the viewer's left, leading with his copper pauldron like a battering ram, sword held low and back, a trail of red-orange embers streaming behind him and a thin glowing ember edge outlining his shoulder like a shield. Framing: waist-up, dynamic low angle, face and pauldron in the left 60% of the image; both top corners and the top-left corner empty and dark; lower 18% low in detail. Background: dusty road at dusk in two or three cool color masses.

No text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

## K4 · Prisão de Cristal (Ilsa, controle/congelar) → `art_prisao_cristal.jpg`
Anexar: @ilsa_frente, @ilsa_3q, @ilsa_rosto

```
Stylized medieval fantasy hand-painted illustration, young adults with stylized anatomy and readable faces (no chibi proportions). Very dark brown outlines, thicker on the silhouette and thinner on inner details. Flat base color, localized light and crisp-edged simple shadow shapes; soft gradients only in atmosphere and magic glow. One main gesture and one luminous focus. No blood.

Card illustration, 3:4 portrait. Character: Ilsa Marévia exactly as in the attached reference sheet (warm brown skin, long dark braid over her left shoulder, petrol teal coat with gold trim and gold diamond motif, ivory front panel, wide bell sleeves). Action: she closes her outstretched right hand into a fist and a cage of tall ice-blue crystal shards snaps shut around the dark silhouette of a snarling wolf to the right, the wolf frozen mid-leap; focused, stern expression. Ice-blue only in the crystal cage; her clothes keep teal, ivory and gold. Framing: waist-up, Ilsa in the LEFT-CENTER, her face and fist in the left 60% of the image; both top corners and the top-left corner empty and dark; lower 18% low in detail. Background: cold night with blue-grey mist in two or three simple color masses.

No text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

## K5 · Elo de Inspiração (Ilsa, inspiração) → `art_elo_inspiracao.jpg`
Anexar: @ilsa_frente, @ilsa_3q, @ilsa_rosto

```
Stylized medieval fantasy hand-painted illustration, young adults with stylized anatomy and readable faces (no chibi proportions). Very dark brown outlines, thicker on the silhouette and thinner on inner details. Flat base color, localized light and crisp-edged simple shadow shapes; soft gradients only in atmosphere and magic glow. Warm palette: ivory #F4E7C9, link gold #FFD879, blue-grey mist #8297A5. One main gesture and one luminous focus. No blood.

Card illustration, 3:4 portrait. Character: Ilsa Marévia exactly as in the attached reference sheet (warm brown skin, long dark braid over her left shoulder, petrol teal coat with gold trim and gold diamond motif, ivory front panel, wide bell sleeves). Action: with an encouraging smile she sends a bright braided thread of ivory-gold light from her open palm toward the right edge of the image, where it reaches an off-screen ally; small golden orbits and sparkles circle her hand. Framing: waist-up, three-quarter view, her face and glowing hand in the left 60% of the image; both top corners and the top-left corner empty and dark; lower 18% low in detail. Background: twilight ruins in two or three cool color masses.

No text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

## K6 · Véu Espelhado (Ilsa, guarda + reflexo) → `art_veu_espelhado.jpg`
Anexar: @ilsa_frente, @ilsa_3q, @ilsa_rosto

```
Stylized medieval fantasy hand-painted illustration, young adults with stylized anatomy and readable faces (no chibi proportions). Very dark brown outlines, thicker on the silhouette and thinner on inner details. Flat base color, localized light and crisp-edged simple shadow shapes; soft gradients only in atmosphere and magic glow. Warm palette: ivory #F4E7C9, gold #FFD879, blue-grey mist #8297A5. One main gesture and one luminous focus. No blood.

Card illustration, 3:4 portrait. Character: Ilsa Marévia exactly as in the attached reference sheet (warm brown skin, long dark braid over her left shoulder, petrol teal coat with gold trim and gold diamond motif, ivory front panel, wide bell sleeves). Action: she raises one palm and a curved veil of mirror-like ivory-gold light panes unfolds in front of her, its polished surface reflecting a streak of incoming orange fire back to the right; calm, steady expression. Framing: waist-up, three-quarter view, her face and raised palm in the left 60% of the image, the mirror veil from the center to the right; both top corners and the top-left corner empty and dark; lower 18% low in detail. Background: twilight ruins in two or three cool color masses.

No text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

## K7 · Ponte Flamejante (os dois heróis) → `art_ponte_flamejante.jpg`
Anexar: @rhen_frente, @ilsa_frente

```
Stylized medieval fantasy hand-painted illustration. Very dark brown outlines, thicker on the silhouette and thinner on inner details. Flat base color, localized light and crisp-edged simple shadow shapes; soft gradients only in atmosphere and magic glow. Warm palette: ember orange #F28A38, link gold #FFD879, ivory #F4E7C9, blue-grey mist #8297A5. One main gesture and one luminous focus. No blood.

Card illustration, 3:4 portrait. Close-up of two hands clasping in a firm forearm grip in the left-center of the image: from the left, Rhen's hand and forearm with a brown leather bracer; from the right, Ilsa's slender hand with brown skin, a white fitted inner sleeve and the edge of a wide petrol teal bell sleeve with gold trim (both exactly as in the attached reference sheets). Where the hands meet, ember-orange fire and ivory-gold threads of light spiral together into one bright burst. No faces visible. Framing: the clasped hands and the burst in the left 60% of the image, around 35% to 55% of the height; both top corners and the top-left corner empty and dark; lower 18% low in detail. Background: dark blue night with drifting sparks in two or three simple color masses.

No text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

---

## Depois

Me avise quando salvar. Eu reviso, recorto (cartas em 840 × 1080, retratos em 1024 × 1536 com recorte de avatar no rosto) e ligo no app: seleção de herói, retratos do combate, cenas e as 7 cartas base. Aí nenhuma imagem antiga dos heróis fica no jogo, exceto a tela inicial.

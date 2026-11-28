# Prompts do Google Flow — Lote 2 (cartas)

28/10/2026. Base: folhas aprovadas do lote 1 em `assets-staging/herois/rhen/` e `.../ilsa/`. Guia: `docs/guia-assets-google-flow.md` §4.1.

## Resultado do lote 1

| Imagem | Situação | Observação |
|---|---|---|
| A1 Rhen frente | aprovada → `rhen/ref_rhen_frente_final.jpg` | Fiel: cabelo, avental longo com bolso, ombreiras, fogo só na lâmina |
| A2 Rhen 3/4 | aceitável → `rhen/ref_rhen_3q_prov.jpg` | Quase de frente (giro pequeno). Refazer é opcional (prompt R1 abaixo) |
| A3 Rhen costas | aprovada → `rhen/ref_rhen_costas_final.jpg` | Alças cruzadas nas costas, coerente com a frente |
| A4 Rhen rosto | aprovada → `rhen/ref_rhen_rosto_final.jpg` | |
| B1–B4 Ilsa | aprovadas → `ilsa/ref_ilsa_*_final.jpg` | Trança no ombro esquerdo, losango dourado, faixa sem letras. B1 e B4 saíram em 768 × 1376: servem como referência |
| C1 Lâmina Ascendente | aprovada como provisória → `cartas/art_lamina_ascendente_prov.png` (840 × 1080) | Recorte 7:9 funciona; único desvio: a braçadeira de aço aparece no braço direito |
| C2 Lança de Cristal | **refazer** (prompt C2b) | Ilsa na borda direita: na mão do jogador a metade direita da carta fica coberta |

**Decisão registrada:** a braçadeira de aço do Rhen fica no **antebraço esquerdo** (as três vistas aprovadas concordam). Ficha atualizada no guia.

## Antes de gerar

- No Flow, escolha a proporção **3:4** (ou a mais próxima). O lote 1 saiu em 9:16.
- Envie as folhas aprovadas e dê os nomes: `@rhen_frente`, `@rhen_3q`, `@rhen_rosto`, `@ilsa_frente`, `@ilsa_3q`, `@ilsa_rosto`.
- **Regra nova de composição:** rosto, gesto e foco do efeito nos **60% da esquerda** da imagem.
- Os prompts já trazem o bloco de estilo; cole cada um inteiro.

---

### C2b · Lança de Cristal (Ilsa) → `art_lanca_cristal.png`
Anexar: @ilsa_frente, @ilsa_3q, @ilsa_rosto

```
Stylized medieval fantasy hand-painted illustration, young adults with stylized anatomy and readable faces (no chibi proportions). Very dark brown outlines, thicker on the silhouette and thinner on inner details. Flat base color, localized light and crisp-edged simple shadow shapes; soft gradients only in atmosphere and magic glow. One main gesture and one luminous focus. No blood.

Card illustration, 3:4 portrait. Character: Ilsa Marévia exactly as in the attached reference sheet (warm brown skin, long dark braid over her left shoulder, petrol teal coat with gold trim and gold diamond motif on the collar, ivory front panel, wide bell sleeves over white inner sleeves, brown sash with gold diamond pattern). Action: waist-up, she stands in the LEFT-CENTER of the image facing right, her right arm extended to the right as she hurls a slender spear of ice-blue crystal light; the spear flies to the right and shatters a cracked stone shield near the right edge at mid-height into faceted shards. Ice-blue only in the spear and shards; her clothes keep teal, ivory and gold. Framing: her face and hand in the left 60% of the image, face between 12% and 35% of the height; both top corners and the top-left corner empty and dark; lower 18% low in detail. Background: deep teal night with blue-grey mist in two or three simple color masses.

No text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

### C3 · Brado Rubro (Rhen) → `art_brado_rubro.png`
Anexar: @rhen_frente, @rhen_3q, @rhen_rosto

```
Stylized medieval fantasy hand-painted illustration, young adults with stylized anatomy and readable faces (no chibi proportions). Very dark brown outlines, thicker on the silhouette and thinner on inner details. Flat base color, localized light and crisp-edged simple shadow shapes; soft gradients only in atmosphere and magic glow. Warm palette: amber and ember orange #F28A38, golden magic #FFD879, blue-grey mist #8297A5. One main gesture and one luminous focus. No blood.

Card illustration, 3:4 portrait. Character: Rhen Solbrand exactly as in the attached reference sheet (short messy copper-red hair, copper-brown riveted pauldrons, long dark blacksmith apron with chest pocket, steel vambrace on the LEFT forearm and leather bracer on the right, straight broadsword with copper crossguard, fire on the blade only). Action: battle cry, mouth open, he raises the flaming sword vertically with his right hand while a translucent dome-shaped shield of ember-red light spreads from him to cover a second, smaller silhouette of an ally standing behind him (only a dark silhouette, no face). Framing: waist-up, slight low angle, Rhen in the LEFT-CENTER, his face and the sword in the left 60% of the image; both top corners and the top-left corner empty and dark; lower 18% low in detail. Background: dusk sky and dark rocks in two or three cool color masses.

No text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

### C4 · Nevasca Fina (Ilsa) → `art_nevasca_fina.png`
Anexar: @ilsa_frente, @ilsa_3q, @ilsa_rosto

```
Stylized medieval fantasy hand-painted illustration, young adults with stylized anatomy and readable faces (no chibi proportions). Very dark brown outlines, thicker on the silhouette and thinner on inner details. Flat base color, localized light and crisp-edged simple shadow shapes; soft gradients only in atmosphere and magic glow. One main gesture and one luminous focus. No blood.

Card illustration, 3:4 portrait. Character: Ilsa Marévia exactly as in the attached reference sheet (warm brown skin, long dark braid over her left shoulder, petrol teal coat with gold trim and gold diamond motif, ivory front panel, wide bell sleeves). Action: waist-up, both hands open and sweeping outward to the right, releasing a wide fan of fine snowflakes and thin ice-blue threads that spread across the image toward the right; the brightest point is between her hands. Ice-blue only in the effect; her clothes keep teal, ivory and gold. Framing: Ilsa in the LEFT-CENTER, face and hands in the left 60% of the image; both top corners and the top-left corner empty and dark; lower 18% low in detail. Background: cold night sky with blue-grey mist in two or three simple color masses.

No text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

### C5 · Geada Protetora (Ilsa) → `art_geada_protetora.png`
Anexar: @ilsa_frente, @ilsa_3q, @ilsa_rosto

```
Stylized medieval fantasy hand-painted illustration, young adults with stylized anatomy and readable faces (no chibi proportions). Very dark brown outlines, thicker on the silhouette and thinner on inner details. Flat base color, localized light and crisp-edged simple shadow shapes; soft gradients only in atmosphere and magic glow. One main gesture and one luminous focus. No blood.

Card illustration, 3:4 portrait. Character: Ilsa Marévia exactly as in the attached reference sheet (warm brown skin, long dark braid over her left shoulder, petrol teal coat with gold trim and gold diamond motif, ivory front panel, wide bell sleeves). Action: waist-up, three-quarter view, she raises her left palm and a faceted translucent veil of pale frost crystals unfolds like a shield in front of a dark silhouette of an ally to the right (silhouette only, no face); calm, focused expression. Pale ice-blue and white only in the frost veil; her clothes keep teal, ivory and gold. Framing: Ilsa's face and raised hand in the left 60% of the image; both top corners and the top-left corner empty and dark; lower 18% low in detail. Background: deep teal dusk in two or three simple color masses.

No text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

### C6 · Corte Solar em alta (Rhen) → `art_corte_solar.png`
Anexar: @rhen_frente, @rhen_3q, @rhen_rosto, e a arte atual `android/app/src/main/res/drawable-nodpi/art_corte_solar.png` como referência de composição

```
Stylized medieval fantasy hand-painted illustration, young adults with stylized anatomy and readable faces (no chibi proportions). Very dark brown outlines, thicker on the silhouette and thinner on inner details. Flat base color, localized light and crisp-edged simple shadow shapes; soft gradients only in atmosphere and magic glow. Warm palette: amber and ember orange #F28A38, golden magic #FFD879, blue-grey mist #8297A5. One main gesture and one luminous focus. No blood.

Card illustration, 3:4 portrait. Character: Rhen Solbrand exactly as in the attached reference sheet (short messy copper-red hair, copper-brown riveted pauldrons, long dark blacksmith apron with chest pocket, steel vambrace on the LEFT forearm, straight broadsword with copper crossguard, fire on the blade only). Action: a downward diagonal slash from high right to low left, the blade leaving a wide sun-gold arc with small scorching sparks; composition inspired by the attached old card art, redrawn at high quality. Framing: bust and sword, Rhen's face and the brightest part of the arc in the left 60% of the image; both top corners and the top-left corner empty and dark; lower 18% low in detail. Background: blue-grey dusk in two or three simple color masses.

No text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

### R1 (opcional) · Rhen 3/4 refeito → `ref_rhen_3q_final.jpg`
Anexar: @rhen_frente, @rhen_rosto

```
Stylized medieval fantasy hand-painted illustration, young adults with stylized anatomy and readable faces (no chibi proportions). Very dark brown outlines, thicker on the silhouette and thinner on inner details. Flat base color, localized light and crisp-edged simple shadow shapes. Drawn metal, matte leather, broad cloth folds.

Character reference sheet, THREE-QUARTER VIEW: body clearly rotated about 45 degrees to his left (viewer's right), the far shoulder partly hidden behind the near one, face turned with the body, full body, neutral standing pose, sword held point-down in the right hand, whole figure visible with margin. Same character, outfit and proportions as the attached front view: short messy copper-red hair, copper-brown riveted pauldrons, long dark blacksmith apron with chest pocket, wide belt with pouch, steel vambrace on the LEFT forearm and leather bracer on the right, fire on the blade only. No cape, no helmet, no beard.

Plain flat light-grey #D9D9D9 background, even diffuse front light, no scenery, no floor shadow. No text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

---

## Depois

Salve os resultados em `assets-staging/herois/referencias/` com os nomes C2b, C3, C4, C5, C6, R1 e me avise. Eu reviso, recorto em 840 × 1080 e preparo a troca no app: as cartas saem da arte provisória quando você aprovar.

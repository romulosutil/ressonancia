# Prompts do Google Flow — Lote 1 (folhas de modelo + teste de carta)

28/10/2026. Segue `docs/guia-assets-google-flow.md` §3, §4.6 e §6 (passos 1 e 2). Prompts em inglês (cole como estão). Uma imagem por geração.

## Antes de gerar

1. No Flow, envie as referências desta pasta e dê os nomes abaixo (Add to Prompt / `@nome`):
   - `referencias/ref_rhen_tavern_crop.png` → **@rhen_ref_a**
   - `referencias/ref_rhen_provisorio.png` → **@rhen_ref_b**
   - `referencias/ref_ilsa_tavern_crop.png` → **@ilsa_ref_a**
2. Em cada prompt, anexe as referências indicadas na linha "Anexar".
3. Aprove cada vista pela lista de rejeição no fim. Salve as aprovadas como `ref_rhen_frente.png`, `ref_rhen_3q.png` etc. em `assets-staging/herois/rhen/` e `.../ilsa/`.
4. **Só gere as cartas (parte C) depois de aprovar as vistas de frente e 3/4.** Nas cartas, anexe as vistas aprovadas, não os recortes.

Ajustes feitos depois de inspecionar as referências (prevalecem sobre a ficha do guia §2): o avental do Rhen vai até os joelhos e ele usa braçadeira de aço só no antebraço direito; a trança da Ilsa cai sobre o ombro esquerdo; a faixa bordada da Ilsa deve ter ornamento, não letras.

---

## A. Rhen — folha de modelo

### A1 · Rhen, frente, corpo inteiro
Anexar: @rhen_ref_a, @rhen_ref_b

```
Stylized medieval fantasy hand-painted illustration, young adults with stylized anatomy and readable faces (no chibi proportions). Very dark brown outlines, thicker on the silhouette and thinner on inner details. Flat base color, localized light and crisp-edged simple shadow shapes; soft gradients only in magic glow. Drawn metal, matte leather, broad cloth folds, subtle textures with no photographic noise.

Character reference sheet, FRONT VIEW, full body, neutral standing pose, arms relaxed slightly away from the body, sword held point-down in the right hand beside the leg, feet shoulder-width apart, whole figure visible from hair to boots with margin.

Character: Rhen Solbrand, a young warrior around 22, broad shoulders and angular silhouette, short messy copper-red hair, fair warm skin, thick low eyebrows, grey-green eyes, determined frown. Dark brown leather tunic with a high collar; large rounded copper-brown riveted leather pauldrons on both shoulders; a long dark grey-brown blacksmith apron hanging from the chest to the knees with a square chest pocket; wide brown leather belt with a metal buckle and a small pouch on the left hip; a polished steel vambrace on the right forearm and a brown leather bracer on the left; dark brown trousers and tall brown leather boots. Straight broadsword with a copper crossguard; the blade glows with orange fire with a pale yellow core, fire on the blade only. No cape, no helmet, no beard.

Faithful to the attached reference images for face, hair, apron, pauldrons and colors; ignore other characters, wolves and scenery in the references.

Plain flat light-grey #D9D9D9 background, even diffuse front light, no scenery, no floor shadow. No text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

### A2 · Rhen, três quartos (3/4)
Anexar: @rhen_ref_a, @rhen_ref_b, e a A1 aprovada

Use o prompt A1 trocando a segunda linha por:
```
Character reference sheet, THREE-QUARTER VIEW turned to his left (viewer's right), full body, neutral standing pose, sword held point-down in the right hand, whole figure visible from hair to boots with margin.
```
e acrescente antes do fundo: `Same character, same outfit and proportions as the attached front view.`

### A3 · Rhen, costas
Anexar: A1 e A2 aprovadas

Use o prompt A1 trocando a segunda linha por:
```
Character reference sheet, BACK VIEW, full body, neutral standing pose, sword held point-down in the right hand, apron straps crossing the back, the pauldrons and the belt visible from behind, whole figure visible with margin.
```

### A4 · Rhen, rosto neutro (busto)
Anexar: @rhen_ref_b, A1 aprovada

Use o prompt A1 trocando a segunda linha por:
```
Character reference sheet, FACE CLOSE-UP, head and shoulders, front view, neutral determined expression, eyes looking at the viewer, pauldrons and collar visible at the bottom edge.
```

---

## B. Ilsa — folha de modelo

### B1 · Ilsa, frente, corpo inteiro
Anexar: @ilsa_ref_a

```
Stylized medieval fantasy hand-painted illustration, young adults with stylized anatomy and readable faces (no chibi proportions). Very dark brown outlines, thicker on the silhouette and thinner on inner details. Flat base color, localized light and crisp-edged simple shadow shapes; soft gradients only in magic glow. Drawn metal, matte leather, broad cloth folds, subtle textures with no photographic noise.

Character reference sheet, FRONT VIEW, full body, neutral standing pose, hands slightly open at waist height with a faint thread of ivory-gold light between the fingers, feet together, whole figure visible from hair to boots with margin.

Character: Ilsa Marévia, a young mage around 21, slender elongated silhouette, warm brown skin, very dark brown hair parted in the middle and pulled back into one long braid falling over her left shoulder, dark eyes, calm attentive expression. Long deep teal-green (petrol) coat reaching the ankles, with gold trim, a high stand-up collar with a small gold diamond motif, and wide bell sleeves over long white fitted inner sleeves; an ivory inner robe with a long ivory front panel running down to the hem, gold-edged; a brown leather sash belt with a gold diamond pattern at the waist; brown leather boots. Light magic: threads and orbits of ivory and gold light only. No hat, no staff, no weapon, no loose hair.

Faithful to the attached reference image for face, braid, coat, colors and proportions; ignore the flaming sword and the other character crossing the reference, and replace any lettering on the embroidered band with a plain geometric gold ornament.

Plain flat light-grey #D9D9D9 background, even diffuse front light, no scenery, no floor shadow. No text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

### B2 · Ilsa, três quartos (3/4)
Anexar: @ilsa_ref_a e a B1 aprovada

Use o prompt B1 trocando a segunda linha por:
```
Character reference sheet, THREE-QUARTER VIEW turned to her right (viewer's left), full body, neutral standing pose, one hand raised at chest height guiding a thin thread of ivory-gold light, braid visible over the shoulder, whole figure visible with margin.
```
e acrescente antes do fundo: `Same character, same outfit and proportions as the attached front view.`

### B3 · Ilsa, costas
Anexar: B1 e B2 aprovadas

Use o prompt B1 trocando a segunda linha por:
```
Character reference sheet, BACK VIEW, full body, neutral standing pose, the long braid hanging down the back, coat back with gold trim, sleeves and sash visible from behind, whole figure visible with margin.
```

### B4 · Ilsa, rosto neutro (busto)
Anexar: @ilsa_ref_a, B1 aprovada

Use o prompt B1 trocando a segunda linha por:
```
Character reference sheet, FACE CLOSE-UP, head and shoulders, front view, calm attentive expression, eyes looking at the viewer, braid over the left shoulder, collar with the gold diamond motif visible at the bottom edge.
```

---

## C. Teste de consistência — 1 carta por herói (depois de A e B aprovadas)

Proporção 3:4 retrato. Entregar como sair; o app recorta para 840 × 1080.

### C1 · Lâmina Ascendente (Rhen) → `art_lamina_ascendente.png`
Anexar: A1, A2 e A4 aprovadas

```
Stylized medieval fantasy hand-painted illustration, young adults with stylized anatomy and readable faces (no chibi proportions). Very dark brown outlines, thicker on the silhouette and thinner on inner details. Flat base color, localized light and crisp-edged simple shadow shapes; soft gradients only in atmosphere and magic glow. Warm palette: amber and ember orange #F28A38, golden magic #FFD879, blue-grey mist #8297A5, ivory #F4E7C9. One main gesture and one luminous focus. No blood.

Card illustration, 3:4 portrait. Character: Rhen Solbrand exactly as in the attached reference sheet (short messy copper-red hair, copper-brown riveted pauldrons, long dark blacksmith apron with chest pocket, steel vambrace on the right forearm, straight broadsword with copper crossguard, fire on the blade only). Action: a rising diagonal slash from low left to high right, the flaming blade leaving a bright orange arc that climbs upward, with a smaller second wave of embers trailing behind it; determined face clearly visible. Framing: waist-up, slight low angle, subject inside the central 76% of the width and between 8% and 82% of the height; both top corners and the top-left corner empty and dark; lower 18% low in detail. Background: cool blue-grey dusk sky and dark stone silhouettes in two or three simple color masses.

No text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

### C2 · Lança de Cristal (Ilsa) → `art_lanca_cristal.png`
Anexar: B1, B2 e B4 aprovadas

```
Stylized medieval fantasy hand-painted illustration, young adults with stylized anatomy and readable faces (no chibi proportions). Very dark brown outlines, thicker on the silhouette and thinner on inner details. Flat base color, localized light and crisp-edged simple shadow shapes; soft gradients only in atmosphere and magic glow. One main gesture and one luminous focus. No blood.

Card illustration, 3:4 portrait. Character: Ilsa Marévia exactly as in the attached reference sheet (warm brown skin, long dark braid over the left shoulder, petrol teal coat with gold trim and gold diamond motif, ivory front panel, wide bell sleeves). Action: she hurls a slender spear of ice-blue crystal made of light from her open right hand; the spear pierces and shatters a cracked stone shield in the background into faceted shards; ice-blue appears only in the spear and shards, her clothes keep their teal, ivory and gold colors. Framing: waist-up, three-quarter view, throwing arm extended, face visible, subject inside the central 76% of the width and between 8% and 82% of the height; both top corners and the top-left corner empty and dark; lower 18% low in detail. Background: deep teal night with blue-grey mist in two or three simple color masses.

No text, no letters, no numbers, no logos, no watermark, no frame, no UI.
```

---

## Rejeite a imagem se

- Rhen: cabelo que não é ruivo-cobre curto; sem avental longo ou sem ombreiras; fogo no corpo em vez de só na lâmina; capa, elmo ou barba.
- Ilsa: sem trança ou com cabelo solto; manto que não é petróleo com marfim e dourado; pele clara demais; chapéu, cajado ou arma.
- Idade, rosto ou proporção diferentes (chibi, mais velho, traços novos); estilo fotográfico ou contorno fino.
- Mãos com dedos a mais ou a menos.
- Qualquer texto, runa legível, logotipo ou marca d'água.

## Depois

Mande para mim as vistas aprovadas, ou as que ficaram em dúvida. Eu confiro com a ficha e escrevo o lote 2: as 4 cartas restantes, Corte Solar em alta resolução e as expressões.

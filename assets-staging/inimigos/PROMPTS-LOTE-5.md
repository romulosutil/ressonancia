# Prompts do Google Flow — Lote 5 (inimigos e chefe imersivos)

28/10/2026. Objetivo: dar vida aos inimigos sem rig de peças (o rig do lobo foi parado porque mexer as peças revela cortes). O app troca **poses inteiras** (espera → preparação do ataque → golpe), anima brilho, partículas e câmera por cima. Para isso, cada pose precisa ter **o mesmo enquadramento**: mesma escala, pés no mesmo lugar, figura inteira.

## Referências desta pasta

Envie e nomeie no Flow:
- `referencias/sprite_kael_v2.png` → **@kael**
- `referencias/sprite_eco_lobo_v2.png` → **@lobo**
- `referencias/sprite_sentinela_v2.png` → **@sentinela**
- `referencias/sprite_sentinela_ancestral.png` → **@ancestral** (30/10: a referência não existia nesta pasta; agora é o sprite aprovado sobre magenta liso #FF00FF, 952×1536)

## Regras comuns de sprite

- Retrato **2:3** (ou o que o Flow der; eu recorto), figura **inteira** com ~6% de margem, pés/patas visíveis, sem sombra no chão.
- **Mesmo tamanho e mesma posição dos pés** da imagem anexada: a figura ocupa a mesma altura do quadro, pés centrados embaixo.
- Fundo **verde liso #00FF00** (Kael, lobo, Sentinela). **Magenta #FF00FF** só para a Ancestral (tem verde no bronze).
- Sem texto, sem runa legível, sem marca d'água.

Prioridade: **Kael primeiro** (K1–K5), depois os inimigos comuns (E1–E3).

---

## K1 · Kael, preparando o golpe → `sprite_kael_preparo.png`
Anexar: @kael

```
Stylized dark fantasy game sprite, same rendering style, colors, armor and proportions as the attached Kael sprite: a colossal knight in black iron armor with bronze trim and rivets, spiked crown-like closed helmet with a glowing orange visor slit, torn burgundy cape, huge greatsword with a glowing ember edge. Pose: ATTACK WIND-UP — he raises the greatsword with both hands high over his right shoulder, body coiled and leaning back, cape flaring behind him, the ember edge of the blade brightening. Full body, three-quarter view facing the viewer's left like the reference, same scale and same feet position as the attached image, figure filling the same height of the frame, about 6% safe margin, feet fully visible. Uniform flat #00FF00 green background, no floor, no cast shadow, no scenery. No text, no letters, no logos, no watermark.
```

## K2 · Kael, golpe descendo → `sprite_kael_golpe.png`
Anexar: @kael, K1 aprovado

```
Stylized dark fantasy game sprite, same rendering style, colors, armor and proportions as the attached Kael sprite. Pose: ATTACK STRIKE — the greatsword slashes down diagonally toward the viewer's left, blade low and forward leaving a short arc of embers, body lunging forward with the front knee bent, cape whipping behind. Full body, same scale and same feet position as the attached images, figure filling the same height of the frame, about 6% safe margin, feet fully visible. Uniform flat #00FF00 green background, no floor, no cast shadow, no scenery. No text, no letters, no logos, no watermark.
```

## K3 · Kael, Fase 2 (espera) → `sprite_kael_fase2.png`
Anexar: @kael

```
Stylized dark fantasy game sprite, same rendering style, pose, scale and feet position as the attached Kael sprite, but TRANSFORMED for his second phase: deep glowing ember-orange cracks spreading across every armor plate as if the armor is barely containing fire inside, the visor slit and the crown spikes blazing bright orange-white, the torn burgundy cape now burning at its edges with small flames and rising embers, the greatsword engulfed in dark red-orange fire, a faint heat haze of sparks around him. Same silhouette so players recognize him. Full body, about 6% safe margin, feet fully visible. Uniform flat #00FF00 green background, no floor, no cast shadow, no scenery. No text, no letters, no logos, no watermark.
```

## K4 · Kael, Fase 2 preparando o golpe → `sprite_kael_fase2_preparo.png`
Anexar: K3 aprovado, K1 aprovado

```
Stylized dark fantasy game sprite, Kael in his transformed second phase exactly as in the first attached image (glowing ember cracks on all armor plates, blazing visor and crown, burning cape edges, flaming greatsword), in the ATTACK WIND-UP pose of the second attached image: greatsword raised with both hands high over his right shoulder, body coiled, cape flaring. Same scale and same feet position as the attached images, about 6% safe margin, feet fully visible. Uniform flat #00FF00 green background, no floor, no cast shadow, no scenery. No text, no letters, no logos, no watermark.
```

## K5 · Entrada do chefe (arte de abertura) → `bg_kael_entrada.jpg`
Anexar: @kael

```
Stylized dark fantasy key art, same rendering style as the attached Kael sprite. Vertical 9:16 dramatic boss reveal: Kael seen from a low angle, from the knees up, towering over the viewer, both gauntlets resting on the pommel of his greatsword planted in cracked stone, glowing orange visor slit staring down, torn burgundy cape billowing, a storm of ash and embers swirling around him, ruined gate and an orange-violet sky behind him, strong rim light. Composition: his helmet and visor between 15% and 35% of the height, centered; calm darker area in the lower 30% (the app places his name there). No text, no letters, no logos, no watermark, no frame, no UI.
```

---

## E1 · Eco-Lobo, bote → `sprite_eco_lobo_bote.png`
Anexar: @lobo

```
Stylized fantasy game sprite, same rendering style, colors and proportions as the attached ash wolf sprite: charcoal fur with glowing orange lava cracks, glowing eyes and fangs. Pose: BITE LUNGE — leaping forward toward the viewer's left, front paws reaching, jaws wide open, ears back, tail streaming behind, lava cracks glowing brighter. Same scale and same ground position as the attached image, all four paws visible, about 6% safe margin. Uniform flat #00FF00 green background, no floor, no cast shadow, no scenery. No text, no letters, no logos, no watermark.
```

## E2 · Sentinela de Lasca, martelo erguido → `sprite_sentinela_golpe.png`
Anexar: @sentinela

```
Stylized fantasy game sprite, same rendering style, colors and proportions as the attached stone guardian golem: blue-grey rock body, bronze plates, two-horned helmet, glowing orange ember veins, stone shield with geometric grooves, big stone hammer. Pose: HAMMER WIND-UP — hammer raised high over its head with one arm, shield held forward, body leaning back ready to smash, ember veins glowing brighter. Same scale and same feet position as the attached image, about 6% safe margin, feet fully visible. Uniform flat #00FF00 green background, no floor, no cast shadow, no scenery. No text, no letters, no logos, no watermark.
```

## E3 · Sentinela Ancestral, martelo erguido → `sprite_sentinela_ancestral_golpe.png`
Anexar: @ancestral

```
Stylized fantasy game sprite, same rendering style, colors and proportions as the attached elder stone guardian: blue-grey rock, oxidized verdigris bronze plates, broken right horn, dry moss, bright molten core in the chest, glowing ember veins, tall grooved stone shield, big stone hammer. Pose: HAMMER WIND-UP — hammer raised high over its head with one arm, shield held forward, body leaning back ready to smash, chest core flaring brighter. Same scale and same feet position as the attached image, about 6% safe margin, feet fully visible. Uniform flat magenta #FF00FF background, no floor, no cast shadow, no scenery. No text, no letters, no logos, no watermark.
```

---

## Rejeite se

- A figura muda de tamanho, de lugar ou fica cortada em relação à referência (a troca de pose "pularia" na tela).
- Kael com rosto visível, sem capa bordô, sem coroa de espinhos, ou com outra espada.
- Fundo que não seja verde/magenta liso, sombra no chão, cenário.
- Texto, runas legíveis, marca d'água.

Salve como K1–K5 e E1–E3 em `assets-staging/inimigos/referencias/` e me avise.

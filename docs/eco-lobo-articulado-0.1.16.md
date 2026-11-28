# Eco-Lobo articulado — 0.1.16

> **Histórico (0.4.0).** Este documento descreve o Eco-Lobo articulado (7 peças, cinemática inversa) da 0.1.16. O rig de peças do Eco-Lobo foi **aposentado na 0.4.0**: o lobo é hoje a pintura inteira (`sprite_eco_lobo_v2`) com a ficha visual `EnemyVisualSpec`, brilho, salto de ataque e poses (ver [imersão dos inimigos 0.4.0](imersao-inimigos-0.4.md)). Os scripts `preview-wolf-assembly.py`, `record-articulated-wolf.ps1` e `test-articulated-wolf-release.ps1` foram **removidos** em 29/10/2026 (cópia em `.work-backups`). Não use este documento como regra vigente.

## Direção

O pedido é dar movimento independente a cabeça, patas e cauda, com aparência de criatura viva. O Eco-Lobo de combate deixa de usar escala/cisalhamento da imagem inteira no idle. A pintura foi preparada em peças separadas; o renderizador compõe tronco, cabeça, quatro patas e cauda. Cada pata tem ombro/quadril, cotovelo/jarrete e pé, com cinemática inversa para conservar o apoio. A cauda tem dois ossos com pesos suaves e atraso na ponta.

A respiração altera o peito; a cabeça acompanha com pequenos movimentos de atenção em ritmo próprio; a cauda responde em frequência distinta; três pés se mantêm apoiados e a pata dianteira distante faz um pequeno reajuste ocasional. Não há caminhada estacionária contínua. O impacto conserva o recuo já existente e acrescenta resposta de pescoço, juntas e cauda. Pausa conserva o relógio e as poses; movimento reduzido e controle usam a pose neutra. A animação não consome RNG do motor.

O relatório anexado foi identificado como versão 0.1.15 / regras 5.0-B.2 / conteúdo 0.1.0. Esta revisão trata da apresentação; não altera o balanceamento, os comandos, o bot ou o schema de save.

## Arte e implementação

- Referência preservada: `android/app/src/main/res/drawable-nodpi/enemy_eco_painted.png`.
- Atlas final: `android/app/src/main/res/drawable-nodpi/eco_wolf_rig_atlas.png`, RGBA, 1774×887, gerado com `image_gen` integrado, transparência preservada, sem CLI/chave de API.
- O atlas inclui uma variante proximal de cauda de estudo. O renderizador usa a cauda completa com dois ossos, evitando sobrepor duas silhuetas enroladas. As peças são recortadas ao carregar o recurso Android, sem repintura do atlas.
- Render: `WolfRigSprite.kt`; geometria, IK e animação: `WolfRigMotion.kt`. Pixels das peças compartilhados em cache; buffers de malha e filtro pertencem a cada criatura. O atlas é fornecido por `WorldVisualAssets`, com fallback estático para criaturas sem rig.
- O relógio local é contínuo, sem reiniciar a cada respiração, para que cabeça e cauda não saltem ao usar períodos diferentes. Estado confirmado e alvos continuam separados da apresentação.
- Os tornozelos compensam a orientação da canela para manter a sola nivelada. As patas traseiras têm apoios separados em profundidade; a malha suaviza a transição entre quadril, joelho e pé.
- Referência técnica: [Canvas Android](https://developer.android.com/reference/android/graphics/Canvas), desenho de bitmaps e malha. Não há novo motor gráfico nem dependência externa.

## Prompt completo do atlas

```
Create a production game cutout puppet atlas from the reference Eco-Lobo. Reference role: character identity, charcoal ash fur, orange ember fissures, glowing amber eyes, painted detailed fantasy style. This is an 8-piece skeletal animation asset, NOT a pose sheet, NOT multiple whole wolves. Wide landscape 2:1 canvas, exact invisible grid FOUR COLUMNS x TWO ROWS of equal cells. Each part completely separate, centered inside its own cell with transparent empty padding on every side; actual alpha transparency everywhere outside fur. No text, labels, grid lines, floor, cast shadow, background or scenery.

Cell order left to right:
TOP ROW:
1. ONLY the torso/chest/shoulders/pelvis of this wolf in forward-facing three-quarter stalking view facing slightly left; NO head, NO legs, NO tail. Reconstruct fur naturally behind removed parts, rounded overlapping furry attachment stubs. Broad shoulder chest visible toward left/front, hip narrowing toward right/back.
2. ONLY the complete head including ears, muzzle, fangs, eyes and a short furry neck attachment; match the reference identity and camera angle, looking toward viewer slightly left. No torso or legs.
3. ONLY the near front leg, complete from broad shoulder attachment through elbow/wrist to big clawed paw, hanging vertically with a slight natural elbow bend, paw facing viewer.
4. ONLY the far front leg, complete upper shoulder to elbow/wrist to clawed paw, slightly slimmer, same view, vertical.

BOTTOM ROW:
1. ONLY the near hind leg, complete rounded thigh/hip attachment, natural bent canine hock and clawed paw, same three-quarter camera angle.
2. ONLY the far hind leg, complete thigh to bent hock and smaller clawed paw, same view.
3. ONLY the proximal half of the raised bushy tail, furry root at lower left, curving upward/right toward a broad furry overlapping joint at upper right. No torso.
4. ONLY the distal half of the same bushy tail, broad furry overlapping joint at lower left, rising then curling back left at the flame-shaped tip. No torso.

All eight pieces must have compatible perspective, lighting, charcoal-grey fur, vivid orange fissures and generous fuzzy joint overlaps, so they can be assembled into ONE coherent wolf using animated joints. Do not draw any duplicate whole animals. Maintain detailed painterly quality and natural animal anatomy, no mechanical or toy joints.
```

O atlas é uma nova arte derivada da referência por geração integrada; não é animação 3D nem um modelo anatômico volumétrico. As articulações e o movimento são calculados em tempo de execução no Android. A avaliação em telefone físico e de fluidez percebida depende de playtest; os resultados executados são registrados na validação do APK.

[Validação, capturas e vídeo Android](../entregas/VALIDACAO-APK-0.1.16.md).

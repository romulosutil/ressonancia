# Recursos do combate visual

21 de outubro de 2026 · APK 0.1.1

Os recursos abaixo foram produzidos com a ferramenta integrada `image_gen`, a partir das ilustrações locais existentes. Os PNGs finais foram copiados para o projeto e são empacotados no APK; o aplicativo não chama o serviço de imagens nem precisa de conexão ou chave.

## Arquivos finais

Todos estão em `android/app/src/main/res/drawable-nodpi/`. As três imagens de personagens foram conferidas como PNG RGBA com alpha zero no canto. O cenário é RGB opaco. As imagens foram inspecionadas visualmente no retorno da geração; isso não equivale a verificar a composição no Android.

| Arquivo | Dimensões | Função e imagem de origem |
|---|---|---|
| `sprite_kael_v2.png` | 1024 × 1536 | Kael separado, derivado de `bg_kael_combat.png` |
| `bg_kael_arena_v2.png` | 864 × 1821 | Cenário vazio, derivado de `bg_kael_combat.png` |
| `sprite_eco_lobo_v2.png` | 1142 × 1378 | Eco-Lobo separado, derivado de `enemy_eco_lobo.jpg` |
| `sprite_sentinela_v2.png` | 1084 × 1451 | Sentinela separada, derivada de `enemy_sentinela_lasca.jpg` |

Os originais foram preservados. Vila e Rastros continuam usando seus cenários locais. As cartas em movimento reutilizam as mesmas artes do leque; Postura, Investida e Prisão conservam as ilustrações provisórias já registradas no projeto.

## Prompts usados

### Kael separado

Use case: background-extraction. Edit target: the provided game illustration. Create a clean full-body transparent-background sprite of ONLY Kael, the central black-armored knight with spiked closed helmet, dark cape and ember sword. Preserve his identity, armor, pose, front three-quarter view, warm illustrated anime fantasy painting style and full silhouette including sword and feet. Remove ALL scenery, ruins, floor, sky and background, leaving actual alpha transparency, no solid backdrop, no checkerboard, no text. Center whole body with safe margin; crisp silhouette. Asset used as separately animated enemy in Android card RPG.

### Cenário sem Kael

Use case: precise-object-edit. Edit target: provided game illustration. Remove ONLY the central armored knight Kael and his cape and sword entirely. Reconstruct the stone plaza, distant ruins and warm sunset naturally where he stood. Preserve the original medieval ruined gate environment, camera angle, orange/violet dusk palette and illustrated fantasy style. Empty environment with clear central space to composite a separate enemy sprite. No characters, no creatures, no text, no UI. Portrait composition, full frame.

### Eco Lobo separado

Use case: background-extraction. Edit target: provided game illustration. Isolate ONLY the full dark grey ash wolf with glowing orange lava fissures, eyes and fangs as a transparent-background game sprite. Preserve identity, forward-facing three-quarter stalking pose, illustrated anime fantasy painting style and all four paws and tail. Remove ALL mountains, rocks, mist, floor and background. True alpha transparency, no solid color backdrop, no checkerboard, no text. Entire silhouette comfortably within frame. Used as separately animated enemy in Android card RPG.

### Sentinela separada

Use case: background-extraction. Edit target: provided game illustration. Isolate ONLY the full stone-and-bronze guardian golem with orange glowing fissures, horned helmet, hammer and shield as a transparent-background game sprite. Preserve identity, armor shapes, standing three-quarter pose and illustrated anime fantasy style. Remove ALL mountains, floating rocks, mist, floor and scenery. True alpha transparency, no solid backdrop, no checkerboard, no text. Entire body and equipment inside safe margins. Used as separately animated enemy in Android card RPG.

## Apresentação no aplicativo

`BattlefieldStage` posiciona os sprites como alvos reais em Compose, separados da imagem de cenário. Respiração, avanço, recuo, tingimento de impacto, efeitos, números e barras são produzidos em tempo de execução a partir dos eventos confirmados. Não são vídeos pré-renderizados nem screenshots usados como interface.

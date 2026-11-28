# Acabamento e presença dos oponentes — 0.1.10

22 de outubro de 2026 · revisão dos oito pontos relatados nos prints

## Ajustes da interface

- Hierarquia: com save, Continuar aventura é a ação dourada; Nova aventura usa ardósia. Ações auxiliares têm menor intensidade. Botões principais têm mínimo de 60 dp e secundários de 56 dp, com áreas compactas específicas para controles do combate.
- Seletores com várias linhas crescem com o conteúdo, reservando margens internas. Painéis compartilham uma área segura de 6 dp além do padding de cada conteúdo; as filigranas dos cantos foram reduzidas.
- A carta mantém a proporção 2:3 em qualquer espaço. O nome é medido dentro da placa, com até duas linhas, e as estrelas usam desenho vetorial regular. Miniaturas pequenas omitem o nome, mantendo a identificação acessível; o leitor mostra os detalhes completos.
- Seleção de herói com retrato grande, degradê, papel na dupla e indicação de escolha. Vida vem do catálogo vigente.
- Dicas curtas aparecem na própria tela, sem diálogo, escurecimento ou bloqueio. ✓ marca como lida; ⋮ oferece Dispensar dicas. Ajuda completa continua no leitor e no menu.
- Alvos válidos ganham luz de fundo, contorno e convite. Não há aplicação antecipada de dano.
- Os oponentes receberam novas pinturas, sem contorno grosso e com luz fria/brasas. O movimento ocioso de flutuação foi removido; impactos e investidas confirmados continuam. Inimigos vencidos deixam de anunciar ataques no painel e exibem um estado discreto.

As regras impressas nas referências não foram incorporadas. GDD 5.0 e catálogo `5.0-B.1` continuam vigentes; motor, bot, RNG e schema do save permanecem os mesmos.

## Assets e prompts

Gerados com a skill imagegen e a ferramenta integrada, com transparência solicitada. Os sprites anteriores foram usados como referência de identidade; os arquivos novos são irmãos, preservando os anteriores. As pinturas são assets provisórios locais para o APK offline.

### eco_painted

Referência de identidade: `sprite_eco_lobo_v2.png`. Asset incorporado: [enemy_eco_painted.png](../android/app/src/main/res/drawable-nodpi/enemy_eco_painted.png).

> Production game character cutout for an original cooperative fantasy card RPG, painterly cinematic dark-fantasy illustration with subtle anime character design. Reference is identity reference only; redesign the rendering, not the character identity. Rich painted forms, atmospheric soft edges, natural material response, controlled ember light and cool blue dusk fill. NO thick black cartoon outline, NO cel shading, NO pixel art, NO chibi, NO toy proportions, NO isolated RPG battle sticker aesthetic. Portrait 2:3 framing, low eye-level camera, imposing close presence, character fills canvas, genuinely transparent alpha outside silhouette, no frame, text, lettering, UI, ground platform or large halo. Subject: one Eco-Lobo, a large ash-grey wolf with glowing amber eyes and fine ember fissures through fur, powerful realistic wolf anatomy. Three-quarter frontal approach toward viewer, head and shoulder mass prominent, forelegs/paws visible near bottom, tail secondary behind body. Muzzle, wet nose, individually painted fur clumps, smoke only wisps near paws; most grey fur stays softly lit, orange cracks used sparingly. Not a fiery line drawing. Night medieval street lighting, no environment background.

### sentinel_painted

Referência de identidade: `sprite_sentinela_v2.png`. Asset incorporado: [enemy_sentinel_painted.png](../android/app/src/main/res/drawable-nodpi/enemy_sentinel_painted.png).

> Production game character cutout for an original cooperative fantasy card RPG, painterly cinematic dark-fantasy illustration with subtle anime character design. Reference is identity reference only; redesign the rendering, not the character identity. Rich painted forms, atmospheric soft edges, natural material response, controlled ember light and cool blue dusk fill. NO thick black cartoon outline, NO cel shading, NO pixel art, NO chibi, NO toy proportions, NO isolated RPG battle sticker aesthetic. Portrait 2:3 framing, low eye-level camera, imposing close presence, character fills canvas, genuinely transparent alpha outside silhouette, no frame, text, lettering, UI, ground platform or large halo. Subject: one Sentinela de Lasca, an imposing sentient slate-stone guardian in aged bronze armour, horned helmet, dim amber eyes, a cracked stone shield and heavy hammer. Three-quarter frontal stance, massive upper body fills central image, lower legs near bottom. Real weathered slate planes, patinated bronze, hairline ember seams mainly in chest, shield partly turned to create depth, realistic weighted stance. Cool forest-ruin dusk fill. No decorative plinth.

### kael_painted

Referência de identidade: `sprite_kael_v2.png`. Asset incorporado: [enemy_kael_painted.png](../android/app/src/main/res/drawable-nodpi/enemy_kael_painted.png).

> Production game character cutout for an original cooperative fantasy card RPG, painterly cinematic dark-fantasy illustration with subtle anime character design. Reference is identity reference only; redesign the rendering, not the character identity. Rich painted forms, atmospheric soft edges, natural material response, controlled ember light and cool blue dusk fill. NO thick black cartoon outline, NO cel shading, NO pixel art, NO chibi, NO toy proportions, NO isolated RPG battle sticker aesthetic. Portrait 2:3 framing, low eye-level camera, imposing close presence, character fills canvas, genuinely transparent alpha outside silhouette, no frame, text, lettering, UI, ground platform or large halo. Subject: Kael General das Cinzas, one tall intimidating adult knight in cracked charcoal steel armour with narrow ember eyes, high jagged crown-shaped closed helmet, tattered burgundy cloak and a long ember-forged sword. Waist and upper body prominent, lower legs just at bottom. Three-quarter frontal poised stance, sword held obliquely in foreground without leaving canvas. Sophisticated steel reflections, dark red cloth folds, ember lines restrained, cinematic villain presence and rich depth. Match dark ruined bell-tower arena with cold blue ambient illumination and warm ember rim.

## Verificação

Resultados e limites da compilação, emulador e capturas: [validação 0.1.10](../entregas/VALIDACAO-APK-0.1.10.md). O julgamento de acabamento e a experiência em telefone físico continuam sujeitos ao teste do autor.


Com fonte ampliada, os rótulos da confirmação são abreviados para manter a ação numa linha quando possível. Nome e Vida dos heróis têm áreas próprias; o alvo inclui figura e indicador, e o contorno acompanha essa mesma região. Os sinais de cooperação distinguem título e explicação com tamanho, peso e cor.


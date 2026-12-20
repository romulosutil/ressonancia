# Rodada 1 · Design visual: diagnóstico

Trabalhador: design (direção de arte aplicada à gameplay). Somente leitura; nada foi compilado nem jogado. As capturas são de `entregas/evidencias-0.7.0/feedback-0{1,2,3}-*` (S25 Ultra e API 35), as mais recentes que existem no repositório. A `5.0-J.5` não tem captura.

## (a) Achados

**A1. O Supremo pesa quase o mesmo que uma carta comum.** Dano de carta dura 900 ms e dano de Supremo ou Ressonância, 1050 ms (`CombatPresentation.kt:84`). A ação Supremo dura 580 ms (`:96`). O cut-in do Supremo usa a mesma faixa da carta Ouro, com o retrato do herói no lugar de uma arte própria (`TechniqueCutInPresentation.kt:68-72`, `:202`). Não existe `art_supremo_*` em `drawable-nodpi`. Quando o Supremo fica pronto, o botão ganha um aro de 1 dp com alfa 0,42 e um reflexo que some em 450 ms (`CombatReadyGlow.kt:23-35`). Nas capturas ele aparece como texto "Supremo 0/6", em fonte de 12 sp (`CombatScreen.kt:1569-1577`), sem medidor visual.

**A2. A Ressonância Dupla não tem cena própria.** `drawDuetResonance` (`VfxRenderers.kt:577-587`) sobrepõe o golpe de Rhen e a onda de Ilsa e escurece a tela em 22%. Falta o que a direção pede (§7): "duas fontes luminosas que se encontram num pulso de sino". O evento `DoubleResonanceTriggered` não gera cue (`VfxEngine.kt:139`, ramo `else`). O título "RESSONÂNCIA DUPLA" existe só como legenda (`CombatPresentation.kt:122`).

**A3. A quebra em dupla (J.5) acontece no texto e quase não aparece no campo.** O progresso é a linha "Quebra 2/3 · falta Ilsa" sob o inimigo (`DuoBreakPresentation.kt:66-69`, `EnemyStaging.kt:407`). O corpo do inimigo não muda a cada acerto. O estilhaço final (`drawBlowBroken`, `VfxRenderers.kt:810-836`) usa os sprites certos, mas dura 850 ms, tanto quanto `PackDispersed`. Não há banner nem pausa. O Lobo Alfa reaproveita o sprite do Eco-Lobo, maior e com luz de líder (`EnemyVisualSpec.kt:275`). Nem ele nem o lobo comum têm pose de preparo. Kael e as Sentinelas têm `*_preparo`.

**A4. É difícil ver quem ataca quem.** As intenções aparecem como "⚔ 12 → Rhen" em placas no alto (captura `depois-3-inimigos-tight.png`). Com três lobos, as placas se sobrepõem e ficam longe das fichas dos heróis. A ficha do herói só recebe marcador de alvo em especial telegrafado (`BattlefieldStage.kt:528`, `:654`). Rhen, alvo de 24 de dano, não mostra nada.

**A5. O golpe carregado é legível no chefe e fraco no resto.** Kael mostra "2/3 Carga" num ícone pequeno da barra (`depois-kael-360-font10.png`). O brilho e as faíscas da Carga existem (`EnemyImmersion.kt:57-63`, `:242`), mas os inimigos comuns não têm pose que diga "vai explodir".

**A6. O progresso rumo ao Supremo não tem feedback visual.** `SparkGained` dura 280 ms e não gera VFX (`VfxEngine.kt:139`). A fusão, que é o motor do Supremo, termina sem mostrar que encheu alguma coisa.

**A7. Na mão, as técnicas de Rhen se confundem.** Na captura da vila, Investida, Postura e Impacto mostram Rhen frontal de armadura marrom com enquadramento parecido. Os nomes aparecem cortados ("Investi", "Ponte Fl"). O ícone de função existe, mas é pequeno no canto. Bronze e Prata se distinguem bem pelo metal.

**A8. A vitória é tímida para um jogo de dupla.** A tela mostra "VITÓRIA!" sobre o cenário vazio e duas fichas com Vida (`vitoria-api35.png`). Nenhum dos heróis comemora.

**A9. Itens a conferir.** Na captura `depois-vila-2-lobos.png`, os sprites dos lobos não aparecem, só as placas. Isso pode ser do ambiente de captura; o frontend deve confirmar. A tela de bênção (`bencao-3-cartas.png`) está boa: medalhões pintados, cor por dono e selo "Só em cooperação".

Síntese: o "vazio" vem em boa parte do ritmo e da ênfase. Os três momentos cooperativos (Supremo, Ressonância, Quebra) têm duração, tamanho e enquadramento parecidos com os de uma carta comum. O jogador não sente a escalada.

## (b) Propostas

**DS-1 · Ameaça recebida na ficha do herói** (P)
- Problema: A4.
- Mudança: na ficha de cada herói, uma etiqueta "⚔ 24 · 2 inimigos" que soma os `damageComponents` anunciados pelo motor, sem modificadores. A ficha ganha tom de perigo quando o herói é alvo. Ao tocar a etiqueta, as placas dos inimigos que miram aquele herói acendem. O marcador de especial atual (`special-target:*`) continua.
- Impacto: alto. Defender, usar Guarda ou dar Ponte vira uma decisão visível.
- Arquivos: `BattlefieldStage.kt:522-660`, `BattleHud.kt`.
- Verificar: captura de 3 lobos em 360 dp com fonte 1,5×. O teste de UI compara a soma com as intenções do estado.
- Risco: parecer prévia de dano. Rotular como "anunciado" e não calcular Guarda: a prévia é do motor.

**DS-2 · Supremo como clímax** (M)
- Problema: A1 e A6.
- Mudança:
  1. Cut-in próprio do Supremo em tela inteira, por cerca de 1,4 s: fundo escurecido, arte do Supremo (ver assets; até ela existir, o retrato em tela cheia), o nome em Alegreya grande e `vfx_ember_burst` (Rhen) ou `vfx_arcane_aura` (Ilsa) atrás. A duração do quadro sobe de 1050 para cerca de 1500 ms; é tempo de apresentação, sem mexer no motor.
  2. O momento em que o Supremo "acende": um único `vfx_blessing_seal` com aura sobre o botão no início do turno em que fica pronto, no lugar do aro de 1 dp.
  3. `SparkGained`: um mote dourado (`drawSoftLightMote`) voa da fusão até o botão.
  4. O botão mostra 6 losangos de progresso, na mesma linguagem dos três losangos de ação.
- Arquivos: `TechniqueCutInPresentation.kt`, `CombatPresentation.kt:84-96`, `VfxEngine.kt`, `CombatReadyGlow.kt`, `CombatScreen.kt:1560`.
- Verificar: `VfxStyleGuardrailTest` verde, captura do cut-in em 360 e 414 dp, movimento reduzido mostrando só o estado final, tempo total do replay medido.
- Risco: replay mais longo. O tempo extra vale só para Supremo, Ressonância e Quebra.

**DS-3 · O "momento da dupla"** (M)
- Problema: A2 e A3.
- Mudança: uma apresentação comum à Ressonância Dupla e à Quebra.
  - Os retratos de Rhen e Ilsa entram pelas laterais e se encontram no centro, em cerca de 300 ms.
  - Um pulso de sino com `vfx_arcane_aura` dourado, seguido de um hitstop de 90 ms e do VFX atual.
  - Legenda "RESSONÂNCIA DUPLA" ou "GOLPE QUEBRADO!" em Alegreya.
  - A cue passa a nascer do `DoubleResonanceTriggered` e do `EnemyBlowBroken`.
- Arquivos: novo composable irmão de `TechniqueCutInPresentation`, `VfxEngine.kt`, `CombatPresentation.kt:105`.
- Verificar: `DuoBreakCaptureTest` ampliado com uma captura no meio da apresentação; movimento reduzido mostra o quadro final estático.
- Risco: repetição. Só dispara uma vez por turno.

**DS-4 · A quebra visível no corpo do inimigo** (P/M)
- Problema: A3 e A5.
- Mudança: enquanto há golpe carregado, uma aura de Carga fica sobre o sprite (o `glow` atual, mais forte). Cada acerto que conta para a quebra deixa uma marca persistente da cor do herói: brasa para Rhen (`vfx_hit_sparks` com tinta Brasa) e ciano para Ilsa (`vfx_ice_shatter` com alfa baixo). Assim, "falta Ilsa" se lê sem texto. A linha de texto continua para acessibilidade.
- Arquivos: `EnemyImmersion.kt`, `EnemySceneVisuals.kt`, `DuoBreakPresentation.kt`.
- Verificar: capturas em 0/3, 2/3 e quebrado; a descrição de acessibilidade continua igual.
- Risco: depende de a J.5 seguir (decisões DQ). Sem a J.5, a aura de Carga sozinha já resolve o A5.

**DS-5 · Função legível na faixa exposta da mão** (P)
- Problema: A7.
- Mudança: ícone de função pintado (`ic_role_*_painted`) cerca de 20% maior na faixa exposta e uma pequena aba na cor da função (§5.3), sem colorir a borda inteira. O nome curto não é cortado no meio da palavra: usar a abreviação do catálogo ou omitir o nome.
- Arquivos: `CombatHandComponents.kt`, `BattleCardSlot.kt`, `GameDesignSystem.kt`.
- Verificar: leque em 320/360/414 dp, conferido também em tons de cinza (§8).
- Risco: tocar o leque aprovado. A geometria e as áreas de toque não mudam.

**DS-6 · Vitória com a dupla** (P)
- Problema: A8.
- Mudança: os dois retratos sobem lado a lado sob o título, com a mesma convergência do DS-3 (reaproveitada), e uma linha "Momento da luta" (ex.: "Ressonância decisiva", já existente em `BattlePlaybackScreen.kt:504`).
- Arquivos: `BattlePlaybackScreen.kt` e a tela de fim.
- Verificar: `FinishLayoutTest` e captura.
- Risco: baixo.

## Assets que faltam

**Precisam existir de verdade:**
1. **Supremo de Rhen e de Ilsa:** `art_supremo_rhen` e `art_supremo_ilsa`, 720×1080, no traço de `arte-cartas-anime.md`, com corpo inteiro em escorço.
   - Rhen: espada carregada de brasa erguida em diagonal, grito, onda de choque, avental de ferreiro visível. Só a espada.
   - Ilsa: mãos abertas, fios e órbitas dourados e marfim convergindo, trança em movimento.
   - O figurino não muda. Servem à carta U e ao cut-in.
2. **Ressonância Dupla:** `art_ressonancia_dupla`, 1080×720, horizontal. Os dois de costas um para o outro; a brasa e o fio dourado se encontram num pulso de sino. Usa o fundo frio da Câmara.
3. **Preparo do Eco-Lobo:** `sprite_eco_lobo_preparo` e `_glow`, na mesma folha e no mesmo enquadramento de `sprite_eco_lobo_v2`. Lobo agachado, fissuras de brasa incandescentes, boca aberta. Serve também ao Alfa. Necessário só se a J.5 for adotada.

**Podem esperar:**
- `vfx_fissure_crack.webp`: 512×512, RGBA, contorno `#2A1A12`. Até lá, o DS-4 reaproveita `ice_shatter` e `hit_sparks`.
- Arte própria do Lobo Alfa.
- Arte de vitória da dupla.
- P10 (Voltéria).
- P28 (variantes Prata e Ouro de `GOLPE_DE_FORJA`).
- Variedade de pose nas técnicas de Rhen: o DS-5 cobre o mínimo.

## (c) O que não mexer

- O leque de seis cartas, sua geometria e as áreas de toque.
- As molduras pintadas `ui_solvarra_*`, Alegreya/Alegreya Sans e a paleta.
- O figurino dos heróis.
- O cut-in das cartas comuns: funciona e não deve crescer.
- Os sprites `vfx_*` atuais, o `VfxStyleGuardrailTest` e a proibição de `drawCircle(Stroke)` + `drawLine`.
- A tela de bênção.
- Motor, dano, RNG e IDs físicos: as durações acima são só de apresentação.

## (d) Dependências

- **Game design:** decisões DQ-1 a DQ-4 da J.5. Os DS-3 e DS-4 dependem delas; o DS-2 não.
- **UX:** onde mostrar a ameaça do DS-1 e quanto tempo extra de replay é aceitável.
- **Storytelling:** nomes e grito dos Supremos.
- **Frontend:** implementar e conferir o A9.
- **Produto:** os assets 1 a 3 pedem geração de imagem (cota de IA, ver P10).

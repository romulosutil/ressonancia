# Feedback 01 — Tipografia e legibilidade no combate

Projeto: `C:\Users\sutil\dev\Pessoal\rpg-coop`. Jogo Android em Kotlin com Compose.

## Origem

Apontamento de testador em print da luta contra 2 Eco-Lobos na Vila: *"pelo amor aumenta essa tipografia 😭😭"*.

## Leitura obrigatória antes de editar

- `AGENTS.md`, `README.md` e `docs/ROADMAP.md`
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/BattlefieldStage.kt`
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/BattleHud.kt`
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/FirstMatchTipPrompt.kt`
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/CombatQuickSelection.kt`
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/CombatScreen.kt`
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/GameDesignSystem.kt`
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/EnemyStaging.kt`
- Testes: `BossStagingVisualTest.kt`, `LargeFontWordSafeLabelsTest.kt`, `ApprovedCombatLayoutTest.kt`, `BattleFeedbackCaptureTest.kt`

## Diagnóstico no código atual

1. **HUD dos inimigos (`EnemyBattleLabel` em `BattlefieldStage.kt` e `EnemyIntentionLine` em `BattleHud.kt`):**
   - Nome (`Eco-Lobo 1`): `12.5.sp`/`13.5.sp` (`10.sp` com 3 inimigos / `tight`).
   - Vida (`45/90`) e Guarda: `10.sp` / `9.5.sp` (`8.5.sp` em `tight`).
   - Intenção (`+5 Dano`): `10.5.sp` (`9.5.sp` em `tight` / `9.sp` em `compactLargeFont`), com ícone de `10–11.dp`.
   - Status (`Estilhaçar · Resistência`): `9.5.sp` sobre scrim radial suave, perdendo contraste em trechos claros da Vila/Ruínas.
2. **Barra dos heróis (`BattlefieldStage.kt`):**
   - Nome (`Rhen` / `Ilsa`): `15.sp` (`12.5.sp` em `compactHeroBar`).
   - Vida (`61/80`), Guarda (`0`) e Centelhas (`2/6 U`): `10.sp` (`9.sp` em `compactHeroBar`); `"Alvo"` em `9.sp` (`8.5.sp`).
3. **Faixa de dica (`FirstMatchTipPrompt.kt`):**
   - `? Leia a intenção` em `12.sp` com cor `world.muted` e fundo `world.background.copy(alpha = .62f)`, pouco legível na arena.
4. **Controles de mão e cartas (`CombatQuickSelection.kt`, `CombatScreen.kt`, `GameDesignSystem.kt`):**
   - Resumo rápido da carta selecionada em `11.sp`, título em `13.sp`, botões `Mover`/`Ler` em `11.sp`.
   - Fila `CompactPlanQueue` com textos em `9.sp`–`10.sp` e rodapé `BottomCombatActionBar` em `10.sp`–`12.sp`.
   - Título na carta (`FittedCardTitle` em `GameDesignSystem.kt`) limitado ao teto `preferred = 10` em cartas normais.

## Passos (somente `:app`; sem alterar `:core` nem `:server`)

1. **Aumentar o HUD dos inimigos (`BattlefieldStage.kt`, `BattleHud.kt`):**
   - Em `EnemyBattleLabel`, elevar a escala mantendo leitura imediata em `360×640 dp`:
     - Nome: `14.sp`–`15.5.sp` (`12.sp` em `tight` com 3 inimigos).
     - HP e Guarda: `12.sp`–`12.5.sp` (`10.5.sp`–`11.sp` em `tight`) com `FontWeight.SemiBold`/`Bold`.
     - Status: `11.5.sp`–`12.sp` (`10.5.sp` em `tight`).
   - Em `EnemyIntentionLine`, elevar a intenção para `12.sp`–`12.5.sp` (`11.sp` em `tight`, `10.5.sp` em `compactLargeFont`) e o ícone de papel para `13.dp`–`14.dp`.
   - Reforçar o scrim radial de contraste atrás do `EnemyBattleLabel` e a sombra dos textos para leitura nítida sobre o piso/prédios da Vila e das Ruínas.
   - Atualizar o `estimate` de `labelBandHeight` (`254`) e o fallback `measuredDp` (`438`) em `BattlefieldStage.kt` para acompanhar a altura nova sem que o rótulo invada os sprites.
2. **Aumentar a barra dos heróis (`BattlefieldStage.kt`):**
   - Elevar nome para `16.sp` (`13.5.sp` em `compactHeroBar`), e HP, Guarda, Centelhas (`2/6 U`) e `"Alvo"` para `12.sp`–`12.5.sp` (`10.5.sp`–`11.sp` em `compactHeroBar`), com `FontWeight.SemiBold` nos números e maior contraste para as Centelhas.
   - **Trava obrigatória (P36):** preservar `tightBossLargeFont` e comprovar que, com Kael a `360×640 dp` e `font_scale = 1.5`, a caixa (`>= 165 dp`) e a pintura (`>= 158 dp`) de Kael continuam acima dos pisos sem truncamento nem sobreposição.
3. **Melhorar a faixa de dica (`FirstMatchTipPrompt.kt`):**
   - Subir o texto de `? ${tip.title}` para `13.5.sp`–`14.sp`, trocar `world.muted` por `world.text` e elevar a opacidade do fundo para `0.78f`–`0.82f`.
4. **Ajustar seleção rápida, fila e título das cartas (`CombatQuickSelection.kt`, `CombatScreen.kt`, `GameDesignSystem.kt`):**
   - Em `QuickCardSelection`: título `14.sp`–`14.5.sp`, resumo de efeito `12.5.sp`–`13.sp` e botões `Mover`/`Ler` `12.5.sp` (mantendo a altura fixa de `plan-controls` para a mão não pular ao tocar numa carta).
   - Em `CompactPlanQueue` e `BottomCombatActionBar`: elevar textos de `9–10.sp` para `11.sp` na fila e `12–13.sp` no rodapé.
   - Em `FittedCardTitle` (`GameDesignSystem.kt`): elevar o teto `preferred` de `10` para `12` em cartas normais, mantendo o auto-shrink que impede overflow.
5. **Preservar invariantes de acessibilidade e testes:**
   - Todas as áreas tocáveis seguem `>= 48.dp`.
   - Usar `WordSafeText` onde houver risco de quebra de palavra e manter todas as `testTag`s e semânticas de TalkBack.

## Verificação obrigatória

- Bateria JVM completa (`--rerun-tasks`):
  - `:core:test` (deve permanecer inalterado, `git diff android/core` vazio)
  - `:server:test`
  - `:app:testDebugUnitTest`
- `:app:lintDebug` com `0` erros.
- Em emulador (`360×640 dp`) e/ou aparelho físico, com `font_scale = 1.0` e `font_scale = 1.5`:
  - `BossStagingVisualTest`
  - `ApprovedCombatLayoutTest`
  - `LargeFontWordSafeLabelsTest`
  - `EnemyImmersionVisualTest`
  - `BattleFeedbackCaptureTest`
- Inspecionar capturas reais antes/depois em `entregas/evidencias-0.7.0/` para:
  1. Vila (2 Eco-Lobos);
  2. Encontro com 3 inimigos (`tight`);
  3. Chefe Kael (`360×640 dp` em fonte `1.5×`).

## Roadmap, Floorplan e higiene (obrigatório ao fechar)

Conforme `AGENTS.md`:
1. Atualizar `docs/ROADMAP.md` (linha de estado, testes por módulo, o que foi ou não verificado em aparelho e `"Última atualização"`).
2. Atualizar o mapa Floorplan: `.\scripts\floorplan.ps1 refresh`, `describe` para arquivos novos ou marcados (em português, para leitor não técnico), atualizar `android/floorplan/recent-work.json` e rodar `build`.
3. Rodar `.\scripts\higienizar.ps1` (simulação) e `.\scripts\higienizar.ps1 -Aplicar` após conferir alvos.

## Não faça

- Não altere `:core` nem `:server` (regras, números de dano, catálogo ou goldens).
- Não deixe texto truncado ou quebrando no meio da palavra em `360×640 dp` com fonte `1.5×`.
- Não quebre os pisos de altura do Kael da P36.
- Não trate verificação em documento/JVM como teste em aparelho.

## Pronto quando

- Todos os textos de leitura rápida do combate (HP, Guarda, Intenção, Status, Centelhas, Dica e Seleção Rápida) subiram de patamar com contraste nítido.
- `360×640 dp` em `font_scale = 1.0` e `1.5` passa sem truncamentos nem violação da P36.
- Bateria JVM, lint e suítes visuais instrumentadas estão verdes com capturas inspecionadas.
- Roadmap, Floorplan e higiene estão atualizados.

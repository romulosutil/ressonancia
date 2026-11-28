# I2 — Relatório de implementação (usabilidade, acessibilidade e game feel)

27 de outubro de 2026. Escopo: somente `android/app/**`. Compilado: `:app:testDebugUnitTest` e `:app:compileDebugAndroidTestKotlin` (BUILD SUCCESSFUL). Testes instrumentados (androidTest) só foram compilados; nada foi executado em aparelho/emulador nem com TalkBack.

Contagem de testes JVM do módulo app: antes 122, depois 125 (todos verdes, 0 falhas). androidTest: +1 classe nova com 12 testes (compilam, não executados).

## Arquivos (todos em `android/app/src/`)

Criados:
- `main/kotlin/br/com/ressonancia/prototype/ui/ConfirmationDialogs.kt` (`ReplaceSaveDialog`, Cancelar/Substituir, tags `replace-save-dialog|cancel|confirm`).
- `androidTest/kotlin/br/com/ressonancia/prototype/ui/UsabilityAccessibilityTest.kt`.

Alterados:
- `main/.../ui/HomeAndAdventureScreens.kt` (UX-01, UX-02, UX-05)
- `main/.../MainActivity.kt` (passa `hasValidSave` às duas telas)
- `main/.../ui/CombatScreen.kt` (UX-02 reiniciar, UX-07 toast, UX-04 menu, A3-01 chamadas)
- `main/.../ui/CombatDecisionDialogs.kt` (UX-06 leitor de carta, UX-04 Desfazer/Desmarcar)
- `main/.../ui/CombatPlaybackAndHelpComponents.kt` (UX-06 modal de regras)
- `main/.../ui/CombatQuickSelection.kt`, `main/.../ui/FirstMatchTipPrompt.kt` (UX-04)
- `main/.../ui/NarratedAdventureScreen.kt` (UX-13)
- `main/.../ui/CombatTouchDrag.kt` (A3-01)
- `main/.../ui/BattlefieldStage.kt` (A3-12)
- `main/.../ui/WolfRigSprite.kt` (A3-06)
- `test/.../ui/CombatTouchDragTest.kt`, `test/.../ui/VisualPlanningAndNarrationTest.kt` (testes JVM novos)
- `androidTest/.../ui/WolfRigRenderingTest.kt` (espera o atlas assíncrono antes de comparar quadros)

Nada fora de `android/app` foi alterado (exceto este relatório). Sem mudança em regras, formato de save/sala/protocolo, nem `core/` ou `server/`.

## Por item

1. **UX-01 (feito).** `PassDeviceScreen`: o texto (título, "Vez de…", subtítulo, notas) fica numa coluna com `verticalScroll` e `weight(1f, fill = false)`; o botão "Sou X · Minha vez" fica fixo abaixo, fora da rolagem. O painel continua centralizado quando tudo cabe. Tag nova `pass-device-scroll`. Teste: `UsabilityAccessibilityTest.passDevice320dpFont200`, `passDevice320dpFont130`, `passDevice360dpFont200`, `passDevice414dpFont130` (botão exibido, dentro da janela e clicável; `Density` com `fontScale`).
2. **UX-02 (feito).** Diálogo `ReplaceSaveDialog` (mesmo padrão `Dialog` + `GameSurface` do `CombatOptionsModal`). "Entrar na Taverna do Elo" (`ModeAndHeroSetupScreen`, novo parâmetro `hasValidSave`) e "Experimentar este combo" (`ReferenceScenariosScreen`, novo parâmetro `hasValidSave`) perguntam quando há save; sem save, fluxo direto. "Recomeçar a aventura" no menu de opções do combate e no diálogo de derrota/vitória (só no modo local; no remoto o botão é "Voltar ao início" e continua direto) pergunta sempre. Cancelar não chama o ViewModel. "Nova aventura" da Home só navega para a configuração, e a pergunta fica no botão final de lá. Testes: `newAdventureAsksBeforeReplacingTheSaveAndCancelDoesNotStart`, `newAdventureStartsDirectlyWhenThereIsNoSave`, `trainingAsksBeforeReplacingTheSaveAndCancelDoesNotLaunch`, `restartAdventureFromCombatOptionsAsksFirst` (contador via delegação de `CombatActions`). Não coberto: o botão "Nova aventura" da tela de encerramento (`NarratedAdventureScreen.kt:163`), que chama `restartEntireAdventure` após o fim; não estava na lista e a aventura ali já terminou.
3. **UX-05/06/07 (feito).** UX-05: cinco linhas de `Switch` viraram `SettingToggleRow` (`Modifier.toggleable(role = Role.Switch)` na linha inteira, `Switch(onCheckedChange = null)`, altura mínima 56 dp, tags `setting-toggle:*`). UX-06: `contentDescription = "Fechar"` nos ✕ do leitor de carta e do modal de regras (o de Supremo já tinha "Fechar Supremo"). UX-07: o toast de erro ganhou `liveRegion = Assertive`, papel de botão, `onClickLabel = "Fechar aviso"`, rótulo visível "Fechar ✕" e altura mínima de 48 dp (a faixa do toast cresce de ~30 para 48 dp enquanto o aviso existe); sem auto-dispensa. Testes: `settingsSwitchesMergeTheirLabelAndReflectState`, `rejectionToastIsAnnouncedAssertivelyAndClosesWithAnAccessibleTarget`, `combatMenuAndSelectionControlsKeepTheMinimumTouchTarget` (confere "Fechar" no leitor). O ✕ do modal de regras não tem teste novo (caminho até ele não foi montado).
4. **UX-13 (bug confirmado e corrigido).** Com `reducedMotionEnabled` e voz sem tocar, o `LaunchedEffect` do relógio não animava, `position` ficava 0 e `captionAt` devolvia a primeira frase para sempre. Agora, em movimento reduzido, um relógio discreto (`reducedCaptionMs`, só muda de estado quando a próxima frase começa; a imagem continua parada porque `progress` segue 0) avança a legenda sem animação. Novo helper `NarrationClip.nextCaptionStartAfter`. Testes: JVM `VisualPlanningAndNarrationTest.reducedMotionCaptionClockWalksEverySentenceWithoutVoice`; androidTest `captionAdvancesWithReducedMotionAndSilentNarrator`.
5. **A3-01 (feito).** `findCombatDropDestination` ganhou o parâmetro opcional `enemyPaintOrder` (ids de baixo para cima, vindo de `enemyPaintOrder(enemies)`, que usa `enemyGroundPose().zIndex` e a ordem de slot, a mesma ordem de pintura do `BattlefieldStage`). Entre alvos sobrepostos vence o desenhado por cima; sem ordem, vence o de centro mais próximo do ponteiro; nunca mais a ordem de iteração do mapa. Inimigos agora têm prioridade sobre herói/parceiro quando as caixas se cruzam. Chamadas em `CombatScreen.kt` atualizadas (hover e soltura). Testes JVM novos: `overlapping enemies resolve to the sprite painted on top, whatever the map order` e `overlapping enemies without draw order fall back to the nearest centre`.
6. **A3-12 (feito).** Caixa do texto de impacto: de 180x85 dp fixos para `min(180 dp * fontScale, largura da arena)` x `85 dp * fontScale` (fontScale >= 1). A arena e a posição central do texto não mudaram. Teste: `impactFeedbackFitsInsideTheArenaWithLargeFont` (fontScale 1,5, sem `didOverflowHeight`, dentro da arena).
7. **UX-04 (parcial, só os seguros).** 48 dp: menu do combate (44 para 48), cancelar seleção (40 para 48), "?" da dica compacta (40 para 48), "⋮" da dica (32 de largura para 48), "Desfazer movimento grátis", "Desfazer" da ação e "Desmarcar" descarte (agora clicáveis com papel de botão, `onClickLabel` e mínimo 48 x 48). Teste: `combatMenuAndSelectionControlsKeepTheMinimumTouchTarget` (menu, "Opções das dicas", "Cancelar seleção"). Não foram alterados: faixas da mão (`CombatHandComponents`, geometria de arrasto) e os encaixes `hand-insert:*` de 28 dp; "Desfazer" do diálogo do plano não tem teste novo.
8. **A3-06 (feito).** O atlas do Eco-Lobo não é mais decodificado durante a composição: `produceState` com `Dispatchers.Default`, usando o cache (`LruCache`) se já aquecido. Enquanto decodifica, nada é desenhado; depois o desenho é idêntico. Novo `wolfAtlasReady()` interno; `WolfRigRenderingTest.staticAssemblyKeepsEveryPartStillUntilAnatomyApproval` passou a esperar o atlas (`waitUntil`) antes de comparar quadros. Não medi StrictMode nem a primeira batalha.
9. **A3-02 (pulado).** A preferência de movimento reduzido está no save serializado (`SaveSnapshot.reducedMotionEnabled` e `AppPreferencesSnapshot.reducedMotionEnabled`, `persistence/SaveRepository.kt:20,41`). Conforme a regra da tarefa, não foi mexido. Sugestão para quem decidir: mudar para tri-estado exige migração de save, tarefa fora do escopo de `app/` puro.

## Para quem executar os androidTests

`UsabilityAccessibilityTest` (12 testes) e `WolfRigRenderingTest` precisam de emulador. Pontos que podem exigir ajuste fino ao rodar: nome/texto dos botões do modal de combate ("Opções de combate", "Recomeçar a aventura"), e `captionAdvancesWithReducedMotionAndSilentNarrator`, que depende de `mainClock.advanceTimeBy` avançar o `delay` do `LaunchedEffect`.

## Não feito / pendências

- UX-03, UX-08 (harness de matriz de fonte), UX-09 a UX-12, UX-14 a UX-17, A3-03 a A3-05, A3-07 a A3-11, A3-13 a A3-15: fora da lista desta tarefa. (A3-13 foi coberto de fato por UX-05.)
- Faixas da mão <48 dp e encaixes `hand-insert`: deliberadamente intocados.

## Revisão do orquestrador (rodada 2)

- **Falha `combatMenuAndSelectionControlsKeepTheMinimumTouchTarget` (44 dp em "Cancelar seleção"): corrigida.** Causa: `GameSurface` aplica `padding(6.dp)` fixo; dentro da barra `plan-controls` de 56 dp sobravam 44 dp. `GameSurface` ganhou o parâmetro `contentPadding` (padrão 6 dp, demais chamadas inalteradas) e `QuickCardSelection` usa 4 dp, deixando 48 dp livres. A altura da barra `plan-controls` não mudou (o teste agora também afirma `plan-controls >= 56 dp`), então a mão não se move. O teste confere também "Ler carta e opções" e o "Mover" (`drop-slot:-1`, quando exibido) com >= 48 dp. Não executado em emulador.
- **`DamageAccountingPresentationTest` (texto "3 em Vida · 2 na Guarda · 5 excesso"): não parece regressão minha, só por leitura.** Esse caminho é `frame == null` em `BattlePlaybackScreen` (painel de leitura de 128 dp), arquivo que não toquei; o texto de impacto de `BattlefieldStage` (A3-12) só aparece com `frame != null` e `CombatPlaybackAndHelpComponents` teve apenas um `semantics` no ✕. O número vem de `GameEngine.resolveTurn` e o diff do backup mostra que `core/` mudou em paralelo (`GameEngine.kt`, `EnemyRules.kt`, `CombatModels.kt`, `EventsAndResults.kt`), o que pode alterar hp/guarda/excesso da conta. Hipótese a confirmar rodando o teste com o `core/` do backup.
- Comando final: `:app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest` BUILD SUCCESSFUL (testes JVM do app: 125, 0 falhas).

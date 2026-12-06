# Feedback 02 — Eliminar o flash de menos de 1s após o fim do turno

Projeto: `C:\Users\sutil\dev\Pessoal\rpg-coop`. Jogo Android em Kotlin com Compose.

## Origem

Apontamento #1 do testador: *"Após o final do turno tem uma tela que aparece por menos de 1 seg e parece um bug."*

## Leitura obrigatória antes de editar

- `AGENTS.md`, `README.md` e `docs/ROADMAP.md`
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/BattlePlaybackScreen.kt`
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/BattlefieldStage.kt`
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/CombatScreen.kt`
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/RessonanciaViewModel.kt`
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/JourneyMap.kt`
- Testes: `BattlePlaybackAutoAdvanceTest.kt`, `BattlePlaybackFlowTest.kt`, `BattleCoopPlaybackTest.kt`, `DamageAccountingPresentationTest.kt`, `JourneySceneTest.kt`

## Diagnóstico no código atual

1. **Causa direta no fim de cada turno normal (`380 ms` de tela esvaziada):**
   - Em `BattlePlaybackScreen.kt` (`L170-176`), ao terminar o último passo do replay (`frame == null`) com `autoAdvance == true` (`CombatPhase.PLANNING`), um `LaunchedEffect` aguarda `380 ms` (`120 ms` com movimento reduzido) antes de chamar `latestContinue()`.
   - Durante esses `380 ms`, o layout desmonta os elementos do replay e exibe uma tela quebrada/vazia:
     - `BattlefieldStage.kt` (`L484-505`) esconde o slot da carta (`cardSpace`, `118–148 dp`) e `BattleTurnBanner`, fazendo a arena saltar verticalmente de repente;
     - `BattlePlaybackScreen.kt` (`L358-388`) mantém o `GameSurface` da legenda visível porém vazio (`if (visibleFrame != null || !autoAdvance)` fica falso);
     - `BattlePlaybackScreen.kt` (`L393-431`) substitui a barra de 4 botões por um `Spacer(52.dp)` vazio.
   - Em seguida, o `AnimatedContent` de `200 ms` (`planning-replay` em `CombatScreen.kt`, `L107-110`) anima a saída dessa tela esvaziada até voltar ao planejamento.
2. **Segundo caso parecido entre atos (`780 ms`):**
   - Em `JourneyMap.kt` (`TRAVEL_MS = 780`), `JourneyMapTraversal` abre um `Dialog` de travessia do mapa por `780 ms` com o texto `"Toque para seguir"` e o fecha automaticamente rápido demais para leitura, também parecendo um flash/bug.

## Passos (somente `:app`; sem alterar `:core` nem `:server`)

1. **Corrigir o fim automático do replay (`BattlePlaybackScreen.kt`, `BattlefieldStage.kt`, `CombatScreen.kt`):**
   - Quando `autoAdvance == true` (`shouldAutoAdvancePlayback(result.nextState.phase, autoAdvanceNormalTurns)`), **nunca** renderizar o estado intermediário vazio (`frame == null` sem carta, sem legenda e sem controles).
   - Preservar a geometria estável do último frame (slot da carta, última legenda visível ou fade limpo) caso haja breve respiro visual no último passo (`0–160 ms` com o último frame ainda íntegro), ou transicionar diretamente para `latestContinue()` ao concluir o último passo.
   - Garantir que tocar em `"Pular animação"` (`onSkipToEnd` + `latestContinue()`) também não gere um quadro intermediário vazio antes do `dismissTurnResolutionModal()`.
   - Cobrir o caso de retomada pós-save: se o app reabrir com `activeStepIndex >= frames.size` em `CombatPhase.PLANNING` e `autoAdvance == true`, concluir imediatamente sem exibir tela vazia nem loop.
   - **Preservar intactos** os finais com pausa manual obrigatória: `CombatPhase.VICTORY` (`BattleVictoryCrest` + `"Vitória · Continuar"`), `CombatPhase.DEFEAT` (`"Ver resultado"`), `CombatPhase.AWAITING_EXCESS_DISCARD` (`"Escolher descarte"`) e cenários/testes que passam `autoAdvanceNormalTurns = false`.
2. **Suavizar a transição entre replay e planejamento (`CombatScreen.kt`):**
   - Revisar a `transitionSpec` de `AnimatedContent(targetState = pendingPlayback?.resultId)` (`planning-replay`) para que o retorno à tela de planejamento seja um crossfade/transição contínua, sem salto de altura da arena nem frame fantasma.
3. **Revisar o flash de travessia no mapa (`JourneyMap.kt`):**
   - Eliminar a sensação de dialog piscando por `0,78 s`: ou ampliar o tempo útil com pequena pausa no ponto de chegada + saída suave (mantendo toque para pular a qualquer momento), ou tornar a travessia mais orgânica sem popup que some rápido demais antes de o usuário ler `"Toque para seguir"`.
   - Preservar o comportamento imediato sob movimento reduzido e manter `JourneySceneTest.volteriaTraversalCanBeSkippedAndReducedMotionFinishesImmediately` verde.
4. **Testes novos e regressão:**
   - Expandir `BattlePlaybackAutoAdvanceTest.kt` e `BattlePlaybackFlowTest.kt` para verificar que, ao terminar um turno normal com `autoAdvanceNormalTurns = true`, **não existe** estado intermediário com legenda vazia nem pulo para fora do playback antes de voltar ao planejamento, e que `VICTORY` / `DEFEAT` / `AWAITING_EXCESS_DISCARD` seguem pausando normalmente.

## Verificação obrigatória

- Bateria JVM completa (`--rerun-tasks`):
  - `:core:test` (`git diff android/core` vazio)
  - `:server:test`
  - `:app:testDebugUnitTest`
- `:app:lintDebug` com `0` erros.
- Testes instrumentados no emulador/aparelho:
  - `BattlePlaybackFlowTest`
  - `BattleCoopPlaybackTest`
  - `DamageAccountingPresentationTest`
  - `JourneySceneTest`
- Evidência real em vídeo (`adb shell screenrecord`) no emulador ou aparelho mostrando:
  1. Turno 1 → Replay completo → entrada limpa no Turno 2 sem flash nem pulo;
  2. Uso de `"Pular animação"` sem tela vazia;
  3. Vitória no fim do combate mantendo `BattleVictoryCrest` e botão `"Vitória · Continuar"`.

## Roadmap, Floorplan e higiene (obrigatório ao fechar)

Conforme `AGENTS.md`:
1. Atualizar `docs/ROADMAP.md` (linha de estado, testes por módulo, verificação em aparelho e `"Última atualização"`).
2. Atualizar o mapa Floorplan: `.\scripts\floorplan.ps1 refresh`, `describe` para arquivos novos ou marcados (em português, para leitor não técnico), atualizar `android/floorplan/recent-work.json` e rodar `build`.
3. Rodar `.\scripts\higienizar.ps1` (simulação) e `.\scripts\higienizar.ps1 -Aplicar` após conferir alvos.

## Não faça

- Não altere `:core` nem `:server`.
- Não remova a pausa manual obrigatória em Vitória, Derrota ou Descarte por excesso.
- Não quebre a persistência atômica de `dismissTurnResolutionModal()` no `RessonanciaViewModel`.
- Não trate verificação documental como teste em aparelho.

## Pronto quando

- O fim de um turno normal (e `"Pular animação"`) transita direto e suavemente para o próximo planejamento, sem nenhum flash de tela vazia de `< 1s`.
- A travessia de mapa entre atos não pisca de forma abrupta.
- Testes JVM, lint, instrumentados e vídeo de evidência confirmam a correção.
- Roadmap, Floorplan e higiene estão atualizados.

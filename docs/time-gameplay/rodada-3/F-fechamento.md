# Rodada 3 · Fechamento do Lote 2

20/12/2026. Base `071e221`, mudanças do Lote 2 ainda sem commit. Este trabalhador consolidou o guia de textos, rodou a bateria final na JVM e atualizou ROADMAP, README e o Floorplan. Não mexeu em código, não usou aparelho nem emulador e não fez commit.

## 1. Bateria final na JVM

Com a trava do scratchpad, numa chamada do Gradle com `--continue` (`BUILD SUCCESSFUL in 6m 59s`). Depois, o lint foi refeito com `--rerun` também em `lintAnalyzeDebug` e `lintReportDebug`, porque a análise tinha saído UP-TO-DATE. As contagens vêm dos XML do JUnit e do relatório do lint.

| Tarefa | Resultado |
|---|---|
| `:core:test --rerun` | **822 testes em 132 suítes: 0 falhas, 0 erros, 15 ignorados** (harnesses opt-in). Goldens e linha travada da sonda dentro da suíte, verdes. |
| `:server:test --rerun` | **51/51** em 8 suítes |
| `:app:testDebugUnitTest --rerun` | **528/528** em 76 suítes, 0 ignorados |
| `:app:lintDebug --rerun` | **0 erros, 36 avisos** (os mesmos 36 da R5) |
| `:app:assembleDebug` | `app-debug.apk`, `0.7.0-beta.22`, `versionCode 70`, `sha256 081089a033464bc23c27e4c53c6b6620110ab3c542aeda27a2bd9236d230b1a2` |
| `:app:assembleDebugAndroidTest` | `app-debug-androidTest.apk` gerado |

Não houve teste instrumentado, instalação nem partida.

## 2. O que foi atualizado

- **Guia de textos** (`guia_de_textos_do_jogo.md`): os 6 textos das "Correções R3" da A2 entraram na seção "Planejamento: glossário e TalkBack" (cenários de referência, sprite no replay, sprite e faixa sem parada própria, número de sinais vindo do catálogo e o "Curar" já escolhido). Uma seção nova, "Resumo do turno e bot que avisa antes (Lote 2, E)", traz os 9 textos da E: faixa, TalkBack da faixa, "mudou de plano", chave de teste, falha ao gravar, chip, TalkBack do chip, painel do parceiro e a dica da Ponte.
- **ROADMAP** (`docs/ROADMAP.md`):
  - nova "Última atualização" com o Lote 2 por item, a simulação da MOB-2, o tempo do replay, a bateria, o que não foi verificado no aparelho e o que ficou fora (FE-1, pular o deck, J.5, cut-in). O texto do Lote 1 virou "Registro anterior", encurtado nos itens (4) e (6);
  - linha nova "Time de gameplay · Lote 2" (🟡) na tabela da 0.7.0;
  - P43 reescrita: o que entrou e o que resta do Lote 2;
  - AUT-3 com a recomendação da R4: não tornar a `bridge-10` padrão e decidir depois da partida com pessoas;
  - novo bloco "Decisões tomadas no Lote 2": marcas do Supremo em barras (UX-5) e faixa do resumo no planejamento.
- **README:** linha "Lote 2 do time de gameplay" na tabela da 0.7.0, sem mudança de versão.

## 3. Pendências criadas

- **P45:** verificação do Lote 2 no aparelho, na mesma sessão da P38. Inclui os 11 instrumentados escritos e não rodados, as capturas a 360/414 dp e 1,0×/1,5× com inspeção de VFX, TalkBack, vibração real, toque que esconde a faixa e custo da `bridge-10` (R5-1).
- **P46:** partida com pessoas com a chave "Bot avisa antes", só no J.4 e sem a Quebra (R4-5 e R5-2). É a condição para a AUT-3.
- **P47:** baixas abertas: R-13, R4-4 a R4-10 e R5-1, R5-3, R5-4 e R5-5.
- Na P43 ficaram FE-1, R-8 (constante no core), R-11 (operação de cura no core) e R5-2 (a chave só vale no J.4).

## 4. Floorplan (`android/floorplan/`)

Só pelo `.\scripts\floorplan.ps1`:

1. `refresh`: 23 arquivos novos, 43 editados e 5 descrições marcadas para revisão (`BattlePlaybackScreen`, `CombatReadyGlow`, `CombatScreen`, `CoopSignals` e `JourneyScreens`).
2. `describe`: 8 worksheets com 28 arquivos. As 23 descrições novas e as 5 revistas foram escritas em português para leitor não técnico. O campo `review` saiu das 5. A descrição de `BotPolicies` ganhou a chave de teste.
3. `recent` e `recent-work.json` reescrito com 5 tarefas: replay e vibração; planejamento; jornada, textos e exportação; bot que avisa e resumo do turno; ferramentas de medição.
4. `build`: `DESCRIPTIONS files 516/516 · modules 28/28`, `RECENT WORK 41 card(s) across 5 task(s)`. O alerta alto das senhas em `android/local.properties` continua (P44).

## 5. Higiene

`.\scripts\higienizar.ps1` rodou **só em simulação**:

| Alvo | Tamanho |
|---|---|
| `android\app\build` | 346,3 MB |
| `android\core\build` | 32,4 MB |
| `android\server\build` | 3,4 MB |
| `android\.gradle` | 12,1 MB |
| `android\.kotlin` | 0,0 MB |
| Total | ~0,4 GB |

Evidências antigas listadas (só arquivos ignorados pelo git): de `evidencias-0.6.0` a `evidencias-0.1.11`, 12 pastas. `-Aplicar` não rodou, porque `android\app\build` guarda os APKs da P38/P45. Os temporários `f-*` deste trabalhador foram apagados do scratchpad. `.claude/roadmap-hold` foi apagado depois de ROADMAP e Floorplan atualizados.

## 6. O que falta

- P45 e P38 no S25 Ultra; nenhum item do Lote 2 vai a ✅ antes disso.
- P46 com pessoas, depois a AUT-3.
- O resto da P43 (FE-1 com Perfetto, R-8, R-11) e as baixas da P47.
- Decisões do autor: AUT-1 a AUT-9, DQ-1 a DQ-4, e reverter as barras do Supremo se quiser.
- Commit (coordenador).

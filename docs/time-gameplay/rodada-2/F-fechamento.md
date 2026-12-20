# Rodada 2 · Fechamento do Lote 1

20/12/2026. Base `9657b15`, mudanças do Lote 1 ainda sem commit. Este trabalhador rodou a bateria final na JVM e atualizou ROADMAP, README e o Floorplan. Não mexeu em código, não usou aparelho nem emulador e não fez commit.

## 1. Bateria final na JVM

Rodou com a trava do scratchpad, em sequência, uma tarefa por chamada do Gradle. A bateria parava na primeira falha, e nenhuma tarefa falhou. As contagens vêm dos XML do JUnit e do relatório do lint.

| Tarefa | Resultado | Observação |
|---|---|---|
| `:core:test` | **784 testes em 124 suítes: 0 falhas, 0 erros, 11 ignorados** | Os 11 ignorados são harnesses opt-in: os 9 de antes e os 2 da sonda (`DecisionProbeTest`). O caso travado da sonda (`lockedBaselineOnFixedSeeds`) roda sempre e passou. Execução de 4 min 8 s. |
| `:server:test` | **51/51** em 8 suítes | Executada. |
| `:app:testDebugUnitTest` | **475/475** em 71 suítes, 0 ignorados | Na bateria, a tarefa saiu UP-TO-DATE (mesmas entradas da rodada das 15:25). Foi reexecutada com `--rerun` e deu o mesmo resultado. |
| `:app:lintDebug` | **0 erros, 36 avisos** | Reexecutado com `--rerun` em `lintAnalyzeDebug`, `lintReportDebug` e `lintDebug`. O A2 citava 37 avisos; a contagem atual é 36. |
| `:app:assembleDebug` | gerado: `app-debug.apk`, 15:34, `sha256 d55ea5307d21f78e…` | `0.7.0-beta.22`, `versionCode 70`, sem mudança de versão. |
| `:app:assembleDebugAndroidTest` | UP-TO-DATE: `app-debug-androidTest.apk` das 15:25 | As entradas não mudaram desde a última compilação do APK de teste. |

Não houve teste instrumentado, instalação nem partida nesta etapa.

## 2. ROADMAP (`docs/ROADMAP.md`)

- **Topo:** nova "Última atualização: 20/12/2026". A entrada da J.5 (16/12) virou "Registro anterior". O texto novo resume:
  - a rodada 1 de diagnóstico, com 9 especialistas e o revisor;
  - o commit `9657b15` da J.5;
  - o que faz cada item, de L1-1 a L1-6;
  - as revisões R1 e R2 e as correções feitas;
  - a bateria acima;
  - a verificação parcial no S25 Ultra: 16 classes, as 15 de UI com 228/228 a 1,0× e 1,5×, e a sala remota com 0/10 por ambiente, antes da queda da depuração sem fio;
  - o achado da sonda: 18,2% dos turnos com decisão com troca, 62% dos turnos em que cancelar as intenções não muda a jogada e 0% de queda evitável no J.4;
  - os achados do revisor confirmados no código: o empréstimo universal no release, inclusive das reprovadas, e o r ≈ 0,09 da loja J.4.

  Nenhum item foi marcado ✅: L1-1, L1-2, L1-3 e L1-6 dependem da P38.
- **Pendências novas:**
  - **P38:** reverificar o Lote 1 no S25 Ultra depois das correções A-1 a A-3 e da última correção feita no aparelho, com TalkBack e partida real;
  - **P39:** conferir se `font_scale` e a rotação automática do S25 foram restaurados;
  - **P40:** C-2 a C-6 da R1, sobre a telemetria;
  - **P41:** achados baixos da R2 (A-5 a A-8 e D-1 a D-3);
  - **P42:** pendências dos relatórios das trilhas: remoto sem L1-2/L1-6, "+N Guarda", `planningDurationMs` no solo, jornada aberta na instalação e sala remota fora do emulador;
  - **P43:** o Lote 2 como próximo passo, com link para a §3 do parecer.
- **Decisões do autor pendentes:** novo bloco "Abertas em 20/12/2026". Traz uma linha para cada decisão de AUT-1 a AUT-9, com a recomendação e o link para a §4. Somam-se duas decisões que vieram dos relatórios: o sentido de "Passar a vez" (A, decisão 2) e a correção do `planningDurationMs` (C).

## 3. README

A tabela "Builds de desenvolvimento da 0.7.0" ganhou uma linha "Lote 1 do time de gameplay", acima da J.5. A linha diz que a build continua a `70`, sem mudança de versão nem de regra, e traz o resumo para o jogador, a bateria, a verificação parcial no aparelho e os links para o parecer e os relatórios. Nenhum número de versão foi criado.

## 4. Floorplan (`android/floorplan/`)

Todos os comandos usaram só `.\scripts\floorplan.ps1`, da raiz do projeto.

1. `.\scripts\floorplan.ps1 refresh`: 16 arquivos novos, 19 editados e 4 descrições marcadas para revisão (`CombatQuickSelection`, `CombatScreen`, `CoopSignals` e `PlaytestReport`).
2. `.\scripts\floorplan.ps1 describe`: 7 worksheets, com 20 arquivos. As 16 descrições novas e as 4 revistas foram escritas em português para leitor não técnico em `descriptions/` (`testes.motor`, `app.combate`, `testes.app`, `testes.aparelho`, `app`, `core.regras` e `core.replay`). O campo `review` saiu das 4 revistas.
3. `.\scripts\floorplan.ps1 recent` e reescrita de `android/floorplan/recent-work.json` com 4 tarefas:
   - número no alvo e sinais (L1-1 e L1-3);
   - o plano no campo e o prenúncio (L1-2 e L1-6);
   - registro de ritmo e retorno (L1-4);
   - sonda de decisões (L1-5).
4. `.\scripts\floorplan.ps1 build`:
   - `DESCRIPTIONS files 493/493 · modules 28/28`;
   - `RECENT WORK 27 card(s) highlighted across 4 task(s)`;
   - `index.html` gravado.

   O build também acusa um alerta de saúde de severidade alta, que é anterior a este lote: há 2 senhas ou chaves escritas em `android/local.properties` (arquivo local, fora do git).

## 5. Higiene

`.\scripts\higienizar.ps1` rodou **só em simulação**. Não rodei `-Aplicar`. Os alvos:

| Alvo | Tamanho |
|---|---|
| `android\app\build` | 341,1 MB |
| `android\core\build` | 30,9 MB |
| `android\server\build` | 3,4 MB |
| `android\.gradle` | 10,6 MB |
| `android\.kotlin` | 0,0 MB |
| Total | ~0,4 GB |

- **Evidências antigas:** a simulação listou 12 pastas, de `evidencias-0.6.0` a `evidencias-0.1.11`. O `git clean -n` não achou nenhum arquivo ignorado nelas.
- **`.work-backups/`, `.tooling/` (com mais de 14 dias) e `scratch/`:** nenhum alvo.
- **Atenção:** `android\app\build` guarda o APK debug e o APK de teste atuais, que a P38 vai usar. Para aplicar antes da reverificação, gere os dois de novo.
- **`.claude/roadmap-hold`:** mantido, porque o orquestrador cuida dele.
- **Temporários deste trabalhador no scratchpad:** apagados (script da bateria, logs e worksheets copiados). Os arquivos das outras trilhas (`capturas-l1`, `revisao2*.log` e `trilha-*.log`) ficaram onde estavam.
- **Gradle:** `./gradlew.bat --stop` rodou ao fim, e nenhum processo ficou em background.

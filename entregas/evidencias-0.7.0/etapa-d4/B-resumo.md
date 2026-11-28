# Etapa D4 · Item B — testes JVM, lint e goldens

Medido em 2026-11-25 pelo trabalhador D4-B, no Windows, com o JDK do projeto (`.tooling\jdk-21.0.12.1+1`), `GRADLE_USER_HOME` e `ANDROID_HOME` do `.tooling`.

Comando, rodado da raiz do projeto:

```
.\android\gradlew.bat -p android :core:test :server:test :app:testDebugUnitTest :app:lintDebug :app:lintRelease --rerun-tasks --console=plain
```

Não rodei `assemble*`, `bundle*` nem `connected*`. Não usei adb. Não mudei código.

## Build

- Início: 11:07:16 (-03:00). Fim: 11:16:04. Duração de parede: 528 s.
- Linha final do Gradle: `BUILD SUCCESSFUL in 8m 47s` e `69 actionable tasks: 69 executed`. Nenhuma tarefa veio do cache nem foi marcada como UP-TO-DATE.
- Código de saída: 0.
- Os XML de resultado foram gravados durante esta execução: `server` às 11:09:19, `core` às 11:14:17 e `app` às 11:15:14.
- Log completo em `B-jvm.log`.

## Testes por módulo (contados nos XML `TEST-*.xml`)

| Módulo | Testes | Falhas | Erros | Ignorados | Suítes | Base D3 | Base Etapa C |
|---|---:|---:|---:|---:|---:|---|---|
| core (`test`) | 697 | 0 | 0 | 7 | 108 | 697, 7 ignorados | 697 |
| server (`test`) | 51 | 0 | 0 | 0 | 8 | 51 | 51 |
| app (`testDebugUnitTest`) | 360 | 0 | 0 | 0 | 52 | 360 | 354 |
| **Total** | **1108** | **0** | **0** | **7** | **168** | 1108 | 1102 |

Comparação com as bases:
- Os números batem exatamente com a D3.
- A diferença de +6 no `app` em relação à Etapa C é a mesma registrada na D3: `AppLinksTest` tem 2 testes e `CardArtAssetsTest` tem 4. As duas suítes estão presentes nos XML com esses números.

Os 7 ignorados do `core` são os harnesses opt-in de medição, que só rodam com variável de ambiente:
- `UtilityMeasurementHarness.measureBridge7AgainstUtility8`
- `CoopPlaytestHarnessTest.fullRunFromEnvironment`
- `EnemyPressureProbeTest.measureEnemyPressure`
- `J4MeasurementHarness.runJ4BaselineAndStudies`
- `SidegradeD1Harness.d1Alternatives`
- `SidegradeLimitCasesHarness.limitCases`
- `SidegradeParityHarness.sidegradeParity`

Nenhum teste falhou, então nenhuma classe precisou ser rodada de novo.

## Lint (`android\app\build\reports\lint-results-{debug,release}.xml`)

| Variante | Erros | Avisos | Base D3 |
|---|---:|---:|---|
| lintDebug | 0 | 28 | 0 erros, 28 avisos |
| lintRelease | 0 | 21 | 0 erros, 21 avisos |

Avisos por id:

| Id | Debug | Release |
|---|---:|---:|
| GradleDependency | 18 | 12 |
| AndroidGradlePluginVersion | 3 | 2 |
| VectorPath | 3 | 3 |
| IconXmlAndPng | 2 | 2 |
| DiscouragedApi | 1 | 1 |
| LockedOrientationActivity | 1 | 1 |

O compilador também emitiu avisos que não são de lint e não quebram o build:
- `Condition is always true/false` em `BattlefieldStage.kt:88,147`, `EnemySceneVisuals.kt:193,210` e `JourneyScreens.kt:539,547`.
- Opt-in de `ExperimentalSerializationApi` nos testes do narrador.
- O aviso do SDK sobre a versão 4 do XML.

## Goldens (`android\core\src\test\resources\digests\*.txt`)

- Antes: 18 arquivos, SHA-256 em `B-goldens-antes.txt`.
- Depois: 18 arquivos, SHA-256 em `B-goldens-depois.txt`.
- **18/18 idênticos**: a comparação não achou nenhuma diferença.

## Escopo do que foi verificado

Esta etapa cobre só a JVM: testes de unidade e lint. Nada aqui foi rodado em aparelho ou emulador.

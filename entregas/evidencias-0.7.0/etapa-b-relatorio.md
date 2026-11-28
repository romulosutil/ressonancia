# Relatório da `0.7.0 · Etapa B` — Conteúdo e equilíbrio do Teste Fechado #1 (`0.7.0-dev.3`)

- **Data:** 24/11/2026
- **Build gerado:** `0.7.0-dev.3` (`versionCode = 47`), em `android/app/build/outputs/apk/debug/app-debug.apk` (`53.014.795` bytes, SHA-256 `E27854707AFFA4B75154FE7A06CCBCD449FCA8FCD5DFD98BC4089AB969C2EDDA`), **fora de `entregas/`** (o último APK publicado em `entregas/` continua sendo o **`0.6.0`** `versionCode 44`).
- **Natureza da verificação nesta etapa:** **JVM + simulação automatizada + compilação Android (`debug`/`release`/`androidTest`) + lint.** Nesta Etapa B os testes instrumentados foram apenas compilados (`compileDebugAndroidTestKotlin`); **não houve execução em aparelho físico nem em emulador na Etapa B** (a validação em Galaxy S25 Ultra, Galaxy A54 5G e emulador API 35 pertence à **Etapa A / `0.7.0-dev.2`**).

---

## 1. Decisões aplicadas do Teste Fechado #1

1. **`5.0-J.4` promovido a padrão offline em novas jornadas de Solvarra:**
   - `RulesetCatalogue.rulesetJ4` foi movido de `candidateRulesets`/`localPlaytestRulesets` para `supportedRulesets` (`5.0-T.1`, `5.0-T.2`, `5.0-J.1`, `5.0-J.2`, `5.0-J.4`) e exposto como `RulesetCatalogue.closedTestJourneyRuleset`.
   - **`5.0-J.2` (`RulesetCatalogue.localJourneyRuleset`) preservado intacto:** saves antigos, piloto de **Voltéria**, economia/orçamento do **Presente** (`r = 0,346`), servidor remoto (`5.0-J.1`, protocolo 3) e todos os **18 digests dourados** permaneceram inalterados.

2. **Paridade de sidegrade D1-A das 18 técnicas e regras de acesso/loja:**
   - **7 aprovadas (D1-A)** entraram em `rulesetJ4.collectibleAbilities` e passaram à venda por Diamantes (`onSale = true` via `ShopCatalogue` / `CollectionCatalogue`, `40 ◆` ou `20 ◆` na 1ª compra de perfil): **`Gatilho Contínuo`**, **`Despertar Rubro`**, **`Fortaleza da Terra`**, **`Vontade do Rei`**, **`Sentença da Aurora`**, **`Pacto Antigo`** e **`Troca Equivalente`**.
   - **11 reprovadas (D1-A)** permaneceram em `rulesetJ4.unsoldAbilities` (`onSale = false`, `"Fora da loja"` na Coleção e fora da bancada comprável do mercador): `Onda do Sol Nascente`, `Cruz do Amanhecer`, `Guarda Larga`, `Corte do Ogro`, `Lâmina de Ferro Negro`, `Nevasca de Diamantes`, `Relicário de Cristal`, `Dragão do Crepúsculo`, `Guardião Rubi`, `Transmutação de Batalha` e `Muralha Alquímica`.
   - **Nenhum número de carta foi modificado** em `RulesetCatalogue.kt`; sugestões T de ajuste ficaram registradas em [etapa-b-sidegrade-j4.md](etapa-b-sidegrade-j4.md) para decisão do autor.
   - **Empréstimo automático em memória (`TEST_LOAN`):** todas as 18 técnicas continuam liberadas exclusivamente em memória durante jornadas `5.0-J.4` (`j4TechniquesEnabled = true` e `j4UnlockAllTechniquesForTest = true` por padrão), sem gravar posse na coleção nem alterar o livro-razão, e sem exigir interruptor de desenvolvedor.

3. **Arte (`P28`), recurso órfão e propriedade intelectual (Regra 8):**
   - **`art_despertar_rubro.jpg`** (`840×1080`, `174.897` bytes, SHA-256 prefixo `1E039BEBE651E160`) foi refeita seguindo a diretriz de 05/11/2026: Rhen aparece com a espada erguida e a coluna de fogo nasce da própria lâmina (matriz de staging preservada em `assets-staging/cartas/despertar_rubro_espada.png`).
   - O recurso órfão `ui_solvarra_card_frame.png` (sem referências no código) foi removido.
   - **Pendências abertas preservadas:** **P28** continua aberta para **10 técnicas** e **5 cartas base novas do `5.0-J.4`** com arte provisória; **P10** continua aberta para a arte de **Voltéria** (5 fundos, 4 inimigos/poses da Aurora e 13 cartas). Zero termos de franquias/animes verificados em `TechniquesJ4Test`.

4. **Acabamento e fechamento para `release` no Teste Fechado #1:**
   - Quando `debugToolsEnabled = BuildConfig.DEBUG` é `false` (`release`):
     - `"Dupla online · teste local"` (`home-remote`) fica oculto no menu **Mais**, e `navigateTo(AppScreen.REMOTE_ROOM)` / `MainActivity` redirecionam de volta sem abrir a tela remota.
     - Interruptores internos (`5.0-T.3-cand4`, alternância `5.0-J.4`/`5.0-J.2`, empréstimo de teste J.4) e o campo de semente manual (`more-seed`) ficam ocultos/desabilitados; novas jornadas em `release` usam sempre `5.0-J.4` (em Solvarra), empréstimo em memória ativo e semente aleatória (`defaultRandomSeed()`).
     - Em `debug` (`BuildConfig.DEBUG == true`), todos os controles internos continuam acessíveis, e desligar `"Regras de teste (T.3 candidato)"` após ligá-la restaura `5.0-J.4` caso ela estivesse ativa antes (`restoreJ4WhenPlaytestEnds`).
   - Rótulos, painel e título do compartilhamento de relatório foram renomeados para **"Exportar relatório de feedback"**.

---

## 2. Resumo da medição de paridade (`5.0-J.4` vs kit base `5.0-J.4`)

- **Execução completa:** [SidegradeParityHarness.sidegradeParity](etapa-b-sidegrade-j4.md) em `bridge-8-utilidade` (`UtilityBotPlanner`), **`2.400` sementes** por braço e dupla, **`345.600` jornadas completas**, **`863.640` lutas medidas**, `1.011 s` em 12 threads, com **`N pareado >= 1.165`** em todas as `288` células.
- **Integridade da simulação:** `0` empréstimos extras, `0` divergências entre braços `BASE`, `0` violações de invariante de jornada e `max alt_failed_C = 0` em todas as 18 técnicas testadas.
- **Resultado por política:** D1-A **`7/18`** · D1-B `8/18` · D1-C `9/18` · D1-C / PS-2 C `14/18` · D1-D `8/18` · D1-E `9/18`.
- **Trava permanente de venda:** [SidegradeVerdicts.kt](../../android/core/src/test/kotlin/br/com/ressonancia/core/shop/SidegradeVerdicts.kt) e `SidegradeSaleGateTest` registram os digests SHA-256 dos números exatos de todas as 18 técnicas no `rulesetJ4` e impedem que qualquer técnica reprovada volte à venda sem nova medição/aprovação.
- **Arquivos de evidência:** [etapa-b-sidegrade-j4.md](etapa-b-sidegrade-j4.md) e pasta [etapa-b-medicao/](etapa-b-medicao/) (`sidegrade-tecnicas-j4-paridade.csv`, `sidegrade-tecnicas-j4-metricas.csv`, `sidegrade-tecnicas-j4-fights.csv`, `sidegrade-tecnicas-j4-jogadas.csv`, `sidegrade-tecnicas-j4.md`).

---

## 3. Verificação executada (`--rerun-tasks`, offline)

Comando executado após a última edição de código em `android/`:
```powershell
.\android\gradlew.bat -p android :core:test :server:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:compileReleaseKotlin :app:lintDebug :app:assembleDebug --offline --no-daemon --console=plain --rerun-tasks
```
Resultado: **`BUILD SUCCESSFUL in 7m 28s`** (`86` tarefas executadas):

- **`:core:test`:** **`697` testes** em `108` suítes (`0` falhas, `0` erros, **`7` ignorados opt-in** de harnesses pesados: `UtilityMeasurementHarness.measureBridge7AgainstUtility8`, `CoopPlaytestHarnessTest.fullRunFromEnvironment`, `EnemyPressureProbeTest.measureEnemyPressure`, `J4MeasurementHarness.runJ4BaselineAndStudies`, `SidegradeD1Harness.d1Alternatives`, `SidegradeLimitCasesHarness.limitCases`, `SidegradeParityHarness.sidegradeParity`). Inclui os `6` testes de `SidegradeSaleGateTest`, `13` de `ShopCatalogueTest`, `2` de `FreeFractionTest` e `11` de `TechniquesJ4Test`.
- **`:server:test`:** **`51` testes** em `8` suítes (`0` falhas, `0` erros).
- **`:app:testDebugUnitTest`:** **`353` testes** em `49` suítes (`0` falhas, `0` erros), incluindo `TechniquesJ4ViewModelTest` (`5/5`), `VolteriaAppViewModelTest` (`20/20`) e `RandomSeedAndDeterminismTest` (`5/5`).
- **Compilação `release` e `androidTest`:** `:app:compileReleaseKotlin` e `:app:compileDebugAndroidTestKotlin` verdes (com `PreCombatScreensFitTest` atualizado para o comportamento de `release`).
- **`:app:lintDebug`:** **`0` erros / fatais**, **`12` avisos** (reduzido de `13` para `12`; zero avisos `UnusedResources` após remoção de `ui_solvarra_card_frame.png`).
- **Goldens congelados (`android/core/src/test/resources/digests/*.txt`):** **`18/18` arquivos idênticos byte a byte** no SHA-256 à linha de base pré-Etapa B.
- **Retrocompatibilidade:** pasta `entregas/evidencias-0.6.0/` intacta (`502` entradas sem modificação).
- **APK gerado (fora de `entregas/`):** `android/app/build/outputs/apk/debug/app-debug.apk` (`versionName = "0.7.0-dev.3"`, `versionCode = 47`, `53.014.795` bytes, SHA-256 `E27854707AFFA4B75154FE7A06CCBCD449FCA8FCD5DFD98BC4089AB969C2EDDA`).

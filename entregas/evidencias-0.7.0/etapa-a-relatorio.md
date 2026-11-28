# Relatório — 0.7.0 · Etapa A: Validação no Galaxy S25 Ultra (`P7`) e semente aleatória (`PN-3`)

- **Data de fechamento:** 24/11/2026
- **Versão do app:** `0.7.0-dev.2` (`versionCode = 46`) — build interno de desenvolvimento em [`android/app/build/outputs/apk/debug/app-debug.apk`](../../android/app/build/outputs/apk/debug/app-debug.apk), **não publicado em `entregas/`**.
- **Objetivo da etapa:** executar a pendência **P7** em aparelho físico real com depuração por Wi-Fi (incluindo a **dupla remota em dois celulares** com `RemoteServerKt`), implementar e provar a pendência **PN-3** (sorteio e persistência da semente em novas jornadas/aventuras), corrigir os defeitos reais expostos pelo dispositivo, validar `5.0-J.4`, Voltéria e `360 dp` em tela real com evidências fotográficas, e restaurar integralmente os aparelhos ao fim dos testes.
- **Aparelhos físicos utilizados:**
  1. **Samsung Galaxy S25 Ultra (`SM-S938B`)**, Android 17 (API 37), resolução `1440×3120` px a `600 dpi` (`384×832 dp`, navegação por gestos), via ADB Wi-Fi (`adb-RXCY203VRWM`).
  2. **Samsung Galaxy A54 5G (`SM-A546E`)**, Android 16 (API 36), resolução `1080×2340` px a `450 dpi` (`384×832 dp`, barra de 3 botões, `font_scale = 1.5`), pareado via ADB Wi-Fi (`adb-RQCW4061K9W`) para a sessão de dupla remota (`5.0-J.1`, protocolo 3).
- **Emulador local (`ressonancia_api35`, Android 15 / API 35):** **reativado e verificado no APK final.** Os diagnósticos anteriores apontavam falta da imagem `google_apis\x86_64` apenas quando se invocava o AVD externo `pdv-acesso-api35-curto` (`C:\p\pdv-avd`, mantido intocado) contra `.tooling\android-sdk`, e travamento no WHPX quando se executava `.tooling\android-sdk\emulator\emulator.exe` (`37.2.12.0`, build `16428233`) no Windows `10.0.26300`. O sistema já possui `.tooling\android-sdk\system-images\android-35\default\x86_64\`, o AVD `.tooling\avd\ressonancia_api35` (`720×1280` @ `320 dpi`) e `.tooling\emulator36\emulator\emulator.exe` (`36.2.12.0`, build `14214601`). Com `-gpu host -feature -Vulkan` na GPU NVIDIA RTX 3060 Ti — encapsulado em [`scripts/start-emulator.ps1`](../../scripts/start-emulator.ps1) —, o emulador subiu em `16 s` (`sys.boot_completed = 1`) e validou o APK final `0.7.0-dev.2` em `360×640 dp` e `414×736 dp`.

---

## 1. Implementação da `PN-3` (semente aleatória persistida)

Antes desta entrega, novas jornadas e aventuras sem semente manual usavam a constante fixa `20261019L` em vários pontos da UI, repetindo o layout de Provas, ofertas de bênçãos e lutas a cada nova tentativa.

### 1.1 O que mudou no código

- [`RessonanciaViewModel.kt`](../../android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/RessonanciaViewModel.kt):
  - Mantida a constante `REFERENCE_SCENARIO_DEFAULT_SEED = 20261019L` exclusivamente para cenários de treino/referência.
  - Adicionado `internal fun defaultRandomSeed(): Long` (`SecureRandom.nextLong() and Long.MAX_VALUE`, substituindo `0L` por `1L`) e parâmetro injetável `seedGenerator: () -> Long = ::defaultRandomSeed` no construtor de `RessonanciaViewModel` (antes de `monotonicClockMs` para preservar lambdas finais de testes existentes).
  - `startNewAdventure` e `startNewJourney` passaram a usar `val seed = customSeed ?: seedGenerator()`.
- [`HomeAndAdventureScreens.kt`](../../android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/HomeAndAdventureScreens.kt):
  - Campo `"Código de teste (seed) da próxima jornada"` agora começa vazio com placeholder `"Aleatória"` e texto auxiliar `"Repete um começo. Deixe vazio para sortear."`.
- **Testes adicionados:**
  - [`RandomSeedAndDeterminismTest.kt`](../../android/app/src/test/kotlin/br/com/ressonancia/prototype/RandomSeedAndDeterminismTest.kt) (5 testes unitários): sorteio distinto entre jornadas `5.0-J.2` e `5.0-J.4`, jornadas clássicas (`5.0-T.2` / `5.0-T.3-cand4`), determinismo completo ao retomar save, gerar `retrySeedFor`, reiniciar jornada e exportar relatório (MD/JSON) sem rechamar `seedGenerator`, preservação de semente digitada/`REFERENCE_SCENARIO_DEFAULT_SEED`, e distribuição positiva não nula de `defaultRandomSeed()`.
  - [`PlaytestRulesetTest.kt`](../../android/app/src/androidTest/kotlin/br/com/ressonancia/prototype/ui/PlaytestRulesetTest.kt): novos casos `theTestSeedFromMoreIsUsedByTheNextNewJourney` e `emptyTestSeedInMoreGeneratesFreshSeedPerNewJourney`.

### 1.2 Evidência real da `PN-3` no Galaxy S25 Ultra

Duas jornadas solo consecutivas com Rhen no ruleset `5.0-J.4`, iniciadas com o campo de semente vazio (`"Aleatória"`), gravaram em `files/ressonancia_data/ressonancia_save_v1.json`:
- **1ª jornada:** `seed = 3678379740268943820` (`!= 20261019`)
- **2ª jornada:** `seed = 693235260394555811` (`!= 20261019` e `!= 3678379740268943820`)

---

## 2. Defeitos reais descobertos e corrigidos durante a execução no S25 Ultra

1. **Compatibilidade do Espresso no Android 17 (API 37):**
   - **Sintoma:** ao rodar os primeiros testes instrumentados no S25 Ultra, o Espresso antigo falhava com erro de reflexão em `InputManager.getInstance()`.
   - **Correção:** atualização em [`libs.versions.toml`](../../android/gradle/libs.versions.toml) de `androidxJunit = "1.3.0"` e `espressoCore = "3.7.0"`.
2. **Asserções semânticas dentro de contêineres mesclados (`mergeDescendants = true`):**
   - **Sintoma:** no Compose 1.7 em execução real, `technique-cut-in-name` (`TechniqueCutInTest`) e `grid-meter-icon` / `overload-seal` (`VolteriaArenaAndCodexTest`) não eram encontrados pela árvore mesclada porque os pais usavam `.semantics(mergeDescendants = true)`.
   - **Correção:** adicionado `useUnmergedTree = true` nas asserções de [`TechniqueCutInTest.kt`](../../android/app/src/androidTest/kotlin/br/com/ressonancia/prototype/ui/TechniqueCutInTest.kt) e [`VolteriaArenaAndCodexTest.kt`](../../android/app/src/androidTest/kotlin/br/com/ressonancia/prototype/ui/VolteriaArenaAndCodexTest.kt).
3. **Overflow de `4,0 px` em `DeckSelectionScreen` a `600 dpi` com navegação por gestos:**
   - **Sintoma:** `DeckSelectionScreen` falhava em `PolishV2LayoutTest` / `CollectionAndDeckScreensTest` no S25 Ultra nativo: com navegação por gestos (`navigationBars = 0`), a altura útil de ~`605,87 dp` passava o corte `< 600.dp`, ativando 2 linhas colapsadas de sinergia e comprimindo as faces de carta para o piso `64.dp`, o que excedia o `deck-scroll` em `4,0 px`.
   - **Correção:** em [`DeckSelectionScreen.kt`](../../android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/DeckSelectionScreen.kt), corte de `synergyRows` elevado de `600.dp` para `630.dp` e folga de arredondamento subpixel em `byHeight` elevada de `1.dp` para `6.dp`. Revalidado no S25 Ultra (`CollectionAndDeckScreensTest` + `PolishV2LayoutTest`, `19/19` aprovados).
4. **Bug crítico de propagação do `TEST_LOAN` (`extraLoaned`) para o combate e retry (descoberto no playthrough manual):**
   - **Sintoma real no aparelho:** ao escolher `Gatilho Contínuo` com a chave `"Liberar todas as técnicas (só teste)"` na tela de montagem de deck e confirmar o combate, a técnica aparecia salva em `journey.decks.RHEN`, mas **desaparecia da mão e do monte em `activeCombat.rhen`** (que voltava para `Golpe de Forja`).
   - **Causa raiz:** [`JourneyDirector.kt`](../../android/core/src/main/kotlin/br/com/ressonancia/core/adventure/JourneyDirector.kt) `startFight` não repassava `extraLoaned` para `buildCombat`, que chamava `effectiveDeck(a, it)` com `emptySet()`, filtrando fora as cartas com fonte `TEST_LOAN`. A mesma omissão existia em `JourneyDirector.retry`, [`AdventureEngine.kt`](../../android/core/src/main/kotlin/br/com/ressonancia/core/adventure/AdventureEngine.kt) `retryCurrentCombatWithFullHp` e [`RessonanciaViewModel.kt`](../../android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/RessonanciaViewModel.kt) `retryCurrentFightWithFullHp`.
   - **Correção:** `extraLoaned` propagado de `RessonanciaViewModel` e `AdventureEngine` até `JourneyDirector.buildCombat`, `startFight` e `retry`. Travado por regressão em [`TechniquesJ4ViewModelTest.kt`](../../android/app/src/test/kotlin/br/com/ressonancia/prototype/TechniquesJ4ViewModelTest.kt) (checando presença na mão/monte inicial e após `retryCurrentFightWithFullHp()`, sem contaminar `owned`/`loaned`/compras) e comprovado ao vivo em combate no S25 Ultra.

---

## 3. Resultados das baterias de testes e build

### 3.1 Aparelho físico (`SM-S938B`, Android 17)

| Execução | Escopo | Resultado | Observação |
|---|---|---|---|
| `:app:connectedDebugAndroidTest` (APK final `0.7.0-dev.2`, resolução nativa `600 dpi`) | Suíte instrumentada completa no S25 Ultra | **168 testes, 0 falhas, 0 erros, 2 ignorados** (`BUILD SUCCESSFUL` em `7m 46s`) | Únicos ignorados são crafters opt-in de evidência: `EnemyImmersionSaveCrafter#craftCombatSave` e `JourneyEvidenceSaveCrafter#craftJourneySave`. |
| Subconjunto visual/layout em **`360 dp`** (`wm density 640`, 11 classes) | Após todas as correções de UI/Compose (antes da correção `:core` de `extraLoaned`) | **71/71 aprovados, 0 falhas** | Complementado no APK final pelas capturas reais `s25u-15` e `s25u-16` a `360 dp` (`wm density 640`), seguido de `wm density reset`. |
| Subconjunto visual/layout em **`414 dp`** (`wm density 556`, `-Pw=414 -Ph=736`, 11 classes) | Após todas as correções de UI/Compose (antes da correção `:core` de `extraLoaned`) | **71/71 aprovados, 0 falhas** | `wm density reset` aplicado ao término. |

### 3.2 Emulador local (`ressonancia_api35`, Android 15 / API 35, Emulator `36.2.12.0`)

Execução via [`scripts/start-emulator.ps1`](../../scripts/start-emulator.ps1) (`-Headless -Gpu host`, `-feature -Vulkan`), ADB isolado (`ADB_MDNS=0`, `ANDROID_SERIAL=emulator-5554`) e sem tocar em aparelhos físicos nem em `C:\p\pdv-avd`:

| Execução | Escopo | Resultado | Observação |
|---|---|---|---|
| `:app:connectedDebugAndroidTest` (APK final `0.7.0-dev.2`, `360×640 dp`) | Suíte instrumentada completa em `wm size 720x1280`, `wm density 320`, `font_scale = 1.0`, com `RemoteServerKt` temporário em `127.0.0.1:18080` | **168 testes, 0 falhas, 0 erros, 2 ignorados** (`BUILD SUCCESSFUL` em `16m 33s`) | Mesmos 2 crafters opt-in ignorados; em execução anterior sem servidor na porta `18080`, `158` passaram e apenas os `10` de `RemoteRoomInteractionTest` falharam por timeout de conexão com `10.0.2.2:18080`. |
| Bateria visual/UI em **`414×736 dp`** (`wm size 828x1472`, `wm density 320`, `13` classes) | `ApprovedCombatLayoutTest`, `BossStagingVisualTest`, `CollectionAndDeckScreensTest`, `EnemyImmersionVisualTest`, `FinishLayoutTest`, `FullBleedCardsTest`, `PaintedMaterialsTest`, `PolishV2LayoutTest`, `PortraitAndAlignmentTest`, `PreCombatScreensFitTest`, `WorldVisualThemeTest`, `TechniqueCutInTest` e `VolteriaArenaAndCodexTest` | **OK (`79` testes, `0` falhas)** | Executado sobre o APK final `0.7.0-dev.2`, seguido de `wm size reset`, `wm density reset`, `adb -s emulator-5554 emu kill` e confirmação de `0` processos `qemu`/`adb`. |

### 3.3 Bateria final `--rerun-tasks` na JVM (offline, após última edição)

Comando executado na raiz com `.tooling\jdk-21.0.12.1+1`, `ANDROID_USER_HOME=.tooling\android-user` e `GRADLE_USER_HOME=$env:USERPROFILE\.gradle`:

```powershell
.\android\gradlew.bat -p android :core:test :server:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --offline --no-daemon --console=plain --rerun-tasks
```

- **Tempo / resultado:** `7m 41s`, `71 actionable tasks: 71 executed`, `BUILD SUCCESSFUL`.
- **`:core:test`:** `695` testes (`108` suítes), `0` falhas, `0` erros, `7` ignorados (harnesses opt-in: `UtilityMeasurementHarness#measureBridge7AgainstUtility8`, `CoopPlaytestHarnessTest#fullRunFromEnvironment`, `EnemyPressureProbeTest#measureEnemyPressure`, `J4MeasurementHarness#runJ4BaselineAndStudies`, `SidegradeD1Harness#d1Alternatives`, `SidegradeLimitCasesHarness#limitCases`, `SidegradeParityHarness#sidegradeParity`).
- **`:server:test`:** `51` testes (`8` suítes), `0` falhas, `0` erros, `0` ignorados.
- **`:app:testDebugUnitTest`:** `352` testes (`49` suítes, incluindo `5` em `RandomSeedAndDeterminismTest`), `0` falhas, `0` erros, `0` ignorados.
- **`:app:compileDebugAndroidTestKotlin`:** compilado sem erros.
- **`:app:lintDebug`:** `0` erros, `13` avisos (`GradleDependency`: 6, `VectorPath`: 3, `MissingApplicationIcon`: 1, `UnusedResources`: 1, `LockedOrientationActivity`: 1, `DiscouragedApi`: 1).
- **18 goldens/digests em `android/core/src/test/resources/digests/*.txt`:** todos os **18 arquivos** mantiveram o mesmo tamanho e o mesmo SHA-256 byte a byte após todas as edições.
- **APK debug gerado (`0.7.0-dev.2`, `versionCode = 46`):** [`android/app/build/outputs/apk/debug/app-debug.apk`](../../android/app/build/outputs/apk/debug/app-debug.apk) com `55.282.125` bytes e SHA-256 `13495FCDAD458A63BEDBAB38FB68D64D632EA3E9ACC83B660B08246A3F57A7B9` (**não copiado para `entregas/`**; `entregas/` mantém apenas até `0.6.0`).

---

## 4. Playthrough real e índice das capturas (`16` no S25 Ultra + `1` no emulador)

Todas as capturas foram tiradas em `screencap -p` no Galaxy S25 Ultra (e na tela inicial do emulador API 35) e inspecionadas visualmente em [etapa-a-aparelho](etapa-a-aparelho/), sem sobreposição, sem corte e sem notificações particulares do usuário:

| Arquivo | Tamanho (bytes) | O que comprova |
|---|---:|---|
| [s25u-01-inicio.png](etapa-a-aparelho/s25u-01-inicio.png) | 4.382.652 | Tela inicial em sandbox limpo do `0.7.0-dev.2` (`0` Diamantes). |
| [s25u-02-mais-j4-ligado.png](etapa-a-aparelho/s25u-02-mais-j4-ligado.png) | 1.293.523 | Tela **Mais** com `5.0-J.4` (`Técnicas`), `Liberar todas as técnicas (só teste)` ligado e seed vazia (`"Aleatória"`). |
| [s25u-03-colecao-tecnicas-rhen.png](etapa-a-aparelho/s25u-03-colecao-tecnicas-rhen.png) | 2.455.390 | Seção **Técnicas** (Rhen) na Coleção com aviso `"Fora da loja nesta versão."`. |
| [s25u-04-colecao-tecnicas-ilsa.png](etapa-a-aparelho/s25u-04-colecao-tecnicas-ilsa.png) | 2.350.484 | Seção **Técnicas** (Ilsa) na Coleção com ilustrações integradas (`Nevasca de Diamantes`, `Sentença da Aurora`, `Relicário de Cristal`). |
| [s25u-05-detalhe-gatilho-continuo.png](etapa-a-aparelho/s25u-05-detalhe-gatilho-continuo.png) | 2.845.685 | Modal de detalhe de `Gatilho Contínuo` (sem ID interno na UI, com troca e nota fora da loja). |
| [s25u-06-deck-emprestimo-j4.png](etapa-a-aparelho/s25u-06-deck-emprestimo-j4.png) | 2.872.403 | Seleção de deck pós-ajuste de `600 dpi` com as técnicas emprestadas para a jornada (`TEST_LOAN`). |
| [s25u-07-combate-j4-mao.png](etapa-a-aparelho/s25u-07-combate-j4-mao.png) | 6.663.042 | Combate em `5.0-J.4` com `Gatilho Contínuo` comprado/saído normalmente na mão após a correção do `extraLoaned`. |
| [s25u-08-cutin-normal.png](etapa-a-aparelho/s25u-08-cutin-normal.png) | 5.133.673 | `TechniqueCutInBanner` em animação normal (`Rhen · Bronze / Gatilho Contínuo`, opacidade `1,0`) sobre a arena. |
| [s25u-09-vitoria-j4.png](etapa-a-aparelho/s25u-09-vitoria-j4.png) | 5.159.979 | Turno final vencido (`Vitória · Continuar`) na luta `5.0-J.4`, antes de subir para o Ato 2 (`Nível 2`, `+5 ◆`). |
| [s25u-10-cutin-movimento-reduzido.png](etapa-a-aparelho/s25u-10-cutin-movimento-reduzido.png) | 5.255.293 | `TechniqueCutInBanner` estático com `Movimento reduzido` ligado (`reducedMotionEnabled = true` no save). |
| [s25u-11-inicio-volteria.png](etapa-a-aparelho/s25u-11-inicio-volteria.png) | 4.785.337 | Tela inicial com `T.3` ativo liberando `Voltéria (piloto)` e `5 ◆` obtidos no Ato 1 de Solvarra. |
| [s25u-12-codex-volteria.png](etapa-a-aparelho/s25u-12-codex-volteria.png) | 3.471.018 | Diálogo do Códex comparando `Presente` (Solvarra visto + Crônica) e `Voltéria`. |
| [s25u-13-cena-volteria.png](etapa-a-aparelho/s25u-13-cena-volteria.png) | 2.735.700 | Cena do Ato 1 de Voltéria (`Distrito Velho — Chegada pela Fenda`). |
| [s25u-14-combate-volteria-rede.png](etapa-a-aparelho/s25u-14-combate-volteria-rede.png) | 3.397.772 | Combate de Voltéria (`Drone de Varredura`) exibindo a barra da `Rede (0/3)` no aparelho. |
| [s25u-15-360dp-combate-volteria.png](etapa-a-aparelho/s25u-15-360dp-combate-volteria.png) | 3.391.381 | Mesmo combate de Voltéria forçado em **`360 dp`** (`wm density 640`), legível e sem cortes. |
| [s25u-16-360dp-colecao-tecnicas.png](etapa-a-aparelho/s25u-16-360dp-colecao-tecnicas.png) | 2.337.428 | Seção **Técnicas** da Coleção a **`360 dp`** (`wm density 640`), com `Fúria de Ki`, `Lâmina Lendária` e navegação inferior intactos. |
| [emu-api35-360dp-inicio.png](etapa-a-aparelho/emu-api35-360dp-inicio.png) | 1.164.041 | Tela inicial limpa do `0.7.0-dev.2` no emulador local `ressonancia_api35` (Android 15 / API 35) em **`360×640 dp`** (`720×1280` @ `320 dpi`). |

---

## 5. Dupla remota em dois aparelhos físicos (`5.0-J.1`, protocolo 3)

Executada partida remota completa de Ato 1 entre dois celulares reais instalados com `0.7.0-dev.2` (`versionCode = 46`), ligados ao servidor `RemoteServerKt` da árvore atual (`127.0.0.1:18080`, `protocolVersion = 3`, via `adb reverse tcp:18080 tcp:18080` nos dois aparelhos):

- **Assentos e perfis:**
  - **S25 Ultra (`SM-S938B`, Android 17, `1440×3120` @ `600 dpi`):** criou a sala **`KRUNLATT`** como **Rhen**.
  - **Galaxy A54 5G (`SM-A546E`, Android 16, `1080×2340` @ `450 dpi`, barra de 3 botões, `font_scale = 1.5`):** entrou pelo código `KRUNLATT` como **Ilsa**.
- **Fluxo verificado de ponta a ponta:**
  1. Criação da sala e entrada do segundo aparelho sincronizaram o **Ato 1 — Taverna do Elo** nos dois dispositivos.
  2. Votação cooperativa (`"Proteger a vila"` em Rhen e Ilsa) e confirmação de decks (`RemoteDeckWaiting` no Rhen enquanto Ilsa escolhia) levaram os dois celulares ao **Combate 1 (2 Eco-Lobos)** simultaneamente.
  3. Privacidade de mão validada em ambas as telas (apenas versos/ranks/tipos visíveis da dupla; nunca nomes de cartas fechadas) e resolução sincronizada no playback de Turno 1 (`Congelar · Eco-Lobo não age nesta vez!`, `Eco-Lobo` em `54/90` e `76/90`, chegando em **Turno 2** idêntico).
  4. **Prova de queda e reconexão:** o processo do app no Galaxy A54 5G foi encerrado via `am force-stop`; ao reabrir **Mais › Dupla online**, o aparelho reconectou automaticamente na sala **`KRUNLATT`** direto no **Turno 2** com o mesmo estado (`Eco-Lobo 54/90`, `76/90`, `Rhen 80/80 · 1/6 U`, `Ilsa 48/60`).
  5. Os dois aparelhos jogaram até o **Turno 9** (vitória sobre os dois Eco-Lobos com `Rhen 37/80`, `Ilsa 2/60`), avançaram para o **Nível 2 (`Rhen 47/90 · Ilsa 10/68`)** na tela de Bênção da jornada e creditaram independentemente **`+5 ◆`** (`ach:presente:vila:vila:FIGHT`) em `ressonancia_collection_v2.json` de cada telefone.
- **Comportamento visual em `font_scale = 1.5` (Galaxy A54 5G):** todos os botões, cartas, modais e controles de combate permaneceram legíveis e clicáveis sem perda de função; na fonte 1,5× do aparelho, rótulos curtos do cabeçalho quebram em duas linhas (ex.: `"Acampame\nnto"` e `"Ato 1 de 5 · Nível\n2"`) e a tela de ato rola verticalmente para alcançar os cartões de escolha.
- **Observação sobre o servidor:** foi exercitado o `RemoteServerKt` compilado da árvore atual (`android/server/build/install/server/lib/`, protocolo `3`); o pacote publicado `entregas/ressonancia-server-0.3.0.zip` não foi substituído.

### 5.1 Índice das 13 capturas de dupla remota (`etapa-a-remoto/`)

| Arquivo | Tamanho (bytes) | O que comprova |
|---|---:|---|
| [remoto-01-s25u-sala-criada.png](etapa-a-remoto/remoto-01-s25u-sala-criada.png) | 1.328.093 | S25 Ultra aguardando parceiro na **Sala `KRUNLATT`** como **Rhen**. |
| [remoto-02-s25u-ato1-rhen.png](etapa-a-remoto/remoto-02-s25u-ato1-rhen.png) | 4.258.407 | S25 Ultra no **Ato 1 — Taverna do Elo** após a entrada da Ilsa. |
| [remoto-03-cel2-ato1-ilsa.png](etapa-a-remoto/remoto-03-cel2-ato1-ilsa.png) | 2.370.641 | Galaxy A54 5G sincronizado no **Ato 1** como **Ilsa** (`font_scale = 1.5`). |
| [remoto-04-s25u-deck-espera.png](etapa-a-remoto/remoto-04-s25u-deck-espera.png) | 2.132.055 | Tela de espera (`Deck pronto · esperando Ilsa`) no S25 Ultra com as combinações da dupla. |
| [remoto-05-s25u-combate-rhen.png](etapa-a-remoto/remoto-05-s25u-combate-rhen.png) | 6.505.131 | Combate 1 iniciado no S25 Ultra (`Sala KRUNLATT · Conectado`, mão de Rhen). |
| [remoto-06-cel2-combate-ilsa.png](etapa-a-remoto/remoto-06-cel2-combate-ilsa.png) | 3.715.299 | Combate 1 iniciado no A54 5G (`Sala KRUNLATT · Conectado`, mão de Ilsa e barra de 3 botões). |
| [remoto-07-s25u-playback-rhen.png](etapa-a-remoto/remoto-07-s25u-playback-rhen.png) | 6.287.771 | S25 Ultra com plano enviado (`Pronto`, aguardando Ilsa confirmar Turno 1). |
| [remoto-08-cel2-playback-ilsa.png](etapa-a-remoto/remoto-08-cel2-playback-ilsa.png) | 2.746.307 | Playback sincronizado de Turno 1 no A54 5G (`Congelar`, cartas de Rhen protegidas no verso). |
| [remoto-09-cel2-reconexao-turno2.png](etapa-a-remoto/remoto-09-cel2-reconexao-turno2.png) | 3.616.834 | A54 5G reconectado automaticamente à sala `KRUNLATT` no **Turno 2** após `am force-stop`. |
| [remoto-10-s25u-vitoria-remota.png](etapa-a-remoto/remoto-10-s25u-vitoria-remota.png) | 5.113.696 | Vitória sincronizada no Turno 9 no S25 Ultra (`Vitória · Continuar`, `Rhen 37/80`, `Ilsa 2/60`). |
| [remoto-11-cel2-vitoria-remota.png](etapa-a-remoto/remoto-11-cel2-vitoria-remota.png) | 2.892.111 | Mesma tela de vitória sincronizada no Turno 9 no Galaxy A54 5G (`Vitória · Continuar`). |
| [remoto-12-s25u-pos-vitoria.png](etapa-a-remoto/remoto-12-s25u-pos-vitoria.png) | 4.569.928 | S25 Ultra pós-vitória (`Nível 2 · Rhen 47/90, Ilsa 10/68`, `+5 ◆ por descoberta nova`, Bênção da jornada). |
| [remoto-13-cel2-pos-vitoria.png](etapa-a-remoto/remoto-13-cel2-pos-vitoria.png) | 2.701.121 | A54 5G sincronizado no mesmo pós-vitória (`Nível 2`, `+5 ◆`, escolha da bênção). |

---

## 6. Restauração dos aparelhos e encerramento

- **S25 Ultra (`SM-S938B`):** antes da validação destrutiva, todo o diretório `files/` de `br.com.ressonancia.prototype` foi salvo em backup tar (`247.808` bytes). Ao fim dos testes locais e novamente após a dupla remota, o backup foi extraído na raiz de dados do pacote e conferido em disco: `ressonancia_save_v1.json` (`208.943` bytes, resumo `"Combate em andamento: Drones sobre o Mercado Suspenso."`), `ressonancia_collection_v2.json` (`diamonds = 145`, `4` chaves resgatadas, `12` lançamentos, Crônica e `6` entradas de Códex), `ressonancia_collection_v1.json`, `ressonancia_latest_report.json` e `exports/`.
- **Galaxy A54 5G (`SM-A546E`):** não tinha o app antes do teste; teve a pasta `files/` limpa ao final dos testes remotos para não manter sessão de teste `KRUNLATT`, preservando intacta a configuração de sistema `font_scale = 1.5` do aparelho.
- Configurações temporárias devolvidas ao padrão (`wm density reset`, `wm size reset`, `screen_off_timeout = 30000`, `svc power stayon false`, `adb reverse --remove-all`) e arquivos temporários locais removidos.

---

## 7. O que ainda fica pendente fora desta etapa

- **Playtest humano livre (Google Play Store Alpha):** nenhuma sessão jogada por pessoas após a `0.2.5`; todos os testes nos dois aparelhos e no emulador foram conduzidos pelo agente (`connectedDebugAndroidTest` + playthroughs dirigidos). Por decisão do autor em 24/11/2026, o playtest humano será realizado no canal **Alpha da Google Play Store**.
- **Dupla remota contra o pacote `0.3.0` publicado (`entregas/ressonancia-server-0.3.0.zip`):** a dupla remota foi validada ponta a ponta contra o `RemoteServerKt` da árvore atual (mesmo protocolo `3`). Os testes de `360 dp` (`168` testes) e `414 dp` (`79` testes das 13 classes visuais/UI) no APK final já foram cobertos no emulador `ressonancia_api35` (além dos `168` testes nativos + capturas `360 dp` no S25 Ultra).
- **Pendências anteriores mantidas no Roadmap:** `P28`, `P29`, `D1`, `PS-1`–`PS-5`, `PB-*`, `PN-1`, `PN-2`, `PN-4` e itens da `0.8.0`.

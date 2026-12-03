# Bloco C — Desempenho, qualidade e testes (`0.7.0-beta.20`, `versionCode 68`)

Data: **02/12/2026**  
Aparelho físico medido: **Samsung Galaxy S25 Ultra** (`SM-S938B`, serial `192.168.15.2:42073`, Android 17 / API 37, `1440×3120`, densidade `600`)  
Pacote Play Store preservado intacto no aparelho: `br.com.ressonancia.game` (`versionCode = 67`, `0.7.0-beta.19`, `installerPackageName = com.android.vending`)

> **Escopo e transparência:** os itens que dependem de aparelho Android intermediário (P37 / P33), escuta humana pelos alto-falantes (P33) ou publicação no Play Console com download pela Play Store (P34) permanecem em aberto e estão listados na seção final de pendências externas. Regras, números, RNG e goldens de `:core` e `:server` não foram alterados (`git diff android/core android/server` vazio).

---

## 1. P37 — Redução de custo em preparação, impacto e conclusão do replay

### Otimizações implementadas em `android/app/src/main`
- **`ui/BattleArtwork.kt`:** cache `LruCache` ampliado de `64 MiB` para **`112 MiB`**; `preferredSampleSize` com `inSampleSize = 2` aplicado apenas a materiais 9-slice escalonáveis (`ui_solvarra_slate`, `ui_solvarra_button`, `ui_solvarra_parchment`, `ui_solvarra_card_frame_approved`, `ui_solvarra_card_frame_rim`) e máscaras `glowRes` de inimigos (preservando retratos e ilustrações `ArtCrop` em resolução cheia); cache `WeakHashMap<Bitmap, BitmapShader>` (`bitmapShader`); cache dedicado `bakedDioramas` de `24 MiB` (`getOrBakeDiorama`); pré-carregamento em `prepareBattleArtwork` restrito aos recursos realmente sorteados por `DioramaSceneComposer.planFor(...)` com chave por `combat.combatId`.
- **`ui/vfx/VfxShaders.kt` e `ui/ArenaLighting.kt`:** introdução de `SpriteLightShaderHolder` (`@RequiresApi(33)`) para compilar AGSL uma única vez; conversão dos 6 shaders AGSL de `VfxRenderKit` para `lazy(LazyThreadSafetyMode.NONE)` com guarda explícita `Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU`; adição de `LocalVfxRenderKit`; reutilização de `shaderHolder` e `bitmapShader` em `LitEnemyPainter`.
- **`ui/diorama/DioramaRenderer.kt` e `ui/EnemySceneVisuals.kt`:** quantização de `groundY` em múltiplos de `16 px` para estabilidade do cache offscreen; reuso de `artwork?.getOrBakeDiorama(...)`; reuso de `SpriteLightShaderHolder` + `bitmapShader` por prop/inimigo; substituição de `painterResource` por `battleBitmapPainter` em `DioramaNearFrameLayer`.
- **`ui/ArenaAtmosphere.kt`, `ui/BattleEffects.kt`, `ui/vfx/VfxCanvasOverlay.kt`, `ui/BattlePlaybackScreen.kt` e `ui/BattlefieldStage.kt`:** shader de névoa hoisted fora de `if (compression != null)` e fora de `drawWithCache` em `ArenaGroundMist`; memoização de `VfxEngine.cueForFrame(...)`; leitura de `LocalVfxRenderKit.current` e hoisting de `clockState`/`finished` em `VfxCompletionOverlay`; provimento único de `LocalVfxRenderKit`, chaveamento de `DioramaSceneComposer.planFor` por `enemyKindsKey`, guardas de igualdade em `onGloballyPositioned` (`bounds`, `laneBounds`, `replayAnchors.viewport`, `effectAnchors.arena`, `effectAnchors.floorY`) e `drawWithCache` + `shimmerState` em `BattleVictoryCrest`.
- **`MainActivity.kt`:** `LaunchedEffect(prepareEligible, reduced)` com `delay(350L)` (quando `!reduced`) antes de ligar `prepareCombat = true`, evitando travar a entrada da tela inicial.

### Medições Perfetto / FrameTimeline e `gfxinfo` no Galaxy S25 Ultra (`SM-S938B`)
Detalhes brutos em [`p37-perfetto-resumo.txt`](bloco-c/p37-perfetto-resumo.txt). Para `bloco-c-eco-lobo`, `bloco-c-kael` e `bloco-c-abertura` (cujos fixtures encerram em `nextState.phase == PLANNING`), foi usado `.tooling/bloco-c-p37/medir-bloco-c.ps1`, cópia de `.tooling/refinamento-25d/s25/medir.ps1` ajustada para aceitar a conclusão automática do turno (`autoAdvanceNormalTurns = true` gravando `lastCompletedTurnResult` e avançando `activeCombat.turnNumber` para `2`).

| Lote (`SM-S938B`) | Baseline build 66 (`28–29/11`) | Build 68 (`02/12`, Bloco C) | Observações |
| --- | --- | --- | --- |
| `bloco-c-replay` (`turno-referencia.json`, 3 runs, 12,2 s) | `gfxinfo p95` mediana `20 ms`; GPU `p95` `13 → 11 ms`; jank `1,41% → 1,45%`; CPU/frame `9,18 → 10,95 ms`; `max_gap` `124,84 → 174,74 ms` | `fps` `100,68 / 100,58 / 99,91` (mediana **`100,58`**); `present_p95` **`8,32 ms`** (3/3); `max_gap` `149,79 / 166,41 / 149,80 ms` (mediana **`149,80 ms`**); CPU/frame `10,63 / 11,31 / 11,69 ms` (mediana `11,31 ms`); `gfxinfo p95` `19 / 19 / 20 ms` (mediana **`19 ms`**); GPU `p95` **`11 ms`** (3/3); jank `2,09% / 1,57% / 1,71%` | `CreateGraphicsPipeline` caiu de `20,4 ms` (Run 1) para `0,8 ms` (Run 2) e `0,6 ms` (Run 3). |
| `bloco-c-eco-lobo` (`eco-lobo.json`, 3 runs, 8,5 s) | `84,96–98,02 fps`; `p95` `16,65–25,38 ms` | **`89,97–101,75 fps`** (`101,75 / 100,09 / 89,97`); `present_p95` **`8,74–16,65 ms`**; CPU/frame `10,19–12,03 ms`; `max_gap` `83,23–116,52 ms` | `Decoding 840x1080 bitmap` Run 1: 4 decodes, pior **`3,39 ms`**. |
| `bloco-c-kael` (`kael.json`, 3 runs, 8,5 s) | `81,1 fps`; `p95` `24,97 ms`; `max` `58,27 ms`; 1 decode de `39 ms` | **`87,40–100,75 fps`** (`87,40 / 100,75 / 95,68`); `present_p95` **`8,32–16,65 ms`**; CPU/frame `10,77–12,23 ms`; `max_gap` `91,55–108,19 ms` | `Decoding 840x1080 bitmap` Run 1: 4 decodes, pior **`5,31 ms`** (vs `39 ms` na build 66). |
| `bloco-c-abertura` (`-CaptureStartup`, 2 runs, 8,5 s) | `antes do toque` máx. `124,82–133,15 ms` | `antes do toque`: **`112,87–113,34 fps`**, `p95 = 8,32 ms`, pior **`108,18–116,51 ms`**; `entrada`: `92,34–92,62 fps`, `p95 = 16,65 ms`, CPU/frame `11,83–12,00 ms`, `touch_frame_present_ms = 81,83–92,35 ms` | Após o checkpoint de entrada (`conclusao ate 300 ms`), houve pico de `249,64–258,02 ms` (`Choreographer#doFrame` `213,61–215,36 ms`) ao montar automaticamente a tela de planejamento do Turno 2 via `autoAdvanceNormalTurns`. |

---

## 2. P31 — Limpeza dos restos não bloqueantes da D4

- **Correção aplicada em [`CollectionScreen.kt`](../../android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/CollectionScreen.kt):** adicionado `debugBuild: Boolean = BuildConfig.DEBUG` em `cardSourceLinePt` para que `EntitlementSource.TEST_LOAN` exiba `"Emprestada nesta versão"` no release (mantendo `"Emprestada só para teste"` em debug).
- **Itens auditados e confirmados já corrigidos no código:** `D4-05` (`launchMode="singleTask"` no manifesto), `D4-06` (`"Deck salvo para novas jornadas."`), `D4-08` (`heroCollectionCount`), `D4-09` (`TelemetryRecorder` com `soloHeroSuffix`), `D4-11` (`AboutAndPrivacyDialog`), `D4-12` (`if (!fallen)`), `D4-13` (`homeResumeSummaryPt`), `D4-14` (`techniquesCollectionNotePt`), `D4-15` (`ExcludeDialogFromScrollCapture` aplicado aos `Dialog`/`AlertDialog`), `D4-19` e `D4-20` (`WordSafeText`), além de `F-02` (rolagem em detalhe de níveis). `D4-07` (arte definitiva de `BIGORNA_FIRME`) permanece rastreada em **P28**.
- **Regressão JVM:** criado [`P31AndP37RegressionTest.kt`](../../android/app/src/test/kotlin/br/com/ressonancia/prototype/ui/P31AndP37RegressionTest.kt) com 5 testes cobrindo `homeResumeSummaryPt`, `techniquesCollectionNotePt`, `cardSourceLinePt` em release/debug, resumo de `TelemetryRecorder` em `LOCAL_DUO` e estabilidade de `DioramaSceneComposer.planFor` diante de variações de HP/guarda/status.

---

## 3. P32 — Atualização e execução completa dos testes instrumentados

### Ajustes em testes desatualizados (`android/app/src/androidTest`)
1. [`PlaytestRulesetTest.kt`](../../android/app/src/androidTest/kotlin/br/com/ressonancia/prototype/ui/PlaytestRulesetTest.kt): adicionado `compose.waitForIdle()` após `setContent` e `dismissPrologueIfShown()` (`prologue-skip`) ao iniciar jornada fora de `T.3` em perfil limpo (`7/7` OK em `16,318 s`).
2. [`ImpactoInteractionTest.kt`](../../android/app/src/androidTest/kotlin/br/com/ressonancia/prototype/ui/ImpactoInteractionTest.kt): definido `compose.mainClock.autoAdvance = false` antes de confirmar o plano para que `autoAdvanceNormalTurns = true` não avance para o Turno 2 antes de validar retomada e idempotência de confirmação dupla (`2/2` OK em `9,867 s`).
3. [`EnemySceneInteractionTest.kt`](../../android/app/src/androidTest/kotlin/br/com/ressonancia/prototype/ui/EnemySceneInteractionTest.kt): inspecionados os pixels de `isolatedSpriteFlashDoesNotTintItsNeighbour` (corpo superior `max_diff = 0`, região direita `max_diff = 0`, faixa inferior da sombra suave de piso `drawEnemyCastShadow` com delta RGB `5`); validado `bodyMaxDelta <= 4` nos 85% superiores e `floorMaxDelta <= 8` na faixa inferior (`3/3` OK em `14,422 s`).

### Cobertura executada no Galaxy S25 Ultra (`SM-S938B`)
**42 classes instrumentadas ativas aprovadas** (`225/225` testes aprovados, `0` falhas):
- Corrigidas acima: `PlaytestRulesetTest` (`7`), `ImpactoInteractionTest` (`2`), `EnemySceneInteractionTest` (`3`).
- Bloco de validação direta e rede local: `PreCombatScreensFitTest` (`12`), `ScrollCaptureGuardTest` (`3`), `LargeFontWordSafeLabelsTest` (`17`), `DioramaRuinsVisualTest` (`5`), `EnemyImmersionVisualTest` (`17`), `BossStagingVisualTest` (`18`), `BattleFeedbackCaptureTest` (`12`), `ApprovedCombatLayoutTest` (`1`), `RemoteRoomInteractionTest` (`10`, com `:server:installDist`, `start-remote-server.ps1`, `adb reverse tcp:18080 tcp:18080` e `remoteServerUrl=http://127.0.0.1:18080`, servidor encerrado após o lote).
- Demais 29 classes ativas: `AdventureSceneDisclosureTest` (`1`), `BattleCoopPlaybackTest` (`2`), `BattlefieldInteractionTest` (`6`), `BattlePlaybackFlowTest` (`3`), `BotPromotionAndroidContinuityTest` (`4`), `BotRemainingAndroidContinuityTest` (`3`), `BotWindowAndroidContinuityTest` (`3`), `CardSourceDetailTest` (`3`), `CardTierArtUiTest` (`4`), `CollectionAndDeckScreensTest` (`12`), `CombatTouchInteractionTest` (`1`), `DamageAccountingPresentationTest` (`2`), `DirectTargetInteractionTest` (`4`), `FinishLayoutTest` (`2`), `FirstMatchTipsInteractionTest` (`3`), `FullBleedCardsTest` (`2`), `GameplayClarityTest` (`3`), `JourneySceneTest` (`7`), `NaturalAdventureTelemetryTest` (`4`), `PaintedMaterialsTest` (`2`), `PolishV2LayoutTest` (`7`), `PortraitAndAlignmentTest` (`2`), `ProvaScreensTest` (`5`), `TechniqueCutInTest` (`2`), `UsabilityAccessibilityTest` (`14`), `VictoryAndResourcesTest` (`4`), `VolteriaArenaAndCodexTest` (`7`), `VolteriaLoanAndMarkTest` (`2`), `WorldVisualThemeTest` (`3`).
- Nova classe adicionada para P33: `AudioFullCoverageTest` (`2`).

---

## 4. P33 — Áudio completo no Galaxy S25 Ultra (`SM-S938B`)

- Criado [`AudioFullCoverageTest.kt`](../../android/app/src/androidTest/kotlin/br/com/ressonancia/prototype/audio/AudioFullCoverageTest.kt) (`2/2` OK em `6,78 s` no S25 Ultra):
  1. Decodifica via `MediaPlayer.create` todos os **28 clipes** de `NarrationAssets.clips` e todas as **5 faixas musicais** (`music_solvarra_loop`, `music_prova_loop`, `music_battle_loop`, `music_volteria_loop`, `music_volteria_battle_loop`).
  2. Exercita `SoundEffectsManager` na looper principal em exploração de Solvarra + narração `j_taverna` (`isPlaying`, `durationMs > 0`, `positionMs > 0`), Prova, Boss de Solvarra Fase 1 e Fase 2 + cues táticos/nomeados, exploração de Voltéria + narração `v_estacao` (`positionMs > 0`), combate em Voltéria + pulso de Sobrecarga, troca foreground/background e `release()`.
- Evidências em `entregas/evidencias-0.7.0/bloco-c/`: `audio-full-coverage.txt`, `audio-logcat.txt` (`0` avisos/erros de `RessonanciaAudio`), `audio-dumpsys.txt` (concessão/abandono de foco `USAGE_GAME`/`CONTENT_TYPE_MUSIC` e ciclo de `MediaPlayer` para `uid:10630`) e `audio-media-session.txt`.

---

## 5. P34 — Migração de save (`67 → 68`) e bateria final

- **Migração debug no Galaxy S25 Ultra (`migracao-debug-67-68.txt`):** instalado `.tooling/play-alpha-67/ressonancia-0.7.0-beta.19-debug.apk` (`versionCode = 67`) em `br.com.ressonancia.game.debug`, criada jornada solo até o Combate 1 ativo (`combat_adv_d6606b35_j1_vila`, `schemaVersion = 1`), registrados os SHA-256 dos 4 arquivos em `files/ressonancia_data`, instalado `app-debug.apk` (`versionCode = 68`) via `adb install -r`, confirmados SHA-256 100% idênticos antes da abertura e retomada limpa direta ao Combate 1 via `"Continuar aventura"` com `0` erros/avisos de migração no `logcat`. Dados de teste de debug removidos em seguida; `br.com.ressonancia.game` (`versionCode = 67`, `com.android.vending`) intacto e `svc power stayon false` restaurado.
- **Bateria Gradle após a edição final (`BUILD SUCCESSFUL` em `3m 42s`):**
  - `:core:test`: **694** aprovados em **109** suítes (`7` opt-in ignorados, `0` falhas; `git diff android/core` vazio)
  - `:server:test`: **51/51** em **8** suítes (`0` falhas; `git diff android/server` vazio)
  - `:app:testDebugUnitTest`: **419/419** em **64** suítes (`0` falhas)
  - `:app:lintDebug`: **0** erros (`36` avisos)
  - `:app:lintRelease`: **0** erros (`26` avisos)
  - `android/app/build/outputs/apk/debug/app-debug.apk`: `59.732.276` bytes, SHA-256 `DE35F537FD87582965681ABCE463396C30628339A3171D49C28A8E07C37CEEB4`
  - `android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk`: SHA-256 `413D9688AAC5D53616B4C3C512C32945B070B2FABC01F2894F9695935A81BC16`
  - `android/app/build/outputs/bundle/release/app-release.aab`: `49.292.552` bytes, SHA-256 `F3AC0F27F50C5D2B54D0C79CEABB1EFDC79113D21A062FB8D9509874C7F39A63`, `jarsigner -verify` → `jar verified.` (código de saída `0`)

---

## 6. Pendências externas que seguem em aberto

1. **P37 e P33 em aparelho Android intermediário:** apenas o flagship Samsung Galaxy S25 Ultra esteve conectado; não foi possível medir FPS/CPU/tempo de quadro em aparelho intermediário em relação ao orçamento de `16,7 ms`.
2. **P33 — escuta humana pelos alto-falantes:** a cobertura automática no aparelho (`AudioFullCoverageTest` + `dumpsys`/`logcat`) validou decodificação, foco e avanço de reprodução dos 28 clipes, 5 trilhas e transições, mas resta confirmação auditiva humana para narração, Voltéria e transições.
3. **P34 — migração real via Play Store (`67 → 68`):** o teste in-place foi executado no pacote `.debug`; falta enviar o novo release com as alterações do Bloco C para o Play Console e validar a atualização via Play Store no aparelho que já possui save no build `67`.

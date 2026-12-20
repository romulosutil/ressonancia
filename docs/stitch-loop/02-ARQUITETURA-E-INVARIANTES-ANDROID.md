# Arquitetura e Invariantes Técnicos Android

> **Resumo para o Stitch Loop:** Aplicação Android nativa em Kotlin + Jetpack Compose com motor puro em JVM (`:core`), camada visual Compose (`:app`) e servidor local autoritativo para testes de dupla remota (`:server`). **Nenhum framework de DI externo (sem Hilt/Koin); injeção simples por construtores.**

---

## 1. Identidade, Versão e Stack (`android/gradle/libs.versions.toml` e `android/app/build.gradle.kts`)

| Propriedade | Valor vigente |
|---|---|
| `applicationId` | `br.com.ressonancia.game` (`br.com.ressonancia.game.debug` em `debug` para coexistência lado a lado) |
| `namespace` | `br.com.ressonancia.prototype` |
| Versão vigente do código | `0.7.0-beta.22` (`versionCode = 70`, `07/12/2026`) |
| SDKs | `minSdk = 26` · `compileSdk = 36` · `targetSdk = 36` |
| Linguagem e Toolchain | Kotlin `2.0.21` · AGP `8.7.3` · JDK `17` |
| UI & Runtime | Compose BOM `2024.10.01` · Material 3 · Foundation · Activity Compose `1.9.3` · Lifecycle `2.8.7` |
| Serialização e Async | `kotlinx-serialization-json 1.7.3` · `kotlinx-coroutines 1.9.0` |
| Testes | JUnit `4.13.2` · `androidx.test.ext:junit 1.3.0` · Espresso `3.7.0` · Compose UI Test |

---

## 2. Estrutura de Módulos (`android/settings.gradle.kts`)

### `:core` — Motor puro Kotlin/JVM (`android/core/src/main/kotlin/br/com/ressonancia/core/`)
**Regra inegociável: ZERO importações `android.*` ou `androidx.*`.** Toda regra de negócio, RNG, catálogo e IA mora aqui.

| Pacote | Responsabilidade |
|---|---|
| `model/` | Modelos imutáveis e `@Serializable`: `CombatState`, `PhysicalCard`, `AdventureState`, `TurnResolutionResult`, `CombatDomainEvent`, `JourneyPhase`, etc. |
| `content/` | Catálogos centrais: `RulesetCatalogue`, `CollectionCatalogue`, `JourneyCatalogue`, `EraCatalogue`, `SiteCatalogue`, `EnemySkinCatalogue`, `JourneyBalance`, `SidegradeVerdicts`. |
| `rules/` | Fachada `GameEngine` (`setupCombat`, `validatePlan`, `preview`, `resolveTurn`, `inspirationSpentBy`), `HandAndMergeRules`, `DamageAndEffectsRules`, `DelayedStrikeRules`, `EloPromotionRules`, `OverloadRules`, `PlanAssistanceRules`, `TurnPlaybackBuilder`, `DeterministicRng` e `effects/` (`EffectOp`, `EffectInterpreter`, `LegacyCardCompiler`). |
| `adventure/` | `AdventureEngine`, `JourneyDirector`, `PreparedAdventureDirector`. |
| `narrator/` | Contrato `NarratorProvider`, `OfflineNarrator`, `SceneValidator`, `ThreatCatalogue`, `NarratorDecisionRecord`. |
| `bot/` | `UtilityBotPlanner` (`bridge-8-utilidade`, padrão em Voltéria/`5.0-J.4`) com `BotUtilityCatalogue` e `UtilityConsiderations`; `BotPlanner` (`bridge-7-elo-janela`, congelado para Presente clássico/remoto). |
| `chronicle/`, `collection/`, `shop/` | `PlayerCollection`, `Sku`, `EntitlementStore`, `AchievementCatalogue`, Crônica persistente por pivôs. |
| `puzzle/`, `replay/`, `remote/` | Provas de lógica, reprodução/digests e modelos/visões filtradas de sala remota. |

### `:app` — Apresentação e Persistência (`android/app/src/main/kotlin/br/com/ressonancia/prototype/`)

| Pacote / Arquivo | Responsabilidade |
|---|---|
| `MainActivity.kt` | Ponto de entrada, `RessonanciaAppRoot`, ciclo de vida de áudio, proteção de scroll capture. |
| `ScrollCaptureGuard.kt` | `excludeDescendantsFromScrollCapture()` (previne crash do Android/Compose 1.7 na captura longa de tela). |
| `AppLinks.kt` | URL canônica da Política de Privacidade (`https://ressonancia-privacidade.vercel.app/`). |
| `ui/` | Telas Compose, `RessonanciaViewModel` (`AppScreen` + `RessonanciaUiState`), `GameDesignSystem`, `WorldVisualTheme`, `VolteriaVisuals`, `BattlefieldStage`, `BattlePlaybackScreen`, `CombatScreen`, `PerkRewardScreen`, `ProvaScreens`, `JourneyScreens`, `CollectionScreen`, `DeckSelectionScreen`, etc. |
| `ui/vfx/` | Motor de efeitos 2.5D e shaders AGSL (`VfxMath`, `VfxModels`, `VfxShaders`, `VfxSprites`, `VfxRenderers`, `VfxEngine`, `VfxCanvasOverlay`, `Prova25DRenderers`). |
| `ui/diorama/` | Compositor e renderizador de cenários 2.5D (`DioramaModels`, `DioramaBiomeCatalogue`, `DioramaRuinsCatalogue`, `DioramaSceneComposer`, `DioramaRenderer`). |
| `persistence/` | `SaveRepository`, `CollectionRepository` (armazenamento em `filesDir/ressonancia_data/`). |
| `audio/` | `SoundEffectsManager` (`MediaPlayer` / `SoundPool`, 28 clipes Kokoro offline + 5 trilhas adaptativas). |
| `remote/` | `RemoteViewModel`, `RemoteSessionRepository` (em `noBackupFilesDir/remote/`). |
| `export/`, `economy/` | Exportação do relatório técnico de feedback e camada local de economia. |

### `:server` — Servidor Remoto Local (`android/server/src/main/kotlin/br/com/ressonancia/server/`)
Servidor autoritativo Kotlin/JVM reutilizando `:core`: `RemoteServer.kt`, `RoomService.kt`, `WireSchema.kt`, `LegacyViewCompat.kt`.

---

## 3. Mapa de Telas (`AppScreen` em `RessonanciaViewModel.kt`)

`HOME` · `MODE_SETUP` · `ADVENTURE_SCENE` · `COMBAT` · `REFERENCE_SCENARIOS` · `REPORT_AND_SETTINGS` · `VICTORY_JOURNAL` · `REMOTE_ROOM` · `MORE` · `COLLECTION`

*(Fluxos internos dentro de `ADVENTURE_SCENE` incluem Prólogo ilustrado em 3 cartões, Cenas de Ato, Provas `JourneyPhase.PUZZLE`, Bênçãos `JourneyPhase.PERK_PICK` via `PerkRewardScreen`, Empréstimo pós-luta e "Passe o aparelho".)*

---

## 4. Invariantes Técnicos Obrigatórios

1. **Fonte única de regras no `:core`:** prévia (`GameEngine.preview`), bot e execução (`GameEngine.resolveTurn`) chamam exatamente o mesmo código. A UI **nunca** calcula dano ou aplica regra alternativa por conta própria.
2. **Aritmética determinística:** percentuais usam inteiros/pontos percentuais com arredondamento inteiro explícito do GDD; estado de RNG é serializado e avançado exclusivamente pelo `:core` (prévia, UI e bot não consomem RNG real).
3. **Commit atômico antes da animação:** ao confirmar um turno, o `ViewModel` resolve e grava atomicamente (arquivo temporário + substituição) o próximo estado, o log e o `resultId` **antes** de animar o replay. Se o processo morrer no meio do replay, a retomada continua a exibição sem reexecutar `resolveTurn`.
4. **Proteção de save e coleção:**
   - Arquivo de coleção corrompido é renomeado para `.corrupt` e o jogo recupera o `.bak`.
   - Arquivo salvo por versão mais nova do jogo nunca é sobrescrito silenciosamente.
   - `VictoryProgress` é idempotente por `combatId:attemptId`.
5. **Contrato `debug` vs `release`:**
   - **Permissão `INTERNET`:** proibida no `AndroidManifest.xml` principal; existe **somente** em `src/debug/AndroidManifest.xml`.
   - **Backup:** `allowBackup="false"` com `xml/backup_rules` e `xml/data_extraction_rules` excluindo `ressonancia_data`.
   - **Ofuscação e serialização:** `isMinifyEnabled = true` e `isShrinkResources = true` com `proguard-rules.pro` cobrindo classes `@Serializable` (validado por `ReleaseSerializationSmokeTest`).
   - **Ferramentas internas ocultas em `release`:** quando `BuildConfig.DEBUG == false`, ocultar `"Dupla online · teste local"` (`REMOTE_ROOM`), interruptores internos de ruleset/empréstimo de teste e campo de seed manual; fluxo de exportação usa **"Exportar relatório de feedback"**.
6. **Segurança e Play Console:**
   - App ID Play Console: `4972098522465445094`.
   - Data Safety: **"Não coleta / Não compartilha"** (exportação de relatório é ação manual iniciada pelo usuário).
   - Status de conta: **"Não comerciante"**.
   - **Nunca** versionar ou referenciar arquivos `.jks`, `.keystore` ou senhas no Git (a chave de upload vive fora do repo).

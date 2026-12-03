# Ressonância 0.7.0-beta.20 na Google Play

02/12/2026 · `versionCode 68` · `br.com.ressonancia.game` · código de `33cd602` com o bump de versão em `android/app/build.gradle.kts` e ajuste de rolagem em `JourneySceneTest.kt` (Fases 2 e 3 + Diorama Ruínas v1.0).

## Build assinada

| Artefato | Tamanho | SHA-256 |
|---|---:|---|
| [AAB release](../../.tooling/play-alpha-68/ressonancia-0.7.0-beta.20-release.aab) | 49.277.595 bytes | `1C81B1C1805327D131B5A624EC7AE6182045BE5CE98AFF7858B6A876C33D4DEE` |
| [APK release](../../.tooling/play-alpha-68/ressonancia-0.7.0-beta.20-release.apk) | 46.199.966 bytes | `4D321BEBE2C09B66BD03BA0066951B667000C289336E71BD76368D79E6745139` |
| [APK debug](../../.tooling/play-alpha-68/ressonancia-0.7.0-beta.20-debug.apk) | 57.914.784 bytes | `44E4CA319CD394CACFC339BB21B24304680C75637D95E19B10F1FDB083708B3B` |

O AAB passou pelo `bundletool validate`, `bundletool dump manifest` e `jarsigner -verify -certs` (`jar verified.`), com o mesmo certificado da chave de upload `CN=Ressonancia Studio` (SHA-256 `DC:B6:54:A9:E9:48:5C:ED:90:20:2F:F5:6B:A1:E0:B6:A4:05:B2:B0:11:2B:C0:0E:B8:76:6B:40:C0:73:6B:CF`). O manifesto release exige API 26 ou superior, tem SDK de destino 36, não declara `android.permission.INTERNET` e inclui `BUNDLE-METADATA/com.android.tools.build.obfuscation/proguard.map` (`55.615.184` bytes). O APK release foi verificado com `aapt2`, `apksigner` (v2) e `zipalign -c -P 16 -v 4` (`ZIPALIGN_EXIT=0`, alinhamento de 16 KiB nas quatro ABIs de `libandroidx.graphics.path.so`). [Registro da validação](../../.tooling/play-alpha-68/validacao-artefatos.txt)

## Verificação automatizada (JVM e Lint)

| Módulo ou variante | Resultado |
|---|---|
| Motor (`:core:test --rerun-tasks`) | **694** aprovados, **7** opt-in ignorados, **0** falhas em **109** suítes (execução sequencial). |
| Servidor (`:server:test`) | **51/51** aprovados, **0** falhas em **8** suítes. |
| App debug (`:app:testDebugUnitTest`) | **414/414** aprovados, **0** falhas em **63** suítes (incluindo `Fase2PowerBannerAndClarityTest`, `Fase3VolteriaNarrationAndPrologueTest` e `DioramaSceneComposerTest`). |
| Android Lint (`lintDebug` / `lintRelease`) | **0** erros em ambas as variantes (`36` avisos em `debug` e `26` em `release`). |

[Log `:core:test`](../../.tooling/play-alpha-68/gradle-core.log) · [Log `:server:test`](../../.tooling/play-alpha-68/gradle-server.log) · [Log `:app:testDebugUnitTest`](../../.tooling/play-alpha-68/gradle-app-unit.log) · [Log Lint](../../.tooling/play-alpha-68/gradle-lint.log) · [Log build](../../.tooling/play-alpha-68/gradle-build.log)

## Validação física no Galaxy S25 Ultra (`SM-S938B`)

No **Galaxy S25 Ultra (`SM-S938B`, Android 17 / API 37)** via ADB (`192.168.15.2:42073`), `debug 68` foi instalado sobre `debug 67` mantendo inalterado o SHA-256 de `profileInstalled` (`c4cb5f6c39c78dfdc86050b3e8d6abdde1d1d84ba47083ef3c457b96c33e46eb`).

- **106/106 testes instrumentados aprovados em 16 classes focadas** cobrindo Diorama Ruínas v1.0, Fases 2 e 3, Voltéria, Códex, Coleção/Deck e Combate/Replay/Imersão:
  - **Lote 1 (Diorama Ruínas + Banner de Poder + VFX):** `DioramaRuinsVisualTest` (5), `TechniqueCutInTest` (2), `BattleFeedbackCaptureTest` (12) → **19/19** ([log](../../.tooling/play-alpha-68/s25/lote1-diorama-vfx.txt)).
  - **Fases 2 e 3, Voltéria e UI (execução por classe):** `GameplayClarityTest` (**3/3**), `VolteriaArenaAndCodexTest` (**7/7**), `VolteriaLoanAndMarkTest` (**2/2**), `CollectionAndDeckScreensTest` (**12/12**), `PolishV2LayoutTest` (**7/7**), `JourneySceneTest` (**7/7** após ajustar `performScrollTo()` em `opt_j2_caravana` no teste com fonte `1,5×` em `360×640 dp`, pois a narração sempre visível da Fase 3 deslocou o card para abaixo da dobra).
  - **Combate, Replay, Imersão e Interações (execução por classe):** `BattlePlaybackFlowTest` (**3/3**), `DamageAccountingPresentationTest` (**2/2**), `CardTierArtUiTest` (**4/4**), `CombatTouchInteractionTest` (**1/1**), `DirectTargetInteractionTest` (**4/4**), `EnemyImmersionVisualTest` (**17/17**), `BossStagingVisualTest` (**18/18**).
  - Nota de execução: quando executadas em lote único grande ou sem pausa entre processos no Android 17, algumas suítes sofreram queda do runner (`Process crashed.` / `VM exiting with result code 0`) ou perda de hierarquia por tela; todas passaram integralmente quando reexecutadas isoladamente por classe com pausa entre processos.
- **Capturas do Diorama Ruínas no aparelho:** extraídas 4 capturas reais (`diorama-ruins-seed1-courtyard.png`, `diorama-ruins-seed2-colonnade-attack.png`, `diorama-ruins-seed3-altar-eclipse.png`, `diorama-ruins-reduced-motion.png`) em [`.tooling/play-alpha-68/s25/diorama-ruinas/`](../../.tooling/play-alpha-68/s25/diorama-ruinas/) e inspecionadas visualmente (piso contínuo, barras de vida sem oclusão, braseiros simétricos no Altar, bote do Eco-Lobo diante da lente e modo estático com movimento reduzido).
- **Abertura fria real de `debug 68`:** `LaunchState: COLD`, `TotalTime: 1557 ms` (`WaitTime: 1559 ms`), `0` linhas de erro/FATAL/ANR no `logcat` ([log](../../.tooling/play-alpha-68/s25/debug68-cold-start.txt)).
- **Pacote release da Play Store no S25 Ultra:** verificado em modo somente leitura via `dumpsys package br.com.ressonancia.game` permanecendo no `versionCode=67` (`0.7.0-beta.19`, `installerPackageName=com.android.vending`) até o autor baixar a atualização `68` pelo Teste interno.

## Google Play Console e Playtest humano (P7)

- **Upload e publicação (02/12/2026):** o AAB `68 (0.7.0-beta.20)` foi enviado e publicado exclusivamente na faixa **Teste interno** (track `4701719484739638521`, release `4`), mantendo apenas a lista **"Autor"** (1 usuário), com status **Disponível para testadores internos** e notas `pt-BR` preenchidas.
- **Detalhes relatados na revisão do Console:** SDK de destino `36`, API `26+`, arquivo de mapeamento ReTrace/ProGuard anexado, `45,8 MB` (`+3,87 MB`), `18.364` dispositivos compatíveis na página da release (`18.357` na revisão: `11.672` telefones, `6.589` tablets, `5` TV, `12` Carro, `77` Chromebook, `2` Android XR, `0` perdidos), `0` erros e `1` aviso não bloqueante de ausência de símbolos de depuração nativa.
- **Visão geral da publicação e Pré-lançamento:** envio 3 (descrição `pt-BR` de Voltéria enviada em 30/11) já consta como **Publicado** (`Publicação gerenciada` desativada, sem alterações não publicadas). O **Relatório de pré-lançamento** segue sem relatório gerado (*"Fazer upload de artefatos para gerar relatórios de pré-lançamento"*).
- **Confirmação de playtest humano (P7):** em `02/12/2026`, o autor confirmou ter jogado pessoalmente a versão instalada no Galaxy S25 Ultra (`0.7.0-beta.19`, build `67`). A conferência humana específica do build `68` (`0.7.0-beta.20`) fica disponível pelo link do Teste interno assim que a Play Store atualizar o aparelho de `67` para `68`.

[Build 68 no Console](https://play.google.com/console/u/0/developers/6759171071905571011/app/4972098522465445094/tracks/4701719484739638521/releases/4/details) · [Participação no teste interno](https://play.google.com/apps/internaltest/4701719484739638521)

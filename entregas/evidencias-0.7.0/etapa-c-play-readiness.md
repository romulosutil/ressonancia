# Relatório — 0.7.0 · Etapa C (Preparação Google Play e `.aab` de Teste Fechado #1)

**Data:** 24–25/11/2026  
**Versão:** `0.7.0-beta.1` (`versionCode = 49`)  
**Pacote `release`:** `br.com.ressonancia.game` (App ID Play Console: `4972098522465445094`; imutável após o 1º upload na Google Play)  
**Pacote `debug`:** `br.com.ressonancia.game.debug` (coexistência lado a lado habilitada via `applicationIdSuffix = ".debug"`)  
**SDKs:** `compileSdk = 36` · `minSdk = 26` · `targetSdk = 36` (`android.suppressUnsupportedCompileSdk=36` em `android/gradle.properties`)

> **Escopo e transparência da validação:** a chave permanente de upload (`ressonancia-upload.jks`, RSA 4096 bits, `CN=Ressonancia Studio`) foi gerada **fora do repositório** em `C:\Users\sutil\OneDrive\Documentos\Ressonancia-Play-Keys\` (junto com `CREDENCIAIS-UPLOAD-PLAY.txt`, ambos com permissão NTFS restrita ao usuário, sem `.jks`/`.keystore` no workspace). Os artefatos finais `app-release.aab` e `app-release.apk` (`versionCode = 49`, SDK 36) estão **assinados e verificados** (`jarsigner -verify` → `jar verified.` e `apksigner verify`). Na **Google Play Console**, a tentativa inicial com `versionCode = 48` (`targetSdk = 35`) foi rejeitada por exigir API `>= 36`, sendo substituída pelo rascunho #2 com `49 (0.7.0-beta.1)` (`SDK de destino: 36`). A validação em aparelho virtual ocorreu no emulador local `ressonancia_api35` na `versionCode = 48` imediatamente antes do ajuste apenas de Gradle/SDK para API 36 (sem mudança de código Kotlin/recursos); na tentativa de validar em **Galaxy S25 Ultra (`SM-S938B`)**, o aparelho não apareceu no USB data/ADB nem aceitou `adb connect 192.168.15.2:36577` sem novo pareamento TLS/USB.

---

## 1. Decisões confirmadas e configuração de pacote (`android/app/build.gradle.kts`)

1. **`applicationId` definitivo (`br.com.ressonancia.game`):** configurado em `defaultConfig`, mantendo `namespace = "br.com.ressonancia.prototype"` para preservar imports e testes existentes sem quebrar o projeto.
2. **Separação `debug` vs `release`:** `buildTypes.debug` aplica `applicationIdSuffix = ".debug"`, permitindo instalar o build `debug` (`br.com.ressonancia.game.debug`) e o build `release` (`br.com.ressonancia.game`) lado a lado no mesmo aparelho ou emulador.
3. **Versão do Teste Fechado #1:** `versionCode = 49` (`48` substituído após a Play Console exigir `targetSdk >= 36`) e `versionName = "0.7.0-beta.1"`.
4. **Conformidade API 36:** `platforms;android-36` instalado no SDK local, `android.suppressUnsupportedCompileSdk=36` adicionado em `android/gradle.properties`, `compileSdk = 36` e `targetSdk = 36` verificados via `aapt2 dump badging` e confirmados no upload da Google Play Console (`SDK de destino: 36`).
5. **Permissão `INTERNET` removida do `release`:** removida de `android/app/src/main/AndroidManifest.xml` e isolada exclusivamente em `android/app/src/debug/AndroidManifest.xml` (mantendo a Dupla Online e `RemoteRoomInteractionTest` operacionais no build `debug`, enquanto o `release` do Teste Fechado #1 é 100% offline).

---

## 2. Ícone adaptativo, otimização WebP e artes da loja (`entregas/play-store-0.7.0/`)

- **Ícone adaptativo do aplicativo:**
  - Vetores em `android/app/src/main/res/drawable/ic_launcher_background.xml` (gradiente radial escuro com brilho âmbar do Elo) e `drawable/ic_launcher_monochrome.xml` (ícone monocromático temático).
  - Descritores adaptativos em `mipmap-anydpi/ic_launcher.xml` e `mipmap-anydpi/ic_launcher_round.xml`.
  - Fallbacks em WebP gerados a partir de `art_ponte_flamejante.jpg` para todas as densidades (`mipmap-mdpi`, `hdpi`, `xhdpi`, `xxhdpi`, `xxxhdpi`: `ic_launcher_foreground.webp`, `ic_launcher.webp`, `ic_launcher_round.webp`).
  - Declaração explícita de `android:icon="@mipmap/ic_launcher"` e `android:roundIcon="@mipmap/ic_launcher_round"` em `AndroidManifest.xml`, eliminando `MissingApplicationIcon` no `lintRelease`.
- **Conversão WebP lossless de `drawable-nodpi/`:**
  - Todas as **27** imagens PNG grandes de `android/app/src/main/res/drawable-nodpi/` foram convertidas para WebP lossless (`quality=100, method=6`), mantendo as mesmas dimensões e **0 diferença RGBA** por pixel.
  - Tamanho total dos ativos em `drawable-nodpi/`: de **23.052.095 bytes** (PNG) para **14.889.450 bytes** (WebP) — economia direta de **8.162.645 bytes** (~7,78 MiB).
  - `EnemyVisualSpecTest` (`poseMarginsMatchThePaintings`) foi atualizado para ler cabeçalhos WebP (`VP8L`/`VP8X`) além de PNG (`IHDR`).
  - Auditoria de chamadas dinâmicas confirmou **0** usos de `getIdentifier` no código-fonte de `android/app/src/main` (`isShrinkResources = true` seguro sem `keep.xml`).
- **Artes prontas para a ficha da Google Play (`entregas/play-store-0.7.0/`):**
  - [`icon-512x512.png`](../play-store-0.7.0/icon-512x512.png): PNG 32-bit `512×512` 100% opaco (canal alfa mínimo/máximo = `255`), derivado de `art_ponte_flamejante.jpg`.
  - [`feature-graphic-1024x500.png`](../play-store-0.7.0/feature-graphic-1024x500.png): PNG `1024×500` derivado de `bg_tavern_heroes.jpg` com tipografia oficial `Alegreya` e `Alegreya Sans`.
  - [`PROMPT-ARTE-LOJA.md`](../play-store-0.7.0/PROMPT-ARTE-LOJA.md): prompts de referência em PT/EN caso o autor queira gerar arte panorâmica definitiva adicional no Google Flow.

---

## 3. Manifesto, backup, privacidade e R8 / ProGuard

- **Backup e extração de dados:**
  - `android:allowBackup="false"` em `AndroidManifest.xml`, combinado com `android:fullBackupContent="@xml/backup_rules"` e `android:dataExtractionRules="@xml/data_extraction_rules"` (`tools:targetApi="s"`), ambos excluindo `file="ressonancia_data"` para evitar restauração parcial ou inconsistente entre versões envolvendo `collection_v2.json`, `.bak`, `.corrupt`, `Crônica` e saves.
- **Orientação retrato (`android:screenOrientation="portrait"`):**
  - Mantida intencionalmente e documentada em comentário XML no `AndroidManifest.xml`, porque toda a grade tática da arena, cartas em mão e modais foi projetada para retrato a partir de `360 dp`; os avisos equivalentes do Lint (`LockedOrientationActivity` + `DiscouragedApi`) ficam registrados como decisão deliberada da UI desta entrega.
- **Tela "Sobre / Privacidade" no app:**
  - Criado `AboutAndPrivacyDialog.kt` exibindo `Ressonância · v0.7.0-beta.1`, `Código da versão: 49 · Regras da jornada: 5.0-J.4` (lidos via `BuildConfig`), declaração de privacidade offline ("nenhum dado pessoal, anúncio, rastreador ou telemetria é coletado ou enviado automaticamente pela internet"; relatório só sai quando a pessoa escolhe compartilhar/copiar) e passo a passo de feedback do Teste Fechado.
  - Em `MoreScreen` (`HomeAndAdventureScreens.kt`), adicionado o botão `"Sobre"` (`testTag = "more-about-privacy"`) no cabeçalho (`ScreenHeader`) em `debug` e `release`, mais o botão `"Sobre e privacidade · v0.7.0-beta.1"` (`testTag = "more-about-privacy-card"`) exclusivo de builds `release` (`!showDebugTools`).
- **R8 (`isMinifyEnabled = true`, `isShrinkResources = true`) e preservação de serialização:**
  - `android/app/proguard-rules.pro` preserva todas as classes anotadas com `@kotlinx.serialization.Serializable` em `br.com.ressonancia.**` (`class` / `$Companion` / `$serializer`), `kotlinx.serialization` `Serializer`s, `INSTANCE` de objetos e atributos `*Annotation*, InnerClasses, Signature, EnclosingMethod`.
  - Auditoria em `android/app/build/outputs/mapping/release/mapping.txt`: **164/169** tipos serializáveis auditados por script mantidos sem renomeação (`RENAMED: 0`), além dos **5** tipos de `core.content` (`CardDefinition`, `CardRankSpec`, `RhenImpetoMode`, `RulesetConfig`, `UltimateDefinition`) confirmados integralmente no `mapping.txt`.
  - Criado `ReleaseSerializationSmokeTest.kt` validando na JVM em modo `release` (`debugToolsEnabled = false`): migração `collection-v1` -> `v2` (`perfil-jornadas-repetidas.json`), início em `5.0-J.4`, turno completo com `MoveTarget.ToStart` + `ActionTarget.EnemyTarget` + eventos polimórficos, reinício frio (`SaveRepository` + `CollectionRepository`), compra na loja (`PurchaseRecord`, `LedgerOrigin.SHOP`, `ChronicleRules`) e exportação do relatório JSON/Markdown verificando `rulesetVersion = "5.0-J.4"`, `"economia"` e `"narratorDecisions"`.

---

## 4. Assinatura `release` e inventário dos artefatos finais

- `signingConfigs.release` em `android/app/build.gradle.kts` lê `RESSONANCIA_UPLOAD_STORE_FILE`, `RESSONANCIA_UPLOAD_STORE_PASSWORD`, `RESSONANCIA_UPLOAD_KEY_ALIAS` e `RESSONANCIA_UPLOAD_KEY_PASSWORD` primeiro de variáveis de ambiente e depois de `android/local.properties` (ignorado pelo Git), **sem** fallback para chave de debug nem senhas no código. Verificação final confirmou **0** arquivos `.jks` ou `.keystore` no workspace.
- Chave permanente de upload gerada em **`C:\Users\sutil\OneDrive\Documentos\Ressonancia-Play-Keys\ressonancia-upload.jks`** (`PKCS12`, RSA `4096` bits, validade `10.000` dias, alias `ressonancia-upload`, `CN=Ressonancia Studio, O=Ressonancia, L=Sao Paulo, ST=SP, C=BR`, certificado SHA-256 `DC:B6:54:A9:E9:48:5C:ED:90:20:2F:F5:6B:A1:E0:B6:A4:05:B2:B0:11:2B:C0:0E:B8:76:6B:40:C0:73:6B:CF`), acompanhada de backup restrito (`CREDENCIAIS-UPLOAD-PLAY.txt`) na mesma pasta em `Documentos` e configurada em `android/local.properties`.
- Verificação criptográfica nos artefatos finais gerados com `:app:bundleRelease :app:assembleRelease`:
  - `jarsigner -verify -verbose -certs app-release.aab` → **`jar verified.`** (`Signed by "CN=Ressonancia Studio, O=Ressonancia, L=Sao Paulo, ST=SP, C=BR"`).
  - `apksigner verify --print-certs app-release.apk` → **aprovado** (`Signer #1 certificate DN: CN=Ressonancia Studio...`).
  - `aapt2 dump permissions app-release.apk` → sem `android.permission.INTERNET`.

| Artefato | Caminho | Tamanho (bytes) | SHA-256 | Observação |
|---|---|---|---|---|
| Bundle Google Play (`.aab`) assinado | `android/app/build/outputs/bundle/release/app-release.aab` | `34.193.190` | `50BB341FEE4815D250E14514089E1B8D2E45E8E9FFB4432EF11B282CB74DC60C` | **Assinado** (`jar verified.`, `versionCode 49`, `targetSdk 36`; enviado ao rascunho #2 na Play Console) |
| APK `release` assinado | `android/app/build/outputs/apk/release/app-release.apk` | `31.410.216` | `8C2F5D6DDAD7BFE2170B7302C0C89E2D0D1F9F4A93B3626F7455CD2815195B30` | Sem `INTERNET`; `br.com.ressonancia.game` (`versionCode 49`, `targetSdk 36`, `apksigner` OK) |
| APK `debug` | `android/app/build/outputs/apk/debug/app-debug.apk` | `45.242.409` | `C7E6947456DA8A400E79A0A62A45984CCBA1BFFD29739964B9E75542A338E86E` | Com `INTERNET`; `br.com.ressonancia.game.debug` (`-7,77 MB` vs `0.7.0-dev.3` graças ao WebP) |
| Mapeamento R8 | `android/app/build/outputs/mapping/release/mapping.txt` | — | — | Embutido automaticamente no `.aab` pelo AGP 8.7.3 (anexo ReTrace ativo na Play Console) |
| Kit da Play Store | [`../play-store-0.7.0/FICHA-PLAY-STORE.md`](../play-store-0.7.0/FICHA-PLAY-STORE.md) · [`PRIVACIDADE.html`](../play-store-0.7.0/PRIVACIDADE.html) | — | — | Textos da ficha, respostas de Segurança dos Dados/IARC e política HTML |

---

## 5. Resultados de compilação, testes, lint e emulador

### Bateria executada na `versionCode = 49` (SDK 36)
Comando executado na raiz com JDK 21 e Android SDK 36 (`--offline --no-daemon --console=plain`):
`.\android\gradlew.bat -p android :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:lintRelease :app:assembleDebug :app:assembleRelease :app:bundleRelease` → **`BUILD SUCCESSFUL` em 4m 14s**:

- **`:app:testDebugUnitTest`:** `354` testes em `50` suítes (`0` falhas, `0` ignorados; inclui `ReleaseSerializationSmokeTest` e `EnemyVisualSpecTest` adaptado ao WebP).
- **`:app:compileDebugAndroidTestKotlin`:** compilado sem erros.
- **Golden digests:** todos os **18/18** arquivos `.txt` em `android/core/src/test/resources/digests/` intactos.
- **`:app:lintRelease`:** `0` erros, `11` avisos (`GradleDependency`: 4, `LockedOrientationActivity`: 1, `DiscouragedApi`: 1, `VectorPath`: 3, `IconXmlAndPng`: 2; `MissingApplicationIcon` e `UnusedResources` ausentes).
- **`:app:lintDebug`:** `0` erros, `13` avisos (`GradleDependency`: 6, mais os 7 acima).
- **`aapt2 dump permissions` e `badging`:** confirmam `br.com.ressonancia.game` (`versionCode=49`, `versionName=0.7.0-beta.1`, `compileSdkVersion=36`, `minSdkVersion=26`, `targetSdkVersion=36`) sem `android.permission.INTERNET` no `release`.

### Bateria `--rerun-tasks` anterior ao bump apenas de Gradle/SDK (`versionCode = 48`, SDK 35)
Sem nenhuma alteração em `android/*/src` entre `48` e `49`, a bateria completa `--rerun-tasks` (`BUILD SUCCESSFUL` em `8m 29s`, `136/136` tarefas) validou também:
- **`:core:test`:** `697` testes em `108` suítes (`0` falhas; `7` harnesses de simulação opt-in ignorados: `UtilityMeasurementHarness`, `CoopPlaytestHarnessTest`, `EnemyPressureProbeTest`, `J4MeasurementHarness`, `SidegradeD1Harness`, `SidegradeLimitCasesHarness`, `SidegradeParityHarness`).
- **`:server:test`:** `51` testes em `8` suítes (`0` falhas, `0` ignorados).

### Validação no emulador local (`ressonancia_api35`, Android 15 / API 35, `360×640 dp`, `versionCode = 48`)
> **Nota:** durante o teste instrumentado inicial em `emulator-5554`, `PreCombatScreensFitTest` identificou duas falhas reais: (1) o rótulo de versão `0.7.0-beta.1` aparecia tanto no botão de `MoreScreen` quanto no modal `AboutAndPrivacyDialog`, causando ambiguidade no matcher de teste; e (2) a adição do terceiro interruptor `TEST_LOAN` (Etapa B) fazia `more-scroll` em modo `debug` exceder `640 dp` em `172 px` (`86 dp`). Rótulos da seção de teste em `PlaytestRules.kt` e espaçamento/subtítulos internos de `showDebugTools` em `MoreScreen` foram compactados mantendo o layout `release` inalterado, e a bateria `--rerun-tasks` (`versionCode = 48`) rodou após esse ajuste.

1. **`PreCombatScreensFitTest` (`connectedDebugAndroidTest` em `emulator-5554`):** **9/9 aprovados** (`0` falhas, `0` ignorados), validando `MoreScreen` em `debug` e `release` sem rolagem a `100%` de fonte e abertura/fechamento de `AboutAndPrivacyDialog`.
2. **Coexistência lado a lado no emulador:** após `adb install -r` de `app-debug.apk`, `pm list packages br.com.ressonancia` listou simultaneamente `package:br.com.ressonancia.game` e `package:br.com.ressonancia.game.debug`.
3. **Playthrough E2E no APK `release` minificado/assinado com chave efêmera** *(executado em `0.7.0-beta.1` imediatamente antes do ajuste de altura exclusivo da seção debug de `MoreScreen`)* — 9 capturas em [`etapa-c-emulador/`](etapa-c-emulador/):
   - `01-release-home.png`: Home inicial sem ferramentas internas.
   - `02-release-mais.png`: **Mais** ocultando remoto, regras de teste e seed manual, exibindo `"Sobre"` e `"Sobre e privacidade · v0.7.0-beta.1"`.
   - `03-release-sobre-privacidade.png`: modal `AboutAndPrivacyDialog` com versão `0.7.0-beta.1`, regras `5.0-J.4`, política offline e guia de feedback.
   - `04-release-deck-j4.png`: montagem do deck `5.0-J.4` com técnicas emprestadas (`TEST_LOAN`) no build `release`.
   - `05-release-luta1-vitoria.png`: vitória na Luta 1 (`+5 ◆` em 6 turnos).
   - `06-release-retomada-home.png`: retomada pós-`am force-stop` mantendo **"Continuar aventura"** e saldo `5 ◆`.
   - `07-release-loja.png`: loja pós-vitória na Caravana (Ato 2) com `20 ◆`.
   - `08-release-compra-confirmada.png`: compra da técnica aprovada **`Corte Solar`** (`20 ◆` -> `0 ◆`).
   - `09-release-relatorio-exportado.png`: exportação do relatório JSON em `/data/user/0/br.com.ressonancia.game/files/` com `"appVersion": "0.7.0-beta.1"`, sem exceções de serialização ou crash no `logcat`.

---

## 6. Estado na Google Play Console e próximos passos para enviar o Teste Fechado

1. *(Concluído)* Chave definitiva gerada em `C:\Users\sutil\OneDrive\Documentos\Ressonancia-Play-Keys\ressonancia-upload.jks` + `CREDENCIAIS-UPLOAD-PLAY.txt` (com backup recomendado também no seu gerenciador de senhas).
2. *(Concluído)* `android/local.properties` configurado e `.aab` / `.apk` (`versionCode = 49`, `SDK 36`) **assinados e verificados** (`jar verified.` e `apksigner`).
3. *(Concluído na Play Console — App ID `4972098522465445094`)* App **Ressonância** (`br.com.ressonancia.game`) criado, faixa **Teste fechado - Alpha** configurada com **Brasil** e rascunho #2 carregado com `app-release.aab` `49 (0.7.0-beta.1)` (`SDK de destino: 36`, ReTrace embutido, `31.1 MB` instalação estimada) + notas `<pt-BR>`. Painel em **`8 de 11` tarefas concluídas** (**Anúncios**, **Detalhes do login**, **Classificação de conteúdo IARC** `ClassInd 10 anos / ESRB 10+ / PEGI 7`, **Público-alvo** `13–15, 16–17, 18+`, **Apps governamentais**, **Recursos financeiros**, **Saúde**, **Categoria RPG + e-mail `sutil.romulo@gmail.com`**), além de **ID de publicidade** concluída; **Segurança dos dados** (`Não`) e **Página "Detalhes do app" padrão** (Etapa 1 com textos, `icon-512x512.png`, `feature-graphic-1024x500.png` e 4 capturas) salvas como rascunho.
4. *(Pendente de conexão USB/pareamento pelo autor)* Conferir `app-release.apk` no **Galaxy S25 Ultra (`SM-S938B`)** — nesta sessão o cabo/porta não expôs interface de dados/ADB USB (`VID_04E8` ausente) e o ADB Wi-Fi (`192.168.15.2:36577`) recusou conexão TLS sem novo pareamento.
5. *(Ação final do autor na aba aberta da Play Console)*
   - Hospedar [`../play-store-0.7.0/PRIVACIDADE.html`](../play-store-0.7.0/PRIVACIDADE.html) em uma URL `https://` pública (ex.: GitHub Pages), salvar o link em **Política de Privacidade** e clicar em **Salvar** na aba **Segurança dos dados** (já respondida e salva em rascunho).
   - Na Etapa 2 (**Avaliação**) da **Página "Detalhes do app" padrão**, selecionar sua opção na **Declaração de recursos de IA** e clicar em **Salvar**.
   - Em **Teste fechado - Alpha → Testadores**, selecionar sua lista (ex.: `"Teste fechado MVP"` com `9` usuários já existente na conta ou uma nova lista) e enviar a versão para revisão.

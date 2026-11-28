# Relatório E1 — Arte por nível (Bronze, Prata e Ouro) e `0.7.0-beta.3` (`versionCode 51`)

Data: `26/11/2026` · Pacote: `br.com.ressonancia.game` (`versionCode 51`, `versionName 0.7.0-beta.3`)  
Contrato: [alpha-e1-arte-por-nivel-beta3.md](../../docs/prompts-0.7.0/alpha-e1-arte-por-nivel-beta3.md)  
Mapa de artes: [MAPA.md](../arte-flow-0.7.0/MAPA.md) · [MAPA-niveis.png](../arte-flow-0.7.0/MAPA-niveis.png) · [manifesto-e1.json](../arte-flow-0.7.0/manifesto-e1.json)  
Evidências: [`entregas/evidencias-0.7.0/etapa-e1/`](etapa-e1/)

> **Envio à Play Store:** conforme o contrato, esta `0.7.0-beta.3` (`versionCode 51`) **não foi enviada** à Google Play Console (etapa própria após a D5b). O `.aab` congelado da D5 (`.tooling/d5-envio-50/`) não foi tocado.

---

## 1. O que mudou (apresentação e testes, sem alterar regras ou catálogo)

- **Artes por nível (`drawable-nodpi/`):** adicionados **28 arquivos** `art_<id>_{bronze,prata,ouro}.jpg` (`840×1080`, JPEG sem metadados, `151.753` a `234.478` bytes; total `5.287.820` bytes = `5,04 MiB`) cobrindo **14 cartas** (4 do kit base de Rhen e Ilsa + 10 técnicas), com 3 regerações no Google Flow (Transmutação Prata `df7e9bb9`, Transmutação Ouro `bdc2aef3`, Cruz do Amanhecer Ouro `923c8229`). Os `38` arquivos `art_<id>.jpg` anteriores permaneceram idênticos byte a byte.
  - Ficaram com arte única: **Guarda Larga** (`eeb930e7`, único original aprovado na D3), **Lança de Cristal** (candidata `art_lanca_cristal_bronze.jpg` mantida fora do jogo em `originais/niveis-e1/candidatas/` por direção invertida de golpe/trança), **Onda do Sol Nascente** (2 antigas seguem recusadas pela regra da espada) e demais cartas J.2 / Pontes / Voltéria.
- **Código de apresentação:** `CardTierArt.kt` e `WorldVisualAssets.cardArtRes(abilityId, rank)` (com recuo para a arte base quando não há variante do nível), integrados em `GameDesignSystem.kt`, `BattlefieldStage.kt`, `CombatPresentation.kt`, `CollectionScreen.kt` (prévia dos 3 níveis no detalhe da carta), `DeckSelectionScreen.kt` e `PostFightLoanScreen.kt`. Troca na promoção acompanha a transição existente e ocorre de forma direta com movimento reduzido / animações do sistema em `0`.
- **Versão e notas:** `android/app/build.gradle.kts` atualizado para `versionCode = 51`, `versionName = "0.7.0-beta.3"`; notas `pt-BR` adicionadas na [`FICHA-PLAY-STORE.md`](../play-store-0.7.0/FICHA-PLAY-STORE.md).
- **Mapa Floorplan:** atualizado via `scripts/floorplan.ps1` (`descriptions/app.json`, `descriptions/testes.app.json`, `descriptions/testes.aparelho.json`, `recent-work.json`): `410/410` arquivos descritos, `28/28` módulos, `0` órfãos.

---

## 2. Compilado e assinado (`versionCode 51`)

Conferido em [A-hashes.txt](etapa-e1/A-hashes.txt), [A-jarsigner.txt](etapa-e1/A-jarsigner.txt), [A-apksigner.txt](etapa-e1/A-apksigner.txt), [A-aapt2-badging.txt](etapa-e1/A-aapt2-badging.txt) e [A-aapt2-permissions.txt](etapa-e1/A-aapt2-permissions.txt):

| Artefato | Tamanho | SHA-256 | Verificação |
|---|---|---|---|
| `.tooling/e1-envio-51/app-release-51.aab` | `42.482.885` bytes (`+5.302.858` bytes vs `.aab` 50 congelado; limite `8.000.000`) | `860D767081FDDDE44A429F97DE973A9B2BA94B72175B6A3970DFBC67FEF5F761` | `jarsigner -verify`: `jar verified.` |
| `.tooling/e1-envio-51/mapping-51.txt` | `48.259.573` bytes | `5E780361F627A89E5B1AD5B8AA856F6947FF3903F86B9FF267D761A33513441D` | idêntico ao `proguard.map` embutido no `.aab` |
| `.tooling/e1-tmp/release-51-universal.apk` (`bundletool 1.17.2`) | `39.712.280` bytes | `494913EA3B0EE4DCD18A7DC0EAF60C5C0C7DB86B559DE1821C938E83B0E1D45E` | `apksigner`: `Verifies` (v2/v3, cert `dcb654a9...`); `aapt2`: `br.com.ressonancia.game`, `versionCode='51'`, `0.7.0-beta.3`, `minSdkVersion='26'`, `targetSdkVersion='36'`, sem `INTERNET` |
| `.tooling/e1-tmp/app-debug-51.apk` | `53.550.604` bytes | `3FBEFA8CA45EDDA83A4C8243C8295A3EACE2B1A3ED97472212481D406E4C5CB8` | pacote `br.com.ressonancia.game.debug` |
| `.tooling/e1-tmp/app-debug-androidTest-51.apk` | `1.322.396` bytes | `A2EA8D945320AC07C80CD183C97E28EFE2C2423769FC34C89AF7A167149A5B7C` | APK instrumentado |

---

## 3. Testado na JVM (`--rerun-tasks`)

Registrado em [B-build.log](etapa-e1/B-build.log) e [B-resumo.txt](etapa-e1/B-resumo.txt) (`145 actionable tasks: 145 executed`):

- **`:core:test`**: `697` testes (`7` ignorados opt-in, `108` suítes), `0` falhas.
- **`:server:test`**: `51` testes (`8` suítes), `0` falhas.
- **`:app:testDebugUnitTest`**: `376` testes (`54` suítes, incluindo `CardArtAssetsTest` e `CardTierArtPromotionTest`), `0` falhas.
- **Lint**: `lintDebug` `0` erros (`28` avisos) · `lintRelease` `0` erros (`21` avisos).
- **Goldens**: `18/18` arquivos idênticos antes e depois (`B-goldens-antes.txt` == `B-goldens-depois.txt`, zero diferenças).

---

## 4. Instalado e jogado no emulador `ressonancia_api36` (Android 16 / API 36)

| Verificação | Escopo e resultado | Evidência |
|---|---|---|
| Instrumentados (`app-debug-51.apk`) | **35/35 aprovados (`0` falhas)** em 6 classes: `CardTierArtUiTest` (4), `WorldVisualThemeTest` (3), `LargeFontWordSafeLabelsTest` (12), `ScrollCaptureGuardTest` (2), `TechniqueCutInTest` (2), `CollectionAndDeckScreensTest` (12). | [I-instrumentados/_resumo.txt](etapa-e1/I-instrumentados/_resumo.txt) · [versao-debug-instalada.txt](etapa-e1/I-instrumentados/versao-debug-instalada.txt) |
| Atualização real `50 → 51` (`release`) | Instalação de `release-50-universal.apk` (`9F2C64D5...`, `34.417.491` bytes) seguido de `adb install -r release-51-universal.apk` (`494913EA...`, `39.712.280` bytes). Todos os arquivos de save/coleção/crônica/export em `ressonancia_data/` ficaram **idênticos byte a byte** antes e depois de abrir a 51 (`U-04` vs `U-09`). | [U-atualizacao/](etapa-e1/U-atualizacao/) |
| Promoção no combate (`release`) | Combate mostrando antes (`Bronze`), fusão/promoção para `Prata` e vídeo 30 fps (`P-05`, `P-12`); troca direta da ilustração no nível alcançado (`Golpe de Forja`). (`P-12-gfxinfo.txt` com `9` quadros no emulador headless sem representar aparelho real.) | [P-promocao/](etapa-e1/P-promocao/) |
| Fonte `1.5` e animações `0` (`release`) | Detalhe da carta com prévia dos 3 níveis em `font_scale 1.0` (`F-01`) e `1.5` (`F-02`: miniaturas e *Efeito por rank* cabem sem corte, com as legendas *Bronze/Prata/Ouro* abaixo das miniaturas ficando abaixo da dobra antes da rolagem acima do botão `Fechar`). Em dupla local com `font_scale 1.5` e escalas de animação em `0`, vídeo 30 fps (`F-05`, `6.011.627` bytes) capturou fusão direta de `Agulha de Cristal` (`Bronze + Prata → Ouro`), seguido de `Turno 4 · Concluído` (`F-04`) e restauração das escalas para `1.0` (`F-06-restaurado.txt`). | [F-acessibilidade/](etapa-e1/F-acessibilidade/) |
| Monkey (`seed 5101`, `release`) | App aberto estritamente via `LAUNCHER`, `Events injected: 10000`, `MonkeyOutput` com `FATAL=0`, `ANR=0`, `CRASH=0`; `Logcat` com `FATAL=0`, `ANR=0`, `AndroidRuntime(E)=0`; `M-pos-estado.txt` com `1` instância `MainActivity` `RESUMED` (`Hist #0`). | [M-monkey/M-resumo.txt](etapa-e1/M-monkey/M-resumo.txt) · [M-monkey-5101.txt](etapa-e1/M-monkey/M-monkey-5101.txt) |

---

## 5. Não executado e pendências abertas

- **Aparelho físico (`Galaxy S25 Ultra SM-S938B`, build debug `51`):** **não executado** — durante a execução da E1, `adb devices -l` e `adb mdns services` listaram apenas `emulator-5554`. Os checks de aparelho físico com `app-debug-51.apk` continuam pendentes para quando o celular estiver pareado no ADB Wi-Fi (sem sobrescrever o `br.com.ressonancia.game` v50 instalado pela Play Store).
- **Aprovação visual pelo autor de [`MAPA-niveis.png`](../arte-flow-0.7.0/MAPA-niveis.png):** a seleção e os 3 retrabalhos foram integrados sob delegação registrada em `MAPA.md`, ficando pendente a conferência visual final do autor sobre as dúvidas listadas no `MAPA.md` (P28).
- **Publicação na Google Play:** `versionCode 51` **não** foi enviado nesta entrega (etapa própria após a D5b).

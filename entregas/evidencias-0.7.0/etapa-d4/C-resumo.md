# D4-C · Testes instrumentados no emulador API 36 (25/11/2026)

Verificação empírica feita pelo trabalhador D4-C. Nada foi compilado: foram usados os APKs congelados de `.tooling\d4-frozen\`. Nada em `android/*/src` foi alterado.

## Imagem e AVD

- Imagem instalada pelo `sdkmanager` do `.tooling`: `system-images;android-36;google_apis;x86_64`, **revisão 7** (`x86_64-36_r07.zip`, 1,8 GB, 4,3 GB descompactada). A API 35 não foi usada como reserva, porque não foi preciso.
  - Observação: o `sdkmanager.bat` desta versão (cmdline-tools 23, que já avisa que foi substituído pelo `android sdk`) corta o argumento nos `;`. Foi preciso usar a forma com barras, `system-images/android-36/google_apis/x86_64`. O `avdmanager` só aceitou a forma com `;` quando chamado via `cmd /c` com o argumento entre aspas.
- AVD criado: `ressonancia_api36` (`.tooling\avd\ressonancia_api36.avd`), device `pixel_6`.
- `config.ini` relevante (o que foi ajustado depois do `avdmanager` está marcado com *):

```
hw.device.name=pixel_6
image.sysdir.1=system-images\android-36\google_apis\x86_64\
hw.ramSize=4096            *
vm.heapSize=512M           *
disk.dataPartition.size=10G
hw.lcd.width=1080
hw.lcd.height=2400
hw.lcd.density=420         -> 411 x 914 dp
hw.cpu.ncore=4
hw.gpu.enabled=yes         *
hw.gpu.mode=host           *
hw.audioInput=no           *
showDeviceFrame=no         *
PlayStore.enabled=no
```

- Aparelho visto pelo adb: `ro.build.version.sdk=36`, Android 16, fingerprint `google/sdk_gphone64_x86_64/emu64xa:16/BE2A.250530.026.F3/13894323:userdebug/dev-keys`, `MemTotal 4013808 kB`, `/data` com 10 G (8,8 G livres), `wm size 1080x2400`, `wm density 420`.

## Inicialização

Emulator `36.2.12.0` (build `14214601`) de `.tooling\emulator36`, sem janela, com as variáveis `ANDROID_HOME`/`ANDROID_SDK_ROOT`=`.tooling\android-sdk`, `ANDROID_AVD_HOME`=`.tooling\avd`, `ANDROID_USER_HOME`=`.tooling\android-user`:

```
.tooling\emulator36\emulator\emulator.exe -avd ressonancia_api36 -sysdir <raiz>\.tooling\android-sdk\system-images\android-36\google_apis\x86_64 -gpu host -feature -Vulkan -no-audio -no-boot-anim -no-snapshot-save -no-window
```

- Serial: `emulator-5554`. Inicialização a frio (sem snapshot): o próprio emulador mediu `Boot completed in 111419 ms`. O laço de `getprop sys.boot_completed` viu `1` com **1 min 54 s** (114 s) desde o lançamento. O WHPX não travou: deu certo na 1ª tentativa.
- Logs: `C-emulator-stdout.log` e `C-emulator-stderr.log` nesta pasta.
- APKs instalados com `adb install -r -t`: `app-debug.apk` e `app-debug-androidTest.apk`. Resultado: `versionName=0.7.0-beta.2`, `versionCode=50`, `minSdk=26`, `targetSdk=36`. Instrumentação: `br.com.ressonancia.game.debug.test/androidx.test.runner.AndroidJUnitRunner (target=br.com.ressonancia.game.debug)`.
- **Reinícios do emulador: 0.** O `boot_id` ficou igual do começo ao fim (`a35402f3-…`), e o `versionName` foi conferido como `0.7.0-beta.2` antes de cada classe.

## Execução

Rodei uma chamada `am instrument -w -r -e class <classe>` por classe, com o script `C-instrumentados\_run-instr.ps1`. A saída de cada classe está em `C-instrumentados\<Classe>.txt`. As repetições estão em `<Classe>.tentativa2.txt`. A tabela consolidada está em `_summary.csv`, e a linha do tempo em `_runner.log`. As classes que falharam foram repetidas uma vez e falharam igual nas duas vezes.

| Classe | Testes | Falhas | Ignorados | Tempo (s) |
|---|---:|---:|---:|---:|
| AdventureSceneDisclosureTest | 1 | 0 | 0 | 8 |
| ApprovedCombatLayoutTest | 1 | 0 | 0 | 11 |
| BattleCoopPlaybackTest | 2 | 0 | 0 | 7 |
| BattlefieldInteractionTest | 6 | 0 | 0 | 20 |
| BattlePlaybackFlowTest | 2 | 0 | 0 | 16 |
| BossStagingVisualTest | 18 | 0 | 0 | 46 |
| BotPromotionAndroidContinuityTest | 4 | 0 | 0 | 3 |
| BotRemainingAndroidContinuityTest | 3 | 0 | 0 | 3 |
| BotWindowAndroidContinuityTest | 3 | 0 | 0 | 3 |
| CardSourceDetailTest | 3 | 0 | 0 | 13 |
| CollectionAndDeckScreensTest | 12 | 0 | 0 | 33 |
| CombatTouchInteractionTest | 1 | 0 | 0 | 7 |
| DamageAccountingPresentationTest | 1 | 0 | 0 | 8 |
| DirectTargetInteractionTest | 4 | 0 | 0 | 26 |
| EnemyImmersionSaveCrafter (opt-in) | 1 | 0 | 1 | 1 |
| EnemyImmersionVisualTest | 14 | 0 | 0 | 46 |
| EnemySceneInteractionTest | 3 | 0 | 0 | 17 |
| FinishLayoutTest | 2 | 0 | 0 | 14 |
| FirstMatchTipsInteractionTest | 3 | 0 | 0 | 42 |
| FullBleedCardsTest | 2 | 0 | 0 | 13 |
| GameplayClarityTest | 3 | 0 | 0 | 32 |
| ImpactoInteractionTest | 2 | 0 | 0 | 18 |
| JourneyEvidenceSaveCrafter (opt-in) | 1 | 0 | 1 | 1 |
| JourneySceneTest | 2 | 0 | 0 | 14 |
| NaturalAdventureTelemetryTest | 4 | 0 | 0 | 11 |
| PaintedMaterialsTest | 2 | 0 | 0 | 17 |
| **PlaytestRulesetTest** | 7 | **1** | 0 | 41 / 46 |
| PolishV2LayoutTest | 7 | 0 | 0 | 46 |
| PortraitAndAlignmentTest | 2 | 0 | 0 | 14 |
| **PreCombatScreensFitTest** | 9 | **1** | 0 | 37 / 31 |
| ProvaScreensTest | 4 | 0 | 0 | 25 |
| **RemoteRoomInteractionTest** | 10 | **10** | 0 | 85 / 84 |
| TechniqueCutInTest | 2 | 0 | 0 | 9 |
| UsabilityAccessibilityTest | 13 | 0 | 0 | 116 |
| VictoryAndResourcesTest | 4 | 0 | 0 | 46 |
| VolteriaArenaAndCodexTest | 7 | 0 | 0 | 46 |
| VolteriaLoanAndMarkTest | 2 | 0 | 0 | 16 |
| WorldVisualThemeTest | 3 | 0 | 0 | 50 |
| **Total (38 classes)** | **170** | **12** | **2** | ~1.120 s (≈19 min, com as repetições) |

Os dois crafters opt-in aparecem como `assumption failure` (código `-4`), que é como o runner registra "ignorado".

**Comparação com a base 168 / 0 / 2.** O número de testes bate: são 168 testes reais mais os 2 crafters, sem testes novos da D1/D3. Desses 168, **156 passaram e 12 falharam**. Houve 0 erros de processo e 0 crashes.

## Falhas: reais, repetidas e determinísticas

1. **`PlaytestRulesetTest.theOptionExistsInMoreIsOffByDefaultAndIsAnAccessibleSwitch`** (`PlaytestRulesetTest.kt:65`)
   `AssertionError: Failed to assert ... Text contains 'Regras de teste (T.3 candidato)'`. O nó `setting-toggle:playtest-rules` mostra `Text = '[Regras de teste (T.3)]'`.
   Causa: `PlaytestRules.TOGGLE_LABEL` passou a ser `"Regras de teste (T.3)"` (`app/src/main/.../ui/PlaytestRules.kt`, alterado em 24/11 23:37), mas o teste instrumentado ainda espera o texto antigo. O teste está desatualizado em relação ao texto; não depende do aparelho.

2. **`PreCombatScreensFitTest.moreFitsWithoutScrolling`** (`PreCombatScreensFitTest.kt:51`, chamado da linha 102)
   `AssertionError: more-scroll must not need scrolling at 100% font expected:<0.0> but was:<9.0>` a 420 dpi. O teste usa uma caixa fixa de 360×640 dp. Para separar o efeito da densidade, rodei de novo com `wm density 320` (a densidade da base API 35) e deu `but was:<32.0>`, ou seja, ~16 dp de excesso (arquivo `PreCombatScreensFitTest.diagnostico-density320.txt`). Depois voltei com `wm density reset`.
   Causa: o conteúdo de `MoreScreen` (em `HomeAndAdventureScreens.kt`, alterado em 24/11 23:37, com os toggles J.4 e o texto de teste) já não cabe em 360×640 dp sem rolagem. É uma regressão de layout em qualquer densidade, não um efeito do emulador.

3. **`RemoteRoomInteractionTest` (10/10)**
   Em 9 testes a falha é `java.io.IOException: Cleartext HTTP traffic to 10.0.2.2 not permitted`, em `RemoteHttpClient.request(RemoteHttpClient.kt:33)` ← `RemoteHttpClient.create(:12)` ← `RemoteRoomInteractionTest.pair(:38)`. O 10º (`realArenaPlansCardByTouchAndPlaysConfirmedDamageAcrossTwoClients`) dá `ComposeTimeoutException ... 25000 ms` em `settled(:27)`, coerente com o mesmo bloqueio dentro do `RemoteViewModel`.
   Causa: o APK congelado declara `android:usesCleartextTraffic="false"` (conferido com `aapt2 dump xmltree`; vem de `app/src/main/AndroidManifest.xml`, alterado em 24/11 22:12), e o manifesto `src/debug` só acrescenta `INTERNET`, sem liberar HTTP em claro. Como a instrumentação roda no processo do app, nenhuma chamada a `http://10.0.2.2:18080` sai do aparelho.
   Além disso, não havia nenhum `RemoteServerKt` escutando em `:18080` no host durante a execução (`netstat` vazio). Na base, ele rodava em `127.0.0.1:18080`, e subi-lo exigiria Gradle, que estava fora do escopo. Mesmo com o servidor ligado, porém, o bloqueio de HTTP em claro faria os testes falharem do mesmo jeito. A falha é real no APK debug congelado.

Não houve falha intermitente: as três classes falharam da mesma forma nas duas tentativas. A repetição não esperou a bateria Gradle terminar, mas as três causas são determinísticas (texto, layout e manifesto).

## Estado final

- O emulador `ressonancia_api36` continua ligado em `emulator-5554`, com `versionName 0.7.0-beta.2` / `versionCode 50`, densidade e tamanho originais restaurados (420 dpi, 1080×2400) e o pacote de teste `br.com.ressonancia.game.debug.test` ainda instalado.
- Isto é teste instrumentado em emulador. Não é jogo em aparelho físico nem playtest humano.

# Ressonância 0.7.0-beta.22 — Validação em aparelho e pacote Alpha

07/12/2026 · `versionCode 70` · `br.com.ressonancia.game`

A build reúne os Feedbacks `01–03` (legibilidade tipográfica no combate, transição pós-turno sem flash e travessia suave do mapa, e tela dedicada de Bênçãos com medalhões, título e diamante pintados), a arte definitiva de `Ponte de Geada`, os 5 ícones de papel pintados (`ic_role_*_painted.webp`), os refinamentos de UI da Jornada 05 do Figma (`UiGlyphs.kt`, remoção do botão `"Entendi"` duplicado em Sobre/Privacidade, telas responsivas com `BoxWithConstraints` e `GameDisplayFont`, descrições diretas nas escolhas de ato, polimento da Prova dos Selos e lobby Dupla Online com `GameFilterChip`) e duas correções descobertas durante a validação no aparelho (persistência de `playbackStepIndex` ao encerrar o replay remoto em `RemoteViewModel.finishPlayback()` e folga de linha em `battle-caption-surface` para evitar corte da segunda linha da legenda do replay).

## Artefatos (`versionCode 70`)

Os artefatos assinados e o mapeamento R8 estão arquivados fora do Git em `.tooling/play-alpha-70/`:

| Arquivo | Bytes | SHA-256 |
|---|---:|---|
| [AAB release](../../.tooling/play-alpha-70/ressonancia-0.7.0-beta.22-release.aab) | 52.425.065 | `4314B8A6DBA99A623555EE9F95874081BEFC742BDE0A52F985C1C480A1F8014E` |
| [APK release](../../.tooling/play-alpha-70/ressonancia-0.7.0-beta.22-release.apk) | 49.269.701 | `568AE695C030D51BF5D7B910305E552336DC0BE71B35BE29E9380615485880D1` |
| [APK debug](../../.tooling/play-alpha-70/ressonancia-0.7.0-beta.22-debug.apk) | 61.052.962 | `D282F94FC09AFFE73BA844546180D016E8BF4CB783F87FDCF802B0825AA3A5DE` |
| [Mapeamento R8 (`mapping.txt`)](../../.tooling/play-alpha-70/mapping.txt) | 56.462.621 | `73770D81B995BCA03A1E57E2340183FFF122779A11D5E6D98BAD6F5A4720E9CD` |

- `jarsigner -verify -verbose -certs` no `.aab`: `jar verified.`, assinado por `CN=Ressonancia Studio, O=Ressonancia, L=Sao Paulo, ST=SP, C=BR`.
- `apksigner verify` no `.apk` release: `Verifies` (esquema v2), certificado SHA-256 `dcb654a9e9485ced90202ff56ba1e0b6a405b2b0112bc00eb8766b40c0736bcf`.
- `apksigner verify` no `.apk` debug: `Verifies` (esquema v2), certificado `CN=Android Debug`.
- `bundletool validate` (`1.17.2`): saída `0`. `bundletool dump manifest` e `aapt2 dump badging` / `dump permissions` confirmam `package="br.com.ressonancia.game"`, `versionCode="70"`, `versionName="0.7.0-beta.22"`, `minSdkVersion="26"`, `targetSdkVersion="36"` e ausência total de `android.permission.INTERNET` no release.
- `zipalign -c -P 16 -v 4` no `.apk` release: `ZIPALIGN_EXIT=0` (`Verification succesful`, alinhamento de 16 KiB nas quatro ABIs de `libandroidx.graphics.path.so`).
- `BUNDLE-METADATA/com.android.tools.build.obfuscation/proguard.map` embutido no `.aab` (`56.462.621` bytes). [Log completo da validação](../../.tooling/play-alpha-70/validacao-artefatos.txt)

## Verificação automatizada (JVM e Lint)

| Módulo ou variante | Resultado |
|---|---|
| Motor JVM (`:core:test`) | `697` aprovados (`704` totais, `7` opt-in ignorados, `0` falhas em `109` suítes; aprovado antes desta rodada e `git diff android/core` vazio). |
| Servidor JVM (`:server:test`) | `51/51` aprovados em `8` suítes (`git diff android/server` vazio). |
| App debug JVM (`:app:testDebugUnitTest --rerun-tasks`) | **435/435** aprovados em **67** suítes (`0` falhas, `0` ignorados, incluindo `VfxStyleGuardrailTest` `4/4` e `FigmaJornada05RefinementsTest` `5/5`). [Log](../../.tooling/play-alpha-70/gradle-debug-recheck2.log) |
| App release JVM (`ReleaseSerializationSmokeTest`) | **1/1** aprovado (`0` falhas). |
| Android Lint | `lintDebug` **0** erros (`27` avisos); `lintRelease` **0** erros (`20` avisos). |

## Validação no Galaxy S25 Ultra (`SM-S938B`)

- **Migração in-place (`debug 69 → 70`) e retomada:** antes da instalação, os 5 arquivos em `files/ressonancia_data/` tiveram SHA-256 gravados e backup criado; após `adb install -r`, os 5 arquivos mantiveram SHA-256 idênticos byte a byte. A abertura fria (`LaunchState: COLD`) concluiu em `705 ms` (`WaitTime: 706 ms`) e **Continuar aventura** retomou o combate ativo em *Ruínas da Sentinela · Ravinas* (Ato 4 de 5 · Nível 4) com `0` `FATAL EXCEPTION`, `0` `ANR` e `0` erros de aplicativo no `logcat`. Ao fim da sessão de testes, o save original e `font_scale = 1.0` foram restaurados com verificação de SHA-256. [Hashes da migração](../../.tooling/play-alpha-70/device-s25-migration.txt) · [Retomada e logcat](../../.tooling/play-alpha-70/device-s25-resume.txt)
- **Suítes instrumentadas (`font_scale = 1.0` e `1.5`):** **79/79** em `1.0` e **79/79** em `1.5` nas 8 suítes executadas isoladamente por classe com `:server` local (`127.0.0.1:18080`) via `adb reverse`:

| Suíte | `font_scale = 1.0` | `font_scale = 1.5` |
|---|---:|---:|
| `PreCombatScreensFitTest` | 12/12 | 12/12 |
| `PortraitAndAlignmentTest` | 2/2 | 2/2 |
| `PolishV2LayoutTest` | 7/7 | 7/7 |
| `JourneySceneTest` | 10/10 | 10/10 |
| `ProvaScreensTest` | 5/5 | 5/5 |
| `LargeFontWordSafeLabelsTest` | 21/21 | 21/21 |
| `BattleFeedbackCaptureTest` | 12/12 | 12/12 |
| `RemoteRoomInteractionTest` | 10/10 | 10/10 |
| **Total** | **79/79** | **79/79** |

Logs completos: [`s25-tests-1.0.log`](../../.tooling/play-alpha-70/s25-tests-1.0.log), [`s25-tests-1.0-retest2.log`](../../.tooling/play-alpha-70/s25-tests-1.0-retest2.log), [`s25-tests-1.0-retest.log`](../../.tooling/play-alpha-70/s25-tests-1.0-retest.log), [`s25-tests-1.5.log`](../../.tooling/play-alpha-70/s25-tests-1.5.log), [`s25-tests-1.5-retest.log`](../../.tooling/play-alpha-70/s25-tests-1.5-retest.log).

- **Inspeção visual das capturas (`1.0×` e `1.5×`):** inspecionadas capturas ao vivo (`live-01-home.png`, `live-02-resumed.png`, `live-03-mais.png`, `live-04-sobre-privacidade.png`, `live-05-setup-solvarra.png`) e capturas das suítes em `.tooling/play-alpha-70/s25-captures/` cobrindo Setup (`384-mode-setup-solo.png`, `384-mode-setup-duo.png`, `hero-selection.png`), Menu Mais, Sobre e Privacidade (`privacidade.png` em `1.5×`, sem `"Entendi"` duplicado), Cenas de Ato de Solvarra e Voltéria com descrições visíveis (`384-j01-scene.png`, `384-j02-consequence.png`, `solvarra-minimapa.png`, `volteria-minimapa.png`), Prova dos Selos/Antenas (`prova-solvarra-selos.png`, `prova-volteria-selos.png` em `1.0×` e `1.5×`), Bênçãos pintadas (`bencao-3-cartas.png`) e Combate/Replay com os 5 ícones pintados sem halo branco e legenda de 2 linhas inteira sem cortes (`384-combat-3-enemies-target.png`, `ilsa-cards-and-labels.png`, `01-rhen-gatilho.png`, `01-rhen-gatilho-reduzido.png`, `06-ponte.png`, `real-confirmed-playback.png`).

## Google Play Console — Notas prontas (`pt-BR`) para Teste fechado - Alpha

O envio à faixa **Teste fechado - Alpha** aguarda autorização explícita do autor para acesso à Play Console nesta sessão (ou upload manual de `.tooling/play-alpha-70/ressonancia-0.7.0-beta.22-release.aab`).

Texto sugerido em `pt-BR` para as notas de versão:

```text
Novidades da versão 0.7.0-beta.22 (build 70):
• Leitura no combate mais nítida: textos maiores e com mais contraste para Vida, intenções, dicas e ações.
• Fim de turno e mapa mais fluidos: transição contínua entre a reprodução do turno e o próximo planejamento, além de travessia de mapa mais suave.
• Tela de Bênçãos renovada: abertura celebratória com selo e medalhões pintados para escolher sua bênção com leitura rápida.
• Arte e acabamento: ilustração definitiva da Ponte de Geada, novos ícones pintados de função nas cartas e no combate, e melhorias visuais nas telas de jornada, provas, menu Mais e Sobre/Privacidade.
```

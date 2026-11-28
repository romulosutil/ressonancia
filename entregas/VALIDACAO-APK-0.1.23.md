# Validação — APK 0.1.23

23/10/2026. Integração autorizada do candidato público de Elo, com regras preservadas e testes de continuidade. [Implementação e comparação](../docs/bot-elo-antecipado-0.1.23.md).

## Artefato entregue

| Campo | Valor |
|---|---|
| APK | [ressonancia-0.1.23-debug.apk](ressonancia-0.1.23-debug.apk) |
| Pacote | `br.com.ressonancia.prototype` |
| Versão / code | `0.1.23` / `24` |
| Política | `bridge-6-elo-antecipado` |
| Regras / conteúdo / schema | `5.0-T.1` / `0.2.0` / `1` |
| Android mínimo / alvo | API 26 / API 35 |
| Tamanho | 61.087.156 bytes |
| SHA-256 | `33ed0b69bcae1ee6fa035d77f5d2c344111b8294a983679ae7ee3695da59d5e3` |
| Certificado SHA-256 | `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda` |

[Metadados](evidencias-0.1.23/verificacao/apk-metadata.txt) · [assinatura](evidencias-0.1.23/verificacao/signature.txt) · [certificado anterior](evidencias-0.1.23/verificacao/signature-previous.txt) · [checksum](ressonancia-0.1.23-debug.apk.sha256).

## Compilação e JVM

JDK 21.0.12.1+1, Gradle Wrapper 8.11.1, SDK/Build Tools 35 e caches locais, modo offline. Mesma chave debug, sem dependências novas.

```powershell
.\android\gradlew.bat -p android :core:test :core:remainingPromotionIntegrationProbe :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug --offline --no-daemon --console=plain
```

[Build aprovado](evidencias-0.1.23/verificacao/build-release.log): **94 testes JVM do motor e 92 do app**, efetivamente executados, zero falhas/erros/skips. [Contagens e classes](evidencias-0.1.23/verificacao/test-counts.json).

Novos testes: quatro do motor em [BotRemainingPromotionTest](evidencias-0.1.23/verificacao/jvm-core/TEST-br.com.ressonancia.core.BotRemainingPromotionTest.xml) e três do app em [BotRemainingContinuityTest](evidencias-0.1.23/verificacao/jvm-app/TEST-br.com.ressonancia.prototype.BotRemainingContinuityTest.xml). Incluem as duas novas decisões, segredo/determinismo, preservação dos donos, confirmação/gravação, falha e retry, reprodução, planos novos confirmados e preservação dos comandos da 0.1.22 na recuperação. Testes antigos de versões anteriores/ausente continuam aprovados.

Lint: **zero erros e 12 avisos**, mesmos IDs/quantidades da 0.1.22: DiscouragedApi 1, LockedOrientationActivity 1, MissingApplicationIcon 1, UnusedResources 6, VectorPath 3. [XML](evidencias-0.1.23/verificacao/lint.xml).

Modelo de combate, motor, catálogo e código do ViewModel têm hashes iguais [antes](evidencias-0.1.23/verificacao/rules-before.json) e [depois](evidencias-0.1.23/verificacao/rules-after.json). Custos, efeitos, números, ordem de resolução, compatibilidade e schema não foram alterados. O bot mantém a simulação de ações pelo motor compartilhado e não consulta o plano secreto de Rhen.

## Comparação integrada

**2.064 aventuras**: 1.032 com a política congelada da 0.1.22 e 1.032 com a produção nova. Todas vencidas; zero ações falhas, zero falhas próprias de Ilsa no contrafactual sem comandos de Rhen; conservação de IDs/donos conferida em cada turno. Comandos do bot novo iguais aos do candidato estudado, ignorando só metadado de versão; comandos de Rhen iguais à referência em cada estado.

| Amostra | Inválidas 0.1.22→0.1.23 | Válidas 0.1.22→0.1.23 |
|---|---:|---:|
| Exploração, 264 aventuras | 38→16 | 544→554 |
| Amostra original das 24, 256 aventuras | 24→8 | 534→548 |
| Reservada no estudo, 512 aventuras, repetida aqui | 68→40 | 1012→1014 |

Nos mesmos 7.984 estados e mesmos comandos de Rhen, zero perda de IDs promovidos ou de quantidade de válidas por turno. [CSV](evidencias-0.1.23/comparacao/integration.csv), [checagens](evidencias-0.1.23/verificacao/checks.json) e [método/resultados completos](../docs/bot-elo-antecipado-0.1.23.md). A amostra reservada foi nova no estudo anterior; esta é uma repetição para conferir integração, sem ajuste da heurística.

Limites medidos: quatro combates a menos com Ressonância na exploração; duas promoções a menos usadas no próprio turno na reservada do estudo. As oito falhas da amostra original continuam registradas como alvo ausente. Não se promete zero falhas para qualquer comando humano.

## Android instalado e retomada

Emulador `emulator-5554`, Android 15 / API 35 x86_64, 828×1472 com densidade 320 (414 dp), fonte 100%. [Dimensões](evidencias-0.1.23/verificacao/android-size.txt), [densidade](evidencias-0.1.23/verificacao/android-density.txt), [fonte](evidencias-0.1.23/verificacao/android-font-scale.txt).

```powershell
adb -s emulator-5554 install -r entregas/ressonancia-0.1.23-debug.apk
adb -s emulator-5554 install -r android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5554 shell am instrument -w -r -e class br.com.ressonancia.prototype.ui.BotRemainingAndroidContinuityTest,br.com.ressonancia.prototype.ui.BotPromotionAndroidContinuityTest,br.com.ressonancia.prototype.ui.NaturalAdventureTelemetryTest,br.com.ressonancia.prototype.ui.ImpactoInteractionTest br.com.ressonancia.prototype.test/androidx.test.runner.AndroidJUnitRunner
```

**13/13 testes aprovados no APK entregue**, [log](evidencias-0.1.23/verificacao/android-flows.log): três novos casos de continuidade, quatro casos anteriores, quatro aventuras naturais automáticas e duas interações Compose do Impacto. As fixtures usam arquivos temporários, sem substituir o save real.

Os casos novos verificam recebimento sem sinal, Elo antes de U e preservação do plano confirmado `bridge-5-elo-publico`. Rascunho/reprodução e pares de planos confirmados são recuperados por recriação de ViewModel/repositório; gravações que falham preservam os bytes anteriores e a tentativa seguinte confirma uma única vez. Não se matou o processo no meio dessas fixtures.

Quatro aventuras completas com entradas substitutas de bot, seed 20261019, com retomada a cada reprodução, confirmação repetida e dano efetivo sem duplicação:

| Herói representado por comandos de bot | Sinal | Rota / fogueira | Turnos encontro / Kael | Resultado |
|---|---|---|---|---|
| Ilsa | Ausente | Vila / Ponte | 1 / 6 | Duas vitórias |
| Ilsa | Presente | Vila / Ponte | 1 / 6 | Duas vitórias |
| Rhen | Ausente | Vila / descanso | 1 / 5 | Duas vitórias |
| Rhen | Presente | Vila / descanso | 1 / 5 | Duas vitórias |

Zero ações falhas/promoções inválidas nesses quatro fluxos; herói automático registrado com `bridge-6-elo-antecipado`. [Resumo dos relatórios](evidencias-0.1.23/verificacao/android-report-summary.json) e [relatório Rhen sem sinal](evidencias-0.1.23/bot-bridge-evidence/natural-rhen-no-signal.json). Não são partidas humanas. A matriz visual completa não foi repetida: UI/arte não mudaram.

## Atualização e conservação dos dados reais

Atualização instalada sobre 0.1.22 com a mesma assinatura, sem desinstalar: [app](evidencias-0.1.23/verificacao/install-app.txt), [testes](evidencias-0.1.23/verificacao/install-tests.txt), [versão instalada](evidencias-0.1.23/verificacao/installed-version.txt). [Hash do APK instalado](evidencias-0.1.23/verificacao/installed-apk-sha256.txt) igual ao entregue.

Save e relatório reais têm hashes idênticos [antes](evidencias-0.1.23/verificacao/save-before-update.txt), [após atualizar](evidencias-0.1.23/verificacao/save-after-update.txt), [após os testes](evidencias-0.1.23/verificacao/save-after-tests.txt) e [após abrir](evidencias-0.1.23/verificacao/save-after-launch.txt). O processo real foi encerrado com `am force-stop` e aberto com `am start -W`; [abertura COLD com Status ok](evidencias-0.1.23/verificacao/cold-start.txt). A conservação de bytes não demonstra uma aventura humana antiga inteira concluída.

Saves T.1 continuam compatíveis; novos planejamentos usam a política nova. Planos confirmados e resultados salvos não são reescritos; sem versão usa-se `legacy-unknown` na recuperação. Não é obrigatório iniciar nova aventura. B.3 e anteriores continuam preservados e incompatíveis como antes; perfil/preferências permanecem independentes.

## Não verificado

**Investigação posterior, fora do APK:** o [estudo das oito promoções restantes](../docs/estudo-oito-promocoes-0.1.23.md) encontrou um candidato público com inválidas 8→4 e válidas 548→614 na amostra original; em seeds novas, 44→38 e 2144→2352. Preservou os IDs originalmente promovidos nos 16.002 turnos reproduzidos e passou em 99 testes JVM do motor. Bot/modelo/motor/catálogo/APK têm hashes inalterados. A investigação não repetiu build do app, instalação, retomada ou testes Android; os números da entrega acima continuam sendo os da 0.1.23 original.

Telefone físico, partida humana completa, compreensão/diversão, audição, FPS/energia, rede e matriz visual completa. Sem loja, cobrança, anúncios, IA online ou publicação. Dupla permanece no mesmo aparelho.

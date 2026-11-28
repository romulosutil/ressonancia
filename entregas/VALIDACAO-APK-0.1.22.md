# Validação — APK 0.1.22

23/10/2026 · regras `5.0-T.1` · conteúdo `0.2.0` · bot `bridge-5-elo-publico` · schema 1.

## Entrega

Integra o candidato de Elo com sinal público de Ponte e exceção da primeira janela de Supremo pronto. Sem alvo, conserva Elo e busca outra ação legal nas prioridades existentes. Novos planos guardam a versão da política; planos antigos confirmados são executados sem replanejamento. [Implementação, resultados e limites](../docs/bot-elo-publico-0.1.22.md).

| Item | Valor conferido |
|---|---|
| APK | `ressonancia-0.1.22-debug.apk` |
| Pacote | `br.com.ressonancia.prototype` |
| versionName / versionCode | `0.1.22` / `23` |
| Android mínimo / alvo | API 26 (Android 8.0) / API 35 |
| Tamanho | 61.087.152 bytes |
| SHA-256 | `0ea4302de3209ed3f4c04154ac28bbddb91fba6a7c8a14700e32dfcde7484ab3` |
| Certificado SHA-256 | `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda` |

[Metadados](evidencias-0.1.22/verificacao/apk-metadata.txt) · [assinatura](evidencias-0.1.22/verificacao/signature.txt) · [certificado anterior](evidencias-0.1.22/verificacao/signature-previous.txt) · [checksum](ressonancia-0.1.22-debug.apk.sha256).

## Build e JVM

Ambiente reutilizado: JDK 21.0.12.1+1, Gradle Wrapper 8.11.1, SDK/Build Tools 35, dependências locais em modo offline. Chave debug original mantida, sem instalar dependências novas.

```powershell
.\android\gradlew.bat -p android :core:test :app:testDebugUnitTest :app:assembleDebug --offline --no-daemon --console=plain
.\android\gradlew.bat -p android :core:test :core:botPromotionIntegrationProbe :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug --offline --no-daemon --console=plain
```

[Rodada inicial aprovada](evidencias-0.1.22/verificacao/build-initial.log) e [build entregue aprovado](evidencias-0.1.22/verificacao/build-release.log). **86 testes JVM do motor e 89 do app, sem falhas/erros/skips**. Os 89 do app foram efetivamente executados na primeira rodada e reaproveitados pelo Gradle na final; os fontes de produção e de testes JVM do app permaneceram iguais. Os testes instrumentados foram acrescentados antes da rodada final. O motor foi executado na rodada final após refinar o teste de nomes secretos e acrescentar o probe. [Contagens](evidencias-0.1.22/verificacao/test-counts.json).

Seis testes novos de [seleção pública](evidencias-0.1.22/verificacao/jvm-core/TEST-br.com.ressonancia.core.BotPublicPromotionTest.xml) cobrem Prata/Ouro, fallback de dano, ausência de alternativa preservando/exilando zero Elo, outros tipos, Bronze, sinal ausente, Iniciativa, janela de U, janela posterior, metadados, determinismo, não mutação e invariância a comandos/nomes/monte/RNG secretos. As regressões anteriores de fusão, Ponte, dano, IDs/donos e confirmação única passaram.

Quatro testes novos de [continuidade do app](evidencias-0.1.22/verificacao/jvm-app/TEST-br.com.ressonancia.prototype.BotPromotionContinuityTest.xml) verificam rascunho, falha de commit, retry, reprodução salva, duplo confirmar, U e recuperação de planos antigos com política conhecida/ausente. Uma recuperação que falha ao salvar mantém os bytes originais; a tentativa seguinte executa e grava uma única vez. Planos antigos podem conservar uma promoção inválida: os testes conferem que ela não é substituída e que a telemetria não recebe a política nova indevidamente.

Lint: **zero erros e 12 avisos**, mesmos IDs/quantidades anteriores (DiscouragedApi 1, LockedOrientationActivity 1, MissingApplicationIcon 1, UnusedResources 6 e VectorPath 3). [XML](evidencias-0.1.22/verificacao/lint.xml).

Motor de resolução e catálogo têm hashes iguais [antes](evidencias-0.1.22/verificacao/rules-before.json) e [depois](evidencias-0.1.22/verificacao/rules-after.json). O campo opcional de política em `HeroTurnPlan` é metadado de planejamento e não altera efeitos, custos ou ordem de execução.

## Comparação da integração

520 aventuras por grupo (264 exploração + 256 da amostra reservada anterior), comparando 0.1.21 congelada, ensaio com passar e bot integrado. Rhen mantém os mesmos comandos. Conferência de IDs/donos a cada turno e execução contrafactual sem comandos de Rhen: zero falhas próprias previsíveis em todos os grupos.

| Medida | 0.1.21 | 0.1.22 |
|---|---:|---:|
| Vitórias na exploração | 264/264 | 264/264 |
| Inválidas / válidas | 110 / 542 | 38 / 544 |
| Vida perdida na exploração | 4612 | 4524 |
| Vitórias na amostra reservada repetida | 256/256 | 256/256 |
| Inválidas / válidas | 100 / 542 | 24 / 534 |
| Vida perdida na reservada | 4174 | 4140 |

Zero ações falhas, inclusive em trânsito. As 38/24 falhas de promoção restantes são somente alvo ausente, sem retarget ou supressão da telemetria. A perda de oito promoções válidas na reservada é um custo do candidato; nem o fallback nem os resultados de vitória provam equilíbrio ou diversão humana. [CSV completo](evidencias-0.1.22/comparacao/integration.csv), [motivos finais](evidencias-0.1.22/comparacao/reserved-v5-integrated-reasons.txt) e [método](../docs/bot-elo-publico-0.1.22.md).

## Android instalado

Emulador existente `emulator-5554`, Android 15 / API 35 x86_64; 828×1472, densidade 320 (414 dp), fonte 100%. [Dimensões](evidencias-0.1.22/verificacao/android-size.txt), [densidade](evidencias-0.1.22/verificacao/android-density.txt), [fonte](evidencias-0.1.22/verificacao/android-font-scale.txt).

```powershell
adb -s emulator-5554 install -r entregas/ressonancia-0.1.22-debug.apk
adb -s emulator-5554 install -r android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5554 shell am instrument -w -r -e class br.com.ressonancia.prototype.ui.BotPromotionAndroidContinuityTest,br.com.ressonancia.prototype.ui.NaturalAdventureTelemetryTest,br.com.ressonancia.prototype.ui.ImpactoInteractionTest br.com.ressonancia.prototype.test/androidx.test.runner.AndroidJUnitRunner
```

**10/10 testes aprovados no APK entregue**, [log](evidencias-0.1.22/verificacao/android-flows.log). Quatro casos de continuidade reproduzem as verificações de arquivo/recuperação acima no runtime Android, em cache temporário, incluindo comandos antigos confirmados e versão ausente. São recriações do ViewModel/repositório; não foi encerrado o processo no meio de cada fixture.

Quatro aventuras automáticas completas, seed 20261019, modo solo com ambos os heróis representados e sinal presente/ausente: retomada em cada reprodução, duplo confirmar, dano efetivo sem duplicação e política correta no herói automático. Duas interações Compose verificaram toque/alvo/onda do Impacto e lançamento dos treinos por rank.

| Humano representado por comandos de bot | Sinal | Rota / fogueira | Turnos encontro / Kael | Resultado | Inválidas |
|---|---|---|---|---|---:|
| Ilsa | Sem | Vila / Ponte | 1 / 6 | Duas vitórias | 0 |
| Ilsa | Com | Vila / Ponte | 1 / 6 | Duas vitórias | 0 |
| Rhen | Sem | Vila / descanso | 1 / 5 | Duas vitórias | 0 |
| Rhen | Com | Vila / descanso | 1 / 5 | Duas vitórias | 0 |

Zero ações falhas nesses quatro fluxos; todos os registros automáticos usam `bridge-5-elo-publico`. [Resumo](evidencias-0.1.22/verificacao/android-report-summary.json) · [relatório de Rhen com sinal](evidencias-0.1.22/bot-bridge-evidence/natural-rhen-bridge-signal.json). São entradas substitutas, não jogo humano. A matriz visual completa de 320/360/414 dp e fonte ampliada não foi repetida: esta revisão não altera a UI.

## Atualização e dados

[APK instalado](evidencias-0.1.22/verificacao/install-app.txt), [instrumentação instalada](evidencias-0.1.22/verificacao/install-tests.txt), sem desinstalar. [Hash do APK instalado](evidencias-0.1.22/verificacao/installed-apk-sha256.txt) igual ao entregue; [abertura fria real](evidencias-0.1.22/verificacao/cold-start.txt) com Status ok.

Hashes do save/relatório reais idênticos [antes da atualização](evidencias-0.1.22/verificacao/save-before-update.txt), [depois dos testes](evidencias-0.1.22/verificacao/save-after-tests.txt) e [depois da abertura](evidencias-0.1.22/verificacao/save-after-launch.txt). Os testes usam diretórios separados e não substituem o save real. Essa conservação de bytes não demonstra uma aventura T.1 antiga real concluída; a continuidade de T.1 foi exercitada em fixtures e repositórios temporários.

Saves T.1 continuam compatíveis; política nova nos próximos planejamentos. O plano já confirmado é preservado; resultados e relatório não são recalculados. Planos antigos sem metadado registram `legacy-unknown` se ainda precisarem de resolução na retomada. B.3 e anteriores mantêm o aviso/preservação existente. Perfil e preferências permanecem independentes; não exige desinstalar nem reiniciar uma aventura T.1.

## Limites

**Investigação posterior, fora do APK:** o [estudo das 24 promoções restantes](../docs/estudo-promocoes-restantes-0.1.22.md) avaliou um candidato em fontes de teste: inválidas 24→8, válidas 534→548; em seeds novas, 68→40 e 1012→1014. Auditoria de 7.984 turnos com comandos idênticos preservou todos os IDs originalmente promovidos. A suíte investigativa passou com 90 testes do motor. Bot de produção, modelo, motor, catálogo e APK têm hashes inalterados. Não foram repetidos instalação, testes do app/Android ou retomada nesta investigação; os números e escopos da entrega acima continuam sendo os da 0.1.22 original.

Não executados: telefone físico, partida humana completa, teste de compreensão/diversão, audição, FPS/energia ou rede. A política não garante ausência de promoção inválida diante de qualquer comando secreto. Sem mudanças de arte, loja, cobrança, anúncios, IA online ou publicação. Dupla continua no mesmo aparelho.

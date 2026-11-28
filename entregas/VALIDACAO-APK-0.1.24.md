# Validação — APK 0.1.24

23/10/2026. Integração autorizada de `SPARK_EARLY`, mantendo regras e plano secreto do parceiro. [Implementação, comparação e limites](../docs/bot-elo-janela-0.1.24.md).

## Artefato

| Campo | Valor |
|---|---|
| APK | [ressonancia-0.1.24-debug.apk](ressonancia-0.1.24-debug.apk) |
| Pacote | `br.com.ressonancia.prototype` |
| Versão / code | `0.1.24` / `25` |
| Bot | `bridge-7-elo-janela` |
| Regras / conteúdo / schema | `5.0-T.1` / `0.2.0` / `1` |
| Android mínimo / alvo | API 26 / API 35 |
| Tamanho | 61.087.152 bytes |
| SHA-256 | `abbdfab0d8331847b9cfa1e86ac8aabc2d06d6510afad2644f2633e15279e667` |
| Certificado SHA-256 | `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda` |

[Metadados](evidencias-0.1.24/verificacao/apk-metadata.txt) · [assinatura](evidencias-0.1.24/verificacao/signature.txt) · [certificado anterior](evidencias-0.1.24/verificacao/signature-previous.txt) · [checksum](ressonancia-0.1.24-debug.apk.sha256).

## Build e testes JVM

JDK 21.0.12.1+1, Gradle Wrapper 8.11.1, SDK/Build Tools 35, dependências locais offline e chave debug anterior. Sem dependências novas.

```powershell
.\android\gradlew.bat -p android :core:test :core:windowPromotionIntegrationProbe :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug --offline --no-daemon --console=plain
.\android\gradlew.bat -p android :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug --offline --no-daemon --console=plain
```

**105 testes do motor e 95 do app aprovados**, zero falhas/erros/skips. [Contagens](evidencias-0.1.24/verificacao/test-counts.json), [novos testes do motor](evidencias-0.1.24/verificacao/jvm-core/TEST-br.com.ressonancia.core.BotWindowPromotionTest.xml) e [novos testes do app](evidencias-0.1.24/verificacao/jvm-app/TEST-br.com.ressonancia.prototype.BotWindowContinuityTest.xml).

O [build inicial](evidencias-0.1.24/verificacao/build-initial.log) executou os 105 testes do motor e concluiu o probe, mas falhou num teste novo do app cuja asserção procurava a carta no descarte após a compra do próximo turno. A primeira revisão da asserção também foi incorreta ao procurar no exílio: [log](evidencias-0.1.24/verificacao/build-assertion-review.log). O motor permaneceu igual; o teste final confere o evento de descarte e a conservação do ID/dono em todas as zonas. Os três casos novos passaram no [teste focado](evidencias-0.1.24/verificacao/focused-continuity.log), e os 95 do app foram efetivamente executados e aprovados no [build final](evidencias-0.1.24/verificacao/build-release.log). O motor foi reaproveitado nesse build, sem alterações desde sua aprovação; o probe já concluído não foi repetido.

Seis testes novos do motor cobrem janela inicial, prioridade dos alvos anteriores, capacidade/expiração/coordenação/Vida, limite de fusão contra movimentos com atribuições ocultas variadas, invariância a comandos/nomes/monte/RNG secretos e não mutação. O caso positivo antigo de exceção de U agora usa U expirando; os casos novos verificam explicitamente o risco com U não expirando e teto de Centelhas.

Três casos novos do app e seus equivalentes Android verificam promoção extra, falha de commit sem mudar bytes/estado, retry, descarte/compra e conservação física, reprodução recarregada, par novo de planos confirmados sem resultado e plano confirmado da 0.1.23 com falha/retry na recuperação. Os casos antigos de versão anterior/ausente e da ordem Elo→U continuam aprovados.

Lint: **zero erros e 12 avisos**, mesmos IDs/quantidades anteriores: DiscouragedApi 1, LockedOrientationActivity 1, MissingApplicationIcon 1, UnusedResources 6, VectorPath 3. [XML](evidencias-0.1.24/verificacao/lint.xml).

Modelo, motor, catálogo, ViewModel e repositório têm hashes iguais [antes](evidencias-0.1.24/verificacao/rules-before.json) e [depois](evidencias-0.1.24/verificacao/rules-after.json). Não mudou dano, custo, efeito, ordem de resolução ou schema. O candidato estudado também conserva seus hashes congelados; o bot simula as próprias ações pelo mesmo executor e não consulta o plano secreto de Rhen.

## Comparação da integração

**4.112 aventuras**, 2.056 por política, todas vencidas. Referência congelada da 0.1.23 versus produção 0.1.24, com igualdade dos comandos de Ilsa ao candidato em cada planejamento, ignorando só a versão da política. Comandos de Rhen iguais à referência em cada estado. IDs, quantidades e donos conferidos por turno; zero ações falhas e zero falhas próprias de Ilsa no contrafactual sem comandos de Rhen.

| Amostra | Aventuras por política | Inválidas antiga→nova | Válidas antiga→nova |
|---|---:|---:|---:|
| Exploração | 264 | 16→8 | 554→612 |
| Original das oito | 256 | 8→4 | 548→614 |
| Reserva anterior | 512 | 40→26 | 1014→1110 |
| Confirmação do estudo | 1024 | 44→38 | 2144→2352 |

As seeds de confirmação foram novas no estudo anterior e repetidas nesta integração; não são uma segunda reserva inédita. Todas as métricas comuns reproduzem o candidato. [CSV](evidencias-0.1.24/comparacao/integration.csv), [conferência](evidencias-0.1.24/verificacao/integration-checks.json) e [método completo](../docs/bot-elo-janela-0.1.24.md).

Nos mesmos **16.002 estados e comandos de Rhen**, todos os alvos originalmente promovidos permanecem promovidos; nenhum turno perde quantidade de válidas. Na amostra original, os mesmos estados dão inválidas 8→6; a queda a quatro nas campanhas inclui a trajetória alterada por promoções anteriores. As quatro restantes são Pontes fundidas e jogadas antes do Elo, com falha registrada como alvo ausente.

Custos: exploração com 74 de Vida perdidos a mais e quatro Ressonâncias a menos; original com quatro Ressonâncias a menos; confirmação com seis a menos. Nos estados fixos, há mais perda de Vida na exploração (+90) e confirmação (+148). Sem alegação de melhora de todas as métricas, ausência universal de falhas ou preservação de toda oportunidade diante de qualquer plano humano.

## Android instalado

Emulador `emulator-5554`, Android 15 / API 35 x86_64, 828×1472, densidade 320 (414 dp), fonte 100%. [Tamanho](evidencias-0.1.24/verificacao/android-size.txt), [densidade](evidencias-0.1.24/verificacao/android-density.txt), [fonte](evidencias-0.1.24/verificacao/android-font-scale.txt).

```powershell
adb -s emulator-5554 install -r entregas/ressonancia-0.1.24-debug.apk
adb -s emulator-5554 install -r android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5554 shell am instrument -w -r -e class br.com.ressonancia.prototype.ui.BotWindowAndroidContinuityTest,br.com.ressonancia.prototype.ui.BotRemainingAndroidContinuityTest,br.com.ressonancia.prototype.ui.BotPromotionAndroidContinuityTest,br.com.ressonancia.prototype.ui.NaturalAdventureTelemetryTest,br.com.ressonancia.prototype.ui.ImpactoInteractionTest br.com.ressonancia.prototype.test/androidx.test.runner.AndroidJUnitRunner
```

**16/16 testes aprovados no APK entregue**, [log](evidencias-0.1.24/verificacao/android-flows.log): três casos novos de continuidade, sete anteriores, quatro aventuras completas automáticas e duas interações Compose do Impacto. As fixtures usam arquivos temporários e recriação de ViewModel/repositório; não se matou o processo no meio de cada fixture.

Quatro aventuras seed 20261019, rota Vila, com entradas substitutas de bot, retomada em cada reprodução, confirmação repetida e dano efetivo sem duplicação:

| Herói representado por bot | Sinal | Fogueira | Turnos encontro / Kael | Resultado |
|---|---|---|---|---|
| Ilsa | Ausente | Ponte | 1 / 6 | Duas vitórias |
| Ilsa | Presente | Ponte | 1 / 6 | Duas vitórias |
| Rhen | Ausente | Descanso | 1 / 5 | Duas vitórias |
| Rhen | Presente | Descanso | 1 / 5 | Duas vitórias |

Zero ações falhas/promoções inválidas nesses quatro fluxos; herói automático com `bridge-7-elo-janela`. [Resumo dos relatórios](evidencias-0.1.24/verificacao/android-report-summary.json), [relatório de Rhen sem sinal](evidencias-0.1.24/bot-bridge-evidence/natural-rhen-no-signal.json). São entradas automáticas, não jogo humano. A matriz visual completa não foi repetida; UI/arte não mudaram.

## Atualização e retomada

Atualização sobre 0.1.23 com mesma assinatura, sem desinstalar: [versão anterior](evidencias-0.1.24/verificacao/installed-before.txt), [instalação do app](evidencias-0.1.24/verificacao/install-app.txt), [testes](evidencias-0.1.24/verificacao/install-tests.txt), [versão instalada](evidencias-0.1.24/verificacao/installed-version.txt). [Hash instalado](evidencias-0.1.24/verificacao/installed-apk-sha256.txt) igual ao entregue.

Save e relatório reais com hashes iguais [antes](evidencias-0.1.24/verificacao/save-before-update.txt), [após atualizar](evidencias-0.1.24/verificacao/save-after-update.txt), [após testes](evidencias-0.1.24/verificacao/save-after-tests.txt) e [após abrir](evidencias-0.1.24/verificacao/save-after-launch.txt). O processo real foi encerrado com `am force-stop` e aberto com `am start -W`: [COLD, Status ok](evidencias-0.1.24/verificacao/cold-start.txt). Isso comprova abertura e conservação dos bytes, não uma aventura humana antiga inteira concluída.

Saves T.1 continuam compatíveis; a política nova vale nos próximos planejamentos. Planos confirmados conservam comandos e versão, inclusive da 0.1.23; sem versão usa `legacy-unknown` na recuperação. Resultados salvos não são recalculados. Não é obrigatório reiniciar a aventura. B.3 e anteriores continuam preservados e incompatíveis como antes; perfil/preferências mantêm o tratamento existente.

[Checagens finais](evidencias-0.1.24/verificacao/checks.json).

## Limites

**Investigação posterior, fora do APK:** o [estudo das quatro restantes](../docs/estudo-quatro-promocoes-0.1.24.md) não encontrou candidato que reduza inválidas e preserve válidas. O bloqueio mais específico perde 24 válidas nas reservas anteriores; a hipótese de um movimento grátis preserva alvos mas mantém as quatro falhas. Suíte investigativa com 110 testes do motor aprovada; bot/helper/modelo/motor/catálogo/APK têm hashes iguais antes/depois. Não houve novo APK, instalação, retomada ou teste Android nessa investigação. Os números da entrega acima continuam sendo os da 0.1.24 original.

Não verificados: telefone físico, partida humana completa, compreensão/diversão, audição, FPS/energia, rede e matriz visual completa. Sem loja, cobrança, anúncios, IA online ou publicação. Dupla permanece no mesmo aparelho.

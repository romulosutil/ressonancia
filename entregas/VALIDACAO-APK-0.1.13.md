# Validação do APK 0.1.13

22 de outubro de 2026 · proporção de Ilsa e alinhamento de textos

## Artefato

- Pacote `br.com.ressonancia.prototype`, `versionName 0.1.13`, `versionCode 14`.
- [APK debug assinado](ressonancia-0.1.13-debug.apk), **51.897.699 bytes**.
- SHA-256 `26e42fb66df5f535283f3d6e8888b1785470112750b7a9693a3f9fa71ba3a1cc`; [checksum](ressonancia-0.1.13-debug.apk.sha256).
- Assinatura v2 verificada, certificado SHA-256 `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda`, mesmo das versões anteriores. [Verificação](evidencias-0.1.13/verificacao/assinatura.txt).
- Android mínimo 8.0/API 26, target/compileSdk 35, sem permissão INTERNET. [Metadados](evidencias-0.1.13/verificacao/apk-metadata.txt).
- App e instrumentação instalados com `adb install -r` no emulador existente, sem desinstalar.
- O `base.apk` extraído da instalação tem o mesmo SHA-256 da entrega. Após `force-stop`, a abertura retornou `Status: ok`, `LaunchState: COLD`. [Instalação/hash](evidencias-0.1.13/verificacao/instalacao.txt) e [abertura](evidencias-0.1.13/verificacao/cold-start.txt). Não é benchmark.

## Correções e compatibilidade

O retrato deformado foi substituído pelo enquadramento da ilustração original, preservando proporções em Compose. O rosto tem recorte próprio no indicador pequeno. A mesma origem atende seleção, cartas, Supremo, versos e reprodução. Os campos dos dois heróis e suas molduras têm alinhamento comum; nomes das cartas e linhas de botões ficam centralizados; indicadores dos inimigos usam alinhamento vertical comum.

[Implementação e origem do asset](../docs/retrato-e-alinhamento-0.1.13.md). Não houve geração de nova arte. A cópia incorporada é idêntica em bytes ao original local; SHA-256 da imagem `ee67076b131a310a76f9198b8be843fafb31f42306b073e91195b4c0976b801f`.

Motor, números, bot `bridge-2`, RNG, IDs físicos, donos e confirmação única não mudaram. Regras `5.0-B.2`, conteúdo `0.1.0` e schema 1 permanecem. Saves B.2 da 0.1.11/0.1.12 continuam compatíveis. Não foi comparado o arquivo do save de uso do emulador antes/depois da instalação; as regressões de continuidade são automatizadas. Saves B.1 continuam preservados e incompatíveis com o balanceamento B.2, com exportação disponível.

## Compilação e JVM

[Build final](evidencias-0.1.13/verificacao/build.log): `BUILD SUCCESSFUL`.

```powershell
.\android\gradlew.bat -p android :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest --offline --no-daemon --console=plain
```

Relatórios sem falhas/erros/ignorados: **48 testes do core e 60 do app**. O Gradle reaproveitou o resultado do core (`UP-TO-DATE`), cuja fonte não mudou; os testes JVM do app foram executados novamente após o ajuste final. XMLs em [core](evidencias-0.1.13/verificacao/core-tests/) e [app](evidencias-0.1.13/verificacao/app-tests/).

Lint: **zero erros e dez avisos**, sem supressões. São os nove anteriores e o asset antigo de Ilsa agora sem uso, preservado no projeto. [XML](evidencias-0.1.13/verificacao/lint.xml).

O sandbox impediu a conexão local inicial do Gradle/ADB com seus processos. Os mesmos comandos funcionaram após a execução autorizada fora do sandbox. Não foram baixadas dependências nem alteradas versões de ferramentas.

## Android

Emulador Android 15/API 35 x86_64, serial `emulator-5554`. Script: [test-portrait-release.ps1](../scripts/test-portrait-release.ps1).

| Configuração final | Escopo | Resultado |
|---|---|---|
| 320 dp, fonte 130% | Retrato/alinhamento, tema/fluxos, acabamento, materiais, alvos e reprodução cooperativa | 15 aprovados |
| 360 dp, fonte 100% | Suíte Android completa | 31 aprovados |
| 320 dp, fonte 100% | Retrato/alinhamento e três fluxos do tema | 5 aprovados |
| 414 dp, fonte 100% | Mesmo recorte de verificação | 5 aprovados |

**56 execuções finais aprovadas**, zero falhas. As rodadas de 320/414 dp sem ampliação repetem os cinco testes afetados pelo último ajuste da seleção; não são repetições da suíte completa. Antes desse último ajuste, os 15 testes visuais também passaram nessas duas larguras; esses logs/capturas são históricos, separados em `antes-escala`.

As duas regressões novas verificam geometria dos painters, alinhamento e contenção dos campos dos heróis, linhas de rótulos centralizadas e títulos sem overflow. Os demais testes cobrem fluxos do app, reversibilidade, privacidade, preparo por alvo, reprodução e continuidade, conforme o escopo de cada rodada. [Logs finais](evidencias-0.1.13/verificacao/).

Capturas inspecionadas incluem [heróis com fonte ampliada](evidencias-0.1.13/320dp-font130/portrait-evidence/hero-selection.png) e [cartas/botões com fonte ampliada](evidencias-0.1.13/320dp-font130/portrait-evidence/ilsa-cards-and-labels.png). São telas/componentes de produção no emulador, com estados de teste; não são mockups nem fotos de telefone físico.

## Diagnóstico e limites

Rodadas intermediárias detectaram a largura incorreta de parágrafos centralizados, a placa de título sem ocupar toda a região disponível e diferenças de altura com fonte ampliada. A altura de duas linhas agora é medida por `TextMeasurer`, incluindo as métricas da fonte e a ampliação não linear do Android. Os logs `diagnostico-*.log` preservam as falhas anteriores; não são contabilizados como aprovações finais. As rodadas anteriores ao último ajuste ficam em `antes-escala`.

O relatório enviado identifica a 0.1.12, Rhen, Rastros e preparação de Ponte, mas não contém screenshot ou localização das palavras. A revisão corrige as ocorrências encontradas nos assets e componentes; não comprova a reprodução de cada ocorrência no aparelho do autor.

Não houve teste em telefone físico, audição ou nova aventura jogada manualmente do início ao fim nesta revisão. As execuções automáticas Android e as capturas não medem diversão ou conforto em um telefone real. Não houve publicação em loja ou cobrança.

[Instalação e atualização](LEIA-ME-INSTALACAO.md).

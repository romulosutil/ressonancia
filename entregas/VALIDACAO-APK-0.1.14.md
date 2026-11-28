# Validação do APK 0.1.14

22 de outubro de 2026 · clareza das regras, estrela única e arena

## Artefato

- Pacote `br.com.ressonancia.prototype`, versão `0.1.14`, código `15`.
- [APK debug assinado](ressonancia-0.1.14-debug.apk), **51.932.495 bytes**, Android 8/API 26 ou superior, target/compileSdk 35.
- SHA-256 `51a05625e93049518317a8b96d9dcc6472afbfa406015d58a24ffbfe0f9285f3`; [checksum](ressonancia-0.1.14-debug.apk.sha256).
- Assinatura v2 verificada, certificado SHA-256 `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda`, igual às versões anteriores. [Assinatura](evidencias-0.1.14/verificacao/assinatura.txt).
- Instalado com `adb install -r`, sem desinstalação, no emulador Android 15/API 35 x86_64 `emulator-5554`. O APK extraído da instalação tem o mesmo hash da entrega. [Comparação](evidencias-0.1.14/verificacao/instalacao-hash.txt).
- Sem permissão INTERNET. [Metadados](evidencias-0.1.14/verificacao/apk-badging.txt) e [permissões](evidencias-0.1.14/verificacao/apk-permissions.txt).

## Alterações

A abertura apresenta o gênero e o ciclo do jogo. **Como jogar** explica objetivo, funções, ranks, ações, fusão, Ponte, Centelhas e Supremos em quatro etapas; o Menu de combate leva ao mesmo guia e às regras detalhadas. As dicas contextuais agora têm explicação completa ao toque, com voltar sem marcar como lida ou reconhecer o aprendizado.

O rank usa uma estrela com metal Bronze, Prata ou Ouro. O selo de função fica abaixo dela na faixa esquerda exposta, inclusive nos versos da dupla, preservando o sigilo de habilidade/arte/valores. Nomes dos ranks permanecem nos leitores e na acessibilidade. Cabeçalho e indicadores dos heróis usam fundos discretos; instruções, medidores e controles repetidos foram reduzidos. [Implementação](../docs/clareza-e-imersao-0.1.14.md).

Motor, catálogo, bot `bridge-2`, RNG, IDs físicos, donos, confirmação única, regras `5.0-B.2`, conteúdo `0.1.0` e schema 1 permanecem. Saves B.2 continuam compatíveis; não houve comparação do arquivo de save de uso do emulador antes/depois da atualização. As regressões de continuidade são automatizadas. Não houve nova arte nem dependências.

## Compilação e JVM

[Build final](evidencias-0.1.14/verificacao/build.log): `BUILD SUCCESSFUL`.

```powershell
$env:JAVA_HOME = "$PWD/.tooling/jdk-21.0.12.1+1"
$env:ANDROID_HOME = "$PWD/.tooling/android-sdk"
$env:ANDROID_USER_HOME = "$PWD/.tooling/android-user"
$env:GRADLE_USER_HOME = "$PWD/.tooling/gradle-user"
./android/gradlew.bat -p android :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug --offline --no-daemon --console=plain
```

Relatórios sem falhas/erros/ignorados: **48 testes do motor e 60 do app**. O Gradle reaproveitou o resultado do motor (`UP-TO-DATE`), cuja fonte não mudou; os 60 testes JVM do app foram executados no build final. [Relatórios do motor](evidencias-0.1.14/verificacao/core-tests/) e [app](evidencias-0.1.14/verificacao/app-tests/).

Lint: **zero erros e dez avisos**, os mesmos da entrega anterior, sem novas supressões. [XML](evidencias-0.1.14/verificacao/lint.xml). As dependências vieram do cache offline. O sandbox bloqueou as conexões locais iniciais de Gradle e ADB; a execução autorizada fora dele funcionou.

## Android

Emulador Android 15/API 35 x86_64, serial `emulator-5554`. Script reproduzível: [test-clarity-release.ps1](../scripts/test-clarity-release.ps1).

| Configuração | Escopo | Resultado |
|---|---|---|
| 360dp | Suíte Android completa | 34 aprovados |
| 320dp | Clareza, dicas, tema/fluxos, alinhamento e preparo por alvo | 15 aprovados |
| 414dp | Mesmo recorte da rodada de 320 dp | 15 aprovados |
| 320dp-font130 | Mesmo recorte, com fonte de 130% | 15 aprovados |

**79 execuções finais aprovadas, zero falhas.** [Logs](evidencias-0.1.14/verificacao/). As rodadas menores repetem o recorte afetado, não a suíte inteira.

As três regressões novas verificam a posição dos selos de todas as cartas de Rhen e Ilsa dentro da faixa exposta e antes da carta vizinha, preparo de Postura por alvo, guia completo a partir da abertura sem iniciar aventura e leitura das dicas/guia no combate sem alterar o plano nem o aprendizado. Os testes anteriores cobrem combate, continuidade, reprodução, passagem do aparelho, escolhas e privacidade no escopo de cada rodada.

Capturas inspecionadas incluem [mão de Rhen em 360 dp](evidencias-0.1.14/360dp/clarity-evidence/exposed-roles-rhen.png), [mão de Ilsa](evidencias-0.1.14/360dp/clarity-evidence/exposed-roles-ilsa.png), [metais e funções](evidencias-0.1.14/360dp/clarity-evidence/guide-roles-ranks.png), [Ilsa com fonte ampliada](evidencias-0.1.14/320dp-font130/clarity-evidence/exposed-roles-ilsa.png) e [guia ampliado](evidencias-0.1.14/320dp-font130/clarity-evidence/guide-turn.png). São componentes e telas de produção no emulador, com estados de teste. O guia rola quando o conteúdo excede o espaço disponível.

Após a instrumentação, a abertura depois de `force-stop` retornou `Status: ok` e `LaunchState: COLD`. [Registro](evidencias-0.1.14/verificacao/cold-start.txt). Isso não é benchmark nem partida manual.


## Diagnóstico e limites

A primeira tentativa de instalação foi recusada por usar a chave debug padrão do ambiente. A build foi refeita com `ANDROID_USER_HOME` do projeto, preservando o certificado anterior; não houve desinstalação ou limpeza de dados. Uma asserção inicial de geometria tratava a área de toque exposta como se fosse a largura total da carta. A verificação foi corrigida para comparar o selo com a faixa exposta e a borda da carta seguinte. Esses diagnósticos não contam como aprovações finais.

Não houve teste em telefone físico, audição nem nova aventura jogada manualmente de ponta a ponta nesta revisão. Fluxos automáticos e capturas não validam diversão ou conforto em telefone real. Não houve publicação em loja ou cobrança.

[Instalação e atualização](LEIA-ME-INSTALACAO.md).

# E2 — Modo aberto do Teste Fechado

27/11/2026 · `0.7.0-beta.5` · `versionCode 53`

## Entrega

- Solvarra usa o `5.0-J.4` com 6 habilidades iniciais, 4 clássicas, 9 cartas e Ponte do Presente, 13 técnicas de Voltéria e 18 técnicas J.4, além da Ponte Flamejante. Voltéria usa o `5.0-J.2` com seu kit inicial, as 9 do Presente e as 13 de Voltéria, incluindo Alvorada Dupla.
- As cartas extras entram na montagem como empréstimo em memória. O save registra as escolhas do baralho e as cartas físicas da luta. A coleção e os campos de posse da jornada continuam representando a posse real e os empréstimos normais obtidos pelas escolhas da jornada.
- A tela da primeira luta conserva o baralho inicial e avisa sobre o modo aberto. A Ponte emprestada acompanha a confirmação e a repetição. Uma luta em andamento retoma suas cartas físicas. Se o modo aberto estiver desligado quando uma nova luta ou tentativa for montada, uma Ponte sem outro direito vigente volta à Ponte Flamejante.
- Voltéria aparece após o registro da conclusão de Solvarra. O debug conserva os dois controles independentes, o que abre Voltéria para testes e o que libera cartas e Pontes.

## Como o build foi isolado

A E3 estava sendo implementada no mesmo diretório durante a E2. O build 53 usa uma cópia em `.tooling/e2-sandbox/android`. Os arquivos de apresentação editados pela E3 foram recuperados nessa cópia pelas leituras anteriores às edições e pela reversão das alterações registradas. A assinatura do 53 lê a configuração local original. Na comparação dos APKs 52 e 53, os 186 arquivos de recursos, bibliotecas e assets coincidem byte a byte, com exceção do perfil DEX gerado na compilação. O diretório compartilhado integra as duas etapas no build 54, cuja bateria também passou com os testes de modo aberto da E2. [Relatório do build 54](etapa-e3-animacao-audio.md).

## Binários

| Arquivo | Bytes | SHA-256 |
|---|---:|---|
| [AAB release 53](../../.tooling/e2-release-53/app-release-53.aab) | 41.937.187 | `4DDE99ED248AE751C5EFCDDDEAD7C60C1B48FB17488F4F9F125013151CCC04F7` |
| [APK release 53](../../.tooling/e2-release-53/app-release-53.apk) | 39.144.740 | `938932053C6699FF8456F5AFD9C2536CF1D4F8B1428DCC5DD0D6B8AA718B152D` |
| [APK debug 53](../../.tooling/e2-release-53/app-debug-53.apk) | 52.999.195 | `8AD1A8B42AF8765D5B101E13F7E5F3512EDAEED0D79DCA8611B435895AE0F211` |

O AAB passou por `jarsigner -verify` e `bundletool validate`. O verificador registrou avisos de certificado autoassinado e falta de carimbo de tempo. O JDK 21 também apontou uma diferença de leitura entre `JarFile` e `JarInputStream` nos AABs 52 e 53. O `apksigner` validou os dois APKs e confirmou o mesmo certificado de release dos builds 52 e 53. `aapt2` no APK release e `bundletool` no AAB conferiram `versionCode 53`, `targetSdk 36` e ausência de `android.permission.INTERNET`. [Assinaturas e manifestos](etapa-e2/assinaturas-e-manifestos.txt).

Para instalar o APK debug via ADB, a partir da raiz do projeto com um único dispositivo de teste conectado:

```powershell
adb install -r .tooling/e2-release-53/app-debug-53.apk
```

O debug tem o identificador `br.com.ressonancia.game.debug` e coexiste com o app de loja. Para repetir a atualização do AVD, use `adb install -r .tooling/e2-release-53/app-release-53.apk` sobre um release local que tenha o mesmo certificado.

## JVM e lint

- `:core:test` registrou 701 casos, sete ignorados e zero falhas. A suíte foi reexecutada por inteiro após incluir no sandbox o documento de balanceamento usado por `VolteriaCardsTest`.
- `:app:testDebugUnitTest` registrou 380 casos, um ignorado e zero falhas. O `ReleaseSerializationSmokeTest` e os casos de modo aberto nas duas eras passaram.
- `:server:test` registrou 51 casos e zero falhas.
- `:app:compileDebugAndroidTestKotlin` e `:app:compileReleaseKotlin` concluíram. `:app:lintRelease` e `:app:lintDebug` registraram zero erros e sete avisos cada.
- Os testes de referência passaram e os 18 arquivos dourados têm os mesmos SHA-256 da leitura anterior à E2 no diretório compartilhado e no sandbox. [Resultados e hashes](etapa-e2/testes-e-goldens.txt).

## Emulador API 36

Validação no AVD `ressonancia_api36` com o APK release 53 assinado. A janela de 720 × 1460 px a 320 dpi corresponde a 360 dp de largura. A fonte do sistema estava em 1,5×. [Configuração do AVD](etapa-e2/emulador-configuracao.txt).

- A atualização local do 52 para o 53 no AVD preservou o save byte a byte e reabriu a dupla no turno 2 da tentativa 5. [Antes](etapa-e2/01-release-52-save.png), [depois](etapa-e2/02-release-53-save-preservado.png), [hash e versão](etapa-e2/atualizacao-52-53.txt), [combate retomado](etapa-e2/03-release-53-save-retomado.png).
- Em um perfil novo, Voltéria ficou ausente do início. A primeira montagem de baralho de Solvarra exibiu as três habilidades iniciais escolhidas e o botão de lutar ativo. Em 360 dp com fonte 1,5×, o aviso apareceu inteiro em três linhas. [Perfil novo](etapa-e2/04-perfil-novo-sem-volteria.png), [baralho inicial](etapa-e2/05-solvarra-baralho-inicial-360dp.png).
- Em Solvarra, foram escolhidos Corte Solar, Gatilho Contínuo e Ponte de Geada. O release preparou a Matilha na vila com três cópias da Ponte para cada herói. Rhen jogou Gatilho Contínuo contra um Eco-Lobo e o save avançou ao turno 2. [Seleção da Ponte](etapa-e2/06-solvarra-selecao-ponte-geada.png), [plano confirmado](etapa-e2/09-solvarra-acao-planejada.png), [estado depois do turno](etapa-e2/solvarra-apos-turno.txt).
- Depois de fechar o processo, a primeira abertura exibiu um aviso de app sem resposta. O log registra tempo limite de foco e a pilha principal estava em `HardwareRenderer.setStopped`. A segunda abertura retomou o mesmo turno 2 e a opção de combate iniciou a tentativa 2 no turno 1 com Vida cheia, o mesmo baralho e os seis IDs físicos originais da Ponte. [Evento do Android](etapa-e2/aviso-resposta-events.txt), [pilha](etapa-e2/aviso-resposta-main.txt), [retomada](etapa-e2/11-solvarra-retomada-turno-2.png), [IDs na repetição](etapa-e2/solvarra-repeticao.txt).
- Para Voltéria, o AVD usou um terceiro perfil preparado com a fixture de migração `perfil-jornadas-repetidas.json`, que contém conclusões de Solvarra. O release mostrou a entrada para o mundo e iniciou o combate `5.0-J.2` com Canhão de Forja, Fornalha Azul e três Alvoradas Duplas por herói. [Menu do perfil concluído](etapa-e2/13-perfil-concluido-com-volteria.png), [seletor](etapa-e2/15-volteria-selecao-alvorada-dupla.png), [baralho e IDs](etapa-e2/volteria-combate-inicial.txt).
- Voltéria também retomou após fechar o processo. A tentativa 2 manteve os seis IDs de Alvorada Dupla. Nos saves de ambos os perfis, as cartas emprestadas escolhidas ficaram fora dos campos `unlocked`, `owned`, `loaned` e `loanedBridges`. A Ponte lembrada pela coleção continuou Flamejante. [Repetição de Voltéria](etapa-e2/volteria-repeticao.txt), [campos de posse](etapa-e2/posse-na-retomada.txt).

## Galaxy S25 Ultra

Em 27/11/2026, no Galaxy S25 Ultra `SM-S938B` com Android API 37, o pacote `br.com.ressonancia.game` estava no build 52 instalado pela Play Store. O certificado público dessa instalação tem SHA-256 iniciado por `0d7316d1`. Os APKs locais 52 e 53 usam o certificado de upload, com SHA-256 iniciado por `dcb654a9`. [Versão e certificados completos](etapa-e2/s25/versao-e-certificados.txt).

O Android recusou `adb install -r` com `INSTALL_FAILED_UPDATE_INCOMPATIBLE`. Depois da tentativa, a versão, o instalador, a data de atualização e os identificadores dos diretórios de dados continuaram iguais. O build 52 abriu na mesma tela inicial antes e depois, sem a opção **Continuar aventura**. As duas capturas têm SHA-256 idêntico. A instalação existente foi preservada. As capturas comprovam o estado visível do app, sem inspeção dos arquivos privados do save. [Resultado do ADB](etapa-e2/s25/tentativa-atualizacao.txt), [tela antes](etapa-e2/s25/01-s25-52-antes.png), [tela depois](etapa-e2/s25/02-s25-52-apos-recusa.png).

Antes do upload, **Todos os pacotes de apps** listava os builds 52, 50, 49 e 48. Com autorização, o AAB 53 foi enviado por esse catálogo em 27/11/2026 às 16h07 (Brasília). A lista passou a mostrar 53 como **Inativo**, e a página do artefato mostrou **Rascunho**. O pacote ficou no catálogo, sem publicação em faixa. A aba Downloads apresentou o **APK universal e assinado** de 39,2 MB. O Chrome bloqueou a transferência de `play.googleapis.com` com `ERR_BLOCKED_BY_CLIENT`. [Registro da consulta e do envio](etapa-e2/s25/play-console-pacotes.txt), [Downloads do build 53](https://play.google.com/console/u/0/developers/6759171071905571011/app/4972098522465445094/app-bundle-explorer?artifactId=4860255876723245055&tab=downloads).

Como a tela inicial do 52 no Galaxy oferecia **Nova jornada** e o perfil visível estava novo, criei uma partida de referência em **Solo com Bot**. Joguei o primeiro turno da **Matilha na vila** e fechei o processo. A tela inicial mostrou o combate salvo com **Rhen 68/80 e Ilsa 48/60**. Em uma abertura fria de controle do próprio 52, o botão de continuar reabriu a reprodução do turno 1. [Save de referência](etapa-e2/s25/05-s25-52-save-referencia.png), [retomada de controle](etapa-e2/s25/06-s25-52-retomada-referencia.txt).

## Pendente

A instalação 52→53 e o teste de recorrência do aviso de app sem resposta no Galaxy aguardam o download do APK universal do 53. A atualização e a retomada do 53 continuam verificadas somente no emulador. [Documentação da Play Console](https://support.google.com/googleplay/android-developer/answer/9844279?hl=pt-BR).

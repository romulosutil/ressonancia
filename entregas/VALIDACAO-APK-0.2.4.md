# Validação — Ressonância 0.2.4

27/10/2026 · pacote `br.com.ressonancia.prototype` · versionCode 30 · Android mínimo API 26 · protocolo remoto 2.

**Regras:**
- **`5.0-T.2`** para aventuras e salas novas;
- **`5.0-T.1`** mantida para saves e salas existentes.

Conteúdo `0.2.0`, save schema 1 e bot offline `bridge-7-elo-janela` foram preservados. [Números, convivência de versões e remedição](../docs/ruleset-5.0-T.2.md).

## Entrega

- [APK debug assinado](ressonancia-0.2.4-debug.apk): **61.267.558 bytes**, [SHA-256](ressonancia-0.2.4-debug.apk.sha256) `1fd5c7c38f53d8143de0d2845a7f270ef17ba88672bf0773fb9c691f04313701`. O `aapt2` confirma code 30 / 0.2.4.
- Certificado debug SHA-256 `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda`, o mesmo das versões anteriores. [apksigner](evidencias-0.2.4/verificacao/signature.txt).
- [Servidor 0.2.4](ressonancia-server-0.2.4.zip): 4.682.782 bytes, [SHA-256](ressonancia-server-0.2.4.zip.sha256) `292d885f2d73dea9802dc838819131b0403895f3ae003e9248f4dbbafa4a5137`.
- [Instalação e atualização do servidor](LEIA-ME-INSTALACAO.md).

## Remedição simulada

Três trabalhadores repetiram em JVM os playtests da 0.2.3 sob T.2:
- **Perfis de jogador:** 100.800 aventuras em 12 variantes.
- **Dupla local:**
  - 800 aventuras em T.2 e 400 em T.1;
  - 956 saves 0.2.3 retomados.
- **Remoto:**
  - 3 campanhas de 300 aventuras (0.2.3, 0.2.4 com salas T.2 e 0.2.4 com salas T.1);
  - compatibilidade entre versões.

| Verificação | Resultado |
|---|---|
| T.2 contra pacote A do PT3 | Idêntico byte a byte nas 16.800 lutas |
| T.1 no código novo | O PT3 se reproduz exatamente, e o resumo da dupla local sai idêntico ao da 0.2.3 |
| Invariantes da dupla local (T.2 1–800, T.1 401–800, saves 0.2.3) | 0 violações |
| Remoto T.2: travamentos, vazamentos, divergências, efeitos duplos, STALE | 0 |
| Remoto T.2: opções exibidas como legais e recusadas | 0 de 147.208 |
| Sala T.1 do servidor 0.2.3 no servidor novo | Jogada até o fim; arquivo final byte a byte igual ao do 0.2.3 |
| App 0.2.3 e app 0.2.2 no servidor novo | Jogam salas T.1; numa sala T.2 recebem 409 com orientação |
| App novo no servidor 0.2.3 | Joga a sala T.1 existente até o fim |

Detalhes e números de balanceamento estão em [docs/ruleset-5.0-T.2.md](../docs/ruleset-5.0-T.2.md). Evidências em [`evidencias-0.2.4/playtest/`](evidencias-0.2.4/playtest/).

São jogadores simulados: **isso não constitui partida humana**.

A remedição encontrou quatro problemas, corrigidos antes do build final:
- Ressonância em dobro em reproduções gravadas pela 0.2.3;
- arquivo de sala com código de outra sala;
- mensagens de versão;
- propriedade `-Dpt2.*` do harness.

## Compilação e JVM

Build final offline com JDK 21, Gradle Wrapper 8.11.1 e SDK 35:

```
:app:clean :core:clean :server:cleanTest :server:cleanCompileKotlin :core:test :server:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug :server:distZip
```

O build usou `-Pkotlin.incremental=false` e terminou em **BUILD SUCCESSFUL**. O lint deu 0 erros e os mesmos 12 avisos de antes. [Log](evidencias-0.2.4/verificacao/build-final.log).

A primeira tentativa parou em `:app:clean` por arquivo travado por um daemon antigo. Depois de `--stop`, a repetição passou. [Log da tentativa](evidencias-0.2.4/verificacao/build-attempt1-lock.log).

| Módulo | Testes | Falhas/erros |
|---|---:|---:|
| Motor | 145 | 0 |
| App | 122 | 0 |
| Servidor | 43 | 0 |

**Testes novos:**
- T.2 é o padrão e tem exatamente os números do pacote; T.1 fica congelado.
- A aventura T.1 continua em T.1.
- Prévia igual à resolução sob T.2.
- Digests de 200 aventuras sob T.1, idênticos aos do código 0.2.3 antes da mudança.
- Servidor: criação e entrada em salas por regra, com 409 nas duas direções.
- Sala T.1 gravada continua em T.1.
- Arquivo com código de outra sala vai para quarentena.
- Save T.1 no formato 0.2.3 continua em T.1.
- Reprodução 0.2.3 com Ressonância é reconstruída, sem regravar o save.

`:server:clean` não foi usado. O servidor humano da porta 18080 roda a partir de `android/server/build/install` e continuou ativo.

## Android

Emulador Android 15 / API 35:
- O APK final foi instalado com `adb install -r` por cima da 0.2.3, cujo hash instalado era igual ao entregue.
- O `firstInstallTime` se manteve (21/10/2026 21:44:05).
- O hash instalado é igual ao do APK entregue.

O servidor 0.2.4 isolado foi extraído do zip entregue e rodou na porta 18082, com dados novos e reinício entre as matrizes. Todas as salas criadas são T.2.

| Matriz no APK final | Remotos (`RemoteRoomInteractionTest`) | Arena/alvos/reprodução compartilhados |
|---|---|---|
| 414 dp, 828×1472, densidade 320, fonte 100% | 10/10 | 7/7 |
| 320 dp, 720×1440, densidade 360, fonte 130% | 10/10 | 7/7 |

**34 execuções aprovadas** e logcat de crash vazio. [Remoto 414](evidencias-0.2.4/verificacao/android-remote-414dp.log) · [remoto 320/130%](evidencias-0.2.4/verificacao/android-remote-320dp-font130.log) · [compartilhados 414](evidencias-0.2.4/verificacao/android-shared-414dp.log) · [compartilhados 320/130%](evidencias-0.2.4/verificacao/android-shared-320dp-font130.log).

A captura [combate remoto T.2](evidencias-0.2.4/remote-414dp/real-arena-rhen-attack-planned.png) mostra Eco-Lobo **55/55** e "Mordida: **12**". As demais capturas estão em `evidencias-0.2.4/remote-414dp/` e `remote-320dp-font130/`.

## Atualização e conservação

A abertura fria levou 2.045 ms. Save e relatório offline mantiveram os mesmos hashes da 0.2.2 e da 0.2.3 em quatro momentos: antes da instalação, depois dela, depois dos testes e depois da abertura fria.

| Arquivo privado | SHA-256 |
|---|---|
| `ressonancia_save_v1.json` | `f490260e61435eafe3fd5e9f63f1c15e1ff10cbe4ecf1d6ee07faddcc5c79dcf` |
| `ressonancia_latest_report.json` | `b9386d55b9a1eeb684a69535112bc10dff55d2035203a7eafda31232313f7d61` |

**Correção de premissa:** o save do emulador não é T.1.
- É de uma versão bem antiga: regras `5.0-B.2`, conteúdo `0.1.0`, app 0.1.16.
- Já era tratado como incompatível nas versões anteriores e continua assim. A tela inicial informa a incompatibilidade, sem apagar nem regravar ([texto da tela](evidencias-0.2.4/verificacao/cold-start-ui-text.txt), [captura](evidencias-0.2.4/verificacao/cold-start-0.2.4.png)).
- Por isso, **a continuidade de um save T.1 não foi vista na tela do emulador**. Ela foi verificada em JVM: o ViewModel e o `SaveRepository` carregaram 243 saves gravados pelo motor 0.2.3 e os jogaram até o fim em T.1.

Nenhum comando foi enviado à sala humana `ZF6CEIHC`. O servidor da porta 18080 continuou na versão existente e respondeu `{"status":"ok","protocolVersion":2}` antes e depois. [Saúde](evidencias-0.2.4/verificacao/main-server-health.txt).

A tela do emulador foi restaurada para 828×1472, densidade 320 e fonte 100%. O servidor isolado e o emulador foram encerrados.

## Limites

**Pendente:**
- instalação em telefone físico;
- partida humana e avaliação do T.2 por pessoas;
- continuidade de um save T.1 real num aparelho.

**Balanceamento:** o T.2 atende só em parte às metas medidas.
- Cooperar ficou mais rápido.
- O encontro ganhou peso, mas a vila ainda fecha em 2 turnos.
- Sem erro aleatório, ninguém perde.

As sugestões medidas para uma rodada seguinte estão no [relatório](../docs/ruleset-5.0-T.2.md#sugestões-medidas-não-aplicadas).

O servidor 0.2.4 não foi instalado no lugar do servidor humano: isso fica a cargo do autor, com backup das salas. Sem hospedagem pública, IA conectada, conta, loja ou cobrança.

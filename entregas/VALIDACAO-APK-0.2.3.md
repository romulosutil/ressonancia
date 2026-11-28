# Validação — Ressonância 0.2.3

27/10/2026 · pacote `br.com.ressonancia.prototype` · versionCode 29 · Android mínimo API 26 · protocolo remoto 2.

Preservados:
- regras `5.0-T.1` e conteúdo `0.2.0`;
- bot offline `bridge-7-elo-janela`;
- save offline schema 1.

Nenhum número de balanceamento mudou.

## Entrega

- [APK debug assinado](ressonancia-0.2.3-debug.apk): **61.267.558 bytes**, [SHA-256](ressonancia-0.2.3-debug.apk.sha256) `418447b2986d7ec5832c42a451c00c8fce47b190ea50a0d5b649d8f6e50d1c30`.
- Certificado debug SHA-256 `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda`, o mesmo das versões anteriores. [apksigner](evidencias-0.2.3/verificacao/signature.txt).
- [Servidor 0.2.3](ressonancia-server-0.2.3.zip): 4.678.332 bytes, [SHA-256](ressonancia-server-0.2.3.zip.sha256) `d4b80b8a825f5a1c426875cc0aa566626d807ab6f9ca600ee986aafa80bcb016`. Inclui o esquema congelado 0.2.2 para clientes antigos.
- [Instalação e atualização do servidor](LEIA-ME-INSTALACAO.md) · [playtest, correções e compatibilidade](../docs/playtest-coop-0.2.3.md).

## Playtest coop automatizado

Três trabalhadores simularam partidas coop em JVM:
- remoto: 300 aventuras com falhas injetadas;
- dupla local: 800 aventuras;
- perfis de experiência: 8.400 aventuras.

Os achados corrigidos estão no [relatório](../docs/playtest-coop-0.2.3.md). Depois das correções, as campanhas foram repetidas como regressão.

**Remoto, 300 aventuras:**
- 0 travamentos e 0 vazamentos em 10.843 checagens;
- 0 divergências e 0 efeitos duplos;
- determinismo 6/6 (o resumo arquivado em `evidencias-0.2.3/playtest/depois/remoto-summary-300.txt` é de uma corrida de 30 aventuras; a campanha de 300 com o código 0.2.3 foi refeita em `evidencias-0.2.4/playtest/remoto/baseline-023-300/`);
- **0 de 158 mil** opções exibidas como legais foram recusadas;
- **0 STALE** por mudança só do parceiro (antes, 18% dos rascunhos).

**Dupla local, seeds 401–800:**
- 0 violações de invariante;
- botão de alvo × prévia × resolução: 0 divergências (antes, 23%).

Os digests de estado de 200 aventuras ficam idênticos antes e depois da migração dos números ao catálogo.

São jogadores simulados: isso não constitui partida humana.

## Compilação e JVM

O build final foi offline, com JDK 21, Gradle Wrapper 8.11.1 e SDK 35:

```
:app:clean :core:clean :server:cleanTest :server:cleanCompileKotlin :core:test :server:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug :server:distZip
```

Rodou com `-Pkotlin.incremental=false`. **BUILD SUCCESSFUL**, lint com 0 erros e os 12 avisos já existentes. [Log](evidencias-0.2.3/verificacao/build-final.log).

| Módulo | Testes | Falhas/erros |
|---|---:|---:|
| Motor | 133 | 0 |
| App | 116 | 0 |
| Servidor | 38 | 0 |

`:server:clean` não foi usado. O servidor humano da porta 18080 roda a partir de `android/server/build/install` e continuou ativo. Uma tentativa anterior de `clean` removeu apenas os scripts `bin/` dessa instalação: os JARs, os dados e o processo ficaram intactos, e `start-remote-server.ps1` não usa esses scripts.

## Compatibilidade de fio

A primeira montagem do servidor 0.2.3 quebraria apps 0.2.2: **698 de 810** visões falhavam ao decodificar com as classes antigas. A falha foi encontrada antes da entrega. Depois da correção:

| Combinação verificada | Resultado |
|---|---|
| Servidor 0.2.3 sem header → classes 0.2.2 (JVM) | 810/810 decodificam |
| Servidor 0.2.1 → classes 0.2.3 (JVM) | 810/810 decodificam |
| curl no servidor 0.2.3 isolado, sem header | 29.070 bytes, sem `resolvedRank` nem `paidMoveDestinations`; gzip idêntico |
| curl com `X-Ressonancia-View: 3` | 39.238 bytes, com os campos novos; `Vary: Accept-Encoding, X-Ressonancia-View` |

[Evidência curl](evidencias-0.2.3/verificacao/compat-curl/). Não foi testado um app 0.2.2 instalado contra o servidor 0.2.3: o AVD principal não sofreu downgrade, para preservar o save.

## Android

Emulador Android 15 / API 35. O APK final foi instalado com `adb install -r` por cima da build intermediária 0.2.3, que já tinha sido instalada sobre a 0.2.2. O `firstInstallTime` se manteve, e o hash instalado é igual ao entregue. Usou-se um servidor Kotlin 0.2.3 isolado na porta 18082 com dados novos, reiniciado entre as matrizes.

| Matriz no APK final | Remotos (`RemoteRoomInteractionTest`) | Arena/alvos/reprodução compartilhados |
|---|---|---|
| 414 dp, 828×1472, densidade 320, fonte 100% | 10/10 | 7/7 |
| 320 dp, 720×1440, densidade 360, fonte 130% | 10/10 | 7/7 |

**34 execuções aprovadas** e logcat de crash vazio. [Remoto 414](evidencias-0.2.3/verificacao/android-remote-414dp.log) · [remoto 320/130%](evidencias-0.2.3/verificacao/android-remote-320dp-font130.log) · [compartilhados 414](evidencias-0.2.3/verificacao/android-shared-414dp.log) · [compartilhados 320/130%](evidencias-0.2.3/verificacao/android-shared-320dp-font130.log). Capturas em `evidencias-0.2.3/remote-414dp/` e `remote-320dp-font130/`.

A build intermediária, anterior à correção de compatibilidade, também passou 34/34. Seus registros estão em `evidencias-0.2.3/verificacao/build-anterior/` e não contam como aprovação final.

## Atualização e conservação

A abertura fria foi concluída em 2.485 ms. Save e relatório offline mantiveram os mesmos hashes antes da instalação, depois dela, depois dos testes e depois da abertura fria. São os mesmos hashes registrados na 0.2.2:

| Arquivo privado | SHA-256 |
|---|---|
| `ressonancia_save_v1.json` | `f490260e61435eafe3fd5e9f63f1c15e1ff10cbe4ecf1d6ee07faddcc5c79dcf` |
| `ressonancia_latest_report.json` | `b9386d55b9a1eeb684a69535112bc10dff55d2035203a7eafda31232313f7d61` |

Nenhum comando foi enviado à sala humana `ZF6CEIHC`. O servidor da porta 18080 continuou na versão existente e respondeu `{"status":"ok","protocolVersion":2}`. A tela do emulador foi restaurada para 828×1472, 320 e 100%, e o emulador foi encerrado.

## Limites

Pendente nesta versão:
- instalação em telefone físico e partida humana;
- avaliação humana nos celulares.

O servidor 0.2.3 não foi instalado no lugar do servidor humano: isso fica a cargo do autor, com backup das salas, conforme o [guia](LEIA-ME-INSTALACAO.md).

O balanceamento medido pelo PT3 continua como decisão pendente: 0 derrotas, e a cooperação não acelera a vitória. Ajustá-lo exige um novo ruleset. Sem hospedagem pública, IA conectada, conta, loja ou cobrança.

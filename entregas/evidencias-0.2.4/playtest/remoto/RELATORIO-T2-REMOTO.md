# RELATÓRIO T2-REMOTO: coop remoto sob 5.0-T.2 e compatibilidade entre versões

Escopo: medição em JVM. **Nada do projeto real foi alterado.** Tudo rodou em cópias de sandbox:

- `t2-remoto/new`: `android` atual (0.2.4 / T.2), sem o módulo `app`.
- `t2-remoto/v023`: backup `.work-backups/pre-t2-20261027/android` (0.2.3).
- `t2-remoto/v022`: cópia de `scratchpad/base` (0.2.2).

O HTTP é real, em `127.0.0.1`, sempre com porta efêmera (`PORT=0`: 53252, 56973, 63969, 56599). Não houve aparelho, rede móvel nem pessoa jogando. As portas 18080/18082, a sala `ZF6CEIHC`, `.tooling/remote-data` e `server/build/install` do projeto não foram tocadas. Não foram criados worktrees nem branches.

O harness PT1 recebeu só instrumentação (diff em `codigo/PlaytestHarness.instrumentacao.diff`):

- `PT_RULESET` faz o registro pedir a regra que um app antigo pediria.
- `PT_OUT` define a saída.
- Contadores novos: `flow.defeat`, `flow.heroFell`, `flow.confirmWithFallenHero`, `ack.commit.<fase>`, `flow.<ADVANCE|RETRY>.alreadyDoneOk` e `room.ruleset.*`.

A instrumentação **não altera decisões**: o harness ficou idêntico em `new` e `v023`. Os contadores `flow.*` só contam commits fora dos passos concorrentes.

## 0. Observação sobre a referência pedida

`entregas/evidencias-0.2.3/playtest/depois/remoto-summary-300.txt` tem **30 jogos** (`PT1 playtest: 30 jogos em 53s`; HTTP 10), não 300. Por isso rodei uma linha de base real de 300 jogos com o código 0.2.3, com o mesmo harness e os mesmos parâmetros (`PT_SEEDS=30 PT_HTTP_SEEDS=3`). As comparações abaixo usam essa base.

## 1. Campanhas (300 aventuras cada; 150 com caos, 50 concorrentes, 50 com fsync, 30 por HTTP)

| Métrica | 0.2.3 (T.1, servidor 0.2.3) | **0.2.4 T.2** | 0.2.4 com salas T.1 (app 0.2.3) |
|---|---|---|---|
| Desfechos | WIN 255 / abandono 45 | **WIN 245 / abandono 55** | WIN 251 / abandono 49 |
| Comandos / turnos / reinícios do servidor | 54.262 / 6.485 / 1.671 | 51.625 / 6.228 / 1.680 | 54.593 / 6.551 / 1.700 |
| Derrotas por nó (combatSummaries) | Kael 285, Encontro 11 | **Kael 276, Encontro 81** | Kael 289, Encontro 15 |
| Transições p/ DEFEAT (commits não concorrentes) | 266 | **322** | 278 |
| RETRY comitado / RETRY dos dois (2º OK sem gravar) | 277 / 59 | **333 / 83** | 285 / 78 |
| ADVANCE comitado / ADVANCE dos dois | 529 / 84 | 525 / 74 | 530 / 80 |
| Heróis Caídos / CONFIRM com herói Caído | 543 / 228 | **659 / 315** | 561 / 248 |
| ACK de resultado de derrota (commits) | 538 | **643** | 563 |
| Travamentos (DEADLOCK, NONTERMINATING, EXCEPTION) | 0 | **0** | 0 |
| Divergências entre as duas visões | 0 | **0** | 0 |
| Vazamentos (não-interferência + estrutura) | 0 em 10.856 (autoteste 490) | **0 em 10.751 (autoteste 503)** | 0 em 10.972 |
| Conservação de cartas e donos | 0 | **0** | 0 |
| Efeitos duplos (replay, histórico, revisão) | 0 | **0** | 0 |
| Reenvio idêntico após commit idempotente | 957 | **982** | 993 |
| Mesmo ID com outro conteúdo → CONFLICT | 502/502 | **485/485** | 484/484 |
| CONFLICT ou 4xx inesperado (fluxo legal ou reenvio) | 0 | **0** | 0 |
| STALE recebidos (inclui só-parceiro) | 0 | **0** | 0 |
| Determinismo (mesma seed jogada 2×) | 6/6 | **6/6** | 6/6 |
| Opções exibidas como legais e recusadas | 0 de 161.687 | **0 de 147.208** | 0 de 162.658 |
| Opções exibidas indisponíveis e aceitas (classe PT1-9, já conhecida) | 986 de 5.743 | 1.050 de 4.954 | 886 de 5.619 |
| Visão máx. / sala máx. e média / recibos máx. | 146.682 B / 446.193 e 140.346 B / 798 | **147.595 B / 363.759 e 135.665 B / 623** | 148.753 B / 451.364 e 141.330 B / 774 |
| 503 provocados pelo crash injetado | 767 (778 crashes) | 713 (727) | 736 (749) |
| Salas por ruleset | T.1 = 312 | **T.2 = 312** | T.1 = 312 |

As únicas classes de anomalia nas três execuções são `SHOWN_ILLEGAL_ACCEPTED`: a UI marca indisponível e o servidor aceita. Os casos são "carta já agendada" e "Nenhum inimigo ativo". É a classe PT1-9, que já existia, e aparece nas mesmas proporções em 0.2.3. **O T.2 não criou nenhuma classe nova.**

### O que muda com o T.2 (fluxos de derrota)

O T.2 aumenta a frequência dos fluxos de derrota. São +21% de transições para DEFEAT, +20% de RETRY, +43% de RETRY tocado pelos dois, +21% de heróis Caídos, +38% de CONFIRM com herói Caído e +20% de ACK de derrota. Todos foram exercitados **sem nenhuma falha** de protocolo:

- o segundo RETRY ou ADVANCE responde OK sem gravar;
- a barreira de ACK da derrota não trava;
- o Caído não bloqueia o CONFIRM do parceiro.

Por par de perfis, 0.2.3 → T.2:

- Pares coordenados (BOT, GREEDY, SLOW, SPAMMER, PASSER/SPAMMER): continuam 30/30, com cerca de 0,3 a 0,8 turno a mais.
- GREEDY/RANDOM: passa de 0 para 12 derrotas e de 11,9 para 15,9 turnos.
- RANDOM/PASSER: passa de 15/30 para 5/30 vitórias.
- Encontro: passa de 11 para 81 derrotas, efeito do bando com mais Vida e dano.

Isso é sinal de balanceamento vindo de bots, não de pessoas.

### T.1 no servidor novo ≈ 0.2.3

As métricas da coluna "0.2.4 com salas T.1" ficam dentro do ruído da linha de base. Comparei jogo a jogo com as mesmas seeds: o harness não é determinístico entre execuções (IDs de carta por UUID em `opaqueNewCombat`, perfis RANDOM). Por isso medi o piso de ruído reexecutando o próprio 0.2.3:

| Comparação (seeds 1001-1010, 83 jogos sem concorrência) | Idênticos em todos os campos | Mesmo desfecho |
|---|---|---|
| 0.2.3 contra 0.2.3 | 57/83 | 96/100 |
| 0.2.3 contra 0.2.4-T.1 | 58/83 | 91/100 |

A prova estrita de equivalência do T.1 é o replay byte a byte do item (a).

## 2. Compatibilidade entre versões

### (a) Sala T.1 gravada pelo servidor 0.2.3 (e 0.2.2), carregada e jogada pelo servidor novo: **31/31 OK**

As fixtures foram geradas pelos próprios servidores antigos (`fixtures-023`, `fixtures-022`):

- **A:** Kael, turno 3, com 1 ACK pendente, mais o log de todos os comandos.
- **B:** DERROTA em Kael com os 2 ACK pendentes.

Resultados (`compat-a/relatorio-a.txt`):

- **0.2.3/A:**
  - A sala foi servida como 5.0-T.1/0.2.0 e `configFor` = T.1.
  - 8 recibos antigos (CONFIRM, ACK, DRAFT…) reenviados após a troca de servidor: 8/8 sem efeito (0 saves, mesma revisão). O mesmo ID com outro conteúdo deu 8/8 → 409 CONFLICT.
  - O replay dos 26 comandos seguintes no servidor novo teve 0 erros e 0 revisões divergentes.
  - **O arquivo final da sala ficou byte a byte igual** ao que o servidor 0.2.3 gravou (99.353 B). A aventura terminou sob T.1.
- **0.2.3/B:**
  - 4 recibos reenviados: 4/4 idempotentes e 4/4 CONFLICT com conteúdo alterado.
  - ACK da derrota pelos dois. RETRY dos dois: 1 commit, e o segundo (com contexto antigo) responde OK sem gravar.
  - O turno 1 da nova tentativa ficou **igual ao motor com T.1** e diferente do motor com T.2.
  - Jogada até o ENCERRAMENTO sob T.1 (Kael D10 e depois V6, 72/39).
- **0.2.2 (recibos legados sem digest/revisão):** mesmo resultado. Os reenvios legados são idempotentes e dão CONFLICT com conteúdo alterado. Aventura, histórico, resultado e revisão finais são iguais aos do servidor 0.2.2; só o formato dos recibos novos difere. O B também chegou ao fim sob T.1.

### (b) App 0.2.3 (classes do backup) ↔ servidor novo (processo real): **OK**

Detalhes em `compat-b/app-0.2.3-servidor-novo.txt`.

- O app 0.2.3 envia `5.0-T.1/0.2.0` e cria uma sala T.1. O reenvio do create devolve a mesma sala, e o join é idempotente.
- A sala foi jogada até o ENCERRAMENTO pela visão do app (perfil guloso, sem estado do servidor):
  - 87 comandos, 0 erros, 0 STALE e só T.1 visto (lobo 35 de Vida, mordida 8).
  - 23 esperas por 429: o `main` real limita a 240 pedidos/min por IP e os dois "celulares" estavam no mesmo IP.
- Sala T.2 criada por um app 0.2.4:
  - O app 0.2.3 tenta a vaga e recebe **409 VERSION** "Esta sala usa as regras 5.0-T.2 e este aplicativo pede 5.0-T.1. Os dois aparelhos precisam da mesma versão do aplicativo: atualize o mais antigo ou crie uma sala nova." O reenvio dá a mesma resposta.
  - **A vaga continua livre** (`partnerJoined=false`), e um app 0.2.4 a ocupa em seguida (200). Depois disso, o 0.2.3 recebe 409 ROOM_FULL.
- O que o app 0.2.3 mostra, por leitura de código (não executado em aparelho):
  - No caminho de registro, `RemoteViewModel.kt:200` (v023) põe `e.message` na mensagem, ou seja, o texto do servidor acima.
  - No caminho de falha de polling, `RemoteConnectionFeedback.kt:22` (v023) mostra o texto fixo "Atualize os dois aplicativos para a mesma versão do servidor."

### (c) App 0.2.2 ↔ servidor novo: **810/810**

Método 810/810 repetido com visões geradas pelo servidor novo (`compat-c/decode-0.2.2.txt`):

| Conjunto | Decodificadas com classes 0.2.2 (JSON estrito) | Aceitas pela checagem do cliente 0.2.2 |
|---|---|---|
| Salas T.1, recorte legado (sem cabeçalho) | **810/810** | **810/810** |
| Salas T.2, recorte legado | 860/860 | 0/860 (regras T.2; o 0.2.2 nem consegue entrar nelas) |
| Controle: visão completa, nível 3 | 112/810 | 112/810 (falha em `resolvedRank`: prova que o recorte é necessário e está ativo) |

Ao vivo, contra o processo do servidor novo (`compat-b/app-0.2.2-servidor-novo.txt`):

- O app 0.2.2 cria uma sala T.1, entra e joga até o fim: 87 comandos, 0 erros, 0 STALE.
- Na vaga de uma sala T.2: 409 VERSION, a vaga fica livre, e depois ROOM_FULL.
- O driver da cópia 0.2.2 mira o Véu no próprio herói, porque o 0.2.2 não tem `allyTargetHeroIds`.

### (d) App novo ↔ servidor 0.2.3 (backup, processo real): **OK**

Detalhes em `compat-d/`.

- A sala T.1 foi criada e jogada por dois apps 0.2.3 até Kael, turno 2, e depois assumida pelas classes 0.2.4 com os mesmos tokens. A visão decodifica (T.1 aceito) e a sala foi **jogada até o ENCERRAMENTO**: 60 comandos, 0 erros, 0 STALE, só T.1 visto.
- App 0.2.4 cria sala no servidor 0.2.3: o servidor responde `409 VERSION "Versão incompatível. Atualize os dois aplicativos."`. O `versionDetail` (cópia literal) mostra **"O servidor do computador é de uma versão anterior e não aceita as regras deste aplicativo. Atualize o servidor do computador para a mesma versão do aplicativo e tente novamente."**
- App 0.2.4 tenta a vaga livre de uma sala T.1 no servidor 0.2.3: mesma resposta e mesmo texto.
- Informativo: um assento já ocupado que reenvia join com registro T.2 no servidor 0.2.3 recebe 409. O app 0.2.4 não faz isso depois de registrado (`RemoteViewModel.kt:164`), então a sala humana continua jogável.

### (e) Diretório de dados misto: **nada derruba o servidor**

O conteúdo está em `compat-e/`: original em `data-original/`, depois das subidas em `data/`, com logs e sondas.

Na 1ª e na 2ª subida do processo real:

| Caso | Resposta |
|---|---|
| T.1 do 0.2.3 (meio de Kael), T.1 do 0.2.3 em DEFEAT, T.1 do 0.2.2 com recibos legados | 200, servidas sob T.1 |
| T.2 do 0.2.4 | 200 |
| `5.0-T.9`, conteúdo `0.9.9`, `5.0-B.3/0.1.0` | 410 ROOM_UNAVAILABLE ("criada com outra versão das regras"). O arquivo fica intacto em disco |
| JSON truncado, arquivo vazio, `{}`, binário, diretório com nome de sala, `.invalid` pré-existente | 410 ("arquivo danificado"). Movidos para `.invalid`, e o código continua reservado |
| `minusculo.json`, `room-*.tmp`, `LEIAME.txt` | Ignorados |
| Criar sala nova T.2 e T.1 | 200, com códigos novos |
| Criar sala `5.0-T.9` | 409 VERSION "Este servidor não conhece as regras 5.0-T.9… Atualize o servidor do computador." |

Na 2ª subida, os arquivos já em quarentena continuam com 410 e o servidor sobe normalmente: 0 diferenças nas duas subidas.

## 3. Achados

Nenhum achado crítico, alto ou médio ligado ao T.2.

**T2R-1 · baixo · pré-existente (0.2.3): cópia de arquivo com o código de outra sala causa rollback no reinício**

- Reprodutor: `codigo/src/new/T2DuplicateCodeReproTest.kt` (passa, imprime `revision before restart=2 after=1 ownVote=null`). Também reproduzido no processo real: a sala `BKJEMZUA` votada (rev 2) voltou a rev 1 na 2ª subida por causa de `ZZDUPLIC.json`.
- Causa: `RoomStore.loadReport` (`server/.../RoomService.kt:73-78`) aceita qualquer `[A-Z2-7]{8}.json` sem comparar o nome com `StoredRoom.code`. No `init` (`RoomService.kt:124-126`), `rooms[it.code] = it` sobrescreve em ordem alfabética, e a cópia velha vence. Os commits seguintes gravam em `<code>.json`, e a cópia continua ali para o próximo reinício.
- Gatilho: só um arquivo manual nomeado como sala (ex.: backup renomeado). Isso não ocorre no fluxo normal.
- Sugestão: colocar em quarentena o arquivo cujo `code` difere do nome, ou recusar códigos duplicados.

**T2R-2 · baixo · UX: conselho da recusa de vaga às vezes não resolve**

- `RoomService.kt:171-173` diz "atualize o mais antigo ou crie uma sala nova". Quando um app 0.2.4 tenta a vaga de uma sala T.1 criada por um 0.2.3, atualizar o aparelho antigo não ajuda: a sala continua T.1 e todo 0.2.4 pede T.2. Só "crie uma sala nova" resolve.
- Do mesmo jeito, no servidor 0.2.3 o app 0.2.4 manda "Atualize o servidor do computador" também para o join numa sala T.1. Depois de atualizar o servidor, o join continua recusado, agora pela mensagem nova.
- Sugestão: para quem pede regra mais nova que a da sala, recomendar só "crie uma sala nova".

**T2R-3 · informativo · o app 0.2.4 pode criar sala T.1**

- Uma sessão gravada pelo 0.2.3 e ainda não registrada (create ou join pendente) mantém o `registration` com `5.0-T.1`. `RemoteViewModel.kt:39-40` só atualiza `protocolVersion`.
- Depois de atualizar o app, esse pedido pendente cria ou entra numa sala T.1. É coerente: o cliente aceita T.1 e a sala termina sob T.1. Mas a sala nasce T.1 num app 0.2.4.
- Análise estática; não executado em aparelho.

**T2R-4 · informativo:** referência `remoto-summary-300.txt` com 30 jogos (seção 0).

**Já conhecido, sem mudança:** `SHOWN_ILLEGAL_ACCEPTED` (PT1-9), de 886 a 1.050 casos por campanha, com proporção igual em 0.2.3.

## 4. Como reproduzir (Git Bash)

```
source <scratchpad>/gradle-env.sh; T=<scratchpad>/t2-remoto
cd $T/new  && PT_SEEDS=30 PT_HTTP_SEEDS=3 PT_OUT=$T/out/campanha-t2-300 ./gradlew --offline :server:test --tests '*PlaytestCampaignTest' --rerun
cd $T/new  && PT_RULESET=5.0-T.1 PT_SEEDS=30 PT_HTTP_SEEDS=3 PT_OUT=$T/out/campanha-t1-servidor-novo-300 ./gradlew --offline :server:test --tests '*PlaytestCampaignTest' --rerun
cd $T/v023 && PT_SEEDS=30 PT_HTTP_SEEDS=3 PT_OUT=$T/out/baseline-023-300 ./gradlew --offline :server:test --tests '*PlaytestCampaignTest' --rerun
cd $T/v023 && T2_OUT=$T/out T2_VER=023 ./gradlew --offline :server:test --tests '*T2ExportRoomTest' --rerun   # idem v022 com T2_VER=022
cd $T/new  && T2_OUT=$T/out ./gradlew --offline :server:test --tests '*T2ImportRoomTest' --tests '*T2DumpViewsTest' --rerun
cd $T/v022 && T2_OUT=$T/out ./gradlew --offline :server:test --tests '*T2OldDecodeTest' --rerun
# processos: java -cp "$T/run/server-024/lib/*" br.com.ressonancia.server.RemoteServerKt (ROOM_DATA_DIR, PORT=0); idem server-023
# (b)/(c) T2_MODE=play T2_URL=... em v023/v022 (T2OldAppClientTest); (d) T2_MODE=seed em v023 contra o 0.2.3, depois T2_MODE=newapp em new (T2NewAppOldServerTest)
# (e) T2MixedDirPrepTest em new; subir o servidor novo em out/compat-e/data; python -I codigo/check_mixed.py URL out/compat-e/manifest.csv out/compat-e/data rótulo
python -I codigo/compare.py $T/out
```

## 5. Limites

- Tudo roda em JVM. O HTTP é real, mas local.
- Os perfis "humanos" são heurísticos. O BOT usa o estado autoritativo do servidor.
- A UI Android não foi executada: as mensagens do app vêm de cópia literal de `versionDetail` (0.2.4) e de leitura de código (0.2.3).
- Os textos de UI do app 0.2.2 não foram verificados: o sandbox 0.2.2 não tem o módulo `app`.

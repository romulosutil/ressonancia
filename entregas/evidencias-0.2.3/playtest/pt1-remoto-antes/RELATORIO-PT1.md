# RELATÓRIO PT1: playtest coop remoto (RoomService, protocolo 2)

Escopo: código de produção **não** foi alterado. Os testes são novos e ficam em
`server/src/test/kotlin/br/com/ressonancia/server/playtest/`:

- `PlaytestHarness.kt` tem os clientes simulados, os perfis, a injeção de falhas e os invariantes.
- `PlaytestCampaignTest.kt` roda a campanha de muitas partidas e grava `server/build/playtest/summary.txt` e `games.csv`.
- `PlaytestFindingsTest.kt` traz um reprodutor mínimo por achado e grava `server/build/playtest/findings.txt`.
- As saídas da última execução estão copiadas em `playtest-out/`.

Comandos (Git Bash):
```
source <scratchpad>/gradle-env.sh && cd <scratchpad>/pt1
PT_SEEDS=30 PT_HTTP_SEEDS=3 ./gradlew --offline :server:test --tests 'br.com.ressonancia.server.playtest.PlaytestCampaignTest' --rerun
./gradlew --offline :server:test --tests 'br.com.ressonancia.server.playtest.PlaytestFindingsTest' --rerun
```

## 1. Resumo numérico (execução real, 275 s)

| Métrica | Valor |
|---|---|
| Aventuras completas jogadas | **300**: 30 seeds × 10 pares de perfis, mais 6 pares extras de determinismo |
| Transporte | 270 em processo e **30 por HTTP real** (`RemoteServer` + `RemoteHttpClient`) |
| Modos | 150 com caos (falhas injetadas), 50 com passos concorrentes em 2 threads e 50 com fsync real |
| Desfecho | **256 vitórias** (arco completo até ENCERRAMENTO) e 44 abandonos por limite de >6 tentativas (todos com perfil RANDOM). Nenhum DEADLOCK, NONTERMINATING ou EXCEPTION |
| Rotas e fogueira escolhidas | VILA 151 / RASTROS 149; Preparar Ponte 158 / Descansar 142 |
| Comandos enviados | 62.955. Reenvios: 9.926 (reenvio idêntico após resposta perdida, 503 ou rebase) |
| Turnos resolvidos | 6.049 turnos e 108 descartes obrigatórios |
| Fluxo | 543 ADVANCE, 282 RETRY e 296 derrotas (285 em Kael, 11 no Encontro) |
| GET de visão | 97.569 |
| Reinícios de servidor (novo `RoomService` sobre o mesmo store) | 1.678. Por etapa: VOTE 150, DRAFT 150, CONFIRM 150, ACK 150, ADVANCE 147, RETRY 29, DISCARD 24; após gravar e antes da resposta: 425; aleatórios: 453 |
| Falhas injetadas | 801 crashes antes do commit (save falha → 503) e 862 respostas perdidas após o commit |
| Reenvio com mesmo ID | 857 reenvios após commit **idempotentes** (0 saves extras, mesma revisão). 524 sondas "mesmo ID, outro conteúdo" → 524× 409 CONFLICT |
| Rejeições por código (todas esperadas) | STALE 409: DRAFT 4.416 (18,2%), ACK 2.384 (17,8%), CONFIRM 1.660 (12,8%), VOTE 256, ADVANCE 85, RETRY 73. UNAVAILABLE 503: 708 (todos provocados pelo crash injetado). **0 rejeições 4xx inesperadas** em fluxo legal |
| Privacidade | 13.537 checagens de não-interferência (plano do parceiro, abilities ocultas de ataque do parceiro, os dois montes e o RNG alterados → projeção byte a byte igual). **0 vazamentos**. Autoteste do detector: 633/633 |
| Divergência entre visões | Checagem cruzada em cada GET (estado público, mão pública × mão real, voto, ACK, playback): **0** |
| Conservação de cartas | Checagem a cada commit (24 IDs distintos, 12 por dono, piles só do dono, identidade id→(dono, ability) estável na tentativa): **0 violações** |
| Efeito duplo | resultIds únicos, revisão +1 por commit, histórico +≤1: **0** |
| Ações exibidas × servidor | **192.100** opções exibidas como legais validadas (`validatePlan`): **0 recusadas**. 6.711 opções exibidas como indisponíveis: **69 aceitas** (PT1-9) |
| Bot | 3.018 planos do BotPlanner enviados, 0 recusados |
| Determinismo (mesma seed jogada 2×, BOT/BOT) | 6/6 idênticos |
| Tamanhos | Visão até **142.695 B** por GET. Arquivo da sala até 712.517 B, reescrito com fsync a cada comando. Máximo de 768 recibos |

Perfis: BOT (BotPlanner do próprio herói), GREEDY (escolhe pelo dano previsto nas `cardEvaluations` e envia um DRAFT por toque), RANDOM (edições aleatórias entre as opções exibidas), PASSER (35% dos turnos com plano vazio), SLOW (períodos AFK de 40 a 240 ticks) e SPAMMER (um DRAFT por slot, mais DRAFTs repetidos). O cliente imita o `RemoteViewModel`: guarda a visão e usa revisão antiga, reenvia o pendente com o mesmo ID e faz rebase de STALE (≤2) conforme `RemoteRecovery.canRetry`.

## 2. Achados

Nenhum achado crítico ou alto. Nenhum travamento, exceção, divergência, vazamento, violação de conservação ou efeito duplo foi observado nas 300 partidas.

### Confirmados por execução

**PT1-7 · médio · UX/desempenho: a revisão global faz um rascunho privado do parceiro invalidar meu comando**
- Reprodução: `PlaytestFindingsTest.pt1_7_partnerPrivateDraftMakesMyConfirmStale`. Ilsa guarda a visão, Rhen envia um DRAFT e o CONFIRM de Ilsa recebe STALE. Repetido 3×.
- Evidência: `STALE recebidos por Ilsa: 3/3; única diferença na visão de Ilsa: [$.revision: 3 != 6]`. Na campanha, 18% dos DRAFT, 13% dos CONFIRM e 18% dos ACK receberam STALE. 254 DRAFT e 98 CONFIRM esgotaram os 2 rebases automáticos e a pessoa veria "Sala atualizada. Revise seu plano…".
- Causa: `RoomService.kt:130` exige `expectedRevision == room.revision` para qualquer comando, e `:133` incrementa a revisão até em DRAFT privado.
- Sugestão: validar DRAFT/CONFIRM/VOTE/ACK só por `context` mais o estado do próprio assento, ou usar uma revisão por assento. Manter a revisão global apenas para ADVANCE/RETRY/DISCARD.

**PT1-2 · médio · UX/desempenho: cada poll devolve a projeção inteira (~100 KB em Kael), mesmo sem mudança**
- Reprodução: `pt1_2_pollReturnsFullPayloadEvenWithoutChanges`.
- Evidência: em Kael no turno 4, o total é 100.817 B, com `playback` 69.369 B, `combat.cardEvaluations` 17.562 B e `history` 3.290 B. Dois GET seguidos dão a mesma resposta. Com a cadência do app (`RemoteRoomScreen.kt:42`, 1,5 s) são ~3,9 MiB/min por aparelho. A sala chega a 712 KB e é regravada com fsync a cada DRAFT.
- Causa: `RoomService.project` (`:265-300`) sempre inclui `playback` (`:298`), mesmo depois dos dois ACK. Não há GET condicional. `StoredRoom.receipts` guarda o plano completo de cada DRAFT (`:39`, `:134`).
- Sugestão: `GET ?since=<revision>` → 304. Omitir `playback` quando `ownResultAck` (ou servi-lo em endpoint próprio). Guardar nos recibos só o hash do comando.

**PT1-5 · médio · UX/GDD: sem reinício no meio da luta e sem "Recomeçar a aventura" no remoto**
- Reprodução: `pt1_5_noMidFightRestartRemotely`. RETRY em PLANNING retorna `409 CONFLICT: Repetição disponível apenas após derrota.`
- O GDD §10 diz que reiniciar é sempre possível, inclusive durante uma luta, e oferece "Recomeçar a aventura". No remoto, uma dupla perdida (RANDOM: lutas de Kael de até 17 turnos) precisa jogar até cair.
- Causa: `RoomService.kt:191-193`. O protocolo não tem comando de reinício.
- Sugestão: RETRY/RESTART com consentimento dos dois assentos, em qualquer fase.

**PT1-3 · médio · bug (disponibilidade): um arquivo de sala incompatível ou ilegível impede o servidor de iniciar**
- Reprodução: `pt1_3_oneBadRoomFileBricksAllRooms`. Uma sala com `rulesetVersion` antigo gera `RoomException: Sala salva usa regras incompatíveis.` no construtor. Um JSON truncado gera `JsonDecodingException`. Todas as salas boas ficam inacessíveis.
- Causa: `RoomService.kt:69-76` e `RoomStore.loadAll` `:49-52`. Uma futura troca de ruleset derruba o servidor inteiro.
- Sugestão: carregar sala por sala e colocar em quarentena (marcar ilegível ou incompatível), respondendo 409 VERSION só para aquela sala.

**PT1-1 · baixo · UX: o descarte obrigatório gera um "resultado" vazio que bloqueia os dois**
- Reprodução: `pt1_1_excessDiscardResultIsBlankButBlocksBothPlayers`.
- Evidência: `result.lines=[]`, `awaitingResultAck(Ilsa)=true`. Se Ilsa planejar, recebe `409 CONFLICT A dupla precisa concluir a leitura do resultado.` São 108 descartes na campanha, cada um com uma barreira extra.
- Causa: `RoomService.kt:185` → `withResult` (`:235-246`) não mapeia `CardDiscarded`.
- Sugestão: não exigir ACK para descarte sem linhas públicas, ou gerar a linha "Rhen descartou 1 carta".

**PT1-6 · baixo · UX: os dois tocam "Continuar" ou "Repetir" e o segundo recebe STALE com mensagem errada**
- Reprodução: `pt1_6_bothPressAdvanceSecondGetsStale`. A segunda pessoa recebe `409 STALE: A etapa mudou.` e o app mostra "Revise seu plano e envie novamente" (`RemoteViewModel.syncRoom`). Na campanha: 85 ADVANCE e 73 RETRY.
- Sugestão: tratar ADVANCE/RETRY já aplicados como sucesso idempotente pela etapa.

**PT1-9 · baixo · bug (validação): o servidor aceita opções que a UI marca como indisponíveis**
- 69 de 6.711 casos em 5 classes: mover (grátis ou pago) uma carta já agendada; Elo com Rhen Caído; Elo Prata/Ouro sem alvo elegível.
- Reprodução: `pt1_9_serverAcceptsOptionsTheUiMarksUnavailable`. Exemplos: "Ilsa: O herói alvo estava Caído. A carta foi descartada…" e "Rhen: A carta marcada saiu da mão. 1 ação foi gasta."
- Só um cliente modificado chega aí. O efeito é autoprejuízo, ou ciclar uma carta Elo inútil.
- Causa: `RoomService.validatePlan` `:199-231` é mais fraco que `PlanAssistanceRules.evaluateCardOptions` (`TurnPlaybackAndAssistanceRules.kt:357-368`, `:435-449`).
- Sugestão: uma única função de legalidade usada pela UI e pelo servidor.

**PT1-4 · baixo · UX: a capacidade de 100 salas é permanente e chega como 503**
- Reprodução: `pt1_4_capacityIs503AndFinishedRoomsAreNeverReleased`. A 101ª sala recebe `503 CAPACITY`.
- O app trata ≥500 como transitório ("O servidor precisa de um momento…") e tenta de novo para sempre (`RemoteConnectionFeedback.kt:23-24`). O limite em si está documentado.
- Sugestão: 409/507 com mensagem explícita e expiração de salas encerradas.

**PT1-8 · baixo · privacidade: oráculo de código de sala**
- Reprodução: `pt1_8_roomCodeExistenceOracle`. Sem credencial válida, a sala existente responde 401 e a inexistente 404 (`RoomService.view` `:114-116` busca a sala antes de autenticar). O risco é baixo (40 bits e limite de taxa).

**PT1-10 · baixo · bug cosmético: o voto do Portão permanece durante Kael**
- Na visão, `ownVote=opt_iniciar_kael` e `partnerVoted=true` durante o combate (verificado em `pt1_2`).
- Causa: `AdventureEngine.kt:431-447` (EFFECT_INICIAR_KAEL) não zera `duoVoteState`, ao contrário dos outros efeitos (`:366`, `:391`, `:407`, `:424`).

**PT1-11 · médio · balanceamento (T): pressão baixa para dupla competente e luta sem saída para dupla desorganizada**
- Pares coordenados (BOT, GREEDY, SPAMMER, SLOW; 180 jogos): **0 derrotas**. Encontro em 1,8 turno, terminando com 80/57 de Vida. Kael em 5,7 turnos, terminando com 72/53 de 80/60.
- RANDOM/RANDOM: 0/30 Kael, com 180 derrotas. RANDOM/PASSER: 16/30.
- Os dados vêm de bots, não de pessoas. Servem só como sinal para o T do GDD.

### Suspeitas (análise estática, não reproduzidas)

- **S1:** `RemoteServer.kt:52-54` converte qualquer exceção em `503 UNAVAILABLE "Não foi possível confirmar a gravação"`. Um bug de motor num comando específico faria o app reenviar o mesmo pendente indefinidamente, travando aquele aparelho. Nenhuma exceção ocorreu em 62.955 comandos.
- **S2:** AFK. Não há timeout nem substituição: a cada turno há duas barreiras (CONFIRM e ACK). Os 60 jogos com SLOW terminaram, mas o parceiro fica sem ação durante a ausência. É uma decisão de design; sugere-se ACK automático após o tempo de reprodução.
- **S3:** atrás de proxy, o limite de 240/min por IP vale para todas as salas. Com 3 salas em polling de 1,5 s, ele satura. Está documentado em `docs/multiplayer-remoto-0.2.0.md`.

## 3. Limites desta verificação

- Tudo roda em JVM sobre o mesmo servidor do projeto (cópia em sandbox). O HTTP é real em localhost. Não houve celular, rede móvel nem pessoa jogando.
- O perfil BOT usa o estado autoritativo do servidor como entrada do `BotPlanner`, que por contrato ignora os segredos do parceiro.
- Os perfis "humanos" são heurísticos.

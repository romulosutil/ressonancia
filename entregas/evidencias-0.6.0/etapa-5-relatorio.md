# Etapa 5 da 0.6.0: relatório final

03/11/2026. Contrato: [etapa-5-cartas-de-volteria.md](../../docs/prompts-0.6.0/etapa-5-cartas-de-volteria.md). O trabalho seguiu esta ordem:

1. o contrato, revisado antes da implementação pelo especialista de game design (`.claude/agents/game-designer.md`);
2. seis passos feitos por trabalhadores em sequência, cada um com a bateria completa do README verde e os goldens conferidos pelo orquestrador;
3. uma auditoria independente, só de leitura;
4. a correção do único achado de código.

Backup do estado de entrada: `.work-backups/pre-etapa5-volteria-20261103/`.

**Resumo.**
- Voltéria ganhou o primeiro lote de técnicas: 6 cartas de Rhen, 6 de Ilsa e a Ponte Alvorada Dupla.
- As cartas estão no catálogo com preço, mas **fora da loja**. Elas chegam emprestadas na jornada de Voltéria: cada luta vencida, menos a final, deixa cada herói escolher 1 de 2 técnicas, e a oficina empresta a Alvorada.
- O motor ganhou quatro ops: Sincronia, golpe adiado, redução de Carga em carta e bônus no próprio próximo Ataque.
- O orçamento de Voltéria fecha em r = 0,298.
- O crédito retroativo do piloto está pronto, mas só age quando a era passar a pagar.
- Os testes rodaram na JVM e o APK `0.6.0-dev.5` foi compilado.
- **Não houve teste em aparelho** (§7).

## 1. Decisões do autor fechadas nesta etapa (03/11/2026)

| Id | Decisão |
|---|---|
| D5.a | A Sentença em Contagem entra, com uma OP-3 simples: uma marca no inimigo que detona no fim do turno. Não é a zona `pending` da 0.7. |
| D5.b | Sem venda até a Etapa 9. As cartas ficam no catálogo, com preço, e chegam por empréstimo em Voltéria. A era continua sem Diamantes. |
| D6 | Luta empresta carta: cada herói escolhe 1 de 2 técnicas de Voltéria depois de cada luta vencida que não seja a final. |
| D5 (roadmap) | As descobertas do piloto pagam uma vez quando a era virar pagante. |

## 2. Revisão de game design antes da implementação

Um trabalhador com o papel de `game-designer` leu o contrato, as fontes e o código. Aplicamos o que ele achou:

- **Cinco cartas eram dominadas** pelo seu `alternativeTo` no J.2, porque a cartas-mundos §4.2 tinha sido escrita contra o Elo e a Postura antigos.
  - Os números novos (T, a validar na Etapa 9) estão na B5.2a do contrato e na §4.2, com a nota "ajuste Etapa 5": Colmeia Ouro, Gaiola, Fio Condutor e Último Compasso.
  - A Ignição Prata continua igual ao Elo Prata; só o texto da troca foi corrigido.
  - Um teste de catálogo agora falha se um rank novo for dominado componente a componente.
- **C contava o desconto da primeira compra duas vezes.** O desconto é do perfil e já está no C do Presente. Agora C = 13 × 40 = 520.
- **Uma chave de eco podia ser paga duas vezes.** Isso acontecia se o crédito não gravasse `redeemedAchievementKeys`. O crédito passou a usar o mesmo resgate da luta.
- **O bot não usaria a carta emprestada.** Agora ele a põe no deck no lugar do `alternativeTo`.
- **Regras soltas, agora fechadas:** o que conta como "atingiu" na Sincronia, quais bônus o golpe adiado congela, a ordem da Gaiola (dano, Atordoar, corte de Carga), o rótulo próprio da Fornalha e a Postura repetida, que vale o máximo e não a soma.
- **"Calibrar a Ponte" em Voltéria perdeu a cura** e ganhou a Alvorada. Com a cura, ela dominaria o Mercado Cinza.

## 3. Arquivos

**Motor, novos:** `rules/DelayedStrikeRules.kt` (golpe adiado).

**Motor, alterados:**
- `model/`: `IdsAndEnums.kt` (13 IDs), `CombatModels.kt` (`selfNextAttackBonusFixed`, `syncTracking`, `partnerHitsThisTurn`, `delayedStrikes`, todos NEVER), `JourneyModels.kt` (`POST_FIGHT_LOAN_PICK`, `pendingPostFightLoans`, `loanedBridges`), `EventsAndResults.kt` (`DelayedStrikeMarked`, `DelayedStrikeDetonated`).
- `content/`: `RulesetCatalogue.kt` (13 cartas; campos `syncBonusFixed`, `bossChargeReduction`, `selfNextAttackBonusFixed`, `delayedDamage`, `delayedAppliesShatter`, `eraId`, `bridgePair`), `CollectionCatalogue.kt` (valores por era), `AchievementCatalogue.kt` (`eraCards`, `eraCardCost`, eco a 5, marcas de visita do Presente), `EraCatalogue.kt` (`EraPayability` injetável, `postFightLoans`), `Journey.kt` (`LoanBridge`, Calibrar de Voltéria, `offerPostFightLoans`), `DeckRules.kt`, `Synergy.kt`.
- `rules/`: `effects/EffectOp.kt` (4 ops novas, nenhuma alterada), `effects/LegacyCardCompiler.kt`, `effects/EffectInterpreter.kt`, `DamageAndEffectsRules.kt` (`reduceBossCharge` extraída do Supremo, Sincronia), `GameEngine.kt`, `PlanAssistanceRules.kt`, `CardPlayTargets.kt`, `ContextualHelpAndAssistanceModels.kt` (`syncDamage`, `delayedDamage`), `TurnPlaybackBuilder.kt`.
- `collection/PlayerCollection.kt` (`redeemKey`/`redeemKeys`).
- `adventure/`: `JourneyDirector.kt`, `AdventureEngine.kt`.
- `bot/BotPlanner.kt` (`otherEraBranchOf`).

**App, novos:** `ui/PostFightLoanScreen.kt`, `ui/VolteriaCombatTexts.kt`.

**App, alterados:**
- jornada e coleção: `JourneyScreens.kt`, `JourneyCombatExtras.kt`, `JourneyNarration.kt`, `DeckSelectionScreen.kt`, `CollectionScreen.kt`;
- ViewModel e economia: `RessonanciaViewModel.kt`, `economy/ProfileEconomy.kt`;
- combate: `CombatDecisionDialogs.kt`, `CombatTouchDrag.kt`, `CombatPresentation.kt`, `BattlefieldStage.kt`, `EnemyStaging.kt`, `CombatPlaybackAndHelpComponents.kt`;
- visual: `EnemyImmersion.kt`, `EnemySceneVisuals.kt`, `WorldVisualAssets.kt`;
- remoto: `RemoteJourney.kt`, `RemoteJourneyScreens.kt`;
- `build.gradle.kts` (versionCode 40, versionName `0.6.0-dev.5`).

**Servidor:** `LegacyViewCompat.kt` (13 `ENUM_FALLBACKS`, eventos novos) e `LegacyViewCompatTest.kt`. Protocolo e regras do servidor não mudaram.

**Testes novos:**
- core: `VolteriaCardsTest` (23), `SentencaEmContagemTest` (19, com a correção da auditoria), `VolteriaBotTest` (5), `VolteriaLoansAndEconomyTest` (14);
- app: `VolteriaLoansAndCreditViewModelTest` (12), `VolteriaCombatTextsTest` (6) e o instrumentado `VolteriaLoanAndMarkTest`, só compilado.

**Docs:** `docs/cartas-mundos-0.6.md` §4.2 (ajustes da B5.2a) e §4.3 (sinergias que citavam cartas de Teo e Maia, com a frase original mantida como nota "0.8").

## 4. As 13 cartas (todas `eraId = futuro_volteria`, fora da loja)

| Carta | Dono · tipo · raridade | Bronze | Prata | Ouro | `alternativeTo` |
|---|---|---|---|---|---|
| Canhão de Forja | Rhen · Ataque · Rara | 6 | 12 | remove Guarda; 32 | Impacto do Alvorecer |
| Núcleo Giratório | Rhen · Ataque · Comum | remove Guarda; 8 | remove Guarda; 12, Chamuscar 1 | remove Guarda; 18, Chamuscar 2 | Impacto do Alvorecer |
| Queda da Bigorna | Rhen · Ataque · Comum | 10, Chamuscar 1 | 12, onda 4, Chamuscar 1 | 16, onda 8, Chamuscar 2 | Investida Rubra |
| Martelo do Colosso | Rhen · Ataque · Assinatura | 5 em todos; 3 de Guarda em si | 8 em todos; 5 em si | 13 em todos; 8 em cada herói | Investida Rubra |
| Fornalha Azul | Rhen · Postura · Assinatura | 10%; próximo Ataque +4 | 20%; +6 | 20%, imune; +8 | Postura do Leão |
| Último Compasso | Rhen · Postura · Rara | Provocar; contra-ataque 6 | Provocar; contra 15 | Provocar; 15%; contra 22 | Postura do Leão |
| Gaiola de Prismas | Ilsa · Controle · Rara | 5; corta 1 de Carga | 6, Atordoar; corta 1 | 8, Atordoar; corta 2 | Prisão de Cristal |
| Sentença em Contagem | Ilsa · Controle · Assinatura | 10 no fim do turno | 15 no fim do turno, Estilhaçar | 22 no fim do turno, Estilhaçar | Prisão de Cristal |
| Fio Condutor | Ilsa · Inspiração · Comum | Rhen +10 | +12; 4 de Guarda a Rhen | +14; 6 de Guarda a Rhen | Elo de Inspiração |
| Ignição Compartilhada | Ilsa · Inspiração · Rara | promove 1 Bronze de Rhen | promove 1 (até Ouro) | promove 1; Rhen +4 | Elo de Inspiração |
| Colmeia de Luz | Ilsa · Guarda · Comum | 5 a cada herói | 8 a cada | 14 a cada | Véu Espelhado |
| Espelho Reverso | Ilsa · Guarda · Rara | 4 de Guarda; devolve 5 | 6; devolve 8 | 8; devolve 12 | Véu Espelhado |
| Alvorada Dupla | Ponte · Assinatura | 7; Sincronia +5 | 12; Sincronia +6 | 19, Estilhaçar; Sincronia +8 | Ponte Flamejante |

**Exceção à regra de não dominância:** o Canhão de Forja Bronze e Prata perde para o Impacto. É o "carregar é fundir" da cartas-mundos §4.2: a carta só se paga no Ouro. O teste guarda essa exceção numa lista exata. O autor pode ajustar os números na Etapa 9.

## 5. Decisões B novas (tomadas na implementação)

| Decisão | Motivo |
|---|---|
| A Sincronia vale só no `Damage` da carta, não na onda | Assim o bônus fixo não se multiplica pelos alvos da onda |
| A Fornalha ganhou a tag de sinergia `BUFFS_OWN_ATTACK` | Nenhuma tag existente servia para uma Postura |
| A detonação é o passo "0" de `processEndOfTurnBeforeExcessCheck`. Na vitória, a função retorna ali | Mesmo comportamento de qualquer vitória antes do passo 7 |
| Ordem das marcas: um contador do turno que só cresce (correção da auditoria) | Antes, "marcas vivas + 1" podia repetir um número quando um inimigo marcado morria |
| O Enfraquecer do atacante também congela ao jogar (hoje é sempre 0) | Fecha a conta do atacante numa fonte só |
| `computeHeroHitAgainstEnemy` foi dividida em helpers, na mesma ordem de rótulos | Para a soma do atacante ter uma fonte só; os goldens provam que nada mudou |
| Bot: as cartas de outra era entram no ramo do `alternativeTo` (`otherEraBranchOf`), e as do Presente seguem como antes | Generalizar direto por `alternativeTo` mudaria a Geada Protetora, que hoje fica fora da defesa |
| Bot: a Sentença ganhou uma prioridade 7b, no inimigo de menor Vida, quando não há golpe imediato | Sem ela a carta ficava presa na mão |
| No solo, o bot escolhe o empréstimo na hora, sem passo pendente | O passo pendente só existe para quem joga |
| Na dupla, `duoVoteState.currentVoter` é o herói da vez durante o empréstimo | Cada um confirma o seu, sem voto |
| A oferta exclui as cartas possuídas, as emprestadas e as que estão fora do `journeyAbilities` | A mesma regra do empréstimo que já existia |
| A prévia da luta em Voltéria ganha "· Prêmio da luta: cada herói escolhe uma técnica de Voltéria emprestada até o fim da jornada" | O jogador precisa ver o que a luta vale antes de escolher a rota |
| `redeemKey` recusa chave avulsa (kind null); o motivo da linha é `{kind}·codex` | As avulsas seguem pelo caminho que já existia no app |
| **B5.11a:** o texto "Só a loja a torna sua para sempre." do empréstimo comum continua em Voltéria | Ali ele oferece cartas do Presente que estão à venda, e a frase de Voltéria seria falsa. A frase de Voltéria aparece onde as técnicas de Voltéria aparecem |
| Status `PAID_BY_CODEX` na tela de descoberta, encontrado pela chave | A linha do crédito não tem `victoryId` |
| Comando próprio do empréstimo: `postloan_{aventura}_a{ato}_{herói}` | O id `choice_` repetia o da bênção seguinte, que era ignorada |
| `BossChargeChanged` continua fora dos destaques do replay | Para não mudar o ritmo do Supremo; a barra mostra a Carga nova no destaque seguinte |

## 6. Economia

| Era | P | C | r |
|---|---|---|---|
| Presente | 90 (inalterado) | 260 (inalterado) | 0,346 |
| Voltéria | 155 | 520 = 13 × 40, sem o desconto da primeira compra | 0,298 |

Chaves de Voltéria:

| Chave | Valor |
|---|---|
| `vila:mercado:FIGHT`, `vila:sinal:FIGHT` | 10, 10 |
| `ponte_brasas:bonde:FIGHT`, `ponte_brasas:bonde:BONUS` | 10, 10 |
| `ruinas_sentinela:executor:FIGHT` | 25 |
| `sino:aurora:FIGHT` | 35 |
| `sino:final_aurora:ENDING` | 30 |
| as 5 chaves de eco (`SCENE`) | 5 cada |
| as 5 marcas de visita | 0 |

O teste `budgetOfVolteriaFitsTheBand` agora está ligado.

**Crédito retroativo:** ele roda em `reloadFromDisk` e ao fim de cada jornada. Está dormente com o catálogo de hoje (`payable = false`). Com uma era pagante injetada, os testes provam:
- o crédito da luta e o da cena de eco numa gravação só;
- a idempotência, inclusive ao reabrir o app;
- que luta e depois crédito, ou o inverso, pagam uma vez só;
- que a marca de visita não gera linha;
- que a tela de descoberta mostra "+N ◆ recebidos pelo Códex".

**P8 fechada:** o Presente grava a marca de visita (`ach:presente:{site}:visita:SCENE`, valor 0) ao confirmar o ato. P(Presente) continua 90 e os goldens do Presente não mudaram.

## 7. Bot, jornada e goldens

**Vezes jogada pelo bot em 200 lutas** (bot com bot, nos 5 encontros de Voltéria, com Sobrecarga e o deck-base trocando só a carta pelo seu `alternativeTo`):

| Carta | Jogadas | `alternativeTo` no deck-base |
|---|---|---|
| Canhão de Forja | 728 | Impacto 783 |
| Núcleo Giratório | 762 | Impacto 783 |
| Queda da Bigorna | 663 | Investida 678 |
| Martelo do Colosso | 607 | Investida 678 |
| Fornalha Azul | 76 | Postura 86 |
| Último Compasso | 62 | Postura 86 |
| Gaiola de Prismas | 691 | Prisão 684 |
| Sentença em Contagem | 717 | Prisão 684 |
| Fio Condutor | 737 | Elo 602 |
| Ignição Compartilhada | 615 | Elo 602 |
| Colmeia de Luz | 157 | Véu 157 |
| Espelho Reverso | 154 | Véu 157 |
| Alvorada Dupla | 963 (+228 envios) | Ponte Flamejante 1095 |

As 200 lutas de cada carta terminaram em vitória, então essa medida não compara a força das cartas. Isso é a Etapa 9.

**Golden de Voltéria:** foi regravado de propósito por causa do empréstimo pós-luta e da oficina. O SHA passou de `DCFA018E…` para `56A6C9D9…`. São 600 de 600 jornadas concluídas antes e depois; 594 linhas mudaram, e as 6 iguais são jornadas sem luta não final e sem Calibrar.

Empréstimos nas 600 jornadas:

| Carta | Vezes |
|---|---|
| Fio Condutor | 260 |
| Canhão de Forja | 253 |
| Núcleo Giratório | 237 |
| Sentença em Contagem | 236 |
| Gaiola de Prismas | 235 |
| Queda da Bigorna | 226 |
| Ignição Compartilhada | 219 |
| Martelo do Colosso | 219 |
| Alvorada Dupla (oficina) | 204 |
| Fornalha Azul | 175 |
| Colmeia de Luz | 171 |
| Último Compasso | 140 |
| Espelho Reverso | 129 |

Último Compasso e Espelho saem menos porque o bot pega a primeira da oferta na ordem do catálogo.

**Ato 3:** Descansar 32%, Mercado 34%, Calibrar 34%. Passa no critério dos 60%, mas o harness escolhe ao acaso, então isso não mede a atratividade. Fica como T.

**Goldens antigos:**
- Os 10 terminam com o SHA-256 de entrada; o orquestrador conferiu depois de cada passo e no fim.
- `card-ops-5.0.txt` passou de `9D5AE6FB…` para `2D5C2E91…`: 39 linhas acrescentadas (13 cartas × 3 ranks, só do J.2) e nenhuma alterada ou removida.

## 8. Comandos e aparelho

Bateria do README com `:server:test` e `--rerun-tasks`, ao fim de cada passo:

| Momento | core | server | app | Lint | Tempo |
|---|---|---|---|---|---|
| Entrada (Etapa 4) | 439 (4 ign.) | 50 | 297 | 0 / 8 | 4m48s |
| Passo 1, cartas e ops | 462 (4 ign.) | 50 | 297 | 0 / 8 | 7m02s |
| Passo 2, Sentença | 480 (4 ign.) | 51 | 297 | 0 / 8 | 5m15s |
| Passo 3, bot | 485 (4 ign.) | 51 | 297 | 0 / 8 | 9m30s |
| Passo 4, jornada e economia | 499 (3 ign.) | 51 | 297 | 0 / 8 | 6m08s |
| Passo 5, app | 499 (3 ign.) | 51 | 315 | 0 / 7 | 6m48s |
| **Final (correção da auditoria)** | **500 (3 ign.)** | **51** | **315** | **0 / 7** | **5m44s** |

- Falhas: 0 em todas as rodadas.
- `compileDebugAndroidTestKotlin` e `assembleDebug` passaram.
- APK `android/app/build/outputs/apk/debug/app-debug.apk`:
  - 53.257.392 bytes;
  - SHA-256 `D5750BCEF04584687FAC86F345CE10245EAD69C562E686570D6F688649F87793`;
  - versionCode 40, versionName `0.6.0-dev.5` (conferidos com `aapt2 dump badging`).
- Não foi publicado em `entregas/`.

**Aparelho: não houve teste em aparelho.** A máquina não foi reiniciada desde 02/11/2026 às 08:34, antes das três travadas do emulador na inicialização do WHPX. Pela regra registrada depois da terceira, não tentamos de novo sem reinício. Nenhum telefone estava conectado (`adb devices` vazio). Nenhuma classe instrumentada rodou e nada foi visto em tela.

Ficaram sem ver:
- a leitura a 360 dp e a quebra das linhas longas de troca e sinergia;
- a tela de passar o aparelho entre Rhen e Ilsa;
- o selo ⏳ na barra do chefe;
- a cor das partículas;
- o TalkBack.

## 9. Auditoria independente

Feita por um trabalhador só de leitura, que rodou os testes direcionados e um teste descartável fora do projeto. Resultado: **nenhum achado de gravidade alta ou média**; todos os itens do contrato estão cumpridos, e dois deles, parciais, viraram os achados abaixo.

| Achado | Gravidade | Destino |
|---|---|---|
| A ordem das marcas podia repetir um número quando um inimigo marcado morria. Hoje não acontece em jogo, porque as cópias da Sentença se fundem na mão | Baixa | Corrigido: contador que só cresce, com teste |
| O texto do empréstimo comum em Voltéria não foi trocado | Baixa | Mantido como B5.11a (§5): ali a frase é verdadeira |

## 10. Pedidos de arte (guia do Google Flow; somam-se à P10)

As 13 cartas usam hoje a arte do seu `alternativeTo`, com o selo "Ilustração provisória".
- **Formato:** retrato 3:4; rosto, gesto e foco nos 60% da esquerda; cantos superiores escuros e livres; sem texto, sem moldura.
- **Blocos e referências:** os prompts estão na tabela da `docs/cartas-mundos-0.6.md` §4.3, com os blocos `[EV]` (estilo Voltéria), `[RV]` (Rhen · Voltéria) e `[IV]` (Ilsa · Voltéria) e as referências `@rhen_ref_*` e `@ilsa_ref_*`.
- **Nomes dos arquivos:** `art_canhao_de_forja`, `art_nucleo_giratorio`, `art_queda_da_bigorna`, `art_martelo_do_colosso`, `art_fornalha_azul`, `art_ultimo_compasso`, `art_gaiola_de_prismas`, `art_sentenca_em_contagem`, `art_fio_condutor`, `art_ignicao_compartilhada`, `art_colmeia_de_luz`, `art_espelho_reverso` e `art_alvorada_dupla`.
- **Alvorada Dupla:** mostra Rhen e Ilsa em pose conjunta, o que depende da **D4** (exceção à composição neutra da direção de arte §5.4).

## 11. O que não foi feito ou não foi verificado

- **Aparelho:** nenhum teste (§8).
- **Para o autor:**
  - **D7, nova:** com a D6, a "Rota de manutenção" do ato 1 fica quase sempre pior que lutar. No começo da jornada a Vida está cheia, e a luta passa a render uma técnica.
  - **Canhão de Forja:** os números do Bronze e da Prata (§4).
  - As **D1–D4**, que continuam abertas.
- **Bot (Etapa 8):**
  - defende pela Vida perdida, então quase nunca usa o Último Compasso antes do Ouro e não pesa o bônus da Fornalha;
  - joga a Sentença cedo, às vezes num alvo que morre antes do fim do turno;
  - não prefere chefe ao usar a Gaiola;
  - ignora a Guarda do Fio e o +4 da Ignição Ouro;
  - nunca avalia a Sincronia (B5.3).
- **Paridade de sidegrade das 13 cartas:** é da Etapa 9, e a venda depende dela.
- **Fora do escopo, como manda o contrato:** Teo, Maia, Forja Relâmpago, Constelação de Corvos, OP-2, OP-5, OP-6, S-1, a zona `pending` da 0.7, loja e direitos, Narrador e Voltéria no remoto.

# Etapa 8 da 0.6.0: relatório final

04/11/2026. Contrato: [etapa-8-bot-por-utilidade.md](../../docs/prompts-0.6.0/etapa-8-bot-por-utilidade.md). Medição completa: [etapa-8-medicao.md](etapa-8-medicao.md) e a pasta [etapa-8-medicao/](etapa-8-medicao/).

Até a dev.7, o parceiro bot do solo (`BotPlanner`, `bridge-7-elo-janela`) decidia por **prioridades fixas** e citava cartas **por ID**. As cartas de Voltéria entraram pelo ramo do `alternativeTo`, e por isso ele jogava mal as que não valem dano imediato (pendência P11). Agora há uma **política nova**, `bridge-8-utilidade` (`UtilityBotPlanner`):
1. A **coordenação** calibrada nas 0.1.21–0.1.24 continua regra: receber e enviar a Ponte, movimento grátis, Supremo, promoção (Elo antecipado, público e em janela), descarte grátis, sinais e pedido de promoção. Agora ela é lida pelas ops das cartas, não pelo ID.
2. As **ações pagas que sobram** (qual carta, em que alvo, com qual defesa, ou passar) são escolhidas pela **utilidade do estado simulado no próprio motor** até o fim do turno, com a fase dos inimigos e a detonação dos golpes adiados. Os planos são ordenados primeiro pelo número de heróis Caídos (portão de queda) e só depois pela utilidade.
3. O bot **respeita o pedido de promoção público** do parceiro (B8.14).

A política nova é a do solo no app. O `BotPlanner` ficou **congelado e intacto** ao lado dela e continua prendendo os 13 goldens. **Nenhuma regra de jogo, número de carta, recompensa, chave, preço ou semente mudou.** O relatório local exportado ganha a seção "Decisões do bot".

APK `0.6.0-dev.8` (versionCode 43), compilado e testado na JVM. **Não foi instalado em aparelho nem jogado.** A medição do Passo 2 é **simulação** (bots e o substituto `NOVATO` do harness), não partida com pessoas.

## 1. Como a etapa foi feita

| Passo | Quem | Resultado |
|---|---|---|
| Mapa dos pontos de encaixe | trabalhador de busca | Linhas do `BotPlanner`, do motor, dos goldens e dos três usos no ViewModel (contrato, "Pontos de encaixe") |
| Contrato | orquestrador | `docs/prompts-0.6.0/etapa-8-bot-por-utilidade.md` |
| Revisão de game design antes de implementar | trabalhador de game design | 6 achados altos corrigidos no contrato (§2). PB-5 e PB-6 novas |
| Passo 1, core | trabalhador de código | `core/bot/utility/`, `BotPolicies`, `BotUtilityCatalogue`, 2 APIs puras de simulação no motor, 17 arquivos de teste, `Profile.BOT_UTILITY` e os 2 goldens novos. Rodadas de ajuste 1 e 2 (§4) |
| Passo 2, medição | trabalhador de código | Sinais por ops corrigidos antes de medir (regra nova da B8.7); harness opt-in; rodada de ajuste 3 (§4); goldens novos regravados uma vez |
| Passo 3, app | trabalhador de código | As três chamadas do ViewModel e o empréstimo pós-luta com `SOLO_DEFAULT`; rastro no relatório; versão |
| Passo 4, auditoria independente | trabalhador só de leitura | Sem achado alto. Achados médios e baixos em §10 |
| Correção da auditoria | trabalhador de código | Rastro (margem e "U até esta ação"), paridade travada, B8.15, vazamento de nome oculto, limite do rastro no save, `nov+bot` refeito com 3.500 sementes, Sentença declarada inconclusiva (§10) |

Backup de `android/*/src` e SHA-256 dos goldens: `.work-backups/pre-etapa8-bot-utilidade-20261104/`.

## 2. Revisão de game design (antes do código)

| Achado | Gravidade | O que mudou no contrato |
|---|---|---|
| Os sinais do parceiro não têm alvo (`PingType` é só o tipo). A Sincronia "na intenção do parceiro" nunca seria verdadeira | Alta | B8.4: a Sincronia esperada só conta com **um inimigo vivo**, sinal Atacar ou Supremo pronto do parceiro e `syncTracking` ligado |
| Os bônus de próximo Ataque zeram no fim do turno; a Guarda dos heróis expira no início do seguinte | Alta | Bônus pendente no fim do turno é **perda** (f), não valor guardado; a Guarda não entra em (e) |
| Simular a revelação seguinte leria RNG futuro | Alta | A simulação **para logo depois da detonação**; não chama `completeTurnTransitionToNextTurn` |
| A perda de Vida é limitada à Vida restante: somar Vida perdida premia deixar cair o herói com pouca Vida (o defeito do Último Compasso) | Alta | (c) virou curva **côncava** da fração de Vida de cada herói |
| "A técnica menos usada" no empréstimo não faria nada (a oferta já exclui as emprestadas) | Alta | B8.9: "lugar novo no deck, depois rotação" |
| O Elo de hoje é escolhido por ID, e a B8.7 proíbe ID no bot novo | Alta | A promoção continua regra, **portada por ops**; Elo Bronze, Fio e Runa passam a utilidade |
| Médios e baixos: escala de (a) (bot "tartaruga" no chefe), denominadores das métricas da P11, amostra `nov+bot` de 1.000 pares por luta, pedido de promoção ignorado por todo bot (B8.14), utilidade em inteiros, terceiro uso do ViewModel (bot Caído) | Média/baixa | Fechados no contrato |

## 3. Arquivos

Prefixos: `core/` = `android/core/src/main/kotlin/br/com/ressonancia/core/`; `test/` = `android/core/src/test/kotlin/br/com/ressonancia/core/`; `app/` = `android/app/src/main/kotlin/br/com/ressonancia/prototype/`; `apptest/` = `android/app/src/test/kotlin/br/com/ressonancia/prototype/`. Lista conferida com `diff -rq` contra o backup.

**Novos (core):**
- `core/bot/BotPolicies.kt`: `BotPolicyId` (`BRIDGE_7`, `UTILITY_8`), `BotPolicies.plan`/`planWithTrace` e `SOLO_DEFAULT = UTILITY_8`.
- `core/bot/utility/UtilityBotPlanner.kt`: candidatos, feixe, ordem dos planos, histerese e rastro.
- `core/bot/utility/UtilityCoordination.kt`: a coordenação do bridge-7 portada por ops (Ponte, Supremo, promoção, descarte grátis, sinais, pedido de promoção e o filtro da B8.14).
- `core/bot/utility/UtilityConsiderations.kt`: as considerações (a)–(h).
- `core/bot/utility/BotDecisionTrace.kt`: o rastro de cada decisão (B8.12).
- `core/content/BotUtilityCatalogue.kt`: pesos, curvas, limiares, feixe, teto, histerese e limite do rastro.

Não foi criado `core/bot/shared/`: nada foi extraído do `BotPlanner`. A coordenação foi reescrita por ops em `UtilityCoordination`.

**Alterados (core):**
- `core/bot/BotPlanner.kt`: **só** um KDoc dizendo que está congelado como bridge-7 (nenhuma linha de código mudou).
- `core/rules/GameEngine.kt`: `simulateOwnActionWithEventsForBot` e `simulateBotTurnEndUntilDetonation` (devolvem estado e eventos, chamando o mesmo código da resolução: `executeSingleAction` em modo de prévia, `EnemyRules.resolveEnemyActions` e `DelayedStrikeRules.detonateAll`); `BotSimulationStep`; `PROMOTION_REQUEST_MAX_TARGETS = 2` (refatoração sem mudança de regra).
- `core/content/Journey.kt`: `JourneyBalance.botPostFightLoanPick` por política (B8.9). A versão de antes ficou intacta para o bridge-7.
- `core/adventure/JourneyDirector.kt` e `core/adventure/AdventureEngine.kt`: parâmetro `botPolicy`, com padrão `BRIDGE_7` (nenhum chamador de antes muda).
- `core/replay/PlaytestReport.kt`: `botDecisions`, com NEVER.
- `core/replay/TelemetryRecorder.kt`: seção "Decisões do bot" no Markdown.

**Alterados (app):**
- `app/ui/RessonanciaViewModel.kt`: as três chamadas do bot (`confirmActiveHeroPlan`, bot Caído e `passTurnWhenHumanFallenInSolo`) e o empréstimo pós-luta passam a `BotPolicies.SOLO_DEFAULT`; `withBotDecisions` guarda só as 300 linhas mais recentes.
- `android/app/build.gradle.kts`: versionCode 43, `0.6.0-dev.8`.

**Testes novos** (`test/bot/utility/`, 53 testes, 1 deles opt-in):
- `BotPoliciesTest`, `BotUtilityCatalogueManifestTest`, `BotUtilityDigestGoldenTest`;
- `UtilityP11ScenariosTest` (15 testes), `UtilityParityTest`, `UtilityGeneralizationTest`, `UtilityInformationTest`, `UtilityDeterminismTest`, `UtilityLegalityTest`, `UtilitySimulationCapTest`, `UtilityLoanPickTest`, `UtilitySyncTest`, `UtilityFallGateTest`, `UtilityReadPointTest`, `UtilityPromotionRequestTest`, `UtilityTraceTest`;
- `UtilityMeasurementHarness` (opt-in, `BOT_MEASURE=1`) e o apoio `UtilityTestSupport.kt`.
- No app: `apptest/SoloBotPolicyViewModelTest.kt` e o apoio `apptest/Dev7ConfirmedBotPlanFixture.kt`.
- Goldens novos: `behavior-bot-utility-5.0-T.2-seeds-1-200.txt` e `journey-volteria-utility-5.0-J.2-seeds-1-50.txt`.

**Testes e harness existentes editados:**
- `test/playtest/PlayerProfiles.kt`: `Profile.BOT_UTILITY` (último, para não mover ordinais), `isBot` e `botPolicy`.
- `test/playtest/CoopPlaytestHarness.kt`: `isBot` no lugar de `== Profile.BOT`.
- `test/playtest/SidegradeParityHarness.kt`: `competentPolicy`, com padrão `BRIDGE_7`.
- `test/playtest/JourneyPlaytestHarness.kt`: `Scenario.seedLabel` e `Scenario.forcedHumanHero`, opcionais e nulos por padrão (para parear as jornadas da medição).
- App: `AdventureTelemetryFlowTest`, `BotPromotionContinuityTest`, `BotRemainingContinuityTest`, `BotWindowContinuityTest` e, só compilados, `BotPromotionAndroidContinuityTest`, `BotRemainingAndroidContinuityTest`, `BotWindowAndroidContinuityTest` e `NaturalAdventureTelemetryTest`. Só a asserção da versão mudou; as de comportamento passaram sem edição. Os `Bot*ContinuityTest` ganharam o caso do save da dev.7 com plano `bridge-7-elo-janela` confirmado no meio do turno, que resolve igual.

Servidor e protocolo remoto: **sem diferença** em relação ao backup. `HeroTurnPlan` não ganhou campo.

## 4. Catálogo final e rodadas de ajuste

`BotUtilityCatalogue.VERSION = "bridge-8-utilidade/catalogo-2"`. Tudo em inteiros: uma consideração vale de 0 a 1.000 (milésimos), e a utilidade é Σ peso × valor (`Long`). As curvas são tabelas de pontos interpoladas em inteiro. Não há `Double`, `exp`, `pow` nem `log`.

| Item | Valor |
|---|---|
| `BEAM_WIDTH` | **6** (era 4) |
| `MAX_SIMULATIONS_PER_TURN` | 400 |
| `HYSTERESIS_MARGIN` | 3.000 (3 milésimos de uma consideração de peso 1.000) |
| Limiares da coordenação | Supremo com Vida ≤ 20%; limite 12 da avaliação pública de fusão; 2 sinais; 3 considerações no rastro |
| `TRACE_MAX_ENTRIES` | 300 linhas no relatório da aventura (≈ 100 turnos do bot) |
| Pesos | a 1.000 · b 600 · c −3.000 · **d −800** · e 150 · e' 300 · f −300 · g 50 · h 1.000 |
| (a) e (h): curva do progresso | (0,0) (25,150) (50,260) (100,420) (200,620) (400,850) (1.000,1.000); bônus por abate 150 |
| (b): curva por inimigo | **linear** (0,0) (1.000,1.000); ameaça = 4 + dano intencionado público + 10 se chefe ou elite |
| (c): curva da segurança | (0,0) (100,350) (250,600) (500,820) (750,950) (1.000,1.000), côncava |
| (d) | Carga ÷ 3 |
| (e) | Estilhaçar em inimigo vivo 250; Chamuscar 100 por acúmulo × turno que resta |
| (f) | 30 de dano desperdiçado = consideração inteira |

| Rodada | Passo | Mudança | Por quê | Resultado |
|---|---|---|---|---|
| 1 | 1 | `BEAM_WIDTH` 4 → 6 | O cenário (5c) da B8.8 perdia **por poda**: os planos que guardam a Alvorada para o último slot só aparecem depois de dois prefixos sem ela (o 5º e o 6º do 2º slot). Pela B8.3(5), sobe-se o feixe, sem caso especial | (5c) verde |
| 2 | 1 | Curva de (b) côncava → linear | A côncava premiava espalhar o dano: no cenário da Alvorada com dois inimigos, o bot dividia os golpes | Cenários verdes |
| 0 | 2 | (entrada, `catalogo-1`) | — | Todos os critérios passavam pela estimativa, mas a **Gaiola** empatava: 94,7% × 94,7% (+0,05 pp [−3,3; 3,4]) |
| exploração A | 2 | (d) −400 → −800 | Valorizar o corte de Carga do chefe ou elite | Gaiola 98,1% (+3,4 pp [0,6; 6,2]); o resto igual dentro de ±1 pp |
| exploração B | 2 | (d) −800 e (f) −300 → −600 | Tentar baixar a Sentença perdida | Sentença 16,8% (não melhorou); Fornalhas jogadas 106 → 96. **Rejeitada** |
| **3 (final)** | 2 | (d) −800 → `catalogo-2` | Exploração A | Critérios em §6.2; goldens novos regravados uma vez (§8) |

## 5. Cenários da P11 (B8.8) e a contribuição de cada consideração

Estados montados à mão em `UtilityP11ScenariosTest` (15 testes). Em cada um, o teste confere que o bridge-7 erra e o bridge-8 acerta. Em nenhum o bridge-8 escolhe um plano com queda evitável (quedas = 0 em todos).

Números da saída do próprio teste na bateria final (catálogo-2), em unidades de utilidade (peso × milésimos). "Plano" = soma ponderada do plano escolhido; "ação" = o quanto a carta-chave mudou cada consideração no rastro.

| Cenário | bridge-7 | bridge-8 | Contribuição (ação-chave) | Plano escolhido |
|---|---|---|---|---|
| (1) Último Compasso Bronze | Ataque no Eco-Lobo e passa; Ilsa cai | Último Compasso, depois o Ataque | Último Compasso: a +520.000, c +339.000, b +90.000 | U = 1.036.000 (a 862.000, b 270.000, c −96.000) |
| (1) Último Compasso Prata | idem | idem | a +821.000, c +339.000, b +225.000 | U = 1.227.000 |
| (2) Fornalha Bronze | Ataque, Ataque, Fornalha (bônus perdido) | Fornalha no slot 1, depois os dois Ataques | Fornalha: f −39.900 (bônus pendente se parasse ali), c +3.000; o Ataque seguinte devolve f +39.900 e soma a +574.000 | U = 891.800 |
| (2) Fornalha Prata | idem | idem | Fornalha f −60.000; Ataque seguinte f +60.000, a +620.000 | U = 937.600 |
| (2) Fornalha sem Ataque | passa | passa (não joga a Fornalha) | — | U = −30.000 (só c) |
| (3) Sentença | marca A e depois o mata (marca perdida) | marca B, mata A | ação 1 (Sentença em B): a +564.000, b +42.600; ação 2: b +385.800, a +301.000, c +51.000 | U = 1.263.400 |
| (4) Gaiola Bronze | no lacaio de menor Vida | no chefe (Executor) | d +266.400, a +220.000, b +21.600 | U = −87.800 |
| (5a) Fio Prata | Ataque e passa (não joga o Fio) | Fio no Rhen, depois o Ataque | c +129.000 | U = 109.800 |
| (5a) Fio Ouro | idem | idem | c +63.000 | U = 43.800 |
| (5b) Ignição Ouro (só rastro) | promove; defesa | o mesmo plano | e' +79.800 (Ignição, slot da coordenação) | U = 79.800 |
| (5c) Alvorada, 1 inimigo | Alvorada no slot 1 | Alvorada no **último** slot | h +75.000 (com a +183.000, b +80.400) | U = 1.019.000 |
| (5c) Alvorada, 2 inimigos | — | os três golpes no mesmo alvo | h = 0 em todas as ações | U = 615.000 (g +50.000) |
| (6) Sem tartaruga (Kael) | dano 22 | dano 22 (≥ o do bridge-7) | Ataque no Kael: a +132.000, b +13.200 | U = 232.000 |
| (6b) Sem tartaruga, duas defesas | dano 22 | dano 22 | idem | U = 250.000 |
| (7) Pedido de promoção | joga X na ação 1 | X só na ação 2 (Ilsa tem a Iniciativa e pediu X na ação 2) | — (filtro de candidatos, não consideração) | U = 1.015.800 |

**Conferência com os números anotados no Passo 1:** (1) a +520k e c +339k, (5a) c +129k e +63k, (5b) e' +79,8k e (5c) h +75k batem com a saída da bateria final. **O (4) mudou:** o Passo 1 anotou d +133,2k (catálogo-1, peso −400); com o catálogo-2 (peso −800) o d do cenário é +266,4k. O a +220k não mudou.

**Teste de generalização (B8.7):** uma carta sintética, só em `src/test`, com uma combinação de ops existente e ID novo, é jogada no cenário em que é a melhor, sem linha nova no bot. Um teste varre `core/bot/utility/` e falha se achar `CardAbilityId.` literal; outro falha se achar `Double`, `Float`, `kotlin.math` ou `Math.`.

## 6. Medição (Passo 2, simulação)

Resumo. As tabelas completas, as definições e os denominadores estão em [etapa-8-medicao.md](etapa-8-medicao.md) (§1 a §6). Os CSVs ficam em `etapa-8-medicao/rodada-1/` e `etapa-8-medicao/rodada-1-nov3500/`.

### 6.1 200 lutas por carta (`bot+bot`, 14 células × 200)

Todas as 2.800 lutas foram vencidas nas duas políticas, então não há poder de medida para derrota. A média de turnos variou de −0,14 a +0,04 por célula. A Vida perdida caiu em todas as células (ex.: deck-base 16,2% → 12,2%). Jogadas: Último Compasso 62 → 343; Espelho 154 → 343; Fornalha 76 → 106; Canhão 728 → 578, Núcleo 762 → 625 e Fio 737 → 626 (o bridge-8 troca dano por defesa quando há golpe anunciado).

### 6.2 Métricas da P11 (`bot+bot`, critério)

| Métrica | bridge-7 | bridge-8 | Δ [IC95] | Critério |
|---|---|---|---|---|
| Último Compasso: jogadas B/P por luta com ele na mão | 0,005 (1/194) | 0,595 (119/200) | — | **passou** |
| Fornalha: bônus consumido no mesmo turno | 0,0% (0/76) | 99,1% (105/106) | +99,1 pp | **passou** |
| Sentença: marca perdida | 17,0% (122/717) | 16,6% (114/685) | −0,4 pp [−4,3; 3,5] | **inconclusivo** |
| Gaiola: em chefe ou elite com Carga ≥ 1 | 94,7% (320/338) | 98,1% (360/367) | +3,4 pp [0,6; 6,2] | **passou** |
| Fio P/O: em turno com golpe no Rhen | 70,3% (298/424) | 79,4% (309/389) | +9,2 pp [3,2; 15,1] | **passou** |
| Alvorada com Sincronia | 73,4% | 57,8% | −15,6 pp | só relatório |
| Ignição Ouro: +4 consumido no mesmo turno | 95,0% | 93,9% | −1,1 pp | só relatório |

**Sentença:** o IC cruza 0, então o critério não pode ser dado como cumprido nem como falho. ~77% das marcas perdidas pelo bridge-8 (88 de 114) morrem pelo golpe final **do parceiro**, que o bot não conhece (regra de ouro 2). As perdas causadas pelo próprio bot caíram de 38 para 26. Com o novato no outro herói, a melhora é significativa: 18,8% → 13,7% (−5,1 pp [−8,5; −1,7]). Fica como pendência (P18 no roadmap).

**Alvorada:** o bridge-7 batia sempre no inimigo de menor Vida com os dois heróis, e isso dava Sincronia "de graça". O bridge-8 espalha os golpes conforme a utilidade e só busca a Sincronia com um inimigo vivo (B8.4). A Etapa 9 deve lembrar disso ao medir a Alvorada (P19).

### 6.3 `nov+bot` (novato no herói humano, bot no outro: o solo real)

3.500 sementes por orientação, ≥ 1.000 pares em cada uma das 22 lutas (mínimo 1.138). Diferença pareada b8 − b7 com IC95.
- **Derrota:** só as duas Auroras têm derrota do bridge-7 ≥ 2%. Nelas, a derrota **cai** −2,5 pp [−3,5; −1,6] (`nov(R)+bot(I)`, 6,7% → 4,2%) e −2,2 pp [−2,9; −1,6] (`bot(R)+nov(I)`, 3,7% → 1,4%): **passou**. As outras 20 lutas não têm poder de medida (bridge-7 com 0–1,0%). Nelas, nenhuma piora de quedas.
- **Turnos:** a maior alta é +0,11 [0,08; 0,14] (Kael J.2, `nov(R)+bot(I)`). Nenhuma luta passa de +0,3: **passou**.
- **PB-1:** nenhuma queda de derrota > 5 pp. Nada foi recalibrado.

### 6.4 Jornadas `bot+bot` e simulações por turno

- **Jornadas:** 600 de Voltéria e 150 da J.2 com Provas, por política. Todas concluídas, 0 derrota na 1ª tentativa e 0 violação nas duas. Vida perdida 13,3–16,5% → 11,1–12,7% (Voltéria). Maior alta de turnos por luta: +0,10.
- **Simulações por planejamento:** média 46,3 e máximo 130 nos 21.792 planejamentos `bot+bot`; o teto de 400 nunca foi atingido. `UtilitySimulationCapTest` força um estado que atinge o teto: 400 simulações, corte determinístico e plano completo.

### 6.5 Empréstimo pós-luta (B8.9)

`UtilityLoanPickTest`, nas 300 jornadas solo do conjunto do golden de Voltéria, com o rótulo de sorteio de cada perfil:
- amplitude das parcelas por técnica: 0,155 (bridge-7) → 0,053 (bridge-8);
- **Último Compasso 0 → 57 e Espelho 0 → 41**;
- Colmeia 33 → 54, Fornalha 15 → 38, Sentença 96 → 41.

A medição (§3.4 da medição) dá Último Compasso 0 → 46 e Espelho 0 → 45 no mesmo número de jornadas. Lá o rótulo de sorteio dos dois braços é o do bridge-7 (pareamento), então as jornadas do braço bridge-8 são outras. As duas medidas apontam na mesma direção.

## 7. Sincronia, histerese e paridade com o bridge-7

**Sincronia esperada (B8.4):** vale `(dano com assumeSync − dano sem) × p`, os dois lidos de `previewCardHitAgainstEnemy` (a mesma função da resolução). `p` = janelas pagas do parceiro que resolvem antes do slot ÷ `config.paidActionsPerTurn`. Só conta com: um inimigo vivo, parceiro de pé, sinal Atacar ou Supremo pronto do parceiro e `syncTracking` ligado. Em qualquer outro caso vale 0 (`UtilitySyncTest`). **Com dois inimigos ou mais o bot não escolhe alvo pela Sincronia** (cenário (5c) com 2 inimigos: h = 0). Nenhum golpe do parceiro é inventado na simulação.

**Histerese entre turnos (B8.6(2)): fora.** Os planos são zerados a cada turno, e os únicos rastros de alvo no estado dependem do deck (`partnerHitsThisTurn` só com Sincronia, `perkTriggers` só com bênção). Nenhum campo novo foi criado. Dentro do turno vale o foco (g, peso 50) e a margem de quase-empate de 3.000, decidida por uma chave estável (mais ações no mesmo alvo, menor posição de inimigo, ordem total). A margem nunca entra num comparador. O inimigo já ferido continua atraente pelo bônus de abate de (a).

**Paridade da coordenação (B8.2)**, `UtilityParityTest`, em todos os estados de decisão dos goldens do bridge-7. As contagens por categoria ficam **travadas** em `LOCKED_DIFFS`: categoria nova ou contagem maior falha.

| Golden | Estados | Envio em outro slot do mesmo plano | Envio obrigatório (B8.15) | Promoção/estado do nó | Supremo/estado do nó |
|---|---|---|---|---|---|
| `bot-5.0-T.1` | 752 | 32 | 8 | 0 | 2 |
| `behavior-bot-5.0-T.2` | 1.640 | 60 | 18 | 6 | 2 |

Justificativas:
- **Envio em outro slot:** a B8.2 manda escolher o slot do envio pela busca (empate → o mais cedo). A decisão de enviar e a Ponte enviada são as mesmas.
- **Envio obrigatório (B8.15, nova):** o envio decidido pela regra entra no plano mesmo quando o bridge-7 não chegaria a ele por falta de slot. São 26 de 2.392 estados. Em 20, todos no turno 1 da Ilsa nas lutas de rota, só o bridge-8 envia: o bot atende o sinal de Ponte do parceiro em vez de gastar o slot com uma Prisão. Nos outros 6 (Kael, turnos 1 e 6 da Ilsa, T.2), os dois enviam, mas outra Ponte física, porque a condição lê a mão do estado do nó. Isso **diverge** da frase da B8.2 "ele não passa à frente de um controle que no bridge-7 vinha antes dele". O autor pode reverter (o envio volta a ceder o slot ao controle, com goldens novos regravados).
- **Promoção/estado do nó (6, T.2):** a coordenação roda no estado simulado de cada nó do feixe. Nesses estados, o bridge-8 usa o Elo como bônus ao Rhen (alvo herói, valorizado por e') em vez de promover, como no exemplo impresso pelo teste (turno 3 da Ilsa, luta dos rastros). A utilidade não conta a Centelha nem a fusão que a promoção abriria (pendência P16). A contagem travada no teste é 6; a nota da auditoria fala em 8 estados.
- **Supremo/estado do nó (2 + 2, Kael turno 5):** o Supremo fica no mesmo alvo, noutro slot, porque a condição é lida no estado do nó depois de uma ação anterior.
- O portão de queda é ordem lexicográfica (`UtilityFallGateTest`), inclusive o Elo comum cedendo o slot.

**Paridade dos sinais (B8.7):** para toda carta × rank, o papel por ops é comparado com o `when` por ID do bridge-7. **Regra nova (Implementação 04/11):** carta de tipo `GUARD` ou `POSTURE` com op defensiva publica **Defender** mesmo com dano, porque o tipo é público na mão e "Vai causar dano a um inimigo." numa carta de Guarda engana o humano. Com ela, Brado Rubro e Geada Protetora voltaram a bater com o bridge-7. **Restam 3 diferenças**, todas esperadas: Impacto do Alvorecer Ouro, Nevasca Fina Ouro e Ponte de Geada Ouro publicam **Congelar**, porque aplicam Freeze ou Stun pelas ops; o bridge-7 só publicava Congelar no ramo da Prisão.

**Informação permitida:** o mesmo plano com RNG, ordem do monte, plano secreto do parceiro e `abilityId` ocultos do parceiro trocados (mesmo tipo e rank), inclusive num estado com envio e promoção (`UtilityInformationTest`). O `rng` da cópia sai igual ao de entrada em todos os estados dos goldens (`UtilityReadPointTest`).

## 8. Exemplo real de `BotDecisionTrace` e goldens

**Rastro real** do cenário do `SoloBotPolicyViewModelTest`: semente 20261019, rota da vila, humano Rhen e bot Ilsa, turno 1, dois Eco-Lobos com 55 de Vida cada. São as linhas da seção "Decisões do bot":

```
- T1 Ilsa ação 1 [coordenação] PLAY ilsa_elo_inspiracao_2 → promover rhen_ponte_flamejante_2, rhen_postura_leao_2 · U até esta ação=-105000 · U do plano=832000 · margem sobre o melhor plano sem esta ação: +937000
- T1 Ilsa ação 2 [utilidade] PLAY ilsa_prisao_cristal_3 → Eco-Lobo (eco_lobo_1) · U até esta ação=268200 · U do plano=832000 · a=+330000, b=+43200 · margem sobre o melhor plano sem esta ação: +0
- T1 Ilsa ação 3 [utilidade] PLAY ilsa_ponte_flamejante_1 → Eco-Lobo (eco_lobo_1) · U até esta ação=832000 · U do plano=832000 · a=+393000, b=+130800, g=+25000 · margem sobre o melhor plano sem esta ação: +0
```

Como ler:
- **"U até esta ação"** é a utilidade do plano se ele parasse ali, com o resto do turno passado.
- **"U do plano"** é a do plano inteiro.
- **"margem"** é a diferença para o melhor plano avaliado da **mesma classe** (mesmas quedas, coordenação e atraso de promoção) que **não** faz esta ação em nenhum slot.
- **Ação 1:** a promoção vem da coordenação e não move nenhuma consideração. Por isso não há lista, e "U até esta ação" (−105.000) é só o golpe anunciado dos lobos. A margem +937.000 diz que o melhor plano da classe sem esta promoção vale −105.000.
- **Ações 2 e 3:** margem +0 é um **empate verdadeiro**. O mesmo plano nos dois golpes contra o outro Eco-Lobo, também com 55 de Vida, vale o mesmo, e a chave estável escolheu o de menor posição. O foco (g = +25.000) aparece na 3ª ação, que repete o alvo.
- PASS não gera linha.

**Goldens** (SHA-256):

| Golden | Antes | Depois |
|---|---|---|
| `behavior-bot-5.0-T.2-seeds-1-200.txt` | `0d159cdf…88f32fb3` | idêntico |
| `bot-5.0-T.1-seeds-1-200.txt` | `14f0430c…5d0e7ab1eb` | idêntico |
| `journey-volteria-5.0-J.2-seeds-1-50.txt` | `56a6c9d9…6015899c` | idêntico |
| `narrator-decisions-5.0-seeds-1-50.txt` | `ae1b1107…b6736ef` | idêntico |
| demais 9 | — | idênticos (`sha256sum -c` contra `.work-backups/pre-etapa8-bot-utilidade-20261104/golden-sha256.txt`: **13/13 OK**) |
| **novo** `behavior-bot-utility-5.0-T.2-seeds-1-200.txt` | — | `7e147cc455d92fdb5b435b3d3f1b30eb26e80898e52c449dccf5e682df5df940` (800 linhas) |
| **novo** `journey-volteria-utility-5.0-J.2-seeds-1-50.txt` | — | `e5f37eba158ea4c350f07f3285ebd6c47b72ccbfa0166f295a3d7aeeaeb6b39c` (600 linhas, 600/600 concluídas) |

Os 2 novos foram gravados no Passo 1 e **regravados uma vez**, na rodada de ajuste 3 ((d) −400 → −800): 254 de 800 e 166 de 600 linhas mudaram. A correção dos sinais (§7) e a correção do rastro (§10) não mudaram nenhuma jogada. O golden (b) cobre o conjunto inteiro (50 sementes, 600 jornadas, com o empréstimo da B8.9), sem o subconjunto previsto pela regra de tempo da B8.11. O (a) confere as primeiras 25 sementes das 200 gravadas, como o golden do bridge-7.

## 9. Comandos, testes e aparelho

Bateria completa, a partir da raiz:

```powershell
$env:JAVA_HOME = "$PWD\.tooling\jdk-21.0.12.1+1"; $env:ANDROID_HOME = "$PWD\.tooling\android-sdk"; $env:ANDROID_USER_HOME = "$PWD\.tooling\android-user"; $env:GRADLE_USER_HOME = "$PWD\.tooling\gradle-user"
.\android\gradlew.bat -p android :core:test :server:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --offline --no-daemon --console=plain --rerun-tasks
```

Medição (opt-in): `$env:BOT_MEASURE = "1"; $env:BOT_MEASURE_ROUND = "rodada-1"` e `.\android\gradlew.bat -p android :core:test --tests "*UtilityMeasurementHarness*" --offline --console=plain --rerun-tasks`. O `nov+bot` de 3.500 sementes usa ainda `BOT_MEASURE_PARTS=nov` e `BOT_MEASURE_NOV_SEEDS=3500` (detalhes na medição, §2).

| Momento | core | server | app | Lint (erros / avisos) | Tempo |
|---|---|---|---|---|---|
| Entrada (dev.7 com a correção de 04/11) | 579 (3 ign.) | 51 | 332 | 0 / 7 | — |
| Fim do Passo 2 (medição) | 628 (4 ign.) | 51 | 332 | 0 / 7 | 6 min 33 s |
| **Final (correção da auditoria)** | **632 (4 ign.)** | **51** | **343** | **0 / 7** | **6 min 1 s** |

- Falhas: 0. `compileDebugAndroidTestKotlin` e `assembleDebug` passaram. O 4º ignorado é o `UtilityMeasurementHarness` (opt-in). Os 7 avisos do lint são os de antes (recursos e manifesto), nenhum desta etapa. O tempo da bateria de cada passo intermediário do Passo 1 não ficou registrado em documento.
- Tempos da medição: rodada-1 ~1 min 17 s com a compilação (cartas 18,7 s, jornadas 8,4 s, `nov+bot` 21,7 s); `nov+bot` de 3.500 sementes 74,6 s (1 min 54 s com a compilação).
- **APK** `android/app/build/outputs/apk/debug/app-debug.apk`: 53.388.468 bytes; SHA-256 `637587ac37cd2f05d8392ce5a8f67a96d2196d972b10bf62bd983fc5a052951f`; versionCode 43, versionName `0.6.0-dev.8` (conferidos no `output-metadata.json` do build). Não foi publicado em `entregas/`.

**Aparelho: não houve teste em aparelho.** Nada foi instalado, jogado nem rodado como teste instrumentado. Não havia telefone no `adb`. A máquina não reiniciou desde o travamento do emulador de 04/11, então o emulador não foi tentado. O APK fica para o autor testar no celular. A medição do Passo 2 é simulação. O que falta ver em aparelho:
- o bot do solo jogando o turno sem atraso perceptível (média de 46 e máximo de 130 simulações por planejamento na JVM);
- um save da dev.7 com plano do bot confirmado resolvendo igual;
- o relatório exportado com a seção "Decisões do bot".

## 10. Auditoria independente

**Veredito:** nenhum achado alto. As regras de ouro estão cumpridas: sem fórmula de dano nem ID no bot novo; informação permitida; determinismo em inteiros; 13 goldens idênticos e 2 novos; `BotPlanner` sem mudança de comportamento.

| # | Achado | Destino |
|---|---|---|
| 1 | A margem do rastro comparava com o 2º plano, que muitas vezes era o mesmo plano reordenado (margem 0 falsa). Faltava a utilidade parcial. PASS tinha linha | **Corrigido:** margem sobre o melhor plano da mesma classe sem esta ação; "U até esta ação"; sem linha para PASS |
| 2 | As diferenças da paridade só eram impressas, sem trava; o envio obrigatório não estava no contrato | **Corrigido:** `LOCKED_DIFFS` e B8.15 no contrato |
| 3 | O teste de vazamento de nome oculto não cobria o envio e a promoção | **Corrigido:** caso com envio + promoção |
| 4 | O rastro crescia sem limite no save | **Corrigido:** 300 linhas mais recentes (`TRACE_MAX_ENTRIES`) |
| 5 | Literal `1..2` do pedido de promoção usado pelo bot | **Corrigido:** `GameEngine.PROMOTION_REQUEST_MAX_TARGETS = 2`, sem mudança de regra |
| 6 | A amostra `nov+bot` tinha 319–523 pares nas lutas de rota, abaixo dos 1.000 do contrato | **Corrigido:** refeita com 3.500 sementes por orientação; nenhum veredito mudou |
| 7 | A Sentença estava como "passou" com o IC cruzando 0 | **Corrigido:** declarada **inconclusiva** (P18) |
| 8 | O feixe não deduplica permutações do mesmo conjunto de ações, que ocupam vagas | **Aberto** (P15): mudaria jogadas e os goldens novos |
| 9 | A utilidade não conta Centelha nem fusão: estados da T.2 trocam a promoção pelo Elo como bônus (6 na categoria "promoção/estado do nó" travada; a auditoria citou 8) | **Aberto** (P16), já fora do escopo no contrato |
| 10 | O movimento grátis fundiu uma carta pedida pelo parceiro 1.230 vezes (b7: 1.458) | **Aberto** (P17), fora do escopo (B8.14 filtra só ações pagas) |
| 11 | Literais estruturais `TARGET_*`, `PERCENT` e `LAST_WINDOW_TURNS` no bot | **Mantidos**, com comentário: são códigos de desempate e de unidade, não números de ajuste |

## 11. Decisões do autor (PB-1 a PB-6)

Todas ficaram no padrão (A). Os números que informam cada uma:

| Id | Pergunta | Padrão aplicado | Números |
|---|---|---|---|
| PB-1 | Bot melhor deixa o solo mais fácil? | A: aceitar e registrar | Derrota `nov+bot` só mensurável na Aurora: −2,5 pp e −2,2 pp (abaixo do gatilho de 5 pp). Vida perdida e quedas caem em quase todas as lutas. Nada recalibrado |
| PB-2 | Comparar os bots com pessoas? | A: só simulação | Nenhum interruptor no app |
| PB-3 | Mostrar ao jogador o porquê do bot? | A: só no relatório | Seção "Decisões do bot", uma linha por ação paga, até 300 linhas |
| PB-4 | Empréstimo por variedade basta? | A: lugar novo no deck, depois rotação | Amplitude 0,155 → 0,053; Último Compasso 0 → 57, Espelho 0 → 41 (300 jornadas solo) |
| **PB-5** | O bot deve proteger o humano tanto quanto a si? | **Fechada pelo autor em 04/11/2026: A** (peso igual na (c)) | **Sinal forte.** Bot no Rhen: Provoca ~4× mais (J.2: 4.149 → 17.438; com golpe anunciado na Ilsa humana, 2.815 → 12.568); a Ilsa humana perde 35% menos Vida na J.2 (16,56 → 10,69 por luta) e 24% menos em Voltéria (17,56 → 13,29); Postura do Leão 621 → 2.572 nas 600 jornadas. Bot na Ilsa: Guarda dada ao Rhen humano +30% (J.2) e +8% (Voltéria), mas o Rhen humano perde **mais** Vida nas lutas de rota cedo (+4,8 a +11,7 por luta), e o bot Ilsa perde menos. A curva côncava (c) prefere que apanhe o herói com mais Vida. O bot pode estar tirando do humano as decisões de defesa (o "vazio" de 28/10). Opções: B (fator < 1 para a segurança do parceiro) ou C (> 1) |
| PB-6 | Com que bot medir a paridade de sidegrade? | A: Voltéria com o bridge-8, o Presente com o bridge-7 | `SidegradeParityHarness.competentPolicy` existe, com padrão bridge-7. A Alvorada com Sincronia cai de 73% para 58% com o bridge-8: a Etapa 9 deve medi-la também com (g) e (h) em 0 |

## 12. O que não foi feito ou não foi verificado

- **Aparelho:** nenhum teste (§9). Nada foi jogado por pessoas.
- **Fora do escopo, como manda o contrato:**
  - paridade de sidegrade de Voltéria e venda das 13 cartas (Etapa 9);
  - política por papel, bot no remoto ou no servidor;
  - bot escolhendo deck, rota, bênção ou Prova;
  - a prévia do humano conhecer o plano do bot, e o porquê na tela (PB-3);
  - recalibrar o solo (PB-1);
  - valor de Centelha e de fusão na utilidade (P16);
  - filtrar o movimento grátis pelo pedido de promoção (P17).
- **Sentença inconclusiva** (P18) e **Alvorada com menos Sincronia** (P19): ficam para a Etapa 9 ou para depois.
- **Histerese entre turnos:** fora (§7).
- `INICIO_DESENVOLVIMENTO_ANDROID.md` não ganhou linha do bridge-8. O histórico dele para na 0.2.0, e o estado vivo fica no ROADMAP e no GDD §11.

# I1 — Relatório de implementação (motor core e servidor)

27/10/2026. Operário I1. Escopo de escrita: `android/core/**` e `android/server/**`. Nenhum arquivo de `android/app/**` foi editado. Nenhum worktree/branch criado. Rulesets 5.0-T.1 e 5.0-T.2 sem mudança de número, regra, formato de save/protocolo ou digest.

## Contagem de testes (resultado do XML do Gradle, `:core:test :server:test`)

| Módulo | Antes (baseline) | Depois | Observação |
|---|---|---|---|
| core | 145 | 156 (155 executados + 1 ignorado) | +3 golden comportamental, +2 Taverna, +3 contrato texto x número, +2 Calmaria, +1 sonda opt-in (ignorada sem a variável) |
| server | 43 | 43 | inalterado (item 4 pulado) |

Última execução completa: `BOT_DIGEST_SEEDS=200 BEHAVIOR_DIGEST_SEEDS=200 ./gradlew --offline :core:test :server:test` — BUILD SUCCESSFUL, 0 falhas. Inclui `BotAdventureDigestProbeTest` com 200 seeds (800 digests T.1 do bot, idênticos ao golden), `RulesetDigestRegressionTest` T.1 e T.2 (200 aventuras duo, digest de estado JSON) e os novos goldens comportamentais (bot T.2 com 200 seeds).

## Arquivos criados

- `core/src/test/kotlin/br/com/ressonancia/core/playtest/BehaviorDigestGoldenTest.kt` (A5-07)
- `core/src/test/resources/digests/behavior-duo-5.0-T.1-seeds-1-200.txt`, `behavior-duo-5.0-T.2-seeds-1-200.txt`, `behavior-bot-5.0-T.2-seeds-1-200.txt` (gravados com o código ainda NÃO alterado)
- `core/src/test/kotlin/br/com/ressonancia/core/TavernaConsequenceTextTest.kt` (A2-01)
- `core/src/test/kotlin/br/com/ressonancia/core/CatalogueTextNumbersContractTest.kt` (A1-03)
- `core/src/test/kotlin/br/com/ressonancia/core/playtest/EnemyPressureProbeTest.kt` (A2-03/A2-04, opt-in)
- `core/src/test/kotlin/br/com/ressonancia/core/CalmariaConfigTest.kt` (A1-01)

## Arquivos alterados

- `core/src/test/.../playtest/DuoPlaytestHarness.kt`: `RunResult` ganhou `behaviorDigest` (com default; acumula eventos confirmados, fase/turno/Vida por turno resolvido e resultado final). Não altera o `digest` de estado existente.
- `core/src/main/.../adventure/AdventureEngine.kt`: textos da Taverna a partir de `config` (item 2); `when` exaustivo no voto e no desempate (item 3).
- `core/src/main/.../model/CombatModels.kt`: `hero`, `updateHero`, `planFor`, `updatePlan`, `brasaBonusPct` com `when` exaustivo (item 3).
- `core/src/main/.../model/EventsAndResults.kt`, `model/IdsAndEnums.kt` (`partner()`), `content/RulesetCatalogue.kt` (`ultimateDefinition`), `replay/TelemetryAndReport.kt` (`planningDurationMs`), `rules/EnemyRules.kt` (7 seletores rhen/ilsa), `rules/GameEngine.kt` (1 seletor de plano): `when` exaustivo (item 3).
- `core/src/main/.../rules/GameEngine.kt`: Calmaria lê `config.ilsaCalmariaSparks`; texto de resumo "Calmaria concedeu +N Centelha" idem (item 7); comentário de `validatePlan` corrigido (item 4).

## Por item

1. **A5-07 rede de segurança (feito primeiro).** Digest comportamental (SHA-256 de eventos confirmados + fase/turno/HP por turno + resultado final, sem depender do formato do save) para duo T.1 e T.2 (200 seeds do `pt2RunConfig`) e solo-bot T.2 (200 seeds x 2 rotas x 2 fogueiras = 800 linhas; o teste compara 25 seeds por padrão, `BEHAVIOR_DIGEST_SEEDS=200` compara todas). Referências gravadas com o código original (`compileKotlin` UP-TO-DATE na gravação), rodadas de novo e verdes. Regravar: `BEHAVIOR_DIGEST_WRITE=1` escreve em `core/build/reports/pt2/behavior-*.txt` sem comparar. `BOT_DIGEST_SEEDS=200` rodado antes e depois das edições: verde. O golden de esquema de `SaveSnapshot/AdventureState/PlaytestReport` (parte (b) de A5-07) NÃO foi feito: o pedido cobria só o digest comportamental.
2. **A2-01 (BUG) Taverna.** Os dois textos eram literais em `AdventureEngine.kt:39` e `:46` (só dois pontos existem no código; nenhum outro "35/45 de Vida" em core/app/server). Agora usam `config.ecoLoboMaxHp` e `config.sentinelaMaxHp`. Teste por ruleset suportado (texto bate com o catálogo e o combate criado tem os mesmos `maxHp`) e teste de T.1 byte-idêntico ao literal antigo.
3. **A5-01.** 17 seletores binários `if (X == RHEN) rhen else ilsa` e equivalentes trocados por `when` sem `else`. Um terceiro `HeroId` agora não compila nesses pontos. Ficaram como estão, de propósito, as condições que expressam mecânica exclusiva de um herói (promoção da Ilsa, Elo, Brasa no texto, bot) e `HeroId.ALL`/`listOf(RHEN, ILSA)` (não pedidos). Comportamento idêntico: goldens verdes.
4. **A1-05 limite de 2 sinais — PULADO (não era seguro).** A UI offline (`RessonanciaViewModel.togglePing`, `>= 2`) e a remota (`RemoteCombatActions.togglePing`, `takeLast(2)`) já limitam a dois, e as fixtures de save/visão têm no máximo 2. Mas `docs/playtest-coop-0.2.3.md` e o comentário antigo do `validatePlan` indicam que o cliente remoto anterior alternava sem limite; o servidor só recusa por `RemoteProtocol.VERSION` (hoje 2, igual ao do 0.2.2) e um CONFIRM sem plano revalida o plano guardado na sala (`RoomService.kt:284-288`). Um app antigo pode, portanto, ter plano com 3+ sinais em sala existente e passaria a receber 400 INVALID ou travar a confirmação. Não consegui provar que isso é impossível (não há histórico git; o 0.2.2 só é conhecido pelas fixtures de visão). Conforme a regra da tarefa, não mudei a validação (`GameEngine.kt` e `RoomService.kt:323` continuam com `PingType.entries.size`) e corrigi apenas o comentário. Decisão pendente do orquestrador: se aceitar quebrar clientes antigos, o patch é `maxPingsPerHeroTurn = 2` em `RulesetConfig` + as duas comparações + testes (motor: 3 sinais inválido; servidor: 400). A frase de `docs/playtest-coop-0.2.3.md` ("o servidor passa a limitar os sinais a dois") continua falsa no código; não editei docs.
5. **A1-03 texto x número.** `CatalogueTextNumbersContractTest`: para cada carta/rank, cada campo numérico não nulo do `CardRankSpec` tem de aparecer no texto, todo inteiro do texto tem de vir de um campo (1 liberado como contagem estrutural), efeitos booleanos precisam estar nomeados, e o resumo de alvo só cita 1 ou o nº de alvos da promoção. Supremos de Rhen (por ruleset, via `ultimateDefinition(config)`) e Ilsa, e palavras-chave (Chamuscar 10%/2/3, Estilhaçar 50%, "dois turnos seguintes" = `resistanceFutureTurnsAfterApplication`) por ruleset suportado. **Resultado: nenhuma divergência.** Ressalva: os textos das cartas são globais, só o Supremo de Rhen varia por ruleset; os dois rulesets têm os mesmos valores de Chamuscar/Estilhaçar/Resistência. Achado fora do escopo do teste (não corrigido): `TurnPlaybackAndAssistanceRules.kt` linhas 25, 32, 39, 265, 695 têm "+1 Centelha" e "teto de 2/turno" escritos à mão (conferem hoje com `ilsaCalmariaSparks`=1 e `sparkTurnCapPerHero`=2).
6. **A2-03/A2-04 sonda.** `EnemyPressureProbeTest`, só roda com `ENEMY_PRESSURE_PROBE=1` (`ENEMY_PRESSURE_SEEDS`, padrão 100); bot+bot em duas rotas x duas fogueiras; escreve `core/build/reports/enemy-pressure/enemy-pressure.md` e `.csv`. Nenhum código de produção. Resultado rodado com 100 seeds, T.2: vila, Rhen recebe 26,6% do dano bruto e Ilsa 73,4%; rastros, 100% em Rhen; Kael, Rhen 65,5%. Turnos sem dano inimigo (a primeira coluna inclui turnos que acabam em vitória antes de os inimigos agirem; a segunda é só com inimigos agindo): T.2 vila 48,6% (4,1%; T1 só 2,0% e T2 85%), rastros 78,4% (41,7%), Kael 54,2% (36,9%). T.1: vila 54,9% (0,6%), rastros 97,4% (46,4%), Kael 54,9% (38,0%). Leitura (hipótese, sem causalidade provada): o desvio de alvo que A2-04 descreve aparece nos números do bot (vila sobrecarrega a Ilsa, rastros só atinge Rhen). Números completos no `.md` gerado, que fica em `build` (não versionado).
7. **A1-01 (parcial).** `ilsaCalmariaSparks` agora é lido pelo motor (`repeat(config.ilsaCalmariaSparks)` em volta de `grantSparkIfEligible`; com 1 é idêntico) e o resumo "Calmaria concedeu +N". Teste: T.1/T.2 dão 1; `rulesetT2.copy(ilsaCalmariaSparks = 2)` dá 2; 3 é cortado pelo teto de 2/turno; 0 não dá. **Pulados:** `freeMovesPerTurn` (o plano só tem um campo `freeMove`: contar mais de 1 exige mudar o modelo serializado), `paidActionsPerTurn` nos laços fixos `0..2`/`take(3)` (`GameEngine.kt:648`, `CombatModels.kt` `normalizedPaidActions`, `BotPlanner.kt:79`, `RoomService.kt:322`: tamanho de plano é formato de save/rede) e `isPhase2 = hp <= maxHp/2` (propriedade sem config, usada pelo app: mudar a assinatura quebra o app). Carga máx./Especial/rank máx. não foram tocados.

## Prova do item 2 (digest T.2 não muda por causa do texto)

O texto está só em `SceneOptionProposal.mechanicalConsequencePt` dentro de `ValidatedScene` (gerado por `propose`, serializado na visão remota); `CommittedChoiceRecord` guarda apenas ids; `AdventureState` não contém o texto. Prova por execução: sonda temporária (removida) serializou com o mesmo JSON do harness (`prettyPrint`, `encodeDefaults`), antes e depois da edição, para T.1 e T.2: `ValidatedScene` da Taverna, `AdventureState` inicial e `AdventureState` após `commitChoice` de cada rota (seed 7).

- `AdventureState` (6 arquivos: estado inicial e as duas rotas, em T.1 e T.2): **idênticos byte a byte** antes/depois (`cmp`).
- `ValidatedScene` T.1: **idêntica**.
- `ValidatedScene` T.2: o `diff` mostra só as duas strings:
  - `Encontro contra 2 Eco-Lobos (35 de Vida cada).` passou a `(55 de Vida cada).`
  - `Sentinela de Lasca (45 de Vida) + Eco-Lobo (35 de Vida)` passou a `(70 de Vida) + Eco-Lobo (55 de Vida)`

Logo o golden de estado T.2 (`duo-5.0-T.2-seeds-1-200.txt`) NÃO precisou ser atualizado: `RulesetDigestRegressionTest` T.1 e T.2 e os digests comportamentais passaram sem regravação. Nenhum golden existente foi regravado nesta entrega.

## Pendências / riscos para o orquestrador

- Item 4 aguarda decisão (ver acima).
- `wire-schema-0.2.2.json` e a visão remota não foram tocados; o texto da Taverna na visão remota em T.2 agora mostra 55/70 (correção desejada).
- Só `:core` e `:server` foram compilados e testados; nada de app, APK ou aparelho.

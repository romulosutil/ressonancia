# V2 — implementação do ruleset candidato 5.0-T.3-cand2

27/10/2026. Operário V2. Só motor (`android/core`) e harness PT3 de teste. Nada foi medido em escala (isso é de outro operário) e nada foi jogado em aparelho. App e servidor não tiveram nenhum arquivo alterado.

## Resposta direta às perguntas de controle

- **Algum arquivo de `app/` ou `server/` mudou?** Não. (Eles recompilam contra o novo `core` e as suítes `:server:test` e `:app:testDebugUnitTest` passam.)
- **Algum golden mudou?** Não. `core/src/test/resources/digests/*` não foi tocado (mtimes anteriores à sessão) e os testes de digest de 200 seeds passam contra eles.
- **Algum default T.1/T.2 mudou?** Não. Todo campo novo tem default = comportamento T.2; o T.2 e o T3-MIN reproduzem, linha a linha e coluna a coluna (as originais), os CSV arquivados do harness (150 seeds, 15 pares: `identity_check.py` deu `identicas: True` para os dois).

## Registro

`RulesetCatalogue.rulesetT3Cand2`, versão `5.0-T.3-cand2`, `contentVersion = "0.3.0-cand2"`. Só em `candidateRulesets` (que agora tem v1 e v2). `supportedRulesets`, `defaultRuleset` (T.2), `rulesetFor`, `isSupported`, save, sala e handshake continuam recusando-o. O v1 (`rulesetT3Cand`) não mudou. Nada amarra `contentVersion` a candidatos (só `rulesetFor(versão, conteúdo)`, que é de suportados); a suíte inteira passou.

O v2 é `rulesetT3Cand.copy(...)` e o teste `v2NumbersAreTheRecommendationToTheAuthor` fixa, contra o T.2, que nada além do pedido mudou.

| Item | Campo | T.2 | v1 | **v2** |
|---|---|---:|---:|---:|
| M1a | `ecoLoboMaxHp` | 55 | 65 | **65** |
| sem M1b | `ecoLoboSecondWolfCycleOffset` | 0 | 1 | **0** |
| M2 | Kael ×1,75 (14 campos) | — | tabela do doc | **igual ao v1** |
| M3 | `furiaStartTurn` | 10 | 7 | **8** |
| M4 | `resonanceFixedDamage` | 100 | 130 | **130** |
| M5 | `resistanceFutureTurnsAfterApplication` | 2 | 3 | **3** |
| sem M6 | alvos da Lâmina F2 / 2º Golpe | HIGHEST_HP | LOWEST_HP | **HIGHEST_HP** |
| M7 | `kaelOpeningChargeRastros` / `Vila` | 0 / 0 | 1 / 0 | **2 / 0** |
| M8 | `campfireRestOpeningSparks` | 0 | 1 | **1** |
| M8 | `campfirePrepareHealAmount` | 20 | 10 | **10** |
| M8 | `campfirePrepareBridgeBonusFixed` | 4 | 2 | **4** |
| R1 | `retryVariesSeed` | false | false | **true** |
| E1 | `rhenImpetoMode` | OFF | OFF | **EVERY_OTHER_TURN** |
| E2/E3 | `cardOverrides` | vazio | vazio | **Elo e Investida** |

## Campos novos e defaults

`RulesetConfig`: `retryVariesSeed: Boolean = false` e `rhenImpetoMode: RhenImpetoMode = OFF` (enum novo `OFF / EVERY_TURN / EVERY_OTHER_TURN`, em `RulesetCatalogue.kt`).

`CombatState` (estado, não config): `rhenDealtDamageThisTurn: Boolean = false` e `rhenImpetoLastGrantTurn: Int = 0`, ambos com `@EncodeDefault(NEVER)`. Motivo: o `SaveRepository` e o protocolo remoto usam `encodeDefaults = true`, então um campo novo comum mudaria o JSON (e os digests, que serializam a `AdventureState`) de T.1/T.2. Com `NEVER` o campo some do JSON enquanto está no default, e só sai do default se `rhenImpetoMode != OFF`. O teste `impetoBookkeepingNeverReachesT1T2SerializedStates` confere que o JSON de T.1/T.2 não contém os nomes e que o estado do v2 faz ida e volta. Esta é a única mudança de modelo; está documentada no KDoc.

## R1 — semente variada no "Tentar de novo"

`AdventureEngine.retryCurrentCombatWithFullHp`:

- `retryVariesSeed = false`: exatamente o código anterior (`prevCombat.rng.initialSeed`).
- `true`: `retrySeedFor(base, nextAttemptNumber)` = um passo SplitMix64 (`DeterministicRng`) sobre `base + attemptNumber * 0x9E3779B97F4A7C15` (multiplicador ímpar de 64 bits). Sem relógio e sem RNG global.
- **Base escolhida:** `combatSeedForNode(adventure.seed, adventure.currentNode)` quando o nó é `ENCONTRO_ROTA` ou `COMBATE_KAEL` e o combate não é cenário de referência; senão, a seed do combate anterior. Por quê: da 2ª repetição em diante `prevCombat.rng.initialSeed` já é uma seed derivada; encadear faria a tentativa N depender do caminho. Assim a tentativa N é função só da aventura e do número da tentativa.
- **Número da tentativa** = `attemptCounter + 1`, que é global à aventura (conta também as repetições do encontro). Continua determinístico para os mesmos comandos; só não reinicia em Kael.
- O KDoc da função foi atualizado. `kaelOpeningFor` continua aplicado a toda tentativa (testado: Carga 2 e 1 Centelha em todas).

## E1 — Ímpeto do Rhen (semântica escolhida)

Reproduzi o harness antigo do PT3 (`applyImpeto`), que era ambíguo só em um ponto (o modo fraco não existia lá):

- **Condição de dano:** algum `DamageDealtToEnemy` do Rhen com `!isResonance && !isReaction` no turno que acabou (inclui o Supremo; exclui Ressonância e contra-ataque de Postura/Véu; não conta dano da Ilsa).
- **Quando:** início do turno seguinte, no passo 4b ao lado da Calmaria, depois da checagem que acende o U. Assim só acende o U no turno seguinte.
- **Teto e Brasa:** passa por `HandAndMergeRules.grantSparkIfEligible` (mesma função de todo ganho de Centelha), então **conta no teto de 2/turno** e **alimenta `careerSparksGained` (Brasa Crescente)**, como no PT3. Evento: o `SparkGained` existente, `sourcePt = "Ímpeto"`. Nenhum evento de rede novo.
- **Rhen Caído, Supremo pronto, medidor cheio:** nada, e sem evento de recusa (igual ao silêncio do PT3; chamo `grantSparkIfEligible` só quando o Rhen está elegível).
- **EVERY_OTHER_TURN (escolha minha):** "no máximo uma vez a cada 2 turnos" = cooldown real: não concede na abertura do turno seguinte a uma concessão (`rhenImpetoLastGrantTurn == próximoTurno - 1`). Uma recusa não consome o cooldown. Alternativa descartada: paridade do número do turno (bloquearia sem relação com a última concessão). Com Rhen causando dano todo turno: T2, T4, T6 recebem.
- O dano do turno fica no estado (não relido de eventos) porque o turno pode ser partido pela confirmação do descarte de excesso.
- Telemetria: a Centelha que já está na abertura do turno do Rhen passa a ser rotulada "Ímpeto" (para Ilsa continua "Calmaria"); em T.1/T.2 a lista do Rhen é vazia, sem mudança.
- Ajuda contextual: o tópico CENTELHAS acrescenta uma frase sobre o Ímpeto só quando o modo não é OFF.

## E2 / E3 — cartas por `cardOverrides`

Montadas a partir de `baseCards` com `copy` (só o que muda), em `rulesetT3Cand2`:

- **Elo Bronze:** `rhenNextAttackBonusFixed = 8`, texto "+8". **Elo Prata:** `promotionOnlyBronzeTargets = false` (qualquer carta não-Ouro do Rhen, +1 rank), texto "Promova 1 carta de Rhen em 1 rank, até Ouro.", resumo "1 ação · 1 carta de Rhen abaixo de Ouro". **Elo Ouro** é a mesma instância do T.2.
- **Investida Prata e Ouro:** `removesGuardBeforeHit = true` (Ouro, de todos os alvos atingidos; o motor já aplica por alvo antes do dano, como o Sol Absoluto). Dano e Guarda concedida inalterados. Textos "Remova a Guarda de um inimigo antes do golpe…" e "…de todos os inimigos antes do golpe…".
- **Regra única de promoção:** objeto novo `rules/EloPromotionRules` (`rankPromotable(spec, rank)` e `maxTargetRank(spec)`). Usado pela validação do motor, pela resolução, pela prévia (`PlanAssistanceRules`: alvos e aviso de fusão) e pelo bot (`BotPlanner.chooseEloAction`, ramos Prata e Ouro). O bot do Prata não está mais fixo em Bronze; quando o Prata aceita qualquer carta, desempata por "Ataque primeiro, maior rank primeiro, posição" (em T.1/T.2 só existem alvos Bronze, a chave empata e a ordem histórica se mantém). `PublicPromotionAssessment` ficou como está (é agnóstico de rank). Não há regra de dano nova no bot nem na prévia: ambos leem `previewCardHitAgainstEnemy` com o spec do ruleset.
- O texto da palavra-chave "Resistência" ("dois turnos seguintes") vem agora de `resistanceFutureTurnsAfterApplication` (`turnCountWordPt`): byte a byte igual em T.1/T.2 ("dois") e "três" no v1/v2. A dica do tópico ESTADOS ("T+2 … T+3") também passou a ler o número (igual em T.2).

## Harness PT3

- Braços novos (nenhum removido): `T3V2` (registrado; mesma garantia `configFor(estado) == config`), `V2-noR1`, `V2-noE1`, `V2-E1strong`, `V2-noE2`, `V2-noE3`, `V2-noE`, `V2-F7`, `V2-C1`, `V2-M8b` (bônus da Ponte 2, sem M8c), `V2-R140`.
- Perfil `coopni` (`Profile.COOP_NI`): igual ao coop, mas o Rhen nunca joga Investida (em `playable()`, no ruído e no caminho "jogar a carta promovida"); onde a escolheria, a regra normal escolhe outra carta ou passa.
- O `coopElo` do perfil coop agora lê `EloPromotionRules` (no T.2 o resultado é idêntico; no v2 o Elo Prata promove Prata).
- 4 colunas novas no fim do CSV: `impetoR`, `promoFromSilver` (promoções Prata→Ouro feitas pelo Elo Prata), `guardRemoved`, `investidaPlayed`. A coluna `attempt` já existia; `AdvRec.completed=false` continua contando arcos sem fim (A7) e o teste confere que nenhuma aventura some do CSV.

## Testes

Core 181 → **202** (+21: 20 em `RulesetT3Cand2Test`, +1 smoke do harness; 2 ignorados como antes). Server 43, app 125 (sem mudança). 0 falhas.

`RulesetT3Cand2Test` cobre: registro só como candidato; números dos itens 1–12 e "nada mais mudou contra o T.2"; defaults em T.1/T.2/v1 (retry false, Ímpeto OFF, Elo/Investida iguais à tabela base); texto da Resistência; R1 (seed muda por tentativa, derivada da seed do nó, determinística, attemptId novo, Carga/Centelhas de abertura em toda tentativa; sem R1 igual ao de antes em T.1/T.2/v1); Ímpeto (todo turno, sem dano, só dano da Ilsa, T.2/OFF, a cada 2 turnos em três padrões, Caído, Supremo pronto sem recusa, contra-ataque de Postura, conta no teto e na Brasa, JSON de T.1/T.2 sem os campos novos); Elo Bronze +8, Elo Prata promove Prata→Ouro no v2 e é recusado (com `PROMOTION_TARGET_RANK_INCOMPATIBLE`) no T.2, IDs e dono preservados; Investida Prata/Ouro remove Guarda no v2 e não no T.2, com Guarda concedida igual; prévia e motor dão os mesmos números; **bot, prévia e motor aceitam/recusam as mesmas promoções** (3 configs × 27 mãos, inclusive um config v2 com `cardOverrides` vazio, que também prova que nenhuma função interna lê o config errado); determinismo e donos das cartas.

`CatalogueTextNumbersContractTest` agora percorre também os candidatos (cartas dos overrides, Supremos e palavras-chave com "três"). `CoopPlaytestHarnessTest` ganhou o smoke dos 11 braços novos + `coopni` (impeto só nos braços com E1, `promoFromSilver` só com o Elo do v2, `investidaPlayed = 0` no coopni).

## Comandos rodados e resultado

```
BOT_DIGEST_SEEDS=200 BEHAVIOR_DIGEST_SEEDS=200 ./gradlew --offline cleanTest :core:test :server:test :app:testDebugUnitTest
  -> BUILD SUCCESSFUL (core 202 / server 43 / app 125; 0 falhas)
PT2_SEEDS=200 PT2_RULESET=5.0-T.3-cand2 PT2_LABEL=t3cand2 ./gradlew --offline :core:test --tests '*DuoPlaytestHarnessTest*' --rerun
  -> 0 violações em 200 seeds (149 vitórias, 51 DEFEAT_TREATABLE, só com RANDOM); digests em core/build/reports/pt2/digests-1-200-t3cand2.txt (não é golden)
./gradlew --offline :core:pt3Playtest -Ppt3Out=build/reports/pt3/v2smoke -Ppt3Variants=T2,T3-MIN,T3V2,V2-noR1,V2-noE1,V2-E1strong,V2-noE2,V2-noE3,V2-noE,V2-F7,V2-C1,V2-M8b,V2-R140 -Ppt3Seeds=20 -Ppt3Pairs=bot+bot,nov+nov,coop+coop,coopni+coopni
  -> todos os braços rodam (320 aventuras cada); sinais corretos: impetoR 0 nos braços sem E1 e ~1,5x no forte; promoFromSilver 0 sem E2; guardRemoved cai de 40 para 8 sem E3; investidaPlayed 0 em coopni
./gradlew --offline :core:pt3Playtest ... -Ppt3Variants=T2,T3-MIN (150 seeds, 15 pares) + scripts/playtest/identity_check.py contra os CSV arquivados
  -> identicas: True para T2 (18.000 lutas) e T3-MIN (18.138 lutas)
```

Esses números de 20 seeds são só prova de que os braços rodam; não são resultado de balanceamento.

## Desvios e pendências

- **Desvio (modelo):** foram necessários dois campos em `CombatState` para o Ímpeto (sem estado não há como saber "causou dano no turno anterior" depois do descarte de excesso, nem o cooldown do modo fraco). Protegidos com `@EncodeDefault(NEVER)`; formato de save/rede/digests de T.1/T.2 intacto (provado por teste e pelos digests).
- **Decisão minha, para o autor ratificar:** cooldown real no `EVERY_OTHER_TURN`; Ímpeto conta no teto de 2/turno e na Brasa (como no PT3); a tentativa N do R1 usa o contador global de tentativas da aventura; critério de alvo do Elo Prata do bot/coop (Ataque, maior rank, posição).
- **Não feito (de propósito):** medição completa dos braços; README/GDD/registro de validação (do orquestrador); `scripts/playtest/*.py` não foram adaptados aos nomes dos braços novos (`metas.py` e `arms_table.py` recebem os rótulos por argumento, mas as metas E1–E3 ainda não têm cálculo dedicado); o texto de cena e a UI do app não mencionam Ímpeto (o v2 não é alcançável pelo app).
- O v2 usa Carga de abertura 2 nos rastros; a frase de cena que cita a Carga (`AdventureEngine`, "Kael abre o combate com Carga N.") só aparece quando N > 0 e usa o número da config, mas não há teste de texto dedicado para N = 2.

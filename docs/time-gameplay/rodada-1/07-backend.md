# Rodada 1 · Backend (motor, bot, save e servidor)

20/12/2026. Diagnóstico somente leitura. Li o código, o `git diff` da J.5 e o contrato `docs/quebra-em-dupla-5.0-J.5.md`. **Não rodei testes:** tentei `:core:test --tests '*DuoBreak*'`, mas `:core:compileKotlin` falhou ao apagar `android/core/build/classes` (arquivo travado, provavelmente por um build concorrente). Os números de teste citados são os do ROADMAP (16/12).

## (a) Achados

| # | Sev. | Achado | Evidência |
|---|---|---|---|
| A1 | **Alta** | **O comportamento do inimigo está fixo no código.** Cada perfil é um ramo de `when (kind)` com um ciclo fixo de 3 passos e IDs de intenção em texto. Para criar um padrão novo, o Lobo Alfa mexeu em ~9 arquivos de core, app e servidor. É o gargalo da causa nº 1 da gameplay "vazia" (inimigos que repetem a mesma pergunta). | `EnemyRules.kt:100,161,220,274` (ciclos); Alfa em `GameEngine.kt:118-128`, `JourneyDirector.kt:491`, `ThreatCatalogue`, `EnemySkinCatalogue.pluralPt` (com um `if LOBO_ALFA` improvisado), `WorldVisualAssets` (4 pontos), `EnemyVisualSpec`, `LegacyViewCompat` |
| A2 | **Alta** | **Os harnesses medem o resultado, não a decisão.** `Metrics` registra Vida, dano, turnos e quedas (`CoopPlaytestHarness.kt:239-264`), mas nada diz quantas jogadas boas existiam no turno. Os perfis `coop`, `ego` e `nov` são heurísticas escritas à mão e precisam ser reensinados a cada regra. O próprio contrato conclui que "o primeiro critério mede mais o perfil que a regra" (§12). | `PlayerProfiles.kt:173-183` (a lógica de quebra teve de entrar no perfil); `DuoBreakMeasurementHarness.kt` cabeçalho |
| A3 | Média | **O bot tem horizonte de 1 turno e um orçamento curto:** feixe de 6 e 400 simulações por turno. Ele simula só o próprio plano, porque o do parceiro chega em branco. Qualquer mecânica que dependa de um acerto simultâneo do parceiro (Quebra, Sincronia) fica invisível à simulação e precisa de uma camada própria no comparador. A P16 continua aberta: a utilidade não valoriza a Centelha nem a fusão. | `BotUtilityCatalogue.kt:27,30`; `UtilityBotPlanner.kt:619,634` (`breakShortfall` inserido à mão na ordem de classes); ROADMAP P16 |
| A4 | Média | **Os rulesets se multiplicam.** `RulesetConfig` tem 86 campos planos e há 10 rulesets em um arquivo de 2.604 linhas. O bloco opcional `duoBreak` da J.5 é o padrão certo, mas ainda não é norma. | `RulesetCatalogue.kt:267`, `:283-2424` |
| A5 | Média | **Dois heróis estão fixos no código** (`HeroId` com 2 entradas, `state.rhen/ilsa`). Quando o Teo (0.8) chegar, "um de cada herói" passa a exigir os três sem que ninguém decida isso. | `IdsAndEnums.kt:6-11`; `DuoBreakRules.kt:186,192` |
| A6 | Baixa | O ID de intenção é texto repetido entre arquivos. Se alguém renomear `kael_juizo`, a quebra é desligada sem erro. | `DuoBreakRules.kt:43-44` × `EnemyRules.kt:233,297` |
| A7 | Baixa | A tabela de Vida máxima por tipo está duplicada. | `GameEngine.kt:118-128` × `JourneyDirector.kt:491` |

**Como uma regra entra hoje:** bloco no `RulesetConfig`, ruleset novo por `copy` registrado como candidata (o servidor recusa), guarda `config.x != null` no motor, estado `@EncodeDefault(NEVER)` e goldens provando que o antigo não mudou. Custo: efeito de carta P–M (`EffectOp` + intérprete + paridade); padrão de inimigo M–G (A1); mecânica cooperativa G (regra, bot, perfis, UI).

## (b) Diff da J.5 (core e servidor)

O diff está bem isolado. Conferi e não achei bug de regra nem quebra de determinismo:

- **Vazamento para rulesets antigos:** fechado. Os ganchos fazem retorno imediato sem `duoBreak` (`DuoBreakRules.kt:65,109`, `DamageAndEffectsRules.kt:435`). O `guardTargetOf` lê um mapa vazio por padrão. O campo `CombatState.duoBreak` é `NEVER` (`CombatModels.kt:479`).
- **Uma regra só:** sim. A decisão fica em `settleAction`, chamada ao fim de `executeSingleAction` (`GameEngine.kt:~1100`), que serve à resolução, à prévia e ao bot. Não há RNG, e a ordem segue a lista de inimigos.
- **Protocolo:** o servidor recusa "Quebrar" (`RoomService.kt:393`) e a J.5 é só candidata. `LegacyViewCompat` mapeia `LOBO_ALFA→ECO_LOBO` e `BREAK→ATTACK`.
- **Bot:** a `bridge-8` fica congelada por `Variant` (`UtilityBotPlanner.kt:98-101`). A `bridge-9` só entra com `duoBreak`.

| # | Sev. | Achado |
|---|---|---|
| J1 | Média | **A medição mistura dois efeitos.** A J.5 também sobe a Guarda do Cobrir da Sentinela de Lasca de 10 para 14 no nível 1 (+4 a +6 por nível) (`Journey.kt:966` × `:986`, aplicado em `:1048`). Em rastros e ravinas, a comparação J.5 × J.4 soma o efeito da quebra com esse reforço da Sentinela. |
| J2 | Média (futuro) | A5 aplicado à quebra: `progress` usa `HeroId.entries` e `rhen/ilsa`. |
| J3 | Baixa | `EnemyBlowBroken` usa `kind.displayName`, não o nome da skin. Se a regra chegar a Voltéria, o texto mostra o nome do perfil. |
| J4 | Baixa | Depois que o Alfa cai, todo `settleAction` do turno recalcula `deadCallers` e copia o estado. Não duplica evento, porque `disperse` filtra os já cancelados, mas trabalha sem necessidade. |
| J5 | Info | O caso do novato com bot (caravana de 24–29% para 40–41%, §12) depende só de `findBreakGoal` (`UtilityBotPlanner.kt:245`) exigir o sinal. A DQ-4 custa P no backend, mas pede uma política nova (`bridge-10`) para não mudar a `bridge-9`. |

## (c) Propostas

**BE-1 · Sonda de decisões** (M)
- *Problema:* não há número para "turno interessante" (A2).
- *Mudança:* harness opt-in sobre `planDetailed`/`PlanSummary` (já guarda as utilidades avaliadas) que mede por turno: planos viáveis distintos (dentro da margem de histerese, com alvo × verbo diferentes); dominância (o melhor plano é o "maior dano impresso" do `nov`?); sensibilidade à intenção (o melhor plano muda com as intenções mascaradas?); ganho do sinal do parceiro.
- *Arquivos:* `core/src/test/.../playtest/DecisionProbe.kt` (novo), sem tocar `main`.
- *Teste que prova:* sementes fixas na J.4 com valores travados; J.5 × J.4 na caravana com diferença significativa.
- *Risco:* métrica relativa ao bot: mede opções, não diversão.

**BE-2 · Padrões de inimigo como dados** (G)
- *Problema:* A1.
- *Mudança:* um `EnemyPatternCatalogue` com ciclos montados de modelos (dano com regra de alvo, Guarda a aliado, fortalecer, golpe carregado com Quebra N, chamado), lidos por um intérprete único e ativado só pelo bloco do ruleset. Os ramos `when` atuais ficam intactos para os rulesets antigos, como foi feito com `LegacyCardCompiler` + `EffectInterpreter`. Na mesma entrega, `maxHpOf(kind, config)` vira uma função só (resolve A7) e os IDs viram constantes (A6).
- *Teste que prova:* teste de paridade em que os perfis da J.4 escritos como dados geram digests idênticos aos do `when`, com todos os goldens inalterados.
- *Risco:* desvio de golden. Mitigação: o caminho legado continua sendo o padrão.

**BE-3 · Perfis derivados do bot** (M)
- *Problema:* cada regra exige reensinar as heurísticas, e o portão mede o perfil (A2).
- *Mudança:* `coop` e `ego` passam a ser o `UtilityBotPlanner` com pesos variantes (`UtilityWeightVariants` já existe em `PlayerProfiles.kt:91`), ruído determinístico de erro e a opção de ler ou não os sinais. O `nov` heurístico fica como piso.
- *Teste que prova:* no J.4, os novos perfis reproduzem a ordem dos resultados `coop` > `ego` > `nov` dentro de uma tolerância. No J.5, aprendem a quebra sem código de perfil.
- *Risco:* perfis competentes demais. Calibrar o ruído.

**BE-4 · Bancada única de experimentos** (M)
- *Problema:* 8 harnesses, um por etapa (`J4Measurement`, `DuoBreakMeasurement`, `DuoBreakTuning`, `SidegradeParity`…).
- *Mudança:* um `ExperimentRunner` recebe ruleset candidato + sobreposição de encontros + pares + sementes pareadas contra a base, e devolve CSV + md com as métricas padrão e as da BE-1. Os harnesses antigos ficam onde estão, porque alimentam goldens.
- *Teste que prova:* com poucas sementes, ele reproduz os números da medição r1 da J.5.
- *Risco:* nenhum para os goldens se nada for apagado.

**BE-5 · Ganchos de objetivo cooperativo no bot** (M)
- *Problema:* cada mecânica cooperativa vira campos e camadas soltas em `Node` e no comparador (A3).
- *Mudança:* uma interface `CoopGoal` (déficit obrigatório + bônus ponderado) avaliada sobre o estado simulado. A quebra vira o primeiro objetivo. A camada de classe é uma só: a soma dos déficits.
- *Teste que prova:* a `bridge-9` produz planos idênticos antes e depois (`UtilityBreakTest`, rastros de decisão iguais).
- *Risco:* tocar o comparador. A `bridge-8` não usa nenhum objetivo.

**BE-6 · Molde de ruleset candidato** (P)
- *Problema:* o padrão da J.5 (bloco opcional, encontros por chave de luta, `PingType.availableIn`) não é norma escrita.
- *Mudança:* teste-molde para candidatas (goldens antigos idênticos, servidor recusa, estado novo não serializado fora dela, sinais e inimigos novos recusados fora dela) e helper `heroesStanding(state)` para o Teo (A5/J2).
- *Teste:* o molde aplicado a J.5 e T.3-cand4. *Risco:* baixo.

Ordem sugerida: BE-6 e BE-1 primeiro, porque são baratas e dão métrica já na rodada 2. Depois BE-3 e BE-4, e então BE-2 e BE-5 para dar escala.

## (d) O que NÃO mexer

- O caminho único de dano (`computeHeroHitAgainstEnemy`/`applyHeroDamageToEnemy`) e a semântica de `countsForSync`, que hoje é compartilhada por Sincronia e Quebra.
- As configs T.1/T.2/J.1/J.2/J.4 e seus goldens (`RulesetDigestRegressionTest`, `J4DigestGoldenTest`, `VolteriaDigestGoldenTest`, `JourneyDigestGoldenTest`, `BehaviorDigestGoldenTest`).
- `EnemyIntention` e o esquema de fio 0.2.2. Campos novos vão para estado lateral com `@EncodeDefault(NEVER)`, como fez a J.5.
- A ordem de sorteios do `DeterministicRng` (laço do d6 de Kael), `RemoteProtocol` e `LegacyViewCompat`, exceto pelo mapeamento.
- As políticas `bridge-7` e `bridge-8` (e a `bridge-9` depois de medida): uma mudança de comportamento vira uma política nova.
- O registro `supportedRulesets`: uma candidata só entra nele depois de passar no portão.

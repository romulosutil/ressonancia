# Etapa 1 da 0.6.0 — Efeitos das cartas como dados (sem mudar comportamento)

Você vai trabalhar no repositório `C:\Users\sutil\dev\Pessoal\rpg-coop` (jogo de cartas cooperativo, Android, Kotlin). O motor puro fica em `android/core` (sem Android). Responda e comente em português; identificadores de código em inglês, como o código atual.

## Objetivo

Substituir a resolução de cartas escrita por ID (`GameEngine.resolveCardPlayEffect`, um `when (playedStack.abilityId)` com ramos próprios para Postura, Véu, Elo e um ramo genérico) por três peças:

1. `EffectOp`: lista selada de operações (dados).
2. `LegacyCardCompiler`: transforma `CardDefinition` + `CardRank` (a definição **do ruleset em uso**) na lista de ops daquele rank. É o único lugar novo que pode olhar `CardAbilityId`.
3. `EffectInterpreter`: executa as ops sobre o `CombatState` e emite os `CombatDomainEvent`. Não pode citar nenhum `CardAbilityId`.

**Critério central: comportamento idêntico.** Mesmo estado final, mesmos eventos, na mesma ordem e com os mesmos textos, para toda carta, rank e ruleset. Os goldens existentes não podem mudar e nenhum arquivo em `core/src/test/resources/digests/` pode ser editado.

O motivo: as próximas cartas (Bigorna Firme = Postura, Runa da Fissura = Inspiração, Ponte de Geada = Ponte) só funcionam quando o motor ler ops em vez de IDs. **Não crie essas cartas nesta etapa.**

## Leia antes de mexer

- `AGENTS.md` (regras do projeto: determinismo, efeito confirmado uma vez, motor separado da UI, números só no catálogo central).
- `docs/etapa-cartas-0.6-arquitetura.md` §2, §3 (lista de ops), §6 item 1, §7 (testes).
- `docs/eras-e-economia-0.6.md` §2.6 (por que isso destrava as três cartas).
- Código:
  - `android/core/src/main/kotlin/br/com/ressonancia/core/rules/GameEngine.kt`: `resolveCardPlayEffect` (~linha 1604 até ~2060), o chamador (~1440–1602), validação `validatePlannedAction` (~linhas 190–290) e a checagem de Ponte (~1076).
  - `.../content/RulesetCatalogue.kt`: `CardRankSpec`, `CardDefinition`, `cardDefinition(abilityId, config)` (atenção: `config.cardOverrides` muda números por ruleset).
  - `.../rules/DamageAndEffectsRules.kt`, `HandAndMergeRules.kt`, `EloPromotionRules.kt` (reuse, não reescreva).
  - `.../rules/PlanAssistanceRules.kt` (prévia e texto do plano, também com `when` por ID).
  - Testes de referência: `core/src/test/kotlin/.../playtest/RulesetDigestRegressionTest.kt`, `BehaviorDigestGoldenTest.kt`, `BotAdventureDigestProbeTest.kt`, `JourneyPlaytestHarness.kt`, `GameEngineCharacterizationTest.kt`.

## Passo 0 — Golden da J.1 ANTES de tocar no motor

Hoje só T.1 e T.2 têm golden. As 5 cartas alternativas (Lâmina Ascendente, Brado Rubro, Lança de Cristal, Nevasca Fina, Geada Protetora) só existem no ruleset `RulesetCatalogue.rulesetJ1`, então sem golden J.1 elas ficam sem rede.

1. Com o código **ainda intacto**, crie `JourneyDigestGoldenTest` (em `core/src/test/kotlin/.../playtest/`) que roda `JourneyPlaytestHarness` com J.1 em todos os cenários existentes, seeds 1..50 no mínimo, e compara cada `digest` completo com `core/src/test/resources/digests/journey-5.0-J.1-seeds-1-50.txt`. Siga o padrão de `RulesetDigestRegressionTest` (variável de ambiente para gravar, relatório em `build/reports/pt2`).
2. Garanta que algum cenário use deck com cartas alternativas; se nenhum usar, acrescente um cenário de teste que use (sem mudar os cenários existentes).
3. Grave o arquivo, rode o teste duas vezes e confirme que passa. Só depois disso comece o Passo 1.

## Passo 1 — Ops, compilador e interpretador

Arquivos novos sugeridos em `.../core/rules/effects/` (ou `content/` para o compilador, se ficar mais coerente): `EffectOp.kt`, `LegacyCardCompiler.kt`, `EffectInterpreter.kt`.

**Restrições de modelo:**
- Não adicione campos serializados em `CardRankSpec`, `CardDefinition`, `CombatState` nem em nenhum save ou protocolo. O compilador é uma função pura chamada na hora (pode ter cache por `(ruleset, abilityId, rank)`, se for determinístico).
- Não mude `CardRankSpec` nem os números do catálogo.
- O interpretador lê só ops e `CardType`; nada de `CardAbilityId`.

**Ops mínimas** (pode refinar nomes, mas cubra tudo o que o código faz hoje):
- `Damage(amount, target = CHOSEN_ENEMY | ALL_ENEMIES, removesGuardBeforeHit)`
- `SplashOthers(amount)` (a "onda" de `secondaryEnemyDamage`)
- `Scorch(stacks)`, `Freeze`, `Stun`, `Shatter` (pós-dano, no alvo principal)
- `GainGuard(amount, target = SELF | PARTNER | CHOSEN_HERO | ALL_STANDING_HEROES)`
- `Reflect(amount)` (Véu, no herói escolhido, por `max`)
- `DebuffShield` (proteção do Véu Ouro)
- `Posture(provoke, reductionPct, counterAttack, debuffImmunity)` (mescla por `max` / `or`, como hoje)
- `PartnerNextAttackFixed(amount)` (Elo Bronze; hoje grava em `nextAttackBonusFixed` de Rhen)
- `Promote(maxTargets, onlyBronzeTargets)` (Elo Prata/Ouro; reuse `EloPromotionRules.rankPromotable`)
- `ExileStackOnPlay`
- Um marcador de limite por turno para Inspiração (hoje `eloResolvedThisTurn`), mais um `requiresPartnerStanding` para as cartas que hoje falham inteiras se Rhen estiver Caído.
- Um descritor de **anúncio** (`ActionExecuted`): momento (antes ou depois dos efeitos) e modelo de texto.

**Armadilhas que o interpretador precisa reproduzir exatamente** (leia o código e confirme cada uma):
1. Ordem de eventos: no ramo genérico, o `ActionExecuted` ("X jogou Nome (Rank).") sai **antes** do dano; em Postura, Véu e Elo, ele sai **depois** dos efeitos. Os textos diferem ("jogou", "ativou", "protegeu a dupla com", "concedeu Guarda a", "Ilsa inspirou Rhen (+N no próximo Ataque deste turno).", os dois textos de resumo do Elo Prata/Ouro). Mantenha-os byte a byte.
2. `ALL_ENEMIES`: congela a lista de vivos antes do laço, para quando `phase != PLANNING`, e **não** aplica status nem onda.
3. Alvo único: `resolveLivingEnemyTarget` com fallback; status só se `phase == PLANNING` depois do dano, na ordem Scorch → Freeze → Stun → Shatter (Freeze falhar por Resistência não bloqueia Shatter). Onda depois disso, em ordem, com rótulo `"· onda"`, `isBridgeCard = false`, sem remover Guarda.
4. Perk "Gelo e Brasa": só se o Freeze pegou, o herói é Ilsa e `modifiers.freezeFollowupPct > 0`.
5. Depois dos efeitos, mesmo sem alvo válido: se a carta é `ATTACK`, zera `nextAttackBonusFixed` do herói; consome o perk "Brasa Rancorosa" (Rhen, `grudgeArmed`) com o mesmo evento; Guarda própria se o herói não está Caído; Guarda do parceiro fixo se o parceiro não está Caído.
6. `allyGuardGain` tem **dois sentidos**: Brado/Geada dão ao parceiro fixo; Véu Bronze/Prata dá ao herói escolhido (`HeroTarget`, padrão = quem jogou). O compilador resolve isso gerando alvos diferentes.
7. Véu: o Ouro é detectado por `rank == GOLD` (não pelo spec), aplica `veilDebuffProtection = true` em cada herói em pé (Rhen e depois Ilsa) e o rótulo do evento é `"Nome (Ouro)"`. Bronze/Prata com alvo Caído emite `ActionFailed(TARGET_HERO_FALLEN, costSpent = true)` e nenhum `ActionExecuted`. O evento `GuardGainedByHero` sai mesmo com quantidade 0.
8. Elo: marca `eloResolvedThisTurn = true` **antes** de checar Rhen Caído; Rhen Caído → `ActionFailed` e fim. Promoção: alvos cortados em `promotionMaxTargets`, `PromotionInvalid` com `"nenhum"` se vazio, pula pilha já promovida, em trânsito ou de rank incompatível, cada um com o seu motivo.
9. Exílio (`exilesEntireStackOnPlay`) e o descarte continuam no chamador, como hoje.
10. Determinismo: nenhuma iteração sobre `Set`/`Map` sem ordem definida; nada de aleatório novo.

## Passo 2 — Tirar os IDs do motor, da validação e da assistência

Troque por checagem de tipo ou de op, sem mudar o resultado com as cartas atuais:
- `GameEngine.kt` ~198 e ~1076: `abilityId != PONTE_FLAMEJANTE` → "a carta não é do tipo `BRIDGE`".
- ~245 (Véu com alvo Caído), ~251–287 (regras do Elo na validação), ~1486 (limite de 1 Elo por turno): derive das ops (ex.: "tem `Promote` ou `PartnerNextAttackFixed`", "tem marcador de limite de Inspiração", "tem `GainGuard(CHOSEN_HERO)`").
- `PlanAssistanceRules.kt` (linhas com `CardAbilityId.*`: ~204–297, ~360–362, ~423, ~468–489): mesmo princípio. A prévia tem que continuar usando a mesma função de dano do combate.

**Fora do escopo (não toque):** `bot/BotPlanner.kt`, `PublicPromotionAssessment.kt`, os bots congelados `FrozenBotPlanner*` dos testes, `TurnPlaybackBuilder.kt` (sons por ID), UI do app, servidor, catálogo de números, coleção/saves. Esses viram etapas próprias. Liste no relatório os `CardAbilityId.` que sobraram fora de `LegacyCardCompiler`.

## Passo 3 — Testes novos

1. **Paridade com oráculo legado** (`EffectInterpreterParityTest`): copie a função antiga `resolveCardPlayEffect` **literalmente** para um arquivo de teste (`LegacyCardPlayOracle.kt`) e exponha o novo caminho por uma entrada `internal`. Para cada ruleset em uso (`rulesetT1`, `rulesetT2`, `rulesetJ1`), cada `CardAbilityId` presente no ruleset e cada rank, gere **1000 estados por seed** e compare `(estado final, lista de eventos)` com igualdade de data class. Os geradores precisam cobrir: alvo pedido vivo, morto e inexistente; inimigo com Guarda e com Resistência; vários inimigos (inclusive alvo morrendo no meio do laço); fim de combate durante o dano; herói e parceiro Caídos; `nextAttackBonusFixed > 0`; perks `freezeFollowupPct` e `grudgeArmed` ligados; Postura repetida; Véu em si, no parceiro e no parceiro Caído; Elo com Rhen Caído, sem alvos, alvo ausente, em trânsito, rank incompatível, duplicado e mais alvos que o máximo. Use o próprio `DeterministicRng`.
2. **Compilador**: um teste que imprime as ops de cada carta × rank × ruleset e compara com um golden de texto (novo arquivo em `resources/digests/`, gravado por você nesta etapa).
3. **Interpretador sem IDs**: um teste que lê o código-fonte de `EffectInterpreter.kt` e falha se aparecer `CardAbilityId.`.

## Como rodar

Windows, sem rede (use `--offline`):

```
.\android\gradlew.bat -p android :core:test --offline --no-daemon --console=plain
```

No fim, rode também a bateria completa do README:

```
.\android\gradlew.bat -p android :core:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --offline --no-daemon --console=plain
```

## Regras de trabalho

- O projeto **não é um repositório git**: não rode `git init`, não crie branches nem worktrees. Não apague nada em `.work-backups/`.
- Não altere goldens existentes. Se algum digest divergir, o erro está no código novo: corrija o código, nunca o golden.
- Não implemente outra regra de dano; reuse `DamageAndEffectsRules`.
- Não deixe o ramo antigo vivo no código de produção (ele só existe no oráculo de teste).
- Não atualize README nem docs de design; isso fica para o fechamento da 0.6.0.

## Pronto quando

- `resolveCardPlayEffect` delega ao interpretador e não tem mais `when` por ID.
- Nenhum `CardAbilityId.` em `EffectInterpreter.kt`, nas linhas de validação citadas nem em `PlanAssistanceRules.kt`.
- Goldens T.1, T.2, comportamentais, do bot e o novo J.1 passam sem edição.
- Paridade de 1000 seeds por carta × rank × ruleset passa.
- A bateria completa do README passa.

## Relatório final (formato obrigatório)

1. Arquivos criados e alterados, com uma linha sobre cada.
2. Lista final de ops e, para cada carta atual, as ops por rank.
3. Saída resumida de cada comando gradle (tarefas, testes executados, falhas = 0, tempo).
4. Quantos casos a paridade comparou, por ruleset.
5. Ocorrências de `CardAbilityId.` que sobraram fora do compilador (arquivo:linha) e por que ficaram.
6. Qualquer comportamento estranho do código antigo que você reproduziu de propósito (ex.: texto "Ilsa inspirou Rhen" fixo).
7. O que não foi feito ou não foi verificado.

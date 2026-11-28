# Etapa 2 da 0.6.0 — As três cartas do Presente (motor por dados, ruleset J.2 e paridade de sidegrade)

Você vai trabalhar no repositório `C:\Users\sutil\dev\Pessoal\rpg-coop` (jogo de cartas cooperativo, Android, Kotlin e Compose). O motor puro fica em `android/core` (sem Android). Responda e comente em português; identificadores de código em inglês, como o código atual.

> **Ordem das etapas.** A Etapa 0 dizia que a coleção v2 e a economia por descoberta (chave `ach:`, Crônica) seriam a Etapa 2. Elas passam para a **Etapa 3**: o orçamento `r(Presente) = 0,30` só fecha com as 9 cartas compráveis (eras-e-economia §2.6), e as cartas novas dependem do motor da Etapa 1, ainda fresco. Nesta etapa a economia não muda: preço 40, primeira compra 20, mesmas chaves do livro-razão.

## Objetivo

Colocar no jogo, **só no modo local**, as três cartas novas do Presente (`docs/eras-e-economia-0.6.md` §2.6), cada uma alternativa a uma carta-base que hoje não tem alternativa:

| id | Nome | Dono | Tipo | `alternativeTo` | Bronze / Prata / Ouro (B) |
|---|---|---|---|---|---|
| `bigorna_firme` | Bigorna Firme | Rhen | Postura (`POSTURE`) | `postura_leao` | B: até o fim do turno, Rhen recebe 30% menos dano e ganha 4 de Guarda. P: 40%, 6 de Guarda; Ilsa ganha 4 de Guarda. O: 50%, imune a efeitos negativos; 8 de Guarda em cada herói. **Sem Provocar e sem contra-ataque.** |
| `runa_da_fissura` | Runa da Fissura | Ilsa | Inspiração (`INSPIRATION`) | `elo_inspiracao` | B: aplique Estilhaçar a um inimigo (sem dano). P: 4 de dano e Estilhaçar. O: 6 de dano e Estilhaçar; o próximo Ataque de Rhen neste turno +4. **Sem promoção e sem Exílio.** Conta como o Elo/Inspiração do turno. |
| `ponte_de_geada` | Ponte de Geada | Ponte | Ponte (`BRIDGE`) | `ponte_flamejante` | B: 7 de dano e 3 de Guarda a quem jogou. P: 11 e 5 de Guarda. O: 16, Congelar o alvo respeitando Resistência, 6 de Guarda. Pode ser enviada à dupla. |

Textos de troca ("Troca: ganha X, perde Y") e arquétipo estão na tabela da §2.6. Raridade (só moldura): Bigorna Comum, Runa Rara, Ponte de Geada Rara.

As cartas entram por **dados** (catálogo + compilador). O intérprete não ganha ramo por carta.

## Leia antes de mexer

- `AGENTS.md` (determinismo, efeito confirmado uma vez, motor separado da UI, números só no catálogo central).
- `docs/eras-e-economia-0.6.md` §2.3, §2.6 (cartas, regra da Ponte da dupla, aprovada como D).
- `docs/cartas-mundos-0.6.md` §1 ("Regra de design de cada carta nova"), §4.2 e §7.1 (paridade de sidegrade: método, métricas e critérios B).
- `docs/etapa-cartas-0.6-arquitetura.md` §3 (`CardDef` com `alternativeTo`, `tradeoffTextPt`, `rarity`), §5 item 3 (ruleset `5.0-J.2` só offline; separar local e remoto), §7.
- `docs/prompts-0.6.0/etapa-1-effect-interpreter.md` (o que a Etapa 1 fez e as regras de paridade).
- Código:
  - `core/.../rules/effects/` (`EffectOp`, `LegacyCardCompiler`, `EffectInterpreter`) e as redes da Etapa 1 em `core/src/test/.../rules/`: `effects/EffectInterpreterParityTest` (oráculo `LegacyCardPlayOracle`, 222.000 casos em T.1, T.2, J.1, candidatos e J.1 nível 3 com bênçãos; golden `card-ops-5.0.txt`), `PlanAssistanceParityTest` (oráculo `LegacyPlanAssistanceOracle`; a única diferença aceita é o texto "(exige Bronze/Prata)" do Elo Prata) e `RulesSourceHasNoAbilityIdBranchTest`. Os goldens novos seguem `playtest/GoldenDigestFiles.kt`: arquivo ausente falha, e só a variável própria de cada golden grava em `src/`.
  - `core/.../rules/EloPromotionRules.kt` (fonte única da regra de promoção: `rankPromotable(onlyBronzeTargets, rank)`, `maxTargetRank(onlyBronzeTargets)`).
  - `core/.../content/RulesetCatalogue.kt` (`CardDefinition`, `CardRankSpec`, `rulesetJ1`, `journeyRuleset`, `cardsFor`, `candidateRulesets`, montagem de deck nas linhas que acrescentam `PONTE_FLAMEJANTE`), `CollectionCatalogue.kt`, `DeckRules.kt`, `Synergy.kt`, `Journey.kt`.
  - `core/.../model/IdsAndEnums.kt` (`CardAbilityId`).
  - `core/.../rules/GameEngine.kt` (validação e a prévia de dano que lê `rankSpec.baseDamage`/`secondaryEnemyDamage` direto), `PlanAssistanceRules.kt`, `HandAndMergeRules.kt`, `DamageAndEffectsRules.kt`, `EloPromotionRules.kt`.
  - `core/.../bot/BotPlanner.kt`.
  - App: `ui/WorldVisualAssets.kt` (arte por carta), `ui/CombatTouchDrag.kt`, `ui/CollectionScreen.kt`, `ui/DeckSelectionScreen.kt`, `remote/RemoteJourney.kt`, `remote/RemoteViewModel.kt`, `ui/RessonanciaViewModel.kt` (nova jornada).
  - Testes de referência: `core/src/test/.../playtest/` (`RulesetDigestRegressionTest`, `BehaviorDigestGoldenTest`, `BotAdventureDigestProbeTest`, `JourneyDigestGoldenTest`, `JourneyPlaytestHarness`), `JourneyTextNumbersContractTest`, `JourneyCardsAndCollectionTest`.

## Passo 0 — Rede de segurança

Rode `:core:test` antes de começar e confirme que tudo passa (estado de entrada: 317 testes no core, 0 falhas, 2 ignorados; 220 no app). O Gradle não reexecuta um teste só porque uma variável de ambiente mudou: use `--rerun` ao gravar ou conferir goldens. Todos os goldens existentes (`core/src/test/resources/digests/`, inclusive os J.1 e `card-ops-5.0.txt`) **não podem mudar** nesta etapa, com uma exceção: `card-ops-5.0.txt` pode ganhar linhas novas para J.2, mas nenhuma linha existente pode mudar. Se um golden existente divergir, o erro está no código novo.

## Passo 1 — Compilador por dados (sem mudar comportamento)

A revisão da Etapa 1 deixou estes pontos para cá. Corrija-os **antes** de criar as cartas, com a paridade contra o oráculo e todos os goldens passando sem edição:

1. **Decidir por `CardType` + campos do spec, não por `when(abilityId)`.** O compilador só pode olhar o ID onde o dado não distingue, e cada ramo por ID restante ganha um comentário dizendo por quê. Caso conhecido: no Véu Bronze/Prata, `allyGuardGain` vai para o herói **escolhido**, enquanto em Brado e Geada vai para o parceiro fixo (todos são `GUARD`). Prefira um campo novo de catálogo (não serializado em save), por exemplo `allyGuardTarget = PARTNER | CHOSEN_HERO`, a um ramo por ID. Véu Ouro e Elo Prata/Ouro devem sair do spec (`allHeroesGuardGain`/`appliesVeilDebuffProtection`, `promotionMaxTargets`, `rhenNextAttackBonusFixed`), não de `rank == GOLD`.
2. **Nenhum campo do spec é ignorado em silêncio.** Todo ramo consome todos os campos não nulos e não zero do `CardRankSpec`, ou o compilador falha (`require`) com o nome do campo. Hoje o ramo da Postura ignora `selfGuardGain`, `allyGuardGain` e `allHeroesGuardGain`, e o ramo `hitsAllEnemies` ignora os status. `ExileStackOnPlay` sai de `exilesEntireStackOnPlay` em qualquer ramo. Um teste roda o compilador sobre todas as cartas × ranks × rulesets (incluindo os candidatos) e confere essas regras.
3. **`Damage` só com `amount > 0`.** `Damage(0)` gera um golpe fantasma (`DamageDealtToEnemy` com 0 e gatilho de perks). `Shatter`, `Freeze`, `Stun` e `Scorch` sem `Damage` antes miram o alvo resolvido (`resolveLivingEnemyTarget`) e respeitam as mesmas regras de Resistência.
4. **Consumo do bônus de Ataque como op explícita** (`ConsumeAttackBonuses`), emitida pelo compilador logo depois das ops de dano quando `cardType == ATTACK`. Hoje o intérprete consome dentro de `GainGuard`, então uma lista com `GainGuard` antes de `Damage` perderia o bônus.
5. **`RequireHeroStanding(PARTNER)` só para cartas cujo efeito inteiro é no parceiro** (o Elo atual). Numa carta que também tem dano ou status, como a Runa Ouro, com o parceiro Caído a parte do parceiro é pulada em silêncio e o resto resolve. A validação (`GameEngine.validatePlannedAction`) e a assistência (`PlanAssistanceRules`) seguem a mesma regra: hoje "parceiro Caído impede jogar" está preso ao marcador do Elo.
6. **Renomear o marcador de limite** `MarkEloResolvedThisTurn` → `MarkInspirationUsedThisTurn`, emitido para toda carta `INSPIRATION`. O campo de estado (`eloResolvedThisTurn`) **não muda de nome** (é serializado). Os textos ao jogador continuam dizendo "Elo de Inspiração" quando a carta é o Elo; para outra Inspiração use o nome da carta (ex.: "Limite de 1 Inspiração por turno já atingido no plano.").
7. **Anúncio.** O momento do `ActionExecuted` é a posição da op na lista; `LegacyCardCompiler.checkAnnouncement` já exige exatamente um `Announce`, `BEFORE_EFFECTS` no índice 0 e nada além de `ExileStackOnPlay` depois de um `AFTER_EFFECTS`. Mantenha essa checagem. Os estilos de anúncio do Elo ("Ilsa inspirou Rhen…", resumos de promoção) ficam só para cartas com `Promote` ou com `PartnerNextAttackFixed` **sem** dano. Use `displayName` dos heróis em vez de "Ilsa"/"Rhen" fixos (o texto atual fica idêntico). Toda lista tem exatamente um `Announce`.
8. **Uma resolução de herói-alvo**: `resolveHeroTargets(spec): List<HeroId>`, usada por `GainGuard`, `Reflect`, `DebuffShield` e `RequireHeroStanding`, sem caso que caia em "quem jogou" por omissão. Mantenha a regra de evento atual de cada caso (a paridade decide).
9. **Prévia de dano lendo as ops.** `GameEngine` (prévia, ~linhas 546–600) e `PlanAssistanceRules` hoje leem `rankSpec.baseDamage`, `secondaryEnemyDamage`, `selfGuardGain`, `appliesFreeze` etc. direto. Passe a derivar das ops (`Damage`, `SplashOthers`, `GainGuard`, status), sempre pela mesma função de dano do combate (`DamageAndEffectsRules.computeHeroHitAgainstEnemy`). O texto da prévia das cartas atuais não pode mudar.
10. **Regra de promoção fora do motor:** o app ainda tem cópias próprias em `app/.../ui/CombatDecisionDialogs.kt` (~93 e ~367), e o harness de teste em `core/src/test/.../playtest/DuoPlanningEmulation.kt` (~128). Troque por `EloPromotionRules`.

O teste "sem ID" (`RulesSourceHasNoAbilityIdBranchTest`) já cobre `rules/` inteiro; não afrouxe. Rode as duas paridades (resolução e assistência ao plano) e todos os goldens. Só depois siga.

## Passo 2 — Ruleset `5.0-J.2` e regra da Ponte da dupla

1. **`rulesetJ2`** = J.1 + as três cartas em `collectibleAbilities`, com `rulesetVersion = "5.0-J.2"` e `contentVersion` novo. Os números das outras cartas não mudam.
2. **Separar local de remoto** (arquitetura §5 item 3): `localJourneyRuleset = rulesetJ2` e `remoteJourneyRuleset = rulesetJ1`. Classifique cada uso de `journeyRuleset` (lista no relatório): nova jornada local, coleção, loja e telas de deck usam o local; protocolo remoto, `RemoteJourney`, `RemoteViewModel` e servidor continuam no J.1 (protocolo e servidor não mudam nesta etapa). Um save local em J.1 continua em J.1 até o fim (o ruleset vem do save).
3. **Os goldens J.1 continuam idênticos.** Crie goldens J.2 (`journey-5.0-J.2-seeds-1-50.txt` e a versão com Provas, no padrão de `JourneyDigestGoldenTest`: arquivo ausente falha, gravação só com variável própria) com cenários que **joguem** as três cartas novas (conte `ActionExecuted` por carta e exija > 0).
4. **Ponte da dupla (D, eras-e-economia §2.6):** a dupla escolhe **uma** Ponte; o mesmo ID vai nos dois decks, com 3 cópias em cada. Troque as montagens de deck que acrescentam `PONTE_FLAMEJANTE` fixa (`RulesetCatalogue`, ~linhas 946–958), `DeckRules` (hoje exige a Ponte Flamejante e recusaria a de Geada como "não pertence"), `CollectionCatalogue.ownerOf` (Ponte = dono null), `Synergy` e as checagens por ID de Ponte. Valide que os dois decks da dupla usam a mesma Ponte; na dupla local, a escolha da Ponte é da dupla (uma tela ou um seletor na seleção de deck, o mais simples que a UI atual permita). Com essa regra, a suposição pública "duas cartas `BRIDGE` se fundem" (`PlanAssistanceRules` ~517–541, `BotPlanner`) continua verdadeira; adicione um teste que falha se dois IDs de Ponte diferentes aparecerem no mesmo combate.
5. **Textos fixos "Ponte Flamejante"** em regras e avisos (`PlanAssistanceRules` ~298, `GameEngine` ~569, ~1194–1196) passam a usar o nome da Ponte em jogo.

## Passo 3 — As três cartas

1. `CardAbilityId`: `BIGORNA_FIRME("bigorna_firme")`, `RUNA_DA_FISSURA("runa_da_fissura")`, `PONTE_DE_GEADA("ponte_de_geada")`. Elas só aparecem em `cardsFor(rulesetJ2)`; nunca em T.1, T.2, J.1 nem nos candidatos.
2. `CardDefinition` ganha, como dado de catálogo (não serializado em save nem protocolo): `alternativeTo: CardAbilityId?`, `tradeoffTextPt: String?`, `rarity` (só moldura). Preencha também para as cinco alternativas que já existem (Lâmina, Brado, Lança, Nevasca, Geada Protetora; hoje a relação só está no texto `supplementaryRulePt`) e para o Corte Solar, se ele tiver uma alternativa clara; senão deixe `null` e diga no relatório. Teste: `alternativeTo` aponta para carta do mesmo dono e do mesmo tipo, e `tradeoffTextPt` não é vazio em toda carta comprável.
3. Números no `CardRankSpec` usando **só campos existentes** (§2.6): `postureDamageReductionPct`, `selfGuardGain`, `allyGuardGain`, `allHeroesGuardGain`, `appliesPostureDebuffImmunity`, `appliesShatter`, `baseDamage`, `rhenNextAttackBonusFixed`, `appliesFreeze`. Se algum efeito pedir campo novo, pare e relate em vez de inventar.
4. Decisões B já tomadas (registre no relatório; não mude sem o autor):
   - Bigorna Ouro: os 8 de Guarda vão para cada herói em pé, Rhen incluído (não somar com `selfGuardGain`).
   - Runa: o Bronze precisa de alvo inimigo (como os Ataques). Com Rhen Caído, a Runa Ouro aplica dano e Estilhaçar e pula o +4; Bronze e Prata funcionam normalmente. Ela marca a Inspiração do turno: não dá para jogar Elo e Runa no mesmo turno.
   - Ponte de Geada: recebe o bônus de "Ponte preparada" como qualquer Ponte; Congelar feito por Ilsa com ela arma "Gelo e Brasa", como qualquer Congelar de Ilsa.
5. Textos: `effectTextPt` por rank com os números do spec (o `JourneyTextNumbersContractTest`, ou um teste equivalente, confere número do texto contra o spec), `flavorTextPt`, `synergyPt`, tudo em português claro, até cerca de 90 caracteres por rank (cartas-mundos §7.2). Sem nome de franquia.
6. **Ops geradas** (confira no golden `card-ops`): Bigorna = `Posture(provoke=false, counter=0, …)` + `GainGuard`; Runa = `[Damage se > 0]` + `Shatter` + `[PartnerNextAttackFixed no Ouro]` + `MarkInspirationUsedThisTurn`, anúncio "jogou" antes dos efeitos; Ponte de Geada = `Damage` + `[Freeze]` + `GainGuard(SELF)`. Nenhum ramo novo no intérprete.
7. **Prévia** (`PlanAssistanceRules`) para cada carta nova: a da Runa Bronze não diz "Causa 0"; a Runa Ouro mostra dano e Estilhaçar; a Bigorna mostra o texto da carta. Teste "prévia = resolução" para as três (o dano previsto é igual ao aplicado).
8. **Bot**: o `BotPlanner` precisa jogar as cartas novas de forma sensata (a paridade de sidegrade mede "uso real da carta pelo bot"). Acrescente o suporte sem mudar nenhuma decisão com as cartas atuais: os goldens do bot e os bots congelados (`FrozenBotPlanner*`) passam sem edição. Se for preciso mudar a política para cartas atuais, pare e relate.
9. **App**: arte provisória para as três cartas (reaproveite a da carta-base com o tratamento de "sem arte final" que o app já tenha; se não houver, use a arte da carta-base e liste no relatório). Os prompts de arte finais estão em eras-e-economia §2.6 (não gere imagens nesta etapa). `WorldVisualAssets`, `CombatTouchDrag` (arrastar para inimigo ou herói conforme o alvo) e as telas de coleção e deck mostram as cartas, o dono, a alternativa e a troca. Textos ao jogador sem jargão técnico.

## Passo 4 — Paridade de sidegrade (cartas-mundos §7.1)

Crie `SidegradeParityHarness` (teste, em `core/src/test/.../playtest/`) que reusa o executor e os perfis do `JourneyPlaytestHarness`:

- Para cada carta C contra o seu `alternativeTo` A, troque **só** C↔A nos decks, com as mesmas seeds pareadas. Rode as **três cartas novas e as cinco alternativas já à venda** (as cinco servem de régua: se uma carta já vendida falha o critério, o critério ou o harness precisa de ajuste, e isso vai no relatório).
- Quatro perfis de encontro: matilha de 3, Guarda alta, chefe com Carga e elite (use inimigos existentes). Duplas nov+nov e competente+competente, com os perfis de bot que o harness já tem. Ao menos 200 seeds por célula.
- Métricas: mediana de turnos, Vida perdida, derrota nov+nov na primeira tentativa do chefe, primeiro Supremo (U), Ressonância e uso real da carta pelo bot (jogadas por luta).
- Critérios B: (1) **sem dominância**: C não é melhor que A em todos os 4 perfis além da tolerância; (2) tolerância de ±0,5 turno na mediana e ±3 pp na derrota; (3) nenhuma carta nova move a derrota nov+nov no chefe em mais de 5 pp. Meça de propósito o caso-limite Runa Bronze (Estilhaçar) + Impacto do Alvorecer Ouro (26 × 1,5).
- Grave a tabela em `entregas/evidencias-0.6.0/sidegrade-presente.md` (e o bruto em CSV ao lado). O teste em si só falha por erro de execução, não pelo critério: o critério é decisão do autor.
- **Não ajuste números por conta própria.** Se uma carta falhar, proponha no relatório o ajuste mínimo (um número, um rank) e o resultado da simulação com ele, rodada à parte, sem gravá-lo no catálogo.
- **Venda:** a carta nova entra na loja local (preço normal de 40, primeira compra 20) **só se passar nos três critérios**. Carta que falhar fica fora de `collectibleAbilities` do J.2 (o código e os testes continuam, com um comentário), e o relatório diz qual ajuste destrava.

## Fora do escopo

- Coleção v2, chave `ach:`, Crônica, orçamento `r(era)`, migração do livro-razão (Etapa 3).
- Voltéria, eras, `World`/`Timeline`, Narrador, loja nova, pacotes.
- Protocolo remoto, servidor e salas remotas (continuam J.1).
- Refatoração geral do `BotPlanner` por ops e nova `botPolicyVersion` (arquitetura §6 item 6); aqui só o suporte às cartas novas.
- Mudar números das cartas atuais ou do catálogo de economia.

## Como rodar

Windows, sem rede (use `--offline`):

```
.\android\gradlew.bat -p android :core:test --offline --no-daemon --console=plain
```

No fim, a bateria completa do README:

```
.\android\gradlew.bat -p android :core:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --offline --no-daemon --console=plain
```

Se houver emulador ou aparelho disponível, instale o APK, confira o `versionName` (o emulador pode voltar a um APK antigo ao reiniciar) e jogue uma jornada local com cada carta nova; diga exatamente o que foi jogado. Sem aparelho, diga que não houve teste em aparelho.

## Regras de trabalho

- O projeto **não é um repositório git**: não rode `git init`, não crie branches nem worktrees. Antes de começar, copie `android/core/src` e `android/app/src/main` para `.work-backups/pre-etapa2-cartas-presente-AAAAMMDD/`. Não apague nada em `.work-backups/`.
- Goldens existentes não mudam (exceção: linhas novas de J.2 no `card-ops-5.0.txt`). Se divergir, o erro está no código.
- Uma regra de dano só (`DamageAndEffectsRules`), usada por combate, prévia e bot.
- Determinismo: nenhuma iteração sobre `Set`/`Map` sem ordem, nada de aleatório novo; o save e o protocolo não ganham campos (só o catálogo).
- Não atualize README nem docs de design; isso fica para o fechamento da 0.6.0.

## Pronto quando

- O compilador decide por dados; os ramos por ID restantes estão justificados; nenhum campo do spec é ignorado.
- Paridade com o oráculo, paridade da assistência ao plano, goldens T.1/T.2/J.1/comportamentais/bot e `card-ops` (linhas existentes) passam sem edição.
- As três cartas existem só em J.2, com `alternativeTo`, troca, prévia = resolução, bot que as joga e goldens J.2 que as jogam.
- A regra da Ponte da dupla vale no deck, na validação e na UI local.
- O relatório de sidegrade existe, e a loja só vende as cartas que passaram.
- A bateria completa do README passa.

## Relatório final (formato obrigatório)

1. Arquivos criados e alterados, com uma linha sobre cada.
2. Ramos por ID que sobraram no compilador e por quê; campos do spec por ramo.
3. Ops de cada carta nova por rank (cole do golden).
4. Usos de `journeyRuleset` classificados em local e remoto.
5. Tabela da paridade de sidegrade (8 pares × 4 perfis × 2 duplas), com o veredito por critério, o caso-limite da Runa e o que entrou ou não na loja.
6. Saída resumida de cada comando gradle (tarefas, testes, falhas = 0, tempo) e o que foi jogado em aparelho (ou "não houve teste em aparelho").
7. Decisões B que você tomou além das listadas aqui.
8. O que não foi feito ou não foi verificado.

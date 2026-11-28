# Etapa 1 da 0.7.0: técnicas com hype de Rhen e Ilsa (kit base novo + 18 técnicas)

Você vai trabalhar no repositório `C:\Users\sutil\dev\Pessoal\rpg-coop` (jogo de cartas cooperativo, Android, Kotlin e Compose). O motor puro fica em `android/core` (sem Android); o app, em `android/app`; o servidor, em `android/server`. Responda e comente em português; identificadores de código em inglês, como o código atual.

> **Quando começar.** Só depois que a 0.6.0 fechar (Etapa 9 e o fechamento F, em `docs/ROADMAP.md`). Esta etapa leva o set de técnicas aprovado pelo autor para um **ruleset novo, `5.0-J.4`**. O nome "J.3" fica reservado para a sala remota do protocolo 4, prevista para a 0.7 no roadmap. As versões de teste continuam com o J.2 e as cartas de hoje como padrão (decisão CE-1: "só entra na versão final"). O J.4 fica escolhível na tela "Regras de teste". O Teo e as duplas com ele são a [Etapa 1 da 0.8.0](../prompts-0.8.0/etapa-1-teo.md).

## Decisões do autor (04/11/2026, D)

| Id | Decisão |
|---|---|
| D-T1 | **O herói é sempre o mesmo.** Nada de variante de roupa. Cada pacote é uma família de poderes, e cada carta é uma técnica com inspiração de anime e hype. A inspiração é referência interna: nada dela aparece no app, na loja ou no texto. |
| D-T2 | **Pacotes de 3 cartas:** Rhen tem Fúria de Ki, Lâmina Lendária e Grande Rota; Ilsa tem Gelo Sagrado, Invocações e Alquimia. |
| D-T3 | **Kit base novo** (3 ações de nível 1 por herói) só no J.4. As cartas iniciais de hoje viram alternativas na coleção de quem as tem. |
| CE-1 | Tudo isto é da versão final. **J.2 continua o padrão** do app; o J.4 é escolhido em "Regras de teste". |
| CE-4 | Os pacotes ficam numa **linha "Técnicas" fora das eras**: não contam no r de nenhuma era. |
| CE-6 | **Inspiração: 1 por herói por turno** (hoje é 1 por dupla). |
| CE-7 | A Sincronia continua **dentro** do teto de bônus fixo (15). |
| CE-12 | Provocar de qualquer herói, com "vale o último a Provocar". Não há carta do Rhen ou da Ilsa que precise disso nesta etapa: entra na 0.8. |
| Regras e números | Delegados ao Claude (skill de card game). A fonte única é `docs/cartas-base-e-estilos.md` §12. |
| Aprovação | **04/11/2026: o autor aprovou o set, as regras e este contrato** ("Tá tudo aprovado"). Ele começa depois do fechamento da 0.6.0. |

**Revisão de game design antes do código (04/11/2026):** 6 achados altos corrigidos aqui e na §12.
- números dominados ou dominantes: Muralha Alquímica, Gatilho Contínuo, Vontade do Rei e Despertar Rubro;
- transbordo da OP-2 incoerente, resolvido pela regra do menor k;
- regra de "efeito só no parceiro" do compilador;
- kit do J.4 recusado por `DeckRules`, resolvido como direito derivado;
- `alternativeTo` lido direto, resolvido por `cardOverrides`;
- bônus fixo multiplicado nas ondas, resolvido pela R7;
- Inspiração do bot, resolvida pela função única;
- campos novos em eventos que entram no digest.

## Objetivo

1. **Ruleset `5.0-J.4`**, copiado do J.2, com as regras R1, R2, R3, R6 e R7 da §12, e os antigos congelados.
2. **Kit base novo no J.4:** `golpe_de_forja`, `muralha_rubra` e `clamor_da_forja` (Rhen); `agulha_de_cristal` e `elo_de_ressonancia` (Ilsa). O `veu_espelhado` continua. Números da §12.
3. **18 técnicas** como dados no catálogo central, com os números, o `alternativeTo` e a coluna "Ext." da §12.
4. **Motor:** OP-2 (golpes múltiplos com transbordo, regra R3), R7 (bônus fixo só no alvo principal) e as extensões EXT-1, EXT-3, EXT-4 e EXT-5 do compilador.
5. **Anúncio da técnica** (R6) no playback do app.
6. **Linha "Técnicas" na loja como dado** (CE-4): 6 SKUs de pacote em reais, sem preço nem venda, e as 18 cartas avulsas a 40 ◆, **fora da loja** até a paridade.
7. **Medição em simulação** do J.4 contra o J.2, e um teste de dominância.
8. **APK** compilado (`0.7.0-dev.1`, com versionCode = o atual + 1), não publicado em `entregas/`.

## Leia antes de mexer

- `AGENTS.md` (determinismo, efeito confirmado uma vez, motor separado da UI, números só no catálogo, seção "Roadmap e mapa") e `docs/ROADMAP.md`.
- `docs/cartas-base-e-estilos.md`:
  - §2: a gramática do combo, G1–G5;
  - §3: kit base e o que muda;
  - §7.1 e §8: o que o motor faz hoje, com arquivo e linha;
  - **§12**: o set aprovado, as regras R1–R6 e as extensões.
- `docs/cartas-mundos-0.6.md` §4.4 (OP-2 e S-1) e `docs/eras-e-economia-0.6.md` §2.
- O contrato modelo de carta nova: `docs/prompts-0.6.0/etapa-5-cartas-de-volteria.md`. Leia as regras de ouro, a B5.2a (teste de dominância), a B5.3 (Sincronia) e a B5.4 (golpe adiado).
- `docs/prompts-0.6.0/etapa-9-paridade-das-alternativas.md` (o harness de paridade) e `docs/prompts-0.6.0/etapa-8-bot-por-utilidade.md` (o bot que lê as ops).

### Pontos de encaixe (mapeados em 04/11/2026; confira, as linhas andam)

Prefixos: `core/` = `android/core/src/main/kotlin/br/com/ressonancia/core/`; `app/` = `android/app/src/main/kotlin/br/com/ressonancia/prototype/`.

- **Catálogo:** `core/content/RulesetCatalogue.kt`. `CardRankSpec` (~:8-44), `CardDefinition` (~:46-70), cartas base (~:380-903), Voltéria (~:911-1316), `rulesetJ1` (~:1435), `rulesetJ2` (~:1452), `cardOverrides` (~:199), `cardsFor`/`cardDefinition` (~:1518-1532), Supremos (~:1538-1562), `buildInitialDeckFor` (~:1582), `RulesetConfig` (~:103-218, tetos em ~:119-121), escolha do ruleset local/remoto (~:1473-1476).
- **IDs:** `core/model/IdsAndEnums.kt` (`CardAbilityId` ~:14-52, `CardType` ~:61, `HeroId` ~:6-11).
- **Coleção, preço e base:** `core/content/CollectionCatalogue.kt` (base ~:84-87, colecionáveis ~:100-113, preço ~:45-47). **Deck:** `core/content/DeckRules.kt` (~:35-134). Confira como o deck agrupa as cartas por `alternativeTo`: a técnica entra no lugar da carta base que ela substitui.
- **Efeitos:** `core/rules/effects/EffectOp.kt` (~:31-150), `LegacyCardCompiler.kt` e `EffectInterpreter.kt`. As recusas que as extensões removem estão em `LegacyCardCompiler.kt` ~:307 (reflexão em Postura), ~:362 (dano em todos em Inspiração), ~:364 (Chamuscar em Inspiração), ~:368/:371/:374 (Guarda em si, bônus próprio e Guarda em cada herói em Inspiração) e ~:409 (adiado com dano em todos).
- **Limite de Inspiração:** `eloResolvedThisTurn` em `CombatModels.kt` (~:381), marcado em `EffectInterpreter.kt` (~:96-97) e conferido em `GameEngine.kt` (~:1598).
- **Dano e Sincronia:** `DamageAndEffectsRules.kt`: fórmula (~:66-84, arredondamento por golpe em ~:78), Estilhaçar consumido (~:135, ~:364), Sincronia (~:384, ~:441). Rastreio só ligado com carta de Sincronia: `GameEngine.kt` ~:153-155.
- **Golpe adiado:** `DelayedStrikeRules.kt` (bônus congelados ~:37-39; não usa Estilhaçar nem conta para a Sincronia ~:12-13, ~:120).
- **Bot:** `UtilityBotPlanner` e `UtilityCoordination.kt` (~:180 supõe que só a Ilsa joga Inspiração); números em `BotUtilityCatalogue`.
- **Loja:** `core/shop/ShopCatalogue.kt` e `core/shop/Sku.kt` (`SkuKind.THEME_PACK`, `SkuPrice.RealMoney`).

## Regras de ouro desta etapa

1. **Nenhum ruleset antigo muda.** T.1, T.2, J.1 e J.2 resolvem byte a byte como antes. Toda regra nova (R1, R2, R3, R6 e as extensões) é lida de um campo do `RulesetConfig` que vale `false` ou vazio fora do J.4.
2. **Nenhuma op existente muda de forma** (regra de ouro 1 da Etapa 5). Comportamento novo entra em op nova ou em campo novo de `CardRankSpec`. O `card-ops-5.0.txt` só ganha linhas.
3. **Goldens:** todos os goldens de hoje terminam com o mesmo SHA-256 (anote antes em `.work-backups/pre-0.7-etapa1-<data>/golden-sha256.txt`). O J.4 ganha goldens próprios: `behavior-5.0-J.4`, `journey-5.0-J.4` e `bot-5.0-J.4`.
4. **Estado novo** com `@EncodeDefault(EncodeDefault.Mode.NEVER)` e padrão vazio. O save de quem joga J.2 não muda.
5. **Prévia = resolução no alvo principal** para cada carta nova e cada rank, inclusive com Sobrecarga e com a OP-2 (a soma no alvo). O transbordo aparece só na resolução, com evento próprio.
6. **Números só no catálogo.** O texto da carta é conferido por `CatalogueTextNumbersContractTest`. A sinergia (`synergyPt`) é escrita **sem dígitos**.
7. **Nenhum campo novo em evento que já existe.** Os digests fazem hash do `toString()` dos eventos (`BehaviorDigestGoldenTest.kt` ~:71). Informação nova vai em evento novo.
8. **Nada de franquia no app.** Nenhum nome de obra, personagem ou golpe da coluna "Inspiração" vai para código, texto, recurso ou commit visível ao jogador. Um teste varre `strings` e o catálogo por uma lista de termos proibidos (os da coluna "Inspiração" da §12). É a regra de ouro 8.

## Decisões B desta etapa (registre no relatório; o autor pode trocar)

| Id | Decisão |
|---|---|
| B1 | **J.4 como dado.** `rulesetJ4` = cópia do J.2 + flags novas: `inspirationLimitPerHero = true` (R1), `multiHitSumsPerTarget = true` (R3), `techniqueCutIn = true` (R6), `fixedBonusMainTargetOnly = true` (R7) e `baseKitJ4 = true`. O ruleset local continua J.2. O J.4 aparece em "Regras de teste" como "Técnicas (versão final, em teste)". O remoto continua J.1. |
| B2 | **R1, Inspiração por herói.** O booleano da dupla `eloResolvedThisTurn` continua para os rulesets antigos. No J.4 entra um conjunto NEVER `inspirationResolvedBy: Set<HeroId>`. **Uma função única**, `inspirationSpentBy(state, hero)`, responde se aquele herói já gastou a Inspiração no turno. Ela é lida pelo motor, pela UI e pelo bot; ninguém lê o booleano direto. Hoje `UtilityCoordination.kt` ~:171/:180 e `BotPlanner.kt` ~:352-547 leem o booleano. Sem a troca, a Ilsa do bot nunca promove depois do Clamor. A UI recusa um plano próprio com duas Inspirações; na resolução, a segunda do mesmo herói falha com custo, como hoje. Os bots congelados V4–V7 ficam fora do J.4. Teste: o Clamor do Rhen e o Elo da Ilsa resolvem no mesmo turno no J.4, e o par equivalente no J.2 falha a segunda. |
| B3 | **R2, "o parceiro".** O efeito já mira o parceiro (`EffectInterpreter.kt` ~:363, ~:372). No J.4, só o texto e os nomes de exibição passam de "Rhen" para "o parceiro". O campo `rhenNextAttackBonusFixed` mantém o nome (regra de ouro 2). |
| B4 | **Kit base e carta de comparação no J.4.**<br>**Kit:** `buildInitialDeckFor` lê o kit do J.4 quando `baseKitJ4`. Rhen recebe Golpe de Forja, Muralha Rubra e Clamor da Forja; Ilsa, Agulha de Cristal, Véu Espelhado e Elo de Ressonância. Hoje `CollectionCatalogue.baseAbilities` (~:84), `DeckRules.validate` (~:53, :60, :62) e `DeckSelection.forHero` (~:18) não olham o ruleset. Por isso o kit do J.4 entra como **direito derivado** ("carta inicial do J.4"), calculado do ruleset e **nunca gravado no save**, como as cartas iniciais de hoje. Sem isso o Golpe de Forja seria recusado como "não desbloqueada".<br>**O deck é livre:** 3 habilidades distintas do herói, como no J.2 (`DeckRules.validate` ~:42-66 não agrupa por função). Não impor uma carta por função. O `alternativeTo` é a **carta de comparação**, usada pela paridade, pelo teste de dominância, pela vaga do empréstimo do bot (`Journey.kt` ~:739) e pelo fallback remoto.<br>**Comparação no J.4** (por `cardOverrides` com `copy(alternativeTo = …)`, nunca por um mapa à parte):<br>• Impacto, Corte Solar, Lâmina Ascendente e Investida Rubra → `golpe_de_forja`;<br>• Postura do Leão e Bigorna Firme → `muralha_rubra`;<br>• Brado Rubro → `clamor_da_forja`;<br>• Prisão de Cristal, Lança de Cristal e Nevasca Fina → `agulha_de_cristal`;<br>• Runa da Fissura → `elo_de_ressonancia`;<br>• Geada Protetora → `veu_espelhado`;<br>• as de Voltéria do mesmo jeito, pela função.<br>Audite quem lê `cardDefinitionOrNull(...).alternativeTo` direto: `VolteriaCardsTest.kt` ~:740, `SidegradeParityHarness.kt` ~:303, `UtilityLoanPickTest.kt` ~:42, `LegacyViewCompat.kt` ~:66 e outros. Todos passam pelo ruleset. A lista `crossTypeAlternativesByDesign` (`PresentCatalogueAndBridgeTest.kt` ~:29, ~:47-48) passa a ser por ruleset, porque no J.4 cartas de Controle comparam com um Ataque.<br>**O Elo de Inspiração não entra no J.4:** o Elo de Ressonância o substitui (§3). Registre a tabela final. |
| B5 | **OP-2, golpes múltiplos (R3).** Novo campo `hits: Int = 1` em `CardRankSpec` e op nova `MultiHit(hits, perHit, removesGuardBeforeHit)`. A carta com `hits > 1` gera essa op no lugar do `Damage`.<br>**Resolução, pela regra do menor k:**<br>• no alvo escolhido, fica o menor k (de 1 a N) cujo dano de k × X, pela fórmula central e com os bônus, cobre a Guarda e a Vida dele; se nenhum k cobrir, ficam os N;<br>• os k golpes somam antes da fórmula, que roda **uma vez** por alvo;<br>• os bônus fixos (Sincronia, `nextAttackBonusFixed`, bônus próprio) entram só no alvo principal, dentro do teto de 15;<br>• a %, o Chamuscar e o Brasa valem em cada alvo;<br>• remover a Guarda vale só no alvo principal;<br>• o Estilhaçar do alvo vale para a soma nele e é consumido ao fim da carta;<br>• os N − k golpes restantes vão ao próximo inimigo vivo por `resolveLivingEnemyTarget` (`DamageAndEffectsRules.kt` ~:41): à direita, voltando à esquerda. Lá a mesma regra se repete, sem bônus fixo. Sem inimigo vivo, a carta encerra;<br>• cada alvo atingido conta como acerto para a Sincronia do parceiro.<br>**Prévia:** mostra "N×X" e o total no alvo principal. O transbordo sai só na resolução, com o evento novo `MultiHitOverflow`. |
| B6 | **Extensões do compilador** EXT-1, EXT-3, EXT-4 e EXT-5 (§12), cada uma por campo novo ou por um ramo do compilador que aceita no J.4 o que hoje recusa:<br>• **EXT-1:** `selfNextAttackBonusFixed` numa Inspiração (Despertar Rubro), somado ao do parceiro dentro do teto de 15;<br>• **EXT-3:** reflexão numa Postura (Lâmina de Ferro Negro), valendo "a maior reflexão ativa", sem somar (P-1), com a mesma duração do Véu;<br>• **EXT-4:** `ReduceBossCharge` e, no Ouro, `Stun` numa Inspiração (Vontade do Rei), no inimigo escolhido. Ordem: bônus ao parceiro, depois Atordoar, depois Carga, como na Gaiola (B5.5);<br>• **EXT-5:** `MarkDelayedStrike` numa Inspiração (Sentença da Aurora), sem bônus de Ataque ao congelar, como numa carta de Controle.<br>A antiga EXT-2 já existe: a Postura aceita Guarda no parceiro (`LegacyCardCompiler.kt` ~:41-46), e nenhuma carta do set a usa.<br>**Regra de "efeito só no parceiro":** hoje ela decide que uma Inspiração mira só o parceiro (`LegacyCardCompiler.kt` ~:136-137) e tiraria o Atordoar da Vontade e o bônus próprio do Despertar com o parceiro Caído. Ela passa a excluir as cartas com efeito no inimigo ou em si. As cartas antigas compilam igual (`card-ops` idêntico).<br>Fora do J.4, o compilador recusa como hoje: teste nos dois rulesets. |
| B7 | **Golpe adiado no Ataque:** Onda do Sol Nascente e Dragão do Crepúsculo são Ataque com só a parte adiada. Elas usam a OP-3 de hoje: congelam os bônus do atacante ao jogar e os consomem nessa hora. Não usam o Estilhaçar do alvo nem abrem a Sincronia. **Gastam** o Clamor, o Despertar e a Sobrecarga ao jogar, mesmo que o alvo caia antes da detonação. O `tradeoffTextPt` e a prévia dizem isso em português simples. A Guarda que o inimigo ganha no turno dele absorve o golpe (`DelayedStrikeRules.kt` ~:7): esse é o custo do atraso. |
| B8 | **Textos de hype.** Cada técnica tem `effectTextPt` (o que faz, curto), `tradeoffTextPt` (a troca contra a carta base) e `synergyPt` (sem dígitos). O nome é o da §12. Proibido: nome de obra, de personagem ou de golpe de anime; "no estilo de". O teste da regra de ouro 8 cobre. |
| B9 | **Anúncio da técnica (R6).** Quando uma técnica de pacote resolve no playback, o nome dela aparece em letras grandes por ~700 ms (cut-in sobre a arena), com a cor do herói. Isso vale nos três: solo, dupla no aparelho e replay. Não bloqueia o toque, não muda o tempo do motor e não toca som obrigatório. Com "reduzir movimento" do sistema, vira um rótulo de ~400 ms sem animação. Cartas base e de Voltéria não ganham cut-in, exceto as Assinaturas, que já têm. Um campo `CardDefinition.isTechniquePack = true` liga isso, sem ID de carta na UI. |
| B10 | **Linha "Técnicas" (CE-4).** `CardDefinition.lineId = "tecnicas"` e `eraId = null` para as 18. `eraCardCost` ignora `lineId != null`, e os testes de r das eras não mudam. Seis SKUs `THEME_PACK` (`pack:tecnicas:<pacote>`), cada um com as 3 cartas do pacote, `SkuPrice.RealMoney` **sem valor** e `onSale = false`, como os pacotes de Voltéria na Etapa 6. As 18 cartas avulsas têm preço 40 ◆ e ficam em `unsoldAbilities` até a paridade. |
| B11 | **Acesso no teste.** Com o J.4 escolhido em "Regras de teste", aparece um interruptor "Liberar todas as técnicas (só teste)". Ele dá as 18 como **empréstimo de teste**, que nunca vira posse e nunca grava compra no livro-razão. O empréstimo usa a fonte que já existe (`JourneyEntitlements`), com uma fonte nova `TEST_LOAN`. Sem o interruptor, o J.4 joga só com o kit base e o que o perfil possui. |
| B12 | **Arte provisória.** A técnica usa a arte do seu `alternativeTo` com `isProvisionalArt = true`. As artes finais estão no painel de aprovação do autor (cartas-base-e-estilos §11) e entram como `art_<id>.jpg` quando aprovadas: copiar de `assets-staging/cartas/` para `res/drawable-nodpi/` e ligar em `WorldVisualAssets.kt`. |
| B13 | **Bot.** A política `bridge-8-utilidade` lê as ops e escolhe pela utilidade. Ela precisa de três coisas:<br>• a coordenação deixa de supor "só a Ilsa joga Inspiração" (`UtilityCoordination.kt` ~:180) quando `inspirationLimitPerHero` está ligado;<br>• o simulador da utilidade resolve a OP-2 pelo mesmo caminho do motor;<br>• o Brado entra nos sinais como o Elo.<br>Sem `botPolicyVersion` nova se o J.2 não mudar; os goldens provam. |
| B14 | **Servidor e remoto.** Cada ID novo entra em `ENUM_FALLBACKS`, mapeado para o seu `alternativeTo` do J.2: Golpe de Forja → `IMPACTO_ALVORECER`, Muralha → `POSTURA_LEAO`, Brado → `INVESTIDA_RUBRA`, Agulha → `PRISAO_CRISTAL`, Elo de Ressonância → `ELO_INSPIRACAO`, e as técnicas → o fallback da carta base que substituem. Os eventos novos ganham fallback. O remoto continua J.1; o protocolo não muda. |
| B15 | **Versão:** `0.7.0-dev.1`, com versionCode = o atual + 1. Não publicar em `entregas/`. |

## Passos (um trabalhador por passo, em sequência; bateria completa do README verde ao fim de cada um)

Bateria, a partir da raiz do repositório, no PowerShell:

```powershell
$env:JAVA_HOME = "$PWD\.tooling\jdk-21.0.12.1+1"; $env:ANDROID_HOME = "$PWD\.tooling\android-sdk"; $env:ANDROID_USER_HOME = "$PWD\.tooling\android-user"; $env:GRADLE_USER_HOME = "$PWD\.tooling\gradle-user"
.\android\gradlew.bat -p android :core:test :server:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --offline --no-daemon --console=plain --rerun-tasks
```

Ao fim de cada passo, anote as contagens por módulo (core, server, app; falhas e ignorados), os avisos do lint, o tempo e os SHA-256 dos goldens contra o backup. Antes do Passo 1, o orquestrador faz backup de `android/*/src` e dos goldens e cria `.claude/roadmap-hold` com o motivo. Apague o arquivo no fim.

**Passo 1: ruleset J.4, R1, R2 e o kit base** (B1–B4).
- Testes:
  - o J.2 inteiro com goldens idênticos;
  - no J.4, Brado + Elo no mesmo turno resolvem, e duas Inspirações do mesmo herói falham a segunda;
  - o deck inicial do J.4 é o kit novo; o do J.2, o de hoje;
  - cada carta base nova, por rank, com os números da §12;
  - a carta de comparação do J.4 (B4) bate com a tabela, lida por `cardOverrides`;
  - o kit do J.4 é aceito por `DeckRules.validate` como direito derivado, sem gravar no save.

**Passo 2: OP-2** (B5) e o Gatilho Contínuo.
- Testes:
  - a soma por alvo preserva o Chamuscar (2×4 com Chamuscar 2 rende mais que 2×4 sem);
  - o menor k: um alvo com pouca Vida fica só com os golpes que bastam, e o resto transborda;
  - bônus fixo e remoção de Guarda só no alvo principal, até o teto;
  - a R7 nas ondas e no "em cada inimigo" (Nevasca, Transmutação);
  - Estilhaçar consumido no fim da carta;
  - transbordo para a direita e depois para a esquerda;
  - sem inimigo vivo, a carta encerra;
  - Sincronia do parceiro aberta em cada alvo atingido;
  - prévia = resolução no alvo principal.

**Passo 3: extensões e as outras 17 técnicas** (B6–B8).
- Testes:
  - cada técnica, por rank, com a §12;
  - cada extensão aceita no J.4 e recusada no J.2;
  - Vontade do Rei: Atordoar bem-sucedido e barrado pela Resistência;
  - Sentença da Aurora e Dragão do Crepúsculo: detonação, Estilhaçar aplicado para o próximo Ataque, salvar e carregar resolve uma vez;
  - **dominância**: nenhum rank de técnica dominado, componente a componente, pela sua carta de comparação. É o teste da B5.2a, no J.4, com dois componentes novos: o dano no alvo conta golpes × valor, e o transbordo conta como componente;
  - os termos proibidos (regra de ouro 8);
  - `CatalogueTextNumbersContractTest`.

**Passo 4: bot e medição** (B13).
- O bot joga cada técnica ao menos uma vez em 200 lutas simuladas com decks que a contêm.
- Medição `nov+bot` e `bot+bot`, com ≥ 1.000 pares por luta, J.4 kit base contra J.2:
  - turnos por luta nas metas (comuns 3–5, elite 4–6, Kael 6–8);
  - derrota da dupla;
  - dano por herói;
  - **o Brado no lugar da Investida**: quanto o dano do Rhen cai e quanto o do parceiro sobe;
  - **CE-8**: o efeito do Exílio da Troca Equivalente Ouro no deck.
- Relatório separado: `entregas/evidencias-0.7.0/etapa-1-medicao.md`. **Se** o J.4 sair das metas, proponha um ajuste de número B na §12, com o motivo, e meça de novo uma vez. Não mexa nos rulesets antigos.

**Passo 5: app** (B9–B12).
- J.4 em "Regras de teste", com o interruptor de técnicas.
- Cut-in da técnica, com movimento reduzido.
- Coleção: seção "Técnicas", agrupada pelos 6 pacotes, com "Fora da loja nesta versão".
- Textos "o parceiro".
- Arte provisória.
- Testes de ViewModel do J.4 e do empréstimo de teste (nunca vira posse). Um instrumentado novo, ao menos compilado: o cut-in a 360 dp, sem cortar o nome mais longo ("Transmutação de Batalha").

**Passo 6: versão, APK e aparelho** (B15).
- `assembleDebug` e `compileDebugAndroidTestKotlin`.
- Tente **uma vez** subir o emulador (memória do projeto "Como subir o emulador"; reinstalar e conferir o versionName após cada reinício).
- Se subir, jogue uma luta no J.4 com o Gatilho Contínuo e veja o cut-in. Se travar, registre e siga. **Não chame isso de teste em aparelho.**
- Escreva o relatório.

## Fora do escopo

- Teo, a S-1 (herói como assento), Contratempo, Provocar de outro herói, Forja Relâmpago e Trilho de Cristal: Etapa 1 da 0.8.0.
- Venda real, preço em reais e cobrança (F). A paridade de sidegrade das técnicas usa o harness da Etapa 9 e é pré-requisito de venda, numa etapa própria.
- Trocar o ruleset padrão do app para o J.4: decisão do autor depois da medição e de partidas com pessoas.
- Arte final: o autor, pelo painel de aprovação.
- J.4 no remoto.

## Entrega

1. O código e os testes acima, com a bateria do README verde (`--rerun-tasks`): core, server e app, 0 falhas, lint 0 erros.
2. `entregas/evidencias-0.7.0/etapa-1-relatorio.md`, com:
   - arquivos;
   - as decisões B aplicadas e as novas;
   - tabela das 24 cartas (kit base + técnicas) com os números implementados;
   - o mapa de `alternativeTo` do J.4;
   - o diff de `card-ops-5.0.txt` (só acréscimos);
   - os SHA-256 dos goldens antes e depois;
   - a medição do Passo 4;
   - quantas vezes cada técnica foi jogada pelo bot;
   - comandos e tempos;
   - o que foi ou não verificado em aparelho;
   - o que ficou de fora.
3. `docs/ROADMAP.md`: a linha nova "0.7.0 · Etapa 1", o resultado, as pendências novas ou fechadas e a "Última atualização". Não marque ✅ o que só foi verificado em documento.
4. O mapa Floorplan: `.\scripts\floorplan.ps1 refresh`, depois `describe` dos arquivos novos ou marcados (em português, para leitor não técnico), `android/floorplan/recent-work.json` com o que mudou e por quê, e `build`. Use sempre o script.
5. O README: o changelog do `0.7.0-dev.1`.
6. `docs/cartas-base-e-estilos.md` §12: os números que mudaram na medição, com "ajuste 0.7 Etapa 1".

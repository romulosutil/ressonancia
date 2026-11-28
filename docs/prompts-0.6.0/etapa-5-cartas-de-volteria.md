# Etapa 5 da 0.6.0 — Cartas de Voltéria: 6 de Rhen, 6 de Ilsa e a Alvorada Dupla

Você vai trabalhar no repositório `C:\Users\sutil\dev\Pessoal\rpg-coop` (jogo de cartas cooperativo, Android, Kotlin e Compose). O motor puro fica em `android/core` (sem Android); o app, em `android/app`; o servidor, em `android/server`. Responda e comente em português; identificadores de código em inglês, como o código atual.

> **Ordem das etapas.** A Etapa 4 pôs Voltéria no jogo como piloto sem Diamantes, jogada com as cartas que já existiam. Esta etapa traz o **primeiro lote de técnicas de Voltéria** (cartas-mundos §4.2) e fecha as decisões D5 e D6 do autor. Loja e direitos de compra são da Etapa 6, o Narrador da 7, o bot por utilidade da 8 e a paridade de Voltéria da 9. Estado e pendências estão em `docs/ROADMAP.md`.

## Decisões do autor (03/11/2026, D)

| Id | Decisão |
|---|---|
| D5.a | **Sentença em Contagem entra nesta etapa**, com uma OP-3 simples: uma marca no inimigo que detona no fim do turno (cartas-mundos §4.4). Não é a zona `pending`/`Prepare` da 0.7. Ilsa fica com as 6 cartas. |
| D5.b | **Sem venda.** As 13 cartas entram no catálogo com preço (40), o que define `C(volteria)` e o orçamento da era, mas ficam **fora da loja** até a Etapa 9 (paridade de sidegrade). Elas chegam ao jogador **emprestadas dentro da jornada de Voltéria**. A era continua sem Diamantes (`payable = false`). |
| D6 | **Luta empresta carta.** Vencer uma luta de Voltéria dá a cada herói a escolha de 1 entre 2 técnicas de Voltéria dele, emprestadas até o fim da jornada. É um prêmio que não é Diamante e faz o set chegar à mão. Os caminhos sem luta continuam sem custo, mas também sem esse prêmio. |
| D5 (roadmap) | **As descobertas do piloto pagam uma vez, depois.** Quando a era virar pagante, cada chave de Voltéria em `codexSeen` com valor > 0 e ainda não resgatada é creditada uma vez, de forma idempotente pelo livro-razão. O teto P da era não muda. |

## Objetivo

1. **13 cartas novas** de Voltéria como dados no catálogo central: 6 de Rhen, 6 de Ilsa e a Ponte `alvorada_dupla`. Os números são os da cartas-mundos §4.2 e as frases de sinergia, as da §4.3.
2. **Ops novas no motor**, cada uma no caminho único de dano e efeito que a prévia, o bot e a resolução já compartilham: OP-1 Sincronia, OP-3 golpe adiado (simples), OP-4 reduzir Carga em carta e P-2 bônus do próximo Ataque em si. Entram também duas extensões pequenas: Guarda ao parceiro em Inspiração e proteção contra efeito negativo em todos os heróis.
3. **Empréstimo pós-luta em Voltéria** (D6) e a Alvorada Dupla emprestada como Ponte da dupla pela opção "Calibrar a Ponte" do ato 3.
4. **Orçamento de Voltéria:** `C(volteria)` lido do catálogo; P(volteria) redistribuído para r ≈ 0,30; o teste `budgetOfVolteriaFitsTheBand` ligado.
5. **Crédito retroativo do piloto** (D5), dormente enquanto a era não pagar e testado.
6. **Pendências pequenas:** a P8 (Códex do Presente) e a P9 (cor das partículas).
7. **APK `0.6.0-dev.5`** (versionCode 40), compilado e não publicado em `entregas/`.

## Leia antes de mexer

- `AGENTS.md` (determinismo, efeito confirmado uma vez, motor separado da UI, números só no catálogo, seção "Roadmap e mapa") e `docs/ROADMAP.md`.
- `docs/cartas-mundos-0.6.md` §3.1, §4.1, §4.2 (linhas das 12 cartas de Rhen e Ilsa e da `alvorada_dupla`), §4.3 e §4.4 (OP-1, OP-3, OP-4, P-1, P-2).
- `docs/eras-e-economia-0.6.md` §2.1, §2.2, §2.3 e §2.6 (regra da Ponte da dupla).
- `docs/etapa-cartas-0.6-arquitetura.md` §3 e §7.
- `docs/prompts-0.6.0/etapa-2-cartas-do-presente.md` (o modelo de "carta nova") e `docs/prompts-0.6.0/etapa-4-linha-do-tempo-volteria.md`, mais o relatório `entregas/evidencias-0.6.0/etapa-4-relatorio.md`.

### Pontes de encaixe (mapeados em 03/11/2026; confira as linhas, elas podem ter andado)

Prefixos: `core/` = `android/core/src/main/kotlin/br/com/ressonancia/core/`; `app/` = `android/app/src/main/kotlin/br/com/ressonancia/prototype/`; testes do core em `android/core/src/test/kotlin/br/com/ressonancia/core/`.

**Carta**
- `CardAbilityId`: enum com 16 valores em `core/model/IdsAndEnums.kt:14-35`. Na mesma arquivo ficam `CardType` (:44), `CardRarity` (:76) e `HeroId` (:6).
- `CardRankSpec`: `core/content/RulesetCatalogue.kt:8-33`. `CardDefinition` (:36-55) traz `alternativeTo`, `tradeoffTextPt`, `rarity`, `synergyPt` e `allyGuardTarget`.
- Números de todas as cartas: `baseCards` (:363). Modelos da Etapa 2: Bigorna :774, Runa :812, Ponte de Geada :849.
- Restrições do J.2: `journeyOnlyAbilities` (:889-893), `rulesetJ2` (:1012-1027, com `unsoldAbilities` = Runa e Ponte de Geada), `localJourneyRuleset` (:1030) e `cardsFor` (:1075).
- Dono: `CollectionCatalogue.collectibleAbilities(hero)`/`ownerOf` (`core/content/CollectionCatalogue.kt:70-85`; Pontes em `collectibleBridgeAbilities`, dono null). Venda: `isForSale`/`forSale`/`priceOf` (:95-113), `CARD_PRICE = 40` e `FIRST_PURCHASE_PRICE = 20` (:45-47).
- O texto de efeito é escrito à mão (`effectTextPt`) e é guardado por `CatalogueTextNumbersContractTest` (:22-58), que só aceita números vindos dos campos listados. **Todo campo numérico novo entra nesse teste.**

**Ops**
- `EffectOp` (`core/rules/effects/EffectOp.kt`): MarkInspirationUsedThisTurn, ConsumeAttackBonuses, RequireHeroStanding, Announce, Damage, Scorch, Freeze, Stun, Shatter, SplashOthers, GainGuard, Reflect, DebuffShield, Posture, PartnerNextAttackFixed, Promote, ExileStackOnPlay.
- `LegacyCardCompiler.compile` (:19-263) monta as ops por `CardType`. `validateNoIgnoredFields` (:272-374) recusa campo não-zero que o ramo ignora.
- `EffectInterpreter.interpret` (:85-443) faz um `when` exaustivo.
- Prévia: `GameEngine.previewCardHitAgainstEnemy` (:636-664) lê o primeiro Damage/SplashOthers e chama `DamageAndEffectsRules.computeHeroHitAgainstEnemy` (:109-205). `PlanAssistanceRules` (:181-187, :219, :281, :303, :392-394, :454) e `CardPlayTargets.kindOf` (`core/rules/CardPlayTargets.kt:36-45`) também leem as ops.
- Teto de bônus fixo de 15: `DamageAndEffectsRules.kt:66-69`. `nextAttackBonusFixed` é somado em `EffectInterpreter.kt:346-355`, aplicado só a `isAttackCard` com o rótulo "Elo +N" (`DamageAndEffectsRules.kt:127-131`) e zerado no fim do turno (`GameEngine.kt:1716`). A Runa Ouro já usa `rhenNextAttackBonusFixed` (:843).
- Rastreio de "quem bateu em quem" (Martelo e Bigorna): `PerkTriggerState` (`core/model/CombatModels.kt:273-300`). Só é escrito em `recordHitForPerks` (`DamageAndEffectsRules.kt:333-352`), e só quando `mods.secondHitSameTargetPct > 0`. Guarda só o **primeiro** atacante.
- Redução de Carga do Supremo: `GameEngine.kt:1363-1393`. A mitigação é aplicada em `EnemyRules.applyEnemyDamageComponentToHero` (:604-610), com `specialMitigationPctPerChargeRemoved = 20` e `specialMitigationMaxPoints = 2` (`RulesetCatalogue.kt:119-120`).
- Reflexão: `Reflect` já usa `maxOf(atual, novo)` (`EffectInterpreter.kt:311-321`), então a P-1 **não muda o motor**. O disparo fica em `EnemyRules.kt:701-718`.
- Postura: `EffectInterpreter.kt:334-344`. Contra-ataque: `EnemyRules.kt:719-737`. Provocar: `EnemyRules.kt:532`. `DebuffShield` → `veilDebuffProtection`, consumido em `applySootToHero` (`DamageAndEffectsRules.kt:518-562`).

**Fim do turno**
- Ordem em `GameEngine.resolveTurn` (:688-785):
  1. ações;
  2. `EnemyRules.resolveEnemyActions` (:757);
  3. `processEndOfTurnBeforeExcessCheck` (:1698): zera Postura e `nextAttackBonusFixed` (:1709-1721), decrementa o Chamuscar (:1724-1737), descarta e pode **pausar** em `AWAITING_EXCESS_DISCARD`;
  4. `completeTurnTransitionToNextTurn` (:1845; também chamado em :861 depois do descarte): `turnNumber + 1` (:1880), `OverloadRules.advanceMeter` (:1892), +1 de Carga e revelação (:1895-1932).
- Hoje **nada é adiado**. Estado com `@EncodeDefault(NEVER)`: `EnemyCombatState` (`CombatModels.kt:221-256`) e `CombatState` (:311-371).

**Ponte da dupla**
- Escolha e validação: `DeckSelection.bridgeAbility` (`core/content/DeckRules.kt:14-17`), `validateBridge`/`availableBridges` (:95-117).
- Montagem e checagem: `buildInitialDeckFor` (`RulesetCatalogue.kt:1139-1183`) e `GameEngine.requireSharedBridge` (:29-35).
- Na jornada: `JourneyState.bridgeAbility` (`core/model/JourneyModels.kt:133`) e `JourneyDirector.effectiveBridge/selectBridge` (`core/adventure/JourneyDirector.kt:234-280`).
- O bônus de Ponte preparada vale para qualquer `BRIDGE` (`DamageAndEffectsRules.kt:138`).
- Hoje uma Ponte **não recebe** `nextAttackBonusFixed` nem consome Estilhaçar (só `isAttackCard`).

**Empréstimo e jornada**
- Estado: `JourneyState.pendingLoanCandidates` e `loaned: Map<HeroId, List<…>>` (`JourneyModels.kt:92-94`). Oferta: `JourneyConsequence.LoanChoice` (`core/content/Journey.kt:33`).
- Filtro (`JourneyDirector.kt:657-663`): exclui carta sem dono, já possuída ou já emprestada, então **uma Ponte nunca é emprestável**. Commit em :608-616; passo `LOAN_PICK` em `nextStep` (:676).
- Vitória: `confirmVictory` (:894-925) chama `finishAct`, que zera `pendingLoanCandidates` (:759, :775). **Não existe passo pós-luta.**
- Deck antes da luta: `allowedFor` = base + possuídas + emprestadas (:208-209), `effectiveDeck` (:227), `DeckSelection` (:703), `startFight` (:728).
- Voltéria: atos em `Journey.kt:527-593`; Mercado Cinza `opt_v3_mercado` (:561-566). A opção "Calibrar a Ponte" fica no ato 3.

**Economia**
- `Era.payable` (`core/content/EraCatalogue.kt:22`; Voltéria `false` em :32). `Discovery.eraPays/payable` (`core/collection/PlayerCollection.kt:39-42`).
- Chaves de Voltéria: `AchievementCatalogue.volteria` (`core/content/AchievementCatalogue.kt:115-123`, P = 65). `visitKeyOf` (:144-145) devolve null fora de Voltéria. Custo: `shopCost` (:174-177) conta só `forSale`. `byKey` (:179).
- Teste do Presente: `AchievementCatalogueTest.kt:40-57` (P = 90, C = 260). Teste ignorado de Voltéria: :398-405.
- No app:
  - `ProfileEconomy.applyRewardEvents` (`app/economy/ProfileEconomy.kt:102-110`), `appendOnce` (:76) e `recordCodexSeen` (:143);
  - `CollectionProfile.codexSeen` (`app/persistence/CollectionRepository.kt:61-73`);
  - `RessonanciaViewModel.reloadFromDisk` (:199-210) e `recordJourneyCodex` (:296);
  - `CodexRules.seenKeys`/`visitedSiteKeys` (`core/chronicle/Codex.kt:18-38`) e `codexViewOf` (`app/ui/CodexScreen.kt:95-113`).

**Bot** (`core/bot/BotPlanner.kt`): cita cartas por ID.
- Prisão: :380.
- Defesa: `enumerateLegalDefenseActions` :567/:576, só com POSTURA_LEAO, BIGORNA_FIRME e VEU_ESPELHADO.
- Runa: :688.
- Elo: :739, :750, :774. Pedido de promoção: :930.
- `when` exaustivo dos pings: :889-904.

Os 7 planejadores congelados de teste (FrozenBotPlannerV4..V7, Four/Eight/RemainingPromotionPlanner) também têm `when` exaustivo.

**Servidor 0.2.2:** `server/.../LegacyViewCompat.kt` (`ENUM_FALLBACKS` :56; a Etapa 2 entrou em :63-65) e `LegacyViewCompatTest.kt` (:31-50 `reviewedNewFields`, :88, :108). Cada ID, evento ou campo novo da `RemoteCombatView` (`core/remote/RemoteProtocol.kt:95-98`) precisa de mapeamento ou revisão.

**App**
- Arte: `app/ui/WorldVisualAssets.kt:154-176` (`cardArtRes` e `isProvisionalArt`), `when` sem `else` que **quebra a compilação com ID novo**.
- `GameCardFace` (`app/ui/GameDesignSystem.kt:148`) e `CardDetailDialog` (`app/ui/CollectionScreen.kt:406`) usam `cardDefinition(...).getValue`.
- Deck: `app/ui/DeckSelectionScreen.kt` (pool :109-112; selo "Emprestada" :187/:342; `alternativeLinePt` :235; Ponte :132/:263, que olha só `unlocked`; a confirmação em :223 **descarta em silêncio** carta fora de `collectibleAbilities`).
- Coleção: `shownInCollection` (`CollectionScreen.kt:82-85`).
- Jornada:
  - empréstimo: `JourneyScreens.kt:331-333` e :496-508;
  - deck: :612-633;
  - resumo: :727-729, com "Só a loja desbloqueia para sempre." em :728 e "Só a loja a torna sua para sempre." em `JourneyDirector.kt:533-534`;
  - recompensa: `JourneyCombatExtras.kt:182-236`;
  - textos de piloto: `JourneyScreens.kt:211` e :252.
- Prévia: `LegalEnemyTargetPreview` (`core/rules/ContextualHelpAndAssistanceModels.kt:88`, montada em `PlanAssistanceRules.kt:447`), mostrada em `CombatDecisionDialogs.kt:107` e :265-281.
- Marcas no inimigo: `BattlefieldStage.kt:302-317`, `EnemyStaging.kt:353-377` e `CombatPlaybackAndHelpComponents.kt:304-312`. O replay aplica eventos numa cópia visual (`CombatPresentation.kt:214`).
- Partículas (P9): `drawArenaParticles(tint = null)` (`ArenaParticles.kt:195-207`). `ChargeSparks` (`EnemyImmersion.kt:214-220`) e `ParticleBurst` (:228-235) não recebem `tint`; o anel já recebe (`EnemyVisualSpec.kt:263-276`).

**Goldens:** `GoldenDigestFiles` (testes `playtest/`). `card-ops-5.0.txt` em `rules/effects/EffectInterpreterParityTest.kt:71-82` (`CARD_OPS_WRITE=1`) grava o `toString` das ops de T.1/T.2/J.1/candidatas/J.2. `JourneyDigestGoldenTest` J.2 (:98-116) tem o cenário RANDOM + OwnedPolicy.ALL. `VolteriaDigestGoldenTest` (:60-66) afirma `rulesetVersion == J.2`.

**Testes de conjunto que vão precisar de atualização consciente:**
- `JourneyCardsAndCollectionTest.kt:83-88`: contagem 13/16 e `entries == J.2`.
- `JourneyCardsAndCollectionTest.kt:439-444`: sinergia sem dígitos.
- `PresentCatalogueAndBridgeTest.kt:189-200`: `unsoldAbilities == {Runa, Ponte de Geada}`.
- `RulesetOverridesTest.kt:34`.
- `JourneyBridgeViewModelTest.kt`, `CollectionAndDeckScreensTest.kt` e o instrumentado `WorldVisualThemeTest.kt:62`.

## Regras de ouro desta etapa

1. **Nenhuma op existente muda de forma.** Não renomeie campo e não acrescente parâmetro a uma `data class` de `EffectOp` que já existe: isso muda o `toString` de todas as linhas de `card-ops-5.0.txt`. Comportamento novo entra em **op nova** ou em **campo novo de `CardRankSpec`** que emite op nova ou op existente repetida. `rhenNextAttackBonusFixed` continua com esse nome.
2. **Goldens:**
   - os 10 goldens antigos em `android/core/src/test/resources/digests/` (`behavior-*`, `bot-*`, `duo-*`, `journey-5.0-J.1*` e `journey-5.0-J.2*`) têm de terminar com o **mesmo SHA-256** de entrada, anotado em `.work-backups/pre-etapa5-volteria-20261103/golden-sha256.txt`;
   - o 11º golden antigo, `card-ops-5.0.txt`, só pode ganhar linhas, sem nenhuma linha existente alterada ou removida (mostre o diff no relatório);
   - o golden de Voltéria **pode** ser regravado, porque os empréstimos mudam as jornadas, com o motivo e a taxa de vitória antes e depois no relatório;
   - se o J.2 do Presente com OwnedPolicy.ALL mudar porque a política passou a pegar cartas de Voltéria, restrinja **a política do teste** às cartas que não são de Voltéria. Não regrave.
3. **Estado novo** em `CombatState`, `EnemyCombatState`, `HeroCombatState` e `JourneyState` entra com `@EncodeDefault(EncodeDefault.Mode.NEVER)` e um padrão vazio. O rastreio da Sincronia não pode sujar o estado de lutas sem carta de sincronia (ver B5.3).
4. **Prévia = resolução** para cada carta nova e cada rank, inclusive com Sobrecarga ativa.
5. **Determinismo:** a oferta de empréstimo pós-luta é derivada do estado da jornada pelo gerador que já existe, sem fonte nova de aleatoriedade, e é idêntica depois de salvar e carregar.
6. **Efeito uma vez:** a detonação da Sentença, o empréstimo pós-luta e o crédito retroativo resolvem uma vez só, mesmo com o app fechado e reaberto no meio.

## Decisões B desta etapa (registre no relatório; o autor pode trocar)

| Id | Decisão |
|---|---|
| B5.1 | **Era da carta como dado:** `CardDefinition` ganha `eraId` (padrão `presente`). As 13 cartas têm `eraId = futuro_volteria`, entram no J.2 (sem ruleset novo; `localJourneyRuleset` continua J.2) em `journeyOnlyAbilities` (nunca em T.1/T.2/J.1) e em `unsoldAbilities` (fora da loja). Os donos ficam em `collectibleAbilities(hero)`; a Alvorada, em `collectibleBridgeAbilities`. Como técnica, a carta vale em qualquer mundo (cartas-mundos §3.1), mas nesta etapa **só chega por empréstimo em Voltéria**: nenhuma oferta do Presente a inclui. |
| B5.2 | **Números e textos:** os da cartas-mundos §4.2 nos três ranks, **com os ajustes da B5.2a**. `effectTextPt` é escrito à mão e conferido por `CatalogueTextNumbersContractTest`. A sinergia (`synergyPt`) usa as frases da §4.3 **sem dígitos**: a da Fornalha Azul vira "…somam bônus no mesmo golpe, até o teto de bônus fixo". A raridade é a da tabela e só muda a moldura. `tradeoffTextPt` é a coluna "Troca", sem o id. O `alternativeTo` é o da tabela, do mesmo herói e do mesmo tipo (a Alvorada é `ponte_flamejante`). |
| B5.2a | **Ajustes de número (T, a validar na Etapa 9).** A revisão de game design de 03/11/2026 achou cinco cartas dominadas pelo seu `alternativeTo` no J.2: a §4.2 foi escrita contra o Elo e a Postura antigos. Valem estes números, e a cartas-mundos §4.2 é atualizada no Passo 1 com a nota "ajuste Etapa 5":<br>• **Colmeia de Luz** O: 14 de Guarda a cada herói, **sem** proteção contra efeito negativo, porque o Véu O dá 12 + proteção. B e P ficam como estão.<br>• **Gaiola de Prismas:** B "5 e reduza 1 de Carga do alvo (chefe ou elite)"; P "6, Atordoar e reduza 1 de Carga"; O "8, Atordoar e reduza 2 de Carga". Hoje a Prisão B dá 8 e a P dá 10 + Congelar.<br>• **Fio Condutor:** B +10; P +12 e 4 de Guarda ao parceiro; O +14 e 6 de Guarda ao parceiro. O Elo B do J.2 dá +8.<br>• **Último Compasso:** B como está; P "Provocar; contra-ataque 15"; O "Provocar; 15% menos dano; contra-ataque 22".<br>• **Ignição Compartilhada:** números da §4.2. A Prata fica igual ao Elo Prata do J.2; a troca real é promover desde o Bronze e não ter o Exílio do Ouro. O texto de troca deixa de dizer "Ouro já na Prata".<br>Com isso, a B5.7(b) sai do contrato. Um teste de catálogo falha se algum rank de carta nova for dominado componente a componente pelo mesmo rank do seu `alternativeTo` no J.2. |
| B5.3 | **OP-1 Sincronia** (`syncBonusFixed`; op nova `SyncBonusFixed(amount)`, emitida antes do `Damage` da carta). Vale +N fixos, que entram no teto de 15, se **uma carta ou o Supremo do parceiro** atingiu este inimigo **antes, neste turno**. "Atingiu" = um componente `Damage` ou `SplashOthers` de carta (Ponte incluída) ou do Supremo do parceiro com dano recebido ≥ 1 **antes** da Guarda, então um golpe absorvido inteiro pela Guarda conta. Carta sem dano (Runa B, Sentença B) não conta. Ressonância, reações (contra-ataque, reflexão) e golpes adiados também não contam, nem o golpe do próprio herói. **Estado:** um campo novo NEVER (`partnerHitsThisTurn`, com o número do turno) e um booleano NEVER `syncTracking`, calculado no `setupCombat` como "algum dos decks iniciais tem carta com `syncBonusFixed > 0`". O rastreio só grava quando `syncTracking` é verdadeiro, de modo que lutas sem essas cartas ficam com o estado idêntico ao de hoje. `PerkTriggerState` não muda. **Prévia:** `LegalEnemyTargetPreview` ganha `syncDamage: Int?` (NEVER). Na carta com sincronia, a prévia mostra os dois valores ("12 · 18 em sincronia") **sem ler o plano do parceiro**. Na resolução vale o estado real. **Bot:** avalia sem sincronia (conservador). |
| B5.4 | **OP-3 golpe adiado, simples** (`delayedDamage`, `delayedAppliesShatter`; op nova `MarkDelayedStrike`). Ao jogar, grava no inimigo uma marca visível (`delayedStrikes`, NEVER) com o dono, o valor, o Estilhaçar, os bônus do atacante **congelados ao jogar** (fixos e %) e um `effectId` determinístico. **Detonação:** no começo de `processEndOfTurnBeforeExcessCheck`, depois das ações dos inimigos e antes de zerar a Postura e o `nextAttackBonusFixed`, de decrementar o Chamuscar e do descarte, na ordem em que as marcas foram aplicadas. Assim a pausa de descarte nunca separa a detonação, e a detonação acontece antes de +1 de Carga, +1 de Rede e da revelação. O dano passa pela função central. **Congelam ao jogar** só as fontes do atacante: a parte fixa (zero numa carta de Controle) e as %, ou seja a bênção `damagePctFor`, mais Brasa e Sobrecarga se a carta for Ataque. **Valem na detonação** as do alvo: Guarda, Chamuscar e Olhar do Inverno. Martelo e Bigorna e Brasa Rancorosa não se aplicam nem são consumidos. O teto de % vale sobre a soma. **Não consome nem usa** o Estilhaçar do alvo. Depois, se for o caso, aplica Estilhaçar (que vale para o próximo Ataque). Não é golpe direto: não dispara reflexão nem contra-ataque e não conta para a Sincronia. Alvo morto: a marca some. A marca detona mesmo com o dono Caído. Se a derrota dos heróis já foi decidida nas ações dos inimigos, nenhuma marca detona. Se a detonação derrota o último inimigo, a luta termina em vitória pelo fluxo de hoje. Se ela leva a Aurora à Fase 2, vale a função central. Os eventos novos `DelayedStrikeMarked` e `DelayedStrikeDetonated` ganham mapeamento no servidor. A Sentença Bronze não tem dano imediato: `CardPlayTargets` e `PlanAssistanceRules` precisam tratar a op como alvo inimigo, e a prévia mostra "10 no fim do turno". Ela não recebe o bônus de Sobrecarga, porque não é Ataque. |
| B5.5 | **OP-4 em carta** (`bossChargeReduction`; op nova `ReduceBossCharge(amount)`). Extraia o trecho do Supremo (`GameEngine.kt:1363-1393`) numa função que o Supremo e a carta chamam, sem mudar o Supremo (os goldens provam). Só age em chefe ou elite vivo; em inimigo comum, não faz nada. Depois de um Especial anunciado e não cancelado, cada ponto vira mitigação, como no Supremo. Nesta etapa só a Gaiola de Prismas usa (B 1, P 1, O 2; ver B5.2a). **Ordem na Gaiola:** dano, depois Atordoar, depois redução de Carga. Com o Atordoar bem-sucedido, a Carga já cai para min(Carga, 2) e a intenção é cancelada (`DamageAndEffectsRules.kt` ~444-465); o corte só reduz a Carga e não gera mitigação. Com o Atordoar barrado pela Resistência, o corte vira mitigação. Testar os dois casos. `allBossesChargeReduction` fica para o Choque em Cadeia (0.8). |
| B5.6 | **P-2, bônus do próximo Ataque em si** (`selfNextAttackBonusFixed`; op nova `SelfNextAttackFixed(amount)`, aceita no ramo POSTURE). Fica num campo próprio por herói, `selfNextAttackBonusFixed` (NEVER, em `CombatState`, porque `HeroCombatState` está congelado no esquema 0.2.2 do servidor). Ele é somado ao `nextAttackBonusFixed` antes do teto de 15, consumido pelo próximo Ataque do herói neste turno junto com o outro e zerado no fim do turno. Assim a conta mostra "Fornalha +N" ao lado de "Elo +N", que não muda. **Postura repetida:** toda carta POSTURE conta como Postura, valendo o máximo, sem somar (`EffectInterpreter.kt:334-344`). Fornalha e Postura do Leão no mesmo turno dão a maior redução, não a soma. O Fio Condutor e a Ignição Ouro usam o `rhenNextAttackBonusFixed`, que já existe (o parceiro de Ilsa é Rhen). |
| B5.7 | **Extensão pequena do compilador:** `allyGuardGain` passa a valer no ramo INSPIRATION (Fio Condutor P/O dá Guarda a Rhen), emitindo o `GainGuard` que já existe, pela função central de Guarda (Sobrecarga incluída). A proteção da Colmeia Ouro saiu na B5.2a. A P-1 (Espelho Reverso) usa o ramo GUARD do Véu sem mudar o motor, com a mesma duração do Véu. |
| B5.8 | **Alvorada Dupla:** é uma Ponte com Sincronia. Ela não recebe `nextAttackBonusFixed` nem consome Estilhaçar, como toda Ponte hoje. Ganha um dado `bridgePair = (RHEN, ILSA)`, e `validateBridge` recusa a Ponte quando a dupla não é exatamente esse par (hoje é sempre; o teste cobre o caso). Vale a regra da Ponte da dupla (eras §2.6): o mesmo ID nos dois decks, 3 cópias em cada, pode ser enviada, fusão igual. |
| B5.9 | **Empréstimo pós-luta (D6):** numa jornada de era `futuro_volteria`, ao confirmar a **vitória de uma luta que não é a final** (atos 1, 2 e 4), a jornada entra num passo novo, `POST_FIGHT_LOAN_PICK`, antes de `finishAct`. Cada herói, **mesmo Caído na vitória**, recebe **2 técnicas de Voltéria dele** que não sejam possuídas nem já emprestadas, e escolhe 1. **Oferta:** uma função pura `offerPostFightLoans(seed, actIndex, hero, excluídas)`, no molde de `offerPerks` (`JourneyDirector.kt` ~773), com SplitMix64 + Fisher–Yates sobre a ordem do catálogo, tomando as 2 primeiras. A semente vem da jornada e não da tentativa. Com 1 candidata, oferece 1; com 0, o herói pula. **Ordem:** dois subpassos, primeiro Rhen e depois Ilsa, cada um confirmado pelo jogador do próprio herói, sem voto e sem alternar o líder. **No solo,** o herói do bot escolhe a primeira das duas na ordem do catálogo e **põe a carta no deck dele no lugar do `alternativeTo` dela**, para ela ser jogada (regra simples; a Etapa 8 troca). Com isso, o texto `giveUpConsequencePt` da Prova das Antenas (`Journey.kt` ~446, "sem carta emprestada") passa a dizer "sem a técnica da torre". O empréstimo vale até o fim da jornada e **nunca entra na coleção**. O estado pendente (`pendingPostFightLoans`, NEVER) sobrevive a salvar e carregar, e o commit é idempotente. A Alvorada (Ponte) não entra nessa oferta: ver B5.10. Rota de manutenção e Feira da Caravana seguem sem luta e sem esse prêmio. Texto: "Prêmio da luta: escolha uma técnica de Voltéria emprestada até o fim da jornada." |
| B5.10 | **Alvorada Dupla pela oficina (T):** em Voltéria, a opção "Calibrar a Ponte" do ato 3 passa a dar +4 na Ponte e a emprestar a `alvorada_dupla` como Ponte da dupla até o fim da jornada, **sem a cura parcial**. Sem esse corte, ela dominaria o Mercado Cinza, que também cura. A Alvorada fica disponível no seletor, mas a Ponte escolhida não troca sozinha. O texto da opção usa `withBridgeNamePt` em vez do nome fixo "Ponte Flamejante" (`Journey.kt` ~558). Entra um `JourneyState.loanedBridges` (NEVER). `availableBridges` e o seletor de Ponte da tela de deck passam a aceitar Pontes emprestadas. Medir: na política do harness de jornada, nenhuma opção do ato 3 passa de 60% das escolhas. |
| B5.11 | **Textos de Voltéria:** onde a jornada diz "Só a loja desbloqueia para sempre." / "Só a loja a torna sua para sempre.", em Voltéria passa a dizer "Fora da loja nesta versão: só emprestada em Voltéria." Na Coleção, para quem liberou Voltéria, as 13 cartas aparecem numa seção "Técnicas de Voltéria", sem preço, com "Fora da loja nesta versão. Chegam emprestadas na jornada de Voltéria." Quem não liberou Voltéria não vê essa seção. |
| B5.12 | **Orçamento de Voltéria:** `C(volteria)` = `eraCardCost(era)` = n × 40 sobre as cartas com `eraId` da era, à venda ou não (custo de catálogo). **Sem o desconto da primeira compra:** ele é do perfil e já está no C do Presente (eras §2.2 faz a conta de Voltéria sem desconto). O `shopCost` do Presente não muda. Com 13 cartas, C = 520. P(volteria) passa de 65 para **155**, com valores por era no catálogo (o Presente não muda: P = 90, C = 260):<br>• `vila:mercado:FIGHT` 10, `vila:sinal:FIGHT` 10;<br>• `ponte_brasas:bonde:FIGHT` 10, `ponte_brasas:bonde:BONUS` 10;<br>• `ruinas_sentinela:executor:FIGHT` 25;<br>• `sino:aurora:FIGHT` 35, `sino:final_aurora:ENDING` 30;<br>• cada uma das 5 chaves de eco (SCENE de eco, com valor próprio, separado da marca de visita) 5;<br>• as marcas de visita continuam 0.<br>r = 155 / 520 = 0,298. Somar ecos que se excluem é coerente: a Crônica guarda o último resultado confirmado e pode ser reescrita (`Chronicle.kt` ~33, ~63). Deixe folga até 160 para o "final da lembrança" (0.7). Ligue `budgetOfVolteriaFitsTheBand` lendo C e P do catálogo. |
| B5.13 | **Crédito retroativo do piloto (D5) e pagamento das chaves de eco:** uma função de `ProfileEconomy` resgata cada chave de `codexSeen` cuja era seja pagante, com valor > 0 e ainda não resgatada, pelo **mesmo resgate da coleção**: Diamantes, `redeemedAchievementKeys` e linha do livro-razão com `entryId` = a chave (`appendOnce`), num só commit. Sem gravar em `redeemedAchievementKeys`, a luta pagaria a chave de novo (`PlayerCollection.kt` ~106-108). Nenhum evento de recompensa paga chave SCENE, então, com a era pagante, essa função é também **o caminho permanente** que paga as chaves de eco. Ela é chamada em `reloadFromDisk` e ao fim de cada jornada. Enquanto Voltéria tiver `payable = false`, ela não faz nada. O teste usa um catálogo de eras injetado com Voltéria pagante e prova:<br>• o crédito;<br>• a idempotência (duas chamadas, uma linha);<br>• "luta paga e depois crédito" e "crédito e depois luta" dão um único pagamento;<br>• a marca de visita (valor 0) não gera linha;<br>• a tela de descoberta mostra a chave como paga. |
| B5.14 | **P8, Códex do Presente:** a jornada do Presente passa a gravar a marca de visita `ach:presente:{site}:visita:SCENE` (valor 0) em `codexSeen` ao confirmar a escolha do ato, como Voltéria. `visitKeyOf` deixa de devolver null para o Presente. P(Presente) continua 90. A Ponte das Brasas feita pelo Pântano fica "vista" na hora. |
| B5.15 | **P9, partículas:** `ChargeSparks` e `ParticleBurst` recebem a tinta do inimigo (`spec.tint?.glow`, ou `ring` quando `glow` faltar). Sem tinta, a cor fica a de hoje. |
| B5.16 | **Bot (mínimo, sem `botPolicyVersion` nova):** cada carta nova entra nos ramos do bot que já atendem o seu `alternativeTo`, por **acréscimo**, sem mudar a escolha para as cartas antigas (os goldens provam):<br>• Fornalha Azul e Último Compasso entram na defesa de POSTURA_LEAO;<br>• Colmeia e Espelho entram na do Véu;<br>• Gaiola e Sentença entram no ramo da Prisão;<br>• Fio Condutor entra no ramo da Runa;<br>• Ignição entra no ramo do Elo e da promoção.<br>As cartas de Ataque já entram pela prévia de dano. No `when` dos pings, cada carta usa o ping do seu `alternativeTo`. Os 7 planejadores congelados de teste recebem o mesmo mapeamento só para compilar, sem mudar o comportamento. A escolha por utilidade é da Etapa 8. |
| B5.17 | **Servidor e remoto:** cada ID novo entra em `ENUM_FALLBACKS`, mapeado para o seu `alternativeTo` (a Alvorada para `PONTE_FLAMEJANTE`). Os eventos novos ganham fallback. Os campos novos da visão remota entram em `reviewedNewFields`. O remoto continua J.1, então essas cartas nunca chegam a ele. Protocolo e regras do servidor não mudam. |
| B5.18 | **Arte provisória:** a arte de cada carta nova é a do seu `alternativeTo` (como na Etapa 2), com `isProvisionalArt = true`. A Alvorada usa `art_ponte_flamejante`. Os 13 pedidos de arte do Google Flow vão no relatório, a partir da tabela da §4.3, com os blocos `[EV][RV][IV]` e a nota de que a Alvorada depende da D4 (dupla em pose). |
| B5.19 | **Versão:** versionCode 40, versionName `0.6.0-dev.5`. Não publicar em `entregas/`. |

## Passos (um trabalhador por passo, em sequência; bateria completa do README verde ao fim de cada um)

Bateria, a partir da raiz do repositório, no PowerShell:

```powershell
$env:JAVA_HOME = "$PWD\.tooling\jdk-21.0.12.1+1"; $env:ANDROID_HOME = "$PWD\.tooling\android-sdk"; $env:ANDROID_USER_HOME = "$PWD\.tooling\android-user"; $env:GRADLE_USER_HOME = "$PWD\.tooling\gradle-user"
.\android\gradlew.bat -p android :core:test :server:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --offline --no-daemon --console=plain --rerun-tasks
```

Ao fim de cada passo, anote as contagens por módulo (core, server, app; falhas e ignorados), os avisos do lint e o tempo. Confira também os SHA-256 dos goldens contra `.work-backups/pre-etapa5-volteria-20261103/golden-sha256.txt`.

**Proposta ao autor registrada pela revisão (não aplicar):** com a D6, a "Rota de manutenção" do ato 1 fica quase sempre pior que lutar. No começo da jornada a Vida está cheia, então poupar Vida vale pouco, e a luta passa a render uma técnica emprestada que a rota não dá. Entra no relatório e no roadmap como D7.

Antes do Passo 1, o orquestrador faz backup de `android/*/src` e dos goldens em `.work-backups/pre-etapa5-volteria-20261103/` e anota o SHA-256 de cada golden.

**Passo 1: cartas e ops sem adiamento.**
- 12 cartas: as 6 de Rhen, Gaiola, Fio, Ignição, Colmeia, Espelho e Alvorada, com B5.1, B5.2, B5.3, B5.5, B5.6, B5.7 e B5.8.
- Tudo o que precisa compilar com ID novo: arte provisória (B5.18), pings do bot e congelados (só o mapeamento) e `ENUM_FALLBACKS` (B5.17).
- Testes:
  - um por carta e por rank, conferindo os números da §4.2 contra o estado depois de jogar;
  - prévia = resolução por carta e rank, com e sem Sobrecarga;
  - Sincronia: parceiro bateu antes; golpe absorvido por Guarda conta; Ressonância, reação e golpe próprio não contam; teto de 15; luta sem carta de sincronia com o estado idêntico;
  - OP-4: inimigo comum não sofre nada, Especial anunciado gera mitigação, Supremo inalterado;
  - Fornalha + Fio no mesmo golpe até o teto de 15, com os dois rótulos;
  - Fornalha + Postura do Leão no mesmo turno dão a maior redução, não a soma;
  - Gaiola: Atordoar bem-sucedido e Atordoar barrado pela Resistência;
  - nenhum rank de carta nova dominado pelo seu `alternativeTo` (B5.2a);
  - a cartas-mundos §4.2 atualizada com os números da B5.2a;
  - Espelho reflete o maior valor ativo, sem somar com o Véu;
  - Alvorada: par exato, mesmo ID nos dois decks, enviável;
  - zona única (multiconjunto do deck) com as cartas novas;
  - `CatalogueTextNumbersContractTest`, sinergia sem dígitos e os testes de conjunto atualizados.

**Passo 2: OP-3 e Sentença em Contagem** (B5.4).
- Testes:
  - a ordem de detonação com duas marcas;
  - alvo morto; vitória pela detonação;
  - pausa de descarte por excesso;
  - salvar e carregar entre jogar e detonar resolve uma vez;
  - não consome o Estilhaçar do alvo, mas aplica o próprio;
  - não dispara reflexão nem contra-ataque e não conta para a Sincronia;
  - prévia "N no fim do turno";
  - eventos mapeados no servidor.

**Passo 3: bot** (B5.16).
- Testes: o bot joga cada carta nova pelo menos uma vez em 200 lutas simuladas com decks que a contêm; as escolhas para decks sem carta nova são idênticas (goldens); solo em Voltéria com as cartas emprestadas conclui sem exceção.

**Passo 4: jornada e economia no core** (B5.9, B5.10, B5.12, a parte de core da B5.13 e B5.14).
- Testes:
  - a oferta pós-luta é determinística, sobrevive a salvar e carregar, tem commit idempotente, não aparece na luta final nem no Presente e lida com pool vazio;
  - a Alvorada vem pela oficina e é selecionável como Ponte;
  - o orçamento está na faixa;
  - a marca de visita do Presente e P(Presente) = 90.
- Regrave o golden de Voltéria (com o motivo) e confirme os 11 antigos idênticos.

**Passo 5: app** (B5.11, B5.13 no app, B5.15).
- Deck com técnicas emprestadas e Ponte emprestada; a confirmação **não** pode descartar a carta emprestada.
- Tela do empréstimo pós-luta.
- Prévia "· em sincronia".
- Marca da Sentença nas três listas de status do inimigo e no replay.
- Redução de Carga pelo evento que já existe.
- Seção "Técnicas de Voltéria" na Coleção.
- Textos de Voltéria.
- Crédito retroativo.
- Partículas.
- Testes de ViewModel para empréstimo, retomada, crédito e Coleção. Um instrumentado novo, ao menos compilado, para o deck com carta emprestada e a marca da Sentença a 360 dp.

**Passo 6: versão, APK e aparelho** (B5.19).
- `assembleDebug` e `compileDebugAndroidTestKotlin`.
- Tente **uma vez** subir o emulador: veja a memória do projeto "Como subir o emulador" e reinstale e confira o versionName após cada reinício.
- Se subir, instale, rode os instrumentados e jogue Voltéria até a primeira escolha de empréstimo.
- Se travar no WHPX como antes, registre e siga. **Não chame isso de teste em aparelho.**
- Escreva o relatório.

## Fora do escopo

- Teo, Maia e as cartas deles; Forja Relâmpago, Constelação de Corvos, OP-2, OP-5 e OP-6; S-1 (0.8).
- A zona `pending`/`Prepare`, o `Stance` e o Atordoar adiado (0.7).
- Loja, `Sku`, `EntitlementStore` e venda das cartas de Voltéria (Etapas 6 e 9).
- Narrador e variantes da Rede (Etapa 7).
- Bot por utilidade e `botPolicyVersion` nova (Etapa 8).
- Paridade de sidegrade de Voltéria (Etapa 9).
- Arte final (P10, autor).
- Voltéria no remoto.

## Entrega

1. O código e os testes acima, com a bateria do README verde (`--rerun-tasks`): core, server e app, 0 falhas, lint 0 erros.
2. `entregas/evidencias-0.6.0/etapa-5-relatorio.md`, com:
   - arquivos;
   - as decisões B aplicadas e as novas;
   - tabela das 13 cartas com os números implementados;
   - o diff de `card-ops-5.0.txt` (só acréscimos);
   - os SHA-256 dos goldens antes e depois;
   - P, C e r das duas eras;
   - a taxa de vitória de Voltéria antes e depois dos empréstimos;
   - quantas vezes cada carta nova foi jogada pelo bot;
   - comandos e tempos;
   - o que foi ou não verificado em aparelho;
   - os pedidos de arte;
   - o que ficou de fora.
3. `docs/ROADMAP.md`: a linha da Etapa 5, as pendências P8 e P9 fechadas se fechadas, as decisões D5 e D6 fechadas com a data e a "Última atualização".
4. O mapa Floorplan: `.\scripts\floorplan.ps1 refresh`, depois `describe` dos arquivos novos ou marcados (em português, para leitor não técnico), `android/floorplan/recent-work.json` e `build`.
5. O README: o changelog do `0.6.0-dev.5`.

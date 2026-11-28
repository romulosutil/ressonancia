# R2 - Ruleset explícito e cartas/Supremos versionados (A5-06, A1-02, resolução de versão)

Escopo: `android/core`, `android/app`, `android/server` (código e testes). T.1/T.2 inalterados: goldens em `core/src/test/resources/digests` idênticos ao backup (`diff -rq`), nenhum teste de digest regravado. Finais de linha preservados (CRLF/LF por arquivo).

## 1. APIs alteradas (antes -> depois)

Sem default (config obrigatório; a compilação aponta quem omitir):
- `DamageAndEffectsRules.computeHitNumbers(..., config = defaultRuleset)` -> `config` obrigatório.
- `DamageAndEffectsRules.applyShatterToEnemy(...)` -> novo `config` obrigatório (texto do evento usa `shatterBonusPct`; mesma string em T.1/T.2).
- `TurnPlaybackBuilder.buildCauseAndEffectTimeline(events, config = defaultRuleset)` -> obrigatório.
- `RulesetCatalogue.ultimateDefinition(hero, config = default)` e `buildInitialDeckFor(hero, config = default)` -> obrigatórios.
- `RulesetCatalogue.cardDefinition(id)` -> `cardDefinition(id, config)` (a versão sem config foi removida). Novos: `cardsFor(config)`, `ultimatesFor(config)`. `cards` virou `baseCards` privado; `ultimates` global removido.
- `RulesetCatalogue.keywordExplanationsPt` (propriedade) -> `keywordExplanationsPt(config)` (Chamuscar usa `scorchPctPerStack/scorchDurationTurns/scorchMaxStacks`, Estilhaçar usa `shatterBonusPct`).
- `HeroCombatState.brasaBonusPct` (propriedade que lia o default) removida; fica `brasaBonusPct(config)`.
- `PlanAssistanceRules.eloTargetFusionRiskPt(..., config = configFor(state))` (usava a carta global).
- App: `ultimateStatusPt(hero, rules)`, `BattleCardVisual(..., rules)` (obrigatório, nomeado), `HeroSelectionCard`, `HowToPlayGuide`, `VictoryJournalScreen`, `QuickCardSelection`, `PlannedHandPreview`, `OverlappingSixCardFanHand`, `FanCardItem`, `AccessibleHandListSection`, `PlanReviewAndConfirmModal`, `AnimatedEnemyHudCard`, `InteractivePlanStrip` ganharam `rules`.

Default mantido apenas em criação (A5-06 permitido): `GameEngine.setupCombat`, `AdventureEngine.createNewAdventure` e as 5 funções de `ReferenceScenarios.create*` (agora repassam o config a todo o cenário, inclusive baralho e `rhenAttackAbility`). Em vez de depender do compilador, um teste de arquitetura (abaixo) exige `config =` nomeado em toda chamada de produção a esses criadores. Os defaults `= configFor(state)` já existentes (derivados do estado) ficam.

## 2. Chamadores migrados por módulo
- core: `GameEngine` (7 usos de carta, Elo), `PlanAssistanceRules` (8), `TurnPlaybackBuilder` (5), `ReferenceScenarios`, `ContextualHelpAndAssistanceModels` (tópico ESTADOS gera 10%/máx./50% do config), `PlanAssistanceRules` ("+50%" -> `shatterBonusPct`).
- app: telas de combate usam `configFor(combat)` (`CombatScreen`, `CombatDecisionDialogs`, `CombatHandComponents`, `CombatQuickSelection`, `CombatPlaybackAndHelpComponents` incl. literais 10/50, `CombatPresentation.frames`, `BattlefieldStage`, `GameDesignSystem`); `HowToPlayGuide` recebe o config (do combate no combate; criação na tela inicial); telas de novo jogo/cenários (`HomeAndAdventureScreens`) usam um único `newAdventureRules` explícito; `RessonanciaViewModel` passa `config = defaultRuleset` ao criar aventura e cenário; `MainActivity` usa o config da aventura em curso (ou o de criação) no diário.
- server: `RoomService` já passava `config` (sem mudança de código; compila contra as novas assinaturas).
- testes: ~45 chamadas em core/app/androidTest passaram a nomear o config (`RulesetCatalogue.defaultRuleset`, comportamento idêntico). `CatalogueTextNumbersContractTest` agora percorre cartas e palavras-chave de cada ruleset suportado.
- Resíduo consciente (campos serializados, não mudei formato): defaults `defaultRuleset.rulesetVersion/contentVersion` em `SaveSnapshot`, `PlaytestReport`, `RoomRegistration` (todos os escritores de produção passam a versão da aventura; `RoomRegistration` é a versão que o app pede ao criar sala). Estão na lista de permissões do teste de arquitetura, com motivo.

## 3. Números e overrides
- `RulesetConfig` ganhou `ilsaUltimateDamage=30`, `ilsaUltimateBossChargeReduction=2`, `ilsaUltimateGuardGain=15` (texto do Supremo gerado deles; string idêntica em T.1/T.2), e dois mapas de override: `cardOverrides: Map<CardAbilityId, CardDefinition>` e `ultimateOverrides: Map<HeroId, UltimateDefinition>` (vazios por padrão; `init` exige que a chave coincida com o id da definição).
- `cardDefinition(id, config) = config.cardOverrides[id] ?: baseCards[id]`; sem overrides `cardsFor` devolve a própria `baseCards` (mesma instância em T.1 e T.2).
- Exemplo para o T.3 (só números/cartas, sem tocar T.1/T.2):
```kotlin
val rulesetT3 = rulesetT2.copy(
    rulesetVersion = "5.0-T.3", contentVersion = "0.3.0",
    cardOverrides = mapOf(CardAbilityId.IMPACTO_ALVORECER to impactoV3),   // CardDefinition completa da carta
    ilsaUltimateDamage = 36, ilsaUltimateGuardGain = 12,
    scorchPctPerStack = 12, shatterBonusPct = 40
)
// candidatos (não suportados): RulesetCatalogue.candidateRulesets = mapOf(rulesetT3.rulesetVersion to rulesetT3)
// promover a suportado: incluir em supportedRulesets e, só então, mudar defaultRuleset.
```

## 4. Resposta ao item 3 (RulesetConfig é serializado?)
Não. `RulesetConfig` só aparece como parâmetro/retorno de função; nenhum modelo de `SaveSnapshot`, `StoredRoom`, protocolo remoto (`RemoteRoomView`, `wire-schema`), `PlaytestReport`, `AdventureState` ou digest o contém (esses guardam só `rulesetVersion`/`contentVersion`). Por isso os campos novos (e os mapas de override) não alteram JSON nem digest, e não precisei de tabela externa indexada por versão. Confirmado pelos goldens idênticos e pelos 156 testes anteriores verdes.

## 5. Resolução de versão (pedido adicional do orquestrador)
- `engineConfigFor` existia só para fixtures de teste com versão ad hoc (`5.0-B.3`, `RulesetConfig()` padrão) e devolvia T.1 em silêncio. Chamadores: `RulesetCatalogue.configFor(CombatState/AdventureState)` (engine, bot, telemetria, UI, servidor).
- Agora `configForVersion(version, candidates = candidateRulesets)` resolve: `supportedRulesets` -> `candidateRulesets` -> mapa legado explícito (`5.0-B.2` e `5.0-B.3` -> `rulesetT1`, o mesmo número que o fallback já usava) -> `IllegalArgumentException("Versão de regras desconhecida ...")`. Nunca T.1 por omissão.
- `candidateRulesets` (vazio) é separado: nunca entra em `supportedRulesets`, logo `rulesetFor/isSupported` o recusam (criação de aventura/sala, save, handshake do servidor) e nada o anuncia; um `init` impede a mesma versão nos dois registros.

## 6. Testes novos (+14 em core)
- `RulesetOverridesTest` (6): T.1/T.2 leem a mesma tabela (`assertSame` por carta, Supremos iguais, texto da Ilsa idêntico); texto de palavras-chave segue o config; `rulesetT2.copy(...)` com override de Impacto Bronze (12->20) e Supremo da Ilsa (30/2/15 -> 45/1/10) muda só prévia, dano, Carga e Guarda correspondentes (turno do inimigo idêntico, demais cartas e Supremo do Rhen são as mesmas instâncias/valores, baralhos idênticos); chave de override incoerente lança.
- `RulesetResolutionTest` (4): T.1/T.2 resolvem para si (via estado e aventura); legados explícitos, mas não suportados; candidato registrado só no registro resolve para o próprio config e não é suportado; versão inventada lança (versão pura, `CombatState` e `AdventureState`).
- `RulesetExplicitnessArchitectureTest` (4): `defaultRuleset` só em arquivos de criação (lista com motivo); só 7 parâmetros `config = defaultRuleset` restam (setupCombat, createNewAdventure, 5 cenários); toda chamada de produção a esses criadores nomeia `config =`; nenhum `?: rulesetT1` em `RulesetCatalogue`. Os demais casos (sem default) são garantidos pela compilação.

## 7. Contagens finais
`BOT_DIGEST_SEEDS=200 BEHAVIOR_DIGEST_SEEDS=200 ./gradlew --offline cleanTest :core:test :server:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest` -> BUILD SUCCESSFUL. core 170 (1 ignorado, era 156), server 43, app 125, 0 falhas; APK debug e APK de androidTest montados. Testes instrumentados (androidTest) apenas compilados/empacotados, não executados em aparelho.

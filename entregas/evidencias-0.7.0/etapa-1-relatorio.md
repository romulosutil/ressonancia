# Relatório — 0.7.0 · Etapa 1: Técnicas com hype de Rhen e Ilsa (`5.0-J.4`)

- **Data de fechamento:** 24/11/2026
- **Versão do app:** `0.7.0-dev.1` (`versionCode = 45`) — build interno de desenvolvimento em `android/app/build/outputs/apk/debug/app-debug.apk`, **não publicado em `entregas/`**.
- **Ruleset novo:** `5.0-J.4` (`contentVersion = "0.7.0"`), opt-in em **Mais › Regras de teste** ("Técnicas (versão final, em teste)"). **`5.0-J.2` continua o padrão offline** e **`5.0-J.1` continua o padrão remoto**.
- **Estado de verificação:** compilado, medido em simulação e aprovado na bateria `--rerun-tasks` na JVM (`0` falhas, lint `0` erros); **não instalado nem jogado em aparelho físico nem em emulador** (veja § 10).

---

## 1. Arquivos novos e alterados

Conferido contra o snapshot pré-etapa em `.work-backups/pre-0.7-etapa1-20261123/android/`:

### 1.1 Novos em `android/` (20 arquivos)

- **App · produção (9):**
  - `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/TechniqueCutInPresentation.kt`
  - `android/app/src/main/res/drawable-nodpi/art_despertar_rubro.jpg`
  - `android/app/src/main/res/drawable-nodpi/art_fortaleza_da_terra.jpg`
  - `android/app/src/main/res/drawable-nodpi/art_gatilho_continuo.jpg`
  - `android/app/src/main/res/drawable-nodpi/art_nevasca_de_diamantes.jpg`
  - `android/app/src/main/res/drawable-nodpi/art_onda_do_sol_nascente.jpg`
  - `android/app/src/main/res/drawable-nodpi/art_relicario_de_cristal.jpg`
  - `android/app/src/main/res/drawable-nodpi/art_sentenca_da_aurora.jpg`
  - `android/app/src/main/res/drawable-nodpi/art_vontade_do_rei.jpg`
- **App · testes unitários e instrumentados (2):**
  - `android/app/src/test/kotlin/br/com/ressonancia/prototype/TechniquesJ4ViewModelTest.kt`
  - `android/app/src/androidTest/kotlin/br/com/ressonancia/prototype/ui/TechniqueCutInTest.kt`
- **Core · testes, harness de medição e digests do `5.0-J.4` (9):**
  - `android/core/src/test/kotlin/br/com/ressonancia/core/RulesetJ4BaseKitTest.kt`
  - `android/core/src/test/kotlin/br/com/ressonancia/core/rules/MultiHitAndR7Test.kt`
  - `android/core/src/test/kotlin/br/com/ressonancia/core/rules/TechniquesJ4Test.kt`
  - `android/core/src/test/kotlin/br/com/ressonancia/core/bot/utility/BotUtilityTechniquesJ4Test.kt`
  - `android/core/src/test/kotlin/br/com/ressonancia/core/playtest/J4DigestGoldenTest.kt`
  - `android/core/src/test/kotlin/br/com/ressonancia/core/playtest/J4MeasurementHarness.kt`
  - `android/core/src/test/resources/digests/behavior-5.0-J.4.txt`
  - `android/core/src/test/resources/digests/bot-5.0-J.4.txt`
  - `android/core/src/test/resources/digests/journey-5.0-J.4.txt`

### 1.2 Alterados em `android/` (66 arquivos)

- **Build (1):** `android/app/build.gradle.kts` (`versionCode` `44 → 45`, `versionName` `"0.6.0" → "0.7.0-dev.1"`).
- **App · produção (13):** `ProfileEntitlements.kt`, `MainActivity.kt`, `SaveRepository.kt`, `BattlePlaybackScreen.kt`, `CollectionScreen.kt`, `CombatPresentation.kt`, `DeckSelectionScreen.kt`, `FirstMatchTips.kt`, `HomeAndAdventureScreens.kt`, `JourneyScreens.kt`, `PlaytestRules.kt`, `RessonanciaViewModel.kt`, `WorldVisualAssets.kt`.
- **Core · produção (24):** `JourneyDirector.kt`, `BotPlanner.kt`, `UtilityCoordination.kt`, `CollectionEntitlements.kt`, `Entitlement.kt`, `JourneyEntitlements.kt`, `PlayerCollection.kt`, `AchievementCatalogue.kt`, `CollectionCatalogue.kt`, `DeckRules.kt`, `Journey.kt`, `RulesetCatalogue.kt`, `CombatModels.kt`, `EventsAndResults.kt`, `IdsAndEnums.kt`, `CardPlayTargets.kt`, `DamageAndEffectsRules.kt`, `EffectInterpreter.kt`, `EffectOp.kt`, `LegacyCardCompiler.kt`, `GameEngine.kt`, `PlanAssistanceRules.kt`, `TurnPlaybackBuilder.kt`, `ShopCatalogue.kt`.
- **Core · testes e digests (26):** `UtilityParityTest.kt`, `CatalogueTextNumbersContractTest.kt`, `EightPromotionPlanner.kt`, `FourPromotionPlanner.kt`, `FrozenBotPlannerV4.kt`, `FrozenBotPlannerV5.kt`, `FrozenBotPlannerV6.kt`, `FrozenBotPlannerV7.kt`, `JourneyCardsAndCollectionTest.kt`, `LocalPlaytestRulesetsTest.kt`, `CardSpecFields.kt`, `DuoPlanningEmulation.kt`, `DuoPlaytestHarness.kt`, `PlayerProfiles.kt`, `PresentCatalogueAndBridgeTest.kt`, `RemainingPromotionPlanner.kt`, `CompilerSpecFieldsTest.kt`, `EffectInterpreterParityTest.kt`, `PlanAssistanceParityTest.kt`, `SentencaEmContagemTest.kt`, `VolteriaCardsTest.kt`, `RulesetT3Cand2Test.kt`, `RulesetT3Cand3Test.kt`, `RulesetT3Cand4Test.kt`, `ShopCatalogueTest.kt`, `card-ops-5.0.txt`.
- **Server (2):** `LegacyViewCompat.kt`, `LegacyViewCompatTest.kt`.

### 1.3 Documentos e mapa fora de `android/`

- Criados: [etapa-1-medicao.md](etapa-1-medicao.md) e este relatório.
- Atualizados: [docs/ROADMAP.md](../../docs/ROADMAP.md), [README.md](../../README.md), [docs/cartas-base-e-estilos.md](../../docs/cartas-base-e-estilos.md) (§12) e mapa Floorplan em `android/floorplan/`.

---

## 2. Decisões B aplicadas e observações novas

| Id | Aplicação nesta etapa |
|---|---|
| B1 | `RulesetCatalogue.rulesetJ4` (`"5.0-J.4"`, `contentVersion = "0.7.0"`) copiado de `rulesetJ2` com flags explícitas (`inspirationLimitPerHero = true`, `multiHitSumsPerTarget = true`, `techniqueCutIn = true`, `fixedBonusMainTargetOnly = true`, `baseKitJ4 = true`, `compilerJ4Extensions = true`, `partnerNeutralCopy = true`). Selecionável em **Regras de teste** (`"Técnicas (versão final, em teste)"`); `localJourneyRuleset` segue `5.0-J.2` e `remoteJourneyRuleset` segue `5.0-J.1`. |
| B2 | `eloResolvedThisTurn` preservado para rulesets antigos; `5.0-J.4` adiciona `inspirationResolvedBy: Set<HeroId>` (`@EncodeDefault(EncodeDefault.Mode.NEVER)`). Motor, UI e bot leem exclusivamente a função única `inspirationSpentBy(state, hero)`. `BotPlanner` (`bridge-7`) e bots congelados `V4`–`V7` não recebem `5.0-J.4`. |
| B3 | Campo interno `rhenNextAttackBonusFixed` preservado; textos e cópia de combate/dicas iniciais em `5.0-J.4` usam `"o parceiro"` (`partnerNeutralCopy`, `toPartnerCopyPt`). |
| B4 | Kit base do `5.0-J.4` (`Golpe de Forja`, `Muralha Rubra`, `Clamor da Forja` para Rhen; `Agulha de Cristal`, `Véu Espelhado`, `Elo de Ressonância` para Ilsa) derivado do ruleset em `CollectionCatalogue.baseAbilities(hero, config)` / `CollectionEntitlements.withConfig` / `DeckRules`, nunca gravado no save. Deck livre (3 habilidades distintas do herói). `elo_inspiracao` excluído de `cardsFor(rulesetJ4)`. `alternativeTo` atualizado por `cardOverrides` (`j4AlternativeRemap`). |
| B5 | Campo `hits: Int = 1` em `CardRankSpec` e op `MultiHit(hits, perHit, removesGuardBeforeHit)` em `EffectOp.kt` com resolução pela regra do menor `k`, bônus fixos/remoção de Guarda apenas no alvo principal (teto 15), Estilhaçar consumido ao fim da carta, transbordo `direita → esquerda` via `MultiHitOverflow` e prévia igual à soma no alvo principal. |
| B6 | Extensões EXT-1 (`selfNextAttackBonusFixed`), EXT-3 (`Reflect` em Postura respeitando maior reflexão ativa), EXT-4 (`ReduceBossCharge`/`Stun` em Inspiração), EXT-5 (`MarkDelayedStrike` em Inspiração) e ajuste da regra "efeito só no parceiro" para não exigir parceiro de pé em Inspiração com efeito no inimigo ou em si. Tudo travado por `compilerJ4Extensions`: aceito no `5.0-J.4` e recusado no `5.0-J.2`. |
| B7 | `Onda do Sol Nascente` e `Dragão do Crepúsculo` usam `MarkDelayedStrike` (OP-3): congelam/consomem Clamor, Despertar e Sobrecarga na marcação, não consomem Estilhaçar nem abrem Sincronia, e têm o dano reduzido pela Guarda inimiga na detonação. |
| B8 | Nomes, `effectTextPt`, `tradeoffTextPt` e `synergyPt` (sem dígitos) livres de termos da coluna "Inspiração" de §12 e de referências comparativas de obra. Coberto por teste de contrato no motor. |
| B9 | `TechniqueCutInPresentation.kt` exibe `TechniqueCutInBanner` sobre a arena (~700 ms animada, ~400 ms estática com movimento reduzido) sempre que resolve carta com `isTechniquePack = true` e `rules.techniqueCutIn = true`, em solo, dupla no aparelho e replay, sem bloquear toque nem exigir som. |
| B10 | As 18 técnicas têm `lineId = "tecnicas"`, `eraId = null` e `isTechniquePack = true`. `ShopCatalogue` gera os 6 SKUs `THEME_PACK` (`pack:tecnicas:<packId>`) com `SkuPrice.RealMoney(null)` e `onSale = false`, e os 18 SKUs `CARD` a `40 ◆` em `unsoldAbilities` (`onSale = false`). Na Coleção aparecem agrupadas na seção **"Técnicas"** com a nota `"Fora da loja nesta versão."`. |
| B11 | Interruptor **"Liberar todas as técnicas (só teste)"** exibido na tela **Mais** quando `5.0-J.4` está ligado (`PlaytestRules.J4_LOAN_TOGGLE_TAG`). Injeta as 18 técnicas via `EntitlementSource.TEST_LOAN` (`JourneyDirector` parâmetro `extraLoaned`, nunca gravado em `SaveSnapshot` nem no livro-razão). |
| B12 | 8 ilustrações finais entregues em `assets-staging/cartas/` integradas em `drawable-nodpi/art_<ability_code>.jpg` (`840×1080`, `7:9`, `isProvisionalArt = false`); as outras 10 técnicas e 5 cartas base novas do `5.0-J.4` continuam usando arte do `alternativeTo` com `isProvisionalArt = true`. |
| B13 | `UtilityCoordination` aceita Inspiração de Rhen quando `inspirationLimitPerHero = true`; simulador do bot usa a mesma resolução da OP-2 (`MultiHit`); sinais leem `Clamor da Forja` / `Despertar Rubro` / `Vontade do Rei` / `Pacto Antigo`. Mantida a `botPolicyVersion = "bridge-8-utilidade"`, comprovado pelos goldens antigos idênticos. |
| B14 | Novos `CardAbilityId` e `MultiHitOverflow` mapeados em `LegacyViewCompat.kt` para clientes `0.2.2`; remoto permanece exclusivamente em `5.0-J.1`. |
| B15 | `android/app/build.gradle.kts` atualizado para `versionCode = 45` e `versionName = "0.7.0-dev.1"`, sem publicação em `entregas/`. |

### Observações e desvios registrados durante a execução

1. **Ambiente offline do Gradle (`GRADLE_USER_HOME`):** o diretório `.tooling\gradle-user` não possuía os AARs AndroidX em cache offline; a bateria completa foi executada apontando `GRADLE_USER_HOME` para `"$env:USERPROFILE\.gradle"`.
2. **Enquadramento e revisão visual das 8 artes integradas (`art_*.jpg`):** os 8 originais (`1536×2752`) foram recortados para `840×1080` (`7:9`, JPEG q=90) e inspecionados visualmente (com ajuste de `y` em 4 imagens para `y=0`/`y=10` evitando corte de cabeça, ponta de lâmina ou esfera). **Achado para o autor (P28):** em `art_despertar_rubro.jpg`, Rhen aparece disparando de mãos nuas com a espada embainhada na cintura, divergindo da decisão D de 05/11/2026 em `docs/cartas-base-e-estilos.md` §12 ("toda técnica do Rhen nasce da espada"). A imagem foi integrada como recebida para revisão do autor.
3. **Sem alteração nos números B de §12:** os resultados de `J4MeasurementHarness` colocaram `bot+bot` dentro das metas em todas as 5 lutas desde a primeira medição; nenhum número B foi ajustado.
4. **Compatibilidade de API interna (`CollectionEntitlements.withConfig` e `DuoPlanningEmulation`):** os construtores pré-existentes de `CollectionEntitlements` permaneceram intactos para preservar `EntitlementsAndPurchaseTest`; o enumerador de ofertas de teste (`DuoPlanningEmulation`) despacha por `CardPlayTargets.kindOf` apenas quando `config.baseKitJ4 = true`, preservando os rulesets anteriores byte a byte.
5. **Layout de `MoreScreen` em 360×640 dp:** espaçamentos verticais da tela **Mais** foram ajustados e `J4_LOAN_TOGGLE_TAG` é exibido apenas com J.4 ativo, mantendo 0 px de rolagem em `PreCombatScreensFitTest`.

---

## 3. Catálogo implementado no `5.0-J.4` (24 cartas)

### 3.1 Kit base novo (6 cartas — direito derivado em `5.0-J.4`)

| Herói | Código | Nome | Tipo | Bronze | Prata | Ouro | Arte |
|---|---|---|---|---|---|---|---|
| Rhen | `golpe_de_forja` | Golpe de Forja | Ataque | 12 | 16 · Sincronia +4 | −Guarda · 24 · Sincronia +6 | Provisória (`art_impacto_alvorecer`) |
| Rhen | `muralha_rubra` | Muralha Rubra | Postura | Prov · 5 G | Prov · 25% red · 6 G · 6 CA | Prov · 35% red · 8 G · 12 CA · Imun | Provisória (`art_postura_leao`) |
| Rhen | `clamor_da_forja` | Clamor da Forja | Inspiração | +7 parc | +9 parc · 4 G parc | +11 parc · 6 G parc | Provisória (`art_brado_rubro`) |
| Ilsa | `agulha_de_cristal` | Agulha de Cristal | Ataque | 8 | 11 · Sincronia +3 | 15 · Cong · Est | Provisória (`art_prisao_cristal`) |
| Ilsa | `veu_espelhado` | Véu Espelhado *(mantido do J.2)* | Guarda | 8 G alvo | 12 G alvo · Refl 4 | 12 G dupla · Anula | Final (`art_veu_espelhado.jpg`) |
| Ilsa | `elo_de_ressonancia` | Elo de Ressonância | Inspiração | +8 parc | Prom 1 (<Ouro) | Prom 1 (<Ouro) · +6 parc | Provisória (`art_elo_inspiracao`) |

### 3.2 As 18 Técnicas da linha `"tecnicas"` (6 pacotes, fora da loja nesta versão)

| Herói | Pacote | Código | Nome | Tipo | Comp. (`alt`) | Ext. | Bronze | Prata | Ouro | Arte |
|---|---|---|---|---|---|---|---|---|---|---|
| Rhen | Fúria de Ki | `onda_do_sol_nascente` | Onda do Sol Nascente | Ataque | `golpe_de_forja` | OP-3 | 13 adiado | 18 adiado | 26 adiado · Est | Final (`art_onda_do_sol_nascente.jpg`) |
| Rhen | Fúria de Ki | `despertar_rubro` | Despertar Rubro | Inspiração | `clamor_da_forja` | EXT-1 | +4 parc · +3 si | +5 parc · +4 si | +6 parc · +5 si · 4 G parc | Final (`art_despertar_rubro.jpg`, ver P28) |
| Rhen | Fúria de Ki | `fortaleza_da_terra` | Fortaleza da Terra | Postura | `muralha_rubra` | — | Prov · 10% red · 3 G | Prov · 30% red · 4 G | Prov · 40% red · 6 G · Imun | Final (`art_fortaleza_da_terra.jpg`) |
| Rhen | Lâmina Lendária | `gatilho_continuo` | Gatilho Contínuo | Ataque | `golpe_de_forja` | OP-2 | 2×4 · Sincronia +6 | 3×4 · Sincronia +10 | −Guarda · 4×5 · Sincronia +12 | Final (`art_gatilho_continuo.jpg`) |
| Rhen | Lâmina Lendária | `cruz_do_amanhecer` | Cruz do Amanhecer | Inspiração | `clamor_da_forja` | — | 4 dano · +3 parc | 5 dano · +5 parc | 7 dano · +7 parc · 4 G parc | Provisória |
| Rhen | Lâmina Lendária | `guarda_larga` | Guarda Larga | Postura | `muralha_rubra` | — | Prov · 8 CA | Prov · 15% red · 12 CA | Prov · 25% red · 18 CA · Imun | Provisória |
| Rhen | Grande Rota | `corte_do_ogro` | Corte do Ogro | Ataque | `golpe_de_forja` | — | −Guarda · 7 | −Guarda · 13 | −Guarda · 27 | Provisória |
| Rhen | Grande Rota | `lamina_de_ferro_negro` | Lâmina de Ferro Negro | Postura | `muralha_rubra` | EXT-3 | Prov · 4 G · Refl 3 | Prov · 9 G · Refl 5 | Prov · 20% red · 12 G · Refl 9 · Imun | Provisória |
| Rhen | Grande Rota | `vontade_do_rei` | Vontade do Rei | Inspiração | `clamor_da_forja` | EXT-4 | +4 parc · −1 Carga | +6 parc · −1 Carga | +5 parc · Atord · −1 Carga | Final (`art_vontade_do_rei.jpg`) |
| Ilsa | Gelo Sagrado | `nevasca_de_diamantes` | Nevasca de Diamantes | Ataque | `agulha_de_cristal` | R7 | 5 · onda 4 | 7 · Cong · onda 6 | 9 · Cong · Est · onda 8 | Final (`art_nevasca_de_diamantes.jpg`) |
| Ilsa | Gelo Sagrado | `sentenca_da_aurora` | Sentença da Aurora | Inspiração | `elo_de_ressonancia` | EXT-5 | 8 adiado | 10 adiado · Est | 15 adiado · Est | Final (`art_sentenca_da_aurora.jpg`) |
| Ilsa | Gelo Sagrado | `relicario_de_cristal` | Relicário de Cristal | Guarda | `veu_espelhado` | — | 10 G parc | 14 G parc | 18 G parc · Refl 4 | Final (`art_relicario_de_cristal.jpg`) |
| Ilsa | Invocações | `dragao_do_crepusculo` | Dragão do Crepúsculo | Ataque | `agulha_de_cristal` | OP-3 | 10 adiado | 14 adiado · Est | 20 adiado · Est | Provisória |
| Ilsa | Invocações | `guardiao_rubi` | Guardião Rubi | Guarda | `veu_espelhado` | — | 6 G parc · Refl 3 | 9 G parc · Refl 5 | 12 G parc · Refl 7 | Provisória |
| Ilsa | Invocações | `pacto_antigo` | Pacto Antigo | Inspiração | `elo_de_ressonancia` | — | +5 parc · 3 G parc | +8 parc · 4 G parc | +11 parc · 6 G parc | Provisória |
| Ilsa | Alquimia | `transmutacao_de_batalha` | Transmutação de Batalha | Ataque | `agulha_de_cristal` | R7 | 4 todos | −Guarda · 6 todos | −Guarda · 9 todos | Provisória |
| Ilsa | Alquimia | `muralha_alquimica` | Muralha Alquímica | Guarda | `veu_espelhado` | — | 5 G cada | 7 G cada · Anula | 12 G cada · Anula | Provisória |
| Ilsa | Alquimia | `troca_equivalente` | Troca Equivalente | Inspiração | `elo_de_ressonancia` | CE-8 | Prom 1 Bronze | Prom até 2 Bronze | Prom até 2 (<Ouro) · Exílio | Provisória |

---

## 4. Mapa de `alternativeTo` no `5.0-J.4`

Aplicado via `j4AlternativeRemap` (`RulesetConfig.cardOverrides`) para as cartas pré-existentes + definição direta nas 18 técnicas. `elo_inspiracao` não faz parte de `cardsFor(rulesetJ4)` (substituído por `elo_de_ressonancia`):

| Carta base de comparação no `5.0-J.4` | Cartas mapeadas (`alternativeTo`) |
|---|---|
| `golpe_de_forja` | Antigas/Voltéria: `impacto_alvorecer`, `investida_rubra`, `corte_solar`, `lamina_ascendente`, `canhao_de_forja`, `nucleo_giratorio`, `queda_da_bigorna`, `martelo_do_colosso`<br>Técnicas: `onda_do_sol_nascente`, `gatilho_continuo`, `corte_do_ogro` |
| `muralha_rubra` | Antigas/Voltéria: `postura_leao`, `bigorna_firme`, `fornalha_azul`, `ultimo_compasso`<br>Técnicas: `fortaleza_da_terra`, `guarda_larga`, `lamina_de_ferro_negro` |
| `clamor_da_forja` | Antigas: `brado_rubro`<br>Técnicas: `despertar_rubro`, `cruz_do_amanhecer`, `vontade_do_rei` |
| `agulha_de_cristal` | Antigas/Voltéria: `prisao_cristal`, `lanca_de_cristal`, `nevasca_fina`, `gaiola_de_prismas`, `sentenca_em_contagem`<br>Técnicas: `nevasca_de_diamantes`, `dragao_do_crepusculo`, `transmutacao_de_batalha` |
| `veu_espelhado` | Antigas/Voltéria: `geada_protetora`, `colmeia_de_luz`, `espelho_reverso`<br>Técnicas: `relicario_de_cristal`, `guardiao_rubi`, `muralha_alquimica` |
| `elo_de_ressonancia` | Antigas/Voltéria: `runa_da_fissura`, `fio_condutor`, `ignicao_compartilhada`<br>Técnicas: `sentenca_da_aurora`, `pacto_antigo`, `troca_equivalente` |

---

## 5. Diff de `card-ops-5.0.txt` (somente acréscimos)

- **Linhas antes (backup):** `309` | **SHA-256 antes:** `2D5C2E91BDC39679E83DD7AFB083C030E365A84AAC753254102A59F844B6E2AB`
- **Linhas depois:** `462` (`+153` linhas = 51 habilidades × 3 ranks do ruleset `5.0-J.4`, nas linhas `310`–`462`) | **SHA-256 depois:** `A83107383ECAE7485D93690A2AC811218CADD2765A998D5AAD31ECB4C44575D7`
- **Prefixo preservado:** as 309 linhas originais (`T.1`, `T.2`, `J.1`, `J.2`) estão **100% idênticas byte a byte** (`prefixExact = true`).
- **Principais ops novas/estendidas nas linhas de `5.0-J.4`:**
  - `MultiHit(hits, perHit, removesGuardBeforeHit)` em `gatilho_continuo` (Bronze `2×4`, Prata `3×4`, Ouro `4×5`, `removesGuardBeforeHit=true`);
  - `SelfNextAttackFixed` em Inspiração (`despertar_rubro`, EXT-1);
  - `Reflect(target=SELF)` em Postura (`lamina_de_ferro_negro`, EXT-3);
  - `ReduceBossCharge(amount=1)` e `Stun` em Inspiração (`vontade_do_rei`, EXT-4);
  - `MarkDelayedStrike` em Inspiração (`sentenca_da_aurora`, EXT-5);
  - `ExileStackOnPlay` em `troca_equivalente GOLD` (CE-8).

---

## 6. SHA-256 dos goldens (antes e depois)

Todos os **14 goldens congelados anteriores** permaneceram com SHA-256 idêntico ao snapshot de referência (`golden-sha256.txt`):

| Arquivo | SHA-256 antes (backup) | SHA-256 depois | Igual? |
|---|---|---|---|
| `behavior-bot-5.0-T.2-seeds-1-200.txt` | `0D159CDF409395C0F196334F0367807CAFC266A8FBA474D46FA5268C88F32FB3` | `0D159CDF409395C0F196334F0367807CAFC266A8FBA474D46FA5268C88F32FB3` | Sim |
| `behavior-bot-utility-5.0-T.2-seeds-1-200.txt` | `7E147CC455D92FDB5B435B3D3F1B30EB26E80898E52C449DCCF5E682DF5DF940` | `7E147CC455D92FDB5B435B3D3F1B30EB26E80898E52C449DCCF5E682DF5DF940` | Sim |
| `behavior-duo-5.0-T.1-seeds-1-200.txt` | `C7CCAFBA21FF341CA976E81FCB6E4B24C8D2651C77E6F4AB20A3B18BB54E0BD6` | `C7CCAFBA21FF341CA976E81FCB6E4B24C8D2651C77E6F4AB20A3B18BB54E0BD6` | Sim |
| `behavior-duo-5.0-T.2-seeds-1-200.txt` | `CC93303F8492A33CFE2FF736EBE636FDB299C8919D9C769930CF1C9B4E0D75C1` | `CC93303F8492A33CFE2FF736EBE636FDB299C8919D9C769930CF1C9B4E0D75C1` | Sim |
| `bot-5.0-T.1-seeds-1-200.txt` | `14F0430CA84FCDF0B90BA686F4B8FF151F1443B29640E65AF966D42719921E14` | `14F0430CA84FCDF0B90BA686F4B8FF151F1443B29640E65AF966D42719921E14` | Sim |
| `duo-5.0-T.1-seeds-1-200.txt` | `1FB11F3171D3BD6296753C57060AA9B9AEC85E32BA85C6715196EA757BD1B9EB` | `1FB11F3171D3BD6296753C57060AA9B9AEC85E32BA85C6715196EA757BD1B9EB` | Sim |
| `duo-5.0-T.2-seeds-1-200.txt` | `B11E4F492009C1220186B4186581834834130ACB46AE94A417E26BBFAA67B953` | `B11E4F492009C1220186B4186581834834130ACB46AE94A417E26BBFAA67B953` | Sim |
| `journey-5.0-J.1-provas-seeds-1-50.txt` | `099A6F41E17C480EAC1FC9894D57F4EBB3CA8C5958DF8F31098C760FB92DF8C7` | `099A6F41E17C480EAC1FC9894D57F4EBB3CA8C5958DF8F31098C760FB92DF8C7` | Sim |
| `journey-5.0-J.1-seeds-1-50.txt` | `3248825593F2F06ACD8F8AD10275327E3705ADF6604558AF9EC1B96F958504DA` | `3248825593F2F06ACD8F8AD10275327E3705ADF6604558AF9EC1B96F958504DA` | Sim |
| `journey-5.0-J.2-provas-seeds-1-50.txt` | `B7A01BE4B015B950CA09364D15833A3A1E25D3603C94D6D23F0FA7255462CEE7` | `B7A01BE4B015B950CA09364D15833A3A1E25D3603C94D6D23F0FA7255462CEE7` | Sim |
| `journey-5.0-J.2-seeds-1-50.txt` | `072ECAE2AA6746DD1E592ECBD4315078D0C255AB96882328446EE79D0E7AB1EB` | `072ECAE2AA6746DD1E592ECBD4315078D0C255AB96882328446EE79D0E7AB1EB` | Sim |
| `journey-volteria-5.0-J.2-seeds-1-50.txt` | `56A6C9D91F928FFF0837A53C70C9A2EAC7CA98F7E5AE50358AD689ED6015899C` | `56A6C9D91F928FFF0837A53C70C9A2EAC7CA98F7E5AE50358AD689ED6015899C` | Sim |
| `journey-volteria-utility-5.0-J.2-seeds-1-50.txt` | `E5F37EBA158EA4C350F07F3285EBD6C47B72CCBFA0166F295A3D7AEEAEB6B39C` | `E5F37EBA158EA4C350F07F3285EBD6C47B72CCBFA0166F295A3D7AEEAEB6B39C` | Sim |
| `narrator-decisions-5.0-seeds-1-50.txt` | `AE1B1107DBB1862C0181A68E09F08E866CB2DCCBB8DB6798793C564F4D6736EF` | `AE1B1107DBB1862C0181A68E09F08E866CB2DCCBB8DB6798793C564F4D6736EF` | Sim |

**Goldens novos criados para `5.0-J.4`** (`J4DigestGoldenTest`, bytes e SHA-256 atuais):

| Arquivo | Tamanho | SHA-256 |
|---|---|---|
| `behavior-5.0-J.4.txt` | `16.226` bytes | `0968BD71EA824A30D59356A12E3E057A86FE6955CBDDA7C236249B17ED6C0FAA` |
| `bot-5.0-J.4.txt` | `66.368` bytes | `6AF9313C431841BE7F810CB4AAE5AF235E2281EC62055EE2C08583A10B3ADCCB` |
| `journey-5.0-J.4.txt` | `57.728` bytes | `1500B23A85ECDCA4B9A8ADFEF4785ECE6B73B253E15CD2AB653263B994D6FC35` |

---

## 7. Medição em simulação (Passo 4)

Relatório completo em [etapa-1-medicao.md](etapa-1-medicao.md) (tempo de execução do harness `J4MeasurementHarness`: `84,8 s`; `1.000` pares de sementes por luta nas 3 duplas + `1.000` jornadas completas de Solvarra com Provas ligadas):

- **Kit base `5.0-J.4` vs `5.0-J.2` (`bot+bot`):** todas as 5 lutas dentro das metas (`0,0%` derrota):
  - Comum (Vila, meta 3–5): `3,30` turnos (`Δ +0,34 [0,31; 0,38]`), dano Rhen `129,8 → 109,0`, Ilsa `50,2 → 71,0`.
  - Comum (Rastros, meta 3–5): `3,39` turnos (`Δ +0,30 [0,27; 0,34]`), dano Rhen `133,8 → 116,2`, Ilsa `55,7 → 73,0`.
  - Comum (Caravana, meta 3–5): `4,59` turnos (`Δ +0,85 [0,81; 0,89]`), dano Rhen `206,0 → 170,9`, Ilsa `64,0 → 99,1`.
  - Elite (Sentinela Ancestral, meta 4–6): `5,19` turnos (`Δ +0,28 [0,24; 0,32]`), dano Rhen `243,4 → 220,7`, Ilsa `107,4 → 126,2`.
  - Chefe (Kael, meta 6–8): `6,74` turnos (`Δ +0,44 [0,39; 0,50]`), dano Rhen `383,5 → 353,5`, Ilsa `183,0 → 205,2`.
  - **Jornadas completas (`bot+bot`):** `100,0% (1000/1000)` concluídas em ambos os rulesets, `14,76` turnos acumulados em `5.0-J.4` (`13,43` no `5.0-J.2`), `0` violações de invariantes.
- **Duplas mistas com novato (`PlayerProfiles.NOVATO`):** `bot(R)+nov(I)` ficou dentro das metas em todas as 5 lutas (`3,41` / `3,61` / `4,65` / `5,47` / `7,49`); `nov(R)+bot(I)` ficou nas metas nas 4 primeiras (`3,62` / `3,79` / `4,93` / `5,83`) e fechou Kael mais rápido que no J.2 (`8,19` vs `8,24`, `Δ -0,06 [-0,14; 0,02]`, `0,0%` derrota). **Conclusão:** nenhum número B de §12 precisou de ajuste.
- **Efeito isolado `Clamor da Forja` no lugar de `Investida Rubra` (`bot+bot`, em `5.0-J.4`):** o dano do Rhen cai `-15,6` a `-43,8` (`Kael: 397,4 → 353,5`) e o dano da Ilsa sobe `+15,8` a `+37,8` (`Kael: 167,5 → 205,2`), com `+0,27` a `+0,64` turno e `0,0%` derrota.
- **Estudo CE-8 (`Troca Equivalente` Ouro — Exílio):** em 1.000 pares `bot+bot` com a carta no deck, `Troca Equivalente` Ouro saiu naturalmente `757×` na Sentinela e `920×` no Kael (e `1000/1000` nos cenários forçados em Ouro), resultando em `Δ` turnos `0,000 [0,000; 0,000]` e `Δ` derrota `0,00 [0,00; 0,00]` pp nos 4 cenários, porque os combates de Solvarra terminam em 5–7 turnos antes que cópias descartadas retornem após reembaralhamento.

---

## 8. Quantas vezes cada técnica foi jogada pelo bot (B13)

Medido por `BotUtilityTechniquesJ4Test.utilityBotPlaysEveryJ4TechniqueAtLeastOnceIn200Fights` em **200 lutas simuladas** por técnica com `UtilityBotPlanner` (`bridge-8-utilidade`):

| Código | Nome | Herói | Jogadas (`PLAY`) | Lutas em que saiu (de 200) |
|---|---|---|---:|---:|
| `onda_do_sol_nascente` | Onda do Sol Nascente | Rhen | 707 | 200/200 |
| `despertar_rubro` | Despertar Rubro | Rhen | 410 | 195/200 |
| `fortaleza_da_terra` | Fortaleza da Terra | Rhen | 173 | 129/200 |
| `gatilho_continuo` | Gatilho Contínuo | Rhen | 652 | 200/200 |
| `cruz_do_amanhecer` | Cruz do Amanhecer | Rhen | 510 | 200/200 |
| `guarda_larga` | Guarda Larga | Rhen | 348 | 199/200 |
| `corte_do_ogro` | Corte do Ogro | Rhen | 641 | 200/200 |
| `lamina_de_ferro_negro` | Lâmina de Ferro Negro | Rhen | 297 | 195/200 |
| `vontade_do_rei` | Vontade do Rei | Rhen | 491 | 192/200 |
| `nevasca_de_diamantes` | Nevasca de Diamantes | Ilsa | 619 | 200/200 |
| `sentenca_da_aurora` | Sentença da Aurora | Ilsa | 537 | 200/200 |
| `relicario_de_cristal` | Relicário de Cristal | Ilsa | 185 | 138/200 |
| `dragao_do_crepusculo` | Dragão do Crepúsculo | Ilsa | 636 | 200/200 |
| `guardiao_rubi` | Guardião Rubi | Ilsa | 239 | 167/200 |
| `pacto_antigo` | Pacto Antigo | Ilsa | 507 | 200/200 |
| `transmutacao_de_batalha` | Transmutação de Batalha | Ilsa | 566 | 200/200 |
| `muralha_alquimica` | Muralha Alquímica | Ilsa | 144 | 111/200 |
| `troca_equivalente` | Troca Equivalente | Ilsa | 476 | 200/200 |

---

## 9. Comandos, tempos, bateria de testes e APK

### Comando exato da bateria final

```powershell
$root = (Get-Location).Path
$env:JAVA_HOME = Join-Path $root ".tooling\jdk-21.0.12.1+1"
$env:PATH = "$($env:JAVA_HOME)\bin;$env:PATH"
$env:ANDROID_HOME = Join-Path $root ".tooling\android-sdk"
$env:ANDROID_USER_HOME = Join-Path $root ".tooling\android-user"
$env:GRADLE_USER_HOME = "$env:USERPROFILE\.gradle"
.\android\gradlew.bat -p android :core:test :server:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --offline --no-daemon --console=plain --rerun-tasks
```

### Resultados observados

- **Tempo total do Gradle:** `7m 35s` (`455,2 s`), `71/71` actionable tasks executadas, código de saída `0`.
- **`core` (`:core:test`):** `695` testes (`108` suítes), `0` falhas, `0` erros, `7` ignorados (harnesses opt-in). Inclui `RulesetJ4BaseKitTest`, `MultiHitAndR7Test`, `TechniquesJ4Test`, `BotUtilityTechniquesJ4Test`, `J4DigestGoldenTest` e `CatalogueTextNumbersContractTest`.
- **`server` (`:server:test`):** `51` testes (`8` suítes), `0` falhas, `0` erros, `0` ignorados.
- **`app` (`:app:testDebugUnitTest`):** `347` testes (`48` suítes), `0` falhas, `0` erros, `0` ignorados (inclui `TechniquesJ4ViewModelTest` e `PreCombatScreensFitTest`).
- **`:app:compileDebugAndroidTestKotlin`:** compilado sem erros (inclui `TechniqueCutInTest` cobrindo 360 dp com `"Transmutação de Batalha"` e movimento reduzido).
- **`:app:lintDebug`:** `0` erros, `13` avisos (`GradleDependency`: 6, `VectorPath`: 3, `LockedOrientationActivity`: 1, `DiscouragedApi`: 1, `UnusedResources`: 1, `MissingApplicationIcon`: 1).
- **APK gerado (`:app:assembleDebug`):**
  - Caminho: `android/app/build/outputs/apk/debug/app-debug.apk` (**não copiado para `entregas/`**)
  - Versão: `0.7.0-dev.1` (`versionCode = 45`)
  - Tamanho: `55.282.125` bytes
  - SHA-256: `2C7897B171018CC3FE0BB66998824790B5238199DF2548484A2EB7C31DA191F9`

---

## 10. Verificação em aparelho / emulador

- **Não instalado nem jogado em aparelho físico nem em emulador.**
- `adb devices` não listou nenhum aparelho físico ligado por USB.
- **Tentativa única de subir o emulador `pdv-acesso-api35-curto` (Passo 6):** falhou imediatamente na inicialização porque o AVD (`C:\p\pdv-avd`) aponta para uma imagem `android-35` ausente em `.tooling\android-sdk`:
  - `WARNING | C:\Users\sutil\dev\Pessoal\rpg-coop\.tooling\android-sdk\system-images\android-35\google_apis\x86_64\ is not a valid directory.`
  - `FATAL | Cannot find AVD system path. Please define ANDROID_SDK_ROOT`
- Por esse motivo, o teste instrumentado `TechniqueCutInTest` foi **apenas compilado**, e o combate em `5.0-J.4` com `Gatilho Contínuo` e cut-in visual **não foi executado em tela real nesta etapa**.

---

## 11. O que ficou de fora (escopo e pendências)

- **0.8.0 · Etapa 1:** Teo, mecânica S-1 (assento de herói), Contratempo, Provocar de outros heróis (CE-12 / R4), `Forja Relâmpago` e `Trilho de Cristal`.
- **Venda e cobrança real:** preços em reais, compra real de pacotes/mundos e ativação de compra das 18 técnicas.
- **Paridade de sidegrade das 18 técnicas (P29):** medição formal pelo harness da Etapa 9 antes de liberar qualquer técnica na loja.
- **Artes finais restantes e revisão visual (P28):** 10 técnicas e 5 cartas base novas do `5.0-J.4` seguem com arte provisória; `art_despertar_rubro.jpg` precisa de decisão do autor quanto à pose de mãos nuas frente à diretriz de 05/11/2026.
- **Mudança de ruleset padrão ou remoto:** `5.0-J.2` continua padrão offline e `5.0-J.1` continua no remoto até decisão do autor após teste humano.
- **Publicação em `entregas/`:** o `0.7.0-dev.1` permanece apenas como build interno de desenvolvimento em `android/app/build/outputs/apk/debug/`.

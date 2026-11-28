# Etapa 3 da 0.6.0 — Relatório final (coleção v2, Diamante por descoberta, Crônica)

Contrato: `docs/prompts-0.6.0/etapa-3-colecao-v2-cronica.md`, seção "Relatório final (formato obrigatório)".

> **Este relatório não foi escrito ao fim da etapa.** Foi montado depois, por auditoria, em 02/11/2026: os arquivos foram comparados
> com o backup `.work-backups/pre-etapa3-colecao-v2-20261102/` e cada número foi conferido no código. A bateria da seção 5 foi rodada
> na auditoria, não na entrega da etapa.

---

## 1. Arquivos criados e alterados

Comparação de `android/core/src`, `android/app/src` e `android/server/src` com o backup. **O servidor não mudou** (nenhuma diferença em
`android/server/src`).

### Core (`android/core/src`)

Criados:

- `main/.../core/content/AchievementCatalogue.kt` — catálogo autoral de conquistas do Presente (`ach:` e `oneoff:`), `keyFor`/`keyForVictoryId` (tradução pura e total), `budget` (P) e `shopCost` (C).
- `main/.../core/chronicle/Chronicle.kt` — modelos `Pivot`, `PivotWrite`, `Chronicle` (outcomes + writes, sempre ordenados), `ChronicleCatalogue` (três pivôs do Presente) e `ChronicleRules.confirmedPivots`.
- `test/.../core/AchievementCatalogueTest.kt` — 9 testes: orçamento na faixa lendo C do catálogo, chaves únicas, toda rota de `world1` (com e sem Provas) só emite ids com chave, ids locais e remotos dão a mesma chave, cada chave paga uma vez, empréstimo fora de P.
- `test/.../core/ChronicleTest.kt` — 10 testes: idempotência por `{adventureId}:{pivotId}`, reescrita, pivôs declarados pelo conteúdo, só escolhas confirmadas, desistência, snapshot congelado, replay igual, save sem pivô byte a byte igual, save antigo sem o campo.
- `test/.../core/JourneyScript.kt` — roteiro determinístico de jornada de `world1` pelo caminho do app, usado pelos dois testes acima.

Alterados:

- `main/.../core/content/CollectionCatalogue.kt` — `REWARD_JOURNEY_COMPLETE = 20` virou `REWARD_ENDING = 5`; `isForSale(id, config)` e `forSale(config)` para ler a loja de qualquer ruleset.
- `main/.../core/content/Journey.kt` — nova consequência `JourneyConsequence.SetPivot(pivotId, outcomeId)`; as opções dos atos 1, 2 e 4 declaram seus pivôs.
- `main/.../core/collection/PlayerCollection.kt` — `rewardedVictoryIds` saiu; entram `redeemedAchievementKeys` e `legacyRedeemedIds`, `Discovery`, `discoveryOf`, `grantDiscovery` e `applyRewardEvents(events, definition)` pagando por chave.
- `main/.../core/model/JourneyModels.kt` — campo `JourneyState.chronicleSnapshot` com `@EncodeDefault(NEVER)` e KDoc de `JourneyRewardEvent` atualizado.
- `main/.../core/adventure/JourneyDirector.kt` — `create(..., chronicle)` congela `chronicle.snapshot()`; `SetPivot` não gera texto nem muda o estado.
- `main/.../core/adventure/AdventureEngine.kt` — repassa o parâmetro `chronicle` (padrão vazio) ao `JourneyDirector.create`.
- `test/.../core/JourneyCardsAndCollectionTest.kt` — teste renomeado para pagamento uma vez por chave de conquista.
- `test/.../core/JourneyEngineTest.kt` — usa `applyRewardEvents(events, world1)` e soma os valores pelas constantes (final = 5).
- `test/.../core/JourneyTextNumbersContractTest.kt` — `SetPivot` não tem número nem texto.

### App (`android/app/src`)

Criados:

- `test/.../prototype/CollectionV2MigrationTest.kt` — 19 testes: migração dos três fixtures, uma chave por rota, idempotência, saldo igual, carregamento (v2 corrompido, sem `.bak`, mais novo, v1 ilegível, falha de leitura, sem arquivo), pagamento único (duas jornadas, local + remoto, salvar/carregar, replay, parceiro remoto). Grava o exemplo da seção 3.
- `test/.../prototype/DiscoveryAndChronicleViewModelTest.kt` — 12 testes de ViewModel: rota repetida "já descoberto", rota nova paga o valor do catálogo, textos sem jargão, aviso honesto ao recuperar da v1, Crônica só após a escolha confirmada e salva, snapshot, reescrita, jornada remota não lê nem escreve, nova tentativa de pagamento remoto.
- `test/resources/collection-v1/perfil-novo.json`, `perfil-compras-geada.json`, `perfil-jornadas-repetidas.json` — fixtures v1 gerados pelo código anterior à etapa (gerador guardado em `.work-backups/pre-etapa3-colecao-v2-20261102/fixture-generator/CollectionV1FixtureGenerator.kt`).
- `test/resources/collection-v1/README.md` — origem, SHA-256 e conteúdo de cada fixture.

Alterados:

- `main/.../prototype/persistence/CollectionMigrations.kt` — `DEFAULT` ganha `1 -> 2` (`CollectionV1ToV2`), com a linha `migration:v1-v2` (ADJUST, 0).
- `main/.../prototype/persistence/CollectionRepository.kt` — `CURRENT_SCHEMA_VERSION = 2`, arquivo `ressonancia_collection_v2.json`, Crônica no mesmo arquivo, v1 e seu `.bak` só lidos, `RestoredFromBackup.fromLegacyV1`, `readFailureInjector` para testes.
- `main/.../prototype/economy/ProfileEconomy.kt` — `VictoryRewardEvent` saiu; paga por chave com linha `LedgerEntry(chave, GAME, valor, "{kind}·{victoryId}")`; `recordChronicle`, `rewriteChronicle`; `DiscoveryView`; relatório com `redeemedAchievementKeys` e `legacyRedeemedIds`.
- `main/.../prototype/ui/RessonanciaViewModel.kt` — `chronicle` no estado; Crônica gravada só depois de salvar o passo da jornada local; avisos `RESTORED_FROM_V1`; pagamento remoto com `definitionId`; aviso "+N ◆ por descoberta nova".
- `main/.../prototype/ui/JourneyScreens.kt` — "+N ◆ (descoberta nova)", "recebidos", "Já descoberto, sem Diamantes" e resumo por caminho.
- `main/.../prototype/ui/JourneyCombatExtras.kt` — textos da vitória e do bônus do ato pela mesma função que paga (`discoveryOf`).
- `main/.../prototype/ui/CombatScreen.kt` — passa o livro-razão ao `JourneyVictoryReward`.
- `main/.../prototype/ui/RemoteJourneyScreens.kt` — paga com `definitionId` e tenta de novo quando o perfil muda (`remoteRewardRetryKey`).
- `main/.../prototype/ui/CollectionScreen.kt` — seção Crônica e "Reescrever a Crônica" com confirmação.
- `main/.../prototype/MainActivity.kt` — liga `chronicle` e `onRewriteChronicle` à tela de coleção.
- `test/.../prototype/CollectionEconomyViewModelTest.kt` — idempotência por descoberta em vez de por id de vitória.
- `test/.../prototype/CollectionRepositoryTest.kt` — perfis montados com chaves `ach:` e linhas novas do livro-razão.
- `test/.../prototype/JourneyViewModelTest.kt` — relatório confere `redeemedAchievementKeys` e `legacyRedeemedIds`.
- `test/.../prototype/RemoteJourneyTest.kt` — pagamento remoto com `definitionId`; definição desconhecida não paga.
- `androidTest/.../prototype/ui/JourneySceneTest.kt` — aviso passa a "+5 ◆ por descoberta nova" (compilado, não rodado em aparelho).

### Server (`android/server/src`)

- Nenhum arquivo alterado. Protocolo e servidor continuam J.1 / 0.3.0.

---

## 2. Tradução `victoryId → ach:` e orçamento

O motor continua emitindo os mesmos `JourneyRewardEvent`. O `victoryId` local é `journey:{adventureId}:{seed}:act{n}:{chave}` (ou
`...:complete`). O remoto chega sem a seed. `AchievementCatalogue.keyForVictoryId` lê o id **pelo fim** (`act{n}` + chave, ou
`complete`) e confere se o ato e a chave existem na definição. Por isso local e remoto dão a mesma chave. Um id sem chave (aventura
clássica, chave ou ato desconhecido, definição fora do catálogo) devolve `null` e não paga.

Formato da chave: `ach:presente:{siteId}:{variantId}:{kind}`.

| Ato | Chave do motor | Opção (`optionId`) | `siteId` | `variantId` | `kind` | Valor |
|---|---|---|---|---|---|---|
| 1 | `vila` | `opt_j1_vila` (Proteger a vila) | `vila` | `vila` | FIGHT | 5 (`REWARD_COMMON`) |
| 1 | `rastros` | `opt_j1_rastros` (Seguir os rastros) | `vila` | `rastros` | FIGHT | 5 (`REWARD_COMMON`) |
| 2 | `caravana` | `opt_j2_caravana` (Escoltar a caravana) | `ponte_brasas` | `caravana` | FIGHT | 5 (`REWARD_COMMON`) |
| 2 | `bonus_caravana` | `opt_j2_caravana` (Escoltar a caravana) | `ponte_brasas` | `caravana` | BONUS | 10 (`REWARD_CARAVAN`) |
| 4 | `sentinela` | `opt_j4_sentinela` (Enfrentar) e `opt_j4_selos` com Prova falhada | `ruinas_sentinela` | `sentinela` | FIGHT | 10 (`REWARD_ELITE`) |
| 4 | `ravinas` | `opt_j4_ravinas` (Contornar pelas ravinas) | `ruinas_sentinela` | `ravinas` | FIGHT | 5 (`REWARD_COMMON`) |
| 5 | `kael` | `opt_j5_kael` (Enfrentar Kael) | `sino` | `kael` | FIGHT | 25 (`REWARD_BOSS`) |
| fim | `complete` | — (fim da jornada) | `sino` | `final_kael` | ENDING | 5 (`REWARD_ENDING`) |
| — | — | conquista de feito, paga pelo app | — | — | `oneoff:first_kael_victory` | 10 (`ACHIEVEMENT_BONUS`) |
| — | — | conquista de feito, paga pelo app | — | — | `oneoff:first_unison` | 10 (`ACHIEVEMENT_BONUS`) |

Sem chave: ato 2 `opt_j2_pantano` (sem luta; o empréstimo não conta em P) e ato 3 (acampamento, sem luta). Os valores vêm das
constantes de `CollectionCatalogue` e são referenciados por `AchievementCatalogue.presente`.

### Conta

- **P** = 5 + 5 + 5 + 10 + 10 + 5 + 25 + 5 (rotas e final) + 10 + 10 (dois `oneoff:`) = **90**. Soma todas as variantes (vila e rastros, sentinela e ravinas), em ordem de lista (`AchievementCatalogue.budget`).
- **C** = cartas à venda em `rulesetJ2` (`CollectionCatalogue.forSale`), a primeira a `FIRST_PURCHASE_PRICE` = 20 e as demais a `CARD_PRICE` = 40:
  Corte Solar, Lâmina Ascendente, Brado Rubro, Bigorna Firme (Rhen), Lança de Cristal, Nevasca Fina, Geada Protetora (Ilsa).
  C = 20 + 6 × 40 = **260**.
  Fora de C: Runa da Fissura e Ponte de Geada, que estão em `RulesetConfig.unsoldAbilities` do J.2 (falharam na paridade da Etapa 2;
  continuam jogáveis para quem já as tem).
- **r** = 90 / 260 = **0,346**, dentro da faixa 0,25–0,35 (alvo 0,30). O teste `budgetOfThePresenteFitsTheBandReadingTheShopFromTheCatalogue` lê C do ruleset, nunca de número fixo.

### Ajuste aplicado (o único valor alterado)

| Constante | Antes | Depois |
|---|---|---|
| Final da jornada (`REWARD_JOURNEY_COMPLETE` → `REWARD_ENDING`) | 20 (por jornada concluída) | 5 (uma vez por perfil, chave ENDING) |
| P | 105 | 90 |
| r (C = 260) | 0,404 (fora da faixa) | 0,346 |

Nenhum número de combate, preço ou lista de cartas à venda mudou. Se as duas cartas voltarem à loja (C = 340), r = 90 / 340 = 0,265,
ainda na faixa.

---

## 3. Formato do arquivo v2 (exemplo real)

Arquivo: `ressonancia_collection_v2.json`, schema 2. O exemplo abaixo é
`android/app/build/collection-v2-examples/exemplo-v2-jornadas-repetidas.json`, gravado por `CollectionV2MigrationTest` ao migrar o
fixture `perfil-jornadas-repetidas.json` (três jornadas locais, seeds 101 e 202 pela mesma rota e 303 por outra, mais uma remota;
22 `rewardedVictoryIds`, 200 Diamantes). O arquivo fica em `build/` e é regravado a cada rodada dos testes; o conteúdo é
determinístico (sem data/hora).

Resumo do exemplo (o livro-razão tem 27 linhas v1 mantidas como estavam, mais a linha da migração; mostradas só algumas):

```json
{
    "schemaVersion": 2,
    "collection": {
        "unlocked": {
            "RHEN": ["IMPACTO_ALVORECER", "POSTURA_LEAO", "INVESTIDA_RUBRA", "CORTE_SOLAR", "BRADO_RUBRO"],
            "ILSA": ["PRISAO_CRISTAL", "ELO_INSPIRACAO", "VEU_ESPELHADO", "NEVASCA_FINA"]
        },
        "diamonds": 200,
        "lastDeck": {
            "RHEN": ["POSTURA_LEAO", "INVESTIDA_RUBRA", "CORTE_SOLAR"],
            "ILSA": ["PRISAO_CRISTAL", "ELO_INSPIRACAO", "NEVASCA_FINA"]
        },
        "redeemedAchievementKeys": [
            "ach:presente:ponte_brasas:caravana:BONUS",
            "ach:presente:ponte_brasas:caravana:FIGHT",
            "ach:presente:ruinas_sentinela:ravinas:FIGHT",
            "ach:presente:ruinas_sentinela:sentinela:FIGHT",
            "ach:presente:sino:final_kael:ENDING",
            "ach:presente:sino:kael:FIGHT",
            "ach:presente:vila:rastros:FIGHT",
            "ach:presente:vila:vila:FIGHT"
        ],
        "legacyRedeemedIds": [],
        "purchaseIds": ["buy_fx3_corte_solar", "buy_fx3_nevasca_fina", "buy_fx3_brado_rubro"],
        "lastBridge": "PONTE_FLAMEJANTE"
    },
    "ledger": [
        { "entryId": "reward:journey:adv_fx3_a:101:act1:vila", "origin": "GAME", "amount": 5, "reason": "COMMON" },
        { "entryId": "shop:buy_fx3_corte_solar", "origin": "SHOP", "amount": -20, "reason": "carta:corte_solar" },
        { "entryId": "reward:journey:adv_fx3_a:101:complete", "origin": "GAME", "amount": 20, "reason": "JOURNEY_COMPLETE" },
        { "entryId": "oneoff:first_kael_victory", "origin": "ACHIEVEMENT", "amount": 10, "reason": "first_kael_victory" },
        { "entryId": "reward:journey:remote_7f3c2a10-5b6d-4e21-9a3f-0c4d5e6f7a03:act1:vila", "origin": "GAME", "amount": 5, "reason": "COMMON" },
        "... (demais linhas v1, mesma ordem e mesmos valores) ...",
        { "entryId": "migration:v1-v2", "origin": "ADJUST", "amount": 0, "reason": "(ver abaixo)" }
    ],
    "chronicle": {
        "outcomes": {},
        "writes": []
    }
}
```

O que o exemplo mostra:

- 22 ids de vitória v1 viraram 8 chaves (as jornadas repetidas e a remota caem nas mesmas chaves). Nenhum id foi para `legacyRedeemedIds`.
- O saldo (200), as cartas, o deck, a Ponte e as compras ficaram iguais. Nenhum estorno: as linhas `reward:` v1 ficaram com o valor pago na época (inclusive os 20 do final).
- `rewardedVictoryIds` saiu do documento. A Crônica entra vazia.
- O arquivo v1 não é apagado nem regravado (os testes conferem o hash).

Linha `migration:v1-v2` desse exemplo, exatamente como gravada:

```json
{
    "entryId": "migration:v1-v2",
    "origin": "ADJUST",
    "amount": 0,
    "reason": "v1->v2; marcadas: ach:presente:ponte_brasas:caravana:BONUS,ach:presente:ponte_brasas:caravana:FIGHT,ach:presente:ruinas_sentinela:ravinas:FIGHT,ach:presente:ruinas_sentinela:sentinela:FIGHT,ach:presente:sino:final_kael:ENDING,ach:presente:sino:kael:FIGHT,ach:presente:vila:rastros:FIGHT,ach:presente:vila:vila:FIGHT; legado: nenhum"
}
```

Linhas novas depois da migração: `LedgerEntry(entryId = "ach:...", origin = GAME, amount = valor, reason = "{kind}·{victoryId}")`.
`oneoff:` e `shop:` não mudaram.

---

## 4. Pivôs da Crônica

Declarados no conteúdo por `JourneyConsequence.SetPivot` em `core/.../content/Journey.kt`. O motor ignora `SetPivot`; quem lê é
`ChronicleRules.confirmedPivots`. Ids em `ChronicleCatalogue` (`core/.../chronicle/Chronicle.kt`).

| Pivô | Resultado | De onde vem no conteúdo (`world1`) |
|---|---|---|
| `vila.destino` (ato 1) | `PROTEGIDA` | `opt_j1_vila` (Proteger a vila) |
| | `RASTROS` | `opt_j1_rastros` (Seguir os rastros) |
| `ponte_brasas.caravana` (ato 2) | `SALVA` | `opt_j2_caravana` (Escoltar a caravana) |
| | `PERDIDA` | `opt_j2_pantano` sem Provas, e com Provas nos ramos `onSuccess` e `onFailure` (o ramo com relíquia é `onSuccess + onRelic`, então também `PERDIDA`) |
| `ruinas_sentinela.sentinela` (ato 4) | `VENCIDA` | `opt_j4_sentinela` (Enfrentar) e `opt_j4_selos` com Prova falhada (`onFailure`) |
| | `CONTORNADA` | `opt_j4_ravinas` (Contornar pelas ravinas) |
| | `SELADA` | `opt_j4_selos` com Prova bem-sucedida (`onSuccess`) |

Regras como estão no código:

- Gravado quando a escolha é confirmada **e** o passo da jornada local foi salvo (`RessonanciaViewModel.recordJourneyChronicle`), nunca na prévia nem durante uma Prova em curso. Idempotente por `{adventureId}:{pivotId}` (`Chronicle.writes`). Outra jornada que escolhe diferente reescreve o resultado.
- A jornada congela a Crônica ao ser criada (`JourneyState.chronicleSnapshot`, só os `outcomes`) e não lê mais a do perfil. Nenhum eco lê o snapshot nesta etapa.
- "Reescrever a Crônica" (`Chronicle.rewritten`) zera `outcomes` e mantém `writes`. Diamantes, cartas, chaves e livro-razão não mudam.
- Remoto: continua J.1, sem mudança de protocolo ou servidor. A jornada remota não lê nem escreve a Crônica local (teste `a remote journey never reads nor writes the local chronicle`); a sala é criada com snapshot vazio. A Crônica do anfitrião transmitida fica para o protocolo 4 (0.7).

---

## 5. Bateria gradle e aparelho

Rodada em **02/11/2026**, na auditoria: bateria completa do README (`:core:test :server:test :app:testDebugUnitTest
:app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug`, `--offline --no-daemon`).

| Item | Resultado |
|---|---|
| Build | BUILD SUCCESSFUL em 6m32s, 71 tarefas |
| `:core:test` | 384 testes, 0 falhas, 3 ignorados (`CoopPlaytestHarnessTest.fullRunFromEnvironment`, `EnemyPressureProbeTest.measureEnemyPressure`, `SidegradeParityHarness.sidegradeParityOfThePresentCards`; os três são opt-in por variável de ambiente) |
| `:server:test` | 50 testes, 0 falhas |
| `:app:testDebugUnitTest` | 259 testes, 0 falhas |
| Testes novos | `AchievementCatalogueTest` 9, `ChronicleTest` 10, `CollectionV2MigrationTest` 19, `DiscoveryAndChronicleViewModelTest` 12 |
| `:app:compileDebugAndroidTestKotlin` | compilou (testes instrumentados não foram rodados) |
| `:app:lintDebug` | 0 erros, 8 avisos |
| Goldens `core/src/test/resources/digests/` | idênticos ao backup por SHA-256 |
| `:app:assembleDebug` | APK debug compilado: `android/app/build/outputs/apk/debug/app-debug.apk`, versionName 0.5.1, versionCode 38 |

Conferência com o estado de entrada esperado pelo contrato (core 365, server 50, app 228): core +19 = 9 + 10 testes novos; app +31 =
19 + 12 testes novos. Não há registro da saída do Passo 0 nem das rodadas intermediárias da etapa.

**Não houve teste em aparelho.** Nada foi instalado nem jogado em emulador ou celular nesta etapa.

---

## 6. Decisões B além do contrato

Cada uma está no código citado.

1. **`variantId` é o `combatKey`, não a opção.** "Enfrentar a Sentinela" e "selos falhados" dão a mesma chave `ach:presente:ruinas_sentinela:sentinela:FIGHT`: é a mesma luta e o mesmo prêmio (`AchievementCatalogue.presente`, KDoc). Quem venceu a Sentinela por um caminho não ganha de novo pelo outro.
2. **Crônica no mesmo arquivo da coleção**, não em arquivo irmão. Justificativa no KDoc de `CollectionProfile`: uma escrita atômica leva coleção, livro-razão e Crônica juntos; uma queda nunca deixa pivôs gravados sem os Diamantes (ou o contrário); `.bak`, `.corrupt` e somente leitura cobrem a Crônica sem segundo caminho de recuperação.
3. **Os dois `oneoff:` entram em P** (10 + 10). Continuam com `entryId` `oneoff:{id}` e pagos pelo app.
4. **Final: `siteId = sino`, `variantId = final_kael`**, seguindo o exemplo do contrato; Kael é `sino:kael:FIGHT`.
5. **A tradução lê o id pelo fim** (`act{n}:{chave}` ou `complete`), porque o `adventureId` pode conter qualquer coisa e o remoto não tem seed. Uma definição de jornada fora de `eraOfDefinition` não tem chaves e não paga; no remoto, `definitionId` desconhecido também não paga.
6. **C usa `min(FIRST_PURCHASE_PRICE, CARD_PRICE)` para a primeira carta** e `CARD_PRICE` para as demais, na ordem do catálogo (`AchievementCatalogue.shopCost`).
7. **A migração junta duas fontes:** `rewardedVictoryIds` e os `entryId` `reward:{victoryId}` do livro-razão. A razão da linha de auditoria tem formato fixo `v1->v2; marcadas: ...; legado: ...`, em ordem crescente, com `nenhuma`/`nenhum` quando vazio.
8. **Linha nova do livro-razão guarda quem descobriu:** `reason = "{kind}·{victoryId}"` (`DiscoveryView.reasonFor`). A UI usa isso para dizer "recebidos" (esta vitória pagou) ou "Já descoberto" (outra jornada pagou). Uma jornada em curso na atualização é reconhecida pela linha v1 `reward:{victoryId}`.
9. **O v1 e o seu `.bak` são só lidos**, nunca gravados, renomeados ou copiados para `.corrupt`. O `.bak` do v1 serve de última cópia boa. Se o v1 existe mas falha na leitura (I/O), a sessão fica somente leitura e nada é gravado, para um v2 novo não esconder o v1 no próximo início (`CollectionRepository.inspectLegacy`, `readFailureInjector` só para teste).
10. **Pivô gravado na confirmação, não na vitória.** `VENCIDA` é gravado ao confirmar "Enfrentar", antes da luta. Por isso o rótulo diz "A dupla enfrentou a Sentinela" e não "Vencida" (`Pivot`, KDoc). O id `VENCIDA` fica como o contrato pediu.
11. **Crônica gravada só depois que o passo da jornada foi salvo**; se o save da aventura falha, nada vai para a Crônica, e a próxima gravação refaz (deriva do estado salvo).
12. **Prova em curso não confirma pivô.** O ramo com relíquia do pântano é `onSuccess + onRelic`, então também grava `PERDIDA`.
13. **Reescrever mantém `writes`.** Uma jornada que já gravou um pivô não grava de novo ao ser retomada depois da reescrita. O snapshot da jornada guarda só `outcomes`.
14. **Pagamento remoto tenta de novo quando o perfil muda** (`remoteRewardRetryKey`): uma escrita que falhou não se perde enquanto a sala continua, e uma falha não entra em laço.

---

## 7. Não feito ou não verificado

- **Teste em aparelho:** não houve. O APK não foi instalado por cima de um 0.6.0 com coleção v1; saldo, cartas, rota repetida, rota nova e final não foram conferidos na tela.
- **Relatório:** não foi escrito ao fim da etapa. Este documento foi feito depois, por auditoria, em 02/11/2026. A bateria registrada na seção 5 é a da auditoria.
- **Pendências achadas pela auditoria, que a Etapa 4 corrige:**
  - **P2** — a prévia da opção promete Diamantes numa rota já descoberta.
  - **P3** — os ids das conquistas avulsas estão duplicados: `AchievementCatalogue.ONEOFF_FIRST_KAEL_VICTORY`/`ONEOFF_FIRST_UNISON` no core e `ACHIEVEMENT_FIRST_KAEL_VICTORY`/`ACHIEVEMENT_FIRST_UNISON` em `ProfileEconomy.kt`, com os mesmos textos.
  - **P4** — a mensagem `RESTORED_FROM_V1` ("A coleção estava ilegível e foi recuperada da cópia anterior à atualização; Diamantes ganhos depois dela podem ter se perdido") aparece também quando nunca existiu v2 (v1 ilegível e `.bak` do v1 migrado, em `loadWithoutCurrentFile`).
- **Riscos baixos:**
  - r = 0,346 está encostado no teto de 0,35: qualquer chave nova ou carta a menos na loja tira a conta da faixa.
  - Um APK antigo (0.5.x ou 0.6.0 sem esta etapa) instalado por cima volta a ler e gravar o `ressonancia_collection_v1.json`; o progresso feito nele não chega ao v2 já existente.
  - `Chronicle.writes` cresce sem limite: uma entrada por jornada e pivô, e a reescrita não a limpa.
  - O relatório exportado mostra `redeemedAchievementKeys`, `legacyRedeemedIds` e chaves `ach:` (jargão), embora a tela não mostre.

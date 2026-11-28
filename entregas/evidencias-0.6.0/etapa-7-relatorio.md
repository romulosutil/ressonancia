# Etapa 7 da 0.6.0: relatório final

03/11/2026. Contrato: [etapa-7-narrador-offline.md](../../docs/prompts-0.6.0/etapa-7-narrador-offline.md).

Até a dev.6, o `JourneyDirector` decidia sozinho cada cena da jornada. Agora cada decisão passa por três etapas:
1. É uma **proposta** de um provedor de Narrador (`NarratorProvider`), feita só de IDs.
2. Passa por um **validador** que só aceita IDs do catálogo dentro de um **orçamento de ameaça**.
3. É **gravada** num `NarratorDecisionRecord` no estado da jornada antes de qualquer efeito.

A luta, a Prova, a oferta de bênçãos e a variante da Rede passam a ler desse registro. O único provedor desta versão é o `OfflineNarrator`. Ele decide **exatamente o que o jogo decidia antes**: nenhuma regra, número, recompensa, chave de conquista ou semente mudou, e o jogador vê o mesmo de antes. Sem IA, sem chave, sem rede. A única mudança visível fica no relatório local exportado, que ganhou a seção "Decisões do mestre (cenas preparadas)".

APK `0.6.0-dev.7` (versionCode 42), compilado e testado na JVM. **Não foi instalado em aparelho nem jogado.**

## 1. Como a etapa foi feita

| Passo | Quem | Resultado |
|---|---|---|
| Mapa dos pontos de encaixe | trabalhador de busca | Não havia Narrador, orçamento de ameaça nem `decisionId`. Já existia um `SceneValidator` que só filtrava `effectId`. A semente da luta vinha de `combatSeedFor(seed, ato)`. O `JourneyState` não vai inteiro pelo fio |
| Contrato | orquestrador | `docs/prompts-0.6.0/etapa-7-narrador-offline.md` |
| Revisão de game design antes de implementar | trabalhador de game design | 3 achados altos, 5 médios e 6 baixos, corrigidos no contrato (§2). Duas perguntas novas ao autor (§9) |
| Passo 1, core | trabalhador de código | Pacote `narrator/`, `ThreatCatalogue`, validador, registro e golden novo |
| Passo 2, app | trabalhador de código | Ordem de gravação conferida, relatório local e versão |
| Passo 3, auditoria independente | trabalhador só de leitura | Sem achado alto. 8 baixos de código e 1 médio de processo, que eram as entregas de documento ainda pendentes (§7) |
| Correção da auditoria | trabalhador de código | 7 achados de código corrigidos; o 8º (texto da prévia) ficou registrado (§7) |

Backup de `android/*/src` e SHA-256 dos goldens: `.work-backups/pre-etapa7-narrador-20261103/`.

## 2. Revisão de game design (antes do código)

| Achado | Gravidade | O que mudou no contrato |
|---|---|---|
| O layout da Prova era conferido contra `PuzzleCatalogue.layoutIds(kind)`, que só tem os layouts do Presente. O validador recusaria o próprio Offline em Voltéria | Alta | Passou a ser `prova.layoutPool`, a lista da própria Prova (B7.4, B7.6) |
| O encontro vinha de `combatOf`, que dá `null` numa Prova ainda sem desfecho: o encontro dos selos e das antenas sumiria | Alta | O encontro de uma opção é o mesmo conjunto que `engineKeysOf` percorre: consequências mais os ramos da Prova (B7.4) |
| Os testes registram jornadas sintéticas fora do catálogo, com lutas e sem orçamento | Alta | Um ato sem entrada no catálogo só aceita a proposta offline. Uma recusa do próprio offline é gravada com `offline_rejected:{código}` em vez de quebrar a jornada (B7.5, B7.7) |
| Variante da Rede com duas origens (luta e prévia) | Média | Uma origem só, o registro. A prévia ganha uma linha só quando a variante difere da padrão |
| As opções vinham do ato, e não das visíveis | Média | O Offline e o validador usam `visibleOptions` (com ecos e filtradas por `provasEnabled`) |
| A chave do golden novo colidia, porque há vários cenários por semente | Média | A chave passou a ser `{semente} {rótulo}` |
| O teste "nunca cria chave" era uma lista de nomes proibidos | Média | Virou manifesto da lista exata de campos |
| Um provedor pago poderia facilitar a jornada pelo layout ou pela oferta de bênçãos | Média | Fica como pergunta ao autor (PN-4) |
| Baixos: variante da Rede em ato sem luta; tamanho da oferta; save antigo nas 8 fases; ida e volta dev.7 → dev.6; semente por ato e não por texto do `decisionId`; o nome "cenas preparadas" no relatório | Baixa | Fechados no contrato |

**Medição da revisão** (simulação JVM descartável, Voltéria com Provas, 400 sementes por braço; não é partida com pessoas):
- **Variantes da Rede:** são neutras. Na Aurora, a derrota com `nov+nov` foi de 11,0% na padrão, 11,8% na instável e 11,3% no apagão. No resto, as diferenças ficaram abaixo de 0,1 turno e de 1,2 pp.
- **Pontos de ameaça:** a medição vai contra eles. "Sinal" (5 pontos) tira menos Vida que "mercado" (4 pontos): 3,9% contra 10,0% com `bot+bot`.

## 3. Arquivos

Prefixos: `core/` = `android/core/src/main/kotlin/br/com/ressonancia/core/`; `app/` = `android/app/src/main/kotlin/br/com/ressonancia/prototype/`.

**Novos (core):**
- `core/narrator/NarratorModels.kt`: contexto, proposta, registro, tipos, códigos de motivo, o catálogo de fatos (vazio) e a interface do provedor.
- `core/narrator/OfflineNarrator.kt`
- `core/narrator/NarratorTurn.kt`: provedor → validador → registro → fallback.
- `core/narrator/NarratorSeeds.kt`
- `core/content/ThreatCatalogue.kt`
- `core/adventure/SceneValidator.kt`: saiu do `AdventureEngine.kt`, com o `validate(SceneProposal)` de antes intacto e o `validate(NarratorProposal, NarratorContext)` novo.

**Alterados (core):**
- `core/adventure/JourneyDirector.kt`:
  - `decisionFor`;
  - as decisões são gravadas em `create`, `advanceToNextAct` e `finishAct`;
  - a luta, a Prova (prévia e commit), `modifiersForCurrentAct`, `levelConfig` e a linha da variante na prévia leem do registro.
- `core/model/JourneyModels.kt`: `narratorDecisions`, com NEVER.
- `core/content/Journey.kt`: `modifiersFor` ganhou o parâmetro `overloadVariantId`, que por padrão é a variante da era.
- `core/content/EraCatalogue.kt`: nomes e textos das variantes da Rede.
- `core/adventure/AdventureEngine.kt`
- `core/replay/PlaytestReport.kt`: `narratorDecisions`, com NEVER.
- `core/replay/TelemetryRecorder.kt`: a seção em Markdown.

**Alterados (app):**
- `app/ui/RessonanciaViewModel.kt`: `syncReportWithAdventure` copia os registros, e `startNewJourney` monta o relatório por essa função.
- `android/app/build.gradle.kts`: versionCode 42 e `0.6.0-dev.7`.

**Testes novos:**
- Em `android/core/src/test/kotlin/br/com/ressonancia/core/narrator/`:
  - `ThreatCatalogueTest`, `OfflineNarratorParityTest`, `SceneValidatorNarratorTest`, `NarratorProviderObedienceTest`;
  - `NarratorOnceTest`, `NarratorNeverCreatesKeyTest`, `NarratorWireAndSavesTest`, `NarratorDecisionsGoldenTest`;
  - o apoio `NarratorTestSupport.kt`, com o provedor roteirizado, que existe só nos testes.
- No app: `NarratorDecisionsViewModelTest`.
- Golden novo: `android/core/src/test/resources/digests/narrator-decisions-5.0-seeds-1-50.txt`.

**Testes existentes editados** (só a projeção da B7.9, com comentário e motivo):
- harness: `JourneyPlaytestHarness.digestProjection`;
- core: `ChronicleTest.savesWithoutPivots…`, `JourneyBridgeTest.aJ1SaveWithTheBasePonte…` e `EraCatalogueTest.presentSavesJ1AndJ2…`. Os três fixam o SHA de um save no meio da jornada;
- app: `RemoteJourneyTest`. Ele comparava o estado do servidor com o que o cliente remonta da vista. Pela B7.13, o registro não vai pelo fio.

Cada um confere primeiro que o registro existe e só depois o zera. A auditoria julgou as quatro edições equivalentes à B7.9.

Servidor, protocolo remoto e manifesto: **sem diferença** em relação ao backup.

## 4. Orçamento de ameaça (B7.5)

O ponto de cada inimigo segue cartas-mundos §5.1, com Voltéria espelhando o Presente: Eco-Lobo e Drone 2; Sentinela da Lasca e Segurança 3; Sentinela Ancestral e Executor 8; Kael e Aurora 20. A Rede custa 0 na padrão, 1 na instável e 0 no apagão. O teto é o alvo mais ⌈10%⌉, e não há piso.

| Ato | Alvo | Teto | Presente (custo) | Voltéria (custo) |
|---|---|---|---|---|
| 1 | 5 | 6 | vila 4, rastros 5 | mercado 4, sinal 5, manutenção 0 |
| 2 | 6 | 7 | caravana 6, pântano 0 | bonde 6, circuito 0, feira 0 |
| 3 | 0 | 0 | sem luta | sem luta |
| 4 | 10 | 11 | sentinela 10, ravinas 4, selos 10 | executor 10, antenas 10 |
| 5 | 20 | 22 | Kael 20 | Aurora 20 |

Todo encontro autoral cabe no orçamento do seu ato com o modificador offline: opções, ecos e lutas de Prova falhada (`ThreatCatalogueTest`). Os números ficam só em `ThreatCatalogue` e são fixados por teste, como manifesto. São B/T e não mudam nenhuma luta de hoje (PN-2).

## 5. O registro, o validador e as decisões B

**Registro real** do golden de Voltéria com Provas, semente 1, cenário `bot+bot/solo/default/base/cronica-vazia`, ato 2:

```json
{"decisionId":"jr_1:act2:scene","kind":"SCENE","actIndex":1,"contentVersion":"5.0-J.2/volteria","eraId":"futuro_volteria","sceneId":"volteria_avenida_neon","optionIds":["opt_v2_bonde","opt_v2_circuito"],"encounters":{"opt_v2_bonde":"enc_bonde"},"threatCost":6,"modifierId":"rede_padrao","provaLayouts":{"opt_v2_circuito":"circuito_a"},"perkOffer":[],"lineIds":[],"facts":[],"provider":"OFFLINE","fallbackReason":null,"promptHash":null}
```

A oferta de bênçãos do mesmo ato (`jr_1:act2:perks`) é `["GUARDA_INICIAL","DANO_DUPLA","CENTELHA_INICIAL"]`.

**Casos do validador.** Ele recusa **a proposta inteira**, nunca em parte. Há um teste para cada código:
- `achievement_key_forbidden`: qualquer string `ach:` ou `oneoff:`;
- `scene_mismatch`;
- `options_mismatch`: conjunto diferente, **ou ordem diferente** (correção da auditoria);
- `encounter_not_authorized`;
- `modifier_not_authorized`, que inclui uma Rede não padrão no ato sem luta;
- `over_budget`: testado com um encontro trocado, porque nada no catálogo de hoje estoura o teto;
- `layout_not_authorized`;
- `perk_offer_invalid`;
- `line_not_authorized`;
- `fact_not_authorized`.

Uma exceção do provedor vira `provider_error`, inclusive um `Error`, como `TODO()` (correção da auditoria). Nos dois casos, o registro guarda o conteúdo do offline e o motivo em `fallbackReason`.

**Decisões B aplicadas** (o autor pode trocar):

| Id | Aplicação |
|---|---|
| B7.1 | Pacote `core/narrator/`. `PreparedAdventureDirector` e `AdventureDirector` ficam como estavam. `NarratorProviderId.AI` existe e nenhum caminho de `main` o cria. O teste disso foi reforçado na correção |
| B7.2 | Uma decisão `SCENE` ao entrar no ato e uma `PERK_OFFER` em `finishAct`. O `decisionId` é `{adventureId}:act{n}:scene` ou `:perks`, feito pelo motor. O empréstimo pós-luta continua regra do catálogo |
| B7.3 | A proposta tem só IDs, e o tipo não tem campo de dano, recompensa, Diamante, chave, desbloqueio, semente, Vida, nível nem preço. O manifesto dos campos é fixado por teste. Falas geradas são F |
| B7.4 | O Offline reproduz o jogo de antes. Nas 2500 combinações de família × Crônica × semente × ato, cada registro é igual ao que o `JourneyDirector` decidia. O provedor não recebe a semente da jornada; o Offline a recebe por parâmetro próprio, como fallback do motor |
| B7.5 | §4 |
| B7.6–B7.7 | Validador e fallback, como acima. Na correção, o orçamento passou a ser conferido em todas as lutas autorais de uma opção, e não só na primeira |
| B7.8 | Registro em `JourneyState.narratorDecisions` (NEVER). Leem dele: a luta (variante e semente), a Prova na prévia e no commit, e a oferta de bênçãos. `decisionFor` recalcula a decisão quando o save é antigo |
| B7.9 | §6 |
| B7.10 | A semente da luta é `journeySeed xor (COMBAT_SALT + (ato + 1) × 0x9E3779B1)`, a fórmula de antes, agora alimentada pelo ato gravado no registro. A primeira tentativa, a nova tentativa e a luta de Prova falhada batem com a fórmula antiga, copiada no teste. **Divergência registrada:** arquitetura §4 diz "jornada + `decisionId`". Um hash do texto do `decisionId` mudaria a semente de toda luta e todos os goldens |
| B7.11 | Save da dev.6 nas 8 fases: carrega e termina igual a uma jornada sem interrupção. O primeiro registro é o da próxima decisão. Um arquivo da dev.7 lido sem o campo continua jogável. A ida e volta dev.7 → dev.6 → dev.7 perde os registros dos atos passados (aceito). Não houve bump de `schemaVersion` |
| B7.12 | Relatório: `PlaytestReport.narratorDecisions` e a seção em Markdown. O provedor offline aparece como "cenas preparadas", nunca como "Narrador" ou "IA". O selo "Jornada com cenas preparadas" não mudou |
| B7.13 | O servidor roda o mesmo motor e grava registros no próprio estado, mas nada vai pelo fio: o JSON da `RemoteRoomView` é igual com e sem registros. O cliente remoto, sem registros, recalcula a decisão offline. Hoje isso é inócuo (sem Provas e sem variante no Presente) |
| B7.14 | versionCode 42, `0.6.0-dev.7` |

**Ordem de gravação no app.** `persistAndCommitUiState` chama `saveAtomic` antes de publicar a tela. Já era assim e nada mudou. Se a escrita falha, a tela fica como estava. Os testes confirmam isso na jornada nova, na oferta de bênçãos e na entrada de ato.

**Exemplo da seção do relatório** (Presente, semente 20261019):

```
## Decisões do mestre (cenas preparadas)
- **Ato 1 · cena** (cenas preparadas) · cena `taverna_do_elo` · opções: `opt_j1_vila` (encontro `enc_vila`, custo 4), `opt_j1_rastros` (encontro `enc_rastros`, custo 5) · custo máximo 5 · Rede: sem variante · layouts: nenhum
- **Ato 1 · oferta de bênçãos** (cenas preparadas) · cena `taverna_do_elo` · bênçãos ofertadas: `dupla_gelo_e_brasa`, `vida_maxima`, `dano_dupla`
- **Ato 2 · cena** (cenas preparadas) · cena `estrada_das_brasas` · opções: `opt_j2_caravana` (encontro `enc_caravana`, custo 6), `opt_j2_pantano` (sem luta) · custo máximo 6 · Rede: sem variante · layouts: `opt_j2_pantano` → `pantano_a`
```

## 6. Goldens (B7.9)

Como o registro é gravado em toda jornada, o JSON do `AdventureState` muda. Por isso os 5 digests de jornada mudariam só por causa dele. **Decisão:** os arquivos ficam como estão, e o digest de jornada passa a ser calculado sobre `JourneyPlaytestHarness.digestProjection`. Essa projeção zera **só** `journey.narratorDecisions`, como a auditoria conferiu. Assim os arquivos continuam provando, byte a byte, que Vida, cartas, lutas, recompensas, ecos e chaves não mudaram.

As decisões ganharam um golden próprio: `narrator-decisions-5.0-seeds-1-50.txt`. São 1405 linhas: 5 cabeçalhos e 1400 linhas `{semente} {rótulo} {sha dos registros}`. Ele foi gravado uma vez com `NARRATOR_DIGEST_WRITE=1` e depois só conferido.

**Prova de consumo**, no mesmo teste e sobre as mesmas 1400 jornadas. Ela pega um registro gravado e não consumido:
- o layout gravado é o jogado;
- a bênção tomada está na oferta gravada;
- a variante da luta é a gravada.

O teste também recalcula as linhas dos 5 goldens de antes e confere que são idênticas.

| Golden | SHA-256 antes = depois |
|---|---|
| `behavior-bot-5.0-T.2-seeds-1-200.txt` | `0d159cdf…88f32fb3` |
| `card-ops-5.0.txt` | `2d5c2e91…f844b6e2ab` |
| `journey-volteria-5.0-J.2-seeds-1-50.txt` | `56a6c9d9…6015899c` |
| demais 9 | iguais (`sha256sum -c` contra `.work-backups/pre-etapa7-narrador-20261103/golden-sha256.txt`: 12/12 OK) |
| **novo** `narrator-decisions-5.0-seeds-1-50.txt` | `ae1b1107dbb1862c0181a68e09f08e866cb2dccbb8db6798793c564f4d6736ef` |

## 7. Auditoria independente

**Veredito:** todas as regras de ouro e as B7.1–B7.14 estão cumpridas no código, com arquivo e linha. Não houve achado alto.

| # | Achado | Gravidade | Destino |
|---|---|---|---|
| 1 | `catch (e: Exception)` deixava passar um `Error` do provedor (`TODO()`) | Baixa | Corrigido, com teste |
| 2 | O teste "nenhum caminho cria `AI`" era uma busca textual frágil, e o parâmetro `provider` de `NarratorTurn.decide` era público | Baixa | Corrigido: o parâmetro ficou `internal` e a busca foi estendida |
| 3 | `authoredCombatOf` conferia só a primeira luta de uma opção | Baixa | Corrigido |
| 4 | A regra do encontro autoral estava duplicada no `TelemetryRecorder` | Baixa | Corrigido: um helper só |
| 5 | A ordem de `optionIds` era aceita mas não usada | Baixa | Corrigido: a ordem diferente vira `options_mismatch` |
| 6 | `OfflineNarrator.propose(context)` lançava erro e violava a interface | Baixa | Corrigido |
| 7 | Nenhum teste fixa, byte a byte, o texto da prévia contra a dev.6 (`levelConfig` agora leva a variante) | Baixa | **Não corrigido.** Pela leitura do código o texto não muda, porque a prévia só usa a Vida, e no Presente a variante é nula. Fica como pendência P14 |
| 8 | `RessonanciaViewModel.kt` passou de CRLF para LF | Baixa | Corrigido (final de linha restaurado) |
| 9 | Relatório, ROADMAP, README e `roadmap-hold` pendentes | Média (processo) | Fechado nesta entrega |

## 8. Comandos, testes e aparelho

Bateria completa, a partir da raiz:

```powershell
.\android\gradlew.bat -p android :core:test :server:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --offline --no-daemon --console=plain --rerun-tasks
```

| Momento | core | server | app | Lint (erros / avisos) | Tempo |
|---|---|---|---|---|---|
| Entrada (dev.6) | 531 (3 ign.) | 51 | 325 | 0 / 7 | — |
| Passo 1, core | 573 (3 ign.) | 51 | 325 | 0 / 7 | 5m50s |
| Passo 2, app | 573 (3 ign.) | 51 | 332 | 0 / 7 | 8m02s |
| **Final (correção da auditoria)** | **575 (3 ign.)** | **51** | **332** | **0 / 7** | **7m16s** |

- Falhas: 0 em todas as rodadas. `compileDebugAndroidTestKotlin` e `assembleDebug` passaram. Os 7 avisos do lint são de recursos e do manifesto (VectorPath ×3, DiscouragedApi, LockedOrientationActivity, MissingApplicationIcon, UnusedResources), nenhum desta etapa.
- **APK** `android/app/build/outputs/apk/debug/app-debug.apk`: 53.322.932 bytes; SHA-256 `1304386BB64D82EDC623FD4A8C66600691810FD815A376881320B76581567014`; versionCode 42, versionName `0.6.0-dev.7`, conferidos com `aapt`. Não foi publicado em `entregas/`.

**Aparelho: não houve teste em aparelho.** A máquina não foi reiniciada desde 02/11/2026 às 08:34, antes das três travadas do emulador no WHPX, e não havia telefone no `adb`. Por isso não se tentou o emulador. Nenhum teste instrumentado rodou. Nenhuma tela mudou nesta etapa, então o que falta ver em aparelho é só que a jornada roda igual e que o relatório exportado traz a seção nova.

## 9. Para o autor (nada aplicado)

| Id | Pergunta | Recomendação |
|---|---|---|
| PN-1 | A variação "roguelike" por semente do modo grátis, com o encontro e a variante da Rede escolhidos entre os autorizados (cartas-mundos §5.3, marcada como **D**). Esta etapa a **adiou** para não mudar o jogo, e adiar uma D precisa do seu sim | Adiar para uma etapa própria, com lista de encontros autorizados por ato e goldens regravados com motivo. Hoje nenhuma opção tem mais de um encontro, e a variante da Rede sozinha é neutra (±1 pp) |
| PN-2 | Os pontos de ameaça são B/T, e a simulação já vai contra eles ("sinal" de 5 pontos pesa menos que "mercado" de 4) | Tirar os pontos da pressão medida antes de qualquer provedor que troque encontros |
| PN-3 | Toda jornada nova do app usa a semente fixa `20261019` (`RessonanciaViewModel.kt:845`). Layout, bênçãos, empréstimos e sementes de luta se repetem pela mesma rota, ao contrário do §5.3. É uma causa barata do "vazio" | Numa correção própria do app: sortear e gravar a semente ao criar a jornada. Os goldens e a economia não mudam, e o "Código de teste" continua fixando a semente |
| PN-4 | Um provedor pago (F) que escolha o layout de Prova e a oferta de bênçãos facilitaria a jornada para quem paga ("pagar → vantagem", GDD §13) | Ele varia só a moldura, as falas, a ordem das opções e a Rede dentro do orçamento. O layout e a oferta continuam com a semente |

**Divergências de documento** (registradas, não corrigidas): arquitetura §4 ("semente: jornada + `decisionId`") × B7.10 (semente pelo ato gravado); cartas-mundos §5.3 (variação por semente, D) × PN-1 e PN-3.

## 10. O que não foi feito ou não foi verificado

- **Aparelho:** nenhum teste (§8).
- **Fora do escopo, como manda o contrato:**
  - `AiNarrator`, falas geradas, `promptHash` real, filtro de conteúdo e voz gerada;
  - a variação por semente (PN-1);
  - catálogo de fatos e opções liberadas por fato;
  - Teo e Maia como personagens de cena;
  - Narrador no remoto e protocolo 4;
  - assinatura como produto.
- **P14:** falta fixar, byte a byte, o texto da prévia das opções contra a dev.6 (achado 7).

# Etapa 6 da 0.6.0: relatório final

03/11/2026. Contrato: [etapa-6-loja-e-direitos.md](../../docs/prompts-0.6.0/etapa-6-loja-e-direitos.md).

A compra de carta, que antes era uma operação solta, agora passa por um **item da loja** (`Sku`). A posse virou **direito** (`Entitlement`), com a fonte declarada. **Nenhuma regra de jogo, preço ou orçamento mudou.** O jogador vê e paga o mesmo que na dev.5. A mudança visível são três textos novos:
- a fonte da carta no detalhe;
- o aviso de empréstimo no mercador;
- a linha "Eras abertas".

APK `0.6.0-dev.6` (versionCode 41), compilado e testado na JVM. **Não foi instalado em aparelho nem jogado.**

## 1. Como a etapa foi feita

| Passo | Quem | Resultado |
|---|---|---|
| Mapa da loja e da coleção | trabalhador de busca | Nada de `Sku` ou `Entitlement` existia; a posse era o `unlocked` da coleção, e a compra já era atômica e idempotente por `purchaseId` |
| Contrato | orquestrador | `docs/prompts-0.6.0/etapa-6-loja-e-direitos.md` |
| Revisão de game design antes de implementar | trabalhador de game design | 3 achados altos, 4 médios e 2 baixos, todos corrigidos no contrato (§2); três propostas ao autor (§9) |
| Passo 1, core | trabalhador de código | `Sku`, vitrine, direitos e fração grátis |
| Passo 2, app | trabalhador de código | Compra pelo `Sku`, telas, relatório local e versão |
| Passo 3, auditoria independente | trabalhador só de leitura | Sem achado alto ou médio; 8 baixos (§7) |
| Correção da auditoria | trabalhador de código | Os 8 corrigidos, com a bateria final |

Backup de `android/*/src` e SHA-256 dos goldens: `.work-backups/pre-etapa6-loja-20261103/`.

## 2. Revisão de game design (antes do código)

| Achado | Gravidade | O que mudou no contrato |
|---|---|---|
| A fração grátis por contagem "de cada era" não é garantida pelo catálogo: com moeda única, quem joga escolhe em que era gasta | Alta | O teste assere três coisas: o valor por era (r = P/C), a contagem acumulada e que ela não depende da ordem de compra. A contagem por era fica só registrada (B6.8) |
| `EntitlementStore.grant(...)` dava posse sem débito, `LOAN` na coleção e `STORE` à mão | Alta | A interface ficou só de leitura; o único caminho que cria posse é a compra (B6.3) |
| Empréstimo lido como posse esconderia o botão de compra no mercador | Alta | `ALREADY_OWNED` e "Na coleção" leem só a coleção (B6.5) |
| A compra recebia um objeto `Sku` montado pelo chamador | Média | A compra passou a receber o id; o core resolve preço e `onSale` (B6.6) |
| `PILOT` gravado viraria posse quando o mundo for vendido | Média | `PILOT` é derivado e nunca gravado (B6.4) |
| O mundo sem a Alvorada Dupla divergia da vitrine de cartas-mundos §6.1 | Média | O mundo leva o acesso à era e a Alvorada (B6.2) |
| "Mundos: Solvarra · Voltéria" contradiz eras §1.3, e "Piloto" era jargão | Média | "Eras abertas: Presente · Voltéria (grátis nesta versão)" e "Emprestada até o fim desta jornada" (B6.9) |
| O relatório não tinha `shop.purchases` | Baixa | Campo concreto, com saldo calculado de trás para frente (B6.10) |

## 3. Arquivos

**Core, novos** (`android/core/src/main/kotlin/br/com/ressonancia/core/`):
- `shop/Sku.kt`: `SkuId`, `SkuKind`, `SkuPrice`, `Grant` (`CardGrant`, `WorldGrant`) e `Sku`, com construtor e `copy` internos ao core;
- `shop/ShopCatalogue.kt`: a vitrine;
- `collection/Entitlement.kt`, `PurchaseRecord.kt`, `CollectionEntitlements.kt` e `JourneyEntitlements.kt`.

**Core, alterado:** `collection/PlayerCollection.kt`, com o campo `purchases` (NEVER), a sobrecarga `purchase(skuId, purchaseId)` e KDocs.

**App** (`android/app/src/main/kotlin/br/com/ressonancia/prototype/`):
- novo: `economy/ProfileEntitlements.kt` (`ofCollection`, `ofJourney`, `isLoaned` e `deckOwnershipOf`);
- alterados: `economy/ProfileEconomy.kt`, `economy/VolteriaAccess.kt`, `ui/RessonanciaViewModel.kt`, `ui/CollectionScreen.kt`, `ui/JourneyScreens.kt`, `ui/RemoteJourneyScreens.kt` e `remote/RemoteJourney.kt`;
- `android/app/build.gradle.kts`: versionCode 41, `0.6.0-dev.6`.

**Testes novos:**
- core: `shop/ShopCatalogueTest.kt` (13), `shop/EntitlementsAndPurchaseTest.kt` (17) e `shop/FreeFractionTest.kt` (1);
- app: `ShopEntitlementsViewModelTest.kt` (10);
- instrumentado, só compilado: `ui/CardSourceDetailTest.kt` (3, a 360×640 dp).

Nenhum teste anterior à etapa foi editado. Manifesto, permissões e dependências não mudaram. Não há SDK de cobrança.

## 4. Os itens da loja (25)

| Id | Tipo | Moeda | À venda |
|---|---|---|---|
| `card:corte_solar`, `card:lamina_ascendente`, `card:brado_rubro`, `card:bigorna_firme` | CARD | 40 ◆ | sim |
| `card:lanca_de_cristal`, `card:nevasca_fina`, `card:geada_protetora` | CARD | 40 ◆ | sim |
| `card:runa_da_fissura`, `card:ponte_de_geada` | CARD | 40 ◆ | não (paridade, D1) |
| 6 técnicas de Rhen e 6 de Ilsa de Voltéria, mais `card:alvorada_dupla` | CARD | 40 ◆ | não (Etapa 9) |
| `pack:futuro_volteria:rhen`, `pack:futuro_volteria:ilsa` (6 cartas cada) | THEME_PACK | reais, preço T em aberto | não |
| `world:futuro_volteria` (acesso à era + Alvorada Dupla) | WORLD | reais, preço T em aberto | não |

A primeira compra continua a 20 ◆, porque o preço cobrado vem de `nextPriceFor`. Um teste fixa a lista de ids, como manifesto.

Ele também garante que:
- só o `ShopCatalogue` monta um `Sku`, e nenhum código liga `onSale`;
- Diamante só compra carta;
- cada item tem uma moeda;
- `STORE` e `SUBSCRIPTION` nunca são criados.

## 5. Decisões B aplicadas e novas

Aplicadas as B6.1 a B6.12 do contrato, com a revisão de game design. Novas, tomadas na implementação (o autor pode trocar):

| Id | Decisão |
|---|---|
| B6.13 | A era base (Presente) não tem pacote nem mundo à venda; o direito de acesso ao Presente é `BASE` |
| B6.14 | Pacotes e mundo saem de cada era que tem cartas próprias, sem nome de era fixo no código (hoje, só Voltéria) |
| B6.15 | O `contentsPt` do mundo é "Voltéria: acesso à era Voltéria, Alvorada Dupla" |
| B6.16 | Uma compra sem registro aparece como `legacy:{code}`, quando nem a linha `shop:` existe; com a linha, usa o id dela |
| B6.17 | No relatório, um registro órfão sai com fonte nula ("sem direito"). Cobrado e saldo depois são nulos quando nem a linha do livro-razão existe |
| B6.18 | No mercador, a carta emprestada mostra a fonte também no detalhe, embaixo de "Bloqueada · {preço}". A linha "Eras abertas" não aparece no mercador |
| B6.19 | Um teste de varredura proíbe, no código de `main` fora de `PlayerCollection.kt`, chamar `unlock(` e chamar `purchase(` sem passar um `SkuId`. É uma heurística de texto |

## 6. Fração grátis (B6.8)

Esta é a simulação de quem não paga e descobre tudo, com o saldo passando do Presente para Voltéria. A parte de Voltéria é **projeção**: hoje a era não paga nem vende.

| Medida | Ordem do catálogo | Ordem inversa | Assere? |
|---|---|---|---|
| r(Presente) = 90 / 260 | 0,346 | — | sim, 0,25–0,35 |
| r(Voltéria) = 155 / 520 | 0,298 | — | sim, 0,25–0,35 |
| Presente por contagem | 2 de 7 (0,286), sobra 30 | igual | registra |
| Voltéria com a sobra | 4 de 13 (0,308), sobra final 25 | igual | registra |
| Voltéria sem a sobra | 3 de 13 (0,231), sobra 35 | igual | registra |
| **Acumulado por contagem** | **6 de 20 (0,300)** | **6 de 20 (0,300)** | sim, na faixa e igual nas duas ordens |

P e C das duas eras não mudaram.

## 7. Auditoria independente

Foi feita por um trabalhador só de leitura. Ele comparou o código com o backup e rodou os testes direcionados e as suítes completas. **Nenhuma brecha de economia:**
- não há posse sem débito;
- o empréstimo não vira posse nem esconde a compra;
- nenhuma carta fora da venda, pacote ou mundo pode ser comprado;
- `unlock()` só é chamado pela compra.

| Achado | Gravidade | Destino |
|---|---|---|
| A1, A2: KDocs de `nextPriceFor` e `ShopPricing` descreviam o fluxo antigo | Baixa | Corrigido |
| A3: a linha do livro-razão e o relatório usavam literais diferentes para `shop:` e `carta:` | Baixa | Corrigido: as mesmas constantes, com o mesmo texto gravado |
| A4: o estado da tela tinha os direitos, mas só o teste os lia | Baixa | Corrigido: campos removidos; o teste usa o caminho das telas |
| A5: o relatório refazia a detecção de registro órfão | Baixa | Corrigido: usa `orphanRecords()` |
| A6: a assinatura antiga de `purchase` aceita qualquer preço | Baixa | Corrigido: KDoc e varredura (B6.19) |
| A7: `RemoteJourney.kt` passou de CRLF para LF | Baixa | Corrigido |
| A8: a posse do deck remoto era recalculada a cada recomposição | Baixa | Corrigido com `remember` |

## 8. Comandos, testes e aparelho

Bateria completa, a partir da raiz:

```powershell
.\android\gradlew.bat -p android :core:test :server:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --offline --no-daemon --console=plain --rerun-tasks
```

| Momento | core | server | app | Lint (erros / avisos) | Tempo |
|---|---|---|---|---|---|
| Entrada (dev.5) | 500 (3 ign.) | 51 | 315 | 0 / 7 | — |
| Passo 1, core | 530 (3 ign.) | 51 | 315 | 0 / 7 | 5m33s |
| Passo 2, app | 530 (3 ign.) | 51 | 325 | 0 / 7 | 5m37s |
| **Final (correção da auditoria)** | **531 (3 ign.)** | **51** | **325** | **0 / 7** | **4m59s** |

- Falhas: 0 em todas as rodadas. `compileDebugAndroidTestKotlin` e `assembleDebug` passaram.
- **Goldens:** os 12 arquivos de `android/core/src/test/resources/digests/` terminam com o SHA-256 de entrada. O orquestrador conferiu depois de cada passo e no fim. Nenhum foi regravado. Entre eles:
  - `card-ops-5.0.txt`: `2D5C2E91…`;
  - Voltéria: `56A6C9D9…`.
- **APK** `android/app/build/outputs/apk/debug/app-debug.apk`:
  - 53.290.160 bytes;
  - SHA-256 `EF92738B3479E42DE3CF8FF4B489883E44434F86394C260369FE53F26C1DA35A`;
  - versionCode 41, versionName `0.6.0-dev.6`, conferidos com `aapt2 dump badging`.
- Não foi publicado em `entregas/`.

**Compatibilidade dev.5 ↔ dev.6:**
- Um arquivo da dev.5 carrega idêntico; relido e regravado, sai byte a byte igual.
- Um arquivo da dev.6 lido sem o campo novo mantém todas as cartas (a posse continua em `unlocked`).
- Não houve migração nem mudança de schema (`schemaVersion = 2`).
- **Limite:** isso foi provado com decodificadores nos testes, não com um arquivo gravado de fato pelo APK dev.5.

**Aparelho: não houve teste em aparelho.** A máquina não foi reiniciada desde 02/11/2026 às 08:34, antes das três travadas do emulador no WHPX, e não havia telefone no `adb`. Por isso não se tentou o emulador. Nenhum teste instrumentado rodou. Ficaram sem ver:
- a altura da grade da Coleção com a linha "Eras abertas" a 360 dp;
- o detalhe da carta com a fonte;
- o aviso de empréstimo no mercador;
- o TalkBack.

## 9. Para o autor (nada aplicado)

| Id | Pergunta | Números |
|---|---|---|
| PA-1 | O que mede "cerca de 30% das cartas de Diamante **de cada era**" (eras §1.2)? **Fechada pelo autor em 03/11/2026: opção A.** | **A (escolhida, é a de hoje):** valor por era e contagem no acumulado, sem mudar número. **B:** contagem por era, sem sobra. Exige P(Voltéria) 155 → 160 e deixa só 22 ◆ de folga para o "final da lembrança" da 0.7. Com a D1, exige também P(Presente) 90 → 100 |
| PA-2 | Se Voltéria virar compra em reais (D2), quem é "quem joga de graça" ali? | Proposta: ler como "sem gastar além do acesso à era". Com a Alvorada no mundo, sobram 12 cartas a Diamante: C = 480, r = 0,323 |
| PA-3 | Saldo parado | Quem explora todo o Presente termina com 2 cartas e 30 ◆, 10 a menos que uma carta. Decidir antes de qualquer pacote de Diamantes (F) |

**Divergências de documento** (não corrigidas nesta etapa):
- **Desconto da primeira compra:** `eras-e-economia-0.6.md` §2.2 dá esse desconto no C de cada era, mas o código o aplica só ao Presente.
- **Cartas de Voltéria:** o mesmo §2.2 e `cartas-mundos-0.6.md` §6.2 contam 12 cartas e 480 em Voltéria; o catálogo tem 13 cartas e 520, com a Alvorada.

## 10. O que não foi feito ou não foi verificado

- **Aparelho:** nenhum teste (§8).
- **Fora do escopo, como manda o contrato:**
  - cobrança real, `BillingGateway` e preço em reais;
  - venda das cartas de Voltéria, de Runa e de Ponte de Geada;
  - variantes, cosméticos, personagens e Narrador;
  - pacotes e mundo na tela;
  - Voltéria no remoto.
- **Varredura B6.19:** é uma heurística de texto. Uma variável `PlayerCollection` chamada `economy` passaria por ela.

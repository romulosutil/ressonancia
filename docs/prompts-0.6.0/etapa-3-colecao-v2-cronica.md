# Etapa 3 da 0.6.0 — Coleção v2: Diamante por descoberta, migração sem estorno e Crônica

Você vai trabalhar no repositório `C:\Users\sutil\dev\Pessoal\rpg-coop` (jogo de cartas cooperativo, Android, Kotlin e Compose). O motor puro fica em `android/core` (sem Android); persistência e economia do perfil ficam em `android/app/.../prototype/persistence` e `.../economy`. Responda e comente em português; identificadores de código em inglês, como o código atual.

> **Ordem das etapas.** Esta é a antiga "Etapa 2" do plano (coleção v2, chave `ach:`, Crônica), adiada pela Etapa 2 real (as três cartas do Presente, já entregue e revisada). Ela vem antes da linha do tempo (Voltéria, ecos e códex), que será a Etapa 4 e vai **ler** a Crônica que esta etapa cria.

## Objetivo

1. **Diamante só por descoberta** (eras-e-economia §2.1, D): cada conquista paga **uma vez por perfil**, pela chave `ach:{eraId}:{siteId}:{variantId}:{kind}`, sem ID de jornada. Jogar a mesma rota de novo não paga; outra rota paga o que é novo.
2. **Coleção v2** (arquitetura §5 item 1): arquivo `ressonancia_collection_v2.json`, cadeia v1→v2, v1 intacto, v2 mais novo que o app recusado sem zerar, escrita atômica com `.bak`.
3. **Migração sem estorno** (eras-e-economia §2.5): saldo, cartas e compras preservados; chaves antigas marcadas como já resgatadas; uma linha `ADJUST` de valor 0 no livro-razão listando o que foi marcado.
4. **Crônica** (eras-e-economia §4): memória dos pivôs no perfil, com cópia congelada no save da jornada (`chronicleSnapshot`). Nesta etapa ela só é **gravada e congelada**; nenhum eco a lê ainda (Etapa 4).
5. **Orçamento** `r(Presente) = P / C` (eras-e-economia §2.2) verificado por teste de catálogo.

## Leia antes de mexer

- `AGENTS.md` (determinismo, efeito confirmado uma vez, motor separado da UI, números só no catálogo central).
- `docs/eras-e-economia-0.6.md` §1, §2.1, §2.2, §2.4, §2.5, §2.6 ("Conta do Presente"), §4 e §6 (linhas §5 e §7).
- `docs/etapa-cartas-0.6-arquitetura.md` §2 (risco crítico da coleção), §5 e §7 (testes de coleção).
- `docs/prompts-0.6.0/etapa-0-colecao-sem-perda.md` (a base de segurança que esta etapa usa: `CollectionMigrations`, `NewerSchemaReadOnly`, `.corrupt`, `.bak`).
- `docs/prompts-0.6.0/etapa-2-cartas-do-presente.md` e `entregas/evidencias-0.6.0/sidegrade-presente.md` (quais cartas do Presente estão **de fato** à venda depois da paridade; isso define `C`).
- Código:
  - `app/.../persistence/CollectionRepository.kt` (`CollectionProfile`, `LedgerEntry`, `LedgerOrigin`, `CollectionLoad`, `load`, `saveAtomic`, `inspect`) e `CollectionMigrations.kt` (cadeia vazia; o comentário diz que esta etapa acrescenta `1 -> 2`).
  - `app/.../economy/ProfileEconomy.kt` (`ShopPricing`, `VictoryRewardEvent`, `grantAchievement`, `appendOnce`, entradas `reward:{victoryId}`, `oneoff:{achievementId}`, `shop:{purchaseId}`).
  - `core/.../collection/PlayerCollection.kt` (`rewardedVictoryIds`, `grantVictoryReward`, `applyRewardEvents`, `purchaseIds`, `lastBridge`).
  - `core/.../content/CollectionCatalogue.kt` (`REWARD_*`, `ACHIEVEMENT_BONUS`, `CARD_PRICE`, `FIRST_PURCHASE_PRICE`, listas compráveis), `RulesetCatalogue.kt` (`rulesetJ2.collectibleAbilities`), `Journey.kt` (atos, `optionId`, `JourneyConsequence.Combat(combatKey, …, reward)`, `BonusReward(rewardKey, kind)`).
  - `core/.../adventure/JourneyDirector.kt` (`victoryId(adventure, actIndex, key)` = `journey:{adventureId}:{seed}:act{n}:{key}`, bônus `bonus_{rewardKey}`, conclusão `journey:{adventureId}:{seed}:complete`), `core/.../model/JourneyModels.kt` (`JourneyState`, `JourneyRewardEvent`; o campo `bridgeAbility` com `@EncodeDefault(NEVER)` é o modelo para campo novo).
  - `server/.../RoomService.kt` ~514 (no remoto o `victoryId` chega **sem a seed**) e `app/.../remote/RemoteJourney.kt`/`RemoteViewModel.kt` (como o remoto paga hoje).
  - `app/.../persistence/VictoryProgress.kt` (aventura clássica: `"{combatId}:{attemptId}"`).
  - `app/.../ui/RessonanciaViewModel.kt` ~830–850 (pagamento ao fim da luta, `unsavedRewardsAnnounced`), `JourneyScreens.kt` ~78 e `JourneyCombatExtras.kt` ~177 (o que a UI promete pagar).

## Passo 0 — Rede de segurança

Copie `android/core/src`, `android/app/src` e `android/server/src` para `.work-backups/pre-etapa3-colecao-v2-AAAAMMDD/`. Rode a bateria completa do README com `--rerun-tasks` (o `--rerun` no fim da linha só vale para a última tarefa) e anote o estado de entrada. Estado esperado: core 365 testes (3 ignorados), server 50, app 228, 0 falhas, lint sem erros. Grave **antes de tudo** três arquivos de coleção v1 reais como fixtures de teste (em `app/src/test/resources/collection-v1/`): um perfil novo, um com compras e Ponte de Geada escolhida, e um que repetiu a jornada várias vezes (local e remota) e tem `oneoff:`. Monte-os rodando o código atual, não à mão. Esses fixtures provam a migração.

## Passo 1 — Catálogo de conquistas (core, puro)

1. `AchievementCatalogue` no core: lista **autoral** de chaves `ach:{eraId}:{siteId}:{variantId}:{kind}` do Presente (`eraId = presente`), com o valor de cada uma. `kind ∈ FIGHT | BONUS | ENDING`, e as conquistas de feito ficam `oneoff:{achievementId}` (Kael e "Em uníssono").
2. **Fonte da verdade da tradução:** o motor continua emitindo os mesmos `JourneyRewardEvent` de hoje (os goldens J.1/J.2 **não mudam**). A tradução `victoryId → chave ach:` é uma função pura e total do catálogo (`AchievementCatalogue.keyFor(event, journeyDefinition)`), por ato + `combatKey`/`rewardKey` + opção. Exemplos: `act2:caravana` → `ach:presente:ponte_brasas:caravana:FIGHT`; `act2:bonus_caravana` → `…:caravana:BONUS`; `complete` → `ach:presente:sino:final_kael:ENDING` (nomes de `siteId` B, alinhados à tabela de locais da §3.2; registre a tabela no relatório). Um evento sem chave no catálogo **falha o teste de catálogo** e, em produção, não paga (nunca cria chave).
3. "Jornada concluída +20" deixa de existir como prêmio próprio: o final é uma conquista `ENDING` com o valor que o orçamento definir.
4. **Orçamento (teste de catálogo):** `P(presente) = Σ valor(chave)` sobre todas as chaves autorais do Presente (todas as variantes); `C(presente)` = custo das cartas **efetivamente à venda** em `rulesetJ2` (primeira carta com desconto de `FIRST_PURCHASE_PRICE`, as demais a `CARD_PRICE`); `r = P / C` na faixa **0,25–0,35** (alvo 0,30). O teste também falha se houver chave fora do catálogo, chave duplicada ou soma divergente. Os valores por chave são B e vêm de `CollectionCatalogue`/`AchievementCatalogue`, nunca repetidos na UI.
   - **Estado atual da loja:** a paridade da Etapa 2 tirou a Runa da Fissura e a Ponte de Geada da venda (`RulesetConfig.unsoldAbilities`; continuam jogáveis para quem já as tem). À venda no J.2: as 6 cartas da 0.3.0 e a Bigorna Firme, então `C = 20 + 6 × 40 = 260`. Com o `P ≈ 105` da conta antiga, `r ≈ 0,40`, acima da faixa. O autor ainda pode rever o critério de paridade e devolver as duas cartas (`C = 340`, `r ≈ 0,31`). Por isso o teste lê `C` do catálogo e nunca usa um número fixo.
   - Se a paridade tirou cartas da loja, `C` cai e `r` sobe. **Não mude preços nem cartas.** Se `r` sair da faixa, proponha no relatório o menor ajuste de valores por chave que fecha a conta (o orçamento manda, §2.2), aplique-o só se ele não tocar em nenhum número de combate, e liste o antes/depois. Se precisar de outra coisa, pare e relate.
5. Regras de §2.4 viram teste: só chaves autorais pagam; nada renovável paga; cada rota paga uma vez; empréstimo não conta em P.

## Passo 2 — Coleção v2 e migração (app)

1. `CollectionProfile` v2 (`CURRENT_SCHEMA_VERSION = 2`) em `ressonancia_collection_v2.json`:
   - `redeemedAchievementKeys` (conjunto ordenado ou lista sem duplicata; determinístico ao serializar) substitui `rewardedVictoryIds` como fonte de "já pagou".
   - `legacyRedeemedIds`: chaves v1 que **não** têm tradução (aventura clássica `{combatId}:{attemptId}`, ids desconhecidos), guardadas só para auditoria e idempotência.
   - Livro-razão continua só de anexar; `reward:` novas passam a ser `ach:…` (o `entryId` é a própria chave); `oneoff:` e `shop:` não mudam.
   - A Crônica (Passo 3) no mesmo arquivo ou em arquivo irmão com o mesmo padrão atômico + `.bak` (escolha e justifique; um commit não pode deixar coleção e Crônica inconsistentes).
2. **Cadeia de migração** (`CollectionMigrations.DEFAULT` ganha `1 -> 2`), aplicada ao ler `ressonancia_collection_v1.json` quando o v2 não existe. O v1 **não é apagado nem regravado** (fica como cópia de segurança). Regras:
   - `diamonds`, `unlocked`, `lastDeck`, `lastBridge`, `purchaseIds` e todas as linhas antigas do livro-razão são preservados **exatamente** (sem estorno, mesmo de quem repetiu jornadas).
   - Cada `rewardedVictoryIds`/`reward:` v1 traduzível vira chave `ach:` marcada como resgatada; várias jornadas que mapeiam para a mesma chave viram **uma** chave.
   - Uma linha `LedgerEntry(entryId = "migration:v1-v2", origin = ADJUST, amount = 0, reason = …)` lista as chaves marcadas e os `legacyRedeemedIds`, para auditoria. Idempotente: migrar de novo não acrescenta outra linha.
   - Saldo final = saldo v1 (teste com os três fixtures do Passo 0).
3. **Carregamento**, mantendo tudo da Etapa 0: v2 válido → usa; v2 ilegível → `.corrupt` + `.bak` do v2; sem `.bak` válido → tenta migrar o v1 de novo (nunca perfil vazio por cima de um v1 válido); v2 com schema maior → `NewerSchemaReadOnly`, nada escrito; só v1 → migra e grava o v2. Escrita atômica com `.tmp` + fsync + `ATOMIC_MOVE`, como hoje.
4. **Pagamento:** `ProfileEconomy`/`PlayerCollection` pagam por chave `ach:`. A mesma vitória chegando por local, remoto (sem seed), retomada ou replay paga no máximo uma vez. O convidado remoto paga o que é novo **para ele** (cada perfil tem as suas chaves).
5. **UI:** o que a tela promete pagar (`JourneyScreens`, `JourneyCombatExtras`, resultado da luta, relatório) usa a mesma função: "+10 Diamantes (descoberta nova)" ou "já descoberto, sem Diamantes". Sem jargão (`ach`, chave, ledger) na tela. Atualize os textos que hoje prometem "+20 ao concluir a jornada".

## Passo 3 — Crônica (core + app)

1. Modelo no core: `Pivot(id, outcomes)` e `Chronicle(outcomes: Map<PivotId, OutcomeId>, writes: Set<String>)` puros e serializáveis. Pivôs do Presente nesta etapa (B; registre no relatório): `ponte_brasas.caravana = SALVA | PERDIDA` (ato 2: caravana × pântano), `vila.destino = PROTEGIDA | RASTROS` (ato 1) e um terceiro do ato 4 (`ruinas_sentinela.sentinela = VENCIDA | CONTORNADA | SELADA`, conforme as opções sentinela, ravinas e selos). O pivô é **dado do conteúdo** da jornada (a opção declara o resultado), nunca `when(optionId)` no motor.
2. **Escrita:** ao confirmar a escolha de um pivô (transição confirmada, nunca no nó), o resultado é gravado no perfil de forma atômica e idempotente pela chave `{adventureId}:{pivotId}`. Desistir no meio mantém o que já foi confirmado. Escolher diferente numa jornada futura reescreve o resultado (a Crônica guarda o **último** confirmado).
3. **Determinismo:** ao criar a jornada, `JourneyState.chronicleSnapshot` (campo novo com `@EncodeDefault(EncodeDefault.Mode.NEVER)`, vazio por padrão) congela a Crônica. A jornada só lê o snapshot. Uma jornada criada antes desta etapa (sem o campo) carrega com snapshot vazio, e um save J.1/J.2 sem pivô serializa **byte a byte igual** a antes (siga o teste de bytes do `bridgeAbility`).
4. **Reescrever a Crônica** (B): função pura + confirmação simples na tela de perfil/coleção. Não apaga Diamantes, cartas nem chaves resgatadas.
5. **Remoto:** nesta etapa o remoto continua J.1 e protocolo/servidor sem mudança. A jornada remota **não lê nem escreve** a Crônica (a Crônica do anfitrião transmitida é do protocolo 4, 0.7). Diga isso no relatório e teste que uma jornada remota não altera a Crônica local.

## Fora do escopo

- Voltéria, eras, `Timeline`, ecos, códex, Sobrecarga (Etapa 4).
- Loja nova, pacotes, `EntitlementStore`, `Sku` (Etapa 5).
- Narrador (Etapa 6), bot por utilidade (Etapa 7).
- Protocolo remoto, servidor, salas (continuam J.1, servidor 0.3.0).
- Mudar números de combate, preços de cartas ou quais cartas estão à venda.
- Anúncio e Pista do Sino (F).

## Como rodar

Windows, sem rede (use `--offline`). O Gradle não reexecuta um teste só porque uma variável de ambiente mudou: use `--rerun` ao gravar ou conferir goldens.

```
.\android\gradlew.bat -p android :core:test :server:test :app:testDebugUnitTest --offline --no-daemon --console=plain --rerun
```

No fim, a bateria completa do README:

```
.\android\gradlew.bat -p android :core:test :server:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --offline --no-daemon --console=plain --rerun
```

A paridade de sidegrade é opt-in (`SIDEGRADE_PARITY=1`) e não precisa rodar nesta etapa.

**Aparelho:** se houver emulador, instale o APK **por cima** de um 0.6.0 com coleção v1 que tenha Diamantes, compras e jornadas repetidas, confira o `versionName` (o emulador pode voltar a um APK antigo ao reiniciar) e verifique na tela: saldo igual, cartas iguais, repetir a mesma rota não paga, rota nova paga, final pago uma vez. Diga exatamente o que foi jogado. Sem aparelho, diga que não houve teste em aparelho.

## Regras de trabalho

- O projeto **não é um repositório git**: não rode `git init`, não crie branches nem worktrees. Não apague nada em `.work-backups/`.
- Todos os goldens de `core/src/test/resources/digests/` continuam **idênticos** (o motor não muda; a tradução para `ach:` é da economia). Se um divergir, o erro está no código novo.
- Determinismo: nenhuma iteração sobre `Set`/`Map` sem ordem ao serializar, ao montar a linha de auditoria ou ao somar `P`; nada de aleatório novo; sem data/hora no arquivo.
- Nunca grave perfil vazio por cima de um arquivo válido (v1 ou v2). Nenhum caminho de erro zera Diamantes.
- Não atualize README nem docs de design; isso fica para o fechamento da 0.6.0.

## Testes obrigatórios (mínimo)

- Catálogo: `r(presente)` na faixa; soma das chaves = `P`; todo `victoryId` que a jornada J.1/J.2 pode emitir (percorra todas as rotas) tem chave; nenhuma chave duplicada.
- Chave nunca credita duas vezes: mesma rota em duas jornadas; local + remoto; salvar/carregar no meio; replay de `rewardEvents`; migração seguida de nova vitória na mesma rota.
- Migração com os três fixtures: saldo, cartas, compras, Ponte e livro-razão antigos idênticos; linha `migration:v1-v2` única; v1 intacto em disco (hash igual); migrar duas vezes é idempotente.
- Carregamento: v2 corrompido cai no `.bak`; v2 sem `.bak` válido volta a migrar do v1; v2 mais novo é recusado sem escrever nada; nenhum caso grava perfil vazio sobre arquivo válido.
- Crônica: gravada só na transição confirmada; idempotente por `{adventureId}:{pivotId}`; jornada em curso ignora Crônica alterada por fora (snapshot); replay idêntico com o snapshot gravado; reescrever um pivô troca o resultado; reescrever a Crônica não apaga Diamantes nem chaves; save sem pivô byte a byte igual; jornada remota não escreve.
- UI (unit test do ViewModel): rota repetida mostra "já descoberto" e não paga; rota nova paga e mostra o valor do catálogo.

## Pronto quando

- Coleção v2 em arquivo próprio, com cadeia v1→v2 testada sobre fixtures reais, v1 intacto e nenhum caminho que zere Diamantes.
- Diamante só por descoberta, por chave `ach:` do catálogo, local e remoto, com `r(presente)` testado.
- Crônica gravada na confirmação, congelada no save da jornada e preservada ao reescrever.
- Todos os goldens existentes idênticos; bateria completa do README verde.

## Relatório final (formato obrigatório)

1. Arquivos criados e alterados, com uma linha sobre cada.
2. Tabela de tradução `victoryId → ach:` (ato, chave do motor, opção, `siteId`, `variantId`, `kind`, valor) e a conta `P`, `C`, `r`, com as cartas que entraram em `C`.
3. Formato do arquivo v2 (exemplo real gerado a partir de um fixture) e a linha `migration:v1-v2` desse exemplo.
4. Pivôs, resultados e de onde cada um vem no conteúdo.
5. Saída resumida de cada comando gradle (tarefas, testes por módulo, falhas = 0, tempo) e o que foi jogado em aparelho (ou "não houve teste em aparelho").
6. Decisões B que você tomou além das listadas aqui.
7. O que não foi feito ou não foi verificado.

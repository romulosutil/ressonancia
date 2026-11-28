# Etapa 9 da 0.6.0 — Paridade de sidegrade das alternativas (Voltéria com o `bridge-8-utilidade`)

Você vai trabalhar no repositório `C:\Users\sutil\dev\Pessoal\rpg-coop`, um jogo de cartas cooperativo para Android em Kotlin e Compose. O motor puro fica em `android/core` (sem Android), o app em `android/app` e o servidor em `android/server`. Responda e comente em português. Os identificadores de código ficam em inglês, como no código atual.

> **Ordem das etapas.** As Etapas 0–8 deixaram prontos:
> - as 13 técnicas de Voltéria (6 de Rhen, 6 de Ilsa e a Alvorada Dupla) no ruleset `5.0-J.2`, **fora da loja** (`RulesetConfig.unsoldAbilities`) e emprestadas na jornada de Voltéria (D6);
> - a loja como catálogo de `Sku`: `card:<id>` a 40 ◆ para cada técnica, e os pacotes "Rhen/Ilsa em Voltéria" e o mundo Voltéria **só como dado** (reais, sem preço, `onSale = false`);
> - o harness de paridade da Etapa 2 (`SidegradeParityHarness`, opt-in), que hoje só conhece o Presente;
> - o bot `bridge-8-utilidade`, que é o do solo, ao lado do `bridge-7-elo-janela` congelado.
>
> Esta etapa **mede** cada técnica de Voltéria contra o seu `alternativeTo` (cartas-mundos §7.1, obrigatória antes de vender) e **decide, por medição, quais podem ser vendidas**. Ela também mede a Alvorada com os pesos (g) e (h) do bot em 0 (P19) e os números da B5.2a e do Canhão (P12). **Nenhuma regra de jogo, número de carta, recompensa, preço ou semente muda por conta do implementador.** Ajuste de número só é proposto, medido à parte e decidido pelo autor. O estado e as pendências estão em `docs/ROADMAP.md`.

## Objetivo

1. **Harness por era.** `SidegradeParityHarness` passa a medir o Presente **e** Voltéria, cada era na sua jornada, com os seus 4 perfis de encontro e os seus pares. Por padrão, o Presente usa a dupla competente `bridge-7` e Voltéria usa a `bridge-8` (PB-6, adotada em A).
2. **Paridade das 13 técnicas de Voltéria**, nas duplas `nov+nov` e `bot+bot` da §7.1 e também em `nov+bot` (o solo real), com os três critérios B e o veredito por carta.
3. **D1 sem decidir por conta própria.** Os veredictos do Presente e de Voltéria saem com a tolerância vigente **e** com as alternativas da tabela "D1" abaixo, lado a lado. A loja não muda por causa de uma alternativa.
4. **P19.** A Alvorada é medida com o catálogo de produção do bot e com (g) = (h) = 0, com a Sincronia em % e a paridade nas duas configurações.
5. **P12.** São medidos os números da B5.2a (Colmeia, Gaiola, Fio, Último Compasso) e o Canhão de Forja Bronze/Prata.
6. **Liberação para venda:** a lista de técnicas aptas, a conferência da fração grátis com elas e uma trava de teste que impede vender carta não aprovada. A venda de fato segue a PS-1.
7. **Relatório** `entregas/evidencias-0.6.0/etapa-9-relatorio.md`, com os CSVs ao lado.

## Leia antes de mexer

- `AGENTS.md`: D/B/T/F, catálogo central, determinismo, motor separado da UI, "não implemente outra regra de dano na prévia ou no bot", relatar com precisão e a seção "Roadmap e mapa".
- `docs/ROADMAP.md` inteiro, em especial:
  - as linhas das Etapas 2, 5, 6 e 8;
  - as pendências P5, P12, P13 e P15–P19;
  - as decisões D1, D2, PA-1 (fechada em A), PA-2, PA-3 e PB-1 a PB-6 (a PB-6 foi adotada em A: Voltéria com o bridge-8 e o Presente com o bridge-7, dito no relatório).
- `docs/cartas-mundos-0.6.md`:
  - §7.1 (método, métricas, critérios B, casos-limite e "a Sincronia não pode tornar obrigatório o 'sempre o mesmo alvo'");
  - §4.2 (as 13 cartas, a nota "Ajuste Etapa 5 (B5.2a; T, a validar na Etapa 9)" e a exceção do Canhão, "carregar é fundir");
  - §4.4 (OP-1, OP-3 e OP-4);
  - §6.1 (vitrine).
- `docs/etapa-cartas-0.6-arquitetura.md` §7 (testes obrigatórios: a paridade de sidegrade e o caso-limite do Canhão) e §8, item 5 (a tolerância da paridade, decisão do autor).
- `docs/eras-e-economia-0.6.md` §1 (D: cerca de 30% de cada era), §2.2 (P, C e r) e §2.3 ("nenhuma carta é vendida sem passar nela"). **Ele vale sobre os outros dois quando conflitam.**
- Contratos-modelo: `docs/prompts-0.6.0/etapa-2-cartas-do-presente.md` (Passo 4, o harness original e a regra "não ajuste números por conta própria") e `docs/prompts-0.6.0/etapa-8-bot-por-utilidade.md` (B8.4 a B8.6 e B8.10).
- Evidências:
  - `entregas/evidencias-0.6.0/sidegrade-presente.md`: método, leitura dos critérios, veredito das 9 cartas, ajustes rodados à parte e os 5 de 6 já vendidos que falham (D1);
  - `entregas/evidencias-0.6.0/etapa-5-relatorio.md` §4 (as 13 cartas) e §7 (jogadas por carta);
  - `entregas/evidencias-0.6.0/etapa-6-relatorio.md` §4 (os 25 `Sku`), §6 (fração grátis) e §9 (PA-1 a PA-3);
  - `entregas/evidencias-0.6.0/etapa-8-relatorio.md` §11;
  - `entregas/evidencias-0.6.0/etapa-8-medicao.md`: §1 (as definições das métricas, inclusive "Alvorada com Sincronia"), §3.2 (P18 e P19), §3.5 (`nov+bot` e o critério "sem poder de medida") e §5 (o catálogo final `catalogo-2`).

### Pontos de encaixe (conferidos em 04/11/2026; confira as linhas, elas podem ter andado)

Prefixos:
- `core/` = `android/core/src/main/kotlin/br/com/ressonancia/core/`
- `test/` = `android/core/src/test/kotlin/br/com/ressonancia/core/`

**Harness**
- `test/playtest/SidegradeParityHarness.kt` (737 linhas): a classe de teste `SidegradeParityHarness` (opt-in `SIDEGRADE_PARITY=1`) e o `object SidegradeParity`. **A política fica em `SidegradeParity.Settings.competentPolicy`**, não em `SidegradeParityHarness.competentPolicy`, como dizem o ROADMAP e o relatório da Etapa 8 (variável `SIDEGRADE_BOT_POLICY`, padrão `BRIDGE_7`, `Settings.pairOf`). O que a etapa usa:
  - os limites `TOL_TURNS = 0.5`, `TOL_DEFEAT_PP = 3.0`, `BOSS_DEFEAT_LIMIT_PP = 5.0`, `BOOTSTRAP_SEED = 20261101L` e `BOOTSTRAP_RESAMPLES = 2000`;
  - `config = RulesetCatalogue.rulesetJ2`;
  - `enum Encounter`, fixo no Presente (`rastros`, `caravana`, `sentinela`, `kael`), e `enum Duo` (`NOV`, `COMP`);
  - `Change`/`Adjustment` (`SIDEGRADE_ADJUST`), que só aceitam `baseDamage`, `selfGuardGain`, `allyGuardGain`, `allHeroesGuardGain`, `postureDamageReductionPct`, `rhenNextAttackBonusFixed` e `secondaryEnemyDamage`;
  - `pairs()`, `deckFor`, `ownedFor`, `runArm` (chama `JourneyPlaytestHarness.runJourney` **sem** `definition`, ou seja, `JourneyCatalogue.world1`), `run`, `CellStats` (bootstrap pareado), `wilson`, `interpolatedMedian`, `LimitCase` (fixo na Runa) e `writeEvidence`, que grava em `entregas/evidencias-0.6.0/sidegrade-presente.md` e nos CSVs.
- **Defeito latente:** `pairs()` pega toda carta com `alternativeTo` que não está no J.1. As 13 de Voltéria entram nessa conta. Uma reexecução hoje as mediria **dentro da jornada do Presente**, e `writeEvidence` **sobrescreveria** o arquivo de 01/11.
- `test/playtest/JourneyPlaytestHarness.kt`:
  - `Scenario(…, deckOverride, ownedOverride, seedLabel, forcedHumanHero)`;
  - `runJourney(seed, scenario, definition = JourneyCatalogue.world1, …, chronicle = Chronicle())`.
- `test/playtest/PlayerProfiles.kt`: `Profile.BOT` (bridge-7), `Profile.NOVATO` (ruído 0,05) e `Profile.BOT_UTILITY` (bridge-8). O enum ganha membros **só no fim**, para não mover ordinais.
- `test/bot/utility/UtilityMeasurementHarness.kt`: o formato `nov+bot` da Etapa 8 (`Scenario` solo com `forcedHumanHero`) e as métricas da P11, inclusive a de "Alvorada com Sincronia". `test/bot/utility/UtilityTestSupport.kt:146`: `volteriaGoldenChronicles()`.

**Jornada de Voltéria (core)**
- `JourneyCatalogue.volteria`. Lutas em `core/content/Journey.kt`:
  - `mercado` (2 Drones de Varredura, ato 1, ~:503);
  - `sinal` (Segurança Cromado + Drone, ato 1, ~:511);
  - `bonde` (3 Drones, ato 2, ~:528);
  - `executor` (Executor Cromo + Drone, ato 4, ~:595);
  - `aurora` (Aurora Perpétua, ato 5, ~:629).
- **(Revisão GD 04/11) A jornada de Voltéria também empresta cartas do Presente:** `LoanChoice(Lâmina, Nevasca)` no túnel do ato 2 (`Journey.kt:538`, :542, :546) e `LoanChoice(Brado, Lança)` no ato 4, **antes** da luta do `executor` (`Journey.kt:594`, :607). A oficina do ato 3 empresta a Alvorada como Ponte (`LoanBridge`, `Journey.kt:573`), e o empréstimo só acontece se ninguém a tiver (`JourneyDirector.kt:750-752`).
- **(Revisão GD 04/11) Provas:** `runJourney(…, provas = false)` é o padrão do harness, e foi assim em 01/11. Sem Provas, a opção das antenas do ato 4 (`requiresProvas = true`) some, e **toda** jornada passa pelo `executor`. A medição `nov+bot` da Etapa 8 usou Provas (executor em ~50% das jornadas), então os números dela não se comparam célula a célula com os desta etapa.
- **(Revisão GD 04/11) Ecos:** com a Crônica vazia, nenhum eco dispara. O E4 (`rota_manutencao`) e o E1 (`mercado_suspenso`) acrescentam uma opção sem luta nos atos 1 e 2 (`chronicle/Echo.kt:84-160`). Eles mudam a frequência das lutas de rota e a Vida de chegada, não os números das lutas.
- `core/content/EraCatalogue.kt:52`: Voltéria com `payable = false` e `postFightLoans = true`; `EraPayability` e `payabilityOf` (para testes).

**Bot (core)**
- `core/content/BotUtilityCatalogue.kt`:
  - `VERSION = "bridge-8-utilidade/catalogo-2"`;
  - `enum Consideration` (a, b, c, d, e, e', f, **g = FOCUS**, **h = SYNC**);
  - `fun weight(c)`, com g = 50 e h = 1.000;
  - `HYSTERESIS_MARGIN = 3_000`.
- O peso é lido direto em `core/bot/utility/UtilityBotPlanner.kt:49` e `core/bot/utility/UtilityConsiderations.kt:45` (`BotUtilityCatalogue.weight(c) * values[c.ordinal]`). **Hoje não há como pôr (g) e (h) em 0 sem mudar o código de produção.**
- **(Revisão GD 04/11) O desempate também foca:** `selectWithHysteresis` (`UtilityBotPlanner.kt:357-366`) decide o quase-empate por "mais ações no mesmo inimigo" e depois pela posição dele. Com margem 0, essa chave ainda decide os empates exatos. Além disso, (a) (bônus de abate) e (b) (ameaça) também premiam concentrar golpes. (g) = (h) = 0 tira o valor **próprio** do foco e da Sincronia; não faz o bot espalhar golpes.
- **(Revisão GD 04/11) O `NOVATO` mira sempre o inimigo da esquerda** (`test/playtest/PlayerProfiles.kt:199`). Por construção, `nov+nov` bate sempre no mesmo alvo, e a Alvorada tende a sair com Sincronia nessa dupla.
- `core/bot/BotPolicies.kt`: `BotPolicyId` (`BRIDGE_7`, `UTILITY_8`), `BotPolicies.plan` e `SOLO_DEFAULT = UTILITY_8`.

**Loja e economia (core)**
- `core/content/RulesetCatalogue.kt`:
  - `rulesetJ2` (~:1452): `collectibleAbilities` = J.1 + Bigorna; `unsoldAbilities` = Runa, Ponte de Geada e `volteriaAbilities`, com o comentário do veredito de cada uma;
  - `volteriaCards()` (~:912), com `eraId = EraCatalogue.FUTURO_VOLTERIA`;
  - `CardDefinition.eraId`, cujo padrão é `EraCatalogue.PRESENTE`.
- `core/content/CollectionCatalogue.kt`:
  - `CARD_PRICE = 40` e `FIRST_PURCHASE_PRICE = 20`;
  - `VOLTERIA_REWARD_*`, que somam P(Voltéria) = 155;
  - `isForSale` e `forSale`.
- `core/content/AchievementCatalogue.kt`:
  - `budget(eraId)` (P);
  - `shopCost(config)`: C do Presente, só o que está à venda, com a primeira compra a 20;
  - `eraCardCost(eraId)`: C de Voltéria = **todas** as cartas da era a 40, "à venda ou não" (B5.12), o que dá 520;
  - `eraCards(eraId)`.
- `core/shop/ShopCatalogue.kt` (`onSale = CollectionCatalogue.isForSale(cardId)` em ~:60; pacotes e mundo com `onSale = false`) e `core/shop/Sku.kt`.
- `core/collection/Entitlement.kt` e `CollectionEntitlements.kt` (a interface `EntitlementStore`, só de leitura; a posse só nasce de compra) e `JourneyEntitlements.kt`.

**Testes que travam a loja hoje (não mudam no caminho padrão)**
- `test/shop/ShopCatalogueTest.kt`: :80-92 (o que está à venda = `forSale()`; nenhuma carta de Voltéria à venda) e :178-184 (varredura `onSale = true`).
- `test/shop/FreeFractionTest.kt`: r(Presente) = 90/260 = 0,346 e r(Voltéria) = 155/520 = 0,298 na faixa 0,25–0,35; acumulado por contagem 6 de 20 = 0,300, igual nas duas ordens; Voltéria entra como **projeção** ("nada em `main` liga `onSale`").
- `test/rules/VolteriaCardsTest.kt`: nenhum rank novo é dominado componente a componente pelo seu `alternativeTo`; a única exceção é o Canhão Bronze e Prata.

**Divergências de documento que a etapa só registra (Revisão GD 04/11)**
- **Gaiola:** cartas-mundos §4.4 lista o OP-4 como "`gaiola_de_prismas` (O)". Já a §4.2 (B5.2a) e o código dão corte de Carga desde o Bronze: `bossChargeReduction` 1/1/2, com Atordoar na Prata e no Ouro (`RulesetCatalogue.kt:1112-1122`). Esta etapa mede o código. A tabela da §4.4 fica para a P13 ou para quem fechar a P12.
- **Caso-limite:** o "Brasa 30%" da §7.1 não existe em `JourneyPerkId` (`model/JourneyModels.kt:52-67`). As bênçãos que tocam o pico são `DANO_RHEN`, `DANO_DUPLA`, `ESTILHACAR_FORTE` e `DUPLA_GELO_E_BRASA` (B9.11).
- **Função de dano da prévia:** `GameEngine.previewCardHitAgainstEnemy` (`rules/GameEngine.kt:653`), a mesma da resolução (B9.11).

**Goldens** (`android/core/src/test/resources/digests/`, 15 arquivos; política de gravação em `test/playtest/GoldenDigestFiles.kt`)
- Os 13 de antes da Etapa 8:
  - `behavior-bot-5.0-T.2-seeds-1-200.txt`, `behavior-duo-5.0-T.1-seeds-1-200.txt`, `behavior-duo-5.0-T.2-seeds-1-200.txt`;
  - `bot-5.0-T.1-seeds-1-200.txt`;
  - `card-ops-5.0.txt`;
  - `duo-5.0-T.1-seeds-1-200.txt`, `duo-5.0-T.2-seeds-1-200.txt`;
  - `journey-5.0-J.1-seeds-1-50.txt`, `journey-5.0-J.1-provas-seeds-1-50.txt`, `journey-5.0-J.2-seeds-1-50.txt`, `journey-5.0-J.2-provas-seeds-1-50.txt`;
  - `journey-volteria-5.0-J.2-seeds-1-50.txt`;
  - `narrator-decisions-5.0-seeds-1-50.txt`.
- Os 2 da Etapa 8: `behavior-bot-utility-5.0-T.2-seeds-1-200.txt` (`7E147CC4…F940`) e `journey-volteria-utility-5.0-J.2-seeds-1-50.txt` (`E5F37EBA…B39C`).

## Regras de ouro desta etapa

1. **Medir não muda o jogo (D).** Nenhum número de carta, inimigo, recompensa, preço, chave, semente ou orçamento muda no catálogo, a menos que o autor aprove um ajuste (PS-5 B) ou a venda (PS-1 B) durante a etapa. **(Revisão GD 04/11)** A PS-1 B também muda a economia (`payable`, `collectibleAbilities`) e pode mudar goldens, por isso entra nesta exceção. Sem uma das duas, os 15 goldens terminam **byte a byte iguais** aos de entrada. O SHA-256 fica em `.work-backups/pre-etapa9-paridade-<data>/golden-sha256.txt`.
2. **O bot do app não muda (D).** A política `bridge-8-utilidade` e o `BotUtilityCatalogue` ficam como estão. Pesos (g) e (h) em 0 são uma **variante de medição**:
   - entra por um parâmetro `internal` do planejador (Kotlin: invisível ao módulo `:app` na compilação), cujo padrão é o catálogo;
   - não é exposta por `BotPolicies.plan`, e o app não a chama;
   - não vai para nenhum `HeroTurnPlan` gravado em save;
   - o 0 vive no harness, em `src/test`, e não no `BotUtilityCatalogue`, porque não é número de produção.

   Os 2 goldens da Etapa 8 idênticos provam que o padrão não mudou. P15, P16 e P17 ficam fora (ver "Fora do escopo").
3. **Uma regra de dano só (D).** O harness lê eventos e estados do motor. Ele não calcula dano, Sincronia nem mitigação por conta própria. O "teórico" de um caso-limite vem dos números do catálogo e é comparado com o pico observado nos eventos, como na §5 de `sidegrade-presente.md`. **(Revisão GD 04/11)** Quando o teórico junta mais de um modificador, ele sai da função de dano do motor (B9.11), e não de uma conta escrita no harness.
4. **Determinismo (D).** Nenhum `Random` sem semente, relógio ou ordem de `HashMap` decide resultado:
   - sementes pareadas por braço (mesmo `seedLabel` nos dois braços);
   - junção das tarefas em ordem fixa, com o resultado independente do número de threads;
   - bootstrap com `Random(BOOTSTRAP_SEED)`.

   A mesma configuração gera os mesmos CSVs, byte a byte.
5. **Evidência antiga não é sobrescrita (D).** `sidegrade-presente.md` e os CSVs de 01/11 ficam como estão. Toda saída desta etapa vai para nomes novos (ver "Entrega").
6. **Números só no catálogo (D).** O preço de cada técnica vem de `CollectionCatalogue.CARD_PRICE` (40 ◆) pelo `Sku` existente (`card:<id>`), e a primeira compra de `FIRST_PURCHASE_PRICE`. Nenhum preço novo, nem em ◆ nem em reais. Os limites da tolerância continuam em `SidegradeParity`, uma vez só. Os limites das alternativas da D1 ficam ao lado deles, nomeados.
7. **O teste não reprova a carta (B, como na Etapa 2).** O harness só falha por erro de execução (violação de invariante, braços BASE diferentes entre pares, empréstimo onde não deve haver). O veredito dos critérios é calculado e escrito, nunca afirmado: a decisão é do autor.
8. **Sem cobrança, sem preço em reais, sem loja publicada, sem dependência nova, sem rede (D).** Servidor e protocolo sem edição; os 51 testes do servidor passam sem mudança.

## Decisões B desta etapa (registre no relatório; o autor pode trocar)

| Id | Decisão |
|---|---|
| B9.1 | **Era como parâmetro do harness.** `SidegradeParity` ganha uma era (`EraCatalogue.PRESENTE` ou `EraCatalogue.FUTURO_VOLTERIA`) que fixa:<br>• a jornada (`JourneyCatalogue.world1` ou `JourneyCatalogue.volteria`, passada a `runJourney(definition = …)`);<br>• os 4 perfis (B9.2);<br>• os pares (B9.3);<br>• a política competente padrão (B9.4);<br>• os arquivos de saída (regra de ouro 5).<br>A variável de ambiente sugerida é `SIDEGRADE_ERA`, e o padrão é o Presente. **Regressão do Presente:** a rodada do Presente com o bridge-7, 1.000 + 1.000 sementes e os 9 pares tem de reproduzir a tabela da §4 de `sidegrade-presente.md`, célula a célula. Uma diferença é relatada com a causa (código que mudou entre 01/11 e hoje). Ela não é corrigida no harness para "bater".<br>**(Revisão GD 04/11)** Critério verificável: o `sidegrade-paridade.csv` da regressão (sem data) sai **byte a byte igual** ao de 01/11, com a mesma ordem dos pares, a coleção de 01/11 (base + as 9 C do Presente, B9.3) e `provas = false`, como em 01/11. As duas eras rodam sem Provas. |
| B9.2 | **Perfis de Voltéria (os 4 da §7.1, lutas que existem na jornada, 1ª tentativa):**<br>• Guarda alta = `sinal` (ato 1);<br>• matilha de 3 = `bonde` (ato 2);<br>• elite = `executor` (ato 4);<br>• chefe com Carga = `aurora` (ato 5).<br>O `mercado` (2 drones, ato 1, a outra rota do ato 1) é medido como **5º perfil, só relatório**: fica fora dos critérios, que falam em 4 perfis. Com a Sobrecarga e os modificadores da jornada, como em qualquer luta de Voltéria. Um teste falha se uma dessas chaves de luta sumir da `JourneyCatalogue.volteria`.<br>**(Revisão GD 04/11)** Sem Provas e com a Crônica vazia, `executor` e `aurora` saem em toda jornada, e `sinal`, `mercado` e `bonde` em cerca de metade delas. São precisas umas 2.100 sementes para a menor célula de rota passar de 1.000 (B9.7). |
| B9.3 | **Pares por era, derivados do catálogo:** toda carta com `alternativeTo` cuja `CardDefinition.eraId` é a era medida.<br>• Presente: os 9 de 01/11.<br>• Voltéria: as 13, cada uma contra o seu `alternativeTo`: Canhão e Núcleo × Impacto; Queda e Martelo × Investida; Fornalha e Último Compasso × Postura do Leão; Gaiola e Sentença × Prisão; Fio e Ignição × Elo; Colmeia e Espelho × Véu; Alvorada × Ponte Flamejante.<br>Braço BASE = decks-base + Ponte Flamejante; braço ALT = só C no lugar de A no deck do dono. Na Alvorada, a mesma Ponte nos dois decks (regra da Ponte da dupla). **Mesma coleção em todos os braços**, para não haver empréstimo pós-luta (D6) nem da oficina. O harness **conta** os empréstimos de cada braço (`LoanChoice`, `LoanBridge` e pós-luta) e falha se algum for > 0. Os braços BASE de pares diferentes saem idênticos (conferido, como no Presente).<br>**(Revisão GD 04/11) Coleção por era.**<br>• Presente: base + as 9 C do Presente, a coleção de 01/11. Nada de Voltéria entra, para a regressão reproduzir.<br>• Voltéria: base + **toda carta com `alternativeTo` do J.2 das duas eras** (as 9 do Presente e as 13). Motivo: a jornada de Voltéria empresta Lâmina e Nevasca (ato 2) e Brado e Lança (ato 4, toda jornada sem Provas). Só "base + as C da era" daria empréstimo > 0 em toda jornada.<br>Com a coleção completa, nenhum empréstimo acontece e o deck fixo (`deckOverride`) não muda. Não é preciso desligar empréstimo no harness. |
| B9.4 | **Políticas (PB-6, adotada em A):** o competente do Presente é `BotPolicyId.BRIDGE_7` (`Profile.BOT`) e o de Voltéria é `BotPolicyId.UTILITY_8` (`Profile.BOT_UTILITY`). `SIDEGRADE_BOT_POLICY` continua podendo forçar uma ou outra, só para diagnóstico. O relatório diz, na primeira tela, que as eras foram medidas com bots diferentes. |
| B9.5 | **Duplas.**<br>• `nov+nov` (`Profile.NOVATO` nos dois) e `bot+bot` (o competente da era): são as da §7.1 e entram no veredito.<br>• `nov+bot`, nas duas orientações, `nov(R)+bot(I)` e `bot(R)+nov(I)`: o `Scenario` solo com `forcedHumanHero`, como na Etapa 8. É o solo real, e o critério é calculado, mas **fica fora do veredito oficial** (PS-2).<br>O `NOVATO` tem de jogar cada uma das 13 (jogadas por luta > 0 no braço ALT de `nov+nov`). Se alguma virar jogada inválida, ajuste só o perfil em `src/test`, como a Etapa 2 fez com a Runa, sem mudar nenhum golden; liste o ajuste. **(Revisão GD 04/11)** O ajuste não pode mudar o que o `NOVATO` faz com as cartas do Presente: a regressão byte a byte da B9.1 é a prova. |
| B9.6 | **Crônica.** Voltéria lê a Crônica (ecos). A medição usa a **Crônica vazia**, a mesma do `nov+bot` da Etapa 8. **(Revisão GD 04/11)** É a Voltéria sem eco. Não é "quem chega pela primeira vez": quem termina o Presente normalmente já tem fatos na Crônica. A Crônica vazia só existe de fato em perfis que terminaram o Presente antes dela. Os ecos de hoje mudam opções de rota e cenas, não os números das lutas (ver "Pontos de encaixe"). Como **sensibilidade, só relatório**, a célula `chefe` de `bot+bot` roda também com cada uma das 3 Crônicas de `volteriaGoldenChronicles()`. Se o veredito de alguma carta mudar com a Crônica, o relatório diz. |
| B9.7 | **Amostra e estatística.**<br>• Diferenças pareadas por semente (ALT − BASE), mediana interpolada e média de turnos.<br>• IC95 por bootstrap pareado, o mesmo do Presente (2.000 reamostras, `Random(20261101)`); derrota por braço com IC de Wilson.<br>• **Pelo menos 1.000 pares em cada célula** (perfil × dupla) de Voltéria, o critério da Etapa 8. As lutas de rota dividem as jornadas, então aumente as sementes até a menor célula de rota passar de 1.000, e relate o N de cada célula.<br>• O Presente fica com 1.000 + 1.000 sementes, para reproduzir 01/11 (B9.1).<br>• Uma célula cuja derrota no braço BASE é < 2% é marcada "sem poder de medida" para derrota (regra da Etapa 8). Ela continua contando no critério, como no Presente, e a marca aparece na tabela.<br>• Meça e relate o tempo de cada rodada. |
| B9.8 | **Métricas por célula** (as da §7.1 e as do Presente):<br>• mediana e média de turnos;<br>• Vida perdida (%);<br>• derrota na 1ª tentativa;<br>• primeiro Supremo (U) e % de lutas com U;<br>• Ressonância;<br>• jogadas por luta de cada carta do deck ("uso real da carta pelo bot").<br>**Novas, só relatório:**<br>• quedas por luta (herói Caído), separadas por herói;<br>• na Sentença, a fração de marcas perdidas (definição da etapa-8-medicao §1), nos dois braços em que ela existe;<br>• no Canhão, a fração das jogadas em Ouro (P12, "carregar é fundir");<br>• na Alvorada, a % com Sincronia (definição da etapa-8-medicao §1, para comparar com 73,4% e 57,8%), **em todas as duplas, inclusive `nov+nov`** (Revisão GD 04/11: o `NOVATO` mira sempre a esquerda, então essa dupla é o caso "sempre o mesmo alvo" por construção). |
| B9.9 | **Critérios (vigentes, D1-A).** São os de `SidegradeParity`, exatamente como lidos em `sidegrade-presente.md` §1:<br>(1) **sem dominância**: C não é melhor que A além da tolerância nos 4 perfis de uma mesma dupla;<br>(2) **tolerância** bilateral em todas as células das duplas do veredito: \|Δ mediana\| ≤ 0,5 turno e \|Δ derrota\| ≤ 3 pp;<br>(3) \|Δ derrota `nov+nov` na 1ª tentativa do chefe (Aurora)\| ≤ 5 pp.<br>Decide a estimativa pontual, e "IC cruza" marca as decisões frágeis. Os mesmos dados também saem julgados pelas alternativas da D1 (tabela "D1" abaixo), lado a lado.<br>**(Revisão GD 04/11) Leitura do (3).** A §7.1 diz "nenhum **par** de cartas novas"; o contrato da Etapa 2 (Passo 4) diz "nenhuma **carta** nova". Esta etapa segue a Etapa 2: par = C contra o seu A. A outra leitura (duas cartas novas juntas no mesmo deck) não é medida aqui. Fica como pergunta ao autor, sem bloquear.<br>**(Revisão GD 04/11) Marcas só de relatório, que não mudam o veredito (B):**<br>• **"pouco uso":** numa dupla do veredito, a média dos 4 perfis de (jogadas por luta de C no ALT) ÷ (jogadas por luta de A no BASE) fica abaixo de 0,5. Uma carta pouco jogada passa na paridade sem ter sido testada (a "uso real da carta pelo bot" da §7.1).<br>• **"condicionado ao bot":** o critério que decide, a favor ou contra, só sai do limite (ou só fica dentro dele por ≤ 0,1 turno ou ≤ 1 pp) em células de dupla com bot, e a carta é tocada por um defeito aberto do bot: Sentença (P18); Ignição Compartilhada e Fio Condutor, cujo A é o Elo (P16: a utilidade não dá valor à promoção nem à fusão); Alvorada (P19); com o humano em `nov+bot`, também as cartas que o humano pede para promover (P17). A marca cita a pendência. |
| B9.10 | **Alvorada e P19.** O par Alvorada × Ponte Flamejante roda nas duplas com bot (`bot+bot` e `nov+bot`), **nos dois braços**, em duas configurações do bot:<br>(i) o catálogo de produção (`catalogo-2`);<br>(ii) **(g) = (h) = 0**.<br>Diagnóstico B, também nos dois braços: (iii) (g) = (h) = 0 **e** `HYSTERESIS_MARGIN` = 0, porque a chave de desempate do quase-empate (B8.6(3)) ainda prefere "mais ações no mesmo alvo" mesmo com (g) = 0; (iv) o `bridge-7`, só como referência.<br>`nov+nov` não depende do bot e não muda.<br>**Para cada configuração, relate:** a % de Alvoradas com Sincronia, as jogadas e envios por luta, os três critérios e a % de lutas com um único inimigo vivo no turno da jogada (a B8.4 só busca Sincronia nesse caso).<br>**Veredito da Alvorada (PS-3, padrão A):** passa só se passar em (i) **e** em (ii). É a leitura de "a Sincronia não pode tornar obrigatório o 'sempre o mesmo alvo'": a carta tem de valer o preço com um bot que não dá valor próprio à Sincronia nem ao foco, e não pode dominar com o bot real.<br>Os perfis da variante só existem em `src/test`, no fim do enum `Profile` (ex.: `BOT_UTILITY_G0H0`).<br>**(Revisão GD 04/11) Regras fechadas da P19:**<br>• **O que (ii) é.** Um bot sem valor **próprio** para o foco e a Sincronia. Ele ainda concentra golpes quando (a) e (b) mandam e no desempate do quase-empate (`UtilityBotPlanner.kt:357-366`). Não é "um bot que espalha golpes", e o relatório não o descreve assim.<br>• **Critérios em (ii) e (iii):** (1) e (2) nas células de `bot+bot`. O (3) é de `nov+nov`, não depende do bot e é o mesmo de (i). `nov+bot` em (ii) é só relatório (PS-2 A).<br>• **Validade da variante.** Compare a % com Sincronia de (ii) com a de (i), pareada (o mesmo `seedLabel` em todas as configurações do bot, para (i)–(iv) saírem pareadas entre si). Se o IC95 da diferença incluir 0, a (ii) não criou o caso que a PS-3 quer medir: o relatório diz "(ii) sem efeito", e a PS-3 A usa a (iii) no lugar da (ii). Se a (iii) também não tiver efeito, o veredito da Alvorada fica **"inconclusivo para a P19"** e vai ao autor.<br>• **Política do perfil-variante.** `Profile.botPolicy` não pode cair no padrão do bridge-7 sem dizer (`JourneyPlaytestHarness` usa `botPolicy ?: BRIDGE_7` no empréstimo pós-luta). Com a coleção completa da B9.3 não há empréstimo, mas o perfil declara a política e o harness confere. |
| B9.11 | **Casos-limite da §7.1 que existem no primeiro lote.** São medidos à parte, num braço próprio fora dos pares, com o deck montado para o combo:<br>(a) **o pico de uma ação do Canhão de Forja Ouro** com Fornalha, Fio, Estilhaçar, a bênção de dano e a Sobrecarga. O documento diz "hoje teórico em `(32+15) × 2 = 94`". **Recalcule o teórico a partir do catálogo vigente** (teto de bônus fixo `fixedBonusCap`, `shatterBonusPct`, a Sobrecarga e a bênção) e diga qual item a §7.1 chama de "Brasa 30%": não há bênção com esse nome em `JourneyPerkId`, então, se não houver correspondente, diga e meça sem ela.<br>**(Revisão GD 04/11)** Com vários modificadores, "recalcular" seria escrever de novo a fórmula de dano no harness, o que a regra de ouro 3 proíbe. O teórico sai da **função de dano do motor**: `GameEngine.previewCardHitAgainstEnemy` (`rules/GameEngine.kt:653`) num estado montado no teste, com cada modificador no máximo que a jornada permite. O relatório lista os números do catálogo ao lado, só para leitura. A "bênção de dano" é o melhor conjunto que uma jornada pode ter ao mesmo tempo entre `DANO_RHEN`, `DANO_DUPLA`, `ESTILHACAR_FORTE` e `DUPLA_GELO_E_BRASA`, pelas regras de oferta. Diga qual conjunto e por quê;<br>(b) **Estilhaçar + Canhão Ouro no mesmo alvo**, com a Sentença Prata/Ouro (o Estilhaçar chega no fim do turno) no lugar do Marcador Laser, que é de Maia e não existe no lote. **(Revisão GD 04/11)** O Estilhaçar da Sentença nasce no fim do turno e vale no **turno seguinte**: o observador acompanha o Estilhaçar pendente de um turno para o outro, o que o `LimitCase` da Runa não faz. O histograma sai **por fonte do Estilhaçar**: Sentença P/O, Prisão de Cristal Ouro (do deck-base) e Alvorada Ouro.<br>Relate: frequência, pico bruto, recebido e aplicado, e o histograma, como na §5 de `sidegrade-presente.md`. Os casos da cura (OP-5), do transbordo (OP-2) e do Enfraquecer (OP-6) **não se aplicam**: são de Teo e Maia (F nesta versão). |
| B9.12 | **Ajustes de número (T).** **Não ajuste números por conta própria** (regra da Etapa 2). Para cada técnica que falhar com a tolerância vigente:<br>• proponha o ajuste mínimo (um número, um rank) e rode-o **à parte**, com `SIDEGRADE_ADJUST`, sem gravar no catálogo;<br>• cada variante gera arquivos próprios `sidegrade-volteria-ajuste-<carta>-<rank>-<campo>-<valor>.md` (e CSVs);<br>• `Change` passa a aceitar os campos de que as 13 precisam (por exemplo `syncBonusFixed`, `bossChargeReduction`, `selfNextAttackBonusFixed`, `delayedDamage`, os de contra-ataque e de reflexão; use os nomes reais de `CardRankSpec`). Cada campo novo tem um teste: o ajuste muda só a cópia do `RulesetConfig`, e `originalValue` lê o catálogo;<br>• **(Revisão GD 04/11)** os nomes reais são `postureCounterAttack` e `veilReflectionAmount`. Os campos booleanos (`appliesStun`, `appliesShatter`, `delayedAppliesShatter`, `appliesProvoke`…) entram como 0/1;<br>• rode até achar o menor ajuste de um número que destrava, ou até mostrar que nenhum de um número destrava (aí, no máximo um par de números, como a Etapa 2 fez na Ponte de Geada);<br>• **(Revisão GD 04/11) Teto da busca.** Por carta que falhar: no máximo **6 variantes de um número** e, se nenhuma passar, **3 de dois números**. Escolha as variantes **antes** de rodar, a partir das células que falharam: o campo e o sentido que movem a métrica fora do limite, dito no relatório. Cada variante roda nas duplas do veredito, com as mesmas sementes da rodada principal. Na Alvorada, roda em (i) e (ii). Passou do teto sem destravar: o relatório diz "nenhum ajuste testado destrava" e lista o que foi rodado;<br>• todo ajuste também tem de passar no `VolteriaCardsTest`: nenhum rank dominado; o Canhão B/P continua exceção só se o autor mantiver "carregar é fundir".<br>Todos os ajustes são **T**. **Quem decide é o autor** (PS-5). |
| B9.13 | **Liberação (o que acontece com cada carta).**<br>• **Passa** nos três critérios vigentes (e, na Alvorada, pela PS-3): fica **apta à venda**. Pela PS-1 (padrão A), isso não liga a venda nesta etapa. Quando a venda for ligada, a carta entra pelo `Sku` que já existe (`card:<id>`, 40 ◆ de `CARD_PRICE`, primeira compra a `FIRST_PURCHASE_PRICE`), saindo de `unsoldAbilities` para `collectibleAbilities` do `rulesetJ2`, com um comentário do veredito no estilo da Bigorna. Nenhum `Sku` novo.<br>• **Falha:** fica em `unsoldAbilities`, com um comentário do veredito e do ajuste que destrava (estilo da Runa e da Ponte de Geada). Ela continua **emprestada** na jornada de Voltéria (D6) e jogável para quem a tiver por outra fonte. O código, os testes e os goldens ficam.<br>• Os **pacotes** e o **mundo** continuam só dado, com `onSale = false`. O relatório diz quais pacotes ficariam completos só com cartas aptas e se a Alvorada (dentro do mundo) passou.<br>• **(Revisão GD 04/11)** As marcas "condicionado ao bot" e "pouco uso" (B9.9) não mudam a aptidão. Elas vão ao lado do veredito, na tabela e no comentário do catálogo, para o autor pesar na PS-1. |
| B9.14 | **Trava de venda (teste, `src/test`).** Um teste novo (ex.: `test/shop/SidegradeSaleGateTest.kt`) guarda a tabela de veredictos como dado de teste, com a data e o arquivo de evidência. Ele falha se uma carta for vendida sem `PASSA`.<br>As únicas exceções são as já vendidas antes da regra, numa lista exata: as 5 que falham na D1 (Lâmina, Brado, Lança, Nevasca e Geada Protetora), que ficam à venda pela regra de `sidegrade-presente.md` §3 ("carta já vendida não sai") até a D1. Uma carta nova à venda sem veredito falha.<br>**(Revisão GD 04/11) O veredito vale para os números medidos.** Cada linha da tabela guarda também o ruleset (`5.0-J.2`) e um resumo (hash) dos `CardRankSpec` da carta e do seu `alternativeTo` naquele ruleset. O teste recalcula o resumo no catálogo de hoje e falha se ele mudou: um número alterado depois (PS-5 B ou outra etapa) derruba o `PASSA` até uma medição nova. A tabela registra o veredito pela D1-A. Se o autor escolher outra opção da D1, a tabela muda junto, com a data.<br>Assim, ligar a venda depois (PS-1) não fura eras §2.3 para as cartas novas. As 5 da lista de exceção continuam em choque com eras §2.3 até a D1 (ver "A D1 nesta etapa"). |
| B9.15 | **Fração grátis com as aptas (PA-1, opção A).** O `FreeFractionTest` continua como está (as asserções de hoje não mudam no caminho padrão). Ganha um caso **registrado, sem asserir**, que imprime e vai para o relatório:<br>• r(Voltéria) = P/C com C = só as aptas × `CARD_PRICE`, que é a definição de eras §2.2, "cartas compráveis";<br>• a contagem acumulada (Presente + Voltéria) com as aptas, nas duas ordens.<br>**Conta que o relatório deve mostrar:** com P(Voltéria) = 155 e 40 ◆ por carta, r fica na faixa 0,25–0,35 só com **12 ou 13** aptas (12: 155/480 = 0,323; 11: 155/440 = 0,352, fora). Se duas ou mais falharem, a fração grátis de Voltéria sai da faixa com a definição de eras §2.2, e isso vai ao autor (PS-4). **(Revisão GD 04/11)** Com o desconto da primeira compra também em Voltéria (a leitura de eras §2.2 que a P13 aponta), a conclusão não muda: 12 aptas dão 155/460 = 0,337, e 11 dão 155/420 = 0,369, fora. O relatório mostra as duas contas. Também: vender técnicas por ◆ enquanto Voltéria não paga (`payable = false`) deixa quem não paga com 2 cartas de 7 + N (só as do Presente: P = 90 compra 20 + 40). Com as 13, isso dá 2 de 20 = 0,10, fora da faixa (ver PS-1). |

## A D1 nesta etapa (o contrato não a decide)

A D1 é a tolerância da paridade (arquitetura §8, item 5). Com a tolerância vigente, 5 das 6 cartas já vendidas do Presente falham. Todas falham pela derrota `nov+nov` no Kael:
- Lâmina +13,5 pp;
- Brado +4,0 pp;
- Lança +27,2 pp;
- Nevasca +14,1 pp;
- Geada Protetora +5,1 pp.

A Lâmina falha também nos turnos (+0,53). Esta etapa **calcula os veredictos das duas eras com cada opção**, a partir das mesmas linhas de luta. Ela não muda a loja do Presente nem decide a venda de Voltéria por uma alternativa: o veredito oficial desta etapa é o da D1-A.

**(Revisão GD 04/11) A contradição que a D1 também tem de resolver.** Eras §2.3, que vale sobre os outros documentos, diz "nenhuma carta é vendida sem passar". A regra "carta já vendida não sai" é do relatório da Etapa 2 (`sidegrade-presente.md` §3, B), não do autor. Com a D1-A, as 5 cartas acima estão à venda contra eras §2.3. Cumprir eras §2.3 ao pé da letra deixaria à venda só a Corte Solar e a Bigorna: C(Presente) = 20 + 40 = 60 e r = 90/60 = 1,5, muito fora da faixa. Por isso a etapa não tira nenhuma carta da loja: seria mudança de economia sem o autor. O relatório mostra essa conta junto com as opções.

| Opção | Regra | O que a etapa entrega |
|---|---|---|
| **D1-A (vigente; veredito oficial desta etapa)** | B9.9 como está: estimativa pontual, bilateral, em todas as células de `nov+nov` e `bot+bot` | O veredito das 13 de Voltéria e a regressão do Presente (as mesmas 9 linhas de 01/11). A loja do Presente não muda |
| D1-B (mesmos limites, decididos pelo IC) | Uma célula só reprova quando o IC95 pareado **inteiro** está além do limite; IC que cruza o limite passa, com a marca "frágil". (Revisão GD 04/11) Vale para os três critérios: no (1), a célula só conta como "C melhor" se o IC inteiro estiver além do limite; no (3), só reprova se o IC inteiro passar de 5 pp | A tabela das duas eras e a lista de cartas que mudariam de veredito |
| D1-C (o novato fora da tolerância) | O critério (2) vale só nas células da dupla competente (`bot+bot`). A dupla `nov+nov` responde só ao (3), \|Δ derrota no chefe\| ≤ 5 pp, nos dois sentidos. O (1) não muda. Motivo a examinar: o `NOVATO` é um substituto heurístico que pode jogar a alternativa pior que a base | Idem. Com a PS-2 em C, também a versão em que `nov+bot` toma o lugar de `nov+nov` |
| D1-D (tolerância só contra a carta melhor) | "Pior além da tolerância" não reprova no (2); vira o aviso "troca desfavorável" no relatório. "Melhor além da tolerância" continua reprovando, e o (3) continua bilateral | Idem, com a lista das cartas que seriam vendidas como "troca desfavorável" (risco de armadilha de compra) |
| D1-E (Revisão GD 04/11; tolerância "global" como agregado) | A §7.1 escreve "tolerância **global**". Nesta leitura, o (2) vale para a média simples dos Δ das 4 células de cada dupla (turnos e derrota), não para cada célula. (1) e (3) não mudam: o chefe continua julgado sozinho pelo (3) | Idem. É outra leitura do texto vigente, não um limite novo |

**Consequência no Presente**, se o autor escolher uma alternativa que devolva cartas à loja: com uma delas de volta, C = 20 + 7 × 40 = 300 e r = 90/300 = 0,300; com as duas (Runa e Ponte de Geada), C = 340 e r = 0,265 (ROADMAP D1). A P5 (r = 0,346, colado no teto) se alivia. O relatório mostra essas contas para cada opção, e nada é aplicado.

**PB-6 continua em A.** Refazer o Presente com o bridge-8 (PB-6 B ou C) pode mudar a D1. Não é feito aqui; o relatório lembra.

## Passos (um trabalhador por passo, em sequência; bateria completa verde ao fim de cada um)

Bateria, a partir da raiz do repositório, no PowerShell:

```powershell
$env:JAVA_HOME = "$PWD\.tooling\jdk-21.0.12.1+1"; $env:ANDROID_HOME = "$PWD\.tooling\android-sdk"; $env:ANDROID_USER_HOME = "$PWD\.tooling\android-user"; $env:GRADLE_USER_HOME = "$PWD\.tooling\gradle-user"
.\android\gradlew.bat -p android :core:test :server:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --offline --no-daemon --console=plain --rerun-tasks
```

Entrada esperada (dev.8, correção pós-auditoria da Etapa 8): core 632 (4 ignorados), server 51, app 343, 0 falhas, lint 0 erros (7 avisos). Ao fim de cada passo, anote as contagens por módulo, os avisos do lint e o tempo, e confira os SHA-256 dos 15 goldens contra o arquivo de backup.

Medições opt-in (fora da bateria), por exemplo:

```powershell
$env:SIDEGRADE_PARITY = "1"; $env:SIDEGRADE_ERA = "futuro_volteria"   # SIDEGRADE_BOT_POLICY, SIDEGRADE_ADJUST e as sementes como na Etapa 2
.\android\gradlew.bat -p android :core:test --tests "*SidegradeParityHarness*" --offline --no-daemon --console=plain --rerun-tasks
```

O Gradle não reexecuta um teste só porque uma variável de ambiente mudou: use `--rerun-tasks`.

**Passo 0: preparação e revisão de game design** (antes de qualquer código).
- O orquestrador faz backup de `android/*/src`, dos 15 goldens (com `golden-sha256.txt`) e de `entregas/evidencias-0.6.0/sidegrade-*` em `.work-backups/pre-etapa9-paridade-<data>/`, e cria `.claude/roadmap-hold` com o motivo.
- Um trabalhador com o papel de `game-designer` (`.claude/agents/game-designer.md`) revisa **este contrato** contra as fontes e o código: perfis, critérios, P19, a conta da fração grátis e os PS. Os achados viram marcas "(Revisão GD dd/mm)" no próprio contrato, antes do Passo 1. Um achado que mude uma D vai ao autor.

**Passo 1: harness e costura do bot** (B9.1–B9.8, B9.10, a parte de código da B9.12, B9.14 e B9.15).
- `test/playtest/SidegradeParityHarness.kt`: era como parâmetro, perfis e pares por era, política por era, `nov+bot`, contagem de empréstimos e de quedas, as métricas novas, a variante de pesos, as saídas com nomes novos e os campos novos de `Change`. Pode virar mais de um arquivo em `test/playtest/`.
- **Costura em `core/bot/utility/` (o único código de produção desta etapa no caminho padrão):** os pesos usados por `UtilityBotPlanner` e `UtilityConsiderations` passam a vir de um parâmetro **interno** cujo padrão é `BotUtilityCatalogue::weight`. O mesmo vale para a margem de histerese, se a variante (iii) for rodada. `BotPolicies.plan`, `SOLO_DEFAULT` e o app não mudam.
- Testes novos (na bateria padrão, rápidos):
  - **pares e perfis por era:** o Presente dá exatamente os 9 pares de 01/11; Voltéria dá exatamente os 13 da B9.3; as chaves de luta da B9.2 existem;
  - **determinismo do harness:** uma rodada reduzida (1 par, poucas sementes por dupla) sai igual em 2 execuções e com 1 e com N threads;
  - **invariantes da rodada reduzida:** braços BASE de pares diferentes idênticos, 0 empréstimos (com a coleção por era da B9.3, nas duas jornadas), 0 violações;
  - **(Revisão GD 04/11) perfil-variante:** `BOT_UTILITY_G0H0` (e o da (iii), se houver) declara a política e usa os pesos do harness; com os pesos do catálogo, o mesmo perfil joga igual ao `BOT_UTILITY` numa rodada reduzida;
  - **costura dos pesos:** o padrão é igual a `BotUtilityCatalogue.weight` para as 9 considerações; uma varredura de `android/app/src` falha se achar o parâmetro novo; os 2 goldens da Etapa 8 idênticos;
  - **campos novos de `Change`** (B9.12);
  - **trava de venda** (B9.14, com os veredictos ainda vazios para Voltéria até o Passo 2: nesse intervalo, o teste confere só que nenhuma técnica de Voltéria está à venda);
  - **fração grátis com as aptas** (B9.15, registrado).
- Rode a **regressão do Presente** (B9.1) e anote o resultado.

**Passo 2: medição** (simulação, **não** partida com pessoas).
- Voltéria, os 13 pares, nas duplas da B9.5, com a amostra da B9.7 e a Crônica da B9.6.
- P19: o par da Alvorada nas configurações da B9.10.
- Casos-limite (B9.11).
- Para cada carta que falhar na D1-A: os ajustes à parte (B9.12).
- Os veredictos das duas eras pelas opções D1-B, D1-C, D1-D e D1-E, calculados dos mesmos dados (o Presente pela regressão do Passo 1).
- Preencha a tabela de veredictos da trava de venda (B9.14) com o resultado da D1-A.
- Saídas em `entregas/evidencias-0.6.0/etapa-9-medicao/`:
  - `sidegrade-volteria.md`, gerado pelo harness, no formato de `sidegrade-presente.md`, com o número do método escrito pelo código;
  - `sidegrade-volteria-paridade.csv`, `-fights.csv` e `-jogadas.csv`;
  - `alvorada-p19.csv`;
  - `casos-limite.md`;
  - `d1-alternativas.csv`;
  - `presente-bridge7/` (a regressão);
  - os arquivos de cada ajuste.

**Passo 3: liberação** (B9.13, conforme a PS-1).
- **PS-1 em A (padrão):** nenhuma carta passa para `collectibleAbilities`. Os comentários de `unsoldAbilities` no `rulesetJ2` ganham o veredito de cada técnica ("apta" ou "falhou em (n), destrava com …"). `ShopCatalogueTest` e `FreeFractionTest` passam sem edição das asserções de hoje. **Não há mudança no app**, então não há APK novo: o `assembleDebug` da bateria recompila o `0.6.0-dev.8` (versionCode 43), como na correção de 04/11 da dev.7, e o relatório diz isso. **(Revisão GD 04/11)** O APK recompilado já leva a costura dos pesos do Passo 1, inerte (o padrão é o catálogo, e os 2 goldens da Etapa 8 provam); o relatório diz isso também.
- **Só se o autor escolher a PS-1 B antes deste passo** (e, pela PS-4, com r(Voltéria) das aptas na faixa, ou seja, 12 ou 13 aptas, ou com a PS-4 já respondida):
  - as aptas entram em `collectibleAbilities`;
  - Voltéria passa a `payable = true`, o que acorda o crédito retroativo da D5;
  - os testes da loja e da fração grátis passam a asserir a venda real;
  - os goldens que mudarem são regravados com o motivo;
  - o app mostra as técnicas no mercador e na Coleção pelos caminhos da Etapa 6;
  - o APK passa a versionCode 44, `0.6.0-dev.9`, compilado e não publicado em `entregas/`.

**Passo 4: auditoria independente** (só leitura). Ela confere:
- cada item deste contrato e as regras de ouro, em especial: nada de regra de dano no harness, o bot do app intacto, a costura dos pesos invisível ao app, os 15 goldens idênticos e a evidência antiga intacta;
- que os números do relatório saem dos CSVs (amostra conferida à mão);
- que cada veredito segue a regra que diz seguir.

Ela roda os testes direcionados e uma rodada reduzida do harness, e aponta achados com gravidade. Os achados são corrigidos e a bateria roda de novo.

## Critérios de aceite (pronto quando)

- O harness mede o Presente e Voltéria, com perfis, pares, políticas e saídas por era. A regressão do Presente reproduz 01/11, ou cada diferença tem causa escrita. A evidência de 01/11 continua intacta.
- As 13 técnicas têm veredito D1-A nas duplas `nov+nov` e `bot+bot`, com N ≥ 1.000 por célula. `nov+bot` foi medido e relatado. As alternativas D1-B a D1-E foram calculadas para as duas eras.
- A P19 tem a Sincronia em % e a paridade da Alvorada nas configurações (i) e (ii), no mínimo, e o veredito pela PS-3.
- A P12 tem resposta por carta (Colmeia, Gaiola, Fio, Último Compasso e Canhão B/P), com a fração de Canhões jogados em Ouro.
- Os casos-limite (a) e (b) têm teórico pela função de dano do motor (B9.11), os números do catálogo ao lado e o pico observado.
- Cada técnica que falhou tem o menor ajuste testado à parte, ou, dentro do teto da B9.12, a lista do que foi rodado sem destravar.
- A trava de venda existe e passa. A fração grátis com as aptas está no relatório. A loja segue a PS-1.
- A bateria está verde (`--rerun-tasks`): core, server e app com 0 falhas, lint com 0 erros, e os 15 goldens com o SHA-256 de entrada (exceto mudança aprovada pelo autor, PS-1 B ou PS-5 B, com o motivo).

## Fora do escopo

- Cobrança real, preço em reais, `BillingGateway`, publicar em loja, pacote de Diamantes (F). Os pacotes e o mundo continuam só dado.
- Mudar o bot de produção: P15 (feixe sem deduplicar permutações), P16 (Centelha e fusão na utilidade), P17 (movimento grátis e pedido de promoção) e P18 (Sentença). Se um veredito depender de um desses defeitos, ele vai marcado "**condicionado ao bot**" (regra da B9.9), com a pendência citada (ex.: as marcas da Sentença perdidas pelo golpe do parceiro, P18), e a correção fica para uma etapa própria.
- Refazer o Presente com o bridge-8 (PB-6 B ou C).
- Mudar números de carta sem a PS-5 B. Mudar P(Voltéria), os valores das chaves ou o desconto da primeira compra (P13).
- Teo, Maia, Forja Relâmpago, Constelação de Corvos e os casos-limite de OP-2, OP-5 e OP-6.
- Decidir D1, D2, PA-2 ou PA-3. Esta etapa só traz os números.

## Decisões que esperam o autor

| Id | Pergunta | Opções |
|---|---|---|
| D1 | Qual tolerância de paridade vale? | Ver a seção "A D1 nesta etapa": D1-A (vigente, veredito oficial desta etapa), D1-B, D1-C, D1-D e D1-E. Nenhuma alternativa muda a loja sem o sim do autor |
| PS-1 | Ligar a venda das técnicas aptas nesta etapa? | **A (padrão):** não. A etapa entrega a lista de aptas, os comentários no catálogo e a trava de venda. Motivo: vender por ◆ com Voltéria sem pagar (`payable = false`) deixa quem não paga com 2 de 20 cartas (0,10), fora da faixa da PA-1. A venda espera a D2 e a decisão de a era pagar (D5 já pronta e dormente). **B:** ligar a venda das aptas e tornar Voltéria pagante, com o crédito retroativo da D5. (Revisão GD 04/11) Só cabe na PA-1 com 12 ou 13 aptas (B9.15); com menos, depende da PS-4. É uma mudança de economia visível: app, APK `0.6.0-dev.9` e possíveis goldens regravados. **C:** ligar a venda sem a era pagar. Não recomendado, pela conta acima |
| PS-2 | `nov+bot` (o solo real) entra no veredito? | **A (padrão):** não; ele é medido e relatado, e o veredito segue a §7.1 (`nov+nov` e `bot+bot`), como o Presente. **B:** entra nos critérios (1) e (2), como uma terceira dupla. Mais células podem reprovar mais cartas. **C:** substitui `nov+nov` (combina com a D1-C) |
| PS-3 | Como fica o veredito da Alvorada (P19)? | **A (padrão):** passa só se passar com o catálogo de produção **e** com (g) = (h) = 0. (Revisão GD 04/11) A (ii) não é o jogo de ninguém: é um teste de estresse da ideia "a carta vale sem perseguir a Sincronia". Ela só serve se baixar a Sincronia de fato; senão entra a (iii), e se nenhuma baixar, o veredito fica inconclusivo (B9.10). O `nov+nov` não cobre esse caso, porque o `NOVATO` mira sempre o mesmo alvo. **B:** vale só o catálogo de produção (o bot que o jogador tem). **C:** vale só (g) = (h) = 0 (o valor da carta sem o hábito do bot). Em qualquer opção, mudar os pesos do bot de produção é outra etapa |
| PS-4 | Se 2 ou mais técnicas falharem, r(Voltéria) com as aptas sai da faixa (11 aptas: 0,352). O que fazer? | **A (padrão):** nada muda nesta etapa. A venda já espera (PS-1 A), e o autor escolhe entre ajustar números das cartas (PS-5) e rever o orçamento. **B:** baixar P(Voltéria) para caber na faixa com as aptas, numa correção de economia própria, com teste. **C:** manter C com as 13 da era (`eraCardCost`, B5.12) mesmo vendendo menos. Contraria eras §2.2 ("cartas compráveis") |
| PS-5 | Aplicar no catálogo os ajustes que destravam? | **A (padrão):** não; eles ficam como propostas T medidas à parte, como na Etapa 2. **B:** o autor aprova ajustes durante a etapa: eles entram no `RulesetCatalogue` com comentário; a técnica é medida de novo; `VolteriaCardsTest` passa; os goldens que mudarem (`journey-volteria-*`, as linhas J.2 de `card-ops-5.0.txt`, talvez `narrator-decisions`) são regravados com o motivo, e as linhas existentes de `card-ops` só mudam com esse sim. O Canhão B/P: manter a exceção "carregar é fundir" (A) ou tratá-lo como as outras (B) |

## Entrega

1. O código e os testes acima, com a bateria verde (`--rerun-tasks`): core, server e app com 0 falhas e lint com 0 erros; os 15 goldens com o SHA-256 de entrada (exceto PS-1 B ou PS-5 B, com o motivo).
2. `entregas/evidencias-0.6.0/etapa-9-relatorio.md`, com:
   1. como a etapa foi feita (passos, trabalhadores, backup);
   2. a revisão de game design e o que mudou no contrato;
   3. os arquivos;
   4. o método por era: jornada, perfis, pares, políticas (PB-6: as eras com bots diferentes, dito no topo), duplas, Crônica, sementes, N por célula e estatística;
   5. a regressão do Presente com o bridge-7 contra 01/11;
   6. a linha de base de Voltéria (braço BASE por dupla e perfil, com "sem poder de medida" onde couber);
   7. o veredito das 13 pela D1-A, com o critério que falhou e o IC;
   8. as alternativas D1-B a D1-E para as duas eras, com as contas de C e r de cada uma;
   9. a tabela completa (13 pares × 5 perfis × 4 duplas) e as jogadas por luta;
   10. a P19: a Sincronia % e a paridade da Alvorada em (i), (ii) e nos diagnósticos (iii) e (iv), e o veredito pela PS-3;
   11. a P12, carta a carta;
   12. os casos-limite;
   13. os ajustes rodados à parte (tabela no formato da §7 de `sidegrade-presente.md`);
   14. a liberação: as aptas, o que a PS-1 fez, a trava de venda, a fração grátis com as aptas (r e contagem acumulada), os pacotes completos e a Alvorada no mundo;
   15. o SHA-256 dos goldens antes e depois;
   16. os comandos, tempos, contagens da bateria e o APK (novo ou recompilado, com o versionName);
   17. o que foi ou não verificado em aparelho (nada nesta etapa é obrigatório em aparelho; diga exatamente o que houve);
   18. a auditoria;
   19. as decisões do autor (D1 e PS-1 a PS-5), cada uma com os números que a informam;
   20. o que ficou de fora e os veredictos "condicionados ao bot".
3. `docs/ROADMAP.md`: a linha da Etapa 9, a P12 e a P19 fechadas ou o que restar delas, as pendências novas, a D1 com os números novos, as decisões PS-1 a PS-5 e a "Última atualização". (Revisão GD 04/11) Na linha da Etapa 9, troque `SidegradeParityHarness.competentPolicy` pelo nome real, `SidegradeParity.Settings.competentPolicy`. O relatório da Etapa 8 é evidência datada e não é editado.
4. O mapa Floorplan:
   - `.\scripts\floorplan.ps1 refresh`;
   - `describe` dos arquivos novos ou marcados, em português, para leitor não técnico;
   - `android/floorplan/recent-work.json` reescrito só com esta etapa;
   - `build`.

   Depois apague `.claude/roadmap-hold`.
5. O README: o changelog do `0.6.0-dev.9`, **só se** houver APK novo (PS-1 B). Sem APK novo, o README não muda.

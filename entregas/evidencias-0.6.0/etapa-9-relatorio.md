# Etapa 9 da 0.6.0: relatório final

05/11/2026. Contrato: [etapa-9-paridade-das-alternativas.md](../../docs/prompts-0.6.0/etapa-9-paridade-das-alternativas.md). Medição: a pasta [etapa-9-medicao/](etapa-9-medicao/), com o arquivo principal [sidegrade-volteria.md](etapa-9-medicao/sidegrade-volteria.md).

**O que a etapa mediu.** Cada uma das 13 técnicas de Voltéria foi medida contra a carta que ela substitui no deck (`alternativeTo`). É a paridade de sidegrade de cartas-mundos §7.1, obrigatória antes de vender. A medição é por **simulação**: jornadas completas de Voltéria pelo motor de produção, jogadas por bots e pelo substituto heurístico `NOVATO`. Também foram medidos a Alvorada com os pesos (g) e (h) do bot em 0 (P19), os números da B5.2a e o Canhão (P12), os casos-limite do Canhão Ouro e os ajustes de número, rodados à parte. Os veredictos das duas eras saíram também pelas alternativas D1-B a D1-E.

**As eras foram medidas com bots diferentes (PB-6, adotada em A).** O Presente usa o `bridge-7-elo-janela`, e é a mesma rodada de 01/11, reproduzida byte a byte. Voltéria usa o `bridge-8-utilidade`, o bot do solo de hoje.

**Resultado.**
- Pela tolerância vigente (D1-A), **4 das 13 técnicas estão aptas**: Fornalha Azul, Último Compasso, Fio Condutor e Ignição Compartilhada.
- As outras 9 falham na primeira tentativa de `nov+nov` contra a Aurora: 8 delas pela derrota; a Queda da Bigorna pelos turnos dessa mesma luta (−0,71 turno, com a derrota dentro do limite).
- Pela PS-1 A, **nenhuma vai à venda**. Os comentários do catálogo ganharam o veredito, e só isso mudou no código de produção nesta passagem.
- Com 4 aptas, a fração grátis de Voltéria fica muito fora da faixa: r = 155/160 = 0,969.

**Nada foi testado em aparelho.** Nenhum APK novo foi gerado: a bateria final recompilou o `0.6.0-dev.8` (versionCode 43; SHA-256 em §16), sem instalar. Bateria final: core 665 (6 ignorados), server 51, app 343, 0 falhas, lint 0 erros e 7 avisos, 15 goldens idênticos. Auditoria independente: nenhum achado alto, 3 médios e 12 baixos, corrigidos ou registrados em §18.

## 1. Como a etapa foi feita

| Passo | Quem | Resultado |
|---|---|---|
| Passo 0, preparação | orquestrador | Backup de `android/*/src`, dos 15 goldens (com `golden-sha256.txt`) e de `entregas/evidencias-0.6.0/sidegrade-*` em `.work-backups/pre-etapa9-paridade-20261104/`. Criou `.claude/roadmap-hold` ("Etapa 9 da 0.6.0 (paridade das alternativas) em curso desde 04/11/2026") |
| Passo 0, revisão de game design | trabalhador `game-designer` | Revisão do contrato em 04/11/2026: **2 achados altos e 10 médios**, corrigidos no texto (§2) |
| Passo 1, harness e costura | trabalhador de código | `SidegradeParityHarness` por era, `nov+bot`, contagem de empréstimos e quedas, métricas novas, variantes do bot, campos novos de `Change`, trava de venda e fração grátis registrada. A costura dos pesos do bot (`UtilityWeights`, `internal`, padrão = catálogo). Regressão do Presente **idêntica byte a byte** à de 01/11. Bateria: core 655 (4 ignorados), server 51, app 343, lint 0 erros e 7 avisos |
| Passo 2, medição (simulação) | trabalhador de código | 3.000 sementes por braço e por dupla, com N mínimo de 1.441 por célula. A 1ª tentativa morreu por `OutOfMemoryError` depois de 1 h 53 min. A rodada que valeu usou `SIDEGRADE_HEAP=8g` (desvio do build, §16). P19, casos-limite, sensibilidade à Crônica, 75 ajustes à parte, D1-B a D1-E e a tabela da trava preenchida. Bateria: core 662 (6 ignorados), server 51, app 343, 0 falhas, lint 0 erros e 7 avisos. Goldens idênticos |
| Passo 3, liberação (PS-1 A) | trabalhador de código | **Só comentários** em `RulesetCatalogue.rulesetJ2`: o veredito D1-A de cada técnica de Voltéria em `unsoldAbilities`. Nenhum valor, lista ou ordem mudou. `:core:test` verde e goldens idênticos (§15, §16). Este relatório |
| Passo 4, auditoria independente | trabalhador só de leitura | **Nenhum achado alto, 3 médios e 12 baixos** (§18). Recomputou 15 números do relatório contra os CSVs: 14 bateram; a faixa de ações recusadas em `nov+bot` não (M2) |
| Passo 5, correções e fechamento | trabalhador de código | Correções M1–M3, B1–B7 e B10 (§18): texto deste relatório, comentários e código de teste; nenhum número do catálogo, bot de produção, app ou servidor mudou, e nenhuma evidência foi regravada. Bateria final, goldens, APK recompilado (§15, §16) e mapa Floorplan |

## 2. Revisão de game design e o que mudou no contrato

A revisão foi feita em 04/11/2026, antes de qualquer código, contra as fontes e o código. Ela deixou **2 achados altos e 10 médios** corrigidos no próprio contrato. O texto tem 29 linhas com a marca "Revisão GD 04/11" (32 ocorrências, porque algumas linhas têm mais de uma). O que mudou no contrato:
- **Coleção por era (B9.3).** A jornada de Voltéria empresta Lâmina e Nevasca (ato 2) e Brado e Lança (ato 4). Com "base + as C da era", haveria empréstimo em toda jornada. A coleção de Voltéria passou a ser a base mais as 22 cartas com `alternativeTo` das duas eras.
- **Regressão do Presente verificável (B9.1).** O `sidegrade-paridade.csv` tem de sair byte a byte igual ao de 01/11, sem Provas e com a coleção de 01/11.
- **Provas e Crônica (B9.2, B9.6).** As duas eras rodam sem Provas, então `executor` e `aurora` saem em toda jornada. A Crônica vazia é "a Voltéria sem eco", não "quem chega pela primeira vez". As 3 Crônicas golden entram como sensibilidade.
- **P19 (B9.10).**
  - (ii) é um bot sem valor **próprio** para o foco e a Sincronia, não um bot que espalha golpes.
  - Entrou o diagnóstico (iii), com a margem de histerese também em 0.
  - Entrou a regra de validade da variante: se (ii) não baixar a Sincronia, usa-se a (iii); se nenhuma baixar, o veredito fica "inconclusivo".
  - O perfil-variante declara a sua política.
- **`NOVATO`.** Ele mira sempre o inimigo da esquerda, então `nov+nov` é o caso "sempre o mesmo alvo" por construção. A Sincronia da Alvorada é medida também nessa dupla.
- **Casos-limite (B9.11).**
  - O teórico sai da função de dano do motor (`previewCardHitAgainstEnemy`), não de uma conta no harness.
  - O "Brasa 30%" da §7.1 não existe em `JourneyPerkId`.
  - O Estilhaçar da Sentença vale no turno seguinte e precisa de observador próprio.
- **Ajustes (B9.12).** Teto de 6 variantes de um número e 3 de dois por carta. Nomes reais dos campos (`postureCounterAttack`, `veilReflectionAmount`) e booleanos como 0/1.
- **Trava de venda (B9.14).** O veredito vale para os números medidos (resumo dos `CardRankSpec` da carta e do seu A).
- **Fração grátis (B9.15).** A conta de 12 e de 11 aptas, com e sem o desconto da primeira compra.
- **Critérios.**
  - Leitura do (3) como "par = C contra o seu A".
  - Marcas só de relatório: "pouco uso" e "condicionado ao bot".
  - D1-E nova, a tolerância "global".
  - A contradição entre eras §2.3 e "carta já vendida não sai".
- **Regra de ouro 1.** A PS-1 B também muda a economia e pode mudar goldens.
- **Divergências que a etapa só registra.**
  - A Gaiola é OP-4 "(O)" em cartas-mundos §4.4, mas tem corte de Carga desde o Bronze no código.
  - O desempate do bot também foca.

## 3. Arquivos

**Código de teste** (`android/core/src/test/kotlin/br/com/ressonancia/core/`):
- `playtest/SidegradeParityHarness.kt`: o harness por era (opt-in `SIDEGRADE_PARITY=1`, `SIDEGRADE_ERA`, `SIDEGRADE_P19`, `SIDEGRADE_ADJUST`), as duplas, a contagem de empréstimos, de quedas e de ações recusadas, e as variantes do bot.
- `playtest/SidegradeParityEvidence.kt`: a escrita das evidências com nomes novos. Ela recusa a pasta da evidência de 01/11.
- `playtest/CardSpecFields.kt`: os campos de `CardRankSpec` que `Change` aceita, com o resumo dos números.
- `playtest/SidegradeLimitCases.kt`: os casos-limite (`SIDEGRADE_LIMIT=1`).
- `playtest/SidegradeD1.kt` e `SidegradeD1Test.kt`: as opções D1-A a D1-E calculadas das linhas de célula (`SIDEGRADE_D1=1`). A marca "frágil" diz qual critério é frágil, (2) ou (3) (auditoria B6).
- `playtest/SidegradeParityStructureTest.kt`: pares e perfis por era.
- `playtest/SidegradeParityReducedRunTest.kt`: o determinismo e as invariantes numa rodada reduzida, e o controle positivo do contador de empréstimos (auditoria B10).
- `playtest/SidegradeAdjustmentFieldsTest.kt`: os campos novos de `Change`. A reflexão sobre `CardRankSpec` está em `everyNumericFieldOfCardRankSpecIsAdjustable` (o KDoc de `CardSpecFields.kt` citava um `CardSpecFieldsTest` que não existe; corrigido, auditoria B3).
- `playtest/PlayerProfiles.kt`: os perfis-variante no fim do enum, para não mover ordinais: `BOT_UTILITY_G0H0` (ii), `BOT_UTILITY_G0H0M0` (iii) e `BOT_UTILITY_CAT`, o controle da costura (os pesos do catálogo pelo mesmo caminho das variantes; tem de jogar igual ao `BOT_UTILITY`, conferido em `SidegradeParityStructureTest`); e `UtilityWeightVariants`, onde mora o 0 das variantes. **Nenhum ajuste do `NOVATO` foi necessário nesta etapa:** a regra da Inspiração que mira inimigo é da Etapa 2 (auditoria B1).
- `bot/utility/UtilityWeightsSeamTest.kt`: a costura dos pesos (padrão = catálogo, invisível ao app).
- `shop/SidegradeVerdicts.kt`: a tabela de veredictos, como dado de teste.
- `shop/SidegradeSaleGateTest.kt`: a trava de venda, sobre os `CardGrant` de todo `Sku` com `onSale` (carta, pacote e mundo; auditoria B4).
- `shop/FreeFractionTest.kt`: ganhou o caso registrado da B9.15.

**Produção** (`android/core/src/main/kotlin/br/com/ressonancia/core/`):
- `bot/utility/UtilityWeights.kt` (novo, `internal`) e a costura em `UtilityBotPlanner.kt` e `UtilityConsiderations.kt`. O padrão é o `BotUtilityCatalogue`. No Passo 5, `UtilityBotPlanner.kt` ganhou só um comentário: `PlanSummary.weighted` usa sempre os pesos do catálogo, é diagnóstico e é inerte no app (auditoria B7).
- `content/RulesetCatalogue.kt`: só comentários no `rulesetJ2` (Passo 3; no Passo 5, "menor ajuste **testado**" e "8 das 9", auditoria M3 e B2).

**Build:** `android/core/build.gradle.kts` ganhou `SIDEGRADE_HEAP`, opt-in (§16).

**Evidência** (`entregas/evidencias-0.6.0/etapa-9-medicao/`, cerca de 390 MB):
- `sidegrade-volteria.md` e os CSVs `-paridade`, `-fights` (101 MB), `-jogadas` e `-metricas`. É a rodada principal.
- `alvorada-p19.md` e `.csv`: P19.
- `casos-limite.md`.
- `d1-alternativas.md` e `.csv`.
- `sidegrade-volteria-ajustes.md`: o índice dos 75 ajustes. Cada ajuste tem `.md` e CSVs próprios; os `-fights` dos ajustes somam cerca de 260 MB.
- `sidegrade-volteria-cronica-*.md` e CSVs: a sensibilidade à Crônica.
- `presente-bridge7/`: a regressão do Presente. `sidegrade-paridade.csv`, `-fights.csv` e `-jogadas.csv` são os que se comparam byte a byte com 01/11 (§5); `sidegrade-presente.md` é o texto da rodada; `sidegrade-metricas.csv` é novo (as métricas da Etapa 9 no Presente) e não tem par em 01/11.

A evidência de 01/11 (`entregas/evidencias-0.6.0/sidegrade-*`) continua intacta.

## 4. Método por era

| | Presente (regressão) | Voltéria |
|---|---|---|
| Jornada | `JourneyCatalogue.world1`, sem Provas | `JourneyCatalogue.volteria`, sem Provas, com a Sobrecarga e os modificadores da era |
| Perfis do critério (1ª tentativa) | `rastros`, `caravana`, `sentinela`, `kael` | Guarda alta = `sinal` (ato 1); matilha = `bonde` (ato 2); elite = `executor` (ato 4); chefe com Carga = `aurora` (ato 5) |
| 5º perfil, só relatório | — | `mercado` (2 drones, ato 1) |
| Pares | os 9 de 01/11 | os 13, cada um contra o seu `alternativeTo` (B9.3) |
| Coleção (igual em todos os braços) | base + as 9 C do Presente | base + as 22 C das duas eras |
| Bot competente (PB-6 A) | `bridge-7` (`Profile.BOT`) | `bridge-8` (`Profile.BOT_UTILITY`) |
| Duplas | `nov+nov` e `bot+bot` | `nov+nov` e `bot+bot` (veredito); `nov(R)+bot(I)` e `bot(R)+nov(I)` (o solo real, só relatório, PS-2 A) |
| Crônica | — | vazia. A sensibilidade, com as 3 golden, foi rodada só em `bot+bot` |
| Sementes | 1.000 + 1.000 | 3.000 por braço e por dupla, a partir de 1, rótulo `etapa9/volteria/<dupla>` |
| Total | 36.000 jornadas, 90.774 lutas, 59 s | 312.000 jornadas, 1.089.816 lutas, 904 s com 12 threads |

- **N por célula de Voltéria:** 3.000 em `elite` e `chefe` (toda jornada passa por elas). Nas lutas de rota fica entre **1.441** (`bot+bot`, matilha) e 1.536, acima dos 1.000 da B9.7.
- **Invariantes:** 0 empréstimos nos braços, 0 braços BASE diferentes entre pares e 0 violações de invariante.
- **Estatística:**
  - diferenças pareadas por semente (ALT − BASE), com a mediana interpolada e a média de turnos;
  - IC95 por bootstrap pareado (2.000 reamostras, `Random(20261101)`);
  - derrota por braço com IC de Wilson;
  - célula com derrota BASE < 2% marcada "sem poder de medida" (ela continua no critério).
- **`NOVATO` (B9.5): nenhum ajuste foi necessário nesta etapa.** A regra que ele usa para as cartas novas é da Etapa 2 (a da Runa): a Inspiração que mira inimigo entra no último recurso do novato, no lugar do Elo Bronze, no alvo da esquerda. O diff de `PlayerProfiles.kt` contra o backup só tem os perfis-variante do bot. O `.md` já gravado de cada rodada (§1 de `sidegrade-volteria.md` e dos demais) traz a frase antiga, "Perfil NOVATO e cartas novas…", que dava a regra como da etapa. O texto gerado pelo código foi corrigido no Passo 5 (`SidegradeParityEvidence.kt`), mas a evidência não foi regravada: a frase nova só sai numa rodada nova.
- **Variáveis exatas de cada medição:** §16.

## 5. Regressão do Presente com o bridge-7 contra 01/11

A rodada do Presente da Etapa 9 tem as mesmas condições de 01/11: bridge-7, 1.000 + 1.000 sementes, os 9 pares, a coleção de 01/11 e sem Provas. Os três CSVs saíram **byte a byte iguais** aos de 01/11:
- `presente-bridge7/sidegrade-paridade.csv` = `sidegrade-paridade.csv` (SHA-256 `53065964…b4be0f` nos dois);
- `-fights.csv` e `-jogadas.csv` também iguais (conferido com `cmp`).

Não houve diferença a explicar. Veredito D1-A do Presente (o mesmo de 01/11):

| Carta | à venda no J.2 | D1-A | Por quê (`presente-bridge7/sidegrade-presente.md` §3) |
|---|---|---|---|
| Corte Solar | sim | PASSA | — |
| Lâmina Ascendente | sim | FALHA | (2) e (3): Kael `nov+nov` +13,5 pp [11,2; 15,8]; turnos +0,53 |
| Brado Rubro | sim | FALHA | (2): Kael `nov+nov` +4,0 pp [2,0; 6,1] |
| Lança de Cristal | sim | FALHA | (2) e (3): +27,2 pp [24,4; 30,1] |
| Nevasca Fina | sim | FALHA | (2) e (3): +14,1 pp [11,8; 16,5] |
| Geada Protetora | sim | FALHA | (2) e (3): +5,1 pp [2,8; 7,3] |
| Bigorna Firme | sim | PASSA | — |
| Runa da Fissura | não | FALHA | (2) e (3): +9,8 pp [7,5; 12,1] |
| Ponte de Geada | não | FALHA | (2): turnos no Kael +0,82 (`nov+nov`) e fora também em `bot+bot`; derrota −5,0 pp |

## 6. Linha de base de Voltéria (braço BASE)

Os braços BASE são idênticos em todos os pares (`sidegrade-volteria.md` §2).

| Dupla | Perfil | N | Turnos (média / mediana interp.) | Derrota 1ª [IC95 Wilson] | Vida perdida % | Sem poder de medida (derrota)? |
|---|---|---|---|---|---|---|
| nov+nov | guarda alta | 1.501 | 3,60 / 3,66 | 0,0% [0,0; 0,3] | 10,8 | SIM |
| nov+nov | matilha | 1.493 | 4,59 / 4,66 | 0,0% [0,0; 0,3] | 25,2 | SIM |
| nov+nov | elite | 3.000 | 5,17 / 5,13 | 0,4% [0,2; 0,7] | 43,6 | SIM |
| nov+nov | **chefe** | 3.000 | 7,58 / 7,71 | **25,7% [24,2; 27,3]** | 35,6 | **não** |
| nov+nov | mercado (rel.) | 1.499 | 3,48 / 3,47 | 0,0% [0,0; 0,3] | 14,4 | SIM |
| bot+bot | guarda alta | 1.536 | 3,08 / 3,05 | 0,0% [0,0; 0,2] | 2,7 | SIM |
| bot+bot | matilha | 1.441 | 3,69 / 3,73 | 0,0% [0,0; 0,3] | 9,8 | SIM |
| bot+bot | elite | 3.000 | 4,55 / 4,59 | 0,0% [0,0; 0,1] | 15,6 | SIM |
| bot+bot | chefe | 3.000 | 5,99 / 5,98 | 0,0% [0,0; 0,1] | 13,0 | SIM |
| bot+bot | mercado (rel.) | 1.464 | 2,95 / 2,97 | 0,0% [0,0; 0,3] | 6,2 | SIM |
| nov(R)+bot(I) | guarda alta / matilha / elite / chefe | 1.522 / 1.478 / 3.000 / 3.000 | 3,44 / 4,46 / 4,98 / 7,65 (mediana) | 0,0 / 0,0 / 0,1 / 0,4% | 10,5 / 18,8 / 34,0 / 21,9 | SIM em todas |
| bot(R)+nov(I) | guarda alta / matilha / elite / chefe | 1.483 / 1.504 / 3.000 / 3.000 | 3,02 / 3,85 / 4,41 / 6,45 (mediana) | 0,0 / 0,0 / 0,0 / 0,2% | 8,3 / 15,4 / 26,6 / 21,6 | SIM em todas |

**Das 20 células medidas, só uma tem poder de medida para derrota:** a Aurora em `nov+nov` (§19, achado 1).

## 7. Veredito das 13 pela D1-A

Critérios (`SidegradeParity`, como lidos em `sidegrade-presente.md` §1):
1. sem dominância nos 4 perfis de uma dupla;
2. |Δ mediana| ≤ 0,5 turno e |Δ derrota| ≤ 3 pp em todas as células de `nov+nov` e `bot+bot`;
3. |Δ derrota `nov+nov` na Aurora| ≤ 5 pp.

Decide a estimativa pontual. Os ICs são os do bootstrap pareado.

| Carta C | contra A | (1) | (2) | (3) | Veredito | Célula que decide [IC95] | Marcas (B9.9) |
|---|---|---|---|---|---|---|---|
| Canhão de Forja | Impacto do Alvorecer | PASSA | FALHA | FALHA | **FALHA** | Aurora nov+nov: derrota +12,1 pp [10,2; 14,1] | — |
| Núcleo Giratório | Impacto do Alvorecer | PASSA | FALHA | FALHA | **FALHA** | Aurora nov+nov: +15,2 pp [13,3; 17,1] | — |
| Queda da Bigorna | Investida Rubra | PASSA | FALHA | PASSA | **FALHA** | Aurora nov+nov: mediana −0,71 turno [−0,75; −0,66] (C melhor); derrota +1,2 pp [−0,5; 3,0] | — |
| Martelo do Colosso | Investida Rubra | PASSA | FALHA | FALHA | **FALHA** | Aurora nov+nov: +5,1 pp [3,6; 6,8] | frágil só no (3); o (2) falha com o IC inteiro fora |
| Fornalha Azul | Postura do Leão | PASSA | PASSA | PASSA | **PASSA (apta)** | pior: matilha bot+bot +0,14 turno; Aurora nov+nov +1,3 pp [0,7; 1,8] | pouco uso (bot+bot 0,34) |
| Último Compasso | Postura do Leão | PASSA | PASSA | PASSA | **PASSA (apta)** | pior: matilha bot+bot −0,20 turno; Aurora nov+nov +1,2 pp [0,6; 1,8] | — |
| Gaiola de Prismas | Prisão de Cristal | PASSA | FALHA | FALHA | **FALHA** | Aurora nov+nov: −19,5 pp [−21,1; −17,9] (C melhor) e +0,74 turno [0,69; 0,79] | — |
| Fio Condutor | Elo de Inspiração | PASSA | PASSA | PASSA | **PASSA (apta)** | pior: elite bot+bot −0,30 turno; Aurora nov+nov −0,1 pp [−0,7; 0,4] | — |
| Ignição Compartilhada | Elo de Inspiração | PASSA | PASSA | PASSA | **PASSA (apta)** | pior: Aurora bot+bot +0,21 turno; Aurora nov+nov +1,1 pp [0,6; 1,6] | — |
| Colmeia de Luz | Véu Espelhado | PASSA | FALHA | FALHA | **FALHA** | Aurora nov+nov: −5,5 pp [−6,7; −4,4] (C melhor) | frágil só no (3); o (2) falha com o IC inteiro fora |
| Espelho Reverso | Véu Espelhado | PASSA | FALHA | FALHA | **FALHA** | Aurora nov+nov: +8,4 pp [7,1; 9,6] | — |
| Alvorada Dupla | Ponte Flamejante | PASSA | FALHA | FALHA | **FALHA** (também pela PS-3 A, §10) | Aurora nov+nov: −5,6 pp [−7,4; −3,8] (C melhor) | frágil só no (3); o (2) falha com o IC inteiro fora |
| Sentença em Contagem | Prisão de Cristal | PASSA | FALHA | FALHA | **FALHA** | Aurora nov+nov: +40,4 pp [38,2; 42,6]; elite nov+nov +0,72 turno [0,69; 0,75] e +5,9 pp [5,0; 6,7] | pouco uso (nov+nov 0,04) |

- **Nenhuma carta falha em `bot+bot`.** O pior |Δ mediana| dessa dupla é 0,37 turno (Núcleo, matilha), e toda derrota de `bot+bot` é 0,0 nos dois braços.
- **Nenhuma marca "condicionado ao bot" saiu.** As células que decidem são todas de `nov+nov`, que não depende do bot (`d1-alternativas.md`).
- "Frágil" (`d1-alternativas.md`) marca a carta em que, numa célula que decide, o IC95 cruza um dos limites. Em Martelo, Colmeia e Alvorada só o (3) é frágil: o IC da Aurora `nov+nov` cruza os 5 pp, mas fica inteiro além dos 3 pp do (2), que falha sem margem. O `d1-alternativas.md` gravado diz só "frágil (IC cruza): chefe/nov+nov"; o código corrigido no Passo 5 (auditoria B6) passa a escrever o critério, "(2)" ou "(3)", mas o arquivo não foi regravado.
- No (1), "C melhor além da tolerância" aparece em 1 de 4 perfis para Queda, Colmeia e Alvorada (a Aurora `nov+nov`). Nunca nos 4.

## 8. Alternativas D1-B a D1-E, nas duas eras

Calculadas por `SidegradeD1Harness` a partir das linhas de célula já gravadas, sem luta nova (`d1-alternativas.md` e `.csv`). O veredito oficial é o da D1-A; nada disto muda a loja.
- **D1-B:** os mesmos limites, decididos pelo IC95 inteiro além deles.
- **D1-C:** o (2) só em `bot+bot`; `nov+nov` responde só ao (3).
- **D1-C/PS-2 C:** a D1-C com `nov+bot` no lugar de `nov+nov`.
- **D1-D:** só reprova a carta melhor além da tolerância; a pior vira "troca desfavorável".
- **D1-E:** o (2) aplicado à média dos Δ dos 4 perfis.

**Voltéria**

| Carta | D1-A | D1-B | D1-C | D1-C/PS-2 C | D1-D | D1-E |
|---|---|---|---|---|---|---|
| Canhão de Forja | FALHA | FALHA | FALHA | PASSA | FALHA (troca desfavorável) | FALHA |
| Núcleo Giratório | FALHA | FALHA | FALHA | PASSA | FALHA (troca desfavorável) | FALHA |
| Queda da Bigorna | FALHA | FALHA | PASSA | PASSA | FALHA | PASSA |
| Martelo do Colosso | FALHA | FALHA | FALHA | PASSA | FALHA (troca desfavorável) | FALHA |
| Fornalha Azul | PASSA | PASSA | PASSA | PASSA | PASSA | PASSA |
| Último Compasso | PASSA | PASSA | PASSA | PASSA | PASSA | PASSA |
| Gaiola de Prismas | FALHA | FALHA | FALHA | PASSA | FALHA (troca desfavorável) | FALHA |
| Fio Condutor | PASSA | PASSA | PASSA | PASSA | PASSA | PASSA |
| Ignição Compartilhada | PASSA | PASSA | PASSA | PASSA | PASSA | PASSA |
| Colmeia de Luz | FALHA | FALHA | FALHA | PASSA | FALHA | FALHA |
| Espelho Reverso | FALHA | FALHA | FALHA | PASSA | FALHA (troca desfavorável) | FALHA |
| Alvorada Dupla | FALHA | FALHA | FALHA | PASSA | FALHA | FALHA |
| Sentença em Contagem | FALHA | FALHA | FALHA | FALHA (Aurora `nov(R)+bot(I)` +17,5 pp) | FALHA (troca desfavorável) | FALHA |

| Opção | Aptas em Voltéria | C (40 ◆ cada) | r = 155/C | Com a 1ª compra a 20 |
|---|---|---|---|---|
| D1-A | 4 | 160 | 0,969 | C = 140, r = 1,107 |
| D1-B | 4 (ninguém muda) | 160 | 0,969 | 1,107 |
| D1-C | 5 (+ Queda) | 200 | 0,775 | C = 180, r = 0,861 |
| D1-C/PS-2 C | 12 (todas menos a Sentença) | 480 | **0,323** | C = 460, r = **0,337** |
| D1-D | 4 | 160 | 0,969 | 1,107 |
| D1-E | 5 (+ Queda) | 200 | 0,775 | 0,861 |

**Presente** (a regressão, bridge-7). A coluna D1-C/PS-2 C não se aplica: o Presente não tem `nov+bot`.

| Carta | D1-A | D1-B | D1-C | D1-D | D1-E |
|---|---|---|---|---|---|
| Corte Solar | PASSA | PASSA | PASSA | PASSA | PASSA |
| Lâmina Ascendente | FALHA | FALHA | FALHA | FALHA (troca desfavorável) | FALHA |
| Brado Rubro | FALHA | PASSA | PASSA | PASSA (troca desfavorável) | PASSA |
| Lança de Cristal | FALHA | FALHA | FALHA | FALHA (troca desfavorável) | FALHA |
| Nevasca Fina | FALHA | FALHA | FALHA | FALHA (troca desfavorável) | FALHA |
| Geada Protetora | FALHA | PASSA | FALHA | FALHA (troca desfavorável) | FALHA |
| Bigorna Firme | PASSA | PASSA | PASSA | PASSA | PASSA |
| Runa da Fissura | FALHA | FALHA | FALHA | FALHA (troca desfavorável) | FALHA |
| Ponte de Geada | FALHA | FALHA | FALHA | FALHA (troca desfavorável) | PASSA |

Hoje (P = 90) estão à venda as 6 cartas já vendidas mais a Bigorna: C = 260, r = 0,346.

| Opção | Aptas no Presente | Loja mantida + as que voltam | Estrita (eras §2.3: só as que passam) |
|---|---|---|---|
| D1-A | 2 (Corte Solar, Bigorna) | 7 cartas, C = 260, r = 0,346 | 2 cartas, C = 60, r = 1,500 |
| D1-B | 4 (+ Brado, Geada Protetora) | 7, C = 260, r = 0,346 | 4, C = 140, r = 0,643 |
| D1-C | 3 (+ Brado) | 7, C = 260, r = 0,346 | 3, C = 100, r = 0,900 |
| D1-D | 3 (+ Brado) | 7, C = 260, r = 0,346 | 3, C = 100, r = 0,900 |
| D1-E | 4 (+ Brado, Ponte de Geada) | **8, C = 300, r = 0,300** | 4, C = 140, r = 0,643 |

Só a D1-E devolve uma carta à loja do Presente (a Ponte de Geada), o que alivia a P5. Com as duas de volta (Runa e Ponte de Geada), C = 340 e r = 0,265, mas nenhuma opção faz isso. Em Voltéria, só a D1-C com a PS-2 C traz r para a faixa 0,25–0,35.

## 9. Tabela completa e jogadas por luta

A tabela completa (13 pares × 5 perfis × 4 duplas = 260 células) está em `sidegrade-volteria.md` §4 e em `sidegrade-volteria-paridade.csv`. Cada célula traz:
- N e a mediana BASE → ALT;
- Δ mediana e Δ média de turnos, com IC;
- derrota BASE → ALT e Δ derrota, com IC;
- Vida perdida;
- 1º Supremo e % de lutas com Supremo;
- Ressonância;
- jogadas por luta de A (BASE) e de C (ALT);
- a marca da célula.

As jogadas por luta de **todas** as cartas do deck estão no mesmo arquivo (§4, "Jogadas por luta") e em `-jogadas.csv`.

Resumo por par e dupla: o pior |Δ mediana| dos 4 perfis e o Δ derrota na Aurora [IC95] (`sidegrade-volteria-paridade.csv`).

| Par | nov+nov | bot+bot | nov(R)+bot(I) (rel.) | bot(R)+nov(I) (rel.) |
|---|---|---|---|---|
| Canhão | +0,47 t (elite); **+12,1 pp** [10,2; 14,1] | +0,32 t; 0,0 | +0,48 t; +0,6 pp | +0,30 t; +0,1 pp |
| Núcleo | +0,46 t (elite); **+15,2 pp** [13,3; 17,1] | +0,37 t; 0,0 | +0,48 t; +0,5 pp | +0,38 t; +0,2 pp |
| Queda | **−0,71 t** (chefe); +1,2 pp [−0,5; 3,0] | −0,33 t; 0,0 | −0,69 t (chefe, fora); −0,1 pp | −0,43 t; +1,8 pp |
| Martelo | −0,13 t; **+5,1 pp** [3,6; 6,8] | +0,15 t; 0,0 | −0,12 t; +0,4 pp | +0,27 t; +0,2 pp |
| Fornalha | −0,03 t; +1,3 pp | +0,14 t; 0,0 | +0,01 t; −0,1 pp | +0,10 t; +1,7 pp |
| Último Compasso | −0,03 t; +1,2 pp | −0,20 t; 0,0 | −0,03 t; 0,0 pp | −0,18 t; +1,1 pp |
| Gaiola | **+0,74 t** (chefe); **−19,5 pp** [−21,1; −17,9] | +0,25 t; 0,0 | +0,57 t (chefe, fora); −0,4 pp | +0,32 t; −0,2 pp |
| Fio | −0,01 t; −0,1 pp | −0,30 t; 0,0 | −0,20 t; −0,3 pp | −0,01 t; 0,0 pp |
| Ignição | +0,01 t; +1,1 pp | +0,21 t; 0,0 | **+0,51 t** (chefe, fora); +0,8 pp | +0,02 t; 0,0 pp |
| Colmeia | +0,08 t; **−5,5 pp** [−6,7; −4,4] | +0,03 t; 0,0 | +0,06 t; 0,0 pp | −0,01 t; −0,1 pp |
| Espelho | −0,18 t; **+8,4 pp** [7,1; 9,6] | −0,19 t; 0,0 | −0,28 t; +2,9 pp | −0,05 t; +0,1 pp |
| Alvorada | −0,27 t (matilha); **−5,6 pp** [−7,4; −3,8] | +0,07 t; 0,0 | +0,12 t; −0,3 pp | −0,05 t; −0,1 pp |
| Sentença | **+0,72 t** (elite); **+40,4 pp** [38,2; 42,6] | −0,27 t; 0,0 | −0,30 t; **+17,5 pp** [16,1; 19,0] | **+0,85 t** (chefe, fora); +0,7 pp |

**Uso real** (C no ALT ÷ A no BASE, média dos 4 perfis; `d1-alternativas.md`):

| Carta | Uso em nov+nov | Uso em bot+bot |
|---|---|---|
| Canhão | 0,58 | 0,81 |
| Núcleo | 0,72 | 0,91 |
| Queda | 1,41 | 1,04 |
| Martelo | 0,82 | 0,92 |
| Fornalha | 1,00 | **0,34** |
| Último Compasso | 0,99 | 1,09 |
| Gaiola | 0,98 | 1,06 |
| Fio | 1,01 | 1,21 |
| Ignição | 1,01 | 1,14 |
| Colmeia | 1,00 | 0,87 |
| Espelho | 0,99 | 1,70 |
| Alvorada | 0,76 | 0,94 |
| Sentença | **0,04** | 1,00 |

Em `nov+nov`, as cartas A das 4 aptas quase não são jogadas: a Postura do Leão sai 0,12–0,26 vez por luta e o Elo 0,12–0,23. A razão C/A fica em ~1, mas sobre quase nenhuma jogada (§19, achado 2).

**Métricas novas** (`sidegrade-volteria.md` §5):
- **Quedas por luta**, BASE → ALT, em `nov+nov`:
  - Sentença: Rhen 0,095 → 0,250 e Ilsa 0,106 → 0,256;
  - Gaiola: 0,095 → 0,028 e 0,106 → 0,034;
  - Canhão: 0,095 → 0,139 e 0,106 → 0,151.

  Em `bot+bot`, 0,000 em tudo.
- **Sentença, marcas perdidas:**

  | Dupla | % perdidas | Marcas |
  |---|---|---|
  | nov+nov | 11,8% | 2.013 |
  | bot+bot | 13,5% | 32.629 |
  | nov(R)+bot(I) | 9,7% | 38.331 |
  | bot(R)+nov(I) | 12,5% | 1.793 |

- **Canhão em Ouro e Alvorada com Sincronia:** §11 e §10.

**Ações recusadas pelo motor** (`base_failed_all` e `alt_failed_all` em `sidegrade-volteria-metricas.csv`, recomputadas no Passo 5; correção da auditoria M2):
- **Faixa em `nov+bot`:** no braço BASE, 209 a 696 por célula; no braço ALT, 170 a 878 nas células do critério e 162 a 367 no mercado. Por luta, 0,11 a 0,29.
- **No BASE, todas são da Ponte Flamejante:** no par da Alvorada, `base_failed_A` = `base_failed_all`, e os braços BASE são iguais em todos os pares. No ALT de cada par, fora da Alvorada, `alt_failed_C` é 0: a carta medida nunca é recusada. O CSV não grava a carta das outras recusas do ALT nem o motivo; "Ponte em trânsito" (`ORIGIN_IN_TRANSIT`) vem do diagnóstico do Passo 2, não da evidência.
- **As contagens não são parecidas nos dois braços em todos os pares.** Em `bot(R)+nov(I)`, o ALT fica entre −1% e +4% do BASE fora da Alvorada; na Alvorada, até +13% (Aurora, 644 → 726). Em `nov(R)+bot(I)`:
  - Fio Condutor: +62% na matilha, +67% na elite (519 → 868) e +54% no chefe (572 → 878); +62% no mercado e +92% na guarda alta (209 → 402);
  - Ignição Compartilhada: −26% na matilha, −28% na elite (519 → 375) e −25% no chefe (572 → 429); −28% no mercado e −19% na guarda alta;
  - Canhão, Núcleo, Queda e Martelo: −13% a −16% no chefe (572 → 483 a 499); no conjunto das células, de −17% a +5%;
  - os outros pares ficam entre −5% e +6%.
- **Ressalva para a PS-2:** a célula que derrubaria a Ignição na PS-2 B (Aurora `nov(R)+bot(I)`, +0,51 turno) tem 25% menos recusas no ALT. Parte do Δ pode vir das recusas do `NOVATO`, não da carta.
- Em `nov+nov` há de 0 a 33 recusas por célula (as da carta medida: Espelho 13 e Véu 4, na Aurora); em `bot+bot`, 0 (§19, achado 6).

**Sensibilidade à Crônica (B9.6, só `bot+bot`, 1.000 sementes por braço).**
- Na célula `chefe`, nenhuma das 13 sai de ±0,5 turno ou ±3 pp com nenhuma das 3 Crônicas golden: a derrota é 0,0 nos dois braços, e o maior |Δ mediana| é 0,38 turno (Queda).
- **Nenhum veredito muda com a Crônica.**
- A Crônica `caravana-perdida+vila-protegida+sentinela-vencida` deu CSVs **byte a byte iguais** aos da Crônica vazia: nenhum eco dela mudou essas jornadas.
- A `caravana-salva+vila-rastros` mudou só a frequência das lutas de rota (guarda alta 329 contra 496 na vazia).

## 10. P19: a Alvorada nas configurações do bot

Fonte: `alvorada-p19.md` e `.csv`. As configurações são pareadas entre si (o mesmo rótulo de sementes).
- **(ii)** é um bot sem valor **próprio** para o foco e a Sincronia. Ele ainda concentra golpes quando (a) e (b) mandam e na chave de desempate do quase-empate. Não é "um bot que espalha golpes".
- Os números da tabela somam os 4 perfis do critério. A Sincronia vem das contagens do CSV.
- "Um só inimigo vivo" é a % de jogadas da Alvorada com um único inimigo vivo no início do turno, ponderada pelas jogadas, a partir das % por célula, que já vêm arredondadas.

| Config | Alvorada c/ Sincronia, bot+bot | Δ vs (i), bot+bot [IC95] | nov(R)+bot(I) / bot(R)+nov(I) | Jogadas / envios por luta, bot+bot (ALT; BASE: Ponte) | Um só inimigo vivo, bot+bot | (1) bot+bot | (2) bot+bot | (3) nov+nov | Veredito completo |
|---|---|---|---|---|---|---|---|---|---|
| (i) catálogo (`catalogo-2`) | **64,7%** (33.864 de 52.316) | — | 61,1% / 61,1% | 5,83 / 1,21 (Ponte 6,12 / 1,13) | 66,9% | PASSA | PASSA | FALHA | FALHA |
| (ii) (g) = (h) = 0 | **60,0%** (30.348 de 50.580) | **−4,7 pp [−5,1; −4,4]** | Δ +0,1 [−0,0; 0,3] / −0,5 [−0,7; −0,3] | 5,63 / 1,27 (Ponte 5,97 / 1,20) | ≈ 66,3% | PASSA | PASSA | FALHA | FALHA |
| (iii) (ii) + margem 0 (diagnóstico) | 60,0% (30.286 de 50.453) | −4,7 pp [−5,0; −4,4] | Δ −0,0 [−0,2; 0,2] / −0,5 [−0,7; −0,3] | 5,62 / 1,28 (Ponte 5,97 / 1,20) | ≈ 66,3% | PASSA | PASSA | FALHA | FALHA |
| (iv) bridge-7 (referência) | 73,1% (38.888 de 53.225) | +8,3 pp [7,9; 8,8] | Δ +1,1 [0,7; 1,5] / +9,9 [9,6; 10,3] | 5,93 / 1,11 (Ponte 6,41 / 1,06) | ≈ 66,8% | PASSA | PASSA | FALHA | FALHA |
| `nov+nov` (não depende do bot) | 82,4% (68.685 de 83.327) | — | — | 9,26 / 0 (Ponte 12,17 / 0) | 56,4% | — | — | — | — |

- **Validade da variante:** o IC95 da diferença (ii) − (i) é [−5,1; −4,4] e exclui 0. A (ii) criou o caso que a PS-3 quer medir, e a (iii) não foi necessária. A margem de histerese 0 não muda quase nada em relação à (ii).
- **Veredito pela PS-3 A: FALHA.** A Alvorada passa nos critérios de `bot+bot` em todas as configurações. Ela falha em (i) e em (ii) pelo (2) e pelo (3) de `nov+nov`, que não dependem do bot: Aurora −5,6 pp [−7,4; −3,8], a carta melhor que a Ponte. Pela PS-3 B ou C o resultado seria o mesmo.
- **Comparação com a Etapa 8** (73,4% → 57,8% em `bot+bot`): aqui são 73,1% (bridge-7) e 64,7% (bridge-8). A queda existe, mas é menor. As medições não se comparam célula a célula: a Etapa 8 usou Provas e outra montagem de decks.
- Em `nov+nov`, o `NOVATO` mira sempre a esquerda, e a Alvorada sai com Sincronia em 82,4% das jogadas: é o caso "sempre o mesmo alvo" por construção.
- Tempos: `nov+nov` 14 s; (i) 63 s; (ii) 57 s; (iii) 57 s; (iv) 23 s.

**A P19 fica respondida.** A Sincronia com o bridge-8 é 64,7%. Sem o valor próprio do foco e da Sincronia, cai para 60,0%. A carta não passa por causa do `nov+nov`, não por causa do bot.

## 11. P12, carta a carta

Os números da B5.2a, o Canhão Bronze/Prata e a exceção "carregar é fundir".

| Carta | Veredito D1-A | O que a medição diz |
|---|---|---|
| Colmeia de Luz (B5.2a) | FALHA | Melhor que o Véu na Aurora `nov+nov` (−5,5 pp). Em `bot+bot` fica igual (≤ 0,03 turno). O menor ajuste testado que destrava: Bronze `allHeroesGuardGain` 5 → 3 (T, §13) |
| Gaiola de Prismas (B5.2a) | FALHA | O corte de Carga desde o Bronze e o Atordoar na Prata/Ouro derrubam a derrota da Aurora `nov+nov` de 25,7% para 6,2% (−19,5 pp) e alongam a luta (+0,74 turno). As quedas em `nov+nov` caem de 0,095 para 0,028 por luta (Rhen). Nenhum ajuste testado destrava. Foi medido o código (corte de Carga desde o Bronze), não a §4.4 (OP-4 "(O)") |
| Fio Condutor (B5.2a) | PASSA (apta) | Mais rápido que o Elo em `bot+bot` (−0,08 a −0,30 turno), dentro do limite. Uso 1,21 em `bot+bot` |
| Último Compasso (B5.2a) | PASSA (apta) | Δ ≤ 0,20 turno em todas as células; uso 1,09 em `bot+bot` (era 0,005 jogada por luta com o bridge-7 na Etapa 8) |
| Canhão de Forja B/P | FALHA | Pior que o Impacto na Aurora `nov+nov` (+12,1 pp). Nenhum ajuste de um número testado destrava; o par testado que destrava põe o Bronze em 12 e acaba com a exceção (§13) |

**Canhão jogado em Ouro**, a fração das jogadas (`sidegrade-volteria.md` §5): 10,6% em `nov+nov` (33.758 jogadas) e 41,8% em `bot+bot` (26.811). Em `nov(R)+bot(I)` são 10,7%, e em `bot(R)+nov(I)` 41,7%. Quem funde é o bot: o `NOVATO` joga o Canhão quase sempre em Bronze ou Prata, onde ele é dominado de propósito. Por isso "carregar é fundir" pesa contra o novato.

## 12. Casos-limite (B9.11)

Fonte: `casos-limite.md` (`SidegradeLimitCasesHarness`). O teórico sai de `GameEngine.previewCardHitAgainstEnemy`, a mesma função da resolução, num estado montado no teste. Nenhuma conta de dano foi escrita no harness.

**Números do catálogo (só leitura):**
- Canhão Ouro: `baseDamage` 32, quebra de Guarda.
- Fornalha Ouro: +8. Fio Ouro: +14.
- `fixedBonusCap` = 15 e `offensivePctCap` = 100%.
- Estilhaçar 50% (60% com `estilhacar_forte`).
- Brasa Crescente até `rhenBrasaMaxPct` = 30%.
- Sobrecarga +25%.
- Bênçãos: `dano_rhen` +25%, `dano_dupla` +20% e `dupla_gelo_e_brasa` +10%.

**O "Brasa 30%" da §7.1 é a Brasa Crescente**, a passiva de Rhen no máximo (`rhenBrasaMaxPct` = 30, 6 Centelhas ganhas na luta). Não é uma bênção. Isto corrige a nota "não existe" da revisão de game design: o item existe, só não é um `JourneyPerkId`.

**(a) Pico de uma ação do Canhão Ouro na Aurora (20 de Guarda).** Escada pela função do motor:

| Modificadores | Bruto |
|---|---|
| Base | 32 |
| + Fornalha | 40 |
| + Fio | 47 (fixo no teto 15) |
| + Estilhaçar | 70 |
| + Brasa 30% | 84 |
| + Sobrecarga | **94** (% no teto 100) |

As bênçãos não sobem o pico: Brasa + Estilhaçar + Sobrecarga já passam do teto de 100%. Sem a Brasa, o menor conjunto que chega a 94 é `dano_rhen`. As 4 bênçãos cabem na mesma jornada. O teórico do motor é **94**, igual ao "(32+15) × 2 = 94" do documento. O recebido é 94, porque a Guarda sai antes do golpe.

Observado em 3.000 jornadas por dupla, com o deck do combo, todas as lutas e tentativas, 0 empréstimos e 0 violações:

| Dupla | Canhão Ouro jogado | Pico bruto / recebido / aplicado | Golpes no teórico | Acima do teórico |
|---|---|---|---|---|
| nov+nov | 5.483 | 92 / 92 / 92 | 0 | 0 |
| bot+bot | 10.121 | 94 / 94 / 94 | 204 | **0** |

**(b) Estilhaçar + Canhão Ouro no mesmo alvo, por fonte.** O observador acompanha o Estilhaçar pendente de um turno para o outro, com 0 divergências contra o motor.

| Dupla | Fonte | Estilhaçar aplicados | Canhão Ouro com ele | Pico |
|---|---|---|---|---|
| bot+bot | Alvorada Ouro | 16.050 | 2.535 | 94 |
| bot+bot | Prisão Ouro | 8.993 | 1.186 | 94 |
| bot+bot | Sentença Ouro | 6.589 | 842 (todos no turno seguinte) | 94 |
| bot+bot | Sentença Prata | 9.105 | 951 (todos no turno seguinte) | 94 |
| nov+nov | Alvorada Ouro | 10.418 | 337 | 92 |
| nov+nov | Prisão Ouro | 6.012 | 168 | 92 (aplicado 80) |
| nov+nov | Sentença Ouro | 315 | 16 | 64 |
| nov+nov | Sentença Prata | 887 | 43 | 64 |

Os histogramas completos estão no arquivo. **Nenhum golpe passou do teórico.** Os casos OP-2, OP-5 e OP-6 não se aplicam (Teo e Maia, F). A rodada levou 27 s, com 6.000 jornadas.

## 13. Ajustes rodados à parte (B9.12, todos T)

75 arquivos de ajuste, rodados com `SIDEGRADE_ADJUST` nas duplas do veredito, com as mesmas sementes da rodada principal (variáveis exatas em §16). Nada foi gravado no catálogo.
- **O que são os 75:** 69 variantes (54 de um número, 6 em cada uma das 9 cartas que falharam; 15 de dois números, 3 em cada uma de Canhão, Queda, Gaiola, Espelho e Sentença) e mais 6 reexecuções das variantes da Alvorada em (ii) (arquivos `-bot-ii`, só `bot+bot`).
- **Teto (B9.12):** até 6 variantes de um número por carta e, se nenhuma passou, até 3 de dois números. A contagem respeita o teto.
- **Total:** 864.000 jornadas (69 × 12.000 + 6 × 6.000) em 2.460 s.
- **A escolha das variantes não foi registrada antes de rodar** (auditoria M3). A B9.12 pede que elas saiam das células que falharam, com o campo e o sentido ditos. As 54 variantes de um número foram rodadas numa lista fixa por carta, montada num script de trabalho da sessão (fora do repositório e da evidência) antes de sair o resultado de qualquer ajuste. As 15 de dois números foram montadas depois, com os resultados das de um número já à vista. Nenhum desses dois momentos deixou escrito, na evidência, o motivo de cada variante. A tabela abaixo foi **deduzida das próprias variantes** depois de rodadas, não é um registro prévio. Por isso não dá para auditar se o teto virou uma busca adaptativa.
- **"Menor ajuste testado que destrava"** quer dizer o menor entre os testados. Valores menores não testados podem destravar também. Exemplos: Martelo Bronze `selfGuardGain` 3 → 4 (testado só 3 → 5) e Alvorada Bronze `syncBonusFixed` 5 → 4 (testados 5 → 3 e 5 → 2).
- **Dominância e `VolteriaCardsTest`:** os ajustes **não foram rodados contra o `VolteriaCardsTest`**. A dominância dos ajustes que destravam foi conferida à mão, pelos números do catálogo (achado da auditoria).

**Campo, sentido e célula de origem de cada variante (deduzidos das variantes, sem registro prévio)**

| Carta | Célula de origem (a que decide a FALHA) | Sentido | Campos e valores testados (1 nº; 2 nº) |
|---|---|---|---|
| Canhão de Forja | Aurora `nov+nov`, derrota +12,1 pp (C pior) | mais dano | `baseDamage` B 6 → 9, 12; P 12 → 15, 18; O 32 → 36, 40. Dois: B 12 com P 15, P 18 ou O 40 |
| Núcleo Giratório | Aurora `nov+nov`, derrota +15,2 pp (C pior) | mais dano | `baseDamage` B 8 → 10, 12; P 12 → 15, 18; O 18 → 22, 26 |
| Queda da Bigorna | Aurora `nov+nov`, turnos −0,71 (C mais rápida) | menos dano ou Chamuscar; nos de dois números, Guarda de volta | `baseDamage` B 10 → 8, 9; P 12 → 10; `scorchStacksToApply` B 1 → 0, P 1 → 0, O 2 → 1. Dois: B `scorchStacksToApply` 0 com `selfGuardGain` 2 ou 4; B `baseDamage` 8 com `selfGuardGain` 4 |
| Martelo do Colosso | Aurora `nov+nov`, derrota +5,1 pp (C pior) | mais dano ou Guarda | `baseDamage` B 5 → 6, 7; P 8 → 10; `selfGuardGain` B 3 → 5, P 5 → 8; `allHeroesGuardGain` O 8 → 10 |
| Gaiola de Prismas | Aurora `nov+nov`, derrota −19,5 pp (C melhor) e turnos +0,74 (C mais lenta) | as duas direções: menos controle (Carga, Atordoar) e mais dano | `bossChargeReduction` P 1 → 0, O 2 → 1, 0; `appliesStun` P 1 → 0; `baseDamage` B 5 → 8, P 6 → 10. Dois: P sem Atordoar com B `baseDamage` 8, P `baseDamage` 10 ou O sem Atordoar |
| Colmeia de Luz | Aurora `nov+nov`, derrota −5,5 pp (C melhor) | menos Guarda | `allHeroesGuardGain` B 5 → 4, 3, 2; P 8 → 7, 6; O 14 → 13 |
| Espelho Reverso | Aurora `nov+nov`, derrota +8,4 pp (C pior) | mais Guarda ou reflexão | `allyGuardGain` B 4 → 6, 8; P 6 → 9, 12; O 8 → 12; `veilReflectionAmount` B 5 → 8. Dois: B `allyGuardGain` 8 com P 9, P 12 ou O 12 |
| Alvorada Dupla | Aurora `nov+nov`, derrota −5,6 pp (C melhor) | menos Sincronia, dano ou Estilhaçar | `syncBonusFixed` B 5 → 3, 2; P 6 → 4; O 8 → 5; `appliesShatter` O 1 → 0; `baseDamage` B 7 → 6. As 6 também em (ii), `-bot-ii` |
| Sentença em Contagem | Aurora `nov+nov`, derrota +40,4 pp, e elite `nov+nov` (C pior) | mais dano | `baseDamage` B 0 → 4, 8; P 0 → 6; O 0 → 8; `delayedDamage` B 10 → 14, P 15 → 20. Dois: B 8 com P 6 ou P 10; B 12 com P 12 |

**Resumo por carta**

| Carta | Variantes (1 nº + 2 nº) | Menor ajuste **testado** que destrava (Aurora nov+nov) | Consequência a pesar |
|---|---|---|---|
| Canhão de Forja | 6 + 3 | Bronze `baseDamage` 6 → 12 e Prata 12 → 15 (+2,6 pp [1,7; 3,6]); com Prata 12 → 18, +0,7 pp | O Bronze 12 **empata** com o Impacto Bronze, e a exceção "carregar é fundir" acaba nesse rank. O `VolteriaCardsTest` trava a lista exata das exceções e teria de mudar (PS-5) |
| Núcleo Giratório | 6 | Bronze `baseDamage` 8 → 12 (−0,8 pp) | O Núcleo Bronze (12 + quebra de Guarda) passa a **dominar** o Impacto Bronze (12) |
| Queda da Bigorna | 6 + 3 | Bronze `scorchStacksToApply` 1 → 0 e `selfGuardGain` 0 → 4 (turnos −0,33; +1,4 pp) | A Queda Bronze (10 de dano, 4 de Guarda) passa a **dominar** a Investida Bronze (8 e 4) |
| Martelo do Colosso | 6 | Bronze `selfGuardGain` 3 → 5 (+2,9 pp); também Prata 5 → 8 (+2,8 pp). 3 → 4 não foi testado | — |
| Gaiola de Prismas | 6 + 3 | **Nenhum ajuste testado destrava** | O mais perto: sem o Atordoar da Prata e com Prata `baseDamage` 6 → 10 (derrota −3,5 pp, mas +0,59 turno) |
| Colmeia de Luz | 6 | Bronze `allHeroesGuardGain` 5 → 3 (−2,2 pp) | — |
| Espelho Reverso | 6 + 3 | Bronze `allyGuardGain` 4 → 8 e Prata 6 → 12 (+2,2 pp) | O Espelho passa a **dominar** o Véu no Bronze (8 de Guarda + reflexão 5 contra 8) e na Prata (12 + 8 contra 12 + 4) |
| Alvorada Dupla | 6 × (i) e (ii) | Bronze `syncBonusFixed` 5 → 3: passa em (i) (−1,6 pp [−3,5; 0,2]) e em (ii) nos critérios de `bot+bot`. Também 5 → 2 (+0,4 pp). 5 → 4 não foi testado | — |
| Sentença em Contagem | 6 + 3 | **Nenhum ajuste testado destrava** | O mais perto: Bronze e Prata `baseDamage` 0 → 12 (+7,0 pp). Os ajustes de `baseDamage` mudam sobretudo o quanto o `NOVATO` a joga (§19, achado 2) |

A dominância foi conferida à mão, pelos números do catálogo, componente a componente, como em `VolteriaCardsTest.components`; os ajustes não foram rodados contra esse teste. Ele só trava o sentido "A domina C". Por isso os casos "C domina A" acima **não o fariam falhar**, e só o Canhão mexe na lista exata dele.

**Tabela completa** (formato da §7 de `sidegrade-presente.md`, copiada de `sidegrade-volteria-ajustes.md`, com os números com ponto como no arquivo).
- **Linhas `-bot-ii`: o PASSA da coluna (3) não foi medido** (auditoria B5). Essas rodadas não têm `nov+nov`, e o código de então tratava o (3) ausente como PASSA. Exemplo: `gold-syncBonusFixed-5-bot-ii` mostra PASSA, e o mesmo ajuste em (i) FALHA no (3). O (3) de cada ajuste da Alvorada é o da linha sem `-bot-ii`. O "?" da última coluna diz o mesmo. O código foi corrigido no Passo 5 (`SidegradeParityHarness.kt`: o (3) não medido sai "—"), mas os `.md` gravados não foram regravados e continuam com PASSA.

| arquivo | gerado em | ajuste | (1) | (2) | (3) | pior Δ mediana / pior Δ derrota | Δ derrota Aurora nov+nov |
|---|---|---|---|---|---|---|---|
| `sidegrade-volteria-ajuste-alvorada_dupla-bronze-baseDamage-6-bot-ii.md` | 2026-11-05 | Alvorada Dupla: BRONZE `baseDamage` 7 → 6 | PASSA | PASSA | PASSA | 0.11 t [0.09; 0.13] / 0.0 pp [0.0; 0.0] | ? |
| `sidegrade-volteria-ajuste-alvorada_dupla-bronze-baseDamage-6.md` | 2026-11-05 | Alvorada Dupla: BRONZE `baseDamage` 7 → 6 | PASSA | FALHA | PASSA | -0.19 t [-0.23; -0.14] / -3.6 pp [-5.5; -1.8] | -3.6 pp [-5.5; -1.8] |
| `sidegrade-volteria-ajuste-alvorada_dupla-bronze-syncBonusFixed-2-bot-ii.md` | 2026-11-05 | Alvorada Dupla: BRONZE `syncBonusFixed` 5 → 2 | PASSA | PASSA | PASSA | 0.12 t [0.10; 0.14] / 0.0 pp [0.0; 0.0] | ? |
| `sidegrade-volteria-ajuste-alvorada_dupla-bronze-syncBonusFixed-2.md` | 2026-11-05 | Alvorada Dupla: BRONZE `syncBonusFixed` 5 → 2 | PASSA | PASSA | PASSA | 0.11 t [0.09; 0.13] / 0.4 pp [0.1; 0.8] | 0.4 pp [-1.5; 2.3] |
| `sidegrade-volteria-ajuste-alvorada_dupla-bronze-syncBonusFixed-3-bot-ii.md` | 2026-11-05 | Alvorada Dupla: BRONZE `syncBonusFixed` 5 → 3 | PASSA | PASSA | PASSA | 0.11 t [0.09; 0.13] / 0.0 pp [0.0; 0.0] | ? |
| `sidegrade-volteria-ajuste-alvorada_dupla-bronze-syncBonusFixed-3.md` | 2026-11-05 | Alvorada Dupla: BRONZE `syncBonusFixed` 5 → 3 | PASSA | PASSA | PASSA | -0.12 t [-0.17; -0.08] / -1.6 pp [-3.5; 0.2] | -1.6 pp [-3.5; 0.2] |
| `sidegrade-volteria-ajuste-alvorada_dupla-gold-appliesShatter-0-bot-ii.md` | 2026-11-05 | Alvorada Dupla: GOLD `appliesShatter` 1 → 0 | PASSA | PASSA | PASSA | 0.28 t [0.26; 0.31] / 0.0 pp [0.0; 0.0] | ? |
| `sidegrade-volteria-ajuste-alvorada_dupla-gold-appliesShatter-0.md` | 2026-11-05 | Alvorada Dupla: GOLD `appliesShatter` 1 → 0 | PASSA | FALHA | PASSA | -0.23 t [-0.28; -0.19] / -4.1 pp [-6.0; -2.4] | -4.1 pp [-6.0; -2.4] |
| `sidegrade-volteria-ajuste-alvorada_dupla-gold-syncBonusFixed-5-bot-ii.md` | 2026-11-05 | Alvorada Dupla: GOLD `syncBonusFixed` 8 → 5 | PASSA | PASSA | PASSA | 0.14 t [0.12; 0.16] / 0.0 pp [0.0; 0.0] | ? |
| `sidegrade-volteria-ajuste-alvorada_dupla-gold-syncBonusFixed-5.md` | 2026-11-05 | Alvorada Dupla: GOLD `syncBonusFixed` 8 → 5 | PASSA | FALHA | FALHA | -0.26 t [-0.30; -0.21] / -5.1 pp [-6.9; -3.3] | -5.1 pp [-6.9; -3.3] |
| `sidegrade-volteria-ajuste-alvorada_dupla-silver-syncBonusFixed-4-bot-ii.md` | 2026-11-05 | Alvorada Dupla: SILVER `syncBonusFixed` 6 → 4 | PASSA | PASSA | PASSA | 0.11 t [0.09; 0.13] / 0.0 pp [0.0; 0.0] | ? |
| `sidegrade-volteria-ajuste-alvorada_dupla-silver-syncBonusFixed-4.md` | 2026-11-05 | Alvorada Dupla: SILVER `syncBonusFixed` 6 → 4 | PASSA | FALHA | PASSA | -0.20 t [-0.24; -0.15] / -3.1 pp [-5.0; -1.4] | -3.1 pp [-5.0; -1.4] |
| `sidegrade-volteria-ajuste-canhao_de_forja-bronze-baseDamage-12+canhao_de_forja-gold-baseDamage-40.md` | 2026-11-05 | Canhão de Forja: BRONZE `baseDamage` 6 → 12; GOLD `baseDamage` 32 → 40 | PASSA | FALHA | PASSA | 0.19 t [0.16; 0.22] / 4.2 pp [3.1; 5.4] | 4.2 pp [3.1; 5.4] |
| `sidegrade-volteria-ajuste-canhao_de_forja-bronze-baseDamage-12+canhao_de_forja-silver-baseDamage-15.md` | 2026-11-05 | Canhão de Forja: BRONZE `baseDamage` 6 → 12; SILVER `baseDamage` 12 → 15 | PASSA | PASSA | PASSA | 0.20 t [0.18; 0.23] / 2.6 pp [1.7; 3.6] | 2.6 pp [1.7; 3.6] |
| `sidegrade-volteria-ajuste-canhao_de_forja-bronze-baseDamage-12+canhao_de_forja-silver-baseDamage-18.md` | 2026-11-05 | Canhão de Forja: BRONZE `baseDamage` 6 → 12; SILVER `baseDamage` 12 → 18 | PASSA | PASSA | PASSA | 0.17 t [0.15; 0.20] / 0.7 pp [0.1; 1.3] | 0.7 pp [0.1; 1.3] |
| `sidegrade-volteria-ajuste-canhao_de_forja-bronze-baseDamage-12.md` | 2026-11-05 | Canhão de Forja: BRONZE `baseDamage` 6 → 12 | PASSA | FALHA | PASSA | 0.24 t [0.21; 0.27] / 5.0 pp [3.9; 6.2] | 5.0 pp [3.9; 6.2] |
| `sidegrade-volteria-ajuste-canhao_de_forja-bronze-baseDamage-9.md` | 2026-11-05 | Canhão de Forja: BRONZE `baseDamage` 6 → 9 | PASSA | FALHA | FALHA | 0.45 t [0.42; 0.48] / 19.1 pp [17.3; 20.9] | 19.1 pp [17.3; 20.9] |
| `sidegrade-volteria-ajuste-canhao_de_forja-gold-baseDamage-36.md` | 2026-11-05 | Canhão de Forja: GOLD `baseDamage` 32 → 36 | PASSA | FALHA | FALHA | 0.45 t [0.41; 0.48] / 11.6 pp [9.6; 13.5] | 11.6 pp [9.6; 13.5] |
| `sidegrade-volteria-ajuste-canhao_de_forja-gold-baseDamage-40.md` | 2026-11-05 | Canhão de Forja: GOLD `baseDamage` 32 → 40 | PASSA | FALHA | FALHA | 0.43 t [0.39; 0.46] / 11.1 pp [9.1; 13.1] | 11.1 pp [9.1; 13.1] |
| `sidegrade-volteria-ajuste-canhao_de_forja-silver-baseDamage-15.md` | 2026-11-05 | Canhão de Forja: SILVER `baseDamage` 12 → 15 | PASSA | FALHA | FALHA | 0.37 t [0.34; 0.41] / 8.6 pp [6.7; 10.4] | 8.6 pp [6.7; 10.4] |
| `sidegrade-volteria-ajuste-canhao_de_forja-silver-baseDamage-18.md` | 2026-11-05 | Canhão de Forja: SILVER `baseDamage` 12 → 18 | PASSA | FALHA | FALHA | 0.30 t [0.27; 0.33] / 6.5 pp [4.6; 8.4] | 6.5 pp [4.6; 8.4] |
| `sidegrade-volteria-ajuste-colmeia_de_luz-bronze-allHeroesGuardGain-2.md` | 2026-11-05 | Colmeia de Luz: BRONZE `allHeroesGuardGain` 5 → 2 | PASSA | PASSA | PASSA | 0.03 t [0.01; 0.05] / -0.7 pp [-1.8; 0.5] | -0.7 pp [-1.8; 0.5] |
| `sidegrade-volteria-ajuste-colmeia_de_luz-bronze-allHeroesGuardGain-3.md` | 2026-11-05 | Colmeia de Luz: BRONZE `allHeroesGuardGain` 5 → 3 | PASSA | PASSA | PASSA | 0.03 t [0.01; 0.05] / -2.2 pp [-3.3; -1.0] | -2.2 pp [-3.3; -1.0] |
| `sidegrade-volteria-ajuste-colmeia_de_luz-bronze-allHeroesGuardGain-4.md` | 2026-11-05 | Colmeia de Luz: BRONZE `allHeroesGuardGain` 5 → 4 | PASSA | FALHA | PASSA | 0.04 t [0.02; 0.06] / -3.9 pp [-5.0; -2.8] | -3.9 pp [-5.0; -2.8] |
| `sidegrade-volteria-ajuste-colmeia_de_luz-gold-allHeroesGuardGain-13.md` | 2026-11-05 | Colmeia de Luz: GOLD `allHeroesGuardGain` 14 → 13 | PASSA | FALHA | FALHA | 0.07 t [0.05; 0.09] / -5.1 pp [-6.2; -3.9] | -5.1 pp [-6.2; -3.9] |
| `sidegrade-volteria-ajuste-colmeia_de_luz-silver-allHeroesGuardGain-6.md` | 2026-11-05 | Colmeia de Luz: SILVER `allHeroesGuardGain` 8 → 6 | PASSA | FALHA | PASSA | 0.05 t [0.03; 0.07] / -3.8 pp [-5.0; -2.6] | -3.8 pp [-5.0; -2.6] |
| `sidegrade-volteria-ajuste-colmeia_de_luz-silver-allHeroesGuardGain-7.md` | 2026-11-05 | Colmeia de Luz: SILVER `allHeroesGuardGain` 8 → 7 | PASSA | FALHA | PASSA | 0.07 t [0.04; 0.09] / -4.6 pp [-5.7; -3.4] | -4.6 pp [-5.7; -3.4] |
| `sidegrade-volteria-ajuste-espelho_reverso-bronze-allyGuardGain-6.md` | 2026-11-05 | Espelho Reverso: BRONZE `allyGuardGain` 4 → 6 | PASSA | FALHA | FALHA | -0.19 t [-0.23; -0.16] / 6.6 pp [5.5; 7.8] | 6.6 pp [5.5; 7.8] |
| `sidegrade-volteria-ajuste-espelho_reverso-bronze-allyGuardGain-8+espelho_reverso-gold-allyGuardGain-12.md` | 2026-11-05 | Espelho Reverso: BRONZE `allyGuardGain` 4 → 8; GOLD `allyGuardGain` 8 → 12 | PASSA | FALHA | PASSA | -0.19 t [-0.23; -0.16] / 3.7 pp [2.7; 4.8] | 3.7 pp [2.7; 4.8] |
| `sidegrade-volteria-ajuste-espelho_reverso-bronze-allyGuardGain-8+espelho_reverso-silver-allyGuardGain-12.md` | 2026-11-05 | Espelho Reverso: BRONZE `allyGuardGain` 4 → 8; SILVER `allyGuardGain` 6 → 12 | PASSA | PASSA | PASSA | -0.20 t [-0.24; -0.16] / 2.2 pp [1.4; 3.0] | 2.2 pp [1.4; 3.0] |
| `sidegrade-volteria-ajuste-espelho_reverso-bronze-allyGuardGain-8+espelho_reverso-silver-allyGuardGain-9.md` | 2026-11-05 | Espelho Reverso: BRONZE `allyGuardGain` 4 → 8; SILVER `allyGuardGain` 6 → 9 | PASSA | FALHA | PASSA | -0.19 t [-0.23; -0.16] / 3.5 pp [2.5; 4.4] | 3.5 pp [2.5; 4.4] |
| `sidegrade-volteria-ajuste-espelho_reverso-bronze-allyGuardGain-8.md` | 2026-11-05 | Espelho Reverso: BRONZE `allyGuardGain` 4 → 8 | PASSA | FALHA | PASSA | -0.19 t [-0.22; -0.15] / 4.7 pp [3.7; 5.8] | 4.7 pp [3.7; 5.8] |
| `sidegrade-volteria-ajuste-espelho_reverso-bronze-veilReflectionAmount-8.md` | 2026-11-05 | Espelho Reverso: BRONZE `veilReflectionAmount` 5 → 8 | PASSA | FALHA | FALHA | -0.25 t [-0.29; -0.21] / 7.9 pp [6.6; 9.2] | 7.9 pp [6.6; 9.2] |
| `sidegrade-volteria-ajuste-espelho_reverso-gold-allyGuardGain-12.md` | 2026-11-05 | Espelho Reverso: GOLD `allyGuardGain` 8 → 12 | PASSA | FALHA | FALHA | -0.19 t [-0.23; -0.16] / 7.4 pp [6.1; 8.6] | 7.4 pp [6.1; 8.6] |
| `sidegrade-volteria-ajuste-espelho_reverso-silver-allyGuardGain-12.md` | 2026-11-05 | Espelho Reverso: SILVER `allyGuardGain` 6 → 12 | PASSA | FALHA | FALHA | -0.20 t [-0.24; -0.16] / 5.5 pp [4.4; 6.7] | 5.5 pp [4.4; 6.7] |
| `sidegrade-volteria-ajuste-espelho_reverso-silver-allyGuardGain-9.md` | 2026-11-05 | Espelho Reverso: SILVER `allyGuardGain` 6 → 9 | PASSA | FALHA | FALHA | -0.20 t [-0.24; -0.16] / 6.9 pp [5.7; 8.1] | 6.9 pp [5.7; 8.1] |
| `sidegrade-volteria-ajuste-gaiola_de_prismas-bronze-baseDamage-8.md` | 2026-11-05 | Gaiola de Prismas: BRONZE `baseDamage` 5 → 8 | PASSA | FALHA | FALHA | 0.60 t [0.55; 0.65] / -20.4 pp [-21.9; -18.8] | -20.4 pp [-21.9; -18.8] |
| `sidegrade-volteria-ajuste-gaiola_de_prismas-gold-bossChargeReduction-0.md` | 2026-11-05 | Gaiola de Prismas: GOLD `bossChargeReduction` 2 → 0 | PASSA | FALHA | FALHA | 0.69 t [0.64; 0.74] / -15.7 pp [-17.4; -14.1] | -15.7 pp [-17.4; -14.1] |
| `sidegrade-volteria-ajuste-gaiola_de_prismas-gold-bossChargeReduction-1.md` | 2026-11-05 | Gaiola de Prismas: GOLD `bossChargeReduction` 2 → 1 | PASSA | FALHA | FALHA | 0.73 t [0.68; 0.78] / -19.4 pp [-21.1; -17.8] | -19.4 pp [-21.1; -17.8] |
| `sidegrade-volteria-ajuste-gaiola_de_prismas-silver-appliesStun-0+gaiola_de_prismas-bronze-baseDamage-8.md` | 2026-11-05 | Gaiola de Prismas: SILVER `appliesStun` 1 → 0; BRONZE `baseDamage` 5 → 8 | PASSA | FALHA | FALHA | 0.56 t [0.51; 0.61] / -9.1 pp [-10.9; -7.4] | -9.1 pp [-10.9; -7.4] |
| `sidegrade-volteria-ajuste-gaiola_de_prismas-silver-appliesStun-0+gaiola_de_prismas-gold-appliesStun-0.md` | 2026-11-05 | Gaiola de Prismas: SILVER `appliesStun` 1 → 0; GOLD `appliesStun` 1 → 0 | PASSA | FALHA | FALHA | 0.50 t [0.45; 0.56] / 10.0 pp [8.0; 11.9] | 10.0 pp [8.0; 11.9] |
| `sidegrade-volteria-ajuste-gaiola_de_prismas-silver-appliesStun-0+gaiola_de_prismas-silver-baseDamage-10.md` | 2026-11-05 | Gaiola de Prismas: SILVER `appliesStun` 1 → 0; SILVER `baseDamage` 6 → 10 | PASSA | FALHA | PASSA | 0.59 t [0.53; 0.64] / -3.5 pp [-5.3; -1.7] | -3.5 pp [-5.3; -1.7] |
| `sidegrade-volteria-ajuste-gaiola_de_prismas-silver-appliesStun-0.md` | 2026-11-05 | Gaiola de Prismas: SILVER `appliesStun` 1 → 0 | PASSA | FALHA | FALHA | 0.66 t [0.60; 0.71] / -6.4 pp [-8.2; -4.6] | -6.4 pp [-8.2; -4.6] |
| `sidegrade-volteria-ajuste-gaiola_de_prismas-silver-baseDamage-10.md` | 2026-11-05 | Gaiola de Prismas: SILVER `baseDamage` 6 → 10 | PASSA | FALHA | FALHA | 0.66 t [0.61; 0.71] / -18.2 pp [-19.8; -16.7] | -18.2 pp [-19.8; -16.7] |
| `sidegrade-volteria-ajuste-gaiola_de_prismas-silver-bossChargeReduction-0.md` | 2026-11-05 | Gaiola de Prismas: SILVER `bossChargeReduction` 1 → 0 | PASSA | FALHA | FALHA | 0.70 t [0.65; 0.76] / -16.5 pp [-18.2; -14.9] | -16.5 pp [-18.2; -14.9] |
| `sidegrade-volteria-ajuste-martelo_do_colosso-bronze-baseDamage-6.md` | 2026-11-05 | Martelo do Colosso: BRONZE `baseDamage` 5 → 6 | PASSA | FALHA | PASSA | -0.18 t [-0.22; -0.14] / 4.5 pp [3.0; 6.2] | 4.5 pp [3.0; 6.2] |
| `sidegrade-volteria-ajuste-martelo_do_colosso-bronze-baseDamage-7.md` | 2026-11-05 | Martelo do Colosso: BRONZE `baseDamage` 5 → 7 | PASSA | FALHA | PASSA | -0.22 t [-0.26; -0.18] / 3.4 pp [1.8; 5.0] | 3.4 pp [1.8; 5.0] |
| `sidegrade-volteria-ajuste-martelo_do_colosso-bronze-selfGuardGain-5.md` | 2026-11-05 | Martelo do Colosso: BRONZE `selfGuardGain` 3 → 5 | PASSA | PASSA | PASSA | 0.14 t [0.12; 0.16] / 2.9 pp [1.3; 4.5] | 2.9 pp [1.3; 4.5] |
| `sidegrade-volteria-ajuste-martelo_do_colosso-gold-allHeroesGuardGain-10.md` | 2026-11-05 | Martelo do Colosso: GOLD `allHeroesGuardGain` 8 → 10 | PASSA | FALHA | PASSA | 0.15 t [0.13; 0.17] / 3.6 pp [2.0; 5.2] | 3.6 pp [2.0; 5.2] |
| `sidegrade-volteria-ajuste-martelo_do_colosso-silver-baseDamage-10.md` | 2026-11-05 | Martelo do Colosso: SILVER `baseDamage` 8 → 10 | PASSA | FALHA | FALHA | -0.25 t [-0.28; -0.22] / 7.3 pp [6.0; 8.7] | 7.3 pp [6.0; 8.7] |
| `sidegrade-volteria-ajuste-martelo_do_colosso-silver-selfGuardGain-8.md` | 2026-11-05 | Martelo do Colosso: SILVER `selfGuardGain` 5 → 8 | PASSA | PASSA | PASSA | 0.15 t [0.13; 0.17] / 2.8 pp [1.3; 4.4] | 2.8 pp [1.3; 4.4] |
| `sidegrade-volteria-ajuste-nucleo_giratorio-bronze-baseDamage-10.md` | 2026-11-05 | Núcleo Giratório: BRONZE `baseDamage` 8 → 10 | PASSA | FALHA | PASSA | 0.34 t [0.31; 0.37] / 4.9 pp [3.4; 6.3] | 4.9 pp [3.4; 6.3] |
| `sidegrade-volteria-ajuste-nucleo_giratorio-bronze-baseDamage-12.md` | 2026-11-05 | Núcleo Giratório: BRONZE `baseDamage` 8 → 12 | PASSA | PASSA | PASSA | 0.30 t [0.27; 0.33] / -0.8 pp [-1.9; 0.4] | -0.8 pp [-1.9; 0.4] |
| `sidegrade-volteria-ajuste-nucleo_giratorio-gold-baseDamage-22.md` | 2026-11-05 | Núcleo Giratório: GOLD `baseDamage` 18 → 22 | PASSA | FALHA | FALHA | 0.44 t [0.41; 0.47] / 14.5 pp [12.6; 16.4] | 14.5 pp [12.6; 16.4] |
| `sidegrade-volteria-ajuste-nucleo_giratorio-gold-baseDamage-26.md` | 2026-11-05 | Núcleo Giratório: GOLD `baseDamage` 18 → 26 | PASSA | FALHA | FALHA | 0.42 t [0.39; 0.46] / 13.8 pp [12.0; 15.7] | 13.8 pp [12.0; 15.7] |
| `sidegrade-volteria-ajuste-nucleo_giratorio-silver-baseDamage-15.md` | 2026-11-05 | Núcleo Giratório: SILVER `baseDamage` 12 → 15 | PASSA | FALHA | FALHA | 0.35 t [0.32; 0.39] / 11.5 pp [9.7; 13.4] | 11.5 pp [9.7; 13.4] |
| `sidegrade-volteria-ajuste-nucleo_giratorio-silver-baseDamage-18.md` | 2026-11-05 | Núcleo Giratório: SILVER `baseDamage` 12 → 18 | PASSA | FALHA | FALHA | 0.32 t [0.29; 0.35] / 8.3 pp [6.4; 10.2] | 8.3 pp [6.4; 10.2] |
| `sidegrade-volteria-ajuste-queda_da_bigorna-bronze-baseDamage-8+queda_da_bigorna-bronze-selfGuardGain-4.md` | 2026-11-05 | Queda da Bigorna: BRONZE `baseDamage` 10 → 8; BRONZE `selfGuardGain` 0 → 4 | PASSA | FALHA | PASSA | -0.57 t [-0.60; -0.53] / 4.5 pp [3.1; 5.9] | 4.5 pp [3.1; 5.9] |
| `sidegrade-volteria-ajuste-queda_da_bigorna-bronze-baseDamage-8.md` | 2026-11-05 | Queda da Bigorna: BRONZE `baseDamage` 10 → 8 | PASSA | FALHA | FALHA | -0.61 t [-0.65; -0.57] / 8.9 pp [7.4; 10.5] | 8.9 pp [7.4; 10.5] |
| `sidegrade-volteria-ajuste-queda_da_bigorna-bronze-baseDamage-9.md` | 2026-11-05 | Queda da Bigorna: BRONZE `baseDamage` 10 → 9 | PASSA | FALHA | FALHA | -0.54 t [-0.58; -0.49] / 8.0 pp [6.3; 9.8] | 8.0 pp [6.3; 9.8] |
| `sidegrade-volteria-ajuste-queda_da_bigorna-bronze-scorchStacksToApply-0+queda_da_bigorna-bronze-selfGuardGain-2.md` | 2026-11-05 | Queda da Bigorna: BRONZE `scorchStacksToApply` 1 → 0; BRONZE `selfGuardGain` 0 → 2 | PASSA | FALHA | FALHA | -0.42 t [-0.46; -0.36] / 6.5 pp [4.7; 8.3] | 6.5 pp [4.7; 8.3] |
| `sidegrade-volteria-ajuste-queda_da_bigorna-bronze-scorchStacksToApply-0+queda_da_bigorna-bronze-selfGuardGain-4.md` | 2026-11-05 | Queda da Bigorna: BRONZE `scorchStacksToApply` 1 → 0; BRONZE `selfGuardGain` 0 → 4 | PASSA | PASSA | PASSA | -0.33 t [-0.38; -0.27] / 1.4 pp [-0.2; 3.1] | 1.4 pp [-0.2; 3.1] |
| `sidegrade-volteria-ajuste-queda_da_bigorna-bronze-scorchStacksToApply-0.md` | 2026-11-05 | Queda da Bigorna: BRONZE `scorchStacksToApply` 1 → 0 | PASSA | FALHA | FALHA | -0.49 t [-0.54; -0.44] / 12.9 pp [11.1; 14.9] | 12.9 pp [11.1; 14.9] |
| `sidegrade-volteria-ajuste-queda_da_bigorna-gold-scorchStacksToApply-1.md` | 2026-11-05 | Queda da Bigorna: GOLD `scorchStacksToApply` 2 → 1 | PASSA | FALHA | PASSA | -0.70 t [-0.74; -0.65] / 1.6 pp [-0.1; 3.4] | 1.6 pp [-0.1; 3.4] |
| `sidegrade-volteria-ajuste-queda_da_bigorna-silver-baseDamage-10.md` | 2026-11-05 | Queda da Bigorna: SILVER `baseDamage` 12 → 10 | PASSA | FALHA | PASSA | -0.70 t [-0.75; -0.66] / 2.8 pp [1.0; 4.6] | 2.8 pp [1.0; 4.6] |
| `sidegrade-volteria-ajuste-queda_da_bigorna-silver-scorchStacksToApply-0.md` | 2026-11-05 | Queda da Bigorna: SILVER `scorchStacksToApply` 1 → 0 | PASSA | FALHA | FALHA | -0.56 t [-0.60; -0.51] / 6.3 pp [4.6; 8.1] | 6.3 pp [4.6; 8.1] |
| `sidegrade-volteria-ajuste-sentenca_em_contagem-bronze-baseDamage-12+sentenca_em_contagem-silver-baseDamage-12.md` | 2026-11-05 | Sentença em Contagem: BRONZE `baseDamage` 0 → 12; SILVER `baseDamage` 0 → 12 | PASSA | FALHA | FALHA | -0.62 t [-0.65; -0.58] / 7.0 pp [4.9; 8.8] | 7.0 pp [4.9; 8.8] |
| `sidegrade-volteria-ajuste-sentenca_em_contagem-bronze-baseDamage-4.md` | 2026-11-05 | Sentença em Contagem: BRONZE `baseDamage` 0 → 4 | PASSA | FALHA | FALHA | -0.32 t [-0.35; -0.29] / 27.3 pp [25.1; 29.3] | 27.3 pp [25.1; 29.3] |
| `sidegrade-volteria-ajuste-sentenca_em_contagem-bronze-baseDamage-8+sentenca_em_contagem-silver-baseDamage-10.md` | 2026-11-05 | Sentença em Contagem: BRONZE `baseDamage` 0 → 8; SILVER `baseDamage` 0 → 10 | PASSA | FALHA | FALHA | -0.53 t [-0.57; -0.50] / 13.1 pp [11.2; 14.9] | 13.1 pp [11.2; 14.9] |
| `sidegrade-volteria-ajuste-sentenca_em_contagem-bronze-baseDamage-8+sentenca_em_contagem-silver-baseDamage-6.md` | 2026-11-05 | Sentença em Contagem: BRONZE `baseDamage` 0 → 8; SILVER `baseDamage` 0 → 6 | PASSA | FALHA | FALHA | -0.48 t [-0.52; -0.45] / 12.8 pp [10.8; 14.7] | 12.8 pp [10.8; 14.7] |
| `sidegrade-volteria-ajuste-sentenca_em_contagem-bronze-baseDamage-8.md` | 2026-11-05 | Sentença em Contagem: BRONZE `baseDamage` 0 → 8 | PASSA | FALHA | FALHA | -0.39 t [-0.41; -0.36] / 21.4 pp [19.3; 23.5] | 21.4 pp [19.3; 23.5] |
| `sidegrade-volteria-ajuste-sentenca_em_contagem-bronze-delayedDamage-14.md` | 2026-11-05 | Sentença em Contagem: BRONZE `delayedDamage` 10 → 14 | PASSA | FALHA | FALHA | 0.71 t [0.68; 0.74] / 40.2 pp [38.0; 42.4] | 40.2 pp [38.0; 42.4] |
| `sidegrade-volteria-ajuste-sentenca_em_contagem-gold-baseDamage-8.md` | 2026-11-05 | Sentença em Contagem: GOLD `baseDamage` 0 → 8 | PASSA | FALHA | FALHA | -0.53 t [-0.60; -0.47] / 37.4 pp [35.3; 39.6] | 37.4 pp [35.3; 39.6] |
| `sidegrade-volteria-ajuste-sentenca_em_contagem-silver-baseDamage-6.md` | 2026-11-05 | Sentença em Contagem: SILVER `baseDamage` 0 → 6 | PASSA | FALHA | FALHA | -0.34 t [-0.37; -0.31] / 29.7 pp [27.6; 31.8] | 29.7 pp [27.6; 31.8] |
| `sidegrade-volteria-ajuste-sentenca_em_contagem-silver-delayedDamage-20.md` | 2026-11-05 | Sentença em Contagem: SILVER `delayedDamage` 15 → 20 | PASSA | FALHA | FALHA | 0.72 t [0.69; 0.75] / 40.3 pp [38.0; 42.4] | 40.3 pp [38.0; 42.4] |

## 14. Liberação

- **Aptas pela D1-A:** Fornalha Azul, Último Compasso, Fio Condutor e Ignição Compartilhada (4 de 13). A Alvorada falhou também pela PS-3 A.
- **O que a PS-1 A fez:**
  - nenhuma carta passou para `collectibleAbilities`;
  - os comentários de `unsoldAbilities` no `rulesetJ2` ganharam o veredito de cada uma: "apta pela paridade de 05/11/2026, ainda fora da venda (PS-1 A)" ou "FALHOU em (n) … destrava com … (T, não aplicado)" / "nenhum ajuste testado destrava". Ficam no estilo da Runa e da Ponte de Geada;
  - nenhum valor, lista ou ordem mudou. As 13 continuam emprestadas na jornada de Voltéria (D6) e jogáveis para quem as tiver.
- **Trava de venda (B9.14):** `SidegradeSaleGateTest` lê a tabela de `SidegradeVerdicts`. Ela foi preenchida no Passo 2 com a D1-A, a data 2026-11-05, o arquivo `sidegrade-volteria.md`, o ruleset `5.0-J.2` e o resumo dos números de cada carta e do seu A. O teste falha se uma carta for vendida sem `PASSA` ou se um número mudar depois da medição. A lista de exceções é exata: as 5 já vendidas que falham. Desde o Passo 5 (auditoria B4), a trava vale para os `CardGrant` de todo `Sku` com `onSale`: carta, pacote e mundo (que leva a Alvorada). Um caso negativo põe pacotes e mundos à venda como estão e confere que a trava acusa. O teste passa.
- **Fração grátis com as aptas (B9.15, caso registrado, sem asserção):** o caso imprime (saída do `FreeFractionTest` no `:core:test` do Passo 3):
  - r(Voltéria) com as 4 aptas: 155/160 = **0,969**, fora da faixa; com a 1ª compra a 20, 155/140 = 1,107, fora.
  - Pela quantidade de aptas: 13 → 0,298 (0,310 com o desconto); 12 → **0,323** (0,337); 11 → 0,352, fora (0,369, fora); 10 → 0,388, fora (0,408, fora). Só 12 ou 13 aptas cabem na faixa 0,25–0,35, com ou sem o desconto.
  - Contagem acumulada (Presente + Voltéria) com as aptas: **6 de 11 (0,545)**, igual na ordem do catálogo e na inversa.
  - Sem Voltéria pagar (`payable = false`): 2 de 11 (0,182); com as 13 à venda, 2 de 20 (0,100). As duas contas ficam fora da faixa.
- **Pacotes e mundo** (só dado, `onSale = false`). Nenhum ficaria completo só com cartas aptas:
  - o pacote "Rhen em Voltéria" tem 2 aptas de 6 (Fornalha e Último Compasso);
  - o pacote "Ilsa em Voltéria" tem 2 aptas de 6 (Fio e Ignição);
  - o mundo Voltéria leva a Alvorada, que **não passou**.

## 15. SHA-256 dos goldens, antes e depois

Antes: `.work-backups/pre-etapa9-paridade-20261104/golden-sha256.txt` (o arquivo tem fim de linha CRLF; comparam-se os hashes). Depois: `android/core/src/test/resources/digests/`, conferido depois do `:core:test` do Passo 3.

| Golden | SHA-256 antes (backup) | Depois (Passo 3) |
|---|---|---|
| `behavior-bot-5.0-T.2-seeds-1-200.txt` | `0d159cdf409395c0f196334f0367807cafc266a8fba474d46fa5268c88f32fb3` | idêntico |
| `behavior-bot-utility-5.0-T.2-seeds-1-200.txt` | `7e147cc455d92fdb5b435b3d3f1b30eb26e80898e52c449dccf5e682df5df940` | idêntico |
| `behavior-duo-5.0-T.1-seeds-1-200.txt` | `c7ccafba21ff341ca976e81fcb6e4b24c8d2651c77e6f4ab20a3b18bb54e0bd6` | idêntico |
| `behavior-duo-5.0-T.2-seeds-1-200.txt` | `cc93303f8492a33cfe2ff736ebe636fdb299c8919d9c769930cf1c9b4e0d75c1` | idêntico |
| `bot-5.0-T.1-seeds-1-200.txt` | `14f0430ca84fcdf0b90ba686f4b8ff151f1443b29640e65af966d42719921e14` | idêntico |
| `card-ops-5.0.txt` | `2d5c2e91bdc39679e83dd7afb083c030e365a84aac753254102a59f844b6e2ab` | idêntico |
| `duo-5.0-T.1-seeds-1-200.txt` | `1fb11f3171d3bd6296753c57060aa9b9aec85e32ba85c6715196ea757bd1b9eb` | idêntico |
| `duo-5.0-T.2-seeds-1-200.txt` | `b11e4f492009c1220186b4186581834834130acb46ae94a417e26bbfaa67b953` | idêntico |
| `journey-5.0-J.1-provas-seeds-1-50.txt` | `099a6f41e17c480eac1fc9894d57f4ebb3ca8c5958df8f31098c760fb92df8c7` | idêntico |
| `journey-5.0-J.1-seeds-1-50.txt` | `3248825593f2f06acd8f8ad10275327e3705adf6604558af9ec1b96f958504da` | idêntico |
| `journey-5.0-J.2-provas-seeds-1-50.txt` | `b7a01be4b015b950ca09364d15833a3a1e25d3603c94d6d23f0fa7255462cee7` | idêntico |
| `journey-5.0-J.2-seeds-1-50.txt` | `072ecae2aa6746dd1e592ecbd4315078d0c255ab96882328446ee79d0e7ab1eb` | idêntico |
| `journey-volteria-5.0-J.2-seeds-1-50.txt` | `56a6c9d91f928fff0837a53c70c9a2eac7ca98f7e5ae50358ad689ed6015899c` | idêntico |
| `journey-volteria-utility-5.0-J.2-seeds-1-50.txt` | `e5f37eba158ea4c350f07f3285ebd6c47b72ccbfa0166f295a3d7aeeaeb6b39c` | idêntico |
| `narrator-decisions-5.0-seeds-1-50.txt` | `ae1b1107dbb1862c0181a68e09f08e866cb2dccbb8db6798793c564f4d6736ef` | idêntico |

Os 15 goldens estão byte a byte iguais aos de entrada (conferido em 05/11/2026 depois do `:core:test` do Passo 3; a pasta tem 15 arquivos).

**Comparação final (Passo 5, depois da bateria final de §16):** os 15 arquivos de `android/core/src/test/resources/digests/` têm o SHA-256 de `golden-sha256.txt` do backup, **15 de 15 iguais**, os mesmos da tabela acima.

## 16. Comandos, tempos, bateria e APK

Bateria completa, a partir da raiz:

```powershell
$env:JAVA_HOME = "$PWD\.tooling\jdk-21.0.12.1+1"; $env:ANDROID_HOME = "$PWD\.tooling\android-sdk"; $env:ANDROID_USER_HOME = "$PWD\.tooling\android-user"; $env:GRADLE_USER_HOME = "$PWD\.tooling\gradle-user"
.\android\gradlew.bat -p android :core:test :server:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --offline --no-daemon --console=plain --rerun-tasks
```

**Medições opt-in, fora da bateria (correção da auditoria M1).** Cada medição foi uma chamada do Gradle, com as variáveis abaixo e mais nenhuma `SIDEGRADE_*`. O script do Passo 2 limpava todas as `SIDEGRADE_*` antes de cada passo. Forma da chamada, a partir da raiz, com o ambiente da bateria:

```powershell
# ambiente da bateria (JAVA_HOME, ANDROID_HOME, ANDROID_USER_HOME, GRADLE_USER_HOME) + as variáveis da linha da tabela
.\android\gradlew.bat -p android :core:test --tests "<classe>" --offline --no-daemon --console=plain --rerun
```

O Passo 2 usou `--rerun` (reexecuta só a tarefa de teste); `--rerun-tasks` também serve. Uma das duas é necessária, porque o Gradle não reexecuta o teste por mudança de variável de ambiente.

**Atenção:** sem `SIDEGRADE_SEEDS_*`, o padrão do código para Voltéria é 2.200 sementes (`Era.defaultSeeds`), não 3.000. O comando que este relatório trazia antes (só `HEAP`, `PARITY` e `ERA`) gera outra amostra e outros CSVs.

| Medição | Classe (`--tests`) | Variáveis exatas | O que confirma |
|---|---|---|---|
| Rodada principal | `*SidegradeParityHarness*` | `SIDEGRADE_HEAP=8g`, `SIDEGRADE_PARITY=1`, `SIDEGRADE_ERA=futuro_volteria`, `SIDEGRADE_SEEDS_NOV=3000`, `SIDEGRADE_SEEDS_COMP=3000`, `SIDEGRADE_SEEDS_SOLO=3000` | O cabeçalho de `sidegrade-volteria.md` traz `PARITY`, `ERA`, as 4 duplas com 3.000 jornadas por braço, sementes a partir de 1 e 12 threads. `HEAP` e os nomes das variáveis de semente vêm do script do Passo 2 (a evidência não os grava). `SEEDS_SOLO` é redundante: o padrão dela é o valor de `SEEDS_COMP` |
| Regressão do Presente (04/11, Passo 1) | `*SidegradeParityHarness*` | `SIDEGRADE_PARITY=1`, `SIDEGRADE_ERA=presente`; sementes no padrão da era (1.000 + 1.000) | O cabeçalho de `presente-bridge7/sidegrade-presente.md` traz `PARITY`, `ERA=presente`, 1.000 por braço, o bridge-7 e 12 threads. O script do Passo 1 não ficou guardado. Não dá para confirmar se havia outra variável sem efeito no resultado, como `SIDEGRADE_HEAP` ou `SIDEGRADE_THREADS` |
| P19 | `*SidegradeParityHarness*` | `SIDEGRADE_HEAP=8g`, `SIDEGRADE_PARITY=1`, `SIDEGRADE_ERA=futuro_volteria`, `SIDEGRADE_P19=1`, `SIDEGRADE_SEEDS_NOV=3000`, `SIDEGRADE_SEEDS_COMP=3000`, `SIDEGRADE_SEEDS_SOLO=3000` | O cabeçalho de `alvorada-p19.md` grava só `SIDEGRADE_P19=1`. O N de 3.000 na elite e no chefe (`alvorada-p19.csv`) confirma as sementes. A presença de `nov+bot` confirma `ERA`: sem ela, as duplas padrão seriam as do Presente, sem `nov+bot` |
| Crônicas (3 rodadas) | `*SidegradeParityHarness*` | `SIDEGRADE_HEAP=8g`, `SIDEGRADE_PARITY=1`, `SIDEGRADE_ERA=futuro_volteria`, `SIDEGRADE_CHRONICLE=<tag>` (`cronica-vazia`, `caravana-salva+vila-rastros` ou `caravana-perdida+vila-protegida+sentinela-vencida`), `SIDEGRADE_DUOS=bot+bot`, `SIDEGRADE_SEEDS_NOV=1000`, `SIDEGRADE_SEEDS_COMP=1000`, `SIDEGRADE_SEEDS_SOLO=1000` | O título e o nome de cada `sidegrade-volteria-cronica-<tag>.md` trazem a tag. O cabeçalho traz só `bot+bot`, com 1.000 jornadas por braço (`PARITY` e `ERA` também), mas não grava `SIDEGRADE_CHRONICLE` na linha "Gerado em". Com `DUOS=bot+bot`, só `SEEDS_COMP` tem efeito |
| Casos-limite | `*SidegradeLimitCasesHarness*` | `SIDEGRADE_HEAP=8g`, `SIDEGRADE_LIMIT=1`, `SIDEGRADE_LIMIT_SEEDS=3000` (igual ao padrão) | `casos-limite.md` §3 traz 3.000 jornadas por dupla, num total de 6.000 |
| D1 (e o índice dos ajustes) | `*SidegradeD1Harness*` | `SIDEGRADE_HEAP=8g`, `SIDEGRADE_D1=1` | Não sorteia nada: lê os CSVs gravados. Rodou duas vezes: depois da rodada principal e de novo depois dos ajustes, para escrever `sidegrade-volteria-ajustes.md`. A segunda chamada não ficou num script; ela precisa só de `SIDEGRADE_D1=1` |
| Ajustes de um número (9 chamadas, uma por carta, 6 ajustes cada) | `*SidegradeParityHarness*` | `SIDEGRADE_HEAP=8g`, `SIDEGRADE_PARITY=1`, `SIDEGRADE_ERA=futuro_volteria`, `SIDEGRADE_DUOS=nov+nov,bot+bot`, `SIDEGRADE_SEEDS_NOV=3000`, `SIDEGRADE_SEEDS_COMP=3000`, `SIDEGRADE_SEEDS_SOLO=3000`, `SIDEGRADE_ADJUST=<a1>;<a2>;…;<a6>` (cada `<a>` = `<carta>:<RANK>:<campo>=<valor>`, os de §13) | O cabeçalho de cada `sidegrade-volteria-ajuste-*.md` traz o `SIDEGRADE_ADJUST` daquele ajuste, as duas duplas e 3.000 por braço |
| Ajustes de dois números (5 chamadas, 3 ajustes cada) | `*SidegradeParityHarness*` | As mesmas da linha anterior, com `SIDEGRADE_ADJUST=<a>+<b>;…` (os dois números de cada ajuste unidos por `+`) | Idem |
| Ajustes da Alvorada em (ii), `-bot-ii` (1 chamada, 6 ajustes) | `*SidegradeParityHarness*` | As mesmas dos ajustes de um número, mas com `SIDEGRADE_DUOS=bot+bot` e mais `SIDEGRADE_BOT_VARIANT=ii` | O cabeçalho traz o bot `botu-g0h0 ((ii) (g) = (h) = 0)`, só `bot+bot` e 3.000 por braço. Não grava `SIDEGRADE_BOT_VARIANT` pelo nome |

`SIDEGRADE_HEAP` só dá mais memória à JVM de teste e não muda nenhum número. `SIDEGRADE_THREADS` não foi definida (12 = os processadores da máquina) e também não muda os CSVs: a auditoria conferiu, com 1 e com 8 threads, que eles saem byte a byte iguais.

**Desvio do build.** `android/core/build.gradle.kts` ganhou `SIDEGRADE_HEAP`, opt-in, para o heap da JVM de teste. Com os 512 MB de sempre, a rodada de 312.000 jornadas morreu por `OutOfMemoryError` depois de 1 h 53 min. Sem a variável, o build é o de antes. O contrato não previa mudança de build.

**Tempos das medições:**

| Medição | Tempo do harness (lutas) | Chamada do Gradle inteira (Passo 2) |
|---|---|---|
| Rodada principal | 904 s (12 threads) | 16 min 0 s |
| Regressão do Presente | 59 s | — (Passo 1, não registrada) |
| P19 | 14 + 63 + 57 + 57 + 23 s | 4 min 8 s |
| Casos-limite | 27 s | 42 s |
| D1 | — (sem lutas) | 14 s |
| Crônicas | 118, 105 e 113 s | 2 min 16 s, 2 min 3 s e 2 min 12 s |
| Ajustes | 2.460 s no total | 46 min 34 s (15 chamadas: 9 de um número, 5 de dois e a dos `-bot-ii`) |

**Bateria final (Passo 5, 05/11/2026, 01:49–01:54).** Comando exato do início desta seção, sem nenhuma variável `SIDEGRADE_*` definida (conferido e limpo antes da chamada). **BUILD SUCCESSFUL em 5 min 45 s**, código de saída 0.

| Momento | core | server | app | Lint (erros / avisos) |
|---|---|---|---|---|
| Entrada (dev.8, correção pós-auditoria da Etapa 8) | 632 (4 ign.) | 51 | 343 | 0 / 7 |
| Fim do Passo 1 | 655 (4 ign.) | 51 | 343 | 0 / 7 |
| Fim do Passo 2 | 662 (6 ign.) | 51 | 343 | 0 / 7 |
| Passo 3 (só `:core:test`) | 662 (6 ign.), 0 falhas, 3 min 40 s | — | — | — |
| **Final (Passo 5, depois da auditoria)** | **665 (6 ign.), 0 falhas, 0 erros** | **51, 0 falhas** | **343, 0 falhas** | **0 / 7** |

- **core +3:** `SidegradeD1Test.theFragileMarkNamesTheCriterion` (B6), `SidegradeSaleGateTest.noSkuOnSaleGrantsACardWithoutPassing` (B4) e `SidegradeParityReducedRunTest.theLoanCounterSeesALoanWhenTheCollectionLacksTheEraCards` (B10).
- **Os 6 ignorados** são os harnesses opt-in: `SidegradeParityHarness`, `SidegradeLimitCasesHarness`, `SidegradeD1Harness`, `UtilityMeasurementHarness`, `CoopPlaytestHarnessTest` e `EnemyPressureProbeTest` (1 cada).
- **Soma dos tempos das suítes** (XML de resultado): core 150,7 s, server 46,6 s, app 20,8 s. O resto dos 5 min 45 s é compilação, lint e empacotamento.
- **Os 7 avisos do lint** são os mesmos da entrada: `LockedOrientationActivity`, `DiscouragedApi` e `MissingApplicationIcon` em `AndroidManifest.xml`; `VectorPath` em `ic_role_attack.xml`, `ic_role_bridge.xml` e `ic_role_control.xml`; e `UnusedResources` em `ui_solvarra_card_frame.png`.
- `:app:compileDebugAndroidTestKotlin` compilou. Os testes instrumentados não rodaram (§17).
- **Goldens:** 15 de 15 iguais ao backup (§15).

**APK:** nenhum APK novo (PS-1 A, sem mudança no app). O `assembleDebug` da bateria final recompilou o `0.6.0-dev.8`, como na correção de 04/11 da dev.7:
- `android/app/build/outputs/apk/debug/app-debug.apk`, gerado em 05/11/2026 01:54;
- **versionName `0.6.0-dev.8`, versionCode 43** (`output-metadata.json`), `applicationId` `br.com.ressonancia.prototype`;
- 53.388.468 bytes;
- **SHA-256 `227e12656c3f99e39645671170617469e50d3773f791c194425ae96f3e30a2b5`**.

O APK recompilado leva a costura dos pesos do Passo 1 e o comentário do Passo 5 em `UtilityBotPlanner`, os dois inertes: o padrão é o catálogo, e os 2 goldens do bot da Etapa 8 continuam idênticos. Este SHA não se compara com o do APK dev.8 entregue em 04/11, porque o código do `:core` mudou desde então (costura e comentários). O comportamento do app é o mesmo. Este APK não foi instalado (§17).

## 17. Aparelho

**Nada foi instalado, jogado nem testado em aparelho nesta etapa**, nem rodado como teste instrumentado. Isso inclui o APK recompilado na bateria final (§16): ele só foi gerado e teve o SHA anotado. Nenhum teste em aparelho é obrigatório nesta etapa, e o app não mudou. Toda a medição é simulação na JVM, com bots e o substituto `NOVATO`, não partida com pessoas.

## 18. Auditoria

**Auditoria independente (Passo 4, 05/11/2026),** feita por um trabalhador só de leitura que não escreveu código da etapa:
- Não editou o repositório. As rodadas de conferência gravaram fora dele.
- Recomputou números dos dados brutos (`-fights.csv`) com um bootstrap independente, que reimplementa o `java.util.Random`.
- Refez à mão os vereditos de Fio Condutor e Martelo do Colosso.
- Rodou os testes direcionados (69 testes, 0 falhas) e duas rodadas reduzidas de Voltéria, com 1 e com 8 threads. Os CSVs saíram byte a byte iguais entre si e iguais às linhas correspondentes da evidência.

**Resultado: nenhum achado alto, 3 médios e 12 baixos.** Os médios são de documentação, reprodutibilidade e rastreabilidade. O código de produção, a regra de dano, o determinismo, os goldens, a evidência de 01/11 e a regressão do Presente estão em ordem.

**Números conferidos (relatório × recomputado):** 15 números ou grupos de números. **14 bateram.** O que não bateu foi a faixa de ações recusadas em `nov+bot` (M2), já corrigida em §9 e §19.

| # | Número | Recomputado de | Bateu? |
|---|---|---|---|
| 1 | Canhão, Aurora `nov+nov`: +12,1 pp [10,2; 14,1] | `-fights.csv` | sim |
| 2 | Sentença: Aurora `nov+nov` +40,4 pp; elite `nov+nov` +0,72 turno e +5,9 pp | `-fights.csv` | sim |
| 3 | Gaiola, Aurora `nov+nov`: −19,5 pp e +0,74 turno | `-fights.csv` | sim |
| 4 | Fio, Aurora `nov+nov`: −0,1 pp [−0,7; 0,4] | `-fights.csv` | sim |
| 5 | Linha de base: `nov+nov` chefe e `bot+bot` matilha (N, turnos, derrota, Vida) | `-fights.csv` | sim |
| 6 | Sincronia da Alvorada (i) / (ii): 64,7% / 60,0% | `alvorada-p19.csv` | sim |
| 7 | Jogadas e envios por luta em (i), e "um só inimigo vivo" 66,9% | `alvorada-p19.csv` | sim |
| 8 | Queda PASSA na D1-C e as 123 decisões D1-A a D1-E das duas eras | `d1-alternativas.csv` | sim (0 divergências) |
| 9 | D1-C/PS-2 C: 12 aptas, r 0,323; com o desconto, 0,337 | `d1-alternativas.csv` | sim |
| 10 | Ajustes Colmeia Bronze 3 e Martelo Bronze 5 | `-paridade.csv` dos ajustes | sim |
| 11 | Canhão em Ouro: 10,6% e 41,8% (e 10,7% e 41,7% em `nov+bot`) | `-metricas.csv` | sim |
| 12 | Marcas perdidas da Sentença nas 4 duplas | `-metricas.csv` | sim |
| 13 | Uso: Fornalha `bot+bot` 0,34; Sentença `nov+nov` 0,04 (as 26 razões) | `-paridade.csv` (jogadas por luta) | sim |
| 14 | Pior \|Δ mediana\| em `bot+bot`: 0,37 (Núcleo, matilha) | `-paridade.csv` | sim (0,368) |
| 15 | Recusas em `nov+bot`: "209–696 por célula" | `-metricas.csv` | **não**: era só o BASE; no ALT, 170–878 (M2, corrigido) |

Além da tabela, a auditoria refez os 13 vereditos D1-A de Voltéria, e todos batem.

**Achados e o que foi feito (Passo 5):**

| Id | Achado | Feito | Onde |
|---|---|---|---|
| M1 | Os comandos de reprodução estavam incompletos: faltavam as sementes (o padrão do código é 2.200, não 3.000) e as variáveis das outras medições | **Corrigido.** O §16 traz as variáveis exatas de cada medição, conferidas no cabeçalho de cada `.md` e no script do Passo 2, e diz o que não dá para confirmar | relatório §16 |
| M2 | A faixa de recusas em `nov+bot` era só a do BASE, e "parecidas nos dois braços" não vale em todos os pares | **Corrigido.** A faixa foi recomputada (BASE 209–696; ALT 170–878, mercado 162–367; 0,11–0,29 por luta). O texto cita os pares que diferem e traz a ressalva na PS-2, no achado 8 e na P24 (gravar a recusa por carta e o motivo) | relatório §9, §19, §20, §21 |
| M3 | A escolha das variantes não foi registrada antes de rodar, e "menor ajuste" era só o menor entre os testados | **Corrigido no texto.** O relatório declara a falta de registro prévio e traz a tabela por carta com campo, sentido e célula de origem (deduzida). O rótulo virou "menor ajuste **testado**", também nos comentários do catálogo (só comentários). Exemplos não testados: Martelo 3 → 4 e Alvorada 5 → 4. Os 75 arquivos são 69 variantes + 6 reexecuções em (ii). **Fica aberto:** o registro prévio não se recupera | relatório §13; `RulesetCatalogue.kt` (comentários) |
| B1 | O relatório e o texto gerado atribuíam à etapa um ajuste do `NOVATO` que é da Etapa 2 | **Corrigido.** O relatório e `SidegradeParityEvidence.kt` agora dizem "nenhum ajuste do NOVATO foi necessário nesta etapa". Os `.md` já gravados trazem a frase antiga (não regravados) | relatório §3, §4; `SidegradeParityEvidence.kt` |
| B2 | "Todas as que falham caem na derrota" é falso para a Queda | **Corrigido:** "8 das 9 pela derrota; a Queda pelos turnos (−0,71)" | relatório (topo); `RulesetCatalogue.kt` (comentário); KDoc de `SidegradeVerdicts` |
| B3 | O relatório não citava o perfil `BOT_UTILITY_CAT` nem `presente-bridge7/sidegrade-metricas.csv`; o KDoc de `CardSpecFields` citava um teste inexistente | **Corrigido** | relatório §3; `CardSpecFields.kt` (KDoc) |
| B4 | A trava de venda só olhava os `Sku` de carta | **Corrigido:** `gateViolations` vale para os `CardGrant` de todo `Sku` com `onSale` (pacotes e mundo inclusive), com caso negativo | `SidegradeSaleGateTest.kt` |
| B5 | Nos `-bot-ii`, o (3) aparecia PASSA sem `nov+nov` | **Corrigido no código:** o (3) não medido sai "—". O índice dos ajustes aceita "—". O §13 avisa que as linhas `-bot-ii` gravadas mostram PASSA sem medição | `SidegradeParityHarness.kt` (`Verdict.c3Measured`), `SidegradeParityEvidence.kt`; relatório §13 |
| B6 | A marca "frágil" não dizia qual critério é frágil | **Corrigido:** a marca diz "(2)" ou "(3)", com um teste novo. No relatório, Martelo, Colmeia e Alvorada estão como frágeis só no (3), com o (2) falhando com o IC inteiro fora | `SidegradeD1.kt`, `SidegradeD1Test.kt`; relatório §7 |
| B7 | `PlanSummary.weighted` usa os pesos do catálogo mesmo num planejamento com variante | **Documentado** com um comentário (diagnóstico; inerte no app). Nenhum comportamento mudou | `UtilityBotPlanner.kt` (comentário) |
| B8 | A Sincronia da Alvorada é inferida dos eventos, não lida do estado do motor (`partnerHitsThisTurn`). Segue a definição da Etapa 8, que a B9.8 manda, e é só relatório | **Registrado, aberto.** Sugestão: conferir contra o estado do motor numa amostra | — |
| B9 | A % de "um só inimigo vivo" mede jogadas da Alvorada, não lutas, como a B9.10 pede. O relatório já dizia isso (§10) | **Registrado:** desvio leve e declarado | — |
| B10 | O contador de empréstimos não tinha controle positivo | **Corrigido:** com a coleção do Presente (sem as C de Voltéria), uma rodada reduzida em Voltéria acusa empréstimos > 0, e a coleção da era dá 0 | `SidegradeParityReducedRunTest.kt` |
| B11 | Entregas de fechamento pendentes: ROADMAP, Floorplan, §16/§18, SHA do APK e `.claude/roadmap-hold` | **Em parte:** §16, §18, SHA do APK e Floorplan feitos no Passo 5. O ROADMAP e a remoção de `.claude/roadmap-hold` ficam com o orquestrador | relatório; `android/floorplan/` |
| B12 | O backup de entrada não tem `core/build.gradle.kts`; o desvio `SIDEGRADE_HEAP` só pôde ser conferido por leitura | **Registrado.** A leitura confirma que ele é inerte sem a variável. A bateria final rodou sem ela e com o mesmo resultado | — |

**Achado da auditoria sobre os ajustes:** não há evidência de que o `VolteriaCardsTest` tenha sido executado com cada configuração ajustada. A conferência de dominância dos ajustes que destravam (§13) foi manual, pelos números do catálogo. Como o teste só trava "A domina C" (P23), rodá-lo também não acusaria os casos "C domina A".

**A auditoria também confirmou os achados já declarados** (§19): o veredito decidido pela Aurora `nov+nov`, o `NOVATO` que quase não joga a Sentença (0,163–0,273 vez por luta nos 4 perfis; a faixa "0,15" do relatório inclui o mercado, 0,146), os ajustes que fazem a C dominar a A e os ~390 MB de evidência.

**O que ficou aberto depois do Passo 5:**
- M3: o registro prévio das variantes não se recupera; os ajustes continuam T.
- B8: conferir a Sincronia contra o estado do motor.
- B9: declarado, sem mudança.
- B12: só registrado.
- As evidências gravadas não foram regravadas. Elas guardam as frases antigas de B1 e B6 e o PASSA sem medição de B5; o texto novo só sai numa rodada nova.
- Com o orquestrador: o ROADMAP e `.claude/roadmap-hold`.

## 19. Achados que o autor precisa pesar

1. **O veredito de Voltéria é decidido inteiro pela Aurora em `nov+nov`.**
   - O braço BASE de `bot+bot` não perde em nenhum perfil: a derrota é 0,0% nas 5 lutas.
   - Das 20 células da linha de base, só a Aurora `nov+nov` (25,7%) tem poder de medida para derrota. Todas as outras ficam "sem poder de medida", inclusive as de `nov+bot` (≤ 0,4%).
   - As 9 falhas caem todas na Aurora `nov+nov`: 8 pela derrota, a Queda pelos turnos (−0,71). A Sentença também falha na elite `nov+nov`. Nenhuma carta sai do limite em `bot+bot`.
   - Na prática, os critérios de derrota medem o **perfil `NOVATO`** contra um chefe. "A dupla competente" só pesa nos turnos.
2. **As 4 aptas passam onde a medição quase não as vê.**
   - Em `nov+nov`, a Postura do Leão e o Elo (os A delas) saem 0,12–0,26 vez por luta, e as C saem o mesmo tanto. O Δ fica em ~0 porque a carta quase não entra em jogo.
   - Em `bot+bot` não há poder de medida para derrota, então elas passam só pelos turnos.
   - A marca "pouco uso" é uma razão C/A e não pega o caso "A e C quase nunca jogadas" (só a Fornalha leva a marca, em `bot+bot`, 0,34).
3. **A Sentença está quase sem teste em `nov+nov`.**
   - `PlayerProfiles.printedDamage` lê só `baseDamage`, e a Sentença tem `baseDamage` 0 em todos os ranks (o dano dela é o `delayedDamage`).
   - O `NOVATO` a joga 0,15–0,27 vez por luta, contra 3,46–7,89 da Prisão que ela substitui. Em ALT ele joga com uma carta a menos e compensa com Véu e Elo (Véu na Aurora 2,11 → 6,96).
   - Os +40,4 pp são, em boa parte, efeito do perfil. Dois ajustes à parte mostram isso:
     - `delayedDamage` 10 → 14 não muda nada: o `NOVATO` a joga 0,27 vez por luta, e o Δ fica em +40,2 pp;
     - `baseDamage` Bronze 0 → 4 faz o `NOVATO` jogá-la 3,79 vezes por luta, e o Δ cai para +27,3 pp.
   - Corrigir o perfil (contar `delayedDamage`) exige refazer a rodada principal e conferir de novo a regressão do Presente. Não foi feito, porque a B9.5 só manda ajustar o perfil em jogada inválida.
4. **Os ajustes que destravam mudam o desenho da carta.**
   - Vale para o menor ajuste **testado** (§13); valores não testados podem destravar com efeito menor. com a exceção "carregar é fundir" no Bronze (6 → 12, igual ao Impacto).
   - **Espelho:** o par que destrava faz o Espelho dominar o Véu no Bronze e na Prata.
   - **Núcleo** (Bronze 8 → 12) e **Queda** (sem Chamuscar e com 4 de Guarda no Bronze): o ajuste que destrava também deixa a C melhor que a A em tudo, nesse rank.
   - **Gaiola e Sentença:** nenhum ajuste testado destrava.
   - Só Martelo, Colmeia e Alvorada têm ajuste de um número, entre os testados, que destrava sem efeito colateral de dominância (§13).
5. **"Brasa 30%" é a passiva Brasa Crescente de Rhen** (`rhenBrasaMaxPct` = 30), não uma bênção. Isto corrige a nota da revisão de game design no contrato. O teórico do motor, com ela, dá os 94 do documento.
6. **`nov+bot`: de 162 a 878 ações recusadas por célula** (0,11–0,29 por luta; BASE 209–696, ALT 170–878 nas células do critério; §9, corrigido pela auditoria M2).
   - No BASE, todas são da Ponte Flamejante do `NOVATO` no solo. No ALT, a carta medida não é recusada fora da Alvorada; o CSV não diz de que carta são as outras recusas. O diagnóstico do Passo 2 aponta o motivo `ORIGIN_IN_TRANSIT`, mas o motivo não está gravado nos arquivos de evidência, só as contagens.
   - **As contagens mudam com a carta em `nov(R)+bot(I)`:** Fio Condutor de +54% a +67% (matilha, elite, chefe; +92% na guarda alta), Ignição de −25% a −28% (−19% na guarda alta) e Canhão, Núcleo, Queda e Martelo de −13% a −16% no chefe. Em `bot(R)+nov(I)`, ficam entre −1% e +4% fora da Alvorada.
   - Ficam fora do veredito (PS-2 A). Pesam se a PS-2 for para B ou C, no par da Alvorada, que é a carta recusada, e nas células em que o número de recusas muda entre os braços.
7. **A fração grátis com 4 aptas fica muito fora da faixa.** r = 155/160 = 0,969 (1,107 com a 1ª compra a 20). Só a D1-C com a PS-2 C chega a 12 aptas (r = 0,323; 0,337 com o desconto).
8. **Sob a PS-2 B, a Ignição sairia das aptas por menos de 0,01 turno.** Na Aurora `nov(R)+bot(I)`, o Δ mediana é +0,51 [0,46; 0,55] (+0,507 no CSV), e o limite é 0,5. Gaiola, Queda e Sentença também saem do limite em `nov+bot`. **Ressalva (auditoria M2):** essa célula tem 25% menos ações recusadas no ALT (572 → 429). Parte do Δ pode vir das recusas da Ponte do `NOVATO`, não da Ignição; a leitura da PS-2 B fica contaminada até a P24.
9. **Tamanho da evidência:** ~390 MB em `etapa-9-medicao/`. Os `-fights` dos 75 ajustes somam ~260 MB, e o da rodada principal 101 MB. Tudo é determinístico e pode ser regerado.
10. **Desvio do build:** `SIDEGRADE_HEAP`, opt-in, em `android/core/build.gradle.kts` (§16). Fora do contrato, mas inerte sem a variável.

## 20. Pendências novas

Propostas, na sequência do ROADMAP (a última aberta é a P19):

| Id | Pendência | Origem | Encaminhamento |
|---|---|---|---|
| P20 | O `NOVATO` escolhe ataque por `printedDamage` (só `baseDamage`) e quase não joga a Sentença (0,15–0,27 vez por luta). O veredito `nov+nov` dela mede o perfil, não a carta | Etapa 9, Passo 2 (§19, achado 3) | Etapa de medição própria: contar `delayedDamage` no perfil (só `src/test`), refazer a rodada principal de Voltéria e conferir a regressão do Presente byte a byte. O autor decide se vale antes da PS-1 |
| P21 | Os critérios de derrota só têm poder na Aurora `nov+nov`. `bot+bot` não perde em lugar nenhum (0,0% em todos os perfis), e o veredito vira "o `NOVATO` contra o chefe" | Etapa 9, Passo 2 (§19, achados 1 e 2) | Decisão do autor junto da D1 (D1-C/PS-2 C ou outro método, como mais sementes de chefe ou uma Vida de chegada menor). Sem mudar números de jogo |
| P22 | A marca "pouco uso" é uma razão C/A e não acusa o caso "A e C quase nunca jogadas" (Postura e Elo em `nov+nov`) | Etapa 9 (§19, achado 2) | Acrescentar um piso absoluto de jogadas por luta à marca, numa correção do harness. Só relatório, não muda veredito |
| P23 | O `VolteriaCardsTest` só trava "A domina C". Os ajustes que destravam Núcleo, Queda e Espelho fariam a C dominar a A num rank, e nenhum teste acusaria | Etapa 9, ajustes (§13) | Se a PS-5 for para B: acrescentar a trava do sentido inverso antes de gravar qualquer ajuste |
| P24 | `nov+bot`: o motor recusa de 162 a 878 ações do `NOVATO` por célula (0,11–0,29 por luta). No BASE, são todas da Ponte (`ORIGIN_IN_TRANSIT`, pelo diagnóstico do Passo 2). A contagem muda entre os braços em alguns pares (Fio até +67%, Ignição até −28%) | Etapa 9, Passo 2 e auditoria M2 (§9, §19, achados 6 e 8) | Corrigir o perfil `NOVATO` no solo (`src/test`: não jogar a Ponte em trânsito) antes de `nov+bot` entrar em qualquer veredito (PS-2 B/C). **Gravar nos CSVs a recusa por carta e por motivo**, nos dois braços (hoje só há a carta medida e o total) |
| P25 | Documentos: o "Brasa 30%" de cartas-mundos §7.1 é a Brasa Crescente (passiva), não uma bênção. A Gaiola segue como OP-4 "(O)" na §4.4, mas o código corta Carga desde o Bronze | Etapa 9 (B9.11, §12) e revisão GD 04/11 | Alinhar cartas-mundos §7.1 e §4.4 ao código, junto da P13 |
| P26 | A evidência da Etapa 9 pesa ~390 MB (os `-fights` dos ajustes, ~260 MB) | Etapa 9, Passo 2 | No fechamento da 0.6.0: decidir entre manter, compactar ou guardar só `.md` e `-paridade.csv` dos ajustes (tudo é regerável pela semente) |
| P27 | Desvio do build: `SIDEGRADE_HEAP`, opt-in, em `android/core/build.gradle.kts`, fora do contrato | Etapa 9, Passo 2 | A auditoria (Passo 4) confirmou por leitura que é inerte sem a variável: o backup não tem o `build.gradle.kts` para comparar (B12). A bateria final rodou sem a variável. Registrar no ROADMAP como ferramenta de medição |

Respondidas por esta etapa (o ROADMAP decide o fechamento):
- **P12:** resposta carta a carta em §11.
- **P19:** Sincronia de 64,7% com o bridge-8 e 60,0% com (g) = (h) = 0, com a variante válida. A Alvorada falha pelo `nov+nov` (§10).

## 21. Decisões do autor

Todas ficaram no padrão (A). Os números que informam cada uma:

| Id | Pergunta | Padrão aplicado | O que os dados dizem |
|---|---|---|---|
| **D1** | Qual tolerância de paridade vale? | D1-A é o veredito oficial; a loja do Presente não mudou | **Voltéria:** A 4 aptas (r 0,969); B 4 (0,969); C 5 (0,775); C/PS-2 C 12 (**0,323**); D 4 (0,969); E 5 (0,775). Com a 1ª compra a 20: 1,107 / 1,107 / 0,861 / 0,337 / 1,107 / 0,861. **Presente:** A 2 aptas; B 4 (+ Brado, Geada Protetora); C e D 3 (+ Brado); E 4 (+ Brado, Ponte de Geada). Com a loja mantida, r = 0,346, e só a D1-E devolve uma carta (Ponte de Geada: C = 300, r = 0,300). Pela regra estrita de eras §2.3 (só as que passam): r = 1,500 (A), 0,643 (B, E), 0,900 (C, D). Em Voltéria, nenhuma opção traz r para a faixa, exceto a D1-C com a PS-2 C. Lembrete: refazer o Presente com o bridge-8 (PB-6 B/C) pode mudar a D1 |
| **PS-1** | Ligar a venda das aptas agora? | **A: não.** Lista de aptas, comentários no catálogo e trava de venda | Com 4 aptas, a venda tiraria r(Voltéria) da faixa (0,969). Com `payable = false`, quem não paga ficaria com 2 cartas de 7 + N. A B só caberia na PA-1 com 12 ou 13 aptas |
| **PS-2** | `nov+bot` entra no veredito? | **A: não**, medido e relatado | **B:** a Ignição cairia por +0,51 turno na Aurora `nov(R)+bot(I)`, e Gaiola, Queda e Sentença também sairiam do limite em `nov+bot` (3 aptas). **C:** com a D1-C, 12 aptas (só a Sentença falha, +17,5 pp na Aurora `nov(R)+bot(I)`). `nov+bot` tem as recusas da Ponte do `NOVATO` (P24). **Ressalva:** a célula que derrubaria a Ignição na B tem 25% menos recusas no ALT (572 → 429); na mesma célula, o ALT da Fio tem 54% mais (572 → 878) (§9) |
| **PS-3** | Veredito da Alvorada | **A:** passa só se passar em (i) e (ii) → **FALHA** | (ii) é válida (Sincronia −4,7 pp [−5,1; −4,4]). A Alvorada passa em `bot+bot` em todas as configurações e falha pelo `nov+nov` (−5,6 pp). B e C dariam o mesmo resultado |
| **PS-4** | Com 2 ou mais falhas, r sai da faixa: o que fazer? | **A: nada nesta etapa** | 9 falhas: r = 0,969. A faixa pede 12 ou 13 aptas (12: 0,323; 11: 0,352, fora). Com a 1ª compra a 20: 12 → 0,337, 11 → 0,369. Os caminhos são PS-5 (ajustes), outra D1 ou rever P(Voltéria) (B) |
| **PS-5** | Aplicar os ajustes que destravam? | **A: não**, ficam como T à parte | Destravam, entre os ajustes testados (sem registro prévio da escolha, §13): Núcleo, Martelo, Colmeia e Alvorada (um número); Canhão, Queda e Espelho (dois números). Gaiola e Sentença, nenhum. Mesmo aplicando todos, seriam 4 + 7 = 11 aptas, ainda fora da faixa (0,352). Canhão, Núcleo, Queda e Espelho mexem na relação de dominância com a A (§13); o Canhão pede decidir a exceção "carregar é fundir" |

Pergunta da B9.9 que fica com o autor, sem bloquear: o (3) foi lido como "par = C contra o seu A". A leitura "duas cartas novas juntas no mesmo deck" não foi medida.

## 22. O que ficou de fora e os veredictos "condicionados ao bot"

- **Fora do escopo, como manda o contrato:**
  - cobrança, preço em reais, pacotes à venda e a loja publicada;
  - mudar o bot de produção (P15–P18);
  - refazer o Presente com o bridge-8 (PB-6 B/C);
  - mudar números de carta (PS-5 B), P(Voltéria), chaves ou o desconto da primeira compra (P13);
  - Teo, Maia e os casos OP-2, OP-5 e OP-6.
- **"Condicionado ao bot": nenhum veredito saiu com essa marca.** As células que decidem são todas de `nov+nov`.
  - A Sentença (P18), o Fio e a Ignição (P16) e a Alvorada (P19) passaram ou falharam em células que não dependem do bot.
  - A Ignição só sairia do limite numa célula com bot e com o humano em Rhen (`nov(R)+bot(I)`, Aurora, +0,51 turno), e essa célula está fora do veredito.
- **Não verificado:** nada em aparelho (§17). A medição é simulação. A auditoria (§18) e a bateria final (§16) rodaram: 665 + 51 + 343 testes, 0 falhas, lint 0 erros e 7 avisos, goldens idênticos.

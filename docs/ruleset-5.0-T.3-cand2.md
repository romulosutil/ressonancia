# Ruleset 5.0-T.3-cand2 — candidato "T3V2" (medição)

27/10/2026. Estudo de balanceamento sobre o APK 0.2.4 (ruleset 5.0-T.2). O candidato **5.0-T.3-cand2** (rótulo de harness `T3V2`) é a segunda iteração do T.3, construída a partir da recomendação ao autor do v1 (`docs/ruleset-5.0-T.3-candidato.md`, seção 7) e da decisão do autor sobre a semente variada no "Tentar de novo". O que ele contém, campo a campo, está em `analises/auditoria-2026-10-27/V2-relatorio-implementacao.md`. **Ele não é suportado, não é o default e nenhum caminho do app ou do servidor o escolhe.** T.1 e T.2 continuam congelados: os digests ficaram idênticos.

Os jogadores são **perfis simulados em JVM** (`bot`, `nov`, `coop`, `ego`, `caut` e as ablações `coopnb`, `coopne`, `coopni`). **Nada disso substitui partida humana nem teste em aparelho.** Nada foi jogado em telefone.

**Resultado em uma linha:** o T3V2 **não passa na regra de decisão P6**: **14 de 29 metas dentro da faixa** (exigido: 21; o v1 também teve 14, o T.2 teve 7) **e duas guardas violadas** (G3: mediana de Kael dos competentes caiu de 6 para 5; G6: Encontro de 3–4 turnos em 63,9%, mínimo 70%). A semente variada (R1) e a Carga 2 nos rastros funcionam; o Ímpeto do Rhen (E1) e o Elo +8 (E2) encurtam Kael e o Encontro, e o Ímpeto desfaz o ganho de cooperar (C1 de −0,49 no v1 para −0,26). Detalhes nas seções 4 a 8.

## 1. O que é o candidato (resumo; detalhes no relatório do V2)

Registro `RulesetCatalogue.rulesetT3Cand2`, versão `5.0-T.3-cand2`, conteúdo `0.3.0-cand2`, só em `candidateRulesets`. Valores contra o T.2 e o v1:

| Item | Campo | T.2 | v1 | **v2** |
|---|---|---:|---:|---:|
| M1a Encontro | Vida do Eco-Lobo | 55 | 65 | **65** (sem dessincronia: M1b retirado) |
| M2 Kael ×1,75 | 14 campos de dano | — | tabela do v1 | **igual ao v1** |
| M3 | Fúria começa no turno | 10 | 7 | **8** |
| M4 | Ressonância Dupla | 100 | 130 | **130** |
| M5 | Resistência dura até T+ | 2 | 3 | **3** |
| M6 | alvos por menor Vida | — | ligado | **retirado** (alvos padrão) |
| M7 | Carga de abertura de Kael nos rastros | 0 | 1 | **2** |
| M8 | Descansar: Centelha inicial / cura da Ponte / bônus da Ponte | 0 / 20 / 4 | 1 / 10 / 2 | **1 / 10 / 4** |
| R1 | semente variada no "Tentar de novo" | não | não | **sim** (decisão do autor) |
| E1 | Ímpeto do Rhen (Centelha própria se causou dano) | — | — | **a cada 2 turnos** |
| E2 | Elo | Bronze +4; Prata só promove Bronze | igual | **Bronze +8; Prata promove qualquer carta abaixo de Ouro** |
| E3 | Investida Prata/Ouro | — | — | **removem a Guarda antes do golpe** |

## 2. O que mudou no harness e nos scripts (somente teste)

- `CoopPlaytestHarness.kt`: um braço novo, **`V2-L2`** (T3V2 sem E1/E2/E3, com Ressonância 140), usado como degrau 2 da escada (seção 8). Nada mais mudou no código de teste; nenhum arquivo de `core/src/main`, `app`, `server` ou dos goldens foi tocado.
- `scripts/playtest/metas.py`: lê as colunas novas do CSV (`impetoR`, `promoFromSilver`, `guardRemoved`, `investidaPlayed`, `promoInvalid`, `promos`, `elo`; tolera CSV antigos sem elas), cura da Ponte 10 para todo braço `V2*` (F2), e calcula **E1, E2, E3** (tabela à parte, fora das 29). `scripts/playtest/arms_table.py`: linhas E1/E2/E3.
- Definições usadas (a regra do D1 não as fixa todas): **E1** = parcela de lutas de Kael (1ª tentativa) em que o Rhen usa o Supremo, nov+nov, na faixa 55–80%, **e** nenhum primeiro Supremo do bot+bot antes do T4; **E2** = Δ turnos `coopne+coopne` − `coop+coop` em Kael (≥ +0,15) **e** promoções inválidas por luta do coop+coop (todas as lutas, Encontro e Kael) ≤ 0,5; **E3** = Δ turnos `coopni` − `coop` ≥ +0,10 ou Δ Vida perdida ≥ +3 em Kael.

## 3. Linha de base reproduzida (P1)

- **150 seeds, 15 pares:** `identity_check.py` contra os CSV arquivados (`build/reports/pt3/regress/`): **T2** 18.000 lutas e 9.000 aventuras, **T3-MIN** 18.138 lutas e 9.000 aventuras, `identicas: True` nas quatro comparações (colunas originais, linha a linha).
- **600 seeds:** T2 e T3-MIN rodados de novo no harness atual (agora com 17 pares) dão o mesmo texto, meta a meta, que a tabela arquivada do v1 (`t3-resultados/metas-seeds600.md`): estados das 29 metas e números idênticos, 14 metas do T3-MIN. **Uma divergência de contagem na documentação do v1:** a seção 4 do doc do v1 dá 8 metas para o T.2; o script dá **7** com 600 seeds (e 8 com 150 seeds); a tabela abaixo usa o cálculo do script.

## 4. Resultado: T.2 × T3-MIN × T3V2 × metas do D1

Fonte: **seeds 1–600** (14 pares × 2 rotas × 2 fogueiras = 33.600 aventuras por braço; `coopnb/coopne/coopni` à parte, só para C6/E2/E3), rodada com 20% de ruído (seeds 1–150, 8.400 aventuras) e sonda de pressão (400 seeds, bot+bot). Intervalos: Wilson 95% para proporções; ±1,96·EP para médias pareadas. "1ª" = primeira tentativa. Competentes, egoístas e descuidados como no v1.

| Meta (alvo T.3-mínimo) | n | T.2 | T3-MIN | **T3V2** | Dentro? (T3V2) |
|---|---|---|---|---|---|
| A1 nov+nov derrota em Kael na 1ª (2–8%) | 2.400 | 0,08% | 10,92% | **3,88%** [3,17; 4,72] | sim |
| A2 nov+coop / nov+bot / caut+nov (cada 0,3–3%) | 2.400 cada | 0 / 0 / 0 | 4,88 / 1,54 / 0,08% | **0,38 / 0,17 / 0,00%** | não (dois abaixo) |
| A3 competentes, derrota na 1ª (≤0,3%) | 12.000 | 0% | 0% | **0%** [0; 0,03] | sim |
| A4 egoístas, Caído na 1ª (≥0,5%) | 9.600 | 0% | 0,28% | **0,10%** [0,06; 0,19] (derrota 0%) | não |
| A5 Caído em Kael, todos (1–4%) | 33.600 | 0,06% | 2,96% | **0,997%** [0,90; 1,11] | não (por 0,003 pp) |
| A6 Vida perdida de 140: bot / coop / ego / nov+nov | 2.400 cada | 27,6 / 39,0 / 21,9 / 65,1 | 41,1 / 52,4 / 35,3 / 89,9 | **43,3 / 50,2 / 35,3 / 81,2** | sim |
| A7 arco não concluído (≤0,05%) | 33.600 | 0 | 40 (0,119%) | **0** | sim |
| A8 Encontro: derrota e Caído 0; Vida perdida bot 6–9 / nov 14–20 | 33.600 | 0/0; 5,4 / 12,9 | 0/0; 5,7 / 13,8 | **0/0; 6,5 / 15,5** | sim |
| B1 Kael, competentes mediana 6, p90 ≤8; nov+nov mediana ≤8 | | 6 (7); 7 | 6 (7); 8 | **5 (6); 7** | não (mediana 5) |
| B2 Fúria executada: todos 5–12%, competentes ≤1% | 33.600 | 0% | 9,35% (comp. 2,12%) | **0,34%** (comp. 0,01%) | não (abaixo) |
| B3 lutas com ≥2 intenções de Kael na Fase 2 (≥80%) | 33.600 | 12,9% | 12,4% | **6,5%** | não |
| B4 sonda: turnos T4 sem dano (≤35%) | 1.600 | 51,9% | 18,1% | **26,1%** | sim |
| B5 Kael cancelado, % dos turnos (≤31%) | 191.480 turnos | 32,4% | 27,8% | **28,8%** | sim |
| B6 Vida perdida ego+ego − caut+caut (≥+18) | | +8,9 | +13,1 | **+15,4** | não |
| B7 Kael travado 3 turnos seguidos (0) | | 0 | 0 | **0** | sim |
| C1 coop+coop − ego+ego, Δ turnos (≤−0,50) | 2.400 | −0,31 | −0,49 | **−0,26 ±0,03** | não |
| C2 coop mais rápido / mais lento (≥50% / ≤15%) | 2.400 | 40,3 / 13,8% | 50,1 / 12,8% | **35,7 / 14,7%** | não |
| C3 C1 com 20% de ruído (≤−0,30) | 600 | −0,14 ±0,08 | −0,33 ±0,09 | **−0,22 ±0,09** | não |
| C4 coop − ego, Δ Vida perdida (≤+15) | 2.400 | +17,1 | +17,1 | **+14,99** | sim (por 0,01) |
| C6 sem Ponte (`coopnb`) − coop+coop, Δ turnos (≥0) | 2.400 | +0,29 | +0,29 | **+0,03 ±0,03** | sim (frágil) |
| C7 Ressonância, parcela do dano: coop+coop / todos (≤25% / ≤12%) | | 15,0 / 5,8% | 20,4 / 9,0% | **21,1 / 12,5%** | não (todos) |
| D1 sonda: sem dano com inimigo agindo, vila / rastros / Kael (≤5 / 30 / 35%) | 800 / 800 / 1.600 | 3,2 / 41,5 / 36,1% | 20,2 / 36,2 / 29,3% | **5,3 / 37,9 / 29,5%** | não |
| D2 sonda: dois lobos vivos e nenhum dano (0) | 436 turnos | 0 | 0 | **0** | sim (trivial) |
| D3 sonda: parcela do dano bruto no Rhen, vila / rastros / Kael | | 26,4 / 100 / 64,2% | 34,5 / 100 / 63,8% | **30,4 / 100 / 66,2%** | não |
| D4 sonda: alvo principal repete (queda ≥10 pp) | 2.567 pares | 52,2% | 57,0% (+4,7 pp) | **56,2%** (+4,0 pp) | não (piorou) |
| F1 Ponte − Descansar, Δ turnos (\|Δ\|≤0,12; cada ≥25%) | 16.800 | −0,32 (38 / 12%) | +0,20 (19 / 36%) | **+0,08 ±0,01** (Ponte mais rápida 21% / mais lenta 29%) | não (21% < 25%) |
| F2 cura da Ponte cobre toda a perda do encontro (≤60%) | | 95,5% | 55,9% | **54,3%** | sim |
| F3 derrotas em Kael, Descansar : Ponte (≤2 : 1) | | 2 : 0 | 342 : 323 | **53 : 62** | sim |
| F4 rastros − vila, Δ Vida perdida em Kael, bot+bot (6–15) | 2.400 | +0,0 | +3,9 | **+6,0** | sim (por 0,004) |
| **Metas dentro da faixa (de 29)** | | **7** | **14** | **14** | regra: ≥21 |

Observações:

- **Quatro metas estão no fio da navalha** (A5 0,997%, C4 +14,99, F4 +6,004, C6 +0,03): uma semente a mais ou a menos muda o placar em ±1. Isso não muda a decisão (faltam 7).
- **O risco ficou mais bem distribuído que no v1, mas continua concentrado nos descuidados.** Perdas na 1ª em Kael (T3V2): nov+nov 3,88%, nov+coop 0,38%, nov+bot 0,17%; ego e competentes, **0**. Caído na 1ª: nov+nov 9,5%. Com 20% de ruído o nov+nov perde 8,2% das lutas (v1: 22,3%; T.2: 0,8%), Caído 14,8% (v1: 35,0%), competentes 0 de 3.000 (v1: 2), arcos sem fim 0 de 8.400.
- **Kael ficou mais curto, não mais longo** (competentes, 1ª, média de turnos: T.2 5,92; v1 5,67; **v2 5,31**; 70% das lutas terminam em T5 ou antes, contra 26% no T.2). É isso que quebra B1/G3 e esvazia a Fúria no T8 (B2 0,34%).
- **A Ressonância não rende mais**: com Ressonância 130, coop+coop usa em 94% das lutas (88% no T.2), mas o ego+ego também passou de 22% para **50%**; a vantagem de cooperar na Ressonância caiu de 66 pp para 44 pp. Explicação da seção 6.

### Guardas

| Guarda | T.2 | T3-MIN | **T3V2** |
|---|---|---|---|
| G1 competentes: derrota ≤0,3% | ok (0) | ok (0) | **ok**: 0% na 1ª e 0 derrotas em qualquer tentativa (n=12.000) |
| G2 nenhuma luta no teto de 40 turnos; Kael travado 3 turnos | ok | ok | **ok**: 0 e 0 |
| G3 Kael competente: mediana 6, p90 ≤8 | ok | ok | **FALHA**: mediana **5**, p90 6 |
| G4 Ressonância ≤25% do dano no coop+coop; Supremo do Rhen do bot em ≥75% | ok | ok | **ok**: 21,1%; 99,9% |
| G5 `DuoPlaytestHarness` 0 violações em 800 seeds; digests T.1/T.2 idênticos | — | ok | **ok**: 0 violações em 800 seeds; `core:test` verde com os goldens inalterados (seção 11) |
| G6 Encontro: 0% de Caído e ≥70% em 3–4 turnos | **falha** (49,7%) | ok (72,8%) | **FALHA**: 0% de Caído, mas **63,9%** em 3–4 turnos |

(O T.2 já não cumpria G6; ela é uma guarda do candidato, não do default.)

## 5. Efeito de cada ablação (150 seeds, 17 pares, seeds pareadas; ruído 20% e sonda de 400 seeds para todos)

Δ são pareados contra o T3V2 (mesma seed, rota e fogueira), ±1,96·EP; "metas" é a contagem de 29 com 150 seeds (T3V2 = 14; as metas raras têm intervalos largos, então a contagem tem ±1–2 de ruído). Tabela completa: `analises/auditoria-2026-10-27/t3v2-resultados/bracos-ablacoes-seeds150.md` e `metas-seeds150-todos-os-bracos.md`.

| Braço | Metas | Guardas violadas | Efeito medido (contra o T3V2) |
|---|---:|---|---|
| **V2-noR1** (sem semente variada) | 14 | G3, G6 | Nada muda em 150 seeds; em **600 seeds** os arcos sem fim vão de **0 para 3 de 33.600** (0,009%) e as aventuras com ≥2 repetições de 0,02% para 0,07%. Veja seção 7. |
| **V2-noE1** (sem Ímpeto) | **17** | G3, G6 | Ganha A5, C1, C2, C3, C7; perde A6, C4. **C1 −0,31 → −0,59**, coop mais rápido em 55,5% (38,3%). Kael +0,38 turno no bot+bot, +0,47 no nov+nov, +0,11 no coop+coop. Supremo do Rhen no nov+nov 83% → 40%; ego+ego usa a Ressonância 26% (era 49%). A1 3,0 → 5,7%. |
| **V2-E1strong** (Ímpeto todo turno) | 12 | G3, G6 | Perde A1 (1,5%) e B4 (T4 sem dano 43,7% no bot+bot do harness). Supremo do nov+nov **97%** (acima da faixa), 1º U do bot em média T4,67. C1 −0,29. Pior que o modo fraco. |
| **V2-noE2** (Elo original) | 14 | G3 | G6 sobe a 71,6% (passa). C1 −0,31 → −0,23: o Elo +8 vale ~0,08 turno para o coop+coop; sem ele coop−coopne cai a +0,10 e C6 a +0,03. Kael sem mudança no bot+bot. |
| **V2-noE3** (Investida original) | 14 | G3, G6 | **Nenhum efeito mensurável em Kael** (Δ turnos +0,00 ±0,00 em todos os pares) e +0,02 ±0,00 no Encontro; Guardas removidas por luta no coop+coop 0,11 contra 0,03. A carta é inerte (seção 6). |
| **V2-noE** (sem E1, E2, E3) | 15 | **nenhuma** | Mediana de Kael volta a 6, G6 74,4%. Ganha A5, B1, C7; perde C4 e F4. Kael +0,34 turno no bot+bot, +0,22 no coop+coop. Único braço sem guarda violada. |
| **V2-F7** (Fúria no T7) | 15 | G3, G6 | Ganha A5. **B2 só vai a 2,62%** (meta 5–12%): a Fúria quase não aparece porque Kael acaba antes do T7. A1 5,3%. |
| **V2-C1** (Carga 1 nos rastros, em vez de 2) | 10 | G3, G6 | Perde A1 (1,7%), A6, C4 e **F4 (+4,9)**: a Carga 2 é o que leva F4 a +6,3. Sem efeito em C1. |
| **V2-M8b** (bônus da Ponte 2, sem Centelha em Descansar) | 14 | G3, G6 | F1 −0,12 (Ponte mais rápida em 25%, mais lenta em 15%): dentro do módulo, mas a Ponte não perde em ≥25% (continua F1 falho). Perde C4 e F4; ganha A5 e C7. Kael +0,15 turno no coop+coop e +5,2 de Vida perdida. |
| **V2-R140** (Ressonância 140) | 14 | G3, G6 | Quase nada: C1 −0,34 (−0,31), C7 22,4%. Dentro do v2, a Ressonância extra rende pouco porque o Ímpeto já levou até o ego a usá-la. |

## 6. E1, E2, E3 (fora da contagem das 29; 600 seeds)

| Meta | T.2 | T3-MIN | **T3V2** | Resultado |
|---|---|---|---|---|
| E1 Supremo do Rhen no nov+nov, Kael 1ª (55–80%) | 23,5% | 39,0% | **83,9%** [82,4; 85,3] | **não** (3,9 pp acima da faixa). Primeiro Supremo do bot+bot: média T4,87, mínimo T4, **antes do T4 em 0 de 2.398 lutas**: essa metade cumpre. Ímpeto concedido: 1,87 por luta do bot+bot. |
| E2 Δ turnos `coopne` − coop (≥ +0,15) | +0,04 | +0,02 | **+0,21 ±0,03** | sim |
| E2 promoções inválidas por luta, coop+coop (≤0,5) | 0,96 | 0,96 | **0,66** (Kael 0,88) | **não** (caiu de 0,96, mas não chega a 0,5). O Elo Prata fez 0,46 promoções Prata→Ouro por luta. |
| E3 Δ turnos `coopni` − coop (≥ +0,10) ou Δ Vida (≥ +3) | +0,80 / +20,2 | +0,80 / +22,9 | **+0,76 ±0,04 / +22,6 ±0,9** | sim, **mas a meta não mede a carta**: o T.2 já dá +0,80 e a ablação tira *toda* a Investida, não só o nicho "remove Guarda". |

Leitura:

- **E1, como foi implementado, passa o objetivo de identidade e perde o de cooperação.** O Ímpeto leva o Supremo do Rhen de 39% para 84% no nov+nov e do bot a T4,9 de média; mas a Ressonância Dupla exige os dois Supremos no mesmo turno, e com o Rhen pronto no T4 o egoísta passa a acertá-la por acidente (ego+ego 27% → 50%; coop+coop 91% → 94%, 600 seeds, `V2-noE` contra T3V2). O ganho de cooperar na Ressonância cai de 64 pp para 44 pp, e com 150 seeds o C1 vai de −0,59 (`V2-noE1`) a −0,31 (T3V2); com 600 seeds o T3V2 dá −0,26. Isso é medição; a explicação por sincronia dos Supremos é **(H)**, não isolada em braço próprio.
- **E1 também encurta tudo:** Kael −0,38 turno no bot+bot e −0,47 no nov+nov; o Encontro, +0,02. Foi isso (somado ao E2) que levou a mediana de Kael a 5 (G3).
- **E2 funciona como identidade** (Δ coopne +0,21; promoções inválidas −31%), mas o Elo +8 acelera o Encontro (G6 −5 pp) e é o maior responsável pelo G6 baixo: retirar só o E2 sobe G6 de 66,5% a 71,6% (retirar só o Ímpeto ou só a Investida sobe ~1,6 pp cada; 150 seeds).
- **E3 é inerte no estado atual:** o "nicho" da Investida (remover Guarda) só dispara contra a Sentinela dos rastros: 0,11 remoções por luta do coop+coop e **nenhum efeito em Kael**. Para ter nicho real a Investida precisaria de um alvo com Guarda em Kael ou no Encontro **(H)**; nada medido aqui o sustenta.

## 7. R1 e A7 (arcos sem fim)

| Braço (600 seeds, 33.600 aventuras) | Arcos sem fim | Aventuras com ≥1 / ≥2 repetições |
|---|---|---|
| T.2 | 0 | 0,0% / 0,00% |
| T3-MIN (v1, sem R1) | **40** (0,119%) | 1,2% / 0,39% |
| T3V2 sem R1 (`V2-noR1`) | **3** (0,009%) | 0,3% / 0,07% |
| **T3V2 (com R1)** | **0** | 0,3% / 0,02% |

**A7 vai a 0 com R1.** O v2 sem R1 já passa em A7 (0,009% ≤ 0,05%) porque Kael ficou bem menos letal que no v1; o R1 elimina os 3 restantes. Com 20% de ruído: 0 arcos sem fim em 8.400 (T3-MIN: 6). Efeito colateral medido: a repetição não é mais "mesma luta, mesmo erro". Com 20% de ruído (8.400 aventuras), as aventuras com ≥2 repetições caem de 25 (sem R1) para 8 (com R1), e as com ≥1 repetição ficam em 106 nos dois. R1 muda o GDD §10 e foi aprovado pelo autor.

## 8. Escada (P6 falhou): 2 degraus, 600 seeds

Guiada pelos dados do 150: o braço sem guarda violada é só o `V2-noE` (retira E1+E2+E3); o que mais aproxima a contagem sem o Ímpeto é recolocar C1–C3 pela Ressonância (V2-noE1 mostrou que sem Ímpeto o coop volta a −0,5/−0,6; V2-R140 mostrou que dentro do v2 a Ressonância extra quase não rende, então só faz sentido sem o Ímpeto).

| Braço | A1 | A5 | A7 | B1 | C1 / C2 / C3 | F1 | Metas (de 29) | Guardas violadas |
|---|---|---|---|---|---|---|---|---|
| T3V2 | 3,88% | 0,997% | 0 | 5 | −0,26 / 35,7% / −0,22 | +0,08 | **14** | G3, G6 |
| **Degrau 1: V2-noE** (sem E1, E2, E3) | 7,29% | 1,59% | 0 | 6 | −0,45 / 49,7% / −0,26 | +0,09 | **16** | nenhuma |
| **Degrau 2: V2-L2** (degrau 1 + Ressonância 140) | 7,29% | 1,59% | 0 | 5 (p90 7) | −0,52 / 52,9% / −0,35 | +0,11 | **18** | G3 |

Nenhum degrau chega a 21; o degrau 2 (18 metas) recompõe C1–C3 mas volta a violar G3 (mediana 5, 51% das lutas dos competentes terminam em T5 ou antes). **Parei no limite de 2 degraus.** Nenhum deles é recomendado: o que faltaria para 21 (A2, A4, B2, B3, B6, D1, D3, D4, F1) são justamente as metas que o v1 já mostrou não saírem por número, e várias estão a mais de 10 pontos do alvo.

## 9. Ruído humano, sonda de pressão, dupla local

- **Ruído 20%** (seeds 1–150, 8.400 aventuras): ver seção 4 (C3 −0,22 ±0,09; nov+nov 8,2% de derrotas; 0 arcos sem fim).
- **Sonda** (400 seeds, bot+bot, 1.600 lutas de Kael): Juízo executado/cancelado T.2 51,9/38,7%, v1 71,3/14,4%, **v2 62,7/24,8%**; turnos de Kael sem dano 49,1% (T.2 53,5%), no T4 26,1% (T.2 51,9%); D1 vila 5,3% (v1 20,2%): a dessincronização foi retirada; o Eco-Lobo 65 sozinho custa 2,1 pp (T.2 3,2%; M1a sozinho no v1: 5,8%); rastros 37,9%. Primeiro Supremo do Rhen: média T4,92 (T.2 5,67).
- **Dupla local** (`DuoPlaytestHarness`, 800 seeds, mesmas seeds): **0 violações** no T.2 de referência, no v1 e no v2. Aventuras derrotadas: T.2 **84**, v1 **216**, **v2 183**; derrotas de combate: T.2 347, v1 745, **v2 652**. Todas as derrotas do v2 são de pares com um jogador aleatório (183 de 183; no v1, 214 de 216 e 2 sem aleatório). O v2 corta pouco (−15% de aventuras derrotadas contra o v1) e continua 2,2 vezes o T.2.

## 10. Decisão (P6)

**Regra:** passa se todas as guardas G1–G6 valem **e** ≥21 de 29 metas estão dentro da faixa.

**O T3V2 não passa**: 14 de 29 metas (7 abaixo do mínimo) e G3 e G6 violadas. Continua só como candidato. O T.3 não vira default nem suportado. É um relatório de candidato para o autor.

Itens que funcionam e podem seguir: R1 (A7 de 40 para 0), Carga 2 nos rastros (F4 +3,9 → +6,0), Descansar com 1 Centelha e cura 10 sem o corte do bônus da Ponte (F2 54%, F3 53:62, F1 de +0,20 para +0,08), Fúria no T8 (competentes 0,01%), retirada de M1b e M6, Eco-Lobo 65.

## 11. Recomendação ao autor

Tudo abaixo vem das medições acima; o que for hipótese está marcado **(H)**.

1. **Não promover o T3V2.** Nem as 21 metas nem as guardas fecham, e a escada guiada pelos dados não chega lá (16–18).
2. **Retirar ou refazer o Ímpeto (E1).** Cumpre "Supremo do Rhen em 55–80%" por pouco (84%, acima), mas quebra o C1–C3 porque sincroniza o Rhen com a Ilsa e entrega a Ressonância ao egoísta (ego+ego 26% → 50%). **(H)** Um Ímpeto que não adiante o Supremo para o T4 (por exemplo, só depois de uma ação cooperativa, ou 1 Centelha só no primeiro turno) manteria a identidade sem dar a Ressonância de graça; o `EVERY_TURN` é pior (97%).
3. **Manter o Elo +8 / Prata promove qualquer carta (E2)** como identidade (Δ coopne +0,21; inválidas 0,96 → 0,66), mas compensar o efeito no Encontro. **(H)** Eco-Lobo 70 de Vida devolveria G6 acima de 70% (65 → 70 não foi medido; o Elo +8 custa ~5 pp de G6 e o v1 com 65 dava 72,8%). A meta de promoções inválidas (≤0,5) precisa de aviso/prévia (perfil `coopsafe`), não de número.
4. **Reescrever a Investida (E3) ou abandonar a meta.** O "remove Guarda" é inerte (0,11 por luta; Δ Kael 0,00). A meta E3 como escrita (tirar toda a Investida) é passada até pelo T.2 e não decide nada; trocar por "Δ do braço sem o nicho" **(H)**.
5. **Kael:** G3 exige mediana 6, mas o v2 deixa 70% das lutas dos competentes em ≤5 turnos (média 5,31). Sem E1/E2/E3 a média é 5,64 e a mediana 6, por um fio (47% ≤5). **(H)** Se o autor quiser Kael estável em 6, +5–8% de Vida de Kael (não medido) seria o parâmetro certo, em vez de reduzir cartas.
6. **Revisar a lista de metas, não só o ruleset.** A2 (caut+nov nunca perde: 0 em 2.400 em todos os braços), B3 (premissa de Fase 2 já refutada no v1), B2 (Fúria 5–12% convive mal com Kael de 5 turnos), D3/D4 e A4 não se movem com número. **(H)** Com essas seis fora, a mesma proporção (72%) sobre 23 metas seria ≥17: o V2-noE (16) ficaria a uma, o V2-L2 (18) passaria na contagem mas ainda viola G3. Mudar a régua depois do jogo é decisão do autor.
7. **Passos seguintes sugeridos, nesta ordem:** (a) decidir 2 e 4 (identidade do Rhen); (b) um candidato 3 = V2-noE + R1 + Carga 2 + Elo (E2) + Eco-Lobo 70 **(H)** com Ressonância 130–140, medido em 600 seeds; (c) só então teste com pessoas.

## 12. Como reproduzir

Ambiente (bash, a partir da raiz):

```bash
T=$PWD/.tooling; export JAVA_HOME="$T/jdk-21.0.12.1+1" PATH="$T/jdk-21.0.12.1+1/bin:$PATH" ANDROID_HOME="$T/android-sdk" ANDROID_USER_HOME="$T/android-user" GRADLE_USER_HOME="$T/gradle-user"; cd android
```

Pares: os 14 do v1 mais `coopnb+coopnb,coopne+coopne,coopni+coopni`:

```bash
PAIRS="bot+bot,nov+nov,nov+bot,bot+nov,coop+coop,ego+ego,coop+ego,ego+coop,caut+caut,coop+bot,bot+coop,nov+coop,caut+nov,ego+bot,coopnb+coopnb,coopne+coopne,coopni+coopni"
V2=V2-noR1,V2-noE1,V2-E1strong,V2-noE2,V2-noE3,V2-noE,V2-F7,V2-C1,V2-M8b,V2-R140
./gradlew --offline :core:pt3Playtest -Ppt3Out=build/reports/pt3/m2/s600 -Ppt3Variants=T2,T3-MIN,T3V2,V2-noR1,V2-noE,V2-L2 -Ppt3Seeds=600 -Ppt3Pairs=$PAIRS
./gradlew --offline :core:pt3Playtest -Ppt3Out=build/reports/pt3/m2/abl150 -Ppt3Variants=T2,T3-MIN,T3V2,$V2 -Ppt3Seeds=150 -Ppt3Pairs=$PAIRS
./gradlew --offline :core:pt3Playtest -Ppt3Out=build/reports/pt3/m2/abl150 -Ppt3Variants=T2,T3-MIN,T3V2,$V2 -Ppt3Seeds=150 -Ppt3Pairs=$PAIRS -Ppt3Noise=0.2
./gradlew --offline :core:pt3Playtest -Ppt3Out=build/reports/pt3/m2/noise -Ppt3Variants=T2,T3-MIN,T3V2,V2-noR1,V2-noE,V2-L2 -Ppt3Seeds=150 -Ppt3Pairs=$PAIRS -Ppt3Noise=0.2
```

Sonda (um rótulo por execução; copiar `probe_<rótulo>.json` para uma pasta):

```bash
ENEMY_PRESSURE_PROBE=1 ENEMY_PRESSURE_SEEDS=400 ENEMY_PRESSURE_RULESETS=T3V2 ./gradlew --offline :core:test --tests '*EnemyPressureProbeTest*' --rerun
```

Dupla local (0 violações exigidas; o resumo é regravado a cada execução, então copie `core/build/reports/pt2/summary-1-800.md`):

```bash
PT2_SEEDS=800 PT2_RULESET=5.0-T.3-cand2 PT2_LABEL=t3cand2 ./gradlew --offline :core:test --tests '*DuoPlaytestHarnessTest*' --rerun
```

Análise (a partir da raiz):

```bash
python -I -X utf8 scripts/playtest/identity_check.py <novo>/combats_T2.csv <arquivado>/combats_T2.csv
python -I -X utf8 scripts/playtest/metas.py <s600> T2,T3-MIN,T3V2 --noise-dir <noise> --probe <probes> --baseline T2
python -I -X utf8 scripts/playtest/arms_table.py <abl150> T2,T3-MIN,T3V2,$V2 --noise-dir <abl150> --probe <probes>
```

Portão de regressão (mudou código de teste: `V2-L2`):

```bash
BOT_DIGEST_SEEDS=200 BEHAVIOR_DIGEST_SEEDS=200 ./gradlew --offline cleanTest :core:test
```

Cada braço leva de 7 a 10 segundos (150 seeds) ou cerca de 30 segundos (600 seeds) com 12 núcleos. Saídas desta rodada (tabelas, sem CSV): `analises/auditoria-2026-10-27/t3v2-resultados/`.

## 13. O que foi e o que não foi verificado

- **Compilado e testado em JVM:** `:core:test` com `cleanTest`, `BOT_DIGEST_SEEDS=200 BEHAVIOR_DIGEST_SEEDS=200`: **202 testes, 2 ignorados (os mesmos de antes), 0 falhas**, depois da única alteração de código de teste (o braço `V2-L2`). Os goldens de `core/src/test/resources/digests` não foram tocados e os testes de digest passaram contra eles. `:server:test` e `:app:testDebugUnitTest` **não foram rodados nesta rodada** (nenhum arquivo deles mudou; o relatório do V2 registra 43 e 125 verdes).
- **Medido:** T.2, T3-MIN e T3V2 em 600 seeds; ruído 20% e sonda de 400 seeds para esses três (e para `V2-noR1`, `V2-noE`, `V2-L2` no 600); ablações V2 em 150 seeds com ruído e sonda; dupla local em 800 seeds (T.2, v1, v2).
- **Não medido, de propósito:** as ablações V2 em 600 seeds (só `V2-noR1`, `V2-noE` e `V2-L2`); qualquer valor marcado **(H)** acima (Eco-Lobo 70, Vida de Kael, Ímpeto de outro tipo, Investida com outro nicho); mais de 2 degraus de escada.
- **Não feito:** nada foi jogado em aparelho nem por pessoas; nenhum golden novo; GDD, README e `defaultRuleset` intactos; nenhum worktree ou branch criado; `app/` e `server/` e `core/src/main` não foram alterados.
- **Cuidados de leitura:** D2 "ok" é trivial (já era 0 no T.2); a contagem das metas em 150 seeds (usada nas ablações) tem ±1–2 de ruído, e quatro metas do T3V2 estão a menos de 0,5% do limite; a coluna "sonda" é bot+bot, não os perfis humanos; **a Ressonância vale 130 no v2 mas o ego+ego a usa em 50% das lutas**, número que o D1 não previa e que é a causa direta (medida em V2-noE1) da perda de C1–C3; as definições de E1 e E2 (seção 2) são minhas, não do D1; o T.2 de referência da dupla local (84 aventuras derrotadas) é o da execução de hoje.

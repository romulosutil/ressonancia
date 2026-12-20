# Quebra em Dupla — medição do `5.0-J.5` contra o `5.0-J.4`

Gerado por `DuoBreakMeasurementHarness` (`DUO_BREAK_MEASURE=1`). É **simulação** com perfis heurísticos, não partida com pessoas. Contrato: `docs/quebra-em-dupla-5.0-J.5.md` §9. As definições de perfis e métricas estão no topo do arquivo do harness.

## Critérios

| Critério | Alvo | Medido | Resultado |
|---|---|---|---|
| 1. Vida perdida na caravana e em Kael | `coop+coop` menor que `ego+ego` | caravana coop 42,2% × ego 29,0%, Δ 13,2 pp [12,5; 13,9]; kael coop 46,0% × ego 16,4%, Δ 29,6 pp [28,7; 30,5] | **FALHA** |
| 2. A quebra é uma escolha, em cada luta | `coop+coop` de 50% a 90% dos golpes carregados; `ego+ego` menos de 50% | vila coop 66,3% / ego 53,4%; rastros coop 2,2% / ego 31,0%; caravana coop 54,7% / ego 4,8%; ravinas coop 41,3% / ego 5,4%; sentinela coop 75,8% / ego 87,6%; kael coop 32,6% / ego 41,1% | **FALHA** |
| 3. O momento acontece | mediana de ao menos 1 golpe carregado por luta; 2 na caravana e em Kael, em toda dupla | vila 1,0 (todas); rastros 0,0 (coop+coop, ego+ego, nov+nov); caravana 1,0 (nov+nov, nov(R)+bot(I), bot(R)+nov(I)); ravinas 1,0 (ego+ego); sentinela 1,0 (todas); kael 2,0 (coop+coop, ego+ego, bot+bot, nov(R)+bot(I), bot(R)+nov(I)) | **FALHA** |
| 4. O Alfa não morre cedo | derrubado antes de resolver o 1º Chamado em até 25% das lutas, em toda dupla | vila pior 0,5% (nov+nov); caravana pior 4,0% (nov+nov); ravinas pior 1,1% (bot+bot) | **PASSA** |
| 5. Duração (mediana de turnos) | comuns 3–5, elite 4–6, Kael 6–8, nas duplas competentes | vila coop 4,0 / bot 4,0; rastros coop 4,0 / bot 3,0; caravana coop 5,0 / bot 5,0; ravinas coop 5,0 / bot 4,0; sentinela coop 5,0 / bot 5,0; kael coop 7,0 / bot 7,0 | **PASSA** |
| 6. Derrota de `nov+nov` em Kael, 1ª tentativa | no máximo 3 pontos acima da base J.4 refeita | J.4 28,9% → J.5 12,0%, Δ -16,9 pp [-19,3; -14,5], 1000 pares | **PASSA** |
| 7. Derrota de competentes em Kael | até 2% | coop+coop na luta isolada 0,0%; coop+coop na jornada 0,4%; bot+bot na luta isolada 0,0%; bot+bot na jornada 0,0% | **PASSA** |
| 8. Quedas da Ilsa no turno 2 da caravana | medidas e relatadas | coop+coop 0,0% (J.4 0,0%); ego+ego 0,0% (J.4 0,0%); nov+nov 0,0% (J.4 0,0%); bot+bot 0,0% (J.4 0,0%); nov(R)+bot(I) 0,0% (J.4 0,0%); bot(R)+nov(I) 0,0% (J.4 0,0%) | **MEDIDO (sem alvo)** |
| 9. Técnicas à venda em paridade D1-A no 5.0-J.5 | 18 de 18 | 15 de 18 passam | **FALHA** |

## Lutas, por dupla (J.4 → J.5)

As duplas de `coop` com `bot` não entram nos critérios: mostram o bot recebendo o sinal "Quebrar".

### vila: Lobo Alfa + Eco-Lobo

| Dupla | Turnos (mediana) | Vida perdida | Derrota | Golpes carregados (mediana) | Quebrados | Carregado morto sem quebra | Alfa morto cedo |
|---|---|---|---|---|---|---|---|
| `coop+coop` | 4,0 → 4,0 | 27,9% → 26,5% | 0,0% → 0,0% | 1,0 | 66,3% (908/1369) | 26,2% | 0,0% |
| `ego+ego` | 3,0 → 4,0 | 11,0% → 12,4% | 0,0% → 0,0% | 1,0 | 53,4% (535/1001) | 0,1% | 0,0% |
| `nov+nov` | 4,0 → 4,0 | 18,2% → 17,8% | 0,0% → 0,0% | 1,0 | 98,5% (985/1000) | 0,5% | 0,5% |
| `bot+bot` | 3,0 → 4,0 | 11,7% → 13,3% | 0,0% → 0,0% | 1,0 | 28,3% (288/1017) | 1,7% | 0,0% |
| `nov(R)+bot(I)` | 4,0 → 4,0 | 17,1% → 29,5% | 0,0% → 0,0% | 1,0 | 14,0% (142/1011) | 1,4% | 0,1% |
| `bot(R)+nov(I)` | 3,0 → 4,0 | 11,9% → 24,9% | 0,0% → 0,0% | 1,0 | 4,6% (46/1006) | 0,6% | 0,0% |
| `coop(R)+bot(I)` | 4,0 → 5,0 | 20,6% → 22,3% | 0,0% → 0,0% | 2,0 | 62,3% (968/1553) | 31,5% | 0,0% |
| `bot(R)+coop(I)` | 3,0 → 4,0 | 13,6% → 13,1% | 0,0% → 0,0% | 1,0 | 89,6% (938/1047) | 4,5% | 0,0% |

### rastros: Sentinela de Lasca + Eco-Lobo

| Dupla | Turnos (mediana) | Vida perdida | Derrota | Golpes carregados (mediana) | Quebrados | Carregado morto sem quebra | Alfa morto cedo |
|---|---|---|---|---|---|---|---|
| `coop+coop` | 4,0 → 4,0 | 23,7% → 22,1% | 0,0% → 0,0% | 0,0 | 2,2% (10/452) | 96,5% | — |
| `ego+ego` | 3,0 → 4,0 | 8,3% → 7,5% | 0,0% → 0,0% | 0,0 | 31,0% (9/29) | 69,0% | — |
| `nov+nov` | 4,0 → 4,0 | 15,1% → 13,1% | 0,0% → 0,0% | 0,0 | 0,0% (0/93) | 100,0% | — |
| `bot+bot` | 3,0 → 3,0 | 8,4% → 9,3% | 0,0% → 0,0% | 1,0 | 54,2% (537/990) | 43,0% | — |
| `nov(R)+bot(I)` | 4,0 → 4,0 | 15,6% → 12,9% | 0,0% → 0,0% | 1,0 | 6,0% (32/535) | 93,5% | — |
| `bot(R)+nov(I)` | 4,0 → 4,0 | 14,4% → 12,7% | 0,0% → 0,0% | 1,0 | 5,4% (30/557) | 94,6% | — |
| `coop(R)+bot(I)` | 4,0 → 4,0 | 21,8% → 19,6% | 0,0% → 0,0% | 1,0 | 19,6% (164/837) | 77,9% | — |
| `bot(R)+coop(I)` | 4,0 → 4,0 | 14,8% → 13,8% | 0,0% → 0,0% | 1,0 | 39,1% (356/911) | 60,5% | — |

### caravana: Lobo Alfa + Eco-Lobo + Eco-Lobo

| Dupla | Turnos (mediana) | Vida perdida | Derrota | Golpes carregados (mediana) | Quebrados | Carregado morto sem quebra | Alfa morto cedo |
|---|---|---|---|---|---|---|---|
| `coop+coop` | 5,0 → 5,0 | 47,6% → 42,2% | 0,0% → 0,0% | 2,0 | 54,7% (842/1539) | 31,8% | 0,0% |
| `ego+ego` | 4,0 → 5,0 | 21,6% → 29,0% | 0,0% → 0,0% | 2,0 | 4,8% (87/1823) | 40,4% | 0,0% |
| `nov+nov` | 5,0 → 5,0 | 36,5% → 32,1% | 0,0% → 0,0% | 1,0 | 93,0% (930/1000) | 4,0% | 4,0% |
| `bot+bot` | 5,0 → 5,0 | 18,2% → 27,0% | 0,0% → 0,0% | 2,0 | 1,2% (18/1535) | 32,9% | 0,0% |
| `nov(R)+bot(I)` | 5,0 → 5,0 | 29,1% → 41,2% | 0,0% → 0,0% | 1,0 | 27,0% (272/1009) | 1,3% | 0,3% |
| `bot(R)+nov(I)` | 5,0 → 5,0 | 24,2% → 39,5% | 0,0% → 0,0% | 1,0 | 4,0% (40/1010) | 1,1% | 0,1% |
| `coop(R)+bot(I)` | 5,0 → 6,0 | 38,2% → 35,3% | 0,0% → 0,0% | 2,0 | 53,6% (873/1629) | 30,6% | 0,0% |
| `bot(R)+coop(I)` | 5,0 → 5,0 | 26,1% → 24,6% | 0,0% → 0,0% | 1,0 | 80,2% (914/1139) | 11,5% | 0,0% |

### ravinas: Lobo Alfa + Sentinela de Lasca

| Dupla | Turnos (mediana) | Vida perdida | Derrota | Golpes carregados (mediana) | Quebrados | Carregado morto sem quebra | Alfa morto cedo |
|---|---|---|---|---|---|---|---|
| `coop+coop` | 5,0 → 5,0 | 44,6% → 34,6% | 0,0% → 0,0% | 2,0 | 41,3% (912/2209) | 49,3% | 0,0% |
| `ego+ego` | 4,0 → 4,0 | 22,8% → 20,7% | 0,0% → 0,0% | 1,0 | 5,4% (73/1343) | 25,1% | 0,0% |
| `nov+nov` | 4,0 → 5,0 | 35,1% → 19,9% | 0,0% → 0,0% | 2,0 | 94,4% (1888/1999) | 3,0% | 0,0% |
| `bot+bot` | 4,0 → 4,0 | 21,6% → 25,2% | 0,0% → 0,0% | 2,0 | 7,5% (128/1699) | 35,1% | 1,1% |
| `nov(R)+bot(I)` | 4,0 → 5,0 | 30,4% → 36,8% | 0,0% → 0,0% | 2,0 | 26,2% (542/2072) | 11,7% | 0,2% |
| `bot(R)+nov(I)` | 4,0 → 4,0 | 24,2% → 28,3% | 0,0% → 0,0% | 2,0 | 33,2% (688/2075) | 21,1% | 0,6% |
| `coop(R)+bot(I)` | 5,0 → 5,0 | 38,2% → 33,5% | 0,0% → 0,0% | 3,0 | 45,0% (1229/2733) | 42,8% | 0,0% |
| `bot(R)+coop(I)` | 4,0 → 4,0 | 25,2% → 19,6% | 0,0% → 0,0% | 2,0 | 63,4% (1389/2191) | 29,7% | 0,0% |

### sentinela: Sentinela Ancestral + Eco-Lobo

| Dupla | Turnos (mediana) | Vida perdida | Derrota | Golpes carregados (mediana) | Quebrados | Carregado morto sem quebra | Alfa morto cedo |
|---|---|---|---|---|---|---|---|
| `coop+coop` | 5,0 → 5,0 | 50,5% → 47,6% | 0,0% → 0,0% | 1,0 | 75,8% (985/1299) | 16,6% | — |
| `ego+ego` | 5,0 → 5,0 | 28,8% → 24,2% | 0,0% → 0,0% | 1,0 | 87,6% (1096/1251) | 12,4% | — |
| `nov+nov` | 6,0 → 6,0 | 64,3% → 59,5% | 1,5% → 0,2% | 1,0 | 74,4% (773/1039) | 25,6% | — |
| `bot+bot` | 5,0 → 5,0 | 28,8% → 24,4% | 0,0% → 0,0% | 1,0 | 77,2% (915/1185) | 14,1% | — |
| `nov(R)+bot(I)` | 6,0 → 6,0 | 54,6% → 50,7% | 0,1% → 0,1% | 1,0 | 51,7% (538/1040) | 10,2% | — |
| `bot(R)+nov(I)` | 5,0 → 5,0 | 47,9% → 44,8% | 0,0% → 0,0% | 1,0 | 48,3% (544/1126) | 11,2% | — |
| `coop(R)+bot(I)` | 6,0 → 6,0 | 50,1% → 44,8% | 0,0% → 0,0% | 1,0 | 79,0% (1027/1300) | 12,5% | — |
| `bot(R)+coop(I)` | 5,0 → 5,0 | 37,7% → 32,3% | 0,0% → 0,0% | 1,0 | 84,3% (1052/1248) | 13,1% | — |

### kael: Kael, General das Cinzas

| Dupla | Turnos (mediana) | Vida perdida | Derrota | Golpes carregados (mediana) | Quebrados | Carregado morto sem quebra | Alfa morto cedo |
|---|---|---|---|---|---|---|---|
| `coop+coop` | 7,0 → 7,0 | 49,4% → 46,0% | 0,0% → 0,0% | 2,0 | 32,6% (701/2148) | 16,0% | — |
| `ego+ego` | 7,0 → 7,0 | 19,9% → 16,4% | 0,0% → 0,0% | 2,0 | 41,1% (861/2093) | 16,7% | — |
| `nov+nov` | 8,0 → 8,0 | 51,9% → 39,8% | 0,1% → 0,0% | 3,0 | 71,8% (1845/2569) | 11,3% | — |
| `bot+bot` | 7,0 → 7,0 | 24,4% → 25,1% | 0,0% → 0,0% | 2,0 | 6,6% (118/1790) | 16,0% | — |
| `nov(R)+bot(I)` | 8,0 → 8,0 | 38,9% → 34,9% | 0,0% → 0,0% | 2,0 | 35,4% (804/2274) | 12,5% | — |
| `bot(R)+nov(I)` | 7,0 → 7,0 | 34,3% → 30,1% | 0,0% → 0,0% | 2,0 | 30,2% (690/2281) | 10,6% | — |
| `coop(R)+bot(I)` | 8,0 → 8,0 | 41,8% → 41,9% | 0,0% → 0,0% | 2,0 | 22,6% (544/2409) | 15,0% | — |
| `bot(R)+coop(I)` | 7,0 → 7,0 | 32,3% → 30,4% | 0,0% → 0,0% | 2,0 | 35,8% (728/2032) | 14,8% | — |

## Paridade D1-A das técnicas no `5.0-J.5`

| Técnica × carta-base | (1) Sem dominância | (2) Tolerância | (3) Chefe com novatos | D1-A | Detalhe |
|---|---|---|---|---|---|
| Gatilho Contínuo × Golpe de Forja | PASSA | PASSA | PASSA | **PASSA** | pior Δ mediana -0.15 t [-0.20; -0.11] (chefe, nov+nov); pior Δ derrota -1.3 pp [-2.6; -0.0] (chefe, nov+nov) |
| Onda do Sol Nascente × Golpe de Forja | PASSA | FALHA | FALHA | **FALHA** | pior Δ mediana -0.40 t [-0.44; -0.35] (chefe, nov+nov); pior Δ derrota 7.8 pp [6.3; 9.2] (chefe, nov+nov); fora: derrota chefe/nov+nov |
| Despertar Rubro × Clamor da Forja | PASSA | PASSA | PASSA | **PASSA** | pior Δ mediana -0.17 t [-0.21; -0.14] (chefe, bot+bot); pior Δ derrota 0.1 pp [-0.1; 0.3] (chefe, nov+nov) |
| Fortaleza da Terra × Muralha Rubra | PASSA | PASSA | PASSA | **PASSA** | pior Δ mediana 0.25 t [0.20; 0.30] (guarda_alta, bot+bot); pior Δ derrota 1.3 pp [0.5; 2.0] (chefe, nov+nov) |
| Cruz do Amanhecer × Clamor da Forja | PASSA | PASSA | PASSA | **PASSA** | pior Δ mediana -0.14 t [-0.18; -0.11] (chefe, bot+bot); pior Δ derrota -0.1 pp [-0.4; 0.2] (chefe, nov+nov) |
| Guarda Larga × Muralha Rubra | PASSA | PASSA | PASSA | **PASSA** | pior Δ mediana -0.47 t [-0.51; -0.43] (matilha, bot+bot); pior Δ derrota -0.1 pp [-1.0; 0.8] (chefe, nov+nov) |
| Corte do Ogro × Golpe de Forja | PASSA | PASSA | PASSA | **PASSA** | pior Δ mediana 0.11 t [0.09; 0.13] (chefe, nov+nov); pior Δ derrota 0.3 pp [-0.2; 0.8] (chefe, nov+nov) |
| Lâmina de Ferro Negro × Muralha Rubra | PASSA | PASSA | PASSA | **PASSA** | pior Δ mediana 0.09 t [0.06; 0.12] (guarda_alta, bot+bot); pior Δ derrota 0.2 pp [-0.4; 0.8] (chefe, nov+nov) |
| Vontade do Rei × Clamor da Forja | PASSA | PASSA | PASSA | **PASSA** | pior Δ mediana 0.10 t [0.05; 0.15] (chefe, bot+bot); pior Δ derrota -0.8 pp [-1.4; -0.3] (chefe, nov+nov) |
| Nevasca de Diamantes × Agulha de Cristal | PASSA | PASSA | PASSA | **PASSA** | pior Δ mediana -0.18 t [-0.21; -0.14] (matilha, bot+bot); pior Δ derrota 0.6 pp [-0.2; 1.3] (chefe, nov+nov) |
| Sentença da Aurora × Elo de Ressonância | PASSA | PASSA | PASSA | **PASSA** | pior Δ mediana -0.36 t [-0.40; -0.32] (chefe, bot+bot); pior Δ derrota 0.0 pp [-1.0; 1.0] (chefe, nov+nov) |
| Relicário de Cristal × Véu Espelhado | PASSA | PASSA | PASSA | **PASSA** | pior Δ mediana -0.09 t [-0.13; -0.06] (chefe, bot+bot); pior Δ derrota -1.0 pp [-2.3; 0.2] (chefe, nov+nov) |
| Dragão do Crepúsculo × Agulha de Cristal | PASSA | FALHA | FALHA | **FALHA** | pior Δ mediana -0.34 t [-0.38; -0.31] (chefe, bot+bot); pior Δ derrota 9.8 pp [8.1; 11.3] (chefe, nov+nov); fora: derrota chefe/nov+nov |
| Guardião Rubi × Véu Espelhado | PASSA | PASSA | PASSA | **PASSA** | pior Δ mediana -0.12 t [-0.16; -0.07] (chefe, nov+nov); pior Δ derrota -2.0 pp [-3.2; -0.8] (chefe, nov+nov) |
| Pacto Antigo × Elo de Ressonância | PASSA | PASSA | PASSA | **PASSA** | pior Δ mediana 0.09 t [0.04; 0.13] (guarda_alta, bot+bot); pior Δ derrota -0.1 pp [-1.1; 0.8] (chefe, nov+nov) |
| Transmutação de Batalha × Agulha de Cristal | PASSA | FALHA | PASSA | **FALHA** | pior Δ mediana -0.58 t [-0.61; -0.55] (matilha, bot+bot); pior Δ derrota -1.0 pp [-2.1; 0.0] (chefe, nov+nov); fora: turnos matilha/bot+bot |
| Muralha Alquímica × Véu Espelhado | PASSA | PASSA | PASSA | **PASSA** | pior Δ mediana -0.06 t [-0.11; -0.02] (chefe, nov+nov); pior Δ derrota -1.4 pp [-2.7; -0.2] (chefe, nov+nov) |
| Troca Equivalente × Elo de Ressonância | PASSA | PASSA | PASSA | **PASSA** | pior Δ mediana -0.15 t [-0.19; -0.11] (chefe, bot+bot); pior Δ derrota 0.4 pp [-0.6; 1.3] (chefe, nov+nov) |

## Tempo por plano do bot (5.0-J.5, nesta máquina, uma thread)

| Estados | N | bridge-8 mediana / p95 (µs) | bridge-9 mediana / p95 (µs) | Razão das medianas |
|---|---|---|---|---|
| todos os turnos, sem sinal | 114 | 515 / 928 | 516 / 891 | 1,00 |
| turnos com golpe carregado, sinal Atacar | 33 | 354 / 943 | 388 / 718 | 1,10 |
| turnos com golpe carregado, sinal Quebrar | 33 | 418 / 1071 | 540 / 1164 | 1,29 |

## Tempo da medição (12 threads)

| Bloco | Sementes | Tempo (s) | Estimativa para 1000 sementes (min) |
|---|---|---|---|
| Lutas (8 duplas × 6 lutas × 2 rulesets) | 1000 | 57,7 | 1,0 |
| Jornadas (3 duplas × 2 rulesets) | 1000 | 17,2 | 0,3 |
| Paridade (18 técnicas × 2 braços × 2 duplas) | 2400 | 466,5 | 3,2 |
| Total | — | 541,4 | 4,5 |

Erros de execução: nenhum.

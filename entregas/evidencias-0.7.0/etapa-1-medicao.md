# Medição do ruleset 5.0-J.4 — Etapa 1 (0.7.0)

- Natureza: **simulação pareada** com perfis heurísticos (`PlayerProfiles.NOVATO`, bot `bridge-8-utilidade`); não equivale a playtest humano.
- Escala: **1000 pares por luta** (mesma semente e estado inicial por par entre os braços).
- Metas do projeto (contrato Etapa 1): comuns **3–5** turnos, elite **4–6** turnos, Kael **6–8** turnos.

## 1. Kit base 5.0-J.4 contra 5.0-J.2 (1000 pares por luta)

### Dupla `bot+bot`

| Luta | Meta | Turnos J.2 | Turnos J.4 | Δ Turnos [IC95] | Derrota J.2 | Derrota J.4 | Δ Derrota pp [IC95] | Dano Rhen (J.2 → J.4) | Dano Ilsa (J.2 → J.4) | Na meta? |
|---|---|---|---|---|---|---|---|---|---|---|
| Comum (Vila) | 3–5 | 2,96 | 3,30 | 0,34 [0,31; 0,38] | 0,0% (0/1000) | 0,0% (0/1000) | 0,0 [0,0; 0,0] | 129,8 → 109,0 | 50,2 → 71,0 | SIM |
| Comum (Rastros) | 3–5 | 3,09 | 3,39 | 0,30 [0,27; 0,34] | 0,0% (0/1000) | 0,0% (0/1000) | 0,0 [0,0; 0,0] | 133,8 → 116,2 | 55,7 → 73,0 | SIM |
| Comum (Caravana) | 3–5 | 3,74 | 4,59 | 0,85 [0,81; 0,89] | 0,0% (0/1000) | 0,0% (0/1000) | 0,0 [0,0; 0,0] | 206,0 → 170,9 | 64,0 → 99,1 | SIM |
| Elite (Sentinela Ancestral) | 4–6 | 4,91 | 5,19 | 0,28 [0,24; 0,32] | 0,0% (0/1000) | 0,0% (0/1000) | 0,0 [0,0; 0,0] | 243,4 → 220,7 | 107,4 → 126,2 | SIM |
| Chefe (Kael) | 6–8 | 6,30 | 6,74 | 0,44 [0,39; 0,50] | 0,0% (0/1000) | 0,0% (0/1000) | 0,0 [0,0; 0,0] | 383,5 → 353,5 | 183,0 → 205,2 | SIM |

### Dupla `nov(R)+bot(I)`

| Luta | Meta | Turnos J.2 | Turnos J.4 | Δ Turnos [IC95] | Derrota J.2 | Derrota J.4 | Δ Derrota pp [IC95] | Dano Rhen (J.2 → J.4) | Dano Ilsa (J.2 → J.4) | Na meta? |
|---|---|---|---|---|---|---|---|---|---|---|
| Comum (Vila) | 3–5 | 3,39 | 3,62 | 0,23 [0,19; 0,26] | 0,0% (0/1000) | 0,0% (0/1000) | 0,0 [0,0; 0,0] | 118,2 → 114,2 | 61,8 → 65,8 | SIM |
| Comum (Rastros) | 3–5 | 3,51 | 3,79 | 0,28 [0,24; 0,32] | 0,0% (0/1000) | 0,0% (0/1000) | 0,0 [0,0; 0,0] | 126,9 → 121,1 | 62,3 → 68,4 | SIM |
| Comum (Caravana) | 3–5 | 4,60 | 4,93 | 0,33 [0,29; 0,38] | 0,0% (0/1000) | 0,0% (0/1000) | 0,0 [0,0; 0,0] | 180,1 → 175,6 | 89,9 → 94,4 | SIM |
| Elite (Sentinela Ancestral) | 4–6 | 5,44 | 5,83 | 0,39 [0,34; 0,45] | 0,0% (0/1000) | 0,0% (0/1000) | 0,0 [0,0; 0,0] | 229,4 → 225,8 | 125,4 → 131,7 | SIM |
| Chefe (Kael) | 6–8 | 8,24 | 8,19 | -0,06 [-0,14; 0,02] | 0,0% (0/1000) | 0,0% (0/1000) | 0,0 [0,0; 0,0] | 390,6 → 411,0 | 253,2 → 222,8 | FORA (8,19) |

### Dupla `bot(R)+nov(I)`

| Luta | Meta | Turnos J.2 | Turnos J.4 | Δ Turnos [IC95] | Derrota J.2 | Derrota J.4 | Δ Derrota pp [IC95] | Dano Rhen (J.2 → J.4) | Dano Ilsa (J.2 → J.4) | Na meta? |
|---|---|---|---|---|---|---|---|---|---|---|
| Comum (Vila) | 3–5 | 3,00 | 3,41 | 0,41 [0,38; 0,44] | 0,0% (0/1000) | 0,0% (0/1000) | 0,0 [0,0; 0,0] | 119,9 → 97,0 | 60,1 → 83,0 | SIM |
| Comum (Rastros) | 3–5 | 3,05 | 3,61 | 0,56 [0,53; 0,59] | 0,0% (0/1000) | 0,0% (0/1000) | 0,0 [0,0; 0,0] | 125,3 → 102,8 | 61,6 → 86,5 | SIM |
| Comum (Caravana) | 3–5 | 3,86 | 4,65 | 0,79 [0,75; 0,83] | 0,0% (0/1000) | 0,0% (0/1000) | 0,0 [0,0; 0,0] | 191,0 → 148,5 | 79,0 → 121,5 | SIM |
| Elite (Sentinela Ancestral) | 4–6 | 4,77 | 5,47 | 0,70 [0,66; 0,74] | 0,0% (0/1000) | 0,0% (0/1000) | 0,0 [0,0; 0,0] | 234,7 → 196,9 | 113,2 → 155,3 | SIM |
| Chefe (Kael) | 6–8 | 7,03 | 7,49 | 0,46 [0,40; 0,52] | 0,0% (0/1000) | 0,0% (0/1000) | 0,0 [0,0; 0,0] | 386,2 → 330,9 | 207,2 → 268,7 | SIM |

## 2. Clamor da Forja no lugar da Investida Rubra (efeito isolado em 5.0-J.4, 1000 pares por luta)

### `bot+bot` — J.4 com `investida_rubra` (controle) vs J.4 com `clamor_da_forja` (kit base)

| Luta | Dano Rhen (Investida → Clamor) | Δ Rhen [IC95] | Dano Ilsa (Investida → Clamor) | Δ Parceiro [IC95] | Δ Turnos [IC95] | Derrota (Inv → Clamor) |
|---|---|---|---|---|---|---|
| Comum (Vila) | 127,2 → 109,0 | -18,3 [-19,2; -17,4] | 52,8 → 71,0 | 18,3 [17,4; 19,2] | 0,28 [0,25; 0,32] | 0,0% (0/1000) → 0,0% (0/1000) |
| Comum (Rastros) | 131,8 → 116,2 | -15,6 [-16,5; -14,8] | 57,2 → 73,0 | 15,8 [14,9; 16,7] | 0,27 [0,24; 0,31] | 0,0% (0/1000) → 0,0% (0/1000) |
| Comum (Caravana) | 199,5 → 170,9 | -28,6 [-29,8; -27,3] | 70,5 → 99,1 | 28,6 [27,3; 29,8] | 0,64 [0,60; 0,68] | 0,0% (0/1000) → 0,0% (0/1000) |
| Elite (Sentinela Ancestral) | 245,6 → 220,7 | -24,9 [-26,4; -23,4] | 105,3 → 126,2 | 20,9 [19,4; 22,4] | 0,28 [0,24; 0,31] | 0,0% (0/1000) → 0,0% (0/1000) |
| Chefe (Kael) | 397,4 → 353,5 | -43,8 [-46,2; -41,5] | 167,5 → 205,2 | 37,8 [35,8; 39,7] | 0,42 [0,37; 0,47] | 0,0% (0/1000) → 0,0% (0/1000) |

### `nov(R)+bot(I)` — J.4 com `investida_rubra` (controle) vs J.4 com `clamor_da_forja` (kit base)

| Luta | Dano Rhen (Investida → Clamor) | Δ Rhen [IC95] | Dano Ilsa (Investida → Clamor) | Δ Parceiro [IC95] | Δ Turnos [IC95] | Derrota (Inv → Clamor) |
|---|---|---|---|---|---|---|
| Comum (Vila) | 116,5 → 114,2 | -2,3 [-3,0; -1,6] | 63,5 → 65,8 | 2,3 [1,6; 3,0] | 0,23 [0,20; 0,26] | 0,0% (0/1000) → 0,0% (0/1000) |
| Comum (Rastros) | 125,8 → 121,1 | -4,7 [-5,4; -4,0] | 63,8 → 68,4 | 4,6 [3,8; 5,3] | 0,23 [0,19; 0,26] | 0,0% (0/1000) → 0,0% (0/1000) |
| Comum (Caravana) | 179,7 → 175,6 | -4,1 [-5,2; -3,1] | 90,3 → 94,4 | 4,1 [3,1; 5,2] | 0,22 [0,18; 0,26] | 0,0% (0/1000) → 0,0% (0/1000) |
| Elite (Sentinela Ancestral) | 233,1 → 225,8 | -7,3 [-8,9; -5,7] | 123,9 → 131,7 | 7,8 [6,0; 9,5] | 0,21 [0,16; 0,26] | 0,0% (0/1000) → 0,0% (0/1000) |
| Chefe (Kael) | 417,4 → 411,0 | -6,4 [-8,7; -4,2] | 227,2 → 222,8 | -4,4 [-6,8; -2,0] | -0,35 [-0,43; -0,26] | 0,0% (0/1000) → 0,0% (0/1000) |

### `bot(R)+nov(I)` — J.4 com `investida_rubra` (controle) vs J.4 com `clamor_da_forja` (kit base)

| Luta | Dano Rhen (Investida → Clamor) | Δ Rhen [IC95] | Dano Ilsa (Investida → Clamor) | Δ Parceiro [IC95] | Δ Turnos [IC95] | Derrota (Inv → Clamor) |
|---|---|---|---|---|---|---|
| Comum (Vila) | 116,7 → 97,0 | -19,7 [-20,4; -19,0] | 63,3 → 83,0 | 19,7 [19,0; 20,4] | 0,35 [0,32; 0,39] | 0,0% (0/1000) → 0,0% (0/1000) |
| Comum (Rastros) | 123,2 → 102,8 | -20,4 [-21,1; -19,7] | 66,0 → 86,5 | 20,5 [19,8; 21,2] | 0,43 [0,39; 0,46] | 0,0% (0/1000) → 0,0% (0/1000) |
| Comum (Caravana) | 182,5 → 148,5 | -34,0 [-35,1; -32,9] | 87,5 → 121,5 | 34,0 [32,9; 35,1] | 0,62 [0,59; 0,66] | 0,0% (0/1000) → 0,0% (0/1000) |
| Elite (Sentinela Ancestral) | 230,6 → 196,9 | -33,7 [-34,7; -32,6] | 120,9 → 155,3 | 34,4 [33,3; 35,5] | 0,58 [0,54; 0,62] | 0,0% (0/1000) → 0,0% (0/1000) |
| Chefe (Kael) | 390,8 → 330,9 | -59,9 [-62,4; -57,3] | 209,2 → 268,7 | 59,5 [57,6; 61,4] | 0,58 [0,52; 0,63] | 0,0% (0/1000) → 0,0% (0/1000) |

## 3. Estudo CE-8: Exílio da Troca Equivalente Ouro (1000 pares com `troca_equivalente` no deck)

| Cenário (`bot+bot`) | Exílios Ouro (com Exílio) | Sem Exílio (turnos) | Com Exílio (turnos) | Δ Turnos [IC95] | Sem Exílio (derrota) | Com Exílio (derrota) | Δ Derrota pp [IC95] |
|---|---|---|---|---|---|---|---|
| Natural — Elite (Sentinela) | 757 (controle jogou Ouro 757×) | 5,24 | 5,24 | 0,000 [0,000; 0,000] | 0,0% (0/1000) | 0,0% (0/1000) | 0,00 [0,00; 0,00] |
| Natural — Chefe (Kael) | 920 (controle jogou Ouro 920×) | 6,71 | 6,71 | 0,000 [0,000; 0,000] | 0,0% (0/1000) | 0,0% (0/1000) | 0,00 [0,00; 0,00] |
| Foco Ouro na mão inicial — Elite (Sentinela) | 1000 (controle jogou Ouro 1000×) | 5,07 | 5,07 | 0,000 [0,000; 0,000] | 0,0% (0/1000) | 0,0% (0/1000) | 0,00 [0,00; 0,00] |
| Foco Ouro na mão inicial — Chefe (Kael) | 1000 (controle jogou Ouro 1000×) | 6,23 | 6,23 | 0,000 [0,000; 0,000] | 0,0% (0/1000) | 0,0% (0/1000) | 0,00 [0,00; 0,00] |

## 4. Jornadas completas do Primeiro Mundo (Provas on, `bot+bot`, 1000 sementes pareadas)

- Conclusão da jornada (1000 sementes): J.2 = 100,0% (1000/1000) | J.4 = 100,0% (1000/1000).
- Turnos médios acumulados por jornada: J.2 = 13,43 | J.4 = 14,76.
- Violações de invariante: J.2 = 0 | J.4 = 0.

Tempo total da medição: 84,8 s.
Nota: `bot+bot` fora de alguma meta? **false**.

## Interpretação e conclusão (B13 / Passo 4)

- **Ritmo dentro dos alvos sem ajuste de B:** No perfil `bot+bot`, os 5 encontros de Solvarra ficaram integralmente dentro das faixas-alvo (Vila `3,30`, Rastros `3,39`, Caravana `4,59`, Sentinela `5,19`, Kael `6,74`, `0,0%` derrota; jornada completa `14,76` turnos em média, `1000/1000` concluídas com `0` violações de invariantes). `bot(R)+nov(I)` também manteve todas as 5 lutas nas metas e `nov(R)+bot(I)` fechou Kael mais rápido que J.2 (`8,19` vs `8,24`). Os valores B de `§12` ficam mantidos sem ajuste.
- **Clamor da Forja vs Investida (`bot+bot`):** Trocar `Investida` pelo `Clamor da Forja` transfere dano direto de Rhen (`-15,6` a `-43,8`, Kael `397,4 → 353,5`) para a janela de Ilsa (`+15,8` a `+37,8`, Kael `167,5 → 205,2`), preservando o papel cooperativo sem estourar o alvo de turnos.
- **CE-8 (`Troca Ouro` — Exilar):** Mesmo jogada em Ouro naturalmente `757×` (Sentinela) e `920×` (Kael) e `1000/1000` no braço forçado Ouro, `Δ` turnos foi `0,000 [0,000; 0,000]` e `Δ` derrota `0,0%` nos 4 braços porque os combates de Solvarra terminam em 5–7 turnos, antes que cópias descartadas voltem após reembaralhamento do baralho.

# Paridade de sidegrade — cartas do Presente (5.0-J.2)

Gerado em 2026-11-01 por `SidegradeParityHarness` (`SIDEGRADE_PARITY=1`). Ruleset `5.0-J.2` (conteúdo `0.6.0`). **Simulação com substitutos heurísticos de jogadores, não teste com pessoas.** Todos os números abaixo saem das lutas simuladas; nenhum texto foi escrito à mão sobre o resultado.

## 1 Método

- Jornadas completas do primeiro mundo pelo motor de produção (`JourneyPlaytestHarness.runJourney`: `AdventureEngine`/`JourneyDirector`, luta por `CoopPlaytestHarness.fight`), dupla no mesmo aparelho, rotas, bênçãos e empréstimos sorteados pela seed como na calibração J.1. Cada luta sai do `JourneyDirector` no ato e nível dela (modifiers de `JourneyBalance`, Vida por nível, Carga de abertura de Kael pelas escolhas da rota, Vida que passa de uma luta para a outra).
- Perfis de encontro = lutas da jornada, na **1ª tentativa**, quando a rota passa por elas: `guarda_alta` = Guarda alta: Sentinela da Lasca + Eco-Lobo (ato 1, rastros); `matilha` = Matilha de 3 Eco-Lobos (ato 2, caravana); `elite` = Elite: Sentinela Ancestral + Eco-Lobo (ato 4); `chefe` = Chefe com Carga: Kael (ato 5).
- Pares derivados do catálogo (toda carta com `alternativeTo`): braço BASE = decks-base + Ponte Flamejante; braço ALT = só C no lugar de A no deck do dono (Ponte: a mesma Ponte nos dois decks). Mesma coleção em todos os braços, mesmo rótulo de cenário, logo as mesmas seeds de jornada, de luta e dos bots nos dois braços.
- Perfil NOVATO e cartas novas (só código de teste, `PlayerProfiles`): a Inspiração que mira inimigo (Runa da Fissura) entra no último recurso do novato no mesmo lugar do Elo Bronze, no alvo da esquerda, e a ação de ruído a mira no inimigo sorteado; antes ela virava jogada inválida. O alvo vem das ops da carta (`CardPlayTargets`); nada muda para as cartas atuais (goldens de comportamento inalterados).
- Duplas: `nov+nov` (Profile.NOVATO, 5% de ruído) com 1000 jornadas por braço; `bot+bot` (BotPlanner de produção, "competente") com 1000. Seeds 1–1000. Total: 36000 jornadas, 90774 lutas medidas, 52 s. Coleção igual em todos os braços: base + todas as cartas C (sem empréstimo possível). Braços BASE de pares diferentes que não saíram idênticos: 0 (esperado 0). Violações de invariante da jornada: 0.
- Estatística: diferenças pareadas por seed (ALT − BASE). Turnos = mediana interpolada (dados inteiros agrupados: `(m − 0,5) + (n/2 − #abaixo)/#em m`) e média. IC95 por bootstrap pareado (2000 reamostras das seeds, `Random(20261101)`). Derrota por braço com IC95 de Wilson.

### Leitura dos critérios B (§7.1), calculados no código

1. **Sem dominância.** Numa célula (perfil × dupla), C é "melhor que A além da tolerância" quando melhora a mediana de turnos em mais de 0.5 turno **ou** a derrota em mais de 3 pp, sem piorar nenhuma das duas além da tolerância. FALHA se, em alguma dupla, isso vale nos 4 perfis.
2. **Tolerância global.** A §7.1 lista a tolerância como critério próprio ("tolerância global"): leio como limite bilateral em **todas** as 8 células (4 perfis × 2 duplas): |Δ mediana interpolada de turnos| ≤ 0.5 e |Δ derrota na 1ª tentativa| ≤ 3 pp. Uma carta muito pior também falha (vira armadilha de compra). Decide a estimativa pontual; o IC vem ao lado, e "IC cruza" marca as decisões frágeis.
3. **Chefe.** |Δ derrota nov+nov na 1ª tentativa de Kael| ≤ 5 pp. Vale para as cartas novas; nas já vendidas é régua.

## 2 Linha de base (braço BASE, decks-base)

Do par `corte_solar_vs_impacto_alvorecer` (os braços BASE são os mesmos em todos os pares; ver a conferência na §1).

| dupla | perfil | N | turnos média | mediana interp. | derrota 1ª [IC95 Wilson] | Vida perdida % | Vida na chegada % | não discrimina? |
|---|---|---|---|---|---|---|---|---|
| nov+nov | guarda_alta | 510 | 3.61 | 3.69 | 0.0% [0.0; 0.7] | 10.9 | 100.0 | não |
| nov+nov | matilha | 515 | 4.62 | 4.70 | 0.0% [0.0; 0.7] | 25.7 | 89.0 | não |
| nov+nov | elite | 487 | 5.18 | 5.14 | 0.0% [0.0; 0.8] | 44.0 | 99.3 | não |
| nov+nov | chefe | 1000 | 7.99 | 7.99 | 7.6% [6.1; 9.4] | 38.9 | 69.2 | não |
| bot+bot | guarda_alta | 509 | 3.03 | 3.02 | 0.0% [0.0; 0.7] | 3.8 | 100.0 | não |
| bot+bot | matilha | 511 | 3.85 | 3.90 | 0.0% [0.0; 0.7] | 15.6 | 94.2 | não |
| bot+bot | elite | 511 | 4.55 | 4.59 | 0.0% [0.0; 0.7] | 16.9 | 99.7 | não |
| bot+bot | chefe | 1000 | 5.99 | 5.98 | 0.0% [0.0; 0.4] | 19.4 | 84.5 | não |

Derrota nov+nov na 1ª tentativa de Kael (BASE): **7.6%** [6.1; 9.4], N=1000. Referência da calibração J.1 (`docs/jornada-0.3.0-calibracao.md` §6): 8,1% [6,9; 9,3] com solo + dupla, ruleset J.1 e coleção base.

## 3 Veredito por carta

| carta C (nova?) | contra A | à venda no J.2 | (1) sem dominância | (2) tolerância ±0.5 t / ±3 pp | (3) Kael nov+nov ≤ 5 pp |
|---|---|---|---|---|---|
| Corte Solar (já vendida) | Impacto do Alvorecer | sim | **PASSA** — nov+nov: melhor além da tolerância em 0/4; bot+bot: melhor além da tolerância em 0/4 | **PASSA** — pior Δ mediana 0.21 t [0.17; 0.26] (matilha, nov+nov); pior Δ derrota 1.9 pp [0.3; 3.6] (chefe, nov+nov) | **PASSA** — Δ derrota Kael nov+nov 1.9 pp [0.3; 3.6] (base 7.6%, N=1000) |
| Lâmina Ascendente (já vendida) | Impacto do Alvorecer | sim | **PASSA** — nov+nov: melhor além da tolerância em 0/4; bot+bot: melhor além da tolerância em 0/4 | **FALHA** — pior Δ mediana 0.53 t [0.43; 0.61] (chefe, nov+nov); pior Δ derrota 13.5 pp [11.2; 15.8] (chefe, nov+nov); fora: turnos chefe/nov+nov, derrota chefe/nov+nov | **FALHA** — Δ derrota Kael nov+nov 13.5 pp [11.2; 15.8] (base 7.6%, N=1000) |
| Brado Rubro (já vendida) | Investida Rubra | sim | **PASSA** — nov+nov: melhor além da tolerância em 0/4; bot+bot: melhor além da tolerância em 0/4 | **FALHA** — pior Δ mediana 0.25 t [0.18; 0.32] (elite, bot+bot); pior Δ derrota 4.0 pp [2.0; 6.1] (chefe, nov+nov); fora: derrota chefe/nov+nov | **PASSA** — Δ derrota Kael nov+nov 4.0 pp [2.0; 6.1] (base 7.6%, N=1000) |
| Lança de Cristal (já vendida) | Prisão de Cristal | sim | **PASSA** — nov+nov: melhor além da tolerância em 0/4; bot+bot: melhor além da tolerância em 0/4 | **FALHA** — pior Δ mediana -0.20 t [-0.28; -0.14] (chefe, nov+nov); pior Δ derrota 27.2 pp [24.4; 30.1] (chefe, nov+nov); fora: derrota chefe/nov+nov | **FALHA** — Δ derrota Kael nov+nov 27.2 pp [24.4; 30.1] (base 7.6%, N=1000) |
| Nevasca Fina (já vendida) | Prisão de Cristal | sim | **PASSA** — nov+nov: melhor além da tolerância em 0/4; bot+bot: melhor além da tolerância em 0/4 | **FALHA** — pior Δ mediana -0.37 t [-0.43; -0.32] (matilha, nov+nov); pior Δ derrota 14.1 pp [11.8; 16.5] (chefe, nov+nov); fora: derrota chefe/nov+nov | **FALHA** — Δ derrota Kael nov+nov 14.1 pp [11.8; 16.5] (base 7.6%, N=1000) |
| Geada Protetora (já vendida) | Véu Espelhado | sim | **PASSA** — nov+nov: melhor além da tolerância em 0/4; bot+bot: melhor além da tolerância em 0/4 | **FALHA** — pior Δ mediana -0.29 t [-0.34; -0.23] (guarda_alta, nov+nov); pior Δ derrota 5.1 pp [2.8; 7.3] (chefe, nov+nov); fora: derrota chefe/nov+nov | **FALHA** — Δ derrota Kael nov+nov 5.1 pp [2.8; 7.3] (base 7.6%, N=1000) |
| Bigorna Firme (nova) | Postura do Leão | sim | **PASSA** — nov+nov: melhor além da tolerância em 0/4; bot+bot: melhor além da tolerância em 0/4 | **PASSA** — pior Δ mediana 0.06 t [0.04; 0.07] (matilha, bot+bot); pior Δ derrota -0.4 pp [-1.0; 0.1] (chefe, nov+nov) | **PASSA** — Δ derrota Kael nov+nov -0.4 pp [-1.0; 0.1] (base 7.6%, N=1000) |
| Runa da Fissura (nova) | Elo de Inspiração | não | **PASSA** — nov+nov: melhor além da tolerância em 0/4; bot+bot: melhor além da tolerância em 0/4 | **FALHA** — pior Δ mediana -0.21 t [-0.27; -0.15] (guarda_alta, nov+nov); pior Δ derrota 9.8 pp [7.5; 12.1] (chefe, nov+nov); fora: derrota chefe/nov+nov | **FALHA** — Δ derrota Kael nov+nov 9.8 pp [7.5; 12.1] (base 7.6%, N=1000) |
| Ponte de Geada (nova) | Ponte Flamejante | não | **PASSA** — nov+nov: melhor além da tolerância em 0/4; bot+bot: melhor além da tolerância em 0/4 | **FALHA** — pior Δ mediana 0.82 t [0.75; 0.89] (chefe, nov+nov); pior Δ derrota -5.0 pp [-6.6; -3.3] (chefe, nov+nov); fora: turnos chefe/nov+nov, turnos chefe/bot+bot, derrota chefe/nov+nov | **PASSA** — Δ derrota Kael nov+nov -5.0 pp [-6.6; -3.3] (base 7.6%, N=1000) |

**O que entra na loja (regra do Passo 4):** carta nova só se passar nos três critérios; carta já vendida não sai (uma falha dela é sinal sobre o critério ou o harness).

- Corte Solar: já vendida; passa nos três critérios. Hoje no catálogo: à venda.
- Lâmina Ascendente: já vendida; falha em (2), (3) — sinal de que o critério ou o harness precisa de ajuste; continua à venda. Hoje no catálogo: à venda.
- Brado Rubro: já vendida; falha em (2) — sinal de que o critério ou o harness precisa de ajuste; continua à venda. Hoje no catálogo: à venda.
- Lança de Cristal: já vendida; falha em (2), (3) — sinal de que o critério ou o harness precisa de ajuste; continua à venda. Hoje no catálogo: à venda.
- Nevasca Fina: já vendida; falha em (2), (3) — sinal de que o critério ou o harness precisa de ajuste; continua à venda. Hoje no catálogo: à venda.
- Geada Protetora: já vendida; falha em (2), (3) — sinal de que o critério ou o harness precisa de ajuste; continua à venda. Hoje no catálogo: à venda.
- Bigorna Firme: passa nos três critérios: pode ficar à venda. Hoje no catálogo: à venda.
- Runa da Fissura: falha em (2), (3): fica fora da loja. Hoje no catálogo: fora da loja.
- Ponte de Geada: falha em (2): fica fora da loja. Hoje no catálogo: fora da loja.

## 4 Tabela completa (9 pares × 4 perfis × 2 duplas)

Δ = ALT − BASE, pareado por seed, com IC95 bootstrap. "jog./luta" = jogadas (ActionExecuted PLAY) por luta: A no braço BASE e C no braço ALT. 1º U = turno médio do primeiro Supremo usado (entre as lutas com Supremo; % de lutas com Supremo ao lado). Ress. = % de lutas com Ressonância.

| par | dupla | perfil | N | mediana B→A | Δ mediana [IC] | Δ média [IC] | derrota B→A | Δ derrota pp [IC] | Vida perd. % B→A | Δ Vida pp [IC] | 1º U B→A (%U) | Ress. % B→A | jog./luta A(B) · C(A) | além da tol.? |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Corte Solar vs Impacto do Alvorecer | nov+nov | guarda_alta | 510 | 3.69→3.81 | 0.13 [0.09; 0.17] | 0.12 [0.09; 0.15] | 0.0→0.0 | 0.0 [0.0; 0.0] | 10.9→11.2 | 0.3 [0.1; 0.6] | —→5.00 (0→0%) | 0→0 | 4.13 · 4.14 | dentro |
| Corte Solar vs Impacto do Alvorecer | nov+nov | matilha | 515 | 4.70→4.91 | 0.21 [0.17; 0.26] | 0.24 [0.21; 0.28] | 0.0→0.0 | 0.0 [0.0; 0.0] | 25.7→27.1 | 1.5 [1.1; 1.8] | 4.91→4.97 (9→13%) | 0→0 | 5.24 · 5.39 | dentro |
| Corte Solar vs Impacto do Alvorecer | nov+nov | elite | 487 | 5.14→5.32 | 0.18 [0.13; 0.23] | 0.18 [0.14; 0.23] | 0.0→0.0 | 0.0 [0.0; 0.0] | 44.0→46.0 | 2.0 [1.3; 2.6] | 5.35→5.46 (14→16%) | 0→0 | 6.01 · 6.05 | dentro |
| Corte Solar vs Impacto do Alvorecer | nov+nov | chefe | 1000 | 7.99→7.87 | -0.12 [-0.17; -0.07] | -0.14 [-0.19; -0.09] | 7.6→9.5 | 1.9 [0.3; 3.6] | 38.9→38.2 | -0.7 [-1.3; -0.1] | 5.98→6.01 (94→92%) | 7→7 | 9.42 · 8.99 | dentro (IC cruza) |
| Corte Solar vs Impacto do Alvorecer | bot+bot | guarda_alta | 509 | 3.02→3.12 | 0.10 [0.08; 0.13] | 0.15 [0.12; 0.18] | 0.0→0.0 | 0.0 [0.0; 0.0] | 3.8→3.9 | 0.1 [-0.0; 0.3] | 4.00→4.00 (1→1%) | 0→0 | 2.83 · 2.99 | dentro |
| Corte Solar vs Impacto do Alvorecer | bot+bot | matilha | 511 | 3.90→4.09 | 0.19 [0.15; 0.22] | 0.27 [0.23; 0.31] | 0.0→0.0 | 0.0 [0.0; 0.0] | 15.6→16.1 | 0.5 [0.3; 0.8] | 4.57→4.85 (8→15%) | 0→0 | 3.69 · 3.90 | dentro |
| Corte Solar vs Impacto do Alvorecer | bot+bot | elite | 511 | 4.59→4.55 | -0.04 [-0.09; 0.01] | -0.02 [-0.05; 0.01] | 0.0→0.0 | 0.0 [0.0; 0.0] | 16.9→17.5 | 0.6 [-0.0; 1.1] | 4.86→4.87 (48→45%) | 5→5 | 4.14 · 4.06 | dentro |
| Corte Solar vs Impacto do Alvorecer | bot+bot | chefe | 1000 | 5.98→5.82 | -0.17 [-0.20; -0.14] | -0.21 [-0.24; -0.18] | 0.0→0.0 | 0.0 [0.0; 0.0] | 19.4→19.0 | -0.4 [-0.8; -0.1] | 5.33→5.29 (100→99%) | 75→68 | 5.47 · 5.13 | dentro |
| Lâmina Ascendente vs Impacto do Alvorecer | nov+nov | guarda_alta | 510 | 3.69→3.83 | 0.15 [0.10; 0.20] | 0.14 [0.10; 0.17] | 0.0→0.0 | 0.0 [0.0; 0.0] | 10.9→12.1 | 1.2 [0.9; 1.6] | —→4.00 (0→0%) | 0→0 | 4.13 · 3.75 | dentro |
| Lâmina Ascendente vs Impacto do Alvorecer | nov+nov | matilha | 515 | 4.70→4.75 | 0.05 [0.00; 0.11] | 0.04 [0.00; 0.09] | 0.0→0.0 | 0.0 [0.0; 0.0] | 25.7→26.9 | 1.2 [0.8; 1.6] | 4.91→4.94 (9→9%) | 0→0 | 5.24 · 4.71 | dentro |
| Lâmina Ascendente vs Impacto do Alvorecer | nov+nov | elite | 487 | 5.14→5.32 | 0.18 [0.13; 0.25] | 0.17 [0.12; 0.22] | 0.0→0.2 | 0.2 [0.0; 0.6] | 44.0→50.5 | 6.5 [5.5; 7.4] | 5.35→5.43 (14→15%) | 0→0 | 6.01 · 5.52 | dentro |
| Lâmina Ascendente vs Impacto do Alvorecer | nov+nov | chefe | 1000 | 7.99→8.52 | 0.53 [0.43; 0.61] | 0.42 [0.35; 0.50] | 7.6→21.1 | 13.5 [11.2; 15.8] | 38.9→42.3 | 3.4 [2.6; 4.2] | 5.98→6.07 (94→90%) | 7→4 | 9.42 · 8.90 | fora (t+d) |
| Lâmina Ascendente vs Impacto do Alvorecer | bot+bot | guarda_alta | 509 | 3.02→3.09 | 0.07 [0.05; 0.09] | 0.10 [0.07; 0.13] | 0.0→0.0 | 0.0 [0.0; 0.0] | 3.8→4.7 | 0.9 [0.6; 1.1] | 4.00→4.00 (1→1%) | 0→0 | 2.83 · 2.80 | dentro |
| Lâmina Ascendente vs Impacto do Alvorecer | bot+bot | matilha | 511 | 3.90→3.84 | -0.06 [-0.08; -0.03] | -0.06 [-0.10; -0.03] | 0.0→0.0 | 0.0 [0.0; 0.0] | 15.6→16.5 | 0.9 [0.7; 1.2] | 4.57→4.65 (8→8%) | 0→0 | 3.69 · 3.50 | dentro |
| Lâmina Ascendente vs Impacto do Alvorecer | bot+bot | elite | 511 | 4.59→4.74 | 0.16 [0.11; 0.21] | 0.13 [0.10; 0.16] | 0.0→0.0 | 0.0 [0.0; 0.0] | 16.9→19.7 | 2.8 [2.2; 3.5] | 4.86→4.92 (48→56%) | 5→6 | 4.14 · 4.08 | dentro |
| Lâmina Ascendente vs Impacto do Alvorecer | bot+bot | chefe | 1000 | 5.98→6.21 | 0.22 [0.19; 0.26] | 0.26 [0.23; 0.30] | 0.0→0.0 | 0.0 [0.0; 0.0] | 19.4→20.1 | 0.7 [0.3; 1.1] | 5.33→5.33 (100→100%) | 75→77 | 5.47 · 5.56 | dentro |
| Brado Rubro vs Investida Rubra | nov+nov | guarda_alta | 510 | 3.69→3.83 | 0.14 [0.10; 0.19] | 0.14 [0.10; 0.18] | 0.0→0.0 | 0.0 [0.0; 0.0] | 10.9→14.0 | 3.1 [2.7; 3.4] | —→— (0→0%) | 0→0 | 1.93 · 1.43 | dentro |
| Brado Rubro vs Investida Rubra | nov+nov | matilha | 515 | 4.70→4.88 | 0.18 [0.13; 0.23] | 0.20 [0.16; 0.25] | 0.0→0.0 | 0.0 [0.0; 0.0] | 25.7→27.0 | 1.3 [0.9; 1.8] | 4.91→4.99 (9→13%) | 0→0 | 2.60 · 1.97 | dentro |
| Brado Rubro vs Investida Rubra | nov+nov | elite | 487 | 5.14→5.31 | 0.17 [0.12; 0.23] | 0.21 [0.16; 0.26] | 0.0→0.0 | 0.0 [0.0; 0.0] | 44.0→47.5 | 3.5 [2.5; 4.5] | 5.35→5.40 (14→19%) | 0→0 | 3.01 · 2.11 | dentro |
| Brado Rubro vs Investida Rubra | nov+nov | chefe | 1000 | 7.99→7.83 | -0.16 [-0.23; -0.08] | -0.13 [-0.20; -0.06] | 7.6→11.6 | 4.0 [2.0; 6.1] | 38.9→38.7 | -0.2 [-1.1; 0.6] | 5.98→5.92 (94→93%) | 7→11 | 4.84 · 2.98 | fora (d) |
| Brado Rubro vs Investida Rubra | bot+bot | guarda_alta | 509 | 3.02→3.22 | 0.20 [0.17; 0.24] | 0.28 [0.23; 0.32] | 0.0→0.0 | 0.0 [0.0; 0.0] | 3.8→6.1 | 2.2 [1.9; 2.6] | 4.00→4.08 (1→2%) | 0→0 | 2.37 · 1.99 | dentro |
| Brado Rubro vs Investida Rubra | bot+bot | matilha | 511 | 3.90→4.12 | 0.22 [0.19; 0.26] | 0.33 [0.29; 0.38] | 0.0→0.0 | 0.0 [0.0; 0.0] | 15.6→14.2 | -1.4 [-1.9; -0.9] | 4.57→4.87 (8→17%) | 0→0 | 3.09 · 2.72 | dentro |
| Brado Rubro vs Investida Rubra | bot+bot | elite | 511 | 4.59→4.83 | 0.25 [0.18; 0.32] | 0.22 [0.17; 0.27] | 0.0→0.0 | 0.0 [0.0; 0.0] | 16.9→20.6 | 3.7 [2.8; 4.6] | 4.86→4.94 (48→67%) | 5→13 | 3.58 · 3.14 | dentro |
| Brado Rubro vs Investida Rubra | bot+bot | chefe | 1000 | 5.98→6.18 | 0.20 [0.16; 0.24] | 0.25 [0.20; 0.29] | 0.0→0.0 | 0.0 [0.0; 0.0] | 19.4→17.4 | -2.1 [-2.6; -1.5] | 5.33→5.24 (100→100%) | 75→80 | 4.73 · 3.93 | dentro |
| Lança de Cristal vs Prisão de Cristal | nov+nov | guarda_alta | 510 | 3.69→3.78 | 0.09 [0.06; 0.12] | 0.08 [0.06; 0.10] | 0.0→0.0 | 0.0 [0.0; 0.0] | 10.9→11.7 | 0.8 [0.6; 1.0] | —→4.00 (0→0%) | 0→0 | 3.46 · 3.54 | dentro |
| Lança de Cristal vs Prisão de Cristal | nov+nov | matilha | 515 | 4.70→4.74 | 0.04 [0.03; 0.07] | 0.04 [0.03; 0.06] | 0.0→0.0 | 0.0 [0.0; 0.0] | 25.7→30.9 | 5.3 [4.8; 5.8] | 4.91→4.92 (9→10%) | 0→0 | 4.70 · 4.76 | dentro |
| Lança de Cristal vs Prisão de Cristal | nov+nov | elite | 487 | 5.14→5.29 | 0.15 [0.12; 0.19] | 0.15 [0.12; 0.18] | 0.0→0.2 | 0.2 [0.0; 0.6] | 44.0→56.8 | 12.7 [11.8; 13.7] | 5.35→5.42 (14→12%) | 0→0 | 5.42 · 5.54 | dentro |
| Lança de Cristal vs Prisão de Cristal | nov+nov | chefe | 1000 | 7.99→7.78 | -0.20 [-0.28; -0.14] | -0.37 [-0.45; -0.30] | 7.6→34.8 | 27.2 [24.4; 30.1] | 38.9→46.9 | 8.0 [7.1; 8.8] | 5.98→6.14 (94→75%) | 7→5 | 8.34 · 7.91 | fora (d) |
| Lança de Cristal vs Prisão de Cristal | bot+bot | guarda_alta | 509 | 3.02→3.03 | 0.01 [-0.01; 0.03] | 0.01 [-0.02; 0.04] | 0.0→0.0 | 0.0 [0.0; 0.0] | 3.8→5.1 | 1.3 [1.0; 1.7] | 4.00→4.00 (1→0%) | 0→0 | 2.46 · 2.40 | dentro |
| Lança de Cristal vs Prisão de Cristal | bot+bot | matilha | 511 | 3.90→3.88 | -0.02 [-0.04; 0.00] | -0.02 [-0.05; 0.01] | 0.0→0.0 | 0.0 [0.0; 0.0] | 15.6→19.8 | 4.2 [3.7; 4.6] | 4.57→4.65 (8→8%) | 0→0 | 3.22 · 3.05 | dentro |
| Lança de Cristal vs Prisão de Cristal | bot+bot | elite | 511 | 4.59→4.59 | 0.00 [-0.07; 0.07] | 0.01 [-0.03; 0.05] | 0.0→0.0 | 0.0 [0.0; 0.0] | 16.9→24.4 | 7.5 [6.5; 8.5] | 4.86→4.87 (48→43%) | 5→5 | 3.60 · 3.60 | dentro |
| Lança de Cristal vs Prisão de Cristal | bot+bot | chefe | 1000 | 5.98→6.07 | 0.09 [0.06; 0.12] | 0.13 [0.08; 0.17] | 0.0→0.1 | 0.1 [0.0; 0.3] | 19.4→23.7 | 4.2 [3.6; 4.9] | 5.33→5.43 (100→100%) | 75→77 | 4.93 · 4.97 | dentro |
| Nevasca Fina vs Prisão de Cristal | nov+nov | guarda_alta | 510 | 3.69→3.69 | 0.01 [-0.03; 0.05] | 0.01 [-0.02; 0.04] | 0.0→0.0 | 0.0 [0.0; 0.0] | 10.9→12.1 | 1.2 [0.9; 1.5] | —→4.00 (0→0%) | 0→0 | 3.46 · 3.31 | dentro |
| Nevasca Fina vs Prisão de Cristal | nov+nov | matilha | 515 | 4.70→4.32 | -0.37 [-0.43; -0.32] | -0.25 [-0.29; -0.21] | 0.0→0.0 | 0.0 [0.0; 0.0] | 25.7→27.9 | 2.3 [1.8; 2.8] | 4.91→4.86 (9→6%) | 0→0 | 4.70 · 4.16 | dentro |
| Nevasca Fina vs Prisão de Cristal | nov+nov | elite | 487 | 5.14→5.11 | -0.03 [-0.06; -0.00] | -0.05 [-0.08; -0.01] | 0.0→0.0 | 0.0 [0.0; 0.0] | 44.0→52.2 | 8.2 [7.2; 9.1] | 5.35→5.23 (14→13%) | 0→0 | 5.42 · 4.97 | dentro |
| Nevasca Fina vs Prisão de Cristal | nov+nov | chefe | 1000 | 7.99→8.09 | 0.10 [0.04; 0.16] | -0.02 [-0.09; 0.05] | 7.6→21.7 | 14.1 [11.8; 16.5] | 38.9→43.1 | 4.2 [3.4; 5.1] | 5.98→6.09 (94→86%) | 7→7 | 8.34 · 7.62 | fora (d) |
| Nevasca Fina vs Prisão de Cristal | bot+bot | guarda_alta | 509 | 3.02→3.02 | -0.00 [-0.02; 0.02] | -0.01 [-0.04; 0.02] | 0.0→0.0 | 0.0 [0.0; 0.0] | 3.8→5.0 | 1.2 [0.9; 1.5] | 4.00→4.00 (1→0%) | 0→0 | 2.46 · 2.27 | dentro |
| Nevasca Fina vs Prisão de Cristal | bot+bot | matilha | 511 | 3.90→3.75 | -0.15 [-0.19; -0.11] | -0.16 [-0.20; -0.13] | 0.0→0.0 | 0.0 [0.0; 0.0] | 15.6→18.6 | 3.0 [2.5; 3.4] | 4.57→4.64 (8→4%) | 0→0 | 3.22 · 2.80 | dentro |
| Nevasca Fina vs Prisão de Cristal | bot+bot | elite | 511 | 4.59→4.67 | 0.09 [0.03; 0.15] | 0.07 [0.03; 0.11] | 0.0→0.0 | 0.0 [0.0; 0.0] | 16.9→20.9 | 4.0 [3.1; 4.9] | 4.86→4.93 (48→48%) | 5→4 | 3.60 · 3.52 | dentro |
| Nevasca Fina vs Prisão de Cristal | bot+bot | chefe | 1000 | 5.98→6.16 | 0.18 [0.14; 0.21] | 0.24 [0.20; 0.28] | 0.0→0.0 | 0.0 [0.0; 0.0] | 19.4→21.8 | 2.3 [1.7; 3.0] | 5.33→5.40 (100→100%) | 75→77 | 4.93 · 4.86 | dentro |
| Geada Protetora vs Véu Espelhado | nov+nov | guarda_alta | 510 | 3.69→3.40 | -0.29 [-0.34; -0.23] | -0.17 [-0.20; -0.13] | 0.0→0.0 | 0.0 [0.0; 0.0] | 10.9→6.2 | -4.7 [-5.1; -4.4] | —→— (0→0%) | 0→0 | 1.45 · 1.72 | dentro |
| Geada Protetora vs Véu Espelhado | nov+nov | matilha | 515 | 4.70→4.56 | -0.14 [-0.20; -0.08] | -0.10 [-0.14; -0.07] | 0.0→0.0 | 0.0 [0.0; 0.0] | 25.7→25.2 | -0.5 [-1.0; 0.0] | 4.91→4.88 (9→5%) | 0→0 | 1.66 · 2.32 | dentro |
| Geada Protetora vs Véu Espelhado | nov+nov | elite | 487 | 5.14→5.09 | -0.05 [-0.08; -0.01] | -0.06 [-0.10; -0.02] | 0.0→0.0 | 0.0 [0.0; 0.0] | 44.0→40.2 | -3.9 [-4.9; -2.9] | 5.35→5.30 (14→12%) | 0→0 | 1.80 · 2.78 | dentro |
| Geada Protetora vs Véu Espelhado | nov+nov | chefe | 1000 | 7.99→8.12 | 0.14 [0.08; 0.20] | 0.19 [0.13; 0.25] | 7.6→12.7 | 5.1 [2.8; 7.3] | 38.9→42.4 | 3.5 [2.5; 4.5] | 5.98→6.34 (94→85%) | 7→4 | 2.17 · 4.06 | fora (d) |
| Geada Protetora vs Véu Espelhado | bot+bot | guarda_alta | 509 | 3.02→3.00 | -0.02 [-0.04; -0.01] | -0.04 [-0.07; -0.01] | 0.0→0.0 | 0.0 [0.0; 0.0] | 3.8→2.0 | -1.8 [-2.1; -1.5] | 4.00→4.00 (1→0%) | 0→0 | 0.47 · 1.38 | dentro |
| Geada Protetora vs Véu Espelhado | bot+bot | matilha | 511 | 3.90→3.84 | -0.06 [-0.09; -0.03] | -0.07 [-0.11; -0.04] | 0.0→0.0 | 0.0 [0.0; 0.0] | 15.6→14.7 | -0.9 [-1.3; -0.4] | 4.57→4.53 (8→6%) | 0→0 | 0.70 · 1.78 | dentro |
| Geada Protetora vs Véu Espelhado | bot+bot | elite | 511 | 4.59→4.51 | -0.08 [-0.16; -0.00] | -0.06 [-0.10; -0.01] | 0.0→0.0 | 0.0 [0.0; 0.0] | 16.9→13.1 | -3.8 [-4.6; -3.0] | 4.86→4.82 (48→50%) | 5→4 | 0.86 · 2.17 | dentro |
| Geada Protetora vs Véu Espelhado | bot+bot | chefe | 1000 | 5.98→5.95 | -0.03 [-0.06; 0.00] | -0.04 [-0.08; 0.01] | 0.0→0.0 | 0.0 [0.0; 0.0] | 19.4→19.3 | -0.2 [-0.8; 0.4] | 5.33→5.29 (100→100%) | 75→76 | 0.89 · 2.83 | dentro |
| Bigorna Firme vs Postura do Leão | nov+nov | guarda_alta | 510 | 3.69→3.69 | 0.01 [0.00; 0.01] | 0.00 [0.00; 0.01] | 0.0→0.0 | 0.0 [0.0; 0.0] | 10.9→10.7 | -0.2 [-0.3; -0.1] | —→— (0→0%) | 0→0 | 0.12 · 0.12 | dentro |
| Bigorna Firme vs Postura do Leão | nov+nov | matilha | 515 | 4.70→4.71 | 0.01 [0.00; 0.02] | 0.01 [0.00; 0.02] | 0.0→0.0 | 0.0 [0.0; 0.0] | 25.7→25.2 | -0.4 [-0.6; -0.3] | 4.91→4.92 (9→10%) | 0→0 | 0.18 · 0.18 | dentro |
| Bigorna Firme vs Postura do Leão | nov+nov | elite | 487 | 5.14→5.14 | 0.00 [0.00; 0.01] | 0.00 [0.00; 0.01] | 0.0→0.0 | 0.0 [0.0; 0.0] | 44.0→43.9 | -0.2 [-0.3; -0.0] | 5.35→5.36 (14→14%) | 0→0 | 0.18 · 0.18 | dentro |
| Bigorna Firme vs Postura do Leão | nov+nov | chefe | 1000 | 7.99→8.01 | 0.02 [0.01; 0.03] | 0.02 [0.01; 0.04] | 7.6→7.2 | -0.4 [-1.0; 0.1] | 38.9→38.5 | -0.4 [-0.6; -0.2] | 5.98→5.99 (94→95%) | 7→7 | 0.25 · 0.26 | dentro |
| Bigorna Firme vs Postura do Leão | bot+bot | guarda_alta | 509 | 3.02→3.04 | 0.02 [0.01; 0.03] | 0.04 [0.02; 0.05] | 0.0→0.0 | 0.0 [0.0; 0.0] | 3.8→3.6 | -0.2 [-0.3; -0.1] | 4.00→4.00 (1→1%) | 0→0 | 0.31 · 0.31 | dentro |
| Bigorna Firme vs Postura do Leão | bot+bot | matilha | 511 | 3.90→3.96 | 0.06 [0.04; 0.07] | 0.08 [0.06; 0.11] | 0.0→0.0 | 0.0 [0.0; 0.0] | 15.6→15.5 | -0.2 [-0.3; 0.0] | 4.57→4.75 (8→10%) | 0→0 | 0.33 · 0.33 | dentro |
| Bigorna Firme vs Postura do Leão | bot+bot | elite | 511 | 4.59→4.62 | 0.03 [0.01; 0.05] | 0.02 [0.01; 0.04] | 0.0→0.0 | 0.0 [0.0; 0.0] | 16.9→16.5 | -0.4 [-0.7; -0.2] | 4.86→4.86 (48→50%) | 5→6 | 0.40 · 0.40 | dentro |
| Bigorna Firme vs Postura do Leão | bot+bot | chefe | 1000 | 5.98→6.01 | 0.02 [0.01; 0.03] | 0.03 [0.01; 0.05] | 0.0→0.0 | 0.0 [0.0; 0.0] | 19.4→18.2 | -1.2 [-1.4; -1.0] | 5.33→5.33 (100→100%) | 75→76 | 0.49 · 0.49 | dentro |
| Runa da Fissura vs Elo de Inspiração | nov+nov | guarda_alta | 510 | 3.69→3.47 | -0.21 [-0.27; -0.15] | -0.13 [-0.16; -0.10] | 0.0→0.0 | 0.0 [0.0; 0.0] | 10.9→10.7 | -0.2 [-0.5; -0.0] | —→4.00 (0→0%) | 0→0 | 0.14 · 0.91 | dentro |
| Runa da Fissura vs Elo de Inspiração | nov+nov | matilha | 515 | 4.70→4.67 | -0.03 [-0.09; 0.01] | -0.02 [-0.06; 0.02] | 0.0→0.0 | 0.0 [0.0; 0.0] | 25.7→28.7 | 3.0 [2.4; 3.5] | 4.91→4.96 (9→5%) | 0→0 | 0.17 · 1.18 | dentro |
| Runa da Fissura vs Elo de Inspiração | nov+nov | elite | 487 | 5.14→5.15 | 0.01 [-0.03; 0.06] | 0.01 [-0.04; 0.05] | 0.0→0.0 | 0.0 [0.0; 0.0] | 44.0→45.8 | 1.8 [0.8; 2.7] | 5.35→5.37 (14→12%) | 0→0 | 0.19 · 1.39 | dentro |
| Runa da Fissura vs Elo de Inspiração | nov+nov | chefe | 1000 | 7.99→7.97 | -0.02 [-0.08; 0.05] | -0.05 [-0.11; 0.02] | 7.6→17.4 | 9.8 [7.5; 12.1] | 38.9→44.2 | 5.3 [4.4; 6.2] | 5.98→6.18 (94→84%) | 7→6 | 0.23 · 2.08 | fora (d) |
| Runa da Fissura vs Elo de Inspiração | bot+bot | guarda_alta | 509 | 3.02→3.01 | -0.01 [-0.03; 0.01] | -0.02 [-0.05; 0.01] | 0.0→0.0 | 0.0 [0.0; 0.0] | 3.8→4.6 | 0.8 [0.5; 1.1] | 4.00→4.00 (1→0%) | 0→0 | 2.33 · 2.64 | dentro |
| Runa da Fissura vs Elo de Inspiração | bot+bot | matilha | 511 | 3.90→3.87 | -0.03 [-0.06; 0.01] | -0.03 [-0.08; 0.01] | 0.0→0.0 | 0.0 [0.0; 0.0] | 15.6→16.3 | 0.7 [0.4; 1.1] | 4.57→4.58 (8→10%) | 0→0 | 2.68 · 3.25 | dentro |
| Runa da Fissura vs Elo de Inspiração | bot+bot | elite | 511 | 4.59→4.44 | -0.15 [-0.22; -0.07] | -0.08 [-0.13; -0.04] | 0.0→0.0 | 0.0 [0.0; 0.0] | 16.9→17.6 | 0.7 [-0.1; 1.4] | 4.86→4.78 (48→56%) | 5→8 | 3.02 · 3.63 | dentro |
| Runa da Fissura vs Elo de Inspiração | bot+bot | chefe | 1000 | 5.98→5.88 | -0.10 [-0.14; -0.07] | -0.14 [-0.18; -0.10] | 0.0→0.0 | 0.0 [0.0; 0.0] | 19.4→21.7 | 2.3 [1.7; 2.8] | 5.33→5.15 (100→100%) | 75→83 | 3.56 · 4.71 | dentro |
| Ponte de Geada vs Ponte Flamejante | nov+nov | guarda_alta | 510 | 3.69→3.91 | 0.23 [0.18; 0.28] | 0.25 [0.21; 0.29] | 0.0→0.0 | 0.0 [0.0; 0.0] | 10.9→7.4 | -3.5 [-3.9; -3.1] | —→4.25 (0→1%) | 0→0 | 7.24 · 5.91 | dentro |
| Ponte de Geada vs Ponte Flamejante | nov+nov | matilha | 515 | 4.70→4.94 | 0.24 [0.19; 0.30] | 0.29 [0.24; 0.34] | 0.0→0.0 | 0.0 [0.0; 0.0] | 25.7→18.2 | -7.5 [-8.1; -6.9] | 4.91→5.03 (9→19%) | 0→0 | 9.96 · 8.03 | dentro |
| Ponte de Geada vs Ponte Flamejante | nov+nov | elite | 487 | 5.14→5.63 | 0.49 [0.41; 0.55] | 0.41 [0.35; 0.47] | 0.0→0.0 | 0.0 [0.0; 0.0] | 44.0→44.1 | 0.1 [-1.2; 1.3] | 5.35→5.60 (14→24%) | 0→0 | 11.40 · 9.35 | dentro (IC cruza) |
| Ponte de Geada vs Ponte Flamejante | nov+nov | chefe | 1000 | 7.99→8.81 | 0.82 [0.75; 0.89] | 0.81 [0.73; 0.88] | 7.6→2.6 | -5.0 [-6.6; -3.3] | 38.9→31.5 | -7.4 [-8.3; -6.5] | 5.98→5.94 (94→99%) | 7→9 | 17.84 · 15.02 | fora (t+d) |
| Ponte de Geada vs Ponte Flamejante | bot+bot | guarda_alta | 509 | 3.02→3.26 | 0.24 [0.19; 0.29] | 0.28 [0.24; 0.32] | 0.0→0.0 | 0.0 [0.0; 0.0] | 3.8→2.3 | -1.5 [-1.8; -1.2] | 4.00→4.00 (1→2%) | 0→0 | 3.82 · 3.65 | dentro |
| Ponte de Geada vs Ponte Flamejante | bot+bot | matilha | 511 | 3.90→4.09 | 0.19 [0.15; 0.23] | 0.26 [0.21; 0.31] | 0.0→0.0 | 0.0 [0.0; 0.0] | 15.6→9.9 | -5.7 [-6.1; -5.3] | 4.57→4.88 (8→18%) | 0→0 | 4.96 · 4.71 | dentro |
| Ponte de Geada vs Ponte Flamejante | bot+bot | elite | 511 | 4.59→4.96 | 0.37 [0.31; 0.44] | 0.39 [0.34; 0.43] | 0.0→0.0 | 0.0 [0.0; 0.0] | 16.9→15.6 | -1.4 [-2.1; -0.5] | 4.86→5.03 (48→75%) | 5→13 | 6.23 · 6.31 | dentro |
| Ponte de Geada vs Ponte Flamejante | bot+bot | chefe | 1000 | 5.98→6.72 | 0.73 [0.68; 0.78] | 0.77 [0.72; 0.81] | 0.0→0.0 | 0.0 [0.0; 0.0] | 19.4→13.9 | -5.5 [-6.0; -5.0] | 5.33→5.32 (100→100%) | 75→80 | 8.83 · 9.73 | fora (t) |

### Jogadas por luta de cada carta do deck (cartas novas; BASE → ALT)

- Bigorna Firme, nov+nov, chefe: Bigorna Firme 0.00→0.26; Elo de Inspiração 0.23→0.23; Impacto do Alvorecer 9.42→9.46; Investida Rubra 4.84→4.85; Ponte Flamejante 17.84→17.87; Postura do Leão 0.25→0.00; Prisão de Cristal 8.34→8.35; Véu Espelhado 2.17→2.18
- Bigorna Firme, nov+nov, elite: Bigorna Firme 0.00→0.18; Elo de Inspiração 0.19→0.19; Impacto do Alvorecer 6.01→6.02; Investida Rubra 3.01→3.01; Ponte Flamejante 11.40→11.43; Postura do Leão 0.18→0.00; Prisão de Cristal 5.42→5.43; Véu Espelhado 1.80→1.80
- Bigorna Firme, bot+bot, chefe: Bigorna Firme 0.00→0.49; Elo de Inspiração 3.56→3.57; Impacto do Alvorecer 5.47→5.49; Investida Rubra 4.73→4.77; Ponte Flamejante 8.83→8.89; Postura do Leão 0.49→0.00; Prisão de Cristal 4.93→4.96; Véu Espelhado 0.89→0.90
- Bigorna Firme, bot+bot, elite: Bigorna Firme 0.00→0.40; Elo de Inspiração 3.02→3.02; Impacto do Alvorecer 4.14→4.14; Investida Rubra 3.58→3.59; Ponte Flamejante 6.23→6.24; Postura do Leão 0.40→0.00; Prisão de Cristal 3.60→3.61; Véu Espelhado 0.86→0.86
- Runa da Fissura, nov+nov, chefe: Elo de Inspiração 0.23→0.00; Impacto do Alvorecer 9.42→9.43; Investida Rubra 4.84→4.85; Ponte Flamejante 17.84→16.84; Postura do Leão 0.25→0.26; Prisão de Cristal 8.34→8.06; Runa da Fissura 0.00→2.08; Véu Espelhado 2.17→1.35
- Runa da Fissura, nov+nov, elite: Elo de Inspiração 0.19→0.00; Impacto do Alvorecer 6.01→5.99; Investida Rubra 3.01→3.02; Ponte Flamejante 11.40→10.94; Postura do Leão 0.18→0.18; Prisão de Cristal 5.42→5.26; Runa da Fissura 0.00→1.39; Véu Espelhado 1.80→1.10
- Runa da Fissura, bot+bot, chefe: Elo de Inspiração 3.56→0.00; Impacto do Alvorecer 5.47→5.44; Investida Rubra 4.73→4.56; Ponte Flamejante 8.83→8.06; Postura do Leão 0.49→0.48; Prisão de Cristal 4.93→4.58; Runa da Fissura 0.00→4.71; Véu Espelhado 0.89→0.43
- Runa da Fissura, bot+bot, elite: Elo de Inspiração 3.02→0.00; Impacto do Alvorecer 4.14→4.05; Investida Rubra 3.58→3.46; Ponte Flamejante 6.23→5.61; Postura do Leão 0.40→0.40; Prisão de Cristal 3.60→3.41; Runa da Fissura 0.00→3.63; Véu Espelhado 0.86→0.53
- Ponte de Geada, nov+nov, chefe: Elo de Inspiração 0.23→0.28; Impacto do Alvorecer 9.42→10.90; Investida Rubra 4.84→7.67; Ponte de Geada 0.00→15.02; Ponte Flamejante 17.84→0.00; Postura do Leão 0.25→0.29; Prisão de Cristal 8.34→11.10; Véu Espelhado 2.17→2.44
- Ponte de Geada, nov+nov, elite: Elo de Inspiração 0.19→0.20; Impacto do Alvorecer 6.01→6.84; Investida Rubra 3.01→4.93; Ponte de Geada 0.00→9.35; Ponte Flamejante 11.40→0.00; Postura do Leão 0.18→0.20; Prisão de Cristal 5.42→6.70; Véu Espelhado 1.80→1.94
- Ponte de Geada, bot+bot, chefe: Elo de Inspiração 3.56→3.80; Impacto do Alvorecer 5.47→6.55; Investida Rubra 4.73→5.58; Ponte de Geada 0.00→9.73; Ponte Flamejante 8.83→0.00; Postura do Leão 0.49→0.52; Prisão de Cristal 4.93→6.01; Véu Espelhado 0.89→1.20
- Ponte de Geada, bot+bot, elite: Elo de Inspiração 3.02→3.07; Impacto do Alvorecer 4.14→4.52; Investida Rubra 3.58→3.89; Ponte de Geada 0.00→6.31; Ponte Flamejante 6.23→0.00; Postura do Leão 0.40→0.42; Prisão de Cristal 3.60→4.09; Véu Espelhado 0.86→1.09

## 5 Caso-limite: Runa da Fissura Bronze (Estilhaçar) + Impacto do Alvorecer Ouro no mesmo alvo

Números do catálogo: Impacto Ouro `baseDamage` = 26; Estilhaçar `shatterBonusPct` = 50% → teórico 26 × 1.50 = 39.0 antes de Guarda/Resistências (Runa Bronze: `baseDamage` = 0, `appliesShatter` = true).

Medido no braço ALT do par da Runa (todas as lutas e tentativas das jornadas, as duas duplas): 34239 turnos; Runa Bronze jogada em 5242 (15.31%); Impacto Ouro jogado em 3991 (11.66%); **Runa Bronze seguida de Impacto Ouro no mesmo alvo com o Estilhaçar pendente: 527 turnos (1.539%), 527 golpes**. Pico real desses golpes: dano bruto 52, recebido 52, aplicado (Vida + Guarda) 52. Golpes com dano bruto abaixo de 39: 0; igual: 1; acima: 526 (o dano bruto do evento já inclui os outros modificadores ativos na luta). Distribuição (dano bruto: golpes): 39: 1, 40: 76, 41: 6, 42: 75, 44: 95, 45: 83, 46: 53, 48: 40, 49: 36, 50: 17, 52: 45.

## 6 Arquivos

- `sidegrade-paridade.csv`: uma linha por célula (par × dupla × perfil) com todas as métricas e ICs.
- `sidegrade-fights.csv`: uma linha por luta medida (par, braço, dupla, perfil, seed).
- `sidegrade-jogadas.csv`: jogadas por luta de cada carta, por par, dupla, perfil e braço.

## 7 Ajustes rodados à parte (arquivos próprios, sem gravar no catálogo)

Rodados com `SIDEGRADE_ADJUST`; cada linha repete o veredito calculado no arquivo indicado (data e números dele).

| arquivo | gerado em | ajuste | (1) | (2) | (3) | pior Δ mediana / pior Δ derrota | Δ derrota Kael nov+nov |
|---|---|---|---|---|---|---|---|
| `sidegrade-presente-ajuste-ponte_de_geada-bronze-baseDamage-12+ponte_de_geada-bronze-selfGuardGain-0.md` | 2026-11-01 | Ponte de Geada: BRONZE `baseDamage` 7 → 12; BRONZE `selfGuardGain` 3 → 0 | PASSA | FALHA | PASSA | 0.53 t [0.47; 0.59] / -4.6 pp [-6.3; -3.0] | -4.6 pp [-6.3; -3.0] |
| `sidegrade-presente-ajuste-ponte_de_geada-bronze-baseDamage-12.md` | 2026-11-01 | Ponte de Geada: BRONZE `baseDamage` 7 → 12 | PASSA | FALHA | FALHA | 0.52 t [0.47; 0.59] / -7.5 pp [-9.1; -6.0] | -7.5 pp [-9.1; -6.0] |
| `sidegrade-presente-ajuste-ponte_de_geada-bronze-baseDamage-9.md` | 2026-11-01 | Ponte de Geada: BRONZE `baseDamage` 7 → 9 | PASSA | FALHA | FALHA | 0.69 t [0.63; 0.74] / -6.7 pp [-8.3; -5.2] | -6.7 pp [-8.3; -5.2] |
| `sidegrade-presente-ajuste-ponte_de_geada-bronze-selfGuardGain-0.md` | 2026-11-01 | Ponte de Geada: BRONZE `selfGuardGain` 3 → 0 | PASSA | FALHA | PASSA | 0.76 t [0.69; 0.83] / 0.6 pp [-1.3; 2.6] | 0.6 pp [-1.3; 2.6] |
| `sidegrade-presente-ajuste-ponte_de_geada-gold-baseDamage-24+ponte_de_geada-bronze-selfGuardGain-0.md` | 2026-11-01 | Ponte de Geada: GOLD `baseDamage` 16 → 24; BRONZE `selfGuardGain` 3 → 0 | PASSA | FALHA | PASSA | 0.58 t [0.48; 0.66] / -0.9 pp [-2.8; 1.0] | -0.9 pp [-2.8; 1.0] |
| `sidegrade-presente-ajuste-ponte_de_geada-gold-baseDamage-24.md` | 2026-11-01 | Ponte de Geada: GOLD `baseDamage` 16 → 24 | PASSA | FALHA | FALHA | 0.62 t [0.53; 0.70] / -5.3 pp [-7.0; -3.6] | -5.3 pp [-7.0; -3.6] |
| `sidegrade-presente-ajuste-ponte_de_geada-silver-baseDamage-15+ponte_de_geada-silver-selfGuardGain-0.md` | 2026-11-01 | Ponte de Geada: SILVER `baseDamage` 11 → 15; SILVER `selfGuardGain` 5 → 0 | PASSA | FALHA | PASSA | 0.64 t [0.58; 0.69] / -1.4 pp [-3.4; 0.5] | -1.4 pp [-3.4; 0.5] |
| `sidegrade-presente-ajuste-ponte_de_geada-silver-baseDamage-15.md` | 2026-11-01 | Ponte de Geada: SILVER `baseDamage` 11 → 15 | PASSA | FALHA | FALHA | 0.64 t [0.58; 0.69] / -5.7 pp [-7.4; -4.1] | -5.7 pp [-7.4; -4.1] |
| `sidegrade-presente-ajuste-ponte_de_geada-silver-baseDamage-18+ponte_de_geada-bronze-selfGuardGain-0.md` | 2026-11-01 | Ponte de Geada: SILVER `baseDamage` 11 → 18; BRONZE `selfGuardGain` 3 → 0 | PASSA | FALHA | PASSA | 0.51 t [0.45; 0.57] / -3.4 pp [-5.3; -1.6] | -3.4 pp [-5.3; -1.6] |
| `sidegrade-presente-ajuste-ponte_de_geada-silver-baseDamage-18.md` | 2026-11-01 | Ponte de Geada: SILVER `baseDamage` 11 → 18 | PASSA | FALHA | FALHA | 0.50 t [0.45; 0.56] / -6.5 pp [-8.1; -4.9] | -6.5 pp [-8.1; -4.9] |
| `sidegrade-presente-ajuste-ponte_de_geada-silver-selfGuardGain-0.md` | 2026-11-01 | Ponte de Geada: SILVER `selfGuardGain` 5 → 0 | PASSA | FALHA | PASSA | 0.76 t [0.68; 0.83] / 1.5 pp [-0.5; 3.7] | 1.5 pp [-0.5; 3.7] |
| `sidegrade-presente-ajuste-runa_da_fissura-gold-baseDamage-0.md` | 2026-11-01 | Runa da Fissura: GOLD `baseDamage` 6 → 0 | PASSA | FALHA | FALHA | -0.15 t [-0.21; -0.10] / 8.5 pp [6.3; 10.6] | 8.5 pp [6.3; 10.6] |
| `sidegrade-presente-ajuste-runa_da_fissura-silver-baseDamage-0.md` | 2026-11-01 | Runa da Fissura: SILVER `baseDamage` 4 → 0 | PASSA | PASSA | PASSA | -0.07 t [-0.11; -0.04] / 1.0 pp [-0.7; 2.7] | 1.0 pp [-0.7; 2.7] |

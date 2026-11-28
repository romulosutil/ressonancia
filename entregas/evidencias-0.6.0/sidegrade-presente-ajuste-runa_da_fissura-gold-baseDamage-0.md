# Paridade de sidegrade — cartas do Presente (5.0-J.2) — AJUSTE À PARTE runa_da_fissura-gold-baseDamage-0

Gerado em 2026-11-01 por `SidegradeParityHarness` (`SIDEGRADE_PARITY=1`, `SIDEGRADE_ADJUST=runa_da_fissura:GOLD:baseDamage=0`). Ruleset `5.0-J.2` (conteúdo `0.6.0`). **Simulação com substitutos heurísticos de jogadores, não teste com pessoas.** Todos os números abaixo saem das lutas simuladas; nenhum texto foi escrito à mão sobre o resultado.

**Ajuste à parte (não gravado no catálogo):** Runa da Fissura: GOLD `baseDamage` 6 → 0. Aplicado só ao config de cada luta (`fightConfig`), nos dois braços; o braço BASE não tem a carta.

## 1 Método

- Jornadas completas do primeiro mundo pelo motor de produção (`JourneyPlaytestHarness.runJourney`: `AdventureEngine`/`JourneyDirector`, luta por `CoopPlaytestHarness.fight`), dupla no mesmo aparelho, rotas, bênçãos e empréstimos sorteados pela seed como na calibração J.1. Cada luta sai do `JourneyDirector` no ato e nível dela (modifiers de `JourneyBalance`, Vida por nível, Carga de abertura de Kael pelas escolhas da rota, Vida que passa de uma luta para a outra).
- Perfis de encontro = lutas da jornada, na **1ª tentativa**, quando a rota passa por elas: `guarda_alta` = Guarda alta: Sentinela da Lasca + Eco-Lobo (ato 1, rastros); `matilha` = Matilha de 3 Eco-Lobos (ato 2, caravana); `elite` = Elite: Sentinela Ancestral + Eco-Lobo (ato 4); `chefe` = Chefe com Carga: Kael (ato 5).
- Pares derivados do catálogo (toda carta com `alternativeTo`): braço BASE = decks-base + Ponte Flamejante; braço ALT = só C no lugar de A no deck do dono (Ponte: a mesma Ponte nos dois decks). Mesma coleção (base + C), mesmo rótulo de cenário, logo as mesmas seeds de jornada, de luta e dos bots nos dois braços.
- Duplas: `nov+nov` (Profile.NOVATO, 5% de ruído) com 1000 jornadas por braço; `bot+bot` (BotPlanner de produção, "competente") com 1000. Seeds 1–1000. Total: 4000 jornadas, 10086 lutas medidas, 6 s. Coleção igual em todos os braços: base + todas as cartas C (sem empréstimo possível). Braços BASE de pares diferentes que não saíram idênticos: 0 (esperado 0). Violações de invariante da jornada: 0.
- Estatística: diferenças pareadas por seed (ALT − BASE). Turnos = mediana interpolada (dados inteiros agrupados: `(m − 0,5) + (n/2 − #abaixo)/#em m`) e média. IC95 por bootstrap pareado (2000 reamostras das seeds, `Random(20261101)`). Derrota por braço com IC95 de Wilson.

### Leitura dos critérios B (§7.1), calculados no código

1. **Sem dominância.** Numa célula (perfil × dupla), C é "melhor que A além da tolerância" quando melhora a mediana de turnos em mais de 0.5 turno **ou** a derrota em mais de 3 pp, sem piorar nenhuma das duas além da tolerância. FALHA se, em alguma dupla, isso vale nos 4 perfis.
2. **Tolerância global.** A §7.1 lista a tolerância como critério próprio ("tolerância global"): leio como limite bilateral em **todas** as 8 células (4 perfis × 2 duplas): |Δ mediana interpolada de turnos| ≤ 0.5 e |Δ derrota na 1ª tentativa| ≤ 3 pp. Uma carta muito pior também falha (vira armadilha de compra). Decide a estimativa pontual; o IC vem ao lado, e "IC cruza" marca as decisões frágeis.
3. **Chefe.** |Δ derrota nov+nov na 1ª tentativa de Kael| ≤ 5 pp. Vale para as cartas novas; nas já vendidas é régua.

## 2 Linha de base (braço BASE, decks-base)

Do par `runa_da_fissura_vs_elo_inspiracao` (os braços BASE são os mesmos em todos os pares; ver a conferência na §1).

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
| Runa da Fissura (nova) | Elo de Inspiração | não | **PASSA** — nov+nov: melhor além da tolerância em 0/4; bot+bot: melhor além da tolerância em 0/4 | **FALHA** — pior Δ mediana -0.15 t [-0.21; -0.10] (guarda_alta, nov+nov); pior Δ derrota 8.5 pp [6.3; 10.6] (chefe, nov+nov); fora: derrota chefe/nov+nov | **FALHA** — Δ derrota Kael nov+nov 8.5 pp [6.3; 10.6] (base 7.6%, N=1000) |

**O que entra na loja (regra do Passo 4):** carta nova só se passar nos três critérios; carta já vendida não sai (uma falha dela é sinal sobre o critério ou o harness).

- Runa da Fissura: falha em (2), (3): fica fora da loja. Hoje no catálogo: fora da loja.

## 4 Tabela completa (1 pares × 4 perfis × 2 duplas)

Δ = ALT − BASE, pareado por seed, com IC95 bootstrap. "jog./luta" = jogadas (ActionExecuted PLAY) por luta: A no braço BASE e C no braço ALT. 1º U = turno médio do primeiro Supremo usado (entre as lutas com Supremo; % de lutas com Supremo ao lado). Ress. = % de lutas com Ressonância.

| par | dupla | perfil | N | mediana B→A | Δ mediana [IC] | Δ média [IC] | derrota B→A | Δ derrota pp [IC] | Vida perd. % B→A | Δ Vida pp [IC] | 1º U B→A (%U) | Ress. % B→A | jog./luta A(B) · C(A) | além da tol.? |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Runa da Fissura vs Elo de Inspiração | nov+nov | guarda_alta | 510 | 3.69→3.53 | -0.15 [-0.21; -0.10] | -0.10 [-0.13; -0.07] | 0.0→0.0 | 0.0 [0.0; 0.0] | 10.9→10.6 | -0.2 [-0.5; -0.0] | —→— (0→0%) | 0→0 | 0.14 · 0.78 | dentro |
| Runa da Fissura vs Elo de Inspiração | nov+nov | matilha | 515 | 4.70→4.69 | -0.01 [-0.06; 0.04] | 0.00 [-0.03; 0.04] | 0.0→0.0 | 0.0 [0.0; 0.0] | 25.7→28.4 | 2.7 [2.2; 3.3] | 4.91→4.89 (9→5%) | 0→0 | 0.17 · 1.05 | dentro |
| Runa da Fissura vs Elo de Inspiração | nov+nov | elite | 487 | 5.14→5.16 | 0.03 [-0.01; 0.07] | 0.02 [-0.02; 0.07] | 0.0→0.0 | 0.0 [0.0; 0.0] | 44.0→45.8 | 1.8 [0.8; 2.7] | 5.35→5.39 (14→11%) | 0→0 | 0.19 · 1.24 | dentro |
| Runa da Fissura vs Elo de Inspiração | nov+nov | chefe | 1000 | 7.99→8.02 | 0.03 [-0.03; 0.09] | 0.00 [-0.06; 0.06] | 7.6→16.1 | 8.5 [6.3; 10.6] | 38.9→43.4 | 4.5 [3.6; 5.3] | 5.98→6.21 (94→85%) | 7→6 | 0.23 · 1.73 | fora (d) |
| Runa da Fissura vs Elo de Inspiração | bot+bot | guarda_alta | 509 | 3.02→3.02 | 0.00 [-0.02; 0.02] | 0.01 [-0.03; 0.04] | 0.0→0.0 | 0.0 [0.0; 0.0] | 3.8→4.6 | 0.8 [0.5; 1.1] | 4.00→4.00 (1→0%) | 0→0 | 2.33 · 2.64 | dentro |
| Runa da Fissura vs Elo de Inspiração | bot+bot | matilha | 511 | 3.90→3.89 | -0.01 [-0.04; 0.03] | -0.01 [-0.05; 0.03] | 0.0→0.0 | 0.0 [0.0; 0.0] | 15.6→16.4 | 0.8 [0.5; 1.2] | 4.57→4.58 (8→10%) | 0→0 | 2.68 · 3.24 | dentro |
| Runa da Fissura vs Elo de Inspiração | bot+bot | elite | 511 | 4.59→4.52 | -0.07 [-0.14; 0.01] | -0.04 [-0.08; 0.00] | 0.0→0.0 | 0.0 [0.0; 0.0] | 16.9→18.0 | 1.1 [0.3; 1.9] | 4.86→4.79 (48→60%) | 5→8 | 3.02 · 3.57 | dentro |
| Runa da Fissura vs Elo de Inspiração | bot+bot | chefe | 1000 | 5.98→5.92 | -0.07 [-0.10; -0.03] | -0.10 [-0.14; -0.06] | 0.0→0.0 | 0.0 [0.0; 0.0] | 19.4→21.2 | 1.8 [1.2; 2.3] | 5.33→5.16 (100→100%) | 75→84 | 3.56 · 4.59 | dentro |

### Jogadas por luta de cada carta do deck (cartas novas; BASE → ALT)

- Runa da Fissura, nov+nov, chefe: Elo de Inspiração 0.23→0.00; Impacto do Alvorecer 9.42→9.50; Investida Rubra 4.84→4.89; Ponte Flamejante 17.84→17.02; Postura do Leão 0.25→0.26; Prisão de Cristal 8.34→8.13; Runa da Fissura 0.00→1.73; Véu Espelhado 2.17→1.69
- Runa da Fissura, nov+nov, elite: Elo de Inspiração 0.19→0.00; Impacto do Alvorecer 6.01→6.02; Investida Rubra 3.01→3.02; Ponte Flamejante 11.40→11.00; Postura do Leão 0.18→0.17; Prisão de Cristal 5.42→5.31; Runa da Fissura 0.00→1.24; Véu Espelhado 1.80→1.27
- Runa da Fissura, bot+bot, chefe: Elo de Inspiração 3.56→0.00; Impacto do Alvorecer 5.47→5.49; Investida Rubra 4.73→4.59; Ponte Flamejante 8.83→8.15; Postura do Leão 0.49→0.48; Prisão de Cristal 4.93→4.58; Runa da Fissura 0.00→4.59; Véu Espelhado 0.89→0.53
- Runa da Fissura, bot+bot, elite: Elo de Inspiração 3.02→0.00; Impacto do Alvorecer 4.14→4.08; Investida Rubra 3.58→3.47; Ponte Flamejante 6.23→5.65; Postura do Leão 0.40→0.40; Prisão de Cristal 3.60→3.44; Runa da Fissura 0.00→3.57; Véu Espelhado 0.86→0.58

## 5 Caso-limite: Runa da Fissura Bronze (Estilhaçar) + Impacto do Alvorecer Ouro no mesmo alvo

Números do catálogo: Impacto Ouro `baseDamage` = 26; Estilhaçar `shatterBonusPct` = 50% → teórico 26 × 1.50 = 39.0 antes de Guarda/Resistências (Runa Bronze: `baseDamage` = 0, `appliesShatter` = true).

Medido no braço ALT do par da Runa (todas as lutas e tentativas das jornadas, as duas duplas): 34352 turnos; Runa Bronze jogada em 5227 (15.22%); Impacto Ouro jogado em 4009 (11.67%); **Runa Bronze seguida de Impacto Ouro no mesmo alvo com o Estilhaçar pendente: 526 turnos (1.531%), 526 golpes**. Pico real desses golpes: dano bruto 52, recebido 52, aplicado (Vida + Guarda) 52. Golpes com dano bruto abaixo de 39: 0; igual: 1; acima: 525 (o dano bruto do evento já inclui os outros modificadores ativos na luta). Distribuição (dano bruto: golpes): 39: 1, 40: 76, 41: 6, 42: 76, 44: 95, 45: 80, 46: 55, 48: 40, 49: 36, 50: 16, 52: 45.

## 6 Arquivos

- `sidegrade-paridade-ajuste-runa_da_fissura-gold-baseDamage-0.csv`: uma linha por célula (par × dupla × perfil) com todas as métricas e ICs.
- `sidegrade-fights-ajuste-runa_da_fissura-gold-baseDamage-0.csv`: uma linha por luta medida (par, braço, dupla, perfil, seed).
- `sidegrade-jogadas-ajuste-runa_da_fissura-gold-baseDamage-0.csv`: jogadas por luta de cada carta, por par, dupla, perfil e braço.

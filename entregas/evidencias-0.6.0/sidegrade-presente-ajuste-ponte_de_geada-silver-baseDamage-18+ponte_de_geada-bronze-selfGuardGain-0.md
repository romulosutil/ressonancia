# Paridade de sidegrade — cartas do Presente (5.0-J.2) — AJUSTE À PARTE ponte_de_geada-silver-baseDamage-18+ponte_de_geada-bronze-selfGuardGain-0

Gerado em 2026-11-01 por `SidegradeParityHarness` (`SIDEGRADE_PARITY=1`, `SIDEGRADE_ADJUST=ponte_de_geada:SILVER:baseDamage=18+ponte_de_geada:BRONZE:selfGuardGain=0`). Ruleset `5.0-J.2` (conteúdo `0.6.0`). **Simulação com substitutos heurísticos de jogadores, não teste com pessoas.** Todos os números abaixo saem das lutas simuladas; nenhum texto foi escrito à mão sobre o resultado.

**Ajuste à parte (não gravado no catálogo):** Ponte de Geada: SILVER `baseDamage` 11 → 18; BRONZE `selfGuardGain` 3 → 0. Aplicado só ao config de cada luta (`fightConfig`), nos dois braços; o braço BASE não tem a carta.

## 1 Método

- Jornadas completas do primeiro mundo pelo motor de produção (`JourneyPlaytestHarness.runJourney`: `AdventureEngine`/`JourneyDirector`, luta por `CoopPlaytestHarness.fight`), dupla no mesmo aparelho, rotas, bênçãos e empréstimos sorteados pela seed como na calibração J.1. Cada luta sai do `JourneyDirector` no ato e nível dela (modifiers de `JourneyBalance`, Vida por nível, Carga de abertura de Kael pelas escolhas da rota, Vida que passa de uma luta para a outra).
- Perfis de encontro = lutas da jornada, na **1ª tentativa**, quando a rota passa por elas: `guarda_alta` = Guarda alta: Sentinela da Lasca + Eco-Lobo (ato 1, rastros); `matilha` = Matilha de 3 Eco-Lobos (ato 2, caravana); `elite` = Elite: Sentinela Ancestral + Eco-Lobo (ato 4); `chefe` = Chefe com Carga: Kael (ato 5).
- Pares derivados do catálogo (toda carta com `alternativeTo`): braço BASE = decks-base + Ponte Flamejante; braço ALT = só C no lugar de A no deck do dono (Ponte: a mesma Ponte nos dois decks). Mesma coleção (base + C), mesmo rótulo de cenário, logo as mesmas seeds de jornada, de luta e dos bots nos dois braços.
- Duplas: `nov+nov` (Profile.NOVATO, 5% de ruído) com 1000 jornadas por braço; `bot+bot` (BotPlanner de produção, "competente") com 1000. Seeds 1–1000. Total: 4000 jornadas, 10086 lutas medidas, 4 s. Coleção igual em todos os braços: base + todas as cartas C (sem empréstimo possível). Braços BASE de pares diferentes que não saíram idênticos: 0 (esperado 0). Violações de invariante da jornada: 0.
- Estatística: diferenças pareadas por seed (ALT − BASE). Turnos = mediana interpolada (dados inteiros agrupados: `(m − 0,5) + (n/2 − #abaixo)/#em m`) e média. IC95 por bootstrap pareado (2000 reamostras das seeds, `Random(20261101)`). Derrota por braço com IC95 de Wilson.

### Leitura dos critérios B (§7.1), calculados no código

1. **Sem dominância.** Numa célula (perfil × dupla), C é "melhor que A além da tolerância" quando melhora a mediana de turnos em mais de 0.5 turno **ou** a derrota em mais de 3 pp, sem piorar nenhuma das duas além da tolerância. FALHA se, em alguma dupla, isso vale nos 4 perfis.
2. **Tolerância global.** A §7.1 lista a tolerância como critério próprio ("tolerância global"): leio como limite bilateral em **todas** as 8 células (4 perfis × 2 duplas): |Δ mediana interpolada de turnos| ≤ 0.5 e |Δ derrota na 1ª tentativa| ≤ 3 pp. Uma carta muito pior também falha (vira armadilha de compra). Decide a estimativa pontual; o IC vem ao lado, e "IC cruza" marca as decisões frágeis.
3. **Chefe.** |Δ derrota nov+nov na 1ª tentativa de Kael| ≤ 5 pp. Vale para as cartas novas; nas já vendidas é régua.

## 2 Linha de base (braço BASE, decks-base)

Do par `ponte_de_geada_vs_ponte_flamejante` (os braços BASE são os mesmos em todos os pares; ver a conferência na §1).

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
| Ponte de Geada (nova) | Ponte Flamejante | não | **PASSA** — nov+nov: melhor além da tolerância em 1/4 (chefe); bot+bot: melhor além da tolerância em 0/4 | **FALHA** — pior Δ mediana 0.51 t [0.45; 0.57] (chefe, bot+bot); pior Δ derrota -3.4 pp [-5.3; -1.6] (chefe, nov+nov); fora: turnos chefe/bot+bot, derrota chefe/nov+nov | **PASSA** — Δ derrota Kael nov+nov -3.4 pp [-5.3; -1.6] (base 7.6%, N=1000) |

**O que entra na loja (regra do Passo 4):** carta nova só se passar nos três critérios; carta já vendida não sai (uma falha dela é sinal sobre o critério ou o harness).

- Ponte de Geada: falha em (2): fica fora da loja. Hoje no catálogo: fora da loja.

## 4 Tabela completa (1 pares × 4 perfis × 2 duplas)

Δ = ALT − BASE, pareado por seed, com IC95 bootstrap. "jog./luta" = jogadas (ActionExecuted PLAY) por luta: A no braço BASE e C no braço ALT. 1º U = turno médio do primeiro Supremo usado (entre as lutas com Supremo; % de lutas com Supremo ao lado). Ress. = % de lutas com Ressonância.

| par | dupla | perfil | N | mediana B→A | Δ mediana [IC] | Δ média [IC] | derrota B→A | Δ derrota pp [IC] | Vida perd. % B→A | Δ Vida pp [IC] | 1º U B→A (%U) | Ress. % B→A | jog./luta A(B) · C(A) | além da tol.? |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Ponte de Geada vs Ponte Flamejante | nov+nov | guarda_alta | 510 | 3.69→3.76 | 0.07 [0.02; 0.12] | 0.06 [0.02; 0.11] | 0.0→0.0 | 0.0 [0.0; 0.0] | 10.9→7.5 | -3.4 [-3.8; -3.1] | —→4.00 (0→0%) | 0→0 | 7.24 · 5.82 | dentro |
| Ponte de Geada vs Ponte Flamejante | nov+nov | matilha | 515 | 4.70→4.72 | 0.02 [-0.03; 0.08] | 0.04 [-0.01; 0.08] | 0.0→0.0 | 0.0 [0.0; 0.0] | 25.7→20.8 | -4.8 [-5.4; -4.2] | 4.91→4.98 (9→13%) | 0→0 | 9.96 · 7.91 | dentro |
| Ponte de Geada vs Ponte Flamejante | nov+nov | elite | 487 | 5.14→5.24 | 0.10 [0.05; 0.15] | 0.13 [0.08; 0.18] | 0.0→0.0 | 0.0 [0.0; 0.0] | 44.0→42.1 | -1.9 [-3.1; -0.7] | 5.35→5.31 (14→14%) | 0→0 | 11.40 · 9.27 | dentro |
| Ponte de Geada vs Ponte Flamejante | nov+nov | chefe | 1000 | 7.99→8.24 | 0.26 [0.19; 0.32] | 0.27 [0.20; 0.33] | 7.6→4.2 | -3.4 [-5.3; -1.6] | 38.9→33.3 | -5.6 [-6.5; -4.7] | 5.98→6.02 (94→97%) | 7→9 | 17.84 · 14.67 | C melhor |
| Ponte de Geada vs Ponte Flamejante | bot+bot | guarda_alta | 509 | 3.02→3.14 | 0.12 [0.09; 0.15] | 0.16 [0.13; 0.20] | 0.0→0.0 | 0.0 [0.0; 0.0] | 3.8→2.3 | -1.6 [-1.8; -1.3] | 4.00→4.00 (1→2%) | 0→0 | 3.82 · 3.63 | dentro |
| Ponte de Geada vs Ponte Flamejante | bot+bot | matilha | 511 | 3.90→4.00 | 0.10 [0.07; 0.13] | 0.15 [0.11; 0.19] | 0.0→0.0 | 0.0 [0.0; 0.0] | 15.6→10.7 | -4.9 [-5.4; -4.5] | 4.57→4.81 (8→12%) | 0→0 | 4.96 · 4.72 | dentro |
| Ponte de Geada vs Ponte Flamejante | bot+bot | elite | 511 | 4.59→4.88 | 0.29 [0.23; 0.36] | 0.27 [0.23; 0.32] | 0.0→0.0 | 0.0 [0.0; 0.0] | 16.9→15.6 | -1.3 [-2.0; -0.5] | 4.86→4.97 (48→70%) | 5→11 | 6.23 · 6.29 | dentro |
| Ponte de Geada vs Ponte Flamejante | bot+bot | chefe | 1000 | 5.98→6.49 | 0.51 [0.45; 0.57] | 0.56 [0.52; 0.60] | 0.0→0.0 | 0.0 [0.0; 0.0] | 19.4→14.9 | -4.5 [-5.0; -4.1] | 5.33→5.32 (100→100%) | 75→80 | 8.83 · 9.58 | fora (t) |

### Jogadas por luta de cada carta do deck (cartas novas; BASE → ALT)

- Ponte de Geada, nov+nov, chefe: Elo de Inspiração 0.23→0.26; Impacto do Alvorecer 9.42→9.81; Investida Rubra 4.84→7.28; Ponte de Geada 0.00→14.67; Ponte Flamejante 17.84→0.00; Postura do Leão 0.25→0.24; Prisão de Cristal 8.34→10.21; Véu Espelhado 2.17→2.20
- Ponte de Geada, nov+nov, elite: Elo de Inspiração 0.19→0.19; Impacto do Alvorecer 6.01→6.18; Investida Rubra 3.01→4.65; Ponte de Geada 0.00→9.27; Ponte Flamejante 11.40→0.00; Postura do Leão 0.18→0.20; Prisão de Cristal 5.42→6.33; Véu Espelhado 1.80→1.84
- Ponte de Geada, bot+bot, chefe: Elo de Inspiração 3.56→3.74; Impacto do Alvorecer 5.47→6.20; Investida Rubra 4.73→5.33; Ponte de Geada 0.00→9.58; Ponte Flamejante 8.83→0.00; Postura do Leão 0.49→0.48; Prisão de Cristal 4.93→5.68; Véu Espelhado 0.89→1.09
- Ponte de Geada, bot+bot, elite: Elo de Inspiração 3.02→3.06; Impacto do Alvorecer 4.14→4.38; Investida Rubra 3.58→3.79; Ponte de Geada 0.00→6.29; Ponte Flamejante 6.23→0.00; Postura do Leão 0.40→0.39; Prisão de Cristal 3.60→3.95; Véu Espelhado 0.86→1.02

## 5 Caso-limite: Runa da Fissura Bronze (Estilhaçar) + Impacto do Alvorecer Ouro no mesmo alvo

Não medido nesta rodada (o par da Runa não foi rodado).

## 6 Arquivos

- `sidegrade-paridade-ajuste-ponte_de_geada-silver-baseDamage-18+ponte_de_geada-bronze-selfGuardGain-0.csv`: uma linha por célula (par × dupla × perfil) com todas as métricas e ICs.
- `sidegrade-fights-ajuste-ponte_de_geada-silver-baseDamage-18+ponte_de_geada-bronze-selfGuardGain-0.csv`: uma linha por luta medida (par, braço, dupla, perfil, seed).
- `sidegrade-jogadas-ajuste-ponte_de_geada-silver-baseDamage-18+ponte_de_geada-bronze-selfGuardGain-0.csv`: jogadas por luta de cada carta, por par, dupla, perfil e braço.

# Paridade de sidegrade — cartas de Voltéria (5.0-J.2) — AJUSTE À PARTE sentenca_em_contagem-bronze-delayedDamage-14

Gerado em 2026-11-05 por `SidegradeParityHarness` (`SIDEGRADE_PARITY=1`, `SIDEGRADE_ERA=futuro_volteria`, `SIDEGRADE_ADJUST=sentenca_em_contagem:BRONZE:delayedDamage=14`). Ruleset `5.0-J.2` (conteúdo `0.6.0`). **Simulação com substitutos heurísticos de jogadores, não teste com pessoas.** Todos os números abaixo saem das lutas simuladas; nenhum texto foi escrito à mão sobre o resultado.

**Bot das duplas com bot nesta rodada: botu (bridge-8-utilidade).** PB-6 em A: o Presente é medido com o `bridge-7-elo-janela` e Voltéria com o `bridge-8-utilidade`; as eras foram medidas com bots diferentes.

**Ajuste à parte (não gravado no catálogo):** Sentença em Contagem: BRONZE `delayedDamage` 10 → 14. Aplicado só ao config de cada luta (`fightConfig`), nos dois braços; o braço BASE não tem a carta.

## 1 Método

- Jornadas completas de `volteria` (Voltéria) pelo motor de produção (`JourneyPlaytestHarness.runJourney`: `AdventureEngine`/`JourneyDirector`, luta por `CoopPlaytestHarness.fight`), **sem Provas**, com a Crônica vazia; rotas e bênçãos sorteadas pela seed. Cada luta sai do `JourneyDirector` no ato e nível dela (modifiers da era, Vida por nível, Carga de abertura do chefe pelas escolhas da rota, Vida que passa de uma luta para a outra).
- Perfis de encontro = lutas da jornada, na **1ª tentativa**, quando a rota passa por elas: `guarda_alta` = Guarda alta: Segurança Cromado + Drone de Varredura (ato 1, sinal); `matilha` = Matilha de 3 Drones de Varredura (ato 2, bonde); `elite` = Elite: Executor Cromo + Drone de Varredura (ato 4); `chefe` = Chefe com Carga: Aurora Perpétua (ato 5); `mercado` = 2 Drones de Varredura (ato 1, mercado; 5º perfil, só relatório).
- Pares derivados do catálogo (toda carta com `alternativeTo` da era): braço BASE = decks-base + Ponte Flamejante; braço ALT = só C no lugar de A no deck do dono (Ponte: a mesma Ponte nos dois decks). Mesma coleção em todos os braços (base + as cartas C das duas eras, porque a jornada de Voltéria empresta cartas do Presente), mesmo rótulo de cenário, logo as mesmas seeds de jornada, de luta e dos bots nos dois braços. Rótulo das seeds: `etapa9/volteria/<dupla>`, sem o código do perfil (as configurações do bot saem pareadas entre si).
- Perfil NOVATO e cartas novas (só código de teste, `PlayerProfiles`): a Inspiração que mira inimigo entra no último recurso do novato no mesmo lugar do Elo Bronze, no alvo da esquerda; o NOVATO mira sempre o inimigo da esquerda.
- Duplas: `nov+nov` (Rhen nov, Ilsa nov, dupla no mesmo aparelho) com 3000 jornadas por braço; `bot+bot` (Rhen botu, Ilsa botu, dupla no mesmo aparelho) com 3000 jornadas por braço. Seeds a partir de 1. Total: 12000 jornadas, 41868 lutas medidas, 30 s com 12 threads. Empréstimos vistos nos braços: 0 (esperado 0). Braços BASE de pares diferentes que não saíram idênticos: 0 (esperado 0). Violações de invariante da jornada: 0.
- Estatística: diferenças pareadas por seed (ALT − BASE). Turnos = mediana interpolada (dados inteiros agrupados: `(m − 0,5) + (n/2 − #abaixo)/#em m`) e média. IC95 por bootstrap pareado (2000 reamostras das seeds, `Random(20261101)`). Derrota por braço com IC95 de Wilson. Célula com derrota BASE < 2% = "sem poder de medida" para derrota (continua no critério).

### Leitura dos critérios B (§7.1), calculados no código (D1-A)

1. **Sem dominância.** Numa célula (perfil × dupla), C é "melhor que A além da tolerância" quando melhora a mediana de turnos em mais de 0.5 turno **ou** a derrota em mais de 3 pp, sem piorar nenhuma das duas além da tolerância. FALHA se, em alguma dupla do veredito, isso vale nos 4 perfis.
2. **Tolerância.** Limite bilateral em **todas** as células dos 4 perfis × duplas do veredito (`nov+nov` e `bot+bot`): |Δ mediana interpolada de turnos| ≤ 0.5 e |Δ derrota na 1ª tentativa| ≤ 3 pp. Decide a estimativa pontual; "IC cruza" marca as decisões frágeis.
3. **Chefe.** |Δ derrota nov+nov na 1ª tentativa de Aurora| ≤ 5 pp.

## 2 Linha de base (braço BASE, decks-base)

Do par `sentenca_em_contagem_vs_prisao_cristal` (os braços BASE são os mesmos em todos os pares; ver a conferência na §1).

| dupla | perfil | N | turnos média | mediana interp. | derrota 1ª [IC95 Wilson] | Vida perdida % | Vida na chegada % | sem poder de medida (derrota)? |
|---|---|---|---|---|---|---|---|---|
| nov+nov | guarda_alta | 1501 | 3.60 | 3.66 | 0.0% [0.0; 0.3] | 10.8 | 100.0 | SIM |
| nov+nov | matilha | 1493 | 4.59 | 4.66 | 0.0% [0.0; 0.3] | 25.2 | 88.9 | SIM |
| nov+nov | elite | 3000 | 5.17 | 5.13 | 0.4% [0.2; 0.7] | 43.6 | 91.4 | SIM |
| nov+nov | chefe | 3000 | 7.58 | 7.71 | 25.7% [24.2; 27.3] | 35.6 | 52.6 | não |
| nov+nov | mercado | 1499 | 3.48 | 3.47 | 0.0% [0.0; 0.3] | 14.4 | 100.0 | SIM |
| bot+bot | guarda_alta | 1536 | 3.08 | 3.05 | 0.0% [0.0; 0.2] | 2.7 | 100.0 | SIM |
| bot+bot | matilha | 1441 | 3.69 | 3.73 | 0.0% [0.0; 0.3] | 9.8 | 96.1 | SIM |
| bot+bot | elite | 3000 | 4.55 | 4.59 | 0.0% [0.0; 0.1] | 15.6 | 95.7 | SIM |
| bot+bot | chefe | 3000 | 5.99 | 5.98 | 0.0% [0.0; 0.1] | 13.0 | 81.8 | SIM |
| bot+bot | mercado | 1464 | 2.95 | 2.97 | 0.0% [0.0; 0.3] | 6.2 | 100.0 | SIM |

## 3 Veredito por carta (D1-A)

| carta C (nova?) | contra A | à venda no J.2 | (1) sem dominância | (2) tolerância ±0.5 t / ±3 pp | (3) Aurora nov+nov ≤ 5 pp |
|---|---|---|---|---|---|
| Sentença em Contagem (nova) | Prisão de Cristal | não | **PASSA** — nov+nov: melhor além da tolerância em 0/4; bot+bot: melhor além da tolerância em 0/4 | **FALHA** — pior Δ mediana 0.71 t [0.68; 0.74] (elite, nov+nov); pior Δ derrota 40.2 pp [38.0; 42.4] (chefe, nov+nov); fora: turnos elite/nov+nov, derrota elite/nov+nov, derrota chefe/nov+nov | **FALHA** — Δ derrota Aurora nov+nov 40.2 pp [38.0; 42.4] (base 25.7%, N=3000) |

## 4 Tabela completa (1 pares × 5 perfis × 2 duplas)

Δ = ALT − BASE, pareado por seed, com IC95 bootstrap. "jog./luta" = jogadas (ActionExecuted PLAY) por luta: A no braço BASE e C no braço ALT. 1º U = turno médio do primeiro Supremo usado (entre as lutas com Supremo; % de lutas com Supremo ao lado). Ress. = % de lutas com Ressonância. "só rel." = célula fora do critério (dupla `nov+bot` ou 5º perfil). "s/ poder" = derrota BASE < 2%.

| par | dupla | perfil | N | mediana B→A | Δ mediana [IC] | Δ média [IC] | derrota B→A | Δ derrota pp [IC] | Vida perd. % B→A | Δ Vida pp [IC] | 1º U B→A (%U) | Ress. % B→A | jog./luta A(B) · C(A) | além da tol.? |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Sentença em Contagem vs Prisão de Cristal | nov+nov | guarda_alta | 1501 | 3.66→4.02 | 0.36 [0.33; 0.39] | 0.43 [0.41; 0.46] | 0.0→0.0 | 0.0 [0.0; 0.0] | 10.8→17.6 | 6.8 [6.5; 7.1] | 4.00→4.75 (0→0%) | 0→0 | 3.46 · 0.16 | dentro, s/ poder |
| Sentença em Contagem vs Prisão de Cristal | nov+nov | matilha | 1493 | 4.66→5.10 | 0.45 [0.42; 0.48] | 0.56 [0.53; 0.59] | 0.0→0.1 | 0.1 [0.0; 0.2] | 25.2→28.7 | 3.5 [3.1; 4.0] | 4.95→5.26 (10→10%) | 0→0 | 4.70 · 0.18 | dentro, s/ poder |
| Sentença em Contagem vs Prisão de Cristal | nov+nov | elite | 3000 | 5.13→5.84 | 0.71 [0.68; 0.74] | 0.68 [0.65; 0.71] | 0.4→6.2 | 5.8 [5.0; 6.7] | 43.6→60.3 | 16.7 [16.1; 17.2] | 5.26→5.92 (14→15%) | 0→0 | 5.43 · 0.23 | fora (t+d), s/ poder |
| Sentença em Contagem vs Prisão de Cristal | nov+nov | chefe | 3000 | 7.71→7.70 | -0.01 [-0.08; 0.06] | -0.08 [-0.15; -0.02] | 25.7→65.9 | 40.2 [38.0; 42.4] | 35.6→33.0 | -2.6 [-3.1; -2.1] | 5.82→6.29 (85→62%) | 5→4 | 7.89 · 0.27 | fora (d) |
| Sentença em Contagem vs Prisão de Cristal | nov+nov | mercado | 1499 | 3.47→3.93 | 0.46 [0.42; 0.50] | 0.41 [0.38; 0.43] | 0.0→0.0 | 0.0 [0.0; 0.0] | 14.4→12.2 | -2.1 [-2.5; -1.8] | 4.00→4.00 (0→0%) | 0→0 | 3.41 · 0.15 | dentro (IC cruza), só rel., s/ poder |
| Sentença em Contagem vs Prisão de Cristal | bot+bot | guarda_alta | 1536 | 3.05→2.96 | -0.09 [-0.10; -0.08] | -0.15 [-0.17; -0.13] | 0.0→0.0 | 0.0 [0.0; 0.0] | 2.7→5.1 | 2.4 [2.2; 2.6] | 4.00→4.00 (1→0%) | 0→0 | 2.58 · 2.54 | dentro, s/ poder |
| Sentença em Contagem vs Prisão de Cristal | bot+bot | matilha | 1441 | 3.73→3.54 | -0.19 [-0.23; -0.15] | -0.15 [-0.18; -0.12] | 0.0→0.0 | 0.0 [0.0; 0.0] | 9.8→12.9 | 3.1 [2.9; 3.4] | 4.55→4.38 (7→5%) | 0→0 | 2.88 · 3.14 | dentro, s/ poder |
| Sentença em Contagem vs Prisão de Cristal | bot+bot | elite | 3000 | 4.59→4.28 | -0.31 [-0.34; -0.28] | -0.20 [-0.22; -0.18] | 0.0→0.0 | 0.0 [0.0; 0.0] | 15.6→20.4 | 4.8 [4.4; 5.2] | 4.83→4.77 (58→39%) | 6→3 | 3.60 · 3.73 | dentro, s/ poder |
| Sentença em Contagem vs Prisão de Cristal | bot+bot | chefe | 3000 | 5.98→5.83 | -0.15 [-0.17; -0.12] | -0.19 [-0.22; -0.17] | 0.0→0.0 | 0.0 [0.0; 0.0] | 13.0→15.5 | 2.5 [2.2; 2.8] | 5.16→5.23 (100→100%) | 81→81 | 4.47 · 4.83 | dentro, s/ poder |
| Sentença em Contagem vs Prisão de Cristal | bot+bot | mercado | 1464 | 2.97→2.84 | -0.13 [-0.15; -0.11] | -0.18 [-0.20; -0.16] | 0.0→0.0 | 0.0 [0.0; 0.0] | 6.2→10.0 | 3.7 [3.5; 4.0] | 4.00→4.00 (0→0%) | 0→0 | 2.45 · 2.42 | dentro, só rel., s/ poder |

### Jogadas por luta de cada carta do deck (cartas novas; BASE → ALT)

- Sentença em Contagem, nov+nov, guarda_alta: Elo de Inspiração 0.12→1.22; Impacto do Alvorecer 4.07→4.64; Investida Rubra 1.96→2.31; Ponte Flamejante 7.18→8.45; Postura do Leão 0.12→0.13; Prisão de Cristal 3.46→0.00; Sentença em Contagem 0.00→0.16; Véu Espelhado 1.43→3.53
- Sentença em Contagem, nov+nov, matilha: Elo de Inspiração 0.15→1.55; Impacto do Alvorecer 5.17→5.90; Investida Rubra 2.65→3.02; Ponte Flamejante 9.88→11.24; Postura do Leão 0.15→0.17; Prisão de Cristal 4.70→0.00; Sentença em Contagem 0.00→0.18; Véu Espelhado 1.67→4.72
- Sentença em Contagem, nov+nov, elite: Elo de Inspiração 0.17→1.64; Impacto do Alvorecer 5.98→6.71; Investida Rubra 3.05→3.47; Ponte Flamejante 11.19→12.81; Postura do Leão 0.18→0.21; Prisão de Cristal 5.43→0.00; Sentença em Contagem 0.00→0.23; Véu Espelhado 1.81→5.45
- Sentença em Contagem, nov+nov, chefe: Elo de Inspiração 0.23→1.87; Impacto do Alvorecer 8.93→8.40; Investida Rubra 4.62→4.32; Ponte Flamejante 16.78→16.55; Postura do Leão 0.26→0.24; Prisão de Cristal 7.89→0.00; Sentença em Contagem 0.00→0.27; Véu Espelhado 2.11→6.96
- Sentença em Contagem, nov+nov, mercado: Elo de Inspiração 0.11→1.18; Impacto do Alvorecer 3.93→4.43; Investida Rubra 1.86→2.16; Ponte Flamejante 7.02→8.02; Postura do Leão 0.11→0.13; Prisão de Cristal 3.41→0.00; Sentença em Contagem 0.00→0.15; Véu Espelhado 1.37→3.41
- Sentença em Contagem, bot+bot, guarda_alta: Elo de Inspiração 2.17→2.08; Impacto do Alvorecer 2.54→2.46; Investida Rubra 2.29→2.25; Ponte Flamejante 3.99→3.65; Postura do Leão 1.04→1.00; Prisão de Cristal 2.58→0.00; Sentença em Contagem 0.00→2.54; Véu Espelhado 0.59→0.81
- Sentença em Contagem, bot+bot, matilha: Elo de Inspiração 2.33→2.15; Impacto do Alvorecer 3.06→2.97; Investida Rubra 2.80→2.79; Ponte Flamejante 4.37→3.99; Postura do Leão 1.36→1.31; Prisão de Cristal 2.88→0.00; Sentença em Contagem 0.00→3.14; Véu Espelhado 1.09→1.18
- Sentença em Contagem, bot+bot, elite: Elo de Inspiração 2.86→2.74; Impacto do Alvorecer 3.60→3.48; Investida Rubra 3.22→3.24; Ponte Flamejante 5.93→5.54; Postura do Leão 1.71→1.65; Prisão de Cristal 3.60→0.00; Sentença em Contagem 0.00→3.73; Véu Espelhado 1.11→1.32
- Sentença em Contagem, bot+bot, chefe: Elo de Inspiração 3.56→3.40; Impacto do Alvorecer 4.91→4.55; Investida Rubra 4.41→4.28; Ponte Flamejante 8.26→7.40; Postura do Leão 1.98→2.00; Prisão de Cristal 4.47→0.00; Sentença em Contagem 0.00→4.83; Véu Espelhado 1.65→1.85
- Sentença em Contagem, bot+bot, mercado: Elo de Inspiração 2.01→1.94; Impacto do Alvorecer 2.37→2.26; Investida Rubra 2.12→2.03; Ponte Flamejante 3.48→3.19; Postura do Leão 1.13→1.09; Prisão de Cristal 2.45→0.00; Sentença em Contagem 0.00→2.42; Véu Espelhado 0.61→0.66

## 5 Métricas novas (só relatório; B9.8)

Somadas nos 4 perfis do critério, BASE → ALT. Quedas = heróis Caídos por luta. Sentença: % das marcas que não detonaram no turno (alvo morto antes). Canhão: % das jogadas em Ouro. Alvorada: % das jogadas com Sincronia (o 1º golpe dela num inimigo que o parceiro já acertou no turno, definição da etapa-8-medicao §1, para qualquer herói) e % com um único inimigo vivo no início do turno. Por célula, em `sidegrade-volteria-metricas-ajuste-sentenca_em_contagem-bronze-delayedDamage-14.csv`.

| par | dupla | quedas Rhen/luta B→A | quedas Ilsa/luta B→A | Sentença perdida % (marcas) | Canhão em Ouro % (jogadas) | Alvorada c/ Sincronia % (jogadas) | Alvorada c/ 1 inimigo % |
|---|---|---|---|---|---|---|---|
| Sentença em Contagem vs Prisão de Cristal | nov+nov | 0.095→0.249 | 0.106→0.255 | —→11.8 (2013) | —→— | —→— | — |
| Sentença em Contagem vs Prisão de Cristal | bot+bot | 0.000→0.000 | 0.000→0.000 | —→13.1 (34103) | —→— | —→— | — |

## 6 Caso-limite

Os casos-limite de Voltéria (B9.11) são medidos à parte, num braço próprio fora dos pares, e não nesta rodada.

## 7 Arquivos

- `sidegrade-volteria-paridade-ajuste-sentenca_em_contagem-bronze-delayedDamage-14.csv`: uma linha por célula (par × dupla × perfil) com todas as métricas e ICs (formato de 01/11).
- `sidegrade-volteria-fights-ajuste-sentenca_em_contagem-bronze-delayedDamage-14.csv`: uma linha por luta medida (par, braço, dupla, perfil, seed).
- `sidegrade-volteria-jogadas-ajuste-sentenca_em_contagem-bronze-delayedDamage-14.csv`: jogadas por luta de cada carta, por par, dupla, perfil e braço.
- `sidegrade-volteria-metricas-ajuste-sentenca_em_contagem-bronze-delayedDamage-14.csv`: as métricas novas da Etapa 9 (B9.7, B9.8, B9.10), uma linha por célula.

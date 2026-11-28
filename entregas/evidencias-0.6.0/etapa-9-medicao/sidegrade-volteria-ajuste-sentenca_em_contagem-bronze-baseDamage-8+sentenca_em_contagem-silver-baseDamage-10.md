# Paridade de sidegrade — cartas de Voltéria (5.0-J.2) — AJUSTE À PARTE sentenca_em_contagem-bronze-baseDamage-8+sentenca_em_contagem-silver-baseDamage-10

Gerado em 2026-11-05 por `SidegradeParityHarness` (`SIDEGRADE_PARITY=1`, `SIDEGRADE_ERA=futuro_volteria`, `SIDEGRADE_ADJUST=sentenca_em_contagem:BRONZE:baseDamage=8+sentenca_em_contagem:SILVER:baseDamage=10`). Ruleset `5.0-J.2` (conteúdo `0.6.0`). **Simulação com substitutos heurísticos de jogadores, não teste com pessoas.** Todos os números abaixo saem das lutas simuladas; nenhum texto foi escrito à mão sobre o resultado.

**Bot das duplas com bot nesta rodada: botu (bridge-8-utilidade).** PB-6 em A: o Presente é medido com o `bridge-7-elo-janela` e Voltéria com o `bridge-8-utilidade`; as eras foram medidas com bots diferentes.

**Ajuste à parte (não gravado no catálogo):** Sentença em Contagem: BRONZE `baseDamage` 0 → 8; SILVER `baseDamage` 0 → 10. Aplicado só ao config de cada luta (`fightConfig`), nos dois braços; o braço BASE não tem a carta.

## 1 Método

- Jornadas completas de `volteria` (Voltéria) pelo motor de produção (`JourneyPlaytestHarness.runJourney`: `AdventureEngine`/`JourneyDirector`, luta por `CoopPlaytestHarness.fight`), **sem Provas**, com a Crônica vazia; rotas e bênçãos sorteadas pela seed. Cada luta sai do `JourneyDirector` no ato e nível dela (modifiers da era, Vida por nível, Carga de abertura do chefe pelas escolhas da rota, Vida que passa de uma luta para a outra).
- Perfis de encontro = lutas da jornada, na **1ª tentativa**, quando a rota passa por elas: `guarda_alta` = Guarda alta: Segurança Cromado + Drone de Varredura (ato 1, sinal); `matilha` = Matilha de 3 Drones de Varredura (ato 2, bonde); `elite` = Elite: Executor Cromo + Drone de Varredura (ato 4); `chefe` = Chefe com Carga: Aurora Perpétua (ato 5); `mercado` = 2 Drones de Varredura (ato 1, mercado; 5º perfil, só relatório).
- Pares derivados do catálogo (toda carta com `alternativeTo` da era): braço BASE = decks-base + Ponte Flamejante; braço ALT = só C no lugar de A no deck do dono (Ponte: a mesma Ponte nos dois decks). Mesma coleção em todos os braços (base + as cartas C das duas eras, porque a jornada de Voltéria empresta cartas do Presente), mesmo rótulo de cenário, logo as mesmas seeds de jornada, de luta e dos bots nos dois braços. Rótulo das seeds: `etapa9/volteria/<dupla>`, sem o código do perfil (as configurações do bot saem pareadas entre si).
- Perfil NOVATO e cartas novas (só código de teste, `PlayerProfiles`): a Inspiração que mira inimigo entra no último recurso do novato no mesmo lugar do Elo Bronze, no alvo da esquerda; o NOVATO mira sempre o inimigo da esquerda.
- Duplas: `nov+nov` (Rhen nov, Ilsa nov, dupla no mesmo aparelho) com 3000 jornadas por braço; `bot+bot` (Rhen botu, Ilsa botu, dupla no mesmo aparelho) com 3000 jornadas por braço. Seeds a partir de 1. Total: 12000 jornadas, 41868 lutas medidas, 40 s com 12 threads. Empréstimos vistos nos braços: 0 (esperado 0). Braços BASE de pares diferentes que não saíram idênticos: 0 (esperado 0). Violações de invariante da jornada: 0.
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
| Sentença em Contagem (nova) | Prisão de Cristal | não | **PASSA** — nov+nov: melhor além da tolerância em 1/4 (guarda_alta); bot+bot: melhor além da tolerância em 0/4 | **FALHA** — pior Δ mediana -0.53 t [-0.57; -0.50] (guarda_alta, nov+nov); pior Δ derrota 13.1 pp [11.2; 14.9] (chefe, nov+nov); fora: turnos guarda_alta/nov+nov, derrota chefe/nov+nov | **FALHA** — Δ derrota Aurora nov+nov 13.1 pp [11.2; 14.9] (base 25.7%, N=3000) |

## 4 Tabela completa (1 pares × 5 perfis × 2 duplas)

Δ = ALT − BASE, pareado por seed, com IC95 bootstrap. "jog./luta" = jogadas (ActionExecuted PLAY) por luta: A no braço BASE e C no braço ALT. 1º U = turno médio do primeiro Supremo usado (entre as lutas com Supremo; % de lutas com Supremo ao lado). Ress. = % de lutas com Ressonância. "só rel." = célula fora do critério (dupla `nov+bot` ou 5º perfil). "s/ poder" = derrota BASE < 2%.

| par | dupla | perfil | N | mediana B→A | Δ mediana [IC] | Δ média [IC] | derrota B→A | Δ derrota pp [IC] | Vida perd. % B→A | Δ Vida pp [IC] | 1º U B→A (%U) | Ress. % B→A | jog./luta A(B) · C(A) | além da tol.? |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Sentença em Contagem vs Prisão de Cristal | nov+nov | guarda_alta | 1501 | 3.66→3.13 | -0.53 [-0.57; -0.50] | -0.40 [-0.43; -0.37] | 0.0→0.0 | 0.0 [0.0; 0.0] | 10.8→10.6 | -0.2 [-0.3; -0.0] | 4.00→— (0→0%) | 0→0 | 3.46 · 3.00 | C melhor, s/ poder |
| Sentença em Contagem vs Prisão de Cristal | nov+nov | matilha | 1493 | 4.66→4.18 | -0.48 [-0.51; -0.44] | -0.34 [-0.37; -0.31] | 0.0→0.0 | 0.0 [0.0; 0.0] | 25.2→27.8 | 2.5 [2.3; 2.8] | 4.95→4.92 (10→3%) | 0→0 | 4.70 · 3.70 | dentro (IC cruza), s/ poder |
| Sentença em Contagem vs Prisão de Cristal | nov+nov | elite | 3000 | 5.13→4.87 | -0.26 [-0.28; -0.24] | -0.33 [-0.35; -0.31] | 0.4→0.5 | 0.1 [-0.2; 0.4] | 43.6→46.4 | 2.7 [2.3; 3.1] | 5.26→5.02 (14→6%) | 0→0 | 5.43 · 4.21 | dentro, s/ poder |
| Sentença em Contagem vs Prisão de Cristal | nov+nov | chefe | 3000 | 7.71→7.21 | -0.50 [-0.55; -0.45] | -0.45 [-0.50; -0.40] | 25.7→38.8 | 13.1 [11.2; 14.9] | 35.6→38.3 | 2.6 [2.2; 3.1] | 5.82→6.06 (85→69%) | 5→5 | 7.89 · 5.07 | fora (d) |
| Sentença em Contagem vs Prisão de Cristal | nov+nov | mercado | 1499 | 3.47→3.05 | -0.42 [-0.46; -0.38] | -0.40 [-0.42; -0.37] | 0.0→0.0 | 0.0 [0.0; 0.0] | 14.4→16.3 | 2.0 [1.8; 2.2] | 4.00→— (0→0%) | 0→0 | 3.41 · 2.86 | dentro, só rel., s/ poder |
| Sentença em Contagem vs Prisão de Cristal | bot+bot | guarda_alta | 1536 | 3.05→2.90 | -0.15 [-0.16; -0.13] | -0.24 [-0.26; -0.22] | 0.0→0.0 | 0.0 [0.0; 0.0] | 2.7→4.4 | 1.7 [1.5; 1.9] | 4.00→4.00 (1→0%) | 0→0 | 2.58 · 2.48 | dentro, s/ poder |
| Sentença em Contagem vs Prisão de Cristal | bot+bot | matilha | 1441 | 3.73→3.32 | -0.42 [-0.45; -0.38] | -0.30 [-0.33; -0.28] | 0.0→0.0 | 0.0 [0.0; 0.0] | 9.8→12.3 | 2.5 [2.2; 2.8] | 4.55→4.23 (7→3%) | 0→0 | 2.88 · 3.13 | dentro, s/ poder |
| Sentença em Contagem vs Prisão de Cristal | bot+bot | elite | 3000 | 4.59→4.12 | -0.47 [-0.50; -0.44] | -0.38 [-0.40; -0.36] | 0.0→0.0 | 0.0 [0.0; 0.0] | 15.6→17.6 | 2.0 [1.6; 2.3] | 4.83→4.62 (58→31%) | 6→2 | 3.60 · 3.68 | dentro (IC cruza), s/ poder |
| Sentença em Contagem vs Prisão de Cristal | bot+bot | chefe | 3000 | 5.98→5.64 | -0.34 [-0.37; -0.31] | -0.38 [-0.40; -0.35] | 0.0→0.0 | 0.0 [0.0; 0.0] | 13.0→16.4 | 3.4 [3.1; 3.7] | 5.16→5.22 (100→99%) | 81→74 | 4.47 · 4.99 | dentro, s/ poder |
| Sentença em Contagem vs Prisão de Cristal | bot+bot | mercado | 1464 | 2.97→2.69 | -0.28 [-0.31; -0.25] | -0.33 [-0.35; -0.30] | 0.0→0.0 | 0.0 [0.0; 0.0] | 6.2→9.3 | 3.1 [2.9; 3.3] | 4.00→— (0→0%) | 0→0 | 2.45 · 2.34 | dentro, só rel., s/ poder |

### Jogadas por luta de cada carta do deck (cartas novas; BASE → ALT)

- Sentença em Contagem, nov+nov, guarda_alta: Elo de Inspiração 0.12→0.12; Impacto do Alvorecer 4.07→3.62; Investida Rubra 1.96→1.78; Ponte Flamejante 7.18→6.68; Postura do Leão 0.12→0.11; Prisão de Cristal 3.46→0.00; Sentença em Contagem 0.00→3.00; Véu Espelhado 1.43→1.49
- Sentença em Contagem, nov+nov, matilha: Elo de Inspiração 0.15→0.17; Impacto do Alvorecer 5.17→4.83; Investida Rubra 2.65→2.47; Ponte Flamejante 9.88→9.29; Postura do Leão 0.15→0.15; Prisão de Cristal 4.70→0.00; Sentença em Contagem 0.00→3.70; Véu Espelhado 1.67→1.95
- Sentença em Contagem, nov+nov, elite: Elo de Inspiração 0.17→0.19; Impacto do Alvorecer 5.98→5.52; Investida Rubra 3.05→2.86; Ponte Flamejante 11.19→10.65; Postura do Leão 0.18→0.17; Prisão de Cristal 5.43→0.00; Sentença em Contagem 0.00→4.21; Véu Espelhado 1.81→2.27
- Sentença em Contagem, nov+nov, chefe: Elo de Inspiração 0.23→0.26; Impacto do Alvorecer 8.93→8.36; Investida Rubra 4.62→4.32; Ponte Flamejante 16.78→16.10; Postura do Leão 0.26→0.23; Prisão de Cristal 7.89→0.00; Sentença em Contagem 0.00→5.07; Véu Espelhado 2.11→3.50
- Sentença em Contagem, nov+nov, mercado: Elo de Inspiração 0.11→0.13; Impacto do Alvorecer 3.93→3.45; Investida Rubra 1.86→1.63; Ponte Flamejante 7.02→6.42; Postura do Leão 0.11→0.10; Prisão de Cristal 3.41→0.00; Sentença em Contagem 0.00→2.86; Véu Espelhado 1.37→1.36
- Sentença em Contagem, bot+bot, guarda_alta: Elo de Inspiração 2.17→2.08; Impacto do Alvorecer 2.54→2.34; Investida Rubra 2.29→2.13; Ponte Flamejante 3.99→3.35; Postura do Leão 1.04→0.95; Prisão de Cristal 2.58→0.00; Sentença em Contagem 0.00→2.48; Véu Espelhado 0.59→0.77
- Sentença em Contagem, bot+bot, matilha: Elo de Inspiração 2.33→2.18; Impacto do Alvorecer 3.06→2.82; Investida Rubra 2.80→2.64; Ponte Flamejante 4.37→3.70; Postura do Leão 1.36→1.26; Prisão de Cristal 2.88→0.00; Sentença em Contagem 0.00→3.13; Véu Espelhado 1.09→1.09
- Sentença em Contagem, bot+bot, elite: Elo de Inspiração 2.86→2.68; Impacto do Alvorecer 3.60→3.39; Investida Rubra 3.22→3.16; Ponte Flamejante 5.93→5.27; Postura do Leão 1.71→1.57; Prisão de Cristal 3.60→0.00; Sentença em Contagem 0.00→3.68; Véu Espelhado 1.11→1.22
- Sentença em Contagem, bot+bot, chefe: Elo de Inspiração 3.56→3.28; Impacto do Alvorecer 4.91→4.44; Investida Rubra 4.41→4.10; Ponte Flamejante 8.26→6.98; Postura do Leão 1.98→1.89; Prisão de Cristal 4.47→0.00; Sentença em Contagem 0.00→4.99; Véu Espelhado 1.65→1.63
- Sentença em Contagem, bot+bot, mercado: Elo de Inspiração 2.01→1.91; Impacto do Alvorecer 2.37→2.13; Investida Rubra 2.12→1.88; Ponte Flamejante 3.48→2.92; Postura do Leão 1.13→1.08; Prisão de Cristal 2.45→0.00; Sentença em Contagem 0.00→2.34; Véu Espelhado 0.61→0.64

## 5 Métricas novas (só relatório; B9.8)

Somadas nos 4 perfis do critério, BASE → ALT. Quedas = heróis Caídos por luta. Sentença: % das marcas que não detonaram no turno (alvo morto antes). Canhão: % das jogadas em Ouro. Alvorada: % das jogadas com Sincronia (o 1º golpe dela num inimigo que o parceiro já acertou no turno, definição da etapa-8-medicao §1, para qualquer herói) e % com um único inimigo vivo no início do turno. Por célula, em `sidegrade-volteria-metricas-ajuste-sentenca_em_contagem-bronze-baseDamage-8+sentenca_em_contagem-silver-baseDamage-10.csv`.

| par | dupla | quedas Rhen/luta B→A | quedas Ilsa/luta B→A | Sentença perdida % (marcas) | Canhão em Ouro % (jogadas) | Alvorada c/ Sincronia % (jogadas) | Alvorada c/ 1 inimigo % |
|---|---|---|---|---|---|---|---|
| Sentença em Contagem vs Prisão de Cristal | nov+nov | 0.095→0.141 | 0.106→0.152 | —→10.1 (36629) | —→— | —→— | — |
| Sentença em Contagem vs Prisão de Cristal | bot+bot | 0.000→0.000 | 0.000→0.000 | —→12.0 (33162) | —→— | —→— | — |

## 6 Caso-limite

Os casos-limite de Voltéria (B9.11) são medidos à parte, num braço próprio fora dos pares, e não nesta rodada.

## 7 Arquivos

- `sidegrade-volteria-paridade-ajuste-sentenca_em_contagem-bronze-baseDamage-8+sentenca_em_contagem-silver-baseDamage-10.csv`: uma linha por célula (par × dupla × perfil) com todas as métricas e ICs (formato de 01/11).
- `sidegrade-volteria-fights-ajuste-sentenca_em_contagem-bronze-baseDamage-8+sentenca_em_contagem-silver-baseDamage-10.csv`: uma linha por luta medida (par, braço, dupla, perfil, seed).
- `sidegrade-volteria-jogadas-ajuste-sentenca_em_contagem-bronze-baseDamage-8+sentenca_em_contagem-silver-baseDamage-10.csv`: jogadas por luta de cada carta, por par, dupla, perfil e braço.
- `sidegrade-volteria-metricas-ajuste-sentenca_em_contagem-bronze-baseDamage-8+sentenca_em_contagem-silver-baseDamage-10.csv`: as métricas novas da Etapa 9 (B9.7, B9.8, B9.10), uma linha por célula.

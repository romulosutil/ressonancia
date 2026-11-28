# Paridade de sidegrade — cartas de Voltéria (5.0-J.2) — AJUSTE À PARTE alvorada_dupla-gold-appliesShatter-0

Gerado em 2026-11-05 por `SidegradeParityHarness` (`SIDEGRADE_PARITY=1`, `SIDEGRADE_ERA=futuro_volteria`, `SIDEGRADE_ADJUST=alvorada_dupla:GOLD:appliesShatter=0`). Ruleset `5.0-J.2` (conteúdo `0.6.0`). **Simulação com substitutos heurísticos de jogadores, não teste com pessoas.** Todos os números abaixo saem das lutas simuladas; nenhum texto foi escrito à mão sobre o resultado.

**Bot das duplas com bot nesta rodada: botu (bridge-8-utilidade).** PB-6 em A: o Presente é medido com o `bridge-7-elo-janela` e Voltéria com o `bridge-8-utilidade`; as eras foram medidas com bots diferentes.

**Ajuste à parte (não gravado no catálogo):** Alvorada Dupla: GOLD `appliesShatter` 1 → 0. Aplicado só ao config de cada luta (`fightConfig`), nos dois braços; o braço BASE não tem a carta.

## 1 Método

- Jornadas completas de `volteria` (Voltéria) pelo motor de produção (`JourneyPlaytestHarness.runJourney`: `AdventureEngine`/`JourneyDirector`, luta por `CoopPlaytestHarness.fight`), **sem Provas**, com a Crônica vazia; rotas e bênçãos sorteadas pela seed. Cada luta sai do `JourneyDirector` no ato e nível dela (modifiers da era, Vida por nível, Carga de abertura do chefe pelas escolhas da rota, Vida que passa de uma luta para a outra).
- Perfis de encontro = lutas da jornada, na **1ª tentativa**, quando a rota passa por elas: `guarda_alta` = Guarda alta: Segurança Cromado + Drone de Varredura (ato 1, sinal); `matilha` = Matilha de 3 Drones de Varredura (ato 2, bonde); `elite` = Elite: Executor Cromo + Drone de Varredura (ato 4); `chefe` = Chefe com Carga: Aurora Perpétua (ato 5); `mercado` = 2 Drones de Varredura (ato 1, mercado; 5º perfil, só relatório).
- Pares derivados do catálogo (toda carta com `alternativeTo` da era): braço BASE = decks-base + Ponte Flamejante; braço ALT = só C no lugar de A no deck do dono (Ponte: a mesma Ponte nos dois decks). Mesma coleção em todos os braços (base + as cartas C das duas eras, porque a jornada de Voltéria empresta cartas do Presente), mesmo rótulo de cenário, logo as mesmas seeds de jornada, de luta e dos bots nos dois braços. Rótulo das seeds: `etapa9/volteria/<dupla>`, sem o código do perfil (as configurações do bot saem pareadas entre si).
- Perfil NOVATO e cartas novas (só código de teste, `PlayerProfiles`): a Inspiração que mira inimigo entra no último recurso do novato no mesmo lugar do Elo Bronze, no alvo da esquerda; o NOVATO mira sempre o inimigo da esquerda.
- Duplas: `nov+nov` (Rhen nov, Ilsa nov, dupla no mesmo aparelho) com 3000 jornadas por braço; `bot+bot` (Rhen botu, Ilsa botu, dupla no mesmo aparelho) com 3000 jornadas por braço. Seeds a partir de 1. Total: 12000 jornadas, 41868 lutas medidas, 29 s com 12 threads. Empréstimos vistos nos braços: 0 (esperado 0). Braços BASE de pares diferentes que não saíram idênticos: 0 (esperado 0). Violações de invariante da jornada: 0.
- Estatística: diferenças pareadas por seed (ALT − BASE). Turnos = mediana interpolada (dados inteiros agrupados: `(m − 0,5) + (n/2 − #abaixo)/#em m`) e média. IC95 por bootstrap pareado (2000 reamostras das seeds, `Random(20261101)`). Derrota por braço com IC95 de Wilson. Célula com derrota BASE < 2% = "sem poder de medida" para derrota (continua no critério).

### Leitura dos critérios B (§7.1), calculados no código (D1-A)

1. **Sem dominância.** Numa célula (perfil × dupla), C é "melhor que A além da tolerância" quando melhora a mediana de turnos em mais de 0.5 turno **ou** a derrota em mais de 3 pp, sem piorar nenhuma das duas além da tolerância. FALHA se, em alguma dupla do veredito, isso vale nos 4 perfis.
2. **Tolerância.** Limite bilateral em **todas** as células dos 4 perfis × duplas do veredito (`nov+nov` e `bot+bot`): |Δ mediana interpolada de turnos| ≤ 0.5 e |Δ derrota na 1ª tentativa| ≤ 3 pp. Decide a estimativa pontual; "IC cruza" marca as decisões frágeis.
3. **Chefe.** |Δ derrota nov+nov na 1ª tentativa de Aurora| ≤ 5 pp.

## 2 Linha de base (braço BASE, decks-base)

Do par `alvorada_dupla_vs_ponte_flamejante` (os braços BASE são os mesmos em todos os pares; ver a conferência na §1).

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
| Alvorada Dupla (nova) | Ponte Flamejante | não | **PASSA** — nov+nov: melhor além da tolerância em 1/4 (chefe); bot+bot: melhor além da tolerância em 0/4 | **FALHA** — pior Δ mediana -0.23 t [-0.28; -0.19] (matilha, nov+nov); pior Δ derrota -4.1 pp [-6.0; -2.4] (chefe, nov+nov); fora: derrota chefe/nov+nov | **PASSA** — Δ derrota Aurora nov+nov -4.1 pp [-6.0; -2.4] (base 25.7%, N=3000) |

## 4 Tabela completa (1 pares × 5 perfis × 2 duplas)

Δ = ALT − BASE, pareado por seed, com IC95 bootstrap. "jog./luta" = jogadas (ActionExecuted PLAY) por luta: A no braço BASE e C no braço ALT. 1º U = turno médio do primeiro Supremo usado (entre as lutas com Supremo; % de lutas com Supremo ao lado). Ress. = % de lutas com Ressonância. "só rel." = célula fora do critério (dupla `nov+bot` ou 5º perfil). "s/ poder" = derrota BASE < 2%.

| par | dupla | perfil | N | mediana B→A | Δ mediana [IC] | Δ média [IC] | derrota B→A | Δ derrota pp [IC] | Vida perd. % B→A | Δ Vida pp [IC] | 1º U B→A (%U) | Ress. % B→A | jog./luta A(B) · C(A) | além da tol.? |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Alvorada Dupla vs Ponte Flamejante | nov+nov | guarda_alta | 1501 | 3.66→3.54 | -0.12 [-0.17; -0.08] | -0.08 [-0.11; -0.06] | 0.0→0.0 | 0.0 [0.0; 0.0] | 10.8→8.7 | -2.1 [-2.2; -1.9] | 4.00→4.00 (0→0%) | 0→0 | 7.18 · 5.42 | dentro, s/ poder |
| Alvorada Dupla vs Ponte Flamejante | nov+nov | matilha | 1493 | 4.66→4.42 | -0.23 [-0.28; -0.19] | -0.14 [-0.17; -0.12] | 0.0→0.0 | 0.0 [0.0; 0.0] | 25.2→23.8 | -1.4 [-1.8; -1.1] | 4.95→4.94 (10→8%) | 0→0 | 9.88 · 7.42 | dentro, s/ poder |
| Alvorada Dupla vs Ponte Flamejante | nov+nov | elite | 3000 | 5.13→5.07 | -0.06 [-0.08; -0.04] | -0.08 [-0.10; -0.06] | 0.4→0.3 | -0.1 [-0.3; 0.2] | 43.6→42.2 | -1.4 [-1.9; -0.9] | 5.26→5.16 (14→11%) | 0→0 | 11.19 · 8.57 | dentro, s/ poder |
| Alvorada Dupla vs Ponte Flamejante | nov+nov | chefe | 3000 | 7.71→7.65 | -0.05 [-0.11; -0.01] | -0.03 [-0.07; 0.02] | 25.7→21.6 | -4.1 [-6.0; -2.4] | 35.6→35.0 | -0.6 [-1.1; -0.2] | 5.82→5.84 (85→87%) | 5→7 | 16.78 · 13.00 | C melhor |
| Alvorada Dupla vs Ponte Flamejante | nov+nov | mercado | 1499 | 3.47→3.26 | -0.21 [-0.25; -0.17] | -0.15 [-0.17; -0.12] | 0.0→0.0 | 0.0 [0.0; 0.0] | 14.4→13.7 | -0.7 [-0.9; -0.5] | 4.00→4.00 (0→0%) | 0→0 | 7.02 · 5.25 | dentro, só rel., s/ poder |
| Alvorada Dupla vs Ponte Flamejante | bot+bot | guarda_alta | 1536 | 3.05→3.08 | 0.03 [0.02; 0.05] | 0.05 [0.03; 0.07] | 0.0→0.0 | 0.0 [0.0; 0.0] | 2.7→2.8 | 0.1 [-0.1; 0.2] | 4.00→4.00 (1→1%) | 0→0 | 3.99 · 3.73 | dentro, s/ poder |
| Alvorada Dupla vs Ponte Flamejante | bot+bot | matilha | 1441 | 3.73→3.82 | 0.09 [0.06; 0.11] | 0.09 [0.07; 0.12] | 0.0→0.0 | 0.0 [0.0; 0.0] | 9.8→10.0 | 0.2 [0.0; 0.4] | 4.55→4.69 (7→10%) | 0→0 | 4.37 · 4.02 | dentro, s/ poder |
| Alvorada Dupla vs Ponte Flamejante | bot+bot | elite | 3000 | 4.59→4.71 | 0.11 [0.09; 0.14] | 0.09 [0.07; 0.10] | 0.0→0.0 | 0.0 [0.0; 0.0] | 15.6→16.6 | 1.1 [0.8; 1.3] | 4.83→4.87 (58→64%) | 6→10 | 5.93 · 5.60 | dentro, s/ poder |
| Alvorada Dupla vs Ponte Flamejante | bot+bot | chefe | 3000 | 5.98→6.20 | 0.22 [0.20; 0.24] | 0.28 [0.25; 0.30] | 0.0→0.0 | 0.0 [0.0; 0.0] | 13.0→12.8 | -0.1 [-0.4; 0.1] | 5.16→5.14 (100→100%) | 81→85 | 8.26 · 8.39 | dentro, s/ poder |
| Alvorada Dupla vs Ponte Flamejante | bot+bot | mercado | 1464 | 2.97→3.01 | 0.05 [0.03; 0.06] | 0.07 [0.05; 0.09] | 0.0→0.0 | 0.0 [0.0; 0.0] | 6.2→6.4 | 0.2 [0.1; 0.3] | 4.00→4.00 (0→1%) | 0→0 | 3.48 · 3.34 | dentro, só rel., s/ poder |

### Jogadas por luta de cada carta do deck (cartas novas; BASE → ALT)

- Alvorada Dupla, nov+nov, guarda_alta: Alvorada Dupla 0.00→5.42; Elo de Inspiração 0.12→0.13; Impacto do Alvorecer 4.07→4.07; Investida Rubra 1.96→2.98; Ponte Flamejante 7.18→0.00; Postura do Leão 0.12→0.12; Prisão de Cristal 3.46→3.83; Véu Espelhado 1.43→1.39
- Alvorada Dupla, nov+nov, matilha: Alvorada Dupla 0.00→7.42; Elo de Inspiração 0.15→0.15; Impacto do Alvorecer 5.17→5.14; Investida Rubra 2.65→3.93; Ponte Flamejante 9.88→0.00; Postura do Leão 0.15→0.15; Prisão de Cristal 4.70→5.22; Véu Espelhado 1.67→1.66
- Alvorada Dupla, nov+nov, elite: Alvorada Dupla 0.00→8.57; Elo de Inspiração 0.17→0.17; Impacto do Alvorecer 5.98→6.05; Investida Rubra 3.05→4.49; Ponte Flamejante 11.19→0.00; Postura do Leão 0.18→0.17; Prisão de Cristal 5.43→6.17; Véu Espelhado 1.81→1.83
- Alvorada Dupla, nov+nov, chefe: Alvorada Dupla 0.00→13.00; Elo de Inspiração 0.23→0.22; Impacto do Alvorecer 8.93→9.15; Investida Rubra 4.62→6.66; Ponte Flamejante 16.78→0.00; Postura do Leão 0.26→0.25; Prisão de Cristal 7.89→9.20; Véu Espelhado 2.11→2.21
- Alvorada Dupla, nov+nov, mercado: Alvorada Dupla 0.00→5.25; Elo de Inspiração 0.11→0.10; Impacto do Alvorecer 3.93→3.91; Investida Rubra 1.86→2.86; Ponte Flamejante 7.02→0.00; Postura do Leão 0.11→0.11; Prisão de Cristal 3.41→3.77; Véu Espelhado 1.37→1.37
- Alvorada Dupla, bot+bot, guarda_alta: Alvorada Dupla 0.00→3.73; Elo de Inspiração 2.17→2.23; Impacto do Alvorecer 2.54→2.66; Investida Rubra 2.29→2.39; Ponte Flamejante 3.99→0.00; Postura do Leão 1.04→1.14; Prisão de Cristal 2.58→2.70; Véu Espelhado 0.59→0.59
- Alvorada Dupla, bot+bot, matilha: Alvorada Dupla 0.00→4.02; Elo de Inspiração 2.33→2.38; Impacto do Alvorecer 3.06→3.20; Investida Rubra 2.80→2.88; Ponte Flamejante 4.37→0.00; Postura do Leão 1.36→1.43; Prisão de Cristal 2.88→3.15; Véu Espelhado 1.09→1.14
- Alvorada Dupla, bot+bot, elite: Alvorada Dupla 0.00→5.60; Elo de Inspiração 2.86→2.89; Impacto do Alvorecer 3.60→3.69; Investida Rubra 3.22→3.29; Ponte Flamejante 5.93→0.00; Postura do Leão 1.71→1.87; Prisão de Cristal 3.60→3.76; Véu Espelhado 1.11→1.13
- Alvorada Dupla, bot+bot, chefe: Alvorada Dupla 0.00→8.39; Elo de Inspiração 3.56→3.61; Impacto do Alvorecer 4.91→5.18; Investida Rubra 4.41→4.68; Ponte Flamejante 8.26→0.00; Postura do Leão 1.98→2.29; Prisão de Cristal 4.47→4.83; Véu Espelhado 1.65→1.88
- Alvorada Dupla, bot+bot, mercado: Alvorada Dupla 0.00→3.34; Elo de Inspiração 2.01→2.05; Impacto do Alvorecer 2.37→2.51; Investida Rubra 2.12→2.21; Ponte Flamejante 3.48→0.00; Postura do Leão 1.13→1.16; Prisão de Cristal 2.45→2.62; Véu Espelhado 0.61→0.64

## 5 Métricas novas (só relatório; B9.8)

Somadas nos 4 perfis do critério, BASE → ALT. Quedas = heróis Caídos por luta. Sentença: % das marcas que não detonaram no turno (alvo morto antes). Canhão: % das jogadas em Ouro. Alvorada: % das jogadas com Sincronia (o 1º golpe dela num inimigo que o parceiro já acertou no turno, definição da etapa-8-medicao §1, para qualquer herói) e % com um único inimigo vivo no início do turno. Por célula, em `sidegrade-volteria-metricas-ajuste-alvorada_dupla-gold-appliesShatter-0.csv`.

| par | dupla | quedas Rhen/luta B→A | quedas Ilsa/luta B→A | Sentença perdida % (marcas) | Canhão em Ouro % (jogadas) | Alvorada c/ Sincronia % (jogadas) | Alvorada c/ 1 inimigo % |
|---|---|---|---|---|---|---|---|
| Alvorada Dupla vs Ponte Flamejante | nov+nov | 0.095→0.077 | 0.106→0.088 | —→— | —→— | —→82.4 (83926) | 56.5 (83926) |
| Alvorada Dupla vs Ponte Flamejante | bot+bot | 0.000→0.000 | 0.000→0.000 | —→— | —→— | —→65.7 (53473) | 67.2 (53473) |

## 6 Caso-limite

Os casos-limite de Voltéria (B9.11) são medidos à parte, num braço próprio fora dos pares, e não nesta rodada.

## 7 Arquivos

- `sidegrade-volteria-paridade-ajuste-alvorada_dupla-gold-appliesShatter-0.csv`: uma linha por célula (par × dupla × perfil) com todas as métricas e ICs (formato de 01/11).
- `sidegrade-volteria-fights-ajuste-alvorada_dupla-gold-appliesShatter-0.csv`: uma linha por luta medida (par, braço, dupla, perfil, seed).
- `sidegrade-volteria-jogadas-ajuste-alvorada_dupla-gold-appliesShatter-0.csv`: jogadas por luta de cada carta, por par, dupla, perfil e braço.
- `sidegrade-volteria-metricas-ajuste-alvorada_dupla-gold-appliesShatter-0.csv`: as métricas novas da Etapa 9 (B9.7, B9.8, B9.10), uma linha por célula.

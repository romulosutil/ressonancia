# Paridade de sidegrade — cartas de Voltéria (5.0-J.2) — AJUSTE À PARTE nucleo_giratorio-bronze-baseDamage-10

Gerado em 2026-11-05 por `SidegradeParityHarness` (`SIDEGRADE_PARITY=1`, `SIDEGRADE_ERA=futuro_volteria`, `SIDEGRADE_ADJUST=nucleo_giratorio:BRONZE:baseDamage=10`). Ruleset `5.0-J.2` (conteúdo `0.6.0`). **Simulação com substitutos heurísticos de jogadores, não teste com pessoas.** Todos os números abaixo saem das lutas simuladas; nenhum texto foi escrito à mão sobre o resultado.

**Bot das duplas com bot nesta rodada: botu (bridge-8-utilidade).** PB-6 em A: o Presente é medido com o `bridge-7-elo-janela` e Voltéria com o `bridge-8-utilidade`; as eras foram medidas com bots diferentes.

**Ajuste à parte (não gravado no catálogo):** Núcleo Giratório: BRONZE `baseDamage` 8 → 10. Aplicado só ao config de cada luta (`fightConfig`), nos dois braços; o braço BASE não tem a carta.

## 1 Método

- Jornadas completas de `volteria` (Voltéria) pelo motor de produção (`JourneyPlaytestHarness.runJourney`: `AdventureEngine`/`JourneyDirector`, luta por `CoopPlaytestHarness.fight`), **sem Provas**, com a Crônica vazia; rotas e bênçãos sorteadas pela seed. Cada luta sai do `JourneyDirector` no ato e nível dela (modifiers da era, Vida por nível, Carga de abertura do chefe pelas escolhas da rota, Vida que passa de uma luta para a outra).
- Perfis de encontro = lutas da jornada, na **1ª tentativa**, quando a rota passa por elas: `guarda_alta` = Guarda alta: Segurança Cromado + Drone de Varredura (ato 1, sinal); `matilha` = Matilha de 3 Drones de Varredura (ato 2, bonde); `elite` = Elite: Executor Cromo + Drone de Varredura (ato 4); `chefe` = Chefe com Carga: Aurora Perpétua (ato 5); `mercado` = 2 Drones de Varredura (ato 1, mercado; 5º perfil, só relatório).
- Pares derivados do catálogo (toda carta com `alternativeTo` da era): braço BASE = decks-base + Ponte Flamejante; braço ALT = só C no lugar de A no deck do dono (Ponte: a mesma Ponte nos dois decks). Mesma coleção em todos os braços (base + as cartas C das duas eras, porque a jornada de Voltéria empresta cartas do Presente), mesmo rótulo de cenário, logo as mesmas seeds de jornada, de luta e dos bots nos dois braços. Rótulo das seeds: `etapa9/volteria/<dupla>`, sem o código do perfil (as configurações do bot saem pareadas entre si).
- Perfil NOVATO e cartas novas (só código de teste, `PlayerProfiles`): a Inspiração que mira inimigo entra no último recurso do novato no mesmo lugar do Elo Bronze, no alvo da esquerda; o NOVATO mira sempre o inimigo da esquerda.
- Duplas: `nov+nov` (Rhen nov, Ilsa nov, dupla no mesmo aparelho) com 3000 jornadas por braço; `bot+bot` (Rhen botu, Ilsa botu, dupla no mesmo aparelho) com 3000 jornadas por braço. Seeds a partir de 1. Total: 12000 jornadas, 41868 lutas medidas, 44 s com 12 threads. Empréstimos vistos nos braços: 0 (esperado 0). Braços BASE de pares diferentes que não saíram idênticos: 0 (esperado 0). Violações de invariante da jornada: 0.
- Estatística: diferenças pareadas por seed (ALT − BASE). Turnos = mediana interpolada (dados inteiros agrupados: `(m − 0,5) + (n/2 − #abaixo)/#em m`) e média. IC95 por bootstrap pareado (2000 reamostras das seeds, `Random(20261101)`). Derrota por braço com IC95 de Wilson. Célula com derrota BASE < 2% = "sem poder de medida" para derrota (continua no critério).

### Leitura dos critérios B (§7.1), calculados no código (D1-A)

1. **Sem dominância.** Numa célula (perfil × dupla), C é "melhor que A além da tolerância" quando melhora a mediana de turnos em mais de 0.5 turno **ou** a derrota em mais de 3 pp, sem piorar nenhuma das duas além da tolerância. FALHA se, em alguma dupla do veredito, isso vale nos 4 perfis.
2. **Tolerância.** Limite bilateral em **todas** as células dos 4 perfis × duplas do veredito (`nov+nov` e `bot+bot`): |Δ mediana interpolada de turnos| ≤ 0.5 e |Δ derrota na 1ª tentativa| ≤ 3 pp. Decide a estimativa pontual; "IC cruza" marca as decisões frágeis.
3. **Chefe.** |Δ derrota nov+nov na 1ª tentativa de Aurora| ≤ 5 pp.

## 2 Linha de base (braço BASE, decks-base)

Do par `nucleo_giratorio_vs_impacto_alvorecer` (os braços BASE são os mesmos em todos os pares; ver a conferência na §1).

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
| Núcleo Giratório (nova) | Impacto do Alvorecer | não | **PASSA** — nov+nov: melhor além da tolerância em 0/4; bot+bot: melhor além da tolerância em 0/4 | **FALHA** — pior Δ mediana 0.34 t [0.31; 0.37] (matilha, bot+bot); pior Δ derrota 4.9 pp [3.4; 6.3] (chefe, nov+nov); fora: derrota chefe/nov+nov | **PASSA** — Δ derrota Aurora nov+nov 4.9 pp [3.4; 6.3] (base 25.7%, N=3000) |

## 4 Tabela completa (1 pares × 5 perfis × 2 duplas)

Δ = ALT − BASE, pareado por seed, com IC95 bootstrap. "jog./luta" = jogadas (ActionExecuted PLAY) por luta: A no braço BASE e C no braço ALT. 1º U = turno médio do primeiro Supremo usado (entre as lutas com Supremo; % de lutas com Supremo ao lado). Ress. = % de lutas com Ressonância. "só rel." = célula fora do critério (dupla `nov+bot` ou 5º perfil). "s/ poder" = derrota BASE < 2%.

| par | dupla | perfil | N | mediana B→A | Δ mediana [IC] | Δ média [IC] | derrota B→A | Δ derrota pp [IC] | Vida perd. % B→A | Δ Vida pp [IC] | 1º U B→A (%U) | Ress. % B→A | jog./luta A(B) · C(A) | além da tol.? |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Núcleo Giratório vs Impacto do Alvorecer | nov+nov | guarda_alta | 1501 | 3.66→3.83 | 0.16 [0.14; 0.19] | 0.15 [0.13; 0.17] | 0.0→0.0 | 0.0 [0.0; 0.0] | 10.8→10.8 | 0.1 [-0.1; 0.2] | 4.00→4.00 (0→0%) | 0→0 | 4.07 · 4.02 | dentro, s/ poder |
| Núcleo Giratório vs Impacto do Alvorecer | nov+nov | matilha | 1493 | 4.66→4.93 | 0.28 [0.24; 0.31] | 0.31 [0.28; 0.34] | 0.0→0.0 | 0.0 [0.0; 0.0] | 25.2→26.9 | 1.7 [1.5; 1.9] | 4.95→5.01 (10→14%) | 0→0 | 5.17 · 5.31 | dentro, s/ poder |
| Núcleo Giratório vs Impacto do Alvorecer | nov+nov | elite | 3000 | 5.13→5.34 | 0.21 [0.18; 0.23] | 0.22 [0.20; 0.23] | 0.4→0.6 | 0.2 [-0.0; 0.4] | 43.6→45.7 | 2.1 [1.8; 2.4] | 5.26→5.42 (14→19%) | 0→0 | 5.98 · 5.95 | dentro, s/ poder |
| Núcleo Giratório vs Impacto do Alvorecer | nov+nov | chefe | 3000 | 7.71→7.66 | -0.05 [-0.09; -0.01] | -0.07 [-0.11; -0.04] | 25.7→30.6 | 4.9 [3.4; 6.3] | 35.6→35.2 | -0.5 [-0.8; -0.1] | 5.82→5.79 (85→82%) | 5→5 | 8.93 · 8.45 | fora (d) |
| Núcleo Giratório vs Impacto do Alvorecer | nov+nov | mercado | 1499 | 3.47→3.79 | 0.32 [0.28; 0.35] | 0.22 [0.20; 0.24] | 0.0→0.0 | 0.0 [0.0; 0.0] | 14.4→14.6 | 0.2 [0.1; 0.3] | 4.00→4.00 (0→0%) | 0→0 | 3.93 · 3.97 | dentro, só rel., s/ poder |
| Núcleo Giratório vs Impacto do Alvorecer | bot+bot | guarda_alta | 1536 | 3.05→3.13 | 0.08 [0.07; 0.10] | 0.12 [0.10; 0.14] | 0.0→0.0 | 0.0 [0.0; 0.0] | 2.7→3.6 | 0.9 [0.8; 1.1] | 4.00→4.00 (1→1%) | 0→0 | 2.54 · 2.66 | dentro, s/ poder |
| Núcleo Giratório vs Impacto do Alvorecer | bot+bot | matilha | 1441 | 3.73→4.08 | 0.34 [0.31; 0.37] | 0.41 [0.38; 0.44] | 0.0→0.0 | 0.0 [0.0; 0.0] | 9.8→10.4 | 0.6 [0.4; 0.8] | 4.55→4.84 (7→19%) | 0→0 | 3.06 · 3.05 | dentro, s/ poder |
| Núcleo Giratório vs Impacto do Alvorecer | bot+bot | elite | 3000 | 4.59→4.69 | 0.10 [0.07; 0.12] | 0.07 [0.05; 0.09] | 0.0→0.0 | 0.0 [0.0; 0.0] | 15.6→17.6 | 2.1 [1.8; 2.4] | 4.83→4.88 (58→61%) | 6→6 | 3.60 · 3.53 | dentro, s/ poder |
| Núcleo Giratório vs Impacto do Alvorecer | bot+bot | chefe | 3000 | 5.98→5.92 | -0.05 [-0.08; -0.03] | -0.06 [-0.09; -0.04] | 0.0→0.0 | 0.0 [0.0; 0.0] | 13.0→12.8 | -0.2 [-0.4; 0.1] | 5.16→5.15 (100→100%) | 81→81 | 4.91 · 4.51 | dentro, s/ poder |
| Núcleo Giratório vs Impacto do Alvorecer | bot+bot | mercado | 1464 | 2.97→3.12 | 0.15 [0.13; 0.17] | 0.22 [0.20; 0.25] | 0.0→0.0 | 0.0 [0.0; 0.0] | 6.2→7.0 | 0.8 [0.6; 1.0] | 4.00→4.00 (0→2%) | 0→0 | 2.37 · 2.48 | dentro, só rel., s/ poder |

### Jogadas por luta de cada carta do deck (cartas novas; BASE → ALT)

- Núcleo Giratório, nov+nov, guarda_alta: Elo de Inspiração 0.12→0.13; Impacto do Alvorecer 4.07→0.00; Investida Rubra 1.96→2.20; Núcleo Giratório 0.00→4.02; Ponte Flamejante 7.18→7.62; Postura do Leão 0.12→0.13; Prisão de Cristal 3.46→3.58; Véu Espelhado 1.43→1.47
- Núcleo Giratório, nov+nov, matilha: Elo de Inspiração 0.15→0.16; Impacto do Alvorecer 5.17→0.00; Investida Rubra 2.65→2.98; Núcleo Giratório 0.00→5.31; Ponte Flamejante 9.88→10.74; Postura do Leão 0.15→0.17; Prisão de Cristal 4.70→5.11; Véu Espelhado 1.67→1.73
- Núcleo Giratório, nov+nov, elite: Elo de Inspiração 0.17→0.18; Impacto do Alvorecer 5.98→0.00; Investida Rubra 3.05→3.36; Núcleo Giratório 0.00→5.95; Ponte Flamejante 11.19→11.80; Postura do Leão 0.18→0.18; Prisão de Cristal 5.43→5.63; Véu Espelhado 1.81→1.84
- Núcleo Giratório, nov+nov, chefe: Elo de Inspiração 0.23→0.22; Impacto do Alvorecer 8.93→0.00; Investida Rubra 4.62→4.79; Núcleo Giratório 0.00→8.45; Ponte Flamejante 16.78→16.76; Postura do Leão 0.26→0.26; Prisão de Cristal 7.89→7.79; Véu Espelhado 2.11→2.12
- Núcleo Giratório, nov+nov, mercado: Elo de Inspiração 0.11→0.12; Impacto do Alvorecer 3.93→0.00; Investida Rubra 1.86→2.14; Núcleo Giratório 0.00→3.97; Ponte Flamejante 7.02→7.56; Postura do Leão 0.11→0.11; Prisão de Cristal 3.41→3.56; Véu Espelhado 1.37→1.42
- Núcleo Giratório, bot+bot, guarda_alta: Elo de Inspiração 2.17→2.24; Impacto do Alvorecer 2.54→0.00; Investida Rubra 2.29→2.39; Núcleo Giratório 0.00→2.66; Ponte Flamejante 3.99→4.07; Postura do Leão 1.04→1.21; Prisão de Cristal 2.58→2.70; Véu Espelhado 0.59→0.59
- Núcleo Giratório, bot+bot, matilha: Elo de Inspiração 2.33→2.51; Impacto do Alvorecer 3.06→0.00; Investida Rubra 2.80→3.28; Núcleo Giratório 0.00→3.05; Ponte Flamejante 4.37→4.99; Postura do Leão 1.36→1.61; Prisão de Cristal 2.88→3.25; Véu Espelhado 1.09→1.18
- Núcleo Giratório, bot+bot, elite: Elo de Inspiração 2.86→2.88; Impacto do Alvorecer 3.60→0.00; Investida Rubra 3.22→3.31; Núcleo Giratório 0.00→3.53; Ponte Flamejante 5.93→6.02; Postura do Leão 1.71→1.85; Prisão de Cristal 3.60→3.64; Véu Espelhado 1.11→1.14
- Núcleo Giratório, bot+bot, chefe: Elo de Inspiração 3.56→3.50; Impacto do Alvorecer 4.91→0.00; Investida Rubra 4.41→4.53; Núcleo Giratório 0.00→4.51; Ponte Flamejante 8.26→8.21; Postura do Leão 1.98→2.02; Prisão de Cristal 4.47→4.42; Véu Espelhado 1.65→1.60
- Núcleo Giratório, bot+bot, mercado: Elo de Inspiração 2.01→2.11; Impacto do Alvorecer 2.37→0.00; Investida Rubra 2.12→2.33; Núcleo Giratório 0.00→2.48; Ponte Flamejante 3.48→3.87; Postura do Leão 1.13→1.21; Prisão de Cristal 2.45→2.66; Véu Espelhado 0.61→0.63

## 5 Métricas novas (só relatório; B9.8)

Somadas nos 4 perfis do critério, BASE → ALT. Quedas = heróis Caídos por luta. Sentença: % das marcas que não detonaram no turno (alvo morto antes). Canhão: % das jogadas em Ouro. Alvorada: % das jogadas com Sincronia (o 1º golpe dela num inimigo que o parceiro já acertou no turno, definição da etapa-8-medicao §1, para qualquer herói) e % com um único inimigo vivo no início do turno. Por célula, em `sidegrade-volteria-metricas-ajuste-nucleo_giratorio-bronze-baseDamage-10.csv`.

| par | dupla | quedas Rhen/luta B→A | quedas Ilsa/luta B→A | Sentença perdida % (marcas) | Canhão em Ouro % (jogadas) | Alvorada c/ Sincronia % (jogadas) | Alvorada c/ 1 inimigo % |
|---|---|---|---|---|---|---|---|
| Núcleo Giratório vs Impacto do Alvorecer | nov+nov | 0.095→0.113 | 0.106→0.120 | —→— | —→— | —→— | — |
| Núcleo Giratório vs Impacto do Alvorecer | bot+bot | 0.000→0.000 | 0.000→0.000 | —→— | —→— | —→— | — |

## 6 Caso-limite

Os casos-limite de Voltéria (B9.11) são medidos à parte, num braço próprio fora dos pares, e não nesta rodada.

## 7 Arquivos

- `sidegrade-volteria-paridade-ajuste-nucleo_giratorio-bronze-baseDamage-10.csv`: uma linha por célula (par × dupla × perfil) com todas as métricas e ICs (formato de 01/11).
- `sidegrade-volteria-fights-ajuste-nucleo_giratorio-bronze-baseDamage-10.csv`: uma linha por luta medida (par, braço, dupla, perfil, seed).
- `sidegrade-volteria-jogadas-ajuste-nucleo_giratorio-bronze-baseDamage-10.csv`: jogadas por luta de cada carta, por par, dupla, perfil e braço.
- `sidegrade-volteria-metricas-ajuste-nucleo_giratorio-bronze-baseDamage-10.csv`: as métricas novas da Etapa 9 (B9.7, B9.8, B9.10), uma linha por célula.

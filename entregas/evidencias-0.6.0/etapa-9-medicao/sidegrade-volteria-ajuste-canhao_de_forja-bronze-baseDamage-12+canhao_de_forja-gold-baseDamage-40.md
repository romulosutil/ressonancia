# Paridade de sidegrade — cartas de Voltéria (5.0-J.2) — AJUSTE À PARTE canhao_de_forja-bronze-baseDamage-12+canhao_de_forja-gold-baseDamage-40

Gerado em 2026-11-05 por `SidegradeParityHarness` (`SIDEGRADE_PARITY=1`, `SIDEGRADE_ERA=futuro_volteria`, `SIDEGRADE_ADJUST=canhao_de_forja:BRONZE:baseDamage=12+canhao_de_forja:GOLD:baseDamage=40`). Ruleset `5.0-J.2` (conteúdo `0.6.0`). **Simulação com substitutos heurísticos de jogadores, não teste com pessoas.** Todos os números abaixo saem das lutas simuladas; nenhum texto foi escrito à mão sobre o resultado.

**Bot das duplas com bot nesta rodada: botu (bridge-8-utilidade).** PB-6 em A: o Presente é medido com o `bridge-7-elo-janela` e Voltéria com o `bridge-8-utilidade`; as eras foram medidas com bots diferentes.

**Ajuste à parte (não gravado no catálogo):** Canhão de Forja: BRONZE `baseDamage` 6 → 12; GOLD `baseDamage` 32 → 40. Aplicado só ao config de cada luta (`fightConfig`), nos dois braços; o braço BASE não tem a carta.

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

Do par `canhao_de_forja_vs_impacto_alvorecer` (os braços BASE são os mesmos em todos os pares; ver a conferência na §1).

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
| Canhão de Forja (nova) | Impacto do Alvorecer | não | **PASSA** — nov+nov: melhor além da tolerância em 0/4; bot+bot: melhor além da tolerância em 0/4 | **FALHA** — pior Δ mediana 0.19 t [0.16; 0.22] (matilha, bot+bot); pior Δ derrota 4.2 pp [3.1; 5.4] (chefe, nov+nov); fora: derrota chefe/nov+nov | **PASSA** — Δ derrota Aurora nov+nov 4.2 pp [3.1; 5.4] (base 25.7%, N=3000) |

## 4 Tabela completa (1 pares × 5 perfis × 2 duplas)

Δ = ALT − BASE, pareado por seed, com IC95 bootstrap. "jog./luta" = jogadas (ActionExecuted PLAY) por luta: A no braço BASE e C no braço ALT. 1º U = turno médio do primeiro Supremo usado (entre as lutas com Supremo; % de lutas com Supremo ao lado). Ress. = % de lutas com Ressonância. "só rel." = célula fora do critério (dupla `nov+bot` ou 5º perfil). "s/ poder" = derrota BASE < 2%.

| par | dupla | perfil | N | mediana B→A | Δ mediana [IC] | Δ média [IC] | derrota B→A | Δ derrota pp [IC] | Vida perd. % B→A | Δ Vida pp [IC] | 1º U B→A (%U) | Ress. % B→A | jog./luta A(B) · C(A) | além da tol.? |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Canhão de Forja vs Impacto do Alvorecer | nov+nov | guarda_alta | 1501 | 3.66→3.76 | 0.10 [0.08; 0.13] | 0.08 [0.07; 0.10] | 0.0→0.0 | 0.0 [0.0; 0.0] | 10.8→11.0 | 0.2 [0.1; 0.3] | 4.00→4.25 (0→0%) | 0→0 | 4.07 · 4.11 | dentro, s/ poder |
| Canhão de Forja vs Impacto do Alvorecer | nov+nov | matilha | 1493 | 4.66→4.83 | 0.17 [0.15; 0.20] | 0.17 [0.15; 0.19] | 0.0→0.0 | 0.0 [0.0; 0.0] | 25.2→26.0 | 0.8 [0.6; 1.0] | 4.95→4.97 (10→12%) | 0→0 | 5.17 · 5.29 | dentro, s/ poder |
| Canhão de Forja vs Impacto do Alvorecer | nov+nov | elite | 3000 | 5.13→5.27 | 0.14 [0.12; 0.15] | 0.14 [0.12; 0.16] | 0.4→0.7 | 0.3 [0.1; 0.5] | 43.6→45.2 | 1.5 [1.3; 1.8] | 5.26→5.39 (14→17%) | 0→0 | 5.98 · 6.05 | dentro, s/ poder |
| Canhão de Forja vs Impacto do Alvorecer | nov+nov | chefe | 3000 | 7.71→7.64 | -0.07 [-0.11; -0.03] | -0.06 [-0.08; -0.03] | 25.7→29.9 | 4.2 [3.1; 5.4] | 35.6→35.6 | -0.0 [-0.3; 0.3] | 5.82→5.80 (85→83%) | 5→5 | 8.93 · 8.74 | fora (d) |
| Canhão de Forja vs Impacto do Alvorecer | nov+nov | mercado | 1499 | 3.47→3.65 | 0.18 [0.15; 0.21] | 0.11 [0.09; 0.12] | 0.0→0.0 | 0.0 [0.0; 0.0] | 14.4→14.5 | 0.1 [0.0; 0.2] | 4.00→4.00 (0→0%) | 0→0 | 3.93 · 3.98 | dentro, só rel., s/ poder |
| Canhão de Forja vs Impacto do Alvorecer | bot+bot | guarda_alta | 1536 | 3.05→3.12 | 0.07 [0.06; 0.09] | 0.09 [0.07; 0.12] | 0.0→0.0 | 0.0 [0.0; 0.0] | 2.7→3.3 | 0.6 [0.5; 0.7] | 4.00→4.00 (1→1%) | 0→0 | 2.54 · 2.59 | dentro, s/ poder |
| Canhão de Forja vs Impacto do Alvorecer | bot+bot | matilha | 1441 | 3.73→3.92 | 0.19 [0.16; 0.22] | 0.22 [0.19; 0.24] | 0.0→0.0 | 0.0 [0.0; 0.0] | 9.8→10.4 | 0.6 [0.4; 0.7] | 4.55→4.79 (7→13%) | 0→0 | 3.06 · 3.05 | dentro, s/ poder |
| Canhão de Forja vs Impacto do Alvorecer | bot+bot | elite | 3000 | 4.59→4.59 | -0.01 [-0.04; 0.02] | -0.00 [-0.02; 0.02] | 0.0→0.0 | 0.0 [0.0; 0.0] | 15.6→16.0 | 0.4 [0.2; 0.7] | 4.83→4.84 (58→56%) | 6→7 | 3.60 · 3.54 | dentro, s/ poder |
| Canhão de Forja vs Impacto do Alvorecer | bot+bot | chefe | 3000 | 5.98→5.90 | -0.08 [-0.10; -0.05] | -0.08 [-0.10; -0.05] | 0.0→0.0 | 0.0 [0.0; 0.0] | 13.0→12.7 | -0.3 [-0.5; -0.1] | 5.16→5.15 (100→100%) | 81→81 | 4.91 · 4.72 | dentro, s/ poder |
| Canhão de Forja vs Impacto do Alvorecer | bot+bot | mercado | 1464 | 2.97→3.03 | 0.06 [0.05; 0.08] | 0.09 [0.07; 0.12] | 0.0→0.0 | 0.0 [0.0; 0.0] | 6.2→6.8 | 0.6 [0.4; 0.7] | 4.00→4.00 (0→1%) | 0→0 | 2.37 · 2.42 | dentro, só rel., s/ poder |

### Jogadas por luta de cada carta do deck (cartas novas; BASE → ALT)

- Canhão de Forja, nov+nov, guarda_alta: Canhão de Forja 0.00→4.11; Elo de Inspiração 0.12→0.12; Impacto do Alvorecer 4.07→0.00; Investida Rubra 1.96→2.02; Ponte Flamejante 7.18→7.45; Postura do Leão 0.12→0.12; Prisão de Cristal 3.46→3.52; Véu Espelhado 1.43→1.45
- Canhão de Forja, nov+nov, matilha: Canhão de Forja 0.00→5.29; Elo de Inspiração 0.15→0.16; Impacto do Alvorecer 5.17→0.00; Investida Rubra 2.65→2.78; Ponte Flamejante 9.88→10.34; Postura do Leão 0.15→0.16; Prisão de Cristal 4.70→4.89; Véu Espelhado 1.67→1.70
- Canhão de Forja, nov+nov, elite: Canhão de Forja 0.00→6.05; Elo de Inspiração 0.17→0.17; Impacto do Alvorecer 5.98→0.00; Investida Rubra 3.05→3.18; Ponte Flamejante 11.19→11.56; Postura do Leão 0.18→0.18; Prisão de Cristal 5.43→5.56; Véu Espelhado 1.81→1.83
- Canhão de Forja, nov+nov, chefe: Canhão de Forja 0.00→8.74; Elo de Inspiração 0.23→0.23; Impacto do Alvorecer 8.93→0.00; Investida Rubra 4.62→4.64; Ponte Flamejante 16.78→16.75; Postura do Leão 0.26→0.26; Prisão de Cristal 7.89→7.82; Véu Espelhado 2.11→2.12
- Canhão de Forja, nov+nov, mercado: Canhão de Forja 0.00→3.98; Elo de Inspiração 0.11→0.11; Impacto do Alvorecer 3.93→0.00; Investida Rubra 1.86→1.94; Ponte Flamejante 7.02→7.25; Postura do Leão 0.11→0.11; Prisão de Cristal 3.41→3.46; Véu Espelhado 1.37→1.40
- Canhão de Forja, bot+bot, guarda_alta: Canhão de Forja 0.00→2.59; Elo de Inspiração 2.17→2.21; Impacto do Alvorecer 2.54→0.00; Investida Rubra 2.29→2.36; Ponte Flamejante 3.99→4.05; Postura do Leão 1.04→1.17; Prisão de Cristal 2.58→2.64; Véu Espelhado 0.59→0.57
- Canhão de Forja, bot+bot, matilha: Canhão de Forja 0.00→3.05; Elo de Inspiração 2.33→2.43; Impacto do Alvorecer 3.06→0.00; Investida Rubra 2.80→3.02; Ponte Flamejante 4.37→4.71; Postura do Leão 1.36→1.50; Prisão de Cristal 2.88→3.07; Véu Espelhado 1.09→1.17
- Canhão de Forja, bot+bot, elite: Canhão de Forja 0.00→3.54; Elo de Inspiração 2.86→2.88; Impacto do Alvorecer 3.60→0.00; Investida Rubra 3.22→3.21; Ponte Flamejante 5.93→5.88; Postura do Leão 1.71→1.86; Prisão de Cristal 3.60→3.57; Véu Espelhado 1.11→1.10
- Canhão de Forja, bot+bot, chefe: Canhão de Forja 0.00→4.72; Elo de Inspiração 3.56→3.49; Impacto do Alvorecer 4.91→0.00; Investida Rubra 4.41→4.34; Ponte Flamejante 8.26→8.08; Postura do Leão 1.98→2.11; Prisão de Cristal 4.47→4.40; Véu Espelhado 1.65→1.63
- Canhão de Forja, bot+bot, mercado: Canhão de Forja 0.00→2.42; Elo de Inspiração 2.01→2.05; Impacto do Alvorecer 2.37→0.00; Investida Rubra 2.12→2.20; Ponte Flamejante 3.48→3.64; Postura do Leão 1.13→1.19; Prisão de Cristal 2.45→2.53; Véu Espelhado 0.61→0.61

## 5 Métricas novas (só relatório; B9.8)

Somadas nos 4 perfis do critério, BASE → ALT. Quedas = heróis Caídos por luta. Sentença: % das marcas que não detonaram no turno (alvo morto antes). Canhão: % das jogadas em Ouro. Alvorada: % das jogadas com Sincronia (o 1º golpe dela num inimigo que o parceiro já acertou no turno, definição da etapa-8-medicao §1, para qualquer herói) e % com um único inimigo vivo no início do turno. Por célula, em `sidegrade-volteria-metricas-ajuste-canhao_de_forja-bronze-baseDamage-12+canhao_de_forja-gold-baseDamage-40.csv`.

| par | dupla | quedas Rhen/luta B→A | quedas Ilsa/luta B→A | Sentença perdida % (marcas) | Canhão em Ouro % (jogadas) | Alvorada c/ Sincronia % (jogadas) | Alvorada c/ 1 inimigo % |
|---|---|---|---|---|---|---|---|
| Canhão de Forja vs Impacto do Alvorecer | nov+nov | 0.095→0.112 | 0.106→0.119 | —→— | —→6.3 (58438) | —→— | — |
| Canhão de Forja vs Impacto do Alvorecer | bot+bot | 0.000→0.000 | 0.000→0.000 | —→— | —→26.0 (33161) | —→— | — |

## 6 Caso-limite

Os casos-limite de Voltéria (B9.11) são medidos à parte, num braço próprio fora dos pares, e não nesta rodada.

## 7 Arquivos

- `sidegrade-volteria-paridade-ajuste-canhao_de_forja-bronze-baseDamage-12+canhao_de_forja-gold-baseDamage-40.csv`: uma linha por célula (par × dupla × perfil) com todas as métricas e ICs (formato de 01/11).
- `sidegrade-volteria-fights-ajuste-canhao_de_forja-bronze-baseDamage-12+canhao_de_forja-gold-baseDamage-40.csv`: uma linha por luta medida (par, braço, dupla, perfil, seed).
- `sidegrade-volteria-jogadas-ajuste-canhao_de_forja-bronze-baseDamage-12+canhao_de_forja-gold-baseDamage-40.csv`: jogadas por luta de cada carta, por par, dupla, perfil e braço.
- `sidegrade-volteria-metricas-ajuste-canhao_de_forja-bronze-baseDamage-12+canhao_de_forja-gold-baseDamage-40.csv`: as métricas novas da Etapa 9 (B9.7, B9.8, B9.10), uma linha por célula.

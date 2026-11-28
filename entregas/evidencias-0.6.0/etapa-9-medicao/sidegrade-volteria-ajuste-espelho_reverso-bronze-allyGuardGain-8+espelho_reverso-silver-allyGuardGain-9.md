# Paridade de sidegrade — cartas de Voltéria (5.0-J.2) — AJUSTE À PARTE espelho_reverso-bronze-allyGuardGain-8+espelho_reverso-silver-allyGuardGain-9

Gerado em 2026-11-05 por `SidegradeParityHarness` (`SIDEGRADE_PARITY=1`, `SIDEGRADE_ERA=futuro_volteria`, `SIDEGRADE_ADJUST=espelho_reverso:BRONZE:allyGuardGain=8+espelho_reverso:SILVER:allyGuardGain=9`). Ruleset `5.0-J.2` (conteúdo `0.6.0`). **Simulação com substitutos heurísticos de jogadores, não teste com pessoas.** Todos os números abaixo saem das lutas simuladas; nenhum texto foi escrito à mão sobre o resultado.

**Bot das duplas com bot nesta rodada: botu (bridge-8-utilidade).** PB-6 em A: o Presente é medido com o `bridge-7-elo-janela` e Voltéria com o `bridge-8-utilidade`; as eras foram medidas com bots diferentes.

**Ajuste à parte (não gravado no catálogo):** Espelho Reverso: BRONZE `allyGuardGain` 4 → 8; SILVER `allyGuardGain` 6 → 9. Aplicado só ao config de cada luta (`fightConfig`), nos dois braços; o braço BASE não tem a carta.

## 1 Método

- Jornadas completas de `volteria` (Voltéria) pelo motor de produção (`JourneyPlaytestHarness.runJourney`: `AdventureEngine`/`JourneyDirector`, luta por `CoopPlaytestHarness.fight`), **sem Provas**, com a Crônica vazia; rotas e bênçãos sorteadas pela seed. Cada luta sai do `JourneyDirector` no ato e nível dela (modifiers da era, Vida por nível, Carga de abertura do chefe pelas escolhas da rota, Vida que passa de uma luta para a outra).
- Perfis de encontro = lutas da jornada, na **1ª tentativa**, quando a rota passa por elas: `guarda_alta` = Guarda alta: Segurança Cromado + Drone de Varredura (ato 1, sinal); `matilha` = Matilha de 3 Drones de Varredura (ato 2, bonde); `elite` = Elite: Executor Cromo + Drone de Varredura (ato 4); `chefe` = Chefe com Carga: Aurora Perpétua (ato 5); `mercado` = 2 Drones de Varredura (ato 1, mercado; 5º perfil, só relatório).
- Pares derivados do catálogo (toda carta com `alternativeTo` da era): braço BASE = decks-base + Ponte Flamejante; braço ALT = só C no lugar de A no deck do dono (Ponte: a mesma Ponte nos dois decks). Mesma coleção em todos os braços (base + as cartas C das duas eras, porque a jornada de Voltéria empresta cartas do Presente), mesmo rótulo de cenário, logo as mesmas seeds de jornada, de luta e dos bots nos dois braços. Rótulo das seeds: `etapa9/volteria/<dupla>`, sem o código do perfil (as configurações do bot saem pareadas entre si).
- Perfil NOVATO e cartas novas (só código de teste, `PlayerProfiles`): a Inspiração que mira inimigo entra no último recurso do novato no mesmo lugar do Elo Bronze, no alvo da esquerda; o NOVATO mira sempre o inimigo da esquerda.
- Duplas: `nov+nov` (Rhen nov, Ilsa nov, dupla no mesmo aparelho) com 3000 jornadas por braço; `bot+bot` (Rhen botu, Ilsa botu, dupla no mesmo aparelho) com 3000 jornadas por braço. Seeds a partir de 1. Total: 12000 jornadas, 41868 lutas medidas, 31 s com 12 threads. Empréstimos vistos nos braços: 0 (esperado 0). Braços BASE de pares diferentes que não saíram idênticos: 0 (esperado 0). Violações de invariante da jornada: 0.
- Estatística: diferenças pareadas por seed (ALT − BASE). Turnos = mediana interpolada (dados inteiros agrupados: `(m − 0,5) + (n/2 − #abaixo)/#em m`) e média. IC95 por bootstrap pareado (2000 reamostras das seeds, `Random(20261101)`). Derrota por braço com IC95 de Wilson. Célula com derrota BASE < 2% = "sem poder de medida" para derrota (continua no critério).

### Leitura dos critérios B (§7.1), calculados no código (D1-A)

1. **Sem dominância.** Numa célula (perfil × dupla), C é "melhor que A além da tolerância" quando melhora a mediana de turnos em mais de 0.5 turno **ou** a derrota em mais de 3 pp, sem piorar nenhuma das duas além da tolerância. FALHA se, em alguma dupla do veredito, isso vale nos 4 perfis.
2. **Tolerância.** Limite bilateral em **todas** as células dos 4 perfis × duplas do veredito (`nov+nov` e `bot+bot`): |Δ mediana interpolada de turnos| ≤ 0.5 e |Δ derrota na 1ª tentativa| ≤ 3 pp. Decide a estimativa pontual; "IC cruza" marca as decisões frágeis.
3. **Chefe.** |Δ derrota nov+nov na 1ª tentativa de Aurora| ≤ 5 pp.

## 2 Linha de base (braço BASE, decks-base)

Do par `espelho_reverso_vs_veu_espelhado` (os braços BASE são os mesmos em todos os pares; ver a conferência na §1).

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
| Espelho Reverso (nova) | Véu Espelhado | não | **PASSA** — nov+nov: melhor além da tolerância em 0/4; bot+bot: melhor além da tolerância em 0/4 | **FALHA** — pior Δ mediana -0.19 t [-0.23; -0.16] (matilha, bot+bot); pior Δ derrota 3.5 pp [2.5; 4.4] (chefe, nov+nov); fora: derrota chefe/nov+nov | **PASSA** — Δ derrota Aurora nov+nov 3.5 pp [2.5; 4.4] (base 25.7%, N=3000) |

## 4 Tabela completa (1 pares × 5 perfis × 2 duplas)

Δ = ALT − BASE, pareado por seed, com IC95 bootstrap. "jog./luta" = jogadas (ActionExecuted PLAY) por luta: A no braço BASE e C no braço ALT. 1º U = turno médio do primeiro Supremo usado (entre as lutas com Supremo; % de lutas com Supremo ao lado). Ress. = % de lutas com Ressonância. "só rel." = célula fora do critério (dupla `nov+bot` ou 5º perfil). "s/ poder" = derrota BASE < 2%.

| par | dupla | perfil | N | mediana B→A | Δ mediana [IC] | Δ média [IC] | derrota B→A | Δ derrota pp [IC] | Vida perd. % B→A | Δ Vida pp [IC] | 1º U B→A (%U) | Ress. % B→A | jog./luta A(B) · C(A) | além da tol.? |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Espelho Reverso vs Véu Espelhado | nov+nov | guarda_alta | 1501 | 3.66→3.66 | -0.01 [-0.01; -0.00] | -0.00 [-0.01; -0.00] | 0.0→0.0 | 0.0 [0.0; 0.0] | 10.8→11.2 | 0.4 [0.3; 0.5] | 4.00→— (0→0%) | 0→0 | 1.43 · 1.43 | dentro, s/ poder |
| Espelho Reverso vs Véu Espelhado | nov+nov | matilha | 1493 | 4.66→4.58 | -0.08 [-0.10; -0.06] | -0.05 [-0.07; -0.04] | 0.0→0.0 | 0.0 [0.0; 0.0] | 25.2→26.1 | 0.8 [0.7; 1.0] | 4.95→4.98 (10→6%) | 0→0 | 1.67 · 1.66 | dentro, s/ poder |
| Espelho Reverso vs Véu Espelhado | nov+nov | elite | 3000 | 5.13→5.10 | -0.03 [-0.04; -0.03] | -0.04 [-0.05; -0.03] | 0.4→0.4 | 0.0 [-0.1; 0.1] | 43.6→44.1 | 0.4 [0.3; 0.6] | 5.26→5.24 (14→13%) | 0→0 | 1.81 · 1.80 | dentro, s/ poder |
| Espelho Reverso vs Véu Espelhado | nov+nov | chefe | 3000 | 7.71→7.61 | -0.10 [-0.13; -0.08] | -0.11 [-0.13; -0.09] | 25.7→29.2 | 3.5 [2.5; 4.4] | 35.6→36.6 | 0.9 [0.7; 1.1] | 5.82→5.83 (85→82%) | 5→5 | 2.11 · 2.10 | fora (d) |
| Espelho Reverso vs Véu Espelhado | nov+nov | mercado | 1499 | 3.47→3.33 | -0.13 [-0.16; -0.11] | -0.08 [-0.10; -0.07] | 0.0→0.0 | 0.0 [0.0; 0.0] | 14.4→15.1 | 0.7 [0.6; 0.8] | 4.00→— (0→0%) | 0→0 | 1.37 · 1.36 | dentro, só rel., s/ poder |
| Espelho Reverso vs Véu Espelhado | bot+bot | guarda_alta | 1536 | 3.05→3.01 | -0.04 [-0.05; -0.02] | -0.06 [-0.08; -0.04] | 0.0→0.0 | 0.0 [0.0; 0.0] | 2.7→1.6 | -1.1 [-1.3; -1.0] | 4.00→4.00 (1→1%) | 0→0 | 0.59 · 1.40 | dentro, s/ poder |
| Espelho Reverso vs Véu Espelhado | bot+bot | matilha | 1441 | 3.73→3.54 | -0.19 [-0.23; -0.16] | -0.16 [-0.19; -0.14] | 0.0→0.0 | 0.0 [0.0; 0.0] | 9.8→8.7 | -1.1 [-1.3; -0.9] | 4.55→4.32 (7→5%) | 0→0 | 1.09 · 1.75 | dentro, s/ poder |
| Espelho Reverso vs Véu Espelhado | bot+bot | elite | 3000 | 4.59→4.49 | -0.11 [-0.13; -0.08] | -0.06 [-0.08; -0.05] | 0.0→0.0 | 0.0 [0.0; 0.0] | 15.6→15.4 | -0.1 [-0.4; 0.1] | 4.83→4.79 (58→56%) | 6→6 | 1.11 · 2.00 | dentro, s/ poder |
| Espelho Reverso vs Véu Espelhado | bot+bot | chefe | 3000 | 5.98→5.94 | -0.04 [-0.06; -0.02] | -0.05 [-0.08; -0.03] | 0.0→0.0 | 0.0 [0.0; 0.0] | 13.0→16.0 | 3.0 [2.8; 3.3] | 5.16→5.14 (100→100%) | 81→82 | 1.65 · 2.37 | dentro, s/ poder |
| Espelho Reverso vs Véu Espelhado | bot+bot | mercado | 1464 | 2.97→2.97 | 0.00 [-0.01; 0.01] | 0.00 [-0.02; 0.02] | 0.0→0.0 | 0.0 [0.0; 0.0] | 6.2→6.4 | 0.2 [-0.0; 0.4] | 4.00→4.00 (0→1%) | 0→0 | 0.61 · 1.22 | dentro, só rel., s/ poder |

### Jogadas por luta de cada carta do deck (cartas novas; BASE → ALT)

- Espelho Reverso, nov+nov, guarda_alta: Elo de Inspiração 0.12→0.12; Espelho Reverso 0.00→1.43; Impacto do Alvorecer 4.07→4.07; Investida Rubra 1.96→1.96; Ponte Flamejante 7.18→7.17; Postura do Leão 0.12→0.12; Prisão de Cristal 3.46→3.46; Véu Espelhado 1.43→0.00
- Espelho Reverso, nov+nov, matilha: Elo de Inspiração 0.15→0.15; Espelho Reverso 0.00→1.66; Impacto do Alvorecer 5.17→5.10; Investida Rubra 2.65→2.63; Ponte Flamejante 9.88→9.76; Postura do Leão 0.15→0.15; Prisão de Cristal 4.70→4.62; Véu Espelhado 1.67→0.00
- Espelho Reverso, nov+nov, elite: Elo de Inspiração 0.17→0.17; Espelho Reverso 0.00→1.80; Impacto do Alvorecer 5.98→5.94; Investida Rubra 3.05→3.03; Ponte Flamejante 11.19→11.12; Postura do Leão 0.18→0.18; Prisão de Cristal 5.43→5.39; Véu Espelhado 1.81→0.00
- Espelho Reverso, nov+nov, chefe: Elo de Inspiração 0.23→0.23; Espelho Reverso 0.00→2.10; Impacto do Alvorecer 8.93→8.81; Investida Rubra 4.62→4.58; Ponte Flamejante 16.78→16.53; Postura do Leão 0.26→0.25; Prisão de Cristal 7.89→7.78; Véu Espelhado 2.11→0.00
- Espelho Reverso, nov+nov, mercado: Elo de Inspiração 0.11→0.11; Espelho Reverso 0.00→1.36; Impacto do Alvorecer 3.93→3.85; Investida Rubra 1.86→1.83; Ponte Flamejante 7.02→6.90; Postura do Leão 0.11→0.10; Prisão de Cristal 3.41→3.36; Véu Espelhado 1.37→0.00
- Espelho Reverso, bot+bot, guarda_alta: Elo de Inspiração 2.17→1.87; Espelho Reverso 0.00→1.40; Impacto do Alvorecer 2.54→2.48; Investida Rubra 2.29→2.25; Ponte Flamejante 3.99→3.77; Postura do Leão 1.04→1.05; Prisão de Cristal 2.58→2.10; Véu Espelhado 0.59→0.00
- Espelho Reverso, bot+bot, matilha: Elo de Inspiração 2.33→2.11; Espelho Reverso 0.00→1.75; Impacto do Alvorecer 3.06→2.92; Investida Rubra 2.80→2.63; Ponte Flamejante 4.37→3.88; Postura do Leão 1.36→1.30; Prisão de Cristal 2.88→2.37; Véu Espelhado 1.09→0.00
- Espelho Reverso, bot+bot, elite: Elo de Inspiração 2.86→2.66; Espelho Reverso 0.00→2.00; Impacto do Alvorecer 3.60→3.55; Investida Rubra 3.22→3.19; Ponte Flamejante 5.93→5.63; Postura do Leão 1.71→1.68; Prisão de Cristal 3.60→3.00; Véu Espelhado 1.11→0.00
- Espelho Reverso, bot+bot, chefe: Elo de Inspiração 3.56→3.58; Espelho Reverso 0.00→2.37; Impacto do Alvorecer 4.91→4.86; Investida Rubra 4.41→4.34; Ponte Flamejante 8.26→7.87; Postura do Leão 1.98→1.98; Prisão de Cristal 4.47→3.85; Véu Espelhado 1.65→0.00
- Espelho Reverso, bot+bot, mercado: Elo de Inspiração 2.01→1.84; Espelho Reverso 0.00→1.22; Impacto do Alvorecer 2.37→2.36; Investida Rubra 2.12→2.11; Ponte Flamejante 3.48→3.39; Postura do Leão 1.13→1.13; Prisão de Cristal 2.45→2.12; Véu Espelhado 0.61→0.00

## 5 Métricas novas (só relatório; B9.8)

Somadas nos 4 perfis do critério, BASE → ALT. Quedas = heróis Caídos por luta. Sentença: % das marcas que não detonaram no turno (alvo morto antes). Canhão: % das jogadas em Ouro. Alvorada: % das jogadas com Sincronia (o 1º golpe dela num inimigo que o parceiro já acertou no turno, definição da etapa-8-medicao §1, para qualquer herói) e % com um único inimigo vivo no início do turno. Por célula, em `sidegrade-volteria-metricas-ajuste-espelho_reverso-bronze-allyGuardGain-8+espelho_reverso-silver-allyGuardGain-9.csv`.

| par | dupla | quedas Rhen/luta B→A | quedas Ilsa/luta B→A | Sentença perdida % (marcas) | Canhão em Ouro % (jogadas) | Alvorada c/ Sincronia % (jogadas) | Alvorada c/ 1 inimigo % |
|---|---|---|---|---|---|---|---|
| Espelho Reverso vs Véu Espelhado | nov+nov | 0.095→0.107 | 0.106→0.116 | —→— | —→— | —→— | — |
| Espelho Reverso vs Véu Espelhado | bot+bot | 0.000→0.000 | 0.000→0.000 | —→— | —→— | —→— | — |

## 6 Caso-limite

Os casos-limite de Voltéria (B9.11) são medidos à parte, num braço próprio fora dos pares, e não nesta rodada.

## 7 Arquivos

- `sidegrade-volteria-paridade-ajuste-espelho_reverso-bronze-allyGuardGain-8+espelho_reverso-silver-allyGuardGain-9.csv`: uma linha por célula (par × dupla × perfil) com todas as métricas e ICs (formato de 01/11).
- `sidegrade-volteria-fights-ajuste-espelho_reverso-bronze-allyGuardGain-8+espelho_reverso-silver-allyGuardGain-9.csv`: uma linha por luta medida (par, braço, dupla, perfil, seed).
- `sidegrade-volteria-jogadas-ajuste-espelho_reverso-bronze-allyGuardGain-8+espelho_reverso-silver-allyGuardGain-9.csv`: jogadas por luta de cada carta, por par, dupla, perfil e braço.
- `sidegrade-volteria-metricas-ajuste-espelho_reverso-bronze-allyGuardGain-8+espelho_reverso-silver-allyGuardGain-9.csv`: as métricas novas da Etapa 9 (B9.7, B9.8, B9.10), uma linha por célula.

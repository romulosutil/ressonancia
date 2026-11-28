# Paridade de sidegrade — cartas de Voltéria (5.0-J.2) — AJUSTE À PARTE alvorada_dupla-silver-syncBonusFixed-4

Gerado em 2026-11-05 por `SidegradeParityHarness` (`SIDEGRADE_PARITY=1`, `SIDEGRADE_ERA=futuro_volteria`, `SIDEGRADE_ADJUST=alvorada_dupla:SILVER:syncBonusFixed=4`). Ruleset `5.0-J.2` (conteúdo `0.6.0`). **Simulação com substitutos heurísticos de jogadores, não teste com pessoas.** Todos os números abaixo saem das lutas simuladas; nenhum texto foi escrito à mão sobre o resultado.

**Bot das duplas com bot nesta rodada: botu-g0h0 ((ii) (g) = (h) = 0).** PB-6 em A: o Presente é medido com o `bridge-7-elo-janela` e Voltéria com o `bridge-8-utilidade`; as eras foram medidas com bots diferentes.

**Ajuste à parte (não gravado no catálogo):** Alvorada Dupla: SILVER `syncBonusFixed` 6 → 4. Aplicado só ao config de cada luta (`fightConfig`), nos dois braços; o braço BASE não tem a carta.

## 1 Método

- Jornadas completas de `volteria` (Voltéria) pelo motor de produção (`JourneyPlaytestHarness.runJourney`: `AdventureEngine`/`JourneyDirector`, luta por `CoopPlaytestHarness.fight`), **sem Provas**, com a Crônica vazia; rotas e bênçãos sorteadas pela seed. Cada luta sai do `JourneyDirector` no ato e nível dela (modifiers da era, Vida por nível, Carga de abertura do chefe pelas escolhas da rota, Vida que passa de uma luta para a outra).
- Perfis de encontro = lutas da jornada, na **1ª tentativa**, quando a rota passa por elas: `guarda_alta` = Guarda alta: Segurança Cromado + Drone de Varredura (ato 1, sinal); `matilha` = Matilha de 3 Drones de Varredura (ato 2, bonde); `elite` = Elite: Executor Cromo + Drone de Varredura (ato 4); `chefe` = Chefe com Carga: Aurora Perpétua (ato 5); `mercado` = 2 Drones de Varredura (ato 1, mercado; 5º perfil, só relatório).
- Pares derivados do catálogo (toda carta com `alternativeTo` da era): braço BASE = decks-base + Ponte Flamejante; braço ALT = só C no lugar de A no deck do dono (Ponte: a mesma Ponte nos dois decks). Mesma coleção em todos os braços (base + as cartas C das duas eras, porque a jornada de Voltéria empresta cartas do Presente), mesmo rótulo de cenário, logo as mesmas seeds de jornada, de luta e dos bots nos dois braços. Rótulo das seeds: `etapa9/volteria/<dupla>`, sem o código do perfil (as configurações do bot saem pareadas entre si).
- Perfil NOVATO e cartas novas (só código de teste, `PlayerProfiles`): a Inspiração que mira inimigo entra no último recurso do novato no mesmo lugar do Elo Bronze, no alvo da esquerda; o NOVATO mira sempre o inimigo da esquerda.
- Duplas: `bot+bot` (Rhen botu-g0h0, Ilsa botu-g0h0, dupla no mesmo aparelho) com 3000 jornadas por braço. Seeds a partir de 1. Total: 6000 jornadas, 20882 lutas medidas, 23 s com 12 threads. Empréstimos vistos nos braços: 0 (esperado 0). Braços BASE de pares diferentes que não saíram idênticos: 0 (esperado 0). Violações de invariante da jornada: 0.
- Estatística: diferenças pareadas por seed (ALT − BASE). Turnos = mediana interpolada (dados inteiros agrupados: `(m − 0,5) + (n/2 − #abaixo)/#em m`) e média. IC95 por bootstrap pareado (2000 reamostras das seeds, `Random(20261101)`). Derrota por braço com IC95 de Wilson. Célula com derrota BASE < 2% = "sem poder de medida" para derrota (continua no critério).

### Leitura dos critérios B (§7.1), calculados no código (D1-A)

1. **Sem dominância.** Numa célula (perfil × dupla), C é "melhor que A além da tolerância" quando melhora a mediana de turnos em mais de 0.5 turno **ou** a derrota em mais de 3 pp, sem piorar nenhuma das duas além da tolerância. FALHA se, em alguma dupla do veredito, isso vale nos 4 perfis.
2. **Tolerância.** Limite bilateral em **todas** as células dos 4 perfis × duplas do veredito (`nov+nov` e `bot+bot`): |Δ mediana interpolada de turnos| ≤ 0.5 e |Δ derrota na 1ª tentativa| ≤ 3 pp. Decide a estimativa pontual; "IC cruza" marca as decisões frágeis.
3. **Chefe.** |Δ derrota nov+nov na 1ª tentativa de Aurora| ≤ 5 pp.

## 2 Linha de base (braço BASE, decks-base)

Do par `alvorada_dupla_vs_ponte_flamejante` (os braços BASE são os mesmos em todos os pares; ver a conferência na §1).

| dupla | perfil | N | turnos média | mediana interp. | derrota 1ª [IC95 Wilson] | Vida perdida % | Vida na chegada % | sem poder de medida (derrota)? |
|---|---|---|---|---|---|---|---|---|
| bot+bot | guarda_alta | 1536 | 3.09 | 3.05 | 0.0% [0.0; 0.2] | 2.6 | 100.0 | SIM |
| bot+bot | matilha | 1441 | 3.69 | 3.74 | 0.0% [0.0; 0.3] | 9.5 | 96.2 | SIM |
| bot+bot | elite | 3000 | 4.57 | 4.62 | 0.0% [0.0; 0.1] | 15.1 | 95.7 | SIM |
| bot+bot | chefe | 3000 | 6.02 | 6.00 | 0.0% [0.0; 0.1] | 11.9 | 82.3 | SIM |
| bot+bot | mercado | 1464 | 2.95 | 2.97 | 0.0% [0.0; 0.3] | 6.1 | 100.0 | SIM |

## 3 Veredito por carta (D1-A)

| carta C (nova?) | contra A | à venda no J.2 | (1) sem dominância | (2) tolerância ±0.5 t / ±3 pp | (3) Aurora nov+nov ≤ 5 pp |
|---|---|---|---|---|---|
| Alvorada Dupla (nova) | Ponte Flamejante | não | **PASSA** — bot+bot: melhor além da tolerância em 0/4 | **PASSA** — pior Δ mediana 0.11 t [0.09; 0.13] (chefe, bot+bot); pior Δ derrota 0.0 pp [0.0; 0.0] (guarda_alta, bot+bot) | **PASSA** — nov+nov não medido nesta rodada |

## 4 Tabela completa (1 pares × 5 perfis × 1 duplas)

Δ = ALT − BASE, pareado por seed, com IC95 bootstrap. "jog./luta" = jogadas (ActionExecuted PLAY) por luta: A no braço BASE e C no braço ALT. 1º U = turno médio do primeiro Supremo usado (entre as lutas com Supremo; % de lutas com Supremo ao lado). Ress. = % de lutas com Ressonância. "só rel." = célula fora do critério (dupla `nov+bot` ou 5º perfil). "s/ poder" = derrota BASE < 2%.

| par | dupla | perfil | N | mediana B→A | Δ mediana [IC] | Δ média [IC] | derrota B→A | Δ derrota pp [IC] | Vida perd. % B→A | Δ Vida pp [IC] | 1º U B→A (%U) | Ress. % B→A | jog./luta A(B) · C(A) | além da tol.? |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Alvorada Dupla vs Ponte Flamejante | bot+bot | guarda_alta | 1536 | 3.05→3.06 | 0.00 [-0.01; 0.02] | 0.01 [-0.01; 0.02] | 0.0→0.0 | 0.0 [0.0; 0.0] | 2.6→2.5 | -0.1 [-0.2; 0.0] | 4.00→4.00 (1→1%) | 0→0 | 3.88 · 3.59 | dentro, s/ poder |
| Alvorada Dupla vs Ponte Flamejante | bot+bot | matilha | 1441 | 3.74→3.73 | -0.01 [-0.04; 0.02] | 0.00 [-0.02; 0.02] | 0.0→0.0 | 0.0 [0.0; 0.0] | 9.5→9.5 | -0.0 [-0.2; 0.2] | 4.53→4.64 (7→9%) | 0→0 | 4.31 · 3.95 | dentro, s/ poder |
| Alvorada Dupla vs Ponte Flamejante | bot+bot | elite | 3000 | 4.62→4.63 | 0.01 [-0.01; 0.03] | 0.01 [-0.01; 0.02] | 0.0→0.0 | 0.0 [0.0; 0.0] | 15.1→15.2 | 0.1 [-0.2; 0.3] | 4.83→4.82 (60→61%) | 7→8 | 5.74 · 5.40 | dentro, s/ poder |
| Alvorada Dupla vs Ponte Flamejante | bot+bot | chefe | 3000 | 6.00→6.11 | 0.11 [0.09; 0.13] | 0.14 [0.12; 0.17] | 0.0→0.0 | 0.0 [0.0; 0.0] | 11.9→11.5 | -0.4 [-0.6; -0.2] | 5.10→5.09 (100→100%) | 85→86 | 8.06 · 7.78 | dentro, s/ poder |
| Alvorada Dupla vs Ponte Flamejante | bot+bot | mercado | 1464 | 2.97→2.98 | 0.01 [-0.00; 0.02] | 0.02 [-0.00; 0.04] | 0.0→0.0 | 0.0 [0.0; 0.0] | 6.1→6.2 | 0.1 [-0.1; 0.2] | 4.00→4.00 (0→1%) | 0→0 | 3.44 · 3.21 | dentro, só rel., s/ poder |

### Jogadas por luta de cada carta do deck (cartas novas; BASE → ALT)

- Alvorada Dupla, bot+bot, guarda_alta: Alvorada Dupla 0.00→3.59; Elo de Inspiração 2.23→2.23; Impacto do Alvorecer 2.51→2.57; Investida Rubra 2.29→2.36; Ponte Flamejante 3.88→0.00; Postura do Leão 1.16→1.22; Prisão de Cristal 2.54→2.63; Véu Espelhado 0.62→0.63
- Alvorada Dupla, bot+bot, matilha: Alvorada Dupla 0.00→3.95; Elo de Inspiração 2.38→2.40; Impacto do Alvorecer 3.06→3.13; Investida Rubra 2.77→2.80; Ponte Flamejante 4.31→0.00; Postura do Leão 1.42→1.42; Prisão de Cristal 2.85→3.01; Véu Espelhado 1.13→1.17
- Alvorada Dupla, bot+bot, elite: Alvorada Dupla 0.00→5.40; Elo de Inspiração 2.92→2.92; Impacto do Alvorecer 3.57→3.65; Investida Rubra 3.09→3.13; Ponte Flamejante 5.74→0.00; Postura do Leão 1.94→2.00; Prisão de Cristal 3.50→3.58; Véu Espelhado 1.21→1.22
- Alvorada Dupla, bot+bot, chefe: Alvorada Dupla 0.00→7.78; Elo de Inspiração 3.61→3.64; Impacto do Alvorecer 4.78→5.03; Investida Rubra 4.27→4.49; Ponte Flamejante 8.06→0.00; Postura do Leão 2.42→2.59; Prisão de Cristal 4.32→4.59; Véu Espelhado 1.88→2.03
- Alvorada Dupla, bot+bot, mercado: Alvorada Dupla 0.00→3.21; Elo de Inspiração 2.02→2.06; Impacto do Alvorecer 2.39→2.46; Investida Rubra 2.11→2.13; Ponte Flamejante 3.44→0.00; Postura do Leão 1.17→1.17; Prisão de Cristal 2.44→2.53; Véu Espelhado 0.62→0.65

## 5 Métricas novas (só relatório; B9.8)

Somadas nos 4 perfis do critério, BASE → ALT. Quedas = heróis Caídos por luta. Sentença: % das marcas que não detonaram no turno (alvo morto antes). Canhão: % das jogadas em Ouro. Alvorada: % das jogadas com Sincronia (o 1º golpe dela num inimigo que o parceiro já acertou no turno, definição da etapa-8-medicao §1, para qualquer herói) e % com um único inimigo vivo no início do turno. Por célula, em `sidegrade-volteria-metricas-ajuste-alvorada_dupla-silver-syncBonusFixed-4-bot-ii.csv`.

| par | dupla | quedas Rhen/luta B→A | quedas Ilsa/luta B→A | Sentença perdida % (marcas) | Canhão em Ouro % (jogadas) | Alvorada c/ Sincronia % (jogadas) | Alvorada c/ 1 inimigo % |
|---|---|---|---|---|---|---|---|
| Alvorada Dupla vs Ponte Flamejante | bot+bot | 0.000→0.000 | 0.000→0.000 | —→— | —→— | —→60.0 (50754) | 66.4 (50754) |

## 6 Caso-limite

Os casos-limite de Voltéria (B9.11) são medidos à parte, num braço próprio fora dos pares, e não nesta rodada.

## 7 Arquivos

- `sidegrade-volteria-paridade-ajuste-alvorada_dupla-silver-syncBonusFixed-4-bot-ii.csv`: uma linha por célula (par × dupla × perfil) com todas as métricas e ICs (formato de 01/11).
- `sidegrade-volteria-fights-ajuste-alvorada_dupla-silver-syncBonusFixed-4-bot-ii.csv`: uma linha por luta medida (par, braço, dupla, perfil, seed).
- `sidegrade-volteria-jogadas-ajuste-alvorada_dupla-silver-syncBonusFixed-4-bot-ii.csv`: jogadas por luta de cada carta, por par, dupla, perfil e braço.
- `sidegrade-volteria-metricas-ajuste-alvorada_dupla-silver-syncBonusFixed-4-bot-ii.csv`: as métricas novas da Etapa 9 (B9.7, B9.8, B9.10), uma linha por célula.

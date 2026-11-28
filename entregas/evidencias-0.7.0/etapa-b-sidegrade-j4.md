# Paridade de sidegrade das 18 técnicas do `5.0-J.4` (`etapa-b-sidegrade-j4`)

- **Data da medição:** 24/11/2026
- **Ruleset medido:** `5.0-J.4` (`contentVersion = "0.7.0"`)
- **Bot competente:** `bridge-8-utilidade` (`UtilityBotPlanner`, política padrão do solo em produção; PB-6 A)
- **Política oficial de corte:** **D1-A** (estimativa pontual bilateral em `nov+nov` e `bot+bot`: `|Δ mediana interp. de turnos| ≤ 0,5` e `|Δ derrota| ≤ 3 pp` nos 4 encontros do critério; sem dominância nos 4 perfis de alguma dupla do veredito; `|Δ derrota chefe nov+nov| ≤ 5 pp`).
- **Natureza da evidência:** simulação automatizada no motor de produção com substitutos heurísticos de jogadores (`NOVATO` e `bridge-8-utilidade`), **não** partidas com pessoas. **Nenhum ajuste numérico T foi aplicado ao catálogo nesta etapa** (aguardam aprovação do autor).

---

## 1. Escopo, método e integridade da rodada

- **Comando executado:** `SIDEGRADE_PARITY=1 SIDEGRADE_ERA=tecnicas_j4 SIDEGRADE_BOT_POLICY=bridge-8-utilidade SIDEGRADE_SEEDS_NOV=2400 SIDEGRADE_SEEDS_COMP=2400 SIDEGRADE_SEEDS_SOLO=2400 SIDEGRADE_HEAP=8g .\android\gradlew.bat -p android :core:test --tests "br.com.ressonancia.core.playtest.SidegradeParityHarness.sidegradeParity"`
- **Amostragem:** 18 pares (cada técnica do `5.0-J.4` no braço `ALT` contra sua carta-base `alternativeTo` no `5.0-J.4` no braço `BASE`: `Golpe de Forja`, `Muralha Rubra`, `Clamor da Forja`, `Agulha de Cristal`, `Véu Espelhado` ou `Elo de Ressonância`) × 4 duplas (`nov+nov`, `bot+bot`, e as observacionais `nov(R)+bot(I)` e `bot(R)+nov(I)`) × 4 encontros de jornada sem Provas (`guarda_alta` ato 1, `matilha` ato 2, `elite` ato 4, `chefe` Kael ato 5).
- **Volume total:** `345.600` jornadas completas (`2.400` sementes por braço e dupla), `863.640` lutas medidas, tempo de parede `1.011 s` em 12 threads, com **`N pareado ≥ 1.165`** em todas as 288 células (`guarda_alta`: `1.165–1.217`; `matilha`: `1.187–1.230`; `elite`: `1.175–1.224`; `chefe`: `2.400`).
- **Conferências de integridade (`entregas/evidencias-0.7.0/etapa-b-medicao/`):**
  - Empréstimos extras nos braços: **`0`** (esperado `0`).
  - Divergências entre braços `BASE` pareados: **`0`** (esperado `0`).
  - Violações de invariante de jornada: **`0`**.
  - Ações falhas (`alt_failed_C`) para qualquer uma das 18 técnicas testadas: **`0`** em todas as 288 células. *(Nota diagnóstica: no braço `BASE`, `Véu Espelhado` teve `base_failed_A` de `1` a `10` ações em `nov+nov` e `5` em `bot(R)+nov(I)`, e no total do turno `base_failed_all`/`alt_failed_all` há recusas conhecidas do perfil `NOVATO` em `nov+bot` já registradas na pendência **P24**).*
  - Uso mínimo medido (`plays_C_in_alt` em alguma célula): mínimo absoluto de `0,11` jogada/luta (Inspirações na mão do `NOVATO`, comparável a `Clamor da Forja` `0,11`–`0,26` e `Elo de Ressonância` `0,13`–`0,23`); **nenhuma técnica teve `plays_C_in_alt == 0`** nem marca `"pouco uso"` (`use_ratio` mínimo `0,55` em `bot+bot`).

### Arquivos brutos da medição

- [sidegrade-tecnicas-j4-paridade.csv](etapa-b-medicao/sidegrade-tecnicas-j4-paridade.csv) — 288 linhas (médias, medianas interpoladas, derrotas, HP perdido, ICs bootstrap de 2.000 reamostras, jogadas por luta).
- [sidegrade-tecnicas-j4-metricas.csv](etapa-b-medicao/sidegrade-tecnicas-j4-metricas.csv) — quedas por luta, detonações de golpes adiados e ações falhas.
- [sidegrade-tecnicas-j4.md](etapa-b-medicao/sidegrade-tecnicas-j4.md) — dump integral gerado pelo `SidegradeParityHarness` com todas as 288 células.

---

## 2. Linha de base (`BASE` — kit base `5.0-J.4`)

| Dupla | Encontro | N | Turnos (média / mediana interp.) | Derrota 1ª tent. [IC95 Wilson] | Vida perdida % |
|---|---|---:|---:|---:|---:|
| `nov+nov` | `guarda_alta` | 1.188 | 3,81 / 3,88 | 0,0% [0,0; 0,3] | 14,6 |
| `nov+nov` | `matilha` | 1.198 | 4,87 / 4,91 | 0,2% [0,0; 0,6] | 34,6 |
| `nov+nov` | `elite` | 1.207 | 5,41 / 5,31 | 1,1% [0,6; 1,8] | 52,3 |
| `nov+nov` | `chefe` (Kael) | 2.400 | 7,41 / 7,49 | 28,5% [26,7; 30,3] | 42,8 |
| `bot+bot` | `guarda_alta` | 1.165 | 3,33 / 3,25 | 0,0% [0,0; 0,3] | 7,8 |
| `bot+bot` | `matilha` | 1.230 | 4,50 / 4,53 | 0,0% [0,0; 0,3] | 16,0 |
| `bot+bot` | `elite` | 1.175 | 4,88 / 4,92 | 0,0% [0,0; 0,3] | 25,6 |
| `bot+bot` | `chefe` (Kael) | 2.400 | 6,48 / 6,43 | 0,0% [0,0; 0,2] | 15,3 |
| `nov(R)+bot(I)` *(obs.)* | `chefe` (Kael) | 2.400 | 7,71 / 7,69 | 1,7% [1,2; 2,3] | 25,9 |
| `bot(R)+nov(I)` *(obs.)* | `chefe` (Kael) | 2.400 | 6,98 / 6,94 | 2,3% [1,8; 3,0] | 28,5 |

Assim como observado em Voltéria (**P21**), `bot+bot` fecha `0,0%` de derrota em todas as lutas, concentrando os critérios de derrota em Kael `nov+nov` (`28,5%`).

---

## 3. Veredito consolidado das 18 técnicas

Resultado oficial na **D1-A**: **7 técnicas PASSAM** (`onSale = true` a `40 ◆` / `20 ◆` na 1ª compra) e **11 técnicas FALHAM** (`onSale = false`, `Fora da loja`).

Comparativo entre critérios alternativos:
- **D1-A (vigente):** **7/18** (`Gatilho Contínuo`, `Despertar Rubro`, `Fortaleza da Terra`, `Vontade do Rei`, `Sentença da Aurora`, `Pacto Antigo`, `Troca Equivalente`).
- **D1-B (IC95 inteiro fora):** **8/18** (entra `Guardião Rubi`, pois `[-5,7; -2,2]` cruza `−3,0 pp`).
- **D1-C (critério (2) só em `bot+bot`; `nov+nov` responde só a `(3)`):** **9/18** (entram `Lâmina de Ferro Negro` e `Guardião Rubi`).
- **D1-C / PS-2 C (`nov+bot` no lugar de `nov+nov`):** **14/18** (falham apenas `Guarda Larga`, `Dragão do Crepúsculo`, `Guardião Rubi` e `Transmutação de Batalha`).
- **D1-D (unilateral para vantagem; pior além da tolerância vira aviso `"troca desfavorável"`):** **8/18** (entra `Lâmina de Ferro Negro` com aviso).
- **D1-E (média dos Δ das 4 lutas):** **9/18** (entram `Lâmina de Ferro Negro` e `Guardião Rubi`).

### Tabela resumida (ordem de `SidegradeParity.pairs(TECNICAS_J4)`)

| # | Técnica (Herói · Pacote) | Comparação (`altTo`) | D1-A | B | C | C/PS2C | D | E | Pior Δ turnos [IC95] | Pior Δ derrota pp [IC95] | Solo Kael `R / I` (Δ pp) | Uso `nov / bot` | Loja (`onSale`) & marcas |
|---|---|---|---|---|---|---|---|---|---|---|---:|---:|---|
| 1 | **Gatilho Contínuo** (`Rhen · Lâmina Lendária`) | `Golpe de Forja` | **PASSA** | P | P | P | P | P | `+0,10 [+0,06; +0,15]` (`chefe/bot+bot`) | `-2,5 [-4,2; -0,8]` (`chefe/nov+nov`) | `+0,5 / +0,2` | `0,85 / 0,93` | **`true`** · frágil `(2) chefe/nov+nov` |
| 2 | **Onda do Sol Nascente** (`Rhen · Fúria de Ki`) | `Golpe de Forja` | **FALHA** | F | F | P | F | F | `+0,31 [+0,28; +0,35]` (`elite/nov+nov`) | `+16,3 [+14,8; +17,8]` (`chefe/nov+nov`) | `+0,8 / +2,0` | `1,03 / 1,02` | `false` · fora em (2) e (3) |
| 3 | **Despertar Rubro** (`Rhen · Fúria de Ki`) | `Clamor da Forja` | **PASSA** | P | P | P | P | P | `-0,17 [-0,22; -0,12]` (`matilha/bot+bot`) | `+0,1 [-0,1; +0,3]` (`chefe/nov+nov`) | `+0,0 / +0,2` | `1,00 / 0,76` | **`true`** |
| 4 | **Fortaleza da Terra** (`Rhen · Fúria de Ki`) | `Muralha Rubra` | **PASSA** | P | P | P | P | P | `+0,26 [+0,21; +0,31]` (`matilha/bot+bot`) | `+2,3 [+1,4; +3,3]` (`chefe/nov+nov`) | `-0,3 / +2,6` | `1,01 / 0,55` | **`true`** · frágil `(2) chefe/nov+nov` |
| 5 | **Cruz do Amanhecer** (`Rhen · Lâmina Lendária`) | `Clamor da Forja` | **FALHA** | F | F | P | F | F | `-0,21 [-0,26; -0,16]` (`matilha/bot+bot`) | `+17,9 [+15,9; +19,8]` (`chefe/nov+nov`) | `+4,9 / -0,2` | `11,08 / 1,08` | `false` · fora em (2) e (3) |
| 6 | **Guarda Larga** (`Rhen · Lâmina Lendária`) | `Muralha Rubra` | **FALHA** | F | F | F | F | F | `-0,27 [-0,32; -0,21]` (`matilha/bot+bot`) | `+22,6 [+20,8; +24,5]` (`chefe/nov+nov`) | `+3,5 / +23,1` | `0,96 / 0,94` | `false` · fora em (2) e (3) |
| 7 | **Corte do Ogro** (`Rhen · Grande Rota`) | `Golpe de Forja` | **FALHA** | F | F | P | F | F | `+0,44 [+0,40; +0,48]` (`elite/nov+nov`) | `+16,3 [+14,3; +18,3]` (`chefe/nov+nov`) | `+1,5 / +1,8` | `0,90 / 0,92` | `false` · fora em (2) e (3) |
| 8 | **Lâmina de Ferro Negro** (`Rhen · Grande Rota`) | `Muralha Rubra` | **FALHA** | F | P | P | P | P | `+0,16 [+0,12; +0,21]` (`matilha/bot+bot`) | `+4,3 [+3,2; +5,4]` (`chefe/nov+nov`) | `+0,6 / +2,5` | `0,99 / 0,93` | `false` · passa em (3) (≤ 5 pp) |
| 9 | **Vontade do Rei** (`Rhen · Grande Rota`) | `Clamor da Forja` | **PASSA** | P | P | P | P | P | `+0,07 [+0,03; +0,10]` (`guarda_alta/bot+bot`) | `-1,5 [-2,2; -0,8]` (`chefe/nov+nov`) | `-0,2 / -2,3` | `1,01 / 1,10` | **`true`** |
| 10 | **Nevasca de Diamantes** (`Ilsa · Gelo Sagrado`) | `Agulha de Cristal` | **FALHA** | F | F | P | F | F | `+0,32 [+0,27; +0,37]` (`chefe/nov+nov`) | `-13,4 [-15,2; -11,6]` (`chefe/nov+nov`) | `-1,6 / -1,8` | `0,94 / 1,00` | `false` · forte demais em (2) e (3) |
| 11 | **Sentença da Aurora** (`Ilsa · Gelo Sagrado`) | `Elo de Ressonância` | **PASSA** | P | P | P | P | P | `-0,36 [-0,40; -0,32]` (`chefe/bot+bot`) | `+0,1 [-0,4; +0,6]` (`elite/nov+nov`) | `-1,2 / +0,1` | `1,01 / 0,86` | **`true`** |
| 12 | **Relicário de Cristal** (`Ilsa · Gelo Sagrado`) | `Véu Espelhado` | **FALHA** | F | F | P | F | F | `-0,04 [-0,08; -0,01]` (`chefe/bot+bot`) | `-8,4 [-10,2; -6,7]` (`chefe/nov+nov`) | `+4,2 / -1,5` | `1,00 / 1,12` | `false` · forte demais em (2) e (3) |
| 13 | **Dragão do Crepúsculo** (`Ilsa · Invocações`) | `Agulha de Cristal` | **FALHA** | F | F | F | F | F | `-0,31 [-0,36; -0,24]` (`chefe/nov+nov`) | `+15,9 [+14,0; +17,8]` (`chefe/nov+nov`) | `+6,6 / +2,0` | `1,15 / 1,05` | `false` · fora em (2) e (3) |
| 14 | **Guardião Rubi** (`Ilsa · Invocações`) | `Véu Espelhado` | **FALHA** | P | P | F | F | P | `-0,12 [-0,17; -0,07]` (`chefe/nov+nov`) | `-3,9 [-5,7; -2,2]` (`chefe/nov+nov`) | `+5,9 / -1,3` | `0,99 / 1,35` | `false` · frágil `(2) chefe/nov+nov` |
| 15 | **Pacto Antigo** (`Ilsa · Invocações`) | `Elo de Ressonância` | **PASSA** | P | P | P | P | P | `+0,15 [+0,10; +0,19]` (`guarda_alta/bot+bot`) | `-0,6 [-1,9; +0,5]` (`chefe/nov+nov`) | `-1,4 / -0,0` | `1,00 / 0,86` | **`true`** |
| 16 | **Transmutação de Batalha** (`Ilsa · Alquimia`) | `Agulha de Cristal` | **FALHA** | F | F | F | F | F | **`+0,68 [+0,63; +0,72]`** (`chefe/bot+bot`) | `+26,0 [+24,1; +28,0]` (`chefe/nov+nov`) | `+8,5 / +1,0` | `0,94 / 0,93` | `false` · única fora de `bot+bot` turnos |
| 17 | **Muralha Alquímica** (`Ilsa · Alquimia`) | `Véu Espelhado` | **FALHA** | F | F | P | F | F | `+0,07 [+0,03; +0,11]` (`matilha/bot+bot`) | `-7,6 [-9,2; -6,0]` (`chefe/nov+nov`) | `+0,4 / -1,5` | `1,00 / 0,85` | `false` · forte demais em (2) e (3) |
| 18 | **Troca Equivalente** (`Ilsa · Alquimia`) | `Elo de Ressonância` | **PASSA** | P | P | P | P | P | `-0,14 [-0,19; -0,10]` (`chefe/bot+bot`) | `+0,2 [-1,1; +1,4]` (`chefe/nov+nov`) | `-1,2 / -0,2` | `1,00 / 0,71` | **`true`** |

---

## 4. Leitura por técnica e sugestões de ajustes T (para decisão do autor — nada aplicado no catálogo)

### 4.1 Aprovadas na D1-A (7 cartas à venda em `5.0-J.4`)

1. **`gatilho_continuo`** (`PASSA`): excelente estabilidade em todas as 4 duplas (`Δ derrota Kael nov+nov = -2,5 pp`, `solo R +0,5 / I +0,2 pp`, `bot+bot chefe +0,10 t`). Marcada como `frágil` porque o IC95 `[-4,2; -0,8]` cruza `−3,0 pp` em `chefe/nov+nov`.
2. **`despertar_rubro`** (`PASSA`): equilíbrio próximo de zero em `nov+nov` (`+0,1 pp`) e leve aceleração em `bot+bot` (`-0,17 t` na matilha e chefe), sem desvios fora da tolerância.
3. **`fortaleza_da_terra`** (`PASSA`): passa em todos os critérios (`Δ derrota chefe nov+nov = +2,3 pp [+1,4; +3,2]`, `bot+bot matilha +0,26 t`). Marcada como `frágil` em `(2)` (`IC95` cruza `+3,0 pp`).
4. **`vontade_do_rei`** (`PASSA`): dentro das faixas em todas as 16 células (`Δt` máximo `+0,07 t`, `Δ derrota chefe nov+nov = -1,5 pp`).
5. **`sentenca_da_aurora`** (`PASSA`): em `bot+bot` acelera levemente Kael (`-0,36 t`, `13,0%` das marcas detonam tarde por morte prévia) mantendo derrota em `nov+nov` idêntica à base (`0,0 pp [-1,2; +1,3]`). Observação: em `nov(R)+bot(I)` (fora do veredito), Kael marcou `-0,63 t` e `-1,25 pp`.
6. **`pacto_antigo`** (`PASSA`): variação máxima de `+0,15 t` (`guarda_alta/bot+bot`) e `-0,6 pp` (`chefe/nov+nov`).
7. **`troca_equivalente`** (`PASSA`): variação máxima de `-0,14 t` (`chefe/bot+bot`) e `+0,2 pp` (`chefe/nov+nov`).

### 4.2 Reprovadas na D1-A (11 cartas mantidas `onSale = false` · sugestões T)

Em todas as sugestões abaixo, deve-se preservar a **não-dominância nos dois sentidos** (**P23**: nem `A` pode dominar `C`, nem `C` pode dominar `A` no teste `TechniquesJ4Test` / revisão reversa):

1. **`onda_do_sol_nascente`** (`FALHA` em `chefe/nov+nov`: `+16,25 pp [+14,75; +17,83]`, quedas `0,138 → 0,229` Rhen / `0,125 → 0,198` Ilsa; `15,7%` de marcas perdidas):
   - **Diagnóstico:** sem dano imediato, o novato sofre mais turnos antes de reduzir ameaças no Kael, e 15,7% dos golpes adiados se perdem se o alvo cai antes. Já em `bot+bot` e no solo (`+0,8 / +2,0 pp`), fica próxima da tolerância.
   - **Sugestão T:** elevar dano adiado Bronze/Prata/Ouro de **`13 / 18 / 26`** para **`15 / 21 / 29`** (ou manter dano e conceder `2 / 3 / 4` de Guarda própria na marcação), preservando o atraso de 1 turno e a ausência de Chamuscar em relação a `Golpe de Forja`.
2. **`cruz_do_amanhecer`** (`FALHA` em `chefe/nov+nov`: `+17,92 pp [+15,92; +19,83]` e `solo nov(R)+bot(I)`: `+4,88 pp`; uso `nov+nov` `11,08×` maior que `Clamor da Forja`):
   - **Diagnóstico:** o perfil `NOVATO` seleciona cartas com `baseDamage > 0` como ataque prioritário, jogando `Cruz do Amanhecer` (`4/5/7`) no lugar de ataques reais e desperdiçando dano/postura. Em `bot+bot`, fica bem equilibrada (`-0,21 t` a `-0,06 t`).
   - **Sugestão T:** dupla frente — (a) no catálogo, elevar o dano direto Bronze/Prata/Ouro de **`4 / 5 / 7`** para **`6 / 8 / 10`** (mantendo bônus ao parceiro `3 / 5 / 7` inferior a `Clamor da Forja` `7 / 9 / 11`), e (b) no harness, revisar a heurística do `NOVATO` para Inspirações híbridas (análoga à **P20**).
3. **`guarda_larga`** (`FALHA` em `chefe/nov+nov`: `+22,63 pp [+20,79; +24,46]` e `solo bot(R)+nov(I)`: `+23,13 pp`):
   - **Diagnóstico:** `0%` de redução no Bronze e `15%/25%` sem ganho de Guarda tornam Rhen incapaz de absorver o dano de Provocar nas duas camadas com novato, aumentando as quedas de Rhen (`0,138 → 0,267`) e a perda de HP mesmo em `bot+bot` (`+5,03 pp` a `+8,1 pp`).
   - **Sugestão T:** elevar redução de dano Bronze/Prata/Ouro de **`0% / 15% / 25%`** para **`15% / 25% / 35%`** (ou conceder **`4 / 6 / 8` de Guarda própria** com `10% / 20% / 30%` de redução), mantendo o teto defensivo abaixo de `Muralha Rubra` (`0%/25%/35%` + `5/6/8` Guarda, que continua vencendo em redução/Guarda combinada enquanto `Guarda Larga` troca Guarda por contra-ataque `8/12/18`).
4. **`corte_do_ogro`** (`FALHA` em `chefe/nov+nov`: `+16,29 pp [+14,33; +18,29]`; `elite/nov+nov`: `+0,44 t`):
   - **Diagnóstico:** em Bronze (`7`) e Prata (`13`), causa bem menos dano que `Golpe de Forja` (`12 / 16`) sem oferecer Sincronia nem ganho equivalente contra inimigos com pouca ou zero Guarda. Em Ouro (`27`), vira forte demais apenas quando promovida tarde.
   - **Sugestão T:** aproximar Bronze/Prata para **`9 / 15 / 24`** ou **`8 / 15 / 26`** (mantendo remoção de Guarda antes do golpe em todos os ranks e ausência de Sincronia frente a `Golpe de Forja` `12/16/24` + Sincronia `+4/+6`).
5. **`lamina_de_ferro_negro`** (`FALHA` em `chefe/nov+nov`: `+4,25 pp [+3,17; +5,38]`; **PASSA em D1-C, D1-C2, D1-D e D1-E** e passa no critério `(3)` `≤ 5 pp`):
   - **Diagnóstico:** é a falha mais branda entre as fracas (`+4,25 pp`, solo `+0,6 / +2,5 pp`, turnos `≤ +0,16 t`). Faltou apenas `~1,3 pp` para entrar em `±3,0 pp`.
   - **Sugestão T:** elevar Guarda própria Bronze/Prata/Ouro de **`4 / 9 / 12`** para **`6 / 10 / 13`** (ou `10%` de redução já na Prata mantendo `4 / 9 / 12`), empurrando `chefe/nov+nov` confortavelmente abaixo de `+3,0 pp` sem ultrapassar `Muralha Rubra`.
6. **`nevasca_de_diamantes`** (`FALHA` por excesso de força em `chefe/nov+nov`: **`-13,38 pp [-15,17; -11,63]`**):
   - **Diagnóstico:** o dano em área consistente somado a Congelar na Prata e Congelar + Estilhaçar no Ouro resolve lutas com múltiplos alvos e reduz drasticamente as mortes de `nov+nov` contra Kael/adds, superando `Agulha de Cristal` nessa dupla (apesar de equilibrada no solo `-1,6 / -1,8 pp` e `+0,30 t` no `bot+bot`).
   - **Sugestão T:** reduzir dano principal+secundário de **`5+4 / 7+6 / 9+8`** para **`4+3 / 6+4 / 8+6`** ou retirar `Estilhaçar` do rank Ouro, preservando o AoE + Congelar sem dominar o single-target `Agulha de Cristal` (`8 / 11 / 15` + Sincronia Prata + Congelar/Estilhaçar Ouro).
7. **`relicario_de_cristal`** (`FALHA` por excesso de força em `chefe/nov+nov`: **`-8,42 pp [-10,21; -6,67]`**, enquanto no solo `nov(R)+bot(I)` piora `+4,17 pp`):
   - **Diagnóstico:** no `nov+nov`, `10 / 14 / 18` de Guarda aliada compensa com folga a falta de Reflexão em B/P e supera `Véu Espelhado` (`8 / 12 / 12 dupla`). Já quando o bot joga o Relicário para proteger o Rhen novato (`nov(R)+bot(I)`), perde proteção contra efeitos negativos na Ouro (`+4,17 pp`).
   - **Sugestão T:** reduzir Guarda aliada Bronze/Prata/Ouro de **`10 / 14 / 18`** para **`9 / 12 / 16`**, estreitando a margem sobre `Véu Espelhado` (`8 / 12`) sem perder vantagem de Guarda em alvo único.
8. **`dragao_do_crepusculo`** (`FALHA` em `chefe/nov+nov`: `+15,92 pp [+14,00; +17,83]` e `solo nov(R)+bot(I)`: `+6,63 pp`; `15,4%` de marcas perdidas):
   - **Diagnóstico:** em comparação a `Agulha de Cristal` (`8 / 11 / 15`), a ausência de dano imediato no turno e de `Congelar` no Ouro pune fortemente o `nov+nov` e deixa `15,4%` das marcas sem detonar.
   - **Sugestão T:** elevar dano adiado Bronze/Prata/Ouro de **`10 / 14 / 20`** para **`12 / 17 / 23`** (e manter Estilhaçar em Prata/Ouro), compensando o turno de espera sem conceder Congelar nem dano imediato.
9. **`guardiao_rubi`** (`FALHA` por excesso de força por pouco em `chefe/nov+nov`: **`-3,92 pp [-5,67; -2,25]`**; **PASSA em D1-B, D1-C e D1-E** e `(3)` `≤ 5 pp`, mas `solo nov(R)+bot(I)` `+5,92 pp`):
   - **Diagnóstico:** por apenas `0,92 pp` ultrapassa o teto de `−3,0 pp` em `chefe/nov+nov` (além de ser frágil com IC cruzando `−3,0 pp`). A reflexão combinada com Guarda desde o Bronze protege bem duplas descoordenadas, mas em `nov(R)+bot(I)` perde a Guarda coletiva/anulação do Ouro de `Véu Espelhado`.
   - **Sugestão T:** ajuste fino na reflexão B/P/O de **`3 / 5 / 7`** para **`2 / 4 / 6`** (ou Guarda **`5 / 8 / 11`** mantendo reflexão `3 / 5 / 7`).
10. **`transmutacao_de_batalha`** (`FALHA` severa em todos os critérios: **`+0,675 t [+0,631; +0,717]` em `chefe/bot+bot`**, `+25,96 pp` em `chefe/nov+nov` e `+8,46 pp` em `nov(R)+bot(I)`):
    - **Diagnóstico:** é a **única técnica das 18 que reprova em `bot+bot`**, somando `+0,68` turno contra Kael. Os valores AoE (`4 / 6 / 9` em todos os inimigos, sem Sincronia/Congelar/Estilhaçar) ficam fracos no boss single-target frente a `Agulha de Cristal` (`8 / 11 / 15` + Sincronia + Congelar/Estilhaçar).
    - **Sugestão T:** elevar dano AoE Bronze/Prata/Ouro de **`4 / 6 / 9`** para **`6 / 9 / 13`** (mantendo remoção de Guarda em Prata/Ouro e ausência de Congelar/Estilhaçar/Sincronia), reduzindo o atraso contra Kael para `≤ 0,5 t`.
11. **`muralha_alquimica`** (`FALHA` por excesso de força em `chefe/nov+nov`: **`-7,58 pp [-9,25; -5,96]`**):
    - **Diagnóstico:** `5 / 7 / 12` de Guarda **para os dois heróis** + anulação de efeito negativo desde a Prata equivale a `10 / 14 / 24` de Guarda total na mesa — muito acima de `Véu Espelhado` (`8` alvo / `12` alvo + Refl 4 / `12` dupla + Anula) sempre que os inimigos atacam ambos os heróis.
    - **Sugestão T:** reduzir Guarda coletiva Bronze/Prata/Ouro de **`5 / 7 / 12`** para **`4 / 6 / 10`** (ou `4 / 6 / 11` com anulação apenas no Ouro), preservando a proteção coletiva sem dominar `Véu Espelhado` no Kael.

---

## 5. Impacto na trava de venda (`SidegradeSaleGateTest`)

- Com os dados desta medição, [SidegradeVerdicts.kt](../../android/core/src/test/kotlin/br/com/ressonancia/core/shop/SidegradeVerdicts.kt) registra os 18 pares `tecnicasJ4` com veredito D1-A, data `2026-11-24`, referência a este documento, ruleset `5.0-J.4` e `numbersDigest(..., RulesetCatalogue.rulesetJ4)`.
- Apenas as **7 técnicas aprovadas** passam a integrar `rulesetJ4.collectibleAbilities` (`onSale = true`, `40 ◆` / `20 ◆` na 1ª compra); as **11 técnicas reprovadas** permanecem em `rulesetJ4.unsoldAbilities` (`onSale = false`), impedidas de venda pela trava `SidegradeSaleGateTest`. Todas as 18 seguem acessíveis em memória por empréstimo temporário nas jornadas `5.0-J.4` no Teste Fechado #1.

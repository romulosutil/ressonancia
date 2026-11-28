# Ruleset 5.0-T.3-cand4 — candidato "T3V4" (medição)

27/10/2026. Quarta iteração do T.3 sobre o APK 0.2.4 (ruleset 5.0-T.2). O candidato **5.0-T.3-cand4** (rótulo de harness `T3V4`) é o v3 (`docs/ruleset-5.0-T.3-cand3.md`) com as duas decisões do autor abaixo. **Ele não é suportado, não é o default e nenhum caminho do app ou do servidor o escolhe.** T.1, T.2, v1, v2 e v3 continuam como foram medidos; os CSV de T.2 e T3V3 desta rodada saíram **byte a byte idênticos** aos da rodada de 1.200 seeds anterior (`m4`), o que prova o pareamento.

Os jogadores são **perfis simulados em JVM** (`bot`, `nov`, `coop`, `ego`, `caut` e as ablações `coopnb`, `coopne`, `coopni`). **Nada disso substitui partida humana nem teste em aparelho.** Nada foi jogado em telefone.

**Resultado em uma linha:** com 1.200 seeds, régua revisada, o T3V4 **passa a P6 revisada com 18 de 23 metas e G1–G6 válidas** (exigido 17; o T3V3 tem 17, o T.2 tem 7). F4 volta à faixa com folga (+13,4) e C1 sai do fio (−0,557 [−0,584; −0,531]). O preço está no novato: A1 sobe de 9,69% para **13,46%** (faixa 2–8%), e com ruído de 20% o nov+nov perde **22,2%** das lutas de Kael e fica Caído em 31,0%.

## 1. O que é o candidato

Registro `RulesetCatalogue.rulesetT3Cand4` (`rulesetT3Cand3.copy(...)`), versão `5.0-T.3-cand4`, conteúdo `0.3.0-cand4`, só em `candidateRulesets` (agora v1, v2, v3 e v4). `supportedRulesets` (T.1, T.2) e `defaultRuleset` (T.2) intocados.

| Item | Campo | v3 | **v4** |
|---|---|---:|---:|
| Carga de abertura de Kael, rota rastros | `kaelOpeningChargeRastros` | 2 | **3** |
| Carga de abertura de Kael, rota vila | `kaelOpeningChargeVila` | 0 | 0 |
| Ressonância Dupla, dano fixo | `resonanceFixedDamage` | 130 | **140** |
| Resto | Kael 570/285, Eco-Lobo 70, sem Ímpeto, Investida base, Elo +8/Prata promove, Kael ×1,75, Fúria no T8, Resistência T+3, Descansar +1 Centelha, cura da Ponte 10 com bônus 4, `retryVariesSeed` | | **igual ao v3** (o teste compara os dois campo a campo) |

### Efeito concreto da Carga 3 no motor (lido em `GameEngine.setupCombat`, `EnemyRules`, `AdventureEngine.kaelOpeningFor`)

- **Não há teto ultrapassado.** `setupCombat` faz `bossOpeningCharge.coerceIn(0, 3)`; o fim de turno faz `minOf(3, carga + 1)`. Carga 3 é exatamente o teto, então nenhuma mudança de motor foi necessária nem feita.
- **O limiar do Especial é `charge >= 3`** em `EnemyRules.revealNextIntention`, e a primeira intenção é revelada dentro do `setupCombat`, **depois** de a Carga de abertura ser aplicada. Logo, com Carga 3 **o Juízo das Cinzas é anunciado já no turno 1 e executado no fim do turno 1** (se ninguém o cancelar), sem nenhum turno de aviso. Com Carga 2 (v3) o T1 é uma intenção normal e o Juízo é anunciado no **T2**; com Carga 0 (vila) no T4 em geral.
- Depois de executado, o Juízo zera a Carga e o fim de turno soma +1: com Carga 3 o Juízo volta a ser anunciado no T4, T7, ... (v3: T2, T5, ...), **salvo** quando Kael joga Carga Dobrada (+2 imediatos), que adianta o seguinte. O teste cobre as 40 primeiras seeds: o primeiro Juízo é sempre T1 (v4), T2 (v3) e T2–T4 (vila); e há seeds com a sequência exata 1, 4, 7.
- Dano do Juízo na Fase 1: `kaelJudgmentPrimaryDamage 32 + kaelJudgmentSecondaryDamage 14` (alvo de maior Vida e o outro herói), sem Fúria no T1. No T1 ainda não há Supremo (a Carga só cai por controle ou pelo Supremo da Ilsa), então **a única defesa no T1 é cancelar** (Congelar/Atordoar). Um Especial cancelado limita a Carga a 2, o que o traz de volta no turno seguinte (`+1`): é por isso que a sonda mostra mais Juízos anunciados e cancelados (seção 6).
- A Carga vem do helper único `kaelOpeningFor`, usado na primeira luta e em cada repetição (`retryCurrentCombatWithFullHp`). O teste novo confirma Carga 3 e intenção `kael_juizo` na 1ª luta e em três repetições, nas duas fogueiras; a vila fica em 0.
- **Texto do Portão:** a cena mostra "Kael abre o combate com Carga 3." vindo de `opening.bossCharge` (catálogo), nunca de número fixo. Testado: v4 rastros mostra 3, v4 vila não cita Carga, v3 continua mostrando 2. `CatalogueTextNumbersContractTest` já percorre `candidateRulesets` e passou. O texto de ajuda do Slot U cita "+140 de dano fixo" no v4 (130 no v3).

## 2. O que mudou no código (main/test/scripts)

- `core/src/main`: somente `RulesetCatalogue.kt` (registro `rulesetT3Cand4` e entrada em `candidateRulesets`). **Motor, `app/` e `server/` não mudaram; nenhum golden foi tocado.**
- Testes: `RulesetT3Cand4Test` (novo, 7 testes: só candidato; Carga 3/0 e 140; v4 = v3 campo a campo; ajuda da Ressonância; texto do Portão; abertura de Kael na 1ª luta e em cada repetição; primeiro Juízo no T1/T2/T2–T4; Juízo executado no T1 com a Carga voltando a 1). `RulesetT3Cand2Test` e `RulesetT3Cand3Test`: só a asserção das chaves de `candidateRulesets` (agora quatro). `CoopPlaytestHarness`: braços `T3V4` (o registrado, com a garantia `configFor(estado) == config`), `V4-onlyC3` (v3 + só Carga 3, Ressonância 130) e `V4-onlyR140` (v3 + só Ressonância 140, Carga 2; mesma config do `V3-R140`, que continua existindo). `CoopPlaytestHarnessTest`: smoke `harnessSmokeRunsTheCand4Arms`.
- Scripts: `metas.py` reconhece cura 10 nos braços `V4*`; novos `c1f4_detail.py` (C1, F4 e C3 sem arredondar, IC e por faixa de seeds) e `novato_detail.py` (A1, A2, A5, ruído, G1, A7 com Wilson).

## 3. Resultado: 23 metas, 1.200 seeds (17 pares × 2 rotas × 2 fogueiras = 67.200 aventuras por braço)

Fonte: seeds 1–1.200; ruído de 20% (seeds 1–1.200) para C3; sonda de pressão com 1.200 seeds (bot+bot). Wilson 95% para proporções; ±1,96·EP para médias pareadas. Tabela integral gerada por `metas.py`: `analises/auditoria-2026-10-27/t3v4-resultados/metas-seeds1200-T2-T3V3-T3V4-onlyC3-onlyR140.md`.

| Meta (faixa) | T.2 | T3V3 | **T3V4** | V4-onlyC3 | V4-onlyR140 |
|---|---|---|---|---|---|
| A1 nov+nov derrota na 1ª (2–8%) | 0,15% | 9,69% | **13,46%** [12,52; 14,45] ✗ | 13,46% ✗ | 9,69% ✗ |
| A3 competentes derrota na 1ª (≤0,3%) | 0% | 0% | **0,004%** (1 de 24.000) ✓ | 0,004% ✓ | 0% ✓ |
| A5 Caído em Kael, todos (1–4%) | 0,08% | 2,11% | **2,59%** [2,47; 2,71] ✓ | 2,59% ✓ | 2,11% ✓ |
| A6 Vida perdida de 140: bot / coop / ego / nov+nov | 27,6 / 38,3 / 21,4 / 64,6 | 46,7 / 53,8 / 36,3 / 91,0 | **50,3** / 55,6 / 40,3 / 94,9 ✗ | 50,4 / 56,4 / 40,4 / 94,9 ✗ | 46,6 / 53,0 / 36,3 / 91,0 ✗ |
| A7 arco não concluído (≤0,05%) | 0 | 0 | **2 de 67.200** (0,003%) ✓ | 2 ✓ | 0 ✓ |
| A8 Encontro (derrota e Caído 0; bot 6–9, nov 14–20) | 0/0; 5,4 / 12,9 ✗ | 0/0; 7,9 / 16,2 ✓ | 0/0; 7,9 / 16,2 ✓ | ✓ | ✓ |
| B1 Kael competentes mediana 6, p90 ≤8; nov+nov mediana ≤8 | 6 (7); 7 ✓ | 6 (7); 8 ✓ | 6 (7); 8 ✓ | ✓ | ✓ |
| B4 sonda: T4 sem dano (≤35%) | 55,0% ✗ | 16,8% ✓ | **13,3%** ✓ | 13,3% ✓ | 16,8% ✓ |
| B5 Kael cancelado, % dos turnos (≤31%) | 32,55% ✗ | 28,24% ✓ | 28,15% ✓ | 28,31% ✓ | 28,09% ✓ |
| B6 Vida perdida ego+ego − caut+caut (≥+18) | +8,6 ✗ | +14,0 ✗ | +15,0 ✗ | +15,0 ✗ | +14,1 ✗ |
| B7 Kael travado 3 turnos (0) | 0 ✓ | 0 ✓ | 0 ✓ | 0 ✓ | 0 ✓ |
| C1 coop+coop − ego+ego, Δ turnos (≤−0,50) | −0,30 ✗ | −0,503 ✓ | **−0,557** ±0,027 ✓ | −0,484 ✗ | −0,575 ✓ |
| C2 coop mais rápido / mais lento (≥50% / ≤15%) | 40,2 / 15,0% ✗ | 51,9 / 13,3% ✓ | 54,1 / 12,5% ✓ | 50,7 / 13,9% ✓ | 55,1 / 11,9% ✓ |
| C3 C1 com ruído 20% (≤−0,30) | −0,12 ✗ | −0,306 ✓ | **−0,372** ±0,034 ✓ | −0,301 ✓ | −0,373 ✓ |
| C4 coop − ego, Δ Vida perdida (≤+15) | +16,9 ✗ | +17,5 ✗ | **+15,2** ±0,7 ✗ | +16,0 ✗ | +16,7 ✗ |
| C6 sem Ponte − coop+coop, Δ turnos (≥0) | +0,30 ✓ | +0,25 ✓ | +0,31 ✓ | +0,24 ✓ | +0,32 ✓ |
| C7 Ressonância, parcela do dano: coop+coop / todos (≤25 / ≤12%) | 15,3 / 5,9 ✓ | 20,0 / 9,0 ✓ | 21,3 / 9,6 ✓ | 19,9 / 9,1 ✓ | 21,4 / 9,6 ✓ |
| D1 sonda: sem dano com inimigo agindo, vila / rastros / Kael (≤5 / 30 / 35%) | 3,3 / 41,0 / 37,3 ✗ | 7,6 / 25,7 / 31,4 ✗ | 7,6 / 25,7 / 30,2 ✗ | 7,6 / 25,7 / 30,5 ✗ | 7,6 / 25,7 / 31,1 ✗ |
| D2 sonda: dois lobos vivos e nenhum dano (0) | 0 ✓ | 0 ✓ | 0 (de 1.654 turnos) ✓ | 0 ✓ | 0 ✓ |
| F1 Ponte − Descansar, \|Δ\|≤0,12; cada ≥25% | −0,30 (37,7 / 12,2%) ✗ | +0,04 (27,0 / 30,8%) ✓ | +0,08 (26,1 / 32,7%) ✓ | +0,05 (26,6 / 31,1%) ✓ | +0,07 (26,5 / 32,4%) ✓ |
| F2 cura da Ponte cobre toda a perda do encontro (≤60%) | 95,2% ✗ | 47,9% ✓ | 47,9% ✓ | 47,9% ✓ | 47,9% ✓ |
| F3 derrotas em Kael, Descansar : Ponte (≤2 : 1) | 6 : 1 ✗ | 413 : 331 ✓ | 594 : 488 ✓ | 594 : 488 ✓ | 413 : 331 ✓ |
| F4 rastros − vila, Δ Vida perdida em Kael, bot+bot (6–15) | +0,0 ✗ | +5,92 ✗ | **+13,38** [12,15; 14,61] ✓ | +13,34 ✓ | +5,95 ✗ |
| **Metas dentro da faixa (de 23, exigido 17)** | **7** | **17** | **18** | **17** | **17** |
| Guardas G1–G6 | G6 falha | todas | todas | todas | todas |

As seis retiradas da régua revisada (A2, A4, B2, B3, D3, D4) continuam fora da faixa em todos os braços, como no v3 (A2: nov+coop 3,92% / nov+bot 1,85% / caut+nov 0,21% no T3V4).

### Guardas

| Guarda | T3V3 | **T3V4** |
|---|---|---|
| G1 competentes: derrota ≤0,3% | ok: 0 em 24.000 | **ok**: 1 em 24.000 na 1ª (coop+bot, seed 262, rastros/descansar), 1 em qualquer tentativa. É a primeira derrota de competentes em qualquer braço do T.3. |
| G2 nenhuma luta no teto; Kael travado 3 turnos | ok | ok: 0 e 0 |
| G3 Kael competente: mediana 6, p90 ≤8 | ok: 6 (7) | ok: 6 (7) |
| G4 Ressonância ≤25% no coop+coop; Supremo do Rhen do bot ≥75% | ok: 20,0%; 92,1% | ok: 21,3%; 92,15% |
| G5 `DuoPlaytestHarness` 0 violações em 800 seeds; digests T.1/T.2 idênticos | ok | **ok**: 0 violações; `:core:test` verde com os goldens inalterados (seção 8) |
| G6 Encontro: 0% de Caído e ≥70% em 3–4 turnos | ok: 73,5% | ok: 0% e 73,5% (o Encontro não depende de nenhuma das duas mudanças) |

## 4. C1 e F4 (e C3, C4) com margem

Sem arredondamento, com IC95 e nas duas metades das seeds (de `c1f4_detail.py`; tabela completa em `t3v4-resultados/c1-f4-c3-detalhe-seeds1200.md`). F4: diferença de médias rastros − vila em bot+bot, 1ª tentativa; pareada por (seed, fogueira) o erro é um pouco menor, o que não muda nenhum veredito.

| Braço | C1 1–1.200 (≤−0,50) | C1 seeds 1–600 | C1 seeds **601–1.200** | F4 1–1.200 (6–15) | F4 1–600 | F4 seeds **601–1.200** |
|---|---|---|---|---|---|---|
| T3V3 | −0,5027 ±0,0259 [−0,5286; −0,4768] | −0,5071 | **−0,4983 (fora)** | 5,9175 ±1,1555 [4,76; 7,07] (fora) | 6,3175 (dentro) | **5,5175 (fora)** |
| **T3V4** | **−0,5573 ±0,0265 [−0,5838; −0,5308]** | −0,5746 | **−0,5400 ±0,0376 [−0,5776; −0,5024] (dentro)** | **13,3817 ±1,2313 [12,15; 14,61]** | 13,1458 | **13,6175 ±1,7300 [11,89; 15,35] (dentro)** |
| V4-onlyC3 | −0,4844 ±0,0262 [−0,5106; −0,4582] (fora) | −0,4988 (fora) | −0,4700 (fora) | 13,3442 ±1,2279 (dentro) | 13,1442 | 13,5442 (dentro) |
| V4-onlyR140 | −0,5752 ±0,0262 [−0,6014; −0,5490] | −0,5837 | −0,5667 (dentro) | 5,9467 ±1,1587 (fora) | 6,3275 | 5,5658 (fora) |

- **C1 no T3V4 está dentro nas duas metades e o IC95 inteiro fica abaixo de −0,50** (limite superior −0,531; no T3V3 o IC cruzava o limite). A margem é de ~0,057 turno, cerca de duas vezes a meia-largura do IC95.
- **F4 no T3V4 está dentro nas duas metades**, a 7,4 pontos do limite inferior (6) e a 1,6 do superior (15); o IC95 superior (14,61) fica abaixo de 15, mas o valor está mais perto do teto que do piso. Não é meta de "mais é melhor": 15 é limite.
- **C3 (ruído 20%)**: −0,372 ±0,034 no T3V4; metade 601–1.200 sozinha −0,338 (dentro). O T3V3 estava no fio (−0,306; 601–1.200: −0,279, fora).
- **C4 (≤+15)** é a meta mais próxima de entrar: +15,2 ±0,7 no T3V4 (fora por 0,2), e **dentro** nas seeds 601–1.200 sozinhas (+14,86; 1–600: +15,55). A contagem 18 poderia ser 19 com outra amostra, e C1 e F4 não estão no fio. Isso é tudo que a amostra dá; não há terceira rodada independente.

## 5. O novato e os extremos (A1, A2, A5, ruído, dupla local)

De `novato_detail.py` (`t3v4-resultados/novato-e-extremos-seeds1200.md`), Wilson 95%.

| | T.2 | T3V3 | **T3V4** | onlyC3 | onlyR140 |
|---|---|---|---|---|---|
| A1 nov+nov derrota na 1ª | 0,15% | 9,69% [8,88; 10,56] (601–1.200: 9,08%) | **13,46% [12,52; 14,45]** (1–600: 13,00%; 601–1.200: 13,92%) | 13,46% | 9,69% |
| nov+nov Caído na 1ª | 0,81% | 16,71% | **20,85%** | 20,85% | 16,71% |
| A2 nov+coop / nov+bot / caut+nov | 0 / 0 / 0 | 3,04 / 1,31 / 0,06% | **3,92 / 1,85 / 0,21%** | = T3V4 | = T3V3 |
| A5 Caído, todos | 0,08% | 2,11% | **2,59%** (competentes 0,05%) | 2,59% | 2,11% |
| nov+nov: tentativas médias em Kael | 1,001 | 1,109 | **1,160** | 1,160 | 1,109 |
| **Ruído 20%**: nov+nov derrota na 1ª | 0,77% | 17,56% | **22,21% [21,05; 23,41]** | 22,21% | 17,56% |
| Ruído 20%: nov+nov Caído | 2,38% | 26,69% | **31,00%** | 31,00% | 26,69% |
| Ruído 20%: competentes derrota na 1ª | 0 | 1 de 24.000 | **9 de 24.000 (0,04%)** | 9 | 1 |
| Ruído 20%: arcos não concluídos | 0 | 8 de 67.200 (0,012%) | **18 de 67.200 (0,027%)** | 18 | 8 |

- Toda a piora do novato vem da **Carga 3**: `V4-onlyC3` é idêntico ao T3V4 em A1, A2, A5, Caído e ruído; `V4-onlyR140` é idêntico ao T3V3. O novato quase não chega à Ressonância (E1: Supremo do Rhen do nov+nov em ~41%), então 140 não o toca.
- A1 (2–8%) **falha nos dois lados da decisão** (9,69% e 13,46%); a diferença é de 3,8 pontos, mas na contagem de metas não custa nada, porque A1 já falhava.
- A7 (≤0,05%) ainda vale (2 de 67.200, ambos nov+nov em rastros, com as 4 tentativas de Kael esgotadas); sob ruído 20% fica em 0,027%, a pouco mais da metade do limite.
- **Dupla local** (`DuoPlaytestHarness`, 800 seeds, mesmas seeds): **0 violações**. Aventuras derrotadas: T.2 **84**, v3 **208**, **v4 220**; derrotas de combate: T.2 347, v3 716, **v4 745**. Todas as derrotas continuam nos pares com um jogador aleatório. O v4 tem +5,8% de aventuras derrotadas e +4,1% de derrotas de combate sobre o v3, na mesma direção do A1, e 2,6 vezes as do T.2. Tabela: `t3v4-resultados/duo-5.0-T.3-cand4-800seeds.md`.

## 6. Sonda de pressão (1.200 seeds, bot+bot, 4.800 lutas de Kael) e efeitos dos Juízos

| | T.2 | T3V3 | **T3V4** | onlyC3 | onlyR140 |
|---|---|---|---|---|---|
| Juízo anunciado / executado / cancelado | 7.674 / 3.934 / 2.956 | 8.300 / 5.190 / 2.111 | **9.527 / 5.897 / 2.776** | 9.539 / 5.897 / 2.822 | 8.289 / 5.190 / 2.049 |
| Juízos executados por luta | 0,82 | 1,08 | **1,23** | 1,23 | 1,08 |
| B4 T4 sem dano | 55,0% | 16,8% | **13,3%** | 13,3% | 16,8% |
| D1 Kael | 37,3% | 31,4% | **30,2%** | 30,5% | 31,1% |

A Carga 3 acrescenta ~0,15 Juízo executado por luta (1 a cada ~7 lutas, o do T1), e é isso que explica os +3,6 em A6 do bot (46,7 → 50,3), a queda de B4 e a piora do novato.

## 7. Efeito isolado de cada mudança

- **Carga 3 nos rastros** (V4-onlyC3 contra T3V3): F4 +5,9 → **+13,3** (entra na faixa), A6 bot 46,7 → 50,4, A1 9,7% → 13,5%, A5 2,1% → 2,6%, C4 +17,5 → +16,0 (melhora), B4 16,8% → 13,3%; **C1 −0,503 → −0,484 (sai da faixa)** e C3 −0,306 → −0,301 (no limite); a primeira derrota de um par competente e 2 arcos sem fim. Contagem 17 (ganha F4, perde C1).
- **Ressonância 140** (V4-onlyR140 contra T3V3): C1 −0,503 → **−0,575**, C2 51,9 → 55,1%, C3 −0,306 → −0,373, C4 +17,5 → +16,7, C7 20,0 → 21,4% (≤25%); **nada muda no novato** (A1, A5 idênticos) e F4 fica em +5,9. Contagem 17 (C1 e C3 ganham folga; F4 continua fora).
- **Juntas**: os efeitos somam quase linearmente (C1 ≈ −0,503 −0,072 +0,019 = −0,557 medido −0,557). Cada metade sozinha dá 17; a conjunção dá 18 porque uma segura C1 e a outra traz F4.

## 8. Decisão (P6 revisada)

**Regra:** passa se G1–G6 valem **e** ≥17 de 23 metas estão dentro. **O T3V4 passa**: 18 de 23, G1–G6 válidas, 0 violações na dupla local, portão verde e goldens inalterados. Margem: **uma meta** acima do exigido, com C1 e F4 firmes nas duas metades das seeds (o T3V3, medido do mesmo jeito, tinha 17 sem margem e C1/F4 no fio). Na régua antiga seriam 18 de 29 (<21), então a passagem continua dependendo de a régua revisada ser aceita. O T3V4 segue **só como candidato**: não é default nem suportado.

## 9. Recomendação ao autor

Tudo abaixo vem das medições acima; o que for hipótese está marcado **(H)**.

1. **O T3V4 resolve a pergunta que ficou aberta no v3** (a folga de C1/F4 em 1.200 seeds): com Carga 3 e Ressonância 140, 18 de 23 com C1 e F4 estáveis. Em simulação, é o melhor candidato até aqui.
2. **O preço é do novato e é todo da Carga 3**: A1 13,5% (era 9,7%), 22,2% de derrotas e 31% de Caído sob ruído de 20%, +5,8% de aventuras derrotadas na dupla local, e um Juízo anunciado já no T1 que só se evita cancelando. **(H)** Para uma pessoa real isso pode ser mais duro que os números mostram (o `nov` é uma caricatura): um Juízo no turno 1, sem aviso prévio, é a parte mais provável de ser percebida como injusta. Não foi medido com pessoas.
3. **A Ressonância 140 é "grátis" para o novato** (A1/A5 idênticos) e melhora C1, C2, C3 e C4. **(H)** Se a dificuldade do novato preocupar mais que F4, a alternativa mais barata é `V4-onlyR140` (17 de 23; C1 −0,575, C3 −0,373, A1 9,7%, F4 +5,9 fora). Ela passa a P6 revisada **sem folga** (17, como o T3V3 pedia), com C1/C3 firmes; só F4 fica de fora.
4. **(H)** F4 só entrou à custa da Carga 3 em 1.200 seeds. Se o autor quiser F4 sem o Juízo no T1, seria preciso outro botão de pressão nos rastros (nenhum foi medido nesta rodada, por pedido de só medir); fica para decisão do autor.
5. **(H)** Antes de promover qualquer coisa, jogar com 2–4 duplas reais, com um Juízo no T1 na rota dos rastros contra o mesmo ruleset sem ele (`V4-onlyR140`). A pergunta que a simulação não responde é se um Juízo anunciado no T1 é lido como desafio ou como armadilha.
6. Itens do v3 que continuam valendo: Eco-Lobo 70, Elo +8, Kael 570/285, R1, Descansar com 1 Centelha e cura 10, Fúria no T8. O ponto de `kaelPhase2ThresholdHp` (dois números que só concordam por convenção) segue como mudança de `main` a decidir.

## 10. Como reproduzir

Ambiente (bash, a partir da raiz):

```bash
T=$PWD/.tooling; export JAVA_HOME="$T/jdk-21.0.12.1+1" PATH="$T/jdk-21.0.12.1+1/bin:$PATH" ANDROID_HOME="$T/android-sdk" ANDROID_USER_HOME="$T/android-user" GRADLE_USER_HOME="$T/gradle-user"; cd android
```

Portão e dupla local:

```bash
BOT_DIGEST_SEEDS=200 BEHAVIOR_DIGEST_SEEDS=200 ./gradlew --offline cleanTest :core:test :server:test :app:testDebugUnitTest
PT2_SEEDS=800 PT2_RULESET=5.0-T.3-cand4 PT2_LABEL=t3cand4 ./gradlew --offline :core:test --tests '*DuoPlaytestHarnessTest*' --rerun   # core/build/reports/pt2/summary-1-800.md
```

Medição (17 pares; tudo a partir de `android/`):

```bash
PAIRS="bot+bot,nov+nov,nov+bot,bot+nov,coop+coop,ego+ego,coop+ego,ego+coop,caut+caut,coop+bot,bot+coop,nov+coop,caut+nov,ego+bot,coopnb+coopnb,coopne+coopne,coopni+coopni"
ARMS=T2,T3V3,T3V4,V4-onlyC3,V4-onlyR140
./gradlew --offline :core:pt3Playtest -Ppt3Out=build/reports/pt3/m5/s1200 -Ppt3Variants=$ARMS -Ppt3Seeds=1200 -Ppt3Pairs=$PAIRS
./gradlew --offline :core:pt3Playtest -Ppt3Out=build/reports/pt3/m5/noise1200 -Ppt3Variants=$ARMS -Ppt3Seeds=1200 -Ppt3Pairs=$PAIRS -Ppt3Noise=0.2
for L in T2 T3V3 T3V4 V4-onlyC3 V4-onlyR140; do   # um rótulo por execução; copiar probe_<rótulo>.json para build/reports/pt3/m5/probes
  ENEMY_PRESSURE_PROBE=1 ENEMY_PRESSURE_SEEDS=1200 ENEMY_PRESSURE_RULESETS=$L ./gradlew --offline :core:test --tests '*EnemyPressureProbeTest*' --rerun
done
R=core/build/reports/pt3/m5
python -I -X utf8 ../scripts/playtest/metas.py $R/s1200 $ARMS --noise-dir $R/noise1200 --probe $R/probes --baseline T2 --regua revisada
python -I -X utf8 ../scripts/playtest/c1f4_detail.py $R/s1200 $ARMS --noise-dir $R/noise1200
python -I -X utf8 ../scripts/playtest/novato_detail.py $R/s1200 $ARMS --noise-dir $R/noise1200
```

(A sonda reconhece os rótulos novos porque `EnemyPressureProbeTest` procura primeiro em `CoopPlaytestHarness.allVariants`; nenhum código da sonda mudou.) Saídas desta rodada (tabelas, sem CSV): `analises/auditoria-2026-10-27/t3v4-resultados/` (inclui `sondas/probe_*.json`).

## 11. O que foi e o que não foi verificado

- **Compilado e testado em JVM:** `BOT_DIGEST_SEEDS=200 BEHAVIOR_DIGEST_SEEDS=200 ./gradlew --offline cleanTest :core:test :server:test :app:testDebugUnitTest`: **core 219 testes (2 ignorados, os mesmos de antes), server 43, app 125; 0 falhas** (core 211 → 219: +7 de `RulesetT3Cand4Test`, +1 smoke do harness). Uma primeira execução do portão falhou em dois testes meus (`RulesetT3Cand4Test`: a Ressonância do T.1 é 50, não 100; e a suposição de que o Juízo da vila volta a cada 3 turnos, que a Carga Dobrada de Kael quebra). Os dois foram corrigidos no teste, sem tocar em `main`, e o portão inteiro foi rodado de novo, verde, antes de qualquer medição. Depois disso só `scripts/playtest/` mudou. Goldens de `core/src/test/resources/digests` não foram tocados.
- **Dupla local:** 800 seeds, 0 violações (seção 5).
- **Medido:** T.2, T3V3, T3V4, V4-onlyC3 e V4-onlyR140 com 1.200 seeds (67.200 aventuras por braço), ruído de 20% (1.200 seeds) e sonda de 1.200 seeds. T.2 e T3V3 saíram idênticos (CSV de combates e aventuras, com e sem ruído, e sondas) aos da rodada `m4`.
- **Não medido, de propósito:** escada; os demais braços V3 com 1.200 seeds; qualquer valor marcado **(H)**; combinações de Carga/dano do Juízo.
- **Não feito:** nada foi jogado em aparelho nem por pessoas; nenhum golden novo; GDD, README, registro de validação e `defaultRuleset` intactos; `app/`, `server/` não foram alterados; nenhum worktree ou branch criado.
- **Cuidados de leitura:** a régua foi revisada depois dos dados do v1/v2; 1.200 seeds estendem as 600 (não são amostra independente) e as duas metades de 600 seeds são subamostras da mesma rodada; a contagem 18 depende de C4 estar a 0,2 do limite e dentro só em metade da amostra; o "Juízo no T1" é efeito de motor lido no código e confirmado por teste, mas a leitura de justiça para uma pessoa não foi medida; a coluna "sonda" é bot+bot.

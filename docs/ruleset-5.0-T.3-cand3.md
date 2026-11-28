# Ruleset 5.0-T.3-cand3 — candidato "T3V3" (medição)

27/10/2026. Terceira iteração do T.3 sobre o APK 0.2.4 (ruleset 5.0-T.2). O candidato **5.0-T.3-cand3** (rótulo de harness `T3V3`) é o v2 (`docs/ruleset-5.0-T.3-cand2.md`) com as quatro decisões do autor abaixo. **Ele não é suportado, não é o default e nenhum caminho do app ou do servidor o escolhe.** T.1, T.2, v1 e v2 continuam como foram medidos; os digests ficaram idênticos.

Os jogadores são **perfis simulados em JVM** (`bot`, `nov`, `coop`, `ego`, `caut` e as ablações `coopnb`, `coopne`, `coopni`). **Nada disso substitui partida humana nem teste em aparelho.** Nada foi jogado em telefone.

**Resultado em uma linha:** o T3V3 **passa na regra P6 revisada**: **G1–G6 valem e 18 de 23 metas dentro da faixa** (exigido 17; o v2 teve 14, o T.2 teve 7). Na régua antiga seriam **18 de 29** (exigido 21), portanto **não passaria na antiga**: a passagem depende de a régua revisada ser aceita, e a margem é de **uma meta** (C1 em −0,51 e F4 em +6,3 estão a menos de 0,3 do limite). Falham no T3V3: A1 (10,3%, acima do máximo de 8%), A6 (bot+bot 46,9 > 45), B6, C4 e D1. Detalhes nas seções 4 a 9.

## 1. O que é o candidato

Registro `RulesetCatalogue.rulesetT3Cand3` (`rulesetT3Cand2.copy(...)`), versão `5.0-T.3-cand3`, conteúdo `0.3.0-cand3`, só em `candidateRulesets` (agora com v1, v2 e v3). `supportedRulesets` (T.1, T.2) e `defaultRuleset` (T.2) intocados.

| Item | Campo | T.2 | v2 | **v3** |
|---|---|---:|---:|---:|
| Eco-Lobo | `ecoLoboMaxHp` | 55 | 65 | **70** |
| Kael, Vida | `kaelMaxHp` | 540 | 540 | **570** (+5,6%) |
| Kael, Fase 2 | `kaelPhase2ThresholdHp` | 270 | 270 | **285** (explícito) |
| E1 Ímpeto do Rhen | `rhenImpetoMode` | OFF | a cada 2 turnos | **OFF** |
| E3 Investida | override de `INVESTIDA_RUBRA` | — | remove a Guarda antes do golpe | **removido** (carta-base) |
| E2 Elo | override de `ELO_INSPIRACAO` | base | Bronze +8; Prata promove qualquer não-Ouro | **igual ao v2** (mesma instância) |
| Resto | Kael ×1,75 nos números de intenção, Fúria no T8, Ressonância 130, Resistência T+3, alvos padrão, Carga 2 nos rastros e 0 na vila, Descansar +1 Centelha, cura da Ponte 10 com bônus 4, `retryVariesSeed = true` | | | **igual ao v2** |

Pontos verificados no código:

- **`kaelPhase2ThresholdHp` tem de ser explícito.** O default é `kaelMaxHp / 2` calculado na construção; `copy(kaelMaxHp = 570)` mantém 270 (o teste prova). No v3 está fixado em 285.
- **O motor não lê esse campo para decidir a Fase 2.** `EnemyCombatState.isPhase2` usa `maxHp / 2`; `kaelPhase2ThresholdHp` só alimenta o texto da cena ("Fase 2 aos N") e o campo do evento `BossPhase2Entered`. Com 570 os dois coincidem (285). Consequência: um braço "Kael 570 com limiar 270" não muda o jogo (seção 6). Nenhum texto, cena ou teste usa a Vida de Kael por número literal fora do catálogo; `CatalogueTextNumbersContractTest` já percorre os candidatos.

## 2. O que mudou no harness e nos scripts (somente teste)

- `CoopPlaytestHarness.kt`: oito braços novos, nenhum removido: `T3V3` (o registrado, com a mesma garantia `configFor(estado) == config` do T3V2), `V3-K567` (Kael 567, limiar 283), `V3-K583` (Kael 583, limiar 291), `V3-th270` (Kael 570 com limiar 270), `V3-L65` (Eco-Lobo 65), `V3-noE2` (Elo original), `V3-R140` (Ressonância 140), `V3-F7` (Fúria no T7). A trava "candidatos não suportados" passou a cobrir as três versões.
- `scripts/playtest/metas.py`: opção **`--regua antiga|revisada`**. `antiga` (padrão) conta 29 metas e exige 21; `revisada` conta 23 e exige 17, marca as seis retiradas como "(fora)" e as mantém na tabela como informação; imprime sempre as duas contagens, a lista das retiradas que ficaram dentro e uma linha de P6 (G5 é conferido à parte). `heal_of` reconhece os braços `V3*` (cura da Ponte 10, usada em F2).
- Testes novos: `RulesetT3Cand3Test` (8) e o smoke `harnessSmokeRunsTheCand3Arms` (1). `RulesetT3Cand2Test` só mudou a asserção das chaves de `candidateRulesets` (agora três).

## 3. A régua revisada (decisão do autor)

Saíram da contagem **A2, A4, B2, B3, D3, D4**: não responderam a número em nenhum braço medido (v1, v2 e os braços do v2/v3). Elas continuam medidas e mostradas abaixo, sem contar. Ficam **23 metas**: A1, A3, A5, A6, A7, A8, B1, B4, B5, B6, B7, C1, C2, C3, C4, C6, C7, D1, D2, F1, F2, F3, F4. As faixas não mudaram.

**P6 revisada** (definida pelo orquestrador, mesma proporção 21/29 ≈ 72%): passa se **G1–G6 valem e ≥ 17 de 23 metas estão dentro**. E1–E3 e C5 seguem fora da contagem, como antes.

Aviso de leitura: a régua foi mudada **depois** de ver os dados do v1 e do v2. Isso é decisão do autor, não resultado. A contagem na régua antiga é reportada ao lado.

## 4. Resultado: T.2 × T3V2 × T3V3 nas 23 metas

Fonte: **seeds 1–600** (14 pares × 2 rotas × 2 fogueiras = 33.600 aventuras por braço; `coopnb/coopne/coopni` à parte, só para C6/E2/E3), ruído 20% (seeds 1–150) e sonda de pressão (400 seeds, bot+bot). Wilson 95% para proporções; ±1,96·EP para médias pareadas. T.2 e T3V2 foram rodados de novo e deram CSV idênticos aos arquivados do doc do v2 (`identity_check.py`: `identicas: True`).

| Meta (faixa) | T.2 | T3V2 | **T3V3** | Dentro? (T3V3) |
|---|---|---|---|---|
| A1 nov+nov derrota em Kael na 1ª (2–8%) | 0,08% | 3,88% | **10,29%** [9,14; 11,57] | não (acima) |
| A3 competentes, derrota na 1ª (≤0,3%) | 0% | 0% | **0%** [0; 0,03] | sim |
| A5 Caído em Kael, todos (1–4%) | 0,06% | 0,997% | **2,25%** [2,09; 2,41] | sim |
| A6 Vida perdida de 140: bot / coop / ego / nov+nov | 27,6 / 39,0 / 21,9 / 65,1 | 43,3 / 50,2 / 35,3 / 81,2 | **46,9** / 54,6 / 36,7 / 91,5 | não (bot 46,9 > 45) |
| A7 arco não concluído (≤0,05%) | 0 | 0 | **0** de 33.600 | sim |
| A8 Encontro: derrota e Caído 0; Vida perdida bot 6–9 / nov 14–20 | 0/0; 5,4 / 12,9 | 0/0; 6,5 / 15,5 | **0/0; 7,9 / 16,2** | sim |
| B1 Kael, competentes mediana 6, p90 ≤8; nov+nov mediana ≤8 | 6 (7); 7 | 5 (6); 7 | **6 (7); 8** | sim |
| B4 sonda: turnos T4 sem dano (≤35%) | 51,9% | 26,1% | **17,4%** | sim |
| B5 Kael cancelado, % dos turnos (≤31%) | 32,4% | 28,8% | **28,2%** | sim |
| B6 Vida perdida ego+ego − caut+caut (≥+18) | +8,9 | +15,4 | **+14,1** | não |
| B7 Kael travado 3 turnos seguidos (0) | 0 | 0 | **0** | sim |
| C1 coop+coop − ego+ego, Δ turnos (≤−0,50) | −0,31 | −0,26 | **−0,51 ±0,04** | sim (por 0,01) |
| C2 coop mais rápido / mais lento (≥50% / ≤15%) | 40,3 / 13,8% | 35,7 / 14,7% | **52,3 / 13,3%** | sim |
| C3 C1 com 20% de ruído (≤−0,30) | −0,14 | −0,22 | **−0,34 ±0,09** | sim |
| C4 coop − ego, Δ Vida perdida (≤+15) | +17,1 | +14,99 | **+17,9** | não |
| C6 sem Ponte (`coopnb`) − coop+coop, Δ turnos (≥0) | +0,29 | +0,03 | **+0,24 ±0,03** | sim |
| C7 Ressonância, parcela do dano: coop+coop / todos (≤25% / ≤12%) | 15,0 / 5,8% | 21,1 / 12,5% | **19,7 / 8,9%** | sim |
| D1 sonda: sem dano com inimigo agindo, vila / rastros / Kael (≤5 / 30 / 35%) | 3,2 / 41,5 / 36,1% | 5,3 / 37,9 / 29,5% | **7,0** / 25,5 / 30,7% | não (vila) |
| D2 sonda: dois lobos vivos e nenhum dano (0) | 0 | 0 | **0** (de 554 turnos) | sim (trivial) |
| F1 Ponte − Descansar, Δ turnos (\|Δ\|≤0,12; cada ≥25%) | −0,32 (38 / 12%) | +0,08 (21 / 29%) | **+0,03 ±0,01** (27 / 30%) | sim |
| F2 cura da Ponte cobre toda a perda do encontro (≤60%) | 95,5% | 54,3% | **47,8%** | sim |
| F3 derrotas em Kael, Descansar : Ponte (≤2 : 1) | 2 : 0 | 53 : 62 | **223 : 175** | sim |
| F4 rastros − vila, Δ Vida perdida em Kael, bot+bot (6–15) | +0,0 | +6,0 | **+6,3** | sim (por 0,3) |
| **Metas dentro da faixa, régua revisada (de 23)** | **7** | **14** | **18** | exigido 17 |
| Metas dentro da faixa, régua antiga (de 29) | 7 | 14 | 18 | exigido 21 |

**As seis retiradas (informação, não contam):**

| Meta | T.2 | T3V2 | T3V3 | Dentro? |
|---|---|---|---|---|
| A2 nov+coop / nov+bot / caut+nov (cada 0,3–3%) | 0 / 0 / 0 | 0,38 / 0,17 / 0,00% | 3,25 / 1,50 / 0,04% | não (nov+coop acima, caut+nov abaixo) |
| A4 egoístas, Caído na 1ª (≥0,5%) | 0% | 0,10% | 0,22% (derrota 0,01%) | não |
| B2 Fúria executada: todos 5–12%, competentes ≤1% | 0% | 0,34% | 2,82% (competentes 0,37%; pares lentos 7,5%) | não (abaixo) |
| B3 ≥2 intenções de Kael na Fase 2 (≥80%) | 12,9% | 6,5% | 14,2% | não |
| D3 parcela do dano bruto no Rhen, vila / rastros / Kael | 26,4 / 100 / 64,2% | 30,4 / 100 / 66,2% | 31,1 / 100 / 65,4% | não |
| D4 alvo principal repete (queda ≥10 pp) | 52,2% | 56,2% (−4,0 pp) | 57,3% (−5,0 pp) | não (piorou) |

Nenhuma das seis chegou à faixa em nenhum braço do v3 (150 seeds, matriz completa em `t3v3-resultados/metas-seeds150-todos-os-bracos.md`), o que sustenta a retirada. A2 chegou perto (nov+coop 3,25%), mas caut+nov continua em 0,04%.

Observações:

- **Duas metas no fio da navalha**: C1 (−0,51, faixa ≤−0,50, ±0,04) e F4 (+6,3, faixa ≥6). Se as duas caíssem, seriam 16 e o v3 não passaria. A5, C3, C2 e B1 têm folga razoável. Com 150 seeds o T3V3 também dá 18; `V3-K583` dá 17 por perder C1 (−0,50).
- **O risco migrou para os descuidados.** Perdas na 1ª em Kael do T3V3: nov+nov **10,29%** (v2 3,88%; T.2 0,08%), nov+coop 3,25%, nov+bot 1,50%; competentes e egoístas ≈0. Caído na 1ª do nov+nov: 17,8% (426 de 2.400 lutas; v2: 9,5%). Com 20% de ruído o nov+nov **perde 21,3% das lutas (128 de 600)** e fica Caído em 31,0% (v2: 8,2% e 14,8%; T.2: 0,8% e 1,7%); competentes 0 de 3.000; arcos sem fim 2 de 8.400 (0,024%, abaixo do limite de A7 de 0,05%). Esta é a fragilidade principal do v3 e a régua revisada não a enxerga (A1 e A2 são as metas de risco do novato).
- **Kael voltou a durar o que durava**: competentes, 1ª, média de turnos T.2 5,92; v2 5,31; **v3 5,81** (36,5% terminam em T5 ou antes; no v2 eram 70%). Mediana 6, p90 7.
- **A Ressonância voltou à faixa.** Sem o Ímpeto, o ego+ego usa a Ressonância em 28% das lutas (50% no v2; 22% no T.2) e o coop+coop em 92%; a vantagem de cooperar na Ressonância sobe para 64 pp (era 44). É o que devolve C1–C3 (explicação por sincronia dos Supremos: **(H)**, coerente com o V2-noE1 do v2, não isolada em braço novo).

### Guardas

| Guarda | T.2 | T3V2 | **T3V3** |
|---|---|---|---|
| G1 competentes: derrota ≤0,3% | ok (0) | ok | **ok**: 0% na 1ª, 0 derrotas em qualquer tentativa (n=12.000) |
| G2 nenhuma luta no teto de 40 turnos; Kael travado 3 turnos | ok | ok | **ok**: 0 e 0 |
| G3 Kael competente: mediana 6, p90 ≤8 | ok | **falha** (5) | **ok**: mediana 6, p90 7 |
| G4 Ressonância ≤25% do dano no coop+coop; Supremo do Rhen do bot em ≥75% | ok | ok | **ok**: 19,7%; 92,2% |
| G5 `DuoPlaytestHarness` 0 violações em 800 seeds; digests T.1/T.2 idênticos | — | ok | **ok**: 0 violações em 800 seeds; `:core:test` verde com os goldens inalterados (seção 11) |
| G6 Encontro: 0% de Caído e ≥70% em 3–4 turnos | falha (49,7%) | **falha** (63,9%) | **ok**: 0% de Caído, **73,3%** em 3–4 turnos |

## 5. E1–E3 e C5 (fora da contagem; 600 seeds)

| Meta | T.2 | T3V2 | **T3V3** |
|---|---|---|---|
| E1 Supremo do Rhen no nov+nov, Kael 1ª (55–80%; 1º U do bot ≥T4) | 23,5% | 83,9% | **40,0%** [38,1; 42,0]: abaixo da faixa; 1º U do bot+bot média T5,34, mínimo T4, antes do T4 em 0 de 2.213 |
| E2 Δ turnos `coopne` − coop (≥+0,15) | +0,04 | +0,21 | **+0,18 ±0,03** (sim) |
| E2 promoções inválidas por luta, coop+coop (≤0,5) | 0,96 | 0,66 | **0,69** (Kael 0,93): não; Prata→Ouro pelo Elo Prata 0,47 por luta |
| E3 Δ turnos `coopni` − coop (≥+0,10) ou Δ Vida (≥+3) | +0,80 / +20,2 | +0,76 / +22,6 | **+1,03 ±0,04 / +25,7 ±1,0** (sim; a ablação tira *toda* a Investida, igual ao T.2) |
| C5 coop+ego / ego+coop Δ turnos | +0,24 / +0,19 | +0,03 / +0,17 | **+0,23 / −0,01** |

O Ímpeto foi retirado por decisão do autor, então E1 não é mais objetivo do v3; o Supremo do Rhen do nov+nov (40%) está bem acima do T.2 (23,5%) só pelas outras mudanças. Investida e promoções inválidas: os mesmos comentários do v2 (a meta E3 como escrita é satisfeita até pelo T.2; promoções inválidas ≤0,5 precisam de aviso/prévia, não de número).

## 6. Efeito de cada braço V3 (150 seeds, 17 pares, ruído 20% e sonda de 400 seeds para todos)

Contagem "de 23 metas" com 150 seeds (as metas raras têm intervalos largos, então ±1–2). Tabela completa: `t3v3-resultados/bracos-ablacoes-seeds150.md` e `metas-seeds150-todos-os-bracos.md`.

| Braço | Metas (de 23) | Guardas violadas | Efeito medido (contra o T3V3) |
|---|---:|---|---|
| **T3V3** (150 seeds) | 18 | nenhuma | A1 8,67%, A5 2,07%, C1 −0,53, G6 75,8% |
| **V3-K567** (Kael 567, limiar 283) | 18 | nenhuma | Praticamente nada: A1 8,17%, A5 2,02%, C1 −0,54, F3 40:38. Meio ponto percentual de Vida está dentro do ruído. |
| **V3-K583** (Kael 583, limiar 291) | **17** | nenhuma | Perde C1 (−0,50, no limite); A1 10,33%, A5 2,38%, F1 −0,01, F3 55:43, B2 3,5%. Mais Vida torna o novato pior sem ganhar nada na régua. |
| **V3-th270** (Kael 570, limiar 270) | 18 | nenhuma | **Idêntico ao T3V3, CSV a CSV** (também com ruído): o motor decide a Fase 2 por `maxHp/2` e o campo é só de texto/evento. Não há como testar "limiar 270" sem mudar `main`. |
| **V3-L65** (Eco-Lobo 65) | 18 | **G6** | G6 cai de 75,8% para **69,6%** (<70); D1 vila 5,4% (melhora), rastros 38,1% (piora: falha a faixa de 30%); F2 52,4%. O Eco-Lobo 70 é o que sustenta G6. |
| **V3-noE2** (Elo original) | **15** | nenhuma | Perde C1 (−0,43), C2 (48,2%), C3 (−0,18) e F4 (+4,5); ganha A6; G6 sobe a 79,6%. O Elo +8 vale ~0,10 turno no coop+coop e é o que sustenta C1–C3 e F4. Promoções inválidas voltam a 1,01 por luta. |
| **V3-R140** (Ressonância 140) | 18 | nenhuma | C1 −0,61, C2 56,7%, C4 +16,6, C6 +0,28: melhora a cooperação sem mudar a contagem; C7 20,8% (ainda ≤25%). |
| **V3-F7** (Fúria no T7) | 18 | nenhuma | A1 13,67%, A5 3,02%, F3 108:54: pior para o novato. B2 10,8% no total, mas competentes 2,9% (a meta pede ≤1%). Não ajuda. |

## 7. Ruído, sonda de pressão, dupla local

- **Ruído 20%** (seeds 1–150, 8.400 aventuras): ver seção 4. C3 −0,34 ±0,09; nov+nov perde 21,3% das lutas e fica Caído em 31,0%; competentes 0 de 3.000; arcos sem fim 2 de 8.400.
- **Sonda** (400 seeds, bot+bot, 1.600 lutas de Kael): Juízo executado/cancelado T.2 51,9/38,7%, v2 62,7/24,8%, **v3 61,8/25,5%**; turnos de Kael sem dano 48,3% (v2 49,1%; T.2 53,5%), no T4 **17,4%** (T.2 51,9%; v2 26,1%); D1 vila 7,0%, rastros 25,5%, Kael 30,7%; D2 0 de 554; 1º Supremo do Rhen média T5,49; alvo principal repete 55,4% em Kael.
- **Dupla local** (`DuoPlaytestHarness`, 800 seeds, mesmas seeds): **0 violações** no v3. Aventuras derrotadas: T.2 **84**, v1 **216**, v2 **183**, **v3 208**; derrotas de combate: T.2 347, v1 745, v2 652, **v3 716**. Todas as 208 derrotas do v3 são de pares com um jogador aleatório (todos os pares sem `RANDOM` venceram 32 de 32). Contra o v2, o v3 tem **mais** derrotas (+14% de aventuras derrotadas, +10% de derrotas de combate), na mesma direção do A1 de 3,9% para 10,3%: o novato/aleatório sofre mais. Continua 2,5 vezes o T.2.

## 8. Escada

**Não houve escada.** O T3V3 passou na P6 revisada (a escada só era pedida se não passasse). A tabela da seção 6 indica o que seria o degrau natural se o autor quiser mais folga: `V3-R140` (C1 −0,61) ou `V3-K567` (A1 8,2%); nenhum muda a contagem em 150 seeds, e nenhum foi medido em 600.

## 9. Decisão (P6 revisada)

**Regra:** passa se todas as guardas G1–G6 valem **e** ≥17 de 23 metas estão dentro da faixa.

**O T3V3 passa**: 18 de 23 metas e G1–G6 válidas (0 violações na dupla local, goldens e portão verdes). Na régua antiga seriam 18 de 29 (<21), ou seja, a passagem é consequência da mudança de régua. O T3V3 continua **só como candidato**: não vira default nem suportado, e esta nota é um relatório para o autor.

## 10. Recomendação ao autor

Tudo abaixo vem das medições acima; o que for hipótese está marcado **(H)**.

1. **(H) Seguir com o T3V3 como candidato a ser jogado por pessoas** (teste com 2–4 duplas reais, com e sem ruído de "mão ruim"), em vez de mais iteração só de simulação. As cinco metas que falham (A1, A6, B6, C4, D1) são todas sobre dificuldade do novato e distribuição de Vida, justamente onde o perfil simulado `nov` é uma caricatura.
2. **O ponto fraco medido é o novato**: 10,3% de derrota na 1ª, 21,3% com ruído, e 31% de Caído. É o preço de Kael 570 com os números ×1,75 e o Elo +8. Se a derrota do novato for inaceitável, as alavancas medidas são pequenas (K567: −0,5 pp) ou custam outra coisa (sem Elo: perde C1–C3; Eco-Lobo 65: quebra G6; Fúria no T7: piora). **(H)** Um alívio que não passe por número (recuperação de Caído entre as tentativas, aviso de Juízo mais claro) provavelmente é o caminho; não foi medido.
3. **Manter Eco-Lobo 70, Elo +8 e Kael 570**: cada um é sustentado por uma medição (G6; C1–C3 e F4; G3).
4. **Decidir a régua antes de decidir o ruleset.** Com a régua antiga o v3 não passa (18/29), e C1 e F4 estão a menos de 0,3 do limite. **(H)** Antes de qualquer promoção, rodar C1/F4 em 1.200 seeds para ver se a folga de uma meta sobrevive (não medido).
5. **`kaelPhase2ThresholdHp` deveria ser derivado do motor ou o motor derivado do campo**; hoje são dois números que só concordam por convenção (o teste `kaelHas570Vida…` trava a concordância no v3). Mudança de `main`, não feita aqui.
6. Itens do v2 que continuam valendo: R1 (A7 = 0), Carga 2 nos rastros (F4 +6,3), Descansar com 1 Centelha e cura 10 (F2 48%, F1 +0,03), Fúria no T8.

## 11. Como reproduzir

Ambiente (bash, a partir da raiz):

```bash
T=$PWD/.tooling; export JAVA_HOME="$T/jdk-21.0.12.1+1" PATH="$T/jdk-21.0.12.1+1/bin:$PATH" ANDROID_HOME="$T/android-sdk" ANDROID_USER_HOME="$T/android-user" GRADLE_USER_HOME="$T/gradle-user"; cd android
```

Portão e dupla local:

```bash
BOT_DIGEST_SEEDS=200 BEHAVIOR_DIGEST_SEEDS=200 ./gradlew --offline cleanTest :core:test :server:test :app:testDebugUnitTest
PT2_SEEDS=800 PT2_RULESET=5.0-T.3-cand3 PT2_LABEL=t3cand3 ./gradlew --offline :core:test --tests '*DuoPlaytestHarnessTest*' --rerun   # core/build/reports/pt2/summary-1-800.md
```

Medição (17 pares = os 14 do v1 mais `coopnb+coopnb,coopne+coopne,coopni+coopni`):

```bash
PAIRS="bot+bot,nov+nov,nov+bot,bot+nov,coop+coop,ego+ego,coop+ego,ego+coop,caut+caut,coop+bot,bot+coop,nov+coop,caut+nov,ego+bot,coopnb+coopnb,coopne+coopne,coopni+coopni"
V3=V3-K567,V3-K583,V3-th270,V3-L65,V3-noE2,V3-R140,V3-F7
./gradlew --offline :core:pt3Playtest -Ppt3Out=build/reports/pt3/m3/s600 -Ppt3Variants=T2,T3V2,T3V3 -Ppt3Seeds=600 -Ppt3Pairs=$PAIRS
./gradlew --offline :core:pt3Playtest -Ppt3Out=build/reports/pt3/m3/abl150 -Ppt3Variants=T2,T3V3,$V3 -Ppt3Seeds=150 -Ppt3Pairs=$PAIRS            # e com -Ppt3Noise=0.2
./gradlew --offline :core:pt3Playtest -Ppt3Out=build/reports/pt3/m3/noise -Ppt3Variants=T2,T3V2,T3V3 -Ppt3Seeds=150 -Ppt3Pairs=$PAIRS -Ppt3Noise=0.2
ENEMY_PRESSURE_PROBE=1 ENEMY_PRESSURE_SEEDS=400 ENEMY_PRESSURE_RULESETS=T3V3 ./gradlew --offline :core:test --tests '*EnemyPressureProbeTest*' --rerun   # um rótulo por vez; copiar probe_<rótulo>.json
```

Análise (a partir da raiz; `--regua antiga` é o padrão):

```bash
python -I -X utf8 scripts/playtest/metas.py <s600> T2,T3V2,T3V3 --noise-dir <noise> --probe <probes> --baseline T2 --regua revisada
python -I -X utf8 scripts/playtest/arms_table.py <abl150> T2,T3V3,$V3 --noise-dir <abl150> --probe <probes>
```

Saídas desta rodada (tabelas, sem CSV): `analises/auditoria-2026-10-27/t3v3-resultados/`.

## 12. O que foi e o que não foi verificado

- **Compilado e testado em JVM:** `BOT_DIGEST_SEEDS=200 BEHAVIOR_DIGEST_SEEDS=200 ./gradlew --offline cleanTest :core:test :server:test :app:testDebugUnitTest`: **core 211 testes (2 ignorados, os mesmos de antes), server 43, app 125; 0 falhas** (core 202 → 211: +8 de `RulesetT3Cand3Test`, +1 smoke do harness). Os goldens de `core/src/test/resources/digests` não foram tocados. Uma primeira execução do portão falhou no smoke novo (asserção minha sobre `guardRemoved` que não vale, pois o Sol Absoluto também remove Guarda); a asserção foi retirada e o portão inteiro rodou de novo, verde, depois da última alteração de teste.
- **Dupla local:** 800 seeds, 0 violações (seção 7).
- **Medido:** T.2, T3V2 e T3V3 em 600 seeds, ruído 20% (150 seeds) e sonda de 400 seeds; T.2, T3V3 e sete braços V3 em 150 seeds, com ruído e sonda.
- **Não medido, de propósito:** os braços V3 em 600 seeds; qualquer valor marcado **(H)**; 1.200 seeds para C1/F4; escada (não necessária).
- **Não feito:** nada foi jogado em aparelho nem por pessoas; nenhum golden novo; GDD, README, registro de validação e `defaultRuleset` intactos; `app/`, `server/` não foram alterados; nenhum worktree ou branch criado. Alterações em `core/src/main`: somente `RulesetCatalogue.kt` (o registro do v3).
- **Cuidados de leitura:** a régua foi revisada depois dos dados; D2 "ok" é trivial; a contagem em 150 seeds tem ±1–2 de ruído; C1 e F4 estão no fio; a coluna "sonda" é bot+bot, não os perfis humanos; `V3-th270` é um braço sem efeito por construção do motor; as definições de E1 e E2 são as do doc do v2.

## 13. Confirmação com 1.200 seeds (orquestrador, 27/10/2026)

Pedido do autor: verificar se os 18 de 23 se mantêm. Rodada com seeds 1–1.200, que **estende** a de 600 (não é uma amostra independente). Mesmos 17 pares, T.2 e T3V3:
- 67.200 aventuras por braço.
- Ruído de 20% também com 1.200 seeds (antes eram 150).
- Sonda com 1.200 seeds (antes eram 400).

Tabela completa: `analises/auditoria-2026-10-27/t3v3-resultados/metas-seeds1200-T2-T3V3.md`.

**Resultado: 17 de 23, exatamente o limiar.** Todas as guardas continuam válidas, então a regra P6 revisada ainda passa, mas sem nenhuma margem. Os 18 de 23 da medição com 600 seeds não se mantêm.

| Meta | 600 seeds | 1.200 seeds | Faixa | Leitura |
|---|---|---|---|---|
| F4 rastros − vila, Vida perdida em Kael (bot+bot) | +6,32 (dentro) | **+5,92 (fora)** | 6–15 | Nas seeds 601–1.200 sozinhas fica perto de +5,5. A Carga 2 não segura a meta. |
| C1 coop − ego, Δ turnos | −0,507 ±0,037 | **−0,503 ±0,026** (dentro) | ≤ −0,50 | Dentro pela média, mas o intervalo cruza o limite. Nas seeds 601–1.200 sozinhas fica perto de −0,498. |
| C3 com ruído 20% | −0,34 ±0,09 (n=600) | −0,31 ±0,03 (n=4.800) | ≤ −0,30 | Dentro, também perto do limite. |
| A1 nov+nov, derrota na 1ª | 10,29% | 9,69% [8,88; 10,56] | 2–8% | Continua fora. |
| A5 Caído em Kael | 2,25% | 2,11% | 1–4% | Estável. |
| G3 mediana de Kael (competentes) | 6 (p90 7) | 6 (p90 7) | 6 | Estável. |
| G6 Encontro com 3–4 turnos | 73,3% | 73,5% | ≥70% | Estável. |
| F1 Ponte − Descansar | +0,03 (27/30%) | +0,04 (27,0/30,8%) | \|Δ\|≤0,12, cada ≥25% | Estável. |

Todas as outras metas mantêm o mesmo veredito da medição com 600 seeds. Continuam fora: A1, A6, B6, C4 e D1, e agora também F4.

**Leitura:** o v3 passa na régua revisada por **zero** metas de folga, e uma delas, C1, está dentro só pela média. É equivalente a um empate com o limiar, não uma aprovação robusta. **(H)** Com Carga 3 nos rastros, F4 voltaria à faixa, mas isso deve piorar A1. Não foi medido.

Reproduzir (a partir de `android/`, com o ambiente da seção 11):

```bash
./gradlew --offline :core:pt3Playtest -Ppt3Out=build/reports/pt3/m4/s1200 -Ppt3Variants=T2,T3V3 -Ppt3Seeds=1200 -Ppt3Pairs=$PAIRS
./gradlew --offline :core:pt3Playtest -Ppt3Out=build/reports/pt3/m4/noise1200 -Ppt3Variants=T2,T3V3 -Ppt3Seeds=1200 -Ppt3Pairs=$PAIRS -Ppt3Noise=0.2
ENEMY_PRESSURE_PROBE=1 ENEMY_PRESSURE_SEEDS=1200 ENEMY_PRESSURE_RULESETS=T3V3 ./gradlew --offline :core:test --tests '*EnemyPressureProbeTest*' --rerun   # idem T2; copiar probe_<rótulo>.json
python -I -X utf8 ../scripts/playtest/metas.py core/build/reports/pt3/m4/s1200 T2,T3V3 --noise-dir core/build/reports/pt3/m4/noise1200 --probe <probes> --baseline T2 --regua revisada
```

Nenhum código foi alterado nesta confirmação.

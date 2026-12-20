# Quebra em Dupla — varredura de números e diagnóstico do `5.0-J.5`

É **simulação** com perfis heurísticos, não partida com pessoas. Nada aqui muda o contrato nem o catálogo: são recomendações. Contrato: `docs/quebra-em-dupla-5.0-J.5.md`. Medição de partida: `quebra-em-dupla-medicao-r1.md`.

## Resposta curta

- **Nenhum conjunto de números da §5 passa nos 9 critérios**, com os perfis de hoje. Em Kael (critérios 1 e 2) e na Sentinela Ancestral (critério 2) isso está provado: há um número só, e todos os valores dele reprovam.
- **O conjunto recomendado passa em 4, 5, 6, 7 e 9** (o 8 é só medido). O catálogo atual passa em 4, 5, 6 e 7. O ganho é a paridade, de 15 para 18 técnicas em 18, e a quebra como escolha em 3 lutas em vez de 1.
- **O preço do recomendado é em Kael:** com Quebra 3, o egoísta passa a quebrar 87,7% dos Juízos sem querer (hoje 40,9%). A quebra ali deixa de ser escolha.
- **Quebrar compensa para quem sabe jogar**, menos contra o Marco Ancestral e, para dois bots, em Kael.

## Conjunto recomendado

| Número | Catálogo | Recomendado | Por quê |
|---|---|---|---|
| Quebra do Alfa, nível 1 (vila) | 2 | **3** | O egoísta cai de 57,0% para 30,9% de quebra. O cooperativo perde 2,3 pontos de Vida a mais |
| Quebra do Alfa, nível 2 (caravana) | 3 | **2** | O cooperativo quebra mais: de 56,5% para 65,4% |
| Vida do Alfa, nível 2 | 120 | **140** | Põe a Transmutação de Batalha em paridade |
| Quebra do Alfa, nível 4 (ravinas) | 3 | **2** | Sozinha chega a 49%; precisa da linha de baixo para passar de 50% |
| Vida do Alfa, nível 4 | 144 | **170** | O cooperativo vai de 42,0% para 54,1% |
| Quebra do Juízo | 5 | **3** | Põe a Onda do Sol Nascente e o Dragão do Crepúsculo em paridade. Ver o preço acima |

Os demais ficam como estão: nenhum outro número testado melhorou um veredito sem piorar outro. A exceção é o Cobrir a 36 nas ravinas, que substitui a Vida 170 com menos folga (50,7%). Os níveis 3 e 5 do Alfa e 2, 3 e 5 da Sentinela **não foram medidos**: nenhuma luta de Solvarra os usa.

Se a quebra automática em Kael não for aceitável, o mesmo conjunto com Juízo 5 mantém o egoísta em 40,9%. O custo é reprovar o critério 9 de novo (a Onda e o Dragão) e deixar o cooperativo em 33,3%.

### Critério a critério (1.000 sementes disjuntas, 200001 a 201000; paridade com 2.400, 200001 a 202400)

| Critério | Catálogo | Recomendado |
|---|---|---|
| 1. Vida perdida, coop menor que ego | FALHA: caravana 42,0 × 27,8; Kael 45,6 × 16,0 | FALHA: caravana 41,7 × 27,9; Kael 39,1 × 12,7 |
| 2. Quebra é escolha (coop 50 a 90%, ego menos de 50%) | FALHA: passa só na caravana | FALHA: passa em vila, caravana e ravinas; falha em rastros, sentinela e Kael |
| 3. O momento acontece | FALHA: rastros 0; caravana 1 | FALHA: igual |
| 4. Alfa não morre cedo | PASSA (pior 5,1%) | PASSA (pior 5,2%) |
| 5. Duração | PASSA | PASSA (bot+bot nas ravinas vai de 4 para 5, no limite) |
| 6. Novatos em Kael | PASSA: 29,5% → 10,9% | PASSA: 29,5% → 10,0% |
| 7. Competentes em Kael | PASSA (pior 0,9%) | PASSA (pior 0,3%) |
| 8. Ilsa cai no turno 2 da caravana | 0,0% em todas | 0,0% em todas |
| 9. Paridade | FALHA: 15 de 18 (medição r1, sementes 1 a 2400) | **PASSA: 18 de 18** |

## 1. O que é impossível só com números, e por quê

**Kael, critérios 1 e 2: provado por enumeração.** O único número da §5 nessa luta é a Quebra do Juízo. De 7 em diante nenhuma das duas duplas quebra, então 1 a 7 cobre tudo.

| Quebra do Juízo | Vida perdida coop / ego | Quebra coop / ego |
|---|---|---|
| 1 ou 2 | 38,6 / 12,9 | 86,3 / 90,7 |
| 3 | 38,6 / 13,1 | 78,6 / 87,6 |
| 4 | 43,8 / 13,1 | 46,4 / 81,3 |
| 5 (hoje) | 46,6 / 15,9 | 33,6 / 41,0 |
| 6 | 49,9 / 19,2 | 9,3 / 7,2 |
| 7 ou mais | 50,6 / 19,8 | 0,0 / 0,0 |

O melhor caso do cooperativo (38,6%) ainda perde quase o dobro do pior caso do egoísta (19,8%). A diferença não vem da quebra: sem tentar quebrar, o `coop` perde 49,1% em Kael e 49,1% na caravana. O `coop` já perdia mais no `5.0-J.4`, sem a regra (caravana 47,6 × 21,6). A causa provável é o estilo do perfil, que gasta ações em Ponte, Elo e proteção; não isolei qual delas pesa mais.

**Sentinela Ancestral, critério 2: provado por enumeração.** O único número é a Quebra do Marco. O cooperativo só passa de 50% com 3 ou menos; o egoísta só cai abaixo de 50% com 5 ou mais. Com 4 falham os dois (46,6 e 84,9). O egoísta bate no maior inimigo, que é a própria elite, e quebra sem querer.

**Rastros, critérios 2 e 3: nenhuma das 20 configurações testadas passou, mesmo com valores extremos** (Cobrir de 0 a 100, Golpe de 0 a 70, Golpe Pesado 20 e 60, Quebra 1 a 3). O Golpe Pesado só existe no turno 3, e o Cobrir protege o aliado, não a Sentinela. Ela morre antes ou durante o turno 3. A Vida dela não está na §5. Também é busca em grade, mas a mediana de golpes não saiu de 0 em nenhuma. Com a ordem trocada o critério 3 passa (seção 3).

**Caravana, critérios 1, 3 e 5: nenhuma das cerca de 130 configurações testadas passou nos três juntos.** É busca em grade, não prova.

- O critério 1 só vira com Chamado muito mais forte: mordida 4 e bônus 16 dão 29,7 × 30,5, quase empate (Δ −0,7 [−1,5; 0,0]). Em troca, a Ilsa cai no turno 2 em até 16,0% das lutas (novato com bot), e Onda e Transmutação reprovam na paridade.
- O critério 3 com novatos só passa com o Alfa em 250 de Vida ou mais, o dobro de hoje.
- Juntos, os dois levam a mediana de `bot+bot` a 6 turnos e reprovam só o critério 5. O mais perto foi Quebra 2, Vida 250, mordida 0 e bônus 16: vida perdida 24,6 × 26,0, derrota do `coop` 0,7%. **Se o limite de 5 turnos da caravana virasse 6, os critérios 1 a 5 passariam nessa luta**, com 300 sementes; a paridade e a jornada desse conjunto não foram medidas.
- Só com 260 de Vida, sem mexer no Chamado, os bots ficaram em 5 turnos no ajuste e foram a 6 na confirmação.

## 2. Ablação: quebrar compensa?

5.0-J.5 com os números do catálogo, sementes 1 a 1000, pareadas. Derrota foi 0,0% em todos os braços. `coop`: sem o sinal e sem o alvo carregado × como é. `bot+bot`: sem sinal × com "Quebrar" já no plano público do parceiro em todo turno com golpe carregado.

| Luta | coop+coop: Vida perdida sem → com | Δ (IC95) | bot+bot: sem → com | Δ (IC95) |
|---|---|---|---|---|
| vila | 35,1 → 26,5 | −8,6 [−9,1; −8,2] | 13,3 → 11,0 | −2,4 [−2,7; −2,0] |
| rastros | 22,1 → 22,1 | 0,0 [−0,1; 0,0] | 9,3 → 9,1 | −0,2 [−0,3; −0,1] |
| caravana | 49,1 → 42,2 | −6,9 [−7,5; −6,4] | 27,0 → 17,1 | −9,9 [−10,5; −9,3] |
| ravinas | 46,0 → 34,6 | −11,3 [−12,1; −10,6] | 25,2 → 12,0 | −13,2 [−13,7; −12,6] |
| sentinela | 47,0 → 47,6 | **+0,5** [0,1; 0,9] | 24,4 → 24,8 | **+0,3** [0,2; 0,5] |
| kael | 49,1 → 46,0 | −3,2 [−4,1; −2,2] | 25,1 → 26,6 | **+1,5** [1,0; 2,1] |

Os turnos quase não mudam (no máximo 0,2 a menos, em Kael); a tabela completa está no anexo.

- Contra o Chamado, quebrar poupa bem mais Vida do que custa.
- Contra o Marco, não compensa: a quebra só reduz o golpe, e a dupla já o quebrava em 50,8% (coop) e 77,2% (bot) das vezes sem tentar.
- Em Kael com Quebra 5, o bot gasta ações e completa a quebra em só 28,5% dos casos. A ablação **não foi repetida** com o conjunto recomendado.
- Com o sinal, `bot+bot` perde 17,1% na caravana, menos que os 29,0% do `ego+ego`. Ou seja, uma dupla competente que combina já vence o egoísta ali; quem não vence é o perfil `coop`. Em Kael, não: 26,6 × 16,4.

## 3. Ordem da Sentinela: Golpe → Golpe Pesado → Cobrir (diagnóstico, não é a regra aprovada)

Números do catálogo, sementes 1 a 1000. Só o `cycleStep` inicial muda.

| | rastros: hoje → trocada | ravinas: hoje → trocada |
|---|---|---|
| Golpes carregados, mediana da menor dupla | 0 → **1** | 1 → 1 |
| Quebra coop / ego | 2,2 / 31,0 → 47,9 / 44,6 | 41,3 / 5,4 → 43,1 / 6,9 |
| Vida perdida coop / ego | 22,1 / 7,5 → 26,9 / 14,1 | 34,6 / 20,7 → 40,1 / 26,2 |
| Turnos coop / bot | 4 / 3 → 4 / 3 | 5 / 4 → 5 / 4 |
| Critérios que ainda falham na luta | 2 e 3 → só 2 (coop a 2,1 pontos do alvo) | 2 → 2 |

- **Nunca houve dois golpes carregados juntos**, nem nas 24.000 lutas desta comparação nem em 12 turnos seguidos sem ninguém agir. Nos rastros, o Golpe Pesado sai nos turnos 2, 5, 8 e 11. Nas ravinas, o Chamado sai em 2, 5, 8 e 11, e o Golpe Pesado em 3, 7 e 12.
- É a única mudança testada que resolve o critério 3 nos rastros. Custa cerca de 5 a 7 pontos de Vida e não fecha o critério 2: com Quebra 2 o cooperativo ficou entre 44,6% e 47,9%, e com 3 ou 4 caiu.
- Nas ravinas, a ordem nova desfaz o ajuste recomendado: com Alfa 170 e Quebra do Alfa 2, o cooperativo fica em 43,4% (47,7% se a Quebra da Sentinela também for 2).

## 4. Critério 2 sem os golpes cujo dono morreu no turno

A coluna oficial não muda. A segunda divide as quebras pelos golpes cujo dono não morreu naquele turno sem ser quebrado. Catálogo, sementes 1 a 1000.

| Luta | Oficial coop / ego | Sem os mortos coop / ego |
|---|---|---|
| vila | 66,3 / 53,4 | 89,9 / 53,5 |
| rastros | 2,2 / 31,0 | 62,5 / 100,0 (só 16 e 9 golpes) |
| caravana | 54,7 / 4,8 | 80,2 / 8,0 |
| ravinas | 41,3 / 5,4 | 81,4 / 7,3 |
| sentinela | 75,8 / 87,6 | 91,0 / 100,0 |
| kael | 32,6 / 41,1 | 38,8 / 49,4 |

Nas ravinas, o cooperativo não deixa de quebrar: ele mata o dono antes. Em Kael, a falha é real. Por essa conta, com o conjunto recomendado, o cooperativo passaria do teto de 90% em caravana, ravinas, sentinela e Kael (91 a 93%): para ele, a quebra vira quase certa quando o inimigo sobrevive.

## 5. As 3 técnicas reprovadas

Derrota absoluta em Kael, `nov+nov`, 1ª tentativa, 2.400 jornadas (sementes 1 a 2400).

| Técnica | J.4: base → técnica | J.5: base → técnica |
|---|---|---|
| Onda do Sol Nascente | 28,5% → 26,8% | 11,5% → 19,3% |
| Dragão do Crepúsculo | 28,5% → 27,6% | 11,5% → 21,3% |
| Transmutação de Batalha | 28,5% → 29,4% | 11,5% → 10,5% |

**Nenhuma das três piorou.** Todas perdem menos no J.5; a carta-base é que melhorou mais. Com Juízo 3 ou 4, e também com 7 (sem quebra nenhuma), a diferença da Onda e do Dragão cabe na tolerância; com 5 e 6, não. A leitura provável é que essas duas técnicas deixam a dupla novata logo abaixo de 5 acertos, mas os acertos por turno não foram contados. A Transmutação falha por outro motivo: encurta a caravana em 0,56 a 0,58 turno para dois bots, contra a tolerância de 0,5.

## Como foi medido

- **O config passado vale para a luta inteira.** Lendo o código, `rules`, `bot` e os perfis recebem o config, e o do catálogo só entra como valor padrão. O teste `DuoBreakTuningTest` prova isso: com uma versão de regras que não existe, reler o catálogo lança erro, e as 6 lutas com as 6 duplas saem idênticas, com e sem ajuste. Com Quebra 99 a taxa cai a zero. A prévia da tela não participa da simulação e continua lendo o catálogo pelo estado.
- Os números entram depois de `JourneyBalance.deriveConfig`. Nas jornadas e na paridade, o turno 1 é anunciado de novo com eles, porque a montagem da luta já fixa a Vida e o primeiro anúncio. Com os números do catálogo, isso não muda nada (testado).
- A linha de base, refeita com as sementes 1 a 1000, deu os mesmos números da medição r1.
- Ajuste: sementes 100001 a 100300 nas lutas e 100001 a 101000 na paridade parcial. Confirmação: 200001 em diante. Nenhuma se repete entre os blocos.
- Com 300 sementes, uma configuração a menos de 3 pontos do limite pode trocar de lado; por isso os finalistas foram refeitos com 1.000.
- Reproduzir: `DUO_BREAK_TUNE=grid|ablation|order|final|parity|parity3`, com `DUO_BREAK_TUNE_GRID`, `_SET`, `_SEEDS`, `_START`, `_OUT` e `SIDEGRADE_HEAP=8g`, em `:core:test --tests '*DuoBreakTuningHarness'`. A sintaxe está no topo de `DuoBreakTuningHarness.kt`.

## Não verificado

- Partida com pessoas e aparelho.
- Ablação com o conjunto recomendado, e a paridade com a ordem trocada da Sentinela.
- Vida da Sentinela, dano do Marco e do Juízo e qualquer número fora da §5.
- Os textos, telas e testes do app e do servidor que citam os números atuais.

# Anexo: todas as rodadas

Saída bruta do harness, na ordem em que rodou, inclusive as configurações reprovadas. "Sem os mortos" é a taxa da seção 4.

## Rodada 0: linha de base, ablação e ordem da Sentinela

Sementes 1 a 1000 (1000). Tarefas: grid, ablation, order.

#### vila: 

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| catálogo | 26,5 / 12,4 | 66,3 / 53,4 | 89,9 / 53,5 | 1,0 (coop+coop); 1,00 | 0,5 | 4,0 / 4,0 | 0,0 / 0,0 | 2 ego |

#### rastros: 

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| catálogo | 22,1 / 7,5 | 2,2 / 31,0 | 62,5 / 100,0 | 0,0 (coop+coop); 0,09 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |

#### caravana: 

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| catálogo | 42,2 / 29,0 | 54,7 / 4,8 | 80,2 / 8,0 | 1,0 (nov+nov); 1,00 | 4,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |

#### ravinas: 

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| catálogo | 34,6 / 20,7 | 41,3 / 5,4 | 81,4 / 7,3 | 1,0 (ego+ego); 2,00 | 1,1 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |

#### sentinela: 

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| catálogo | 47,6 / 24,2 | 75,8 / 87,6 | 91,0 / 100,0 | 1,0 (coop+coop); 1,04 | — | 5,0 / 5,0 | 0,0 / 0,0 | 2 ego |

#### kael: 

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| catálogo | 46,0 / 16,4 | 32,6 / 41,1 | 38,8 / 49,4 | 2,0 (coop+coop); 2,57 | — | 7,0 / 7,0 | 0,0 / 0,0 | 1, 2 coop |


| Luta | Dupla | Vida perdida: sem → com | Δ Vida perdida | Turnos (média): sem → com | Δ turnos | Derrota | Quebra |
|---|---|---|---|---|---|---|---|
| vila | `coop+coop`, tentar quebrar | 35,1% → 26,5% | -8,6 pp [-9,1; -8,2] | 4,32 → 4,33 | 0,0 [-0,0; 0,0] | 0,0% → 0,0% | 5,2% → 66,3% |
| vila | `bot+bot`, sinal "Quebrar" | 13,3% → 11,0% | -2,4 pp [-2,7; -2,0] | 3,66 → 3,65 | -0,0 [-0,0; 0,0] | 0,0% → 0,0% | 28,3% → 96,1% |
| rastros | `coop+coop`, tentar quebrar | 22,1% → 22,1% | -0,0 pp [-0,1; 0,0] | 4,13 → 4,13 | 0,0 [0,0; 0,0] | 0,0% → 0,0% | 1,3% → 2,2% |
| rastros | `bot+bot`, sinal "Quebrar" | 9,3% → 9,1% | -0,2 pp [-0,3; -0,1] | 3,40 → 3,39 | -0,0 [-0,0; 0,0] | 0,0% → 0,0% | 54,2% → 57,5% |
| caravana | `coop+coop`, tentar quebrar | 49,1% → 42,2% | -6,9 pp [-7,5; -6,4] | 5,08 → 5,15 | 0,1 [0,0; 0,1] | 0,0% → 0,0% | 4,1% → 54,7% |
| caravana | `bot+bot`, sinal "Quebrar" | 27,0% → 17,1% | -9,9 pp [-10,5; -9,3] | 4,84 → 4,81 | -0,0 [-0,1; 0,0] | 0,0% → 0,0% | 1,2% → 89,4% |
| ravinas | `coop+coop`, tentar quebrar | 46,0% → 34,6% | -11,3 pp [-12,1; -10,6] | 4,85 → 4,87 | 0,0 [-0,0; 0,1] | 0,0% → 0,0% | 4,2% → 41,3% |
| ravinas | `bot+bot`, sinal "Quebrar" | 25,2% → 12,0% | -13,2 pp [-13,7; -12,6] | 4,31 → 4,34 | 0,0 [-0,0; 0,1] | 0,0% → 0,0% | 7,5% → 74,5% |
| sentinela | `coop+coop`, tentar quebrar | 47,0% → 47,6% | 0,5 pp [0,1; 0,9] | 5,27 → 5,34 | 0,1 [0,0; 0,1] | 0,0% → 0,0% | 50,8% → 75,8% |
| sentinela | `bot+bot`, sinal "Quebrar" | 24,4% → 24,8% | 0,3 pp [0,2; 0,5] | 5,07 → 5,06 | -0,0 [-0,0; 0,0] | 0,0% → 0,0% | 77,2% → 82,5% |
| kael | `coop+coop`, tentar quebrar | 49,1% → 46,0% | -3,2 pp [-4,1; -2,2] | 7,52 → 7,38 | -0,1 [-0,2; -0,1] | 0,0% → 0,0% | 5,0% → 32,6% |
| kael | `bot+bot`, sinal "Quebrar" | 25,1% → 26,6% | 1,5 pp [1,0; 2,1] | 6,75 → 6,57 | -0,2 [-0,2; -0,1] | 0,0% → 0,0% | 6,6% → 28,5% |

#### rastros

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| Cobrir → Golpe → Pesado (aprovada) | 22,1 / 7,5 | 2,2 / 31,0 | 62,5 / 100,0 | 0,0 (coop+coop); 0,09 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |
| Golpe → Pesado → Cobrir | 26,9 / 14,1 | 47,9 / 44,6 | 85,4 / 97,8 | 1,0 (coop+coop); 1,00 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop |

| Dupla | Vida perdida | Turnos (mediana) | Golpes (mediana) | Quebra | Sem os mortos | Máx. de carregados no mesmo turno |
|---|---|---|---|---|---|---|
| `coop+coop` | 22,1% → 26,9% | 4,0 → 4,0 | 0,0 → 1,0 | 2,2% → 47,9% | 62,5% → 85,4% | 1 → 1 |
| `ego+ego` | 7,5% → 14,1% | 4,0 → 3,0 | 0,0 → 1,0 | 31,0% → 44,6% | 100,0% → 97,8% | 1 → 1 |
| `nov+nov` | 13,1% → 20,2% | 4,0 → 4,0 | 0,0 → 1,0 | 0,0% → 76,5% | —% → 99,2% | 1 → 1 |
| `bot+bot` | 9,3% → 9,9% | 3,0 → 3,0 | 1,0 → 1,0 | 54,2% → 24,0% | 95,2% → 97,9% | 1 → 1 |
| `nov(R)+bot(I)` | 12,9% → 14,7% | 4,0 → 4,0 | 1,0 → 1,0 | 6,0% → 36,8% | 91,4% → 97,3% | 1 → 1 |
| `bot(R)+nov(I)` | 12,7% → 15,9% | 4,0 → 3,0 | 1,0 → 1,0 | 5,4% → 52,4% | 100,0% → 98,9% | 1 → 1 |

#### ravinas

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| Cobrir → Golpe → Pesado (aprovada) | 34,6 / 20,7 | 41,3 / 5,4 | 81,4 / 7,3 | 1,0 (ego+ego); 2,00 | 1,1 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| Golpe → Pesado → Cobrir | 40,1 / 26,2 | 43,1 / 6,9 | 80,3 / 8,8 | 1,0 (ego+ego); 2,04 | 0,3 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |

| Dupla | Vida perdida | Turnos (mediana) | Golpes (mediana) | Quebra | Sem os mortos | Máx. de carregados no mesmo turno |
|---|---|---|---|---|---|---|
| `coop+coop` | 34,6% → 40,1% | 5,0 → 5,0 | 2,0 → 3,0 | 41,3% → 43,1% | 81,4% → 80,3% | 1 → 1 |
| `ego+ego` | 20,7% → 26,2% | 4,0 → 4,0 | 1,0 → 1,0 | 5,4% → 6,9% | 7,3% → 8,8% | 1 → 1 |
| `nov+nov` | 19,9% → 25,4% | 5,0 → 5,0 | 2,0 → 2,0 | 94,4% → 65,8% | 97,3% → 67,0% | 1 → 1 |
| `bot+bot` | 25,2% → 24,8% | 4,0 → 4,0 | 2,0 → 2,0 | 7,5% → 8,3% | 11,6% → 14,1% | 1 → 1 |
| `nov(R)+bot(I)` | 36,8% → 28,8% | 5,0 → 5,0 | 2,0 → 2,0 | 26,2% → 42,5% | 29,6% → 44,1% | 1 → 1 |
| `bot(R)+nov(I)` | 28,3% → 36,1% | 4,0 → 4,0 | 2,0 → 2,0 | 33,2% → 11,4% | 42,0% → 14,3% | 1 → 1 |


Tempo: 54,9 s.

## Rodada 1: varredura larga

Sementes 100001 a 100300 (300). Tarefas: grid.

#### vila: alphaBreak 1/2/3/4; callBonus 4/10/16

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=1 callBonus=4 | 26,6 / 12,6 | 65,1 / 54,2 | 87,5 / 54,3 | 1,0 (coop+coop); 1,00 | 1,3 | 4,0 / 4,0 | 0,0 / 0,0 | 2 ego |
| alphaBreak=1 callBonus=10 | 27,4 / 13,8 | 64,8 / 54,2 | 87,5 / 54,3 | 1,0 (coop+coop); 1,00 | 1,3 | 4,0 / 4,0 | 0,0 / 0,0 | 2 ego |
| alphaBreak=1 callBonus=16 | 29,5 / 15,3 | 59,6 / 54,2 | 83,4 / 54,3 | 1,0 (coop+coop); 1,00 | 1,3 | 4,0 / 4,0 | 0,0 / 0,0 | 2 ego |
| alphaBreak=2 callBonus=4 | 26,6 / 12,6 | 65,1 / 54,2 | 87,5 / 54,3 | 1,0 (coop+coop); 1,00 | 1,3 | 4,0 / 4,0 | 0,0 / 0,0 | 2 ego |
| alphaBreak=2 callBonus=10 | 27,4 / 13,8 | 64,8 / 54,2 | 87,5 / 54,3 | 1,0 (coop+coop); 1,00 | 1,3 | 4,0 / 4,0 | 0,0 / 0,0 | 2 ego |
| alphaBreak=2 callBonus=16 | 29,5 / 15,3 | 59,6 / 54,2 | 83,4 / 54,3 | 1,0 (coop+coop); 1,00 | 1,3 | 4,0 / 4,0 | 0,0 / 0,0 | 2 ego |
| alphaBreak=3 callBonus=4 | 28,9 / 13,4 | 58,0 / 32,6 | 76,1 / 32,7 | 1,0 (coop+coop); 1,00 | 5,0 | 4,0 / 4,0 | 0,0 / 0,0 | **nenhum** |
| alphaBreak=3 callBonus=10 | 30,3 / 15,3 | 57,3 / 32,6 | 76,0 / 32,7 | 1,0 (coop+coop); 1,00 | 5,0 | 4,0 / 4,0 | 0,0 / 0,0 | **nenhum** |
| alphaBreak=3 callBonus=16 | 31,1 / 17,4 | 59,5 / 32,6 | 81,0 / 32,7 | 1,0 (coop+coop); 1,00 | 5,0 | 4,0 / 4,0 | 0,0 / 0,0 | **nenhum** |
| alphaBreak=4 callBonus=4 | 35,6 / 14,4 | 21,8 / 10,3 | 28,6 / 10,3 | 1,0 (coop+coop); 1,00 | 9,3 | 4,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=4 callBonus=10 | 39,5 / 17,0 | 21,1 / 10,3 | 28,7 / 10,3 | 1,0 (coop+coop); 1,00 | 9,3 | 4,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=4 callBonus=16 | 39,9 / 19,8 | 23,2 / 10,3 | 31,7 / 10,3 | 1,0 (coop+coop); 1,00 | 9,3 | 4,0 / 4,0 | 0,0 / 0,0 | 2 coop |

#### caravana: alphaBreak 1/2/3/4/5; callBonus 0/3/10/20; alphaHp 120/160/200

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=1 callBonus=0 alphaHp=120 | 40,9 / 26,2 | 61,2 / 9,1 | 88,5 / 13,8 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=1 callBonus=0 alphaHp=160 | 42,1 / 26,4 | 65,5 / 25,6 | 90,2 / 33,8 | 1,0 (nov+nov); 1,00 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=1 callBonus=0 alphaHp=200 | 42,2 / 26,4 | 67,2 / 41,3 | 90,5 / 45,3 | 1,0 (nov+nov); 1,03 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=1 callBonus=3 alphaHp=120 | 41,2 / 29,0 | 61,8 / 9,1 | 88,5 / 13,8 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=1 callBonus=3 alphaHp=160 | 42,5 / 29,2 | 64,8 / 26,3 | 89,7 / 34,4 | 1,0 (nov+nov); 1,00 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=1 callBonus=3 alphaHp=200 | 42,5 / 29,2 | 66,6 / 41,7 | 89,9 / 45,5 | 1,0 (nov+nov); 1,03 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=1 callBonus=10 alphaHp=120 | 43,7 / 36,2 | 57,9 / 9,3 | 84,8 / 14,0 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=1 callBonus=10 alphaHp=160 | 44,6 / 36,5 | 62,1 / 26,4 | 86,3 / 34,3 | 1,0 (nov+nov); 1,00 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=1 callBonus=10 alphaHp=200 | 44,6 / 36,5 | 63,2 / 41,6 | 86,4 / 45,3 | 1,0 (nov+nov); 1,03 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=1 callBonus=20 alphaHp=120 | 48,2 / 48,5 | 53,6 / 7,0 | 76,7 / 10,4 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 7,0 / 1,3 | 3 |
| alphaBreak=1 callBonus=20 alphaHp=160 | 49,3 / 49,3 | 57,9 / 22,2 | 77,8 / 28,7 | 1,0 (nov+nov); 1,00 | 0,0 | 5,0 / 5,0 | 8,0 / 1,7 | 3 |
| alphaBreak=1 callBonus=20 alphaHp=200 | 49,3 / 49,5 | 58,9 / 36,1 | 78,2 / 39,2 | 1,0 (nov+nov); 1,04 | 0,0 | 5,0 / 5,0 | 8,3 / 2,0 | 3 |
| alphaBreak=2 callBonus=0 alphaHp=120 | 40,9 / 26,2 | 61,2 / 9,1 | 88,5 / 13,8 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=2 callBonus=0 alphaHp=160 | 42,1 / 26,4 | 65,5 / 25,6 | 90,2 / 33,8 | 1,0 (nov+nov); 1,00 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=2 callBonus=0 alphaHp=200 | 42,2 / 26,4 | 67,2 / 41,3 | 90,5 / 45,3 | 1,0 (nov+nov); 1,03 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=2 callBonus=3 alphaHp=120 | 41,2 / 29,0 | 61,8 / 9,1 | 88,5 / 13,8 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=2 callBonus=3 alphaHp=160 | 42,5 / 29,2 | 64,8 / 26,3 | 89,7 / 34,4 | 1,0 (nov+nov); 1,00 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=2 callBonus=3 alphaHp=200 | 42,5 / 29,2 | 66,6 / 41,7 | 89,9 / 45,5 | 1,0 (nov+nov); 1,03 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=2 callBonus=10 alphaHp=120 | 43,7 / 36,2 | 57,9 / 9,3 | 84,8 / 14,0 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=2 callBonus=10 alphaHp=160 | 44,6 / 36,5 | 62,1 / 26,4 | 86,3 / 34,3 | 1,0 (nov+nov); 1,00 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=2 callBonus=10 alphaHp=200 | 44,6 / 36,5 | 63,2 / 41,6 | 86,4 / 45,3 | 1,0 (nov+nov); 1,03 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=2 callBonus=20 alphaHp=120 | 48,2 / 48,5 | 53,6 / 7,0 | 76,7 / 10,4 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 7,0 / 1,3 | 3 |
| alphaBreak=2 callBonus=20 alphaHp=160 | 49,3 / 49,3 | 57,9 / 22,2 | 77,8 / 28,7 | 1,0 (nov+nov); 1,00 | 0,0 | 5,0 / 5,0 | 8,0 / 1,7 | 3 |
| alphaBreak=2 callBonus=20 alphaHp=200 | 49,3 / 49,5 | 58,9 / 36,1 | 78,2 / 39,2 | 1,0 (nov+nov); 1,04 | 0,0 | 5,0 / 5,0 | 8,3 / 2,0 | 3 |
| alphaBreak=3 callBonus=0 alphaHp=120 | 42,5 / 26,2 | 51,3 / 4,4 | 76,2 / 7,1 | 1,0 (nov+nov); 1,00 | 5,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=3 callBonus=0 alphaHp=160 | 44,9 / 26,4 | 57,2 / 18,9 | 80,7 / 27,4 | 1,0 (nov+nov); 1,00 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=3 callBonus=0 alphaHp=200 | 45,1 / 26,4 | 61,9 / 35,7 | 81,9 / 41,6 | 1,0 (nov+nov); 1,03 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=3 callBonus=3 alphaHp=120 | 42,8 / 29,0 | 52,6 / 4,4 | 76,9 / 7,1 | 1,0 (nov+nov); 1,00 | 5,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=3 callBonus=3 alphaHp=160 | 45,3 / 29,2 | 57,1 / 19,1 | 81,0 / 27,5 | 1,0 (nov+nov); 1,00 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=3 callBonus=3 alphaHp=200 | 45,5 / 29,2 | 62,2 / 36,0 | 82,3 / 41,9 | 1,0 (nov+nov); 1,03 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=3 callBonus=10 alphaHp=120 | 44,5 / 36,2 | 53,7 / 4,4 | 81,1 / 7,1 | 1,0 (nov+nov); 1,00 | 5,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=3 callBonus=10 alphaHp=160 | 47,0 / 36,5 | 57,1 / 19,2 | 82,7 / 27,6 | 1,0 (nov+nov); 1,00 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=3 callBonus=10 alphaHp=200 | 47,2 / 36,5 | 60,5 / 35,9 | 83,2 / 41,7 | 1,0 (nov+nov); 1,03 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=3 callBonus=20 alphaHp=120 | 48,8 / 48,5 | 51,3 / 3,0 | 74,7 / 4,6 | 1,0 (nov+nov); 1,00 | 5,0 | 5,0 / 5,0 | 7,0 / 2,0 | 1, 3 |
| alphaBreak=3 callBonus=20 alphaHp=160 | 51,7 / 49,3 | 56,9 / 16,1 | 76,5 / 22,5 | 1,0 (nov+nov); 1,00 | 0,0 | 5,0 / 5,0 | 7,3 / 2,3 | 1, 3 |
| alphaBreak=3 callBonus=20 alphaHp=200 | 52,2 / 49,5 | 57,9 / 30,8 | 76,3 / 35,5 | 1,0 (nov+nov); 1,04 | 0,0 | 5,0 / 5,0 | 8,3 / 2,3 | 1, 3 |
| alphaBreak=4 callBonus=0 alphaHp=120 | 47,5 / 26,2 | 18,5 / 1,1 | 28,1 / 2,0 | 1,0 (nov+nov); 1,00 | 8,7 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 2 coop, 3 |
| alphaBreak=4 callBonus=0 alphaHp=160 | 49,9 / 26,4 | 21,8 / 11,1 | 33,2 / 18,0 | 1,0 (nov+nov); 1,00 | 0,3 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 2 coop, 3 |
| alphaBreak=4 callBonus=0 alphaHp=200 | 50,5 / 26,4 | 27,7 / 27,8 | 37,7 / 35,8 | 1,0 (nov+nov); 1,03 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 2 coop, 3 |
| alphaBreak=4 callBonus=3 alphaHp=120 | 48,5 / 29,0 | 18,7 / 1,1 | 28,6 / 2,0 | 1,0 (nov+nov); 1,00 | 8,7 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 2 coop, 3 |
| alphaBreak=4 callBonus=3 alphaHp=160 | 51,1 / 29,2 | 22,0 / 11,1 | 33,2 / 18,0 | 1,0 (nov+nov); 1,00 | 0,3 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 2 coop, 3 |
| alphaBreak=4 callBonus=3 alphaHp=200 | 51,7 / 29,2 | 27,9 / 28,8 | 37,9 / 36,6 | 1,0 (nov+nov); 1,04 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 2 coop, 3 |
| alphaBreak=4 callBonus=10 alphaHp=120 | 52,4 / 36,2 | 20,7 / 1,1 | 31,1 / 2,0 | 1,0 (nov+nov); 1,00 | 8,7 | 5,0 / 5,0 | 0,3 / 0,0 | 1, 2 coop, 3 |
| alphaBreak=4 callBonus=10 alphaHp=160 | 56,0 / 36,5 | 21,8 / 11,0 | 33,1 / 17,9 | 1,0 (nov+nov); 1,01 | 0,3 | 5,0 / 5,0 | 0,3 / 0,0 | 1, 2 coop, 3 |
| alphaBreak=4 callBonus=10 alphaHp=200 | 56,5 / 36,5 | 26,7 / 28,6 | 36,4 / 36,3 | 1,0 (nov+nov); 1,08 | 0,0 | 5,0 / 5,0 | 0,3 / 0,0 | 1, 2 coop, 3 |
| alphaBreak=4 callBonus=20 alphaHp=120 | 65,8 / 48,5 | 18,6 / 0,9 | 24,5 / 1,5 | 1,0 (nov+nov); 1,00 | 8,7 | 5,0 / 5,0 | 21,3 / 2,0 | 1, 2 coop, 3 |
| alphaBreak=4 callBonus=20 alphaHp=160 | 68,9 / 49,3 | 19,8 / 8,6 | 26,1 / 13,4 | 1,0 (nov+nov); 1,08 | 0,3 | 5,0 / 5,0 | 25,7 / 2,3 | 1, 2 coop, 3 |
| alphaBreak=4 callBonus=20 alphaHp=200 | 69,5 / 49,5 | 22,8 / 23,7 | 28,5 / 29,7 | 1,0 (nov+nov); 1,17 | 0,0 | 5,0 / 5,0 | 26,7 / 2,3 | 1, 2 coop, 3 |
| alphaBreak=5 callBonus=0 alphaHp=120 | 49,8 / 26,2 | 7,7 / 0,6 | 11,1 / 1,0 | 1,0 (coop+coop); 1,00 | 15,7 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 2 coop, 3 |
| alphaBreak=5 callBonus=0 alphaHp=160 | 53,1 / 26,4 | 7,8 / 4,9 | 11,7 / 8,3 | 1,0 (nov+nov); 1,00 | 0,3 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 2 coop, 3 |
| alphaBreak=5 callBonus=0 alphaHp=200 | 53,7 / 26,5 | 10,6 / 12,3 | 14,0 / 16,7 | 1,0 (nov+nov); 1,04 | 0,0 | 6,0 / 5,0 | 0,0 / 0,0 | 1, 2 coop, 3, 5 |
| alphaBreak=5 callBonus=3 alphaHp=120 | 50,7 / 29,0 | 7,3 / 0,6 | 10,8 / 1,0 | 1,0 (coop+coop); 1,00 | 15,7 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 2 coop, 3 |
| alphaBreak=5 callBonus=3 alphaHp=160 | 54,0 / 29,3 | 6,8 / 4,9 | 9,8 / 8,3 | 1,0 (nov+nov); 1,02 | 0,3 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 2 coop, 3 |
| alphaBreak=5 callBonus=3 alphaHp=200 | 54,5 / 29,4 | 8,2 / 12,8 | 10,8 / 17,2 | 1,0 (nov+nov); 1,07 | 0,0 | 6,0 / 5,0 | 0,0 / 0,0 | 1, 2 coop, 3, 5 |
| alphaBreak=5 callBonus=10 alphaHp=120 | 57,6 / 36,3 | 1,0 / 0,6 | 1,6 / 1,0 | 1,0 (nov+nov); 1,00 | 15,7 | 5,0 / 5,0 | 0,7 / 0,0 | 1, 2 coop, 3 |
| alphaBreak=5 callBonus=10 alphaHp=160 | 61,8 / 36,7 | 2,9 / 4,7 | 4,3 / 8,0 | 1,0 (nov+nov); 1,06 | 0,3 | 5,0 / 5,0 | 0,7 / 0,0 | 1, 2 coop, 3 |
| alphaBreak=5 callBonus=10 alphaHp=200 | 63,0 / 37,1 | 4,5 / 12,8 | 6,1 / 17,1 | 1,0 (nov+nov); 1,21 | 0,0 | 6,0 / 5,0 | 0,7 / 0,0 | 1, 2 coop, 3, 5 |
| alphaBreak=5 callBonus=20 alphaHp=120 | 74,5 / 48,6 | 0,4 / 0,6 | 0,5 / 0,9 | 1,0 (nov+nov); 1,00 | 15,7 | 5,0 / 5,0 | 24,7 / 1,3 | 1, 2 coop, 3 |
| alphaBreak=5 callBonus=20 alphaHp=160 | 77,7 / 49,7 | 0,7 / 3,2 | 0,9 / 5,3 | 1,0 (nov+nov); 1,24 | 0,3 | 5,0 / 5,0 | 32,7 / 2,3 | 1, 2 coop, 3 |
| alphaBreak=5 callBonus=20 alphaHp=200 | 78,8 / 50,6 | 1,0 / 10,2 | 1,2 / 13,4 | 1,0 (nov+nov); 1,45 | 0,0 | 5,0 / 5,0 | 34,7 / 2,3 | 1, 2 coop, 3 |

#### ravinas: alphaBreak 1/2/3/4; sentinelaBreak 1/2/3/4

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=1 sentinelaBreak=1 | 31,2 / 19,3 | 48,5 / 17,5 | 88,1 / 22,8 | 1,0 (ego+ego); 2,00 | 1,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=1 sentinelaBreak=2 | 31,2 / 19,3 | 48,5 / 17,5 | 88,1 / 22,8 | 1,0 (ego+ego); 2,00 | 1,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=1 sentinelaBreak=3 | 31,3 / 19,3 | 49,1 / 17,5 | 88,2 / 22,8 | 1,0 (ego+ego); 2,00 | 1,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=1 sentinelaBreak=4 | 31,3 / 19,3 | 49,1 / 17,5 | 88,2 / 22,8 | 1,0 (ego+ego); 2,00 | 1,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 sentinelaBreak=1 | 31,2 / 19,3 | 48,5 / 17,5 | 88,1 / 22,8 | 1,0 (ego+ego); 2,00 | 1,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 sentinelaBreak=2 | 31,2 / 19,3 | 48,5 / 17,5 | 88,1 / 22,8 | 1,0 (ego+ego); 2,00 | 1,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 sentinelaBreak=3 | 31,3 / 19,3 | 49,1 / 17,5 | 88,2 / 22,8 | 1,0 (ego+ego); 2,00 | 1,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 sentinelaBreak=4 | 31,3 / 19,3 | 49,1 / 17,5 | 88,2 / 22,8 | 1,0 (ego+ego); 2,00 | 1,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=3 sentinelaBreak=1 | 35,7 / 20,1 | 40,4 / 7,6 | 78,0 / 10,0 | 1,0 (ego+ego); 2,00 | 2,3 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=3 sentinelaBreak=2 | 35,7 / 20,1 | 40,4 / 7,6 | 78,0 / 10,0 | 1,0 (ego+ego); 2,00 | 2,3 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=3 sentinelaBreak=3 | 36,0 / 20,1 | 41,0 / 7,6 | 77,9 / 10,0 | 1,0 (ego+ego); 2,00 | 2,3 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=3 sentinelaBreak=4 | 36,1 / 20,1 | 40,2 / 7,6 | 77,1 / 10,0 | 1,0 (ego+ego); 2,00 | 2,3 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=4 sentinelaBreak=1 | 46,3 / 20,8 | 16,8 / 0,5 | 33,1 / 0,7 | 1,0 (ego+ego); 2,00 | 3,3 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=4 sentinelaBreak=2 | 46,3 / 20,8 | 16,8 / 0,5 | 33,1 / 0,7 | 1,0 (ego+ego); 2,00 | 3,3 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=4 sentinelaBreak=3 | 46,7 / 20,8 | 17,4 / 0,5 | 33,5 / 0,7 | 1,0 (ego+ego); 2,00 | 3,3 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=4 sentinelaBreak=4 | 46,8 / 20,8 | 16,6 / 0,5 | 32,3 / 0,7 | 1,0 (ego+ego); 2,00 | 3,3 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |

#### rastros: sentinelaBreak 1/2/3; cover 0/14/40/100

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| sentinelaBreak=1 cover=0 | 21,5 / 7,8 | 5,1 / 15,4 | 77,8 / 100,0 | 0,0 (coop+coop); 0,08 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |
| sentinelaBreak=1 cover=14 | 22,1 / 7,8 | 5,1 / 15,4 | 77,8 / 100,0 | 0,0 (coop+coop); 0,08 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |
| sentinelaBreak=1 cover=40 | 23,1 / 7,8 | 5,1 / 7,7 | 77,8 / 100,0 | 0,0 (coop+coop); 0,08 | — | 4,0 / 4,0 | 0,0 / 0,0 | 2 coop, 3 |
| sentinelaBreak=1 cover=100 | 23,8 / 8,2 | 5,1 / 7,7 | 77,8 / 100,0 | 0,0 (coop+coop); 0,08 | — | 4,0 / 4,0 | 0,0 / 0,0 | 2 coop, 3 |
| sentinelaBreak=2 cover=0 | 21,5 / 7,8 | 5,1 / 15,4 | 77,8 / 100,0 | 0,0 (coop+coop); 0,08 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |
| sentinelaBreak=2 cover=14 | 22,1 / 7,8 | 5,1 / 15,4 | 77,8 / 100,0 | 0,0 (coop+coop); 0,08 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |
| sentinelaBreak=2 cover=40 | 23,1 / 7,8 | 5,1 / 7,7 | 77,8 / 100,0 | 0,0 (coop+coop); 0,08 | — | 4,0 / 4,0 | 0,0 / 0,0 | 2 coop, 3 |
| sentinelaBreak=2 cover=100 | 23,8 / 8,2 | 5,1 / 7,7 | 77,8 / 100,0 | 0,0 (coop+coop); 0,08 | — | 4,0 / 4,0 | 0,0 / 0,0 | 2 coop, 3 |
| sentinelaBreak=3 cover=0 | 21,9 / 7,8 | 1,5 / 15,4 | 28,6 / 100,0 | 0,0 (coop+coop); 0,08 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |
| sentinelaBreak=3 cover=14 | 22,6 / 7,8 | 1,5 / 15,4 | 28,6 / 100,0 | 0,0 (coop+coop); 0,08 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |
| sentinelaBreak=3 cover=40 | 23,7 / 7,8 | 1,5 / 7,7 | 28,6 / 100,0 | 0,0 (coop+coop); 0,08 | — | 4,0 / 4,0 | 0,0 / 0,0 | 2 coop, 3 |
| sentinelaBreak=3 cover=100 | 24,4 / 8,3 | 1,5 / 0,0 | 28,6 / 0,0 | 0,0 (coop+coop); 0,08 | — | 4,0 / 4,0 | 0,0 / 0,0 | 2 coop, 3 |

#### sentinela: marco 1/2/3/4/5/6/7/8

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| marco=1 | 45,5 / 23,5 | 83,3 / 91,8 | 98,2 / 100,0 | 1,0 (coop+coop); 1,03 | — | 5,0 / 5,0 | 0,0 / 0,0 | 2 ego |
| marco=2 | 45,5 / 23,5 | 83,3 / 91,8 | 98,2 / 100,0 | 1,0 (coop+coop); 1,03 | — | 5,0 / 5,0 | 0,0 / 0,0 | 2 ego |
| marco=3 | 47,1 / 23,5 | 77,1 / 89,0 | 92,3 / 100,0 | 1,0 (coop+coop); 1,03 | — | 5,0 / 5,0 | 0,0 / 0,0 | 2 ego |
| marco=4 | 49,5 / 23,5 | 46,6 / 84,9 | 59,2 / 99,0 | 1,0 (coop+coop); 1,04 | — | 5,0 / 5,0 | 0,0 / 0,0 | 2 coop, 2 ego |
| marco=5 | 52,9 / 25,9 | 14,5 / 29,9 | 17,9 / 36,2 | 1,0 (coop+coop); 1,04 | — | 5,0 / 5,0 | 0,0 / 0,0 | 2 coop |
| marco=6 | 54,0 / 27,9 | 1,6 / 3,0 | 2,0 / 3,6 | 1,0 (coop+coop); 1,04 | — | 5,0 / 5,0 | 0,0 / 0,0 | 2 coop |
| marco=7 | 54,1 / 28,2 | 0,0 / 0,0 | 0,0 / 0,0 | 1,0 (coop+coop); 1,04 | — | 5,0 / 5,0 | 0,0 / 0,0 | 2 coop |
| marco=8 | 54,1 / 28,2 | 0,0 / 0,0 | 0,0 / 0,0 | 1,0 (coop+coop); 1,04 | — | 5,0 / 5,0 | 0,0 / 0,0 | 2 coop |

#### kael: juizo 1/2/3/4/5/6/7/8/99

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=1 | 38,6 / 12,9 | 86,3 / 90,7 | 97,0 / 99,8 | 2,0 (coop+coop); 2,55 | — | 7,0 / 7,0 | 0,0 / 0,0 | 1, 2 ego |
| juizo=2 | 38,6 / 12,9 | 86,3 / 90,7 | 97,0 / 99,8 | 2,0 (coop+coop); 2,55 | — | 7,0 / 7,0 | 0,0 / 0,0 | 1, 2 ego |
| juizo=3 | 38,6 / 13,1 | 78,6 / 87,6 | 92,6 / 99,8 | 2,0 (coop+coop); 2,55 | — | 7,0 / 7,0 | 0,0 / 0,0 | 1, 2 ego |
| juizo=4 | 43,8 / 13,1 | 46,4 / 81,3 | 56,2 / 97,1 | 2,0 (coop+coop); 2,56 | — | 7,0 / 7,0 | 0,0 / 0,0 | 1, 2 coop, 2 ego |
| juizo=5 | 46,6 / 15,9 | 33,6 / 41,0 | 40,0 / 49,1 | 2,0 (coop+coop); 2,55 | — | 7,0 / 7,0 | 0,0 / 0,0 | 1, 2 coop |
| juizo=6 | 49,9 / 19,2 | 9,3 / 7,2 | 11,0 / 8,7 | 2,0 (coop+coop); 2,56 | — | 7,0 / 7,0 | 0,0 / 0,0 | 1, 2 coop |
| juizo=7 | 50,6 / 19,8 | 0,0 / 0,0 | 0,0 / 0,0 | 2,0 (coop+coop); 2,59 | — | 7,0 / 7,0 | 0,0 / 0,0 | 1, 2 coop |
| juizo=8 | 50,6 / 19,8 | 0,0 / 0,0 | 0,0 / 0,0 | 2,0 (coop+coop); 2,59 | — | 7,0 / 7,0 | 0,0 / 0,0 | 1, 2 coop |
| juizo=99 | 50,6 / 19,8 | 0,0 / 0,0 | 0,0 / 0,0 | 2,0 (coop+coop); 2,59 | — | 7,0 / 7,0 | 0,0 / 0,0 | 1, 2 coop |


Tempo: 196,4 s.

## Rodada 2: as 3 técnicas em Kael, J.4 e J.5

Sementes 1 a 2400 (2400). Tarefas: parity3.

| Técnica | Regras | Derrota em Kael com a carta-base | Com a técnica | Δ | Turnos: base → técnica | N |
|---|---|---|---|---|---|---|
| Onda do Sol Nascente | 5.0-J.4 | 28,5% [26,7; 30,3] | 26,8% [25,0; 28,6] | -1,7 pp [-3,3; -0,1] | 7,41 → 7,10 | 2400 |
| Dragão do Crepúsculo | 5.0-J.4 | 28,5% [26,7; 30,3] | 27,6% [25,8; 29,4] | -0,9 pp [-2,7; 1,0] | 7,41 → 7,25 | 2400 |
| Transmutação de Batalha | 5.0-J.4 | 28,5% [26,7; 30,3] | 29,4% [27,6; 31,2] | 0,9 pp [-0,5; 2,4] | 7,41 → 7,95 | 2400 |
| Onda do Sol Nascente | 5.0-J.5 | 11,5% [10,3; 12,9] | 19,3% [17,8; 20,9] | 7,8 pp [6,3; 9,2] | 7,57 → 7,18 | 2400 |
| Dragão do Crepúsculo | 5.0-J.5 | 11,5% [10,3; 12,9] | 21,3% [19,7; 23,0] | 9,8 pp [8,1; 11,3] | 7,57 → 7,30 | 2400 |
| Transmutação de Batalha | 5.0-J.5 | 11,5% [10,3; 12,9] | 10,5% [9,4; 11,8] | -1,0 pp [-2,1; 0,0] | 7,57 → 7,92 | 2400 |

Tempo: 58,7 s.

## Rodada 3: extremos em rastros, caravana, ravinas e vila

Sementes 100001 a 100300 (300). Tarefas: grid.

#### rastros: strike 0/14/40/70; heavy 20/60

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| strike=0 heavy=20 | 17,8 / 7,5 | 5,1 / 11,1 | 77,8 / 100,0 | 0,0 (coop+coop); 0,09 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |
| strike=0 heavy=60 | 18,1 / 7,5 | 5,8 / 11,1 | 72,7 / 100,0 | 0,0 (coop+coop); 0,09 | — | 4,0 / 4,0 | 0,0 / 0,0 | 2 coop, 3 |
| strike=14 heavy=20 | 22,1 / 7,8 | 5,1 / 15,4 | 77,8 / 100,0 | 0,0 (coop+coop); 0,08 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |
| strike=14 heavy=60 | 22,4 / 7,8 | 5,9 / 15,4 | 80,0 / 100,0 | 0,0 (coop+coop); 0,08 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |
| strike=40 heavy=20 | 29,5 / 8,6 | 5,1 / 15,4 | 70,0 / 100,0 | 0,0 (coop+coop); 0,08 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |
| strike=40 heavy=60 | 30,0 / 8,6 | 5,9 / 15,4 | 80,0 / 100,0 | 0,0 (coop+coop); 0,08 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |
| strike=70 heavy=20 | 28,1 / 9,7 | 4,0 / 15,4 | 75,0 / 66,7 | 0,0 (ego+ego); 0,08 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |
| strike=70 heavy=60 | 28,9 / 9,7 | 4,0 / 15,4 | 54,5 / 66,7 | 0,0 (ego+ego); 0,08 | — | 4,0 / 4,0 | 0,0 / 0,0 | 2 coop, 3 |

#### caravana: alphaBreak 2/3; callBonus 20/30/40; alphaHp 120/160

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=2 callBonus=20 alphaHp=120 | 48,2 / 48,5 | 53,6 / 7,0 | 76,7 / 10,4 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 7,0 / 1,3 | 3 |
| alphaBreak=2 callBonus=20 alphaHp=160 | 49,3 / 49,3 | 57,9 / 22,2 | 77,8 / 28,7 | 1,0 (nov+nov); 1,00 | 0,0 | 5,0 / 5,0 | 8,0 / 1,7 | 3 |
| alphaBreak=2 callBonus=30 alphaHp=120 | 49,6 / 64,9 | 55,3 / 3,5 | 76,3 / 4,5 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 9,3 / 12,0 | 3 |
| alphaBreak=2 callBonus=30 alphaHp=160 | 50,5 / 66,6 | 58,2 / 11,7 | 78,2 / 14,2 | 1,0 (nov+nov); 1,00 | 0,0 | 5,0 / 5,0 | 9,3 / 11,7 | 3 |
| alphaBreak=2 callBonus=40 alphaHp=120 | 50,7 / 76,3 | 56,6 / 1,2 | 77,4 / 1,4 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 13,7 / 26,0 | 3 |
| alphaBreak=2 callBonus=40 alphaHp=160 | 51,7 / 78,5 | 60,1 / 6,3 | 78,7 / 7,4 | 1,0 (nov+nov); 1,00 | 0,0 | 5,0 / 5,0 | 15,0 / 26,7 | 3 |
| alphaBreak=3 callBonus=20 alphaHp=120 | 48,8 / 48,5 | 51,3 / 3,0 | 74,7 / 4,6 | 1,0 (nov+nov); 1,00 | 5,0 | 5,0 / 5,0 | 7,0 / 2,0 | 1, 3 |
| alphaBreak=3 callBonus=20 alphaHp=160 | 51,7 / 49,3 | 56,9 / 16,1 | 76,5 / 22,5 | 1,0 (nov+nov); 1,00 | 0,0 | 5,0 / 5,0 | 7,3 / 2,3 | 1, 3 |
| alphaBreak=3 callBonus=30 alphaHp=120 | 51,5 / 64,9 | 51,9 / 1,0 | 70,9 / 1,4 | 1,0 (nov+nov); 1,00 | 5,0 | 5,0 / 5,0 | 11,7 / 13,7 | 3 |
| alphaBreak=3 callBonus=30 alphaHp=160 | 54,2 / 66,6 | 55,5 / 7,9 | 74,3 / 10,0 | 1,0 (nov+nov); 1,01 | 0,0 | 5,0 / 5,0 | 12,3 / 15,3 | 3 |
| alphaBreak=3 callBonus=40 alphaHp=120 | 54,1 / 76,3 | 49,4 / 0,3 | 68,9 / 0,4 | 1,0 (nov+nov); 1,00 | 5,0 | 5,0 / 5,0 | 16,3 / 24,7 | 2 coop, 3 |
| alphaBreak=3 callBonus=40 alphaHp=160 | 57,0 / 78,5 | 53,3 / 3,6 | 70,2 / 4,3 | 1,0 (nov+nov); 1,00 | 0,0 | 5,0 / 5,0 | 21,0 / 31,3 | 3 |

#### caravana: alphaBreak 2/3; bite 4/20; callBonus 3/20

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=2 bite=4 callBonus=3 | 28,9 / 18,1 | 61,1 / 8,5 | 88,4 / 13,0 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=2 bite=4 callBonus=20 | 33,5 / 35,2 | 55,6 / 8,9 | 81,9 / 13,5 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 0,7 / 0,0 | 3 |
| alphaBreak=2 bite=20 callBonus=3 | 51,2 / 43,5 | 60,7 / 8,9 | 87,5 / 13,2 | 1,0 (nov+nov); 1,00 | 26,3 | 5,0 / 5,0 | 0,3 / 0,0 | 1, 3, 4 |
| alphaBreak=2 bite=20 callBonus=20 | 57,2 / 69,5 | 56,1 / 3,0 | 79,1 / 3,8 | 1,0 (nov+nov); 1,00 | 23,7 | 5,0 / 5,0 | 8,7 / 0,3 | 3 |
| alphaBreak=3 bite=4 callBonus=3 | 31,8 / 18,1 | 51,5 / 4,4 | 76,2 / 7,1 | 1,0 (nov+nov); 1,00 | 5,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=3 bite=4 callBonus=20 | 35,1 / 35,2 | 52,5 / 4,2 | 79,4 / 6,8 | 1,0 (nov+nov); 1,00 | 5,0 | 5,0 / 5,0 | 0,3 / 0,3 | 3 |
| alphaBreak=3 bite=20 callBonus=3 | 52,6 / 43,5 | 50,5 / 3,8 | 76,3 / 6,1 | 1,0 (nov+nov); 1,00 | 38,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3, 4 |
| alphaBreak=3 bite=20 callBonus=20 | 59,1 / 69,5 | 50,7 / 0,7 | 72,2 / 0,9 | 1,0 (nov+nov); 1,00 | 37,7 | 5,0 / 5,0 | 11,7 / 0,7 | 3, 4 |

#### caravana: alphaBreak 2/3/5; alphaHp 240/280/320

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=2 alphaHp=240 | 42,7 / 29,2 | 82,5 / 47,0 | 92,0 / 48,5 | 1,0 (nov+nov); 1,40 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=2 alphaHp=280 | 43,0 / 29,2 | 86,7 / 48,8 | 92,4 / 49,4 | 2,0 (coop+coop); 1,80 | 0,0 | 6,0 / 6,0 | 0,0 / 0,0 | 1, 5 |
| alphaBreak=2 alphaHp=320 | 43,3 / 29,3 | 88,7 / 49,1 | 92,6 / 49,7 | 2,0 (coop+coop); 1,96 | 0,0 | 6,0 / 6,0 | 0,0 / 0,0 | 1, 5 |
| alphaBreak=3 alphaHp=240 | 45,6 / 29,2 | 63,1 / 45,3 | 82,7 / 47,6 | 1,0 (nov+nov); 1,40 | 0,0 | 6,0 / 5,0 | 0,0 / 0,0 | 1, 3, 5 |
| alphaBreak=3 alphaHp=280 | 45,9 / 29,2 | 72,6 / 47,3 | 84,9 / 48,6 | 2,0 (coop+coop); 1,79 | 0,0 | 6,0 / 6,0 | 0,0 / 0,0 | 1, 5 |
| alphaBreak=3 alphaHp=320 | 46,2 / 29,3 | 80,3 / 48,4 | 86,4 / 49,4 | 2,0 (coop+coop); 1,97 | 0,0 | 6,0 / 6,0 | 0,0 / 0,0 | 1, 5 |
| alphaBreak=5 alphaHp=240 | 54,7 / 29,5 | 8,5 / 22,5 | 11,1 / 25,5 | 1,0 (nov+nov); 1,41 | 0,0 | 6,0 / 5,0 | 0,0 / 0,0 | 1, 2 coop, 3, 5 |
| alphaBreak=5 alphaHp=280 | 54,9 / 29,5 | 8,6 / 27,2 | 11,3 / 28,5 | 2,0 (coop+coop); 1,79 | 0,0 | 6,0 / 6,0 | 0,0 / 0,0 | 1, 2 coop, 5 |
| alphaBreak=5 alphaHp=320 | 55,0 / 29,6 | 13,5 / 28,4 | 15,6 / 29,5 | 2,0 (coop+coop); 1,97 | 0,0 | 6,0 / 6,0 | 0,0 / 0,0 | 1, 2 coop, 5 |

#### ravinas: alphaBreak 2/3; alphaHp 144/170/200; callBonus 0/4/12

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=2 alphaHp=144 callBonus=0 | 30,7 / 17,8 | 49,1 / 17,5 | 88,2 / 22,8 | 1,0 (ego+ego); 2,00 | 1,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 alphaHp=144 callBonus=4 | 31,3 / 19,3 | 49,1 / 17,5 | 88,2 / 22,8 | 1,0 (ego+ego); 2,00 | 1,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 alphaHp=144 callBonus=12 | 31,0 / 22,6 | 48,5 / 17,5 | 88,3 / 22,8 | 1,0 (ego+ego); 2,00 | 2,0 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 alphaHp=170 callBonus=0 | 31,6 / 18,7 | 52,3 / 20,7 | 89,3 / 29,8 | 2,0 (coop+coop); 2,02 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | **nenhum** |
| alphaBreak=2 alphaHp=170 callBonus=4 | 32,1 / 20,1 | 52,3 / 20,5 | 89,3 / 29,6 | 2,0 (coop+coop); 2,02 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | **nenhum** |
| alphaBreak=2 alphaHp=170 callBonus=12 | 31,8 / 23,4 | 50,9 / 20,5 | 89,3 / 29,6 | 2,0 (coop+coop); 2,02 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | **nenhum** |
| alphaBreak=2 alphaHp=200 callBonus=0 | 31,9 / 19,4 | 55,2 / 27,7 | 90,0 / 39,8 | 2,0 (coop+coop); 2,14 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | **nenhum** |
| alphaBreak=2 alphaHp=200 callBonus=4 | 32,4 / 20,8 | 55,2 / 27,9 | 90,0 / 39,9 | 2,0 (coop+coop); 2,14 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | **nenhum** |
| alphaBreak=2 alphaHp=200 callBonus=12 | 32,1 / 24,1 | 54,0 / 28,1 | 90,0 / 40,1 | 2,0 (coop+coop); 2,14 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | **nenhum** |
| alphaBreak=3 alphaHp=144 callBonus=0 | 35,0 / 18,5 | 41,0 / 7,6 | 77,9 / 10,0 | 1,0 (ego+ego); 2,00 | 2,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=3 alphaHp=144 callBonus=4 | 36,0 / 20,1 | 41,0 / 7,6 | 77,9 / 10,0 | 1,0 (ego+ego); 2,00 | 2,3 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=3 alphaHp=144 callBonus=12 | 35,4 / 23,7 | 40,6 / 7,6 | 77,7 / 10,0 | 1,0 (ego+ego); 2,00 | 2,3 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=3 alphaHp=170 callBonus=0 | 36,2 / 19,4 | 43,4 / 8,6 | 79,3 / 13,2 | 2,0 (coop+coop); 2,02 | 1,0 | 5,0 / 5,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=3 alphaHp=170 callBonus=4 | 37,2 / 21,0 | 43,5 / 8,6 | 79,3 / 13,2 | 2,0 (coop+coop); 2,02 | 1,0 | 5,0 / 5,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=3 alphaHp=170 callBonus=12 | 36,5 / 24,6 | 43,3 / 8,6 | 79,3 / 13,2 | 2,0 (coop+coop); 2,02 | 1,0 | 5,0 / 5,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=3 alphaHp=200 callBonus=0 | 36,7 / 20,1 | 47,4 / 15,2 | 80,6 / 23,9 | 2,0 (coop+coop); 2,14 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=3 alphaHp=200 callBonus=4 | 37,7 / 21,8 | 47,4 / 15,2 | 80,6 / 23,9 | 2,0 (coop+coop); 2,14 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=3 alphaHp=200 callBonus=12 | 37,1 / 25,3 | 47,3 / 15,6 | 80,5 / 24,4 | 2,0 (coop+coop); 2,14 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 2 coop |

#### ravinas: alphaBreak 2; cover 0/18/40; strike 8/17/30; heavy 15/25

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=2 cover=0 strike=8 heavy=15 | 29,0 / 17,9 | 48,8 / 19,6 | 87,8 / 22,3 | 1,0 (ego+ego); 1,99 | 7,3 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 cover=0 strike=8 heavy=25 | 29,0 / 17,9 | 48,8 / 19,6 | 87,8 / 22,3 | 1,0 (ego+ego); 1,99 | 7,3 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 cover=0 strike=17 heavy=15 | 30,6 / 18,6 | 48,8 / 19,6 | 87,8 / 22,3 | 1,0 (ego+ego); 1,99 | 8,0 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 cover=0 strike=17 heavy=25 | 30,6 / 18,6 | 48,8 / 19,6 | 87,8 / 22,3 | 1,0 (ego+ego); 1,99 | 8,0 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 cover=0 strike=30 heavy=15 | 31,3 / 19,9 | 48,5 / 19,6 | 88,0 / 22,3 | 1,0 (ego+ego); 1,99 | 5,3 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 cover=0 strike=30 heavy=25 | 31,3 / 19,9 | 48,5 / 19,6 | 88,0 / 22,3 | 1,0 (ego+ego); 1,99 | 5,3 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 cover=18 strike=8 heavy=15 | 29,7 / 18,5 | 49,1 / 17,5 | 88,2 / 22,8 | 1,0 (ego+ego); 2,00 | 1,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 cover=18 strike=8 heavy=25 | 29,7 / 18,5 | 49,1 / 17,5 | 88,2 / 22,8 | 1,0 (ego+ego); 2,00 | 1,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 cover=18 strike=17 heavy=15 | 31,2 / 19,3 | 49,1 / 17,5 | 88,2 / 22,8 | 1,0 (ego+ego); 2,00 | 1,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 cover=18 strike=17 heavy=25 | 31,3 / 19,3 | 49,1 / 17,5 | 88,2 / 22,8 | 1,0 (ego+ego); 2,00 | 1,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 cover=18 strike=30 heavy=15 | 32,0 / 20,5 | 48,5 / 17,5 | 88,3 / 22,8 | 1,0 (ego+ego); 2,00 | 2,0 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 cover=18 strike=30 heavy=25 | 32,0 / 20,5 | 48,5 / 17,5 | 88,3 / 22,8 | 1,0 (ego+ego); 2,00 | 2,0 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 cover=40 strike=8 heavy=15 | 30,1 / 19,0 | 51,2 / 20,2 | 88,9 / 27,9 | 1,0 (ego+ego); 2,01 | 0,7 | 5,0 / 4,0 | 0,0 / 0,0 | **nenhum** |
| alphaBreak=2 cover=40 strike=8 heavy=25 | 30,2 / 19,0 | 51,2 / 20,2 | 88,9 / 27,9 | 1,0 (ego+ego); 2,01 | 0,7 | 5,0 / 4,0 | 0,0 / 0,0 | **nenhum** |
| alphaBreak=2 cover=40 strike=17 heavy=15 | 31,7 / 19,8 | 51,2 / 20,2 | 88,9 / 27,9 | 1,0 (ego+ego); 2,01 | 0,3 | 5,0 / 4,0 | 0,0 / 0,0 | **nenhum** |
| alphaBreak=2 cover=40 strike=17 heavy=25 | 31,7 / 19,8 | 51,2 / 20,2 | 88,9 / 27,9 | 1,0 (ego+ego); 2,01 | 0,3 | 5,0 / 4,0 | 0,0 / 0,0 | **nenhum** |
| alphaBreak=2 cover=40 strike=30 heavy=15 | 32,5 / 21,0 | 50,7 / 20,2 | 89,0 / 27,9 | 1,0 (ego+ego); 2,01 | 0,7 | 5,0 / 4,0 | 0,0 / 0,0 | **nenhum** |
| alphaBreak=2 cover=40 strike=30 heavy=25 | 32,5 / 21,0 | 50,7 / 20,2 | 89,0 / 27,9 | 1,0 (ego+ego); 2,01 | 0,7 | 5,0 / 4,0 | 0,0 / 0,0 | **nenhum** |

#### ravinas: alphaBreak 2; bite 14/22/30

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=2 bite=14 | 20,9 / 10,8 | 49,1 / 17,5 | 88,2 / 22,8 | 1,0 (ego+ego); 2,00 | 1,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 bite=22 | 31,3 / 19,3 | 49,1 / 17,5 | 88,2 / 22,8 | 1,0 (ego+ego); 2,00 | 1,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 bite=30 | 40,5 / 28,5 | 49,2 / 17,5 | 88,0 / 22,8 | 1,0 (ego+ego); 2,00 | 2,0 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |

#### vila: alphaBreak 3; alphaHp 110/120/140; bite 8/12/16

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=3 alphaHp=110 bite=8 | 22,5 / 8,9 | 62,1 / 33,0 | 76,0 / 33,0 | 1,0 (coop+coop); 1,00 | 14,0 | 4,0 / 3,0 | 0,0 / 0,0 | **nenhum** |
| alphaBreak=3 alphaHp=110 bite=12 | 27,8 / 12,9 | 62,1 / 33,0 | 76,0 / 33,0 | 1,0 (coop+coop); 1,00 | 14,0 | 4,0 / 3,5 | 0,0 / 0,0 | **nenhum** |
| alphaBreak=3 alphaHp=110 bite=16 | 33,0 / 17,5 | 61,5 / 33,0 | 76,0 / 33,0 | 1,0 (coop+coop); 1,00 | 54,0 | 4,0 / 4,0 | 0,0 / 0,0 | 4 |
| alphaBreak=3 alphaHp=120 bite=8 | 23,1 / 9,1 | 58,0 / 32,6 | 76,1 / 32,7 | 1,0 (coop+coop); 1,00 | 5,0 | 4,0 / 4,0 | 0,0 / 0,0 | **nenhum** |
| alphaBreak=3 alphaHp=120 bite=12 | 28,9 / 13,4 | 58,0 / 32,6 | 76,1 / 32,7 | 1,0 (coop+coop); 1,00 | 5,0 | 4,0 / 4,0 | 0,0 / 0,0 | **nenhum** |
| alphaBreak=3 alphaHp=120 bite=16 | 34,5 / 18,1 | 57,4 / 32,6 | 76,1 / 32,7 | 1,0 (coop+coop); 1,00 | 5,0 | 4,0 / 4,0 | 0,0 / 0,0 | **nenhum** |
| alphaBreak=3 alphaHp=140 bite=8 | 24,0 / 9,3 | 49,8 / 31,9 | 76,5 / 32,7 | 1,0 (ego+ego); 1,00 | 0,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=3 alphaHp=140 bite=12 | 30,5 / 13,6 | 49,8 / 31,9 | 76,5 / 32,7 | 1,0 (ego+ego); 1,00 | 0,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=3 alphaHp=140 bite=16 | 36,9 / 18,5 | 50,3 / 31,9 | 76,7 / 32,7 | 1,0 (ego+ego); 1,00 | 0,7 | 5,0 / 4,0 | 0,0 / 0,0 | **nenhum** |


Tempo: 107,4 s.

## Rodada 4: limites e ordem trocada com outros números

Sementes 100001 a 100300 (300). Tarefas: grid.

#### caravana: alphaBreak 2; bite 4/8; callBonus 12/16/18/20/24

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=2 bite=4 callBonus=12 | 31,7 / 26,9 | 58,0 / 8,9 | 83,7 / 13,5 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=2 bite=4 callBonus=16 | 30,8 / 31,2 | 60,0 / 8,9 | 84,4 / 13,5 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 0,7 / 0,0 | 3 |
| alphaBreak=2 bite=4 callBonus=18 | 31,5 / 33,1 | 58,5 / 8,9 | 82,8 / 13,5 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 0,7 / 0,0 | 3 |
| alphaBreak=2 bite=4 callBonus=20 | 33,5 / 35,2 | 55,6 / 8,9 | 81,9 / 13,5 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 0,7 / 0,0 | 3 |
| alphaBreak=2 bite=4 callBonus=24 | 35,5 / 39,9 | 55,5 / 8,1 | 79,7 / 12,3 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 3,0 / 0,7 | 3 |
| alphaBreak=2 bite=8 callBonus=12 | 36,3 / 32,5 | 59,4 / 9,3 | 84,3 / 14,0 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 0,7 / 0,0 | 1, 3 |
| alphaBreak=2 bite=8 callBonus=16 | 37,3 / 36,6 | 58,3 / 9,3 | 82,7 / 14,0 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 0,7 / 0,3 | 1, 3 |
| alphaBreak=2 bite=8 callBonus=18 | 39,6 / 38,5 | 55,2 / 9,1 | 81,7 / 13,6 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 0,7 / 0,3 | 1, 3 |
| alphaBreak=2 bite=8 callBonus=20 | 40,5 / 41,3 | 54,7 / 8,3 | 80,2 / 12,4 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 2,3 / 1,0 | 3 |
| alphaBreak=2 bite=8 callBonus=24 | 41,6 / 48,1 | 55,3 / 6,7 | 79,0 / 9,6 | 1,0 (nov+nov); 1,00 | 1,3 | 5,0 / 5,0 | 6,3 / 1,7 | 3 |

#### caravana: alphaBreak 2; alphaHp 250/260/270; bite 4/12; callBonus 3/20

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=2 alphaHp=250 bite=4 callBonus=3 | 29,2 / 18,2 | 84,8 / 46,2 | 92,7 / 48,0 | 2,0 (coop+coop); 1,52 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1 |
| alphaBreak=2 alphaHp=250 bite=4 callBonus=20 | 33,8 / 35,4 | 79,2 / 45,9 | 86,7 / 47,8 | 2,0 (coop+coop); 1,52 | 0,0 | 6,0 / 6,0 | 1,0 / 0,3 | 5 |
| alphaBreak=2 alphaHp=250 bite=12 callBonus=3 | 42,7 / 29,2 | 84,4 / 47,5 | 92,3 / 48,7 | 2,0 (coop+coop); 1,51 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1 |
| alphaBreak=2 alphaHp=250 bite=12 callBonus=20 | 49,5 / 49,8 | 76,7 / 40,9 | 82,5 / 42,0 | 2,0 (coop+coop); 1,52 | 0,0 | 6,0 / 6,0 | 8,3 / 2,3 | 5 |
| alphaBreak=2 alphaHp=260 bite=4 callBonus=3 | 29,2 / 18,2 | 85,2 / 46,3 | 92,6 / 48,1 | 2,0 (coop+coop); 1,63 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1 |
| alphaBreak=2 alphaHp=260 bite=4 callBonus=20 | 33,9 / 35,4 | 80,0 / 46,1 | 86,5 / 47,8 | 2,0 (coop+coop); 1,63 | 0,0 | 6,0 / 6,0 | 1,3 / 0,3 | 5 |
| alphaBreak=2 alphaHp=260 bite=12 callBonus=3 | 42,8 / 29,2 | 85,3 / 47,7 | 92,3 / 48,8 | 2,0 (coop+coop); 1,63 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1 |
| alphaBreak=2 alphaHp=260 bite=12 callBonus=20 | 49,6 / 49,9 | 77,5 / 41,1 | 82,7 / 42,0 | 2,0 (coop+coop); 1,63 | 0,0 | 6,0 / 6,0 | 8,3 / 2,7 | 5 |
| alphaBreak=2 alphaHp=270 bite=4 callBonus=3 | 29,2 / 18,2 | 86,2 / 47,2 | 92,5 / 48,5 | 2,0 (coop+coop); 1,73 | 0,0 | 5,0 / 6,0 | 0,0 / 0,0 | 1, 5 |
| alphaBreak=2 alphaHp=270 bite=4 callBonus=20 | 33,9 / 35,4 | 80,7 / 46,6 | 86,6 / 48,1 | 2,0 (coop+coop); 1,73 | 0,0 | 6,0 / 6,0 | 1,7 / 0,3 | 5 |
| alphaBreak=2 alphaHp=270 bite=12 callBonus=3 | 42,9 / 29,2 | 86,4 / 48,2 | 92,4 / 49,1 | 2,0 (coop+coop); 1,73 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1 |
| alphaBreak=2 alphaHp=270 bite=12 callBonus=20 | 49,6 / 49,9 | 78,4 / 41,2 | 82,9 / 42,2 | 2,0 (coop+coop); 1,73 | 0,0 | 6,0 / 6,0 | 8,7 / 2,7 | 5 |

#### ravinas: alphaBreak 2; alphaHp 150/155/160/165

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=2 alphaHp=150 | 31,5 / 19,5 | 48,9 / 17,0 | 88,3 / 23,1 | 1,0 (ego+ego); 2,00 | 1,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 alphaHp=155 | 31,8 / 19,6 | 49,4 / 18,0 | 88,6 / 24,6 | 1,0 (ego+ego); 2,00 | 1,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 alphaHp=160 | 31,9 / 19,8 | 50,1 / 18,5 | 88,8 / 26,0 | 1,0 (ego+ego); 2,00 | 1,0 | 5,0 / 4,0 | 0,0 / 0,0 | **nenhum** |
| alphaBreak=2 alphaHp=165 | 32,0 / 19,9 | 51,5 / 19,5 | 89,1 / 27,6 | 2,0 (coop+coop); 2,01 | 0,7 | 5,0 / 5,0 | 0,0 / 0,0 | **nenhum** |

#### ravinas: alphaBreak 2; cover 22/26/30/36

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=2 cover=22 | 31,3 / 19,4 | 49,3 / 17,5 | 88,3 / 23,1 | 1,0 (ego+ego); 2,00 | 1,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 cover=26 | 31,4 / 19,5 | 49,7 / 17,3 | 88,4 / 23,4 | 1,0 (ego+ego); 2,00 | 0,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 cover=30 | 31,6 / 19,6 | 49,9 / 18,7 | 88,5 / 25,1 | 1,0 (ego+ego); 2,00 | 0,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 cover=36 | 31,7 / 19,7 | 50,7 / 18,9 | 88,7 / 26,3 | 1,0 (ego+ego); 2,01 | 0,3 | 5,0 / 4,0 | 0,0 / 0,0 | **nenhum** |

#### rastros: opens 1; sentinelaBreak 2/3/4; cover 14/40

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| sentinelaBreak=2 cover=14 (abre no Golpe) | 26,8 / 14,5 | 44,7 / 45,5 | 83,0 / 98,5 | 1,0 (coop+coop); 0,99 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop |
| sentinelaBreak=2 cover=40 (abre no Golpe) | 26,8 / 14,5 | 44,6 / 45,5 | 83,0 / 98,5 | 1,0 (coop+coop); 0,99 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop |
| sentinelaBreak=3 cover=14 (abre no Golpe) | 27,6 / 14,5 | 23,4 / 13,5 | 61,6 / 92,9 | 1,0 (coop+coop); 0,99 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop |
| sentinelaBreak=3 cover=40 (abre no Golpe) | 27,6 / 14,5 | 23,3 / 13,5 | 61,6 / 92,9 | 1,0 (coop+coop); 0,99 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop |
| sentinelaBreak=4 cover=14 (abre no Golpe) | 29,4 / 14,7 | 2,4 / 3,1 | 7,3 / 56,3 | 1,0 (coop+coop); 0,99 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop |
| sentinelaBreak=4 cover=40 (abre no Golpe) | 29,4 / 14,7 | 2,4 / 3,1 | 7,3 / 56,3 | 1,0 (coop+coop); 0,99 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop |

#### rastros: opens 1; sentinelaBreak 2; strike 8/20; heavy 14/30

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| sentinelaBreak=2 strike=8 heavy=14 (abre no Golpe) | 22,8 / 11,5 | 44,7 / 45,5 | 83,0 / 98,5 | 1,0 (coop+coop); 0,99 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop |
| sentinelaBreak=2 strike=8 heavy=30 (abre no Golpe) | 23,6 / 11,5 | 44,7 / 45,5 | 83,0 / 98,5 | 1,0 (coop+coop); 0,99 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop |
| sentinelaBreak=2 strike=20 heavy=14 (abre no Golpe) | 30,0 / 17,8 | 44,7 / 45,5 | 83,0 / 98,5 | 1,0 (coop+coop); 0,99 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop |
| sentinelaBreak=2 strike=20 heavy=30 (abre no Golpe) | 30,7 / 17,9 | 44,7 / 45,5 | 83,0 / 98,5 | 1,0 (coop+coop); 0,99 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop |

#### ravinas: opens 1; alphaBreak 2/3; sentinelaBreak 2/3; alphaHp 144/170

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=2 sentinelaBreak=2 alphaHp=144 (abre no Golpe) | 36,2 / 24,4 | 48,0 / 20,3 | 87,1 / 24,6 | 1,0 (ego+ego); 2,03 | 0,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 sentinelaBreak=2 alphaHp=170 (abre no Golpe) | 37,4 / 25,3 | 47,7 / 17,7 | 87,5 / 25,6 | 1,0 (ego+ego); 2,17 | 0,0 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 sentinelaBreak=3 alphaHp=144 (abre no Golpe) | 37,3 / 24,4 | 42,3 / 20,0 | 85,6 / 24,3 | 1,0 (ego+ego); 2,03 | 0,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=2 sentinelaBreak=3 alphaHp=170 (abre no Golpe) | 38,5 / 25,3 | 43,4 / 17,5 | 86,4 / 25,2 | 1,0 (ego+ego); 2,17 | 0,0 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=3 sentinelaBreak=2 alphaHp=144 (abre no Golpe) | 39,3 / 25,1 | 48,8 / 10,4 | 80,9 / 12,7 | 1,0 (ego+ego); 2,03 | 0,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=3 sentinelaBreak=2 alphaHp=170 (abre no Golpe) | 40,5 / 26,1 | 48,4 / 8,9 | 81,4 / 13,0 | 1,0 (ego+ego); 2,17 | 0,0 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=3 sentinelaBreak=3 alphaHp=144 (abre no Golpe) | 40,3 / 25,1 | 42,4 / 10,4 | 77,5 / 12,7 | 1,0 (ego+ego); 2,03 | 0,7 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |
| alphaBreak=3 sentinelaBreak=3 alphaHp=170 (abre no Golpe) | 41,6 / 26,1 | 43,2 / 8,9 | 78,5 / 13,0 | 1,0 (ego+ego); 2,17 | 0,0 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |


Tempo: 68,5 s.

## Rodada 5: caravana, janela entre os critérios 1, 3 e 5

Sementes 100001 a 100300 (300). Tarefas: grid.

#### caravana: alphaBreak 2; alphaHp 242/246/250; bite 0/4; callBonus 14/16/18

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=2 alphaHp=242 bite=0 callBonus=14 | 25,0 / 23,7 | 81,8 / 45,5 | 88,3 / 47,6 | 1,0 (nov+nov); 1,45 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=2 alphaHp=242 bite=0 callBonus=16 | 24,6 / 26,0 | 79,6 / 45,5 | 88,3 / 47,6 | 1,0 (nov+nov); 1,45 | 0,0 | 5,0 / 6,0 | 0,7 / 0,0 | 3, 5 |
| alphaBreak=2 alphaHp=242 bite=0 callBonus=18 | 24,8 / 27,8 | 80,0 / 45,3 | 88,8 / 47,4 | 1,0 (nov+nov); 1,45 | 0,0 | 5,0 / 6,0 | 0,7 / 0,0 | 3, 5 |
| alphaBreak=2 alphaHp=242 bite=4 callBonus=14 | 31,0 / 28,8 | 79,6 / 46,0 | 88,6 / 47,8 | 1,0 (nov+nov); 1,42 | 0,0 | 5,0 / 6,0 | 0,7 / 0,0 | 1, 3, 5 |
| alphaBreak=2 alphaHp=242 bite=4 callBonus=16 | 31,2 / 31,3 | 79,9 / 46,0 | 89,0 / 47,8 | 1,0 (nov+nov); 1,42 | 0,0 | 5,0 / 6,0 | 0,7 / 0,0 | 3, 5 |
| alphaBreak=2 alphaHp=242 bite=4 callBonus=18 | 32,0 / 33,2 | 77,2 / 46,0 | 87,9 / 47,8 | 1,0 (nov+nov); 1,42 | 0,0 | 5,0 / 6,0 | 0,7 / 0,3 | 3, 5 |
| alphaBreak=2 alphaHp=246 bite=0 callBonus=14 | 25,0 / 23,7 | 82,4 / 45,7 | 88,4 / 47,7 | 1,5 (nov+nov); 1,50 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |
| alphaBreak=2 alphaHp=246 bite=0 callBonus=16 | 24,6 / 26,0 | 80,5 / 45,7 | 88,5 / 47,7 | 1,5 (nov+nov); 1,50 | 0,0 | 5,0 / 6,0 | 0,7 / 0,0 | 3, 5 |
| alphaBreak=2 alphaHp=246 bite=0 callBonus=18 | 24,8 / 27,8 | 81,0 / 45,4 | 89,0 / 47,5 | 1,5 (nov+nov); 1,50 | 0,0 | 5,0 / 6,0 | 0,7 / 0,0 | 3, 5 |
| alphaBreak=2 alphaHp=246 bite=4 callBonus=14 | 31,0 / 28,8 | 80,2 / 46,0 | 88,6 / 47,8 | 1,0 (nov+nov); 1,46 | 0,0 | 5,0 / 6,0 | 0,7 / 0,3 | 1, 3, 5 |
| alphaBreak=2 alphaHp=246 bite=4 callBonus=16 | 31,3 / 31,3 | 80,5 / 46,0 | 89,0 / 47,8 | 1,0 (nov+nov); 1,46 | 0,0 | 5,0 / 6,0 | 0,7 / 0,0 | 3, 5 |
| alphaBreak=2 alphaHp=246 bite=4 callBonus=18 | 32,1 / 33,2 | 77,8 / 46,0 | 87,7 / 47,8 | 1,0 (nov+nov); 1,46 | 0,0 | 5,0 / 6,0 | 0,7 / 0,3 | 3, 5 |
| alphaBreak=2 alphaHp=250 bite=0 callBonus=14 | 25,0 / 23,7 | 82,6 / 45,7 | 88,5 / 47,7 | 2,0 (coop+coop); 1,56 | 0,0 | 5,0 / 6,0 | 0,0 / 0,0 | 1, 5 |
| alphaBreak=2 alphaHp=250 bite=0 callBonus=16 | 24,6 / 26,0 | 80,8 / 45,7 | 88,6 / 47,7 | 2,0 (coop+coop); 1,56 | 0,0 | 5,0 / 6,0 | 0,7 / 0,0 | 5 |
| alphaBreak=2 alphaHp=250 bite=0 callBonus=18 | 24,8 / 27,8 | 81,4 / 45,4 | 89,1 / 47,5 | 2,0 (coop+coop); 1,56 | 0,0 | 5,0 / 6,0 | 0,7 / 0,0 | 5 |
| alphaBreak=2 alphaHp=250 bite=4 callBonus=14 | 31,0 / 28,8 | 80,7 / 46,2 | 88,7 / 47,9 | 2,0 (coop+coop); 1,52 | 0,0 | 5,0 / 6,0 | 0,7 / 0,3 | 1, 5 |
| alphaBreak=2 alphaHp=250 bite=4 callBonus=16 | 31,3 / 31,3 | 81,0 / 46,2 | 89,1 / 47,9 | 2,0 (coop+coop); 1,52 | 0,0 | 5,0 / 6,0 | 0,7 / 0,0 | 5 |
| alphaBreak=2 alphaHp=250 bite=4 callBonus=18 | 32,1 / 33,2 | 78,6 / 46,2 | 87,8 / 47,9 | 2,0 (coop+coop); 1,52 | 0,0 | 5,0 / 6,0 | 0,7 / 0,3 | 5 |

#### caravana: alphaBreak 3; alphaHp 250; bite 4; callBonus 3/16

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=3 alphaHp=250 bite=4 callBonus=3 | 32,0 / 18,2 | 63,8 / 45,0 | 82,7 / 47,4 | 2,0 (coop+coop); 1,53 | 0,0 | 6,0 / 5,0 | 0,0 / 0,0 | 1, 5 |
| alphaBreak=3 alphaHp=250 bite=4 callBonus=16 | 34,7 / 31,3 | 61,7 / 45,2 | 80,6 / 47,4 | 2,0 (coop+coop); 1,53 | 0,0 | 6,0 / 6,0 | 1,3 / 0,0 | 1, 5 |


Tempo: 41,3 s.

## Rodada 6: paridade das 3 técnicas, sensibilidade ao Juízo e ao nível 2

Sementes 100001 a 101000 (1000). Tarefas: parity.

**Conjunto: catálogo.** Passam 0 de 3 medidas. Erros de execução: nenhum.

- Onda do Sol Nascente: **FALHA**; pior Δ mediana -0.40 t [-0.47; -0.33] (chefe, nov+nov); pior Δ derrota 5.3 pp [3.1; 7.4] (chefe, nov+nov); fora: derrota chefe/nov+nov; Δ derrota Kael nov+nov 5.3 pp [3.1; 7.4] (base 12.2%, N=1000)
- Dragão do Crepúsculo: **FALHA**; pior Δ mediana -0.35 t [-0.42; -0.28] (chefe, nov+nov); pior Δ derrota 8.8 pp [6.3; 11.2] (chefe, nov+nov); fora: derrota chefe/nov+nov; Δ derrota Kael nov+nov 8.8 pp [6.3; 11.2] (base 12.2%, N=1000)
- Transmutação de Batalha: **FALHA**; pior Δ mediana -0.56 t [-0.61; -0.50] (matilha, bot+bot); pior Δ derrota -0.4 pp [-1.1; 0.0] (elite, nov+nov); fora: turnos matilha/bot+bot; Δ derrota Kael nov+nov -0.4 pp [-2.1; 1.2] (base 12.2%, N=1000)

**Conjunto: todos: juizo=3.** Passam 2 de 3 medidas. Erros de execução: nenhum.

- Onda do Sol Nascente: PASSA; pior Δ mediana -0.32 t [-0.39; -0.26] (chefe, nov+nov); pior Δ derrota 0.8 pp [0.2; 1.6] (matilha, nov+nov); Δ derrota Kael nov+nov -0.4 pp [-2.3; 1.4] (base 10.1%, N=1000)
- Dragão do Crepúsculo: PASSA; pior Δ mediana -0.30 t [-0.37; -0.24] (chefe, nov+nov); pior Δ derrota 0.8 pp [0.2; 1.6] (matilha, nov+nov); Δ derrota Kael nov+nov 0.0 pp [-2.1; 1.9] (base 10.1%, N=1000)
- Transmutação de Batalha: **FALHA**; pior Δ mediana -0.56 t [-0.61; -0.50] (matilha, bot+bot); pior Δ derrota -0.4 pp [-1.1; 0.0] (elite, nov+nov); fora: turnos matilha/bot+bot; Δ derrota Kael nov+nov -0.2 pp [-1.8; 1.3] (base 10.1%, N=1000)

**Conjunto: todos: juizo=4.** Passam 2 de 3 medidas. Erros de execução: nenhum.

- Onda do Sol Nascente: PASSA; pior Δ mediana -0.35 t [-0.42; -0.29] (chefe, nov+nov); pior Δ derrota 0.8 pp [0.2; 1.6] (matilha, nov+nov); Δ derrota Kael nov+nov 0.2 pp [-1.9; 2.2] (base 10.6%, N=1000)
- Dragão do Crepúsculo: PASSA; pior Δ mediana -0.30 t [-0.37; -0.23] (chefe, nov+nov); pior Δ derrota 1.6 pp [-0.6; 3.7] (chefe, nov+nov); Δ derrota Kael nov+nov 1.6 pp [-0.6; 3.7] (base 10.6%, N=1000)
- Transmutação de Batalha: **FALHA**; pior Δ mediana -0.56 t [-0.61; -0.50] (matilha, bot+bot); pior Δ derrota -0.4 pp [-1.1; 0.0] (elite, nov+nov); fora: turnos matilha/bot+bot; Δ derrota Kael nov+nov -0.2 pp [-1.9; 1.4] (base 10.6%, N=1000)

**Conjunto: todos: juizo=6.** Passam 0 de 3 medidas. Erros de execução: nenhum.

- Onda do Sol Nascente: **FALHA**; pior Δ mediana -0.43 t [-0.50; -0.36] (chefe, nov+nov); pior Δ derrota 4.6 pp [2.4; 6.8] (chefe, nov+nov); fora: derrota chefe/nov+nov; Δ derrota Kael nov+nov 4.6 pp [2.4; 6.8] (base 15.3%, N=1000)
- Dragão do Crepúsculo: **FALHA**; pior Δ mediana -0.39 t [-0.46; -0.31] (chefe, nov+nov); pior Δ derrota 8.5 pp [5.9; 10.8] (chefe, nov+nov); fora: derrota chefe/nov+nov; Δ derrota Kael nov+nov 8.5 pp [5.9; 10.8] (base 15.3%, N=1000)
- Transmutação de Batalha: **FALHA**; pior Δ mediana -0.56 t [-0.61; -0.50] (matilha, bot+bot); pior Δ derrota -0.6 pp [-2.2; 1.0] (chefe, nov+nov); fora: turnos matilha/bot+bot; Δ derrota Kael nov+nov -0.6 pp [-2.2; 1.0] (base 15.3%, N=1000)

**Conjunto: todos: juizo=7.** Passam 2 de 3 medidas. Erros de execução: nenhum.

- Onda do Sol Nascente: PASSA; pior Δ mediana -0.41 t [-0.48; -0.34] (chefe, nov+nov); pior Δ derrota -1.4 pp [-3.7; 0.8] (chefe, nov+nov); Δ derrota Kael nov+nov -1.4 pp [-3.7; 0.8] (base 21.3%, N=1000)
- Dragão do Crepúsculo: PASSA; pior Δ mediana -0.37 t [-0.44; -0.29] (chefe, nov+nov); pior Δ derrota 2.5 pp [-0.1; 5.0] (chefe, nov+nov); Δ derrota Kael nov+nov 2.5 pp [-0.1; 5.0] (base 21.3%, N=1000)
- Transmutação de Batalha: **FALHA**; pior Δ mediana -0.56 t [-0.61; -0.50] (matilha, bot+bot); pior Δ derrota -1.3 pp [-3.4; 0.7] (chefe, nov+nov); fora: turnos matilha/bot+bot; Δ derrota Kael nov+nov -1.3 pp [-3.4; 0.7] (base 21.3%, N=1000)

**Conjunto: nível 2: alphaBreak=2.** Passam 0 de 3 medidas. Erros de execução: nenhum.

- Onda do Sol Nascente: **FALHA**; pior Δ mediana -0.41 t [-0.47; -0.34] (chefe, nov+nov); pior Δ derrota 5.7 pp [3.5; 7.9] (chefe, nov+nov); fora: derrota chefe/nov+nov; Δ derrota Kael nov+nov 5.7 pp [3.5; 7.9] (base 11.8%, N=1000)
- Dragão do Crepúsculo: **FALHA**; pior Δ mediana -0.35 t [-0.42; -0.28] (chefe, nov+nov); pior Δ derrota 8.6 pp [6.1; 11.0] (chefe, nov+nov); fora: derrota chefe/nov+nov; Δ derrota Kael nov+nov 8.6 pp [6.1; 11.0] (base 11.8%, N=1000)
- Transmutação de Batalha: **FALHA**; pior Δ mediana -0.53 t [-0.59; -0.46] (matilha, bot+bot); pior Δ derrota -0.4 pp [-1.1; 0.0] (elite, nov+nov); fora: turnos matilha/bot+bot; Δ derrota Kael nov+nov 0.0 pp [-1.7; 1.6] (base 11.8%, N=1000)

**Conjunto: nível 2: alphaBreak=4.** Passam 0 de 3 medidas. Erros de execução: nenhum.

- Onda do Sol Nascente: **FALHA**; pior Δ mediana -0.41 t [-0.47; -0.34] (chefe, nov+nov); pior Δ derrota 5.5 pp [3.2; 7.7] (chefe, nov+nov); fora: derrota chefe/nov+nov; Δ derrota Kael nov+nov 5.5 pp [3.2; 7.7] (base 12.8%, N=1000)
- Dragão do Crepúsculo: **FALHA**; pior Δ mediana -0.35 t [-0.42; -0.27] (chefe, nov+nov); pior Δ derrota 9.5 pp [7.0; 11.9] (chefe, nov+nov); fora: derrota chefe/nov+nov; Δ derrota Kael nov+nov 9.5 pp [7.0; 11.9] (base 12.8%, N=1000)
- Transmutação de Batalha: **FALHA**; pior Δ mediana -0.56 t [-0.61; -0.50] (matilha, bot+bot); pior Δ derrota -1.0 pp [-2.0; -0.2] (matilha, nov+nov); fora: turnos matilha/bot+bot; Δ derrota Kael nov+nov -0.3 pp [-2.1; 1.3] (base 12.8%, N=1000)

**Conjunto: nível 2: alphaHp=160.** Passam 0 de 3 medidas. Erros de execução: nenhum.

- Onda do Sol Nascente: **FALHA**; pior Δ mediana -0.39 t [-0.46; -0.33] (chefe, nov+nov); pior Δ derrota 6.5 pp [4.1; 8.7] (chefe, nov+nov); fora: derrota chefe/nov+nov; Δ derrota Kael nov+nov 6.5 pp [4.1; 8.7] (base 12.4%, N=1000)
- Dragão do Crepúsculo: **FALHA**; pior Δ mediana -0.33 t [-0.40; -0.26] (chefe, nov+nov); pior Δ derrota 9.1 pp [6.5; 11.5] (chefe, nov+nov); fora: derrota matilha/nov+nov, derrota chefe/nov+nov; Δ derrota Kael nov+nov 9.1 pp [6.5; 11.5] (base 12.4%, N=1000)
- Transmutação de Batalha: **FALHA**; pior Δ mediana -0.54 t [-0.60; -0.48] (matilha, nov+nov); pior Δ derrota -0.8 pp [-2.6; 0.9] (chefe, nov+nov); fora: turnos matilha/nov+nov; Δ derrota Kael nov+nov -0.8 pp [-2.6; 0.9] (base 12.4%, N=1000)

**Conjunto: nível 2: alphaBreak=2 alphaHp=250.** Passam 0 de 3 medidas. Erros de execução: nenhum.

- Onda do Sol Nascente: **FALHA**; pior Δ mediana -0.43 t [-0.49; -0.36] (chefe, nov+nov); pior Δ derrota 7.1 pp [4.8; 9.3] (chefe, nov+nov); fora: derrota matilha/nov+nov, derrota chefe/nov+nov; Δ derrota Kael nov+nov 7.1 pp [4.8; 9.3] (base 13.6%, N=1000)
- Dragão do Crepúsculo: **FALHA**; pior Δ mediana -0.35 t [-0.43; -0.28] (chefe, nov+nov); pior Δ derrota 10.4 pp [7.8; 12.9] (chefe, nov+nov); fora: derrota matilha/nov+nov, derrota chefe/nov+nov; Δ derrota Kael nov+nov 10.4 pp [7.8; 12.9] (base 13.6%, N=1000)
- Transmutação de Batalha: **FALHA**; pior Δ mediana -0.55 t [-0.62; -0.49] (matilha, nov+nov); pior Δ derrota -1.2 pp [-3.0; 0.6] (chefe, nov+nov); fora: turnos matilha/nov+nov; Δ derrota Kael nov+nov -1.2 pp [-3.0; 0.6] (base 13.6%, N=1000)


Tempo: 322,4 s.

## Rodada 7: paridade das 3 técnicas, números do nível 2 com Juízo 3

Sementes 100001 a 101000 (1000). Tarefas: parity.

**Conjunto: todos: juizo=3; nível 2: alphaHp=130.** Passam 3 de 3 medidas. Erros de execução: nenhum.

- Onda do Sol Nascente: PASSA; pior Δ mediana -0.32 t [-0.38; -0.26] (chefe, nov+nov); pior Δ derrota 1.0 pp [0.0; 2.0] (matilha, nov+nov); Δ derrota Kael nov+nov -0.3 pp [-2.2; 1.4] (base 10.1%, N=1000)
- Dragão do Crepúsculo: PASSA; pior Δ mediana -0.30 t [-0.36; -0.23] (chefe, nov+nov); pior Δ derrota 1.2 pp [0.0; 2.4] (matilha, nov+nov); Δ derrota Kael nov+nov 0.3 pp [-1.9; 2.3] (base 10.1%, N=1000)
- Transmutação de Batalha: PASSA; pior Δ mediana -0.50 t [-0.57; -0.43] (matilha, bot+bot); pior Δ derrota -0.4 pp [-1.1; 0.0] (elite, nov+nov); Δ derrota Kael nov+nov -0.3 pp [-1.9; 1.2] (base 10.1%, N=1000)

**Conjunto: todos: juizo=3; nível 2: alphaHp=140.** Passam 3 de 3 medidas. Erros de execução: nenhum.

- Onda do Sol Nascente: PASSA; pior Δ mediana -0.32 t [-0.39; -0.26] (chefe, nov+nov); pior Δ derrota 1.6 pp [0.4; 2.8] (matilha, nov+nov); Δ derrota Kael nov+nov -0.3 pp [-2.2; 1.5] (base 10.2%, N=1000)
- Dragão do Crepúsculo: PASSA; pior Δ mediana -0.30 t [-0.37; -0.23] (chefe, nov+nov); pior Δ derrota 1.2 pp [0.0; 2.4] (matilha, nov+nov); Δ derrota Kael nov+nov 0.3 pp [-1.8; 2.3] (base 10.2%, N=1000)
- Transmutação de Batalha: PASSA; pior Δ mediana -0.43 t [-0.51; -0.36] (matilha, bot+bot); pior Δ derrota -0.5 pp [-2.1; 1.0] (chefe, nov+nov); Δ derrota Kael nov+nov -0.5 pp [-2.1; 1.0] (base 10.2%, N=1000)

**Conjunto: todos: juizo=3; nível 2: alphaBreak=2 alphaHp=130.** Passam 3 de 3 medidas. Erros de execução: nenhum.

- Onda do Sol Nascente: PASSA; pior Δ mediana -0.32 t [-0.38; -0.26] (chefe, nov+nov); pior Δ derrota 0.6 pp [0.0; 1.4] (matilha, nov+nov); Δ derrota Kael nov+nov -0.3 pp [-2.2; 1.5] (base 9.8%, N=1000)
- Dragão do Crepúsculo: PASSA; pior Δ mediana -0.31 t [-0.37; -0.24] (chefe, nov+nov); pior Δ derrota 1.0 pp [0.2; 2.0] (matilha, nov+nov); Δ derrota Kael nov+nov 0.1 pp [-2.0; 2.1] (base 9.8%, N=1000)
- Transmutação de Batalha: PASSA; pior Δ mediana -0.45 t [-0.53; -0.37] (matilha, bot+bot); pior Δ derrota -0.4 pp [-1.1; 0.0] (elite, nov+nov); Δ derrota Kael nov+nov 0.1 pp [-1.5; 1.6] (base 9.8%, N=1000)

**Conjunto: todos: juizo=3; nível 2: alphaBreak=2 alphaHp=140.** Passam 3 de 3 medidas. Erros de execução: nenhum.

- Onda do Sol Nascente: PASSA; pior Δ mediana -0.32 t [-0.38; -0.26] (chefe, nov+nov); pior Δ derrota 1.2 pp [0.4; 2.2] (matilha, nov+nov); Δ derrota Kael nov+nov 0.0 pp [-1.9; 1.7] (base 9.8%, N=1000)
- Dragão do Crepúsculo: PASSA; pior Δ mediana -0.31 t [-0.38; -0.24] (chefe, nov+nov); pior Δ derrota 1.0 pp [0.2; 2.0] (matilha, nov+nov); Δ derrota Kael nov+nov 0.2 pp [-1.9; 2.2] (base 9.8%, N=1000)
- Transmutação de Batalha: PASSA; pior Δ mediana -0.36 t [-0.43; -0.30] (matilha, bot+bot); pior Δ derrota -0.4 pp [-1.1; 0.0] (elite, nov+nov); Δ derrota Kael nov+nov -0.1 pp [-1.7; 1.4] (base 9.8%, N=1000)

**Conjunto: todos: juizo=3; nível 2: alphaBreak=2 callBonus=0.** Passam 2 de 3 medidas. Erros de execução: nenhum.

- Onda do Sol Nascente: PASSA; pior Δ mediana -0.32 t [-0.39; -0.26] (chefe, nov+nov); pior Δ derrota 0.4 pp [0.0; 1.0] (matilha, nov+nov); Δ derrota Kael nov+nov 0.0 pp [-1.8; 1.8] (base 9.6%, N=1000)
- Dragão do Crepúsculo: PASSA; pior Δ mediana -0.31 t [-0.38; -0.24] (chefe, nov+nov); pior Δ derrota -0.4 pp [-1.1; 0.0] (elite, nov+nov); Δ derrota Kael nov+nov 0.2 pp [-1.9; 2.1] (base 9.6%, N=1000)
- Transmutação de Batalha: **FALHA**; pior Δ mediana -0.54 t [-0.59; -0.48] (matilha, bot+bot); pior Δ derrota -0.4 pp [-1.1; 0.0] (elite, nov+nov); fora: turnos matilha/bot+bot; Δ derrota Kael nov+nov 0.4 pp [-1.1; 1.9] (base 9.6%, N=1000)

**Conjunto: todos: juizo=3; nível 2: alphaBreak=2 bite=8.** Passam 2 de 3 medidas. Erros de execução: nenhum.

- Onda do Sol Nascente: PASSA; pior Δ mediana -0.32 t [-0.39; -0.26] (chefe, nov+nov); pior Δ derrota 0.4 pp [0.0; 1.0] (matilha, nov+nov); Δ derrota Kael nov+nov 0.0 pp [-1.8; 1.7] (base 9.1%, N=1000)
- Dragão do Crepúsculo: PASSA; pior Δ mediana -0.31 t [-0.38; -0.25] (chefe, nov+nov); pior Δ derrota 0.4 pp [-1.7; 2.3] (chefe, nov+nov); Δ derrota Kael nov+nov 0.4 pp [-1.7; 2.3] (base 9.1%, N=1000)
- Transmutação de Batalha: **FALHA**; pior Δ mediana -0.56 t [-0.61; -0.50] (matilha, bot+bot); pior Δ derrota -0.2 pp [-0.6; 0.0] (elite, nov+nov); fora: turnos matilha/bot+bot; Δ derrota Kael nov+nov 0.1 pp [-1.5; 1.7] (base 9.1%, N=1000)

**Conjunto: todos: juizo=3; nível 2: alphaBreak=2 callBonus=10.** Passam 0 de 3 medidas. Erros de execução: nenhum.

- Onda do Sol Nascente: **FALHA**; pior Δ mediana -0.33 t [-0.39; -0.27] (chefe, nov+nov); pior Δ derrota 3.0 pp [1.6; 4.7] (matilha, nov+nov); fora: derrota matilha/nov+nov; Δ derrota Kael nov+nov 0.1 pp [-1.8; 1.9] (base 9.7%, N=1000)
- Dragão do Crepúsculo: **FALHA**; pior Δ mediana -0.30 t [-0.37; -0.23] (chefe, nov+nov); pior Δ derrota 3.2 pp [1.8; 4.9] (matilha, nov+nov); fora: derrota matilha/nov+nov; Δ derrota Kael nov+nov 0.1 pp [-1.9; 2.0] (base 9.7%, N=1000)
- Transmutação de Batalha: **FALHA**; pior Δ mediana -0.50 t [-0.57; -0.43] (matilha, bot+bot); pior Δ derrota -1.0 pp [-1.9; -0.2] (matilha, bot+bot); fora: turnos matilha/bot+bot; Δ derrota Kael nov+nov 0.3 pp [-1.2; 1.8] (base 9.7%, N=1000)

**Conjunto: todos: juizo=3; nível 2: alphaBreak=2 bite=4 callBonus=16.** Passam 1 de 3 medidas. Erros de execução: nenhum.

- Onda do Sol Nascente: **FALHA**; pior Δ mediana -0.32 t [-0.38; -0.26] (chefe, nov+nov); pior Δ derrota 3.2 pp [1.4; 5.1] (matilha, nov+nov); fora: derrota matilha/nov+nov; Δ derrota Kael nov+nov -0.7 pp [-2.5; 0.9] (base 9.3%, N=1000)
- Dragão do Crepúsculo: PASSA; pior Δ mediana -0.30 t [-0.37; -0.23] (chefe, nov+nov); pior Δ derrota 2.6 pp [1.2; 4.3] (matilha, nov+nov); Δ derrota Kael nov+nov -0.4 pp [-2.4; 1.5] (base 9.3%, N=1000)
- Transmutação de Batalha: **FALHA**; pior Δ mediana -0.57 t [-0.63; -0.52] (matilha, bot+bot); pior Δ derrota -0.2 pp [-0.6; 0.0] (elite, nov+nov); fora: turnos matilha/bot+bot; Δ derrota Kael nov+nov 0.1 pp [-1.5; 1.7] (base 9.3%, N=1000)


Tempo: 295,5 s.

## Rodada 8: finalistas, confirmação

Sementes 200001 a 201000 (1000). Tarefas: final.

#### Conjunto: catálogo

| Critério | Medido | Resultado |
|---|---|---|
| 1. Vida perdida na caravana e em Kael | caravana coop 42,0% × ego 27,8%, Δ 14,2 pp [13,5; 14,9]; kael coop 45,6% × ego 16,0%, Δ 29,6 pp [28,7; 30,5] | **FALHA** |
| 2. A quebra é uma escolha, em cada luta | vila coop 69,0% / ego 57,0%; rastros coop 2,5% / ego 38,5%; caravana coop 56,5% / ego 3,6%; ravinas coop 42,0% / ego 5,3%; sentinela coop 75,6% / ego 89,2%; kael coop 33,3% / ego 40,9% | **FALHA** |
| 3. O momento acontece | vila 1,0 (todas); rastros 0,0 (coop+coop, ego+ego, nov+nov); caravana 1,0 (nov+nov, bot+bot, nov(R)+bot(I), bot(R)+nov(I)); ravinas 1,0 (ego+ego); sentinela 1,0 (todas); kael 2,0 (coop+coop, ego+ego, bot+bot, nov(R)+bot(I), bot(R)+nov(I)) | **FALHA** |
| 4. O Alfa não morre cedo | vila pior 0,9% (nov+nov); caravana pior 5,1% (nov+nov); ravinas pior 2,9% (bot+bot) | **PASSA** |
| 5. Duração (mediana de turnos) | vila coop 4,0 / bot 4,0; rastros coop 4,0 / bot 3,0; caravana coop 5,0 / bot 5,0; ravinas coop 5,0 / bot 4,0; sentinela coop 5,0 / bot 5,0; kael coop 7,0 / bot 7,0 | **PASSA** |
| 6. Derrota de `nov+nov` em Kael, 1ª tentativa | J.4 29,5% → 10,9%, Δ -18,6 pp [-21,1; -16,1], 1000 pares | **PASSA** |
| 7. Derrota de competentes em Kael | coop+coop isolada 0,0%; coop+coop jornada 0,9%; bot+bot isolada 0,0%; bot+bot jornada 0,0% | **PASSA** |
| 8. Quedas da Ilsa no turno 2 da caravana | coop+coop 0,0%; ego+ego 0,0%; nov+nov 0,0%; bot+bot 0,0%; nov(R)+bot(I) 0,0%; bot(R)+nov(I) 0,0% | **MEDIDO (sem alvo)** |

Por luta:

**vila**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| catálogo | 25,9 / 11,7 | 69,0 / 57,0 | 91,5 / 57,1 | 1,0 (coop+coop); 1,00 | 0,9 | 4,0 / 4,0 | 0,0 / 0,0 | 2 ego |

**rastros**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| catálogo | 21,5 / 7,3 | 2,5 / 38,5 | 66,7 / 93,8 | 0,0 (coop+coop); 0,08 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |

**caravana**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| catálogo | 42,0 / 27,8 | 56,5 / 3,6 | 81,8 / 6,0 | 1,0 (nov+nov); 1,00 | 5,1 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |

**ravinas**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| catálogo | 34,2 / 19,9 | 42,0 / 5,3 | 82,3 / 7,0 | 1,0 (ego+ego); 2,00 | 2,9 | 5,0 / 4,0 | 0,0 / 0,0 | 2 coop |

**sentinela**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| catálogo | 47,2 / 23,3 | 75,6 / 89,2 | 91,1 / 100,0 | 1,0 (coop+coop); 1,04 | — | 5,0 / 5,0 | 0,0 / 0,0 | 2 ego |

**kael**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| catálogo | 45,6 / 16,0 | 33,3 / 40,9 | 40,0 / 49,2 | 2,0 (coop+coop); 2,54 | — | 7,0 / 7,0 | 0,0 / 0,0 | 1, 2 coop |

Violações de invariante nas jornadas: 0.

#### Conjunto: todos: juizo=3; nível 1: alphaBreak=3; nível 2: alphaBreak=2; nível 4: alphaBreak=2 alphaHp=170

| Critério | Medido | Resultado |
|---|---|---|
| 1. Vida perdida na caravana e em Kael | caravana coop 40,6% × ego 27,8%, Δ 12,8 pp [12,2; 13,4]; kael coop 39,1% × ego 12,7%, Δ 26,4 pp [25,6; 27,2] | **FALHA** |
| 2. A quebra é uma escolha, em cada luta | vila coop 61,8% / ego 30,9%; rastros coop 2,5% / ego 38,5%; caravana coop 63,7% / ego 7,2%; ravinas coop 54,1% / ego 16,5%; sentinela coop 75,6% / ego 89,2%; kael coop 79,9% / ego 87,7% | **FALHA** |
| 3. O momento acontece | vila 1,0 (todas); rastros 0,0 (coop+coop, ego+ego, nov+nov); caravana 1,0 (nov+nov, nov(R)+bot(I), bot(R)+nov(I)); ravinas 2,0 (todas); sentinela 1,0 (todas); kael 2,0 (coop+coop, ego+ego, bot+bot, nov(R)+bot(I), bot(R)+nov(I)) | **FALHA** |
| 4. O Alfa não morre cedo | vila pior 5,2% (nov+nov); caravana pior 1,0% (nov+nov); ravinas pior 0,5% (bot+bot) | **PASSA** |
| 5. Duração (mediana de turnos) | vila coop 4,0 / bot 4,0; rastros coop 4,0 / bot 3,0; caravana coop 5,0 / bot 5,0; ravinas coop 5,0 / bot 5,0; sentinela coop 5,0 / bot 5,0; kael coop 7,0 / bot 7,0 | **PASSA** |
| 6. Derrota de `nov+nov` em Kael, 1ª tentativa | J.4 29,5% → 9,6%, Δ -19,9 pp [-22,4; -17,4], 1000 pares | **PASSA** |
| 7. Derrota de competentes em Kael | coop+coop isolada 0,0%; coop+coop jornada 0,3%; bot+bot isolada 0,0%; bot+bot jornada 0,0% | **PASSA** |
| 8. Quedas da Ilsa no turno 2 da caravana | coop+coop 0,0%; ego+ego 0,0%; nov+nov 0,0%; bot+bot 0,0%; nov(R)+bot(I) 0,0%; bot(R)+nov(I) 0,0% | **MEDIDO (sem alvo)** |

Por luta:

**vila**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 alphaBreak=3 | 28,2 / 12,8 | 61,8 / 30,9 | 81,1 / 31,0 | 1,0 (coop+coop); 1,00 | 5,2 | 4,0 / 4,0 | 0,0 / 0,0 | **nenhum** |

**rastros**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 alphaBreak=3 | 21,5 / 7,3 | 2,5 / 38,5 | 66,7 / 93,8 | 0,0 (coop+coop); 0,08 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |

**caravana**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 alphaBreak=2 | 40,6 / 27,8 | 63,7 / 7,2 | 92,4 / 11,4 | 1,0 (nov+nov); 1,00 | 1,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |

**ravinas**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 alphaBreak=2 alphaHp=170 | 30,6 / 20,1 | 54,1 / 16,5 | 92,7 / 24,5 | 2,0 (coop+coop); 2,01 | 0,5 | 5,0 / 5,0 | 0,0 / 0,0 | **nenhum** |

**sentinela**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 alphaBreak=2 alphaHp=170 | 47,2 / 23,3 | 75,6 / 89,2 | 91,1 / 100,0 | 1,0 (coop+coop); 1,04 | — | 5,0 / 5,0 | 0,0 / 0,0 | 2 ego |

**kael**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 | 39,1 / 12,7 | 79,9 / 87,7 | 93,0 / 99,9 | 2,0 (coop+coop); 2,54 | — | 7,0 / 7,0 | 0,0 / 0,0 | 1, 2 ego |

Violações de invariante nas jornadas: 0.

#### Conjunto: nível 1: alphaBreak=3; nível 2: alphaBreak=2; nível 4: alphaBreak=2 alphaHp=170

| Critério | Medido | Resultado |
|---|---|---|
| 1. Vida perdida na caravana e em Kael | caravana coop 40,6% × ego 27,8%, Δ 12,8 pp [12,2; 13,4]; kael coop 45,6% × ego 16,0%, Δ 29,6 pp [28,7; 30,5] | **FALHA** |
| 2. A quebra é uma escolha, em cada luta | vila coop 61,8% / ego 30,9%; rastros coop 2,5% / ego 38,5%; caravana coop 63,7% / ego 7,2%; ravinas coop 54,1% / ego 16,5%; sentinela coop 75,6% / ego 89,2%; kael coop 33,3% / ego 40,9% | **FALHA** |
| 3. O momento acontece | vila 1,0 (todas); rastros 0,0 (coop+coop, ego+ego, nov+nov); caravana 1,0 (nov+nov, nov(R)+bot(I), bot(R)+nov(I)); ravinas 2,0 (todas); sentinela 1,0 (todas); kael 2,0 (coop+coop, ego+ego, bot+bot, nov(R)+bot(I), bot(R)+nov(I)) | **FALHA** |
| 4. O Alfa não morre cedo | vila pior 5,2% (nov+nov); caravana pior 1,0% (nov+nov); ravinas pior 0,5% (bot+bot) | **PASSA** |
| 5. Duração (mediana de turnos) | vila coop 4,0 / bot 4,0; rastros coop 4,0 / bot 3,0; caravana coop 5,0 / bot 5,0; ravinas coop 5,0 / bot 5,0; sentinela coop 5,0 / bot 5,0; kael coop 7,0 / bot 7,0 | **PASSA** |
| 6. Derrota de `nov+nov` em Kael, 1ª tentativa | J.4 29,5% → 10,8%, Δ -18,7 pp [-21,2; -16,2], 1000 pares | **PASSA** |
| 7. Derrota de competentes em Kael | coop+coop isolada 0,0%; coop+coop jornada 1,0%; bot+bot isolada 0,0%; bot+bot jornada 0,0% | **PASSA** |
| 8. Quedas da Ilsa no turno 2 da caravana | coop+coop 0,0%; ego+ego 0,0%; nov+nov 0,0%; bot+bot 0,0%; nov(R)+bot(I) 0,0%; bot(R)+nov(I) 0,0% | **MEDIDO (sem alvo)** |

Por luta:

**vila**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=3 | 28,2 / 12,8 | 61,8 / 30,9 | 81,1 / 31,0 | 1,0 (coop+coop); 1,00 | 5,2 | 4,0 / 4,0 | 0,0 / 0,0 | **nenhum** |

**rastros**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=3 | 21,5 / 7,3 | 2,5 / 38,5 | 66,7 / 93,8 | 0,0 (coop+coop); 0,08 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |

**caravana**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=2 | 40,6 / 27,8 | 63,7 / 7,2 | 92,4 / 11,4 | 1,0 (nov+nov); 1,00 | 1,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |

**ravinas**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=2 alphaHp=170 | 30,6 / 20,1 | 54,1 / 16,5 | 92,7 / 24,5 | 2,0 (coop+coop); 2,01 | 0,5 | 5,0 / 5,0 | 0,0 / 0,0 | **nenhum** |

**sentinela**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=2 alphaHp=170 | 47,2 / 23,3 | 75,6 / 89,2 | 91,1 / 100,0 | 1,0 (coop+coop); 1,04 | — | 5,0 / 5,0 | 0,0 / 0,0 | 2 ego |

**kael**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| catálogo | 45,6 / 16,0 | 33,3 / 40,9 | 40,0 / 49,2 | 2,0 (coop+coop); 2,54 | — | 7,0 / 7,0 | 0,0 / 0,0 | 1, 2 coop |

Violações de invariante nas jornadas: 0.

#### Conjunto: todos: juizo=4; nível 1: alphaBreak=3; nível 2: alphaBreak=2; nível 4: alphaBreak=2 alphaHp=170

| Critério | Medido | Resultado |
|---|---|---|
| 1. Vida perdida na caravana e em Kael | caravana coop 40,6% × ego 27,8%, Δ 12,8 pp [12,2; 13,4]; kael coop 43,8% × ego 12,9%, Δ 30,8 pp [30,0; 31,7] | **FALHA** |
| 2. A quebra é uma escolha, em cada luta | vila coop 61,8% / ego 30,9%; rastros coop 2,5% / ego 38,5%; caravana coop 63,7% / ego 7,2%; ravinas coop 54,1% / ego 16,5%; sentinela coop 75,6% / ego 89,2%; kael coop 47,6% / ego 81,8% | **FALHA** |
| 3. O momento acontece | vila 1,0 (todas); rastros 0,0 (coop+coop, ego+ego, nov+nov); caravana 1,0 (nov+nov, nov(R)+bot(I), bot(R)+nov(I)); ravinas 2,0 (todas); sentinela 1,0 (todas); kael 2,0 (coop+coop, ego+ego, bot+bot, nov(R)+bot(I), bot(R)+nov(I)) | **FALHA** |
| 4. O Alfa não morre cedo | vila pior 5,2% (nov+nov); caravana pior 1,0% (nov+nov); ravinas pior 0,5% (bot+bot) | **PASSA** |
| 5. Duração (mediana de turnos) | vila coop 4,0 / bot 4,0; rastros coop 4,0 / bot 3,0; caravana coop 5,0 / bot 5,0; ravinas coop 5,0 / bot 5,0; sentinela coop 5,0 / bot 5,0; kael coop 7,0 / bot 7,0 | **PASSA** |
| 6. Derrota de `nov+nov` em Kael, 1ª tentativa | J.4 29,5% → 9,7%, Δ -19,8 pp [-22,3; -17,3], 1000 pares | **PASSA** |
| 7. Derrota de competentes em Kael | coop+coop isolada 0,0%; coop+coop jornada 0,5%; bot+bot isolada 0,0%; bot+bot jornada 0,0% | **PASSA** |
| 8. Quedas da Ilsa no turno 2 da caravana | coop+coop 0,0%; ego+ego 0,0%; nov+nov 0,0%; bot+bot 0,0%; nov(R)+bot(I) 0,0%; bot(R)+nov(I) 0,0% | **MEDIDO (sem alvo)** |

Por luta:

**vila**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=4 alphaBreak=3 | 28,2 / 12,8 | 61,8 / 30,9 | 81,1 / 31,0 | 1,0 (coop+coop); 1,00 | 5,2 | 4,0 / 4,0 | 0,0 / 0,0 | **nenhum** |

**rastros**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=4 alphaBreak=3 | 21,5 / 7,3 | 2,5 / 38,5 | 66,7 / 93,8 | 0,0 (coop+coop); 0,08 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |

**caravana**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=4 alphaBreak=2 | 40,6 / 27,8 | 63,7 / 7,2 | 92,4 / 11,4 | 1,0 (nov+nov); 1,00 | 1,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |

**ravinas**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=4 alphaBreak=2 alphaHp=170 | 30,6 / 20,1 | 54,1 / 16,5 | 92,7 / 24,5 | 2,0 (coop+coop); 2,01 | 0,5 | 5,0 / 5,0 | 0,0 / 0,0 | **nenhum** |

**sentinela**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=4 alphaBreak=2 alphaHp=170 | 47,2 / 23,3 | 75,6 / 89,2 | 91,1 / 100,0 | 1,0 (coop+coop); 1,04 | — | 5,0 / 5,0 | 0,0 / 0,0 | 2 ego |

**kael**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=4 | 43,8 / 12,9 | 47,6 / 81,8 | 57,3 / 97,2 | 2,0 (coop+coop); 2,54 | — | 7,0 / 7,0 | 0,0 / 0,0 | 1, 2 coop, 2 ego |

Violações de invariante nas jornadas: 0.

#### Conjunto: todos: juizo=3; nível 1: alphaBreak=3; nível 2: alphaBreak=2 bite=4 callBonus=16; nível 4: alphaBreak=2 alphaHp=170

| Critério | Medido | Resultado |
|---|---|---|
| 1. Vida perdida na caravana e em Kael | caravana coop 29,7% × ego 30,5%, Δ -0,7 pp [-1,5; 0,0]; kael coop 39,1% × ego 12,7%, Δ 26,4 pp [25,6; 27,2] | **FALHA** |
| 2. A quebra é uma escolha, em cada luta | vila coop 61,8% / ego 30,9%; rastros coop 2,5% / ego 38,5%; caravana coop 58,7% / ego 7,0%; ravinas coop 54,1% / ego 16,5%; sentinela coop 75,6% / ego 89,2%; kael coop 79,9% / ego 87,7% | **FALHA** |
| 3. O momento acontece | vila 1,0 (todas); rastros 0,0 (coop+coop, ego+ego, nov+nov); caravana 1,0 (nov+nov, nov(R)+bot(I), bot(R)+nov(I)); ravinas 2,0 (todas); sentinela 1,0 (todas); kael 2,0 (coop+coop, ego+ego, bot+bot, nov(R)+bot(I), bot(R)+nov(I)) | **FALHA** |
| 4. O Alfa não morre cedo | vila pior 5,2% (nov+nov); caravana pior 1,0% (nov+nov); ravinas pior 0,5% (bot+bot) | **PASSA** |
| 5. Duração (mediana de turnos) | vila coop 4,0 / bot 4,0; rastros coop 4,0 / bot 3,0; caravana coop 5,0 / bot 5,0; ravinas coop 5,0 / bot 5,0; sentinela coop 5,0 / bot 5,0; kael coop 7,0 / bot 7,0 | **PASSA** |
| 6. Derrota de `nov+nov` em Kael, 1ª tentativa | J.4 29,5% → 8,4%, Δ -21,1 pp [-23,7; -18,5], 1000 pares | **PASSA** |
| 7. Derrota de competentes em Kael | coop+coop isolada 0,0%; coop+coop jornada 0,2%; bot+bot isolada 0,0%; bot+bot jornada 0,0% | **PASSA** |
| 8. Quedas da Ilsa no turno 2 da caravana | coop+coop 0,7%; ego+ego 0,2%; nov+nov 0,1%; bot+bot 0,4%; nov(R)+bot(I) 16,0%; bot(R)+nov(I) 3,2% | **MEDIDO (sem alvo)** |

Por luta:

**vila**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 alphaBreak=3 | 28,2 / 12,8 | 61,8 / 30,9 | 81,1 / 31,0 | 1,0 (coop+coop); 1,00 | 5,2 | 4,0 / 4,0 | 0,0 / 0,0 | **nenhum** |

**rastros**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 alphaBreak=3 | 21,5 / 7,3 | 2,5 / 38,5 | 66,7 / 93,8 | 0,0 (coop+coop); 0,08 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |

**caravana**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 alphaBreak=2 bite=4 callBonus=16 | 29,7 / 30,5 | 58,7 / 7,0 | 88,0 / 11,1 | 1,0 (nov+nov); 1,00 | 1,0 | 5,0 / 5,0 | 0,2 / 0,0 | 3 |

**ravinas**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 alphaBreak=2 alphaHp=170 | 30,6 / 20,1 | 54,1 / 16,5 | 92,7 / 24,5 | 2,0 (coop+coop); 2,01 | 0,5 | 5,0 / 5,0 | 0,0 / 0,0 | **nenhum** |

**sentinela**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 alphaBreak=2 alphaHp=170 | 47,2 / 23,3 | 75,6 / 89,2 | 91,1 / 100,0 | 1,0 (coop+coop); 1,04 | — | 5,0 / 5,0 | 0,0 / 0,0 | 2 ego |

**kael**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 | 39,1 / 12,7 | 79,9 / 87,7 | 93,0 / 99,9 | 2,0 (coop+coop); 2,54 | — | 7,0 / 7,0 | 0,0 / 0,0 | 1, 2 ego |

Violações de invariante nas jornadas: 0.

#### Conjunto: todos: juizo=3; nível 1: alphaBreak=3; nível 2: alphaBreak=2 alphaHp=260; nível 4: alphaBreak=2 alphaHp=170

| Critério | Medido | Resultado |
|---|---|---|
| 1. Vida perdida na caravana e em Kael | caravana coop 42,2% × ego 28,0%, Δ 14,2 pp [13,5; 14,8]; kael coop 39,1% × ego 12,7%, Δ 26,4 pp [25,6; 27,2] | **FALHA** |
| 2. A quebra é uma escolha, em cada luta | vila coop 61,8% / ego 30,9%; rastros coop 2,5% / ego 38,5%; caravana coop 87,7% / ego 47,3%; ravinas coop 54,1% / ego 16,5%; sentinela coop 75,6% / ego 89,2%; kael coop 79,9% / ego 87,7% | **FALHA** |
| 3. O momento acontece | vila 1,0 (todas); rastros 0,0 (coop+coop, ego+ego, nov+nov); caravana 2,0 (todas); ravinas 2,0 (todas); sentinela 1,0 (todas); kael 2,0 (coop+coop, ego+ego, bot+bot, nov(R)+bot(I), bot(R)+nov(I)) | **FALHA** |
| 4. O Alfa não morre cedo | vila pior 5,2% (nov+nov); caravana pior 0,0% (coop+coop); ravinas pior 0,5% (bot+bot) | **PASSA** |
| 5. Duração (mediana de turnos) | vila coop 4,0 / bot 4,0; rastros coop 4,0 / bot 3,0; caravana coop 5,0 / bot 6,0; ravinas coop 5,0 / bot 5,0; sentinela coop 5,0 / bot 5,0; kael coop 7,0 / bot 7,0 | **FALHA** |
| 6. Derrota de `nov+nov` em Kael, 1ª tentativa | J.4 29,5% → 11,3%, Δ -18,2 pp [-20,7; -15,7], 1000 pares | **PASSA** |
| 7. Derrota de competentes em Kael | coop+coop isolada 0,0%; coop+coop jornada 0,3%; bot+bot isolada 0,0%; bot+bot jornada 0,0% | **PASSA** |
| 8. Quedas da Ilsa no turno 2 da caravana | coop+coop 0,0%; ego+ego 0,0%; nov+nov 0,0%; bot+bot 0,0%; nov(R)+bot(I) 0,0%; bot(R)+nov(I) 0,0% | **MEDIDO (sem alvo)** |

Por luta:

**vila**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 alphaBreak=3 | 28,2 / 12,8 | 61,8 / 30,9 | 81,1 / 31,0 | 1,0 (coop+coop); 1,00 | 5,2 | 4,0 / 4,0 | 0,0 / 0,0 | **nenhum** |

**rastros**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 alphaBreak=3 | 21,5 / 7,3 | 2,5 / 38,5 | 66,7 / 93,8 | 0,0 (coop+coop); 0,08 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |

**caravana**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 alphaBreak=2 alphaHp=260 | 42,2 / 28,0 | 87,7 / 47,3 | 95,0 / 48,6 | 2,0 (coop+coop); 1,63 | 0,0 | 5,0 / 6,0 | 0,0 / 0,0 | 1, 5 |

**ravinas**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 alphaBreak=2 alphaHp=170 | 30,6 / 20,1 | 54,1 / 16,5 | 92,7 / 24,5 | 2,0 (coop+coop); 2,01 | 0,5 | 5,0 / 5,0 | 0,0 / 0,0 | **nenhum** |

**sentinela**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 alphaBreak=2 alphaHp=170 | 47,2 / 23,3 | 75,6 / 89,2 | 91,1 / 100,0 | 1,0 (coop+coop); 1,04 | — | 5,0 / 5,0 | 0,0 / 0,0 | 2 ego |

**kael**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 | 39,1 / 12,7 | 79,9 / 87,7 | 93,0 / 99,9 | 2,0 (coop+coop); 2,54 | — | 7,0 / 7,0 | 0,0 / 0,0 | 1, 2 ego |

Violações de invariante nas jornadas: 0.

Tempo: 171,3 s.

## Rodada 9: conjunto recomendado e variantes do Juízo, confirmação

Sementes 200001 a 201000 (1000). Tarefas: final.

#### Conjunto: todos: juizo=3; nível 1: alphaBreak=3; nível 2: alphaBreak=2 alphaHp=140; nível 4: alphaBreak=2 alphaHp=170

| Critério | Medido | Resultado |
|---|---|---|
| 1. Vida perdida na caravana e em Kael | caravana coop 41,7% × ego 27,9%, Δ 13,7 pp [13,1; 14,3]; kael coop 39,1% × ego 12,7%, Δ 26,4 pp [25,6; 27,2] | **FALHA** |
| 2. A quebra é uma escolha, em cada luta | vila coop 61,8% / ego 30,9%; rastros coop 2,5% / ego 38,5%; caravana coop 65,4% / ego 16,1%; ravinas coop 54,1% / ego 16,5%; sentinela coop 75,6% / ego 89,2%; kael coop 79,9% / ego 87,7% | **FALHA** |
| 3. O momento acontece | vila 1,0 (todas); rastros 0,0 (coop+coop, ego+ego, nov+nov); caravana 1,0 (nov+nov, nov(R)+bot(I), bot(R)+nov(I)); ravinas 2,0 (todas); sentinela 1,0 (todas); kael 2,0 (coop+coop, ego+ego, bot+bot, nov(R)+bot(I), bot(R)+nov(I)) | **FALHA** |
| 4. O Alfa não morre cedo | vila pior 5,2% (nov+nov); caravana pior 0,0% (coop+coop); ravinas pior 0,5% (bot+bot) | **PASSA** |
| 5. Duração (mediana de turnos) | vila coop 4,0 / bot 4,0; rastros coop 4,0 / bot 3,0; caravana coop 5,0 / bot 5,0; ravinas coop 5,0 / bot 5,0; sentinela coop 5,0 / bot 5,0; kael coop 7,0 / bot 7,0 | **PASSA** |
| 6. Derrota de `nov+nov` em Kael, 1ª tentativa | J.4 29,5% → 10,0%, Δ -19,5 pp [-22,0; -17,0], 1000 pares | **PASSA** |
| 7. Derrota de competentes em Kael | coop+coop isolada 0,0%; coop+coop jornada 0,3%; bot+bot isolada 0,0%; bot+bot jornada 0,0% | **PASSA** |
| 8. Quedas da Ilsa no turno 2 da caravana | coop+coop 0,0%; ego+ego 0,0%; nov+nov 0,0%; bot+bot 0,0%; nov(R)+bot(I) 0,0%; bot(R)+nov(I) 0,0% | **MEDIDO (sem alvo)** |

Por luta:

**vila**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 alphaBreak=3 | 28,2 / 12,8 | 61,8 / 30,9 | 81,1 / 31,0 | 1,0 (coop+coop); 1,00 | 5,2 | 4,0 / 4,0 | 0,0 / 0,0 | **nenhum** |

**rastros**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 alphaBreak=3 | 21,5 / 7,3 | 2,5 / 38,5 | 66,7 / 93,8 | 0,0 (coop+coop); 0,08 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |

**caravana**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 alphaBreak=2 alphaHp=140 | 41,7 / 27,9 | 65,4 / 16,1 | 93,2 / 23,6 | 1,0 (nov+nov); 1,00 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |

**ravinas**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 alphaBreak=2 alphaHp=170 | 30,6 / 20,1 | 54,1 / 16,5 | 92,7 / 24,5 | 2,0 (coop+coop); 2,01 | 0,5 | 5,0 / 5,0 | 0,0 / 0,0 | **nenhum** |

**sentinela**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 alphaBreak=2 alphaHp=170 | 47,2 / 23,3 | 75,6 / 89,2 | 91,1 / 100,0 | 1,0 (coop+coop); 1,04 | — | 5,0 / 5,0 | 0,0 / 0,0 | 2 ego |

**kael**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=3 | 39,1 / 12,7 | 79,9 / 87,7 | 93,0 / 99,9 | 2,0 (coop+coop); 2,54 | — | 7,0 / 7,0 | 0,0 / 0,0 | 1, 2 ego |

Violações de invariante nas jornadas: 0.

#### Conjunto: todos: juizo=4; nível 1: alphaBreak=3; nível 2: alphaBreak=2 alphaHp=140; nível 4: alphaBreak=2 alphaHp=170

| Critério | Medido | Resultado |
|---|---|---|
| 1. Vida perdida na caravana e em Kael | caravana coop 41,7% × ego 27,9%, Δ 13,7 pp [13,1; 14,3]; kael coop 43,8% × ego 12,9%, Δ 30,8 pp [30,0; 31,7] | **FALHA** |
| 2. A quebra é uma escolha, em cada luta | vila coop 61,8% / ego 30,9%; rastros coop 2,5% / ego 38,5%; caravana coop 65,4% / ego 16,1%; ravinas coop 54,1% / ego 16,5%; sentinela coop 75,6% / ego 89,2%; kael coop 47,6% / ego 81,8% | **FALHA** |
| 3. O momento acontece | vila 1,0 (todas); rastros 0,0 (coop+coop, ego+ego, nov+nov); caravana 1,0 (nov+nov, nov(R)+bot(I), bot(R)+nov(I)); ravinas 2,0 (todas); sentinela 1,0 (todas); kael 2,0 (coop+coop, ego+ego, bot+bot, nov(R)+bot(I), bot(R)+nov(I)) | **FALHA** |
| 4. O Alfa não morre cedo | vila pior 5,2% (nov+nov); caravana pior 0,0% (coop+coop); ravinas pior 0,5% (bot+bot) | **PASSA** |
| 5. Duração (mediana de turnos) | vila coop 4,0 / bot 4,0; rastros coop 4,0 / bot 3,0; caravana coop 5,0 / bot 5,0; ravinas coop 5,0 / bot 5,0; sentinela coop 5,0 / bot 5,0; kael coop 7,0 / bot 7,0 | **PASSA** |
| 6. Derrota de `nov+nov` em Kael, 1ª tentativa | J.4 29,5% → 10,1%, Δ -19,4 pp [-21,9; -16,9], 1000 pares | **PASSA** |
| 7. Derrota de competentes em Kael | coop+coop isolada 0,0%; coop+coop jornada 0,5%; bot+bot isolada 0,0%; bot+bot jornada 0,0% | **PASSA** |
| 8. Quedas da Ilsa no turno 2 da caravana | coop+coop 0,0%; ego+ego 0,0%; nov+nov 0,0%; bot+bot 0,0%; nov(R)+bot(I) 0,0%; bot(R)+nov(I) 0,0% | **MEDIDO (sem alvo)** |

Por luta:

**vila**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=4 alphaBreak=3 | 28,2 / 12,8 | 61,8 / 30,9 | 81,1 / 31,0 | 1,0 (coop+coop); 1,00 | 5,2 | 4,0 / 4,0 | 0,0 / 0,0 | **nenhum** |

**rastros**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=4 alphaBreak=3 | 21,5 / 7,3 | 2,5 / 38,5 | 66,7 / 93,8 | 0,0 (coop+coop); 0,08 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |

**caravana**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=4 alphaBreak=2 alphaHp=140 | 41,7 / 27,9 | 65,4 / 16,1 | 93,2 / 23,6 | 1,0 (nov+nov); 1,00 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |

**ravinas**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=4 alphaBreak=2 alphaHp=170 | 30,6 / 20,1 | 54,1 / 16,5 | 92,7 / 24,5 | 2,0 (coop+coop); 2,01 | 0,5 | 5,0 / 5,0 | 0,0 / 0,0 | **nenhum** |

**sentinela**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=4 alphaBreak=2 alphaHp=170 | 47,2 / 23,3 | 75,6 / 89,2 | 91,1 / 100,0 | 1,0 (coop+coop); 1,04 | — | 5,0 / 5,0 | 0,0 / 0,0 | 2 ego |

**kael**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| juizo=4 | 43,8 / 12,9 | 47,6 / 81,8 | 57,3 / 97,2 | 2,0 (coop+coop); 2,54 | — | 7,0 / 7,0 | 0,0 / 0,0 | 1, 2 coop, 2 ego |

Violações de invariante nas jornadas: 0.

#### Conjunto: nível 1: alphaBreak=3; nível 2: alphaBreak=2 alphaHp=140; nível 4: alphaBreak=2 alphaHp=170

| Critério | Medido | Resultado |
|---|---|---|
| 1. Vida perdida na caravana e em Kael | caravana coop 41,7% × ego 27,9%, Δ 13,7 pp [13,1; 14,3]; kael coop 45,6% × ego 16,0%, Δ 29,6 pp [28,7; 30,5] | **FALHA** |
| 2. A quebra é uma escolha, em cada luta | vila coop 61,8% / ego 30,9%; rastros coop 2,5% / ego 38,5%; caravana coop 65,4% / ego 16,1%; ravinas coop 54,1% / ego 16,5%; sentinela coop 75,6% / ego 89,2%; kael coop 33,3% / ego 40,9% | **FALHA** |
| 3. O momento acontece | vila 1,0 (todas); rastros 0,0 (coop+coop, ego+ego, nov+nov); caravana 1,0 (nov+nov, nov(R)+bot(I), bot(R)+nov(I)); ravinas 2,0 (todas); sentinela 1,0 (todas); kael 2,0 (coop+coop, ego+ego, bot+bot, nov(R)+bot(I), bot(R)+nov(I)) | **FALHA** |
| 4. O Alfa não morre cedo | vila pior 5,2% (nov+nov); caravana pior 0,0% (coop+coop); ravinas pior 0,5% (bot+bot) | **PASSA** |
| 5. Duração (mediana de turnos) | vila coop 4,0 / bot 4,0; rastros coop 4,0 / bot 3,0; caravana coop 5,0 / bot 5,0; ravinas coop 5,0 / bot 5,0; sentinela coop 5,0 / bot 5,0; kael coop 7,0 / bot 7,0 | **PASSA** |
| 6. Derrota de `nov+nov` em Kael, 1ª tentativa | J.4 29,5% → 11,3%, Δ -18,2 pp [-20,7; -15,7], 1000 pares | **PASSA** |
| 7. Derrota de competentes em Kael | coop+coop isolada 0,0%; coop+coop jornada 1,0%; bot+bot isolada 0,0%; bot+bot jornada 0,0% | **PASSA** |
| 8. Quedas da Ilsa no turno 2 da caravana | coop+coop 0,0%; ego+ego 0,0%; nov+nov 0,0%; bot+bot 0,0%; nov(R)+bot(I) 0,0%; bot(R)+nov(I) 0,0% | **MEDIDO (sem alvo)** |

Por luta:

**vila**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=3 | 28,2 / 12,8 | 61,8 / 30,9 | 81,1 / 31,0 | 1,0 (coop+coop); 1,00 | 5,2 | 4,0 / 4,0 | 0,0 / 0,0 | **nenhum** |

**rastros**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=3 | 21,5 / 7,3 | 2,5 / 38,5 | 66,7 / 93,8 | 0,0 (coop+coop); 0,08 | — | 4,0 / 3,0 | 0,0 / 0,0 | 2 coop, 3 |

**caravana**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=2 alphaHp=140 | 41,7 / 27,9 | 65,4 / 16,1 | 93,2 / 23,6 | 1,0 (nov+nov); 1,00 | 0,0 | 5,0 / 5,0 | 0,0 / 0,0 | 1, 3 |

**ravinas**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=2 alphaHp=170 | 30,6 / 20,1 | 54,1 / 16,5 | 92,7 / 24,5 | 2,0 (coop+coop); 2,01 | 0,5 | 5,0 / 5,0 | 0,0 / 0,0 | **nenhum** |

**sentinela**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| alphaBreak=2 alphaHp=170 | 47,2 / 23,3 | 75,6 / 89,2 | 91,1 / 100,0 | 1,0 (coop+coop); 1,04 | — | 5,0 / 5,0 | 0,0 / 0,0 | 2 ego |

**kael**

| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | Turnos coop / bot | Derrota coop / bot | Critérios reprovados |
|---|---|---|---|---|---|---|---|---|
| catálogo | 45,6 / 16,0 | 33,3 / 40,9 | 40,0 / 49,2 | 2,0 (coop+coop); 2,54 | — | 7,0 / 7,0 | 0,0 / 0,0 | 1, 2 coop |

Violações de invariante nas jornadas: 0.

Tempo: 93,8 s.

## Rodada 10: conjunto recomendado, 18 técnicas

Sementes 200001 a 202400 (2400). Tarefas: parity.

**Conjunto: todos: juizo=3; nível 1: alphaBreak=3; nível 2: alphaBreak=2 alphaHp=140; nível 4: alphaBreak=2 alphaHp=170.** Passam 18 de 18 medidas. Erros de execução: nenhum.

- Gatilho Contínuo: PASSA; pior Δ mediana -0.15 t [-0.19; -0.12] (elite, nov+nov); pior Δ derrota -1.9 pp [-3.2; -0.7] (chefe, nov+nov); Δ derrota Kael nov+nov -1.9 pp [-3.2; -0.7] (base 10.0%, N=2400)
- Onda do Sol Nascente: PASSA; pior Δ mediana -0.34 t [-0.38; -0.30] (chefe, nov+nov); pior Δ derrota 0.9 pp [0.3; 1.5] (matilha, nov+nov); Δ derrota Kael nov+nov 0.1 pp [-1.2; 1.4] (base 10.0%, N=2400)
- Despertar Rubro: PASSA; pior Δ mediana -0.12 t [-0.15; -0.09] (chefe, bot+bot); pior Δ derrota 0.1 pp [-0.0; 0.3] (chefe, nov+nov); Δ derrota Kael nov+nov 0.1 pp [-0.0; 0.3] (base 10.0%, N=2400)
- Fortaleza da Terra: PASSA; pior Δ mediana 0.27 t [0.23; 0.31] (guarda_alta, bot+bot); pior Δ derrota 1.0 pp [0.4; 1.8] (chefe, nov+nov); Δ derrota Kael nov+nov 1.0 pp [0.4; 1.8] (base 10.0%, N=2400)
- Cruz do Amanhecer: PASSA; pior Δ mediana -0.12 t [-0.15; -0.09] (guarda_alta, bot+bot); pior Δ derrota -0.0 pp [-0.3; 0.1] (chefe, nov+nov); Δ derrota Kael nov+nov -0.0 pp [-0.3; 0.1] (base 10.0%, N=2400)
- Guarda Larga: PASSA; pior Δ mediana -0.18 t [-0.21; -0.15] (elite, nov+nov); pior Δ derrota -0.2 pp [-1.1; 0.7] (chefe, nov+nov); Δ derrota Kael nov+nov -0.2 pp [-1.1; 0.7] (base 10.0%, N=2400)
- Corte do Ogro: PASSA; pior Δ mediana 0.16 t [0.13; 0.19] (matilha, nov+nov); pior Δ derrota 0.3 pp [-0.3; 0.9] (chefe, nov+nov); Δ derrota Kael nov+nov 0.3 pp [-0.3; 0.9] (base 10.0%, N=2400)
- Lâmina de Ferro Negro: PASSA; pior Δ mediana 0.10 t [0.06; 0.13] (guarda_alta, bot+bot); pior Δ derrota 0.1 pp [0.0; 0.2] (matilha, nov+nov); Δ derrota Kael nov+nov -0.0 pp [-0.8; 0.7] (base 10.0%, N=2400)
- Vontade do Rei: PASSA; pior Δ mediana 0.22 t [0.17; 0.27] (chefe, bot+bot); pior Δ derrota -0.5 pp [-1.1; 0.0] (chefe, nov+nov); Δ derrota Kael nov+nov -0.5 pp [-1.1; 0.0] (base 10.0%, N=2400)
- Nevasca de Diamantes: PASSA; pior Δ mediana -0.23 t [-0.26; -0.20] (matilha, nov+nov); pior Δ derrota 0.2 pp [-0.6; 0.9] (chefe, nov+nov); Δ derrota Kael nov+nov 0.2 pp [-0.6; 0.9] (base 10.0%, N=2400)
- Sentença da Aurora: PASSA; pior Δ mediana -0.28 t [-0.31; -0.25] (chefe, bot+bot); pior Δ derrota 0.5 pp [-0.5; 1.6] (chefe, nov+nov); Δ derrota Kael nov+nov 0.5 pp [-0.5; 1.6] (base 10.0%, N=2400)
- Relicário de Cristal: PASSA; pior Δ mediana -0.06 t [-0.09; -0.03] (chefe, bot+bot); pior Δ derrota -1.4 pp [-2.6; -0.1] (chefe, nov+nov); Δ derrota Kael nov+nov -1.4 pp [-2.6; -0.1] (base 10.0%, N=2400)
- Dragão do Crepúsculo: PASSA; pior Δ mediana -0.32 t [-0.36; -0.27] (chefe, nov+nov); pior Δ derrota 1.7 pp [1.1; 2.5] (matilha, nov+nov); Δ derrota Kael nov+nov 0.4 pp [-0.9; 1.7] (base 10.0%, N=2400)
- Guardião Rubi: PASSA; pior Δ mediana -0.11 t [-0.14; -0.08] (elite, nov+nov); pior Δ derrota -2.2 pp [-3.5; -1.0] (chefe, nov+nov); Δ derrota Kael nov+nov -2.2 pp [-3.5; -1.0] (base 10.0%, N=2400)
- Pacto Antigo: PASSA; pior Δ mediana 0.08 t [0.04; 0.12] (guarda_alta, bot+bot); pior Δ derrota 0.2 pp [-0.1; 0.6] (elite, nov+nov); Δ derrota Kael nov+nov 0.2 pp [-0.8; 1.2] (base 10.0%, N=2400)
- Transmutação de Batalha: PASSA; pior Δ mediana -0.41 t [-0.45; -0.37] (matilha, nov+nov); pior Δ derrota -2.0 pp [-3.1; -0.9] (chefe, nov+nov); Δ derrota Kael nov+nov -2.0 pp [-3.1; -0.9] (base 10.0%, N=2400)
- Muralha Alquímica: PASSA; pior Δ mediana 0.03 t [-0.00; 0.06] (matilha, nov+nov); pior Δ derrota -1.9 pp [-3.0; -0.8] (chefe, nov+nov); Δ derrota Kael nov+nov -1.9 pp [-3.0; -0.8] (base 10.0%, N=2400)
- Troca Equivalente: PASSA; pior Δ mediana -0.11 t [-0.15; -0.08] (chefe, bot+bot); pior Δ derrota -0.5 pp [-1.3; 0.4] (chefe, nov+nov); Δ derrota Kael nov+nov -0.5 pp [-1.3; 0.4] (base 10.0%, N=2400)


Tempo: 429,6 s.

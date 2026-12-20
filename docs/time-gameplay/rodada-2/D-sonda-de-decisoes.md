# Rodada 2 · Trilha D · L1-5: sonda de decisões (BE-1 ≡ M0)

Data: 20/12/2026. Base: `main` em `9657b15`, com as edições ainda não commitadas das trilhas A, B e C na árvore (ver §8).
Autoria: backend + game design (card game). Revisão pedida: `00-revisao.md` §2, linha L1-5.

**Natureza do que segue.** Tudo aqui é **simulação** `bot+bot` com o planejador de produção (`bridge-8-utilidade` no 5.0-J.4, `bridge-9-quebra` no 5.0-J.5). A sonda mede as opções que a **utilidade do bot** enxerga em cada turno. Ela não mede diversão e não substitui partida com pessoas. Nenhuma linha de `src/main` mudou.

## 1. O que a sonda mede

**Ponto de decisão:** um herói de pé planejando um turno. A ordem é a da dupla `bot+bot` (`CoopPlaytestHarness.planTurn`): quem tem a Iniciativa planeja primeiro e o outro vê os sinais dele. Em cada ponto, a sonda chama `UtilityBotPlanner.planDetailed` e lê todos os planos avaliados (`Result.evaluated`). Depois replaneja duas vezes com a intenção inimiga alterada.

| Métrica | Definição |
|---|---|
| **Resultado** de um plano | A classe do plano no bot (quedas, coordenação faltando, quebra faltando, atraso de promoção) mais o valor de cada consideração no ponto de leitura (fim do turno, depois dos inimigos). O foco (g) fica de fora porque é estilo, não resultado. |
| **Jogada** | O multiconjunto verbo × habilidade × grau × alvo das ações pagas, sem passes e sem ordem. Na classe do plano escolhido, cada jogada vale pela sua melhor ordem. Duas jogadas com o mesmo resultado contam como uma (carta trocada por outra de efeito igual, alvo simétrico). |
| **Opções** | Resultados distintos entre todos os planos avaliados. |
| **Jogadas na classe** | As jogadas da classe do escolhido, já reduzidas como acima. |
| **Valor do turno V** | Utilidade da melhor jogada − utilidade de passar as três ações (o nó-raiz da busca). Denominador **D = max(V, piso)**. |
| **Margem** | (U1 − U2) ÷ D, com U2 a 2ª melhor jogada da classe. |
| **Decisão** | ≥ 2 jogadas da classe a até **10% de D** da melhor. |
| **Decisão com troca** | Uma decisão em que uma das jogadas próximas ganha ≥ a faixa (10% de D) num grupo de considerações e perde ≥ a faixa em outro. Os grupos são: dano (a, b, e, f, h), proteção (c, d) e apoio ao parceiro (e'). É o "atacar × defender" ou o "meu dano × o bônus do parceiro". |
| **Automático** | Margem ≥ **33% de D**, ou uma só jogada na classe. "Forçado" separa este último caso: por **queda** (as outras jogadas derrubam um herói) ou por **coordenação** (envio de Ponte, promoção, quebra chamada). |
| **Inclinado** | Entre os dois limiares: há uma melhor clara, mas a 2ª não é absurda. |
| **Ordem pesa** | As ordens possíveis das cartas da jogada escolhida diferem em ≥ 10% de D. Sequenciar é uma escolha, mas não entra em "decisão". |
| **Queda evitável** | Algum plano avaliado derruba mais heróis que o escolhido, ou seja, o turno tinha uma ameaça letal que a escolha evita. |
| **Sensível (M)** | A jogada escolhida muda quando **todas** as intenções inimigas são canceladas (`isCancelled = true`). Mede se ler a intenção muda o que se faz. |
| **Sensível (A)** | A jogada escolhida muda quando o alvo de cada golpe anunciado passa para o outro herói de pé. Mede se importa **quem** vai apanhar. |
| **Decisões por turno** | Pontos com decisão ÷ turnos. Vai de 0 a 2, porque são dois heróis. É o número que se compara com a estimativa "1 a 2 decisões reais por turno" de `04-gd-cardgame.md:17`. |

### Limiares e por quê

- **Quase-empate a 10% de D.** Uma pessoa não separa duas jogadas cujo valor difere menos de um décimo do que o turno rende sem fazer conta. Ali a escolha depende de leitura ou de gosto, e isso é decisão. A margem de histerese do bot (3.000, `BotUtilityCatalogue.kt:38`) fica em ~1% de um turno típico. Ela serve para desempatar ruído numérico, não para medir escolha humana.
- **Automático a 33% de D.** A 2ª jogada perde mais que o valor de uma das três ações pagas. Um novato acerta só pelo número impresso.
- **Piso de 30.000 = 10 × a margem de histerese.** Com esse piso, a faixa de quase-empate nunca fica mais estreita que o empate do próprio bot. Um turno sem nada a ganhar também não vira "margem infinita". Nos dados, V típico fica entre 2 × 10⁵ e 2 × 10⁶, então o piso quase nunca age.
- **Sensibilidade do limiar:** a coluna "Decisão (faixa 5%)" repete a contagem com a faixa pela metade (§2).

As duas perturbações de intenção (M e A) ficam fora do estado real. São entradas contrafactuais dadas ao planejador, e nenhuma luta continua a partir delas.

## 2. Linha de base no 5.0-J.4 (500 sementes por luta, `bot+bot`)

Estados vêm das lutas do `DuoBreakMeasure` (as 6 da §4 da J.5): nível do ato, Vida cheia, decks-base, sem bênçãos, Carga de abertura só em Kael.

| Luta | Pontos | Opções | Jogadas na classe | **Decisão** | Faixa 5% | **Com troca** | Ordem pesa | Inclinado | Automático | Margem mediana | Queda evitável | **Sensível (M)** | Sensível (A) | **Decisões por turno** | Turnos com decisão |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| vila | 3.302 | 21,3 | 13,4 | 60,4% | 39,4% | 15,6% | 27,2% | 32,4% | 7,2% | 7,3% | 0,0% | 30,9% | 4,6% | 1,21 | 81,4% |
| caravana | 4.570 | 23,1 | 15,0 | 68,4% | 48,0% | 16,8% | 21,3% | 21,4% | 10,2% | 5,3% | 0,0% | 38,3% | 14,1% | 1,37 | 87,5% |
| rastros | 3.426 | 23,8 | 15,2 | 66,2% | 34,0% | 16,5% | 29,3% | 26,4% | 7,4% | 7,6% | 0,0% | 54,3% | 9,9% | 1,32 | 89,6% |
| ravinas | 3.764 | 21,5 | 13,5 | 62,3% | 40,2% | 17,4% | 28,1% | 29,8% | 7,9% | 6,6% | 0,0% | 32,6% | 5,5% | 1,25 | 80,5% |
| Sentinela Ancestral | 5.138 | 21,5 | 13,3 | 56,6% | 28,6% | 23,9% | 31,3% | 31,9% | 11,4% | 8,9% | 0,0% | 47,9% | 11,5% | 1,13 | 79,4% |
| Kael | 6.810 | 19,0 | 10,7 | 47,7% | 27,2% | 17,2% | 34,1% | 41,3% | 11,0% | 10,6% | 0,0% | 27,8% | 7,7% | 0,95 | 71,1% |
| **todas** | 27.010 | 21,4 | 13,2 | **58,8%** | 35,1% | **18,2%** | 29,1% | 31,6% | 9,6% | 7,9% | 0,0% | **37,8%** | 9,1% | **1,18** | 80,4% |

Forçado por queda: 0,0% em todas as lutas. Forçado por coordenação: ≤ 0,1%. Única jogada: 0,0%. Teto de simulações atingido: 0 vezes.

Por herói, em todas as lutas do J.4:

| Herói | Decisão | Com troca | Ordem pesa | Automático | Sensível (M) | Sensível (A) |
|---|---|---|---|---|---|---|
| Rhen | 66,6% | 21,4% | 42,7% | 4,6% | 46,2% | 6,4% |
| Ilsa | 51,1% | 14,9% | 15,5% | 14,6% | 29,4% | 11,8% |
| Planeja 1º | 60,9% | 17,5% | 9,1% | 10,0% | 37,6% | 9,2% |
| Planeja 2º | 56,8% | 18,8% | 49,1% | 9,1% | 38,1% | 9,0% |

## 3. J.5 × J.4 na caravana (e nas outras lutas)

Mesmas 500 sementes nos dois rulesets. As trajetórias divergem, porque a J.5 troca a composição (Lobo Alfa + 2 Eco-Lobos na caravana) e o bot passa a ser a `bridge-9`. A diferença é pareada por semente: a taxa de decisão de cada luta, J.5 − J.4, com IC95 normal.

| Luta | Decisão J.4 → J.5 | Δ decisão [IC95] | Com troca J.4 → J.5 | Δ com troca [IC95] | Automático | Decisões por turno | Sensível (M) | Sensível (A) |
|---|---|---|---|---|---|---|---|---|
| **caravana** | 68,4% → 76,3% | **+7,7 pp [6,1; 9,3]** | 16,8% → 16,4% | −0,7 pp [−1,9; 0,6] | 10,2% → 9,2% | 1,37 → 1,53 | 38,3% → 49,3% | 14,1% → 23,0% |
| vila | 60,4% → 75,3% | +15,2 pp [13,6; 16,9] | 15,6% → 16,8% | +1,0 pp [−0,2; 2,3] | 7,2% → 5,2% | 1,21 → 1,51 | 30,9% → 42,6% | 4,6% → 11,9% |
| rastros | 66,2% → 71,3% | +4,7 pp [3,1; 6,3] | 16,5% → 16,2% | −0,2 pp [−1,5; 1,2] | 7,4% → 5,3% | 1,32 → 1,43 | 54,3% → 62,6% | 9,9% → 12,1% |
| ravinas | 62,3% → 68,6% | +7,0 pp [5,3; 8,7] | 17,4% → 22,5% | +5,1 pp [3,8; 6,5] | 7,9% → 9,5% | 1,25 → 1,37 | 32,6% → 56,0% | 5,5% → 16,6% |
| Sentinela Ancestral | 56,6% → 55,9% | −0,8 pp [−1,5; −0,0] | 23,9% → 22,3% | −1,6 pp [−2,2; −1,0] | 11,4% → 11,9% | 1,13 → 1,12 | 47,9% → 47,0% | 11,5% → 10,8% |
| Kael | 47,7% → 48,3% | +0,6 pp [−0,1; 1,3] | 17,2% → 16,7% | −0,5 pp [−1,2; 0,1] | 11,0% → 11,0% | 0,95 → 0,97 | 27,8% → 26,7% | 7,7% → 8,1% |

Na caravana da J.5, as opções sobem de 23,1 para 30,9, as jogadas na classe de 15,0 para 20,1, e a decisão na faixa de 5% de 48,0% para 57,4%.

**Leitura:** a J.5 aumenta, de forma significativa, a fração de turnos com decisão nas lutas em que entra o Alfa (vila, caravana, ravinas) e também em rastros (mesma composição, mas com o Golpe Pesado carregado). Ela também torna a intenção inimiga mais relevante: (M) +11 pp e (A) +9 pp na caravana. **Ela não aumenta as decisões com troca**, exceto nas ravinas (+5,1 pp). O ganho vem de mais alvos com valores próximos (Alfa × matilha), não de escolher entre atacar e proteger. A ressalva da §7, item 4 pesa aqui: o valor da quebra fica fora dos três grupos da "troca". Em Kael e na Sentinela, a J.5 não muda nada que a sonda veja.

## 4. Leitura de game design: onde o turno é vazio

O que foi medido, por ordem de peso para o "vazio" do playtest de 28/10:

1. **Não falta opção.** O bot avalia ~21 resultados distintos e ~13 jogadas distintas por turno. Só 9,6% dos turnos são automáticos (margem ≥ ⅓), e nenhum é forçado. O vazio **não** é "só existe uma jogada".
2. **As decisões existem, mas quase todas são da mesma natureza.** 58,8% dos turnos de herói têm ≥ 2 jogadas a até 10% da melhor (1,18 decisões por turno da dupla). Isso bate com a estimativa de 1 a 2 do `04-gd-cardgame.md:17`, e Kael fica abaixo de 1 (0,95), também como estimado. Porém só **18,2%** são decisões com troca (dano × proteção × apoio). O resto é escolher qual lobo ou qual subconjunto de ataques: alternativas de valor parecido e de mesmo tipo, que para uma pessoa soam como "tanto faz". Com a faixa pela metade (5%), a decisão cai de 58,8% para 35,1%, então boa parte desses empates é frouxa.
3. **A intenção inimiga quase não muda o que se faz.** Em 62% dos turnos do J.4, cancelar **todas** as intenções não muda a jogada escolhida. Trocar o alvo do golpe anunciado muda a jogada em só 9,1% dos turnos. A intenção é a informação central da tela de combate (GDD §9.1), e na maior parte dos turnos ela não pede resposta.
4. **Não há ameaça letal nas lutas isoladas.** "Queda evitável" ficou em 0,0% nas seis lutas, Kael incluído: em nenhum turno de herói algum plano avaliado (nem passar tudo) derruba alguém. Isto confirma o "só vale defender quando alguém cairia" do `04-gd-cardgame.md:11`. Como ninguém cai, defender vira um ajuste fino da utilidade, nunca uma escolha forçada. Ressalva: as lutas começam com a Vida cheia, e numa jornada a Vida chega gasta (§7).
5. **Sequenciar é a fonte de escolha mais própria do Rhen.** Em 42,7% dos turnos dele, a ordem das mesmas cartas muda o valor em ≥ 10% (o bônus do Clamor e da Ponte antes do golpe). Na Ilsa, isso acontece em 15,5%. A Ilsa também tem mais turnos automáticos (14,6% contra 4,6%) e menos decisões (51% contra 67%).
6. **Kael é a luta mais "inclinada":** 41,3% dos turnos têm uma melhor clara, mas não absurda, e a intenção muda a jogada em só 27,8% deles. Fora do Juízo, o chefe pede pouco.

**Onde está o vazio, em uma frase:** o turno oferece várias jogadas de valor parecido, mas elas raramente opõem objetivos, e a intenção inimiga raramente pede resposta. O jogador escolhe entre opções equivalentes, não entre riscos.

**Para as propostas que esperam esta medição** (CG-4 Fôlego, AUT-6 Supremo, L1-6 prenúncio, ajustes da J.5): sugiro (marca **T**, opinião minha, não medida) julgar cada uma por três colunas desta sonda, sempre pareadas contra o J.4:

- "Decisão com troca" deve subir. Hoje está em 18,2%.
- "Sensível (M)" deve subir. Hoje está em 37,8%.
- "Queda evitável" deve sair do zero nas lutas de pressão (caravana, Kael).

Subir só a coluna "Decisão" pode ser apenas mais alvos equivalentes, como na J.5.

## 5. Teste travado (sempre roda)

`DecisionProbeTest.lockedBaselineOnFixedSeeds`: sementes 1 e 2 das seis lutas no 5.0-J.4 e da caravana no 5.0-J.5. Roda em ~2,6 s. Cada linha é um resumo só de inteiros:

| Campo | Significado |
|---|---|
| `pd` / `t` | Pontos de decisão / turnos |
| `dec` / `tr` / `om` | Decisão / decisão com troca / ordem pesa |
| `inc` / `aut` | Inclinado / automático |
| `fq` / `fc` / `u` | Forçado por queda / por coordenação / única jogada |
| `le` | Queda evitável |
| `sm` / `sa` | Sensível (M) / sensível (A) |
| `op` / `oc` / `near` | Soma de opções / soma de jogadas na classe / soma de jogadas em quase-empate |
| `td` | Turnos com ao menos uma decisão |
| `cap` | Planejamentos que bateram no teto de simulações |

Valores travados:

```
J.4/vila       pd=14 t=7  dec=7  tr=3 om=6  inc=6  aut=1 fq=0 fc=0 u=0 le=0 sm=2  sa=0 op=311 oc=181 near=26 td=5  cap=0
J.4/caravana   pd=18 t=9  dec=9  tr=1 om=6  inc=8  aut=1 fq=0 fc=0 u=0 le=0 sm=7  sa=2 op=411 oc=252 near=39 td=7  cap=0
J.4/rastros    pd=16 t=8  dec=8  tr=3 om=7  inc=7  aut=1 fq=0 fc=0 u=0 le=0 sm=6  sa=2 op=391 oc=218 near=31 td=7  cap=0
J.4/ravinas    pd=16 t=8  dec=9  tr=4 om=7  inc=5  aut=2 fq=0 fc=0 u=0 le=0 sm=6  sa=1 op=369 oc=213 near=37 td=5  cap=0
J.4/sentinela  pd=22 t=11 dec=11 tr=7 om=10 inc=6  aut=5 fq=0 fc=0 u=0 le=0 sm=9  sa=2 op=465 oc=268 near=36 td=7  cap=0
J.4/kael       pd=26 t=13 dec=12 tr=4 om=12 inc=13 aut=1 fq=0 fc=0 u=0 le=0 sm=8  sa=5 op=520 oc=243 near=44 td=10 cap=0
J.5/caravana   pd=20 t=10 dec=16 tr=4 om=6  inc=3  aut=1 fq=0 fc=0 u=0 le=0 sm=10 sa=5 op=670 oc=418 near=66 td=10 cap=0
```

Se um valor mudar sem mudança intencional de regra ou do bot, algo no comportamento do 5.0-J.4 (ou da J.5) mudou. Em caso de falha, o teste grava os valores obtidos em `android/core/build/reports/decision-probe/travados-divergentes.txt`.

## 6. Arquivos, comandos e resultados

**Criado:** `android/core/src/test/kotlin/br/com/ressonancia/core/playtest/DecisionProbe.kt`, com a classe de teste `DecisionProbeTest` e o objeto `DecisionProbe`. Ele reaproveita, sem alterar, `DuoBreakMeasure.start`/`play`/`parallel`/`diff`/`fmt`, `SidegradeParity.projectRoot` e `UtilityBotPlanner.planDetailed`.

**Sem mudança:** `src/main`, os harnesses existentes, `core/build.gradle.kts` (as variáveis de ambiente chegam à JVM de teste sem propriedade nova) e os goldens.

Os três testes da classe:

| Teste | Quando roda | O que faz |
|---|---|---|
| `lockedBaselineOnFixedSeeds` | Sempre | Valores travados da §5. |
| `optInBattery` | `DECISION_PROBE=1` | Bateria das §§ 2–3. `DECISION_PROBE_SEEDS` escolhe as sementes (padrão 200). Grava `android/core/build/reports/decision-probe/sonda-de-decisoes.md`, numa pasta de build ignorada pelo git. |
| `optInExplain` | `DECISION_PROBE_EXPLAIN=vila:1:J.4,kael:1:J.4` | Leitura humana das 5 melhores jogadas de cada ponto, em `.../decision-probe/explicacao-<luta>-<semente>-<ruleset>.txt`. |

Comandos (Git Bash, a partir de `android/`, com a trava de Gradle do time):

```
./gradlew.bat :core:test --tests '*DecisionProbe*' --console=plain
DECISION_PROBE=1 DECISION_PROBE_SEEDS=500 ./gradlew.bat :core:test --tests '*DecisionProbe*' --console=plain
DECISION_PROBE_EXPLAIN="vila:1:J.4,kael:1:J.4,caravana:1:J.5" ./gradlew.bat :core:test --tests '*DecisionProbe*' --console=plain
```

Resultados (20/12/2026, nesta máquina):

- Bateria de 500 sementes: `BUILD SUCCESSFUL in 44s`. `lockedBaselineOnFixedSeeds` passou em 2,587 s, `optInBattery` levou 37,2 s (6 lutas × 2 rulesets × 500 sementes = 55.092 pontos de decisão, cada um com 3 planejamentos), e `optInExplain` foi pulado.
- Goldens, rodados junto com a sonda na mesma árvore (`--tests '*J4DigestGoldenTest*' --tests '*BehaviorDigestGoldenTest*' --tests '*RulesetDigestRegressionTest*' --tests '*DecisionProbe*'`): `BUILD SUCCESSFUL in 3m 12s`. `BehaviorDigestGoldenTest` passou 3 de 3, `J4DigestGoldenTest` 3 de 3, `RulesetDigestRegressionTest` 2 de 2 e `DecisionProbeTest` 1 de 3, com 2 opt-in pulados. Não rodei a bateria `:core:test` inteira.
- Os valores das §§ 2–3 foram copiados do `sonda-de-decisoes.md` gerado nessa execução.

## 7. Limitações

1. **A sonda é relativa ao bot.** Ela mede as opções que a utilidade do bot distingue, no horizonte de um turno: até o fim da vez dos inimigos, com o parceiro passando. Guardar uma carta para o turno seguinte, que é uma escolha humana real, não tem valor para o bot, e por isso não aparece.
2. **A busca do bot é em feixe** (largura 6, até 400 simulações). As jogadas que a poda descarta não entram na contagem, então "Opções" e "Jogadas na classe" são limites inferiores. As melhores jogadas, que são as que decidem "decisão" e "automático", ficam no feixe.
3. **A classe do plano é a do bot.** As regras de coordenação (envio de Ponte devido, promoção, quebra chamada) restringem a classe. Para uma pessoa, enviar ou não a Ponte seria uma escolha. Na prática essas restrições quase nunca esgotam a classe (forçado por coordenação ≤ 0,1%).
4. **J.5 em `bot+bot`.** O bot nunca envia "Quebrar", só "Atacar". O 2º a planejar vê então o objetivo de quebra ponderado na utilidade (`breakBonus`), e nunca a obrigação de quebrar. Esse bônus fica **fora** dos grupos da "troca", então uma decisão "quebrar × reduzir a matilha" conta como decisão, mas não como decisão com troca. A quebra combinada por duas pessoas (`coop`) não é medida aqui.
5. **Vida cheia e lutas isoladas.** A "queda evitável" em 0% vale para lutas que começam com a Vida cheia. Na jornada a dupla chega gasta, e o número deve subir. A sonda não roda sobre jornadas nesta entrega.
6. **As perturbações de intenção são contrafactuais.** Cancelar tudo (M) é extremo de propósito. Trocar o alvo (A) não recalcula regras de escolha de alvo que dependem de Vida. Nenhuma das duas substitui uma intenção de outro ciclo, e a variante "próxima intenção do ciclo" ficou de fora: no Eco-Lobo, ela repetiria a Mordida em ⅔ dos casos.
7. **Ganho do sinal do parceiro (BE-1, último item): não medido.** Fica para uma rodada seguinte, comparando o 2º a planejar com e sem os sinais do 1º.
8. **Árvore de trabalho com outras trilhas.** Os valores foram travados com as edições ainda não commitadas das trilhas A, B e C em `GameEngine.kt`, `EnemyRules.kt` e outros arquivos. Se alguma delas mudar o comportamento do J.4 (não deveria: os goldens protegem), o teste travado vai acusar a mudança.

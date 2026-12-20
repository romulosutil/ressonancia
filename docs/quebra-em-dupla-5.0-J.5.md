# Quebra em Dupla — contrato do ruleset `5.0-J.5`

16/12/2026. **Estado: programada como teste local (só na build debug) e medida em simulação. Não passou no portão da §9, então o `5.0-J.4` continua sendo o padrão.** A regra foi aprovada pelo autor em 16/12/2026. O resultado e as decisões abertas estão na §12. Ninguém jogou ainda. As regras abaixo são **B** e os números são **T**. Uma revisão de game design leu a primeira versão contra o código; a §11 lista o que mudou.

## 1 Por que existe

O jogo foi aprovado, mas a gameplay foi chamada de "vazia". Três causas, com fonte:

| Causa | Evidência |
|---|---|
| Os inimigos comuns repetem a mesma pergunta todo turno. | `EnemyRules.kt:100` (morder, morder, uivar) e `:135` (guarda, golpe, golpe) |
| Cooperar quase não compensa. | Kael, `5.0-J.1`: `coop+coop` 6,31 turnos e 24,6% de Vida perdida; `ego+ego` 6,42 turnos e 15,6% (`jornada-0.3.0-calibracao.md` §4 e §6) |
| O risco está mal distribuído. | `5.0-J.4`: nas lutas medidas antes de Kael, derrota de 0% a 1,1%. Em Kael, 0% com dois bots e **28,5%** com dois novatos (`sidegrade-tecnicas-j4.md` §2, 1ª tentativa) |

São simulações com perfis heurísticos, não partidas com pessoas.

**Objetivo:** criar em toda luta ao menos um momento em que a dupla precisa combinar o que fazer, e em que combinar vale mais que cada um bater no seu alvo. Na caravana e em Kael, ao menos dois.

**Fora do escopo:** cartas novas, bênçãos, economia, Voltéria, sala remota, arte nova.

**Seria um fracasso se:** a quebra acontecesse sozinha, sem ninguém pensar nela; se virasse a única jogada certa; ou se Kael ficasse mais duro para quem está começando.

## 2 A regra

> **Golpe carregado · Quebra N.** Se a dupla acertar este inimigo com **N cartas** no mesmo turno, **pelo menos uma de cada herói**, o golpe quebra.

### 2.1 O que conta

| Conta 1 acerto | Não conta |
|---|---|
| Cada carta que causa ao menos 1 de dano recebido no inimigo, mesmo se a Guarda absorver tudo | Reflexão, contra-ataque, Ressonância e golpe adiado |
| Cada inimigo atingido por uma carta de área | Golpes extras da mesma carta: uma ação conta no máximo 1 por inimigo |
| Ponte jogada como ataque | Ponte enviada ao parceiro |
| Supremo | Carta sem dano |

A contagem é por inimigo e zera no fim do turno. Os dois heróis precisam estar de pé. Com um deles Caído não há quebra, e a interface não mostra o contador.

### 2.2 O que acontece ao quebrar

A quebra resolve logo **depois que a carta que completou a contagem termina todos os seus efeitos**, incluída a Ressonância Dupla, se houver. Assim, essa carta não ganha o próprio bônus, mas a próxima ganha.

| Quem | Efeito |
|---|---|
| Inimigo comum | A intenção é cancelada. |
| Elite e chefe (Especial) | O Especial perde 40% do dano. Não é cancelado. |
| Todos | O inimigo recebe **Estilhaçar**, com o bônus vigente (hoje, +50% na próxima carta de Ataque). |

- Cada golpe carregado quebra no máximo uma vez.
- A quebra ignora a Resistência e também não a concede. Congelar e Atordoar seguem como hoje.
- **Congelar e quebrar no mesmo turno:** a contagem continua. No Alfa congelado, a quebra ainda dispersa a matilha. Em elite ou chefe congelado, o golpe já estava cancelado, e a quebra só aplica Estilhaçar.
- **Emenda ao GDD §9.2:** a quebra leva a mitigação do Especial ao máximo atual (2 pontos de 20%) sem tirar Carga, com evento próprio. Não soma com Reescrever Destino: o teto continua 40%.
- Elite e chefe não são cancelados porque a Carga voltaria a 3 no turno seguinte, e a dupla prenderia o inimigo repetindo a quebra.

### 2.3 Um por vez

Nunca há dois golpes carregados anunciados no mesmo turno. Os encontros e ciclos da §3 garantem isso, e um teste confere.

## 3 Inimigos

### 3.1 Lobo Alfa (novo, comum)

Ciclo: **Mordida → Chamado da Matilha → Mordida**. O Chamado é anunciado nos turnos 2, 5 e 8.

O Alfa fica na primeira posição e conta como primeiro lobo: morde o herói de maior Vida. Os Eco-Lobos seguem a ordem depois dele, com os papéis de hoje.

**Chamado da Matilha (carregado):** o Alfa escolhe a presa, o herói de menor Vida no anúncio (empate: quem tem a Iniciativa). O Alfa e todo aliado comum vivo atacam a presa neste turno.

- **Dano de cada um:** a Mordida ou o Golpe dele, mais Uivo e Fúria acumulados, mais o bônus do Chamado.
- Alvo e dano ficam fixos no anúncio, como manda o GDD §9.1. Se a presa cair no meio, vale a regra atual para alvo Caído.
- O aliado que responde não avança o próprio ciclo: ele retoma no turno seguinte de onde parou.

| Resposta da dupla | O que acontece |
|---|---|
| **Quebrar** o Alfa | O ataque inteiro se desfaz: ninguém ataca. |
| Derrubar o Alfa antes da vez dos inimigos | Igual à quebra. |
| Derrubar um aliado | Só o ataque dele some. |
| Congelar o Alfa | Só o ataque do Alfa some. A matilha já ouviu. |
| Provocar | Todos os ataques vão para quem provocou. |

### 3.2 Sentinela de Lasca

Ciclo: **Cobrir → Golpe → Golpe Pesado**.

- **Cobrir** (era Erguer Lasca): dá Guarda ao outro inimigo vivo, fixado no anúncio. Se ele cair antes, ou se a Sentinela estiver sozinha, ela mesma recebe.
- **Golpe Pesado (carregado):** um ataque mais forte no herói de maior Vida.

### 3.3 Sentinela Ancestral e Kael

O ciclo e o dano não mudam. O Marco Ancestral e o Juízo das Cinzas passam a ser golpes carregados. Sem quebra, batem como hoje; com quebra, 40% menos. Assim a regra só pode aliviar o golpe de Kael, nunca endurecê-lo.

### 3.4 Eco-Lobo

Sem mudança. Ele é o soldado da matilha.

## 4 Encontros de Solvarra

As chaves de luta, recompensas, Crônica e escolhas não mudam. Mudam a composição e, em ravinas, também o título e o texto da cena, que hoje falam só de matilha.

| Ato | Luta | Hoje | `5.0-J.5` | O que ensina |
|---|---|---|---|---|
| 1 | `vila` | 2 Eco-Lobos | Lobo Alfa + Eco-Lobo | Um acerto de cada um quebra o golpe. |
| 1 | `rastros` | Sentinela de Lasca + Eco-Lobo | igual | Cobrir muda o alvo; Golpe Pesado ensina a quebra. |
| 2 | `caravana` | 3 Eco-Lobos | Lobo Alfa + 2 Eco-Lobos | Quebrar ou reduzir a matilha? |
| 4 | `ravinas` | 2 Eco-Lobos | Lobo Alfa + Sentinela de Lasca | Alfa protegido, com dois golpes carregados em turnos diferentes (Chamado em 2, 5 e 8; Golpe Pesado em 4 e 9). |
| 4 | `sentinela` | Ancestral + Eco-Lobo | igual | Quebrar a elite ou se livrar do lobo? |
| 5 | `kael` | Kael | igual | Quebrar o Juízo custa quase o turno todo: sobra uma ação para defender. |

**Ameaça** (`ThreatCatalogue`): o Alfa vale 3. Vila 5 (teto 6), caravana 7 (teto 7), ravinas 6 (teto 11).

## 5 Números (T)

| Nível | Alfa: Vida / mordida / bônus do Chamado | Quebra do Alfa | Sentinela: Cobrir / Golpe / Golpe Pesado | Quebra da Sentinela |
|---|---|---|---|---|
| 1 | 120 / 12 / +4 | 2 | 14 / 14 / 20 | 2 |
| 2 | 120 / 12 / +3 | 3 | 15 / 15 / 21 | 2 |
| 3 | 130 / 16 / +4 | 3 | 16 / 16 / 23 | 3 |
| 4 | 144 / 22 / +4 | 3 | 18 / 17 / 25 | 3 |
| 5 | 155 / 24 / +4 | 3 | 20 / 18 / 26 | 3 |

| Especial (principal / outro herói) | Sem quebra (igual a hoje) | Com quebra | Quebra |
|---|---|---|---|
| Marco Ancestral, nível 4 | 30 / 15 | 18 / 9 | 3 |
| Juízo, Fase 1 | 30 / 13 | 18 / 7 | 5 |
| Juízo, Fase 2 | 37 / 19 | 22 / 11 | 5 |

Os demais números do nível ficam como no `5.0-J.4`. Todos entram no catálogo central, nenhum na UI, no bot ou no texto.

**Por que 5 em Kael:** ele é o único alvo, e metade das cartas de cada deck base causa dano. Com 4, a quebra sairia quase sozinha.

**Contas de referência, feitas à mão:**

- **Caravana, turno 2:** três ataques de 15 na mesma presa somam 45, contra 68 de Vida máxima da Ilsa no nível 2.
- **Caravana, turno 5, com os dois Eco-Lobos vivos e já fortalecidos por um Uivo:** 15 + 20 + 20 = 55. Uma Ilsa já ferida cai se a dupla ignorar o anúncio.
- **Vida do Alfa:** uma dupla causa cerca de 110 até o fim do turno 2 se bater só nele. Com 120, ele costuma chegar ao primeiro Chamado.
- **Duração da caravana:** a Vida total sobe de 270 para 300. A mediana de dois bots, hoje 4,5 turnos, iria a cerca de 5,0, no limite do alvo.

## 6 Combinar sem revelar o plano

- **Sinal novo, "Quebrar":** "Vou acertar o inimigo do golpe carregado." Só aparece quando há um golpe carregado anunciado e ocupa um dos dois sinais do turno. Como há no máximo um golpe carregado, o sinal não precisa dizer o alvo.
- **Contador no inimigo:** "Quebra 0/3 · falta Rhen e Ilsa".
- **Anúncio completo:** o inimigo carregado mostra N; o Cobrir mostra quem será protegido; cada aliado mostra "respondendo ao Chamado".
- **Prévia:** mostra só os acertos do próprio plano ("seu plano: 2 de 3") e avisa que o resto depende do parceiro. Nunca usa o plano secreto dele.
- **Primeira vez:** uma dica curta no primeiro golpe carregado que a pessoa vê, em qualquer rota.

## 7 Bot parceiro

- Se o humano sinalizar "Quebrar", o bot reserva **metade de N, arredondada para cima**, em cartas que acertem o inimigo carregado. Se não tiver tantas, usa as que tiver.
- Sem o sinal, o bot pesa a quebra pela utilidade, só quando o parceiro deu um sinal de ataque.
- **O bot não envia o sinal "Quebrar".** No solo, ele planeja depois que o humano confirma (`RessonanciaViewModel.kt:1679-1695`), e o aviso chegaria tarde. Quem chama a quebra é o humano, e a dica da primeira vez diz isso.
- O portão de queda continua acima de tudo: o bot não deixa alguém cair para quebrar.
- É uma versão nova da política. `bridge-7` e `bridge-8` ficam congeladas.

## 8 Compatibilidade

- **Ruleset novo.** T.1, T.2, J.1, J.2 e J.4 não mudam, e os goldens atuais ficam idênticos.
- **Alcance:** só jornadas offline novas de Solvarra. Saves em andamento terminam nas regras em que começaram. Voltéria segue em J.2 e a sala remota em J.1.
- **Registro em dois passos:** nasce nas candidatas locais (`candidateRulesets` e `localPlaytestRulesets`), que o servidor já recusa. Só ao passar no portão da §9 vai para `supportedRulesets` e vira o `closedTestJourneyRuleset`.
- **Sinal só no J.5:** a interface, o `validatePlan` do motor e o servidor recusam "Quebrar" nos demais rulesets. Hoje `CombatScreen.kt:1637` lista todo sinal existente, o que levaria o novo aos outros modos.
- **Estado novo** com `@EncodeDefault(NEVER)`: a contagem do turno e a marca de quebrado.
- **Uma função só** decide a quebra, usada por resolução, prévia e bot.
- **Anúncio em duas etapas no J.5:** hoje cada inimigo é revelado sem ver os outros. O Chamado e o Cobrir são montados depois que todos têm o seu ciclo.
- **Encontros por ruleset:** a composição da §4 é lida da configuração pela chave da luta, em um lugar só (`EchoRules.effectiveAct`). Textos da cena, narrador e orçamento de ameaça leem a mesma fonte.
- **Alfa em todo `when` de inimigo:** Vida inicial, revelação, texto da consequência e retrato. O ramo padrão do retrato mostraria Kael (`WorldVisualAssets.kt:237`).
- **Teo (0.8):** a regra fala em "cada herói" e "quem provocou", nunca em Rhen ou Ilsa. Ele entra no ruleset que for padrão quando chegar.
- **Arte:** o Alfa usa o sprite do Eco-Lobo, maior e com luz de líder. O efeito da quebra usa só sprites `vfx_*` e `rememberVfxRenderKit()`.

## 9 Medição e portão

Antes de medir, a base é refeita no `5.0-J.4` com os mesmos perfis e sementes, porque os números de cooperação da §1 são do J.1.

Os perfis simulados precisam aprender a regra: `coop` sinaliza e tenta quebrar, `ego` ignora a quebra e `nov` continua no maior dano impresso.

| Critério para virar padrão | Alvo |
|---|---|
| Vida perdida na caravana e em Kael | `coop+coop` menor que `ego+ego` |
| A quebra é uma escolha, **medida em cada luta** | `coop+coop` quebra de 50% a 90% dos golpes carregados; `ego+ego`, menos de 50% |
| O momento acontece | ao menos 1 golpe carregado por luta na mediana; 2 na caravana e em Kael |
| O Alfa não morre cedo | derrubado antes de resolver o 1º Chamado em até 25% das lutas |
| Duração (mediana) | comuns 3–5, elite 4–6, Kael 6–8 turnos |
| Derrota de `nov+nov` em Kael, 1ª tentativa | no máximo 3 pontos acima da base J.4 refeita (hoje 28,5%) |
| Derrota de competentes em Kael | até 2% |
| Quedas da Ilsa no turno 2 da caravana | medidas e relatadas |
| Técnicas à venda | as 18 refeitas na paridade D1-A, já no `5.0-J.5` |

Baixar a derrota do novato em Kael para 4–10% é uma meta separada: o `5.0-J.4` já está longe dela, e esta regra não promete resolver isso.

Se um critério falhar, ajusto os números da §5 e meço de novo. Se continuar falhando, a regra volta ao autor. Simulação não prova diversão: o último passo é o autor jogar.

## 10 Alternativas consideradas

| Caminho | Por que não agora |
|---|---|
| Refazer as bênçãos fracas | Melhora a escolha entre lutas, mas as lutas continuam iguais. |
| Só ritmo e mapa da jornada | Tira atrito, não cria decisão. |
| Exigir os dois acertos no mesmo marcador de ação | Depende de adivinhar o plano secreto do parceiro. |
| Barra de postura que atravessa turnos | Dilui o momento de combinar e acrescenta um medidor permanente. |

## 11 O que a revisão mudou

| Antes | Agora | Motivo |
|---|---|---|
| Marco e Juízo 20% mais fortes sem quebra | Dano igual ao de hoje | Novatos já perdem 28,5% em Kael |
| Quebra 4 em Kael | Quebra 5 | Com 4, sairia quase sozinha |
| Alfa com 100 de Vida no nível 1 | 120 | Morreria antes do primeiro Chamado. A revisão sugeriu 130; fiquei em 120 para a caravana não passar de 5 turnos |
| O bot também sinalizava | Só o humano chama a quebra | No solo, o sinal do bot chegaria tarde |
| Derrota do novato de 4–10% como portão | Não piorar a base | O alvo já nascia reprovado |
| Casos em aberto | Congelar + quebrar, alvo do Alfa, empate da presa e sinal fora do J.5 | Estavam indefinidos |

**Decisões minhas que o autor pode trocar:**

1. A presa do Chamado será quase sempre a Ilsa, que tem menos Vida. Isso dá função a Provocar e à Guarda, mas põe a pressão nela.
2. Em Kael, quebrar compete com defender, em vez de vir de graça com o ataque.

## 12 Resultado da medição (16/12/2026)

Simulação com perfis heurísticos, não partidas com pessoas. Números da §5 sem alteração, 1.000 sementes por luta e 2.400 na paridade. Detalhes: [medição](../entregas/evidencias-0.8.0/quebra-em-dupla-medicao-r1.md) e [ajuste](../entregas/evidencias-0.8.0/quebra-em-dupla-ajuste.md).

| Critério da §9 | Medido | Resultado |
|---|---|---|
| Vida perdida, `coop` × `ego` | caravana 42,2% × 29,0%; Kael 46,0% × 16,4% | falha |
| A quebra é uma escolha, em cada luta | só a caravana passa (54,7% × 4,8%) | falha |
| O momento acontece | rastros: mediana 0; caravana: 1 nas duplas com novato | falha |
| O Alfa não morre cedo | no pior caso, 4,0% | passa |
| Duração | todas as lutas no alvo | passa |
| `nov+nov` em Kael, 1ª tentativa | 28,9% → 12,0% | passa |
| Competentes em Kael | no pior caso, 0,4% | passa |
| Quedas da Ilsa no turno 2 da caravana | 0% em todas as duplas | medido |
| Técnicas em paridade | 15 de 18 | falha |

**O ajuste de números não resolve.** Nenhum conjunto da §5 passa em tudo. O melhor chega a 18 de 18 técnicas, mas pede Quebra 3 para o Alfa da vila e Quebra 3 para o Juízo. Isso contraria a §4 ("um acerto de cada um quebra o golpe") e a §5 ("por que 5 em Kael"): o `ego` passaria a quebrar 87,7% dos Juízos sem querer. Por isso o catálogo não mudou.

**O que a medição ensinou:**

- **Quebrar compensa contra a matilha.** A mesma dupla `coop` perde menos Vida quando tenta quebrar: −8,6 pontos na vila, −6,9 na caravana, −11,3 nas ravinas e −3,2 em Kael. Na Sentinela Ancestral não compensa (+0,5).
- **O primeiro critério mede mais o perfil que a regra.** Sem tentar quebrar, o `coop` simulado já perde 49,1% na caravana e em Kael.
- **Em rastros, o golpe carregado quase não aparece.** O Golpe Pesado sai no turno 3, e a Sentinela costuma cair antes. Abrindo com Golpe → Golpe Pesado → Cobrir, a mediana sobe de 0 para 1, sem dois golpes carregados juntos.
- **No solo, o novato sofre mais.** Com um novato e o bot, a caravana sobe de 24–29% para 40–41% de Vida perdida, porque ninguém chama a quebra.

**Decisões do autor (DQ):**

1. **DQ-1:** trocar a ordem da Sentinela para Golpe → Golpe Pesado → Cobrir?
2. **DQ-2:** trocar o primeiro critério por "a mesma dupla perde menos Vida quando tenta quebrar"?
3. **DQ-3:** em Kael, manter a Quebra 5 (difícil, com duas técnicas fora da paridade) ou baixar para 3 (quase automática)?
4. **DQ-4:** o bot deve tentar quebrar a matilha mesmo sem o sinal, para ajudar quem está começando?

# Rodada 1 · Game design de card game e combate (gd-cardgame)

20/12/2026. Diagnóstico somente leitura. **O que fiz:** li o GDD 5.0 (§4, §6–§9, §11), o ROADMAP, o contrato da J.5 e suas duas evidências (`entregas/evidencias-0.8.0/quebra-em-dupla-medicao-r1.md` e `quebra-em-dupla-ajuste.md`), `cartas-base-e-estilos.md` §3 e §12, além do código de `EnemyRules`, `DuoBreakRules`, `DelayedStrikeRules`, `RulesetCatalogue`, `BreakCoordinationCatalogue` e `PlayerProfiles`. **O que não fiz:** não rodei simulação nem joguei. Os números citados vêm das simulações com perfis heurísticos já registradas, não de partidas com pessoas. Quando algo é leitura minha do código, ou só opinião, digo isso no ponto.

## (a) Diagnóstico

### 1. Decisões por turno

- **O espaço de decisão é pequeno.** Cada herói tem 3 habilidades × 3 cópias + 3 Pontes (`content/DeckRules.kt:10`). A mão tem no máximo 4 ids distintos. Toda carta custa 1 ação, de 3 por turno (GDD §6.3, `game_design_document.md:201-210`). Não há curva de custo, carta cara nem turno grande contra turno pequeno. Um turno é escolher 3 de no máximo 4 tipos, mais o alvo.
- **O alvo desaparece em metade das lutas.** Contra Kael, e contra a Ancestral depois que o lobo cai, só existe um alvo.
- **Atacar ou defender é quase automático.** A intenção é anunciada com alvo e valor fixos (GDD §9.1, `:299-301`). Só vale defender quando alguém cairia. No solo, o bot ainda assume essa decisão pelo humano: Provoca cerca de 4× mais (PB-5, `docs/ROADMAP.md:290`).
- **Inimigos comuns repetem um ciclo fixo de 3 passos.** São `EnemyRules.kt:100-133` (Mordida, Mordida, Uivo) e `:161-215` (Guarda, Golpe, Golpe). Pela busca, a interface não lê `cycleStep`, então nem o próximo passo aparece. O ciclo é previsível, mas não dá para planejar em cima dele.
- **O Supremo segue uma regra.** O bot usa U quando o parceiro também tem U, quando a janela vai expirar ou quando o alvo está com até 20% de Vida (GDD `:357`). Não há trade-off de tempo.
- **Informação insuficiente onde a cooperação mora.** A Inspiração (+7/+8 no próximo Ataque do parceiro) só rende se o parceiro atacar numa janela posterior. A resolução intercala 1/1, 2/2, 3/3 a partir da Iniciativa (GDD `:243`), e o plano dele é secreto. O jogador aposta sem ver.
- **Um sinal morto.** "Curar" existe (`model/IdsAndEnums.kt:144`), mas nenhuma carta cura (GDD `:148`).

**Estimativa (leitura minha, não medida):** 1 a 2 decisões reais por turno nas lutas com vários inimigos e 0 a 1 contra Kael fora do turno do Juízo. É coerente com a palavra "vazia". A métrica M0, na seção (c), mede isso.

### 2. A cooperação compensa?

**Hoje, não.** No `5.0-J.4`, sem a regra nova, a dupla `coop` perde **47,6%** da Vida na caravana e a `ego`, **21,6%**. Em Kael, 49,4% contra 19,9% (medição r1, linhas 53-54 e 92-93). Na J.5 a distância cai na caravana (42,2 × 29,0) e fica igual em Kael (46,0 × 16,4).

A ablação mostra que **quebrar compensa contra a matilha**. A mesma dupla `coop` perde 8,6 pontos a menos na vila, 6,9 na caravana e 11,3 nas ravinas. `bot+bot` com o sinal perde 9,9 e 13,2 a menos (ajuste §2, linhas 71-80). **Não compensa contra alvo único:** +0,5 na Ancestral; em Kael, −3,2 para o `coop` e +1,5 para os bots.

A causa é de regra, não de número: **um "acerto" é uma carta que causa dano** (contrato §2.1, linha 31; `DuoBreakRules.kt:98-102`). Contra alvo único, quebrar vira "ataque com tudo", e as cartas que mais cooperam atrapalham:

- Inspiração não conta acerto. Em Kael, o `nov+nov`, que só bate, quebra **71,8%** dos Juízos. O `ego` quebra 41,1% e o `coop`, 32,6% (r1, linhas 92-94).
- Na Ancestral, o `ego` quebra **87,6%** sem querer (r1, linha 80).

Histórico, outro ruleset, só como sinal: nos T.x, Ponte e Elo quase empatavam com não usá-los (C6/E2 em `analises/auditoria-2026-10-27/t3v2-resultados/bracos-ablacoes-seeds150.md`).

### 3. Achado novo: por que Onda e Dragão reprovam

As duas técnicas que reprovam em Kael têm a mesma base: o Ataque delas é **golpe adiado** (`cartas-base-e-estilos.md` §12).

- **Onda do Sol Nascente:** +7,8 pp de derrota em Kael com `nov+nov`.
- **Dragão do Crepúsculo:** +9,8 pp (r1, linhas 106 e 117).

O golpe adiado detona **depois** que os inimigos agem e "não é golpe direto" (`DelayedStrikeRules.kt:7-12`), e o contrato diz que ele não conta (linha 31). Assim, um Rhen com a Onda não tem nenhuma carta da mão que conte acerto, a não ser a Ponte jogada. O ajuste já suspeitava disso ("logo abaixo de 5 acertos", ajuste §5). O código confirma o mecanismo; a contagem por turno não foi medida.

Isso pesa na economia: as duas estão à venda por Diamantes no J.4 (`RulesetCatalogue.kt:2386-2389`). Se a J.5 virar padrão assim, quem comprou fica com um deck pior.

## (b) Recomendação DQ-1 a DQ-4 e o destino da J.5

**DQ-1, ordem da Sentinela: sim, mas por encontro (B).**

- **Regra:** o passo inicial do ciclo passa a ser dado do encontro (`JourneyEncounterOverride`). Rastros começa em Golpe → Golpe Pesado → Cobrir; ravinas mantém a ordem de hoje.
- **Por quê:** é a única mudança que leva rastros de 0 para 1 golpe carregado (ajuste §3, linhas 89-101). Nas ravinas, a troca desfaz o ajuste recomendado. Nunca houve dois golpes carregados juntos.
- **Custo:** 5 a 7 pontos de Vida em rastros.

**DQ-2, primeiro critério: sim, trocar (B), em duas partes.**

- (i) **Ablação pareada:** a mesma dupla perde ao menos 3 pp de Vida a menos quando tenta quebrar, em vila, caravana e ravinas.
- (ii) **A distância não pode crescer:** a diferença `coop − ego` na J.5 fica menor ou igual à do J.4 refeito.
- **Por quê:** o critério antigo mede o perfil. O `coop` já perdia o dobro no J.4.
- **Pendência nova:** corrigir o perfil `COOP`, como a P20 fez com o novato. Rodar no J.4 as ablações `coopne`, `coopnb` e "sem Provocar" para saber o que custa Vida.

**DQ-3, Quebra do Juízo: manter 5. Nunca 3.**

- **Por que não 3:** com 3, o `ego` quebra 87,7% (ajuste, linha 10). É o fracasso que o contrato prevê na §1: a quebra sairia sozinha.
- **Por que manter 5:** a paridade falha por regra, não por número. A correção é a CG-1. Se a paridade ainda falhar depois dela, testar a CG-2 antes de baixar o limiar.

**DQ-4, bot quebra sem sinal: sim, só no Chamado da Matilha (T).**

- **Regra:** contra elite e chefe, nada muda. Contra o Chamado, o bot reserva a parte dele (`ownShare`, `BreakCoordinationCatalogue.kt:16`) sem esperar o sinal, desde que o humano não tenha sinalizado Defender.
- **Por quê:** o humano continua decidindo, porque a quebra só sai se ele também acertar. O contador "falta você" vira a lição da primeira vez.
- **Evidência:** `nov(R)+bot(I)` subiu de 29,1% para 41,2% de Vida perdida na caravana, porque ninguém chama a quebra (r1, linha 57).
- **Validar:** voltar a no máximo a base do J.4 nessa dupla, sem piorar `bot+bot`.

**A J.5 deve seguir com ajustes, não ser substituída.** É a única regra do projeto medida que cria uma decisão de dupla com retorno. Na caravana, o `coop` quebra 54,7% e o `ego`, 4,8%. O defeito está na definição de acerto contra alvo único e nos golpes adiados, não no conceito. As alternativas da §10 do contrato continuam piores.

## (c) Propostas

**M0 (medição, P): contar decisões.**

- **Métrica:** no `UtilityBotPlanner`, registrar por turno o tamanho do conjunto de quase-empate e a margem entre o melhor plano e o melhor plano de "outra família" (outro alvo, ou defender no lugar de atacar). Um turno com margem acima de um limiar conta como decisão automática.
- **Onde:** `BotDecisionTrace`, só nos harnesses.
- **Para que serve:** é a linha de base de todas as propostas abaixo.

**CG-1: o golpe adiado conta 1 acerto ao marcar (B, esforço P).**

- **Problema:** seção (a), item 3.
- **Regra:** a carta que aplica uma marca de golpe adiado no inimigo carregado conta 1 acerto para a quebra quando a ação resolve. A detonação não conta de novo. As demais linhas da §2.1 ficam iguais.
- **Arquivos:** `DuoBreakRules.recordHit`, no caminho de marcação do `GameEngine` e do `DelayedStrikeRules`; contrato §2.1; testes `DuoBreak*`.
- **Medição:** `DUO_BREAK_TUNE=parity3` e depois `parity` com as 18 técnicas. Na D1-A, o Δ de derrota em Kael com `nov+nov` precisa ficar em até 5 pp para a Onda e o Dragão. O `ego` precisa quebrar menos de 50% em Kael.
- **Risco:** a Sentença da Aurora (Inspiração com golpe adiado) passa a contar e o Elo não. É preciso conferir a paridade da Sentença.
- **Impacto:** só a J.5, que ainda é candidata. Nada no J.4 nem nos goldens.

**CG-2: Quebra em combo, quando o parceiro prepara (T, esforço P–M).**

- **Problema:** contra alvo único, quebrar significa bater com tudo, e a Inspiração atrapalha.
- **Regra:** um Ataque que acerta o inimigo carregado conta **2 acertos** em vez de 1 se, nesta ação, consumir um bônus de Inspiração do parceiro ou se a carta tiver sido promovida pelo parceiro neste turno. A Sincronia não conta para isso.
- **Efeito na mesa:** em Kael, com Quebra 5, a rota "Clamor + Ataque reforçado + Elo + Ataque reforçado + Ataque" chega a 5 e deixa 1 ação livre para defender. O `ego` continua precisando de 5 ataques. É a gramática "Prepara/Aproveita" do §2 de cartas-base virando quebra, e é o momento de hype que o autor quer.
- **Arquivos:** `DuoBreakRules.settleAction` e o evento que já registra o consumo do bônus do parceiro.
- **Medição:** `DuoBreakMeasurementHarness`. Em Kael e na Ancestral, o `coop` quebra entre 50% e 90% e o `ego` menos de 50%. A derrota de `nov+nov` em Kael fica até 3 pp acima da base. Ablação do `coop` em Kael com Δ de pelo menos −3 pp.
- **Risco:** paridade do Pacto Antigo, do Despertar Rubro e da Cruz do Amanhecer.

**CG-3: Prenúncio, mostrar o próximo passo (B, esforço P).**

- **Problema:** o ciclo determinístico é invisível, então ninguém planeja entre turnos.
- **Regra:** os inimigos de ciclo mostram o passo seguinte ("depois: Chamado"). Os de Carga mostram quantos turnos faltam para o Especial. Sem RNG novo; Kael continua rolando o dado para a intenção normal.
- **Arquivos:** uma função pura no `core` (próximo passo a partir do `cycleStep`) e a interface.
- **Medição:** teste de unidade em que o prenúncio do turno T é igual à revelação de T+1, por 12 turnos, para cada perfil de inimigo de ciclo. O efeito na diversão só se mede com pessoas.

**CG-4: Fôlego, guardar uma ação (T, esforço M).**

- **Problema:** toda carta custa 1 e as ações não acumulam, então não há decisão de tempo.
- **Regra:** passar uma ação paga guarda 1 Fôlego (teto 1). No turno seguinte, o Fôlego vira uma 4ª ação paga, que se perde se não for usada. Ele muda uma regra B do GDD §6.3 ("sem acumular") e entra em ruleset novo.
- **Efeito:** junto com a CG-3, cria a jogada "segurar para o turno do Chamado".
- **Arquivos:** estado novo do herói com `@EncodeDefault(NEVER)`, `GameEngine`, `validatePlan`, beam do bot e interface do 4º marcador.
- **Medição:** mais de 50% dos Fôlegos gastos em turno de golpe carregado; duração dentro das metas; paridade D1-A.
- **Risco:** custo do beam do bot e dois turnos que viram um.

**CG-5: intenções que reagem ao estado público (T, esforço M).**

- **Problema:** os inimigos comuns fazem sempre a mesma pergunta.
- **Regra:** um desvio por inimigo, decidido no anúncio por um estado visível.
  - **Eco-Lobo:** se o companheiro de matilha caiu no turno anterior, troca o Uivo por "Fúria do Sobrevivente" (Mordida + Uivo acumulado).
  - **Sentinela de Lasca:** com 15 ou mais de Guarda, troca o Cobrir por Golpe.
  - O efeito é criar ordem de abate e um motivo para tirar a Guarda.
- **Medição:** `EnemyPressureProbeTest` e `J4MeasurementHarness`, com mediana de pelo menos 3 intenções distintas por luta comum e duração nas metas.

**CG-6 (B, P):** tirar o sinal "Curar" enquanto nenhuma carta curar.

**Prioridade:** CG-1 (corrige a J.5) → CG-2 (cooperar vira quebrar) → CG-3 (barata e libera a CG-4). A CG-4 e a CG-5 vêm depois da M0.

## (d) O que NÃO mexer

- Os rulesets T.1, T.2, J.1, J.2 e J.4, os goldens e os bots `bridge-7` e `bridge-8`.
- A função única de dano. A CG-1 e a CG-2 mudam só a contagem de acertos em `DuoBreakRules`, que já serve à resolução, à prévia e ao bot.
- O teto de mitigação de 40% do Especial e "elite e chefe não são cancelados". Sem isso, a dupla prende Kael repetindo a quebra.
- A Quebra 2 na vila como tutorial, mesmo com o novato quebrando 98,5% ali.
- Custos variáveis de carta e mão de 4 cartas. Mexem na fundação, e o autor já preferiu 6 cartas e 3 ações.

## (e) Dependências com outras áreas

- **UX/UI:** contador "falta você/parceiro", prenúncio, 4º marcador (CG-4) e o selo de combo da CG-2, com sprites `vfx_*`.
- **Storytelling:** texto do Chamado e do Fôlego; título da cena de rastros, se a CG-5 entrar.
- **Bot (gd-rpg / backend):** `bridge-9-quebra`, versão nova para a DQ-4 e a CG-2, e o custo do beam com a CG-4.
- **Produto:** a paridade das técnicas vendidas (Onda e Dragão) bloqueia a J.5 como padrão.
- **Autor:** DQ-1 a DQ-4, a pendência do perfil `COOP` e uma sessão jogada da J.5 depois da CG-1.

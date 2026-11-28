# Etapa 8, Passo 2 — Medição `bridge-7-elo-janela` × `bridge-8-utilidade` (04/11/2026)

> **Isto é simulação**, não partida com pessoas e não teste em aparelho. Os "jogadores" são os perfis do harness: o bot de produção de cada
> política e o substituto `NOVATO` (`Profile.NOVATO`, ruído 0,05). Nenhum humano jogou nada nesta etapa.

Contrato: `docs/prompts-0.6.0/etapa-8-bot-por-utilidade.md`, Passo 2, com as marcas "(Revisão GD 04/11)".
Tabelas completas, geradas pelo harness: `entregas/evidencias-0.6.0/etapa-8-medicao/rodada-1/tabelas.md` (valores finais) e
`.../rodada-0/tabelas.md` (catálogo de entrada). CSVs ao lado de cada `tabelas.md`:
`lutas-por-carta.csv` (uma linha por luta), `jogadas-por-carta.csv`, `p11.csv`, `jornadas-bot.csv` e `nov-bot-lutas.csv` (uma linha por luta
`nov+bot`, 1ª tentativa).

**Correção pós-auditoria (04/11/2026).** O `nov+bot` foi medido de novo com **3.500 sementes por orientação**
(`entregas/evidencias-0.6.0/etapa-8-medicao/rodada-1-nov3500/`, só a parte `nov`: `tabelas.md` e `nov-bot-lutas.csv`), para que **cada
luta** tenha ≥ 1.000 pares, como pede o contrato: na rodada-1, com 1.000 sementes, as lutas de rota tinham só 319–523 pares. As sementes
1..1.000 são as mesmas da rodada-1 (a medição nova as contém). As tabelas e os vereditos `nov+bot` abaixo (§3.5, §4, §6) são os da medição
nova; o resto da rodada-1 vale como estava. A métrica da Sentença passou de "passou" para **inconclusivo** (§3.2, §4). Mesmo código e
catálogo (`catalogo-2`): a correção do rastro da decisão (B8.12) não muda nenhuma jogada (os 2 goldens novos ficaram idênticos).

## 0. Antes de medir: sinais por ops (Tarefa A)

- **Regra nova (B8.7, Implementação 04/11):** carta de tipo `GUARD` ou `POSTURE` com op defensiva (Guarda, redução, imunidade, reflexão ou
  Provocar) publica **Defender**, mesmo com dano. Freeze/Stun continua publicando Congelar, com precedência. Motivo: o tipo da carta é
  público na mão do parceiro, e "Vai causar dano a um inimigo." numa carta do tipo Guarda engana o humano.
- Código: `UtilityCoordination.roleOf` (+ `defensive(op)`), em `android/core/src/main/kotlin/br/com/ressonancia/core/bot/utility/`.
- Paridade dos sinais (`UtilityParityTest.signalRolesByOpsMatchTheBridge7ListExceptTheListedOnes`): Brado Rubro e Geada Protetora (B/P/O)
  voltam a bater com o bridge-7. As diferenças restantes são só as 3 esperadas: Impacto do Alvorecer Ouro, Nevasca Fina Ouro e Ponte de
  Geada Ouro publicam Congelar (Freeze/Stun por ops; o bridge-7 só publicava Congelar no ramo da Prisão). Teste verde.
- Contrato atualizado na linha (B8.7), com a marca "(Implementação 04/11)".
- **Goldens novos:** a correção dos sinais **não** mudou nenhum dos 2 (conferidos com as 200 sementes do `(a)`,
  `BOT_UTILITY_DIGEST_SEEDS=200`, e as 600 jornadas do `(b)`). Eles só foram regravados depois, pela rodada de ajuste 3 (§5).

## 1. Método

Harness: `android/core/src/test/kotlin/br/com/ressonancia/core/bot/utility/UtilityMeasurementHarness.kt`, **opt-in** (`BOT_MEASURE=1`; sem a
variável o teste é ignorado, como `SIDEGRADE_PARITY`). Na bateria padrão ele conta como 1 teste ignorado e não roda nada.

- **Formato "200 lutas por carta" (etapa-5 §7).** O mesmo do `VolteriaBotTest`: os 5 encontros de Voltéria (2 drones; Segurança + drone;
  3 drones; Executor + drone; Aurora com a Carga de abertura), no nível do ato, com a Sobrecarga, ciclados pela semente 1..200; deck-base com
  só a carta trocada pelo `alternativeTo` (Ponte: a Ponte da dupla); `Random(seed)` da luta. Mais uma célula de referência com o deck-base.
  Duplas: `bot+bot`, `nov(R)+bot(I)` e `bot(R)+nov(I)`. O laço de luta do harness é o mesmo do `CoopPlaytestHarness.fight` (a 1ª semente de
  cada célula é conferida contra ele: estado final idêntico) e lê os planos, para o alvo da Gaiola, os pedidos de promoção e as simulações.
- **Jornadas `bot+bot`:** as 600 de Voltéria do golden (3 Crônicas × solo e dupla × sem e com Provas × sementes 1..50) e as J.2 com Provas
  dos 3 cenários de bot do golden `journey-5.0-J.2-provas` (solo e dupla com o deck do Presente; dupla aleatória com tudo), sementes 1..50.
- **`nov+bot`** (novato no herói humano, bot no outro: o solo real): jornadas com Provas no primeiro mundo (ruleset J.2) e em Voltéria
  (Crônica vazia), **3.500 sementes por orientação** (`nov(R)+bot(I)` e `bot(R)+nov(I)`; rodada `rodada-1-nov3500`), 1ª tentativa de cada
  luta. Kael e Aurora têm 3.500 pares; as lutas de rota, 1.138–1.820 cada (a rota divide as jornadas), todas ≥ 1.000. (A rodada-1 usou 1.000
  sementes: 319–523 pares nas lutas de rota, abaixo do pedido do contrato.) Diferença pareada (b8 − b7) com IC95 normal (média ± 1,96 × erro-padrão).
- **Pareamento:** nas lutas, a mesma semente e o mesmo `Random`. Nas jornadas, o rótulo do cenário semeia o sorteio e leva o código do perfil
  (`bot` × `botu`); por isso o `JourneyPlaytestHarness.Scenario` ganhou dois campos opcionais, fora do rótulo e nulos por padrão (nenhuma
  jornada de antes muda; os 13 goldens conferem): `seedLabel` (o mesmo nos dois braços) e `forcedHumanHero` (o sorteio do herói humano ainda é
  consumido). Nas jornadas `bot+bot` o rótulo de sorteio é o do bridge-7, então o braço b7 é exatamente o dos goldens.
- Para o `nov+bot` foi preciso criar a combinação (não existia): é o `Scenario` solo com `forcedHumanHero` e o par (NOVATO, BOT|BOT_UTILITY)
  na orientação certa. Nenhum perfil novo.

**Definições das métricas da P11** (só ações de heróis pilotados por bot; formato 200 lutas por carta; critério na dupla `bot+bot`, que é a
da etapa-5 §7; as duplas `nov+bot` ficam como informação):
- Último Compasso: jogadas em Bronze/Prata ÷ lutas em que um Último Compasso Bronze/Prata esteve na mão do bot no início de algum turno.
- Fornalha: Fornalhas seguidas, no mesmo turno, de uma carta de Ataque executada pelo Rhen ÷ Fornalhas jogadas.
- Sentença: marcas do bot (`DelayedStrikeMarked`) sem `DelayedStrikeDetonated` no mesmo turno ÷ marcas.
- Gaiola: Gaiolas com alvo (do plano) num chefe/elite vivo com Carga ≥ 1 no início do turno ÷ Gaiolas jogadas quando havia um.
- Fio P/O: Fios Prata/Ouro jogados num turno com golpe anunciado no Rhen (intenção viva, não cancelada, componente de dano no Rhen) ÷ Fios P/O.
- Alvorada (só relatório): Alvoradas cujo alvo do 1º dano já tinha levado, antes no turno, dano de carta/Supremo do parceiro ÷ Alvoradas.
- Ignição Ouro (só relatório): Ignições Ouro seguidas, no mesmo turno, de um Ataque do Rhen ÷ Ignições Ouro.

## 2. Comandos

```powershell
$env:JAVA_HOME = "$PWD\.tooling\jdk-21.0.12.1+1"; $env:ANDROID_HOME = "$PWD\.tooling\android-sdk"; $env:ANDROID_USER_HOME = "$PWD\.tooling\android-user"; $env:GRADLE_USER_HOME = "$PWD\.tooling\gradle-user"
$env:BOT_MEASURE = "1"; $env:BOT_MEASURE_ROUND = "rodada-1"   # opcionais: BOT_MEASURE_PARTS=cards,journeys,nov  BOT_MEASURE_FIGHTS=200  BOT_MEASURE_NOV_SEEDS=1000
.\android\gradlew.bat -p android :core:test --tests "*UtilityMeasurementHarness*" --offline --console=plain --rerun-tasks
```

Medição `nov+bot` da correção (só a parte `nov`, 3.500 sementes por orientação):

```powershell
$env:BOT_MEASURE = "1"; $env:BOT_MEASURE_ROUND = "rodada-1-nov3500"; $env:BOT_MEASURE_PARTS = "nov"; $env:BOT_MEASURE_NOV_SEEDS = "3500"
.\android\gradlew.bat -p android :core:test --tests "*UtilityMeasurementHarness*" --offline --no-daemon --console=plain --rerun-tasks
```

Tempo da correção: `nov` 74,6 s; 1 min 54 s com a compilação. Tempo da rodada-1 (máquina do autor, 16 threads): cartas 18,7 s; jornadas `bot+bot` 8,4 s; `nov+bot` 21,7 s; ~1 min 17 s com a compilação.

## 3. Tabelas principais (rodada 1, catálogo final)

### 3.1 Formato 200 lutas por carta, `bot+bot`

Todas as 2.800 lutas (14 células × 200) terminaram em vitória nas duas políticas: derrota 0% → sem poder de medida para derrota.

| Carta | Turnos b7 | b8 | Δ turnos [IC95] | Vida perdida % b7 | b8 | Jogadas b7 | b8 |
|---|---|---|---|---|---|---|---|
| Canhão de Forja | 4,47 | 4,38 | −0,10 [−0,19; −0,00] | 18,2 | 13,1 | 728 | 578 |
| Núcleo Giratório | 4,41 | 4,31 | −0,10 [−0,18; −0,01] | 17,5 | 13,6 | 762 | 625 |
| Queda da Bigorna | 4,11 | 4,07 | −0,05 [−0,12; 0,03] | 20,0 | 17,1 | 663 | 657 |
| Martelo do Colosso | 4,30 | 4,18 | −0,12 [−0,20; −0,04] | 17,2 | 13,4 | 607 | 567 |
| Fornalha Azul | 4,25 | 4,25 | 0,00 [−0,07; 0,07] | 16,9 | 15,1 | 76 | 106 |
| Último Compasso | 4,21 | 4,08 | −0,14 [−0,22; −0,05] | 17,0 | 15,3 | 62 | 343 |
| Gaiola de Prismas | 4,42 | 4,39 | −0,03 [−0,11; 0,06] | 11,6 | 8,4 | 691 | 717 |
| Sentença em Contagem | 4,03 | 3,99 | −0,04 [−0,12; 0,04] | 19,9 | 16,5 | 717 | 685 |
| Fio Condutor | 4,00 | 3,99 | −0,01 [−0,09; 0,07] | 14,3 | 11,1 | 737 | 626 |
| Ignição Compartilhada | 4,35 | 4,31 | −0,04 [−0,12; 0,04] | 16,6 | 13,5 | 615 | 619 |
| Colmeia de Luz | 4,23 | 4,22 | −0,01 [−0,09; 0,07] | 15,7 | 11,6 | 157 | 166 |
| Espelho Reverso | 4,13 | 4,16 | +0,04 [−0,05; 0,12] | 17,9 | 13,0 | 154 | 343 |
| Alvorada Dupla | 4,25 | 4,18 | −0,07 [−0,15; 0,02] | 16,3 | 12,1 | 963 (+228 envios) | 991 (+228 envios) |
| (deck-base) | 4,23 | 4,20 | −0,03 [−0,11; 0,05] | 16,2 | 12,2 | — | — |

As duplas `nov(R)+bot(I)` e `bot(R)+nov(I)` no mesmo formato também venceram as 2.800 lutas cada, nas duas políticas (tabelas na rodada-1).
Nas 42 células (14 × 3 duplas) a média de turnos subiu no máximo +0,04 (Espelho, `bot+bot`); nas duplas `nov+bot`, no máximo +0,02.

### 3.2 Métricas da P11 (`bot+bot`, critério) e "só relatório"

| Métrica | bridge-7 | bridge-8 | Δ [IC95, não pareado] | Melhor é | Critério |
|---|---|---|---|---|---|
| Último Compasso: jogadas B/P por luta com ele na mão | 0,005 (1/194) | 0,595 (119/200) | — | maior | **passou** |
| Fornalha: bônus consumido no mesmo turno | 0,0% (0/76) | 99,1% (105/106) | +99,1 pp [97,2; 100,9] | maior | **passou** |
| Sentença: marca perdida | 17,0% (122/717) | 16,6% (114/685) | −0,4 pp [−4,3; 3,5] | menor | **inconclusivo** (Δ dentro do ruído: o IC95 cruza 0; ver abaixo e §6) |
| Gaiola: em chefe/elite com Carga ≥ 1 | 94,7% (320/338) | 98,1% (360/367) | +3,4 pp [0,6; 6,2] | maior | **passou** |
| Fio P/O: em turno com golpe no Rhen | 70,3% (298/424) | 79,4% (309/389) | +9,2 pp [3,2; 15,1] | maior | **passou** |
| Alvorada com Sincronia | 73,4% (707/963) | 57,8% (573/991) | −15,6 pp [−19,7; −11,4] | — | só relatório |
| Ignição Ouro: +4 consumido no mesmo turno | 95,0% (171/180) | 93,9% (168/179) | −1,1 pp [−5,9; 3,6] | — | só relatório |

Sentença em `bot+bot`: −0,4 pp [−4,3; 3,5] não distingue as políticas, então o critério fica **inconclusivo** (antes estava "passou pela
estimativa"). Com o novato no outro herói a melhora é significativa (18,8% → 13,7%, abaixo), e ~77% das marcas perdidas pelo bridge-8 em
`bot+bot` (88 de 114) morrem pelo golpe final do parceiro, que o bot não conhece (regra de ouro 2).

Com o bot no dono da carta e o novato no outro herói (informativo): Sentença perdida 18,8% → 13,7% (−5,1 pp [−8,5; −1,7]); Gaiola
79,2% → 95,6% (+16,3 pp [12,3; 20,4]); Fio P/O 69,7% → 74,0%; Último Compasso 0,005 → 0,685; Fornalha 0% → 95,8%.

Sentença perdida pelo golpe final **do parceiro** (o bot não conhece as ações do parceiro): `bot+bot` b7 84 de 122, b8 88 de 114. As perdas
causadas pelo próprio bot caíram de 38 para 26.

### 3.3 Simulações por turno (bridge-8)

| Dupla | Planejamentos | Média | Máximo | Teto (400) atingido |
|---|---|---|---|---|
| bot+bot (200 lutas × 14 decks) | 21.792 | 46,3 | 130 | 0 |
| nov(R)+bot(I) | 13.026 | 46,1 | 124 | 0 |
| bot(R)+nov(I) | 11.360 | 47,0 | 130 | 0 |

### 3.4 Jornadas `bot+bot` (conjuntos dos goldens)

| Conjunto | Jornadas por política | Concluídas b7 / b8 | Derrota na 1ª tentativa b7 / b8 | Vida perdida % (1ª tent.) b7 → b8 | Violações |
|---|---|---|---|---|---|
| Voltéria (600) | 600 | 600 / 600 | 0 / 0 (de 1.850 lutas) | 13,3–16,5 → 11,1–12,7 (por grupo) | 0 / 0 |
| J.2 com Provas (3 cenários × 50) | 150 | 150 / 150 | 0 / 0 (de 475 lutas) | 11,5 / 11,1 / 16,0 → 7,8 / 7,9 / 13,0 | 0 / 0 |

Por luta (Voltéria, 1ª tentativa, todos os grupos): turnos b7 → b8 — mercado 2,89 → 2,83; sinal 2,94 → 3,04; bonde 3,92 → 3,76;
executor 4,55 → 4,55; Aurora 5,99 → 5,90. J.2: rastros 3,11 → 3,09; vila 3,05 → 2,92; caravana 3,94 → 3,83; ravinas 3,45 → 3,36;
sentinela 4,64 → 4,69; Kael 6,30 → 6,37. Maior alta: +0,10 (sinal).

Empréstimos do bot no solo (300 jornadas solo de Voltéria, B8.9): Último Compasso 0 → 46, Espelho 0 → 45, Colmeia 33 → 61,
Fornalha 15 → 30; Canhão 74 → 41, Núcleo 79 → 58, Sentença 96 → 70, Gaiola 84 → 65, Ignição 59 → 41.

### 3.5 `nov+bot` — derrota e turnos por luta (1ª tentativa, 3.500 sementes por orientação, ≥ 1.000 pares por luta)

Medição da correção pós-auditoria (`rodada-1-nov3500/tabelas.md`, §3). Diferença pareada b8 − b7, IC95 normal. Todas as 22 lutas têm
≥ 1.000 pares (mínimo 1.138, sentinela J.2 `nov(R)+bot(I)`); nenhuma jornada ficou sem par.

| Grupo | Luta | Pares | Derrota b7 | b8 | Δ derrota pp [IC95] | Δ turnos [IC95] | Veredito derrota | Veredito turnos |
|---|---|---|---|---|---|---|---|---|
| J.2 nov(R)+bot(I) | 1:vila | 1.773 | 0,0% | 0,0% | 0,0 [0,0; 0,0] | +0,02 [0,00; 0,05] | sem poder de medida (b7 < 2%) | passou |
| J.2 nov(R)+bot(I) | 1:rastros | 1.727 | 0,0% | 0,0% | 0,0 [0,0; 0,0] | +0,01 [−0,02; 0,03] | sem poder de medida (b7 < 2%) | passou |
| J.2 nov(R)+bot(I) | 2:caravana | 1.731 | 0,0% | 0,0% | 0,0 [0,0; 0,0] | +0,05 [0,03; 0,08] | sem poder de medida (b7 < 2%) | passou |
| J.2 nov(R)+bot(I) | 4:ravinas | 1.210 | 0,0% | 0,0% | 0,0 [0,0; 0,0] | +0,01 [−0,02; 0,03] | sem poder de medida (b7 < 2%) | passou |
| J.2 nov(R)+bot(I) | 4:sentinela | 1.138 | 0,0% | 0,0% | 0,0 [0,0; 0,0] | −0,10 [−0,13; −0,07] | sem poder de medida (b7 < 2%) | passou |
| J.2 nov(R)+bot(I) | 5:kael | 3.500 | 0,4% | 0,0% | −0,4 [−0,6; −0,2] | +0,11 [0,08; 0,14] | sem poder de medida (b7 < 2%) | passou |
| J.2 bot(R)+nov(I) | 1:vila | 1.773 | 0,0% | 0,0% | 0,0 [0,0; 0,0] | −0,07 [−0,09; −0,05] | sem poder de medida (b7 < 2%) | passou |
| J.2 bot(R)+nov(I) | 1:rastros | 1.727 | 0,0% | 0,0% | 0,0 [0,0; 0,0] | −0,13 [−0,15; −0,11] | sem poder de medida (b7 < 2%) | passou |
| J.2 bot(R)+nov(I) | 2:caravana | 1.775 | 0,0% | 0,0% | 0,0 [0,0; 0,0] | −0,16 [−0,18; −0,13] | sem poder de medida (b7 < 2%) | passou |
| J.2 bot(R)+nov(I) | 4:ravinas | 1.162 | 0,0% | 0,0% | 0,0 [0,0; 0,0] | −0,10 [−0,12; −0,07] | sem poder de medida (b7 < 2%) | passou |
| J.2 bot(R)+nov(I) | 4:sentinela | 1.167 | 0,0% | 0,0% | 0,0 [0,0; 0,0] | −0,17 [−0,20; −0,14] | sem poder de medida (b7 < 2%) | passou |
| J.2 bot(R)+nov(I) | 5:kael | 3.500 | 0,1% | 0,0% | −0,1 [−0,2; 0,0] | 0,00 [−0,02; 0,03] | sem poder de medida (b7 < 2%) | passou |
| Voltéria nov(R)+bot(I) | 1:sinal | 1.757 | 0,0% | 0,0% | 0,0 [0,0; 0,0] | −0,02 [−0,04; 0,00] | sem poder de medida (b7 < 2%) | passou |
| Voltéria nov(R)+bot(I) | 1:mercado | 1.743 | 0,0% | 0,0% | 0,0 [0,0; 0,0] | −0,01 [−0,03; 0,02] | sem poder de medida (b7 < 2%) | passou |
| Voltéria nov(R)+bot(I) | 2:bonde | 1.820 | 0,0% | 0,0% | 0,0 [0,0; 0,0] | +0,04 [0,01; 0,07] | sem poder de medida (b7 < 2%) | passou |
| Voltéria nov(R)+bot(I) | 4:executor | 1.771 | 1,0% | 0,2% | −0,8 [−1,3; −0,3] | −0,11 [−0,14; −0,08] | sem poder de medida (b7 < 2%) | passou |
| Voltéria nov(R)+bot(I) | 5:aurora | 3.500 | 6,7% | 4,2% | −2,5 [−3,5; −1,6] | +0,03 [−0,01; 0,07] | **passou** | passou |
| Voltéria bot(R)+nov(I) | 1:sinal | 1.757 | 0,0% | 0,0% | 0,0 [0,0; 0,0] | −0,12 [−0,14; −0,10] | sem poder de medida (b7 < 2%) | passou |
| Voltéria bot(R)+nov(I) | 1:mercado | 1.743 | 0,0% | 0,0% | 0,0 [0,0; 0,0] | −0,08 [−0,10; −0,06] | sem poder de medida (b7 < 2%) | passou |
| Voltéria bot(R)+nov(I) | 2:bonde | 1.788 | 0,0% | 0,0% | 0,0 [0,0; 0,0] | −0,16 [−0,18; −0,13] | sem poder de medida (b7 < 2%) | passou |
| Voltéria bot(R)+nov(I) | 4:executor | 1.774 | 0,1% | 0,0% | −0,1 [−0,3; 0,0] | −0,25 [−0,28; −0,22] | sem poder de medida (b7 < 2%) | passou |
| Voltéria bot(R)+nov(I) | 5:aurora | 3.500 | 3,7% | 1,4% | −2,2 [−2,9; −1,6] | −0,05 [−0,08; −0,02] | **passou** | passou |

Só as duas Auroras têm derrota do bridge-7 ≥ 2%; nelas, Vida perdida e quedas (Δ por luta, IC95):

| Grupo | Luta | Δ Vida perdida humano | Δ Vida perdida bot | Δ quedas humano ×100 | Δ quedas bot ×100 |
|---|---|---|---|---|---|
| Voltéria nov(R)+bot(I) | 5:aurora | −2,0 [−2,7; −1,3] | −3,1 [−3,7; −2,4] | −2,4 [−3,4; −1,4] | −3,3 [−4,4; −2,3] |
| Voltéria bot(R)+nov(I) | 5:aurora | −2,3 [−2,8; −1,8] | −2,6 [−3,1; −2,0] | −2,5 [−3,3; −1,8] | −2,4 [−3,2; −1,7] |

Nas outras 20 linhas a derrota do bridge-7 é 0–1,0% (a maior: executor de Voltéria `nov(R)+bot(I)`, 1,0% → 0,2%, −0,8 [−1,3; −0,3]):
sem poder de medida pelo critério. Nelas a comparação é por Vida perdida e quedas:
- quedas: nenhuma piora (nenhum IC acima de 0); Kael J.2 `nov(R)+bot(I)` −0,5 e −0,7 por 100 lutas; executor `nov(R)+bot(I)` −1,3 e −1,1;
- Vida perdida do **bot**: cai em 11 das 20 linhas, fica igual em 3 e sobe em 6, todas com o bot no Rhen (até +8,8 em ravinas);
- Vida perdida do **humano**: com o bot no **Rhen** cai em todas as lutas (−3,6 a −16,0 por luta), exceto rastros/sinal (0); com o bot na
  **Ilsa** sobe nas lutas de rota cedo (+4,8 a +11,7: vila, rastros, ravinas, sinal, mercado) e cai nas outras (−1,0 a −4,6).
- Média de turnos: maior alta +0,11 [0,08; 0,14] (Kael J.2 `nov(R)+bot(I)`); nenhuma linha passa de +0,3.

Comparado com a rodada-1 (1.000 sementes), nenhum veredito mudou: as estimativas ficaram dentro de ±0,5 pp (derrota) e ±0,05 (turnos), com
IC mais estreitos.

Vida perdida por luta (1ª tentativa, todos os grupos) e Provocar/Guarda do bot (só relatório, PB-5), 3.500 jornadas por linha:

| Grupo | Política | Vida perdida humano / bot | Quedas humano / bot por luta | Provocar do bot (com golpe no humano) | Guarda dada ao humano |
|---|---|---|---|---|---|
| J.2 nov(R)+bot(I) | b7 | 21,34 / 18,94 | 0,002 / 0,002 | — | 69.366 |
| J.2 nov(R)+bot(I) | b8 | 22,15 / 14,00 | 0,000 / 0,000 | — | 90.440 |
| J.2 bot(R)+nov(I) | b7 | 16,56 / 21,47 | 0,001 / 0,000 | 4.149 (2.815) | 154.532 |
| J.2 bot(R)+nov(I) | b8 | 10,69 / 20,86 | 0 / 0 | 17.438 (12.568) | 152.556 |
| Voltéria nov(R)+bot(I) | b7 | 24,79 / 20,11 | 0,027 / 0,031 | — | 80.821 |
| Voltéria nov(R)+bot(I) | b8 | 24,98 / 17,28 | 0,017 / 0,018 | — | 87.222 |
| Voltéria bot(R)+nov(I) | b7 | 17,56 / 26,69 | 0,015 / 0,017 | 4.072 (2.642) | 166.796 |
| Voltéria bot(R)+nov(I) | b8 | 13,29 / 25,24 | 0,006 / 0,008 | 15.187 (9.988) | 163.465 |

(Os heróis só "caem" nas derrotas: as quedas do humano e do bot andam juntas.)

Pedidos de promoção do parceiro (formato por carta, `bot+bot`; o `NOVATO` nunca pede promoção, então em `nov+bot` são 0): b7 4.339 pedidos,
136 atropelados; b8 4.332, 219 atropelados. Contando só os pedidos que o bot **viu** ao planejar (parceiro com a Iniciativa planejou antes):
b7 2.883 (1 atropelado), b8 2.783 (**0**). Os atropelos restantes são de turnos em que o Rhen planejou antes do pedido existir. Movimento
grátis que fundiu uma carta pedida: b7 1.458, b8 1.230 (o movimento grátis é regra, B8.14 não o filtra).

## 4. Critério (B), linha a linha (rodada 1; `nov+bot` da correção, 3.500 sementes por orientação)

| Critério | Onde | Resultado |
|---|---|---|
| Derrota `nov+bot` não piora > 2 pp (limite inferior do IC95 > 2 pp) | Aurora, `nov(R)+bot(I)` (3.500 pares) | **passou** (−2,5 [−3,5; −1,6]) |
| idem | Aurora, `bot(R)+nov(I)` (3.500 pares) | **passou** (−2,2 [−2,9; −1,6]) |
| idem | as outras 20 lutas `nov+bot` (1.138–3.500 pares) | **sem poder de medida** (b7 0–1,0% < 2%); nenhuma piora de quedas; Vida perdida em §3.5 |
| Derrota caindo > 5 pp (PB-1) | todas | **não aconteceu** (maior queda: −2,5 pp na Aurora). Nada recalibrado. |
| Média de turnos não sobe > 0,3 | 22 lutas `nov+bot` | **passou** (máx. +0,11) |
| idem | 14 células × 3 duplas, 200 lutas por carta | **passou** (máx. +0,04) |
| idem | jornadas `bot+bot` (por luta, 1ª tentativa) | **passou** (máx. +0,10) |
| Último Compasso melhora | `bot+bot` | **passou** (0,005 → 0,595) |
| Fornalha melhora | `bot+bot` | **passou** (0% → 99,1%) |
| Sentença melhora | `bot+bot` | **inconclusivo** (17,0% → 16,6%, −0,4 pp [−4,3; 3,5]: o IC cruza 0); com o novato, 18,8% → 13,7% (significativo); ~77% das perdas do b8 são do golpe do parceiro |
| Gaiola melhora | `bot+bot` | **passou** (94,7% → 98,1%, IC [0,6; 6,2]) |
| Fio P/O melhora | `bot+bot` | **passou** (70,3% → 79,4%) |
| Alvorada, Ignição Ouro | `bot+bot` | só relatório |

## 5. Rodadas de ajuste (Passo 2)

As rodadas 1 (BEAM_WIDTH 4 → 6) e 2 (curva (b) linear) são do Passo 1 e estão no KDoc do catálogo.

| Rodada | Mudança | Por quê | Resultado |
|---|---|---|---|
| 0 (entrada, `catalogo-1`) | — | — | Todos os critérios passaram pela estimativa, mas a **Gaiola** empatava: 94,7% (320/338) × 94,7% (341/360), +0,05 pp [−3,3; 3,4]. Tratei como "não melhorou". Sentença 17,0% → 16,4%. (`etapa-8-medicao/rodada-0/`) |
| exploração A | (d) −400 → −800 | Valorizar o corte de Carga do chefe/elite, que é o valor da Gaiola sem dano grande | Gaiola 98,1% (+3,4 pp [0,6; 6,2]); outras métricas iguais dentro de ±1 pp; turnos e Vida perdida iguais; cenários B8.8 verdes. (`explora-d800/`, só cartas) |
| exploração B | (d) −800 **e** (f) −300 → −600 | Tentar baixar a Sentença perdida pelo desperdício | Sentença 16,8% (não melhorou); Fornalhas jogadas 106 → 96. **Rejeitada**; (f) voltou a −300. (`explora-d800-f600/`, só cartas) |
| **3 (final, `catalogo-2`)** | (d) −800 | exploração A | Todos os critérios passam (§4). Goldens novos regravados (§7). Manifesto atualizado. (`rodada-1/`) |

Nada de caso especial no código; nenhuma regra de jogo mudou. `BEAM_WIDTH`, teto, curvas e os outros pesos ficaram iguais.

**Catálogo final** (`BotUtilityCatalogue.VERSION = "bridge-8-utilidade/catalogo-2"`): BEAM_WIDTH 6, teto 400, margem de histerese 3.000;
pesos a 1.000, b 600, c −3.000, **d −800**, e 150, e' 300, f −300, g 50, h 1.000; curvas, limiares e parâmetros como no `catalogo-1`.

## 6. Achados e pendências

- **PB-1 (dificuldade do solo):** nenhum sinal de queda > 5 pp. Onde há poder de medida (Aurora), a derrota `nov+bot` cai 2,2–2,5 pp, e
  a Vida perdida e as quedas caem em quase todas as lutas: o solo fica um pouco mais fácil, abaixo do limite. Leve ao autor como dado.
- **PB-5 (o bot faz o trabalho do humano):** sinal **forte** com o bot no Rhen: ele Provoca ~4× mais (J.2, 3.500 jornadas: 4.149 → 17.438
  Posturas com Provocar; 2.815 → 12.568 com golpe anunciado na Ilsa humana), e a Vida perdida da Ilsa humana cai 35% na J.2 (16,6 → 10,7 por
  luta) e 24% em Voltéria (17,6 → 13,3). Postura do Leão jogada 621 → 2.572 nas 600 jornadas de Voltéria. Com o bot na Ilsa, a Guarda dada ao Rhen
  humano sobe 8% (Voltéria) a 30% (J.2), mas o Rhen humano perde **mais** Vida nas lutas de rota cedo (+4,8 a +11,7) e o bot Ilsa perde menos: a curva
  côncava (c) prefere que o herói de mais Vida apanhe. Decisão do autor (PB-5 A/B/C).
- **Alvorada com Sincronia caiu** (73% → 58% em `bot+bot`; 71% → 54% com o bot no Rhen). O bridge-7 batia sempre no inimigo de menor
  Vida com os dois heróis, o que gera Sincronia "de graça"; o bridge-8 espalha conforme a utilidade e só busca a Sincronia com um inimigo
  vivo (B8.4). Só relatório, mas a Etapa 9 deve lembrar disso ao medir a Alvorada (B8.10, cartas-mundos §7.1).
- **Sentença (inconclusivo):** a melhora em `bot+bot` é pequena e não significativa (−0,4 pp [−4,3; 3,5]), então o critério não pode ser
  dado como cumprido nem como falho; ~77% das marcas perdidas pelo bridge-8 (88 de 114) morrem pelo golpe final do
  **parceiro**, que o bot não conhece (regra de ouro 2). As perdas causadas pelo próprio bot caíram 38 → 26; com o novato no outro herói,
  18,8% → 13,7% (significativo). Pendência possível: usar o sinal Atacar do parceiro para evitar marcar com 1 inimigo vivo — fora desta etapa.
- **Pedido de promoção (B8.14):** 0 atropelos entre os pedidos que o bridge-8 viu; os 219 atropelos restantes são de turnos em que o pedido
  ainda não existia quando o bot planejou (pedido feito depois, pela Ilsa). O movimento grátis fundiu carta pedida 1.230 vezes
  (fora do escopo, contado).
- **Jogadas por carta:** Último Compasso 62 → 343 e Espelho 154 → 343 em 200 lutas (P11 e B8.9); Canhão 728 → 578, Núcleo 762 → 625 e
  Fio 737 → 626 caem (o bridge-8 troca dano por defesa quando há golpe anunciado).
- **Sem poder de medida:** as jornadas `bot+bot` (0 derrotas em 1ª tentativa nas duas políticas) e 20 das 22 lutas `nov+bot` (mesmo com
  ≥ 1.000 pares por luta, o bridge-7 perde 0–1,0% delas). A
  diferença de força real das políticas aparece na Vida perdida (−20 a −30% em `bot+bot`) e na Aurora.
- O harness mede no código atual; nada aqui foi jogado por pessoas nem em aparelho.

## 7. Goldens e bateria

- **Goldens novos (B8.11), regravados uma vez** com `BOT_UTILITY_DIGEST_WRITE=1`, **só por causa da rodada de ajuste 3** ((d) −400 → −800;
  a correção dos sinais da §0 não mudou nenhum deles):
  - `behavior-bot-utility-5.0-T.2-seeds-1-200.txt`: `3532D097…` → `7E147CC455D92FDB5B435B3D3F1B30EB26E80898E52C449DCCF5E682DF5DF940` (254 de 800 linhas mudaram);
  - `journey-volteria-utility-5.0-J.2-seeds-1-50.txt`: `7C35E749…` → `E5F37EBA158EA4C350F07F3285EBD6C47B72CCBFA0166F295A3D7AEEAEB6B39C` (166 de 600 linhas; 600/600 jornadas concluídas).
- **Os 13 goldens antigos:** SHA-256 idênticos aos de `.work-backups/pre-etapa8-bot-utilidade-20261104/golden-sha256.txt`.
- **Bateria completa** (`--rerun-tasks`, comando do contrato), 04/11/2026: BUILD SUCCESSFUL em 6 min 33 s. core 628 testes (4 ignorados:
  os 3 opt-in de antes + o `UtilityMeasurementHarness`), 0 falhas; server 51, 0 falhas; app 332, 0 falhas; lint 0 erros, 7 avisos;
  `assembleDebug` e `compileDebugAndroidTestKotlin` OK. Soma das suítes: core 192,6 s, server 52,6 s, app 21,3 s.
- **Correção pós-auditoria (04/11/2026)**, mesma bateria (`--rerun-tasks`): BUILD SUCCESSFUL em 6 min 1 s. core 632 testes (4 ignorados),
  0 falhas; server 51, 0 falhas; app 343, 0 falhas; lint 0 erros, 7 avisos; `assembleDebug` (versionName `0.6.0-dev.8`, versionCode 43) e
  `compileDebugAndroidTestKotlin` OK. Os 13 goldens antigos conferem com `golden-sha256.txt` e os 2 novos seguem `7E147CC4…F940` e
  `E5F37EBA…B39C`: a correção do rastro não mudou nenhuma jogada.
- Nenhum teste em aparelho ou emulador nesta etapa; nada foi jogado por pessoas.

## 8. Arquivos deste passo

- `android/core/src/main/kotlin/br/com/ressonancia/core/bot/utility/UtilityCoordination.kt` — `roleOf`/`defensive` (sinais, §0).
- `android/core/src/main/kotlin/br/com/ressonancia/core/content/BotUtilityCatalogue.kt` — `catalogo-2`, (d) −800.
- `android/core/src/test/kotlin/br/com/ressonancia/core/bot/utility/UtilityMeasurementHarness.kt` — novo, opt-in.
- `android/core/src/test/kotlin/br/com/ressonancia/core/bot/utility/UtilityParityTest.kt` — lista de diferenças dos sinais.
- `android/core/src/test/kotlin/br/com/ressonancia/core/bot/utility/BotUtilityCatalogueManifestTest.kt` — versão e peso (d).
- `android/core/src/test/kotlin/br/com/ressonancia/core/playtest/JourneyPlaytestHarness.kt` — `Scenario.seedLabel`, `Scenario.forcedHumanHero`, `rngLabel` (opcionais, nulos por padrão).
- `android/core/src/test/resources/digests/behavior-bot-utility-5.0-T.2-seeds-1-200.txt` e `journey-volteria-utility-5.0-J.2-seeds-1-50.txt` — regravados.
- `docs/prompts-0.6.0/etapa-8-bot-por-utilidade.md` — linha (B8.7), "(Implementação 04/11)".
- `entregas/evidencias-0.6.0/etapa-8-medicao/` — `rodada-0/`, `explora-d800/`, `explora-d800-f600/`, `rodada-1/` (tabelas e CSVs) e
  `rodada-1-nov3500/` (correção pós-auditoria: `nov+bot` com 3.500 sementes por orientação, `tabelas.md` e `nov-bot-lutas.csv`).

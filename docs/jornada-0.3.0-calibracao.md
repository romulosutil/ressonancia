# Jornada 0.3.0 — calibração por simulação (5.0-J.1)

28/10/2026. Esta rodada calibra os números de `JourneyBalance` (`core/.../content/Journey.kt`) contra as metas de simulação de `docs/jornada-0.3.0.md` §2. **Tudo aqui é simulação com substitutos heurísticos de jogadores; não é teste com pessoas.** Os números continuam marcados **B** (regra padrão) até haver playtest humano.

## 1 Resultado em uma linha

Com 1.000 seeds (2.000 lutas de Kael por par, solo e dupla no mesmo aparelho), **todas as metas numéricas passam**: lutas comuns com mediana de 3–5 turnos, elite 5, Kael 6 (competentes) e 8 (nov+nov), derrota de nov+nov na 1ª tentativa de Kael **8,1%** [6,9; 9,3] (com ruído de 20%: **17,8%**), competentes **0%**, cooperar mais rápido que jogar sozinho, Vida perdida % monotônica de ato em ato, **degrau Kael/ato 4 entre 1,00 e 1,17** (meta ≤ 1,6; era 2,2–3,8), nenhuma carta nova domina e nenhuma bênção isolada move a derrota em Kael em mais de 5 pp (máximo 3,8 pp). Três ressalvas honestas na §9: a curva ficou **plana** (Kael é o pico por pouco), o **elite pesa mais que Kael para o novato** em Vida perdida %, e quatro bênçãos rendem quase nada.

## 2 Método

- Harness: `JourneyPlaytestHarness` (`./gradlew :core:journeyPlaytest`), jornadas completas pelo `AdventureEngine` de produção, escolhas de rota, bênção, empréstimo e deck sorteadas por seed, luta jogada pelo mesmo `CoopPlaytestHarness.fight` das rodadas T.2/T.3. Perfis (`PlayerProfiles.kt`): `bot` (BotPlanner de produção), `nov` (maior dano impresso, ignora Ponte e Elo), `coop` (prioriza Ponte, Elo, Supremo coordenado), `ego` (maximiza dano próprio, nunca envia Ponte), `caut` (defesa primeiro). Os perfis humanos jogam com 5% de ações aleatórias; "ruído de 20%" é a régua do `docs/ruleset-5.0-T.3-cand4.md` (o `bot` não tem ruído).
- Amostra: seeds 1–1.000 (antes: 1–600) × modos solo e dupla no mesmo aparelho × decks padrão/aleatório × coleção base/toda (40 cenários de 1.000 jornadas). As tabelas de metas usam **deck padrão e coleção base** (2.000 lutas de Kael por par); as de deck e carta usam todos os cenários. Proporções com IC95 de Wilson; médias com erro-padrão. Nenhuma violação de invariante nas rodadas finais (0 em 122.000 jornadas, todas concluídas).
- **Vida perdida %** de uma luta = (Vida perdida de Rhen + de Ilsa) / (Vida máx. de Rhen + de Ilsa) no nível da luta, na 1ª tentativa, incluindo as derrotas. **Vida perdida % do ato** = média sobre as lutas do ato (todas as rotas, escolhidas ao acaso). O ato 3 não tem luta.
- **Degrau** = Vida perdida % em Kael ÷ Vida perdida % no ato 4 (as duas rotas juntas) — meta ≤ 1,6. Também reportado contra só a Sentinela Ancestral (a rota de elite). **Monotônico** = ato 1 ≤ ato 2 ≤ ato 4 ≤ Kael.
- **A Vida passa de uma luta para a seguinte** (sem cura entre atos além do ganho de nível; o acampamento cura 40% ou tudo). Por isso a derrota em Kael depende da Vida **na chegada**, que o ato 4 corrói; a tabela de Kael mostra a Vida na chegada. Mexer no ato 4 mexe na derrota em Kael.
- Bênçãos: **sonda pareada** (`-PjourneyKaelPerks=all`): a mesma seed e o mesmo caminho até o portão de Kael; na tela de deck do último ato as bênçãos são trocadas por "nenhuma" ou por uma única, e a Vida máx. do Vigor do Elo é ajustada. A diferença é o efeito **isolado** da bênção na luta de Kael. (Uma análise "com vs. sem" sobre jornadas sorteadas não serve: as 4 bênçãos sorteadas se excluem entre si e fabricam efeitos de sinal trocado.)
- Cuidado de método que custou iterações: o primeiro build do Gradle depois de eu reescrever `Journey.kt` por script chegou a usar a versão anterior. Todas as rodadas finais conferem a linha "Números em uso" do `summary.md` (o harness agora a imprime) contra os números pretendidos.

## 3 Números escolhidos

Antes (primeira estimativa) → depois. Inteiros explícitos no catálogo, sem multiplicador escondido. Só importam as linhas que o primeiro mundo luta: nível 1 (vila: 2 Eco-Lobos; rastros: Sentinela de Lasca + Eco-Lobo), nível 2 (caravana: 3 Eco-Lobos), nível 4 (ravinas: 2 Eco-Lobos; Sentinela Ancestral + Eco-Lobo) e Kael. Os níveis 3 e 5 de inimigos comuns/elite não têm luta no mundo 1; foram mantidos monotônicos para jornadas personalizadas.

| nível | Eco-Lobo Vida / mordida / uivo | Sentinela de Lasca Vida / guarda / golpe | Ancestral Vida / guarda / golpe / marco principal / marco secundário |
|---|---|---|---|
| 1 | 66/12/5 → **90/12/5** | 70/10/12 → **90/10/14** | 120/10/10/16/7 (inalterado) |
| 2 | 74/13/5 → **90/12/5** | 78/11/13 → **92/11/15** | 150/12/12/18/8 (inalterado) |
| 3 | 82/14/6 → **98/16/5** | 86/12/14 → **96/12/16** | 190/14/14/21/9 → **190/14/16/20/10** |
| 4 | 90/15/6 → **108/22/4** | 94/13/15 → **104/13/17** | 230/16/16/24/11 → **230/14/26/30/15** |
| 5 | 98/16/7 → **116/24/4** | 102/14/16 → **112/14/18** | 270/18/18/27/12 → **260/16/28/33/16** |

Kael (nível 5), Fase 2 continua em `maxHp / 2` (320):

| | Vida | Juízo principal F1/F2 | Juízo secundário F1/F2 | Lâmina F1/F2 | Varredura F1/F2 | Muralha F2 | Brasa Fria F1/F2 | Carga dupla F1/F2 |
|---|---|---|---|---|---|---|---|---|
| antes | 600 | 35/42 | 16/22 | 23/30 | 14/20 | 8 | 12/18 | 10/16 |
| **depois** | **640** | **30/37** | **13/19** | **20/27** | **12/17** | **7** | **10/15** | **8/14** |

Inalterados: ganho de Vida por nível (Rhen +10, Ilsa +8; 120/92 no nível 5), cura parcial do acampamento (40%), perda do pântano (15%), bônus de Ponte do acampamento (+4), Carga de abertura de Kael, e **todas as magnitudes de bênção** (testadas na §7; o único ajuste foi o texto da Guarda inicial, §8).

A lógica: o dano do Eco-Lobo e do Ancestral sobe de forma mais íngreme que a Vida dos heróis (140 → 212 do nível 1 ao 5), para a Vida perdida % **não cair** do ato 2 para o ato 4 (antes caía de 15,8% para 7,8%); Kael troca dano por Vida (menos letal, luta um pouco mais longa), porque a derrota do novato nele vinha da Vida com que chega e do pico de dano.

## 4 Antes e depois, por luta e par (deck padrão, coleção base, 1ª tentativa)

Antes: seeds 1–600 com os números da primeira estimativa; depois: seeds 1–1.000. "Turnos" = mediana (média).

| par | luta | turnos mediana (média) antes | depois | Vida perdida % antes | depois | derrota 1ª antes | depois |
|---|---|---|---|---|---|---|---|
| bot+bot | vila | 2 (2.4) | 3 (3.0) | 7.9% | 10.0% | 0.0% | 0.0% |
| bot+bot | rastros | 3 (2.7) | 3 (3.1) | 1.5% | 3.9% | 0.0% | 0.0% |
| bot+bot | caravana | 3 (3.4) | 4 (3.8) | 15.8% | 15.4% | 0.0% | 0.0% |
| bot+bot | ravinas | 3 (2.9) | 3 (3.2) | 8.0% | 15.9% | 0.0% | 0.0% |
| bot+bot | sentinela | 4 (4.4) | 5 (4.5) | 7.6% | 17.1% | 0.0% | 0.0% |
| bot+bot | kael | 6 (5.7) | 6 (6.0) | 23.6% | 19.2% | 0.0% | 0.0% |
| coop+coop | vila | 3 (2.6) | 3 (3.2) | 12.9% | 15.5% | 0.0% | 0.0% |
| coop+coop | rastros | 3 (2.8) | 3 (3.2) | 3.2% | 7.4% | 0.0% | 0.0% |
| coop+coop | caravana | 3 (3.4) | 4 (3.9) | 21.7% | 21.5% | 0.0% | 0.0% |
| coop+coop | ravinas | 3 (3.0) | 3 (3.4) | 12.0% | 21.4% | 0.0% | 0.0% |
| coop+coop | sentinela | 4 (4.4) | 5 (4.5) | 10.5% | 22.7% | 0.0% | 0.0% |
| coop+coop | kael | 6 (5.8) | 6 (6.3) | 27.5% | 24.6% | 0.0% | 0.0% |
| ego+ego | vila | 2 (2.5) | 3 (3.0) | 5.4% | 7.4% | 0.0% | 0.0% |
| ego+ego | rastros | 3 (2.8) | 3 (3.1) | 2.2% | 6.2% | 0.0% | 0.0% |
| ego+ego | caravana | 4 (3.5) | 4 (4.0) | 14.7% | 13.9% | 0.0% | 0.0% |
| ego+ego | ravinas | 3 (2.9) | 3 (3.2) | 7.0% | 14.7% | 0.0% | 0.0% |
| ego+ego | sentinela | 4 (4.4) | 5 (4.6) | 6.6% | 16.4% | 0.0% | 0.0% |
| ego+ego | kael | 6 (6.1) | 6 (6.4) | 20.3% | 15.6% | 0.0% | 0.0% |
| caut+caut | vila | 3 (2.6) | 3 (3.1) | 2.8% | 3.2% | 0.0% | 0.0% |
| caut+caut | rastros | 3 (2.9) | 3 (3.3) | 0.1% | 0.6% | 0.0% | 0.0% |
| caut+caut | caravana | 3 (3.4) | 4 (3.9) | 6.1% | 5.2% | 0.0% | 0.0% |
| caut+caut | ravinas | 3 (3.0) | 3 (3.3) | 3.3% | 8.0% | 0.0% | 0.0% |
| caut+caut | sentinela | 5 (4.8) | 5 (4.9) | 3.4% | 8.9% | 0.0% | 0.0% |
| caut+caut | kael | 6 (6.4) | 7 (6.7) | 12.7% | 9.6% | 0.0% | 0.0% |
| nov+nov | vila | 3 (2.8) | 3 (3.5) | 12.5% | 14.4% | 0.0% | 0.0% |
| nov+nov | rastros | 3 (2.9) | 4 (3.6) | 9.6% | 10.8% | 0.0% | 0.0% |
| nov+nov | caravana | 4 (4.0) | 5 (4.6) | 25.1% | 25.4% | 0.0% | 0.0% |
| nov+nov | ravinas | 3 (3.2) | 4 (3.7) | 12.1% | 22.6% | 0.0% | 0.0% |
| nov+nov | sentinela | 5 (5.0) | 5 (5.2) | 26.9% | 44.2% | 0.0% | 0.0% |
| nov+nov | kael | 8 (7.6) | 8 (7.9) | 46.1% | 38.6% | 2.7% | 8.1% |

## 5 Vida perdida % por ato e degrau

| par | ato 1 | ato 2 | ato 4 | ato 5 (Kael) | degrau Kael/ato 4 | degrau Kael/Sentinela | monotônico |
|---|---|---|---|---|---|---|---|
| bot+bot (antes) | 4.6% | 15.8% | 7.8% | 23.6% | 3.04 | 3.12 | NÃO |
| coop+coop (antes) | 8.2% | 21.7% | 11.2% | 27.5% | 2.45 | 2.63 | NÃO |
| ego+ego (antes) | 3.8% | 14.7% | 6.8% | 20.3% | 2.98 | 3.05 | NÃO |
| caut+caut (antes) | 1.5% | 6.1% | 3.4% | 12.7% | 3.78 | 3.75 | NÃO |
| nov+nov (antes) | 11.0% | 25.1% | 19.5% | 46.1% | 2.36 | 1.71 | NÃO |
| bot+bot (depois) | 6.8% | 15.4% | 16.5% | 19.2% | 1.16 | 1.12 | sim |
| coop+coop (depois) | 11.5% | 21.5% | 22.0% | 24.6% | 1.12 | 1.09 | sim |
| ego+ego (depois) | 6.8% | 13.9% | 15.5% | 15.6% | 1.00 | 0.95 | sim |
| caut+caut (depois) | 1.9% | 5.2% | 8.4% | 9.6% | 1.13 | 1.07 | sim |
| nov+nov (depois) | 12.5% | 25.4% | 33.4% | 38.6% | 1.16 | 0.87 | sim |
| bot+bot (antes, ruído 20%) | 4.6% | 15.8% | 7.8% | 23.6% | 3.04 | 3.12 | NÃO |
| coop+coop (antes, ruído 20%) | 8.8% | 23.2% | 13.2% | 30.3% | 2.30 | 2.13 | NÃO |
| ego+ego (antes, ruído 20%) | 5.3% | 17.4% | 9.0% | 24.5% | 2.71 | 2.58 | NÃO |
| caut+caut (antes, ruído 20%) | 2.0% | 8.6% | 4.6% | 16.9% | 3.65 | 3.59 | NÃO |
| nov+nov (antes, ruído 20%) | 11.3% | 26.6% | 22.1% | 48.5% | 2.20 | 1.55 | NÃO |
| bot+bot (depois, ruído 20%) | 6.8% | 15.4% | 16.5% | 19.2% | 1.16 | 1.12 | sim |
| coop+coop (depois, ruído 20%) | 12.4% | 23.4% | 25.5% | 26.4% | 1.03 | 0.92 | sim |
| ego+ego (depois, ruído 20%) | 8.2% | 16.8% | 19.0% | 20.1% | 1.06 | 0.95 | sim |
| caut+caut (depois, ruído 20%) | 2.9% | 7.6% | 11.1% | 13.0% | 1.17 | 1.07 | sim |
| nov+nov (depois, ruído 20%) | 13.5% | 28.3% | 36.9% | 40.1% | 1.08 | 0.81 | sim |

Pico em Kael por pouco: para os competentes Kael perde de 0 a 3 pontos percentuais a mais que o ato 4 (bot +2,7; coop +2,6; caut +1,2; ego +0,1). É a consequência de aceitar uma derrota do novato em Kael de 4–10% *sem* o teto de ruído (≤ 20%) estourar: a derrota do novato é sensível ao dano de Kael (poucos por cento de dano movem a derrota em ~1–2 pp) e com ruído de 20% a derrota já está em 17,8% (teto 20%). Para `ego+ego` o ato 4 e Kael empatam (15,5% e 15,6%).

## 6 Kael por par e metas

| par | turnos médios (EP) | mediana (p10–p90) | derrota 1ª [IC95 Wilson] | com ruído 20%: derrota 1ª [IC95] | Vida na chegada (média / p10) |
|---|---|---|---|---|---|
| bot+bot | 5.96 (0.01) | 6 (5–7) | 0.0% [0.0; 0.2] (N=2000) | 0.0% [0.0; 0.2] (N=2000) | 85% / 73% |
| coop+coop | 6.31 (0.02) | 6 (6–7) | 0.0% [0.0; 0.2] (N=2000) | 0.0% [0.0; 0.2] (N=2000) | 79% / 67% |
| ego+ego | 6.42 (0.02) | 6 (6–7) | 0.0% [0.0; 0.2] (N=2000) | 0.0% [0.0; 0.2] (N=2000) | 86% / 76% |
| caut+caut | 6.74 (0.02) | 7 (6–8) | 0.0% [0.0; 0.2] (N=2000) | 0.0% [0.0; 0.2] (N=2000) | 92% / 86% |
| nov+nov | 7.93 (0.02) | 8 (7–9) | 8.1% [6.9; 9.3] (N=2000) | 17.8% [16.1; 19.5] (N=2000) | 69% / 48% |

| meta (`jornada-0.3.0.md` §2) | alvo | resultado | ok |
|---|---|---|---|
| lutas comuns, mediana de turnos | 3–5 | 3–5 em todos os pares (competentes 3–4, nov+nov 3–5) | sim |
| elite (Sentinela Ancestral) | 4–6 | 5 (bot, coop, ego, caut, nov) | sim |
| Kael para competentes | 6–8 | mediana 6 (bot, coop, ego), 7 (caut); média do bot 5,96 | sim, com o bot no piso |
| nov+nov derrota na 1ª de Kael | 4–10% | 8,1% [6,9; 9,3] | sim |
| nov+nov com ruído 20% | ≤ 20% | 17,8% [16,1; 19,5] | sim |
| competentes derrota na 1ª de Kael | ≤ 2% | 0 de 2.000 em bot, coop, ego e caut (também com ruído) | sim |
| cooperar mais rápido que sozinho em Kael | coop < ego | coop+coop 6,31 (EP 0,02) vs. ego+ego 6,42 (EP 0,02) turnos; a diferença de 0,11 é ~4 EP, mas **era 0,32 antes** | sim, com a vantagem menor |
| Vida perdida % monotônica | ato 1 ≤ 2 ≤ 4 ≤ 5 | sim nos 5 pares (ego: 15,5% e 15,6%, empate) | sim |
| degrau Kael/ato 4 | ≤ 1,6 | 1,00–1,16 (antes 2,20–3,78); contra só o elite: 0,87–1,09 | sim |
| Kael, Fase 2 | `maxHp / 2` | 320 de 640; teste de contrato | sim |

## 7 Decks, cartas e bênçãos

**Decks e coleção** (turnos médios por luta; variação sobre deck padrão/coleção base). Aleatório/base e padrão/toda ficam em ±2% em todos os pares. Aleatório/toda (as 6 cartas de cada herói sorteadas) é o mais rápido: bot +0,1% a −2,1%, coop +0,4% a −2,5%, nov −0,3% a −4,0%, **ego −2,1% a −7,8% e caut −4,9% a −6,6%** — dentro de ±10% em todos os pares e lutas (maior: ego na caravana, −7,8%). A tabela completa sai do script (`journey_metas.py`).

**Carta a carta** (turnos com a carta no deck do dono, sem a carta, mesma luta, decks aleatórios, coleção toda; flag "domina" = mais de 3% mais rápida **e** ≥ 1 pp menos Vida perdida, ou fora de ±10% de tempo de morte): **nenhuma carta é marcada**. Faixa por carta nos 5 pares:

| carta | tempo de morte | Vida perdida |
|---|---|---|
| Corte Solar (nova, Rhen) | −4,1% a −7,5% (mais rápida) | +0,6 a +1,8 pp (mais cara) |
| Impacto do Alvorecer (base) | −5,4% a −6,9% | −0,6 a +0,6 pp |
| Lâmina Ascendente (nova) | −0,3% a −2,5% | +2,3 a +3,2 pp |
| Lança de Cristal (nova) | −1,8% a −2,2% | +1,8 a +3,7 pp |
| Nevasca Fina (nova) | −3,1% a −0,3% | +1,1 a +2,5 pp |
| Brado Rubro (nova) | +3,9% a +7,3% (mais lenta) | −1,4 a +1,8 pp |
| Geada Protetora (nova) | +0,4% a +1,6% | −3,4 a −1,5 pp |
| Postura do Leão (base) | +3,7% a +8,8% | −4,7 a +1,1 pp |
| Prisão de Cristal (base) | −1,3% a −2,7% | −3,0 a −1,3 pp |

Leitura: as cartas novas ofensivas (Corte Solar, Lâmina, Lança, Nevasca) trocam tempo por Vida perdida; as defensivas (Brado, Geada) fazem o contrário — sidegrades, como o spec pede. A base **Prisão de Cristal** é a mais próxima de dominar (−2,7% de tempo e −3 pp de Vida no `coop+coop`), mas abaixo do limite de 3%.

**Bênçãos — sonda pareada** na luta de Kael (efeito isolado de cada bênção sozinha menos "nenhuma bênção"; 2.000 seeds por par, deck padrão, solo). Derrota na 1ª tentativa de `nov+nov` sem bênção: 12,7%.

| bênção | nov+nov: derrota 1ª, delta pp [IC95] | nov+nov: turnos | bot+bot: turnos | coop+coop: turnos |
|---|---|---|---|---|
| Ponte Incandescente (+3 fixo na Ponte) | **−3,8** [−4,7; −2,9] | −0,50 | −0,17 | −0,22 |
| Vigor do Elo (+6 Vida máx.) | −3,4 [−4,2; −2,6] | +0,06 | 0,00 | −0,02 |
| Escudo do Alvorecer (Guarda 8, só turno 1) | −2,2 [−3,0; −1,5] | +0,04 | 0,00 | −0,01 |
| Fúria de Rhen (+10% dano) | −1,9 [−2,6; −1,3] | −0,25 | −0,15 | −0,31 |
| Centelha Desperta (+1 Centelha) | −1,8 [−2,9; −0,6] | −0,18 | −0,27 | −0,07 |
| Precisão de Ilsa (+10% dano) | −1,5 [−2,0; −0,9] | −0,17 | −0,09 | −0,14 |
| Brasa Compartilhada (+6% dano, os dois) | −1,4 [−2,0; −0,8] | −0,18 | −0,12 | −0,21 |
| Cristal Quebradiço (Estilhaçar +60%) | −0,4 [−0,6; −0,1] | −0,01 | −0,01 | −0,03 |
| Gelo e Brasa (dupla, +10%) | −0,2 [−0,5; 0,0] | −0,02 | −0,01 | −0,02 |
| Elo Reforçado (Elo Bronze +2) | 0,0 | 0,00 | −0,02 | −0,05 |
| Ponte Protetora (dupla, Guarda 4) | 0,0 | 0,00 | 0,00 | −0,03 |

**Nenhuma bênção isolada muda a derrota em Kael em mais de 5 pp** (máximo: 3,8 pp, Ponte Incandescente). Em turnos o maior efeito é −0,5 de turno (6%) para o novato. Para os competentes não há derrota para mover; os turnos variam de −0,31 a +0,00. As magnitudes foram mantidas. **Alerta de design:** Cristal Quebradiço, Gelo e Brasa, Elo Reforçado e Ponte Protetora rendem ≤ 0,05 turno e ≤ 0,4 pp em todos os pares — são escolhas "armadilha" no sorteio de 3; o bot/novato quase não usam Elo, congelamento ou envio de Ponte, então parte disso é limite do substituto, mas vale subir esses números só depois de playtest humano (o limite é +5 pp isolado).

## 8 Guarda inicial 8 (item 4)

A Guarda zera ao virar o turno (`GameEngine`, passo 4a), então "começa cada luta com 8 de Guarda" cobre só o primeiro turno de inimigos. Escolhi a opção mais simples e honesta: **o texto agora diz isso** — "Cada herói começa cada luta com 8 de Guarda, que vale só no primeiro turno (a Guarda zera ao virar o turno)." — em vez de mudar a mecânica. A bênção ainda é útil (−2,2 pp de derrota do novato em Kael, §7) e o número vem de `PERK_START_GUARD`. Se o autor preferir uma bênção mais forte ("Guarda nos turnos 1 e 2"), é uma mudança de motor, fora desta rodada.

## 9 O que não é bom e limites

- **Curva plana.** Kael é o pico, mas por pouco (degrau 1,00–1,16): para os competentes a luta final custa 0–3 pp de Vida a mais que o ato 4. Aprofundar o pico (Kael mais letal) estoura o teto de 20% do novato com ruído; só dá para aprofundar baixando o ato 4, o que quebra a monotonia no ato 2 (3 Eco-Lobos custam 15–22%).
- **O elite é a parede do novato, em % de Vida.** `nov+nov` perde 44% da Vida no elite (mais que os 39% de Kael), embora quase nunca perca a luta (0% de derrota no elite). O motivo é o Eco-Lobo que acompanha a Sentinela Ancestral: o novato mira o maior dano impresso, deixa o lobo vivo por 5 turnos e leva as mordidas. O mesmo `ECO_LOBO` é usado nas ravinas, então não dá para aliviar o novato sem aliviar o competente. Uma pessoa real tende a ficar entre `nov` e `coop`.
- **Margens estreitas:** derrota do novato em Kael 8,1% (teto 10%) e com ruído 17,8% (teto 20%); Kael do bot em 5,96 turnos (piso 6, mediana 6); `coop` mais rápido que `ego` por 0,11 turno (0,32 antes).
- **Sensibilidade:** o dano de Kael em ±3% moveu a derrota do novato em ~1–2 pp; a Vida de Kael de 630 para 650 moveu a vantagem do `coop` sobre o `ego` de 0,15 para 0,09 turno. Pequenos ajustes pedem nova rodada, não conta de cabeça.
- **Não é humano.** Os perfis são caricaturas determinísticas; a Vida perdida do novato (30–40% em Kael) e a "derrota" dele medem o substituto, não uma pessoa. A transferência para jogadores reais é **(H)**, hipótese. Nada foi jogado em aparelho nesta rodada.
- Os "antes" desta rodada (nov+nov derrota 2,7% em 600 seeds) diferem dos números da primeira estimativa citados pelo autor (11,2%); a amostra e a chegada com Vida mudam o resultado — a calibração partiu das tabelas desta rodada.

## 10 Economia (item 3)

`CollectionCatalogue`: `FIRST_PURCHASE_PRICE = 20` e `ACHIEVEMENT_BONUS = 10` (mais `CARD_PRICE = 40`, inalterado). `PlayerCollection.purchase(cardId, purchaseId, price: Int? = CollectionCatalogue.priceOf(cardId))`: sem `price` o comportamento antigo é idêntico (40); com `price` cobra esse valor (nunca negativo no saldo, idempotente por `purchaseId`, carta que não é vendável continua `NOT_FOR_SALE` seja qual for o preço, preço negativo lança `IllegalArgumentException`). Novo `nextPriceFor(cardId)`: 20 enquanto o perfil não comprou nada (`purchaseIds` vazio), 40 depois, `null` se não vendável; a loja passa esse valor explicitamente. Testes: `JourneyCardsAndCollectionTest.economyConstantsAndExplicitPurchasePrice`. O `ACHIEVEMENT_BONUS` ainda não é pago por nenhum fluxo (a concessão única é da camada do app/relatório).

## 11 Textos com números (contrato)

Novo `JourneyTextNumbersContractTest`: (a) cada descrição de bênção cita exatamente os inteiros das suas constantes; (b) o texto da Guarda inicial contém "primeiro turno"; (c) as constantes chegam a `CombatModifiers`; (d) o texto de consequência de cada opção dos 5 atos só cita números do catálogo (Vida do inimigo no nível do ato, recompensas, 15%, 40%, +4, limiar da Fase 2 = metade) e inclui os obrigatórios; (e) o limiar da Fase 2 de Kael é `maxHp / 2` e as tabelas de inimigo são monotônicas. `JourneyEngineTest` perdeu um "70 de Vida" fixo (agora lê `enemyScale(1).sentinelaMaxHp`).

## 12 Como reproduzir

```
T=$PWD/.tooling; export JAVA_HOME="$T/jdk-21.0.12.1+1" PATH="$T/jdk-21.0.12.1+1/bin:$PATH" ANDROID_HOME="$T/android-sdk" ANDROID_USER_HOME="$T/android-user" GRADLE_USER_HOME="$T/gradle-user"; cd android
P=bot+bot,nov+nov,coop+coop,ego+ego,caut+caut
./gradlew --offline :core:journeyPlaytest -PjourneyOut=build/reports/final   -PjourneySeeds=1000 -PjourneyPairs=$P
./gradlew --offline :core:journeyPlaytest -PjourneyOut=build/reports/finaln  -PjourneySeeds=1000 -PjourneyPairs=$P -PjourneyModes=solo,duo -PjourneyDecks=default -PjourneyOwned=base -PjourneyNoise=0.2
./gradlew --offline :core:journeyPlaytest -PjourneyOut=build/reports/probe1  -PjourneySeeds=2000 -PjourneyPairs=nov+nov,coop+coop,bot+bot -PjourneyModes=solo -PjourneyDecks=default -PjourneyOwned=base -PjourneyKaelPerks=all
cd ..; python -I -X utf8 scripts/playtest/journey_metas.py android/core/build/reports/final --cards --probe android/core/build/reports/probe1 android/core/build/reports/finaln
```

O `summary.md` de cada rodada começa com a linha "Números em uso" (confira contra o catálogo). Para o "antes": reponha os números da §3 (coluna "antes") e rode com `-PjourneySeeds=600`. As saídas ficam em `android/core/build/reports/` (não versionadas). Arquivos desta rodada: `Journey.kt`, `CollectionCatalogue.kt`, `PlayerCollection.kt`, `JourneyPlaytestHarness.kt` (ruído, sonda de bênçãos, Vida máx. por luta no CSV, conferência de números), `core/build.gradle.kts` (`journeyNoise`, `journeyKaelPerks`), `scripts/playtest/journey_metas.py`, os testes citados e este documento.

## 13 0.5.0 — bênçãos de gatilho e Luz-fátua (docs/provas-e-bencaos-0.5.md §3)

30/10/2026. Simulação, **não** playtest humano. As três bênçãos de dano plano viraram gatilhos (códigos salvos iguais) e entrou a relíquia Luz-fátua (ganha no pântano, nunca sorteada). Números B em `JourneyBalance`: `PERK_GRUDGE_NEXT_ATTACK_PCT = 25`, `PERK_FROZEN_TARGET_ILSA_PCT = 25`, `PERK_SECOND_HIT_SAME_TARGET_PCT = 20`, `PERK_LAST_STAND_HP = 1`. Todas agem dentro da função única de dano (`DamageAndEffectsRules.computeHeroHitAgainstEnemy`) e do único caminho de dano em herói (`EnemyRules`), então prévia, bot e resolução leem o mesmo estado (`CombatState.perkTriggers`, `EnemyCombatState.controlIsFreeze`).

Sonda pareada na luta de Kael (mesma seed e caminho até o portão; só as bênçãos de Kael trocadas por "nenhuma" ou uma só), 2.000 seeds por par, solo, deck padrão, coleção base, 1ª tentativa. 30.000 jornadas, 100% concluídas, 0 violações. Derrota 1ª de `nov+nov` sem bênção: 12,8%.

| bênção | nov+nov: derrota 1ª (nenhuma → com) | delta pp [IC95] | nov+nov turnos | bot+bot turnos | coop+coop turnos |
|---|---|---|---|---|---|
| Brasa Rancorosa (dano_rhen, +25% no próximo Ataque após perder Vida) | 12,8% → 11,7% | −1,1 [−1,5; −0,6] | −0,10 | −0,03 | −0,09 |
| Olhar do Inverno (dano_ilsa, +25% em alvo Congelado) | 12,8% → 12,5% | −0,2 [−0,5; 0,0] | −0,04 | −0,02 | −0,01 |
| Martelo e Bigorna (dano_dupla, +20% no segundo herói, mesmo alvo e turno) | 12,8% → 11,1% | −1,7 [−2,3; −1,0] | −0,21 | −0,13 | −0,26 |
| **Luz-fátua** (relíquia; 1ª rodada, regra "uma vez por luta") | 12,8% → 6,0% | **−6,7 [−7,8; −5,6]** | +0,08 | 0,00 | −0,01 |

Comparação com as bênçãos planas que elas substituem (§7): Fúria de Rhen −1,9 pp, Precisão de Ilsa −1,5 pp, Brasa Compartilhada −1,4 pp. As três de gatilho ficam na mesma faixa (todas abaixo de 5 pp); **Martelo e Bigorna** é a mais forte em turnos para o `coop` (−0,26), o que é o efeito desejado (premia cooperação). **Olhar do Inverno** rende pouco nos substitutos (o `nov` quase nunca congela e depois bate com Ilsa no mesmo turno) — candidato a "armadilha" no sorteio, a conferir com humanos antes de mexer no número.

**Luz-fátua passa do limite de 5 pp** (−6,7 pp no novato, na primeira rodada, com a regra "uma vez por luta"). O único número B dela (`PERK_LAST_STAND_HP = 1`) já é o mínimo, então o orquestrador mudou a regra D para **uma vez por jornada**: a relíquia brilha, salva um herói e se apaga.

Implementação: `JourneyState.lastStandSpent` (falso por padrão, fora do save enquanto falso) entra em `JourneyBalance.modifiersFor(..., lastStandSpent)` e chega a `CombatModifiers.lastStand`, que é o que a prévia, o bot e a resolução leem. A relíquia é gasta quando a **vitória é confirmada** (`JourneyDirector.confirmVictory`) numa luta em que ela agiu (`CombatState.perkTriggers.lastStandUsed`). Uma tentativa perdida e repetida ("Repetir com Vida cheia") é descartada inteira, como já acontece com a Vida e as cartas daquela tentativa, então **não** gasta a relíquia. Testes: `ProvasEBencaosTest.luzFatuaIsOncePerJourneyAcrossFightsAndSurvivesSaveResume`.

Nova sonda (2.000 seeds por par, mesmo método; o braço `luz_fatua` agora **segura a relíquia desde o ato 2**, como se viesse do pântano, para que o número de Kael inclua as jornadas que a gastaram antes do portão):

| par | derrota 1ª em Kael (nenhuma → Luz-fátua) | delta pp [IC95] | turnos |
|---|---|---|---|
| nov+nov | 12,8% → 6,0% | **−6,8 [−7,8; −5,7]** | +0,08 |
| coop+coop | 0,0% → 0,0% | 0,0 | −0,01 |
| bot+bot | 0,0% → 0,0% | 0,0 | 0,00 |

12.000 jornadas, 100% concluídas, 0 violações. **"Uma vez por jornada" não resolve:** só 2 de 2.000 jornadas `nov+nov` gastam a relíquia antes de Kael (as lutas dos atos 2–4 que o novato vence quase nunca deixam um herói a um golpe de cair), então ela chega intacta ao chefe e rende o mesmo −6,8 pp. Para ficar abaixo de 5 pp é preciso outra mudança D, por exemplo "não age na luta do chefe" ou "o herói salvo fica Caído no fim do turno seguinte". **Decisão da 0.5.0 (orquestrador): manter "uma vez por jornada" e marcar como T.** O limite de 5 pp vale para bênçãos sorteadas; a Luz-fátua é prêmio de habilidade (só vem de resolver o pântano com a relíquia), e a sonda superestima o efeito porque o braço segura a relíquia em 100% das jornadas. Rever com playtest humano; se ficar forte demais, a próxima mudança D é "não age na luta do chefe".

Reproduzir:

```
./gradlew --offline :core:journeyPlaytest -PjourneyOut=build/reports/probe05 -PjourneySeeds=2000 -PjourneyPairs=nov+nov,coop+coop,bot+bot -PjourneyModes=solo -PjourneyDecks=default -PjourneyOwned=base -PjourneyKaelPerks=nenhuma,dano_rhen,dano_ilsa,dano_dupla,luz_fatua
# (o braço luz_fatua segura a relíquia desde o ato 2; a 2ª rodada usou -PjourneyOut=build/reports/probe05b -PjourneyKaelPerks=nenhuma,luz_fatua)
cd ..; python -I -X utf8 -c "import sys; sys.path.insert(0,'scripts/playtest'); import journey_metas as jm; jm.perk_probe_table(jm.load('android/core/build/reports/probe05'))"
```

As Provas (pântano e selos) só existem em jornadas offline (`JourneyState.provasEnabled`); o harness as joga com a dica do parceiro (`ProvasEBencaosTest.offlineJourneysWithProvasPlayEndToEndAndSurviveSaveLoadEverywhere`), mas a calibração acima usa jornadas sem Provas para manter o caminho até Kael pareado com as rodadas anteriores.

### 13.1 Ajuste do motor após a 0.5.0: Luz-fátua e Olhar do Inverno

30/10/2026. Simulação, **não** playtest humano. Pedido: trazer a Luz-fátua para ≤ 5 pp e tornar o Olhar do Inverno perceptível (alvo −1 a −3 pp) sem passar de 5 pp. Mesma sonda pareada da §13 (2.000 seeds por par, solo, deck padrão, coleção base, 1ª tentativa; o braço `luz_fatua` segura a relíquia desde o ato 2).

**Exploração (só `nov+nov`, Kael, 2.000 seeds, braço contra "nenhuma" da mesma rodada).**

| variante | delta pp [IC95] |
|---|---|
| Luz-fátua 0.5.0 (qualquer herói que cairia) | −6,8 [−7,9; −5,7] |
| Luz-fátua só na Fase 1 de Kael | −0,1 [−0,2; 0,0] |
| Luz-fátua só se o herói tinha ≥ 15% / 20% / 25% / 30% / 40% da Vida máx. antes do golpe | −4,3 / −3,0 / −2,1 / −1,2 / 0,0 |
| Olhar do Inverno 0.5.0 (só no turno do Congelar) | −0,2 [−0,5; 0,0] |
| Olhar + alvo Estilhaçado, sem geada | −0,45 [−0,8; −0,1] |
| Olhar com geada de 1 turno, +25% / +35% | −1,2 [−1,8; −0,7] / −1,9 [−2,5; −1,2] |
| Olhar com geada de 2 turnos, +25% | −2,2 [−2,9; −1,4] |

Quase todo o efeito da Luz-fátua vem da Fase 2 de Kael, com heróis já sangrando. "Não age na luta do chefe" zeraria o efeito no Kael, mas também o valor da relíquia: os pares simulados não perdem nenhuma luta dos atos 2–4. A escolha foi um piso de Vida antes do golpe. A regra vale igual em toda luta, sem exceção de chefe: a luz segura quem ainda estava firme, não quem já estava caindo.

**Regras e números adotados (D: regra; B: número, em `JourneyBalance`).**

- **Luz-fátua:** `PERK_LAST_STAND_MIN_HP_PCT = 20` (B). A regra única é `JourneyBalance.lastStandHolds`, lida só pelo caminho de dano em herói (`EnemyRules`). Seguem iguais: uma vez por jornada, gasta só na vitória confirmada, `PERK_LAST_STAND_HP = 1`. Um golpe em herói abaixo do piso não a gasta.
- **Olhar do Inverno:** `PERK_FROZEN_TARGET_ILSA_LINGER_TURNS = 2` (B) e bônus mantido em `PERK_FROZEN_TARGET_ILSA_PCT = 25`. O Congelar de Ilsa deixa geada no alvo até o fim do turno T+2, a mesma janela da Resistência que ele cria no 5.0-J.1. A geada fica em `CombatState.perkTriggers.frostUntilTurnByEnemy` (fora da visão do inimigo no fio; vazio e não serializado sem a bênção) e chega pelo `CombatModifiers.frozenTargetIlsaLingerTurns`. Um combate salvo pela 0.5.0 não tem esse campo, então vale 0 e mantém a regra antiga. O bônus segue dentro de `DamageAndEffectsRules.computeHeroHitAgainstEnemy`, a função única de prévia, bot e resolução.

**Sonda final** (`build/reports/probe051`: 30.000 jornadas, 100% concluídas, 0 violações). A derrota 1ª `nov+nov` sem bênção no Kael caiu de 12,8% para 12,3%: o Olhar do Inverno, mais forte, também é sorteado nos atos anteriores e muda a Vida com que o par chega.

| bênção | nov+nov: derrota 1ª (nenhuma → com) | delta pp [IC95] | nov+nov turnos | bot+bot turnos | coop+coop turnos |
|---|---|---|---|---|---|
| Brasa Rancorosa (sem mudança) | 12,3% → 11,2% | −1,1 [−1,5; −0,6] | −0,10 | −0,03 | −0,09 |
| **Olhar do Inverno** (geada de 2 turnos, +25%) | 12,3% → 10,2% | **−2,1 [−2,9; −1,4]** | −0,28 | −0,14 | −0,12 |
| Martelo e Bigorna (sem mudança) | 12,3% → 10,7% | −1,7 [−2,3; −1,0] | −0,21 | −0,13 | −0,26 |
| **Luz-fátua** (piso de 20%) | 12,3% → 9,3% | **−2,9 [−3,7; −2,2]** | +0,05 | 0,00 | 0,00 |

`coop+coop` e `bot+bot` seguem com 0,0% de derrota em todos os braços. **Antes → depois (nov+nov, Kael):** Luz-fátua −6,8 → −2,9 pp; Olhar do Inverno −0,2 → −2,1 pp. Nenhuma bênção isolada passa de 5 pp.

**Luz-fátua fora do chefe (atos 2–4, braço `luz_fatua` contra "nenhuma").** Derrota 1ª de 0,0% → 0,0% para os três pares (N ≈ 3.000 combates por par). No `nov+nov` ela segurou um herói em 2 de 3.004 combates; sem ela, 2 vitórias terminaram com um herói Caído. Como não há derrota a evitar nesses atos simulados, o valor fora do chefe é de seguro, e o principal efeito continua no Kael (−2,9 pp, metade de antes). O valor percebido de prêmio é **T**, para conferir com pessoas. A sonda continua superestimando a relíquia, porque o braço a segura em 100% das jornadas.

Testes: `ProvasEBencaosTest.luzFatuaOnlyHoldsAHeroWhoStillHadTheMinimumVida`, `ProvasEBencaosTest.olharDoInvernoFrostLingersAfterTheFreezeAndPreviewMatchesResolution` (prévia = resolução num turno de geada, evento "ainda com geada", geada sobrevive à virada e ao save, combate salvo pela 0.5.0 sem geada nem campo novo) e `JourneyTextNumbersContractTest` (os textos citam 2 e 25; 20 e 1).

Reproduzir (mesmo ambiente do bloco da §12):

```
./gradlew --offline :core:journeyPlaytest -PjourneyOut=build/reports/probe051 -PjourneySeeds=2000 -PjourneyPairs=nov+nov,coop+coop,bot+bot -PjourneyModes=solo -PjourneyDecks=default -PjourneyOwned=base -PjourneyKaelPerks=nenhuma,dano_rhen,dano_ilsa,dano_dupla,luz_fatua
cd ..; python -I -X utf8 -c "import sys; sys.path.insert(0,'scripts/playtest'); import journey_metas as jm; jm.perk_probe_table(jm.load('android/core/build/reports/probe051'))"
```

A tabela de exploração usou variantes temporárias do motor, ligadas por propriedades de sistema e removidas depois, então não se reproduz com o código atual. Só a linha adotada (piso de 20%, geada de 2 turnos) corresponde ao código.


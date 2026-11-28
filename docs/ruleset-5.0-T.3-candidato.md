# Ruleset 5.0-T.3-cand — candidato "T.3-mínimo" (medição)

27/10/2026. Estudo de balanceamento sobre o APK 0.2.4 (ruleset 5.0-T.2). O candidato **5.0-T.3-cand** implementa o pacote T.3-mínimo (M1–M8) do desenho D1 (`analises/auditoria-2026-10-27/D1-desenho-ruleset-T3.md`, seções 4 e 7). **Ele não é suportado, não é o default e nenhum caminho do app ou do servidor o escolhe.** T.1 e T.2 continuam congelados: os digests ficaram idênticos.

Os jogadores são **perfis simulados em JVM** (`bot`, `nov`, `coop`, `ego`, `caut`, mais as ablações `coopnb`). **Nada disso substitui partida humana nem teste em aparelho.** Nada foi jogado em telefone.

**Resultado em uma linha:** o T.3-mínimo, como desenhado, **não passa na regra de decisão P6** (14 de 29 metas dentro da faixa; o mínimo exigido era 21). As guardas G1–G6 passam. Duas das oito mudanças não têm efeito útil (M6) ou pioram a métrica que deveriam melhorar (M1b), e uma meta (B3) se mostrou inalcançável por número. Detalhes e recomendação nas seções 6 e 7.

## 1. O que é o candidato

- **Registro:** `RulesetCatalogue.rulesetT3Cand`, versão `5.0-T.3-cand`, conteúdo `0.2.0` (nenhuma carta ou Supremo muda). Está só em `RulesetCatalogue.candidateRulesets`. `supportedRulesets` e `defaultRuleset` (T.2) não mudaram. O motor, o bot e o harness o resolvem por versão (`configFor(estado)` devolve o candidato); `rulesetFor`, `isSupported`, criação de aventura/sala, save e handshake do servidor o recusam, como qualquer versão desconhecida.
- **Campos novos em `RulesetConfig` (CONFIG-NOVA).** Todos com default igual ao comportamento T.2, então T.1 e T.2 não mudam um byte.

| Campo | Default (T.1/T.2) | T.3-cand | Lido em |
|---|---|---|---|
| `ecoLoboSecondWolfCycleOffset` | 0 | 1 | `GameEngine.setupCombat`: o lobo de ordinal ímpar começa o ciclo Mordida/Mordida/Uivo nesse passo |
| `kaelBladeTargetRulePhase2` | HIGHEST_HP | LOWEST_HP | `EnemyRules.revealNextIntention` (Lâmina de Kael, só na Fase 2), via o novo `EnemyRules.selectHeroByRule` |
| `sentinelaSecondStrikeTargetRule` | HIGHEST_HP | LOWEST_HP | `EnemyRules`, ramo da Sentinela, 2º Golpe (`cycleStep == 2`) |
| `kaelOpeningChargeRastros` / `kaelOpeningChargeVila` | 0 / 0 | 1 / 0 | `AdventureEngine.kaelOpeningFor` → `setupCombat(bossOpeningCharge)` |
| `campfireRestOpeningSparks` | 0 | 1 | `AdventureEngine.kaelOpeningFor` → `setupCombat(heroOpeningSparks)` (só após "Descansar") |

- **Abertura de Kael num helper único** (D1, achado 6): `AdventureEngine.kaelOpeningFor(adventure, config)` é usado pela primeira luta (`EFFECT_INICIAR_KAEL`) **e** por toda repetição (`retryCurrentCombatWithFullHp`, quando o combate tem Kael). Assim "Tentar de novo" reabre Kael com a mesma Carga e as mesmas Centelhas. As Centelhas de abertura não contam no teto de 2 por turno nem na Brasa do Rhen (decisão minha, não medida).
- **Textos:** a cena da Fogueira ("Descansar") e a do Portão só ganham a frase sobre Carga/Centelha quando o número é maior que zero, então o texto de T.1/T.2 não muda. A palavra-chave "Resistência" ("dois turnos seguintes") não foi alterada: é o ponto do D1 §8.5 que precisa nascer da configuração antes de ligar M5 no jogo.

### Valores T.2 → T.3-cand

| Mudança | Campo | T.2 | T.3-cand |
|---|---|---:|---:|
| M1 Encontro | Vida do Eco-Lobo | 55 | **65** |
| M1 Encontro | deslocamento do 2º lobo | 0 | **1** |
| M2 Kael ×1,75 | Juízo principal (F1 / F2) | 27 / 32 | **32 / 37** |
| | Juízo secundário | 12 / 17 | **14 / 19** |
| | Lâmina | 18 / 23 | **21 / 26** |
| | Varredura | 11 / 15 | **12 / 18** |
| | Brasa Fria | 9 / 14 | **11 / 16** |
| | Carga Dobrada | 8 / 12 | **9 / 14** |
| | Muralha (F2) | 6 | **7** |
| | Fúria por turno | 6 | **7** |
| M3 | Fúria começa no turno | 10 | **7** |
| M4 | Ressonância Dupla | 100 | **130** |
| M5 | Resistência dura até T+ | 2 | **3** |
| M6 | alvo da Lâmina (F2) / 2º Golpe da Sentinela | maior Vida | **menor Vida** |
| M7 | Carga de abertura de Kael (rastros / vila) | 0 / 0 | **1 / 0** |
| M8 | cura da Ponte / bônus da Ponte | 20 / 4 | **10 / 2** |
| M8 | Centelha inicial de cada herói após Descansar | 0 | **1** |

## 2. Harness restaurado (P0.1)

O harness PT3 existia só em `scratchpad` de uma sessão anterior. Havia duas cópias: `scratchpad/pt3` (PT3 original, T.1 + escala de dano por fator dentro do harness) e `scratchpad/t2-pt3` (a adaptação do T2-PT3, que lê T.1/T.2 do catálogo real, sem override). **Usei a `t2-pt3`**: é a que gerou os números publicados do T.2 (`RELATORIO-T2-PT3.md`), a que já estava adaptada ao `config` explícito e a mais recente; a `pt3` só serve ao T.1 por fator.

Está em `android/core/src/test/kotlin/br/com/ressonancia/core/playtest/`:

- `CoopPlaytestHarness.kt`, `PlayerProfiles.kt`, `Summaries.kt` (restaurados e adaptados);
- `CoopPlaytestHarnessTest.kt`: um teste pequeno sempre ligado (3 seeds, prova que T.2 e candidato rodam e que o CSV tem as colunas novas) e a execução completa **opt-in** (`PT3_PLAYTEST=1`);
- `scripts/playtest/` (`compare.py` do T2-PT3, `metas.py`, `arms_table.py`, `identity_check.py`), fora do build.

O que mudou em relação ao T2-PT3:

- as variantes são `rulesetT2.copy(...)` e o candidato registrado; o override de runtime (fator de dano e Ímpeto) foi removido;
- cada aventura afirma `adventure.rulesetVersion == config.rulesetVersion`; nos braços que são o config registrado (T.1, T.2, T3-MIN) afirma também que `configFor(estado)` devolve exatamente ele; afirma que a Carga e as Centelhas de abertura de Kael coincidem com o helper, inclusive após cada repetição;
- `CombatRec` guarda só números do fim da luta (não o estado inteiro), porque 33.600 aventuras por braço não cabem em memória; os pares rodam em paralelo e a saída continua determinística;
- 14 colunas novas anexadas ao CSV (instrumentação P0.3): Juízo anunciado/executado/cancelado, T1/T4 vivos e sem dano, intenções de Kael executadas por fase, Fúria executada, dano bruto recebido por herói, repetição do alvo principal. O turno do primeiro Supremo e a Vida perdida por rota/fogueira já saíam nas colunas antigas.
- a sonda `EnemyPressureProbeTest` aceita `ENEMY_PRESSURE_RULESETS` (versões ou rótulos de braço) e mede também Juízo, D2 (dois lobos vivos sem dano), repetição do alvo e 1º Supremo; grava `probe_<rótulo>.json`.

**Limite conhecido:** os braços parciais (OAT, ACUM, RES, LAD) usam a versão `5.0-T.2` ou `5.0-T.3-cand` com um `config` diferente do registrado, e o harness passa esse `config` a toda chamada do motor e do bot. Auditei o caminho do bot e do motor: nenhuma chamada dessas rotas omite o `config`. Mesmo assim, só T.1, T.2 e T3-MIN têm a garantia de `configFor(estado) == config`.

## 3. Linha de base reproduzida (P1)

O T.2 no harness restaurado reproduz o T2-PT3 **byte a byte**: as 63 colunas originais das 16.800 lutas e das 8.400 aventuras são idênticas aos CSV arquivados (`scripts/playtest/identity_check.py`, 14 pares, seeds 1–150).

| Medida | T2-PT3 publicado | T.2 no harness restaurado |
|---|---|---|
| Derrotas | 0 de 16.800 | 0 de 16.800 |
| Encontro, mediana / 3–4 turnos | 3 / 52,9% | 3 / 52,9% |
| Kael, mediana (competentes) | 6 | 6 (p10 5, p90 7) |
| Coop+coop − ego+ego, Δ turnos | −0,29 (39% mais rápido, 16% mais lento) | −0,29 (38,8% / 15,7%) |
| Ressonância, parcela do dano (coop+coop) | 14,9% | 14,9% |
| Ponte − Descansar, Δ turnos | −0,32 | −0,32 |

## 4. Resultado: T.2 × T3-MIN × metas do D1

Fonte principal: **seeds 1–600** (14 pares × 2 rotas × 2 fogueiras = 33.600 aventuras por braço), mais a sonda de pressão com 400 seeds (bot+bot) e a rodada com 20% de ruído humano (seeds 1–150, 8.400 aventuras). Intervalo: Wilson 95% para proporções; ±1,96·EP para médias pareadas. "1ª" = primeira tentativa. Competentes = bot+bot, coop+coop, caut+caut, coop+bot, bot+coop; egoístas = ego+ego, ego+bot, coop+ego, ego+coop; descuidados = nov+nov, nov+bot, nov+coop, caut+nov.

| Meta (alvo T.3-mínimo) | n | T.2 | **T3-MIN** | Dentro? |
|---|---|---|---|---|
| A1 nov+nov derrota em Kael na 1ª (2–8%) | 2.400 | 0,08% [0,02; 0,30] | **10,92%** [9,73; 12,23] | não (acima) |
| A2 nov+coop / nov+bot / caut+nov (cada 0,3–3%) | 2.400 cada | 0 / 0 / 0 | **4,88 / 1,54 / 0,08%** | não |
| A3 competentes, derrota na 1ª (≤0,3%) | 12.000 | 0% [0; 0,03] | **0%** [0; 0,03] | sim |
| A4 egoístas, Caído na 1ª (≥0,5%) | 9.600 | 0% | **0,28%** [0,19; 0,41] (derrota 0,01%) | não |
| A5 Caído em Kael, todos (1–4%) | 33.600 | 0,06% | **2,96%** [2,79; 3,15] | sim |
| A6 Vida perdida de 140: bot / coop / ego / nov+nov | 2.400 cada | 27,6 / 39,0 / 21,9 / 65,1 | **41,1 / 52,4 / 35,3 / 89,9** | sim |
| A7 arco não concluído (≤0,05%) | 33.600 | 0 | **40 (0,119%)** | não |
| A8 Encontro: derrota e Caído 0; Vida perdida bot 6–9 / nov 14–20 | 33.600 | 0 / 0; 5,4 / 12,9 | 0 / 0; **5,7 / 13,8** | não (Vida perdida abaixo) |
| B1 Kael, competentes mediana 6, p90 ≤8; nov+nov mediana ≤8 | | 6 (p90 7); 7 | **6 (p90 7); 8** | sim |
| B2 Fúria executada: todos 5–12%, competentes ≤1% | 33.600 | 0% | **9,35%** [9,04; 9,66]; competentes **2,12%** | não (competentes) |
| B3 lutas com ≥2 intenções de Kael na Fase 2 (≥80%) | 33.600 | 12,9% | **12,4%** | não |
| B4 sonda: turnos T4 sem dano (≤35%) | 1.600 | 51,9% | **18,1%** | sim |
| B5 Kael cancelado, % dos turnos (≤31%) | 208.107 turnos | 32,4% | **27,8%** | sim |
| B6 Vida perdida ego+ego − caut+caut (≥+18) | | +8,9 | **+13,1** | não |
| B7 Kael travado 3 turnos seguidos (0) | | 0 | **0** | sim |
| C1 coop+coop − ego+ego, Δ turnos (≤−0,50) | 2.400 | −0,31 ±0,03 | **−0,49 ±0,04** | não (por 0,01) |
| C2 coop mais rápido / mais lento (≥50% / ≤15%) | 2.400 | 40,3 / 13,8% | **50,1 / 12,8%** | sim |
| C3 C1 com 20% de ruído (≤−0,30) | 600 | −0,14 ±0,08 | **−0,33 ±0,09** | sim |
| C4 coop − ego, Δ Vida perdida (≤+15) | 2.400 | +17,1 | **+17,1** | não |
| C6 sem Ponte (`coopnb`) − coop+coop, Δ turnos (≥0) | 2.400 | +0,29 | **+0,29** | sim |
| C7 Ressonância, parcela do dano: coop+coop / todos (≤25% / ≤12%) | | 15,0 / 5,8% | **20,4 / 9,0%** | sim |
| D1 sonda: sem dano com inimigo agindo, vila / rastros / Kael (≤5 / 30 / 35%) | 800 / 800 / 1.600 | 3,2 / 41,5 / 36,1% | **20,2 / 36,2 / 29,3%** | não |
| D2 sonda: dois lobos vivos e nenhum dano (0) | 254 / 488 turnos | 0 | **0** | sim (trivial: já era 0) |
| D3 sonda: parcela do dano bruto no Rhen, vila / rastros / Kael (25–75%; Kael 50–62%) | | 26,4 / 100 / 64,2% | **34,5 / 100 / 63,8%** | não |
| D4 sonda: alvo principal repete o do turno anterior (queda ≥10 pp) | 3.188 | 52,2% | **57,0%** (+4,7 pp) | não (piorou) |
| F1 Ponte − Descansar, Δ turnos (\|Δ\|≤0,12; cada ≥25%) | 16.800 | −0,32 (38% / 12%) | **+0,20** (Ponte mais rápida 19% / mais lenta 36%) | não (inverteu) |
| F2 cura da Ponte cobre toda a perda do encontro (≤60%) | | 95,5% | **55,9%** | sim |
| F3 derrotas em Kael, Descansar : Ponte (≤2 : 1) | | 2 : 0 | **342 : 323** | sim |
| F4 rastros − vila, Δ Vida perdida em Kael, bot+bot (6–15) | 2.400 | +0,0 | **+3,9** | não (abaixo) |
| **Metas dentro da faixa (de 29)** | | **8** | **14** | regra: ≥21 |

Observações sobre os números:

- **Nos 14 pares, só os descuidados perdem.** Perdas na 1ª em Kael (T3-MIN, n=2.400 por par): nov+nov 10,92%, nov+coop 4,88%, nov+bot 1,54%, caut+nov 0,08%, ego+coop 0,04%; os demais pares, incluindo ego+ego, coop+ego e todos os competentes, **0**. Caído na 1ª: nov+nov 22,6%, nov+coop 11,4%, nov+bot 4,0%, bot+nov 1,5%, ego+coop 1,1%.
- **A estrutura mínima não pune o egoísta** (A4): ego+ego não perde nenhuma das 2.400 lutas e perde em média 35,3 de 140 de Vida, menos que o coop+coop (52,4). Isso reproduz o D1 §1.2: o que pune o egoísmo é o relógio, não o inimigo.
- **Com 20% de ruído** (150 seeds, n=600 por par) o T3-MIN perde 22,3% das lutas na 1ª em nov+nov (134 de 600) e 35,0% das lutas nesse par terminam com Caído (T.2: 0,83% e 1,67%); competentes 0,07% (2 de 3.000); 6 de 8.400 arcos não terminam (T.2: 0). É o risco composto do D1 §8.1, confirmado.
- **Arcos sem fim (A7):** 40 de 33.600 aventuras no T3-MIN (nov+nov 32, nov+bot 7, nov+coop 1) esgotam as 4 tentativas, porque a repetição usa a mesma seed e o novato determinístico repete o erro. No T.2: 0. Nenhuma luta chegou ao teto de 40 turnos (a mais longa teve 10). O limite do harness (4 tentativas) garantiu o término.
- **O Encontro** fica 3–4 turnos em 72,8% das lutas (T.2: 49,7%), sem Caído e sem derrota; o ganho vem da Vida 65 (seção 5).
- **Kael com ≥2 intenções na Fase 2 (B3)** é de 12–13% tanto no T.2 quanto no T3-MIN. A premissa do A2 ("a Fase 2 começa por T3–T4") não se confirma: a Fase 2 começa em Vida 270, e os competentes só chegam lá perto do fim (T3-MIN, seeds 1–150, bot+bot: 0 intenção de Kael na Fase 2 em 432 de 600 lutas, 1 em 153, 2 em 15; no T.2: 372, 218 e 10). Por número de dano essa meta não se alcança.
- **D2 já valia 0 no T.2**: os lobos morrem antes de uivarem juntos (0 de 254 turnos com dois lobos vivos). O lockstep que M1b deveria desfazer quase não ocorria.

## 5. Efeito isolado de cada mudança (OAT)

Seeds 1–150, 14 pares (n=600 por par; 8.400 aventuras por braço), seeds pareadas com o T.2, sonda com 400 seeds. Intervalos dos eventos raros são largos: um evento de 2% com n=600 tem ±1,1 pp. Tabela completa de todas as métricas por braço: `analises/auditoria-2026-10-27/t3-resultados/bracos-oat-acum-res-seeds150.md`.

| Braço | O que mudou, medido (contra o T.2) |
|---|---|
| **OAT-M1** Lobo 65 + dessincronia | Encontro 3–4 turnos 52,9% → 75,2%. **Sonda D1 na vila piora de 3,2% para 20,2%** (turnos sem dano com os lobos agindo). Kael não muda. Separando: **M1a (só Vida 65)**: 3–4 turnos 74,4%, D1 vila 5,8%; **M1b (só deslocamento)**: 3–4 turnos 53,4%, D1 vila **10,1%**. O bot foca um lobo; o sobrevivente passa a ser o que uiva no T2. |
| **OAT-M2** Kael ×1,75 | A1 0,00% → 2,17%; A5 0,06% → 0,58%; Vida perdida bot/coop/ego/nov 27,1/39,1/21,9/64,2 → 34,5/47,2/29,9/79,4; 2 arcos sem fim; derrotas Descansar : Ponte 23 : 4. coop−ego −0,30 (não muda). |
| **OAT-M3** Fúria no T7 | Fúria executada em 6,40% das lutas (competentes 1,13%, pares lentos 15,9%); A1 1,17%; A5 0,32%; Vida perdida nov+nov +2,6. |
| **OAT-M4** Ressonância 130 | coop−ego −0,29 → **−0,47** (coop mais rápido em 50,0%, mais lento em 13,3%); `coopnb` − coop +0,46; Ressonância 18,7% do dano do coop+coop. Sem efeito em risco. |
| **OAT-M5** Resistência até T+3 | **Maior efeito por mudança.** Sonda T4 sem dano 51,9% → **3,2%**; Juízo executado 56,2% → 75,2% e cancelado 32,6% → 11,8%; Kael cancelado 33,0% → 27,9%; Vida perdida bot +5,6, coop +7,8, ego +5,4; sonda D1 Kael 36,1% → 28,9%. A premissa do D1 §1.4 (o controle do T1 libera o T4) se confirma. Sem derrota nova. |
| **OAT-M6** Alvos = menor Vida | **Praticamente nada.** D3 Kael 64,2% → 63,1%; D3 rastros continua 100% (a Sentinela morre antes do 2º Golpe: em todas as 518 lutas dos rastros que chegam ao T3, o inimigo morre na fase do jogador, sem agir); D4 repete 52,2% → 50,6% (queda de 1,6 pp, longe de 10). A5 0,06% → 0,15%. |
| **OAT-M7** Carga 1 nos rastros | F4 +0,0 → **+4,7** (Vida perdida rastros − vila, bot+bot); Juízo executado 56,2% → 61,8%; C4 +18,4. Abaixo dos 6–15 pedidos. |
| **OAT-M8ab** cura 10, bônus 2 | F2 95,1% → 56,3%; F1 −0,32 → **−0,18** (Ponte mais rápida em 29%, mais lenta em 14%). |
| **OAT-M8c** Descansar +1 Centelha | F1 −0,32 → **−0,03** (28% / 26%), isto é, dentro da meta F1 sozinha; C4 +15,7; sem custo de risco. |
| **OAT-M8** os três juntos | F1 **+0,11** (22% / 30%): a Ponte deixa de dominar, mas a cobertura é só F2 56,3%. |

Acumulados (150 seeds, 8.400 aventuras):

| Braço | A1 nov+nov | A5 Caído | A6 bot/coop/ego/nov | B2 Fúria | B4 sonda | C1 | F1 | A7 |
|---|---|---|---|---|---|---|---|---|
| ACUM-1 (M1+M2+M3) | 4,67% | 1,32% | 34,5/47,2/29,9/82,2 | 6,64% | n/m | −0,29 | −0,32 | 5 |
| ACUM-2 (+M4+M5) | 6,33% | 1,81% | 42,5/55,8/36,9/86,9 | 8,35% | n/m | −0,49 | −0,29 | 4 |
| ACUM-3 (+M6) | 8,17% | 2,56% | 42,6/56,0/37,3/88,3 | 8,63% | n/m | −0,48 | −0,29 | 6 |
| **T3-MIN** (+M7+M8) | 8,67% | 2,68% | 40,1/53,0/35,4/87,4 | 9,33% | 18,1% | −0,50 | **+0,20** | 8 |
| RES-120 | 8,67% | 2,68% | 40,1/53,9/35,4/87,4 | 9,33% | n/m | −0,43 | +0,18 | 8 |
| RES-140 | 8,67% | 2,68% | 40,1/52,5/35,4/87,4 | 9,33% | n/m | −0,57 | +0,23 | 8 |
| RES-150 | 8,67% | 2,68% | 40,0/51,5/35,4/87,4 | 9,33% | n/m | −0,65 | +0,26 | 8 |

(A7 = arcos sem fim em 8.400 aventuras. "n/m" = sonda não rodada para o braço.)

Leitura:

- **A Ressonância responde bem e sozinha:** 120 → 140 → 150 leva o C1 de −0,43 a −0,65 e o coop mais rápido de 47% a 57%, com a Ressonância em 18,6% → 22,7% do dano do coop+coop (limite G4: 25%). Com 150, a mediana de Kael dos competentes cai para 5 e **B1 falha**; 140 mantém B1. Isto é medição: 130 já dá −0,49/−0,50 no T3-MIN.
- **Interação M8 × Kael forte:** M8 sozinho dá F1 +0,11, mas no T3-MIN dá +0,20. Quando Kael bate mais forte, a Vida importa mais, e "Descansar" (cura total mais 1 Centelha) passa a vencer a Ponte. O dilema foi criado, mas na direção oposta à de hoje.
- **A1 sobe de 4,7% (ACUM-1) para 8,2% (ACUM-3) quando M4 e M5 entram**, ainda que nenhum dos dois mexa em dano. A explicação provável (não isolada em braço próprio) é que M5 deixa o Juízo do T4 sem cancelamento, e quem sofre é o novato.

## 6. Escada de reversão e decisão (P6)

**Regra:** passa se todas as guardas G1–G6 valem **e** ≥21 de 29 metas estão dentro da faixa.

| Guarda | T3-MIN |
|---|---|
| G1 competentes: derrota ≤0,3% | **ok**: 0% na 1ª e 0 derrotas em qualquer tentativa (n=12.000) |
| G2 nenhuma luta no teto de 40 turnos; Kael travado 3 turnos seguidos | **ok**: 0 e 0 |
| G3 Kael competente: mediana 6, p90 ≤8 | **ok**: 6, p90 7 |
| G4 Ressonância ≤25% do dano no coop+coop; Supremo do Rhen do bot em ≥75% das lutas | **ok**: 20,4%; 92,7% |
| G5 `DuoPlaytestHarness` 0 violações em 800 seeds; digests T.1/T.2 idênticos | **ok**: 0 violações em 800 seeds do candidato (e 0 no T.2 de referência); os digests dos testes de regressão ficaram idênticos byte a byte |
| G6 Encontro: 0% de Caído e ≥70% em 3–4 turnos | **ok**: 0% e 72,8% |

**Metas: 14 de 29** (T.2: 8 de 29). **A regra falha na contagem**, não em guarda.

A ordem da escada do D1 foi acionada pelo A1 (10,92% > 8% na 1ª): retira M7, depois M6a (Lâmina). Medi **dois degraus**, no limite de iterações:

| Braço | A1 (seeds 1–600) | A2 nov+coop | A5 | A7 arcos sem fim (de 33.600) | F4 | Metas dentro (de 29) | Guardas |
|---|---|---|---|---|---|---|---|
| T3-MIN | 10,92% | 4,88% | 2,96% | 40 | +3,9 | **14** | todas ok |
| LAD-1 (sem M7) | 10,00% | 4,58% | 2,71% | 32 | +0,0 | **12** | todas ok |
| LAD-2 (sem M7 e sem M6a) | 8,33% [7,29; 9,51] | 3,83% | 1,88% | 24 | +0,0 | **12** | todas ok |

Nenhum degrau chega a 21; retirar M7 só perde F4 e a Carga do Juízo. O terceiro degrau (Fúria no T8) e o quarto (M2 de volta ao T.2) **não foram medidos**: o limite era 2 iterações e, sem M2, o candidato deixa de criar risco, que é o objetivo (a)/(b) dele.

**Decisão: o candidato não passa na regra P6.** Continua só como candidato; o T.3 não vira default nem suportado. É um relatório de candidato para o autor, como o D1 prevê.

## 7. Recomendação ao autor

Tudo abaixo vem das medições acima; o que for hipótese está marcado **(H)**.

1. **Não promover o T3-MIN como está.** Ele cria o risco pedido (A1 10,9%, Caído 3,0%), mas o concentra nos descuidados: ego+ego e todos os competentes seguem sem uma derrota, e com 20% de erro o novato+novato perde 22% das lutas e fica com Caído em 35%. Na dupla local (800 seeds, mesmas seeds), as aventuras que terminam em derrota passam de 84 para 216 (quase todas com um jogador aleatório: 214 de 216), e as derrotas de combate de 347 para 745. Quanto de frustração é aceitável é decisão de design.
2. **Levar adiante, por efeito medido:** M1a (Eco-Lobo 65: Encontro de 3–4 turnos de 53% para 75%, sem tocar Kael), M4 (Ressonância: 130 dá C1 −0,49; 140 dá −0,57 sem quebrar a mediana 6) e M5 (Resistência até T+3: único que resolve o Juízo cancelado, B4 52% → 18%, B5 33% → 28%). M2 e M3 entregam o risco, mas M2 sozinho já exige tratar a repetição (M2 gera arcos sem fim; T3-R1, decisão sua sobre o GDD §10, **não medido aqui**) e M3 acende a Fúria também para competentes (2,1% das lutas, meta ≤1%); **(H)** Fúria no T8 reduziria isso (degrau 3 da escada, não medido).
3. **Retirar M1b** (deslocamento do 2º lobo): piora a pressão da vila (D1 3,2% → 10,1%) e resolve um problema que já não existia (D2 era 0 no T.2).
4. **Retirar M6** (alvos por menor Vida): não move D3 nem D4. Para o rastros chegar a um balanço Rhen/Ilsa será preciso mexer no Eco-Lobo (T3-C8, hipótese do D1) ou na Sentinela de outro jeito.
5. **M7** funciona na direção certa, mas fraco (F4 +3,9 a +4,7; alvo 6–15). **(H)** Carga 2 nos rastros; não medido.
6. **M8:** o que funciona é M8c sozinho (Descansar +1 Centelha: F1 −0,03 com 28%/26%). M8a+b+c juntos, dentro do T3-MIN, invertem a fogueira (+0,20). **(H)** Para o candidato seguinte, M8c com a cura em 10, sem o corte do bônus da Ponte, ou o corte do bônus sem M8c; o par escolhido precisa ser medido **dentro** do pacote com Kael ×1,75.
7. **Metas que o T.3-mínimo não alcança por número** e que ficam para o T.3-completo (ou para rever a meta): A4 (egoísta Caído/derrota), B3 (a Fase 2 de Kael só aparece nas últimas 1–2 jogadas dos competentes; exigiria mudar o limiar de 270 ou a Vida de Kael), B6/C4 (defesa e custo de cooperar; D1 §4 já avisava que o mínimo não ataca a causa), D3/D4 (alvos), F4. Os itens E1–E3 (Ímpeto do Rhen, Elo, Investida) e C5 (cooperação unilateral) são REGRA/CARTA e dependem do A1-02.

## 8. Como reproduzir

Ambiente (bash, a partir da raiz do projeto):

```bash
T=$PWD/.tooling; export JAVA_HOME="$T/jdk-21.0.12.1+1" PATH="$T/jdk-21.0.12.1+1/bin:$PATH" ANDROID_HOME="$T/android-sdk" ANDROID_USER_HOME="$T/android-user" GRADLE_USER_HOME="$T/gradle-user"; cd android
```

Portão de regressão (T.1/T.2 e goldens de `core/src/test/resources/digests` idênticos; nada regravado):

```bash
BOT_DIGEST_SEEDS=200 BEHAVIOR_DIGEST_SEEDS=200 ./gradlew --offline cleanTest :core:test :server:test :app:testDebugUnitTest
```

Harness PT3 (14 pares + `coopnb+coopnb`, 2 rotas, 2 fogueiras; `-Ppt3Noise=0.2` para o ruído; `-Ppt3Seeds=600` para o P3):

```bash
PAIRS="bot+bot,nov+nov,nov+bot,bot+nov,coop+coop,ego+ego,coop+ego,ego+coop,caut+caut,coop+bot,bot+coop,nov+coop,caut+nov,ego+bot,coopnb+coopnb"
./gradlew --offline :core:pt3Playtest -Ppt3Out=build/reports/pt3/std -Ppt3Variants=T2,T3-MIN,OAT-M1,OAT-M1a,OAT-M1b,OAT-M2,OAT-M3,OAT-M4,OAT-M5,OAT-M6,OAT-M7,OAT-M8ab,OAT-M8c,OAT-M8,ACUM-1,ACUM-2,ACUM-3,RES-120,RES-140,RES-150,LAD-1,LAD-2 -Ppt3Pairs=$PAIRS
./gradlew --offline :core:pt3Playtest -Ppt3Out=build/reports/pt3/noise -Ppt3Variants=T2,T3-MIN,LAD-1,LAD-2 -Ppt3Pairs=$PAIRS -Ppt3Noise=0.2
./gradlew --offline :core:pt3Playtest -Ppt3Out=build/reports/pt3/s600 -Ppt3Variants=T2,T3-MIN,LAD-1,LAD-2 -Ppt3Seeds=600 -Ppt3Pairs=$PAIRS
```

Cada braço leva de 5 a 10 segundos (150 seeds) ou cerca de 25 segundos (600 seeds) com 12 núcleos. Alternativa por teste: `PT3_PLAYTEST=1 PT3_OUT=... PT3_VARIANTS=T2,T3-MIN ./gradlew --offline :core:test --tests '*CoopPlaytestHarnessTest*' --rerun`.

Sonda de pressão (um rótulo por execução, porque o arquivo `enemy-pressure.md` é regravado; os `probe_<rótulo>.json` ficam em `core/build/reports/enemy-pressure/`):

```bash
ENEMY_PRESSURE_PROBE=1 ENEMY_PRESSURE_SEEDS=400 ENEMY_PRESSURE_RULESETS=T2,T3-MIN ./gradlew --offline :core:test --tests '*EnemyPressureProbeTest*' --rerun
```

Dupla local com o candidato (0 violações exigidas; não grava golden):

```bash
PT2_SEEDS=800 PT2_RULESET=5.0-T.3-cand PT2_LABEL=t3cand ./gradlew --offline :core:test --tests '*DuoPlaytestHarnessTest*' --rerun
```

Análise (depois de copiar os `probe_*.json` para uma pasta):

```bash
python -I -X utf8 ../scripts/playtest/identity_check.py <novo>/combats_T2.csv <arquivado>/combats_T2.csv
python -I -X utf8 ../scripts/playtest/metas.py <std> T2,T3-MIN,LAD-1,LAD-2 --noise-dir <noise> --probe <probes> --baseline T2
python -I -X utf8 ../scripts/playtest/arms_table.py <std> T2,OAT-M1,...,T3-MIN --noise-dir <noise> --probe <probes>
```

Saídas desta rodada (tabelas, sem os CSV de 3 MB): `analises/auditoria-2026-10-27/t3-resultados/`.

## 9. O que foi e o que não foi verificado

- **Compilado e testado em JVM:** core 181 testes (2 ignorados: o antigo e a execução completa do harness por variável de ambiente), server 43, app 125, 0 falhas. Os 9 testes novos de `RulesetT3CandidateTest` cobrem: candidato registrado mas não suportado nem default; defaults T.1/T.2 dos campos novos; números do D1; ciclo dos lobos (24, 24, 0, 34 no T.2 e 24, 12, 17, 34 no candidato); alvos configuráveis só no candidato; abertura de Kael (Carga e Centelhas) na primeira luta e em cada repetição para as quatro combinações de rota e fogueira; T.1/T.2 com abertura vazia; Juízo no T3 com Carga 1; determinismo.
- **Não medido, de propósito:** T3-MIN-R1 (semente variada na repetição, muda o GDD §10); degraus 3 e 4 da escada; Carga 2 e qualquer retoque de M8 (as sugestões acima são hipótese); OAT em 600 seeds (os intervalos de A1/A5 nos braços isolados são largos).
- **Não feito:** nada foi jogado em aparelho; nenhum golden novo do T.3; GDD, README e `defaultRuleset` intactos; nenhum worktree ou branch criado.
- **Cuidados de leitura:** D2 "ok" no T3-MIN é trivial (já era 0 no T.2); B3 se mostrou uma meta mal calibrada (a premissa do A2 foi hipótese); a coluna "sonda" é bot+bot, não os perfis humanos; o T.2 de referência da dupla local (84 aventuras derrotadas em 800) é da execução de hoje e difere do número da documentação do T.2 (44), que veio de uma versão anterior do harness; o código do motor e os digests são os mesmos.

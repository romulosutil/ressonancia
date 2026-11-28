# D1 — Desenho do ruleset candidato 5.0-T.3

27/10/2026. Base: APK 0.2.4, ruleset 5.0-T.2 (T.1 e T.2 congelados). Trabalho de desenho, somente leitura: nenhum código foi editado, nenhuma simulação foi executada por este trabalhador. Skills aplicadas: `gamedev:card-game`, `gamedev:game-ai`, `gamedev:rpg`.

**Regra de leitura.** Todo número rotulado "(medido)" vem de um relatório arquivado e a fonte está ao lado. Todo número rotulado "(derivado)" é aritmética minha sobre dados medidos, com a conta indicada. Todo número rotulado **(H)** é hipótese não medida. Os jogadores medidos são perfis simulados em JVM (`nov`, `coop`, `ego`, `caut`, `bot`); **não substituem partida humana nem teste em aparelho**. O T.3 é um candidato medido e **não é o default** até o autor decidir.

Fontes (caminhos relativos à raiz do projeto): `docs/ruleset-5.0-T.2.md`; `analises/auditoria-2026-10-27/RELATORIO-CONSOLIDADO.md`, `A1-mecanica-efeitos-personagens.md`, `A2-inimigos-cenarios.md`; `entregas/evidencias-0.2.4/playtest/experiencia/` (`RELATORIO-T2-PT3.md`, `comparativo_variantes_extras.md`, `summary_T2*.md`); `entregas/evidencias-0.2.3/playtest/pt3-experiencia/RELATORIO-PT3.md`; `android/core/build/reports/enemy-pressure/enemy-pressure.md` (sonda de pressão, bot+bot, 100 seeds x 2 rotas x 2 fogueiras); código `android/core/src/main/kotlin/br/com/ressonancia/core/` (`content/RulesetCatalogue.kt`, `rules/EnemyRules.kt`, `rules/GameEngine.kt`, `rules/HandAndMergeRules.kt`, `adventure/AdventureEngine.kt`); GDD 5.0 §7.2, §9, §10, §14.

---

## 1. O que os dados dizem (resumo para decidir)

1. **Número de dano só dá risco aos novatos.** Kael x1,75 (`T2_kael175`) leva nov+nov a 2,2% de derrota na 1ª tentativa e 4,7% de Caído (medido), mas os pares competentes e os egoístas ficam com 0 derrota. No PT3 antigo, até Kael x2,0 sobre o T.1 deixou ego+ego, coop+coop e caut+caut em 100% de vitória na 1ª (medido, `summary_EXP_kaelDmg200.md`). Logo: "derrotas > 0 para egoístas" **não sai de número**; precisa de estrutura (alvo, Juízo que não é cancelado, Carga).
2. **O egoísta perde menos Vida que o cooperativo**, não mais: Kael, Vida perdida de 140: ego+ego 21,9, coop+coop 39,1, caut+caut 12,9 (medido, T2-PT3). Cooperar custa +17,2 de Vida (medido) e só rende −0,29 turno. O inimigo hoje não pune o egoísmo; quem pune é o relógio (Ressonância).
3. **Correção da premissa A2-03.** "49% dos turnos da vila sem dano" mistura o turno final em que o inimigo morre na fase do jogador. Separando (sonda, T.2, bot+bot): turnos **sem dano com inimigos agindo** = vila 4,1%, rastros 41,7%, Kael 36,9% (T.1: 0,6% / 46,4% / 38,0%). O lockstep dos lobos pesa pouco **hoje** (a vila fecha em 2 turnos), mas passa a pesar com o Eco-Lobo 65 (a vila vai a 3 turnos e o T3 é o turno em que os dois uivam).
4. **O Juízo do T4 é cancelado por controle na maioria das lutas do bot.** Kael, sonda T.2: T1 67,0% sem dano, T4 53,5% sem dano (n=400 lutas, todas vivas no T4). Isso é inferência (H): a Resistência dura T..T+2, então o controle do T1 libera exatamente o T4. É o ponto onde a Resistência 3 (T..T+3) mexe sem tocar no dano.
5. **Parcela de dano por herói** (sonda, T.2, dano bruto): vila Rhen 26,6% / Ilsa 73,4%; rastros 100% / 0%; Kael 65,5% / 34,5%. O alvo é previsível porque todo golpe é "maior Vida" ou "menor Vida" e a Vida se equaliza.
6. **Fúria hoje é código morto na prática.** Kael termina nos turnos 5 (1.289), 6 (4.126), 7 (2.195), 8 (645), 9 (141), 10 (4) em 8.400 primeiras tentativas (medido, `comparativo_variantes_extras.md`, T.2). A Fúria só dá dano quando o Kael age em turno >= `furiaStartTurn`, isto é, em lutas que terminam depois desse turno.
7. **Ressonância: conta de equilíbrio da Ponte (derivado).** A ablação `coopnb` (sem Ponte) é 0,10 turno **mais rápida** que coop+coop (medido, PT3, T.1, Ressonância 50 e usada em ~51 pp a menos de lutas). Usando ~93 de dano por turno da dupla (540 de Vida / ~5,8 turnos, derivado) cada +10 de Ressonância vale ~0,055 turno para quem perde 51 pp de uso. A Ponte empata com "sem Ponte" perto de Ressonância 119 e passa a render líquido acima disso (H, linear).
8. **O harness do PT3 não está no repositório.** `CoopPlaytestHarness.kt`, `PlayerProfiles.kt`, `Summaries.kt`, `compare.py` e a task `pt3Playtest` viveram numa cópia de trabalho (`scratchpad/t2-pt3`, citada em `RELATORIO-T2-PT3.md`). Busquei esses nomes e a task em `android/` e em todo o projeto: não existem. Está em `android/core/src/test/.../playtest/` só o `DuoPlaytestHarness` (invariantes), `EnemyPressureProbeTest` (bot+bot) e as sondas de Kael. **Sem restaurar o harness PT3 (P0, seção 7) as metas de coop x egoísta, novatos, Caído e Fúria não são reproduzíveis.**
9. **Duas alavancas de carta são só dado.** O motor já honra `removesGuardBeforeHit` de qualquer carta de Ataque (`GameEngine.kt:573,1616,1638`) e `promotionOnlyBronzeTargets` no Elo (Ouro já usa `false`). Investida Rubra com "remove Guarda" e Elo Prata sem a restrição de Bronze são edição de tabela (classe CARTA), sem lógica nova.

---

## 2. Métricas-alvo

Perfis (como no PT3/T2-PT3): **competentes** = bot+bot, coop+coop, caut+caut, coop+bot, bot+coop; **egoístas** = ego+ego, ego+bot, coop+ego, ego+coop; **descuidados** = nov+nov, nov+bot, nov+coop, caut+nov. "1ª" = primeira tentativa. Matriz padrão: 14 pares, seeds 1–150, 2 rotas, 2 fogueiras (8.400 aventuras por variante); ruído humano 5%, sensibilidade com 20%. "Sonda" = `EnemyPressureProbeTest` (bot+bot).

Cada meta tem duas colunas: o que o **T.3-mínimo** deve entregar e o que o **T.3-completo** deve entregar. Onde o mínimo não consegue (porque exige regra ou carta), está escrito.

### a) Risco real

| Id | Métrica (como medir) | T.2 (fonte) | Meta T.3-mínimo | Meta T.3-completo |
|---|---|---|---|---|
| A1 | Derrota em Kael, 1ª, nov+nov | 0% (T2-PT3) | 2–8% | 3–8% |
| A2 | Derrota em Kael, 1ª, nov+coop, nov+bot, caut+nov (cada) | 0% (T2-PT3); com `T2_kael175`: nov+coop 6 derrotas em 1.205 tentativas, caut+nov 1 em 1.201 | 0,3–3% | 0,3–3% |
| A3 | Derrota em Kael, 1ª, competentes | 0% | <= 0,3% | <= 0,3% |
| A4 | Egoístas: Caído em Kael, 1ª / derrota na 1ª | 0% / 0% (até x2,0 no PT3) | Caído >= 0,5%; derrota sem compromisso (a estrutura mínima pode não bastar) | Caído >= 1%; derrota >= 0,3% |
| A5 | Caído em Kael, 1ª, todos os pares | 0,1% (T2-PT3); `T2_kael175` 0,6% | 1–4% | 1–4% (competentes <= 1,5%) |
| A6 | Vida perdida em Kael (de 140): bot / coop+coop / ego+ego / nov+nov | 27,1 / 39,1 / 21,9 / 64,2 (T2-PT3); `T2_kael175`: 34,5 / 47,2 / 29,9 / 79,4 | bot 33–45; coop 45–60; ego 32–48; nov+nov 75–100 | idem |
| A7 | Arco não concluído (4 tentativas esgotadas) | 0 em 8.400 (T.2); 2 em 8.400 com `T2_kael175` | <= 0,05% | 0 |
| A8 | Encontro: derrota e Caído; Vida perdida bot+bot / nov+nov | 0 / 0%; 5,2 / 13,8 (T2-PT3); com lobo 65 a vila vai a 13,5 | 0 / 0%; bot 6–9, nov+nov 14–20 | idem |

### b) Kael como teste de cooperação, com Fase 2 e às vezes a Fúria

| Id | Métrica | T.2 (fonte) | Meta T.3-mínimo | Meta T.3-completo |
|---|---|---|---|---|
| B1 | Turnos de Kael, 1ª: mediana (p10–p90) competentes / nov+nov | 6 (5–6) / 7 (7–8) (T2-PT3); GDD §7.2 T: 5–7 | mediana 6, p90 <= 8 / nov+nov mediana <= 8 | idem |
| B2 | Kael age com Fúria (final de luta >= `furiaStartTurn`+1), 1ª, todos os pares | 0,0% (T2-PT3); calculado: 0,05% (4 de 8.400) | 5–12%, quase todo em pares lentos; competentes <= 1% | idem |
| B3 | Lutas com >= 2 intenções de Kael executadas na Fase 2 | **não medido** (A2 estima a Fase 2 por T3–T4, H) | >= 80% (instrumentar no harness) | >= 85% |
| B4 | Sonda: turnos T4 sem dano inimigo (o Juízo cancelado, inferência H) | 53,5% (sonda T.2) | <= 35% | <= 30% |
| B5 | Kael cancelado (% dos turnos) | 33,0% (T2-PT3) | <= 31% | <= 30% |
| B6 | Defesa compensa: Vida perdida ego+ego menos caut+caut | +9,0 (21,9 − 12,9, T2-PT3) | >= +18 | >= +25 |
| B7 | Kael não vira "luta de sorte": Kael travado por 3 turnos seguidos | 0 (T2-PT3) | 0 | 0 |

### c) Cooperar compensa

| Id | Métrica | T.2 (fonte) | Meta T.3-mínimo | Meta T.3-completo |
|---|---|---|---|---|
| C1 | coop+coop − ego+ego, Δ turnos em Kael | −0,29 (T2-PT3) | <= −0,50 | <= −0,60 |
| C2 | Seeds em que o coop é mais rápido / mais lento | 38,8% / 15,7% | >= 50% / <= 15% | >= 55% / <= 12% |
| C3 | O mesmo Δ turnos com 20% de ruído | −0,14 | <= −0,30 | <= −0,40 |
| C4 | coop − ego, Δ Vida perdida em Kael | +17,2 | <= +15 (o mínimo só ataca por tempo) | <= +8 |
| C5 | Cooperação unilateral: coop+ego e ego+coop − ego+ego, Δ turnos | +0,27 / +0,22 | sem meta (exige regra) | <= +0,10 |
| C6 | Ablação sem Ponte (`coopnb`) − coop+coop, Δ turnos | −0,10 (PT3, T.1) | >= 0 | >= +0,15 |
| C7 | Guarda contra degeneração: parcela do dano de Kael feita pela Ressonância, coop+coop / todos | 14,9% / 5,9% (T2-PT3) | <= 25% / <= 12% | idem |

### d) Pressão distribuída e legível

| Id | Métrica (sonda) | T.2 (fonte) | Meta T.3-mínimo | Meta T.3-completo |
|---|---|---|---|---|
| D1 | Turnos sem dano com inimigo agindo: vila / rastros / Kael | 4,1% / 41,7% / 36,9% (sonda T.2) | <= 5% / <= 30% / <= 35% | <= 5% / <= 25% / <= 30% |
| D2 | Turnos com os dois lobos vivos e nenhum dano | modelo A2-03 (aritmética do ciclo): lockstep dá 24, 24, 0, 34 de dano bruto em T1–T4 | 0 | 0 |
| D3 | Parcela de dano bruto Rhen / Ilsa: vila, rastros, Kael | 26,6/73,4; 100/0; 65,5/34,5 (sonda T.2) | nenhum herói < 25% nem > 75% por tipo de luta; Kael Rhen 50–62% | idem |
| D4 | Previsibilidade: alvo do golpe mais forte do turno repete o do turno anterior | **não medido** (instrumentar) | queda >= 10 pontos sobre a linha de base | queda >= 15 pontos |

### e) Identidade dos heróis

| Id | Métrica | T.2 (fonte) | Meta T.3-mínimo | Meta T.3-completo |
|---|---|---|---|---|
| E1 | Supremo do Rhen usado, nov+nov | 26,8% (PT3 T.1; variantes T.2: 26,5–27,0%) | não atendido (exige regra) | 55–80% (o Ímpeto do PT3 deu 97,7%, forte demais); bot: primeiro U não antes do T4 |
| E2 | Elo: Δ turnos ao tirar o Elo (`coopne`) / promoções inválidas por luta (coop+coop) | +0,04 / 1,50 (PT3 T.1; com aviso `coopsafe`: 0,25) | não atendido (carta) | >= +0,15 / <= 0,5 |
| E3 | Investida: ablação "Rhen só com Impacto" (nova) | **não medido** | não atendido (carta) | Δ turnos >= +0,10 ou Δ Vida perdida >= +3 em Kael |

### f) Consequência real nas escolhas

| Id | Métrica | T.2 (fonte) | Meta T.3-mínimo | Meta T.3-completo |
|---|---|---|---|---|
| F1 | Ponte − Descansar, Δ turnos em Kael; seeds pareadas em que cada um vence | −0,32 (Ponte mais rápida em 39%, mais lenta em 12%) (T2-PT3) | \|Δ\| <= 0,12; cada escolha vence em >= 25% das seeds | idem |
| F2 | Cura da Ponte cobre toda a perda do encontro | 95,1% (T2-PT3); `T2_heal10`: 56,3% | <= 60% | <= 60% |
| F3 | Derrotas em Kael, Descansar : Ponte | `T2_cand`: 23 : 8; `T2_cand_fog`: 23 : 11 (medido) | <= 2 : 1 | <= 1,5 : 1 |
| F4 | Rota: Δ Vida perdida em Kael (rastros − vila), bot+bot | por construção só pela Vida inicial (A2-08: Kael idêntico nas duas rotas) | entre 6 e 15 | idem |

### Guardas (não podem piorar)

G1 competentes: derrota <= 0,3%; G2 nenhuma luta no teto de 40 turnos e nenhum Kael travado 3 turnos seguidos; G3 Kael competente: mediana 6, p90 <= 8; G4 coop+coop: Ressonância <= 25% do dano e bot com Supremo do Rhen em >= 75% das lutas (82% no PT3 T.1); G5 `DuoPlaytestHarness` com 0 violações em 800 seeds e digests T.1/T.2 idênticos byte a byte; G6 Encontro: 0% de Caído e >= 70% das lutas em 3–4 turnos.

---

## 3. Tabela completa de mudanças com classe de custo

Classes: **NÚMERO** = valor novo em campo existente de `RulesetConfig`; **CONFIG-NOVA** = campo novo, default = T.2; **REGRA-NOVA** = lógica nova no motor; **CARTA** = depende de cartas e Supremos versionados por ruleset (A1-02). Caminhos relativos a `android/core/src/main/kotlin/br/com/ressonancia/core/`. "Medido" indica a variante que já provou o efeito.

| Id | Obj. | Mudança | T.2 → T.3 | Classe | Onde o código lê | Evidência |
|---|---|---|---|---|---|---|
| T3-1a | a, d | Eco-Lobo com mais Vida | `ecoLoboMaxHp` 55 → 65 | NÚMERO | `GameEngine.setupCombat` | Medido (`T2_lobo65`): 3–4 turnos 52,9% → 74,4%; Kael inalterado |
| T3-1b | d | Lobos dessincronizados | `ecoLoboSecondWolfCycleOffset` 0 → 1 (novo) | CONFIG-NOVA | `GameEngine.setupCombat` (~l.61–73): o lobo de ordinal ímpar começa com `cycleStep = offset` | Aritmético: dano do par 24, 12, 17, 34 no lugar de 24, 24, 0, 34 |
| T3-2 | a, b | Kael x1,75 sobre o T.1, por número | Juízo principal 27 → 32 (F2 32 → 37); Juízo secundário 12 → 14 (F2 17 → 19); Lâmina 18 → 21 (F2 23 → 26); Varredura 11 → 12 (F2 15 → 18); Brasa Fria 9 → 11 (F2 14 → 16); Carga Dobrada 8 → 9 (F2 12 → 14); Muralha F2 6 → 7; `furiaDamagePerTurn` 6 → 7 | NÚMERO (14 campos) | `EnemyRules.revealNextIntention` | Medido (`T2_kael175`): nov+nov 2,2% / Caído 4,7%; competentes 0%; coop−ego −0,30 |
| T3-3 | b | Fúria entra mais cedo | `furiaStartTurn` 10 → 7 | NÚMERO | `EnemyRules.furiaBonusForTurn` | Calculado sobre a distribuição medida de turnos: Kael age em T7 com Fúria em 9,4% (T.2) a 9,6% (`T2_kael175`) das lutas |
| T3-4 | c | Ressonância maior | `resonanceFixedDamage` 100 → 130 | NÚMERO | `GameEngine` (Ressonância Dupla) | Medido em 50/80/100 (PT3): −0,01 / −0,18 / −0,31 turno, ~−0,0064 por ponto. Extrapolado (H): −0,49 |
| T3-5 | b, c, d | Resistência dura mais | `resistanceFutureTurnsAfterApplication` 2 → 3 | NÚMERO | `DamageAndEffectsRules.kt:346` | H (ver 1.4). A Ressonância continua ignorando a Resistência, o que valoriza só quem coopera |
| T3-6a | d | Lâmina de Kael na Fase 2 mira o menor Vida | `kaelBladeTargetRulePhase2` HIGHEST_HP → LOWEST_HP (novo, enum `IntentionTargetRule`) | CONFIG-NOVA | `EnemyRules` (~l.193), com helper `selectHeroByRule` | H |
| T3-6b | d | 2º Golpe da Sentinela mira o menor Vida | `sentinelaSecondStrikeTargetRule` HIGHEST_HP → LOWEST_HP (novo) | CONFIG-NOVA | `EnemyRules` ramo Sentinela, `cycleStep == 2` | H; rastros hoje 100% no Rhen (sonda) |
| T3-7 | f | A rota afeta Kael | `kaelOpeningChargeRastros` 0 → 1 e `kaelOpeningChargeVila` 0 → 0 (novos) | CONFIG-NOVA (+ parâmetro de setup) | `AdventureEngine` `EFFECT_INICIAR_KAEL` (~l.437–448) **e** `retryCurrentCombatWithFullHp` (~l.536–565), via `GameEngine.setupCombat(bossOpeningCharge = n)`; ver 8.3 | H. Compensa o custo de Vida: a vila custa Ilsa −8,3 por luta e os rastros −1,9 Rhen (sonda T.2) |
| T3-8a | f | Fogueira: Ponte cura menos | `campfirePrepareHealAmount` 20 → 10 | NÚMERO | `AdventureEngine.kt:420` | Medido (`T2_heal10`): cobertura 95,1% → 56,3%; sozinho não cria dilema |
| T3-8b | f | Fogueira: Ponte dá menos dano | `campfirePrepareBridgeBonusFixed` 4 → 2 | NÚMERO | `AdventureEngine.kt:427`; `DamageAndEffectsRules.kt:134` | Medido (`T2_cand_fog`): −0,31 → −0,18 turno; Ponte ainda domina |
| T3-8c | f | Fogueira: Descansar dá 1 Centelha inicial a cada herói em Kael | `campfireRestOpeningSparks` 0 → 1 (novo) | CONFIG-NOVA (+ parâmetro de setup) | mesmos dois pontos de T3-7, via `setupCombat(heroOpeningSparks = n)`; usa `adventure.chosenCampfire` | H: benefício não-Vida, tempo de Supremo |
| T3-R1 | — | Retry com semente variada | `retryVariesSeed` false → true (novo) | CONFIG-NOVA | `AdventureEngine.retryCurrentCombatWithFullHp` (`sameCombatSeed`) | Medido: 2 arcos de 8.400 não terminam com `T2_kael175`. **Muda GDD §10 (decisão do autor)** |
| T3-R2 | b | Ressonância > 130 (braço extra) | 140 ou 150 | NÚMERO | idem T3-4 | Extrapolado: −0,55 / −0,61 |
| T3-C1 | e | Ímpeto do Rhen (Centelha própria) | `rhenImpetoSparks` 0 → 1 (novo) | REGRA-NOVA | `GameEngine.completeTurnTransitionToNextTurn` 4b (ao lado da Calmaria); precisa de campo `damagedEnemyThisTurn` em `HeroCombatState`; a prévia e o bot repetem a elegibilidade em `PlanAssistanceRules.kt:532,576` | PT3-3a medido: U 26,8% → 97,7%, Kael 6 → 5 turnos, margem coop piora (+0,37 com Ressonância 50) |
| T3-C2 | e | Elo com valor | Bronze +4 → +8; Prata sem a restrição de Bronze (`promotionOnlyBronzeTargets=false`) | CARTA | `RulesetCatalogue.cards` versionado (A1-02) | PT3-4(b), H; os campos existem |
| T3-C3 | e | Investida com nicho: remove Guarda (Prata e Ouro) | `removesGuardBeforeHit` false → true | CARTA | idem; o motor já honra o campo | A1-12 e A2-16, H. Nicho: Muralha 15/20 e Guarda da Sentinela (Impacto "não remove Guarda") |
| T3-C4 | c, e | Ponte do parceiro não anula a ação | pilha só fica Em trânsito para quem a enviou **ou** "Jogar" usa as cartas livres | REGRA-NOVA | `HandAndMergeRules.kt:41`, `GameEngine.kt:1062-1071,1374-1386`, prévia, bot | A1-08; PT3-7: 12,9–21,9% das lutas em pares mistos |
| T3-C5 | c | Centelha da fusão de Ponte fora do teto de 2 | `bridgeFusionSparkIgnoresTurnCap` false → true | REGRA-NOVA | `HandAndMergeRules.grantSparkIfEligible` (parâmetro `ignoreTurnCap`) nos 2 pontos de `GameEngine.kt:1150-1167`; **e** a previsão em `PlanAssistanceRules.kt:532,576` | A1-09; 6,1 Centelhas recusadas por luta no coop+coop (PT3). Mexer na previsão a torna regra nova |
| T3-C6 | b, c | Lâmina de Kael na Fase 2 ignora Provocar | `kaelBladeIgnoresProvokePhase2` false → true | REGRA-NOVA | `EnemyRules.resolveRedirectedComponents` (testa `intentionId`), texto do anúncio, ajuda | A2-06, H. Faz a proteção mútua (Véu no alvo) valer mais que só "Postura" |
| T3-C7 | d | Muralha de Kael na Fase 1 causa dano | `kaelWallDamage` 0 → 4 (novo) | CONFIG-NOVA | `EnemyRules` ramo `kael_muralha` (hoje `emptyList()` na Fase 1) | H; 17,9% dos turnos normais não dão pressão |
| T3-C8 | d | Lobo dos rastros complementar por posição | `ecoLoboComplementaryByEnemyPosition` false → true | CONFIG-NOVA | `GameEngine.setupCombat` (`wolfTargetsLowest`) | H; a sonda mostra o lobo morto no T1 em 89% dos rastros, efeito pequeno |
| T3-C9 | a | Elo Ouro só exila se promoveu | — | REGRA-NOVA | `GameEngine.kt:1463` | A1-06 |
| T3-C10 | f | Descansar dá Guarda de abertura em Kael (alternativa a T3-8c) | `campfireRestOpeningGuard` 0 → 10 (novo) | REGRA-NOVA | a Guarda dos heróis expira no início do turno seguinte (`GameEngine.kt` 4a), então a abertura exigiria exceção no turno 1 | H; só se T3-8c não bastar |

---

## 4. Pacote T.3-mínimo (8 mudanças; NÚMERO + CONFIG-NOVA, implementável já)

Contagem: M1 a M8, com cada pacote tratado como uma mudança de desenho (ver a coluna de campos). Nenhuma delas toca carta, Supremo, `RulesetConfig` de herói nem a prévia/bot fora do motor.

| M | Mudança | Campos T.2 → T.3 | Classe | Objetivos |
|---|---|---|---|---|
| M1 | Encontro mais pesado e dessincronizado | `ecoLoboMaxHp` 55 → 65; `ecoLoboSecondWolfCycleOffset` 0 → 1 | NÚMERO + CONFIG-NOVA | a, d |
| M2 | Kael x1,75 | 14 campos (tabela 3, T3-2), inclusive `furiaDamagePerTurn` 6 → 7 | NÚMERO | a, b |
| M3 | Fúria a partir do T7 | `furiaStartTurn` 10 → 7 | NÚMERO | b |
| M4 | Ressonância 130 | `resonanceFixedDamage` 100 → 130 | NÚMERO | c |
| M5 | Resistência até T+3 | `resistanceFutureTurnsAfterApplication` 2 → 3 | NÚMERO | b, d |
| M6 | Alvos menos previsíveis | `kaelBladeTargetRulePhase2` → LOWEST_HP; `sentinelaSecondStrikeTargetRule` → LOWEST_HP | CONFIG-NOVA | d |
| M7 | Rota afeta Kael | `kaelOpeningChargeRastros` 0 → 1; `kaelOpeningChargeVila` 0 | CONFIG-NOVA + parâmetro de setup | f |
| M8 | Fogueira com dilema | `campfirePrepareHealAmount` 20 → 10; `campfirePrepareBridgeBonusFixed` 4 → 2; `campfireRestOpeningSparks` 0 → 1 | NÚMERO + CONFIG-NOVA | f |

Fora da contagem: **T3-R1 (retry com semente variada)** é CONFIG-NOVA e deve acompanhar M2 se o autor liberar a alteração do GDD §10; sem ele, o `T2_kael175` deixa 0,02% das aventuras sem fim com o novato determinístico (medido). Os dois lados da escolha de rota (qual rota recebe Carga 1) são uma decisão de enredo: o braço padrão acima é uma hipótese (H), não medida.

### Hipótese de efeito por métrica (T.3-mínimo)

| Métrica | Efeito esperado | Base |
|---|---|---|
| A1 nov+nov | de 0% para 4–8% (M2 sozinho já dá 2,2% medido; M3, M5, M6 e M7 somam, H) | `T2_kael175`; H para o resto |
| A3 competentes | <= 0,3% | `T2_kael175` deu 0%; H que M5–M7 não rompem |
| A4 egoístas | derrota ~0; Caído 0,3–1,5% por M5/M6 | até x2,0 deu 0 derrotas (medido); resto H |
| A5 Caído geral | 1,5–3,5% | `T2_kael175` 0,6% medido; H |
| B2 Fúria | 9,4–9,6% das lutas | calculado das distribuições medidas |
| B4 T4 sem dano | de 53,5% para 30–40% | H (Resistência 3 impede o controle do T1 de cancelar o T4) |
| B5 Kael cancelado | 33% → 29–31% | H: em lutas de 6 turnos o máximo de cancelamentos continua 2 (T1+T5 no lugar de T1+T4); o ganho vem das lutas longas |
| C1 coop − ego | −0,29 → −0,49 | conta: 0,62 (uso 88% − 26%) x 30 de Ressonância / 93 de dano por turno = −0,20 turno (derivado) |
| C2 | >= 50% | H |
| C6 sem Ponte | −0,10 → +0,06 | derivado: Ressonância perdida em `coopnb` vale 0,71 turno a 130 contra 0,55 a 100 (H) |
| D1 vila | <= 5% mesmo com 3 turnos | aritmética do ciclo dos lobos (M1b) |
| D1 rastros | 41,7% → <= 30% | H (M6b + M1a) |
| D3 rastros | 100/0 → 70/30 | H (M6b) |
| D3 Kael | Rhen 65,5% → 55–62% | H (M6a); expectativa grosseira de 10–14 de dano bruto movidos por luta (Lâmina na Fase 2 em ~0,4–0,6 por luta, derivado do peso 28,6% das intenções normais) |
| F1 | \|Δ\| 0,32 → <= 0,12; cada escolha vence em >= 25% | medido só em parte (`T2_cand_fog` chegou a −0,18); M8c é H |
| F4 | Δ entre rotas 0 → 6–15 | H |
| C4 Vida perdida coop − ego | continua ~+16 | **o mínimo não ataca a causa** (a causa não foi diagnosticada: H = ações gastas em Ponte/Elo no lugar de defesa; Guarda dada por Ilsa 32,6 no coop e 66,8 no ego, PT3 T.1) |
| E1–E3 | sem mudança | exigem regra ou carta |

### Escada de reversão (se estourar a meta)

Se nov+nov passar de 8% de derrota na 1ª, ou competentes de 0,3%, ou Caído de competentes de 1,5%: retirar nesta ordem e remedir a cada passo: (1) M7; (2) M6a; (3) M3 de 7 para 8 (Fúria em 1,7%, calculado); (4) M2 de x1,75 para o T.2. Se o coop não chegar a −0,50: braços de Ressonância 140 e 150 (T3-R2), parando quando a parcela de dano da Ressonância no coop+coop passar de 25% (G4).

### Trecho de catálogo (só para o implementador; nenhum default muda)

```kotlin
// Não registrado como default. Todos os campos novos têm default = comportamento T.2.
val rulesetT3Cand = rulesetT2.copy(
    rulesetVersion = "5.0-T.3-cand",
    ecoLoboMaxHp = 65, ecoLoboSecondWolfCycleOffset = 1,
    kaelJudgmentPrimaryDamage = 32, kaelJudgmentPrimaryDamagePhase2 = 37,
    kaelJudgmentSecondaryDamage = 14, kaelJudgmentSecondaryDamagePhase2 = 19,
    kaelBladeDamage = 21, kaelBladeDamagePhase2 = 26,
    kaelSweepDamage = 12, kaelSweepDamagePhase2 = 18,
    kaelColdEmberDamage = 11, kaelColdEmberDamagePhase2 = 16,
    kaelDoubleChargeDamage = 9, kaelDoubleChargeDamagePhase2 = 14,
    kaelWallDamagePhase2 = 7, furiaDamagePerTurn = 7, furiaStartTurn = 7,
    resonanceFixedDamage = 130, resistanceFutureTurnsAfterApplication = 3,
    kaelBladeTargetRulePhase2 = IntentionTargetRule.LOWEST_HP,
    sentinelaSecondStrikeTargetRule = IntentionTargetRule.LOWEST_HP,
    kaelOpeningChargeRastros = 1,
    campfirePrepareHealAmount = 10, campfirePrepareBridgeBonusFixed = 2, campfireRestOpeningSparks = 1
)
```

---

## 5. Pacote T.3-completo

Inclui todo o T.3-mínimo e acrescenta REGRA-NOVA e CARTA. Ele depende do achado A1-02 (cartas e Supremos versionados por ruleset, que outro operário implementa em seguida): sem isso, qualquer mudança de carta alteraria saves e salas T.1/T.2. O conteúdo passaria a `0.3.0`.

| Bloco | Mudanças | Classe | Objetivos e métricas |
|---|---|---|---|
| Rhen | T3-C1: Ímpeto. Testar dois braços: o do PT3 (+1 Centelha se causou dano) e um mais fraco (a cada 2 turnos). Escolher o que levar o U do novato a 55–80% sem antecipar o primeiro U do bot para antes de T4 | REGRA-NOVA | E1; G4; C1 não pode piorar com Ressonância 130 |
| Ilsa | T3-C2: Elo Bronze +8 e Prata sem restrição de Bronze | CARTA | E2: Δ turnos `coopne` >= +0,15; inválidas <= 0,5 por luta |
| Rhen | T3-C3: Investida Prata e Ouro removem Guarda | CARTA | E3; B6 |
| Cooperação | T3-C4: Ponte em trânsito; T3-C5: Centelha da fusão de Ponte fora do teto | REGRA-NOVA (as duas mexem na prévia e no bot) | C4, C5 <= +0,10, C6 >= +0,15; Centelhas recusadas no coop+coop <= 3 por luta (hoje 6,1) |
| Kael | T3-C6: a Lâmina da Fase 2 ignora Provocar | REGRA-NOVA | B6 >= +25; A4 |
| Pressão | T3-C7: Muralha da Fase 1 com dano; T3-C8: lobo dos rastros complementar | CONFIG-NOVA | D1 |
| Efeitos | T3-C9: Elo Ouro só exila se promoveu | REGRA-NOVA | A1-06 |
| Retry | T3-R1: semente variada na repetição | CONFIG-NOVA | A7 = 0; decisão do autor |

Ordem de entrada: primeiro o mínimo; depois T3-C2 e T3-C3 (CARTA, sem lógica nova, só dependem de A1-02); depois T3-C4 e T3-C5 (regra, mais risco para o bot congelado V4–V7 e para os estudos de promoção); por último T3-C1 e T3-C6.

---

## 6. Alavancas avaliadas e deixadas de fora

| Alavanca | Por quê |
|---|---|
| Teto de Centelhas 2 → 3 (`sparkTurnCapPerHero`) | Medido (`EXP_cap3`): Δ −0,03 turno; beneficia quem não coopera |
| Kael com mais Vida (680) | Medido (`EXP_kael680`): coop−ego sobe para +0,29; luta mais longa não ajuda a cooperação |
| Fúria em T5 | Medido (`EXP_furia5`): +12,6 de Vida perdida no nov+nov, quase nada para os outros; T7 acerta melhor a meta "às vezes" |
| Janela do Supremo 3 turnos (`ultimateWindowTurns`) | Sem medição; o `coopnu` (U imediato) custa só 0,20 turno |
| Cura da Fogueira só em 10 (`T2_heal10`) | Medido: não cria dilema sozinha (a Ponte decide pelo +4) |
| Cadência do Especial por `kaelMaxHp` | `kaelPhase2ThresholdHp` é lido pelo motor, mas Fase 2 já é sempre alcançada |

---

## 7. Protocolo de medição

### P0. Pré-requisitos (antes de qualquer número)

1. **Restaurar o harness PT3 no repositório** (`CoopPlaytestHarness.kt`, `PlayerProfiles.kt`, `Summaries.kt` e script de comparação), em `android/core/src/test/kotlin/br/com/ressonancia/core/playtest/`, opt-in como o `EnemyPressureProbeTest`. As variantes passam a ser `RulesetCatalogue.rulesetT2.copy(...)`, sem overrides de runtime.
2. **Registro do candidato.** `RulesetCatalogue.engineConfigFor` devolve `rulesetT1` para versão desconhecida (`supportedRulesets[v] ?: rulesetT1`). Um `rulesetT3Cand` fora do registro faria qualquer chamada sem `config` explícito usar os números do T.1 em silêncio. Duas saídas: (A) registrar `"5.0-T.3-cand"` em `supportedRulesets` mantendo `defaultRuleset = rulesetT2` e um teste que prova que nenhum caminho do app o escolhe; (B) hook só de teste. O harness deve afirmar `adventure.rulesetVersion == "5.0-T.3-cand"` e que `configFor(state)` devolve o candidato.
3. **Instrumentação nova no harness e na sonda (só teste):** Juízo executado ou cancelado por turno; intenções de Kael executadas por fase; Fúria executada (`basePlusFuriaDamage` acima da base); parcela de dano bruto por herói e luta; repetição do alvo principal turno a turno; turno do primeiro U; Vida perdida por rota e por fogueira; sonda com lista de rulesets por variável de ambiente (hoje fixa `listOf(rulesetT1, rulesetT2)`).
4. **Portão de regressão.** Depois de adicionar os campos novos (todos com default T.2): `:core:test`, `RulesetDigestRegressionTest`, `BotAdventureDigestProbeTest` e `RulesetT2Test` com os arquivos de `core/src/test/resources/digests/` byte a byte iguais. Se um digest T.1/T.2 mudar, parar.

### P1. Linha de base reproduzida

Rodar o T.2 no harness restaurado e conferir contra o T2-PT3 (`RELATORIO-T2-PT3.md`): 0 derrotas, encontro mediana 3, Kael 6 (5–6), coop−ego −0,29, Ressonância 14,9%. Sem essa igualdade, nenhuma comparação T.2 x T.3 vale.

### P2. Braços, um de cada vez (OAT) e acumulados

Matriz padrão (14 pares x seeds 1–150 x 2 rotas x 2 fogueiras = 8.400 aventuras por braço), seeds pareadas com o T.2.

| Braço | Conteúdo |
|---|---|
| T2 | linha de base |
| OAT-M1 … OAT-M8 | T.2 com **uma** das mudanças M1–M8 (M8 em três subbraços: só 8a+8b, só 8c, os três) |
| ACUM-1 | M1 + M2 + M3 (encontro e dano) |
| ACUM-2 | ACUM-1 + M4 + M5 (relógio e Resistência) |
| ACUM-3 | ACUM-2 + M6 (alvos) |
| T3-MIN | M1 a M8 |
| RES-120 / RES-140 / RES-150 | T3-MIN com Ressonância trocada |
| T3-MIN-R1 | T3-MIN + semente variada no retry |

Custo estimado: as 12 rodadas do T2-PT3 levaram ~5,7 minutos de Gradle em 100.800 aventuras (`RELATORIO-T2-PT3.md`), perto de 30 segundos por braço de 8.400. Os ~20 braços acima cabem em ~15 minutos, mais compilação.

### P3. Eventos raros e ruído

- Seeds 1–600 (33.600 aventuras por braço) para **T2** e **T3-MIN**, porque A4 (0,5%) e A5 (1–4%) precisam de n grande: com 600 aventuras por par, um evento de 3% tem erro de cerca de ±1,4 pp (derivado de ±1,96·√(p(1−p)/n)).
- Ruído humano de 20% em **T2** e **T3-MIN** (mesmos 14 pares).
- Perfis fora do PT3 padrão: ablações `coopnb`, `coopne`, `coopnu`, `coopsafe` (já existiam) e a ablação nova "Rhen só com Impacto" (E3).

### P4. Sonda de pressão (bot+bot)

`ENEMY_PRESSURE_PROBE=1`, `ENEMY_PRESSURE_SEEDS=400` (4 vezes mais que o relatório atual), T.2 x T3-MIN, com as colunas novas da P0.3. Alvos: D1, D2, D3, B4. O comando de execução é o mesmo padrão de `docs/playtest-coop-0.2.3.md` (`./gradlew --offline :core:test --tests '*EnemyPressureProbeTest*' --rerun`).

### P5. Invariantes e determinismo

`DuoPlaytestHarness` com 800 seeds no T3-MIN (0 violações exigidas), digests comportamentais novos para o T3-MIN gravados em `core/src/test/resources/digests/`, e o retry/recomeço/retomada com `heroOpeningSparks` e `bossOpeningCharge` (ver 8.3). Se o T.3 for registrado, a campanha remota (`PT_SEEDS=30 PT_HTTP_SEEDS=3`) confirma que o servidor recusa ou aceita a versão com a mensagem certa.

### P6. Regra de decisão

1. Passa se todas as guardas G1–G6 valem **e** pelo menos 21 das 29 metas aplicáveis ao mínimo (A1–A8, B1–B7, C1–C4, C6–C7, D1–D4, F1–F4; C5 e E1–E3 não têm meta no mínimo) estão dentro da faixa.
2. Cada falha de guarda aciona a escada de reversão (seção 4) e uma nova rodada.
3. O resultado é entregue ao autor como relatório de candidato; o T.3 continua fora do default.

---

## 8. Riscos e dependências

1. **Risco composto nos novatos.** M2, M3, M5, M6 e M7 atuam juntos nos mesmos pares (nov+nov, nov+coop). `T2_cand_noise0.2` (lobo 65 + Kael x1,75 + cura 10, com 20% de ruído) já deu 7,7% de derrota na 1ª e 13,5% de Caído em nov+nov (medido), sem M3, M5, M6 e M7. A escada de reversão existe por isso.
2. **Fúria pune os lentos.** M3 atinge quase só os pares que já perdem mais (nov+nov mediana 7, p90 8). É também o único lugar onde a Fúria aparece. A interface ainda não nomeia a Fúria (A2-11): rotular "+N Fúria" no anúncio é requisito para ligar M3.
3. **Setup e repetição.** M7 e M8c entram no combate pelo `setupCombat`, mas há dois caminhos que o chamam para Kael: `EFFECT_INICIAR_KAEL` e `retryCurrentCombatWithFullHp`. O retry reconstrói o combate só com `bridgeBonusDamageFixed`; sem um helper único `kaelOpeningFor(adventure, config)` o Kael repetido perderia a Carga e as Centelhas de abertura. "Recomeçar a aventura" refaz tudo do zero e já passa pelo caminho normal.
4. **GDD §9.2 diz "Na abertura, Carga zero".** M7 com Carga 1 exige o texto e o anúncio: o jogador precisa ver "Carga 1" antes de jogar o primeiro turno.
5. **Texto global.** `keywordExplanationsPt` no catálogo diz "dois turnos seguintes" (`RulesetCatalogue.kt:198,199`), mas a ajuda do app já lê `resistanceFutureTurnsAfterApplication`. O texto da palavra-chave precisa nascer da configuração antes de M5, e o teste de contrato de texto (`CatalogueTextNumbersContractTest`) deve cobrir a palavra "dois".
6. **Textos de cena.** Os textos da Taverna, Fogueira e Portão devem sair de `config` (lição do bug A2-01).
7. **Ilsa Caída.** M6a mira o menor Vida, que quase sempre é Ilsa (60 de Vida). Ela perde a Calmaria, o Supremo e o Véu. No solo, o humano de Ilsa fica observando. Guarda: se o Caído de Ilsa nas lutas competentes passar de 1,5%, reverter M6a.
8. **Prévia, bot e UI.** M6 e M7 não mudam fórmula de dano, mas mudam alvo anunciado e estado inicial; a prévia e o bot leem o estado e `EnemyRules.resolveEnemyActions`, então herdam. As regras novas do completo (C4, C5, C6) mudam o que a prévia prevê e exigem teste de equivalência prévia x resolução.
9. **Rede.** `RulesetConfig` não trafega na rede nem no save. A Carga e as Centelhas de abertura ficam em `CombatState`, campos que já existem. Um T.3 registrado seria recusado por servidores que não o conhecem (mensagem de versão do T.2).
10. **Mudanças com limite de amostra.** Os perfis são caricaturas determinísticas; erros humanos sistemáticos (ler o aviso de Ponte, entender Provocar) não estão modelados. Nenhuma meta aqui é validação com jogadores.

## 9. Decisões que cabem ao autor

1. Quão arriscado deve ser o novato: a faixa A1 (2–8%) é uma proposta; o autor pode preferir ficar em 2% (só M2).
2. Autorizar a mudança do GDD §10 (semente variada no retry, T3-R1).
3. Qual rota recebe a Carga de abertura de Kael em M7, e se Descansar deve dar Centelha inicial (M8c) ou outro benefício (T3-C10).
4. Ligar a Fúria no T7 (M3) apesar de punir os mais lentos, ou deixá-la como cauda e aceitar que o objetivo "às vezes a Fúria" fique para depois.
5. Registrar o candidato em `supportedRulesets` (P0.2, opção A) ou manter só em teste (opção B).

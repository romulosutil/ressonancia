# PT3 — Playtest simulado de experiência e balanceamento cooperativo

Ruleset medido: `5.0-T.1` (conteúdo `0.2.0`, Impacto do Alvorecer no lugar de Corte Solar), bot `bridge-7-elo-janela`. O código de produção da sandbox é idêntico ao do projeto (`diff -rq` de `core/src/main/kotlin` sem diferenças). **Nenhum arquivo de produção foi alterado.** As variações numéricas existem só no harness, como cópias de `RulesetConfig` ou overrides marcados `EXP_*`.

> **Limite principal.** Os perfis são heurísticas determinísticas com ruído sorteado por semente. Eles substituem jogadores de forma grosseira e **não equivalem a teste com humanos**. Nada aqui comprova diversão, compreensão ou justiça percebida. Os números mostram o que o motor recompensa quando se joga de certos jeitos. Medição e opinião aparecem separadas em cada achado.

## 1. Método

**Harness** (arquivos novos, apenas em teste):
- `core/src/test/kotlin/br/com/ressonancia/core/playtest/PlayerProfiles.kt`: perfis.
- `core/src/test/kotlin/br/com/ressonancia/core/playtest/CoopPlaytestHarness.kt`: runner de aventura, métricas, variantes e overrides.
- `core/src/test/kotlin/br/com/ressonancia/core/playtest/Summaries.kt`: tabelas Markdown.
- Task `pt3Playtest` em `core/build.gradle.kts` (sandbox), que roda com `-Ppt3Variants`, `-Ppt3Seeds`, `-Ppt3Pairs`, `-Ppt3Camps` e `-Ppt3Noise`.
- Saídas em `pt3-out/` (`combats_*.csv`, `adventures_*.csv`, `summary_*.md`) e análises em `analysis/*.py` e `analysis/variants_table*.md`.

Comando: `source ../gradle-env.sh && ./gradlew --offline -Dorg.gradle.jvmargs=-Xmx1g :core:pt3Playtest -Ppt3Seeds=150 -Ppt3Variants=T1`. A JavaExec usa heap de 1g. A matriz T1 completa (8.400 aventuras) leva cerca de 40 s.

**Perfis.** Todos leem apenas a própria mão, a visão pública do parceiro (tipo, rank, posição, pings, pedido de promoção e se o plano foi confirmado) e as intenções anunciadas. Todos simulam o próprio plano com o executor do motor (`GameEngine.simulateOwnActionForBot`), sem regra paralela de dano.

| Perfil | Comportamento |
|---|---|
| `bot` | `BotPlanner` de produção, sem ruído |
| `nov` (novato) | Não usa movimento nem fusão e nunca envia Ponte. Usa o Supremo assim que fica pronto. Joga a carta com maior dano **impresso** no inimigo mais à esquerda. Sem carta de dano, joga uma defesa; usa Elo só no Bronze |
| `coop` (cooperativo) | Divide os papéis de envio e recepção da Ponte pelos pings, usa fusão que preserva a borda e reserva a borda receptora. Espera o parceiro para usar o Supremo (ou usa quando o U expira, quando o inimigo está com Vida ≤ 20% ou quando o parceiro caiu). Ilsa promove os Ataques do Rhen com Elo e publica o pedido; o Rhen segura a carta pedida até a promoção. Usa Provocar ou Véu se há risco de queda ou se o parceiro está abaixo de 40% |
| `ego` (egoísta) | Nunca envia Ponte nem joga Elo. Faz a melhor fusão própria, usa o U imediatamente e maximiza o próprio dano previsto, inclusive a onda |
| `caut` (cauteloso) | Até duas defesas por turno que reduzam a perda prevista (Postura/Provocar, Véu, Prisão Prata ou Ouro, Impacto Ouro). Depois, U coordenado e dano |
| Ablações | `coopnb`: sem Ponte. `coopne`: sem Elo. `coopnu`: U imediato. `coopsafe`: promoção só em alvos que não podem se fundir antes, simulando um aviso de interface |

**Ruído humano.** Os perfis humanos trocam a ação de um espaço por uma ação legal aleatória (inclusive Passar) com 5% de probabilidade e esquecem o movimento grátis com 5%. Uma rodada de sensibilidade usou 20%. O bot não tem ruído. Os perfis com ruído jogam cada tentativa de forma diferente, o que torna as repetições informativas.

**Ordem de planejamento.** Com exatamente um bot no par, segue-se o modo solo: o humano planeja primeiro e o bot vê os pings e o plano confirmado. Nos outros pares, quem tem a Iniciativa planeja primeiro, como na dupla local. O segundo vê só os pings e o pedido de promoção do primeiro.

**Aventura.** `AdventureEngine` real: rota, encontro, fogueira e Kael. Cada luta tem até 4 tentativas (`retryCurrentCombatWithFullHp`) e um teto de 40 turnos. O descarte de excesso é automático. Matriz T1: 14 pares, seeds 1–150, rotas vila e rastros, fogueiras descansar e ponte, **600 aventuras por par e 8.400 no total**, com seeds pareadas entre pares e variantes.

**Overrides de experimento (só no harness).**
- `kaelDmgFactor` e `enemyDmgFactor` multiplicam o dano da intenção já anunciada. Isso equivale a mudar o número no catálogo e foi necessário porque o dano de Kael está fixo no código (ver PT3-11).
- `rhenImpeto` dá +1 Centelha ao Rhen no início do turno se ele causou dano no turno anterior, respeitando o teto, U e Caído.
- O restante são cópias do `RulesetConfig`.

## 2. Dados medidos — baseline `5.0-T.1` (Kael na 1ª tentativa, salvo indicação)

### 2.1 Resultado, duração e pressão

| Par (Rhen+Ilsa) | Arco concluído | Derrotas | Encontro: turnos (mediana) | Kael: turnos, mediana (p10–p90) | Vida perdida no encontro | Vida perdida no Kael, de 140 | Lutas com Caído | Ressonância | U do Rhen usado |
|---|---|---|---|---|---|---|---|---|---|
| bot+bot | 100% | 0 | 2 | 6 (5–6) | 1,7 | 13,4 | 0% | 54,7% | 82,0% |
| nov+nov | 100% | 0 | 2 | 7 (7–8) | 4,9 | 36,5 | 0% | 4,2% | 26,8% |
| nov+bot | 100% | 0 | 2 | 7 (6–8) | 3,5 | 19,6 | 0% | 6,8% | 16,7% |
| bot+nov | 100% | 0 | 2 | 6 (6–7) | 2,3 | 23,6 | 0% | 33,2% | 87,7% |
| coop+coop | 100% | 0 | 2 | 6 (5–7) | 3,4 | 24,4 | 0% | 87,5% | 98,3% |
| ego+ego | 100% | 0 | 2 | 6 (5–7) | 0,8 | 9,8 | 0% | 25,2% | 79,8% |
| coop+ego | 100% | 0 | 2 | 6 (6–7) | 1,1 | 11,4 | 0% | 19,5% | 78,2% |
| ego+coop | 100% | 0 | 2 | 6 (6–7) | 2,6 | 31,4 | 0% | 37,0% | 84,8% |
| caut+caut | 100% | 0 | 2 | 6 (6–7) | 0,3 | 5,9 | 0% | 59,2% | 91,0% |
| coop+bot | 100% | 0 | 2 | 6 (6–7) | 2,6 | 14,5 | 0% | 75,5% | 94,8% |
| bot+coop | 100% | 0 | 2 | 6 (5–7) | 2,3 | 24,8 | 0% | 81,2% | 96,3% |
| nov+coop | 100% | 0 | 2 | 7 (6–8) | 5,0 | 39,6 | 0% | 9,8% | 25,7% |
| caut+nov | 100% | 0 | 2 | 7 (6–7) | 2,3 | 19,9 | 0% | 36,3% | 89,3% |
| ego+bot | 100% | 0 | 2 | 6 (5–7) | 1,9 | 14,5 | 0% | 34,7% | 68,7% |

Não houve repetição de luta em nenhum par. A menor Vida final em 16.800 lutas foi Rhen 25/80 e Ilsa 12/60. A distribuição de turnos de Kael (todos os pares) foi: T5 782, T6 4.199, T7 2.604, T8 678, T9 133, T10 4. A mediana do primeiro U pronto no bot+bot é T5 para os dois heróis.

### 2.2 Participação, agência e frustração (Kael)

| Par | Dano do Rhen | Lutas com um herói ≥ 75% do dano | Guarda dada por Ilsa por luta | Turnos ociosos R/I | Ações passadas R/I | Envios de Ponte R/I | Ponte jogada como dano | Elo jogados / promoções válidas / inválidas | Centelhas recusadas por luta | Kael cancelado (% dos turnos) | Kael travado ≥ 2 turnos seguidos |
|---|---|---|---|---|---|---|---|---|---|---|---|
| bot+bot | 65,1% | 3,7% | 51,8 | 0,5% / 2,9% | 4,3% / 8,8% | 0,83 / 0,47 | 8,5 | 3,5 / 1,85 / 0,05 | 5,1 | 38,2% | 25,0% |
| nov+nov | 57,2% | 0,0% | 54,9 | 1,0% / 1,7% | 4,0% / 3,0% | 0 / 0 | 16,6 | 0,24 / 0,18 / 0,11 | 1,4 | 27,7% | 0,5% |
| coop+coop | 69,6% | 14,8% | 32,6 | 1,0% / 1,3% | 7,4% / 12,0% | 2,13 / 1,89 | 6,1 | 5,3 / 1,60 / 1,50 | 6,1 | 38,0% | 33,2% |
| ego+ego | 62,8% | 0,0% | 66,8 | 1,2% / 3,0% | 6,0% / 12,0% | 0 / 0 | 11,4 | 0,7 / 0 / 0 | 3,5 | 33,3% | 11,3% |
| caut+caut | 62,9% | 0,0% | 105,5 | 0,2% / 0,2% | 3,2% / 9,5% | 0,15 / 0,10 | 10,0 | 0,9 / 0,15 / 0,14 | 5,6 | 37,8% | 20,5% |
| bot+coop | 72,0% | 32,3% | 31,8 | 0,5% / 1,2% | 4,1% / 12,4% | 0,51 / 1,43 | 7,1 | 5,3 / 1,47 / 1,43 | 4,8 | 38,0% | 24,7% |
| ego+coop | 71,0% | 24,0% | 28,6 | 0,8% / 1,5% | 4,6% / 10,4% | 0 / 1,27 | 9,6 | 5,2 / 1,59 / 1,29 | 3,4 | 33,9% | 13,5% |

Eventos de frustração nas 16.800 lutas:
- Descarte forçado de excesso: 0.
- Fuligem: 0,23–0,53 por luta de Kael, sem nenhum caso em dois turnos seguidos.
- Quedas súbitas: 0. Nenhum herói caiu.
- Kael travado três turnos seguidos: 0.
- Lutas com ação paga perdida: 0% em bot+bot e ego+ego; 12,9–21,9% nos pares mistos (ver PT3-7).

Os heróis não sofrem atordoamento no conjunto básico (GDD §8.2). O controle que pesa sobre o jogador é a Fuligem.

### 2.3 Comparações pareadas no Kael (mesma seed, rota e fogueira)

| A vs B | Δ turnos (A−B) | A mais rápido | A mais lento | Δ Vida perdida | Δ Ressonância |
|---|---|---|---|---|---|
| coop+coop vs ego+ego | **+0,01** | 25,3% | 27,2% | +14,6 | +62,3 pp |
| nov+nov vs bot+bot | +1,67 | 1,2% | 92,5% | +23,2 | −50,5 pp |
| caut+caut vs bot+bot | +0,69 | 7,0% | 57,3% | −7,5 | +4,5 pp |
| Ablação, em relação a coop+coop: sem Ponte (`coopnb`) | **−0,10** | — | — | +4,4 | −51 pp |
| Ablação: Ilsa sem Elo (`coop+coopne`) | +0,04 | — | — | +1,8 | −0,2 pp |
| Ablação: U imediato (`coopnu`) | +0,20 | — | — | −0,4 | −34 pp |
| Ablação: promoção com aviso de interface (`coop+coopsafe`) | +0,04 | — | — | +3,0 | −5 pp |

### 2.4 Variantes de experimento (pares-chave; tabelas completas em `analysis/variants_table*.md`)

| Variante | bot+bot: turnos / Vida perdida no Kael | nov+nov: turnos / Vida perdida / Caído / derrotas na 1ª | coop+coop − ego+ego (Δ turnos) | Encontro: mediana (coop) / Vida perdida bot | U do Rhen novato |
|---|---|---|---|---|---|
| T1 (baseline) | 6 / 13,4 | 7 / 36,5 / 0% / 0% | +0,01 | 2 / 1,8 | 26,8% |
| EXP_kaelDmg150 | 6 / 27,2 | 7 / 64,2 / 0,3% / 0% | −0,01 | 2 / 1,8 | 27,0% |
| EXP_kaelDmg175 | 6 / 34,6 | 7 / 79,4 / 4,5% / 2,3% | +0,01 | 2 / 1,8 | 26,3% |
| EXP_kaelDmg200 | 6 / 42,7 | 7 / 93,6 / 16,3% / 9,2% | +0,04 | 2 / 1,8 | 25,2% |
| EXP_furia5 (Fúria em T5) | 6 / 14,8 | 7 / 49,2 / 0,7% / 0,2% | +0,01 | — | — |
| EXP_kael680 | 7 / 14,4 | 9 / 45,0 / 0% / 0% | +0,29 | — | 54,7% |
| EXP_res80 | 6 / 13,3 | sem mudança | **−0,18** | — | — |
| EXP_res100 | 6 / 13,3 | sem mudança | **−0,31** | — | — |
| EXP_cap3 (teto de 3 Centelhas por turno) | 6 / 12,7 | sem mudança | −0,03 | — | — |
| EXP_pack (lobo 55, Sentinela 70) | Kael inalterado | — | — | **3** / 3,1 | — |
| EXP_packDmg (pack + dano dos inimigos ×1,5) | — | encontro 3 turnos / 13,8 de Vida perdida | — | 3 / 5,2 | — |
| EXP_impeto | **5** / 11,9 | 7 / 34,4 / 0% / 0%; Ressonância 24,8% | **+0,37** | — | **97,7%** |
| **EXP_pacoteA** (pack + inimigos ×1,5 + Kael ×1,5 + Ressonância 100) | 6 / 27,1 | 7 / 64,2 / 0,3% / 0% | **−0,33** (coop mais rápido em 42,8%, mais lento em 15,7%) | 3 / 5,2 | 27,0% |
| **EXP_pacoteB** (igual, com Kael ×1,75) | 6 / 34,5 | 7 / 79,4 / 4,7% / 2,2% | **−0,32** | 3 / 5,2 | 26,5% |

Com ruído de 20% (T1, seis pares, 3.600 aventuras) continuou sem derrotas. O nov+nov foi para 8 turnos no Kael, com 39,2 de Vida perdida. Com Kael ×1,5 e 20% de ruído, o nov+nov teve 1,7% de lutas com Caído e 5 derrotas em 1.205 tentativas.

## 3. Achados

Severidade:
- **Alta**: afeta um pilar do GDD (cooperação, clímax, agência) em todos os perfis.
- **Média**: afeta parte da experiência ou dos perfis.
- **Baixa**: polimento, telemetria ou processo.

### PT3-1 — Não há risco de derrota: o desafio é decorativo
- **Severidade:** Alta. **Categoria:** balanceamento e ritmo.
- **Medido:**
  - 0 derrotas e 0 heróis Caídos em 8.400 aventuras e 16.800 lutas T1, em 14 pares, inclusive novato+novato. Com 20% de erro aleatório, também 0 em 3.600 aventuras.
  - O fluxo de repetir com Vida cheia nunca foi acionado.
  - Vida perdida no Kael: 4–28% dos 140 (caut 5,9; bot 13,4; nov+nov 36,5). Pior Vida final: Ilsa 12/60.
  - Kael perde a intenção em 33–38% dos turnos.
- **Hipótese de causa:**
  - O dano das intenções de Kael (Lâmina 12, Varredura 7, Brasa Fria 6, Carga Dobrada 5, Juízo 18/8) está em `EnemyRules.kt:142,194,209,248,265` e é baixo diante de 140 de Vida, Guarda do Véu e Investida, Postura e controle frequente.
  - A luta acaba em ~6 turnos, antes da Fúria (`furiaStartTurn`=10).
- **Proposta (T):** multiplicar o dano das intenções de Kael por 1,5 a 1,75 (por exemplo, Lâmina 18/22, Varredura 10/15, Juízo 27/12 e 32/17), com os números no catálogo.
  - ×1,5: bot+bot perde 27 de Vida (19%) e coop+coop 43. O nov+nov perde 64 (46%), com 0,3% de lutas com Caído e nenhuma derrota.
  - ×1,75: nov+nov com 4,5% de lutas com Caído e 2,3% de derrota na 1ª tentativa; os perfis competentes continuam com 0%.
  - Trazer a Fúria para T5 quase não muda nada (+12,6 de Vida perdida no nov+nov).
- **Opinião:** a meta de tensão precisa ser definida pelo autor. Os bots mostram onde a curva começa; um humano erra de outro jeito.

### PT3-2 — Cooperar não rende eficácia; só rende espetáculo (Ressonância)
- **Severidade:** Alta. **Categoria:** cooperação.
- **Medido:**
  - Em comparação pareada, coop+coop termina Kael no mesmo tempo que ego+ego (Δ +0,01 turno) e perde **14,6 de Vida a mais**, apesar de 87,5% contra 25,2% de Ressonância.
  - Ablação:
    - Tirar a Ponte do cooperativo o deixa **0,10 turno mais rápido**.
    - Tirar o Elo custa só 0,04 turno.
    - A única ferramenta que rende é esperar o parceiro para o Supremo: U imediato custa 0,20 turno.
  - O cooperativo tem 6,1 Centelhas recusadas por luta, contra 3,5 do egoísta. O Rhen já enche o medidor com fusão por movimento (7–9 por luta), e o primeiro U fica em T5 em todos os perfis competentes.
- **Hipótese de causa:**
  - Enviar a Ponte custa 1 ação (~9–12 de dano não causado), e a Centelha recebida esbarra no teto de 2 por turno (`RulesetCatalogue.kt:73`) ou no U já pronto.
  - Ressonância 50 (`RulesetCatalogue.kt:87`) compensa pouco.
  - O Elo é avaliado em PT3-4.
- **Proposta:**
  - (a) **medida**: Ressonância 80 ou 100. O coop+coop passa a ser 0,18 ou 0,31 turno mais rápido que o ego+ego; com o pacote A, 0,33, mais rápido em 42,8% das seeds e mais lento em 15,7%.
  - (b) **hipótese, exige mudança de motor**: a Centelha da fusão de Ponte não conta no teto por turno, ou o envio que funde não consome ação. Subir o teto para 3 para todas as fontes não resolve (Δ −0,03), porque beneficia igualmente quem não coopera.
- **Opinião:** o pilar "fortalecer o parceiro" hoje é recompensado na tela (Ressonância), não no resultado. Um jogador que testa os dois estilos pode concluir que a Ponte é opcional.

### PT3-3 — O Supremo do Rhen fica escondido atrás da fusão voluntária
- **Severidade:** Alta. **Categoria:** agência e onboarding.
- **Medido:**
  - O Rhen novato (não move cartas) usa U em **26,8%** das lutas de Kael, contra 82% do Rhen bot e 90% da Ilsa novata, que tem Calmaria.
  - Com um bot ao lado, cai para 16,7% (nov+bot).
  - Ressonância nov+nov: 4,2%.
- **Hipótese de causa:** as fontes de Centelha do Rhen são apenas fusões causadas por ação ou por Ponte (`GameEngine.kt:816-978`). A fusão por compra dá zero (GDD §6.2), e o Rhen não tem passiva de Centelha.
- **Proposta:**
  - (a) **medida**: passiva "Ímpeto" (+1 Centelha no início do turno se o Rhen causou dano no turno anterior, dentro do teto). U do novato 26,8% → 97,7%; Ressonância nov+nov 4,2% → 24,8% e nov+coop 9,8% → 53,3%.
    - Efeitos colaterais: Kael do bot 6 → 5 turnos, e a vantagem coop piora (+0,37), porque o U deixa de depender de coordenação.
  - (b) sem número: tutorial ou prévia explícita de "mover para fundir = +1 Centelha" e destaque de pares fundíveis.
  - Recomendo (b) primeiro e (a) só como experimento T separado.

### PT3-4 — O Elo é fraco e falha em metade das tentativas naturais
- **Severidade:** Média. **Categoria:** cooperação e frustração.
- **Medido:**
  - A Ilsa cooperativa joga 5,3 Elo por luta, com 1,60 promoções válidas e **1,50 inválidas** (~48%).
  - 873 de 1.131 invalidações no coop+coop são `PROMOTION_TARGET_RANK_INCOMPATIBLE`.
  - O bot erra só 0,05 por luta porque usa a avaliação pública de janela (`PublicPromotionAssessment`), que nenhum humano faz de cabeça.
  - Valor: tirar o Elo muda o Kael em 0,04 turno.
- **Hipótese de causa:**
  - O movimento grátis do Rhen resolve antes de todas as ações pagas (`GameEngine.kt:498-516`) e funde o Bronze-alvo em Prata. O Elo Prata só aceita Bronze (`GameEngine.kt:1713`).
  - O Elo Bronze dá +4 (`RulesetCatalogue.kt:289`), menos que os 8–12 de atacar com a mesma ação.
- **Proposta:**
  - (a) **medida**: aviso na prévia ("esta carta pode se fundir antes do Elo"), simulado por `coopsafe`. Inválidas 1,48 → 0,25 por luta, sem perda de tempo.
  - (b) **hipótese**: o Elo Prata promove +1 rank de qualquer carta não-Ouro, e o Bronze dá +8 ou vale para todos os Ataques do Rhen no turno.
  - As cartas não são configuráveis em `RulesetConfig`, então (b) não pôde ser medida sem tocar no motor.

### PT3-5 — O encontro de rota é trivial e mais curto que a meta
- **Severidade:** Média. **Categoria:** ritmo.
- **Medido:**
  - Mediana de 2 turnos (meta do GDD §7.2: 3–4). Na vila, **21,2% terminam em 1 turno**.
  - 75% dos encontros do bot terminam sem perda de Vida e em até 3 turnos (rastros: 84,8%). Perda média: 1,8 (bot) a 5,0 (novato).
- **Hipótese de causa:** Eco-Lobo 35 e Sentinela 45 (`RulesetCatalogue.kt:96,100`) contra ~70 de dano por turno da dupla.
- **Proposta (medida):** lobo 55 e Sentinela 70 (`EXP_pack`). A mediana vai a 3 turnos para cooperativo, cauteloso e novato; bot e egoísta ficam em 2. Com o dano dos inimigos ×1,5 (Mordida 12, Golpe 12), a perda vai a 5,2 (bot) e 13,8 (novato).

### PT3-6 — Fogueira sem dilema: "Preparar a Ponte" domina
- **Severidade:** Média. **Categoria:** balanceamento e agência.
- **Medido:**
  - A cura de 20 cobre toda a perda do encontro em **100%** das 8.400 aventuras: perda máxima por herói de 14 (Rhen) e 16 (Ilsa).
  - Em comparação pareada, a Ponte deixa o Kael 0,22–0,79 turno mais rápido, conforme o par. Ela fica mais lenta em só 3–19% das seeds e com Vida igual (±2).
  - Com o pacote A, a cura ainda cobre tudo em 93,4%.
- **Hipótese de causa:** `campfirePrepareHealAmount`=20 (`RulesetCatalogue.kt:89`) é maior que o dano do encontro (PT3-5).
- **Proposta:** só faz sentido junto com PT3-5 e PT3-1. Se o encontro tirar 20–40 de Vida, Descansar volta a ter valor. Opção direta: cura da Ponte de 20 para 10. Não medido; é a próxima rodada sugerida.

### PT3-7 — A Ponte do parceiro anula a sua ação planejada
- **Severidade:** Média. **Categoria:** frustração e cooperação.
- **Medido:**
  - Nos pares mistos, **12,9–21,9% das lutas** têm ação paga gasta sem efeito: nov+coop 21,9%, coop+ego 18,2%, ego+coop 16,8%, nov+bot 12,9%, ego+bot 6,9%. Quase tudo é `ORIGIN_IN_TRANSIT`.
  - Em pares homogêneos fica em 0–7%.
- **Hipótese de causa:** quem planeja jogar a própria Ponte como dano recebe o envio do parceiro. As cartas se fundem, a pilha fica Em trânsito e a ação falha com custo (`GameEngine.kt:1214-1221`). Quem não lê pings não tem como prever isso.
- **Proposta (hipótese, exige motor ou interface):**
  - Se a pilha de origem recebeu fusão de Ponte neste turno, a ação Jogar resolve com a pilha resultante, ou falha sem custo.
  - No mínimo, aviso na prévia quando a própria borda é uma Ponte e o parceiro sinalizou Ponte.

### PT3-8 — Estratégias dominantes e teto de habilidade baixo
- **Severidade:** Média. **Categoria:** balanceamento.
- **Medido:**
  - Jogar sempre a maior carta impressa no inimigo da esquerda (novato) custa só +1,67 turno contra o bot e nunca perde.
  - A Ponte é usada mais como carta de dano (6–17 vezes por luta) do que enviada (0–4).
  - O cauteloso perde 56% menos Vida que o bot (−7,5) por +0,69 turno. Defender é quase de graça, mas inútil, porque a Vida não importa (PT3-1).
  - Só 0,0–0,2% dos turnos de cada herói ficam sem carta de dano na mão, então a Ilsa nunca precisa escolher suporte.
- **Hipótese de causa:** consequência de PT3-1 e PT3-2, mais o dano de Ponte 9/15/24 (catálogo) próximo de um ataque.
- **Proposta:** resolver PT3-1 e PT3-2 primeiro e medir de novo esta tabela. A ordem de leitura ficou em opinião: o objetivo é que novato vs bot e coop vs ego difiram em risco, não só em turnos.

### PT3-9 — Kael passa um terço da luta sem agir
- **Severidade:** Baixa/Média. **Categoria:** balanceamento e ritmo.
- **Medido:**
  - Kael é cancelado em 38% dos turnos (bot e coop) e travado em dois turnos seguidos em 25–33% das lutas. A Ressonância ignora a Resistência.
  - Nunca há três turnos seguidos travado.
- **Hipótese de causa:** a Prisão Prata ou Ouro da Ilsa (1,1–2,1 por luta), o Atordoar do Impacto Ouro (0,1–0,6) e o Atordoar da Ressonância se somam numa luta de 6 turnos.
- **Proposta:** não mexer isoladamente. Com PT3-1 (mais dano), o controle ganha valor real. Medir se "Kael cancelado" acima de 35% continua com o pacote.
- **Opinião:** um chefe que age em menos de dois terços dos turnos pode parecer passivo.

### PT3-10 — Telemetria: o Atordoar do Rhen some do resumo cooperativo
- **Severidade:** Baixa. **Categoria:** bug de telemetria e interface.
- **Medido:** o Rhen aplica Atordoar 0,1–0,6 vezes por luta de Kael. A contribuição do turno conta como cancelamento apenas o "Congelar" e apenas para a Ilsa (`TurnPlaybackAndAssistanceRules.kt:1123-1126`), então a frase "Cooperação Ativa" omite o controle do Rhen.
- **Proposta:** contar Congelar e Atordoar por herói de origem.

### PT3-11 — Os números das intenções dos inimigos não estão no catálogo central
- **Severidade:** Baixa. **Categoria:** processo e consistência.
- **Medido:**
  - Os danos e a Guarda de Kael (`EnemyRules.kt:142-143,194,209,225,248,265`) estão fixos no código. Para testar PT3-1, foi preciso um override da intenção anunciada no harness.
  - As cartas (`RulesetCatalogue.cards`) também não são parâmetros do `RulesetConfig`, o que impediu medir PT3-4(b).
- **Proposta:** mover esses números para o `RulesetConfig`, como pede o AGENTS.md ("números de um catálogo central"), e versionar como `5.0-T.2`.

### PT3-12 — Ninguém é carregado, mas a contribuição da Ilsa cooperativa fica invisível
- **Severidade:** Baixa. **Categoria:** cooperação e agência.
- **Medido:**
  - O Rhen causa 57–72% do dano.
  - Um herói faz ≥ 75% do dano em 0–6% das lutas na maioria dos pares, mas em 15% (coop+coop), 24% (ego+coop) e 32% (bot+coop) quando a Ilsa investe em Elo e Ponte.
  - Turnos ociosos ficam em ≤ 3%. A Ilsa cooperativa passa 12% das ações, sobretudo para reservar a borda.
  - A Guarda dada pela Ilsa cai de 52–67 para ~30 quando ela coopera.
- **Proposta:** consequência de PT3-2 e PT3-4. Os mesmos ajustes, mais o resumo de contribuição de PT3-10, devem tornar o suporte visível.

### Positivos (medido)
- A duração de Kael fica dentro da meta T (5–7) para todos os perfis competentes: mediana 6, p90 7. Só 0–0,3% das lutas chegam à Fúria.
- O primeiro U fica em T5, conforme o GDD §7.2.
- Não há descarte forçado, Fuligem em turnos seguidos nem queda súbita. Ações inválidas são raras fora dos pares mistos.

## 4. Pacote sugerido para a próxima rodada T (medido no harness, não validado com humanos)

`EXP_pacoteA` = Eco-Lobo 55 / Sentinela 70, dano dos inimigos comuns ×1,5, dano de Kael ×1,5, Ressonância 100:
- Encontro em 3 turnos (cooperativo e novato).
- Vida perdida no Kael: bot 27, coop 38, novato 64. Nenhuma derrota ainda.
- coop+coop 0,33 turno mais rápido que ego+ego.

Para que o novato desatento chegue a perder às vezes, a variante B (Kael ×1,75) dá ~2% de derrota na 1ª tentativa do nov+nov, com 0% nos demais.

Acompanhar com:
- o aviso de promoção (PT3-4a);
- o onboarding de fusão (PT3-3b);
- a correção da Ponte em trânsito (PT3-7).

Depois, revalidar PT3-6 (fogueira) e PT3-9 (controle) com o pacote e, sobretudo, com duplas humanas.

## 5. Limitações
- Os perfis são caricaturas. Um humano real lê pings, aprende entre tentativas e varia de forma não uniforme.
- O ruído uniforme de 5–20% não modela erros sistemáticos de compreensão.
- O "coop" é uma heurística possível de cooperação, não a ótima. As taxas de promoção inválida dependem dela: são um limite superior para quem promove de forma ingênua.
- O descarte de excesso automático não mede o atrito de escolher a carta. O tempo real de sessão não foi medido.
- Overrides de dano escalam a intenção anunciada, sem passar por um catálogo real.
- Nada aqui foi jogado em aparelho.

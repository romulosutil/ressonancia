# T2-PT3: playtest simulado do ruleset 5.0-T.2

Medição apenas. O projeto real não foi alterado. Tudo roda num sandbox (`scratchpad/t2-pt3`), que é uma cópia de `android/` sem `build`, `.gradle` e `.kotlin`. O `settings.gradle.kts` do sandbox inclui só `:core`. Os perfis são heurísticos, com ruído sorteado por seed. **Não equivalem a teste com humanos** e nada aqui foi jogado em aparelho.

## Método

- **Harness:** os mesmos 3 arquivos do PT3 (`CoopPlaytestHarness.kt`, `PlayerProfiles.kt`, `Summaries.kt`), em `core/src/test/kotlin/br/com/ressonancia/core/playtest/`, e a task `pt3Playtest` no `core/build.gradle.kts` do sandbox.
- **Adaptação:**
  - T.1 e T.2 vêm de `RulesetCatalogue.rulesetFor("5.0-T.1"/"5.0-T.2")` na criação da aventura, sem override de runtime. A aventura grava `rulesetVersion` e o log confirma `catalogue=true`.
  - `EXP_pacoteA` repete o PT3: `rulesetT1.copy(lobo 55, Sentinela 70, Ressonância 100)` mais a intenção anunciada escalada ×1,5 (`Math.round` por componente).
  - Nenhuma outra mudança de API foi necessária, porque as funções ainda aceitam `config` explícito.
- **Matriz (igual ao PT3):**
  - 14 pares;
  - seeds 1–150;
  - rotas vila e rastros;
  - fogueiras Descansar e Preparar a Ponte;
  - até 4 tentativas por luta e teto de 40 turnos.
  - Isso dá **8.400 aventuras e 16.800 lutas por variante**. O ruído humano é de 5%, ou 20% na rodada de sensibilidade.
- **Volume total:**
  - 12 rodadas, 100.800 aventuras e ~201.900 tentativas de luta;
  - ~5,7 min de Gradle somados: 54 s (T1+T2+pacoteA), 88 s (5 variantes), 130 s (3 variantes com 20% de ruído) e 71 s (1 variante, com compilação).
- **Análise:** `analysis/compare.py`, executado com `python -I compare.py out <variantes>`.

### Reprodutibilidade

- **T.1:** `combats_T1.csv`, `adventures_T1.csv` e `summary_T1.md` saíram **byte a byte idênticos** aos do PT3. O baseline reproduz.
- **T.1 com 20% de ruído:** idêntico nos pares com o mesmo índice (bot+bot, nov+nov, nov+bot).
- **EXP_pacoteA:** idêntico nos pares com o mesmo índice. Os demais pares mudam porque a seed do ruído inclui o índice do par: o PT3 rodou o pacote A com 7 pares e esta rodada com 14.
  - Por isso, aqui coop−ego dá −0,29, e no PT3 dava −0,33. É a mesma distribuição com outro sorteio de ruído.
- **T.2 vs EXP_pacoteA: os resultados são idênticos** (`combats_*.csv` e `adventures_*.csv` iguais byte a byte nas 16.800 lutas).
  - Arredondar cada número no catálogo dá o mesmo resultado que escalar a intenção, porque o PT3 já arredondava por componente.
  - Os pontos em que os dois métodos divergem (Fúria somada à base, segundo Uivo de 22 contra 21) não alteraram nenhuma luta desta matriz.
  - Na prática, o arredondamento por número não tem efeito mensurável.
- **Kael ×1,75:** `T2_kael175` (números ×1,75 no catálogo) também saiu idêntico ao `EXP_pacoteB` do PT3.

## Tabela comparativa principal (todos os 14 pares; Kael e encontro na 1ª tentativa)

| Métrica | T.1 | EXP_pacoteA | **T.2** | T.2 com 20% de ruído | T.1 com 20% de ruído |
|---|---|---|---|---|---|
| Derrotas (todas as tentativas) | 0 / 16.800 | 0 | **0** | 5 / 16.805 (todas nov+nov) | 0 |
| Arco não concluído / lutas no teto | 0 / 0 | 0 / 0 | **0 / 0** | 0 / 0 | 0 / 0 |
| Encontro: mediana (média) de turnos | 2 (1,89) | 3 (2,53) | **3 (2,53)** | 3 (2,64) | 2 (1,96) |
| Encontro com 1 turno / com 3–4 turnos | 14,3% / 3,2% | 0,0% / 52,9% | **0,0% / 52,9%** | 0,1% / 61,3% | 10,9% / 7,0% |
| Encontro na vila / nos rastros (mediana) | 2 / 2 | 2 / 3 | **2 / 3** | 2 / 3 | 2 / 2 |
| Vida perdida no encontro: bot+bot / nov+nov | 1,8 / 4,9 | 5,2 / 13,8 | **5,2 / 13,8** | — | — |
| Kael: turnos, mediana (p10–p90), bot+bot / nov+nov | 6 (5–6) / 7 (7–8) | idem | **6 (5–6) / 7 (7–8)** | 6 / 8 | 6 / 8 |
| Vida perdida no Kael (de 140): bot / coop / ego / nov+nov | 13,4 / 24,4 / 9,8 / 36,6 | 27,1 / 39,1 / 21,9 / 64,2 | **27,1 / 39,1 / 21,9 / 64,2** | 27,1 / 42,8 / 29,7 / 69,2 | 13,4 / 26,4 / 14,4 / 39,2 |
| Lutas de Kael com Caído: todos / nov+nov | 0,0% / 0,0% | 0,1% / 0,3% | **0,1% / 0,3%** | 0,1% / 1,7% | 0% / 0% |
| nov+nov: Kael perdido na 1ª tentativa | 0% | 0% | **0%** | 0,8% (recupera na 2ª) | 0% |
| coop+coop − ego+ego: Δ de turnos no Kael | +0,01 | −0,29 | **−0,29** | −0,14 | +0,19 |
| Seeds em que o coop é mais rápido / mais lento | 25,3% / 27,2% | 38,8% / 15,7% | **38,8% / 15,7%** | 38,3% / 26,5% | 23,7% / 36,8% |
| coop − ego: Δ de Vida perdida no Kael | +14,6 | +17,2 | **+17,2** | +13,1 | +11,9 |
| Fração do dano no Kael feita pela Ressonância: todos / coop+coop / ego+ego | 3,4% / 7,9% / 2,2% | 5,9% / 14,9% / 3,8% | **5,9% / 14,9% / 3,8%** | 5,1% / 13,2% / 2,3% | 2,9% / 7,0% / 1,3% |
| Lutas com Ressonância: coop / ego / nov | 88% / 25% / 4% | 88 / 26 / 4 | **88% / 26% / 4%** | 78 / 17 / 4 | 79 / 16 / 4 |
| Fogueira: cura da Ponte cobre toda a perda do encontro | 100% | 95,1% | **95,1%** | 94,2% | 100% |
| Fogueira: Ponte − Descansar, Δ de turnos no Kael (Ponte mais rápida / mais lenta) | −0,37 (42% / 10%) | −0,32 (39% / 12%) | **−0,32 (39% / 12%)** | −0,34 (41% / 17%) | −0,39 (44% / 15%) |
| Kael ≥ T10 (Fúria) | 0,0% | 0,0% | **0,0%** | 0,8% | 0,8% |
| Kael cancelado (% dos turnos) / travado 3 turnos seguidos | 33,9% / 0 | 33,0% / 0 | **33,0% / 0** | 31,8% / 0 | 32,4% / 0 |

Tabelas completas:
- `comparativo_principal.md` e `comparativo_variantes_extras.md`;
- `summary_<variante>.md`, nas seções A–I do PT3, com todos os pares, participação, mecânicas coop, frustração e comparações pareadas.

## Veredito sobre as metas do PT3

| Meta | T.2 | Evidência |
|---|---|---|
| Encontro de 3–4 turnos | **Parcial** | A mediana subiu de 2 para 3 e o encontro de 1 turno sumiu (14,3% → 0%). Mas só 52,9% dos encontros ficam em 3–4 turnos, a vila continua com mediana 2 (média 2,31), e bot, ego, bot+nov, caut+nov e ego+bot fecham em 2. O encontro deixou de ser trivial: Vida perdida de 5–14, contra 1–5 no T.1. |
| Risco real para novatos, sem frustração | **Não atende (risco ainda decorativo)** | 0 derrotas em 16.800 lutas. O nov+nov perde 64 dos 140 de Vida no Kael (46%) e tem Caído em 0,3% das lutas. Só com 20% de ruído aparecem 5 derrotas (0,8% das aventuras nov+nov), todas recuperadas na 2ª tentativa. Não há frustração, mas o risco só existe para o novato muito desatento. |
| Cooperação mais rápida que egoísmo | **Atende, com margem pequena** | −0,29 turno; o coop é mais rápido em 38,8% das seeds e mais lento em 15,7% (no T.1: +0,01). Com 20% de ruído, a vantagem cai para −0,14, e o coop fica mais lento em 26,5% das seeds. O coop ainda perde +17 de Vida a mais que o ego. A cooperação unilateral continua pior que o egoísmo puro: coop+ego +0,27 e ego+coop +0,22 contra ego+ego, praticamente igual ao T.1 (+0,27 / +0,23). |
| Sem degeneração | **Atende** | Nenhuma aventura sem fim (teto de 40: 0), nenhum arco não concluído e Fúria em 0% (0,8% com ruído). Kael cancelado em 33% dos turnos e nunca travado 3 turnos seguidos. Caído excessivo: não. Descarte forçado: 0. Novato preso em derrotas: não. A Ressonância não decide a luta: 14,9% do dano no coop+coop, 5,9% no geral. |
| (PT3-6) Dilema da fogueira | **Não resolvido** | Preparar a Ponte cobre toda a perda do encontro em 95,1% das aventuras e deixa o Kael 0,32 turno mais rápido (0,79 para o nov+nov), com Vida final igual ou maior. Descansar nunca é melhor em média. |

**Resumo:**
- O T.2 cumpre o que o pacote A prometia, porque é numericamente o mesmo jogo: encontro mais longo e com custo, cooperação recompensada e nenhuma degeneração.
- Ainda **não cria risco de derrota** e **não resolve a fogueira**.
- A vantagem do coop é real, mas pequena e sensível a erro (−0,14 com 20% de ruído).

## Variantes extras (sugestões medidas; nada aplicado ao projeto)

Todas são cópias do `rulesetT2` com números explícitos, sem override de runtime.

| Variante | Mudança sobre o T.2 | Efeito medido |
|---|---|---|
| `T2_lobo65` | Eco-Lobo 55 → 65 | Encontro com mediana 3 nas duas rotas (vila 2,66, rastros 2,86) e **74,4% em 3–4 turnos** (T.2: 52,9%). Todos os 14 pares ficam com mediana 3. Vida perdida na vila 13,5 (T.2: 10,9). Kael inalterado. **É o ajuste que fecha a meta do encontro.** |
| `T2_kael175` (= `EXP_pacoteB`) | Kael ×1,75 sobre o T.1, por número: Juízo 32/14 (f2 37/19), Lâmina 21/26, Varredura 12/18, Brasa Fria 11/16, Carga Dobrada 9/14, Muralha f2 7, Fúria 7 | nov+nov: 2,2% de derrota na 1ª tentativa, Caído em 4,7%, 79 de 140 de Vida perdida. Pares competentes com 0 derrotas (bot 34,5; coop 47; ego 30). A vantagem do coop se mantém (−0,30). **Porém, 2 aventuras em 8.400 (nov+nov e nov+coop) esgotam as 4 tentativas**: a repetição usa a mesma seed de combate e o novato determinístico repete o erro (ver Limitações). |
| `T2_heal10` | Cura da Ponte 20 → 10 | A cobertura total cai para 56%, mas **não cria dilema**. A Ponte continua 0,32 turno mais rápida, e a Vida final fica praticamente igual (nov+nov 73,8 contra 74,1). A fogueira é decidida pelo +4 nas cartas de Ponte, não pela cura. |
| `T2_cand` | lobo 65 + Kael ×1,75 + cura 10 | Encontro 74% em 3–4 turnos; nov+nov 2,5% de derrota na 1ª; competentes 0%; coop −0,29. Com 20% de ruído: nov+nov 7,7% de derrota na 1ª e Caído em 13,5%, 0 arcos não concluídos e 0,1% das aventuras com 2 ou mais repetições; coop −0,11. |
| `T2_cand_fog` | `T2_cand` + bônus da Ponte 4 → 2 | A vantagem da Ponte cai de −0,31 para −0,18 turno (nov+nov de −0,74 para −0,43), e a Vida final fica 1–3 abaixo com a Ponte. Ainda dominante, mas mais próxima. Derrotas no Kael com Descansar contra Ponte: 23 / 11 (`T2_cand`: 23 / 8). |

**Sugestões, em ordem de confiança:**
1. **Eco-Lobo 65** (T.3 candidato): ajuste pequeno, isolado e sem efeito colateral medido. Fecha a meta de 3–4 turnos no encontro.
2. **Kael ×1,75**, se o autor quiser derrota possível para o novato: ~2% na 1ª tentativa e 0% para os competentes.
   - Antes, convém resolver a repetição com a mesma seed, que dá 0,02% de arcos que não terminam com o novato determinístico.
   - Um humano aprende entre tentativas, então o risco real é menor. Reembaralhar ou variar a seed na repetição seria uma decisão de design, não de número.
3. **Fogueira:** reduzir a cura não basta. Mexer no bônus da Ponte (4 → 2) aproxima, mas não equilibra.
   - O dilema só aparece quando a Vida importa no Kael, o que depende do item 2.
   - Ou Descansar precisa de outro benefício. **Não medido.**
4. **Cooperação unilateral** (um coop com um ego) continua sendo penalizada (+0,22 a +0,27 turno). Isso não se resolve com números de inimigo: é o PT3-2(b) e o PT3-7, que exigem mudança de motor ou interface.

## Limitações

- Os perfis são caricaturas determinísticas com ruído uniforme: não aprendem entre tentativas, não leem a mesa como um humano e não medem diversão ou compreensão.
- A repetição usa a mesma seed de combate (mesmo baralho e mesmas intenções), por isso o novato determinístico tende a repetir a derrota. Isso superestima o "loop de derrotas" do novato.
- A matriz reproduz a do PT3. O pacote A daqui difere do PT3 só no sorteio de ruído dos pares fora dos índices 0–2.
- Nada aqui foi jogado em aparelho.

# Relatório do Bloco D — Paridade 5.0-J.4 (P29/D1-A), Bot (P15/P17/P18) e Rota de Manutenção (D7)

Data: 2026-12-02  
Rulesets cobertos: `5.0-J.2` (Voltéria / bot) e `5.0-J.4` (Técnicas / loja)  
Nota de escopo: **Todas as métricas quantitativas abaixo vêm de simulação heurística (`SidegradeParityHarness` e `UtilityMeasurementHarness`) e testes automatizados JVM/Android; não constituem teste em aparelho com pessoas.**

---

## 1. Decisões do Bloco D executadas

- **D1 (`D1-A`), `P29` e `P23`:** Critério bilateral mantido (`|Δ mediana de turnos| ≤ 0,5`, `|Δ derrota| ≤ 3 pp` em `nov+nov` e `bot+bot`, `|Δ derrota Kael nov+nov| ≤ 5 pp`, sem dominância em 4/4 lutas). Ajustes `T` aplicados às 11 técnicas 5.0-J.4 que falhavam na Etapa B, com trava bidirecional de não-dominância (`P23`) em `TechniquesJ4Test`.
- **Loja e Voltéria (`PS-1` a `PS-5` em A, `D2`, `PA-2`, `PA-3`):** Voltéria permanece piloto grátis fora da loja de Diamantes e de dinheiro real; compra futura seguirá `PA-2`. Sobra de `30 ◆` no Presente acumula entre eras sem alteração de `P`/`C`.
- **Nomes e Direção de Arte (`D3`, `D4`):** Nomes aprovados (*Voltéria*, *Teo "Estalo" Varga*, *Maia Corvo*, sujeitos à pesquisa formal de INPI antes do lançamento comercial) e exceção de pose em dupla aprovada para Pontes combinadas (`Alvorada Dupla`) na §5.4.
- **Narrador (`PN-1`, `PN-2`, `PN-4`):** `PN-1` e `PN-2` adiados para etapa própria pós-Teste Fechado #1; `PN-4` fechado (layout de Prova e oferta de bênção travados pela seed mesmo em provedor pago futuro `F`).
- **Bot (`PB-1..4`, `PB-6` em A; `P15`, `P17`, `P18` fechadas; `P16` adiada):** Presente continua medido com `bridge-7-elo-janela`; Voltéria e Técnicas (`5.0-J.4`) com `bridge-8-utilidade/catalogo-3`.
- **Voltéria Ato 1 (`D7`):** `opt_v1_manutencao` (`E4_ROTA_MANUTENCAO`) passou a oferecer escolha própria de empréstimo sem luta (`LoanChoice(FORNALHA_AZUL, FIO_CONDUTOR)`).

---

## 2. Paridade de sidegrade — Técnicas 5.0-J.4 (`P29`, D1-A oficial)

Evidência gerada por máquina: `entregas/evidencias-0.7.0/bloco-d-medicao/sidegrade-tecnicas-j4.md` (e `.csv`).

- **Política de bot:** `bridge-8-utilidade` (`bridge-8-utilidade/catalogo-3`).
- **Escala:** 2.400 jornadas por braço em cada uma das 4 duplas (`nov+nov`, `bot+bot`, `nov(R)+bot(I)`, `bot(R)+nov(I)`), 18 pares. Total: **345.600 jornadas**, **863.640 lutas medidas** (1.770 s com 12 threads).
- **Integridade:** Empréstimos vistos nos braços: **0**; braços BASE não idênticos: **0**; violações de invariante da jornada: **0**.
- **Correção no perfil de teste `NOVATO` (`PlayerProfiles.kt`):** `chooseNovato()` deixou de priorizar Inspirações J.4 com `baseDamage > 0` (`Cruz do Amanhecer`) na busca de Ataques, tratando-as como Inspiração J.4 (efeito apenas em `5.0-J.4`).
- **Trava bidirecional `P23` (`TechniquesJ4Test`):** nenhum rank das 18 técnicas domina nem é dominado pelo seu substituto base no `5.0-J.4`.

### Resultado oficial dos 18 pares (2.400 seeds × 4 duplas, `D1-A`)

| Técnica J.4 | Substituto base | Veredito D1-A | Pior Δ mediana (veredito) | Pior Δ derrota (veredito) | Δ derrota Kael `nov+nov` [IC95] | À venda (`5.0-J.4`) |
|---|---|---|---:|---:|---:|---|
| Gatilho Contínuo | Golpe de Forja | **PASSA** | +0,13 t (`matilha`, `bot+bot`) | -2,5 pp (`chefe`, `nov+nov`) | -2,5 pp [-4,2; -0,8] | sim |
| Onda do Sol Nascente | Golpe de Forja | **PASSA** | -0,38 t (`chefe`, `nov+nov`) | -1,7 pp (`chefe`, `nov+nov`) | -1,7 pp [-3,3; -0,1] | **sim (liberada)** |
| Despertar Rubro | Clamor da Forja | **PASSA** | -0,21 t (`chefe`, `bot+bot`) | +0,1 pp (`chefe`, `nov+nov`) | +0,1 pp [-0,1; +0,3] | sim |
| Fortaleza da Terra | Muralha Rubra | **PASSA** | +0,27 t (`matilha`, `bot+bot`) | +2,3 pp (`chefe`, `nov+nov`) | +2,3 pp [+1,4; +3,3] | sim |
| Cruz do Amanhecer | Clamor da Forja | **PASSA** | -0,18 t (`matilha`, `bot+bot`) | +0,1 pp (`chefe`, `nov+nov`) | +0,1 pp [-0,2; +0,4] | **sim (liberada)** |
| Guarda Larga | Muralha Rubra | **PASSA** | -0,36 t (`matilha`, `bot+bot`) | -0,7 pp (`elite`, `nov+nov`) | +0,1 pp [-1,0; +1,4] | **sim (liberada)** |
| Corte do Ogro | Golpe de Forja | **PASSA** | +0,08 t (`chefe`, `nov+nov`) | +1,3 pp (`chefe`, `nov+nov`) | +1,3 pp [+0,4; +2,1] | **sim (liberada)** |
| Lâmina de Ferro Negro | Muralha Rubra | **PASSA** | +0,15 t (`matilha`, `bot+bot`) | -0,1 pp (`matilha`, `nov+nov`) | 0,0 pp [-0,9; +1,0] | **sim (liberada)** |
| Vontade do Rei | Clamor da Forja | **PASSA** | +0,06 t (`chefe`, `bot+bot`) | -1,5 pp (`chefe`, `nov+nov`) | -1,5 pp [-2,3; -0,8] | sim |
| Nevasca de Diamantes | Agulha de Cristal | **PASSA** | -0,22 t (`matilha`, `bot+bot`) | +1,7 pp (`chefe`, `nov+nov`) | +1,7 pp [+0,7; +2,8] | **sim (liberada)** |
| Sentença da Aurora | Elo de Ressonância | **PASSA** | -0,41 t (`chefe`, `bot+bot`) | +0,1 pp (`elite`, `nov+nov`) | 0,0 pp [-1,2; +1,3] | sim |
| Relicário de Cristal | Véu Espelhado | **PASSA** | -0,12 t (`chefe`, `nov+nov`) | -1,3 pp (`chefe`, `nov+nov`) | -1,3 pp [-3,0; +0,4] | **sim (liberada)** |
| Dragão do Crepúsculo | Agulha de Cristal | **PASSA** | -0,40 t (`chefe`, `bot+bot`) | -0,9 pp (`chefe`, `nov+nov`) | -0,9 pp [-2,7; +1,0] | **sim (liberada)** |
| Guardião Rubi | Véu Espelhado | **PASSA** | -0,14 t (`chefe`, `nov+nov`) | -2,6 pp (`chefe`, `nov+nov`) | -2,6 pp [-4,4; -1,0] | **sim (liberada)** |
| Pacto Antigo | Elo de Ressonância | **PASSA** | +0,09 t (`matilha`, `bot+bot`) | -0,6 pp (`chefe`, `nov+nov`) | -0,6 pp [-1,9; +0,5] | sim |
| Transmutação de Batalha | Agulha de Cristal | **PASSA** | -0,45 t (`matilha`, `bot+bot`) | +0,9 pp (`chefe`, `nov+nov`) | +0,9 pp [-0,5; +2,4] | **sim (liberada)** |
| Muralha Alquímica | Véu Espelhado | **PASSA** | -0,09 t (`chefe`, `nov+nov`) | -1,5 pp (`chefe`, `nov+nov`) | -1,5 pp [-3,1; +0,1] | **sim (liberada)** |
| Troca Equivalente | Elo de Ressonância | **PASSA** | -0,18 t (`bot+bot`, `chefe`) | +0,2 pp (`chefe`, `nov+nov`) | +0,2 pp [-1,1; +1,4] | sim |

Todas as **18/18 técnicas do `5.0-J.4`** passaram nos 3 critérios da `D1-A` (sem dominância em 4/4 lutas, tolerância `±0,5 t / ±3 pp` em todas as células de veredito e Kael `nov+nov ≤ 5 pp`) e estão em `collectibleAbilities` do `rulesetJ4` (nenhuma técnica restante em `unsoldAbilities`).

---

## 3. Bot `bridge-8-utilidade` — Melhorias `P15`, `P17` e `P18`

Implementadas em `BotUtilityCatalogue.kt` (`bridge-8-utilidade/catalogo-3`), `UtilityBotPlanner.kt`, `UtilityConsiderations.kt` e `UtilityCoordination.kt`, com `P16` mantida adiada:

- **`P15` (deduplicação no beam):** `beamEquivalenceKey` agrupa permutações comutativas que produzem o mesmo estado observável, evitando redundância na busca sem ampliar o teto (`UtilitySimulationCapTest`: CAP média 41, pior 92 em 936 planejamentos; CAP no harness completo: média 46,8 / máx 133 em `bot+bot`, 0 estouros de 400 em 21.822 turnos).
- **`P17` (preservação de pedido de promoção no movimento grátis):** `opening()` / `chooseBestMergeMove()` bloqueiam fusões que consumam cartas citadas em pedidos visíveis de promoção (incluindo fallback da Ponte para a ponta). Resultado no `UtilityMeasurementHarness`: pedidos de promoção visíveis atropelados = **0 / 2.761**; `mov. grátis fundiu carta pedida` em `bot+bot` caiu de **1.458 para 311** (restam apenas casos em que o pedido não é visível quando o bot de Rhen planeja antes do bot de Ilsa).
- **`P18` (risco de abate do parceiro com marca adiada):** penalidade `partnerKillRiskWaste` em `(f) WASTE` usando `DELAYED_MARK_PARTNER_ATTACK_RISK_HP = 25` e `DELAYED_MARK_PARTNER_ULT_RISK_HP = 45` e `preEndState`. Resultado na medição (`bridge-7` → `bridge-8/catalogo-3`):
  - **5/5 critérios P11 PASSOU** em `bot+bot`:
    - Último Compasso (B/P por luta com ele na mão): `0,005 (1/194)` → **`0,645 (129/200)`**
    - Fornalha Azul consumida no mesmo turno: `0,0% (0/76)` → **`97,6% (121/124)`**
    - Sentença em Contagem perdida (`bot+bot`): `17,0% (122/717)` → **`16,9% (116/686)`** (`Δ = -0,1 pp [-4,0; 3,8]`)
    - Gaiola de Prismas em chefe/elite com Carga ≥ 1: `94,7% (320/338)` → **`98,4% (366/372)`**
    - Fio Condutor P/O com golpe no Rhen: `70,3% (298/424)` → **`78,3% (321/410)`**
  - **`Sentença` perdida em `nov(R)+bot(I)` (informativo):** **`18,8% (182/969)` → `11,3% (96/853)`** (**`-7,5 pp [-10,8; -4,3]`**).

---

## 4. Voltéria Ato 1 — Rota de manutenção (`D7`)

- `Echo.kt` (`E4_ROTA_MANUTENCAO`, escolha `opt_v1_manutencao`): passou a conceder `JourneyConsequence.LoanChoice(listOf(CardAbilityId.FORNALHA_AZUL, CardAbilityId.FIO_CONDUTOR))` com narrativa sem dígitos e sem luta nem prêmio genérico.
- Ouro `narrator-decisions-5.0-seeds-1-50.txt` alterado exclusivamente nas 62 linhas da crônica `caravana-salva+vila-rastros` (nenhuma linha de outra crônica alterada); ouros de Voltéria (`J.2`, utilidade) atualizados para o novo desfecho do Ato 1, preservando todos os ouros legados de Solvarra (`T.1`, `T.2`, `J.1`, `J.2` de Solvarra).

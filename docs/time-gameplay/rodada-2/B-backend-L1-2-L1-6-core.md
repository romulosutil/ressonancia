# Rodada 2 · Backend, trilha B · L1-2 e L1-6 (core)

20/12/2026. Base `9657b15`, sem commit. Implementei só o motor de L1-2 ("O plano no campo") e L1-6 ("Prenúncio do ciclo"). A interface fica com o frontend, na trilha A. Não mexi em `android/server`, no protocolo, no save, no ROADMAP, no README nem no Floorplan.

## 1. API exposta para o frontend

Tudo fica em `br.com.ressonancia.core.rules`. Nenhuma classe nova é `@Serializable`: são leituras para a tela, como os números de `preview`. As funções são puras. Não consomem RNG e não alteram o estado que recebem.

### L1-2 · O plano no campo

```kotlin
// GameEngine
fun planOutcome(state: CombatState, ownPlan: HeroTurnPlan, config: RulesetConfig = RulesetCatalogue.configFor(state)): PlanOutcome

// PlanOutcomeRules (object)
fun announcedThreatOn(state: CombatState, heroId: HeroId): AnnouncedThreat
fun announcedComponents(state: CombatState, enemy: EnemyCombatState): List<AnnouncedDamageComponent>

data class PlanOutcome(val heroId: HeroId, val enemies: List<EnemyPlanOutcome>, val threatAfterPlan: Map<HeroId, AnnouncedThreat>) {
    fun enemy(enemyInstanceId: String): EnemyPlanOutcome?
}
data class EnemyPlanOutcome(
    val enemyInstanceId: String,
    val hpBefore: Int, val guardBefore: Int,
    val hpAfter: Int, val guardAfter: Int,
    val fallsBeforeActing: Boolean,
    val intentionCancelledByPlan: Boolean,
    val avoidedAnnouncedDamage: Int
) { val hpLost: Int; val guardLost: Int }
data class AnnouncedThreat(val heroId: HeroId, val total: Int, val sources: List<AnnouncedThreatSource>) { val enemyCount: Int }
data class AnnouncedThreatSource(val enemyInstanceId: String, val intentionId: String, val intentionTitlePt: String, val damage: Int, val isSpecial: Boolean)
```

Semântica:

- **`planOutcome`** percorre o próprio plano com o mesmo laço de `preview`. O laço foi extraído para `walkOwnPlan` e é o mesmo executor, em modo prévia. O parceiro passa: o plano dele nunca é lido. A tela deve manter o rótulo "seu plano".
- **`enemies`** traz todos os inimigos vivos no início do plano, na ordem da arena.
  - `hpAfter`/`guardAfter`: Vida e Guarda depois da última ação do próprio plano, antes de os inimigos agirem. O fim do turno fica de fora: golpe adiado, Chamuscar e a Guarda que o próprio inimigo ergue vêm depois. A barra-fantasma é `hpBefore → hpAfter` (tag `enemy-projected:<id>`).
  - `fallsBeforeActing`: estava vivo no início e chega a 0 de Vida com o plano. É o "Cai antes de agir".
  - `intentionCancelledByPlan`: continua vivo, e o plano cancelou a intenção dele. Vale para Congelar/Atordoar, Quebra em Dupla e matilha dispersa. É `false` se a intenção já estava cancelada.
  - `avoidedAnnouncedDamage`: o dano anunciado que o plano evita ao derrubar o inimigo ou cancelar a intenção dele. É o "evita 12". Vale 0 nos outros casos e também quando o inimigo não ia agir. O Especial "quebrado" (mitigado, mas não cancelado) não conta como evitado.
- **`threatAfterPlan`**: `announcedThreatOn` aplicado ao estado simulado. Quem cai ou é cancelado pelo plano sai da soma, e uma Provocação do plano já redireciona.
- **`announcedThreatOn(state, hero)`** (DS-1) soma, para cada inimigo vivo que ainda vai agir, o `basePlusFuriaDamage` anunciado contra `hero`.
  - O alvo é o que a resolução vai usar, pela função do próprio motor `EnemyRules.resolveRedirectedComponents`: Provocar e herói Caído.
  - Não calcula Guarda, Postura nem mitigação do Especial. O rótulo na tela deve ser "anunciado".
  - `sources` diz quem mira o herói, para acender as placas. `enemyCount` dá o "2 inimigos".

Uso sugerido: `planOutcome` no lugar onde a tela já chama `preview`, com a mesma chave de memo (estado + plano próprio). `announcedThreatOn(state, hero)` vale para a ficha sem plano.

### L1-6 · Prenúncio do ciclo

```kotlin
// EnemyForecast (object)
const val HORIZON_TURNS = 6
fun forecast(state: CombatState, config: RulesetConfig = RulesetCatalogue.configFor(state)): List<IntentionForecast>
fun forecastFor(state: CombatState, enemyInstanceId: String, config: RulesetConfig = RulesetCatalogue.configFor(state)): IntentionForecast?

data class IntentionForecast(val enemyInstanceId: String, val next: ForecastStep, val turnsUntilCharged: Int?, val alternatives: List<ForecastAlternative>) {
    val isCertain: Boolean
    fun alternative(caveat: ForecastCaveat, chargeCut: Int = 0): ForecastAlternative?
}
data class ForecastStep(val intentionId: String, val titlePt: String, val isCharged: Boolean)
data class ForecastAlternative(val caveat: ForecastCaveat, val chargeCut: Int, val next: ForecastStep, val turnsUntilCharged: Int?)
enum class ForecastCaveat { CONTROL, CHARGE_CUT, CALLER_FALLS }
```

Semântica:

- **`forecast(state)`** é lido no planejamento do turno T e vale para a revelação de T+1. Traz um item por inimigo vivo, na ordem da arena. Kael fica fora (perfil de Kael e a skin Aurora Perpétua). Fora do planejamento, a lista vem vazia.
- **`next`** é o que a revelação de T+1 anuncia se o inimigo estiver vivo e nenhuma das `alternatives` acontecer. O `titlePt` já vem com o nome da skin, e é o texto de "depois: Uivo". `isCharged` quer dizer Especial ou golpe carregado da Quebra em Dupla: Chamado da Matilha, Golpe Pesado ou Marco Ancestral.
- **`turnsUntilCharged`** conta em quantos turnos o próximo golpe carregado é anunciado (1 = em T+1), na mesma condição de `next`. Vem `null` quando o ciclo não tem golpe carregado dentro de 6 turnos (Eco-Lobo, Sentinela fora da J.5).
- **`alternatives`** lista todo evento deste turno que muda `next` ou `turnsUntilCharged`, com o resultado:
  - `CONTROL`: Congelar ou Atordoar cancelam a intenção, e um elite fica com no máximo 2 de Carga.
  - `CHARGE_CUT`: Carga cortada (Supremo de Ilsa, Gaiola), com `chargeCut` = quanto.
  - `CALLER_FALLS`: o Alfa que vai chamar este inimigo cai, e ele segue o próprio ciclo.

  A lista vazia (`isCertain`) quer dizer que nenhuma ação dos heróis muda o prenúncio. Combinações de dois eventos não são listadas, mas aí o prenúncio já não é certo. **Regra para a UI:** com `isCertain == false`, o texto tem de ser condicional (ex.: "depois: Resposta ao Chamado · se o Alfa seguir de pé") ou deve ficar de fora. Nunca mostrar como certo.
- **Comportamento medido:**
  - Inimigos comuns (Eco-Lobo, Sentinela de Lasca, Lobo Alfa e skins) nunca têm `CONTROL` nem `CHARGE_CUT`: controle não mexe no ciclo deles. Só o membro da matilha que vai responder a um Chamado tem `CALLER_FALLS`.
  - Elites (Sentinela Ancestral, Executor Cromo) têm `CHARGE_CUT` sempre que há Carga. Têm `CONTROL` no turno em que o controle muda a contagem, ou seja, quando ele cancela o Especial com Carga 3.
- **Sem tabela paralela.** O prenúncio roda, numa cópia, as funções da própria transição de turno:
  - a fase dos inimigos (`EnemyRules.resolveEnemyActions`), com os golpes anunciados retirados para não tocar nos heróis;
  - a revelação extraída `EnemyRules.chargeAndRevealForNewTurn` (+1 de Carga, `revealNextIntention`, torção da Sobrecarga, `DuoBreakRules.announce`).

  Os eventos são descartados. Os eventos de `alternatives` são aplicados com as funções do motor (`applyControlToEnemy`, `reduceBossCharge`).
- **Fora de escopo:** valor e alvo do próximo golpe, Kael e CG-5. Se a CG-5 entrar, as intenções reativas aparecem como `alternatives` só se o desvio depender de um evento deste turno. O que depender de outro estado vai exigir uma nova `ForecastCaveat`, conforme a contradição §5.4 da revisão.

## 2. Arquivos

| Arquivo | O que mudou |
|---|---|
| `android/core/src/main/kotlin/br/com/ressonancia/core/rules/GameEngine.kt` | Só extração. O laço de `preview` e `simulateOwnPlanUpTo` virou `walkOwnPlan`, com as linhas de prévia em `freeMovePreviewDetail` e `paidActionPreviewDetail`. A fase dos heróis de `resolveTurn` (a cópia com os planos confirmados mais os passos 4a/4b) virou `internal resolveHeroActions`. O bloco +1 Carga/revelação/anúncio da transição de turno foi para `EnemyRules`. Única API nova: `planOutcome`. |
| `.../rules/EnemyRules.kt` | `internal chargeAndRevealForNewTurn`, extraído sem mudança da transição de turno. |
| `.../rules/PlanOutcome.kt` (novo) | `PlanOutcome`, `EnemyPlanOutcome`, `AnnouncedThreat`, `AnnouncedThreatSource`, `PlanOutcomeRules`. |
| `.../rules/EnemyForecast.kt` (novo) | `EnemyForecast`, `IntentionForecast`, `ForecastStep`, `ForecastAlternative`, `ForecastCaveat`. |
| `android/core/src/test/.../rules/PlanOutcomeFixtures.kt` (novo) | Gera casos. A luta sai da semente, com kit aleatório (uma técnica trocada no J.4/J.5) e 0–4 turnos jogados pela bridge-7. O plano próprio vem da bridge-7, da bridge-8/9 ou é aleatório; uma ação inválida é mantida. |
| `.../rules/PlanPreviewGoldenTest.kt` (novo) | Digest SHA-256 de `preview` e de `stateBeforePaidSlot`, gravado no código de `9657b15` **antes** da extração. |
| `.../rules/PlanOutcomeParityTest.kt` (novo) | Critério de L1-2. |
| `.../rules/AnnouncedThreatTest.kt` (novo) | DS-1: ameaça = golpe bruto da resolução, controle, Provocar e Caído. |
| `.../rules/EnemyForecastTest.kt` (novo) | Critério de L1-6. |

## 3. Testes e resultados

Todos rodaram na JVM (`:core:test` e `:server:test`, Gradle 8.11.1). A trava do scratchpad serializou as execuções com os outros trabalhadores.

**L1-2, critério do revisor: `PlanOutcomeParityTest`, 2/2 aprovados.**

- **Comparação:** o "real" é `GameEngine.resolveHeroActions`, a mesma fase dos heróis que `resolveTurn` executa, extraída sem mudança. Ela é lida antes dos inimigos agirem.
- **Por inimigo, sem divergência:** Vida, Guarda, queda, cancelamento da intenção e estado inicial.
- **Contra o `resolveTurn` completo:**
  - quem cai na prévia está morto no fim do turno;
  - varrer a arena dá vitória;
  - ninguém termina o turno com mais Vida do que a prévia;
  - `threatAfterPlan` é igual a `announcedThreatOn` na fase dos heróis da resolução.
- **`planOutcome` não altera o estado:** igualdade de data class.

| Ruleset | Sementes | Inimigos comparados | Com dano | Quedas | Cancelamentos | Arena varrida | Divergências |
|---|---|---|---|---|---|---|---|
| 5.0-J.4 | 1.000 | 1.459 | 1.013 | 252 | 45 | 122 | **0** |
| 5.0-J.5 (extra) | 300 | 482 | 318 | 72 | 11 | 33 | **0** |

**L1-2, `preview` inalterado: `PlanPreviewGoldenTest`, 2/2.** Antes de mexer no motor, gravei no código de `9657b15` o SHA-256 da `PlanPreview` inteira e o de cada estado parcial de `stateBeforePaidSlot(k)`, para k de 0 a 3. Rodei duas vezes para confirmar o determinismo. Depois da extração, os mesmos casos dão os mesmos digests:

- `preview`: T.1 com 150 sementes, J.2 com 150, J.4 com 400 e J.5 com 250;
- estados parciais: J.4 com 150 sementes e J.5 com 100.

Os valores estão no teste. `GameEngineCharacterizationTest` (6/6) e `PlanAssistanceParityTest` (1/1) também passaram.

**DS-1: `AnnouncedThreatTest`, 2/2.** Em 6 lutas e 12 turnos, só passando, a ameaça anunciada por herói é igual à soma de `rawDamage` dos golpes que a resolução aplica nele. O número de inimigos também bate. As lutas foram 3 Eco-Lobos, Sentinela de Lasca + Eco-Lobo, Sentinela Ancestral e Kael no J.4, e matilha do Alfa e Sentinela no J.5; mais de 100 golpes comparados. O teste também cobre intenção controlada fora da soma, Provocar levando tudo para Rhen e Ilsa Caída.

**L1-6, critério do revisor: `EnemyForecastTest`, 7/7.** O prenúncio lido em T foi comparado com a revelação real de T+1 por 12 turnos. A comparação inclui id e nome na tela (com skin) e o "é carregado". Foram 10 perfis:

- **J.4:** 3 Eco-Lobos; Sentinela de Lasca + Eco-Lobo; Sentinela Ancestral com Carga inicial 0 e com Carga 2.
- **J.5:** Lobo Alfa + 2 Eco-Lobos (Chamado da Matilha); Lobo Alfa + Sentinela de Lasca; Sentinela de Lasca + Eco-Lobo (Cobrir/Golpe/Golpe Pesado); Sentinela Ancestral.
- **J.2 (Voltéria, Sobrecarga ligada):** 2 Drones + Segurança Cromado; Executor Cromo.

| Modo | Resultado |
|---|---|
| Sem interferência | 0 divergências. 36/24/36/24/24/36/12/12/12/12 comparações por perfil. A contagem regressiva `turnsUntilCharged` foi conferida turno a turno: 4 Chamados, 7 carregados no Alfa + Sentinela, 4 Golpes Pesados e 4 Especiais por elite. |
| Com controle (`applyControlToEnemy` num inimigo por turno, ora respeitando a Resistência, ora não) | 0 divergências. Os comuns nunca declararam `CONTROL` (afirmado em todo turno). Os elites usaram a alternativa `CONTROL` 2–3 vezes, todas certas. O prenúncio lido depois do controle bate com a revelação. |
| Corte de Carga (`reduceBossCharge`, elites) | 0 divergências. Alternativa `CHARGE_CUT(n)` usada 7–8 vezes por perfil. |
| Alfa derrubado (`applyDamageToEnemy`) no turno antes do Chamado | 0 divergências. Cada membro da matilha seguiu a alternativa `CALLER_FALLS`, 2 e 1 vezes. |

Kael fica fora: a lista dele vem vazia. A pureza também foi testada: `forecast` não altera o estado, e a resolução com ou sem `forecast` no meio é idêntica (estado e eventos), inclusive na luta de Kael, que usa o d6.

**Bateria completa** (`:core:test :server:test --continue`):

- **core:** 783 testes, 11 ignorados (opt-in) e **1 falha**: `DecisionProbeTest.lockedBaselineOnFixedSeeds`. A falha é do trabalho em andamento de outro trabalhador (`playtest/DecisionProbe.kt`, não rastreado), que ainda não travou os valores e falha de propósito com "valores ainda não travados". Não tem relação com esta entrega.
- **server:** 51/51.
- **Goldens:** as 18 `digests/*.txt` ficaram byte a byte iguais (`git status` limpo em `src/test/resources`). Todos os testes de golden passaram: `RulesetDigestRegressionTest`, `J4DigestGoldenTest`, `BehaviorDigestGoldenTest`, `JourneyDigestGoldenTest`, `VolteriaDigestGoldenTest`, `BotUtilityDigestGoldenTest` e `NarratorDecisionsGoldenTest`.

## 4. O que não foi verificado

- Nada roda no app ainda: não há tela, aparelho nem emulador nesta entrega. A UI é da trilha A.
- A paridade de L1-2 compara com a resolução **com o parceiro passando**. Com o parceiro agindo, e sobretudo com a Iniciativa intercalando as ações, o resultado real pode ser melhor ou pior. É o risco do "fantasma lido como garantia", já previsto na revisão; o rótulo "seu plano" continua obrigatório.
- `hpAfter` não inclui o que acontece no fim do turno (golpe adiado da Sentença em Contagem, Chamuscar). A prévia já mostra "N no fim do turno" na linha da carta, mas não entra no fantasma.
- O prenúncio foi testado com controles e cortes de Carga aplicados pelas funções do motor no estado de planejamento, não por cartas jogadas num plano. O caminho das cartas chega às mesmas funções (`applyControlToEnemy`, `reduceBossCharge`), mas não foi exercitado de ponta a ponta.
- Desempenho: `forecast` roda até cerca de 7 projeções por inimigo, e cada alternativa mais 7, com os inimigos todos em cada projeção. É barato, mas não foi medido. A UI deve memorizar o resultado pelo estado do turno.

## 5. Pendências

1. **Frontend (trilha A):** L1-2 (UI) e L1-6 (UI), com o que está na §1. Texto condicional quando `isCertain == false`. TalkBack da linha "depois: …".
2. **Kael:** o prenúncio do Especial de Kael (Carga) é determinável como o da Sentinela Ancestral, mas ficou fora por escopo. Se o gd-cardgame quiser "Juízo em N turnos", basta tirar o filtro, porque a contagem já sai das mesmas funções.
3. **CG-5:** se entrar, rever `ForecastCaveat` (ver §1).
4. **Vida projetada do herói:** continua fora, como decidido. `threatAfterPlan` é só ameaça anunciada.
5. ROADMAP e Floorplan: não atualizei, conforme o pedido. O coordenador fecha isso junto com a etapa.

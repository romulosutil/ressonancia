# Rodada 3 · B2 (backend/core) · Lote 2: resumo do turno, molde de candidata e bancada de experimentos

Data: 20/12/2026. Escopo: UX-4 (parte do core), BE-6 e BE-4 (`docs/time-gameplay/rodada-1/00-revisao.md` §1 e §3; ROADMAP P43). Nada em `android/app`, `android/server`, `core/bot`, `PlayerProfiles.kt`, `DecisionProbe.kt` ou `EnemyRules.kt`. `GameEngine.kt` e `EventsAndResults.kt` não foram tocados: nenhum formato serializado mudou.

## 1. O que mudou e onde

| Item | Arquivo | Tipo |
|---|---|---|
| UX-4: resumo do turno | `android/core/src/main/kotlin/br/com/ressonancia/core/rules/TurnSummary.kt` | novo, `main` |
| BE-6: helper para o Teo (A5/J2) | `android/core/src/main/kotlin/br/com/ressonancia/core/rules/HeroRoster.kt` | novo, `main` |
| UX-4 e helper: testes | `android/core/src/test/kotlin/br/com/ressonancia/core/rules/TurnSummaryTest.kt` | novo, teste |
| BE-6: molde e aplicações | `android/core/src/test/kotlin/br/com/ressonancia/core/playtest/candidate/CandidateRulesetTemplate.kt` | novo, teste |
| BE-4: bancada | `android/core/src/test/kotlin/br/com/ressonancia/core/playtest/experiment/ExperimentRunner.kt` | novo, teste (opt-in) |
| BE-4: testes | `android/core/src/test/kotlin/br/com/ressonancia/core/playtest/experiment/ExperimentRunnerTest.kt` | novo, teste |

## 2. UX-4: o resumo do turno (API para a trilha de UI)

Função pura, sem RNG e **não serializada**. Ela não entra em `TurnResolutionResult`, no save nem na sala remota, e não tem regra de dano própria: lê os eventos confirmados e as funções do L1-2 (`PlanOutcomeRules.between`, `announcedComponents`, `announcedThreatOn`). Para separar a fase dos heróis da fase dos inimigos, ela roda de novo, numa cópia, a fase dos heróis da própria resolução (`GameEngine.resolveHeroActions`) e exige que esses eventos sejam o início exato de `result.events`. Se não forem, devolve `null` e nunca uma soma errada.

```kotlin
package br.com.ressonancia.core.rules

data class TurnSummary(
    val turnNumber: Int,
    val damageDealt: Int,                    // Vida + Guarda tiradas dos inimigos no turno inteiro, sem overkill
    val damageDealtByHero: Map<HeroId, Int>, // = contributionSummary.forHero(h).totalOffensiveOutput
    val damageDealtWithoutHero: Int,         // Ressonância Dupla
    val announcedDamage: Int,                // anunciado contra os dois no início do turno
    val avoided: List<AvoidedBlow>,          // quem ia agir e perdeu o golpe antes da vez dos inimigos, na ordem da arena
    val guardAbsorbed: Int,                  // dano dos inimigos que a Guarda dos heróis segurou
    val guardAbsorbedByHero: Map<HeroId, Int>,
    val heroHpLost: Int
) {
    val avoidedDamage: Int                   // soma de avoided[].announcedDamage
    val fellBeforeActing: List<String>       // instanceIds com reason == FELL
    val isEmpty: Boolean                     // nada a mostrar
    companion object {
        fun of(result: TurnResolutionResult, config: RulesetConfig? = null): TurnSummary?
        fun of(stateBefore: CombatState, planRhen: HeroTurnPlan, planIlsa: HeroTurnPlan, events: List<CombatDomainEvent>,
               turnNumber: Int = stateBefore.turnNumber, config: RulesetConfig = RulesetCatalogue.configFor(stateBefore)): TurnSummary?
    }
}
data class AvoidedBlow(val enemyInstanceId: String, val enemyKind: EnemyKind, val reason: AvoidedBlowReason,
                       val announcedDamage: Int, val targets: Set<HeroId>)
enum class AvoidedBlowReason { FELL, CONTROLLED, BROKEN, DISPERSED, CANCELLED }
```

`of(result)` devolve `null` em quatro casos: resultado sem `presentationStartState` (saves antigos, "Turno já confirmado"), continuação de um descarte de excesso (não houve fase de heróis nem de inimigos), eventos que não são os desse início e `config` diferente do usado no turno. Nesses casos a faixa some.

Exemplo para a tela:

```kotlin
val s = TurnSummary.of(result) ?: return null            // sem faixa
val fell = s.avoided.firstOrNull { it.reason == AvoidedBlowReason.FELL }
"Causaram ${s.damageDealt} · evitaram ${s.avoidedDamage}" +
    (fell?.let { " (${nomeNaArena(it.enemyInstanceId)} caiu antes)" } ?: "") +
    " · Guarda segurou ${s.guardAbsorbed}"
// -> "Causaram 26 · evitaram 12 (Lobo 1 caiu antes) · Guarda segurou 6"
```

Notas para a UI:
- **Nome do inimigo.** O `nomeNaArena` fica na tela: use a skin (`EnemySkinCatalogue`) e o ordinal, como hoje. O `enemyKind` vem do perfil, e o achado J3 continua valendo.
- **Remoto.** Hoje o cliente remoto não recebe `TurnResolutionResult`. Siga o padrão `remote?.data?.x ?: motor`: sem dado remoto, não mostre a faixa.
- **Faixa sem conteúdo.** Com `isEmpty` ou `avoidedDamage == 0`, omita o trecho correspondente.
- **O que não conta como evitado.** Especial enfraquecido (Quebra do Especial ou mitigação de Kael), Postura e Guarda são reduções parciais. A Guarda tem soma própria. Os outros dois não entram em "evitado".

## 3. BE-6: molde de ruleset candidato

`CandidateRulesetTemplate` é uma classe abstrata JUnit. Cada candidata ganha uma subclasse de 6 a 8 linhas. Para todo ruleset suportado, ela prova:

1. **Registro:** a candidata está em `candidateRulesets`, fora de `supportedRulesets`, e `isSupported`/`rulesetFor` a recusam. **O servidor recusa** por essas mesmas portas (`RoomService.kt:150`, `:176`, `:577-581`), então a recusa fica provada no core. O caminho HTTP é do `:server:test` (`RulesetRoomsTest`), que não rodei.
2. **Diferenças declaradas:** campo a campo do `RulesetConfig` (por reflexão), a candidata difere do pai só no que declara. Um bloco novo, nulo no pai, é nulo em todo ruleset suportado.
3. **Goldens antigos:** as 3 primeiras sementes de `duo-5.0-T.1`, `duo-5.0-T.2` e `behavior-5.0-J.4` são recalculadas byte a byte. É uma amostra rápida; os 18 goldens inteiros rodam nos testes próprios do `:core:test`.
4. **Estado novo não serializado fora dela:** lutas de cada ruleset suportado, jogadas pela bridge-7 e gravadas com `RemoteProtocol.json` (`encodeDefaults = true`), não trazem as chaves novas. A própria candidata as grava, o que prova que o teste funciona.
5. **Sinais novos recusados fora dela:** por `PingType.availableIn` e por `GameEngine.validatePlan`, a porta do servidor.
6. **Inimigos novos recusados fora dela:** nenhuma jornada (Solvarra e Voltéria) de um ruleset suportado os traz, e `setupCombat` os recusa.

Aplicado a:
- **`J5CandidateRulesetTest`** (pai J.4): bloco `duoBreak`, chave `duoBreak`, sinal `BREAK`, inimigo `LOBO_ALFA`. 6/6 verdes.
- **`T3Cand4CandidateRulesetTest`** (pai T.3-cand3): só `kaelOpeningChargeRastros` e `resonanceFixedDamage`; não há estado, sinal ou inimigo novo. 6/6 verdes.

**Helper do Teo (A5/J2):** `heroesStanding(state): List<HeroId>` e `allHeroesStanding(state): Boolean`, em `rules/HeroRoster.kt`. Não ficam em `EnemyRules.kt`. `DuoBreakRules.progress` ainda usa `HeroId.entries`, `rhen` e `ilsa`. A troca pelo helper é uma linha, mas não a fiz porque `DuoBreakRules.kt` está fora dos meus arquivos. O teste confirma que `allHeroesStanding` é a mesma condição do `available` da Quebra.

## 4. BE-4: bancada única de experimentos

`ExperimentRunner` (só `src/test`, opt-in). Um `Spec` reúne:
- ruleset base e candidato;
- `candidateEncounters`, a sobreposição de encontros por chave de luta, só no braço candidato;
- lutas e duplas (por padrão, as 6 lutas e as 8 duplas da medição da J.5);
- sementes pareadas e sementes sondadas.

Saída em `android/core/build/reports/experiments/<nome>/`:
- `experimento.csv`: uma linha por braço × luta × dupla × semente, com 27 colunas;
- `experimento.md`: por luta e dupla, turnos, Vida perdida com Δ pareado e IC95, derrota, quedas, quebra, carregado morto, Alfa cedo, e dano causado, evitado e segurado por turno (do `TurnSummary`). Inclui também a tabela da sonda com a régua do P43: decisão, decisão com troca, sensível (M), sensível (A) e queda evitável, com Δ pareados.

A `DecisionProbe` entra **por composição**: a bancada guarda os estados do braço e chama `DecisionProbe.probeTurn`, sem alterar o arquivo.

Uso: `EXPERIMENT=1 [EXPERIMENT_SPEC=j5] [EXPERIMENT_SEEDS=1000] [EXPERIMENT_PROBE_SEEDS=200] gradlew :core:test --tests '*ExperimentRunnerTest.optInExperiment' --rerun`. Uma candidata nova entra como mais uma linha em `ExperimentRunner.registered`.

**Comparação com a medição r1 da J.5:**
- **Poucas sementes (sempre roda):** nas sementes 1–2, nas 6 lutas, 8 duplas e 2 braços (192 lutas), cada linha da bancada é igual à do `DuoBreakMeasure.play`, o harness que gerou a r1. Bateram turnos, derrota, Vida perdida (igualdade exata do `Double`), golpes, quebrados, carregado morto, Alfa cedo, queda da Ilsa no T2 e máximo de carregados. A sonda da bancada também é igual, ponto a ponto, à `DecisionProbe.probeFight` (caravana e Kael, J.4 e J.5, sementes 1–2).
- **As médias da r1 só se reproduzem com as 1.000 sementes dela.** Com poucas sementes, a mediana e as porcentagens são outra amostra, não um erro. Por isso a reprodução das médias é opt-in (`EXPERIMENT_R1=1`). Rodei uma vez: **48 de 48 linhas da tabela "Lutas, por dupla" idênticas à r1**, byte a byte (8 duplas × 6 lutas), em 77,9 s. O relatório fica em `android/core/build/reports/experiments/r1-comparacao.md`. Os critérios de jornada e de paridade da r1 ficam fora: a bancada mede lutas.

**Rodada de demonstração** (`EXPERIMENT_SEEDS=200`, `EXPERIMENT_PROBE_SEEDS=50`, 26,2 s, 19.200 linhas no CSV). É simulação. Com 200 e 50 sementes, os números indicam tendência e não substituem a r1.
- **Caravana, dano evitado por turno, J.4 → J.5:** `coop+coop` 7,8 → 15,3; `bot+bot` 7,8 → 8,9; `nov+nov` 8,3 → 13,8. Com a quebra, os perfis que a buscam passam a evitar perto do dobro. O bot quase não a busca: quebrou 1,0% dos golpes carregados.
- **Sonda, todas as lutas, J.4 → J.5:**

  | Métrica | J.4 → J.5 | Δ [IC95] |
  |---|---|---|
  | Decisão com troca | 17,6% → 18,6% | +1,0 pp [−0,4; 2,5] |
  | Sensível (M) | 37,4% → 45,1% | +9,0 pp [7,3; 10,7] |
  | Queda evitável | 0,0% → 0,0% | — |

  É a mesma leitura do relatório da sonda (`rodada-2/D-sonda-de-decisoes.md` §3): a J.5 torna a intenção mais relevante, mas não aumenta as decisões com troca.

## 5. Testes rodados

Rodados na JVM. Nada foi instalado nem jogado em aparelho.

| Execução | Resultado |
|---|---|
| `:core:test` completo (19:18, com as edições das trilhas B1 e A da árvore) | **verde: 132 classes, 820 testes, 0 falhas, 15 ignorados (opt-in)**, incluindo os 18 goldens e os 6 digests do `PlanPreviewGoldenTest` |
| Reexecução filtrada final (19:52) | `TurnSummaryTest` 6/6, `J5CandidateRulesetTest` 6/6, `T3Cand4CandidateRulesetTest` 6/6, `ExperimentRunnerTest` 3/3 + 2 opt-in ignorados, `PlanPreviewGoldenTest` 2/2, `DecisionProbeTest` travado 1/1 |
| `TurnSummaryTest`, J.4, sementes 1–400 | 400 turnos, 0 divergências; 221 golpes evitados (195 por queda, 26 por controle) |
| `TurnSummaryTest`, J.5, sementes 1–300 | 0 divergências; 178 evitados (160 por queda, 12 por controle, 4 quebrados, 2 dispersos) |
| Opt-in `EXPERIMENT_R1=1` | 48/48 linhas iguais à r1 |
| Opt-in `EXPERIMENT=1`, 200/50 sementes | relatório gerado (§4) |

O que o `TurnSummaryTest` confere em cada turno:
- dano por herói igual à `contributionSummary`;
- dano sem herói igual à Ressonância;
- Guarda e Vida perdida iguais às dos eventos;
- anunciado igual a `announcedThreatOn`;
- evitado ≤ anunciado;
- nenhum evitado bateu;
- "caiu antes" igual ao oráculo de índice da medição da J.5, nas duas direções;
- com o parceiro passando, o evitado bate com `planOutcome`, inimigo por inimigo.

Também confere o caso dirigido "Lobo 1 caiu antes", os casos nulos, que o resultado serializado não muda e o `heroesStanding`.

Os relatórios opt-in ficavam em `android/core/build/reports/experiments/`, uma pasta de build. Apaguei-os ao fechar a trilha. Cada um se refaz com a variável correspondente.

## 6. Riscos

- **Custo do resumo.** `TurnSummary.of` roda de novo a fase dos heróis, uma por turno e numa cópia. O custo é desprezível na tela. Na bancada, ele acrescenta pouco: 77,9 s contra 57,7 s da r1, que também não tinha o resumo.
- **Dependência da `DecisionProbe`.** A bancada usa `probeTurn`, `Point` e `Summary` da sonda. Se a trilha B1 mudar essas assinaturas, a bancada quebra na compilação, não em silêncio. Se mudar os valores, o teste de paridade compara ao vivo com `probeFight` e continua verde.
- **Heurística da r1.** "Alfa morto cedo" e o oráculo do teste usam a leitura por índice de evento da medição da J.5, copiada para os números baterem. Já o "caiu antes" do `TurnSummary` usa a fase dos heróis exata. O teste de 700 turnos confirmou que as duas leituras concordam.
- **"Evitado" mede só cancelamento total.** Um Especial quebrado (−40%) não aparece em "evitado". Se o design quiser mostrar esse ganho, isso pede um campo novo (`weakened`) derivado do anúncio, sem regra nova.
- **Molde e servidor.** O molde prova as portas que o servidor usa, mas não sobe o servidor. O `:server:test` continua sendo a prova do caminho HTTP.

## 7. Correções R4

- **R4-1** (`R4-revisao-B1-B2.md`): a falha estava em `ExperimentRunnerTest.optInReproduceR1`. O teste nunca falhava e procurava cada linha no arquivo inteiro da r1. Duas mudanças:
  - cada linha da bancada agora só é procurada na seção `### <luta>:` da própria luta;
  - o teste termina com `assertEquals(mine.size, same)` e falha se alguma das 48 linhas diferir. O relatório lista as que diferem.

  Testes, 20/12/2026, rodados juntos com `EXPERIMENT_R1=1`:
  - os 3 testes curtos do `ExperimentRunnerTest` passaram;
  - o opt-in de 1.000 sementes deu **48 de 48 linhas idênticas** na seção certa, em 77,0 s.

  O `optInExperiment` ficou ignorado, como esperado. Apaguei o relatório gerado na pasta de build.

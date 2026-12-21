# Rodada 3 · Trilha B1 · MOB-2 (`bridge-10-anuncia`) e BE-3 (perfis derivados)

Data: 20/12/2026. Base: `main` em `071e221`, com as edições das outras trilhas do Lote 2 na mesma árvore.
Natureza: código do core e **simulação**. Nada foi instalado nem jogado em aparelho, e ninguém jogou com o anúncio.

## 1. O que mudou e onde

**`src/main` (só `core/bot/**`):**

- `bot/utility/UtilityBotPlanner.kt`: nova `Variant.BRIDGE_10("bridge-10-anuncia")`, que é a busca da bridge-9 com uma camada a mais na classe do plano. A ordem passa a ser quedas → coordenação → **sinais anunciados não cumpridos** → quebra chamada → atraso de promoção → utilidade. O plano da bridge-10 carrega os sinais anunciados. Entram também as funções `announce`, `planHonoring` e as versões `internal` com pesos (só para a medição). Na bridge-8 e na bridge-9 o campo novo vale sempre 0, então a ordem, o feixe e a histerese não mudam.
- `bot/utility/UtilityCoordination.kt`: nova `keptSignals(paid, playedStacks, config)`. Ela lê um plano como `pings()` lê, com uma diferença: "Supremo pronto" só conta quando o plano **usa** o Supremo. A mesma leitura monta o anúncio e julga se ele foi cumprido.
- `bot/BotPolicies.kt`: `BotPolicyId.UTILITY_10` (último, para não mudar ordinais), `announcesFirst`, `BotPolicies.announce(...)` e `BotPolicies.soloPolicyFor(config, botAnnouncesFirst)`. `SOLO_DEFAULT` e `soloDefaultFor` não mudam: a chave desligada devolve exatamente o padrão de hoje.

**Regra do anúncio:** no início do turno, o bot planeja como se o parceiro não tivesse sinal, pedido nem plano. Os sinais desse plano, na ordem `PING_PRIORITY`, filtrados por `PingType.availableIn(config)` e limitados a `MAX_PINGS` (2), formam o anúncio. A regra só lê o próprio estado, a visão pública do parceiro e as intenções inimigas. Os dois planos do estado são ignorados. O bot nunca anuncia "Quebrar".

Não houve número novo no catálogo, cálculo de dano no bot, mudança em `EnemyIntention`, em save, no fio ou em `android/app`.

**`src/test`:**

- `bot/utility/UtilityAnnounceTest.kt` (6 testes).
- `playtest/AnnounceFirstHarness.kt`: o teste curto sempre roda; a bateria só com `MOB2_MEASURE=1`.
- `playtest/DerivedProfiles.kt`: `DerivedProfile` e `DerivedProfilesTest`.
- `playtest/DecisionProbe.kt`: só acrescenta `probeSeat`. A linha travada não mudou.
- `playtest/PlayerProfiles.kt`: só acrescenta `UtilityWeightVariants.EGO`. O enum `Profile` não mudou.

## 2. API para o app (ligação no ViewModel e chip; outra trilha)

```kotlin
// 1) Ao entrar no planejamento de um turno do solo, com a chave de debug ligada:
val policy = BotPolicies.soloPolicyFor(config, botAnnouncesFirst = chaveDebug)   // UTILITY_10 com a chave; soloDefaultFor sem ela
val sinais: List<PingType> = BotPolicies.announce(policy, combat, botHero, config) // vazio para as outras políticas e para bot Caído
combat = combat.updatePlan(botHero) { HeroTurnPlan(botHero, pings = sinais) }      // NÃO confirmado: o humano vê o chip pela visão pública
// 2) Na confirmação do humano, sem mudança no que existe hoje:
BotPolicies.planWithTrace(policy, updatedCombat, botHero, publicHumanState)       // recalcula o MESMO anúncio a partir do estado e o cumpre
```

- `announce` é pura e determinística e ignora os dois planos do estado. Por isso o anúncio recalculado na confirmação é igual ao exibido, mesmo depois de salvar e restaurar o jogo (há teste com ida e volta em JSON).
- Para cumprir um anúncio guardado: `UtilityBotPlanner.planHonoring(state, botHero, anuncio, publicHumanState, config)`. A função limpa sinais repetidos, os que estão fora do ruleset e os que passam de 2.
- O plano final traz `pings = anúncio` e `botPolicyVersion = "bridge-10-anuncia"`. Não há campo novo em `HeroTurnPlan`.
- Antes de ligar: `RessonanciaViewModel` usa `soloDefaultFor` em três lugares (planejamento, humano Caído e escolha do empréstimo). A chave tem de valer nos dois primeiros. Na escolha do empréstimo, `UTILITY_10` cai no ramo da utilidade, como a bridge-8.

## 3. Simulação da MOB-2 (300 sementes por luta, pareadas; `nov` e `coop` no assento humano)

Lutas e Vida perdida seguem o `DuoBreakMeasure`. Braço SEM é o solo de hoje: o humano planeja primeiro, sem sinal, e o bot planeja depois com a bridge-8 ou a bridge-9. Braço COM: o bot anuncia, o humano planeja vendo o anúncio e o bot planeja com a bridge-10. Relatório completo: `android/core/build/reports/mob2/bridge-10-medicao.md`.

### 3.1 Critérios da MOB-2

| Critério | SEM → COM | Resultado |
|---|---|---|
| Vida perdida na caravana (J.4), `nov(R)+bot(I)` | 29,4% → 29,6%, Δ +0,1 pp [−0,3; 0,6] | igual (dentro do ruído) |
| Vida perdida na caravana (J.4), `bot(R)+nov(I)` | 24,1% → 24,5%, Δ +0,4 pp [0,0; 0,8] | **pior por pouco** |
| Vida perdida na caravana (J.5), `nov(R)+bot(I)` / `bot(R)+nov(I)` | 41,5% → 42,1% (Δ +0,6 [−0,2; 1,3]) / 39,5% → 40,5% (Δ +1,1 [0,4; 1,8]) | **pior por pouco** |
| Cumprimento no plano, `nov`+bot (J.4 e J.5, todas as lutas) | 100,0% (36.152 de 36.152 turnos com anúncio) | **PASSA** (≥ 80%) |
| Cumprimento no plano, `coop`+bot | 83–86% por luta | PASSA |
| Cumprimento na resolução, `nov`+bot | 92,8% (por luta, 87,5–96,0%) | ver §3.2 |
| Cumprimento na resolução, `coop`+bot | 64,7–82,8% por luta | ver §3.2 (Ponte) |

O critério "Vida perdida na caravana igual ou menor" **falha por margem pequena**: +0,1 a +1,1 pp, e em 2 das 4 células o IC95 fica acima de zero. Nas outras lutas do J.4 com `nov`, a diferença vai de −0,2 a +0,5 pp. Nenhuma derrota mudou (0% nos dois braços, em todas as células). Prometer custa um pouco: o bot às vezes mantém a ação anunciada quando, vendo os sinais do humano, faria outra.

### 3.2 Sinais anunciados (todas as lutas e duplas)

| Sinal | Anunciado com `nov` | Cumprido na resolução | Anunciado com `coop` | Cumprido na resolução |
|---|---|---|---|---|
| Supremo pronto | 2.691 | 79,3% | 3.646 | 81,0% |
| Congelar | 3.909 | 92,0% | 2.876 | 82,8% |
| Ponte | 2.700 | 99,2% | 6.838 | **19,1%** |
| Defender | 12.975 | 96,5% | 13.273 | 96,3% |
| Atacar | 32.744 | 95,3% | 31.399 | 94,9% |

O bot anuncia algo em 99,7–100% dos seus turnos. Atacar e Defender dominam o anúncio. O "Ponte" com o `coop` quase nunca se cumpre: ao ver o sinal "Ponte" do bot, o `coop` heurístico também envia a dele (ver §7, item 2). Essa medida da resolução lê os eventos `ActionExecuted` do bot no slot da ação que mantém cada sinal. Ela não foi medida no braço SEM.

### 3.3 Régua do Lote 2 (`DecisionProbe`, assento humano, 200 sementes)

O assento humano é jogado pelo planejador de utilidade, o "jogador competente" da sonda. SEM é o solo de hoje. COM usa a trajetória da bridge-10, e o assento vê o anúncio. COM-oculto usa os mesmos estados de COM, sem ver o anúncio, e isola o efeito da informação. Δ é pareado por semente, em pp, com IC95.

| Luta | Decisão com troca SEM → COM (oculto) | Δ COM−SEM | Δ COM−oculto | Sensível (M) SEM → COM (oculto) | Δ COM−SEM | Δ COM−oculto | Queda evitável |
|---|---|---|---|---|---|---|---|
| **J.4, todas** | 18,4% → 17,9% (18,7%) | −0,3 [−0,9; 0,2] | −0,6 [−1,0; −0,3] | 38,0% → 38,1% (37,2%) | −0,0 [−0,5; 0,4] | +0,7 [0,5; 1,0] | 0,0% → 0,0% |
| J.4 caravana | 16,1% → 15,9% (16,0%) | −0,3 [−1,6; 1,0] | −0,2 | 38,8% → 38,4% (37,7%) | −0,5 | +0,7 [0,2; 1,1] | 0,0% → 0,0% |
| J.4 Kael | 18,7% → 16,9% (18,6%) | −1,8 [−3,2; −0,4] | −1,6 | 27,1% → 27,9% (26,0%) | +0,7 | +1,8 [1,2; 2,5] | 0,0% → 0,0% |
| J.5 caravana | 17,6% → 15,1% (16,6%) | −2,5 [−4,3; −0,8] | −1,6 | 51,6% → 46,3% (46,4%) | −5,3 [−7,0; −3,6] | −0,1 | 0,4% → 0,3% |

Linha de base da régua (bot+bot): 18,2% com troca, 37,8% sensível (M) e 0% de queda evitável. O SEM do solo ficou em 18,4%, 38,0% e 0,0%, coerente com ela.

## 4. Veredito

**A MOB-2, como simulada, não melhora a régua do Lote 2 e piora um pouco a Vida perdida.** O bot cumpre o que promete: 100% no plano com `nov` e 84% com `coop`. Esse lado do critério está resolvido.

- Decisão com troca: não sobe. Fica igual no J.4 (−0,3 pp, IC inclui 0) e cai em Kael (−1,8) e na caravana da J.5 (−2,5).
- Sensível à intenção (M): igual no J.4. Ver o anúncio sobe o índice em +0,7 pp (COM × oculto), mas a mudança de trajetória anula o ganho. Na caravana da J.5, cai −5,3 pp.
- Queda evitável: continua em 0%. O anúncio não cria ameaça letal.

**Ressalva que pesa no veredito:** a sonda mede o assento humano pela utilidade do bot, e essa utilidade só lê "Atacar" (Sincronia), "Ponte" (envio e recepção), "Supremo pronto" e "Quebrar". "Congelar" e "Defender" (29% dos sinais anunciados) não têm valor para ela. Ela não simula a ação anunciada do parceiro. Por isso a régua quase não consegue ver o ganho que a MOB-2 promete ("ele vai congelar, então eu…"). A régua também não prova que esse ganho não exista. A pergunta só fecha em partida com pessoas, que é a segunda medição da MOB-2.

Recomendação: deixar a `bridge-10` atrás da chave, como pedido, sem virar padrão (AUT-3). Se o autor quiser decidir pelo número, falta medir com pessoas ou ensinar a sonda a simular o efeito público de "Congelar/Defender" do parceiro. A segunda opção é trabalho novo de BE.

## 5. BE-3: perfis derivados

`coop-u` e `ego-u` são o `UtilityBotPlanner` (bridge-8, ou bridge-9 onde há Quebra) com:

- pesos variantes (`UtilityWeightVariants.EGO`: (e') = (h) = (b) = 0 e (c) ÷ 4);
- ruído determinístico: em 10% dos planos, um dos 3 melhores outros planos da mesma classe, sorteado pelo `Random` semeado;
- leitura de sinais: `coop-u` lê e envia sinais; `ego-u` não lê sinais nem a mão pública do parceiro e não sinaliza.

`nov` heurístico é o piso. Nada dos perfis atuais mudou. Os novos não entram em golden nem em medição travada.

| Vida perdida média das 6 lutas (300 sementes) | `coop-u` | `ego-u` | `nov` | coop heurístico | ego heurístico |
|---|---|---|---|---|---|
| J.4 | **19,0%** | **20,7%** | **37,1%** | 40,9% | 19,1% |
| J.5 | 21,1% | 19,8% | 30,7% | 36,5% | 18,7% |

- **J.4: a ordem `coop > ego > nov` aparece** nos derivados. Nos heurísticos ela está invertida entre `coop` e `ego` (o DQ-2). `DerivedProfilesTest.orderCoopEgoNovOnJ4` prova a ordem em 12 sementes × 6 lutas, com folga de 1 pp entre vizinhos: 20,4% < 24,2% < 40,3%. A folga é pequena entre `coop-u` e `ego-u` (1,7 pp com 300 sementes). O `ego-u` ainda vence em Kael (23,1% × 24,6%).
- **J.5: a ordem `coop-u` × `ego-u` não aparece** (21,1% × 19,8%). Os derivados também não "aprendem a quebra sem código de perfil": a taxa de quebra do `coop-u` é 23,6%, porque a utilidade nunca envia "Quebrar" e só o 2º a planejar persegue o golpe carregado quando vê "Atacar". Para a quebra no `coop+coop` derivado, falta o bot emitir "Quebrar", que é a DQ-4 da trilha J.5.
- Risco "perfis competentes demais": confirmado. `coop-u` perde menos Vida que o `coop` heurístico em todas as lutas. Calibrar o ruído é a alavanca; deixei 10% para não mexer sem dado humano.

## 6. Testes rodados

Comandos no Git Bash, a partir de `android/` e com a trava de Gradle do time. Números de 20/12/2026, nesta máquina:

- `:core:test` completo, com `MOB2_MEASURE=1`: `BUILD SUCCESSFUL in 5m 51s`, 820 testes em 132 classes, 0 falhas, 0 erros, 14 pulados (opt-in). A árvore tinha as edições das outras trilhas.
- Goldens idênticos, dentro da mesma execução:
  - `RulesetDigestRegressionTest`: 2/2;
  - `J4DigestGoldenTest`: 3/3;
  - `VolteriaDigestGoldenTest`: 1/1;
  - `JourneyDigestGoldenTest`: 4/4;
  - `BehaviorDigestGoldenTest`: 3/3;
  - `BotUtilityDigestGoldenTest` (bridge-8): 2/2;
  - `UtilityBreakTest` (bridge-9): 9/9;
  - `DecisionProbeTest.lockedBaselineOnFixedSeeds` (linha travada da bridge-8 e da bridge-9): passou.
- `UtilityAnnounceTest`, 6/6:
  - **determinismo**: duas execuções e ida e volta em JSON dão o mesmo anúncio. Ele tem no máximo 2 sinais, sem repetição, todos de `availableIn`, na ordem de prioridade e sem "Quebrar". Foram 164 pontos, todos com sinal;
  - **informação permitida**: o anúncio não muda com outro RNG, outra ordem do monte, nomes ocultos trocados na mão do parceiro, ou planos preenchidos (sinais, pedido e ações secretas do humano);
  - **o plano carrega o anúncio**: com o parceiro calado, o bot cumpre 164 de 164;
  - **anúncio vazio é a bridge-9**: mesmas ações e mesmos planos avaliados; bridge-8 e bridge-9 nunca têm a camada;
  - **seletor e fachada**: `BotPolicies.plan(UTILITY_10)` é igual a `planHonoring(announce)`, também depois que o humano planejou; bot Caído não anuncia;
  - **limpeza do anúncio guardado**: sinais repetidos, fora do ruleset ou acima de 2 são descartados.
  - (R4-2, §8) **cumprido e descumprido**: `announcementOutcomeTellsKeptAndBrokenSignals`. Com ele a classe passa a ter 7 testes.
- `AnnounceFirstHarnessTest.botKeepsWhatItAnnouncedOnFixedSeeds`, que sempre roda: `nov`+bot no J.4, caravana e Kael, os dois lados, sementes 1–4. Houve anúncio em 103 turnos; o bot cumpriu 103 no plano e 99 na resolução (critério ≥ 80%).
- `AnnounceFirstHarnessTest.optInMeasure`, com 300 sementes de luta e 200 de sonda: 48 s de lutas e cerca de 30 s de sonda.
- `DerivedProfilesTest.orderCoopEgoNovOnJ4`: passou (20,4% < 24,2% < 40,3%). `optInBattery` rodou com `BE3_MEASURE=1` e 300 sementes.

## 7. Riscos e pendências

1. **Anúncio cumprido no plano, descumprido na resolução.** Com `nov`, 7,2% dos turnos com anúncio terminam assim. O "Supremo pronto" é o pior caso: só 79–81% se cumprem. Causas possíveis: o alvo morre antes, a luta acaba antes do slot ou a carta muda na mão. Para o jogador, isso é um anúncio quebrado. A MOB-2 já avisava que "um anúncio descumprido frustra mais do que o silêncio". O chip precisa dizer "pretende", não "vai".
2. **"Ponte" é ambíguo** (enviar ou receber?). Com o `coop`, que reage ao sinal, a Ponte anunciada se cumpre em 19% dos casos, porque os dois enviam. O cumprimento no plano cai para ~84% porque os sinais e o pedido do humano mudam a coordenação do bot (Ponte, Supremo, promoção). Essa coordenação é uma regra e vem antes do anúncio, de propósito. No app, convém que o chip diga "vou enviar a Ponte", ou que o bot não anuncie "Ponte". Isso é decisão de UX ou do autor.
3. Ordem da classe: o anúncio vem antes da quebra chamada pelo humano. Se o autor preferir o contrário na J.5, a mudança é de uma linha em `selectionClass` e `rankComparator`, só na bridge-10.
4. Custo: na bridge-10, o planejamento faz duas buscas por turno (anúncio e plano), o que dá cerca de 2× o tempo da bridge-9. Não foi medido em aparelho.
5. O bot nunca anuncia "Quebrar". O pedido da DQ-4 ("só no Chamado, com bridge-10") fica para a trilha J.5, depois da AUT-2.
6. A régua é relativa ao bot (limitação 1 da sonda). Veja a ressalva da §4.

## 8. Correções R4

### R4-2: o core diz se o anúncio foi cumprido

O plano da `bridge-10` continua carregando em `pings` o anúncio inteiro, que é o que o humano viu e o que a telemetria grava. Agora o resultado do planejamento também diz quais sinais o plano mantém e quais descumpre. Não há campo novo no save, no fio nem em `HeroTurnPlan`. As outras políticas não mudam: o campo novo é `null` nelas, e os goldens e o `BotUtilityDigest` ficam idênticos.

API exata (pacotes `br.com.ressonancia.core.bot` e `br.com.ressonancia.core.bot.utility`):

```kotlin
// bot/utility/AnnouncementOutcome.kt (novo)
data class AnnouncementOutcome(
    val announced: List<PingType>, // o anúncio (igual a plan.pings)
    val kept: List<PingType>,      // sinais que o plano mantém, na ordem do anúncio
    val broken: List<PingType>     // sinais que o plano descumpre ("mudou de plano"), na ordem do anúncio
) {
    val isKept: Boolean            // broken.isEmpty(); true também quando nada foi anunciado
    companion object { val NONE: AnnouncementOutcome } // bot Caído
}

// bot/BotPolicies.kt
data class BotPlanOutcome(
    val plan: HeroTurnPlan,
    val traces: List<BotDecisionTrace>,
    val announcement: AnnouncementOutcome? = null // só UTILITY_10; null nas outras políticas
) {
    val announcementKept: Boolean?                // announcement?.isKept: null fora da UTILITY_10
}

// bot/utility/UtilityBotPlanner.kt
data class Result(..., val evaluated: List<PlanSummary>, val announcement: AnnouncementOutcome? = null)
// preenchido em planDetailed(variant = BRIDGE_10) e em planHonoring(...); null na BRIDGE_8 e na BRIDGE_9
```

Uso no app (trilha E): `val out = BotPolicies.planWithTrace(BotPolicyId.UTILITY_10, state, bot)`. Se `out.announcementKept == false`, o chip mostra "mudou de plano" e pode listar `out.announcement!!.broken`. Os nomes vêm de `PingType.displayName`.

A leitura usa `UtilityCoordination.keptSignals` sobre as ações escolhidas, a mesma que monta o anúncio e que a busca usa: `broken.size` é igual a `PlanSummary.announcementMissing` do plano escolhido. O resultado diz o que o **plano** cumpre. O que acontece na resolução (risco 1 da §7) continua fora dele.

Teste novo: `UtilityAnnounceTest.announcementOutcomeTellsKeptAndBrokenSignals`.

- **Cumprido**: com o parceiro calado, 80 de 80 planos cumprem o anúncio (`announcementKept == true`, `broken` vazio).
- **Descumprido com humano que sinaliza**: o humano manda "Supremo pronto" e "Ponte" e pede promoção. Em 13 de 80 turnos (16%), o plano descumpre parte do anúncio, e `plan.pings` continua igual ao anúncio.
- **Descumprido determinístico**: `planHonoring` com o anúncio "Supremo pronto" num plano sem Supremo dá `broken == [ULTIMATE_READY]` e `isKept == false`.
- **Coerência**: `kept` e `broken` particionam o anúncio, e `broken.size` bate com `announcementMissing`.
- **Outras políticas**: `BRIDGE_7`, `UTILITY_8`, `UTILITY_9` e `BRIDGE_9` dão `announcement == null`. Um bot Caído dá `NONE`.

Verificação de 20/12/2026: o `:core:test` completo passou com `BUILD SUCCESSFUL in 6m 14s`. Foram 822 testes em 132 classes, com 0 falhas, 0 erros e 15 pulados (opt-in). Os goldens ficaram idênticos: `RulesetDigestRegression` 2/2, `J4Digest` 3/3, `VolteriaDigest` 1/1, `JourneyDigest` 4/4, `BehaviorDigest` 3/3 e `BotUtilityDigest` 2/2. Nada foi verificado em aparelho.

# Rodada 3 · Revisão R4 · Trilhas B1 (MOB-2 e BE-3) e B2 (UX-4, BE-6 e BE-4)

20/12/2026 · Revisor do time de gameplay · Base `071e221`, mudanças sem commit. Li `B1-bot-bridge-10.md` e `B2-core-resumo-molde-bancada.md`, conferi o código, rodei os testes e reproduzi as medições opt-in. Os arquivos de app ficaram fora (a R3 já os revisou e a ligação da UX-4 e do chip começa em paralelo). Só olhei a API que o app vai usar.

## Veredito

| Trilha | Item | Veredito |
|---|---|---|
| B1 | **MOB-2**: política `bridge-10-anuncia` atrás da chave | **APROVADO como política de debug.** O critério de Vida perdida **falha** por pouco e a régua não mostra ganho, então não pode virar padrão (AUT-3, §4). Antes da partida com pessoas: R4-2 (média). |
| B1 | Invariantes do bot (bridge-7/8/9, V4–V7, `SOLO_DEFAULT`, informação, dano, catálogo) | **APROVADO** (§2) |
| B1 | **BE-3**: perfis derivados | **APROVADO PARCIAL.** A ordem no J.4 vale (com folga fina). A parte "aprendem a quebra no J.5" não foi cumprida e fica com a DQ-4. Baixas R4-4 e R4-9. |
| B2 | **UX-4**: `TurnSummary` | **APROVADO** (baixa R4-6) |
| B2 | **BE-6**: molde + `heroesStanding` | **APROVADO** (baixas R4-7 e R4-8) |
| B2 | **BE-4**: `ExperimentRunner` | **APROVADO COM CORREÇÃO**: R4-1 (média) |

Não há achado alto. As médias R4-1 e R4-2 são obrigatórias. A R4-1 entra antes do commit do Lote 2. A R4-2 é condição para ligar o chip numa partida com pessoas e pode ir junto com a trilha de ligação. As baixas podem ir para o fechamento ou para o próximo lote.

## 1. Testes que rodei

Com a trava compartilhada, às 20:00 de 20/12/2026, sobre a árvore inteira do Lote 2 (A1 com a R-1 aplicada, A2, C, B1 e B2):

- `:core:test --rerun`: **821 testes em 132 classes, 0 falhas, 0 erros, 15 ignorados (opt-in).** B1 e B2 relataram 820. O teste a mais é do `SpecialMitigationPctTest` (4 hoje), que veio com a correção R-1 da A1.
  - Goldens verdes, com a resolução do golpe já usando `EnemyRules.specialMitigationPct`: `RulesetDigestRegressionTest` 2, `J4DigestGoldenTest` 3, `VolteriaDigestGoldenTest` 1, `JourneyDigestGoldenTest` 4, `BehaviorDigestGoldenTest` 3, `BotUtilityDigestGoldenTest` (bridge-8) 2, `UtilityBreakTest` (bridge-9) 9, `PlanPreviewGoldenTest` 2, `DecisionProbeTest` (linha travada) 1 + 2 opt-in.
  - Testes novos: `UtilityAnnounceTest` 6/6, `AnnounceFirstHarnessTest` 1 + 1 opt-in, `DerivedProfilesTest` 1 + 1 opt-in, `TurnSummaryTest` 6/6, `J5CandidateRulesetTest` 6/6, `T3Cand4CandidateRulesetTest` 6/6, `ExperimentRunnerTest` 3 + 2 opt-in.
- `:server:test`: **51 testes em 8 classes, 0 falhas.** Inclui os 6 do `RulesetRoomsTest`, o caminho HTTP que a B2 não rodou.
- Opt-in, no mesmo checkout: `MOB2_MEASURE=1` (`AnnounceFirstHarnessTest.optInMeasure`) e `EXPERIMENT_R1=1` (`ExperimentRunnerTest.optInReproduceR1`). Levaram 2 min 34 s no total. Os dois relatórios saíram iguais aos das trilhas (§6) e foram apagados da pasta de build.
- Nada em aparelho e nada instrumentado.

## 2. Invariantes conferidos

| Critério | Resultado | Onde |
|---|---|---|
| bridge-7 e V4–V7 inalterados | **OK.** Fora `BotPolicies.kt`, `UtilityBotPlanner.kt` e `UtilityCoordination.kt`, nenhum arquivo de `core/bot` mudou. `BotPlanner` (bridge-7, V4–V7) e `BotUtilityCatalogue` estão como no HEAD. | `git diff --stat` |
| bridge-8 e bridge-9 byte a byte | **OK.** O campo novo `announcementMissing` vale 0 fora da bridge-10 (`missingOf` devolve 0 com anúncio vazio). O comparador e a classe ganham um `0 vs 0`. `pings` só muda no ramo `variant.announces`. Os goldens das duas políticas e a linha travada da sonda passam, e `UtilityAnnounceTest` prova que a busca com anúncio vazio é igual à da bridge-9, plano a plano. | `UtilityBotPlanner.kt:705-731`, `:848` |
| `SOLO_DEFAULT` e `soloDefaultFor` intactos | **OK.** `soloPolicyFor(config, false)` devolve `soloDefaultFor`. O app ainda usa só `soloDefaultFor` (`RessonanciaViewModel.kt:1772`, `:1844` e `:2202`). | `BotPolicies.kt:51-59` |
| Anúncio só com informação permitida | **OK.** `announceWithWeights` zera os dois planos e usa `root.publicPartnerStateFor(bot)` do estado zerado, então o sinal, o pedido e as ações do humano não entram. O teste troca RNG, a ordem do monte, os nomes ocultos da mão do parceiro e os dois planos, nos 164 pontos. | `UtilityBotPlanner.kt:126-131` |
| Determinismo | **OK.** É a mesma busca, sem RNG. O anúncio é igual em duas execuções, depois de ida e volta em JSON e depois de o humano planejar (`planWithTrace` = `planHonoring(announce)`). | `UtilityAnnounceTest` |
| Uma regra de dano | **OK.** O anúncio vem da busca que já simula pelo `GameEngine`. `keptSignals` só classifica a jogada (`ops`, `roleOf`, `controls`) e não calcula dano. | `UtilityCoordination.kt:353-373` |
| Números em catálogo | **OK.** Até 2 sinais por `BotUtilityCatalogue.MAX_PINGS`, ordem por `PING_PRIORITY`. Os números da BE-3 (`SLIP_CHOICES`, ruído 10% e pesos EGO) ficam em `src/test`, como pede a BE-3. | `UtilityBotPlanner.kt:272-276` |
| Pureza e não serialização do `TurnSummary` | **OK.** Não está em `TurnResolutionResult`, no save nem no fio. `GameEngine.kt` e `EventsAndResults.kt` não mudaram. Sem RNG próprio. O teste prova que o estado e o resultado serializado não mudam. | `TurnSummary.kt:48-136` |
| Conflito com a R-1 da A1 | **OK.** `EnemyRules.kt:735-738` usa `specialMitigationPct(intention, points, config)`, que é a mesma conta de antes com `coerceAtLeast(0)`. `TurnPlaybackBuilder.kt:520` passou a limitar o texto ao teto, e só muda se os pontos passarem do teto, o que a resolução já impede. Os 18 goldens e os 6 digests da prévia ficaram iguais. A B2 não toca nessa conta. | |

### Técnica do `TurnSummary`: rodar `resolveHeroActions` numa cópia e exigir prefixo exato

**É segura.** `resolveTurn` chama `resolveHeroActions(state, planRhen, planIlsa, events, config)` como primeira coisa (`GameEngine.kt:861`) e grava `presentationStartState = state.copy(planRhen, planIlsa)` (`:909`). `resolveHeroActions` começa sobrescrevendo os dois planos (`:925-932`), então a entrada é a mesma. O estado é imutável, com o RNG em data class, e a função é determinística, então o prefixo bate sempre que a configuração for a mesma. O app chama `resolveTurn` sem `config` (`RessonanciaViewModel.kt:462` e `:1868`), igual ao padrão de `of(result)`. A comparação de prefixo serve de guarda: se algo divergir, a faixa some, mas a soma nunca sai errada. Custo: uma fase de heróis a mais por turno, desprezível na tela.

**Quando devolve `null`:**
- sem `presentationStartState` (saves antigos e "Turno já confirmado", com `events` vazio);
- na continuação do descarte de excesso (`presentationStartState = state` fora de `PLANNING`, `:1046`);
- quando o prefixo diverge.

O "config diferente" só vira `null` se mudar a fase dos heróis (R4-6).

**Remoto:** fica oculto, porque o cliente remoto não recebe `TurnResolutionResult` (`RemoteTurnSummary` não traz eventos). O padrão `remote?.data?.x ?: motor` sem dado remoto esconde a faixa. Está correto.

**"Evitado":** entra só quem cai antes de agir ou tem a intenção cancelada (`fallsBeforeActing || intentionCancelledByPlan`). O Especial quebrado só fica enfraquecido e não aparece (`AvoidedBlowReason.BROKEN` documenta isso). Postura e Guarda ficam fora, e a Guarda tem soma própria. `heroHpLost` lê `DamageDealtToHero`, que sempre tem `sourceEnemyId`, então é Vida perdida para os inimigos.

**Desvio do pedido da UX-4:** `06-ux-ui.md:39` pedia o dano evitado "em `TurnResolutionResult`". A B2 o calcula numa função do motor sem serializar. **Aprovo.** O parecer da R1 só exige que ele "saia do motor", e a função evita mudar o save e o protocolo.

## 3. Achados

### Média (obrigatórios)

- **R4-1 · BE-4: a reprodução da r1 não é uma prova, porque o teste não falha e casa a linha com o arquivo inteiro.**
  - **Onde:** `ExperimentRunnerTest.kt:117` (`val same = mine.count { it.third in r1 }`) e o comentário da `:110` ("falha só por erro de execução").
  - **O problema:**
    - O "48 de 48" existe só num relatório da pasta de build, que a própria B2 apagou. Se a bancada divergir da r1, o opt-in continua verde.
    - A linha é procurada no arquivo inteiro, não na seção da luta (`### $k:`). Uma linha de outra luta com os mesmos números contaria como igual.
  - **Correção pedida:**
    - Casar a linha dentro da seção, como o próprio teste já faz para o relatório: `val section = r1.dropWhile { !it.startsWith("### $k:") }.drop(1).takeWhile { !it.startsWith("### ") && !it.startsWith("## ") }` e `line in section`.
    - Depois de gravar o relatório, `assertEquals("linhas da r1", mine.size, same)`.
    - Corrigir a KDoc da `:110`.
  - Conferi que hoje dá 48/48 (§6), então a correção não muda o resultado.

- **R4-2 · MOB-2: o plano da bridge-10 mantém o anúncio mesmo quando o bot o descumpre, e o app não tem como saber.**
  - **Onde:** `UtilityBotPlanner.kt:848` (`pings = if (variant.announces) announcement else ...`) e `BotPlanOutcome` (`BotPolicies.kt:44`), que não expõe `announcementMissing`.
  - **O problema:**
    - A coordenação vem antes da promessa (`selectionClass`, `:729`). Com um humano que sinaliza, o bot descumpre no plano em cerca de 16% dos turnos (`coop`+bot: 83–86% de cumprimento). Ainda assim o plano confirmado continua exibindo os sinais anunciados.
    - O chip diria "Ponte → você" quando o bot já decidiu receber. É o risco que a própria MOB-2 registra ("um anúncio descumprido frustra mais do que o silêncio") e que a partida com pessoas vai expor, porque pessoas sinalizam.
  - **Correção pedida (core, pequena):**
    - Expor o cumprimento no resultado, por exemplo `BotPlanOutcome(plan, traces, announcementKept: Boolean? = null)`, preenchido na bridge-10 com `chosen.announcementMissing == 0`, ou uma função pura `BotPolicies.keptAnnouncement(state, plan): List<PingType>` que use `UtilityCoordination.keptSignals`.
    - `pings` do plano continua igual, porque é o que o humano viu e é o que a telemetria grava.
    - A trilha de ligação usa esse dado para trocar o chip por "mudou de plano" (ou retirar o sinal descumprido) ao confirmar.
    - Teste: com o humano sinalizando a Ponte num estado em que a coordenação manda receber, o campo vem falso.
  - Não bloqueia a aprovação da B1 como política de debug. É **condição para ligar o chip na partida com pessoas**.

### Baixa

- **R4-3 · "Ponte" com `coop` em 19%: a maior parte é artefato do perfil, mas o risco humano é real.**
  - Em `PlayerProfiles.kt:212-223`, enquanto o plano do parceiro não está confirmado (o caso do anúncio), o `coop` ignora o sinal "Ponte" do parceiro e decide pela mão. Ele envia junto e manda o próprio sinal. A coordenação do bot responde a esse sinal antes da promessa.
  - Uma pessoa que lê "Ponte → você" (`CoopSignals.kt:106`, já na trilha de ligação) tende a receber. Então o número subestima o cumprimento com pessoas.
  - O risco que sobra é a pessoa também sinalizar a Ponte, e a R4-2 cobre esse caso. Não peço que se tire "Ponte" do anúncio. Peço manter "Ponte → você" e "enviar uma Ponte para você" e observar na sessão.
  - A dica genérica "Deixe uma Ponte na borda para receber." (`CoopSignals.kt:28`) não pode aparecer junto do chip do bot.

- **R4-4 · Comentário errado nos pesos do `ego-u`.**
  - **Onde:** `PlayerProfiles.kt:98-101` diz "(c) pela metade" e não cita (b). O código zera (e'), (h) e `TARGET_PRIORITY` (b) e divide (c) por 4, como diz o relatório da B1.
  - **Correção:** "Sem apoio ao parceiro (e'), Sincronia (h) nem prioridade de alvo (b), e a proteção da dupla (c) a ¼".

- **R4-5 · J.5: a promessa vem antes do "Quebrar" chamado pelo humano.**
  - **Onde:** `UtilityBotPlanner.kt:710` e `:729`.
  - Só o `coop` chama a Quebra (`PlayerProfiles.kt:187`). Na caravana da J.5, `coop(R)+bot(I)` piora **+2,2 pp [1,3; 3,1]**, o pior Δ da bateria, que a tabela de critérios da B1 não mostra porque o critério é `nov`. Isso é coerente com o bot preferindo a promessa ao pedido mais recente do humano.
  - Não é obrigatório. Na trilha J.5 (DQ-4, depois da AUT-2), medir a variante com `breakShortfall` antes de `announcementMissing`, só na bridge-10 (uma linha em cada comparador).
  - Até lá, fazer a partida com pessoas no J.4.

- **R4-6 · KDoc do `TurnSummary.of` promete mais do que faz.**
  - **Onde:** `TurnSummary.kt:70-72` ("null ... or a [config] other than the one the turn was resolved with").
  - Nada compara a configuração. O `null` só vem se a fase dos heróis divergir. Uma configuração que muda só números da fase inimiga dá um resumo, que continua coerente com os eventos.
  - **Correção:** reescrever para "com outra configuração, devolve null quando a fase dos heróis diverge dos eventos".

- **R4-7 · `heroesStanding` ainda não é usado na Quebra.**
  - **Onde:** `DuoBreakRules.kt:192`. Trocar `available = !state.rhen.isFallen && !state.ilsa.isFallen` por `available = allHeroesStanding(state)`. O pacote é o mesmo (`rules`), então não precisa de import.
  - `TurnSummaryTest.heroesStandingFollowsHeroEntries` já prova a equivalência, e `UtilityBreakTest` e os goldens da J.5 devem ficar iguais.
  - Fica para o commit da J.5 ou para o fechamento, porque `DuoBreakRules.kt` não é da B2.

- **R4-8 · `CandidateRulesetTemplate`: dois testes fracos.**
  - `oldGoldensKeepTheirFirstSeeds` (`:94-105`) não depende da candidata. Roda igual em cada subclasse e só repete uma amostra dos goldens globais. Aceito como fumaça, com a KDoc honesta. Se o número de candidatas crescer, mover para um teste único.
  - `newEnemiesAreRefusedOutsideTheCandidate` (`:157-158`) aceita qualquer exceção (`runCatching { ... }.isFailure`). Basta conferir a mensagem ou o tipo (`IllegalArgumentException`).

- **R4-9 · As classes de plano da sonda e da BE-3 não contam `announcementMissing`.**
  - **Onde:** `DecisionProbe.kt:171` e `DerivedProfiles.kt` (`cls`).
  - Hoje isso é inofensivo, porque as duas só usam bridge-8 e bridge-9, onde o campo vale 0. Se alguém sondar com a bridge-10, os planos que descumprem a promessa entram na mesma classe.
  - **Correção:** incluir o campo nas duas listas. A linha travada não muda, porque o campo é 0 nelas.

- **R4-10 · O anúncio quase não informa.**
  - O bot anuncia em 99,7–100% dos turnos. "Atacar" é 58% dos sinais, e em 54 dos 164 pontos do teste o anúncio é só "Atacar". Isso pode virar ruído na tela.
  - Não é defeito da B1, que fez o que a MOB-2 pede. Na sessão com pessoas, perguntar também se o chip foi lido.
  - Uma variante futura que anuncie só Supremo, Congelar, Ponte e Defender é decisão de design.

## 4. MOB-2: números, ressalva e recomendação para a AUT-3

**Os números conferem** (reproduzi a bateria, §6). Critério de Vida perdida na caravana: nov+bot no J.4, +0,1 pp [−0,3; 0,6] e +0,4 pp [0,0; 0,8]; no J.5, +0,6 pp [−0,2; 1,3] e +1,1 pp [0,4; 1,8]. **O critério falha**, por margem pequena. Nenhuma derrota mudou. O cumprimento no plano com `nov` fica em 100% (36.152 turnos) e passa no ≥ 80%. A régua não mostra ganho:

| Métrica | J.4 | Caravana J.5 |
|---|---|---|
| Decisão com troca | −0,3 pp [−0,9; 0,2] | −2,5 pp |
| Sensível (M) | −0,0 pp | −5,3 pp |
| Queda evitável | 0% | 0% |

O veredito da B1 está certo.

**A ressalva da B1 é válida, e vai além do que ela diz.**
- A utilidade só lê do parceiro "Atacar" (`UtilityBotPlanner.kt:335`, `:692` e `UtilityConsiderations.kt:45`), "Ponte" (`UtilityCoordination.kt:58`, `:234` e `:279`), "Supremo pronto" (`:192` e `:205`) e "Quebrar" (`UtilityBotPlanner.kt:334`).
- A sonda avalia cada jogada com o parceiro passando (`D-sonda-de-decisoes.md` §7, item 1).
- "Congelar" e "Defender" (cerca de 29% dos anúncios) são invisíveis para a régua.
- O braço de Vida perdida também não pode mostrar ganho. O `nov` não lê sinal nenhum, e o `coop` só lê "Ponte", "Supremo pronto" e o próprio "Quebrar" (`PlayerProfiles.kt:209` e `:383`). Logo, o `nov`+bot mede **só o custo** de prometer.
- **A simulação mede o custo, que é pequeno (≤ 1,1 pp com `nov`), e não consegue medir o benefício.** Ela não reprova a ideia, mas também não dá base para torná-la padrão.

**Recomendação para a AUT-3:**
1. **Não tornar a `bridge-10` padrão agora.** `SOLO_DEFAULT` e `soloDefaultFor` ficam como estão. A política continua atrás da chave de debug.
2. **Ligar o chip em debug para a partida com pessoas: sim**, sob quatro condições:
   - **(a)** a R4-2 feita, para que um anúncio descumprido apareça como "mudou de plano";
   - **(b)** chip com "pretende" e "Ponte → você";
   - **(c)** só no J.4 (sem Quebra), por causa da R4-5;
   - **(d)** `botPolicyVersion` na exportação para separar as sessões. Se der, a mesma pessoa joga uma luta com a chave e outra sem, em ordem alternada.
   - Perguntas: "o parceiro parecia jogar com você?" (a da MOB-2), "você mudou a sua jogada por causa do anúncio?" e "o anúncio foi cumprido?".
3. **O padrão se decide depois dessa sessão.** Só vale investir na sonda que simula o efeito público do parceiro (trabalho novo de BE) se a sessão com pessoas der um resultado inconclusivo.

## 5. BE-3: perfis derivados

- **Ao lado, sem mexer no que existe: OK.** O enum `Profile` não mudou e `DecisionProbe.kt` só ganhou `probeSeat`. Os novos perfis não entram em golden nem em medição travada. Os goldens e a linha travada passaram.
- **J.4 (`coop-u` < `ego-u` < `nov` em Vida perdida): cumprido, com folga fina.**
  - Com 12 sementes, 20,4% < 24,2% < 40,3% (reproduzi).
  - Com 300 sementes, a folga entre `coop-u` e `ego-u` é de 1,7 pp, e o `ego-u` vence em Kael.
  - O teste é determinístico e não oscila. Mas a ordem é frágil a qualquer mudança de peso, e o próximo ajuste de pesos deve refazer a bateria de 300.
- **J.5 ("aprendem a quebra sem código de perfil"): não cumprido.**
  - A causa está bem diagnosticada: a utilidade nunca envia "Quebrar", e só o segundo a planejar persegue o golpe carregado.
  - **A ordem só no J.4 é aceitável para este lote**, porque a parte da J.5 depende da DQ-4 (bot que emite "Quebrar"), que depende da AUT-2. Registrar a BE-3 como parcial no ROADMAP, com essa pendência.
- **Risco "competentes demais": confirmado** (`coop-u` 19,0% × `coop` heurístico 40,9%). Os derivados ainda não substituem os heurísticos como substitutos de pessoas no portão (DQ-2). Calibrar o ruído depende de dado humano.

## 6. Afirmações dos relatórios que conferi

| Afirmação | Resultado |
|---|---|
| `:core:test` 820 testes em 132 classes, 0 falhas (B1 e B2) | **Certa para a árvore delas.** Hoje são 821, por causa do teste da R-1 da A1. Reproduzi com `--rerun`. |
| Goldens e linha travada da sonda idênticos (B1 e B2) | **Certa** (§1). |
| Teste curto do harness: anúncio em 103 turnos, 103 cumpridos no plano e 99 na resolução (B1) | **Certa.** Saída idêntica na minha execução. |
| `UtilityAnnounceTest`: 164 pontos, todos com sinal, 164/164 cumpridos com o parceiro calado (B1) | **Certa.** |
| Bateria MOB-2 (300/200 sementes): tabela de critérios, sinais (Ponte 19,1% com `coop`) e régua (B1) | **Certa.** O relatório que regenerei bate número a número com §3.1 a §3.3. Faltava na tabela de critérios o `coop(R)+bot(I)` na caravana da J.5: +2,2 pp (R4-5). |
| "O bot cumpre 84% com `coop`" (B1 §4) | **Certa no plano** (83–86%). **Na resolução, 72–82% por luta**, abaixo de 80% em várias. |
| BE-3: 20,4% < 24,2% < 40,3% (B1) | **Certa.** |
| "Não houve número novo no catálogo, em save, no fio ou no app" (B1) | **Certa.** O diff de `core/src/main` da B1 está só em `core/bot`. |
| "`ego-u`: (e') = (h) = (b) = 0 e (c) ÷ 4" (B1) | **Certa no código**, mas o comentário diverge (R4-4). |
| Molde: o servidor recusa pelas mesmas portas (`RoomService.kt:150`, `:176` e `:577-581`) | **Certa.** Conferi as três linhas (`isSupported` e `rulesetFor`). E `:server:test` passou: 51/51. |
| `J5CandidateRulesetTest` e `T3Cand4CandidateRulesetTest` 6/6 (B2) | **Certa.** |
| `TurnSummaryTest`: J.4 com 400 turnos e J.5 com 300 sementes, 0 divergências (B2) | **Certa** (6/6 verdes). O teste conta resumo nulo como divergência. |
| Bancada igual ao `DuoBreakMeasure` nas sementes 1–2 (192 lutas) e à `probeFight` (B2) | **Certa** (`ExperimentRunnerTest` 3/3). |
| Opt-in `EXPERIMENT_R1=1`: 48/48 linhas iguais à r1 (B2) | **Certa.** Na minha execução, 48 de 48 em 69,4 s. Mas o teste não falha se divergir (R4-1). |
| `heroesStanding` não usado em `DuoBreakRules.kt` (B2) | **Certa** (`:192`; R4-7). |
| Os 6 itens do molde provam o que dizem (B2) | **Certa**, com as ressalvas da R4-8: o item 3 é uma amostra global e o item 6 aceita qualquer exceção. |

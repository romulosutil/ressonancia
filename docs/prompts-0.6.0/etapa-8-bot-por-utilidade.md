# Etapa 8 da 0.6.0 — Bot escolhendo carta por utilidade (`UtilityBotPlanner`, `bridge-8-utilidade`)

Você vai trabalhar no repositório `C:\Users\sutil\dev\Pessoal\rpg-coop`, um jogo de cartas cooperativo para Android em Kotlin e Compose. O motor puro fica em `android/core` (sem Android), o app em `android/app` e o servidor em `android/server`. Responda e comente em português. Os identificadores de código ficam em inglês, como no código atual.

> **Ordem das etapas.** As Etapas 0–7 deixaram prontos:
> - a coleção v2 e a economia por descoberta;
> - Voltéria jogável, com as 13 técnicas emprestadas;
> - a loja como catálogo de `Sku`;
> - o Narrador offline, com registro de cada decisão.
>
> O bot de hoje (`BotPlanner`, `bridge-7-elo-janela`) decide por **prioridades fixas** e cita cartas **por ID**. As cartas de Voltéria entraram "pelo ramo do `alternativeTo`" (B5.16), sem versão nova da política. Por isso ele joga mal as cartas cujo valor não é dano imediato (P11).
>
> Esta etapa cria uma **política nova**, `bridge-8-utilidade`. Ela escolhe a carta, o alvo e a defesa pela **utilidade do estado simulado no próprio motor**, e não por ramo de carta. A política nova passa a ser a do solo no app. A política de hoje fica **congelada e intacta**, ao lado dela. **Nenhuma regra de jogo, número de carta, recompensa ou semente muda.** A paridade de sidegrade de Voltéria é da Etapa 9. O estado e as pendências estão em `docs/ROADMAP.md`.

## Objetivo

1. **`UtilityBotPlanner` no core** (`core/bot/utility/`). Ele planeja o turno do bot com:
   - a mesma camada de coordenação de hoje (receber a Ponte, movimento grátis, janela do Supremo, Elo público e em janela, envio da Ponte, sinais e `PromotionRequest`);
   - a **escolha das ações pagas por utilidade**. Cada plano candidato é simulado no motor até o fim do turno, incluindo a fase dos inimigos e a detonação dos golpes adiados. O estado resultante é pontuado por **considerações de 0 a 1** com **histerese**.
2. **Defesa e papéis generalizados por ops.** A nova política não tem nenhuma lista de `CardAbilityId` nem `otherEraBranchOf`. Uma carta nova com ops conhecidas é jogada sem ramo próprio no bot (arquitetura §6, item 6; cartas-mundos §4.4).
3. **`BotUtilityCatalogue`** (core/content): pesos, curvas, limiares, largura do feixe e teto de simulações. Nenhum literal no planejador.
4. **`bridge-7-elo-janela` congelado:** o `BotPlanner` de hoje continua no código, com o mesmo comportamento, e prende todos os goldens existentes.
5. **Fechar a P11** com um teste de cenário por item e uma métrica medida por item.
6. **Medição** bot contra bot e novato com bot, comparando bridge-7 com bridge-8, e **goldens novos** da política nova.
7. **App:** o solo passa a usar `bridge-8-utilidade`. A telemetria e o relatório registram a versão e um rastro curto de cada decisão. APK `0.6.0-dev.8` (versionCode 43), compilado e não publicado em `entregas/`.

## Leia antes de mexer

- `AGENTS.md`: determinismo, efeito confirmado uma vez só, motor separado da UI, "não implemente outra regra de dano na prévia ou no bot", números só no catálogo e a seção "Roadmap e mapa". Leia também `docs/ROADMAP.md`, em especial a P11 e a correção de 04/11 sobre o Elo do bot.
- `game_design_document.md`:
  - §11 inteiro, sobre o bot do APK: informação permitida, plano numa cópia do estado, "bot e prévia invocam os mesmos comandos de domínio", ordem de prioridades vigente e `botPolicyVersion`;
  - §4, sobre o solo e a visão pública do parceiro;
  - §6.4–§6.6, sobre alvo, Ponte e Promoção;
  - §7.1, sobre a ordem de resolução e a Iniciativa.
- `INICIO_DESENVOLVIMENTO_ANDROID.md`, linhas 13–19 (histórico bridge-4 a bridge-7: "planos confirmados não são replanejados"), 90, 128 e 184–186.
- `docs/etapa-cartas-0.6-arquitetura.md`, §2 ("o bot cita cartas por ID") e §6, item 6.
- `docs/cartas-mundos-0.6.md`, §4.4 ("nenhuma [op] tem ramo próprio no bot") e §7.1 (métrica "uso real da carta pelo bot"; "a Sincronia não pode tornar obrigatório o 'sempre o mesmo alvo'").
- `docs/prompts-0.6.0/etapa-5-cartas-de-volteria.md`: B5.3 a B5.7 (regras finas da Sincronia, do golpe adiado, da Gaiola, da Postura repetida e da Guarda do Fio), B5.9 (empréstimo do bot) e B5.16 (bot mínimo).
- `entregas/evidencias-0.6.0/etapa-5-relatorio.md`, §7 (jogadas por carta em 200 lutas) e §11 (limites do bot).
- `docs/bot-*-0.1.2x.md` e os `estudo-*-promocoes-0.1.2x.md`, que justificam a coordenação atual. Não a desfaça sem medir.

### Pontos de encaixe (mapeados em 04/11/2026; confira as linhas, elas podem ter andado)

Prefixos:
- `core/` = `android/core/src/main/kotlin/br/com/ressonancia/core/`
- `test/` = `android/core/src/test/kotlin/br/com/ressonancia/core/`
- `app/` = `android/app/src/main/kotlin/br/com/ressonancia/prototype/`

**Bot de hoje (core)**
- `core/bot/BotPlanner.kt` (1124 linhas, `object`):
  - `POLICY_VERSION = "bridge-7-elo-janela"` (:19); `plan` (:28-187). Os planos secretos são apagados na cópia (:40-43).
  - Receber a Ponte (:45-63, `bridgeSparkCanBenefit` :189-192); `chooseBestMergeMove` (:225-314).
  - Laço fixo de 3 ações (`for (slotIdx in 0..2)`, :87, sem ler `config.paidActionsPerTurn`); reserva da Ponte em trânsito (:92-101).
  - `choosePaidActionForSlot` (:323-604):
    - Elo antecipado (:342-351);
    - Supremo (:358-377, alvo de **maior** Vida, `hp*5 <= maxHp`);
    - evitar queda (`chooseDefenseAgainstKnockdown` :694-727);
    - Elo (`chooseEloAction` :865-995);
    - Prisão (:401-446, `controlTarget` por maior dano intencionado);
    - ramo Prisão de Voltéria (`choosePrisaoBranchTechnique` :806-831);
    - Runa (`chooseRunaAction` :767-798, `hp*2 >= maxHp`);
    - Fio (`choosePartnerPreparationTechnique` :837-863);
    - envio da Ponte (:483-511);
    - dano **só no inimigo de menor Vida** (:513-565);
    - Sentença de reserva, 7b (:567-589);
    - defesa de recurso (`chooseDefenseForPositiveHpLossReduction` :729-760).
  - `evaluateEnemyIntentionsHpLoss` (:612-627); `enumerateLegalDefenseActions` (:629-692, defesa **por ID** em :640-649); `otherEraBranchOf` (:203-206); `isPromotingEloTechnique` (:212-214).
  - Descarte grátis (:149-163). Sinais (`derivePingsFromPlan` :1037-1098, `when` por ID em :1063-1085, `take(2)`). `PromotionRequest` (:1100-1123).
- `core/bot/PublicPromotionAssessment.kt` (`internal object`, 34 linhas: janela do Supremo, `possible.size > 12`).
- **Constantes próprias de hoje, fora do catálogo:** 20% (`hp*5 <= maxHp`), 50% (Runa), 3 ações, 2 sinais com ordem fixa, limite 12 e as listas por ID.

**Motor que o bot usa (core)**
- `core/rules/GameEngine.kt`:
  - `stateBeforePaidSlot` (:436-440) e `preview` (:446);
  - `previewCardHitAgainstEnemy` (:650-688; `assumeSync = false` em :661, "The bot never assumes it (B5.3)");
  - `previewDelayedStrikeAgainstEnemy` (:694-705);
  - `simulateOwnActionForBot` (:921-925, `internal`, chama `executeSingleAction(..., isPreviewSimulation = true)`; o modo de prévia pula a fusão de recepção em :1308/:1317);
  - `chooseBotExcessDiscardStack` (:1821-1827, também usado pelo `DuoPlaytestHarness`);
  - planos zerados a cada turno (:2071-2072).
- `EnemyRules.resolveEnemyActions` (sobre uma cópia), `DelayedStrikeRules`, `HandAndMergeRules.stabilizeMerges`, `EloPromotionRules`, `CardPlayTargets`, `LegacyCardCompiler.compile` e `EffectOp` (as ops).
- `core/model/CombatModels.kt:180-181`: `HeroTurnPlan.botPolicyVersion: String?`, só metadado ("Never affects action execution"). Vai pelo fio como campo opcional (`server/src/main/resources/compat/wire-schema-0.2.2.json:1495-1500`), e o servidor o zera (`RoomService.kt:313`, `:399`).
- `core/content/Journey.kt:731-735`: `JourneyBalance.botPostFightLoanPick` pega a primeira da oferta na ordem do catálogo. É chamado em `JourneyDirector.kt:1088-1091`.
- `core/content/RulesetCatalogue.kt`: cartas de Voltéria nas linhas 912-1324; `configFor`.

**Testes, goldens e harness**
- Goldens (`android/core/src/test/resources/digests/`, 13 arquivos; política de gravação em `test/playtest/GoldenDigestFiles.kt`). Os que passam pelo `BotPlanner` são:
  - `bot-5.0-T.1` (`BotAdventureDigestProbeTest`);
  - `behavior-bot-5.0-T.2` (`BehaviorDigestGoldenTest.soloBotT2BehaviourIsPinned`);
  - os 4 `journey-5.0-J.1/J.2[-provas]` (`JourneyDigestGoldenTest`, `Profile.BOT` em `PlayerProfiles.kt:45`);
  - `journey-volteria-5.0-J.2` (`VolteriaDigestGoldenTest`);
  - `narrator-decisions-5.0` (`NarratorDecisionsGoldenTest`).

  Não passam pelo `BotPlanner`: `duo-*`, `behavior-duo-*` e `card-ops-5.0`.
- Congelados em `test/`: `FrozenBotPlannerV4..V7.kt`, `FrozenPublicPromotionAssessmentV7.kt` e os planejadores de estudo (`Four/Eight/RemainingPromotionPlanner`). O V7 congelado é **anterior** aos ramos das Etapas 2 e 5, apesar de ter a mesma string da produção.
- Testes de decisão do bot de produção:
  - core: `BotBridgeStrategyTest`, `BotCoordinationTest`, `BotPublicPromotionTest`, `BotRemainingPromotionTest`, `BotWindowPromotionTest` e `VolteriaBotTest` (:153 confere `POLICY_VERSION`);
  - app: `AdventureTelemetryFlowTest:57` e os `Bot*ContinuityTest`;
  - server: `RoomServiceTest`, `PlaytestRegressionTest`, `JourneyRoomTest`, `LegacyViewCompatTest` e `playtest/PlaytestHarness`, que geram os comandos remotos com `BotPlanner.plan(...)`.
- `test/playtest/SidegradeParityHarness.kt` (opt-in `SIDEGRADE_PARITY=1`): a dupla "competente" é `bot+bot` com o `BotPlanner`.
- Probes que comparam a produção com um candidato congelado: `WindowPromotionIntegrationProbe.kt:38,67` e `RemainingPromotionIntegrationProbe.kt:39,65`.

**App**
- `app/ui/RessonanciaViewModel.kt`:
  - `BotPlanner.plan` em :1462-1470 (`confirmActiveHeroPlan`, depois que o humano confirma) e em :1529 (`passTurnWhenHumanFallenInSolo`);
  - plano do bot já confirmado no save, resolvido sem replanejar (~:368-395);
  - telemetria da versão em :389 e :1560 (`"legacy-unknown"` quando nula).
- `core/replay/TelemetryRecorder.kt:63,136` e `core/replay/PlaytestReport.kt:39`.

**(Revisão GD 04/11) Fatos conferidos no código, que mudam regras abaixo:**
- **Os sinais não têm alvo.** `PingType` (`core/model/IdsAndEnums.kt:110-117`) é só o tipo, e `PartnerPublicState` (`core/model/CombatModels.kt:107-121`) traz `pings: List<PingType>` e `promotionRequest`. O parceiro não tem "intenção pública" com inimigo: só sinais sem alvo e o pedido de promoção (`CombatModels.kt:123-127`, ação 1–3 e IDs de cartas do Rhen). A Sincronia "na intenção do parceiro" da B8.4 original nunca seria verdadeira (ver B8.4 revista).
- **Nenhum bot lê o pedido de promoção do parceiro.** O único leitor de `promotionRequest` no core é a validação (`GameEngine.kt:425`). Com o humano em Ilsa, o bot Rhen pode jogar a carta que o humano pediu para promover (ver B8.14).
- **Bônus de próximo Ataque zeram no fim do turno.** `processEndOfTurnBeforeExcessCheck` detona as marcas (`GameEngine.kt:1731`) e logo depois zera Postura, Provocar e `nextAttackBonusFixed` (`:1734-1747`) e o `selfNextAttackBonusFixed` da Fornalha (`:1749`). Um bônus pendente no fim do turno é **perda**, não valor guardado. A Guarda dos heróis expira no início do turno seguinte (GDD §7.1, passo 1): ela não "persiste".
- **A fase dos inimigos não consome RNG.** `EnemyRules.resolveEnemyActions` (`EnemyRules.kt:389-518`) só lê as intenções já anunciadas; Provocar, queda e redirecionamento (`:526-589`) e as reações, contra-ataque e reflexão (`:698-739`), estão dentro dela. O RNG só é lido na revelação seguinte (`GameEngine.kt:1924-1960`, dado do Kael em `EnemyRules.kt:262-266`) e no reembaralhar da compra (`HandAndMergeRules.kt:90`), ambos **depois** da detonação.
- **A perda de Vida é limitada à Vida restante** (GDD §8.1; `EnemyRules.kt:612-622` passa `defenderHp`). Por isso uma soma de "Vida perdida" da dupla premia deixar cair o herói com pouca Vida: é exatamente o defeito da P11 no Último Compasso (`BotPlanner.kt:715-716` exige `reduction > 0`).
- **`simulateOwnActionForBot` joga fora os eventos** (`GameEngine.kt:925`, `mutableListOf()`). O excesso de dano (`overkillDamage`) e a autoria do contra-ataque só existem nos eventos.
- **A oferta pós-luta já exclui as técnicas emprestadas** (`JourneyDirector.kt:1055`), e `lend` põe a técnica no lugar do `alternativeTo` **ou de uma técnica anterior que já ocupou esse lugar** (`:1065-1075`). No deck do bot, duas técnicas do mesmo `alternativeTo` nunca convivem (Fornalha e Último Compasso; Fio e Ignição).
- **O ViewModel tem três usos, não dois:** além de `:1469` e `:1529`, o plano do bot Caído grava `BotPlanner.POLICY_VERSION` em `:1465`.
- **Testes do app que fixam a versão do bot de produção:** `AdventureTelemetryFlowTest:57`, `BotPromotionContinuityTest:69`, `BotRemainingContinuityTest:64`, `BotWindowContinuityTest:68` e, só compilados, `BotPromotionAndroidContinuityTest:69`, `BotRemainingAndroidContinuityTest:64`, `BotWindowAndroidContinuityTest:68` e `NaturalAdventureTelemetryTest:64`. Os outros usos de `BotPlanner.plan` no app (`JourneyViewModelTest:36`, `NarratorDecisionsViewModelTest:72`, `DiscoveryAndChronicleViewModelTest:94`, `PersistenceAndContinuityTest:727`, `VictoryAndResourcesTest:150`, `JourneyEvidenceSaveCrafter:111-112`) pilotam o herói **humano** e continuam com o bridge-7.

## Regras de ouro desta etapa

1. **O motor decide; o bot só pontua estados.** Todo valor de uma jogada vem de **simular o motor** sobre uma cópia: dano, Guarda, contra-ataque, Provocar, corte de Carga, Atordoar, detonação da Sentença, Chamuscar, Estilhaçar, bônus de próximo Ataque e Sincronia. O bot **não** tem fórmula de dano, de mitigação ou de efeito. Ele compara números lidos do estado simulado (Vida, Guarda, Carga, status e bônus pendentes) com pesos do catálogo. Se faltar uma API pura para simular um trecho do turno (por exemplo, o fim do turno com a detonação), crie-a no motor chamando **o mesmo código** da resolução real, como `simulateOwnActionForBot` já faz.
2. **Informação permitida (GDD §11).** O bot não lê o plano confirmado do humano, os nomes ocultos, a ordem do monte nem rolagens futuras. **(Revisão GD 04/11)** A fase dos inimigos não lê RNG (ver "Fatos conferidos"). A simulação do turno **para logo depois da detonação** (B8.4): ela nunca chama `completeTurnTransitionToNextTurn`, então não revela a intenção seguinte (que seria uma rolagem futura) nem compra. Não há RNG neutro nem sal no catálogo.

   Um teste prova que dois estados que diferem **só** no RNG, na ordem do monte, no plano secreto do parceiro **ou nos `abilityId` das cartas do parceiro com o mesmo tipo e rank** (nomes ocultos; ex.: Alvorada Dupla × Ponte Flamejante na borda) produzem o mesmo plano. (Revisão GD 04/11: a cópia do estado tem a mão inteira do parceiro, e uma fusão simulada revelaria o nome.) A utilidade lê a mão do parceiro só por `PartnerPublicState.handView`.
3. **Determinismo.** Nenhum `Random`, relógio ou ordem de `HashMap` em `bot/`. Empates são quebrados por uma chave total e estável, documentada no código. Mesmo estado, versão e intenções produzem o mesmo plano, byte a byte. **(Revisão GD 04/11)** O mesmo plano também na JVM dos testes e no ART do aparelho: a utilidade é calculada em **inteiros** (milésimos, `Long`), com as curvas como tabelas de pontos do catálogo interpoladas em inteiro. Nada de `Math.exp`, `pow` ou `log`, que podem diferir em 1 ulp entre plataformas e virar um quase-empate. A margem da histerese **nunca** entra num `Comparator` (não é transitiva e pode quebrar o `sortWith`): ver B8.6(3).
4. **bridge-7 congelado.** Os 13 goldens terminam **byte a byte iguais** aos de entrada. O SHA-256 fica em `.work-backups/pre-etapa8-bot-utilidade-<data>/golden-sha256.txt`. Os harnesses e testes que hoje usam o `BotPlanner` continuam usando o bridge-7, a menos que esta etapa diga o contrário (B8.10). `FrozenBotPlannerV4..V7`, os planejadores de estudo e os probes não são editados. Os goldens da política nova são **arquivos novos**.
5. **Números só no catálogo.** Pesos, curvas, limiares (20%, 50%), largura do feixe, teto de simulações e margem de histerese (Revisão GD 04/11: sem sal de RNG, ver regra 2) ficam em `BotUtilityCatalogue` (core/content), com teste-manifesto dos valores. O planejador novo lê `config.paidActionsPerTurn`, e não um 3 literal.
6. **Nada de jogo muda.** Nenhuma carta, número, inimigo, recompensa, chave de conquista, preço, semente ou orçamento. Também não muda nenhuma regra da prévia: a correção de 04/11 continua valendo, e a prévia do humano **não** passa a conhecer o plano do bot.
7. **Planos confirmados não são replanejados.** Um save com plano do bot já confirmado em qualquer versão antiga (incluindo `bridge-7-elo-janela`) resolve como está. A política nova atua só em planejamentos novos (padrão das 0.1.21–0.1.24).
8. **Fio intocado.** `HeroTurnPlan` não ganha campo. `botPolicyVersion` continua sendo só uma string. Servidor e protocolo sem edição, e os 51 testes do servidor passam sem mudança. O servidor não roda bot.
9. **Sem dependência nova, sem IA, sem rede, sem permissão nova.**

## Decisões B desta etapa (registre no relatório; o autor pode trocar)

| Id | Decisão |
|---|---|
| B8.1 | **Duas políticas lado a lado, por um seletor puro.** O `object BotPlanner` fica no lugar, com o **mesmo comportamento** e o mesmo `POLICY_VERSION`. Ele ganha só um KDoc dizendo que está congelado como bridge-7 (com os ramos das Etapas 2 e 5) e que mudança de comportamento ali exige golden regravado com motivo. Novo `enum class BotPolicyId(val version: String) { BRIDGE_7("bridge-7-elo-janela"), UTILITY_8("bridge-8-utilidade") }` e `object BotPolicies { fun plan(id, …) ; val SOLO_DEFAULT = UTILITY_8 }`, com a mesma assinatura de entrada do `BotPlanner.plan`. Funções puras de coordenação podem ser **extraídas** de `BotPlanner.kt` para `core/bot/shared/` e reusadas pelas duas políticas, desde que os goldens do bridge-7 continuem idênticos. Se a extração mexer em qualquer digest, desfaça e copie em vez de extrair. (Revisão GD 04/11: só pode ir para `shared/` o que não cita `CardAbilityId`, como `chooseBestMergeMove`, `bridgeSparkCanBenefit` e `PublicPromotionAssessment`; o Elo por ID e os sinais por ID ficam no `BotPlanner`, e o bridge-8 tem a sua versão por ops, B8.2 e B8.7.) |
| B8.2 | **O que continua sendo regra (camada de coordenação, com as decisões do bridge-7):** receber a Ponte, o movimento grátis (`chooseBestMergeMove`), a janela e o alvo do Supremo, a promoção (Elo antecipado, Elo público e em janela, `PublicPromotionAssessment`), a reserva da Ponte em trânsito, o envio da Ponte, o descarte grátis, os sinais e o `PromotionRequest`. Esses comportamentos foram calibrados por estudo nas 0.1.21–0.1.24. **O que passa a ser utilidade:** as ações pagas que sobram depois da coordenação, ou seja, qual carta, em que alvo, com qual defesa, ou passar. Isso substitui as prioridades de hoje da Prisão em diante (:401-604), exceto o envio da Ponte. **Evitar queda** vira a primeira chave de ordenação dos planos (detalhe abaixo). <br>**(Revisão GD 04/11) Fronteira fechada entre regra e utilidade.** A B8.7 proíbe ID no bot novo, e o Elo de hoje é escolhido por ID (`BotPlanner.kt:896`, `:919`, `:934`, `:958`, `:988`). Vale assim: <br>• **Promoção** (carta cujas ops compiladas têm `Promote`: Elo Prata/Ouro, Ignição em todo rank) continua **regra**: o Elo antecipado (`:342-351`), a janela pública (`PublicPromotionAssessment`) e a escolha de alvos de `chooseEloAction`, **portados por ops** (spec lida do catálogo pela carta da mão; ordem "Ouro" quando `promotionMaxTargets > 1`, ordem "Prata" quando = 1). Com 2 cartas de promoção legais no mesmo slot, vence a que promove mais estrelas; empate → a que também dá bônus ao Rhen (Ignição Ouro); depois rank e posição. <br>• **Bônus ao parceiro sem promoção** (Elo Bronze, Fio Condutor) e a **Runa** passam a ser **utilidade** (B8.5 e'). Eram regra no bridge-7 (`:972-990`, `:837-863`, `:767-798`), mas os estudos das 0.1.21–0.1.24 calibraram a promoção, não esses ramos. <br>• **Envio da Ponte:** *se* envia e *qual* Ponte é regra, com a condição de `:483-511` avaliada no estado do nó; o envio é **obrigatório** no plano, e o **slot** dele é escolhido pela busca entre os livres (empate → o mais cedo). Assim ele não passa à frente de um controle que no bridge-7 vinha antes dele. <br>• **Portão de queda = ordem lexicográfica**, não descarte: os planos (parciais e completos) são ordenados primeiro pelo número de heróis Caídos no fim do turno simulado (menos é melhor) e só depois pela utilidade. O Supremo e o Elo antecipado ficam fixos, como no bridge-7 (prioridades acima do "evitar queda"). O Elo comum e o envio cedem o slot: se, com eles no slot da coordenação, o melhor plano tem mais quedas que o melhor plano com eles noutro lugar, eles passam ao slot livre seguinte em que a coordenação ainda os aceita, ou saem do plano se não houver (o bridge-7 também põe "evitar queda" antes do Elo, `:379-399`, e empurra o Elo para o slot seguinte). <br>• **Teste de paridade da coordenação:** em todos os estados de decisão do `bot-5.0-T.1` e do `behavior-bot-5.0-T.2`, o bridge-8 escolhe o mesmo movimento grátis, Supremo (slot e alvo), promoção (slot, carta e alvos), decisão de envio, descarte grátis e pedido de promoção que o bridge-7. Diferença só onde o portão de queda agiu, listada no relatório. |
| B8.3 | **Busca em feixe sobre o turno.** Os candidatos de cada slot pago são todas as ações legais: cada carta jogável × cada alvo legal (`CardPlayTargets`), defesa, envio e passar. Eles são enumerados por **tipo e ops**, nunca por ID. O planejador mantém os `BEAM_WIDTH` melhores planos parciais por slot, com B = 4. A pontuação final de cada plano completo é a do **estado ao fim do turno simulado** (B8.4). Os planos parciais são ordenados pela mesma pontuação, simulando o resto do turno com "passar". Um **teto de simulações por turno** (`MAX_SIMULATIONS_PER_TURN`, B = 400) corta a busca de forma determinística: quando o teto é atingido, vale o melhor plano completo já avaliado. Um teste conta as simulações no pior estado dos goldens e prova o teto. <br>**(Revisão GD 04/11)** (1) Todo plano parcial avaliado já é um plano completo (o resto é "passar"), então o teto nunca deixa o bot sem plano. (2) **Legal** = aceito por `GameEngine.validatePlannedAction` no estado simulado do nó (limite de uma Inspiração por turno incluído); ação que falharia com custo não é candidata. (3) **Sem mover pago** (GDD §11: "O bot não usa movimentos pagos"); Supremo, promoção e envio vêm da coordenação (B8.2). (4) A coordenação roda **em cada nó** do feixe, no estado simulado daquele nó; quando ela fixa a ação do slot, o nó tem um filho só. (5) Se um cenário da B8.8 falhar por poda do feixe (ex.: a Fornalha, que só vale com o Ataque depois), sobe-se `BEAM_WIDTH` no catálogo e mede-se de novo; nenhum caso especial no código. |
| B8.4 | **Simulação até o fim do turno.** A partir da cópia (planos secretos apagados), o motor aplica: as ações do bot na ordem do slot, a fase dos inimigos pelas intenções públicas e **(Revisão GD 04/11) só a detonação dos golpes adiados**, isto é, `DelayedStrikeRules.detonateAll`, o passo 0 de `processEndOfTurnBeforeExcessCheck` (`GameEngine.kt:1731`). As considerações leem o estado **nesse ponto**, antes das expirações (`:1734-1749`), dos descartes, do +1 de Carga, da Rede e da revelação. Motivo: depois dali os bônus pendentes já viraram 0, e a revelação lê o RNG (regra de ouro 2). A API pura nova devolve o estado **e os eventos** (excesso de dano, contra-ataque, reflexão), chamando o mesmo código da resolução, como `simulateOwnActionForBot`. A ordem é a do GDD §7.1. O parceiro entra só com o que é público: **sinais (sem alvo) e pedido de promoção**. Ações desconhecidas do parceiro não são simuladas. <br><br>**(Revisão GD 04/11) Sincronia (OP-1), supera a B5.3 só neste caso:** o sinal não tem alvo (ver "Fatos conferidos"), então o alvo do parceiro só é público quando há **um único inimigo vivo**. A Sincronia esperada de uma carta com `SyncBonusFixed` no slot *s* vale `(dano com assumeSync − dano sem) × p`, os dois lidos de `previewCardHitAgainstEnemy` (`GameEngine.kt:650-688`, a mesma função da resolução), com `p = janelas pagas do parceiro que resolvem antes do slot s ÷ config.paidActionsPerTurn` (com Iniciativa do parceiro, *s* janelas; sem ela, *s − 1*), e só se: um inimigo vivo, parceiro de pé, sinal Atacar ou Supremo pronto do parceiro, e `syncTracking` ligado. Em qualquer outro caso vale 0. O valor entra como consideração (h) da B8.5, com peso do catálogo; ele não muda o estado simulado. Não se inventa golpe do parceiro na simulação. Com dois ou mais inimigos o bot não escolhe alvo pela Sincronia, e o relatório diz isso. |
| B8.5 | **Considerações (cada uma de 0 a 1, com curva de resposta do catálogo; utilidade = soma ponderada; as quedas ordenam antes da utilidade, B8.2).** Todas são lidas do estado simulado comparado ao estado de entrada: <br>(a) **progresso de abate:** Vida tirada de cada inimigo dividida pela Vida que ele tinha, com bônus para abate; <br>(b) **prioridade do alvo:** o progresso é ponderado pela ameaça do inimigo, que vem do dano intencionado público e do tipo `isBossOrElite`; <br><br>(c) **(Revisão GD 04/11) Segurança de cada herói:** para cada herói, `curva(Vida no fim ÷ Vida máx.) − curva(Vida no início ÷ Vida máx.)`, somado sobre os dois, com uma curva **côncava** do catálogo (perder Vida quando já se tem pouca custa mais). Herói Caído vale o ponto 0 da curva. A soma simples da Vida perdida não serve: a perda é limitada à Vida restante, então deixar Ilsa cair com 5 de Vida "custa" 5 e desviar o golpe de 12 para o Rhen "custa" 12 (ver "Fatos conferidos"); <br><br>(d) **(Revisão GD 04/11) Carga dos chefes:** soma, sobre chefes e elites vivos, de `Carga no ponto de leitura ÷ 3` (antes do +1 de fim de turno), com peso negativo. O Atordoar e o corte depois de um Especial anunciado já aparecem em (c), porque a fase dos inimigos é simulada; (d) só valoriza o corte que **adia** o próximo Especial. "Dano base de catálogo" saiu: contaria duas vezes a ameaça de (b) e exigiria adivinhar a intenção seguinte; <br><br>(e) **(Revisão GD 04/11) O que sobra para o próximo turno:** Estilhaçar em inimigo vivo e Chamuscar ativo (acúmulos, com o turno que ainda resta), com **desconto** do catálogo. Marcas não sobram (todas detonam no ponto de leitura). A Guarda dos heróis não sobra (expira no início do turno seguinte). O bônus de próximo Ataque **do próprio bot** não entra aqui: ele vale pelo dano simulado do Ataque seguinte no mesmo plano, e o que sobrar no fim é perda, em (f). Uma carta que chega pela Ponte nunca é Ataque (GDD §5: Ponte não é carta de Ataque) e chega Em trânsito; <br>(e') **(Revisão GD 04/11) Bônus dado ao parceiro:** o aumento de `nextAttackBonusFixed` do parceiro causado pelo plano (Elo Bronze, Fio, Ignição Ouro), limitado a `config.fixedBonusCap`, vezes um peso do catálogo, só se o parceiro está de pé, tem Ataque público na mão (`handView`, fora de trânsito) e tem janela paga depois do slot da carta (a regra de `BotPlanner.kt:784`, `:854`, `:979`). Caso contrário, 0. É um número de bônus, não um dano: nenhuma fórmula de dano no bot; <br>(f) **desperdício:** dano de golpe adiado que detonaria num inimigo já morto e dano excedente além da Vida do alvo, ambos com peso negativo. **(Revisão GD 04/11)** Mais: bônus de próximo Ataque **próprio** ainda pendente no ponto de leitura (Fornalha sem Ataque depois). O excesso vem dos eventos (`overkillDamage`), não de conta do bot; <br>(g) **foco (histerese, B8.6)**; <br>(h) **(Revisão GD 04/11) Sincronia esperada** (B8.4). <br>**(Revisão GD 04/11) Escala:** (a) usa como denominador a Vida somada dos inimigos vivos no início do turno, e não a de cada inimigo; senão 20 de dano num chefe de 540 vale 0,04 e 20 de Vida salva vale 0,2, e o bot vira tartaruga nas lutas de chefe (a média de turnos sobe). O cenário (6) da B8.8 prende isso. <br>Os pesos e curvas iniciais são B e ficam no `BotUtilityCatalogue`. O relatório mostra a contribuição de cada consideração nos cenários da P11. |
| B8.6 | **Histerese.** (1) **Dentro do turno:** um bônus de foco (catálogo) para o inimigo já atingido por uma ação anterior do mesmo plano, para não espalhar dano. (Revisão GD 04/11: o foco no alvo marcado empurra o bot a matá-lo antes da detonação, o defeito da P11 item 3; o valor da marca já entra pela detonação simulada.) (2) **Entre turnos:** o mesmo bônus para o alvo principal do turno anterior do bot, se o estado já guardar esse dado (log de eventos, último plano resolvido). **Não** crie campo novo no estado só para isso; se não houver o dado, a histerese entre turnos fica de fora e o relatório diz. **(Revisão GD 04/11)** Conferido: os planos são zerados a cada turno (`GameEngine.kt:2071-2072`), e os únicos rastros de alvo são o `partnerHitsThisTurn` (só gravado com Sincronia no deck, `GameEngine.kt:149-152`) e o `perkTriggers` (só com bênção). Usar um deles daria um bot que se comporta diferente conforme o deck. A histerese entre turnos **fica de fora**; o inimigo já ferido continua atraente pelo bônus de abate de (a). (3) **Margem de troca:** **(Revisão GD 04/11, num feixe não há "atual")**: calcule a melhor utilidade *U*; os planos com utilidade ≥ *U* − `HYSTERESIS_MARGIN` formam o conjunto de quase-empate; dentro dele vence a chave estável (mais ações no mesmo alvo, depois menor posição de inimigo, depois a ordem total da regra 3). Isso evita troca de alvo por diferença de arredondamento sem comparador não transitivo. A regra de cartas-mundos §7.1 continua valendo: a Sincronia não pode obrigar "sempre o mesmo alvo". O foco é um bônus pequeno, e não um portão. |
| B8.7 | **Generalizado por ops, sem ID.** A política nova não tem `CardAbilityId` literal, `otherEraBranchOf`, `isPromotingEloTechnique` por ID nem lista de defesa por ID. A classificação de papel, para sinais e coordenação, vem de `CardType` e de `LegacyCardCompiler.compile(...)`: **(Revisão GD 04/11)** (1) **Congelar:** a ação aplica Freeze ou Stun a um inimigo (como o `frozeEnemies` de hoje). O corte de Carga sozinho **não** é Congelar: o texto público do sinal é "Vai congelar um inimigo." (`IdsAndEnums.kt:112`), e a Gaiola Bronze não congela. (2) **Atacar:** a carta tem op ofensiva em inimigo (Damage, SplashOthers, dano em todos, MarkDelayedStrike ou Shatter), inclusive jogar uma carta do tipo Ponte. (3) **Defender:** sem op ofensiva, com Guarda, redução, imunidade, reflexão ou Provocar. **(Implementação 04/11)** Carta de tipo `GUARD` ou `POSTURE` com op defensiva (Guarda, redução, imunidade, reflexão ou Provocar) publica **Defender** mesmo com dano: o tipo é público na mão do parceiro, e "Vai causar dano a um inimigo." numa carta do tipo Guarda engana o humano (Brado Rubro e Geada Protetora, como no bridge-7). Freeze/Stun continua publicando Congelar, com precedência. (4) **Ponte:** só o verbo `BRIDGE` (envio). (5) **Promoção e bônus ao parceiro:** nenhum sinal; não existe `PingType` de Elo, e o pedido de promoção já é público. Os sinais mantêm o máximo de 2 e a mesma ordem de prioridade. **Teste de paridade dos sinais:** para toda carta do catálogo × rank, o papel por ops é comparado com o `when` de hoje (`BotPlanner.kt:1063-1085`); o teste lista cada diferença, e o relatório justifica cada uma. **Teste de generalização:** uma carta sintética, só em `src/test`, com uma combinação de ops existente e ID novo (por exemplo, Guarda a todos e bônus de próximo Ataque) é jogada no cenário em que ela é a melhor, **sem nenhuma linha nova no bot**. |
| B8.8 | **Os cinco itens da P11 viram cenários fixos** (estado montado à mão, um teste cada, `test/bot/utility/`). Em cada um, o bridge-7 falha e o bridge-8 acerta, e o teste confere as duas coisas. **(Revisão GD 04/11) Cenários fechados** (a primeira versão comparava sidegrades entre si, o que é da Etapa 9, ou dependia de informação que o jogo não expõe): <br>(1) **Último Compasso B/P:** bot Rhen de pé com Vida para o golpe; Ilsa cai com o golpe de alvo único anunciado; a mão do Rhen tem Último Compasso Bronze (e, noutro caso, Prata) e um Ataque, sem outra carta com Provocar. O bridge-8 joga o Último Compasso; o bridge-7 não, porque desviar o golpe aumenta a Vida perdida somada (`BotPlanner.kt:715-716`). **Não** comparar com a Postura do Leão: as duas têm Provocar, e qual é melhor é paridade (Etapa 9); no deck do bot as duas nem convivem (`JourneyDirector.kt:1071`); <br>(2) **Fornalha antes do Ataque:** bot Rhen com Fornalha (B ou P) e dois Ataques, sem risco de queda. O bridge-8 joga a Fornalha num slot **antes** de um Ataque, e o bônus é consumido no mesmo turno; o bridge-7 joga os Ataques primeiro (prioridade de dano, `:513-565`) e a Fornalha, se jogar, só depois deles, como defesa de reserva (`:591-601`), com o bônus perdido. Conferência extra, sem "bridge-7 falha": Fornalha sem Ataque na mão e sem golpe no Rhen → o bridge-8 não a joga (o bônus seria perda, f); <br>(3) **Sentença:** dois inimigos; A tem a maior intenção e a menor Vida, e o Ataque do bot mata A neste turno; o bot tem Sentença e esse Ataque. O bridge-8 marca B e mata A; o bridge-7 marca A (alvo de controle, `:415-431` e `:806-831`) e depois o mata (marca perdida); <br>(4) **Gaiola Bronze no chefe:** chefe ou elite com Carga 2 e intenção normal; lacaio de menor Vida que **não** morre com 5. O bridge-8 joga a Gaiola no chefe (corte de Carga, d); o bridge-7 a joga no lacaio (prioridade de dano no de menor Vida, `:513-565`); <br>(5a) **Guarda do Fio:** bot Ilsa; o golpe anunciado derruba o Rhen sem Guarda e não o derruba com +4 (Prata) ou +6 (Ouro); a mão do Rhen não tem Ataque público; a única fonte de Guarda da Ilsa é o Fio. O bridge-8 joga o Fio no Rhen; o bridge-7 não o joga nem como defesa (`:629-692` não lista o ramo do Elo) nem como preparação (`:855-857` exige Ataque público); <br>(5b) **Ignição Ouro:** só **o rastro** é conferido: quando a coordenação escolhe a Ignição Ouro e o Rhen tem Ataque público e janela depois, a consideração (e') é positiva. Não há "bridge-7 falha": a promoção é regra (B8.2), e o +4 só desempata entre cartas de promoção; <br>(5c) **Alvorada com Sincronia:** um inimigo vivo; parceiro com sinal Atacar e Iniciativa; o bot tem Alvorada e duas ações de valor igual em qualquer ordem. O bridge-8 põe a Alvorada no último slot pago; o bridge-7 a joga no primeiro slot livre. Segundo caso, com dois inimigos vivos: o rastro mostra (h) = 0; <br>(6) **(novo) Sem tartaruga:** Kael sozinho com muita Vida, intenção que não derruba ninguém, bot Rhen com dois Ataques e uma Postura. O dano total do plano do bridge-8 é ≥ o do bridge-7; <br>(7) **(novo, B8.14) Pedido de promoção do parceiro:** humano Ilsa pede promover a carta X do bot Rhen na ação 2; X é o melhor Ataque. O bridge-8 não joga X antes da ação 2 da Ilsa; o bridge-7 joga X na ação 1. <br>Os estados são montados à mão com `syncTracking` ligado quando houver Alvorada. Também: em nenhum cenário o bridge-8 escolhe um plano em que um herói cai e que podia ser evitado. |
| B8.9 | **Empréstimo pós-luta do bot no solo** (B5.9: "a Etapa 8 troca"). `botPostFightLoanPick` ganha uma versão por política. O bridge-7 continua pegando a primeira na ordem do catálogo, sem mudança, para os goldens. O bridge-8 escolhe **por variedade** (Revisão GD 04/11: "a técnica menos usada" não faria nada, porque a oferta já exclui as emprestadas, `JourneyDirector.kt:1055`): (1) prefira a candidata cujo lugar no deck do bot (o do `alternativeTo`) ainda tem a **carta-base**, para a técnica entrar num lugar novo em vez de trocar uma técnica emprestada antes (`lend`, `:1065-1075`); (2) empate: rotação, `candidatas na ordem do catálogo[loanedFor(herói).size mod candidatas.size]`. Motivo: com 200 lutas por carta, todas venceram (etapa-5 §7), e a utilidade de uma carta fora de combate não tem estado para simular. A variedade ataca o "vazio" e faz o Último Compasso e o Espelho saírem. É determinístico e não lê a semente. **Encaixe:** `JourneyDirector` recebe a política por parâmetro, com padrão `BRIDGE_7` (nenhum chamador de hoje muda); o app passa `SOLO_DEFAULT`, e o harness com `Profile.BOT_UTILITY` passa `UTILITY_8`. Teste: nas 600 jornadas com `BOT_UTILITY`, a contagem de empréstimos do bot por técnica (tabela da etapa-5 §7) fica mais plana que a do bridge-7, e o Último Compasso e o Espelho saem mais. |
| B8.10 | **Quem usa qual política.** **App solo:** `BotPolicies.SOLO_DEFAULT` = `UTILITY_8`, nas **três** chamadas do ViewModel (Revisão GD 04/11: também o plano do bot Caído, `RessonanciaViewModel.kt:1465`, que grava a versão) e no empréstimo pós-luta (B8.9). **Harness e goldens existentes:** `Profile.BOT` = `BRIDGE_7`, sem mudança. **Novo `Profile.BOT_UTILITY`** = `UTILITY_8`. **Servidor:** os testes continuam com `BotPlanner.plan` (bridge-7) para gerar comandos remotos, sem edição. **Sidegrade:** o `SidegradeParityHarness` ganha o parâmetro de política. O padrão continua bridge-7 (o relatório do Presente não muda), e a Etapa 9 mede Voltéria com `UTILITY_8`, a política de produção. (Revisão GD 04/11: dois bots bridge-8 tendem a bater no mesmo alvo, e isso infla a Sincronia da Alvorada na paridade. A Etapa 9 deve medir a Alvorada também com o peso de foco (g) e o de (h) em 0, para separar o valor da carta do hábito do bot; ver cartas-mundos §7.1, "a Sincronia não pode tornar obrigatório o 'sempre o mesmo alvo'". Medir o Presente e Voltéria com bots diferentes é decisão do autor: PB-6.) **Probes de promoção:** comparam o bridge-7 com o candidato congelado, como hoje. **App, testes (Revisão GD 04/11):** nos 8 testes listados em "Fatos conferidos" que fixam `BotPlanner.POLICY_VERSION`, só a asserção da versão passa a `BotPolicies.SOLO_DEFAULT.version`; as asserções de comportamento (promoção, janela, envio) continuam **sem mudança** e servem de prova de que a coordenação da B8.2 sobreviveu. Os testes que usam `BotPlanner.plan` para pilotar o herói humano ficam como estão. |
| B8.11 | **Goldens novos da política nova**, escritos uma vez com `BOT_UTILITY_DIGEST_WRITE=1` e depois só conferidos: <br>(a) `behavior-bot-utility-5.0-T.2-seeds-1-200.txt`, mesmo cenário e mesma chave de linha do `behavior-bot-5.0-T.2`, com a política trocada; <br>(b) `journey-volteria-utility-5.0-J.2-seeds-1-50.txt`, mesmo conjunto do golden de Voltéria (as 600 jornadas, com o mesmo digest projetado da B7.9) com `BOT_UTILITY`, **inclusive o empréstimo da B8.9** (Revisão GD 04/11). <br>Os 13 de hoje não são tocados. <br>**(Revisão GD 04/11) Tempo da bateria:** o bridge-8 faz até `MAX_SIMULATIONS_PER_TURN` simulações por turno, contra poucas do bridge-7. Meça no Passo 1 o tempo de `:core:test` com os 2 goldens novos. Se subir mais de 50% sobre a entrada, o golden (b) passa a um subconjunto fixo e declarado (ex.: sementes 1–10 das 600 jornadas), com o nome do arquivo dizendo o conjunto, e o conjunto inteiro roda só no Passo 2, opt-in. |
| B8.12 | **Rastro da decisão (explicação, não regra).** Para cada ação paga escolhida por utilidade, o planejador produz um `BotDecisionTrace`: slot, ação, alvo, utilidade total, as 3 considerações de maior contribuição (ids estáveis) e a margem sobre o 2º colocado. O rastro vai para o `PlaytestReport` como campo NEVER e para o Markdown na seção "Decisões do bot", com uma linha por ação. **Não** vai no `HeroTurnPlan` (fio, regra de ouro 8) nem em tela nesta etapa (ver PB-3). Uma ida e volta do relatório sem o campo continua igual. |
| B8.13 | **Versão:** versionCode 43, versionName `0.6.0-dev.8`. Não publicar em `entregas/`. |
| B8.14 | **(Revisão GD 04/11, nova) O bot não atropela o pedido de promoção do parceiro.** Hoje nenhum bot lê `PartnerPublicState.promotionRequest` (só a validação, `GameEngine.kt:425`). Com o humano em Ilsa, o bot Rhen pode jogar ou enviar a carta que o humano pediu para promover, e o Elo do humano falha: é o bot tirando uma decisão do humano, o oposto do caso relatado em 04/11. No bridge-8, o pedido público vira um **filtro de candidatos**: o bot não joga nem envia uma carta física citada no pedido em nenhum slot que resolva **antes** da ação pedida do parceiro (com Iniciativa do parceiro, slots < N; sem ela, slots ≤ N). O movimento grátis continua regra (B8.2) e não é filtrado nesta etapa; o relatório conta quantas vezes ele fundiu uma carta pedida. Pedido inválido ou parceiro Caído: sem filtro. Teste: cenário (7) da B8.8. |
| B8.15 | **(Implementação 04/11) O envio da Ponte decidido pela regra é obrigatório mesmo sem slot no bridge-7.** O envio decidido pela condição de `BotPlanner.kt:483-511` (avaliada no estado do nó, B8.2) entra no plano mesmo quando o bridge-7 não chegaria a ele por falta de slot (prioridades acima do envio ocupavam os três). No teste de paridade isso aparece em **26 de 2.392 estados** (T.1: 8 de 752; T.2: 18 de 1.640): em 20, todos no turno 1 da Ilsa nas lutas de rota, só o bridge-8 envia: o bot passa a atender o sinal de Ponte do parceiro (a Ponte dele na ponta) em vez de gastar o slot com uma Prisão; nos outros 6 (Kael, turnos 1 e 6 da Ilsa, T.2) os dois enviam, mas outra Ponte física, porque a condição lê a mão do estado do nó. Isso **diverge** da frase "Assim ele não passa à frente de um controle que no bridge-7 vinha antes dele" da B8.2. As contagens por categoria ficam **travadas** em `UtilityParityTest` (`LOCKED_DIFFS`: categoria nova ou contagem maior falha). O autor pode reverter (o envio volta a ceder o slot ao controle, com goldens novos regravados). |

## Passos (um trabalhador por passo, em sequência; bateria completa verde ao fim de cada um)

Bateria, a partir da raiz do repositório, no PowerShell:

```powershell
$env:JAVA_HOME = "$PWD\.tooling\jdk-21.0.12.1+1"; $env:ANDROID_HOME = "$PWD\.tooling\android-sdk"; $env:ANDROID_USER_HOME = "$PWD\.tooling\android-user"; $env:GRADLE_USER_HOME = "$PWD\.tooling\gradle-user"
.\android\gradlew.bat -p android :core:test :server:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --offline --no-daemon --console=plain --rerun-tasks
```

Entrada esperada (dev.7 com a correção de 04/11): core 579 (3 ignorados), server 51, app 332, 0 falhas, lint 0 erros. Ao fim de cada passo, anote as contagens por módulo, os avisos do lint e o tempo, e confira os SHA-256 dos 13 goldens contra o arquivo de backup.

Antes do Passo 1, o orquestrador faz backup de `android/*/src` e dos goldens em `.work-backups/pre-etapa8-bot-utilidade-<data>/`, e cria `.claude/roadmap-hold` com o motivo.

**Passo 1: core** (B8.1–B8.12 e B8.14, menos a parte de app da B8.10 e da B8.12).
- `core/bot/utility/` (`UtilityBotPlanner`, candidatos, simulação de fim de turno, considerações, feixe e rastro), `core/bot/BotPolicies.kt`, `core/content/BotUtilityCatalogue.kt` e, se preciso, `core/bot/shared/`. No motor, só APIs puras de simulação que chamem o código da resolução (regra de ouro 1).
- Testes, um arquivo por tema em `test/bot/utility/`:
  - **Cenários da P11** (B8.8), conferindo o bridge-7 e o bridge-8.
  - **Generalização** (B8.7): a carta sintética; um teste varre o código-fonte de `core/bot/utility/` **e de `core/bot/shared/`** (Revisão GD 04/11: senão o bot novo chama código extraído com ID e passa no teste) e falha se achar `CardAbilityId.` literal. O que tem ID fica em `BotPlanner.kt`.
  - **(Revisão GD 04/11) Paridade da coordenação** (B8.2) e **paridade dos sinais** (B8.7).
  - **Informação permitida** (regra de ouro 2): o mesmo plano com RNG, monte e plano secreto diferentes (Revisão GD 04/11: e com os `abilityId` ocultos do parceiro trocados, mesmo tipo e rank).
  - **Determinismo:** o mesmo plano em 2 execuções e após ida e volta do estado em JSON; a chave de desempate é total. (Revisão GD 04/11: e uma varredura do código de `core/bot/utility/` falha se achar `Double`, `Float`, `kotlin.math` ou `Math.` na pontuação; ver regra de ouro 3.)
  - **Legalidade:** para todas as sementes de `behavior-bot-utility` e as 600 jornadas, nenhuma ação ilegal, nenhum travamento e saída legal sem Ataque (`INICIO` :186).
  - **Teto de simulações** (B8.3).
  - **Manifesto do `BotUtilityCatalogue`.**
  - **Empréstimo** por variedade (B8.9) e bridge-7 inalterado.
  - **Sincronia** (Revisão GD 04/11) só com um inimigo vivo e sinal do parceiro, com o `p` da B8.4; 0 em todo outro caso.
  - **Portão de queda** (B8.2), como ordem lexicográfica, inclusive o Elo comum cedendo o slot.
  - **(Revisão GD 04/11) Ponto de leitura:** a API de simulação não chama `completeTurnTransitionToNextTurn`; o `rng` da cópia sai igual ao de entrada em todos os estados dos goldens.
  - **(Revisão GD 04/11) Pedido de promoção** (B8.14).
- `Profile.BOT_UTILITY`, o parâmetro de política no `SidegradeParityHarness` e os 2 goldens novos (B8.11).

**Passo 2: medição** (simulação, **não** partida com pessoas). Com `BRIDGE_7` e `UTILITY_8`, as mesmas sementes pareadas:
- 200 lutas por carta de Voltéria, no formato da etapa-5 §7;
- as 600 jornadas de Voltéria e as jornadas J.2 com Provas;
- duplas `bot+bot` e `nov+bot` (novato no herói do humano e bot no outro, que é o solo real). Se `nov+bot` não existir no harness, crie o perfil.

Tabelas no relatório:
- vitória e derrota na 1ª tentativa por luta;
- média de turnos;
- Vida perdida;
- jogadas por carta;
- uma métrica por item da P11, com as definições e os denominadores logo abaixo;
- simulações por turno (média e máximo).

**(Revisão GD 04/11) Métricas da P11 com denominador**, medidas no formato "200 lutas por carta" (deck fixo, como na etapa-5 §7), e não nas jornadas, onde o empréstimo da B8.9 muda quais cartas existem:
- Último Compasso: jogadas em Bronze ou Prata por luta em que ele esteve na mão;
- Fornalha: fração das Fornalhas cujo bônus foi consumido por um Ataque do Rhen **no mesmo turno** (o bônus zera no fim do turno; "ou no seguinte" saiu);
- Sentença: fração das Sentenças cuja marca sumiu com o alvo morto antes da detonação;
- Gaiola: fração das Gaiolas jogadas em chefe ou elite com Carga ≥ 1, entre as jogadas em que havia um vivo;
- Fio P/O: fração dos Fios jogados num turno com golpe anunciado no Rhen;
- Alvorada: fração das Alvoradas que resolveram com Sincronia — **só relatório**, sem critério de melhora (com dois inimigos ou mais o bot não tem informação para buscá-la, B8.4);
- Ignição Ouro: fração com o +4 consumido no mesmo turno — **só relatório** (a promoção é regra, B8.2).

**(Revisão GD 04/11) Métricas novas, só relatório:** Vida perdida e quedas do herói **humano** (o `nov`) e do bot, em separado; Provocar do bot com o golpe anunciado no parceiro; Guarda dada pelo bot ao parceiro; pedidos de promoção do parceiro atropelados (B8.14). Servem para ver se o bot passou a fazer o trabalho do humano (PB-5).

**(Revisão GD 04/11) Amostra:** `nov+bot` com **pelo menos 1.000 sementes pareadas por luta**; com 200, o ruído de uma taxa de derrota de 10% é de ~2 pp, do tamanho do critério. A tabela mostra a diferença pareada com intervalo de 95%. Se a derrota do bridge-7 numa luta for menor que 2%, o critério de derrota daquela luta é declarado sem poder de medida, e a comparação usa Vida perdida e quedas.

**Critério (B):**
- a derrota de `nov+bot` não piora mais que 2 pp em nenhuma luta (Revisão GD 04/11: piora = o limite inferior do intervalo de 95% da diferença pareada acima de 2 pp);
- a média de turnos não sobe mais que 0,3;
- cada métrica da P11 melhora em relação ao bridge-7 (Revisão GD 04/11: exceto as duas marcadas "só relatório").

Se a derrota de `nov+bot` **cair** mais de 5 pp em alguma luta, o solo ficou mais fácil: **não** recalibre nada. Registre e leve ao autor (PB-1). Se um critério falhar, ajuste só pesos e curvas do `BotUtilityCatalogue`, registre cada rodada e não mude regra.

**Passo 3: app** (B8.10, B8.12, B8.13).
- `RessonanciaViewModel`: as três chamadas (B8.10) passam a `BotPolicies.plan(BotPolicies.SOLO_DEFAULT, …)`, e o empréstimo pós-luta do bot usa a mesma política (B8.9). O plano novo grava `bridge-8-utilidade`. Um plano já confirmado no save, de qualquer versão, resolve sem replanejar.
- Rastro no `PlaytestReport` e no Markdown (B8.12).
- Testes:
  - `AdventureTelemetryFlowTest` confere a versão nova;
  - os `Bot*ContinuityTest` ganham o caso de um save da dev.7 com plano `bridge-7-elo-janela` confirmado no meio do turno, que resolve igual;
  - (Revisão GD 04/11) nos 8 testes que fixam a versão (ver "Fatos conferidos"), só a asserção da versão muda; as de comportamento passam sem edição. Se alguma de comportamento falhar, é sinal de que a coordenação da B8.2 mudou: corrija o bot, não o teste;
  - o relatório lista as decisões do bot;
  - o save da dev.8 é lido pela dev.7 (`ignoreUnknownKeys`).
- Versão, `assembleDebug` e `compileDebugAndroidTestKotlin`. Tente o emulador só se a máquina tiver reiniciado desde o último travamento (memória "Como subir o emulador"). Senão, entregue o APK ao autor para testar no celular. Não chame nada disso de teste em aparelho.

**Passo 4: auditoria independente** (só leitura). Ela confere:
- cada item deste contrato e as regras de ouro, em especial a ausência de regra de dano ou de ID no bot novo, a informação permitida, os 13 goldens idênticos e os 2 novos;
- que o `BotPlanner` não mudou de comportamento.

Roda os testes direcionados e aponta achados com gravidade.

## Fora do escopo

- Paridade de sidegrade de Voltéria e venda das 13 cartas (Etapa 9). Medir os números da B5.2a e do Canhão (P12).
- Política do bot por papel (cartas-mundos S-1, 0.8). Bot na dupla remota ou no servidor.
- O bot escolher deck, rota, bênção ou resposta de Prova.
- Mudar a coordenação calibrada da B8.2 (Ponte, Supremo, Elo). Se a medição mostrar um problema ali, registre como pendência.
- A prévia do humano conhecer o plano do bot. O "por quê" do bot na tela (PB-3).
- Mudança em regra, número de carta, inimigo, recompensa, chave, preço, semente ou orçamento. Recalibrar a dificuldade do solo (PB-1).
- (Revisão GD 04/11) Valor de Centelha e de fusão na utilidade. Nenhuma consideração conta a Centelha que a ordem das jogadas gera ao fechar espaços na mão (GDD §6.2), como já acontece no bridge-7. Fica como pendência para depois da medição.
- (Revisão GD 04/11) Filtrar o movimento grátis pelo pedido de promoção do parceiro (B8.14 só filtra as ações pagas).

## Decisões que esperam o autor (revisão GD 04/11: PB-1 e PB-4 revistas, PB-5 e PB-6 novas)

| Id | Pergunta | Opções |
|---|---|---|
| PB-1 | Um parceiro melhor deixa o solo mais fácil. Se a medição mostrar a derrota `nov+bot` caindo mais de 5 pp, o que fazer? | **A (padrão):** aceitar e registrar; o jogo ganha decisão do parceiro e o modo dupla não muda. **B:** numa etapa própria, recalibrar o solo (Vida ou inimigos por modo), com goldens regravados. **C:** limitar o bot (feixe menor, desconto maior) para manter a dificuldade de hoje. (Revisão GD 04/11: a queda da derrota só é visível onde o bridge-7 perde; nas lutas com derrota abaixo de 2% a medida não tem poder (Passo 2), e o sinal certo passa a ser a Vida perdida e as quedas do humano. Ver também a PB-5: um bot melhor pode deixar o solo mais fácil **e** mais vazio.) |
| PB-2 | Comparar os dois bots com pessoas? | **A (padrão):** não; só a simulação. **B:** um interruptor "Bot anterior (bridge-7)" em "Regras de teste", gravado no save e mostrado no relatório, para playtest A/B. |
| PB-3 | Mostrar ao jogador por que o bot fez a jogada (uma linha no playback, a partir do rastro da B8.12)? | **A (padrão desta etapa):** só no relatório. **B:** numa correção de app, uma linha curta por ação do bot ("Ilsa usou Gaiola no Executor: corta a Carga"), sem números secretos do parceiro. |
| PB-4 | O empréstimo do bot por variedade (B8.9) basta? | **A (padrão):** variedade (Revisão GD 04/11: "lugar novo no deck, depois rotação", porque "a menos usada" não fazia nada; ver B8.9). **B:** utilidade contra o próximo encontro autoral (exige uma estimativa fora de combate, que esta etapa evita). |
| PB-5 | (Revisão GD 04/11) O bot deve proteger o parceiro humano tanto quanto a si mesmo? Com a consideração (c) igual para os dois heróis, o bot Rhen tende a Provocar sempre que o humano vai apanhar, e o bot Ilsa a dar Guarda ao Rhen. Isso pode tirar do humano as decisões de defesa e piorar o "vazio" relatado em 28/10, mesmo com o solo mais seguro. | **A (padrão desta etapa):** peso igual, medir com as métricas novas do Passo 2 (Vida perdida e quedas do humano, Provocar do bot com o golpe no parceiro) e trazer os números. **B:** um fator do catálogo < 1 para a segurança do parceiro, deixando a defesa dele mais com o humano (fora do portão de queda, que continua valendo para os dois). **C:** fator > 1 (bot protetor, solo mais fácil). |
| PB-6 | (Revisão GD 04/11) Com que bot medir a paridade de sidegrade? O "competente" de cartas-mundos §7.1 hoje é o bridge-7, que joga as cartas do Presente por ramos de ID; os resultados da D1 (5 de 6 cartas fora da tolerância) vieram dele. A B8.10 manda medir Voltéria com o bridge-8 e manter o Presente no bridge-7. | **A (padrão):** como na B8.10; o relatório da Etapa 9 diz que as eras foram medidas com bots diferentes. **B:** na Etapa 9, refazer também o Presente com o bridge-8, o que pode mudar a D1 (e o C e o r do Presente, se alguma carta voltar à loja). **C:** medir as duas eras com os dois bots e decidir pela pior. |

## Entrega

1. O código e os testes acima, com a bateria verde (`--rerun-tasks`): core, server e app com 0 falhas e lint com 0 erros; os 13 goldens com o SHA-256 de entrada e os 2 goldens novos.
2. `entregas/evidencias-0.6.0/etapa-8-relatorio.md`, com:
   - os arquivos;
   - as decisões B aplicadas e as novas;
   - o catálogo final (pesos, curvas, feixe, teto) e as rodadas de ajuste;
   - os cenários da P11 com a contribuição de cada consideração;
   - as tabelas do Passo 2;
   - a Sincronia esperada (B8.4), a histerese entre turnos deixada de fora (B8.6) e a paridade da coordenação e dos sinais com o bridge-7 (B8.2, B8.7), com cada diferença justificada;
   - um exemplo real de `BotDecisionTrace`;
   - o SHA-256 dos goldens antes e depois;
   - comandos e tempos;
   - o que foi ou não verificado em aparelho;
   - o que ficou de fora.
3. `docs/ROADMAP.md`: a linha da Etapa 8, a P11 fechada ou o que restar dela, as pendências novas, as decisões PB-1 a PB-6 e a "Última atualização".
4. O mapa Floorplan:
   - `.\scripts\floorplan.ps1 refresh`;
   - `describe` dos arquivos novos ou marcados, em português, para leitor não técnico;
   - `android/floorplan/recent-work.json` reescrito só com esta etapa;
   - `build`.

   Depois apague `.claude/roadmap-hold`.
5. O README: o changelog do `0.6.0-dev.8`.
6. (Revisão GD 04/11) `game_design_document.md` §11: um parágrafo "**B — política `bridge-8-utilidade`, desde o APK 0.6.0-dev.8**", no molde do parágrafo do `bridge-2`. Ele diz que, no solo, as prioridades 3, 4 e 7–8 da lista (e o Elo Bronze da 5) passam a ser escolhidas pela utilidade do estado simulado, com o portão de queda; que a coordenação (1, 2, promoção da 5, 6) continua; que o bot respeita o pedido de promoção público do parceiro (B8.14); e que o `bridge-7-elo-janela` segue congelado para os harnesses. Nenhuma regra de jogo do GDD muda.

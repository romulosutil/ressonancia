# Etapa 4 da 0.6.0 — Linha do tempo: Voltéria como futuro, Sobrecarga, ecos da Crônica e códex mínimo

Você vai trabalhar no repositório `C:\Users\sutil\dev\Pessoal\rpg-coop` (jogo de cartas cooperativo, Android, Kotlin e Compose). O motor puro fica em `android/core` (sem Android); app em `android/app`; servidor em `android/server`. Responda e comente em português; identificadores de código em inglês, como o código atual.

> **Ordem das etapas.** Esta é a linha 3 do plano original da 0.6.0 ("Linha do tempo"). A Etapa 3 (coleção v2, Diamante por descoberta, Crônica) já está no código e **grava** a Crônica. Esta etapa é a primeira que a **lê**. As 12 cartas de Voltéria e a Alvorada Dupla são a Etapa 5; aqui Rhen e Ilsa jogam Voltéria com as cartas que já existem. Estado e pendências em `docs/ROADMAP.md`.

## Objetivo

1. **Era como dado.** A jornada ganha `eraId`. Presente = Solvarra de hoje; `futuro_volteria` = Voltéria, um futuro da mesma linha do tempo (eras-e-economia §3.1 e §3.4).
2. **Jornada de Voltéria** com 5 atos (cartas-mundos §2.2), offline, liberada como piloto.
3. **Sobrecarga** (regra de era W-1, cartas-mundos §2.2 e §4.4): medidor público **Rede** e o turno de Sobrecarga, no caminho central de dano e de Guarda, igual para prévia, bot e resolução.
4. **Inimigos de Voltéria** com perfil numérico reusado de inimigos calibrados e uma torção só onde o documento manda.
5. **Ecos causais** (eras-e-economia §3.3): de 4 a 6 regras de dado que leem a cópia congelada da Crônica (`JourneyState.chronicleSnapshot`) e mudam Voltéria.
6. **Códex mínimo** (eras-e-economia §4): cada local por era, os pivôs e o que já foi visto.
7. **Fechar as pendências P1–P4 da Etapa 3** antes de tudo (Passo 0).

## Leia antes de mexer

- `AGENTS.md` (determinismo, efeito uma vez, motor separado da UI, números só no catálogo, seção "Roadmap e mapa") e `docs/ROADMAP.md`.
- `docs/eras-e-economia-0.6.md` §2.1, §2.2, §2.4, §3 (inteira), §4 e §6. Onde contradiz os outros dois documentos da 0.6, vale este.
- `docs/cartas-mundos-0.6.md` §2.2 (Voltéria: tom, paleta, Sobrecarga, inimigos, Aurora, cinco atos) e §4.4 (W-1).
- `docs/etapa-cartas-0.6-arquitetura.md` §3, §5 e §7.
- `docs/prompts-0.6.0/etapa-3-colecao-v2-cronica.md` (o que a Crônica e as chaves `ach:` já fazem).
- Código (pontos de encaixe já mapeados; confira as linhas, elas podem ter andado):
  - Jornada como dado: `core/.../content/Journey.kt` (`JourneyConsequence` :18–57, `SetPivot` :56, `JourneyOption` :76, `JourneyAct` :99, `JourneyDefinition` :107–114 com 3–6 atos e 1–3 opções, `JourneyCatalogue` :128 com `WORLD1_ID = "mundo1"`, `register` :307). Escala por nível: `EnemyScale`/`enemyScales` :512–532, `kaelLevel5` :552, `levelConfig` :564, `JourneyBalance.deriveConfig` :591.
  - Criação da jornada: `core/.../adventure/AdventureEngine.kt:256` (`definition = JourneyCatalogue.world1` por padrão). O app nunca escolhe: `app/.../ui/RessonanciaViewModel.kt:730` (`startNewJourney`) e `app/.../MainActivity.kt:209`. Tela inicial: `app/.../ui/HomeAndAdventureScreens.kt` ~295.
  - Crônica: `core/.../chronicle/Chronicle.kt` (`Pivot` :15, `Chronicle` :38, `snapshot()` :57, `ChronicleCatalogue` :73 com os três pivôs, `ChronicleRules.confirmedPivots` :121). O snapshot é gravado em `JourneyDirector.kt:68` e **ninguém o lê** (`JourneyModels.kt:138–143`).
  - Opções visíveis: `JourneyDirector.visibleOptions` (usado em `JourneyScreens.kt` ~154). Texto da prévia da opção: `JourneyDirector.kt` ~400–402.
  - Inimigos: `core/.../model/IdsAndEnums.kt:103–110` (`EnemyKind(code, displayName, isBossOrElite)`); números em `core/.../content/RulesetCatalogue.kt` :117–152; intenções em `core/.../rules/EnemyRules.kt` (`revealNextIntention` :69; Eco-Lobo :82, Sentinela de Lasca :117, Ancestral :155, Kael :209, Fúria :10–15, Carga Dobrada :427, Carga zera :474); Fase 2 em `DamageAndEffectsRules.kt:290`. Um encontro cita `EnemyKind` direto (`Journey.kt:160`, `JourneyDirector.kt:620`). **Não existe pele separada do perfil.** Pontos que testam `EnemyKind` direto e precisam passar a ler o perfil: `CombatModels.kt:264` (`isPhase2 = kind == KAEL`), `GameEngine.kt:100–108` (Vida máxima e papel maior/menor do Eco-Lobo), `JourneyDirector.kt:620` (Carga inicial só para `KAEL`), `JourneyDirector.kt:340–346` (prévia do encontro) e os textos com "Kael" fixo em `JourneyDirector.kt:327`, `:398`, `:417` e `JourneyScreens.kt:345`.
  - Opções do ato: o motor resolve lendo `currentAct().options` cru em `JourneyDirector.kt:108` (`currentOption`), `:423` (`actScene`), `:541` (`commitActOption`, que **recusa** um `optionId` fora do ato), `:590` (`nextStep`) e `:661` (`finishAct`); fora do diretor, `Chronicle.kt:126`, `AchievementCatalogue.kt:127` (`engineKeysOf`) e `JourneyScreens.kt:254`, `:345` e `:607`. O limite de 1–3 opções e a unicidade de ids (`Journey.kt:114–116`) só valem na definição.
  - Compatibilidade remota: `server/.../LegacyViewCompat.kt` (`ENUM_FALLBACKS` :32, `reviewedNewSubtypes` em `LegacyViewCompatTest.kt:58`). O teste `everyWireChangeSince022IsHandled` falha com qualquer `EnemyKind` ou evento novo sem mapeamento.
  - Prévia de Guarda: `PlanAssistanceRules.kt:295–300` lê `EffectOp.GainGuard.amount` direto.
  - Modificadores da luta: `CombatModifiers` (`JourneyModels.kt:155`), serializado em `CombatState.modifiers` (`CombatModels.kt:351`) e na visão remota.
  - Escolha da jornada no app: `MainActivity.kt:207–209` (com "Regras de teste" ligadas, "Nova jornada" inicia a aventura clássica), `RessonanciaViewModel.kt:1597–1599` (`restartEntireAdventure` chama `startNewJourney` sem definição), `JourneyCatalogue` registra no `init` (`Journey.kt:303–305`) e `definitionOf` (`JourneyDirector.kt:100–101`) lança exceção para definição não registrada. Há um único save de jornada.
  - Conquistas avulsas pagas fora do catálogo de era: `RessonanciaViewModel.kt:913` (`first_kael_victory` para qualquer evento `BOSS`) e `:1550–1551` (`first_unison` em qualquer luta de jornada).
  - Turno: passo 7 em `core/.../rules/GameEngine.kt:762` (`processEndOfTurnBeforeExcessCheck` :764, `completeTurnTransitionToNextTurn` :773/:1858), +1 de Carga dos chefes :1902–1911, Guarda dos heróis zera :1953.
  - Bônus % ofensivo: `DamageAndEffectsRules.computeHeroHitAgainstEnemy` :109 (`offensivePct` :123; Brasa :134, Chamuscar :144, Estilhaçar :148, bênçãos :151–181); teto em `computeHitNumbers` :74 (`config.offensivePctCap`).
  - Guarda de herói **não tem ponto único**: `EffectInterpreter.kt:304–305` (cartas), `GameEngine.kt:1199–1202` (Ponte Protetora), `GameEngine.kt:1403–1404` (Supremo), `JourneyDirector.kt:634–635` (Escudo do Alvorecer no início da luta, sem evento).
  - Prévia e bot já usam a mesma função de dano: `GameEngine.previewCardHitAgainstEnemy` :630, `PlanAssistanceRules.kt:192`, `BotPlanner.kt:484` e `:861` (`simulateOwnActionForBot`).
  - Estado: `core/.../model/CombatModels.kt` (`CombatState` :309–356; padrão `@EncodeDefault(EncodeDefault.Mode.NEVER)` em :342–355).
  - Ruleset: `RulesetCatalogue.localJourneyRuleset = rulesetJ2` :1024, `remoteJourneyRuleset = rulesetJ1` :1027. `RulesetConfig` não é serializado em save, protocolo nem digest (KDoc :181).
  - Conquistas: `core/.../content/AchievementCatalogue.kt` (`eraId` :17, `ERA_PRESENTE` :32, `ONEOFF_*` :34–43, `eraOfDefinition` :71, `keyFor` ~98–123).
  - Visual: `app/.../ui/WorldVisualAssets.kt` (só `SolvarraVisualAssets` :82; fundo por `sceneId` e por `EnemyKind`, `combatBackdropRes` :60), `app/.../ui/EnemyVisualSpec.kt` (`EnemyVisualRegistry.of(kind) = specs.getValue(kind)` ~255: **um `EnemyKind` novo sem spec derruba a tela**), `app/.../ui/WorldVisualTheme.kt` (só `SolvarraVisualTheme` :47), `RessonanciaTheme.kt:32`.
  - Coleção e Crônica na tela: `app/.../ui/CollectionScreen.kt` (botão "Crônica" :269–272, `ChronicleDialog` ~516, `chronicleEntriesPt` :500).
  - Goldens: `core/src/test/.../playtest/` (`JourneyDigestGoldenTest` J.1/J.2 com e sem Provas, `RulesetDigestRegressionTest` T.1/T.2, `BehaviorDigestGoldenTest`, `BotAdventureDigestProbeTest`), `.../rules/effects/EffectInterpreterParityTest` (`card-ops-5.0.txt`); política em `GoldenDigestFiles.kt`.

## Decisões B desta etapa (registre no relatório; o autor pode trocar)

| Id | Decisão |
|---|---|
| B4.1 | Voltéria é uma `JourneyDefinition` própria (`id = "volteria"`, `eraId = futuro_volteria`), de 5 atos. `JourneyDefinition` ganha `eraId` (padrão `presente`) e `JourneyAct` ganha `eraId: String? = null` (herda da definição), para a Fenda entre eras da 0.7 caber sem mudar o formato. Nesta etapa toda jornada tem uma era só. |
| B4.2 | **Acesso:** Voltéria aparece na tela inicial como "Voltéria (piloto)" para o perfil que já concluiu a jornada do Presente uma vez (chave `ach:presente:sino:final_kael:ENDING` resgatada), ou com "Regras de teste" ligadas. Sem cobrança nem `EntitlementStore` (Etapa 6). Quem não liberou não vê nada de Voltéria, nem "Isto muda Voltéria" (regra 7 da §3.3). Voltéria usa sempre `localJourneyRuleset` (J.2), mesmo com "Regras de teste" ligadas: elas só liberam o botão. Começar Voltéria com uma jornada em curso pede a mesma confirmação de troca de jornada que o app já usa (se não houver, crie "Isto encerra a jornada em curso"), porque há um save só. |
| B4.3 | **Diamantes em Voltéria:** as chaves `ach:futuro_volteria:…` existem no catálogo com valor, mas a era está marcada **sem pagamento** (`payable = false`, lido do catálogo) enquanto não tiver cartas à venda (`C(volteria) = 0` até a Etapa 5). Uma vitória em Voltéria registra a descoberta no códex e **não credita Diamante**, nem as conquistas avulsas (`first_kael_victory` pela Aurora, `first_unison` numa luta de Voltéria). A prévia das opções de Voltéria não diz "N Diamantes pela vitória": diz "sem Diamantes nesta versão", lendo o `payable` da era. A tela de resultado diz "Voltéria em piloto: sem Diamantes nesta versão". Motivo: pagar agora, com C = 0, faria a fração grátis passar muito de 30% (eras §1.2). As descobertas de Voltéria ficam num registro de "visto" **separado** das chaves pagas, para a D5 do autor (pagar ou não o que foi descoberto no piloto) continuar aberta na Etapa 5. |
| B4.4 | **Pele de inimigo:** quatro `EnemyKind` novos que delegam comportamento e números a um perfil existente (`profileOf(kind)`), sem campo novo de número: Drone de Varredura → Eco-Lobo; Segurança Cromado → Sentinela de Lasca; Executor Cromo → Sentinela Ancestral; Aurora Perpétua → Kael (mesma escala do Kael no nível do ato 5). As intenções mudam só nome e animação (tabela da §2.2). **Torções implementadas:** Segurança Cromado ganha +5 na intenção de Guarda em turno de Sobrecarga; na Fase 2 da Aurora a Rede sobe +2 por turno. **Adiados (T, Etapas 7 e 9):** o efeito Fuligem do Pulso de Fuligem (fica com os números e o efeito da Brasa Fria, só com outro nome) e o Eco Holográfico (só pelo Narrador). |
| B4.5 | **Sobrecarga:** só a variante `rede_padrao` (limiar 3, +25%, Guarda −⌊ganho/3⌋). `rede_instavel` e `rede_apagao` entram no catálogo como dado, sem uso (o Narrador da Etapa 7 escolhe). "Perde um terço, arredondando para baixo" = recebe `ganho − ⌊ganho / 3⌋`. **Ritmo (resolve uma contradição da cartas-mundos §2.2):** com subida `s` (1 normal, 2 na Fase 2 da Aurora), no fim de um turno comum `Rede = min(limiar, Rede + s)`; no fim de um turno de Sobrecarga `Rede = s − 1`. Isso dá Sobrecarga nos turnos 4, 8 e 12 no ritmo normal e a cada 2 turnos na Fase 2, como o documento pede, com o medidor sempre entre 0 e 3. |
| B4.6 | **Provas de Voltéria reaproveitam as regras das Provas que existem:** a Prova do Circuito (ato 2) usa as regras da Travessia do Pântano com outro layout e outra pele ("ligar um contato curto-circuita o fio vizinho"); a Prova das Antenas (ato 4) usa as regras dos Selos da Sentinela. Nenhuma regra nova de Prova. |
| B4.7 | **Locais (`siteId`) de Voltéria**, alinhados aos do Presente para o códex: ato 1 `vila` (o Distrito Velho, onde a dupla chega pela Fenda na estação do trem; os ecos da vila acontecem aqui), ato 2 `ponte_brasas` (Avenida de Neon / viaduto), ato 3 `oficina_maia` (acampamento, local só de Voltéria), ato 4 `ruinas_sentinela` (Torre de Transmissão), ato 5 `sino` (Coração da Rede). Um **catálogo central de locais** no core guarda, por local, a âncora e, por era, o nome na tela e o `sceneId`. A Taverna do Elo fica fora do códex nesta etapa (nenhum ato corresponde a ela sem ambiguidade). Um final só: `ach:futuro_volteria:sino:final_aurora:ENDING` (o "final da lembrança" depende do Passado, 0.7). |
| B4.8 | **Ecos desta etapa** (todos Presente → Voltéria, lidos do snapshot; nenhum muda número de luta, então nenhum precisa de troca pela regra 5): ver a tabela do Passo 3. |
| B4.9 | **Visual sem arte nova:** os inimigos de Voltéria usam o sprite do perfil com tinta da paleta de Voltéria (índigo `#1B1F3B`, ciano `#3FD6E0`, magenta `#D9479A`, cromo `#9AA6B2`, asfalto `#2E3440`) e o próprio nome. Fundos de Voltéria desenhados em Compose com a paleta (gradiente, linhas de neon sem texto). Brasa `#F28A38` e Luz do Elo `#FFD879` continuam só nos heróis. Pedidos de arte para o guia do Google Flow (com o bloco `[ANC:local]` da §3.2) vão no relatório, não em arquivos de imagem. |
| B4.10 | **Voz:** os atos de Voltéria não têm clipe. A narração mostra só a legenda, sem erro e sem botão de voz quebrado. |
| B4.11 | **Versão:** `versionCode = 39`, `versionName = "0.6.0-dev.4"`, para distinguir o APK no aparelho. O fechamento da 0.6.0 define a versão final. |
| B4.12 | **Servidor:** protocolo e regras do servidor não mudam, mas `LegacyViewCompat` ganha os mapeamentos que o teste de compatibilidade exige: fallbacks Drone de Varredura → `ECO_LOBO`, Segurança Cromado → `SENTINELA_LASCA`, Executor Cromo → `SENTINELA_ANCESTRAL` (ou `SENTINELA_LASCA`, se o 0.2.2 não tiver o Ancestral), Aurora Perpétua → `KAEL`, e os eventos novos de Rede e Sobrecarga em `reviewedNewSubtypes`, com um comentário de que nenhuma sala remota os emite. A bateria do servidor continua verde. |

## Passo 0 — Rede de segurança e pendências da Etapa 3

1. Copie `android/core/src`, `android/app/src` e `android/server/src` para `.work-backups/pre-etapa4-volteria-AAAAMMDD/`. Rode a bateria completa do README com `--rerun-tasks` e anote o estado de entrada. Esperado: core 384 testes (3 ignorados), server 50, app 259, 0 falhas, lint sem erros.
2. **P1:** escreva `entregas/evidencias-0.6.0/etapa-3-relatorio.md` no formato do relatório da Etapa 3 (tabela `victoryId → ach:` com ato, chave do motor, opção, `siteId`, `variantId`, `kind`, valor; P = 90, C = 260, r = 0,346 e as cartas de C; exemplo real do arquivo v2 gerado por `CollectionV2MigrationTest` e a linha `migration:v1-v2`; os três pivôs e de onde vêm no conteúdo). Registre a decisão B já tomada: o `variantId` é o `combatKey`, não a opção, então "Enfrentar" e "selos falhados" dão a mesma chave `sentinela`.
3. **P2:** a prévia da opção não pode prometer Diamantes que não vai pagar. Numa rota já descoberta, a linha do encontro passa a dizer o que vale **para este perfil**, com uma frase só (por exemplo "Encontro contra 2 Eco-Lobos · já descoberto, sem Diamantes"). O motor continua sem saber do perfil: a UI monta a linha a partir de `optionDiscoveryHintPt` e do valor do catálogo, sem repetir número.
4. **P3:** um id só para as conquistas avulsas. `ShopPricing.ACHIEVEMENT_FIRST_*` passa a referenciar `AchievementCatalogue.ONEOFF_*`, e um teste falha se divergirem.
5. **P4:** a mensagem "restaurado da v1" só aparece quando de fato existiu um v2 que se perdeu. No caso "não há v2, o v1 estava ilegível e o `.bak` do v1 estava bom", diga que a coleção foi recuperada da cópia de reserva. Teste os dois casos.

## Passo 1 — Era, Sobrecarga e Guarda central (core, puro)

1. `eraId` em `JourneyDefinition` e `JourneyAct` (B4.1). Catálogo de eras no core: `Era(id, order, rule: EraRule?)`, com `presente` (order 0, sem regra) e `futuro_volteria` (order 1, `EraRule.Overload(rede_padrao)`). Os números da Sobrecarga (limiar, +%, fração de Guarda, subida por turno, subida na Fase 2 da Aurora, +Guarda do Segurança) ficam **num lugar só** do catálogo.
2. `CombatState.gridMeter: Int? = null` com `@EncodeDefault(NEVER)` (nulo = luta sem regra de era; saves e goldens atuais ficam iguais byte a byte), o flag do turno em Sobrecarga e, **por herói**, se a primeira carta de Ataque do turno já recebeu o bônus; todos `@EncodeDefault(NEVER)`. A regra ativa vem da era da luta, passada pelo mesmo caminho que hoje leva nível e bênçãos (`JourneyBalance.deriveConfig` / `configFor` / `CombatModifiers`), nunca por `when (definitionId)`. Campo novo em `CombatModifiers` também com `@EncodeDefault(NEVER)` (ele é serializado no save e na visão remota).
3. **Ordem no passo 7 (cartas-mundos §2.2 e §4.4, com o ritmo da B4.5):** (a) atualizar a Rede: turno comum `min(limiar, Rede + s)`, turno de Sobrecarga `s − 1`; (b) +1 de Carga dos chefes; (c) revelar as intenções do turno seguinte, já sabendo se ele começa em Sobrecarga (Rede ≥ limiar). O turno que **começa** com Rede ≥ limiar é de Sobrecarga: a primeira carta de Ataque de cada herói nesse turno recebe +25% na soma de `offensivePct`, dentro do teto; toda Guarda que um herói ganha nesse turno recebe `ganho − ⌊ganho/3⌋`. O +5 do Segurança Cromado vale na intenção de Guarda revelada para um turno de Sobrecarga e aparece no anúncio; nunca fora dele.
4. **Guarda num ponto só:** crie uma função central de ganho de Guarda de herói e passe por ela as quatro fontes de hoje (cartas, Ponte Protetora, Supremo, Escudo do Alvorecer) e a prévia de Guarda (`PlanAssistanceRules.kt:295–300`). Fora de Sobrecarga o resultado é idêntico ao atual: os goldens não mudam. A função **não emite evento para o Escudo do Alvorecer**, que hoje não emite (senão mudam os goldens de jornada com Guarda inicial); o Escudo cai no turno 1, com Rede 0, e é testado só no teste de unidade da função. Isso é refatoração de comportamento igual e deve passar na bateria **antes** de ligar a Sobrecarga.
5. O bônus de Sobrecarga entra em `computeHeroHitAgainstEnemy`, então prévia, bot e resolução veem o mesmo número sem ramo próprio. Nenhuma carta lê a Rede.
6. Eventos novos no relatório da luta: Rede subiu, Sobrecarga começou, Guarda reduzida pela Sobrecarga (com o valor antes e depois), Rede voltou a 0. Efeito uma vez: repetir o turno ou recarregar não reemite.

## Passo 2 — Inimigos e jornada de Voltéria (core)

1. Os quatro `EnemyKind` novos (B4.4), cada um com `profileOf(kind)`. `EnemyRules`, a escala por nível e **todos** os pontos que hoje testam `EnemyKind` direto (lista em "Leia antes de mexer": Fase 2, Vida e papel do Eco-Lobo, Carga inicial, prévia do encontro) usam o perfil; o nome e os nomes das intenções vêm do catálogo da pele, e nenhum texto diz "Kael" numa luta da Aurora. Torções: Segurança Cromado +5 na intenção de Guarda em Sobrecarga; Aurora com subida `s = 2` na Fase 2. Um teste prova que, **sem Sobrecarga**, cada pele produz exatamente a mesma luta que o seu perfil (mesma seed, mesmos eventos a menos dos nomes), inclusive a entrada da Aurora na Fase 2 e a Carga inicial dela.
2. A jornada `volteria` no `JourneyCatalogue`, **registrada no `init`** como a do Presente (para retomar depois de reiniciar o app), com os cinco atos da cartas-mundos §2.2 (atos, opções, consequências mostradas antes, níveis e Vida por ato iguais aos da J.1). "A Aurora começa com −1 de Carga" usa a mesma consequência do Kael. Os Diamantes de caravana do ato 2 viram a conquista `BONUS` do bonde. Os pivôs do Presente **não** são escritos por Voltéria nesta etapa.
3. Conquistas de Voltéria no `AchievementCatalogue` (B4.3 e B4.7), com `eraOfDefinition` mapeando `volteria → futuro_volteria`. O teste de catálogo passa a: (a) manter `r(presente)` como hoje; (b) exigir que todo evento possível da jornada `volteria` (todas as rotas, com e sem Provas, com e sem cada eco) tenha chave; (c) verificar que nenhuma chave de Voltéria credita enquanto `payable = false`; (d) deixar pronto, como teste ignorado com motivo, o `r(volteria)` que a Etapa 5 liga quando houver `C(volteria)`.

## Passo 3 — Ecos (core, puro)

1. Modelo: `EchoRule(id, condition: PivotIs(pivotId, outcomeId), target: era + ato (+ opção), effect)`, com `effect ∈ AddOption | SceneVariant | ReplaceOption`. Os ecos são dado do conteúdo; o motor nunca testa `optionId` nem `pivotId` com `when`.
2. **Avaliação num lugar só:** uma função pura "ato efetivo" (ato da definição + ecos ativos pelo snapshot) substitui `currentAct().options` em **todos** os pontos listados em "Leia antes de mexer" (motor, Crônica, `engineKeysOf` e telas). Sem isso, a opção criada por eco aparece e é recusada ao confirmar. Os ecos leem **só** `JourneyState.chronicleSnapshot` (mais fatos da própria jornada, se houver). A jornada em curso ignora uma Crônica alterada por fora; o replay usa o snapshot gravado. Um eco **lê** e nunca cria fato (regra 2). Pivô "ainda não decidido" → a variante padrão. Teste de catálogo: todo ato, com qualquer combinação de ecos ativos, fica com 1–3 opções e ids únicos.
3. Ecos desta etapa (B4.8; textos B, ajuste pelo guia de textos):

| Id | Condição (Crônica) | Onde em Voltéria | Efeito |
|---|---|---|---|
| E1 | `ponte_brasas.caravana = SALVA` | ato 2, Avenida de Neon | `AddOption` "Mercado Suspenso": a caravana virou mercado; abre a loja (`OpenMerchant`) e cura parcial, sem luta |
| E2 | `ponte_brasas.caravana = PERDIDA` | ato 2 | `SceneVariant`: o bonde segue vazio; só cena e falas |
| E3 | `vila.destino = PROTEGIDA` | ato 1, Estação | `SceneVariant`: praça do Distrito Velho com a estátua da dupla; só cena |
| E4 | `vila.destino = RASTROS` | ato 1 | `AddOption` "Rota de manutenção": atravessa sem luta e sem prêmio |
| E5 | `ruinas_sentinela.sentinela = VENCIDA` | ato 4, Torre de Transmissão | `SceneVariant`: marcas da luta contra a Sentinela na base da torre; só cena. O pivô é gravado ao confirmar a opção, antes da luta, então o texto não pode dizer que a dupla venceu |

4. **Antes de confirmar (regra 4):** a opção que um eco cria ou muda mostra "Eco da Crônica: …" na prévia. No Presente, a opção que decide um pivô mostra "Isto muda Voltéria: …" (frase do catálogo do eco), só para o perfil que já liberou Voltéria (B4.2).
5. Toda variante de eco tem chave própria (`AchievementKind` ganha `SCENE`; `ach:futuro_volteria:{siteId}:{variantId}:SCENE`), que **entra em P com valor 0** (regra 6 da §3.3, sem mudar a conta). Variante sem luta não paga.
6. **Registro de "visto":** `CollectionProfile` v2 ganha `codexSeen` (lista ordenada sem duplicata, `@EncodeDefault(NEVER)`, vazia por padrão), **separado** de `redeemedAchievementKeys`. Quem grava: o ViewModel, na transição confirmada, para a chave `SCENE` de uma variante mostrada e, em era sem pagamento, para as chaves `FIGHT`/`BONUS`/`ENDING` conquistadas. Escrita atômica com a coleção, idempotente. Nada de Voltéria entra em `redeemedAchievementKeys` nesta etapa.

## Passo 4 — App: tela inicial, arena, Rede e códex

1. **Tela inicial:** botão "Voltéria (piloto)" (B4.2), que começa a jornada `volteria` pelo `startNewJourney`, que passa a receber a definição. "Recomeçar" refaz a jornada da `journey.definitionId` atual (hoje volta sempre ao Presente). A dupla no aparelho e o solo com bot funcionam; o remoto continua só com o Presente.
2. **Arena:** medidor **Rede 0–3** no topo, com ícone de raio, distinto do anel de Carga do inimigo. Selo "Sobrecarga" quando o turno está nela, com a regra em uma frase na ajuda contextual. Legível a 360 dp. Fundos e tinta de Voltéria (B4.9); `EnemyVisualRegistry` tem spec para todo `EnemyKind` (teste que percorre o enum).
3. **Resultado e relatório:** em Voltéria, "Voltéria em piloto: sem Diamantes nesta versão" no lugar do valor (B4.3). Os eventos da Sobrecarga aparecem no relatório exportado.
4. **Códex mínimo** (na tela de Coleção, ao lado de "Crônica"): grade local × era (Presente, Voltéria) com o nome do local naquela era, "visto" ou "ainda não visto", os três pivôs com o resultado atual e, quando existe uma variante alcançável pela Crônica atual que o perfil ainda não viu, "há algo novo aqui", sem dizer o quê. Sem jargão (`ach`, chave, eco, snapshot) na tela. Só mostra Voltéria para quem a liberou.
5. Textos novos seguem `guia_de_textos_do_jogo.md` e saem do catálogo; nenhum número repetido na UI.

## Fora do escopo

- Cartas de Voltéria, Alvorada Dupla, ops novas (Etapa 5); loja, `Sku`, `EntitlementStore` (Etapa 6); Narrador, `rede_instavel`/`rede_apagao` em uso, Eco Holográfico, Fuligem (Etapa 7 ou T); bot por utilidade (Etapa 8); paridade de Voltéria (Etapa 9).
- Passado (Era do Molde), Fenda entre eras dentro da jornada, final da lembrança, pivôs escritos por Voltéria (0.7).
- Remoto: protocolo, regras do servidor e salas ficam iguais (J.1, servidor 0.3.0); o servidor só ganha os mapeamentos de compatibilidade da B4.12. A jornada remota não vê Voltéria nem ecos.
- Mudar qualquer número de combate, preço, carta à venda ou valor de conquista do Presente.
- Arte gerada, áudio novo, anúncio, cobrança.

## Como rodar

Windows, sem rede (`--offline`). `--rerun` no fim da linha só reexecuta a última tarefa; para a bateria inteira use `--rerun-tasks`.

```
.\android\gradlew.bat -p android :core:test :server:test :app:testDebugUnitTest --offline --no-daemon --console=plain --rerun-tasks
```

Bateria completa do README, no fim:

```
.\android\gradlew.bat -p android :core:test :server:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --offline --no-daemon --console=plain --rerun-tasks
```

Golden novo (jornada de Voltéria, J.2, bot+bot, solo e dupla, seeds 1–50, com e sem Provas e com Crônicas diferentes no snapshot): gravado uma vez por variável de ambiente, no padrão de `GoldenDigestFiles.kt`, e conferido em seguida sem a variável.

**Aparelho:** AVD `ressonancia_api35` em `.tooling/avd`, SDK em `.tooling/android-sdk`. Defina `ANDROID_HOME`/`ANDROID_SDK_ROOT=.tooling\android-sdk`, `ANDROID_AVD_HOME=.tooling\avd`, `ANDROID_USER_HOME=.tooling\android-user` e passe `-sysdir .tooling\android-sdk\system-images\android-35\default\x86_64`. Em 02/11/2026 o emulador travou na inicialização do WHPX duas vezes; se não subir em 10 min, pare e relate. Se subir: instale por cima de um perfil com o Presente concluído, confira `dumpsys package br.com.ressonancia.prototype | grep versionName` = `0.6.0-dev.4` depois de todo (re)início (o emulador volta ao APK anterior quando cai), rode as classes instrumentadas uma por vez e jogue: liberar Voltéria, uma luta com Sobrecarga, um eco de cada tipo. Diga exatamente o que foi jogado. Sem aparelho, diga "não houve teste em aparelho".

## Regras de trabalho

- O projeto **não é um repositório git**: não rode `git init`, não crie branches nem worktrees. Não apague nada em `.work-backups/`.
- Todos os goldens de `core/src/test/resources/digests/` continuam **idênticos**. Voltéria só acrescenta arquivo novo. Se um antigo divergir, o erro está no código novo.
- Determinismo: nada de aleatório novo; nenhuma iteração sem ordem sobre `Set`/`Map` ao avaliar ecos, montar o códex ou serializar; sem data/hora em arquivo.
- Efeito confirmado uma vez; consequência na transição, nunca no nó.
- Nunca grave perfil vazio por cima de arquivo válido. Nenhum caminho zera Diamantes.
- Não atualize README nem docs de design (fechamento da 0.6.0). **Atualize `docs/ROADMAP.md` e o mapa Floorplan** (passos finais).

## Testes obrigatórios (mínimo)

- **Paridade:** todos os goldens antigos idênticos; refatoração da Guarda central sem mudar nenhum evento; saves J.1/J.2 sem os campos novos byte a byte iguais (`gridMeter` nulo, eras ausentes).
- **Sobrecarga:** cai nos turnos 4, 8 e 12 sem modificador e a cada 2 turnos na Fase 2 da Aurora (sequência de turnos testada); medidor sempre entre 0 e 3; ordem Rede → Carga → revelação no passo 7; +25% só na primeira carta de Ataque de cada herói, dentro do teto; Guarda `g − ⌊g/3⌋` nas cartas, na Ponte Protetora, no Supremo e na prévia de Guarda (o Escudo do Alvorecer só no teste de unidade da função central); Segurança Cromado +5 só na intenção de um turno de Sobrecarga, nunca no turno seguinte; prévia = resolução = bot para cada carta em turno de Sobrecarga; salvar e carregar no meio de um turno de Sobrecarga não muda nada; eventos emitidos uma vez.
- **Peles:** sem Sobrecarga, cada pele = seu perfil (mesma seed), inclusive a Fase 2 e a Carga inicial da Aurora e a Vida e o papel dos Drones; nenhum texto de luta da Aurora diz "Kael"; todo `EnemyKind` tem spec visual.
- **Ecos:** cada eco só com a condição; a opção criada por eco **pode ser confirmada** e leva à consequência certa; todo ato com ecos fica com 1–3 opções e ids únicos; pivô não decidido dá a variante padrão; jornada em curso ignora Crônica alterada por fora; replay idêntico com o snapshot gravado; reescrever a Crônica muda Voltéria só na **próxima** jornada; eco nunca cria fato; jornada remota não vê eco.
- **Economia:** `r(presente)` inalterado; todo evento de Voltéria tem chave; nada de Voltéria credita Diamante, nem as conquistas avulsas; a prévia das opções de Voltéria não promete Diamantes; chaves de cena valem 0 e entram em P; descobertas de Voltéria vão para `codexSeen` e nunca para `redeemedAchievementKeys`.
- **Acesso e app:** sem o final do Presente (e sem "Regras de teste") Voltéria não aparece, nem "Isto muda Voltéria"; com "Regras de teste" Voltéria usa J.2; "Recomeçar" em Voltéria refaz Voltéria; uma jornada de Voltéria salva retoma com o catálogo recém-carregado (processo novo); começar Voltéria com jornada em curso pede confirmação.
- **Servidor:** `LegacyViewCompatTest` verde com os mapeamentos da B4.12; bateria do servidor com 50 testes ou mais, 0 falhas.
- **UI (unit test do ViewModel):** começa a jornada `volteria`; mostra Rede e Sobrecarga; mostra "sem Diamantes nesta versão"; códex marca visto e "há algo novo aqui" conforme a Crônica.
- **Pendências:** P2 (prévia não promete o que não paga), P3 (ids iguais), P4 (as duas mensagens).

## Pronto quando

- Voltéria jogável offline do começo ao fim, solo e dupla no aparelho, com Sobrecarga, peles e ecos lendo a Crônica congelada.
- Códex mínimo na Coleção.
- P1–P4 fechadas.
- Goldens antigos idênticos, golden novo de Voltéria gravado e conferido, bateria completa do README verde.
- `docs/ROADMAP.md` e o mapa Floorplan atualizados.

## Passos finais (obrigatórios, AGENTS.md "Roadmap e mapa")

1. `docs/ROADMAP.md`: linha da Etapa 4 com estado e resultado (testes por módulo, data, aparelho sim ou não), P1–P4 fechadas, pendências novas, decisões B4.x que o autor precisa ver, D5 (pagamento retroativo do piloto) na lista de decisões e "Última atualização".
2. Mapa: `.\scripts\floorplan.ps1 refresh`; `.\scripts\floorplan.ps1 describe` e preencha as descrições dos arquivos novos ou marcados (português, leitor não técnico); reescreva `android/floorplan/recent-work.json` com as tarefas desta etapa (Voltéria, Sobrecarga, ecos, códex, pendências da Etapa 3) e o porquê de cada arquivo; `.\scripts\floorplan.ps1 build`.

## Relatório final (formato obrigatório)

1. Arquivos criados e alterados, com uma linha sobre cada.
2. Decisões B4.x aplicadas e qualquer decisão B nova, com o motivo.
3. Tabela da jornada de Voltéria: ato, local (`siteId`), opções, encontro (pele → perfil), consequências, chaves `ach:` e valores (com `payable = false`).
4. Tabela dos ecos: condição, efeito, texto mostrado antes de confirmar, chave de códex.
5. Números da Sobrecarga e onde estão no catálogo; exemplo de um turno real de Sobrecarga tirado de um teste (Rede, bônus aplicado, Guarda antes e depois).
6. Saída resumida de cada comando gradle (tarefas, testes por módulo, falhas = 0, tempo) e o que foi jogado em aparelho (ou "não houve teste em aparelho").
7. Pedidos de arte para Voltéria (inimigos, fundos dos cinco atos, Rede e Sobrecarga), no formato do guia do Google Flow.
8. O que não foi feito ou não foi verificado.

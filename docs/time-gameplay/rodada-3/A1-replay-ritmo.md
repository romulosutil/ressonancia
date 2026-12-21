# A1 · Replay: ritmo, vibração, mote da Centelha, vitória da dupla, FE-2 e FE-5(1)

20/12/2026. Trilha A1 do Lote 2 (MOB-5 ≡ DS-2 parcial, DS-6, teste da FE-2, FE-5 parte 1). Compilado e testado na JVM; **nada foi instalado nem jogado em aparelho**.

## O que mudou e onde

| Item | Mudança | Arquivos |
|---|---|---|
| MOB-5 · ritmo | `BattleFrame.isMinorBeat` marca os quadros miúdos (movimento na mão, Centelha, Guarda sem carta, fusão). Eles tocam a `MINOR_BEAT_SCALE = 0,5` do tempo base (`baseDurationMs`, a tabela antiga, preservada). Acertos, golpes de inimigo, Supremo, Ressonância, Quebra e morte ficam com o tempo de antes: o clímax não foi alongado. | `ui/CombatPresentation.kt` |
| MOB-5 · tempo do quadro | A conta do quadro (duração, câmera lenta, piso do cut-in e hitstop) saiu da tela para `playbackFrameTiming`, que a tela e a medição usam. `playbackTurnWallMs` soma o turno. | `ui/BattlePlaybackScreen.kt` |
| MOB-5 · segurar acelera | Segurar o dedo no palco do replay toca a 2× (`playbackSpeed`: 2× no mínimo enquanto segura; o botão 1x/2x continua). O rótulo do botão mostra 2x enquanto o dedo está no palco. Vale também para o selo das bênçãos. | `ui/BattlePlaybackScreen.kt` |
| MOB-5 · vibração | `battleHapticsByFrame` decide, por quadro em destaque, um pulso: forte em Supremo, Ressonância, Quebra e morte (inimigo ou herói); leve em acerto Ouro e dano na Vida. Teto de 1 por quadro; o mesmo evento não vibra de novo (o mesmo golpe acertando outro alvo, o mesmo inimigo mordendo o mesmo herói); voltar com "Anterior" não repete. Dispara no impacto, só com o replay tocando. Usa `View.performHapticFeedback` (sem permissão `VIBRATE`; respeita a vibração ao toque do sistema). | `ui/BattleHaptics.kt` (novo), `ui/BattlePlaybackScreen.kt` |
| MOB-5 · interruptor | "Vibração" em Mais › Do seu jeito, ligado por padrão. Mora só no arquivo de preferências (`AppPreferencesSnapshot.hapticsEnabled`), como a dica da Quebra: o save da jornada e o protocolo remoto não mudam. Movimento reduzido (ou animações do sistema desligadas) desliga a vibração. | `persistence/SaveRepository.kt`, `ui/RessonanciaViewModel.kt` (campo, leitura, `setHapticsEnabled`, `preferencesSnapshotOf`), `MainActivity.kt` (`LocalBattleHapticsEnabled` e o callback), `ui/HomeAndAdventureScreens.kt` |
| DS-2 item 3 · mote | `VfxEngine.sparkMoteCarriers`: a Centelha ganha numa fusão não tem quadro próprio (o `SparkGained` não fica em destaque), então o mote pega carona no quadro da fusão. Um mote dourado sai da carta fundida (ou da mão) e pousa no contador "· n/6 U" do herói, na barra do palco. Desenho: `drawUnitRadial(kit.softMoteGold)` + `vfx_hit_sparks` tingido, e um `vfx_arcane_aura` pequeno na chegada, via `rememberVfxRenderKit()`. Sem `Stroke`, sem `drawLine`, sem camada nova de partículas; com movimento reduzido não é desenhado (o contador já mostra o número final). | `ui/vfx/VfxEngine.kt`, `ui/BattlePlaybackScreen.kt` (`SparkMoteOverlay`) |
| DS-6 · vitória | No brasão de vitória do replay: os retratos de Rhen e Ilsa lado a lado sob "VITÓRIA!", entrando das laterais com a entrada do brasão (quem caiu fica esmaecido), e a linha "Momento da luta" sobre o subtítulo já existente ("Ressonância decisiva · N turnos" etc., `victorySubtitlePt` sem mudança). Sem arte nova: retratos `heroPainter(avatar = true)`. | `ui/BattlePlaybackScreen.kt` |
| FE-2 (teste) | O `when` do `project` deixou de ter `else`: cada subtipo de `CombatDomainEvent` aparece num ramo. As listas `STATE_CHANGING_EVENTS` (25) e `CELEBRATION_ONLY_EVENTS` (15) classificam os 40 subtipos, sem mudar comportamento nem o formato dos eventos. | `ui/CombatPresentation.kt` |
| FE-5 (1) | `EnemyRules.specialMitigationPct(enemy, config)` e `EnemyRules.maxSpecialMitigationPct(config)`, do catálogo. A linha do Especial (`specialCutPctPt`) e o resumo do "Golpe quebrado" passam a só formatar. | `core/rules/EnemyRules.kt`, `ui/CombatPlaybackAndHelpComponents.kt`, `ui/CombatPresentation.kt` |

Fora do escopo e sem mudança: cut-in do Supremo em tela cheia, itens 2 e 4 do DS-2 (trilha A2), partes 2 e 3 da FE-5, o motor. A resolução do golpe em `EnemyRules.applyEnemyDamageComponentToHero` ainda faz a conta própria, com o mesmo número; trocar por `specialMitigationPct` fica para quem puder mexer no motor. `FirstMatchTips.kt` (trilha C) e `ContextualHelpAndAssistanceModels.kt` ainda escrevem a fórmula do teto no texto; podem passar a `maxSpecialMitigationPct`.

## Tempo do turno de referência (JVM, 1×)

Medição: soma dos quadros em destaque com a mesma conta da tela (duração × câmera lenta, piso do cut-in, hitstop). "Antes" é a tabela base, preservada em `baseDurationMs`; "depois" é a tabela nova. Bot nos dois lados, ruleset J.4, lutas contra 2 Eco-Lobos e Sentinela de Lasca + Eco-Lobo, sementes 1 a 10 (`ReplayRhythmTest.referenceTurnReplayTimeBeforeAndAfter`). Não inclui pausas, transições de cena nem o tempo de renderização no aparelho.

| | Antes | Depois |
|---|---|---|
| Turno de referência (2 Eco-Lobos, semente 1, turno 1, 15 quadros em destaque) | 10,35 s | 9,05 s |
| Mediana de 55 turnos | 9,73 s | 8,00 s |
| Média | 9,39 s | 7,86 s |
| p90 | 11,59 s | 9,80 s |

A mediana fica no limite superior da meta (7 a 8 s); o turno de referência isolado, com mais fusões e acertos, ainda passa dela. Segurar o dedo corta pela metade o que sobrar.

## Testes

Rodados em 20/12/2026, no checkout compartilhado (com o trabalho das outras trilhas em andamento):

- `:app:testDebugUnitTest`: **511 testes em 75 classes, 0 falhas**. Inclui `VfxStyleGuardrailTest` (4), `DuoBreakViewModelTest` (16), `CombatPresentationTest` (16, 2 novos), `CombatResourcePresentationTest` (3) e o novo `ReplayRhythmTest` (9).
- `:core:test`: **820 testes, 1 falha, 15 ignorados**. A falha é `DerivedProfilesTest.orderCoopEgoNovOnJ4`, de `playtest/DerivedProfiles.kt`, arquivo novo e ainda sem commit da trilha B (BE-3). Não toca o que esta trilha mudou. O novo `SpecialMitigationPctTest` (3) passa.
- `:app:compileDebugAndroidTestKotlin`: compila.
- Testes instrumentados: não rodados (sem aparelho).

Testes novos:
- `ReplayRhythmTest`: miúdos a 50% e todo o resto com o tempo de antes, em 6 lutas de bot; tempos exatos de fusão (700 → 350), Guarda sem carta e Centelha (280 → 140), Ressonância (1050), golpe de inimigo e Quebra (850) intactos; medição antes/depois; `playbackSpeed`; vibração com interruptor e movimento reduzido; teto de 1 por quadro, sem repetir o mesmo evento (mesmo lobo no mesmo herói; golpe Ouro em área vibra 1 vez, não 1 por alvo); morte de inimigo é pulso forte; mote só na fusão que gerou a Centelha.
- `CombatPresentationTest.everyCombatEventSubtypeIsClassifiedForTheProjection` e `celebrationOnlyEventsKeepTheShownState`.
- `core: SpecialMitigationPctTest`: corte = pontos (até o teto) × %, nos rulesets padrão, J.4 e J.5; 0 fora do Especial; 40% no J.5 quebrado.

## Textos novos de UI (para a trilha C consolidar no guia)

- Preferência: **"Vibração"**; explicação: **"Um toque curto nos grandes momentos da luta. Desliga junto com o movimento reduzido."**
- Aviso de falha: **"Falha ao salvar a preferência de vibração."**
- Brasão de vitória: **"Momento da luta"**.
- TalkBack dos retratos: **"Rhen de pé, Ilsa de pé"** / **"… caído"**, **"… caída"**.

## Precisa de aparelho

- Vibração real: intensidade do `LONG_PRESS` (forte) e do `VIRTUAL_KEY` (leve) varia por aparelho; com a vibração ao toque do sistema desligada, nada vibra.
- Capturas do mote (360 e 414 dp, fonte 1,0× e 1,5×): o ponto de chegada é estimado (direita do retrato + 40 dp); conferir que pousa no "· n/6 U". O voo dura cerca de 245 ms em 1×, porque a fusão agora tem 350 ms.
- Captura do brasão de vitória com os retratos (fonte 1,5× e com um herói caído) e `FinishLayoutTest`.
- Segurar para acelerar: conferir que não rouba toques de nada no palco do replay.
- Medir `replayWallMs` e a taxa de "Pular" com a telemetria do MOB-1 antes de dar a meta por cumprida.
- Inspeção visual exigida pelo AGENTS.md para VFX: não feita.

## Correções R3

Aplicadas a partir de `R3-revisao-A1-A2-C.md`:

| Id | O que mudou | Onde |
|---|---|---|
| R-1 | `EnemyRules.specialMitigationPct(intention, points, config)` e `specialMitigationPctForPoints(points, config)`. A versão por inimigo delega a elas. A resolução do golpe (`applyEnemyDamageComponentToHero`) e a linha do evento de Carga (`TurnPlaybackBuilder`) usam essas funções, e a dica de ajuda usa `maxSpecialMitigationPct`. Os números não mudam: o evento de Carga já vinha com os pontos limitados ao teto. Teste novo: `resolvedEspecialAppliesExactlyTheCoreCut` resolve o Especial da Sentinela Ancestral (J.4) com 0, 1 e 2 pontos e confere que o dano recebido é `bruto × (100 − corte) / 100`. `FirstMatchTips.kt` já usava a função (trilha C). | `core/rules/EnemyRules.kt`, `core/rules/TurnPlaybackBuilder.kt`, `core/rules/ContextualHelpAndAssistanceModels.kt`, `SpecialMitigationPctTest` |
| R-2 | Na placa compacta, "(mitig.)" virou "(enfraquecido)", a mesma palavra do TalkBack. `Prova25DAndClarityTest` foi ajustado. A conferência a 1,5× no `LargeFontWordSafeLabelsTest` é instrumentada e não foi rodada. | `CombatPlaybackAndHelpComponents.kt`, `Prova25DAndClarityTest.kt` |
| R-5 | O mote pousa no centro da âncora `ultimate:<HERÓI>` (`sparkMeterAnchorKey`). Sem a âncora, a reserva é a 2ª linha da ficha, +82 dp à direita do retrato; a reserva antiga de +40 dp só vale sem a ficha. O KDoc agora cita "· Centelhas n/6". **Pendente:** o contador mora em `BattlefieldStage.kt`, que é da A2 e eu não podia tocar. Falta uma linha lá, no `WordSafeText(heroBarUltimatePt(...))`: `.onGloballyPositioned { record(sparkMeterAnchorKey(id), it) }` no `modifier`. | `BattlePlaybackScreen.kt` |
| R-7 | `VfxStyleGuardrailTest` ganhou um teste para o VFX novo do lote. `CombatReadyGlow` precisa de `rememberVfxRenderKit()` e de `vfx_blessing_seal`. O corpo do `SparkMoteOverlay` precisa de kit e `drawVfxSprite`. O trecho dos retratos da vitória precisa de `drawVfxSprite` e não pode ter `.border(`. Nenhum dos três pode usar `Stroke(`, `drawLine(` nem `drawCircle(`. | `VfxStyleGuardrailTest.kt` |
| R-12 | O retrato da vitória perdeu o aro `border(CircleShape)`. Atrás de quem está de pé fica um `vfx_arcane_aura` pequeno, dourado, do kit. | `BattlePlaybackScreen.kt` |
| R-15 | O "2x" de segurar o dedo só vale com o replay tocando (`holdBoost && isPlaying`). | `BattlePlaybackScreen.kt` |

Nenhum texto novo além de "(enfraquecido)", que substitui "(mitig.)".

Testes das correções, rodados em 20/12/2026 na trava, com B1, B2, A2 e C ainda em andamento:

- **`:core:test`, filtrado nos goldens e vizinhos: 37 testes em 12 classes, 0 falhas.**
  - Goldens: `BehaviorDigestGoldenTest`, `J4DigestGoldenTest`, `JourneyDigestGoldenTest`, `VolteriaDigestGoldenTest`, `RulesetDigestRegressionTest`, `BotUtilityDigestGoldenTest` e `NarratorDecisionsGoldenTest`.
  - Também: `PlanPreviewGoldenTest`, `GameEngineCharacterizationTest`, `CatalogueTextNumbersContractTest`, `TurnSummaryTest` e `SpecialMitigationPctTest` (4).
- **`:app:testDebugUnitTest`: 514 testes, 1 falha.**
  - A falha é `PlanningGlossaryAndAccessibilityTest.enemyPlateIsOneSentenceWithNameLifeAndIntention`, linha 123. Ela cobre `enemySpriteDescriptionPt` em `EnemySceneVisuals.kt`, que faz parte da R-4 da A2, ainda em edição.
  - Todos os testes desta trilha passam: `ReplayRhythmTest` (9), `VfxStyleGuardrailTest` (5), `Prova25DAndClarityTest` (3), `CombatPresentationTest` (16) e `DuoBreakViewModelTest` (16).
- **`:app:lintDebug`: 1 erro, 36 avisos.**
  - O erro é `ProduceStateDoesNotAssignValue` em `ExportFeedbackPrompt.kt:87`, arquivo da trilha C (R-16).
  - Nenhum erro nem aviso cita os arquivos desta trilha.

## Riscos e notas

- O `when` sem `else` no `project` falha a compilação do app se um subtipo novo de `CombatDomainEvent` entrar sem ser classificado. É de propósito (FE-2), mas as trilhas B precisam saber.
- `KClass.sealedSubclasses` precisa do kotlin-reflect, que o app não tem; o teste lê o atributo `PermittedSubclasses` da JVM, que o Kotlin gera para JVM 17 e lista os mesmos subtipos.

# Trilha A2 (frontend/UX): tela de planejamento

20/12/2026. Base `071e221`, sem commit. Lote 2: UX-6, UX-8, CG-6, DS-2 (itens 2 e 4), DS-5 e os achados A-6 e A-7 da R2 (P41). Só UI: sem regra nova, sem mexer em `android/core`, `RessonanciaViewModel.kt` ou no guia de textos. Nada foi instalado nem jogado em aparelho.

## 1. O que mudou

### UX-6: glossário da tela
- **Botão do Supremo** (`CombatScreen.kt`, `ultimateButtonLabelPt`): enquanto carrega, diz **"Centelhas"** sobre as marcas e "2/6". Com o medidor cheio, "Supremo · Próx. turno". Pronto, "Supremo · N turnos" ("Supremos" se o do parceiro também está pronto).
- **Ficha do herói** (`BattlefieldStage.kt`, `heroBarUltimatePt`): "· 2/6 U" passou a "· Centelhas 2/6", e "· U pronto" passou a "· Supremo pronto".
- **Fila do plano** (`CombatQuickSelection.kt`, `queuedActionTargetPt`): "Alvo 1" passou a ser o nome da placa ("Eco-Lobo 1"). No chefe, vale o nome curto do cabeçalho ("Kael"), porque o epíteto não cabe no chip de 88 dp. O TalkBack do chip lê o mesmo nome.
- **"M grátis" → "Mover grátis"** em `CoopSignals.kt` (dica de Estados), `CombatDecisionDialogs.kt` (motivo e botão) e `CombatTouchDrag.kt` (opções de arraste). Os dois últimos arquivos não tinham dono no lote. Mexi só nas strings.
- **"→" no TalkBack** (`BattleHud.kt`, `enemyIntentionSpokenPt`): a linha de intenção continua mostrando "12 → Rhen", mas é lida como "ataca Rhen com 12". A frase sai do mesmo estado da placa (número anunciado, Fuligem, especial enfraquecido ou corte da J.5).
- **Não feito (outra trilha):** "(mitig.)" → "(enfraquecido)" fica em `compactEnemyIntentionPt`, em `CombatPlaybackAndHelpComponents.kt`, da trilha A1. `Prova25DAndClarityTest` (linhas 51 e 52) afirma "(mitig.)" e precisa mudar junto. O TalkBack já diz "enfraquecido".

### UX-8: acessibilidade do inimigo
- **Placa do inimigo comum** (`BattlefieldStage.kt`, `enemy-life:<id>`): `clickable(onClickLabel = "Escolher alvo", role = Role.Button)`. A descrição da placa ("Eco-Lobo 1, 55 de 55", mais a Guarda quando há) se junta à fala da intenção num único nó: "Eco-Lobo 1, 55 de 55, ataca Rhen com 12".
- **Placa do chefe** (`EnemyStaging.kt`, `BossBarSlot`): mesmo tratamento.
- **Sem regra nova:** os números vêm do estado e da intenção já anunciados.
- **Pendente fora do meu escopo:** o sprite do inimigo (`EnemySceneVisuals.kt:328`, sem dono no lote) continua clicável, sem `onClickLabel` nem `Role`. Ele tem descrição própria, então é uma segunda parada do TalkBack para o mesmo inimigo. A faixa clicável atrás da placa (`BattlefieldStage.kt:409`) não tem rótulo. Para escondê-la do TalkBack seria preciso `invisibleToUser`, que é experimental no BOM 2024.10. Ficou como estava.

### CG-6: sinal "Curar"
- **Filtro na tela** (`CoopSignals.kt`): `visibleCoopPings(offeredPings(combat), rules)` tira "Curar" da janela "Combinar" enquanto `rulesetHealsInCombat(rules)` for falso.
- **Consulta ao catálogo, sem lista fixa:** a função percorre `RulesetCatalogue.cardsFor(config)` (todas as patentes) e `ultimatesFor(config)` e procura a palavra-chave "Cura" ou um texto de efeito que cure ou devolva Vida. O resultado fica em cache por ruleset.
- **Hoje é falso em todos os rulesets.** Uma carta que cure faz o sinal voltar sozinho (há teste com uma carta sintética).
- **`PingType.HEAL` não perdeu valor:** `offeredPings` (trilha A1) e o motor não mudaram. Um "Curar" que chegue do parceiro ou de um save antigo continua com o rótulo "Cura · em breve".

### DS-2, itens 2 e 4: o botão do Supremo
- **Selo (item 2)** (`CombatReadyGlow.kt`, `UltimateReadySeal`): o aro vetorial de 1 dp (`readyGlow`, com `Stroke`) foi removido.
  - No turno em que o Supremo acende (`ultimateLitThisTurn`, ou seja, `READY` com a janela cheia, aberta pelo motor no início do turno), um único `vfx_blessing_seal` entra grande sobre o botão, dentro de um `vfx_arcane_aura` que gira e some, em cerca de 1,1 s. Depois pousa pequeno (20 dp) no canto superior e fica lá enquanto o Supremo estiver pronto.
  - Com movimento reduzido ou num turno posterior, aparece só o estado final.
  - Sprites via `rememberVfxRenderKit()` e `painterResource`. Não há `drawCircle`, `drawLine` nem `Stroke`.
  - O selo não recebe toque nem texto do TalkBack.
- **Marcas (item 4):** o botão mostra 6 marcas de progresso, com as cheias em ouro.
  - **Desvio do pedido:** as marcas são barras e não losangos. Os "três losangos de ação" deixaram de ser ◆ na L1-3 (UX-5), porque o losango é a moeda Diamantes, e hoje são barras arredondadas. Para falar a mesma língua, as marcas do Supremo usam o mesmo desenho, que virou um só composable (`ProgressPips`): retângulos preenchidos, sem contorno nem linha, a 25% quando vazios.
  - A proporção barra/vão das três ações (22 dp, vão de 12%) se mantém nas seis (36 dp).
  - Losango só se o autor quiser: seria `drawPath` preenchido, e a confusão com Diamantes voltaria.

### DS-5: função legível na faixa exposta da mão
- **Ícone maior** (`GameDesignSystem.kt`, `GameCardFace(fanStrip = true)`, usado só pelo leque em `CombatHandComponents.kt`): o ícone pintado `ic_role_*_painted` fica 20% maior (`FAN_ROLE_ICON_SCALE`).
- **Aba da função** (`card-role-tab:<id>`): uma aba pequena na cor da função pende da borda de cima, atrás do ícone. A borda continua no metal do rank. A aba ocupa cerca de 25% da largura e cabe na faixa exposta, que é de 41 a 48 dp em 320 a 414 dp.
- **Nome da carta:** só aparece onde a placa fica inteira (`fanCardShowsTitle`): na última carta do leque e na carta selecionada, que sobe. Nas cobertas, o nome é omitido, porque o catálogo não tem abreviação e o nome não deve ser cortado no meio da palavra. O TalkBack continua lendo o nome completo.
- **Sem mudança de geometria:** a geometria do leque, as faixas de toque e as tags `hand-card:` ficaram iguais. `BattleCardSlot.kt` não precisou mudar.

### P41: A-6 e A-7
- **A-6** (`CombatScreen.kt` + `aimedEnemyForSelection`): o alvo lembrado zera quando a carta selecionada muda ou é desmarcada (`LaunchedEffect(selectedPhysicalCardId)`).
- **A-7** (`quickCardEffectSummaryPt`): quando todos os alvos têm o mesmo dano e nenhum foi escolhido, "+N c/ sinc." e "quebra Guarda" só aparecem se forem comuns a todos os candidatos. Se não forem, o resumo fica neutro e cada ◎ mostra o seu.

## 2. Textos novos ou alterados (para a trilha C consolidar no guia)

| Onde | Antes | Agora |
|---|---|---|
| Botão do Supremo, carregando | "Supremo" / "2/6" | "Centelhas" / 6 marcas + "2/6" |
| Ficha do herói | "· 2/6 U" / "· U pronto" | "· Centelhas 2/6" / "· Supremo pronto" |
| Fila do plano | "Alvo 1" | nome da placa ("Eco-Lobo 1"); chefe: "Kael" |
| Ler carta, motivo | "M grátis: …" | "Mover grátis: …" |
| Ler carta, botão | "Mover · M grátis" | "Mover grátis" |
| Arraste, escolha | "Mover com M grátis" / "… · M grátis" | "Mover grátis" / "… · Mover grátis" |
| Ajuda "Proteção e controle" | "Fuligem tira seu M grátis…" | "Fuligem tira seu Mover grátis…" |
| TalkBack, intenção | "12 → Rhen" | "ataca Rhen com 12"; "… e aplica Fuligem"; ", enfraquecido"; ", corte de 40%"; "ganha 6 de Guarda"; "fortalece os próximos golpes em N"; "ganha N de Carga"; "intenção cancelada" |
| TalkBack, placa | — | "Eco-Lobo 1, 55 de 55[, 6 de Guarda]" + intenção; ação "Escolher alvo"; morto: "Eco-Lobo 1, vencido" |
| Combinar | "Curar" listado | "Curar" oculto enquanto nenhuma carta cura |

## 3. Testes

- **`:app:testDebugUnitTest`: 511/511 em 75 suítes, 0 falhas, 0 ignorados** (20/12/2026, com o checkout compartilhado e as outras trilhas em andamento). `:app:compileDebugAndroidTestKotlin` compila. Não rodei nada instrumentado, porque não havia aparelho.
- **Nova suíte JVM `PlanningGlossaryAndAccessibilityTest` (12 testes):**
  - UX-6: rótulos do botão e da ficha; fila com o nome da placa e do chefe; "→" lido como "ataca"; ausência de "M grátis" nos arquivos da tela.
  - UX-8: a frase única "Eco-Lobo 1, 55 de 55, ataca Rhen com 12".
  - CG-6: oculto nos rulesets reais; volta com uma carta que cura; o enum continua intacto.
  - DS-2: o selo acende só no turno de acender, e o movimento reduzido mostra o estado final; as marcas mantêm a proporção das três de ação; varredura de fonte sem `Stroke`, `drawLine` nem `drawCircle` em `CombatReadyGlow.kt`.
  - DS-5: escala de 20% e nome só onde a placa aparece inteira.
  - A-6 e A-7, com alvos mistos e com extras comuns.
- **Testes de regressão:**
  - `VfxStyleGuardrailTest`: 4/4.
  - `TargetNumberAndSignalsTest`: 6/6.
- **Instrumentados escritos, ainda não rodados:**
  - `PlanningGlossaryUiTest` (novo, 5 testes): placa como botão "Escolher alvo" a 1,0× e 1,5×; "Centelhas" com as marcas e a fila nomeando o inimigo a 1,5×; selo pintado com o Supremo pronto; leque com abas e um só título.
  - `LargeFontWordSafeLabelsTest` (+2): nome do inimigo na fila, com palavras inteiras, a 1,0× e 1,5×.
  - `FinishLayoutTest`: o laço de sinais passou a excluir "Curar" e verifica que ele não aparece.

## 4. O que depende do aparelho (P38)
- Capturas em 360 dp a 1,0× e 1,5×:
  - barra inferior com "Centelhas" + 6 marcas + "2/6": a 1,5× o texto pode encolher pelo `WordSafeText`; a barra continua com 52 dp mínimos;
  - selo pousado e animação de acender;
  - leque com abas e ícones maiores, também em tons de cinza (§8);
  - "· Centelhas 2/6" na ficha do parceiro (encolhe a 1,5×);
  - fila com "Eco-Lobo 1".
- TalkBack: uma parada por placa, com "Escolher alvo"; intenção lida como "ataca"; o sprite e a faixa deixaram de ser paradas (R-4, §5); conferir no aparelho.
- Rodar no aparelho `PlanningGlossaryUiTest`, `LargeFontWordSafeLabelsTest`, `FinishLayoutTest`, `ApprovedCombatLayoutTest`, `GameplayClarityTest` e `PortraitAndAlignmentTest`.

## 5. Correções R3 (`R3-revisao-A1-A2-C.md`)

### R-4: uma parada do TalkBack por inimigo
- **Sprite** (`EnemySceneVisuals.kt`): quando o inimigo pode ser escolhido, o sprite usa `clearAndSetSemantics {}` antes do `clickable`.
  - O toque e a tag `enemy-sprite:` continuam.
  - A parada única é a placa ("Escolher alvo") ou a barra do chefe.
- **Sprite no replay** (sem toque): o sprite descreve o inimigo por extenso, com `enemySpriteDescriptionPt`, e não lê mais "→".
- **Faixa larga** atrás da placa (`BattlefieldStage.kt`): também usa `clearAndSetSemantics {}` antes do `clickable`.
- **Árvore unmerged:** conferi no bytecode do Compose UI 1.7.5 que ela mantém os filhos apagados. As buscas dos testes por `enemy-ground-contact`, `enemy-shadow` e `enemy-charge-ring` (com `useUnmergedTree = true`) seguem válidas.
- **Testes por descrição:** nenhum teste procurava o sprite pela descrição. Todos usam a tag.

### R-8: limite de sinais numa fonte só
- **Constante:** `CoopSignalsCatalogue.MAX_PINGS_PER_PLAN = 2`, em `CoopSignals.kt`, na UI.
  - Fica fora do core porque o core está fechado para esta trilha.
  - Ao mover para o core, basta trocar o import.
- **Quem lê:** o VM (`togglePing`, edição mínima com a trava) e a janela "Combinar" (`coopSignalsIntroPt()`).
- **Pendente:** `FirstMatchTips.kt:53` ainda usa `BotUtilityCatalogue.MAX_PINGS`. O arquivo é da trilha A1/C e não mexi nele; a dica deve passar a ler `CoopSignalsCatalogue.MAX_PINGS_PER_PLAN`.

### R-9: nome do alvo na fila
- O alvo da fila não corta mais no primeiro ",".
- Chefe: `EnemySkinCatalogue.shortNamePt(kind)` (ex.: "Kael").
- Demais inimigos: o nome inteiro da placa.

### R-10: restos do glossário antigo
- Corrigidos os cenários de referência em `HomeAndAdventureScreens.kt` (tabela abaixo).
- O arquivo entrou na varredura do teste, que agora também procura "U pronto".
- **Mantido:** o brasão de rank "U" das cartas de Supremo (`GameDesignSystem.kt:73`). É um emblema de 6 a 8 sp e o TalkBack o lê como "Supremo".

### R-11: o sinal "Curar" sai do modelo de efeitos
- **Regra nova:** `rulesetHealsInCombat` compila cada carta do ruleset, em todos os ranks, com `LegacyCardCompiler`, as mesmas operações que o motor executa. Depois classifica cada `EffectOp` com `restoresHeroVida()`.
- **Classificação exaustiva** (`when` sem `else`): uma operação nova no core quebra a compilação até ser classificada. Assim, uma cura futura não passa despercebida.
- **O texto PT não decide mais:** saíram as regex.
- **Supremos:** o `UltimateDefinition` só tem campos de dano, Guarda e Carga, então não pode curar.
- **Plano antigo:** um "Curar" que já está no plano (save antigo) volta a aparecer na janela, para poder ser retirado.
- **Pendente (core, próximo lote):** uma operação de cura de verdade em `EffectOp`. Hoje nenhuma operação cura, então o sinal fica oculto em todos os rulesets.

### R-14: o selo do Supremo não reacende
- O acendimento fica marcado por herói e turno (`ultimateSealPlayKey`) num `rememberSaveable` da `CombatScreen`, acima da barra.
- O selo chama `onLit` ao terminar a animação.
- Ao voltar para o herói na dupla local, aparece só o estado final.

### R-5 (parte da A2): âncora do mote
- O medidor da ficha do herói ("· Centelhas n/6", `WordSafeText` em `BattlefieldStage.kt`) registra os próprios limites em `record(sparkMeterAnchorKey(id), it)`.
- A chave é a mesma da A1 (`ultimate:<HERO>`). O mote da Centelha pousa no centro desse texto e usa os +40 dp só como reserva, conforme o código da A1.

### Textos novos ou alterados
| Onde | Antes | Agora |
|---|---|---|
| Cenário de referência (Início) | "Aproxime dois Impactos com M grátis…" | "Aproxime dois Impactos com Mover grátis…" |
| Cenário de referência (Início) | "Rhen e Ilsa começam com U pronto (6/6 Centelhas)…" | "Rhen e Ilsa começam com Supremo pronto (6/6 Centelhas)…" |
| Janela "Combinar" | "Mande até 2 sinais…" (fixo) | mesmo texto, com o número vindo de `MAX_PINGS_PER_PLAN` |
| Sprite no replay (TalkBack) | "Eco-Lobo 1, 55 de 55 Vida, 0 Guarda. 12 → Rhen" | "Eco-Lobo 1, 55 de 55, ataca Rhen com 12" (mais ". " e a linha da Quebra em Dupla, se houver) |
| Sprite e faixa no planejamento (TalkBack) | duas paradas a mais | nenhuma (a placa é a única) |
| Fila, chefe | "Kael" (cortado na vírgula) | "Kael" (`shortNamePt` do catálogo) |

### Testes e verificação (20/12/2026, JVM; nada rodado em aparelho)
- **`:app:testDebugUnitTest`:** 514/514 testes em 75 suítes, 0 falhas, 0 ignorados.
- **`PlanningGlossaryAndAccessibilityTest`:** passou de 12 para 13 testes.
  - Teste novo: `signalLimitHasOneSource`.
  - Ganharam asserções: R-4 (descrição sem "→" e `clearAndSetSemantics` antes do `clickable`), R-9 (nome com vírgula inteiro, sem `substringBefore(',')`), R-10, R-11 (texto não decide, classificador injetável, sem `Regex(`/`effectTextPt`, "Curar" já escolhido continua listado) e R-14 (`alreadyLit`, chaves por herói e turno, `rememberSaveable`).
- **`:app:compileDebugAndroidTestKotlin`:** ok.
- **Instrumentado (escrito, não rodado):** `PlanningGlossaryUiTest` agora conta um só nó com "Escolher alvo" por inimigo vivo, verifica que nenhum nó `enemy-*` lê "→" e que o sprite não tem ação de clique.
- **`:app:lintDebug`:** 0 erros e 0 avisos nos arquivos da A2 e nos que toquei.
  - Na primeira rodada, o build falhou por 1 erro fora da A2: `ExportFeedbackPrompt.kt:87`, do trabalho de PR-2/R-16.
  - Na rodada final (23h, já com a âncora da R-5), o lint terminou com 0 erros e os testes com 514/514.

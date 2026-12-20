# Rodada 2 · Trilha A (frontend) · L1-1 e L1-3

20/12/2026. Implementação dos itens L1-1 (UX-2 com a correção A8) e L1-3 (UX-3 ajustada e UX-5) aprovados em `rodada-1/00-revisao.md` §2. Não houve commit, branch nem worktree. Não mexi em `android/core`, `android/server`, `RessonanciaViewModel.kt`, ROADMAP, README nem Floorplan.

## O que mudou

Caminhos relativos a `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/`.

### L1-1 · Número no alvo

- **`CombatQuickSelection.kt`**
  - `EnemyTargetOutcomePt` e `enemyTargetOutcomePt(preview)` só formatam o `LegalEnemyTargetPreview` do motor:
    - `"−8"`, ou `"−8 · cai"` quando `willDefeatEnemy`;
    - `"10 no fim"` para golpe adiado sem dano imediato;
    - `null` sem número, e o chip continua só com o ◎.
  - `enemyTargetOutcomesPt(options, legalIds)` monta o mapa por inimigo, apenas para os alvos legais.
  - `quickCardEffectSummaryPt` recebeu `targetEnemyId` e `legalEnemyIds` e escolhe o número assim (correção A8):
    1. o alvo escolhido;
    2. senão, o único alvo legal;
    3. senão, a faixa `"6 a 8 de dano"` quando os valores diferem.
  - Nunca usa mais o primeiro inimigo por padrão. `QuickCardSelection` repassa os dois parâmetros.
- **`EnemySceneVisuals.kt`**
  - `EnemyTargetChip` recebe `outcome` e mostra `"◎ −8 · cai"` com `WordSafeText` de 1 linha: o texto encolhe para caber na faixa e não corta.
  - O TalkBack lê "Escolher alvo, 8 de dano, cai" (`clearAndSetSemantics`).
  - Funções puras `enemyTargetChipTextPt` e `enemyTargetChipDescriptionPt`. A tag `enemy-target-chip:<id>` continua a mesma.
- **`BattlefieldStage.kt`**: novo parâmetro `enemyTargetOutcomes`, repassado ao chip junto ao ◎ (posição e desenho mantidos).
- **`CombatScreen.kt`**
  - Uma única avaliação da carta mirada (arrastada ou selecionada), em `aimingOptions`, alimenta `selectableEnemyIds` e o mapa de números.
  - No remoto, o número só vem de `remote.data.cardEvaluations`. Sem esse dado não há chip nem número.
  - A dica do arraste passou a dizer "Atacar · Eco-Lobo 1 · −8 · cai".
  - O novo estado `aimedEnemy` guarda o inimigo tocado quando o toque não decidiu a jogada (mais de uma escolha), e o resumo rápido usa esse alvo.

### L1-3 · Sinais à vista e botão honesto

- **`CombatScreen.kt`**
  - **"Combinar" saiu do menu ☰.**
    - O novo `CombatSignalsButton` (tag `combat-signals`, altura de 56 dp ou mais pelo `GameOutlinedButton`) fica na faixa fixa de controles do plano, acima da fila. Ali ficam as dicas e o "Ação N · escolha uma carta".
    - Mostra "Combinar · N" quando o herói escolheu sinais.
    - TalkBack: "Combinar com a dupla, 1 sinal escolhido".
    - Some com o herói caído e quando um espaço de ação está aberto (fica o "Cancelar"). Com o plano bloqueado no remoto, fica desabilitado.
    - O parâmetro `onOpenPings` do cabeçalho foi removido.
  - **Botão de confirmar honesto.**
    - Função pura `combatConfirmLabelPt`, com 4 casos:

      | Plano | Rótulo | Estilo |
      |---|---|---|
      | Vazio | "Passar a vez" | `GameActionEmphasis.SECONDARY`, a placa de ardósia |
      | Com ação paga | "Lutar" | PRIMARY |
      | Só o mover grátis | "Confirmar" | PRIMARY |
      | Herói caído ou espera remota | rótulo anterior | PRIMARY |

    - O estilo fica exposto em `CombatConfirmEmphasisKey` (semântica de teste).
  - **Pips sem ◆.**
    - Barras verticais arredondadas (`drawRoundRect`), na cor de conteúdo do botão.
    - A descrição continua "N ações disponíveis".
  - **Tela de passar o aparelho** (dupla local): recebe os sinais públicos de quem planejou primeiro.
  - **Código morto apagado:** `HeroesAndPartnerBar` (antiga `:1329`, confirmada sem chamada pelo revisor, afirmação 8).
- **`HomeAndAdventureScreens.kt`** (`PassDeviceScreen`, antiga `:603`)
  - Novos parâmetros opcionais `signalsFromHero` e `signalLinesPt`.
  - Painel `pass-device-signals` com "Rhen sinalizou" e uma linha por sinal. As outras chamadas não mudam.
- **`CoopSignals.kt`**
  - `partnerSignalLinesPt(PartnerPublicState)`: pings e pedido de Elo, só do estado público.
  - `partnerSignalChipPt`: "Vou atacar +1", e o TalkBack lê "Rhen sinalizou: Vou atacar, Vou proteger".
- **`BattlefieldStage.kt`**
  - Novo parâmetro `partnerSignal`: chip `partner-signal-chip` no canto superior esquerdo do bloco do parceiro.
  - O marcador do Especial continua no canto direito.
  - Só aparece no planejamento, sem reprodução nem vitória.
  - Na prática aparece na dupla local (o 2º jogador vê o 1º) e no remoto. No solo o bot planeja depois, então o chip não aparece (MOB-2 fica fora).

## Decisões tomadas

1. **Lugar do "Combinar".** Ficou na faixa fixa de controles do plano, não ao lado de "Plano" na barra inferior. Em 360 dp com fonte 1,5×, a barra inferior (Supremo 96 dp + Plano + confirmar) não comporta mais um botão sem esmagar "Passar a vez". No cabeçalho, o botão encolheria a barra do chefe. A faixa escolhida tem altura fixa (a mão não se move) e continua na tela principal, fora do ☰.
2. **Sentido de "Passar a vez".** Segui a UX-5 aprovada: o rótulo vale para o **plano vazio**. A dupla local, quando o 1º jogador tem ação, continua com "Lutar". Se o orquestrador quis dizer "quando o turno passa ao parceiro na dupla local", isso é uma decisão a confirmar: o texto atual não mente, porque o plano com ação vai para a luta.
3. **Texto do guia.** O guia diz "Passar turno" (linha 68) e a revisão aprovou "Passar a vez". Usei "Passar a vez". O guia precisa ser alinhado; não o editei.
4. **"Confirmar"** (só o mover grátis) ficou dourado, como antes: há uma ação, embora sem custo.
5. **Chip do herói ("+6 Guarda")** não entrou. O `CardActionEvaluation` não traz a Guarda prevista por aliado como dado estruturado; ela só aparece dentro de `playConsequencePt`, e tirar o número do texto seria frágil. O alvo herói continua com "Alvo" (ver pendências).
6. **Faixa no resumo.** Com vários alvos legais, valores diferentes e nenhum alvo escolhido, o resumo mostra "X a Y de dano". Cada chip mostra o seu número.

## Testes adicionados ou ajustados

- **Novo JVM** `app/src/test/.../ui/TargetNumberAndSignalsTest.kt`, com 5 testes:
  - o chip é igual ao `predictedReceivedDamage` de cada alvo, com 2 e 3 Eco-Lobos (o último com 1 de Vida, para que "cai" venha do `willDefeatEnemy` do motor), e o TalkBack também;
  - o ◎ fica sem número quando não há dano, e só os alvos legais recebem número;
  - o resumo rápido segue o alvo escolhido, o único alvo legal e a faixa, nunca o primeiro inimigo;
  - o botão "Passar a vez" é secundário só com o plano vazio, "Lutar" e "Confirmar" são principais, e nenhum rótulo tem ◆;
  - os sinais do parceiro vêm só do estado público, e o plano secreto não aparece.
- **Novo instrumentado** `app/src/androidTest/.../ui/TargetNumberAndSignalsUiTest.kt`, com 6 testes em 360 dp:
  - chip igual ao motor na vila (2 lobos);
  - 3 inimigos a 1,0× e a 1,5×: chip igual ao motor, "cai" e chip dentro da faixa do inimigo;
  - "Combinar" de 48 dp ou mais dentro da tela, "Passar a vez" secundário sem texto cortado, "Lutar" principal após uma ação, pips 3→2 e "Combinar · 1" após um sinal, a 1,0× e a 1,5×;
  - dupla local: sinais de quem planejou primeiro na tela de passe e no chip junto ao retrato.
- **Ajustados:**
  - `ApprovedCombatLayoutTest`: verifica `combat-signals` com 48 dp, "Passar a vez" secundário, e que "Combinar" saiu do ☰.
  - `FinishLayoutTest` e `DuoBreakCaptureTest`: abrem os sinais por `combat-signals` em vez do menu.

## Resultados dos comandos Gradle

Todos rodaram em `android/` com a trava compartilhada.

| Comando | Resultado |
|---|---|
| `:app:testDebugUnitTest --tests '*TargetNumberAndSignalsTest*' --tests '*VfxStyleGuardrailTest*'` | BUILD SUCCESSFUL. `TargetNumberAndSignalsTest`: 5 testes, 0 falhas. `VfxStyleGuardrailTest` verde. |
| `:app:testDebugUnitTest` (completo) | BUILD SUCCESSFUL. 70 classes, **463 testes, 0 falhas, 0 erros, 0 ignorados** (relatórios das 10:57). |
| `:app:assembleDebugAndroidTest` | BUILD SUCCESSFUL. O APK de teste instrumentado compila, incluindo os testes novos e ajustados. |
| `:app:lintDebug` | BUILD SUCCESSFUL. **0 erros, 36 avisos**, nenhum nos arquivos tocados por mim. |

A primeira tentativa falhou em `persistence/SaveRepository.kt:284`, arquivo de outro trabalhador (trilha C). Esperei e repeti sem tocar nele.

## O que NÃO foi verificado

- **Nenhum teste instrumentado foi executado.** Não usei aparelho nem emulador, conforme a instrução. Os 6 testes novos e os 3 ajustados só foram **compilados**.
- **Nenhuma captura foi gerada nem inspecionada.** As capturas a 1,0× e 1,5× (`l1-evidence/*.png`) precisam rodar no emulador. O encaixe do botão em 360 dp a 1,5× foi estimado pelo layout e coberto por asserções que ainda não rodaram.
- Não rodei `:core:test` nem `:server:test`, porque não toquei nesses módulos. Os 18 goldens também não foram conferidos por mim.
- Não joguei a build.

## Pendências

1. Rodar `TargetNumberAndSignalsUiTest`, `ApprovedCombatLayoutTest`, `FinishLayoutTest`, `DuoBreakCaptureTest`, `DirectTargetInteractionTest` e `PolishV2LayoutTest` (chips em 3 inimigos) no emulador. Depois, inspecionar as capturas em 360 dp a 1,0× e 1,5×, com atenção para:
   - a faixa de controles do plano com dica, "Combinar" e "Cancelar" juntos;
   - o chip encobrindo o sprite.
2. **Core (backend):** para o chip "+6 Guarda" nos heróis, o `CardActionEvaluation` precisa de um campo estruturado com a Guarda prevista por aliado. Por exemplo, `allyTargetPreviews: List<{heroId, predictedGuardGain}>`, calculado pelo `HeroGuardRules.guardGainFor` que já existe.
3. Alinhar `guia_de_textos_do_jogo.md` (linha 68, "Passar turno" → "Passar a vez"; linha 62, "ações restantes" × descrição "ações disponíveis").
4. Confirmar a decisão 2 ("Passar a vez" só com o plano vazio).
5. ROADMAP e Floorplan ficam com o orquestrador. Arquivos tocados:
   - `CombatScreen.kt`
   - `BattlefieldStage.kt`
   - `CombatQuickSelection.kt`
   - `EnemySceneVisuals.kt`
   - `CoopSignals.kt`
   - `HomeAndAdventureScreens.kt`
   - os 2 testes novos e os 3 testes ajustados
6. **Fim de linha do `CombatScreen.kt`.** O blob no git usa CRLF. Uma edição intermediária converteu o arquivo para LF e eu restaurei o CRLF. O diff final é só do conteúdo (+102/−160).

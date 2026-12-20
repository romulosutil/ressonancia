# Rodada 2 · Revisão R2 · Trilha A (UI de L1-1, L1-2, L1-3, L1-6) e Trilha D (sonda L1-5)

20/12/2026 · Revisor do time de gameplay · Base `9657b15`, mudanças sem commit. Conferi o código e os testes, não só os relatórios `A-frontend-L1-1-L1-3.md`, `A2-frontend-L1-2-L1-6-ui.md` e `D-sonda-de-decisoes.md`. As trilhas B e C já foram aprovadas em `R1-revisao-B-C.md` e ficaram fora desta revisão.

## Veredito

| Item | Veredito |
|---|---|
| **L1-1** · número no alvo e resumo pelo alvo escolhido | **APROVADO** (achados baixos A-6 e A-7, sem bloqueio) |
| **L1-3** · "Combinar" na tela, sinais no passe, "Passar a vez"/"Lutar", pips sem ◆, remoção de `HeroesAndPartnerBar` | **APROVADO COM CORREÇÕES**: A-2 (média) |
| **L1-2 UI** · fantasma `enemy-projected:<id>`, "Cai antes de agir · evita N", ameaça na ficha | **APROVADO COM CORREÇÕES**: A-3 (média, guia de textos) |
| **L1-6 UI** · linha "Depois: …" com condicional | **APROVADO COM CORREÇÕES**: A-1 (média) e A-3 (média) |
| **Trilha D · L1-5** · sonda de decisões | **APROVADO** (achados baixos D-1 a D-3, só no texto do relatório) |

Nenhum achado alto. Nenhum item fica pronto antes da verificação em aparelho (§5).

## 1. Trilha A: o que conferi

| Critério | Resultado | Onde |
|---|---|---|
| Nenhuma regra ou cálculo na UI | **OK.** O chip formata `LegalEnemyTargetPreview.predictedReceivedDamage`/`willDefeatEnemy`/`delayedDamage`. A linha "Seu plano" lê `EnemyPlanOutcome` (`hpLost`/`guardLost` são getters do core). A ameaça vem de `PlanOutcomeRules.announcedThreatOn` e `threatAfterPlan`, e o prenúncio de `EnemyForecast`. A faixa "6 a 8 de dano" é só mín./máx. dos números do motor. A UI não soma dano. | `CombatQuickSelection.kt:115-131`, `PlanFieldPresentation.kt`, `CombatScreen.kt:211-228` |
| Memoização sem recalcular o motor por quadro | **OK, com ressalva (A-5).** `planOutcome`, ameaças, prenúncio e opções da carta mirada ficam em `remember`. Nada roda durante o arraste, porque `combat` não muda. Mas o plano mora dentro de `combat` (`currentPlan = combat.planFor(...)`, `CombatScreen.kt:193`), então `remember(combat)` refaz `EnemyForecast.forecast` a cada edição do plano. O A2 diz que ele é "guardado só pelo estado do turno", e isso não é verdade. | `CombatScreen.kt:223` |
| Remoto oculto sem dado remoto | **OK.** `planOutcome` é `null`, as ameaças ficam vazias e o prenúncio é `emptyList()` com `remote != null`. O chip do alvo só usa `remote.data.cardEvaluations`. O chip do parceiro usa `PartnerPublicState`, que é público. Não há teste de sala remota. A leitura do código basta. | `CombatScreen.kt:213-223, 348-353` |
| TalkBack e alvos de 48 dp | **OK.** `clearAndSetSemantics` traz a frase completa em chip, linha do plano, prenúncio, ameaça e chip do parceiro. "Combinar" usa `heightIn(min = 48.dp)` (o `GameButton` tem 60 dp). O painel do passe usa `mergeDescendants`. Os chips não são interativos. | `BattleHud.kt`, `CombatScreen.kt:1571-1584` |
| Texto conforme o guia | **Parcial (A-3).** Só a linha 68 ("Passar a vez") entrou no guia. Faltam "Combinar", "Seu plano: …", "Cai antes de agir · evita N", "Intenção cancelada", "N anunciado" / "A→B anunciado", "Depois: …" com as três condições e "com seu plano", "golpe carregado em N turnos", "◎ −N · cai", "N no fim", "X a Y de dano", "Rhen sinalizou" e "Pede Elo na ação N". As escolhas de palavra seguem o guia: "Seu plano" aplica a regra "a jogada do parceiro ainda pode mudar", e "anunciado" não vira previsão de dano. | `guia_de_textos_do_jogo.md:58-77` |
| VFX só pelo kit | **OK.** Não há selo, medalhão nem explosão novos. O fantasma é um `drawRect` sobre a barra de HUD, e os pips são `drawRoundRect` dentro do botão. `VfxStyleGuardrailTest` passou 4/4. | `EnemyStaging.kt:424-445`, `BattlefieldStage.kt:857-874` |
| O prenúncio nunca afirma o que o motor marca como incerto | **Uma falha (A-1).** O caminho comum está certo: `isCertain == false` gera itálico e " · se …" com todas as ressalvas distintas. O caminho "com seu plano" descarta as demais ressalvas. | `PlanFieldPresentation.kt:87-118` |
| Código morto removido | **OK.** `HeroesAndPartnerBar` era `private`, um `grep` em `android/` não acha nenhuma referência, e o módulo compila. O item "Combinar" do ☰ e o `onOpenPings` saíram juntos. `ApprovedCombatLayoutTest` passou a exigir que "Combinar" apareça uma única vez. | `CombatScreen.kt` (diff −123 linhas) |
| Os testes provam comportamento | **Na JVM, sim.** O chip é comparado com `predictedReceivedDamage` para 2 e 3 lobos, e o "cai" vem de `willDefeatEnemy` com o lobo a 1 de Vida. O resumo segue o alvo, o único legal ou a faixa, nunca o primeiro inimigo. Há os 4 casos do botão, os sinais só do estado público, um plano real contra 3 lobos comparado ao motor e o prenúncio incerto comparado à condicional. **Lacunas:** nenhum teste cobre `ownPlanCancels` com mais de uma ressalva (A-1), e nenhum teste cobre o filtro "inimigo que cai sem prenúncio" do `CombatScreen`, que só existe no `PlanFieldUiTest` instrumentado. Os 10 testes instrumentados novos ou ajustados não rodaram nesta revisão. | `TargetNumberAndSignalsTest.kt`, `PlanFieldPresentationTest.kt` |

## 2. Achados da trilha A

### Média

- **A-1 · O "com seu plano" do prenúncio descarta as outras ressalvas do motor.**
  - **Onde:** `PlanFieldPresentation.kt:90-100`.
  - **O que acontece:** com `ownPlanCancels` e uma alternativa `CONTROL`, a linha usa `control.next` e troca **todas** as condições por "com seu plano". Num elite (Lobo Alfa na J.5, Sentinela), o motor também lista `CHARGE_CUT` e às vezes `CALLER_FALLS`. Ele avisa (`EnemyForecast.kt`, KDoc de `IntentionForecast`) que combinações de duas ressalvas não são calculadas, e que nesse caso o prenúncio não é certo. A tela mostra "Depois: X · com seu plano" como se a única condição fosse o plano, então a linha afirma mais do que o motor garante.
  - **O itálico continua certo:** `certain = forecast.isCertain` vale `false`.
  - **Correção pedida:** no ramo `control != null`, acrescentar as ressalvas restantes, ou seja, todas menos `CONTROL` ("com seu plano e se a Carga não for cortada"). Também vale trocar por um texto neutro quando houver outra ressalva, já que o motor não calcula a combinação.
  - **Teste:** um JVM com `IntentionForecast` contendo `CONTROL` + `CHARGE_CUT` e `ownPlanCancels = true`, exigindo as duas condições.
  - **Observação:** tratar a Quebra em Dupla e a matilha dispersa como `CONTROL` está certo. `resolveEnemyActions:505` trata `isControlledThisTurn` e `isCancelled` pelo mesmo ramo (pula e limita a Carga do elite a 2).

- **A-2 · O chip de sinal do parceiro cobre o nome do parceiro.**
  - **Onde:** `BattlefieldStage.kt:684-692`, com `Alignment.TopStart`, `offset(y = -7.dp)` e `fillMaxWidth(.62f)`.
  - **O que acontece:** na captura parcial `raw2/l1-3-chip-do-parceiro.png` (Kael, dupla local), "Vou atacar +1" fica por cima da metade superior de "Ilsa". O nome é a âncora do alvo "Apoiar" e da leitura de Vida.
  - **Correção pedida:** levar o chip para fora da linha do nome (acima do bloco, ou ao lado do retrato) e acrescentar no `TargetNumberAndSignalsUiTest` uma asserção de que `partner-signal-chip` não cruza o texto do nome.
  - **Ressalva:** a evidência é parcial (§4) e precisa ser confirmada no aparelho.

- **A-3 · O guia de textos não traz os textos novos** (lista em §1, linha "Texto conforme o guia").
  - O A2 registra isso como pendência 4, mas os itens não ficam prontos sem o guia, que é a fonte vigente de texto (AGENTS.md: "Direção de arte e textos seguem a mecânica vigente").
  - **Correção pedida:** uma tabela "Leitura do plano e prenúncio" em `guia_de_textos_do_jogo.md` (§ "Textos da tela e dos estados"), com cada texto visível, a frase do TalkBack e a regra "anunciado ≠ previsto".
  - Aproveitar para alinhar a linha 62 ("ações restantes") à descrição dos pips ("ações disponíveis").

### Baixa

- **A-4 · Relatório A2 diferente do código.** O A2 §1 diz que a ficha mostra "24 anunciado · 2 inimigos". O código mostra só "24 anunciado", e "2 inimigos" vai para o TalkBack (`PlanFieldPresentation.kt:59-73`, decisão comentada no código). A decisão é razoável. O relatório deve ser corrigido.
- **A-5 · Chave larga do prenúncio.** `remember(combat)` (`CombatScreen.kt:223`) refaz `EnemyForecast.forecast` a cada edição do plano. São até cerca de 6 projeções por alternativa e por inimigo. O custo é por toque, não por quadro, e é aceitável hoje. A chave poderia ser `combat.copy(planRhen = HeroTurnPlan(RHEN), planIlsa = HeroTurnPlan(ILSA))`, ou inimigos + heróis + turno, se o Perfetto acusar custo.
- **A-6 · Alvo lembrado pode ficar velho.** `aimedEnemy` (`CombatScreen.kt:369`) só zera na troca de turno ou de herói. Basta desmarcar a carta e marcar de novo por toque simples para o resumo voltar a mostrar o alvo antigo (`CombatScreen.kt:709`). Convém zerar quando `selectedPhysicalCardId` mudar.
- **A-7 · Extras do resumo tirados do primeiro alvo.** Quando todos os alvos legais têm o mesmo dano e nenhum foi escolhido, `sync` e "quebra Guarda" vêm do primeiro candidato (`CombatQuickSelection.kt:150`), e podem variar por alvo (Guarda diferente). É raro, mas contraria a A8 no detalhe.
- **A-8 · Prenúncio diminuído no rótulo do Alfa.** Na captura `raw3/l1-6-matilha-chamado-1.5x.png`, "Depois: Chamado da Matilha" sai visivelmente menor que as outras linhas. Ver no aparelho se fica legível a 1,5×.

## 3. Trilha D: sonda de decisões

| Critério | Resultado |
|---|---|
| Nenhuma mudança em `src/main` | **OK.** O único arquivo da trilha é `core/src/test/.../playtest/DecisionProbe.kt`. Ela usa `UtilityBotPlanner.planDetailed`, `Result.evaluated`/`capped` e `PlanSummary.value`/`weighted`, que já existiam em `9657b15` (`git grep 9657b15`). O diff de `core/src/main` é só das trilhas B e C. `core/build.gradle.kts` e `src/test/resources` não mudaram. |
| Determinismo e valores travados | **OK.** `lockedBaselineOnFixedSeeds` passou **duas vezes** nesta revisão, sobre o código atual com as trilhas A, B e C: 4,06 s na segunda. É sequencial e só soma inteiros. O `parallel` fica só na bateria opt-in, e lá as somas não dependem de ordem. |
| Valores do relatório reproduzíveis | **OK.** Reexecutei `DECISION_PROBE=1 DECISION_PROBE_SEEDS=500` (42,7 s). O `sonda-de-decisoes.md` gerado bate número a número com as §§ 2 e 3 do relatório, IC95 incluído. |
| Limiares justificados | **OK como heurística declarada.** O de 10% (quase-empate) é argumento de percepção. O de 33% vale "uma das três ações". O piso, 10 × histerese, está ancorado no `BotUtilityCatalogue`. A coluna de 5% mostra a sensibilidade (58,8% → 35,1%). O relatório marca as propostas como **T**. |
| A raiz "passar tudo" entra em `evaluated` | **OK.** É o primeiro nó de `runSearch` (`UtilityBotPlanner.kt:199-211`), então `passUtility = evaluated.first()` está certo, e "nem passar tudo derruba alguém" se sustenta. |
| O 2º a planejar não lê o plano secreto do 1º | **OK.** `probeTurn` passa só sinais e pedido de Elo (`DecisionProbe.kt:150`), como na dupla real. |

Conclusões conferidas contra os números:

- **"18% de decisão com troca":** 18,2% de **todos** os pontos (J.4). O número está certo, mas o texto (§4, item 2) dá a entender que é 18% das decisões. Das decisões (58,8%), 31% têm troca. A conclusão ("a maioria das decisões é do mesmo tipo") continua valendo, com 69% sem troca (D-1).
- **"Cancelar intenções não muda a jogada em 62%":** 100 − 37,8 = 62,2%, sustentado.
- **"0% de queda evitável":** vale para as seis lutas do **J.4** e para a J.5 fora da caravana. A **caravana da J.5 tem 0,5%** (Rhen 0,1%, total 0,1%), e o relatório não mostra isso na §3 (D-2).

### Achados da trilha D (todos baixos, só no relatório)

- **D-1 ·** Reescrever a §4, item 2, como "18,2% dos turnos de herói (31% das decisões) são decisões com troca".
- **D-2 ·** Acrescentar "Queda evitável" à tabela da §3. A caravana da J.5 já sai do zero (0,5%), o que pesa na recomendação "deve sair do zero nas lutas de pressão".
- **D-3 ·** Na tabela "Por herói" do `.md` gerado, "Decisões por turno" e "Turnos com decisão" usam turnos = pontos. Ficam sem sentido ali: omitir as duas colunas nessas linhas.

## 4. Capturas parciais (evidência parcial, não é verificação no aparelho)

Abri 6 PNGs de `scratchpad/capturas-l1/` (`raw2`, `raw3`, às 11:31-11:35). Pela barra de status, são de um aparelho físico de 1440×3120 (S25 Ultra), com a composição de teste em 360 dp: há uma faixa escura à direita. A verificação foi interrompida, e não sei qual build nem qual teste gerou cada imagem. **Isto não substitui a execução dos testes instrumentados.**

- `raw3/l1-2-tres-inimigos-1.5x.png`:
  - Eco-Lobo 2 com 1/55 e a intenção "12 → Ilsa" riscada e apagada.
  - "Seu plano: Cai antes de agir · evita 12" em verde, quebrando em 2 linhas.
  - Esse lobo fica sem "Depois:", e os outros mostram "Depois: Mordida".
  - Ficha: "24 anunciado" (Rhen) e "12→0 anunciado" (Ilsa).
  - "Combinar" ao lado da dica; "Lutar" dourado com 2 pips cheios e 1 apagado.
  - O fantasma não aparece, porque 1/55 é um trecho mínimo.
  - Um aviso do sistema ("Mensagem salva como rascunho.") cobre a mão: é ruído do aparelho.
- `raw3/l1-6-matilha-chamado-1.5x.png` (J.5):
  - "Depois: Resposta ao Chamado · se Lobo Alfa seguir de pé" em itálico nos Eco-Lobos.
  - "Depois: Chamado da Matilha" no Alfa, em fonte menor (A-8).
  - "Passar a vez" em ardósia com 3 barras, sem ◆.
- `raw3/l1-1-tres-inimigos-1.5x.png`:
  - Chips "◎ −8", "◎ −8" e "◎ −8 · cai" (lobo com 1/55).
  - Resumo "8 de dano" (valor igual nos três).
  - Os chips ficam dentro da faixa de cada lobo.
- `raw3/l1-3-passe-com-sinais.png`: painel "Ilsa sinalizou · Vou atacar · Vou proteger" antes de "Sou Rhen · Minha vez", sem nenhuma carta à vista.
- `raw2/l1-3-chip-do-parceiro.png`:
  - Kael sem linha "Depois:", como esperado.
  - "18 anunciado" só no Rhen.
  - **O chip "Vou atacar +1" cobre o nome "Ilsa" (A-2).**
- `raw3/l1-3-passar-a-vez-1.5x.png`: saiu em paisagem, com a composição retrato à esquerda e o topo do palco cortado. É artefato da rotação durante a captura, e a imagem não serve como evidência.

## 5. Testes rodados pelo revisor (JVM, 20/12/2026, com a trava)

| Execução | Resultado |
|---|---|
| `:core:test --tests '*DecisionProbe*' --tests '*Golden*' :app:testDebugUnitTest :app:lintDebug` | `BUILD SUCCESSFUL in 5m 23s`, saída 0 |
| `:app:testDebugUnitTest` | **71 classes, 472 testes, 0 falhas, 0 erros, 0 ignorados.** `PlanFieldPresentationTest` 7/7, `TargetNumberAndSignalsTest` 5/5, `VfxStyleGuardrailTest` 4/4 |
| `:app:lintDebug` | **0 erros, 36 avisos**, nenhum nos arquivos da trilha A |
| `:core:test` filtrado (`*DecisionProbe*`, `*Golden*`) | 12 classes, 23 testes, 0 falhas, 2 ignorados (os opt-in da sonda). Entre eles: `DecisionProbeTest.lockedBaselineOnFixedSeeds`, `PlanPreviewGoldenTest` 2, `J4DigestGoldenTest` 3, `BehaviorDigestGoldenTest` 3, `JourneyDigestGoldenTest` 4, `VolteriaDigestGoldenTest` 1, `BotUtilityDigestGoldenTest` 2, `NarratorDecisionsGoldenTest` 1 |
| `DECISION_PROBE=1 DECISION_PROBE_SEEDS=500 :core:test --tests '*DecisionProbe*' --tests '*RulesetDigestRegressionTest*'` | `BUILD SUCCESSFUL in 1m 50s`. Travado verde, bateria em 42,7 s e idêntica ao relatório D, `RulesetDigestRegressionTest` 2/2 |
| `git status android/core/src/test/resources` | Sem diff |

Logs em `C:\Users\sutil\AppData\Local\Temp\claude\s\061795461104\scratchpad\revisao2.log` e `C:\Users\sutil\AppData\Local\Temp\claude\s\061795461104\scratchpad\revisao2b.log`. Não rodei a bateria completa de `:core:test`, nem `:server:test`, nem `assembleDebugAndroidTest`. Não instalei, não rodei teste instrumentado e não joguei: nada em aparelho ou emulador.

## 6. O que verificar no aparelho antes de dar os itens como prontos

1. **Rodar no emulador ou no aparelho**, a 1,0× e a 1,5× em 360 dp, e inspecionar as capturas:
   - `TargetNumberAndSignalsUiTest`
   - `PlanFieldUiTest`
   - `ApprovedCombatLayoutTest`
   - `FinishLayoutTest`
   - `DuoBreakCaptureTest`
   - `DirectTargetInteractionTest`
   - `PolishV2LayoutTest`
   
   Atenção a: limites de altura do rótulo do inimigo e do cabeçalho do chefe, agora que "Depois: …" aparece em todo turno; dica + "Combinar" + "Cancelar" na mesma faixa; e o chip ◎ sobre o sprite.
2. **A-2:** confirmar e corrigir o chip do parceiro sobre o nome. Repetir `l1-3-chip-do-parceiro` na dupla local, com e sem pedido de Elo.
3. **Fantasma:** num lobo com dano parcial (55 → 47), conferir se o trecho marfim lê como "vai perder" e não como Vida já perdida. Conferir também a linha de Vida do chefe no cabeçalho (Kael ou Sentinela).
4. **A-1:** congelar o Alfa da J.5 ou a Sentinela com a Ilsa e ler a linha "Depois:". Ela precisa manter a condição da Carga.
5. **TalkBack:** percorrer chip ◎, "Seu plano", "Depois", ameaça, "Combinar" e o painel do passe. Cada frase deve ser lida uma vez só, e a frase do fantasma não pode se repetir.
6. **Partida real** de vila → caravana na dupla local, com registro em `docs/` de que foi jogado. "Passar a vez" só com o plano vazio é decisão do autor que ainda está em aberto (A, decisão 2).

## 7. Para fechar

- **Trilha A:** corrigir A-1 (com teste JVM), A-2 (com asserção de limites) e A-3 (guia). A-4 a A-7 entram no mesmo diff se forem baratos. Depois, basta o diff da correção e a bateria verde, sem nova revisão completa. Os itens só passam a ✅ no ROADMAP depois do §6.
- **Trilha D:** D-1 a D-3 são texto. Não bloqueiam.
- **Coordenador:** ROADMAP e Floorplan seguem sem atualização. Nenhuma trilha os tocou, como combinado.

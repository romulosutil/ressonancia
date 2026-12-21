# C · Jornada, textos e pedido de exportação (Lote 2)

20/12/2026. Trilha C do Lote 2: incoerências 6, 7 e 9 do storytelling, MOB-6 (sem pular o deck), UX-7 e PR-2. Tudo foi compilado e testado na JVM. **Nada foi instalado nem jogado em aparelho.** Nenhum arquivo de `core/**` foi editado.

## O que mudou e onde

| Item | Mudança | Arquivos |
|---|---|---|
| MOB-6 · dicas | A 1ª luta mostra sempre 4 dicas: intenção, carta→alvo, fusão→Centelha (agora com a regra da fusão) e "Lutar" (quando há ação escolhida). As outras só aparecem quando o termo surge na luta do próprio herói: par separado na mão ("Aproxime cartas iguais"), Rhen com Centelha (Brasa), Ilsa depois de um turno sem perda de Vida (Calmaria), 2º turno com carta selecionada (descarte), 2º turno (Combinar). As chaves das dicas não mudaram, então o progresso salvo continua valendo. A dica do Especial usa `EnemyRules.maxSpecialMitigationPct` (pedido da A1). | `ui/FirstMatchTips.kt` |
| MOB-6 · marco de ato | Ao chegar a um ato depois do 1º, um diálogo: "Ato 2 de 5" e "Progresso salvo · próxima luta ~5 min", com "Continuar" e "Parar aqui" (volta ao Início). Só aparece na chegada (o mapa ainda mostrava o ato anterior), depois da travessia do mapa; reabrir a jornada salva no mesmo ato não mostra. A narração espera o marco fechar. O "~5 min" está em `JourneyPacingCatalogue` (B, estimativa do MOB-6). A sala remota não mostra (parâmetro desligado). Nada no core nem no `JourneyDirector`. | `ui/JourneyScreens.kt` |
| UX-7 | Cada opção da cena do ato ganha uma linha curta em dourado (`scene-option-effect:<id>`), feita por `optionEffectLinePt` a partir das consequências do core e dos números de `CollectionCatalogue.rewardFor` e `JourneyBalance`. A luta vem primeiro. Luta já descoberta diz "já descoberto"; era sem pagamento diz "sem Diamantes"; Prova diz o tipo de risco e o ganho ao resolver. O painel fixo "O que muda" não mudou. | `ui/JourneyScreens.kt` |
| Incoerência 7 · fim | A tela do fim narra só `leadPt` + `closingPt` da jornada (catálogo). A Vida foi para o resumo "Atos vencidos" ("Vida ao fim: …"). O texto do motor (`JourneyDirector.kt:472`) continua igual, então nenhum golden muda. | `ui/JourneyScreens.kt` |
| Incoerências 6 e 9 | Prólogo, "Como jogar" e rótulo da luta da Sentinela de Lasca (tabela abaixo). | `ui/PrologueScreen.kt`, `ui/HowToPlayGuide.kt`, `ui/WorldVisualAssets.kt` |
| PR-2 · registro | Arquivo próprio `files/ressonancia_data/ressonancia_tester_feedback_v1.json`, fora do save, gravação atômica (temporário, fsync, `ATOMIC_MOVE`). Guarda os pedidos (gatilho, dia, "respondido" ou "agora não") e as respostas. Campos opcionais com `@EncodeDefault(NEVER)`; a leitura ignora chaves desconhecidas; arquivo ilegível recomeça vazio; falha de gravação devolve false sem exceção. Respostas cortadas em 500 caracteres. | `telemetry/TesterFeedbackStore.kt` (novo), `telemetry/ProductTelemetryStore.kt` (`currentLog()`) |
| PR-2 · gatilhos | Fim da 1ª jornada: quando o registro de produto do Lote 1 tem uma jornada `COMPLETED`; abre no fim da jornada (ou da aventura clássica) ou no Início. D7: a partir do 7º dia depois da primeira abertura, só no Início e nunca no mesmo dia de outro pedido. Cada um aparece uma vez. Nunca numa luta nem sobre o prólogo. Sem registro de produto no processo (testes, prévias), não há pedido. | `telemetry/TesterFeedbackStore.kt`, `ui/ExportFeedbackPrompt.kt` (novo) |
| PR-2 · diálogo | "Quer outra jornada?" (Sim/Talvez/Não), "O que você decidiu junto com o parceiro?" e "O que faltou?" (texto livre), "Responder e exportar" e "Agora não". Voltar e tocar fora não fecham. "Responder e exportar" grava as respostas e abre a mesma exportação de "Opções e relatório" (arquivos em `exports/` e compartilhamento). Sem `INTERNET`, sem envio automático. | `ui/ExportFeedbackPrompt.kt`, `MainActivity.kt` (6 linhas, com a trava do VM) |
| PR-2 · exportação | O JSON ganha o objeto `respostasDoTestador` (perguntas + registro) e o Markdown a seção "Respostas do testador (registro local deste aparelho)". Sem pedido nem resposta, o relatório sai byte a byte como antes. | `export/ReportExporter.kt` |
| Guia | Seções novas: dicas enxutas, marco e linha de efeito, fim da jornada, textos corrigidos, pedido de exportação, e os textos da trilha A1. Correção "Ao chegar a 8" → 6. | `guia_de_textos_do_jogo.md` |

## Textos alterados (antes → depois)

| Onde | Antes | Depois |
|---|---|---|
| `PrologueScreen.kt:83` | "Cada combo alimenta o Supremo dos dois." | "Cada um acende o próprio Supremo ao fundir cartas." |
| `HowToPlayGuide.kt:43` | "…por escolhas, combates e uma fogueira até enfrentar Kael." | "…por uma jornada de escolhas e combates até enfrentar Kael." |
| `WorldVisualAssets.kt:260` | "Rota dos Rastros · Ruínas da Lasca" | "Rota dos Rastros · Sentinela de Lasca" |
| Fim da jornada (tela) | "…Com 5 atos vencidos (Vida final Rhen x/y, Ilsa x/y), a Ordem do Elo registra…" | "…diante de Rhen e Ilsa. A Ordem do Elo registra a jornada pelas Cinzas de Solvarra." + "Vida ao fim: Rhen x/y · Ilsa x/y" no resumo |
| Guia, ajuda do Supremo (`:229`, antes `:202`) | "Ao chegar a 8" | "Ao chegar a 6" |
| Dica "Fusão alimenta o Supremo" | "Cada ação com fusão dá até 1 Centelha…" | "Cartas iguais vizinhas fundem sozinhas até Ouro. Cada ação com fusão dá até 1 Centelha…" |
| Dica "Combinem a próxima jogada" | "Use Combinar no menu para enviar até 2 sinais…" | "Toque em Combinar para enviar até 2 sinais…" (o 2 vem de `BotUtilityCatalogue.MAX_PINGS`; o VM ainda usa um 2 literal) |

Nenhum texto do core foi tocado, então nenhum entra nos goldens.

## Ficou de fora, e por quê

- **`NarrationAssets.kt:140`** ("…só despertam o Supremo quando agem em sintonia"): é falado; exige regravar a voz. Vai com o ST-1/AUT-5.
- **"Só a loja a torna sua para sempre"** (`JourneyDirector`, cena da carta emprestada, incoerência 7): texto do core, fora desta trilha. Pede a trilha B.
- **"Vida final" no fim da aventura clássica** (`AdventureEngine.kt:187`): texto do core, mostrado pela tela clássica, que não é deste escopo. A jornada (fluxo atual) já não mostra.
- **Lore** (identidade de Ilsa e Kael, "General das Cinzas", "guarda avançada", Sino): AUT-5.
- **Pular o deck (MOB-6)**: depende da AUT-1.
- **"~5 min"** é estimativa B; trocar pela mediana medida pelo registro de produto quando o Alpha tiver dados.
- **Relatório A2** (`docs/time-gameplay/rodada-3/A2-*.md`) não existia quando terminei: os textos novos da trilha A2 não estão no guia. Os da A1 foram consolidados.
- O arquivo de respostas é gravado na thread principal, no toque do botão (arquivo pequeno, com teto). Se o Perfetto acusar, passar para a thread do registro de produto.

## Testes (JVM, via Gradle com a trava)

Filtrados, na mesma execução:

| Classe | Resultado |
|---|---|
| `FirstMatchTipsTest` (7 antigos + 3 novos) | 10/10 |
| `JourneyMilestoneAndEffectLineTest` (novo) | 5/5 |
| `TesterFeedbackStoreTest` (novo) | 5/5 |
| `ProductTelemetryStoreTest` | 6/6 |
| `PersistenceAndContinuityTest` | 13/13 |

O que os testes novos cobrem:
- Dicas: o 1º turno mostra só intenção, carta→alvo e fusão, e "Lutar" com uma ação escolhida; cada dica extra só com o seu termo (par na mão, Centelha, 2º turno, carta selecionada); um progresso no formato antigo (JSON) continua marcando o que já foi lido.
- Marco: só do 2º ato em diante e só na cena do ato; texto com o total de atos e o catálogo.
- UX-7: toda opção de todo ato tem linha; os números vêm do catálogo; luta descoberta diz "já descoberto"; Prova diz o risco.
- Fim: a narração não tem "Vida" nem "atos vencidos".
- PR-2: cada gatilho uma vez; D7 a partir do 7º dia e nunca no dia de outro pedido; outro processo lê o mesmo arquivo e não pergunta de novo; teto de 500 caracteres; campos vazios fora do arquivo; arquivo antigo, desconhecido ou quebrado lido; gravação impossível sem exceção; ida e volta das respostas pelo JSON exportado, com o resto do relatório intacto; relatório sem respostas igual ao de antes; Markdown e texto compartilhado com as respostas; o pedido nunca abre numa luta, e o D7 só no Início.

Bateria completa, 20/12/2026 às 19:00, com o código das outras trilhas como estava: `:app:testDebugUnitTest` **511 testes em 75 classes, 0 falhas, 0 ignorados**; `:app:compileDebugAndroidTestKotlin` **BUILD SUCCESSFUL**. Minha chamada às duas tarefas saiu `UP-TO-DATE`: a execução completa com as mesmas entradas tinha acabado de rodar na trava compartilhada, e os números acima são os dos resultados dela (`app/build/test-results/testDebugUnitTest`). Lint não foi rodado.

## Escrito para o aparelho (não rodou)

`androidTest/.../ui/JourneyLote2ScreensTest.kt`, em 360×640 dp:
- linha de efeito visível em cada opção do ato 3, com fonte 1,0× e 1,5×;
- marco na chegada com fonte 1,5×: "Continuar" fecha, "Parar aqui" chama o Início, e reabrir no mesmo ato não mostra;
- diálogo de exportação com fonte 1,5×: chips, campos, "Responder e exportar" e "Agora não" alcançáveis.

Dependem do aparelho: capturas e inspeção visual do marco, das linhas de efeito (3 opções no acampamento) e do diálogo com teclado aberto; a travessia do mapa seguida do marco com animação ligada; o compartilhamento real; e o ciclo de vida real (pedido no Início depois de reabrir o app no D7).

## Correções R3

Aplicadas a partir de `R3-revisao-A1-A2-C.md`, em 20/12/2026.

| Id | O que mudou | Onde |
|---|---|---|
| R-0 | O progresso do mapa nos três testes do marco agora fica em `remember { mutableIntStateOf(…) }`. Antes, cada recomposição voltava a 0. O lint passou a 0 erros. | `JourneyLote2ScreensTest.kt` |
| R-3 | Nova seção "Planejamento: glossário e TalkBack (Lote 2, A2)" no guia, com a tabela da §2 do `A2-planejamento.md`, mais o "(enfraquecido)" da R-2, que veio da seção "Correções R3" da A1. A A2 ainda não tinha a seção "Correções R3" quando terminei, então textos novos dela ficam para consolidar depois. | `guia_de_textos_do_jogo.md` |
| R-6 | Voltar fecha o pedido e vale como "Agora não" (o pedido não volta). Tocar fora continua sem efeito. `RessonanciaAppRoot(exportPromptEnabled = false)` é o padrão: só a `MainActivity` liga o pedido, e o extra `MainActivity.EXTRA_EXPORT_PROMPT = false` o desliga num teste. Usam o padrão desligado `PlaytestRulesetTest` e `WorldVisualThemeTest`, e `ScrollCaptureGuardTest` abre a `MainActivity` com o extra. `TesterFeedbackStore.obtain` agora compara a pasta: outra pasta ganha um registro próprio. Testes novos: o JVM `obtain keeps one store per folder…` e o instrumentado `exportRequestBackCountsAsNotNow`. | `ExportFeedbackPrompt.kt`, `MainActivity.kt`, `TesterFeedbackStore.kt`, `ScrollCaptureGuardTest.kt`, testes |
| R-16 | A leitura do arquivo (`obtain`), a gravação das respostas ou do "Agora não" e a gravação dos relatórios rodam no `Dispatchers.IO`. O compartilhamento vem depois da gravação. A atomicidade é a mesma: temporário, fsync e troca atômica, sob a trava da store. Enquanto grava, o diálogo some e não aceita um segundo toque. Sem relatório na sessão, aparece o aviso "Respostas guardadas neste aparelho. Nenhum relatório registrado nesta sessão ainda: exporte depois em Opções · Exportar relatório de feedback." com o botão "Entendi". | `ExportFeedbackPrompt.kt`, `TesterFeedbackStore.kt` (KDoc) |

Verificação, 20/12/2026, rodando as tarefas de fato (não ficaram `UP-TO-DATE`):
- `:app:testDebugUnitTest`: **514 testes em 75 classes, 0 falhas, 0 ignorados**.
- `:app:compileDebugAndroidTestKotlin`: **BUILD SUCCESSFUL**.
- `:app:lintDebug`: **0 erros, 36 avisos**, nenhum nos arquivos da C.

A primeira rodada de lint acusou `ProduceStateDoesNotAssignValue` no `produceState`. Troquei por `LaunchedEffect` mais estado lembrado.

Nada foi rodado em aparelho. Dependem dele: Voltar no diálogo (`exportRequestBackCountsAsNotNow`), os três testes do marco e o aviso sem relatório.

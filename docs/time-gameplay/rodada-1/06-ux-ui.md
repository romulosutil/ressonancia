# Rodada 1 · UX/UI · diagnóstico

20/12/2026. Somente leitura, sem Gradle e sem aparelho. Evidências: código em `android/app/src/main/kotlin/.../ui/` (caminhos abreviados abaixo), capturas `entregas/evidencias-0.7.0/feedback-01-tipografia/depois-vila-2-lobos.png` e `depois-3-inimigos-tight-font15.png` (S25, 0.7.0) e `docs/quebra-em-dupla-5.0-J.5.md`. Não há captura da Quebra em Dupla fora do `build`. Severidade Nielsen: 0 a 4.

## (a) Achados

| # | Achado | Heurística | Sev. | Evidência |
|---|---|---|---|---|
| A1 | **O plano não muda o campo.** Durante o planejamento, a barra de Vida e a intenção do inimigo continuam iguais. O jogador não vê "Lobo 1 cai antes de morder: evita 12 em Rhen". O motor já simula o plano (`planPreview`), mas a tela só mostra o resultado por carta, no Ler, ou por ação, no Plano. | Visibilidade do estado; correspondência | **3** | `CombatScreen.kt:203` (prévia usada só na mão e no modal, `:1046`); `BattlefieldStage.kt:776-826` (Vida e intenção vêm do estado atual); `PlanPreview` sem resultado por inimigo (`core/.../EventsAndResults.kt:564`) |
| A2 | **Escolher exige lembrar.** As faces da mão não trazem número e o leque corta os nomes ("Investi", "Ponte Fl"). Para comparar 6 opções, é preciso tocar em cada uma. Ao arrastar, a dica mostra "Atacar · Eco-Lobo 1", sem o dano. | Reconhecer em vez de lembrar | **3** | Capturas citadas; `design-system-cartas-e-dicas.md` ("Não há emblema numérico"); `CombatScreen.kt:932` |
| A3 | **A cooperação fica escondida.** "Combinar" está no menu ☰, e os sinais do parceiro só aparecem no diálogo aberto pelo retrato dele. A tela "Passe o aparelho" não mostra os sinais. `HeroesAndPartnerBar`, que exibia os sinais em chips, é código morto. | Visibilidade; flexibilidade | **3** | `CombatScreen.kt:1282`, `:1486`, `:337-346`, `:1329` (sem chamada) |
| A4 | **A recompensa do turno não aparece.** A reprodução narra evento a evento, mas não há resumo com dano causado, dano evitado e Guarda que absorveu. "Rever último turno" fica dentro do diálogo do parceiro. | Visibilidade; feedback | **2** | `CombatPresentation.kt:114-191`; `CombatScreen.kt:951` |
| A5 | **O botão principal convida a não agir.** Com o plano vazio, o botão dourado diz "Passar". Os ◆◆◆ das ações restantes lembram a moeda Diamantes. | Prevenção de erro; consistência | **2** | `CombatScreen.kt:1587-1610`; captura vila |
| A6 | **Jargão e rótulos crípticos:** "0 · 0/6 U", "Supremo 0/6" (Centelhas sem nome), "Alvo 1" na fila (o campo diz "Eco-Lobo 1"), "M grátis", "(mitig.)", "Pos 1 (Ponte)". | Correspondência; consistência | **2** | `BattlefieldStage.kt:638`; `CombatQuickSelection.kt:71`; `CombatDecisionDialogs.kt:390`; `CombatPlaybackAndHelpComponents.kt:398`; `CombatScreen.kt:1519` |
| A7 | **Na cena, só se compara de memória.** "O que muda" aparece apenas para a opção selecionada, num painel fixo. Para comparar, é preciso tocar uma opção, ler, tocar outra. | Reconhecer; visibilidade | **2** | `JourneyScreens.kt:526-563` |
| A8 | **O resumo rápido calcula no inimigo errado.** O "8 de dano" usa sempre o primeiro inimigo, não o alvo que o jogador vai escolher. | Correspondência | **1** | `CombatQuickSelection.kt:110` |
| A9 | **Acessibilidade.** O rótulo do inimigo é clicável sem `onClickLabel`/`Role`. A intenção "12 → Rhen" é lida pelo TalkBack com a seta. O resto está bem: alvos de 48 dp na barra, aviso com `liveRegion`, mão em lista e testes de fonte 1,5×. | Acessibilidade | **2** | `BattlefieldStage.kt:451`; `CombatScreen.kt:615`; `LargeFontWordSafeLabelsTest` |

**Resposta à pergunta 1.** A1, A2 e A3 explicam a maior parte do "vazio". A decisão boa (derrubar antes de o inimigo agir, guardar quem leva o golpe, combinar com a dupla) tem retorno real no motor, mas a interface não mostra esse retorno antes da confirmação (A1), nem durante a escolha (A2), nem depois (A4). A dupla também não vê a coordenação (A3). Sem ver o que está em jogo, o jogador escolhe pela arte e aperta "Lutar".

## (b) Propostas

| ID | Mudança | Impacto | Esforço |
|---|---|---|---|
| **UX-1** | **Prévia viva no campo.** Com ações no plano, a barra do inimigo ganha um trecho-fantasma com a Vida que o plano tira. Se o inimigo cai antes de agir, a intenção fica riscada: "Cai antes de agir · evita 12". A barra do herói mostra o golpe previsto já descontada a Guarda. Rótulo fixo "seu plano". | Alto (A1) | M |
| **UX-2** | **Número no alvo, não na carta.** Com uma carta selecionada ou arrastada, cada alvo legal mostra o chip do motor ("−8", "−8 · cai", "+6 Guarda"). A dica do arraste passa a incluir o valor. Os dados já existem em `enemyTargetPreviews` e `selectableEnemyIds`. | Alto (A2, A8) | P |
| **UX-3** | **Sinais à vista.** Botão "Combinar" de 48 dp ao lado de "Plano". Chip com o último sinal do parceiro (bot ou pessoa) junto ao retrato dele. Linha "Ilsa sinalizou: …" na tela "Passe o aparelho". Retirar `HeroesAndPartnerBar`. | Alto (A3) | P–M |
| **UX-4** | **Resumo do turno.** Ao fim da reprodução, uma faixa de uma ou duas linhas: "Causaram 26 · evitaram 12 (Lobo 1 caiu antes) · Guarda segurou 6". Um toque abre "Rever turno". | Médio-alto (A4) | M |
| **UX-5** | **Botão honesto.** Com o plano vazio, o botão fica secundário e diz "Passar a vez"; ele volta a dourado com "Lutar" quando há ação. Trocar os ◆ por "3 ações" ou por pips que não lembrem moeda. | Médio (A5) | P |
| **UX-6** | **Glossário da tela.** "Supremo 0/6" vira "Centelhas 0/6"; "Alvo 1" vira o nome do inimigo; "M grátis" vira "Mover grátis"; "(mitig.)" vira "(enfraquecido)". Para o TalkBack, "→" é lido como "ataca". | Médio (A6, A9) | P |
| **UX-7** | **Comparar na cena.** Cada opção ganha uma linha curta com o efeito ("Luta · +X Diamantes", "Cura 20%"). O painel fixo continua com o texto completo. | Médio (A7) | P |
| **UX-8** | **Acessibilidade do inimigo.** `onClickLabel = "Escolher alvo"`, `Role.Button` e descrição única: "Eco-Lobo 1, 55 de 55, ataca Rhen com 12". | Médio (A9) | P |

Detalhes de execução:

- **UX-1.** O motor precisa expor o resultado por inimigo e por herói. A tela não soma dano. Arquivos: `core/.../EventsAndResults.kt` (`PlanPreview`), `GameEngine.preview`, `BattlefieldStage.kt:776-826` e `:614-624`, `EnemyStaging.kt` (BossBar). Verificar com um teste de núcleo (prévia = resolução quando o parceiro passa), um teste de tela (tag `enemy-projected:<id>`, texto "Cai antes de agir") e capturas de 360 dp em 1,0× e 1,5×. Riscos: o plano secreto do parceiro muda o resultado (por isso o rótulo "seu plano" e nenhuma leitura do plano dele); poluição visual em arenas com 3 inimigos.
- **UX-2.** Arquivos: `CombatScreen.kt:572-592` e `:922-936`, `BattlefieldStage.kt` (chip junto ao `◎`) e `CombatQuickSelection.kt:108-128` (usar o alvo escolhido). Verificar em `DirectTargetInteractionTest` e `GameplayClarityTest` (texto do chip = `predictedReceivedDamage`). Risco: o chip encobrir o sprite; manter o desenho do `◎`.
- **UX-3.** Arquivos: `CombatScreen.kt:1282`, `:1538-1582` e `:337`; `HomeAndAdventureScreens.kt:603`; hero bar em `BattlefieldStage.kt`. Verificar com testes de tela: chip visível no solo com o bot sinalizando; sinal na tela de passagem; `FinishLayoutTest` com fonte 1,5×. Risco: a barra inferior apertar em 360 dp.
- **UX-4.** Dependência: "dano evitado" precisa sair do motor em `TurnResolutionResult`. Verificar com `BattlePlaybackFlowTest` e uma captura. Risco: alongar o turno; a faixa deve sumir no próximo toque.
- **UX-5 a UX-8.** UX-5 muda `CombatScreen.kt:1583-1611`; verificar com tag `combat-confirm`, texto por estado. UX-6 envolve `guia_de_textos_do_jogo.md`; verificar com `LargeFontWordSafeLabelsTest`. UX-7 muda `JourneyChoiceCard` (`JourneyScreens.kt:529`); verificar com `JourneySceneTest` e `PreCombatScreensFitTest` em 360×640 a 1,5×. UX-8 muda `BattlefieldStage.kt:451`; verificar com `UsabilityAccessibilityTest`.

Prioridade: UX-2 e UX-5 primeiro (P, sem motor), depois UX-3, UX-1 e UX-4.

## Quebra em Dupla: a UI comunica a regra?

**Funciona:**
- a contagem vem só de `DuoBreakRules`;
- o texto quebra linha sem cortar;
- o TalkBack recebe a frase completa;
- a prévia própria nunca lê o plano do parceiro;
- a dica aparece uma vez só;
- o sinal só existe quando faz sentido.

**Comunica mal:**

| # | Problema | Sev. | Evidência |
|---|---|---|---|
| Q1 | Durante o planejamento, o contador do inimigo mostra o estado do início do turno: quase sempre "0/3 · falta Rhen e Ilsa". Não informa nada novo. | 2 | `DuoBreakPresentation.kt:56-74` |
| Q2 | A linha não diz o que se ganha: cancelar o golpe (ou −40% no Especial), Estilhaçar e o dano evitado. Fica "Quebra 0/3", sem motivo. | **3** | `:79-90`; contrato §2.2 |
| Q3 | A prévia "Seu plano: 2 de 3" só aparece com nenhuma carta selecionada e toma o lugar das dicas. Some justamente enquanto se escolhe a carta. | 2 | `CombatScreen.kt:674-676` |
| Q4 | A dica manda usar o sinal Quebrar, mas o sinal está no menu ☰. A medição mostra o efeito: no solo, o novato sofre mais "porque ninguém chama a quebra". | **3** | `DuoBreakPresentation.kt:137`; contrato §12 |
| Q5 | O Especial tem faixa e vinheta de aviso. O golpe carregado de inimigo comum tem só uma linha de texto. | 2 | `BattlefieldStage.kt:676-679` |
| Q6 | Ao selecionar uma carta, o alvo carregado não indica "+1 na quebra". | 2 | `CombatScreen.kt:572` |

**O que mudar:**
1. Linha do inimigo: "Golpe carregado · 18 → Ilsa · Quebrem: 3 acertos, 1 de cada → cancela". Ao vivo, usando só o plano próprio: "Seu plano 1/3 · falta 1 de Ilsa".
2. Chip "+1 Quebra" no alvo ao selecionar ou arrastar (junto com UX-2).
3. Durante o golpe carregado, um botão "Quebrar" de um toque na barra de controle, que liga o sinal. O sinal do bot aparece no retrato dele (UX-3). Isso ajuda a decidir o DQ-4.
4. Aviso visual do golpe carregado com sprite `vfx_*` via `rememberVfxRenderKit()`, sem geometria chapada (`docs/VFX_GUIDE.md`).
5. No resultado: "Golpe quebrado · evitaram 18".

Verificar com a extensão de `DuoBreakCaptureTest` (1,0× e 1,5×) e um teste de tela com o sinal ligado em um toque.

## (c) Não mexer

- A jogada em dois toques (carta e alvo) e o arraste com destino legal.
- A barra de altura fixa: a mão não se move sob o dedo.
- A intenção "12 → Rhen" sobre o inimigo.
- O Ler com valores base.
- A mão em lista.
- Os alvos de 48 dp e os testes de fonte 1,5×.
- O plano do parceiro continua secreto.
- O motor continua sendo a única fonte de dano. A tela nunca soma regra.
- Molduras `ui_solvarra_*` e o guardrail de VFX.

## (d) Dependências

- **Backend/motor:** resultado previsto por inimigo e por herói em `PlanPreview` (UX-1); "dano evitado" no resultado do turno (UX-4 e item 5 da Quebra); progresso de quebra do plano próprio exposto por inimigo (Q1).
- **Game design:** decidir se aceita número no alvo (UX-2) e se a face da carta continua sem número; DQ-4, o bot sinaliza a quebra por conta própria.
- **Storytelling/textos:** glossário de UX-6 e o texto da linha da quebra.
- **Design:** sprite do aviso do golpe carregado; token visual da barra-fantasma.
- **Frontend:** implementação. **Revisor:** aprova antes. **Produto:** medir em partida com pessoas se o "vazio" diminui.

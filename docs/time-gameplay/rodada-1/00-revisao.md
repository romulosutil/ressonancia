# Rodada 1 · Parecer do revisor

20/12/2026. Fiz só leitura de código e de documentos. Não rodei Gradle, não fiz simulação e não joguei. Os vereditos valem para as fontes vigentes (AGENTS.md, GDD 5.0, ROADMAP, contrato da J.5).

**Pré-condição do Lote 1.** O diff da J.5 continua sem commit e toca 22 arquivos do app. São justamente os arquivos que o Lote 1 vai editar (`CombatScreen`, `BattlefieldStage`, `EnemyStaging`, VM). Antes de qualquer trabalhador começar, o usuário precisa autorizar o commit desse diff do jeito que está, com a regra desligada. Sem esse commit, os diffs se misturam e a J.5 deixa de ser reversível. Também é preciso criar `.claude/roadmap-hold` durante o lote.

## 0. Conferência das 8 afirmações

| # | Afirmação | Veredito | Evidência conferida |
|---|---|---|---|
| 1 | No release, toda jornada empresta todo o `journeyAbilities` | **Confirmada, e é pior que o relatado** | `RessonanciaViewModel.kt:819-828` (`unlockAll \|\| !debugToolsEnabled`); `RulesetCatalogue.kt:270-271`; `cardsFor` inclui `journeyAbilities` (`:2492-2497`). O J.4 herda `unsoldAbilities` do J.2 (`:2278-2287`, `:2392`): Runa da Fissura, Ponte de Geada e as técnicas de Voltéria **reprovadas na paridade** entram no deck do release. O README e o ROADMAP (Etapa B) documentam outra coisa: empréstimo "das 18 técnicas". O código diverge da decisão registrada. |
| 2 | r ≈ 0,09 e o teste mede a loja J.2 | **Confirmada** | `AchievementCatalogue.shopCost()` usa J.2 por padrão (`:190`); `FreeFractionTest:105,111` compara com `forSale(rulesetJ2)`. A loja viva é a J.4 (`closedTestJourneyRuleset = rulesetJ4`, `RulesetCatalogue.kt:2445`; `CollectionCatalogue.forSale`, `:225`). A conta 90/980 = 0,092 fecha. Não recontei as 25 cartas. |
| 3 | O save inteiro é gravado na thread principal a cada passo | **Confirmada, com correção** | A gravação acontece a cada passo **em destaque** (`BattlePlaybackScreen.kt:230-235` → `nextFeaturedIndex`, `CombatPresentation.kt:234`), não a cada quadro. Caminho: VM `:706-721` → `persistAndCommitUiState` → `saveAtomic` com 2 `fsync` (`SaveRepository.kt:157-195`). O rascunho segue o mesmo caminho em `:1432-1453`, e o VM não usa `Dispatchers.IO`. Ninguém mediu o efeito sobre `max_gap`. Achado extra: o bot do solo (beam de 400 simulações) também planeja na thread principal (`:1735-1741`). |
| 4 | O redutor da UI copia regra do motor | **Confirmada** | `CombatPresentation.kt:330-341` reproduz o `breakBlow` de `DuoBreakRules.kt:~143-150`: corte do Especial, cancelamento e dispersão. |
| 5 | O golpe adiado não conta para a Quebra, e por isso Onda e Dragão reprovam | **Mecanismo confirmado; a causa é hipótese** | `DelayedStrikeRules.kt:7-12` ("no Sincronia", detona depois dos inimigos); `DamageAndEffectsRules.kt:435` (só conta com `countsForSync`). Onda e Dragão são "adiado" no Ataque (`cartas-base-e-estilos.md:450,467`). A relação "por isso reprovam" não foi isolada. A CG-1 serve de teste para ela. |
| 6 | A J.5 sobe a Guarda do Cobrir de 10 para 14 | **Confirmada, mas é deliberada** | `Journey.kt:967` (10) × `:986` (14), aplicada em `:1048`. A mudança está na tabela §5 do contrato (linha 112). Não é vazamento. Só contamina a comparação J.5 × J.4; as ablações dentro da J.5 ficam limpas. |
| 7 | No solo, o bot planeja depois do humano | **Confirmada** | VM `:1731-1745`. |
| 8 | A barra de sinais é código morto e "Combinar" fica no menu ☰ | **Confirmada** | `CombatScreen.kt:1282` (`DropdownMenuItem`); `HeroesAndPartnerBar` está definida em `:1329` e nunca é chamada. |

Também conferi:
- `CombatQuickSelection.kt:110`: usa o primeiro inimigo (UX-A8).
- O inimigo age depois de todas as ações dos heróis (`GameEngine.kt:873-895`), então "cai antes de agir" vale para o plano próprio.
- `PlanPreview` não traz resultado por inimigo (`EventsAndResults.kt:564`).
- Só existe vibração em `DeckSelectionScreen.kt:215`.
- `allowBackup="false"`.
- As citações de texto do storytelling (NarrationAssets `:35,:91,:140`; PrologueScreen `:83`; guia `:202` × `:123`; JourneyDirector `:472,:670`).

## 1. Veredito por proposta

Legenda: **A** aprovada · **AA** aprovada com ajuste · **AUT** decisão do autor · **R/ADI** reprovada ou adiada. "≡" marca proposta fundida com outra.

### Frontend
| Id | Veredito | Motivo / ajuste |
|---|---|---|
| FE-1 | **AA · Lote 2** | "Gravar só o passo em destaque" já é o comportamento de hoje. O ajuste certo: guardar o índice da reprodução só em memória e gravar no fim ou no "Pular". O rascunho passa para fila serial em IO, e a confirmação continua síncrona. Medir antes com Perfetto (`saveAtomic` e plano do bot). |
| FE-2 | **AA · Lote 2** | Fazer agora só o teste de classificação exaustiva dos `sealedSubclasses`, sem mudar o formato. Mudança de formato do evento fica para quando a J.5 virar padrão. |
| FE-3 | **ADI** | O próprio autor do relatório diz que é abstração prematura. Esperar a 2ª mecânica. |
| FE-4 | **ADI** | Esforço G. Só extração incremental quando o item já tocar o trecho. |
| FE-5 | **AA · Lote 2** | A parte (1), corte do Especial, também duplica o J.4: fazer. As partes (2) e (3) dependem da J.5 (AUT-2). |
| FE-6 | **ADI (Lote 3)** | Infraestrutura sem efeito no "vazio". O macrobenchmark entra se o autor mantiver o P37. |
| FE c.2–c.5 | **AA, junto com a J.5** | Vale `null` explícito no remoto; a dica da Quebra não pode desligar as outras dicas. |

### Design
| Id | Veredito | Motivo / ajuste |
|---|---|---|
| DS-1 | **AA ≡ L1-2** | A soma da ameaça anunciada sai do core (função pura); a UI só formata. Sem Guarda e com o rótulo "anunciado". |
| DS-2 | **AA, parcial · Lote 2** | Entram os itens 2 a 4 (acender o Supremo, mote da Centelha, 6 losangos) junto com o MOB-5. O cut-in em tela cheia espera a arte (P10/cota) e a AUT-4. |
| DS-3 | **AUT** | Depende da J.5 (AUT-2). A Ressonância sozinha entra no Lote 2 se a AUT-4 permitir. |
| DS-4 | **AUT** | Depende da J.5. |
| DS-5 | **A · Lote 2** | |
| DS-6 | **A · Lote 2 (baixa)** | |
| Assets 1–3 | **AUT** | Cota de imagem (P10). O sprite de preparo do lobo só se a J.5 seguir. |

### RPG
| Id | Veredito | Motivo / ajuste |
|---|---|---|
| RPG-1 | **AUT ≡ PR-3/DP-1** | Ver AUT-1. |
| RPG-2 | **AUT** | Ruleset novo. Recomendo começar pela (a), estratificada, que é barata. |
| RPG-3 | **AUT** | Muda o prêmio. Depende da RPG-1. |
| RPG-4 | **AUT** | É B, mas pede ruleset novo. Recomendo aprovar junto com a RPG-1. |
| RPG-5 | **ADI** | Depois da J.5 e da M0. |
| RPG-6 | **ADI** | Depois de ST-3/ST-5 (o mesmo gancho Presente→Presente). |

### Card game
| Id | Veredito | Motivo / ajuste |
|---|---|---|
| M0 | **A ≡ BE-1 → L1-5** | Só nos harnesses de teste. Não mexer no `BotDecisionTrace` de `main`. |
| CG-1 | **AA · Lote 2, condicionada à AUT-2** | Primeiro como variante de afinação (`DUO_BREAK_TUNE`), sem mudar o catálogo da J.5. É o experimento que decide a DQ-3. |
| CG-2 | **AUT** | Regra T nova. Testar depois da CG-1. |
| CG-3 | **AA → L1-6** | Mostrar só o verbo do próximo passo ("depois: Uivo"), sem valor nem alvo. Kael fica fora. O teste precisa cobrir controle e cancelamento. |
| CG-4 | **AUT / ADI** | Muda a regra B do GDD §6.3. Só depois da M0. |
| CG-5 | **ADI** | Conflita com a CG-3 (ver §5) e custa BE-2. Depois da M0. |
| CG-6 | **AA · Lote 2** | Esconder o "Curar" só na UI. O enum `PingType` está no protocolo e no save e não pode perder valor. |
| DQ-1..4 | **AUT** | Ver AUT-2. Concordo com a recomendação do card game. |

### Mobile
| Id | Veredito | Motivo / ajuste |
|---|---|---|
| MOB-1 | **A ≡ PR-1 → L1-4** | |
| MOB-2 | **AA · Lote 2 (o primeiro)** | Política nova `bridge-10`, atrás de chave de debug e com simulação. Tornar padrão é AUT-3. Destrava o chip do solo da UX-3. |
| MOB-3 | **A ≡ UX-1 → L1-2** | |
| MOB-4 | **AUT** | Economia de Centelhas, ruleset novo. |
| MOB-5 | **AA · Lote 2 ≡ DS-2 parcial** | Encurtar o miúdo e manter ou alongar o clímax. Vibração com interruptor. Sem camada nova de VFX. |
| MOB-6 | **AA · Lote 2** | Dicas reduzidas a 4 e marcos de ato entram. "Pular o deck sem escolha" não se aplica no release enquanto existir o empréstimo universal. |

### UX/UI
| Id | Veredito | Motivo / ajuste |
|---|---|---|
| UX-1 | **AA → L1-2** | Só o lado do inimigo, a partir da mesma simulação do `preview`, numa função não serializada (não mexer em `PlanPreview`, que vai pelo fio). A Vida projetada do herói fica fora: exigiria simular inimigos e o plano do parceiro. |
| UX-2 | **A → L1-1** | Inclui a correção da A8. A face da carta continua sem número, então não é decisão do autor. |
| UX-3 | **AA → L1-3** | O chip do bot no solo é impossível hoje (afirmação 7). Ele fica para depois da MOB-2. Agora entram o botão "Combinar", os sinais na tela de passe, o chip na dupla local e a retirada da barra morta. |
| UX-4 | **AA · Lote 2** | O "dano evitado" sai do motor. |
| UX-5 | **A ≡ L1-3** | |
| UX-6 | **A · Lote 2** | Junto com as correções de texto. |
| UX-7 | **A · Lote 2** | |
| UX-8 | **A · Lote 2** | |
| Quebra 1–5 | **AUT** | Depende da J.5. |

### Backend
| Id | Veredito | Motivo / ajuste |
|---|---|---|
| BE-1 | **A → L1-5** | |
| BE-2 | **ADI** | Esforço G. Só quando houver padrão de inimigo aprovado (CG-5). |
| BE-3 | **AA · Lote 2** | Necessária para corrigir o perfil `COOP` (DQ-2). |
| BE-4 | **A · Lote 2** | |
| BE-5 | **ADI** | Esperar a 2ª mecânica cooperativa. |
| BE-6 | **A · Lote 2** | |

### Storytelling
| Id | Veredito | Motivo / ajuste |
|---|---|---|
| Incoerências 6, 7 e 9 | **AA · Lote 2** | Textos que prometem regra ou contradizem o jogo, sem lore nova: `PrologueScreen:83`, guia `:202`, `HowToPlayGuide:43`, `WorldVisualAssets:260`, "Vida final" no texto do fim. `NarrationAssets:140` é falado e exige regravar a voz (vai com o ST-1). Conferir os goldens de jornada antes de mexer em texto do core. |
| Incoerências 4 e 8 | **A (só documento)** | |
| ST-1..ST-6 | **AUT** | Lore canônica (AUT-5). O ST-3 e o ST-5 pedem uma condição de eco Presente→Presente, de esforço M no backend. |

### Produto
| Id | Veredito | Motivo / ajuste |
|---|---|---|
| PR-1 | **AA ≡ MOB-1 → L1-4** | Só local, sem `INTERNET`, num arquivo à parte do save. |
| PR-2 | **AUT (DP-5)** | O prompt de exportação no app entra no Lote 2. |
| PR-3 | **AUT-1** | |
| PR-4 | **AUT-2** | |
| PR-5 | **ADI** | Depois do D7. |
| PR-6 | **AUT-3** | |
| PR-7 | **AUT-4** | |
| PR-8 | **ADI (DP-8)** | Não bloqueia o protótipo. |
| PR-9 | **AUT (DP-8)** | Obrigatória antes de qualquer cobrança. |

## 2. Lote 1

Critérios cumpridos pelos seis itens: nenhum depende de decisão do autor, nenhum muda `5.0-J.4` nem rulesets antigos, todos mexem no "vazio" ou destravam medição, e todos cabem em esforço P ou M.

Pronto, para todos os itens:
- `:core:test`, `:server:test`, `:app:testDebugUnitTest` e lint verdes, com 18/18 goldens idênticos e `VfxStyleGuardrailTest` verde;
- testes instrumentados e capturas inspecionadas em 360 dp com fonte 1,0× e 1,5× para itens de UI;
- no remoto, as prévias novas ficam ocultas quando não há dado remoto (padrão `remote?.data?.x ?: motor`);
- ROADMAP e Floorplan atualizados na mesma entrega.

| Id | Objetivo | Escopo (arquivos) | Fora | Pronto quando | Riscos | Dono |
|---|---|---|---|---|---|---|
| **L1-1** Número no alvo (UX-2 + A8) | Comparar opções sem tocar carta por carta | `CombatScreen.kt` (572-592, 922-936), `BattlefieldStage.kt` (chip junto ao ◎), `CombatQuickSelection.kt:108-128` | Número na face; chip "+1 Quebra" | `DirectTargetInteractionTest`/`GameplayClarityTest`: chip = `predictedReceivedDamage` por alvo, com 2 e 3 inimigos; teste JVM do resumo com o alvo escolhido | Chip encobrir o sprite | frontend (especificação: ux) |
| **L1-2** O plano no campo (UX-1 ≡ MOB-3 + DS-1) | Ver o que o plano tira e quem leva o golpe | core: nova função pura (ex.: `PlanOutcome`) que reaproveita o laço do `GameEngine.preview` sem duplicá-lo, e `announcedThreatOn(state, hero)`. App: `BattlefieldStage.kt` (522-660, 776-826), `EnemyStaging.kt` (BossBar), `BattleHud.kt`, `CombatScreen.kt` | Vida projetada do herói; ler o plano do parceiro; mexer em `PlanPreview` | Teste de core: estado do inimigo previsto = resolução com o parceiro passando, 1.000 sementes no J.4, 0 divergências; saída do `preview` inalterada. Telas: `enemy-projected:<id>`, "Cai antes de agir", ameaça na ficha | Poluição com 3 inimigos; o fantasma ser lido como garantia (rótulo "seu plano") | backend (core) → frontend |
| **L1-3** Sinais à vista e botão honesto (UX-3 ajustada + UX-5) | Trazer a cooperação para a tela principal | `CombatScreen.kt` (1282, 1538-1611, 326-347; apagar 1329), `HomeAndAdventureScreens.kt:603` | Chip do bot no solo (MOB-2); botão "Quebrar" | Testes: "Combinar" de 48 dp visível; sinais do 1º jogador na tela de passe; `combat-confirm` diz "Passar a vez" (secundário) ou "Lutar"; pips sem ◆; `FinishLayoutTest` e `ApprovedCombatLayoutTest` a 1,5× | Barra apertada em 360 dp | frontend (especificação: ux) |
| **L1-4** Telemetria de ritmo e retenção local (MOB-1 ≡ PR-1) | Medir sessão, replay, passe e abandono | `core/replay/PlaytestReport.kt`, `TelemetryRecorder.kt`, `RessonanciaViewModel.kt` (só ganchos), registro de produto em arquivo próprio via `SaveRepository`, exportação | Rede, `INTERNET`, prompt de exportação (Lote 2) | JVM: ida e volta pela serialização; relatório antigo lido; `@EncodeDefault(NEVER)`; D1/D3/D7 com relógio falso; `PersistenceAndContinuityTest` verde; nada lido por RNG ou regra | Crescimento do relatório; conflito com FE-1 no VM | backend |
| **L1-5** Sonda de decisões (BE-1 ≡ M0) | Linha de base de "turno com decisão" | novo `core/src/test/.../playtest/DecisionProbe.kt`, opt-in no estilo dos harnesses | Código de `main` | Valores travados com sementes fixas no J.4; relatório por luta (vila, caravana, rastros, ravinas, Ancestral, Kael); J.5 × J.4 na caravana | Métrica relativa ao bot (mede opções, não diversão) | backend + gd-cardgame |
| **L1-6** Prenúncio do ciclo (CG-3) | Planejar entre turnos | core: função pura que lê a mesma tabela do anúncio (`EnemyRules` ou `EnemyForecast.kt`); app: linha na placa de intenção (`EnemyStaging.kt`/`BattlefieldStage.kt`) | Kael; valor e alvo; CG-5 | Core: prenúncio(T) = revelação(T+1) por 12 turnos, para cada perfil de ciclo (incluindo os da J.5), com e sem controle; UI: texto e TalkBack | Prenúncio falso se um controle mexer no ciclo | gd-cardgame (especificação) → backend → frontend |

**Paralelismo, por conjunto de arquivos:**
- **Trilha A, UI de combate, sequencial e com um único dono (frontend):** L1-1 → L1-3 → L1-2 (UI) → L1-6 (UI). Todos tocam `CombatScreen`, `BattlefieldStage` ou `EnemyStaging`. Nenhum deles edita o VM.
- **Trilha B, core de prévia, em paralelo com A:** as funções de L1-2 e L1-6 em `GameEngine.kt` e arquivos novos de `core/rules`. Precisa terminar antes da etapa de UI de L1-2 na trilha A.
- **Trilha C, em paralelo:** L1-4 (`core/replay`, `TelemetryRecorder`, VM, persistência). Não tem arquivo em comum com A nem com B.
- **Trilha D, em paralelo:** L1-5 (só `src/test`). Se precisar de propriedade opt-in no `core/build.gradle.kts`, combinar com C.

## 3. Lote 2 e adiados

**Lote 2, nesta ordem:**
1. MOB-2, como política `bridge-10` em debug, com simulação. Depois o chip do solo da UX-3.
2. MOB-5 ≡ DS-2 (itens 2 a 4): ritmo do replay, vibração, losangos do Supremo, mote da Centelha.
3. UX-4: resumo do turno, com o "dano evitado" saindo do motor.
4. FE-1 ajustado, depois de medir.
5. Textos sem lore nova, junto com UX-6, UX-7 e UX-8.
6. MOB-6 (exceto pular o deck).
7. FE-5(1), mais o teste exaustivo da FE-2.
8. BE-6, BE-4 e BE-3.
9. DS-5, DS-6 e CG-6.
10. Prompt de exportação do PR-2.

**Trilha J.5, se o autor aprovar a AUT-2:**
1. Commit da J.5.
2. CG-1 como variante de afinação.
3. DQ-1 e DQ-4 (`bridge-10`).
4. FE c.2–c.5.
5. FE-5 (2 e 3).
6. UX Quebra 1–5.
7. DS-3 e DS-4.

**Adiados:** FE-3, FE-4, FE-6, BE-2, BE-5, CG-4, CG-5, RPG-5, RPG-6, PR-5, PR-8, o cut-in do Supremo com arte nova, P10.

## 4. Decisões do autor, por impacto

| # | Pergunta | Opções | Recomendação | Bloqueado sem ela |
|---|---|---|---|---|
| **AUT-1** | Empréstimo universal no release (RPG-1, PR-3, DP-1, DP-6) | (a) manter; (b) tirar e oferecer "Testar nesta jornada", 1 técnica; (c) tirar e oferecer técnicas na jornada (ruleset J.6) | Primeiro, já: tirar as **reprovadas** do empréstimo, o que alinha o código ao que README e ROADMAP registram. Depois (b) na próxima build do Alpha, e (c) como candidata medida. Decidir junto o r do J.4 (DP-6): o teste precisa medir a loja viva. | Sentido dos Diamantes e da loja, RPG-1/3/4, pular o deck (MOB-6), métricas do PR-3 |
| **AUT-2** | Destino da J.5 e DQ-1..4 | Seguir com ajustes, substituir ou arquivar | Seguir. DQ-1: sim, por encontro. DQ-2: sim, critério em duas partes. DQ-3: manter 5 e testar antes a CG-1, depois a CG-2. DQ-4: sim, só no Chamado, com `bridge-10`. Autorizar o commit do diff. | Toda a trilha J.5, DS-3/4, Onda e Dragão à venda num futuro padrão |
| **AUT-3** | Modo principal (DP-2) e bot que anuncia antes (MOB-2, PR-6) | Solo com bot ou co-op; anúncio sim ou não | Solo com parceiro tático como modo principal; o MOB-2 vira padrão se a simulação e uma partida com pessoas aprovarem | Chip do solo, onboarding, ficha da loja |
| **AUT-4** | Congelar polimento (DP-3, PR-7) | Congelar tudo; congelar com exceção; não congelar | Congelar arte e VFX novos e o fps acima de 60. Liberar legibilidade e ritmo dos momentos cooperativos (tempo de quadro, vibração) | DS-2 completo, DS-3, assets |
| **AUT-5** | Lore canônica (ST) | Aceitar a premissa do ST ou outra | Aceitar: Kael como Portador que perdeu a dupla, heróis recém-unidos, Sino em dois tons, o fim abre a Fenda, Ilsa dos fios (gelo só no efeito) | ST-1..6, regravação de voz, nomes dos Supremos |
| AUT-6 | Supremo alcançável em toda luta (MOB-4) | A (carregar Centelhas) ou B (começar com 2) | B, em candidata, depois da M0 | Clímax nas lutas comuns |
| AUT-7 | RPG-2/3/4 | Ruleset novo | RPG-4 e RPG-2(a) primeiro | Meta da jornada |
| AUT-8 | DP-5, DP-7, DP-8 | Tamanho do Alpha, remoto, receita e backup | Alpha com 12–20 pessoas e exportação manual; nada de `INTERNET` agora; remoto decidido depois do D7; PR-9 antes de cobrar | Dados humanos, comercial |
| AUT-9 | Fôlego (CG-4) | Sim ou não | Decidir depois da M0 | — |

## 5. Contradições e erros factuais

1. **FE-1:** a correção proposta ("só o passo em destaque") já é o comportamento atual. O ganho real está em não gravar durante a reprodução. O relatório também não citou o bot planejando na thread principal.
2. **UX-3 × afirmação 7:** "chip visível no solo com o bot sinalizando" não existe enquanto o bot planejar depois do humano. Depende da MOB-2.
3. **MOB-6:** a premissa "coleção base, sem escolha" falha no release, onde o empréstimo universal sempre oferece escolha.
4. **CG-3 × CG-5:** intenções que reagem ao estado tornam o prenúncio falso. Se as duas entrarem, o prenúncio tem de ser condicional.
5. **DS-2/DS-3 × MOB-5 × PR-7:** um relatório quer o replay mais longo e com mais VFX, outro quer o replay mais curto e congelar o VFX. A síntese está em MOB-5 ≡ DS-2 parcial: encurtar o miúdo, manter o clímax, sem camada nova.
6. **RPG-1 × PR-3:** as duas tiram o empréstimo universal, mas com desenhos diferentes. Fundidas na AUT-1.
7. **Backend J1:** a Guarda 14 está no contrato e não é vazamento. Ela contamina só a comparação J.5 × J.4.
8. **CG §3:** o mecanismo está confirmado, mas "por isso reprovam" ainda é hipótese.
9. **Derrota de Kael `nov+nov` no J.4:** 28,5% (RPG) contra 28,9% (ROADMAP). As fontes são diferentes; usar o número do ROADMAP.
10. **README e ROADMAP × código:** o documento fala em emprestar "as 18 técnicas", mas o código empresta também as reprovadas e o kit substituído.
11. **Storytelling:** `NarrationAssets:140` é narrado. Corrigir só a legenda dessincroniza o áudio.
12. **DS-1 e UX-6:** somar dano na UI fere a regra "a tela não soma regra". A soma vai para o core.
13. **CG-6:** apagar `PingType.HEAL` quebraria protocolo e save. A solução é esconder o sinal na UI.

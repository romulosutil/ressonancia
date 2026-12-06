# Feedback 04 — Level Design, ritmo da jornada e variedade de fases

Projeto: `C:\Users\sutil\dev\Pessoal\rpg-coop`. Jogo Android em Kotlin com Compose.

## Origem

Apontamento #3 do testador: *"O level design ta parecendo meio estranho"*.

## Leitura obrigatória antes de editar

- `AGENTS.md`, `README.md` e `docs/ROADMAP.md`
- `docs/jornada-0.3.0.md`, `docs/jornada-0.3.0-calibracao.md` e `docs/design-system-cenarios-diorama-25d.md`
- `android/core/src/main/kotlin/br/com/ressonancia/core/content/Journey.kt` (`JourneyCatalogue.world1`, `JourneyCatalogue.volteria`, `JourneyBalance`)
- `android/core/src/main/kotlin/br/com/ressonancia/core/adventure/JourneyDirector.kt`
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/JourneyScreens.kt` (`JourneyDeckStep`, `JourneySceneScreen`)
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/JourneyMapArtwork.kt` e `JourneyMap.kt`
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/BattlefieldStage.kt`, `EnemyImmersion.kt` e `ui/diorama/DioramaBiomeCatalogue.kt`

## Portão obrigatório antes de mexer no `:core`

Como a frase *"O level design tá parecendo meio estranho"* é ampla, este trabalho se divide em **3 frentes** (A, B e C):
- **Frentes A e B** atuam só em `:app` (ritmo entre telas e clareza visual do mapa/arenas), sem alterar regras nem balanceamento.
- **Frente C** envolve composição de encontros em `Journey.kt` (`:core`) e diferenciação visual dos inimigos.
- **Regra:** antes de alterar qualquer encontro ou número em `:core`, apresente ao autor um resumo curto dos achados e confirme se o testador detalhou algum ponto específico e se a Frente C deve alterar o catálogo do `:core` agora.

## Diagnóstico inicial no projeto

1. **Fricção e paradas burocráticas no fluxo da jornada (`JourneyDirector.kt`, `JourneyScreens.kt`):**
   - Entre a escolha da cena e o combate, o jogador passa por `JourneyPhase.DECK` (`Montar decks`) **antes de cada luta** (Ato 1, Ato 2, Ato 4, Ato 5), mesmo quando acabou de lutar e não recebeu nenhuma carta nova ou empréstimo.
   - Somado a cena de texto → escolha → confirmar → montar deck → combate → bênção → popup de travessia de `0,78 s`, a progressão parece fragmentada e lenta.
2. **Mapa linear sem leitura de encontro nem ramificação (`JourneyMapArtwork.kt`):**
   - A trilha exibe 5 nós ligados por uma linha única genérica, sem distinguir visualmente o que é combate comum, escolha/Prova, acampamento, elite ou chefe, nem refletir os ramos escolhidos pelo jogador (Vila vs. Rastros, Caravana vs. Pântano, Sentinela vs. Selos/Ravinas).
3. **Repetição de encontros e inimigos "clonados" no palco (`Journey.kt`, `BattlefieldStage.kt`):**
   - Em Solvarra (`JourneyCatalogue.world1`), quem segue pela rota direta pode enfrentar `2 Eco-Lobos` (Ato 1 Vila) → `3 Eco-Lobos` (Ato 2 Caravana) → `2 Eco-Lobos` de novo (Ato 4 Ravinas) até chegar a Kael.
   - Na arena (como visto no print da Vila), múltiplos inimigos iguais usam o mesmo sprite (apenas espelhado ou deslocado) no meio de uma rua estreita, enquanto o Diorama 2.5D completo hoje existe só para as Ruínas (Vila, Estrada e Portão de Cinzas ainda usam fundo estático 2D).

## Passos

### Frente A — Ritmo e redução de atrito entre fases (`:app`)
1. Mapear a sequência completa de telas do Ato 1 ao Ato 5 em Solvarra e Voltéria (contando toques obrigatórios entre combates).
2. Tornar o passo `Montar decks` inteligente na UX (sem quebrar o contrato de `JourneyDirector` nem saves salvos):
   - Se for o primeiro combate da jornada, ou se houve mudança real de pool (nova carta comprada no Mercador, empréstimo pós-luta/Prova, desbloqueio ou alteração pendente), destacar a revisão do deck;
   - Nos demais atos em que o deck já é válido e nada novo entrou, oferecer um atalho direto para lutar (ou botão secundário discreto `"Editar deck"` antes de iniciar), evitando obrigar o usuário a confirmar os mesmos decks 4 vezes por jornada.
   - Garantir que `REMOTE_ROOM` e testes existentes de `JourneyPhase.DECK` continuem compatíveis.

### Frente B — Mapa de progressão legível (`JourneyMapArtwork.kt`, `JourneyMap.kt`)
1. Evoluir `JourneyMapArtwork` para que cada nó mostre claramente seu papel na jornada (ícones distintos para Combate, Prova/Atalho, Acampamento/Mercador, Elite e Chefe) em vez de círculos quase idênticos.
2. Representar na trilha (no mapa expandido e, de forma resumida, na faixa superior) a bifurcação/escolha realizada em cada ato concluído (e os caminhos possíveis no ato atual), tornando tangível o senso de rota e consequência.
3. Garantir boa leitura a `360×640 dp` e em `font_scale = 1.5`, tanto em Solvarra quanto em Voltéria.

### Frente C — Variedade de encontros e staging de inimigos (`BattlefieldStage.kt`, `EnemyImmersion.kt`, e `Journey.kt` se aprovado pelo autor)
1. **Diferenciação visual de inimigos idênticos no palco (`:app`):**
   - Quando houver 2 ou 3 inimigos do mesmo `EnemyKind` (ex.: `2 Eco-Lobos` na Vila ou `3 Eco-Lobos` na Caravana), aplicar variações sutis de staging: leve variação de escala/profundidade por posição, fase de respiração (`idleClock`) defasada por `instanceId` para não respirarem em uníssono mecânico, e sutil variação de contraste/luz de recorte (ex.: líder ligeiramente destacado) + correção de enquadramento na Vila.
2. **Alinhamento de arenas Diorama 2.5D (`:app`):**
   - Documentar (ou executar, se o lote de arte estiver liberado e no escopo aprovado) a coerência espacial de câmera/horizonte entre Vila, Estrada, Ruínas e Portão de Cinzas para que a transição de biomas tenha a mesma qualidade 2.5D do piloto das Ruínas.
3. **Variedade de encontros em Solvarra (`:core` — somente após aprovação explícita do autor no Portão):**
   - Avaliar troca de composição onde há repetição pura de lobos (ex.: Ravinas no Ato 4 ou Rastros/Caravana), mantendo a curva de dificuldade e a narrativa coerentes.
   - Caso `:core` seja editado, reexecutar obrigatoriamente os **18/18 goldens**, os harnesses de calibração (`jornada-0.3.0-calibracao.md`) e a paridade das alternativas, atualizando apenas o que for aprovado.

## Verificação obrigatória

- Bateria JVM completa (`--rerun-tasks`):
  - `:core:test` (e `18/18` goldens + calibração caso Frente C altere `:core`)
  - `:server:test`
  - `:app:testDebugUnitTest`
- `:app:lintDebug` com `0` erros.
- Testes instrumentados no emulador/aparelho:
  - `JourneySceneTest`
  - `DioramaRuinsVisualTest`
  - `EnemyImmersionVisualTest`
  - `BossStagingVisualTest`
  - `CollectionAndDeckScreensTest`
- Evidência em `entregas/evidencias-0.7.0/etapa-level-design.md` com capturas do mapa renovado, fluxo enxuto entre atos e arenas com múltiplos inimigos.

## Roadmap, Floorplan e higiene (obrigatório ao fechar)

Conforme `AGENTS.md`:
1. Atualizar `docs/ROADMAP.md` (linha de estado, testes por módulo, verificação em aparelho e `"Última atualização"`).
2. Atualizar o mapa Floorplan: `.\scripts\floorplan.ps1 refresh`, `describe` para arquivos novos ou marcados (em português, para leitor não técnico), atualizar `android/floorplan/recent-work.json` e rodar `build`.
3. Rodar `.\scripts\higienizar.ps1` (simulação) e `.\scripts\higienizar.ps1 -Aplicar` após conferir alvos.

## Não faça

- Não altere encontros, curvas de dano ou ouro/diamantes no `:core` sem aprovação explícita do autor no portão inicial.
- Não quebre a retomada de saves existentes (`0.6.0` / `0.7.0`) nem as salas remotas.
- Não introduza variação visual em inimigos duplicados que quebre a área de clique/arraste (`laneBounds` / `onEnemyBounds`) ou os pisos do Kael (P36).

## Pronto quando

- O ritmo entre escolha, combate e recompensa perdeu passos burocráticos repetitivos.
- O mapa da jornada comunica tipo de encontro e ramificações com clareza.
- Inimigos repetidos na mesma arena têm presença/ritmo distintos em vez de parecerem cópias idênticas (e encontros repetitivos foram tratados conforme decisão do autor).
- Bateria JVM, lint, instrumentados, Roadmap, Floorplan e higiene estão atualizados.

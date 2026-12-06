# Feedback 03 — Prêmios com emoção e textos curtos (Bênçãos e Empréstimos)

Projeto: `C:\Users\sutil\dev\Pessoal\rpg-coop`. Jogo Android em Kotlin com Compose.

## Origem

Apontamento #2 do testador: *"'tá faltando emoção' nos prêmios, vc tem 3 coisas para escolher com textos muito grandes"*, com referência visual de revelação de prêmios / *loot box* em *cardgames mobile* (3 opções visuais lado a lado ou em destaque, abertura com impacto e leitura instantânea).

## Leitura obrigatória antes de editar

- `AGENTS.md`, `README.md`, `direcao_de_arte.md`, `docs/VFX_GUIDE.md` e `docs/ROADMAP.md`
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/JourneyScreens.kt` (`JourneySceneScreen`, `PerkBlessingCard`, `LevelUpBanner`, `JourneyPhaseContent`)
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/PostFightLoanScreen.kt`
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/PerkEmblems.kt`
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/RemoteJourneyScreens.kt`
- `android/core/src/main/kotlin/br/com/ressonancia/core/content/Journey.kt` (`JourneyBalance.perks` e constantes `PERK_*`)
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/audio/SoundEffectsManager.kt`
- Testes: `JourneySceneTest.kt`, `JourneyNarrationAndEmblemsTest.kt`, `LargeFontWordSafeLabelsTest.kt`, `VolteriaLoanAndMarkTest.kt`

## Diagnóstico no código atual

1. **Tela de Bênçãos (`JourneyPhase.PERK_PICK` em `JourneyScreens.kt`):**
   - Reaproveita o mesmo molde utilitário da tela de cena (`JourneySceneScreen`), carregando barra do mapa, linha de HP de Rhen/Ilsa, narração *"Escolha uma bênção para o resto da jornada."*, e 3 faixas horizontais empilhadas (`PerkBlessingCard`).
   - Cada faixa exibe texto demais de uma vez: nome + linha de afinidade (`· age no combate`) + badge `"Só em cooperação"` + frase inteira de `lorePt` em itálico + descrição completa da regra — e, ao tocar, ainda abre embaixo a caixa `"O que muda: ..."` repetindo o mesmo texto.
   - Não há nenhum ritual de recompensa (abertura de selo/baú, revelação em cascata, partículas, som de descoberta nem foco visual nos 3 prêmios).
2. **Empréstimo pós-luta (`PostFightLoanScreen.kt`):**
   - Também empilha 5 linhas de texto por opção (título, raridade + alternativa, efeito Bronze, troca, sinergia) além de cabeçalho, mapa e `"O que muda"`.

## Passos (somente `:app`; manter sorteio determinístico, números e regras intocados no `:core`)

1. **Criar tela dedicada de Recompensa de Bênçãos (`PerkRewardScreen.kt` ou equivalente em `ui/`):**
   - Em `JourneyPhaseContent` (`JourneyScreens.kt`), direcionar `JourneyPhase.PERK_PICK` para a nova tela dedicada de recompensa (mantendo integração com `LOCAL_DUO`: tela de passar o aparelho, desempate e `RemoteJourneyScreens.kt` caso use `PERK_PICK`).
2. **Ritual de abertura com emoção (respeitando acessibilidade e toque para pular):**
   - Sequência curta e marcante (`~0,9s–1,2s` no total; tocar na tela avança/pula; instantânea quando `reducedMotion` ou `systemAnimationsOff()` estiver ativo):
     1. Selo/arca rúnica de recompensa pulsa no centro, abre com clarão suave e partículas (`VfxShaders` / `Canvas` na paleta da era + cue sonoro);
     2. As 3 cartas de Bênção entram e fazem **flip 3D em cascata** (`rotationY` com `cameraDistance`), revelando os `PerkEmblem`s com halo luminoso na cor de afinidade (Rhen = brasa, Ilsa = gelo/ciano, Dupla = ouro).
3. **Cards de prêmio visuais e com texto mínimo na frente:**
   - Remover da tela de prêmio o ruído burocrático (tira de mapa, linha de HP solta, caixa de texto *"Escolha uma bênção..."* e a caixa `"O que muda"` duplicando o efeito).
   - Manter no topo apenas o essencial de recompensa: `LevelUpBanner` (quando houver `lastLevelUp`), `NoticeBanner` de Diamantes (quando houver) e o título celebratório (*"Escolha sua bênção"* / voto da dupla).
   - Exibir as **3 opções como cartas verticais de prêmio** (lado a lado em 3 colunas no centro da tela em larguras padrão, com adaptação segura ou carrossel/grade limpa para `360×640 dp` e `font_scale = 1.5` sem cortar texto).
   - Na frente de cada carta mostrar apenas:
     - `PerkEmblem` grande em medalhão iluminado;
     - Nome curto da Bênção;
     - Selo compacto de dono/tipo (`Rhen`, `Ilsa`, `Dupla` e badge de cooperação quando `perk.cooperative`);
     - **1 linha curta e direta de impacto** com o número em destaque (ex.: `"+25% no próximo Ataque ao sofrer dano"`, `"+8 Guarda no Turno 1"`, `"+6 Vida máx. + cura"`), gerada por um mapeador puro na UI (ex.: `perkHeadlineEffectPt(perk, bridgeNamePt)`) que lê **sempre** as constantes de `JourneyBalance` (nunca números literais soltos).
   - Ao selecionar uma carta:
     - Ela ganha destaque visual claro (elevação/escala, borda dourada/afinidade, halo);
     - Um rodapé compacto mostra a regra completa (e opção/botão discreto `"Lore / Detalhes"` para quem quiser ler `perk.lorePt`, sem poluir a escolha) + o botão principal (`"Receber ${perk.namePt}"` ou voto da dupla).
   - Ao confirmar, tocar micro-celebração (`~260 ms`, instantânea em `reducedMotion`): a carta escolhida brilha e sobe enquanto as outras 2 recuam antes de disparar `onSelectOption`.
4. **Enxugar `PostFightLoanScreen.kt` no mesmo espírito:**
   - Dar mais peso visual à face da carta (`GameCardFace` maior), mostrar o nome + efeito Bronze direto em 1–2 linhas e recolher `tradeoffPt` / `synergyPt` / alternativa para um bloco de detalhe da carta selecionada (ou toggle `"Ver troca e sinergia"`), eliminando o excesso de texto simultâneo e a repetição do `"O que muda"`.
5. **Preservar acessibilidade e atualizar testes explicitamente:**
   - Garantir áreas tocáveis `>= 48.dp`, `contentDescription` completo no TalkBack (incluindo efeito e lore na semântica), `WordSafeText` contra quebra de palavras, e `testTag`s consistentes (`level-up-banner`, `journey-notice`, `scene-option:<id>`, `scene-option-badge:<id>`, `perk-emblem:<key>`, `journey-confirm:<id>`).
   - Atualizar `JourneySceneTest.kt` onde hoje exige o texto de `lorePt` visível diretamente no card sem expandir detalhes.

## Verificação obrigatória

- Novo teste unitário JVM cobrindo todos os `JourneyPerkId.entries` em `perkHeadlineEffectPt(...)` garantindo que nenhum valor numérico está ausente ou divergente de `JourneyBalance`.
- Bateria JVM completa (`--rerun-tasks`):
  - `:core:test` (`git diff android/core` vazio)
  - `:server:test`
  - `:app:testDebugUnitTest`
- `:app:lintDebug` com `0` erros.
- Em emulador (`360×640 dp`) e/ou aparelho físico (`font_scale = 1.0` e `1.5`):
  - `JourneySceneTest`
  - `LargeFontWordSafeLabelsTest`
  - `VolteriaLoanAndMarkTest`
- Capturas reais (antes da abertura, 3 cartas abertas, carta selecionada, fonte `1.5×`) e vídeo curto (`screenrecord`) da revelação das 3 bênçãos em `entregas/evidencias-0.7.0/`.

## Roadmap, Floorplan e higiene (obrigatório ao fechar)

Conforme `AGENTS.md`:
1. Atualizar `docs/ROADMAP.md` (linha de estado, testes por módulo, verificação em aparelho e `"Última atualização"`).
2. Atualizar o mapa Floorplan: `.\scripts\floorplan.ps1 refresh`, `describe` para arquivos novos ou marcados (em português, para leitor não técnico), atualizar `android/floorplan/recent-work.json` e rodar `build`.
3. Rodar `.\scripts\higienizar.ps1` (simulação) e `.\scripts\higienizar.ps1 -Aplicar` após conferir alvos.

## Não faça

- Não altere `:core` nem `:server` (sorteio `offerPerks`, constantes `JourneyBalance.PERK_*`, regras de empréstimo ou goldens).
- Não escreva números de bônus/dano/vida hardcoded fora das constantes de `JourneyBalance`.
- Não trave o jogador em animação longa não-pulável nem ignore `reducedMotion` / `systemAnimationsOff()`.
- Não quebre o fluxo de voto em `LOCAL_DUO` nem de sala remota.

## Pronto quando

- Escolher entre os 3 prêmios tem abertura/revelação emocionante estilo cardgame mobile e leitura rápida em 1 linha de impacto por card.
- Textos longos e lore ficam sob demanda sem poluir as cartas.
- Testes JVM, lint, instrumentados em `360×640 dp` (fonte `1.0` e `1.5`) e vídeo/capturas aprovam a entrega.
- Roadmap, Floorplan e higiene estão atualizados.

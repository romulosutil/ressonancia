# Validação — Ressonância 0.5.1

30/10/2026 · pacote `br.com.ressonancia.prototype` · versionCode 38 · Android mínimo API 26 · targetSdk 35 · protocolo remoto 3 (igual ao 0.3.0).

**O que mudou em relação à 0.5.0: Luz-fátua e Olhar do Inverno recalibrados no motor, Kael grande e inteiro com a barra de chefe no cabeçalho, indicador de geada, tela de deck redesenhada e contorno das cartas sem a marca preta.** O motor mudou (`:core`). O servidor e o protocolo não mudaram, e o servidor continua o 0.3.0.

## O que mudou

- **Luz-fátua (motor, D/B).** Agora só segura o herói que ainda tinha pelo menos 20% da Vida máxima antes do golpe (`JourneyBalance.lastStandHolds`, `PERK_LAST_STAND_MIN_HP_PCT = 20`). O resto continua igual: uma vez por jornada, gasta só na vitória e deixa o herói com 1 de Vida. Na simulação, o efeito no par novato contra Kael caiu de **−6,8 para −2,9 pp** [−3,7; −2,2]. Estava acima do limite de 5 pp na 0.5.0 e agora está abaixo: corrigido. Detalhes na [calibração §13.1](../docs/jornada-0.3.0-calibracao.md).
- **Olhar do Inverno (motor, D/B).** O Congelar de Ilsa deixa o alvo com geada até o fim do turno T+2 (`PerkTriggerState.frostUntilTurnByEnemy`, `PERK_FROZEN_TARGET_ILSA_LINGER_TURNS = 2`). O bônus segue +25% e é calculado pela mesma função de dano na prévia, no bot e na resolução. Na simulação, o efeito foi de **−0,2 para −2,1 pp** [−2,9; −1,4]. Um combate salvo pela 0.5.0 não tem o campo novo e mantém a regra antiga.
- **Geada visível.** O chip de estados do inimigo mostra "❄ Geada · N" em cor de controle esmaecida enquanto o motor ainda trata o alvo como "com geada". Com três inimigos aparece "❄ N"; na barra de chefe, "❄N" ao lado da Vida. O valor vem de `enemyFrostTurnsLeft`, que lê o estado do motor, e o N conta o turno atual. Não há regra nova de dano. Sem a bênção, o chip não aparece. A descrição acessível diz "Com geada por N turnos: Olhar do Inverno, Ilsa causa mais dano".
- **Kael grande e inteiro.** No primeiro ajuste desta etapa (barra dentro do palco), o Kael cabia sob a barra, mas tinha só ~107 dp de pintura a 360×640 e ~67 dp na reprodução. Agora:
  - **A barra de chefe é a linha do cabeçalho** (`BossBarSlot`). No combate ela fica à esquerda do menu e do chip "✦ N" das bênçãos. Na reprodução local ela ocupa o lugar de "Turno N · Em combate", ao lado de "1x" e "Histórico", que ficaram mais estreitos. O palco recebe `bossBarInStage = false`.
  - Na versão compacta da barra, o nome é curto ("Kael"), a linha de Vida ocupa o resto da 1ª linha e os estados ficam ao lado dos números ("🔥1 ◇ ❄2"). A 2ª linha fica para a Carga e a intenção.
  - As tags não mudaram: `boss-bar:<id>`, `enemy-life:<id>` (caixa tocável para mirar o chefe) e `enemy-intent:<id>`.
  - **Folga de pose só onde há ataque** (`bossPoseHeadroom(spec, attackPoses)`). No planejamento só existem as poses de repouso, e a folga é 0,014, só a respiração. Na reprodução há também o golpe, e a folga é 0,116.
  - Durante a luta do chefe ficam 2 dp entre o cabeçalho e o palco. O "Ato 5 de 5 · Nível 5" e o selo de regras de teste passam para o menu.
  - Na sala remota, o combate mostra um botão "Sala" (`remote-connection`) ao lado da barra. **A reprodução remota mantém a barra no palco**, com a geometria anterior.
- **Tela de deck** (`DeckSelectionScreen.kt`): cena do ato atrás do cabeçalho, abas com retrato e gemas, habilidades como faces de carta com o nome legível abaixo, selo "+3 Ponte" e sinergia agrupada pela carta do parceiro. **Correção nesta entrega:** a tela lia `RulesetCatalogue.defaultRuleset`, e por isso `RulesetExplicitnessArchitectureTest` falhou na 1ª rodada do gate. Agora ela usa `journeyRuleset`, como a coleção (o deck só existe na jornada).
- **Contorno das cartas:** a borda quase preta virou o token `CardRim` #B08D57, aplicado pela máscara `ui_solvarra_card_frame_rim.png`, com sombra quente `CardLiftShadow`. O fundo escuro fica só atrás da janela da arte.
- **Referência E3:** a Sentinela Ancestral sobre magenta, para o prompt do lote 5, está em `assets-staging/inimigos/referencias/sprite_sentinela_ancestral.png`.
- Ferramenta de evidência: `JourneyEvidenceSaveCrafter` ganhou `state=deck`, que para na tela de deck antes da luta do ato.

## Entrega

- [APK debug assinado](ressonancia-0.5.1-debug.apk): **54.129.318 bytes**, [SHA-256](ressonancia-0.5.1-debug.apk.sha256) `cf1045d60ce69e9eef6e6ca3bec98595db75fa787e018786ab73314630ebbe05`. É o `app-debug.apk` do build final (conferido com `cmp`) e o mesmo instalado no emulador. Segundo o `aapt2`: versionCode 38, versionName 0.5.1, minSdk 26, targetSdk 35.
- O arquivo é ~5 MB menor que o da 0.5.0, mas o conteúdo é praticamente o mesmo: a soma das entradas do zip tem +0,1 MB, por causa da máscara do contorno. A diferença é de empacotamento.
- Certificado debug SHA-256 `b32160ef…cbecda`, o mesmo das versões anteriores: atualiza por cima da 0.5.0.
- **Servidor: sem mudança** (0.3.0).
- Evidências em [evidencias-0.5.1](evidencias-0.5.1/): `gate-gradle.log`, `gate-gradle-rodada1-falha.log`, `instrumented.log`, `instrumented-build-anterior.log`, capturas do app instalado (`360-app-real-*`, `414-app-real-*`) e quadros dos testes visuais (`teste-360/`, `teste-414/`).

## O que foi executado

| Verificação | Resultado |
|---|---|
| `BOT_DIGEST_SEEDS=200 BEHAVIOR_DIGEST_SEEDS=200 ./gradlew cleanTest :core:test :server:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest` (sem `--offline`: o plugin AGP não está no cache) | 1ª rodada: falhou em `RulesetExplicitnessArchitectureTest.defaultRulesetIsReadOnlyByCreationPaths` (tela de deck), corrigido. **Build final: `BUILD SUCCESSFUL` (4 min 40 s)** |
| JVM core | **309** testes, 2 ignorados (opt-in), 0 falhas |
| JVM servidor | **49** testes, 0 falhas |
| JVM app | **207** testes, 0 falhas. Novos: `BossStageTest.planningViewOnlyReservesTheBreath`, `withTheBarInTheHeaderKaelIsBigAndWhole` e `shortNameForTheHeaderBar`; `EnemyStagingTest.frostChipCountsTheTurnsTheEngineStillTreatsAsFrosted` |
| Emulador API 35, **360×640 dp**, APK final, classe por classe, `versionName=0.5.1` conferido antes de cada classe | **32 classes, 151 testes, 151 aprovados.** Entre elas: `BossStagingVisualTest` 18/18 (2 testes novos de geada, Kael sob a barra e dentro do palco em repouso, preparo, golpe e Fase 2), `CollectionAndDeckScreensTest` 12/12, `PolishV2LayoutTest` 7/7, `FullBleedCardsTest` 2/2, `JourneySceneTest` 2/2, `ProvaScreensTest` 4/4, `DamageAccountingPresentationTest` 1/1. `RemoteRoomInteractionTest` passou 10/10 contra um servidor local da árvore atual (porta 18080, dados num diretório temporário apagado depois) |
| Emulador **414×736 dp** (`wm size 828x1472`), mesmo APK | `BossStagingVisualTest` (`-e w 414 -e h 736`) 18/18, `CollectionAndDeckScreensTest` 12/12, `PolishV2LayoutTest` 7/7, `FullBleedCardsTest` 2/2, `JourneySceneTest` 2/2, `ProvaScreensTest` 4/4, `DamageAccountingPresentationTest` 1/1: **46/46** |
| Builds intermediários do mesmo dia (`61e16dce`, `cd6de016`) | Bateria completa a 360 dp também verde (151/151). A diferença para o final está só no texto compacto da barra (estados na 1ª linha; linha de Vida longa). Registro em `instrumented-build-anterior.log` |
| Altura do Kael | Teste visual (quadro de 360×640, plano de 177 dp): caixa de 172,5 dp e **pintura de 163,5 dp** em repouso e na Fase 2 (antes ~106 dp). Nos quadros de preparo e golpe, 143,5 dp. O ponto mais alto de cada pose fica abaixo da barra e dentro do palco. App instalado, medido nas capturas: a 360 dp, figura de ≈157 dp do elmo à ponta da espada; a 414 dp, ≈225 dp. Cálculo (`BossStageTest`): 167 dp a 360×640, 107 dp na reprodução e 261 dp a 414×736 |
| Saves e tela do emulador | save original restaurado: hashes de `ressonancia_save_v1.json` e `ressonancia_latest_report.json` iguais aos do backup, e o `ressonancia_prefs_v1.json` criado pelo crafter foi removido. Tela de volta a 828×1472, densidade 320 |

**Conferência visual.** As capturas são do app instalado, com saves montados por `JourneyEvidenceSaveCrafter` usando o diretor e o motor reais. Cada uma foi aberta e lida:
- `360/414-app-real-kael-repouso-mao`: barra no cabeçalho (Kael, Vida, Carga, intenção), chip "✦ 2" e menu. Kael inteiro do elmo aos pés, sem cobrir os heróis nem a mão. As cartas da mão têm contorno dourado, sem preto.
- `360-app-real-kael-menu-ato`: "Ato 5 de 5 · Nível 5" no menu.
- `360/414-app-real-kael-fase2` e `*-reproducao-kael-fase2-fim`: Fase 2 com chamas, "II ·" na barra e figura inteira.
- `360-app-real-video-kael-preparo` / `-golpe`: quadros da gravação da reprodução (`screenrecord`). Espada erguida e arco de brasa dentro do palco. A barra mostra "🔥1 ◇ ❄2" (geada real do Olhar do Inverno nesse turno) e a intenção completa em 2 linhas.
- `360/414-app-real-deck-rhen` / `-ilsa`: abas com retrato e gemas, três faces com ✓ e nome legível, selo "+3 Ponte", sinergia ("Ver todos (3)") e botão "Confirmar decks e lutar" visível. Nenhum texto empilhado.
- `360/414-app-real-colecao`: faces da coleção com contorno dourado; bloqueadas esmaecidas com "Bloqueada".
- `teste-360/geada-lobo-360`: "◇ Resistência · ❄ Geada · 2" só no lobo congelado. `teste-360/geada-kael-360`: "❄2" na barra.

## O que não foi feito ou não está provado

- **Nenhuma partida com pessoas nesta versão e nenhum telefone físico.** Só emulador. As capturas vêm de saves montados e da reprodução automática do turno; ninguém jogou uma luta até o fim.
- Os números da Luz-fátua e do Olhar do Inverno são **simulação** (sonda pareada, não playtest). A Luz-fátua fora do chefe vale como seguro, e o valor percebido de prêmio é **T**.
- Na **reprodução** o Kael continua menor (~107 dp pelo cálculo; plano limitado pelas mãos e pelo painel de leitura). Não foi medido em pixel. Na **reprodução remota**, a barra continua no palco (geometria da 0.5.x).
- Na luta do chefe, "Turno N · Em combate" não aparece mais no cabeçalho da reprodução local; o turno segue no menu do combate.
- As faces de carta da tela de deck deixam a placa de título vazia, porque o nome fica abaixo, por escolha do redesenho. Isso foi visto nas capturas e não foi alterado.
- O saldo da coleção no save montado é a coleção base (3 por herói). A tela de deck com 6 opções por herói não foi capturada no app; ela só foi exercitada por `CollectionAndDeckScreensTest`.
- A Sentinela Ancestral (E3) segue sem pose de golpe: só a referência sobre magenta foi preparada.
- Desempenho, TalkBack, fonte a 130% e lint não foram verificados.
- Nada foi publicado em loja e nenhuma cobrança foi criada.

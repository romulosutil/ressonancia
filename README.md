# Projeto Ressonância

RPG cooperativo de cartas para Android, com Rhen e Ilsa, fusão de ranks, apoio ao parceiro e aventuras com escolhas. O APK inclui jogo offline, jornada de cinco atos com Diamantes e dupla remota com servidor local (salas clássicas e de jornada). Mestre de IA conectado e cobrança real ficam para depois; a loja de cartas da 0.3.0 usa só Diamantes ganhos jogando.

## Versão vigente — `0.8.0-beta.2` (`versionCode 72`)

A **`0.8.0-beta.2`** (`versionCode 72`) consolida as **Ondas 1 e 2** com **`play-billing-ktx 7.1.1`**, permissão `INTERNET` opcional (Cloud Save / Play Billing), verificador Play Developer API v3 no servidor (`GooglePlayPurchaseVerifier`), `VictoryProgress` unificado no perfil/nuvem, narração da bênção de Voltéria (`narr_v_bencao.ogg`, 29 clipes no total), `PRIVACIDADE.html` atualizada (`ECA Digital` Lei 15.211/2025, zero gacha) e correções de layout validadas no Galaxy `SM-S926B`.

- **Release no GitHub:** tag `v0.8.0-beta.2` (com APKs debug/release, AAB release e `.sha256` anexados).
- **Cópias locais:** `entregas/ressonancia-0.8.0-beta.2-{debug.apk,release.apk,release.aab}` (com `.sha256`) e `.tooling/release-0.8.0-beta.2/`.
- **Relatório e capturas:** [`entregas/evidencias-0.8.0/beta2-onda1-onda2.md`](entregas/evidencias-0.8.0/beta2-onda1-onda2.md).
- **Verificação:** `:core:test` `835` (`820` aprovados, `15` opt-in ignorados, `18/18` goldens), `:server:test` `54/54`, `:app:testDebugUnitTest` `535/535`, `lintDebug`/`lintRelease` `0` erros, Galaxy `SM-S926B` (Android 17): `Wave1And2HubUiTest` **3/3** em `1,0×` e `1,5×`, `PreCombatScreensFitTest` **11/12** (`moreInRelease...` aprovado; `moreFitsWithoutScrolling` em debug segue com overflow pré-existente de `176 px`), cold-launch com `0` erros `AndroidRuntime:E` e 8 capturas PNG inspecionadas.
- **Pendências externas manuais:** mudar Play Console de `"Não comerciante"` → `"Comerciante"`, cadastrar SKUs, publicar `entregas/play-store-0.8.0/PRIVACIDADE.html` em HTTPS e subir `RemoteServer`/`Wave2Service` com `GOOGLE_PLAY_API_ACCESS_TOKEN`.

## Histórico — 0.7.0

O último APK publicado em `entregas/` continua sendo o **0.6.0** (versionCode 44). Na **D5b (26/11/2026)**, a versão **`0.7.0-beta.2`** (`versionCode 50`, validada na **D4** em emulador API 36 com correções de captura longa e fonte grande e instalada via Play Store no Galaxy S25 Ultra `SM-S938B`) foi **publicada às 11h14 no canal Teste fechado - Alpha**, com acesso pela lista Autor, na **Google Play Console** (`App ID 4972098522465445094`), com **6 capturas do S25 Ultra**, **8 rótulos de IA** e status declarado como **"Não comerciante"**. Em paralelo, na **E1 (26/11/2026)**, foi gerada e verificada localmente (sem envio à Play Console) a **`0.7.0-beta.3`** (`versionCode 51`) com **28 artes por nível** (Bronze/Prata/Ouro) para 14 cartas e prévia na Coleção. Os builds `0.7.0-*` continuam fora de `entregas/`.

### Builds de desenvolvimento da 0.7.0

| Build | O que trouxe | Relatório |
|---|---|---|
| Lote 2 do time de gameplay (sobre a build `70`, sem mudança de versão nem da regra padrão, 20/12/2026) | **Replay mais curto, termos por extenso e uma jornada que se explica.** Os momentos miúdos do replay passam na metade do tempo (segurar o dedo acelera para 2×), os grandes golpes vibram (interruptor "Vibração" em Mais), a Centelha voa até o medidor e a vitória mostra Rhen e Ilsa juntos. A tela de planejamento escreve Supremo, Centelhas e Mover grátis por extenso, o leitor de tela lê cada inimigo numa frase só, o Supremo pronto ganha um selo pintado e a mão mostra a função de cada carta. Depois de cada turno, uma faixa resume o que a dupla causou, evitou e segurou. A 1ª luta tem menos dicas, cada novo ato mostra o progresso salvo, cada opção da cena diz o que dá, e o jogo pede a exportação do teste no fim da 1ª jornada e depois de uma semana, sem internet. Só na build debug, a chave "Bot avisa antes (bridge-10, teste)" faz o bot do solo anunciar o que vai fazer; ela não virou padrão porque a simulação não mostrou ganho. Verificado na JVM (`822` no motor com `15` opt-in ignorados, `51` no servidor, `528` no app, lint `0` erros). Nada foi instalado nem jogado no aparelho. | [Relatórios e revisões do Lote 2](docs/time-gameplay/rodada-3/) |
| Lote 1 do time de gameplay (sobre a build `70`, sem mudança de versão nem de regra, 20/12/2026) | **Mais leitura e cooperação na tela de luta.** Cada alvo mostra o dano da carta escolhida ("◎ −8 · cai"). Cada inimigo mostra o que o seu plano tira dele ("Seu plano: Cai antes de agir · evita 12") e o que ele faz no turno seguinte ("Depois: Uivo"). A ficha de cada herói mostra o dano anunciado contra ele. "Combinar" fica à vista, os sinais do 1º jogador aparecem na tela de passar o aparelho, e o botão final diz "Passar a vez" ou "Lutar". O app também guarda um registro local de sessões, retorno e ritmo, fora do save e sem internet, que só sai na exportação do relatório. Verificado na JVM (`784` no motor com `11` opt-in ignorados, `51` no servidor, `475` no app, lint `0` erros). No Galaxy S25 Ultra, a verificação foi parcial (`228/228` testes de tela antes das últimas correções). Ninguém jogou ainda. | [Parecer do time](docs/time-gameplay/rodada-1/00-revisao.md) · [Relatórios do Lote 1](docs/time-gameplay/rodada-2/) |
| Quebra em Dupla (`5.0-J.5`, só na build debug, 16/12/2026) | **Regra de teste, desligada por padrão.** Os dois heróis acertam o mesmo inimigo para quebrar um golpe carregado. Traz o Lobo Alfa, o sinal "Quebrar" e um contador. Liga em **Mais › Para sessões de teste** e vale para jornadas novas de Solvarra. Não passou em todos os critérios da simulação e ninguém jogou ainda, então o `5.0-J.4` segue como padrão. | [Contrato, resultado e decisões](docs/quebra-em-dupla-5.0-J.5.md) |
| `0.7.0-beta.22` (build 70, release validado localmente, 07/12/2026) | Reúne os Feedbacks `01–03` (tipografia no combate, replay/mapa sem flash e tela de Bênçãos com medalhões e diamante pintados), a arte final de `Ponte de Geada`, os 5 ícones de papel pintados (`ic_role_*_painted.webp`), os refinamentos da Jornada 05 do Figma (`UiGlyphs.kt`, remoção do `"Entendi"` duplicado em Sobre/Privacidade, `Setup`/`Mais`/`Treinar`/`Opções` responsivos com `GameDisplayFont`, descrições diretas nas escolhas de ato, polimento da Prova dos Selos e lobby Dupla Online com `GameFilterChip`) e correções no replay remoto e legenda do combate. Validada na JVM (`697` motor / `51` servidor / `435` app + `ReleaseSerializationSmokeTest` `1/1`), `lintDebug`/`lintRelease` (`0` erros), no Galaxy S25 Ultra (migração `69 → 70` com 5/5 hashes preservados, retomada sem erros e **79/79** em `1.0×` e **79/79** em `1.5×` nas 8 suítes instrumentadas) e `.aab`/`.apk` `release` assinados e verificados (`.tooling/play-alpha-70/`, aguardando upload ao Alpha). | [Validação, AAB e preparação Alpha](entregas/evidencias-0.7.0/beta22-teste-fechado.md) |
| `0.7.0-beta.21` (build 69, 02/12/2026) | Reúne as otimizações do Bloco C com as 18 técnicas alternativas de Solvarra na loja de Diamantes, melhorias no bot e uma escolha de empréstimo na rota de manutenção de Voltéria. A atualização debug `68 → 69` preservou os cinco arquivos do save e retomou o combate no Galaxy S25 Ultra. Passaram 15/15 testes instrumentados. Publicada no Teste fechado - Alpha, com a lista MVP de oito contas habilitada. | [Validação, AAB e teste fechado](entregas/evidencias-0.7.0/beta21-teste-fechado.md) |
| `0.7.0-beta.20` (build 68, 02/12/2026) | Fases 2 e 3 (banner de poder em todas as jogadas com destaque dourado no Ouro/Supremos, cortes de UI com Sinergias recolhível, Voltéria pintada com narrador Kokoro e prólogos ilustrados) + Diorama 2.5D nas Ruínas v1.0 (14 peças). Publicado no Teste interno da Play Console (lista Autor) com `694` testes no motor (`7` opt-in ignorados), `51` no servidor, `414` no app, Lint `0` erros e `106/106` testes instrumentados no Galaxy S25 Ultra (`debug 68`). Autor confirmou teste humano no S25 Ultra (`beta.19`, build 67). | [Validação, AAB e Play Console](entregas/evidencias-0.7.0/beta20-play-console.md) |
| `0.7.0-beta.19` (build 67, 30/11/2026) | Fluxo contínuo entre rodadas, fusão manual corrigida e ranks mais distintos. Publicado no Teste interno. No Galaxy S25 Ultra, a Play Store atualizou o release de 52 para 67 e o teste confirmou fusão, avanço automático e retomada da batalha. O debug passou em 27 testes instrumentados. Descrição de Voltéria publicada na ficha `pt-BR`. | [Validação, APKs e Play Console](entregas/evidencias-0.7.0/beta19-play-console.md) |
| Composição cinematográfica do combate (build 66, debug local, 29/11/2026) | Luz e sombras dos inimigos respondem à arena e ao alvo. Cinco cenários pintados em Voltéria e retratos com Guarda e elo do parceiro. No S25 Ultra, 48 testes visuais passaram. As pausas no replay mantêm P37 aberta. | [APK debug](.tooling/arena-cinema/ressonancia-cinematico-debug.apk) · [Capturas e desempenho](entregas/evidencias-0.7.0/composicao-combate.md) |
| Refinamento 2.5D (build 66, debug local, 28/11/2026) | **Ataques na lente, Provas ilustradas e transições.** A retomada prepara a cena de replay na tela inicial. No Galaxy S25 Ultra, o quadro do toque do Eco-Lobo passou de 244–274 ms para 55–76 ms. | [APK e reteste no S25 Ultra](entregas/evidencias-0.7.0/refinamento-25d.md#reteste-da-pausa-do-eco-lobo-no-s25-ultra) |
| `0.7.0-beta.18` (build 66, debug local, 28/11/2026) | **Inimigos maiores no replay.** Miniaturas das mãos mais baixas liberam altura para Kael e os demais sprites. A carta central conserva o tamanho. | [APK, impacto e validação](entregas/evidencias-0.7.0/compatibilidade-replay.md#inimigos-maiores-no-replay--070-beta18) |
| `0.7.0-beta.17` (build 65, debug local, 28/11/2026) | **Carta central maior.** A moldura ganha espaço para a arte e o título, com tamanho adaptado à altura da tela e à escala da fonte. | [APK, capturas e validação](entregas/evidencias-0.7.0/compatibilidade-replay.md#carta-em-destaque--070-beta17) |
| `0.7.0-beta.16` (build 64, debug local, 28/11/2026) | **Carta ativa no centro.** A moldura entra entre os inimigos e o banner de turno. Os controles ficam em uma linha. | [APK e validação](entregas/evidencias-0.7.0/compatibilidade-replay.md#carta-no-centro--070-beta16) |
| `0.7.0-beta.15` (build 63, debug local, 28/11/2026) | **Arena mais limpa e replay medido.** Rhen e Ilsa voltam aos retratos, a pintura fica fixa e a animação se concentra nos inimigos, nas cartas e nos impactos. | [APK, compatibilidade e medição](entregas/evidencias-0.7.0/compatibilidade-replay.md#arena-fixa--070-beta15) |
| `0.7.0-beta.14` (build 62, debug local, 28/11/2026) | **Palco de combate em camadas.** Rhen e Ilsa entram na arena. Vida e intenções ficam acima da ação, a carta ganha espaço lateral e os impactos ficam no palco. | [APK, capturas e validação](entregas/evidencias-0.7.0/palco-combate.md) |
| `0.7.0-beta.13` (build 61, debug local, 27/11/2026) | **Profundidade e alvos no combate.** Miras no chão e nos retratos, sombras projetadas, encaixes das cartas e efeitos de fogo e gelo assentados junto ao piso. | [APK, capturas e validação](entregas/evidencias-0.7.0/profundidade-combate.md) |
| `0.7.0-beta.12` (build 60, debug local, 27/11/2026) | **Moldura pintada, fogo e gelo.** Cartas com o visual da beta.10, borda e sombra no arraste, fogo em camadas para Rhen, gelo facetado para Ilsa e brilhos para movimentos e fusões. | [APK, instalação e capturas](entregas/evidencias-0.7.0/brasa-geada.md) |
| `0.7.0-beta.11` (build 59, debug local, 27/11/2026) | **Cartas, arenas 2.5D e mapa vivo.** Bronze fosco, Prata escovada e Ouro com brilho. Leque inclinado e mira de arraste. Piso em perspectiva, luz de impacto e faixas de Técnicas e Supremos em Solvarra e Voltéria. O mapa abre escolhas e bênçãos e acompanha a travessia ao próximo ato. | [APK, instalação e evidências](entregas/evidencias-0.7.0/evolucao-visual.md) |
| `0.7.0-beta.10` (build 58, debug local, 27/11/2026) | **E4 — Fonte ampliada e replay.** **Confirmar ações** cabe em uma linha com fonte 1,5× no Galaxy S25 Ultra. No mesmo replay de 12 etapas, o primeiro quadro caiu de 415 para 208 ms e o quadro do botão de vitória de 72 para 39 ms. | [APK, capturas e medições](entregas/evidencias-0.7.0/fonte-replay-beta10.md) |
| `0.7.0-beta.10` (build 58, debug local, 27/11/2026) | **Eco-Lobo em repouso.** Nova pintura com as quatro patas niveladas. Sombras pequenas marcam cada ponto de apoio e o bote alterna para a pose de investida. No Galaxy S25 Ultra, a Matilha da Vila foi vencida em quatro turnos a partir de uma jornada nova. App com 387 testes JVM aprovados e lint com 0 erros. | [Arte, APK e validação](entregas/evidencias-0.7.0/eco-lobo-repouso.md) |
| `0.7.0-beta.10` (build 58, debug local, 27/11/2026) | **Ajuste da abertura.** O menu inicial usa os botões do jogo, com as molduras, a tipografia e os tamanhos originais. | [APK, captura e validação da abertura](entregas/evidencias-0.7.0/abertura.md) |
| `0.7.0-beta.9` (build 57, debug local, 27/11/2026) | **Inimigos com presença na arena.** A matilha se aproxima em sequência e dá o bote em direção ao alvo. As poses conservam as proporções, os pés alinham à sombra e o chão reage a chegadas e golpes. **Abertura de Ressonância.** Rhen e Ilsa em destaque na Taverna do Elo, símbolo animado, revelação do título e brasas. O menu responde durante a animação e respeita o movimento reduzido. | [Arena, APK e instalação](entregas/evidencias-0.7.0/imersao-inimigos-beta9.md) · [Validação da abertura](entregas/evidencias-0.7.0/abertura.md) |
| `0.7.0-beta.8` (versionCode 56, 27/11/2026) | **E4 — Confirmação e reprodução.** O plano mantém **Editar** e **Confirmar ações** no rodapé. No Galaxy S25 Ultra, a Matilha na vila foi vencida em três turnos e o teste com fonte 1,5 passou. O mesmo replay de referência passou de p95 57 para 29 ms comparado ao build 55. As novas medições identificaram picos na entrada do replay e no carregamento do botão de vitória. | [APK, evidências e validação](entregas/evidencias-0.7.0/confirmacao-replay-s25.md) · [Fonte ampliada e análise dos picos](entregas/evidencias-0.7.0/picos-replay-fonte-ampliada-s25.md) |
| `0.7.0-beta.7` (versionCode 55, 27/11/2026) | **E4 — Leitura e movimento no celular.** Jogadas com miniaturas, alvos iguais numerados, leitura completa sob demanda na carta e na Jornada. A fusão mostra as cartas convergindo, e os impactos distinguem brasa, gelo e Guarda. Debug assinado, com 17 testes finais aprovados no emulador API 36. No Galaxy S25 Ultra, o agente retomou o save e venceu a Matilha na vila em três turnos. Os dois replays finais tiveram p95 de 22 ms. | [Referências, instalação e validação](entregas/evidencias-0.7.0/refino-mobile-beta7.md) |
| `0.7.0-beta.6` (versionCode 54, 27/11/2026) | **E3 — Animação e áudio.** Técnicas com faixa e arte de rank, impactos elementais, arco cooperativo, fusão e Elo sincronizados à troca de arte. Voltéria e Provas com trilha original e mixagem adaptativa. AAB e APKs assinados. AAB +320.774 bytes sobre o build 52. JVM com 0 falhas e 18/18 digests preservados. 51 casos instrumentados aprovados após reexecuções no API 36. Debug instalado e aberto no Galaxy S25 Ultra. Escuta e fluidez físicas seguem em P33. | [E3](entregas/evidencias-0.7.0/etapa-e3-animacao-audio.md) |
| `0.7.0-beta.5` (versionCode 53, 27/11/2026) | **E2 — Modo aberto do Teste Fechado.** Solvarra e Voltéria liberam por empréstimo todas as cartas e Pontes de suas regras. O baralho inicial vem pronto e Voltéria abre após concluir Solvarra. AAB e APKs assinados em sandbox. Atualização 52→53, retomada e repetição com Pontes verificadas no emulador API 36. O build 54 reúne E2 e E3. | [Validação da E2](entregas/evidencias-0.7.0/etapa-e2-modo-aberto-beta5.md) |
| `0.7.0-beta.4` (versionCode 52, 26/11/2026) | **Arte do Golpe de Forja em revisão.** O app volta à imagem provisória de Impacto do Alvorecer. AAB e APKs assinados. App 379, servidor 51, motor 13 testes de referência e 4 testes instrumentados sem falhas, lint 0 erros. Debug e release instalados em emulador API 36. [Sete capturas de gameplay para a loja](entregas/play-store-0.7.0/gameplay/LEIA-ME.md). AAB publicado no Alpha em 26/11 às 15h18, junto com a ficha de sete capturas. Pré-lançamento ainda sem resultados e lista MVP desmarcada. | [Validação e envio](entregas/evidencias-0.7.0/beta4-golpe-de-forja-e-gameplay.md) |
| `0.7.0-beta.3` (versionCode 51, 26/11/2026) | **E1 — Arte por nível (Bronze, Prata e Ouro), não enviada à Play:** **28 JPGs** `840×1080` (`5.287.820` bytes) em `drawable-nodpi/` cobrindo **14 cartas** (4 do kit base J.4 e 10 técnicas, com 3 regerações no Flow; 38 artes base intactas), `CardTierArt.kt` / `cardArtRes(abilityId, rank)`, prévia dos 3 níveis no detalhe da Coleção e troca de arte na promoção/fusão (direta com movimento reduzido / animações `0`). `.tooling/e1-envio-51/app-release-51.aab` assinado e verificado (`42.482.885` bytes, `+5.302.858` sobre o `.aab` 50 congelado, SHA-256 `860D7670…F761`). Bateria `--rerun-tasks`: `core` `697` (`7` ign.), `server` `51`, `app` `376`, `0` falhas; lint `0` erros; `18/18` goldens idênticos. No emulador `ressonancia_api36`: `35/35` instrumentados em 6 classes, atualização real `50→51` com save idêntico byte a byte, vídeos de promoção (`font_scale 1.5` + anim `0`) e `monkey seed 5101` (`10.000` eventos via launcher) sem crashes/ANRs. Faltam teste no S25 Ultra (`debug 51`) e revisão visual final pelo autor de [`MAPA-niveis.png`](entregas/arte-flow-0.7.0/MAPA-niveis.png). | [E1](entregas/evidencias-0.7.0/etapa-e1-relatorio.md) |
| `0.7.0-beta.2` (versionCode 50, 25–26/11/2026) | **D3 / D4 / D5b — Artes das 15 cartas provisórias, verificação empírica e submissão do Alpha:** kit base do `5.0-J.4` e 10 técnicas com ilustração própria (`840×1080`); na **D4**, correção de `ScrollCaptureGuard` (captura longa) e `WordSafeText` (fonte 1,3/1,5) gerando `.aab` congelado `37.180.027` bytes (SHA-256 `52D43A31…A818A`) aprovado no emulador API 36. Na **D5b (26/11)**, publicado no **Teste interno** (`26/11 01:04`), instalado **pela Play Store no Galaxy S25 Ultra (`SM-S938B`)** e jogado sem crash/ANR (`0 FATAL`, `0 ANR`, incluindo dupla local e link de privacidade no navegador), ficha atualizada com **6 capturas do S25 Ultra (`1440×3120`)** + **8 rótulos de IA**, **15 mudanças submetidas para revisão no Alpha** (`Brasil`, lista `"Autor"`) e declaração **"Não comerciante"**. O Alpha está ativo desde 11h14. O relatório continua sem resultados e a lista MVP segue desmarcada. [Diagnóstico do build 50](entregas/evidencias-0.7.0/pre-lancamento-build-50.md). | [D3](entregas/evidencias-0.7.0/etapa-d3-relatorio.md) · [D4](entregas/evidencias-0.7.0/etapa-d4-verificacao.md) · [D5b](entregas/evidencias-0.7.0/etapa-d5-relatorio.md) |
| `0.7.0-beta.1` (versionCode 49, 25/11/2026) | **Etapa C — Preparação Google Play, assinatura definitiva, SDK 36 e rascunho na Play Console:** `applicationId` definitivo **`br.com.ressonancia.game`** (com sufixo `.debug` em `debug` para coexistência lado a lado), `compileSdk/targetSdk = 36` (`android.suppressUnsupportedCompileSdk=36` em `android/gradle.properties`), permissão `INTERNET` removida do `AndroidManifest.xml` principal e mantida apenas em `src/debug/AndroidManifest.xml`. Ícone adaptativo completo (`mipmap-anydpi/` + `ic_launcher_background`/`monochrome` + fallbacks `.webp`), kit completo da loja em [`entregas/play-store-0.7.0/`](entregas/play-store-0.7.0/) (`icon-512x512.png`, `feature-graphic-1024x500.png`, [`FICHA-PLAY-STORE.md`](entregas/play-store-0.7.0/FICHA-PLAY-STORE.md), [`PRIVACIDADE.html`](entregas/play-store-0.7.0/PRIVACIDADE.html), [`ASSINATURA-E-UPLOAD.md`](entregas/play-store-0.7.0/ASSINATURA-E-UPLOAD.md) e [`PROMPT-ARTE-LOJA.md`](entregas/play-store-0.7.0/PROMPT-ARTE-LOJA.md)) e conversão WebP lossless dos 27 ativos em `drawable-nodpi` (`-8.162.645` bytes com `0` perda RGBA; `EnemyVisualSpecTest` adaptado). Backup excluído de `ressonancia_data` (`allowBackup="false"` + `xml/backup_rules` + `xml/data_extraction_rules`), R8 `isMinifyEnabled`/`isShrinkResources` com `proguard-rules.pro` (`164/169` `@Serializable` auditados por script + `5` tipos de `core.content` preservados no `mapping.txt` + `ReleaseSerializationSmokeTest`), modal **"Sobre e privacidade"** em **Mais** e assinatura `release` verificada (`jarsigner`/`apksigner`, `CN=Ressonancia Studio`) com chave RSA 4096 bits em `Documentos\Ressonancia-Play-Keys\` (`0` `.jks`/`.keystore` no Git). Na **Google Play Console** (App ID `4972098522465445094`), `49 (0.7.0-beta.1)` (`SDK de destino: 36`, ReTrace embutido, Brasil, notas `pt-BR`) e 8/11 itens do painel + `ID de publicidade` ficaram concluídos, com Ficha da Loja (Etapa 1) e `Segurança dos dados` salvas em rascunho. No emulador `ressonancia_api35` (`versionCode 48`, antes do ajuste apenas de Gradle para SDK 36): `PreCombatScreensFitTest` **9/9**, coexistência `.game` + `.debug` e E2E `release` (`01`..`09`). | [Etapa C](entregas/evidencias-0.7.0/etapa-c-play-readiness.md) |
| `0.7.0-dev.3` (versionCode 47, 24/11/2026) | **Etapa B — Conteúdo e equilíbrio do Teste Fechado #1:** paridade de sidegrade das **18 técnicas do `5.0-J.4`** contra o kit base J.4 (`SidegradeParityHarness`, `bridge-8-utilidade`, `2.400` sementes/braço/dupla = `345.600` jornadas / `863.640` lutas, `0` violações): **7 técnicas PASSAM na D1-A** (`Gatilho Contínuo`, `Despertar Rubro`, `Fortaleza da Terra`, `Vontade do Rei`, `Sentença da Aurora`, `Pacto Antigo`, `Troca Equivalente` -> à venda na loja por `40 ◆` / `20 ◆` na 1ª compra) e **11 FALHAM** (mantidas fora da loja com sugestões T em [etapa-b-sidegrade-j4.md](entregas/evidencias-0.7.0/etapa-b-sidegrade-j4.md); nenhum número do catálogo alterado), protegidas pela trava `SidegradeSaleGateTest`. **`5.0-J.4` promovido a padrão offline** para novas jornadas de Solvarra (mantendo `5.0-J.2` para saves antigos/Voltéria/economia e `5.0-J.1` protocolo 3 no remoto) com empréstimo automático em memória (`TEST_LOAN`) das 18 técnicas na J.4. **`art_despertar_rubro.jpg` refeita** pela regra da espada (840×1080, coluna de fogo nascendo da lâmina; 10 técnicas e 5 base J.4 seguem provisórias) e recurso órfão `ui_solvarra_card_frame.png` removido. Em builds **`release`** (`BuildConfig.DEBUG == false`), oculta `"Dupla online · teste local"` (`REMOTE_ROOM`), interruptores internos (`T.3`, alternância `J.4`, empréstimo) e seed manual (`"Aleatória"`), e renomeia o fluxo para **"Exportar relatório de feedback"**. | [Etapa B](entregas/evidencias-0.7.0/etapa-b-relatorio.md) · [sidegrade J.4](entregas/evidencias-0.7.0/etapa-b-sidegrade-j4.md) |
| `0.7.0-dev.2` (versionCode 46, 24/11/2026) | **Etapa A — 2 aparelhos físicos (`P7`) + emulador API 35 + dupla remota + `PN-3`:** semente aleatória persistida para novas jornadas/aventuras sem código digitado (`defaultRandomSeed()` + campo vazio `"Aleatória"` + `RandomSeedAndDeterminismTest`), mantendo determinismo na retomada/retry/relatório e `20261019L` em cenários de referência. **Correções reais de dispositivo:** Espresso `3.7.0` / `androidxJunit 1.3.0` (Android 17), `useUnmergedTree = true` em `TechniqueCutInTest` e `VolteriaArenaAndCodexTest`, ajuste de altura em `DeckSelectionScreen` a `600 dpi` com gestos, e propagação de `extraLoaned` (`TEST_LOAN`) em `JourneyDirector.buildCombat`/`retry`, `AdventureEngine` e `ViewModel` para técnicas de teste não sumirem ao entrar ou repetir combate. **Aparelhos físicos (`SM-S938B` + `SM-A546E`) e emulador API 35 (`ressonancia_api35`):** `connectedDebugAndroidTest` `168` testes (`0` falhas, `2` ignorados de crafters) no S25 Ultra e no emulador (`360×640 dp`, com `RemoteServerKt` em `127.0.0.1:18080`, via [start-emulator.ps1](scripts/start-emulator.ps1) usando `Emulator 36.2.12.0` `-gpu host -feature -Vulkan`), `79/79` testes das 13 classes visuais/UI em `414×736 dp` no emulador, playthrough dirigido de `5.0-J.4` e `Voltéria` (`16` capturas no S25 Ultra + `1` no emulador em [etapa-a-aparelho](entregas/evidencias-0.7.0/etapa-a-aparelho/)) e **dupla remota ao vivo** (`5.0-J.1` protocolo 3, `SM-S938B` Rhen + `SM-A546E` Galaxy A54 5G `font_scale 1.5` Ilsa na sala `KRUNLATT`, incluindo reconexão pós-`force-stop`, vitória no Turno 9 e `+5 ◆` em cada aparelho; `13` capturas em [etapa-a-remoto](entregas/evidencias-0.7.0/etapa-a-remoto/)). | [Etapa A](entregas/evidencias-0.7.0/etapa-a-relatorio.md) |
| `0.7.0-dev.1` (versionCode 45, 24/11/2026) | Ruleset `5.0-J.4` opt-in em **Mais › Regras de teste** ("Técnicas (versão final, em teste)"), mantendo **5.0-J.2 como padrão offline** e **5.0-J.1 no remoto**. Traz kit base novo no J.4 (`Golpe de Forja`, `Muralha Rubra`, `Clamor da Forja`; `Agulha de Cristal`, `Véu Espelhado`, `Elo de Ressonância`), Inspiração 1 por herói, textos neutros ("o parceiro"), golpes múltiplos com transbordo (OP-2 `Gatilho Contínuo`), bônus fixo só no alvo principal em ondas/área (R7), **18 técnicas** em 6 pacotes na seção **Técnicas** da Coleção ("Fora da loja nesta versão", avulsas 40 ◆ fora de venda e 6 pacotes como dado sem preço em reais), interruptor "Liberar todas as técnicas (só teste)" por empréstimo (`TEST_LOAN`, nunca vira posse nem grava compra), cut-in de técnica (~700 ms; ~400 ms com movimento reduzido) e **8 ilustrações finais** integradas (`art_onda_do_sol_nascente.jpg`, `art_despertar_rubro.jpg`, `art_fortaleza_da_terra.jpg`, `art_gatilho_continuo.jpg`, `art_vontade_do_rei.jpg`, `art_nevasca_de_diamantes.jpg`, `art_sentenca_da_aurora.jpg`, `art_relicario_de_cristal.jpg`; 10 técnicas e 5 cartas base novas do J.4 seguem com arte provisória). | [Etapa 1](entregas/evidencias-0.7.0/etapa-1-relatorio.md) · [medição](entregas/evidencias-0.7.0/etapa-1-medicao.md) |

Validação final de `0.7.0-beta.1` (`versionCode 49`, API 36): `:app:testDebugUnitTest` `354` testes (`50` suítes, `0` falhas, incluindo `ReleaseSerializationSmokeTest`), `:app:compileDebugAndroidTestKotlin`, `:app:lintRelease` (`0` erros, `11` avisos, sem `MissingApplicationIcon` e sem `UnusedResources`) e `:app:lintDebug` (`0` erros, `13` avisos), `18/18` golden digests intactos em `core` e `164/169` `@Serializable` auditados (+ 5 tipos de `core.content`) preservados no `mapping.txt`. Na bateria `--rerun-tasks` de `versionCode 48` (API 35, imediatamente antes do bump apenas de Gradle/SDK para API 36, sem mudança em código Kotlin/recursos): `core` `697` testes (`108` suítes, `7` harnesses opt-in ignorados), `server` `51` (`8` suítes) e, no emulador `ressonancia_api35`, `PreCombatScreensFitTest` **9/9**, coexistência `br.com.ressonancia.game` + `.debug` e E2E `release` (`01`..`09`). **Não houve execução em aparelho físico nesta Etapa C** (`SM-S938B` sem interface de dados/ADB USB e ADB Wi-Fi recusando TLS sem novo pareamento). Os artefatos assinados e verificados da `versionCode 49` estão em `android/app/build/outputs/` (`bundle/release/app-release.aab` de `34.193.190` bytes, `apk/release/app-release.apk` de `31.410.216` bytes e `apk/debug/app-debug.apk` de `45.242.409` bytes), **não publicados em `entregas/`**, e o rascunho #2 já está carregado na Google Play Console aguardando apenas URL da Política de Privacidade, opção de IA na Ficha da Loja, seleção de testadores e envio final pelo autor.

## APK 0.6.0 — Voltéria, técnicas emprestadas e bot que testa as jogadas

versionCode 44. **Voltéria**, uma era futura de Solvarra, abre depois de concluir a jornada do Presente. São cinco atos, só offline (solo com bot ou dupla no aparelho), com a regra Sobrecarga, cinco ecos que leem as escolhas feitas no Presente (a Crônica) e o Códex na Coleção. É um piloto **sem Diamantes**. **13 técnicas novas** (6 de Rhen, 6 de Ilsa e a Ponte Alvorada Dupla) chegam **emprestadas**: cada luta vencida em Voltéria, menos a final, deixa cada herói escolher 1 de 2, e a oficina empresta a Alvorada. **Nenhuma está à venda.** A arte de Voltéria ainda é provisória: fundos desenhados pelo jogo, inimigos tingidos e a arte da carta que cada técnica substitui. **No Presente**, a Bigorna Firme entrou na loja; a Runa da Fissura e a Ponte de Geada existem, mas ficaram fora da venda. **Diamantes por descoberta:** rota nova paga, rota repetida mostra "Já descoberto", e o final paga 5 ◆ uma vez por perfil, em vez de 20 a cada jornada concluída. A coleção da 0.5.1 é migrada sem estorno: saldo, cartas e compras ficam iguais. Os preços não mudaram (a primeira carta custa 20, as outras 40). **O parceiro bot** do solo escolhe cada jogada pelo resultado: testa as sequências possíveis numa cópia da luta e fica com a que deixa a dupla melhor. Ele também respeita o seu pedido de promoção. **Coleção protegida:** um arquivo ilegível é guardado à parte e o jogo volta à cópia anterior; um arquivo de versão mais nova não é sobrescrito. O detalhe da carta diz de onde ela veio ("Carta inicial", "Comprada com Diamantes"), e a promoção pelo Elo diz quem promoveu qual carta. O relatório local ganhou "Decisões do mestre (cenas preparadas)" e "Decisões do bot". O mestre continua com cenas preparadas, sem IA, sem chave e sem rede.

Atualize por cima da 0.5.1, sem desinstalar. **O servidor publicado continua o 0.3.0, e o protocolo remoto continua o 3.** Não há servidor 0.6.0. Na árvore, o código do servidor mudou só em compatibilidade: a vista traduzida para apps 0.2.2 conhece os inimigos e cartas novos, e uma sala pedida com as regras do jogo local (J.2) é recusada. As regras das salas não mudaram. Voltéria, a Crônica e as cartas novas ficam no jogo offline; a jornada remota continua no ruleset J.1, como na 0.5.1. Pela leitura do código, o app 0.6.0 não exige servidor novo. Com o servidor 0.3.0, a reprodução remota mostra a promoção pelo Elo sem o nome das cartas. **A dupla remota da 0.6.0 não foi testada**, nem com o servidor 0.3.0, nem com um servidor da árvore atual. **Não volte a um APK anterior** depois de jogar a 0.6.0: o que for ganho num APK antigo não chega à coleção nova (detalhes na [instalação](entregas/LEIA-ME-INSTALACAO.md)).

[APK 0.6.0 debug assinado](entregas/ressonancia-0.6.0-debug.apk) · [checksum](entregas/ressonancia-0.6.0-debug.apk.sha256) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação](entregas/VALIDACAO-APK-0.6.0.md) · [ROADMAP](docs/ROADMAP.md)

Compilado e testado na JVM na bateria de fechamento: 665 testes do motor (6 ignorados, opt-in), 51 do servidor e 343 do app, sem falhas; lint 0 erros (19 avisos: os 7 de antes e 12 de "versão mais nova disponível" de dependência). APK de 53.388.464 bytes, SHA-256 `f3d06b41e4824330a26d492b59ee8a498fc8806b86203441e2779be67a8bb2c6`. **Não foi instalado em aparelho nem jogado:** não havia telefone ligado, e o emulador do projeto não subiu (trava no WHPX desde 02/11; em 05/11 a emulação por software fechou sozinha). Os testes instrumentados foram só compilados. Os números do bot e da paridade das técnicas vêm de **simulação**, não de partidas com pessoas. **A 0.6.0 final não foi jogada por ninguém.**

### Builds de desenvolvimento da 0.6.0 (histórico)

A 0.6.0 foi feita por etapas (estado vivo no [ROADMAP](docs/ROADMAP.md)). Os builds `0.6.0-dev.N` foram compilados em `android/app/build/outputs/apk/debug/` e **não** foram para `entregas/`. As Etapas 0 a 3 (coleção sem perda, efeitos das cartas como dados, as três cartas do Presente e a coleção v2 com a Crônica) vieram antes do `dev.4`.

| Build | O que trouxe | Relatório |
|---|---|---|
| `0.6.0-dev.4` (versionCode 39) | Voltéria como futuro de Solvarra, em piloto sem Diamantes: cinco atos, regra Sobrecarga, cinco ecos que leem a Crônica e o Códex na Coleção | [Etapa 4](entregas/evidencias-0.6.0/etapa-4-relatorio.md) |
| `0.6.0-dev.5` (versionCode 40) | Primeiro lote de técnicas de Voltéria: 6 de Rhen, 6 de Ilsa e a Ponte Alvorada Dupla, fora da loja. Elas chegam emprestadas: cada luta vencida de Voltéria, menos a final, deixa cada herói escolher 1 de 2, e a oficina empresta a Alvorada. Ops novas: Sincronia, golpe adiado (Sentença em Contagem), corte de Carga do chefe por carta e bônus no próprio próximo Ataque. Orçamento de Voltéria em r ≈ 0,30; crédito retroativo do piloto dormente; Códex do Presente marca a visita | [Etapa 5](entregas/evidencias-0.6.0/etapa-5-relatorio.md) |
| `0.6.0-dev.6` (versionCode 41) | Loja como catálogo de itens e posse como direito com fonte, sem mudar preço nem regra. A compra de carta passa pelo item da loja e grava o mesmo livro-razão. O detalhe da carta diz de onde ela veio ("Carta inicial", "Comprada com Diamantes"); no mercador, a carta emprestada avisa "Emprestada até o fim desta jornada" e continua comprável; a Coleção mostra as eras abertas; o relatório local lista cada compra. Pacotes e mundo pago existem só como dado, sem venda nem tela | [Etapa 6](entregas/evidencias-0.6.0/etapa-6-relatorio.md) |
| `0.6.0-dev.7` (versionCode 42) | Narrador offline, sem mudar o jogo. Cada cena de ato e cada oferta de bênçãos viram uma proposta só de IDs. Um validador aceita só o que está no catálogo e cabe num orçamento de ameaça; uma proposta recusada cai nas cenas preparadas. A decisão é gravada no save antes de luta, Prova e bênçãos lerem dela. A semente da luta continua a mesma. O jogador vê o mesmo de antes; o relatório local ganha a seção "Decisões do mestre (cenas preparadas)". Sem IA, sem chave, sem rede | [Etapa 7](entregas/evidencias-0.6.0/etapa-7-relatorio.md) |
| `0.6.0-dev.8` (versionCode 43) | O parceiro bot do solo escolhe as jogadas pelo resultado: antes de cada turno, ele testa as sequências possíveis numa cópia da luta, até o ataque dos inimigos, e fica com a que deixa a dupla melhor, evitando primeiro que alguém caia. Na prática, ele passa a usar o Último Compasso para puxar para o Rhen o golpe que derrubaria a Ilsa, joga a Fornalha antes do Ataque, põe a Gaiola no chefe e o Fio no Rhen quando o golpe vem nele. Também respeita o pedido de promoção: não joga a carta que você pediu para promover antes da sua vez. Os combinados de Ponte, Supremo e promoção continuam os de antes. Nada de regra, carta, número, recompensa ou semente mudou. O relatório local ganha a seção "Decisões do bot", com uma linha por jogada dele | [Etapa 8](entregas/evidencias-0.6.0/etapa-8-relatorio.md) |
| Etapa 9 (sem build novo: `0.6.0-dev.8` recompilado) | Paridade das alternativas: as 13 técnicas de Voltéria medidas, em simulação, contra a carta que cada uma substitui. Pela tolerância vigente, 4 passam (Fornalha Azul, Último Compasso, Fio Condutor e Ignição Compartilhada). **Nenhuma foi posta à venda**, e um teste impede vender carta sem aprovação. Nada muda para o jogador: nenhuma regra, carta ou número | [Etapa 9](entregas/evidencias-0.6.0/etapa-9-relatorio.md) |

O `0.6.0-dev.8` foi compilado e testado na JVM: 632 testes do motor (4 ignorados), 51 do servidor e 343 do app, sem falhas, e lint sem erros. Depois da Etapa 9, a bateria deu 665 do motor (6 ignorados), 51 do servidor e 343 do app, sem falhas. A comparação entre o bot antigo e o novo foi feita **em simulação**, não com pessoas. Nenhum build `dev` foi instalado em aparelho pelo agente: o emulador do projeto travou na inicialização do WHPX de 02/11 a 04/11/2026. Os APKs ficaram para o autor testar no celular. O único relato registrado é do autor no `dev.7` (solo, com Rhen), que levou à correção do texto da promoção pelo Elo.

## APK 0.5.1 — Kael inteiro e grande, bênçãos recalibradas e tela de deck nova

versionCode 38. **Bênçãos (motor, simulação):** a **Luz-fátua** só segura o herói que ainda tinha pelo menos 20% da Vida antes do golpe; o efeito no novato contra Kael caiu de −6,8 para **−2,9 pp**, abaixo do limite de 5 pp (corrigido). O **Olhar do Inverno** agora vale também com "geada": o Congelar de Ilsa deixa o alvo com geada por 2 turnos, e o efeito subiu de −0,2 para **−2,1 pp**. O combate mostra "❄ Geada · N" no chip do inimigo enquanto ela vale. **Kael:** a barra de chefe virou a linha do cabeçalho (ao lado do menu no combate; no lugar de "Turno N" na reprodução local). Com isso Kael fica inteiro, cabeça, viseira e tronco, em todas as poses, e volta a ter peso de chefe: ≈164 dp de pintura a 360×640 no combate, contra ≈107 dp no primeiro ajuste desta etapa. Durante a luta do chefe, o ato e o selo de regras de teste ficam no menu. **Tela de deck** redesenhada, com abas com retrato, habilidades como faces de carta, selo "+3 Ponte" e sinergia agrupada. **Cartas** sem a marca preta em volta: o contorno é ouro envelhecido, e a sombra é quente. A referência da **Sentinela Ancestral** sobre magenta, para o prompt E3, está em [`assets-staging/inimigos/referencias/sprite_sentinela_ancestral.png`](assets-staging/inimigos/referencias/sprite_sentinela_ancestral.png). O plano da próxima etapa de cartas está em [arquitetura 0.6](docs/etapa-cartas-0.6-arquitetura.md) e [cartas e mundos 0.6](docs/cartas-mundos-0.6.md).

Atualize por cima da 0.5.0, sem desinstalar. **O servidor continua o 0.3.0.**

[APK 0.5.1 debug assinado](entregas/ressonancia-0.5.1-debug.apk) · [checksum](entregas/ressonancia-0.5.1-debug.apk.sha256) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação](entregas/VALIDACAO-APK-0.5.1.md) · [calibração §13.1](docs/jornada-0.3.0-calibracao.md) · [palco do chefe §8](docs/imersao-inimigos-0.4.md)

Compilado e testado na JVM: 309 testes do motor, 207 do app e 49 do servidor, sem falhas. Instalado no emulador API 35 a 360×640 dp: 32 classes instrumentadas e 151 testes aprovados, sem falhas, mais 7 classes (46 testes) a 414×736 dp, inclusive `BossStagingVisualTest` nos dois tamanhos. Capturas em [evidencias-0.5.1](entregas/evidencias-0.5.1/). Os números das bênçãos vêm de simulação. **Ninguém jogou esta versão**, e ela não foi instalada em telefone físico.

## APK 0.5.0 — voz na jornada, Provas e bênçãos com identidade

versionCode 37. **Voz de volta:** a jornada nunca chamava o narrador; agora cada ato, as Provas, a bênção e o fim têm clipe próprio (10 novos, mesmo narrador local e offline), com legenda sincronizada e "Voz ligada/desligada". **Provas** no lugar dos desvios que eram só números, usando a brasa de Rhen e o gelo de Ilsa: a *Travessia do Pântano* (ato 2; queimar espinheiro derrete o gelo vizinho, então a ordem importa; atravessar sem perder Vida e, com a relíquia, ganhar a Luz-fátua) e os *Selos da Sentinela* (ato 4; anéis em engrenagem com giros contados; alinhou, passa sem luta e Kael começa com −1 de Carga; errou, a Sentinela Ancestral desperta). O parceiro dá uma dica de uma frase. **Bênçãos com identidade:** emblema, lenda e gatilho (Brasa Rancorosa, Olhar do Inverno, Martelo e Bigorna, Luz-fátua), e o emblema aparece no combate quando a bênção age. **Lote 5:** poses de preparo, golpe e Fase 2 do Kael, arte de entrada, bote do lobo e martelo da Sentinela. As Provas só existem offline (solo e dupla no aparelho); salas remotas seguem iguais.

Atualize por cima da 0.4.0, sem desinstalar. **O servidor continua o 0.3.0.**

[APK 0.5.0 debug assinado](entregas/ressonancia-0.5.0-debug.apk) · [checksum](entregas/ressonancia-0.5.0-debug.apk.sha256) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação](entregas/VALIDACAO-APK-0.5.0.md) · [especificação](docs/provas-e-bencaos-0.5.md)

Compilado e testado na JVM (307 do motor, 199 do app e 49 do servidor, sem falhas) e instalado no emulador API 35: 148 de 149 testes instrumentados aprovados a 360×640 dp; a falha (2ª opção do ato fora da tela) foi corrigida e as três classes afetadas passaram a 360 e 414 dp no APK final, sem repetir as outras 29. Capturas em [evidencias-0.5.0](entregas/evidencias-0.5.0/). **Nada foi ouvido nem jogado por pessoas nesta versão.** A Luz-fátua reduz a derrota do novato contra Kael em 6,8 pp na simulação, acima do limite de 5 pp; fica como hipótese T até o playtest. A Sentinela Ancestral (E3) não foi gerada.

## APK 0.4.0 — inimigos e chefe imersivos

Só apresentação (versionCode 36): regras, números, motor, bot e salvamento não mudaram. **Palco de chefe**: nome, Vida, Carga e intenção do Kael ficam numa barra no topo, e ele ocupa a arena (≈200 dp de altura em 360 dp, subindo atrás dos selos). **Ataques com peso**: o lobo salta em arco até o herói, as Sentinelas pisam e levantam poeira, Kael corta com arco de brasa, congela 70 ms e treme o palco (≤ 8 dp). **Entrada do chefe** de 2,5 s (0,8 s nas repetições; toque pula), **Fase 2** com clarão e gradação quente, **queda em câmera lenta** com rachaduras de luz e cinza, e **som**: seis efeitos sintetizados e música de chefe (trilha de batalha a 1,06×/1,12× com zumbido grave). Antes: brasas pulsando, partículas, anel de Carga, faixa e vinheta do Juízo (agora um halo suave, sem retângulo), morte em cinza. O lobo é a pintura inteira, maior (1,25×), e o rig de peças foi aposentado. Movimento reduzido: sem tremor, salto, congelamento nem clarão; as entradas viram cartões estáticos.

Atualize por cima da 0.3.3, sem desinstalar. **O servidor continua o 0.3.0.**

[APK 0.4.0 debug assinado](entregas/ressonancia-0.4.0-debug.apk) · [checksum](entregas/ressonancia-0.4.0-debug.apk.sha256) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação](entregas/VALIDACAO-APK-0.4.0.md) · [especificação](docs/imersao-inimigos-0.4.md)

Compilado e testado na JVM (283 do motor, 187 do app e 49 do servidor, sem falhas) e instalado no emulador API 35 em 360×640 dp: **31 de 31 classes instrumentadas aprovadas** (145 testes; `DamageAccountingPresentationTest` finalmente corrigido: o dado do teste era do Corte Solar, a UI estava certa). Capturas em [evidencias-0.4.0](entregas/evidencias-0.4.0/) em 360 e 414 dp. **Nada foi ouvido nem jogado por pessoas; o desempenho foi medido só em emulador com GPU por software (52% de quadros lentos com Kael parado).** As poses de ataque, de Fase 2 e a arte de abertura dependem do lote 5 do Flow; até lá o app usa a pose de repouso com inclinação e brasas.

## APK 0.3.3 — fundos dos atos 2, 3 e 4 e arte da Sentinela Ancestral

Só a arte, a ligação dela na interface e a versão mudaram (versionCode 35). A **Estrada das Brasas**, o **Acampamento** (inclusive o mercador) e as **Ruínas da Sentinela** têm fundo próprio de 1080×1920, usado na cena do ato e nas lutas dele (caravana, elite e ravinas); os atos 1 e 5 e as aventuras clássicas seguem como antes. A **Sentinela Ancestral**, elite do ato 4, deixa de usar a arte da Sentinela de Lasca e ganha sprite próprio de 952×1536 e escala própria no palco. Tudo foi feito no Google Flow e aprovado.

Atualize por cima da 0.3.2, sem desinstalar. **O servidor continua o 0.3.0.**

[APK 0.3.3 debug assinado](entregas/ressonancia-0.3.3-debug.apk) · [checksum](entregas/ressonancia-0.3.3-debug.apk.sha256) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação](entregas/VALIDACAO-APK-0.3.3.md)

Compilado e testado na JVM (283 do motor, 168 do app e 49 do servidor, sem falhas) e instalado no emulador API 35 em 360×640 dp: 29 de 30 classes instrumentadas aprovadas; a falha de `DamageAccountingPresentationTest` já existia. As capturas em [evidencias-0.3.3](entregas/evidencias-0.3.3/) mostram cena e combate dos atos 2 e 4, cena e mercador do ato 3, e combates do ato 1 (Lasca) e do ato 5 (Kael), em 360 e 414 dp. Nenhuma luta foi jogada até o fim, e não foi jogado por pessoas nem em telefone físico. O elite (1,6× o Eco-Lobo em 360 dp) e Kael (≈2× maior que antes, ≈1,6× o Eco-Lobo em 360 dp e ≈1,7× em 414 dp) têm escala própria no palco, e o fundo do combate desce até a mão. Pendente: mapa de Solvarra, fundos dos atos 1 e 5 e compressão da tela inicial.

## APK 0.3.2 — retratos dos heróis e arte final das sete cartas-base

Só a arte e a versão mudaram (versionCode 34). Rhen e Ilsa ganharam **retrato novo de 1024×1536 (2:3)**, usado na escolha de herói, nos avatares do combate e na face do Supremo, e as **sete cartas-base** (Impacto do Alvorecer, Postura do Leão, Investida Rubra, Prisão de Cristal, Elo de Inspiração, Véu Espelhado e Ponte Flamejante) têm ilustração de 840×1080 (7:9). Tudo foi feito no Google Flow **a partir das folhas de modelo aprovadas**; com isso as 13 cartas têm arte final e some o aviso "Ilustração provisória". **Toda arte de herói agora vem das folhas de modelo; só a tela inicial mantém a arte original** (`bg_tavern_heroes.jpg`, referência canônica). Os recortes dos retratos (avatar redondo e janela larga da escolha de herói) foram medidos nas imagens novas e ficam no catálogo visual do mundo. Regras, números e protocolo não mudaram; o APK ficou ~2,9 MB menor, porque os PNGs antigos saíram.

Atualize por cima da 0.3.1, sem desinstalar. **O servidor continua o 0.3.0.**

[APK 0.3.2 debug assinado](entregas/ressonancia-0.3.2-debug.apk) · [checksum](entregas/ressonancia-0.3.2-debug.apk.sha256) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação](entregas/VALIDACAO-APK-0.3.2.md)

Compilado e testado na JVM (283 do motor, 163 do app e 49 do servidor, sem falhas) e instalado no emulador API 35 em 360×640 dp: 29 de 30 classes instrumentadas aprovadas; a falha de `DamageAccountingPresentationTest` já existia. As capturas em [evidencias-0.3.2](entregas/evidencias-0.3.2/) mostram escolha de herói, avatares, coleção, deck e mão do combate em 360 e 414 dp. Não foi jogado por pessoas nem em telefone físico.

## APK 0.3.1 — arte final de seis cartas

Só a arte e a versão mudaram (versionCode 33). As seis cartas novas do contrato (Corte Solar, Lâmina Ascendente e Brado Rubro, de Rhen; Lança de Cristal, Nevasca Fina e Geada Protetora, de Ilsa) agora têm ilustração própria de 840×1080 (7:9), **feita com o Google Flow a partir das folhas de modelo dos heróis**. Prompts e fluxo: [lote 1](assets-staging/herois/PROMPTS-LOTE-1.md), [lote 2](assets-staging/herois/PROMPTS-LOTE-2.md) e [guia de assets](docs/guia-assets-google-flow.md). Regras, números e protocolo não mudaram; Postura do Leão, Investida Rubra e Prisão de Cristal continuam com arte provisória.

Atualize por cima da 0.3.0, sem desinstalar. **O servidor continua o 0.3.0.**

[APK 0.3.1 debug assinado](entregas/ressonancia-0.3.1-debug.apk) · [checksum](entregas/ressonancia-0.3.1-debug.apk.sha256) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação](entregas/VALIDACAO-APK-0.3.1.md)

Compilado e testado na JVM (283 do motor, 163 do app e 49 do servidor, sem falhas) e instalado no emulador API 35 em 360×640 dp: 29 de 30 classes instrumentadas aprovadas; a falha de `DamageAccountingPresentationTest` já existia. As capturas em [evidencias-0.3.1](entregas/evidencias-0.3.1/) mostram as cartas na coleção, no detalhe, no deck e na mão do combate. Não foi jogado por pessoas nem em telefone físico.

## APK 0.3.0 — jornada de cinco atos, deck antes de cada luta e Diamantes

A aventura agora é uma **jornada de cinco atos** (`5.0-J.1`, conteúdo `0.3.0`) em **Nova jornada**: solo com bot, dupla no mesmo aparelho e dupla remota em sala de jornada. Cada ato tem escolhas com a consequência mostrada antes da confirmação:
- **Atos:** Taverna do Elo, Estrada das Brasas, Acampamento, Ruínas da Sentinela e Portão de Cinzas, com Kael no quinto. O grupo sobe de nível a cada ato concluído: +10 de Vida máxima para Rhen e +8 para Ilsa, com cura igual ao ganho.
- **Bênçãos:** ao subir de nível, a dupla escolhe 1 entre 3 bênçãos válidas até o fim da jornada. Algumas só valem quando os dois cooperam.
- **Deck:** antes de cada luta, a tela de deck já traz o último deck de cada herói. Cada deck tem 3 Pontes Flamejantes obrigatórias e 3 habilidades com 3 cópias (12 cartas). Repetir a luta reusa o deck.
- **Cartas novas:** Corte Solar, Lâmina Ascendente e Brado Rubro (Rhen); Lança de Cristal, Nevasca Fina e Geada Protetora (Ilsa). São alternativas, não versões mais fortes. Só Corte Solar tem arte final; as outras usam arte provisória marcada.
- **Sinergia visível:** cada carta diz o que prepara para o parceiro. A tela de deck mostra os pares de combo, e uma carta armada pelo parceiro aparece destacada no combate, com o dano previsto pelo motor.
- **Diamantes:** ganhos jogando (luta comum 5, elite 10, Kael 25, jornada concluída 20, caravana 10, e 10 em cada conquista única). Carta na loja custa 40; a primeira compra custa 20 (hipótese T). A loja fica em **Coleção e loja** e no mercador do ato 3. Cartas ganhas nas rotas valem como **empréstimo** até o fim da jornada (T); só a loja desbloqueia de forma permanente. Não há anúncio, compra com dinheiro nem cobrança.
- **Telas iniciais:** Início, Mais e Nova jornada cabem em 360×640 dp sem rolagem, com fonte 100%. O interruptor de regras de teste fica em **Mais › Regras de teste**.

**Atualize o app por cima do 0.2.5**, sem desinstalar. A assinatura é a mesma e o pacote continua `br.com.ressonancia.prototype`. Saves T.1/T.2 e a aventura clássica continuam como antes. Para jogar a **jornada em dupla remota**, atualize também o servidor para **0.3.0** (protocolo 3) e copie `.tooling/remote-data` antes de trocá-lo. Salas clássicas continuam abrindo para os clientes que já têm lugar nelas. O app 0.3.0 não entra por código numa sala clássica ("crie uma sala nova") e cria só salas de jornada. Um app até 0.2.4 que tente entrar numa sala de jornada recebe recusa clara, e nada é gravado.

[APK 0.3.0 debug assinado](entregas/ressonancia-0.3.0-debug.apk) · [checksum](entregas/ressonancia-0.3.0-debug.apk.sha256) · [servidor 0.3.0](entregas/ressonancia-server-0.3.0.zip) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação](entregas/VALIDACAO-APK-0.3.0.md) · [especificação da jornada](docs/jornada-0.3.0.md) · [calibração por simulação](docs/jornada-0.3.0-calibracao.md) · [jornada remota](docs/multiplayer-jornada-0.3.0.md) · [modelo de negócio](docs/modelo-negocio-0.3.md).

Compilado, testado na JVM (283 do motor, 163 do app e 49 do servidor, sem falhas) e instalado no emulador API 35, com o build final em 360×640 dp: 29 de 30 classes instrumentadas aprovadas. Uma falha de `DamageAccountingPresentationTest` já existia nas versões anteriores. No emulador, um roteiro de toques (não uma pessoa) jogou uma jornada solo completa e uma segunda até o ato 3. **Não foi jogado em telefone físico nem por pessoas.** A calibração é simulação com perfis, não teste humano. Os números B e T seguem para teste.

## Versão anterior — APK 0.2.5 — "Regras de teste" para jogar o T.3 candidato

O ruleset candidato **`5.0-T.3-cand4`** (Kael ×1,75 com Vida 570, Eco-Lobo 70, Fúria no turno 8, Ressonância 140, Carga 3 nos rastros e demais ajustes de [`docs/ruleset-5.0-T.3-cand4.md`](docs/ruleset-5.0-T.3-cand4.md)) pode ser jogado **só nos modos locais** (solo com bot e dupla no mesmo aparelho), por escolha explícita:
- **Onde:** Início > Nova aventura > interruptor **"Regras de teste (T.3 candidato)"**, logo antes de "Entrar na Taverna do Elo". Vem **desligado**; a preferência é lembrada entre sessões e vale só para aventuras **novas**.
- **Rótulo:** enquanto a aventura é o candidato, aparece "Regras de teste · 5.0-T.3-cand4" na cena, no combate (cabeçalho, menu e opções), no cartão "Aventura em andamento" e na tela do relatório; o relatório exportado traz `5.0-T.3-cand4`.
- **Retomar e recomeçar:** o save do candidato retoma como candidato (nunca vira T.2) e "Recomeçar a aventura" mantém as regras da aventura em curso. Saves T.1/T.2 e o padrão (T.2) não mudam.
- **Fora do escopo:** salas remotas e o servidor continuam recusando o candidato (`isSupported`/`defaultRuleset` inalterados); "Treinar combos" segue em T.2.

Compilado, instalado e verificado no emulador: 24 de 25 classes instrumentadas aprovadas, incluindo a nova; a única falha é anterior. Não foi jogado em telefone nem por pessoas. O teste com pessoas segue o [protocolo](docs/playtest-humano-T3V4.md). O servidor continua o 0.2.4 (protocolo 2).

[APK 0.2.5 debug assinado](entregas/ressonancia-0.2.5-debug.apk) · [checksum](entregas/ressonancia-0.2.5-debug.apk.sha256) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação](entregas/VALIDACAO-APK-0.2.5.md) · [candidato e medição](docs/ruleset-5.0-T.3-cand4.md) · [auditoria e rodadas](analises/auditoria-2026-10-27/RELATORIO-CONSOLIDADO.md).

## Versão anterior — APK 0.2.4 — ruleset 5.0-T.2: mais pressão e cooperação que compensa

O pacote A do playtest PT3 virou o ruleset **`5.0-T.2`**, usado em aventuras e salas novas:
- Eco-Lobo 55 e Sentinela 70 de Vida;
- dano de inimigos, Kael e Fúria ×1,5;
- Ressonância Dupla 100.

Saves e salas existentes **continuam em `5.0-T.1`** até o fim, sem nenhum número trocado. Todos os números estão no catálogo central, e a prévia, o bot e a resolução usam as regras gravadas na aventura.

**Remedição simulada:**
- **Perfis de jogador:** 100.800 aventuras. O T.2 reproduz exatamente o pacote medido no PT3.
  - O encontro passa de 2 para 3 turnos (mediana), sem lutas de 1 turno.
  - Kael tira de 1,6 a 2,2 vezes mais Vida que no T.1, conforme a dupla.
  - A dupla cooperativa vence Kael 0,29 turno mais rápido que a egoísta (antes, empate).
  - Sem erro aleatório, ninguém perde ainda.
- **Dupla local:** 1.200 aventuras com 0 violações de invariante. Os 956 saves 0.2.3 retomados terminam em T.1.
- **Remoto:** 900 aventuras com 0 travamentos, vazamentos, divergências ou efeitos duplos. Salas T.1 antigas, apps 0.2.2 e 0.2.3 e servidor 0.2.3 foram verificados.
- **Correções vindas da remedição:**
  - Ressonância em dobro em reproduções gravadas pela 0.2.3;
  - cópia de sala renomeada desfazendo progresso no servidor;
  - mensagens de versão mais claras.

[APK 0.2.4 debug assinado](entregas/ressonancia-0.2.4-debug.apk) · [checksum](entregas/ressonancia-0.2.4-debug.apk.sha256) · [servidor 0.2.4](entregas/ressonancia-server-0.2.4.zip) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [ruleset e remedição](docs/ruleset-5.0-T.2.md) · [validação](entregas/VALIDACAO-APK-0.2.4.md).

**Para jogar o T.2 em dupla remota:** atualize os dois apps e o servidor, e crie uma **sala nova**. A sala atual continua em T.1. App code 30, mesma assinatura.

**Testes:**
- JVM: 145 testes do motor, 122 do app e 43 do servidor aprovados.
- Android: 34 execuções no emulador (414 dp e 320 dp com fonte 130%).
- Digests T.1 idênticos aos do código 0.2.3.
- Save e relatório do emulador preservados.

O save do emulador é de uma versão antiga (5.0-B.2). Por isso, a continuidade T.1 foi comprovada em JVM e não na tela do aparelho.

**Ainda não foi feito:** telefone físico, partida humana com o T.2 e troca do servidor da sala real. Próximos ajustes medidos, não aplicados: Eco-Lobo 65 e Kael ×1,75 ([relatório](docs/ruleset-5.0-T.2.md#sugestões-medidas-não-aplicadas)).

## Versão anterior — APK 0.2.3: playtest coop automatizado e correções

Subagentes simularam partidas coop em três frentes:
- **Remoto:** 300 aventuras entre dois celulares simulados, com reinícios do servidor, quedas após gravar, concorrência e jogador AFK.
- **Dupla local:** 800 aventuras, com invariantes conferidas a cada turno.
- **Perfis de jogadores:** 8.400 aventuras (novato, cooperativo, egoísta, cauteloso e bot).

Nenhuma frente encontrou travamento, vazamento de mão ou plano, efeito duplicado ou perda de carta. Os problemas encontrados foram corrigidos e as campanhas foram repetidas como regressão.

**Correções:**
- O rascunho do parceiro não invalida mais o seu envio. Antes, 18% dos rascunhos voltavam como "Revise seu plano"; agora 0.
- Continuar ou Repetir tocado pelos dois não gera mais erro.
- As consultas da sala ficaram cerca de 90% menores (gzip, sem reenvio da reprodução já lida).
- Uma sala danificada não derruba mais o servidor.
- O número do botão de alvo agora é igual à prévia e à resolução (antes divergia em 23% das jogadas).
- A Ressonância Dupla não aparece mais como −100 de Vida.
- Ponte e Véu deixaram de ser oferecidos a parceiro Caído.
- O selo de fusão e a validação do plano foram corrigidos, iguais no offline e no servidor.
- Novos avisos públicos para o Elo e para a Ponte do parceiro.
- Os números de Kael e da Brasa passaram para o catálogo central. As simulações deram resultados idênticos antes e depois.

Regras `5.0-T.1`, conteúdo `0.2.0`, save schema 1 e protocolo 2 permanecem.

[APK 0.2.3 debug assinado](entregas/ressonancia-0.2.3-debug.apk) · [checksum](entregas/ressonancia-0.2.3-debug.apk.sha256) · [servidor 0.2.3](entregas/ressonancia-server-0.2.3.zip) · [instalação e atualização do servidor](entregas/LEIA-ME-INSTALACAO.md) · [playtest e correções](docs/playtest-coop-0.2.3.md) · [validação](entregas/VALIDACAO-APK-0.2.3.md).

Atualize **os dois apps e o servidor**, por cima e sem desinstalar. Faça backup de `.tooling/remote-data` antes de trocar o servidor: as salas existentes continuam, mas um servidor 0.2.1 não as abre depois. App code 29, mesma assinatura.

Um celular ainda na 0.2.2 recebe do servidor novo uma visão no formato antigo. Isso foi verificado na JVM em 810 de 810 visões, não com um app 0.2.2 de verdade. A primeira montagem quebrava esse caso e foi corrigida antes da entrega.

**Testes e verificação:**
- JVM: 133 testes do motor, 116 do app e 38 do servidor aprovados.
- Android: 34 execuções no APK final (testes remotos e compartilhados em 414 dp e em 320 dp com fonte 130%).
- Build e lint sem erros; os 12 avisos já existiam.
- No emulador, o hash instalado é igual ao entregue, e o save e o relatório offline foram preservados.

**Ainda não foi feito:** telefone físico, partida humana e troca do servidor da sala real.

**Decisão de balanceamento:** o PT3 mediu 0 derrotas em todos os perfis e que cooperar não deixava a dupla mais rápida. O autor aprovou o pacote, aplicado na 0.2.4 como `5.0-T.2`.

## Versão anterior — APK 0.2.2: reconexão e espera mais amigáveis

A arena permanece visível durante uma falha de rede, com a faixa compacta **Reconectando**, tentativa automática, **Tentar** e acesso a **Conexão**. As cartas continuam disponíveis para consulta. Envios rápidos e gravações locais da animação ficam discretos; o botão usa rótulos curtos como **Em pausa**, **Enviando** e **Pronto**, inclusive com fonte ampliada. A espera do resultado identifica se falta enviar sua confirmação ou se Rhen/Ilsa ainda está concluindo. Pode voltar ao início e retomar a sala depois, sem prazo ou penalidade.

Também foi corrigida uma espera que podia prender a dupla: uma confirmação de leitura recusada por revisão antiga conservava o resultado como lido no celular, mas deixava de reenviar o pedido. A revisão recupera essas sessões automaticamente, sem repetir a animação ou resolver o turno novamente. Confirmações de plano, rascunhos e votos recusados apenas por revisão antiga podem ser reenviados quando a etapa continua igual; respostas perdidas mantêm o pedido e ID originais.

[APK 0.2.2 debug assinado](entregas/ressonancia-0.2.2-debug.apk) · [checksum](entregas/ressonancia-0.2.2-debug.apk.sha256) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [evidência e implementação](docs/sincronizacao-amigavel-0.2.2.md) · [validação](entregas/VALIDACAO-APK-0.2.2.md).

Atualize os dois aplicativos por cima da instalação existente, **sem desinstalar nem remover a conexão**. O servidor **0.2.1 / protocolo 2** continua compatível, sem atualização obrigatória. App code 28, mesma assinatura debug, sala/credencial/pedidos e saves offline preservados; regras `5.0-T.1`, conteúdo `0.2.0`, bot offline e schema 1 mantidos.

O autor relatou uma partida coop em celulares separados e forneceu as duas visões da sala: ambas na revisão 84, aguardando a confirmação de leitura de Ilsa após o turno 5 de Kael. Isso identifica o ponto de espera, mas não determina a causa exata da queda de transporte. A avaliação humana do APK 0.2.2 nos celulares ainda está pendente.

**110 testes JVM do motor, 112 do app e 17 do servidor aprovados; 27 execuções Android no APK final**, incluindo os dez testes remotos em 414 dp e em 320 dp com fonte 130%, mais sete de arena/alvos/reprodução compartilhados. Build/lint sem erros (12 avisos existentes), mesma assinatura, abertura fria concluída, hash instalado igual ao entregue e save/relatório offline reais preservados. [Escopos, capturas e limites](entregas/VALIDACAO-APK-0.2.2.md).

## Versão anterior — APK 0.2.1: arena real no multiplayer e servidor editável

A dupla remota usa a mesma arena ilustrada, mão de cartas, seleção de alvos, fila do plano e reprodução animada do jogo offline. Toque numa carta e no alvo, confira o plano e use **Lutar**; a resolução ocorre no servidor depois das duas confirmações. Passar sem ações pede confirmação explícita. As cenas e os votos usam a apresentação da aventura. Prévia, dano e opções legais vêm do motor central no servidor.

O endereço pode ser alterado em **Conexão e servidor**, inclusive durante uma falha, preservando código, credencial, rascunho e pedidos pendentes. Um lugar já registrado é autenticado no novo endereço antes da troca. Uma tentativa inválida mantém o endereço anterior. Não é necessário remover a conexão.

[APK 0.2.1 debug assinado](entregas/ressonancia-0.2.1-debug.apk) · [checksum](entregas/ressonancia-0.2.1-debug.apk.sha256) · [servidor JVM](entregas/ressonancia-server-0.2.1.zip) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [uso e implementação](docs/multiplayer-gameplay-0.2.1.md) · [validação](entregas/VALIDACAO-APK-0.2.1.md).

Atualize **os dois aplicativos e o servidor**: protocolo remoto 2, versionCode 27, mesma assinatura debug. Instale por cima, sem desinstalar. Salas antigas, credenciais, planos confirmados e saves offline são preservados. Resultados antigos sem eventos animados mostram seu resumo salvo. O endereço deste computador na rede local é `http://192.168.15.197:18080` (pode mudar com a rede).

O autor confirmou a conexão entre dois celulares na 0.2.0, mas a interface de listas impediu testar a gameplay. Isso não constitui validação de partida humana. A revisão 0.2.1 e seus testes estão detalhados no registro acima; o novo APK ainda precisa dessa avaliação nos celulares. Sem hospedagem pública ou progresso remoto no Diário offline.

**110 testes JVM do motor, 102 do app e 17 do servidor aprovados; 21 testes Android em 414 dp e os seis remotos repetidos em 320 dp com fonte 130%.** Build/lint sem erros (12 avisos existentes). Mesma assinatura, hash do APK instalado igual ao entregue e save/relatório offline reais preservados após atualização, testes e abertura fria. Servidor local atualizado para protocolo 2; os sete arquivos de salas existentes mantiveram os hashes, incluindo a sala informada pelo autor.

## Versão anterior — APK 0.2.0: primeiro multiplayer remoto, teste local

Salas privadas de duas pessoas por código, escolha de Rhen/Ilsa, votos privados nas cenas, planos secretos, resolução pelo mesmo motor no servidor, descarte, vitória/derrota e retomada. Cada aparelho recebe apenas sua mão e o estado público da dupla; IDs físicos opacos conservam os donos. Comandos e resultados são persistidos com recibos para reenvio sem duplicar efeitos. Solo/dupla offline, saves T.1, regras `5.0-T.1`, conteúdo `0.2.0` e bot offline `bridge-7-elo-janela` preservados.

[APK 0.2.0 debug assinado](entregas/ressonancia-0.2.0-debug.apk) · [checksum](entregas/ressonancia-0.2.0-debug.apk.sha256) · [servidor JVM](entregas/ressonancia-server-0.2.0.zip) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [preparar teste local](docs/multiplayer-remoto-0.2.0.md) · [validação](entregas/VALIDACAO-APK-0.2.0.md).

No computador, `./scripts/start-remote-server.ps1` inicia na porta **18080**; no emulador use `http://10.0.2.2:18080`. Para dois celulares na mesma rede, use `-ListenAddress 0.0.0.0` e o IP do computador. No app, abra **Dupla online · teste local**, crie a sala e compartilhe o código. Há script de parada, instruções do ZIP e os limites no contrato acima. A tela remota é uma interface de teste por listas; a arena e reprodução animada offline ainda não foram portadas. Nenhuma hospedagem pública foi criada.

**110 testes JVM do motor, 98 do app, 14 do servidor e nove Android aprovados**, build/lint sem erros (12 avisos existentes). Duas aventuras completas pelas duas rotas entre clientes HTTP, com reinício do servidor e conservação de IDs/donos; em Android, emulador + segundo cliente HTTP verificam criação/entrada, voto, confirmação e resultado. Atualização instalada sobre 0.1.24, mesma assinatura, hash instalado igual ao entregue e save/relatório offline reais preservados após testes e abertura fria. **Dois celulares físicos, internet e partida humana ainda não avaliados.** O perfil/Diário offline não recebe progresso remoto neste piloto.

## Versão anterior — APK 0.1.24: Elo por janela pública


O bot `bridge-7-elo-janela` considera a capacidade própria de Centelha na exceção de Supremo de Rhen e libera oportunidades extras de Elo por posições/ranks públicos antes da primeira ação paga do parceiro. Alvos anteriormente elegíveis mantêm prioridade. Não lê plano secreto, nomes ocultos, monte futuro ou RNG de Rhen. Regras `5.0-T.1`, conteúdo `0.2.0`, schema 1, motor, números e UI preservados.

[APK 0.1.24 debug assinado](entregas/ressonancia-0.1.24-debug.apk) · [checksum](entregas/ressonancia-0.1.24-debug.apk.sha256) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação](entregas/VALIDACAO-APK-0.1.24.md) · [integração e comparação](docs/bot-elo-janela-0.1.24.md).

Na amostra original, inválidas **8→4**, válidas **548→614**; na confirmação de 1.024 aventuras repetida do estudo, **44→38** e **2144→2352**. Todas vencidas, com igualdade entre produção e candidato congelado. Nos mesmos **16.002 turnos** e comandos de Rhen, todos os alvos originalmente promovidos foram preservados; a redução original nesses mesmos estados é 8→6, enquanto as campanhas chegam a quatro pela trajetória alterada. Há custos em Vida/Ressonância, sem garantia para qualquer plano humano.

**105 testes JVM do motor, 95 do app e 16 testes Android aprovados**, build/lint sem erros. Atualização instalada no emulador sobre 0.1.23 com assinatura mantida, hash instalado igual ao entregue e save/relatório reais preservados após atualização, testes e abertura fria. Telefone físico e partida humana não avaliados.

**Saves T.1 continuam compatíveis.** Não precisa reiniciar a aventura. Planos confirmados conservam comandos e versão anteriores, inclusive da 0.1.23; sem versão usa `legacy-unknown`. Resultados/reproduções já salvos não são recalculados. Rascunho, falha de gravação/retry, planos novos confirmados e recuperação dos antigos foram testados sem duplicar efeitos ou relatório.

**Investigação posterior das quatro restantes:** [nenhuma hipótese avaliada reduziu as quatro falhas preservando as válidas](docs/estudo-quatro-promocoes-0.1.24.md). O bloqueio público mais específico zerou a amostra original, mas perdeu 24 promoções válidas nas duas reservas anteriores. Um limite de um movimento grátis preservou todos os alvos nos 15.988 turnos reproduzidos, mas manteve 4→4 inválidas. Cinco testes novos também demonstram a ambiguidade de planos legais com visão pública igual. **110 testes JVM do motor aprovados**; bot, regras e APK 0.1.24 permanecem inalterados, sem nova instalação ou validação Android.

## Versão anterior — APK 0.1.23: Elo antecipado e Ponte sem sinal

O bot `bridge-6-elo-antecipado` considera possível recebimento de Ponte sem ping a partir da borda inicial da própria Ilsa e da mão pública de Rhen. Também antecipa Elo antes de um Supremo individual que Ilsa já usaria, preservando a prioridade do Supremo coordenado. Não lê comandos secretos, nomes ocultos, monte futuro ou RNG de Rhen. Regras `5.0-T.1`, conteúdo `0.2.0`, schema 1, motor, números e UI mantidos.

[APK 0.1.23 debug assinado](entregas/ressonancia-0.1.23-debug.apk) · [checksum](entregas/ressonancia-0.1.23-debug.apk.sha256) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação](entregas/VALIDACAO-APK-0.1.23.md) · [integração e comparação](docs/bot-elo-antecipado-0.1.23.md).

Na amostra das 24 inválidas, **24→8**, válidas **534→548**. Nas 512 aventuras reservadas no estudo e repetidas na integração, **68→40**, válidas **1012→1014**. Todas vencidas; produção reproduz o candidato congelado. Nos mesmos 7.984 turnos e comandos de Rhen, todos os IDs originalmente promovidos foram preservados. Existem custos em outras medidas: quatro combates a menos com Ressonância na exploração e duas promoções a menos usadas no turno na reservada. São simulações, sem garantia para qualquer plano humano.

**94 testes JVM do motor, 92 do app e 13 testes Android aprovados**, build/lint sem erros. Atualização instalada no emulador sobre 0.1.22 com assinatura mantida, hash instalado igual ao entregue e save/relatório reais preservados após atualização, testes e abertura fria. Telefone físico e partida humana não avaliados.

**Saves T.1 continuam compatíveis.** Não precisa reiniciar a aventura. Planos confirmados e resultados salvos permanecem; a política nova atua nos próximos planejamentos. Recuperação de plano 0.1.22 preserva sua ordem antiga e a versão registrada; sem versão usa `legacy-unknown`. Gravação com falha/retry, reprodução e confirmação repetida foram testadas sem duplicar efeitos.

**Investigação posterior das oito restantes:** um [candidato separado da produção](docs/estudo-oito-promocoes-0.1.23.md) reduziu inválidas **8→4**, válidas **548→614**, na amostra original; em 1.024 aventuras com seeds novas, **44→38** e **2144→2352**. Todos os alvos originalmente promovidos foram preservados nos 16.002 turnos reproduzidos. Usa capacidade de Centelha da própria Ilsa e limite de fusão por posições públicas antes da primeira ação paga de Rhen. Há custos em Vida/Ressonância e nenhuma garantia para qualquer plano humano. **99 testes JVM do motor aprovados**; bot, regras e APK 0.1.23 permanecem inalterados nesta investigação, sem nova validação Android.

## Versão anterior — APK 0.1.22: Elo com sinal público e retomada preservada

O bot `bridge-5-elo-publico` evita promover Pontes quando Rhen sinaliza envio e já teve uma ação antes do Elo, com exceção da primeira janela de Supremo publicamente pronto. Sem alvo, conserva a carta e busca outra ação legal. Não lê comandos, nomes ocultos, monte futuro ou RNG de Rhen. Motor, números `5.0-T.1`, conteúdo `0.2.0`, arte e schema 1 mantidos.

[APK 0.1.22 debug assinado](entregas/ressonancia-0.1.22-debug.apk) · [checksum](entregas/ressonancia-0.1.22-debug.apk.sha256) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação](entregas/VALIDACAO-APK-0.1.22.md) · [integração e comparação](docs/bot-elo-publico-0.1.22.md).

Comparação com a política anterior: inválidas 110→38 em 264 aventuras e 100→24 em 256 da amostra reservada repetida; todas vencidas. Na reservada, válidas 542→534, perda de Vida 4174→4140. A integração com outra ação legal foi medida separadamente do ensaio que passava sem alvo. São simulações de bots, sem comprovar equilíbrio ou diversão humana.

**86 testes JVM do motor, 89 do app e 10 testes Android aprovados**, build/lint sem erros. Atualização instalada no emulador com assinatura mantida, hash instalado igual ao entregue e hashes do save/relatório reais preservados. Telefone físico e nova partida humana não foram avaliados.

**Saves T.1 continuam compatíveis.** Planos já confirmados não são reescritos; a correção atua nos próximos planejamentos. A versão do bot passa a acompanhar o plano como campo opcional. Na recuperação de plano antigo sem versão, a telemetria usa `legacy-unknown`, preservando os comandos e a aplicação única dos efeitos. Não é obrigatório iniciar outra aventura.

**Investigação posterior das 24 restantes:** um [candidato somente em testes](docs/estudo-promocoes-restantes-0.1.22.md) reduziu inválidas 24→8 e aumentou válidas 534→548; em 512 aventuras com seeds novas, 68→40 e 1012→1014. Nos 7.984 turnos reproduzidos com os mesmos comandos de Rhen, preservou todos os IDs originalmente promovidos. Usa informação pública e estado próprio de Ilsa; regras e APK permanecem inalterados. Há custos em outras medidas e nenhuma garantia universal diante de planos humanos. Suíte investigativa: 90 testes JVM do motor aprovados; sem nova instalação ou validação Android.

## Versão anterior — APK 0.1.21: coordenação da Ponte e promoções de Ilsa

O bot `bridge-4-coordenacao` reserva Pontes expostas mesmo sem ping, atualiza os alvos públicos após suas próprias ações, antecipa promoções e evita ranks/trânsito incompatíveis por fusões possíveis. Mantém os planos secretos do parceiro e a resolução sem substituição de ações. Regras `5.0-T.1`, conteúdo `0.2.0`, números, arte e schema 1 permanecem. **Saves T.1 continuam compatíveis**; planos já confirmados não são reescritos. A correção atua em novos planejamentos.

[APK 0.1.21 debug assinado](entregas/ressonancia-0.1.21-debug.apk) · [checksum](entregas/ressonancia-0.1.21-debug.apk.sha256) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação](entregas/VALIDACAO-APK-0.1.21.md) · [investigação e comparação](docs/bot-coordenacao-0.1.21.md).

Na amostra pareada de 264 aventuras por política, ações em trânsito da Ilsa passaram de 96 para zero; promoções inválidas de 566 para 110, válidas de 456 para 542. Todas as aventuras concluíram. As falhas restantes foram em cartas que saíram da mão por comandos do parceiro; sem esses comandos, a reprodução própria dos 2048 turnos não teve ação/promoção inválida da Ilsa. A reserva conservadora também reduziu envios de Ponte: 692→622. São simulações com bots, sem demonstração de diversão ou equilíbrio humano.

**Verificado:** 76 testes JVM do motor e 85 do app sem falhas, build/lint sem erros; seis testes Android em emulador API 35, incluindo quatro aventuras automáticas com ambos os heróis, retomada e confirmação repetida. Atualização instalada com assinatura preservada, hash instalado igual ao entregue e save/relatório reais inalterados. Telefone físico e nova partida humana não foram avaliados.

**Investigação posterior à 0.1.21:** o [estudo de promoções com informação pública](docs/estudo-promocoes-publicas-0.1.21.md) encontrou um candidato que reduz as inválidas de 110→38 na exploração e de 100→24 em seeds reservadas. Na amostra reservada do ensaio, válidas 542→538, mesmas 256 vitórias e cerca de 0,6 Vida adicional perdida por aventura. O estudo ficou separado da produção naquele momento; a integração posterior está na 0.1.22 acima.

## Versão anterior — APK 0.1.20: Impacto do Alvorecer e Solvarra aprovado

**Experimento autorizado `5.0-T.1`:** Impacto do Alvorecer substitui as três cópias de Corte Solar em Rhen. Bronze 12 no escolhido; Prata 18 no escolhido e 6 em cada outro; Ouro 26 no escolhido e 10 em cada outro, com Atordoar só no principal, respeitando Resistência. Deck continua com 12, sem mudar Investida Rubra, Postura ou Ilsa. Brasa, Elo, Guarda e demais modificadores passam pelo mesmo motor; o bot `bridge-3-impacto` também usa o executor compartilhado. São números T para teste, sem alegação de equilíbrio humano.

A face compartilhada aplica o acabamento aprovado: metal pintado, gemas e gravações, um medalhão de função, nome horizontal centralizado e metal Bronze/Prata/Ouro. Sem coluna ou numeral de rank; rank permanece acessível e no leitor. Seleção conserva contorno próprio; versos mantêm o segredo da habilidade. As outras cartas conservam suas ilustrações existentes, com provisórias identificadas.

**Teste rápido:** abertura → **Treinar combos · Cenários de teste** → escolha Impacto Bronze, Prata ou Ouro → **Experimentar este combo**. Esses cenários preparam o rank sem conceder progresso. Nova aventura usa compra e fusão naturais com a técnica, inclusive no bot Rhen. **Dupla continua no mesmo aparelho; dois celulares não se conectam.**

[APK 0.1.20 debug assinado](entregas/ressonancia-0.1.20-debug.apk) · [checksum](entregas/ressonancia-0.1.20-debug.apk.sha256) · [instalação e teste](entregas/LEIA-ME-INSTALACAO.md) · [validação e limites](entregas/VALIDACAO-APK-0.1.20.md) · [especificação e arte](docs/impacto-alvorecer-0.1.20.md) · [captura Android](entregas/evidencias-0.1.20/360dp/cards-c-evidence/impacto_alvorecer.png).

Conteúdo `0.2.0`, schema 1 e code 21. **Saves B.3 e anteriores ficam preservados e exigem nova aventura explícita para o experimento. Exporte o relatório antigo antes de iniciar outra aventura/treino.** Perfil e preferências continuam independentes. Pacote e assinatura debug mantidos para atualizar sem desinstalar.

Validação: 67 testes JVM do motor e 85 do app aprovados, build e lint sem erros; verificações Android e seus escopos constam no registro. Comparação exploratória de 512 aventuras de bots com Corte e Impacto usando a mesma política atual, separada de evidência humana. **Telefone físico, diversão humana, audição e FPS/energia não foram avaliados nesta revisão.** Mercado Pago foi registrado como candidato para o piloto comercial futuro, considerando o canal Google Play; este APK não contém loja, cobrança, anúncios, IA conectada ou rede.

## Versão anterior — APK 0.1.19: cartas C e ranks mais claros

**Visual aprovado após o refino:** o autor definiu [Impacto do Alvorecer](docs/previews/cartas-refino-solvarra-v2/rhen-impacto-alvorecer-funcao-v2.png) como o primeiro card da loja futura. Rhen no golpe, ícone de função no medalhão principal, rank pela cor do metal e nome horizontal/centralizado. Efeito, balanceamento e preço permanecem por definir; o card e a loja ainda não integram o APK. [Registro da aprovação](docs/previews/cartas-refino-solvarra-v2/LEIA-ME.md).

**Retorno visual posterior:** o autor rejeitou a simplificação da moldura e a coluna de rank da 0.1.19, pedindo o acabamento de Solvarra e seus ícones. Também esclareceu que a referência de ataque de anime deve ser executada pelo Rhen. A [nova prancha de refino](docs/previews/cartas-refino-solvarra-v2/comparativo-solvarra.png) recupera metal pintado e coloca o ícone real de ataque/defesa/suporte no medalhão principal, sem rótulo de rank, com nome horizontal e centralizado. Inclui um novo estudo de soco do Rhen. É uma proposta de navegador, ainda sem alteração do APK. [Origem e escopo](docs/previews/cartas-refino-solvarra-v2/LEIA-ME.md).

A direção escolhida **C · Arte até as bordas** está na mão, no leitor, nas miniaturas e na reprodução. Bronze usa cobre, Prata usa metal claro frio e Ouro usa amarelo. Inicial B/P/O, uma/duas/três marcas, nome do rank e ícone de função ficam na faixa esquerda exposta do leque; seleção tem contorno claro próprio. Títulos continuam como texto real sobre degradê, com efeitos completos do catálogo no leitor. Os versos conservam apenas as informações públicas do parceiro.

[APK 0.1.19 debug assinado](entregas/ressonancia-0.1.19-debug.apk) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação](entregas/VALIDACAO-APK-0.1.19.md) · [comparativo de ranks e conceito de anime ao final](docs/previews/cartas-0.1.19/comparativo-cartas.png) · [galeria navegável](docs/previews/cartas-0.1.19/index.html).

Regras `5.0-B.3`, motor, catálogo, bot `bridge-2`, RNG, IDs/donos e schema 1 permanecem. Atualização instalada no emulador Android 15 com assinatura original; hash do APK igual ao entregue e hashes do save/relatório preservados. Build, 82 testes JVM do app e lint sem erros aprovados; 59 testes do motor reaproveitados pelo Gradle. Matriz Android com 108 execuções aprovadas em 320/360/414 dp e fonte 130%, seguida de 28 verificações no APK final após corrigir a última letra do rank em fonte ampliada. Escopos, interrupções do emulador e capturas estão no registro. Telefone físico, nova aventura manual completa, audição, FPS/energia e compreensão por novos jogadores não foram avaliados nesta revisão.

Ao final da galeria, **Deku · Detroit Smash** explora a estética de Boku no Hero como conceito visual pedido pelo autor. Arte criada com imagegen; título e rank separados. O estudo permanece fora do APK e não tem valores mecânicos definidos. [Arte, origem e prompt](docs/previews/cartas-0.1.19/LEIA-ME.md).

## Versão anterior — APK 0.1.18: cadência, cooperação e vitória com progresso

Regras **`5.0-B.3`**: Kael 540/270; seis Centelhas para U, expiração em três; Sol Absoluto 60 e Ressonância 50. Eco-Lobos mantêm 35 de Vida, têm Mordida 8 e papéis complementares definidos no setup da dupla (maior/menor Vida), preservando Provocar e alvos anunciados. Ilsa, fórmula de dano e política `bridge-2` permanecem.

A Ponte distingue fusão possível e transferência sem Centelha ao emissor, com avisos de teto/U e previsão condicionada à borda pública. O medidor cheio informa que o Supremo libera no próximo turno. A reprodução resume o dano compartilhado e o controle confirmados da Ressonância.

Vitórias naturais são gravadas junto com o resultado antes da animação. O **Diário da dupla** guarda a contagem de vitórias, seis conquistas, selos das duas rotas e bestiário de Kael; o progresso persiste ao começar outra aventura. Treinos não concedem progresso. Não há moeda, anúncio, compra ou poder permanente nesta revisão.

[APK 0.1.18 debug assinado](entregas/ressonancia-0.1.18-debug.apk) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação](entregas/VALIDACAO-APK-0.1.18.md) · [plano consolidado](docs/plano-gameplay-e-negocio-0.1.18.md) · [comparação do balanceamento](entregas/evidencias-0.1.18/balanceamento/METODO-E-RESULTADOS.md).

**Visual preservado na 0.1.18:** as [três opções com menos borda](docs/previews/cartas-0.1.18/comparativo-cartas.png) e o [estudo navegável](docs/previews/cartas-0.1.18/index.html) foram apresentados antes da escolha posterior por C, aplicada na 0.1.19. Gratuidade da base, expansão por mundos/heróis/técnicas, variantes, Super Mestre e anúncios opcionais estão separados em D/B/T/F no GDD. IA, comércio e publicidade ficam para depois.

**Validação:** 59 testes JVM do motor e 82 do app aprovados; lint sem erros e onze avisos. Matriz Android com 132 execuções aprovadas em 320/360/414 dp e fonte 130%, seguida de 16 verificações específicas no APK final após refinar o título/fechamento do Supremo e estabilizar as capturas. APK instalado no emulador Android 15 com a assinatura anterior e hash igual ao entregue; save/relatório reais preservados. Comparação de cadência: 8.256 aventuras de bots. Telefone físico, aventura manual completa, diversão humana, audição e FPS/energia não foram avaliados. [Escopos e capturas](entregas/VALIDACAO-APK-0.1.18.md).

**Saves B.2 exigem nova aventura para usar B.3.** Permanecem preservados e o relatório anterior continua exportável. Schema 1 com campo opcional de progresso; conteúdo `0.1.0` e bot `bridge-2`. Não é necessário desinstalar.

## Versão anterior — 0.1.17: combate e montagem parada

A organização aprovada na prévia agora está no app: menu único, Vida e intenção abaixo dos oponentes, indicadores compactos de Rhen/Ilsa, ícone de função no lugar das estrelas e molduras bronze/prata/ouro. As molduras pintadas, filigranas, gemas e botão dourado de Solvarra foram preservados. Títulos usam Alegreya e textos de leitura usam Alegreya Sans, incluídas offline.

Os Eco-Lobos conservam a anatomia e as proporções da referência estática anterior, com sete recortes independentes e sombra em cada uma das quatro solas. O chão pintado foi reenquadrado sob os pés. **O idle dos lobos fica parado nesta versão**; investida, recuo e flash continuam nos eventos confirmados. Movimento grátis e Combinar ficam no menu; o card separado de movimento grátis e o rótulo “Sua mão · 3 ações disponíveis” foram removidos.

[APK 0.1.17 debug assinado](entregas/ressonancia-0.1.17-debug.apk) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação e capturas](entregas/VALIDACAO-APK-0.1.17.md) · [origem e montagem](docs/revisao-combate-rig-parado.md).

**Validação:** 116 execuções Android finais aprovadas em 320/360/414 dp e fonte 130%; 75 testes JVM do app executados e relatório de 48 testes do motor reaproveitado pelo Gradle, sem falhas. Lint sem erros e onze avisos. Atualização instalada no emulador Android 15 com assinatura original, hash igual ao entregue e hashes do save/relatório preservados. Telefone físico, FPS/energia, audição e nova aventura jogada manualmente não foram avaliados.

Motor, regras `5.0-B.2`, conteúdo `0.1.0`, bot `bridge-2`, IDs/donos e schema 1 permanecem. Saves B.2 continuam compatíveis.

## Versão anterior — APK 0.1.16: Eco-Lobos articulados (rig aposentado na 0.4.0; histórico)

Cabeça, tronco, quatro patas e cauda agora são peças separadas. O peito respira, a cabeça faz pequenos movimentos de atenção e a cauda tem duas articulações, com atraso na ponta. As patas flexionam para acompanhar a transferência de peso mantendo três apoios; a dianteira distante faz um pequeno reajuste ocasional. Cada Eco-Lobo conserva seu próprio ritmo. A escala/cisalhamento da imagem inteira deixou de ser usada no idle desses inimigos.

Profundidade, sombras, recuo elástico, flash, parallax, pausa e movimento reduzido permanecem integrados. Motor, regras `5.0-B.2`, conteúdo `0.1.0`, bot `bridge-2`, RNG e schema 1 não mudaram. A arte original foi preservada para retratos e cenas estáticas.

[APK 0.1.16 debug assinado](entregas/ressonancia-0.1.16-debug.apk) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação](entregas/VALIDACAO-APK-0.1.16.md) · [articulação, arte e prompt](docs/eco-lobo-articulado-0.1.16.md).

[Vídeo dos dois Eco-Lobos no combate real](entregas/evidencias-0.1.16/eco-lobos-combate-real.mp4): repouso e dano confirmado em reprodução 1x, gravados diretamente no app instalado no emulador.

**Validação:** 94 execuções Android aprovadas em 320/360/414 dp e fonte 130%; 72 testes JVM do app executados e relatório reaproveitado de 48 do motor, sem falhas. Lint sem erros e dez avisos anteriores. APK instalado no emulador, com assinatura preservada e hash igual ao entregue. [Vídeo do componente ampliado](entregas/evidencias-0.1.16/eco-lobo-articulado.mp4). **Telefone físico, FPS/energia, audição e nova aventura jogada manualmente não foram avaliados nesta revisão.**

## Versão anterior — APK 0.1.15: presença e movimento no combate

A arena usa profundidade pela posição dos pés, com escala e ordem de camada dinâmicas. Os Eco-Lobos aparecem inteiros, com sombra suave no chão, respiração de ritmos individuais e pequena inclinação do corpo. Golpes confirmados produzem recuo elástico e flash breve; o fundo acompanha arrastos e ataques fortes com parallax discreto. Pausa, velocidade e movimento reduzido continuam disponíveis.

As dicas passaram para a faixa de controles da mão para dar mais espaço aos monstros. Durante a seleção, **?** abre a explicação contextual. A mão e os alvos mantêm sua posição durante os gestos. As pinturas existentes são animadas como sprites, sem rig independente dos membros.

[APK 0.1.15 debug assinado](entregas/ressonancia-0.1.15-debug.apk) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação e capturas](entregas/VALIDACAO-APK-0.1.15.md) · [direção e implementação](docs/movimento-combate-0.1.15.md).

**Validação:** 82 execuções Android aprovadas em 320/360/414 dp e fonte 130%; 65 testes JVM do app executados e relatório de 48 do motor reaproveitado pelo Gradle, sem falhas. Lint sem erros e dez avisos anteriores. APK instalado no emulador, com assinatura preservada e hash igual ao entregue.

Motor, números, bot `bridge-2`, regras `5.0-B.2`, conteúdo `0.1.0` e schema 1 permanecem. Saves B.2 continuam compatíveis. **Telefone físico, FPS/energia, audição e nova aventura jogada manualmente não foram avaliados nesta revisão.**

## Versão anterior — APK 0.1.14: regras visíveis e arena mais limpa

A abertura explica que Ressonância é um RPG cooperativo de cartas. **Como jogar** apresenta objetivo, funções, preparo do turno, fusão, Ponte e Supremos em quatro etapas; o mesmo guia está no Menu do combate, com acesso às regras detalhadas. Tocar no título de uma dica agora revela sua explicação completa.

As cartas usam **uma única estrela**, com acabamento Bronze, Prata ou Ouro. Rank e função ficam na faixa esquerda exposta do leque, inclusive nos versos públicos da dupla. Cabeçalho e indicadores dos heróis perderam os grandes painéis ornamentados; instruções e medidores duplicados foram reduzidos. Som e música permanecem nas opções.

[APK 0.1.14 debug assinado](entregas/ressonancia-0.1.14-debug.apk) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação e capturas](entregas/VALIDACAO-APK-0.1.14.md) · [direção e implementação](docs/clareza-e-imersao-0.1.14.md).

**Validação:** 79 execuções Android aprovadas em 320/360/414 dp e fonte 130%; 60 testes JVM do app executados e relatório de 48 do motor reaproveitado pelo Gradle, sem falhas. Lint sem erros. APK instalado no emulador com a assinatura anterior e hash igual ao entregue.

Motor, números, bot `bridge-2`, regras `5.0-B.2`, conteúdo `0.1.0` e schema 1 permanecem. Saves B.2 continuam compatíveis. **Telefone físico, audição e nova aventura jogada manualmente não foram avaliados nesta revisão.**

## Versão anterior — APK 0.1.13: retrato de Ilsa e alinhamento

Ilsa agora usa a ilustração original com recorte proporcional em Compose, corrigindo o alargamento do asset anterior. O indicador pequeno enquadra o rosto. Nomes, funções e Vida dos heróis ficam alinhados; títulos das cartas e botões com várias linhas ficam centralizados. A altura dos campos considera as métricas reais da fonte, inclusive a ampliação do Android.

[APK 0.1.13 debug assinado](entregas/ressonancia-0.1.13-debug.apk) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação e capturas](entregas/VALIDACAO-APK-0.1.13.md) · [origem e implementação](docs/retrato-e-alinhamento-0.1.13.md).

**Validação:** 56 execuções Android finais aprovadas em 320/360/414 dp e fonte 130%; relatórios JVM de 48 testes do motor (reaproveitados pelo Gradle) e 60 do app, sem falhas. APK instalado no emulador com a mesma assinatura anterior. Os escopos de cada rodada estão no registro de validação.

Motor, números, bot `bridge-2`, regras `5.0-B.2`, conteúdo `0.1.0`, IDs/donos e schema 1 permanecem. Saves B.2 da 0.1.11/0.1.12 continuam compatíveis. **Telefone físico, audição e nova aventura jogada manualmente não foram avaliados nesta revisão.**

## Versão anterior — APK 0.1.12: coordenação do bot na Ponte

O sinal de Ponte agora exige um par público elegível e uma direção de cooperação. Rhen mantém prioridade para fusões que geram suas Centelhas; Ilsa preserva a resposta de suporte quando Rhen ainda precisa carregá-las. Dois bots negociando usam a borda disponível e a Iniciativa para escolher quem envia. Reservar uma carta para receber não anuncia outro envio.

Nas 256 lutas reservadas com sinais dos dois lados, a disponibilidade de U de Rhen passou de **10 para 204**, e a Ressonância de **2 para 134**. Com apenas Ilsa sinalizando ao bot Rhen, passou de **16 para 98 Ressonâncias**. A comparação sem sinal ficou idêntica. São simulações com bots, sem validação de diversão humana. [Método, resultados e limites](docs/bot-ponte-0.1.12.md).

[APK 0.1.12 debug assinado](entregas/ressonancia-0.1.12-debug.apk) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação](entregas/VALIDACAO-APK-0.1.12.md).

**Validação:** 48 testes do motor e 60 do app, sem falhas; 35 execuções Android aprovadas, com suíte completa em 360 dp e fluxos naturais em 320/414 dp e fonte ampliada. Na seed 20261019 com Ilsa sinalizando Ponte, o fluxo automático Android disparou Ressonância em T7. APK instalado, assinatura preservada e hash idêntico ao entregue. Telefone físico, audição e jogo manual completo não foram avaliados.

Regras `5.0-B.2`, conteúdo `0.1.0`, Kael 640/320 e schema 1 mantidos. **Saves B.2 continuam compatíveis**; planos já confirmados ficam preservados e a política nova atua em planejamentos futuros. Novos registros do herói automático identificam `botPolicyVersion=bridge-2`. Para comparar métricas sem misturar políticas, iniciar nova aventura. B.1 continua incompatível e preservado para exportação.

## Versão anterior — APK 0.1.11: dano efetivo e cadência de Kael

A revisão **0.1.11**, regras **`5.0-B.2`** e conteúdo `0.1.0`, separa Vida efetivamente removida, dano absorvido pela Guarda e excesso nos eventos, prévias, contribuições e relatório. Ressonância tem registro compartilhado, contado uma única vez. Dados antigos ficam identificados como legados. A Calmaria é atribuída ao turno que abre, e confirmar novamente durante o resultado não avança outra rodada.

Kael passa de **340 para 640 de Vida**, com Fase 2 em **320**. Na comparação com bots normais, a mediana foi de **4 para 7 turnos**; a Ressonância passou de zero para **30%** na exploração e **21,1%** nas seeds reservadas. Esses números vêm de simulação, não de partidas humanas; repetir o sinal de Ponte ainda prejudica a cadência de Rhen. [Investigação e dados](docs/balanceamento-kael-0.1.11.md).

[APK 0.1.11 debug assinado](entregas/ressonancia-0.1.11-debug.apk) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação e limites](entregas/VALIDACAO-APK-0.1.11.md).

**Validação:** 41 testes JVM do motor e 60 do app, sem falhas; 100 execuções Android aprovadas em 320/360/414 dp e fonte 130%. APK instalado no emulador, com hash igual ao entregue. Fluxo Android automático concluiu uma aventura; telefone físico, audição e jogo manual completo não foram avaliados nesta revisão.

**Saves `5.0-B.1` são preservados e identificados como incompatíveis**; seu relatório continua exportável. Inicie uma nova aventura para testar o novo balanceamento. Não é necessário desinstalar. As evidências executadas, incluindo a distinção entre simulação JVM, fluxo Android automático e jogo manual, estão no registro de validação.

## Versão anterior — APK 0.1.10: hierarquia, leitura e presença

A revisão **0.1.10** responde aos oito pontos dos prints: botões maiores com prioridade visual, texto dentro das molduras, nomes e estrelas alinhados, margens consistentes, escolha de herói com retrato grande, dicas curtas sem modal e pistas de alvo. Eco-Lobo, Sentinela e Kael receberam novas pinturas, com enquadramento mais próximo e sem flutuação ociosa. A reprodução conserva a posição da arena entre ataques e apoios.

**Validação:** 34 testes do motor e 58 do app nos relatórios JVM, sem falhas; 26 testes Android em cada largura de 320/360/414 dp e 14 com fonte a 130% — **92 execuções finais aprovadas**. Lint sem erros, com nove avisos registrados. APK instalado em emulador e hash da instalação idêntico ao entregue.

[APK 0.1.10 debug assinado](entregas/ressonancia-0.1.10-debug.apk) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [acabamento, assets e prompts](docs/acabamento-ui-0.1.10.md) · [validação e capturas](entregas/VALIDACAO-APK-0.1.10.md).

Motor, catálogo, bot, RNG e save permanecem os mesmos. **Telefone físico, audição e nova aventura completa não foram testados nesta revisão.**

## Versão anterior — APK 0.1.9: acabamento pintado propagado

A revisão **0.1.9** substitui o acabamento simplificado da 0.1.8 pelo conceito dos prints: molduras arqueadas em metal com filigranas e gemas, ardósia, pergaminho e botões com relevo pintado. Quatro assets gerados a partir das referências estão empacotados offline; os centros de leitura permanecem limpos e os textos são componentes reais.

O acabamento foi propagado por abertura, modo/herói, cenas e escolhas, passagem do aparelho, cabeçalho e indicadores do combate, mão, fila, leitor, reprodução, ajuda, dicas, seletores, opções e relatório. Os cantos dos painéis preservam as proporções ao crescer. Estados selecionados/desabilitados e efeitos de impacto mantêm indicação própria. A carta aberta usa a mesma moldura da mão, com efeito base em pergaminho.

**Validação:** 34 testes do motor e 58 do app nos relatórios JVM; 24 testes Android em cada largura de 320/360/414 dp e 12 com fonte a 130% — **84 execuções finais aprovadas**. Lint sem erros, com seis avisos anteriores. As capturas são do app e dos componentes de produção no emulador.

[APK 0.1.9 debug assinado](entregas/ressonancia-0.1.9-debug.apk) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [assets e prompts](docs/arte-ui-0.1.9.md) · [validação e capturas](entregas/VALIDACAO-APK-0.1.9.md).

Regras `5.0-B.1`, motor, bot, prévia, RNG, IDs/donos e save permanecem os mesmos. As dicas da primeira aventura continuam disponíveis. **Telefone físico, audição e nova aventura completa não foram testados nesta revisão.**

## Versão anterior — APK 0.1.8: cards e dicas da primeira partida

A revisão **0.1.8** aplica as referências de card game à linguagem de Solvarra: molduras com cantos gravados, emblema de rank em metal, selo de função e placa de nome. O leitor separa ilustração, efeito base e prévia; nomes e regras continuam como texto da interface. As onze referências estão preservadas na documentação, fora do APK.

A primeira aventura oferece **dicas contextuais**, abertas por toque, sobre intenção inimiga, ações, fusão, Ponte, Elo, defesa, controle, Centelhas, Supremos, escolhas e fogueira. **Entendi** salva o aprendizado; é possível dispensar tudo ou reiniciar nas opções. Em dupla, cada herói tem seu próprio progresso e a passagem do aparelho mantém a privacidade. Treinar combos não consome o guia da aventura.

**Validação:** 34 testes do motor e 58 do app nos relatórios JVM; 22 testes Android em cada largura de 320/360/414 dp e 10 em 320 dp com fonte a 130% — **76 execuções finais aprovadas**. Lint sem erros e com os seis avisos anteriores. As ocorrências de captura do emulador e a correção do coletor estão no registro de validação.

[APK 0.1.8 debug assinado](entregas/ressonancia-0.1.8-debug.apk) · [checksum](entregas/ressonancia-0.1.8-debug.apk.sha256) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [design system e mapa das dicas](docs/design-system-cartas-e-dicas.md) · [validação e limites](entregas/VALIDACAO-APK-0.1.8.md).

O motor, as regras `5.0-B.1`, o bot, o RNG, os IDs/donos e a confirmação única permanecem os mesmos. O save de schema 1 recebe progresso opcional de dicas, com compatibilidade verificada por teste. **Telefone físico, audição e nova aventura completa não foram testados nesta revisão.**

## Versão anterior — APK 0.1.7: tema completo e molduras refinadas

A revisão **0.1.7** completa a migração visual para `WorldVisualTheme`. Início, heróis, aventura, passagem do aparelho, combate, leitor, ajuda, reprodução, opções e relatório compartilham cores semânticas e componentes. Fundos e ilustrações passam por `WorldVisualAssets`; o arco e as artes locais continuam os de Solvarra.

- **Acabamento:** dois cantos chanfrados e dois suaves, contornos com luz variável, filetes internos e detalhes discretos de canto. Cartas preservam metal por rank, símbolo por função e seleção independente.
- **UX:** retratos na escolha de herói, indicação ✓/○ e semântica de seleção; escolhas narrativas com estado explícito antes de confirmar; controles preenchidos com texto de contraste calculado; barras do sistema e todos os papéis Material vindos do tema.
- **Migração completa:** removido `SolvarraPalette`. Cores Kotlin ficam centralizadas no tema; telas consultam o catálogo de arte do mundo. A troca de pigmentos durante um plano foi verificada sem alterar o estado do combate. Não há seletor nem outro mundo jogável nesta entrega.
- **Validação:** 34 testes do motor e 51 do app; 19 testes Android em cada largura de 320/360/414 dp e sete em 320 dp com fonte 130% — 64 execuções finais aprovadas. Lint sem erros; seis avisos anteriores. O emulador usou renderização por software após uma queda de sistema na primeira rodada, registrada separadamente.

[APK 0.1.7 debug assinado](entregas/ressonancia-0.1.7-debug.apk) · [checksum](entregas/ressonancia-0.1.7-debug.apk.sha256) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação e limites](entregas/VALIDACAO-APK-0.1.7.md) · [seleção de herói](entregas/evidencias-0.1.7/414dp/world-evidence/hero-setup.png).

**Telefone físico, audição e nova aventura completa não foram testados nesta revisão.** Motor, catálogo, bot, RNG, prévia, IDs/donos e schema de save permanecem os mesmos. Artes provisórias e créditos continuam identificados no app.

## Versão anterior — APK 0.1.6: cartas por alvo e design system

A revisão **0.1.6** prepara cartas por toque ou arrasto até o alvo, sem espaços de ações vazios na tela principal. A fila aparece apenas depois de uma jogada, com miniatura, ordem, alvo e desfazer. Mover grátis continua separado. As três ações e a alternância do motor permanecem iguais; desfazer não renumera as ações seguintes.

- **Toque no leque:** as áreas acompanham a faixa exposta de cada carta. Em 320 dp, o centro da antiga área podia ficar sob a carta vizinha. Um novo arrasto também abandona a seleção transitória anterior.
- **Hierarquia:** cabeçalho com herói/turno, iniciativa, Combinar e Menu. Ajuda, som, opções e mão em lista ficam no Menu. A fila vazia deixa de consumir altura da arena.
- **Cartas consistentes:** face compartilhada no leque, miniaturas e reprodução, com cantos chanfrados e filetes discretos. Rank usa estrelas/metal; função usa símbolo e rótulo; seleção usa contorno claro. Lâminas e escudo distinguem ataque e defesa sem depender apenas de cor.
- **Dupla:** versos com retrato comum do dono, tipo e rank públicos; a habilidade continua oculta até ser jogada. Cartas jogadas de Ilsa revelam arte e nome. As três ilustrações já provisórias continuam identificadas como provisórias no leitor.
- **Mundos:** `WorldVisualTheme` separa cores semânticas dos padrões das novas cartas, do cabeçalho e do tema Material. Solvarra é o ensaio atual; cenários/arte e alguns componentes anteriores ainda usam a paleta deste arco. Não há geração ou seletor de mundos nesta entrega.

[APK 0.1.6 debug assinado](entregas/ressonancia-0.1.6-debug.apk) · [checksum](entregas/ressonancia-0.1.6-debug.apk.sha256) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação e limites](entregas/VALIDACAO-APK-0.1.6.md) · [captura de Ilsa em 414 dp](entregas/evidencias-0.1.6/414dp/design-evidence/ilsa-hand.png).

Ícones de Lorc / Game-icons.net, CC BY 3.0, com fontes e alterações em `assets/ICON_CREDITS.txt` e nas configurações. Não foi alterado o motor, o catálogo de números, o RNG, os IDs/donos ou o schema de save. **Telefone físico e uma nova partida completa da aventura não foram testados nesta revisão.** Os resultados executados estão no registro de validação acima.

## Versão anterior — APK 0.1.5: testado no emulador Android

O APK **0.1.5** foi instalado e exercitado em Android 15/API 35, com testes de interface executados em **320, 360 e 414 dp**. O confronto com dois Eco-Lobos foi usado para reproduzir o arrasto para a ação 2 depois de Postura na ação 1.

- **Ação 2 sem ambiguidade:** a carta fica indicada na ação escolhida enquanto falta o alvo. A escolha também funciona começando pela ação; Elo pelo leitor conserva o número escolhido. Lutar aguarda o fim da escolha.
- **M virou Mover grátis:** cor e símbolo próprios, “Antes das ações” e orientação para reorganizar a mão. Ele não joga a carta nem gasta uma das três ações. Miniaturas das ações mantêm proporção e nome legível.
- **Cartas do Coop:** tamanho e posição se adaptam ao espaço acima dos retratos. A arena fica estável ao alternar ataque e apoio. Textos pequenos usam altura de linha proporcional, evitando o desaparecimento dos alvos em telas baixas.
- **Ritmo:** mover Elo/Postura não anuncia mais o efeito de uma carta jogada. Fusões automáticas da reposição deixam de alongar a sequência principal; o histórico completo e o estado confirmado são preservados. Fusões provocadas pelas ações continuam em destaque.

[APK 0.1.5 debug assinado](entregas/ressonancia-0.1.5-debug.apk) · [checksum](entregas/ressonancia-0.1.5-debug.apk.sha256) · [instalação](entregas/LEIA-ME-INSTALACAO.md) · [validação e limites](entregas/VALIDACAO-APK-0.1.5.md) · [gravação do Coop](entregas/evidencias-0.1.5/turno-coop-final.mp4).

**Aparelho físico não testado.** A validação no emulador cobre estes fluxos de combate; não equivale a concluir novamente a aventura inteira ou jogar a dupla local de ponta a ponta.

## Versão anterior — APK 0.1.4: veja sua dupla agir

A revisão **0.1.4** faz as cartas jogadas pelo parceiro aparecerem com arte maior, nome e identificação de quem agiu. A carta se firma no centro enquanto o efeito segue até o alvo. Movimentos na mão usam a ordem confirmada de cada evento, evitando saltos quando uma carta sai ou se funde. A mão ainda não jogada do parceiro mantém apenas as informações públicas previstas no GDD.

- **Apoio visível:** Elo de Inspiração, inclusive Bronze, tem sua própria apresentação. A Guarda identifica a carta de quem protegeu, inclusive Reescrever Destino de Ilsa protegendo Rhen.
- **Combinar jogadas:** sinais como “Vou proteger” e “Vamos de Ponte?” substituem o rótulo Pings. Os textos de escolha, ajuda e resultado valorizam a contribuição dos dois, com custos e efeitos preservados.
- **Mesmo jogo:** motor, regras `5.0-B.1`, IDs físicos, donos, RNG e confirmação única preservados. Velocidade, pausa, histórico, pular e movimento reduzido continuam disponíveis.

Entrega e evidências: [APK 0.1.4 debug](entregas/ressonancia-0.1.4-debug.apk), [checksum](entregas/ressonancia-0.1.4-debug.apk.sha256), [instalação](entregas/LEIA-ME-INSTALACAO.md) e [validação 0.1.4](entregas/VALIDACAO-APK-0.1.4.md). **Nenhum aparelho/emulador estava conectado; instalação, percepção da animação, toque e partida em Android não foram executados.**

## Versão anterior — APK 0.1.3: cartas no lugar das listas, áudio 16-bit e mestre local

A versão **0.1.3** refina a apresentação e a interação, preservando GDD 5.0, regras `5.0-B.1`, IDs, donos e confirmação única:

- **Encaixe direto na mão.** Soltar em M, tocar M com uma carta selecionada ou usar Mover abre pontos de encaixe no leque, sem lista de nomes de posições. Arrastar sobre a mão abre espaço visual. O custo aparece antes do encaixe; só a posição escolhida vira comando.
- A própria mão mostra a **prévia do plano**, com cartas movidas/fundidas e cartas jogadas recolhidas na faixa. Tudo vem de `GameEngine.preview`; Vida dos inimigos e o estado confirmado só mudam após **Lutar**. Tocar um espaço ocupado desfaz a ação e recompõe a prévia.
- A reprodução recupera a carta pelo ID físico quando falta o nome da habilidade nos metadados de movimento. Artes ficam maiores e visíveis no impacto; suporte também exibe sua carta. A mão não jogada do parceiro continua protegida.
- **Trilhas 16-bit de compositores**, gratuitas com licença conferida: Battle Theme I (HydroGene) e SNES RPG Overworld II (Emma_MA); menu de KillaMaaki e efeitos adaptados para a estética retro. Créditos dentro do APK e em [áudio](docs/audio-combate.md).
- **Mestre em português gerado localmente**, sem assinatura: sete falas curtas, legendas por frase com tempos medidos e imagens com movimento suave ligado à reprodução. Voz, música e efeitos têm controles separados. Texto completo e consequências mecânicas continuam acessíveis.
- Build, testes e limites em [validação 0.1.3](entregas/VALIDACAO-APK-0.1.3.md). **Instalação, toque, audição e partida em Android não foram executados: nenhum aparelho/emulador estava conectado.**

Arquivos:

- [APK 0.1.3 debug assinado](entregas/ressonancia-0.1.3-debug.apk) e [checksum](entregas/ressonancia-0.1.3-debug.apk.sha256).
- [Instalação e teste rápido](entregas/LEIA-ME-INSTALACAO.md).
- [Amostra da voz com trilha](entregas/previa-mestre-0.1.3.mp3), [origem dos áudios](docs/audio-combate.md) e [registro de créditos](docs/audio-credits-0.1.3.json).

As versões anteriores e seus registros foram preservados. O pacote e o certificado debug são mantidos para atualização; instalação/atualização precisa ser conferida no aparelho. O app não gera voz nem faz downloads durante o jogo: somente os áudios prontos estão no APK.

Para compilar e verificar no Windows PowerShell:

```powershell
$env:JAVA_HOME = "$PWD\.tooling\jdk-21.0.12.1+1"
$env:ANDROID_HOME = "$PWD\.tooling\android-sdk"
$env:ANDROID_USER_HOME = "$PWD\.tooling\android-user"
$env:GRADLE_USER_HOME = "$PWD\.tooling\gradle-user"
.\android\gradlew.bat -p android :core:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --offline --no-daemon --console=plain
```

O provisionamento inicial continua em `scripts/bootstrap-android.ps1`. Para refazer as falas, leia [áudio](docs/audio-combate.md).

### Testes de regressão no GitHub

O fluxo **Regressão Android** roda a cada envio à `main` e pode ser disparado manualmente na aba Actions. Em um ambiente com JDK 21 e Android SDK 36, execute as mesmas verificações a partir da raiz do projeto:

```powershell
.\android\gradlew.bat -p android :core:test :server:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin --no-daemon --console=plain
```

A rotina executa os testes JVM do motor, do servidor e do app, incluindo as referências de comportamento do motor. Ela também compila os testes instrumentados, cuja execução exige um emulador ou aparelho. Os relatórios XML ficam disponíveis na execução do fluxo. APKs, mídias de validação e arquivos de assinatura ficam nas pastas locais.

## Documentos e prioridade

| Documento | Papel |
|---|---|
| [GDD 5.0](game_design_document.md) | Fonte vigente de produto, escopo e regras. D = direção; B = base implementável; T = teste; F = futuro. |
| [Primeiro APK](INICIO_DESENVOLVIMENTO_ANDROID.md) | Contrato técnico de implementação e entrega. |
| [Jornada 0.3.0](docs/jornada-0.3.0.md) | Especificação vigente da jornada (`5.0-J.1`): atos, níveis, bênçãos, deck e Diamantes. |
| [Jornada 0.3.0 — calibração](docs/jornada-0.3.0-calibracao.md) | Números calibrados por simulação, metas e limites. |
| [Bot na Ponte — 0.1.12](docs/bot-ponte-0.1.12.md) | Coordenação do sinal, regressões e comparação da estratégia em seeds reservadas. |
| [Validação do APK 0.1.11](entregas/VALIDACAO-APK-0.1.11.md) | Dano efetivo, excesso, retomada, investigação de Kael e verificações executadas. |
| [Validação do APK 0.1.9](entregas/VALIDACAO-APK-0.1.9.md) | Propagação do acabamento pintado, capturas e resultados executados. |
| [Arte da UI e prompts](docs/arte-ui-0.1.9.md) | Materiais incorporados e uso nos componentes compartilhados. |
| [Validação do APK 0.1.8](entregas/VALIDACAO-APK-0.1.8.md) | Cards, dicas contextuais, salvamento do aprendizado e testes executados. |
| [Design system e dicas](docs/design-system-cartas-e-dicas.md) | Materiais, componentes, referências e relação das dicas com o GDD 5.0. |
| [Validação do APK 0.1.7](entregas/VALIDACAO-APK-0.1.7.md) | Tema completo, molduras, seleção, testes no emulador e limites. |
| [Validação do APK 0.1.6](entregas/VALIDACAO-APK-0.1.6.md) | Preparo por alvo, área de toque do leque, design system, testes no emulador e limites. |
| [Guia de Instalação](entregas/LEIA-ME-INSTALACAO.md) | Passo a passo para instalar e atualizar o APK 0.1 no Android. |
| [Arte](direcao_de_arte.md) | Estilo e referências, com leque de seis cartas aprovado. |
| [Textos](guia_de_textos_do_jogo.md) | Vocabulário e descrições de cartas, subordinados às regras atuais. |
| [Direção do autor](direcao_produto_mestre_ia.md) | Registro da intenção, agora integrado ao GDD. |
| [Revisão de design e negócio](analises/05-revisao-design-e-negocio.md) | Diagnóstico histórico que motivou o GDD 5.0; não substitui as novas regras. |

O [GDD v4](game_design_document_v4.md), o [GDD original](game_design_document_shonen_co_op_card_rpg.md), a proposta de quatro cartas e os pareceres anteriores são históricos. Não usá-los para reintroduzir monetização exclusivamente cosmética, quatro cartas, a passiva fixa antiga ou cancelamento automático de Especial por redução de Carga.

## Primeiro teste

A versão 0.1.20 equipa Impacto do Alvorecer no lugar de Corte Solar e aplica a moldura/medalhão/título aprovados, mantendo os demais parâmetros B.3, Ponte/U e progresso local. O idle dos lobos permanece parado. Consulte o registro de validação para os testes executados. Cenários preparados ficam separados das métricas e recompensas naturais. O arco continua offline: solo com bot ou dupla no mesmo aparelho, duas rotas, fogueira, Kael, salvamento e exportação. Saves B.3 e anteriores ficam preservados e exigem nova aventura explícita para testar T.1; o relatório anterior continua exportável. IA conectada, anúncios e cobrança real entram em etapas futuras. A dupla remota (0.2.0) e os Diamantes (0.3.0) vieram depois; valores B ainda precisam de playtest humano.


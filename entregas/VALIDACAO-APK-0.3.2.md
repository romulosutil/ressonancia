# Validação — Ressonância 0.3.2

28/10/2026 · pacote `br.com.ressonancia.prototype` · versionCode 34 · Android mínimo API 26 · targetSdk 35 · protocolo remoto 3 (igual ao 0.3.0).

**O que mudou em relação à 0.3.1: só a arte dos heróis e de sete cartas, e a versão.** Regras, números, motor, salvamento e protocolo não foram tocados. A jornada continua `5.0-J.1`; `5.0-T.2`, `5.0-T.1` e `5.0-T.3-cand4` continuam como na 0.3.0.

- **Retratos de Rhen e Ilsa**, 1024×1536 (2:3), meio corpo, rosto no terço superior, fundo de taverna ao entardecer, feitos no Google Flow a partir das folhas de modelo aprovadas (`art_rhen_retrato.jpg`, `art_ilsa_retrato.jpg`). Aprovados como finais pelo orquestrador, a pedido do autor.
- **Sete cartas-base**, 840×1080 (7:9), mesma origem: Impacto do Alvorecer, Postura do Leão, Investida Rubra (Rhen); Prisão de Cristal, Elo de Inspiração, Véu Espelhado (Ilsa); Ponte Flamejante (comum). Com isso as **13 cartas** têm arte final e `isProvisionalArt` é `false` para todas (some "Ilustração provisória").
- `WorldVisualAssets.kt`: `heroPortraitRes` aponta para os retratos novos; `heroPortraitCrop` foi recalculado para os dois heróis; o recorte especial da Prisão de Cristal (`cardArtCrop`) foi removido, e a arte de cada carta aparece inteira na janela 7:9.
- Recortes (pixels da imagem 1024×1536), medidos nas imagens (cabelo, queixo e linha dos olhos) e conferidos em recortes simulados antes de compilar:
  - Avatar redondo (`avatar = true`), quadrado centrado na cabeça: Rhen `ArtCrop(270, 190, 540, 540)` (cabelo y≈290, queixo y≈650, olhos em x≈540); Ilsa `ArtCrop(295, 95, 520, 520)` (cabelo y≈175, queixo y≈545, olhos em x≈555).
  - Escolha de herói e face do Supremo (`avatar = false`): janela larga 960×611 (1,57:1, o mais largo que a moldura de escolha assume, a 414 dp), com a cabeça nos dois terços superiores (queixo a ≈65% da altura) para a etiqueta "Escolher" não cobrir o rosto. Rhen `ArtCrop(60, 255, 960, 611)`; Ilsa `ArtCrop(64, 145, 960, 611)`. Molduras mais estreitas (360 dp, Supremo 7:9) cortam as laterais, centradas no rosto, e mantêm o topo.
  - Linha dos olhos: Ilsa ≈24% da altura da imagem; **Rhen ≈33%** (ficou mais baixa que a faixa de 22–28% pedida no guia, porque a espada sobre o ombro ocupa o topo; o recorte compensa).
- Um primeiro recorte de escolha (700×875, 4:5) foi descartado depois de ver a 414 dp: a moldura fica mais larga que alta, e queixo e boca ficavam sob a etiqueta. Foi trocado antes da entrega; todas as verificações abaixo são do build final.
- `PortraitAndAlignmentTest`: a asserção que exigia o retrato estreito do original antigo (razão < 0,5) e a igualdade retrato = carta foi trocada por: retratos de Rhen e Ilsa mantêm a proporção nativa da janela (960/611) e a arte da Prisão de Cristal é a imagem inteira em 7:9. As verificações de alinhamento, texto dentro da moldura e quadros iguais não mudaram.
- Recursos: removidos `art_impacto_alvorecer.png`, `art_elo_inspiracao.png`, `art_ponte_flamejante.png`, `art_veu_espelhado.png` (o Android não aceita dois recursos com o mesmo nome) e, por ficarem sem uso, `art_rhen_provisorio.png`, `art_ilsa_source.jpg` e `art_ilsa_provisorio.jpg`. Cópias em `.work-backups/pre-0.3.2-art/` (5,5 MB). Nenhum outro uso de arte de herói existia no app (narração, início, passe o aparelho, diário e guia não usam retrato); a tela inicial segue com `bg_tavern_heroes.jpg`.

## Entrega

- [APK debug assinado](ressonancia-0.3.2-debug.apk): **59.609.774 bytes** (a 0.3.1 tinha 62.533.892; −2.924.118 bytes), [SHA-256](ressonancia-0.3.2-debug.apk.sha256) `2d31cf30b8b6587507da344d12985d2bc10747e208bb61797713229eb11ddf0b`. O `aapt2` confirma pacote, versionCode 34, versionName 0.3.2, minSdk 26 e targetSdk 35. É o mesmo arquivo do `app-debug.apk` do build final (`cmp`).
- Certificado debug SHA-256 `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda` (`apksigner verify -v --print-certs`, "Verifies"), o mesmo das versões anteriores: atualiza por cima da 0.3.1 sem desinstalar.
- **Servidor: sem mudança.** Use o [servidor 0.3.0](ressonancia-server-0.3.0.zip). Não há zip de servidor 0.3.2.
- Evidências: [entregas/evidencias-0.3.2](evidencias-0.3.2/) (`gate-gradle.log`, `instrumented.log`, `raw/` e capturas).

## O que foi executado

| Verificação | Resultado |
|---|---|
| `BOT_DIGEST_SEEDS=200 BEHAVIOR_DIGEST_SEEDS=200 ./gradlew --offline cleanTest :core:test :server:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest` | `BUILD SUCCESSFUL` (build final) |
| JVM core | **283** testes, 2 ignorados (opt-in), 0 falhas |
| JVM servidor | **49** testes, 0 falhas |
| JVM app | **163** testes, 0 falhas |
| Emulador API 35, 360×640 dp (`wm size 720x1280`, densidade 320), classe por classe, `versionName=0.3.2` conferido antes | **30** classes, **29** aprovadas. `RemoteRoomInteractionTest` 10/10 contra o servidor local 0.3.0 (`:server:installDist`, porta 18080; parado e com dados temporários apagados depois). `PortraitAndAlignmentTest` 2/2 |
| Falha restante | `DamageAccountingPresentationTest`: "The component is not displayed" (linha 27). Já falhava com 0.2.4, 0.2.5, 0.3.0 e 0.3.1; não é regressão |
| Conferência visual no emulador | capturas em 360 e 414 dp, descritas abaixo |

**Conferência visual (capturas em [evidencias-0.3.2](evidencias-0.3.2/), lidas uma a uma):**
- **Escolha de herói** (`360-selecao-solo-rhen/ilsa.png`, `414-selecao-solo-rhen/ilsa.png`, `360-teste-selecao-herois.png`): rosto inteiro de cada herói, centrado, sem esticar; a etiqueta "Escolher"/"Seu herói" cobre o peito, não o rosto, nas duas larguras. A espada de Rhen e a luz de Ilsa aparecem parcialmente. As molduras dos dois cartões têm a mesma altura.
- **Avatares no combate** (`360-combate-1.png`, `360-combate-2-ilsa.png`, `414-combate-ilsa.png`): círculo de 35 dp com cabeça de Rhen e de Ilsa centrada, queixo e topo do cabelo dentro do círculo (ampliei o trecho do avatar para conferir).
- **Face do Supremo** (`360-teste-cartas-ilsa-supremo.png`, da captura do `PortraitAndAlignmentTest`): o retrato de Ilsa aparece em close, rosto e trança visíveis; o ícone de função, no canto superior esquerdo, cobre só fundo e um trecho do cabelo.
- **Coleção e loja**, abas Rhen e Ilsa (`360-colecao-*`, `414-colecao-*`): as 12 cartas de herói aparecem com a arte nova, inteiras, sem esticar; o ícone de função não cobre rosto nem efeito. A Ponte Flamejante aparece no deck e na mão.
- **Montar deck** (`360-deck-rhen/ilsa.png`, `360-deck-jornada-rhen.png`, `414-deck-rhen.png`): miniaturas das 13 cartas com rosto e efeito legíveis, inclusive a Ponte Flamejante (mãos e chama).
- **Mão no combate** (`360-combate-1.png` Rhen com Investida Rubra, Ponte Flamejante, Impacto do Alvorecer e Postura do Leão; `360-combate-2-ilsa.png` e `414-combate-ilsa.png` Ilsa com Prisão de Cristal, Ponte Flamejante, Elo de Inspiração e Véu Espelhado): na parte esquerda visível de cada carta sobreposta, rosto e gesto aparecem; o efeito à direita (cristal, véu) fica na carta de cima, como já previsto no guia de assets.
- **Tela inicial** (`360-inicio.png`, `414-inicio.png`): continua com `bg_tavern_heroes.jpg`.
- **Passe o aparelho** (`360-passe-o-aparelho.png`) e **seleção de dupla** (`360-selecao-dupla.png`): não usam retrato; nada a mudar. As cenas da jornada (`Taverna do Elo`) usam fundo e sprites de inimigos, sem retrato de herói; o retrato só aparece na escolha de herói, nos avatares e na face do Supremo.
- Como chegar às telas: o perfil do aparelho de teste (`ressonancia_collection_v1.json`) foi temporariamente trocado por um com as 12 cartas de herói desbloqueadas, para a coleção mostrar tudo; jornadas novas (solo como Rhen, solo como Ilsa e dupla no mesmo aparelho) foram iniciadas pela UI até a primeira mão ou a tela de passe. O perfil e o save originais do emulador foram restaurados por arquivo depois, e a tela voltou a 828×1472, densidade 320.

## O que não foi feito

- **Nenhuma partida com pessoas e nenhum telefone físico.** Só emulador.
- Sem partida completa nesta versão: a jornada foi aberta até a mão do primeiro combate (ato 1), em solo como Rhen e como Ilsa, e até a tela de passe no modo dupla. Dupla remota não foi jogada na UI (só `RemoteRoomInteractionTest`).
- A face do Supremo com o retrato novo foi vista só na captura do teste, não numa partida (o medidor de Supremo não foi enchido no emulador). Telas da jornada que mostram arte de carta (bênção, empréstimo) não foram abertas.
- Lint, TalkBack, fonte a 130% e 320 dp não verificados.
- Atualização sobre a 0.3.1 com save preservado: o APK foi instalado com `adb install -r` e o save existente continuou abrindo ("Continuar aventura" com a jornada anterior), mas o save e o perfil foram sobrescritos e restaurados por arquivo durante a conferência visual. A assinatura é a mesma.
- Segue pendente: fundos dos atos 2, 3 e 4 e Sentinela Ancestral (ainda usa a arte da Lasca), mapa de Solvarra, e compressão de `bg_tavern_heroes.jpg` (2,6 MB).
- Nada foi publicado em loja e nenhuma cobrança foi criada.

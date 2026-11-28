# Validação — Ressonância 0.3.1

28/10/2026 · pacote `br.com.ressonancia.prototype` · versionCode 33 · Android mínimo API 26 · targetSdk 35 · protocolo remoto 3 (igual ao 0.3.0).

**O que mudou em relação à 0.3.0: só a arte de seis cartas e a versão.** Regras, números, motor, salvamento e protocolo não foram tocados. A jornada continua `5.0-J.1`; `5.0-T.2`, `5.0-T.1` e `5.0-T.3-cand4` continuam como na 0.3.0.

- Seis ilustrações novas, 840×1080 (7:9), feitas no Google Flow a partir das folhas de modelo dos heróis: Lâmina Ascendente, Brado Rubro e Corte Solar (Rhen); Lança de Cristal, Nevasca Fina e Geada Protetora (Ilsa). Prompts e fluxo: [lote 1](../assets-staging/herois/PROMPTS-LOTE-1.md), [lote 2](../assets-staging/herois/PROMPTS-LOTE-2.md) e [guia de assets](../docs/guia-assets-google-flow.md). Aprovadas como finais pelo orquestrador, a pedido do autor.
- `art_corte_solar.png` (276×288) foi removida e substituída por `art_corte_solar.jpg` (o Android não aceita dois recursos com o mesmo nome). As outras cinco entraram como `art_<carta>.jpg` em `drawable-nodpi`.
- `WorldVisualAssets.kt`: as seis cartas apontam para os novos recursos; `isProvisionalArt` passou a `false` para elas (some o aviso "Ilustração provisória" no detalhe); o recorte especial de retrato da Ilsa (`cardArtCrop`) ficou só para a Prisão de Cristal. A arte aparece inteira na janela 7:9, recorte padrão alinhado ao topo. Postura do Leão, Investida Rubra e Prisão de Cristal continuam com arte provisória.

## Entrega

- [APK debug assinado](ressonancia-0.3.1-debug.apk): **62.533.892 bytes**, [SHA-256](ressonancia-0.3.1-debug.apk.sha256) `3c1d3a4eb78dccd459162fbe5bd25fbd7fa5bcda2e06fa652e787797067ab7b8`. O `aapt2` confirma pacote, versionCode 33, versionName 0.3.1, minSdk 26 e targetSdk 35.
- Certificado debug SHA-256 `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda` (`apksigner verify --print-certs`), o mesmo das versões anteriores: atualiza por cima da 0.3.0 sem desinstalar.
- **Servidor: sem mudança.** Use o [servidor 0.3.0](ressonancia-server-0.3.0.zip). Não há zip de servidor 0.3.1.
- Evidências: [entregas/evidencias-0.3.1](evidencias-0.3.1/) (`gate-gradle.log`, `instrumented.log`, `raw/` e capturas).

## O que foi executado

| Verificação | Resultado |
|---|---|
| `BOT_DIGEST_SEEDS=200 BEHAVIOR_DIGEST_SEEDS=200 ./gradlew --offline cleanTest :core:test :server:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest` | `BUILD SUCCESSFUL` |
| JVM core | **283** testes, 2 ignorados (opt-in), 0 falhas |
| JVM servidor | **49** testes, 0 falhas |
| JVM app | **163** testes, 0 falhas |
| Emulador API 35, 360×640 dp (`wm size 720x1280`, densidade 320), classe por classe, `versionName=0.3.1` conferido antes | **30** classes, **29** aprovadas. `RemoteRoomInteractionTest` 10/10 contra o servidor local 0.3.0 (`:server:installDist`, porta 18080; parado e com dados temporários apagados depois) |
| Falha restante | `DamageAccountingPresentationTest`: "The component is not displayed". Já falhava com 0.2.4, 0.2.5 e 0.3.0; não é regressão |
| Conferência visual no emulador | capturas em 360 e 414 dp, descritas abaixo |

**Conferência visual (capturas em [evidencias-0.3.1](evidencias-0.3.1/), lidas uma a uma):**
- **Coleção e loja**, abas Rhen e Ilsa (`360-colecao-*`, `414-colecao-*`): as seis artes aparecem inteiras, sem esticar, com rosto e efeito legíveis na janela da carta. O ícone de função no canto superior esquerdo não cobre rosto nem efeito. Há capturas com as cartas ainda bloqueadas (rótulo "Bloqueada" sobre a arte) e depois de desbloqueadas pela loja.
- **Detalhe de carta** (`360-detalhe-lanca-de-cristal.png`, `414-detalhe-geada-protetora.png`): miniatura com a arte nova, sem o texto "Ilustração provisória".
- **Montar deck** (`360-deck-*`, `414-deck-ilsa.png`): miniaturas quadradas mostram o rosto de cada herói e o efeito principal; legíveis.
- **Mão no combate** (`360-combate-mao-1.png` Rhen com Brado Rubro e Lâmina Ascendente; `360-combate-mao-2.png` e `414-combate-mao-ilsa.png` Ilsa com Lança de Cristal, Nevasca Fina e Geada Protetora): na parte esquerda visível de cada carta sobreposta, rosto e gesto aparecem. A ponta da lança de cristal e boa parte do véu da Geada ficam à direita e aparecem só na carta de cima ou quando a carta está sozinha; é a limitação já prevista no guia de assets.
- Como chegar às cartas: fixture do emulador. O perfil do aparelho de teste (`ressonancia_collection_v1.json`) recebeu temporariamente 400 ◆; as seis cartas foram compradas pela loja da própria UI, os decks montados na tela de deck e uma jornada solo nova foi iniciada como Rhen e como Ilsa. O perfil e o save originais do emulador foram restaurados depois. Nenhuma regra mudou.

## O que não foi feito

- **Nenhuma partida com pessoas e nenhum telefone físico.** Só emulador.
- Sem partida completa nesta versão: a jornada foi aberta até a mão do primeiro combate (ato 1), em solo, como Rhen e como Ilsa. Dupla no mesmo aparelho e dupla remota não foram jogadas na UI.
- Lint, TalkBack, fonte a 130% e 320 dp não verificados.
- Atualização sobre a 0.3.0 com save preservado: não verificada de forma deliberada (a instalação foi `adb install -r`, mas o save do emulador foi sobrescrito e restaurado por arquivo durante a conferência visual). A assinatura é a mesma.
- Segue pendente: arte final de Postura do Leão, Investida Rubra e Prisão de Cristal; Sentinela Ancestral ainda usa a arte da Lasca; fundos dos atos e mapa.
- Nada foi publicado em loja e nenhuma cobrança foi criada.

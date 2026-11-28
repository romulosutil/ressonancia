# D4-R: reverificação do build corrigido da 0.7.0-beta.2 (versionCode 50)

Data: 2026-11-26. Ambiente: **emulador** `emulator-5554` (AVD `ressonancia_api36`, API 36, 1080×2400, 420 dpi). Nada aqui foi feito em aparelho físico. Não mudei código, não rodei Gradle e não enviei nada à Play Console nem à internet.

Artefato verificado: `.tooling\d4-frozen\fix\app-release.aab`. A partir dele gerei `release-universal.apk`, com SHA-256 `9f2c64d538fb7b9cd8405a98dca05d925558654aa3cc6f04ec31971c4e86a679` (34.417.491 bytes).

Evidências: `R-reverificacao\` (prefixos RA, RE, RF1, RF3, RD, RG).

## Os dois bloqueios da D4

| Bloqueio | Situação no build corrigido |
|---|---|
| 1. Crash `LayoutNode should be attached to an owner` na captura longa | **Resolvido na janela principal.** O sistema não oferece mais "Capture more" nas telas da activity. O logcat registra `ScrollCapture: No scrollable targets found in window [...MainActivity]`. Com a semente 303 houve 0 crash, 0 ANR e 0 FATAL. **Risco residual:** os diálogos (detalhe de carta) ainda oferecem "Capture more". Fiz 6 capturas longas com diálogo aberto e nenhuma derrubou o app. Como o crash original era intermitente, isso não prova que ele não volte nos diálogos. |
| 2. Palavra partida ou rótulo truncado com fonte 1,3 e 1,5 a 360 dp | **Resolvido em todos os itens apontados:** "Montar deck", "Desbloquear 40◆", selo "Alternativa", "Despertar Rubro", "Impacto do Alvorecer" e "Bronze". Encontrei dois truncamentos menores fora da lista original, ambos só com fonte 1,5 (defeitos 2 e 3 abaixo). |

## Tabela

| Item | Comando | Resultado | Evidência | Categoria |
|---|---|---|---|---|
| R-A hash do .aab | `Get-FileHash` | `52d43a31fb49e7985b9ef5f3e072392fb958993fe5511450c53569ada36a818a`, 37.180.027 bytes. Confere com `SHA256SUMS.txt` | `RA-01-hashes.txt` | compilado |
| R-A jarsigner | `jarsigner -verify -verbose -certs app-release.aab` | `jar verified.` com `CN=Ressonancia Studio, O=Ressonancia, L=Sao Paulo, ST=SP, C=BR`. SHA256withRSA, chave de 4096 bits, válido até 2054. Os avisos (cadeia autoassinada, sem carimbo de tempo, "signed in JarFile but not in JarInputStream") são os mesmos 230 do `A-jarsigner.txt` anterior | `RA-02-jarsigner.txt` | compilado |
| R-A APK universal | `bundletool build-apks --mode=universal` com a chave de upload. As senhas foram passadas por `file:` temporário, apagado logo depois | exit 0. O `.apks` contém `toc.pb` e `universal.apk`. `release-universal.apk` tem SHA-256 `9f2c64d5…c4e86a679` e 34.417.491 bytes | `RA-03-bundletool.txt`, `RA-01-hashes.txt` | compilado |
| R-A apksigner | `apksigner verify --verbose --print-certs` | Verifies (v2 e v3). Certificado SHA-256 `dcb654a9e9485ced90202ff56ba1e0b6a405b2b0112bc00eb8766b40c0736bcf` | `RA-04-apksigner.txt` | compilado |
| R-A aapt2 | `aapt2 dump badging` / `permissions` | `br.com.ressonancia.game`, versionCode 50, `0.7.0-beta.2`, target 36, min 26, ícone `mipmap-anydpi-v21/ic_launcher.xml`. A única permissão é `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. **Não há INTERNET** | `RA-05-aapt2-badging.txt`, `RA-06-aapt2-permissions.txt` | compilado |
| R-A mapping | extraí `BUNDLE-METADATA/.../proguard.map` do .aab | SHA-256 `a738f906…a4c9`, 48.179.133 bytes. É idêntico ao `mapping.txt` | `RA-07-mapping.txt` | compilado |
| R-A senhas nos logs | busca programática pelos valores, sem imprimi-los | 0 ocorrências em 88 arquivos `.txt/.xml/.md`. Nenhum `.tmp` ficou no scratchpad | `RA-08-busca-senhas.txt` | compilado |
| R-E estado antes | `adb root`, depois `sha256sum` dos arquivos de save e captura da tela | O release instalado era o build antigo da 50 (base.apk `97b31178…`, igual ao `release-universal.apk` anterior). Estado: 10◆, técnica comprada `card:despertar_rubro`, deck Rhen = Golpe de Forja, Muralha Rubra e Despertar Rubro; deck Ilsa = Véu Espelhado, Agulha de Cristal e Elo de Ressonância. Save "attempt_3", Rhen 68/80, Ilsa 36/60 | `RE-01..02-*.png`, `RE-03-save-antes.txt` | instalado |
| R-E instalação por cima | `adb install -r fix\release-universal.apk` | `Success`. Continua versionCode 50, `0.7.0-beta.2`. `firstInstallTime` mantido, `lastUpdateTime` novo. base.apk no aparelho = `9f2c64d5…` | `RE-04-install.txt` | instalado |
| R-E save intacto | `sha256sum` logo após instalar e de novo após abrir | Os 6 arquivos de dados (save, coleção, .bak, relatório, exports) têm hash idêntico antes da instalação, depois dela e depois de abrir o build novo. Na tela: 10◆, "Continuar aventura" com a mesma tentativa e a mesma Vida, Despertar Rubro "Na coleção", decks iguais | `RE-05..10-*.png` | jogado |
| R-E natureza | | Troquei o build pelo de **mesma versionCode (50) e mesma chave**. Isso não é atualização de versão. A atualização 49→50 não pôde ser repetida porque o APK 49 não existe mais | | instalado |
| R-F1 Coleção | `input keyevent KEYCODE_SYSRQ` | A prévia mostra só "Share" e "Edit", **sem "Capture more"**. Logcat: `No scrollable targets found`. Sem FATAL | `RF1-01..02-*.png`, `RF1-02-logcat-colecao.txt` | jogado |
| R-F1 Montar deck | idem | Igual: sem "Capture more", `No scrollable targets found`, sem FATAL | `RF1-03-*` | jogado |
| R-F1 diálogo (detalhe de carta, fonte 1,5) | SYSRQ, depois toque em "Capture more" | **"Capture more" aparece** (`ScrollCapture: connected to window`). A captura longa termina (`LongScreenshot h=1359`). App vivo, sem FATAL | `RF1-04..06-*` | jogado |
| R-F1 corrida no diálogo | 5× (detalhe aberto, SYSRQ, "Capture more", BACK após ~300 ms) | 5 conexões, 10 `Completed: LongScreenshot`, 0 FATAL, 0 `LayoutNode`. O mesmo pid (3903) do começo ao fim | `RF1-07-*` | jogado |
| R-F1 monkey 303 | abertura pelo launcher, depois `monkey -p ... --pct-syskeys 0 --throttle 40 -s 303 -v 10000` | `Events injected: 10000`, `Monkey finished`. 0 CRASH, 0 ANR, 0 FATAL. Duas capturas de tela disparadas no meio, ambas com `No scrollable targets found`. O pid não mudou. Duração de 124 s (a D4 levou 453 s com o mesmo comando; o estado inicial do app era diferente) | `RF1-08-*` | jogado |
| R-F3 360 dp, fonte 1,0 | `wm density 480`, `font_scale 1.0` | Igual às capturas `F3-360dp-f10-*` (Montar deck idêntico). A loja ganhou o cabeçalho "Técnicas" | `RF3-f10-*` | jogado |
| R-F3 fonte 1,3 | `font_scale 1.3` | Nenhuma palavra partida nem rótulo truncado na Coleção (Rhen e Ilsa), na loja, no detalhe ("Bronze" inteiro), no Montar deck (selos "Alternativa", "Despertar Rubro", "Impacto do Alvorecer") e no combate | `RF3-f13-*` | jogado |
| R-F3 fonte 1,5 | `font_scale 1.5` | Os itens da D4 estão corrigidos: "Montar deck", "Desbloquear 40◆", "Alternativa", "Despertar Rubro", "Impacto do Alvorecer" (fonte menor, inteiro), "Bronze", "Desbloquear · 40◆" no detalhe. Abas "Rhen · / 3/7" quebram no separador, sem partir palavra. **Defeitos novos 2 e 3** (abaixo) | `RF3-f15-*` | jogado |
| R-F3 combate a 1,5 | Continuar, depois "Sou Rhen" | Inimigos, vida, mão e "Lutar · 2" legíveis. O chip "Mover / Desfazer" aparece como "Desfaze" (defeito 3) | `RF3-f15-11-combate.png` | jogado |
| R-F3 restauração | `font_scale 1.0`, `wm density reset` | densidade física 420 sem override, fonte 1.0 | `RF3-99-restaurado.txt` | instalado |
| R-D abertura e combate | abertura pelo launcher, Continuar, "Sou Rhen", "Lutar · 2 ações" | O turno 1 resolveu com playback (FUSÃO · Prata), "Sequência concluída: 27 em Vida". Eco-Lobo 63/90, Rhen 68/80, Ilsa 48/60, depois "Próximo turno" → Turno 2. O plano de Ilsa já vinha confirmado no save (deixado pelo monkey). Só joguei a vez de Rhen | `RD-01..06-*.png` | jogado |
| R-D artes novas | Coleção, aba Técnicas, detalhe de cada carta | Cruz do Amanhecer, Guarda Larga e Dragão do Crepúsculo correspondem visualmente a `art_cruz_do_amanhecer.jpg`, `art_guarda_larga.jpg` e `art_dragao_do_crepusculo.jpg` (comparação a olho) | `RD-08..10-*.png` | jogado |
| R-D Sobre/Privacidade | Mais, depois "Sobre e privacidade" | "Ressonância · v0.7.0-beta.2", "Código da versão: 50 · Regras da jornada: 5.0-J.4" e o texto de privacidade offline | `RD-11..12-*` | jogado |
| R-D itens de teste ausentes | Mais, Opções, Nova jornada, Treinar combos; busca nas árvores de UI | **Não aparecem** "Dupla online · teste local", interruptores de teste nem campo de semente. Opções tem apenas preferências do jogador. "Treinar combos · Cenários de teste" continua no menu como modo de treino do jogador, sem campo de semente | `RD-11`, `RD-13..15-*` | jogado |
| R-D logcat da sessão | `logcat -d` | 0 FATAL EXCEPTION, 0 ANR, 0 `E AndroidRuntime` | `RD-00-sessao.txt`, `RD-16-logcat-sessao.txt` | jogado |
| R-G partida a frio | 3× (`force-stop`, depois `am start -W ... MainActivity`) | COLD com TotalTime de 757, 751 e 811 ms. **Mediana 757 ms** | `RG-01-am-start-frio.txt` | instalado |

## Defeitos

| # | Severidade | Defeito | Reprodução e evidência |
|---|---|---|---|
| 1 | Risco residual (não bloqueante pelo que medi) | A proteção da captura longa vale para a janela da activity, mas não para os diálogos. Com o detalhe de carta aberto, o sistema ainda oferece "Capture more" e conecta a captura ao app. Em 6 tentativas não houve crash, mas o crash original era intermitente (1 vez em ~42 mil eventos). | Fonte 1,5, Coleção, tocar numa carta, captura de tela, "Capture more". `RF1-05-*`, `RF1-06-*`, `RF1-07-*`. Sugestão: aplicar a mesma proteção às janelas de diálogo. |
| 2 | Menor | A 360 dp com fonte 1,5, na aba Ilsa da Coleção, a legenda "Alternativa a Agulha de Cristal" aparece cortada com reticências ("Agulha de Cris…") em Lança de Cristal e Nevasca Fina. Não parte palavra, mas trunca o rótulo. A 1,3 o texto aparece inteiro. A D4 não capturou essa aba, então não sei dizer se o defeito é novo ou antigo. | `RF3-f15-09-colecao-ilsa-tecnicas.png` (comparar com `RF3-f13-09-*`) |
| 3 | Menor | No combate, a 360 dp com fonte 1,5, o chip "Mover / Desfazer" mostra "Desfaze". A 1,3 aparece inteiro. A captura antiga do combate não mostrava esse chip. | `RF3-f15-11-combate.png` (comparar com `RF3-f13-11-combate.png`) |
| 4 | Não bloqueante (já registrado na D4) | A tela inicial continua mostrando o ID interno e uma Vida que contradiz o texto: "Nova tentativa (attempt_4) com Vida cheia." junto de "Rhen 68/80 · Ilsa 48/60". | `RD-07-volta-inicio-ui.xml`, `RE-01-antes-abertura-ui.xml` (attempt_3) |
| 5 | Cosmético (sistema) | A captura longa do diálogo sai com fundo transparente e o texto fica pálido. É efeito de capturar só a janela do diálogo. | `RF1-06-detalhe-f15-capture-more-tela.png` |

## Observações

- O monkey 303 alterou o save: a tentativa passou para attempt_4, a Vida ficou cheia e um plano parcial ficou pronto no turno 1. Diamantes (10), coleção e decks não mudaram. As capturas de R-F3 e R-D partem desse estado.
- `ressonancia_collection_v2.json` registra a compra de Despertar Rubro com `"charged": 20`, mas a loja mostra 40◆ para as outras técnicas. A compra é do build antigo. Não investiguei se o preço mudou entre builds.
- Para tocar numa carta de diálogo, entrei uma vez no Montar deck sem querer e desmarquei Golpe de Forja. Marquei de novo e saí sem confirmar (`RF1-04a-*`). O deck salvo não foi alterado.
- Ao final, o emulador ficou ligado com o release novo (`9f2c64d5…`, 50 / 0.7.0-beta.2) e o debug instalados, fonte 1.0 e densidade 420 sem override.

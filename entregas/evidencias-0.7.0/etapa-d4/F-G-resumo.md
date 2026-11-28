# D4 — F (robustez) e G (desempenho): resumo

Data: 2026-11-25. Trabalhador D4-F. **Ambiente: emulador**, não aparelho físico: AVD `ressonancia_api36`, API 36, 1080×2400, 420 dpi (411 dp), 4 GB, GPU `host`, sem áudio, sem janela.
Pacote testado: **release** `br.com.ressonancia.game` 0.7.0-beta.2 / versionCode 50, instalado a partir do `.aab` com bundletool. A versão foi conferida no início e no fim (`F-robustez/F-versao-final.txt`). O debug não foi usado nem desinstalado.
Nenhum código foi alterado, o Gradle não foi rodado e nada foi enviado à internet.

Categorias: **instalado** quer dizer que só se mediu o app instalado, sem jogar. **Jogado** quer dizer que houve interação de jogo (manual ou via monkey) no emulador.

## Tabela

| Item | Ambiente | Comando | Resultado | Evidência | Categoria |
|---|---|---|---|---|---|
| F1 monkey, semente 101 | emulador | `monkey -p br.com.ressonancia.game --pct-syskeys 0 --throttle 40 -s 101 -v 10000` | 10000 eventos, `// Monkey finished`. 0 CRASH, 0 ANR, 0 `FATAL EXCEPTION`. As 429 linhas E com `ressonancia` são ruído do sistema ou do emulador (detalhes abaixo). | `F-robustez/F-monkey-101.txt`, `F-logcat-101.txt`, `F1-101-tela-final.png` | jogado |
| F1 monkey, semente 202 (1ª) | emulador | idem, `-s 202` | **Abortou com ANR** no evento 4579. 0 FATAL. Motivo: `Input dispatching timed out (Application does not have a focused window)`. Classificação abaixo (C1). | `F-monkey-202.txt`, `F-logcat-202.txt`, `F1-202-dropbox-anr.txt`, `F1-202-meminfo-apos-anr.txt`, `F1-202-activities.txt` | jogado |
| F1 monkey, semente 202 (repetição, tarefa aberta pelo launcher) | emulador | idem, `-s 202` | 10000 eventos, `Monkey finished`. 0 CRASH/ANR/FATAL. Tarefa com 1 activity, PSS 297 MB. | `F-monkey-202b.txt`, `F-logcat-202b.txt`, `F1-202b-meminfo-final.txt`, `F1-202b-tarefa-final.txt` | jogado |
| F1 experimento de pilha | emulador | `am start -n` (sem categoria) e depois 3 intents de launcher; em seguida o mesmo com a raiz aberta pelo launcher | Raiz criada por `am start -n`: a tarefa cresce para sz=4 e Activities=4. Raiz criada pelo launcher: sz=1, "brought to the front". | `F1-202-experimento-pilha.txt` | instalado |
| F1 monkey, semente 303 (1ª) | emulador | idem, `-s 303` | **CRASH do app** no evento 7513: `java.lang.IllegalStateException: LayoutNode should be attached to an owner`, em `ComposeScrollCaptureCallback.onScrollCaptureImageRequest`. 1 `FATAL EXCEPTION`, 0 ANR. O monkey registrou "System appears to have crashed" porque o processo do app morreu. O system_server não reiniciou. O save sobreviveu. | `F-monkey-303.txt`, `F-logcat-303.txt`, `F1-303-crash-desofuscado.txt`, `F1-303-reabertura-apos-crash.png` | jogado |
| F1 monkey, semente 303 (repetição) | emulador | idem, `-s 303` | 10000 eventos, `Monkey finished`. 0 CRASH/ANR/FATAL. PSS final 286 MB, 1 activity. Não houve captura longa nesta execução. | `F-monkey-303b.txt`, `F-logcat-303b.txt`, `F1-303b-meminfo-final.txt` | jogado |
| F1 tentativa de reproduzir o crash | emulador | Coleção (tela estática) → `KEYCODE_SYSRQ` → "Capture more" | A captura longa terminou (`LongScreenshot ... h=4566`) **sem crash**. Não reproduzido com a tela parada. | `F1-303-repro-01/02-*.png` | jogado |
| F2 morte em 2º plano, início do turno | emulador | HOME → `am kill` → reabrir com intent MAIN/LAUNCHER | O 1º `am kill`, logo após o HOME, **não matou** (o processo seguia "previous"). O 2º, depois de ~5 s, matou (`pidof` vazio). O app reabre a frio (2096 ms) na tela **inicial**, não direto no combate. Em "Continuar aventura" → "Sou Rhen" tudo bate: Turno 2, Rhen 68/80, Ilsa 56/60, lobos 58/90 e 90/90, mesma mão de 6 cartas, 3 ações. | `F2-processo.txt`, `F2-01-antes-*.png/xml`, `F2-03/04-depois-*` | jogado |
| F2 morte em 2º plano, meio do turno | emulador | 1 ação planejada (Muralha Rubra em Rhen, mão de 5) → HOME → `am kill` (matou na 1ª) → reabrir | Volta à tela inicial. Depois de Continuar → Rhen, **a ação planejada persiste** ("Ação 1, Muralha Rubra, Rhen", "Lutar · 1 ação", 2 ações disponíveis), com vidas iguais. | `F2-05-meio-turno-antes.png`, `F2-06/07-*` | jogado |
| F3 360 dp, fonte 1.0 | emulador, `wm density 480` | capturas de loja/técnicas, detalhes, montar deck, combate | Sem corte relevante. Os nomes no leque da mão aparecem encobertos ("Ponte Fl", "Muralh"), mas isso também acontece em 411 dp: é o desenho do leque e o nome completo aparece ao selecionar. O detalhe da carta rola até o fim. | `F3-360dp-f10-*` | jogado |
| F3 360 dp, fonte 1.3 | idem + `font_scale 1.3` | idem | **Quebras e cortes**: botão "Mont/ar/deck" na Coleção. Rank "Bronz/e" nos detalhes. Em Montar deck, o selo "Alternativ" e os nomes "Impacto do Alvor…" e "Desperta/r Rubro" aparecem cortados ou quebrados. O combate está OK (o botão vira "Passar"). | `F3-360dp-f13-*` | jogado |
| F3 360 dp, fonte 1.5 | idem + `font_scale 1.5` | idem | Os mesmos problemas, piores: botão de compra **"Desbloquea/r 40◆"** na loja de técnicas. Montar deck: "Alternati", "Impacto do Alv…", "Investid/a Rubra", "Despert/ar Rub…". Abas "Rhen ·/3/7". Combate legível: vidas, intenções e botões sem corte. | `F3-360dp-f15-*` | jogado |
| F3 restauração | emulador | `font_scale 1.0`, `wm density reset` | font_scale=1.0, sem override de densidade (420). | `F3-restaurado.txt` | — |
| F4 animações do sistema em 0 | emulador | as 3 escalas em 0 + Despertar Rubro em combate | O cut-in "Rhen · Bronze / Despertar Rubro" aparece inteiro e sem animação, por ~0,4 s no vídeo (o código prevê 700 ms; provável atraso de quadro do emulador). O fluxo seguiu até "Sequência concluída / Próximo turno" em ~4 s, sem travar. | `F4-cutin-anim0.mp4`, `F4-cutin-anim0-quadro-cutin.png`, `F4-cutin-anim0-faixa-10fps.png`, `F4-cutin-anim0-contato.png`, `F4-opcoes-movimento.png` | jogado |
| F4 restauração | emulador | as 3 escalas em 1 | 1/1/1 | `F4-escalas-restauradas.txt` | — |
| G1 partida a frio 5× | emulador | `am force-stop` + `am start -W -n …/MainActivity` | TotalTime: 3855, 3470, 2202, 2854, 2976 ms. **Mediana 2976 ms** (WaitTime: mediana 2984 ms). Abaixo de 5 s. | `G-desempenho/G1-partida-a-frio.txt` | instalado |
| G2 memória em combate | emulador | `dumpsys meminfo` (combate aberto, logo após reabrir) | TOTAL PSS 116.647 KB, Java Heap 5.940 KB, Native Heap 96.332 KB, Graphics 0 KB (o emulador com GPU do host não contabiliza). Depois de 10000 eventos de monkey, numa sessão longa: PSS ~286–297 MB, com bitmaps de ~229–233 MB, 1 activity. | `G2-meminfo-combate.txt`, `F1-202b/303b-meminfo-final.txt` | jogado |
| G3 quadros | emulador, GPU do host | `dumpsys gfxinfo … reset` + jogo + `dumpsys gfxinfo` | ~3 min de combate: 1498 quadros, janky 71,43%, p50 250 / p90 300 / p95 350 / p99 400 ms. 60 s de toques às cegas: 176 quadros, 96,59%, p50 200 / p90 1000 / p95 1350 / p99 1500 ms. Combate parado por 10 s: 84 quadros, 79,8%, p50 200 ms. **Referência**: o app Configurações do próprio emulador dá 98,5% janky e p50 150 ms. Esses números medem o emulador e **não representam aparelho**. | `G3-*.txt`, `G3-01-apos-60s-combate.png` | jogado |

## Classificação dos ANRs e do crash

**C1, ANR da semente 202 (1ª execução). Não é a assinatura do emulador. É falta de memória provocada pela forma como o teste abriu o app.**
- Thread principal: `Runnable`, em recomposição do Compose. Desofuscado: `material3.SurfaceKt$Surface$2.<init>` ← `RippleDefaults` ← `ButtonKt$Button$3` ← `ComposerImpl` ← `Recomposer` ← `Choreographer.doFrame`. A RenderThread estava ociosa (`waitForWork`), **não** em `qemu_pipe_read`/`eglSwapBuffers`.
- O processo tinha **RSS de 1,33 GB e 1,93 GB em swap**, com 79 Activities, 87 ViewRootImpl e 966 bitmaps (2,98 GB). O sistema estava em thrash: kswapd 63%, GC do system_server com pausa de 607 ms e falhas de página maiores.
- Causa: a tarefa do app tinha **83 instâncias de MainActivity**. A raiz da tarefa veio do meu `am start -n` (item G1, sem categoria LAUNCHER). Cada "Switch" do monkey (intent MAIN/LAUNCHER com `0x10200000`) não casava com a intent raiz e empilhava uma nova instância: 62 na semente 101 e 23 na 202. O experimento de pilha confirma isso. Com a raiz aberta pelo launcher, a tarefa fica com 1 activity, e a repetição da semente 202 terminou limpa.
- Conclusão: o ANR é atribuível ao app em execução (a thread principal estava em código de UI do app, sob pressão de memória do próprio processo). O gatilho, porém, é um artefato do teste: um jogador que abre pelo ícone ou pelos recentes não empilha instâncias. Fica como **não bloqueante**, com uma observação: cada instância custa ~25–37 MB e o manifesto não define `launchMode`. Uma intent externa diferente (atalho ou deep link futuro) repetiria o problema.
- ANR anterior (16:02, do trabalhador anterior, pid 19235), presente no mesmo dropbox: a RenderThread está em `read ← qemu_pipe_read ← rcCreateSyncKHR_enc ← eglSwapBuffers` (`libEGL_emulation`). **Assinatura do emulador**, confirmada.

**C2, crash da semente 303 (1ª execução). Crash do app, bloqueante pelo critério.**
- `IllegalStateException: LayoutNode should be attached to an owner` na thread principal, dentro de `androidx.compose.ui.scrollcapture.ComposeScrollCaptureCallback.onScrollCaptureImageRequest` → `NodeCoordinator` → `LayoutNodeKt.requireOwner`.
- Sequência no logcat: o monkey disparou uma captura de tela (17:21:11). A SystemUI conectou a captura com rolagem ("Capture more") à MainActivity (17:21:13). 11 s depois, o app caiu (17:21:24.9). Hipótese: um nó rolável saiu da composição enquanto a captura longa ainda pedia imagens. Compose BOM 2024.10.01. Vale verificar se uma versão mais nova do Compose corrige isso; é hipótese, não verifiquei.
- Reprodução: não repetiu na repetição da semente 303 (que não abriu captura longa), nem na tentativa manual com a Coleção parada. É **intermitente** e depende de corrida.
- Passos prováveis para reproduzir: numa tela rolável que muda sozinha (playback ou transição), tirar print (Power+Volume ou `KEYCODE_SYSRQ`), tocar em "Capture more" e deixar a tela mudar durante a captura.
- Save: preservado. A reabertura a frio mostrou "Continuar aventura" sem perda.

## Defeitos

| # | Severidade | Defeito | Reproduzir |
|---|---|---|---|
| 1 | **Bloqueante** (crash) | O app fecha com `IllegalStateException` do Compose durante a captura de tela longa ("Capture more"). Visto 1 vez em ~42 mil eventos de monkey (5 execuções); não reproduzido de forma determinística. | Ver C2. Evidência: `F1-303-crash-desofuscado.txt`. |
| 2 | **Bloqueante pelo critério** "texto cortado no fluxo principal", mas só com fonte ≥ 1,3 em tela de 360 dp | Em Montar deck, nomes de carta são elididos ou quebrados no meio da palavra ("Impacto do Alv…", "Despert/ar Rub…") e o selo "Alternativa" fica truncado ("Alternati"). Na loja, o botão de compra quebra em "Desbloquea/r" (1,5) e o botão "Montar deck" em "Mont/ar/deck" (1,3 e 1,5). | `adb shell wm density 480`, `settings put system font_scale 1.3` (ou 1.5) → Coleção e loja → rolar até Técnicas; depois Montar deck. Evidências: `F3-360dp-f13-02/06/07*.png`, `F3-360dp-f15-03/06/07*.png`. |
| 3 | Não bloqueante | O rank quebra em "Bronz/e" na coluna "Efeito por rank" do detalhe da carta (1,3 e 1,5 em 360 dp). | Mesmo ambiente → tocar numa técnica. `F3-360dp-f13-04*.png`. |
| 4 | Não bloqueante (texto interno na release) | A tela inicial mostra "Nova tentativa (**attempt_2**) com Vida cheia." junto de "Rhen 22/80 · Ilsa 2/60". O texto expõe um ID interno e contradiz a vida exibida. A origem é `JourneyDirector.kt:1229` e `AdventureEngine.kt:663`. | Perder um combate e voltar à tela inicial. `F1-303-reabertura-apos-crash.png`. |
| 5 | Não bloqueante (jargão interno) | A loja de técnicas diz "Técnicas aprovadas na **paridade** … emprestadas nas jornadas **5.0-J.4**". O texto é de desenvolvimento. | Coleção e loja → rolar até Técnicas. `F3-360dp-f10-03-loja-tecnicas.png`. |
| 6 | Não bloqueante (robustez) | Sem `launchMode`, uma intent de abertura diferente da raiz empilha novas MainActivity, cada uma com ~25–37 MB de bitmaps. Com 80 instâncias, o processo levou o emulador a um ANR (C1). | `F1-202-experimento-pilha.txt`, caso A. |
| 7 | Observação | Depois da morte do processo, o app volta à tela inicial e não ao combate. O estado se mantém íntegro, até a ação planejada. | F2. |
| 8 | Observação | O app não lê a escala de animação do sistema. Movimento reduzido é uma opção interna ("Opções → Movimento reduzido", desligada por padrão). Com o sistema em 0, o Compose encurta as animações e o cut-in continua visível por um `delay` fixo. | F4. |

## Ruído descartado no logcat (não atribuído ao app)

- `AppOps: attributionTag not declared in manifest of br.com.ressonancia.game` (system_server).
- `SurfaceFlinger: Out of order buffers detected` (composição do emulador).
- No processo do app: erros de `MediaCodec`, `AudioTrack`, `SoundPool` e `MediaPlayer` (`AudioFlinger could not create track`, `Media Quality Service not found`). O emulador roda com `-no-audio`. Não houve exceção Java associada.
- `Cancelling event (no window focus)`: teclas D-pad do monkey durante transições.

## Estado em que o emulador ficou

`emulator-5554` ligado, release 0.7.0-beta.2/50 instalado e o debug intacto.
- font_scale 1.0, densidade física 420 sem override, as 3 escalas de animação em 1.
- O monkey tinha ativado o **Não perturbe** (zen_mode=1) e baixado o brilho para 10. Restaurei zen_mode=0 e brilho=102 (padrão do Android, porque o valor original não foi registrado). O modo avião estava desligado no fim.
- `accelerometer_rotation`=1 ficou como estava; não sei o valor original.
- O monkey também salvou capturas em `/sdcard/Pictures/Screenshots`; não as apaguei.
- O save foi alterado pelo monkey. Agora é uma dupla em combate no Ato 1, com outra tentativa e a técnica Despertar Rubro ainda comprada.

# D4-D — Roteiro E2E do release em emulador (e roteiro E)

Data: 2026-11-25. Ambiente: **emulador** `emulator-5554` (AVD `ressonancia_api36`, API 36, 1080×2400, 420 dpi). Não é aparelho físico.
Build: `.tooling\d4-frozen\release-universal.apk` (bundletool a partir do `.aab`), SHA-256 `97b311782df8fa526d015be1f53fcc4b70164e9963b1cd0ed2530d5d9500bead`.
Pacote `br.com.ressonancia.game`, `versionName=0.7.0-beta.2`, `versionCode=50` (conferido com `dumpsys package` após a instalação limpa e após o `install -r`).

Instalação limpa: `adb uninstall br.com.ressonancia.game` (o pacote debug ficou), `adb install`, `firstInstallTime=14:40:29`. Abertura a frio (`am start -W`): 2555 ms.
Logcat gravado durante todo o roteiro em `D-e2e\logcat.txt`.

Como joguei: toques reais via `adb shell input tap`, guiados por `uiautomator dump` e capturas. Nas lutas usei um script meu que escolhe cartas e alvos pela árvore de acessibilidade (ataque no inimigo com menos Vida, Postura em Rhen, Inspiração em Ilsa) e aperta "Lutar". Limitação: no começo o script deixou Rhen "Passar sem agir" em alguns turnos (luta 1, turnos 2 e 6; primeira tentativa da escolta, onde Rhen caiu). Corrigi o script e repeti a luta.

## Tabela

| # | Passo | Resultado | Captura(s) em `D-e2e\` | Categoria |
|---|---|---|---|---|
| 1 | Abertura | Abre sem erro: tela inicial, 0 ◆, "Nova jornada / Diário / Coleção e loja / Mais" | `01-abertura.png` | instalado |
| 2 | Nova jornada solo, ruleset 5.0-J.4 | No release **não existe seletor de ruleset** nem selo na tela de nova jornada. O J.4 é o padrão. Aparece em "Sobre e privacidade" ("Regras da jornada: 5.0-J.4"), na loja ("entram emprestadas nas jornadas 5.0-J.4") e no relatório ("Ruleset: 5.0-J.4"). Solo com Bot + Rhen | `02-nova-jornada-solo-j4.png`, `02b-ato1-cena.png`, `02c-preparo-decks-ato1.png`, `13a-sobre-privacidade.png` | jogado |
| 3 | Luta 1 até a vitória | Ato 1, "Matilha na vila" (2 Eco-Lobos): **vitória em 6 turnos** | `03-luta1-inicio.png`, `04-luta1-vitoria.png`, `04b-luta1-recompensa.png` | jogado |
| 4 | ◆ ganhos | +5 ◆ na luta 1, saldo 5 ◆ no Início | `05-diamantes-saldo-5.png` | jogado |
| 5 | Loja: comprar técnica | 5 ◆ não bastavam (a 1ª compra custa 20 ◆, metade de 40). Joguei mais **1 luta** ("Matilha sobre a caravana", 3 Eco-Lobos): 1 derrota (Rhen caiu, "Repetir luta") e depois **vitória em 7 turnos**, +5 ◆ e +10 ◆ de bônus do ato. Saldo 20 ◆. Comprei **Despertar Rubro** por 20 ◆, saldo 0 ◆, "Na coleção". Técnicas à venda: 7 (Despertar Rubro, Fortaleza da Terra, Gatilho Contínuo, Vontade do Rei, Sentença da Aurora, Pacto Antigo, Troca Equivalente) | `06a-loja-saldo-insuficiente.png`, `06b-luta-escolta-rhen-caiu.png`, `06c-luta-escolta-vitoria.png`, `05b-diamantes-saldo-20.png`, `06d-loja-tecnicas-antes-compra.png`, `07a-loja-confirmar-compra.png`, `07b-loja-compra-feita.png` | jogado |
| 6 | Coleção → Técnicas: artes | As 10 artes da D3 e o kit base (Golpe de Forja, Muralha Rubra, Clamor da Forja, Agulha de Cristal, Elo de Ressonância) aparecem, cada uma com ilustração própria. Recortei as 32 cartas da Coleção a partir das capturas e comparei cada uma com todos os `art_*.jpg` (correlação normalizada). **31 de 32 batem com a própria arte**; a Lança de Cristal bate com `art_lanca_cristal.jpg`, que é o arquivo dela. A exceção é a **Bigorna Firme**, que usa a arte da Postura do Leão (ver defeito 3). Também conferi a olho, lado a lado | `08-tecnicas-comparacao-arte.png` (carta × arquivo), `08a…08h-colecao-*.png`, recortes em `08-tecnicas-cartas\` | instalado |
| 7 | Montar baralho com a técnica | "Montar deck": tirei Clamor da Forja e pus Despertar Rubro, depois "Deck salvo para a próxima luta". **Na jornada em andamento**, porém, a luta seguinte veio com Clamor da Forja (ver defeito 2); troquei no preparo da luta. Na **nova jornada** (passo 9), o deck do perfil já veio com Despertar Rubro. Em combate, Despertar Rubro apareceu na mão e foi jogado | `09a-montar-deck-despertar-rubro.png`, `09b-deck-confirmado.png`, `09c-preparo-luta2-deck-jornada-antes.png`, `09d-preparo-luta2-com-despertar.png`, `11f-dupla-preparo-deck-perfil-despertar.png` | jogado |
| 8 | Luta 2: retomada no meio do turno | Ato 4, Sentinela Ancestral + Eco-Lobo, **turno 2** (o turno 1 já estava resolvido), com 1 carta jogada (Golpe de Forja → Eco-Lobo, "Lutar · 1 ação"). Mão: Ponte Flamejante (Bronze), Despertar Rubro (Prata), Ponte Flamejante (Bronze), Muralha Rubra (Bronze), Despertar Rubro (Bronze). Rhen 104/116, Ilsa 90/90, Sentinela 230/230 com Guarda 14, Eco-Lobo 47/108, Centelhas 2/6. Fiz `am force-stop` (pid sumiu), reabri por `monkey` e o Início mostrou "Combate em andamento: Sentinela Ancestral". Em "Continuar aventura": **mesmo turno, mesma mão, mesmas Vidas e a ação planejada mantida**. Comparei os 54 textos da tela antes e depois e são **idênticos**. Depois venci a luta em 6 turnos (+10 ◆, saldo 10) | `10a-luta2-meio-turno-antes.png` (+`-ui.xml`), `10b-luta2-reabertura-inicio.png`, `10c-luta2-retomada-depois.png` (+`-ui.xml`), `10d-luta2-vitoria.png`, `10e-inicio-apos-luta2-saldo.png` | jogado |
| 9 | Dupla local: um turno com cada herói | Nova jornada "Dupla no mesmo aparelho". Apareceu o diálogo "Substituir a aventura salva?" e confirmei, o que **substituiu a jornada solo** (o ◆, a coleção e o deck ficam no perfil). Votação Ilsa → "Passe o aparelho" → Rhen. **Na 1ª tentativa houve ANR** no toque do voto de Ilsa (defeito 1). Na segunda, a votação passou. Turno 1 da luta: Ilsa jogou Agulha de Cristal → Eco-Lobo e Véu Espelhado → Ilsa; "Passe o aparelho"; Rhen jogou 2× Golpe de Forja e Despertar Rubro → Ilsa. O turno resolveu (Eco-Lobo 58/90, Rhen 68/80, Ilsa 56/60) e o turno 2 pede "Passe o aparelho · Vez de Rhen" | `11a-nova-jornada-dupla.png`, `11b-dialogo-substituir-save.png`, `11c-ANR-dupla-apos-voto-ilsa.png`, `11d-reabertura-apos-ANR.png`, `11e…11l-dupla-*.png` | jogado |
| 10 | Mais → Sobre e privacidade | Abre: "Ressonância · v0.7.0-beta.2", "Código da versão: 50 · Regras da jornada: 5.0-J.4", texto da política e **URL visível `https://ressonancia-privacidade.vercel.app/`**. Não abri o navegador | `13a-sobre-privacidade.png` | instalado |
| 11 | Exportar relatório de feedback | A folha de compartilhamento do Android abre ("Sharing text", prévia "# Relatório de Teste — Projeto Ressonância"). Usei **"Copy text"**, colei no campo de mensagem do Google Messages (`SENDTO sms:`), li o campo pelo uiautomator, depois apaguei o texto e fechei o app **sem enviar nada**. O texto (9961 caracteres) está completo: termina no fecho do bloco JSON e o JSON é válido. Ele veio **do release**, não do debug | `14a-opcoes-relatorio.png`, `14b-o-que-consta-relatorio.png`, `15a-share-sheet.png` (+`-ui.xml`), texto em `relatorio-feedback.txt` | jogado |

### Dados no relatório (release)

Contém: versão do app (0.7.0-beta.2), ruleset (5.0-J.4), versão de conteúdo (0.7.0), ID de sessão e de aventura aleatórios (`sess_…`, `adv_…`), sementes de aventura e de combate, modo e herói, escolhas e votos por cena, decisões do mestre (cena, opções, custo, `promptHash`, provedor), estatísticas por turno (cartas jogadas, dano, Centelhas, Supremos, `planningDurationMs`) e economia (saldo, ganhos e gastos, UUID da compra, cartas liberadas, chaves de conquista).

**Não contém**: e-mail, nome, Android ID, IMEI ou número de série, modelo e fabricante do aparelho, versão do Android nem localização (procurei os termos no texto inteiro: nada encontrado).

### Ferramentas internas ocultas no release

| Item | Resultado | Captura |
|---|---|---|
| "Dupla online · teste local" | Não aparece em Mais nem no Início | `03a-mais-release.png`, `12a-mais-release-tela-inteira.png`, `12b-mais-release-rolado-fim.png` |
| Interruptores de teste ("Regras de teste (T.3 candidato)", "Conjunto 5.0-J.4", "Empréstimo das 18 técnicas", seção "Para sessões de teste") | Não aparecem | idem |
| Campo de semente ("Código de teste (seed)", "Aleatória") | Não aparece em Mais nem na Nova jornada | `02-nova-jornada-solo-j4.png`, `11a-nova-jornada-dupla.png` |
| Mais (tela inteira) | Só 4 itens: Como jogar · Treinar combos · Cenários de teste · Opções · Exportar relatório de feedback · Sobre e privacidade · v0.7.0-beta.2 (a tela não rola) | `12a`, `12b` |

Observação: "Treinar combos · Cenários de teste" e o selo "Aventura de teste com cenas preparadas" no Início aparecem no release. São recursos para o jogador e o código não os condiciona a `BuildConfig.DEBUG`, então não os tratei como ferramenta interna. Há empréstimo de técnicas ativo por padrão ("Emprestada" no preparo), conforme o texto do Teste Fechado.

### Logcat (arquivo do roteiro inteiro, `D-e2e\logcat.txt`)

- `FATAL EXCEPTION`: **0**
- `ANR in`: **2 linhas = 1 ANR** (WindowManager e ActivityManager, 16:02:22 e 16:02:41, `br.com.ressonancia.game`)
- `AndroidRuntime`: 2953 linhas, **todas D/I** de processos de shell (uiautomator, monkey, am); **`E AndroidRuntime` = 0**
- `adb logcat -d` no fim: FATAL 0 · ANR in 2 · AndroidRuntime 755 (todas D/I)
- Mortes do processo do app: só as provocadas (force-stop do passo 8, "Close app" depois do ANR, `install -r`).

## Roteiro E — 49 → 50

**49→50 não executado: APK 49 indisponível.** O `app-release.apk` da versionCode 49 foi sobrescrito e não há outra cópia nem git.

Substituto: **reinstalação da mesma 50 por cima** (`adb install -r release-universal.apk`). **Não é atualização de versão.**
- Antes: versionCode 50, `lastUpdateTime 14:40:29`. Depois: versionCode 50, `lastUpdateTime 16:18:52`, `firstInstallTime` igual (os dados não foram apagados). Ver `E-reinstalacao\install-r.txt`.
- Estado antes e depois:
  - Início: 10 ◆; "Continuar aventura · Dupla no mesmo aparelho · Combate em andamento: Matilha na vila · Rhen 68/80 · Ilsa 56/60". Textos **idênticos** depois.
  - Coleção: Despertar Rubro "na coleção". Mesmo conteúdo depois; só a posição da rolagem mudou.
  - Montar deck: Golpe de Forja, Muralha Rubra, Despertar Rubro escolhidas. Textos **idênticos** depois.
  - A retomada do combate depois da reinstalação volta a "Turno 2 · Vez de Rhen".
- Capturas: `E-reinstalacao\antes-1-inicio.png`, `antes-2-colecao-tecnicas.png`, `antes-3-montar-deck.png`, `depois-1…3` e `depois-4-retomada-combate-dupla.png`.

## Defeitos

1. **ANR na dupla local (bloqueante pela regra: ANR).** Às 16:02:17, depois de confirmar "Substituir" e entrar na dupla, toquei "Proteger a vila" (voto de Ilsa). "Ressonância isn't responding": a tela parou e nenhum quadro novo foi desenhado em mais de 1 minuto. "Wait" não resolveu e fechei com "Close app".
   - **Pilha da thread principal** (`11c-ANR-dropbox.txt`, `dumpsys dropbox data_app_anr`): `ViewRootImpl.draw` → `HardwareRenderer.syncAndDrawFrame`, à espera da RenderThread.
   - **RenderThread**: presa em `eglSwapBuffers` → `libEGL_emulation` → `qemu_pipe_read`, ou seja, no cano de GPU do emulador.
   - `gfxinfo` do app: 85% de quadros lentos, p50 de 250 ms, p50 de GPU 4950 ms. Logo após reabrir, a GPU já marcava 4950 ms.
   - **Causa provável: a GPU emulada (`-gpu host`), não código do jogo.** Mesmo assim o ANR ocorreu no release e precisa de reteste em aparelho físico.
   - O save sobreviveu: reabri e a jornada em dupla estava no mesmo ponto.
   - Não se repetiu: refiz o mesmo toque e funcionou.
   - Para reproduzir: emulador API 36 com `-gpu host`, sessão longa (cerca de 80 min de app aberto, voz do mestre ligada); Nova jornada → Dupla no mesmo aparelho → Substituir → tocar "Proteger a vila".
2. **Não bloqueante — o deck salvo não vale para a jornada em andamento, embora a mensagem diga o contrário.** Coleção → Montar deck → trocar Clamor da Forja por Despertar Rubro → "Confirmar deck" mostra "Deck salvo para a próxima luta." Ao continuar a jornada, o preparo da luta seguinte veio com Clamor da Forja escolhida. O comentário em `CollectionScreen.kt` diz que esse deck é o de uma **nova** jornada, e na nova jornada ele vem certo. Para reproduzir: comprar uma técnica com a jornada no meio, montar o deck, Continuar aventura e ver o preparo do próximo encontro.
3. **Não bloqueante — Bigorna Firme sem ilustração própria.** Usa `art_postura_leao` por mapeamento em `WorldVisualAssets.kt:168`, então Bigorna Firme e Postura do Leão têm a mesma arte (`08-tecnicas-comparacao-arte.png`, último par). FORNALHA_AZUL e ULTIMO_COMPASSO também apontam para essa arte (linha 174; não as vi na tela). Não é arte trocada entre cartas da D3: as 10 da D3 e o kit base estão corretos.
4. **Não bloqueante — o contador da Coleção não muda com a compra.** "Rhen · 3/7" ficou igual antes e depois de comprar Despertar Rubro, porque conta só o kit e as alternativas, sem as técnicas. Pode confundir.
5. **Não bloqueante — texto do relatório na dupla.** Sai "Modo: Dupla no mesmo aparelho (Herói humano no solo: Rhen)". A origem é `TelemetryRecorder.kt:259`.
6. **Não bloqueante — nomes cortados na mão em leque.** Em combate, os nomes das cartas sobrepostas aparecem cortados ("Ponte Fla", "Clamor d", "Muralha Ru"). Ao selecionar a carta, o nome aparece inteiro; o menu tem "Mão em lista" e a acessibilidade tem o nome completo. Classifiquei como efeito do leque, não como texto cortado por erro, mas vale o olhar do autor (`03-luta1-inicio.png`).
7. **Não bloqueante — detalhes visuais menores.**
   - No diálogo "Sobre e privacidade", a borda de baixo do botão "Ler a política completa no navegador" fica cortada pela área rolável (`13a`).
   - Com Rhen caído, a barra de baixo ainda mostra "Passar sem agir · 3 ações disponíveis" atrás do aviso "Rhen caiu" (`06b`).

## O que não deu para fazer e por quê

- 49→50 real: o APK 49 não existe. Fiz só a reinstalação da 50.
- Ruleset J.4 "selecionado na tela": o release não tem seletor. Confirmei o J.4 por "Sobre", pela loja e pelo relatório.
- A jornada solo foi substituída pela de dupla no passo 9, porque o app só guarda uma aventura. O save que ficou para o próximo trabalhador é o da **dupla** (combate do Ato 1, turno 2, vez de Rhen), com 10 ◆, Despertar Rubro comprada e o deck do perfil com Despertar Rubro.
- Nada foi testado em aparelho físico.

Estado deixado: emulador ligado, release 0.7.0-beta.2/50 instalado com o save acima; o debug `br.com.ressonancia.game.debug` continua instalado.

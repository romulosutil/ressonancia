# 0.7.0 · D4 — Verificação empírica da `0.7.0-beta.2` (`versionCode 50`)

> **Rascunho.** As seções 5 (reverificação do build corrigido) e 6 (veredito) estão marcadas como pendentes e serão fechadas pelo orquestrador.

Datas: 25 e 26/11/2026. Contrato: [`docs/prompts-0.7.0/alpha-d4-verificacao-empirica.md`](../../docs/prompts-0.7.0/alpha-d4-verificacao-empirica.md). Evidências (capturas, logs e saídas de comando): [`etapa-d4/`](etapa-d4/).

**Ambiente.**
- **Host:** Windows 11, JDK e SDK de `.tooling`.
- **Emulador local** `ressonancia_api36`: API 36 (Android 16), imagem `system-images;android-36;google_apis;x86_64` revisão 7, perfil `pixel_6`, 4 GB de RAM, 1080×2400 a 420 dpi (411 dp de largura), GPU `host`, sem áudio, sem janela. Emulator `36.2.12.0`. Subiu na 1ª tentativa (WHPX não travou), com inicialização a frio de 114 s. Não reiniciou durante a C.
- **Nenhum aparelho físico** apareceu no `adb devices` durante a etapa. O autor foi avisado para conectar o aparelho. O item H segue "não executado".
- Em todo este relatório, emulador é emulador, **nunca "aparelho"**. Os horários citados de logcat e `dumpsys` são os do relógio do emulador.

**Builds verificados.**
- **D3 congelado** (`.tooling\d4-frozen\`): `.aab` SHA-256 `A7BCB82B…5846E`, o artefato da D3. É o build medido em A a G.
- **Corrigido na D4**, ainda `50` / `0.7.0-beta.2`: `.aab` SHA-256 `52d43a31fb49e7985b9ef5f3e072392fb958993fe5511450c53569ada36a818a`, 37.180.027 bytes. **Ele substitui o `.aab` da D3 como artefato para a D5.** A reverificação dele está na seção 5.

Categorias (do contrato): **compilado** (build, inspeção do artefato ou teste na JVM), **instalado** (o app rodou no emulador, sem jogar), **jogado** (houve interação de jogo no emulador, manual ou por monkey) e **só documento**. Quando um item não rodou, aparece como **não executado**.

## 1. Matriz de verificação

### A. Artefato (build D3 congelado)

| Item | Ambiente | Comando | Resultado | Evidência | Categoria |
|---|---|---|---|---|---|
| SHA-256 do `.aab` | host | `Get-FileHash` | `A7BCB82B8FE3D2B9D365FB7F0AA2862A2E575B0C576999BC3B7469718AD5846E`, 37.170.797 bytes. Igual ao registrado na D3 | `etapa-d4/A-hashes.txt` | compilado |
| Assinatura do `.aab` | host | `jarsigner -verify -verbose -certs` | **`jar verified.`**, com o aviso PKIX normal de certificado autoassinado. Signatário `CN=Ressonancia Studio`, SHA384withRSA de 4096 bits, válido até 12/04/2054 | `etapa-d4/A-jarsigner.txt` | compilado |
| APK universal | host | `bundletool-all-1.17.2.jar build-apks --mode=universal`, assinado com a chave de upload. As senhas foram passadas por arquivo temporário, depois apagado | Código de saída 0. `release-universal.apk` com 34.417.491 bytes, SHA-256 `97B31178…BEAD` | `etapa-d4/A-bundletool.txt`, `A-hashes.txt` | compilado |
| Certificado do APK | host | `apksigner verify --verbose --print-certs` | `Verifies`, esquemas v2 e v3, 1 signatário `CN=Ressonancia Studio`, certificado SHA-256 `dcb654a9…736bcf`, RSA de 4096 bits | `etapa-d4/A-apksigner.txt` | compilado |
| Identidade do pacote | host | `aapt2 dump badging` | `br.com.ressonancia.game`, `versionCode='50'`, `versionName='0.7.0-beta.2'`, `minSdkVersion:'26'`, `targetSdkVersion:'36'`, ícone `res/mipmap-anydpi-v21/ic_launcher.xml`, ABIs arm64-v8a, armeabi-v7a, x86 e x86_64 | `etapa-d4/A-aapt2-badging.txt` | compilado |
| Permissões | host | `aapt2 dump permissions` | Só `br.com.ressonancia.game.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. **Sem `INTERNET`** | `etapa-d4/A-aapt2-permissions.txt` | compilado |
| `mapping.txt` | host | leitura do `.aab` e hash | Existe: 48.124.044 bytes, R8 8.7.18. O `proguard.map` de dentro do `.aab` é idêntico ao `mapping.txt` congelado. O `.aab` tem 232 entradas | `etapa-d4/A-mapping.txt` | compilado |
| Tamanho e diferença | host | — | `.aab` com 37.170.797 bytes. A 49 tinha 34.193.190 bytes: **+2.977.607 bytes** | `etapa-d4/A-hashes.txt` | compilado |
| A no `.aab` corrigido | host | `sha256sum` | 37.180.027 bytes, SHA-256 `52d43a31…a818a`: +9.230 bytes sobre a D3 e +2.986.837 sobre a 49. O `mapping.txt` novo tem 48.179.133 bytes. As demais checagens de A estão na seção 5 | `etapa-d4/FIX-artefatos-sha256.txt` | compilado |

### B. JVM (build D3)

Comando: `.\android\gradlew.bat -p android :core:test :server:test :app:testDebugUnitTest :app:lintDebug :app:lintRelease --rerun-tasks --console=plain`. Resultado: `BUILD SUCCESSFUL in 8m 47s`, 69 de 69 tarefas executadas. Log em `etapa-d4/B-jvm.log`, resumo em `etapa-d4/B-resumo.md`.

| Item | Ambiente | Resultado | Base (Etapa C) | Evidência | Categoria |
|---|---|---|---|---|---|
| `core` | host, JVM | 697 testes, 0 falhas, 7 ignorados (harnesses opt-in), 108 suítes | 697 | `B-resumo.md` | compilado |
| `server` | host, JVM | 51 testes, 0 falhas, 8 suítes | 51 | `B-resumo.md` | compilado |
| `app` | host, JVM | 360 testes, 0 falhas, 52 suítes | 354. Os +6 são da D1 (`AppLinksTest`, 2 testes) e da D3 (`CardArtAssetsTest`, 4) | `B-resumo.md` | compilado |
| `lintDebug` / `lintRelease` | host | 0 erros. Avisos: 28 no debug e 21 no release, os mesmos ids da D3 | 0 erros | `B-resumo.md` | compilado |
| Goldens | host | **18/18 idênticos** antes e depois da bateria | 18/18 | `B-goldens-antes.txt`, `B-goldens-depois.txt` | compilado |

### C. Emulador API 36: suíte instrumentada (build D3, debug)

Rodei os APKs `app-debug.apk` e `app-debug-androidTest.apk` congelados, uma classe por chamada de `am instrument -w -r -e class`. O `versionName` foi conferido antes de cada classe. Cada classe que falhou foi repetida uma vez e falhou do mesmo jeito.

| Item | Ambiente | Resultado | Base | Evidência | Categoria |
|---|---|---|---|---|---|
| AVD API 36 | emulador | Criado `ressonancia_api36`, 4 GB. A API 35 não foi necessária | — | `etapa-d4/C-resumo.md`, `C-emulator-*.log` | instalado |
| Suíte instrumentada, 38 classes | emulador | **170 execuções: 168 testes reais mais os 2 crafters opt-in ignorados. 156 passaram e 12 falharam.** 0 crashes de processo | 168 / 0 falhas / 2 ignorados | `etapa-d4/C-instrumentados\` (`_summary.csv`, `<Classe>.txt`, `.tentativa2.txt`) | instalado |
| Falhas | emulador | `PlaytestRulesetTest` 1 de 7, `PreCombatScreensFitTest` 1 de 9 e `RemoteRoomInteractionTest` 10 de 10. Todas são determinísticas, de teste ou de recurso só do debug, e nenhuma afeta o release (D4-16 a D4-18) | — | idem | instalado |

### D. Roteiro E2E no release (build D3, APK universal, instalação limpa)

Fiz uma instalação limpa do `release-universal.apk` (`adb uninstall br.com.ressonancia.game`, sem tocar no debug). `dumpsys` mostrou `versionName=0.7.0-beta.2` e `versionCode=50`. As jogadas foram toques reais via `adb shell input tap`, guiados por `uiautomator dump`. Nas lutas, um script escolheu cartas e alvos pela árvore de acessibilidade. O logcat foi gravado do começo ao fim. Capturas em `etapa-d4/D-e2e/`, resumo em `etapa-d4/D-resumo.md`.

| # | Passo | Ambiente | Resultado | Evidência (`D-e2e/`) | Categoria |
|---|---|---|---|---|---|
| 1 | Abertura | emulador | Abre sem erro: tela inicial com 0 ◆. Abertura a frio em 2.555 ms | `01-abertura.png` | instalado |
| 2 | Nova jornada solo `5.0-J.4` | emulador | O release **não tem seletor de ruleset**, e o J.4 é o padrão. Confirmado em "Sobre e privacidade", na loja e no relatório. Solo com bot e Rhen | `02-*.png`, `13a-sobre-privacidade.png` | jogado |
| 3 | Luta 1 até a vitória | emulador | Ato 1, "Matilha na vila" (2 Eco-Lobos): **vitória em 6 turnos** | `03-luta1-inicio.png`, `04-*.png` | jogado |
| 4 | Diamantes | emulador | +5 ◆ na luta 1, saldo de 5 ◆ | `05-diamantes-saldo-5.png` | jogado |
| 5 | Loja: técnica avulsa | emulador | A 1ª compra custa 20 ◆. Para juntar, joguei mais 1 luta ("Matilha sobre a caravana"): 1 derrota e depois vitória em 7 turnos, com +5 ◆ e +10 ◆ de bônus do ato, saldo de 20 ◆. Comprei **Despertar Rubro** por 20 ◆ e o saldo ficou em 0 ◆. Há 7 técnicas à venda | `06*.png`, `05b-*.png`, `07a/07b-*.png` | jogado |
| 6 | Coleção → Técnicas: artes da D3 | emulador | Recortei as 32 cartas e comparei cada uma com todos os `art_*.jpg` por correlação normalizada: **31 de 32 batem com a própria arte**, e as 10 da D3 e o kit base estão certos. A exceção é a Bigorna Firme (D4-07) | `08-tecnicas-comparacao-arte.png`, `08a…08h-*.png`, `08-tecnicas-cartas/` | instalado |
| 7 | Montar baralho | emulador | Troquei Clamor da Forja por Despertar Rubro e vi "Deck salvo para a próxima luta". A jornada em andamento **não** usou o deck novo (D4-06), então troquei no preparo da luta. Na nova jornada, o deck veio certo. Despertar Rubro foi para a mão e foi jogado | `09a…09d-*.png`, `11f-*.png` | jogado |
| 8 | Luta 2: `force-stop` no meio do turno | emulador | Ato 4, turno 2, com 1 ação planejada. Fiz `am force-stop` e reabri. **Voltaram o mesmo turno, a mesma mão de 5 cartas, as mesmas Vidas e a ação planejada.** Os 54 textos da tela antes e depois são idênticos. Depois venci em 6 turnos (+10 ◆) | `10a…10e-*.png`, `10a/10c-*-ui.xml` | jogado |
| 9 | Dupla local, um turno por herói | emulador | A nova jornada em dupla substituiu a solo, depois do diálogo de confirmação. Na 1ª tentativa houve um **ANR do ambiente** (D4-04). Na 2ª: votação, "Passe o aparelho", Ilsa jogou 2 cartas, Rhen jogou 3, o turno resolveu e o turno 2 pediu "Vez de Rhen" | `11a…11l-*.png`, `11c-ANR-dropbox.txt` | jogado |
| 10 | Mais → Sobre e privacidade | emulador | Mostra "v0.7.0-beta.2", "Código da versão: 50 · Regras da jornada: 5.0-J.4", o texto da política e a URL `https://ressonancia-privacidade.vercel.app/`. O navegador não foi aberto | `13a-sobre-privacidade.png` | instalado |
| 11 | Exportar relatório de feedback | emulador | A folha de compartilhamento abre. Copiei o texto (9.961 caracteres, JSON válido), colei num campo de mensagem sem enviar e li. **Não contém** e-mail, nome, Android ID, IMEI, número de série, modelo, fabricante, versão do Android nem localização. Contém versão, ruleset, IDs aleatórios de sessão e aventura, sementes, escolhas, estatísticas e economia | `14a/14b-*.png`, `15a-share-sheet.png`, `relatorio-feedback.txt` | jogado |
| — | Ferramentas internas ocultas | emulador | "Dupla online · teste local", os interruptores de teste e o campo de semente **não aparecem** no release (Mais, Início e Nova jornada). "Treinar combos · Cenários de teste" e o selo "Aventura de teste com cenas preparadas" aparecem, mas são recursos do jogador e não dependem de `BuildConfig.DEBUG` | `03a-mais-release.png`, `12a/12b-*.png`, `02-*.png`, `11a-*.png` | instalado |
| — | Logcat do roteiro | emulador | `FATAL EXCEPTION` 0. `E AndroidRuntime` 0. `ANR in`: 2 linhas, que são **1 ANR**, o do passo 9 | `logcat.txt` | jogado |

### E. Atualização 49 → 50

| Item | Ambiente | Comando | Resultado | Evidência | Categoria |
|---|---|---|---|---|---|
| Obter a 49 | host | busca pelo `app-release.apk` com SHA-256 `8C2F5D6D…5B30` | **Não existe mais.** O build da 50 sobrescreveu o arquivo e o projeto não está em git. O orquestrador fez um `Get-ChildItem -Recurse` em `C:\Users\sutil` atrás de `*.apk`/`*.aab`/`*.apks` entre 29 e 40 MB (fora os debug antigos `ressonancia-0.1.*`): voltaram só o `app-release.apk` (34.387.192 bytes) e o `app-release.aab` (37.170.797 bytes) da 50 | `D-resumo.md` | não executado |
| **49 → 50** | — | — | **Não executado** | — | não executado |
| Substituto: 50 por cima de um save da 50 | emulador | `adb install -r release-universal.apk` | `Success`. O `versionCode` continuou 50. O `lastUpdateTime` passou de 14:40:29 para 16:18:52, e o `firstInstallTime` ficou igual. Início (10 ◆, aventura em dupla em combate), Coleção (Despertar Rubro na coleção) e Montar deck ficaram **idênticos** em texto. A retomada voltou a "Turno 2 · Vez de Rhen". **Não é uma atualização de versão** | `etapa-d4/E-reinstalacao/` (`install-r.txt`, `antes-*`, `depois-*`) | instalado |

A reverificação (seção 5) repete esse substituto, agora instalando o build corrigido por cima de um save do build antigo da 50.

### F. Robustez (build D3, release)

| Item | Ambiente | Comando | Resultado | Evidência (`F-robustez/`) | Categoria |
|---|---|---|---|---|---|
| Monkey, semente 101 | emulador | `monkey -p br.com.ressonancia.game --pct-syskeys 0 --throttle 40 -s 101 -v 10000` | 10.000 eventos, `Monkey finished`. 0 crash, 0 ANR, 0 `FATAL EXCEPTION` | `F-monkey-101.txt`, `F-logcat-101.txt` | jogado |
| Monkey, semente 202 (1ª) | emulador | idem, `-s 202` | **ANR** no evento 4.579, com 0 FATAL. O ANR veio da forma como o teste abriu o app (D4-05) | `F-monkey-202.txt`, `F1-202-dropbox-anr.txt`, `F1-202-activities.txt` | jogado |
| Monkey, semente 202 (app aberto pelo launcher) | emulador | idem | 10.000 eventos, `Monkey finished`. 0 crash, ANR ou FATAL. 1 activity, PSS de 297 MB | `F-monkey-202b.txt`, `F1-202b-*.txt` | jogado |
| Experimento de pilha | emulador | `am start -n` seguido de intents de launcher, comparado com raiz aberta pelo launcher | Com a raiz criada por `am start -n`, a tarefa cresce (4 activities). Com a raiz do launcher, fica com 1 | `F1-202-experimento-pilha.txt` | instalado |
| Monkey, semente 303 (1ª) | emulador | idem, `-s 303` | **Crash do app** no evento 7.513: `IllegalStateException: LayoutNode should be attached to an owner`, dentro de `ComposeScrollCaptureCallback.onScrollCaptureImageRequest`, durante o "Capturar mais". O save sobreviveu. **Bloqueante, corrigido** (D4-01) | `F-monkey-303.txt`, `F-logcat-303.txt`, `F1-303-crash-desofuscado.txt` | jogado |
| Monkey, semente 303 (repetição) | emulador | idem | 10.000 eventos, `Monkey finished`, 0 crash, ANR ou FATAL. Desta vez não houve captura longa | `F-monkey-303b.txt` | jogado |
| Reproduzir o crash à mão | emulador | Coleção parada → `KEYCODE_SYSRQ` → "Capture more" | Captura longa concluída sem crash. O defeito é intermitente e depende de corrida | `F1-303-repro-*.png` | jogado |
| Morte em 2º plano, início do turno | emulador | HOME → `am kill` → reabrir pelo launcher | O 1º `am kill`, logo depois do HOME, não matou o processo. O 2º, ~5 s depois, matou. O app reabre a frio (2.096 ms) na tela inicial. Em "Continuar aventura", tudo bate: turno 2, Vidas, mão de 6 cartas e 3 ações | `F2-processo.txt`, `F2-01…04-*` | jogado |
| Morte em 2º plano, meio do turno | emulador | 1 ação planejada → HOME → `am kill` → reabrir | A ação planejada persiste ("Lutar · 1 ação") e as Vidas ficam iguais | `F2-05…07-*` | jogado |
| 360 dp, fonte 1,0 | emulador, `wm density 480` | capturas da loja, dos detalhes, do Montar deck e do combate | Sem corte relevante. Os nomes encobertos na mão em leque são do desenho do leque (D4-10) | `F3-360dp-f10-*` | jogado |
| 360 dp, fonte 1,3 | idem + `font_scale 1.3` | idem | **Quebras e cortes**: "Mont/ar/deck", "Bronz/e", "Alternativ", "Impacto do Alvor…", "Desperta/r Rubro". O combate está OK. **Bloqueante, corrigido** (D4-02 e D4-03) | `F3-360dp-f13-*` | jogado |
| 360 dp, fonte 1,5 | idem + `font_scale 1.5` | idem | Os mesmos problemas, piores: "Desbloquea/r 40◆" na loja, "Investid/a Rubra" e "Despert/ar Rub…" no Montar deck, abas "Rhen ·/3/7". O combate fica legível | `F3-360dp-f15-*` | jogado |
| Restauração | emulador | `font_scale 1.0`, `wm density reset` | Restaurado para 420 dpi e fonte 1,0 | `F3-restaurado.txt` | — |
| Animações desligadas | emulador | as 3 escalas de animação em 0, depois Despertar Rubro em combate | O cut-in "Rhen · Bronze / Despertar Rubro" aparece inteiro, sem animação, por ~0,4 s no vídeo, e o fluxo segue sem travar. O app não lê a escala do sistema (observação O-2) | `F4-cutin-anim0.mp4`, `F4-*.png` | jogado |

### G. Desempenho (build D3, release; só medição, sem meta)

| Item | Ambiente | Comando | Resultado | Evidência (`G-desempenho/`) | Categoria |
|---|---|---|---|---|---|
| Partida a frio, 5 vezes | emulador | `am force-stop` + `am start -W -n …/MainActivity` | `TotalTime` de 3.855, 3.470, 2.202, 2.854 e 2.976 ms. **Mediana de 2.976 ms**, abaixo de 5 s. A mediana do `WaitTime` foi 2.984 ms | `G1-partida-a-frio.txt` | instalado |
| Memória no combate | emulador | `dumpsys meminfo` | PSS total de 116.647 KB, Java Heap de 5.940 KB e Native Heap de 96.332 KB. Graphics deu 0 KB, porque a GPU do host não é contabilizada. Depois de 10.000 eventos de monkey, o PSS ficou entre ~286 e 297 MB, com 1 activity | `G2-meminfo-combate.txt`, `../F-robustez/F1-202b/303b-meminfo-final.txt` | jogado |
| Quadros lentos | emulador, GPU do host | `dumpsys gfxinfo … reset`, jogo e depois `dumpsys gfxinfo` | ~3 min de combate: 1.498 quadros, 71,43% janky, p50 250 ms e p99 400 ms. Para comparar, o app Configurações do próprio emulador dá 98,5% janky e p50 150 ms. **Esses números medem o emulador e não representam aparelho** | `G3-*.txt` | jogado |

### H. Aparelhos físicos

| Item | Ambiente | Resultado | Categoria |
|---|---|---|---|
| D resumido, E e F (1 semente) no S25 Ultra (`SM-S938B`) ou no Galaxy A54 (`SM-A546E`) | — | **Não executado.** Nenhum aparelho apareceu no `adb devices` durante a etapa. O autor foi avisado para conectar por USB ou parear o ADB por Wi-Fi | não executado |
| Desinstalar o `br.com.ressonancia.game` assinado localmente | — | Não se aplica, porque nada foi instalado em aparelho | não executado |

<!-- PENDENTE: H — atualizar esta seção se o autor conectar um aparelho (serial, modelo, Android, comandos, resultados, evidências em etapa-d4/H-*, confirmação de que o pacote assinado localmente foi desinstalado no fim). Até lá, H fica "não executado". -->

## 2. ANRs: classificação

- **ANR da dupla local (16:02).** É do ambiente. A thread principal esperava `DrawFrameTask::drawFrame`. A RenderThread estava presa em `qemu_pipe_read` dentro do `eglSwapBuffers` (`libEGL_emulation`), ou seja, no canal de GPU do emulador. O `system_server` estava com 95% de CPU em kernel (`0% user + 95% kernel`). O mesmo toque, refeito, funcionou, e o save sobreviveu. Evidência: `D-e2e/11c-ANR-dropbox.txt`.
- **ANR do monkey, semente 202.** Veio da forma como o teste abriu o app. O `am start -n` do item G1 criou a raiz da tarefa sem a categoria do launcher. Assim, cada intent de launcher do monkey empilhava outra `MainActivity`, até 83 instâncias, com 1,33 GB de RSS e 1,93 GB em swap. Com o app aberto pelo launcher, não repete. Não bloqueante. Fica a observação de que o manifesto não tem `launchMode` (D4-05). Evidência: `F-robustez/F1-202-*.txt`.

## 3. Defeitos

Severidades: **bloqueante corrigido** e **não bloqueante**. Os não bloqueantes foram só registrados, sem correção (exceto D4-03, corrigido junto com D4-02).

### Bloqueantes, corrigidos

| Id | Defeito | Como reproduzir | Evidência |
|---|---|---|---|
| **D4-01** | **Crash** `IllegalStateException: LayoutNode should be attached to an owner` em `ComposeScrollCaptureCallback.onScrollCaptureImageRequest` (Compose 1.7), durante a captura de tela longa ("Capturar mais"). Visto 1 vez em ~42 mil eventos de monkey (5 execuções). Intermitente, depende de corrida. O save sobreviveu | Provável: numa tela rolável que muda sozinha (playback ou transição), tirar print (Power + Volume ou `KEYCODE_SYSRQ`), tocar em "Capturar mais" e deixar a tela mudar durante a captura. Visto na semente 303 do monkey | `F-robustez/F-monkey-303.txt`, `F-logcat-303.txt`, `F1-303-crash-desofuscado.txt` |
| **D4-02** | **Texto partido ou truncado** com fonte 1,3 e 1,5 a 360 dp, no fluxo principal. Coleção: botão "Mont/ar/deck". Loja: "Desbloquea/r 40◆". Montar deck: selo "Alternativ" e nomes "Impacto do Alv…", "Investid/a Rubra" e "Despert/ar Rub…" | `adb shell wm density 480`, `settings put system font_scale 1.3` (ou 1.5) → Coleção e loja → rolar até Técnicas → Montar deck | `F-robustez/F3-360dp-f13-02/06/07*.png`, `F3-360dp-f15-03/06/07*.png` |

### Não bloqueantes

| Id | Defeito | Como reproduzir | Evidência |
|---|---|---|---|
| D4-03 | O rank quebra em "Bronz/e" na coluna "Efeito por rank" do detalhe da carta (fonte 1,3 e 1,5 a 360 dp). **Corrigido junto com D4-02** | Mesmo ambiente de D4-02 → tocar numa técnica | `F-robustez/F3-360dp-f13-04*.png` |
| D4-04 | ANR na dupla local, atribuído à GPU do emulador (seção 2). Não reproduziu. Precisa ser reolhado em aparelho físico | Emulador API 36 com `-gpu host`, sessão longa (~80 min de app aberto) → Nova jornada → Dupla no mesmo aparelho → Substituir → tocar "Proteger a vila" | `D-e2e/11c-ANR-dropbox.txt`, `11c-ANR-dupla-apos-voto-ilsa.png` |
| D4-05 | Falta `launchMode` no manifesto. Uma intent de abertura diferente da raiz empilha novas `MainActivity`, cada uma com ~25–37 MB de bitmaps. Foi a origem do ANR da semente 202. Um atalho ou deep link futuro repetiria o problema | `am start -n br.com.ressonancia.game/br.com.ressonancia.prototype.MainActivity` e depois intents MAIN/LAUNCHER repetidas | `F-robustez/F1-202-experimento-pilha.txt`, `F1-202-activities.txt` |
| D4-06 | O deck salvo só vale para jornada nova, mas a mensagem diz "Deck salvo para a próxima luta". Na jornada em andamento, a luta seguinte veio com a carta antiga | Com a jornada no meio: comprar uma técnica → Montar deck → trocar uma carta → Confirmar → Continuar aventura → ver o preparo da próxima luta | `D-e2e/09b-deck-confirmado.png`, `09c-preparo-luta2-deck-jornada-antes.png` |
| D4-07 | A Bigorna Firme usa a arte da Postura do Leão (`art_postura_leao`, mapeada em `WorldVisualAssets.kt:168`). Fornalha Azul e Último Compasso apontam para a mesma arte (linha 174), mas não foram vistas na tela. Não é arte trocada entre as cartas da D3 | Coleção → Rhen → comparar Bigorna Firme e Postura do Leão | `D-e2e/08-tecnicas-comparacao-arte.png` (último par) |
| D4-08 | O contador da Coleção "Rhen · 3/7" não muda com a compra de técnica, porque conta só o kit e as alternativas | Ver o contador, comprar uma técnica e ver de novo | `D-resumo.md` (defeito 4); o texto "3/7" com Despertar Rubro já comprada aparece em `E-reinstalacao/antes-colecao.txt` |
| D4-09 | O relatório de dupla diz "Modo: Dupla no mesmo aparelho (**Herói humano no solo**: Rhen)". Origem em `TelemetryRecorder.kt:259` | Jogar em dupla → Mais → Exportar relatório | `D-e2e/relatorio-feedback.txt` |
| D4-10 | Os nomes das cartas aparecem cortados na mão em leque ("Ponte Fla", "Clamor d", "Muralha Ru"), em 360 e em 411 dp. Ao selecionar a carta, o nome aparece inteiro. Também há "Mão em lista" e o nome completo na acessibilidade | Abrir qualquer combate | `D-e2e/03-luta1-inicio.png`, `F-robustez/F3-360dp-f10-*` |
| D4-11 | No diálogo "Sobre e privacidade", a borda de baixo do botão "Ler a política completa no navegador" fica cortada pela área rolável | Mais → Sobre e privacidade | `D-e2e/13a-sobre-privacidade.png` |
| D4-12 | Com Rhen caído, a barra de baixo ainda mostra "Passar sem agir · 3 ações disponíveis" atrás do aviso "Rhen caiu" | Deixar Rhen cair numa luta | `D-e2e/06b-luta-escolta-rhen-caiu.png` |
| D4-13 | A tela inicial mostra "Nova tentativa (**attempt_2**) com Vida cheia." ao lado de "Rhen 22/80 · Ilsa 2/60": expõe um ID interno e contradiz a Vida exibida. Origem em `JourneyDirector.kt:1229` e `AdventureEngine.kt:663` | Perder um combate e voltar à tela inicial | `F-robustez/F1-303-reabertura-apos-crash.png` |
| D4-14 | A loja tem texto de desenvolvimento: "Técnicas aprovadas na **paridade** … emprestadas nas jornadas **5.0-J.4**" | Coleção e loja → rolar até Técnicas | `F-robustez/F3-360dp-f10-03-loja-tecnicas.png` |
| D4-15 | Resíduo da correção D4-01: os diálogos Compose abrem em janela própria e não estão cobertos pelo guarda da captura longa | Na reverificação, com o detalhe da carta aberto e fonte 1,5, o "Capture more" ainda é oferecido. Foram 6 capturas longas, 5 delas fechando o diálogo no meio: 0 crash. O crash original foi visto 1 vez em ~42 mil eventos, então isso não prova que ele não volte. Proposta: estender o guarda às janelas de diálogo | `R-reverificacao/` (ver `R-resumo.md`), `ScrollCaptureGuard.kt` |
| D4-19 | Fonte 1,5 a 360 dp (a 1,3 está inteiro): na aba Ilsa da Coleção, a legenda "Alternativa a Agulha de Cris…" sai elidida em Lança de Cristal e Nevasca Fina | `wm density 480`, `font_scale 1.5` → Coleção → Ilsa | `R-reverificacao/` (ver `R-resumo.md`) |
| D4-20 | Fonte 1,5 a 360 dp (a 1,3 está inteiro): no combate, o botão "Mover / Desfazer" mostra "Desfaze" | Mesmo ambiente → abrir combate | `R-reverificacao/` (ver `R-resumo.md`) |
| D4-16 | `PlaytestRulesetTest.theOptionExistsInMoreIsOffByDefaultAndIsAnAccessibleSwitch` (1 falha): o teste espera o rótulo antigo "Regras de teste (T.3 candidato)", e o app mostra "Regras de teste (T.3)". O rótulo do teste está desatualizado, e o recurso só existe no debug | `am instrument -w -r -e class br.com.ressonancia.prototype.ui.PlaytestRulesetTest` | `C-instrumentados/PlaytestRulesetTest*.txt` |
| D4-17 | `PreCombatScreensFitTest.moreFitsWithoutScrolling` (1 falha): a tela Mais do debug precisa de 9 px de rolagem a 420 dpi (32 px a 320 dpi) na caixa de 360×640 dp. A tela Mais do release não rola | `am instrument … -e class …PreCombatScreensFitTest` | `C-instrumentados/PreCombatScreensFitTest*.txt`, `FIX-instrumentados/PreCombatScreensFitTest.txt` |
| D4-18 | `RemoteRoomInteractionTest` (10 de 10 falham): o manifesto declara `usesCleartextTraffic="false"`, o que bloqueia o HTTP para `10.0.2.2`, e não havia servidor em `:18080`. A dupla remota não existe no release | `am instrument … -e class …RemoteRoomInteractionTest` | `C-instrumentados/RemoteRoomInteractionTest*.txt` |

D4-16 a D4-18 somam as **12 falhas instrumentadas** da C. Todas são de teste ou do debug e ficam para uma etapa própria.

### Observações (não são defeitos)

- **O-1.** Depois da morte do processo em 2º plano, o app volta à tela inicial, e não direto ao combate. O estado fica íntegro, inclusive a ação planejada (F2).
- **O-2.** O app não lê a escala de animação do sistema. O movimento reduzido é uma opção interna (Opções → Movimento reduzido, desligada por padrão). Com o sistema em 0, o cut-in segue visível por um `delay` fixo (F4).

## 4. Correções feitas

A regra foi a menor correção possível, com teste de regressão, sem mudar números, regras nem catálogo. O build continua `versionCode 50` / `0.7.0-beta.2`.

**D4-01, crash da captura longa.**
- Novo `android/app/src/main/kotlin/br/com/ressonancia/prototype/ScrollCaptureGuard.kt`: a extensão `View.excludeDescendantsFromScrollCapture()` põe `SCROLL_CAPTURE_HINT_EXCLUDE_DESCENDANTS` na view de conteúdo, em API ≥ 31. Assim, a busca de alvo de rolagem do sistema pula a `AndroidComposeView`, e o `ComposeScrollCaptureCallback` nunca é chamado. A captura de tela normal continua. Só o "Capturar mais" deixa de ser oferecido nessa janela.
- `MainActivity.kt` aplica o guarda em `android.R.id.content`.
- Novo teste instrumentado `android/app/src/androidTest/kotlin/br/com/ressonancia/prototype/ScrollCaptureGuardTest.kt` (2 testes). `mainActivityExcludesComposeFromLongScreenshot` confere a dica. `guardStopsTheComposeScrollCaptureSearchThatWouldOtherwiseAnswer` prova, com um controle sem o guarda, que a Compose devolveria um alvo, e que com o guarda não devolve nenhum.
- Resíduo: os diálogos ficam fora do guarda (D4-15).

**D4-02 e D4-03, texto partido com fonte grande.**
- Novo `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/WordSafeText.kt`: um rótulo curto que nunca parte uma palavra nem é cortado. Na fonte de 100% nada muda. Quando uma palavra não cabe, só aquele rótulo encolhe, em passos de 5%, até caber.
- Usado em `CollectionScreen.kt` ("Montar deck", o botão de compra e o rank no detalhe da carta) e em `DeckSelectionScreen.kt` (os selos "Alternativa" e "Emprestada" e o nome da carta).
- Novo teste de JVM `android/app/src/test/kotlin/br/com/ressonancia/prototype/ui/WordSafeTextTest.kt` (2 testes), para a regra pura que recusa quebra no meio da palavra.
- Novo teste instrumentado `android/app/src/androidTest/kotlin/br/com/ressonancia/prototype/ui/LargeFontWordSafeLabelsTest.kt` (12 testes): Coleção e loja, detalhe da carta, Montar deck e Montar deck J.4, cada um com fonte 1,0, 1,3 e 1,5, em 360 dp.
- **Prova do teste por mutante:** sem o encolhimento, o `LargeFontWordSafeLabelsTest` falha em 8 de 12 testes (`FIX-instrumentados/mutante-sem-encolher-LargeFontWordSafeLabelsTest.txt`).

**Bateria do build corrigido** (`etapa-d4/FIX-build.log`: `BUILD SUCCESSFUL in 8m 19s`, 156 de 156 tarefas executadas). As contagens foram lidas nos XML de resultado e de lint:

| Módulo | Testes | Falhas | Ignorados | Suítes | Antes da correção |
|---|---|---|---|---|---|
| `core` | 697 | 0 | 7 | 108 | 697 |
| `server` | 51 | 0 | 0 | 8 | 51 |
| `app` | 362 | 0 | 0 | 53 | 360 (+2 do `WordSafeTextTest`) |

- Lint: 0 erros, com 28 avisos no debug e 21 no release, iguais aos de antes.
- Goldens: **18/18 idênticos** (`FIX-goldens-antes.txt` = `FIX-goldens-depois.txt` = `B-goldens-*.txt`).
- Artefatos novos em `etapa-d4/FIX-artefatos-sha256.txt`. O `.aab` tem SHA-256 `52d43a31…a818a` e 37.180.027 bytes.

**Instrumentados do build corrigido** (emulador `ressonancia_api36`, debug `0.7.0-beta.2` / 50 instalado e conferido em `FIX-instrumentados/versao-instalada.txt`):

| Classe | Resultado |
|---|---|
| `ScrollCaptureGuardTest` (nova) | 2/2 |
| `LargeFontWordSafeLabelsTest` (nova) | 12/12. O mutante sem encolher dá 8 falhas em 12 |
| `CollectionAndDeckScreensTest` | 12/12 |
| `UsabilityAccessibilityTest` | 13/13 |
| `TechniqueCutInTest` | 2/2 |
| `FullBleedCardsTest` | 2/2 |
| `CardSourceDetailTest` | 3/3 |
| `PreCombatScreensFitTest` | 8/9. É a mesma falha de antes, `moreFitsWithoutScrolling` com 9 px (D4-17) |

Floorplan atualizado (`.\scripts\floorplan.ps1 refresh/describe/build`, 5 descrições novas, `recent-work.json` com a D4).

## 5. Reverificação do build corrigido

Emulador `ressonancia_api36`, release corrigido. Detalhe em `etapa-d4/R-resumo.md` e em `etapa-d4/R-reverificacao/` (160 arquivos, 71 capturas).

| Item | Comando | Resultado | Categoria |
|---|---|---|---|
| R-A. `.aab` | `Get-FileHash`, `jarsigner -verify` | SHA-256 `52d43a31fb49e7985b9ef5f3e072392fb958993fe5511450c53569ada36a818a`, 37.180.027 bytes, `jar verified.` com `CN=Ressonancia Studio` | compilado |
| R-A. APK universal | bundletool 1.17.2 `build-apks --mode=universal` (senhas por arquivo temporário, já apagado; não aparecem em nenhum dos 88 logs) | `release-universal.apk` SHA-256 `9f2c64d538fb7b9cd8405a98dca05d925558654aa3cc6f04ec31971c4e86a679`, 34.417.491 bytes | compilado |
| R-A. Assinatura e manifesto | `apksigner verify --print-certs`, `aapt2 dump badging/permissions` | v2 e v3, certificado `dcb654a9…736bcf`; `br.com.ressonancia.game`, 50, `0.7.0-beta.2`, target 36, min 26, ícone presente, **sem `INTERNET`**. `proguard.map` no `.aab` igual ao `mapping.txt` | compilado |
| R-E. Troca de build por cima com save | `adb install -r` (build corrigido sobre o build antigo da 50, com 10 ◆, Despertar Rubro comprada e decks salvos) | `Success`. Os 6 arquivos de dados ficaram **byte a byte iguais** antes, depois da instalação e depois de abrir o app. Na tela, ◆, coleção e decks estão intactos. É troca de build da mesma versionCode e da mesma chave, **não** atualização de versão | instalado |
| R-F1. Captura longa em telas roláveis | `KEYCODE_SYSRQ` na Coleção e no Montar deck | "Capture more" não é mais oferecido (`No scrollable targets found`), 0 FATAL | jogado |
| R-F1. Captura longa em diálogo | detalhe da carta com fonte 1,5, 6 capturas longas (5 fechando o diálogo no meio) | "Capture more" ainda aparece no diálogo; 0 crash (D4-15) | jogado |
| R-F1. Monkey da semente 303 | aberto pelo launcher, `monkey … -s 303 -v 10000` | 10.000 eventos, 0 CRASH, 0 ANR, 0 FATAL. As 2 capturas disparadas no meio deram `No scrollable targets found` | jogado |
| R-F3. 360 dp, fonte 1,0 / 1,3 / 1,5 | `wm density 480`, `font_scale` | A 1,0, visual igual às capturas antigas. A 1,3 e a 1,5, **todos os itens de D4-02/D4-03 corrigidos** ("Montar deck", "Desbloquear 40◆", "Alternativa", "Despertar Rubro", "Impacto do Alvorecer", "Bronze"). A 1,5 apareceram dois truncamentos menores fora da lista original (D4-19, D4-20); a D4 não tinha capturado essas telas | jogado |
| R-D. Roteiro resumido | abrir, Continuar, jogar 1 turno; Coleção → Técnicas; Mais → Sobre e Privacidade | Turno jogado; artes de Cruz do Amanhecer, Guarda Larga e Dragão do Crepúsculo batem com os `art_*.jpg`; Sobre mostra v0.7.0-beta.2 / 50; **sem** "Dupla online · teste local", sem interruptores de teste e sem campo de semente. Logcat: 0 FATAL, 0 ANR | jogado |
| R-G. Partida a frio, 3 vezes | `am start -W` pelo launcher | 757, 751 e 811 ms, **mediana de 757 ms** (a mediana de 2.976 ms em G foi medida com o emulador ainda sob carga do monkey) | instalado |

## 6. Veredito

**Pronto para pessoas: SIM**, com o `.aab` corrigido `52d43a31fb49e7985b9ef5f3e072392fb958993fe5511450c53569ada36a818a` (37.180.027 bytes, `versionCode 50`, `0.7.0-beta.2`). Ele **substitui** o `.aab` da D3 (`A7BCB82B…5846E`) como artefato da D5. O `.aab` da D3 **não** deve ser enviado.

- Os dois bloqueantes achados (D4-01, crash da captura longa; D4-02, texto partido com fonte grande) foram corrigidos com regressão e reverificados no release.
- Os dois ANRs vistos são do ambiente (D4-04, canal de GPU do emulador) e do jeito de abrir o app no teste (D4-05).
- Release limpo: sem `INTERNET` e sem ferramenta interna visível. A arte das 15 cartas da D3 está correta e a retomada preserva turno, mão e Vidas. Morte em segundo plano e reinstalação por cima não perderam save.

**Bloqueios que restam: nenhum.** Ficam sem execução, sem bloquear o envio ao Alpha:
- **49 → 50 real:** o APK da 49 se perdeu. Houve só a troca de build da 50 por cima de um save. Pelos relatórios da D1 e da D3 e pelos arquivos desta etapa, as mudanças entre a 49 e a 50 são de apresentação e não tocam o save. Isso é **só documento**, não foi medido.
- **Aparelho físico (H):** nenhum aparelho conectado. O primeiro contato em aparelho será a instalação pela Play na D5. Nela vale olhar a dupla local (D4-04) e repetir 1 semente de monkey.

**Para uma etapa própria, depois da D5:**
- D4-15: estender o guarda da captura longa aos diálogos.
- D4-19 e D4-20: fonte 1,5.
- D4-05: `launchMode`.
- D4-06: mensagem do deck salvo.
- D4-13 e D4-14: textos internos visíveis no release.
- D4-16 a D4-18: testes instrumentados desatualizados.
- Os demais itens da seção 3.

# D4 — Verificação empírica da `0.7.0-beta.2` antes de chegar às pessoas

Você é o **verificador independente**. A build `0.7.0-beta.2` (`versionCode 50`, pacote `br.com.ressonancia.game`) foi gerada na D3 por outro agente. Sua tarefa é **provar, executando**, que ela está pronta para os testadores do Alpha da Google Play, ou achar o que a impede. Desconfie dos relatórios anteriores e meça você mesmo.

Projeto: `C:\Users\sutil\dev\Pessoal\rpg-coop`. Leia antes:
- `AGENTS.md` e `docs/ROADMAP.md` (linhas A, B, C e D3 da 0.7.0)
- `entregas/evidencias-0.7.0/etapa-c-play-readiness.md`
- `entregas/evidencias-0.7.0/etapa-d3-relatorio.md`
- `entregas/play-store-0.7.0/ASSINATURA-E-UPLOAD.md`
- `scripts/start-emulator.ps1`

Notas de ambiente:
- SDK em `.tooling/android-sdk`, AVDs em `.tooling/avd`, emulador 36 em `.tooling/emulator36`.
- Defina `ANDROID_HOME`, `ANDROID_SDK_ROOT`, `ANDROID_AVD_HOME` e `ANDROID_USER_HOME` apontando para `.tooling`.
- No Gradle, `--rerun` no fim vale só para a última tarefa. Use **`--rerun-tasks`**.
- O emulador de 2 GB pode travar em execuções longas e **voltar ao APK anterior**. Rode as classes instrumentadas **uma de cada vez**. Depois de cada reinício, reinstale e confira o `versionName` com `dumpsys package` antes de contar qualquer resultado.
- O WHPX já travou na inicialização várias vezes. Se acontecer, não insista mais que duas vezes: registre e siga para os aparelhos físicos.

## Matriz de verificação

Para cada item, registre: ambiente, comando, resultado (número ou observação), evidência (arquivo) e categoria (**compilado**, **instalado**, **jogado** ou **só documento**).

**A. Artefato**
- SHA-256 do `.aab`.
- `jarsigner -verify` com `jar verified.`.
- APK universal pelo **bundletool**: baixe uma versão fixa, por exemplo `bundletool-all-1.17.2.jar`, para `.tooling/downloads/`, e assine com a chave de upload lendo `android/local.properties`, **sem imprimir senhas**.
- `apksigner verify --print-certs`.
- `aapt2 dump badging` e `permissions`. Esperado: pacote `br.com.ressonancia.game`, versionCode 50, versionName `0.7.0-beta.2`, `targetSdk` 36, `minSdk` 26, ícone presente e **sem `INTERNET`**.
- O `mapping.txt` existe.
- Tamanho do `.aab` e diferença em relação à 49.

**B. JVM**
- `core`, `server` e `app` com `--rerun-tasks`. Compare com a Etapa C: `core` 697, `server` 51, `app` 354.
- `lintRelease` e `lintDebug`.
- 18/18 goldens idênticos.

**C. Emulador API 36**
- Crie o AVD `ressonancia_api36` com `system-images;android-36;google_apis;x86_64` (pelo `sdkmanager` do `.tooling`), com 4 GB de RAM se der. Sem API 36, use o `ressonancia_api35` e registre.
- Rode a suíte instrumentada do `debug`, classe por classe. Base: 168 testes, 0 falhas, 2 opt-in ignorados.

**D. Roteiro E2E no build de release** (APK universal do bundletool, instalação limpa), com captura de cada passo:
1. Abertura.
2. Nova jornada **solo** `5.0-J.4`.
3. Luta 1 até a vitória.
4. Diamantes.
5. **Loja**: comprar uma técnica avulsa com ◆ (uma das 7 à venda).
6. **Coleção → Técnicas**, com as **artes novas da D3** aparecendo.
7. Montar baralho.
8. Luta 2: no meio do turno, `am force-stop`, reabrir e confirmar que a **retomada** está correta (mesmo turno, mão e vidas).
9. **Dupla local**, um turno com cada herói.
10. Mais → **Sobre e Privacidade**.
11. Mais → **Exportar relatório de feedback**: a tela de compartilhamento abre. Leia o texto do relatório (por exemplo, compartilhando para um app de notas ou salvando pelo `adb`) e confira que não contém dados pessoais além do esperado.

Confira também que o release **não mostra** "Dupla online · teste local", os interruptores de teste nem o campo de semente.

**E. Atualização 49 → 50**, o caminho que os testadores vão viver:
- Gere localmente o release da `versionCode 49`. Use o `app-release.apk` da Etapa C, se ainda existir com SHA-256 `8C2F5D6D…5B30`; senão, registre que não foi possível.
- Instale, jogue até ter save, ◆ e uma técnica comprada.
- Instale a 50 **por cima** com `adb install -r` e confira que save, ◆, coleção e baralho seguem intactos.

**F. Robustez**
- `adb shell monkey -p br.com.ressonancia.game --pct-syskeys 0 --throttle 40 -s <semente> -v 10000` com **3 sementes**.
- `logcat` filtrado por `FATAL EXCEPTION`, `ANR in` e `br.com.ressonancia`: o esperado é zero.
- Morte de processo em segundo plano no meio do combate (`am kill` depois de ir para a tela inicial) e reabertura.
- `font_scale` 1.3 e 1.5, e `wm density` reduzida (360 dp) nas telas de combate, loja e baralho: nada cortado ou sobreposto.
- Animações desligadas, para o cut-in de movimento reduzido.

**G. Desempenho**, só medir e reportar, sem inventar meta:
- `am start -W` a frio 5 vezes, com a mediana do `TotalTime`. Sinalize se passar de 5 s, que a Play trata como lento.
- `dumpsys meminfo` no combate.
- `dumpsys gfxinfo` (frames lentos) durante um combate.

**H. Aparelhos físicos**, se houver `adb devices` com o S25 Ultra (`SM-S938B`) ou o Galaxy A54 (`SM-A546E`):
- Repita D (resumido), E e F (1 semente).
- O pacote de release `.game` convive com o `debug` `.debug` e com o antigo `br.com.ressonancia.prototype`. **Não desinstale outros pacotes nem apague saves do autor.**
- **Ao final, desinstale do celular o `br.com.ressonancia.game` assinado localmente.** A versão da Play é assinada pelo Google e não instala por cima, e a D5 vai instalar pela Play.
- Se não houver aparelho conectado, peça ao autor para conectar por USB ou parear o ADB por Wi-Fi. Se não der, registre como "não executado".

## Se achar defeito

- **Bloqueante** (crash, ANR, perda de save, release mostrando ferramenta interna, arte errada na carta, texto cortado no fluxo principal): faça a **menor correção possível** com teste de regressão, gere de novo e repita os itens afetados. Ou devolva para a D3 com os passos para reproduzir.
- **Não bloqueante:** registre com severidade, sem corrigir.
- Não mude números, regras nem catálogo.

## Entrega

1. `entregas/evidencias-0.7.0/etapa-d4-verificacao.md`, com:
   - a matriz completa;
   - a lista dos defeitos;
   - o **veredito** "pronto para pessoas: sim ou não" e os bloqueios que restarem.

   Capturas e logs ficam em `entregas/evidencias-0.7.0/etapa-d4/`.
2. `docs/ROADMAP.md`: linha **D4** na tabela da 0.7.0 (testes por módulo, data, o que rodou em emulador ou aparelho e o que não rodou), pendências novas e "Última atualização". Não marque ✅ o que não foi executado.
3. Se mudou `android/*/src`: Floorplan (`.\scripts\floorplan.ps1 refresh`, `describe`, `android/floorplan/recent-work.json`, `build`).

## Não faça

- Não envie nada para a Play Console.
- Não imprima nem copie credenciais.
- Não chame de "testado em aparelho" o que só rodou na JVM ou foi lido em documento.

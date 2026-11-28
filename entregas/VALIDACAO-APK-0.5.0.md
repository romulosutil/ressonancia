# Validação — Ressonância 0.5.0

30/10/2026 · pacote `br.com.ressonancia.prototype` · versionCode 37 · Android mínimo API 26 · targetSdk 35 · protocolo remoto 3 (igual ao 0.3.0).

**O que mudou em relação à 0.4.0: voz do narrador na jornada, Provas (quebra-cabeças autorais), bênçãos com identidade e gatilho, e as poses do lote 5.** Especificação: [provas-e-bencaos-0.5.md](../docs/provas-e-bencaos-0.5.md). O motor mudou (`:core`); o servidor e o protocolo **não**: as Provas só existem em jornadas offline (`JourneyState.provasEnabled`), e salas remotas e saves antigos seguem o conteúdo 0.3.0. O servidor continua o 0.3.0.

## O que mudou

- **Voz (bug).** As telas da jornada (padrão desde a 0.3.0) nunca chamavam a narração; a voz só existia na aventura clássica. Agora há 10 clipes novos (Kokoro `pm_santa`, offline, −17 LUFS como os antigos): um por ato (`j_taverna`, `j_estrada`, `j_acampamento`, `j_ruinas`, `j_portao`), as Provas (`j_pantano`, `j_selos`, `j_selos_falha`), a bênção (`j_bencao`) e o fim (`j_fim`), de 5 a 12,5 s. A cena do ato, as Provas, a bênção e o fim tocam o clipe ao abrir, com legenda sincronizada e o interruptor "Voz ligada/desligada". Os 7 clipes antigos não mudaram (bytes iguais). Roteiro em `scripts/narration-script.json`; `scripts/generate-local-narration.py` ganhou `--only`.
- **Provas** (`core/puzzle`, `content/PuzzleCatalogue.kt`; tela `ui/ProvaScreens.kt`). Determinísticas, 3 layouts autorais por Prova escolhidos pela semente, estado salvo (retoma no meio), desfazer exato, resultado aplicado uma vez só. Testes resolvem cada layout por busca exaustiva.
  - *Travessia do Pântano* (ato 2): grade 5×6; Ilsa congela Água, Rhen queima Espinheiro, e **queimar derrete o Gelo vizinho** (a ordem importa). Atravessar = sem perda de Vida + empréstimo; com a relíquia, também a **Luz-fátua**; desistir = −15% (regra antiga) + empréstimo.
  - *Selos da Sentinela* (ato 4, nova opção "Decifrar os selos"): três anéis em engrenagem (girar um gira o vizinho ao contrário), giros limitados a ótimo+2, sem desfazer. Alinhou = passa sem luta, Kael começa com −1 de Carga e empréstimo da técnica das ruínas. Esgotou = Sentinela Ancestral + Eco-Lobo (luta de elite).
  - *Dica do parceiro* (utility AI sobre o solver, desempate determinístico): uma frase do outro herói apontando o melhor lance.
- **Bênçãos com identidade.** Os códigos salvos não mudam. Cada bênção tem afinidade, emblema e lenda. As três de dano plano viraram gatilhos (B, em `JourneyBalance`): **Brasa Rancorosa** (+25% no próximo Ataque de Rhen depois de perder Vida), **Olhar do Inverno** (+25% de Ilsa em alvo Congelado), **Martelo e Bigorna** (+20% no segundo golpe da dupla no mesmo alvo e turno). Nova relíquia **Luz-fátua** (só do pântano): uma vez por jornada, o herói que cairia fica com 1 de Vida. Quando uma bênção de gatilho age, o motor emite `PerkTriggered` e a arena mostra o emblema e o nome sobre o alvo. Prévia, bot e combate usam a mesma função de dano.
- **Poses do lote 5** (`scripts/art/key_lote5.py`; recorte do verde sem franja e alinhado pelos pés): Kael preparo, golpe, Fase 2 e Fase 2 preparando, arte de entrada `bg_kael_entrada`; Eco-Lobo bote; Sentinela de Lasca martelo erguido. Kael e a Sentinela de Lasca em repouso passaram a usar o sprite v2 para combinar com as poses; as pinturas antigas sem uso foram para `assets-staging/inimigos/aposentados/` (≈6 MB a menos no APK).
- **Cena do ato a 360 dp.** A primeira montagem empurrava a 2ª opção do ato para fora da tela (falha de `PolishV2LayoutTest`). Corrigido: play/pausa e "Voz" no cabeçalho, legenda ao lado da Vida, espaçamento de 6 para 4 dp; a 2ª opção volta a aparecer na borda, como na 0.3.0.

## Entrega

- [APK debug assinado](ressonancia-0.5.0-debug.apk): **59.204.612 bytes**, [SHA-256](ressonancia-0.5.0-debug.apk.sha256) `c84745778c3118c1d1dc26c2c8fc9819bb8c77dcce0a35b3a42ecc9b4e48acf7`. É o `app-debug.apk` do build final (`cmp`) e o mesmo instalado no emulador. `aapt2`: versionCode 37, versionName 0.5.0, minSdk 26, targetSdk 35.
- Certificado debug SHA-256 `b32160ef…cbecda`, o mesmo das versões anteriores: atualiza por cima da 0.4.0.
- **Servidor: sem mudança** (0.3.0).
- Evidências: [evidencias-0.5.0](evidencias-0.5.0/) (`gate-gradle.log`, `instrumented.log`, `narracao-ato1-audio.txt` e capturas).

## O que foi executado

| Verificação | Resultado |
|---|---|
| `BOT_DIGEST_SEEDS=200 BEHAVIOR_DIGEST_SEEDS=200 ./gradlew --offline cleanTest :core:test :server:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest` | `BUILD SUCCESSFUL` (2 min 53 s) |
| JVM core | **307** testes, 2 ignorados (opt-in), 0 falhas (inclui `ProvasEBencaosTest`) |
| JVM servidor | **49** testes, 0 falhas |
| JVM app | **199** testes, 0 falhas; repetido no build final da correção de 360 dp |
| Emulador API 35, 360×640 dp, classe por classe, `versionName=0.5.0` conferido antes de cada uma (build anterior à correção da cena do ato) | **32** classes, **149** testes, 148 aprovados; a falha era `PolishV2LayoutTest` (cena do ato a 360 dp). `ProvaScreensTest` 4/4 (nova). `RemoteRoomInteractionTest` 10/10 contra o servidor local 0.3.0 (porta 18080; parado e dados apagados depois). `ImpactoInteractionTest` falhou 2/2 uma vez por "Failed waiting for PixelCopy" (GPU por software) e passou 2/2 ao repetir |
| APK final (com a correção), 360×640 e 414×736 dp | `PolishV2LayoutTest` 7/7, `JourneySceneTest` 2/2, `ProvaScreensTest` 4/4 nos dois tamanhos. **As outras 29 classes não foram repetidas neste APK**; a diferença para o build anterior é só a cena do ato (`JourneyScreens.kt`, `JourneyNarration.kt`) |
| Narração | Na cena do ato 1, `dumpsys audio` mostrou um MediaPlayer do app em *started*, tipo SPEECH, mono 24 kHz (o clipe), junto da música; parado em ≈25 s. A legenda avançou. **Ninguém ouviu** |
| Calibração por simulação (não é playtest) | [calibração §13](../docs/jornada-0.3.0-calibracao.md): derrota 1ª nov+nov no Kael, Brasa Rancorosa −1,1 pp, Olhar do Inverno −0,2 pp, Martelo e Bigorna −1,7 pp, **Luz-fátua −6,8 pp** |
| Saves e tela do emulador | save original restaurado (hash igual ao backup); tela de volta a 828×1472, densidade 320 |

**Conferência visual** (capturas do app instalado, com saves montados por `JourneyEvidenceSaveCrafter` pelo diretor e motor reais; lidas uma a uma):
- `360-jornada-ato1-narrador` / `414-…`: legenda do narrador, play/pausa, "Voz ligada"; a 360 a 2ª opção aparece na borda, a 414 as duas inteiras.
- `pantano-*`: tabuleiro com células de ≈48 dp, cargas descendo, vapor quando se queima ao lado do gelo, gelo derretido (ordem importa), caminho dourado até relíquia e saída, dica da Ilsa com a célula destacada.
- `selos-*`: anéis e selos, giro com o vizinho ao contrário, giros esgotados com "A Sentinela desperta!".
- `bencao-escolha-emblemas`: três bênçãos com emblema, lenda e "Só em cooperação"; a 360 só a primeira cabe inteira (rolagem).
- `fim-da-jornada`: narrador, atos e emblemas das bênçãos.
- `kael-*`, `video-kael-*`: repouso, preparo, golpe com arco de brasa e Fase 2, sem franja verde, pés na mesma linha entre poses.
- `video-bencao-martelo-e-bigorna-age`: o emblema "Martelo e Bigorna · +20% no segundo golpe" flutua sobre o lobo-alvo.

## O que não foi feito ou não está provado

- **Nenhuma partida com pessoas nesta versão e nenhum telefone físico.** Só emulador. A voz não foi ouvida, só o estado do player.
- **Luz-fátua acima do limite de 5 pp** (−6,8 pp no novato contra Kael), mesmo uma vez por jornada. Mantida como **T**: é prêmio de habilidade, não sorteio, e a sonda supõe a relíquia em 100% das jornadas. Se o playtest confirmar, a próxima mudança D é "não age na luta do chefe".
- **Olhar do Inverno** quase não muda a derrota (−0,2 pp): possível escolha-armadilha, a conferir com pessoas.
- Na reprodução do combate, a cabeça e o tronco do Kael ficam atrás do cabeçalho e da barra de chefe a 360 dp (layout da 0.4.0, mas agora esconde parte das poses novas).
- Não mostrado: estado *alinhado* dos Selos, Luz-fátua agindo numa luta, entrada do chefe ao retomar de um save, troca de pose da Sentinela e do lobo, hitstop e tremor (quadros parados).
- Desvios de interface: tocar uma célula escolhe o poder sozinho; anéis giram só por botão (sem arrastar); uso da dica não entra no relatório.
- A Sentinela Ancestral (E3 do lote 5) não foi gerada e segue com pose única.
- Desempenho, TalkBack, fonte a 130% e lint não verificados.
- Nada foi publicado em loja e nenhuma cobrança foi criada.

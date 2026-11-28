# Validação — Ressonância 0.4.0

29/10/2026 · pacote `br.com.ressonancia.prototype` · versionCode 36 · Android mínimo API 26 · targetSdk 35 · protocolo remoto 3 (igual ao 0.3.0).

**O que mudou em relação à 0.3.3: imersão dos inimigos e do chefe (apresentação, pacotes A, D, E, F, G-chefe e H de [imersao-inimigos-0.4.md](../docs/imersao-inimigos-0.4.md), somados ao que o W11 já tinha feito: brilho de brasas, partículas, Carga e Juízo telegrafados, morte em cinza, ficha `EnemyVisualSpec`).** Regras, números, RNG, motor, bot, prévia, salvamento e protocolo não foram tocados (`:core` e `:server` sem diferença; o servidor continua o 0.3.0). Tudo lê só estado confirmado.

## O que mudou

- **Correções iniciais.**
  1. *Vinheta do Juízo*: era um retângulo vermelho translúcido de bordas duras sobre o palco (o palco não ocupa a tela toda, então uma vinheta ainda opaca na borda aparece como caixa). Agora é um gradiente radial elíptico inscrito no palco, transparente no centro, mais vermelho perto da borda e com opacidade **zero** na borda da caixa; sem moldura. Teste instrumentado compara a mesma cena com e sem telégrafo: diferença média na borda 0,15 de 255 e ≥ 10 junto ao aro.
  2. *Lobos pequenos*: ficha do lobo com `displayScale` 1,25 e subida de 16 dp (o lobo inteiro, sem rig). Como a Sentinela de Lasca tem de continuar maior que o lobo, ela passou de 1,1 para 1,3. `ActArtMappingTest` (que fixava 1,0 do lobo) foi alterado de propósito. O teste de contenção no plano (`EnemySceneInteractionTest`) agora admite a subida de 16 dp.
  3. *`DamageAccountingPresentationTest`*: investigado. **A UI estava certa; o dado do teste estava velho.** A tela mostra a soma de `overkillDamage` dos eventos do motor. O cenário visual usa `rhenAttackAbility` do conjunto de regras; desde 5.0-T.1 (0.2.0) é Impacto do Alvorecer (Bronze, 12 de dano base), não Corte Solar (10). 12 − 2 de Guarda − 3 de Vida = **7** de excesso; o literal "5" era do tempo do Corte Solar. Conferido rodando o motor (T.1 e T.2 dão `rawDamage=12`, `overkillDamage=7`). O teste agora lê o dano da própria tabela de regras e confere também o evento; passa. Isso explica as falhas "componente não exibido" desde a 0.2.4.
- **A. Palco de chefe.** Nome, Vida, Carga e intenção sobem para uma **barra de chefe** de largura total no topo do palco (`BossBar`; tags `boss-bar:`, `enemy-life:` e `enemy-intent:` mantidas). Sem rótulo sob os pés, o piso desce até 4 dp do fim do plano. Kael: `displayScale` 3,0 limitado a "pés + 40 dp" (sobe atrás dos selos do cabeçalho, que ganharam placa mais opaca e `zIndex` acima do palco). O sprite continua clicável (`enemy-sprite:`) e o chip "Escolher alvo" fica nos pés. Descoberta: a caixa do sprite era limitada pelas restrições do plano; agora usa `wrapContentSize(unbounded)`. **Medido a 360 dp (altura da pintura): lobo 75,5 → 96,5 dp; Kael ≈102 → 200 dp. Kael = 2,07× o lobo novo (2,65× o lobo antigo).** Ficou abaixo de 2,5–3× em relação ao lobo novo porque o palco de 360×640 tem só ≈225 dp de altura e o lobo também cresceu a pedido. *Faixa vazia entre heróis e mão (barra `plan-controls`, 56 dp):* **não reaproveitada**. Ela é fixa de propósito (selecionar carta não move a mão) e dois testes dependem das suas bordas; usá-la moveria a linha dos heróis a cada seleção.
- **D. Ataques** (`enemyAttackStaging`, função pura): `PREPARO` na antecipação e `GOLPE` no impacto (cai para `ESPERA` com inclinação/escala enquanto não há arte do lote 5). Lobo: salto em arco até 55% do caminho do herói-alvo e volta, com agachada e inclinação. Sentinelas: sobem 12 dp, batem, onda de poeira no chão + partículas `GROUND_DUST`. Kael: inclina para trás, corta com arco de brasa, **congela 70 ms** e treme o palco **≤ 8 dp por 250 ms**. Supremos também congelam 70 ms. Movimento reduzido: só troca de pose; sem salto, tremor, congelamento ou clarão.
- **E. Entrada do chefe** (`BossIntroOverlay`): escurece, Kael ampliado (usa `bg_kael_entrada` quando existir; ainda não existe) com cinza e brasas, faixa "Kael, General das Cinzas" e "Portador da Lasca", estrondo grave; **2,5 s** na 1ª vez por aventura, **0,8 s** nas repetições; toque pula; reduzido = cartão estático (fade de 250 ms) com o mesmo texto. Fica desligada em testes que compõem telas direto (`LocalBossIntroEnabled` falso; só `MainActivity` liga) e nunca altera estado. O relógio do cartão só começa 3 quadros depois do primeiro desenho, para a decodificação das pinturas não consumir a entrada.
- **F. Fase 2:** no `BossPhase2Entered`: clarão laranja (não em movimento reduzido), tremor, poses `FASE2_*` quando existirem; hoje, brilho +0,3, tom avermelhado, brasas contínuas na armadura e gradação quente persistente na tela inteira (sem borda). O texto "despertou!" continua.
- **G (Kael).** Golpe final em câmera lenta (×2 no tempo do quadro e da dissolução), rachaduras de luz brancas, desmorona em cinza, depois o fluxo de vitória existente.
- **H. Som.** Seis efeitos sintetizados (`scripts/audio/make_boss_sfx.py`, numpy, 22,05 kHz mono PCM16, pico ≤ 0,9, sem clipping, laço do zumbido sem emenda): `sfx_juizo_charge`, `sfx_boss_heavy_hit`, `sfx_boss_intro_boom`, `sfx_boss_fall`, `sfx_stone_slam`, `sfx_wolf_snarl`, mais `music_boss_drone`. Os ids vêm da ficha (`EnemySounds`). Com chefe vivo a trilha de batalha toca a 1,06× (1,12× na Fase 2) com o zumbido por baixo; respeita interruptores, foco e rebaixamento. Ver [audio-combate.md](../docs/audio-combate.md).
- **Limpeza do rig do lobo:** `scripts/preview-wolf-assembly.py`, `record-articulated-wolf.ps1` e `test-articulated-wolf-release.ps1` removidos (cópia em `.work-backups`); `docs/eco-lobo-articulado-0.1.16.md`, `docs/revisao-combate-rig-parado.md`, a nota de `direcao_de_arte.md` e o título da 0.1.16 no README marcados como históricos.
- Arquivos: novo `ui/EnemyStaging.kt`; alterados `EnemyVisualSpec.kt`, `EnemyImmersion.kt`, `EnemySceneVisuals.kt`, `BattlefieldStage.kt`, `BattlePlaybackScreen.kt`, `CombatScreen.kt`, `ArenaParticles.kt`, `JourneyCombatExtras.kt`, `MainActivity.kt`, `SoundEffectsManager.kt`, `build.gradle.kts`; sete recursos em `res/raw`.

## Entrega

- [APK debug assinado](ressonancia-0.4.0-debug.apk): **56.222.682 bytes**, [SHA-256](ressonancia-0.4.0-debug.apk.sha256) `8f4cc73bd225678636b4db934b2531497f8cbbeb2cd0a15aedf891fe43233224`. `aapt2`: pacote, versionCode 36, versionName 0.4.0, minSdk 26, targetSdk 35. É o `app-debug.apk` do build final (`cmp`); nenhum arquivo-fonte é mais novo que ele.
- Certificado debug SHA-256 `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda` (`apksigner verify --print-certs`), o mesmo das versões anteriores: atualiza por cima da 0.3.3.
- **Servidor: sem mudança** (0.3.0).
- Evidências: [evidencias-0.4.0](evidencias-0.4.0/) (`gate-gradle.log`, `instrumented.log`, `perf-gfxinfo-*.txt` e 36 capturas).

## O que foi executado

| Verificação | Resultado |
|---|---|
| `BOT_DIGEST_SEEDS=200 BEHAVIOR_DIGEST_SEEDS=200 ./gradlew --offline cleanTest :core:test :server:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :server:installDist` | `BUILD SUCCESSFUL` (3 min 14 s), no build final |
| JVM core | **283** testes, 2 ignorados (opt-in), 0 falhas |
| JVM servidor | **49** testes, 0 falhas |
| JVM app | **187** testes (168 + `EnemyStagingTest` 10 + ajustes em `EnemyVisualSpecTest`, `ActArtMappingTest`, `ArenaParticlesTest`), 0 falhas |
| Emulador API 35, 360×640 dp (`wm size 720x1280`, densidade 320), classe por classe, `versionName=0.4.0` conferido antes | **31** classes, **145** testes, **todas aprovadas**, incluindo `DamageAccountingPresentationTest` (corrigido) e `BossStagingVisualTest` (16, nova). `RemoteRoomInteractionTest` 10/10 contra o servidor local 0.3.0 (`:server:installDist`, porta 18080; parado e dados temporários apagados depois). `EnemyImmersionSaveCrafter` é ferramenta de desenvolvimento, fora da contagem. A passada foi feita num build com o mesmo código-fonte do APK entregue (o APK foi reconstruído depois, sem alteração de fonte) |
| `BossStagingVisualTest` também a 414×736 dp (`wm size 828x1472`) | 16/16 |
| Desempenho (`dumpsys gfxinfo`, emulador com **GPU por software**) | Kael parado com Juízo, Carga 3, brasas, anel e vinheta: 581 quadros, **52% lentos, mediana 46 ms** (p90 57 ms). Reprodução de um turno (cartas voando): 244 quadros, **71% lentos, mediana 57 ms** (p90 109 ms). Antes do W11, cena parecida: 40% e 44 ms. **Não representa telefone**: a GPU por software domina; não há medição em aparelho |
| Saves e tela do emulador | save original restaurado byte a byte (`diff -r` do tar de antes e depois); tela de volta a 828×1472, densidade 320 |

**Conferência visual** (capturas lidas uma a uma, 360 e 414 dp, em [evidencias-0.4.0](evidencias-0.4.0/); `app-real-*` = app instalado com save montado pelo `EnemyImmersionSaveCrafter`; `quadro-*` = teste instrumentado com progresso fixo, mesmo renderizador):
- `palco-chefe` (real e quadro): Kael grande sobre o Portão, barra de chefe legível no topo com o selo "Ato 5 de 5" e o menu ao lado, anel de Carga sob os pés, mão e heróis sem mudança. A barra cobre ombros e peito do Kael (translúcida); a cabeça fica acima dela.
- `juizo-vinheta-suave`: halo vermelho nas bordas sem retângulo nem moldura; marcadores "Principal/Secundário" nos heróis.
- `fase2` (real) e `quadro-fase2-clarao`: grade quente vermelha, barra de Vida em vermelho com "II", brasas; o clarão laranja envolve o chefe.
- `ato2-lobos-novo-tamanho`: lobos claramente maiores que na 0.4-dev.
- `quadro-ataque-lobo-salto`, `quadro-ataque-sentinela-preparo` e `-pancada-poeira`, `quadro-ataque-kael-preparo` e `-golpe-corte-brasa`: salto em direção ao herói, anel e poeira no chão, arco de brasa do Kael.
- `quadro-derrota-kael-rachaduras` e `-cinza`: rachaduras de luz brancas no peito e depois blocos de cinza; a barra já mostra "Vencido".
- `entrada-chefe-meio` e `entrada-movimento-reduzido` (real, em 360 e 414, extraídos de gravação de tela do emulador; e quadros do teste): arte ampliada do Kael, nome e subtítulo legíveis sobre o degradê inferior.

## O que não foi feito ou não está provado

- **Nenhuma partida com pessoas e nenhum telefone físico.** Só emulador.
- **Som não foi ouvido.** Os arquivos foram checados por análise espectral e o app tocou Kael (música de chefe com `PlaybackParams`, zumbido) sem exceção nem aviso no log, mas ninguém escutou o resultado, a velocidade 1,06×/1,12× nem o rebaixamento. Alto-falantes de celular reproduzem pouco abaixo de ~120 Hz (o script cria harmônicos para compensar).
- **Ataque, Fase 2 e queda de Kael não foram vistos numa luta real até o fim.** Os quadros de ataque, clarão e queda vêm de testes com progresso fixo; em reprodução real só foi gravado um turno em que o bot teve o Juízo cancelado por Ilsa. Hitstop (70 ms) e câmera lenta (×2) estão em código e nos testes de lógica (`EnemyStagingTest`), não foram medidos em tela. Tremor e congelamento não aparecem em quadros parados.
- **Arte do lote 5 pendente:** poses `PREPARO`, `GOLPE`, `FERIDO`, `FASE2_ESPERA/PREPARO` de cada inimigo e `bg_kael_entrada`. Hoje o app usa a pose de repouso com inclinação/escala/brasas e o sprite ampliado na entrada.
- Kael a 2,07× o lobo novo, não 2,5–3×; a faixa `plan-controls` não foi reaproveitada (ver acima).
- No emulador, o primeiro desenho do combate decodifica pinturas grandes e a tela fica preta por ≈1–2 s antes da entrada do chefe; em telefone real deve ser bem menor, mas não foi medido.
- Lint, TalkBack, fonte a 130% e 320 dp não verificados.
- Nada foi publicado em loja e nenhuma cobrança foi criada.

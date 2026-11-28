# E3 · Animação, game feel e áudio

27/11/2026 · Ressonância `0.7.0-beta.6` · build 54

## Implementação

- A faixa das Técnicas usa arte por rank, selo Bronze, Prata ou Ouro e linhas de energia. A faixa fica na área de leitura, abaixo do palco e das barras de Vida, Carga e Intenção.
- Golpes de Rhen têm corte de brasa. Os de Ilsa têm facetas cristalinas. Ponte, promoção pelo Elo e Ressonância Dupla ligam a dupla por um arco dourado. Fusão e promoção antecipam a chegada da carta e sincronizam o brilho do metal com a troca de arte.
- Gatilho Contínuo tem batidas sobre o total confirmado por alvo. O quadro de transbordo acompanha a troca de alvo. A marca do Golpe Adiado recebe um losango e, na detonação, um anel adicional.
- Toque, arraste e encaixe usam resposta elástica. A sinergia tem rótulo estável com borda pulsante. O medidor de Centelhas e o aviso dos dois Supremos ganham destaque ao completar.
- Voltéria tem música original de exploração e combate, com pulso de Sobrecarga. Provas usam uma cama mais calma. A música muda de contexto em 650 ms. O drone aumenta na Fase 2, e a cama baixa brevemente para os sinais de vitória e derrota. Narração, música e efeitos conservam suas chaves independentes.
- A preferência de movimento reduzido e a escala de animações do Android igual a zero usam faixas, cartas e marcas estáticas. Pausar, abrir o Histórico e sair para segundo plano param o cursor e os efeitos de som da reprodução.

Os quadros usam os eventos confirmados e os dados do catálogo. Motor, servidor, protocolo e formato de salvamento seguem o contrato vigente. [Plano e orçamentos](plano-animacao-audio.md)

## Ativos locais

O gerador usa Python e FFmpeg com Vorbis. Os três loops de Voltéria e a faixa das Provas têm 200.310 bytes. Os seis efeitos PCM mono têm 111.624 bytes, cada um abaixo de 40 KB. O total novo é de 311.934 bytes. A pasta original tinha 40 arquivos e 4.834.590 bytes. [Gerador](../../scripts/generate-e3-audio.py)

O AAB congelado do build 52, último artefato anterior disponível na auditoria, tinha 41.935.739 bytes. O build 53 já identificava o trabalho E2 quando a E3 reservou o build 54.

## JVM e lint

A bateria offline com `--rerun-tasks` executou `:core:test`, `:server:test`, `:app:testDebugUnitTest`, `:app:compileDebugAndroidTestKotlin`, `:app:compileReleaseKotlin`, `:app:lintRelease` e `:app:lintDebug`.

| Módulo | Casos | Ignorados | Falhas |
|---|---:|---:|---:|
| Motor | 701 | 7 | 0 |
| Servidor | 51 | 0 | 0 |
| Aplicativo | 385 | 0 | 0 |

Os 18 digests dourados de referência foram preservados. O lint encontrou zero erros e 7 avisos em cada variante. Os testes da E3 cobrem o limite de 48 partículas, o cursor e sua pausa no impacto, a desativação de movimento, o anúncio único da técnica, os perfis por herói e nível e a seleção e fallback das faixas.

## Emulador API 36

Os turnos dirigidos foram resolvidos pelo motor e reproduzidos no `ressonancia_api36` em retrato a 360×640 dp. As capturas mostram o corte de Rhen, os estilhaços de Ilsa, o transbordo do Gatilho Contínuo, a fusão para Prata, a promoção para Ouro, a Ponte, a Ressonância Dupla, a Rede em Sobrecarga, a marca e a detonação do Golpe Adiado e a entrada na Fase 2. O mesmo roteiro foi executado com a preferência de movimento reduzido, escala de animações 0 e fonte 1,5.

O teste em 360 dp cobre a posição da faixa abaixo da arena, a disponibilidade do botão Pular animação e a separação entre a Vida do Eco-Lobo, a ficha dos heróis e a carta que muda de nível. Na fonte 1,5, a arte de rank desce para a área da mão quando o espaço acima dos indicadores fica curto. Os resumos compactos de Intenção ainda usam reticências com fonte grande quando a frase excede a área disponível. O texto integral está na descrição de acessibilidade do inimigo.

Os dois roteiros passaram na compilação final. Há 24 imagens extraídas das gravações do compositor e dois vídeos capturados com `adb shell screenrecord`, exportados a 30 fps sem faixa de áudio. A gravação normal dura 59,7 s e a reduzida dura 31,5 s.

- [Combate com animações](etapa-e3/combate-normal-30fps.mp4)
- [Movimento reduzido, animações 0 e fonte 1,5](etapa-e3/combate-reduzido-30fps.mp4)
- [Fusão para Prata](etapa-e3/04-fusao-prata.png), [promoção para Ouro](etapa-e3/05-elo-ouro.png) e [Fase 2 na Sobrecarga](etapa-e3/10-kael-fase2.png)

As reexecuções totalizaram **51 casos distintos aprovados** em oito classes.

| Classe | Casos |
|---|---:|
| `TechniqueCutInTest` | 2 |
| `CardTierArtUiTest` | 4 |
| `WorldVisualThemeTest` | 3 |
| `BossStagingVisualTest` | 18 |
| `LargeFontWordSafeLabelsTest` | 17 |
| `ScrollCaptureGuardTest` | 3 |
| `BattlePlaybackFlowTest` | 2 |
| `BattleFeedbackCaptureTest` | 2 |

Durante as reexecuções, a preparação de cenas passou a usar IDs distintos de replay. A verificação de fonte grande usa uma carta com variantes de arte e lê a legenda após rolar. O teste do diálogo aguarda o quadro em que o Compose aplica o bloqueio de captura longa.

O Monkey inicial, semente 5403, foi interrompido no evento 4.396 por um ANR da cortina de notificações do Android. A rodada final no APK debug, semente 5406, usou toques, gestos e relançamentos pelo launcher. Injetou **10.000 eventos** e registrou **zero crashes e zero ANRs** na janela da rodada. [Log final](etapa-e3/monkey-crash-ANR.txt) · [Log do incidente no sistema](etapa-e3/monkey-primeira-tentativa-ambiente.txt)

| Coleta via `dumpsys gfxinfo` | Quadros | Quadros com jank | p50 | p95 |
|---|---:|---:|---:|---:|
| [Reprodução normal, com instrumentação e gravação](etapa-e3/gfxinfo-normal.txt) | 406 | 98,52% | 77 ms | 150 ms |
| [Movimento reduzido, com instrumentação e gravação](etapa-e3/gfxinfo-reduzido.txt) | 25 | 88,00% | 97 ms | 400 ms |
| [Monkey](etapa-e3/gfxinfo-monkey.txt) | 142 | 97,89% | 85 ms | 2.200 ms |

A coleta ficou acima do orçamento de 16,7 ms por quadro. Os dois roteiros usam o relógio de testes e a gravação roda junto com a renderização do emulador. A coleta em combate completo no Galaxy S25 Ultra está abaixo.

## Galaxy S25 Ultra

Em 27/11/2026, o APK debug instalável do build 54 (`0.7.0-beta.6`) executou o treino **Impacto do Alvorecer · Ouro** no Galaxy S25 Ultra (SM-S938B, Android 17/API 37). A luta usou Rhen com o bot de Ilsa, regras `5.0-T.2`, semente `20261019`, reprodução a 1×, movimento reduzido desligado, fonte 1,0 e animações do sistema em 1,0. A tela estava em 1440×3120 com densidade de 600 dpi. O perfil debug começou sem aventura salva.

O Eco-Lobo caiu no turno 1. A Sentinela chegou ao turno 3 com 25 de Vida e caiu no terceiro turno. A reprodução final chegou ao quadro 18 de 18, com **vitória**, Rhen com 72/80 de Vida e Ilsa com 60/60. [Turno 1](etapa-e3/s25-ultra/turno-1.txt) · [Turno 2](etapa-e3/s25-ultra/turno-2.txt) · [Estado final do jogo](etapa-e3/s25-ultra/resultado-combate.json)

| `adb shell dumpsys gfxinfo br.com.ressonancia.game.debug framestats` | Resultado |
|---|---:|
| Quadros renderizados | 16.734 |
| Quadros com jank | 80 (0,48%) |
| Quadros com jank pelo cálculo anterior do Android | 3.072 (18,36%) |
| p50 / p90 / p95 / p99 | 12 / 18 / 20 / 26 ms |

Os contadores foram zerados antes da primeira jogada e lidos após a vitória. A janela inclui planejamento, espera entre toques ADB, os três replays e alternâncias de primeiro plano entre turnos. A mediana ficou abaixo de 16,7 ms e o p95 ficou acima desse orçamento. [Coleta gfxinfo](etapa-e3/s25-ultra/gfxinfo-combate.txt) · [Marcos do combate](etapa-e3/s25-ultra/marcos-combate.txt)

O Android reportou a sessão de música do jogo em reprodução e canais estáticos de efeitos ativos durante os golpes, na saída `AUDIO_DEVICE_OUT_SPEAKER`. Música e efeitos estavam ligados. O volume de mídia estava no nível 2 de 15, sem mudo. Em uma reprodução de conferência após a luta cronometrada, o autor confirmou que ouviu a trilha de fundo e os efeitos dos golpes pelos alto-falantes do aparelho. Narração, música de Voltéria e transições seguem pendentes em P33. [Áudio no turno 2](etapa-e3/s25-ultra/audio-turno-2.txt) · [Áudio no turno 3](etapa-e3/s25-ultra/audio-turno-3.txt)

## Artefatos locais e instalação

| Artefato | Bytes | SHA-256 |
|---|---:|---|
| [AAB release](../../.tooling/e3-release-54/ressonancia-0.7.0-beta.6.aab) | 42.256.513 | `650de4353b093d0c4e26e11cd1006b15ac5547a09b50485264e7c02cbdb1562f` |
| [APK debug](../../.tooling/e3-release-54/ressonancia-0.7.0-beta.6-debug.apk) | 54.822.223 | `2b3c85bac32cd0c9c18ee15c5cdc445dad01edead9ce9512f5a04dff0c23f262` |
| [APK release](../../.tooling/e3-release-54/ressonancia-0.7.0-beta.6-release.apk) | 39.474.664 | `1f7edd9a4c9d8287267a9be4cd31346fea64d56921d40823b2ad143ca33cd871` |

O AAB cresceu **320.774 bytes** em relação ao build 52, abaixo do teto de 4 MB. `jarsigner -verify` retornou `jar verified`, com avisos do certificado autossinado, ausência de carimbo de tempo e divergência de leitura em `JarInputStream`. `apksigner verify` aprovou os dois APKs. `aapt2` confirmou o pacote `br.com.ressonancia.game`, versão 54, SDK de destino 36 e manifesto release sem `android.permission.INTERNET`. O `bundletool validate` também aprovou a estrutura do AAB. As [notas da versão em pt-BR](../play-store-0.7.0/FICHA-PLAY-STORE.md) estão na ficha da loja.

Para instalar o debug a partir da raiz do projeto, selecione um aparelho listado em `adb devices` e substitua `SERIAL` pelo seu identificador.

```powershell
adb -s SERIAL install -r .tooling/e3-release-54/ressonancia-0.7.0-beta.6-debug.apk
adb -s SERIAL shell am start -n br.com.ressonancia.game.debug/br.com.ressonancia.prototype.MainActivity
```

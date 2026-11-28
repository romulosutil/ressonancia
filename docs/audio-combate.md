# Áudio 0.1.3 — RPG 16-bit e mestre local

21 de outubro de 2026. A revisão substitui as camas procedurais de 0.1.2 por composições de RPG retro, e acrescenta sete falas locais. Não foi usada assinatura, geração ou crédito da Runway. O APK funciona offline com os arquivos prontos.

## Origem e licenças

| Conteúdo | Autor e fonte | Licença verificada | Alteração |
|---|---|---|---|
| Batalha, 59,179 s | HydroGene, [16-bit - Battle Theme I](https://opengameart.org/content/16-bit-battle-theme-i) | [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/) | Parte loop, sem intro; ganho 0,7, limitador e Ogg Vorbis |
| Exploração, 64 s | Emma_MA, [SNES RPG Overworld](https://opengameart.org/node/63525) | CC0 1.0 | Versão revisada II, com instrumentos licenciados; ganho 0,85, limitador e Ogg |
| Cursor e confirmação | KillaMaaki, [JRPG Style UI Sounds](https://opengameart.org/content/jrpg-style-ui-sounds) | [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) | Ganho 0,75, limitador e conversão mono/44,1 kHz; renomeados |
| Outros 12 efeitos | Síntese procedural original do projeto | Originais | Reamostragem a 16 kHz, quantização parcial a 12 bits, filtro e entrega PCM16/44,1 kHz |
| Sete falas do mestre | Kokoro-82M v1.0, voz `pm_santa`, pt-BR, velocidade 0,91 | [Pesos Apache-2.0](https://huggingface.co/hexgrad/Kokoro-82M); [runtime MIT](https://github.com/thewh1teagle/kokoro-onnx) | Filtro de graves, equalização leve, compressão e normalização a −17 LUFS/−2 dBTP antes de Vorbis |

As trilhas são composições distribuídas pelos autores para essa estética, não gravações extraídas de jogos comerciais. A versão antiga de Overworld com instrumentos retirados de outro jogo não foi usada; o arquivo baixado é o II revisado apontado na página do autor.

Créditos completos: `android/app/src/main/assets/AUDIO_CREDITS.txt`, empacotado no APK, e [registro JSON](audio-credits-0.1.3.json). A tela de configurações também mostra autores, fontes, licenças e modificações em seus detalhes.

## Mestre narrador

Personagem original: **Guardião do Elo**, voz masculina madura e serena em português. Não foi clonado ator nem voz de personagem de filme. A máquina tinha uma GPU de 8 GB, mas o caminho escolhido foi Kokoro em CPU, reutilizando pesos locais e mantendo geração leve e gratuita. A voz é uma primeira aproximação do tom de mago idoso; avaliação de sotaque, timbre e pronúncia dos nomes depende de audição humana.

Foram aproveitados o caminho local e as recomendações de frases curtas/mixagem da skill [extreme-motion-design](https://github.com/dev-isaacmello/extreme-motion-design). O jogo continua nativo em Kotlin/Compose. Não foi criado um vídeo nem embutido Remotion no aplicativo; os gates de render de vídeo da skill não são apresentados como validação do APK.

| Fala | Duração |
|---|---|
| Abertura da taverna | 10,7 s |
| Fogueira após vila | 9,6 s |
| Fogueira após rastros | 10,1 s |
| Kael após descanso | 7,1 s |
| Kael após preparar Ponte | 7,3 s |
| Desfecho da vila | 8,5 s |
| Desfecho dos rastros | 7,9 s |

Cada frase foi sintetizada separadamente e seu comprimento real medido. Os intervalos de legenda vêm dessas durações; não se afirma alinhamento por palavra. A posição real do MediaPlayer dirige a legenda e o deslocamento suave da imagem. Pausar a voz pausa o movimento ligado a ela; movimento reduzido mantém a imagem estável. Sem voz, a imagem usa avanço lento independente e as legendas continuam disponíveis.

A fala é selecionada pelos fatos confirmados de rota/preparação. Ela não muda o motor, a escolha nem seus custos. Não bloqueia os botões. Consequência mecânica aparece antes de confirmar; texto completo abre em **Ler**. Votos do outro jogador não são narrados. A fala para na passagem do aparelho e ao sair da cena. Reabrir uma cena pode reproduzi-la novamente, sem repetir consequências.

## Mistura e ciclo de vida

Trilha de batalha/exploração com transição de 500 ms; efeitos em SoundPool e falas/faixas em MediaPlayer. A música baixa durante a fala e em impactos. Preferências independentes para voz, música e efeitos, com persistência compatível com saves antigos. A ausência do novo campo nos saves usa voz ligada como padrão. O app respeita volume de mídia, perde/recupera foco, pausa em segundo plano e libera os players no encerramento.

[Amostra da abertura com trilha](../entregas/previa-mestre-0.1.3.mp3). Essa amostra foi oferecida para audição; não há aprovação humana de timbre registrada nesta entrega.

## Reprodução e evidência

- Roteiro: `scripts/narration-script.json`.
- Gerador: `scripts/generate-local-narration.py`. Dependências locais em `.tooling/tts-libs`, pesos em `KOKORO_DIR` ou cache `~/.cache/motion-design/kokoro`.
- Execute `python scripts/generate-local-narration.py --audition` para a abertura/mix, ou sem a opção para todas as falas e o catálogo Kotlin de intervalos.
- A versão disponível de `kokoro-onnx` era 0.4.7. O gerador usa `create` e tempos reais por frase; não depende da função `create_timed` citada na skill instalada.
- Downloads de origem e mixagens intermediárias ficam em `.tooling/audio-16bit` e `.tooling/narration-local`; não entram no APK como ferramentas/modelos.
- **23 arquivos decodificados sem erro**, com durações/hashes em `.tooling/audio-16bit/audio-checks.json`.
- Audição no Android, latência, interrupção por chamada, transição de faixas, volume em fones e emenda de loop continuam pendentes de aparelho.

O gerador procedural antigo `generate-battle-audio.py` registra a produção de 0.1.2; executá-lo substitui também as músicas. Não o use sozinho para refazer a seleção musical atual.

## 0.4.0 — efeitos de inimigos e música de chefe

Todos sintetizados por `scripts/audio/make_boss_sfx.py` (numpy, sementes fixas, 22,05 kHz mono PCM16, pico normalizado sem clipping, sem amostras de terceiros; licença: originais do projeto). Como alto-falantes de celular quase não reproduzem abaixo de ~120 Hz, o script satura o grave para criar harmônicos audíveis em 120–1400 Hz.

| Arquivo | Duração | Uso |
|---|---|---|
| `sfx_juizo_charge.wav` | 1,55 s | ronco crescente quando o Juízo é anunciado e no início do golpe especial de Kael |
| `sfx_boss_heavy_hit.wav` | 0,75 s | impacto de cada golpe de Kael |
| `sfx_boss_intro_boom.wav` | 2,10 s | entrada do chefe |
| `sfx_boss_fall.wav` | 2,20 s | queda de Kael (golpe final, em câmera lenta) |
| `sfx_stone_slam.wav` | 0,55 s | pancada das Sentinelas |
| `sfx_wolf_snarl.wav` | 0,60 s | rosnado no início da investida do lobo |
| `music_boss_drone.wav` | 8,00 s, laço sem emenda | camada grave sob a trilha de batalha com chefe |

Música de chefe: `MediaPlayer` da trilha de batalha com `PlaybackParams` a 1,06× (1,12× depois do `BossPhase2Entered`) e o zumbido em `MediaPlayer` próprio (volume 0,22, entrada em 1,5 s). Respeita os interruptores de música e de efeitos, o foco de áudio, o rebaixamento por fala e por impacto, e o segundo plano. **Não foi ouvido em aparelho**: a verificação foi de compilação, execução sem exceção no emulador e inspeção espectral dos arquivos.


# Eco-Lobo com quatro patas apoiadas

27/11/2026 · Ressonância 0.7.0-beta.10 · build 58

A pose de espera mostra o Eco-Lobo de pé. A pintura mantém a pelagem e as placas escuras, as fissuras de brasa e a cauda curva da referência. A ficha visual mede o centro de cada pata para que a sombra encontre as solas. Na investida, o jogo troca para a pintura do bote e volta à pose de espera no fim.

## Arte e integração

- Ferramenta ImageGen integrada, em modo de edição da pintura do próprio projeto. Referência `sprite_eco_lobo_v2.webp`. A arte nova é `sprite_eco_lobo_repouso.webp` e a máscara emissiva é `sprite_eco_lobo_repouso_glow.webp`.
- A imagem original saiu em RGBA a 1254×1254. O recorte foi ajustado proporcionalmente para 1100 px de largura e posicionado na caixa já usada pelo bote, 1142×1378, com 8 px transparentes abaixo da sola mais baixa. As quatro solas ficaram em uma faixa de 8 px na pintura importada. A máscara de 571×689 usa os limiares de brasa da família do Eco-Lobo. Os dois WebP usam compressão sem perdas.

## APK e verificação de compilação

O [APK debug assinado](../../.tooling/wolf-idle/build/app/outputs/apk/debug/app-debug.apk) tem 54.565.146 bytes. O `apksigner` confirmou a assinatura v2. O SHA-256 é `c48730ca4ac1197dd8496154ba6189922a19fefaf46d40c7ea86b658b857b41f`. A rodada JVM desta entrega cobre o app e aprovou 387 testes. Lint debug com 0 erros e 9 avisos.

Em um Android 8 ou superior, abra o APK para instalar o pacote de desenvolvimento `br.com.ressonancia.game.debug`. Para instalação pelo terminal na raiz do projeto, substitua `SERIAL` pelo identificador apresentado pelo primeiro comando.

```powershell
.\.tooling\android-sdk\platform-tools\adb.exe devices -l
.\.tooling\android-sdk\platform-tools\adb.exe -s SERIAL install -r .\.tooling\wolf-idle\build\app\outputs\apk\debug\app-debug.apk
```

## Luta completa no Galaxy S25 Ultra

Galaxy S25 Ultra (SM-S938B), Android 17/API 37, tela de 1440×3120, fonte 1,0 e reprodução a 1×. O SHA-256 do APK instalado coincide com o do arquivo acima. No próprio jogo, iniciei **Nova jornada**, escolhi **Proteger a vila**, usei os baralhos iniciais e joguei com Rhen e Ilsa bot. Regras 5.0-J.4, semente `8953975788306506617`. Os comandos foram feitos por toques via ADB. Os quatro replays chegaram ao fim.

| Turno | Vida dos Eco-Lobos ao fim | Vida de Rhen e Ilsa | Replay |
|---|---|---|---|
| 1 | 24 e 90 | 68 e 52 | 47/47 |
| 2 | 0 e 90 | 68 e 40 | 24/24 |
| 3 | 0 e 23 | 68 e 40 | 42/42 |
| 4 | 0 e 0 | 68 e 40 | 15/15 · vitória |

Em repouso, as patas ficaram visualmente apoiadas e as sombras pequenas apareceram junto às solas. No primeiro replay, os lobos deixaram o chão para o bote e voltaram à pose apoiada. A pata traseira do lobo do fundo se sobrepõe ao barril pintado à direita na tela inicial da vila, o que ainda pode confundir o plano de apoio nesse ponto. O perfil original foi restaurado com SHA-256 idêntico por arquivo.

[Chegada gravada](eco-lobo-repouso/chegada.mp4) · [Repouso no Galaxy](eco-lobo-repouso/01-repouso-turno-1.png) · [Replay do primeiro turno](eco-lobo-repouso/turno-1.mp4) · [Fim do primeiro replay](eco-lobo-repouso/02-fim-replay-turno-1.png) · [Vitória](eco-lobo-repouso/03-vitoria.png)

### Prompt usado no ImageGen

```text
Edit the reference sprite as a NEW idle/standing pose of the exact same Eco-Lobo for Ressonância, a 2D portrait fantasy RPG. Reference image is the character to preserve: charcoal/slate graphite rock plates mixed with dark sharp wolf fur, luminous narrow amber-orange magma fissures, orange eyes, short sharp ears, fearsome but controlled expression, pointed stylized anime/comic ink, carved painterly edge highlights, long raised curved brush tail. Keep the same wolf identity, compact powerful torso, similar overall framing and scale, facing toward screen-left at a low three-quarter view (muzzle left, tail right, nearly side-on so all FOUR legs distinctly visible). Important action: wolf is standing firmly at rest, braced on FOUR anatomically correct flat paws. Change the legs and weight distribution for this. Near forelegs extend straight down under chest rather than reaching ahead, elbows relaxed; hind legs go down under rump with canine hocks, spread moderately for a weight-bearing stance. Show exactly four distinct paw silhouettes, standing toes and pads pointing left with toes flat against a shared level plane. All four paw soles must fall in the bottom 3–5% of the silhouette height, slight subtle perspective difference only. Do not have any paw tucked, suspended, curled under, stretched forward, or mid-step. Head tense and raised slightly, looking at the heroes, tail raised and curved as in character. One full uncropped isolated character centered, near-square portrait frame with generous transparent margin around all extremities. Genuine transparent RGBA backdrop. No visible floor, no shadow, no halo, no ember particles outside the body, no gray bars, no text. Preserve detailed claw and rock anatomy and dominant dark cool gray with incandescent orange accents. Strongest requirement: stable four planted paws and faithful same identity.
```

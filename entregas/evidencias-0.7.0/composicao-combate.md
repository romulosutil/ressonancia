# Composição cinematográfica do combate

29/11/2026 · Android · `0.7.0-beta.18` · build local 66

O palco usa a luz da própria arena para situar cada inimigo. No Galaxy S25 Ultra, os 48 testes das quatro suítes visuais passaram e o replay chegou à vitória nas três execuções finais. A meta de 60 fps sustentados permanece em P37. O p95 mediano do `gfxinfo` ficou em 20 ms nos dois APKs, enquanto o custo mediano de CPU por quadro e a maior pausa aumentaram.

## Instalação

[APK debug assinado](../../.tooling/arena-cinema/ressonancia-cinematico-debug.apk) · 56.918.484 bytes · assinatura APK v2 verificada. Pacote `br.com.ressonancia.game.debug`. O build conserva o versionCode 66 da revisão local de referência. O SHA-256 identifica o binário medido.

```text
DD4219E73FB8AD70CF73E5663DFBBFCC243EE0FE02671C9E730BAFF9B4818D17
```

Com o aparelho autorizado por ADB, execute na raiz do projeto:

```powershell
adb install -r .tooling/arena-cinema/ressonancia-cinematico-debug.apk
```

## O que mudou no palco

- **Inimigos e piso.** A cor e a direção da luz são compartilhadas por cenário. O contorno recebe luz de um lado e a sombra projetada se alonga para o outro. A sombra de contato acompanha os apoios e perde força quando o inimigo salta. Uma névoa cobre aproximadamente 12,7% da base do sprite. Os inimigos de trás se aproximam da cor do horizonte.
- **Matilha da Vila.** O lobo de trás muda de posição e orientação em repouso. Isso libera a leitura do focinho e separa os apoios do barril. A nova composição usa o mesmo estado de combate.
- **Arraste e retratos.** Um alvo válido recebe um reflexo no corpo e no piso, em brasa para Rhen, gelo para Ilsa e ouro para a Ponte. As bordas dos retratos indicam foco, Guarda e impacto. Os dois retratos pulsam juntos quando a carta destacada indica sinergia ou foi armada pelo parceiro.
- **Cenários.** Nos impactos, a pintura, os inimigos e o primeiro plano acompanham a câmera em intensidades diferentes. Vila, Estrada e Portão têm luz quente e refração localizada. Nas Ruínas, os feixes de poeira recebem luz mineral fria. Em Voltéria, cinco pinturas de combate recebem névoa e reflexos arcanos. As pinturas foram geradas durante a produção e incluídas como WebP no APK.
- **Compatibilidade.** O caminho acelerado em API 33+ usa AGSL. O caminho Canvas combina textura e gradiente em API 26–32 e na renderização por software. O movimento reduzido mantém a iluminação, o contato e o destaque do alvo estáticos. As camadas decorativas ficam dentro da arena.

### Capturas

[Amostras do Galaxy S25 Ultra](composicao-combate/galaxy.webp) · [As cinco arenas de Voltéria no Galaxy](composicao-combate/volteria.webp) · [Matilha antes e depois](composicao-combate/matilha.webp)

A comparação da Matilha foi feita no mesmo emulador API 36. Ela usa a mesma cena, em repouso e com movimento reduzido, a 360 × 640 dp e fonte 1,5×. As amostras de Voltéria mostram Estação, Avenida de Néon, Oficina de Maia, Torre de Transmissão e Coração da Rede.

## Verificação

| Ambiente | Execução | Resultado |
|---|---|---|
| JVM | `:app:testDebugUnitTest`, `:core:test`, `:server:test` | App 398 aprovados. Motor 694 aprovados, 7 opt-in ignorados. Servidor 51 aprovados. Zero falhas. Os 18 digests versionados coincidem com HEAD. |
| Build | `:app:lintDebug`, `:app:assembleDebug`, `:app:assembleDebugAndroidTest` | APKs gerados. Lint com 0 erros e 27 avisos. |
| Galaxy S25 Ultra físico, SM-S938B, API 37 | `ApprovedCombatLayoutTest`, `EnemyImmersionVisualTest`, `BossStagingVisualTest`, `BattleFeedbackCaptureTest` | 1 + 17 + 18 + 12 = **48/48**. Instalação via ADB Wi-Fi, capturas extraídas do aparelho. Três replays automatizados de 12 etapas por APK até a vitória. |
| Emulador API 26 | 360 × 640 dp, fonte 1,5× | **5/5**. Layout, reflexo e sinergia estáticos, Matilha em movimento reduzido, direção e transparência no Canvas e diferenças entre as Ruínas e as cinco localidades de Voltéria. |
| Emulador API 36 | As quatro suítes em 360 × 640 dp com fonte 1,5× | **46/48**, incluindo dois casos aprovados na repetição isolada após timeout de captura. Passaram os 17 casos de imersão, os 12 de feedback, o layout aprovado e 16 dos 18 de chefes. |

Com fonte 1,5×, o palco mediu 150,5 dp de altura no teste isolado de Kael. A caixa do chefe ocupou 148,5 dp e a pintura, 139,5 dp. Dois testes exigem pelo menos 165 e 158 dp, respectivamente. Ambos passaram ao repetir com fonte 1×, e a escala 1,5× foi restaurada. A divergência entre o espaço disponível e os limites de referência ficou registrada em P36. Em uma segunda instância API 36, a execução foi interrompida por perda do dispositivo após a suíte de imersão, que registrou dois timeouts de captura e duas divergências de pixels na verificação estática. O quadro acima usa a bateria completa do primeiro emulador.

O replay medido parte de um estado preparado do turno 3. A verificação desta entrega foi automatizada. A partida humana completa e a medição em aparelho intermediário continuam pendentes.

## Desempenho físico

Galaxy S25 Ultra, 1440 × 3120 px, densidade 600 e fonte 1×. Três execuções por APK do mesmo turno em velocidade 1×. O `gfxinfo` foi zerado no toque que inicia o replay e lido após a mesma janela de 12,2 s. No Perfetto, o intervalo ativo vai do toque ao último marco do turno na thread principal. A CPU corresponde à soma do tempo de execução das threads do processo dividida pelos quadros apresentados nessa janela. Essa divisão pode incluir trabalho simultâneo em mais de um núcleo.

| APK / execução | Quadros gfxinfo | Jank | p95 gfxinfo | p95 GPU | fps apresentados | p95 intervalo | Maior intervalo | CPU por quadro |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Antes 1 | 1.542 | 22 (1,43%) | 21 ms | 16 ms | 105,64 | 8,33 ms | 83,23 ms | 9,18 ms |
| Antes 2 | 1.456 | 20 (1,37%) | 20 ms | 13 ms | 106,43 | 8,33 ms | 99,86 ms | 9,06 ms |
| Antes 3 | 1.407 | 20 (1,42%) | 20 ms | 12 ms | 104,79 | 8,33 ms | 124,84 ms | 10,08 ms |
| Depois 1 | 1.432 | 20 (1,40%) | 21 ms | 16 ms | 107,46 | 8,32 ms | 99,86 ms | 8,75 ms |
| Depois 2 | 1.409 | 21 (1,49%) | 20 ms | 11 ms | 100,93 | 8,33 ms | 174,74 ms | 11,30 ms |
| Depois 3 | 1.446 | 21 (1,45%) | 20 ms | 11 ms | 100,44 | 8,33 ms | 158,12 ms | 10,95 ms |

O jank agregado passou de 62/4.405 quadros (1,41%) a 62/4.287 (1,45%). A mediana do p95 de GPU passou de 13 para 11 ms. A mediana de CPU por quadro aumentou de 9,18 para 10,95 ms e a maior pausa passou de 124,84 para 174,74 ms. As médias de 100,44 a 107,46 fps do candidato coexistem com essas pausas. Por isso, P37 permanece aberta.

Nas amostras finais 2 e 3, a maior pausa terminou aproximadamente 615 ms após o toque. O Perfetto registrou, nesses trechos, 66,6–66,8 ms de recomposição e 34,4–35,2 ms de gravação do desenho na thread principal. Esse é o primeiro trecho para investigar em P37.

[Referência anterior, gfxinfo e Perfetto](refinamento-25d/cinema-antes/) · [Build entregue, gfxinfo e Perfetto](refinamento-25d/arena-cinematica/)

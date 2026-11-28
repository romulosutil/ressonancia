# Cartas, arenas 2.5D e mapa vivo

27/11/2026 · Ressonância 0.7.0-beta.11 · build 59

## O que mudou

- **Cartas.** A ilustração ocupa a maior parte da face. Placas de nome e selos táticos deixam livre o centro. O medalhão indica a função pela forma. Bronze, Prata e Ouro têm materiais distintos, com brilho em movimento no Ouro em foco. O leque mantém as seis cartas e a borda da Ponte. A inclinação e o arco de mira acompanham a seleção e o arraste.
- **Arena.** Solvarra e Voltéria ganharam horizonte, plano de cenário, piso em perspectiva, combatentes e atmosfera de primeiro plano. O piso reage aos eventos confirmados com luz e vestígios. A câmera aproxima o foco nas ações fortes e mantém as barras no lugar.
- **Reprodução.** Técnicas e Supremos têm faixa cinematográfica sobre a arena. Brasa, cristal, Guarda e efeitos de cooperação têm coreografias próprias. As cartas giram quando o nível muda. Os sons existentes seguem os momentos de contato do replay.
- **Jornada.** O mapa desenha a rota percorrida e os marcos de cada ato. Um toque abre as escolhas e bênçãos. Ao avançar, a dupla percorre o trecho em 780 ms, com pulo por toque. A preferência de movimento reduzido exibe o novo destino imediatamente.

A implementação reutiliza as pinturas. O brilho das cartas e a ondulação da névoa usam AGSL no Android 13 em diante, com acabamento em Canvas nas APIs anteriores. [Documentação Android sobre shaders no Compose](https://developer.android.com/develop/ui/compose/graphics/draw/brush).

## Integração

O leque e a face compartilhada retinham a ordem e os alvos, mas a placa encolhia o título e a etiqueta cobria a arte. As mudanças ficaram em `GameDesignSystem.kt`, `CardMetalwork.kt` e `CombatHandComponents.kt`, com chamadas no baralho, na coleção e no replay.

O mapa que usava nós numerados passou a compartilhar a mesma trilha no cabeçalho, na janela expandida e na travessia. O desenho em `JourneyMapArtwork.kt` reaproveita caminhos e tintas. `JourneyMap.kt` conecta a animação ao avanço de ato e à visibilidade do app.

O cenário partia de uma pintura alinhada aos pés. `BattleSceneBackdrop.kt`, `BattlefieldStage.kt` e `ArenaAtmosphere.kt` agora reaproveitam as camadas estáticas e movem a pintura montada. Os planos de partículas ambientais dividem até 22 posições e avançam a 24 quadros por segundo. A névoa usa o shader de ondulação apenas durante o pulso dos golpes.

`BattlePlaybackScreen.kt`, `BattleEffects.kt` e `BattleImpactVisuals.kt` usam o mesmo cursor para a faixa, o contato e o áudio. Cada impacto desenha até oito faíscas ou estilhaços locais com caminhos e pincéis preparados. As artes continuam no carregamento assíncrono da arena e do replay.

## APK debug

[Baixar o APK debug da beta.11](../../.tooling/evolucao-visual/ressonancia-0.7.0-beta.11-debug.apk)

- Assinatura Android Debug v2 verificada. [Saída do apksigner](evolucao-visual/apksigner.txt).
- SHA-256 `b837918c3af7f4132e841c4504f7437995e031724162bd6e93cf35a74a7186bb`. [Soma de verificação](evolucao-visual/apk-sha256.txt).
- APK de 56.315.193 bytes, 1.750.047 bytes acima da beta.10. Os arquivos comprimidos cresceram 114.288 bytes. O restante da diferença vem da estrutura do pacote debug. As pinturas foram reaproveitadas.

```powershell
adb -s SERIAL install -r .\.tooling\evolucao-visual\ressonancia-0.7.0-beta.11-debug.apk
```

O pacote Android é `br.com.ressonancia.game.debug`. A instalação por cima da beta.10 debug requer o mesmo certificado. É possível abrir o arquivo diretamente no Android e autorizar a instalação pelo aplicativo que o abriu.

## Bateria JVM e lint

| Módulo | Aprovados | Ignorados | Falhas |
|---|---:|---:|---:|
| Motor | 694 | 7 | 0 |
| Servidor | 51 | 0 | 0 |
| App | 387 | 0 | 0 |

Os 18 arquivos de digest continuaram iguais. A animação e a progressão visual leem o estado confirmado. [SHA-256 dos goldens](evolucao-visual/goldens-sha256.txt).

O lint debug terminou com **0 erros e 11 avisos**. Dois avisos são das imagens antigas de moldura, ainda armazenadas para o fluxo de arte. [Relatório do lint](../../android/app/build/reports/lint-results-debug.html).

## Emulador API 36

As capturas de referência vieram da beta.10 instalada no mesmo emulador. O replay instrumentado usa resultados produzidos pelo motor para posicionar a inspeção em golpes, fusão, promoção, Ponte, Ressonância, Sobrecarga e Fase 2.

[Instalação com SHA-256 conferido](evolucao-visual/depois/instalacao-api36.txt) · [49 testes a 360×640 dp](evolucao-visual/depois/instrumentacao-api36.txt) · [Replay com fonte 1,5× e movimento reduzido](evolucao-visual/depois/instrumentacao-replay-reduzido.txt).

As rodadas adicionais aprovaram três casos em cada largura, com fonte 1,5× e animações do sistema desligadas. A primeira coleta do APK final perdeu a conexão com o AVD durante o replay. As rodadas acima foram refeitas após reiniciar o mesmo AVD. [320 dp](evolucao-visual/depois/instrumentacao-narrow.txt) · [414 dp](evolucao-visual/depois/instrumentacao-wide.txt).

[Capturas de referência](evolucao-visual/antes/) · [Capturas da beta.11](evolucao-visual/depois/)

[Bronze, Prata e Ouro](evolucao-visual/depois/impacto_alvorecer.png) · [Leque e mira](evolucao-visual/depois/wolves-drag.png) · [Mapa de Solvarra](evolucao-visual/depois/solvarra-mapa-expandido.png) · [Travessia em Voltéria](evolucao-visual/depois/volteria-travessia.png).

[Vídeo do leque e da mira](evolucao-visual/depois/leque-e-mira.mp4) · [Vídeo de impactos e forja](evolucao-visual/depois/impactos-e-forja.mp4) · [Vídeo da travessia em Voltéria](evolucao-visual/depois/travessia-volteria.mp4).

O emulador retomou o mesmo encontro de teste e reproduziu a vitória do primeiro turno. A janela gravada teve 375 quadros, 65,60% de jank, p50 de 48 ms e p95 de 150 ms. [Vídeo do turno no AVD](evolucao-visual/depois/turno-vila.mp4) · [Resultado na interface](evolucao-visual/depois/combate-real-resultado.txt) · [Framestats do AVD](evolucao-visual/depois/gfxinfo-combate-real.txt).

## Galaxy S25 Ultra — API 37

O APK instalado foi conferido pelo SHA-256. Três testes instrumentados passaram: replay em Solvarra e Voltéria, mapa expandido com fonte 1,5× e leitura de Ponte e Supremo. [Instalação](evolucao-visual/galaxy-s25/instalacao-api37.txt) · [Testes](evolucao-visual/galaxy-s25/instrumentacao-api37.txt).

O app retomou um combate de teste com o primeiro turno planejado pelo bot para os dois heróis. A Matilha da Vila começou com 20% de Vida. A reprodução chegou à vitória com Rhen e Ilsa em Vida cheia. O perfil original foi restaurado e conferido por SHA-256. [Vídeo de 20,6 s](evolucao-visual/galaxy-s25/turno-vila.mp4) · [Resultado na interface](evolucao-visual/galaxy-s25/combate-real-resultado.txt) · [Restauração do perfil](evolucao-visual/galaxy-s25/perfil-restaurado.txt).

[Mapa expandido](evolucao-visual/galaxy-s25/solvarra-mapa-expandido.png) · [Ponte e Supremo](evolucao-visual/galaxy-s25/bridge-ultimate.png) · [Sobrecarga em Voltéria](evolucao-visual/galaxy-s25/08-sobrecarga.png).

## Fluidez e limites da validação

A meta é p95 de 16,7 ms em aparelho moderno. As janelas de replay instrumentado incluem a troca de cenários e a coleta de capturas. A janela de combate pelo aplicativo mede o replay em tempo real a partir da retomada de uma partida de teste. Os dois tipos de janela usam `dumpsys gfxinfo … framestats`.

O turno gravado no Galaxy registrou **1.038 quadros**, **4,91% de jank**, **p50 de 11 ms** e **p95 de 28 ms**. [Framestats do turno gravado](evolucao-visual/galaxy-s25/gfxinfo-combate-real.txt).

Também executamos o mesmo turno nos dois builds, no mesmo Galaxy, com gravação desligada. A coleta começou imediatamente antes de tocar em **Continuar aventura** e fechou após 15 segundos. Nos dois casos, a dupla venceu com Vida cheia e a interface informou 36 de dano em Vida, 0 na Guarda e 11 de excesso.

| Build | Quadros | p50 | p95 | Jank do Android | Framestats |
|---|---:|---:|---:|---:|---|
| Beta.10 | 910 | 12 ms | 26 ms | 3,19% | [Coleta](evolucao-visual/galaxy-s25/beta10/gfxinfo-combate-real.txt) |
| Beta.11 | 1.055 | 11 ms | 21 ms | 12,61% | [Coleta](evolucao-visual/galaxy-s25/beta11/gfxinfo-combate-real.txt) |

O p95 caiu 5 ms e a proporção de quadros que perderam o prazo aumentou. A meta de 16,7 ms segue aberta. O canvas das APIs 26–32 passou pelo lint e ainda precisa de verificação em dispositivo, assim como o orçamento de alocações por quadro e a fluidez em aparelho intermediário.

O replay exibe os valores confirmados de dano e Guarda. O catálogo atual não gera cura numérica no replay. Os testes verificaram o avanço dos efeitos e o acionamento dos sons, com conferência auditiva ainda pendente.

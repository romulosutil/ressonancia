# Ressonância 0.7.0-beta.10 · Fonte ampliada e replay

27 de novembro de 2026 · build 58 · Galaxy S25 Ultra SM-S938B, Android 17/API 37

O rodapé da revisão reserva largura para **Confirmar ações**. Quando os dois rótulos pedem mais espaço, os botões ficam empilhados e continuam à vista desde a abertura. A arena, os retratos, as molduras e a imagem do botão dourado passam a ser reutilizados entre planejamento, replay e desfecho. O preparo das imagens começa em segundo plano, inclusive quando há uma luta salva na taverna. [Preparo antecipado de imagens no Android](https://developer.android.com/topic/performance/issues/render)

## Teste no Galaxy S25 Ultra

O APK debug 58 foi instalado e conferido por SHA-256. Com a fonte do Android em 1,5×, o teste automatizado abriu um plano de três ações e 18 avisos e verificou o rótulo de **Confirmar ações** em uma linha, sem corte. O toque chamou a confirmação uma vez. O teste de ataque e suporte passou na rodada inicial. A primeira tentativa do teste de pausa, velocidade e salto perdeu a tela do Compose e o caso passou na reexecução isolada, também com fonte 1,5×. [Teste da confirmação](fonte-replay-beta10/instrumentacao-botao-fonte150.txt) · [Reteste de pausa e avanço](fonte-replay-beta10/instrumentacao-pausa-reteste.txt)

Na interface normal, o agente abriu **Plano** e viu **Editar** e **Confirmar ações** inteiros. O rótulo de confirmação coube em uma linha. Um toque iniciou o último turno da Matilha na vila. A reprodução chegou a 12/12 etapas e o botão encerrou na tela de vitória em três turnos. A fonte foi restaurada para 1,0× e o save original voltou com SHA-256 idêntico arquivo a arquivo. [Revisão com fonte 1,5×](fonte-replay-beta10/confirmar-fonte-150.png) · [Vitória](fonte-replay-beta10/vitoria-fonte-150.png)

## Quadros antes e depois

Mesmo plano do turno final, replay a 1× e fonte do sistema em 1,5× nos dois builds. A coleta começou imediatamente antes de tocar **Confirmar ações**. O FrameTimeline mediu a entrada e o primeiro quadro depois de salvar o fim do replay, quando aparece **Vitória · Continuar**. Os percentis e os quadros fora do prazo vêm de `gfxinfo`. [FrameTimeline do Android](https://perfetto.dev/docs/data-sources/frametimeline)

| Medida | Build 57 | Build 58 |
| --- | ---: | ---: |
| Primeiro quadro do replay | 414,7 ms | 208,3 ms |
| Quadro do botão de vitória | 72,0 ms | 39,3 ms |
| Decodificações via ImageDecoder na interface nos primeiros 500 ms | 8, somando 143,4 ms | 0 |
| Decodificação da imagem do botão na conclusão | 29,4 ms | 0 registrada |
| Quadros fora do prazo | 17/438 (3,88%) | 14/443 (3,16%) |
| Tempo de quadro p95 / p99 | 34 / 69 ms | 29 / 69 ms |

O primeiro quadro ainda é o mais demorado e o p99 ficou estável nessa comparação. Cada coluna corresponde a uma rodada no mesmo aparelho. O build 58 também inclui a arte de repouso do Eco-Lobo e os ajustes da abertura registrados para essa versão. [Trace resumido do build 57](fonte-replay-beta10/s25-v57-fonte150-comparacao.csv) · [Trace resumido do build 58](fonte-replay-beta10/s25-v58-fonte150-comparacao.csv) · [Quadros do build 57](fonte-replay-beta10/s25-v57-fonte150-gfxinfo.txt) · [Quadros do build 58](fonte-replay-beta10/s25-v58-fonte150-gfxinfo.txt)

## Compilação e instalação

- Motor 694 aprovados e 7 ignorados, servidor 51 aprovados e app 387 aprovados. O Gradle reutilizou os resultados de motor e servidor. Lint debug com 0 erros e 9 avisos.
- APK de 54.606.521 bytes com assinatura Android Debug v2 verificada. O Android 8.0 ou superior pode abrir o APK para instalação manual. Com a mesma assinatura, o pacote debug pode ser atualizado preservando a partida.

```powershell
adb devices
adb -s SERIAL install -r .tooling/s25-fonte-replay/ressonancia-0.7.0-beta.10-fonte-replay-debug.apk
```

[APK debug assinado](../../.tooling/s25-fonte-replay/ressonancia-0.7.0-beta.10-fonte-replay-debug.apk) · [SHA-256](../../.tooling/s25-fonte-replay/ressonancia-0.7.0-beta.10-fonte-replay-debug.apk.sha256)

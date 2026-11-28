# Inimigos com presença na arena — 0.7.0-beta.9

27/11/2026 · Build Android de desenvolvimento 57

APK de 54.915.143 bytes. Assinatura debug verificada no esquema v2 com `apksigner`. SHA-256 `8675c8f1a8403e2f6c9582a60adb70ddd9cd15509dce9500a62ec92aceda2c35`. O APK também inclui a abertura que estava em desenvolvimento em paralelo na árvore de trabalho. A validação abaixo se concentra na arena.

## Como ficou

- **Chegada.** Em um encontro local novo, o chão anuncia de onde a matilha vem. Os Eco-Lobos entram em sequência e pousam nos lugares de combate. As Sentinelas emergem entre os resíduos do piso. Kael conserva sua abertura própria. Ao retomar um encontro salvo, a dupla encontra os monstros em posição.
- **Ataque e retirada.** O Eco-Lobo se vira para o herói atingido no turno, dá o bote, toca o chão e volta. A Sentinela de Lasca ergue e baixa o martelo com os pés apoiados. Kael avança um passo e corta no momento do impacto.
- **Apoio.** Cada pintura foi medida pela silhueta visível. A margem transparente sob os pés é compensada por pose. A sombra suave acompanha a projeção no solo e perde intensidade quando o lobo está no ar. A fileira de trás fica mais perto do centro e da primeira, sobre o trecho visível da rua. As figuras conservam suas proporções e as brasas dão vida às poses em repouso.
- **Arena.** O piso fica alinhado ao combate. Chegadas e impactos levantam poeira na terra, fragmentos na pedra, cinza no Portão ou pulsos e faíscas em Voltéria. Em movimento reduzido, as criaturas começam apoiadas nas posições de combate e os golpes usam as poses.

A entrada dura cerca de 0,7 s por criatura, com 90 ms entre elas. A cadência é uma hipótese visual para teste. O protótipo usa as pinturas existentes. O repouso atual do Eco-Lobo tem uma pata dianteira mais baixa e as outras erguidas, o que ainda pode lembrar um salto em alguns enquadramentos. A Sentinela Ancestral tem uma única pose, então seu ataque depende da luz e do contato com o piso. Repouso mais plantado, passada, frenagem e novo preparo do Ancestral exigem pinturas adicionais.

## Instalação

Use o [APK debug assinado](../../.tooling/monster-immersion-build/app/outputs/apk/debug/app-debug.apk) em um aparelho Android com a instalação manual habilitada ou rode os comandos abaixo na raiz do projeto. Substitua `SERIAL` pelo identificador mostrado pelo primeiro comando. O pacote de desenvolvimento é `br.com.ressonancia.game.debug`.

```powershell
.\.tooling\android-sdk\platform-tools\adb.exe devices -l
.\.tooling\android-sdk\platform-tools\adb.exe -s SERIAL install -r .\.tooling\monster-immersion-build\app\outputs\apk\debug\app-debug.apk
```

Numa jornada nova, escolha **Proteger a vila** para ver a entrada da matilha. Mantenha um lobo vivo até a fase dos inimigos para assistir ao bote. As ruínas mostram o impacto no piso de pedra. A opção de movimento reduzido fica nos ajustes de apresentação.

## Validação

- **JVM.** App 387 testes aprovados. Servidor 51 aprovados. Motor 11 testes focados de dano e determinismo aprovados via JUnit. A bateria completa do motor foi interrompida durante a simulação longa de jornadas de referência. Lint debug com 0 erros e 7 avisos.
- **Emulador API 36.** A primeira rodada em 360×640 dp e fonte 1,0 passou 48 casos, incluindo seleção de alvo, pausa e reprodução, fase 2 de Kael e telas de Voltéria. Uma captura revelou que a fileira de trás caía alta na perspectiva da pintura. O ajuste final aproximou essa fileira do centro e da primeira, com sombra de borda suave.
- **APK final.** Instalado no emulador e conferido pelo mesmo SHA-256 do arquivo local. Os 9 casos focados passaram, incluindo chegada, movimento reduzido, seleção, bote, pancada e corte. Os casos exercitaram planejamento e quadros de reprodução. Avaliação em telefone e partida completa ficam pendentes.

## Capturas do APK final

- Matilha na vila durante o planejamento. [Tela de combate](imersao-inimigos-beta9/combate-na-vila.png)
- Entrada da matilha em quatro quadros. [Rastro](imersao-inimigos-beta9/matilha-01-rastro.png) · [Aproximação](imersao-inimigos-beta9/matilha-02-aproximacao.png) · [Contato](imersao-inimigos-beta9/matilha-03-contato.png) · [Em posição](imersao-inimigos-beta9/matilha-04-em-posicao.png)
- Golpes e opção de movimento reduzido. [Bote do Eco-Lobo](imersao-inimigos-beta9/ataque-lobo-salto.png) · [Pancada da Sentinela](imersao-inimigos-beta9/ataque-sentinela-pancada.png) · [Corte de Kael](imersao-inimigos-beta9/ataque-kael-golpe.png) · [Movimento reduzido](imersao-inimigos-beta9/matilha-movimento-reduzido.png)

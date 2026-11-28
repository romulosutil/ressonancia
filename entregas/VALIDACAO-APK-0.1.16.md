# Validação do APK 0.1.16

22 de outubro de 2026 · articulação independente dos Eco-Lobos

## Artefato

- Pacote `br.com.ressonancia.prototype`, versão `0.1.16`, código `17`.
- [APK debug assinado](ressonancia-0.1.16-debug.apk), **54.171.000 bytes**, Android 8/API 26 ou superior, target/compileSdk 35.
- SHA-256 `5ad33f27abd178af02f88ba31c06fe6173d69a5ba4dadc89e1f68f9c59aaff27`; [checksum](ressonancia-0.1.16-debug.apk.sha256).
- Assinatura v2 verificada. Certificado SHA-256 `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda`, preservado da 0.1.15. [Verificação](evidencias-0.1.16/verificacao/assinatura.txt).
- [Metadados](evidencias-0.1.16/verificacao/apk-badging.txt) e [permissões](evidencias-0.1.16/verificacao/apk-permissions.txt). Sem permissão INTERNET.
- APK extraído da instalação tem SHA-256 idêntico ao entregue. [Comparação](evidencias-0.1.16/verificacao/instalacao-hash.txt).

## Mudança e escopo

Eco-Lobos de combate usam peças pintadas separadas: tronco, cabeça, quatro patas e cauda. Pescoço e cauda têm ritmos próprios; a ponta da cauda responde com atraso. Pernas usam duas juntas e compensação do tornozelo para conservar os apoios e o nível das solas. Três pés permanecem no chão; um pequeno reajuste ocasional da dianteira distante evita um loop de caminhada parado. Cada inimigo mantém sua fase individual estável.

O idle dos Eco-Lobos não usa mais escala/cisalhamento da imagem inteira. A respiração fica no peito; juntas e cabeça respondem ao impacto já existente. Profundidade, sombras, recuo, flash e parallax permanecem. A pausa retém o relógio de todas as peças; movimento reduzido usa pose neutra. Sentinela e Kael conservam a apresentação anterior.

Motor, regras `5.0-B.2`, conteúdo `0.1.0`, bot `bridge-2`, IDs/donos, RNG mecânico e schema 1 permanecem. O relatório anexado da 0.1.15 foi lido como contexto; não motivou mudança de balanceamento. [Implementação, origem da arte e prompt completo](../docs/eco-lobo-articulado-0.1.16.md).

## Compilação e JVM

[Build final](evidencias-0.1.16/verificacao/build.log): `BUILD SUCCESSFUL`, incluindo APK de produção, APK instrumentado e lint.

```powershell
$env:JAVA_HOME = "$PWD/.tooling/jdk-21.0.12.1+1"
$env:ANDROID_HOME = "$PWD/.tooling/android-sdk"
$env:ANDROID_USER_HOME = "$PWD/.tooling/android-user"
$env:GRADLE_USER_HOME = "$PWD/.tooling/gradle-user"
./android/gradlew.bat -p android :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug --offline --no-daemon --console=plain
```

**72 testes JVM do app executados**, sem falhas ou erros. **48 testes do motor nos relatórios**, reaproveitados pelo Gradle, pois o motor não mudou. [App](evidencias-0.1.16/verificacao/app-tests/) · [motor](evidencias-0.1.16/verificacao/core-tests/).

Os sete testes novos verificam apoios plantados e comprimento dos ossos, períodos independentes e atraso da cauda, pose neutra, limite e raridade do reajuste da pata, ligação da pele/solas, continuidade entre respirações e resposta articulada ao impacto. Lint: **zero erros e dez avisos anteriores**. [XML](evidencias-0.1.16/verificacao/lint.xml).

## Android

Emulador Android 15/API 35 x86_64, `emulator-5554`. APK de produção e APK instrumentado instalados com atualização, sem desinstalação. Não foi comparado o arquivo de save de uso antes/depois; continuidade e confirmação única são cobertas pelas regressões automatizadas.

Os três testes novos verificam desenho das peças em fases distintas, relógio contínuo e pausa de todas as juntas, e os dois Eco-Lobos no fluxo natural com áreas de toque e estado mecânico preservados. A suíte completa inclui preparo de cartas, arrasto/cancelamento, parceiro, sigilo, dicas, reprodução, impacto, pausa/velocidade, continuidade e troca de tema.

Matriz concluída com o APK identificado acima. Execução reproduzível: `test-articulated-wolf-release.ps1` (script removido na 0.4.0 com o rig aposentado; histórico).

| Configuração | Escopo | Resultado |
|---|---|---|
| 360 dp · 720×1280 · fonte 100% | Suíte completa | [40 aprovados](evidencias-0.1.16/verificacao/android-360dp.log) |
| 320 dp · 720×1440 · fonte 100% | Articulação, interação, profundidade, impacto e reprodução | [18 aprovados](evidencias-0.1.16/verificacao/android-320dp.log) |
| 414 dp · 828×1472 · fonte 100% | Mesmo recorte de interação e movimento | [18 aprovados](evidencias-0.1.16/verificacao/android-414dp.log) |
| 320 dp · 720×1440 · fonte 130% | Mesmo recorte de interação e movimento | [18 aprovados](evidencias-0.1.16/verificacao/android-320dp-font130.log) |

**94 execuções finais aprovadas**, sem falhas. O script restaurou 414 dp e fonte 100% ao terminar. Uma execução adicional do componente ampliado passou durante a gravação, fora das 94 da matriz. [Log do vídeo](evidencias-0.1.16/verificacao/android-video.log).

## Evidência visual final

Capturas da raiz Compose no combate natural: [320 dp](evidencias-0.1.16/320dp/rig-evidence/natural-rig.png), [360 dp](evidencias-0.1.16/360dp/rig-evidence/natural-rig.png), [414 dp](evidencias-0.1.16/414dp/rig-evidence/natural-rig.png), [fonte 130%](evidencias-0.1.16/320dp-font130/rig-evidence/natural-rig.png). [Arrasto](evidencias-0.1.16/414dp/depth-evidence/wolves-drag.png), [impacto](evidencias-0.1.16/414dp/depth-evidence/spring-hit.png) e [repouso](evidencias-0.1.16/414dp/depth-evidence/settled.png) mantêm o coletor da revisão anterior: os dois últimos usam arena de produção com snapshot fixo, sem representar uma partida avançando.

Componente ampliado, em fases diferentes: [inicial](evidencias-0.1.16/414dp/rig-evidence/rig-0.png), [cabeça/cauda](evidencias-0.1.16/414dp/rig-evidence/rig-1.png), [reajuste de pata](evidencias-0.1.16/414dp/rig-evidence/rig-2.png), [outra fase](evidencias-0.1.16/414dp/rig-evidence/rig-3.png).

[Vídeo bruto do componente Android ampliado](evidencias-0.1.16/eco-lobo-articulado.mp4), 828×1472, aproximadamente 11,7 segundos. Gravado por `screenrecord`, sem sintetizar quadros; inclui abertura da janela instrumentada e barras do Android. O teste fornece 240 amostras sucessivas de relógio para mostrar a articulação, sem medir ou prometer FPS. Não é gravação de uma aventura nem comprovação de desempenho em celular. Script `record-articulated-wolf.ps1` removido na 0.4.0 (histórico).

### Gravação adicional: combate real solicitado pelo usuário

[Vídeo de 30 segundos dos dois Eco-Lobos no combate](evidencias-0.1.16/eco-lobos-combate-real.mp4). Captura direta do aplicativo instalado, aberto pela `MainActivity`, emulador Android 15, 828×1472. Nova aventura natural solo com Rhen e bot Ilsa, seed `20261019`, rota **Proteger a vila**. Os controles foram acionados por toques no Android; não foi usado componente isolado, relógio artificial, evento de dano injetado ou mudança do APK.

Primeiros nove segundos: repouso dos dois inimigos com 35/35 de Vida. Depois: confirmação de dois Cortes Solares, um para cada alvo, e reprodução normal **1x**, incluindo as ações do bot. Ao fim, o Eco-Lobo esquerdo está vencido e o direito tem 11/35 de Vida. O relatório confirma 59 de dano total em Vida nessa rodada. [Relatório exportado do app](evidencias-0.1.16/verificacao/combate-video-relatorio.json) · [plano antes da confirmação](evidencias-0.1.16/verificacao/wolf-combat-plan.xml) · [estado final da interface](evidencias-0.1.16/verificacao/wolf-combat-result.xml).

O vídeo final contém os intervalos 0–9 s e 29–50 s da [gravação original de 69,5 segundos](evidencias-0.1.16/eco-lobos-combate-real-bruto.mp4). O corte remove somente espera entre operações e sobra após o turno; não há aceleração, câmera adicional, interpolação de quadros ou animação acrescentada. MP4 H.264, sem áudio, duração final 30,16 s. A gravação teve inspeção de quadros do repouso, ataques e resultado. A suavidade observada continua sujeita ao emulador; não é teste em telefone físico. O save anterior do emulador foi preservado em `cache/pre-combat-video` antes de iniciar essa aventura.

## Inspeção visual e ocorrências

A primeira versão compilou e passou os três novos testes Android. A inspeção ampliada mostrou solas inclinadas e patas traseiras próximas; os apoios foram separados e a malha recebeu compensação de tornozelo. O build final executou novamente os 72 testes JVM. A conferência visual do componente corrigido passou um teste Android adicional antes da matriz. As capturas anteriores em `conferencia/` não representam o ajuste final; o registro inicial está em [android-rig-inicial.log](evidencias-0.1.16/verificacao/android-rig-inicial.log).

Não houve falha de regra detectada nessa revisão. A geração de arte usa a ferramenta integrada, com atlas transparente local empacotado no APK e referência original preservada. Sete recortes são renderizados; uma variante de cauda do atlas é estudo não utilizado.

## Limites

Articulação de pintura 2D por juntas e malha, sem modelo anatômico 3D. Não houve medição de FPS/energia, avaliação em telefone físico, audição, playtest de conforto ou nova aventura jogada manualmente de ponta a ponta. Capturas e testes no emulador não comprovam a fluidez percebida em um celular. Nenhuma publicação em loja ou cobrança.

[Instalação e roteiro para observar os movimentos](LEIA-ME-INSTALACAO.md).

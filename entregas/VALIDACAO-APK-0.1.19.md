# Validação — APK 0.1.19

23 de outubro de 2026 · regras `5.0-B.3` · conteúdo `0.1.0` · bot `bridge-2`

## Entrega

A direção **C · Arte até as bordas**, escolhida pelo autor, está aplicada à face compartilhada das cartas. Bronze/Prata/Ouro têm cobre/prata fria/amarelo, inicial, uma/duas/três marcas e nome do rank na faixa esquerda. Função permanece pública, seleção usa contorno claro e o leitor mantém os efeitos completos do catálogo. [Direção e escopo](../docs/cartas-c-ranks-0.1.19.md) · [comparativo novo](../docs/previews/cartas-0.1.19/comparativo-cartas.png).

APK debug compilado e instalado por atualização no emulador Android 15/API 35 x86_64 (`emulator-5554`), sem desinstalar. Não houve alteração no motor, catálogo, RNG, IDs/donos, bot ou schema 1. Saves B.3 continuam compatíveis; aventuras B.2 continuam preservadas para exportação e exigem nova aventura para B.3.

| Item | Valor conferido |
|---|---|
| Arquivo | `ressonancia-0.1.19-debug.apk` |
| Pacote | `br.com.ressonancia.prototype` |
| versionName / versionCode | `0.1.19` / `20` |
| Android mínimo / alvo | API 26 (Android 8.0) / API 35 |
| Tamanho | 56.998.240 bytes |
| SHA-256 | `3247c1f4acbcced2e71c8455dbaedf06c371c2e8ae6c5f6521bb4a7a853fbdc6` |
| Certificado SHA-256 | `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda` |

[Metadados extraídos](evidencias-0.1.19/verificacao/apk-metadata.txt) · [assinatura](evidencias-0.1.19/verificacao/signature.txt) · [assinatura da 0.1.18](evidencias-0.1.19/verificacao/signature-previous.txt) · [checksum](ressonancia-0.1.19-debug.apk.sha256).

## Compilação e JVM

Comando executado com o JDK/SDK/Gradle locais do README:

```powershell
.\android\gradlew.bat -p android :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug --offline --no-daemon --console=plain
```

[Build da matriz aprovado](evidencias-0.1.19/verificacao/build-matriz.log): **82 testes JVM do app executados sem falhas**. O relatório de **59 testes do motor** foi reaproveitado pelo Gradle (`:core:test UP-TO-DATE`); o motor não mudou. No [build final](evidencias-0.1.19/verificacao/build.log), as mesmas tasks do app foram repetidas, sem solicitar novamente `:core:test`. Lint: zero erros e onze avisos — DiscouragedApi (1), LockedOrientationActivity (1), MissingApplicationIcon (1), UnusedResources (5), VectorPath (3). [Lint XML](evidencias-0.1.19/verificacao/lint.xml).

A [primeira compilação](evidencias-0.1.19/verificacao/build-inicial.log) falhou pelo acesso implícito a `maxWidth` dentro de Row/Column; as medidas passaram a usar uma variável local. Após inspeção, a primeira captura da galeria estava vazia durante a transição nativa da janela. O teste passou a capturar diretamente a superfície Compose; somente a instrumentação foi recompilada no [build de captura](evidencias-0.1.19/verificacao/build-capture.log), sem mudar o APK de produção.

## Android

Roteiro reproduzível: [test-cards-c-release.ps1](../scripts/test-cards-c-release.ps1). Dez classes verificam face C/ranks/versos, layout do combate, títulos, leitor, preservação dos retratos, alvos por toque e arrasto, fusão prevista sem dano confirmado, reprodução cooperativa, pigmentos e navegação. Os testes usam repositórios temporários e não substituem o save real.

| Configuração | Pixels / dpi | Resultado |
|---|---|---|
| 360 dp, fonte 100% | 720×1280 / 320 | [27/27](evidencias-0.1.19/verificacao/android-360dp.log) |
| 320 dp, fonte 100% | 720×1440 / 360 | [27/27](evidencias-0.1.19/verificacao/android-320dp.log) |
| 414 dp, fonte 100% | 828×1472 / 320 | [27/27](evidencias-0.1.19/verificacao/android-414dp.log) |
| 320 dp, fonte 130% | 720×1440 / 360 | [27/27](evidencias-0.1.19/verificacao/android-320dp-font130.log) |

**Matriz principal: 108 execuções aprovadas.** Uma rodada inicial de [dois casos novos](evidencias-0.1.19/verificacao/android-360dp-cards.log) também passou antes de ampliar a matriz. Duas rodadas de fonte 130% foram interrompidas — [no sexto caso](evidencias-0.1.19/verificacao/android-320dp-font130-interrompido.log) e [no décimo nono](evidencias-0.1.19/verificacao/android-320dp-font130-interrompido-2.log) — porque o processo do emulador encerrou e o adb ficou offline. Os [eventos do Windows](evidencias-0.1.19/verificacao/emulator-host-crashes.json) registram falha `0xc0000005` em `qemu-system-x86_64-headless.exe`. Esses trechos não contam como suítes aprovadas. A rodada completa passou após reiniciar o emulador sem apagar dados, com dois núcleos e Vulkan desabilitado.

**Refinamento após a matriz:** a inspeção dos pixels com fonte 130% encontrou o nome Bronze cortado, apesar dos testes semânticos aprovados. O teste passou a consultar o layout real do texto. A [primeira correção só de altura](evidencias-0.1.19/verificacao/android-rank-height-falha.log) ainda falhou nessa verificação; não foi tratada como aprovada. A correção final dá mais altura à faixa e mede o nome no espaço restante, ajustando-o para mostrar todas as letras. As verificações finais de ranks, versos, títulos, combate e leitor são registradas separadamente da matriz anterior; os outros fluxos não foram repetidos após esse ajuste restrito à faixa.

| Configuração no APK final | Resultado |
|---|---|
| 360 dp, fonte 100% | [7/7](evidencias-0.1.19/verificacao/android-360dp-final-rail.log) |
| 320 dp, fonte 100% | [7/7](evidencias-0.1.19/verificacao/android-320dp-final-rail.log) |
| 414 dp, fonte 100% | [7/7](evidencias-0.1.19/verificacao/android-414dp-final-rail.log) |
| 320 dp, fonte 130% | [7/7](evidencias-0.1.19/verificacao/android-320dp-font130-final-rail.log) |

**Fechamento: 28 verificações Android aprovadas após a correção final**, além das 108 da matriz anterior. A [captura final com fonte 130%](evidencias-0.1.19/320dp-font130/cards-c-evidence/corte_solar.png) mostra Bronze por inteiro. O caso novo protege o layout de todos os nomes de rank, não apenas sua presença semântica.

Capturas da galeria são imagens diretas dos componentes Compose renderizados no emulador, não mockups de navegador: [Corte Solar](evidencias-0.1.19/360dp/cards-c-evidence/corte_solar.png), [Véu Espelhado](evidencias-0.1.19/360dp/cards-c-evidence/veu_espelhado.png), [Elo de Inspiração](evidencias-0.1.19/360dp/cards-c-evidence/elo_inspiracao.png) e [versos públicos](evidencias-0.1.19/360dp/cards-c-evidence/partner-public-ranks.png). O [combate real da rota vila](evidencias-0.1.19/360dp/approved-evidence/natural-wolves.png) mostra a face C na mão. A [galeria HTML](../docs/previews/cartas-0.1.19/index.html) apenas organiza essas capturas e o conceito de anime; não reimplementa regras.

## Instalação e dados

[Instalação inicial](evidencias-0.1.19/verificacao/install-app.txt), [app final](evidencias-0.1.19/verificacao/install-app-final.txt) e [instrumentação final](evidencias-0.1.19/verificacao/install-tests-final.txt) concluídos com `adb install -r`. Os hashes do save e relatório reais permaneceram iguais [antes](evidencias-0.1.19/verificacao/save-before-update.txt), [depois da atualização inicial](evidencias-0.1.19/verificacao/save-after-update.txt) e [após todos os testes e a abertura final](evidencias-0.1.19/verificacao/save-final-after-tests.txt). O [hash do APK instalado](evidencias-0.1.19/verificacao/installed-apk-sha256.txt) é igual ao arquivo entregue. [Abertura fria da MainActivity: Status ok](evidencias-0.1.19/verificacao/abertura-main-activity.txt) · [tela inicial real](evidencias-0.1.19/main-activity.png), preservando o save B.2 anterior e seu aviso de incompatibilidade.

## Conceito pedido ao final

[Deku · Detroit Smash](../docs/previews/cartas-0.1.19/conceito-detroit-smash.png) é um estudo visual com estética de Boku no Hero, separado do APK. Ilustração gerada com `image_gen`, título e rank Ouro montados em HTML/CSS. [Arte e prompt](../docs/previews/cartas-0.1.19/LEIA-ME.md). Não foram definidos dano, custo ou nova regra para esse ataque.

## Limites

Não executados nesta revisão: instalação em telefone físico, nova aventura manual completa, avaliação com jogadores, audição, FPS/energia, IA online, rede ou integração comercial. A matriz valida componentes e fluxos automatizados no emulador; não comprova que novos jogadores distinguem os ranks sem ajuda. Não houve publicação em loja.



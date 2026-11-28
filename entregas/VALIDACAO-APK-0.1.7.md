# Validação do APK 0.1.7 — refinamento visual e WorldVisualTheme

21 de outubro de 2026 · GDD 5.0 · regras `5.0-B.1` · conteúdo `0.1.0`

## Resultado verificado

APK compilado, assinado em debug, instalado por atualização e exercitado em emulador Android 15/API 35. A rodada final aprovou **19 testes em cada largura de 320, 360 e 414 dp**, mais **sete testes em 320 dp com fonte a 130%**: 19 casos distintos e 64 execuções finais, sem falhas. Os relatórios JVM contêm **34 testes do motor e 51 do app**, sem falhas/erros. A tarefa do motor foi reutilizada pelo Gradle. A do app foi executada no build da correção do leitor; ambas foram reutilizadas na última conferência, que recompilou a instrumentação.

**Nenhum telefone físico foi testado.** Os testes de combate usam cenários preparados; esta rodada não equivale a uma nova aventura completa nas duas rotas, dupla local de ponta a ponta, audição, avaliação com jogadores ou auditoria integral de acessibilidade.

## Pacote entregue

| Item | Resultado |
|---|---|
| Arquivo | `ressonancia-0.1.7-debug.apk` |
| Pacote | `br.com.ressonancia.prototype` |
| Versão | `0.1.7`, código 8 |
| Tamanho | 34,096,344 bytes |
| SHA-256 | `92849a90b413fe071774590c45e16e2ceeaa6cec5140d2c4e8a205f2dc2150ef` |
| Android | mínimo API 26 / Android 8; compile e target 35 |
| Assinatura | `apksigner verify --print-certs` passou |
| Certificado SHA-256 | `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda` |
| Instalação | `adb install -r` passou; instrumentação também instalada |
| Arquivo instalado | Extraído do emulador; hash idêntico à entrega |
| Abertura pela MainActivity | Inicialização fria com `Status: ok`; captura em `installed-home.png` |

O arquivo extraído está em `.tooling/emulator-installed-0.1.7.apk`. O pacote, o certificado e o schema 1 são mantidos. Não foi feita comparação do save real antes/depois da primeira atualização desta rodada. Os testes existentes de persistência e confirmação única continuam aprovados.

## Mudanças e cobertura

**Tema completo.** Telas e componentes consomem `LocalWorldVisualTheme`: superfícies, textos, ação primária/secundária, alerta, função, rank, seleção, Vida, Guarda, trilhos e efeitos. `RessonanciaTheme` preenche todos os papéis de cor do Material e aplica a cor de fundo às barras do sistema. O antigo `SolvarraPalette` foi removido. Uma busca no código principal confirmou ausência de cores hexadecimais Kotlin fora de `WorldVisualTheme.kt` e de recursos de arte usados diretamente nas telas. Transparência e iconografia comum permanecem estruturais; o XML das barras é somente fallback de abertura.

**Arte do mundo.** `WorldVisualAssets` recebe as consultas de fundos, retratos, sprites, cartas e opções de cena. `SolvarraVisualAssets` mantém os recursos offline do arco. Ilustrações de Postura, Investida e Prisão continuam provisórias e identificadas no leitor. Não há novo mundo jogável nem seletor nesta revisão.

**Molduras.** `GameShapes` combina dois cantos chanfrados com dois suavizados. `gameFrame` desenha contorno com luz variável, filete interno e pequenos acentos nos cantos; controles baixos e miniaturas usam acabamento simplificado. O desenho fica dentro dos limites medidos e usa cache. `GameSurface`, `GamePanel`, `GameButton` e `GameOutlinedButton` aplicam o vocabulário comum. Alvos e contornos das cartas usam o mesmo desenho. O texto dos controles preenchidos escolhe preto/branco pelo contraste do preenchimento.

**UX.** Modo e herói têm ✓/○ e semântica de seleção, superfícies mais discretas e retratos. Escolhas narrativas indicam seleção antes de confirmar, conservando a leitura das consequências. A abertura usa divisor de elo e rótulos de áudio mais limpos. No leitor, alvos de inimigo/herói têm largura inteira, evitando nomes espremidos em colunas; o teste verifica a linha de Eco-Lobo sem fragmentos e sem overflow, inclusive na fonte ampliada. Leque, alvos de toque/arrasto, primeira ação livre, desfazer e movimento grátis conservam o contrato anterior.

**Três testes novos.** Um navega da abertura para a seleção de Ilsa, cena e opções; outro exercita a passagem do aparelho em dupla e abre uma carta sem alterar o combate; o terceiro troca os pigmentos em tempo de composição com uma carta física já preparada, verifica pixels reais do texto Menu, chamadas do catálogo de arte ativo e igualdade do estado do combate após a troca. O tema alternativo existe apenas no teste e conserva a arte local.

Os 16 casos anteriores continuam na rodada: consequências antes de confirmar, ataque por toque/arrasto, cancelamento fora dos alvos, estabilidade da mão, encaixe de movimento, privacidade dos versos, carta revelada de Ilsa, reprodução, pausa, velocidade, pular, prévia e manutenção de IDs/RNG/estado real durante o preparo. A fonte a 130% cobre os quatro fluxos de `DirectTargetInteractionTest` e os três de `WorldVisualThemeTest`.

## Ambiente e comandos

Windows, JDK 21.0.12.1+1, Gradle 8.11.1 e SDK 35. AVD `ressonancia_api35`, Android 15 x86_64, serial `emulator-5554`, quatro núcleos e 4 GB. Rodadas finais com Emulator 36.2.12, renderização por software `swiftshader_indirect`, sem janela e sem áudio. Isso não mede fluidez ou desempenho em telefone.

Com as variáveis locais do README:

```powershell
.\android\gradlew.bat -p android :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug --offline --no-daemon --console=plain
```

Última conferência: **30s**, `84 actionable tasks: 7 executed, 77 up-to-date`, em `.tooling/build-0.1.7-verified.log`. O APK com a correção do leitor foi produzido pelo build em `.tooling/build-0.1.7-delivery.log`; a última conferência manteve o APK e recompilou a instrumentação. O sandbox bloqueou inicialmente os sockets locais de Gradle/ADB; os comandos foram executados com a permissão de ambiente apropriada.

| Verificação | Resultado |
|---|---|
| Motor JVM | 34 aprovados, tarefa reutilizada |
| App JVM | 51 aprovados |
| Android 320 dp | 19 aprovados; 49.195 s |
| Android 360 dp | 19 aprovados; 47.585 s |
| Android 414 dp | 19 aprovados; 50.879 s |
| 320 dp, fonte 130% | 7 aprovados; 29.918 s |
| Lint | Zero erros; 6 avisos |
| Versão, assinatura e hash instalado | Conferidos |

320 dp: 720 × 1440 px/densidade 360; 360 dp: 720 × 1280/densidade 320; 414 dp: 828 × 1472/densidade 320. Fonte restaurada para 1,0 após os testes. Comandos e coleta em `.tooling/test-release-017.ps1`; logs finais em `.tooling/emulator-0.1.7-final-*`.

Os seis avisos de lint são os anteriores: dois de orientação fixa, três de caminhos vetoriais longos e um de ícone de aplicação ausente. Não foi feita medição de desempenho dos vetores.

### Rodada interrompida

A primeira rodada completa em 360 dp, com GPU host, apresentou falha de encerramento de Activity e foi abortada pelo sistema com `INSTRUMENTATION_ABORTED: System has crashed`. Ela não conta como aprovada; está preservada em `.tooling/emulator-0.1.7-system-crash-360dp.log`. O emulador foi reiniciado sem apagar dados, usando renderização por software, e toda a matriz foi repetida. As expectativas dos testes não foram removidas.

Uma rodada intermediária em 414 dp terminou com uma falha na captura `PixelCopy`, enquanto a compilação da correção do leitor estava em execução. O log está em `.tooling/emulator-0.1.7-pixelcopy-414dp.log`. A matriz final foi executada após a compilação terminar, com o mesmo teste e sua captura mantidos. As aprovações anteriores de 360/320 dp também foram repetidas depois da correção do leitor.

A primeira asserção nova de overflow usava a largura intrínseca do parágrafo do Compose, que sinalizou excesso embora os glifos ocupassem 245,14 px numa caixa de 247 px. O teste foi ajustado para exigir uma única linha, glifos dentro da largura medida e ausência de excesso de altura. A captura confirmou o texto completo. Os diagnósticos ficam em `.tooling/emulator-0.1.7-intrinsic-width-360dp.log` e `.tooling/emulator-0.1.7-reader-diagnostic.log`.

As primeiras capturas do leitor pela raiz Compose mostraram a janela subjacente. A coleta dos testes novos passou a aguardar a composição e capturar a janela inteira pelo Android. Capturas iniciais ficam separadas em `initial-360dp`; as evidências finais estão nas pastas das larguras.

## Inspeção visual e limites

As capturas finais ficam em [evidencias-0.1.7](evidencias-0.1.7/). Foram inspecionados início, seleção de herói, cena, configurações, passagem do aparelho, leitor, combate de Rhen/Ilsa e troca de pigmentos. As imagens de reprodução do teste continuam sendo da arena isolada, e não de uma aventura completa.

Não foram executados: telefone físico, Android 8/API 26, audição, uma nova aventura inteira pelas duas rotas, dupla completa, playtest de diversão, medição de FPS, fechamento manual em todos os pontos ou auditoria de acessibilidade. A fonte ampliada cobre os sete casos indicados, não todas as telas e combinações possíveis.

Motor, bot, números do catálogo, RNG, IDs físicos e donos da Ponte, prévia e confirmação única permanecem inalterados. A migração não cria uma segunda regra de dano, IA conectada, cobrança, publicação em loja nem downloads no jogo.

## Arquivos

- [APK 0.1.7](ressonancia-0.1.7-debug.apk) e [checksum](ressonancia-0.1.7-debug.apk.sha256)
- [Instalação](LEIA-ME-INSTALACAO.md)
- [Início](evidencias-0.1.7/414dp/world-evidence/home.png)
- [Abertura do APK instalado](evidencias-0.1.7/installed-home.png)
- [Heróis](evidencias-0.1.7/414dp/world-evidence/hero-setup.png)
- [Leitor](evidencias-0.1.7/414dp/world-evidence/card-reader.png)
- [Mão de Ilsa](evidencias-0.1.7/414dp/design-evidence/ilsa-hand.png)

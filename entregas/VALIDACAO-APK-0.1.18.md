# Validação — APK 0.1.18

23 de outubro de 2026 · regras `5.0-B.3` · conteúdo `0.1.0` · bot `bridge-2`

## Estado da entrega

APK compilado e instalado no emulador Android 15/API 35 x86_64 (`emulator-5554`). Matriz principal com 132 execuções Android aprovadas e mais 16 verificações específicas no APK final, conforme o escopo discriminado abaixo. Não houve instalação ou jogo manual em telefone físico.

## Identificação

| Campo | Valor |
|---|---|
| Pacote | `br.com.ressonancia.prototype` |
| Versão / code | `0.1.18` / `19` |
| Android mínimo configurado | API 26 / Android 8.0 |
| Arquivo | [ressonancia-0.1.18-debug.apk](ressonancia-0.1.18-debug.apk) |
| Tamanho | 56.405.224 bytes / 53,79 MiB |
| SHA-256 | `3b15e72f7c6554ce313ee604ab316b7048581913c07ab60c488f1f7b00800076` |
| Certificado SHA-256 | `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda` |

[Checksum](ressonancia-0.1.18-debug.apk.sha256) · [assinatura nova](evidencias-0.1.18/verificacao/assinatura-nova.txt) · [assinatura anterior](evidencias-0.1.18/verificacao/assinatura-anterior.txt). A chave privada não integra a entrega. Mesmo pacote/certificado permitem atualização sem desinstalar.

## Escopo implementado

- Kael 540/270, medidor 6/teto 2/janela U 2/reset 3, Sol Absoluto 60, Ressonância 50. Ilsa e fórmula de dano preservadas.
- Eco-Lobos 35 de Vida, Mordida 8; papéis maior/menor Vida definidos no setup e serializados. Provocar, desempate, anúncio fixo e redirecionamento por queda preservados.
- Ponte com resumo e explicação canônicos do core: fusão condicional pela borda pública versus transferência sem ganho ao emissor; limites de medidor/U/teto. Leitor, seleção e revisão reutilizam esses dados.
- U cheio distingue disponibilidade no próximo turno; detalhes, ajuda e cenários usam os valores do catálogo. Resultado mostra dano compartilhado e cancelamento confirmados da Ressonância.
- `VictoryProgress` no mesmo snapshot do resultado, antes da reprodução: seis conquistas, contagem por `combatId:attemptId`, selos das rotas, diário e bestiário de Kael. Referências/derrotas não concedem progresso. Nova aventura preserva conquistas; não há poder permanente.
- GDD e plano separam o APK offline de mundos/heróis/técnicas futuros, Super Mestre e anúncios voluntários com bônus. Não há SDK, moeda, loja, rede, cobrança ou geração de IA no APK.
- Nenhuma moldura/arte de carta foi substituída. [Três estudos](../docs/previews/cartas-0.1.18/comparativo-cartas.png) aguardam escolha do autor.

## Compilação, JVM e lint

Comando executado, usando JDK/SDK e caches locais do README:

```powershell
.\android\gradlew.bat -p android :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug --offline --no-daemon --console=plain
```

[Build do APK final](evidencias-0.1.18/verificacao/build-release-final.log): **BUILD SUCCESSFUL**. **59 testes JVM do core** aprovados em sua rodada final (reaproveitados pelo Gradle principal), **82 testes JVM do app** aprovados e executados novamente no build final. [XML do motor](evidencias-0.1.18/verificacao/jvm-core/) · [XML do app](evidencias-0.1.18/verificacao/jvm-app/). Os casos novos cobrem medidor/teto/prefixo do plano, Ponte pública, papéis dos lobos, U/Ressonância, recompensa antes de animação, falha de gravação, retomada, confirmação repetida, referência sem prêmio, segunda rota e conservação do perfil em nova aventura/incompatibilidade. O [build anterior da matriz](evidencias-0.1.18/verificacao/build-final.log) e o [ajuste das capturas](evidencias-0.1.18/verificacao/build-capture-stability.log) também passaram.

Lint: zero erros e onze avisos — `DiscouragedApi` (1), `LockedOrientationActivity` (1), `MissingApplicationIcon` (1), `UnusedResources` (5), `VectorPath` (3). [XML](evidencias-0.1.18/verificacao/lint.xml).

Ocorrências: o sandbox impediu a conexão local do Gradle ao daemon; o build autorizado foi executado fora dessa restrição. A primeira rodada compilou, mas dois testes do app ainda esperavam 640 e 30, valores B.2. Foram atualizados para consultar o catálogo, preservando as verificações de conservação de Vida e contagem única. [Rodada inicial](evidencias-0.1.18/verificacao/build-inicial-falhas-fixtures.log). Não houve aprovação de teste apenas por sua escrita.

## Comparação de gameplay

[Método, resultados e limites](evidencias-0.1.18/balanceamento/METODO-E-RESULTADOS.md): **8.256 aventuras JVM de bots**, oito configurações, 65 seeds de exploração e 64 reservadas, duas rotas/fogueiras/políticas. Na reserva, política normal: Kael mediana 7→6 turnos; Ressonância 21,09%→35,16%; U Rhen disponível 49,22%→76,56%. Os 256 Kael reservados por política B.3 terminaram em 5–7 turnos.

Todos os bots venceram, sem Caídos. A pressão dos lobos aumentou, mas os encontros ainda são fáceis sob essas políticas e a rota rastros mantém zero perda de Vida dos bots. Não declarar desafio, diversão ou disposição de compra validados. Os comandos humanos do relato não foram reproduzidos como se fossem as mesmas ações. Simulação JVM não é jogo em aparelho.

## Android — matriz

Roteiro: [test-gameplay-release.ps1](../scripts/test-gameplay-release.ps1). Repositórios temporários dos testes não substituem os arquivos reais do app.

| Configuração | Pixels / dpi | Escopo | Resultado |
|---|---|---|---|
| 360 dp / fonte 100% | 720×1280 / 320 | Suíte completa | [45/45](evidencias-0.1.18/verificacao/android-360dp.log) |
| 320 dp / fonte 100% | 720×1440 / 360 | Nove classes de layout/interação/recursos | [29/29](evidencias-0.1.18/verificacao/android-320dp.log) |
| 414 dp / fonte 100% | 828×1472 / 320 | Mesmas nove classes | [29/29](evidencias-0.1.18/verificacao/android-414dp.log) |
| 320 dp / fonte 130% | 720×1440 / 360 | Mesmas nove classes | [29/29](evidencias-0.1.18/verificacao/android-320dp-font130.log) |

Os novos casos Android verificam explicação de U completo, Ponte com/sem borda elegível, vitória com recompensa já salva, diário e bestiário bloqueado/desbloqueado. Fluxos automáticos usam entradas do bot para concluir aventuras e testar retomada, confirmação única e preservação do progresso. Isso não é teste humano de toque/diversão.

**Fechamento do APK:** a inspeção da fonte 130% encontrou o título do Supremo disputando espaço com o fechamento; a linha passou a reservar espaço para um `IconButton` acessível e o título pode quebrar. Também foi acrescentada espera de 450 ms às capturas para a animação nativa da janela terminar; a primeira captura de vitória estava no meio dessa entrada e a troca de texto da Ponte ainda não tinha sido apresentada no frame capturado. Não foi uma nova regra de combate. A matriz de 132 acima precede esse refinamento de título; no APK final repetiram-se os quatro testes de `VictoryAndResourcesTest` em cada configuração, incluindo limites separados do título/fechamento e novas capturas estáveis:

| Configuração final | Resultado |
|---|---|
| 360 dp | [4/4](evidencias-0.1.18/verificacao/android-360dp-resources.log) |
| 320 dp | [4/4](evidencias-0.1.18/verificacao/android-320dp-resources.log) |
| 414 dp | [4/4](evidencias-0.1.18/verificacao/android-414dp-resources.log) |
| 320 dp / fonte 130% | [4/4](evidencias-0.1.18/verificacao/android-320dp-font130-resources.log) |

**Total: 148 execuções aprovadas, 132 na matriz principal e 16 específicas no APK final.** A suíte completa não foi repetida depois do refinamento restrito ao título; os testes JVM do app e lint foram repetidos. Capturas finais inspecionadas: [vitória](evidencias-0.1.18/360dp/victory-evidence/victory-saved-reward.png), [Ponte sem fusão](evidencias-0.1.18/360dp/victory-evidence/bridge-transfer-only.png), [selo no encerramento](evidencias-0.1.18/360dp/victory-evidence/ending-route-seal.png), [bestiário revelado](evidencias-0.1.18/360dp/victory-evidence/journal-kael-unlocked.png) e [U com fonte 130%](evidencias-0.1.18/320dp-font130/victory-evidence/ultimate-full-next-turn.png).

A suíte principal concluiu aventuras automáticas de Ilsa na vila com e sem sinal de Ponte; o caso novo concluiu Rhen nos rastros, com descanso, nas quatro configurações e novamente no fechamento. São entradas substituídas pelo bot. [Relatório de Rhen](evidencias-0.1.18/360dp/victory-evidence/natural-rhen-rastros.json) · [perfil salvo](evidencias-0.1.18/360dp/victory-evidence/natural-rhen-progress.json) · [Ilsa sem sinal](evidencias-0.1.18/360dp/bot-bridge-evidence/natural-ilsa-no-signal.json). Na seed 20261019, esses fluxos sem sinal terminaram Kael em T5, sem Ressonância; o clímax não é garantido por seed ou política.

## Instalação e dados reais

App e testes foram atualizados com `adb install -r`, sem desinstalar. [Instalação do app](evidencias-0.1.18/verificacao/install-app.txt) · [dos testes](evidencias-0.1.18/verificacao/install-tests.txt). Hashes do save e do relatório reais permaneceram iguais antes/depois da instalação: [antes](evidencias-0.1.18/verificacao/save-before-update.txt) · [depois](evidencias-0.1.18/verificacao/save-after-update.txt).

A atualização final também passou: [app final](evidencias-0.1.18/verificacao/install-app-final.txt) · [testes finais](evidencias-0.1.18/verificacao/install-tests-final.txt). O [hash do APK instalado](evidencias-0.1.18/verificacao/installed-apk-sha256.txt) é igual ao entregue. Depois de todos os testes e da abertura real da `MainActivity`, [save e relatório mantiveram os hashes](evidencias-0.1.18/verificacao/save-final-after-tests.txt). [Abertura fria com Status ok](evidencias-0.1.18/verificacao/abertura-main-activity.txt) · [tela inicial real](evidencias-0.1.18/main-activity.png), mostrando aviso B.2→B.3 e sem apagar o save anterior.

Saves B.2 são identificados como incompatíveis e continuam preservados/exportáveis até o usuário iniciar nova aventura. Não alterar regras de um combate antigo. Schema 1 tem campo opcional `victoryProgress`; perfil já registrado pode ser lido mesmo se o ruleset da aventura for incompatível. Preferências de áudio e demais opções permanecem.

## Limites

Não executados: instalação em telefone físico, aventura manual completa, audição, FPS/energia, pesquisa com duplas humanas, métricas de receita/retorno e integração de anúncios/IA. A prévia HTML de cartas verifica composição em navegador e não substitui teste Compose. A validade comercial e o equilíbrio humano dos números B continuam pendentes.

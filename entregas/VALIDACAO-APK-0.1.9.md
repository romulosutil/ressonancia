# Validação 0.1.9 — acabamento pintado propagado

21 de outubro de 2026 · GDD 5.0 · regras `5.0-B.1` · conteúdo `0.1.0`

## Resultado verificado

APK debug assinado compilado, instalado por atualização e exercitado em emulador Android 15/API 35. A matriz final aprovou **24 testes em cada largura de 320/360/414 dp**, mais **12 testes em 320 dp com fonte a 130%**: 24 casos distintos e **84 execuções finais aprovadas**. Os relatórios JVM contêm 34 testes do motor e 58 do app, sem falhas. Lint sem erros e com seis avisos anteriores.

**Telefone físico, audição e uma nova aventura inteira não foram testados nesta revisão.**

## Pacote

| Item | Resultado |
|---|---|
| APK | `ressonancia-0.1.9-debug.apk` |
| Pacote | `br.com.ressonancia.prototype` |
| Versão | `0.1.9`, código 10 |
| Tamanho | 41.938.799 bytes |
| SHA-256 | `55f07f8d4c0504194e79ebad0c63298146bd1e5db4d12dd538a11492634b5419` |
| Android | mínimo API 26 / Android 8; compile e target 35 |
| Assinatura | `apksigner verify --print-certs` passou |
| Certificado SHA-256 | `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda` |
| Instalação | Atualização por `adb install -r` no emulador Android 15/API 35 |
| APK instalado | Extraído do emulador; SHA-256 idêntico ao arquivo entregue |
| Abertura | Inicialização fria com `Status: ok` / `LaunchState: COLD` |

O pacote e o certificado debug anteriores foram mantidos. O schema de save permanece 1; o progresso das dicas da primeira aventura é preservado. Não foi comparado o save real da instalação antes/depois da primeira atualização desta rodada.

Arquivo extraído em `.tooling/emulator-installed-0.1.9.apk`; abertura registrada em `evidencias-0.1.9/installed-home.png`.

## O que mudou

O autor rejeitou a simplificação visual da 0.1.8 e autorizou propagar o conceito dos novos materiais. Quatro assets pintados foram produzidos com o imagegen integrado a partir dos prints: moldura arqueada em metal, pergaminho, botão dourado e painel de ardósia. Os arquivos e os prompts completos estão em [arte da UI](../docs/arte-ui-0.1.9.md). Os PNGs são locais, com alpha conferido; o centro da moldura de carta é transparente.

O acabamento está nos componentes compartilhados de abertura, modo/herói, cenas, escolhas, passagem do aparelho, cabeçalho e indicadores de combate, mão, fila, leitor, reprodução, ajuda, dicas, seletores, opções e relatório. Os painéis são desenhados em nove regiões para manter o tamanho dos cantos quando o centro cresce. Títulos e ações principais usam serif de sistema; textos de regra e indicadores pequenos continuam sem serifa.

No leitor, a carta usa a mesma face e proporção de retrato da mão, com nome vivo na placa e efeito em pergaminho. A explicação das dicas recebe o mesmo material de leitura. Seleção, bloqueio de controles e impacto conservam suas indicações. Valores e textos continuam no catálogo; prévia e resolução continuam no motor.

Motor, bot, números de balanceamento, RNG, IDs físicos/donos da Ponte, confirmação única e schema de save não foram alterados. As três artes provisórias continuam identificadas. Os exemplos enviados como referência não foram empacotados como telas ou como regras de jogo.

## Compilação, testes JVM e lint

Relatórios: **34 testes do motor e 58 testes do app**, sem falhas/erros. O Gradle reutilizou a tarefa do motor; a do app foi executada no build final da propagação.

Build final: **1 min 22 s**, `84 actionable tasks: 19 executed, 65 up-to-date`, em `.tooling/build-0.1.9-propagation.log`. Lint: zero erros e os seis avisos anteriores — orientação fixa, caminhos vetoriais longos e ícone de aplicação ausente.

Ambiente: Windows, JDK 21.0.12.1+1, Gradle 8.11.1 e SDK 35. Com as variáveis do README:

```powershell
.\android\gradlew.bat -p android :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug --offline --no-daemon --console=plain
```

A primeira compilação apontou uma referência de pacote incorreta de `GenericShape`; ela foi corrigida antes do build aprovado. Log inicial em `.tooling/build-0.1.9-initial.log`. O primeiro build completo dos materiais passou em 1 min 21 s (`.tooling/build-0.1.9-painted.log`); oito testes instrumentados passaram nessa versão intermediária, antes dos ajustes de nome, HUD, seletores e títulos.

## Android e evidências

Emulador `ressonancia_api35`, Android 15/API 35 x86_64, serial `emulator-5554`, renderização por software. O script `.tooling/test-release-019.ps1` instala aplicativo/instrumentação, executa os testes e coleta capturas.

| Rodada | Resultado | Tempo do runner |
|---|---|---|
| 360 dp | 24 aprovados | 72.19 s |
| 320 dp | 24 aprovados | 71.275 s |
| 414 dp | 24 aprovados | 73.692 s |
| 320 dp, fonte 130% | 12 aprovados | 50.673 s |

360 dp: 720 × 1280 px/densidade 320; 320 dp: 720 × 1440/densidade 360; 414 dp: 828 × 1472/densidade 320. Fonte restaurada para 1,0 e emulador para 414 dp ao final. Logs em `.tooling/emulator-0.1.9-final-*.log`.

Dois testes instrumentados novos usam os componentes de produção: galeria com cards, pergaminho e botão; leitor com a mesma moldura, efeito legível e igualdade do estado do combate antes/depois da consulta. Os 22 casos anteriores continuam cobrindo toque/arrasto, fusão, alvos, preparo, desfazer, privacidade, passagem, narrativa, dicas, reprodução, tema e continuidade relevante.

As capturas estão em [evidencias-0.1.9](evidencias-0.1.9/). A galeria é uma composição de teste dos componentes reais, não uma tela gerada por IA. As evidências de combate, leitor e abertura são do aplicativo Compose em execução no emulador.

## Limites

Não foram executados: telefone físico, Android 8/API 26, audição, medição de FPS/memória, aventura inteira em ambas as rotas, dupla local de ponta a ponta ou playtest com jogadores. Capturas e testes automatizados de interface não comprovam a avaliação subjetiva de acabamento ou compreensão por um jogador novo.

Não há publicação em loja, cobrança, IA conectada ou downloads no jogo. Os assets foram gerados no computador e empacotados; o destino continua sendo instalação manual do APK debug.

## Arquivos

- [APK](ressonancia-0.1.9-debug.apk) e [checksum](ressonancia-0.1.9-debug.apk.sha256).
- [Instalação](LEIA-ME-INSTALACAO.md).
- [Assets e prompts](../docs/arte-ui-0.1.9.md).
- [Materiais e cards](evidencias-0.1.9/414dp/painted-evidence/materials.png).
- [Abertura](evidencias-0.1.9/414dp/world-evidence/home.png).
- [Combate](evidencias-0.1.9/414dp/tips-evidence/combat-with-tip.png).
- [Carta aberta](evidencias-0.1.9/414dp/painted-evidence/reader-card.png).
- [Dica](evidencias-0.1.9/414dp/tips-evidence/intentions-tip.png).

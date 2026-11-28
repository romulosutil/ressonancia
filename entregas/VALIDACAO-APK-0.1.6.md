# Validação do APK 0.1.6 — cartas por alvo e design system

21 de outubro de 2026 · GDD 5.0 · regras `5.0-B.1` · conteúdo `0.1.0`

## Resultado verificado

APK compilado, assinado em debug, instalado por atualização e exercitado com testes Compose no emulador Android 15/API 35. A rodada final tem **16 testes em cada largura de 320, 360 e 414 dp**, sem falhas, além dos **quatro fluxos de preparo por alvo em 320 dp com fonte a 130%**. São 16 casos distintos e 52 execuções finais aprovadas. Os relatórios JVM contêm **34 testes do motor e 51 do app**, sem falhas/erros. O motor não mudou e sua tarefa foi reutilizada pelo Gradle.

**Telefone físico não foi testado.** Esta rodada exercitou fluxos de combate em cenários preparados. Não representa uma nova partida completa da aventura, playtest de diversão, auditoria de acessibilidade ou medição de fluidez.

## Entrega e instalação conferidas

| Item | Resultado |
|---|---|
| Arquivo | `ressonancia-0.1.6-debug.apk` |
| Pacote | `br.com.ressonancia.prototype` |
| Versão | `0.1.6`, código 7 |
| Tamanho | 34,077,294 bytes |
| SHA-256 | `fa29ddb17396bf38b4b3b57844ab56ec340d092cf6b084bea7b1a2aa09466ae0` |
| Android | mínimo API 26 / Android 8; compile e target 35 |
| Assinatura | `apksigner verify --print-certs` passou |
| Certificado SHA-256 | `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda` |
| Instalação | `adb install -r` passou; teste APK também instalado |
| Arquivo instalado | Extraído do emulador; SHA-256 idêntico ao arquivo de entrega |

O arquivo extraído está em `.tooling/emulator-installed-0.1.6.apk`. Pacote, certificado e schema 1 são os anteriores. Nesta rodada não foi comparado o save antes/depois da atualização. Testes JVM existentes de continuidade continuam aprovados; isso não equivale a fechar o processo manualmente em todos os pontos de uma partida.

## Alterações exercitadas

**Carta e alvo.** Os espaços pagos vazios saíram da tela principal. Tocar carta e alvo, ou arrastar até ele, usa a primeira ação livre. O resumo mostra apenas jogadas já preparadas, com miniatura, número, alvo e desfazer. A fila vazia não ocupa altura; Mover grátis fica junto da orientação da mão. Desfazer conserva os números das ações seguintes e restaura a prévia do motor.

**Correção de toque.** Em 320 dp, duas verificações da primeira rodada falharam: o toque no centro da área antiga de uma carta atingia a carta vizinha, que estava sobreposta. O toque de movimento acabou reservando a Ponte, e o toque de ataque não produziu PLAY. A ilustração completa agora é separada da faixa exposta usada por toque/arrasto. Essa faixa mantém sua largura ao selecionar. As mesmas verificações passaram na rodada final; suas expectativas não foram removidas. Um novo arrasto também limpa a seleção e o alvo transitórios anteriores.

**Fluxos principais.** Foram verificados Postura em Rhen seguida de ataque Prata resultante da fusão, com IDs físicos e ordem conservados; retirada do ataque e retorno à mão; seleção de outra carta antes de arrastar um ataque ao segundo inimigo; movimento grátis escolhido antes da carta, sem consumir ação; Véu em Ilsa e depois Elo Prata/Ouro no leitor por toque em Rhen, conservando a defesa na ação 1. Os testes verificam que inimigos, RNG e estado confirmado permanecem inalterados durante o preparo.

Os casos anteriores de arrasto para inimigo, soltura fora dos alvos, estabilidade da mão durante seleção/cancelamento, movimento por encaixe, privacidade da dupla, revelação da carta jogada, reprodução, pausa, velocidade, pular e aviso das cenas preparadas também passaram. O cenário com dois inimigos é Ponte/Promoção, com Sentinela e Eco-Lobo; não se apresenta como nova partida completa contra dois Eco-Lobos na rota da vila.

**Design system.** Cartas usam uma face comum no leque, miniaturas e reprodução; moldura chanfrada, filetes discretos, metal/estrelas por rank e ícone/rótulo por função. Ataque usa lâminas; defesa, escudo. Os ícones são vetores locais de Lorc / Game-icons.net, CC BY 3.0. Cinco SVGs originais e `ICON_CREDITS.txt` estão empacotados no APK; a atribuição também aparece nos detalhes das configurações.

O cabeçalho agora tem herói/turno, iniciativa, Combinar e Menu. Ajuda, sons, opções e lista acessível ficam no Menu. Selecionar uma carta oferece Ler; o leitor mantém os efeitos completos do catálogo. A seleção impede Lutar enquanto o alvo/encaixe está pendente.

**Ilsa e informação pública.** Versos da dupla têm retrato comum do dono, tipo e rank. Não revelam habilidade oculta. Ao jogar, a carta de Ilsa revela sua face ilustrada e o nome. A inspeção da imagem `ilsa-played-and-backs.png` confirmou uma carta revelada e a mão restante em verso. As imagens de Postura, Investida e Prisão continuam provisórias e registradas no leitor; não foram criadas três ilustrações finais nesta tarefa.

**Temas entre mundos.** `WorldVisualTheme` inicia a separação de pigmentos semânticos e padrões. `RessonanciaTheme` recebe o tema, e a nova face/cabeçalho o consultam. Solvarra continua como ensaio visual. Cenários/arte e alguns componentes anteriores ainda usam a paleta específica do arco; não há geração, conteúdo ou seletor de novos mundos nesta revisão. A direção vigente está na seção 12 de `direcao_de_arte.md`.

## Ambiente e comandos

Windows, JDK local 21.0.12.1+1, Gradle 8.11.1, SDK 35. Android Emulator 36.2.12, AVD `ressonancia_api35`, API 35 x86_64, serial `emulator-5554`, WHPX, GPU host, quatro núcleos e 4 GB. Nenhum telefone foi conectado para estes testes. Emulador sem saída de áudio.

Com as variáveis locais do README:

```powershell
.\android\gradlew.bat -p android :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug --offline --no-daemon --console=plain
```

Último build: **1m 15s**, tarefas reportadas pelo Gradle: `84 actionable tasks: 14 executed, 70 up-to-date`, log `.tooling/build-0.1.6-release.log`. O sandbox inicialmente bloqueou a comunicação local com o daemon; o comando foi executado com a permissão de ambiente apropriada. Não houve substituição de um build por verificação documental.

Cada rodada completa usou `adb shell am instrument -w -r br.com.ressonancia.prototype.test/androidx.test.runner.AndroidJUnitRunner`. A rodada de fonte ampliada restringiu `-e class` a `DirectTargetInteractionTest`. As configurações de resolução não foram alteradas durante as rodadas finais aprovadas.

| Verificação | Resultado |
|---|---|
| Motor JVM | 34 aprovados; zero falhas/erros |
| App JVM | 51 aprovados; zero falhas/erros |
| Android 320 dp | 16 aprovados; 56.262 s |
| Android 360 dp | 16 aprovados; 56.759 s |
| Android 414 dp | 16 aprovados; 57.891 s |
| 320 dp, fonte 130% | 4 aprovados; 23.115 s |
| Lint | Zero erros; seis avisos |
| Assinatura, versão e hash instalado | Conferidos |

320 dp usou 720 × 1440 px/densidade 360; 360 dp usou 720 × 1280 px/densidade 320; 414 dp usou 828 × 1472 px/densidade 320. O fator de fonte foi restaurado para 1,0 após o teste ampliado.

Os seis avisos do lint são os três anteriores (orientação fixa/API e ícone de aplicação ausente) e três avisos de caminhos vetoriais longos. Não foi medida a diferença de desempenho desses vetores em telefone. O teste de fontes a 130% cobre quatro fluxos, não todas as telas ou todas as configurações de acessibilidade.

Uma rodada intermediária de 320 dp foi interrompida por iniciar a configuração seguinte antes de terminar a instrumentação. Ela foi descartada e repetida isoladamente. Seu log está em `.tooling/emulator-0.1.6-interrupted-320dp.log`. Os resultados aprovados acima estão nos três logs `emulator-0.1.6-release-<largura>dp.log` e em `emulator-0.1.6-release-font130.log`.

## Inspeção visual e limites

As capturas do emulador ficam em [evidencias-0.1.6](evidencias-0.1.6/), separadas por largura e fonte. Foram inspecionadas a mão de Rhen, a de Ilsa, o resumo de duas ações e a face jogada de Ilsa com os versos restantes. As capturas de reprodução são da arena isolada do teste Compose; não são uma gravação da aventura. Uma captura inicial de Ilsa saiu antes do primeiro desenho da tela; o helper foi corrigido para capturar o conteúdo Compose após sincronização, e as imagens finais foram refeitas.

A primeira inspeção também mostrou que a faixa vazia consumia altura da arena; ela foi removida antes das rodadas finais. A inspeção com fonte ampliada revelou corte do número do turno: nome e turno passaram a usar textos separados, e a entrelinha de Mover grátis foi ajustada. Nos aparelhos mais baixos, a arena ainda diminui quando aparece o resumo das jogadas. Nenhuma nova medição de FPS foi executada; as métricas da versão 0.1.5 não são resultados desta versão.

Não foram executados nesta revisão: telefone físico, Android 8/API 26, audição, nova aventura completa nas duas rotas, dupla local de ponta a ponta, teste com jogadores, fechamento manual em todos os momentos ou auditoria completa de acessibilidade. Motor, bot, RNG, catálogo de números, donos/IDs físicos da Ponte e confirmação única foram preservados. A UI continua usando `GameEngine.preview`; não ganhou uma regra própria de dano.

## Arquivos

- [APK 0.1.6](ressonancia-0.1.6-debug.apk) e [checksum](ressonancia-0.1.6-debug.apk.sha256)
- [Instalação](LEIA-ME-INSTALACAO.md)
- [Rhen em 414 dp](evidencias-0.1.6/414dp/design-evidence/rhen-hand.png)
- [Ilsa em 414 dp](evidencias-0.1.6/414dp/design-evidence/ilsa-hand.png)
- [Ilsa jogada e versos](evidencias-0.1.6/414dp/design-evidence/ilsa-played-and-backs.png)

Nenhuma publicação em loja, cobrança, conexão com mestre de IA ou download durante o jogo foi adicionado.

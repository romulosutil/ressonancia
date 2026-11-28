# Validação do APK 0.1.8 — cards e dicas da primeira partida

21 de outubro de 2026 · GDD 5.0 · regras `5.0-B.1` · conteúdo `0.1.0`

## Resultado verificado

APK debug assinado compilado, instalado por atualização e exercitado em emulador Android 15/API 35. A matriz final passou com **22 testes em 320, 360 e 414 dp**, mais **10 testes em 320 dp com fonte a 130%**: 22 casos distintos e **76 execuções finais aprovadas**. Os relatórios JVM registram 34 testes do motor e 58 do app, sem falhas. Lint sem erros, com seis avisos anteriores.

**Não foi testado telefone físico nem concluída uma nova aventura inteira nesta revisão.** Os testes de dicas entram na rota Vila como cada herói e na dupla; os demais casos de combate usam cenários preparados. Isso não equivale a jogar novamente as duas rotas e os dois modos de ponta a ponta.

## Pacote

| Item | Resultado |
|---|---|
| APK | `ressonancia-0.1.8-debug.apk` |
| Pacote | `br.com.ressonancia.prototype` |
| Versão | `0.1.8`, código 9 |
| Tamanho | 33.533.662 bytes |
| SHA-256 | `f3f4f5c128c3cd76646f9e82a916e41211f5da82cb84b884954f209d009f2b8f` |
| Android | mínimo API 26 / Android 8; compile e target 35 |
| Assinatura | `apksigner verify --print-certs` passou |
| Certificado SHA-256 | `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda` |
| Instalação | Atualização por `adb install -r` no emulador Android 15/API 35 |
| APK instalado | Extraído do emulador, com SHA-256 idêntico ao arquivo entregue |
| Inicialização fria | `am start -W`: `Status: ok`, `LaunchState: COLD` |

O certificado debug e o pacote foram mantidos. O save continua com schema 1 e recebe um campo opcional de progresso das dicas, com valor padrão para saves antigos. A compatibilidade foi verificada por teste, removendo o campo novo de um snapshot e restaurando o mesmo combate. Não foi comparado o save real do aplicativo instalado antes/depois da primeira atualização desta rodada.

O APK extraído está em `.tooling/emulator-installed-0.1.8.apk`. A captura `evidencias-0.1.8/installed-home.png` registra a abertura depois da transição do Android.

## Implementação

**Cards.** Trilhos e cantos gravados, emblema de estrelas por rank, selo de função e placa de nome com serif de sistema. A face continua compartilhada entre leque, fila e reprodução; miniaturas omitem detalhes. O leitor reutiliza os emblemas e os cantos e separa o efeito em um painel com “1 AÇÃO · VALORES BASE”. O título tem largura flexível junto do botão de fechar. Os valores vêm do catálogo e a prévia continua vindo do motor.

**Referências.** As onze imagens enviadas pelo autor foram preservadas em `docs/referencias-card-game/` e analisadas como referências visuais. Nenhuma foi empacotada no APK ou interpretada como regra do jogo. Os ornamentos são desenhados por código. Não houve geração de novas ilustrações; Postura, Investida e Prisão mantêm a identificação de arte provisória.

**Aprendizado.** A primeira aventura iniciada ou retomada oferece convites de dicas contextuais. Tocar abre a explicação; voltar fecha sem marcar. “Entendi” salva a leitura e “Dispensar dicas” oculta o guia. As opções permitem reiniciar. Os convites acompanham intenção inimiga, escolha de carta, preparo, estados, Supremo e Especial; as cenas explicam rota e fogueira. Treinos preparados não consomem o guia da aventura. Na dupla, os reconhecimentos são separados por herói/votante e a passagem do aparelho não mostra dicas da próxima mão.

**Persistência.** O progresso usa a escrita atômica existente. Uma falha ao salvar conserva o progresso anterior. Dicas não alteram planos, Vida, RNG, relatório ou resultado pendente. O motor, o catálogo de números, o bot, IDs físicos/donos da Ponte e a confirmação única não foram modificados.

O [design system e mapa das dicas](../docs/design-system-cartas-e-dicas.md) relaciona componentes e situações às regras do GDD 5.0.

## Testes JVM e compilação

Os relatórios contêm **34 testes do motor e 58 do app**, sem falhas ou erros. O motor foi reutilizado pelo Gradle. Os 58 testes do app foram executados no primeiro build desta revisão e reutilizados nas conferências seguintes.

Sete casos novos verificam: leitura salva e retomada sem mutação do combate/relatório; falha de gravação sem progresso falso; primeira aventura, dispensa e reinício explícito; treino sem consumir o guia; snapshot antigo sem o campo novo; passagem e progresso de cada herói; dicas de Ponte, Em trânsito e Inspirada independentes do plano secreto do parceiro.

Windows, JDK 21.0.12.1+1, Gradle 8.11.1 e SDK 35. Com as variáveis locais do README:

```powershell
.\android\gradlew.bat -p android :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug --offline --no-daemon --console=plain
```

O primeiro build completo passou em **1 min 35 s**, com 30 tarefas executadas e 54 reutilizadas (`.tooling/build-0.1.8-initial.log`). A conferência final passou em **33 s**, com sete executadas e 77 reutilizadas (`.tooling/build-0.1.8-final.log`). Lint: **zero erros e seis avisos** anteriores — orientação fixa, caminhos vetoriais longos e ícone de aplicação ausente. A mensagem de compatibilidade entre versões de XML das ferramentas do SDK não impediu a compilação.

O sandbox bloqueou inicialmente os sockets locais de Gradle e ADB; os comandos foram executados com a permissão de ambiente apropriada. Isso não foi uma falha de compilação do código.

## Android e inspeção visual

Emulador `ressonancia_api35`, Android 15/API 35 x86_64, serial `emulator-5554`, renderização por software. Não foi usado telefone físico. A matriz e a coleta estão em `.tooling/test-release-018.ps1`.

| Rodada final | Resultado | Tempo do runner |
|---|---|---|
| 360 dp | 22 aprovados | 61.522 s |
| 320 dp | 22 aprovados | 62.673 s |
| 414 dp | 22 aprovados | 62.457 s |
| 320 dp, fonte 130% | 10 aprovados | 40.723 s |

320 dp: 720 × 1440 px/densidade 360; 360 dp: 720 × 1280/densidade 320; 414 dp: 828 × 1472/densidade 320. Fonte restaurada para 1,0 e emulador para 414 dp ao final. Logs em `.tooling/emulator-0.1.8-final-*.log`.

Três testes Android novos exercitam abertura/retorno/leitura/dispensa de dicas, retomada da preferência, leitor com painel de regras, passagem da dupla com aprendizado independente e dica de rota sem voto nem avanço de cena. Os 19 testes anteriores continuam cobrindo seleção/arrasto, fusão e prévia, plano e desfazer, interação com alvo, leitor, privacidade, cenas, reprodução e troca de pigmentos.

As capturas estão em [evidencias-0.1.8](evidencias-0.1.8/). Foram inspecionados leque, leitor, convite de dica, diálogo de dica e dica narrativa em larguras estreitas; a fonte ampliada conserva rolagem e botões de leitura/dispensa acessíveis. A avaliação de compreensão por jogadores continua pendente.

### Ocorrências durante a validação

A primeira rodada dos três testes novos teve uma falha de seletor: o título da dica existia tanto no convite ao fundo quanto no diálogo. O teste foi corrigido para selecionar o título dentro da janela da dica. O log original está em `.tooling/emulator-0.1.8-tips-first.log`; os dois testes de combate já tinham passado nessa rodada.

Duas rodadas com fonte a 130% falharam ao capturar a primeira tela de `DirectTargetInteractionTest`, por `ComposeTimeoutException` no redraw forçado de `captureToImage`, antes de executar o restante desse caso. Os nove outros casos passaram em ambas. Logs preservados em `.tooling/emulator-0.1.8-font130-capture-timeout-first.log` e `.tooling/emulator-0.1.8-font130-retry.log`. Essas rodadas não contam como aprovadas.

O coletor desse teste passou a usar captura da janela Android, como os testes de leitor e dicas já faziam. A asserção de mão visível e todas as asserções de interação/estado foram mantidas; nenhuma mudança de produção foi feita para contornar a captura. A matriz foi repetida com a instrumentação atualizada.

## Limites

Não foram executados nesta revisão: telefone físico, Android 8/API 26, audição, medição de FPS, aventura inteira pelas duas rotas, dupla local de ponta a ponta ou playtest de compreensão/diversão. Os cenários preparados continuam separados da campanha e não demonstram cadência natural de Supremos.

Não há publicação em loja, cobrança, IA conectada ou downloads durante o jogo. A instalação debug manual permanece o destino da entrega.

## Arquivos e exemplos

- [APK debug](ressonancia-0.1.8-debug.apk) e [checksum](ressonancia-0.1.8-debug.apk.sha256).
- [Instalação e uso das dicas](LEIA-ME-INSTALACAO.md).
- [Cards na mão](evidencias-0.1.8/414dp/tips-evidence/combat-with-tip.png).
- [Carta aberta](evidencias-0.1.8/414dp/tips-evidence/reader-with-rules-panel.png).
- [Dica no combate](evidencias-0.1.8/414dp/tips-evidence/intentions-tip.png).
- [Fonte a 130%](evidencias-0.1.8/320dp-font130/tips-evidence/intentions-tip.png).

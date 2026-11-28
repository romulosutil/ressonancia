# Validação do APK 0.1.3 — encaixes, artes, áudio retro e mestre local

21 de outubro de 2026 · GDD 5.0 · `rulesetVersion 5.0-B.1` · `contentVersion 0.1.0`

## Artefato verificado

| Item | Resultado |
|---|---|
| APK compilado | `android/app/build/outputs/apk/debug/app-debug.apk` |
| APK entregue | `entregas/ressonancia-0.1.3-debug.apk`, cópia idêntica ao build |
| Tamanho | 33,474,943 bytes |
| SHA-256 | `0bcf8b3a470ca296c395d49354655ebfc2cb867e5af562f9494b342f0ad20cf6` |
| Pacote | `br.com.ressonancia.prototype` |
| Versão | `versionName 0.1.3`, `versionCode 4` |
| Android | mínimo 8.0/API 26; target/compile 35 |
| Assinatura | `apksigner verify --print-certs` passou |
| Certificado SHA-256 | `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda` |
| Compatibilidade de atualização | Pacote e certificado iguais ao APK 0.1.2, code superior; instalação não executada |

Builds e registros anteriores preservados. Nenhuma publicação em loja, assinatura, compra ou cobrança criada. A consulta de conexão à Runway não gerou conteúdo; a execução seguiu somente caminhos gratuitos. Recursos necessários ficam locais no APK, sem chave de IA ou download ao jogar.

## Implementação

**Encaixes.** O diálogo do print foi retirado do fluxo de movimento. M inicia escolha no leque, sem decidir âncora por lista. Arrastar diretamente para a mão escolhe uma posição legal; carta → Mover/M → encaixe é a alternativa por toque. Os pontos mostram possibilidade de fusão, e a faixa informa M grátis ou 1 ação antes da escolha. Lutar fica desativado enquanto falta escolher a posição. Voltar/cancelar não envia comando. O leitor completo também devolve o movimento à mão, sem lista textual de âncoras ou sugestões de posições.

O gesto usa IDs físicos e coordenadas de tela. A geometria das âncoras é congelada no começo do arrasto para que o deslocamento visual do espaço não altere o destino sob o dedo. A mão principal agora mostra a projeção do plano: fusões previstas aparecem imediatamente, e cartas agendadas saem da prévia para a faixa. Desfazer recompõe a mão. Somente `GameEngine.preview` calcula essa projeção; a UI não calcula outro dano.

**Artes.** Movimentos sem habilidade/rank nos metadados passam a recuperar a carta pelo ID físico. Suporte que registra Guarda antes do marcador PLAY busca a carta confirmada correspondente. A associação de carta em execução é guardada por herói, sem tomar emprestada a última carta de outro ator. Postura tem apresentação própria; movimento e Guarda também mostram a face. Faces maiores, imagem com sombra apenas no rodapé, e retenção breve após impacto aumentam a visibilidade. Cartas não jogadas do parceiro continuam usando verso com informação permitida.

**Áudio.** Trilha de batalha 16-bit de HydroGene, exploração de Emma_MA e cursor/confirmação de KillaMaaki, com licenças verificadas e créditos dentro do APK. Os outros efeitos originais receberam tratamento retro. Nenhuma gravação foi extraída de jogo comercial. São 23 arquivos: duas músicas, quatorze efeitos e sete falas. [Fontes, licenças e modificações](../docs/audio-combate.md).

**Mestre.** Voz local em português, personagem original masculino maduro/sereno, baseada no caminho gratuito da skill extreme-motion-design. Sete falas de 7,1–10,7 s cobrem abertura, rotas, preparações e finais. Não é clone de ator ou de personagem de filme. Apenas arquivos prontos são empacotados; o modelo e o ambiente Python ficam no computador.

Frases foram geradas separadamente, com durações reais usadas no catálogo de legendas. A posição do MediaPlayer dirige legenda e deslocamento suave das imagens. Não se afirma alinhamento por palavra. Pausa interrompe o movimento ligado à voz, e movimento reduzido evita a câmera. Sem voz, há avanço visual lento independente. A escolha não exige esperar a fala. Relato completo fica em Ler; só a consequência mecânica da opção aberta aparece antes da confirmação. A votação e a liderança da dupla não mudam; votos ocultos não são narrados.

Voz, música e efeitos têm controles independentes. A preferência nova é persistida com valor padrão para saves antigos. Foi corrigido o tratamento de falha ao salvar preferências na tela inicial: o app não confirma visualmente uma alteração que não conseguiu gravar. Background/perda de foco pausam os players; a fala para na passagem do aparelho e ao sair da cena.

## Regras e continuidade

Nenhum arquivo do módulo `:core` foi modificado nesta revisão. Catálogo, fórmulas, bot, seis cartas iniciais, M/três ações, dono físico da Ponte, determinismo e resultado salvo antes da apresentação são preservados. O schema do save continua 1; o novo campo de preferência tem default. Gestos, intenção de encaixe e reprodução de fala não são comandos mecânicos.

A mão é uma prévia do plano próprio, sujeita a interferência do parceiro. Vida/Guarda confirmadas e RNG não mudam ao encaixar ou agendar. Narração pode reiniciar ao reabrir uma cena, sem repetir sua consequência. Resultado de batalha continua apenas reproduzido após o commit.

## Verificações executadas

Windows, JDK 21.0.12.1+1 local, Gradle 8.11.1 e SDK 35. Rodada completa offline sem cache de tarefas: **BUILD SUCCESSFUL em 1m42s, 65 tarefas executadas** (`.tooling/build-0.1.3-final.log`). Após o último ajuste do leitor e o teste de falha de preferência, a verificação de entrega passou em **1m11s, 18 tarefas executadas e 47 atualizadas**, incluindo recompilação do app, testes do app, testes Compose compilados, lint e montagem (`.tooling/build-0.1.3-delivery.log`).

```powershell
.\android\gradlew.bat -p android :core:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --offline --no-daemon --console=plain
```

Variáveis no README. A rodada completa acrescentou `--rerun-tasks`.

| Verificação | Resultado executado | Limite |
|---|---|---|
| Motor JVM | **34 testes aprovados**, zero falhas/erros | Regras e caracterização existentes; motor sem mudanças |
| App JVM | **39 testes aprovados**, zero falhas/erros | 13 persistência, 10 projeção, 5 arrasto, 4 movimento/ritmo e 7 novos casos |
| Novos casos | M pede encaixe sem âncora/ação automática; inserção conserva cartas; prévia funde sem commit; arte recuperada por ID; Guarda usa Véu correto; fala corresponde a fatos; legendas ordenadas dentro do clipe | Evidência lógica, não percepção visual/tátil |
| Preferência de voz | Mudo sobrevive à retomada com/sem aventura; falha de gravação não confirma o mudo | Não testa AudioManager/MediaPlayer em Android |
| Instrumentação Compose | **8 testes compilados, não executados** | Inclui M → encaixe sem lista, presença da arte, precisão do toque/arrasto, estabilidade, ocultação e leitura da consequência |
| Lint Android | **0 erros, 3 avisos** | Orientação fixa (dois avisos) e ícone de app ausente |
| Áudio | **23 arquivos decodificados pelo FFmpeg sem erros** | Integridade/codec, sem audição humana em telefone |
| Catálogo de voz | Sete clipes, legendas com limites/ordem verificados e durações medidas | Não houve alinhamento/transcrição independente por palavra |
| Empacotamento | Os 23 arquivos conferidos byte a byte dentro do APK, mais `AUDIO_CREDITS.txt` | Não prova reprodução nos diferentes aparelhos |
| Assinatura/manifesto/hash | Conferidos; cópia de entrega igual ao build | Não equivale a instalação |
| Android disponível | `adb devices -l`: lista vazia | Nenhum aparelho/emulador autorizado conectado |
| Instalação, execução e partida em Android | **Não executadas** | Não se afirma toque, ritmo, layout ou áudio testados em aparelho |

O aviso conhecido de biblioteca nativa sem strip e o aviso de versão XML do SDK continuam no log, sem erro de compilação. A amostra de voz com trilha foi disponibilizada para audição; houve escolha explícita do caminho local gratuito, mas não há aprovação humana de timbre/sotaque registrada.

## Pendências para playtest

Instalar/atualizar conservando save e testar o cenário de fusão. Observar abertura de espaço, precisão de encaixe, transformação da mão, ações cheias, desfazer, M/pago, apoio, promoção, Ponte, posição ausente, informação oculta e volta do sistema. Conferir especialmente larguras 320/360/414 dp, fontes ampliadas, lista acessível e leitor de tela.

Ouvir voz, nomes próprios, volume e timbre no alto-falante/fones. Testar foco/call, sair/retomar, voz pausada, mudo independente, emenda de loop e sincronismo percebido. A escolha musical foi baseada nos arquivos dos autores e na integridade técnica; não há auditoria humana musical registrada. A voz local é uma aproximação do tom solicitado, sem alegação de equivalência a uma atuação profissional.

Concluir as duas rotas solo com cada herói e em dupla, derrota/repetição, encerramento, relatório e fechamento durante planejamento/passagem/animação/cena. Os testes JVM não substituem essas partidas.

As três artes provisórias da versão anterior continuam: Postura e Investida reutilizam Rhen; Prisão reutiliza Ilsa. Esta revisão corrige a exibição das ilustrações disponíveis e sua associação ao evento; não criou artes específicas novas para essas técnicas. O movimento de cenas é transformação 2D/parallax leve, sem animação esquelética ou vídeo gerado.

## Entrega

- [APK 0.1.3](ressonancia-0.1.3-debug.apk) e [checksum](ressonancia-0.1.3-debug.apk.sha256)
- [Instalação e teste rápido](LEIA-ME-INSTALACAO.md)
- [Amostra do mestre](previa-mestre-0.1.3.mp3)
- [Áudio, créditos e geração local](../docs/audio-combate.md)
- [Contrato de interface](../docs/ux-touch-sdd.md)
- [Registro anterior 0.1.2](VALIDACAO-APK-0.1.2.md)

# Validação do APK 0.1.10

22 de outubro de 2026 · revisão de acabamento a partir dos oito pontos do autor

## Artefato

- Pacote: `br.com.ressonancia.prototype`, versão `0.1.10`, `versionCode 11`.
- APK debug assinado: [ressonancia-0.1.10-debug.apk](ressonancia-0.1.10-debug.apk), 50,945,760 bytes.
- SHA-256: `133c78f24e3e904ca0eb6528760da8b47a82c57b04eaf73345eccfd728dc6ea6`.
- Certificado SHA-256: `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda`, mesmo das entregas anteriores. `apksigner verify` confirmou assinatura v2.
- `aapt` confirmou minSdk 26 e target/compileSdk 35. Não há permissão INTERNET.
- Instalado por `adb install -r` no emulador Android 15/API 35. O `base.apk` extraído da instalação tem hash idêntico ao arquivo entregue. Não foi comparado o save antes/depois da atualização. A abertura pela MainActivity após force-stop retornou `Status: ok` e `LaunchState: COLD`; a [captura da abertura](evidencias-0.1.10/cold-start.png) foi conferida. Log: `.tooling/cold-start-0.1.10.txt`. Esse resultado não é um benchmark de desempenho.

## Alterações

Hierarquia entre continuar/nova aventura/ações auxiliares; controles maiores; seletores multilinha com altura de conteúdo e margem segura; nomes medidos na placa de carta e estrelas vetoriais regulares; seleção de herói com retrato grande; dicas curtas sem modal; destaque e área de alvo abrangendo todo o oponente; novas pinturas de Eco-Lobo, Sentinela e Kael, com enquadramento por identidade e sem flutuação ociosa. Vencidos deixam de anunciar ataques ativos.

A reprodução reserva altura estável ao título/resumo e permite rolagem para detalhes adicionais. Motor, catálogo `5.0-B.1`, bot, RNG, IDs/donos físicos e schema de save não mudaram. [Decisões, assets e prompts](../docs/acabamento-ui-0.1.10.md). Os prints do retorno estão em [referências](../docs/referencias-card-game/retorno-0.1.9/), fora do APK.

## Build, testes locais e lint

Compilação final de app/instrumentação: `.tooling/build-0.1.10-release.log` (`BUILD SUCCESSFUL`). Verificação JVM/lint do código final: `.tooling/checks-0.1.10-release.log`.

Relatórios JVM: **34 testes do motor e 58 do aplicativo**, zero falhas/erros/ignorados. O motor inalterado foi reutilizado pelo Gradle; os testes do app foram reexecutados. Lint: **zero erros, 9 avisos**. Seis avisos já existiam (orientação retrato, três caminhos vetoriais e ícone do aplicativo); três avisos novos identificam sprites antigos que foram preservados como recursos de referência e agora estão sem uso. Não foram suprimidos.

## Testes Android finais

Emulador `ressonancia_api35`, Android 15/API 35 x86_64, `emulator-5554`, renderização por software. Script: `.tooling/test-release-0110-final.ps1`. A matriz final começou pela fonte ampliada.

| Rodada | Resultado | Tempo do runner | Configuração |
|---|---|---|---|
| 360dp | 26 aprovados | 78.562 s | 720 × 1280 px · densidade 320 |
| 320dp | 26 aprovados | 81.878 s | 720 × 1440 px · densidade 360 |
| 414dp | 26 aprovados | 86.513 s | 828 × 1472 px · densidade 320 |
| 320dp-font130 | 14 aprovados | 62.892 s | 720 × 1440 px · densidade 360 · fonte 130% |

**92 execuções instrumentadas finais aprovadas.** Fonte restaurada para 1,0 e emulador para 414 dp ao final.

Os testes cobrem preparo por toque/arrasto, fusão, IDs físicos, seleção e cancelamento, áreas de alvo, ausência de dano antecipado, desfazer, privacidade da dupla, passagem de aparelho, reprodução/pausa/velocidade, estabilidade da arena, troca de tema, narrativa, dicas e consulta do leitor. O teste das dicas seleciona e cancela uma carta com a dica visível, sem diálogo e sem alterar o combate; progresso/dispensa e independência por herói continuam verificados.

Os dois casos novos verificam os sinais longos dentro dos limites visuais/táteis, sem corte vertical ou horizontal de glifos, e a abertura com save e controles alcançáveis. Capturas em [evidencias-0.1.10](evidencias-0.1.10/) usam os componentes reais em execução. A galeria de materiais é uma composição de teste, não uma tela do jogo nem imagem gerada.

## Ocorrências intermediárias

A primeira rodada de 360 dp encontrou quatro falhas: deslocamento da arena entre resumo de ataque/apoio, duas expectativas antigas de rolagem dentro do modal de dicas removido, e a flag de overflow de texto por arredondamento. A arena ganhou altura reservada; as interações de dicas foram atualizadas para os controles em linha; a verificação de texto passou a conferir os limites reais de cada linha e a altura, conservando a verificação dentro da moldura. Log: `.tooling/emulator-0.1.10-initial-360dp.log`.

Uma rodada intermediária passou 26 testes em cada largura padrão, mas encontrou dois problemas em 320 dp/fonte 130% ao interagir com oponentes após preparar ações. Dicas/indicadores foram compactados e a área semântica de alvo foi alinhada à área completa de toque/arrasto, incluindo o indicador, com destaque nesse mesmo limite. Log: `.tooling/emulator-0.1.10-final-font130.log`. Houve também uma compilação intermediária sem o import de `clipToBounds`, corrigido antes da versão final. A rodada seguinte passou fonte 130%, 360 dp e 320 dp; a de 414 dp foi encerrada intencionalmente por force-stop durante a conferência visual para incorporar a separação nome/Vida e os rótulos curtos. O resultado “Process crashed” dessa interrupção não é contabilizado como falha espontânea nem como rodada aprovada. Logs preservados em `.tooling/emulator-0.1.10-pre-hud-*.log`; a matriz foi repetida integralmente no APK entregue.

## Limites

Não foram testados nesta revisão: telefone físico, Android 8/API 26, audição, FPS/memória, nova aventura completa nas duas rotas ou dupla de ponta a ponta com jogadores. Não se realizou playtest de compreensão e qualidade subjetiva. Fonte ampliada prioriza informações e acesso aos comandos; o espaço disponível para as pinturas varia com a altura de tela e a quantidade de ações preparadas.

Não houve publicação em loja, cobrança, IA conectada ou download no jogo. As novas pinturas são assets provisórios empacotados offline.

## Capturas

- [Abertura com save e hierarquia](evidencias-0.1.10/414dp/finish-evidence/home-save.png).
- [Seleção de herói](evidencias-0.1.10/414dp/world-evidence/hero-setup.png).
- [Kael na arena](evidencias-0.1.10/414dp/finish-evidence/arena.png).
- [Sinais e margens](evidencias-0.1.10/414dp/finish-evidence/signals.png).
- [Dica curta no combate](evidencias-0.1.10/414dp/tips-evidence/intentions-tip.png).
- [Carta e placa de nome](evidencias-0.1.10/414dp/painted-evidence/reader-card.png).
- [Materiais e estrelas](evidencias-0.1.10/414dp/painted-evidence/materials.png).

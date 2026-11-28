# Validação do APK 0.1.15

22 de outubro de 2026 · movimento de combate 2.5D

## Artefato

- Pacote `br.com.ressonancia.prototype`, versão `0.1.15`, código `16`.
- [APK debug assinado](ressonancia-0.1.15-debug.apk), **51.336.752 bytes**, Android 8/API 26 ou superior, target/compileSdk 35.
- SHA-256 `45149377e8ddbb6012db1cf0bc29317d3ad48094ca274bef246969d24e0b03c4`; [checksum](ressonancia-0.1.15-debug.apk.sha256).
- Assinatura v2 verificada. Certificado SHA-256 `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda`, igual ao da 0.1.14. [Verificação](evidencias-0.1.15/verificacao/assinatura.txt).
- [Metadados](evidencias-0.1.15/verificacao/apk-badging.txt) e [permissões](evidencias-0.1.15/verificacao/apk-permissions.txt). Sem permissão INTERNET.
- Atualização instalada com `adb install -r`, sem desinstalação, no emulador Android 15/API 35 x86_64 `emulator-5554`. O APK extraído da instalação tem o mesmo hash da entrega. [Comparação](evidencias-0.1.15/verificacao/instalacao-hash.txt). Não houve comparação do arquivo de save de uso antes/depois; continuidade e confirmação única são cobertas pelas regressões automatizadas.

## Mudanças

Arena compartilhada com escala e ordem de desenho pela posição Y dos pés. Sprites inteiros com encaixe proporcional, sombras elípticas suaves, respiração e cisalhamento com fase individual estável, recuo elástico amortecido e flash de perigo após dano confirmado. O golpe fatal permanece visível no contato e depois desaparece. Fundo acompanha arrasto e ataques de Sentinela/Kael com deslocamento limitado e margem de cobertura. Retirado o tremor/zoom da arena inteira.

Movimento reduzido suprime as transformações; pausa congela o progresso do impacto e o relógio do idle. Motor, regras `5.0-B.2`, conteúdo `0.1.0`, bot `bridge-2`, IDs/donos, RNG mecânico e schema 1 permanecem. [Decisões e implementação](../docs/movimento-combate-0.1.15.md).

## Compilação e JVM

[Build final](evidencias-0.1.15/verificacao/build.log): `BUILD SUCCESSFUL`.

```powershell
$env:JAVA_HOME = "$PWD/.tooling/jdk-21.0.12.1+1"
$env:ANDROID_HOME = "$PWD/.tooling/android-sdk"
$env:ANDROID_USER_HOME = "$PWD/.tooling/android-user"
$env:GRADLE_USER_HOME = "$PWD/.tooling/gradle-user"
./android/gradlew.bat -p android :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug --offline --no-daemon --console=plain
```

Relatórios: **48 testes do motor e 65 do app**, sem falhas, erros ou ignorados. O motor, inalterado, teve resultados reaproveitados pelo Gradle. Os 65 do app foram executados no build final. [Motor](evidencias-0.1.15/verificacao/core-tests/) · [app](evidencias-0.1.15/verificacao/app-tests/).

Os cinco testes novos verificam profundidade por Y, fase individual e limites da respiração, impulso/rebote/repouso da mola, parallax limitado/oposto e movimento reduzido. Lint: **zero erros e dez avisos**, mantidos da revisão anterior. [XML](evidencias-0.1.15/verificacao/lint.xml).

## Android

Emulador Android 15/API 35 x86_64. Execução reproduzível: [test-depth-release.ps1](../scripts/test-depth-release.ps1). A rodada final usa o APK com o hash acima.

Os três testes novos exercitam o confronto natural com dois Eco-Lobos, tamanho/enquadramento, arrasto e cancelamento com estado/RNG preservados, impacto do resultado confirmado com alvos estáveis e comparação visual do flash isolado. A suíte completa também cobre preparo por toque/arrasto, parceiro, sigilo da mão, pausa/velocidade/pular, dicas, continuidade e troca de tema.

| Configuração | Escopo | Resultado |
|---|---|---|
| 360 dp · 720×1280 · fonte 100% | Suíte completa | [37 aprovados](evidencias-0.1.15/verificacao/android-360dp.log) |
| 320 dp · 720×1440 · fonte 100% | Interação, profundidade, impacto e reprodução | [15 aprovados](evidencias-0.1.15/verificacao/android-320dp.log) |
| 414 dp · 828×1472 · fonte 100% | Interação, profundidade, impacto e reprodução | [15 aprovados](evidencias-0.1.15/verificacao/android-414dp.log) |
| 320 dp · 720×1440 · fonte 130% | Interação, profundidade, impacto e reprodução | [15 aprovados](evidencias-0.1.15/verificacao/android-320dp-font130.log) |

**82 execuções finais aprovadas**, sem falhas. A assinatura/hash acima corresponde ao APK usado em todas as quatro configurações. O script restaurou 414 dp e fonte 100% ao encerrar.

Capturas finais da raiz Compose: [Eco-Lobos em 320 dp](evidencias-0.1.15/320dp/depth-evidence/wolves-idle.png), [360 dp](evidencias-0.1.15/360dp/depth-evidence/wolves-idle.png), [414 dp](evidencias-0.1.15/414dp/depth-evidence/wolves-idle.png), [fonte 130%](evidencias-0.1.15/320dp-font130/depth-evidence/wolves-idle.png), [arrasto](evidencias-0.1.15/414dp/depth-evidence/wolves-drag.png), [impacto](evidencias-0.1.15/414dp/depth-evidence/spring-hit.png) e [repouso](evidencias-0.1.15/414dp/depth-evidence/settled.png). Eco-Lobos e arrasto usam a tela de combate natural. Impacto e repouso usam o componente de arena de produção num teste instrumentado com snapshot inicial fixo, para comparar a apresentação; seus números de Vida não demonstram progressão de uma partida. A reprodução completa e a atualização do resultado foram verificadas pelos testes de fluxo. As capturas demonstram composição e estados visuais; a fluidez em telefone físico não foi avaliada.

## Ocorrências de desenvolvimento

A primeira tentativa de build e o primeiro acesso ao ADB esbarraram na restrição de conexão local do sandbox; as execuções autorizadas fora dele funcionaram. Não houve instalação de novas ferramentas nem download de dependências.

Dois testes JVM iniciais detectaram a representação de zero negativo no deslocamento em repouso. A implementação agora retorna `Offset.Zero` explicitamente. [Build inicial](evidencias-0.1.15/verificacao/build-inicial.log).

A primeira rodada Android aprovou o arrasto natural e falhou na comparação exata de pixels do inimigo vizinho durante os efeitos de área da apresentação. A verificação foi dividida: componente isolado confirma que o flash afeta só o alvo; arena completa verifica alvo confirmado, pixels do atingido e estabilidade das áreas de toque. O coletor inicial também capturou quadros antes da apresentação da janela; foi acrescentada espera do compositor. [Rodada inicial](evidencias-0.1.15/verificacao/android-inicial.log). As capturas iniciais não são evidência visual de aprovação.

A rodada seguinte aprovou 37 testes em 360 dp e 14 de 15 em 320 dp; a comparação do vizinho no componente isolado ainda falhou. A direção do cenário isolado foi alinhada à formação de produção, mas a divergência em 320 dp persistiu e exigiu inspeção dos pixels capturados. [360 dp intermediário](evidencias-0.1.15/verificacao/android-360dp-antes-enquadramento.log) · [320 dp intermediário](evidencias-0.1.15/verificacao/android-320dp-antes-enquadramento.log).

Na rodada que isolou os pixels, a suíte completa de 360 dp passou com comparação exata. Em 320 dp, a [captura diagnóstica](evidencias-0.1.15/verificacao/android-pixel-diagnostic.log) mostrou **239 de 194.400 pixels** diferentes no vizinho, com variação máxima de **3/255** por canal e alfa idêntico. Isso é compatível com arredondamento de rasterização na densidade fracionária 2,25. O teste agora admite até 0,5% de pixels alterados, com diferença máxima de 4/255 por canal; tint ou deslocamento perceptível continuam falhando. [Antes](evidencias-0.1.15/pixel-diagnostic/neighbour-before.png) · [depois](evidencias-0.1.15/pixel-diagnostic/neighbour-after.png). A comparação do alvo atingido continua exigindo mudança visível. A [compilação desses testes e lint](evidencias-0.1.15/verificacao/build-testes-final.log) passou. Nessa etapa o código/APK de produção permaneceu idêntico; as três configurações restantes foram repetidas com `-Skip360`.

A inspeção visual encontrou sprites pequenos apesar de inteiros. As dicas foram integradas aos controles da mão e a arena ganhou espaço. Foi acrescentada verificação de altura mínima dos sprites na cena natural. Os três testes novos passaram na [conferência de enquadramento](evidencias-0.1.15/verificacao/android-enquadramento.log). Como a captura da janela continuou retornando quadros vazios de forma intermitente, o coletor final passou a capturar diretamente o desenho da raiz Compose; os quadros anteriores ficaram fora da evidência final.

A primeira rodada de fonte 130% aprovou 13 de 15 casos e encontrou dois problemas reais de espaço: sprites abaixo da altura mínima e identificação da carta sobre os indicadores dos heróis. [Rodada anterior](evidencias-0.1.15/verificacao/android-font130-antes-espaco.log). Os controles do plano passaram a crescer apenas o necessário; o resumo da reprodução conserva altura com rolagem e a identificação tem espaço reservado antes de dimensionar a carta. A matriz final começa pela fonte ampliada para verificar primeiro essa condição.

A rodada seguinte de fonte ampliada aprovou 14 de 15 e expôs a mudança de tamanho da carta ao pausar. O botão **Reproduzir** quebrava linha e aumentava a altura dos controles, reduzindo a arena. A faixa agora tem altura estável, três áreas iguais e rótulos em uma linha. [Falha anterior](evidencias-0.1.15/verificacao/android-font130-pausa-antes.log).

## Limitações

Não houve teste em telefone físico, medição de FPS/energia, audição, playtest de conforto ou nova aventura jogada manualmente de ponta a ponta. Quadros estáticos não validam a percepção de fluidez em hardware real. A pintura usa deformação sutil de sprite; não há rig independente de membros/cauda. Não houve publicação em loja nem cobrança.

[Instalação e atualização](LEIA-ME-INSTALACAO.md).

# Validação do APK 0.1.5 — emulador, ação 2 e ritmo do Coop

21 de outubro de 2026 · GDD 5.0 · regras `5.0-B.1` · conteúdo `0.1.0`

## Resultado

O APK foi **compilado, instalado, atualizado e exercitado em emulador Android 15**. Foram executados **16 testes de interface em cada uma das larguras 320, 360 e 414 dp**, com zero falhas na rodada da entrega. Os relatórios JVM contêm **34 testes do motor e 51 do app**, sem falhas ou erros. Telefone físico não foi usado.

O arquivo instalado foi extraído novamente do emulador e seu SHA-256 comparado ao APK da entrega: são idênticos. As capturas mostram as cartas de Rhen e Ilsa e a privacidade da mão restante. A [gravação final](evidencias-0.1.5/turno-coop-final.mp4) mostra Rhen como Coop de Ilsa, em um turno real do app.

## APK conferido

| Item | Resultado |
|---|---|
| Entrega | `entregas/ressonancia-0.1.5-debug.apk` |
| Tamanho | 34.050.141 bytes |
| SHA-256 | `01a140ab19a8eafaa66cb9341d3dbbbb36a84ff78aed84acaf727a5a83a697f9` |
| Pacote | `br.com.ressonancia.prototype` |
| Versão | `versionName 0.1.5`, `versionCode 6` |
| Android | mínimo API 26/Android 8.0; target/compile 35 |
| Assinatura | `apksigner verify --print-certs` passou |
| Certificado SHA-256 | `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda` |
| APK instalado | Hash igual ao build e à entrega; cópia de conferência em `.tooling/emulator-installed-0.1.5.apk` |
| Atualização | `adb install -r` de 0.1.4 para 0.1.5 executado com sucesso; arquivo de save idêntico antes/depois da primeira atualização |

Pacote, chave debug e schema de save preservados. Não houve publicação em loja, cobrança, integração online ou alteração das regras.

## O que foi encontrado e corrigido

**Ação 2.** Com dois inimigos, arrastar uma carta para a ação 2 aguardava o alvo sem indicar que a escolha estava pendente. A carta parecia voltar à mão e nada explicava o próximo passo. Além disso, o comando que abria o leitor não conservava o número da ação; confirmar Elo pelo leitor podia usar a primeira ação livre.

A UI agora conserva o número escolhido e mostra a carta na ação pendente com **“Escolha o alvo”**, além de **“Ação 2 · escolha o alvo”** junto à seleção. Ação → carta → alvo e carta → ação → alvo são aceitos. O leitor conserva a ação escolhida. Lutar aguarda a conclusão/cancelamento do alvo ou encaixe. Nenhum efeito é antecipado ao reservar a carta.

Foi reproduzida a sequência do print: encontro da vila com dois Eco-Lobos; Postura na ação 1; Corte Solar Prata arrastado para a ação 2; escolha do lobo. A ação 1 permaneceu Postura, e a ação 2 permaneceu Corte no alvo escolhido. [Escolha pendente](evidencias-0.1.5/acao-2-escolha-o-alvo.png) e [ação concluída](evidencias-0.1.5/acao-2-confirmada.png).

**Movimento grátis.** O antigo M tinha a mesma aparência das ações e não explicava que reorganizava a mão. Agora se chama **Mover grátis**, com cor própria, símbolo de movimento e **“Antes das ações”**. Ao tocá-lo sem carta, a UI pede a carta e explica a reorganização. Depois, pede um ponto de encaixe. Não joga a carta nem gasta uma das três ações. As miniaturas das ações também passaram a manter proporção, com nome ao lado, sem imagem achatada. [Explicação na tela](evidencias-0.1.5/mover-gratis-explicado.png).

**Alvo desaparecendo em telas baixas.** A primeira execução dos dez testes antigos teve duas falhas: tocar/arrastar uma carta até o inimigo não reservava o ataque. A inspeção em 360 × 640 dp mostrou a área do inimigo sem altura ao selecionar uma carta. Textos pequenos herdavam uma altura de linha maior que sua fonte e consumiam a arena. A tipografia agora acompanha o tamanho da fonte; retratos e mão usam dimensões menores em telas baixas. Os dois testes originais passaram sem enfraquecer suas verificações.

**Carta do Coop cobrindo Vida.** As primeiras capturas da reprodução completa mostraram a face ampliada sobre os retratos. Agora ela usa o espaço acima dos heróis e reduz proporcionalmente quando necessário. Seu rótulo também fica acima da Vida. A origem do efeito usa a mesma posição da carta. Uma área estável para os textos evita que a arena salte entre ataque e apoio.

**Ritmo e mensagem de efeito.** A gravação revelou que mover Elo/Postura podia anunciar seu efeito sem a carta ter sido jogada. Movimentos agora dizem apenas que reorganizam a mão. Fusões automáticas da compra/reposição ou da expiração de Inspirada deixam de ocupar um destaque separado na reprodução principal. O histórico completo mantém esses eventos, e a mão final continua vindo do estado confirmado. Fusões provocadas pelas ações permanecem animadas. No turno final gravado, o combate chega ao resumo por volta de 7–8 s, sem uma cauda de fusões da reposição.

## Ambiente do emulador

Android Emulator **36.2.12**, imagem oficial AOSP **Android 15/API 35 x86_64**, aceleração WHPX e GPU do host. Configuração final: quatro núcleos, 4.096 MB de RAM. AVD `ressonancia_api35`, serial `emulator-5554`. JDK 21.0.12.1+1, Gradle 8.11.1 e SDK 35 locais.

A versão 37.2.12 instalada inicialmente parou antes do kernel, mesmo ao variar renderização e aceleração. Foi usada a versão estável anterior do [arquivo oficial do Android Emulator](https://developer.android.com/studio/emulator_archive), com SHA-256 do download conferido. Não foi necessário alterar BIOS, recursos do Windows ou drivers. A configuração e os pacotes ficam em `.tooling/`.

Uma rodada inicial de 414 dp terminou no Android, mas perdeu o retorno completo pelo canal de instrumentação. Foi desativado o congelamento de processos apenas no AVD e a rodada foi repetida. A rodada final de entrega abaixo possui o resultado completo das três larguras. O emulador foi usado sem saída de áudio; audição não foi avaliada.

## Verificações executadas

Com as variáveis locais do README:

```powershell
.\android\gradlew.bat -p android :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug --offline --no-daemon --console=plain
```

A primeira rodada com os ajustes de UI passou em 1 min 37 s. Depois da inspeção das capturas, houve nova montagem para reposicionar a carta. Após a revisão da gravação, um novo teste teve uma importação ausente, corrigida antes da entrega. A verificação final passou em **35 s, 84 tarefas, 5 executadas e 79 atualizadas**, no log `.tooling/build-0.1.5-final.log`. Houve reaproveitamento de tarefas já verificadas; o módulo do motor não mudou.

No Android, cada rodada foi executada com:

```powershell
adb -s emulator-5554 shell am instrument -w -r br.com.ressonancia.prototype.test/androidx.test.runner.AndroidJUnitRunner
```

| Verificação final | Resultado |
|---|---|
| Motor JVM | 34 testes aprovados, zero falhas/erros; tarefa sem mudanças na última rodada |
| App JVM | 51 testes aprovados, zero falhas/erros |
| Android 360 × 640 dp — 720 × 1280 px, densidade 320 | 16 aprovados em 24,175 s |
| Android 320 × 640 dp — 720 × 1440 px, densidade 360 | 16 aprovados em 29,812 s |
| Android 414 × 736 dp — 828 × 1472 px, densidade 320 | 16 aprovados em 32,604 s |
| Total da instrumentação final | 16 casos distintos, 48 execuções aprovadas |
| Lint | Zero erros; três avisos conhecidos: orientação fixa (2) e ícone ausente |
| Manifesto/assinatura/hash | Conferidos; APK instalado idêntico ao entregue |

Logs finais: `.tooling/emulator-0.1.5-delivery-320dp.log`, `360dp.log` e `414dp.log`. Metadados consolidados em `.tooling/release-0.1.5-metadata.json`.

Os seis testes Android novos cobrem ação 2 escolhida primeiro com dois inimigos; ação 2 após Postura com ataque fundido; M escolhido antes da carta sem consumir ação; Elo pelo leitor na ação 2; reprodução completa com ataque/Guarda/Elo dos dois heróis, sem deslocar a arena nem cobrir Vida; pausa, velocidade e pular com resultado confirmado preservado. Os dez casos anteriores também foram executados. Seis regressões JVM novas cobrem seleção explícita, retomada, indicação do leitor, fusões da reposição e mensagem de movimento.

## Observação visual e ritmo

Foram inspecionadas capturas reais da reprodução completa de Corte Solar, Prisão de Cristal, Véu Espelhado e Elo, além de pausa, nas três larguras. As 15 imagens ficam em [evidências](evidencias-0.1.5/emulator-evidence/). A carta jogada se revela; cartas ainda não jogadas do parceiro continuam em verso, incluindo alvos de promoção. A arte provisória de Prisão continua sendo Ilsa, conforme catálogo anterior.

No app completo, houve interação por toque e arrasto como Rhen no confronto da vila e como Ilsa no cenário de treino contra Kael. O primeiro roteiro reproduziu o print; o segundo mostrou ataques de Rhen como Coop, incluindo Corte, Ponte e Investida. As gravações incluem sequências naturais do bot, sem substituir seus comandos por uma animação fictícia.

A configuração inicial de dois núcleos degradou a medição: houve uma gravação com cerca de 14,5 quadros/s e uma amostra sem gravação com 91,47% de quadros fora do prazo. Essas medições de diagnóstico não foram tratadas como aprovação de fluidez. Com quatro núcleos/4 GB e GPU do host, a amostra final **sem gravador** registrou **721 quadros, 9 fora do prazo (1,25%)**, mediana de duração reportada de 22 ms e p95 de 29 ms. [Relatório bruto](evidencias-0.1.5/ritmo-final-sem-gravacao.txt).

A gravação final foi feita em 360 × 734 px para reduzir o custo do gravador: **1.053 quadros em 17,980289 s, cerca de 58,6 quadros/s**. O vídeo é silencioso. Essas medidas descrevem este emulador; não estabelecem desempenho em telefone físico ou em toda a aventura. A inspeção conferiu a ordem, a leitura das faces e a estabilidade dos alvos; não representa playtest de diversão com jogadores.

## Regras preservadas e limites

Nenhum arquivo de `:core` foi alterado. Permanecem o catálogo, dano, bot, RNG, IDs físicos, donos da Ponte, confirmação única, salvamento anterior à animação e índices originais do histórico. A prévia continua chamando o motor. O conteúdo e as regras mantêm as versões anteriores; o save continua no schema 1.

Não foram executados nesta rodada: telefone físico, Android 8/API 26, fontes ampliadas, audição, aventura completa nas duas rotas, dupla local de ponta a ponta ou fechamento manual do processo em todos os momentos da animação. Persistência e passagens continuam cobertas pelos testes JVM existentes, mas isso não é apresentado como nova partida completa no Android.

O relatório continua em **Opções e relatório de teste**, com exportação por escolha do usuário. As três artes provisórias anteriores e os mesmos áudios locais foram mantidos.

## Entrega

- [APK 0.1.5](ressonancia-0.1.5-debug.apk) e [checksum](ressonancia-0.1.5-debug.apk.sha256)
- [Instalação e explicação do movimento grátis](LEIA-ME-INSTALACAO.md)
- [Gravação final do Coop](evidencias-0.1.5/turno-coop-final.mp4)
- [Registro anterior 0.1.4](VALIDACAO-APK-0.1.4.md)

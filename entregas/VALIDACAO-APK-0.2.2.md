# Validação — Ressonância 0.2.2

25/10/2026 · pacote `br.com.ressonancia.prototype` · versionCode 28 · Android mínimo API 26 · protocolo remoto 2. Regras `5.0-T.1`, conteúdo `0.2.0`, bot offline `bridge-7-elo-janela` e save offline schema 1 preservados.

## Entrega e evidência

- [APK debug assinado](ressonancia-0.2.2-debug.apk), **61.251.170 bytes**; [SHA-256](ressonancia-0.2.2-debug.apk.sha256): `c7215400f054ce81bef948c2bc2d54d429fa494fc08dc2bd93400f544fa7fe19`.
- Certificado debug SHA-256 `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda`, mantido para atualização sobre a 0.2.1. [Verificação com apksigner](evidencias-0.2.2/verificacao/signature.txt).
- [Instalação](LEIA-ME-INSTALACAO.md) e [investigação/implementação](../docs/sincronizacao-amigavel-0.2.2.md).
- Servidor **0.2.1 / protocolo 2** compatível; este ciclo entrega atualização do cliente, sem novo protocolo ou distribuição de servidor obrigatória.

O autor relatou uma partida coop em celulares separados. As duas exportações fornecidas concordam na revisão 84 e no resultado do turno 5 de Kael: o servidor recebeu a confirmação de leitura de Rhen, mas ainda não a de Ilsa. Os arquivos não contêm erro de transporte nem o marcador de leitura local; não comprovam a causa exata da queda. Foi reproduzido e corrigido um caminho compatível com essa espera: ACK recusado por revisão antiga, pedido removido e resultado já marcado como lido no celular.

## Compilação e JVM

Build local offline com JDK 21, Gradle Wrapper 8.11.1 e SDK 35. O ciclo limpo executou `:app:clean :core:test :server:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug`, com `-Pkotlin.incremental=false`. Após o refino do cabeçalho, foram repetidos os testes do app, geração dos dois APKs e lint. **BUILD SUCCESSFUL**, zero erros e 12 avisos de lint existentes.

| Módulo | Testes | Falhas/erros |
|---|---:|---:|
| Motor | 110 | 0 |
| App | 112 | 0 |
| Servidor | 17 | 0 |

Os dez testes JVM novos verificam recuperação do marcador de leitura antigo, reenvio restrito ao mesmo resultado/etapa, proteção de planos confirmados, votos disponíveis, exclusão de descarte/avanço/repetição do reenvio automático, distinção entre envio próprio e espera pelo parceiro, orientação de falha e intervalo progressivo limitado. Permanecem aprovados determinismo, persistência, idempotência, privacidade e as aventuras HTTP completas das duas rotas.

[Build limpo](evidencias-0.2.2/verificacao/build-final.log) · [build final do cabeçalho](evidencias-0.2.2/verificacao/build-header-final.log) · [contagens JVM](evidencias-0.2.2/verificacao/jvm-results.json) · [lint XML](evidencias-0.2.2/verificacao/lint-results-debug.xml).

## Android

Emulador Android 15 / API 35. Atualização instalada por cima da 0.2.1, sem desinstalar, com `adb install -r`; builds de refinamento foram atualizados sobre a mesma instalação. Servidor Kotlin real e isolado na porta 18082, com o segundo participante via HTTP autenticado. Dados finais em `.tooling/remote-sync-header-test-0.2.2`, separados da sala humana da porta 18080.

**27 execuções Android aprovadas no APK final**, com inspeção visual das capturas nas duas larguras.

| Matriz no APK final | Resultado |
|---|---|
| 320 dp, 720×1440, densidade 360, fonte 130% — dez testes remotos | 10/10 aprovados |
| 414 dp, 828×1472, densidade 320, fonte 100% — dez testes remotos | 10/10 aprovados |
| 414 dp — layout, alvos diretos e reprodução compartilhada | 7/7 aprovados |

Os testes remotos exercitam carta/alvo e efeitos reais com Rhen/Ilsa; confirmação explícita de plano vazio; troca segura de endereço; resposta de confirmação perdida; confirmações de plano cruzadas; ACKs cruzados; recuperação de sessão antiga com resultado lido e sem pedido pendente; perda da resposta após o servidor gravar o rascunho e retomada automática com o mesmo pedido, credencial e plano. Durante a falha, conferem mão visível, bloqueio de envio e leitor de cartas disponível; após a volta, o plano permanece e a confirmação volta a funcionar.

[320 dp/fonte ampliada](evidencias-0.2.2/verificacao/android-header-320dp-font130.log) · [414 dp](evidencias-0.2.2/verificacao/android-header-414dp.log) · [compartilhados](evidencias-0.2.2/verificacao/android-header-shared.log).

A inspeção visual refinou o aviso para ocupar o cabeçalho, sem diminuir a arena. Foram encurtados os textos do botão em espera para manter leitura com fonte ampliada. Capturas: [queda em 320 dp/130%](evidencias-0.2.2/header-320dp-font130/connection-lost-arena-preserved.png), [retomada com o mesmo plano](evidencias-0.2.2/header-320dp-font130/connection-restored-same-plan.png), [queda em 414 dp](evidencias-0.2.2/header-414dp/connection-lost-arena-preserved.png).

Rodadas intermediárias incluíram testes reutilizados de um cache Kotlin antigo, seletores ambíguos/seleção de carta ainda aberta no teste e um limite HTTP atingido pela execução seguida das matrizes. O cache foi reconstruído, os seletores e a captura do frame foram ajustados e a instância isolada passou a reiniciar entre matrizes. Esses logs foram preservados como diagnóstico e não contam como aprovação final. O limite do servidor de produção não foi alterado.

## Atualização e conservação

Atualização e abertura fria concluídas no emulador. O hash instalado coincide com o APK entregue, e o pacote informa `0.2.2` / code 28. Save e relatório offline reais mantiveram os mesmos hashes antes e depois da atualização, dos testes e da abertura fria:

| Arquivo privado | SHA-256 |
|---|---|
| `ressonancia_save_v1.json` | `f490260e61435eafe3fd5e9f63f1c15e1ff10cbe4ecf1d6ee07faddcc5c79dcf` |
| `ressonancia_latest_report.json` | `b9386d55b9a1eeb684a69535112bc10dff55d2035203a7eafda31232313f7d61` |

[Antes](evidencias-0.2.2/verificacao/save-before.txt) · [conferência após testes/abertura fria](evidencias-0.2.2/verificacao/save-after.txt) · [hash instalado](evidencias-0.2.2/verificacao/installed-apk-sha256.txt) · [abertura fria](evidencias-0.2.2/verificacao/cold-start.txt).

Nenhum comando de jogo foi enviado à sala humana `ZF6CEIHC`. O servidor principal permaneceu na versão existente; sua consulta de saúde respondeu protocolo 2. [Saúde](evidencias-0.2.2/verificacao/main-server-health.json). A instância isolada foi encerrada. Tamanho/densidade/fonte foram restaurados para 828×1472, 320 dpi e 100%.

## Limites e uso

Não houve instalação ou nova partida humana em telefone físico neste ciclo. A avaliação humana do APK 0.2.2 está pendente. A perda de resposta foi provocada por um relay de testes diante do servidor real; não é uma medição da rede Wi-Fi dos celulares nem uma garantia contra quedas de rede/servidor. A sala continua dependendo do computador acessível; a retomada automática ocorre com a tela remota em primeiro plano. Sem hospedagem pública, IA conectada, conta, loja ou cobrança.

Atualizar os dois APKs **sem desinstalar ou remover a conexão** e retomar a sala existente. Não é necessário começar outra aventura nem trocar o servidor 0.2.1. Planos/resultados e seus efeitos permanecem confirmados uma única vez.

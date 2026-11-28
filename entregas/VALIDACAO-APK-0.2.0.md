# Validação — APK 0.2.0, multiplayer remoto local

23/10/2026, horário de São Paulo. Escopo autorizado: começar o multiplayer remoto e preparar primeiro o teste local. [Contrato, arquitetura e execução](../docs/multiplayer-remoto-0.2.0.md).

## Artefatos entregues

| Campo | Valor |
|---|---|
| APK | [ressonancia-0.2.0-debug.apk](ressonancia-0.2.0-debug.apk) |
| Servidor JVM | [ressonancia-server-0.2.0.zip](ressonancia-server-0.2.0.zip) |
| Pacote | `br.com.ressonancia.prototype` |
| Versão / versionCode | `0.2.0` / `26` |
| Regras / conteúdo / save offline | `5.0-T.1` / `0.2.0` / schema 1 |
| Protocolo remoto / bot offline | 1 / `bridge-7-elo-janela` |
| Android mínimo / alvo | API 26 / API 35 |
| APK, bytes | 61.949.627 |
| ZIP do servidor, bytes | 4.569.804 |
| SHA-256 do APK | `7b7c70d6207c119eeb6aa731ef46d2e0797c10b02489032415de70fe6a4b9ae6` |
| Certificado SHA-256 | `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda` |

[Checksum APK](ressonancia-0.2.0-debug.apk.sha256), [checksum ZIP](ressonancia-server-0.2.0.zip.sha256), [assinatura v2 verificada](evidencias-0.2.0/verificacao/signature.txt) e [metadados](evidencias-0.2.0/verificacao/apk-metadata.txt). A assinatura é a mesma da 0.1.24. Não se publicou em loja nem se criou cobrança.

## Compilação e testes JVM

Ambiente local reutilizado: JDK 21.0.12.1+1, Gradle 8.11.1, SDK/Build Tools 35, Kotlin 2.0.21. Sem dependências novas; servidor usa `jdk.httpserver`, serialização existente e o mesmo `:core`. Compilação offline.

```powershell
./android/gradlew.bat -p android :core:test :server:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug :server:installDist :server:distZip --offline --no-daemon --console=plain
```

**110 testes do motor, 98 do app e 14 do servidor aprovados**, zero falhas/erros/skips. [Contagens](evidencias-0.2.0/verificacao/test-counts.json), [primeiro build completo aprovado](evidencias-0.2.0/verificacao/build-initial-success.log), [build final](evidencias-0.2.0/verificacao/build-final.log), [testes do servidor](evidencias-0.2.0/verificacao/jvm-server/TEST-br.com.ressonancia.server.RoomServiceTest.xml) e [fronteira HTTP](evidencias-0.2.0/verificacao/jvm-server/TEST-br.com.ressonancia.server.HttpBoundaryTest.xml).

O primeiro build completo executou os 110 testes do motor. No build final, o motor foi reaproveitado sem alteração; os 98 do app e 14 do servidor foram executados. A compilação final confirmou ambos os APKs e ZIP; `installDist` já havia sido executado para iniciar o servidor, cujo código de produção não mudou depois.

Os testes do servidor verificam autenticação do lugar, repetição de criação/entrada, versões incompatíveis, privacidade de votos, desempate, ausência de nomes/planos/monte/RNG na resposta, IDs opacos, validação de plano, revisão/contexto antigos, concorrência, igualdade com o executor do motor, resultado único, reinício com recibos, falha de gravação sem mudar bytes/estado, barreira de leitura dos dois jogadores, descarte pelo herói correto, Caído sem nova confirmação e repetição após derrota preservando donos/seed mecânica. A fronteira HTTP cobre JSON inválido/campos desconhecidos, caminhos ausentes, corpo excessivo, Content-Type e limite de pedidos.

Três testes novos do app verificam persistência da credencial/rascunho/pedido pendente, criação sem ter recebido código e a política de URLs: HTTPS para hosts públicos, HTTP só para endereços locais explícitos, sem usuário/caminho/query/fragmento. O transporte não segue redirects.

**Duas aventuras completas por HTTP**, uma Vila e uma Rastros, seed de fixture 20261019, fogueira Ponte, entradas de ambos os heróis geradas por bots somente no teste. Cada campanha concluiu encontro e Kael com duas vitórias, reiniciou a instância HTTP/serviço sobre os arquivos persistidos e repetiu os comandos para simular resposta perdida. A cada etapa de combate conferiu 24 IDs únicos e 12 cartas de cada dono, incluindo Exílio. São dois clientes HTTP no computador, sem interface Android nessas campanhas; não são partidas humanas.

Lint: **zero erros, 12 avisos**, mesmos IDs/quantidades anteriores. [XML](evidencias-0.2.0/verificacao/lint.xml). Os hashes de `CombatModels.kt`, `GameEngine.kt`, `RulesetCatalogue.kt` e do repositório offline permanecem iguais à 0.1.24: [conferência](evidencias-0.2.0/verificacao/rules-unchanged.json). O ViewModel offline recebeu somente a entrada de navegação remota no enum; suas regras de salvamento/resolução permanecem.

## Android executado

Emulador `emulator-5554`, Android 15/API 35 x86_64, 828×1472, densidade 320, largura 414 dp, fonte 100%. Servidor JVM real em `127.0.0.1:18080`, alcançado pelo emulador em `10.0.2.2:18080`. A porta 8080 estava ocupada por outro serviço e não foi alterada. O servidor do piloto foi iniciado em segundo plano com janela oculta e dados em `.tooling/remote-data`.

```powershell
adb -s emulator-5554 install -r entregas/ressonancia-0.2.0-debug.apk
adb -s emulator-5554 install -r android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5554 shell am instrument -w -r -e class br.com.ressonancia.prototype.ui.RemoteRoomInteractionTest,br.com.ressonancia.prototype.ui.NaturalAdventureTelemetryTest,br.com.ressonancia.prototype.ui.ImpactoInteractionTest br.com.ressonancia.prototype.test/androidx.test.runner.AndroidJUnitRunner
```

**9/9 testes no APK final aprovados**, [log](evidencias-0.2.0/verificacao/android-flows-final.log):

- **Três remotos:** criação pela tela Compose, entrada pelo segundo cliente HTTP, votação privada, confirmação dos dois planos, leitura do resultado e turno seguinte; recriação do ViewModel/repositório; pedido de confirmação persistido e já recebido pelo servidor, repetido pelo app sem duplicar o resultado; servidor inacessível mantendo credencial/pedido pendente.
- **Quatro aventuras offline automáticas:** Rhen e Ilsa, com/sem sinal, rota Vila, com retomada de reprodução e confirmação repetida.
- **Duas interações do Impacto:** treinos de cada rank e escolha do alvo principal, onda e continuidade da reprodução confirmada.

O teste remoto de tela usa um app em emulador mais um segundo cliente HTTP executado pelo teste; não demonstra dois celulares nem dois emuladores. As entradas são automáticas. A perda de resposta é simulada preservando a caixa de saída após o servidor já confirmar o comando, sem salvar a resposta no app; não se interrompeu um roteador. As recriações são de ViewModel/repositório, sem matar o processo a cada fixture. O teste de servidor indisponível usa uma porta sem serviço.

**Falha encontrada e corrigida:** na primeira execução Android, oito testes passaram e o teste de criação da sala falhou ao abrir `OutlinedTextField`: interpolação de linha em `em`/`sp` nos rótulos da tipografia vigente. Os rótulos ficaram estáticos fora dos campos. [Log inicial](evidencias-0.2.0/verificacao/android-initial-failure.log). Nove testes passaram após a correção e foram novamente aprovados depois do ajuste de contraste. [Execução anterior ao contraste](evidencias-0.2.0/verificacao/android-before-contrast.log). A tela final tem fundo/cor de conteúdo explícitos do tema.

Capturas inspecionadas: [sala e informações públicas](evidencias-0.2.0/capturas/sala-combate-rhen.png), [resultado compartilhado](evidencias-0.2.0/capturas/resultado-compartilhado.png). A tela é rolável; a posição de rolagem das capturas não mostra a página inteira. Não foi repetida a matriz 320/360/414 dp/fonte ampliada; o modo remoto tem interface de teste e ainda não usa a arena/reprodução animada offline.

## Atualização e conservação dos dados

Atualizado sobre a versão instalada `0.1.24`/25 com `adb install -r`, sem desinstalar. [Instalação inicial](evidencias-0.2.0/verificacao/install-app.txt), [instalação final](evidencias-0.2.0/verificacao/install-app-final.txt), [versão instalada](evidencias-0.2.0/verificacao/installed-version.txt) e [hash instalado](evidencias-0.2.0/verificacao/installed-apk-sha256.txt), igual ao APK entregue.

Hashes do save e relatório offline reais idênticos [antes](evidencias-0.2.0/verificacao/save-before.txt), [após testes](evidencias-0.2.0/verificacao/save-after-tests.txt) e [ao final](evidencias-0.2.0/verificacao/save-after-final.txt). Abertura real após `am force-stop`: [COLD/Status ok](evidencias-0.2.0/verificacao/cold-start.txt). Isso comprova abertura/conservação de bytes, não a conclusão humana da aventura antiga.

A conexão remota do app real usa `noBackupFilesDir/remote`, independente de `files/ressonancia_data`; testes usam diretórios temporários. A credencial não entra no backup Android. A sala persiste no servidor e não migra o save offline. Remover a conexão/desinstalar perde o lugar autenticado; não há conta/recuperação neste piloto. O relatório remoto copia somente a visão filtrada, sem token. Testes de retomada remota foram feitos com as fixtures temporárias descritas, não com uma sala humana preexistente.

## Limites e próximo teste

Pendente: dois celulares físicos na mesma rede e partida humana completa; internet/HTTPS hospedado, latência real, notificações, sessão prolongada, recuperação de identidade, backup de servidor, teste de carga, audição/FPS/energia, entendimento/diversão e matriz visual completa do novo modo. Scripts de execução local foram usados; o script de parada está incluído com verificação de PID/linha de comando, mas não foi usado para encerrar o servidor deixado ativo ao final. ZIP gerado; launcher distribuído isolado e Docker/container não foram executados.

O próximo passo é o teste humano com dois aparelhos e o servidor no computador, conforme [as instruções](../docs/multiplayer-remoto-0.2.0.md). Não foi criada hospedagem, serviço externo, túnel, conta, IA conectada, loja ou cobrança. Nenhuma regra de firewall foi alterada automaticamente. Não se afirma validação humana, segurança pública de produção ou equilíbrio a partir destas simulações.

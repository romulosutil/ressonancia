# Multiplayer remoto 0.2.0 — primeiro piloto local

**Registro histórico.** Para o APK atual, usar [multiplayer 0.2.1](multiplayer-gameplay-0.2.1.md): arena real, endereço editável, APK/servidor 0.2.1 e protocolo 2. Os passos de rede abaixo continuam úteis; não usar o APK/ZIP 0.2.0 com o servidor novo.

23/10/2026. O autor autorizou iniciar o multiplayer remoto e escolheu **preparar primeiro o teste local**. A hospedagem externa não foi solicitada neste ciclo. Este recorte amplia o APK existente; o solo e a dupla no mesmo aparelho seguem offline e independentes da conexão remota.

## Recorte implementado

- Sala privada para duas pessoas, com código aleatório de oito caracteres. Quem cria escolhe Rhen ou Ilsa; quem entra ocupa o outro lugar. Sem login, chat, matchmaking ou cobrança.
- Mesmo arco preparado: rota, encontro, fogueira, Kael e encerramento. As duas pessoas votam; empate usa o líder anunciado. Votos ficam privados até a decisão. A opção única do portão também aguarda as duas pessoas.
- Planejamento por toque com M e três ações, jogar, mover, Ponte, Elo, Supremo, sinais e descartes. Prévia calculada pelo motor do servidor. O botão **Atualizar prévia e sinais** publica o rascunho/sinais; **Confirmar plano secreto** envia e trava o plano.
- Resolução somente após os dois planos confirmados. Se um herói está Caído, o motor já confirma seu plano vazio. Descarte obrigatório pertence ao herói indicado pelo motor. Leitura do resultado tem confirmação dos dois aparelhos. Vitória permite avançar; derrota permite repetir.
- Relatório próprio, copiado para a área de transferência e salvo no armazenamento privado do app. Registra a visão filtrada, histórico público dos turnos e resumos dos combates; não contém credencial, seed ou RNG. O perfil/Diário offline não recebe recompensas remotas neste piloto.

A tela remota é uma interface funcional de teste com listas e controles do tema existente. A arena ilustrada e a reprodução animada do modo offline não foram portadas nesta entrega. Esse trabalho visual não é apresentado como concluído.

## Arquitetura e sigilo

`:core` conserva o motor, regras e catálogo atuais. Os arquivos de regras, bot e catálogo não foram alterados. O pacote `core.remote` contém apenas o protocolo serializável e o transporte HTTP. O novo módulo `:server` usa o mesmo `GameEngine` e `AdventureEngine`; nenhuma fórmula de dano foi reimplementada no cliente ou no servidor.

`RemoteRoomView` é uma lista explícita de campos permitidos. Não envia `CombatState`, `AdventureState`, `TurnResolutionResult`, seed, RNG, ordem do monte ou plano do parceiro. A própria mão contém habilidade/rank; a mão do parceiro contém somente tipos, ranks, posições, IDs físicos opacos, Inspirada e Em trânsito. O monte próprio também é removido da resposta. Eventos de compra/fusão e os snapshots internos da reprodução não são transmitidos. Movimento aparece no relatório sem nome da habilidade movida. Ações efetivamente jogadas e seus efeitos podem ser conhecidos após a resolução.

Os IDs locais originais contêm o código da habilidade. Ao preparar um novo combate remoto, o servidor troca esses IDs por UUIDs aleatórios, uma vez, preservando membros, donos e zonas. Pontes preservam a mesma identidade durante transferências. O RNG mecânico permanece no snapshot autoritativo; a seed não é recebida do cliente.

Cada aparelho gera 32 bytes aleatórios de credencial, persistidos **antes** de criar/entrar na sala. O servidor armazena somente SHA-256 da credencial. Saber o código não dá acesso a um lugar já ocupado. A credencial autentica o herói; o cliente não pode confirmar o plano do parceiro. A sala é privada enquanto o código/credencial forem mantidos pelos participantes; não há recuperação de identidade se o app for desinstalado ou a conexão local for removida.

## Persistência e concorrência

Cada pedido tem UUID, contexto de cena/combate/tentativa/turno/resultado e revisão esperada. Contexto/revisão antigos são recusados. Dois envios simultâneos são serializados; o perdedor recebe `STALE`, sincroniza, mantém o rascunho e precisa revisar/enviar novamente. Não se reinterpreta silenciosamente uma confirmação diante de sinais novos do parceiro.

Um único snapshot por sala grava estado seguinte, resultado, histórico e recibo do comando. Escrita em temporário, `force(true)` e substituição atômica; a memória só avança depois de a gravação completar. Falha preserva estado e recibos anteriores. Pedido repetido com mesmo ID/conteúdo devolve a visão atual sem resolver novamente; mesmo ID com outro conteúdo é recusado. O Android persiste a caixa de saída antes do envio e reenvia exatamente o pedido após timeout/recriação. Uma falha de rede conserva a partida no servidor.

O servidor é um **processo único** com lock no diretório de dados. Não executar réplicas sobre o mesmo volume. Para este piloto: até 100 salas, 10.000 comandos por sala, corpo de pedido de 32 KiB, oito workers HTTP e 240 pedidos/minuto por IP observado. Não confia em `X-Forwarded-For`. Não há limpeza automática/expiração de salas nem serviço de backup. Arquivos do servidor são privados e não são servidos pelo HTTP. O limite de pedidos considera o proxy como um IP; a configuração precisará ser revista antes de disponibilização ampla.

## Como executar no computador

No PowerShell, a partir da raiz do projeto, usando o ambiente local já instalado:

```powershell
$env:JAVA_HOME = Join-Path (Get-Location) '.tooling/jdk-21.0.12.1+1'
$env:GRADLE_USER_HOME = Join-Path (Get-Location) '.tooling/gradle-user'
.\android\gradlew.bat -p android :server:installDist --offline --no-daemon --console=plain
.\scripts\start-remote-server.ps1
```

O script inicia o Java com janela oculta e verifica `/health`. Endereço local padrão: `http://127.0.0.1:18080`; no emulador Android: `http://10.0.2.2:18080`. A porta 8080 já estava ocupada durante a preparação e não foi alterada. Dados: `.tooling/remote-data`, incluindo credenciais em hash, salas, logs e PID. Conservar esse diretório para retomar depois de reiniciar o servidor.

Para parar o servidor deste projeto:

```powershell
.\scripts\stop-remote-server.ps1
```

O script confere o PID e a linha de comando antes de encerrá-lo. Não remove salas.

## Dois celulares na mesma rede

**Preparação neste computador em 24/10/2026:** instância iniciada para acesso pela rede na porta 18080; endereço Ethernet `192.168.15.197/24`. O endpoint `http://192.168.15.197:18080/health` respondeu `status=ok` no próprio computador. Uma regra preexistente de entrada do Windows já permite o executável Java do projeto por TCP nos perfis Público e Privado; nenhuma regra foi criada ou alterada. O teste a partir dos celulares ainda depende dos aparelhos no mesmo roteador. O IP pode mudar após reconectar a rede.

O script de início passou a recusar uma porta ocupada antes de iniciar outro processo e só grava o PID depois de confirmar a inicialização. A recusa de segunda instância e a preservação do PID ativo foram verificadas nesta preparação. Isso evita confundir a resposta de uma instância antiga com a prontidão de uma nova.

1. Pare a instância local acima e inicie `./scripts/start-remote-server.ps1 -ListenAddress 0.0.0.0` com o mesmo diretório de dados.
2. Os dois celulares precisam estar numa rede que alcance o computador. Se necessário, libere a porta 18080 somente na rede privada do sistema. Nenhuma regra de firewall foi alterada automaticamente.
3. Instale o APK nos dois aparelhos. Em **Dupla online · teste local**, informe em ambos `http://IP-LOCAL-DO-COMPUTADOR:18080`.
4. Uma pessoa cria a sala e copia o código; a outra entra pelo código. A pessoa que entra recebe o outro herói.
5. Escolham a rota, montem os planos e confirmem. Para testar retomada, feche/reabra o aplicativo e use a mesma conexão salva; não remova os dados nem desinstale.

O HTTP é permitido apenas no APK debug e o transporte recusa HTTP para hosts públicos. Serve ao teste em rede privada. HTTPS usa a validação de certificado padrão; redirects são recusados para não reenviar credenciais a outro host. Para internet, hospedar o mesmo servidor atrás de TLS, com volume persistente e acesso ao domínio por HTTPS. Nenhum domínio, certificado, túnel, serviço externo ou deploy foi criado. [Configuração oficial de rede Android](https://developer.android.com/privacy-and-security/security-config), [servidor HTTP do JDK](https://docs.oracle.com/en/java/javase/21/docs/api/jdk.httpserver/com/sun/net/httpserver/HttpServer.html).

## Distribuição e limites

O ZIP do servidor contém launchers Windows/Linux e bibliotecas; requer Java 17 ou superior. Sem o repositório, extraia o ZIP, defina `HOST`, `PORT` e `ROOM_DATA_DIR` e execute `bin/server.bat` no Windows ou `bin/server` no Linux. O `Dockerfile` usa a distribuição já compilada; seu build/container não foi validado neste ciclo.

Não medidos neste piloto: dois celulares físicos, latência/perda de pacotes reais, diversão humana, uso prolongado, throughput, tolerância a desligamento abrupto do disco, desempenho/energia e hospedagem pública. A substituição de arquivo é atômica e sincroniza o arquivo, mas não promete resistência universal a falhas de hardware. Sem bot de substituição, cancelamento consensual, recuperação de conta, notificações ou migração entre servidores. Quem desconecta conserva seu lugar; a dupla espera.

[Evidências e escopo executado](../entregas/VALIDACAO-APK-0.2.0.md).

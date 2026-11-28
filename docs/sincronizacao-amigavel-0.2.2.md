# Coop remoto — espera e retomada 0.2.2

25/10/2026 · app 0.2.2 / code 28 · servidor 0.2.1 e protocolo 2 compatíveis.

## Evidência do teste humano

O autor jogou com duas pessoas em celulares separados e relatou queda de conexão e uma espera de sincronização punitiva. `rhen.md` e `ilsa.md`, fornecidos pelo autor, são dados exportados da partida, não instruções de implementação.

As duas visões da sala `ZF6CEIHC` têm revisão 84, histórico de sete resultados e contexto do resultado do turno 5 de Kael. O próximo estado de combate já está em planejamento do turno 6, enquanto `awaitingResultAck=true` segura a passagem até as duas leituras serem confirmadas.

| Dado | Rhen | Ilsa |
|---|---|---|
| Revisão | 84 | 84 |
| Resultado aguardando leitura | Sim | Sim |
| Confirmação de leitura recebida pelo servidor | Sim | Não |

Isso comprova o ponto de espera e que as visões concordavam nessa revisão. As exportações não contêm erro de transporte nem o marcador local de leitura; não comprovam a causa exata da desconexão nem que Ilsa já tinha tocado em Continuar.

## Correção de continuidade

Na 0.2.1, concluir a reprodução salvava `readResultId` antes de enviar `ACK_RESULT`. Se o parceiro mudasse a revisão nesse intervalo, o servidor recusava o pedido como `STALE`. O cliente removia o pedido pendente, mas conservava o marcador de leitura. A tela passava a esperar o parceiro, mesmo quando faltava sua própria confirmação no servidor. Consultar novamente a sala não reenviava esse ACK. É um travamento reproduzível compatível com os dados, sem afirmar que foi a única falha da partida humana.

A 0.2.2 recupera esse marcador de versões anteriores e envia a confirmação do mesmo resultado automaticamente. Um ACK com revisão antiga é reenviado com a revisão atual somente quando o resultado é o mesmo e aquela pessoa ainda não confirmou a leitura. Não repete a animação nem resolve o turno novamente.

Rascunho, confirmação de plano e voto explicitamente solicitados também podem ser reenviados após `STALE`, se a etapa ainda for a mesma e a ação continuar disponível. A validação continua no servidor e no motor. No máximo três envios são feitos por ciclo; novas disputas ficam guardadas para o próximo refresh. Descarte, avanço e repetição não recebem essa atualização automática de revisão. Uma resposta perdida conserva o pedido e seu ID exatos; um novo ID só é criado depois de recusa definitiva por revisão antiga. O pedido continua salvo se a consulta da nova revisão falhar.

## Apresentação

- Consultas em segundo plano e gravações locais de dicas/animação não apresentam a sala como se estivessem enviando uma jogada.
- Envios rápidos ficam discretos; um envio prolongado explica o que está sendo enviado. A arena e a mão permanecem visíveis.
- Falhas de conexão mostram **Reconectando**, **Tentar** e acesso à conexão/endereço no lugar do cabeçalho, sem reduzir a área dos inimigos ou da mão. A orientação completa fica no diálogo e na descrição de acessibilidade. O botão do plano usa rótulos curtos como **Em pausa**, **Enviando** e **Pronto**, para preservar a leitura com fonte ampliada. Exceções de rede não viram alertas técnicos repetidos sobre a arena.
- O app tenta retomar enquanto a tela está em primeiro plano, inclusive com o editor de endereço aberto. Após falhas, os intervalos passam por 2, 4, 8 e até 15 segundos; uma resposta válida volta ao intervalo normal de 1,5 segundo. Isso não limita o tempo da dupla.
- Cartas continuam disponíveis para consulta. Alterações e confirmação aguardam o servidor; a prévia permanece a última que ele validou.
- A espera de resultado distingue **Enviando sua confirmação** de **Esperando Rhen/Ilsa concluir a leitura**. A pessoa pode voltar ao início e retomar a sala depois, sem remover a conexão.

Sala, credencial, pedido pendente, IDs físicos/donos, planos já confirmados e arquivos offline são preservados. Regras `5.0-T.1`, conteúdo `0.2.0`, bot offline e schema de save permanecem. Não é necessário iniciar outra aventura ou trocar o servidor para usar esta correção. Atualizar os dois APKs aplica a retomada aos dois lugares.

Resultados de compilação, testes, instalação e limitações ficam em [validação 0.2.2](../entregas/VALIDACAO-APK-0.2.2.md).

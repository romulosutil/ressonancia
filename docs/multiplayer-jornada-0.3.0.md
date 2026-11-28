# Jornada na dupla remota 0.3.0 — protocolo 3

28/10/2026. A Jornada (ruleset `5.0-J.1`, [jornada-0.3.0](jornada-0.3.0.md) §1.4) também roda na sala remota: dois celulares na mesma rede Wi-Fi, servidor local, mesmo motor (`JourneyDirector`) e as mesmas telas da jornada local. Salas clássicas T.1/T.2 continuam abrindo.

## Protocolo e compatibilidade

- `RemoteProtocol.VERSION = 3`; `MIN_COMPATIBLE_VERSION = 2`; `VIEW_LEVEL = 4`.
- **Protocolo 2** = salas clássicas. A visão de uma sala clássica continua respondendo `protocolVersion = 2`, sem os campos novos (`journey`, `modifiers`, `deck`, `owned` usam `EncodeDefault.NEVER`): bytes de visão e de arquivo iguais aos anteriores.
- **Protocolo 3** = sala de Jornada. A visão responde `protocolVersion = 3` e traz `journey` (fase, ato/nível, bênçãos, ofertas pendentes, cartas emprestadas, os dois decks, cartas desbloqueadas informadas por cada aparelho, `lastLevelUp`, `rewardEvents`, quem já confirmou deck/saiu do mercador). Os combates da jornada trazem `modifiers` (nível, Vida máx., bênçãos) para o aparelho mostrar os mesmos números do motor.
- Cabeçalho `X-Ressonancia-View`: ausente = 2 (esquema 0.2.2 congelado), 3 = apps 0.2.3/0.2.4, 4 = app 0.3.0.

| App | Servidor 0.3.0 + sala clássica (T.1/T.2) | Servidor 0.3.0 + sala Jornada | Servidor ≤ 0.2.4 |
|---|---|---|---|
| ≤ 0.2.4 (protocolo 2, nível 2/3) | funciona como antes | recusa **409 VERSION** (“Esta sala usa as regras 5.0-J.1 … exigem o aplicativo 0.3.0 …”); nada é gravado | como antes |
| 0.3.0 (protocolo 3, nível 4) | só retoma salas clássicas em que já tem lugar; entrar por código numa sala clássica é recusado com “crie uma sala nova” | cria e entra | “Versão incompatível” traduzida pelo app: atualizar o servidor e criar sala nova |

Servidor 0.3.0 com sala nova: o app 0.3.0 cria **somente salas de Jornada** (botão “Criar sala · Jornada”). Criar sala clássica com o app novo não foi oferecido.

## Comandos

Existentes, com a regra de líder narrativo: `DRAFT`, `CONFIRM`, `VOTE` (cena, carta emprestada, bênção), `ACK_RESULT`, `DISCARD`, `ADVANCE`, `RETRY`. Novos (somente sala de Jornada, 409 em sala clássica):

- `DECK`: `deck` (3 habilidades do herói de quem envia) + `owned` (cartas colecionáveis desbloqueadas **no aparelho** para esse herói). O servidor valida com `DeckRules` do ruleset J.1 (3 distintas, do herói, sem Ponte, desbloqueadas ou emprestadas) e recusa relato de carta de outro herói, base ou inexistente. Um comando define e confirma o deck. O combate começa quando os dois heróis confirmaram; os IDs físicos recebem a troca opaca, preservando donos.
- `MERCHANT_DONE`: cada aparelho compra com a própria coleção e envia o `owned` atualizado; a jornada segue quando os dois saíram.

Idempotência por `requestId` e contexto (`journey/<ato>/<fase>`), igual aos demais; `DECK` e `MERCHANT_DONE` do parceiro não invalidam a revisão do outro. Estado de “quem confirmou” é gravado no arquivo da sala (`deckConfirmed`, `merchantDone`) e sobrevive a reinício do servidor.

## Recompensas e sigilo

`rewardEvents` vai na visão sem o trecho `:seed:` do ID da vitória (o ID do motor contém a seed da aventura): ficam estáveis por sala e a seed não sai do servidor. Cada aparelho paga o **próprio** perfil pela função idempotente já existente (`RessonanciaViewModel.applyRemoteJourneyRewards`), a cada leitura da visão.

## Não verificado

Nenhum teste com dois celulares reais nem com a UI remota da Jornada em aparelho/emulador. Os testes cobrem servidor (HTTP, dois clientes simulados com bot até `FINISHED`), cliente (reconstrução do estado para as telas, outbox, recuperação, pagamento) e compilação do androidTest.

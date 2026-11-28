# Playtest coop automatizado e refino — 0.2.3

27/10/2026. Três playtests simulados de partidas coop rodaram em paralelo, em cópias isoladas do motor e do servidor. Os achados foram consolidados e corrigidos em dois refinos: remoto e motor/prévia. Depois os playtests foram repetidos como regressão. São jogadores simulados em JVM: **não substituem partida humana nem teste em telefone físico**.

Regras `5.0-T.1`, conteúdo `0.2.0`, save schema 1 e protocolo remoto 2 permanecem. Nenhum número de balanceamento mudou.

## Playtests

| Trabalhador | Escopo | Volume |
|---|---|---|
| PT1 · remoto | Dois celulares simulados via `RoomService`/HTTP real, com reinícios do servidor em cada etapa, queda após gravar, concorrência, jogador AFK e reenvios | 300 aventuras, 62.955 comandos, 1.678 reinícios |
| PT2 · dupla local | Hot-seat no motor, votos discordantes, salvar/retomar em ~71 mil pontos e invariantes a cada turno | 800 aventuras, 10.898 turnos, 3,46 M cartas conferidas |
| PT3 · experiência | Perfis novato, cooperativo, egoísta, cauteloso e bot, em 14 pares, mais variantes experimentais só no harness | 8.400 aventuras (16.800 lutas) |

Relatórios completos: [PT1](../entregas/evidencias-0.2.3/playtest/pt1-remoto-antes/RELATORIO-PT1.md) · [PT2](../entregas/evidencias-0.2.3/playtest/pt2-dupla-antes/RELATORIO-PT2.md) · [PT3](../entregas/evidencias-0.2.3/playtest/pt3-experiencia/RELATORIO-PT3.md).

Nenhum dos três encontrou travamento, aventura sem fim, vazamento de mão ou plano, efeito duplicado, perda ou troca de dono de carta, nem divergência de determinismo.

## Corrigido nesta versão

### Remoto (servidor + app)

- **Rascunho do parceiro não invalida mais o seu envio.** Antes, qualquer rascunho, voto, confirmação ou leitura privada do parceiro incrementava a revisão global e tornava STALE o próximo comando: 18% dos rascunhos, 13% das confirmações e 18% das leituras. Agora o comando é aceito quando a etapa é a mesma e só o parceiro mudou algo desde então. Recibos novos ganharam `revision`, `contextAfter` e `digest` opcionais; recibos antigos mantêm a regra estrita. Medição: **0 STALE** em 24 mil rascunhos e **0** mensagens "Revise seu plano" (eram 510).
- **Continuar/Repetir tocado pelos dois** não gera mais "Revise seu plano". O servidor responde sucesso quando a transição já ocorreu, e o cliente apenas sincroniza.
- **Uma sala corrompida ou de regras antigas não derruba o servidor.** JSON ilegível vai para `.json.invalid`; a sala com outras regras fica intacta no disco. As duas respondem **410** com mensagem clara, e as demais salas seguem carregando.
- **Descarte obrigatório** sem efeitos públicos não exige mais a leitura dos dois. Quando há efeitos, o resumo informa quem descartou.
- **Polling mais leve.** A resposta vem com gzip quando o cliente pede, como o `HttpURLConnection` do Android já faz: de ~79 KB para ~7 KB por consulta. A reprodução não é reenviada a quem já leu e espera o parceiro. Um rascunho igual ao salvo não regrava a sala. O arquivo de sala caiu de 712 KB para 456 KB no máximo.
- **Erros definitivos param o reenvio.** Sala cheia responde 409 CAPACITY, e não mais 503 em loop. Exceção inesperada responde 500 INTERNAL. Rede, 429 e 503 continuam com reenvio automático.
- **Validação do plano igual à offline.** O servidor usa a validação do plano inteiro do motor. Também passa a limitar os sinais a dois, como no offline.

### Motor, prévia e reprodução (offline e remoto)

- **Ressonância Dupla** não aparece mais como −100 de Vida na reprodução quando o real é 50. Quando mata Kael, o resumo usa o dano real e só anuncia "Atordoar" se houve atordoamento.
- **O número do botão de alvo agora é igual à prévia e à resolução.** Antes divergia em 23% das jogadas com alvo, porque usava o estado do fim do plano. Agora é calculado no estado logo antes do slot. Resultado: 0 de 28 mil divergências.
- **Selo de fusão nos destinos de movimento** corrigido (232 → 0 erros). Uma ação nova que quebra uma ação própria já planejada é avisada na oferta, e o plano continua aceito: o motor resolve a falha com custo.
- **Ponte e Véu para parceiro Caído** não são mais oferecidos (GDD §10: o Caído não age e a mão é preservada). O arrastar do Véu oferecia Rhen Caído. Planos antigos em saves falham com custo, sem crash e sem trocar o dono da carta.
- **Validação endurecida.** Recusa Elo com Rhen Caído ou sem alvo elegível, a mesma carta jogada duas vezes, movimento pago de carta que já saiu da mão e descarte obrigatório de herói não pendente.
- **Resumo de contribuição** passa a contar o Atordoar do Rhen, e não só o Congelar da Ilsa.
- **Números no catálogo central.** As intenções de Kael (dano, guarda e fases), a Brasa e os textos da Fogueira e dos resumos agora saem do `RulesetCatalogue`. Os digests de estado de 200 aventuras são idênticos byte a byte antes e depois ([antes](../entregas/evidencias-0.2.3/playtest/depois/digests-1-200-antes.txt) · [depois da migração](../entregas/evidencias-0.2.3/playtest/depois/digests-1-200-apos-migracao-catalogo.txt)).
- **Avisos com informação pública.** O alvo do Elo pode se fundir antes pelo movimento grátis do parceiro, e um sinal de Ponte do parceiro com a sua Ponte na borda pode tirar sua pilha. Os avisos aparecem no diálogo da carta, na revisão do plano e no arrastar. Não leem o plano secreto do parceiro.
- O voto do Portão é zerado ao iniciar Kael.

## Regressão depois do refino

- **Remoto, 300 aventuras** (`PT_SEEDS=30 PT_HTTP_SEEDS=3`): 0 travamentos, 0 vazamentos em 10.843 checagens, 0 divergências e 0 efeitos duplos. Os 465 reenvios de ID com outro conteúdo deram CONFLICT, e o determinismo bateu em 6/6. Das 158 mil opções exibidas como legais, **nenhuma foi recusada**.
  - *Correção em 27/10/2026:* o [resumo arquivado](../entregas/evidencias-0.2.3/playtest/depois/remoto-summary-300.txt) é de uma corrida de 30 aventuras, apesar do nome. A campanha de 300 aventuras do código 0.2.3 foi refeita na remedição da 0.2.4 e confirmou a mesma ordem de grandeza: 255 vitórias, 0 travamentos, 0 vazamentos em 10.856 checagens e 0 de 161.687 opções recusadas. [Resumo de 300](../entregas/evidencias-0.2.4/playtest/remoto/baseline-023-300/summary.txt).
- **Dupla local, 400 aventuras novas** (seeds 401–800): 0 violações de invariante. [Resumo](../entregas/evidencias-0.2.3/playtest/depois/summary-401-400.md).
- **Suítes JVM (build final):** motor **133**, servidor **38** e app **116** testes, 0 falhas. O build e o lint saíram sem erros, com os 12 avisos já existentes.

As campanhas longas são opcionais. A suíte normal roda 3 seeds remotas e 25 da dupla. Para a campanha completa:

```bash
PT_SEEDS=30 PT_HTTP_SEEDS=3 ./gradlew --offline :server:test --tests '*PlaytestCampaignTest*' --rerun
```

```bash
PT2_SEEDS=400 PT2_SEED_START=401 ./gradlew --offline :core:test --tests '*DuoPlaytestHarnessTest*' --rerun
```

## Compatibilidade

A primeira montagem do servidor 0.2.3 quebrava os apps 0.2.2: o motor ganhou campos novos de prévia e assistência, e o cliente antigo recusa chaves desconhecidas. Isso foi encontrado na verificação, antes da entrega: **698 de 810** visões geradas pelo servidor novo falhavam ao decodificar com as classes 0.2.2. A correção funciona assim:

- O app 0.2.3 envia `X-Ressonancia-View: 3` e recebe a visão completa.
- Sem esse header, o servidor recorta a visão para o formato 0.2.2. As chaves que não existem nesse formato são removidas e os dois valores de falha novos são trocados por equivalentes antigos. Nada é acrescentado.
- O formato 0.2.2 foi gerado a partir das classes antigas e congelado em `server/src/main/resources/compat/wire-schema-0.2.2.json`.
- Um teste de guarda falha se uma visão ganhar um campo sem default, um campo fora da lista revisada ou um valor de enum sem equivalente.
- Medição: as **810 de 810** visões recortadas decodificam com as classes 0.2.2. No sentido inverso, **810 de 810** visões do servidor antigo decodificam com as classes novas.
- O app 0.2.3 também passa a ignorar chaves desconhecidas ao ler respostas (`RemoteProtocol.clientJson`). O servidor continua estrito ao ler comandos e salas.

Combinações:

- **App 0.2.3 + servidor 0.2.1:** funciona. As melhorias de STALE, gzip, descarte e salas inválidas dependem do **servidor 0.2.3**.
- **App 0.2.2 + servidor 0.2.3:** a visão chega no formato antigo e foi verificada na JVM, não em aparelho. Num 500, o app 0.2.2 ainda reenvia com intervalo crescente; num 409 de sala cheia, mostra a mensagem.
- **Salas:** o servidor 0.2.3 lê as salas e os recibos gravados pelo 0.2.1 (testado). O inverso não funciona: depois de usar o 0.2.3, um servidor 0.2.1 não abre as salas regravadas.

Recomendação: atualize os **dois apps e o servidor**.

## Não feito — decisão pendente de balanceamento (PT3)

O PT3 mediu que, em `5.0-T.1`, **nenhum par de perfis competentes perde**: 0 derrotas, inclusive novato+novato e com 20% de erro aleatório. Kael tira só 4–28% da Vida da dupla. Também mediu que **cooperar não deixa a dupla mais rápida**: o par cooperativo vence Kael no mesmo tempo que o egoísta (+0,01 turno) e perde 14,6 de Vida a mais. O encontro dura 2 turnos (meta 3–4) e "Preparar a Ponte" domina "Descansar".

Pacote experimental medido só no harness (`EXP_pacoteA`): lobos com 55 de Vida, Sentinela 70, inimigos comuns ×1,5, Kael ×1,5 e Ressonância 100.

| Medida | Resultado |
|---|---|
| Duração do encontro | 3 turnos |
| Vida perdida contra Kael | bot 27, cooperativo 38, novato 64 |
| Cooperativo contra egoísta | cooperativo 0,33 turno mais rápido |

Isso exigiria um novo ruleset (`5.0-T.2`) e nova aventura para saves e salas. Por isso ficou para decisão do autor.

Também ficaram de fora:
- reinício no meio da luta e "Recomeçar a aventura" no remoto (PT1-5);
- as mudanças de regra PT3-4b (Elo) e PT3-7 (Ponte que anula ação planejada do receptor);
- timeout de jogador AFK;
- GET condicional.

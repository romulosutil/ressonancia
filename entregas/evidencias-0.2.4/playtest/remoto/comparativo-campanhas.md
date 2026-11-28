| Métrica | 0.2.3 (T.1, servidor 0.2.3) | 0.2.4 T.2 (padrão) | 0.2.4 T.1 (app 0.2.3) |
|---|---|---|---|
| Jogos / tempo | 300 / 386 s | 300 / 376 s | 300 / 218 s |
| Desfechos | {WIN=255, ABANDONED_RETRIES=45} | {WIN=245, ABANDONED_RETRIES=55} | {WIN=251, ABANDONED_RETRIES=49} |
| Comandos / turnos resolvidos / reinícios | 54262 / 6485 / 1671 | 51625 / 6228 / 1680 | 54593 / 6551 / 1700 |
| Derrotas (transições p/ DEFEAT) / por nó | 266 / {COMBATE_KAEL=285, ENCONTRO_ROTA=11} | 322 / {COMBATE_KAEL=276, ENCONTRO_ROTA=81} | 278 / {COMBATE_KAEL=289, ENCONTRO_ROTA=15} |
| RETRY comitados / RETRY dos dois (2º ok sem gravar) | 277 / 59 | 333 / 83 | 285 / 78 |
| ADVANCE comitados / ADVANCE dos dois | 529 / 84 | 525 / 74 | 530 / 80 |
| Heróis Caídos / CONFIRM com herói Caído | 543 / 228 | 659 / 315 | 561 / 248 |
| ACK de resultado de derrota (commits) | 538 | 643 | 563 |
| Travamentos (DEADLOCK/NONTERMINATING/EXCEPTION) | 0 | 0 | 0 |
| Divergências entre visões | 0 | 0 | 0 |
| Vazamentos (não-interferência / estrutura) | 0 em 10856 checagens; autoteste 490 | 0 em 10751 checagens; autoteste 503 | 0 em 10972 checagens; autoteste 490 |
| Conservação de cartas | 0 | 0 | 0 |
| Efeitos duplos (replay/histórico/revisão) | 0 | 0 | 0 |
| Reenvios idempotentes após commit | 957 | 982 | 993 |
| Mesmo ID, outro conteúdo → CONFLICT | 502/502 | 485/485 | 484/484 |
| CONFLICT/4xx inesperado em fluxo legal ou reenvio | 0 | 0 | 0 |
| STALE recebidos (todos os tipos) | 0 | 0 | 0 |
| Determinismo (pares iguais) | 6/6 | 6/6 | 6/6 |
| Opções exibidas legais recusadas | 0 de 161687 | 0 de 147208 | 0 de 162658 |
| Opções exibidas indisponíveis aceitas (PT1-9) | 986 de 5743 | 1050 de 4954 | 886 de 5619 |
| Visão máx. (B) / sala máx. e média (B) / recibos máx. | 146682 / 446193 e 140346 / 798 | 147595 / 363759 e 135665 / 623 | 148753 / 451364 e 141330 / 774 |
| GET de visão / 503 do crash injetado | 79405 / 767 (crashes 778) | 79134 / 713 (crashes 727) | 80581 / 736 (crashes 749) |
| Salas por ruleset | 5.0-T.1=312 | 5.0-T.2=312 | 5.0-T.1=312 |

Classes de anomalia por execução:
- 0.2.3 (T.1, servidor 0.2.3): [366] SHOWN_ILLEGAL_ACCEPTED BRIDGE (UI: Esta carta já está agendada na faixa do plano.); [7] SHOWN_ILLEGAL_ACCEPTED PAID_MOVE (UI: Não há outra posição na mão para mover.); [189] SHOWN_ILLEGAL_ACCEPTED PLAY ELO_INSPIRACAO (UI: Esta carta já está agendada na faixa do pl; [10] SHOWN_ILLEGAL_ACCEPTED PLAY ELO_INSPIRACAO (UI: Nenhum inimigo ativo.); [30] SHOWN_ILLEGAL_ACCEPTED PLAY IMPACTO_ALVORECER (UI: Esta carta já está agendada na faixa do; [16] SHOWN_ILLEGAL_ACCEPTED PLAY IMPACTO_ALVORECER (UI: Nenhum inimigo ativo.); [23] SHOWN_ILLEGAL_ACCEPTED PLAY INVESTIDA_RUBRA (UI: Esta carta já está agendada na faixa do p; [20] SHOWN_ILLEGAL_ACCEPTED PLAY INVESTIDA_RUBRA (UI: Nenhum inimigo ativo.); [167] SHOWN_ILLEGAL_ACCEPTED PLAY PONTE_FLAMEJANTE (UI: Esta carta já está agendada na faixa do ; [37] SHOWN_ILLEGAL_ACCEPTED PLAY PONTE_FLAMEJANTE (UI: Nenhum inimigo ativo.); [5] SHOWN_ILLEGAL_ACCEPTED PLAY POSTURA_LEAO (UI: Esta carta já está agendada na faixa do plan; [21] SHOWN_ILLEGAL_ACCEPTED PLAY POSTURA_LEAO (UI: Nenhum inimigo ativo.); [28] SHOWN_ILLEGAL_ACCEPTED PLAY PRISAO_CRISTAL (UI: Esta carta já está agendada na faixa do pl; [12] SHOWN_ILLEGAL_ACCEPTED PLAY PRISAO_CRISTAL (UI: Nenhum inimigo ativo.); [34] SHOWN_ILLEGAL_ACCEPTED PLAY VEU_ESPELHADO (UI: Esta carta já está agendada na faixa do pla; [21] SHOWN_ILLEGAL_ACCEPTED PLAY VEU_ESPELHADO (UI: Nenhum inimigo ativo.)
- 0.2.4 T.2 (padrão): [357] SHOWN_ILLEGAL_ACCEPTED BRIDGE (UI: Esta carta já está agendada na faixa do plano.); [3] SHOWN_ILLEGAL_ACCEPTED PAID_MOVE (UI: Não há outra posição na mão para mover.); [163] SHOWN_ILLEGAL_ACCEPTED PLAY ELO_INSPIRACAO (UI: Esta carta já está agendada na faixa do pl; [7] SHOWN_ILLEGAL_ACCEPTED PLAY ELO_INSPIRACAO (UI: Nenhum inimigo ativo.); [47] SHOWN_ILLEGAL_ACCEPTED PLAY IMPACTO_ALVORECER (UI: Esta carta já está agendada na faixa do; [34] SHOWN_ILLEGAL_ACCEPTED PLAY IMPACTO_ALVORECER (UI: Nenhum inimigo ativo.); [38] SHOWN_ILLEGAL_ACCEPTED PLAY INVESTIDA_RUBRA (UI: Esta carta já está agendada na faixa do p; [38] SHOWN_ILLEGAL_ACCEPTED PLAY INVESTIDA_RUBRA (UI: Nenhum inimigo ativo.); [198] SHOWN_ILLEGAL_ACCEPTED PLAY PONTE_FLAMEJANTE (UI: Esta carta já está agendada na faixa do ; [42] SHOWN_ILLEGAL_ACCEPTED PLAY PONTE_FLAMEJANTE (UI: Nenhum inimigo ativo.); [10] SHOWN_ILLEGAL_ACCEPTED PLAY POSTURA_LEAO (UI: Esta carta já está agendada na faixa do plan; [33] SHOWN_ILLEGAL_ACCEPTED PLAY POSTURA_LEAO (UI: Nenhum inimigo ativo.); [37] SHOWN_ILLEGAL_ACCEPTED PLAY PRISAO_CRISTAL (UI: Esta carta já está agendada na faixa do pl; [8] SHOWN_ILLEGAL_ACCEPTED PLAY PRISAO_CRISTAL (UI: Nenhum inimigo ativo.); [24] SHOWN_ILLEGAL_ACCEPTED PLAY VEU_ESPELHADO (UI: Esta carta já está agendada na faixa do pla; [11] SHOWN_ILLEGAL_ACCEPTED PLAY VEU_ESPELHADO (UI: Nenhum inimigo ativo.)
- 0.2.4 T.1 (app 0.2.3): [349] SHOWN_ILLEGAL_ACCEPTED BRIDGE (UI: Esta carta já está agendada na faixa do plano.); [7] SHOWN_ILLEGAL_ACCEPTED PAID_MOVE (UI: Não há outra posição na mão para mover.); [161] SHOWN_ILLEGAL_ACCEPTED PLAY ELO_INSPIRACAO (UI: Esta carta já está agendada na faixa do pl; [31] SHOWN_ILLEGAL_ACCEPTED PLAY IMPACTO_ALVORECER (UI: Esta carta já está agendada na faixa do; [15] SHOWN_ILLEGAL_ACCEPTED PLAY IMPACTO_ALVORECER (UI: Nenhum inimigo ativo.); [20] SHOWN_ILLEGAL_ACCEPTED PLAY INVESTIDA_RUBRA (UI: Esta carta já está agendada na faixa do p; [17] SHOWN_ILLEGAL_ACCEPTED PLAY INVESTIDA_RUBRA (UI: Nenhum inimigo ativo.); [159] SHOWN_ILLEGAL_ACCEPTED PLAY PONTE_FLAMEJANTE (UI: Esta carta já está agendada na faixa do ; [27] SHOWN_ILLEGAL_ACCEPTED PLAY PONTE_FLAMEJANTE (UI: Nenhum inimigo ativo.); [5] SHOWN_ILLEGAL_ACCEPTED PLAY POSTURA_LEAO (UI: Esta carta já está agendada na faixa do plan; [19] SHOWN_ILLEGAL_ACCEPTED PLAY POSTURA_LEAO (UI: Nenhum inimigo ativo.); [28] SHOWN_ILLEGAL_ACCEPTED PLAY PRISAO_CRISTAL (UI: Esta carta já está agendada na faixa do pl; [5] SHOWN_ILLEGAL_ACCEPTED PLAY PRISAO_CRISTAL (UI: Nenhum inimigo ativo.); [35] SHOWN_ILLEGAL_ACCEPTED PLAY VEU_ESPELHADO (UI: Esta carta já está agendada na faixa do pla; [8] SHOWN_ILLEGAL_ACCEPTED PLAY VEU_ESPELHADO (UI: Nenhum inimigo ativo.)

Referência pedida (remoto-summary-300.txt): 'PT1 playtest: 30 jogos em 53s' -> contém 30 jogos, não 300.

Equivalência jogo a jogo 0.2.3 x 0.2.4-T.1 (300 jogos pareados): outcome 280/300, routeChosen 297/300, campfire 271/300, combats 213/300, turns 216/300, attempts 278/300, commands 188/300, ticks 185/300, receipts 191/300
Jogos sem concorrência idênticos em todos os campos: 176/250
  diferença: (('1001', 'GREEDY', 'RANDOM', 'ILSA'), {'combats': ('ENCONTRO_ROTA:V3|COMBATE_KAEL:V10', 'ENCONTRO_ROTA:V3|COMBATE_KAEL:V11'), 'turns': ('13', '14'), 'commands': ('151', '153'), 'ticks': ('228', '231'), 'receipts': ('141', '144')})
  diferença: (('1001', 'RANDOM', 'PASSER', 'RHEN'), {'outcome': ('WIN', 'ABANDONED_RETRIES'), 'combats': ('ENCONTRO_ROTA:V6|COMBATE_KAEL:D15|COMBATE_KAEL:D13|COMBATE_KAEL:D15|COMBATE_KAEL:D14|COMBATE_KAEL:D13|COMBATE_KAEL:V13', 'ENCONTRO_ROTA:V5|COMBATE_KAEL:D13|COMBATE_KAEL:D15|COMBATE_KAEL:D15|COMBATE_KAEL:D17|COMBATE_KAEL:D14|COMBATE_KAEL:D17'), 'turns': ('89', '96'), 'attempts': ('6', '7'), 'commands': ('560', '589'), 'ticks': ('1104', '1087'), 'receipts': ('555', '587')})
  diferença: (('1002', 'GREEDY', 'RANDOM', 'ILSA'), {'campfire': ('DESCANSAR', 'PREPARAR_PONTE'), 'combats': ('ENCONTRO_ROTA:V3|COMBATE_KAEL:V10', 'ENCONTRO_ROTA:V2|COMBATE_KAEL:V9'), 'turns': ('13', '11'), 'commands': ('133', '131'), 'ticks': ('207', '208'), 'receipts': ('133', '131')})
  diferença: (('1002', 'RANDOM', 'PASSER', 'RHEN'), {'outcome': ('WIN', 'ABANDONED_RETRIES'), 'combats': ('ENCONTRO_ROTA:V6|COMBATE_KAEL:D12|COMBATE_KAEL:V14', 'ENCONTRO_ROTA:V4|COMBATE_KAEL:D14|COMBATE_KAEL:D15|COMBATE_KAEL:D12|COMBATE_KAEL:D15|COMBATE_KAEL:D14|COMBATE_KAEL:D14'), 'turns': ('32', '88'), 'attempts': ('2', '7'), 'commands': ('238', '590'), 'ticks': ('395', '1072'), 'receipts': ('224', '555')})
  diferença: (('1002', 'RANDOM', 'RANDOM', 'RHEN'), {'combats': ('ENCONTRO_ROTA:D10|ENCONTRO_ROTA:D10|ENCONTRO_ROTA:V9|COMBATE_KAEL:D12|COMBATE_KAEL:D12|COMBATE_KAEL:D11|COMBATE_KAEL:D12', 'ENCONTRO_ROTA:V9|COMBATE_KAEL:D12|COMBATE_KAEL:D13|COMBATE_KAEL:D12|COMBATE_KAEL:D10|COMBATE_KAEL:D11|COMBATE_KAEL:D12'), 'turns': ('76', '79'), 'commands': ('700', '711'), 'ticks': ('1172', '1205'), 'receipts': ('652', '663')})

T.2 x 0.2.3 por par (vitórias, derrotas em combate, turnos médios):
  BOT/BOT: 0.2.3 W=30/30 D=0 t=7.5 | T.2 W=30/30 D=0 t=7.8
  BOT/GREEDY: 0.2.3 W=30/30 D=0 t=7.8 | T.2 W=30/30 D=0 t=8.6
  BOT/SLOW: 0.2.3 W=30/30 D=0 t=7.5 | T.2 W=30/30 D=0 t=8.0
  GREEDY/BOT: 0.2.3 W=30/30 D=0 t=7.7 | T.2 W=30/30 D=0 t=8.0
  GREEDY/RANDOM: 0.2.3 W=30/30 D=0 t=11.9 | T.2 W=30/30 D=12 t=15.9
  PASSER/SPAMMER: 0.2.3 W=30/30 D=0 t=10.7 | T.2 W=30/30 D=0 t=11.2
  RANDOM/PASSER: 0.2.3 W=15/30 D=116 t=65.1 | T.2 W=5/30 D=165 t=70.6
  RANDOM/RANDOM: 0.2.3 W=0/30 D=180 t=82.7 | T.2 W=0/30 D=180 t=61.1
  SLOW/BOT: 0.2.3 W=30/30 D=0 t=7.6 | T.2 W=30/30 D=0 t=8.0
  SPAMMER/GREEDY: 0.2.3 W=30/30 D=0 t=7.8 | T.2 W=30/30 D=0 t=8.5

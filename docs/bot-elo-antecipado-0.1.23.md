# Elo antecipado e Ponte sem sinal — APK 0.1.23

23/10/2026. Política `bridge-6-elo-antecipado`. Integra o candidato `RECEIVE_AND_ELO` do [estudo das 24 promoções restantes](estudo-promocoes-restantes-0.1.22.md). Regras `5.0-T.1`, conteúdo `0.2.0`, schema 1 e UI preservados.

## Comportamento integrado

Quando Ilsa começa com Ponte elegível na borda e Rhen tem Ponte pública elegível, o bot considera possível envio mesmo sem ping. Após uma janela paga de Rhen, evita promover Pontes nessas condições. Mantém a exceção anterior da primeira janela com U de Rhen pronto. A previsão apenas filtra alvos; não cria carta recebida, não garante envio e não altera a resolução. Sem alvo, mantém a alternativa legal e a conservação de Elo já existentes.

Na primeira ação, antes de um Supremo individual que Ilsa já usaria por expiração ou inimigo principal com até 20% de Vida, tenta antecipar Elo Prata/Ouro com alvos. Só faz isso se Rhen não tem U pronto nem sinal de U. O Supremo individual segue pela prioridade normal na próxima ação, se o combate continuar; um Supremo publicamente coordenado conserva prioridade.

O dado da borda inicial é capturado no estado próprio, antes do movimento gratuito e das reservas simuladas. As condições usam informação pública do parceiro e inimigos. A simulação apaga os planos secretos e chama o motor compartilhado para as próprias ações. Não consulta comandos, habilidades ocultas, ordem do monte ou RNG futuro do parceiro. Não há retarget automático ou supressão de falha.

## Comparação da produção

O probe compara a 0.1.22 congelada com `BotPlanner` de produção, confere igualdade dos comandos com o candidato estudado em cada planejamento (ignorando apenas a versão da política) e verifica que Rhen conserva os mesmos comandos da política anterior em cada estado. A política experimental e sua avaliação permaneceram com hashes iguais aos congelados antes da confirmação do estudo.

| Amostra / política | Aventuras vencidas | Válidas | Inválidas | Usadas no turno | Vida perdida | Combates com Ressonância |
|---|---:|---:|---:|---:|---:|---:|
| Exploração / 0.1.22 | 264/264 | 544 | 38 | 200 | 4524 | 178 |
| Exploração / 0.1.23 | 264/264 | 554 | 16 | 200 | 4444 | 174 |
| Amostra das 24 / 0.1.22 | 256/256 | 534 | 24 | 252 | 4140 | 178 |
| Amostra das 24 / 0.1.23 | 256/256 | 548 | 8 | 258 | 4094 | 182 |
| Reservada no estudo / 0.1.22 | 512/512 | 1012 | 68 | 438 | 8052 | 354 |
| Reservada no estudo / 0.1.23 | 512/512 | 1014 | 40 | 436 | 8022 | 354 |

São 1.032 aventuras por política, todas vencidas. Seeds 1–32 e 20261019; 1001–1032; 2001–2064, respectivamente. Cada seed cruza duas rotas, duas fogueiras e sinal presente/ausente. A terceira amostra foi nova na investigação; nesta integração ela foi repetida, sem ser apresentada como uma segunda reserva inédita.

Zero ações falhas e zero falhas próprias de Ilsa no contrafactual sem comandos de Rhen. IDs físicos, quantidades e donos conferidos em cada turno das campanhas. Todas as métricas comuns são iguais às do candidato estudado. [CSV completo](../entregas/evidencias-0.1.23/comparacao/integration.csv) e [checagens](../entregas/evidencias-0.1.23/verificacao/checks.json).

Na reprodução dos 7.984 estados da política anterior, com os mesmos comandos de Rhen, **todos os IDs originalmente promovidos continuam promovidos**. Zero turnos com menos válidas. Válidas/ inválidas: exploração 544/38→544/16; amostra das 24, 534/24→538/8; reservada do estudo, 1012/68→1012/40. Isso é uma comparação de cada turno, separada das campanhas com estados divergentes.

As oito falhas restantes na amostra original são alvos removidos por Rhen antes de Elo. Não há garantia universal contra qualquer plano humano. A exploração tem quatro combates a menos com Ressonância; na amostra reservada do estudo, duas promoções a menos foram usadas no mesmo turno. O ganho em válidas não significa melhora de todas as medidas nem comprova equilíbrio/diversão humana.

## Integração e retomada

O app chama o planejador existente e grava a política nova nos novos planos e relatórios. O código de confirmação/recuperação do ViewModel permanece igual. Save T.1 da 0.1.20/0.1.21/0.1.22 continua compatível; a política nova atua nos próximos planejamentos. Não é necessário reiniciar a aventura.

Um plano já confirmado conserva comandos e versão anteriores, inclusive a ordem antiga U→Elo e eventual promoção inválida. Plano antigo sem versão conserva os comandos e usa `legacy-unknown` na telemetria. Resultado/reprodução já salvos não são recalculados.

Quatro testes novos do motor cobrem recebimento sem sinal e donos físicos, U individual por expiração/Vida baixa, coordenação por estado/sinal e invariância a segredos/determinismo/não mutação nas duas mudanças.

Três novos testes JVM do app e seus três equivalentes Android exercitam rascunho recarregado, falha de gravação sem mudar bytes/estado, retry, recebimento sem sinal, Elo→U, planos novos confirmados antes de existir resultado, recuperação de plano confirmado `bridge-5-elo-publico` com falha/retry e reprodução recarregada sem duplicar efeitos ou relatório. Os casos anteriores de política antiga/versão ausente também passaram.

São recriações do ViewModel/repositório sobre arquivos persistidos; não encerramento do processo no meio de cada fixture. Houve abertura fria real após encerrar o processo do app instalado, com save/relatório reais preservados. [Build, Android, assinatura e limites](../entregas/VALIDACAO-APK-0.1.23.md).

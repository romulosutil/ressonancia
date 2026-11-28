# Elo por janela pública — APK 0.1.24

23/10/2026. Política `bridge-7-elo-janela`, integração autorizada do candidato `SPARK_EARLY` do [estudo das oito promoções](estudo-oito-promocoes-0.1.23.md). Regras `5.0-T.1`, conteúdo `0.2.0`, schema 1 e UI preservados.

## O que mudou

A primeira janela anterior de Rhen com U pronto deixa de ser uma exceção automática ao risco público de Ponte. Quando Ilsa está com U inativo e abaixo do teto de Centelhas, a exceção exige coordenação pelo estado próprio de Ilsa, U já usado por ela, expiração do U de Rhen ou inimigo principal com até 20% de Vida. Com a capacidade de Centelha de Ilsa já cheia, mantém a exceção anterior. O teto vem do catálogo, sem mudar ganho, custo ou expiração.

O bot também considera um limite de fusão mais preciso para alvos extras de Elo: numa mão estabilizada, pilhas adjacentes, não inspiradas e abaixo de Ouro não podem ter a mesma habilidade, pois já teriam fundido. O maior total de estrelas de um subconjunto compatível incluindo o alvo é calculado a partir da **mão pública inicial**. Isso permite identificar oportunidades adicionais sem identificar nomes ocultos, interpretar nomes contidos nos IDs ou escolher qual movimento Rhen fará.

Essa flexibilização só vale antes de qualquer ação paga de Rhen, na primeira ação com Iniciativa de Ilsa. Os alvos anteriormente elegíveis mantêm prioridade. Cartas do mesmo tipo em trânsito conservam a restrição anterior. Depois de uma janela de Rhen, continua o limite conservador, porque rank permitido não garante que o alvo ainda esteja na mão.

`PublicPromotionAssessment` recebe dados públicos do parceiro e estado próprio de Ilsa. O planejador continua apagando os comandos secretos da simulação e executando as próprias ações pelo motor compartilhado. Não muda dano, custos, resolução ou telemetria de falha; não há retarget ou carta recebida fictícia.

## Igualdade com o candidato estudado

O probe compara `BotPlanner` de produção com a 0.1.23 congelada. Em cada planejamento de Ilsa, verifica igualdade dos comandos com o candidato congelado, ignorando apenas o metadado de política. Confere também que os comandos de Rhen continuam iguais aos da política anterior em cada estado. Os arquivos do candidato estudado conservam os hashes congelados antes das seeds de confirmação.

| Amostra / política | Vitórias | Válidas | Inválidas | Usadas no turno | Vida perdida | Combates com Ressonância |
|---|---:|---:|---:|---:|---:|---:|
| Exploração / 0.1.23 | 264/264 | 554 | 16 | 200 | 4444 | 174 |
| Exploração / 0.1.24 | 264/264 | 612 | 8 | 256 | 4518 | 170 |
| Original das oito / 0.1.23 | 256/256 | 548 | 8 | 258 | 4094 | 182 |
| Original das oito / 0.1.24 | 256/256 | 614 | 4 | 314 | 4012 | 178 |
| Reserva anterior / 0.1.23 | 512/512 | 1014 | 40 | 436 | 8022 | 354 |
| Reserva anterior / 0.1.24 | 512/512 | 1110 | 26 | 532 | 7712 | 356 |
| Confirmação do estudo / 0.1.23 | 1024/1024 | 2144 | 44 | 796 | 15996 | 716 |
| Confirmação do estudo / 0.1.24 | 1024/1024 | 2352 | 38 | 984 | 15948 | 710 |

São **2.056 aventuras por política**, todas vencidas. Seeds 1–32 e 20261019; 1001–1032; 2001–2064; 3001–3128. Cada seed cruza duas rotas, duas fogueiras e sinal presente/ausente. As últimas seeds foram novas no estudo anterior; esta integração as repete para conferir os comandos, sem apresentá-las como uma nova reserva inédita. Rhen mantém a mesma política; em campanhas com estados divergentes, seus comandos podem mudar. São simulações determinísticas, não partidas humanas independentes.

Zero ações falhas e zero falhas próprias de Ilsa no contrafactual sem comandos de Rhen. IDs físicos, quantidades e donos conferidos em cada turno. Todas as métricas comuns são iguais às do estudo. [CSV](../entregas/evidencias-0.1.24/comparacao/integration.csv) e [conferência](../entregas/evidencias-0.1.24/verificacao/integration-checks.json).

Na reprodução de **16.002 estados da política anterior com os mesmos comandos de Rhen**, todos os IDs originalmente promovidos continuam promovidos e nenhum turno tem menos válidas. Na amostra original, inválidas **8→6** e válidas **548→632** nesses mesmos estados. A queda **8→4** nas campanhas inclui a trajetória alterada pelas promoções anteriores, não é a mesma medida da reprodução. Nos demais estados fixos: exploração 16→16 inválidas, reserva anterior 40→30, confirmação do estudo 44→38.

## Custos e limites

Na exploração, a produção nova perde 74 de Vida adicionais e tem quatro combates a menos com Ressonância. A amostra original tem quatro Ressonâncias a menos; a confirmação do estudo, seis a menos. Na reprodução dos estados fixos, a perda de Vida aumenta em 90 na exploração e 148 na confirmação, apesar da queda de Vida perdida nas campanhas completas de confirmação. O ganho em promoções não demonstra melhora de todas as medidas ou equilíbrio/diversão humana.

As quatro inválidas da amostra original continuam sendo as duas Pontes fundidas e jogadas por Rhen antes de Elo, repetidas nas duas rotas da seed 1009. A telemetria conserva `PROMOTION_TARGET_NOT_IN_HAND`. [Ocorrências da integração](../entregas/evidencias-0.1.24/comparacao/integration-invalid.csv).

Não existe garantia de preservar toda oportunidade diante de qualquer plano secreto. Por exemplo, o bot pode conservar Elo pelo risco de envio mesmo se Rhen tiver escolhido U secretamente; o novo teste verifica que essa escolha secreta não altera a decisão. Os números de preservação de alvos acima se referem às amostras simuladas, não a uma garantia universal.

## Planos e retomada

Saves T.1 continuam compatíveis, sem necessidade de reiniciar a aventura. Código de confirmação/recuperação do ViewModel e repositório mantido. A política nova atua em novos planejamentos e acompanha o plano/relatório. Planos já confirmados da 0.1.23 ou anteriores conservam comandos e versão, inclusive promoções que falharão; sem versão, a recuperação usa `legacy-unknown`. Resultados/reproduções já salvos não são recalculados.

Seis novos testes do motor exercitam janela inicial, prioridade de alvos anteriores, capacidade/expiração/coordenação/Vida, limite de fusão contra movimentos e nomes ocultos variados, segredo/determinismo/não mutação e o comportamento concreto do teto de Centelhas. O caso positivo anterior da exceção de U foi atualizado para U expirando; o cenário não expirando passa a ter testes explícitos de risco/teto.

Três novos testes JVM e seus equivalentes Android verificam rascunho, falha de gravação e retry, promoção adicional, descarte/compra com conservação física, reprodução recarregada, par novo de planos confirmados ainda sem resultado e recuperação de plano confirmado `bridge-6-elo-antecipado` com falha/retry. Planos antigos/sem versão e as mudanças da 0.1.23 continuam cobertos pela suíte anterior.

As fixtures recriam ViewModel/repositório usando arquivos persistidos; não encerram o processo no meio de cada cenário. A abertura fria real e os hashes de dados do app instalado são registrados separadamente. [Build, assinatura, Android e escopos](../entregas/VALIDACAO-APK-0.1.24.md).

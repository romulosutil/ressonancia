# Investigação das 24 promoções inválidas da 0.1.22

23/10/2026. Referência: APK 0.1.22, política `bridge-5-elo-publico`, regras `5.0-T.1`, conteúdo `0.2.0`. Estudo em fontes de teste, sem alterar o bot entregue, regras, números, schema ou APK.

**Integração posterior autorizada:** o candidato foi incorporado na [0.1.23](bot-elo-antecipado-0.1.23.md), com comparação da produção e testes de retomada. Este documento e suas evidências preservam o estado da investigação anterior à integração.

## Resultado

Há um candidato que reduz as inválidas **24→8**, com válidas **534→548**, na amostra em que foram observadas as 24. Em 512 aventuras com seeds novas, inválidas **68→40**, válidas **1.012→1.014**. Todas as aventuras foram vencidas. Nos mesmos estados e comandos de Rhen, não houve turno com menos promoções válidas. A auditoria de IDs está descrita abaixo.

Isso sustenta uma melhoria empírica sem sacrificar a quantidade de promoções válidas nas amostras. Não prova ausência de perdas para qualquer jogador/plano possível. O candidato continua separado da produção.

## Diagnóstico das 24

Reprodução exata das 256 aventuras anteriores: seeds 1001–1032 × duas rotas × duas fogueiras × sinal de Ponte presente/ausente. Todas as 24 falhas foram **alvo ausente**, depois de uma ação de Rhen; nenhuma foi de rank, trânsito ou nome oculto.

| Alvo e situação antes do Elo | Quantidade | O que a resolução confirmou |
|---|---:|---|
| Ponte, sem sinal, Ilsa tinha Ponte na borda inicial | 10 | Rhen enviou a Ponte antes do Elo |
| Ponte, sem sinal, Ilsa tinha Guarda na borda | 4 | Rhen jogou a Ponte antes do Elo |
| Ponte, com sinal e Supremo de Rhen pronto | 2 | A exceção da primeira janela de U não se confirmou: Rhen enviou |
| Ataque, Elo na segunda ação depois de U individual de Ilsa | 6 | Rhen jogou o Ataque enquanto Ilsa usava U |
| Ataque, Elo na primeira ação, Iniciativa de Rhen | 2 | Rhen jogou o Ataque antes do Elo |

[Diagnóstico por promoção](../entregas/estudo-promocoes-restantes-0.1.22/diagnosis.csv). O avaliador identifica a causa nos eventos da resolução; esses comandos não são entrada da política candidata.

## Candidato congelado

Combinação `RECEIVE_AND_ELO`:

1. **Possibilidade pública de receber Ponte sem sinal.** Quando Ilsa já começa com Ponte elegível na borda e Rhen tem Ponte pública elegível, considerar risco de envio após uma janela paga de Rhen, mesmo sem ping. Evitar promover Pontes nessa situação, conservando a exceção já existente da primeira janela com U de Rhen pronto. Sem outro alvo, usar o fallback legal atual.
2. **Elo antes do U individual que Ilsa já usaria.** Na primeira ação, se Ilsa usaria U por expiração ou inimigo principal com até 20% de Vida, tentar primeiro Elo Prata/Ouro com alvos. Só aplicar quando Rhen não tem U pronto nem sinal de U. O U segue pela prioridade normal na próxima ação; se o combate terminar antes, as ações restantes deixam de ocorrer pelas regras existentes. U coordenado mantém prioridade.

Usa tipos/ranks/posições públicos, elegibilidade de Ponte, Iniciativa, sinais e U públicos, inimigos e estado próprio de Ilsa. Não usa ações secretas, nomes ocultos, ordem de compra ou futuro RNG. A simulação própria continua pelo motor compartilhado. A condição de recebimento é uma previsão, não uma transferência fictícia nem uma garantia de envio.

O candidato e os critérios foram [congelados antes das seeds novas](../entregas/estudo-promocoes-restantes-0.1.22/frozen-before-holdout.json). Nenhum ajuste de seleção foi feito após observar essa amostra. Os dois componentes isolados foram mantidos como comparação.

## Campanhas completas

| Amostra / política | Inválidas | Válidas | Promovidas e usadas no turno | Vida perdida | Combates com Ressonância |
|---|---:|---:|---:|---:|---:|
| Exploração, 264 aventuras / atual | 38 | 544 | 200 | 4524 | 178 |
| Exploração / candidato | 16 | 554 | 200 | 4444 | 174 |
| Anterior das 24, 256 aventuras / atual | 24 | 534 | 252 | 4140 | 178 |
| Anterior das 24 / candidato | 8 | 548 | 258 | 4094 | 182 |
| Seeds novas, 512 aventuras / atual | 68 | 1012 | 438 | 8052 | 354 |
| Seeds novas / candidato | 40 | 1014 | 436 | 8022 | 354 |

Vitórias: 264/264, 256/256 e 512/512 para cada política. Zero `ActionFailed`; zero falhas próprias de Ilsa na resolução contrafactual sem comandos de Rhen, incluindo promoções e ações em trânsito. Inválidas continuam registradas pelo motor, sem retarget ou supressão.

O ganho tem limites: na exploração há quatro combates a menos com Ressonância; nas seeds novas há duas promoções a menos usadas no próprio turno, apesar do aumento de válidas. Não seria correto afirmar que todas as medidas melhoraram.

Exploração: seeds 1–32 e 20261019. Amostra anterior: 1001–1032, já conhecida e usada para escolher alternativas; não é validação nova. Confirmação: 2001–2064, nunca usada na seleção deste candidato. Cada seed cruza as mesmas oito combinações de rota/fogueira/sinal. Rhen usa política congelada; em campanhas com estados divergentes, seus comandos podem mudar. São simulações determinísticas com entradas de bot, não amostras humanas independentes.

[Campanhas e reprodução da combinação](../entregas/estudo-promocoes-restantes-0.1.22/combined.csv) · [seeds novas](../entregas/estudo-promocoes-restantes-0.1.22/holdout.csv).

## Preservação das válidas nos mesmos turnos

Além das campanhas, cada política candidata foi executada nos estados da campanha atual, com os **mesmos comandos de Rhen**, sem encadear estados alterados. Isso evita esconder uma perda local em ganhos de outros turnos.

| Amostra | Turnos reproduzidos | Válidas atual→candidato | Inválidas atual→candidato | Turnos com menos válidas |
|---|---:|---:|---:|---:|
| Exploração | 2050 | 544→544 | 38→16 | 0 |
| Anterior das 24 | 1970 | 534→538 | 24→8 | 0 |
| Seeds novas | 3964 | 1012→1012 | 68→40 | 0 |

Uma segunda [auditoria por ID físico](../entregas/estudo-promocoes-restantes-0.1.22/audit.csv) confirmou que **todas as cartas originalmente promovidas continuaram promovidas** nos 7.984 turnos reproduzidos: zero IDs válidos substituídos/perdidos. Não se trata apenas de compensar uma carta perdida por outra no mesmo turno.

O campo `lostValidOnSameTurn` do CSV só mede essa reprodução (`fixedReplay=true`); zero nas linhas de campanha não demonstra preservação por turno. `failedEloActions` conta turnos com pelo menos um alvo inválido, inclusive Elo parcialmente bem-sucedido, não lançamentos inteiramente desperdiçados.

## O que ainda falha

Nas oito inválidas restantes da amostra original, quatro Pontes foram jogadas, duas Pontes foram enviadas e dois Ataques foram jogados por Rhen antes do Elo. Na exploração restam 16 Pontes jogadas; nas seeds novas, 22 Pontes jogadas, dez enviadas e oito Ataques jogados. Todos continuam sendo alvo ausente. [Causas por ocorrência](../entregas/estudo-promocoes-restantes-0.1.22/remaining-invalid.csv).

Não encontrei outra alternativa validada que elimine essas ocorrências preservando as válidas. Isso não demonstra que sejam irredutíveis. Evitar sistematicamente um tipo ou uma janela pode retirar oportunidades válidas; os testes de Postura e da exceção de U já mostram esse custo. Um mesmo estado público permite Rhen conservar ou consumir uma carta antes do Elo, portanto os dados públicos não determinam a sobrevivência de todo alvo. A regra e a telemetria de falha devem continuar funcionando quando a previsão não se confirmar.

## Alternativas avaliadas

Na amostra das 24, só o indício público de recebimento dá inválidas 24→14 e válidas 534→544; só antecipar Elo antes do U individual dá 24→18 e 534→538. Combinados, 24→8 e 534→548. Na exploração, a antecipação isolada de U não altera o resultado; nas seeds novas, o ganho de inválidas vem do indício de Ponte.

Preferir a última posição não reduz falhas. Preferir Postura perde válidas (544→536 na exploração, 534→530 na anterior), sem reduzir inválidas. Restringir a exceção pública de U perde válidas na exploração (544→540). Essas alternativas foram rejeitadas pelo requisito de não sacrificar válidas. Um limite de fusão mais preciso para Ouro acrescenta válidas, mas mantém 38/24 inválidas; não integra a recomendação. [Triagem](../entregas/estudo-promocoes-restantes-0.1.22/screen.csv).

## Verificação e reprodução

Quatro novos testes JVM: antecipação mantém o U no cenário controlado; U coordenado mantém prioridade; limite de fusão de Bronze isolado para a alternativa estudada; invariância dos candidatos a comandos/nomes/monte/RNG ocultos e não mutação do estado. Suíte total: **90 testes do motor**, sem falhas/erros/skips. Não foram repetidos testes do app, emulador, instalação ou retomada: este estudo não integra a política no APK.

```powershell
.\android\gradlew.bat -p android :core:remainingPromotionStudy -PremainingPhase=diagnosis --offline --no-daemon --console=plain
.\android\gradlew.bat -p android :core:remainingPromotionStudy -PremainingPhase=combined :core:test --offline --no-daemon --console=plain
.\android\gradlew.bat -p android :core:remainingPromotionStudy -PremainingPhase=holdout --offline --no-daemon --console=plain
.\android\gradlew.bat -p android :core:remainingPromotionStudy -PremainingPhase=audit :core:test --offline --no-daemon --console=plain
```

Usar o JDK/SDK/cache offline em `.tooling`, conforme a entrega. Os comandos sobrescrevem somente os resultados do próprio estudo. [Log da combinação](../entregas/estudo-promocoes-restantes-0.1.22/combined-build.log), [log das seeds novas](../entregas/estudo-promocoes-restantes-0.1.22/holdout-build.log), [auditoria](../entregas/estudo-promocoes-restantes-0.1.22/audit-build.log).

Fontes: `FrozenBotPlannerV5.kt` preserva a referência; `RemainingPromotionPlanner.kt` e `RemainingPromotionPolicy.kt` contêm variantes; `RemainingPromotionEvaluation.kt` mede campanhas/reproduções; `RemainingPromotionAudit.kt` confere IDs e causas residuais; todos em `android/core/src/test/kotlin/br/com/ressonancia/core/`. A tarefa Gradle é opt-in e não compõe o APK.

Os hashes [anteriores](../entregas/estudo-promocoes-restantes-0.1.22/production-before.json) e [posteriores](../entregas/estudo-promocoes-restantes-0.1.22/production-after.json) conferem bot de produção, modelo, motor, catálogo e APK. A evidência anterior da entrega permanece separada. A redução deve ser revalidada na integração e na retomada se o candidato for incorporado futuramente.

# Coordenação de Ponte e Elo — 0.1.21

23/10/2026 · bot `bridge-4-coordenacao` · regras `5.0-T.1` · conteúdo `0.2.0`.

## Investigação

O [relatório recebido da 0.1.20](../entregas/evidencias-0.1.21/relatorio-recebido-0.1.20.json) registra uma ação `3:PLAY:ORIGIN_IN_TRANSIT` da Ilsa no T4 de Kael e três promoções inválidas nas duas lutas. O export contém agregados por turno, sem planos, IDs das ações ou motivos individuais das promoções. Portanto, não permite reconstruir exatamente esses quatro acontecimentos nem atribuir cada promoção a uma causa específica. A seed sozinha não reconstrói os comandos humanos.

A investigação do código e as reproduções controladas encontraram falhas evitáveis do planejador:

1. A reserva da Ponte dependia de ping. Sem sinal, o bot podia jogar uma Ponte que o parceiro enviava/fundia antes de sua ação. Uma Ponte também podia ficar exposta após a própria jogada anterior.
2. Elo consultava a mão pública inicial de Rhen, ignorando alterações já provocadas pelas próprias ações simuladas da Ilsa.
3. Controle opcional vinha antes da promoção, deixando Rhen gastar o alvo no primeiro marcador mesmo quando Ilsa tinha a Iniciativa.
4. A seleção de promoção ignorava fusões possíveis pelos tipos/ranks públicos antes do Elo. O ID físico continua presente, mas o rank pode se tornar incompatível ou a pilha pode herdar Em trânsito.

O quarto caso também apareceu na seed de aventura 18, vila/descanso, Kael T1, sem sinal: Rhen juntava suas Pontes no movimento grátis; Ilsa enviava a dela e depois tentava promover um membro da pilha que recebera Em trânsito. Na simulação própria, esse membro ainda estava separado de uma borda já Ouro. O teste reduzido cobre essa sequência sem depender de uma aventura aleatória.

## Correção

O planejador reserva conservadoramente a Ponte na borda quando já existe uma janela anterior do parceiro e a mão pública permite envio com fusão, independentemente do ping. Reavalia a borda em cada marcador, inclusive depois de suas próprias remoções. A reserva é representada apenas na cópia de planejamento: não cria cartas, dano ou efeitos no combate real. A primeira ação da Iniciativa ainda pode usar a Ponte antes da janela do parceiro.

Elo recebe a visão pública atualizada depois das ações próprias simuladas pelo executor do motor. Promoções Prata/Ouro ganham a primeira janela disponível, depois de Supremo coordenado/urgente e defesa contra queda, antes de controle/dano opcionais. Elo Bronze mantém a precedência anterior.

Alvos não Inspirados são tratados com cautela quando os tipos/ranks públicos permitem uma fusão que ultrapasse o rank promovível ou os junte à Ponte Em trânsito de um envio próprio. Tipos iguais podem esconder habilidades diferentes; o bot considera a possibilidade sem ler o nome oculto. Inspirada continua impedindo fusão. A estratégia pode reservar uma Ponte que não será enviada ou deixar de promover uma carta que permaneceria válida; é o custo de não consultar comandos secretos.

Nenhuma regra de resolução foi alterada. Ações confirmadas não são substituídas; alvo ausente continua falhando com custo. O bot não lê ações, movimentos, nomes de cartas, monte futuro ou RNG do parceiro para corrigir o plano. Efeitos continuam no executor compartilhado, preservando IDs/donos e determinismo. Os números do catálogo e a apresentação permanecem.

## Comparação reproduzível

264 aventuras por política: seeds 1–32 e 20261019, duas rotas, duas fogueiras, com/sem sinal público de Ponte de Rhen. Rhen é uma entrada substituta gerada por bot; Ilsa recebe a confirmação e os sinais públicos, como no solo. A política de ambos muda entre os grupos, portanto os totais medem a nova coordenação da dupla, sem isolar apenas uma heurística. Não são partidas humanas nem reexecução dos comandos do relatório recebido.

| Medida | bridge-3-impacto | bridge-4-coordenacao |
|---|---:|---:|
| Aventuras concluídas com vitória | 264/264 | 264/264 |
| Turnos totais, encontro + Kael | 2070 | 2048 |
| Envios de Ponte | 692 | 622 |
| Ações da Ilsa com origem Em trânsito | 96 | 0 |
| Ações de Rhen com origem Em trânsito | 32 | 0 |
| Promoções válidas | 456 | 542 |
| Promoções inválidas: rank incompatível | 388 | 0 |
| Promoções inválidas: Em trânsito | 0 | 0 |
| Promoções inválidas: alvo ausente | 178 | 110 |
| Total de promoções inválidas | 566 | 110 |

As reservas reduziram os envios; não se promete ganho em todas as seeds ou melhor diversão. As 110 falhas restantes só ocorreram com alterações da mão pelos comandos de Rhen. Para cada um dos 2048 turnos da nova amostra foi resolvida também uma cópia contrafactual sem movimento nem ações de Rhen: **zero promoções inválidas e zero ações falhas da Ilsa**. Isso verifica a coerência de suas próprias dependências, sem provar que toda falha por informação oculta seja inevitável para qualquer estratégia.

Os [exemplos de falha restante](../entregas/evidencias-0.1.21/verificacao/coordination-after-examples.txt) guardam estados/planos sintéticos. O bot continua sem poder garantir que um alvo público estará na mão após comandos secretos. Não foi implementado retarget durante a resolução.

[Antes](../entregas/evidencias-0.1.21/verificacao/coordination-before.txt) · [depois](../entregas/evidencias-0.1.21/verificacao/coordination-after.txt) · [probe](../android/core/src/test/kotlin/br/com/ressonancia/core/BotCoordinationProbe.kt) · [regressões](../android/core/src/test/kotlin/br/com/ressonancia/core/BotCoordinationTest.kt).

```powershell
.\android\gradlew.bat -p android :core:botCoordinationProbe --offline --no-daemon --console=plain
```

O probe grava os resultados atuais em `entregas/evidencias-0.1.21/verificacao/coordination-after.txt`. A medição anterior foi feita antes de editar o planejador e ficou preservada. A versão anterior do fonte está na cópia local `.work-backups/bot-0.1.21/BotPlanner-before.kt.txt`.

## Continuidade

App `0.1.21`, code 22, schema 1. Saves T.1 continuam compatíveis; perfil, relatório e resultados confirmados ficam preservados. A política nova vale para novos planejamentos. Planos antigos já confirmados não são reescritos. Para comparar uma aventura inteira pela mesma política, iniciar nova aventura depois de exportar o relatório anterior; isso não é exigido para continuar T.1. Saves B.3 e anteriores continuam com a mesma incompatibilidade da 0.1.20, preservados para exportação.

Compilação, instrumentação Android e limites estão no [registro da entrega](../entregas/VALIDACAO-APK-0.1.21.md).

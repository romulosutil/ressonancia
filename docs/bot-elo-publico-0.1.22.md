# Elo com sinais públicos — 0.1.22

23/10/2026 · bot `bridge-5-elo-publico` · regras `5.0-T.1` · conteúdo `0.2.0`.

## Implementação autorizada

O autor solicitou incorporar o candidato do [estudo anterior](estudo-promocoes-publicas-0.1.21.md), validar integração/retomada e entregar novo APK. A seleção de alvos agora evita promover Ponte quando Rhen sinaliza Ponte e já teve uma janela paga antes do Elo. Conserva a exceção de exatamente uma janela anterior com Supremo de Rhen publicamente pronto. A exceção estima uma oportunidade; não verifica se Rhen planejou ou usou U.

O predicado lê somente sinal, tipo público da carta, Iniciativa, marcador e estado público do Supremo. Não lê ações/movimento de Rhen, nomes ocultos, monte futuro, RNG ou texto de IDs para inferir habilidade. A mão pública continua atualizada depois das próprias ações simuladas de Ilsa. As proteções anteriores contra fusão de rank incompatível e trânsito permanecem.

Sem alvo para um Elo, o planejador conserva essa carta e continua a prioridade existente: outro Elo elegível, controle, Ponte, dano ou defesa conforme o estado; se não houver ação útil, passa. O ensaio anterior preservava o restante do plano e passava naquele marcador. A integração real foi medida novamente por isso. Cada novo comando segue os mesmos IDs físicos e as três posições de ação; não há substituição de ações depois de confirmar.

Motor de resolução e catálogo mantiveram seus SHA-256. Dano, Brasa, Centelhas, regras de U, decks, arte, escolhas e recompensas não foram alterados. [Hashes antes](../entregas/evidencias-0.1.22/verificacao/rules-before.json) e [depois](../entregas/evidencias-0.1.22/verificacao/rules-after.json).

## Comparação da integração

Três grupos: bot entregue na 0.1.21, candidato estudado que passa sem alvo, e planejador integrado. Rhen usa a mesma política anterior em todos os grupos. O probe também confere que o novo planejador de Rhen produz os mesmos comandos, ignorando apenas a nova identificação de política. Cada turno verifica a conservação de todos os IDs físicos/donos e uma cópia sem comandos de Rhen para detectar falhas previsíveis das próprias ações de Ilsa.

| Amostra / medida | 0.1.21 | Ensaio com passar | 0.1.22 integrado |
|---|---:|---:|---:|
| Exploração: vitórias | 264/264 | 264/264 | 264/264 |
| Promoções inválidas | 110 | 38 | 38 |
| Promoções válidas | 542 | 544 | 544 |
| Promovidas e jogadas no turno | 204 | 196 | 200 |
| Vida perdida pela dupla | 4612 | 4668 | 4524 |
| Envios de Ponte | 622 | 632 | 630 |
| Combates com Ressonância | 176 | 178 | 178 |
| Turnos totais | 2048 | 2046 | 2050 |
| Reservada: vitórias | 256/256 | 256/256 | 256/256 |
| Promoções inválidas | 100 | 24 | 24 |
| Promoções válidas | 542 | 538 | 534 |
| Promovidas e jogadas no turno | 262 | 250 | 252 |
| Vida perdida pela dupla | 4174 | 4328 | 4140 |
| Envios de Ponte | 612 | 618 | 622 |
| Combates com Ressonância | 176 | 176 | 178 |
| Turnos totais | 1978 | 1974 | 1970 |

Zero ações falhas, zero falhas próprias previsíveis de Ilsa e conservação de IDs/donos em todos os grupos. As falhas de promoção da integração foram somente alvo ausente (`PROMOTION_TARGET_NOT_IN_HAND`), não ocultadas ou redirecionadas.

A redução foi 65,5% na exploração e 76% na amostra reservada do estudo anterior. Esta última foi repetida para validar a integração, não é uma nova amostra desconhecida. Há custo: na reservada são oito promoções válidas e dez usos no mesmo turno a menos que na 0.1.21. Nessa simulação, o fallback reduziu a perda total de Vida em 34, aproximadamente 0,13 por aventura, e manteve todas as vitórias. Não demonstra melhor diversão, compreensão ou desempenho com humanos.

Exploração: seeds 1–32 e 20261019; reservada: 1001–1032. Duas rotas, duas fogueiras e sinal de Ponte presente/ausente, 520 aventuras por grupo, 1560 execuções no total. Comandos de Rhen são entradas substitutas de bot; combinações que compartilham uma seed não são observações humanas independentes.

[CSV](../entregas/evidencias-0.1.22/comparacao/integration.csv) · [probe](../android/core/src/test/kotlin/br/com/ressonancia/core/BotPromotionIntegrationProbe.kt). A política anterior está congelada em `FrozenBotPlannerV4`, somente nas fontes de teste. O estudo histórico passou a usar essa cópia para continuar reproduzível após a mudança do bot de produção.

## Retomada e identificação da política

`HeroTurnPlan` ganhou somente o campo opcional `botPolicyVersion`, sem efeito na resolução. Novos planos guardam `bridge-5-elo-publico`. Schema continua 1; planos antigos sem campo são decodificados com `null`.

Ao recuperar um turno com os dois planos já confirmados e ainda sem resultado salvo, o app executa exatamente os comandos persistidos. O relatório usa a versão gravada no plano. Para plano antigo sem essa informação, registra `legacy-unknown`; não atribui a política nova a uma decisão antiga. Resultados e relatórios já confirmados permanecem carregados, sem recalcular efeitos.

Saves T.1 continuam compatíveis. Não é obrigatório reiniciar a aventura; a correção atua nos próximos planejamentos. Um plano antigo confirmado pode conservar uma promoção que falhará, pois reescrevê-lo alteraria a decisão confirmada. Saves B.3 e anteriores continuam com a incompatibilidade já existente, preservados para exportação. Antes de começar outra aventura para medir uma política inteira, exportar o relatório anterior.

Seis regressões do motor verificam Prata/Ouro, alternativa legal, ausência de alternativa, outros tipos e Elo Bronze, primeira janela sem sinal/sem ação anterior, exceção de U, janela posterior, metadados e independência de comandos/nomes/monte/RNG secretos. Quatro testes JVM e os mesmos quatro casos no Android exercitam:

- rascunho recarregado, falha de gravação, nova tentativa e resultado salvo;
- retomada durante reprodução, confirmação repetida e conservação de carta/dono;
- promoção pela exceção de U, aplicada uma única vez;
- planos antigos confirmados, com política anterior ou sem versão, sem replanejamento;
- falha de escrita na recuperação, arquivo inalterado e recuperação posterior única.

São recriações de ViewModel/repositório e leituras de arquivos persistidos, não encerramento do processo no meio de cada cenário. Uma abertura fria real do app instalado foi conferida separadamente. [Escopos, build, testes e APK](../entregas/VALIDACAO-APK-0.1.22.md).

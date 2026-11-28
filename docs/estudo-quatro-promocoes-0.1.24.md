# Investigação das quatro promoções inválidas da 0.1.24

23/10/2026. Referência `bridge-7-elo-janela`, regras `5.0-T.1`, conteúdo `0.2.0`, schema 1. Estudo somente em fontes de teste. **Bot, regras e APK 0.1.24 mantidos.**

## Resultado

**Não foi encontrado um candidato que reduza as quatro falhas e preserve as promoções válidas.** Há alternativas que zeram as falhas e aumentam a soma de válidas em campanhas, mas retiram promoções válidas quando comparadas nos mesmos estados e com os mesmos comandos de Rhen. Essas alternativas foram rejeitadas.

Uma hipótese adicional, baseada no limite de um movimento grátis, preserva todos os alvos válidos nas quatro amostras conhecidas e cria mais promoções, mas mantém **4→4 inválidas** na amostra original. Portanto, também não resolve este pedido. Não foi integrada.

Não se demonstra que nenhuma melhoria futura possa funcionar. O resultado é a rejeição das hipóteses avaliadas, com um contraexemplo concreto à garantia universal de evitar essas falhas sem perder oportunidades válidas diante de qualquer plano humano.

## Diagnóstico exato

As quatro ocorrências são **dois alvos físicos em cada uma de duas aventuras**: seed 1009, rotas Vila/Rastros, fogueira Ponte, sem sinal, Kael no turno 4. Não são quatro situações independentes.

Rhen tem Iniciativa. Sua mão pública contém Postura Ouro, três Ataques Bronze (dois adjacentes) e duas Pontes Bronze separadas. Ilsa começa com Véu Ouro, Elo Prata/Bronze, duas Prisões Bronze e uma Ponte Bronze. Seu movimento funde Elo Ouro e Prisão Prata.

Na resolução, o movimento de Rhen funde um par de Ataques em Prata e as Pontes em Prata. Rhen joga a Ponte Prata na primeira ação, retirando seus dois IDs. Elo Ouro de Ilsa vem depois, ainda marcando ambos: **duas falhas `PROMOTION_TARGET_NOT_IN_HAND` por aventura**. Não há falha própria de trânsito ou rank nesses casos.

[CSV por promoção](../entregas/estudo-quatro-promocoes-0.1.24/diagnosis.csv) e [estado público/estado próprio/eventos resolvidos](../entregas/estudo-quatro-promocoes-0.1.24/failure-states.jsonl). O diagnóstico identifica causas nos eventos depois da resolução. O seletor não recebe os comandos secretos de Rhen.

## Hipóteses e perdas ocultadas pelas somas

Triagem inicial: 264 aventuras de exploração e 256 da amostra original por política, com reprodução separada dos mesmos estados/comandos de Rhen. Cada alternativa usa apenas tipos, ranks, posições, inspiração, trânsito, U e identidade física pública, além do estado próprio de Ilsa. IDs são identidades opacas; nomes dentro dos IDs não são interpretados.

| Hipótese na amostra original | Válidas em campanhas | Inválidas em campanhas | Válidas perdidas nos mesmos turnos | IDs válidos perdidos |
|---|---:|---:|---:|---:|
| Atual | 614 | 4 | 0 | 0 |
| Evitar todo par de Pontes Bronze após janela de Rhen | 600 | 0 | 26 | 26 |
| Evitar esse par só com U de Rhen inativo | 616 | 0 | 12 | 12 |
| Marcar só uma Ponte do par | 606 | 2 | 8 | 8 |
| Trocar o par por Ataques com limite público de rank | 626 | 2 | 2 | 4 |
| Acrescentar Ataques após os alvos anteriores | 622 | 4 | 0 | 0 |
| Acrescentar oportunidades tardias quando o plano anterior não promovia | 638 | 14 | 0 | 0 |
| Acrescentar oportunidade na primeira janela de U expirando | 614 | 4 | 0 | 0 |
| Não fazer movimento próprio quando o plano anterior marcaria o par | 606 | 2 | 14 | 14 |

O caso **614→616 válidas e 4→0 inválidas** seria uma conclusão enganosa se a preservação fosse avaliada apenas pela soma das campanhas. Nos mesmos turnos, ele retira 12 promoções válidas. Marcar só uma Ponte ou trocar alvos também retira oportunidades válidas. Os ganhos em outros turnos não são usados para compensar essas perdas.

[Triagem](../entregas/estudo-quatro-promocoes-0.1.24/screen.csv), [refino com substituição efetiva dos alvos](../entregas/estudo-quatro-promocoes-0.1.24/refine.csv) e [alvos perdidos](../entregas/estudo-quatro-promocoes-0.1.24/refine-lost-valid.jsonl). No CSV inicial, `LATE_ATTACK` é a versão que acrescenta alvos após os anteriores; `LATE_ATTACK_REPLACE`, no refino, efetivamente muda a preferência para Ataques.

## Bloqueio mais específico também falha nas reservas

Uma hipótese mais restrita evita o par apenas com U de Rhen inativo e quando os Ataques públicos não podem alcançar Ouro pelo limite de fusão já disponível. Ela passa na exploração e na amostra original, mas falha nas duas reservas anteriores:

| Amostra / política | Válidas em campanhas | Inválidas em campanhas | Válidas nos estados fixos | Perda nos mesmos turnos |
|---|---:|---:|---:|---:|
| Original, atual | 614 | 4 | 614 | 0 |
| Original, bloqueio específico | 618 | 0 | 614 | 0 |
| Reserva 2001–2064, atual | 1110 | 26 | 1110 | 0 |
| Reserva 2001–2064, bloqueio específico | 1118 | 10 | 1098 | 12 |
| Reserva 3001–3128, atual | 2352 | 38 | 2352 | 0 |
| Reserva 3001–3128, bloqueio específico | 2374 | 14 | 2340 | 12 |

**24 promoções válidas perdidas**, também 24 IDs válidos perdidos, nas duas reservas. São perdas de quantidade, não apenas troca de ID em uma fusão equivalente. O crescimento da soma nas campanhas novamente não satisfaz o requisito.

Todas as aventuras foram vencidas; zero ações falhas e zero falhas próprias de Ilsa no contrafactual sem comandos de Rhen. Isso não neutraliza as perdas de válidas. [Confirmação nas quatro amostras](../entregas/estudo-quatro-promocoes-0.1.24/confirm.csv) e [estados públicos/próprios com perda](../entregas/estudo-quatro-promocoes-0.1.24/confirm-lost-valid.jsonl).

## Limite de um movimento grátis

A última hipótese examina todas as ordens públicas alcançáveis com, no máximo, um movimento gratuito de uma pilha. Uma futura pilha fundida corresponde a um intervalo contíguo dessa ordem; fusões não eliminam o último bloqueio de uma habilidade diferente. Pares adjacentes na mão inicial estabilizada continuam incompatíveis entre si para uma fusão da mesma habilidade.

Esse limite pode ser mais preciso que permitir qualquer ordenação futura. Ele é usado somente antes da primeira ação paga de Rhen. A preferência preserva primeiro os alvos do critério antigo, depois os extras já aceitos pela 0.1.24 e, por último, os novos; assim não troca os alvos anteriores por um novo Ataque. Não lê nomes ou movimentos secretos e não altera regras ou dano.

| Amostra | Válidas atual→hipótese em campanhas | Inválidas atual→hipótese | Vida perdida atual→hipótese |
|---|---:|---:|---:|
| Exploração, 264 aventuras | 612→624 | 8→8 | 4518→4552 |
| Original, 256 aventuras | 614→638 | 4→4 | 4012→4084 |
| Reserva anterior, 512 aventuras | 1110→1138 | 26→26 | 7712→7818 |
| Confirmação anterior, 1024 aventuras | 2352→2386 | 38→38 | 15948→15990 |

Todas vencidas; zero ações falhas/falhas próprias. Nos **15.988 turnos da política atual reproduzidos**, nenhum alvo válido ou quantidade de válidas é perdido. Mesmo assim, as quatro falhas continuam nas mesmas Pontes da seed 1009. Mais promoções válidas não significam redução de inválidas; há ainda maior perda de Vida nas quatro amostras.

[Resultados](../entregas/estudo-quatro-promocoes-0.1.24/oneMove.csv) e [ocorrências restantes](../entregas/estudo-quatro-promocoes-0.1.24/oneMove-invalid.csv). Essa hipótese não é recomendada como solução das quatro falhas.

## Limite da informação pública

Um teste usa a mesma configuração pública de tipos/ranks/posições do padrão observado e dois planos legais de Rhen, com o mesmo sinal e confirmação:

- Rhen funde as Pontes e joga a pilha na primeira ação: as duas promoções falham por alvo ausente.
- Rhen joga a Postura Ouro sem mover a mão: ambas as Pontes permanecem separadas e as duas promoções são válidas.

O estado público e o plano escolhido por Ilsa são idênticos nas duas situações. O motor confirma duas inválidas/zero válidas em uma e zero inválidas/duas válidas na outra, sem ações ilegais. O bloqueio específico pula as duas promoções também no segundo caso, demonstrando uma oportunidade humana válida perdida.

Isso demonstra que a sobrevivência desses alvos não é determinada pelo estado público. Não prova que toda melhoria anterior na trajetória seja impossível, nem que as quatro falhas sejam irredutíveis em futuras heurísticas. Prova a limitação de garantir a eliminação direta desses alvos sem perder as oportunidades correspondentes diante de qualquer plano secreto.

## Método, testes e escopo

Referência congelada da política 0.1.24 e seu helper público. Rhen mantém essa mesma política em todos os grupos; em campanhas com estados alterados, seus comandos podem mudar. A reprodução usa os mesmos estados e os mesmos comandos de Rhen, sem encadear estados alterados, e mede quantidade e IDs de promoções válidas por turno. IDs físicos, quantidades e donos são conferidos a cada turno das campanhas.

Seeds conhecidas: 1–32 e 20261019; 1001–1032; 2001–2064; 3001–3128. Cada seed cruza duas rotas, duas fogueiras e sinal presente/ausente. As reservas anteriores foram repetidas e são conhecidas; não são novas reservas independentes. **Nenhum candidato passou nos critérios, portanto não foi feita uma validação em seeds novas.** São simulações de bots, sem comprovar comportamento humano ou equilíbrio.

Os campos `lostValidOnSameTurn` e `lostValidIds` só demonstram preservação nas linhas `fixedReplay=true`; zero nas linhas de campanha não é evidência de preservação por turno. `failedEloActions` conta turnos com qualquer alvo inválido, inclusive uma promoção parcialmente bem-sucedida.

**110 testes JVM do motor aprovados**, zero falhas/erros/skips. Cinco novos testes cobrem os planos secretos distintos com visão pública igual, a oportunidade perdida pelo bloqueio, independência dos comandos e não mutação, o limite de um movimento contra todos os movimentos da fixture pelo motor e a preferência dos alvos anteriores, além da proibição de extras após uma janela paga do parceiro. [Contagens](../entregas/estudo-quatro-promocoes-0.1.24/test-counts.json) e [novos testes](../entregas/estudo-quatro-promocoes-0.1.24/jvm-core/TEST-br.com.ressonancia.core.FourPromotionStudyTest.xml).

```powershell
.\android\gradlew.bat -p android :core:fourPromotionStudy --offline --no-daemon --console=plain
.\android\gradlew.bat -p android :core:fourPromotionStudy -PfourPhase=refine --offline --no-daemon --console=plain
.\android\gradlew.bat -p android :core:test :core:fourPromotionStudy -PfourPhase=confirm --offline --no-daemon --console=plain
.\android\gradlew.bat -p android :core:test :core:fourPromotionStudy -PfourPhase=oneMove --offline --no-daemon --console=plain
```

Usar JDK/SDK/cache offline em `.tooling`. A triagem inicial foi executada antes de acrescentar os refinamentos posteriores; uma nova execução de `screen` inclui também esses refinamentos. Os comandos sobrescrevem somente arquivos do próprio estudo. [Diagnóstico](../entregas/estudo-quatro-promocoes-0.1.24/diagnosis-build.log), [triagem](../entregas/estudo-quatro-promocoes-0.1.24/screen-build.log), [refino](../entregas/estudo-quatro-promocoes-0.1.24/refine-build.log), [reservas conhecidas](../entregas/estudo-quatro-promocoes-0.1.24/confirm-build.log), [um movimento/testes finais](../entregas/estudo-quatro-promocoes-0.1.24/oneMove-build.log).

Fontes de teste em `android/core/src/test/kotlin/br/com/ressonancia/core/`: `FrozenBotPlannerV7.kt`, `FrozenPublicPromotionAssessmentV7.kt`, `FourPromotionPlanner.kt`, `FourPromotionPolicy.kt`, `FourPromotionEvaluation.kt`, `FourPromotionStudy.kt` e `FourPromotionStudyTest.kt`. A tarefa Gradle é opt-in e não compõe o APK.

Hashes de bot/helper de produção, modelo, motor, catálogo e APK iguais [antes](../entregas/estudo-quatro-promocoes-0.1.24/production-before.json) e [depois](../entregas/estudo-quatro-promocoes-0.1.24/production-after.json). [Checagens finais](../entregas/estudo-quatro-promocoes-0.1.24/checks.json). Nenhum APK novo, instalação, teste de app/Android ou retomada foi executado nesta investigação.

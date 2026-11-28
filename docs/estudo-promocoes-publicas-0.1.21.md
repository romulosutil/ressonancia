# Reduzir as promoções inválidas usando informação pública

23/10/2026 · investigação T · produção e APK 0.1.21 preservados.

**Continuidade posterior:** o autor autorizou a [integração na 0.1.22](bot-elo-publico-0.1.22.md). Os resultados abaixo pertencem ao estudo original. Sua [fonte congelada](../entregas/estudo-promocoes-0.1.21/PromotionTargetStudy-frozen.kt.txt) preserva o SHA-256 registrado antes das seeds reservadas. A task histórica agora usa `FrozenBotPlannerV4`, em fontes de teste, para não substituir a comparação anterior pelo bot novo.

**É possível reduzir bastante as falhas, com uma troca mensurável.** O candidato mais equilibrado deste estudo usa o sinal público de Ponte e a janela de Supremo pronto: 110→38 falhas nas 264 aventuras originais e 100→24 em 256 aventuras com seeds reservadas. Na amostra reservada, promoções válidas ficaram em 542→538, com todas as aventuras vencidas; a dupla perdeu aproximadamente 0,6 Vida adicional por aventura. Isso recomenda um experimento de integração, sem demonstrar superioridade com jogadores humanos.

## O que eram as 110 falhas

A política de produção `bridge-4-coordenacao` foi reproduzida exatamente: 264 vitórias, 542 promoções válidas e 110 inválidas. Essas 110 são **alvos de promoção**, distribuídos por **82 usos de Elo afetados**, e não 110 ações distintas. Elo Ouro pode selecionar dois IDs que acabam saindo juntos numa pilha fundida.

- Todos os alvos eram Pontes Bronze e Rhen tinha a Iniciativa.
- 102 falhas ocorreram no Elo da ação 1; oito no Elo da ação 2.
- 82 alvos já tinham sido enviados por Rhen; 28 tinham sido jogados como ataque.
- 72 falhas aconteceram com sinal público de Ponte; 38 sem esse sinal.

[Diagnóstico agregado](../entregas/estudo-promocoes-0.1.21/diagnosis-summary.json) · [110 registros classificados](../entregas/estudo-promocoes-0.1.21/exploration-targeted-failures.csv) · [todos os alvos válidos/inválidos](../entregas/estudo-promocoes-0.1.21/exploration-targeted-promotions.csv).

O sinal não era aproveitado na escolha do alvo do Elo. Porém, frequentemente não havia outro alvo compatível: a proteção contra fusões da 0.1.21 já excluía Ataques/Posturas que poderiam atingir um rank incompatível. Por isso, apenas mudar a ordem dos alvos não resolveu essas falhas.

## Candidato recomendado

Antes de confirmar o plano:

1. Contar quantas ações pagas de Rhen acontecem antes do Elo, usando somente Iniciativa e marcador da ação.
2. Se houve uma janela anterior e Rhen sinaliza Ponte, evitar Pontes como alvo da promoção. Outros tipos continuam elegíveis pelas verificações atuais.
3. Preservar uma exceção: quando houve exatamente uma janela anterior e o Supremo de Rhen está publicamente pronto, manter a possibilidade de promover Ponte. A hipótese é que o Supremo ocupe essa primeira janela; é uma estimativa, não uma certeza sobre o comando secreto.
4. Sem alvo alternativo, conservar Elo e passar nesse marcador. O ensaio não cria ação extra nem troca um plano já confirmado. Promoções de outros tipos, sem sinal de Ponte, ou antes da primeira ação de Rhen seguem a seleção original.

O seletor experimental recebe apenas `PartnerPublicState`, rank do Elo, Iniciativa e marcador. Não recebe `HeroTurnPlan`, nome/habilidade oculta, monte ou RNG. IDs públicos são usados para identificar o alvo, sem analisar seu texto para inferir habilidade. A elegibilidade e o limite de alvos respeitam o catálogo; a resolução continua no motor existente.

**A redução inclui abstenção seletiva.** Não é uma reordenação que preserva todas as tentativas de promoção. Quando não há alternativa pública segura, a experiência conserva a carta. O restante do plano próprio é reaproveitado para isolar a mudança; um futuro fallback para preencher o marcador teria de ser testado separadamente.

## Resultados em aventuras completas

Rhen usa a mesma política de produção em todos os grupos. Só o alvo/abstenção do Elo de Ilsa muda. Regras `5.0-T.1`, conteúdo `0.2.0`, seeds, rotas, fogueiras, sinal e comandos possíveis são os mesmos. As trajetórias posteriores podem divergir legitimamente porque a carta foi preservada ou a promoção mudou de alvo.

| Medida | Original — 264 | Candidato — 264 | Original — 256 reservadas | Candidato — 256 reservadas |
|---|---:|---:|---:|---:|
| Aventuras vencidas | 264 | 264 | 256 | 256 |
| Promoções inválidas | 110 | 38 | 100 | 24 |
| Promoções válidas | 542 | 544 | 542 | 538 |
| Promovidas e jogadas no mesmo turno | 204 | 196 | 262 | 250 |
| Envios de Ponte | 622 | 632 | 612 | 618 |
| Combates com Ressonância | 176 | 178 | 176 | 176 |
| Turnos totais | 2048 | 2046 | 1978 | 1974 |
| Vida total perdida pela dupla | 4612 | 4668 | 4174 | 4328 |
| Ações falhas / falhas próprias previsíveis | 0 / 0 | 0 / 0 | 0 / 0 | 0 / 0 |

Falhas caíram **65,5%** na exploração e **76%** nas reservadas. Na segunda amostra, quatro promoções válidas a menos representam 0,74%; doze usos no mesmo turno a menos representam 4,58%. A perda adicional de Vida foi 154/256 ≈ 0,60 por aventura. A métrica de uso no mesmo turno não mede todo o valor de uma carta promovida que fica na mão para depois.

Também resolvi os **mesmos snapshots com os mesmos comandos de Rhen**, alterando somente a escolha pública de Ilsa. Nessa comparação, inválidas caíram igualmente para 38/24, mas válidas caíram 542→520 na exploração e 542→502 nas reservadas. Parte do custo é recuperada em turnos posteriores nas aventuras completas, ao preservar Elo e mudar a circulação. Portanto, os pequenos ganhos de duração ou promoções totais não devem ser atribuídos apenas à escolha imediata do alvo.

[Exploração do candidato](../entregas/estudo-promocoes-0.1.21/exploration-ultimate.csv) · [amostra reservada e replays fixos](../entregas/estudo-promocoes-0.1.21/reserved.csv).

## Alternativas e custos

| Estratégia | Inválidas — exploração | Válidas — exploração | Inválidas — reservadas | Válidas — reservadas |
|---|---:|---:|---:|---:|
| Produção atual | 110 | 542 | 100 | 542 |
| Evitar Ponte com sinal, sem exceção de U | 38 | 528 | 22 | 514 |
| **Sinal + primeira janela de U pronto** | **38** | **544** | **24** | **538** |
| Evitar toda Ponte após janela de Rhen | 0 | 504 | 4 | 460 |
| Evitar toda promoção após janela de Rhen | 0 | 458 | Não selecionada | Não selecionada |

O bloqueio apenas por sinal é mais simples; nas reservadas evitou duas falhas adicionais, mas perdeu 24 promoções válidas em relação ao candidato recomendado. Evitar toda Ponte tardia reduziu mais as falhas, com perda maior de suporte. Zerar falhas na exploração por bloqueios amplos não garantiu zero nas reservadas.

Quatro ordenações também foram ensaiadas: preferir a última posição, usar sinais só como prioridade, preferir Postura e combinar essas prioridades. Todas continuaram com 110 falhas na exploração. Favorecer Postura ainda reduziu as válidas de 542 para 534. Não seguiram para a amostra reservada.

[Ordenações e controle de abstenção ampla](../entregas/estudo-promocoes-0.1.21/exploration.csv) · [bloqueios específicos](../entregas/estudo-promocoes-0.1.21/exploration-targeted.csv).

## Limites e recomendação

Dois planos de Rhen podem ter exatamente a mesma mão pública, sinais e Iniciativa: em um ele passa; no outro, joga a única Ponte promovível antes de Ilsa. O seletor público precisa produzir a mesma decisão nos dois. Um teste controlado confirma que a promoção resolve no primeiro e falha no segundo, preservando o custo e a ausência de retarget previstos pelas regras. Há estados em que garantir zero falhas exigiria não tentar promover.

Recomendo integrar **Sinal + primeira janela de U pronto** como próximo experimento de bot, mantendo uma versão de política distinta. É uma troca melhor que bloquear toda promoção tardia nesta amostra. Antes de entregar em APK, revisar o preenchimento do marcador sem alvo, a integração com a simulação própria e a retomada; testar Rhen humano, inclusive sinais ausentes, contraditórios ou ignorados. O candidato não foi aplicado à produção nesta investigação.

As seeds reservadas não foram usadas para ajustar estas estratégias: 1001–1032, 256 aventuras por candidato. Exploração: 1–32 e 20261019, 264 aventuras por candidato. Cada seed passa por duas rotas, duas fogueiras e presença/ausência de sinal. Os resultados por rota/fogueira compartilham seeds e não são amostras humanas independentes. O [registro de congelamento](../entregas/estudo-promocoes-0.1.21/frozen-before-reserved.json) antecedeu a comparação reservada; a implementação do estudo não foi alterada depois dela.

Não há validação de diversão, compreensão, telefone físico ou generalização para todos os planos humanos. Não foram alteradas regras, números ou comandos confirmados.

## Reprodução e verificações

[Implementação do estudo](../android/core/src/test/kotlin/br/com/ressonancia/core/PromotionTargetStudy.kt) · [quatro testes do estudo](../android/core/src/test/kotlin/br/com/ressonancia/core/PromotionTargetStudyTest.kt).

```powershell
.\android\gradlew.bat -p android :core:promotionTargetStudy -PpromotionStudyPhase=exploration --offline --no-daemon --console=plain
.\android\gradlew.bat -p android :core:promotionTargetStudy -PpromotionStudyPhase=exploration-targeted --offline --no-daemon --console=plain
.\android\gradlew.bat -p android :core:promotionTargetStudy -PpromotionStudyPhase=exploration-ultimate --offline --no-daemon --console=plain
.\android\gradlew.bat -p android :core:promotionTargetStudy -PpromotionStudyPhase=reserved :core:test --offline --no-daemon --console=plain
```

Reutilizados JDK 21, Gradle 8.11.1 e dependências locais, em modo offline. **80 testes JVM do motor aprovados**, incluindo os quatro novos: determinismo/não mutação, invariância a planos/nomes/monte/RNG secretos, limites do bloqueio/exceção e contraexemplo de informação indistinguível. Cada turno das aventuras candidatas também foi resolvido sem comandos de Rhen para conferir dependências próprias: zero ações/promoções inválidas da Ilsa nesse contrafactual.

[Verificações](../entregas/estudo-promocoes-0.1.21/checks.json) · [log final](../entregas/estudo-promocoes-0.1.21/reserved-build.log) · [XML](../entregas/estudo-promocoes-0.1.21/jvm-core/TEST-br.com.ressonancia.core.PromotionTargetStudyTest.xml). A primeira rodada de diagnóstico falhou ao confundir o movimento de uma carta Elo com sua execução; o classificador passou a exigir `PLAY`. O log inicial está preservado; os CSVs citados vieram de rodadas aprovadas.

O estudo acrescenta somente fontes de teste e uma task opt-in. Hashes de `BotPlanner.kt`, `GameEngine.kt`, `RulesetCatalogue.kt` e do APK entregue são iguais [antes](../entregas/estudo-promocoes-0.1.21/production-hashes-before.json) e [depois](../entregas/estudo-promocoes-0.1.21/production-hashes-after.json). Não houve novo APK, instalação, teste Android nem partida humana nesta investigação. As verificações da entrega 0.1.21 continuam no seu registro original.

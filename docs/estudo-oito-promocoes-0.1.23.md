# Investigação das oito promoções inválidas da 0.1.23

23/10/2026. Referência `bridge-6-elo-antecipado`, regras `5.0-T.1`, conteúdo `0.2.0`, schema 1. Experimentos somente em fontes de teste. O bot de produção e o APK 0.1.23 permanecem inalterados.

**Integração posterior autorizada:** o candidato foi incorporado na [0.1.24](bot-elo-janela-0.1.24.md), com comparação dos comandos de produção e validação de retomada. Este documento preserva o estado da investigação anterior à integração.

## Resultado

Foi encontrado um candidato público, `SPARK_EARLY`, que reduz **8→4 inválidas**, com **548→614 válidas**, na amostra original. Em **1.024 aventuras com seeds novas**, inválidas **44→38**, válidas **2144→2352**. Todas foram vencidas. Nos **16.002 turnos reproduzidos com os mesmos comandos de Rhen**, nenhum alvo originalmente promovido perdeu sua promoção e nenhum turno teve menos válidas.

Isso atende ao requisito nas amostras e reproduções medidas. Não é uma garantia universal para qualquer plano humano, nem uma afirmação de que todas as métricas melhoraram. O candidato não foi integrado ao APK.

## As oito falhas atuais

Reprodução exata com a política 0.1.23 congelada: 256 aventuras, seeds 1001–1032, cruzando duas rotas, duas fogueiras e sinal de Ponte presente/ausente. As oito ocorrências representam três situações de seed, repetidas nas combinações; não são oito situações independentes.

| Situação pública | Quantidade | Resolução observada |
|---|---:|---|
| Rhen com Iniciativa, U pronto com duas janelas, Ilsa sem U e Ponte na borda, sinal de Ponte | 2 | Ponte enviada antes do Elo |
| Rhen com Iniciativa, duas Pontes Bronze separadas, três Ataques Bronze e Postura Ouro | 4 | Pontes fundidas e jogadas antes do Elo |
| Rhen com Iniciativa, dois Ataques Bronze adjacentes, Ilsa sem U | 2 | Um Ataque jogado antes do Elo Ouro com dois alvos |

Todas são `PROMOTION_TARGET_NOT_IN_HAND`. Nenhuma decorre de trânsito/rank inválido conhecido da própria Ilsa. As causas são identificadas **após a resolução**; o seletor não recebe o plano de Rhen. [CSV por promoção](../entregas/estudo-oito-promocoes-0.1.23/diagnosis.csv). Os [estados de diagnóstico](../entregas/estudo-oito-promocoes-0.1.23/failure-states.jsonl) contêm visão pública de Rhen, estado/plano próprio de Ilsa e inimigos, sem comandos secretos de Rhen.

## Candidato selecionado

### Exceção de U condicionada à possibilidade de Centelha

A exceção atual supõe que uma única janela anterior de Rhen com U pronto seja uma oportunidade de promover Ponte. A nova hipótese restringe essa exceção quando Ilsa está com U inativo e ainda abaixo do teto de Centelhas: nesses casos, conserva a exceção apenas se o U estiver coordenado pelo estado próprio de Ilsa, já tiver sido usado por ela, estiver expirando para Rhen ou o inimigo principal estiver com até 20% de Vida. Continua exigindo o risco de Ponte público que a política atual já avalia.

Se Ilsa já alcançou o teto de Centelhas, mantém a exceção anterior. Isso evita a perda de quatro promoções válidas encontrada na primeira tentativa de simplesmente restringir a janela de U: nessas situações, o envio não oferecia a mesma oportunidade de Centelha. O teto vem do catálogo central; não há número de regra novo nem alteração do ganho de Centelhas.

É uma previsão sobre risco, não uma obrigação de Rhen usar U ou enviar Ponte. Não lê qual ação ele escolheu. Esse componente isolado dá 8→6, com 548 válidas, na amostra original.

### Oportunidades extras antes de qualquer ação paga de Rhen

O limite anterior de fusão soma os ranks de todas as cartas públicas do mesmo tipo, como se pudessem ser a mesma habilidade. A mão estabilizada oferece uma informação adicional: duas pilhas adjacentes, não inspiradas e abaixo de Ouro, teriam fundido se fossem da mesma habilidade. Portanto, elas são incompatíveis entre si para uma futura fusão da mesma habilidade.

O estudo calcula o maior total de estrelas possível incluindo o alvo, excluindo subconjuntos que contenham esses pares adjacentes. Usa somente tipos, ranks, inspiração, posições e identidade física da **mão pública inicial**. Não identifica nomes de habilidades, não interpreta nomes dentro dos IDs e não simula a ação secreta de Rhen. O limite permite qualquer ordenação futura, sem escolher qual movimento Rhen fará. Tipos com carta em trânsito mantêm a restrição conservadora anterior.

A flexibilização só vale **antes de qualquer janela paga de Rhen**: Iniciativa de Ilsa e primeira ação. Os alvos já elegíveis conservam prioridade; os novos apenas completam as oportunidades disponíveis de Elo Prata/Ouro. Assim, não se usa o limite de rank como se ele garantisse que uma carta sobreviverá a uma ação paga anterior.

Esse componente isolado dá 8→6, com 614 válidas, em campanhas. Nos mesmos estados da política atual, mantém as oito inválidas; o ganho de falhas nas campanhas vem da trajetória alterada pelas promoções mais cedo. Combinado com a condição de U, dá **8→4** nas campanhas e **8→6** nos mesmos estados. Não são duas medidas intercambiáveis.

## Campanhas completas

| Amostra / política | Válidas | Inválidas | Promovidas e usadas no turno | Vida perdida | Combates com Ressonância |
|---|---:|---:|---:|---:|---:|
| Exploração, 264 aventuras / atual | 554 | 16 | 200 | 4444 | 174 |
| Exploração / candidato | 612 | 8 | 256 | 4518 | 170 |
| Amostra original, 256 aventuras / atual | 548 | 8 | 258 | 4094 | 182 |
| Amostra original / candidato | 614 | 4 | 314 | 4012 | 178 |
| Reserva anterior repetida, 512 aventuras / atual | 1014 | 40 | 436 | 8022 | 354 |
| Reserva anterior repetida / candidato | 1110 | 26 | 532 | 7712 | 356 |
| Seeds novas, 1024 aventuras / atual | 2144 | 44 | 796 | 15996 | 716 |
| Seeds novas / candidato | 2352 | 38 | 984 | 15948 | 710 |

Todas as aventuras foram vencidas em cada grupo. Zero ações falhas e zero falhas próprias previsíveis de Ilsa no contrafactual sem comandos de Rhen. IDs físicos, quantidades e donos conferidos em cada turno. Resolução, custos, dano e falhas continuam sendo os do mesmo motor.

A exploração perde 74 de Vida a mais no total e tem quatro combates a menos com Ressonância. A amostra original também tem quatro Ressonâncias a menos; as seeds novas, seis a menos. Nos estados fixos, o candidato perde 90 de Vida adicionais na exploração e 148 nas seeds novas, embora a perda nas campanhas novas completas seja menor. Não há alegação de melhora de todas as medidas ou de equilíbrio/diversão humana.

Exploração: seeds 1–32 e 20261019; original: 1001–1032; reserva anterior: 2001–2064, já conhecida. Confirmação nova: **3001–3128**. Cada seed cruza as mesmas oito combinações de rota/fogueira/sinal. Rhen usa a mesma política congelada em todos os grupos; em campanhas com estados divergentes, seus comandos podem mudar. São simulações determinísticas de bots e combinações correlacionadas por seed, não partidas humanas independentes.

O candidato foi escolhido nas amostras conhecidas e [congelado antes das seeds novas](../entregas/estudo-oito-promocoes-0.1.23/frozen-before-holdout.json). Não houve alteração da seleção após os resultados novos. [Refino conhecido](../entregas/estudo-oito-promocoes-0.1.23/refine.csv), [confirmação conhecida e causas residuais](../entregas/estudo-oito-promocoes-0.1.23/confirm.csv), [seeds novas](../entregas/estudo-oito-promocoes-0.1.23/holdout.csv).

## Preservação dos alvos válidos

Reprodução separada sobre os estados da política 0.1.23, sem encadear os estados alterados, com os mesmos comandos de Rhen em cada comparação:

| Amostra | Turnos | Válidas atual→candidato | Inválidas atual→candidato | IDs originalmente válidos perdidos |
|---|---:|---:|---:|---:|
| Exploração | 2048 | 554→616 | 16→16 | 0 |
| Original | 1966 | 548→632 | 8→6 | 0 |
| Reserva anterior | 3962 | 1014→1124 | 40→30 | 0 |
| Seeds novas | 8026 | 2144→2404 | 44→38 | 0 |

Não se compensa a perda de um alvo válido com outro: todos os IDs anteriormente promovidos permanecem promovidos. Os campos `lostValidIds` e `lostValidOnSameTurn` só são evidência disso nas linhas `fixedReplay=true`; zero nas linhas de campanha não demonstra preservação por turno. `failedEloActions` conta turnos com qualquer alvo inválido, incluindo Elo parcialmente bem-sucedido.

## Alternativas rejeitadas e quatro restantes

Restringir U sem considerar o teto de Ilsa dá 8→6, mas perde quatro válidas na exploração. Eliminar a exceção fora de U coordenado também perde válidas. Evitar todas as Pontes após uma janela dá 8→4, mas reduz válidas 548→498 na amostra original; nos mesmos estados perde 78 IDs válidos. Essas opções não atendem ao requisito.

Usar o limite de fusão mais preciso em qualquer janela aumenta válidas, mas dá 8→18 inválidas na amostra original e troca 106 IDs anteriormente válidos nos estados fixos. Apenas acrescentar alvos sem trocar prioridade preserva IDs, mas dá 8→20. O problema não é só o rank: após uma janela de Rhen, a carta pode já ter sido consumida. [Triagem inicial](../entregas/estudo-oito-promocoes-0.1.23/screen.csv) e [perdas de alvos no refino](../entregas/estudo-oito-promocoes-0.1.23/refine-lost-valid.jsonl).

As quatro restantes do candidato são **duas Pontes fundidas e jogadas por Rhen antes do Elo**, repetidas nas duas rotas da seed 1009 com fogueira Ponte e sem sinal. Continuam `PROMOTION_TARGET_NOT_IN_HAND`. [Ocorrências](../entregas/estudo-oito-promocoes-0.1.23/confirm-invalid.csv), filtrando `phase=reserved` e `variant=SPARK_EARLY`.

Não foi encontrada redução adicional validada preservando as válidas; isso não prova que as quatro sejam irredutíveis. Um mesmo estado público permite Rhen conservar ou consumir um alvo antes de Elo, impedindo garantir sua presença diante de todo plano secreto.

## Testes, escopo e reprodução

**99 testes JVM do motor aprovados**, zero falhas/erros/skips. Cinco novos casos verificam janela inicial, prioridade do alvo anterior, teto/expiração/coordenação/Vida na exceção de U, limite público contra todos os movimentos gratuitos de mãos estabilizadas com três Ataques e atribuições/ranks ocultos variados, e invariância a comandos/nomes/monte/RNG secretos e não mutação. [Contagens](../entregas/estudo-oito-promocoes-0.1.23/test-counts.json) e [novos testes](../entregas/estudo-oito-promocoes-0.1.23/jvm-core/TEST-br.com.ressonancia.core.EightPromotionStudyTest.xml).

```powershell
.\android\gradlew.bat -p android :core:eightPromotionStudy --offline --no-daemon --console=plain
.\android\gradlew.bat -p android :core:eightPromotionStudy -PeightPhase=refine --offline --no-daemon --console=plain
.\android\gradlew.bat -p android :core:test :core:eightPromotionStudy -PeightPhase=holdout --offline --no-daemon --console=plain
.\android\gradlew.bat -p android :core:eightPromotionStudy -PeightPhase=confirm --offline --no-daemon --console=plain
```

Usar JDK/SDK/cache locais em `.tooling`. A execução sobrescreve somente arquivos do próprio estudo. [Diagnóstico](../entregas/estudo-oito-promocoes-0.1.23/diagnosis-build.log), [refino](../entregas/estudo-oito-promocoes-0.1.23/refine-build.log), [teste e seeds novas](../entregas/estudo-oito-promocoes-0.1.23/holdout-build.log), [confirmação conhecida](../entregas/estudo-oito-promocoes-0.1.23/confirm-build.log).

Fontes em `android/core/src/test/kotlin/br/com/ressonancia/core/`: `FrozenBotPlannerV6.kt`, `EightPromotionPlanner.kt`, `EightPromotionPolicy.kt`, `EightPromotionEvaluation.kt`, `EightPromotionStudy.kt` e `EightPromotionStudyTest.kt`. A tarefa Gradle é opt-in; os experimentos não compõem o APK.

Hashes de bot de produção, modelo, motor, catálogo e APK iguais [antes](../entregas/estudo-oito-promocoes-0.1.23/production-before.json) e [depois](../entregas/estudo-oito-promocoes-0.1.23/production-after.json). [Checagens finais](../entregas/estudo-oito-promocoes-0.1.23/checks.json). Nenhum teste do app/Android, instalação, retomada ou APK novo foi executado nesta investigação. Uma integração futura precisará validar esses pontos e reproduzir a igualdade com o candidato congelado.

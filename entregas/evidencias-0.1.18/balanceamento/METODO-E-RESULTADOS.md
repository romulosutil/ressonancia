# Balanceamento 0.1.18 — base B.3

23 de outubro de 2026. Simulação JVM determinística; não é teste humano nem em aparelho.

## Configuração implementada

- Kael: 540 de Vida; Fase 2 em 270.
- Eco-Lobo: 35 de Vida, Mordida 8, Uivo +3. Na dupla de lobos, o primeiro mira maior Vida e o segundo menor Vida; um lobo sozinho mantém maior Vida. Papéis são definidos por ordinal dos lobos no setup, persistidos no estado e não usam RNG adicional. Alvos continuam congelados ao anunciar; Provocar e redirecionamento de Caído usam a resolução existente.
- Medidor: 6, teto 2 por herói/turno; janela U de 2 turnos; expirar volta a 3. Acende no início seguinte, depois de terminar com limiar, antes de Calmaria.
- Sol Absoluto: 60; Ressonância: 50 fixos. Ilsa mantém 30 em área, -2 Carga e 15 de Guarda por herói.
- Política do bot continua bridge-2. A única alteração no arquivo do bot repassa a configuração ao catálogo do Supremo; nenhuma prioridade ou regra de decisão foi alterada.

## Método e reprodução

Com as variáveis de ambiente do README configuradas, executar:

```powershell
.\android\gradlew.bat -p android :core:test :core:balance018Probe --offline --no-daemon --console=plain
python entregas/evidencias-0.1.18/balanceamento/summarize.py
```

A matriz usa oito configurações × 129 seeds × duas rotas × duas fogueiras × duas políticas = **8.256 aventuras**. Exploração: seeds 1–64 e 20261019 (65). Holdout: 1001–1064 (64), declaradas no código antes da execução. Cada configuração/política tem 260 aventuras de exploração e 256 reservadas. Essas linhas repetem seeds por rota/fogueira e não representam jogadores independentes.

Cada aventura começa com decks e medidores naturais; conclui encontro, aplica a fogueira e joga Kael. Sem cenário com U pronto, sem movimento pago acrescentado, sem rerrolagem, sem mudar o bot, sem ajustar Vida durante a luta. BOT usa a política normal; BOT_PONTE fornece pings públicos de Ponte aos dois bots. Ambas continuam sujeitas à resolução intercalada e falhas. Limite de segurança: 40 turnos por combate.

Configurações: baseline_b2 reproduz 640/320, limiar8/reset4, Sol40/res30, Mordida6 e lobos mirando maiorVida; cadence_only altera só limiar/reset; hp_only só 540/270; power_only só Sol60/res50; wolves_only só Mordida8; pack_only só papéis complementares; combined_basic combina números sem papéis; combined_b3 combina todos os ajustes. A exportação anterior de 6.192 aventuras foi preservada como balance018-before-pack.csv com o rótulo combined_basic.

## Resultados reservados

Duração é mediana nas vitórias; turno de U é mediana apenas entre lutas em que ficou disponível. Pressão é soma média da Vida efetivamente removida dos dois heróis, sem Guarda absorvida/excesso.

| Configuração | Política | Kael T | U Rhen % (T) | U Ilsa % (T) | Ressonância % | Perda Vida encontro | Perda Vida Kael |
|---|---|---:|---:|---:|---:|---:|---:|
| baseline_b2 | BOT | 7 | 49.22 (7) | 90.62 (6) | 21.09 | 0.56 | 26.20 |
| baseline_b2 | BOT_PONTE | 7 | 85.16 (6) | 96.09 (6) | 62.50 | 0.36 | 19.84 |
| cadence_only | BOT | 6 | 92.97 (6) | 100.00 (5) | 65.62 | 0.56 | 21.16 |
| cadence_only | BOT_PONTE | 6 | 100.00 (5) | 100.00 (5) | 88.28 | 0.36 | 16.80 |
| combined_b3 | BOT | 6 | 76.56 (6) | 93.75 (5) | 35.16 | 2.58 | 20.84 |
| combined_b3 | BOT_PONTE | 6 | 99.22 (5) | 99.22 (5) | 68.75 | 2.09 | 15.28 |
| combined_basic | BOT | 6 | 76.56 (6) | 93.75 (5) | 35.16 | 0.80 | 20.84 |
| combined_basic | BOT_PONTE | 6 | 99.22 (5) | 99.22 (5) | 68.75 | 0.55 | 15.28 |
| hp_only | BOT | 6 | 21.88 (6.5) | 66.41 (6) | 6.25 | 0.56 | 24.54 |
| hp_only | BOT_PONTE | 6 | 62.50 (6) | 83.59 (6) | 33.59 | 0.36 | 19.05 |
| pack_only | BOT | 7 | 49.22 (7) | 90.62 (6) | 21.09 | 1.92 | 26.20 |
| pack_only | BOT_PONTE | 7 | 85.16 (6) | 96.09 (6) | 62.50 | 1.55 | 19.84 |
| power_only | BOT | 7 | 49.22 (7) | 89.84 (6) | 15.62 | 0.56 | 26.13 |
| power_only | BOT_PONTE | 7 | 85.16 (6) | 95.31 (6) | 56.25 | 0.36 | 19.52 |
| wolves_only | BOT | 7 | 49.22 (7) | 90.62 (6) | 21.09 | 0.80 | 26.20 |
| wolves_only | BOT_PONTE | 7 | 85.16 (6) | 96.09 (6) | 62.50 | 0.55 | 19.84 |

As oito configurações venceram 100% das aventuras simuladas, sem herói Caído. O encontro teve mediana de dois turnos em todas elas. No B.3 reservado, Kael terminou em 5–7 turnos: BOT teve 82 lutas em T5, 154 em T6 e 20 em T7; BOT_PONTE teve 114 em T5, 132 em T6 e 10 em T7.

## Decisão e limites

Adotar combined_b3 como base B, ainda pendente de sessões humanas. Diminuir apenas a Vida do chefe reduz Ressonância BOT de 21,09% para 6,25%; aumentar apenas a potência reduz para 15,62%. Alterar a cadência é necessário para abrir espaço ao clímax antes do fim. A combinação encerra Kael um turno antes na mediana e aumenta a disponibilidade de U e Ressonância frente ao B.2.

O ganho de potência sozinho pode matar o chefe antes do segundo U. Não prometer Ressonância garantida nem usar sua frequência como única medida de diversão. A taxa alta com pings depende da coordenação determinística do bot e não representa jogadores iniciantes.

Mordida8 isolada elevou pouco a pressão (BOT reservado: 0,56→0,80). Com papéis complementares, a média agregada chega a 2,58; especificamente a rota vila vai de 1,125 para 5,156 de Vida perdida, e a incidência de alguma perda sobe de 30/128 para 84/128. Com pings, vila vai de 0,719 para 4,172, de 24/128 para 70/128 lutas com perda. A rota rastros mantém zero perda contra esses bots; não alegar que o desafio dos encontros está resolvido.

A fogueira elimina a diferença residual de Vida do encontro nestas amostras, por isso o chefe fica com as mesmas métricas de combined_basic. Isso não prova equivalência para humanos que terminem o encontro com menos Vida.

## Verificação executada

- 59 testes JVM do core passaram após os ajustes finais: 48 preexistentes adaptados aos valores B.3 e onze regressões novas. A rodada da matriz passou com 56; três casos adicionais fecharam a clareza de medidor/teto e ganhos anteriores do plano, sem alterar mecânica, RNG ou a política usada no probe.
- Novos casos: catálogo B.3 e preservação de Ilsa; prévia e resolução do Supremo com parâmetro40/60; Ponte condicional com borda pública; avisos de teto/U sem plano secreto; IDs/donos, serialização, determinismo e confirmação repetida; papéis de lobos sem RNG extra; alvos congelados com mudança na ordem de Vida; Provocar e Caído.
- Fixtures antigas de dano e telemetria foram atualizadas para60/50/8. O teste exploratório de agência conserva ausência de ações/Ressonância do passivo e contagem de vitórias B.3; a suposição de que bot ativo sempre termina antes do passivo foi retirada porque deixou de ser verdadeira com a nova cadência.
- Ponte expõe bridgeSummaryPt e bridgeConsequencePt do core; dados de parceiro vêm somente da visão pública. O resumo é condicional e não promete ganho quando a borda mudar, o teto estiver gasto ou U bloquear.
- Estes resultados não cobrem instalação, toque, percepção visual/sonora, prazer de uso nem teste humano. A validação Android e as recompensas são registradas na entrega principal.

Arquivos: balance018.csv (linhas brutas), summary.csv/json (agregados), summarize.py (reprodução dos agregados), Balance018Probe.kt (matriz no código de testes).

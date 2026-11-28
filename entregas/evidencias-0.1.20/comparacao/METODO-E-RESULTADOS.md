# Comparação exploratória — Impacto / Corte

23/10/2026. Execução JVM pelo `:core:impactoComparisonProbe`. **512 aventuras simuladas**, não partidas humanas ou em telefone. Código em `android/core/src/test/kotlin/br/com/ressonancia/core/ImpactoComparisonProbe.kt`.

Duas técnicas: Corte Solar B.3 (`RulesetConfig()`) e Impacto T.1 (`RulesetCatalogue.defaultRuleset`). Ambas usam a mesma política atual `bridge-3-impacto`, com simulação de ações pelo motor real. Assim a comparação isola a troca de técnica sob essa política; não compara diretamente com as taxas históricas de `bridge-2`.

Seeds de exploração 1–16 e reservadas 1001–1016; duas rotas (vila/rastros), duas fogueiras (descansar/ponte), dois padrões de sinal (BOT e BOT_PONTE, este último com sinal público de ambos a cada turno). Cada combinação é pareada entre técnicas. 64 aventuras por técnica/amostra/padrão, 256 por técnica. As duas fogueiras compartilham o primeiro encontro, portanto linhas não são jogadores independentes.

Começo natural, sem U pronto nem bônus escondidos. Limite 40 turnos por luta. Todos os 512 encontros iniciais e confrontos com Kael terminaram em vitória, nenhum deixou de alcançar o chefe. Isso indica viabilidade sob os bots, não dificuldade adequada nem equilíbrio humano. Na amostra reservada:

| Técnica / sinal | Aventuras reservadas | Vitórias Kael | Mediana de turnos Kael | Usou U Rhen / Ilsa | Ressonância | Ações interrompidas |
|---|---|---|---|---|---|---|
| corte_b3 / BOT | 64 | 64 | 6.0 | 46 / 56 | 20 | 38 |
| corte_b3 / BOT_PONTE | 64 | 64 | 5.5 | 62 / 60 | 52 | 2 |
| impacto_t1 / BOT | 64 | 64 | 6.0 | 48 / 58 | 26 | 34 |
| impacto_t1 / BOT_PONTE | 64 | 64 | 6.0 | 60 / 62 | 48 | 2 |

Ações interrompidas usam o custo/falha normal: todas foram `ORIGIN_IN_TRANSIT`, quando o recebimento de Ponte e a fusão durante a resolução tornam indisponível uma pilha que o outro lado já havia planejado usar. Totais: 82 com Corte e 80 com Impacto, somando exploração e reserva. Não foram removidas dos dados nem contadas como dano aplicado. A coordenação de futuros planos de Ponte continua área de melhoria; esses resultados não garantem ausência de falhas em planos intercalados.

Impacto não foi ajustado após observar as seeds: os valores aprovados 12 / 18+6 / 26+10 e Atordoar foram preservados. O Ouro troca remoção de Guarda/Chamuscar do Corte por onda/controle. As diferenças de uso de U e Ressonância não constituem meta garantida; há casos melhores e piores conforme sinal, ordem e promoção de Ilsa.

`rhenDamageHp` e `ilsaDamageHp` medem Vida efetivamente removida no chefe, sem duplicar a Ressonância compartilhada. `rhenHpLoss`/`ilsaHpLoss` medem a perda de Vida durante Kael, não a perda acumulada do arco. `rhenUsedU`/`ilsaUsedU` indicam uso efetivo, não mera disponibilidade.

Arquivos: `comparison.csv`, `summary.json`, `failure-reasons.txt`. O relatório não demonstra diversão, contribuição percebida ou disposição de compra. Fazer playtest humano em solo com ambos e dupla no mesmo aparelho antes de concluir balanceamento ou preço.

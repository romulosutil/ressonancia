# Kael e contabilidade de dano — APK 0.1.11

22 de outubro de 2026 · GDD 5.0 · regras `5.0-B.2`, conteúdo `0.1.0`

## Problema e decisão B

O relato `sess_a211e7a6`, aventura `adv_3b50bb84`, teve vitória contra Kael em quatro turnos e nenhuma Ressonância. Com medidor de oito, teto de duas Centelhas e ativação no início seguinte, o primeiro U natural só pode aparecer em T5. A duração eliminou a oportunidade do clímax nesta sessão. O JSON recebido está truncado: os comandos humanos não puderam ser reproduzidos exatamente.

Adotar **640 de Vida para Kael, Fase 2 na metade, 320**, em substituição a 340/170. É um aumento de 88,2% de Vida, limitado ao chefe: não muda dano dos heróis/inimigos, mão, bot, custo de ações, Centelhas, janela de U, controle ou Fúria. O valor é escolhido no setup, sem ajuste durante a luta. A revisão identifica o novo ruleset e exige aventura nova; o save anterior permanece preservado e seu relatório exportável.

O resultado continua B e as metas de diversão/cadência continuam T. Nenhuma amostra de bots valida satisfação de suporte, compreensão ou diversão humana.

## Método executado

Runner opt-in `:core:kaelBalanceProbe`, em `android/core/src/test/kotlin/br/com/ressonancia/core/KaelBalanceProbe.kt`; fora do APK e da suíte normal de testes. Usa `AdventureEngine`, `BotPlanner` e `GameEngine` de produção com o mesmo catálogo/configuração para setup, planos e resolução. Cada aventura percorre encontro → fogueira → Kael; mantém a Vida do encontro e aplica a opção escolhida. Mão, RNG, Centelhas e U começam conforme as regras naturais; não usa os cenários com U pronto.

- Exploração: seeds 1–64 e 20261019; duas rotas × duas fogueiras × duas políticas × sete valores de Vida = **3.640 aventuras simuladas**.
- Validação reservada: seeds 1001–1064, não usadas para escolher o parâmetro; mesmas escolhas/políticas, apenas 340 e 640 = **1.024 aventuras simuladas**.
- `BOT`: planos independentes dos dois bots a partir do mesmo estado público, sem ler o plano secreto alheio. É um substituto automático para a participação humana.
- `BOT_PONTE`: os dois heróis emitem o sinal de Ponte a cada turno; o bot usa sua política existente. Mede sensibilidade a uma estratégia, não representa todo jogador cooperativo.
- Teto de segurança: 40 turnos por combate; alcance de Kael, resultado, duração, primeiro U pronto/usado, Ressonância, quedas e falhas ficam em cada linha CSV. Em todos os grupos Kael foi alcançado e vencido. Não houve ajuste por desempenho durante a luta.
- +2 Centelhas é contado com o ganho do início do turno e os eventos até antes de `TurnStarted(T+1)`; Calmaria de T+1 não pertence a T. A elegibilidade usa o medidor anterior ao ganho de abertura. Isso também foi corrigido no relatório do app.

São comparações pareadas de seeds com estratégias determinísticas, não 4.664 jogadores independentes. Os valores de Vida são contrafactuais identificados em CSV, não novas regras oficiais simultâneas. O código corrigido de contabilidade é comum aos candidatos.

## Exploração

260 lutas por linha/política. Mediana da duração nas vitórias; Ressonância sobre todas as lutas de Kael do grupo.

| Vida | Bot normal: mediana | Bot normal: Ressonância | Sinal de Ponte repetido: mediana | Ponte: Ressonância |
|---|---:|---:|---:|---:|
| 340 | 4 | 0/260 (0%) | 6 | 0/260 |
| 420 | 5 | 0/260 (0%) | 7 | 0/260 |
| 480 | 6 | 4/260 (1,5%) | 7 | 0/260 |
| 540 | 6 | 24/260 (9,2%) | 8 | 0/260 |
| 600 | 6 | 52/260 (20%) | 9 | 0/260 |
| **640** | **7** | **78/260 (30%)** | **9** | **0/260** |
| 680 | 7 | 100/260 (38,5%) | 10 | 2/260 |

640 foi o menor candidato que combinou mediana 7 com Ressonância na faixa investigativa de 20–40% na política normal; 600 ainda terminou em mediana 6. 680 prolongou a política de Ponte para mediana 10. Não houve busca contínua para declarar 640 ótimo.

## Seeds reservadas

256 lutas por linha; os dois preparos e as duas rotas estão incluídos em cada grupo.

| Política / Vida | Vitórias | Duração mediana (mín–máx) | Em 7–9 turnos | U pronto Rhen / Ilsa | U usado Rhen / Ilsa | Ressonância | Algum Caído |
|---|---:|---:|---:|---:|---:|---:|---:|
| Normal / 340 | 256/256 | 4 (3–6) | 0/256 | 2 / 22 | 2 / 18 | 0/256 | 0 |
| **Normal / 640** | **256/256** | **7 (6–9)** | **180/256** | **126 / 232** | **114 / 226** | **54/256 (21,1%)** | **0** |
| Ponte / 340 | 256/256 | 6 (4–7) | 22/256 | 0 / 14 | 0 / 12 | 0/256 | 0 |
| Ponte / 640 | 256/256 | 9 (7–13) | 152/256 | 12 / 148 | 12 / 138 | 0/256 | 2 |

Entre os heróis que chegaram a U pronto, as medianas na política normal/640 foram **T7 para Rhen e T6 para Ilsa**. Essa estatística é condicional: Rhen não chegou a U em 130/256 lutas. A disponibilidade não deve ser interpretada como universal.

A seed 20261019 na rota vila/preparo Ponte, com os substitutos da política normal, passou de quatro para **seis turnos, ainda sem U**; com Ponte repetida, de cinco para nove, também sem U. O ganho agregado não garante Ressonância nessa seed, e não constitui reprodução dos comandos humanos ausentes.

O sinal de Ponte repetido preserva cartas e usa ações de modo que pode reduzir as fusões úteis de Rhen. Aumentar Vida sozinho não resolve essa estratégia. Não foram alteradas silenciosamente a heurística nem a regra de ganho de Centelhas para maquiar essa limitação. O próximo teste humano deve alternar Ilsa/Rhen, observar fontes de Centelhas e uso efetivo de Elo/Ponte e perguntar se o suporte é percebido. Nenhum herói deve ser julgado só pelo dano direto.

A meta investigativa de +2 Centelhas em 20–35% dos heróis-turno elegíveis **não foi atingida em todas as estratégias**: normal/640 deu 38,4% na exploração e 39,3% na reserva; Ponte/640, 12,7% e 12,2%. A política normal/640 registrou 94 ações falhas no conjunto reservado, preservadas no CSV. Esses dados não validam a heurística nem autorizam prometer ausência de desperdício; as interações de planos e os motivos de falha precisam de observação própria. O ajuste desta entrega trata a duração do chefe e a oportunidade dos Supremos.

## Contabilidade corrigida

- `ComputedHit.hpLost` e eventos novos limitam dano efetivo à Vida restante; `overkillDamage` registra excesso. A mesma função calcula prévia e execução, inclusive para o bot.
- Dano absorvido por Guarda permanece separado; remover Guarda antes do golpe não entra como absorção.
- `HeroTurnTelemetry`: Vida, Guarda, excesso causado e excesso recebido. `damageAccountingVersion=2` distingue os dados novos; ausência significa legado 1.
- `CombatAttemptReport.sharedTurnDamageLogs` guarda a parcela da Ressonância sem dono individual, uma única vez. Somar Vida efetiva dos dois heróis mais a parcela compartilhada recupera a Vida removida do encontro.
- Markdown explicita Vida efetiva, Guarda inimiga, excesso e absorção pela própria Guarda. Linhas legadas são rotuladas como incluindo excesso não separável. Não se atribui excesso zero por falta de informação.
- Calmaria de T+1 foi retirada das métricas de T; reaparece no registro de T+1 via snapshot de abertura. Carreira/Brasa são fechadas no turno correto.
- A confirmação é ignorada enquanto o resultado confirmado estiver aberto. Testes de retomada verificam que a apresentação não executa uma nova rodada nem duplica os totais compartilhados.

## Reprodução e dados

Com as variáveis de ambiente do README:

```powershell
.\android\gradlew.bat -p android :core:kaelBalanceProbe -PprobeLabel=discovery -PprobeSeeds=64 --offline --no-daemon --console=plain
.\android\gradlew.bat -p android :core:kaelBalanceProbe -PprobeLabel=holdout -PprobeSeeds=64 -PprobeSeedStart=1001 '-PprobeHp=340,640' --offline --no-daemon --console=plain
python scripts/summarize-kael-balance.py android/core/build/reports/kael-balance/discovery.csv discovery-summary.json
```

Dados preservados em [exploração CSV](../entregas/evidencias-0.1.11/balanceamento/discovery.csv), [resumo da exploração](../entregas/evidencias-0.1.11/balanceamento/discovery-summary.json), [seeds reservadas CSV](../entregas/evidencias-0.1.11/balanceamento/holdout.csv) e [resumo reservado](../entregas/evidencias-0.1.11/balanceamento/holdout-summary.json). Compilação, testes, Android e limitações de aparelho/jogo manual ficam em [validação da entrega](../entregas/VALIDACAO-APK-0.1.11.md).

# 03 · Análise de Produto e Negócio: "Unison Spark"

**Pergunta central:** isso dá dinheiro de verdade?
**Resposta curta:** no modelo atual, só se a retenção ficar entre as 10% melhores do mercado e o custo de IA for mantido abaixo de ~US$ 0,005 por partida. No cenário base, o LTV paga cerca de 20% do CPI.

## 0. Premissas explícitas

| Premissa | Valor adotado | Observação |
|---|---|---|
| Autor | Dev brasileiro, indie ou solo (**não confirmado**) | Custo fixo: solo ≈ R$ 15 mil/mês; time de 4 ≈ R$ 60 mil/mês |
| Mercado de lançamento | Brasil + LATAM, Android primeiro | Os preços do GDD estão em reais |
| Câmbio | US$ 1 = R$ 5,50 | Arredondado |
| Taxa da loja | 15% (Small Business Program da Apple e faixa reduzida do Google; assinaturas a 15%) | 30% na Apple fora do SBP, no 1º ano |
| Impostos + câmbio | ~11% da receita líquida da loja | Simples Nacional. Receita de usuário brasileiro pode **não** contar como exportação (Cosit 185/2025) |
| Fator líquido | 0,85 × 0,89 ≈ **0,76** do preço bruto | |
| Partidas | 2 partidas por DAU por dia; ~10 turnos por partida; custo dividido pela dupla | |
| Curva de retenção | Lei de potência ajustada entre D1 e D30, integrada até D365 | Conservadora para o mid-core |

## 1. TAM / SAM / SOM

| Camada | Definição | Estimativa anual | Base |
|---|---|---|---|
| **TAM** | Jogos mobile no mundo | US$ 103 bi (55% de US$ 188,8 bi) | Newzoo 2025 |
| TAM relevante | RPG mobile no mundo (~20–25% do mobile, estimativa) | US$ 20–25 bi | Estimativa |
| **SAM** | IAP de jogos mobile na LATAM (~US$ 1,25 bi; Brasil = 44%) × fatia de RPG/cartas com estética anime (~4–5%) | **US$ 50–60 mi** | Sensor Tower via KOCCA (dados de 2022) |
| **SOM (3 anos)** | 0,5–2% do SAM para um indie sem IP licenciada | **US$ 0,25–1,2 mi/ano (R$ 1,4–6,6 mi)** | Premissa |

Para comparar, *7DS Grand Cross* passou de **US$ 1 bi** em gasto vitalício (US$ 1,1 bi só nas lojas até jun/2025), com mais de 50 milhões de downloads, o que dá ~US$ 20 por download. Mas o jogo tem IP de anime licenciada, produção AAA da Netmarble, 44% da receita vinda do Japão e só 24,7% dos EUA. Esse benchmark **não se transfere** para um indie: o que dá esse resultado é a IP mais o conteúdo contínuo, não a mecânica de fusão em si.

## 2. Unit economics: 3 cenários

| Métrica | Pessimista | Base | Otimista |
|---|---|---|---|
| Retenção D1 / D7 / D30 | 25% / 5% / 1,5% | 35% / 10% / 4% | 45% / 17% / 8% |
| Dias ativos por instalação (1 ano) | 3,7 | 8,4 | 17,0 |
| DAU/MAU | 10% | 15% | 22% |
| Conversão de pagantes (% do MAU no mês) | 1,0% | 2,5% | 4,5% |
| ARPPU mensal bruto | R$ 25 | R$ 40 | R$ 60 |
| Receita bruta por MAU por mês | R$ 0,25 | R$ 1,00 | R$ 2,70 |
| **ARPDAU bruto** | R$ 0,083 (US$ 0,015) | R$ 0,22 (US$ 0,040) | R$ 0,41 (US$ 0,074) |
| Receita líquida por MAU (×0,76) | R$ 0,19 | R$ 0,76 | R$ 2,04 |
| Custo de IA por partida | US$ 0,016 (modelo mini sem cache) | US$ 0,008 (mini + cache) | US$ 0,005 (Flash-Lite + pré-geração) |
| **Custo de IA por MAU por mês** | **R$ 0,26** | R$ 0,20 | R$ 0,18 |
| LTV bruto (12 meses) | R$ 0,31 | R$ 1,87 | R$ 6,95 |
| LTV líquido de loja e impostos | R$ 0,23 | R$ 1,41 | R$ 5,26 |
| Custo de IA acumulado por instalação | R$ 0,33 | R$ 0,37 | R$ 0,47 |
| **LTV de contribuição** | **−R$ 0,09** | **R$ 1,04** | **R$ 4,79** |
| CPI blended (BR/LATAM, RPG) | US$ 1,50 (R$ 8,25) | US$ 0,90 (R$ 4,95) | US$ 0,50 (R$ 2,75; convites co-op reduzem o CPI) |
| **LTV / CPI** | **< 0** | **0,21** | **1,74** |

**Fórmulas usadas:** ARPDAU = conversão × ARPPU ÷ (DAU/MAU × 30). LTV = dias ativos × ARPDAU. Custo de IA por MAU = custo por DAU-dia × DAU/MAU × 30.

**O LTV paga o CPI?** Só no cenário otimista. O pessimista perde dinheiro em cada usuário **mesmo sem marketing**, porque a IA custa mais do que ele gera. O base exige crescimento quase 100% orgânico.

Benchmarks usados para calibrar: a mediana de mercado é D1 ≈ 22%, D7 ≈ 4% e D30 ≈ 0,7%; os 10% melhores jogos chegam a 40% / 12% / 4% (GameAnalytics 2025). O cenário base deste relatório já supõe um jogo no **decil superior**. O CPI mid-core na LATAM fica perto de US$ 0,27 (Liftoff), mas o CPI de RPG fica entre US$ 3 e 7,70 nos EUA. A conversão de pagantes no mercado costuma ficar entre 1% e 5%.

**Ponto de equilíbrio com custo fixo, no cenário base.** A contribuição é de ~R$ 1,04 por instalação. Um dev solo (R$ 15 mil/mês) precisa de **~14 mil instalações orgânicas por mês**, o que dá ~30 mil MAU. Um time de 4 (R$ 60 mil/mês) precisa de **~58 mil instalações orgânicas por mês**, o que dá ~120 mil MAU. No otimista, o solo empata com ~3 mil instalações por mês, e a UA paga passa a ter ROI positivo, com payback lento (mais de 6 meses).

Mercado americano: o ARPPU tende a ser 2 a 3 vezes maior, mas o CPI de RPG fica entre US$ 3 e 7. A razão LTV/CPI não melhora de forma relevante. Os EUA só fazem sentido depois de o jogo provar retenção.

## 3. Avaliação de cada fonte de receita

| Fonte | Força | Risco de canibalização | Preço em reais | Veredito |
|---|---|---|---|---|
| **Passe da Dupla, R$ 24,90/mês** | Média. Gera receita recorrente previsível | **Alto.** Uma assinatura serve à dupla, então o ARPPU efetivo por jogador cai pela metade. Quem joga sempre com o mesmo parceiro nunca terá dois pagantes | Caro para o Brasil (≈ US$ 4,50 nominal, com poder de compra bem menor) e equivalente a um streaming | Testar R$ 9,90 (solo) contra R$ 19,90–24,90 (dois assentos, os dois recebem os benefícios). Vender a dupla de forma **explícita**, não como efeito colateral |
| **Cenários, R$ 19,90** | Fraca a média. Conteúdo premium com custo alto de produção (arte, relíquias, prompts, balanceamento) | **Muito alto.** O host sharing, mais a rotação semanal grátis, mais o cenário incluído no passe tiram a urgência de compra. Dá para estimar uma compra por dupla, no máximo | Aceitável como DLC, mas compete com o próprio passe | Tirar do passe ou limitar o host sharing a X partidas por semana. Medir a taxa de anexação por dupla, e não por jogador |
| **Festival (gacha com pity)** | **A mais forte do gênero.** Foi o motor do 7DS | Médio. O *Deck Link* deixa o parceiro usar a Super Carta sem puxar no gacha | Passa pela moeda premium | **Risco regulatório:** o ECA Digital (Lei 15.211/2025, em vigor desde 17/03/2026) proíbe loot boxes em jogos de acesso provável por crianças e adolescentes. O Decreto 12.880/2026 exige verificação de idade, com fiscalização da ANPD. Um shonen mobile é, por definição, de acesso provável por esse público. Exige **verificação de idade ou troca por loja direta ou passe de batalha** |
| **Relíquias e Forja IA, R$ 4,90–14,90** | Boa como **primeira compra** (ticket baixo) | Baixo | Coerente com o Brasil | Cada geração de imagem custa entre US$ 0,015 e 0,04 e passa por **moderação de conteúdo gerado**. A "1 geração grátis por vitória" é custo variável sem receita: limitar |

**Risco transversal de propriedade intelectual.** O GDD usa "estilo Nanatsu no Taizai", "Haki", "Plus Ultra/Individualidade" e "Cerveja de Vanya". Isso expõe o jogo a notificações e a rejeição nas lojas. É preciso renomear tudo antes de qualquer teste público.

## 4. Custo variável de IA: onde ele mata o negócio

Premissa por partida: ~35 mil tokens de entrada e ~3,5 mil de saída (narração por turno mais o setup do cenário). A tabela usa o cenário base: R$ 0,76 de receita líquida por MAU e 4,5 DAU-dias por MAU.

| Arquitetura | US$ por partida | R$ por MAU por mês | % da receita líquida (base) |
|---|---|---|---|
| Texto com Gemini 2.5 Flash-Lite (US$ 0,10 / 0,40 por milhão de tokens) | 0,005 | 0,12 | 16% |
| Texto com GPT-5 mini (US$ 0,25 / 2,00) | 0,016 | 0,39 | 51% |
| Texto com modelo Flash de geração recente (US$ 1,50 / 9,00) | 0,084 | 2,08 | **274%** |
| + 1 imagem por turno no "painel de mangá" (10 × US$ 0,02) | +0,20 | +4,95 | **+650%** |
| + Forja grátis (1 imagem por vitória por dia, US$ 0,04) | +0,04 por DAU-dia | +0,99 | +130% |

**Conclusão:** o GDD, como escrito (painel de mangá gerado ao vivo e Forja grátis a cada vitória), custa **5 a 8 vezes mais do que gera**. O negócio não morre por causa da escala: ele morre **em qualquer escala**, porque o custo é linear por partida, e mais usuários só aumentam o prejuízo. Com texto apenas, num modelo pequeno, o custo fica entre 15% e 25% da receita, o que é suportável.

**Mitigações, da maior para a menor alavanca:**
1. **Imagens pré-geradas** por cenário, carta e evento (biblioteca de painéis com variação por tags). O custo vira capex único.
2. **Modelo pequeno com prompt caching**: o system prompt do cenário fica fixo e cacheado. A narração usa templates com slots, e o LLM só preenche variações.
3. **Narração em lote:** uma chamada por turno da dupla, nunca por ação individual.
4. **Cache semântico** de narrações por estado (boss, carta, rank). Nas mecânicas repetitivas, a taxa de acerto do cache deve passar de 50%.
5. **Forja com cota diária** e gerações extras pagas. A geração tem que ser receita, não brinde.
6. A longo prazo, **modelo aberto self-hosted**. O AI Dungeon reportou redução de custo de 5× ao migrar para o Mixtral e de 76% ao migrar para a CoreWeave.

Caso de referência: o AI Dungeon (Latitude) chegou a ~1,5 milhão de MAU, levantou US$ 3,3 milhões e teve receita na faixa de US$ 1–10 milhões (Dealroom). Os ganhos de inferência foram citados pela empresa como necessários para **manter o plano gratuito**. O Hidden Door (narrativa social com IA) levantou US$ 9 milhões (pré-seed mais seed) e, anos depois, ainda não tem tração pública relevante. Nenhum dos dois mostra que a IA generativa, sozinha, sustenta um F2P.

## 5. Go-to-market

| Opção | Prós | Contras | Recomendação |
|---|---|---|---|
| **Web / Discord Activity** | Convite por link sem instalação (o "Friend's Pass" de graça), iteração diária, sem taxa de loja | Monetização fraca, pouca descoberta | **Fase 0: validar o loop co-op** |
| **Android no Brasil** | CPI baixo, Android dominante no BR, preço em reais coerente | ARPPU baixo, risco do ECA Digital | **Fase 1: soft launch** |
| iOS + EUA/Japão | ARPPU alto | CPI de RPG entre US$ 3 e 7, competição AAA | Fase 3, só com KPIs atingidos |
| PC / Steam | Público de co-op e de deckbuilder (*Slay the Spire*) | A UI em retrato fica estranha no PC; o F2P com gacha é malvisto no Steam | Considerar como **premium** (ver abaixo) |

**Canal:** o próprio co-op. Cada jogador precisa trazer um parceiro, e esse K-factor é o único caminho para o CPI efetivo do cenário otimista. Os canais complementares são criadores de anime e TCG no TikTok e no YouTube BR, além de servidores de Discord.

**Soft launch:** Android em Brasil + México (ou Filipinas), com US$ 3–5 mil de UA por 6–8 semanas e coortes de pelo menos 1.000 instalações. Para escalar, os critérios são D1 ≥ 40%, D7 ≥ 15%, D30 ≥ 6% e custo de IA por DAU abaixo de US$ 0,005.

**Alternativa que deve ser considerada a sério:** um modelo premium no estilo *It Takes Two*. Um jogador compra e o parceiro joga de graça; o jogo vendeu mais de 20 milhões de cópias. No PC, por R$ 39–59, o custo de IA vira uma despesa limitada por cópia e o risco do ECA Digital desaparece.

## 6. Potencial: notas

| Dimensão | Nota | Justificativa |
|---|---|---|
| **Potencial de mercado** | **6/10** | Gênero comprovado (7DS > US$ 1 bi), co-op de dupla pouco explorado no mobile e Brasil grande em volume. Por outro lado, o Brasil monetiza pouco e o segmento anime-gacha é dominado por IPs licenciadas |
| **Viabilidade financeira para time pequeno** | **3/10** | O cenário base não paga o CPI. O gacha exige um pipeline de conteúdo mensal que um time solo não sustenta. A IA, como está desenhada, dá margem negativa. O co-op síncrono depende de dois jogadores online ao mesmo tempo, o que dobra o atrito |
| **Defensabilidade** | **3/10** | A mecânica de fusão é copiável (e já veio do 7DS). A IA é commodity via API. Não há IP própria consolidada nem efeito de rede além da dupla. O único fosso possível é a comunidade e o conteúdo curado |

## 7. Métricas e experimentos mínimos antes de investir pesado

| # | Experimento | Custo | KPI de aprovação |
|---|---|---|---|
| 1 | **Protótipo web co-op**, sem IA: só fusão e fila de 4 PA, com 30–50 duplas | Baixo | ≥ 60% das duplas jogam 3 ou mais partidas; partida média ≤ 12 min; NPS ≥ 40 |
| 2 | **Teste A/B de IA:** narração gerada ao vivo contra texto pré-escrito | Baixo | Se a retenção de 7 dias não subir ≥ 10%, **cortar a IA ao vivo** |
| 3 | **Fake door de preço:** landing com 3 preços do passe (R$ 9,90 / 14,90 / 24,90) e anúncios Meta/TikTok no Brasil | R$ 2–3 mil | CPI estimado ≤ R$ 3; clique em "assinar" ≥ 3% dos visitantes; e-mail ≥ 15% |
| 4 | **Teste de criativo de UA** com vídeo da fusão Bronze → Ouro | Incluído no 3 | CTR ≥ 1,5%; CPI Android BR ≤ US$ 0,60 |
| 5 | **Teste do K-factor:** link de convite no protótipo | Zero | ≥ 0,3 convite aceito por jogador novo; tempo para achar parceiro ≤ 2 min |
| 6 | **Telemetria de custo de IA** em todas as partidas | Zero | ≤ US$ 0,005 por partida; ≤ R$ 0,20 por MAU por mês |
| 7 | **Parecer jurídico** sobre o ECA Digital (gacha) e a IP (nomes e estilos) | R$ 1–3 mil | Rota de monetização sem loot box para menores aprovada |
| 8 | Soft launch Android BR | US$ 3–5 mil | D1 ≥ 40%, D7 ≥ 15%, D30 ≥ 6%, conversão ≥ 3%, LTV de 90 dias ≥ CPI |

**Regra de decisão:** se os experimentos 1, 2, 5 e 6 não passarem, não vale construir gacha nem cenários pagos. Nesse caso, é melhor pivotar para um premium co-op no PC ou na web.

---

## Fontes

- [PocketGamer.biz: Grand Cross passa de US$ 1 bi](https://www.pocketgamer.biz/the-seven-deadly-sins-origin-launching-this-year-after-grand-cross-surpasses-1bn) · [Sensor Tower: 7DS e a divisão regional](https://sensortower.com/ja/blog/the-seven-deadly-sins-becomes-a-pillar-of-netmarble) · [Pocket Tactics: 50 milhões de downloads](https://www.pockettactics.com/the-seven-deadly-sins-grand-cross/50-million-downloads)
- [InvestGame: retention benchmarks 2026 (dados GameAnalytics 2025)](https://investgame.net/news/pdf/2026-01-20-mobile_retention_benchmarks_2026/) · [Game Growth Advisor: KPIs 2026](https://gamegrowthadvisor.com/blog/2026-03-17-mobile-game-kpis-benchmarks-2026/) · [AppFollow: mobile game KPIs](https://appfollow.io/blog/mobile-game-kpis)
- [Mapendo: CPI 2025](https://mapendo.co/blog/mobile-games-cpi-2025) · [Playio: CPI 2026](https://blog.playio.co/mobile-game-cpi-benchmarks-2026) · [FoxData: custo de UA 2026](https://foxdata.com/en/blogs/2026-mobile-game-user-acquisition-cost-benchmarks-how-much-should-you-spend/) · [Liftoff: relatório mid-core](https://gameindustrylibrary.com/documents/liftoff-midcore-gaming-apps-report-2023/read)
- [Meio & Mensagem: Newzoo 2025](https://www.meioemensagem.com.br/marketing/industria-global-de-games-atingira-us-1888-bi-em-2025) · [KOCCA: Sensor Tower Brasil e LATAM](https://www.kocca.kr/global/2024_1%2B2/sub03_01.html) · [Correio da Manhã: mercado de R$ 13 bi](https://www.correiodamanha.com.br/economia/2026/04/278946-mercado-de-games-movimenta-rs-13-bilhoes-no-brasil-e-amplia-participacao-global.html)
- [Preços de LLM (AnotherWrapper)](https://anotherwrapper.com/tools/llm-pricing/gpt-5-mini-2025-08-07/gemini-2.5-flash) · [Flash-Lite vs GPT-5 mini](https://anotherwrapper.com/tools/llm-pricing/gemini-2.5-flash-lite/gpt-5-mini-2025-08-07) · [Invideo: preço de imagem por modelo (ago/2026)](https://invideo.io/blog/ai-image-model-pricing/)
- [RevenueCat: Small Business Program](https://revenuecat.com/blog/engineering/small-business-program) · [SplitMetrics: taxas das lojas](https://splitmetrics.com/blog/google-play-apple-app-store-fees/) · [Contabilidade Zen: tributação de jogos 2026](https://www.contabilidadezen.com.br/blog/dev-jogos-tributacao-publicacao-2026/) · [Solução de Consulta Cosit 185/2025](https://rota.apet.org.br/wp-content/uploads/2025/09/SC-Cosit-no-185-2025.pdf)
- [Poder360: ECA Digital em vigor](https://www.poder360.com.br/poder-governo/eca-digital-entra-em-vigor-nesta-3a-feira-entenda-o-que-muda/) · [MJSP: Nota Técnica 55/2026 sobre loot boxes](https://www.gov.br/mj/pt-br/assuntos/noticias-1/mjsp-pede-a-anpd-que-monitore-jogos-eletronicos-com-caixas-de-recompensa-que-nao-implementaram-verificacao-de-idade/NotaTcnican55.pdf) · [Canaltech: impacto nos jogos](https://canaltech.com.br/games/lei-felca-estreia-causando-alvoroco-e-ja-mexe-com-lol-fortnite-e-gta/)
- [OctoAI: Latitude reduz custo em 5×](https://octo.ai/blog/latitude-games-lowers-costs-by-5x-and-unlocks-new-experiences-with-mixtral) · [CoreWeave: AI Dungeon](https://www.coreweave.com/blog/ai-dungeon-powering-text-adventure-with-the-industrys-leading-inference-service) · [Dealroom: Latitude](https://dealroom.co/companies/latitude-1-1/) · [Hidden Door: seed](https://www.hiddendoor.co/blog/announcing-series-seed/) · [80.lv: pré-seed do Hidden Door](https://80.lv/articles/hidden-door-nets-usd2-million-for-social-ai-narrative-platform/)
- [Shacknews: Friend's Pass](https://www.shacknews.com/article/143192/split-fiction-friend-pass-details) · [Insider Gaming: It Takes Two, 20 milhões](https://insider-gaming.com/split-fiction-is-on-course-to-outsell-it-takes-twos-20-million-copies/)

*Ressalva:* vários benchmarks vêm de blogs de fornecedores e de datas mistas (2022–2026). Os preços de API mudam com frequência. Os números são ordens de grandeza para decidir, não previsão.

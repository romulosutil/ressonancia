# Modelo de negócio — Ressonância 0.3.0

28/10/2026 · Visão de produto (PM) · Complementa [Jornada 0.3.0](jornada-0.3.0.md) §4 e §7 e o [GDD §13](../game_design_document.md#13-modelo-de-negócio-e-expansão).

Marcas: **D** direção definida, **B** regra padrão sem validação, **T** hipótese a testar, **F** futuro fora deste APK. Este documento é desenho de produto. **Não há cobrança, publicação em loja, SDK de anúncio nem telemetria remota nesta etapa**, e nada aqui foi simulado, compilado ou jogado em aparelho. Todo número de receita é cenário com fórmula, não previsão. Itens marcados **(a verificar)** dependem de política, lei ou mercado que não foram conferidos nesta análise e não são aconselhamento jurídico.

## 0 Resumo

1. **Base gratuita completa; ninguém compra força.** Quem paga compra conteúdo conhecido (mundo, herói), aparência ou conveniência de tempo. Cartas vendidas são **alternativas** (sidegrades) a preço uniforme.
2. **Uma moeda só, o Diamante**, ganha jogando. Anúncio e dinheiro real entram depois como *aceleradores*, nunca como requisito.
3. O ralo real de Diamantes hoje são **6 cartas**. Com os números B, quem não paga zera o catálogo em 2–3 jornadas, e ali o Diamante perde sentido. A economia é limitada pela **profundidade de ralos**, não pela taxa de ganho.
4. Principal ajuste B recomendado: **a carta ganha na rota (pântano/Sentinela) deixa de ser desbloqueio permanente e vira empréstimo de jornada (T)**, o que evita contar a mesma carta duas vezes. Os ganhos por luta (5/10/25/+20/+10) e o preço 40 **ficam**.
5. No APK 0.3.0 entram só: ganho com idempotência, loja de cartas, saldo e a interface interna `BonusOfferPolicy` sem botão visível.

## 1 Tese do modelo

### 1.1 Quem paga, por quê

| Perfil | O que quer | Como monetiza | Observação |
|---|---|---|---|
| Maioria que não paga | Jogar de graça com o parceiro, sem barreira | Anúncio recompensado (F), recomendação a amigos | Em jogo cooperativo ela é o **motor de aquisição**: cada jogador precisa de um parceiro. Cortá-la corta o convite. |
| Dupla regular | Mais aventuras para jogar juntos | Compra direta de mundo/herói (F) | Maior ticket; empréstimo ao convidado é T (GDD §13). |
| Estilista/colecionador | Expressar identidade, ser visto pelo parceiro | Cosméticos (F) | Cosmético é visível ao parceiro na Ponte, o que é raro em PvE solo. |
| Impaciente | Pular o ritmo de desbloqueio | Pacote de Diamantes (F) | Só tem demanda com catálogo grande (ver §2.7). |
| Interessado no mestre generativo | Aventura variada | Super Mestre (T/F) | Custo de IA por dupla ativa; ver [análise 05](../analises/05-revisao-design-e-negocio.md). |

### 1.2 Pilares de receita, em ordem de potencial na maturidade

| # | Pilar | Papel | Prontidão | Marca |
|---|---|---|---|---|
| 1 | Compra direta de **mundo/herói** | Maior ticket, lógica de consumo mais limpa ("pago, tenho o conteúdo") | Depende de produção do 2º mundo | F |
| 2 | **Cosméticos** (molduras de carta, variantes, skins de herói, efeitos de Ponte) | Receita sem risco de equilíbrio; usa Diamante ou compra direta | Precisa de arte e de espaço na loja | F |
| 3 | **Anúncio recompensado** | Única forma de monetizar quem nunca paga | Precisa de SDK, consentimento, rede | F |
| 4 | **Pacote de Diamantes** | Atalho de tempo; derivado de haver o que comprar | Só faz sentido com catálogo grande | F |
| 5 | **Super Mestre** (assinatura) | Receita recorrente, mas com custo variável por dupla | Depende de servidor e de piloto próprio | T/F |

Diferença em relação ao esboço do autor: **anúncio sobe acima do pacote de Diamantes**. Com cartas que se ganham em poucas jornadas, ninguém precisa comprar Diamantes; o anúncio ao menos monetiza a atenção de quem não paga.

### 1.3 Por que essa ordem, para PvE cooperativo mobile no Brasil

- **Poder de compra e ticket baixo.** Premissa qualitativa: o ARPU tende a ser menor que em mercados de renda alta e o público tem muitos aparelhos de entrada e dados limitados **(a verificar com dados de loja/AdMob)**. Isso favorece itens pequenos e Pix (preferência do autor, GDD §13), e torna anúncio e pacote grande menos rentáveis do que parecem.
- **Sem PvP, sem ranking.** Não há status competitivo para vender. Valor está em conteúdo novo (pilar 1) e em aparência visível ao parceiro (pilar 2).
- **Offline-first é ativo.** O jogo roda sem rede. Anúncio e compra exigem conexão, então são camadas opcionais e a ausência delas não pode degradar a base.
- **Assinatura é a mais arriscada.** A [análise 05](../analises/05-revisao-design-e-negocio.md) mostra que o subsídio de IA às duplas gratuitas pode consumir a receita do passe. Fica por último.
- **Economia como atrito de convite.** Coop depende de o amigo entrar. Qualquer barreira de pagamento no caminho do parceiro derruba o loop viral.

### 1.4 O que NÃO é vendido

| Item | Por quê | Alternativa |
|---|---|---|
| Dano, Vida, Guarda, Centelha, bônus de bênção, Elo, nível | "Não vender força" (D); bênçãos e nível são progressão de jornada | Nenhuma |
| Cartas **estritamente melhores** | Quebra a promessa de alternativa | Cartas com troca explícita (§1.5) |
| Slots extras de deck, ação ou posição extra | GDD §13: deck 12 e 3 cópias preservados | Nenhuma |
| Energia/estamina/tempo de espera | Bloqueia repetição de luta e a coop ("sem energia para repetir derrotas", análise 05) | Nenhuma |
| Reviver, "continuar" pago, pular ato | Monetiza a falha; repetir luta é grátis | Nenhuma |
| Rerrolar bênçãos com Diamantes | Compra de vantagem e atrito no voto da dupla | No máximo 1 rerrolagem **grátis** por jornada (T) |
| **Caixas de sorteio / aleatoriedade paga** | Compra direta e conteúdo conhecido já são D. Risco regulatório e reputacional | Loja determinística |
| Passe sazonal/FOMO, "oferta limitada" falsa | Pressão que não combina com a proposta | Catálogo estável |

**Caixas de recompensa (a verificar).** Em termos gerais: a Google Play exige, para itens virtuais aleatórios comprados, a divulgação prévia das probabilidades; no Brasil há legislação recente sobre proteção digital de crianças e adolescentes que, segundo o que se noticiou, restringe caixas de recompensa em jogos acessíveis a menores (Lei 15.211/2025, "ECA Digital"; conferir texto, vigência e alcance), além do Código de Defesa do Consumidor e da classificação indicativa. A decisão de produto é **não ter aleatoriedade paga**, o que evita o problema. Sorteios **gratuitos** (as 3 bênçãos sorteadas por seed) não envolvem compra.

### 1.5 Regras de oferta (sidegrade)

1. **Preço uniforme:** toda carta alternativa custa o mesmo (40), para que preço nunca sinalize poder.
2. Cada carta vendável declara no catálogo `alternativeTo` e `tradeoffText` ("Troca: ganha X, perde Y") e a loja os mostra.
3. Comunicar "alternativa", **não** "sem vantagem": o GDD §13 proíbe prometer ausência de vantagem sem demonstrá-la. Demonstrar = simulação de paridade (T): mediana de turnos e Vida perdida com cada carta nova vs. deck base dentro de uma tolerância a definir.
4. Nenhuma carta nova usa efeito que o motor já não resolva; o bot usa a mesma prévia (jornada §3).
5. Compra de cosmético nunca altera texto de regra, ícone de função nem legibilidade de rank/dono (GDD §13).

## 2 Economia de Diamantes

### 2.1 Uma moeda ou duas?

| Opção | A favor | Contra |
|---|---|---|
| **Só Diamante** (recomendada) | Tela simples (360×640 sem scroll), um saldo, uma regra; sem ralo para a moeda "fácil" | Mistura ganho, anúncio e dinheiro num saldo (mitigado por livro-razão com origem) |
| Ouro (mole) + Diamante (duro) | Separa grind de itens premium | Ouro não teria ralo: sem consumíveis, sem energia, sem rerrolagem paga. Moeda sem uso é ruído |

**Decisão (B):** Diamante único, com **livro-razão interno** que marca a origem de cada crédito (`GAME`, `AD`, `PURCHASE`, `ADJUST`). A origem não aparece na UI, mas permite auditoria, reembolso e métricas. Reavaliar moeda mole só quando existirem consumíveis ou ralos de frequências diferentes (T). Diamante **não compra mundo nem herói** (GDD §13.1: eles seguem compra direta).

### 2.2 Fontes

| Fonte | Valor | Marca | Observação |
|---|---|---|---|
| Luta comum | 5 | B (manter) | Vitória confirmada |
| Elite | 10 | B (manter) | Sentinela Ancestral |
| Kael | 25 | B (manter) | |
| Jornada concluída | +20 | B (manter) | Uma vez por `journeyId` |
| Opção "Escoltar a caravana" | +10 | B (manter) | Soma-se à luta |
| Primeira vitória (única no perfil) | +10 | T | Única; usar `VictoryProgress` ou equivalente da jornada |
| Primeira "Em uníssono" (única) | +10 | T | Reforça o coop |
| Primeira vitória do dia | +5 | T, **não entra no 0.3.0** | Primeiro medir D1/D7 de base |
| Anúncio após resultado de luta | +5 | F | Constante declarada, não usada |
| Anúncio após fim de jornada | +15 | F | Idem |
| Compra com dinheiro | pacotes (§4) | F | |

Regras: repetir luta **não** paga de novo (mesmo ID de vitória); recomeçar a jornada cria novo `journeyId` e paga de novo por nó novo; abandonar no meio paga o que foi vencido (a vitória já foi confirmada).

### 2.3 Ralos

| Ralo | Preço | Marca | Observação |
|---|---|---|---|
| Carta alternativa (3 cópias) | 40 | B (manter) | Preço uniforme |
| Primeira carta do perfil | 20 | T | Garante a primeira compra possível no mercador do ato 3 |
| Cosmético simples (moldura, efeito de Ponte) | 60–100 | F | Faixa de hipótese; precisa de arte |
| Cosmético de herói (skin) | 150–250 | F | Pode também ter versão exclusiva em dinheiro |
| Rerrolagem de bênção | — | Não | Ver §1.4 |
| Reviver/continuar | — | Não | Ver §1.4 |

### 2.4 Curva de ganho por jornada (números B atuais)

| Rota (ato 2 + ato 4) | Luta ato 1 | Ato 2 | Ato 4 | Kael | Jornada | **Total** |
|---|---|---|---|---|---|---|
| Caravana + Sentinela | 5 | 5+10 | 10 | 25 | 20 | **75** |
| Caravana + Ravinas | 5 | 5+10 | 5 | 25 | 20 | **70** |
| Pântano + Sentinela | 5 | 0 | 10 | 25 | 20 | **60** |
| Pântano + Ravinas | 5 | 0 | 5 | 25 | 20 | **55** |

Média das quatro rotas: **65 por jornada**. Observações:

- **70% do ganho (45 de 65) vem no último nó.** Quem desiste antes do Kael recebe pouco (≈20). Para a primeira sessão isso importa: no mercador do ato 3 o jogador tem 5 a 20 Diamantes e **não consegue comprar nada** (preço 40). Daí a proposta do preço de 20 para a primeira carta e das duas conquistas únicas.
- **Caminho de rota vs. economia.** A rota "Pântano + Sentinela" paga menos Diamantes que as demais, mas dá duas cartas (spec atual). Cartas livres valem 40 cada, então a rota de menor Diamante vira a mais rica (60 + 80 = 140 contra 70 de Caravana + Ravinas). A escolha da rota deve ser de jogo, não de economia.

### 2.5 Tempo para liberar as 6 cartas novas

Cálculo determinístico sobre a média de 65 por jornada, **não** simulação; jornada ≈ 25–35 min (T, não medido). Cartas acumuladas ao fim de cada jornada:

| Cenário | J1 | J2 | J3 | J4 | Completa em |
|---|---|---|---|---|---|
| Spec atual (rota dá carta permanente, preço 40, sem 1ª oferta) | 2 | 5 | 6 | — | **3 jornadas (≈1,5 h)** |
| **Recomendado**, sem anúncio, sem pagar | 2 | 4 | 5 | 6 | **4 jornadas (≈2–2,5 h)** |
| Recomendado, com anúncio (+20 por jornada, ver §3) | 3 | 5 | 6 | — | **3 jornadas (≈1,5–2 h)** |
| Recomendado, pagante (2 × pacote de R$ 9,90) | 6 | — | — | — | **1ª sessão** |

Detalhe do "Recomendado, sem anúncio": ganho J1 = 65 + 20 (conquistas únicas) = 85; compra 1ª carta por 20 e outra por 40, sobram 25; J2 = 25 + 65 = 90, 2 cartas, sobram 10; J3 = 75, 1 carta, sobram 35; J4 = 100, 1 carta, completa. Quem joga só com Rhen (3 cartas) completa em **2 jornadas**. O pagante gasta 220 Diamantes (240 menos o desconto da primeira carta), ou seja, dois pacotes do tipo de 130.

**Leitura:** quem não paga e nunca vê anúncio completa tudo em 2–2,5 h. Anúncio economiza cerca de uma jornada (≈25%). É sinal de que o anúncio, com ganho moderado, **não** distorce a progressão, mas também de que o catálogo acaba rápido.

### 2.6 Os números B de jornada §4 estão certos?

| Parâmetro | B atual | Recomendação | Motivo |
|---|---|---|---|
| Luta comum 5 / elite 10 / Kael 25 | — | **manter** | Legíveis, múltiplos de 5, ~1,6 carta por jornada só com Diamantes (65/40) |
| Jornada concluída +20, caravana +10 | — | **manter** | Mesmo motivo; testar em piloto antes de mexer |
| Preço da carta 40 | 40 | **manter**, uniforme | Preço fixo não sinaliza poder; futuras cartas custam 40 também |
| Carta da rota (pântano/Sentinela) | desbloqueio permanente de 1 entre 2 | **empréstimo de jornada (T)**: a carta fica disponível na seleção de deck até o fim da jornada e aparece na loja marcada "Testada" | Evita inflação (a rota pagava 40 de valor, quase igual aos Diamantes do ato). Funil: testar, depois comprar. **Decisão do autor**, pois altera o texto de jornada §2 |
| Se o autor mantiver permanente | — | Não somar Diamantes extras a essas rotas; se não houver cartas bloqueadas, converter em +20 | Evita recompensa "morta" |
| Primeira carta do perfil | 40 | **20 (T)** | Habilita a primeira compra já no mercador do ato 3 (caravana + 1ª vitória = 30 ≥ 20) |
| Conquistas únicas | não existem | **+10 primeira vitória, +10 primeira "Em uníssono" (T)** | Mitiga a concentração no último nó |
| Primeira vitória do dia +5 | — | **adiar** | Não ajustar retenção antes da linha de base |

Com **todos** os números em catálogo, estes valores são tabelas, não código. Reexecutar este cálculo (e uma simulação de ritmo) a cada mudança de catálogo.

### 2.7 Profundidade de ralos (o limite real)

- Depois que as 6 cartas são compradas, o saldo cresce ~65 por jornada **sem uso**. Diamante parado = anúncio inútil, pacote inútil, moeda sem sentido.
- Regra de produto (T): **só ativar anúncio por Diamantes quando houver ralo relevante** (`BonusOfferPolicy` não oferta se o perfil não tem nada a comprar) e **só vender pacote quando o tempo de esvaziar o catálogo sem pagar for ≥ ~8–10 jornadas**. Para isso o catálogo de cartas+cosméticos precisa crescer; é a alavanca, não a taxa de ganho.
- Consequência: no 0.3.0, o catálogo curto é **bom para o piloto** (testadores veem tudo), mas **não valida o modelo de longo prazo**.

## 3 Anúncio recompensado (F)

Implementação no 0.3.0: **nenhuma** (sem botão, sem SDK, sem rede, sem texto de placeholder). Aqui só o desenho.

| Item | Regra |
|---|---|
| Onde | Tela de **resultado** de luta vencida e **fim de jornada**. Nunca no combate, entre inimigos, no mercador, na derrota, no voto de rota nem antes de "Repetir/Recomeçar" |
| Ordem | A recompensa-base já está creditada e visível; abaixo do botão principal "Continuar" aparece a oferta secundária ("Assistir e ganhar +N Diamantes") |
| Valor (T) | Luta comum/elite: +5 · Fim de jornada: +15 · valor **fixo e informado antes**; sem "dobrar" para não escalar com Kael |
| Teto diário (T) | 2 ofertas por dia, coerente com GDD §13.1 |
| Solo e dupla no mesmo aparelho | Um perfil, um bônus; a oferta aparece **uma vez** por resultado, não por herói |
| **Dupla remota** | **Só o espectador recebe** (cada aparelho tem seu perfil). Ninguém precisa assistir. A oferta só aparece no **fim da jornada** (sem voto pendente do parceiro), para o anúncio de um não segurar o outro. "Os dois ganham" fica T: exige validação entre aparelhos e cria pressão social |
| Sem preenchimento | O botão **não aparece** (ou fica oculto); nenhum erro, nenhuma perda da recompensa-base; não consome o teto diário; registra `no_fill` |
| Validação | Bônus só após confirmação válida do SDK (verificação no servidor é F); `grantId` idempotente derivado do ID da vitória; retomada não duplica |
| Oferta suspensa | Perfil sem ralo relevante (§2.7), menor de idade sem consentimento adequado **(a verificar)**, modo sem rede |
| Fora do escopo | Compra para remover anúncio, anúncio intersticial, banner, anúncio obrigatório |

### 3.1 Receita: apenas fórmula e sensibilidade

```
Receita_anúncio/dia = DAU × ofertas_vistas/DAU × aceite × conclusão × eCPM / 1.000
```

`ofertas_vistas` é limitado por teto diário e pelo `fill`. O **eCPM do Brasil não é conhecido** aqui. A tabela abaixo é só aritmética com pontos arbitrários, a substituir pelo valor observado:

| Impressões concluídas por DAU | eCPM = R$ 10 | R$ 20 | R$ 40 |
|---|---|---|---|
| 0,3 | R$ 0,003 / DAU | R$ 0,006 | R$ 0,012 |
| 0,6 | R$ 0,006 | R$ 0,012 | R$ 0,024 |
| 1,0 | R$ 0,010 | R$ 0,020 | R$ 0,040 |

Pontos de leitura: com o ARPDAU de anúncio nessa ordem de grandeza, mil DAU rendem de poucos a algumas dezenas de reais por dia. **Anúncio não sustenta sozinho a produção**; seu papel é complementar. O critério de sucesso é o grupo com oferta **não** perder retenção nem progresso frente ao grupo sem oferta (GDD §13.1), e não maximizar visualizações.

## 4 Pacotes pagos (F)

### 4.1 Faixas em reais (hipóteses de teste, não preço aprovado)

| Pacote | Diamantes | Preço | Diamantes por R$ |
|---|---|---|---|
| Faísca | 60 | R$ 4,90 | 12,2 |
| Brasa | 130 | R$ 9,90 | 13,1 |
| Chama | 360 | R$ 24,90 | 14,5 |
| Sol | 800 | R$ 49,90 | 16,0 |

- Bônus de volume modesto (até ~30%), sem etiquetas "melhor valor" enganosas.
- **Oferta de primeira compra (T):** 1×, anunciada com o que contém e quando acaba, p. ex. Brasa com 130 → 160 Diamantes. Sem relógio regressivo, sem repetição agressiva.
- Valores de Diamantes são múltiplos práticos de preços de ralo (20/40/60) para não deixar **saldo encalhado** que obrigue nova compra.
- Compra de valor alto exige confirmação com saldo final visível; sem pré-seleção; reembolso/restauração explicados.

### 4.2 Receita: fórmula

```
Receita_líquida = instalações × conversão × ticket médio × (1 − taxa da loja) × (1 − tributos) − reembolsos
```

Taxa e tributos variam (a verificar); o fator 0,76 usado em análises anteriores é hipótese histórica. Com catálogo de 6 cartas, o pagante gasta **cerca de R$ 20** para esgotar o catálogo; o pacote de Diamantes **não** é fonte relevante até haver cosméticos e catálogo maior (§2.7).

### 4.3 Evitar padrões enganosos (regras)

Sem aleatoriedade paga, sem escassez falsa, sem contagem regressiva artificial, sem esconder preço real em moeda virtual (mostrar sempre quanto custa em R$ o pacote antes de gastar), sem pop-up de compra durante luta, sem compra por toque único sem confirmação, sem pressão no voto da dupla.

### 4.4 Google Play Billing (a verificar)

Em geral, bens digitais dentro de apps distribuídos pela Google Play precisam usar o sistema de cobrança da loja, e há programas de cobrança alternativa conforme região. **Conferir:** obrigação atual no Brasil, suporte a Pix pelo sistema da Play (relevante para a preferência do autor pelo Mercado Pago, GDD §13), faixa de taxa aplicável, regras para moeda virtual consumível, restauração de compras sem conta própria (a coleção é por aparelho) e direito de arrependimento/reembolso no CDC.

## 5 Funil e métricas

### 5.1 Funil

| Etapa | Pergunta | Métrica |
|---|---|---|
| Ativação | Terminou a primeira luta? | % que conclui ato 1 |
| Profundidade | Vai até o fim? | % que chega ao ato 5 (**Kael**), % que vence Kael, abandono por ato |
| Hábito | Volta? | **D1/D7** (por testador no piloto), jornadas por sessão, dias ativos |
| Loja | Descobre e usa? | Visitas por sessão (início vs. mercador), tempo até a 1ª compra, taxa de compra |
| Coleção | Progride? | Cartas liberadas por jornada; % com catálogo completo |
| Deck | Usa o que desbloqueou? | % de lutas com carta nova no deck; mudou o deck antes da luta |
| Anúncio (F) | Aceita? | Ofertas, aceite, conclusão, sem preenchimento, abandono pós-oferta |
| Receita (F) | Quanto por jogador ativo? | **ARPDAU = ARPDAU_compra + ARPDAU_anúncio**; conversão, ARPPU, reembolso |
| Saúde da economia | Está inflando? | Saldo mediano, jornadas com saldo ≥ 40 sem gasto, ganho/hora |

No piloto manual com poucos testadores, D1/D7 e conversão **não são taxas de mercado**: servem como linha do tempo individual. Sinais de iteração (T), no tom do GDD: a maioria dos testadores abre a loja, compra uma carta na 1ª sessão e inicia uma 2ª jornada. Metas numéricas só depois de dados.

### 5.2 O que instrumentar já no relatório local (JSON offline, sem rede)

Campos novos no relatório exportável, derivados do livro-razão e do save; **nenhum dado pessoal, nenhum envio automático**.

| Campo | Conteúdo |
|---|---|
| `appVersion`, `rulesetId`, `contentVersion`, `economyCatalogueVersion` | Para comparar rodadas |
| `activeDays[]`, `sessionCount`, `firstOpenDate` | Base para D1/D7 locais |
| `journeys[]` | `journeyId`, modo, heróis, rota, atos concluídos, resultado, duração, turnos por luta |
| `ledger[]` | `entryId`, `kind`, `amount`, `origin`, `journeyId`, `nodeId`, `balanceAfter` |
| `shop` | `opens[{origin: home|merchant, balance}]`, `purchases[{cardId, price, balanceAfter, journeyIndex}]` |
| `decks[]` | por luta: cartas escolhidas, se mudou do último, cartas novas em uso |
| `blessings[]` | oferecidas e escolhidas |
| `bonusOffer` | `evaluated`, `result: "none"` (a política 0.3.0 nunca oferta) |

Isso permite, no piloto, medir tempo até a 1ª compra, ritmo de desbloqueio e uso do deck **sem** SDK.

## 6 O que entra no APK 0.3.0

### 6.1 Tabela

| Item | Marca | 0.3.0 | Depois |
|---|---|---|---|
| Ganho de Diamantes por luta/elite/Kael/jornada/caravana | B | Sim | Calibrar |
| Idempotência por ID de vitória | D | Sim | — |
| Loja de cartas + saldo + confirmação | D | Sim | — |
| Preço uniforme 40; 1ª carta 20; 2 conquistas únicas | B/T | Sim (valores no catálogo) | Ajustar |
| Carta da rota por empréstimo | T | Sim, se o autor aceitar; senão permanente (§2.6) | Medir |
| Relatório local com campos de economia | D | Sim | — |
| `BonusOfferPolicy` (interface) + `NoBonusOfferPolicy` | D | Sim, **sem UI** | — |
| Primeira vitória do dia | T | Não | Após D1/D7 |
| Paridade de cartas por simulação | T | Teste de catálogo + sim. de ritmo | Piloto humano |
| SDK e botão de anúncio recompensado | F | **Não** | Piloto |
| Compra de Diamantes e cobrança | F | **Não** | Piloto comercial |
| Cosméticos na loja | F | Não (só `ShopItemKind` extensível) | Próximo ciclo |
| Mundo/herói pagos | F | Não | Após o 2º mundo |
| Super Mestre | T/F | Não | Piloto próprio |
| Telemetria remota | F | **Não autorizada** | — |

### 6.2 Requisitos para os trabalhadores de desenvolvimento

1. **Catálogo central** (`EconomyCatalogue`, versionado): ganhos por `RewardKind`, preço de carta, preço da 1ª carta, conquistas únicas, constantes de anúncio (declaradas, não usadas). Prévia, bot, loja e UI leem dali. **Teste:** nenhum literal `5/10/25/40/20` de economia fora do catálogo.
2. **Livro-razão** em `ressonancia_collection_v1.json` (já em jornada §1.5): somente anexa; `entryId` determinístico, p. ex. `reward:{journeyId}:{nodeId}:{kind}` e `oneoff:{achievementId}`. Crédito repetido com o mesmo `entryId` é **no-op**. Saldo derivado (ou em cache validado). Origens `GAME|AD|PURCHASE|ADJUST`; só `GAME` é usada. Escrita atômica.
3. **Reconciliar ao retomar:** como o save da aventura e a coleção são arquivos distintos, ao abrir comparar vitórias confirmadas no save com o livro-razão e creditar o que falta (idempotente). Matar o processo entre as duas escritas não pode perder nem duplicar.
4. **Repetir luta não paga**; recomeçar jornada gera novo `journeyId` e paga por nó novo. Teste: ganho por minuto de repetir ato 1 não excede o de jornada completa de forma relevante (anti-grind).
5. **Compra atômica:** um único commit grava débito + desbloqueio (+ marca de 3 cópias); saldo nunca negativo; carta já possuída não é recomprada; confirmação mostra saldo final.
6. **`BonusOfferPolicy`**, em Kotlin, no módulo do app, sem dependência de SDK:
   ```kotlin
   interface BonusOfferPolicy {
       fun offerFor(result: ConfirmedResult, profile: ProfileSnapshot): BonusOffer?
   }
   data class BonusOffer(val grantId: String, val source: BonusSource, val amount: Int)
   object NoBonusOfferPolicy : BonusOfferPolicy { override fun offerFor(...) = null }
   ```
   `grantId` derivado do ID de vitória. A tela de resultado chama a política e **só renderiza algo se retornar não nulo**; no 0.3.0 nunca retorna. Teste: a UI não mostra elemento de anúncio; manifesto e Gradle sem dependência/permissão de anúncio.
7. **Catálogo de cartas vendáveis** exige `alternativeTo`, `tradeoffText` e `price == cardPrice`; teste de validação do catálogo. Nenhum caminho próprio do bot para dano (jornada §3).
8. **Loja:** efeito por rank, herói dono, preço, saldo, etiqueta "Alternativa"; sem relógio, sem "oferta limitada", sem preços em moeda dupla, sem saldo negativo.
9. **Dupla remota:** a economia é **local ao aparelho**; o servidor da sala não conhece Diamantes. Cada aparelho credita a si mesmo a partir da vitória confirmada (mesmo `journeyId`). O deck de cada herói usa a coleção do aparelho do seu jogador. Protocolo novo declara compatibilidade (jornada §1.4).
10. **Relatório:** campos de §5.2; versão do catálogo registrada.
11. **Coleção e backup do Android:** decidir se `ressonancia_collection_v1.json` entra no backup automático (T); relevante quando houver compra real.

## 7 Riscos e mitigações

| Risco | Sinal | Mitigação |
|---|---|---|
| **Percepção de pay-to-win** | Jogador diz que carta paga "é melhor" | Preço uniforme, `tradeoffText`, simulação de paridade, comunicar "alternativa" e não "sem vantagem" |
| **Inflação / catálogo esgotado** | Saldo parado, 6 cartas em ≤3 jornadas | §2.7: cosméticos e mais cartas antes de anúncio/pacote; `BonusOfferPolicy` sem ralo não oferta |
| **Rota de maior valor dominante** | Todos escolhem pântano+Sentinela | Empréstimo de jornada; revisar após o piloto |
| **Atrito na coop** | Parceiro espera o outro assistir | Fim de jornada apenas na dupla remota; só o espectador ganha; ninguém é obrigado |
| **Anúncio degrada a base** | Queda de retenção no grupo com oferta | Comparar com grupo sem oferta (GDD §13.1); teto diário; sem oferta na derrota |
| **Economia por aparelho, sem conta** | Desinstalar perde Diamantes/cartas; compra real sem restauração | Antes de vender: restauração, backup, ou conta (F); não vender nada permanente sem isso |
| **Adulteração local** | Arquivo editado em dispositivo com root | Aceitável no piloto sem dinheiro real; validação no servidor antes de F |
| **Relógio local** | Teto diário burlável | Sem teto diário no 0.3.0; servidor/monotonic em F |
| **Política/lei** | Reprovação de loja, multa, má reputação | Sem aleatoriedade paga; consentimento e faixa etária **(a verificar)**; revisão jurídica antes de qualquer cobrança |
| **Dependência de anúncio para progredir** | Pesquisa mostra que sem anúncio fica lento | Gate: não-pagante sem anúncio completa em 2–2,5 h (§2.5), sem barreira |
| **Custo de IA** | Assinatura não cobre duplas gratuitas | Fica por último; análise 05 |

## 8 A verificar

1. Obrigação de Google Play Billing para Diamantes/itens digitais; Pix na Play; programas de cobrança alternativa e taxas no Brasil (§4.4).
2. Regras da Play para itens aleatórios pagos e exibição de probabilidades; Lei 15.211/2025 (ECA Digital) e caixas de recompensa; classificação indicativa; Código de Defesa do Consumidor (arrependimento/reembolso).
3. Políticas de anúncios para público que inclui menores (Families, consentimento, LGPD); [requisitos de anúncios recompensados do AdMob](https://support.google.com/admob/answer/7313578?hl=en).
4. eCPM de anúncio recompensado no Brasil, conversão e ARPPU reais (nenhum valor aqui é dado de mercado).
5. Duração de jornada (25–35 min) e distribuição de rotas (hipótese de 4 rotas igualmente prováveis).
6. Tributação e fator líquido (0,76 é hipótese histórica).

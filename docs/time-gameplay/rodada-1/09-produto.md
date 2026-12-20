# 09 · Produto e modelo de negócio (rodada 1, diagnóstico)

20/12/2026 · Trabalhador **produto**. Somente leitura: nada foi compilado, jogado ou medido. Valores de mercado citados são referências gerais do setor, marcados **(a verificar)**.

## (a) Diagnóstico

**1. O que se lança na prática é um card RPG solo com bot, não um co-op.** O release não tem `INTERNET`, e a dupla remota só existe no debug. "Passe o aparelho" serve como modo de sofá ocasional, mas não puxa aquisição. O modelo 0.3 (§1.1) põe o parceiro como "motor de aquisição", e esse motor não está no produto. Comparação honesta: roguelites de cartas solo (Slay the Spire, Monster Train, Path of Champions) e jogos de tabuleiro digitais com *pass-and-play* (Spirit Island, Sentinels, Gloomhaven digital). Esses últimos vendem jogo e expansões com preço, não moeda.

**2. O meta-loop está desligado no Alpha.** Em `RessonanciaViewModel.testLoanedCardsFor` aparece "Em release fica sempre ligado": toda jornada empresta todas as técnicas do ruleset. Na build que os testadores jogam, Diamantes, loja e "escolher um estilo pela escassez" (eras §2.3) não mudam nada. Parte do "vazio" é isto: falta meta entre jornadas, e não só profundidade no turno.

**3. A fração grátis vigente saiu da faixa, e o teste não percebe.** O `AchievementCatalogueTest`/`FreeFractionTest` mede `r` na loja `5.0-J.2` (`shopCost()` tem J.2 como padrão). A loja vigente é a `5.0-J.4`: J.2 + 18 técnicas, 25 cartas, logo C = 20 + 24×40 = 980 ◆. Com P(Presente) = 90, **r ≈ 0,09**, contra a faixa D de 0,25–0,35. Isto vem da leitura do código e precisa ser confirmado. Hoje passa despercebido porque o empréstimo universal (item 2) esconde o efeito.

**4. A economia por descoberta é finita por desenho.** P total ≈ 90 (Presente) + 155 (Voltéria), sem fonte renovável. Funciona como bússola de exploração, mas não sustenta pacote de Diamantes. O próprio modelo 0.3 §2.7 exige ≥ 8–10 jornadas para esvaziar o catálogo antes de vender pacote.

**5. O esforço foi para o polimento, não para o loop.** Desde 27/11, cerca de 25 entregas do roadmap são de VFX, diorama, tipografia, desempenho no S25 Ultra e Play Console. A única resposta de gameplay ao "vazio", a Quebra em Dupla (`5.0-J.5`), está parada em DQ-1..4. Desde 28/10 houve uma sessão humana confirmada (build 67), e nenhuma métrica dela foi registrada.

**6. Não dá para medir retenção.** O `PlaytestReport` é por aventura e por combate. Os campos de produto do modelo 0.3 §5.2 (`activeDays`, `sessionCount`, `firstOpenDate`, `journeys[]` com abandono, `shop.opens`) **não existem** no código. O envio é manual e só cobre 8 contas.

## (b) Veredito sobre o modelo de negócio

**Funciona se**, com quatro condições:

1. **O núcleo reter antes de vender.** Todos os pilares dependem de a pessoa querer *mais*: o herói ou mundo pago, e também a técnica-sidegrade, que só vale algo se o deck mudar o jeito de jogar. Sem D7 mensurável, nenhuma oferta é testável.
2. **O Diamante for tratado como moeda de progresso, não de receita.** Pacote de Diamantes e anúncio que dê moeda saem do plano enquanto P/C for finito. A receita vem de **compra direta de herói/mundo como produto não consumível**: tem ticket conhecido, combina com *pass-and-play* premium e a Play Billing pode restaurar o direito pela conta Google sem conta própria (a verificar).
3. **O co-op for reposicionado** como diferencial de experiência, não como canal de aquisição, até existir remoto público. Se o remoto nunca sair, a tese de crescimento por convite cai.
4. **Houver restauração e backup antes de qualquer cobrança.** Hoje `allowBackup="false"` exclui `ressonancia_data`, e desinstalar perde tudo.

"Não vender força" e "sem gacha" seguem corretos e são vantagem para o público e para a lei (ECA Digital, a verificar). O risco de pay-to-win é baixo pelo desenho de paridade. O risco maior é o contrário: técnicas paritárias que parecem iguais e por isso não valem a compra.

## (c) Propostas

| Id | Problema | Mudança | Impacto | Esforço | Métrica |
|---|---|---|---|---|---|
| **PR-1** | Retenção não mensurável | Log de produto local, só de anexar, no perfil: `firstOpen`, sessões (início, fim, duração), dias ativos, jornada iniciada/concluída/abandonada **por ato**, modo (solo/dupla local/remoto), herói humano, abertura da loja e compras, deck alterado. Agregados D1/D3/D7 calculados no aparelho e postos no relatório exportado. Sem rede e sem dado pessoal | Habilita todas as outras decisões | M | % de testadores com D1/D7 legíveis no relatório |
| **PR-2** | Amostra de 8 contas e coleta passiva | Protocolo do Alpha: ampliar para **≥ 12–20 testadores** (exigência de 12 testadores por 14 dias para contas pessoais pedirem produção, a verificar), ciclo de 14 dias, pedido no app para exportar no fim da 1ª jornada e no D7, 3 perguntas fixas ("quer outra jornada?", "o que você decidiu junto com o parceiro?", "o que faltou?"). Mais 5 sessões observadas em dupla local | Dado humano em vez de simulação | P | Respostas por testador; 7/10 pedindo outra (GDD §14) |
| **PR-3** | Meta-loop desligado no release | Tirar o empréstimo universal do release. No lugar, **"Testar nesta jornada"**: 1 técnica emprestada por jornada, já previsto como T no modelo 0.3 §2.6, como funil testar → comprar. Corrigir o teste de `r` para a loja vigente e reabrir a decisão do catálogo J.4 (menos técnicas à venda ou mais P) | Diamante e loja passam a ter sentido, e o Alpha passa a testar o modelo | P | % que abre a loja na 1ª sessão; tempo até a 1ª compra; % de lutas com técnica comprada no deck |
| **PR-4** | Turno "vazio" | Fechar DQ-1..4 e adotar uma regra de decisão em dupla por luta, a Quebra ou uma alternativa do game design. Critério de produto, não só de simulação: o testador cita uma jogada combinada | É a causa-raiz do feedback | M | Relato espontâneo de cooperação; abandono por ato; turnos com ping/pedido de promoção |
| **PR-5** | Sem razão para a 3ª jornada | Metas renováveis sem moeda: **níveis de dificuldade em escada** (padrão "Ascensão") que destravam chaves próprias dentro do orçamento P, maestria por herói/técnica e Códex com % descoberto. Usa o motor existente e quase não pede arte | Rejogo sem conteúdo novo | M | Jornadas por jogador, % que inicia a 2ª e a 3ª, D7 |
| **PR-6** | Promessa desalinhada | Ficha e onboarding vendem o **solo com parceiro tático** como modo principal e a dupla local como "chame alguém para o sofá". O remoto sai da comunicação até existir | Expectativa certa e menos frustração | P | Modo escolhido na 1ª sessão; nota/comentários |
| **PR-7** | Polimento consome o ciclo | Congelar VFX, diorama, arte HD de Voltéria (P10) e desempenho acima de 60 fps no S25 Ultra. Só correção e legibilidade até o portão de D7. Teto: ~20% do esforço | Libera capacidade para PR-1..5 | P | Fatia de entregas por tipo no roadmap |
| **PR-8** | Ordem de receita | Reordenar os pilares: (1) **herói/mundo não consumível**, com Teo como primeiro teste comercial; (2) cosmético visível ao parceiro; (3) anúncio "Pista do Sino"; cortar pacote de Diamantes. Primeiro piloto de preço com intenção declarada, sem cobrança | Evita construir cobrança sem demanda | P (desenho) | Teste de compreensão da oferta (plano 0.1.18 §8) |
| **PR-9** | Perda de progresso | Política de backup do perfil (Auto Backup ou exportar/importar), resolvida antes de qualquer item pago | Pré-requisito de venda e de retenção | P–M | Reinstalações sem perda |

## (d) Ordem de prioridade das frentes

1. **Medição (PR-1, PR-2).** É barata e sem ela nada do que vem depois se prova.
2. **Profundidade de combate (PR-4).** Ataca a causa-raiz.
3. **Meta-loop de RPG (PR-3, PR-5).** Religa o modelo de negócio e dá razão para voltar.
4. **História e coesão.** Barata, só texto e ecos, e reforça a Crônica, que já é o motivo de rejogar.
5. **Conteúdo novo (Teo, depois Maia).** Só depois de um sinal de D7. É também o primeiro produto pago.
6. **Remoto.** Esforço G e custo de servidor. Decidir com dados se ele é a tese de crescimento.
7. **Polimento visual.** Congelado, exceto legibilidade.

**Cortar ou adiar:** Era do Molde (Passado) e Fenda entre eras; HD de Voltéria (P10); Super Mestre/IA; anúncio; pacotes de Diamantes; novas rodadas de paridade com 345 mil jornadas por mudança pequena (usar o portão completo só antes de pôr à venda com dinheiro real); otimização de fps acima de 60 no topo de linha.

## (e) Decisões do autor

| Id | Decisão | Quando |
|---|---|---|
| **DP-1** | Empréstimo universal no release: tirar, com "Testar nesta jornada" (PR-3), ou manter e aceitar que o Alpha não testa a economia | Antes da próxima build do Alpha |
| **DP-2** | Modo principal da proposta: solo com bot (recomendado) ou co-op | Agora; afeta ficha e onboarding |
| **DP-3** | Congelar o polimento visual até o portão de D7 | Agora |
| **DP-4** | DQ-1..4 da Quebra em Dupla, ou outra direção para o turno | Nas próximas 2 semanas, com o game design |
| **DP-5** | Tamanho do Alpha e protocolo; aceitar ou não envio remoto opcional de métricas (exige `INTERNET` e nova declaração de Segurança dos dados) | Antes de ampliar a lista |
| **DP-6** | Catálogo J.4 e `r`: reduzir as técnicas à venda ou ampliar P para voltar a 0,25–0,35 | Junto com DP-1 |
| **DP-7** | Remoto público: investir em 2027 ou cortar | Depois da 1ª leitura de D7 (cerca de 4–6 semanas) |
| **DP-8** | Ordem dos pilares de receita (PR-8), backup/restauração (PR-9), status de comerciante e revisão jurídica (Play Billing, ECA Digital) | Antes de qualquer cobrança; não bloqueia o protótipo |

**Portão sugerido (T, sinais para iterar e não metas de mercado):** com a lista ampliada, D1 ≥ 35–40% e D7 ≥ 12–15% (faixas que o setor costuma citar para jogos *midcore*, a verificar), ≥ 60% de quem começa concluindo a 1ª jornada e ≥ 50% iniciando a 2ª. Abaixo disso, a prioridade segue em PR-4/PR-5, sem conteúdo novo.

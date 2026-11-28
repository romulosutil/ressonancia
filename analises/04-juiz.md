# 04 · Parecer do Juiz: "Unison Spark" (GDD v3.0)

> **Premissa declarada:** trato o autor como um dev brasileiro indie ou solo, com orçamento próprio e sem publisher. Isso **não foi confirmado**. Se houver time ou investimento, os prazos encurtam, mas os critérios de go/no-go continuam valendo.
>
> **Método:** li o GDD e os três relatórios na íntegra, conferi na fonte as afirmações que mudam o veredito e refiz a conta de custo de IA com premissas próprias.

---

## 1. Veredito

**Vale prototipar barato o núcleo: combate de fusão de ranks desenhado para dois, com a carta de suporte que faz o parceiro brilhar. Não vale construir o pacote do GDD v3 (imagem de IA por turno, gacha, 5 universos, co-op só síncrono, nomes de IPs alheias).**

| Decisão | Confiança |
|---|---|
| **SEGUIR COM PIVÔ**, fase a fase, com critérios de morte explícitos | **Média (≈65%)** em prototipar. **Baixa (≈20–25%)** de chegar a um lançamento sustentável |

O pessimista acerta a maior parte dos fatos, mas ataca sobretudo **decisões de escopo**, não o conceito. O produto acerta as contas. O otimista erra o fato central da originalidade (3.7). Ninguém provou que o combate é divertido nem que as duplas retêm, e é isso que as Fases 0 e 1 precisam responder.

---

## 2. Placar por argumento

| # | Argumento | Decisão | Justificativa |
|---|---|---|---|
| O1 | "Gênero novo": o merge do 7DS nunca teve co-op | **Não procede** | O 7DS GC tem co-op em tempo real para 2 (Death Match). O diferencial real é uma *campanha inteira* para dupla |
| O2 | A receita bilionária do 7DS prova a mecânica | **Em parte** | Prova que a mecânica agrada. A receita vem da IP e do live ops |
| O3 | Cartas que ganham mecânica nova a cada rank | **Procede** | É o melhor design do documento |
| O4 | Suporte "Gowther" gera gratidão | **Em parte** | A fantasia é ótima; os números estão quebrados (P4) |
| O5 | A fila de 4 ações substitui o chat de voz | **Em parte** | Resolve a comunicação, mas abre espaço para o quarterbacking e deixa o turno lento |
| O6 | "O convite é o produto" | **Em parte** | É hipótese. Com co-op obrigatório, o convite vira pré-requisito |
| O7 | Chassi matemático separado da pele temática | **Procede** | É a melhor decisão de arquitetura. Mas o "custo marginal baixo" não procede: arte, relíquias e QA custam caro |
| O8 | O pagante vira herói da dupla | **Em parte** | O enquadramento é bom, mas o Deck Link canibaliza e as duplicatas vendem poder |
| O9 | Forja: "carta única no mundo" | **Não procede** | Só se sustenta como cosmético |
| O10 | Momento de mercado | **Em parte** | Vale também para os concorrentes, como o *7DS Origin* (mar/2026) |
| P1 | O documento não é um GDD | **Procede** | Não define deck, compra, descarte, derrota nem timer, e tem 3 contradições |
| P2 | 2 PA dão decisões rasas | **Em parte** | Plausível e só testável jogando. Corrigível |
| P3 | Orbes baratos fazem do Unison uma rotação | **Procede** | A conta de 2 a 4 orbes por turno fecha. Corrigível |
| P4 | "Gowther" R3 quebra a economia | **Procede** | Promover a mão inteira por 1 PA é desequilibrado |
| P5 | Multiplicadores empilham | **Em parte** | Problema comum; resolve com bônus aditivos e teto |
| P6 | Quarterbacking | **Procede** | Mitigável com planejamento simultâneo |
| P7 | Co-op síncrono obrigatório | **Procede** | É o maior risco estrutural. Como o jogo é por turnos, o modo assíncrono resolve |
| P8 | A IA dá margem negativa | **Em parte** | Vale para imagem por turno. Texto num modelo pequeno custa menos de R$ 0,03 por partida |
| P9 | A latência mata o "clink" | **Em parte** | Vale para imagem. Texto pode ser gerado entre turnos |
| P10 | IA decidindo mecânica | **Procede** | Seria fatal. A correção é a IA só narrar |
| P11 | O gacha esbarra no ECA Digital | **Em parte** | A lei está confirmada, mas o decreto dá três caminhos e o gate pode valer só para a loja (3.3) |
| P12 | Escopo de estúdio de 50 pessoas | **Procede** para o documento, **não** para o conceito | Um MVP de 1 universo cabe num dev solo |
| P13 | A monetização canibaliza | **Em parte** | O host sharing serve para aquisição. O que precisa mudar é o passe |
| P14 | Risco de IP | **Procede** | E é maior: "Unison Raid" é termo de *Fairy Tail* |
| P15 | Mercado caro e saturado | **Em parte** | Vale para o F2P mobile. Distribuição web ou premium contorna |
| R1 | LTV/CPI de 0,21 no base | **Em parte** | Modelo coerente e honesto, mas as premissas são estimadas |
| R2 | ~US$ 0,005 por partida com Flash-Lite | **Procede** | Bate com o meu cálculo |
| R3 | "Flash recente" a US$ 1,50 / 9,00 | **Corrigido** | Oficial: US$ 0,75 / 3,75 até dez/2026 e US$ 1,50 / 7,50 em 2027 |
| R4 | Passe com 1 assento contra 2 | **Procede** | |
| R5 | Fase 0 na web, sem IA | **Procede** | É a recomendação mais valiosa do painel |
| R6 | Premium estilo *It Takes Two* | **Procede** | Elimina o risco do ECA, o custo variável e o problema do 2º pagante |
| R8 | SOM de US$ 0,25–1,2 mi | **Não verificável** | Dados da KOCCA de 2022. Serve como ordem de grandeza |
| R9 | Soft launch com D30 ≥ 6% | **Em parte** | Acima do top 10%. Proponho D30 ≥ 4% |

---

## 3. Verificação de fatos

| # | Afirmação | Resultado | Fonte |
|---|---|---|---|
| 3.1 | O art. 20 da Lei 15.211/2025 proíbe loot box em jogos "direcionados a crianças e adolescentes ou de acesso provável por eles" | **Confirmado** (texto literal). Em vigor desde 17/03/2026 | [Texto da lei](https://www.vademecumprevidenciario.com.br/legislacao/htm/lei_00152112025) |
| 3.2 | Multa de "até 10% do faturamento ou R$ 50 mi" | **Corrigido (detalhe):** o art. 35, II prevê até 10% do faturamento do grupo no Brasil. Sem faturamento, R$ 10 a R$ 1.000 **por usuário cadastrado**, com teto de R$ 50 mi por infração | Idem |
| 3.3 | O Decreto 12.880/2026 obriga a "verificar idade ou remover" | **Corrigido em parte:** há 3 caminhos: verificação de alta confiabilidade (autodeclaração não basta), versão sem loot box, ou loot box **desativada por padrão** no Brasil. O gate pode valer só para a função, não para o app | [Mattos Filho](https://www.mattosfilho.com.br/unico/eca-digital-na-pratica/) · [Gameover Drive](https://gameoverdrive.com.br/governo-fiscalizacao-cs2-call-of-duty-loot-boxes/) |
| 3.4 | O MJ pediu à ANPD que monitore jogos com loot box | **Confirmado** (Nota Técnica 55/2026). Ainda sem bloqueio ou multa por esse caminho | [MJSP](https://www.gov.br/mj/pt-br/assuntos/noticias-1/mjsp-pede-a-anpd-que-monitore-jogos-eletronicos-com-caixas-de-recompensa-que-nao-implementaram-verificacao-de-idade/NotaTcnican55.pdf) |
| 3.5 | D30 mediano no mobile ≈ 0,7%, top 10% ≈ 4% | **Confirmado** (GameAnalytics 2026, ~16 mil jogos, amostra puxada para indies) | [Game Industry Library](https://gameindustrylibrary.com/documents/gameanalytics-mobile-retention-benchmarks-2026) |
| 3.6 | 7DS Grand Cross passou de US$ 1,1 bi | **Confirmado como estimativa** (só lojas, jun/2025). Hoje fatura ~₩100 bi por ano (≈ US$ 70 mi) | [PocketGamer.biz](https://www.pocketgamer.biz/the-seven-deadly-sins-origin-launching-this-year-after-grand-cross-surpasses-1bn/) · [2º tri 2026](https://www.pocketgamer.biz/netmarble-makes-5051m-in-q2-2026-with-the-seven-deadly-sins-success/) |
| 3.7 | "O 7DSGC sempre foi solo" (otimista) | **Falso.** O Death Match é co-op em tempo real para 2 jogadores desde o lançamento | [Qoo News](https://news.qoo-app.com/en/post/50974) |
| 3.8 | Flash-Lite custa US$ 0,10 / 0,40 por milhão de tokens | **Confirmado** na página oficial, com cache a US$ 0,01 | [Google AI pricing](https://ai.google.dev/gemini-api/docs/pricing) |
| 3.9 | Imagem: Imagen 4 Fast a US$ 0,02; Gemini 3 Pro Image a ~US$ 0,13 | **Pro confirmado** (US$ 0,134). **Imagen 4 Fast não confirmado** na fonte oficial. Na página oficial, as opções baratas custam US$ 0,034–0,067 por imagem 1K | Idem |
| 3.10 | Custo de IA por partida | **Refeito** (abaixo). A faixa do pessimista (US$ 0,30–1,50) só se confirma **com imagem a cada turno** | Cálculo próprio |
| 3.11 | AI Dungeon gastou ~US$ 200 mil por mês | **Não verificado.** Não muda o veredito | CNBC 2023 |
| 3.12 | Câmbio de R$ 5,50 | **Não verificado** para out/2026. Mantido como premissa conservadora | — |

**Recálculo (3.10).** Premissas: 10 turnos por partida e **1 chamada de narração por turno da dupla**. Cada chamada leva 3.000 tokens de lore em cache, mais 1.000 tokens novos, e devolve 150 tokens. O setup do episódio usa 5.000 tokens de entrada e 1.000 de saída. A dupla joga 60 partidas por mês. Passe líquido: R$ 24,90 × 0,76 ≈ R$ 18,90.

| Arquitetura | US$ por partida | R$ por dupla por mês | % do passe |
|---|---|---|---|
| A. Flash-Lite com cache | 0,0028 | 0,92 | 5% |
| B. Flash-Lite sem cache | 0,0055 | 1,82 | 10% |
| C. Gemini 3.6 Flash (preço 2027), sem cache | 0,086 | 28 | 150% |
| D. A + 1 imagem por turno (US$ 0,034) | 0,34 | 112 | 590% |
| E. A + 1 imagem por partida | 0,037 | 12 | 65% |

**Conclusão:** com texto num modelo pequeno, o custo de IA fica entre 5% e 10% do passe. O que dá prejuízo é a imagem ao vivo e o modelo grande, e as duas coisas são decisões de escopo.

---

## 4. Falhas fatais vs. corrigíveis

**Nenhuma falha fatal do conceito foi comprovada.** Há duas **hipóteses que podem matá-lo**: (H1) o merge co-op é divertido e tem profundidade; (H2) as duplas voltam a jogar. Todas as falhas abaixo são **do documento** e viram fatais se forem mantidas.

| Falha | Se mantida | Correção obrigatória |
|---|---|---|
| Imagem gerada por IA a cada turno | **Fatal** (custo, latência) | O painel sai de uma **biblioteca pré-gerada e curada**, indexada por tags |
| IA decide efeitos e "regras de ambiente" | **Fatal** (desync, exploits) | Motor determinístico. A IA escolhe numa tabela fixa e narra. Nenhum texto do jogador entra no prompt sem sanitização |
| Co-op só síncrono | **Fatal para a retenção** | Três modos com as mesmas regras: síncrono via link, **assíncrono** (o turno roda quando os dois confirmam, prazo de 24 h) e **parceiro-bot** heurístico |
| Gacha e duplicatas de poder | **Fatal no BR** e incoerente com o "sem P2W" | Fora do MVP. Monetizar com premium, passe e cosméticos de venda direta |
| Forja com prompt livre e geração grátis | Grave | Combinação de tags pré-aprovadas e arte de biblioteca |
| Nomes de IPs alheias | Grave | Renomear (seção 5) |
| Regras incompletas | Grave | Especificar deck, compra, descarte, derrota e timer, e resolver as 3 contradições |
| Orbes, Gowther, multiplicadores | Corrigível | Orbe só por fusão. Ultimate a cada 4–5 turnos. Gowther R3 sobe **até 2** cartas. Bônus aditivos com teto de +100% |
| Quarterbacking | Corrigível | **Planejamento simultâneo** com timer de 45 s. O parceiro vê só o tipo das cartas, não a mão. Ping de intenção no lugar da fila editável pelos dois |
| 5 universos e lançamento mensal | Corrigível | 1 universo no MVP. Um novo a cada 4–6 meses depois do lançamento |

---

## 5. Núcleo a preservar e GDD v4 em 1 página

**O que sobrevive à crítica:**

1. Cartas que mudam de comportamento a cada rank.
2. O suporte que promove as cartas do parceiro.
3. A ponte co-op.
4. O Unison Ultimate como clímax **raro**.
5. O chassi separado da pele temática.
6. O host sharing como ferramenta de aquisição.

| Item | GDD v4 |
|---|---|
| **Pitch** | Roguelite tático de cartas para dois: fundam cartas, passem cartas um para o outro e soltem juntos o golpe final |
| **Plataforma** | **Web/PWA em retrato** nos testes, com Discord Activity opcional. Android na Fase 3. A UI precisa funcionar no desktop, para manter a porta do Steam aberta |
| **Modo** | **Co-op-first, não co-op-only:** síncrono via link, assíncrono por turnos, ou solo com bot. Mesmo progresso nos três |
| **Combate** | Grade própria de 6 slots por jogador. Deck de 12 cartas (4 cartas-base × 3 cópias). Compra até encher a grade. **3 PA por jogador** (testar contra 2 PA). O 1º movimento do turno é grátis. Ponte: 1 PA para enviar uma carta-ponte compartilhada. Orbe só por fusão |
| **IA (fica)** | Narração em **texto** de abertura e encerramento do episódio, mais 1 linha por turno gerada entre turnos. Diálogos do hub. Modelo pequeno, com cache e fallback pré-escrito. **Desligável e validada em A/B** |
| **IA (sai)** | Imagem em tempo de jogo, qualquer número ou regra, prompt livre na Forja |
| **IA na produção** | Pode gerar a biblioteca de arte offline, com curadoria humana e guia de estilo. As lojas e o Steam exigem declarar o uso |
| **Monetização (decidir na Fase 2)** | **A, premium:** R$ 29–39 no PC ou na web, e o parceiro joga de graça. **B, F2P sem loot box:** Passe da Dupla de **2 assentos** a R$ 14,90, cosméticos de venda direta e universos como DLC com host sharing. Nos dois casos: sem gacha, sem duplicatas de poder, sem buffs pagos |
| **MVP** | 1 universo original de fantasia. 2 personagens. 6 cartas por personagem (36 faces com os ranks). 2 cartas-ponte. 6 inimigos e 2 bosses. Campanha de 5 episódios (60–90 min). Hub mínimo com refeição e 3 relíquias de tabela |
| **Fora do MVP** | Outros universos, Forja, loja, matchmaking com estranhos |

**Nomes a trocar:**

| No GDD | Origem | Troca |
|---|---|---|
| "Nanatsu no Taizai", "Grand Cross", "Festival" (em material público) | Kodansha / Netmarble | Usar só internamente. Externamente: "Fantasia Medieval", "Banner Estelar" |
| "Gowther", "Cerveja de Vanya" | 7DS | "Arcanista Mental", "Hidromel da Taverna" |
| "Haki", "Fruta Mística do Mar" | *One Piece* | "Vontade das Marés", "Fruto Abissal" |
| "Plus Ultra", "Individualidade", "Smash" | *My Hero Academia* | "Dom", "Impacto Heroico" |
| **"Unison Raid"** (ninguém do painel apontou) | *Fairy Tail* | "Ressonância Dupla" |
| "Cyberpunk Shinobi" | Marca da CD Projekt | "Neon Shinobi" |
| "Unison Spark" | Não verificado | Buscar no INPI e no USPTO |

---

## 6. Próximas fases

Os custos não incluem o salário do autor. A premissa é dev solo com freelancers pontuais.

| Fase | Objetivo e entregáveis | Duração | Custo | KPIs | Go / no-go |
|---|---|---|---|---|---|
| **0. Combate no papel e hot-seat** | Testar H1. Regras completas, cartas impressas, protótipo local em 1 tela (sem rede, sem IA), planilha de balanceamento | 3–4 sem. | R$ 0–500 | 10 duplas. Partida de 8–15 min. ≥ 7/10 pedem outra partida. Unison em 20–40% das lutas. Nenhuma estratégia dominante | **Go:** os 3 primeiros KPIs. **Matar ou repensar:** o combate continua "ok" depois de 3 iterações |
| **1. Protótipo web co-op** | Testar H2 e a IA. Síncrono e assíncrono via link, 1 boss, telemetria, A/B entre LLM e texto fixo, bot simples | 6–8 sem. | R$ 500–2.000 | 30–50 duplas. ≥ 60% jogam 3+ sessões em 7 dias. ≥ 40% das partidas assíncronas concluídas. IA: D7 +10% e ≤ US$ 0,005 por partida | **Go:** retenção e conclusão assíncrona. Sem ganho de +10%, **cortar o LLM**. **Matar:** < 40% das duplas com 3+ sessões |
| **2. Vertical slice e teste fechado** | Provar o produto e escolher o modelo. Campanha de 5 episódios com arte final, parecer jurídico (ECA e IP), registro de marca, fake door de preço, wishlist ou landing | 3–4 meses | R$ 12–35 mil | 300–1.000 jogadores. D7 ≥ 15%. Conclusão da campanha ≥ 30%. Intenção de compra ≥ 3%. CPI de teste ≤ R$ 3. Se premium, 5 mil wishlists | **Go:** retenção mais sinal de pagamento, e escolher A ou B. **Matar:** D7 < 8% ou intenção de compra < 1% |
| **3. Soft launch** | Validar a economia. **A:** demo no Next Fest e Early Access. **B:** Android no BR e no MX | 2–3 meses | R$ 20–40 mil | **B:** D1 ≥ 35%, D7 ≥ 12%, D30 ≥ 4%, conversão ≥ 2,5%. **A:** conversão de wishlist ≥ 10%, avaliações ≥ 85% positivas | **Go:** LTV de 90 dias ≥ 0,7 × CPI ou ≥ 50% de instalações orgânicas. **Congelar:** D30 < 2% após 2 ciclos |
| **4. Lançamento e live ops leve** | Um universo a cada 4–6 meses e temporadas cosméticas | Contínuo | Depende da receita | Receita ≥ custo fixo em 6 meses | Reinvestir ou manter |

As Fases 0 e 1 custam menos de R$ 2.500 e respondem às duas hipóteses que podem matar o projeto.

---

## 7. Primeiras 2 semanas

1. **Dia 1:** congelar o GDD v3 e criar o `gdd-v4.md`, usando a tabela da seção 5 como esqueleto.
2. **Dias 1–2:** escrever as regras completas de combate, com um exemplo de turno numerado.
3. **Dia 2:** resolver as 3 contradições: grade própria, ponte só entre cartas idênticas, Ultimate em slot extra fixo.
4. **Dias 3–4:** montar a planilha de balanceamento: 12 cartas × 3 ranks, HP de 2 bosses, teto de multiplicadores e simulação de orbes.
5. **Dia 4:** imprimir as cartas e fazer o boss com dado e tabela de intenções.
6. **Dias 5–6:** jogar 5 partidas sozinho, controlando os dois lados. Anotar turnos mortos e estratégias dominantes, e ajustar.
7. **Dias 7–9:** testar com 4 a 6 duplas reais, com roteiro fixo e cronômetro, comparando 2 PA e 3 PA. No fim, perguntar: "jogariam de novo amanhã?"
8. **Dia 10:** consolidar os KPIs da Fase 0 e definir a 1ª iteração das regras.
9. **Dias 10–11:** escolher a stack. Critério: hot-seat em 1 dia e rede em 1 semana (por exemplo, web com TypeScript, ou Godot com export para web).
10. **Dias 11–13:** construir o hot-seat digital, sem arte e sem IA.
11. **Dia 13:** buscar a marca no INPI e no USPTO e registrar a lista de renomeações.
12. **Dia 14:** fazer a retrospectiva e registrar a decisão: iterar, avançar ou pivotar.

**Fica para depois:** integrar LLM, gerar arte, desenhar loja ou criar um segundo universo.

---

## 8. Perguntas em aberto para o autor

1. **Contexto:** você trabalha solo ou com time? Quantas horas por semana pode dedicar, e qual é a perda máxima aceitável?
2. **Objetivo:** viver disso, montar portfólio, ou fazer um jogo para jogar com alguém específico?
3. **Premium ou F2P:** você aceita abrir mão do gacha em troca de risco jurídico zero e custo previsível?
4. **Mobile é inegociável,** ou validar na web ou no PC é aceitável?
5. **IA como Mestre:** se o A/B não mostrar ganho de retenção, o jogo ainda faz sentido sem o LLM?
6. **Faixa etária:** o jogo é para menores de 18? Isso muda a classificação, a moderação e o enquadramento no ECA.
7. **Um universo forte ou vários rasos:** você quer construir uma IP original?
8. **Arte por IA na produção:** você aceita o risco reputacional, ou prefere contratar um ilustrador para o MVP?
9. **Playtest:** você tem acesso a 10 duplas reais para a Fase 0?

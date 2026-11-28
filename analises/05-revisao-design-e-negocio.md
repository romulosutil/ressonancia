**Revisão do game design e do modelo de negócio de Ressonância**

19 de outubro de 2026

**Registro da revisão sobre o v4.0.3:** as recomendações foram integradas ao [GDD 5.0](../game_design_document.md), que agora define regras e escopo. Os cálculos deste parecer e sua amostragem descrevem a versão anterior; não são medições do novo ruleset nem de um app implementado.

**Parecer: o núcleo merece um protótipo jogável, mas o balanceamento e a sustentabilidade comercial ainda não estão demonstrados. Há conflitos entre a promessa atual do produto e as premissas usadas para avaliar custo, retenção e monetização.** A prioridade é integrar essa direção e testar o ciclo completo antes de ampliar catálogo ou implementar vendas.

Esta revisão adota a [direção mais recente do autor](../direcao_produto_mestre_ia.md): RPG cooperativo simples com mestre de IA, Rhen e Ilsa com conjuntos básicos no primeiro teste e técnicas compráveis com efeitos próprios em expansões. As regras de referência são as do [GDD v4.0.3](../game_design_document_v4.md). O experimento de quatro cartas não foi adotado; a apresentação atual usa seis cartas sobrepostas, preservando a ordem e a adjacência.

Os achados abaixo distinguem incompatibilidades documentais, consequências matemáticas e hipóteses de experiência. A análise numérica inclui 30 mil compras iniciais e contas de dano e receita. Ela não mede vitória, diversão, retenção nem frequência de Ressonância em partidas completas. Os mockups e textos disponíveis não contêm um motor de combate validado.

**O que está bem encaminhado**

O melhor diferencial é a cooperação produzir efeitos reconhecíveis: Ilsa melhora uma carta do parceiro, a Ponte transfere uma oportunidade e a dupla prepara um encerramento conjunto. A mudança de comportamento por rank sustenta escolhas além de aumentar dano. Rhen e Ilsa têm fantasias complementares, e limitar o primeiro teste a esses dois evita dispersar o trabalho.

Preservaria a compra direta sem sorteio, o progresso equivalente entre modos, a ausência de energia para repetir derrotas e o motor de regras separado da IA. O acesso do convidado ao conteúdo do anfitrião também pode servir ao negócio, desde que a receita seja calculada por dupla e o convite resulte em jogadores que permanecem.

O leque de seis cartas está alinhado à direção aprovada. Sua apresentação precisa tornar evidentes a ordem, as vizinhas e a borda da Ponte; o teste visual de toque não demonstra ainda que reorganizar e prever fusões seja confortável durante o combate.

**1. A promessa atual exige outra integração do produto**

| Tema | Situação encontrada | Ajuste necessário |
|---|---|---|
| Mestre de IA | A nova direção prevê cenas, escolhas e encontros; o GDD §8 aceita apenas texto sobre eventos já resolvidos. | Definir escolhas, consequências, memória e validação de encontros, além da narração. |
| Técnicas pagas | A nova direção vende mecânicas; o GDD §10 promete só cosméticos e conveniência. | Substituir essa promessa antes de testar a loja. Compra direta e equilíbrio precisam de regras próprias. |
| Apresentação | A direção atual aprova cartas sobrepostas; a direção de arte §6.1 proíbe essa disposição. | Atualizar a especificação visual para o leque aprovado, mantendo adjacência inequívoca. |
| MVP | O primeiro teste usa os conjuntos básicos; o GDD de lançamento prevê 12 cartas pessoais e cinco episódios. | Separar o protótipo de validação, a campanha de lançamento e a expansão comercial. |
| Validação da IA | O GDD manda remover o LLM se a narração não elevar D7 em 10%. | Avaliar também continuidade e consequências das escolhas. Esse teste isolado não avalia um mestre de aventuras. |

Para o primeiro arco, proponho cenas curtas com duas ou três escolhas suportadas por regras conhecidas. Cada escolha confirma uma alteração de estado: rota, recurso, relação ou próximo encontro. Definir como a dupla decide quando discorda, quem escolhe quando o parceiro está ausente e como retoma uma cena em outro dia. A IA pode variar a situação e sua expressão; o motor confirma o resultado permitido.

O teste decisivo é a dupla conseguir apontar algo que aconteceu por causa da sua escolha. Mudar apenas o texto seguinte não entrega a expectativa de mestre. O fallback precisa continuar a aventura a partir do estado confirmado; as linhas de combate existentes não cobrem esse trabalho sozinhas.

**2. Há tensões reais no balanceamento, sem evidência suficiente para chamar o jogo de balanceado**

**A passiva do Rhen favorece repetir ataques pequenos.** Com o bônus máximo de Brasa Crescente, Corte Solar causa 22, 28 e 38 de dano base modificado nos ranks Bronze, Prata e Ouro. Três Bronzes somam 66 por três ações; um Ouro natural consome essas três cópias e causa 38 por uma ação, antes de Chamuscar e da remoção de Guarda.

O Ouro economiza duas ações e tem utilidade própria, portanto essa comparação não prova que Bronze domina. Ela mostra que a passiva aumenta muito o valor por cópia do Bronze. Fundir pode parecer uma perda em situações de pouca pressão sobre ações. Testar uma variante em que o bônus escale proporcionalmente ao dano base, ou tenha frequência limitada, comparando dano por ação, por cópia e benefício dos efeitos de rank. Não alterar valores definitivamente só por essa conta.

**O movimento inicial tende a ter uma resposta evidente.** Na amostragem de 30 mil baralhos com quatro identidades e três cópias de cada, 64,67% das mãos já tinham alguma carta Prata/Ouro após a compra; 10,26% tinham Ouro. Havia um movimento capaz de gerar fusão em 29.998 mãos, aproximadamente 99,99%. A média foi de 7,11 cartas físicas compradas para preencher as posições.

Isso é compatível com um começo satisfatório e acessível, mas torna previsível a disponibilidade da primeira fusão. Não demonstra ganho de +2 por turno nem o ritmo do Supremo. Medir se há escolha entre movimentos úteis ou apenas uma reorganização obrigatória, repetida em todo início de luta.

**A duração dos elites não está alinhada à dos bosses.** O GDD prevê Clímax de 7–9 turnos, mas dá 110/120 de vida aos elites e 340/460 aos bosses. Para o Cavaleiro de 120 durar essa faixa, a dupla teria de aplicar em média apenas 13,3–17,1 de dano líquido por turno. São seis ações pagas por turno, além dos movimentos, e um Corte Bronze com uma Prisão Bronze já soma 18 antes de fusões e passivas.

Guarda, controle e disponibilidade de cartas mudam o resultado; o tempo real precisa ser medido. A hipótese prioritária é que os primeiros elites terminem antes de a Ressonância entrar em cena, cujo mínimo sem atalhos é o turno 5. Proponho elites mais curtos e bosses com janela de clímax própria, em vez de exigir 7–9 turnos para todos ou aumentar vida indiscriminadamente. Medir se novos jogadores experimentam o golpe conjunto cedo o bastante para entender sua importância.

**Controle de Carga pode contornar a Resistência.** Maré Mental Ouro reduz Carga sem consultar Resistência. Se o Especial anunciado com Carga 3 cai para 2, o chefe perde sua ação e volta a 3 no fim. Repetir a redução quando a carta estiver disponível pode impedir sucessivos Especiais. Isso não prova um bloqueio infinito, pois depende de compra e reciclagem, mas exige testar a combinação com Congelar e Supremo. Uma variante possível é converter a redução de Carga, após o anúncio, em enfraquecimento do Especial; outra é limitar cancelamentos consecutivos. Preservar a identidade de controle da Ilsa.

**O suporte corre o risco de pagar pelas falhas de coordenação.** Elo mira uma carta física do Rhen; o plano simultâneo pode fazer essa carta ser jogada, enviada ou alterada antes da promoção. O efeito falha e gasta a ação. Uma ocorrência compreensível pode criar tensão interessante; repetição frequente faz o suporte parecer pouco confiável. Medir promoções válidas e desperdício por herói. Testar um ping que indique qual carta será promovida e em qual ação, sem entregar ao parceiro o controle do plano.

Ocultar nome e números também tem alcance limitado no conjunto básico: cada tipo pessoal da Ilsa corresponde a uma única habilidade. O jogador experiente consegue inferir Prisão, Elo e Véu pelos ícones. A informação oculta pode funcionar de maneira muito diferente depois que o catálogo crescer; não tratá-la como solução comprovada para alguém comandar as duas mãos.

**O Exílio do Elo também melhora a reciclagem do restante.** Tirar três cartas reduz o deck da Ilsa de 12 para nove e pode aumentar o retorno de Prisão, Véu e Ponte. Há perda de promoções futuras e possível redução da mão, mas não é uma penalidade simples. Testar se usar Elo Ouro cedo se torna uma rotina vantajosa.

**3. Algumas regras ainda precisam ser fechadas para o jogo funcionar de maneira previsível**

| Prioridade | Regra ou fluxo | Consequência e encaminhamento |
|---|---|---|
| Alta | Repetir a luta preserva a vida do checkpoint, mas não há recuperação garantida. | Os conjuntos básicos não curam e as curas pessoais só chegam após o episódio 4. Definir reinício do episódio com vida restaurada ou outra saída acessível para uma tentativa inviável. |
| Alta | Supremo do Rhen remove Guarda sem indicar ordem. | Remover antes ou depois do dano muda seu valor. Fixar a ordem no motor e no texto, como já acontece no Corte Ouro. |
| Alta | Acúmulo e duração de efeitos defensivos. | Fechar soma/substituição de Guardas, duração do reflexo do Véu, repetição de Postura e ordem entre redução, Enfraquecer e absorção. |
| Alta | Bot descrito como prioridades, com escolhas incompletas. | Definir desempates de movimentos e cartas, seleção de alvos, comportamento sem ataque legal, promoção Bronze e reação a um Caído. A condição atual de cura pode ignorar um Caído quando o herói de pé está saudável. |
| Média | Transição de fase com intenção já anunciada. | O anúncio fixa números, mas a fase pode mudar durante as ações. Explicitar se seus novos valores só entram na próxima revelação. |
| Média | Falha de alvo, origem fundida e carta Em trânsito. | A regra é detalhada, mas o jogador precisa entender o motivo e o custo gasto. Validar a leitura dessa resolução, além da correção do motor. |

Há ainda um risco de complexidade: cada pessoa administra seis posições, movimento grátis, três ações, ordem alternada, alvos físicos, Inspiração, trânsito, Centelhas e intenção inimiga. São até oito marcadores de ação da dupla por turno antes de inimigos e efeitos. Introduzir os sistemas em etapas e medir a execução no Android. O rótulo “RPG simples” precisa corresponder ao esforço de jogar.

No assíncrono, um episódio com 10–13 turnos pode durar dias ou semanas se cada rodada consumir boa parte do prazo de 24 horas. Separar tempo efetivo de jogo de tempo de calendário e permitir retomar a história sem reler toda a aventura.

**4. Técnicas pagas podem sustentar o produto, mas precisam vender possibilidades dentro de um limite de poder**

Compra direta entrega um item conhecido; isso não impede que esse item seja uma vantagem dominante. Preparação, recarga e vulnerabilidade só equilibram uma técnica se esses custos acontecerem de fato nas lutas. Em PvE, uma opção muito superior pode tornar o conteúdo básico pouco atraente e concentrar a importância em quem pagou.

Proponho testar técnicas como substituições dos três espaços pessoais existentes, preservando o deck de 12 e suas três cópias por habilidade. Acrescentá-las ao baralho dilui fusões; conceder espaços ou ações extras altera a economia inteira. Essas são escolhas mecânicas que precisam preceder a precificação.

Pulso Astral, por exemplo, custa duas ações em dois turnos para causar 40 perfurante. Sua referência média é 20 de dano por ação, com atraso e risco de interrupção. Um Corte Bronze com a passiva cheia causa 22 em uma ação, enquanto a perfuração pode ser decisiva contra Guarda. Portanto, o número 40 não demonstra superioridade nem equilíbrio: faltam interação com ranks, buffs, interrupção e frequência dos alvos favoráveis.

O critério deve ser a técnica criar uma escolha e uma interação novas: o parceiro protege a preparação, aplica uma condição ou escolhe um alvo complementar. A campanha base deve ser vencível e interessante com o conjunto básico em todos os modos suportados. Comparar também tempo de conclusão e dificuldade com e sem compra.

Definir antes da venda quem pode equipar as técnicas do anfitrião, por quanto tempo, o que o convidado mantém ao sair e como funciona em solo e assíncrono. Recomendo testar empréstimo durante a aventura do anfitrião e compra para uso independente, medindo compreensão e receita por dupla. É uma proposta, pois o compartilhamento ainda está aberto.

**5. A conta do negócio precisa incluir quem não paga e o custo do mestre completo**

O passe mensal do GDD não está sustentado pelo conteúdo atual: uma campanha de 60–90 minutos e expansões previstas a cada 4–6 meses não demonstram motivo para pagamento mensal. Um mestre com escolhas persistentes pode produzir esse valor, mas variedade textual por si só não comprova repetição interessante. A direção de venda direta de técnicas está mais próxima de uma compra por conteúdo; sua demanda depende de haver aventuras em que continuar usando essas técnicas.

Para o próximo teste comercial, priorizaria um pacote direto de conteúdo conhecido, com técnicas e situações em que usá-las. Isso segue a direção de técnicas/conjuntos temáticos; adicionar aventuras ao pacote é uma proposta para testar o valor da compra. Manteria o preço e a eventual assinatura em aberto até medir repetição, custo e disposição real de compra.

**Um custo pequeno por dupla pode consumir a receita quando poucas pagam.** Reutilizando apenas como cenário as premissas históricas do GDD — 60 episódios por dupla ativa/mês, US$ 0,0036 por episódio, câmbio hipotético de R$ 5,50 e fator líquido hipotético de 0,76 — a IA custa R$ 1,19 por dupla ativa/mês. O passe de R$ 14,90 rende R$ 11,32 por dupla assinante.

| Parcela de duplas ativas que assina | IA de todas as duplas atribuída a cada assinante |
|---|---|
| 3% | R$ 39,60/mês |
| 10% | R$ 11,88/mês |
| Aproximadamente 10,5% | R$ 11,32/mês, consumindo toda essa receita líquida |

O cenário pressupõe o mesmo uso de 60 episódios para gratuitas e pagantes, receita apenas do passe e nenhuma economia adicional. Não é uma previsão. Demonstra que comparar o custo de uma dupla apenas com sua própria assinatura deixa de fora o subsídio ao uso gratuito. Cosméticos, limites distintos e menor uso gratuito podem mudar a conta; servidor, suporte, aquisição e produção a tornam mais exigente.

Na compra única, receita também precisa ser comparada com todas as instalações. Com conversão hipotética de 3% e fator 0,76, um desbloqueio de R$ 29–39 produz apenas R$ 0,66–0,89 por instalação antes dos custos. A intenção de compra de 3% do roadmap não equivale a essa conversão real, nem valida aquisição paga.

A [tabela oficial do Gemini](https://ai.google.dev/gemini-api/docs/pricing#gemini-2.5-flash-lite), consultada nesta revisão, apresenta para Flash-Lite texto a US$ 0,10 por milhão de tokens de entrada, US$ 0,40 de saída e US$ 0,01 de entrada em cache, além de armazenamento de cache explícito a US$ 1 por milhão de tokens/hora. Um cache explícito individual de 3.000 tokens mantido por 24 horas custaria US$ 0,072 de armazenamento. Isso é especialmente relevante para partidas assíncronas; cache compartilhado e cache implícito têm outra dinâmica. Não pressupor que o desconto de leitura seja o custo total.

O orçamento antigo cobre narração curta. Um mestre acrescenta contexto da aventura, escolhas, validação, correções e possíveis novas tentativas. Medir custo total por aventura e por dupla ativa, incluindo fallback. Não prometer mestre ilimitado com um teto que faça sua função desaparecer sem uma alternativa coerente.

As [taxas oficiais da Google Play](https://support.google.com/googleplay/android-developer/answer/112622?hl=en) também variam por mercado, programa e transação. Para os mercados restantes na tabela consultada, a faixa de 15% exige inscrição e tem limite de receita; assinaturas recorrentes aparecem a 15%. O fator líquido 0,76 continua sendo hipótese histórica, não confirmação da tributação ou da margem do projeto.

A condição financeira a medir é: receita recebida menos taxas, tributos, reembolsos, IA, operação e aquisição deve deixar contribuição suficiente para produção e remuneração do trabalho. Uma compra única não financia automaticamente serviço ilimitado no futuro.

**6. As expectativas de crescimento e validação precisam de critérios próprios**

Um convite aceito não demonstra crescimento sustentável. Medir instalação, entrada na sala, primeira vitória, retorno da dupla e quantos convidados depois formam suas próprias duplas. Também é preciso separar retorno individual, retorno com o mesmo parceiro e uso solo; um jogador que só continua com bot não confirma a hipótese de retenção social.

Os percentuais dos relatórios anteriores são premissas e metas, não resultados de Ressonância. As notas de confiança e projeções de mercado não devem ser tratadas como probabilidade calculada de sucesso. Também não transportaria o LTV do antigo F2P com outras fontes de receita para o modelo de técnicas avulsas.

Definir se “D7 +10%” significa ganho relativo ou dez pontos percentuais, qual unidade é contada e o que é uma sessão. Trinta a cinquenta duplas ajudam a encontrar problemas e observar repetição, mas não sustentam por si só a conclusão de um ganho pequeno de retenção entre dois grupos. No primeiro teste, comparar observações concretas da aventura e deixar estimativas de efeito para uma amostra adequada.

**7. Sequência recomendada para avançar**

1. Consolidar a direção atual em uma especificação: mestre de cenas com efeitos validados, seis cartas em leque, Rhen e Ilsa básicos no protótipo e técnicas diretas na expansão. Resolver as regras de execução listadas acima.
2. Implementar um arco curto completo: entrada, escolha com consequência, encontro, pausa, chefe e encerramento. Introduzir Ponte, promoção e Supremo em etapas. Fazer o fallback preservar escolhas confirmadas.
3. Jogar primeiro com humanos controlando os dois lados e depois validar o bot com comportamento definido. Começar com dez duplas, alternando quem joga de suporte, e registrar ações, erros compreendidos e pedidos espontâneos de outra partida.
4. Comparar a passiva atual do Rhen com uma variante, observar controle de Carga, tempo dos elites/bosses, promoções inválidas e o momento em que cada pessoa usa seu primeiro Supremo. Não mudar vários parâmetros ao mesmo tempo.
5. Em 30–50 duplas no Android, observar retorno voluntário, entrada pelo convite, continuação da história e conclusão em cada modo. Medir custo real do mestre e dificuldades de retomada assíncrona.
6. Só depois testar uma técnica adicional com limite de equipamento fechado, comparando com os conjuntos básicos. Antes de vender, definir compartilhamento e demonstrar contribuição positiva no cenário de uso gratuito e pago.

O avanço deve depender de três resultados: as duas pessoas percebem contribuição própria; suas escolhas mudam acontecimentos de forma compreensível; a receita estimada com comportamento observado cobre o serviço e deixa margem para continuar produzindo. O próximo investimento deve resolver essas três hipóteses, antes de catálogo amplo, produção de muitos painéis ou assinatura recorrente.

**Evidência numérica**

O [registro dos cálculos](evidencias/auditoria_design_2026_10_19.json) e o [procedimento reproduzível](evidencias/auditoria_design_2026_10_19.py) acompanham o parecer. A amostragem usa seed 20261019, resolve fusões de compra e examina todos os movimentos de uma carta em cada mão inicial. Não inclui turnos seguintes nem escolhas de combate. As contas comerciais usam cenários explícitos; não são projeções de receita.

O parecer preserva as regras existentes. As variantes, o pacote comercial e os critérios de implementação descritos são recomendações para a próxima revisão do projeto.

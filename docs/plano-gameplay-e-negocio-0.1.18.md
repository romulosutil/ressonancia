# Plano de gameplay e negócio — Ressonância 0.1.18

23 de outubro de 2026 · Consolidação de game design, product design e produto

O próximo APK deve tornar o começo mais interessante, encurtar a cauda da luta de Kael, antecipar um Supremo com impacto perceptível e fazer a vitória deixar um registro permanente compreensível. O autor autorizou implementar esse ciclo e atualizar o GDD. A renovação visual das cartas depende de apresentar três opções e receber sua escolha. Este plano não constitui anúncio de compilação, instalação ou teste em aparelho; esses resultados pertencem ao registro da entrega.

## 1 Evidência e limites

O relatório `sess_881d5c21`, app `0.1.17`, ruleset `5.0-B.2`, solo com humano Rhen, rota vila e preparo da Ponte, registra vitória contra os dois Eco-Lobos em três turnos e contra Kael em nove. Ambos os Supremos ficaram prontos e foram usados em T7; houve Ressonância. Portanto, nesta sessão o clímax funcionou mecanicamente, mas chegou tarde e não resolveu a percepção de demora/baixo ganho relatada pelo jogador. Uma sessão não determina taxas de vitória ou diversão.

Na revisão 0.1.11, Kael foi de 340 para 640 de Vida para abrir espaço ao clímax. As simulações então registradas elevaram a duração mediana e a oportunidade de U, sem validação humana de diversão. O relato atual mostra o limite de resolver a cadência aumentando apenas a Vida: precisamos comparar duração, aquisição e efeito do Supremo em conjunto. As taxas históricas de `bridge-2`/B.2 não são taxas da próxima revisão.

A ausência de prêmio permanente não era uma falha de cobrança ou salvamento: o GDD anterior encerrava o arco sem conceder conteúdo permanente. A 0.1.18 altera esse recorte conscientemente, com perfil local sem economia de loja.

Fontes internas: [GDD vigente](../game_design_document.md), [ajuste de Kael 0.1.11](balanceamento-kael-0.1.11.md), [coordenação da Ponte 0.1.12](bot-ponte-0.1.12.md) e relatório exportado pelo testador. Os números do relato são observações do relatório, não uma reprodução em aparelho executada durante esta análise.

## 2 Decisões e escopo

| Marca | Decisão ou hipótese | Consequência |
|---|---|---|
| D | Base gratuita: Solvarra, Rhen/Ilsa, cartas e oponentes básicos prontos | O gratuito entrega uma aventura completa; não é demonstração que bloqueia a vitória |
| D | Mundos, heróis e técnicas adicionais por compra direta conhecida, sem sorteio | Conteúdo mecânico pago é permitido e deve ser explicado |
| D | Mundo e fantasia de cartas/herói são independentes | Fantasias originais ninja, mecha, gelo ou toon podem se combinar sobre o mesmo motor |
| D | Mundo base medieval sombrio | Atualiza a descrição do produto; artes atuais são preservadas neste APK |
| D | Três opções visuais antes de aplicar nova direção | O autor escolhe depois de ver; balanceamento não depende dessa escolha |
| B | APK offline, Kotlin/Compose, motor puro, bot, dupla local e cenas preparadas | Evoluir o produto que já existe |
| B | Perfil local de progresso sem bônus permanentes de poder | Vitória tem registro e objetivo de repetição sem criar uma curva de atributos |
| B | IDs/donos físicos, determinismo, confirmação única e cálculo compartilhado | Balanceamento não cria exceção escondida na UI ou no bot |
| T | Preço, assinatura do anfitrião e empréstimo de conteúdo na aventura | Pesquisa e piloto antes de fixar direitos comerciais |
| T | Economia de moedas e bônus de anúncio voluntário | Não implementar carteira/anúncio nesta revisão |
| F | Loja, cobrança, IA conectada, catálogo maior e dupla remota | Próximas etapas após os gates abaixo |

## 3 Gameplay: base B.3 e comparação executada

O catálogo central é a única fonte numérica. A revisão não deve criar uma regra alternativa de dano para prévia ou bot, ajustar Vida no meio da luta ou alterar compras conforme o desempenho. Identificar ruleset de cada tentativa e preservar exportação de saves incompatíveis.

**B adotado — ruleset `5.0-B.3`:** Eco-Lobo 35 de Vida e Mordida 8; Kael 540/270; medidor de seis Centelhas com teto de duas por turno, janela de U de dois turnos e retorno a três ao expirar; Sol Absoluto 60 e Ressonância 50. Reescrever Destino, Calmaria, fontes de Centelha, três ações, movimento grátis, fórmula de dano e identidades físicas permanecem. Vida do lobo já era 35: o aumento numérico desta revisão é a Mordida, 6→8. A dupla recebe papéis complementares no setup: primeiro lobo maior Vida, segundo menor Vida; lobo único começa maior Vida. O papel é salvo e persiste quando o companheiro morre. Alvos ficam congelados no anúncio, preservando desempates, Provocar e redirecionamento por queda. A heurística do bot continua `bridge-2`.

A comparação final do motor executou **8.256 aventuras de bots**: oito variantes (B.2, limiar isolado, Vida de Kael isolada, potência isolada, Mordida isolada, papéis isolados, combinação sem papéis e B.3 completo), 65 seeds de exploração e 64 reservadas, duas rotas, duas fogueiras e duas políticas. Cada linha é uma simulação determinística, não um jogador independente. Ver [método e resultados](../entregas/evidencias-0.1.18/balanceamento/METODO-E-RESULTADOS.md), [dados finais por aventura](../entregas/evidencias-0.1.18/balanceamento/balance018.csv), [resumo final CSV](../entregas/evidencias-0.1.18/balanceamento/summary.csv) e [resumo final JSON](../entregas/evidencias-0.1.18/balanceamento/summary.json). O arquivo `balance018-before-pack.csv` preserva a rodada anterior de 6.192 linhas, sem a revisão complementar dos alvos; não é a evidência do B.3 final.

Nas seeds reservadas, 256 lutas por variante/política:

| Métrica | BOT B.2 → B.3 | BOT_PONTE B.2 → B.3 |
|---|---|---|
| Mediana de turnos de Kael | 7 → 6 | 7 → 6 |
| Rhen chegou a U | 49,22% → 76,56% | 85,16% → 99,22% |
| Primeiro U de Rhen entre disponíveis | T7 → T6 | T6 → T5 |
| Ilsa chegou a U | 90,62% → 93,75% | 96,09% → 99,22% |
| Primeiro U de Ilsa entre disponíveis | T6 → T5 | T6 → T5 |
| Ressonância | 21,09% → 35,16% | 62,50% → 68,75% |

Todos os bots venceram e não houve Caídos. As 256 lutas reservadas de Kael por política terminaram em 5–7 turnos no B.3. Isso apoia a mudança de cadência sob essas políticas, sem provar diversão, dificuldade adequada ou valor percebido do Supremo. A perda média de Vida total no encontro inicial reservado passou de 0,56 para 2,58 em BOT e de 0,36 para 2,09 em BOT_PONTE; na combinação sem papéis, era 0,80 e 0,55. Esses agregados misturam as duas rotas. Na vila especificamente, BOT foi de 1,125 para 5,156 de Vida perdida em média e de 30/128 para 84/128 lutas com alguma perda; com pings, 0,719→4,172 e 24/128→70/128. Rastros continuou sem perda de Vida sob essas políticas. A mediana do encontro permaneceu em dois turnos. Os papéis aumentaram a pressão observada, ainda pequena: não anunciar o desafio dos lobos como resolvido ou humanos como adequadamente desafiados.

| Problema | Intervenção do ciclo | O que observar |
|---|---|---|
| Lobos percebidos como fáceis | Mordida 8 e papéis complementares da dupla, sem aumentar a Vida | Mais decisões úteis de ataque/defesa, sem prolongar tutorial ou bloquear iniciante |
| Kael percebido como demorado | Reduzir Vida em conjunto com antecipação do clímax | Turnos e tempo real; cauda de lutas longas e queda de heróis |
| U difícil e pouco compensador | Comparar limiar menor e impacto maior de Rhen/Ressonância | Primeiro U disponível/usado, ações investidas, valor ofensivo e defensivo |
| Ponte exige explicação demais | Clarificar enviar, receber, fusão e Centelhas possíveis | Compreensão sem consultar regra; sucesso de coordenação e falhas por ID/ordem |
| Vitória parece vazia | Mostrar progresso persistente real | Testador explica o ganho e entende a próxima meta |

**T de cadência:** encontro de abertura curto, aproximadamente três a quatro turnos, e Kael aproximadamente cinco a sete, com primeiro U aproximadamente entre T4 e T6 e útil antes da cauda da luta. Com medidor de seis, teto de duas por turno e ativação no início seguinte, o primeiro U natural é possível em T4; T3 não é possível sem bônus de setup. São referências para análise, não promessa de duração em todas as seeds. Registrar mínimo, mediana e cauda; não esconder derrotas ou estratégias que pioraram. Não medir Ilsa só por dano: incluir Guarda, redução/controle, promoção válida, prevenção de queda e contribuição percebida.

Manter as próximas comparações identificadas e separar solo com cada herói, bots de exploração e dupla humana. A simulação responde legalidade/cadência sob uma política; a sessão humana responde compreensão, sensação de poder e vontade de repetir. Observar regressões e a cauda de duração antes de ampliar conteúdo.

## 4 Vitória, progresso e retomada

O perfil local `VictoryProgress` guarda os IDs das vitórias naturais e sua contagem no mesmo aparelho. São seis conquistas: Vila protegida/Rastros revelados ao vencer cada encontro inicial; Cinzas superadas ao derrotar Kael e abrir o bestiário; Selo da Vila/Selo dos Rastros ao concluir o arco pela respectiva rota; Em uníssono ao vencer uma luta em que houve Ressonância. Repetições contam como vitórias por tentativa, sem duplicar conquistas. Cenários com U pronto e demais referências não concedem progresso. O diário pode ser consultado no início e no encerramento.

A recompensa da vitória de Kael deve informar: o que acabou de ser obtido, o que já existia, a rota concluída e a outra rota disponível para uma nova aventura. O ganho é o registro que a pessoa pode consultar. Não anunciar carta, desafio, variante ou item que ainda não tenha função implementada. Não criar moedas, atributos permanentes, loja ou botão de anúncio inoperante.

O perfil sobrevive a iniciar outra aventura e a repetir uma luta. O resultado confirmado concede progresso por `combatId:attemptId`, no máximo uma vez. Gravar perfil e resultado no mesmo snapshot/commit antes da animação; matar o processo antes/depois desse commit não pode duplicar a conquista. Dados antigos sem perfil não recebem conquistas presumidas. Save de ruleset incompatível continua preservado/exportável e não apaga perfil.

**Aceite:** vitória de encontro entra no histórico; medalhas de vila/rastros são distintas; Ressonância concede a conquista correta; Kael libera bestiário; cenário de referência não concede; repetir confirmação e reabrir app não duplica; nova aventura conserva progresso. A UI não pode declarar “salvo” se a persistência falhou.

## 5 Product design e opções de carta

O ciclo funcional conserva arte, molduras, identidade e dimensões atuais. Melhorar texto da Ponte e U, seleção legal, explicação de benefício e resultado da vitória é parte da clareza necessária. O botão do Supremo deve informar disponibilidade/janela e seu efeito real; o texto não deve prometer o plano secreto do parceiro. O menu da Ponte precisa diferenciar causar dano de enviar para cooperação e explicar quando a fusão concede Centelhas.

Três estudos foram apresentados com Corte Solar Bronze e o mesmo efeito: **A Solvarra refinada**, **B Janela de arte** e **C Arte até as bordas**. Ver [prévia HTML](previews/cartas-0.1.18/index.html), [comparação completa](previews/cartas-0.1.18/comparativo-cartas.png) e [comparação vertical](previews/cartas-0.1.18/comparativo-mobile.png). O leque repete cartas para comparação visual, não é um estado de combate. **Em 23/10/2026 o autor escolheu C**, pedindo Bronze/Prata/Ouro mais claros. A continuidade 0.1.19 aplica arte até as bordas e faixa exposta com metal, inicial, marcas e nome do rank, preservando as regras B.3. As capturas originais permanecem históricas. Captura de navegador não substitui validação no Android, fonte ampliada, toque ou acessibilidade.

## 6 Produtos e acesso

| Oferta futura | O que a pessoa recebe | Modelo candidato |
|---|---|---|
| Base | Mundo base, Rhen/Ilsa, cartas/oponentes básicos, campanha preparada e progresso | Gratuito |
| Mundo | Aventuras, encontros, ambientação e eventuais regras ambientais anunciadas | Compra única |
| Herói | Personagem e conjunto inicial completo das suas cartas | Compra única |
| Técnica/conjunto | Efeitos conhecidos com condições e espaços de equipamento definidos | Compra direta |
| Variante visual | Apresentação alternativa claramente separada da mecânica | Compra direta |
| Super Mestre | Serviço generativo de condução, memória e variação de aventura | Assinatura a testar |

Pacote de mundo precisa entregar profundidade coerente com a oferta; uma troca de fundo é uma variante visual. Herói e cartas próprios são um conjunto utilizável, sem exigir compras de duplicatas para funcionar. Técnicas substituem os três espaços pessoais conforme GDD, preservando três cópias por técnica e o deck de 12 com a Ponte; não vender ação, posição extra ou rank automático.

O cruzamento de fantasias ocorre sobre contratos mecânicos legíveis: tipo, alvo, duração, custo, rank e estado continuam reconhecíveis. Conteúdo oficial de franquias não está licenciado; ninja e mecha são direções de fantasia para personagens e nomes originais. Não prometer compatibilidade ilimitada de qualquer regra inédita. Testar interações com um segundo mundo, um herói e uma técnica antes de multiplicar o catálogo.

Não tratar fortalecimento deliberado seguido de enfraquecimento para vender a próxima carta como estratégia aprovada. Conteúdo pode ser espetacular, forte em uma condição e diferente; seus custos precisam acontecer nas partidas. Medir desempenho do básico e do pago, tempo de conclusão, contribuição de suporte e compreensão antes de afirmar equilíbrio. A alegação sobre práticas de Marvel Snap não foi estabelecida como fato nesta análise.

## 7 Super Mestre, serviço e economia

O Super Mestre é opcional. Aventuras preparadas e conteúdo comprado continuam utilizáveis sem depender de sua assinatura nos modos compatíveis. **T:** uma assinatura do anfitrião conduz a aventura da dupla; o convidado usa o conteúdo emprestado durante aquela aventura e compra para possuir/equipar independentemente. Essa é hipótese de acesso a testar, não direito vendido.

A IA propõe narrativa, escolhas, memória e monstros/encontros estruturados. O motor valida catálogo, orçamento de dificuldade e efeitos; texto livre não altera regras, recompensas ou direitos de compra. Novos monstros começam por combinações de ações e atributos suportados. Geração livre de mecânicas inéditas fica F. Imagens, voz e frequência de geração precisam de orçamento e medição próprios; não incluir tudo em uma promessa de uso ilimitado.

Medir custo por aventura concluída e por dupla ativa, separando texto, imagem/áudio, memória, retries, moderação, armazenamento e infraestrutura. Somar produção, suporte, taxas, tributos, reembolsos e aquisição. Incluir testes gratuitos, convidados e cauda de uso pesado. A receita líquida precisa cobrir esse total e a contribuição necessária para manter o produto. Uma margem positiva por assinante que ignora os demais usuários não demonstra sustentabilidade.

Preços e limites serão hipóteses até medir uso e disposição real de compra. Não prometer IA vitalícia/ilimitada financiada por uma compra única. A [política de assinaturas da Google Play](https://support.google.com/googleplay/android-developer/answer/9900533?hl=en), consultada em 23/10/2026, exige valor recorrente e orienta compra avulsa para benefícios efetivamente únicos. Essa distinção apoia a embalagem, sem provar demanda. Na integração/publicação, considerar denúncia dentro do app e tratamento de conteúdo restrito conforme a [política de conteúdo gerado por IA](https://support.google.com/googleplay/android-developer/answer/13985936?hl=en). São gates futuros; não bloqueiam o APK offline.

**T/F — moedas e anúncio:** avaliar recompensa-base recebida sem anúncio e opção expressa de assistir para um bônus. “50 moedas +25 opcionais; item por 300” é exemplo de estudo, não economia aprovada nem preço real. Só propor valores após modelar esforço, repetição, oferta e receita. Não implementar SDK, carteira, compra de moeda ou anúncio neste APK.

O piloto começa no encerramento da aventura, comparado com grupo sem oferta; encontros intermediários e teto de duas ofertas por dia são hipóteses posteriores. Nunca inserir entre inimigos da mesma luta. Continuar segue disponível sem anúncio/conexão, com a recompensa-base preservada. Em dupla, ninguém precisa assistir para liberar o parceiro. Bônus só depois de confirmação válida da rede, com transação idempotente; não depender de cronômetro local nem prometer duração fixa de vídeo. Moedas priorizam cosméticos e técnicas selecionadas; mundos/heróis e consumo de IA mantêm orçamento próprio. Ver [detalhe vigente no GDD](../game_design_document.md#131-experimento-futuro-de-anúncio-recompensado) e [regras do AdMob](https://support.google.com/admob/answer/7313578?hl=en).

A conta de receita usa impressões monetizadas/1.000 × eCPM observado. Qualquer eCPM citado antes da operação é cenário, não previsão. Medir também abandono, retorno, progresso de quem recusa e compras substituídas pelas moedas: maximizar visualizações isoladamente não é o critério de sucesso.

## 8 Sequência e gates

| Etapa | Entrega concreta | Gate para avançar |
|---|---|---|
| 0.1.18 | Equilíbrio escolhido, Ponte/U claros, perfil e APK debug | Testes de regras/retomada, comparação identificada, build e validação registrados com limites |
| Pesquisa de gameplay | Dez duplas alternando Rhen/Ilsa, solo com ambos | Entendimento da contribuição, recompensa e vontade espontânea de repetir |
| Conteúdo demonstrador | Um segundo mundo, um herói e uma técnica, sem cobrança | Jogáveis com o básico; oferta e compatibilidade compreendidas |
| Piloto de mestre | Continuidade, qualidade, custo/latência e fallback observados | Uso recorrente útil e custo sustentável, incluindo convidados/testes |
| Piloto comercial | Oferta direta conhecida e eventual serviço recorrente | Restauração de direitos, suporte, contribuição e oferta compreendida |
| Expansão | Catálogo e alcance maiores | Repetição, qualidade e capacidade de produção demonstradas |

**T de pesquisa inicial:** sete de dez duplas pedindo outra aventura e oito compreendendo recompensa e contribuição do parceiro são sinais para iterar, não taxas de mercado. Para a oferta, pedir que expliquem com suas palavras o que é mundo, herói, técnica e serviço. Medir retorno voluntário individual/com parceiro depois, sem transportar intenção declarada para retenção ou receita. Nenhuma cobrança, publicação em loja ou telemetria remota está autorizada por esta entrega.

## 9 Registro da implementação

Plano implementado no APK `0.1.18`/code `19`, regras B.3, conteúdo `0.1.0`, bot `bridge-2` e schema `1` com progresso opcional. [Pacote e validação executada](../entregas/VALIDACAO-APK-0.1.18.md): compilação, 59 testes JVM do motor, 82 do app, matriz Android e atualização no emulador. A comparação de 8.256 aventuras continua sendo simulação JVM, separada dos testes Android. Telefone físico, aventura humana completa, diversão e receita não foram avaliados. Três estudos de carta apresentados, sem aplicar nova moldura. IA, publicidade e comércio seguem futuros; consultar os logs do registro de validação, não inferir execução desta documentação.

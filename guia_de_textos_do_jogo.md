# Textos de combate de Ressonância

23 de outubro de 2026 · regras `5.0-B.3`

Alinhado ao [GDD vigente 5.0](game_design_document.md). Números são base de implementação ainda sujeitos a playtest. O [primeiro APK](INICIO_DESENVOLVIMENTO_ANDROID.md) usa cenas preparadas, sem IA online nem compra.

A escrita combina nomes de fantasia com efeitos que o jogador consegue prever. Cada carta informa o que faz, quem afeta e quanto tempo dura. A interface distingue consultar, escolher e confirmar uma ação. Os valores abaixo são os valores base do GDD, antes de bônus e modificadores.

## Voz e vocabulário

Os nomes das técnicas carregam a fantasia. O texto de regra orienta a decisão: “cause”, “ganhe”, “conceda”, “promova”, “remova”. Uma frase curta de ambientação pode acompanhar a carta aberta, separada do efeito. Ela não pode prometer uma vantagem que a regra não oferece.

| Conceito | Texto para o jogador | Uso |
|---|---|---|
| HP | Vida | Indicador e descrições |
| PA | Ações | Contador e custo; no motor, continua sendo PA |
| Rank | Bronze, Prata, Ouro e estrelas | Evolução da carta |
| Grade | Mão | Conjunto visível de cartas; posição e adjacência continuam seguindo o GDD |
| Buff ou debuff | Efeito positivo ou negativo | Descrições acessíveis |
| Preparar uma escolha | Escolher para este turno | Adiciona uma ação ao planejamento |
| Resolver a escolha | Confirmar ações | Encerra o planejamento do jogador |
| Ultimate | Supremo | Golpe especial alimentado por Centelhas |

Manter Guarda, Chamuscar, Centelhas, Ponte e Exílio como termos próprios. A explicação fica disponível na carta aberta. Cor, brilho e nomes de técnicas não substituem o texto de regra.

### Ritmo e voz da dupla

O texto acompanha a decisão que está na tela. Primeiro vem uma pergunta ou um verbo curto; a regra detalhada fica na carta, na ajuda ou no relatório. No fluxo de jogo, usar “parceiro”, “dupla”, “jogada” e “ação”. Reservar “ID físico”, “slot”, “determinístico”, “ruleset” e “log” para ferramentas de investigação.

Convidar à cooperação com possibilidades concretas: proteger alguém, fortalecer uma carta de Rhen, preparar a Ponte ou combinar Supremos. O convite não escolhe pelo parceiro nem garante que um combo acontecerá. Sinais comunicam intenção; cada pessoa continua dona de suas escolhas.

| Momento | Direção de texto aplicada |
|---|---|
| Escolha do modo | “Como vocês vão jogar?” |
| Escolha de herói | “Quem você vai ser?”; Rhen abre caminho e protege; Ilsa fortalece Rhen e freia o inimigo |
| Escolha de Guarda | “Quem vamos proteger?” |
| Elo | “Fortaleça Rhen: escolha até … carta(s)” |
| Revisão | “Cartas prontas, Rhen?”; preservar “Confirmar ações” para encerrar o plano |
| Reprodução | “A dupla em ação”; a carta jogada do parceiro pode ser revelada, a mão restante continua protegida |
| Resumo | “O que vocês fizeram juntos”; mostrar proteção, controle e cartas enviadas junto do dano |
| Treino | “Treinar combos”; indicar que mãos e inimigos são preparados e os resultados ficam separados da aventura |

Usar frases curtas sem esconder custos, duração ou consequência. A prévia lembra: “A jogada do parceiro ainda pode mudar esta prévia.” A passagem do aparelho preserva o plano confirmado e deixa claro quem deve tocar para continuar.

No APK 0.1.5, M aparece como **Mover grátis**, separado visualmente das três ações e acompanhado de “Antes das ações”. Escolher uma ação sem alvo mantém a carta naquele espaço com “Escolha o alvo”; o efeito só acontece ao confirmar o turno. Mover Elo ou Postura comunica reorganização da mão, sem anunciar o efeito da carta jogada.

## Hierarquia da carta

1. Nome e rank identificam a habilidade.
2. Uma frase opcional dá voz ao personagem.
3. O efeito descreve resultado, alvo e duração.
4. Um detalhe expansível explica a palavra-chave, quando necessário.
5. Custo, alvo e indicação de valores base ficam juntos, antes da ação de escolha.

Números na arte não devem ser confundidos com uma previsão de dano. A carta aberta identifica “Valores base”. Quando houver uma prévia calculada pelo motor, usar “Dano previsto” e mostrar os modificadores que produziram o resultado.

## Textos da tela e dos estados

| Situação | Texto |
|---|---|
| Inimigo prestes a agir | Ataque: 18 em Rhen · 8 em Ilsa |
| Três ações livres | 3 ações disponíveis |
| Uma ação livre | 1 ação disponível |
| Todas as ações escolhidas | Sem ações disponíveis |
| Escolher uma carta | Escolher para este turno |
| Carta já escolhida | Desfazer escolha |
| Tentar escolher com o plano cheio | Você já escolheu suas ações |
| Confirmar sem nenhuma ação planejada | Passar a vez |
| Confirmar uma ação | Confirmar 1 ação |
| Confirmar duas ações | Confirmar 2 ações |
| Planejamento confirmado | Ações confirmadas |
| Parceira confirmou | Ilsa está pronta |
| Ping de intenção da parceira | Vai congelar um inimigo. |
| Supremo bloqueado | Faltam 4 Centelhas |
| Leitor de cartas | 1 de 6; Ler carta anterior; Ler próxima carta |

“Escolher” reserva a ação; o efeito não acontece nessa etapa. “Confirmar” encerra a escolha. “Vai congelar” comunica intenção e não garante o resultado, pois o alvo e o estado ainda podem mudar durante a resolução.

### Leitura do plano e prenúncio

Textos da rodada 2 (L1-1, L1-2, L1-3 e L1-6). Todo número vem do motor; a tela não soma nem estima.

| Situação | Texto visível | Leitor de tela |
|---|---|---|
| Alvo de uma carta, com o dano que o motor prevê | ◎ −8 | Escolher alvo, 8 de dano |
| Alvo que cai com esse golpe | ◎ −8 · cai | Escolher alvo, 8 de dano, cai |
| Alvo que só recebe golpe adiado | ◎ 6 no fim | Escolher alvo, 6 de dano no fim do turno |
| Resumo da carta sem alvo escolhido, dano diferente por alvo | 6 a 8 de dano | o mesmo |
| Seu plano tira Vida e Guarda | Seu plano: −8 · −3 Guarda | Seu plano: tira 8 de Vida, de 20 para 12, tira 3 de Guarda |
| Seu plano derruba o inimigo antes de ele agir | Seu plano: Cai antes de agir · evita 12 | Seu plano: …, cai antes de agir, evita 12 de dano anunciado |
| Seu plano cancela a intenção | Seu plano: Intenção cancelada · evita 6 | Seu plano: cancela a intenção, evita 6 de dano anunciado |
| Golpes anunciados contra um herói | 24 anunciado | Golpes anunciados contra Rhen: 24, de 2 inimigos |
| Seu plano muda os golpes anunciados | 24→12 anunciado | … Com seu plano: 12 |
| Próximo passo certo do inimigo | Depois: Mordida | Próxima intenção prevista: Mordida. Nenhuma ação muda essa previsão |
| Golpe carregado mais adiante | Depois: Mordida · golpe carregado em 3 turnos | … Golpe carregado em 3 turnos |
| Prenúncio que depende do Alfa | Depois: Resposta ao Chamado · se Lobo Alfa seguir de pé | … Só se Lobo Alfa seguir de pé |
| Prenúncio que depende da Carga | … · se a Carga não for cortada | … Só se a Carga não for cortada |
| Prenúncio que depende de controle | … · se não for congelado nem atordoado | … Só se não for congelado nem atordoado |
| Seu plano já congela o inimigo | … · com seu plano (e as demais condições, se houver: “com seu plano e se a Carga não for cortada”) | … Se seu plano for cumprido e … |
| Abrir os sinais da dupla | Combinar (com sinais: Combinar · 2) | o mesmo |
| Sinais do parceiro na ficha dele | Vou atacar +1 | Ilsa sinalizou: Vou atacar, Vou proteger |
| Sinais na tela de passar o aparelho | Ilsa sinalizou · Vou atacar · Pede Elo na ação 2 | o mesmo |

“Seu plano” lembra que a jogada do parceiro ainda pode mudar o resultado. “Anunciado” é o golpe bruto que o inimigo revelou, antes de Guarda, Postura ou corte do Especial: não é previsão de dano no herói. Um prenúncio que o motor não garante sempre termina com a condição, em itálico; nunca aparece como certo.

Se uma ação falhar na resolução, dizer o que ocorreu com o alvo e com o custo. Exemplos de formato: “A carta marcada saiu da mão. A promoção não aconteceu. 1 ação foi gasta.” ou “A carta está Em trânsito. Ela só poderá agir no próximo turno.” O motor confirma o resultado; a apresentação explica o ocorrido.

## Cartas básicas de Rhen

### Corte Solar

Ambientação: “A lâmina risca o céu em brasa.”

| Rank | Efeito |
|---|---|
| Bronze | Cause 10 de dano a um inimigo. |
| Prata | Cause 16 de dano a um inimigo e aplique 1 acúmulo de Chamuscar. |
| Ouro | Remova a Guarda de um inimigo antes do golpe. Cause 26 de dano e aplique 2 acúmulos de Chamuscar. |

### Postura do Leão

Ambientação: “Fiquem atrás de mim.”

| Rank | Efeito |
|---|---|
| Bronze | Até o fim deste turno, os inimigos miram você e você recebe 20% menos dano. |
| Prata | Até o fim deste turno, os inimigos miram você. Receba 35% menos dano e contra-ataque com 8 de dano a cada golpe recebido. |
| Ouro | Até o fim deste turno, os inimigos miram você. Receba 35% menos dano, fique imune a efeitos negativos e contra-ataque com 14 de dano a cada golpe recebido. |

### Investida Rubra

Ambientação: “O primeiro passo já é um golpe.”

| Rank | Efeito |
|---|---|
| Bronze | Cause 8 de dano a um inimigo e ganhe 4 de Guarda. |
| Prata | Cause 12 de dano a um inimigo e ganhe 8 de Guarda. |
| Ouro | Cause 18 de dano a todos os inimigos e ganhe 10 de Guarda. |

### Sol Absoluto

Ambientação: “Que o amanhecer atravesse as cinzas.”

Efeito: “Remova a Guarda de um inimigo antes do golpe. Cause 60 de dano.”

O GDD 5.0 fixa a remoção de Guarda antes do dano. O Supremo não recebe o bônus de Brasa Crescente, que é reservado às cartas de Ataque.

### Clareza de recurso e vitória na 0.1.18

Medidor: seis Centelhas, teto de duas por turno, disponibilidade no início seguinte e janela de dois turnos; expirar devolve três. Distinguir “Medidor completo · Supremo libera no próximo turno” de “Supremo pronto”. A Ressonância acrescenta 50 fixos e cancela a intenção conforme o GDD. No código, valores vêm do catálogo, não de cópias desses textos.

Ponte: distinguir “Fusão possível” de “Só transfere · sem Centelha para quem envia”. O detalhe informa que a borda pode mudar e que medidor/teto/U limitam o ganho de cada herói. Não prometer o resultado do plano secreto do parceiro.

Vitória: “Recompensa salva no diário” só aparece após commit do resultado e do progresso. Listar conquistas novas pelo nome; em repetição, “Mais uma vitória registrada para a dupla”. Indicar o próximo selo da rota atual enquanto a aventura estiver em curso, e a rota restante depois do encerramento. Não anunciar moeda, variante ou carta ainda não implementada.

## Cartas básicas de Ilsa

### Prisão de Cristal

Ambientação: “O silêncio também pode prender.”

| Rank | Efeito |
|---|---|
| Bronze | Cause 8 de dano a um inimigo. |
| Prata | Cause 10 de dano a um inimigo e congele-o. |
| Ouro | Cause 14 de dano a um inimigo. Aplique Congelar e Estilhaçar. |

O cristal da ilustração identifica a técnica. A descrição Bronze não promete congelamento; esse efeito começa em Prata.

### Elo de Inspiração

Ambientação: “Sua faísca ainda pode crescer.”

| Rank | Efeito |
|---|---|
| Bronze | A próxima carta de Ataque de Rhen jogada neste turno causa +4 de dano. |
| Prata | Promova 1 carta Bronze de Rhen para Prata. |
| Ouro | Promova até 2 cartas de Rhen em 1 rank, até Ouro. Envie esta carta e suas cópias fundidas ao Exílio até o fim do combate. |

Regras complementares na inspeção: “A dupla pode usar 1 Elo de Inspiração por turno. As cartas promovidas ficam Inspiradas e não se fundem neste turno.” No Ouro, mostrar o Exílio antes da escolha, pois ele muda o restante do combate.

### Véu Espelhado

Ambientação: “A luz toma o lado de quem protege.”

| Rank | Efeito |
|---|---|
| Bronze | Conceda 8 de Guarda a um aliado. |
| Prata | Conceda 12 de Guarda a um herói. Até o início do próximo turno, ele devolve 4 de dano por golpe direto recebido, mesmo quando a Guarda absorve tudo, se continuar de pé. |
| Ouro | Conceda 12 de Guarda a cada herói. Até o início do próximo turno, cada um anula o próximo efeito negativo que receber. |

### Reescrever Destino

Ambientação: “A história ainda pode mudar.”

Efeito: “Cause 30 de dano a todos os inimigos. Reduza em 2 a Carga de cada chefe ou elite e conceda 15 de Guarda aos dois heróis.”

Ajuda da Carga: “Se um Especial já foi anunciado, reduzir sua Carga enfraquece o dano em 20% por ponto removido, até 40%. Isso não cancela o ataque.” A soma dessa mitigação com outras reduções respeita o teto de 60% do GDD.

## Ponte Flamejante

Ambientação: “Sua chama alcança o outro lado.”

| Rank | Efeito |
|---|---|
| Bronze | Cause 9 de dano a um inimigo. Esta carta também pode ser enviada à sua dupla. |
| Prata | Cause 15 de dano a um inimigo. Esta carta também pode ser enviada à sua dupla. |
| Ouro | Cause 24 de dano a um inimigo e aplique 1 acúmulo de Chamuscar. Esta carta também pode ser enviada à sua dupla. |

Jogar e enviar são alternativas de 1 ação cada. O APK oferece ambos os verbos; a transferência usa o motor e preserva o dono de cada carta.

## Explicações de palavras-chave

| Termo | Explicação |
|---|---|
| Guarda | Absorve dano antes da Vida. A Guarda dos heróis termina no início do próximo turno. |
| Chamuscar | O alvo recebe 10% mais dano por acúmulo, por 2 turnos. Máximo de 3 acúmulos. Reaplicar renova a duração. |
| Provocar | Os inimigos precisam mirar o herói que provocou, durante o tempo indicado pela carta. |
| Congelar | Cancela uma intenção do inimigo. Ele já fica resistente a novo controle comum até o fim dos dois turnos seguintes. A Ressonância ignora essa resistência. |
| Estilhaçar | A próxima carta de Ataque usada nesse alvo causa 50% mais dano. |
| Inspirada | A carta foi promovida e não pode se fundir neste turno. |
| Exílio | A carta e as cópias fundidas ficam fora do combate até ele terminar. |
| Em trânsito | A carta acabou de chegar pela Ponte. Não pode ser usada, movida nem reenviada até o fim do turno. |

O bônus de Chamuscar e Estilhaçar participa do cálculo e dos limites de bônus do GDD. As explicações ensinam o efeito; o cálculo final continua a cargo do motor.

## Supremo e cooperação

Ajuda do Supremo: “Funda cartas durante suas ações para ganhar Centelhas. Ao chegar a 6, o Supremo fica pronto no início do próximo turno. Você terá 2 turnos para usá-lo.” No app, o 6 e os 2 turnos vêm do catálogo (`sparkMeterMax`, `ultimateWindowTurns`); a versão anterior deste guia dizia 8, do GDD v4.

Cada herói enche o próprio medidor com as próprias fusões. Nenhum texto de ambientação pode dizer que os combos dos dois alimentam um Supremo comum (correção do prólogo no Lote 2).

Essa ajuda orienta a fonte principal de Centelhas sem afirmar que toda fusão dá carga: fusões da compra e da promoção não dão Centelhas. Efeitos específicos, como a Calmaria de Ilsa, seguem suas próprias descrições.

Para o estado pronto, usar “Supremo pronto” e informar quando expira. Quando os dois puderem usá-lo juntos, a chamada pode ser “Os dois Supremos estão prontos. Ataquem juntos neste turno.” Isso convida à cooperação sem confirmar a ação pelo jogador.

## Dicas da primeira partida — APK 0.1.8

O convite “DICA DA PRIMEIRA PARTIDA” oferece uma explicação por situação, sem interromper automaticamente a escolha. O título indica uma decisão: “Leia a intenção”, “Carta, depois alvo”, “Jogar ou enviar?”, “Fortaleça Rhen” ou “Seu Supremo está pronto”. O corpo explica a regra e sua consequência em poucas frases, sem executar a jogada pelo jogador.

“Entendi” marca a dica como lida; “Voltar à partida” fecha sem marcar; “Dispensar dicas” interrompe os convites. “Reiniciar dicas da primeira partida” fica nas opções. Em dupla local, cada herói tem seu próprio progresso e a tela de passagem não expõe o aprendizado da mão seguinte.

Números das dicas consultam o catálogo central. Elas distinguem Mover de Jogar, fusão de promoção, base de prévia, Centelhas de Carga e mitigação de cancelamento. O mapa de situações e regras está em [cartas e dicas](docs/design-system-cartas-e-dicas.md). A ajuda completa e o efeito por rank continuam disponíveis no leitor e no Menu.

### Dicas da primeira luta enxutas (MOB-6, Lote 2)

Só quatro dicas aparecem sempre, nesta ordem: “Leia a intenção”, “Carta, depois alvo”, “Fusão alimenta o Supremo” e, quando há uma ação escolhida, “Escolher ainda é preparar” (que manda tocar em Lutar). As outras esperam o termo surgir na luta do próprio herói:

| Dica | Quando aparece |
|---|---|
| “Aproxime cartas iguais” | Há duas cartas iguais, que ainda fundem, separadas na mão |
| “Sua brasa continua crescendo” (Rhen) | Rhen já ganhou uma Centelha na luta |
| “Proteção traz Calmaria” (Ilsa) | A partir do 2º turno, depois de um turno sem perda de Vida |
| “Renove uma carta no fim” | A partir do 2º turno, com uma carta selecionada |
| “Combinem a próxima jogada” | A partir do 2º turno |
| Supremo, Especial, Ponte, Elo, Controle, Defesa, Em trânsito, Inspirada | Como antes: quando a situação ou a carta selecionada aparece |

Textos alterados:
- “Fusão alimenta o Supremo” agora leva a regra da fusão: “Cartas iguais vizinhas fundem sozinhas até Ouro. Cada ação com fusão dá até 1 Centelha (teto N/turno). Com N, o Supremo acende.”
- “Combinem a próxima jogada”: “Toque em Combinar para enviar até 2 sinais rápidos para a dupla.” (antes: “Use Combinar no menu…”; o botão saiu do ☰ no Lote 1).

As chaves das dicas não mudaram: quem já leu uma dica antes desta versão não a vê de novo.

## Jornada: marco de ato, comparação na cena e fim (Lote 2)

| Situação | Texto |
|---|---|
| Chegada a um ato depois do primeiro | Título “Ato 2 de 5”; linha “Progresso salvo · próxima luta ~5 min”; botões “Continuar” e “Parar aqui” |
| Linha curta de cada opção da cena (UX-7) | “Luta · +5 Diamantes”, “Luta · +5 Diamantes · Kael −1 Carga”, “Luta · +5 Diamantes · +10 Diamantes no ato”, “Sem luta · Cura total”, “Sem luta · Cura 40% · +4 na Ponte”, “Sem luta · Cura 40% · Mercador”, “Prova sem luta · Carta emprestada”, “Prova · luta se falhar · Kael −1 Carga · Carta emprestada” |
| Luta que o perfil já descobriu | “Luta · já descoberto” |
| Era que ainda não paga (Voltéria piloto) | “Luta · sem Diamantes” |
| Opção sem efeito mecânico | “Sem luta e sem prêmio” |
| Fim da jornada, resumo | “Vida ao fim: Rhen x/y · Ilsa x/y” |

Os números da linha curta vêm do catálogo (`CollectionCatalogue.rewardFor`, `JourneyBalance`); o painel fixo “O que muda” continua com o texto completo do motor. O “~5 min” é a estimativa B do MOB-6, guardada em `JourneyPacingCatalogue`, até o registro de produto medir a mediana real. O marco só aparece ao chegar de outro ato, nunca ao reabrir uma jornada salva.

O fim da jornada narra só o fecho da história: “A armadura de cinzas de Kael se desfaz em fagulhas silenciosas diante de Rhen e Ilsa. A Ordem do Elo registra a jornada pelas Cinzas de Solvarra.” A frase do motor com “Com 5 atos vencidos (Vida final …)” não aparece mais na tela; a Vida foi para o resumo “Atos vencidos”.

## Textos corrigidos sem lore nova (incoerências 6, 7 e 9 do storytelling, Lote 2)

| Onde | Antes | Depois |
|---|---|---|
| Prólogo, slide 2 | “Cada combo alimenta o Supremo dos dois.” | “Cada um acende o próprio Supremo ao fundir cartas.” |
| Como jogar, página 1 | “…por escolhas, combates e uma fogueira até enfrentar Kael.” | “…por uma jornada de escolhas e combates até enfrentar Kael.” |
| Rótulo da luta com a Sentinela de Lasca | “Rota dos Rastros · Ruínas da Lasca” | “Rota dos Rastros · Sentinela de Lasca” (a luta é no ato 1, longe das ruínas) |
| Fim da jornada | “…Com 5 atos vencidos (Vida final Rhen x/y, Ilsa x/y), a Ordem do Elo registra…” | Narração sem números; “Vida ao fim: …” no resumo |
| Este guia, ajuda do Supremo | “Ao chegar a 8” | “Ao chegar a 6” |

Ficaram de fora, registrados para quando a lore canônica (AUT-5) for decidida: a fala gravada do prólogo “…descobrem que suas Faíscas só despertam o Supremo quando agem em sintonia” (`NarrationAssets.kt:140`, exige regravar a voz, vai com o ST-1); “Só a loja a torna sua para sempre” na cena da carta emprestada (texto do motor, `JourneyDirector`); “Ilsa tece o gelo” e “guardiã do gelo” (identidade da Ilsa, incoerência 4); “General das Cinzas” e “Guarda avançada” (identidade de Kael, incoerência 2).

## Pedido de exportação do teste (PR-2, Lote 2)

Aparece uma vez por gatilho: no fim da 1ª jornada (na tela do fim ou no Início) e a partir do D7 (só no Início, nunca no mesmo dia de outro pedido). Nunca numa luta.

| Elemento | Texto |
|---|---|
| Título, fim da 1ª jornada | “Primeira jornada concluída” |
| Título, D7 | “Uma semana de Ressonância” |
| Corpo | “Responda 3 perguntas e exporte o relatório do teste. Nada sai do aparelho sozinho: você escolhe com quem compartilhar.” |
| Pergunta 1 (Sim / Talvez / Não) | “Quer outra jornada?” |
| Pergunta 2 (texto livre) | “O que você decidiu junto com o parceiro?” |
| Pergunta 3 (texto livre) | “O que faltou?” |
| Botões | “Responder e exportar”; “Agora não” (Voltar vale o mesmo que “Agora não”) |
| Respostas guardadas sem relatório na sessão | “Respostas guardadas neste aparelho. Nenhum relatório registrado nesta sessão ainda: exporte depois em Opções · Exportar relatório de feedback.”; botão “Entendi” |
| Seção do relatório exportado (Markdown) | “Respostas do testador (registro local deste aparelho)”; “Pedidos de exportação: fim da 1ª jornada (respondido, aaaa-mm-dd) · D7 (agora não, …)”; resposta vazia aparece como “sem resposta” |

## Replay e preferências (Lote 2, trilha A1)

Consolidado de [`A1-replay-ritmo.md`](docs/time-gameplay/rodada-3/A1-replay-ritmo.md):

| Situação | Texto |
|---|---|
| Preferência em Mais › Do seu jeito | “Vibração”; explicação: “Um toque curto nos grandes momentos da luta. Desliga junto com o movimento reduzido.” |
| Falha ao gravar a preferência | “Falha ao salvar a preferência de vibração.” |
| Brasão de vitória do replay | “Momento da luta” |
| TalkBack dos retratos no brasão | “Rhen de pé, Ilsa de pé”; “… caído”, “… caída” |
| Placa compacta do inimigo, Especial com Carga reduzida (R-2 da R3) | “(enfraquecido)”, no lugar de “(mitig.)”: a mesma palavra do TalkBack |

## Planejamento: glossário e TalkBack (Lote 2, A2)

Consolidado da §2 de [`A2-planejamento.md`](docs/time-gameplay/rodada-3/A2-planejamento.md) (UX-6, UX-8 e CG-6). “U” e “M” deixam de aparecer sozinhos na tela: Supremo, Centelhas e Mover grátis são escritos por extenso.

| Onde | Antes | Agora |
|---|---|---|
| Botão do Supremo, carregando | “Supremo” / “2/6” | “Centelhas” / 6 marcas + “2/6” |
| Botão do Supremo, medidor cheio / pronto | — | “Supremo · Próx. turno”; “Supremo · N turnos” (“Supremos” se o do parceiro também está pronto) |
| Ficha do herói | “· 2/6 U” / “· U pronto” | “· Centelhas 2/6” / “· Supremo pronto” |
| Fila do plano | “Alvo 1” | o nome da placa (“Eco-Lobo 1”); no chefe, o nome curto (“Kael”) |
| Ler carta, motivo | “M grátis: …” | “Mover grátis: …” |
| Ler carta, botão | “Mover · M grátis” | “Mover grátis” |
| Arraste, escolha | “Mover com M grátis” / “… · M grátis” | “Mover grátis” / “… · Mover grátis” |
| Ajuda “Proteção e controle” | “Fuligem tira seu M grátis…” | “Fuligem tira seu Mover grátis…” |
| Placa compacta, Especial com Carga reduzida | “(mitig.)” | “(enfraquecido)” (R-2, feito pela A1) |
| TalkBack, intenção | “12 → Rhen” | “ataca Rhen com 12”; “… e aplica Fuligem”; “, enfraquecido”; “, corte de 40%”; “ganha 6 de Guarda”; “fortalece os próximos golpes em N”; “ganha N de Carga”; “intenção cancelada” |
| TalkBack, placa do inimigo | — | “Eco-Lobo 1, 55 de 55[, 6 de Guarda]” + a intenção; ação “Escolher alvo”; vencido: “Eco-Lobo 1, vencido” |
| Combinar | “Curar” listado | “Curar” oculto enquanto nenhuma carta cura; um “Curar” já escolhido continua listado, para poder ser retirado |
| Cenário de referência (Início) | “Aproxime dois Impactos com M grátis…” | “Aproxime dois Impactos com Mover grátis…” |
| Cenário de referência (Início) | “Rhen e Ilsa começam com U pronto (6/6 Centelhas)…” | “Rhen e Ilsa começam com Supremo pronto (6/6 Centelhas)…” |
| Sprite no replay (TalkBack) | “Eco-Lobo 1, 55 de 55 Vida, 0 Guarda. 12 → Rhen” | “Eco-Lobo 1, 55 de 55, ataca Rhen com 12” (mais “. ” e a linha da Quebra em Dupla, se houver) |
| Sprite e faixa no planejamento (TalkBack) | duas paradas a mais | sem parada própria; a placa é a única |
| Janela “Combinar” e dica “Combinem a próxima jogada” | “Mande até 2 sinais…” / “…enviar até 2 sinais rápidos…” (número fixo) | mesmos textos; o número vem de `CoopSignalsCatalogue.MAX_PINGS_PER_PLAN` |

Na tela, a intenção continua escrita “12 → Rhen”; só a fala troca a seta por “ataca … com”. As linhas a partir do cenário de referência vêm das “Correções R3” da A2.

## Resumo do turno e bot que avisa antes (Lote 2, E)

Consolidado da §2 de [`E-ligacao-ux4-mob2.md`](docs/time-gameplay/rodada-3/E-ligacao-ux4-mob2.md) (UX-4 e MOB-2). A faixa só formata o `TurnSummary` do core; partes zeradas saem da frase. O bot que avisa antes é uma chave de teste, só na build debug.

| Onde | Texto |
|---|---|
| Faixa do fim do turno (planejamento) | “Causaram 26 · evitaram 12 (Eco-Lobo 1 caiu antes) · Guarda segurou 6”; com várias quedas, “(Lobo 1 e Lobo 3 caíram antes)”; sem nome, “(Inimigo caiu antes)” |
| Faixa, TalkBack | “Resumo do turno 3: Causaram 26; evitaram 12 (…); Guarda segurou 6.”; ação “Rever turno” |
| Faixa, anúncio descumprido | “… · Ilsa mudou de plano” (ou só “Ilsa mudou de plano”, sem resumo) |
| Mais › Para sessões de teste | “Bot avisa antes (bridge-10, teste)”; detalhe “No solo, o parceiro mostra o que vai fazer antes de você planejar.” |
| Falha ao gravar | “Falha ao salvar a preferência do aviso do bot.” |
| Chip do bot | “Ilsa pretende: Atacar” / “Proteger” / “Congelar” / “Ponte → você” / “Supremo” (+ “+1” com dois sinais) |
| Chip do bot, TalkBack | “Ilsa, o bot, pretende atacar e enviar uma Ponte para você. Pode mudar se a luta mudar.” (também “usar o Supremo”, “proteger”, “congelar”) |
| Painel do parceiro (solo) | “Ilsa pretende: Ponte → você” (uma linha por sinal) |
| Combinar, dica da Ponte com o anúncio do bot | “Ilsa pretende enviar uma Ponte para você.” (no lugar de “Deixe uma Ponte na borda para receber.”) |

O chip diz “pretende”, nunca “vai”: o anúncio pode ser descumprido na resolução. Com Ilsa humana, o nome é o do parceiro (“Rhen pretende…”). A dupla local continua com os textos da L1-3 (“Vamos de Ponte? +1”). Nos replays que esperam toque (derrota e descarte de excesso), a mesma linha da faixa entra na legenda “Sequência concluída”; ali, “N na Guarda” fala da Guarda dos inimigos e “Guarda segurou N”, da Guarda dos heróis (achado R5-4, para a sessão com pessoas).

## Limites da revisão

Os textos seguem as cartas iniciais e os fechamentos de regra do GDD 5.0. A mecânica fica no GDD e no motor; alterar uma descrição não é um mecanismo para mudar números. As frases de ambientação são propostas de voz para o jogo.

No APK, usar “Aventura de teste com cenas preparadas”, “Passe o aparelho”, “Repetir esta luta com Vida cheia”, “Recomeçar a aventura” e “Exportar relatório de teste”. Não anunciar geração online ou compra. Brasa Crescente: “Suas cartas de Ataque causam 5% mais dano por Centelha ganha nesta luta, até 30%.” Ganhos recusados pelo teto não contam.

O aplicativo Android já tem motor, cartas dos dois heróis, alvos, Ponte, Supremos e continuidade. Esta revisão altera a linguagem da apresentação, sem alterar regras, números de balanceamento ou comandos. O texto completo de efeitos continua vindo do catálogo.

As referências visuais anteriores foram conferidas nas larguras de 320, 360 e 414 px; essa evidência pertence aos mockups. A nova copy precisa de leitura e interação no APK nessas larguras e com fonte ampliada. Compilar as telas não confirma essa avaliação em aparelho. Referências: [tela de combate](conceito%20visual/combate/tela-combate-textos-v5.png) e [carta com explicação de Chamuscar](conceito%20visual/combate/tela-carta-textos-v5.png).

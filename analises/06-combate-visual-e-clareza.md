# Relatório de melhorias de game design para o combate de Ressonância

21 de outubro de 2026 · Análise do APK 0.1 e proposta de evolução da apresentação · Regras de referência: GDD 5.0

**O combate precisa permitir que o jogador entenda o que fazer olhando para cartas, alvos e consequências. Hoje, uma parte importante dessa compreensão depende de interpretar painéis e acompanhar uma explicação da resolução. A prioridade é transformar o resultado calculado pelo motor em uma batalha visível no próprio cenário.**

A experiência pretendida pode ser expressa assim: **combine cartas, prepare sua sequência com o parceiro e veja os golpes acertarem o inimigo.** Essa promessa deve orientar a abertura, a primeira jogada, a hierarquia da tela e as animações.

O núcleo tem material para isso: fusão por adjacência, três ações, intenções antecipadas, controle, promoção do parceiro e um clímax conjunto. A apresentação atual dificulta perceber a relação entre essas decisões e o resultado. Mais efeitos decorativos, isoladamente, não resolvem esse problema.

## 1 Escopo e força do diagnóstico

Esta análise considera README, GDD 5.0, contrato Android, registro de validação, especificação de toque, componentes Compose e imagens locais. A imagem `tela-combate-textos-v5.png` foi examinada como referência de arte e composição; ela não é uma captura do aplicativo executado.

As constatações de implementação abaixo vêm do código e dos recursos locais. As consequências para compreensão, satisfação e ritmo são avaliações de design que precisam de playtest. Não houve execução nem partida em aparelho nesta análise. A tentativa de consultar dispositivos falhou ao iniciar o serviço ADB; portanto, não permite concluir se há um aparelho disponível. O registro de validação anterior também deixa o playtest pendente.

O pedido atual define a direção **D** de combate mais visual e menos dependente de leitura. Permanecem as direções D do GDD, incluindo retrato e leque de seis cartas. As regras **B** vigentes continuam sendo a base. Os tratamentos, durações e critérios numéricos propostos neste relatório são **T**, a validar; não alteram automaticamente o GDD. Rede, IA conectada e expansão continuam **F**.

## 2 Problemas prioritários encontrados

| Prioridade | Evidência atual | Consequência provável para quem joga | Melhoria necessária |
|---|---|---|---|
| P0 | Kael está incorporado ao arquivo de fundo. O inimigo interativo aparece também como retrato de 54 dp em um painel. | A figura central parece cenário; a interação acontece em outro lugar. | Separar cenário e personagem em camadas, com uma área de alvo associada ao corpo e aos indicadores. |
| P0 | A resolução abre `TurnResolutionSequencerDialog`, cobrindo a batalha. | Planejar e assistir ao resultado parecem atividades separadas. | Resolver visualmente no mesmo campo onde os alvos foram escolhidos. Histórico continua disponível sob demanda. |
| P0 | `ActiveStepStageCard` move um bloco com sufixo de ID por uma trilha lógica numerada. | O jogador vê uma representação técnica do movimento, com pouca conexão com a carta escolhida. | Animar a própria arte da carta, seu rank e seu efeito até o alvo correto. |
| P0 | O motor produz `enemyAnimationState`, mas o palco não o usa para animar o personagem; a chamada principal do HUD não recebe o destaque do evento. | Há dados sobre impacto, mas falta uma reação correspondente no alvo da batalha. | Ligar cada evento confirmado à reação do inimigo, à Guarda e à Vida naquele instante. |
| P0 | O leque recebe `activeHero.hand`; a prévia calcula `simulatedHandAfterPlan`, consultada em outros fluxos. | Uma fusão planejada pode exigir imaginação para encadear a ação seguinte. | Mostrar a mão projetada ou uma representação clara do resultado planejado, mantendo explícito que ainda é prévia. |
| P1 | HUD, orientação, status, mão e controles ocupam muitos blocos; as áreas superior e inferior têm rolagens próprias. | A atenção precisa percorrer componentes para reconstruir uma decisão. | Reservar posições estáveis para ameaça, alvo, mão, sequência e confirmação. |
| P1 | O detalhe por toque continua sendo um caminho central para escolher verbo e alvo. | A ação simples pode virar uma sequência de consultas. | Oferecer escolha direta de carta e alvo; abrir decisões adicionais apenas quando houver ambiguidade real. |
| P1 | Cada passo da reprodução espera 950 ms em 1x ou 480 ms em 2x, independentemente de sua importância. | Operações administrativas podem ter o mesmo peso de um golpe ou de um Supremo. | Dar ritmo a ações completas e agrupar eventos subordinados. |
| P1 | Início e retomada expõem versão de regras, seed e ferramentas de teste ao lado da experiência principal. | A proposta do jogo disputa espaço com a apresentação do protótipo. | Priorizar jogar e continuar; concentrar dados técnicos nas ferramentas de teste. |

P0 significa requisito para demonstrar o novo combate. P1 significa melhoria necessária para consolidar compreensão e fluidez depois dessa demonstração.

## 3 A proposta deve aparecer na primeira interação

A abertura precisa comunicar a ação principal em uma frase curta, por exemplo: **“Combine cartas. Fortaleça a dupla. Derrube Kael.”** Uma breve demonstração visual pode mostrar duas cartas compatíveis se aproximando, o rank subindo e o golpe acertando um inimigo.

“Jogar” ou “Continuar” deve receber a maior ênfase. Solo e dupla precisam de explicações diretas: “Você e um parceiro controlado pelo jogo” e “Duas pessoas revezando o aparelho”. Rhen pode ser apresentado como ataque e proteção da dupla; Ilsa, como controle e fortalecimento do parceiro. Essa diferença deve aparecer também nas primeiras ações de cada um.

A campanha pode manter a Taverna e a escolha de rota. A apresentação deve usar uma situação curta e opções visuais reconhecíveis: vila ameaçada ou rastros na floresta. Ao selecionar, mostrar a consequência mecânica antes da confirmação, como exige o GDD. O texto completo fica disponível para quem quiser explorar a história.

O selo de cenas preparadas permanece identificável, sem disputar o foco com a ação da cena. A história ganha força quando suas consequências aparecem na formação dos inimigos, na preparação da fogueira e no encerramento.

## 4 Hierarquia proposta para a tela de combate

A tela deve responder, nesta ordem: **qual é a ameaça, o que posso fazer e o que minha sequência prepara?**

| Região | Conteúdo principal | Comportamento |
|---|---|---|
| Alto | Nome, Vida, Guarda e intenção do inimigo | Intenção curta com valor e retrato do alvo. Carga e Especial ficam próximos da ameaça correspondente. |
| Centro | Personagens inimigos no cenário | Alvos grandes e reconhecíveis. Seleção, ataque, defesa, controle e derrota acontecem aqui. |
| Abaixo do campo | Rhen e Ilsa com Vida, Guarda e Centelhas | Suporte atinge visualmente o destinatário. Estado do parceiro abre os detalhes públicos permitidos. |
| Acima da mão | Movimento grátis e ações 1, 2 e 3 | Miniaturas, verbo e alvo; tocar permite editar ou desfazer. O custo fica visível. |
| Base | Leque de seis cartas e comando principal | Carta selecionada se eleva; alvo legal se destaca. Supremo permanece separado da mão. |

Como ponto de partida T, reservar aproximadamente a metade superior útil para inimigos e seus indicadores, e a metade inferior para heróis, sequência, mão e confirmação. Ajustar essa distribuição em 320, 360 e 414 dp. A medida decisiva é conseguir escolher carta, alvo e confirmação sem procurar controles em rolagens durante a jogada comum.

Nas lutas com dois inimigos, cada um precisa de corpo, barra e intenção associados espacialmente. Kael pode ocupar mais área no encontro de chefe. O personagem derrotado deixa de parecer um alvo ativo; sua saída preserva a leitura da posição dos demais.

O fundo atual de Kael exige uma revisão de asset: criar um cenário sem o personagem e um personagem separado, com transparência. Sobrepor um novo Kael ao fundo existente duplicaria sua figura. Para a primeira demonstração, uma ilustração recortada com reações simples já pode cumprir o papel de sprite; animação esquelética e modelos 3D podem ser avaliados depois.

## 5 Escolher uma carta deve preparar uma ação visível

O caminho por toque pode preservar a consulta prevista no GDD: tocar eleva a carta e abre um detalhe compacto com nome, função, valor e ações relevantes. O jogador continua podendo ler a regra completa, mas também pode selecionar o alvo diretamente no campo. Arrastar a carta ao alvo oferece o mesmo comando por outro gesto.

Uma carta de ataque direcionada a um inimigo ocupa o próximo espaço de ação disponível. Guarda direciona a atenção aos heróis; Elo destaca os alvos públicos elegíveis de Rhen. Ponte oferece claramente “Atacar” e “Enviar” quando ambas as possibilidades estiverem em contexto. A escolha de enviar usa a área do parceiro.

O retorno imediato da seleção deve ser **carta colocada na sequência, alvo marcado e custo atualizado**. O dano acontece depois de confirmar os dois planos. Essa distinção precisa ser perceptível: o jogo continua sendo um combate de planejamento intercalado. Animar dano verdadeiro antes de confirmar mudaria sua regra central.

Para mostrar uma fusão planejada, usar um tratamento consistente de prévia: contorno tracejado ou selo “Planejado”, rank projetado e encadeamento das ações seguintes. A representação precisa permitir selecionar a pilha que conterá o ID físico original, sem criar cartas reais. Desfazer restaura a projeção imediatamente. Um rank definitivo só aparece quando a fusão resolve.

Prévia no alvo pode mostrar Vida e Guarda previstas para as próprias ações, com aparência diferente do estado confirmado. O aviso curto “Seu plano; parceiro pode alterar” evita prometer o resultado completo da dupla. Cartas já comprometidas devem mostrar o número da ação e sua dependência, em vez de parecerem novamente disponíveis sem restrição.

O botão principal deve dizer “Confirmar sequência” e mostrar a quantidade de ações escolhidas. Plano vazio continua permitindo passar, com rótulo explícito “Passar sem agir”. Depois da confirmação local, a passagem do aparelho protege o plano; o combate visual começa quando ambos estiverem prontos.

## 6 O combate precisa de uma linguagem visual de causa e efeito

A referência solicitada a *Yu-Gi-Oh! Forbidden Memories* aponta para cartas tratadas como objetos, combinação com expectativa e ataque com impacto. Aplicar essa intenção a Ressonância significa preservar a identidade da carta durante todo o percurso até sua consequência.

A fusão de Ressonância continua dependendo de adjacência, mesma habilidade, ranks elegíveis e ausência de Inspirada. Não há uma receita nova para combinar quaisquer ataques. “Combo” deve distinguir três situações: fusão aumenta rank; sinergia encadeia efeitos existentes; várias ações seguidas formam uma sequência, sem bônus automático adicional.

| Acontecimento | O que mostrar | O que precisa ficar entendido |
|---|---|---|
| Fusão | Pilhas compatíveis se aproximam na mão, convergem e revelam a carta do rank resultante. Centelha percorre o caminho até o medidor quando devida. | Quais cartas participaram, qual rank surgiu e se houve ganho de recurso. |
| Ataque | A carta sai da posição de ação, avança em direção ao inimigo e produz um corte ou impacto relacionado à sua arte. | Quem atacou e quem recebeu o golpe. |
| Dano em Vida | Recuo breve do corpo, destaque de impacto, número próximo ao alvo e queda sincronizada da barra. | Quanto de Vida foi perdido naquele golpe. |
| Dano em Guarda | Efeito sobre o escudo, fragmentos e redução do indicador de Guarda. | O golpe foi absorvido; o número não representa necessariamente perda de Vida. |
| Guarda concedida | Véu ou escudo surge ao redor do herói protegido, com ganho no seu indicador. | Quem recebeu a proteção. |
| Controle | Cristal envolve o alvo e sua intenção recebe indicação inequívoca de cancelamento. | Qual ação inimiga deixou de acontecer. |
| Controle impedido | Símbolo de Resistência e chamada curta no alvo. | O dano pode ocorrer mesmo que o congelamento falhe. |
| Promoção por Elo | Energia parte de Ilsa e alcança a carta elegível do parceiro; o rank muda e Inspirada fica visível. | Ilsa preparou uma carta específica, que poderá agir na janela permitida. |
| Ponte | A própria pilha viaja à borda da mão do parceiro; fusão e Centelhas aparecem se ocorrerem. | Transferência, cooperação e bloqueio Em trânsito até o fim do turno. |
| Supremo e Ressonância | Antecipação maior, técnica identificável, depois pulso conjunto se o segundo Supremo disparar a Ressonância. | Qual foi a contribuição de cada herói e quando ocorreu o efeito conjunto. |
| Falha de ação | Miniatura mantém a janela consumida, com motivo curto e símbolo consistente. | O plano falhou por uma condição concreta; não foi ignorado pelo aplicativo. |

Ataques em área precisam ligar o mesmo golpe aos vários alvos afetados. Ataques inimigos usam antecipação no corpo do agressor, trajetória até o herói e reação no retrato ou representação do destinatário. Remoção de Guarda, reflexões e contra-ataques respeitam a ordem confirmada, sem sugerir dano que não ocorreu.

A intensidade cresce com o acontecimento: ataque básico curto, fusão mais marcada, Supremo mais expressivo. Brilho constante em muitos elementos dilui essa hierarquia. A orientação da [Riot sobre efeitos visuais](https://www.riotgames.com/en/artedu/visual-effects) enfatiza conciliar satisfação com comunicação precisa da ação e da origem do efeito; a aplicação aqui é uma proposta de design para este combate.

## 7 Exemplo de uma sequência que ensina jogando

Exemplo com regras B atuais: Ilsa tem a Iniciativa, usa Prisão de Cristal Ouro antes de Rhen usar Corte Solar Prata no mesmo inimigo. O alvo está vivo, sem Guarda, Resistência ou outros modificadores; Rhen ainda não acumulou bônus de Brasa. As cartas já existem nesses ranks neste cenário didático.

1. O inimigo mostra sua intenção com valor e alvo. O jogador vê o risco que pretende impedir.
2. Prisão de Cristal atinge o corpo do inimigo. Aparece **14** de dano e a barra perde 14.
3. Cristais envolvem o inimigo, a intenção é cancelada e o símbolo de Estilhaçar identifica a vulnerabilidade preparada.
4. A carta Corte Solar Prata avança da ação de Rhen. O corte rompe o efeito visual de Estilhaçar e aparece **24**, resultado de 16 com o bônus de 50% da próxima carta de Ataque.
5. O ícone de Estilhaçar é consumido. Chamuscar 1, aplicado depois pelo Corte Prata, aparece como efeito distinto.

O jogador consegue reconhecer “Ilsa preparou, Rhen aproveitou” vendo a ordem dos acontecimentos. Um detalhe opcional pode explicar os números. O palco deve exibir os valores dos eventos; o exemplo acima não autoriza criar uma segunda fórmula de dano na interface.

Se a intenção estiver protegida por Resistência, a animação mostra que o congelamento foi impedido; Estilhaçar ainda pode ser aplicado. Se o primeiro golpe derrotar o alvo, a apresentação segue o encerramento ou redirecionamento que o motor confirmar. As variações fazem parte da leitura do combate.

## 8 Ritmo e valor das decisões

A reprodução deve ser organizada por ação perceptível. Jogar uma carta pode gerar movimento, dano, efeito e descarte; essas etapas compõem uma frase visual. Não precisam virar quatro telas ou quatro esperas iguais. Compras e descartes podem se sobrepor quando a ordem e os donos permanecem claros. Fusões em cascata preservam sua causalidade.

Pontos de partida T para testar: resposta à seleção em até 100 ms; golpe comum completo em cerca de 500–800 ms; fusão em 600–900 ms; Supremo em 1,5–2,5 s. A pausa breve no impacto pode começar em 40–70 ms, exclusivamente visual. A duração total deve depender do conteúdo da sequência, com 2x e pulo disponíveis. Esses valores são parâmetros iniciais de apresentação, sem efeito sobre o relógio do motor.

A fusão precisa mostrar seu benefício real. Dois Cortes Bronze têm 10 de base cada; um Corte Prata tem 16 e Chamuscar 1. Portanto, promover rank não equivale automaticamente a somar todo o dano das cópias. A decisão envolve ações, efeito adicional, Centelha e circulação da mão. Mostrar “Prata · 16 · Chamuscar 1” ajuda a ensinar essa troca sem uma explicação extensa. Os resultados completos dependem do estado e vêm da prévia.

Ilsa precisa ter satisfação própria: bloquear um ataque relevante, transformar a carta do parceiro e preparar um golpe são acontecimentos que merecem destaque. Mostrar só números de dano favoreceria a impressão de que Rhen joga e Ilsa apenas auxilia menus.

Os dois Supremos prontos podem criar expectativa por luzes convergentes e um aviso curto. A Ressonância só aparece após a execução do segundo, quando a luta ainda continua. Se o clímax demorar demais na campanha natural, medir turnos, ganhos de Centelha e duração antes de revisar parâmetros B. Uma cena de demonstração com Supremos prontos deve continuar identificada e separada dessa medição.

## 9 Ensinar por pequenas situações jogáveis

O primeiro contato deve introduzir um problema por vez. Manter seis cartas e três ações da base; controlar a situação didática e destacar possibilidades evita alterar silenciosamente a economia do combate.

| Momento | Situação oferecida | Aprendizado observável |
|---|---|---|
| Primeiro contato | Um inimigo e uma carta de ataque destacada | Selecionar, apontar, confirmar e reconhecer dano. |
| Próxima decisão | Ataque anunciado e defesa disponível | Ver o escudo absorver o golpe no herói certo. |
| Fusão | Mão preparada com par elegível e um movimento útil | Reorganizar, prever rank e assistir à fusão confirmada. |
| Cooperação | Elo ou Ponte com destinatário elegível | Acompanhar a contribuição atravessando a tela. |
| Clímax didático | Cenário identificado com Supremos prontos | Reconhecer a preparação e a Ressonância conjunta. |

Uma instrução curta por situação, como “Leve esta carta até o inimigo”, acompanha o destaque do objeto e do destino. Depois da ação bem-sucedida, a instrução desaparece. Ajuda completa continua disponível. O jogador experiente pode pular a introdução e continuar a aventura.

Cenários preparados são úteis aqui: reduzem a espera para experimentar uma mecânica. Precisam ter saída clara, progressão curta e registros separados das partidas naturais. Não é necessário ensinar Carga, teto de bônus, expiração de Supremo e exceções de alvo antes do primeiro golpe.

## 10 Texto essencial e informação sob demanda

| Exibir durante a decisão | Consultar ao selecionar | Manter no histórico ou teste |
|---|---|---|
| Vida, Guarda, intenção e alvo | Texto completo da carta e diferenças de rank | IDs físicos, seed e versão de regras |
| Ações restantes e movimento grátis | Detalhamento dos modificadores da prévia | Linha do tempo completa e exportação |
| Rank, tipo e função principal da carta | Duração e regra de um estado | Contadores de diagnóstico |
| Destinos legais e custo | Estados públicos do parceiro | Log bruto |
| Sequência com alvos e dependências | Motivo detalhado de uma restrição | Revisão extensa do resultado |

Reduzir leitura não significa ocultar informação necessária. “Congelar”, “Resistência” e “Em trânsito” precisam de ícones consistentes e explicação acessível ao toque. Uma Guarda precisa de valor; uma intenção precisa de destinatário. Uma falha precisa de motivo.

Na fogueira, cada escolha deve comunicar diretamente cura e bônus de Ponte antes de confirmar. A consequência escolhida aparece depois como mudança de Vida e indicador do bônus. O relato longo do mestre pode ser consultado sem interromper a interação comum.

Cor e movimento acompanham símbolos e valores. O caminho por toque e a lista acessível continuam disponíveis. O leque deve expandir a carta selecionada e permitir navegação entre cartas, sem exigir precisão em seis tiras estreitas. A [documentação de acessibilidade do Compose](https://developer.android.com/develop/ui/compose/accessibility/api-defaults) recomenda alvos mínimos de 48 dp e alerta para sobreposição de áreas de toque; o leque e os alvos do campo exigem verificação específica.

Movimento reduzido preserva origem, destino e resultado por destaques estáticos ou transições simples, com tempo de consulta controlável. Som e vibração são opcionais. Texto semântico continua permitindo compreender o combate com leitor de tela.

## 11 Ordem recomendada de implementação

### Etapa 1 Demonstrar uma troca completa

Criar um campo com cenário e inimigo separados, seis cartas, sequência e confirmação. Fazer uma carta real sair da sequência, atingir o inimigo e produzir reação, número e barra sincronizados. Incluir o ataque de volta contra um herói. Critério de passagem: um observador identifica quem agiu, quem recebeu e o que mudou sem abrir o histórico.

### Etapa 2 Tornar a preparação compreensível

Representar fusão planejada e confirmada, custo do movimento, edição da sequência e prévia no alvo. Usar miniaturas reconhecíveis e manter mão, ação e alvo conectados. Critério: o jogador prepara uma fusão seguida de ataque e consegue desfazer sem perder a orientação.

### Etapa 3 Dar presença à dupla

Acrescentar Elo, Ponte, Guarda, controle, falhas, redirecionamento, Supremos e Ressonância com identidade própria. Critério: quem joga Ilsa reconhece pelo menos uma consequência concreta da própria ação no turno do parceiro.

### Etapa 4 Integrar a aventura e validar o ritmo

Reorganizar abertura e cenas, adicionar introdução jogável e testar as duas rotas, solo com cada herói e dupla local. Ajustar tempos e densidade visual a partir do uso em aparelho. Compilar e registrar separadamente testes automatizados, instalação, execução e partida humana.

O primeiro incremento deve ser jogável no Android. Uma animação isolada ou um vídeo de conceito ajuda a discutir a intenção, mas não demonstra a clareza da interação no aparelho. Não é necessário redesenhar todo o catálogo para começar essa validação.

### Proteções técnicas para essa evolução

O resultado continua sendo calculado e salvo uma única vez antes da animação. Criar uma projeção visual do estado anterior para o posterior, guiada pelos eventos confirmados. Barras e efeitos precisam evoluir a cada impacto; mostrar desde o início os valores de `nextState` anteciparia o desfecho.

Se os dados atuais não forem suficientes para reconstruir o começo da apresentação, guardar um snapshot de apresentação junto ao resultado, com versão de persistência adequada. A reprodução não chama novamente a regra de dano, não sorteia e não modifica donos ou IDs físicos. O usuário pode pular para a projeção final correta; reabrir o aplicativo não aplica dano outra vez.

Usar destinos vinculados às posições reais de cartas, inimigos e heróis. Pilhas mistas preservam membros e donos, inclusive no descarte. A montagem visual pode agrupar eventos, mas conserva a ordem causal, as janelas intercaladas, o alvo confirmado e o encerramento imediato da luta. A interface bloqueia novas ações de planejamento durante a reprodução ativa e mantém controles de pausa e pulo.

## 12 Como verificar se o jogo passou a ser compreensível

Executar um piloto com dez pessoas novas, incluindo quem controla Rhen e quem controla Ilsa, seguido de duplas locais. Testar primeiro sem explicação verbal do facilitador. Os critérios abaixo são T para orientar a revisão, não resultados obtidos nem evidência estatística de mercado.

| Pergunta de teste | Critério inicial proposto |
|---|---|
| A proposta é reconhecível? | Pelo menos 8 de 10 descrevem uma ação central e o objetivo após a introdução curta. |
| A primeira ação é encontrável? | Pelo menos 8 de 10 preparam e confirmam um ataque em até 30 s após receber controle, sem ajuda verbal. |
| O golpe é compreendido? | Pelo menos 8 de 10 apontam atacante, alvo e diferença entre Guarda e Vida após uma troca. |
| A fusão parece controlável? | Pelo menos 8 de 10 completam a situação preparada e distinguem prévia de rank confirmado. |
| A cooperação é visível? | Quem joga Ilsa consegue apontar uma promoção, proteção ou intenção cancelada causada por sua ação. |
| O texto ainda bloqueia? | Registrar aberturas obrigatórias de ajuda, voltas entre painéis e pedidos de explicação para concluir a jogada comum. |
| O espetáculo vira espera? | Registrar duração real da reprodução e uso de 2x ou pulo, perguntando o motivo. Pular não significa automaticamente rejeição. |
| A partida sustenta interesse? | Convidar a repetir sem prometer recompensa e registrar a resposta e o motivo. |

Registrar também seleção equivocada de carta, cancelamento de arrasto, fusão inesperada, ação inválida, controle rejeitado, promoção perdida e compreensão da passagem do aparelho. Comparar sementes e cenários equivalentes entre versões, separando primeira experiência de aprendizado por repetição.

Nas verificações funcionais, cobrir alvo morto e redirecionamento, dano só em Guarda, área, estados impedidos, vitória no meio da sequência, retomada após fechar o app e pulo em diferentes pontos. Medir desempenho no aparelho escolhido e ajustar efeitos para evitar atrasos perceptíveis na entrada e na reprodução.

## 13 Decisão recomendada para a próxima revisão

Concentrar a próxima revisão no combate visível: **personagem separado do cenário, sequência de cartas compreensível e efeitos acontecendo no alvo dentro do próprio campo.** Em seguida, conectar fusão, suporte e Supremo a essa mesma linguagem.

O teste decisivo é simples: a pessoa prepara uma ação, vê sua carta agir e reconhece a consequência. Quando essa relação funcionar, o texto poderá aprofundar a estratégia e a história sem carregar sozinho a compreensão do jogo.

## Apêndice de evidências locais

| Evidência | Local inspecionado |
|---|---|
| Base vigente e regras de fusão, turno, efeitos e interface | [GDD 5.0](../game_design_document.md), especialmente seções 6 a 9 e 12 |
| Limites técnicos e confirmação antes da animação | [Contrato Android](../INICIO_DESENVOLVIMENTO_ANDROID.md), seções 4.1 e 5 |
| O que já foi compilado e o que depende de dispositivo | [Validação do APK](../entregas/VALIDACAO-APK-0.1.md) |
| Fundo inteiro, áreas com rolagem, leque atual e chamada do HUD | [CombatScreen.kt](../android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/CombatScreen.kt), a partir das linhas 193, 235, 297, 391 e 895 |
| Retrato de 54 dp e estados visuais disponíveis | [CombatPlaybackAndHelpComponents.kt](../android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/CombatPlaybackAndHelpComponents.kt), a partir das linhas 42 e 126 |
| Janela de resolução e duração uniforme dos passos | Mesmo arquivo, função `TurnResolutionSequencerDialog`, linha 714 |
| Bloco com ID e trilha lógica em vez da carta no campo | Mesmo arquivo, função `ActiveStepStageCard`, linha 1029 |
| Prévia da mão após o plano | [TurnPlaybackAndAssistanceRules.kt](../android/core/src/main/kotlin/br/com/ressonancia/core/rules/TurnPlaybackAndAssistanceRules.kt), a partir da linha 140 |
| Evento com alvo, dano, movimento e estado visual do inimigo | [EventsAndResults.kt](../android/core/src/main/kotlin/br/com/ressonancia/core/model/EventsAndResults.kt), tipo `CauseAndEffectEntry` |
| Metadados na abertura e divulgação progressiva da narrativa | [HomeAndAdventureScreens.kt](../android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/HomeAndAdventureScreens.kt), funções `HomeScreen` e `AdventureSceneScreen` |
| Kael incorporado à paisagem | [Recurso de fundo atual](../android/app/src/main/res/drawable-nodpi/bg_kael_combat.png) |

Este relatório adiciona uma análise e uma proposta de apresentação. Não altera regras, código do aplicativo, APK nem o registro de testes executados.

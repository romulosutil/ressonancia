# Game Design Document de Projeto Ressonância

Versão 5.0 · revisão de produto e parâmetros 23 de outubro de 2026 · base `5.0-B.3` · experimento autorizado `5.0-T.1` (APK 0.1.20) · jornada `5.0-J.1` (APK 0.3.0, §3.4) · Fonte vigente de produto e regras

Ressonância é um RPG cooperativo de cartas para duas pessoas, com aventuras conduzidas por um mestre de IA e técnicas de fantasia anime originais. A dupla reorganiza uma mão de seis cartas, funde ranks, fortalece o parceiro e prepara um Supremo conjunto. O primeiro marco é um aplicativo Android instalável manualmente por APK, com combate e aventura locais.

Esta versão integra a direção do autor e a [revisão de design e negócio](analises/05-revisao-design-e-negocio.md). Substitui o GDD v4.0.3 como especificação vigente. As versões anteriores e análises permanecem como histórico; suas regras não se somam às atuais. O [guia de implementação](INICIO_DESENVOLVIMENTO_ANDROID.md) define a entrega técnica do APK.

## 1 Estado das decisões

| Marca | Significado | Como implementar |
|---|---|---|
| D | Direção definida pelo autor | Preservar no produto. |
| B | Regra ou recorte adotado nesta revisão para construir a primeira versão | Implementar como padrão, com parâmetros identificados. Ainda não representa balanceamento validado. |
| T | Hipótese ou variante para teste | Medir ou comparar depois de existir a base; não implementar várias regras concorrentes por padrão. |
| F | Etapa futura | Manter fora do APK inicial. |

Uma regra executável B já tem resposta suficiente para codificar. Os resultados de diversão, duração, equilíbrio e receita continuam T. Pendências de preço, conteúdo futuro e rede não bloqueiam o APK local.

| Assunto | Estado vigente |
|---|---|
| Android em retrato e instalação manual para primeiro teste | D |
| Rhen, Ilsa e conjuntos básicos; seis cartas sobrepostas | D |
| Mestre conduz cenas, escolhas e consequências; motor executa as regras | D |
| Mundo, heróis, cartas e oponentes básicos gratuitos e prontos para jogar | D |
| Mundos, heróis e técnicas futuros vendidos diretamente, com conteúdo conhecido; sem gacha | D |
| Heróis/técnicas de uma fantasia podem jogar em mundos de outra fantasia, respeitando o motor | D |
| APK 0.1 offline, solo com bot e dupla no mesmo aparelho | B |
| Cenas preparadas no APK, com contrato para futuro mestre de IA | B |
| Três ações e um movimento grátis por herói; números desta versão | B |
| Kael 540/270; seis Centelhas; Sol Absoluto 60; Ressonância 50; Mordida 8 e alvos complementares dos lobos | B — ruleset `5.0-B.3`, APK 0.1.18 |
| Nova passiva percentual do Rhen, regras defensivas e de Carga abaixo | B |
| Impacto no lugar de Corte Solar e acabamento aprovado nas cartas básicas | D de implementação; números T — `5.0-T.1`, APK 0.1.20 |
| Perfil local com histórico, medalhas de rota, diário/bestiário e conquista de Ressonância | B — APK 0.1.18 |
| Dupla remota privada com servidor autoritativo, primeiro teste local | D de início autorizado pelo autor; B de implementação no APK 0.2.0 |
| Jornada de cinco atos com nível por ato, bênçãos e deck antes de cada luta (`5.0-J.1`, APK 0.3.0) | D na direção; B nos números, calibrados por simulação — §3.4 |
| Diamantes ganhos jogando; loja de cartas alternativas a 40 e primeira compra a 20 | B nos ganhos e no preço; T na primeira compra e no empréstimo de carta de rota — [modelo de negócio 0.3](docs/modelo-negocio-0.3.md) |
| Anúncio recompensado, compra com dinheiro e cobrança | F |
| IA conectada, serviço online público, matchmaking e notificações | F |
| Preços, empréstimo na aventura, assinatura do Super Mestre e bônus de anúncio opcional | T/F |

## 2 Fantasia e escopo

### 2.1 Solvarra

**D:** mundo base de fantasia medieval sombria, conforme a direção do autor de 23/10/2026. Amizade, rivalidade, superação e golpes com nomes expressivos continuam no núcleo. O Sino do Alvorecer rachou; suas Lascas criam Ecos que repetem lembranças de cinza. A Ordem do Elo forma duplas de Portadores cujas Faíscas ressoam. Rhen Solbrand é um ferreiro impulsivo cuja energia vira lâmina de brasa; Ilsa Marévia é uma estudiosa que fortalece e controla Faíscas. Kael, General das Cinzas, é o chefe do primeiro arco de teste. Essa direção substitui a descrição anterior de fantasia luminosa; não autoriza refazer os assets no próximo APK. A renovação visual depende de apresentar três opções e receber a escolha do autor.

Personagens, nomes e técnicas do catálogo são originais. Referências a franquias descrevem fantasias internas; conteúdo oficial licenciado exige acordos futuros. Nome público, faixa etária e publicação comercial serão definidos antes de distribuir o produto em loja.

### 2.2 APK 0.1

**B:** um arco completo, com começo, escolha de rota, encontro, fogueira, Kael e encerramento. A aplicação deve permitir terminar, perder, repetir e continuar depois de fechar o processo.

| Incluído | Quantidade ou comportamento |
|---|---|
| Heróis | Rhen, 80 de Vida; Ilsa, 60 de Vida |
| Cartas | 3 pessoais de cada herói, Ponte Flamejante comum aos decks, 2 Supremos |
| Faces | 21 faces de rank e 2 Supremos; até 9 ilustrações base, reaproveitadas entre ranks |
| Inimigos | Eco-Lobo, Sentinela de Lasca e Kael |
| Aventura | 2 escolhas de rota, 2 opções na fogueira e desfecho que recorda a rota |
| Modos | Solo com bot, escolhendo qualquer herói; dupla local no mesmo aparelho |
| Continuidade | Salvamento local, retomada de planejamento, último resultado e resumo da aventura |
| Progresso local — 0.1.18 | Histórico de vitórias, primeira conclusão de cada rota, diário/bestiário e conquista de Ressonância; sem bônus de poder |
| Ferramentas de teste | Seed, versão de regras, relatório exportável e cenários de referência separados da aventura |

**Fora do APK:** login, servidor, sala remota, App Links, push, Play Billing, loja, anúncios, moeda premium, assinatura, técnicas novas, novos heróis, coleção editável, Talismãs, pratos, cinco episódios e geração online de texto/imagem. A primeira versão não pede chave de API e não simula uma compra.

### 2.3 Etapas seguintes

**D — continuidade 0.2.0:** em 23/10/2026 o autor autorizou começar o multiplayer remoto e escolheu preparar primeiro o teste local. Essa autorização antecipa a dupla remota à integração de IA e abre somente salas privadas de duas pessoas, código de convite, servidor autoritativo, planos secretos e reconexão. O recorte offline da seção 2.2 descreve o primeiro marco e permanece disponível no app. Hospedagem pública, contas, IA conectada e negócios continuam F. [Contrato remoto](docs/multiplayer-remoto-0.2.0.md).

**B de implementação — piloto local:** servidor Kotlin/JVM reutiliza o core `5.0-T.1`/conteúdo `0.2.0`, sem variante de dano. Sala tem dois lugares fixos, Rhen/Ilsa, credencial privada por instalação e código compartilhável de oito caracteres. Cada aparelho recebe a própria mão, sinais e tipos/ranks/posições públicos do parceiro; nomes ocultos, planos, monte futuro e RNG ficam no servidor. IDs físicos ficam opacos na rede, com dono preservado. O servidor persiste comandos, resolução e recibo atomicamente antes de responder. Ambos leem o resultado antes da etapa seguinte. Desconexão pausa a dupla; não há bot substituto nem prazo de expulsão neste piloto. O app guarda credencial e pedido pendente em armazenamento separado do save offline, fora do backup Android.

**B/T — escolhas remotas:** os dois votos são privados e imutáveis após envio. Aplicar a regra local de desempate pelo líder anunciado, alternando nas escolhas com múltiplas opções; inclusive o portão de opção única aguarda as duas confirmações. Reutilizar a regra é B do piloto, enquanto justiça percebida e qualidade da cooperação continuam T. Sem progressão remota permanente ou vínculo com o Diário local neste ciclo; relatório remoto registra resultados sem credenciais.

**D — correção 0.2.1, 24/10/2026:** o autor confirmou a conexão em dois celulares, mas a interface de listas não permitiu compreender ou testar a gameplay. O aceite passa a exigir a mesma arena, mão ilustrada em leque, seleção de cartas/alvos, revisão e reprodução de efeitos confirmados já presentes no jogo offline. A conexão e o endereço devem ser editáveis sem remover credencial, sala ou pedidos pendentes. O servidor fornece prévia, assistência e reprodução por observador, removendo compras/fusões/descartes secretos do parceiro e os nomes de cartas apenas movidas. Não enviar o estado autoritativo completo para reaproveitar a tela. Regras, catálogo e fórmula permanecem. O protocolo 2 exige atualizar os dois clientes e o servidor; salas existentes são conservadas.

**D — correção 0.2.2, 25/10/2026:** após partida humana em dois celulares, o autor pediu espera e reconexão mais amigáveis. Manter a arena disponível para consulta, distinguir envio próprio de espera pelo parceiro, permitir sair/retomar e recuperar confirmações de leitura pendentes sem repetir efeitos ou animação. **B:** tentativas automáticas no primeiro plano com intervalo progressivo limitado a 15 segundos; não há prazo de expulsão ou penalidade de jogo. A sala só avança com confirmações recebidas pelo servidor. [Evidência, correção e limites](docs/sincronizacao-amigavel-0.2.2.md). Protocolo 2 e regras preservados.

**F:** integrar o mestre de IA ao contrato de cenas, via serviço seguro, e validar hospedagem HTTPS, sessão prolongada, notificações e assíncrono de produto. O protocolo conserva uma sala após desconexão, mas não demonstra esses serviços nem retenção social. A implementação local não demonstra custos de IA.

**B — APK 0.1.18:** o perfil local da seção 3.3 inicia a progressão permanente com registros e conquistas, sem crescimento de atributos. Solo e dupla local têm acesso equivalente. Quando houver síncrono e assíncrono, preservar acesso equivalente a poder e progresso; recompensas extras de uma dupla humana podem ser cosméticas e sociais. Não criar moedas, coleção editável ou trilha de afinidade neste ciclo.

A campanha de cinco episódios, seis cartas pessoais por herói, segunda Ponte e Vossára fica como catálogo candidato de expansão. O conteúdo antigo é referência, não lista obrigatória para a primeira entrega. Não assumir calendário mensal nem custo de produção aprovado.

## 3 Aventura e mestre

### 3.1 Arco local

**B:** usar o mesmo grafo de cenas em todos os modos. Cada escolha mostra sua consequência mecânica antes da confirmação.

| Cena | Escolha ou condição | Estado confirmado e destino |
|---|---|---|
| Taverna do Elo | Proteger a vila | `rota=vila`; encontro com 2 Eco-Lobos. |
| Taverna do Elo | Seguir os rastros | `rota=rastros`; encontro com Sentinela + Eco-Lobo, nessa ordem. |
| Encontro | Vitória | Guardar o resultado e a Vida; registrar a vitória no perfil e avançar à fogueira. Centelhas e mão não atravessam lutas. |
| Fogueira | Descansar | Restaurar completamente a Vida dos dois, inclusive Caídos; nenhum bônus ofensivo. |
| Fogueira | Preparar a Ponte | Curar 20 em cada herói, limitado à Vida máxima, inclusive Caídos; +4 de dano fixo por carta Ponte no combate de Kael. |
| Portão de Cinzas | Confirmar preparação | Iniciar Kael com a Vida e o bônus escolhidos; novo setup de combate. |
| Encerramento | Kael derrotado | Recordar rota/preparação; registrar a conclusão, conceder o selo da rota se inédito e abrir o registro de Kael. Mostrar o que foi obtido e convidar a jogar a outra rota ou voltar ao início. |

O bônus de Ponte integra o teto de bônus fixos. A aventura começa sempre com Vida cheia, sem bônus e com decks básicos. As escolhas não concedem cartas, atributos ou poder permanente; as vitórias e a Ressonância podem conceder os registros da seção 3.3. Os valores e o equilíbrio entre rotas são B, a comparar em teste.

**Decisão em dupla local:** cada pessoa vota na tela de sua vez, sem mostrar o voto anterior. Se coincidem, usar a opção; se divergem, vence o voto do líder da cena, anunciado antes da votação. Ilsa lidera a primeira escolha; a liderança alterna a cada escolha concluída. No solo, o humano escolhe e o bot acompanha. Liderança narrativa é separada da Iniciativa do combate. **T:** testar se esse desempate parece justo antes de transportá-lo para rede.

### 3.2 Contrato do mestre

**D:** o mestre propõe situações; regras e direitos de compra são executados pelo motor. **B:** no APK, `PreparedAdventureDirector` seleciona cenas escritas e opções fechadas. A interface identifica “Aventura de teste com cenas preparadas”. Não apresentar texto local como geração de IA.

O futuro `AdventureDirector` recebe versão do conteúdo, cena, rota, fatos confirmados, resumo, resultados e IDs de opções permitidas. Retorna `sceneId`, texto, 2–3 escolhas com IDs autorizados e proposta de encontro. Toda alteração mecânica referencia um efeito do catálogo e passa por validação de schema, disponibilidade e orçamento de dificuldade. Nenhum texto livre produz dano, recompensa, desbloqueio ou exceção de regra.

Manter separadas `SceneProposal`, `ValidatedScene` e `CommittedChoice`. A escolha confirmada tem ID único e só pode aplicar suas consequências uma vez. Salvar a próxima cena e o fato confirmado antes de animar a transição. Reabrir o app, repetir toque ou receber novamente uma resposta não duplica cura, bônus nem encontros.

**Memória mínima:** rota, preparação, resultados das lutas, escolhas confirmadas e um resumo curto mostrado ao continuar. O fallback usa esses fatos para continuar o mesmo arco. Não regenerar eventos já confirmados, nem reverter a história porque um fornecedor falhou.

**T:** validar se a dupla reconhece uma consequência de sua escolha e se a continuidade faz sentido. Na integração online, medir custo e latência do mestre completo; comparar apenas narração fixa contra variável não responde essa hipótese.

### 3.3 Vitória e perfil local

**B — APK 0.1.18:** manter o progresso local logicamente independente do reinício da aventura. `VictoryProgress` guarda os IDs das vitórias naturais, sua contagem e seis conquistas: `VILA_PROTEGIDA` ao vencer os Eco-Lobos na rota vila; `RASTROS_REVELADOS` ao vencer o encontro dos rastros; `KAEL_DERROTADO` ao derrotar Kael e abrir seu bestiário; `SELO_VILA` e `SELO_RASTROS` ao concluir o arco pela rota correspondente; `EM_UNISSONO` ao vencer uma luta em que a dupla realizou Ressonância. O diário é consultável no início e no encerramento. Cenários de referência não concedem progresso. Repetir uma rota atualiza a contagem/histórico por tentativa, sem conceder novamente a conquista; derrota não retira conquistas anteriores.

Cada vitória usa o identificador estável `combatId:attemptId`. Gravar o progresso no mesmo snapshot/commit do resultado confirmado, antes da reprodução. Aplicar somente uma vez, mesmo após duplo toque, reabertura ou morte do processo. Falha de escrita não pode apresentar uma recompensa como salva. Nova aventura ou reinício de luta preservam o perfil; um save de aventura incompatível não apaga conquistas já registradas. Dados anteriores sem perfil começam vazios, sem inferir retroativamente vitórias que não estejam disponíveis para validação.

A tela de resultado distingue o que é novo do que já foi obtido, identifica a rota restante e permite consultar o progresso. O perfil registra que a dupla venceu: não declara propriedade individual de uma conta online. Não concede moedas, aumento de Vida/dano, cartas que não possam ser equipadas, desafio inexistente ou compra fictícia. **T:** observar se a pessoa compreende o ganho e escolhe repetir espontaneamente. O [plano 0.1.18](docs/plano-gameplay-e-negocio-0.1.18.md) reúne direção, metas e etapas.

### 3.4 Jornada (APK 0.3.0)

**D:** a aventura de jornada tem atos com escolhas, nível por ato, bênçãos, deck escolhido antes de cada luta e uma moeda, o Diamante. A especificação é [docs/jornada-0.3.0.md](docs/jornada-0.3.0.md); os números calibrados por simulação estão em [docs/jornada-0.3.0-calibracao.md](docs/jornada-0.3.0-calibracao.md). A jornada não substitui o arco fixo da seção 3.1, que continua em `5.0-T.1` e `5.0-T.2`.

- **B, ruleset `5.0-J.1`, conteúdo `0.3.0`:** cinco atos no primeiro mundo (o motor aceita de 3 a 6). Ao concluir cada ato, +10 de Vida máxima para Rhen e +8 para Ilsa, com cura igual ao ganho. Os inimigos por nível vêm do catálogo central. Kael tem 640 de Vida e Fase 2 em metade.
- **B:** bênção de jornada. A cada subida de nível, a dupla escolhe 1 entre 3 bênçãos sorteadas por seed, válidas até o fim da jornada. Algumas são de dupla.
- **B:** deck por herói antes de cada luta, com 3 Pontes Flamejantes obrigatórias e 3 habilidades com 3 cópias, 12 cartas. IDs físicos e donos seguem preservados na Ponte.
- **D:** cartas novas são alternativas, não versões mais fortes. Cada uma declara o que prepara para o parceiro, e essa sinergia aparece no deck e no combate.
- **B:** Diamantes ganhos jogando: luta comum 5, elite 10, Kael 25, jornada concluída 20, caravana 10. A carta na loja custa 40. Diamante não compra mundo nem herói.
- **T:** primeira compra a 20; conquistas únicas de 10 (primeira vitória sobre Kael e primeira "Em uníssono"); carta de rota como empréstimo até o fim da jornada.
- **T:** metas de simulação para calibrar: lutas comuns com mediana de 3 a 5 turnos, elite de 4 a 6 e Kael de 6 a 8 para competentes. As metas passaram na simulação. A transferência para pessoas é hipótese.
- **F:** anúncio recompensado, compra com dinheiro, cobrança, segundo mundo e IA conectada. A política de "oferta de bônus" existe só como código interno, sem botão.
- A jornada também roda em dupla remota, com protocolo 3 e sala na mesma rede. Salas clássicas T.1/T.2 continuam abertas.

## 4 Modos locais e informação

**B:** as regras são iguais no solo e na dupla local. No solo, o humano planeja um herói e o bot monta o outro usando apenas informações permitidas. Na dupla local, uma tela “Passe o aparelho” separa os planejamentos; a próxima pessoa não vê o plano já confirmado. Não existe timer no APK 0.1.

A Iniciativa define quem planeja primeiro na dupla local e a alternância de resolução. O primeiro planejamento deixa visíveis apenas os pings e eventuais pedidos de promoção. O plano confirmado não pode ser editado pelo outro jogador. Na versão local, não há como impedir alguém fisicamente presente de observar a tela: esse modo testa regras e interação, não segurança entre clientes.

Da mão do parceiro são visíveis ordem, tipo, rank, IDs selecionáveis para promoção, Inspirada e Em trânsito; não nome, arte nem números. Expor os estados é uma decisão B para distinguir alvos legais, substituindo a proibição visual anterior. No conjunto básico, os tipos permitem inferir várias identidades; não assumir que isso elimine o risco de um jogador comandar ambos.

Pings disponíveis: Atacar, Defender, Curar, Congelar, Ponte e Supremo pronto, até dois por herói/turno. Curar fica reservado a efeitos futuros e não cria uma cura no conjunto básico. Um **pedido de promoção** opcional aponta até duas cartas físicas do parceiro e o número da ação em que se pretende usar Elo. Esse pedido é informação pública de intenção, pode ser alterado antes de confirmar e não garante que a promoção resolva. **T:** medir se reduz falhas do suporte sem retirar autonomia.

## 5 Cartas e configuração inicial

Todos os valores numéricos desta seção são **B**, implementáveis e ainda sujeitos a teste. Nas aventuras clássicas (`5.0-T.1` e `5.0-T.2`) não há deckbuilding: cada herói usa três cópias de cada uma de suas três cartas pessoais e três cópias de Ponte Flamejante, total de 12 cartas físicas. Na jornada `5.0-J.1` (seção 3.4), o deck é escolhido antes de cada luta, com a mesma contagem de 12. O Supremo fica em slot U fora da mão.

| ID | Carta e tipo | Bronze | Prata | Ouro |
|---|---|---|---|---|
| `corte_solar` | Corte Solar, Ataque | 10 de dano | 16 e Chamuscar 1 | Remover Guarda antes do golpe; 26 e Chamuscar 2 |
| `postura_leao` | Postura do Leão, Postura | Provocar e redução de dano de 20% | Provocar, redução de 35%, contra-ataque 8 | Provocar, redução de 35%, contra-ataque 14 e imunidade a efeitos negativos |
| `investida_rubra` | Investida Rubra, Ataque | 8 e 4 de Guarda em si | 12 e 8 de Guarda em si | 18 em cada inimigo e 10 de Guarda em si |
| `prisao_cristal` | Prisão de Cristal, Controle | 8, sem Congelar | 10 e Congelar | 14, Congelar e Estilhaçar |
| `elo_inspiracao` | Elo de Inspiração, Inspiração | +4 fixos à próxima carta de Ataque de Rhen neste turno | Promover uma carta Bronze de Rhen a Prata | Promover até duas cartas de Rhen em um rank, até Ouro; exilar a pilha inteira do Elo |
| `veu_espelhado` | Véu Espelhado, Guarda | 8 de Guarda a um herói | 12 de Guarda a um herói e reflexão 4 | 12 de Guarda a cada herói e uma proteção contra efeito negativo para cada um |
| `ponte_flamejante` | Ponte Flamejante, Ponte | 9 | 15 | 24 e Chamuscar 1 |

Postura dura até o fim do turno em que foi jogada. Reflexão e proteção do Véu duram até o início do próximo turno; a proteção é consumida ao impedir um efeito negativo. “Aliado” inclui o próprio herói quando a carta não restringe o alvo. Elo só mira Rhen. Um único Elo pode resolver por turno; a interface impede um plano próprio que já exceda esse limite, e uma violação na resolução falha com custo.

| Herói | Supremo, 1 ação com U pronto | Passiva padrão desta versão |
|---|---|---|
| Rhen | Sol Absoluto: remover a Guarda do alvo **antes** de causar 60 de dano | Brasa Crescente: +5% de dano nas cartas de Ataque por Centelha efetivamente ganha nesta luta, até +30%. O bônus permanece depois de usar U. |
| Ilsa | Reescrever Destino: 30 em todos os inimigos; reduzir em 2 a Carga de cada chefe/elite sobrevivente; 15 de Guarda em cada herói | Calmaria: se ninguém da dupla perdeu Vida no turno anterior, ganhar 1 Centelha no início deste turno, dentro do teto de 2. Não ativa no turno 1. |

**Ajuste B:** o bônus percentual do Rhen substitui +2 fixos por Centelha até +12. Evita aumentar desproporcionalmente o dano por cópia do Bronze. Conta só Centelhas realmente recebidas, não ganhos recusados por teto ou U; o contador de carreira da luta não zera ao gastar o medidor. Ponte, Controle, Supremo, reflexão e contra-ataque não são cartas de Ataque. **T:** comparar com a passiva antiga em sessões identificadas, sem misturar resultados. A troca não é prova de equilíbrio.

Elo Ouro exila todas as cartas físicas de sua pilha, reduzindo a circulação do deck. Isso pode acelerar outras cartas; registrar o turno do Exílio. Promoções não acrescentam cópias físicas.

### 5.1 Experimento autorizado — Impacto do Alvorecer (APK 0.1.20)

**D:** o autor aprovou implementar a proposta de Impacto, substituindo Corte Solar para teste, e aplicar o visual aprovado às cartas básicas. Trocas respeitam a função: Ataque por Ataque, Defesa por Defesa, Suporte por Suporte. Neste build as três cópias de Corte Solar são substituídas pelas três de Impacto; o total permanece 12. Não há seletor de baralho, compra nem desbloqueio comercial.

**T — ruleset `5.0-T.1`, conteúdo `0.2.0`:** Bronze 12 no inimigo escolhido; Prata 18 no escolhido + 6 em cada outro; Ouro 26 no escolhido + 10 em cada outro e Atordoar só no principal sobrevivente. Um componente por alvo; sem remover Guarda nem aplicar Chamuscar. Atordoar respeita Resistência e não acumula cancelamentos com Congelar. Brasa e bônus normais de Ataque valem nos componentes, seguindo a mesma fórmula central; Elo é consumido uma vez pela carta. O APK experimental seleciona esta variante; a tabela básica acima continua referência B.3 e parâmetro da comparação.

Há três treinos identificados por rank, sem recompensas. Campanha e bot usam Impacto. Saves antigos não são convertidos silenciosamente; relatório e perfil são preservados, com nova aventura explícita para o experimento. Bot `bridge-3-impacto` simula com o mesmo executor do motor. Os demais números B.3 continuam. [Especificação, arte e limites](docs/impacto-alvorecer-0.1.20.md).

## 6 Regras de mão e planejamento

### 6.1 Setup e compra

Cada combate começa com Centelhas 0, Carga 0, mão/monte/descarte novos e Iniciativa de Ilsa, que tem menos Vida máxima. A Vida vem da aventura. Criar as cartas físicas com ID e dono imutáveis, embaralhar cada deck com RNG persistido e comprar até seis pilhas/posições. A primeira posição à esquerda é a borda da Ponte.

Comprar uma carta física Bronze por vez, sempre à direita. Resolver toda fusão e cascata antes da próxima compra. Pilhas fundidas ocupam uma posição; pode ser necessário comprar mais de seis cartas físicas. Se o monte esvaziar, embaralhar o próprio descarte e continuar; se ambos estiverem vazios, parar mesmo com menos de seis posições. Não retirar cartas da mão do parceiro nem do Exílio.

A compra acontece no setup e no início dos turnos seguintes, nunca imediatamente após jogar, mover ou enviar. O começo do turno 1 reutiliza a mão do setup e não compra outra vez. Cartas jogadas/descartadas voltam separadas como Bronze ao descarte de seus respectivos donos, inclusive pilhas mistas da Ponte. Todos os ranks e estados da pilha são descartados ao sair. Exílio só retorna ao encerrar a luta.

### 6.2 Fusão

Cartas adjacentes de mesmo ID de habilidade fundem automaticamente se ambas estiverem abaixo de Ouro e nenhuma estiver Inspirada. Rank resultante = mínimo de 3 e soma dos ranks: 1+1=2, 2+1=3, 2+2=3. Ouro não funde. Conservar os IDs físicos das duas pilhas na pilha da esquerda. Depois de uma fusão, voltar a procurar pares da esquerda para a direita até estabilizar.

Verificar fusões também quando uma carta sai e fecha um espaço. Fusão de compra e fusão liberada ao remover Inspirada dão zero Centelha. Uma ação que cause uma ou mais fusões dá no máximo uma Centelha ao dono da mão afetada; a Ponte segue a exceção compartilhada abaixo. O ganho total por herói/turno, incluindo Calmaria, é no máximo dois.

### 6.3 Ações

Cada herói recebe três ações pagas por turno, sem acumular ou doar, e um movimento grátis. O movimento grátis resolve antes dos pagos. Mover tira uma pilha e a reinsere no começo ou à direita de uma pilha âncora. Não precisa gerar fusão para ser legal.

| Verbo | Custo | Origem e alvo |
|---|---|---|
| Mover grátis | 0, uma vez/turno | Carta física própria e âncora própria, ou começo |
| Mover pago | 1 | Mesmo contrato |
| Jogar | 1 | Carta física e alvo tipado pelo efeito |
| Ponte | 1 | Carta-ponte própria e parceiro |
| Supremo | 1 | Slot U e inimigo principal |
| Passar | 0 | Sem origem ou alvo |

Cada pessoa ainda pode marcar uma pilha para **descarte livre no fim do turno**. Isso não ocupa ação paga nem gera Centelha. A marcação faz parte do plano; se a origem já saiu, nada acontece. Pode desfazê-la antes de confirmar.

O plano contém M e ações 1–3 com `{physicalCardId ou U, verbo, alvo/âncora}`. Não usar apenas índice visual ou nome da habilidade. A confirmação trava o plano; espaços não preenchidos viram passar. Ações pagas inválidas na resolução consomem sua ação, sem substituição. A interface deve impedir escolhas já inválidas no planejamento e avisar sobre dependências conhecidas; não revelar o plano secreto do parceiro para prever resultados.

### 6.4 Alterações durante a resolução

- Origem absorvida numa fusão: usar a pilha que agora contém o ID físico e seu rank atual.
- Duas ações apontam IDs que viraram uma pilha: a primeira pode usá-la; a segunda falha se a pilha já saiu.
- Origem ausente, na mão do parceiro ou Em trânsito: ação falha com custo.
- Âncora absorvida: usar a pilha resultante. Âncora ausente: mover ao fim. Origem e âncora na mesma pilha: nenhuma mudança, com custo/uso do movimento.
- Inimigo marcado morto: redirecionar ao primeiro vivo à direita de sua posição original, voltando à esquerda. Sem inimigos vivos, encerrar a luta.
- Herói/carta marcado incompatível ou ausente: sem substituição. Jogar descarta a carta e gasta a ação. No Elo, resolver apenas os alvos ainda válidos, sem substituir os demais.
- Rank alterado: usar texto atual. Alvo de tipo incompatível faz o efeito falhar. Para Elo Bronze, o alvo é Rhen; Prata/Ouro usam lista de IDs de cartas, escolhida segundo a prévia própria do plano. Uma mudança causada pelo parceiro não permite retarget após confirmar.

### 6.5 Ponte

Enviar uma Ponte custa uma ação e insere a pilha na primeira posição da mão do parceiro, mesmo acima de seis posições. Resolver fusões idênticas e cascatas; se a pilha enviada fundir com Ponte do receptor, emissor e receptor ganham uma Centelha cada, sujeitos ao teto individual. Cascatas dessa ação não concedem ganhos adicionais. Se não ocorrer a fusão de Ponte, fusões incidentais na mão receptora dão no máximo uma Centelha ao receptor, e zero ao emissor.

A pilha enviada ou sua resultante recebe Em trânsito até o fim do turno. Não pode ser jogada, movida, reenviada ou promovida. Pode participar de fusão automática com outra carta, transferindo o estado à pilha resultante; não cria ação extra. Ao sair, cada carta física volta ao descarte do dono. No fim do turno, após o descarte livre, descartar pilhas excedentes até seis. No APK, se ainda houver excesso, abrir uma escolha pública obrigatória antes de avançar; o bot descarta por sua política.

### 6.6 Promoção

Promover altera rank sem criar carta física, dá zero Centelha e aplica Inspirada até o próximo início de turno. A pilha não funde enquanto Inspirada. No início seguinte, retirar o estado e resolver fusões sem Centelhas antes da compra. A carta promovida pode ser jogada no turno da promoção se sua ação ainda não passou.

## 7 Ordem do turno e Supremo

### 7.1 Ordem executável

1. Expirar Guarda, reflexão e proteção do Véu dos heróis do turno anterior; acender U apenas para quem já atingira o limiar ao terminar o turno anterior; reiniciar o contador de ganhos deste turno; aplicar Calmaria; remover Inspirada e resolver suas fusões sem ganho; comprar, exceto a compra já feita no setup do turno 1. Herói Caído não compra nem recebe ações.
2. Mostrar a intenção já revelada, seus valores e alvos. No turno 1, revelar depois do setup; nos demais, reutilizar a revelação do fim anterior.
3. Planejar e confirmar os dois planos, sem executar efeitos de cartas na escolha.
4. Resolver M da Iniciativa, M do outro e depois ações 1/1, 2/2 e 3/3, sempre a Iniciativa primeiro. Se um herói cair antes de seu marcador, ele não age. Resolver fusões após cada mutação de mão e as reações de dano imediatamente.
5. Assim que o segundo Supremo do turno resolver, aplicar Ressonância Dupla, se a luta continuar. Se ambos indicaram alvos principais diferentes, usar o alvo principal válido do segundo Supremo. A interface deve tornar esse resultado previsível.
6. Inimigos vivos agem da esquerda para a direita, salvo intenção cancelada por controle. Aplicar reações e verificar fim de combate após cada componente de dano; não executar ações após vitória/derrota.
7. Expirar efeitos de fim de turno, resolver descartes livres/excesso, retirar Em trânsito, tratar U expirado e alternar Iniciativa. Aplicar +1 Carga aos chefes vivos e revelar a intenção seguinte. Salvar o resultado e o próximo estado antes de animar. O resumo textual não bloqueia o combate.

Usar eventos de domínio para distinguir dano em Vida de dano absorvido; cura posterior não apaga o fato de que alguém perdeu Vida. Vitória encerra a resolução de combate imediatamente, antes de consumir ações restantes. O resultado e a transição da aventura são confirmados uma vez.

### 7.2 Centelhas e U

**B — `5.0-B.3`:** medidor de seis, teto de duas Centelhas por herói/turno, conforme §6. Atingir seis acende U no início seguinte. Calmaria é aplicada depois dessa verificação e só pode acender U no próximo turno. Sem bônus de setup, o primeiro U é possível no turno 4. Fontes de Centelha e teto de ganho permanecem; não conceder Centelha pela compra ou por promoção para acelerar artificialmente o medidor.

U fica disponível no turno em que acende e no seguinte. Enquanto pronto não recebe Centelhas; excedentes são perdidos. Usar U zera o medidor e bloqueia novos ganhos até o fim daquele turno. Se expirar sem uso, volta a três no fim do segundo turno, metade do medidor B.3. O contador histórico da passiva do Rhen permanece.

Ressonância: os dois Supremos resolvem seus efeitos e, se ainda houver inimigo, causam +50 fixos ao alvo principal definido acima e cancelam sua intenção por Atordoar, mesmo com Resistência. Esse dano não recebe bônus ofensivos, mas é absorvido por Guarda; não dispara reflexão/contra-ataque. Aplicar a Resistência conforme §8. Os efeitos de Reescrever Destino permanecem: 30 em área, redução de dois pontos de Carga e 15 de Guarda para cada herói.

**T — revisão de cadência 0.1.18:** investigar abertura em aproximadamente 3–4 turnos, Kael em aproximadamente 5–7 e primeiro U em T4–6, útil antes da cauda da luta. Com o medidor de seis, o mínimo natural é T4. A hipótese anterior de alongar bosses para 7–9 turnos não é mais o objetivo deste ciclo. Comparar primeiro U disponível/usado, Ressonância, tempo real e quedas; não usar uma taxa isolada de Ressonância para escolher a duração. Futuros elites terão alvo próprio. Não alterar Vida artificialmente durante a luta para cumprir metas. Cenários de tutorial podem iniciar com U pronto, mas ficam identificados e fora da amostra de cadência natural. Faixas são hipóteses, não garantia para cada seed.

## 8 Dano e efeitos

### 8.1 Ordem e acúmulo

**B:** para cada componente de golpe, executar: remoção de Guarda expressa → base do rank e condicionais → bônus fixos → bônus percentuais ofensivos e vulnerabilidade → Enfraquecer do atacante → reduções do defensor → Guarda → Vida → reações → efeitos posteriores da carta. Arredondar para baixo após a etapa percentual ofensiva e após a redução defensiva; nunca produzir dano negativo.

`bruto = floor((base + min(15, somaFixos)) * (1 + min(1, somaPercentuais)))`

`recebido = floor(max(0, bruto - enfraquecer) * (1 - min(0.60, reducoes)))`

Guarda absorve até `recebido`; o restante reduz Vida. Perfuração futura ignora Guarda, não as outras reduções, salvo texto explícito. Bônus condicionais impressos na própria carta fazem parte da base. O +30 da Ressonância e reações usam valor fixo, sem bônus do atacante; sofrem reduções/Guarda aplicáveis do defensor.

Na telemetria e na prévia, perda efetiva de Vida é limitada à Vida restante do alvo. Registrar separadamente dano absorvido por Guarda e excesso: `recebido = Guarda absorvida + Vida efetivamente perdida + excesso`. Remoção explícita de Guarda é outro efeito, não dano absorvido. Ressonância pertence à dupla e não é duplicada nas contribuições individuais. Relatórios antigos sem essa separação permanecem identificados como legados; não é possível reconstruir excesso a partir de totais agregados.

Guarda soma, nunca reduz o valor existente e não tem teto extra no APK; a dos heróis expira no próximo início. A dos inimigos permanece até consumir/remover. Repetir Postura mantém, até o fim do turno, a maior redução e o maior contra-ataque de Postura recebidos, e a imunidade se alguma era Ouro; não soma cópias. Outras fontes distintas podem somar reduções até 60%.

Reflexão de Véu não acumula acima de quatro por herói e contra-ataque de Postura não acumula acima do maior rank ativo. Os dois podem disparar no mesmo golpe. Um golpe direto de valor recebido positivo dispara reação mesmo se a Guarda absorveu tudo, desde que o herói continue de pé. Reações não geram outras reações, Centelhas ou efeitos de cartas. Área conta como um golpe direto em cada alvo; cada herói só reage ao seu próprio golpe.

### 8.2 Duração e precedência

| Efeito | Regra B |
|---|---|
| Chamuscar | +10% de dano recebido por acúmulo, máximo três; duração de dois turnos incluindo o da aplicação. Reaplicar renova a duração total. Um golpe não recebe o Chamuscar que ele próprio aplica depois do dano. |
| Estilhaçar | +50% à próxima carta de Ataque no alvo. Consumir no golpe mesmo se Guarda absorver todo o dano. Não consumir com Ponte, Controle ou Supremo. |
| Congelar/Atordoar | Cancelar uma intenção na próxima janela de ação do alvo. Não acumular cancelamentos. A aplicação bem-sucedida já concede Resistência até o fim dos dois turnos seguintes ao da aplicação. |
| Resistência | Impedir novos Congelar/Atordoar comuns; Ressonância ignora. Aplicado no turno T, protege também T+1 e T+2 e sai ao fim de T+2. Não decrementar como se durasse só um turno futuro. |
| Provocar | Redirecionar componentes de alvo único para Rhen até o fim do turno; não concentra ataques de área. Em golpe com “alvo principal + outro”, recalcular o outro sem atingir o mesmo herói duas vezes. |
| Imunidade de Postura Ouro | Impedir efeitos negativos novos até o fim do turno, sem remover os já presentes. |
| Proteção de Véu Ouro | Cada herói anula individualmente o próximo efeito negativo até o próximo início; reaplicar renova uma proteção, sem empilhar cargas. |
| Fuligem | Remover o movimento grátis no próximo turno, independentemente de ser aplicada antes do fim do turno atual. |
| Enfraquecer futuro | Usar a maior magnitude ativa, sem somar cópias; cada aplicação conserva sua expiração. Duração N inclui o turno da aplicação. |
| Inspirada e Em trânsito | Expirações específicas de §6; não usar um contador genérico que as encerre antes da hora. |

Ao aplicar um efeito negativo, verificar primeiro imunidade e depois a proteção consumível. Congelar rejeitado pela Resistência não consome a proteção contra debuff. Efeitos independentes de uma mesma carta resolvem em ordem: Prisão Ouro aplica Congelar e depois Estilhaçar; falhar o primeiro por Resistência não impede o segundo. Heróis no APK básico não recebem controle que os atordoe; esse efeito fica para conteúdo futuro.

## 9 Inimigos e Carga

### 9.1 Intenções

Inimigos comuns usam ciclo; Kael usa dado virtual com pesos de 1d6 e não repete a última intenção normal. Rolar novamente até uma intenção normal diferente; o Especial não altera essa memória. Toda aleatoriedade vem do RNG do estado salvo; não de relógio, IA ou animação.

Fixar valores e alvo ao anunciar. Maior/menor Vida se refere à Vida atual no anúncio; empate escolhe o herói da Iniciativa. Provocar e queda do alvo permitem o redirecionamento descrito; mudar a Vida por Guarda/cura não troca o alvo. Fase 2 só afeta **a próxima revelação**, mantendo os números da intenção já anunciada. Ao começar com um herói Caído, “ambos” significa apenas heróis de pé.

| Inimigo | Vida B | Intenções |
|---|---|---|
| Eco-Lobo | 35 | Mordida 8 → Mordida 8 → Uivo, +3 permanentes aos seus próximos golpes. Ciclo reinicia; Uivo não causa dano direto. Alvo por papel, conforme abaixo. |
| Sentinela de Lasca | 45 | Ganhar 10 de Guarda → Golpe 8 no de maior Vida → Golpe 8 no de maior Vida. Ciclo reinicia. |
| Kael | 540; Fase 2 a 270 ou menos | Tabela abaixo. |

**B — papéis dos Eco-Lobos:** no setup da dupla, o primeiro lobo mira o herói de maior Vida e o segundo o de menor Vida; um único lobo mira o de maior Vida. O papel é salvo no inimigo e não muda quando o companheiro morre. Cada intenção fixa seu alvo ao anunciar, com os mesmos desempates, Provocar e redirecionamento por queda já definidos; alteração posterior de Vida não recalcula o alvo. O lobo não lê o plano secreto do jogador.

**B — ruleset `5.0-B.3`, APK 0.1.18:** Kael passa de 640/320 para 540/270; em conjunto, medidor 8→6, retorno ao expirar 4→3, Sol Absoluto 40→60, Ressonância 30→50 e Mordida do Eco-Lobo 6→8, com os papéis complementares acima. Vida do lobo continua 35, janela de U dois turnos e teto duas Centelhas. Dano/intenções de Kael, Fúria, fontes de Centelhas, Calmaria, Reescrever Destino, ações e fórmula de dano não mudam. A matriz final de 8.256 aventuras simuladas separou alterações isoladas e combinadas. Nas 256 lutas reservadas por política, BOT teve mediana de Kael 7→6, U de Rhen disponível em 49,22%→76,56% e Ressonância 21,09%→35,16%. As medianas de primeiro U, condicionadas a ele ficar disponível, foram Rhen 7→6 e Ilsa 6→5. Todos os bots venceram, sem Caídos: não é validação de desafio ou diversão humana. A perda média de Vida total no encontro BOT passou de 0,56 para 2,58, ainda baixa. [Plano e limites](docs/plano-gameplay-e-negocio-0.1.18.md), [método e resultados](entregas/evidencias-0.1.18/balanceamento/METODO-E-RESULTADOS.md) e [resumo final da comparação](entregas/evidencias-0.1.18/balanceamento/summary.csv). Não há clímax garantido nem Vida ajustada durante a luta.

Histórico: B.2 elevou Kael de 340/170 para 640/320 para abrir espaço a U/Ressonância. Sua evidência pertence àquela revisão, não à B.3. [Método histórico](docs/balanceamento-kael-0.1.11.md). Saves com outro ruleset são preservados para exportação e exigem nova aventura para usar B.3; o perfil local já registrado deve ser conservado.

| Dado | Kael Fase 1 | Fase 2 |
|---|---|---|
| 1–2 | Lâmina Cinzenta: 12 no de maior Vida | 15 |
| 3 | Varredura: 7 em cada herói | 10 em cada |
| 4 | Muralha: 15 de Guarda | 20 de Guarda e 4 em cada herói |
| 5 | Brasa Fria: 6 no de menor Vida e Fuligem | 9 e Fuligem |
| 6 | Carga Dobrada: +1 Carga imediata e 5 no de menor Vida | +1 e 8 |
| Carga 3 | Juízo: 18 no de maior Vida e 8 no outro de pé; zerar Carga após executar | 21 e 11 |

A partir da intenção do turno 10, adicionar Fúria de +4 por componente de dano, aumentando mais quatro por turno posterior. Não aumenta Guarda, Uivo ou ganho de Carga. Esse adicional já aparece no anúncio.

### 9.2 Carga revisada

Cada chefe/elite tem Carga de zero a três. No fim do turno, +1 antes de revelar; excedente é perdido. Em três, anunciar Especial sem rolar. Na abertura, Carga zero e intenção normal. Ganhos da intenção Carga Dobrada acontecem ao executá-la; não trocam a intenção normal já em execução.

**Ajuste B contra bloqueio repetido:** reduzir Carga depois que um Especial foi anunciado **não cancela a ação**. Cada ponto efetivamente removido depois desse anúncio reduz em 20% seus componentes de dano, até 40%, independentemente da Carga restante. Registrar `specialMitigationPoints` no anúncio; não inferir a mitigação apenas da Carga atual. Essa redução participa do teto defensivo de 60% junto com a defesa do herói; aplicar uma única redução total. Efeitos não danosos do Especial não são removidos por essa mitigação.

Especial não controlado executa com essa mitigação e zera a Carga. Se Congelar/Atordoar cancelar a intenção, o chefe não age e sua Carga se torna `min(cargaAtual, 2)`. O ganho de fim de turno pode anunciar outro Especial; a Resistência impede controle comum consecutivo. Mitigação do anúncio anterior não passa ao novo. Redução de Carga com intenção normal só adia um próximo Especial.

Exemplo: Kael anuncia Juízo de 18/8 com Carga 3; Reescrever Destino retira dois pontos. A intenção continua, agora com 40% de mitigação, e daria 10/4 sem outra redução. Se a dupla também fizer Ressonância, a intenção é cancelada, a Carga fica em 1 e termina o turno em 2. **T:** validar o valor do suporte e a pressão do chefe com essa regra antes de expandir Maré Mental.

## 10 Vitória, derrota e recuperação

Vitória: todos os inimigos com Vida zero. Caído: herói com zero, sem compra e ações; mão fica preservada e não é alvo de ataques. Efeitos de cura permitem reerguer, mas o conjunto básico do APK não possui carta de cura. No modo solo, o humano pode continuar observando e passando enquanto o bot tenta concluir; oferecer sempre reiniciar.

Ao terminar uma luta vencida, um Caído volta com 25% da Vida máxima, arredondado para baixo, antes da próxima cena. Guardas, efeitos de combate, Exílio, mão, Carga e Centelhas são limpos. Rota e bônus narrativos com duração explícita permanecem.

Derrota: ambos Caídos. **Ajuste B:** oferecer “Repetir esta luta com Vida cheia” e “Recomeçar a aventura”. A primeira preserva escolhas/bônus da aventura, restaura a Vida e refaz o setup; a segunda limpa os fatos e reinicia na Taverna. Sem custo, energia ou compra. Esse checkpoint substitui a repetição obrigatória com a Vida baixa anterior.

Cada tentativa recebe `attemptId` próprio. Repetir usa a mesma seed de combate e a mesma versão de regras, gerando a mesma ordem inicial; mudar seed é opção explícita das ferramentas de teste e inicia outra tentativa identificada. Não buscar vitórias por rerrolagem invisível. Reiniciar é sempre possível, inclusive durante uma luta, sem esperar derrota.

**T (decisão do autor, 27/10/2026):** nos rulesets que ligarem `retryVariesSeed` (hoje só o candidato `5.0-T.3-cand2`, não suportado), "Repetir esta luta" usa uma seed derivada deterministicamente da seed do combate e do número da tentativa: a mesma aventura com os mesmos comandos reproduz as mesmas tentativas, mas cada tentativa abre com outra ordem. Motivo: com inimigos mais fortes, a mesma seed fazia um jogador que repete a mesma linha nunca terminar o arco (medido no T.3-cand). Não é rerrolagem invisível: a tentativa é identificada e a seed fica registrada. T.1 e T.2 continuam com a mesma seed.

## 11 Bot do APK

**B:** bot determinístico de regras, sem LLM, que usa seu estado completo e a visão pública permitida do parceiro. Não pode ler o plano confirmado do humano, os nomes ocultos, a ordem do monte ou rolagens futuras. Ambos os heróis devem ser selecionáveis pelo humano.

Na heurística, “Ponte elegível” significa abaixo de Ouro e sem Inspirada/Em trânsito, tanto na origem quanto no receptor; a política procura uma fusão possível. O jogador humano pode enviar legalmente Ouro ou enviar sem par para redistribuir cartas, sem ganho de Centelha de Ponte quando não houver fusão.

Construir um plano sequencial numa cópia do estado para prever apenas as próprias ações. Não substituir o motor por regras paralelas: bot e prévia invocam os mesmos comandos de domínio. A simulação não altera RNG nem estado reais. O plano continua sujeito à resolução intercalada e pode falhar por ações do parceiro.

1. Movimento grátis: escolher uma fusão útil; desempatar por mais fusões, maior rank resultante, menor posição original e destino. Com sinal de Ponte e duas Pontes públicas elegíveis, coordenar envio/recepção. Um sinal já confirmado do humano propõe que o bot receba; sem plano confirmado, preferir a borda já disponível e, em situação simétrica, quem tem Iniciativa envia. Rhen prioriza a própria fusão, preferindo uma que também mantenha a borda receptora; se nenhuma mantiver, faz a fusão útil e abandona a reserva. Ilsa, recebendo para Rhen ainda abaixo do limiar de U e com U apagado, prioriza manter/preparar a borda para ajudá-lo a ganhar Centelhas; usa uma fusão que preserve a borda quando houver. Só mover uma Ponte para preparar recepção quando houver par elegível, recepção combinada e nenhuma fusão escolhida. Fuligem continua impedindo M. Sem benefício, passar M.
2. Para cada marcador pago, na ordem: usar U se pronto e o parceiro tiver U pronto, pingar Supremo pronto, a janela expirar neste turno ou o inimigo principal estiver a até 20% de Vida. Alvo principal: maior Vida entre inimigos vivos, desempate à esquerda.
3. Evitar queda: com intenção que prevê derrubar um herói, usar a defesa própria disponível que mais reduza a perda total de Vida da dupla; desempatar por menor posição. Usar a prévia de intenções atuais, sem presumir ações do humano. Esse passo não repete uma defesa que já removeu o risco na simulação própria.
4. Usar Prisão Prata/Ouro em alvo com intenção ofensiva e sem Resistência/controle pendente, priorizando maior dano total anunciado, depois menor Vida e posição à esquerda.
5. Ilsa: um Elo por turno. Ouro promove até duas cartas elegíveis de Rhen, priorizando Ataque, menor rank e posição à esquerda; Prata promove o primeiro Ataque Bronze elegível, ou primeiro Bronze se não houver Ataque. Bronze é usado se Rhen de pé tiver Ataque na mão e ainda existir ao menos uma janela paga dele a partir desse marcador. Sem alvo legal, não jogar Elo.
6. Enviar a Ponte se o parceiro tiver Ponte elegível na primeira posição e o bot não estiver reservando sua própria borda para receber. O sinal não proíbe todo envio: os papéis coordenados evitam que dois bots apenas esperem um pelo outro. Para um envio motivado pelo sinal, pelo menos um herói deve poder aproveitar Centelha segundo as informações disponíveis; não presumir o plano ou o teto já usado oculto do parceiro. Não jogar nem enviar a Ponte reservada. Sem par elegível público ou com parceiro Caído, não reservar. U, prevenção de queda, controle e Elo mantêm as prioridades acima.
7. Jogar a carta de dano com maior dano próprio previsto no inimigo de menor Vida; desempates por maior rank e menor posição. A prévia considera Guarda, passiva própria e efeitos públicos, sem atribuir valor a ações ocultas.
8. Se não houver dano, usar a defesa que mais previne perda de Vida positiva nas intenções atuais, sem repetir efeito sem ganho. Caso contrário, passar.

O bot não usa movimentos pagos no APK 0.1. Se não puder jogar nenhuma carta e a mão estiver cheia, marcar para descarte livre a carta de menor rank e menor posição que não esteja preservada para Ponte; se todas estiverem preservadas, não descartar. Para excesso acima de seis no fim, descartar primeiro menor rank e depois posição mais à direita, sem ignorar o limite obrigatório. Se houver Cura no futuro, priorizar reerguer um Caído antes de aplicar qualquer limiar de Vida do herói de pé.

Pings do bot derivam das escolhas finais: Supremo, Congelar, Ponte, Defender ou Atacar, até dois, nessa prioridade. Pings de defesa/ataque do humano não são garantias de efeito e não suprimem automaticamente a proteção contra queda. **T:** comparar desempenho e desperdício por herói; a política é implementável, não uma promessa de parceiro competente.

**B — política `bridge-2`, desde o APK 0.1.12:** o ping de Ponte do bot só anuncia um envio planejado; uma reserva receptora não anuncia outro envio. O sinal humano continua sendo intenção, não garantia de uma carta oculta. Cada turno automático registra `botPolicyVersion`; dados antigos sem esse campo permanecem sem identificação retrospectiva. A evidência original usa `5.0-B.2`, com Kael em 640/320; não transportar suas taxas para revisões numéricas posteriores. [Comparação pareada e limitações](docs/bot-ponte-0.1.12.md).

**B — política `bridge-8-utilidade`, desde o APK 0.6.0-dev.8:** no solo, o bot passa a escolher pela **utilidade do estado simulado** as prioridades 3, 4, 7 e 8 da lista acima e o Elo Bronze da 5. Cada plano candidato é simulado no motor, numa cópia, até a fase dos inimigos e a detonação dos golpes adiados, sem ler a revelação seguinte. O resultado é pontuado por considerações com pesos de um catálogo central. O **portão de queda** vem antes da utilidade: entre os planos, vence o que deixa menos heróis Caídos. A coordenação continua regra, com as decisões de antes, lidas pelas ops das cartas e não pelo nome: o movimento grátis (1), o Supremo (2), a promoção da 5 e o envio da Ponte (6). O envio decidido pela regra entra no plano mesmo quando as prioridades de cima ocupariam os três marcadores. O bot **respeita o pedido de promoção público do parceiro**: não joga nem envia a carta pedida antes da ação em que o parceiro vai promovê-la. O movimento grátis ainda não segue esse pedido. A Sincronia esperada só conta com um único inimigo vivo e sinal de ataque do parceiro. O `bridge-7-elo-janela` segue **congelado** para os harnesses e os resultados gravados. Planos já confirmados em saves antigos resolvem sem replanejar. Nenhuma regra de jogo deste documento muda; a informação permitida é a mesma do primeiro parágrafo. Pesos e limites são B, medidos só em simulação. [Relatório e medição](entregas/evidencias-0.6.0/etapa-8-relatorio.md).

## 12 Interface e arte

**D:** Android em retrato, cena vertical de Kael ao fundo e mão de seis cartas juntas/sobrepostas. A ordem esquerda-direita é lógica de jogo, independentemente da sobreposição. Destacar a borda da Ponte. U é botão separado; não ocupar uma das seis posições.

Toque abre uma carta para leitura e escolha de verbo/alvo; consultar não reserva ação. Mover também deve funcionar por “Mover” → selecionar âncora/começo, sem exigir arrastar. Ponte oferece “Jogar” e “Enviar”. Elo oferece seleção de IDs elegíveis do parceiro. Confirmar mostra M, ações numeradas, alvos e descarte; a resolução explica falhas e custo gasto.

Mostrar Vida, Guarda, intenção com alvos/valores, Carga, ações restantes, movimento grátis, Centelhas e expiração de U. Valores impressos são base; “Prévia” identifica cálculo com modificadores próprios conhecidos. A prévia não incorpora o plano secreto do parceiro e deve declarar essa limitação de forma curta. Não mostrar nova estrela definitiva antes da resolução.

Em mãos temporariamente maiores que seis, disponibilizar todas as posições e os descartes obrigatórios. Em telas estreitas, a lista acessível ou navegação de cartas mantém todas selecionáveis. Texto ampliado pode rolar. Tipo usa ícone e cor; impedir que brilho seja a única indicação de alvo/estado. Replay e animações puláveis e opção de movimento reduzido. Som/háptica opcionais não atrasam o motor.

Referência principal de interface: [combate com textos v5](conceito%20visual/combate/tela-combate-textos-v5.png) e [carta aberta v5](conceito%20visual/combate/tela-carta-textos-v5.png). Usar [Kael e cenário](conceito%20visual/combate/kael-imersivo-v2.png) como arte de fundo. Mockups são referência de apresentação, não telas estáticas para substituir o jogo. Informações de turno e dano neles são históricas e devem vir do motor atual. Arte faltante admite ilustração provisória identificada, preservando função e leitura; Pulso Astral não aparece na mão nem na loja do APK.

**D — aprovação visual deste ciclo:** após comparar A Solvarra refinada, B Janela de arte e C Arte até as bordas, o autor escolheu **C em 23/10/2026**, pedindo identificação mais clara de Bronze, Prata e Ouro. A [comparação de cartas](docs/previews/cartas-0.1.18/index.html) e a [imagem comparativa](docs/previews/cartas-0.1.18/comparativo-cartas.png) preservam o estudo apresentado. A direção escolhida usa ilustração até as bordas, degradê escuro para leitura e faixa esquerda exposta com metal por rank, inicial, uma/duas/três marcas e nome do rank. Seleção tem contorno claro independente. Preservar arte original, função, nomes e efeitos reais; o verso continua sem revelar a habilidade do parceiro. Aplicação na revisão 0.1.19, com verificações registradas em sua validação; a 0.1.18 conserva a moldura anterior. A prévia de navegador não comprova usabilidade em Android.

**D — retorno visual posterior à 0.1.19:** o autor rejeitou o acabamento simplificado e a coluna de rank por perderem a identidade do jogo. Preservar metal pintado, detalhes de moldura e os ícones existentes de Solvarra; não substituir símbolos por emojis. Referências de golpes de anime orientam gesto, energia e linguagem visual, mas devem ser adaptadas ao Rhen, preservando rosto, cabelo ruivo e armadura, como na referência Pulso Astral. O [estudo de refino com medalhões](docs/previews/cartas-refino-solvarra-v2/index.html) apresenta uma proposta concreta para revisão; no ajuste seguinte, o autor definiu o ícone de ataque/defesa/suporte no medalhão maior, sem numeral ou nome de rank, retirando o selo pequeno. O metal identifica o rank e o nome da ação deve ficar horizontal e centralizado. Essa atualização está na prévia, sem aplicação posterior ao APK. O estudo de soco não inclui nova regra ou técnica no catálogo. O APK 0.1.19 e suas validações anteriores permanecem como histórico de execução, sem implicar aprovação visual definitiva.

**D — aprovação posterior do card:** o autor aprovou o visual ajustado de **Impacto do Alvorecer** e o definiu como o **primeiro card da loja futura**. Referência vigente: [carta aprovada](docs/previews/cartas-refino-solvarra-v2/rhen-impacto-alvorecer-funcao-v2.png). Rhen executa o golpe; a moldura mantém o metal trabalhado e um único medalhão com ícone de função, sem numeral/nome de rank; o nome da ação fica horizontal e centralizado. **Histórico:** a aprovação visual original não incluía mecânica. Na autorização posterior, a proposta foi aprovada para implementação experimental na 0.1.20, conforme §5.1. Balanceamento continua T e preço permanece indefinido; loja e cobrança continuam F.

**D — aplicação posterior, 0.1.20:** o autor autorizou levar o refino aprovado às cartas básicas. A face compartilhada usa a moldura pintada, um medalhão de função, metal por rank e nome centralizado horizontal, sem coluna/numeral de rank. Acessibilidade e leitor conservam o nome do rank. Arte de Impacto é incorporada isoladamente. As direções anteriores da 0.1.19 permanecem históricas; as evidências da 0.1.20 registram o resultado Android.

## 13 Modelo de negócio e expansão

**D:** o mundo base Solvarra, Rhen, Ilsa, cartas básicas e oponentes básicos são gratuitos e prontos para jogar. A campanha básica deve continuar completa com suas cartas comuns. Mundos, heróis e técnicas adicionais serão vendidos diretamente, com conteúdo conhecido, sem sorteio. Heróis incluem suas cartas próprias; técnicas podem ter efeitos jogáveis. Não comunicar “apenas cosméticos” nem prometer ausência de vantagem mecânica sem demonstrá-la.

**D:** mundo da aventura e fantasia do herói/cartas são escolhas independentes: uma técnica ninja original pode ser usada em um mundo de mechas original. Manter regras, funções, rank, IDs e dono legíveis sob qualquer apresentação. Mundos de gelo, toon e mechas são exemplos de expansão, não conteúdo entregue. Referências como Naruto e Evangelion expressam fantasias; nomes, personagens e assets oficiais não são produtos licenciados do projeto.

**B para a definição do catálogo futuro:** distinguir pacote de mundo (aventuras, encontros, ambientação e possíveis regras ambientais), pacote de herói (personagem e conjunto básico completo), técnica (mecânica substituível conhecida) e variante visual (mesmo efeito com outra apresentação). Um recolor deve ser comunicado como visual, sem prometer a profundidade de uma nova campanha. Conteúdo já comprado não depende da manutenção da assinatura do mestre para uso nas aventuras preparadas compatíveis.

**B:** a compra não transforma Bronze automaticamente em Ouro, não vende ação extra e não exige duplicatas para funcionar. Essas restrições preservam a economia usada para testar o núcleo.

**B para protótipos futuros:** técnica ocupa um dos três espaços pessoais e mantém três cópias, total de 12 com a Ponte. Não adicionar cartas e diluir fusões, nem abrir espaços pagos, como efeito implícito da compra. Medir dano por ação/cópia, tempo para vencer, pressão sofrida, frequência dos combos e contribuição do parceiro. Técnicas podem ser fortes com custos reais e situações próprias; espetáculo não substitui equilíbrio.

**T/F:** o Super Mestre é o serviço generativo opcional que conduz narrativa, memória, escolhas e propostas de monstros/encontros dentro do contrato da seção 3.2. Testar assinatura do anfitrião cobrindo a aventura da dupla, com limites de uso compreensíveis, antes de fixar recorrência ou preço. Testar empréstimo do mundo/herói/técnica durante a aventura do anfitrião e compra para uso independente; isso ainda não constitui direito comercial concedido. Compras de conteúdo permanente e serviço recorrente são ofertas distintas. Não prometer IA ilimitada/vitalícia ou geração livre de regras sem suporte do motor.

**T/F:** avaliar uma economia futura com moedas ganhas jogando e anúncio voluntário para bônus adicional, sem tornar anúncio requisito para receber a recompensa-base. “50 por vitória +25 ao assistir” e “300 por item” são exemplos ilustrativos para pesquisa, não valores aprovados, preço real ou economia implementada. Comparar esforço para obter, valor percebido, repetição, receita e experiência sem anúncio. Não incluir carteira, SDK de anúncio, loja ou cobrança na 0.1.18.

Técnicas espetaculares precisam de custos, condições e interações reais. Não adotar como estratégia aumentar deliberadamente o poder a cada venda e enfraquecer depois para estimular outra compra. Alterações de balanceamento continuam possíveis, documentadas e observadas; o comportamento comercial de outro jogo não foi demonstrado por esta análise. **T:** validar disposição de compra, compreensão da oferta e contribuição dos dois heróis antes de ampliar catálogo.

O antigo passe de R$ 14,90 e os preços de R$ 29–39 são cenários históricos, não tabela vigente. Contabilizar IA e operação de todas as duplas gratuitas e pagantes, reembolsos, tributos, taxas, aquisição, produção e remuneração. Margem por assinante isolado não demonstra sustentabilidade. Convite aceito não equivale a crescimento sustentável.

**D/F — preferência posterior:** o autor já possui conta Mercado Pago e propôs Pix. Considerar o provedor no piloto futuro, respeitando as regras aplicáveis do canal Google Play; não há integração, cobrança nem preço nesta revisão.

**Atualização 0.3.0 (D/B/T/F):** a jornada usa uma moeda só, o Diamante, ganha jogando e guardada no perfil do aparelho, em arquivo próprio fora do save. Ele compra cartas alternativas a preço uniforme (40; a primeira compra, 20, é T). Não compra mundo nem herói. Não há anúncio, compra com dinheiro, cobrança nem telemetria remota; o relatório local registra ganhos e gastos com origem. Detalhes em [docs/modelo-negocio-0.3.md](docs/modelo-negocio-0.3.md).

Antes de cobrança/publicação em loja: definir identidade, restauração de direitos, catálogo e reembolso; rever políticas de pagamentos, privacidade, faixa etária, moderação e uso de conteúdo gerado. Esta especificação não certifica conformidade. O APK local usa apenas dados no aparelho, sem telemetria remota automática.

### 13.1 Experimento futuro de anúncio recompensado

**T/F:** oferecer o anúncio após o resultado de um encontro completo ou encerramento de aventura, nunca após cada inimigo derrotado nem no meio do combate. A vitória entrega a recompensa-base independentemente de anúncio, conexão ou disponibilidade de inventário. Assistir é uma escolha explícita para um bônus fixo informado antes; Continuar tem acesso claro e não exige anúncio. Não cobrar que os dois integrantes assistam para liberar a aventura.

Começar comparando oferta somente no encerramento com ausência de oferta; depois avaliar encontros intermediários. Limite de duas ofertas por dia é hipótese de piloto, não padrão implementado. Moedas futuras priorizam variantes, acabamentos e técnicas selecionadas; mundos/heróis continuam compra direta inicialmente, e consumo recorrente do Super Mestre tem orçamento separado. Não prometer que publicidade financiará geração ilimitada ou que todo conteúdo será obtido pelo mesmo câmbio de moeda.

Conceder o bônus pela confirmação válida da rede, com ID de transação único e retomada idempotente; não contar apenas segundos num relógio local ou prometer duração fixa sem validar o formato. Falha ao carregar não bloqueia o próximo passo nem retira a recompensa da vitória. A moeda não é dinheiro, não é transferível e não tem saque. [Requisitos de anúncios recompensados do AdMob](https://support.google.com/admob/answer/7313578?hl=en), consultados em 23/10/2026.

Medir receita total por jogador, conclusão/repetição de aventuras, abandono depois da oferta, progresso sem anúncio e substituição de compras. Receita ilustrativa: impressões monetizadas / 1.000 × eCPM observado; não há previsão de eCPM ou receita aprovada. Comparar grupos com e sem oferta antes de ampliar frequência. A hipótese complementa a monetização de conteúdo; não substitui o valor da partida. **F:** carteira comercial, SDK, verificação de transações e teste de receita; nada disso integra a 0.1.18.

## 14 Medição e hipóteses

Salvar relatório local exportável com versão do app, `rulesetVersion`, seed, `sessionId`, `attemptId`, modo, herói humano, rota, preparação, turnos, resultado e motivo de falha das ações. Tempos de planejamento usam relógio monotônico para observação e não alimentam RNG ou regras. Exportação é uma ação do testador, sem nome, conta ou contatos.

Registrar por herói/turno: Centelhas ganhas por fonte e recusadas pelo teto, histórico da passiva, primeira disponibilidade/uso/expiração de U, Ressonância, cartas/ranks jogados, promoções tentadas/válidas, Exílio, dano em Vida/Guarda, defesa e ações falhas. Separar tentativas repetidas e cenários de teste de partidas naturais. Contar turno elegível para a meta de +2 apenas quando o herói está de pé, U apagado e medidor abaixo do limiar no início.

| Hipótese T | Primeiro teste | Resposta esperada antes de ampliar |
|---|---|---|
| Combate é divertido e compreensível | Dez duplas, alternando quem usa Ilsa; observar e convidar a repetir | Compreensão das falhas, contribuição dos dois e interesse espontâneo. Sete de dez pedindo outra é sinal inicial, não taxa final. |
| Fusão tem decisão útil | Comparar movimentos possíveis e escolhidos; testar depois dois PA contra três | Identificar escolha entre efeitos, não só movimento obrigatório. A regra padrão permanece três PA. |
| Brasa percentual melhora a troca entre ranks | Comparar com versão antiga em sessões separadas | Não haver pressão constante para evitar fusão ou repetir só Bronze. |
| Suporte é satisfatório | Promoções inválidas e relato de quem joga Ilsa | Cooperação perceptível sem falhas frequentes não compreendidas. |
| Boss permite clímax | Cadência natural de U/Ressonância; +2 em 20–35% dos heróis-turno elegíveis como referência | Usar os dados para ajustar; as faixas não estão validadas. |
| Escolhas alteram a aventura | Pedir ao jogador um exemplo de consequência | Rota/estado reconhecíveis no encontro e no desfecho. |
| Bot sustenta o solo | Testar humano com cada herói, mesmas seeds | Concluir e entender os turnos sem decisões ilegais ou travamento. |
| Mestre online vale seu custo | Futuro serviço com logs de tokens, latência, retries e continuidade | Custo por aventura/dupla e qualidade observados, incluindo uso gratuito. |
| Duplas retornam | Futuro teste Android em dois aparelhos, 30–50 duplas como exploração | Separar retorno individual, mesma dupla e uso com bot. |

O antigo “D7 +10%” não é critério de corte automático do mestre: definir ganho relativo ou pontos percentuais, unidade de análise e amostra antes de um teste estatístico. O custo de US$ 0,005/episódio é referência histórica da narração curta, não orçamento validado do mestre. Avaliar o custo novo de cenas, memória e validação; não pressupor cache sempre disponível, em especial no assíncrono.

## 15 Entregas e aceite

| Marco | Entrega verificável |
|---|---|
| A | Projeto Android reproduzível, motor puro, catálogo básico e testes de regras |
| B | Combate local completo com mãos, plano, alvos, Ponte, promoção, U, Kael e bot |
| C | Arco com escolhas reais, dupla local, salvamento/retomada e relatório |
| D | APK debug assinado para instalação manual, instruções, checksum e resultado dos testes |
| E piloto 0.2.0 | Dupla remota privada com servidor local, retomada e validação HTTP/Android |
| F futuro | Hospedagem pública, mestre conectado com fallback e custos medidos; negócios |

Aceite do APK: instalar, abrir sem internet, jogar como cada herói, jogar dupla local, terminar as duas rotas, perder/repetir com recuperação, suspender/fechar/retomar sem duplicar efeitos e exportar relatório. O botão de confirmar executa regras reais; não é um estado visual. Testar pelo menos 320/360/414 de largura lógica quando disponível, texto ampliado e retorno do sistema. Relatar o que só foi verificado por teste automatizado, emulador ou aparelho físico.

O APK 0.1 não comprova produto comercial, retenção online nem um mestre generativo. A base instalável existe; consultar README e validações para saber o que foi compilado, instalado e testado. A continuidade 0.1.18 segue o [plano de gameplay e negócio](docs/plano-gameplay-e-negocio-0.1.18.md) e o [contrato de desenvolvimento](INICIO_DESENVOLVIMENTO_ANDROID.md), com dependências, resultados e limitações explicitados.


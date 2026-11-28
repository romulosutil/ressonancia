# Implementação do primeiro APK de Ressonância

19 de outubro de 2026 · Contrato original do APK 0.1 · atualização de continuidade em 23/10/2026

O app Android já existe; o README registra a última entrega e a validação executada. Este contrato preserva os critérios do primeiro APK e orienta sua continuidade, sem reiniciar o projeto. O [GDD 5.0](game_design_document.md) define as regras vigentes. A 0.1.18 entregou o [plano de gameplay e negócio](docs/plano-gameplay-e-negocio-0.1.18.md): equilíbrio, clareza da Ponte/Supremo e recompensa local. A continuidade visual 0.1.19 aplica a direção C escolhida pelo autor. Não precisa reabrir a stack ou recriar o scaffold.

**Autorização deste ciclo:** implementar e entregar novo APK debug com os ajustes B do GDD, perfil local persistente e comprovação de retomada/idempotência. A 0.1.18 preservou artes e molduras enquanto a direção era escolhida. Em 23/10/2026 o autor escolheu **C · Arte até as bordas**, com Bronze/Prata/Ouro mais claros; a continuidade visual 0.1.19 está autorizada, preservando as ilustrações e o motor B.3. Compras, moedas e anúncios continuam T/F, fora do build.

Identificação da continuidade visual: app `0.1.19`, versionCode `20`, regras `5.0-B.3`, conteúdo `0.1.0`, bot `bridge-2`, schema de save `1` com `VictoryProgress` opcional. A 0.1.18 usou code 19 e o mesmo B.3. Preservar leitura de campos antigos e recusa/preservação de aventura com ruleset incompatível. A atualização visual não muda números nem heurística do bot. Metas investigativas continuam Kael 5–7 turnos e primeiro U T4–6; números B ficam no catálogo e GDD. Metadados e verificações executadas ficam no registro de validação da revisão.

**Autorização posterior — 0.1.20:** implementar Impacto do Alvorecer para teste no lugar de Corte Solar (três cópias; deck 12) e aplicar moldura/medalhão/título do refino aprovado às cartas básicas. Esta autorização abre somente essa técnica experimental, prevalecendo sobre a exclusão original de técnicas extras abaixo. Regras `5.0-T.1`, conteúdo `0.2.0`, code 21, bot `bridge-3-impacto`; schema 1. Exigir nova aventura explícita para saves antigos, preservando relatório/perfil. Incluir treinos por rank sem recompensa. [Detalhes](docs/impacto-alvorecer-0.1.20.md). Mercado Pago é opção futura informada pelo autor; cobrança/publicação permanecem fora do ciclo.

**Correção posterior — 0.1.21:** investigar falhas de trânsito e promoções inválidas da Ilsa e corrigir o que for responsabilidade do bot. Política `bridge-4-coordenacao`, code 22; regras T.1/conteúdo 0.2.0/schema 1 mantidos. Saves T.1 compatíveis, sem reescrever planos confirmados nem consultar ações secretas do parceiro. [Investigação, comparação e limites](docs/bot-coordenacao-0.1.21.md) e [validação](entregas/VALIDACAO-APK-0.1.21.md).

**Integração posterior — 0.1.22:** o autor autorizou implementar o candidato de Elo, validar integração/retomada e entregar APK. Bot `bridge-5-elo-publico`, code 23, mesmas regras T.1/conteúdo 0.2.0/schema 1. Campo opcional de política no plano é metadado; recuperação não replaneja decisões confirmadas. [Implementação e comparação](docs/bot-elo-publico-0.1.22.md) e [validação](entregas/VALIDACAO-APK-0.1.22.md).

**Integração posterior — 0.1.23:** o autor autorizou implementar o candidato das 24 promoções restantes, validar integração/retomada e entregar APK. Bot `bridge-6-elo-antecipado`, code 24, mesmas regras T.1/conteúdo 0.2.0/schema 1. Usa informação pública e estado próprio de Ilsa; planos confirmados mantêm comandos/versão anteriores. [Implementação e comparação](docs/bot-elo-antecipado-0.1.23.md) e [validação](entregas/VALIDACAO-APK-0.1.23.md).

**Integração posterior — 0.1.24:** o autor autorizou implementar `SPARK_EARLY`, validar integração/retomada e entregar APK. Bot `bridge-7-elo-janela`, code 25, mesmas regras T.1/conteúdo 0.2.0/schema 1. A janela de U considera a capacidade própria de Centelha; alvos extras por posições públicas só antes de qualquer ação paga de Rhen, preservando alvos anteriores. Planos confirmados não são replanejados e o plano secreto não é consultado. [Implementação e comparação](docs/bot-elo-janela-0.1.24.md) e [validação](entregas/VALIDACAO-APK-0.1.24.md).

## 1 Leitura e prioridade

**Correção autorizada — 0.2.2, 25/10/2026:** após jogar coop em celulares separados, o autor relatou queda e feedback de sincronização punitivo. Tornar espera/reconexão amigáveis e corrigir a retomada de confirmações de leitura e comandos recusados por revisão antiga na mesma etapa. App `0.2.2`, code 28; servidor 0.2.1/protocolo 2 compatíveis, regras/conteúdo e saves mantidos. Preservar identidade da sala e efeitos únicos. [Evidência e comportamento](docs/sincronizacao-amigavel-0.2.2.md).

**Correção autorizada — 0.2.1, 24/10/2026:** o autor confirmou conexão entre dois celulares, mas rejeitou a tela de listas por impedir um teste compreensível de gameplay. Corrigir troca do endereço sem apagar a conexão e usar a mesma arena, mão em leque, controles de cartas/alvos e reprodução confirmada do jogo offline. Preservar credencial, código/sala, comandos pendentes, IDs/donos, regras e arquivos offline. App `0.2.1`, code 27; protocolo remoto 2 para assistência e reprodução filtradas; regras `5.0-T.1`, conteúdo `0.2.0` e save offline schema 1. Atualizar os dois APKs e o servidor em conjunto, conservando os dados das salas. Não tratar o primeiro relato de conexão como validação humana de gameplay.

**Autorização de continuidade — 0.2.0, 23/10/2026:** o autor pediu começar o multiplayer remoto e escolheu preparar primeiro o teste local. A exclusão original de multiplayer/servidor abaixo passa a ser histórica para esse recorte: implementar salas privadas de duas pessoas, servidor Kotlin/JVM autoritativo reutilizando `:core`, cliente Android, sigilo de mãos/planos, IDs opacos, reconexão com credencial e comandos idempotentes. Preservar solo/dupla offline e seus arquivos. Sem conta, cobrança, IA, publicação ou hospedagem externa neste ciclo. App `0.2.0`, code 26; regras `5.0-T.1`, conteúdo `0.2.0`, save offline schema 1, protocolo remoto 1 e bot offline `bridge-7-elo-janela`. [Contrato e teste local](docs/multiplayer-remoto-0.2.0.md).

1. [AGENTS.md](AGENTS.md) e as instruções locais nele referenciadas.
2. [README](README.md), [GDD vigente](game_design_document.md) e este contrato.
3. [Direção de arte](direcao_de_arte.md) e [textos](guia_de_textos_do_jogo.md), para a apresentação.
4. [Parecer](analises/05-revisao-design-e-negocio.md), apenas para entender riscos e medições.

Não combinar regras do v3/v4 com o GDD atual. A análise e as evidências anteriores descrevem outra passiva e outra regra de Carga; não são resultados do APK. O GDD prevalece sobre mockups antigos. Usar B como base implementável; T é hipótese, não obrigação de criar variantes no primeiro build; F está fora da tarefa.

## 2 Resultado esperado

Entregar um APK **debug assinado**, que abre e joga sem conexão, sem computador servindo conteúdo e sem chave de API. Deve incluir solo com bot controlando qualquer um dos heróis e dupla no mesmo aparelho com passagem de turno protegida por uma tela intermediária.

O arco deve funcionar do início ao fim: escolha da rota → encontro correspondente → escolha da fogueira → Kael → desfecho coerente. As consequências e o combate são reais. No primeiro APK o mestre usa cenas preparadas, identificado dessa forma; a interface de integração com um mestre de IA fica isolada, sem chamar serviço externo.

Não implementar nesta tarefa: multiplayer remoto, servidor, conta, cobrança, login social, Play Console, assinatura, técnicas extras, anúncios ou download de conteúdo ao abrir. Não criar site como entrega substituta. Não depender de Expo Go, Metro ou um runtime de desenvolvimento no telefone.

## 3 Base técnica para iniciar

**Escolha B desta preparação:** Kotlin com Jetpack Compose e Gradle Wrapper, num app Android nativo. Motivos: entrega direta de APK, interface em retrato, ciclo de vida/salvamento nativos e motor Kotlin puro testável. A escolha é de implementação, não resultado de uma comparação de desempenho entre stacks.

Criar o projeto em `android/`, com aplicação `br.com.ressonancia.prototype` e nome de teste “Ressonância”. Usar `minSdk 26` como suporte inicial, ajustável se um aparelho de teste exigir outra faixa; não afirmar compatibilidade inferior sem testar. Selecionar versões estáveis e compatíveis de JDK, Android Gradle Plugin, Gradle, Kotlin e Compose na documentação oficial ao criar o projeto, registrando-as no catálogo de versões. Não usar versões dinâmicas `+`.

Use um módulo Kotlin/JVM `:core` sem importações Android e um módulo `:app` Android. O core contém regras, conteúdo, estado, RNG, cenas, bot e eventos. Compose apenas renderiza e envia comandos. `ViewModel` expõe estado imutável e recebe ações; prévia, bot e jogo chamam o mesmo motor. Injeção simples por construtores é suficiente. Evitar um framework de injeção e camadas adicionais sem necessidade observada.

Estrutura inicial sugerida:

```text
android/
  gradlew
  gradlew.bat
  gradle/wrapper/
  gradle/libs.versions.toml
  settings.gradle.kts
  core/src/main/kotlin/.../
    model/ rules/ content/ adventure/ bot/ replay/
  core/src/test/kotlin/.../
  app/src/main/.../
    ui/ persistence/ export/
  app/src/androidTest/.../
entregas/
  ressonancia-0.1-debug.apk
  ressonancia-0.1-debug.apk.sha256
  LEIA-ME-INSTALACAO.md
  VALIDACAO-APK-0.1.md
```

Essa foi a estrutura proposta antes da implementação; reutilizar os módulos, ferramentas e scripts existentes. APK e relatório de uma nova revisão só devem ser anunciados como existentes após a execução correspondente.

Referências oficiais: [build por linha de comando e APK debug](https://developer.android.com/build/building-cmdline), [arquitetura do Compose](https://developer.android.com/develop/ui/compose/architecture). O projeto deve conter o Wrapper completo, inclusive seu JAR; não fornecer um script que dependa de Gradle global como se fosse Wrapper.

### 3.1 Ambiente desta preparação

Registro histórico da preparação de 19/10/2026: Node, npm e .NET apareceram no PATH; Java, adb, Gradle, Flutter e Dart não foram encontrados pelo comando de descoberta. Isso não descreve o ambiente atual. Builds e testes posteriores constam no README e nas validações de entrega; usar os caminhos e comandos já verificados antes de procurar ou instalar ferramentas novamente.

Ao iniciar: procurar JDK/Android SDK e instalações existentes sem mostrar segredos ou arquivos de credenciais; conferir conectividade e espaço; reutilizar ferramentas compatíveis. Resolver requisitos de compilação disponíveis no ambiente antes de tentar produzir o APK. Instalação ou download que esbarre em restrição deve seguir as permissões do ambiente. Não presumir que uma licença de SDK foi aceita. Se faltar algo que só o usuário possa fornecer, especificar exatamente o requisito e concluir as partes independentes, sem alegar que gerou APK.

## 4 Contratos do motor

Modelar IDs imutáveis de carta física, habilidade, herói, inimigo, cena, aventura, tentativa, comando e resultado. Separar carta física de pilha visível e de rank. O dono da carta física não muda na Ponte. Manter ranks, Inspirada, Em trânsito e membros físicos na pilha.

O estado inclui: `rulesetVersion`, `contentVersion`, seed, estado interno do RNG, contador de turno, fase, intenções já reveladas com valores/alvos congelados, última intenção normal de Kael, Carga e mitigação do Especial anunciado, Vida/Guarda/efeitos, mãos/monte/descarte/Exílio, medidores e histórico de Centelhas, teto já usado no turno, U e prazo, Iniciativa, planos, pings, descarte livre, fatos da aventura e IDs já confirmados.

Usar RNG determinístico e versionado, com estado serializável e testes de sequência. Um único serviço de RNG do core atende embaralhamento e intenções. Prévia, UI e bot não consomem o RNG real. Não usar o relógio para escolhas mecânicas. Sorteio de nova seed só ocorre ao iniciar uma nova aventura ou explicitamente numa ferramenta de teste; repetir a luta segue a regra do GDD.

Recomendação de interface, sem exigir estas assinaturas literais:

```text
GameEngine.validate(state, command) -> Validation
GameEngine.preview(state, ownPlan, publicPartnerState) -> Preview
GameEngine.resolveTurn(state, planRhen, planIlsa) -> TurnResult(nextState, events)
BotPlanner.plan(ownState, publicPartnerState, intentions, pings) -> Plan
AdventureDirector.propose(confirmedAdventure) -> SceneProposal
SceneValidator.validate(proposal, catalogue, adventure) -> ValidatedScene
AdventureEngine.commitChoice(adventure, choiceCommand) -> AdventureResult
SaveRepository.load/save(snapshot)
ReportExporter.export(report)
```

`preview` não promete resultado do plano secreto alheio. Resultados devem produzir eventos tipados com motivos de falha; não depender de analisar strings do texto exibido. Todos os parâmetros B de balanceamento ficam num `Ruleset`/catálogo central, sem números repetidos nos componentes visuais. As variantes futuras não exigem tela de configurações no primeiro APK.

Representar percentuais com inteiros, em pontos percentuais ou basis points, e arredondamento inteiro explícito conforme o GDD, evitando que imprecisão de ponto flutuante transforme um resultado matematicamente inteiro em um ponto a menos. Os IDs/nomes dos enums internos podem usar inglês; o texto exibido fica em português.

Salvar snapshot local com versão de schema, por escrita atômica em arquivo temporário seguido de substituição; incluir os últimos eventos de resultado e um identificador de commit. Não pedir permissão ampla de armazenamento. Uma implementação por arquivo privado com serialização é suficiente no APK; banco de dados não é requisito.

### 4.1 Continuidade e confirmação única

Antes da animação do turno, calcular o resultado e persistir atomicamente estado seguinte, log e `resultId`. Só então mostrar animações. Se o processo morrer durante a animação, retomar o estado já confirmado e o último resultado, sem resolver novamente. Falha ao salvar deve manter o estado anterior e permitir nova tentativa sem duplicação.

Salvar o rascunho de planejamento, confirmações, passagem do aparelho e votos narrativos. Ao retomar um turno com ambos os planos confirmados e sem resultado salvo, resolver uma vez; com resultado salvo, apenas exibir. Em dupla local, restaurar a tela de proteção antes de expor a próxima mão. Não reabrir o plano confirmado do outro.

Ao confirmar rota, fogueira ou vitória, persistir o fato e seu ID junto com o próximo estado; um toque duplicado ou retorno do sistema não cura nem avança duas vezes. Conteúdo/ruleset incompatível com um save deve gerar aviso e opção explícita de nova aventura; não apagar silenciosamente o arquivo. Relatório continua exportável quando possível.

**0.1.18 — perfil:** manter conquistas e histórico independentes do reinício da aventura. Vitórias naturais concedem os seis registros definidos no GDD; cenários de referência não concedem. Aplicar por `combatId:attemptId`, gravando `VictoryProgress` no mesmo snapshot/commit do resultado antes da reprodução. Cobrir morte do processo antes/depois do commit, repetição de toque, nova aventura, derrota/repetição e ausência de perfil antigo. Não atribuir progresso retroativo sem dado verificável nem apagar perfil quando o save de aventura tiver ruleset incompatível.

## 5 Interface e assets

Telas mínimas: início com novo/continuar, escolha de modo/herói, cena e escolha, passagem do aparelho, combate, carta ampliada com verbo/alvo, revisão do plano, resultado de turno, fogueira, vitória/derrota, configurações simples e relatório de teste.

Combat HUD e mãos devem reagir ao estado do motor. Há três ações e um movimento grátis, além do descarte de fim; U não ocupa posição na mão. Selecionar origem, ação e alvo por toque é obrigatório; arrasto é opcional. Ponte precisa realmente transferir e fundir, Elo precisa realmente promover o alvo físico e confirmação precisa executar a resolução intercalada.

No solo, gerar o plano do bot após os pings/intenções públicos do humano estarem definidos para o turno, sem entregar seu plano secreto ao bot. Caído não recebe ações; se o humano cair, o fluxo ainda permite que o bot conclua ou que a pessoa reinicie. Em dupla local, herói Caído é pulado com explicação.

Prioridade visual: [tela com textos v5](conceito%20visual/combate/tela-combate-textos-v5.png), [carta aberta v5](conceito%20visual/combate/tela-carta-textos-v5.png), depois a composição imersiva v4. A mão em leque foi aprovada. Não reconstruir a antiga grade em duas linhas, nem trocar por quatro cartas.

Assets existentes relevantes:

| Arquivo relativo ao repositório | Uso |
|---|---|
| `conceito visual/combate/kael-imersivo-v2.png` | Fundo de combate com Kael; manter indicadores como componentes reais. |
| `conceito visual/Two_heroes_standing_at_tavern_2K_20261019160844.jpg` | Referência dos heróis/taverna; pode compor abertura se a leitura ficar preservada. |
| `conceito visual/cards/cartas-conceito-v1.png` | Referência de composição, não um atlas limpo garantido. |
| `conceito visual/cards/pulso-astral-arte-v1.png` | Expansão futura, não incluir no baralho. |

Inspecionar as imagens antes de incorporá-las. Não usar um screenshot inteiro com textos/valores antigos como tela jogável. Se uma carta não tiver ilustração isolada adequada, usar tratamento provisório consistente e símbolo legível, registrando o asset pendente. Não gerar dezenas de novas imagens antes de o jogo funcionar. Nomes, efeitos e números devem ser texto da UI. Empacotar recursos locais no APK.

Validar 320, 360 e 414 de largura lógica quando possível, texto ampliado, navegação de volta, plano cheio, mão menor/maior que seis e leitura depois de confirmar. Estados de parceiro podem mostrar Inspirada/Em trânsito para seleção legal, conforme GDD atual. Informar “Aventura de teste com cenas preparadas” sem linguagem enganosa sobre IA online.

## 6 Ordem de implementação

1. Auditar ambiente, criar projeto/Wrapper e obter um app mínimo compilável com testes do core. Registrar versões e comandos reais.
2. Implementar tipos, catálogo, RNG, compra/fusão e plano com alvos físicos; depois dano/status, inimigos, Carga, Centelhas/U e fim de combate.
3. Fechar casos de referência do motor e prévia. Implementar bot usando a mesma resolução. Não construir outra lógica de dano na interface.
4. Construir combate tocável com mãos, verbo/alvo, confirmação, resolução e resumo. Acrescentar passagem do aparelho e cenário de testes do Supremo.
5. Ligar o arco preparado, consequências, recuperação, salvamento e exportação. Todo botão visível precisa funcionar ou ser removido da entrega inicial.
6. Executar testes adequados, compilar o APK debug, testar em emulador/aparelho disponível e entregar o pacote manual com limitações descritas.

Manter o objetivo completo até a entrega do APK; não encerrar apenas após scaffold, documentação, mockup ou build sem combate. Se um bloqueio externo real impedir compilação/instalação, entregar o código verificável e informar o bloqueio com precisão, sem transformar previsão em resultado.

Se as regras estiverem corretas mas os testes de partida mostrarem que uma rota ou herói não consegue concluir de forma razoável, fazer um ajuste pequeno nos parâmetros B, registrar a evidência e atualizar catálogo/GDD em conjunto. Não tratar número provisório como imutável, nem contornar dificuldade com bônus escondido ou mudança de Vida no meio da luta. Preservar as direções D e separar os resultados de cada `rulesetVersion`.

## 7 Casos mínimos de verificação

Estes testes protegem regras com risco real. O agente deve criar fixtures de estado explícitas, sem depender de vencer uma partida aleatória inteira para verificar cada caso.

| Caso | Resultado esperado |
|---|---|
| Compra funde e ainda falta posição | Fundir, dar zero Centelha e continuar comprando uma carta por vez. |
| Monte/descarte esgotados | Mão pode ficar menor que seis; nunca criar cópias. |
| Cascata de um movimento | Mais de uma fusão concede só uma Centelha ao dono. |
| Ponte fundida | Donos físicos preservados, uma Centelha por pessoa dentro do teto, pilha bloqueada até o fim. |
| Origem fundida e depois jogada | Ação segue o ID físico; segundo uso da pilha ausente falha com custo. |
| Âncora desaparecida | Movimento usa o fim da mão, depois verifica fusões. |
| Elo com alvo que saiu | Gastar carta/ação, registrar promoção inválida e não substituir alvo. |
| Elo Ouro | Promover só os alvos válidos e exilar a pilha inteira; remoção futura de Inspirada não gera Centelha. |
| Brasa no teto | Sem outros bônus, Corte causa 13/20/33 com +30%; Sol Absoluto continua 60 no B.3. Ganho recusado pelo teto não aumenta a passiva. |
| Remoção de Guarda | Corte Ouro e Sol Absoluto removem antes do dano. |
| Defesa e absorção | Golpe 18 com redução de 35% vira 11; Guarda 8 deixa perder 3 de Vida. |
| Reações | Guarda total ainda permite reação a golpe positivo; reação não causa outra reação. |
| Resistência | Controle aplicado em T protege até fim de T+2; nova aplicação comum só em T+3. |
| Kael entra em Fase 2 | Intenção anunciada conserva números; a próxima usa a fase nova. |
| Papéis dos Eco-Lobos | Dupla começa com primeiro maior Vida e segundo menor Vida; papel é salvo e persiste após morte do companheiro; lobo único começa maior Vida; alvo anunciado não muda por variação posterior de Vida e respeita Provocar/queda. |
| Carga reduzida após anúncio | Juízo 18/8 com dois pontos removidos continua anunciado e causa 10/4 sem outra redução; Carga zera ao executar. |
| Redução combinada do Especial | Mitigação 40% + Postura 35% encontra teto de 60%, não multiplica duas reduções. |
| U e Calmaria | Medidor seis; primeiro U natural possível em T4; ganho no início após verificação não acende U no mesmo turno; uso bloqueia ganhos pelo restante do turno; expirar após dois turnos retorna a três. |
| Ressonância | Só dispara após segundo U; efeito fixo e controle ignorando Resistência, com regra de alvo do GDD. |
| Derrota | Repetir inicia nova tentativa com Vida cheia, mesma seed e escolhas preservadas. |
| Determinismo | Mesmo snapshot, RNG, versão e comandos produzem mesmo estado e eventos. |
| Idempotência | Duplo confirmar e retomada depois do commit não duplicam dano, cura, bônus ou transição. |
| Bot | Plano sem leitura secreta, escolhas repetíveis, custos/limites respeitados e saída legal quando não há ataque. |
| Aventura | Rotas produzem formações diferentes; fogueiras mudam Vida/bônus; desfecho recorda fatos salvos. |

Também verificar o caminho completo do app e suspender/encerrar o processo durante planejamento, passagem do aparelho, cena e animação. Roteiros com U pronto são ferramentas de teste identificadas, não parte da campanha natural nem das métricas de cadência.

Para a 0.1.18, incluir recompensas recebidas uma única vez, medalhas distintas por rota, conquista de Ressonância natural, bestiário após vitória de Kael, conservação do perfil ao iniciar nova aventura e exclusão dos cenários de referência. Comparar o balanceamento por seeds/rotas/modos identificados, mantendo bots como simulação e teste humano como evidência separada. Uma simulação não comprova diversão ou compreensão da recompensa.

## 8 Compilação e entrega

Na pasta `android`, o fluxo planejado é `gradlew.bat :core:test :app:assembleDebug :app:lintDebug`; adaptar nomes às tasks realmente criadas e registrar o comando executado. Executar testes instrumentados quando existir dispositivo/emulador. Uma compilação bem-sucedida não prova instalação ou funcionamento em telefone físico.

Copiar o APK gerado para o arquivo versionado da revisão (`entregas/ressonancia-0.1.19-debug.apk` nesta continuidade visual), calcular SHA-256 e registrar tamanho, `versionName`, `versionCode`, pacote e versão de regras. Não distribuir apenas AAB. Manter applicationId e chave debug entre builds locais para permitir atualização; uma assinatura diferente pode exigir desinstalação e perder o save. Não versionar nem compartilhar chave privada. Explicar essa consequência se acontecer.

`LEIA-ME-INSTALACAO.md` deve conter: Android mínimo, como transferir o arquivo, permitir instalação para o aplicativo que abriu o APK quando o sistema pedir, instalar/atualizar, abrir e desativar novamente essa permissão se desejado. A alternativa via USB é `adb install -r caminho-do-apk`, somente com aparelho autorizado; não afirmar que foi usado se não houve aparelho. Explicar que a build de teste é assinada em debug e não uma publicação na Play.

O registro versionado da revisão (`VALIDACAO-APK-0.1.19.md` nesta continuidade) deve registrar o que passou, o que falhou, o que não foi executado, ambiente/dispositivo, rotas e modos testados, limitações de arte e como exportar relatório. Não listar um teste como aprovado porque apenas foi escrito. Na resposta final, fornecer links absolutos para APK e instruções.

## 9 Prompt de continuidade

> Continue o app Android existente do Projeto Ressonância nesta pasta. Leia AGENTS.md, README.md, game_design_document.md, INICIO_DESENVOLVIMENTO_ANDROID.md, docs/impacto-alvorecer-0.1.20.md e a validação da última revisão. Use GDD 5.0, base B.3 e experimento autorizado 5.0-T.1 / conteúdo 0.2.0. Impacto substitui as três cópias de Corte Solar; deck 12 e trocas por função. Preserve moldura pintada aprovada, medalhão único de função, metal por rank, título horizontal centralizado, ranks acessíveis, motor puro, IDs/donos físicos, RNG, perfil idempotente e exportação. Bot bridge-3-impacto usa o executor do motor em cópia. Treinos por rank não concedem progresso. Saves antigos permanecem exportáveis e exigem nova aventura explícita; não converter no meio da luta. Reutilize ferramentas/scripts locais e entregue APK debug assinado com verificações precisas. Dupla ainda é no mesmo aparelho. Mercado Pago é candidato futuro do autor; não incluir cobrança, loja, anúncios, IA online ou rede sem autorização específica. Não chamar simulação ou teste automatizado de partida humana em aparelho.

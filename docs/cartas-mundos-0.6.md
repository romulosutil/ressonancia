# Cartas e mundos 0.6: Voltéria, golpes de anime e Super Narrador

30/10/2026 · Documento de design criativo da etapa de cartas · Complementa o [GDD 5.0](../game_design_document.md) §2, §5, §8, §13, o [modelo de negócio 0.3](modelo-negocio-0.3.md), a [jornada 0.3.0](jornada-0.3.0.md) e o [guia do Google Flow](guia-assets-google-flow.md).

Marcas: **D** direção definida pelo autor · **B** regra padrão proposta, sem validação de balanceamento · **T** hipótese a testar · **F** futuro fora do próximo APK. **Nada aqui foi implementado, simulado, compilado ou jogado.** Os números são B, propostos para a primeira simulação de paridade (§7.1). Este documento não muda o GDD: as regras novas passam a valer só quando o autor aprovar e o GDD registrar.

Fontes de regra usadas: fórmula de dano (GDD §8.1: `bruto = floor((base + min(15, fixos)) × (1 + min(1, %)))`, redução até 60%), Carga e mitigação (§9.2), Ponte e Em trânsito (§6.5), promoção e Inspirada (§6.6), deck de 12 com 3 habilidades × 3 cópias + 3 Pontes (jornada §3) e os campos de `CardRankSpec` em `android/core/.../content/RulesetCatalogue.kt`. Este documento não altera nada em `android/`.

---

## 1 Tese

**D (autor):** vendemos **cartas** e o **Super Narrador**. A graça é **Rhen e Ilsa, um ferreiro e uma estudiosa medievais, caídos num mundo futurista**, e depois em outros mundos. Eles ganham cartas novas em cada mundo, e cada mundo traz personagens nativos.

**Peixes fora d'água, em três camadas:**

| Camada | Como a premissa aparece | Exemplo em Voltéria |
|---|---|---|
| Cartas | A técnica do herói se reinventa com o material do mundo novo, sem perder a identidade (brasa de Rhen, fios e gelo de Ilsa). O arquétipo de anime dá o gesto. | Rhen trata a espada como cano de um canhão de forja. Ilsa lê a rede elétrica da cidade como se fossem fios do Elo. |
| Arte | O herói permanece fiel à folha de modelo (rosto, cabelo, avental, trança, losango). O mundo muda a luz e os acessórios. A brasa laranja de Rhen é a **única luz quente** numa cidade de neon frio. | Óculos de solda na testa, avental com faixa refletiva, fios dourados virando linhas holográficas. |
| Narrativa | Comédia de estranhamento e respeito mútuo com os nativos. Ferreiro conhece engenheira, estudiosa conhece hacker. | Rhen: "Essa carroça anda sem cavalo e ninguém acha estranho?" Ilsa: "Os fios desta cidade ressoam como o Elo. Só que mentem mais." Maia: "Você forja aço no braço? Eu terceirizo pros corvos." |

**Gancho de mundo (B):** o Sino do Alvorecer rachou e suas Lascas guardam **memórias de mundos**. Uma Lasca grande abre uma Fenda. Do outro lado está Voltéria, uma cidade que usa Lascas refinadas como bateria e não sabe o que está queimando. Assim, os Ecos de Solvarra podem reaparecer como hologramas, e o mesmo motor de inimigos serve aos dois mundos (§2.2).

**O que se vende (D quanto ao tipo, T quanto ao preço):**

| Oferta | Forma | Marca |
|---|---|---|
| Carta avulsa (3 cópias) | Compra direta e **determinística**, a preço uniforme de 40 Diamantes. Mostra efeito por rank, dono, `alternativeTo` e "Troca: ganha X, perde Y". | B (preço já B no 0.3); venda com dinheiro, F |
| Pacote temático | Lista fechada e visível de cartas + variante visual, em reais. O preço desconta o que a pessoa já tem. | T/F |
| Mundo | Atos, inimigos, regra local, Provas, cenários, música, 1 golpe combinado. Compra direta em reais. | D (tipo) · F (venda) |
| Personagem | Herói novo com Vida, passiva, Supremo, 3 cartas-base e retrato. Compra direta em reais. | D (tipo) · F (venda) |
| Super Narrador | Assinatura do anfitrião: o mestre de IA varia encontros, modificadores, cenas e falas **escolhendo do catálogo** (§5). | T/F |

**O que não se vende (modelo 0.3 §1.4, mantido integralmente):** força (dano, Vida, Guarda, Centelha, nível, bênção, Elo), cartas estritamente melhores, espaço extra de deck, ação ou posição, energia ou espera, reviver ou continuar, rerrolar bênção, **caixa de sorteio ou qualquer aleatoriedade paga**, passe com FOMO e oferta falsa. A aleatoriedade do Super Narrador é de **conteúdo jogado**, nunca de conteúdo comprado: quem paga sabe exatamente o que recebe (§5.4).

**Regra de design de cada carta nova (D da jornada, aplicada aqui):** é uma **alternativa** a uma carta da mesma função (Ataque por Ataque, Defesa por Defesa, Suporte por Suporte), declara `alternativeTo` e a troca, prepara algo para o parceiro e usa o mesmo caminho de dano do motor, da prévia e do bot. Espetáculo não substitui equilíbrio (GDD §13).

---

## 2 Mundos

### 2.1 Solvarra (D, vigente)

Fantasia medieval sombria e quente: o Sino rachado, os Ecos de cinza, a Ordem do Elo, Kael. Paleta âmbar, brasa e marfim. A jornada de 5 atos, as Provas e as bênçãos da 0.5.0 continuam sendo o mundo gratuito e completo. Nada deste documento retira conteúdo dele.

### 2.2 Voltéria, a cidade que queima memórias (B; primeiro mundo pago, F para venda)

> **Atualizado em 30/10/2026 ([eras-e-economia-0.6.md](eras-e-economia-0.6.md) §3):** Voltéria não é outro mundo, é **um futuro de Solvarra** na mesma linha do tempo. Os locais se repetem entre eras com uma âncora visual, e as escolhas do Presente ecoam aqui.

**Tom:** neon noturno, vertical e úmido. Viadutos, trens magnéticos, mercados suspensos e drones. A cidade é eficiente e fria. A sua IA de gestão, a Aurora, repete o "dia perfeito" da cidade para sempre. Os heróis chegam como estrangeiros barulhentos e calorosos. O conflito é "lembrar contra repetir": Rhen e Ilsa conhecem o Sino e reconhecem na Aurora um Eco gigante.

**Paleta (B, a aprovar com conta-gotas na primeira prancha):** índigo noturno `#1B1F3B`, neon ciano `#3FD6E0`, neon magenta `#D9479A`, cromo `#9AA6B2`, asfalto molhado `#2E3440`. Brasa `#F28A38` e Luz do Elo `#FFD879` ficam reservadas aos heróis de Solvarra. A cor quente na tela indica Rhen e Ilsa. As cores de função e de rank (direção de arte §5.3) não mudam. Os letreiros são formas luminosas sem texto.

**Regra local, Sobrecarga (B; W-1 em §4.4):**

- A cidade tem um medidor público **Rede**, de 0 a 3, no topo da arena, com ícone de raio. Ele não se confunde com a Carga, que é um anel no inimigo. Começa em 0 e sobe +1 no fim de cada turno, no passo 7, antes da Carga dos chefes.
- No turno que **começa com Rede 3** há **Sobrecarga**. Nesse turno, a primeira carta de Ataque de cada herói recebe **+25%** na etapa de bônus percentuais ofensivos, dentro do teto de 100%. Toda Guarda que os heróis ganham perde um terço, arredondando para baixo, e isso inclui cartas, passivas e Supremos. No fim do turno, a Rede volta a 0.
- Sem Fenda ou modificador, a Sobrecarga cai nos turnos 4, 8 e 12. Uma luta comum de 3–5 turnos tem uma; a chefe de 6–8 tem uma ou duas.
- **O que deforma:** favorece rajadas e golpes únicos grandes num turno previsível e pune o plano "só Guarda" nesse turno. Nenhuma carta deixa de funcionar, e nenhuma carta lê a Rede: os heróis e as técnicas continuam válidos em qualquer mundo (GDD §13, D).
- Variantes de catálogo que o Narrador ou a seed podem escolher por ato (§5): `rede_padrao` (limiar 3), `rede_instavel` (limiar 2, +15% em vez de +25%) e `rede_apagao` (sem Sobrecarga no ato).

**Inimigos-base (B): perfis numéricos compartilhados com Solvarra.** Cada inimigo de Voltéria **reusa o perfil numérico** de um inimigo já calibrado, com outra pele e uma única torção. A calibração da jornada (`jornada-0.3.0-calibracao.md`) continua válida e a simulação só mede a torção.

| Inimigo | Perfil numérico reusado | Torção local | Leitura |
|---|---|---|---|
| Drone de Varredura | Eco-Lobo (35; Mordida 8, 8, depois "Sincronizar" com +3 permanentes; papéis maior/menor Vida) | Nenhuma | Enxame: dois ou três por luta |
| Segurança Cromado | Sentinela de Lasca (45; Guarda 10, Golpe 8, Golpe 8) | Em Sobrecarga, sua intenção de Guarda ganha +5 (a Rede também o alimenta) | Muro que pede quebra de Guarda |
| Executor Cromo (elite, ato 4) | Sentinela Ancestral (números de elite e Carga do catálogo J.1) | Nenhuma | Elite com Especial |
| Eco Holográfico (raro, só pelo Narrador) | Eco-Lobo com os números do nível do ato | Nenhuma | Memória de Solvarra reproduzida pela Rede (§5.3) |

**Chefe: Aurora Perpétua, a Mente da Rede (B).** Uma coroa de anéis de luz em volta de uma Lasca enorme, com um rosto sereno feito de painéis. Usa os **números do Kael J.1**: 640 de Vida, Fase 2 em 320, a mesma tabela 1d6 sem repetir, Carga 3 → Especial e Fúria a partir do turno 10. As intenções mudam só de nome e animação: Lâmina de Dados (Lâmina Cinzenta), Varredura de Feixe (Varredura), Firewall (Muralha), Pulso de Fuligem (Brasa Fria, que aplica Fuligem: a fumaça da cidade tira o movimento grátis), Reinicialização (Carga Dobrada) e Especial **Dia Perfeito** (Juízo). **Torção da Fase 2:** a Rede passa a subir +2 por turno, então a Sobrecarga vem a cada dois turnos, para os dois lados da escolha.

**Cinco atos (esboço B, mesmo motor de jornada 3–6 atos e mesmos tipos de nó de Solvarra):**

| Ato | Cena | Opções (consequência mostrada antes) |
|---|---|---|
| 1 | **Chegada pela Fenda**: estação de trem magnético; Rhen ataca uma catraca. | **Defender o Mercado Suspenso**: 2 Drones · **Seguir o sinal da Lasca**: Segurança + Drone; a Aurora começa com −1 de Carga |
| 2 | **Avenida de Neon** | **Escoltar o bonde**: 3 Drones, +Diamantes de caravana · **Prova do Circuito** (túnel de manutenção): Rhen solda um contato (brasa) e Ilsa redireciona um fio (Elo). Ligar um contato curto-circuita o fio vizinho, então a ordem importa, como no Pântano. O sucesso empresta uma carta |
| 3 | **Oficina de Maia** (acampamento) | Descansar · **Calibrar a Ponte** (cura parcial e bônus de Ponte) · **Mercado Cinza** (cura parcial e loja). Teo e Maia aparecem como personagens da história, gratuitos na narrativa (§3.2) |
| 4 | **Torre de Transmissão** | **Enfrentar o Executor Cromo** (elite + Drone): empréstimo + Diamantes de elite · **Prova das Antenas** (anéis em engrenagem, como os Selos): alinhou, passa e a Aurora começa com −1 de Carga; falhou, o Executor desperta |
| 5 | **Coração da Rede** | Aurora Perpétua; a abertura depende das escolhas |

Os níveis, a Vida por ato, os Diamantes e o deck antes de cada luta seguem a jornada J.1 sem mudança.

### 2.3 Vale dos Mil Degraus (esboço F)

Mundo de artes marciais e espíritos: escadarias de pedra que sobem por montanhas de bambu e névoa, lanternas que guardam espíritos do vento e um torneio em que os oponentes são lembranças de mestres. Paleta de jade, papel e laca vermelha. **Regra local, Kata:** jogar duas cartas do mesmo tipo em ações seguidas dá +3 fixos à segunda, ritmo que favorece mãos fundidas e planejadas. Inimigos: espíritos de lanterna (perfil Eco-Lobo) e guardiões de pedra (perfil Sentinela). Chefe: o Mestre Sem Rosto (perfil Kael). Variantes: Rhen com faixa de treino sobre o avental e a brasa desenhando o kata na lâmina; Ilsa com fitas de seda luminosa no lugar dos fios. Possível herói nativo: uma monja que usa Postura como ataque.

### 2.4 Rabiscópolis (esboço F)

Mundo de desenho animado clássico: nanquim, cor chapada, física de borracha e cenários pintados que podem ser apagados. Paleta de cores primárias suaves sobre papel creme. **Regra local, Ricochete:** o dano excedente (overkill) num inimigo que cai salta pela metade, arredondando para baixo, para o próximo inimigo vivo à direita, como nas gags. Inimigos: bigornas com perninhas, que provocam Rhen a reclamar do trabalho malfeito, e borrões de tinta. Chefe: o Apagador, uma borracha gigante que apaga um pedaço do cenário por Fase. Variantes: Rhen com contorno grosso de desenho e uma espada que entorta e volta; Ilsa desenhando os fios como linhas de tinta no ar e o gelo como cubos de gelo de desenho. **Cuidado de PI:** o estilo é o genérico das décadas de 1930–60, sem personagem, chapéu, luva ou silhueta reconhecível de estúdio (§7.3).

---

## 3 Personagens

### 3.1 Rhen e Ilsa em cada mundo (variante visual + técnicas do mundo)

**B:** a variante "Herói · Mundo" é uma **variante visual** (GDD §13) do mesmo `HeroId`, com a mesma Vida, passiva e Supremo. As cartas do mundo são **técnicas** separadas, que valem em qualquer mundo. A variante respeita a lista "Nunca mudar" das folhas de modelo (guia do Flow §2.2–2.3). Por exemplo, o fogo de Rhen fica **só na lâmina**, então toda técnica de esfera ou raio dele sai da espada.

| Variante | Brasa ou gelo traduzidos | Figurino (adiciona, nunca substitui a ficha) |
|---|---|---|
| Rhen · Solvarra | Brasa laranja com núcleo amarelo na lâmina | Ficha atual |
| **Rhen · Voltéria** | "Plasma de forja": continua laranja; só a Fornalha Azul a deixa azul-branca no pico | Óculos de solda levantados na testa, faixa refletiva laranja no avental, luvas de soldador, fita de borracha no cabo da espada com um filete de cobre que brilha |
| Rhen · Mil Degraus | A brasa traça o kata no ar a partir da lâmina | Faixa de treino vinho amarrada sobre o avental, pés descalços em sandália de corda |
| Rhen · Rabiscópolis | Rabisco de fogo de lápis de cor | Mesmo figurino em formas simplificadas de desenho, contorno grosso e espada elástica |
| Ilsa · Solvarra | Fios e órbitas marfim-dourados; cristal e gelo só no efeito | Ficha atual |
| **Ilsa · Voltéria** | Os fios viram **linhas de dados holográficas**, ainda marfim-douradas; o gelo vira **prisma ciano** | Mesmo manto petróleo e marfim, com o losango dourado bordado em fibra óptica que pulsa; anéis finos de projeção nos dedos; bolsas do cinto viram estojos de cristal |
| Ilsa · Mil Degraus | Fitas de seda luminosa e lanternas | Manto com mangas largas presas, trança com fita dourada |
| Ilsa · Rabiscópolis | Linhas de tinta desenhadas no ar; cubos de gelo de desenho | Ficha simplificada; a trança vira um laço de desenho |

### 3.2 Personagens nativos de Voltéria (B; venda F; exigem S-1, §4.4)

Os dois aparecem **de graça na narrativa** de Voltéria, como aliados de cena. **Jogar com eles** é a compra do personagem. A história não depende dessa compra, e nenhuma escolha fica bloqueada por ela.

**Teo "Estalo" Varga, mensageiro de parkour (Vida 70)**

- **Ficha (T, a aprovar como folha de modelo):** cerca de 19 anos, magro e atlético, pele negra retinta, cabelo raspado nas laterais com tranças curtas no topo. Jaqueta corta-vento branca e grafite com faixa ciano, bermuda técnica, próteses de corrida de carbono abaixo dos joelhos e uma faixa de tecido vinho refletiva no pescoço, que deixa rastro no movimento. A energia sai dos pés: **estalos elétricos ciano-brancos**. Sorriso fácil e linguagem de gíria. Trata Rhen como "tio da espada" e Ilsa como a única pessoa que entende o que ele fala. Nunca mudar: próteses, faixa vinho e energia só nos pés e nos punhos.
- **Papel coop:** finalizador de combos e limpador de sala. Bate depois do parceiro e aproveita o que ele abriu.
- **Mecânica-assinatura, Rajada com transbordo (OP-2):** vários golpes pequenos. Se o alvo cai, os golpes restantes saltam para o próximo inimigo vivo.
- **Passiva, Contratempo (OP-1):** o primeiro golpe de Teo em cada turno contra um inimigo que o parceiro **já atingiu neste turno** recebe +4 fixos.
- **Supremo, Tempestade de Mil Passos:** remove a Guarda do alvo principal e desfere 8 golpes de 7 (56), com transbordo.
- **Sinergia com Rhen e Ilsa:** a ordem de resolução intercalada (GDD §7.1) torna a passiva planejável: "jogue depois do parceiro". O Chamuscar de Rhen soma +10% por acúmulo em cada golpe. O Elo e a Ignição de Ilsa promovem a Rajada, e cada rank traz mais golpes. Uma Ponte jogada pelo parceiro conta como "atingiu", então serve para abrir o alvo.

**Maia Corvo, engenheira de drones (Vida 65)**

- **Ficha (T):** cerca de 28 anos, pele clara sardenta, cabelo preto curto com franja reta e uma mecha raspada. Macacão de mecânica grafite com as mangas amarradas na cintura, regata, braçadeira-console no antebraço esquerdo e óculos de proteção com lente âmbar. Comanda **drones-corvo** pretos de olhos LED verde-menta. A cura dela é verde-menta, a cor de Recuperação da direção de arte. É seca e prática e admira Rhen: "ferreiros de eras diferentes". Nunca mudar: corvos, lente âmbar e franja.
- **Papel coop:** sustentação e anti-chefe. Cura, desarma e mexe na Carga.
- **Mecânica-assinatura, Cura (OP-5) e Desarme (Enfraquecer, OP-6; Carga, OP-4).**
- **Passiva, Manutenção Preventiva:** a partir do turno 2, no início do turno, o herói de pé com **menor Vida** ganha 3 de Guarda (empate: Iniciativa). É o mesmo gancho de início de turno da Calmaria.
- **Supremo, Titã de Sucata (invocação gigante):** 36 no alvo principal, 14 em cada outro e 10 de Guarda em cada herói.
- **Sinergia com Rhen e Ilsa:** Enfraquecer e Carga reduzida tornam a Postura de Rhen mais barata. A cura e a Colmeia de Ilsa somam sustentação. O Marcador Laser Estilhaça o alvo para o Canhão de Forja de Rhen. O Elo de Ilsa pode promover o Enxame, e uma cura Ouro reergue um Caído.

**Duplas possíveis (D: dupla de dois heróis):** Rhen+Ilsa, Rhen+Teo, Rhen+Maia, Ilsa+Teo, Ilsa+Maia e Teo+Maia. A Iniciativa abre com o herói de menor Vida máxima, como hoje.

---

## 4 Primeiro set: Voltéria (24 cartas + 3 golpes combinados)

### 4.1 Raridade (B; T quanto à percepção)

A raridade é **só cosmética e de frequência de recompensa**. Nunca muda número, preço (sempre 40 Diamantes) ou acesso.

| Raridade | Efeito |
|---|---|
| Comum | Acabamento padrão; mais frequente como empréstimo de rota e oferta do Narrador |
| Rara | Brilho de moldura na carta aberta; frequência média |
| Assinatura | Recorte de anime (cut-in) de até 1,2 s ao resolver, pulável e desligado com movimento reduzido; rara como empréstimo |

### 4.2 Regras das cartas

Notas: "B/P/O" são Bronze, Prata e Ouro. Todos os números são B. "Sincronia +N" significa +N fixos se o parceiro já atingiu este inimigo neste turno (OP-1). "N×X" significa N golpes de X (OP-2). Os bônus fixos entram no teto de 15. As cartas de Teo e Maia marcadas "base" vêm com o personagem; as demais são alternativas compráveis.

| id | Nome | Dono | Tipo | Arquétipo (genérico) | Efeito B / P / O | Op nova | `alternativeTo` · Troca | Rar. |
|---|---|---|---|---|---|---|---|---|
| `canhao_de_forja` | Canhão de Forja | Rhen | Ataque | raio carregado de duas mãos | B: 6. P: 12. O: remova a Guarda; 32 | — | `impacto_alvorecer` · Ganha o maior golpe único do set em Ouro e quebra de Guarda; perde a onda, o Atordoar e quase todo o valor no Bronze ("carregar é fundir") | Rara |
| `nucleo_giratorio` | Núcleo Giratório | Rhen | Ataque | esfera de energia giratória (na ponta da lâmina) | B: remova a Guarda; 8. P: remova a Guarda; 12, Chamuscar 1. O: remova a Guarda; 18, Chamuscar 2 | — | `impacto_alvorecer` · Ganha quebra de Guarda desde o Bronze e Chamuscar; perde a onda, o Atordoar e dano bruto (18 contra 26) | Comum |
| `queda_da_bigorna` | Queda da Bigorna | Rhen | Ataque | golpe em queda flamejante | B: 10, Chamuscar 1. P: 12 no alvo e 4 em cada outro; Chamuscar 1 no alvo. O: 16 no alvo e 8 em cada outro; Chamuscar 2 no alvo | — | `investida_rubra` · Ganha Chamuscar e onda desde a Prata; perde toda a Guarda própria | Comum |
| `martelo_do_colosso` | Martelo do Colosso | Rhen | Ataque | invocação gigante (martelo espectral colossal) | B: 5 em cada inimigo; 3 de Guarda em si. P: 8 em cada; 5 de Guarda em si. O: 13 em cada; 8 de Guarda em cada herói | — | `investida_rubra` · Ganha área desde o Bronze e Guarda para a dupla no Ouro; perde o golpe concentrado (fraco contra chefe sozinho) | Assinatura |
| `fornalha_azul` | Fornalha Azul | Rhen | Postura | transformação: aura que muda de cor | B: até o fim do turno, 10% menos dano; próximo Ataque de Rhen neste turno +4. P: 20%; +6. O: 20%, imune a efeitos negativos; +8 | — (parâmetro P-2) | `postura_leao` · Ganha dano no próprio golpe seguinte; perde Provocar e contra-ataque (não protege quem está atrás) | Assinatura |
| `ultimo_compasso` | Último Compasso | Rhen | Postura | contra-ataque no último instante | B: Provocar; contra-ataque 6 por golpe recebido. P: Provocar; contra-ataque 15. O: Provocar; 15% menos dano; contra-ataque 22 (ajuste Etapa 5) | — | `postura_leao` · Ganha contra-ataque maior e já no Bronze; perde a redução de dano (Rhen perde mais Vida) e a imunidade | Rara |
| `gaiola_de_prismas` | Gaiola de Prismas | Ilsa | Controle | selamento em cubo de energia | B: 5 e reduza 1 de Carga do alvo (chefe ou elite). P: 6, Atordoar e reduza 1 de Carga. O: 8, Atordoar e reduza 2 de Carga (ajuste Etapa 5) | OP-4 | `prisao_cristal` · Ganha corte de Carga contra chefes; perde Estilhaçar, um pouco de dano e o gatilho "Congelado" (Olhar do Inverno) | Rara |
| `sentenca_em_contagem` | Sentença em Contagem | Ilsa | Controle | sentença adiada: marca que se cumpre depois | B: marque um inimigo; no fim do turno, ele sofre 10. P: no fim do turno, 15 e Estilhaçar. O: no fim do turno, 22 e Estilhaçar | OP-3 | `prisao_cristal` · Ganha mais dano e um Estilhaçar que chega ao próximo turno; perde o Congelar (não cancela a intenção deste turno) | Assinatura |
| `fio_condutor` | Fio Condutor | Ilsa | Inspiração | transferir energia ao parceiro | B: o próximo Ataque do parceiro neste turno +10. P: +12 e 4 de Guarda ao parceiro. O: +14 e 6 de Guarda ao parceiro (ajuste Etapa 5) | — (P-2; S-1 se o parceiro não for Rhen) | `elo_inspiracao` · Ganha bônus imediato maior, sem Exílio; perde toda promoção (não leva cartas ao Ouro nem gera fusões) | Comum |
| `ignicao_compartilhada` | Ignição Compartilhada | Ilsa | Inspiração | liberar o limitador do parceiro | B: promova 1 carta Bronze do parceiro a Prata. P: promova 1 carta do parceiro em 1 rank, até Ouro. O: o mesmo da Prata e o próximo Ataque dele neste turno +4 | — (S-1 se o parceiro não for Rhen) | `elo_inspiracao` · Ganha promoção desde o Bronze e não vai ao Exílio no Ouro; perde o bônus de dano do Elo Bronze e a promoção dupla (ajuste Etapa 5: a Prata fica igual ao Elo Prata do J.2) | Rara |
| `colmeia_de_luz` | Colmeia de Luz | Ilsa | Guarda | barreira hexagonal de energia | B: 5 de Guarda a cada herói. P: 8 a cada. O: 14 de Guarda a cada herói, sem proteção contra efeito negativo (ajuste Etapa 5) | — | `veu_espelhado` · Ganha cobertura dos dois desde o Bronze; perde Guarda concentrada, reflexão e a proteção contra efeito negativo do Véu | Comum |
| `espelho_reverso` | Espelho Reverso | Ilsa | Guarda | devolver o golpe do inimigo | B: 4 de Guarda a um herói; até o próximo turno ele devolve 5 por golpe direto. P: 6 de Guarda; devolve 8. O: 8 de Guarda; devolve 12 | — (parâmetro P-1) | `veu_espelhado` · Ganha devolução alta; perde Guarda e a proteção dupla do Ouro | Rara |
| `rajada_de_estalos` | Rajada de Estalos | Teo | Ataque | combo de socos rápidos | B: 3×4. P: 4×4. O: 5×5. Golpes que sobram saltam para o próximo inimigo vivo | OP-2 | base de Teo · Referência: 12/16/25 sem área, com transbordo | Comum |
| `corte_silencioso` | Corte Silencioso | Teo | Ataque | corte em velocidade que só aparece depois | B: 4 agora; no fim do turno, 8 no mesmo alvo. P: 6; 12 no fim do turno. O: 8; 16 no fim do turno e Atordoar, respeitando a Resistência | OP-3 | base de Teo · Referência: 12/18/24, metade adiada; o Atordoar do Ouro cancela a **próxima** intenção | Assinatura |
| `passo_fantasma` | Passo Fantasma | Teo | Postura | esquiva com imagem residual | B: até o fim do turno, Teo recebe 30% menos dano. P: 40%; próximo Ataque de Teo +3. O: 50%, imune a efeitos negativos; +5 | — (P-2, S-1) | base de Teo · Protege só Teo | Comum |
| `combo_suspenso` | Combo Suspenso | Teo | Ataque | lançar o inimigo ao ar e combar no ar | B: 2×4. P: 2×5 e Estilhaçar. O: 3×5 e Estilhaçar | OP-2 | `rajada_de_estalos` · Ganha Estilhaçar para o parceiro; perde volume de golpes, dano e transbordo | Rara |
| `seguimento_relampago` | Seguimento Relâmpago | Teo | Ataque | golpe de seguimento sobre a abertura do parceiro | B: 7; Sincronia +5. P: 11; Sincronia +6. O: remova a Guarda; 16; Sincronia +8 | OP-1 | `corte_silencioso` · Ganha dano imediato alto quando o parceiro abre o alvo; perde o golpe adiado e o Atordoar; sozinho rende menos | Comum |
| `duplo_de_neon` | Duplo de Neon | Teo | Postura | clone holográfico de isca | B: Provocar; 20% menos dano. P: Provocar; 30%. O: Provocar; 40% e imune a efeitos negativos | — (S-1) | `passo_fantasma` · Ganha proteger o parceiro (atrai os golpes); perde esquiva e o bônus de ataque | Rara |
| `enxame_de_reparo` | Enxame de Reparo | Maia | Recuperação | cura por enxame de nanomáquinas | B: cure 7 de um herói. P: cure 12. O: cure 18 e conceda 6 de Guarda. Pode reerguer um Caído | OP-5 | base de Maia · Primeira cura do jogo; usa o ping "Curar" já reservado | Comum |
| `invasao_de_sistema` | Invasão de Sistema | Maia | Controle | invasão que paralisa as armas do inimigo | B: 4 e Enfraquecer 3. P: 6, Enfraquecer 4 e reduza 1 de Carga. O: 8, Enfraquecer 6 e reduza 1 de Carga. Enfraquecer dura este turno e o próximo | OP-6, OP-4 | base de Maia · Desarma em vez de cancelar | Comum |
| `torreta_corvo` | Torreta Corvo | Maia | Ataque | invocar um familiar que dispara | B: 8. P: 10 no alvo e 5 em cada outro. O: 12 em cada inimigo | — | base de Maia | Comum |
| `pulso_de_retorno` | Pulso de Retorno | Maia | Recuperação | descarga de reanimação em área | B: cure 4 de cada herói. P: cure 6 de cada. O: cure 8 de cada e proteção contra o próximo efeito negativo de cada um | OP-5 | `enxame_de_reparo` · Ganha cura e proteção nos dois; perde a cura concentrada, a Guarda e o reerguer forte | Rara |
| `choque_em_cadeia` | Choque em Cadeia | Maia | Controle | raio que salta entre inimigos | B: 5 no alvo e 3 em cada outro. P: 6 e 5 em cada outro; reduza 1 de Carga de cada chefe ou elite. O: 8 e 7 em cada outro; reduza 1 de Carga de cada chefe ou elite; Atordoar o principal | OP-4 | `invasao_de_sistema` · Ganha área e Atordoar no Ouro; perde todo o Enfraquecer | Rara |
| `marcador_laser` | Marcador Laser | Maia | Ataque | mira que marca o alvo para o golpe do parceiro | B: 3 e Estilhaçar. P: 5 e Estilhaçar. O: 7, Estilhaçar e Chamuscar 1 | — | `torreta_corvo` · Ganha preparar o golpe do parceiro desde o Bronze; perde quase todo o dano próprio e a área | Rara |
| `alvorada_dupla` | Alvorada Dupla | Rhen+Ilsa | Ponte | golpe combinado da dupla com pose final | B: 7; Sincronia +5. P: 12; Sincronia +6. O: 19 e Estilhaçar; Sincronia +8. Pode ser enviada como Ponte | OP-1 | `ponte_flamejante` · Ganha pico quando a dupla bate no mesmo alvo e Estilhaçar no Ouro; perde dano sem coordenação e o Chamuscar | Assinatura |
| `forja_relampago` | Forja Relâmpago | Rhen+Teo | Ponte | combinado lançar e finalizar (um ergue, o outro golpeia) | B: 2×4; Sincronia +4. P: 2×6; Sincronia +5. O: 3×6 e Chamuscar 1; Sincronia +6. Pode ser enviada | OP-1, OP-2 | `ponte_flamejante` · Ganha transbordo e Sincronia; perde golpe único e o Chamuscar até o Ouro | Assinatura |
| `constelacao_de_corvos` | Constelação de Corvos | Ilsa+Maia | Ponte | invocação combinada que forma uma constelação | B: 6; 3 de Guarda em cada herói. P: 10; 5 em cada herói. O: 15; 8 de Guarda e cura 4 em cada herói. Pode ser enviada | OP-5 (Ouro) | `ponte_flamejante` · Ganha Guarda e cura para a dupla; perde ~35% do dano da Ponte e o Chamuscar | Assinatura |

**Ajuste Etapa 5 (B5.2a; T, a validar na Etapa 9):** a revisão de game design de 03/11/2026 achou cinco cartas dominadas pelo seu `alternativeTo` no J.2, porque a tabela foi escrita contra o Elo e a Postura antigos (o Elo Bronze do J.2 dá +8). Valem os números marcados "ajuste Etapa 5" acima: Colmeia de Luz O 14 a cada herói e sem proteção (o Véu O dá 12 e a proteção); Gaiola de Prismas com corte de Carga desde o Bronze e Atordoar desde a Prata; Fio Condutor +10/+12/+14; Último Compasso P 15 e O 22; Ignição Compartilhada com os números de antes e a troca reescrita. Um teste de catálogo (`VolteriaCardsTest`) falha se um rank de carta nova for dominado componente a componente pelo mesmo rank do seu `alternativeTo`; a única exceção, de propósito, é o Canhão de Forja Bronze e Prata ("carregar é fundir").

**Ponte da dupla (B; deck):** o golpe combinado é uma Ponte alternativa. Os **dois decks** usam o mesmo ID de Ponte (3 cópias cada), escolhido uma vez na tela de deck. Por padrão é a Ponte Flamejante. Só é legal se a dupla for exatamente o par da carta. Envio, Em trânsito, fusão de Ponte e Centelhas ficam como no GDD §6.5. A arte mostra **os dois heróis em pose conjunta**, exceção autorizada à "composição neutra" da direção de arte §5.4 (**D pendente do autor**). **T:** em dupla remota, basta o anfitrião possuir a carta, como empréstimo de sala?

### 4.3 Sinergia e arte

> **Nota (04/11/2026):** os prompts de arte vigentes das 13 técnicas de Voltéria já implementadas (Rhen 6, Ilsa 6, Alvorada Dupla) estão em [arte-cartas-anime.md](arte-cartas-anime.md) §5–6. Lá o enquadramento passa de busto para plano americano ou corpo inteiro em escorço. A coluna de prompt abaixo vale como histórico para essas 13; para Teo, Maia e os outros combinados, continua sendo a referência até ganharem prompt no novo documento. As frases de sinergia e os arquétipos da §4.2 não mudam.

Os prompts usam os blocos fixos do guia do Flow, sem alterar uma palavra, e as vistas aprovadas das folhas de modelo como referência.

- `[EV]`: **bloco de estilo Voltéria** = bloco §4.0 do guia, trocando a frase da paleta por: "megacidade futurista à noite: índigo `#1B1F3B`, neon ciano `#3FD6E0` e magenta `#D9479A` em letreiros que são só formas luminosas abstratas, cromo `#9AA6B2`, asfalto molhado; a brasa laranja `#F28A38` e o dourado `#FFD879` são as únicas luzes quentes".
- `[RV]`: bloco PT do Rhen (§2.2) + "óculos de solda levantados na testa, faixa refletiva laranja no avental, luvas de soldador, fita de borracha no cabo da espada".
- `[IV]`: bloco PT da Ilsa (§2.3) + "losango dourado bordado em fibra óptica, anéis finos de projeção nos dedos".
- `[T]` e `[M]`: fichas da §3.2, a virar folhas de modelo antes de qualquer carta.
- Referências: `@rhen_ref_frente @rhen_ref_3q`, `@ilsa_ref_frente @ilsa_ref_3q`, `@teo_ref_*` e `@maia_ref_*` (a criar).
- Todo prompt termina com "retrato 3:4; rosto, gesto e foco nos 60% da esquerda; cantos superiores escuros e livres; sem texto, sem moldura". O leque da mão mostra só a metade esquerda (guia §4.1).

| id | Sinergia com o parceiro (frase da tela de deck) | Prompt de arte (Google Flow) |
|---|---|---|
| `canhao_de_forja` | A Ignição Compartilhada de Ilsa o leva ao Ouro; a Sentença em Contagem deixa o alvo Estilhaçado para ele (0.8: "Ilsa promove direto ao Ouro; o Marcador Laser de Maia o Estilhaça") | [EV][RV] refs Rhen: busto de Rhen à esquerda, as duas mãos no punho da espada estendida à frente como um cano, feixe reto de brasa laranja saindo da ponta para a direita, anéis de calor em volta da lâmina; viaduto neon desfocado em 2 massas |
| `nucleo_giratorio` | Abre a Guarda para a Gaiola de Prismas ou a Sentença em Contagem de Ilsa baterem cheias (0.8: "Abre a Guarda para o Fio Condutor ou o Seguimento Relâmpago baterem cheios") | [EV][RV] refs Rhen: Rhen de 3/4 cravando a espada para a frente, uma esfera de brasa girando na ponta da lâmina com anéis de forja concêntricos, faíscas em espiral curta; fundo de vitrine apagada |
| `queda_da_bigorna` | O Chamuscar soma em cada golpe de Ilsa, inclusive na Sentença em Contagem do fim do turno (0.8: "O Chamuscar soma +10% a cada golpe das Rajadas de Teo e às cartas de Ilsa") | [EV][RV] refs Rhen: Rhen caindo do alto em diagonal com a espada para baixo, rastro de brasa só na lâmina, telhado de neon embaixo rachando em luz; câmera de baixo para cima |
| `martelo_do_colosso` | O Ouro dá Guarda à dupla; Ilsa congela o que sobrar do grupo | [EV][RV] refs Rhen: Rhen de costas parciais, espada erguida, e acima dele um martelo de ferreiro colossal e translúcido de brasa descendo sobre a avenida; Rhen pequeno no terço esquerdo, martelo dominante |
| `fornalha_azul` | O Fio Condutor de Ilsa e a Fornalha somam bônus no mesmo golpe (até o teto de 15) | [EV][RV] refs Rhen: busto de Rhen gritando, a chama da lâmina passando de laranja a azul-branca do punho à ponta, ar tremendo de calor em volta dele (sem fogo no corpo); fundo escurecido |
| `ultimo_compasso` | O Véu ou o Espelho de Ilsa e o contra-ataque disparam juntos no mesmo golpe | [EV][RV] refs Rhen: Rhen girando no último instante, a lâmina desviando um feixe magenta que vem da direita, arco de faíscas laranja; expressão de sorriso confiante de lado |
| `gaiola_de_prismas` | A Carga cortada torna a Postura de Rhen e a Ressonância mais seguras | [EV][IV] refs Ilsa: mãos de Ilsa à esquerda fechando um cubo de prismas ciano em volta de uma silhueta de drone, fios dourados nas arestas; Ilsa de perfil, olhar atento |
| `sentenca_em_contagem` | O Estilhaçar do fim do turno arma o primeiro golpe de Rhen no turno seguinte (0.8: "O Estilhaçar do fim do turno arma o primeiro golpe de Rhen ou Teo no turno seguinte") | [EV][IV] refs Ilsa: Ilsa apontando dois dedos, um anel de fios dourados com marcas que se apagam uma a uma em volta de um alvo distante (marcas abstratas, sem número), calma e séria |
| `fio_condutor` | Melhor em quem bate muito numa ação: Canhão de Forja e Martelo do Colosso (0.8: "Melhor em quem bate muito numa ação: Canhão de Forja e Seguimento Relâmpago") | [EV][IV] refs Ilsa: Ilsa estendendo a mão para a direita, um único fio dourado grosso saindo da palma e seguindo para fora do quadro, faíscas viajando nele |
| `ignicao_compartilhada` | Leva o Canhão de Forja ou o Martelo do Colosso ao Ouro um turno antes (0.8: "Leva o Canhão de Forja ou a Rajada de Estalos ao Ouro um turno antes") | [EV][IV] refs Ilsa: Ilsa girando a mão como quem destrava uma chave, um círculo dourado se abrindo em engrenagens de luz, sorriso discreto |
| `colmeia_de_luz` | Cobre os dois quando a Postura de Rhen não está na mão | [EV][IV] refs Ilsa: Ilsa com os braços abertos, cúpula de hexágonos ciano e dourados se formando acima dela e de uma silhueta aliada ao fundo |
| `espelho_reverso` | Junto com o Último Compasso de Rhen, cada golpe inimigo volta duas vezes | [EV][IV] refs Ilsa: palma de Ilsa à frente, um espelho facetado ciano devolvendo um feixe magenta em ângulo, rosto concentrado atrás do espelho |
| `rajada_de_estalos` | Bate depois do parceiro (Contratempo); o Chamuscar de Rhen soma em cada golpe | [EV][T] refs Teo: Teo à esquerda em plena rajada, punhos multiplicados em rastros brancos, estalos ciano a cada impacto, faixa vinho no ar |
| `corte_silencioso` | O Atordoar do fim do turno compra um turno para Ilsa e Rhen prepararem a Ressonância | [EV][T] refs Teo: Teo agachado de costas para o alvo, já tendo passado, a perna de carbono ainda soltando faíscas, uma linha fina de luz atravessando o quadro atrás dele, o corte que ainda não aconteceu |
| `passo_fantasma` | Libera Rhen para usar Fornalha em vez de Postura do Leão | [EV][T] refs Teo: Teo deslizando de lado, três imagens residuais translúcidas atrás, estalos nos pés |
| `combo_suspenso` | O Estilhaçar pós-golpe arma o Canhão de Forja ou a Sentença | [EV][T] refs Teo: Teo no ar lançando para cima uma silhueta de drone com a joelhada, rastros de estalo ciano subindo |
| `seguimento_relampago` | Precisa que Rhen, Ilsa ou Maia batam antes no mesmo alvo; uma Ponte jogada já conta | [EV][T] refs Teo: Teo surgindo atrás de um eco de golpe laranja (de Rhen, fora do quadro), punho entrando no mesmo ponto com estalo branco |
| `duplo_de_neon` | Protege Ilsa ou Maia quando Rhen não está na dupla | [EV][T] refs Teo: Teo piscando um olho enquanto um clone holográfico ciano dele, de braços abertos, provoca à frente |
| `enxame_de_reparo` | Reergue o parceiro; o Elo de Ilsa promove a cura | [EV][M] refs Maia: Maia ajoelhada à esquerda, braço-console aceso, corvos-drone de olhos verde-menta soltando partículas de reparo verdes sobre uma mão aliada |
| `invasao_de_sistema` | Enfraquecer e Carga menor tornam baratas a Postura de Rhen e a Gaiola de Ilsa | [EV][M] refs Maia: Maia digitando no braço-console, lente âmbar refletindo glifos abstratos sem letras, um corvo pousado na arma de uma silhueta cromada |
| `torreta_corvo` | A onda da Prata abre os alvos para o Seguimento de Teo | [EV][M] refs Maia: Maia apontando, uma torreta compacta com asas de corvo disparando feixes verdes curtos para a direita |
| `pulso_de_retorno` | A proteção do Ouro acompanha o Véu e a Colmeia | [EV][M] refs Maia: Maia batendo as duas palmas, um anel de choque verde-menta se expandindo pelo chão molhado |
| `choque_em_cadeia` | Contra matilhas, prepara a onda do Martelo do Colosso | [EV][M] refs Maia: raio verde saltando de corvo em corvo e de alvo em alvo, Maia à esquerda com o braço estendido |
| `marcador_laser` | Arma o Canhão de Forja de Rhen ou a Alvorada Dupla com Estilhaçar | [EV][M] refs Maia: close no olho de Maia atrás da lente âmbar, um ponto de laser verde cruzando o quadro até um alvo desfocado |
| `alvorada_dupla` | Assinatura Rhen+Ilsa: jogue depois de o parceiro bater no mesmo alvo | [EV][RV][IV] refs Rhen e Ilsa: Rhen e Ilsa de costas um para o outro, a lâmina de brasa de Rhen atravessando um anel de fios dourados que Ilsa segura, um único clarão em X no centro; pose final; gerar cada herói separado se um sair do modelo (guia §3.7) |
| `forja_relampago` | Assinatura Rhen+Teo: Rhen ergue, Teo finaliza; o transbordo limpa a sala | [EV][RV][T] refs Rhen e Teo: Rhen arremessando um alvo para cima com a espada, Teo já no alto descendo em rajada de estalos; diagonal ascendente |
| `constelacao_de_corvos` | Assinatura Ilsa+Maia: Guarda e cura sem gastar o slot de defesa | [EV][IV][M] refs Ilsa e Maia: corvos-drone formando uma constelação no céu, ligados por fios dourados que saem das mãos de Ilsa, Maia guiando-os pelo console; as duas olhando para cima |

### 4.4 Ops novas e mudanças de motor (minimizadas)

**Leitura:** o primeiro lote (12 cartas de Rhen e Ilsa + Alvorada Dupla + Voltéria) precisa de **OP-1, OP-3, OP-4, W-1 e dois parâmetros**, sem S-1. Teo e Maia acrescentam S-1, OP-2, OP-5 e OP-6. Cada op é **um campo de `CardRankSpec`** interpretado pelo motor uma vez, no caminho de dano compartilhado por prévia, bot e resolução. Nenhuma tem ramo próprio no bot. Todo estado novo é salvo no `CombatState` com `@EncodeDefault(NEVER)`, para os saves e goldens T.1/T.2/J.1 não mudarem.

| Código | Nome | Campo(s) proposto(s) | Regra fechada (B) | Usado por |
|---|---|---|---|---|
| OP-1 | Sincronia | `syncBonusFixed: Int` | +N fixos (entra no teto de 15) se uma carta ou Supremo do parceiro causou dano a este inimigo **antes**, neste turno, contando golpe absorvido por Guarda. Ressonância, reações e golpes adiados não contam. Estado: `hitsThisTurnByEnemy`, a generalização do rastreio do "Martelo e Bigorna". A prévia mostra os dois valores ("12 · 18 em sincronia"), sem ler o plano do parceiro | `seguimento_relampago`, `alvorada_dupla`, `forja_relampago`, passiva de Teo |
| OP-2 | Rajada com transbordo | `hits: Int = 1` | Base por golpe. Calcular **uma vez por alvo**, com base = golpes nesse alvo × X. Bônus fixos só no primeiro alvo. % e Chamuscar valem para todos. O Estilhaçar é consumido pelo alvo e vale para todos os golpes nele. Se o alvo cai, os golpes restantes vão ao próximo inimigo vivo à direita, voltando à esquerda. Sem inimigos, encerrar. Efeitos posteriores, como Estilhaçar e Chamuscar, vão ao último alvo atingido | `rajada_de_estalos`, `combo_suspenso`, `forja_relampago`, Supremo de Teo |
| OP-3 | Golpe adiado | `delayedDamage`, `delayedAppliesShatter`, `delayedAppliesStun` | Marca no inimigo, visível com o valor. Detona no passo 7, antes de +1 Carga, +1 Rede e da revelação seguinte, na ordem de aplicação. Usa os bônus do atacante **registrados ao jogar** e o estado do alvo na detonação. Não consome Estilhaçar ao detonar (o Estilhaçar aplicado vale para o próximo Ataque). Alvo morto: a marca some. Vitória: as marcas se perdem. Não é golpe direto para reações | `sentenca_em_contagem`, `corte_silencioso` |
| OP-4 | Reduzir Carga em carta | `bossChargeReduction`, `allBossesChargeReduction` | O mesmo código do Supremo (Reescrever Destino), aplicado a carta: só chefe ou elite. Depois de um Especial anunciado, cada ponto vira mitigação de 20% até 40% (GDD §9.2) | `gaiola_de_prismas` (B/P/O; ajuste Etapa 5), `invasao_de_sistema`, `choque_em_cadeia` |
| OP-5 | Curar | `heal`, `healAllHeroes`, novo `CardType.RECOVERY` | Restaura Vida até o máximo e pode reerguer um Caído (GDD §10 já prevê), que volta a comprar e agir no próximo turno. Não apaga o fato "perdeu Vida" (Calmaria). Evento próprio no relatório; o ping "Curar" passa a valer | `enxame_de_reparo`, `pulso_de_retorno`, `constelacao_de_corvos` (O) |
| OP-6 | Enfraquecer inimigo | `enemyWeaken`, `weakenTurns` | Já existe na fórmula (`max(0, bruto − enfraquecer)`) e em `HeroCombatState.weakenAmount`. Agora se aplica a inimigo: maior magnitude ativa, sem somar, e a duração inclui o turno da aplicação. A intenção anunciada mostra "−N" como mitigação, sem trocar o anúncio | `invasao_de_sistema` |
| P-1 | Parâmetro: reflexão | `veilReflectionCap` → "maior reflexão ativa" | Troca o teto fixo de 4 por "vale o maior valor ativo, sem somar". O Véu continua 4 | `espelho_reverso` |
| P-2 | Parâmetro: bônus do próximo Ataque | `rhenNextAttackBonusFixed` → `nextAttackBonusFixed` + alvo `SELF`/`PARTNER` | Hoje só mira Rhen. Somar as fontes e respeitar o teto 15. Verificar no motor se uma carta do próprio Rhen já preenche o campo | `fornalha_azul`, `fio_condutor`, `ignicao_compartilhada` (O), `passo_fantasma` |
| S-1 | Elenco | `HeroId` + `HeroDefinition` (Vida, passiva, Supremo, cartas-base) como dado; dupla = dois heróis distintos; `partner()` derivado da dupla | Elo, Fio e Ignição miram "parceiro" só nos rulesets novos (T.1/T.2/J.1 congelados). Passivas viram dado com ganchos existentes (início de turno, bônus % de carreira, OP-1). Política do bot por papel. Um Elo/Inspiração por turno vale para todas as cartas de Inspiração | Teo, Maia, `duplo_de_neon` etc. |
| W-1 | Regra de mundo | `WorldRule` no `JourneyDefinition`; `gridMeter` no `CombatState` | Sobrecarga (§2.2) aplicada na função central de dano e de ganho de Guarda, pelo mesmo caminho das bênçãos de gatilho. Evento e selo na arena quando age | Voltéria |

**Corte possível (se o autor quiser ainda menos motor):** sem OP-6, a Invasão vira "B: 5 e reduza 1 de Carga. P: 6, reduza 1 de Carga e 4 de Guarda ao parceiro. O: 8, Atordoar e reduza 1 de Carga". Sem OP-3, a Sentença sai do primeiro lote e o Corte Silencioso vira "golpe + Atordoar no Ouro" (perde o arquétipo). OP-1 é o único que eu não cortaria: é a assinatura cooperativa do set.

**Toda ameaça tem resposta (checagem do pool):**

| Ameaça | Respostas no set |
|---|---|
| Guarda alta (Segurança, Firewall) | Canhão (O), Núcleo, Seguimento (O) e as cartas de Solvarra |
| Especial com Carga 3 (Aurora, Executor) | Gaiola (B/P/O), Invasão, Choque, Reescrever, Ressonância |
| Matilha de Drones | Martelo, Queda (P/O), Choque, Torreta (O), transbordo da Rajada |
| Golpes grandes num herói | Duplo de Neon, Último Compasso, Colmeia, Enfraquecer, cura |
| Fuligem e efeitos negativos | Fornalha (O), Colmeia (O), Pulso (O), Postura e Véu de Solvarra |
| Sobrecarga cortando Guarda | Enfraquecer, cura e Atordoar (não dependem de Guarda) |

---

## 5 Super Narrador

### 5.1 O contrato (D do GDD §3.2, detalhado)

O Super Narrador é o mestre de IA que conduz a jornada. **Ele escolhe; o motor executa.** Toda decisão referencia IDs do catálogo e passa por validação antes de existir para o jogador.

| A IA varia (sempre escolhendo do catálogo) | Nunca varia |
|---|---|
| Composição de encontros, entre os autorizados para o ato e dentro do **orçamento de ameaça** | Regras, fórmula de dano, números de cartas e de inimigos |
| Modificador de ato (`rede_padrao`, `rede_instavel`, `rede_apagao`, `eco_holografico`…), no máximo 1 por ato | Recompensas: Diamantes por tipo de nó, nível, Vida por ato |
| Moldura da cena, fatos narrativos, quem aparece (Teo e Maia como aliados de cena) | Preços, loja, o que a compra entrega |
| Falas dos heróis e NPCs (texto gerado, com limites) | Efeito de uma carta comprada (GDD §13) |
| Qual layout de Prova (dos layouts autorais testados) | RNG de combate (seed da luta), intenções e ordem de turno |
| Quais 3 bênçãos ofertar (do catálogo, dentro das regras de oferta) | O resultado de uma escolha já confirmada |

**Orçamento de ameaça (B):** cada inimigo tem pontos no catálogo (Drone 2, Segurança 3, Executor 8, Aurora 20). Cada ato tem orçamento ±10%, e cada modificador tem um custo. O validador recusa uma proposta acima do orçamento e cai no fallback preparado.

### 5.2 Determinismo e replay (como o sistema de diálogo e o roguelike se encaixam)

- **Grafo de cena como dado** (padrão dos sistemas de diálogo): os nós e as escolhas têm IDs. As consequências ficam **na transição** (escolha confirmada), nunca no nó, para não aplicar duas vezes ao revisitar. As falas preparadas usam IDs de linha. As geradas são gravadas com `generatedLineId` e texto **no save**, e nunca são regeneradas.
- **Decisão gravada antes de mostrar:** `NarratorDecision { decisionId, journeyId, actIndex, contentVersion, catalogueIds[], modifierId?, encounterId, provaLayout?, lines[], facts[], provider, promptHash }`. O registro é salvo atomicamente com a `ValidatedScene` e só então a tela anima. Reabrir, repetir o toque ou receber a resposta de novo não muda nada (`SceneProposal` → `ValidatedScene` → `CommittedChoice`, GDD §3.2).
- **Replay:** o relatório reproduz a jornada lendo as decisões gravadas e os comandos. A IA não é chamada de novo. Na dupla remota, o servidor chama o Narrador **uma vez**, valida e transmite a mesma decisão aos dois aparelhos.
- **Falha do fornecedor:** o `PreparedAdventureDirector` continua o arco com os mesmos fatos confirmados, sem reverter nada.

**Exemplo de proposta (o validador aceita só IDs da lista do ato):**

```json
{
  "decisionId": "j_8c1e:ato2:n1",
  "contentVersion": "volteria-0.6",
  "sceneTemplate": "avenida_neon_bifurcacao",
  "modifierId": "rede_apagao",
  "options": [
    { "optionId": "escoltar_bonde", "encounterId": "enc_drone_x3" },
    { "optionId": "tunel_manutencao", "provaId": "prova_circuito", "layoutIndex": 2 }
  ],
  "lines": [
    { "speaker": "rhen", "text": "Apagaram a cidade inteira. Bom. Agora só a minha espada brilha." },
    { "speaker": "ilsa", "text": "Os fios ainda vibram embaixo do asfalto. Alguém quer que a gente vá por baixo." }
  ],
  "facts": ["apagao_distrito"]
}
```

Limites das falas (B): até 140 caracteres e 4 falas por cena, em português, com filtro de conteúdo, sem prometer efeito mecânico ("ninguém narra dano"). A voz offline (Kokoro) sintetizando o texto gerado no aparelho é T, a medir em desempenho.

### 5.3 Modo preparado grátis e o que a assinatura acrescenta

- **Grátis, offline (D):** Solvarra e todo mundo comprado jogam com cenas preparadas. A **seed** já varia, escolhendo do mesmo catálogo: encontro entre os autorizados, layout de Prova, bênçãos e, em Voltéria, a variante da Rede. Isso é a variação "roguelike": a seed escolhe.
- **Assinatura (T/F):** o Narrador **escolhe com intenção e memória**. Ele combina peças entre atos, recupera fatos antigos ("o bonde que vocês salvaram no ato 2 aparece no ato 4"), dá voz própria aos personagens e liga mundos (Ecos de Solvarra em Voltéria). Conteúdo comprado nunca depende da assinatura para funcionar (GDD §13).
- **Anfitrião:** uma assinatura cobre a sala da dupla. O convidado joga sem pagar.

**Três exemplos de aleatoriedade disruptiva no Ato 2 de Voltéria (todos válidos, gravados e reproduzíveis):**

1. **Apagão no distrito.** O Narrador escolhe `rede_apagao` (sem Sobrecarga no ato) + `enc_drone_x3`. A cidade fica escura e só a lâmina de Rhen ilumina a arena (efeito de luz do tema). A dupla que montou deck de Sobrecarga precisa replanejar. Fato gravado: `apagao_distrito`. No ato 4, a Torre de Transmissão aparece "religando", com `rede_instavel` já escolhido para o ato.
2. **O mensageiro que rouba a Lasca.** O encontro vira `enc_seguranca_drone` e Teo entra **como personagem de cena**: ele foge com a Lasca no meio da luta (narração, sem efeito de regra). Fato gravado: `teo_deve_favor`. No ato 4, o catálogo libera a terceira opção `atalho_do_teo`, um caminho sem luta que custa 10% da Vida máxima, com consequência mostrada antes. Quem tem o personagem Teo vê a mesma opção. A compra não muda a história.
3. **A cidade lembra de Solvarra.** O Narrador escolhe `eco_holografico`: um Eco-Lobo azul, memória de Solvarra reproduzida pela Rede, com o perfil do Eco-Lobo no nível do ato. A cena oferece "Conversar com o eco" (Ilsa reconhece a Lasca, sem luta, bênção do catálogo `memoria_de_casa`) ou "Lutar" (encontro normal, Diamantes de luta comum). A decisão, o encontro e a bênção vêm do catálogo; só a cena e as falas são novas.

### 5.4 O que não é aleatório por dinheiro

O Narrador nunca escolhe o que a pessoa **ganha para guardar**. Cartas compradas, mundos e personagens são determinísticos. Empréstimos e bênçãos são do catálogo e valem só na jornada. Não existe pagamento por nova rolagem, "Narrador premium dá cartas melhores" ou recompensa variável paga. Isso preserva o §1.4 do modelo de negócio e evita a questão regulatória das caixas de recompensa.

---

## 6 Loja

### 6.1 Vitrine proposta (B de layout; T de preço; F de cobrança)

Abas da loja em 360×640 dp sem scroll horizontal: **Cartas · Pacotes · Mundos · Personagens · Narrador**. Cada SKU mostra **uma única moeda** (regra 8 do modelo 0.3 §6.2), a lista completa do conteúdo, o efeito por rank e a etiqueta "Alternativa" nas cartas, sem relógio, "oferta limitada" ou destaque de "melhor valor".

| SKU | Conteúdo listado | Moeda | Faixa (cenário T) |
|---|---|---|---|
| Carta avulsa | 1 carta × 3 cópias, efeito B/P/O, `alternativeTo`, troca | Diamante | 40 (1ª compra do perfil 20, T — uma vez por perfil, contabilizada no C do Presente); uniforme |
| Pacote temático "Rhen em Voltéria" | 6 cartas de Rhen + variante visual Rhen · Voltéria | R$ | R$ 14,90–19,90; desconta as cartas já possuídas ("complete o pacote") |
| Pacote temático "Ilsa em Voltéria" | 6 cartas de Ilsa + variante visual Ilsa · Voltéria | R$ | R$ 14,90–19,90; idem |
| Mundo "Voltéria" | 5 atos, 4 inimigos + chefe, regra Sobrecarga, 2 Provas, fundos, trilha, **Alvorada Dupla** | R$ | R$ 19,90–29,90 |
| Personagem "Teo" | Teo jogável: Vida, passiva, Supremo, 3 cartas-base, retrato, **Forja Relâmpago** | R$ | R$ 9,90–14,90 |
| Personagem "Maia" | Maia jogável: idem, com **Constelação de Corvos** | R$ | R$ 9,90–14,90 |
| Cartas alternativas de Teo/Maia | 3 por personagem, só depois de ter o personagem | Diamante | 40 cada |
| Coleção "Voltéria completa" | Mundo + 2 personagens + 2 pacotes temáticos | R$ | R$ 49,90–59,90; desconta o que já tem |
| Super Narrador | Assinatura do anfitrião; cobre a sala; limite de uso compreensível | R$ | R$ 9,90–19,90/mês, com teto de jornadas narradas (§7.4) |
| Pacote de Diamantes (F do 0.3) | Faísca, Brasa, Chama, Sol | R$ | Modelo 0.3 §4.1 |

Diamante continua sem comprar mundo nem herói (D/B). A carta avulsa para Diamante e o pacote para R$ cobrem as duas pessoas do modelo 0.3: quem joga sem pagar e quem quer o tema inteiro de uma vez. **T alternativo:** carta avulsa vendida diretamente em R$ (cerca de R$ 2,90), sem Diamante. Rejeitado por ora, porque cria dois preços para o mesmo item.

### 6.2 Ralos de Diamante (o limite real, modelo 0.3 §2.7)

> **Substituído em 30/10/2026 ([eras-e-economia-0.6.md](eras-e-economia-0.6.md) §2) e alinhado ao código:** o Diamante só se ganha uma vez por conquista, e quem joga de graça compra cerca de 30% do catálogo de cada era (a conta de "jornadas para esvaziar" abaixo deixa de valer). No catálogo implementado (`AchievementCatalogue.eraCards("futuro_volteria")` / `ShopCatalogue`), Voltéria soma **13 cartas** (`13 × 40 = 520 ◆`, incluindo `Alvorada Dupla`, sem repetir o desconto de 20 ◆ da 1ª compra do perfil), todas fora da loja na 0.6/0.7 (`onSale = false`, `P = 155`, `r = 0,298`). *(No rascunho de 30/10/2026, o quadro abaixo separava `12 × 40 = 480` e `3 × 40 = 120` para os golpes combinados avulsos.)*

| Ralo | Itens | Diamantes |
|---|---|---|
| Cartas de Voltéria implementadas (6 de Rhen, 6 de Ilsa e `Alvorada Dupla`; fora da loja na 0.6/0.7) | 13 × 40 | 520 |
| Alternativas de Teo e Maia (0.8/F) | 6 × 40 | 240 |
| Demais golpes combinados avulsos (`Forja Relâmpago` e `Constelação de Corvos`; 0.8/F) | 2 × 40 | 80 |
| Variantes visuais avulsas (Rhen · Voltéria, Ilsa · Voltéria) | 2 × 200 (faixa 150–250, F) | 400 |
| Cosméticos simples: moldura de mundo e efeito de Ponte neon | 4 × 80 (faixa 60–100, F) | 320 |
| **Total** | | **≈ 1.560** |

Com o ganho médio de 65 por jornada, quem não paga leva **cerca de 24 jornadas** para esvaziar só o que Voltéria acrescenta, acima do limiar de 8–10 jornadas que o modelo 0.3 exige para ativar anúncio recompensado e pacote de Diamantes. **T:** confirmar o ritmo com a simulação de economia, antes de ligar qualquer oferta.

---

## 7 Riscos e testes

### 7.1 Paridade de sidegrade por simulação (T, obrigatório antes de vender)

- **Método:** o mesmo harness da calibração J.1, bot contra bot, as mesmas seeds pareadas e o mesmo executor do motor. Para cada carta C contra o seu `alternativeTo` A, trocar só C↔A nos decks. Rodar 4 perfis de encontro (matilha de 3, Guarda alta, chefe com Carga, elite) em duplas nov+nov e competente+competente.
- **Métricas:** mediana de turnos, Vida perdida, derrota nov+nov na primeira tentativa do chefe, primeiro U, Ressonância e uso real da carta pelo bot.
- **Critérios B:** (1) **sem dominância**: C não pode ser melhor que A em todos os 4 perfis além da tolerância; (2) tolerância global de ±0,5 turno na mediana e ±3 pp na derrota; (3) nenhum par de cartas novas move a derrota nov+nov no chefe em mais de 5 pp, o limite já usado nas bênçãos.
- **Casos-limite a medir de propósito:** o pico de uma ação Canhão de Forja Ouro + Fornalha + Fio + Estilhaçar + Brasa Crescente a 30% (passiva de Rhen: +5% por Centelha ganha na luta até o teto de 30%, não uma bênção) + Sobrecarga, hoje teórico em `(32+15) × 2 = 94`; o Estilhaçar desde o Bronze (Marcador Laser) com o Canhão; a cura (OP-5) contra a Calmaria e a duração das lutas; o transbordo da Rajada contra matilhas; e o Enfraquecer somado à mitigação de Carga, que não pode zerar o Especial (teto de 60%).
- **Golpes combinados:** comparar a dupla do par usando a combinada contra a mesma dupla com a Ponte Flamejante. A Sincronia não pode tornar obrigatório o "sempre o mesmo alvo".
- **A simulação não substitui pessoas:** a tabela §4.2 é B até o playtest humano (lembrete da memória do projeto: a gameplay já foi chamada de "vazia" por quem jogou, então o que importa é decisão, não número).

### 7.2 Legibilidade a 360 dp (T)

- Texto de efeito por rank com até cerca de 90 caracteres no leitor. "3×4" com ícone de rajada; "Sincronia +5" com ícone de dois elos; "no fim do turno" com ícone de ampulheta. Nada disso entra na miniatura do leque (direção de arte §6.1).
- Marca do golpe adiado no inimigo: selo com valor, distinto do anel de Carga e da Resistência. **Rede** no topo com ícone de raio, nunca no inimigo. Selo "Sobrecarga" na arena quando age, pelo mesmo caminho do emblema de bênção.
- Prévia da Sincronia com os dois valores, e a frase "A jogada do parceiro ainda pode mudar esta prévia" (guia de textos).
- Arte: foco nos 60% da esquerda. Testar 320, 360 e 414 dp, fonte a 130% e leitor de tela. Os cut-ins de Assinatura são puláveis e somem com movimento reduzido.
- Seis personagens e duplas pedem verso público com retrato do dono e cor distinta para Teo e Maia, sem revelar a habilidade (direção de arte §12).

### 7.3 Propriedade intelectual e originalidade (T; revisão jurídica antes de vender, **a verificar**)

- **Nomes:** buscar cada nome de carta, mundo e personagem (Voltéria, Teo "Estalo" Varga, Maia Corvo, Aurora Perpétua, Rabiscópolis…) na web, em wikis de anime e jogos e no INPI. Trocar qualquer coincidência com golpe, personagem ou marca. Registrar a busca.
- **Arquétipo sim, assinatura visual não:** o catálogo registra só o arquétipo genérico. Na arte:
  - O raio de duas mãos sai da **espada** de Rhen. Nada de mãos em concha junto ao quadril nem feixe azul.
  - A esfera giratória é de **brasa com anéis de forja na ponta da lâmina**. Nada de esfera azul em espiral na palma aberta.
  - A transformação é **a chama da lâmina mudando de cor** e o ar tremendo. Nada de cabelo que muda de cor ou fica espetado, nem aura dourada no corpo.
  - O corte adiado mostra Teo de costas e a linha de luz. Nada de bainha de samurai em pose de cena famosa.
  - Os golpes combinados usam poses próprias da dupla.
  - Rabiscópolis usa estilo de época genérico, sem luva, chapéu, orelha ou silhueta de estúdio.
- **Prompts:** nunca citar obra, estúdio, artista ou personagem (guia do Flow §1.2). O checklist de aprovação de arte ganha o item "lembra um golpe ou personagem específico?" e, se lembrar, a imagem é rejeitada.
- As referências de franquias do autor (Kamehameha, Rasengan…) descrevem a fantasia interna e não aparecem no app, na loja nem no material de venda.

### 7.4 Custo de IA (T; F para integração)

- **Fórmula:** `custo/jornada = Σ chamadas × (tokens_entrada × preço_entrada × (1 − fração_em_cache) + tokens_saída × preço_saída)`. Usar a tabela vigente do fornecedor **(a verificar)**; nenhum preço é assumido aqui.
- **Ordem de grandeza a medir:** cerca de 1 chamada estruturada por ato + 1 de falas, ou seja, 10–12 chamadas por jornada; entrada de ~3k tokens (bíblia do mundo e fatos, cacheável) e saída de ~600 por chamada.
- **Alavancas:** bíblia do mundo em cache; schema JSON curto com IDs em vez de prosa; modelo menor para falas; nenhuma chamada no combate; fallback preparado em qualquer erro ou latência acima de cerca de 4 s.
- **Teto por assinatura:** jornadas narradas por mês informadas antes da compra (GDD §13: não prometer IA ilimitada). Quem joga de graça usa o modo preparado, então o subsídio de IA às duplas gratuitas é zero por desenho. O risco de margem da análise 05 fica só nos assinantes, e é ele que o piloto mede.
- **Medir no piloto:** tokens, latência, novas tentativas, taxa de fallback, custo por dupla ativa e por jornada concluída, e se a dupla reconhece uma consequência da escolha (GDD §14).

### 7.5 Outros riscos

| Risco | Mitigação |
|---|---|
| S-1 (elenco) é grande e mexe no núcleo congelado | Primeiro lote só com Rhen e Ilsa (sem S-1); Teo e Maia em ruleset novo; goldens T.1/T.2/J.1 imutáveis |
| A Sincronia vira obrigação ("todos no mesmo alvo") | Critério da §7.1; o Seguimento rende algo sozinho; a Rajada transborda |
| A cura alonga as lutas e esvazia a pressão | Cura só em Maia; Ouro de área modesto; simular a duração do chefe |
| A raridade parece poder | Raridade nunca na miniatura; preço uniforme; teste de compreensão (T) |
| A Ponte da dupla trava a dupla remota | Regra de anfitrião (T); a Ponte Flamejante sempre disponível |
| A arte de dupla sai fora do modelo | Gerar cada herói separado e compor localmente (guia do Flow §3.7) |
| Catálogo grande demais para o piloto | Ordem: 12 cartas de Rhen e Ilsa + Alvorada + Voltéria → simulação → playtest → Teo e Maia |

**Pronto para decisão do autor:** (1) aprovar Voltéria, a Sobrecarga e a premissa; (2) aprovar os números B para simulação; (3) decidir a exceção de arte da Ponte da dupla; (4) escolher o primeiro lote (recomendado: Rhen e Ilsa + Alvorada Dupla, com OP-1, OP-3, OP-4, P-1, P-2 e W-1).

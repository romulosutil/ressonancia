# Game Design Document (GDD) & Product Spec: Projeto "Unison Spark"

> **Histórico do conceito original:** a fonte vigente é o [GDD 5.0](game_design_document.md); não implementar regras, monetização ou escopo desta versão. O início da codificação está no [contrato do primeiro APK](INICIO_DESENVOLVIMENTO_ANDROID.md).
**Versão:** 3.0 (Deep Dive: Mecânica *Grand Cross Card Merge*, Universos Modulares & Monetização Expandida)  
**Gênero:** RPG de Cartas Tático Cooperativo (*Rank-Up Card Merge*) + Ficção Interativa Guiada por IA  
**Referências Core de Mecânica:** *The Seven Deadly Sins: Grand Cross (7DSGC)*, *Slay the Spire*, *It Takes Two*  
**Plataforma:** Mobile (iOS / Android - Orientação Vertical/Portrait)  
**Modo de Jogo:** Co-Op Síncrono para 2 Jogadores + Mestre de Jogo via IA Generativa  

---

## 1. Visão Geral e O "Pulo do Gato" ( Versão 3.0 )
**Unison Spark** combina a estrutura narrativa explosiva dos animes **Shonen** com a mecânica tática mais viciante dos RPGs mobile orientais — o sistema de **Fusão de Ranks de Cartas (*Skill Rank-Up*) consagrado por *The Seven Deadly Sins: Grand Cross (7DSGC)*** — elevado ao quadrado pelo **modo cooperativo de 2 jogadores** e uma **IA Generativa que adapta todo o universo do jogo ao cenário escolhido pela dupla**.

* **Mecânica Tática estilo *7DS Grand Cross* em Co-Op:** Em vez de apenas gastar mana, a mão dos dois jogadores forma uma **Trilha Tática**. Mover e juntar cartas iguais eleva o nível delas (**Rank 1 Bronze $\rightarrow$ Rank 2 Prata $\rightarrow$ Rank 3 Ouro**), desbloqueando efeitos devastadores e enchendo os **Orbes de Ultimate**.
* **Motor de Universos Modulares (*Shonen Multiverse Engine*):** A estrutura é sempre Shonen (rivalidade, superação, golpes épicos), mas a dupla escolhe o **Cenário Base (Background)** antes da partida: *Fantasia Medieval (estilo Nanatsu no Taizai)*, *Grande Era dos Piratas*, *Sci-Fi Cyber/Mecha*, *Academia de Super-Heróis* ou *Exorcistas Urbanos*.

---

## 2. Arquitetura de "Universos Modulares" (Temas e Cenários)
Para que o jogo tenha rejogabilidade infinita e um funil claro de monetização de conteúdo, separamos o **Chassi Matemático** da **Camada Semântica da IA (Skin & Lore)**.

### 2.1. Como o Background altera o Jogo na Prática
Quando a dupla seleciona um **Cenário (Background)** no lobby, três camadas mudam automaticamente:
1. **Diretriz do Mestre de IA (System Prompt):** Muda o vocabulário, os tipos de armadilhas, a personalidade dos NPCs e as regras de ambiente.
2. **Tradução Dinâmica de Cartas (*Thematic Reskin*):** Uma carta cujo chassi matemático é `[Ataque Físico Rank 1: 12 Dano]` muda de nome e visual conforme o universo:
   * **Fantasia Medieval:** *Golpe de Espada Sagrada* (Energia: Mana/Graça)
   * **Aventura Pirata:** *Corte de Sabre dos Mares* (Energia: Haki/Ambição)
   * **Sci-Fi / Mecha:** *Lâmina de Plasma Propulsora* (Energia: Reator Quântico)
   * **Super Poderes:** *Smash Impulsionado* (Energia: Individualidade/Plus Ultra)
3. **Itens e Relíquias Exclusivas do Cenário:** Cada cenário possui seu próprio pool de equipamentos e consumíveis (ex: *Cerveja de Vanya* no Medieval vs. *Fruta Mística do Mar* no Pirata vs. *Nanobots de Reparo* no Sci-Fi).

---

## 3. Game Design Sênior: O Sistema de Combate "Grand Cross Co-Op"

Inspirado diretamente na profundidade tática de *The Seven Deadly Sins: Grand Cross (7DSGC)*, substituímos o sistema genérico de mana por uma **Economia de Pontos de Ação (PA), Fusão de Ranks (Bronze/Prata/Ouro) e Orbes de Ultimate**.

### 3.1. A Trilha de Cartas e o *Skill Rank-Up* (Bronze $\rightarrow$ Prata $\rightarrow$ Ouro)
* **A Mão Compartilhada/Sincronizada:** Cada jogador possui uma grade de até **7 Slots de Cartas**.
* **Fusão Automática por Adjacência (*Card Merge*):**
  * Se duas cartas idênticas de **Rank 1 (Bronze - $\bigstar$)** ficam lado a lado (seja porque o jogador comprou assim, gastou $1\text{ PA}$ para arrastar uma carta, ou usou a carta que estava no meio delas), elas se fundem instantaneamente em uma carta **Rank 2 (Prata - $\bigstar\bigstar$)**.
  * Juntar duas cartas **Rank 2 (Prata)** gera uma carta **Rank 3 (Ouro - $\bigstar\bigstar\bigstar$)**.
* **Por que isso é genial (Lição do *7DSGC*):** Uma carta não ganha apenas mais dano ao subir para Prata ou Ouro; **ela ganha novas mecânicas!**:
  * **Exemplo (*Corte Flamejante*):**
    * $\bigstar$ **Rank 1 (Bronze):** Causa $15$ de dano físico/fogo. *(Apenas dano base)*
    * $\bigstar\bigstar$ **Rank 2 (Prata):** Causa $24$ de dano e aplica **Incendiar** ($+10\%$ de dano recebido pelo alvo por $2$ turnos, acumulável). *(Ganha Debuff!)*
    * $\bigstar\bigstar\bigstar$ **Rank 3 (Ouro):** Causa $40$ de dano, aplica **2x Incendiar** e **Remove Posturas/Escudos** do Boss antes de bater. *(Muda o rumo do turno!)*

### 3.2. Economia de Turno da Dupla (4 Pontos de Ação)
A cada turno, a dupla tem **4 Pontos de Ação (PA)** no total (2 PA do Jogador 1 + 2 PA do Jogador 2, podendo doar 1 PA para o amigo uma vez por partida):
* **O que consome $1\text{ PA}$:**
  1. **Jogar uma carta** no inimigo ou aliado.
  2. **Mover uma carta manualmente** na mão para forçar uma fusão Prata/Ouro.
  3. **Enviar uma carta para o Slot de Unison Raid (Ponte Co-Op):** O Jogador 1 pode arrastar uma carta sua para a borda do Jogador 2 para fundi-la com uma carta do mesmo tipo (ex: `Ataque Vermelho` + `Ataque Vermelho`)!

### 3.3. Medidor de Ultimate (*Ultimate Move Gauge* - 5 Orbes)
Assim como em *7DSGC*, as **Super Cartas (Ultimates)** não vêm no baralho normal para travar a mão. Elas só aparecem na mão quando o jogador preenche seus **5 Orbes de Ultimate**:
* **Jogar uma carta:** $+1\text{ Orbe}$.
* **Mover uma carta manualmente:** $+1\text{ Orbe}$.
* **Fundir duas cartas (Rank-Up):** $+1\text{ Orbe}$ extra! *(Ou seja: usar uma carta que faz as duas vizinhas se fundirem gera $+2\text{ Orbes}$ em uma única ação!)*
* **Combo Supremo (Unison Ultimate):** Se **ambos os jogadores** encherem os 5 Orbes e usarem suas Super Cartas no mesmo turno, a IA ativa a animação cinematográfica de **Unison Raid Supremo**, somando os efeitos e aplicando um modificador devastador de cenário.

---

## 4. Tipologia de Cartas (Cores de Ícone estilo *7DSGC*)
Para leitura instantânea na tela vertical do celular, toda carta possui um ícone de categoria claro no canto superior direito:

1. **🗡️ Carta de Ataque (Vermelha):** Foco em dano direto, crítico, perfuração ou execução.
2. **⚡ Carta de Debuff/Ataque com Efeito (Roxa):** Causa dano moderado + efeito negativo (*Congelar, Petrificar, Corrosão, Bloquear Cura, Reduzir Orbes do Boss*). No Rank 1 às vezes só dá dano; no Rank 2/3 ativa o controle!
3. **🛡️ Carta de Postura / Taunt (Azul):** Coloca o personagem em modo defensivo, provoca o Boss (*Taunt*) e ativa **Contra-Ataque (*Counter*)** toda vez que o Boss bate nele (essencial para o arquétipo Vanguarda).
4. **✨ Carta de Buff (Amarela):** Aumenta atributos da dupla, gera escudo de barreira ou **sobe o Rank das cartas do parceiro** (ex: estilo *Gowther* do 7DSGC — a carta mais amada em modo cooperativo!).
5. **💚 Carta de Recuperação (Verde):** Cura HP, purifica debuffs de queimadura/veneno e preenche Orbes de Ultimate.
6. **🔥 Super Carta / Ultimate (Dourada Especial):** Aparece no $6^\circ$ slot apenas quando os $5\text{ Orbes}$ estão cheios.

---

## 5. Exemplo Prático de Deck Balanceado no Sistema *Rank-Up* (Cenário: Fantasia Medieval)

### Personagem 1: Vanguarda Solar (Inspirado em Arquétipo Berserker/Paladino)
* **Passiva Única:** Recebe $+8\%$ de Ataque para cada Orbe de Ultimate cheio. No máximo de 5 Orbes, ignora $30\%$ da Defesa do Boss.

| Carta (Ícone) | $\bigstar$ Rank 1 (Bronze) | $\bigstar\bigstar$ Rank 2 (Prata) | $\bigstar\bigstar\bigstar$ Rank 3 (Ouro) |
| :--- | :--- | :--- | :--- |
| **🗡️ Corte Cruel** | Causa $16$ de Dano de Ponto de Explosão. | Causa $26$ de Dano e aplica *Chama Solar* ($-15\%$ Defesa). | Causa $45$ de Dano, aplica *2x Chama Solar* e **Remove Buffs** do Boss. |
| **🛡️ Postura do Leão** | Provoca (*Taunt*) por $1$ turno; reduz dano recebido em $20\%$. | Provoca por $2$ turnos; reduz dano em $35\%$ e **Contra-Ataca** causando $15$ de dano. | Provoca por $2$ turnos; **Imune a Debuffs** e Contra-Ataca causando $28$ de dano + $+1\text{ Orbe}$. |
| **🔥 ULTIMATE: Sol Cruel Absoluto** | *(Requer 5 Orbes)* Causa **$75$ de Dano Colossal** e derrete qualquer proteção de terreno. Se combinado com o Ultimate do parceiro (**Unison Raid**), sobe para **$120$ de Dano** + Atordoamento Total! |

### Personagem 2: Arcanista de Sinergia (Inspirado em Suporte Tático / Controle)
* **Passiva Única:** Se nenhum aliado sofrer dano de HP no turno (ex: absorvido por escudo ou inimigo congelado), a dupla ganha $+15\%$ de Sincronia e $+1\text{ Orbe}$ no início do próximo turno.

| Carta (Ícone) | $\bigstar$ Rank 1 (Bronze) | $\bigstar\bigstar$ Rank 2 (Prata) | $\bigstar\bigstar\bigstar$ Rank 3 (Ouro) |
| :--- | :--- | :--- | :--- |
| **⚡ Prisão de Gelo/Cristal** | Causa $14$ de Dano Mágico. *(Não congela no Rank 1!)* | **Congela** o alvo por $1$ turno (impede 1 ação do Boss). O próximo golpe nele dá $+20\%$ de dano. | **Congela Profundamente** ($1$ turno) e o próximo golpe que quebrar o gelo causa **$+50\%$ de Dano Crítico**! |
| **✨ Invasão Mental (Rank-Up)** | Concede $+15\%$ de Ataque ao parceiro por $1$ turno. | **Sobe o Rank ($\bigstar \rightarrow \bigstar\bigstar$)** de uma carta escolhida na mão do parceiro! | **Sobe o Rank de TODAS as cartas** na mão do parceiro e cura $15\text{ HP}$ de ambos! |
| **🔥 ULTIMATE: Reescrever Destino** | *(Requer 5 Orbes)* Causa **$55$ de Dano em Área**, remove **2 Orbes de Ultimate do Boss** e concede $25$ de Escudo para a dupla. |

---

## 6. Sistema de Itens, Relíquias Sagradas e "Comida de Taverna"
Para aprofundar o RPG e criar ganchos de progressão e monetização saudável (também inspirados em *7DSGC*):

1. **Prato Antes da Batalha (*Pre-Battle Meal*):**
   * Antes de iniciar o Episódio, os dois jogadores se encontram no Hub (uma Taverna no tema Medieval, um Navio Cozinha no tema Pirata, ou uma Cantina Espacial no Sci-Fi).
   * Um jogador pode cozinhar/ativar um prato que dá bônus para **ambos** na partida: *Torta de Maçã Dourada* (Começa com $+1\text{ Orbe}$ de Ultimate), *Assado de Dragão* ($+15\%$ de Ataque), *Pudim da Sorte* ($+20\%$ de chance de drop de pergaminho raro).
2. **Relíquias Sagradas / Equipamentos de Afinidade:**
   * Cada personagem tem **3 Slots de Relíquia** (Arma, Emblema e Artefato de Cenário).
   * As Relíquias alteram o comportamento das cartas com a IA! Exemplo: Equipar a *"Bainha do Trovão Antigo"* adiciona a tag `[Relâmpago]` em todas as cartas de espada do jogador, permitindo que a IA crie combos elétricos mesmo com cartas físicas básicas.

---

## 7. Product Design: UX/UI para o Sistema *Card Merge* em Co-Op

```
+-------------------------------------------------------+
| [BOSS: General Kael]  HP: 185/250  [Orbes: ●●●○○]     | <- Intenção do Boss + Orbes
| Tags de Cenário (Medieval): [Neve Eterna] [Muralha]   |
+-------------------------------------------------------+
|                                                       |
|      [ PAINEL DE MANGÁ / ANIMAÇÃO DINÂMICA IA ]       | <- Zona Visual (40%):
|   "A Invasão Mental brilha! A carta do seu parceiro   |    A IA narra a fusão e
|    evoluiu para RANK OURO (★★★)!"                     |    mostra o corte de câmera
|                                                       |
+-------------------------------------------------------+
|  FILA DE AÇÃO DO TURNO (4 Slots de PA da Dupla):      | <- Zona de Execução (15%):
|  [ 1. ✨Rank-Up(J2) ] -> [ 2. 🗡️Ouro★★★(J1) ] -> [3] [4]|    Ordem exata do combo!
+-------------------------------------------------------+
|  PARCEIRO: [HP 90] [Orbes: ●●●●○] (Cartas: ★★ | ★ | ★)| <- Visão compacta do Amigo
|-------------------------------------------------------|
|  SUA MÃO (Arraste para Fundir ou Jogar):              | <- Zona Tátil (45%):
|  +---------+  +---------+  +---------+  +-----------+ |
|  | 🗡️ ★★★  |  | 🛡️ ★★   |  | 🛡️ ★    |  | 🔥ULTIMATE| |
|  | OURO!   |  | PRATA   |  | BRONZE  |  | (5 Orbes) | |
|  | Corte   |  | Postura |  | Postura |  | Sol Cruel | |
|  +---------+  +---------+  +---------+  +-----------+ |
+-------------------------------------------------------+
```

### Decisões Críticas de Product Design:
* **Feedback Sensorial de Fusão (*The "Clink" Factor*):** Quando duas cartas se juntam para virar Prata ou Ouro, o celular vibra (*Haptic Feedback* nítido), uma moldura metálica prateada/dourada se quebra e reconstrói ao redor da carta, e o personagem solta uma fala curta (*"Agora vai doer!"*).
* **A "Fila de Sequência" (*Action Queue* de 4 Slots):** Como a ordem das cartas importa muito (ex: o Jogador 2 precisa jogar *Congelar Rank 2* **antes** do Jogador 1 bater com *Corte Rank 3* para ganhar $+50\%$ de dano), os dois montam a fila de 4 ações no centro da tela e veem a **Previsão de Sinergia** antes de apertar o botão **"EXECUTAR TURNO!"**.

---

## 8. Product Management: Economia e Monetização Expandida (Cenários, Super Cartas e Itens)

Com a adição de **Cenários Selecionáveis**, **Super Cartas (estilo Festival/Grand Cross)** e **Itens/Relíquias**, nosso modelo de negócio ganha **3 novos motores de receita de alto LTV (Lifetime Value)**, mantendo a regra de **Proteção Cooperativa** (onde um amigo nunca é impedido de jogar com o outro).

### 8.1. Monetização de Cenários ("Multiverse Story Packs")
* **Pool Gratuito Rotativo:** Todo jogador tem acesso gratuito ao cenário **Fantasia Medieval** + **1 Cenário em Rotação Semanal** (ex: nesta semana, *Sci-Fi Mecha* está grátis para todos).
* **Compra de Cenários Permanentes (*Scenario Boxes* — $\text{R\$ } 19,90$ ou inclusos no Passe da Dupla):**
  * Desbloqueia permanentemente um universo (ex: *Grande Era Pirata*, *Caçadores de Maldições Urbanas*, *Cyberpunk Shinobi*, *Mitologia Nórdica/Grega*).
  * **Regra Co-Op Amigável (*Host Sharing*):** Basta que **o criador da sala (1 dos 2 jogadores)** possua o Cenário para que os dois possam jogar juntos nele! Porém, apenas quem possui o cenário pode forjar e guardar as **Relíquias Exclusivas** daquele mundo no seu inventário permanente (criando o desejo orgânico para o segundo jogador também adquirir o pacote).

### 8.2. Monetização de Super Cartas e Arquétipos ("Festival Banners" Éticos)
Inspirado no sucesso comercial do *Festival* de *7DS Grand Cross*, mas adaptado para **Co-Op sem Pay-to-Win tóxico**:
* **Pergaminhos de Super Ação (*Ultimate Scrolls* & *Festival Cards*):**
  * Lançamento mensal de novas **Super Cartas Temáticas** com mecânicas únicas de combinação (ex: *Super Carta de Festival: "Eclipse Dimensional Duplo"* ou *"Bomba Espiritual Planetária"*).
  * **Duplicatas Evoluem o Ultimate ($1/6$ até $6/6$):** Assim como no *7DSGC*, conseguir cópias de uma Super Carta aumenta o efeito secundário dela ou reduz o requisito de Orbes em momentos críticos (ou libera o **Cut-in Animado Especial em Tela Cheia**).
  * **Mecânica de "Empréstimo de Dupla" (*Deck Link*):** Se o Jogador 1 tirou uma Super Carta nova de Festival, o Jogador 2 pode ativar a sinergia de *Unison Raid* com ela durante a partida! Isso transforma o jogador pagante (*Whale/Dolphin*) no **herói da dupla**, aumentando a satisfação de compra em vez de gerar inveja.

### 8.3. Monetização de Itens, Relíquias e Forja IA
1. **Materiais de Relíquia Sagrada (*Sacred Relics*):**
   * Jogadores obtêm materiais jogando Bosses difíceis, mas podem comprar **Pedras de Despertar Cosmético e Temático** para que a IA gere uma Relíquia personalizada com arte exclusiva e efeitos visuais de aura para o seu personagem.
2. **Suprimentos da Taverna (*Tavern Boosters*):**
   * Pacotes de ingredientes especiais que garantem buffs divertidos para a dupla na partida e dobram a recompensa de fragmentos de cartas no final do episódio.
3. **Tokens de "Re-Forja de IA" (*Master Blacksmith Tokens*):**
   * Quando o jogador cria uma carta personalizada na Forja de IA, ele tem $1$ geração gratuita por vitória. Se quiser testar novas artes, novos efeitos sonoros ou recalibrar as tags elementais da sua carta lendária, ele usa Tokens de Forja.

### 8.4. Resumo da Matriz de Receita do Produto

| Fonte de Receita | Tipo | Preço Alvo | Impacto na Retenção & Co-Op |
| :--- | :--- | :--- | :--- |
| **Passe da Dupla (*Buddy Pass*)** | Assinatura Mensal | $\text{R\$ } 24,90\text{/mês}$ | Retenção base; 1 assina e beneficia o parceiro de sessão. |
| **Pacotes de Cenário (*Backgrounds*)** | Expansão de Conteúdo | $\text{R\$ } 19,90$ (avulso) | Rejogabilidade massiva; a IA cria campanhas totalmente novas em cada tema. |
| **Banners de Super Cartas (*Festival*)** | Gacha c/ Pity Garantido | Gemas Estelares | Pico de receita mensal (estilo *7DSGC Festival*) com animações épicas de Ultimate. |
| **Relíquias & Forja IA** | Progressão & Customização | $\text{R\$ } 4,90\text{ a }\text{R\$ } 14,90$ | Personalização profunda do deck; o jogador é dono de uma carta única no mundo. |

---

## 9. Próximo Passo: Protótipo Jogável com *Card Merge (Bronze/Prata/Ouro)* + Escolha de Cenário!
Agora nosso design une a melhor mecânica de combate mobile do mercado (*7DSGC Rank-Up & Orbes*) com a magia da IA Generativa e escolha de universos.
* **Vamos construir o Protótipo Interativo (Passo 3)?** Posso gerar agora uma aplicação web/mobile jogável onde você escolhe o **Cenário (Medieval, Pirata, Sci-Fi ou Super-Heróis)**, vê as cartas mudarem de tema automaticamente, arrasta cartas iguais para **fundir de Bronze ($\bigstar$) para Prata ($\bigstar\bigstar$) e Ouro ($\bigstar\bigstar\bigstar$)**, enche os **5 Orbes de Ultimate** e dispara um **Unison Raid** cooperativo contra o Boss!


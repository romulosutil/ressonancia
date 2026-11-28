# Game Design Document (GDD) & Product Spec: Projeto Ressonância *(codinome; antigo "Unison Spark")*

> **Histórico congelado:** esta versão foi substituída pelo [GDD vigente 5.0](game_design_document.md) em 19/10/2026. Não implementar suas premissas antigas de IA apenas narradora, monetização exclusivamente cosmética, passiva fixa do Rhen ou cancelamento de Especial por redução de Carga. Para começar o app, leia o [contrato do primeiro APK](INICIO_DESENVOLVIMENTO_ANDROID.md). O restante deste arquivo preserva o registro anterior.
> **Atualização de direção em 19/10/2026:** o autor definiu um RPG simples com mestre de IA. O MVP começa com Rhen, Ilsa e seus conjuntos básicos; novos personagens e técnicas de anime vendidas como conteúdo jogável ficam para depois da validação. Consulte a [direção atual de produto](direcao_produto_mestre_ia.md). Essa visão de expansão ultrapassa as premissas abaixo de monetização apenas cosmética e IA restrita à narração complementar; as regras existentes permanecem como base, sujeita à integração da nova direção.

**Versão:** 4.0.3 (MVP Android; núcleo de fusão para dois, IA só em texto, sem gacha, regras fechadas para compra, plano, Carga e Centelhas)
**Gênero:** Roguelite tático de cartas cooperativo (*Fusão de Ranks*) com narração opcional por IA
**Plataforma do produto:** aplicativo **Android**, em retrato, distribuído pela Google Play no MVP. Papel, planilha e eventual build web/hot-seat são ferramentas internas de validação; não são canais de lançamento. iOS, PC/Steam e Discord Activity ficam fora do MVP.
**Modos:** co-op síncrono por convite com Android App Link · co-op assíncrono por turnos · solo com parceiro-bot (mesmo progresso nos três)
**Base:** GDD v3.0 (congelado) + parecer do Juiz (`analises/04-juiz.md`) + relatórios pessimista e de produto

> **Pitch:** roguelite tático de cartas para dois. Fundam cartas, passem cartas um para o outro e soltem juntos o golpe final.

---

## 0. Changelog

### 0.1. v3 → v4.0

| # | Área | v3.0 | v4.0 | Motivo |
|---|---|---|---|---|
| 1 | IA | Imagem gerada a cada turno; IA "muda regras de ambiente" e "cria combos" | IA só **narra em texto**, entre turnos, com modelo pequeno, desligável. Imagens saem de uma **biblioteca pré-gerada e curada**. Motor de regras determinístico | Custo (com imagem por turno, ~990% do passe de R$ 14,90; §8.5) e desync/exploits (Juiz §3.10 e §4) |
| 2 | Forja de IA | Cria cartas, efeitos e arte com prompt livre | **Removida.** Pós-MVP, só "Batismo de Golpe": nome e epíteto montados a partir de listas aprovadas, sem impacto mecânico | Juiz §4: grave; pessimista §3 |
| 3 | Modos | Co-op síncrono obrigatório | Co-op-first: síncrono, assíncrono (prazo de 24 h) e solo com bot | "Fatal para a retenção" (Juiz §4) |
| 4 | Monetização | Gacha *Festival*, duplicatas de poder, boosters pagos | Sem loot box, sem duplicatas, sem buffs pagos. Opção A (premium) ou B (F2P com passe de 2 assentos + cosméticos de venda direta), a decidir na Fase 2 | ECA Digital, art. 20; coerência com o "sem P2W" |
| 5 | Escopo | 5 universos, lançamento mensal | MVP com **1 universo original (Solvarra)**, 2 personagens, 5 episódios. Motor de universos vira arquitetura pós-MVP | Escopo de dev solo (Juiz P12) |
| 6 | Nomes | Termos de *7DS*, *One Piece*, *MHA*, *Fairy Tail* | Todos substituídos por termos originais (§3.4) | Risco de IP (Juiz P14) |
| 7 | Regras | Sem deck, compra, descarte, derrota ou timer; 3 contradições | Regras completas jogáveis no papel (§5) e quadro de contradições (§6) | Juiz P1 |
| 8 | Economia de turno | 4 PA da dupla (2 + 2), doação de PA, fila compartilhada | **3 PA por jogador** (variante de teste: 2), 1º movimento grátis, sem doação, planejamento simultâneo com pings | Profundidade e anti-quarterbacking |
| 9 | Ultimate | 5 orbes, ganhos ao jogar, mover e fundir (2–4 por turno) | **Centelhas só por fusão**, teto de +2 por turno, Golpe Supremo expira em 2 turnos | Supremo raro; Ressonância como clímax |
| 10 | Carta de suporte | Rank 3 promove a mão inteira do parceiro | Rank 3 promove **até 2 cartas**, 1 Elo de Inspiração por turno, e vai para o Exílio | Juiz P4 |
| 11 | Dano | Multiplicadores empilhando | Bônus **aditivos** com teto de +100% | Juiz P5 |

### 0.2. v4.0.1: correções da revisão (regras de compra, plano, Carga, Centelhas 8, etc.)

| # | Correção |
|---|---|
| 1 | **Compra** carta a carta, com fusão após cada compra (§5.2, §5.6) |
| 2 | **Plano** com marcador {carta, verbo, destino/alvo}; destino do Mover relativo a uma carta; redirecionamento de alvo morto; Elo de Inspiração sem alvo válido resolve sem efeito (§5.5, §5.6) |
| 3 | **Carga** de bosses e elites: começa em 0, +1 no fim do turno antes da rolagem; Especial cancelado → Carga 2; alvo do Especial = herói de pé com maior HP (§5.9). Exemplo do turno 4 refeito (§5.11, §11) |
| 4 | **Medidor de 8 Centelhas** (era 6); sem acúmulo no turno em que o Supremo é usado; KPI "Ressonância em 20–40% das lutas de Clímax"; métrica "frequência de turnos com +2" (§5.7, §12) |
| 5 | Ponte: marcador **Em trânsito**; pilha de dono misto devolve cada carta ao descarte do seu dono (§5.5) |
| 6 | Guarda de início de luta (Hidromel, Fivela) aplicada após o passo 1 do turno 1 (§9.3) |
| 7 | "Carta de Ataque" = só 🗡️; Grito de Guerra reescrito; Ponte Flamejante marcada como "(dano)" |
| 8 | Inimigos agem da esquerda para a direita; Caído não é alvo; Espinhos com duração (§5.9, §5.10) |
| 9 | Custos de IA recalculados com o passe a R$ 14,90 (R$ 11,32 líquido) e definição "partida = episódio" (§8.5) |
| 10 | Cartas voltam a ★ ao sair da grade; Exílio leva a pilha inteira; teto de bônus fixos +15 por carta; definições de Buff, Calmaria, Bênção e Chamuscar |
| 11 | Visão do parceiro (tipo + rank) registrada como desvio do Juiz, com A/B na Fase 0 (§6) |
| 12 | Nomes: codinome **Projeto Ressonância** (sai "Unison Spark"); cartas-ponte **Ponte Flamejante** / **Ponte Guardiã**; selo do bot **"Auto"**; pings unificados; universos futuros marcados como placeholder |
| 13 | Novos §9.4 "Fora do MVP" e Apêndice A "Primeiras 2 semanas" |

### 0.3. v4.0.2: fechamento dos quatro bloqueantes de combate

| Área | Decisão de regra | Critério de validação |
|---|---|---|
| Compra | A compra ocorre apenas no setup e no início do turno; cada carta física entra como ★, resolve a cascata inteira e só então se verifica a vaga seguinte. Sem cartas disponíveis, a grade pode começar com menos de 6 (§5.3). | Reproduzir a mesma sequência de compra com a mesma ordem de monte e descarte. |
| Plano | Cada ação aponta uma carta física específica (ou o slot U), um verbo e um destino/alvo tipado. A resolução e os casos de fusão, perda da carta, âncora inválida e alvo inválido são determinísticos (§5.5). | Dois jogadores recebem o mesmo resultado a partir do mesmo estado e planos confirmados. |
| Carga | Trilha limitada a 0–3; todos os ganhos do fim do turno ocorrem antes da revelação. Uma redução que tira a Carga de 3 cancela o Especial já anunciado, sem intenção substituta naquele turno (§5.9). | Testar o turno de chegada a 3, a redução após anúncio e o Especial cancelado por controle. |
| Centelhas | No máximo +1 por jogador por **ação** que causa uma ou mais fusões, ainda sob o teto de +2 por turno. Fusão de compra ou promoção não rende Centelha. O alvo de frequência do combo é hipótese para teste, não resultado observado (§5.4, §5.7, §12). | Medir +2 por jogador-turno elegível e Ressonância por luta de Clímax. |

### 0.4. v4.0.3: convergência para Android

O **aplicativo Android é o produto e o canal de lançamento do MVP**, qualquer que seja a monetização escolhida na Fase 2. A Fase 0 pode usar papel/hot-seat e a Fase 1 pode usar ferramentas web **internas** para testar regras ou servidor, mas os testes de aquisição, instalação, convite, retorno e retenção precisam ocorrer em builds Android antes do go de produto. O convite abre o app instalado; sem instalação, leva a uma página curta com instrução de instalar e **reabrir o link ou inserir o código da sala**. A primeira publicação usa a trilha de testes da Play antes da produção (§2, §10, §12).

---

## 1. Visão geral

**Projeto Ressonância** é um jogo de cartas tático por turnos para **duas pessoas**. Cada jogador controla um herói com sua própria grade de cartas. Cartas idênticas lado a lado se **fundem** e sobem de rank (★ Bronze → ★★ Prata → ★★★ Ouro), e cada rank **muda o que a carta faz**, não só o número. A dupla coopera de três formas:

1. **Promoção:** o suporte sobe o rank das cartas do parceiro, o momento "eu te deixei brilhar".
2. **Ponte:** um jogador envia uma **carta-ponte** para a grade do outro, onde ela se funde com a cópia idêntica do parceiro.
3. **Ressonância Dupla:** quando os dois soltam o Golpe Supremo no mesmo turno, o clímax raro da luta.

**O que fica do v3 (núcleo preservado pelo Juiz):** cartas que mudam de comportamento por rank; o suporte que promove o parceiro; a ponte co-op; o golpe conjunto como clímax raro; o chassi separado da pele temática; o acesso do convidado ao conteúdo do anfitrião como ferramenta de aquisição.

**Hipóteses que podem matar o projeto** (testadas nas Fases 0 e 1): **H1**, o merge co-op é divertido e tem profundidade; **H2**, as duplas voltam a jogar.

---

## 2. Modos de jogo

As regras de combate são **idênticas** nos três modos. Muda apenas quem controla cada herói e o ritmo do turno.

### 2.1. Co-op síncrono (convite Android)
* O anfitrião cria a sala no app e compartilha um **Android App Link HTTPS** e um **código curto de sala** (por exemplo, via WhatsApp). Com o app instalado, o link abre a sala no app. Sem o app, abre uma página simples de instalação; após instalar, o convidado **reabre o link ou digita o código**. O MVP não promete retomar automaticamente o convite depois da instalação e não oferece partida no navegador. O aplicativo é gratuito para **instalar** em ambos os modelos de monetização (§10); o convidado não precisa comprar para jogar com o anfitrião.
* O convite expira após a entrada ou ao fim da partida, não expõe dados pessoais e não concede direitos permanentes sobre conteúdo pago. O servidor valida sala, participantes, convite e posse do episódio; o link é apenas a porta de entrada. Referência de implementação: [Android App Links](https://developer.android.com/training/app-links/about).
* Planejamento simultâneo com **timer de 45 s** por turno. Quem não confirmar no prazo tem as ações não planejadas convertidas em "passar".
* Comunicação por **pings de intenção** (§5.6), sem chat livre no MVP.

### 2.2. Co-op assíncrono por turnos
* Cada jogador monta **a sua parte do plano no seu tempo**. O turno resolve quando os dois confirmam, com **prazo de 24 h** por turno.
* Ao abrir o jogo, o jogador vê o **replay** do último turno resolvido (animação local + linha de narração já gerada) e planeja o próximo.
* Notificação **push opt-in**: "Sua dupla confirmou. Falta você." e "O turno 6 foi resolvido". Se a permissão não for concedida ou a entrega falhar, o turno continua visível na caixa de entrada do app; a notificação nunca é requisito para resolver o turno.
* Até **3 partidas assíncronas** ativas por jogador.
* O mesmo par pode alternar entre síncrono e assíncrono no meio do episódio: se os dois estiverem online, a sala vira síncrona até um sair.

### 2.3. Solo com parceiro-bot
* O jogador escolhe o seu herói; o bot controla o outro, com a mesma informação que um humano teria (vê só o tipo e o rank das cartas do jogador, não nomes nem números) e as mesmas regras, sem trapaça.
* O bot emite e responde pings. É também o substituto quando alguém cai (§2.4).

**Heurística do bot (lista de prioridades, a primeira regra aplicável define cada ação):**

| Prioridade | Condição | Ação |
|---|---|---|
| 1 | Algum herói de pé com HP < 35% e há carta 💚 na grade | Curar o herói com menor HP% (ou reerguer um Caído) |
| 2 | A intenção de um inimigo causa ≥ 12 de dano a um alvo e há carta 🛡️ | Defender (Vanguarda: Provocar; Arcanista: Guarda no alvo da intenção) |
| 3 | Golpe Supremo aceso e (o parceiro pingou **Supremo pronto**, ou o Supremo expira neste turno, ou o inimigo está com ≤ 20% de HP) | Usar o Supremo |
| 4 | Existe um movimento que gera fusão | Usar o movimento grátis nele (ou 1 PA, se ainda for gerar Centelha abaixo do teto) |
| 5 | (Arcanista) Elo de Inspiração ★★/★★★ na grade e o parceiro tem carta 🗡️ ★ | Promover a carta 🗡️ ★ **mais à esquerda** da grade do parceiro |
| 6 | Há carta-ponte na grade e o parceiro tem a carta-ponte idêntica na 1ª posição da grade | Enviar pela ponte |
| 7 | Caso geral | Jogar a carta 🗡️/⚡ de maior rank; desempate pela que, ao sair, deixa duas cartas idênticas vizinhas |
| 8 | Pings do humano | **Curar** ou **Defender** → o bot não duplica (pula a regra 1 ou 2 neste turno). **Supremo pronto** → a regra 3 sobe para o topo. **Ponte** → o bot não move a sua carta-ponte para fora da 1ª posição. **Congelar** e **Atacar** → sem ajuste |

**Arquétipos do bot:** *Vanguarda* (Rhen) aplica a regra 2 com limiar 10 e prefere Provocar; *Arcanista* (Ilsa) sobe a regra 5 para a posição 3. A heurística é deliberadamente simples, legível e testável no papel (dá para "jogar o bot" seguindo a tabela).

### 2.4. Quando alguém cai no meio da partida
* **Síncrono:** app suspenso, troca de rede ou desconexão → o estado confirmado fica no servidor e há 30 s de tolerância dentro do turno. Se o jogador não voltar até o fim do timer, **o bot assume o herói** a partir do turno seguinte (selo **"Auto"** no retrato). Ao reabrir o app, o jogador recebe o estado da sala e retoma no início do próximo turno; comandos já confirmados não são enviados de novo.
* **Assíncrono:** prazo de 24 h expirado → o bot joga **aquele turno** pelo ausente e notifica. Após **3 turnos seguidos** jogados pelo bot, o jogador presente pode converter a partida em solo com bot.
* **Ninguém perde progresso por culpa do outro.** O jogador que ficou recebe as recompensas cheias. O que caiu recebe as recompensas se reconectar antes do fim da luta ou se tiver jogado pelo menos 50% dos turnos dela.
* Não há stamina nem energia: repetir uma luta perdida não custa nada.

### 2.5. Recompensas por modo

| Recompensa | Síncrono | Assíncrono | Solo + bot |
|---|---|---|---|
| Progresso de campanha (episódios, desbloqueio de cartas, Talismãs, pratos) | ✅ | ✅ | ✅ |
| Pó de Lasca (moeda de jogo, só para cosméticos) | 100% | 100% | 100% |
| **Laço da Dupla** (trilha de afinidade com aquela pessoa: títulos, molduras, variações da animação de Ressonância) | ✅ | ✅ | ❌ |
| Conquistas "Ressonância com amigo" | ✅ | ✅ | ❌ |

O co-op recebe **só recompensas cosméticas e sociais extras**. Poder e progresso são iguais nos três modos.

**Acesso de campanha pelo anfitrião:** o convidado pode jogar qualquer episódio que o anfitrião já tenha liberado. Ao vencer, guarda progresso e recompensas. No modelo premium, esse progresso **não desbloqueia acesso solo permanente** ao episódio pago: o convidado pode revê-lo com um anfitrião habilitado ou comprar seu próprio desbloqueio (§10). No modelo F2P, a campanha base é livre para ambos.

### 2.6. Critérios de aceite do aplicativo Android
* **Instalação e convite:** build instalada pela trilha de teste da Play; link abre a sala no app instalado; sem app, a página explica instalação e preserva um **código de sala copiável**. Reabrir o link ou informar o código após instalar entra na mesma sala válida.
* **Continuidade:** suspender, fechar ou trocar de rede durante o planejamento não duplica ações; ao voltar, o app recupera estado confirmado, timer/expiração e replay do servidor. Testar também a reconexão após o bot assumir.
* **Assíncrono:** o turno conclui com os dois planos confirmados mesmo se o app estiver fechado; a recusa da permissão de push não bloqueia a partida.
* **Conta e direitos:** antes do teste fechado da Fase 2, definir como o perfil é recuperado após reinstalação e como compras são restauradas/vinculadas ao perfil. O direito do anfitrião é validado pelo servidor; o convidado não recebe a licença permanentemente.
* **Interação:** plano completo pode ser montado por toque, sem depender de arrastar; confirmar mostra verbo e alvo de cada ação; leitor de tela e texto ampliado preservam as escolhas.

---

## 3. O universo do MVP: **Solvarra**

### 3.1. Tom
Fantasia medieval **luminosa e otimista**, de shonen clássico: amizade, rivalidade, superação, golpes gritados com nome. Humor leve, sem sangue (alvo de classificação 10+/12; ver decisão pendente sobre faixa etária). Cores quentes (âmbar, cobre, branco-solar) contra a cinza dos inimigos.

### 3.2. Lore curto
Há cem anos, o **Sino do Alvorecer**, que mantinha o céu de Solvarra aberto, rachou. Suas **Lascas** caíram sobre o continente e transformaram animais, soldados e lembranças em **Ecos**: criaturas de cinza que repetem para sempre o pior momento de quem foram.

Algumas pessoas nascem com uma **Faísca**, uma chama interior que reage às Lascas. Sozinha, a Faísca é instável. Mas quando dois Portadores lutam lado a lado e confiam um no outro, suas Faíscas **ressoam** e queimam mais alto do que qualquer uma das duas. A **Ordem do Elo** forma esses Portadores sempre em duplas.

A campanha do MVP acompanha uma dupla recém-formada da Ordem, que sai da Taverna do Elo para deter **Kael, General das Cinzas**, e descobre que ele serve a **Vossára, a Coroa Partida**, que quer reunir as Lascas para silenciar o Sino de vez.

### 3.3. Heróis do MVP

| Herói | Arquétipo | HP | Fantasia |
|---|---|---|---|
| **Rhen Solbrand** | Vanguarda Solar (atacante/tanque) | 80 | Ferreiro impulsivo cuja Faísca vira lâmina de brasa. Grita antes de cada golpe |
| **Ilsa Marévia** | Arcanista Mental (suporte/controle) | 60 | Estudiosa calma da Ordem que lê as Faíscas alheias e as faz queimar mais forte |

### 3.4. Glossário de termos originais (substituições de IP)

| Termo do v3 | Origem | Termo no v4 |
|---|---|---|
| Unison Raid / Unison Raid Supremo / Unison Ultimate | *Fairy Tail* | **Ressonância Dupla** |
| "Unison Spark" (nome do projeto) | Ecoa "Unison Raid"; marca não verificada | **Projeto Ressonância** (codinome interno; nome público pendente, §13) |
| Grand Cross Card Merge / "estilo 7DSGC" | *7DS Grand Cross* (Netmarble) | **Fusão de Ranks** |
| Orbes de Ultimate / Ultimate Move Gauge | *7DS Grand Cross* | **Centelhas** / Medidor de Centelhas |
| Super Carta / Ultimate | *7DS Grand Cross* | **Golpe Supremo** |
| Relíquias Sagradas | *7DS* (Holy Relics) | **Talismãs** |
| Festival / Banners de Super Cartas | *7DS Grand Cross* | **Removido** (sem gacha) |
| Gowther / "estilo Gowther" | *Nanatsu no Taizai* | **Arcanista Mental** (Ilsa Marévia) |
| Invasão Mental | Associada a Gowther | **Elo de Inspiração** |
| Cerveja de Vanya | *Nanatsu no Taizai* | **Hidromel da Taverna** |
| Fantasia Medieval "estilo Nanatsu no Taizai" | Kodansha | **Solvarra** (universo original) |
| General Kael (genérico) | — | Mantido como **Kael, General das Cinzas** |
| "Sincronia" (+15%) | Termo sem definição | Removido |

**Universos futuros — placeholder interno, sujeito a parecer de IP.** Os termos abaixo foram sugeridos pelo Juiz só para tirar os nomes originais do documento. Vários ainda transpõem a obra de origem quase 1:1 e **não devem ir a público** sem parecer jurídico.

| Termo do v3 | Origem | Placeholder interno |
|---|---|---|
| Haki / Ambição | *One Piece* | Vontade das Marés |
| Fruta Mística do Mar | *One Piece* | Fruto Abissal |
| Grande Era dos Piratas | *One Piece* | Era das Velas Livres |
| Individualidade / Plus Ultra | *My Hero Academia* | Dom |
| Smash Impulsionado | *My Hero Academia* | Impacto Heroico |
| Academia de Super-Heróis | *My Hero Academia* | Academia de Dons |
| Cyberpunk Shinobi | Marca da CD Projekt | Neon Shinobi |

Nomes internos de referência (como "7DS") ficam **apenas** nesta seção, no changelog e nas Referências de design (§14), nunca em texto de jogo, loja ou material público.

---

## 4. Tipologia de cartas

Cada carta tem um ícone e uma cor no canto superior direito, legíveis em retrato:

| Ícone | Cor | Tipo | Função |
|---|---|---|---|
| 🗡️ | Vermelha | **Ataque** | Dano direto, perfuração, área |
| ⚡ | Roxa | Controle | Dano moderado + efeito negativo (Congelar, Enfraquecer, Chamuscar). No ★ quase sempre só dá dano; o controle aparece no ★★/★★★ |
| 🛡️ | Azul | Postura/Guarda | Provocar, Guarda, contra-ataque |
| ✨ | Amarela | Inspiração | Buff e **promoção de rank** das cartas do parceiro |
| 💚 | Verde | Recuperação | Cura, purificação, reerguer aliado caído |
| 🔗 | Branca com borda dupla | Carta-ponte | Existe nos dois decks; pode ser enviada ao parceiro |
| 🔥 | Dourada | Golpe Supremo | Fica no slot fixo **U**, fora da grade |

**Definições usadas em todo o documento:**
* **Carta de Ataque** = carta 🗡️. As cartas 🔗 e ⚡ **não** recebem bônus "de Ataque" (passiva do Rhen, Assado, Grito ★★★, Elo de Inspiração ★).
* **Carta de dano** = qualquer carta que cause dano (🗡️, ⚡ ou 🔗). Só recebe bônus quando o efeito diz "carta de dano".
* **Buff** = Guarda ou qualquer status positivo (Provocar, imunidade, contra-ataque, bônus de dano pendente).

---

## 5. Regras completas do combate (jogáveis no papel)

### 5.1. Componentes
* Por jogador: 1 ficha de herói (HP, passiva), 12 cartas de deck, 1 carta de Golpe Supremo, 1 trilha de Centelhas (0–8), 3 fichas de PA, 1 ficha de "movimento grátis", marcadores de rank (★, ★★, ★★★), marcadores de plano (M, 1, 2, 3), marcadores *Inspirada* e *Em trânsito*.
* Compartilhado: fichas dos inimigos (dispostas da esquerda para a direita), 1d6, tabelas de intenção, trilha de Carga (0–3) para bosses e elites, marcadores de status, ficha de **Iniciativa**, 6 cartas de ping (**Atacar, Defender, Curar, Congelar, Ponte, Supremo pronto**).

### 5.2. Setup
1. **Montar o deck (12 cartas):** cada jogador escolhe **3 cartas pessoais** da sua coleção × 3 cópias = 9, mais **3 cópias da carta-ponte** escolhida pela dupla (a mesma para os dois) = **12 cartas**.
2. Embaralhar e **comprar até a grade ter 6 posições**, seguindo a regra de compra (§5.3); pilhas fundidas ocupam uma posição. A 1ª posição (a mais à esquerda) é a **borda da ponte**.
3. As fusões que acontecem durante a compra são **fusões de compra** e **não** geram Centelha.
4. Centelhas em 0 **antes dos efeitos de início de luta** (a Pena do Alvorecer então dá +2 ao portador); Carga de bosses e elites em 0. HP conforme a ficha (carrega entre as lutas do mesmo episódio).
5. Quem tem menos HP máximo recebe a ficha de Iniciativa (no MVP, Ilsa).
6. Cada inimigo rola (ou lê no seu ciclo) a primeira intenção e a revela.

### 5.3. A grade e a compra
* Cada jogador tem uma **grade própria de 6 posições**, em linha. Não existe mão compartilhada.
* Quando uma carta sai da grade (jogada, enviada ou absorvida numa fusão), as cartas à direita **deslizam para a esquerda** e fecham o buraco.
* **Quando comprar:** somente no setup e uma vez no início de cada turno, depois de retirar *Inspirada*. A compra repõe a grade até **6 pilhas/posições**, não até 6 cartas físicas; ela não acontece imediatamente quando uma carta é jogada ou enviada. Se a grade já tiver 6 ou mais posições, não compre.
* **Procedimento de compra:** compre **1 carta física por vez** do topo do monte do próprio jogador, sempre como ★, e coloque-a à direita da última pilha da sua grade. Resolva todas as fusões possíveis, com cascatas, antes de decidir se precisa da próxima carta. Repita enquanto houver menos de 6 posições e cartas disponíveis. Se o monte acabar, embaralhe o próprio descarte uma vez para formar o novo monte e continue; se monte e descarte estiverem vazios, pare, mesmo com menos de 6 posições. Cartas na grade do parceiro ou no Exílio não entram nesse embaralhamento.
* A grade pode passar temporariamente de 6 posições por causa da ponte; cada posição excedente fica acessível às ações normais, salvo *Em trânsito*. No fim do turno, após o descarte livre, escolha e descarte pilhas até restarem no máximo 6 posições. A compra seguinte só ocorrerá no próximo início de turno.
* **Toda carta física volta a ★ ao sair da grade.** Ao jogar ou descartar uma pilha fundida, remova o marcador de rank e mande todas as cartas físicas da pilha, separadas como ★, ao descarte **de seus respectivos donos**. Só a regra expressa do Elo ★★★ manda a pilha ao Exílio. Uma pilha com cartas de dois donos segue a mesma separação.

### 5.4. Fusão de ranks
* Duas cartas **idênticas** (mesmo nome) e **adjacentes** fundem-se automaticamente na posição da esquerda.
* Valor de rank: Bronze = 1, Prata = 2, Ouro = 3. **Rank resultante = mín(3, rank A + rank B).** Ou seja: ★+★ = ★★; ★★+★ = ★★★; ★★+★★ = ★★★. Uma carta ★★★ **não se funde** mais.
* Após cada fusão, verifica-se de novo a carta resultante contra as vizinhas (**cascata**). Havendo mais de um par, resolve-se da esquerda para a direita.
* No papel: as cartas fundidas ficam **empilhadas**, com o marcador de rank por cima.
* **Centelhas por ação de fusão:** uma ação resolvida (movimento grátis, mover pago, jogar ou ponte) que cause **uma ou mais fusões** rende **no máximo +1 Centelha por jogador**, mesmo se houver cascata de duas ou mais fusões. Em fusão normal, recebe o dono da grade; na **Ressonância de Ponte**, recebem o emissor e o receptor, +1 para cada um. Se a ponte causar cascata na grade receptora, ninguém recebe Centelha adicional por essa mesma ação. Fusões de compra dão 0. **Teto global: +2 Centelhas por jogador por turno**, contando a passiva de Ilsa e qualquer outra fonte recebida durante o turno.
* Jogar, mover ou curar **não** dá Centelha por si só. **Centelha só vem de fusão** (exceções documentadas: a passiva de Ilsa, que conta no teto, e o Talismã Pena do Alvorecer, que vale só no início da luta).
* **Cartas promovidas** (Elo de Inspiração) recebem o marcador *Inspirada* e não fundem no turno da promoção; no início do turno seguinte o marcador sai e a fusão, se houver, é tratada como fusão de compra (0 Centelha).

### 5.5. Pontos de Ação, ações e o plano
Cada jogador tem **3 PA por turno** (variante de teste: **2 PA**, comparada na Fase 0). PA não acumula nem pode ser doado.

| Ação | Custo | Efeito |
|---|---|---|
| **Movimento grátis** | 0 (1 por turno) | Retira 1 carta da grade e a reinsere **à direita de outra carta** da sua grade (ou "no início", antes da 1ª). Resolve antes das ações pagas |
| **Mover** | 1 PA | Igual ao movimento grátis |
| **Jogar carta** | 1 PA | Resolve o efeito do rank atual no alvo marcado; a pilha sai da grade (§5.3) |
| **Enviar pela ponte** | 1 PA | Só cartas-ponte 🔗. A pilha vai para a **1ª posição** da grade do parceiro, empurrando as outras para a direita. Se ficar adjacente à carta-ponte idêntica do parceiro, funde (**Ressonância de Ponte**): **+1 Centelha para cada jogador** (nos tetos de §5.4); cascatas dessa ação não geram mais Centelhas. A pilha enviada, ou a resultante se fundir, recebe **Em trânsito** até o fim do turno: não pode ser jogada, movida nem reenviada. Quando sair da grade, cada carta física volta ao descarte do seu dono |
| **Golpe Supremo** | 1 PA | Só se o slot U estiver aceso (§5.7) |
| **Descarte livre** | 0 (fim do turno) | Cada jogador pode descartar 1 carta da grade |

**O plano.** Cada marcador M, 1, 2 ou 3 guarda **{origem, verbo, destino/alvo}**. A origem é a **carta física específica** apontada no planejamento, mesmo que haja cópias com o mesmo nome, ou o slot **U** para o Supremo. Verbos possíveis: **mover**, **jogar**, **ponte**, **supremo** e **passar**; promover e curar são efeitos de **jogar**, não verbos adicionais. O destino é uma âncora física (mover), o parceiro (ponte), um herói/carta física/inimigo (jogar) ou um inimigo principal (supremo). *Passar* não tem origem nem destino. M só aceita mover ou passar; 1–3 aceitam qualquer verbo pago ou passar. Exemplo: *{Postura física da 2ª posição, mover, à direita da Postura física da 5ª posição}*; *{Corte físico da 1ª posição, jogar, Kael}*.
* **Confirmação:** o plano fixa origem, verbo e destino/alvo antes da revelação; não se pode alterar a ação após ver o plano do parceiro. Cada marcador refere uma carta física ou um alvo físico identificável, nunca apenas um nome ou uma posição mutável. Se o jogador não preencher um marcador até o prazo, ele vira *passar*. Um PA só é gasto quando o respectivo marcador pago é resolvido; *passar* não gasta PA.
* **Mover:** retira a pilha que contém a origem e a reinsere no início ou **à direita da pilha que contém a carta âncora**, nunca num índice de posição. Se a âncora foi absorvida, vale a pilha resultante; se saiu da grade, reinsira no fim. Se origem e âncora acabaram na mesma pilha, o movimento não muda a grade e consome o marcador/PA. Âncora igual à origem não pode ser escolhida no planejamento. A fusão é verificada depois da reinserção.
* **Origem alterada:** se a carta física da origem foi absorvida em fusão, a ação usa a pilha resultante e seu rank **atual**. Se duas origens planejadas acabam na mesma pilha, a primeira ação a resolvê-la usa a pilha; a segunda só a usa se a pilha ainda estiver na grade. Se a origem saiu da grade, mudou para a grade do parceiro, está *Em trânsito* ou deixou de satisfazer o verbo (por exemplo, *ponte* numa carta que não é 🔗), a ação falha sem efeito e o PA correspondente é gasto.
* **Alvo:** se um inimigo marcado morreu antes da ação, escolha o primeiro inimigo vivo **à direita da posição original**, voltando à esquerda se necessário. Se não houver inimigos vivos, a vitória encerra a resolução. Para um efeito que exige herói ou carta específica, não há redirecionamento automático: alvo ausente ou incompatível faz o efeito falhar, com a carta descartada e o PA gasto. Ações de área mantêm o alvo principal marcado apenas para efeitos que o exigem, como Ressonância Dupla.
* **Rank alterado:** resolva o texto do rank vigente quando a carta for jogada. Se ele passar a exigir outro tipo de alvo, um alvo incompatível faz o efeito falhar, sem escolha posterior. **Elo de Inspiração** ★★/★★★ mira uma ou duas cartas físicas especificadas na grade do parceiro; cada promoção inválida (carta ausente, em trânsito ou já ★★★) é ignorada, sem substituto, e a pilha do Elo sai da grade normalmente. No ★, o Elo não promove: seu alvo é o parceiro, para o bônus à próxima carta de Ataque 🗡️ dele.

### 5.6. Ordem do turno
1. **Início:** expiram a Guarda dos heróis e os status com duração encerrada. Acendem os slots U dos heróis que alcançaram o limiar **até o fim do turno anterior**. Aplica-se a passiva de Ilsa (não no turno 1; Centelha ganha agora só pode acender U no próximo turno). Saem os marcadores *Inspirada* (fusões resultantes = fusões de compra). Cada jogador **compra pela regra de compra** (§5.3) até ter 6 posições.
2. **Intenções:** cada inimigo já revelou a sua (tipo, valor e alvo). Elas ficam visíveis durante todo o planejamento.
3. **Planejamento simultâneo** (45 s no síncrono; até 24 h no assíncrono): cada jogador coloca, em segredo, os marcadores do plano (§5.5). Cada jogador vê da grade do parceiro **só o tipo (cor) e o rank**, não o nome nem os números (desvio registrado no §6, item 17). Cada um pode exibir **até 2 pings** de **Atacar, Defender, Curar, Congelar, Ponte, Supremo pronto** (cada ping anuncia o que *quem pingou* vai fazer). Ninguém mexe no plano do outro.
4. **Revelação e resolução**, alternada: M de quem tem a Iniciativa → M do outro → ação 1 de quem tem a Iniciativa → ação 1 do outro → ação 2 → ação 2 → ação 3 → ação 3. Aplicam-se as regras do plano (§5.5). Fusões são verificadas após cada ação. Se a luta terminar antes do último marcador, os demais não são resolvidos.
5. **Ressonância Dupla:** se os dois jogadores usaram o Golpe Supremo neste turno, ela dispara logo após o segundo Supremo (§5.7).
6. **Inimigos agem, da esquerda para a direita:** cada um executa sua intenção, salvo se estiver Congelado/Atordoado.
7. **Fim do turno:** status com duração por turno contam −1; descarte livre; quem tem mais de 6 **posições** descarta pilhas até 6; saem os marcadores *Em trânsito*; a Iniciativa passa para o outro jogador. Se a luta continua, aplicam-se todos os ganhos de Carga do fim do turno (§5.9) e cada inimigo revela a próxima intenção; a narração do turno é solicitada (§8), sem bloquear nada.

### 5.7. Golpe Supremo e Ressonância Dupla
* O **Medidor de Centelhas** vai de 0 a **8**. Ao chegar a 8, o Golpe Supremo acende no **slot U** no início do turno seguinte (o parceiro vê o ícone "Supremo pronto").
* Sem efeitos de início de luta que concedam Centelhas, o Supremo acende **no turno 5, no mínimo** (4 turnos de acúmulo a partir do 0). Com a **Pena do Alvorecer** (+2 só no setup), o portador pode acender no **turno 4**. Como há só uma Pena por dupla, esse atalho isolado não antecipa a primeira Ressonância Dupla para antes do turno 5. A Bênção que reduz o limiar para 7 também é uma exceção explícita.
* Enquanto o slot U está aceso, o medidor **não acumula** (o excedente se perde).
* O Supremo fica disponível **no turno em que acende e no seguinte**. Se não for usado até o fim desse segundo turno, ele se dissipa e o medidor volta para **4**.
* Ao usar o Supremo, o medidor volta a 0 e **não acumula Centelhas no resto desse turno**.
* **Ressonância Dupla:** os dois Supremos resolvem normalmente e, em seguida: **+30 de dano fixo** ao alvo principal (não afetado por bônus) e **Atordoar** o alvo (cancela a intenção deste turno), ignorando a Resistência a controle. Depois, o alvo fica com Resistência por 2 turnos.
* **Meta de design, ainda não medida:** nas lutas de Clímax de 7–9 turnos, buscar a primeira disponibilidade de U entre os turnos **6 e 8** para o jogador mediano e **Ressonância Dupla em 20–40% das lutas**. O ganho de **+2 em 20–35% dos jogadores-turno elegíveis** é o indicador de cadência: elegível significa herói de pé, slot U apagado e turno iniciado com medidor abaixo do limiar. Registrar separadamente as partidas com Pena, Bênção de 7 e bot. A janela de 2 turnos e a Ressonância de Ponte permitem coordenar a dupla; os números são alvos de playtest, não resultados garantidos pela regra. A Fase 0 só aprova a cadência quando ambos os indicadores estiverem dentro da faixa; se +2 for frequente demais, reduzir primeiro a recompensa da **ponte para o emissor** em uma variante A/B, preservando o ganho do receptor e o teto por ação. Nenhum ajuste vira regra-base sem teste.

### 5.8. Cálculo de dano e status
**Dano final = (base do rank + bônus fixos) × (1 + soma dos bônus %)**, arredondado para baixo, com dois tetos:
* **Bônus fixos somados ≤ +15 por carta** (ex.: passiva do Rhen +12 com Grito ★★★ +6 = 18 → conta +15). Condicionais impressos na própria carta (ex.: "+10 se o alvo estiver Congelado") fazem parte da base.
* **Soma dos bônus % ≤ +100%.**

A Guarda do alvo absorve primeiro; o restante sai do HP. As reduções de dano recebido (Posturas) também são somadas, com teto de −60%.

| Status | Efeito | Duração |
|---|---|---|
| **Guarda** | Absorve dano | Heróis: até o início do próximo turno. Inimigos: até ser removida ou consumida |
| **Provocar** | Os inimigos miram obrigatoriamente esse herói | Até o fim do turno indicado |
| **Chamuscar** | +10% de dano recebido por acúmulo (máx. 3 = +30%) | 2 turnos; um novo Chamuscar **renova** a duração para 2 turnos |
| **Estilhaçar** | A próxima carta de Ataque 🗡️ no alvo recebe +50% | Até ser consumido |
| **Congelar / Atordoar** | Cancela a próxima intenção do alvo | 1 intenção |
| **Resistência** | Imune a Congelar/Atordoar (exceto Ressonância Dupla) | 2 turnos, ganha após sofrer controle |
| **Enfraquecer** | −X de dano fixo em cada golpe do alvo | Indicada na carta |
| **Fuligem** | O herói perde o movimento grátis no próximo turno | 1 turno |
| **Espinhos** | O inimigo contra-ataca 4 a cada golpe recebido | Até a próxima intenção desse inimigo |
| **Caído** | HP 0: não age, a grade congela; pode pingar; **não é alvo** | Até ser curado ou a luta acabar |

### 5.9. Inimigos e IA do boss (determinística)
* **Nenhum inimigo é controlado por LLM.** Inimigos comuns seguem um **ciclo fixo** de intenções. Bosses e elites usam **1d6 numa tabela de intenções**, com duas regras: não repetir a mesma intenção duas vezes seguidas (rolar de novo) e respeitar a **Carga**.
* **Ordem:** os inimigos agem **da esquerda para a direita**.
* **Carga (bosses e elites):** cada inimigo tem sua própria trilha, que começa em **0** e nunca sai de **0–3**; todo ganho além de 3 é perdido e toda redução além de 0 para em 0. No fim de cada turno em que a luta continua, aplique **+1 Carga** a cada boss/elite vivo e depois todos os bônus adicionais da fase, nessa ordem, **antes** de determinar as novas intenções. Ganhos por intenções normais resolvidas durante o turno são aplicados imediatamente, com o mesmo limite.
* **Revelação:** depois dos ganhos de fim de turno, quem está em **Carga 3 revela o Golpe Especial sem rolar dado**. Com Carga 0–2, role 1d6 e aplique a regra de não repetir a última intenção normal; o Especial não conta nessa comparação. A intenção revelada e seus números ficam fixos durante o planejamento. Na abertura da luta, todos começam em 0 e rolam uma intenção normal.
* **Resolução do Especial:** se o inimigo ainda está em Carga 3 quando sua ação chega e não foi controlado, executa o Especial e **zera a Carga**. Se **Congelar/Atordoar/Ressonância** cancela o Especial, ele não age e a Carga passa de 3 para **2**; o +1 de fim de turno poderá fazê-lo anunciar Especial de novo. Se uma carta reduz a Carga de 3 para **2 ou menos depois do anúncio**, o Especial é **cancelado imediatamente**, sem substituição por uma intenção normal naquele turno; mantém-se a Carga reduzida, e não há queda adicional para 2 no momento da ação. Se a Carga já havia caído antes de o controle cancelar a intenção, vale só a redução aplicada pela carta; **Congelar/Atordoar aplicado neste turno ainda é consumido na janela da ação inimiga**, sem cancelar a intenção do turno seguinte. Reduzir Carga sem cruzar de 3 para menos de 3 não cancela uma intenção normal. Se o inimigo morre, sua intenção não resolve.
* **Alvo anunciado:** ao revelar uma intenção de alvo único, fixe o herói de pé indicado **naquele momento**; para maior/menor HP, empate é decidido pela **Iniciativa** (o herói com a ficha é escolhido). O **Golpe Especial mira o herói de pé com maior HP no anúncio**. O alvo permanece visível e não muda apenas porque seu HP mudou durante as ações dos jogadores. **Provocar** ativo no momento da ação inimiga substitui o alvo único anunciado; se o alvo caiu, use o outro herói de pé. Herói Caído nunca é alvo e **"ambos" significa os heróis de pé**. Se ninguém estiver de pé, a derrota já ocorreu.
* **Fúria:** a partir do turno 10 de uma luta, os inimigos ganham +4 de dano em todas as intenções, cumulativo a cada turno (relógio suave contra lutas infinitas).
* No digital, a rolagem usa RNG com **seed por partida**: o mesmo log reproduz a mesma luta (replays, depuração, assíncrono).

**Boss 1: Kael, General das Cinzas** · HP 340 · Fase 2 ao chegar a 170 HP

| 1d6 | Intenção | Efeito |
|---|---|---|
| 1–2 | Lâmina Cinzenta | 12 de dano no herói com maior HP atual |
| 3 | Varredura | 7 de dano em ambos |
| 4 | Muralha de Cinzas | Ganha 15 de Guarda |
| 5 | Brasa Fria | 6 de dano + Fuligem no herói com menor HP |
| 6 | Carga Dobrada | +1 Carga extra e 5 de dano no herói com menor HP |
| Carga 3 | **Juízo das Cinzas** | 18 de dano no alvo + 8 no outro herói de pé; zera a Carga |
| Fase 2 | — | +3 de dano em todas as intenções; Muralha passa a dar 20 de Guarda e 4 de dano em ambos |

**Boss 2: Vossára, a Coroa Partida** · HP 460 · Fase 2 ao chegar a 230 HP

| 1d6 | Intenção | Efeito |
|---|---|---|
| 1–2 | Raio de Lasca | 14 de dano no herói com maior HP |
| 3 | Coro de Ecos | 8 de dano em ambos |
| 4 | Espelho Rachado | Ganha 12 de Guarda e remove 1 buff da dupla |
| 5 | Silêncio do Sino | A ponte custa 2 PA no próximo turno + 6 de dano em ambos |
| 6 | Atrair Lascas | +1 Carga e cura 15 |
| Carga 3 | **Coroa Partida** | 26 de dano no alvo + Chamuscar no outro herói de pé; zera a Carga |
| Fase 2 | — | Ganha +1 Carga extra a cada 2 turnos; Raio de Lasca passa a atingir ambos |

**Inimigos comuns e elites (6)**

| Inimigo | Tipo | HP | Ciclo / tabela |
|---|---|---|---|
| Eco-Lobo | Comum | 35 | Mordida 6 → Mordida 6 → Uivo (+3 de dano permanente) |
| Sentinela de Lasca | Comum | 45 | Guarda 10 → Golpe 8 → Golpe 8 |
| Arauto Cinzento | Comum | 30 | Grito (dá +5 de Guarda aos aliados) → Dardo 7 no de menor HP |
| Espinho Errante | Comum | 40 | Espinhos (status, §5.8) → Corte 9 |
| Cavaleiro Oco | Elite | 120 | 1d6: 1–3 Lança 11 · 4 Guarda 15 · 5–6 Investida 7 em ambos; Carga 3: Execução 20 |
| Bruxa da Fuligem | Elite | 110 | 1d6: 1–2 Maldição 6 + Fuligem · 3–4 Chama 10 · 5 cura 12 · 6 +1 Carga; Carga 3: Chuva de Cinza 9 em ambos + Chamuscar |

### 5.10. Vitória e derrota
* **Vitória:** todos os inimigos da luta com HP 0.
* **Herói Caído:** com HP 0, o herói não age, a grade congela e ele deixa de ser alvo. Qualquer cura recebida o **reergue** com o HP curado e a grade intacta. Se a luta terminar com ele Caído, ele volta com 25% do HP máximo.
* **Derrota:** os dois heróis Caídos ao mesmo tempo. A dupla pode **repetir a luta** a partir do checkpoint (início da luta, com o HP que tinha). Sem custo, sem stamina.

### 5.11. Exemplo de turno numerado (Kael, turno 4)
**Estado no início do planejamento:** Rhen 63/80, 4 Centelhas (4 ganhas nesta luta), Iniciativa com Rhen. Ilsa 41/60, 3 Centelhas. Kael 212/340, Chamuscar ×1, Guarda 0, **Carga 3** (+1 no fim dos turnos 1, 2 e 3), então a intenção é **Juízo das Cinzas: 18 em Rhen (herói de pé com maior HP) + 8 em Ilsa**.
Grade do Rhen: [🗡 Corte Solar ★★] [🛡 Postura do Leão ★] [🗡 Corte Solar ★] [🔗 Ponte Flamejante ★] [🛡 Postura do Leão ★] [🗡 Investida Rubra ★]. Grade da Ilsa: [🔗 Ponte Flamejante ★] [⚡ Prisão de Cristal ★★] [✨ Elo de Inspiração ★★] ...
Pings: Ilsa **Congelar**, Rhen **Ponte**.

**Planos:** Rhen: M = {Postura física da 2ª posição, mover, à direita da Postura física da 5ª posição}; 1 = {Ponte Flamejante física, ponte, Ilsa}; 2 = {Corte Solar ★★ físico, jogar, Kael}; 3 = {Postura física da 5ª posição, jogar, si}. Ilsa: 1 = {Prisão de Cristal física, jogar, Kael}; 2 = {Elo de Inspiração físico, jogar, Investida Rubra física do Rhen}; 3 = {Véu Espelhado físico, jogar, Rhen}.

1. **M (Rhen, grátis):** a Postura sai da 2ª posição e entra à direita da outra Postura. Corte ★★ e Corte ★ ficam vizinhos e fundem em **Corte Solar ★★★**; as duas Posturas ficam vizinhas e fundem em ★★. As duas fusões nasceram da **mesma ação**, portanto Rhen ganha **só +1 Centelha → 5**. Grade: [Corte ★★★] [Ponte ★] [Postura ★★] [Investida ★].
2. **M (Ilsa, grátis):** não usa.
3. **Ação 1 (Rhen, 1 PA):** Ponte Flamejante ★ vai para a 1ª posição da Ilsa, ao lado da Ponte Flamejante ★ dela → funde em ★★ (**Ressonância de Ponte**: Rhen +1 → 6, agora no teto; Ilsa +1 → 4). A pilha recebe *Em trânsito* até o fim do turno.
4. **Ação 1 (Ilsa, 1 PA):** Prisão de Cristal ★★ em Kael: 10 × 1,10 (Chamuscar) = 11; Kael fica **Congelado**. Kael: 201.
5. **Ação 2 (Rhen, 1 PA):** a carta marcada (Corte ★★) foi absorvida: a ação usa o **Corte Solar ★★★**. Base 26 + passiva (6 Centelhas ganhas × 2 = +12, dentro do teto de +15) = 38; × 1,10 (Chamuscar) = 41. Remove a Guarda (0) e aplica Chamuscar ×2 (total 3, duração renovada). Kael: 160 → entra na **Fase 2**.
6. **Ação 2 (Ilsa, 1 PA):** Elo de Inspiração ★★ → a Investida Rubra ★ (carta física marcada) continua na grade e é ★: sobe para ★★ com o marcador *Inspirada*.
7. **Ação 3 (Rhen, 1 PA):** Postura do Leão ★★ (Provocar, −35%, contra-ataque 8). Planejada às cegas, acaba sobrando porque Kael foi congelado: é o custo real de planejar em simultâneo. **Ação 3 (Ilsa, 1 PA):** Véu Espelhado ★ em Rhen (8 de Guarda).
8. **Inimigo:** Congelado → o **Juízo das Cinzas é cancelado** e a Carga **cai para 2**. Kael ganha Resistência (2 turnos).
9. **Fim:** sai o *Em trânsito*; Iniciativa passa para Ilsa; Kael ganha +1 Carga → **3**, então anuncia **sem rolar** o Juízo das Cinzas do turno 5, agora na Fase 2 (21 + 11). Kael está com Resistência: a dupla não pode congelá-lo e precisa de Guarda/Provocar ou reduzir sua Carga antes da ação inimiga. Ninguém perdeu HP, então a Calmaria leva Ilsa a 5 Centelhas no início do turno 5, sem acender U naquele mesmo início. Rhen está com 6/8: com +2 no turno 5, o Supremo dele acende no turno 6.

### 5.12. Casos de referência para implementação e mesa

| Caso | Estado e ação | Resultado obrigatório |
|---|---|---|
| Compra com fusão | Grade de 5 posições termina em Corte ★; a próxima carta comprada é Corte ★. | Colocar à direita, fundir em ★★, ficar com 5 posições, dar **0 Centelha** e comprar outra carta se houver. |
| Monte e descarte vazios | Grade tem 4 posições; as outras cartas físicas estão em pilhas da própria grade, na grade do parceiro ou no Exílio. | Parar a compra com 4 posições; não criar carta nem puxar da grade do parceiro. |
| Duas ações apontam a mesma pilha | A carta física da ação 2 funde com a da ação 1; a ação 1 joga a pilha antes da ação 2. | A ação 1 usa o rank novo; a ação 2 falha, gasta 1 PA e não reaproveita a carta do descarte. |
| Âncora do movimento desaparece | A carta âncora foi jogada antes de M ou de um mover pago. | Recolocar a origem no **fim** da grade; então verificar fusões e o ganho por ação. |
| Cascata numa ação | Um movimento forma duas fusões na mesma grade. | O dono da grade ganha **+1 Centelha**, não +2. |
| Ponte com cascata | A carta-ponte enviada funde na 1ª posição e produz outra fusão na grade receptora. | Emissor +1, receptor +1, sujeitos ao teto de cada um; nenhuma Centelha extra pela cascata. |
| Especial reduzido depois do anúncio | Boss anuncia Especial com Carga 3; Maré Mental ★★★ tira 1 Carga antes da ação inimiga. | Carga 2; Especial cancelado, sem ação normal substituta. No fim, +1 leva a 3 e anuncia novo Especial. |
| Especial cancelado por controle | Boss anuncia Especial com Carga 3 e é Congelado; nenhuma carta reduz Carga. | No momento inimigo, não age; Carga cai a 2; no fim, +1 leva a 3 e anuncia novo Especial. |
| Ganho acima do teto | Elite termina o turno com Carga 2 e recebe +1 padrão e +1 de fase. | Carga fica em 3; anuncia Especial sem rolar; o ponto excedente se perde. |

---

## 6. Contradições do v3 → resolução no v4

| # | Contradição ou lacuna no v3 | Resolução no v4 |
|---|---|---|
| 1 | "Mão compartilhada" vs. grade por jogador | **Grade própria** de 6 posições por jogador (§5.3) |
| 2 | Grade de 7 slots, Ultimate "no 6º slot", mockup com 4 cartas | **6 posições + slot U fixo** fora da grade |
| 3 | Merge exige carta idêntica, mas a ponte funde por "mesmo tipo"; decks diferentes quase nunca têm cartas idênticas | Ponte só para **cartas-ponte 🔗**, que existem **nos dois decks** (3 cópias cada); a fusão continua exigindo carta idêntica |
| 4 | Deck, compra, descarte, derrota e timer não definidos | Deck de 12, compra carta a carta até 6, descarte livre, Caído/derrota, timer de 45 s ou 24 h (§5) |
| 5 | 4 PA da dupla (2 + 2) + doação de PA 1×/partida + fila de 4 slots | **3 PA por jogador**, sem doação (a ponte assume o papel de "ajudar com recursos"); variante de 2 PA em teste |
| 6 | Mover custa metade do turno e fica dominado | **1º movimento do turno grátis**; mover pago só vale quando gera fusão |
| 7 | Orbes baratos: +1 ao jogar, +1 ao mover, +1 ao fundir (2–4/turno) → Unison vira rotação | **No máximo +1 Centelha por ação que cause fusão**, teto de +2/turno, **medidor de 8** (U a partir do turno 5 sem Pena; turno 4 para seu portador), sem acúmulo no turno do Supremo, expira em 2 turnos (§5.7) |
| 8 | Postura ★★★ dava +1 orbe; passiva da Arcanista dava "+15% de Sincronia" (termo indefinido) | Removidos. Passiva de Ilsa reescrita com número concreto (§7.2) |
| 9 | "Invasão Mental" ★★★ sobe **todas** as cartas do parceiro por 1 PA (até 7 promoções + cascatas + cura) | **Elo de Inspiração** ★★★ sobe **até 2** cartas; **1 Elo de Inspiração por turno**; promoção não cascateia; a pilha vai para o Exílio (§7.2) |
| 10 | Multiplicadores empilhando (Incendiar, −15% defesa, +50% crítico, +40% ataque, ignorar 30% defesa) | Bônus **aditivos**: % com teto de +100% e fixos com teto de +15 por carta; passiva do Rhen virou bônus **fixo**; atributo "Defesa" removido |
| 11 | "Unison Raid Supremo" soma efeitos + "modificador devastador de cenário" sem número | **Ressonância Dupla** = +30 fixo + Atordoar (§5.7) |
| 12 | Fila de 4 ações editável pelos dois → quarterbacking | **Planejamento simultâneo** e secreto; pings no lugar da fila editável |
| 13 | IA "muda regras de ambiente" e Relíquias deixam "a IA criar combos" | IA não toca em regras (§8). Talismãs têm efeito fixo de tabela |
| 14 | "Sem pay-to-win" vs. duplicatas que reduzem custo, boosters e materiais pagos | Sem duplicatas, sem buffs pagos; comida e Talismãs só se ganham jogando (§9, §10) |
| 15 | Com 3 cópias por carta, "Prata + Prata" (4 cópias) tornaria o Ouro quase impossível | Regra de soma de ranks com teto: ★★ + ★ = ★★★ (§5.4) |
| 16 | Co-op síncrono obrigatório, sem resposta para queda de conexão | Três modos + bot que assume (§2) |
| 17 | **Desvio em relação ao Juiz:** o parecer pede que o parceiro veja **só o tipo** das cartas | O v4 mostra **tipo e rank**, porque o Elo de Inspiração precisa mirar uma carta ★ e a Ponte depende de saber o rank. **A/B na Fase 0:** metade das partidas com "só tipo" (o Elo mira às cegas), comparando quarterbacking percebido, tempo de turno e acerto do Elo |

---

## 7. Cartas do MVP (por rank)

**Escopo:** 6 cartas por herói (3 iniciais + 3 desbloqueadas nos episódios 1, 2 e 4), 2 cartas-ponte e 1 Golpe Supremo por herói. Total: **36 faces pessoais + 6 faces de ponte + 2 Supremos**. Todos os números são **valores iniciais para a planilha de balanceamento da Fase 0**.

### 7.1. Rhen Solbrand — Vanguarda Solar (HP 80)
**Passiva "Brasa Crescente":** cartas de Ataque 🗡️ do Rhen causam **+2 de dano fixo por Centelha ganha nesta luta** (máx. +12), sem reduzir quando o Supremo é usado.

| Carta | ★ Bronze | ★★ Prata | ★★★ Ouro |
|---|---|---|---|
| 🗡️ **Corte Solar** *(inicial)* | 10 de dano | 16 de dano + Chamuscar ×1 | 26 de dano + Chamuscar ×2; remove a Guarda do alvo **antes** do golpe |
| 🛡️ **Postura do Leão** *(inicial)* | Provocar até o fim do turno; −20% de dano recebido | Provocar; −35%; contra-ataque 8 a cada golpe recebido | Provocar; −35%; imune a debuffs; contra-ataque 14 |
| 🗡️ **Investida Rubra** *(inicial)* | 8 de dano + 4 de Guarda em si | 12 de dano + 8 de Guarda | 18 de dano em **todos** os inimigos + 10 de Guarda |
| ⚡ **Golpe Atordoante** *(ep. 1)* | 7 de dano | 11 de dano + Enfraquecer 3 (1 turno) | 16 de dano + **Atordoar** |
| ✨ **Grito de Guerra** *(ep. 2)* | +3 nas 2 próximas cartas de dano da Ilsa | +5 nas 2 próximas cartas de dano da Ilsa + 6 de Guarda nela | +6 de dano em todas as cartas de Ataque 🗡️ da dupla neste turno e no próximo |
| 💚 **Fôlego de Brasa** *(ep. 4)* | Cura 6 em si | Cura 10 em um aliado + purifica 1 debuff | Cura 14 em ambos + purifica tudo |
| 🔥 **SUPREMO: Sol Absoluto** | *(8 Centelhas, 1 PA)* 40 de dano; remove a Guarda do alvo |||

### 7.2. Ilsa Marévia — Arcanista Mental (HP 60)
**Passiva "Calmaria":** se nenhum herói perdeu HP no turno anterior (dano absorvido por Guarda ou inimigo controlado), Ilsa começa o turno com **+1 Centelha** (conta no teto de +2). **A Calmaria não ativa no turno 1.**

| Carta | ★ Bronze | ★★ Prata | ★★★ Ouro |
|---|---|---|---|
| ⚡ **Prisão de Cristal** *(inicial)* | 8 de dano *(não congela no ★)* | 10 de dano + **Congelar** | 14 de dano + Congelar + **Estilhaçar** |
| ✨ **Elo de Inspiração** *(inicial)* | A próxima carta de Ataque 🗡️ do Rhen neste turno: +4 de dano | **Promove 1 carta** ★ do Rhen para ★★ | **Promove até 2 cartas** ★ ou ★★ do Rhen em +1 rank (máx. ★★★); depois a pilha inteira vai para o **Exílio** até o fim da luta |
| 🛡️ **Véu Espelhado** *(inicial)* | 8 de Guarda em um aliado | 12 de Guarda em um aliado; reflete 4 por golpe | 12 de Guarda em ambos; anula o próximo debuff do inimigo |
| ⚡ **Maré Mental** *(ep. 1)* | 6 de dano + Enfraquecer 2 (1 turno) | 9 de dano + Enfraquecer 4 (2 turnos) | 12 de dano + Enfraquecer 4 (2 turnos) + **−1 Carga** do alvo |
| 🗡️ **Lança de Pensamento** *(ep. 2)* | 9 de dano | 14 de dano perfurante (ignora Guarda) | 22 de dano perfurante; +10 se o alvo estiver Congelado |
| 💚 **Bálsamo Sereno** *(ep. 4)* | Cura 7 em um aliado | Cura 10 + purifica 1 debuff | Cura 12 em ambos + 6 de Guarda em ambos |
| 🔥 **SUPREMO: Reescrever Destino** | *(8 Centelhas, 1 PA)* 30 de dano em todos os inimigos, **−2 Carga** de cada boss/elite, 15 de Guarda em ambos |||

**Rebalanceamento do Elo de Inspiração (antiga "Invasão Mental"), com números:**

| Aspecto | v3 | v4 |
|---|---|---|
| Promoção no ★★★ | Todas as cartas (até 7) | **Até 2** cartas, +1 rank cada |
| Frequência | Ilimitada | **1 Elo de Inspiração por turno** na dupla; o ★★★ vai para o Exílio (1×/luta na prática) |
| Exílio | — | Leva a **pilha inteira**. Como o deck tem 3 cópias do Elo e o ★★★ só se forma com ★★ + ★, a pilha tem as 3 cópias: o deck em circulação da Ilsa cai de **12 para 9 cartas** até o fim da luta, sem nenhum Elo restante |
| Alvo inválido | — | Se a carta marcada saiu da grade ou já passou do rank permitido, resolve sem efeito e o PA é gasto (§5.5) |
| Cascata | Promoção → fusões em cadeia → orbes extras | A carta promovida recebe o marcador *Inspirada* e **não dispara fusão** neste turno |
| Centelhas | Várias | **0**: a carta promovida só funde no início do turno seguinte, como fusão de compra |
| Cura extra | 15 HP em ambos | Removida |
| Valor por PA (estimado) | ~7 promoções ≈ 7+ ações | ★★ ≈ 1 fusão; ★★★ ≈ 2 fusões, uma vez por luta |

### 7.3. Cartas-ponte 🔗 (a dupla escolhe 1 por episódio; 3 cópias em cada deck)

| Carta | ★ Bronze | ★★ Prata | ★★★ Ouro |
|---|---|---|---|
| 🔗 **Ponte Flamejante** (dano) | 9 de dano | 15 de dano | 24 de dano + Chamuscar ×1 |
| 🔗 **Ponte Guardiã** (defesa) | 6 de Guarda em ambos | 10 de Guarda em ambos | 14 de Guarda em ambos + purifica 1 debuff |

---

## 8. Arquitetura da IA (só texto)

### 8.1. Princípio
**A IA nunca decide números, regras, drops, alvos ou efeitos de carta.** O motor de regras é determinístico (seed por partida). Nos builds Android cooperativos, o **servidor é autoridade** para planos confirmados, ordem, RNG, resultado, recompensas e reconexão; o app calcula apenas a prévia local e a animação. O hot-seat interno da Fase 0 pode resolver tudo num dispositivo. A IA recebe o **log do turno já resolvido** e devolve **flavor**. Se a IA cair, o jogo continua idêntico.

### 8.2. O que a IA faz e o que não faz

| Fica | Sai |
|---|---|
| Narração de abertura e de encerramento do episódio | Imagem gerada em tempo de jogo |
| 1 linha de narração por turno da dupla, gerada **entre turnos** | Qualquer número, regra, drop ou efeito |
| Diálogos curtos do hub (Taverna do Elo) | Prompt livre do jogador (Forja) |
| Escolha de uma **tag de painel** de uma lista fechada | Controle de inimigos (usam tabelas, §5.9) |

### 8.3. Entrada e saída
**Entrada (JSON montado pelo motor, sem texto livre de jogador):**
```json
{
  "universo": "solvarra", "episodio": 3, "turno": 4, "idioma": "pt-BR",
  "herois": [{"id": "rhen", "hp_pct": 79}, {"id": "ilsa", "hp_pct": 68}],
  "inimigo": {"id": "kael", "hp_pct": 47, "fase": 2},
  "eventos": ["fusao:rhen:corte_solar:3", "ponte:rhen>ilsa:ponte_flamejante:2",
              "congelar:ilsa>kael", "especial_cancelado:kael", "fase2:kael"]
}
```
**Saída (validada por schema):**
```json
{ "narracao": "As brasas de Rhen se fecham em ouro enquanto o gelo de Ilsa prende o General.",
  "painel_tag": "fusao_ouro_rhen", "fala_id": "rhen_grito_03" }
```
* `narracao`: até 200 caracteres, **sem dígitos** (se houver número, descarta e usa o fallback, para nunca contradizer o motor).
* `painel_tag` e `fala_id`: precisam existir nas listas fechadas; caso contrário, o cliente usa a tag padrão do evento.
* O motor **nunca lê** a saída da IA para alterar estado.

### 8.4. Quando roda
* **Abertura do episódio:** 1 chamada no carregamento (setup).
* **Por turno:** 1 chamada por turno da dupla, disparada no fim da resolução. O texto aparece no painel no início do planejamento seguinte. A animação de fusão, a vibração e o "clink" são **locais e instantâneos**; nada espera a IA.
* **Pausa da Fogueira e encerramento:** 1 chamada cada.

### 8.5. Modelo e orçamento de custo
* **Modelo pequeno** (classe Flash-Lite; preços usados no parecer do Juiz §3.8 como hipótese histórica), atrás de uma camada de abstração para trocar de fornecedor. Reconsultar preços e limites antes da Fase 1.
* **Partida = episódio.** Orçamento: **1 setup + até 14 chamadas, ≤ US$ 0,005 por episódio** (KPI da Fase 1 do Juiz e experimento 6 do Produto), e **≤ R$ 0,20 por MAU por mês** (Produto).
* **Cenário histórico do Juiz**, ainda útil para comparar arquitetura (base de 10 chamadas: 3.000 tokens de lore em cache + 1.000 novos por chamada, 150 de saída; setup de 5.000/1.000; 60 partidas por dupla por mês). A antiga conta de **R$ 14,90 → R$ 11,32 líquido** pressupunha fator fixo de 0,76 e **não é projeção de margem Android**. A margem precisa ser recalculada com o modelo escolhido, tributos, taxa efetiva da Play, câmbio e uso observado:

| Arquitetura | US$ por partida (10 chamadas) | R$ por dupla por mês | % do antigo cenário líquido (R$ 11,32) |
|---|---|---|---|
| **Flash-Lite com cache (escolhida)** | 0,0028 | 0,92 | ≈ 8% |
| Flash-Lite sem cache | 0,0055 | 1,82 | ≈ 16% |
| Modelo maior (preço 2027), sem cache | 0,086 | 28 | ≈ 247% |
| Com 1 imagem por turno | 0,34 | 112 | ≈ 990% |

* **Escalando para o episódio com os preços históricos** (1 setup + 14 chamadas, ~US$ 0,0009 de setup + ~US$ 0,00019 por chamada com cache): **≈ US$ 0,0036 com cache**, dentro da meta; **≈ US$ 0,0073 sem cache**, fora da meta. **O cache é obrigatório se o LLM permanecer**, e os números devem ser refeitos antes de contratar o serviço.
* **Nota sobre as duas bases de custo:**
   * **Dupla pesada (tabela acima, base do Juiz):** 60 partidas por dupla por mês, comparadas com **uma** assinatura hipotética do passe. É um cenário de estresse por pagante, não uma previsão de receita Android.
  * **MAU médio (base do Produto):** custo diluído entre todos os jogadores ativos no mês (≈ 4,5 dias ativos por MAU e 2 partidas por dia ativo, dividindo o custo pela dupla), com a meta de **≤ R$ 0,20 por MAU por mês**. É a base que entra no LTV de contribuição.
  * As duas não se somam: a primeira testa a margem do passe; a segunda, a viabilidade do produto inteiro.
* **Teto rígido:** orçamento por episódio e por dupla por dia. Estourou → fallback até o dia seguinte.

### 8.6. Cache
1. **Prompt caching** do lore de Solvarra e do guia de estilo (~3.000 tokens fixos).
2. **Cache semântico** por chave de evento (`evento × carta × rank × inimigo × fase`): narrações aprovadas são reaproveitadas. Meta de acerto **> 50%** (Produto), plausível porque o combate é repetitivo.

### 8.7. Fallback sem IA
* Banco de **linhas pré-escritas** por evento (3–5 variações por evento × carta × rank; ~300 linhas no MVP, estimativa), usado quando: a narração IA está desligada, a API falha ou atrasa mais de 3 s, o orçamento estourou, a saída é reprovada na validação ou o jogador está no **grupo de controle do A/B**.
* **Configuração do jogador:** Narração IA *Ligada / Só abertura e encerramento / Desligada*.
* **A/B obrigatório na Fase 1:** LLM vs. texto fixo. Se a IA não der **+10% de D7**, o LLM é cortado e o banco de linhas vira a narração oficial.

### 8.8. Moderação e prompt injection
* **Nenhum texto do jogador entra no prompt.** Apelidos, nomes de sala e (no pós-MVP) o "Batismo de Golpe" entram como **IDs de listas aprovadas**, nunca como string livre.
* O prompt de sistema fixa tom, faixa etária e proibições (violência gráfica, conteúdo sexual, nomes de obras e personagens existentes).
* Saída passa por: validação de schema → lista de bloqueio (palavrões, nomes de IPs de terceiros) → classificador de moderação → só então é exibida. Reprovou → fallback.
* Botão **"Denunciar texto"** em toda narração (exigência de lojas para conteúdo gerado por IA); registro do log de entrada e saída por 30 dias para auditoria.
* Mesmo no pior caso (saída maliciosa), o dano possível é um texto estranho filtrado: a IA não tem caminho para o estado do jogo.

### 8.9. Imagens: biblioteca pré-gerada
* **Painéis de mangá por template:** molduras de layout (1, 2 ou 3 quadros) + poses dos heróis e inimigos + camadas de efeito (brasa, gelo, fusão ★★/★★★, ponte, Ressonância), compostas em tempo real e indexadas por **tags** (`evento × herói × rank × inimigo`). Estimativa do MVP: ~100 painéis-base mais camadas.
* A arte pode ser feita à mão ou **gerada offline com IA, com curadoria humana e guia de estilo**; o material usado na publicação Android deve passar pela revisão de conteúdo e declaração aplicável na Google Play. Decisão de produção pendente (§13).

---

## 9. Hub, campanha e progressão do MVP

### 9.1. Escopo de conteúdo do MVP

| Item | Quantidade |
|---|---|
| Universos | **1** (Solvarra, original) |
| Heróis | **2** (Rhen, Ilsa) |
| Cartas pessoais | **12** (6 por herói) = **36 faces** |
| Cartas-ponte | **2** (6 faces) |
| Golpes Supremos | 2 + 1 Ressonância Dupla |
| Inimigos | **6** (4 comuns, 2 elites) |
| Bosses | **2** (Kael, Vossára) |
| Episódios | **5** (10 lutas), campanha de **60–90 min** |
| Talismãs | 3 |
| Pratos da Taverna | 3 |
| Bênçãos de Pausa | 6 |
| Painéis-base | ~100 (estimativa) |
| Linhas de narração fallback | ~300 (estimativa) |

### 9.2. Estrutura de episódio (12–18 min)
**Encontro** (inimigos comuns, 3–4 turnos) → **Pausa da Fogueira** (narração + escolher 1 de 2 Bênçãos sorteadas) → **Clímax** (elite ou boss, 7–9 turnos). O HP carrega entre as lutas do episódio; Centelhas, Carga e grade reiniciam.

| Ep. | Título | Encontro | Clímax | Desbloqueio |
|---|---|---|---|---|
| 1 | A Fagulha na Vila | 2 Eco-Lobos | Cavaleiro Oco | Golpe Atordoante, Maré Mental, Talismã Fivela de Ferro-Brasa |
| 2 | Estrada das Lascas | Sentinela + Espinho Errante | Bruxa da Fuligem | Grito de Guerra, Lança de Pensamento, prato Assado de Javali-Brasa |
| 3 | O Portão de Cinzas | Arauto + 2 Eco-Lobos | **Boss: Kael** | Talismã Pena do Alvorecer, carta-ponte Ponte Guardiã |
| 4 | Mar de Fuligem | Cavaleiro Oco + Arauto | Bruxa da Fuligem + Sentinela | Fôlego de Brasa, Bálsamo Sereno, Talismã Anel da Maré Quieta |
| 5 | A Coroa Partida | Espinho + Sentinela + Arauto | **Boss: Vossára** | Final da campanha; Laço da Dupla nível bônus |

A carta-ponte inicial é a **Ponte Flamejante**.

### 9.3. Taverna do Elo (hub mínimo)
* **Prato antes da batalha** (a dupla escolhe 1 por episódio, vale para os dois; **nunca vendido**):
  * *Torta Dourada* **(inicial)**: +8 de HP máximo no episódio.
  * *Hidromel da Taverna* **(inicial)**: cada herói recebe 5 de Guarda no início de cada luta.
  * *Assado de Javali-Brasa* (desbloqueado no ep. 2): +2 de dano fixo nas cartas de Ataque 🗡️ na 1ª luta.
* **Guarda de início de luta** (Hidromel, Fivela): é aplicada **depois do passo 1 do turno 1** (para não expirar na hora) e dura **até o início do turno 2**.
* **Talismãs** (1 slot por herói no MVP; efeito fixo de tabela; **cada Talismã é único por dupla**, só um herói o equipa por episódio):
  * *Fivela de Ferro-Brasa:* +6 de Guarda no início de cada luta.
  * *Pena do Alvorecer:* após o setup de cada luta, o portador começa com 2 Centelhas. São ganho de início de luta, fora do teto de +2 por turno; contam como "ganhas nesta luta" para a passiva do Rhen.
  * *Anel da Maré Quieta:* curas do herói +3.
* **Bênçãos de Pausa** (valem até o fim do episódio): cura 20 em ambos · +1 rank na 1ª carta comprada (vale para a **1ª compra de cada luta**) · Golpe Supremo acende com 7 Centelhas (**1 ativação no episódio**, para um herói escolhido pela dupla ao ganhar a Bênção; consumida quando o slot U acende) · +4 de dano na carta-ponte · Provocar dá +4 de Guarda · Chamuscar dura 3 turnos.

### 9.4. Fora do MVP
* Outros universos e o motor de universos modulares em produção (§12.1).
* Forja de cartas e o *Batismo de Golpe* (cosmético, pós-MVP).
* Loja com moeda premium, gacha e venda de poder. A **cobrança simples do modelo escolhido na Fase 2** pode entrar no lançamento Android (§10); nenhuma compra é implementada nos protótipos das Fases 0–1.
* Matchmaking com estranhos (o MVP é só por convite de link).
* PvP e qualquer modo competitivo, rankings e leaderboards.
* Chat livre de texto ou voz.
* Mais de 2 heróis e modos para 3 ou mais jogadores.
* Geração de imagem em tempo de jogo.
* iOS, PC/Steam, Discord Activity e versão web jogável pública. O app Android entra no MVP, independentemente do modelo de monetização.
* Live ops: eventos, temporadas e universos novos (só depois do lançamento).
* Localização além de pt-BR.

---

## 10. Monetização Android (sem gacha) — **modelo comercial a escolher na Fase 2**

Nos dois modelos, **o mesmo app Android é instalado gratuitamente por cada jogador** para permitir convites sem segunda compra. **Sem loot box, gacha, duplicatas de poder, buffs pagos ou stamina.** O modelo A vende um desbloqueio único de campanha dentro do app; o B libera a campanha base e vende apenas benefícios cosméticos/conveniência. Os preços abaixo são hipóteses para teste, não preços aprovados. A decisão comercial ocorre na Fase 2 com dados de uso, custo e intenção de compra. Compras digitais na versão distribuída pela Google Play usam o fluxo de cobrança aplicável da Play, com confirmação e concessão de direitos no servidor; não há venda por link externo dentro do app. Referências: [política de pagamentos da Play](https://support.google.com/googleplay/android-developer/answer/9858738) e [integração com servidor](https://developer.android.com/google/play/billing/backend).

| | **A. Desbloqueio único** | **B. F2P sem loot box** |
|---|---|---|
| Acesso inicial | Instalação e episódio 1 grátis; campanha completa por desbloqueio único no app (hipótese: R$ 29–39) | Campanha base grátis |
| Parceiro | Entra sem comprar nos episódios liberados pelo anfitrião; progresso guardado, acesso solo pago continua fechado | Joga a campanha base sem pagar |
| Receita | Desbloqueio único; episódios/universos futuros podem ser produtos separados após o MVP | **Passe da Dupla** opcional (hipótese: R$ 14,90/mês), com dois direitos vinculados à dupla; cosméticos de venda direta (hipótese: R$ 4,90–14,90) |
| O que se compra | Acesso solo permanente à campanha no modelo A; compra do anfitrião permite convidado durante a sessão | Só cosmético e conveniência: molduras, animação de Ressonância e mais partidas assíncronas simultâneas; nenhum poder de combate |
| Custo de IA | Narração por LLM limitada por direito pago e orçamento; fallback fixo após o teto | Meta ≤ US$ 0,005 por episódio, sujeita a validação de preços e uso |
| Risco regulatório | Sem loot box; revisar classificação, privacidade, interação entre usuários e cobrança antes de publicar | Mesma revisão, incluindo assinatura e benefícios compartilhados |
| Canal do MVP | Google Play, Android | Google Play, Android |

**Acesso compartilhado (ambos):** basta o anfitrião ter direito ao episódio para a dupla jogar durante a sessão. O servidor verifica esse direito em cada entrada/reconexão e preserva o progresso dos dois (§2.5). No modelo A, convidar não transfere a compra; no B, a campanha base já é gratuita. O convite é o teste social do jogo, com instalação necessária para ambos.

**Removido do v3:** Banners *Festival*, Gemas Estelares, duplicatas 1/6–6/6, Deck Link de Super Cartas, Tavern Boosters, Pedras de Despertar, Tokens de Re-Forja, Pudim da Sorte (+drop), exclusividade de relíquias por quem comprou o cenário.

**Pós-MVP (cosmético):** *Batismo de Golpe*: o jogador monta o nome e o epíteto do seu Golpe Supremo a partir de listas aprovadas (ex.: [Sol] + [Rubro] + [do Alvorecer]) e escolhe uma moldura da biblioteca. **Zero impacto mecânico**, sem texto livre, sem geração de imagem.

### 10.1. Nota de conformidade: ECA Digital (Lei 15.211/2025, art. 20)
Com base na verificação do Juiz (§3.1–3.4):
* O **art. 20** proíbe caixas de recompensa (loot boxes) em jogos "direcionados a crianças e adolescentes ou de acesso provável por eles". Em vigor desde **17/03/2026**.
* O **Decreto 12.880/2026** admite três caminhos: verificação de idade de alta confiabilidade (autodeclaração não basta), versão sem loot box, ou loot box desativada por padrão no Brasil.
* **Sanções (art. 35, II):** até 10% do faturamento do grupo no Brasil; sem faturamento, de R$ 10 a R$ 1.000 por usuário cadastrado, com teto de R$ 50 milhões por infração.
* O Ministério da Justiça pediu à ANPD que monitore jogos com loot box (Nota Técnica 55/2026).
* **Posição do v4:** o jogo **não tem nenhuma mecânica de recompensa aleatória paga**. Toda compra entrega um item conhecido, com preço visível em reais. A ausência de loot box remove a mecânica tratada no art. 20, mas **não comprova conformidade integral** com a lei ou com a Google Play.
* Os demais deveres do ECA Digital (dados de menores, supervisão parental, moderação) dependem da faixa etária-alvo e entram no **parecer jurídico da Fase 2** (ECA e IP). A narração por IA já nasce sem texto do jogador e com moderação de saída (§8.8).

---

## 11. Product Design: UX/UI

Tela do Rhen no **turno 4 contra Kael**, durante o planejamento (mesmo estado do §5.11):

```
+-------------------------------------------------------+
| KAEL, GENERAL DAS CINZAS  HP 212/340   Carga ●●●      | <- Inimigo + Carga
| INTENÇÃO: ✶ JUÍZO DAS CINZAS → 18 em Rhen + 8 em Ilsa | <- Especial (Carga 3)
| [Chamuscar x1] [Guarda 0]          Turno 4 · ⏱ 0:32   |    Timer só no síncrono
+-------------------------------------------------------+
|                                                       |
|   [ PAINEL DA BIBLIOTECA · tag: kael_carga_maxima ]   | <- Zona Visual (35%):
|   "As cinzas giram em torno do General. O Juízo       |    painel por template +
|    está vindo."                               [⚑]     |    texto IA ou fallback
|                                                       |    [⚑] = denunciar texto
+-------------------------------------------------------+
| PARCEIRA · Ilsa  HP 41/60  Centelhas ●●●○○○○○        | <- Visão do parceiro:
| [🔗★][⚡★★][✨★★][🛡★][⚡★][🛡★]          U: —         |    só tipo e rank
| Pings: 🧊 Congelar   ✅ Plano confirmado               |
+-------------------------------------------------------+
| VOCÊ · Rhen  HP 63/80  PA ●●●  Mov. grátis ✓          | <- Zona Tátil (50%)
| Centelhas ●●●●○○○○        Pings: 🔗 Ponte             |
| +------+ +------+ +------+ +------+ +------+ +------+ +---+
| |🗡 ★★ | |🛡 ★  | |🗡 ★  | |🔗 ★  | |🛡 ★  | |🗡 ★  | | U |
| |Corte | |Postu-| |Corte | |Ponte | |Postu-| |Inves-| | — |
| |Solar | |ra    | |Solar | |Flam. | |ra    | |tida  | |   |
| +------+ +------+ +------+ +------+ +------+ +------+ +---+
| Plano: (M) Postura → à direita da outra Postura       |
|        ① Ponte Flam. → Ilsa · ② Corte Solar → Kael    |
|        ③ Postura → si                                 |
| Prévia: M = +1 ✦; ponte = +1 ✦; Corte ★★★ = 41   |
| [ Ping ▾ ]                        [ CONFIRMAR PLANO ] |
+-------------------------------------------------------+
```

### Decisões críticas de Product Design
* **"Clink" instantâneo:** fusão de rank = vibração háptica, moldura de metal que se quebra e se refaz (prata/ouro) e grito curto do herói, tudo **local**, sem esperar rede nem IA.
* **Planejamento simultâneo, não fila compartilhada:** cada um planeja só a própria grade; ninguém arrasta as cartas do outro. O plano é montado arrastando a carta sobre outra carta ("à direita de") ou sobre o alvo. A prévia mostra apenas o resultado das **suas** ações. Isso combate o quarterbacking (Juiz P6).
* **Pings de intenção** substituem o chat: 6 pings fixos (**Atacar, Defender, Curar, Congelar, Ponte, Supremo pronto**), até 2 por turno, visíveis em tempo real.
* **Slot U fixo** com contagem "acende no próximo turno" e "expira em 1 turno", para a dupla enxergar a janela da Ressonância.
* **Carga visível** com aviso forte quando chega a 3 (o Especial é telegrafado um turno antes).
* **Replay do turno** no assíncrono: 5–10 s, pulável.
* **Android em retrato como referência:** acomodar telas estreitas e recortes do sistema, manter cartas e alvos tocáveis, permitir ampliar texto/descrição sem perder o estado do plano e respeitar voltar/suspender/retomar. O mockup acima é uma intenção de hierarquia, não dimensão final de tela; validar arrasto, toque, leitura e confirmação em aparelhos Android reais.
* **Acessibilidade:** tipo de carta por ícone **e** cor, rótulos e ordem de foco para leitor de tela, alternativa por toque ao arrasto, timer de 45 s ajustável para 90 s em salas privadas e narração IA desligável.

---

## 12. Roadmap com go/no-go (Juiz §6)

Custos sem o salário do autor; premissa de dev solo com freelancers pontuais.

| Fase | Objetivo e entregáveis | Duração | Custo | KPIs | Go / no-go |
|---|---|---|---|---|---|
| **0. Combate no papel e hot-seat** | Testar H1. §5 impresso, cartas de papel e, se ajudar, hot-seat interno em 1 tela; planilha de Centelhas e A/B de visão do parceiro. Sem distribuição ao público | 3–4 sem. | R$ 0–500 | 10 duplas; partida de 8–15 min; ≥ 7/10 pedem outra; medir primeiro U, +2 por turno elegível e Ressonância por Clímax; nenhuma estratégia dominante | **Go:** interesse e duração, com cadência sem sinal claro de combo rotineiro. **Iterar:** +2 acima de 35% ou Ressonância acima de 40% nas lutas observadas; a amostra pequena não confirma a taxa final. **Matar ou repensar:** combate "ok" após 3 iterações |
| **1. Protótipo Android cooperativo** | Testar H2 e a IA em **build Android**: síncrono/assíncrono por App Link/código, 1 boss, reconexão, notificações opcionais, telemetria de Centelhas, A/B LLM vs. texto fixo, bot simples. Web, se usada, é ferramenta interna | 6–8 sem. | R$ 500–2.000 *(estimativa antiga a revisar para Android)* | 30–50 duplas instalando o app; ≥ 60% jogam 3+ sessões em 7 dias; ≥ 40% das partidas assíncronas concluídas; Ressonância em 20–40% dos Clímax, +2 em 20–35% dos jogadores-turno elegíveis; IA: D7 +10% e ≤ US$ 0,005 por episódio | **Go:** retenção, conclusão assíncrona, convite/reconexão funcional e cadência do combo. Sem +10% da IA → **cortar o LLM**. **Iterar regras:** cadência fora das faixas. **Matar:** < 40% das duplas com 3+ sessões |
| **2. Vertical slice Android e teste fechado** | Campanha de 5 episódios no app, arte final, teste em aparelhos variados, fluxo de instalação/convite, parecer jurídico (ECA e IP), marca e teste de preço **dentro do contexto Android**; escolher A ou B antes de integrar cobrança | 3–4 meses | R$ 12–35 mil *(a revisar)* | 300–1.000 jogadores em teste fechado; D7 ≥ 15%; conclusão da campanha ≥ 30%; intenção de compra ≥ 3%; taxa de instalação → 1ª dupla formada e falhas de convite/reconexão medidas | **Go:** retenção, primeira dupla formada sem atrito crítico e sinal de pagamento; escolher A ou B. **Matar:** D7 < 8% ou intenção de compra < 1% |
| **3. Lançamento controlado Android BR** | Trilha de teste/produção da Google Play, publicação gradual no Brasil, cobrança apenas no modelo escolhido. México depende de localização e nova validação | 2–3 meses | R$ 20–40 mil *(a revisar)* | D1 ≥ 35%, D7 ≥ 12%, D30 ≥ 4%; conversão de instalação em primeira partida cooperativa e conversão comercial medidas separadamente por modelo; avaliar avaliações e crashes | **Go:** contribuição e retenção sustentáveis com custos reais de Play, servidor e IA. **Congelar:** D30 < 2% após 2 ciclos |
| **4. Lançamento e live ops leve** | Um universo novo a cada 4–6 meses + temporadas cosméticas | Contínuo | Depende da receita | Receita ≥ custo fixo em 6 meses | Reinvestir ou manter |

Os custos acima são **estimativas anteriores à convergência para Android**; não usar o total antigo de Fases 0–1 como orçamento aprovado. Reestimar desenvolvimento, aparelhos de teste, servidor, QA e publicação antes de cada go. O plano dia a dia das duas primeiras semanas está no **Apêndice A**.

**Publicação na Play:** usar teste interno/fechado para builds Android antes de liberar produção; checar as exigências da conta de desenvolvedor no momento do envio. Contas pessoais novas podem exigir teste fechado com **12 participantes opt-in por 14 dias** antes de solicitar acesso à produção; isso é requisito condicional da [Google Play](https://support.google.com/googleplay/android-developer/answer/14151465), não substitui os playtests de design acima.

**Protocolo de medição da cadência.** Para cada luta, registrar modo, dupla, boss, seed, duração, equipamento/Bênção e, por herói e turno, Centelhas no início/fim, origem de cada ganho (fusão por movimento/jogada/ponte ou passiva), quantidade de fusões por ação, uso/expiração de U e ocorrência da Ressonância. Contar **uma luta de Clímax** no denominador mesmo quando a dupla perde; no numerador, contar se ocorreu ao menos uma Ressonância nessa luta. A taxa de +2 usa o denominador de jogadores-turno elegíveis definido em §5.7. Reportar juntos **numerador/denominador**, mediana do turno do primeiro U e taxas separadas para humanos, bot, Pena e Bênção de 7; não misturar segmentos para declarar que a meta foi atingida. Repetições das mesmas 10 duplas na Fase 0 orientam ajustes; a Fase 1 confirma a direção com mais duplas.

### 12.1. Motor de universos modulares (pós-MVP)
A arquitetura separa o **chassi** (IDs de carta, ranks, números, regras) da **pele** (nome, arte, texto, vocabulário da narração). Cada universo é um pacote de dados: tabela de reskin por ID de carta, lore em cache para a narração, biblioteca de painéis, pool próprio de Talismãs e pratos (com efeitos da mesma tabela de efeitos fixos). Exemplo: o chassi "Ataque ★ 10 de dano" vira *Corte Solar* em Solvarra, um golpe de sabre num universo de aventura marítima, um soco de energia num universo de escola de super-poderes ou uma lâmina de plasma num universo de ficção científica urbana. Nomes e termos desses universos são **placeholder interno, sujeito a parecer de IP** (§3.4). **Nada disso entra no MVP**; o primeiro universo extra só depois do lançamento, no ritmo de 1 a cada 4–6 meses.

---

## 13. Decisões pendentes do autor

As perguntas do Juiz (§8) e as decisões que ele deixou abertas, com a **premissa adotada** neste documento para que ele siga utilizável.

| # | Pergunta / decisão | Premissa adotada no v4 |
|---|---|---|
| 1 | Solo ou time? Horas por semana? Perda máxima aceitável? | Dev solo com freelancers pontuais, orçamento próprio; custos do roadmap sem salário |
| 2 | Objetivo: viver disso, portfólio ou jogo para jogar com alguém? | Produto comercial pequeno, com critérios de morte em cada fase |
| 3 | Desbloqueio único Android (A) ou F2P sem loot box (B)? Abrir mão do gacha? | **Gacha descartado.** O app Android gratuito para instalar atende aos dois modelos; a cobrança é escolhida na Fase 2 (§10) |
| 4 | Mobile é inegociável ou web/PC é aceitável para validar? | **Android é o produto do MVP.** Papel e hot-seat interno validam a mecânica; retenção, convite e monetização só são validados em build Android. Web/PC não são canais de lançamento |
| 5 | Se o A/B não mostrar ganho, o jogo faz sentido sem LLM? | Sim: o jogo é completo com o banco de linhas fallback; LLM é camada opcional |
| 6 | Faixa etária: é para menores de 18? | Tratar como **de acesso provável por adolescentes** (alvo 10+/12): sem loot box, sem chat livre, moderação de saída da IA |
| 7 | Um universo forte ou vários rasos? IP original? | Um universo forte e original (Solvarra) |
| 8 | Arte por IA na produção ou ilustrador? | Biblioteca curada por template; ilustrador para heróis, bosses e Supremos; IA offline só como apoio, com curadoria e declaração nas lojas |
| 9 | Tem acesso a 10 duplas para a Fase 0? | Sim (amigos e comunidades de Discord); se não, a Fase 0 começa recrutando |
| 10 | Nome do projeto: "Unison Spark" ecoa o "Unison Raid" de *Fairy Tail* e a marca não foi verificada | **Trocado pelo codinome interno "Projeto Ressonância"** (v4.0.1). O nome público é decidido na Fase 2, após busca no INPI e no USPTO (Apêndice A, dia 13) e registro de marca |
| 11 | 3 PA ou 2 PA por jogador? | 3 PA como padrão; 2 PA testado em paralelo na Fase 0 |
| 12 | Números de cartas, HP e Centelhas | Valores iniciais deste documento; a planilha da Fase 0 é a fonte da verdade |
| 13 | Visão do parceiro: só tipo (Juiz) ou tipo + rank (v4)? | Tipo + rank, com A/B na Fase 0 (§6, item 17) |
| 14 | Nomes dos universos futuros | Placeholders internos; parecer de IP antes de qualquer uso público (§3.4) |
| 15 | Como recuperar perfil e compras após reinstalação? | **Aberto para a Fase 2:** definir identidade persistente, restauração de direitos e migração de convidado antes do teste fechado (§2.6); não presumir que o link de convite resolva identidade |
| 16 | Qual stack e orçamento Android? | **Aberto para o fim da Fase 0:** escolher stack que gere build Android e servidor autoritativo; reestimar desenvolvimento, aparelhos, QA e operação antes da Fase 1 (§8.1, §12) |
| 17 | Qual trilha de publicação Play se aplica à conta? | **Verificar na Play Console** antes do teste fechado; requisitos variam com o tipo e a data de criação da conta (§12) |

---

## 14. Referências de design (uso interno, fora de texto de jogo)

* **Fusão de ranks adjacentes e cartas que mudam por rank:** inspirada no combate de *The Seven Deadly Sins: Grand Cross* (Netmarble). Mecânica não é protegida; nomes, termos e estilo visual da obra **não** são usados.
* **Intenção do inimigo visível e estrutura de roguelite de cartas:** *Slay the Spire*.
* **Modelo "um compra, o parceiro joga de graça":** Friend's Pass de *It Takes Two* / *Split Fiction*.
* **Diferencial real** (ajustado pelo Juiz, §2 O1): o *7DS Grand Cross* já tem co-op em tempo real para 2 (Death Match). O diferencial do Projeto Ressonância é **uma campanha inteira desenhada para dupla**, com ponte e promoção como mecânicas centrais, jogável também de forma assíncrona.

---

## Apêndice A. Primeiras 2 semanas (Juiz §7, adaptado ao v4.0.3)

| Dia | Tarefa |
|---|---|
| 1 | Congelar o GDD v3 e criar o GDD v4 a partir da tabela do Juiz. **Feito: este documento** |
| 1–2 | Escrever as regras completas de combate, com um exemplo de turno numerado. **Feito: §5 e §5.11** (revisar ao imprimir) |
| 2 | Resolver as 3 contradições (grade própria, ponte só entre cartas idênticas, Supremo em slot extra fixo). **Feito: §6** |
| 3–4 | Montar a planilha de balanceamento: 12 cartas pessoais + 2 cartas-ponte × 3 ranks, HP de 2 bosses (e 2 elites), tetos de bônus (+100% e +15 fixo), simulação de Centelhas por **ação** com medidor de 8; registrar +2 por jogador-turno elegível, primeiro U e Ressonância por Clímax (§12) |
| 4 | Imprimir as cartas e fazer o boss com dado, tabela de intenções e trilha de Carga |
| 5–6 | Jogar 5 partidas sozinho, controlando os dois lados. Anotar turnos mortos e estratégias dominantes, e ajustar |
| 7–9 | Testar com 4 a 6 duplas reais, com roteiro fixo e cronômetro, comparando 2 PA e 3 PA (e visão "só tipo" vs. "tipo + rank"). No fim, perguntar: "jogariam de novo amanhã?" |
| 10 | Consolidar os KPIs da Fase 0 e definir a 1ª iteração das regras |
| 10–11 | Escolher stack que produza **build Android**, permita motor de regras determinístico testável e integração com servidor/convites; critério inicial: hot-seat rápido e protótipo Android instalável na Fase 1. Ferramenta web local é opcional, não produto |
| 11–13 | Construir hot-seat digital interno, sem arte e sem IA, com o mesmo motor de regras destinado ao app Android |
| 13 | Buscar marca no INPI e no USPTO para o nome público (o codinome "Projeto Ressonância" não vai a público) e registrar a lista de renomeações (§3.4) |
| 14 | Fazer a retrospectiva e registrar a decisão: iterar, avançar ou pivotar |

**Fica para depois:** integrar LLM, gerar arte, desenhar loja ou criar um segundo universo.

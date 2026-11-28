# Análise Otimista: Unison Spark (GDD v3.0)

> Papel: Analista Otimista do painel. Este relatório trata só dos pontos fortes do projeto e explica por que ele pode dar muito certo. Riscos e fraquezas ficam com outro analista.

---

## 1. O "pulo do gato": uma combinação que ninguém montou ainda

O Unison Spark junta quatro coisas que já deram certo em separado, mas que ninguém juntou num produto só:

| Pilar | Prova de mercado |
| :--- | :--- |
| Fusão de ranks e orbes de Ultimate (*7DS Grand Cross*) | Cerca de **US$ 1,1 bilhão** de receita só nas lojas mobile ([PocketGamer.biz](https://www.pocketgamer.biz/the-seven-deadly-sins-origin-launching-this-year-after-grand-cross-surpasses-1bn)) e mais de 50 milhões de downloads ([Pocket Tactics](https://www.pockettactics.com/the-seven-deadly-sins-grand-cross/50-million-downloads)) |
| Co-op obrigatório para 2 (*It Takes Two*) | Mais de **20 milhões de cópias** ([Gematsu](https://gematsu.com/2024/10/it-takes-two-sales-top-20-million)). *Split Fiction* passou de 4 milhões em cerca de dois meses ([Shacknews](https://www.shacknews.com/article/144185/split-fiction-4-million-copies)) |
| Combate tático por cartas (*Slay the Spire*) | *Slay the Spire 2* vendeu **3 milhões na primeira semana** ([Rogueliker](https://rogueliker.com/slay-the-spire-2-3-million-copies-sold)) |
| Fantasia shonen e anime | A Crunchyroll passou de **21 milhões de assinantes pagos** em 2026 ([Advanced Television](https://www.advanced-television.com/2026/05/08/crunchyroll-surpasses-21m-subs/)) |

O sistema de combate do 7DSGC sempre foi elogiado, mas é solo. *It Takes Two* provou que a experiência "feita para dois" vende muito, mas está no console e no PC e não tem progressão de longo prazo. O Unison Spark pega o combate mais elogiado do mobile, dá a ele uma dimensão social que ele nunca teve e coloca no celular, o aparelho que todo mundo já carrega. Isso não é um clone. É um **gênero novo, o "card merge cooperativo"**, com DNA comprovado em cada parte.

---

## 2. Os pontos fortes da mecânica

**Merge de ranks em co-op multiplica as decisões.** No 7DSGC, a pergunta era "qual carta eu uso para fundir as vizinhas?". Aqui ela vira "qual carta eu uso, e qual o meu parceiro deveria usar, para que nós dois façamos a fusão no mesmo turno?". A regra continua fácil de entender (duas iguais lado a lado viram uma melhor), mas o espaço de decisão cresce muito. É o equilíbrio ideal: fácil de aprender e difícil de dominar.

**A ponte Unison Raid vira a mecânica de assinatura do jogo.** Arrastar uma carta para a borda do amigo e fundir com a dele é um gesto físico e visível de cooperação. Funciona como o "passe de bola" do jogo: é o momento que os jogadores vão gravar, comentar e pedir para repetir.

**A fila de 4 ações transforma comunicação em jogabilidade.** O exemplo do GDD é perfeito: o J2 congela e só depois o J1 bate com o Ouro para ganhar +50%. A fila com Previsão de Sinergia deixa a ordem visível e dá ao jogador a sensação de "planejamos isso juntos". Ela também resolve o co-op síncrono no celular sem exigir chat de voz, porque a própria interface faz a conversa.

**Cartas que ganham mecânica nova ao subir de rank.** Essa é a grande lição do 7DSGC, e o GDD a aplica bem. *Prisão de Gelo* não congela no Bronze, congela no Prata e congela com bônus crítico no Ouro. Cada rank muda **o que a carta faz**, não só o número de dano. Com isso, toda fusão traz uma pequena descoberta e todo Ouro parece uma conquista.

**O rank-up do parceiro (estilo Gowther).** A *Invasão Mental* Ouro, que sobe o rank de todas as cartas do parceiro e cura os dois, é a carta mais generosa possível. Ela cria um papel de suporte que dá prazer de jogar, o que é raro. O suporte deixa de ser "o que cura" e passa a ser "o que faz o amigo brilhar". Isso gera gratidão entre os jogadores, e gratidão traz retenção social.

**Os 5 orbes com Unison Ultimate dão um clímax garantido.** Encher os orbes juntos e soltar as Ultimates no mesmo turno é a cena de anime que todo fã de shonen quer viver. O jogo produz, de forma sistemática, o momento "hype" do episódio.

---

## 3. Potencial viral e social

- **O convite é o produto.** Como o jogo é feito para dois, cada jogador ativo tende a trazer um segundo. O crescimento não depende só de mídia paga, porque a própria mecânica pede um amigo.
- **O host sharing tira a fricção da instalação.** Basta o dono da sala ter o cenário para os dois jogarem. É a mesma lógica do *Friend's Pass* de *It Takes Two*, que foi decisiva para aquele jogo virar fenômeno boca a boca.
- **O "pagante vira herói da dupla" inverte a dinâmica tóxica do gacha.** Quando o J1 tira a Super Carta de Festival e o J2 pode usar a sinergia dela no Unison Raid, a compra de um vira presente para o outro. Quem gasta é celebrado, não invejado.
- **Momentos feitos para clipe.** Cut-ins em tela cheia, painel de mangá narrado pela IA e fusões com vibração e o "clink" da moldura dourada são material pronto para TikTok, Shorts e Reels. O formato retrato é exatamente o formato desses vídeos.
- **Casais, irmãos e amigos de longa data.** O co-op para dois é um nicho emocional forte e pouco atendido no mobile. É o "jogo da dupla", algo para fazer junto todo dia.

---

## 4. Universos modulares e reskin por IA: vantagem de escala

A separação entre **Chassi Matemático** e **Camada Semântica** é a decisão de arquitetura mais inteligente do documento.

1. **Balanceamento feito uma vez, conteúdo multiplicado.** O `[Ataque Físico Rank 1: 12 Dano]` é balanceado uma vez e vira Espada Sagrada, Sabre dos Mares, Lâmina de Plasma ou Smash. Cada novo cenário reaproveita toda a engenharia de combate.
2. **Custo marginal de conteúdo muito baixo.** Um cenário novo é basicamente um conjunto de prompts, um vocabulário, um pool de relíquias e uma direção de arte, não um jogo novo. O estúdio pode lançar universos num ritmo que estúdios tradicionais não conseguem acompanhar.
3. **Vários públicos de anime com um produto só.** Fãs de fantasia medieval, de piratas, de mecha, de academia de heróis e de exorcistas urbanos recebem cada um a "sua" versão, sem precisar de licença cara.
4. **Rejogabilidade sem fim.** A IA como Mestre muda armadilhas, NPCs e narrativa a cada campanha. Duas duplas no mesmo cenário vivem histórias diferentes, e isso alimenta conversa e comparação na comunidade.
5. **Relíquias que mexem nas tags.** A *Bainha do Trovão Antigo*, que adiciona `[Relâmpago]` às espadas, mostra como a IA pode criar combos emergentes a partir de cartas básicas. Isso dá profundidade sem inflar o catálogo.

---

## 5. Por que a monetização é inteligente

- **Proteção cooperativa como princípio.** A regra de que "um amigo nunca é impedido de jogar com o outro" protege o ativo mais valioso do jogo, que é a dupla. O jogo ganha confiança do público e boa reputação desde o início.
- **O host sharing gera desejo sem bloquear.** Os dois jogam o cenário, mas só o dono guarda as Relíquias Exclusivas. O segundo jogador quer comprar porque já experimentou e gostou, não porque foi barrado.
- **O Passe da Dupla (R$ 24,90/mês) é uma assinatura com motivo social.** Um assina e o parceiro também se beneficia. É uma assinatura fácil de justificar ("é o nosso jogo"), o que tende a reduzir o cancelamento.
- **Um Festival ético, com pity garantido.** O GDD mantém o motor de receita mais forte do 7DSGC, que é o banner de Festival, mas o liga a sinergia e não a exclusão. As duplicatas de 1/6 a 6/6 dão profundidade para quem gasta muito, sem quebrar a experiência de quem não paga.
- **Várias fontes de receita para perfis diferentes.** Cenários avulsos de R$ 19,90 para quem compra conteúdo, assinatura para quem joga sempre, gacha para colecionadores e Forja de IA (R$ 4,90 a R$ 14,90) para quem gosta de personalizar. Cada perfil de jogador tem onde gastar.
- **A Forja de IA vende exclusividade real.** "Uma carta única no mundo" é uma promessa que só a IA generativa consegue cumprir, e o desejo de exclusividade é um dos motores mais fortes do gasto em jogos.

---

## 6. Público-alvo e momento de mercado

- **No Brasil, o celular é a plataforma preferida dos jogadores**, com 44,1% na Pesquisa Game Brasil 2026 ([Estado de Minas](https://www.em.com.br/tecnologia/2026/04/7407010-o-mercado-de-games-no-brasil-como-o-pais-virou-uma-potencia-gamer.html)). Os preços em reais mostram que o produto já nasce pensado para esse mercado.
- **O anime é cultura de massa.** Os assinantes pagos da Crunchyroll subiram de cerca de 15 milhões no início de 2025 para mais de 21 milhões em maio de 2026 ([Advanced Television](https://www.advanced-television.com/2026/05/08/crunchyroll-surpasses-21m-subs/)). O estilo shonen é a linguagem nativa da geração Z.
- **O deckbuilder está em alta.** A estreia de *Slay the Spire 2* mostrou que a demanda pelo gênero cresceu bastante desde o original, que vendeu 1,5 milhão de cópias até 2019 ([GamesBeat](https://gamesbeat.com/slay-the-spire-passes-1-5-million-copies-sold/)).
- **O co-op está em alta.** A Hazelight bate o próprio recorde a cada lançamento: *Split Fiction* chegou a 1 milhão de cópias em 48 horas. Mesmo assim, ninguém levou esse formato com força para o celular. O espaço está livre.
- **A IA generativa amadureceu.** O custo por geração caiu e a qualidade subiu. O momento de construir um produto com a IA no centro do design, e não como enfeite, é agora.

---

## 7. Os maiores trunfos, ranqueados

1. **Combate de 7DSGC com co-op para 2.** É a mecânica mais elogiada do mobile, com receita bilionária comprovada, ganhando a dimensão social que nunca teve.
2. **Crescimento embutido no design.** O jogo para dois pede um convite, o host sharing tira a fricção e cada jogador traz outro.
3. **O chassi matemático separado da camada semântica de IA.** O conteúdo escala com custo marginal baixo e vários públicos de anime são atendidos por um produto só.
4. **A monetização que transforma o pagante em herói da dupla.** O "Empréstimo de Dupla" inverte a inveja típica do gacha e cria satisfação compartilhada.
5. **Cartas que ganham mecânica nova ao subir de rank, mais o suporte estilo Gowther.** Toda fusão traz uma descoberta e o papel de suporte fica divertido de jogar.
6. **A fila de 4 ações com Previsão de Sinergia.** Ela resolve a coordenação no celular sem chat de voz e entrega a sensação de "combo planejado juntos".
7. **Momentos feitos para viralizar.** Unison Raid Supremo, cut-ins, painel de mangá e formato vertical funcionam como marketing orgânico.
8. **Um Passe da Dupla fácil de justificar.** É uma assinatura social com retenção ancorada na relação entre as duas pessoas.
9. **A Forja de IA e as relíquias que mudam tags.** Personalização e exclusividade reais, que só esse tipo de tecnologia permite.
10. **Um bom momento de mercado.** Mobile dominante no Brasil, anime em alta, deckbuilders e co-op em expansão, e IA madura ao mesmo tempo.

**Veredito otimista:** o Unison Spark não aposta em algo que ainda precisa ser provado. Cada pilar já gerou milhões de jogadores e centenas de milhões em receita. A originalidade está em montar esses pilares num formato que ninguém ocupa: o RPG tático shonen para jogar em dupla, no bolso.

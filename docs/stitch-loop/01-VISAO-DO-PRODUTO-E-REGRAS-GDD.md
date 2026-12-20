# Visão do Produto e Regras Vigentes (GDD 5.0)

> **Resumo para o Stitch Loop:** Projeto Ressonância é um RPG cooperativo tático de cartas para Android em retrato (`br.com.ressonancia.game`), offline-first, sem anúncios, sem gacha e sem cobrança real nesta etapa. Este arquivo resume o universo, os heróis, as mecânicas centrais e a economia vigente.

---

## 1. Produto e Escopo Atual

- **Fantasia e proposta:** dois jogadores (ou 1 jogador + parceiro bot tático) planejam juntos em turnos simultâneos, reorganizando uma mão de seis cartas, fundindo ranks (`Bronze → Prata → Ouro`), fortalecendo o parceiro e sincronizando golpes Supremos para disparar a **Ressonância Dupla**.
- **Modos implementados no APK:**
  - **Solo com bot:** o jogador escolhe Rhen ou Ilsa; o bot controla o outro herói usando apenas informações públicas permitidas (nunca lê o plano secreto do humano).
  - **Dupla local no mesmo aparelho:** tela intermediária **"Passe o aparelho"** protege o sigilo entre os dois planejamentos e votações de cena.
  - **Dupla remota privada (em `debug` / servidor local `:server`):** salas privadas de 2 jogadores com código de 8 caracteres, credencial privada e servidor autoritativo. Oculta em builds `release` até a etapa dedicada de servidor/rede.
- **Mestre de cenas:** no estágio atual, usa exclusivamente cenas preparadas (`PreparedAdventureDirector` / `OfflineNarrator` + `SceneValidator`), identificadas como cenas preparadas. **Não exige nem embute chave de API ou IA conectada.**

### Sistema de marcação de decisões (`D / B / T / F`)

| Marca | Significado | Regra para o agente |
|---|---|---|
| **D** | Direção definida pelo autor | Preservar no produto; não propor alteração. |
| **B** | Regra/recorte padrão implementável | Base vigente do código (parâmetros centralizados no catálogo). |
| **T** | Hipótese para teste e medição | Só alterar com medição controlada e aprovação. |
| **F** | Etapa futura fora do recorte atual | **Não implementar** (IA conectada, Play Billing, Pix, anúncios, matchmaking público). |

---

## 2. Linha do Tempo, Mundos e Crônica

O jogo segue **uma única linha do tempo** com eras ordenadas e memória persistente entre jornadas (**Crônica**):

1. **Presente — Solvarra (`presente`, padrão D):** fantasia medieval sombria. O *Sino do Alvorecer* rachou; suas *Lascas* criam *Ecos* que repetem lembranças de cinza. A *Ordem do Elo* forma duplas de Portadores.
   - Jornada de **5 atos** com Provas (*Travessia do Pântano* no Ato 2 e *Selos da Sentinela* no Ato 4), encontros crescentes (Eco-Lobos, Sentinela de Lasca, Sentinela Ancestral) e o chefe **Kael, General das Cinzas**.
2. **Futuro — Voltéria (`futuro_volteria`, piloto B):** megacidade neon que queima Lascas do Sino — o futuro de Solvarra. Abre após concluir a jornada de Solvarra.
   - Jornada de **5 atos**, piloto **sem Diamantes** e sem cartas à venda (13 técnicas chegam por **empréstimo pós-luta** na jornada).
   - Regra exclusiva de era: **Sobrecarga** (turnos 4/8/12 e a cada 2 turnos na Fase 2 da chefe **Aurora Perpétua**).
   - 5 **Ecos causais** leem escolhas gravadas na **Crônica** do Presente (ex.: `caravana_salva`, `vila_protegida` / `rastros_seguidos`) e alteram opções/cenas em Voltéria.
3. **Passado — Era do Molde (planejada na 0.7/F):** onde o Sino ainda é molde; prevista na linha do tempo (`docs/eras-e-economia-0.6.md`).

---

## 3. Heróis Vigentes

| Herói | Vida base (T.1/clássico) | Papel e fantasia | Supremo (`U`) | Passiva vigente |
|---|---|---|---|---|
| **Rhen Solbrand** | 80 (+10/ato na Jornada) | Ferreiro impulsivo; lâmina de brasa, impacto físico, Provocar e Guarda. | **Sol Absoluto:** remove a Guarda do alvo antes de causar 60 de dano. | **Brasa Crescente:** `+5%` de dano em cartas de Ataque por Centelha efetivamente ganha nesta luta (máx. `+30%`). Mantém o bônus após gastar `U`. |
| **Ilsa Marévia** | 60 (+8/ato na Jornada) | Estudiosa do Elo; controle (Congelar/Estilhaçar), Guarda, reflexão e promoção/apoio. | **Reescrever Destino:** 30 em todos os inimigos, −2 de Carga em cada chefe/elite sobrevivente, +15 de Guarda em cada herói. | **Calmaria:** se ninguém da dupla perdeu Vida no turno anterior, ganha `+1 Centelha` no início do turno (respeitando o teto de 2/turno; não ativa no T1). |

---

## 4. Mecânicas Centrais de Combate (GDD 5.0)

- **Mão e compra:**
  - Cada baralho tem **12 cartas físicas** (3 cópias de cada uma das 3 habilidades do herói + 3 cópias da **Ponte** compartilhada pela dupla). O Supremo fica no slot `U` fora da mão.
  - Mão de **6 posições em leque**, com a primeira posição à esquerda marcada como borda da Ponte.
  - Compra **1 carta física Bronze por vez à direita**, resolvendo todas as fusões em cascata antes da próxima compra. Compra ocorre apenas no setup e no início dos turnos seguintes (T1 reaproveita o setup).
- **Fusão automática adjacente:**
  - Cartas vizinhas com o mesmo `abilityId`, ambas abaixo de Ouro e nenhuma **Inspirada**, fundem automaticamente da esquerda para a direita: `1+1=2 (Prata)`, `2+1=3 (Ouro)`, `2+2=3 (Ouro)`. Ouro nunca funde.
  - Os `physicalCardId` e donos originais ficam preservados dentro da pilha resultante; ao sair da mão, cada carta física volta separada como Bronze ao descarte de seu respectivo dono.
  - Fusão no turno por ação ou Ponte gera **no máximo 1 Centelha** por ação ao dono da mão (compra e remoção de Inspirada geram 0).
- **Planejamento e ações:**
  - **1 movimento grátis (`M`)** + **3 ações pagas** (`Mover pago`, `Jogar`, `Ponte`, `Supremo` ou `Passar`) + **1 descarte livre** opcional no fim do turno.
  - Comandos referenciam `physicalCardId` (ou `U`) e âncora/alvo físico — nunca índice visual solto.
  - **Resolução intercalada:** `M` da Iniciativa → `M` do outro → `1/1`, `2/2`, `3/3` (sempre quem tem Iniciativa age primeiro; Ilsa começa no T1 e a Iniciativa alterna ao fim do turno).
- **Ponte e Promoção (Elo):**
  - **Ponte:** envia a pilha à primeira posição (borda esquerda) da mão do parceiro, marcando-a como **Em trânsito** até o fim do turno (não pode ser jogada, movida, reenviada ou promovida). Se fundir com Ponte do receptor, **ambos ganham +1 Centelha** (dentro do teto individual).
  - **Promoção (Elo):** aumenta o rank da carta alvo sem criar cópia física e aplica **Inspirada** até o próximo início de turno (bloqueia fusão até lá).
- **Centelhas, Supremo (`U`) e Ressonância Dupla:**
  - Medidor de **6 Centelhas**, teto de **2 ganhos por herói/turno**.
  - Atingir 6 ao fim do turno acende `U` no **início do turno seguinte** (janela de **2 turnos**; se expirar sem usar, volta a 3). Usar `U` bloqueia novos ganhos no restante do turno.
  - **Ressonância Dupla:** dispara imediatamente se ambos os heróis executarem seus Supremos no mesmo turno (dano fixo e controle ignorando Resistência).
- **Ordem do turno (resumo):** expirar Guarda/reflexão/proteção anterior → acender `U` e reiniciar teto → aplicar Calmaria → remover Inspirada e fundir (0 Centelha) → comprar → planejar/confirmar → resolver `M` e `1..3` + Ressonância Dupla → inimigos agem da esquerda para a direita → descartes/fim de turno, +1 Carga em chefes, alternar Iniciativa, revelar intenções seguintes e **salvar antes de animar**.

---

## 5. Rulesets Vigentes e Economia por Descoberta

### Rulesets no código (`RulesetCatalogue.kt`)

| Ruleset | Onde é usado | Características principais |
|---|---|---|
| **`5.0-J.4`** | **Padrão offline em Solvarra** (`0.7.0`) | Kit base novo (`Golpe de Forja`, `Muralha Rubra`, `Clamor da Forja`; `Agulha de Cristal`, `Elo de Ressonância`, `Véu Espelhado`), **Inspiração 1 por herói/turno**, `MultiHit` com transbordo, bônus fixo só no alvo principal em área e **18 técnicas** em 6 pacotes (`Fúria de Ki`, `Lâmina Lendária`, `Grande Rota`, `Gelo Sagrado`, `Invocações`, `Alquimia`). Todas as **18/18 técnicas passaram na `D1-A`** e estão à venda por Diamantes (`40 ◆`, 1ª compra `20 ◆`); `TEST_LOAN` também empresta em builds de teste. |
| **`5.0-J.2`** | **Voltéria**, saves antigos e cálculo do orçamento econômico | Mantém kit anterior + 3 cartas do Presente (`Bigorna Firme` à venda; `Runa da Fissura` e `Ponte de Geada` fora da venda) + 13 cartas de Voltéria por empréstimo pós-luta (fora da loja). |
| **`5.0-J.1`** | **Dupla remota** (protocolo 3) | Jornada clássica de 5 atos em salas remotas. |
| **`5.0-T.1` / `5.0-T.2`** | **Aventura clássica** (arco fixo Taverna → Encontro → Fogueira → Kael) | Sem deckbuilding nem Diamantes; preserva compatibilidade de referência. |

### Economia por descoberta (`docs/eras-e-economia-0.6.md`)
- **Chave única de conquista:** `ach:{eraId}:{siteId}:{variantId}:{kind}` e `oneoff:{achievementId}`. Cada rota/final/feito paga **uma única vez por perfil** (repetir rota não gera Diamantes novos).
- **Regra dos ~30% grátis (`r = P/C` entre `0,25` e `0,35`):** quem joga de graça e explora tudo consegue comprar cerca de 30% do valor em Diamantes da era. No `5.0-J.2` implementado: Presente `P = 90`, `C = 260` (`r = 0,346`); Voltéria `P = 155`, `C = 520` (`r = 0,298`).
- **Sem pay-to-win (Paridade `D1-A`):** cartas alternativas são *sidegrades* ("ganha X, perde Y"). Nenhuma carta pode ir à loja sem passar no critério bilateral `D1-A` (`|Δ mediana de turnos| ≤ 0,5`, `|Δ derrota| ≤ 3 pp` em `nov+nov` e `bot+bot`, `|Δ derrota Kael nov+nov| ≤ 5 pp`, sem dominância em `4/4`).

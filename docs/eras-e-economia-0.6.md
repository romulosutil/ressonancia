# Eras e economia por descoberta (0.6)

30/10/2026 · Decisões do autor sobre [cartas-mundos-0.6.md](cartas-mundos-0.6.md) e [etapa-cartas-0.6-arquitetura.md](etapa-cartas-0.6-arquitetura.md), aprovados com duas mudanças: **Diamante não se ganha duas vezes** e **o motor de mundo é uma linha do tempo com eras que se lembram**. Discussão feita com o skill `gamedev:rpg`. É design: nada foi implementado, simulado ou jogado. Marcas D/B/T/F como no GDD 5.0. Onde este documento contradiz os dois anteriores, vale este.

## 1 Decisões do autor (D)

1. **Diamante só por descoberta.** Cada conquista paga uma vez por perfil. Jogar de novo e seguir outro caminho paga o que é novo; repetir o mesmo não paga nada.
2. **Para ter o catálogo inteiro é preciso gastar.** Quem joga de graça e explora tudo compra cerca de **30%** das cartas de Diamante de cada era. *Medida (D, 03/11/2026, PA-1 da Etapa 6):* por valor em cada era (r = P/C, §2.2) e por contagem no acumulado das eras abertas, porque com moeda única quem joga escolhe em que era gasta.
3. **Uma linha do tempo só.** Solvarra é o Presente. Voltéria é **um** futuro dela. Pode haver um futuro mais perto ou mais longe e um passado, sempre na mesma linha.
4. **O mundo lembra sempre.** O que a dupla muda numa era continua mudado nas jornadas seguintes (Crônica, §4).
5. **Anúncio** só se render receita indireta sem furar a economia (§5).

## 2 Economia por descoberta

### 2.1 Chave da conquista (B)

O livro-razão continua só de anexar e idempotente pela chave. Muda **o que entra na chave**:

- Hoje: `reward:{journeyId}:{nodeId}:{kind}`. Jornada nova = ID novo = paga de novo.
- Novo: `ach:{eraId}:{siteId}:{variantId}:{kind}`, sem ID de jornada. Exemplos: `ach:presente:ponte_brasas:caravana:FIGHT`, `ach:futuro_volteria:coracao_rede:final_lembranca:ENDING`.
- "Jornada concluída +20" deixa de existir; cada **final** é uma conquista (`kind = ENDING`).
- Conquistas de feito ("primeiro Em uníssono") ficam como `oneoff:{achievementId}`.
- Repetir luta após derrota já não pagava; continua igual.

### 2.2 Orçamento por era (B; T no valor)

O total grátis de uma era é uma **constante do catálogo**:

```
P(era) = Σ valor(chave)  sobre todas as chaves autorais da era (todas as variantes de eco incluídas)
C(era) = custo em Diamantes das cartas da era (o desconto único da 1ª compra do perfil entra só no C do Presente; demais eras usam N × 40 ◆)
r(era) = P / C        alvo B: 0,30   faixa aceita: 0,25–0,35
```

O orçamento manda e os valores por chave se ajustam a ele, e não o contrário. Um teste de catálogo soma as chaves e falha se `r` sair da faixa ou se surgir chave fora do catálogo.

**Solvarra hoje:** P = 105 (atos 10+15+15, Kael 25 + conclusão 20, duas conquistas 20) e C = 6 cartas = 220, então r = 0,48. Para chegar a 0,30, há duas saídas:

| Opção | Conta | Leitura |
|---|---|---|
| **A (escolhida pelo autor, D):** ampliar o catálogo do Presente para 9 cartas | C = 20 + 8×40 = 340, P ≈ 105 → r = 0,31 | Mais ralo em vez de menos prêmio; as três cartas estão em §2.6 |
| B: reduzir os prêmios | P ≈ 66 com C = 220 | Mais simples, mas a primeira sessão fica mais pobre (o mercador do ato 3 já era o ponto fraco, modelo 0.3 §2) |

> **Alinhamento ao código (`CollectionCatalogue`, `PlayerCollection`, `Sku`, `AchievementCatalogue`):**
> - **Desconto da 1ª compra (`FIRST_PURCHASE_PRICE = 20 ◆`):** `PlayerCollection.nextPriceFor` / `Sku.chargeFor` aplica os `20 ◆` **uma única vez por perfil** (enquanto `purchaseIds.isEmpty()`), independentemente da era ou carta. No orçamento por era, esse desconto entra apenas em `C(Presente)` (`AchievementCatalogue.shopCost`); as eras seguintes usam preço cheio de catálogo (`AchievementCatalogue.eraCardCost = N × 40 ◆`).
> - **Presente implementado (`5.0-J.2`):** 7 cartas à venda (as 6 da 0.3.0 + `Bigorna Firme`; `Runa da Fissura` e `Ponte de Geada` ficaram fora da loja após a paridade da Etapa 2) e o final reduzido de 20 para 5 (`REWARD_ENDING = 5`), resultando em `P(Presente) = 90`, `C(Presente) = 20 + 6×40 = 260 ◆` e `r = 0,346` (`AchievementCatalogueTest`). Com todas as 9 cartas do Presente à venda: `C = 340 ◆` e `r = 0,265`.

Os ecos (§3.3) **acrescentam chaves** e, portanto, P. Cada variante nova entra no orçamento da sua era. Quem descobre mais ganha mais, mas dentro do mesmo teto.

**Voltéria no catálogo (`AchievementCatalogue.eraCards("futuro_volteria")`):** **13 cartas** (6 de Rhen, 6 de Ilsa e a Ponte combinada `Alvorada Dupla`), com valor facial `C(Voltéria) = 13 × 40 = 520 ◆` (sem repetir o desconto da 1ª compra do perfil), `P(Voltéria) = 155` e `r = 155/520 = 0,298`. Todas as 13 permanecem fora da loja na 0.6/0.7 (`onSale = false`, `Era.payable = false`), chegando apenas por empréstimo na jornada (`postFightLoans = true`). *(Estimativa histórica de 30/10/2026: 12 cartas / 480 ◆ e P ≈ 144, antes de a `Alvorada Dupla` entrar no cálculo de `eraCards` na Etapa 5.)*

### 2.3 Por que não vira pagar para ganhar

As cartas são **alternativas** (`alternativeTo`, "Troca: ganha X, perde Y"). A escassez obriga a escolher um estilo de deck, mas não deixa quem joga de graça mais fraco. A paridade de sidegrade (cartas-mundos §7.1) é a condição para essa economia ser honesta: **nenhuma carta é vendida sem passar nela**.

### 2.4 Brechas fechadas

| Brecha | Regra |
|---|---|
| O Super Narrador gera encontros e cenas variados | Só conquistas **autorais do catálogo** têm chave. O Narrador escolhe entre elas e nunca cria chave. Assinar não aumenta P. Sem isso, "pagar → aleatório → moeda" volta pela porta dos fundos (modelo 0.3 §1.4). |
| Fonte renovável (anúncio, bônus diário) | Nenhuma fonte renovável dá Diamante (§5). "Primeira vitória do dia" continua adiada. |
| Rota que paga menos | Cada rota paga uma vez; quem quer tudo faz as duas, em jornadas diferentes. A rota volta a ser escolha de jogo. |
| Dupla remota | Cada perfil registra as próprias chaves. O convidado ganha o que é novo **para ele**. |
| Empréstimo de carta de rota | Continua T e não conta em P (não é Diamante). |

### 2.5 Migração (save-systems)

Na coleção v2 (arquitetura §5):
- O saldo atual é **preservado, sem estorno**, mesmo de quem repetiu jornadas.
- As chaves v1 do tipo `reward:{journeyId}:{nodeId}:{kind}` são mapeadas para `ach:presente:{nodeId}:{opção}:{kind}` e marcadas como já resgatadas; elas não pagam de novo.
- A entrada de migração no livro-razão tem origem `ADJUST` e valor 0, com a lista das chaves marcadas, para auditoria.

### 2.6 Três cartas novas do Presente (D quanto ao número; B nos efeitos)

Hoje, das 7 cartas-base de J.1, só Impacto, Investida, Prisão e Véu têm alternativa à venda. **Postura do Leão, Elo de Inspiração e Ponte Flamejante não têm nenhuma.** As três cartas novas preenchem esse buraco, uma para cada.

| id | Nome | Dono | Tipo | Arquétipo | Efeito B / P / O | `alternativeTo` · Troca |
|---|---|---|---|---|---|---|
| `bigorna_firme` | Bigorna Firme | Rhen | Postura | o corpo vira bigorna e apoio | B: até o fim do turno, Rhen recebe 30% menos dano e ganha 4 de Guarda. P: 40%, 6 de Guarda; Ilsa ganha 4 de Guarda. O: 50%, imune a efeitos negativos; 8 de Guarda em cada herói | `postura_leao` · Ganha proteção própria maior e Guarda para a dupla; perde Provocar e o contra-ataque, então os golpes voltam a escolher alvo e Ilsa fica exposta |
| `runa_da_fissura` | Runa da Fissura | Ilsa | Inspiração | ler o ponto fraco do inimigo | B: aplique Estilhaçar a um inimigo. P: 4 de dano e Estilhaçar. O: 6 de dano e Estilhaçar; o próximo Ataque de Rhen neste turno +4 | `elo_inspiracao` · Ganha preparar o alvo para qualquer golpe desde o Bronze; perde toda promoção (não leva cartas ao Ouro nem gera fusão) e o Exílio do Ouro. Conta como o Elo/Inspiração do turno |
| `ponte_de_geada` | Ponte de Geada | Ponte | Ponte | travessia de gelo que protege quem passa | B: 7 e 3 de Guarda a quem jogou. P: 11 e 5 de Guarda. O: 16, Congelar o alvo respeitando Resistência, 6 de Guarda. Pode ser enviada à dupla | `ponte_flamejante` · Ganha Guarda desde o Bronze e Congelar no Ouro; perde cerca de um terço do dano e o Chamuscar |

**Regras e dependências:**

- **Só campos que já existem** em `CardRankSpec`: `postureDamageReductionPct`, `selfGuardGain`, `allyGuardGain`, `allHeroesGuardGain`, `appliesPostureDebuffImmunity`, `appliesShatter`, `baseDamage`, `rhenNextAttackBonusFixed` e `appliesFreeze`. Não há op nova.
- Mesmo assim, as três dependem do **item 1 da fase 0.6.0** (`EffectInterpreter`). Hoje Postura, Elo, Véu e Ponte têm código por ID no motor (`GameEngine.kt:198`, `:245`, `:251`) e na assistência ao plano (`PlanAssistanceRules.kt`). Uma carta nova desses tipos não funciona antes de o motor ler as ops.
- **Ponte alternativa:** vale a regra da Ponte da dupla (arquitetura §8, decisão 3). A dupla escolhe uma Ponte só, com o mesmo ID nos dois decks e 3 cópias em cada, e a fusão entre os heróis continua igual. **Aprovado pelo autor em 30/10/2026 (D).** A regra vale para toda Ponte alternativa, inclusive os golpes combinados de Voltéria.
- **Runa da Fissura:** o Estilhaçar desde o Bronze é o mesmo caso-limite do Marcador Laser (cartas-mundos §7.1). Entra no harness de paridade junto com o Impacto do Alvorecer Ouro (26 × 1,5).
- Raridade (só moldura): Bigorna Comum, Runa Rara, Ponte de Geada Rara.
- **Arte:** use o bloco de estilo de Solvarra e o bloco do herói do guia do Flow, com foco nos 60% da esquerda e sem texto.
  - Bigorna: Rhen firme com a espada cravada no chão como uma bigorna, faíscas subindo, Ilsa em silhueta protegida atrás.
  - Runa: os dedos de Ilsa traçam uma runa de fios dourados que racha, como cristal, o ponto de luz no peito de uma silhueta de Eco.
  - Ponte: arco de gelo marfim-ciano entre duas mãos, brasa fraca refletida no gelo.

**Conta do Presente (meta de design em 30/10/2026):** 9 cartas compráveis, C = 340, P = 105, r = 0,31, dentro da faixa. Quem joga de graça e explora tudo compra 3 (20 + 40 + 40). As outras 6 custam 240 Diamantes pagos. *(No implementado `5.0-J.2`, como visto em §2.2: 7 cartas à venda, C = 260, P = 90, r = 0,346; com todas as 9 cartas do Presente à venda, C = 340 e r = 0,265.)*

## 3 Linha do tempo

### 3.1 Eras (B; o primeiro recorte fica em aberto)

| Era | O que é | Regra de era (W-1) | Marca |
|---|---|---|---|
| Passado: **Era do Molde** (nome D) | O Sino ainda é só um molde, e a Ordem do Elo está nascendo; bronze, cobre, verde-musgo, luz de dia | A criar (T) | D: entra na 0.7 |
| **Presente: Solvarra** | A jornada atual, grátis | Nenhuma | D, vigente |
| Futuro próximo | Possível: Solvarra industrial, a primeira cidade a queimar Lascas | A criar | F |
| **Um futuro: Voltéria** | A megacidade neon que queima as Lascas do Sino. A Aurora é um Eco gigante do "dia perfeito" | Sobrecarga (cartas-mundos §2.2) | B, piloto 0.6 |
| Futuro distante | Possível | A criar | F |

Uma linha do tempo só, com eras **ordenadas**. Mil Degraus e Rabiscópolis não cabem nela e ficam F, como linhas paralelas, se um dia fizerem sentido.

**História (B):** a Lasca que abre a Fenda é o próprio tempo do Sino. Viajar é seguir a memória guardada na Lasca. O gancho da cartas-mundos §1 continua o mesmo; muda só o destino: Voltéria não é outro mundo, é o que Solvarra vira.

### 3.2 Locais e âncora visual (B)

O cenário "se lembra, mas é bem distinto": cada **local** existe em várias eras e mantém **uma âncora visual** que o olho reconhece em todas. O resto muda: material, luz, paleta, escala e habitantes.

| Local | Passado | Presente | Voltéria | Âncora |
|---|---|---|---|---|
| Ponte das Brasas | Andaime de madeira sobre o rio | Arco de pedra com brasa | Viaduto do trem magnético | O arco e o leito seco do rio |
| Taverna do Elo | Casa dos fundidores | Taverna | Estação de trem | A lareira circular |
| Sino do Alvorecer | Molde a céu aberto | Sino rachado | Lasca-bateria no Coração da Rede | O anel |
| Ruínas da Sentinela | Templo inteiro, com a Sentinela em serviço | Ruínas | Torre de Transmissão | A silhueta da escadaria |

**Regra de arte:** o guia do Google Flow ganha o bloco fixo `[ANC:local]`, uma frase da âncora que se repete igual em todas as eras. O checklist de aprovação pergunta "dá para reconhecer o local sem legenda?".

### 3.3 Ecos causais (B)

Um **eco** é uma regra de dado: "se o fato F está em vigor, então no local L da era E acontece X". O X pode ser trocar ou acrescentar uma opção, mudar o encontro, mudar a Carga inicial ou mudar a cena e as falas.

| Origem → destino | Fato | O que muda |
|---|---|---|
| Passado → Presente e Voltéria | `sino_temperado` (Rhen tempera o Sino com o fundidor, numa Prova) | Presente: Kael começa com −1 de Carga, e a Fase 2 vem 20 de Vida mais cedo (troca). Voltéria: a Aurora ganha a opção "lembrar" no ato 5 e um final próprio |
| Presente → Voltéria | `caravana_salva` | A caravana virou o Mercado Suspenso, com loja aberta no ato 2 |
| Presente → Voltéria | `vila_protegida` / `rastros_seguidos` | O Distrito Velho tem uma praça com estátua da dupla (só cena) ou uma rota de manutenção aberta (opção sem luta) |
| Voltéria → Passado | `senha_da_rede` (Ilsa lê a senha) | No Passado, a porta selada da Ordem se abre. Viaja informação, não objeto, então não há paradoxo |

**Regras do motor:**

1. Dentro da jornada, os fatos só se acumulam e são gravados na **transição confirmada**, nunca no nó.
2. Um eco **lê** fatos e nunca cria fato, no mesmo espírito de "gatilho não gera gatilho". O fato vem só da escolha confirmada.
3. O motor avalia na **ordem de jogo**, não na ordem do calendário. Uma luta já resolvida nunca muda.
4. A consequência mecânica aparece antes de confirmar (GDD §5): "Isto muda Voltéria: abre a rota de manutenção". A cena exata pode ser surpresa.
5. **Eco persistente com número é troca:** ganha X, perde Y, validada na simulação e dentro do orçamento de ameaça do Narrador. Isso vale porque ele dura para sempre (§4). Eco de cena ou de opção nova pode ser livre.
6. Toda variante que um eco cria tem **chave própria** (§2.1) e entra em P.
7. Um eco que aponta para uma era que a pessoa não tem não dispara e não aparece. Não há aviso de "compre para ver".

### 3.4 Jornada através das eras (B)

- O motor de jornada (3–6 atos, grafo como dado) ganha `eraId` por ato. Entre os atos, a Lasca abre a Fenda e a dupla escolhe a era do próximo ato. É uma escolha de nó como as outras, com a consequência mostrada antes.
- Jornada de 5 atos (exemplo): Presente → Presente ou Passado → acampamento → Voltéria → chefe na era que os fatos apontarem. Atos, níveis e Vida por ato seguem J.1.
- **Vários finais**, conforme a combinação de fatos da Crônica e da jornada. Cada final é uma conquista única.
- A jornada de uma era só continua válida: quem tem só o Presente joga a Solvarra de hoje, com ecos do Presente para o Presente.

## 4 Crônica: o mundo lembra sempre (B)

A Crônica é a memória da linha do tempo **no perfil**, fora do save da aventura, como a coleção.

- **Pivôs:** cada fato persistente pertence a um pivô com resultados exclusivos (`ponte_brasas.caravana = SALVA | PERDIDA`). A Crônica guarda **o último resultado confirmado** de cada pivô. Escolher diferente numa jornada futura **reescreve** a história, e as eras seguintes mudam de volta.
- **Determinismo:** ao começar, a jornada congela uma **cópia da Crônica** no próprio save (`chronicleSnapshot`, `@EncodeDefault(NEVER)`). A jornada lê só essa cópia mais os fatos dela. Mudanças de outra jornada nunca alteram uma jornada em curso, e o replay do relatório usa a cópia gravada.
- **Escrita:** ao confirmar uma escolha de pivô, a Crônica grava o resultado de forma atômica e idempotente pela chave `{journeyId}:{pivotId}`. Desistir no meio mantém o que já foi confirmado.
- **Dupla no mesmo aparelho:** um perfil, uma Crônica.
- **Dupla remota (D, 30/10/2026):** vale a Crônica do anfitrião, congelada no início e transmitida. A Crônica do convidado não muda, mas ele ganha as chaves de Diamante novas para ele.
- **Códex:** a tela da linha do tempo mostra cada local por era, os pivôs e os resultados já vistos. É o motivo para rejogar no lugar do farm, e mostra "há algo novo aqui" sem dizer o quê.
- **Reescrever a Crônica (B):** opção de voltar ao começo da linha do tempo, com confirmação. Não apaga Diamantes, cartas nem chaves resgatadas.
- **Narrador:** lê a Crônica como `facts[]` de entrada. A IA pode citar um fato antigo ("vocês salvaram essa caravana há duas viagens"), mas nunca escreve na Crônica fora da escolha confirmada.

## 5 Anúncio (resposta ao autor; F)

**Existe receita indireta:** a rede de anúncios (por exemplo, AdMob) paga por impressão ou por anúncio recompensado assistido. O jogo não precisa dar Diamante para receber; a recompensa ao jogador pode ser outra coisa.

- **Decidido (D, 30/10/2026): botão opcional na tela de resultado ao fim da jornada**, "Assistir anúncio: ganhar uma Pista do Sino", com no máximo um por jornada concluída. É o único lugar com anúncio no jogo.
- O anúncio recompensado, opcional, dá uma **Pista do Sino**. Ela revela que existe um eco ou um final não descoberto num local e numa era, sem dizer como chegar. Encaixa na economia por descoberta, não dá poder nem moeda e não fura a escassez.
- Fora: anúncio no combate, intersticial forçado, banner na arena e qualquer anúncio que dê Diamante.
- **A verificar antes de ligar:** a receita por mil impressões no Brasil para este público (não estimada aqui), o ECA Digital e as regras de anúncio para menores, a política de Famílias do Google Play e o consentimento de dados. Sem esses números, o anúncio fica F e **não entra em nenhum APK desta etapa**.

## 6 Impacto na arquitetura 0.6

| Item da arquitetura | Mudança |
|---|---|
| §3 `World` | Vira `Timeline(id, eras[])`, `Era(id, ordem, regra W-1, paleta, peles de inimigo)`, `Site(id, âncora)`, `SiteEraVersion(site, era, cena, encontros, opções)`, `EchoRule(condição sobre fatos, efeito)`, `Pivot(id, resultados[])` |
| §4 Narrador | `NarratorDecision.facts[]` passa a separar fatos de jornada de resultados de pivô; o `SceneValidator` recusa chave de conquista fora do catálogo |
| §5 Migração | Coleção v2: chave `ach:`, livro-razão migrado (§2.5), Crônica no mesmo arquivo ou em arquivo irmão com escrita atômica e `.bak` |
| §6 Fase 0.6.0 | Recorte decidido (D): Presente + Voltéria, com 3 pivôs e 4–6 ecos Presente → Voltéria, a Crônica e o códex mínimo. Passado na 0.7 |
| §7 Testes novos | `r(era)` dentro da faixa e soma das chaves igual a P; chave nunca credita duas vezes através de jornadas, salvar/carregar e migração; eco não cria fato; jornada em curso ignora uma Crônica alterada por fora; replay idêntico com `chronicleSnapshot`; reescrever um pivô reverte o eco nas eras seguintes |

## 7 Pendências do autor

1. ~~Recorte de Solvarra para r = 0,30~~ **Decidido:** opção A, com 3 cartas novas (§2.6). A regra da Ponte da dupla foi aprovada (D). Os efeitos seguem B até a simulação de paridade.
2. **Decidido:** na 0.6, só Presente + Voltéria; o Passado entra na 0.7.
3. **Decidido:** o Passado se chama Era do Molde. Os nomes de um eventual futuro próximo ou distante continuam em aberto (F).
4. **Decidido:** na dupla remota vale só a Crônica do anfitrião.
5. **Decidido:** o anúncio é um botão opcional na tela de resultado e dá uma Pista do Sino (§5). Continua F até verificar a receita, o ECA Digital e a política de Famílias do Google Play.

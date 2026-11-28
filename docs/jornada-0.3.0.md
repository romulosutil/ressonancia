# Jornada 0.3.0 — especificação de desenvolvimento

28/10/2026. Direção do autor: a aventura vira uma **jornada de 3 a 6 atos** com escolhas; cada ato sobe o nível; antes de cada luta o jogador escolhe o deck (cartas base + ganhas/compradas); loja de cartas paga com **Diamantes**, ganhos jogando (anúncio recompensado é F). Refinar o primeiro mundo antes do segundo. Telas iniciais sem scroll.

Marcas: **D** direção, **B** regra padrão sem validação de balanceamento, **T** hipótese a testar, **F** fora deste APK.

## 1 Decisões de arquitetura (D)

1. **Ruleset novo `5.0-J.1`, conteúdo `0.3.0`**, registrado em `supportedRulesets`. Base: T.2 + override do Elo do cand4 + `retryVariesSeed=true`. **`defaultRuleset` continua T.2** (servidor, dupla remota e testes de compatibilidade). O app usa `RulesetCatalogue.journeyRuleset` explicitamente para "Nova jornada".
2. **T.1/T.2 congelados byte a byte.** Goldens de estado e de comportamento não podem mudar. Campos novos em `AdventureState`/`CombatState` só com `@EncodeDefault(EncodeDefault.Mode.NEVER)` e default nulo/vazio, para não aparecerem na serialização das aventuras antigas.
3. **Jornada é dado, não `when` sobre enum.** Um `JourneyDefinition` (atos, nós, opções, consequências, inimigos por nível) no catálogo; um `JourneyDirector` gera `ValidatedScene` a partir dele. O grafo fixo atual (`AdventureNodeId`) fica para T.1/T.2/remoto.
4. **A jornada também roda na dupla remota** (sala no mesmo Wi-Fi, servidor local). Salas T.1/T.2 existentes continuam abrindo. Comandos novos (deck, bênção, compra no mercador) entram com versão de protocolo nova e compatibilidade declarada; clientes antigos recebem recusa clara, nunca estado corrompido.
5. **Coleção e Diamantes são do perfil do aparelho**, persistidos em arquivo próprio (`ressonancia_collection_v1.json`), fora do save da aventura, com escrita atômica. Não alteram os bytes do save T.2.
6. Números de nível, inimigos por ato, preços e recompensas ficam no catálogo central. Prévia, bot e UI leem dali.

## 2 Jornada do primeiro mundo (B)

Nível do grupo = número do ato (1–5). O motor aceita definições de 3 a 6 atos; o primeiro mundo usa 5.

| Ato | Nível | Cena | Opções (consequência mostrada antes de confirmar) |
|---|---|---|---|
| 1 | 1 | Taverna do Elo | **Proteger a vila**: 2 Eco-Lobos · **Seguir os rastros**: Sentinela + Eco-Lobo (Kael perde 1 de Carga inicial) |
| 2 | 2 | Estrada das Brasas | **Escoltar a caravana**: 3 Eco-Lobos, +Diamantes extras · **Atravessar o pântano**: sem luta, −15% da Vida máx. de cada herói, **empresta** 1 carta à escolha entre 2 até o fim da jornada |
| 3 | 3 | Acampamento | **Descansar**: Vida cheia · **Preparar a Ponte**: cura parcial e bônus de Ponte até o fim · **Visitar o mercador**: cura parcial e abre a loja |
| 4 | 4 | Ruínas da Sentinela | **Enfrentar a Sentinela Ancestral** (elite + Eco-Lobo): **empresta** 1 carta à escolha entre 2 até o fim da jornada + Diamantes de elite · **Contornar pelas ravinas**: 2 Eco-Lobos, Kael começa com +1 Carga |
| 5 | 5 | Portão de Cinzas | Kael (chefe). Abertura depende das escolhas anteriores |

- Toda escolha mostra a consequência mecânica antes da confirmação (GDD §5). Na dupla, voto com líder narrativo alternado, como hoje.
- **Subir de nível (B):** ao concluir cada ato, +10 Vida máx. para Rhen e +8 para Ilsa (nível 5: 120/92) e cura igual ao ganho. Caídos voltam como hoje.
- **Bênçãos de jornada (B, direção do autor):** a cada subida de nível a dupla escolhe 1 de 3 bênçãos sorteadas (seed da jornada), válidas até o fim da jornada. Exemplos: "+5% de dano" (herói ou dupla), "+6 Vida máx.", "Ponte causa +3", "Estilhaçar dá +60% em vez de +50%", "começa cada luta com +1 Centelha", "Guarda inicial 8", "Elo Bronze +2". Algumas são **de dupla** e só valem quando os dois cooperam (ex.: "quando Ilsa congela, o próximo ataque de Rhen no alvo +10%"). Números no catálogo, respeitando os tetos (`fixedBonusCap`, `offensivePctCap`). Na dupla, voto com líder narrativo alternado; no solo, o jogador escolhe pelos dois.
- **Sinergia visível (D):** toda carta declara o que prepara para o parceiro ou do que se beneficia (Estilhaçar, Congelar, Chamuscar, Guarda aliada, Elo, Ponte). A tela de deck mostra os pares de combo entre os decks escolhidos; no combate, uma carta "armada" pelo parceiro (alvo estilhaçado, congelado, Elo pendente) ganha destaque com o bônus da prévia do motor. As cartas novas têm, cada uma, um gancho explícito com o parceiro.
- **Inimigos por nível (B):** escalam por configuração derivada com números explícitos (padrão do T.2), não por multiplicador escondido. A Sentinela Ancestral é a Sentinela com números de elite.
- **Kael (B, a calibrar):** chefe do ato 5, contra heróis de nível 5 e deck escolhido. A discrepância relatada pelo autor é tratada pela curva: ato 4 com elite e Kael recalibrado.
- **Metas de simulação (T)** para calibrar: lutas comuns com mediana de 3–5 turnos; elite 4–6; Kael 6–8 para competentes; derrota de nov+nov na 1ª tentativa de Kael entre 4% e 10%; competentes ≤2%; cooperar continua mais rápido que jogar sozinho.
- Repetir luta e recomeçar continuam disponíveis em toda luta.

## 3 Coleção e deck (B)

- **Desbloquear uma carta dá direito às 3 cópias físicas.** Isso preserva a fusão de ranks.
- **Deck por herói = 3 Pontes Flamejantes (obrigatórias) + 3 habilidades próprias × 3 cópias = 12 cartas.** Preserva a identidade cooperativa e o tamanho atual.
- Base desbloqueada: Rhen (Impacto do Alvorecer, Postura do Leão, Investida Rubra); Ilsa (Prisão de Cristal, Elo de Inspiração, Véu Espelhado).
- Antes de cada luta da jornada, tela de deck **pré-preenchida com o último deck** de cada herói; confirmar com um toque. Repetir a luta reusa o deck.
- IDs físicos continuam `"{herói}_{habilidade}_{n}"`; dono preservado na Ponte.
- **Cartas novas são alternativas, não versões mais fortes (D).** Usam só efeitos que o motor já resolve (dano, área, remover Guarda, Chamuscar, Congelar, Atordoar, Estilhaçar, Guarda própria/aliada). Proposta inicial, números a calibrar:
  - Rhen: **Corte Solar** (já existe no catálogo e tem arte), **Lâmina Ascendente** (dano + onda secundária), **Brado Rubro** (Guarda própria e aliada + dano pequeno).
  - Ilsa: **Lança de Cristal** (remove Guarda, Estilhaçar no Ouro), **Nevasca Fina** (dano em todos, Congelar no alvo no Ouro), **Geada Protetora** (dano + Guarda aliada).
- O bot deve usar qualquer carta de dano pelo caminho de prévia; cartas novas não podem depender de regra exclusiva do bot.

## 4 Diamantes e loja (B)

- Ganhos (B): luta comum 5, elite 10, Kael 25, jornada concluída +20, opção "Escoltar a caravana" +10. Repetir uma luta não paga de novo a mesma vitória (idempotente pelo ID da vitória confirmada).
- Preço (B): 40 Diamantes por carta; **a primeira compra custa 20 (T)** para caber no mercador do ato 3.
- Conquistas únicas (T): +10 na primeira vitória sobre Kael e +10 na primeira "Em uníssono".
- **Carta emprestada (T):** as cartas ganhas nas rotas valem só até o fim da jornada (experimentar antes de comprar); entram no deck como as desbloqueadas e aparecem marcadas. Desbloqueio permanente só pela loja. Detalhes e alternativa em `docs/modelo-negocio-0.3.md`.
- O relatório JSON registra ganhos e gastos de Diamantes com origem (jogo, conquista, ajuste), para o piloto futuro.
- Loja acessível pela tela inicial e pelo mercador do ato 3. Mostra efeito por rank, herói dono, preço e saldo; compra exige confirmação; saldo nunca negativo.
- **F:** anúncio recompensado após o resultado de uma luta ou jornada (GDD §13.1) e compra de Diamantes com dinheiro. Nesta versão existe só a interface interna de "oferta de bônus", sem botão visível, sem SDK, sem rede, sem cobrança.

## 5 Telas iniciais (D)

Cabem em retrato de 360×640 dp sem scroll, com fonte 100%. Até 130% pode rolar, mas a ação principal fica visível sem rolar.

- **Início:** Continuar (se houver), **Nova jornada**, **Coleção e loja** (saldo de Diamantes visível), **Diário**, **Mais** (como jogar, opções e relatório, dupla remota, regras de teste).
- **Nova jornada:** modo (Solo com bot / Dupla no mesmo aparelho) e herói em uma só tela, botão Começar.
- O interruptor "Regras de teste (T.3 candidato)" sai da tela principal e fica em **Mais › Regras de teste**, preservado para o protocolo T3V4.

## 6 Arte (D)

Assets novos gerados pelo autor no Google Flow seguem `docs/guia-assets-google-flow.md`: ficha fixa dos heróis, nenhum texto dentro da imagem, formatos e recortes do app. Cartas novas usam arte provisória marcada (`isProvisionalArt`) até a arte final.

## 7 Fora desta versão (F)

Segundo mundo, puzzles, anúncio real (SDK), compra com dinheiro, loja online, IA conectada. Modelo de negócio detalhado em `docs/modelo-negocio-0.3.md`.

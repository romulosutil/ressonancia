# Cartas, interface e dicas da primeira partida

21 de outubro de 2026 · APK 0.1.8 · GDD 5.0 / regras 5.0-B.1

> O acabamento visual desta revisão foi substituído na 0.1.9 após o retorno do autor. Consulte [materiais pintados e propagação](arte-ui-0.1.9.md). Na 0.1.10, [dicas em linha e acabamento](acabamento-ui-0.1.10.md) substituem a abertura modal: uma frase breve, ✓ para marcar como lida e ⋮ para dispensar. O mapa de situações e as garantias de progresso e privacidade continuam; as regras completas ficam em Ler e Ajuda.

## Direção visual aplicada

As onze referências enviadas pelo autor estão em [referencias-card-game](referencias-card-game/). São referências de composição e acabamento; autoria e licença dos exemplos externos não foram identificadas. Os arquivos ficam na documentação, fora dos recursos do aplicativo. Textos, números e símbolos de mecânica presentes nas imagens não definem regras de Ressonância.

O vocabulário escolhido combina metal envelhecido, pedra azul escura, filetes gravados, pequenos encaixes em losango e uma placa de título. A ilustração de Solvarra ocupa a maior parte da face. A fantasia continua luminosa nos heróis e nos efeitos; os painéis escuros sustentam a leitura. Não se converteu o jogo para pixel art nem se introduziram mana, estatísticas de criatura ou elementos novos.

| Referências | Aproveitamento |
|---|---|
| 1–2 | Silhueta consistente e identidade do verso |
| 3 | Separação clara entre arte, nome, função e regra |
| 4–7 | Metal, emblemas e painel de efeito separado da ilustração |
| 8–11 | Componentes reutilizáveis, materiais, hierarquia e redução dos ornamentos em miniaturas |

## Tokens e componentes

Os pigmentos continuam exclusivamente em `WorldVisualTheme`. `WorldVisualAssets` fornece a arte; o motor continua a fornecer o estado. Os valores abaixo são decisões visuais, sem relação com balanceamento.

| Papel | Token ou componente | Tratamento |
|---|---|---|
| Fundo | `background` | Azul escuro de Solvarra |
| Painel elevado | `surfaceRaised` | Pedra lisa, texto claro, sem textura por baixo da regra |
| Rank | `rank(rank)` / `CardRankCrest` | Bronze, Prata ou Ouro + 1–3 estrelas; U para Supremo |
| Função | `role(type)` / `CardRoleSeal` | Símbolo e nome; cor suplementar |
| Seleção | `gameFrame(selected = true)` | Contorno claro mais espesso, independente do rank |
| Estrutura | `GameShapes` | Chanfros opostos e curvas suaves |
| Moldura de carta | `cardOrnaments` | Trilho superior, cantos gravados e encaixe central; desenho cacheado dentro dos limites |
| Nome da técnica | Placa da face | Serif de sistema em negrito; até duas linhas no leque |
| Regras e controles | Tipografia de interface | Sem serifa, dimensões escaláveis, rolagem no leitor |
| Regra ampliada | Painel de valores base | Rótulo “1 AÇÃO · VALORES BASE”, efeito do catálogo em 16 sp / entrelinha 22 sp |
| Dica | `FirstMatchTipPrompt` | Convite compacto de pelo menos 48 dp; explicação aberta por toque |

A face comum é usada na mão, fila e reprodução. Miniaturas abaixo de 64 dp omitem ornamentos e rótulos secundários; abaixo de 34 dp omitem o texto. O leitor reutiliza o selo, o rank e o desenho de cantos. O título possui largura flexível ao lado de fechar. Nomes e efeitos são texto real, sem serem gravados nas imagens.

### Anatomia e significado

1. Estrelas no alto identificam o rank. Elas não são custo.
2. O selo à esquerda identifica função, permanecendo visível na faixa exposta do leque.
3. A ilustração identifica a técnica; todos os ranks reutilizam a mesma arte.
4. A placa inferior separa o nome, o tipo e os estados da arte.
5. O leitor separa efeito base, explicações, prévia calculada pelo motor e escolha de alvo.

Não há emblema numérico de ataque/Vida na face: Ressonância joga técnicas, cujos efeitos variam conforme rank e estado. A prévia continua calculada pelo motor. O verso do parceiro usa o retrato comum do dono e apenas informações públicas de tipo/rank/estado; o nome e a arte da habilidade permanecem ocultos até jogar.

## Aprender na primeira aventura

O convite “DICA DA PRIMEIRA PARTIDA” aparece na primeira aventura iniciada ou retomada com esta função. Tocar abre a explicação; nenhuma dica abre automaticamente sobre o toque de uma carta. A partida não exige ler nem executar uma jogada sugerida.

- **Entendi:** salva a dica lida e oferece a próxima aplicável.
- **Voltar à partida** ou voltar do Android: fecha sem marcar como lida.
- **Dispensar dicas:** salva a preferência de parar os convites.
- **Opções e relatório → Reiniciar dicas da primeira partida:** recomeça na aventura ativa; em um cenário de treino, prepara a próxima aventura natural.

As dicas de combate têm chaves por herói. Em dupla, ler como Ilsa não pula o aprendizado de Rhen. A tela de passagem não mostra dicas ou mão. Nas cenas, cada votante tem seu próprio progresso. O solo acompanha só o herói humano. Treinos preparados não consomem a primeira aventura nem mostram essas dicas. Novas aventuras não repetem o guia automaticamente.

O progresso é um campo opcional com valor padrão no snapshot de schema 1; saves anteriores continuam legíveis. Ler e dispensar usam a mesma escrita atômica do aplicativo. Se a gravação falhar, o progresso anterior permanece e a UI informa o erro. Dicas não confirmam ações, não executam efeitos e não avançam o RNG.

## Tradução de regras em momentos de ajuda

| Momento | Dica | Regra vigente resumida |
|---|---|---|
| Rota | Sua escolha muda o encontro | Ler consequência antes de confirmar; votação separada e liderança no desempate |
| Primeiro planejamento | Leia a intenção | Valores/alvos anunciados e dupla antes dos inimigos |
| Preparar a mão | Carta, depois alvo | Três ações; Mover grátis antes delas; consultar não joga |
| Reorganização | Aproxime cartas iguais | Adjacência, mesma técnica, abaixo de Ouro, soma de ranks até Ouro |
| Fusão | Fusão alimenta o Supremo | No máximo uma Centelha por ação com fusão, exceção da Ponte; teto de duas; compra e retirada de Inspirada não dão Centelha |
| Ponte selecionada | Jogar ou enviar? | Uma ação; envio à borda esquerda; fusão compartilhada; Em trânsito |
| Carta recebida | Chegou pela Ponte | Bloqueada até fim do turno, conservando fusão automática |
| Elo selecionado | Fortaleça Rhen | Diferenças de rank, alvo marcado, um Elo/turno, Exílio no Ouro |
| Carta promovida | Promovida, sem fusão | Rank sem novas cópias ou Centelhas; Inspirada impede fusão |
| Defesa selecionada | Prepare a proteção | Guarda antes da Vida; duração da Guarda/Postura; texto por rank |
| Prisão selecionada | Controle começa em Prata | Bronze só causa dano; Congelar, Resistência até T+2 e exceção da Ressonância |
| Plano com ações | Escolher ainda é preparar | Prévia própria; alternância por Iniciativa; alvos; espaços vazios passam |
| Centelhas/passiva | Brasa / Calmaria | Percentual só em Ataque, limite e permanência; perda de Vida no turno anterior e momento de acender U |
| Supremo pronto | Seu Supremo está pronto | Fora da mão, uma ação, janela de dois turnos, Ressonância após o segundo U |
| Especial anunciado | O Especial foi anunciado | Carga removida mitiga 20% por ponto até 40%, sem cancelar; Resistência continua válida |
| Renovar a mão | Renove uma carta no fim | Descarte livre sem ação/Centelha; reposição no início; Bronze volta ao dono |
| Comunicação | Combinem a próxima jogada | Até dois sinais, intenção sem garantia, informação pública da mão do parceiro |
| Fogueira | Vida segue para a próxima luta | Cura total ou 20 + bônus de Ponte; mãos e Centelhas recomeçam |

Os textos numéricos das dicas consultam `RulesetCatalogue.defaultRuleset`. As descrições completas de cartas e palavras-chave continuam no catálogo e na ajuda. O guia orienta decisões; não constitui outra implementação das regras.

## Limites e verificação

Postura, Investida e Prisão conservam as artes provisórias identificadas no leitor. Ornamentos são vetoriais próprios; não houve geração de novas ilustrações nem recorte dos atlas enviados. A validação executada, capturas e limites de aparelho estão em [VALIDACAO-APK-0.1.8](../entregas/VALIDACAO-APK-0.1.8.md). Legibilidade automatizada e execução em emulador não demonstram que um jogador novo compreendeu as regras; isso continua pendente de playtest.

## Contorno da carta e tela de deck (0.5.x)

- O contorno quase preto pintado na moldura aprovada e o fundo escuro que aparecia na margem transparente da moldura formavam uma "marca preta" em volta das cartas. O fundo escuro agora fica só atrás da janela da arte; o contorno externo é uma máscara (`ui_solvarra_card_frame_rim.png`, gerada por `scripts/art/make_card_rim_mask.py`) tingida com o token `GameColorTokens.CardRim` (ouro envelhecido `#B08D57`). A sombra de carta erguida/em voo segue o recorte da carta e usa `GameColorTokens.CardLiftShadow` (`#5A3A16`).
- Tela de deck: cena do ato atrás do cabeçalho com véu; abas com retrato e contagem em gemas; habilidades como faces de carta (nome legível abaixo, escolhida = moldura de destaque e ✓, não escolhida = esmaecida); Ponte como selo "+3 Ponte"; sinergia agrupada pela carta do parceiro (miniatura → minhas cartas, frase curta), até 2 linhas (1 em telas baixas) e "Ver todos"; frases completas num toque.

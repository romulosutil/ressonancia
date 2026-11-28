# Proposta de combate com cartas em foco

19 de outubro de 2026 · Estudo para discussão, sem alteração do GDD v4.0.3

> **Estudo histórico:** a proposta de quatro cartas não foi adotada. O leque de seis cartas foi aprovado e está consolidado no [GDD vigente 5.0](game_design_document.md). Implementar o [primeiro APK](INICIO_DESENVOLVIMENTO_ANDROID.md) com essa direção, não as variantes iniciais deste arquivo.

## Direção

As referências enviadas pelo autor priorizam ilustração, identificação rápida das cartas e uma superfície de jogo com poucos painéis. A nova composição concentra o estado do chefe no alto, resume o parceiro em um indicador expansível e transfere os detalhes da habilidade para o toque. O Supremo passa a um botão compacto com a contagem de Centelhas.

A referência de Marvel Snap ajuda a pensar em decisões imediatas e cartas como objetos centrais da tela. Seu sistema de [três locais com habilidades próprias](https://marvelsnap.helpshift.com/hc/en/3-marvel-snap/faq/93-what-are-locations/) constitui outra estrutura de combate. A proposta para Ressonância mantém o confronto cooperativo contra inimigos e a fantasia de fortalecer a dupla.

## Experimento com quatro cartas

Testar uma mão de quatro cartas e até duas ações por jogador por turno. Jogar, fundir duas cartas iguais ou enviar uma Ponte são candidatos a ações de mesmo custo. A fusão passa a depender da seleção das cartas, dispensando reorganização espacial e regras de movimento grátis ou pago. Manter como ponto de partida a soma de ranks com teto III.

Preservar a promoção das cartas do parceiro e a Ressonância Dupla. Os efeitos e números do GDD usados no desenho são referências visuais; reduzir mão e ações exige medir novamente o ritmo de compra, a frequência de fusões, a disponibilidade de suporte e o tempo para atingir o Supremo. O teste deve verificar se a escolha de fundir compensa a perda de uma ação e se a menor mão oferece alternativas suficientes.

Essa troca elimina o quebra-cabeça de posicionamento. Ela pode tornar o jogo mais fácil de entender, mas também retirar parte de sua profundidade. A validação precisa comparar diversão, variedade de decisões e cooperação percebida com o modelo atual.

## Duas composições para comparar

| Estudo | Cartas a 360 px de tela | Objetivo |
|---|---|---|
| [Mão enxuta](conceito%20visual/combate/tela-cartas-foco-quatro-v2.png) | Quatro cartas de 148 px de largura | Priorizar arte e decisões com poucas opções |
| [Seis cartas](conceito%20visual/combate/tela-cartas-foco-seis-v2.png) | Seis cartas de 96 px de largura | Comparar variedade de mão e espaço de leitura |

As duas telas usam duas linhas para manter todas as cartas visíveis. A disposição com seis cartas é um estudo de layout e exige rever a comunicação da ordem e das adjacências; ela não substitui automaticamente a grade linear definida no GDD. Em 320 px, as cartas medem aproximadamente 140 e 90,7 px, respectivamente.

## Limite do mockup

O mockup permite consultar cartas, adicionar ou retirar escolhas do plano, abrir o Supremo e consultar tipos e ranks das cartas da dupla. A mão com quatro usa duas ações; a com seis mostra três PA como referência do modelo atual. Os detalhes de Kael continuam acessíveis ao tocar no nome.

A fusão manual proposta e a resolução de combate não foram implementadas. A confirmação é um estado visual. As imagens de Postura do Leão e Investida Rubra continuam provisórias. A revisão é uma proposta para avaliação; o GDD e o guia consolidado permanecem como estavam.

## Revisão com mão de baralho

O autor preferiu a composição com seis cartas e pediu uma mão com cartas juntas, abertas para leitura ao toque. A [revisão com leque](conceito%20visual/combate/tela-mao-leque-v3.png) mantém seis cartas sobrepostas em uma única sequência, três PA, indicador expansível da dupla e Supremo compacto. A ordem da mão segue da esquerda para a direita.

Ao tocar, a carta [abre para leitura](conceito%20visual/combate/tela-mao-leque-leitura-v3.png), com arte ampliada, nome, rank, poderes e alvo. Setas permitem consultar as cartas vizinhas. Consultar uma carta não a adiciona ao plano; essa ação exige o botão correspondente. A leitura continua disponível após confirmar o plano.

Foram verificados os toques nas seis cartas em larguras de 320, 360 e 414 px, a navegação entre cartas, o fechamento da leitura, a consulta ao Supremo e a visão do parceiro. Essa revisão altera a apresentação, sem adotar a proposta de quatro cartas ou mudar o GDD.

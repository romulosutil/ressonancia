# Cartas C e identificação dos ranks — 0.1.19

23 de outubro de 2026 · direção escolhida pelo autor após a comparação A/B/C.

## Direção aplicada

**C · Arte até as bordas:** a pintura existente preenche a face, com borda fina. Um degradê escuro sustenta o título real na parte inferior. A moldura arqueada deixa de cobrir a carta; painéis, botões e demais materiais de Solvarra continuam com seu acabamento anterior.

Bronze usa cobre quente; Prata, metal claro frio; Ouro, amarelo. Na faixa esquerda exposta do leque, a inicial B/P/O é acompanhada de uma/duas/três marcas e do nome completo do rank. O ícone de função fica nessa mesma faixa. Assim, a identificação combina cor, texto e marcas; não exige reconhecer somente a cor do contorno. Supremo conserva U e nome próprio. A seleção usa contorno claro independente do rank.

`GameCardFace` atende mão, leitor, miniaturas e reprodução. Títulos continuam medidos no espaço disponível. O nome vertical do rank também é medido na altura restante da faixa, para que a fonte ampliada não corte as últimas letras. Miniaturas abaixo de 64 dp omitem o nome completo; abaixo de 34 dp exibem arte e contorno, com descrição semântica no componente. O leitor mantém os efeitos completos do catálogo em uma área separada e rolável, sem comprimir regras longas sobre a pintura.

Os versos continuam com retrato comum do dono, rank e função públicos. Não exibem a arte, o nome ou os valores da habilidade oculta. Nenhuma nova ilustração foi gerada. Postura, Investida e Prisão conservam os assets provisórios identificados no leitor.

## Escopo técnico

Componentes alterados: `GameDesignSystem.kt` e pigmentos de rank em `WorldVisualTheme.kt`. Versão de app 0.1.19/code 20. Motor, catálogo, bot `bridge-2`, regras `5.0-B.3`, RNG, IDs/donos físicos e schema 1 não foram alterados. Os nomes e descrições de mecânica continuam no catálogo; a face não calcula dano.

## Evidência

O teste instrumentado `FullBleedCardsTest` verifica os três ranks em 92 dp, o posicionamento na faixa exposta, os títulos de todas as sete técnicas e a ausência de nome/arte de habilidade nos versos. Suas imagens são capturas diretas da superfície Compose renderizada no emulador, evitando o frame vazio da transição nativa da janela. Os outros testes capturam a tela do emulador com os componentes no combate e no leitor.

Capturas e resultados executados, incluindo larguras e fonte ampliada, ficam no [registro da revisão](../entregas/VALIDACAO-APK-0.1.19.md). Não foi avaliada compreensão por novos jogadores, telefone físico, audição ou desempenho/FPS.

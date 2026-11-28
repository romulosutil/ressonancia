# Retrato de Ilsa e alinhamento — 0.1.13

22 de outubro de 2026.

O relatório enviado identifica a versão 0.1.12, solo como Rhen, rota Rastros e preparação de Ponte. Ele contém telemetria, sem imagem da tela ou identificação das palavras afetadas. A revisão corrige os problemas localizados na inspeção do código, dos assets e das capturas; não permite afirmar que reproduziu cada ocorrência no telefone do autor.

## Imagem

A ilustração original de Ilsa está em `conceito visual/9dfaa190-2b1d-4fd4-a7e5-b19563745998.jpg`, com 768 × 1376 pixels. O recorte anterior `art_ilsa_provisorio.jpg`, com 512 × 640 pixels, alterava a proporção da figura em relação à origem. Usar `ContentScale.Crop` nesse arquivo já deformado conservava a deformação.

O app agora empacota uma cópia **idêntica em bytes à origem**, `art_ilsa_source.jpg`. `BitmapPainter` seleciona a região original (440, 600, 310, 680), preservando sua geometria; `ContentScale.Crop` e alinhamento superior enquadram cada espaço. O retrato circular usa a região do rosto (510, 615, 125, 150). Os recortes ficam no catálogo visual do mundo. Escolha de herói, Prisão de Cristal, Supremo, versos e reprodução usam essa mesma origem. A arte continua provisória; não houve geração de outra personagem.

## Textos

Os cartões da seleção de herói compartilham a altura da linha. Nome e função reservam espaço para duas linhas medido por `TextMeasurer`, incluindo métricas da fonte e ampliação não linear do Android; esses mínimos participam do cálculo de altura. A Vida fica alinhada e dentro da moldura. A seleção permanece reversível.

Botões principais, secundários e seletores centralizam as linhas do rótulo. A largura intrínseca do conteúdo evita a divergência entre largura de parágrafo e caixa medida. Os botões compactos do combate usam margem menor, respeitando sua área interna. As placas dos nomes das cartas ocupam a região inteira destinada ao título, mantendo o texto centralizado. Nome e Vida dos inimigos têm alinhamento vertical comum.

## Verificação

`PortraitAndAlignmentTest` verifica proporção nativa dos painters, alinhamento e contenção dos campos dos heróis, linhas de botões centralizadas e títulos das cartas sem overflow. Capturas são dos componentes de produção no Android. O script `scripts/test-portrait-release.ps1` executa a matriz e recolhe as evidências.

Resultados executados e limites estão em [validação 0.1.13](../entregas/VALIDACAO-APK-0.1.13.md). Motor, catálogo mecânico, bot, RNG, IDs físicos, donos, regras `5.0-B.2`, conteúdo `0.1.0` e schema 1 não mudaram.

# Direção C e estudo de ataque — 0.1.19

**Retorno posterior do autor:** a moldura simplificada e a coluna de rank desta versão foram rejeitadas. A referência de anime também deveria ser adaptada ao Rhen, e não usar Deku. Esta pasta preserva o estudo anterior como histórico; a correção está na [prancha de refino de Solvarra](../cartas-refino-solvarra-v2/index.html).

`index.html` reúne as capturas dos componentes Android e, ao final, o estudo pedido de **Deku · Detroit Smash**, com estética de Boku no Hero. `comparativo-cartas.png` é a composição completa; `conceito-detroit-smash.png` mostra a carta de anime e sua apresentação; `carta-detroit-smash.png` mostra a carta isolada.

As cartas de Solvarra são capturas diretas da superfície Compose em emulador Android 15/360 dp. Os testes também verificam 320/414 dp e fonte ampliada; resultados e limites no registro de validação do APK. A galeria repete a mesma técnica nos três ranks para comparação, não como estado natural de uma mão.

O ataque de anime é um conceito visual separado: ilustração criada com a ferramenta integrada `image_gen`, título/rank montados em HTML/CSS. O arquivo da arte é `assets/deku-detroit-smash-v1.png`; o prompt integral está em `prompt-detroit-smash.txt`. Nenhum valor mecânico foi inventado e o conceito não integra os recursos ou o catálogo do APK.

Para reproduzir a composição, executar `node docs/previews/cartas-0.1.19/render.cjs` na raiz do projeto, com Playwright e Chrome disponíveis. Caminhos podem ser definidos por `PLAYWRIGHT_MODULE` e `CHROME_PATH`. A renderização lê as capturas reais dos testes e a ilustração local.

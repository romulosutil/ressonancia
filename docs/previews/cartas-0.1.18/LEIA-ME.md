# Comparação de molduras — estudo apresentado

**Escolha do autor em 23/10/2026: C · Arte até as bordas**, com pedido de refinar a distinção Bronze/Prata/Ouro. Esta pasta preserva a comparação original; a aplicação e as capturas Android da continuidade estão na revisão 0.1.19.

Prévia HTML/CSS independente do aplicativo. Abrir `index.html` no navegador ou visualizar `comparativo-cartas.png` para a comparação completa e `comparativo-mobile.png` para a disposição vertical.

- **A · Solvarra refinada:** metal fino, janela arqueada, placa de nome e detalhe de canto.
- **B · Janela de arte:** enquadramento retangular amplo, borda simples e base de leitura estável.
- **C · Arte até as bordas:** ilustração em toda a face, nome e efeito sobre degradê.

As três usam Corte Solar Bronze (Ataque, 10 de dano base) e a arte já existente no app. Nome, rank, função e efeito são elementos HTML, sem texto pintado. Fonte Alegreya/Alegreya Sans do projeto. O leque repete a mesma carta seis vezes apenas para comparar a borda e a faixa exposta; não representa um estado legal congelado do motor, pois cartas adjacentes idênticas podem fundir no jogo.

Bronze/Prata/Ouro são ranks mecânicos; nenhuma proposta indica uma categoria comercial premium. A borda branca mostra uma carta selecionada. As proporções do leque ilustram sobreposição, não reproduzem integralmente o layout Compose.

No momento desta prévia, nenhum arquivo de produção ou GDD havia sido alterado. A escolha posterior autorizou C na 0.1.19. Captura de navegador não substitui validação no Android, toque, leitor de tela, fonte ampliada ou animação. O recorte existente da arte não foi regenerado; arte até as bordas não significa que o personagem passou a ter recorte transparente fora da carta.

Para reproduzir as capturas: executar `render.cjs` com Node e Playwright/Chrome disponíveis. Os caminhos de dependências podem ser definidos com `PLAYWRIGHT_MODULE` e `CHROME_PATH`.

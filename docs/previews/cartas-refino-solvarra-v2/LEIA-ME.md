# Refino de Solvarra — estudo 02

**Continuidade posterior:** o autor aprovou a ficha mecânica e autorizou o APK experimental 0.1.20 com Impacto no lugar de Corte Solar e esta moldura nas cartas básicas. O texto abaixo preserva o estado do estudo visual original; a implementação, efeitos e limitações vigentes estão em [Impacto 0.1.20](../../impacto-alvorecer-0.1.20.md).

23/10/2026. **Visual aprovado pelo autor: Impacto do Alvorecer é o primeiro card da loja futura.** A aprovação inclui o Rhen na ilustração, o metal trabalhado, um único medalhão de função, rank pela cor do metal e nome horizontal/centralizado. Efeito, balanceamento e preço ainda não foram definidos. A loja e essa técnica continuam fora do APK atual; este registro não altera código de produção, números ou catálogo jogável.

## Direção do retorno

- Manter detalhes e acabamento de jogo na carta: metal pintado, relevo, gravações e a identidade de Solvarra.
- Abandonar a coluna lisa com nome de rank empilhado. No ajuste seguinte, o autor definiu **um único medalhão principal para o ícone de função**, retirando o numeral/nome do rank e o selo pequeno. O metal conserva a identificação do rank; a descrição acessível também preserva seu nome.
- Reutilizar os ícones reais de ataque, defesa e suporte do projeto, sem emojis. `render.cjs` extrai os paths de `ic_role_attack.xml`, `ic_role_defense.xml` e `ic_role_inspiration.xml` para `icons.js`.
- Corrigir o nome da ação para ficar horizontal e centralizado. O título usa Georgia em negrito, uma linha e caixa alinhada ao centro da placa; não recebe rotação ou inclinação. A rotação das cartas no leque continua sendo apenas a disposição da mão.
- Adaptar a linguagem de um golpe de anime ao **Rhen**, preservando rosto ruivo e armadura de cobre, como já ocorre na referência Pulso Astral. O personagem do novo estudo é Rhen, não Deku.

## Arquivos

- `index.html`: prancha navegável, com os três ranks, leque de seis e as duas técnicas de estudo.
- `comparativo-solvarra.png`: prancha completa.
- `funcoes-solvarra.png`: ataque (Corte Solar), defesa (Postura do Leão) e suporte (Elo de Inspiração), com a função no medalhão maior. `ranks-solvarra.png` também guarda essa comparação atualizada, mantendo o nome de arquivo anterior.
- `rhen-tecnicas.png`: Pulso Astral enviado pelo autor e novo estudo de soco, lado a lado.
- `rhen-impacto-alvorecer-card.png`: carta isolada do novo golpe, em 420×631 px na captura do navegador.
- `rhen-impacto-alvorecer-funcao-v2.png`: a mesma carta isolada com o ajuste atual de função/título, em um nome de arquivo próprio para distinguir da imagem anterior.
- `assets/rhen-impacto-alvorecer-v1.png`: ilustração original gerada com imagegen integrado, usando `pulso-astral-arte-v1.png` como referência de identidade.
- `assets/moldura-solvarra-funcao-v2.png`: moldura atual editada com o imagegen integrado a partir de `assets/moldura-solvarra-medalhoes-v1.png`. O medalhão pequeno foi removido, mantendo o maior e o acabamento pintado. O centro tem alpha zero e a placa de nome permanece vazia para texto real. A imagem v1 foi preservada.
- `prompt-artPrompt.txt` e `prompt-framePrompt.txt`: prompts integrais enviados ao imagegen integrado.
- `prompt-moldura-funcao-v2.txt`: prompt integral da edição do medalhão com imagegen integrado.

Bronze e Prata variam o tratamento da camada de moldura com filtros CSS; a pintura do herói não é tingida. A face não contém I/II/III nem nome de rank. O ícone da função ocupa o medalhão principal, conforme o ajuste pedido pelo autor. Os ranks do motor não mudam. A seleção precisa de tratamento próprio quando for aplicada; a prancha não testa seleção nem toque Android.

Impacto do Alvorecer foi reconhecido pelo autor como o primeiro card da loja futura, com este visual aprovado. Pulso Astral continua como referência fora do catálogo jogável; nenhuma das duas técnicas recebeu dano, custo ou efeito novo. O leque é uma referência de sobreposição, não um estado legal de combate.

## Verificação executada

`node docs/previews/cartas-refino-solvarra-v2/render.cjs` renderiza a página no Chrome/Playwright local e exporta as imagens. Capturas inspecionadas visualmente; há onze cartas e onze ícones reais de função, com os três tipos representados. A face não tem elementos de rótulo de rank. Os cinco títulos fora do leque foram verificados em uma linha, sem corte, sem transformação e com erro de centralização menor que um pixel. A página é conferida em 1600 px e em 390/320 px sem rolagem horizontal; o resultado fica em `verificacao-browser.json`. Isso é verificação de navegador, não teste em Android, teste de toque ou validação com jogadores.

O APK entregue anteriormente continua 0.1.19. Este estudo não foi compilado, instalado ou aplicado ao app. As imagens anteriores foram preservadas como histórico.

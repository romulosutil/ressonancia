# Direção do RPG com mestre de IA e técnicas especiais

19 de outubro de 2026

**Integrada ao [GDD vigente 5.0](game_design_document.md).** Este documento preserva a intenção do autor; o GDD separa direção definida, base de implementação, hipóteses e futuro. O [contrato do primeiro APK](INICIO_DESENVOLVIMENTO_ANDROID.md) descreve o que codificar agora.

## Direção definida pelo autor

O produto passa a ser um RPG cooperativo simples de cartas, em que um mestre de IA conduz aventuras e novas situações. Os jogadores começam com habilidades comuns e podem comprar técnicas espetaculares de linguagem anime, com efeitos próprios no jogo. A venda inclui conteúdo mecânico, além da apresentação visual.

A mão de seis cartas sobrepostas foi aprovada como direção visual. Ela permanece no refinamento da tela. A cena do inimigo ocupa todo o fundo, com informações essenciais sobrepostas e detalhes acessíveis por toque.

**Recorte imediato confirmado pelo autor:** o MVP começa com Rhen e Ilsa e seus conjuntos básicos. Novos personagens e novas técnicas entram depois que esse núcleo for validado. O Pulso Astral é um conceito de expansão futura, sem inclusão na mão inicial do MVP ou lançamento de compra agora.

O GDD 5.0 substitui as premissas anteriores de monetização exclusivamente cosmética e de IA limitada à narração complementar. A direção do produto inclui mestre de aventuras e técnicas com efeitos próprios. O primeiro APK valida esse ciclo com cenas preparadas, combate local e consequências persistidas; a geração online entra depois, sem ampliar automaticamente o conteúdo inicial.

## Conteúdo inicial para validação

| Herói | Cartas básicas de referência |
|---|---|
| Rhen | Corte Solar, Postura do Leão e Investida Rubra |
| Ilsa | Prisão de Cristal, Elo de Inspiração e Véu Espelhado |

Usar Ponte Flamejante como conexão inicial da dupla e os Supremos definidos no GDD vigente. Preservar o reaproveitamento de arte entre ranks e a informação limitada do parceiro. Os valores e ajustes de passiva, defesa, Carga e recuperação são os do GDD 5.0, não os das telas históricas.

O teste inicial deve mostrar se é agradável escolher cartas, preparar uma combinação com a dupla e voltar para outro encontro. O mestre de IA começa conduzindo uma sequência curta de cenas e consequências, com encontros de regras conhecidas. Catálogos maiores, novos personagens e técnicas vendidas ficam para a expansão após essa validação.

## Fantasia central

O jogador começa como aventureiro capaz de cortar, proteger, curar e cooperar. As técnicas especiais permitem construir uma identidade extraordinária: concentrar energia para um grande disparo, devolver um feitiço, marcar um inimigo para um efeito futuro ou combinar um golpe com o parceiro.

As referências citadas pelo autor incluem Kamehameha, Hadouken, Full Counter e Death Note. Elas expressam as fantasias desejadas: descarga de energia, onda de impacto, contra-ataque e sentença adiada. Os primeiros conceitos usam técnicas e ilustrações originais; uma linha com nomes, personagens e apresentações oficiais de franquias fica como frente de conteúdo licenciado, sem pressupor acordos já existentes.

## Técnicas para prototipar

Os nomes, valores e restrições abaixo são propostas de teste, sem balanceamento validado.

| Técnica original | Fantasia | Proposta mecânica |
|---|---|---|
| Pulso Astral | Grande descarga de energia | Preparar por 1 PA; no turno seguinte, disparar por 1 PA e causar 40 de dano perfurante. Atordoamento durante a preparação cancela a técnica. |
| Onda Etérea | Projétil de impacto | Dano imediato e interrupção de uma preparação inimiga, quando o alvo permitir essa interação. |
| Retorno Arcano | Devolver um feitiço | Preparar uma reação que devolve o próximo ataque mágico recebido, com limite de dano definido na carta e duração de um turno. |
| Decreto do Ocaso | Sentença que acontece depois | Marcar um inimigo comum para ser eliminado após duas resoluções completas; chefes recebem um efeito de dano próprio, explicitado antes de jogar. |

O efeito atrasado exige um marcador visível com contagem de turnos e regras fechadas para morte prévia do alvo, interrupção e término do combate. Reação exige distinguir ataque mágico de físico. Essas definições precisam entrar no motor e no texto das cartas antes de implementar a coleção.

## Conteúdo pago

Trabalhar inicialmente com compra direta de técnicas ou conjuntos temáticos, sem sorteio. Cada conjunto deve comunicar as habilidades incluídas, suas condições e sua forma de uso. As expansões podem introduzir possibilidades fortes e diferentes; a campanha base precisa continuar completa com as cartas comuns.

A força excepcional pode ter preparação, recarga, alvo específico ou exposição durante a execução. Esses custos criam decisões e dão ao parceiro oportunidades de proteger, promover ou concluir uma combinação. As restrições devem ser conhecidas antes da compra e visíveis durante a partida.

O primeiro protótipo mantém o combate cooperativo com cartas básicas. A base adotada para futuros testes de técnicas é substituir um dos três espaços pessoais, preservando três cópias e o deck total de 12; esse limite ainda precisa de validação. Precificação, acesso do convidado às técnicas do anfitrião e compartilhamento comercial permanecem pendentes para a expansão. Nenhum preço ou venda real foi criado.

## O mestre de IA

A IA conduz cenas, oferece escolhas e cria encontros dentro de um repertório extensível de personagens, lugares, objetivos e regras. O objetivo é permitir aventuras variadas e abertas à expansão. A expressão “possibilidades infinitas” descreve a ambição criativa; não constitui uma garantia de conteúdo ilimitado já disponível.

Uma aventura pode alternar exploração, conversa, escolhas e batalhas de cartas. A IA leva adiante acontecimentos já confirmados e apresenta consequências coerentes. Antes de um combate, ela propõe um encontro estruturado, que precisa ser validado quanto a inimigos, objetivos, efeitos disponíveis e dificuldade.

O motor executa cartas, dano, ranks e efeitos atrasados de modo reproduzível para os dois jogadores. Novas técnicas entram como definições de conteúdo com regras verificáveis. O mestre pode criar situações e narrar usos surpreendentes, mas a carta comprada conserva as condições e o efeito descritos. Exceções de cena precisam ser anunciadas e aceitas pelas regras antes de afetar a resolução.

Para o primeiro teste, usar um arco curto com alguns encontros preparados e variação narrativa entre eles. Medir se a IA mantém continuidade, se as escolhas mudam acontecimentos e se os poderes especiais produzem cooperação. Expandir a geração de cenários e adversários depois que esse ciclo funcionar.

**Entrega imediata para instalar manualmente:** APK 0.1 offline, solo com bot ou dupla no mesmo aparelho, sem servidor, compra ou chave de API. As cenas preparadas precisam recordar a rota e a fogueira escolhidas e executar consequências reais. Esse teste avalia combate e aventura; continuidade de IA generativa e cooperação entre aparelhos só podem ser avaliadas nas integrações seguintes.

## Direção visual das técnicas

As cartas comuns preservam o desenho atual: arte expressiva, moldura fina e identificação de rank. Técnicas especiais recebem composição de anime mais intensa, contraste luminoso e efeitos de energia próprios. Seu formato, área de toque e leitura permanecem iguais aos das demais cartas.

O rank continua representando evolução por fusão, independentemente da compra. A origem paga não transforma Bronze em Ouro automaticamente. Na inspeção, um rótulo discreto identifica a técnica especial; a tela de combate não exibe preço nem convite de compra.

O Pulso Astral permanece como ilustração de referência para uma expansão. A tela refinada mantém a mão básica do Rhen. Não existe integração de compra nem resolução funcional da preparação no mockup.

## Referências visuais desta direção

O refinamento mantém a mão de seis cartas e usa uma cena vertical como fundo contínuo, com indicadores mais discretos. Os toques nas seis cartas e a leitura ampliada foram conferidos em 320, 360 e 414 px.

- [Tela de combate refinada](conceito%20visual/combate/tela-combate-imersivo-v4.png).
- [Carta aberta para leitura](conceito%20visual/combate/tela-combate-imersivo-leitura-v4.png).
- [Kael e o cenário vertical](conceito%20visual/combate/kael-imersivo-v2.png), com o [prompt de criação](conceito%20visual/combate/prompt-kael-imersivo-v2.txt).
- [Pulso Astral para expansão futura](conceito%20visual/cards/pulso-astral-arte-v1.png), com o [prompt da técnica](conceito%20visual/cards/prompt-pulso-astral-v1.txt).

As duas novas ilustrações foram criadas com a ferramenta integrada imagegen. As referências de franquias não foram usadas como nomes do catálogo do MVP.

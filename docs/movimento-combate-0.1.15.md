# Combate 2.5D — 0.1.15

## Intenção

Cena de combate com presença e movimento contínuo, conforme o pedido de movimento moderno, sem estética de RPG Maker. A base é a pintura existente, com deformação sutil e resposta física. Não é animação esquelética: membros, mandíbula e cauda não possuem rig independente nesta revisão.

Os conceitos pedidos funcionam juntos com quatro refinamentos:

1. **Profundidade usa o chão.** Cada inimigo recebe uma posição normalizada X/Y; Y determina escala e ordem de desenho. A altura do salto de impacto não altera a profundidade, evitando trocas bruscas de camada. A lista original do motor mantém sua ordem para redirecionamento e regras.
2. **Respiração não faz flutuar.** Escala Y entre 0,98 e 1,02, ancorada nos pés, com cisalhamento lateral de até 0,009. Ciclo contínuo de 3,6 segundos e fase pseudoaleatória estável por ID do inimigo. Sem consumir RNG mecânico, sem reinício a cada recomposição. Pausa e segundo plano interrompem o relógio conservando a pose; controle e morte suprimem o idle.
3. **Impacto tem contato, recuo e acomodação.** Impulso de mola amortecido em forma fechada, com pequeno rebote e repouso exato ao fim. A mesma posição de reprodução sempre produz o mesmo impacto; pausa e velocidade acompanham o relógio já existente do turno. Flash de perigo curto, inclusive no golpe fatal antes do desaparecimento. Só eventos confirmados com perda de Vida ou absorção de Guarda disparam a reação. Planejar uma carta não aplica dano nem impacto.
4. **Câmera acompanha sem deslocar a interface.** Até 6 dp em sentido oposto ao arrasto, com resposta de mola e retorno ao soltar/cancelar. Ataques confirmados de Sentinela e Kael deslocam o fundo durante a ação. Fundo ampliado com margem para evitar bordas vazias. HUD, cartas e áreas de alvo permanecem estáveis. Retirado o antigo tremor/zoom aplicado à arena inteira.

## Renderização

`BattlefieldStage` compartilha uma arena entre os inimigos, separada dos indicadores de Vida/intenção. Os sprites usam encaixe proporcional (`Fit`) e margem para deformação/impacto; saiu o preenchimento com recorte (`Crop`) de cada coluna. Dois Eco-Lobos ficam em profundidades ligeiramente diferentes.

A dica contextual foi integrada à faixa de controles da mão, liberando sua antiga linha para a arena. Durante a seleção, o botão **?** abre a explicação correspondente à carta, com reconhecimento pelo diálogo. A posição da mão e a altura reservada dos controles permanecem estáveis. O primeiro enquadramento foi revisto após inspeção das capturas: caber na tela não bastava, pois os sprites estavam pequenos demais. O teste natural agora também exige uma altura mínima para suas áreas de apresentação.

Com fonte ampliada, os controles crescem apenas o necessário para suas duas linhas e áreas de toque. Na reprodução, o resumo mantém uma área de 128 dp com rolagem; o espaço da identificação de quem jogou é reservado antes de calcular o tamanho da carta. Isso preserva espaço para a arena e impede que a identificação cubra os indicadores dos heróis.

Cada sprite tem sombra elíptica de queda suave por gradiente radial. Ela acompanha o deslocamento horizontal e a investida no chão; quando o sprite sobe no recuo, a sombra permanece no chão, diminui e perde opacidade. O efeito funciona desde API 26 sem depender de desfoque disponível somente em Android mais recente.

Parâmetros visuais ficam em `EnemySceneTuning`. Cores e imagens continuam no tema visual do mundo. As leituras do relógio do idle ocorrem no desenho/transformação, evitando recompor o combate inteiro a cada quadro. Referência técnica: [modificadores gráficos do Compose](https://developer.android.com/develop/ui/compose/graphics/draw/modifiers).

## Limites e verificação

Movimento reduzido desativa respiração, cisalhamento, recuo, investida e parallax. Indicadores de dano, Vida, intenção e efeitos continuam disponíveis. O feedback reduzido da reprodução usa os mesmos indicadores estáticos existentes.

Motor, números de combate, bot, RNG mecânico, IDs físicos, donos, confirmação única e schema de salvamento não foram modificados. Evidências de compilação, testes Android, capturas e limitações estão em [validação](../entregas/VALIDACAO-APK-0.1.15.md). As capturas são quadros de um movimento; não validam fluidez perceptiva em telefone físico.

# Revisão do combate — estética preservada e rig parado

> **Histórico (0.4.0).** Esta revisão registra a montagem de 7 recortes parada (0.1.17). O rig de peças do Eco-Lobo foi **aposentado na 0.4.0**: o lobo é hoje a pintura inteira (`sprite_eco_lobo_v2`) com a ficha visual `EnemyVisualSpec`, brilho, salto de ataque e poses (ver [imersão dos inimigos 0.4.0](imersao-inimigos-0.4.md)). O script `preview-wolf-assembly.py` foi **removido** em 29/10/2026 (cópia em `.work-backups`). Não use este documento como regra vigente.

22 de outubro de 2026. Registro da prévia para avaliação visual.

**Integração posterior:** após o pedido do autor para gerar a nova versão do app, esta direção foi aplicada ao Compose no APK 0.1.17. A montagem continua parada; a nova interface, fontes, enquadramento do cenário e sombras agora fazem parte do app. Resultados efetivamente executados estão na [validação 0.1.17](../entregas/VALIDACAO-APK-0.1.17.md). As seções abaixo registram o checkpoint anterior à integração.

## Direção vigente desta revisão

Preservar a direção de arte de Solvarra ao simplificar a organização da tela: molduras pintadas, filigranas, gemas, ardósia e botão dourado. A primeira proposta de molduras lisas e montagem por peças esticadas foi rejeitada pelo usuário e não constitui uma direção aprovada. Verificação técnica não equivale a aprovação visual.

## Montagem real do lobo

A textura `eco_wolf_rig_source.png` é uma cópia byte a byte de `conceito visual/combate/revisao-estatica/eco-lobo-montado-estatico-r1.png`. Essa é a ilustração estática anterior usada como referência, não uma arte nova adotada nesta revisão. Uma tentativa extra de remoção de fundo por image_gen ficou como estudo descartado: a textura em produção continua idêntica ao arquivo anterior.

`eco_wolf_rig_rest.json` define sete regiões: cabeça, torso, cauda e quatro pernas. `WolfRigAssembly.kt` lê essa definição. O carregador Android cria sete bitmaps independentes usando as regiões de recorte; o renderizador compõe esses bitmaps. A ilustração inteira não é desenhada como substituto do rig.

Não há esticamento ou deformação das peças. As posições e proporções da referência são preservadas. Os apoios continuam nas alturas projetadas pela perspectiva da pintura (897, 944, 940 e 964 unidades locais), com sombra em cada sola. Não se força uma linha horizontal que deformaria a posição original. A sombra antiga no limite do componente e o padding inferior antigo continuam removidos.

A montagem fica imóvel independentemente do relógio de idle. Superfícies escondidas atrás de outras partes ainda não foram reconstruídas: **esta preparação é apenas para pose parada**. Mover as partes agora revelaria cortes; animação exige preparar sobreposições e validar juntas após avaliação da montagem. As funções antigas de movimento permanecem sem aplicação ao desenho atual.

`scripts/preview-wolf-assembly.py` e `preview.js` usam a mesma definição de regiões e textura que o código Android. A primeira produz a prova ampliada e arquivos de peças; a segunda desenha a composição no cenário da prévia. A união dos recortes preserva 629.725 dos 629.727 pixels da referência com alpha acima de 100. Esse número verifica cobertura dos recortes, não qualidade artística.

## Proposta de interface

- Moldura original `ui_solvarra_card_frame.png` em todas as cartas, com tratamento de metal para bronze, prata e ouro. A ilustração das cartas mantém suas cores.
- Ardósia e botão dourado originais, aplicados com o mesmo princípio de nove fatias do app para preservar cantos.
- Ícone de função no brasão exposto, sem estrelas de rank. O leitor e a acessibilidade identificam o rank em texto.
- Vida e intenção sob os oponentes; indicadores compactos de Rhen/Ilsa; apenas menu/ajuda na header.
- Movimento grátis acessível no menu, sem seu card separado. A frase “Sua mão · 3 ações disponíveis” continua removida.
- Alegreya e Alegreya Sans continuam como experimento de tipografia, sem presumir aprovação. Fontes e licenças OFL locais em `fonts/`.
- Reenquadramento da pintura existente para mostrar arquitetura e pedras sob as patas. Sem trocar a pintura de fundo.

A mão é representativa para comparar os metais, não um snapshot de uma partida. Números são valores base do catálogo vigente. A prévia não confirma planos nem executa turnos.

**A nova organização da interface continua apenas na prévia web.** O código Android alterado é o da montagem, fonte de arte e sombras do lobo. A tela Compose ainda não recebeu esta organização.

## Verificação

- Compilação Kotlin: aprovada, sem tarefa de geração de APK.
- 10 testes JVM aprovados: 3 da definição/limites/identidade da textura e 7 das funções anteriores de pose. Os últimos não validam animação da nova montagem.
- Prova desktop: quatro solas com diferença zero para suas âncoras de chão; `apoios-verificados.json`. Esse é um teste dos pixels locais, não um teste no aparelho.
- Prévia conferida no navegador: artes, molduras e fontes carregadas; conferência visual em retrato. Captura final: `tela-combate-estetica-preservada.jpg`.
- Teste Android atualizado para pose imóvel continua sem execução. O script histórico de gravação 0.1.16 não deve ser usado para este checkpoint.

Não executados: novo APK, instalação, emulador, telefone físico, nova animação, partida manual, FPS ou consumo. Motor, catálogo, saves e bot não mudaram. O APK entregue permanece 0.1.16. A aprovação da direção visual continua com o usuário.

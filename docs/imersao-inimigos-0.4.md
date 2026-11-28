# Imersão dos inimigos e do chefe — 0.4.0

28/10/2026. Direção do autor: "os inimigos e principalmente o boss precisam ser imersivos". Base: mapeamento do combate atual (palco, animações, efeitos, áudio, testes).

Marcas: **D** direção, **B** padrão a validar visualmente, **F** depois.

## 0 Diagnóstico

- O palco recebe ~40% da altura em 360×640: mão 140 dp, confirmar 52, barra de seleção 56 (fixa por design: a mão não pula sob o dedo), heróis 48, cabeçalho 48 e o rótulo do inimigo (76 dp **abaixo dos pés**) disputam a tela. O Kael fica limitado pela subida de 14 dp acima do chão, não pela escala.
- O Kael é uma imagem única que só "respira" (±2%). Carga e Juízo existem só como texto; `BossPhase2Entered` tem som e 850 ms de destaque, mas nada muda na imagem. Sem entrada, sem música de chefe.
- Não há partículas, vinheta nem morte animada (o inimigo vencido só esmaece).
- O idle do lobo foi parado porque o rig de peças revela cortes ao mover (não por gosto). **Não reativar o rig** nesta versão.

## 1 Princípios (D)

1. **Ler só estado confirmado.** Nenhum efeito muda regra, número, RNG ou ordem. Prévia e bot intocados.
2. **Movimento reduzido**: sem tremor, sem flashes fortes, sem partículas contínuas, sem câmera; entradas e transformações viram transições estáticas curtas com o mesmo texto (`direcao_de_arte.md` §7).
3. **Sem novas dependências.** Canvas do Compose, determinístico (semente fixa por combate) e barato: ≤ 48 partículas vivas, nada de alocação por quadro.
4. **Tudo pulável**: toque encerra entrada/transformação; velocidade 2x da reprodução encurta tudo proporcionalmente.
5. Preservar testTags e contratos dos testes de combate; mudar teste só quando o contrato muda de propósito, dizendo o porquê.

## 1.1 Padrão único de inimigo (D, autorizado pelo autor em 29/10)

Hoje cada inimigo tem uma estrutura: o lobo é um rig de 7 peças paradas, Kael e Sentinelas são imagem única. O autor autorizou refazer o padrão, mantendo personalidade. Decisão:

- **Todo inimigo = ficha visual (`EnemyVisualSpec`) num registro central**, lida pelo palco, pela reprodução, pelo diário e pelos testes. Nenhum `when` espalhado por tipo de inimigo na UI.
- Campos da ficha:
  - **poses**: `ESPERA` (obrigatória), `PREPARO`, `GOLPE`, `FERIDO`, `FASE2_ESPERA`, `FASE2_PREPARO` (opcionais; ausente cai para a mais próxima). Cada pose tem a sua máscara de brasa.
  - **enquadramento**: escala de exibição, ponto dos pés na imagem, lado para onde olha.
  - **papel**: `COMUM`, `ELITE`, `CHEFE` — define rótulo (sob os pés ou barra de chefe), tamanho mínimo, entrada.
  - **personalidade** (perfil de movimento e efeito, só dados): espera (respiração: amplitude/período; balanço; deslocamento), ataque (investida, salto em arco, pancada no chão, corte), reação ao golpe (recuo, quase imóvel com lascas, cambaleio com brasas), derrota (cinza, desmoronar em pedra, rachaduras de luz), cor e força do brilho, partículas de aura, sons.
- Personalidades iniciais:
  - **Eco-Lobo**: predador inquieto — respiração rápida (~1,8 s), balanço lateral de quem ronda, ataque em salto curto em arco até o alvo, recuo rápido ao apanhar, derrota em cinza que se espalha.
  - **Sentinela de Lasca**: peso de pedra — respiração lenta (~4,5 s) quase imperceptível, ataque com preparo alto e pancada que levanta poeira e uma onda no chão, ao apanhar quase não se move e solta lascas, derrota desmoronando em blocos com brasas.
  - **Sentinela Ancestral**: como a de Lasca, mais lenta e pesada, núcleo do peito pulsando com a Carga.
  - **Kael**: ameaça contida — respiração lenta e profunda, leve inclinação para a frente quando prepara o Juízo, golpe com preparo, corte em arco e congelamento no impacto, cambaleio curto com faíscas ao apanhar, entrada e Fase 2 próprias, derrota com rachaduras de luz e queda em cinza.
- **O rig de peças do lobo é aposentado**: o lobo passa a usar a pintura inteira (`sprite_eco_lobo_v2`) como todos, com poses do lote 5. O código e o teste que fixam o rig parado saem; os contratos de tela (testTags, alvo clicável, tamanho mínimo, rótulo de Vida) continuam.
- Inimigo novo (segundo mundo) = nova ficha + arte, sem código novo de palco.

## 2 Pacotes

### A. Palco de chefe (D)
- Em luta com chefe (Kael), nome, Vida, Carga e intenção sobem para uma **barra de chefe** no topo do palco (largura total, abaixo do cabeçalho), liberando o espaço sob os pés.
- Kael passa a ocupar a arena: alvo **2,5–3× a altura do Eco-Lobo** em 360 dp, pés numa linha de chão mais baixa, podendo passar por trás dos selos do cabeçalho (os selos ganham fundo próprio legível).
- Outros inimigos continuam com o rótulo atual. A Sentinela Ancestral (elite) mantém 1,5×.
- O sprite continua clicável para escolher alvo (`enemy-sprite:<id>`).

### B. Inimigos vivos (B)
- **Brilho das brasas**: máscara emissiva gerada offline de cada sprite (pixels laranja/amarelo saturados das fissuras) desenhada por cima com alfa pulsando devagar (ciclo 2–3 s, fase por inimigo). Lobo, Sentinelas e Kael têm fissuras de brasa na própria arte.
- O lobo continua com o rig parado; o brilho é uma camada por cima. O teste que fixa o rig parado passa a garantir "geometria das peças imóvel", não "nenhum pixel muda".
- **Partículas de ambiente** por cenário: brasas subindo (atos 2, 4 e 5), cinza caindo na arena do Kael. Leves e lentas.

### C. Telegrafia (D)
- **Carga do Kael** (e Marco Ancestral da Sentinela Ancestral): anel de brasa no chão sob os pés que cresce a cada ponto (1/3, 2/3, 3/3) e brasas subindo da armadura.
- **Juízo anunciado**: faixa "Juízo das Cinzas" atravessando o palco ao revelar a intenção, vinheta vermelha pulsando nas bordas enquanto estiver pendente, marcador no herói-alvo principal e no secundário. É o sinal que torna o Juízo legível antes de acontecer (era a dúvida do playtest T3V4).

### D. Ataques e golpes (B)
- **Troca de pose**: conjunto de poses por inimigo (`espera`, `preparo`, `golpe`, e para o Kael `fase2_espera`, `fase2_preparo`). Sem arte, cai para a pose de espera. A reprodução usa `preparo` na antecipação e `golpe` no impacto. Arte: lote 5 do Flow.
- **Peso do golpe**: congelamento de 60–80 ms (hitstop) nos golpes fortes do chefe e nos Supremos; tremor curto só nos golpes do Kael e no Juízo (≤ 8 dp, 250 ms).

### E. Entrada do chefe (D)
- Ao iniciar a luta do Kael (1ª tentativa): ~2,5 s — tela escurece, arte de abertura (`bg_kael_entrada`, lote 5; provisório: o próprio sprite ampliado sobre a arena escurecida), faixa com "Kael, General das Cinzas" e subtítulo, cinza girando, ronco grave. Toque pula. Nas repetições, versão de 0,8 s.

### F. Fase 2 (D)
- No `BossPhase2Entered`: clarão laranja curto, tremor, troca para o sprite de Fase 2 (lote 5; provisório: brilho ×2, tom avermelhado e brasas contínuas na armadura), faixa "Kael despertou!" já existente. Durante a Fase 2: gradação quente persistente no palco e partículas mais densas.

### G. Derrota dos inimigos (B)
- Inimigo comum: dissolve em cinza (ruído de alfa + partículas subindo, ~600 ms).
- Kael: câmera lenta curta, rachaduras de luz, desmorona em cinza, depois a vitória.

### H. Som (B)
- Kael tem trilha própria: a trilha de combate tocada em velocidade maior e um zumbido grave sintetizado por baixo; na Fase 2 acelera mais. Efeitos novos sintetizados: carga do Juízo (ronco crescente), golpe pesado, entrada e queda do chefe. Trilha composta de chefe é **F** (o autor pode gerar e enviar).

## 3 Ordem de implementação

1. W11: máscaras emissivas (script offline + recursos), sistema de partículas, brilho pulsando, telegrafia da Carga e do Juízo, morte em cinza.
2. W12 (**feito na 0.4.0**): palco de chefe, escala do Kael, entrada, Fase 2, hitstop e tremor, estrutura de poses, som. Ver [validação 0.4.0](../entregas/VALIDACAO-APK-0.4.0.md).
3. Lote 5 do Flow (`assets-staging/inimigos/PROMPTS-LOTE-5.md`): poses de ataque, Fase 2 e arte de abertura. Integração quando o autor gerar.

## 4 Fora (F)

Rig animado de peças, trilha composta, câmera 3D, vibração do aparelho (avaliar depois com o autor).

## 5 Como ficou na 0.4.0 (W12)

- **Ficha**: `EnemyVisualSpec.kt` é o único lugar que distingue o inimigo; `EnemyStaging.kt` (novo) lê a ficha para poses de ataque, tremor, dicas de som/hitstop/câmera lenta, barra de chefe, clarão e gradação da Fase 2, entrada e rachaduras. Lobo = pintura inteira a 1,25×; Lasca 1,3×; Ancestral 1,5×; Kael 3,0× limitado a "pés + 40 dp" (sobe atrás dos selos do cabeçalho).
- **Ataques**: lobo salta em arco até o herói-alvo (55% do caminho) e volta; Sentinelas sobem (`PREPARO`), batem (`GOLPE`) e levantam poeira + anel no chão; Kael inclina para trás, corta com arco de brasa, congela 70 ms e treme o palco ≤ 8 dp por 250 ms. Supremos também congelam 70 ms. Movimento reduzido: só a troca de pose, sem salto, tremor, congelamento nem clarão.
- **Entrada do chefe**: 2,5 s na 1ª vez (por aventura e chefe, memória do processo), 0,8 s nas repetições; reduzido = cartão estático com a mesma fala; toque pula; nunca altera estado. `bg_kael_entrada` é usado automaticamente quando existir em `res/drawable-nodpi` (senão o sprite ampliado).
- **Som**: seis efeitos sintetizados (`scripts/audio/make_boss_sfx.py`: `sfx_juizo_charge`, `sfx_boss_heavy_hit`, `sfx_boss_intro_boom`, `sfx_boss_fall`, `sfx_stone_slam`, `sfx_wolf_snarl`) e um zumbido em laço (`music_boss_drone`). Com chefe vivo a trilha de batalha toca a 1,06× (1,12× na Fase 2) com o zumbido por baixo.
- **Pendente do lote 5 do Flow**: poses `PREPARO`/`GOLPE`/`FERIDO`/`FASE2_*` e `bg_kael_entrada` (a ficha já cai para `ESPERA`, com inclinação/escala como sinal).

## 6 Lote 5 integrado (0.5)

- Recorte e alinhamento: `scripts/art/key_lote5.py` (chave do verde com alfa suave, remoção do verde nas bordas do fogo, erosão de 1 px, limpeza de pontos soltos; pés, âncora e escala do corpo iguais ao sprite de repouso; PNG de 256 cores). Máscaras de brasa de cada pose: `scripts/art/make_glow_masks.py`.
- Kael: `ESPERA` `sprite_kael_v2`, `PREPARO` `sprite_kael_preparo`, `GOLPE` `sprite_kael_golpe`, `FASE2_ESPERA` `sprite_kael_fase2`, `FASE2_PREPARO` `sprite_kael_fase2_preparo`; entrada `bg_kael_entrada` (ficha `introArtRes`). Eco-Lobo: `PREPARO` `sprite_eco_lobo_bote` (vale para o salto e a mordida). Sentinela de Lasca: `PREPARO` `sprite_sentinela_golpe` (martelo erguido), `GOLPE` volta ao repouso (martelo embaixo). Ancestral: pose única (E3 não gerada).
- O repouso do Kael e da Lasca passou das repinturas 0.1.10 (`enemy_*_painted`) para as pinturas v2, das quais o Flow derivou as poses: com a repintura a troca mudaria o acabamento a cada golpe.
- Espada ou martelo erguido saem do quadro de repouso: a pose tem margem transparente em cima (`PoseArt.extraTop`) e o palco aumenta a caixa da pose na mesma proporção, mantendo escala e pés.
- Na Fase 2 o tom avermelhado provisório só fica no golpe (sem arte própria de Fase 2); ao apanhar, o Kael fica na espera da Fase 2. Movimento reduzido: só a troca de pose.



## 7 Kael inteiro sob a barra (0.5.x)

- Retorno do autor: a 360×640 dp a cabeça e o tronco do Kael ficavam atrás do cabeçalho e da barra de chefe (a figura subia 40 dp acima do palco).
- Agora o chefe nunca sobe (`riseDp = 0`): `bossSpriteBoxHeight` (EnemyStaging.kt) dimensiona a caixa para que o ponto mais alto de qualquer pose — margem da pose (`extraTop`, espada erguida e arco do corte), respiração e escala do golpe, `bossPoseHeadroom` = 0,116 da altura no Kael — fique 3 dp abaixo da barra medida. Pés a 2 dp do fim do plano; `displayScale` 3 só limita em telas altas.
- Barra de chefe compacta (≈42 dp): nome, linha de Vida e números numa linha; Carga, estados e intenção na segunda.
- Altura da pintura do Kael (cálculo; plano medido nas capturas 0.4.0/0.5.0): ~107 dp no combate a 360×640 com barra de 3 botões, ~190 dp a 414×736; na reprodução (plano ~130 dp, mãos visíveis) ~67 dp. Testes: `BossStageTest` (JVM) e `assertKaelUnderTheBar` em `BossStagingVisualTest` (repouso, preparo, golpe, Fase 2).

## 8 Barra de chefe no cabeçalho e Kael grande (0.5.1)

- Retorno sobre a 0.5.x: para caber sob a barra, o Kael caiu de ~207 dp (com a cabeça escondida) para ~107 dp de pintura a 360×640 e ~67 dp na reprodução; perdeu o peso de chefe.
- **A barra de chefe virou a linha do cabeçalho** (`BossBarSlot`, `EnemyStaging.kt`): no combate fica à esquerda do menu (e do chip "✦ N" das bênçãos na jornada); na reprodução, no lugar de "Turno N · Em combate", ao lado de "1x" e "Histórico". O palco recebe `bossBarInStage = false` e o chefe usa a altura inteira do palco. Em modo compacto o nome é curto ("Kael"), os estados sobem para a 1ª linha ao lado dos números, sem espaços ("🔥1 ◇ ❄2") e a 2ª linha fica para Carga e intenção. Tags mantidas: `boss-bar:<id>`, `enemy-life:<id>` (a caixa tocável), `enemy-intent:<id>`.
- O rótulo "Ato 5 de 5 · Nível 5" e o selo de regras de teste passam para o menu durante a luta do chefe. Na sala remota o combate mostra um botão "Sala" (`remote-connection`) ao lado da barra; a **reprodução remota mantém a barra no palco** (o botão "Conexão" não deixa largura), com a geometria da 0.5.x.
- **Folga de pose só onde há ataque** (`bossPoseHeadroom(spec, attackPoses)`): na tela de planejamento só existem as poses de repouso (espera e espera da Fase 2), então a caixa reserva só a respiração (0,014); na reprodução reserva a espada erguida e a escala do golpe (0,116). Sem a barra no palco, o limite é o topo do palco (`HEADER_GAP_DP = 0`); entre o cabeçalho e o palco ficam 2 dp na luta do chefe.
- Medido no emulador (360×640 dp): pintura do Kael **≈164 dp** no combate (quadro do teste visual, plano 177 dp; repouso e Fase 2) e ≈144 dp nos quadros de preparo/golpe do mesmo quadro (folga do golpe); na reprodução real o plano é menor (mãos e painel), ~107 dp pelo cálculo, não medido em pixel. Cálculo (`BossStageTest`): 167 dp a 360×640 (plano 180), 107 dp na reprodução (plano 130), 261 dp a 414×736. A cabeça, a viseira e o tronco ficam inteiros em todas as poses (`assertKaelUnderTheBar` exige o ponto mais alto de cada pose abaixo da barra e dentro do palco).
- **Geada (Olhar do Inverno)**: o chip de estados do inimigo mostra "❄ Geada · N" (floco esmaecido na cor de controle; "❄ N" em três raias, "❄N" ao lado da Vida na barra de chefe do cabeçalho) enquanto o motor ainda trata o alvo como "com geada" (`enemyFrostTurnsLeft` lê `perkTriggers.frostUntilTurnByEnemy`; N conta o turno atual). Sem a bênção não aparece. Descrição acessível: "Com geada por N turnos: Olhar do Inverno, Ilsa causa mais dano". Só apresentação; nenhuma regra nova.

# Rodada 1 · gd-mobile (Game Design · Mobile) — diagnóstico

20/12/2026. Somente leitura: li documentos e código. **Não rodei simulação nem Gradle, e não joguei.** Os tempos de planejamento são estimativa minha, porque não existe dado humano escrito (`docs/ROADMAP.md:113`). Marcas: D, B, T e F, como no GDD.

## (a) Diagnóstico

### 1. Quanto dura uma luta e uma jornada

| Medida | Valor | Fonte |
|---|---|---|
| Turnos por luta (simulação J.1, mediana) | comuns 3–4, elite 5, Kael 6 (novato+novato: 8) | `docs/jornada-0.3.0-calibracao.md:46-78` |
| Lutas por jornada | 3 a 4 em 5 atos (o pântano não tem luta) | `docs/jornada-0.3.0.md:20-26` |
| Turnos por jornada | cerca de 15 a 18 | soma das linhas acima |
| Replay de um turno de referência (12 etapas, 1×) | 12,2 s | `entregas/evidencias-0.7.0/composicao-combate.md:51` |
| Duração de cada quadro | 150 a 1.050 ms, mais 520/740 ms de faixa da técnica, 55–90 ms de pausa no impacto e câmera lenta 2× na morte do chefe | `CombatPresentation.kt:82-112`, `TechniqueCutInPresentation.kt:50-51`, `BattlePlaybackScreen.kt:130-136`, `EnemyStaging.kt:79` |
| Planejamento | não medido em pessoas. O relatório grava `planningDurationMs`, mas nenhum relatório humano foi registrado | `TelemetryRecorder.kt:166`, `ROADMAP.md:113` |

**Estimativa (opinião):** de 30 a 60 s de planejamento por herói e por turno.
- **Solo:** cerca de 1 min por turno. Isso dá 3–5 min por luta comum, 6–9 min contra Kael e **25–35 min por jornada**, contando cenas, deck e bênçãos.
- **Dupla no mesmo aparelho:** os dois planejam em sequência e há duas telas de passe por turno (`RessonanciaViewModel.kt:1772-1776` e `:1851`). Isso dá de 1,7 a 2 vezes o tempo do solo, ou 45–60 min. O protocolo de playtest antigo já previa 60–80 min (`docs/playtest-humano-T3V4.md` §4).

**Leitura:** uma luta (3–8 min) é uma boa unidade de sessão no celular. A jornada é longa para uma sessão só, mas o save antes de animar e a retomada do replay (GDD §7.1, `game_design_document.md:246`) já permitem parar em qualquer turno. O problema não é o tamanho, e sim **onde ficam os picos**: o clímax quase só acontece no fim (ver E4).

### 2. Onde o jogador espera ou decide sem entender

- **E1 · No solo, o parceiro é invisível na hora de decidir.** O bot planeja **depois** que o humano confirma e lê só os sinais públicos (`RessonanciaViewModel.kt:1730-1745`). O humano nunca reage ao parceiro, e a cooperação só aparece no replay. O próprio contrato do J.5 admite isso: "o aviso chegaria tarde" (`docs/quebra-em-dupla-5.0-J.5.md:149`). Divergência pequena: esse documento cita `:1679-1695`, mas o código atual, ainda sem commit, está em `:1730-1745`. Solo com bot é o modo principal no celular, e é nele que a cooperação vira um "vazio".
- **E2 · Na dupla local, quem planeja espera 100% do tempo do outro.** O passe do aparelho é sequencial (`CombatScreen.kt:326-347`). Num aparelho só isso é inevitável, mas a espera não tem nada para olhar.
- **E3 · Replay passivo.** São cerca de 12 s por turno, quase um quarto do tempo do turno no solo. O jogo já tem 2× e "Pular animação" (`BattlePlaybackScreen.kt:336`, `:466`). O risco é a pessoa pular sempre e perder justamente o retorno sensorial.
- **E4 · O Supremo (o momento de anime) não cabe nas lutas comuns.** O medidor é 6, ganha no máximo 2 por turno e acende no início do turno seguinte, então **o primeiro U sai no turno 4, no mínimo** (`game_design_document.md:252`, `RulesetCatalogue.kt:143-145`). As Centelhas zeram a cada luta (`game_design_document.md:340`, `FirstMatchTips.kt:61`). Com a mediana das lutas comuns em 3 turnos, a maioria das lutas antes da elite termina sem Supremo nem Ressonância. **Inferência, não medida no J.4.**
- **E5 · A decisão só ganha resposta depois do "Lutar".** A prévia mostra números no diálogo e no botão (`CombatDecisionDialogs.kt:252`), mas a arena não mostra a Vida projetada, e planejar não gera nenhum impacto (`docs/movimento-combate-0.1.15.md`, item 3). Entre decidir e ver o resultado passam de 30 a 60 s.
- **E6 · Onboarding carregado de termos.** São 14 dicas (`FirstMatchTips.kt:22-49`) e cerca de 15 termos: Centelha, Fusão, Inspirada, Em trânsito, Carga, Resistência, Iniciativa, Brasa, Calmaria, Ponte, Elo… A primeira luta vem depois do prólogo, da cena, da rota e do passo de deck. Com a coleção base, esse passo provavelmente não tem escolha real ("usa as três base", `DeckRules.kt:88`; não conferi em aparelho).
- **E7 · Falta vibração.** Há muito investimento em VFX (linhas E3 a Beta 22 do roadmap), mas a única vibração está na seleção de deck (`DeckSelectionScreen.kt:215`). Acerto, morte, Supremo e dano recebido não vibram.
- **E8 · Nada chama a pessoa de volta amanhã.** Só existem Diamantes por luta e a loja a 40 ◆ (`game_design_document.md:132`). Isso é tema de produto e fica só registrado aqui.

## (b) Propostas

### MOB-1 · Telemetria de ritmo (pré-requisito) — B, esforço P
- **Problema:** sem números de sessão, toda proposta abaixo é opinião.
- **Mudança:** acrescentar ao relatório por turno `replayWallMs`, `replaySkipped` e `replaySpeed`. Acrescentar por luta e por jornada `passDeviceWaitMs`, o tempo de relógio (monotônico) e o ponto de abandono (última tela antes de 24 h sem retomar).
- **Regras do projeto:** campos novos com `@EncodeDefault(NEVER)`. Nada lido pelo RNG nem pelas regras, como já vale para `planningDurationMs` (GDD §15).
- **Arquivos:** `core/replay/PlaytestReport.kt`, `TelemetryRecorder.kt`, `RessonanciaViewModel.kt`.
- **Medição:** um teste JVM de serialização e retrocompatibilidade (relatório antigo lido sem erro) e 5 sessões humanas no S25 Ultra com o relatório exportado.
- **Riscos:** nenhum na regra. Os relatórios crescem um pouco.

### MOB-2 · O bot fala primeiro no solo — T, esforço M
- **Problema:** E1.
- **Mudança:** no início do turno, antes de o humano planejar, o bot publica até 2 sinais (os mesmos `PingType` da dupla) a partir da própria mão e do estado público. Depois ele planeja como hoje, dando preferência ao que anunciou. Isso repete o que o GDD §4 já faz na dupla: quem planeja primeiro deixa os sinais visíveis.
- **Restrições:** nova versão de política (por exemplo `bridge-10-anuncia`). As políticas V4–V7 e `bridge-8`/`bridge-9` não mudam, e o anúncio usa só informação permitida.
- **Impacto:** cria uma decisão reativa no solo ("ele vai congelar, então eu…") e permite que a Quebra do J.5 seja combinada no solo.
- **Arquivos:** `BotPolicies`, `UtilityBotPlanner`, `RessonanciaViewModel.kt:1730`, `CoopSignals.kt`.
- **Medição:** simulação nov+bot comparando o braço com anúncio e o braço sem. Critério: Vida perdida na caravana igual ou menor, e o bot cumpre o que anunciou em pelo menos 80% dos turnos. Depois, uma partida com pessoas, perguntando "o parceiro parecia jogar com você?".
- **Riscos:** um anúncio descumprido frustra mais do que o silêncio.

### MOB-3 · Vida projetada na arena durante o planejamento — B (UI), esforço M
- **Problema:** E5.
- **Mudança:** cada ação colocada no plano escurece, como "fantasma", a parte da barra de Vida e Guarda que ela vai tirar. Quando o plano próprio derruba o inimigo, aparece a marca "cai". O valor vem **da mesma simulação do plano próprio que já gera os números dos botões**, sem cálculo novo. A legenda diz "só suas ações": o plano do parceiro continua secreto.
- **Arquivos:** `BattleHud.kt`, `BattlefieldStage.kt`, `CombatScreen.kt`.
- **Medição:** teste JVM de igualdade entre o fantasma, a prévia e o resultado com o parceiro passando (0 divergências em 1.000 sementes, como no 0.2.3). Na partida com pessoas, menos ações sobrando em inimigo já morto, contadas no relatório como dano excedente (`overkillDamageToEnemy`).
- **Riscos:** com a Iniciativa intercalando as ações, o fantasma pode ficar otimista. A legenda precisa deixar isso claro.

### MOB-4 · Supremo alcançável em toda luta — T, esforço M (depende do gd-card)
- **Problema:** E4.
- **Mudança, opção A:** metade das Centelhas do fim da luta, arredondada para baixo e com teto 3, passa para a próxima luta da jornada. Isso liga as lutas entre si e premia quem jogou bem antes.
- **Mudança, opção B, mais simples:** começar cada luta com 2 Centelhas, número no catálogo. Assim o U fica possível no turno 3.
- **Restrições:** ruleset novo. T.1, T.2, J.1 e J.4 continuam congelados. Na opção A, um campo novo na jornada com `@EncodeDefault(NEVER)`.
- **Medição:** harness de jornada medindo a % de lutas com pelo menos 1 Supremo (meta: 60% ou mais nas comuns). As medianas continuam dentro de comuns 3–5, elite 4–6 e Kael 6–8. A derrota do novato em Kael não piora. A paridade das 18 técnicas é refeita.
- **Riscos:** lutas mais curtas e Kael mais fácil. A opção A também pode virar "guardar Centelha" e jogar mal de propósito no fim.

### MOB-5 · Replay mais enxuto e com vibração — B, esforço P a M
- **Problema:** E3 e E7.
- **Mudança:**
  1. Quadros menores (movimento, Centelha, Guarda sem carta, fusão) passam a durar 50% do tempo atual em `CombatPresentation.kt:82-112`. Acertos, golpes de inimigo, Supremo, Quebra e morte ficam como estão.
  2. Segurar o dedo na tela acelera para 2×, além do botão atual.
  3. Vibração curta em acerto Ouro, Supremo, Ressonância, Quebra, morte e dano recebido em Vida. Ela segue o "movimento reduzido" e ganha um interruptor próprio.
- **Meta:** turno típico de 7 a 8 s em 1×.
- **Arquivos:** `CombatPresentation.kt`, `BattlePlaybackScreen.kt`, `ui/vfx/VfxEngine.kt`.
- **Medição:** com o MOB-1, a mediana de `replayWallMs` e a taxa de "Pular" antes e depois. Critério: a taxa de pular cai, ou fica abaixo de 20%. `VfxStyleGuardrailTest` continua verde, sem regressão de quadros no S25 (P37).
- **Riscos:** vibração demais cansa. O teto é 1 vibração por quadro e nenhuma em evento repetido.

### MOB-6 · Jornada em capítulos e primeiros 5 minutos enxutos — B, esforço P
- **Problema:** E6 e o tamanho da jornada.
- **Mudança:**
  - **Pular o passo de deck** quando não há escolha (coleção base, sem empréstimo). A primeira luta começa 2 telas mais cedo.
  - **Dicas da primeira luta:** reduzir a 4 (intenção, carta→alvo, fusão→Centelha, Lutar). As demais aparecem só quando o termo surge pela primeira vez.
  - **Fim de cada ato:** um marco de parada ("Ato 2 de 5 · progresso salvo · próxima luta ~5 min") com "Continuar" e "Parar aqui".
- **Arquivos:** `FirstMatchTips.kt`, `JourneyScreens.kt`, `JourneyDirector.kt` (apenas o salto de fase, com o mesmo `confirmDeck`).
- **Medição:** um teste instrumentado com o tempo da instalação até o primeiro "Lutar" (meta: 90 s ou menos sem o prólogo) e o ponto de abandono do MOB-1.
- **Riscos:** pular o deck esconde que ele existe. Basta mostrá-lo na primeira luta em que houver escolha.

## (c) O que NÃO mexer

- Save antes de animar, retomada do replay e confirmação única (GDD §7.1).
- Avanço automático ao fim do replay e botão fixo na tela de passe.
- **Sem cronômetro** (GDD §4, `game_design_document.md:142`): no celular, a pausa livre vale mais que a pressão.
- Uma função de dano: MOB-3 só reaproveita a prévia.
- Rulesets e goldens congelados.
- Guardrails de VFX.
- **Nenhuma camada nova de VFX** antes de fechar a meta de 60 fps (P37). O ganho sensorial barato está na vibração e no ritmo, não em mais partículas.

## (d) Dependências

- **gd-card:** números e paridade do MOB-4. Também conversa com as DQ-1 a DQ-4 do J.5, porque MOB-2 e MOB-4 mudam quantas vezes a Quebra acontece no solo.
- **game-ai (bot):** MOB-2.
- **UX/UI e frontend:** MOB-3, MOB-5 e MOB-6.
- **Produto:** E8 (o motivo para voltar) e a leitura da duração total.
- **Storytelling:** o texto dos marcos de capítulo.
- **Revisor:** aprova antes de qualquer edição.
- **Ordem sugerida:** MOB-1 → MOB-6 e MOB-5 (só UI) → MOB-3 → MOB-2 e MOB-4 (dependem de simulação e do autor).

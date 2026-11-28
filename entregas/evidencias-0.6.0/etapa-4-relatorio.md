# Etapa 4 da 0.6.0: relatório final

03/11/2026. Contrato: [etapa-4-linha-do-tempo-volteria.md](../../docs/prompts-0.6.0/etapa-4-linha-do-tempo-volteria.md). Foi feito por trabalhadores em sequência, um passo do contrato por vez, com a bateria completa do README verde ao fim de cada passo. Depois veio uma auditoria independente, só de leitura, e uma rodada de correções do que ela achou. Backup do estado de entrada: `.work-backups/pre-etapa4-volteria-20261102/`.

**Resumo.** Voltéria é uma era futura de Solvarra, jogável offline do começo ao fim: solo com bot e dupla no aparelho, cinco atos, regra Sobrecarga e cinco ecos que leem a Crônica congelada, mais o Códex na Coleção. Os testes rodaram na JVM e o APK `0.6.0-dev.4` foi compilado. **Não houve teste em aparelho:** o emulador travou na inicialização do WHPX, pela terceira vez (ver §6).

## 1. Arquivos

**Motor, novos**
- `content/EraCatalogue.kt`: eras (`presente`, `futuro_volteria`), `Era.payable` e todos os números da Sobrecarga (`OverloadCatalogue`), com as variantes `rede_padrao`, `rede_instavel` e `rede_apagao`; só a primeira é usada.
- `content/SiteCatalogue.kt`: catálogo de locais (siteId, âncora, nome e cena por era).
- `content/EnemySkinCatalogue.kt`: peles de inimigo sobre perfis calibrados (`profileOf`, nomes, nomes das intenções).
- `rules/OverloadRules.kt`: Rede, ritmo, bônus de Ataque, redução da Guarda, torção da intenção.
- `rules/HeroGuardRules.kt`: ponto único de ganho de Guarda de herói, usado pelas quatro fontes e pela prévia.
- `chronicle/Echo.kt`: modelo e catálogo dos ecos E1–E5 e o "ato efetivo".
- `chronicle/Codex.kt`: o que a jornada grava como "visto".
- `puzzle/PuzzleTerms.kt`: vocabulário de uma Prova (Circuito, Antenas).

**Motor, alterados:** `Journey.kt` (era, jornada `volteria`, peles das Provas, final por jornada), `JourneyDirector.kt` (ato efetivo, perfil dos inimigos, textos sem Diamantes em era sem pagamento), `GameEngine.kt` (passo 7, Guarda central, Vida e papel pelo perfil), `DamageAndEffectsRules.kt` (+25% na soma ofensiva), `EffectInterpreter.kt`, `PlanAssistanceRules.kt`, `EnemyRules.kt`, `IdsAndEnums.kt` (4 `EnemyKind`), `CombatModels.kt`, `JourneyModels.kt`, `EventsAndResults.kt` (4 eventos), `AchievementCatalogue.kt`, `PlayerCollection.kt`, `PuzzleCatalogue.kt`, `PuzzleHints.kt`, `PuzzleSnapshot.kt`, `Chronicle.kt`, `TurnPlaybackBuilder.kt`, `PlaytestReport.kt`, `TelemetryRecorder.kt`.

**App, novos:** `economy/VolteriaAccess.kt` (regra de acesso), `ui/VolteriaVisuals.kt` (paleta, tema, fundos desenhados, tinta dos inimigos), `ui/VolteriaArena.kt` (faixa da Rede e regra em uma frase), `ui/CodexScreen.kt` (Códex), `res/drawable/bg_volteria_*.xml` (5 vetores de reserva).

**App, alterados:** `MainActivity.kt`, `RessonanciaViewModel.kt`, `HomeAndAdventureScreens.kt`, `JourneyScreens.kt`, `JourneyCombatExtras.kt`, `JourneyNarration.kt`, `CombatScreen.kt`, `CombatPresentation.kt`, `CombatPlaybackAndHelpComponents.kt`, `BattlePlaybackScreen.kt`, `BattleSceneBackdrop.kt`, `BattlefieldStage.kt`, `CollectionScreen.kt`, `DeckSelectionScreen.kt`, `ProvaScreens.kt`, `CoopSignals.kt`, `EnemyVisualSpec.kt`, `EnemySceneVisuals.kt`, `EnemyStaging.kt`, `WorldVisualAssets.kt`, `CollectionRepository.kt` (`codexSeen`, `v2Lost`), `ProfileEconomy.kt`, `build.gradle.kts` (versionCode 39, versionName `0.6.0-dev.4`).

**Servidor:** `LegacyViewCompat.kt` (só mapeamentos de compatibilidade: Drone → `ECO_LOBO`, Segurança → `SENTINELA_LASCA`, Executor → `SENTINELA_LASCA`, porque o 0.2.2 não tem o Ancestral, e Aurora → `KAEL`) e `LegacyViewCompatTest.kt` (os 4 eventos novos revisados). Protocolo e regras do servidor não mudaram.

**Testes novos:** `EraCatalogueTest` (7), `OverloadRulesTest` (10), `VolteriaEnemiesTest` (7), `VolteriaJourneyTest` (7), `VolteriaEchoesTest` (18), `VolteriaDigestGoldenTest` (1), `ShopPricingIdsTest` (2), `VolteriaEconomyViewModelTest` (4), `VolteriaEchoesViewModelTest` (9), `VolteriaAppViewModelTest` (20) e, só compilado, o instrumentado `VolteriaArenaAndCodexTest` (7). Golden novo: `journey-volteria-5.0-J.2-seeds-1-50.txt`.

## 2. Decisões B

Todas as do contrato (B4.1–B4.12) foram aplicadas. As decisões novas, tomadas na implementação:

| Decisão | Motivo |
|---|---|
| Nomes de intenção que a §2.2 não dá: Disparo de Varredura, Sincronizar, Escudo Cromado, Bastão de Choque, Blindagem do Executor, Golpe Cromado, Sentença Cromada | Faltava nome para três peles |
| As torções do inimigo valem em `rede_padrao` e em `rede_instavel` | Elas são do inimigo, não da variante |
| Circuito = pântanos espelhados; Antenas = posições novas com os mesmos ótimos (4, 5 e 6); Antenas alinhadas também emprestam carta | Nenhuma regra nova de Prova; a solubilidade foi conferida por busca exaustiva |
| Ato 4 sem Provas tem uma opção só | O documento traz duas, e a segunda é a Prova |
| Âncoras novas: vila "a praça redonda com o poço de pedra no centro"; oficina_maia "a bancada sob o toldo remendado" | A §3.2 não cobre esses locais |
| Alvo do eco = era + local, não índice de ato; uma variante de cena por ato, trocando a narração inteira | Sobrevive a mudanças na ordem dos atos |
| E1 virou a "Feira da Caravana" (o id continua `mercado_suspenso`) | O ato 1 já tem o Mercado Suspenso em qualquer Crônica; com a caravana perdida, a história se contradizia |
| "Isto muda Voltéria" nos Selos com Provas diz "conforme o desfecho da prova" | Só a falha grava VENCIDA |
| Marca de visita por local (`ach:futuro_volteria:{site}:visita:SCENE`, valor 0) só em Voltéria | Locais sem luta nunca ficavam "vistos"; o Presente continua lendo as chaves pagas |
| "Há algo novo aqui" só para variantes de eco alcançáveis e não vistas | Antes acendia em toda rota não feita e apagava o sinal da Crônica |
| Regras de teste desligadas depois de começar Voltéria: cai na preparação do Presente com "Voltéria abre ao concluir a jornada do Presente." | Antes o botão não fazia nada |
| "Nova jornada" no fim de Voltéria repete Voltéria; o fim usa o fundo do último ato | Coerência da era |
| O "já bonificado" da Sobrecarga, por herói, fica em `CombatState` | `HeroCombatState` está congelado no esquema 0.2.2 do servidor |

## 3. Jornada de Voltéria

`volteria`, era `futuro_volteria`, `payable = false`. Níveis e Vida por ato iguais aos da J.1. Os valores das chaves vêm de `CollectionCatalogue` (COMMON 5, CARAVAN 10, ELITE 10, BOSS 25, ENDING 5), conferidos no código pela auditoria. **P(volteria) = 65.** Um relatório intermediário disse 120; está errado.

| Ato | Local | Opções | Encontro (pele → perfil) | Chaves (valor, nenhuma paga) |
|---|---|---|---|---|
| 1 | vila (Distrito Velho, estação) | Defender o Mercado Suspenso · Seguir o sinal da Lasca (Aurora −1 de Carga) · [E4] Rota de manutenção | 2 Drones → Eco-Lobo · Segurança + Drone → Sentinela de Lasca + Eco-Lobo | `vila:mercado:FIGHT` 5, `vila:sinal:FIGHT` 5 |
| 2 | ponte_brasas (Avenida de Neon) | Escoltar o bonde · Túnel de manutenção (Prova do Circuito) · [E1] Feira da Caravana | 3 Drones → 3 Eco-Lobos | `ponte_brasas:bonde:FIGHT` 5, `…:bonde:BONUS` 10 |
| 3 | oficina_maia | Descansar · Calibrar a Ponte · Mercado Cinza | — | — |
| 4 | ruinas_sentinela (Torre de Transmissão) | Enfrentar o Executor Cromo · Sintonizar as antenas (Prova; só com Provas) | Executor + Drone → Sentinela Ancestral + Eco-Lobo | `ruinas_sentinela:executor:FIGHT` 10 |
| 5 | sino (Coração da Rede) | Enfrentar a Aurora Perpétua | Aurora → Kael (escala do nível 5: 640 de Vida, Fase 2 em 320) | `sino:aurora:FIGHT` 25, `sino:final_aurora:ENDING` 5 |

Mais 5 chaves de eco e 5 marcas de visita, todas `SCENE` com valor 0. r(Presente) continua P = 90, C = 260, r = 0,346; o teste agora fixa os dois números.

## 4. Ecos

| Eco | Condição | Efeito | Antes de confirmar | Chave de códex |
|---|---|---|---|---|
| E1 | caravana SALVA | Ato 2 ganha "Visitar a Feira da Caravana": cura parcial e loja, sem luta | Voltéria: "Eco da Crônica: a caravana que vocês escoltaram virou a Feira da Caravana, sob o viaduto". Presente: "Isto muda Voltéria: a caravana vira a Feira da Caravana, com loja aberta sob o viaduto da Avenida de Neon." | `ponte_brasas:mercado_suspenso:SCENE` |
| E2 | caravana PERDIDA | Cena: o bonde segue vazio | "Isto muda Voltéria: o bonde da Avenida de Neon segue vazio." | `ponte_brasas:bonde_vazio:SCENE` |
| E3 | vila PROTEGIDA | Cena: praça com a estátua da dupla | "Isto muda Voltéria: o Distrito Velho ganha uma praça com a estátua da dupla." | `vila:praca_estatua:SCENE` |
| E4 | vila RASTROS | Ato 1 ganha "Pegar a rota de manutenção", sem luta e sem prêmio | Voltéria: "Eco da Crônica: os rastros que vocês seguiram abriram uma rota de manutenção · Sem luta e sem prêmio." | `vila:rota_manutencao:SCENE` |
| E5 | sentinela VENCIDA | Cena: marcas da luta contra a Sentinela na base da torre (o texto não diz que a dupla venceu) | "Isto muda Voltéria: a base da Torre de Transmissão guarda as marcas da luta contra a Sentinela." | `ruinas_sentinela:marcas_sentinela:SCENE` |

"Isto muda Voltéria" só aparece para quem liberou Voltéria. A jornada remota não vê eco nenhum.

## 5. Sobrecarga

Os números ficam em `OverloadCatalogue` (`content/EraCatalogue.kt`):

| Parâmetro | Valor |
|---|---|
| Limiar | 3 |
| Bônus de Ataque | +25% |
| Guarda recebida | g − ⌊g/3⌋ |
| Subida da Rede | 1 por turno (2 na Fase 2 da Aurora) |
| Guarda extra do Segurança Cromado | +5 na intenção de Sobrecarga |

**Ritmo:** num turno comum, `Rede = min(3, Rede + s)`; num turno de Sobrecarga, `Rede = s − 1`. A ordem no passo 7 é Rede → Carga → revelação.

**Sequências testadas:**
- ritmo normal: Rede no início dos turnos 0, 1, 2, 3, 0, 1, 2, 3, 0, 1, 2, 3, com Sobrecarga nos turnos 4, 8 e 12;
- Fase 2 da Aurora: Rede 0, 2, 3, 1, 3, 1…, com Sobrecarga nos turnos 3, 5, 7 e 9.

**Turno real, tirado de `OverloadRulesTest`** (nível 1, dois Eco-Lobos, turno 4, Rede 3):
- Corte Solar Bronze de Rhen: base 10, +25%, dano bruto 12 (seria 10 sem Sobrecarga).
- A segunda carta de Ataque de Rhen no mesmo turno não recebe o bônus.
- Guarda recebida:

| Fonte | Normal | Em Sobrecarga |
|---|---|---|
| Investida Rubra Prata | 8 | 6 |
| Bigorna Firme Bronze | 4 | 3 |
| Ponte Protetora | 4 | 3 |
| Supremo, por herói | 15 | 10 |
| Escudo do Alvorecer (sem evento) | 8 | 6 |

Prévia, bot e resolução usam a mesma conta.

## 6. Comandos e aparelho

Bateria completa do README com `--rerun-tasks`, ao fim de cada passo:

| Momento | core | server | app | Lint | Tempo |
|---|---|---|---|---|---|
| Entrada | 384 (3 ign.) | 50 | 259 | 0 erros, 8 avisos | 6m34s |
| Passo 0 | 384 | 50 | 263 | 0 / 8 | 6m47s |
| Passo 1 | 401 | 50 | 263 | 0 / 8 | 6m46s |
| Passo 2 | 419 (4 ign.) | 50 | 268 | 0 / 8 | 8m20s |
| Passo 3 | 436 (4 ign.) | 50 | 277 | 0 / 8 | 4m56s |
| Passo 4 | 436 | 50 | 294 | 0 / 8 | 4m39s |
| **Final (correções)** | **439 (4 ign.)** | **50** | **297** | **0 / 8** | **4m48s** |

- Falhas: 0 em todas as rodadas. O 4º ignorado é `budgetOfVolteriaFitsTheBand`, que espera `C(volteria)` da Etapa 5.
- `compileDebugAndroidTestKotlin` e `assembleDebug` passaram.
- APK `android/app/build/outputs/apk/debug/app-debug.apk`, 53.159.092 bytes, versionCode 39, versionName `0.6.0-dev.4`.
- Os 11 goldens antigos têm o mesmo SHA-256 do backup de entrada; o orquestrador conferiu no fim. O golden de Voltéria (`dcfa018e…`) tem 600 jornadas, todas COMPLETED.

**Aparelho: não houve teste em aparelho.** O AVD `ressonancia_api35` (360×640 dp) travou em "Windows Hypervisor Platform accelerator is operational", com o qemu parado em cerca de 1,3 s de CPU por 10 minutos e o adb `offline`. Foi a terceira vez, depois de duas em 02/11. Nenhuma classe instrumentada rodou e nada foi visto em tela. Ver o recurso do Windows exige elevação. Sugestão: reiniciar a máquina e conferir a "Plataforma do Hipervisor do Windows", ou plugar um telefone com depuração USB.

## 7. Pedidos de arte (guia do Google Flow)

Todos usam o bloco `[EV]`: o bloco de estilo com a paleta de Voltéria (índigo `#1B1F3B`, ciano `#3FD6E0`, magenta `#D9479A`, cromo `#9AA6B2`, asfalto molhado; brasa `#F28A38` e dourado `#FFD879` como únicas luzes quentes) e letreiros como formas luminosas sem texto. O `[ANC:local]` se repete igual em todas as eras.

**Fundos:** 9:16, 1080×1920 JPG, chão a cerca de 58% da altura, vazio, sem texto. Hoje o jogo desenha cada um em Compose.

| Ato | Arquivo | `[ANC:local]` | Cena |
|---|---|---|---|
| 1 | `bg_volteria_estacao.jpg` | a praça redonda com o poço de pedra no centro | estação de trem magnético do Distrito Velho sob chuva, catracas, trilhos sumindo ao fundo, reflexos de neon |
| 2 | `bg_volteria_avenida_neon.jpg` | o arco e o leito seco do rio | viaduto do trem em arco sobre o leito seco, prédios com letreiros luminosos, bonde de carga, boca de túnel com fios soltos |
| 3 | `bg_volteria_oficina_maia.jpg` | a bancada sob o toldo remendado | oficina num pátio, cordão de lâmpadas, cabos e peças de drone, luz calma |
| 4 | `bg_volteria_torre_transmissao.jpg` | a silhueta da escadaria | torre treliçada no alto de uma escadaria em espiral, três anéis de antena desalinhados, base rachada com gelo antigo |
| 5 | `bg_volteria_coracao_rede.jpg` | o anel | câmara central da Rede, grande anel de luz em volta de uma Lasca-bateria, cabos convergindo, centro amplo para a chefe |

**Inimigos:** 1024×1536 PNG, fundo chapado `#00FF00` (ou `#FF00FF` se o ciano puxar para o verde), corpo inteiro em três quartos, pose neutra, sem texto. Cada um mantém a silhueta do perfil:
- `sprite_drone_varredura.png`: silhueta de caça do Eco-Lobo, carcaça cromo, sensor ciano.
- `sprite_seguranca_cromado.png`: silhueta da Sentinela de Lasca, elmo com antenas, bastão de choque, escudo cromado.
- `sprite_executor_cromo.png`: o mesmo, cerca de 15% maior, com Lasca magenta no peito.
- `sprite_aurora_perpetua.png`: coroa de anéis de luz em volta de uma Lasca enorme, rosto sereno de painéis, escala de chefe do Kael. Também as poses `_preparo`, `_golpe`, `_fase2` e `_fase2_preparo`.

**Rede e Sobrecarga:** sem imagem. O medidor, o raio e o selo são desenhados pelo app.

## 8. O que não foi feito ou não foi verificado

- **Aparelho:** nenhum teste. A leitura a 360 dp, com fonte ampliada e com TalkBack, foi conferida só em teste unitário e no instrumentado compilado.
- **Design (decisão do autor, D6 no roadmap):** em Voltéria nenhuma luta rende nada no piloto. Nível e bênção vêm por ato, haja luta ou não, então os caminhos sem luta (Rota de manutenção, Feira da Caravana) sempre compensam mais. O bot venceu as 600 jornadas do golden. Em 03/11/2026 o autor decidiu deixar para a Etapa 5.
- **Partículas:** as faíscas de impacto e as do anel de Carga da Aurora mantêm as cores do perfil.
- **Códex do Presente:** continua lendo "visto" pelas chaves pagas. A Ponte das Brasas feita pelo Pântano só fica "vista" depois do final.
- **Downgrade:** quem voltar a um APK anterior perde o `codexSeen` na próxima gravação, porque o JSON antigo ignora a chave.
- **Fora do escopo, como manda o contrato:** cartas de Voltéria e Alvorada Dupla (Etapa 5), loja e direitos (Etapa 6), Narrador e as variantes da Rede em uso (Etapa 7), Fuligem e Eco Holográfico (T), Passado e Fenda entre eras (0.7), Voltéria no remoto.

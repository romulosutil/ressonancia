# Trilha A (frontend): interface de L1-2 e L1-6

20/12/2026. Base `9657b15`, sem commit. Esta entrega faz a interface sobre o motor da trilha B (`B-backend-L1-2-L1-6-core.md`). Não altera `android/core`, `android/server` nem `RessonanciaViewModel.kt`.

## 1. O que mudou na tela

### L1-2 "O plano no campo" (UX-1 ≡ MOB-3 + DS-1)

- **Fantasma nas barras do inimigo** (tag `enemy-projected:<id>`). Mostra o trecho de Vida e de Guarda que o seu plano tira, de `hpAfter`/`guardAfter` até o valor atual. Esse trecho fica em marfim (`PlanGhostColor`, #F4E7C9). A primeira versão lavava o trecho com o fundo do palco; no S25 Ultra isso parecia Vida já perdida e foi trocado na verificação A3. É desenhado com `drawRect`, sem segunda barra e sem geometria de selo.
  - Inimigos comuns: barra de 5 dp do `EnemyBattleLabel`.
  - Chefe: linha de Vida do `BossBar`, via `planGhostModifier`, no palco e no cabeçalho.
  - O fantasma só existe quando o plano muda aquele inimigo.
- **Linha "Seu plano: …"** (tag `enemy-plan-line:<id>`), logo abaixo da intenção:
  - dano: `Seu plano: −8 · −3 Guarda`;
  - inimigo que cai: `Seu plano: Cai antes de agir · evita 12`;
  - intenção cancelada: `Seu plano: Intenção cancelada · evita 6`.

  O rótulo "Seu plano" aparece sempre, porque o parceiro pode mudar o resultado. Sem dano evitado, o "evita" some.
- **Intenção riscada** (`EnemyIntentionLine(struckThrough = true)`, com a cor apagada) quando `fallsBeforeActing` ou `intentionCancelledByPlan`.
- **Ameaça anunciada na ficha de cada herói** (tag `hero-threat:RHEN|ILSA`), numa linha própria abaixo de Guarda/Supremo/"Alvo":
  - texto `24 anunciado` (o número de inimigos, "de 2 inimigos", vai só para o TalkBack: no S25 Ultra a 360 dp "24 anunciado · 2 inimigos" encolhia até ficar ilegível; correção A-4 da revisão R2);
  - quando o seu plano muda a ameaça, `24→12 anunciado`;
  - fonte: `PlanOutcomeRules.announcedThreatOn` antes do plano e `planOutcome.threatAfterPlan` depois. A palavra "anunciado" é obrigatória pela DS-1 (não inclui Guarda nem mitigação).
- Fora do escopo, como pedido: a Vida projetada do herói e o plano do parceiro. `planOutcome` recebe só o plano de quem planeja.

### L1-6 "Prenúncio do ciclo" (CG-3)

- **Linha "Depois: …"** (tag `enemy-forecast:<id>`) na placa da intenção, nos inimigos comuns e no chefe.
  - Certo: `Depois: Uivo`.
  - Com contagem de golpe carregado ≥ 2: `Depois: Mordida · golpe carregado em 3 turnos`.
  - Golpe carregado já no próximo turno: o nome vem em destaque (`accent`).
- **Incerto nunca aparece como certo.** Com `isCertain == false`, a linha fica em itálico e termina com a condição:
  - `CALLER_FALLS`: "se Lobo Alfa seguir de pé", com o nome exibido do Alfa;
  - `CHARGE_CUT`: "se a Carga não for cortada";
  - `CONTROL`: "se não for congelado nem atordoado".
- Quando o seu plano já cancela a intenção e o motor tem a alternativa `CONTROL`, a linha mostra essa alternativa com "· com seu plano". Isso evita dizer "se não for congelado" sobre um inimigo que você está congelando.
- Inimigo que o seu plano derruba antes de agir fica sem prenúncio.
- Kael fica de fora: `EnemyForecast` já o exclui.

### Regras gerais

- **Só no planejamento.** Nada aparece na reprodução, no quadro animado, fora de `PLANNING` ou na comemoração.
- **Modo remoto.** Tudo fica oculto: o servidor ainda não envia `planOutcome`/`forecast`, e a tela não faz cálculo local por cima de dados remotos.
- **TalkBack.** Cada linha tem `clearAndSetSemantics` com a frase completa e `text` igual ao visível. Exemplos:
  - "Seu plano: tira 8 de Vida, de 20 para 12, cai antes de agir, evita 12 de dano anunciado";
  - "Próxima intenção prevista: Resposta ao Chamado, golpe carregado. Só se Lobo Alfa seguir de pé";
  - "Golpes anunciados contra Rhen: 24, de 2 inimigos. Com seu plano: 12".

  O fantasma não repete a frase: o rótulo do inimigo é clicável e funde as descrições, e a frase seria lida duas vezes.
- **Memória.**
  - `planOutcome` usa a mesma chave de `preview`: `remember(combat, currentPlan)`.
  - `EnemyForecast.forecast` é guardado só pelo estado do turno: `remember(combat)`.
  - A formatação é refeita só quando o plano muda.

## 2. Arquivos

| Arquivo | Mudança |
|---|---|
| `app/.../ui/PlanFieldPresentation.kt` (novo) | Formatação pura: `enemyPlanFieldPt(s)`, `heroThreatPt(s)`, `forecastLinePt`, `forecastLinesPt` |
| `app/.../ui/BattleHud.kt` | `EnemyIntentionLine(struckThrough)`, `EnemyPlanLine`, `EnemyForecastLine`, `HeroThreatLabel` |
| `app/.../ui/BattlefieldStage.kt` | Parâmetros `enemyPlanFields`, `forecastLines` e `heroThreats`; fantasma, linhas e ameaça; `planningOnly` |
| `app/.../ui/EnemyStaging.kt` | `BossBar`/`BossBarSlot(plan, forecast)`, `planGhostModifier` |
| `app/.../ui/CombatScreen.kt` | Cálculo memorizado de `planOutcome`, ameaças e prenúncio; repasse ao palco e ao chefe no cabeçalho |
| `guia_de_textos_do_jogo.md` | Linha 68: "Passar turno" → "Passar a vez" (só esse ponto) |
| `app/src/test/.../PlanFieldPresentationTest.kt` (novo) | 7 testes JVM |
| `app/src/androidTest/.../PlanFieldUiTest.kt` (novo) | 4 testes instrumentados (só compilados) |

## 3. Testes e verificação

- `PlanFieldPresentationTest`: 7/7 em JVM. Inclui um plano real do Rhen contra 3 Eco-Lobos:
  - a linha é igual a `planOutcome` (cai antes de agir, evita N);
  - a ameaça mostra o `total` do motor com "anunciado";
  - toda linha do prenúncio começa por `Depois: ${next.titlePt}`, e toda linha incerta contém " · se ".
- `PlanFieldUiTest`, em 360 dp, **só compilado**:
  - dois lobos da vila: fantasma, linha, ameaça e prenúncio iguais ao motor, e a luta não muda;
  - três inimigos a 1,0× e a 1,5×: rótulos sem sobreposição e dentro da tela, lobo que cai sem prenúncio;
  - Kael a 1,5×: sem `enemy-forecast`.
- Bateria final (ver §5): `:app:testDebugUnitTest`, `:app:lintDebug` e `:app:assembleDebugAndroidTest`.
- `VfxStyleGuardrailTest` verde (4/4).

## 4. O que não foi verificado

- **Nenhum teste rodou em aparelho ou emulador.** Nenhuma captura foi gerada nem inspecionada. O excesso visual com 3 inimigos a 1,5× (linha do plano mais linha do prenúncio em cada rótulo) só foi verificado por asserção de limites no teste compilado, não visualmente.
- Os testes instrumentados antigos que medem a altura do rótulo do inimigo ou do cabeçalho do chefe (por exemplo `ApprovedCombatLayoutTest`) não foram executados. A linha "Depois: …" agora aparece em todo turno de planejamento, então algum limite de altura pode ser excedido.
- Modo remoto oculto foi verificado só por leitura de código (`remote == null`). Não há teste de sala remota.

## 5. Resultado da bateria

A bateria rodou às 11:18 no código final, com a trava do Gradle. `BUILD SUCCESSFUL`, saída 0.

- **`:app:testDebugUnitTest`:** 71 suítes, 470 testes, 0 falhas, 0 erros, 0 ignorados. Antes desta entrega eram 463; a diferença são os 7 de `PlanFieldPresentationTest`.
- **`:app:lintDebug`:** 0 erros e 37 avisos, nenhum nos arquivos desta entrega.
  - A primeira rodada acusou um aviso meu, `planGhostModifier` (fábrica de `Modifier` que não era extensão).
  - Virou `Modifier.planGhost`, e a bateria foi refeita.
- **`:app:assembleDebugAndroidTest`:** APK de teste gerado às 11:14. Na última rodada a tarefa ficou UP-TO-DATE, porque a mudança no `main` não alterou a entrada do APK de teste.
- **Não houve instalação, execução em aparelho nem jogada.**

## 6. Pendências

1. **Aparelho:** a verificação no S25 Ultra está em `A3-verificacao-aparelho.md` (interrompida quando o aparelho caiu da depuração sem fio).
2. **Remoto:** para mostrar L1-2/L1-6 em sala, o servidor precisa enviar `planOutcome` e `forecast` em `remote.data`. Hoje ficam ocultos.
3. **"+N Guarda" no herói** continua dependendo de dado do motor (pendência da entrega anterior).
4. **Guia de textos:** feito na correção A-3 (§7).

## 7. Correções A-1..A-3 (revisão R2)

Sem aparelho: o S25 Ultra caiu da depuração sem fio. Nada desta seção rodou em aparelho.

- **A-1 · "com seu plano" mantém as outras ressalvas.**
  - Em `forecastLinePt`, quando o seu plano cancela a intenção e o motor tem a alternativa `CONTROL`, a linha usa a leitura `CONTROL` e troca só a condição de controle por "com seu plano". As demais ressalvas continuam: `Depois: Uivo · golpe carregado em 2 turnos · com seu plano e se a Carga não for cortada`. O TalkBack diz "Se seu plano for cumprido e se a Carga não for cortada".
  - O texto de cada ressalva saiu para `conditionPtOf`.
  - Testes JVM:
    - `ownPlanReadingKeepsEveryOtherCaveat`, sintético: `CONTROL`+`CHARGE_CUT` e `CONTROL`+`CALLER_FALLS`.
    - `realJ5SentinelAndPackKeepEveryCaveatWithAndWithoutTheOwnPlan`: varre estados reais da J.5, com Sentinela Ancestral e Executor Cromo (Carga 0–3, 3 sementes) e Lobo Alfa com 2 Eco-Lobos, até 8 turnos. Em cada prenúncio, com e sem "plano cancela", exige todas as ressalvas na linha.
  - **Achado:** a varredura real viu `{[]=39, [CHARGE_CUT]=126, [CONTROL]=60, [CALLER_FALLS]=12}`. `CONTROL` nunca saiu junto de outra ressalva nesses estados, então a combinação só está coberta pelo teste sintético.
- **A-2 · Chip do parceiro fora do nome.**
  - "Vou atacar +1" (`partner-signal-chip`) deixou de flutuar sobre a ficha (`TopStart`, `offset(y = -7.dp)`). Agora é uma linha própria na ficha do parceiro, abaixo da ameaça, só no planejamento.
  - O nome do herói ganhou a tag `combat-hero-name:<HERO>` (`hero-name:` já existe na seleção de herói).
  - `TargetNumberAndSignalsUiTest.localDuoShowsTheFirstPlayersSignalsOnThePassScreenAndByThePortrait` passou a exigir que o chip não cruze o nome de nenhum herói. **Só compilado:** a captura nova do chip ainda não foi feita no aparelho.
- **A-3 · Guia de textos.**
  - Nova tabela "Leitura do plano e prenúncio" em `guia_de_textos_do_jogo.md` (§ Textos da tela e dos estados), com texto visível e leitor de tela de:
    - ◎ −N, ◎ −N · cai, N no fim, X a Y de dano;
    - Seu plano (dano, "Cai antes de agir · evita N", "Intenção cancelada");
    - N anunciado e A→B anunciado;
    - Depois:, golpe carregado em N turnos, as três condições e "com seu plano";
    - Combinar e Combinar · N;
    - os sinais do parceiro e "Pede Elo na ação N".
  - A tabela traz também a regra "anunciado ≠ previsto".
  - As linhas de ações passaram de "restantes" para "disponíveis", e o TalkBack dos pips concorda no singular: `actionBudgetDescriptionPt` dá "1 ação disponível" e "Sem ações disponíveis". Há teste JVM.
- **A-4 (baixa):** a §1 deste relatório foi corrigida ("24 anunciado"; fantasma em marfim).
- **Bateria (15:25, com a trava, `BUILD SUCCESSFUL`):** `:app:testDebugUnitTest` 71 suítes, 475 testes, 0 falhas, 0 erros, 0 ignorados (+5 sobre os 470: 2 de A-1, 1 dos pips e 2 da verificação A3); `:app:lintDebug` 0 erros e 37 avisos, nenhum nos arquivos da trilha A; `:app:assembleDebugAndroidTest` gerou o APK de teste às 15:25, com `compileDebugAndroidTestKotlin` executado. Sem aparelho, sem commit.

# Relatório consolidado — auditoria e melhoria das 9 áreas (27/10/2026)

Base: APK 0.2.4, ruleset 5.0-T.2. Plano, grafo de dependências e papéis: [00-plano-orquestracao.md](00-plano-orquestracao.md).
Backup anterior às mudanças: `.work-backups/backup-orquestrador-0.2.4-20261027/`.

## Como foi executado

| Fase | Operário | Modelo | Skill | Resultado |
|---|---|---|---|---|
| Auditoria | A1 Mecânica, Efeitos, Personagens | Sonnet | card-game, rpg | [18 achados](A1-mecanica-efeitos-personagens.md) |
| Auditoria | A2 Inimigos, Cenários | Sonnet | game-ai, level-design | [20 achados](A2-inimigos-cenarios.md) |
| Auditoria | A3 Movimentos (game feel) | Haiku | game-feel | [15 achados](A3-movimentos-game-feel.md) |
| Auditoria | A4 Usabilidade, Acessibilidade | Sonnet | game-ui-ux | [17 achados](A4-usabilidade-acessibilidade.md) |
| Auditoria | A5 Escalabilidade | Sonnet | save-systems | [15 achados](A5-escalabilidade.md) |
| Implementação | I1 motor e servidor | Sonnet | — | [relatório](I1-relatorio-implementacao.md) |
| Implementação | I2 app (UX, a11y, movimento) | Sonnet | game-ui-ux | [relatório](I2-relatorio-implementacao.md) |
| Revisão | Orquestrador | Opus | — | diffs contra o backup, suítes, emulador |

As auditorias rodaram em paralelo, todas somente leitura. Na implementação, I1 e I2 também rodaram em paralelo, com posse exclusiva de módulos: I1 em `core/` e `server/`, I2 em `app/`.

## O que mudou

**Motor (I1):** comportamento idêntico em T.1/T.2, provado por digest.
- **A2-01, bug:** a Taverna mostrava "35/45 de Vida" no T.2, onde os inimigos têm 55/70. O texto agora vem do catálogo. No T.1 o texto é idêntico byte a byte, e o JSON do `AdventureState` não mudou.
- **A5-07, rede de segurança:** golden de digest comportamental (eventos + Vida + turnos) para duo T.1, duo T.2 e solo-bot T.2, com 200 seeds.
- **A5-01:** 17 seletores `if (RHEN) … else ilsa` viraram `when` exaustivo. Um 3º herói passa a dar erro de compilação em vez de virar Ilsa em silêncio.
- **A1-03:** teste de contrato entre os números dos textos de cartas e Supremos e o catálogo, por ruleset. Achou zero divergências.
- **A1-01, parcial:** `ilsaCalmariaSparks` agora é lido pelo motor, com o mesmo valor (1).
- **A2-03/A2-04:** sonda opt-in de pressão inimiga (`ENEMY_PRESSURE_PROBE=1`), só em teste.

**App (I2 + ajuste do orquestrador):**
- **UX-01:** a tela "Passe o aparelho" rola com fonte grande, e o botão fica fixo. Antes, ele podia sumir em 320 dp com fonte 200% e travar o hot-seat.
- **UX-02:** confirmação antes de "Recomeçar a aventura" sobrescrever o save, no combate e na derrota/vitória do modo local. Cancelar não chama o ViewModel.
- **UX-05/06/07:** os interruptores têm rótulo para o TalkBack, os ✕ ganharam o nome "Fechar" e o aviso de erro é anunciado na hora (liveRegion Assertive), com área de fechar de 48 dp.
- **UX-13, bug:** com "reduzir movimento" ligado e sem voz, a legenda da cena ficava presa na primeira frase. Agora avança sem animar.
- **A3-01, bug:** com dois Eco-Lobos sobrepostos, soltar a carta escolhe o lobo desenhado por cima, e não mais pela ordem interna do mapa.
- **A3-12:** o texto de impacto cresce com a fonte do sistema, limitado à largura da arena.
- **A3-06:** o atlas do Eco-Lobo é decodificado fora da thread principal.
- **UX-04:** passam a ter pelo menos 48 dp: menu, "?", "⋮", Cancelar seleção, Ler, Mover, Desfazer e Desmarcar. Para isso, `GameSurface` ganhou `contentPadding`, e a barra de controles manteve os 56 dp, sem mover a mão.

## Verificação (o que foi realmente executado)

| Verificação | Resultado |
|---|---|
| JVM core | 145 → **156** (155 executados + 1 sonda opt-in ignorada), 0 falhas |
| JVM app | 122 → **125**, 0 falhas |
| JVM servidor | 43 → 43, 0 falhas |
| Digests T.1 (bot, `BOT_DIGEST_SEEDS=200`) e comportamentais T.1/T.2 (200 seeds) | idênticos ao código anterior |
| `assembleDebug` e `assembleDebugAndroidTest` | compilam |
| Emulador API 35, 414 dp, fonte 100%, classe por classe | 24 de 25 classes aprovadas, inclusive as 13 novas de `UsabilityAccessibilityTest` e 10/10 remotas |
| Emulador 320 dp (640×1138 px), fonte 130%, 12 classes sensíveis a layout | 11 classes aprovadas (inclusive as 13 de usabilidade/a11y); remoto 9/10 |

**Remoto em 320 dp/130%:** `realArenaPlansCardByTouchAndPlaysConfirmedDamageAcrossTwoClients` estoura o tempo no clique de voto. Falha igual com o APK 0.2.4 original nessa mesma tela, então não é regressão. A validação 0.2.4 provavelmente usou outra altura de tela.

**Falha anterior a esta rodada (não é regressão):** `DamageAccountingPresentationTest` falha também com o APK 0.2.4 original (`entregas/ressonancia-0.2.4-debug.apk`). O texto "3 em Vida · 2 na Guarda · 5 excesso" existe, mas está cortado no painel de 128 dp. Essa classe não fazia parte da validação 0.2.4. Fica como pendência.

**Ambiente:** a porta 18080 do computador já tinha um servidor 0.2.x anterior rodando, possivelmente o da sala real, e ele não foi tocado. Os testes remotos rodaram contra um servidor 0.2.4 isolado na porta 18181, com dados no scratchpad.

**Não feito:** telefone físico, TalkBack real, partida humana. A versão do app continua 0.2.4 (code 30), e nenhum APK novo foi copiado para `entregas/`.

## Decisões do orquestrador

- **A1-05** (o motor e o servidor aceitam até 6 sinais, contra 2 do GDD) **não foi aplicado**. Um 400 novo quebraria salas e clientes antigos que reenviam planos guardados. Fica para quando o protocolo subir de versão.
- **A1-04** (a Guarda é creditada a quem recebe, não a quem concede) **foi adiado**. Muda o `PlaytestReport`, que entra no digest, e o evento de rede.
- **A3-02** (seguir a escala de animação do Android) **foi pulado**. A preferência está no save serializado.
- **Balanceamento não entrou.** Os candidatos a T.3 estão abaixo, para decisão do autor.

## Candidatos a ruleset 5.0-T.3 (não aplicados)

| Área | Achado | Evidência resumida |
|---|---|---|
| Inimigos | A2-03 lobos em fase idêntica | Sonda: 49% dos turnos da vila sem dano inimigo |
| Inimigos | A2-04 alvo por maior/menor Vida | Sonda: na vila, Ilsa recebe 73% do dano bruto; nos rastros, 100% vai para Rhen |
| Inimigos | A2-05 Kael fraco | Cai em ~6 turnos, nunca chega à Fúria, cancelado em 33% dos turnos |
| Inimigos/Cenários | A2-06/07/08 | Kael quase não cobra cooperação; "Preparar a Ponte" domina "Descansar"; a rota não afeta Kael |
| Mecânica | A1-11 risco decorativo | 0 derrotas em 16.800 lutas T.2 |
| Personagens | A1-10 Rhen sem fonte de Centelha própria | Usa o Supremo em 26,8% das lutas no perfil novato |
| Personagens | A1-07/A1-12 | Elo fraco para Ilsa; Investida Rubra dominada pelo Impacto |
| Mecânica | A1-08/A1-09 | Ponte anula a ação do receptor; teto de Centelhas pune a cooperação |

## Rodada 2 — escalabilidade e desenho do T.3

Backup anterior: `.work-backups/backup-orquestrador-rodada1-20261027/`. Ordem executada: R1 e D1 em paralelo (D1 só lê), depois R2 (mesmos arquivos do R1, mais app e servidor) e por fim T3, que depende de R2 e D1.

| Operário | Modelo | Entrega |
|---|---|---|
| R1 (A5-11) | Sonnet | [Divisão de arquivos](R1-relatorio-refatoracao.md): `TurnPlaybackAndAssistanceRules` em 3, `TelemetryAndReport` em 3 (a sonda de agência foi para os testes), e `executeSingleAction` despacha por verbo. Verificado pelo orquestrador: os conjuntos de linhas antes e depois são idênticos. |
| D1 | Sonnet | [Desenho do T.3](D1-desenho-ruleset-T3.md): métricas-alvo, pacotes mínimo e completo, protocolo de medição |
| R2 (A5-06, A1-02) | Sonnet | [Ruleset explícito](R2-relatorio-ruleset-explicito.md): APIs sobre estado existente exigem `config`; cartas e Supremos versionáveis (`cardOverrides` e `ultimateOverrides`); Supremo da Ilsa e Chamuscar/Estilhaçar vêm do catálogo; versão desconhecida lança exceção em vez de virar T.1; registro `candidateRulesets` |
| T3 | Sonnet | [Candidato medido](../../docs/ruleset-5.0-T.3-candidato.md): harness PT3 restaurado (reproduz o T2-PT3 byte a byte), `5.0-T.3-cand` só como candidato |

**Veredito do T.3-mínimo: não passa** (14 de 29 metas; o mínimo era 21; as guardas G1–G6 passam). Cria risco, mas o concentra nos novatos: nov+nov perde 10,9% na 1ª tentativa, e 22% com 20% de erro. Egoístas e competentes continuam sem derrotas. Efeitos medidos:
- **Levar adiante:** M1a (Eco-Lobo 65), M4 (Ressonância 130–140) e M5 (Resistência até T+3, a mudança de maior efeito).
- **Retirar:** M1b e M6.
- **Ajustar:** M7 e M8.

**Verificação final da rodada 2:**
- JVM com digests de 200 seeds: core **181** (2 ignorados, ambos opt-in), app 125, servidor 43, 0 falhas. Goldens T.1/T.2 idênticos.
- Emulador 414 dp após o R2: 24 de 25 classes aprovadas. A única falha é o `DamageAccountingPresentationTest`, que já falhava antes.

**Correção ao relatório do T3:** os itens E1–E3 (Ímpeto do Rhen, Elo da Ilsa, Investida Rubra) dependiam do A1-02, que o R2 concluiu. Já são implementáveis como `cardOverrides` num candidato.

## Rodada 3 — T.3-cand v2

**Decisão do autor (27/10):** semente variada no "Tentar de novo". Registrada no GDD §10 como **T**, válida só para rulesets com `retryVariesSeed` (hoje, só o candidato). T.1 e T.2 não mudam. Backup anterior: `.work-backups/backup-orquestrador-rodada2-20261027/`.

| Operário | Modelo | Entrega |
|---|---|---|
| V2 | Sonnet | [Implementação](V2-relatorio-implementacao.md) |
| M2 | Sonnet | [Medição](../../docs/ruleset-5.0-T.3-cand2.md); tabelas em `t3v2-resultados/` |

**V2, implementação:**
- `5.0-T.3-cand2` existe só em `candidateRulesets`.
- Mudanças sobre o T.2: M1a, M2, Fúria no T8, Ressonância 130, M5, Carga 2 nos rastros, Descansar com +1 Centelha, cura da Ponte 10.
- R1: seed SplitMix da seed do nó e do número da tentativa.
- E1: Ímpeto a cada 2 turnos (campo de config e 2 campos em `CombatState` com `@EncodeDefault(NEVER)`, escritos só com o Ímpeto ligado).
- E2 e E3: via `cardOverrides`.
- Regra única de promoção do Elo (`EloPromotionRules`), usada por motor, prévia e bot.
- O texto da Resistência vem da config.

**Revisão do orquestrador:**
- Comparei com o backup: os goldens, `app/src` e `server/src` estão byte a byte iguais.
- Os campos do Ímpeto só são escritos com o modo ligado.
- No T.2, a mudança do bot no Elo só altera um desempate entre alvos Bronze, que nunca acontece.
- Suítes: core 202 (2 ignorados, opt-in), app 125, servidor 43, 0 falhas, digests de 200 seeds e `assembleDebug` verdes.

**Veredito do v2: não passa no P6.** São 14 de 29 metas, e as guardas **G3** (mediana de Kael 5) e **G6** (Encontro 3–4 turnos em 63,9%) falham.
- **Melhorias contra o v1:**
  - A1 nov+nov 3,88% (dentro da faixa).
  - A7 arcos sem fim **0** (R1 resolve; sem R1, 3).
  - Com 20% de ruído, nov+nov perde 8,2% (v1: 22,3%).
  - F4 +6,0 (dentro).
  - Dupla local: 183 aventuras derrotadas em 800 (v1 216, T.2 84), 0 violações.
- **Problemas:**
  - Kael ficou **mais curto** (média dos competentes 5,31 turnos), o que quebra G3 e esvazia a Fúria (B2 0,34%).
  - O Ímpeto (E1) faz o ego+ego acertar a Ressonância (26% → 49%) e anula a vantagem de cooperar: C1 −0,26, pior que o T.2.
  - A Investida nova (E3) não tem efeito mensurável.
- **Ablações:**
  - Sem E1: 17 metas, C1 −0,59.
  - Sem E1, E2 e E3: 15 metas e nenhuma guarda violada.
  - Escada: degrau 1 (sem E) com 16 metas; degrau 2 (sem E, Ressonância 140) com 18 metas, mas viola G3.
- **Régua:** seis metas (A2, A4, B2, B3, D3, D4) não se movem com número em nenhum braço medido. Com elas fora de alcance, o teto prático fica perto de 23 de 29.
- **Correção ao doc do v1:** com 600 seeds o T.2 cumpre **7** metas, não 8 (8 é o valor com 150 seeds).

## Rodada 4 — T.3-cand v3 e régua revisada

**Decisões do autor (27/10):**
- v3 = v2 sem Ímpeto e sem a Investida nova, com o Elo +8, Kael +5–8% de Vida e Eco-Lobo 70.
- Retirar da régua as 6 metas que não responderam a número (A2, A4, B2, B3, D3, D4).

**Régua revisada (limiar definido pelo orquestrador):** 23 metas. Passa com **≥17**, a mesma proporção de 21/29, e com G1–G6 válidas.

**Operário V3M** (Sonnet, implementação + medição): [resultado](../../docs/ruleset-5.0-T.3-cand3.md), tabelas em `t3v3-resultados/`.
- O `5.0-T.3-cand3` existe só em `candidateRulesets`, com Kael 570 (Fase 2 em 285) e Eco-Lobo 70.
- No código principal, só `RulesetCatalogue.kt` mudou.

**Revisão do orquestrador:**
- Goldens, `app/src` e `server/src` estão iguais ao backup.
- Recontei a tabela de metas a partir das linhas OK: 18 de 23.
- Suíte core com digests de 200 seeds re-executada: 211 testes, 2 ignorados (opt-in), 0 falhas. O portão do V3M também passou: app 125 e servidor 43, ambos verdes, e a dupla local com 800 seeds teve 0 violações.

**Veredito: o v3 passa na régua revisada**, com 18 de 23 metas e todas as guardas válidas. Na régua antiga seriam 18 de 29, então não passaria.
- **Melhorias contra o v2:**
  - Kael volta à mediana 6.
  - O Encontro fica em 3–4 turnos em 73,3% das lutas.
  - Cooperar volta a valer: C1 −0,51, coop mais rápido em 52%.
  - Fogueira equilibrada: F1 +0,03, com 27% e 30% em cada lado.
  - Arcos sem fim: 0.
- **Margem frágil:** C1 (−0,51) e F4 (+6,3) estão a menos de 0,3 do limite.
- **Ponto fraco, o novato:**
  - nov+nov perde 10,3% das lutas contra Kael na 1ª tentativa (faixa 2–8%), e 21,3% com 20% de erro.
  - Na dupla local, 208 aventuras derrotadas em 800 (T.2: 84). Todas têm um jogador aleatório.
- **Variações medidas:**
  - Eco-Lobo 70 é necessário: com 65, G6 cai para 69,6%.
  - O Elo +8 sustenta a cooperação: sem ele, 15 metas.
  - Kael 567 não muda nada; Kael 583 perde C1.
  - Fúria no T7 piora o novato.
- **Achado de código:** a Fase 2 de Kael usa `maxHp/2` (`EnemyCombatState.isPhase2`), e `kaelPhase2ThresholdHp` só alimenta texto e evento. Hoje os dois coincidem em todos os rulesets, e há teste que trava essa concordância. Unificar fica como refatoração futura.

**Confirmação com 1.200 seeds (orquestrador):** **17 de 23**, exatamente o limiar. As guardas continuam válidas.
- **F4 sai da faixa:** +5,92, contra mínimo de 6.
- **C1 fica dentro só pela média:** −0,503 ±0,026, e o intervalo cruza −0,50.
- **Estável:** A1 9,7%, G3 mediana 6, G6 73,5%, F1 +0,04.
- **Leitura:** os 18 de 23 não se mantêm. O v3 empata com o limiar em vez de passar com folga. Detalhes em [doc do v3 §13](../../docs/ruleset-5.0-T.3-cand3.md).

## Rodada 5 — T.3-cand v4

**Decisão do autor (27/10):** v4 = v3 com Carga 3 nos rastros e Ressonância 140. Os dois braços isolam cada mudança, e tudo foi medido com 1.200 seeds na régua revisada.

**Operário V4M** (Sonnet): [resultado](../../docs/ruleset-5.0-T.3-cand4.md), tabelas em `t3v4-resultados/`.
- O `5.0-T.3-cand4` existe só em `candidateRulesets`. No código principal, só `RulesetCatalogue.kt` mudou.
- A Carga 3 não ultrapassa o teto (`coerceIn(0,3)`), mas faz o **Juízo de Kael ser anunciado e executado já no T1** nos rastros, sem turno de aviso. No v3, isso acontecia no T2.

**Revisão do orquestrador:**
- Goldens, `app/src` e `server/src` estão iguais ao backup.
- Recontei a coluna do T3V4: 18 de 23 metas.
- Suíte core re-executada com os digests de 200 seeds: 219 testes, 2 ignorados (opt-in), 0 falhas.
- Portão do V4M: servidor 43 e app 125, verdes; dupla local com 800 seeds, 0 violações.

| Braço (1.200 seeds) | Metas/23 | Guardas | C1 (seeds 601–1.200) | F4 (seeds 601–1.200) | A1 nov+nov |
|---|---|---|---|---|---|
| T3V3 | 17 | ok | −0,503 (−0,498 ✗) | +5,92 ✗ (+5,52 ✗) | 9,7% |
| **T3V4** | **18** | ok | **−0,557** ±0,027 (−0,540) | **+13,4** [12,2; 14,6] (+13,6) | **13,5%** |
| V4-onlyC3 | 17 | ok | −0,484 ✗ | +13,3 | 13,5% |
| V4-onlyR140 | 17 | ok | −0,575 | +5,9 ✗ | 9,7% |

- **Leitura:**
  - O v4 dá folga real a C1 e a F4, que ficam dentro da faixa também nas seeds 601–1.200.
  - A Ressonância 140 é "grátis": não muda nada no novato.
  - A Carga 3 compra F4, mas cobra do novato. A1 sobe para 13,5%. Com 20% de erro o nov+nov perde 22,2% e fica Caído em 31%. Na dupla local, 220 de 800 aventuras derrotadas (v3 208, T.2 84).
  - Aparece a primeira derrota de dupla competente em todo o T.3: 1 em 24.000, ainda dentro de G1.
- **(H)** Um Juízo no T1 sem aviso pode parecer injusto para pessoas, e isso nenhum perfil simulado mede.

## Rodada 6 — APK 0.2.5 para testar o T3V4 com pessoas

**Decisão do autor (27/10):** o T3V4 passa a ser o candidato principal. O caminho para testá-lo com pessoas não pode mudar o padrão T.2.

| Operário | Modelo | Entrega |
|---|---|---|
| P1 | Sonnet | [Regras de teste no app](P1-relatorio-regras-de-teste.md) |
| P2 | Sonnet | [Protocolo do teste com pessoas](../../docs/playtest-humano-T3V4.md) |

P1 e P2 rodaram em paralelo, sem arquivos em comum.

**P1 — regras de teste no app:**
- Novo `RulesetCatalogue.localPlaytestRulesets`, que contém só o cand4, e `isLocallyPlayable`. `isSupported` e `defaultRuleset` não mudaram.
- Interruptor desligado por padrão na Nova aventura (solo e dupla), com etiqueta permanente na partida.
- O save do candidato retoma como candidato, e "Recomeçar" mantém as regras da aventura.
- O servidor não mudou, e o remoto continua em T.2.
- Versão 0.2.5 (code 31).

**P2:** protocolo da sessão com 2–4 duplas, com observação, questionário e critérios de leitura. Os pontos "[confirmar]" foram resolvidos pelo orquestrador no código e no emulador.

**Revisão e verificação do orquestrador:**
- Diff do app, servidor e goldens conferido contra o backup.
- Portão: core 223 (2 ignorados), app 135, servidor 43, 0 falhas, com os digests de 200 seeds.
- Emulador, 414 dp: 24 de 25 classes com o 0.2.5 confirmado. Só falha o `DamageAccounting`, que já falhava antes.
- A primeira regressão foi descartada: o emulador quebrou e voltou ao 0.2.4.
- Entregues o APK, o SHA-256, o [registro de validação 0.2.5](../../entregas/VALIDACAO-APK-0.2.5.md), o README e o LEIA-ME.

**Não feito:**
- Partida em telefone ou com pessoas.
- Aventura completa com o candidato no emulador.
- Classe remota reexecutada (o código remoto está igual ao do 0.2.4).
- Teste em 320 dp com fonte 130%.

## Próxima rodada recomendada (rodada 6)

1. **Sessão com pessoas** seguindo o protocolo: 2–4 duplas, metade pelos rastros. Antes disso, uma aventura completa com o candidato num telefone ou no emulador, para ver o Juízo no T1 e a etiqueta em tela estreita.
2. **Ler os resultados** pelos critérios do protocolo §8. Se o Juízo no T1 for lido como injusto, testar o `V4-onlyR140` **(H)**.
3. **Cenários:** A2-09, A2-10, A2-14. **UI:** UX-03, UX-08, A3-03 e o `DamageAccountingPresentationTest`.

## Próxima rodada recomendada (rodada 5, histórico)

1. **Escolha do autor entre:**
   - T3V4 (18/23, folga em C1 e F4, novato mais punido, Juízo no T1);
   - V4-onlyR140 (17/23, novato como no v3, F4 fora).
2. **Partida com pessoas:** 2–4 duplas reais, comparando o Juízo no T1 dos rastros entre os dois. Exige uma forma de expor o candidato no APK de teste sem mudar o padrão T.2.
3. **Cenários:** A2-09, A2-10, A2-14.
4. **UI:** UX-03, UX-08, A3-03 e o `DamageAccountingPresentationTest`.

## Próxima rodada recomendada (rodada 4, histórico)

1. **Antes de promover o v3:** decidir se 17 de 23 sem margem basta. Senão, fazer um v4 que dê folga em F4 (por exemplo, Carga 3 nos rastros) e em C1 (Ressonância 140 deu −0,61 sem mudar a contagem), medido com 1.200 seeds **(H)**. Decidir também se a perda de 10% do novato+novato é aceitável.
2. **Partida com pessoas:** 2–4 duplas reais, focando o novato, num APK que ofereça o candidato. Isso exige decidir como expor um ruleset candidato no app; hoje ele é recusado.
3. **Cenários:** A2-09, A2-10, A2-14.
4. **UI:** UX-03, UX-08, A3-03 e o corte do `DamageAccountingPresentationTest`.

## Próxima rodada recomendada (rodada 3, histórico)

1. **T.3-cand v3**, a partir do degrau 1 (v2 sem E1/E3):
   - Manter o Elo +8.
   - Retirar o Ímpeto ou refazê-lo sem adiantar o Supremo.
   - Abandonar ou reescrever a Investida.
   - Kael com +5–8% de Vida para voltar à mediana 6 **(H)**.
   - Encontro compensado (Eco-Lobo 70) **(H)**.
   - Antes de medir, decidir se as 6 metas que não respondem a número saem da régua ou viram metas do T.3-completo.
2. **Cenários:** A2-09, A2-10, A2-14.
3. **UI:** UX-03, UX-08, A3-03 e o corte do `DamageAccountingPresentationTest`.

## Próxima rodada recomendada (rodada 1, histórico)

1. **Escalabilidade:** A5-11 (dividir `TurnPlaybackAndAssistanceRules` e `TelemetryAndReport` sem mudar comportamento), A5-06 (tirar `defaultRuleset` como padrão), A1-02 (cartas por ruleset). Tudo isso prepara o T.3.
2. **Inimigos/Personagens:** desenhar o T.3 com a sonda de pressão e o harness de 100 mil aventuras.
3. **Cenários:** A2-09 (texto do encontro no turno 1), A2-10 (marcador de ameaça), A2-14 (voto divergente no Encerramento).
4. **UI:** UX-03 (um nó por carta com estado), UX-08 (harness de fonte 1,3/1,6/2,0), A3-03 (recomposição por quadro) e o corte do `DamageAccountingPresentationTest`.

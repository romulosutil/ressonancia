# Etapa 1 da 0.8.0: Teo, o terceiro herói (kit base + pacote Ninja + Pontes com Rhen e Ilsa)

Você vai trabalhar no repositório `C:\Users\sutil\dev\Pessoal\rpg-coop` (jogo de cartas cooperativo, Android, Kotlin e Compose). O motor puro fica em `android/core` (sem Android); o app, em `android/app`; o servidor, em `android/server`. Responda e comente em português; identificadores de código em inglês, como o código atual.

> **Quando começar.** Só depois da [Etapa 1 da 0.7.0](../prompts-0.7.0/etapa-1-tecnicas-rhen-ilsa.md). Ela traz o ruleset `5.0-J.4`, a Inspiração por herói, a OP-2 (golpes múltiplos) e as técnicas de Rhen e Ilsa. Esta etapa põe o **Teo** no J.4 e faz do herói um **assento** (S-1). Isso é o primeiro bump de schema do save com migração, já previsto para a 0.8 no `docs/ROADMAP.md`. O J.2 continua o padrão do app (CE-1).

## Decisões do autor (04/11/2026, D)

| Id | Decisão |
|---|---|
| CE-3 | O terceiro herói é o **Teo "Estalo" Varga**, o mensageiro de parkour de Voltéria (cartas-mundos §3.2). |
| E4 | Ele vem com **2 pacotes**: Velocidade (o kit base, que vem com o personagem) e Ninja (técnicas). |
| E5 | **Todo herói novo comba com Rhen ou com Ilsa.** A dupla é sempre de 2 heróis; o Teo entra no lugar de um dos dois. |
| D-T1 | O herói é sempre o mesmo visual; a inspiração das técnicas é interna. |
| CE-9 | O pacote Ninja substitui as alternativas neon antigas do Teo (Combo Suspenso, Seguimento Relâmpago e Duplo de Neon saem do plano). |
| CE-10 | Ilsa + Teo ganham a Ponte própria **Trilho de Cristal**. |
| CE-12 | Provocar vale para qualquer herói; com dois Provocando no mesmo turno, **vale o último**. |
| Lore | "A Lasca só leva dois de cada vez": quem fica fora segue como personagem de cena, sem efeito de regra (cartas-base-e-estilos §10). |
| Aprovação | **04/11/2026: o autor aprovou o set, as regras e este contrato.** Ele começa depois da Etapa 1 da 0.7.0. |
| Regras e números | Delegados ao Claude. A fonte única é `docs/cartas-base-e-estilos.md` §12 (tabela do Teo) e §9 (Contratempo, Supremo, Trilho de Cristal). |

## Objetivo

1. **S-1:** o herói vira dado (`HeroDefinition`: Vida, passiva, Supremo, kit base, cor) e assento. A dupla é um par de heróis distintos, e `partner()` sai da dupla. Mudar o schema do save exige migração: o save antigo abre como Rhen + Ilsa, sem perda.
2. **Teo no J.4:** Vida 70, passiva Contratempo, Supremo Tempestade de Mil Passos, kit base (Mil Estalos, Passo Fantasma, Passo Relâmpago) e pacote Ninja (Revoada Elétrica, Clone de Fumaça, Chuva de Lâminas), com os números da §12.
3. **Duplas no J.4:** Rhen + Ilsa, Rhen + Teo e Ilsa + Teo, no solo com bot e na dupla local.
4. **Pontes da dupla:** `forja_relampago` (Rhen + Teo; cartas-mundos §4.2) e `trilho_de_cristal` (Ilsa + Teo; §9).
5. **Motor:** R4 (Provocar de qualquer herói, com "vale o último"), EXT-6 (dano em todos numa Inspiração) e Contratempo como passiva por dado.
6. **Personagem na loja como dado:** SKU `CHARACTER` (`character:teo`) com o kit base e as duas Pontes, e SKU `THEME_PACK` do Ninja. Em reais, sem valor e sem venda. No teste, o Teo chega pelo interruptor de "Regras de teste".
7. **Medição em simulação** das três duplas e do Teo.
8. **APK** `0.8.0-dev.1`, compilado e não publicado.

## Leia antes de mexer

- `AGENTS.md` e `docs/ROADMAP.md`.
- `docs/cartas-base-e-estilos.md`:
  - §2: a gramática do combo;
  - §9: ficha do Teo, Contratempo, OP-2, Iniciativa, Trilho de Cristal e os achados da revisão;
  - §10: a lore;
  - §12: os números.
- `docs/cartas-mundos-0.6.md`: §3.2 (ficha do Teo), §4.2 (Forja Relâmpago) e §4.4 (S-1).
- O relatório da Etapa 1 da 0.7.0 (`entregas/evidencias-0.7.0/etapa-1-relatorio.md`): o que a OP-2 e a R1 viraram no código.
- `docs/etapa-cartas-0.6-arquitetura.md` §6 (plano da 0.8).

### Pontos de encaixe (confira; as linhas andam)

- `HeroId` só tem RHEN e ILSA (`core/model/IdsAndEnums.kt` ~:6-11).
- A Iniciativa inicial é fixa na Ilsa (`RulesetCatalogue.kt` ~:108) e alterna a cada turno (`GameEngine.kt` ~:1934).
- Provocar só é reconhecido no Rhen (`EnemyRules.kt` ~:532).
- Passivas: Brasa Crescente e Calmaria, hoje por herói, no código.
- `validateBridge` e `bridgePair` da Alvorada Dupla (Etapa 5, B5.8).
- Servidor: `HeroCombatState` está congelado no esquema 0.2.2 do servidor (Etapa 5, B5.6). O remoto continua J.1 e Rhen + Ilsa.

## Regras de ouro desta etapa

1. **Os rulesets antigos e a dupla Rhen + Ilsa não mudam.** Os assentos mantêm as chaves `rhen`/`ilsa` no JSON (B1), então o save da dupla Rhen + Ilsa sai igual. T.1, T.2, J.1 e J.2, e o J.4 com Rhen + Ilsa, terminam com os mesmos goldens da Etapa 1 da 0.7.0, byte a byte.
2. **Migração do save sem perda.** O save de hoje abre depois do bump como Rhen + Ilsa. A coleção, os Diamantes, a Crônica e o Códex ficam intactos. Arquivo mais novo é recusado sem gravar e arquivo ruim cai no `.bak`: mantenha a garantia da Etapa 0 da 0.6.0. Testes com saves reais de cada versão desde a 0.5.1, se existirem em `.work-backups/`.
3. **Sem ramo novo por ID de herói.** No J.4, passiva, Supremo e Provocar do Teo são dados do `HeroDefinition` lidos pelo motor; o código não pergunta "é o Teo?". As bênçãos e passivas que hoje são por ID (`DamageAndEffectsRules.kt` ~:142-166, `EffectInterpreter.kt` ~:67, ~:251, Brasa, Calmaria, Ímpeto) **ficam como estão** no T.1, T.2, J.1 e J.2. No J.4 elas passam a ler o `HeroDefinition`. Uma bênção de herói cujo dono não está na dupla **não é oferecida**.
4. **Estado novo** com `@EncodeDefault(NEVER)`. **Prévia = resolução.** **Números só no catálogo.** **Nada de franquia no app** (regra de ouro 7 da 0.7).
5. **Determinismo:** a Iniciativa e o bot do Teo saem do estado, sem fonte nova de aleatoriedade.

## Decisões B desta etapa (registre no relatório; o autor pode trocar)

| Id | Decisão |
|---|---|
| B1 | **S-1 com assentos.** `HeroId` ganha `TEO`. `HeroDefinition` (Vida, passiva, Supremo, kit base por ruleset, cor da UI e `provokes`) fica no catálogo central. O estado da luta continua com os dois campos de herói e os dois planos (`CombatModels.kt` ~:371-375). Eles passam a ser **assentos**, com `@SerialName("rhen")` e `@SerialName("ilsa")`: o assento A guarda Rhen ou Teo, e o B guarda Ilsa ou Teo. Um campo NEVER `party: Party(a, b)` diz quem está em cada assento; o padrão é Rhen + Ilsa. Assim o JSON de hoje não muda, inclusive o dos estados aninhados (`pendingAnimationResult`, `lastCompletedTurnResult`), e não há migração de luta. `partner(hero)` vem da dupla. **Todo laço sobre `HeroId.entries` passa a percorrer a dupla:**<br>• `validateBridge` (`DeckRules.kt` ~:101, que hoje recusaria a Alvorada);<br>• `validate(selection)` (~:84);<br>• `DeckSelection.default` (~:29);<br>• `initialUnlocked` (`CollectionCatalogue.kt` ~:122);<br>• `ultimatesFor` (`RulesetCatalogue.kt` ~:1536);<br>• `ALL_STANDING_HEROES` (`EffectInterpreter.kt` ~:30);<br>• o `EnemyRules`, que recebe `(rhen, ilsa)`.<br>No T.1, T.2, J.1 e J.2 a dupla é sempre Rhen + Ilsa; o J.4 aceita as três. **Save:** `SaveSnapshot` (v1, `SaveRepository.kt` ~:55) ganha `party` em NEVER, sem subir de versão. A coleção (v2, `CollectionRepository.kt` ~:76, `CollectionMigrations.kt`) sobe para v3 só se precisar guardar o Teo possuído, com migração na cadeia que já existe. |
| B2 | **Iniciativa (B, cartas-mundos §3.2):** abre o herói de menor Vida máxima **base** (a do `HeroDefinition`, não a ganha na jornada). Em empate, vale a ordem do catálogo. Na dupla Rhen + Ilsa dá a Ilsa, como hoje. Em Rhen + Teo abre o Teo; em Ilsa + Teo, a Ilsa. Depois alterna como hoje. |
| B3 | **Contratempo (passiva por dado).** Uma vez por turno, a **primeira carta de Ataque do Teo que acerta um inimigo já atingido pelo parceiro** neste turno recebe +4 fixos, só no alvo principal, dentro do teto de 15. Um Ataque do Teo num alvo ainda não atingido **não** gasta a passiva. Usa o rastreio da Sincronia (`partnerHitsThisTurn`); com o Teo na dupla, `syncTracking` liga. Dano de Inspiração (Passo Relâmpago, Chuva de Lâminas) não gasta a passiva. |
| B4 | **Supremo, Tempestade de Mil Passos:** remove a Guarda do alvo principal e desfere 8 golpes de 7 pela OP-2, com transbordo. Ressonância Dupla igual aos outros Supremos. |
| B5 | **R4, Provocar de qualquer herói.** O Provocar sai de `EnemyRules.kt` ~:532 (só Rhen) e vira "o herói com Provocar ativo". Hoje o `hasProvoke` só acumula (`EffectInterpreter.kt` ~:352). Entra um campo NEVER `lastProvoker: HeroId?`, zerado no início do turno e gravado a cada Postura com Provocar resolvida: **vale o último**. Se o último estiver Caído, vale o outro que Provocou; se ninguém de pé Provoca, a mira é a normal. No J.2, só o Rhen tem Provocar e o comportamento é idêntico (golden). |
| B6 | **EXT-6:** dano em todos os inimigos numa Inspiração (Chuva de Lâminas), aceito só no J.4. Cada inimigo atingido conta como acerto para a Sincronia e o Contratempo do parceiro. |
| B7 | **As 6 cartas do Teo e as 2 Pontes** com os números da §12 e da §9. As Pontes têm `bridgePair` exato: `forja_relampago` = (RHEN, TEO) e `trilho_de_cristal` = (ILSA, TEO), mesmo ID nos dois decks, enviáveis. O Trilho de Cristal usa a OP-2 na Prata e no Ouro. Teste de dominância: nenhuma carta do Ninja dominada pela base do Teo que ela substitui. |
| B8 | **Bot por papel.** O bot por utilidade lê as ops. A coordenação ganha o papel do herói (finalizador, linha de frente, preparador) a partir do `HeroDefinition`. Com o Teo, o bot prefere jogar a Rajada depois do acerto do parceiro (Contratempo). Os goldens de bot do J.4 Rhen + Ilsa não mudam. |
| B9 | **Telas.** Na escolha de herói do J.4 entra a terceira carta de herói (Teo), com cor e retrato provisório. Antes da jornada, escolhe-se a dupla, de 2 dos 3. Ao trocar de dupla no meio da história, mostra-se o texto de cena "A Lasca só leva dois de cada vez", sem efeito de regra. Na dupla local, cada pessoa escolhe o seu herói. O verso público da carta do Teo tem a cor dele (cartas-mundos §5). |
| B10 | **Loja como dado.** Entra `character:teo` (`SkuKind.CHARACTER`), que concede o Teo jogável, o kit Velocidade e as duas Pontes. Entra também `pack:tecnicas:teo_ninja` (`THEME_PACK`). Os dois em `RealMoney` sem valor, com `onSale = false`. As cartas do Ninja avulsas custam 40 ◆, só para quem tem o Teo (cartas-mundos §6), e ficam fora da loja até a paridade. No teste, o interruptor "Liberar todas as técnicas (só teste)" também libera o Teo como empréstimo de teste (`TEST_LOAN`), que nunca vira posse. |
| B11 | **Arte provisória e folha de modelo.** O Teo ainda não tem folha aprovada: retrato e cartas provisórios (silhueta com a cor dele) até o autor aprovar a folha no painel (cartas-base-e-estilos §11). |
| B12 | **Servidor e remoto.** O remoto continua J.1 e Rhen + Ilsa, e o protocolo não muda. Uma visão com o Teo, ou com qualquer assento que não seja Rhen + Ilsa, **é recusada** com mensagem clara. Não há fallback do Teo para o Rhen, que transformaria Rhen + Teo em dois Rhens. As cartas novas entram em `ENUM_FALLBACKS` pelo fallback da carta de comparação, só para leitura de visões antigas. |
| B13 | **Versão:** `0.8.0-dev.1`, com versionCode = o atual + 1. Não publicar. |

## Passos (um trabalhador por passo, em sequência; bateria completa do README verde ao fim de cada um)

Use a mesma bateria da Etapa 1 da 0.7.0 e confira os SHA-256 dos goldens contra o backup. Antes do Passo 1, o orquestrador faz backup de `android/*/src`, dos goldens e de saves de exemplo, e cria `.claude/roadmap-hold`.

**Passo 1: S-1 e migração** (B1, B2 e a regra de ouro 2).
- Testes:
  - todos os goldens antigos idênticos;
  - save de cada versão anterior abre como Rhen + Ilsa, com o JSON da luta idêntico (chaves `rhen`/`ilsa`);
  - nenhum laço sobre `HeroId.entries` sobrou (teste que monta uma dupla Ilsa + Teo e valida Ponte, deck e Supremo);
  - arquivo mais novo recusado sem gravar;
  - Iniciativa pela menor Vida nas três duplas.

**Passo 2: Teo no motor** (B3–B7).
- Testes:
  - cada carta e Ponte, por rank, com a §12;
  - Contratempo: a Inspiração não gasta a passiva, o primeiro Ataque após o acerto do parceiro sim, e o teto de 15 vale com Clamor + Contratempo + Passo Ouro;
  - Provocar: só o Rhen, só o Teo, os dois (vale o último) e o último Caído (vale o outro);
  - Chuva abre a Sincronia em todos;
  - Supremo com transbordo;
  - dominância;
  - termos proibidos.

**Passo 3: bot e medição** (B8).
- O bot joga cada carta do Teo em 200 lutas.
- Medição `nov+bot` e `bot+bot`, com ≥ 1.000 pares por luta, nas três duplas do J.4:
  - turnos por luta nas metas;
  - derrota da dupla;
  - Vida perdida por herói;
  - **Ilsa + Teo sem Provocar no kit base**: a Ilsa aguenta?
- Relatório `entregas/evidencias-0.8.0/etapa-1-medicao.md`. Se uma dupla sair das metas, proponha um ajuste B, com motivo, e meça uma vez de novo.

**Passo 4: app** (B9–B11).
- Escolha de herói e de dupla.
- Texto de cena da troca.
- Dupla local com o Teo.
- Coleção com o Teo e as técnicas Ninja.
- Cut-in das técnicas do Teo (R6).
- Testes de ViewModel e um instrumentado compilado: a escolha de dupla a 360 dp.

**Passo 5: versão, APK e aparelho** (B13).
- Como na 0.7.0: uma tentativa de emulador, conferindo o versionName. Se subir, jogue uma luta Ilsa + Teo.
- **Não chame isso de teste em aparelho** se o emulador não subir.
- Escreva o relatório.

## Fora do escopo

- A Maia e as cartas dela; a cura (OP-5) e o Enfraquecer (OP-6).
- Venda real e cobrança (F); a paridade de sidegrade das cartas do Teo (pré-requisito de venda, etapa própria).
- O Teo no remoto e o protocolo 4.
- O amigo nativo da Era do Molde (CE-13) e a cena preparada da troca de dupla além do texto da B9 (CE-14).
- Arte final: o autor, pelo painel.

## Entrega

1. O código e os testes, com a bateria do README verde (`--rerun-tasks`): core, server e app, 0 falhas, lint 0 erros.
2. `entregas/evidencias-0.8.0/etapa-1-relatorio.md`, com:
   - arquivos;
   - decisões B;
   - a tabela das 8 cartas do Teo, com os números implementados;
   - a migração do save, com os casos testados;
   - os SHA-256 dos goldens;
   - a medição das três duplas;
   - comandos e tempos;
   - o que foi ou não verificado em aparelho;
   - o que ficou de fora.
3. `docs/ROADMAP.md`: a linha "0.8.0 · Etapa 1", o resultado, as pendências e a "Última atualização".
4. O mapa Floorplan: `.\scripts\floorplan.ps1 refresh`, `describe` dos arquivos novos ou marcados (em português, para leitor não técnico), `android/floorplan/recent-work.json` e `build`.
5. O README: o changelog do `0.8.0-dev.1`.
6. `docs/cartas-base-e-estilos.md` §12: os números que mudaram na medição, com "ajuste 0.8 Etapa 1".

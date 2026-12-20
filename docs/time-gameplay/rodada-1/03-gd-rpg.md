# Rodada 1 · Game Design RPG (meta-loop) · diagnóstico

20/12/2026. Trabalhador `gd-rpg`, somente leitura. **Leitura de código e de documentos, sem simulação nova nem partida com pessoas.** Os números citados vêm de relatórios de simulação já existentes. Marcas: D, B, T, F (GDD 5.0).

## (a) Diagnóstico: onde a jornada fica vazia

**1. As recompensas de carta não mudam nada no release.** `RessonanciaViewModel.kt:818-828` empresta em memória **todo** o `journeyAbilities` a qualquer jornada local quando `!debugToolsEnabled` ("Em release fica sempre ligado"). Pela definição (`RulesetCatalogue.kt:270-271`), isso soma `collectibleAbilities` e `unsoldAbilities`. Daí quatro consequências, todas lidas no código e nenhuma medida:
- Os `LoanChoice` do pântano, da Sentinela e dos selos (`Journey.kt:315, 368, 392`) e o eco E4 (`Echo.kt:141-150`) abrem a tela de empréstimo. O filtro, porém, ignora o empréstimo de teste (`JourneyDirector.kt:817-824`), então o jogador "ganha" uma carta que já tinha.
- O empréstimo pós-luta de Voltéria (D6) cai na mesma falsa escolha: `JourneyDirector.kt:1126-1133` também não exclui o `extraLoaned`.
- A loja e os Diamantes não dão nada jogável offline. Comprar dá posse de uma carta já disponível.
- Cartas **reprovadas** na paridade, que ficaram em `unsoldAbilities` (Runa da Fissura, Ponte de Geada, as 9 de Voltéria; `RulesetCatalogue.kt:2278-2287`), também entram no baralho de qualquer jornada no release. *Confirmar com um teste JVM do `testLoanedCardsFor` (área de card game).*

**2. O baralho do ato 5 é o baralho do ato 1.** Subir de nível dá só +10/+8 de Vida (`Journey.kt:714-715`, `JourneyDirector.kt:933-944`). Os inimigos sobem junto: a mordida do Eco-Lobo vai de 12 a 24 (`Journey.kt:966-972`). Nível é esteira, não progresso sentido.

**3. Perder não custa nada, então a gestão de Vida entre atos não pesa.** "Repetir com Vida cheia" restaura tudo e não toca nas recompensas (`JourneyDirector.kt:1220-1258`). No `5.0-J.4`, as lutas antes de Kael têm derrota de 0 a 1,1% para `nov+nov`, e a elite chega com 97 a 100% da Vida (`entregas/evidencias-0.7.0/bloco-d-medicao/sidegrade-tecnicas-j4.md:28-44`). Kael é a única parede: 28,5% de derrota para `nov+nov` na 1ª tentativa e 1,3 a 2,2% para novato com bot, que é o solo real. Por isso o −15% do pântano, a cura do acampamento e o desvio pelas ravinas quase não mudam o desfecho. A curva já era "plana" na calibração (`jornada-0.3.0-calibracao.md` §9).

**4. Bênçãos pequenas, e quatro são armadilha.** Na sonda pareada de Kael, o maior efeito é −0,5 turno (`calibracao` §7, linhas 151-165). Cristal Quebradiço, Gelo e Brasa, Elo Reforçado e Ponte Protetora rendem no máximo 0,05 turno e 0,4 pp, e o próprio documento as chama de "armadilha". Nenhuma bênção tem custo nem muda o plano de combate. O sorteio de 3 (`Journey.kt:901-906`) não garante uma por afinidade.

**5. Escolha dominada no acampamento de Solvarra.** "Preparar a Ponte" cura 40% **e** dá +4 (`Journey.kt:347`). Voltéria tirou a cura dessa mesma opção justamente porque, com ela, "dominaria" (`Journey.kt:600-604`, B5.10). Solvarra ficou para trás.

**6. Pouca variedade entre sementes.** O grafo é fixo (2×2×3×3×1) e cada opção tem um encontro autoral único. O `OfflineNarrator` propõe sempre o encontro autoral (`OfflineNarrator.kt:20-30`), embora o `SceneValidator` e o orçamento de ameaça (`ThreatCatalogue.kt:37-40`) já aceitem variantes. A semente muda só as bênçãos oferecidas, o tabuleiro da Prova e a semente da luta.

**7. Ecos quase só de texto.** Dos 5 ecos, 3 são variante de cena (`Echo.kt:107-170`). E1 abre um mercador (inútil, pelo item 1) e E4 abre um empréstimo (inútil, pelo item 1).

**O que já funciona e deve ser preservado:** as Provas (habilidade com recompensa real, a relíquia Luz-fátua), a idempotência das escolhas, o Narrador com registro e validação, e o golpe adiado de Kael pela rota (Carga de abertura).

## (b) Propostas

### RPG-1 · As técnicas se conquistam na jornada (maior impacto)
- **Problema:** itens 1 e 2.
- **Regra proposta:** na jornada offline, o baralho parte do kit base mais a posse. Em Solvarra (ruleset novo, por exemplo `5.0-J.6`, com `postFightLoans` no Presente), cada luta vencida que não é a final oferece **1 de 2 técnicas** a cada herói, como a D6 de Voltéria. Os `LoanChoice` de Solvarra passam a sortear técnicas do J.4 em vez das cartas da 0.3.0. A posse comprada entra no conjunto inicial, e as cartas reprovadas nunca entram por empréstimo. O "tudo liberado" sai do release e fica como opção explícita "Vitrine de técnicas" (debug ou Treino).
- **Classe:** **Proposta ao autor e ao produto**, porque reverte a decisão da Etapa B que liberou tudo no release. Números B: 2 por oferta (`POST_FIGHT_LOAN_OFFER_SIZE`).
- **Impacto:** o baralho evolui dentro da jornada, a dupla ganha identidade por jornada e os Diamantes voltam a valer como variedade, não como poder (a paridade D1-A garante o sidegrade).
- **Esforço:** M.
- **Arquivos:** `RessonanciaViewModel.kt:818`, `EraCatalogue` (flag do Presente no ruleset novo), `Journey.kt` (candidatos), `JourneyDirector.kt:817` e `:1130` (excluir o empréstimo de teste).
- **Medir:** `:core:journeyPlaytest` com `OwnedPolicy.BASE` mais ofertas, contra o estado atual. Critérios:
  - ≥ 80% das lutas de Kael com ≥ 2 técnicas fora do kit;
  - nenhuma técnica com taxa de escolha acima de 60% quando oferecida (bot por utilidade);
  - |Δ derrota de Kael `nov+nov`| ≤ 5 pp.
- **Com pessoas:** "O que mudou no seu baralho desde o começo?"
- **Riscos:** o teste fechado perde a vitrine e os goldens do J.4 mudam (por isso o ruleset é novo).

### RPG-2 · Bênçãos que pedem um plano
- **Problema:** item 4.
- **Regra proposta:**
  - (a) A oferta passa a ser **estratificada**: uma bênção Rhen, uma Ilsa e uma Dupla (B). A afinidade já existe no dado, em `Journey.kt:684`.
  - (b) As 4 armadilhas sobem até a faixa de −1,5 a −3 pp (T).
  - (c) Entram 3 **pactos** com custo, montados só com campos que `CombatModifiers` já tem: "Ponte +4 e −10 de Vida máx. para os dois"; "+1 Centelha inicial e sem a cura de subir de nível"; "Guarda inicial 12 e Ponte −2" (T).
- **Impacto:** a escolha passa a ser "quem a gente alimenta", e o pacto troca segurança por ritmo.
- **Esforço:** M.
- **Arquivos:** `Journey.kt:792-950`, `JourneyPerkId` (códigos novos, `@EncodeDefault(NEVER)` no estado).
- **Medir:** a sonda pareada `-PjourneyKaelPerks`. Cada bênção sorteável fica entre −1 e −5 pp (`nov+nov`) **ou** com ≥ 0,15 turno (`coop`). Cada pacto tem ganho e perda mensuráveis, os dois com IC fora de zero.
- **Riscos:** o teto de 5 pp; o texto da bênção precisa caber numa linha.

### RPG-3 · A primeira tentativa vale mais (repetir continua grátis)
- **Problema:** item 3. Endurecer Kael castiga o novato, que já está em 28,5%.
- **Regra proposta:** vencer **sem repetir** mantém a oferta cheia (3 bênçãos e 2 técnicas). Vencer depois de "Repetir" reduz a próxima oferta para 2 bênçãos e 1 técnica. Os Diamantes, a cura e o direito de repetir não mudam.
- **Classe:** T.
- **Impacto:** a Vida que sobra entre atos, o desvio e o descanso passam a pesar, sem nenhum *game over*.
- **Esforço:** P. É um `take(n)` sobre o sorteio determinístico, e o tamanho fica gravado no `NarratorDecisionRecord`.
- **Medir:** a correlação entre a Vida na chegada e a 1ª tentativa por rota. Taxa de repetição antes de Kael entre 3 e 15% em `nov+bot`. A oferta é idêntica depois de salvar e carregar.
- **Riscos:** frustração se a perda não for mostrada **antes** de repetir (UX).

### RPG-4 · Acampamento: cura ou poder
- **Problema:** item 5.
- **Regra proposta:** "Preparar a Ponte" de Solvarra perde a cura de 40%, alinhada a Voltéria (B5.10). O mercador mantém a cura de 40% e, com a RPG-1, oferece 1 técnica de 3.
- **Classe:** B, no ruleset novo.
- **Esforço:** P.
- **Arquivos:** `Journey.kt:344-348`.
- **Medir:** por rota pareada, nenhuma das 3 opções domina as outras em (derrota de Kael, Vida na chegada, turnos). Hoje o harness sorteia a rota. **É preciso acrescentar `routePolicy` ao `Scenario`, só em teste.**

### RPG-5 · Variedade por semente com o Narrador que já existe
- **Problema:** item 6.
- **Regra proposta:** o `OfflineNarrator` sorteia, pela semente, **1 de 2 ou 3 encontros autorais** por opção, dentro do teto de ameaça (`ceilingOf`). Exemplos:
  - vila: 2 Eco-Lobos, ou Eco-Lobo e Sentinela de Lasca;
  - caravana: reaproveitar os `JourneyEncounterOverride` do J.5, quando a Quebra for aprovada.

  O encontro aparece na prévia da opção antes de confirmar.
- **Classe:** T.
- **Esforço:** M.
- **Arquivos:** `OfflineNarrator.kt`, `ThreatCatalogue.kt`, e o conteúdo num ruleset ou numa definição de jornada nova.
- **Medir:**
  - ≥ 3 sequências de encontros distintas a cada 10 sementes;
  - turnos de cada variante dentro das metas (3–5 nas comuns);
  - |Δ derrota de Kael| ≤ 3 pp entre variantes.
- **Riscos:** o golden do `narrator-decisions` muda. A regra é não mexer no conteúdo de J.1, J.2 e J.4.

### RPG-6 · Ecos com efeito no próprio Presente
- **Problema:** item 7. A segunda jornada de Solvarra é igual à primeira.
- **Regra proposta:** ecos de Presente para Presente, com regra 5 (eco persistente com número é troca). Exemplos:
  - `caravana_salva`: a caravana devolve o favor no ato 3 (o mercador oferece 3 técnicas);
  - `sentinela_selada`: Kael abre com −1 de Carga, mas a Fase 2 chega 20 de Vida antes. Essa troca já está escrita em `eras-e-economia-0.6.md` §3.3 para o `sino_temperado`.
- **Classe:** T.
- **Esforço:** M.
- **Medir:** com pessoas, a % que começa uma 2ª jornada e escolhe outra rota. Em simulação, |Δ derrota| ≤ 3 pp por eco numérico.

## (c) O que NÃO mexer

- T.1, T.2, J.1, J.2 e J.4, os goldens congelados e os bots V4 a V7. Tudo o que está acima entra num ruleset novo.
- A regra única de dano, a idempotência pelo id do comando e as ofertas sorteadas pela semente da jornada (nunca pela da tentativa).
- O direito de repetir com Vida cheia. A RPG-3 muda o prêmio, não o acesso.
- A Luz-fátua como prêmio de habilidade, e o pagamento único por chave de descoberta.
- A Quebra em Dupla, até o autor fechar DQ-1 a DQ-4. A RPG-5 só a reaproveita depois.

## (d) Dependências

- **Card game:** confirmar o achado das cartas reprovadas soltas no release; o pool e os pesos das ofertas da RPG-1; os números dos pactos.
- **Produto:** a RPG-1 troca a vitrine do teste fechado por progressão. Diamantes voltam a ter uso (sem pagar para ganhar, pela paridade). Revisar o r(era) se a loja passar a importar.
- **UX e mobile:** mostrar o custo da repetição (RPG-3) antes do botão; oferta de técnica em uma tela de 360 dp; o encontro na prévia da opção (RPG-5).
- **História:** as falas das variantes de encontro e dos ecos de Presente para Presente; o tom dos pactos.
- **Backend:** nada no remoto (o `5.0-J.1` fica). O estado novo vai no save com `@EncodeDefault(NEVER)`.
- **Revisor:** ROADMAP e Floorplan, quando houver código.

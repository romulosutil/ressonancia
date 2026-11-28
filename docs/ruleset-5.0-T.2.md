# Ruleset 5.0-T.2 — balanceamento do pacote A (0.2.4)

27/10/2026. O autor aprovou transformar o pacote A do playtest PT3 em um novo ruleset. A versão **5.0-T.2** vale para **aventuras e salas novas**. A **5.0-T.1** continua suportada: saves offline e salas remotas já existentes terminam com as regras com que começaram, sem nenhum número trocado.

Todos os números estão no catálogo central (`RulesetCatalogue.rulesetT2`). A prévia, o bot, a resolução, a reprodução e os textos usam a versão gravada na aventura. Conteúdo `0.2.0`, save schema 1 e protocolo remoto 2 não mudam.

Os jogadores são simulados em JVM: **nada disso substitui partida humana nem teste em telefone físico**.

## O que muda

| Número | T.1 | T.2 |
|---|---:|---:|
| Vida do Eco-Lobo | 35 | **55** |
| Vida da Sentinela | 45 | **70** |
| Ressonância Dupla | 50 | **100** |
| Mordida do Eco-Lobo / bônus do Uivo | 8 / 3 | 12 / 5 |
| Golpe da Sentinela | 8 | 12 |
| Fúria por turno | 4 | 6 |
| Kael: Juízo, principal (fase 1 / fase 2) | 18 / 21 | 27 / 32 |
| Kael: Juízo, secundário | 8 / 11 | 12 / 17 |
| Kael: Lâmina | 12 / 15 | 18 / 23 |
| Kael: Varredura | 7 / 10 | 11 / 15 |
| Kael: dano da Muralha (fase 2) | 4 | 6 |
| Kael: Brasa Fria | 6 / 9 | 9 / 14 |
| Kael: Carga Dupla | 5 / 8 | 8 / 12 |

Os danos são os do T.1 ×1,5, arredondados para cima no meio. Vida dos heróis (80/60), Vida de Kael (540), cartas, Guarda e Supremos não mudam.

## Como versões diferentes convivem

| Situação | Resultado |
|---|---|
| Save offline da 0.2.3 (T.1) aberto na 0.2.4 | Continua e termina em T.1. A próxima "Nova aventura" já é T.2. |
| Save com regras desconhecidas | Recusado como antes, com o arquivo preservado. |
| Sala T.1 já em andamento (inclusive a sala humana atual) | Continua em T.1, com servidor 0.2.3 ou 0.2.4. |
| App 0.2.4 cria sala no servidor 0.2.4 | Sala T.2. |
| App 0.2.3 (ou 0.2.2) cria sala no servidor 0.2.4 | Sala T.1, que joga normalmente. |
| Entrar numa sala de outras regras | 409 com orientação: sala mais antiga → "crie uma sala nova"; sala mais nova → "atualize este aplicativo". A vaga continua livre. |
| App 0.2.4 cria sala num servidor 0.2.3 | Recusado: "atualize o servidor do computador e crie uma sala nova". |

Para jogar o T.2 no remoto, os **dois apps e o servidor** precisam estar na 0.2.4, e a sala precisa ser **nova**.

## Remedição

Três trabalhadores repetiram os playtests da 0.2.3 sob T.2, em cópias isoladas do código.

### Experiência (perfis de jogador)

São 14 pares de perfis, seeds 1–150, as duas rotas e as duas escolhas de Fogueira: 8.400 aventuras por variante, 100.800 no total. O **T.2 saiu idêntico byte a byte ao pacote A** do PT3 nas 16.800 lutas, apesar do arredondamento por número. O T.1 reproduziu o PT3 exatamente.

Na tabela, "Kael" é a luta contra Kael na primeira tentativa.

| Medida | T.1 | **T.2** | T.2 com 20% de erro aleatório |
|---|---|---|---|
| Derrotas | 0 | **0** | 5 em 16.805, todas novato+novato e recuperadas na 2ª tentativa |
| Encontro: turnos (mediana) e lutas com 3–4 turnos | 2; 3% | **3; 53%** | 3; 61% |
| Encontro em 1 turno | 14% | **0%** | 0,1% |
| Vida perdida contra Kael (de 140): bot / coop / egoísta / novato+novato | 13 / 24 / 10 / 37 | **27 / 39 / 22 / 64** | 27 / 43 / 30 / 69 |
| Kael com herói Caído (novato+novato) | 0% | 0,3% | 1,7% |
| Coop+coop contra ego+ego em Kael | +0,01 turno | **−0,29 turno** (mais rápido em 39% das seeds, mais lento em 16%) | −0,14 |
| Parcela do dano feita pela Ressonância (coop+coop) | 7,9% | 14,9% | 13,2% |
| Kael chega à Fúria / trava | 0 / 0 | 0 / 0 | 0,8% / 0 |

**Leitura:**
- **Cooperar agora compensa.** A vantagem é pequena, mas aparece.
- **Atingido em parte:** o encontro tem mais peso e acabou a luta de 1 turno, mas a vila ainda fecha em 2 turnos para os perfis eficientes.
- **Não atingido:** nem os novatos perdem sem erro aleatório. O T.2 dá mais tensão, mas o risco ainda é baixo.
- **Sem degeneração:** nenhuma aventura sem fim, a Fúria não decide e a Ressonância não domina.
- **Não resolvido:** "Preparar a Ponte" continua melhor que "Descansar" na Fogueira.

[Relatório completo](../entregas/evidencias-0.2.4/playtest/experiencia/RELATORIO-T2-PT3.md) · [comparativo](../entregas/evidencias-0.2.4/playtest/experiencia/comparativo_principal.md) · [variantes extras](../entregas/evidencias-0.2.4/playtest/experiencia/comparativo_variantes_extras.md).

### Dupla local (invariantes)

| | Volume | Violações |
|---|---|---|
| T.2, seeds 1–800 | 800 aventuras, 12.133 turnos e 68.577 pontos de salvar/retomar | **0** |
| T.1, seeds 401–800 | 400 aventuras | 0. O resumo saiu idêntico linha a linha ao da 0.2.3. |
| Saves 0.2.3 retomados no código novo | 713 no motor e 243 pelo app | 0. Todos terminam em T.1 com o mesmo resultado final da 0.2.3, e a aventura nova seguinte é T.2. |

As checagens extras do T.2 também deram 0 divergências:
- 212.646 números de intenção conferidos com o catálogo da aventura;
- 10.492 golpes inimigos iguais ao anunciado;
- a Ressonância causou exatamente 100 em T.2 e 50 em T.1, com reprodução e resumo corretos.

Nas mesmas seeds, o T.2 tem mais derrotas de combate (170 contra 100) e mais aventuras que terminam em derrota (44 contra 30), quase todas em duplas com jogador aleatório.

[Relatório](../entregas/evidencias-0.2.4/playtest/dupla/RELATORIO-T2-DUO.md).

### Remoto (servidor + dois celulares simulados)

Foram 300 aventuras por campanha, com reinícios do servidor, quedas, reenvios e concorrência. A 0.2.3 foi medida de novo com o mesmo volume, para servir de base.

| Medida | 0.2.3 | **0.2.4, salas T.2** | 0.2.4, salas T.1 |
|---|---|---|---|
| Vitórias / abandonos | 255 / 45 | 245 / 55 | 251 / 49 |
| Derrotas no Encontro | 11 | 81 | 15 |
| RETRY / RETRY tocado pelos dois | 277 / 59 | 333 / 83 | 285 / 78 |
| Travamentos, divergências, vazamentos, efeitos duplos | 0 | **0** | 0 |
| STALE e CONFLICT inesperados | 0 | **0** | 0 |
| Opções exibidas como legais e recusadas | 0 de 161.687 | **0 de 147.208** | 0 de 162.658 |
| Determinismo | 6/6 | 6/6 | 6/6 |

**Compatibilidade, em JVM com HTTP local:**
- **Sala T.1 gravada pelo servidor 0.2.3:** carregada pelo servidor novo e jogada até o fim. Os recibos antigos foram reenviados sem efeito, e o arquivo final saiu byte a byte igual ao do servidor 0.2.3.
- **Apps antigos no servidor novo:**
  - app 0.2.3: cria e joga sala T.1 com 0 erros;
  - app 0.2.2: as 810 visões de 810 decodificam com o recorte legado;
  - os dois recebem 409 com mensagem legível na vaga de uma sala T.2.
- **App novo:** joga até o fim uma sala T.1 num servidor 0.2.3.
- **Dados mistos:** um diretório com salas T.1, T.2, regras desconhecidas e JSON corrompido não derruba o servidor.

[Relatório](../entregas/evidencias-0.2.4/playtest/remoto/RELATORIO-T2-REMOTO.md) · [comparativo](../entregas/evidencias-0.2.4/playtest/remoto/comparativo-campanhas.md).

## Corrigido a partir da remedição

- **Ressonância em dobro em reproduções antigas.**
  - **Sintoma:** um save da 0.2.3 com a reprodução de uma Ressonância Dupla pendente mostrava "−50" duas vezes para 50 reais. Um servidor 0.2.3 também envia esses passos.
  - **Correção:** o app agora reconstrói a reprodução a partir dos eventos gravados, ao carregar o save e ao receber a visão remota. Estado e save não mudam; nada é regravado.
- **Arquivo de sala com código de outra sala.**
  - **Sintoma:** uma cópia renomeada substituía a sala verdadeira no reinício e desfazia o progresso. O problema já existia na 0.2.3.
  - **Correção:** a cópia vai para `.json.invalid` e responde 410. A sala verdadeira fica intacta.
- **Mensagens de versão.** Agora dizem a ação que resolve: criar uma sala nova, atualizar este app ou atualizar o servidor.
- **Harness.** As propriedades `-Dpt2.*` passadas ao Gradle passam a chegar aos testes.

## Determinismo e regressão

- **Digests T.1 congelados no código 0.2.3, antes da mudança:**
  - 200 aventuras da dupla local e as aventuras do bot;
  - ficaram idênticos depois do T.2;
  - estão em `core/src/test/resources/digests/` e rodam na suíte normal (`RulesetDigestRegressionTest`, `BotAdventureDigestProbeTest`).
- **Digests T.2:** ficam na mesma pasta, para regressão futura.
- **Testes que dependem de números do T.1:** agora fixam o T.1 explicitamente, sem mudar nenhuma expectativa.

## Sugestões medidas, não aplicadas

As variantes extras do harness indicam os próximos ajustes possíveis, caso o autor queira uma rodada T.3:

1. **Eco-Lobo 65:** 74% dos encontros em 3–4 turnos, com mediana 3 em todos os pares, sem mexer em Kael.
2. **Kael com dano ×1,75 em vez de ×1,5:** o novato+novato passa a perder cerca de 2% das lutas na primeira tentativa; os perfis competentes continuam sem derrota.
   - Antes disso, vale rever o "Tentar de novo": ele repete a mesma seed, e um novato previsível repete o erro.
3. **Fogueira:** reduzir a cura ou o bônus da Ponte não cria dilema. O Descansar precisa de outro benefício, e isso não foi medido.
4. **Cooperação unilateral:** a penalidade de cooperar ao lado de um egoísta depende de regra de motor e de interface (PT3-2b, PT3-7), não de número.

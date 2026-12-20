# Contexto do Projeto Ressonância para o Stitch Loop

Este diretório reúne os arquivos de contexto curados do **Projeto Ressonância** para você adicionar ao **Stitch Loop (Google Labs)** (seja via upload/anexo de contexto na interface, CLI ou repositório conectado). Eles consolidam a fonte vigente (`GDD 5.0`, documentos da `0.6`/`0.7`, `AGENTS.md`, `direcao_de_arte.md`, `docs/VFX_GUIDE.md` e `docs/ROADMAP.md` até `07/12/2026` — build `0.7.0-beta.22`, `versionCode 70`) em documentos enxutos para orientar revisões, melhorias contínuas e Pull Requests sem desviar das regras do jogo.

---

## 1. Índice dos arquivos e quando usar

| Arquivo | O que contém | Quando anexar no Stitch Loop |
|---|---|---|
| [`00-INDICE-E-COMO-USAR.md`](00-INDICE-E-COMO-USAR.md) | Mapa do pacote, ordem de leitura, fontes canônicas e os 6 guardrails absolutos. | Sempre (anexo inicial obrigatório). |
| [`01-VISAO-DO-PRODUTO-E-REGRAS-GDD.md`](01-VISAO-DO-PRODUTO-E-REGRAS-GDD.md) | Visão do RPG cooperativo, Solvarra e Voltéria, heróis, regras do GDD 5.0, rulesets e economia. | Sempre que o loop puder tocar lógica, cartas, textos de regra, preview ou simulação. |
| [`02-ARQUITETURA-E-INVARIANTES-ANDROID.md`](02-ARQUITETURA-E-INVARIANTES-ANDROID.md) | Stack Android/Kotlin/Compose, módulos `:core`, `:app`, `:server`, persistência, R8 e contrato `debug` vs `release`. | Em qualquer loop de código, refatoração, performance, segurança ou build. |
| [`03-DESIGN-SYSTEM-ARTE-E-VFX.md`](03-DESIGN-SYSTEM-ARTE-E-VFX.md) | Tokens reais de cor e tipografia, anatomia das cartas, regras anti-"CorelDraw", VFX 2.5D e Diorama 2.5D. | Em qualquer loop visual, UI, Compose `Canvas`, shaders AGSL, cartas ou arena. |
| [`04-UX-INTERACAO-ACESSIBILIDADE-E-TEXTOS.md`](04-UX-INTERACAO-ACESSIBILIDADE-E-TEXTOS.md) | Contrato tátil (leque/arrasto), matriz `320/360/414 dp`, `font_scale 1.5×`, `reducedMotion` e vocabulário oficial `pt-BR`. | Em loops de acessibilidade, layout responsivo, fluxos de tela e revisão de copy. |
| [`05-ESTADO-ATUAL-ROADMAP-E-PENDENCIAS.md`](05-ESTADO-ATUAL-ROADMAP-E-PENDENCIAS.md) | Foto da `0.7.0-beta.22` (`versionCode 70`), decisões fechadas do autor e pendências abertas (`P5`–`P37`). | Para saber o que está em curso e evitar reabrir decisões já fechadas. |
| [`06-QUALIDADE-TESTES-E-FLUXO-DE-ENGENHARIA.md`](06-QUALIDADE-TESTES-E-FLUXO-DE-ENGENHARIA.md) | Linha de base dos testes (JVM, Lint, S25 Ultra), comandos Gradle, guardrails e obrigações de entrega (`ROADMAP.md`, Floorplan). | Em todo loop que gere código ou abra PRs. |
| [`07-LOOPS-SUGERIDOS-NO-STITCH-LOOP.md`](07-LOOPS-SUGERIDOS-NO-STITCH-LOOP.md) | 6 receitas prontas de loops (evergreen e customizados) com métricas, escopo e critérios de aceite. | Ao configurar os objetivos e loops recorrentes no painel do Stitch Loop. |

---

## 2. Como adicionar ao Stitch Loop

### Ordem recomendada de anexo / upload
1. **Base mínima (para qualquer workspace):** envie `00`, `02` e `06` para fixar arquitetura, restrições de build e bateria de validação.
2. **Para loops de UI, UX, acessibilidade e visual:** anexe também `03` e `04` (e `01` se a tela exibir regras ou textos de combate).
3. **Para planejamento de backlog, priorização e simulação:** anexe `01`, `05` e `07`.
4. **Pacote completo:** pode enviar os 8 arquivos juntos (`docs/stitch-loop/*.md`); eles foram escritos para não se repetirem e funcionarem como uma base única de contexto.

---

## 3. Hierarquia das fontes de verdade no repositório

Se houver dúvida ou conflito entre documentos, o agente do Stitch Loop deve seguir esta ordem de precedência:

1. [`AGENTS.md`](../../AGENTS.md) — regras operacionais do repositório, entrega vigente e higiene.
2. [`game_design_document.md`](../../game_design_document.md) — **GDD 5.0** (fonte vigente de mecânicas e regras). *GDDs v3/v4 e pareceres em `analises/` são apenas históricos.*
3. [`docs/eras-e-economia-0.6.md`](../eras-e-economia-0.6.md) — decisões de economia por descoberta, Crônica e linha do tempo (prevalece sobre `cartas-mundos-0.6.md` e `etapa-cartas-0.6-arquitetura.md` onde houver divergência).
4. [`INICIO_DESENVOLVIMENTO_ANDROID.md`](../../INICIO_DESENVOLVIMENTO_ANDROID.md) — contrato técnico de motor puro, determinismo, persistência e UI.
5. [`direcao_de_arte.md`](../../direcao_de_arte.md) e [`docs/VFX_GUIDE.md`](../VFX_GUIDE.md) — identidade visual, assets pintados e proibições de desenho vetorial.
6. [`guia_de_textos_do_jogo.md`](../../guia_de_textos_do_jogo.md) e [`docs/ux-touch-sdd.md`](../ux-touch-sdd.md) — vocabulário `pt-BR` e contrato tátil.
7. [`docs/ROADMAP.md`](../ROADMAP.md) e [`README.md`](../../README.md) — estado vivo das entregas, pendências abertas e resultados reais verificados.

---

## 4. Os 6 guardrails absolutos (O que NUNCA quebrar)

Qualquer sugestão ou Pull Request gerado pelo Stitch Loop deve ser rejeitado se violar qualquer um destes limites:

1. **Motor puro (`:core`) e determinismo intocados em tarefas de UI/performance:** nunca importar classes Android em `:core`; nunca usar relógio/aleatoriedade não persistida no combate; nunca duplicar cálculo de dano na UI ou no bot; preservar os **18 golden digests** do `:core`.
2. **Release 100% offline e sem monetização oculta:** nunca adicionar `android.permission.INTERNET` no `AndroidManifest.xml` principal (mantida só em `src/debug/AndroidManifest.xml`), nem SDKs de analytics, anúncios, login ou cobrança real.
3. **Zero "efeito CorelDraw" e emojis na UI/VFX:** nunca usar emojis Unicode (`🔥`, `✨`, `🛡️`, `❤️`) nem `Icons.Default.*` em combate; nunca desenhar selos, medalhões, explosões ou versos de carta com `drawCircle(Stroke)` + `drawLine`. Usar `rememberVfxRenderKit()` e os ativos pintados (`vfx_*.webp`, `ic_role_*_painted.webp`, `ic_perk_*.webp`, `ui_solvarra_*`), mantendo `VfxStyleGuardrailTest` verde.
4. **Proibido vender carta sem paridade `D1-A`:** nenhuma habilidade entra na loja de Diamantes sem passar na trava `SidegradeSaleGateTest` e nos critérios bilaterais `D1-A`.
5. **Sigilo do parceiro e preservação de IDs físicos:** nunca expor plano secreto, arte, nome ou números da mão oculta do parceiro (nem para o bot no solo, nem para a UI/rede). IDs físicos (`physicalCardId`) e donos originais das cartas nunca mudam na Ponte nem na fusão.
6. **Honestidade estrita de verificação:** nunca classificar análise estática, compilação, simulação com bots ou testes JVM como validação em aparelho físico ou playtest humano; nunca apagar/alterar chaves de assinatura ou arquivos fora do escopo.

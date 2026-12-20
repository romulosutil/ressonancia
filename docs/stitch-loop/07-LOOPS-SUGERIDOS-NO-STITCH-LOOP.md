# Loops Sugeridos para Configurar no Stitch Loop

Este guia traz **6 receitas de loops** alinhadas às pendências reais do **Projeto Ressonância** (`0.7.0-beta.22`, build `70`). Você pode cadastrá-los como loops recorrentes ou sob demanda no Stitch Loop, anexando os arquivos de contexto indicados em cada receita.

---

## Loop 1 — Acessibilidade e Responsividade Mobile (`320 / 360 dp` e `font_scale 1.5×`)
- **Contexto recomendado:** `00`, `02`, `03`, `04`, `06`.
- **Objetivo:** encontrar e corrigir cortes de texto, palavras quebradas ao meio, overflow vertical ou redução indevida do palco de combate em telas estreitas (`320 dp`, `360×640 dp`) com fonte ampliada (`1.5×`) e `reducedMotion = true`.
- **Métrica / Sinal de sucesso:**
  - Zero regressões em `LargeFontWordSafeLabelsTest`, `BossStagingVisualTest` (trava P36 de Kael `>= 165 dp` caixa / `>= 158 dp` pintura) e `PreCombatScreensFitTest`.
  - Uso consistente de `WordSafeText`, `FittedCardTitle` e `BoxWithConstraints` nos rótulos críticos; alvos tocáveis `>= 48.dp`.
- **Escopo permitido:** `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/**` (exceto alterar regras/números).
- **Restrições:** não alterar `:core`; não diminuir fonte manualmente abaixo do legível sem rolagem; respeitar vocabulário `pt-BR` de [`04-UX-INTERACAO-ACESSIBILIDADE-E-TEXTOS.md`](04-UX-INTERACAO-ACESSIBILIDADE-E-TEXTOS.md).
- **Validação exigida no PR:** `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:compileDebugAndroidTestKotlin`.

---

## Loop 2 — Desempenho 60 fps, Memória e Startup (`P37`)
- **Contexto recomendado:** `00`, `02`, `03`, `06`.
- **Objetivo:** eliminar alocações por quadro no Compose `DrawScope`, recomposições desnecessárias em combate/replay e gargalos de decodificação de imagem ou inicialização de turno (como o pico observado ao montar o Turno 2 no auto-avanço).
- **Métrica / Sinal de sucesso:**
  - Zero instâncias de `Path`, `Stroke`, `Brush`, `ColorFilter` ou `RuntimeShader` alocadas dentro de lambdas `Canvas`/`drawWithContent`.
  - Redução mensurável de recomposições ou tempo de frame (`<= 16,7 ms` em alvo intermediário, sem picos evitáveis de decodificação na UI thread).
- **Escopo permitido:** `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/**`, `MainActivity.kt`, `BattleArtwork.kt`, `ui/vfx/**`, `ui/diorama/**`.
- **Restrições:** preservar amostragem pura por `progress`/`seed`, dual-path AGSL (API 33+) + fallback Canvas (API 26–32), determinismo do replay e `P31AndP37RegressionTest`.
- **Validação exigida no PR:** `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:lintRelease`.

---

## Loop 3 — Higiene de Release, Lint e Segurança Offline
- **Contexto recomendado:** `00`, `02`, `06`.
- **Objetivo:** zerar ou reduzir avisos de `lintDebug`/`lintRelease` (atualmente `27` / `20` avisos), auditar regras R8/`proguard-rules.pro` para classes `@Serializable` e garantir que o build `release` permaneça 100% offline e livre de ferramentas internas de debug.
- **Métrica / Sinal de sucesso:**
  - `lintDebug` e `lintRelease` com **0 erros** e redução progressiva dos avisos sem suprimir alertas legítimos.
  - `ReleaseSerializationSmokeTest` verde; zero `android.permission.INTERNET` no manifesto principal; ferramentas de teste (`REMOTE_ROOM`, interruptores `T.3`/`J.4`, seed manual) estritamente protegidas por `BuildConfig.DEBUG`.
- **Escopo permitido:** `android/app/proguard-rules.pro`, `android/app/build.gradle.kts`, `android/app/src/**`, `android/gradle/libs.versions.toml` (cuidado com compatibilidade de SDK/AGP).
- **Restrições:** nunca mexer em `signingConfigs` ou expor caminhos/senhas de keystore; não adicionar permissões ou dependências externas de rede/analytics.
- **Validação exigida no PR:** `:core:test`, `:server:test`, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:lintRelease`, `ReleaseSerializationSmokeTest`.

---

## Loop 4 — Conformidade Visual, VFX e Diorama 2.5D
- **Contexto recomendado:** `00`, `03`, `06`.
- **Objetivo:** auditar telas novas ou antigas contra regressões de estilo ("efeito CorelDraw"), garantir que todo efeito use `rememberVfxRenderKit()` e sprites `vfx_*.webp` / ícones `ic_role_*_painted.webp`, e preservar os 5 guardrails espaciais do Diorama 2.5D.
- **Métrica / Sinal de sucesso:**
  - `VfxStyleGuardrailTest` e `DioramaSceneComposerTest` 100% verdes.
  - Zero ocorrências de emojis Unicode ou `Icons.Default.*` em telas de batalha/recompensa; zero síntese vetorial de selos/medalhões/versos.
- **Escopo permitido:** `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/**` e testes em `android/app/src/test/**`.
- **Restrições:** não substituir ativos pintados por placeholders vetoriais; manter `reducedMotion` funcionando em todos os efeitos.
- **Validação exigida no PR:** `:app:testDebugUnitTest`, `:app:lintDebug`, além de inspeção visual em capturas quando disponível.

---

## Loop 5 — Consistência Documentação × Código e Regressão de Textos (`P13`, `P14`, `P25`)
- **Contexto recomendado:** `00`, `01`, `04`, `05`, `06`.
- **Objetivo:** corrigir divergências já mapeadas entre os documentos de design (`docs/eras-e-economia-0.6.md`, `docs/cartas-mundos-0.6.md`) e o catálogo real no código (`P13`, `P25`), auditar textos de UI contra `guia_de_textos_do_jogo.md` e cobrir regressões de prévia de cenas (`P14`).
- **Métrica / Sinal de sucesso:**
  - Alinhamento documental explícito (sem inventar regra nova) e criação de testes fixando snapshots/hashes de `currentValidatedScene` (`P14`) e consistência de textos.
- **Escopo permitido:** `docs/` (exceto alterar regras aprovadas) e testes em `android/core/src/test/**` / `android/app/src/test/**`.
- **Restrições:** preservar os 18 golden digests do `:core`; não alterar preços, conquistas ou texto de regras sem justificativa documental clara.
- **Validação exigida no PR:** `:core:test`, `:server:test`, `:app:testDebugUnitTest`.

---

## Loop 6 — Qualidade da Simulação e Perfis de Teste (`P20–P24`, `:core`)
- **Contexto recomendado:** `00`, `01`, `05`, `06`.
- **Objetivo:** melhorar o realismo do perfil de teste `NOVATO` (`PlayerProfiles.kt`) para considerar dano adiado (`Sentença em Contagem` — `P20`), registrar recusas de Ponte por célula (`P24`) e aprimorar diagnósticos do harness sem alterar regras de combate nem quebrar o Presente.
- **Métrica / Sinal de sucesso:**
  - Resultados de simulação do **Presente** permanecem idênticos **byte a byte**.
  - `18/18` golden digests intactos e `:core:test` (`697` aprovados) sem regressões.
- **Escopo permitido:** `android/core/src/test/**` e módulos de diagnóstico/simulação em `android/core/src/main/kotlin/br/com/ressonancia/core/bot/**` (apenas medição/perfil, sem mexer no catálogo `RulesetCatalogue` ou no bot de produção sem aprovação).
- **Restrições:** não alterar `UtilityBotPlanner` ou números de cartas sem medição completa `D1-A`; não remover a trava `SidegradeSaleGateTest`.
- **Validação exigida no PR:** `:core:test --rerun-tasks`, `:server:test`, `:app:testDebugUnitTest`.

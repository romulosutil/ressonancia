# Qualidade, Bateria de Testes e Fluxo de Engenharia

> **Resumo para o Stitch Loop:** Toda mudança proposta em código deve preservar 100% da bateria JVM, manter `lintDebug` e `lintRelease` com `0` erros, atualizar `docs/ROADMAP.md` e o mapa Floorplan quando tocar em `android/*/src`, e seguir estritamente a honestidade de verificação.

---

## 1. Linha de Base Atual dos Testes (`0.7.0-beta.22`, build 70 — `07/12/2026`)

| Camada / Suíte | Resultado verificado | Observações |
|---|---|---|
| `:core:test` (JVM) | **697 aprovados** (`704` totais, `7` opt-in ignorados, `109` suítes, `0` falhas) | Inclui os **18 golden digests** do motor. |
| `:server:test` (JVM) | **51/51 aprovados** (`8` suítes) | Servidor autoritativo local. |
| `:app:testDebugUnitTest` (JVM) | **435/435 aprovados** (`67` suítes, `0` falhas, `0` ignorados) | Inclui `VfxStyleGuardrailTest` (`4/4`) e `FigmaJornada05RefinementsTest` (`5/5`). |
| `ReleaseSerializationSmokeTest` | **1/1 aprovado** | Protege serialização `@Serializable` sob R8. |
| Android Lint | `lintDebug` **0 erros** (`27` avisos) · `lintRelease` **0 erros** (`20` avisos) | Nenhuma introdução de erro de lint é aceita. |
| Galaxy S25 Ultra (`SM-S938B`, build 70) | **79/79** em `font_scale = 1.0` e **79/79** em `font_scale = 1.5` nas 8 suítes focadas + migração `69 → 70` (5/5 SHA-256) | No Bloco C (`build 68`), todas as **42 classes instrumentadas ativas (`225/225`)** também passaram no S25 Ultra. |

---

## 2. Comandos de Build e Validação (Windows PowerShell)

Executar na pasta `android\` (`c:\Users\sutil\dev\Pessoal\rpg-coop\android\`):

```powershell
# Bateria JVM completa + lint + compilação de testes instrumentados + APK debug
.\gradlew.bat :core:test :server:test :app:testDebugUnitTest :app:lintDebug :app:lintRelease :app:compileDebugAndroidTestKotlin :app:assembleDebug

# Reexecução limpa sem cache (recomendado para fechamento de entrega)
.\gradlew.bat :app:testDebugUnitTest --rerun-tasks

# Release (AAB e APK; requer variáveis/local.properties de assinatura configurados)
.\gradlew.bat :app:bundleRelease :app:assembleRelease
```

### Scripts operacionais na raiz (`scripts/`)
- Emulador local API 35/36: `.\scripts\start-emulator.ps1`
- Servidor remoto local para testes de dupla online: `.\scripts\start-remote-server.ps1` e `.\scripts\stop-remote-server.ps1`
- Mapa do código (Floorplan): `.\scripts\floorplan.ps1 refresh`
- Higiene de temporários e artefatos antigos: `.\scripts\higienizar.ps1` (simulação) e `.\scripts\higienizar.ps1 -Aplicar`

---

## 3. Catálogo de Guardrails Automatizados (NÃO desabilitar nem relaxar)

| Teste / Trava | O que garante |
|---|---|
| **18 golden digests (`:core`)** | Replays e determinismo do motor preservados byte a byte. |
| `SidegradeSaleGateTest` | Impede colocar qualquer carta à venda sem aprovação na paridade bilateral `D1-A`. |
| `AchievementCatalogueTest` | Mantém orçamento de Diamantes por era dentro da faixa `r = 0,25..0,35` sem chaves órfãs. |
| `VfxStyleGuardrailTest` | Bloqueia `VfxRenderKit(density)` sem sprites, desenho vetorial "CorelDraw" em `PerkRewardScreen.kt`/`PerkEmblems.kt`/`HomeIntro.kt`, `Icons.Default`, emojis e verifica os 27 WebPs pintados em `drawable-nodpi/`. |
| `ReleaseSerializationSmokeTest` | Garante que regras do `proguard-rules.pro` preservam todos os tipos `@Serializable` no `release` com R8. |
| `AppLinksTest` | Confirma que a URL de privacidade no código (`AppLinks.PRIVACY_POLICY_URL`) bate com a ficha da Play Store. |
| `LargeFontWordSafeLabelsTest` | Valida rótulos em `font_scale = 1.5×` sem corte nem quebra no meio da palavra. |
| `BossStagingVisualTest` | Garante espaço de palco para Kael (`>= 165 dp` caixa / `>= 158 dp` pintura em `360×640 dp` a `1.5×`) e poses da Sentinela Ancestral. |
| `DioramaRuinsVisualTest` / `DioramaSceneComposerTest` | Valida os 5 guardrails espaciais do diorama 2.5D em 100 seeds × 1–3 inimigos. |
| `FigmaJornada05RefinementsTest` | Protege os refinamentos consolidados de `UiGlyphs.kt` e telas de setup/jornada/provas/lobby. |
| `AudioFullCoverageTest` | Decodifica os 28 clipes de narração + 5 trilhas musicais e verifica 0 erros de `RessonanciaAudio` no `logcat`. |
| `P31AndP37RegressionTest` | Protege ajustes de texto da loja/empréstimo e otimizações de cache/desempenho do Bloco C. |

---

## 4. Obrigações de Entrega e Higiene (`AGENTS.md`)

1. **Toda alteração em `android/*/src` exige atualização conjunta na mesma entrega:**
   - Atualizar [`docs/ROADMAP.md`](../ROADMAP.md): estado da linha, testes por módulo, data, o que foi ou não verificado em aparelho e pendências abertas/fechadas.
   - Atualizar o mapa Floorplan em `android/floorplan/` **sempre via script** (`.\scripts\floorplan.ps1 refresh`, descrever arquivos novos/marcados em português para leitor não técnico, atualizar `android/floorplan/recent-work.json` e rodar `build`).
2. **Higiene de pasta ao fechar etapa:**
   - Rodar `.\scripts\higienizar.ps1` (simulação) e conferir antes de `.\scripts\higienizar.ps1 -Aplicar`.
   - Backups temporários `pre-*` só em `.work-backups/` e removidos após confirmação; nunca apagar ferramentas (`.tooling` de SDK/JDK/Gradle/emulador), código, docs ou entregas vigentes.
   - Em `entregas/`, manter binários e evidências locais apenas das 2 versões mais recentes no PC; `.md` e `.sha256` permanecem no Git.
3. **Classificação honesta de evidências:**
   - **JVM / Lint** ≠ **Emulador** ≠ **Aparelho físico** ≠ **Playtest humano**.
   - Se um PR do Stitch Loop rodar apenas em ambiente JVM/headless sem aparelho conectado, o relatório deve declarar explicitamente: *"Validado em JVM/Lint; pendente verificação visual/instrumentada em aparelho físico"*.

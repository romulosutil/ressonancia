# Estado Atual, Roadmap e Pendências Abertas

> **Data de referência deste retrato:** `09/12/2026` (baseado em `docs/ROADMAP.md` e `README.md`, atualizados em `07/12/2026`).

---

## 1. Foto Atual das Versões e Canais

| Marco / Canal | Versão | `versionCode` | Estado real |
|---|---|---|---|
| Último APK publicado em `entregas/` | `0.6.0` | `44` | Voltéria piloto, bot `bridge-8-utilidade`, coleção v2. |
| Canal **Teste fechado - Alpha** (Google Play Console) | `0.7.0-beta.21` | `69` | Publicada em `02/12/2026` para a lista MVP (8 contas). |
| **Build mais recente pronta e validada no S25 Ultra** | **`0.7.0-beta.22`** | **`70`** | Validada em `07/12/2026`. Reúne Feedbacks `01–03`, `Ponte de Geada`, 5 ícones de papel pintados e refinamentos da Jornada 05 do Figma. `.aab` (`52.425.065` B) e `.apk` release assinados em `.tooling/play-alpha-70/` **aguardando autorização do autor para envio ao Alpha**. |

### O que entrou na `0.7.0-beta.22` (build 70)
- **Feedback 01 (Tipografia no combate):** escalas/pesos maiores e maior contraste em HUD de inimigos, barra dos heróis, seleção rápida, rodapé e `WordSafeText` preservando `BossBar` em `360×640 dp` a `1.5×`.
- **Feedback 02 (Fim de turno sem flash + mapa suave):** conclusão direta do auto-avanço sem tela vazia intermediária, crossfade limpo (`combatPlaybackTransition`), preservação de `displayFrame` e travessia de mapa ampliada (`1250 ms` + `550 ms` de chegada).
- **Feedback 03 (Prêmios com emoção + anti-"CorelDraw"):** tela dedicada de Bênçãos (`PerkRewardScreen.kt`), 12 medalhões pintados (`ic_perk_*.webp`), selo `vfx_blessing_seal.webp`, diamante `ic_currency_diamond.webp`, empréstimo pós-luta enxugado e guardrail estático `VfxStyleGuardrailTest`.
- **Jornada 05 (Figma) + ajustes no aparelho:** 7 glifos mínimos em `UiGlyphs.kt`, remoção de `"Entendi"` duplicado em Sobre/Privacidade, telas `Setup`/`Mais`/`Treinar`/`Opções` responsivas com `BoxWithConstraints` + `GameDisplayFont`, descrições diretas em cenas de ato, polimento da Prova dos Selos, lobby Dupla Online com `GameFilterChip`, correção de `RemoteViewModel.finishPlayback()` e folga da 2ª linha na legenda do replay.

---

## 2. Decisões do Autor Já Fechadas (NÃO reabrir)

O Stitch Loop **não** deve propor alterações que revertam estas decisões aprovadas pelo autor:

- **`D1-A` (Paridade bilateral):** critério oficial para aprovar qualquer carta à venda (`|Δ mediana de turnos| ≤ 0,5`, `|Δ derrota| ≤ 3 pp` em `nov+nov` e `bot+bot`, `|Δ derrota Kael nov+nov| ≤ 5 pp`, sem dominância em `4/4`). As **18/18 técnicas do `5.0-J.4`** já passaram e estão à venda; as 9 cartas reprovadas de Voltéria ficam fora da loja (`PS-1..5` em A).
- **`D2 / PA-1 / PA-2 / PA-3`:** ~30% grátis medido por valor por era (`r` entre `0,25` e `0,35`) e por contagem no acumulado; sobra do Presente acumula entre eras; Voltéria permanece piloto grátis agora.
- **`D3 / D4`:** nomes *Voltéria*, *Teo "Estalo" Varga* e *Maia Corvo* definidos; Pontes combinadas (`Alvorada Dupla`) podem mostrar os dois heróis em pose de dupla.
- **`D7`:** `opt_v1_manutencao` (Ato 1 de Voltéria) concede `LoanChoice(FORNALHA_AZUL, FIO_CONDUTOR)` sem luta.
- **`PB-1..PB-6`:** `bridge-7-elo-janela` no Presente clássico, `bridge-8-utilidade` em Voltéria e `5.0-J.4`, protegendo o parceiro humano com mesmo peso que a si mesmo (`PB-5` A); `P16` mantida adiada.
- **`PN-3` e `PN-4`:** seed aleatória positiva persistida em novas jornadas sem código digitado (`defaultRandomSeed()`); layout de Prova e oferta de bênção travados pela seed mesmo para provedor futuro.
- **`CE-1..CE-15`:** regras da `5.0-J.4` (Inspiração 1/herói, `MultiHit` com transbordo, bônus fixo só no principal) e contrato futuro do **Teo** na `0.8.0` aprovados.

---

## 3. Pendências Abertas (`docs/ROADMAP.md`)

| ID | Área | Estado atual e o que falta |
|---|---|---|
| **P7 / P34** | Play Console & Playtest | Publicar `.aab` build `70` (`0.7.0-beta.22`) no **Teste fechado - Alpha**, validar atualização via Play Store com save anterior e colher playtest humano da build `70`. |
| **P37** | Desempenho (60 fps) | Otimizações do Bloco C já validadas no Galaxy S25 Ultra (`87–113 fps`, `gfxinfo p95 19 ms`, pico de `249–258 ms` ao montar Turno 2 no auto-avanço). **Falta:** medir em **aparelho Android intermediário** (orçamento `16,7 ms`). |
| **P33** | Áudio | `AudioFullCoverageTest` validou 28 clipes e 5 trilhas no S25 Ultra sem erros no `logcat`. **Falta:** escuta humana das narrações/Voltéria/transições e medição em intermediário. |
| **P35** | Leitura/picos | Observar outros encontros, aparelhos intermediários e jogadores novos na build `70`. |
| **P28** | Arte Solvarra | `Ponte de Geada` já entrou na build `70`. Restam em Solvarra apenas as variantes **Prata e Ouro de `Golpe de Forja`** (`golpe_de_forja_bronze.png` já aprovada no staging; processar com `scripts/art/process_batch_b.py --golpe-de-forja`). |
| **P10** | Arte Voltéria | Substituir 5 fundos `414×623` (`arena_volteria_*.webp`) por `1080×1920`, 4 inimigos (+ 4 poses da Aurora) e 13 cartas de Voltéria via `scripts/art/process_batch_b.py` após geração no Flow/IA. |
| **P5** | Economia Presente | No `5.0-J.2`, `r(Presente) = 0,346` (`P = 90`, `C = 260`), encostado no teto `0,35` — vigiar para não quebrar `AchievementCatalogueTest`. |
| **P6** | Compatibilidade de save | Não voltar para APK anterior após jogar versão mais nova (apaga Códex na próxima gravação). |
| **P13 / P25** | Documentação × Código | Alinhar divergências históricas entre `eras-e-economia-0.6.md` / `cartas-mundos-0.6.md` e o catálogo real (desconto 1ª compra só no Presente; Voltéria com 13 cartas/`520 ◆`; "Brasa 30%" vs passiva do Rhen; Gaiola cortando Carga desde Bronze). |
| **P14** | Teste de regressão | Fixar hash de `currentValidatedScene` em alguns estados contra regressões na prévia de cenas. |
| **P16** | Bot (`bridge-8-utilidade`) | Utilidade ainda não pontua Centelhas/fusões futuras abertas por ordem de jogada ou promoção (adiada após Bloco D; requer medição antes de mexer). |
| **P20–P24** | Simulação Voltéria (`5.0-J.2`) | Perfil `NOVATO` (`PlayerProfiles.kt`) lê `baseDamage` sem `delayedDamage` (prejudica `Sentença em Contagem`), `bot+bot` tem `0%` de derrota na Aurora (reduz poder de discriminação), marca "pouco uso" é razão `C/A`, e `nov+bot` tem recusas de Ponte por célula. |
| **P26 / P27** | Evidências e Build | ~390 MB de evidências da Etapa 9 a triar pelo autor; `SIDEGRADE_HEAP` opt-in em `android/core/build.gradle.kts` para rodar as 312k+ jornadas. |

---

## 4. Horizonte das Próximas Versões

- **Restante da `0.7.0`:** Passado *Era do Molde*, Fenda entre eras dentro da jornada e protocolo remoto 4 com sala `J.3` e Crônica transmitida.
- **Planejada `0.8.0`:** Terceiro herói **Teo** (contrato escrito em `docs/prompts-0.8.0/etapa-1-teo.md`) e **Maia**; `HeroId` evoluindo para assento; primeiro bump de schema do save com migração.
- **Futuro (`F`):** Mestre de IA conectado no servidor, cobrança real (Play Billing/Pix), cosméticos e anúncio opcional *"Pista do Sino"*.

# Evidências `0.8.0-beta.2` (`versionCode 72`) — Onda 1 + Onda 2

Data: `2026-12-26`  
Tag alvo: `v0.8.0-beta.2`

## Artefatos compilados e assinados

| Artefato | Tamanho (bytes) | SHA-256 |
| --- | ---: | --- |
| `ressonancia-0.8.0-beta.2-debug.apk` | `64798896` | `46a648ade991d75ec64188c5577ffeb6e0fbed76f1c2936df7efab015b75758b` |
| `ressonancia-0.8.0-beta.2-release.apk` | `49882989` | `1ce47c63f881f6dd9213fb66c1f9c35496b7b05e65a16e5d4ec4b19f1a426492` |
| `ressonancia-0.8.0-beta.2-release.aab` | `53447581` | `360aee1fd22a99eb1b0168c7a18b62c06659c2a74a821e36e1ca64927349a009` |

Cópias locais:
- `entregas/` (APKs, AAB e arquivos `.sha256`; os binários são ignorados pelo Git e anexados na GitHub Release `v0.8.0-beta.2`).
- `.tooling/release-0.8.0-beta.2/` (cópia local preservada).

## O que entrou na `0.8.0-beta.2`

- **Google Play Billing real (`play-billing-ktx 7.1.1`)**: `PlayBillingGateway.kt`, permissão `INTERNET`, regras ProGuard, ciclo de vida conectado em `MainActivity` / `RessonanciaViewModel` e verificação server-side via `GooglePlayPurchaseVerifier` (Play Developer API v3 em `Wave2Service.kt`, ativado automaticamente com `GOOGLE_PLAY_API_ACCESS_TOKEN`; sem credencial responde `503 BILLING_NOT_CONFIGURED`).
- **Unificação de `VictoryProgress` no perfil e nuvem**: persistido em `CollectionProfile`, mesclado por união em `CloudProfilePayload` / `CloudProfileMerger` e sincronizado por `ProfileEconomy` / `RessonanciaViewModel`.
- **Narração da bênção de Voltéria**: `narr_v_bencao.ogg` (5,8 s, gerado localmente via Kokoro) integrado ao `NarrationAssets.kt` (total: 29 clipes) e `JourneyNarration.kt`.
- **Política de Privacidade e diálogo Sobre/Privacidade**: `entregas/play-store-0.8.0/PRIVACIDADE.html` (espelhado em `play-store-0.7.0/PRIVACIDADE.html`) e `AboutAndPrivacyDialog.kt` atualizados para offline-first + `INTERNET` opcional (Cloud Save / Play Billing / ECA Digital Lei 15.211/2025, zero gacha).
- **Correções de layout e release encontradas no aparelho físico**:
  - `HomeHubScreen.kt` (`HubBottomBar`): `Box(Modifier.fillMaxSize())` trocado por `Modifier.fillMaxWidth().heightIn(min = 36.dp)` para impedir que a barra inferior colapsasse o conteúdo das 5 abas a `0 dp`.
  - `HomeAndAdventureScreens.kt` (`MoreScreen`): botão `Treinar combos` mantido acessível também em release (sem o rótulo de protótipo `"Cenários de teste"`).

## Verificação automatizada (JVM + Lint + Build)

- `:core:test`: **134 suítes, 835 testes, 820 aprovados, 0 falhas, 0 erros, 15 opt-in ignorados** (18/18 goldens preservados).
- `:server:test`: **9 suítes, 54/54 aprovados** (inclui mock HTTP local do `GooglePlayPurchaseVerifier`).
- `:app:testDebugUnitTest`: **78 suítes, 535/535 aprovados** (inclui `VfxStyleGuardrailTest`, `ReleaseSerializationSmokeTest`, `Wave1AppRegressionTest`, `Wave2AppTest`).
- `:app:lintDebug`: **0 erros, 39 avisos**.
- `:app:lintRelease`: **0 erros, 28 avisos**.
- `:app:assembleDebug`, `:app:assembleRelease` (R8 + resource shrinking + assinado), `:app:bundleRelease` (R8 + assinado) e `:app:assembleDebugAndroidTest`: **BUILD SUCCESSFUL**.

## Verificação em aparelho físico — Galaxy `SM-S926B` (`192.168.15.9:37479`, Android 17)

- Instalação via `adb install -r -t`: debug e `androidTest` instalados com `Success`.
- `Wave1And2HubUiTest` em `font_scale = 1.0`: **3/3 aprovados** (`hubTabsRenderAndCaptureScreenshots`, `rewardRitualAndRiftSetupRenderCleanly`, `riftSetupBannerRendersCleanly`).
- `Wave1And2HubUiTest` em `font_scale = 1.5`: **3/3 aprovados** (`18,623 s`); `font_scale` restaurado para `1.0` ao final.
- `PreCombatScreensFitTest`: **11/12 aprovados** — `moreInReleaseHidesRemoteAndDebugToolsAndKeepsFeedbackExportWithoutScrolling` agora **passa**. Falha remanescente pré-existente: `moreFitsWithoutScrolling` em **debug** (`more-scroll` rola `176,0 px` em 360×640 dp por causa dos 5 switches de teste com alvo ≥ 48 dp).
- Cold-launch real (`MainActivity` via `am start`): **0 erros em `AndroidRuntime:E`**, 0 crashes/ANRs.

### Inspeção visual das capturas (`entregas/evidencias-0.8.0/aparelho/`)

Todas as 8 capturas PNG foram abertas e inspecionadas:
1. `live_launch_hub.png`: cold-launch do Hub Taverna Viva com cabeçalho persistente, Escada da Fenda, `Nova jornada · Solvarra`, `Voltéria · Era Futura`, `Diário`, `Coleção e loja` e barra de 5 abas nítida e sem cortes.
2. `wave_hub_play.png`: aba Jogar com Fendas `F1–F4` liberadas, `F5–F8` bloqueadas, última nota `S`, molduras pintadas Solvarra.
3. `wave_hub_heroes.png`: Rhen e Ilsa com retratos, barras de maestria, campo de preset + `Salvar`, desbloqueio de slot extra e cosméticos equipados.
4. `wave_hub_shop_official.png`: aba Loja › Oficial rolada até o rodapé exibindo os 4 produtos Play Billing (Passe do Elo · Trilha Dourada, Clube do Super Narrador, Pacote de Boas-Vindas, Acesso Definitivo · Voltéria), aviso ECA Digital, toggle de confirmação parental e botão `Restaurar compras da Google Play`, sem cortes nem sobreposição.
5. `wave_hub_missions.png`: Desafio Diário `Coro da Forja`, Vigília do Elo (D1–D7), Contratos Diários com barras de progresso e prévia do Passe do Elo Permanente.
6. `wave_hub_chronicle.png`: Crônica com ciclos concluídos, painel `Nuvem & Relógio Confiável`, `Sincronizar`, `Atualizar hora`, `Abrir Códex` e `Diário`.
7. `wave_reward_ritual.png`: overlay de recompensa `Nota S!` (`+45 Cinzas`) com selo pintado e botão `Avançar`.
8. `wave_setup_rift.png`: tela de configuração com banner `Escada da Fenda · Fenda III · Cicatriz` bem legível.

## Pendências externas manuais (exigem credenciais do autor)

1. Alterar conta Google Play Console de `"Não comerciante"` para `"Comerciante"`.
2. Cadastrar os SKUs oficiais na Play Console (`BillingProductCatalogue`) e testar compra em faixa interna com testador licenciado.
3. Publicar `entregas/play-store-0.8.0/PRIVACIDADE.html` no endereço HTTPS público da política de privacidade.
4. Subir `RemoteServer`/`Wave2Service` em servidor HTTPS público com a variável `GOOGLE_PLAY_API_ACCESS_TOKEN` para validação de recibos em produção.
5. Subir o AAB `ressonancia-0.8.0-beta.2-release.aab` na faixa de teste da Play Console quando pronto.

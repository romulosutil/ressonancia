# 0.7.0 · D3 — Artes novas das 15 cartas provisórias e `0.7.0-beta.2` (`versionCode 50`)

Data: 25/11/2026. Contrato: [`docs/prompts-0.7.0/alpha-d3-artes-flow-beta2.md`](../../docs/prompts-0.7.0/alpha-d3-artes-flow-beta2.md). Mapa e folha de contato: [`entregas/arte-flow-0.7.0/MAPA.md`](../arte-flow-0.7.0/MAPA.md) e [`MAPA-folha.png`](../arte-flow-0.7.0/MAPA-folha.png).

## 1. O que aconteceu com o Flow

1. **Inventário das duas coleções** (navegador do T3 logado na conta do autor, projeto `39505b15-…`): coleção **Rhen** com 18 imagens e **Ilsa** com 15. Todas foram baixadas em 2K (`1536×2752`, a maior resolução da conta) e em 1K "tamanho original" (`768×1376`), com o nome que o Flow dá e o prompt de cada uma, em `entregas/arte-flow-0.7.0/originais/{rhen,ilsa}/`.
2. **Nenhuma imagem era das 15 cartas provisórias.** 21 já estavam no jogo (conferido numericamente contra os drawables: diferença média ≤ 9,6 contra ≥ 33 da segunda carta mais parecida), 8 eram folhas de modelo, 3 eram tentativas recusadas (2 com o poder saindo das mãos, contra a decisão D "toda técnica do Rhen nasce da espada"; 1 variante da lança) e 1 era ambígua (`eeb930e7`, aparo com a espada). O resto do projeto só tem sprites, fundos e referências.
3. **Pergunta ao autor**, como manda o contrato. Resposta (25/11/2026): **"Construa vc, já que está aí"** e **usar a `eeb930e7` na Guarda Larga**. A ordem do contrato "não gere imagens novas" foi substituída por essa decisão do autor.
4. **Geração das outras 14** no mesmo projeto do Flow (Nano Banana 2.1, 3:4, 3 variantes, 0 créditos), com as 3 folhas de modelo do herói anexadas em cada geração. Prompts: os v4 do painel de aprovação para as 9 técnicas e prompts novos, no mesmo molde, para as 5 cartas do kit base (não havia prompt delas). Todos em `entregas/arte-flow-0.7.0/prompts-d3/`, e o prompt gravado no histórico do Flow foi conferido contra o arquivo para cada escolhida (14/14 iguais).
5. **Escolha** de 1 em 3 por carta (herói fiel, gesto legível, sem texto nem moldura, alvo inteiro, leitura a 360 dp). Motivos e recusadas no MAPA. Originais em `originais/geradas-d3/` (2K `1792×2400` + 1K + prompts + as 42 variantes).

Nenhuma imagem veio de fora do Flow. Voltéria (P10) não tem arte no Flow e ficou fora.

## 2. Processamento

Recorte na largura toda, faixa 7:9 (`y=48` nas geradas; `y=200` na Guarda Larga, para manter espiral, rosto e mãos), redução para `840×1080` (LANCZOS, sem upscale), JPEG sRGB q≈88 sem metadados, em `android/app/src/main/res/drawable-nodpi/art_<id>.jpg`:

| Carta | Arquivo | Bytes |
|---|---|---|
| Golpe de Forja | `art_golpe_de_forja.jpg` | 186.237 |
| Muralha Rubra | `art_muralha_rubra.jpg` | 201.639 |
| Clamor da Forja | `art_clamor_da_forja.jpg` | 209.829 |
| Agulha de Cristal | `art_agulha_de_cristal.jpg` | 155.688 |
| Elo de Ressonância | `art_elo_de_ressonancia.jpg` | 162.901 |
| Corte do Ogro | `art_corte_do_ogro.jpg` | 242.512 |
| Guarda Larga | `art_guarda_larga.jpg` | 252.229 |
| Lâmina de Ferro Negro | `art_lamina_de_ferro_negro.jpg` | 215.881 |
| Cruz do Amanhecer | `art_cruz_do_amanhecer.jpg` | 176.858 |
| Dragão do Crepúsculo | `art_dragao_do_crepusculo.jpg` | 201.197 |
| Transmutação de Batalha | `art_transmutacao_de_batalha.jpg` | 197.765 |
| Guardião Rubi | `art_guardiao_rubi.jpg` | 190.254 |
| Muralha Alquímica | `art_muralha_alquimica.jpg` | 215.726 |
| Pacto Antigo | `art_pacto_antigo.jpg` | 164.489 |
| Troca Equivalente | `art_troca_equivalente.jpg` | 201.223 (q=90 para ficar acima de 150 KB) |

Todas na faixa 150–265 KB das 8 finais.

## 3. Código (só apresentação)

- `WorldVisualAssets.kt`: `cardArtRes` liga as 15 cartas às artes novas e `isProvisionalArt` deixa de marcá-las. Seguem provisórias só `BIGORNA_FIRME`, `RUNA_DA_FISSURA`, `PONTE_DE_GEADA` e as 13 técnicas de Voltéria (P10).
- `TechniquesJ4ViewModelTest`: a conta "10 técnicas provisórias" virou "as 18 técnicas com arte final".
- Novo `CardArtAssetsTest` (4 testes): as 15 não são provisórias; cada uma tem drawable `art_<id>` que existe em `R.drawable`; nenhuma outra carta usa o mesmo drawable; toda carta com arte final tem arquivo próprio de `840×1080` (lido do cabeçalho JPEG).
- **Correção fora da arte:** `EntitlementsAndPurchaseTest.storeAndSubscriptionAreNeverCreated` (`core`) falhava porque o comentário de `AppLinks.kt`, criado na D1 (25/11, 08:09), citava `FICHA-PLAY-STORE.md`, e a palavra `STORE` é proibida no código fora de `Entitlement.kt`. A D1 não rodou a bateria de `core`. O comentário passou a citar só a pasta `entregas/play-store-0.7.0/`.
- Nada mudou em regras, números, catálogo, bot, ruleset, preços ou cartas à venda.
- **Onde a arte aparece:** Coleção (kit base e Técnicas, que é também a loja), montagem de baralho, mão no combate e cenas que usam `cardArtRes`. O cut-in da técnica mostra só o nome, sem arte.

## 4. Versão

`android/app/build.gradle.kts`: `versionCode = 50`, `versionName = "0.7.0-beta.2"`. Notas pt-BR (378 caracteres) na seção nova da [`FICHA-PLAY-STORE.md`](../play-store-0.7.0/FICHA-PLAY-STORE.md).

## 5. Verificação

Bateria única com `--rerun-tasks` (`.\android\gradlew.bat -p android :core:test :server:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:lintRelease :app:assembleDebug :app:assembleRelease :app:bundleRelease :app:assembleDebugAndroidTest --rerun-tasks`, JDK de `.tooling`): **`BUILD SUCCESSFUL` em 7m 22s, 156/156 tarefas executadas.** Log em `scripts/build-0.7.0-d3-full.log`.

| Módulo | Testes | Falhas | Ignorados | Suítes | Base (Etapa C) |
|---|---|---|---|---|---|
| `core` | 697 | 0 | 7 (harnesses opt-in) | 108 | 697 |
| `server` | 51 | 0 | 0 | 8 | 51 |
| `app` | 360 | 0 | 0 | 52 | 354 (+2 `AppLinksTest` da D1, +4 `CardArtAssetsTest`) |

- `lintRelease` **0 erros** (21 avisos) e `lintDebug` **0 erros** (28 avisos). Nenhum aviso nos arquivos mexidos: são `GradleDependency`, `AndroidGradlePluginVersion`, `VectorPath`, `IconXmlAndPng`, `DiscouragedApi` e `LockedOrientationActivity`, os mesmos da D1.
- **Goldens: 18/18 idênticos** (SHA-256 de `android/core/src/test/resources/digests/*.txt` antes e depois da bateria).
- **`app-release.aab` `50 (0.7.0-beta.2)`** assinado com a chave de upload (`CN=Ressonancia Studio`, certificado SHA-256 `DC:B6:54:A9:…:73:6B:CF`, o mesmo da `versionCode 49`); `jarsigner -verify` → **`jar verified.`** (com o aviso PKIX normal de certificado autoassinado). `aapt2` confirma `versionCode='50' versionName='0.7.0-beta.2'`, `targetSdk 36`.

| Artefato (`android/app/build/outputs/`) | Bytes | SHA-256 |
|---|---|---|
| `bundle/release/app-release.aab` | 37.170.797 | `A7BCB82B8FE3D2B9D365FB7F0AA2862A2E575B0C576999BC3B7469718AD5846E` |
| `apk/release/app-release.apk` | 34.387.192 | `9B19AD2869E77865BBAA811BFCD3B70446D4B274AC0F5EB0F43D03F47A09863A` |
| `apk/debug/app-debug.apk` | 48.237.579 | `E9761EA5BFE08A97431FECBCD7492E48D05D391B78531053E51F28ABF5A5B62A` |

Diferença do `.aab` em relação à `versionCode 49` (34.193.190 bytes): **+2.977.607 bytes** (as 15 ilustrações novas, ~3,0 MB).

Os artefatos ficam em `android/app/build/outputs/`, fora de `entregas/`. Nada foi enviado à Play Console (é da D5).

## 6. Visto no app

Emulador local `ressonancia_api35` (API 35, `720×1280` a 320 dpi = **360 dp** de largura), subiu de primeira desta vez. Instalado o `app-debug.apk` (`br.com.ressonancia.game.debug`, `dumpsys`: `versionName=0.7.0-beta.2`, `versionCode=50`). Capturas em [`etapa-d3-arte/`](etapa-d3-arte/):

| Arquivo | O que mostra |
|---|---|
| `01-colecao-rhen-kit-base.png` | Coleção → Rhen: Golpe de Forja, Muralha Rubra e Clamor da Forja com arte nova |
| `02-colecao-tecnicas-rhen.png` | Técnicas de Rhen: Cruz do Amanhecer e Guarda Larga novas, ao lado do Gatilho Contínuo |
| `03-colecao-tecnicas-grande-rota.png` | Grande Rota: Corte do Ogro e Lâmina de Ferro Negro novos |
| `04-colecao-tecnicas-ilsa-invocacoes.png` | Invocações: Dragão do Crepúsculo, Guardião Rubi e Pacto Antigo |
| `05-colecao-tecnicas-ilsa-alquimia.png` | Alquimia: Transmutação de Batalha, Muralha Alquímica e Troca Equivalente |
| `06-colecao-ilsa-kit-base.png` | Coleção → Ilsa: Agulha de Cristal e Elo de Ressonância |
| `07-montar-deck-rhen.png` | Montagem do baralho com o kit base novo |
| `08-combate-mao-rhen.png` | Primeiro combate (Ato 1, 2 Eco-Lobos), mão do Rhen com Clamor, Muralha e Golpe novos |

**Não** foi executado em aparelho físico nem pela Play Store. Não foi jogada uma partida inteira: o combate foi aberto até a mão, sem resolver turnos.

## 7. Cartas que seguem provisórias

Das 15 da P28: **nenhuma**. Fora do escopo seguem provisórias as 3 antigas (`BIGORNA_FIRME`, `RUNA_DA_FISSURA`, `PONTE_DE_GEADA`) e as 13 de Voltéria (P10).

## 8. Para o autor

- Aprovar ou trocar as 14 artes geradas pela folha `MAPA-folha.png` (as recusadas estão no Flow e em `originais/geradas-d3/variantes-1k/`; trocar é só reprocessar outro original).
- As 5 cartas do kit base não tinham prompt aprovado; os prompts usados estão em `prompts-d3/` (Golpe de Forja como golpe de forja no escudo, Muralha Rubra como muralha de brasas que atrai os inimigos, Clamor da Forja como brasas da lâmina na bigorna até o aliado, Agulha de Cristal como uma agulha reta e Elo de Ressonância como anéis de ressonância até o aliado).
- Os prompts originais da coleção citam obras e personagens de anime; isso ficou só nos arquivos internos de prompt, nunca em nome de arquivo, texto do app ou commit.

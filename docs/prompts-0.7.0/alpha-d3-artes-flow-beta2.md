# D3 — Artes novas do Flow nas 15 cartas provisórias e `0.7.0-beta.2` (`versionCode 50`)

Projeto: `C:\Users\sutil\dev\Pessoal\rpg-coop`. É um jogo Android em Kotlin com Compose. O autor gerou no **Google Flow** as imagens das cartas novas de Rhen e Ilsa, mas **nenhuma entrou no jogo**. O autor jogou e não viu as cartas novas. Sua tarefa é colocá-las no app e gerar o build `0.7.0-beta.2` que vai para os testadores.

Leia antes: `AGENTS.md`, `README.md`, `docs/ROADMAP.md` (pendências P28 e P10, linhas 1, B e C da 0.7.0), `docs/arte-cartas-anime.md`, `docs/cartas-base-e-estilos.md` §12, `direcao_de_arte.md`, `entregas/evidencias-0.7.0/etapa-1-relatorio.md` (o Passo 5a mostra como as 8 artes finais foram recortadas) e `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/WorldVisualAssets.kt` (`cardArtRes` e `isProvisionalArt`, por volta das linhas 150–220).

## As 15 cartas que ainda usam arte provisória (P28)

Hoje elas reaproveitam a arte de outra carta, conforme `WorldVisualAssets.kt:180-203`. Confira o herói dono de cada uma no catálogo central.

- **Kit base do `5.0-J.4` (5):** `GOLPE_DE_FORJA`, `MURALHA_RUBRA`, `CLAMOR_DA_FORJA`, `AGULHA_DE_CRISTAL`, `ELO_DE_RESSONANCIA`
- **Técnicas (10):** `CORTE_DO_OGRO`, `GUARDA_LARGA`, `LAMINA_DE_FERRO_NEGRO`, `CRUZ_DO_AMANHECER`, `DRAGAO_DO_CREPUSCULO`, `TRANSMUTACAO_DE_BATALHA`, `GUARDIAO_RUBI`, `MURALHA_ALQUIMICA`, `PACTO_ANTIGO`, `TROCA_EQUIVALENTE`

As cartas de Voltéria (P10) ficam **fora** desta etapa, a menos que o Flow traga arte delas. Nesse caso, registre e pergunte ao autor.

## Passos

1. **Baixar os originais** das duas coleções do Flow, no navegador logado na conta do autor:
   - https://flow.google.com/project/39505b15-ecbc-46dd-8bd6-bf031987e770/collection/96e51c02-89fd-42a9-a7b4-c42c1b049df2
   - https://flow.google.com/project/39505b15-ecbc-46dd-8bd6-bf031987e770/collection/bd13bf50-643d-403d-99d1-0e55f8c90ffa

   Baixe cada imagem na **resolução máxima** para `entregas/arte-flow-0.7.0/originais/<coleção>/`, sem renomear o original, e guarde o **prompt** que o Flow mostra para cada imagem. Se não tiver acesso ao Flow, **pare e peça ao autor** para baixar as imagens para essa pasta. Não gere imagens novas e não use imagens de outro lugar.
2. **Identificar a carta de cada imagem.** Crie `entregas/arte-flow-0.7.0/MAPA.md` com a tabela: arquivo original → `CardAbilityId` → herói → evidência (trecho do prompt ou nome) → variante escolhida e motivo.
   - Quando houver várias variantes da mesma carta, escolha pelos critérios da direção de arte:
     - herói **igual** à folha de modelo (mesma roupa, cabelo e arma; a memória do projeto diz "herói sempre igual");
     - técnica com hype e gesto de anime, sem citar nenhuma obra;
     - sem texto, logo ou marca d'água;
     - mãos e rosto corretos;
     - boa leitura a 360 dp.
   - Se a carta for ambígua, ou se uma imagem parecer substituir uma das 8 artes finais que já existem, **não decida sozinho**. Liste o caso para o autor.
   - Gere uma **folha de contato** (`MAPA-folha.png`) com cada carta, a variante escolhida e as recusadas, para o autor aprovar de uma olhada.
3. **Processar.** Recorte em **840×1080 (7:9)** mantendo o gesto central, em JPG sRGB com qualidade de cerca de 88, sem metadados, na faixa de tamanho das 8 finais (150–265 KB). Salve como `android/app/src/main/res/drawable-nodpi/art_<id_em_snake>.jpg`, seguindo o padrão `art_gatilho_continuo.jpg`. Siga o mesmo processo do Passo 5a da Etapa 1, sem esticar nem fazer upscale artificial.
4. **Código** (só apresentação: sem mexer em regra, números, catálogo, bot nem goldens):
   - Ligue cada carta à arte nova em `cardArtRes` e tire-a de `isProvisionalArt`.
   - Procure com `rg "isProvisionalArt|art_"` os testes que contam cartas provisórias e atualize esses testes.
   - Crie ou estenda um teste que garanta:
     - toda carta com arte nova tem drawable **próprio e único**;
     - nenhuma das 15 cartas resolvidas segue marcada como provisória;
     - o nome do recurso existe.
   - Confira onde a arte aparece: Coleção → Técnicas, montagem de baralho, loja, cut-in da técnica e mão no combate.
   - Carta sem arte no Flow segue provisória e é listada no relatório.
5. **Versão.** Em `android/app/build.gradle.kts`, use `versionCode = 50` e `versionName = "0.7.0-beta.2"`. Escreva as notas da versão pt-BR (no máximo 500 caracteres) na `FICHA-PLAY-STORE.md`, numa seção nova `0.7.0-beta.2`.
6. **Verificar** (Gradle do projeto, `.\android\gradlew.bat -p android ...`, com o JDK em `.tooling`):
   - Bateria **completa com `--rerun-tasks`**: `core`, `server` e `app`. Base da Etapa C: `core` 697, `server` 51, `app` 354, 0 falhas.
   - `lintRelease` e `lintDebug` com 0 erros.
   - **18/18 goldens idênticos**. Arte não mexe no motor. Se algum golden mudou, pare.
   - `:app:bundleRelease` assinado. As credenciais já estão em `android/local.properties`. **Não as imprima.**
   - `jarsigner -verify` com `jar verified.`.
   - SHA-256 e tamanho do `.aab`, mais a diferença em relação à `versionCode 49` (34.193.190 bytes).
   - **Ver a arte no app**: instale o `debug` no emulador (`scripts/start-emulator.ps1`) ou num aparelho e capture a Coleção → Técnicas e um combate em 360 dp com as cartas novas. Salve em `entregas/evidencias-0.7.0/etapa-d3-arte/`. Se não conseguir executar, escreva isso com todas as letras.
7. **Relatório** em `entregas/evidencias-0.7.0/etapa-d3-relatorio.md`: cartas resolvidas, cartas que seguem provisórias, testes por módulo, hashes, e o que foi compilado, instalado e visto.
8. **Roadmap e mapa** (obrigatório, porque esta etapa muda `android/*/src`):
   - `docs/ROADMAP.md`: nova linha **D3** na tabela da 0.7.0, P28 atualizada (fechada ou com o que resta), resultado com testes por módulo, data e o que foi ou não visto em aparelho, e "Última atualização". Não marque ✅ o que só foi conferido em documento.
   - Floorplan: `.\scripts\floorplan.ps1 refresh`, depois `describe` dos arquivos novos ou marcados (descrições em português, para leitor não técnico), `android/floorplan/recent-work.json` com o que mudou e por quê, e `build`. Use sempre o script.

## Não faça

- Não envie nada à Play Console. Isso é da D5.
- Não mude números, regras, cartas à venda, preços ou ruleset.
- Não use nomes de franquias ou animes em nomes de arquivo, textos ou commits.
- Não coloque `.jks` ou senhas no repositório.

## Pronto quando

- As cartas resolvidas aparecem no app com arte própria, com captura como prova.
- A bateria está verde e os goldens estão idênticos.
- O `app-release.aab` `50 (0.7.0-beta.2)` está assinado e verificado.
- O MAPA e a folha de contato estão prontos para o autor aprovar.
- Roadmap e Floorplan estão atualizados.

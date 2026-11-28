# E1 — Uma arte por nível (Bronze, Prata e Ouro) e `0.7.0-beta.3` (`versionCode 51`)

Esta etapa chega aos testadores como atualização do teste fechado, e atualizações não zeram os 14 dias.

## Rodando junto com a D5b

A [D5b](alpha-d5b-submeter-alpha.md) pode estar enviando o `versionCode 50` ao mesmo tempo. Siga estas regras para não atrapalhar uma à outra:
- O `.aab` 50 aprovado pela D4 está congelado em `.tooling\d5-envio-50\`, com SHA-256 `52D43A31…A818A`. **Nunca mexa nessa pasta.** Pode gerar builds à vontade em `android/app/build/`.
- **Logo no começo**, crie `.claude/roadmap-hold` com o motivo ("E1 em curso: arte por nível, beta.3"), para o hook do roadmap não travar a sessão da D5b enquanto você edita `android/*/src`. Apague o arquivo ao fechar a etapa, depois de atualizar roadmap e Floorplan.
- **S25 Ultra:** só use o celular depois que existir `.tooling\d5-envio-50\CELULAR-LIBERADO.txt`. No celular haverá o `br.com.ressonancia.game` **instalado pela Play**, que é assinado pelo Google. **Não desinstale esse pacote e não instale por cima dele** a versão assinada com a chave de upload: a assinatura é outra, e o save do autor se perderia. No celular, teste a arte por nível com o **debug** (`br.com.ressonancia.game.debug`). Faça a atualização 50 → 51 do release **só no emulador**. A 51 de verdade chega ao celular depois, pela Play.
- No `docs/ROADMAP.md` e na `FICHA-PLAY-STORE.md`, **releia o arquivo logo antes de cada edição** e mexa só na linha E1, na P28 (acrescentando, sem apagar o que a D5b escrever) e na seção `0.7.0-beta.3`.
- Não envie nada à Play enquanto a D5b não tiver registrado o envio do 50 no roadmap.

Projeto: `C:\Users\sutil\dev\Pessoal\rpg-coop`. Jogo Android em Kotlin com Compose. Leia antes:
- `AGENTS.md`, `README.md` e `docs/ROADMAP.md` (linhas D3, D4 e D5, P28 e P10)
- `docs/arte-cartas-anime.md`, `docs/cartas-base-e-estilos.md` §12 e `direcao_de_arte.md`
- `entregas/arte-flow-0.7.0/MAPA.md` e `MAPA-folha.png`
- `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/WorldVisualAssets.kt` (`cardArtRes`, `isProvisionalArt`)

## Decisão do autor (26/11/2026)

O autor aprovou as 15 artes da D3 e quer usar também as variantes que sobraram, como **uma arte por nível**: quando a carta é promovida no combate (Bronze → Prata → Ouro), a ilustração muda junto. O objetivo é dar "hype" à promoção, que é o centro da cooperação pelo Elo.

## Material disponível

- `entregas/arte-flow-0.7.0/originais/geradas-d3/` tem as 3 variantes de cada uma das **14** cartas geradas na D3: a escolhida, que está no jogo, e 2 recusadas, com IDs no MAPA. Em `variantes-1k/` estão as 42 imagens em 1K, e na pasta principal as 2K. Se faltar o 2K de alguma variante, baixe do Flow, do mesmo projeto `39505b15-…`, na conta do autor.
- A Guarda Larga tem só 1 imagem (`eeb930e7`).
- As 3 imagens antigas das coleções:
  - a variante da Lança de Cristal (`c5178a28`), que pode servir de nível;
  - as 2 tentativas antigas da Onda do Sol Nascente (poder saindo das mãos, espada embainhada). Elas **ficam recusadas** pela decisão D, "toda técnica do Rhen nasce da espada". Só use se o autor revogar a decisão por escrito.

## Passos

1. **Distribuir as variantes por nível.** Para cada carta, monte a escada **Bronze < Prata < Ouro**, do gesto mais contido ao mais espetacular: mais energia, alvo maior e enquadramento mais dramático. Regra: a arte de hoje fica no nível em que melhor se encaixa. Registre a escolha e o motivo numa seção nova do `MAPA.md` ("Arte por nível").
2. **Corrigir ou regerar as variantes com defeito.** O MAPA aponta, por exemplo, faixa preta no topo, mão ou escudo cortado na borda, asa cortada, estrela no círculo e herói sem o casaco.
   - Defeito que um recorte resolve: só recorte.
   - Defeito que não se resolve assim: gere de novo no Flow, com o **mesmo prompt** de `prompts-d3/` mais uma linha de nível ("tier Prata: …" / "tier Ouro: …") e as 3 folhas de modelo do herói anexadas, como na D3.
   - Use o herói **sempre igual** à folha de modelo, sem texto, moldura nem marca d'água, sem nome de obra ou franquia, e com boa leitura a 360 dp.
   - Gere uma **folha de contato** `MAPA-niveis.png`, com cada carta e seus 3 níveis lado a lado, e **peça a aprovação do autor antes de integrar**.
3. **Processar.** Use o mesmo padrão da D3: 840×1080, JPG de qualidade ≈ 88, sem metadados, de 150 a 265 KB. Nomeie como `art_<id>.jpg` (o atual, que vale para qualquer nível sem arte própria), `art_<id>_prata.jpg` e `art_<id>_ouro.jpg`. Se algum ficar de fora, explique no relatório. O total de `drawable-nodpi` sobe: meça o tamanho do `.aab` antes e depois. Se crescer mais de 8 MB, avise o autor.
4. **Código** (só apresentação: sem mudar regra, números, catálogo, bot nem goldens):
   - Troque `cardArtRes(abilityId)` por uma versão que receba o nível, por exemplo `cardArtRes(abilityId, rank)`. **Sem arte do nível, ela cai para a arte base.** Cartas sem variantes, como as do kit J.2 e as de Voltéria (P10), continuam iguais.
   - Use a arte do nível onde a carta aparece **com nível conhecido**: a mão e a Ponte no combate, a prévia, o detalhe da carta e o cut-in.
   - Na Coleção e na montagem de baralho, mostre a arte base. Se der, mostre também uma prévia dos 3 níveis no detalhe da carta.
   - **Promoção no combate:** quando a carta sobe de nível, a troca de arte acompanha a animação de promoção que já existe. Com movimento reduzido ou animações do sistema em 0, a troca é direta.
   - Testes:
     - estender `CardArtAssetsTest`: cada arte de nível existe, é **única** e cai para a base quando falta;
     - um teste de que a promoção muda o recurso mostrado;
     - os 18/18 goldens continuam **idênticos**.
5. **Versão.** `versionCode = 51`, `versionName = "0.7.0-beta.3"`. Escreva as notas pt-BR (no máximo 500 caracteres) numa seção `0.7.0-beta.3` da `FICHA-PLAY-STORE.md`.
6. **Verificar** com execução real:
   - bateria completa `--rerun-tasks` (`core`, `server`, `app`), `lintRelease`, `lintDebug` e 18/18 goldens;
   - `:app:bundleRelease` assinado, sem imprimir credenciais, e `jarsigner -verify`;
   - SHA-256 e tamanho.
   - No emulador API 36 (`ressonancia_api36`), com o release, **e** no S25 Ultra pelo ADB Wi-Fi, com o **debug**, conforme as regras acima: use `-s <serial>` em todo comando. Jogue uma luta em que uma carta seja promovida de Bronze para Prata (e para Ouro, se der) e capture o antes e o depois. Grave um vídeo curto (`screenrecord`) da promoção. Repita com fonte 1.5 e com animações em 0.
   - **No emulador**, instale o release 51 por cima do release 50, gerado a partir de `.tooling\d5-envio-50\app-release-50.aab` com o bundletool, e confira que o save continua.
   - Rode monkey com 1 semente, 10.000 eventos, abrindo o app pelo **launcher** (não por `am start -n`): sem crash nem ANR.
7. **Relatório** em `entregas/evidencias-0.7.0/etapa-e1-relatorio.md`, com capturas em `etapa-e1/`. Separe o que foi compilado, instalado, jogado em emulador e jogado em aparelho.
8. **Roadmap e mapa** (obrigatório, porque a etapa muda `android/*/src`):
   - `docs/ROADMAP.md`: linha **E1** na tabela da 0.7.0, P28 atualizada e "Última atualização".
   - Floorplan: `.\scripts\floorplan.ps1 refresh`, `describe` dos arquivos novos ou marcados (em português, para leitor não técnico), `android/floorplan/recent-work.json` e `build`.

## Não faça

- Não envie à Play Console. A subida da 51 para o teste interno e o Alpha fica para uma etapa de envio própria, no molde da D5b.
- Não mude regras, números, preços nem ruleset.
- Não use nomes de obras ou franquias em arquivos, textos ou commits.
- Não coloque `.jks` nem senhas no repositório.

## Pronto quando

- O autor aprovou a `MAPA-niveis.png`.
- As cartas trocam de arte ao serem promovidas, com captura e vídeo em emulador e no S25 Ultra.
- A bateria está verde e os goldens estão idênticos.
- O `.aab` `51 (0.7.0-beta.3)` está assinado e verificado.
- Roadmap e Floorplan estão atualizados.

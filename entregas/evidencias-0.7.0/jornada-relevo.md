# Jornada em relevo · integração das telas fora do combate

## APK debug e verificação local

A árvore compartilhada gerou [Ressonância 0.7.0-beta.18, build 66](../../.tooling/jornada-qa/ressonancia-jornada-relevo-debug.apk), com 57.220.512 bytes. O identificador é `br.com.ressonancia.game.debug`, com Android mínimo API 26 e alvo API 36. O `apksigner` verificou o esquema v2 com certificado Android Debug. SHA-256 `1774CC77D827F21A31968A39F62FC78C258F8E6A61118C3657C2BB4AAD521688`.

Para instalar em um Android autorizado via USB, use `adb -s SERIAL install -r .tooling/jornada-qa/ressonancia-jornada-relevo-debug.apk` na raiz do projeto.

O Gradle executou `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug` e `:app:assembleDebugAndroidTest` em 7 minutos. Foram 398 testes JVM aprovados no módulo app, zero falhas e zero ignorados. O lint encontrou zero erros e seis avisos no manifesto, em dois sprites do Eco-Lobo e nos ícones do launcher. A compilação final incluiu os fontes e os testes da frente paralela. [Log do build](../../.tooling/jornada-qa/entrega.log) · [Relatório de lint](../../.tooling/jornada-qa/build/app/reports/lint-results-debug.html)

No emulador API 26 dedicado, passaram os cinco testes de mapa, Canvas por software, empréstimo e privacidade a 360 × 640 dp com fonte 1,5× (49,878 s). Na mesma largura e altura, a 600 dpi (1350 × 2400 px), passaram os três casos de palavras inteiras no deck, legendas dos níveis e borda do botão de privacidade (41,438 s). [API 26](../../.tooling/jornada-qa/api26-tests.log) · [600 dpi](../../.tooling/jornada-qa/dpi600.log)

## Inspeção no emulador · 28 e 29 de novembro de 2026

[Comparativo de seis telas](jornada-relevo/comparativo.jpg) · [Capturas anteriores](jornada-relevo/antes) · [Capturas finais](jornada-relevo/depois)

| Tela | O que apareceu no comparativo |
|---|---|
| Mapa de Solvarra | O pergaminho mostra curvas de altitude, medalhões sombreados e metal na trilha percorrida. Os atos adiante continuam identificados na lista. |
| Mapa de Voltéria | As órbitas luminosas e a névoa aparecem atrás da travessia. O marcador segue a curva entre os atos. |
| Cena de ato | O céu da Estrada das Brasas e a silhueta do horizonte aparecem atrás do título. Ambas as escolhas estão visíveis no primeiro quadro. |
| Montar deck | Os três selos das cartas que combinam com Ilsa usam o azul do retrato dela. O selo da Ponte e a confirmação cabem na tela. |
| Coleção | Na primeira abertura da Muralha Rubra em fonte 1,5×, a versão anterior mostrava os efeitos por nível. A versão final exibe as três legendas e pinturas inteiras acima de Fechar, antes de qualquer rolagem. |
| Privacidade | Com fonte 1,5×, o texto do link cabe em duas linhas, com a borda inferior inteira e margem. O artigo rola acima do botão fixo. |

A suíte ampla do API 36 passou em **54 de 54 casos**, em 1.154,385 s. Foram 12 da Coleção e Deck, 4 de arte por nível, 12 de entrada e Mais, 6 de Jornada, 17 de rótulos e 3 casos direcionados de Códex e empréstimo. Essa rodada usou o APK intermediário. Durante a edição paralela, o pacote dessa rodada omitiu um teste de captura de combate que temporariamente não compilava. O build integrado e o pacote final de testes voltaram a incluir esse arquivo. [Suíte ampla](../../.tooling/jornada-qa/depois.log)

No APK final, o API 36 passou em mais **8 casos** de mapas, movimento reduzido, empréstimo e deck em 169,687 s. A Coleção e a Privacidade passaram nos **2 casos** com fonte 1,5× do sistema em 38,591 s. O deck passou nos **2 casos** a 600 dpi em 77,775 s. As suítes exercitaram escalas de texto 1,0, 1,3 e 1,5. [Mapas e deck](../../.tooling/jornada-qa/apk-final-mapas.log) · [Fonte do Android](../../.tooling/jornada-qa/apk-final-fonte150.log) · [Densidade](../../.tooling/jornada-qa/apk-final-600dpi.log)

O par da **Cena de ato** foi capturado no API 26, em 720 × 1280 px, 320 dpi e fonte 1,5×, usando a beta.18 de retomada arquivada antes desta entrega e o APK final. Os dois casos da recaptura passaram em ambos os APKs. Os outros cinco pares do comparativo vieram do API 36. A coleta inicial da cena de Solvarra produziu uma janela vazia e foi descartada. [Cena anterior](../../.tooling/jornada-qa/ato-antes.log) · [Cena final](../../.tooling/jornada-qa/ato-depois.log)

Na última repetição do caso de abertura e fechamento do mapa no API 36, o teste funcional passou em 44,214 s. A inspeção visual encontrou um aviso do **Pixel Launcher** sobre a cena após a troca de densidade. Essa imagem também foi descartada. O par de Ato no comparativo usa as capturas limpas e inspecionadas do API 26. A verificação de janela vazia cobre o quadro uniforme e continua dependendo de inspeção para identificar outras janelas sobrepostas. [Repetição do teste](../../.tooling/jornada-qa/cena-final.log)

A validação foi automatizada em emuladores exclusivos. Não houve instalação nem partida humana em aparelho físico nesta frente. A contagem de alocações por quadro e a taxa de quadros em hardware físico não foram medidas.

## Escopo para o Roadmap e o Floorplan

A Jornada conserva a rota, os marcos de ato e as consequências definidos pelo motor. Em Solvarra, curvas de altitude gravadas no pergaminho distinguem as encostas e os vales. Em Voltéria, órbitas oblíquas atravessam a carta celeste. A travessia ilumina o trecho percorrido e abre a névoa junto ao destino. Com movimento reduzido, o jogador chega diretamente ao novo ato.

| Arquivos de apresentação em `android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/` | Descrição para o mapa |
|---|---|
| `JourneyMapArtwork.kt`, `JourneyMap.kt` | Desenham os dois mapas, os medalhões, o halo do chefe e o rastro da travessia. A gravura do terreno é preparada uma vez por tamanho. |
| `JourneyAtmosphere.kt` (novo) | Ilumina o fundo pintado, desenha partículas discretas e produz a névoa. Usa AGSL em telas aceleradas a partir da API 33 e gradientes no Canvas por software e nas versões anteriores. |
| `JourneyScreens.kt`, `PerkEmblems.kt` | Enquadram a pintura atrás das escolhas. Destacam custos e recompensas no texto do motor. Cada bênção conserva seu símbolo e ganha relevo na cor do herói ou da dupla. |
| `PostFightLoanScreen.kt` | Explicita a escolha de uma das duas técnicas quando ambas estão disponíveis. A seleção pode ser trocada antes da confirmação. A faixa do mapa também abre a rota. |
| `DeckSelectionScreen.kt` | Ilumina a carta selecionada que combina com o parceiro na cor dele. A descrição acessível identifica a sinergia. O toque responde quando a composição muda. |
| `CollectionScreen.kt` | As abas explicam o que entra na contagem. A prévia Bronze, Prata e Ouro vem antes dos efeitos, com as legendas acima das pinturas. |
| `CodexScreen.kt`, `VictoryJournalScreen.kt` | Ilustram os lugares já vistos e o bestiário desbloqueado. A luz de destaque acompanha novidades do Códex e conquistas recentes do Diário. |
| `HomeAndAdventureScreens.kt`, `AboutAndPrivacyDialog.kt` | Apresentam a tentativa em português e mantêm o botão da política fixo abaixo do artigo rolável. |

D4-08 já incluía as técnicas compráveis na contagem. D4-13 já tratava a frase completa do save legado. Esta entrega esclarece a legenda da contagem e trata também identificadores de tentativa dentro de outras frases. A nota da loja sobre técnicas e o resumo da versão foram revisados para D4-14. Os oito diálogos em Mapa, Coleção, Códex e Privacidade mantêm a chamada `ExcludeDialogFromScrollCapture()`. Essa conferência de código, por si só, não reproduz a captura longa do sistema.

As verificações específicas desta frente ficam em `CollectionAndDeckScreensTest`, `LargeFontWordSafeLabelsTest`, `PreCombatScreensFitTest`, `CardTierArtUiTest`, `JourneySceneTest` e `TechniquesJ4ViewModelTest`. Elas cobrem, entre outros pontos, a legenda completamente visível antes da primeira rolagem, a borda inteira do botão da política, a névoa em bitmap por software, as opções de empréstimo e o tratamento de IDs em texto legado.

O agente de integração pode incorporar este registro à linha P31 do Roadmap e usar as descrições acima no ciclo único de `scripts/floorplan.ps1 refresh`, `describe`, `recent-work.json` e `build`. As alterações de combate compartilham a árvore principal. Esta frente deixa o Roadmap e o Floorplan para esse fechamento conjunto.

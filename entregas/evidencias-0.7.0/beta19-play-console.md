# Ressonância 0.7.0-beta.19 na Google Play

30/11/2026 · `versionCode 67` · `br.com.ressonancia.game` · código de `62148bf` com a versão atualizada no Gradle.

## Build assinada

| Artefato | Tamanho | SHA-256 |
|---|---:|---|
| [AAB release](../../.tooling/play-alpha-67/ressonancia-0.7.0-beta.19-release.aab) | 45.359.128 bytes | `118EB6241284119F7A80F5A0C68C00F55C8CD2F5A09FFE6F96B69A38EEF35F09` |
| [APK release](../../.tooling/play-alpha-67/ressonancia-0.7.0-beta.19-release.apk) | 42.299.996 bytes | `C3F40F0EFBBEB418289FB64753694CB3119EDE412973CDB2CEFCE2C0F0BA33C1` |
| [APK debug](../../.tooling/play-alpha-67/ressonancia-0.7.0-beta.19-debug.apk) | 56.044.780 bytes | `C0615AFB5E35E84555D7E117C142ED4E5479E321A0CBC597639649C4E832B690` |

O AAB passou pelo `bundletool validate` e `jarsigner`. O certificado coincide com a chave de upload já usada pelo aplicativo. O release exige API 26 ou superior, tem SDK de destino 36, não declara `INTERNET` e inclui o mapa R8. O empacotamento e a biblioteca nativa nas quatro ABIs passaram na verificação de alinhamento de 16 KiB. O APK release local tem o certificado de upload. Para substituir uma instalação da loja com outra assinatura, use a Play Store. [Registro da validação](../../.tooling/play-alpha-67/validacao-artefatos.txt)

## Verificação automatizada

| Módulo ou variante | Resultado |
|---|---|
| Motor (`core`) | 692 aprovados, 7 opt-in ignorados e 2 falhas de carregamento de classes na execução com compilações concorrentes. O reteste isolado das duas suítes afetadas aprovou 34/34, incluindo os dois casos. |
| Servidor (`server`) | 51/51 aprovados na execução isolada. |
| App debug | 403/403 aprovados na execução isolada, com os arquivos de referência do projeto. |
| App release | 387/403 aprovados na execução adicional. Os 16 casos com falha exercitam seletores de regras, atalhos de desbloqueio, empréstimo e outros comportamentos controlados pela variante debug. As guardas já existiam no build anterior. A suíte completa de release do 66 ficou sem reexecução. |
| Android Lint | 0 erros e 6 avisos em cada variante. |

[Primeira execução do motor](../../.tooling/play-alpha-67/gradle-checks.log) · [Regressão isolada e lint](../../.tooling/play-alpha-67/gradle-checks-isolado.log) · [Reteste do motor e do app debug](../../.tooling/play-alpha-67/gradle-reteste-fixtures.log)

## Teste físico no Galaxy S25 Ultra

No Galaxy S25 Ultra `SM-S938B` com Android 17 (API 37), a atualização do debug 66 para o 67 via ADB preservou byte a byte os arquivos de save e coleção antes da primeira abertura. A tela inicial abriu e **Continuar aventura** retomou Voltéria, Avenida de Neon, Ato 2/5. A abertura e os testes voltaram a gravar os arquivos. [Tela inicial](../../.tooling/play-alpha-67/s25/01-debug-menu.png) · [Retomada](../../.tooling/play-alpha-67/s25/02-debug-retomada.png)

A instrumentação do debug passou em **27/27 casos** no aparelho. Foram exercitados replay, contabilidade de dano, seleção de alvo, toque, dicas da dupla, artes por rank e retomada da jornada. [Log da instrumentação](../../.tooling/play-alpha-67/s25/instrumentados-debug-67.txt)

Após a publicação interna, a Play Store atualizou o pacote release de `0.7.0-beta.4` (52) para `0.7.0-beta.19` (67) às 01h07 de 30/11. O Android manteve `com.android.vending` como instalador e a primeira instalação às 00h48. O release abriu em 655 ms na primeira abertura medida. [Antes da atualização](../../.tooling/play-alpha-67/s25/play67-before-update.txt) · [Depois da atualização](../../.tooling/play-alpha-67/s25/play67-after-update.txt) · [Menu inicial](../../.tooling/play-alpha-67/s25/play67-release-menu.png)

Na sessão do release 67, iniciamos uma jornada solo com Rhen e Ilsa bot, escolhemos **Proteger a vila**, confirmamos os decks e entramos na Matilha na vila. O arraste entre duas cartas Clamor da Forja Bronze gerou Clamor da Forja Prata e deixou adjacentes as duas Pontes Flamejantes, que passaram a Ouro. Após Golpe de Forja contra Eco-Lobo 1, a reprodução exibiu **FUSÃO · Prata** e avançou automaticamente para o planejamento seguinte. Rhen ficou com 68/80 de Vida, Ilsa com 48/60 e Eco-Lobo 1 com 55/90. [Fusão na mão](../../.tooling/play-alpha-67/s25/play67-release-fusion-drag.txt) · [Reprodução](../../.tooling/play-alpha-67/s25/play67-release-review-plan.txt) · [Rodada seguinte](../../.tooling/play-alpha-67/s25/play67-release-next-turn.png)

Um encerramento forçado seguido de abertura a frio mostrou **Continuar aventura**. O combate retomou com a mesma Vida, Centelha de Ilsa e cartas na mão. A consulta seguinte ao buffer de falhas ficou sem registros do pacote release. O teste físico do release cobriu uma rodada e sua retomada. [Menu após reabrir](../../.tooling/play-alpha-67/s25/play67-release-reopened.txt) · [Combate retomado](../../.tooling/play-alpha-67/s25/play67-release-persisted-turn.txt)

## Google Play Console

| Área | Estado verificado em 30/11 |
|---|---|
| Teste interno | `67 (0.7.0-beta.19)` confirmado como **Disponível para testadores internos** após **Salvar e publicar**. A faixa usa a lista **Autor**. O AAB inclui o mapa ReTrace e as notas pt-BR. A prévia mostrou um aviso de ausência de símbolos de depuração nativa. |
| Compatibilidade | O Console mostrou 11.616 modelos de telefone e 6.573 de tablet compatíveis, sem perda de modelos nesses formatos em relação ao 50. |
| Conteúdo do app | O Console mostrou **Tudo em dia** e dez declarações concluídas. Sem coleta ou compartilhamento de dados, anúncios, ID de publicidade ou login obrigatório. Público de 13–15, 16–17 e 18+. Sem recursos financeiros ou de saúde, e app não governamental. Política de privacidade cadastrada. |
| Ficha e classificação | Descrição pt-BR atualizada para explicar a segunda jornada em Voltéria e enviada para revisão. Os nove recursos já tinham rótulo de IA marcado, incluindo ícone, gráfico e sete capturas. Classificação confirmada no Console para Brasil 10, ESRB 10+ e PEGI 7. |
| Configurações da loja | Tipo Jogo e categoria RPG confirmados. Aplicadas as tags **Batalha de cartas**, **RPG por turnos** e **RPG tático**. E-mail público de contato preenchido, com telefone e site opcionais vazios. Marketing externo habilitado. |
| Preço e políticas | O jogo está gratuito. As telas de monetização indicam ausência de produtos únicos e assinaturas. O Console mostrou **Nenhum problema foi encontrado** no status de políticas. |
| Segurança e distribuição | Verificadas a assinatura pela Play e a proteção automática. A API Play Integrity não está integrada. Na distribuição avançada, a otimização automática está ativa, Google Play gerenciado e segmentação por operadora estão desativados e o Sidekick não é ativado automaticamente para novos pacotes. PC e XR aparecem ativos como formatos. Os recursos de mídia de PC são opcionais. |
| Publicação e produção | A descrição da ficha aparece em **Alterações em análise**, em um lote de uma mudança. A publicação gerenciada está desativada. O acesso a produção estava desabilitado; o painel contabilizava zero participantes no teste fechado. O Google exige 12 testadores inscritos continuamente por pelo menos 14 dias. |
| Teste fechado e pré-lançamento | O Console confirmou o Alpha ativo no 52. A visão geral do pré-lançamento continua sem resultados e sugere uma faixa de teste fechado para gerar o relatório. |

A política de privacidade abriu no navegador do S25. Ela ainda identifica a revisão de 25/11, escrita para a beta.1. O manifesto release 67 e a descrição de uso offline conferem com a política. [Política pública](https://ressonancia-privacidade.vercel.app/) · [Captura do S25](../../.tooling/play-alpha-67/s25/03-politica-privacidade.png) · [Ficha do projeto](../play-store-0.7.0/FICHA-PLAY-STORE.md)

[Build 67 no Console](https://play.google.com/console/u/0/developers/6759171071905571011/app/4972098522465445094/tracks/4701719484739638521/releases/3/details) · [Participação no teste interno](https://play.google.com/apps/internaltest/4701719484739638521) · [Revisão da ficha](https://play.google.com/console/u/0/developers/6759171071905571011/app/4972098522465445094/publishing) · [Requisito de acesso à produção](https://support.google.com/googleplay/android-developer/answer/14151465)

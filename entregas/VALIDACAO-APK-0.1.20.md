# Validação — APK 0.1.20

23 de outubro de 2026 · experimento `5.0-T.1` · conteúdo `0.2.0` · bot `bridge-3-impacto` · schema 1.

## Entrega

Impacto do Alvorecer substitui as três cópias de Corte Solar para teste, mantendo 12 cartas por herói. Bronze 12 no escolhido; Prata 18 no escolhido e 6 nos demais; Ouro 26 no escolhido e 10 nos demais, com Atordoar somente no principal sobrevivente, respeitando Resistência. Moldura aprovada aplicada às faces compartilhadas: metal pintado, medalhão único de função, título horizontal centralizado, rank pelo metal e descrição acessível. [Especificação e origem da arte](../docs/impacto-alvorecer-0.1.20.md).

| Item | Valor conferido |
|---|---|
| Arquivo | `ressonancia-0.1.20-debug.apk` |
| Pacote | `br.com.ressonancia.prototype` |
| versionName / versionCode | `0.1.20` / `21` |
| Android mínimo / alvo | API 26 (Android 8.0) / API 35 |
| Tamanho | 61,782,416 bytes |
| SHA-256 | `8026a4b64e2771f485b84f2660f4e5d71d56dc2cfb567a45a4022a1706f41797` |
| Certificado SHA-256 | `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda` |

[Metadados](evidencias-0.1.20/verificacao/apk-metadata.txt) · [assinatura](evidencias-0.1.20/verificacao/signature.txt) · [certificado anterior](evidencias-0.1.20/verificacao/signature-previous.txt) · [checksum](ressonancia-0.1.20-debug.apk.sha256).

## Compilação e JVM

Ambiente reutilizado: JDK 21.0.12.1+1, Gradle Wrapper 8.11.1, Android SDK/Build Tools 35 locais, emulador Android 15 / API 35 x86_64 `emulator-5554`. Sem instalar dependências ou trocar a chave debug.

```powershell
.\android\gradlew.bat -p android :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug :core:impactoComparisonProbe --offline --no-daemon --console=plain
```

[Build aprovado](evidencias-0.1.20/verificacao/build-final.log). Depois, o menu dos treinos passou a obter a descrição do catálogo central e recebeu teste de abertura por rank. [Build final do menu](evidencias-0.1.20/verificacao/build-menu-complete.log): `:app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug`, aprovado. [Verificação complementar de save B.3 e comparação](evidencias-0.1.20/verificacao/test-comparison-final.log), aprovada. O core não mudou depois dessa verificação.

**67 testes JVM do motor e 85 do app sem falhas**, efetivamente executados nas rodadas registradas, não apenas escritos. [Contagens](evidencias-0.1.20/verificacao/test-counts.json), [XMLs do motor](evidencias-0.1.20/verificacao/jvm-core/TEST-br.com.ressonancia.core.ImpactoAlvorecerTest.xml) e [retomada do Impacto](evidencias-0.1.20/verificacao/jvm-app/TEST-br.com.ressonancia.prototype.ImpactoContinuityTest.xml). Protegem ranks/onda, morte do principal, Guarda, Brasa/Elo/Estilhaçar, controle/Resistência, IDs/donos/deck, determinismo, bot sem plano secreto, confirmação única, falha de escrita e retomada durante reprodução. Também exercitam rejeição/preservação de uma aventura B.3 criada com Corte Solar e preservação de perfil.

Lint: **zero erros e 12 avisos** (UnusedResources 6, VectorPath 3, DiscouragedApi 1, LockedOrientationActivity 1, MissingApplicationIcon 1). A moldura anterior foi conservada como recurso histórico não utilizado. [Lint XML](evidencias-0.1.20/verificacao/lint.xml).

Rodadas de desenvolvimento com falha foram preservadas: `build-initial.log` registra bloqueio de conexão local do Gradle no sandbox; execução autorizada fora dele resolveu. `build.log`, `build-second.log` e `build-third.log` detectaram pressupostos dos testes/cenários antigos sobre Corte, e uma expectativa que não considerava a tela de proteção restaurada da dupla. Cenários e expectativas foram atualizados, mantendo os casos de caracterização B.3. `build-menu-final.log` detectou import ausente de `testTag`, corrigido no build final. Nenhuma dessas rodadas conta como build aprovado.

## Android

[Roteiro reproduzível](../scripts/test-impacto-release.ps1). Matriz principal com onze classes e 28 testes por configuração. Inclui aparência/acessibilidade das faces, verso secreto, título medido em uma linha, medalhão exposto no leque, alvo por toque/arrasto, leitor, fusão prevista, reprodução cooperativa, tema, ajuda e navegação. O teste do Impacto escolhe o segundo inimigo como principal, confirma 26 nele e 10 no outro, confere que prévia não aplica dano e restaura a reprodução confirmada.

| Configuração | Pixels / dpi / fonte | Matriz principal | Fechamento no APK final |
|---|---|---|---|
| 360 dp | 720×1280 / 320 / 100% | [28/28](evidencias-0.1.20/verificacao/android-360dp.log) | [5/5](evidencias-0.1.20/verificacao/android-360dp-cards.log) |
| 320 dp | 720×1440 / 360 / 100% | [28/28](evidencias-0.1.20/verificacao/android-320dp.log) | [5/5](evidencias-0.1.20/verificacao/android-320dp-cards.log) |
| 414 dp | 828×1472 / 320 / 100% | [28/28](evidencias-0.1.20/verificacao/android-414dp.log) | [5/5](evidencias-0.1.20/verificacao/android-414dp-cards.log) |
| 320 dp ampliado | 720×1440 / 360 / 130% | [28/28](evidencias-0.1.20/verificacao/android-320dp-font130.log) | [5/5](evidencias-0.1.20/verificacao/android-320dp-font130-cards.log) |

**112 execuções na matriz principal.** Essa matriz usou o pacote anterior ao ajuste restrito das descrições do menu (hash `bb28ceba5d5de113bb1df88a403da73143203d557e226cf0accb76fd03252025`). Mecânica, motor e face não mudaram nesse ajuste. **20 verificações finais** repetiram faces, segredos, toque/retomada do Impacto, combate natural e os novos botões/textos dos três treinos no APK de hash entregue. Os demais fluxos da matriz não foram repetidos após a alteração restrita ao menu. Houve ainda [quatro testes iniciais em 360 dp](evidencias-0.1.20/verificacao/android-360dp-initial-smoke.log), separados desses totais.

**Dois fluxos automáticos adicionais no Android, no APK final, aprovados:** solo com Ilsa e bot Rhen, rota vila, fogueira de Ponte, encontro → Kael → vitória, sem sinal e com sinal de Ponte. Restauram o ViewModel/repositório a cada resultado e repetem confirmação para conferir idempotência; a soma de Vida removida equivale à Vida dos inimigos. [2/2 e log](evidencias-0.1.20/verificacao/android-natural-flow-414dp.log), [resumo dos relatórios](evidencias-0.1.20/verificacao/natural-flow-summary.json), [sem sinal](evidencias-0.1.20/414dp/bot-bridge-evidence/natural-ilsa-no-signal.json) e [com sinal](evidencias-0.1.20/414dp/bot-bridge-evidence/natural-ilsa-bridge-signal.json). Ambos registram uso de `impacto_alvorecer` pelo bot Rhen. São entradas de bot no fluxo Android, sem avaliação humana de toque, áudio ou diversão.

Capturas inspecionadas: [Impacto com os três metais](evidencias-0.1.20/360dp/cards-c-evidence/impacto_alvorecer.png), [fonte 130%](evidencias-0.1.20/320dp-font130/cards-c-evidence/impacto_alvorecer.png), [Elo](evidencias-0.1.20/320dp/cards-c-evidence/elo_inspiracao.png), [leitor real](evidencias-0.1.20/320dp/painted-evidence/reader-card.png), [combate](evidencias-0.1.20/360dp/approved-evidence/natural-wolves.png) e [menu de treinos](evidencias-0.1.20/320dp-font130/impacto-evidence/training-menu.png). São pixels renderizados pelo Android; a galeria é um componente de teste Compose, não uma tela comercial no app nem uma captura HTML.

## Instalação e continuidade

[Atualização inicial](evidencias-0.1.20/verificacao/install-app.txt), [APK final](evidencias-0.1.20/verificacao/install-app-final.txt) e [instrumentação final](evidencias-0.1.20/verificacao/install-tests-final.txt): `adb install -r`, sem desinstalação. [Hash instalado](evidencias-0.1.20/verificacao/installed-apk-sha256.txt) igual ao entregue; [abertura fria](evidencias-0.1.20/verificacao/abertura-main-activity.txt) com Status ok. [Tela inicial real](evidencias-0.1.20/main-activity.png).

Os hashes do save/relatório reais foram iguais [antes](evidencias-0.1.20/verificacao/save-before-update.txt), [depois dos testes](evidencias-0.1.20/verificacao/save-after-tests.txt) e [após abrir a versão final](evidencias-0.1.20/verificacao/save-final.txt). O save real preservado era B.2 e continua com aviso de incompatibilidade. A rejeição/preservação de B.3 foi exercitada por fixture JVM; não houve conversão ou abertura de uma aventura B.3 real no emulador. Testes Android usam repositórios temporários em cache, sem substituir o save real.

Nova aventura/treino usa T.1; aventura antiga não é convertida. Relatório antigo continua exportável; perfil e preferências permanecem independentes. Exportar antes de criar a nova aventura, que ocupa o arquivo de save. Não é preciso desinstalar. [Instruções](LEIA-ME-INSTALACAO.md).

## Comparação e limites

[512 aventuras de bots pareadas](evidencias-0.1.20/comparacao/METODO-E-RESULTADOS.md) com as duas técnicas e a mesma política atual. Todas concluíram, sem ajuste dos números aprovados após observar as seeds. Ações interrompidas pela chegada/fusão da Ponte foram mantidas nos dados: 82 com Corte e 80 com Impacto (`ORIGIN_IN_TRANSIT`), sem aplicar seus efeitos. Isso aponta uma limitação de coordenação de planos intercalados; não indica que a técnica esteja equilibrada ou que nenhum plano falhe.

Não executados: telefone físico, partida humana completa em solo/dupla, avaliação com jogadores, audição, FPS/energia, rede, IA online ou pagamentos. A dupla é no mesmo aparelho e não conecta dois celulares. Algumas artes básicas continuam provisórias. Atordoar comum compartilha Resistência com Congelar, exigindo coordenação com Ilsa. A hipótese T aguarda playtest humano, sobretudo do Ouro com área/controle.

Mercado Pago foi registrado como opção futura informada pelo autor. Sem credenciais, Pix, loja, cobrança, publicação ou promessa de conformidade com Google Play neste ciclo.

# Validação do APK 0.1.17

23 de outubro de 2026 · montagem parada aprovada e interface de combate

## Artefato

- Pacote `br.com.ressonancia.prototype`, versão `0.1.17`, código `18`.
- [APK debug assinado](ressonancia-0.1.17-debug.apk), **56.947.429 bytes**, Android 8/API 26 ou superior, target/compileSdk 35.
- SHA-256 `4bd23b130d918c0366fbaeb3e6d4f23dd71ae7a6649980db98e73776ed7dd6a9`; [checksum](ressonancia-0.1.17-debug.apk.sha256).
- Assinatura v2 verificada. Certificado SHA-256 `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda`, preservado da 0.1.16. [Verificação](evidencias-0.1.17/verificacao/assinatura.txt).
- [Metadados](evidencias-0.1.17/verificacao/apk-badging.txt) e [permissões](evidencias-0.1.17/verificacao/apk-permissions.txt). Sem permissão INTERNET.
- APK extraído da instalação com SHA-256 idêntico ao entregue. [Comparação](evidencias-0.1.17/verificacao/instalacao-hash.txt) · [versão instalada](evidencias-0.1.17/verificacao/instalacao-versao.txt).

## Mudança e escopo

A organização aprovada na prévia foi aplicada ao Compose: menu único no cabeçalho, indicadores compactos de Rhen/Ilsa e Vida/intenção sob cada oponente. Movimento grátis e Combinar ficam no menu. O card separado de movimento grátis e a frase “Sua mão · 3 ações disponíveis” foram removidos. Três losangos junto à confirmação representam as ações restantes.

Molduras pintadas, filigranas, gemas, ardósia, pergaminho e botão dourado foram preservados. A função da carta ocupa o brasão superior esquerdo; o rank fica na cor bronze/prata/ouro da moldura, sem estrelas. Texto de rank continua no leitor e na acessibilidade. Alegreya e Alegreya Sans são fontes locais com licença OFL incluída.

Os Eco-Lobos usam sete bitmaps recortados da referência estática anterior, sem esticar partes ou alterar suas proporções. As quatro solas têm sombras locais. A pintura do cenário é posicionada sob a altura medida dos pés. O idle fica imóvel nesta entrega; cabeça, patas e cauda ainda não recebem nova animação. Investida, recuo, flash e parallax ligados aos eventos confirmados permanecem. [Origem e montagem](../docs/revisao-combate-rig-parado.md).

Motor, regras `5.0-B.2`, conteúdo `0.1.0`, bot `bridge-2`, IDs/donos das cartas, RNG mecânico e schema 1 permanecem. O ajuste de UI não acrescenta cálculo de dano.

## Compilação e JVM

[Build final](evidencias-0.1.17/verificacao/build-final.log): `BUILD SUCCESSFUL`, incluindo app, APK instrumentado e lint.

```powershell
$env:JAVA_HOME = "$PWD/.tooling/jdk-21.0.12.1+1"
$env:ANDROID_HOME = "$PWD/.tooling/android-sdk"
$env:ANDROID_USER_HOME = "$PWD/.tooling/android-user"
$env:GRADLE_USER_HOME = "$PWD/.tooling/gradle-user"
./android/gradlew.bat -p android :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug --offline --console=plain
```

**75 testes JVM do app executados**, sem falhas ou erros. **48 testes do motor nos relatórios**, reaproveitados pelo Gradle (`UP-TO-DATE`), pois o motor não mudou. [App](evidencias-0.1.17/verificacao/app-tests/) · [motor](evidencias-0.1.17/verificacao/core-tests/).

Os três testes da montagem verificam regiões independentes, limites, ausência de deslocamento e identidade entre a textura de produção e a referência. Os sete testes das antigas funções de pose continuam no projeto, mas não validam uma animação da montagem atual, pois essas funções não movimentam o novo desenho.

Lint: **zero erros e onze avisos**: `DiscouragedApi` (1), `LockedOrientationActivity` (1), `MissingApplicationIcon` (1), `UnusedResources` (5) e `VectorPath` (3). [XML](evidencias-0.1.17/verificacao/lint.xml). O atlas anterior mantido como histórico acrescenta um recurso sem uso.

## Android — matriz final aprovada

**116 execuções finais aprovadas no mesmo APK entregue**, após as correções descritas abaixo. Emulador Android 15/API 35 x86_64. Roteiro reproduzível: `scripts/test-restored-release.ps1`.

| Configuração | Pixels / densidade | Escopo | Resultado |
| --- | --- | --- | --- |
| 360 dp, fonte 100% | 720×1280 / 320 dpi | Suíte completa | [41/41](evidencias-0.1.17/verificacao/android-360dp.log) |
| 320 dp, fonte 100% | 720×1440 / 360 dpi | Oito classes de layout/interação | [25/25](evidencias-0.1.17/verificacao/android-320dp.log) |
| 414 dp, fonte 100% | 828×1472 / 320 dpi | Mesmas oito classes | [25/25](evidencias-0.1.17/verificacao/android-414dp.log) |
| 320 dp, fonte 130% | 720×1440 / 360 dpi | Mesmas oito classes | [25/25](evidencias-0.1.17/verificacao/android-320dp-font130.log) |

As oito classes são `ApprovedCombatLayoutTest`, `GameplayClarityTest`, `FirstMatchTipsInteractionTest`, `PortraitAndAlignmentTest`, `DirectTargetInteractionTest`, `BattlefieldInteractionTest`, `WolfRigRenderingTest` e `EnemySceneInteractionTest`. Cobrem Vida sob os sprites, ausência do card de movimento grátis, menu sem mutação de estado, ícones expostos, títulos e controles, dicas, seleção/arrasto, alvos estáveis, montagem imóvel e impacto confirmado isolado por inimigo.

Capturas do combate com componentes de produção foram inspecionadas em [360 dp](evidencias-0.1.17/360dp/approved-evidence/natural-wolves.png), [320 dp](evidencias-0.1.17/320dp/approved-evidence/natural-wolves.png), [414 dp](evidencias-0.1.17/414dp/approved-evidence/natural-wolves.png) e [fonte 130%](evidencias-0.1.17/320dp-font130/approved-evidence/natural-wolves.png). [Menu único](evidencias-0.1.17/414dp/approved-evidence/single-menu.png). São testes instrumentados com repositórios temporários, não capturas de uma nova partida humana.

A suíte completa também concluiu automaticamente duas aventuras naturais com Ilsa, com entradas substituídas pelo bot: uma sem sinal e outra com sinal de Ponte. Verificou vitórias nos dois combates, persistência, retomada, confirmação única, dano efetivo e política `bridge-2`. [Relatório sem sinal](evidencias-0.1.17/verificacao/bot-bridge-evidence/natural-ilsa-no-signal.md) · [com sinal](evidencias-0.1.17/verificacao/bot-bridge-evidence/natural-ilsa-bridge-signal.md). Isso não constitui playtest manual.

Após a matriz, a `MainActivity` do app instalado abriu normalmente em partida já salva, com **Continuar aventura** disponível. [Registro da abertura](evidencias-0.1.17/verificacao/abertura-main-activity.txt) · [captura real da tela inicial](evidencias-0.1.17/main-activity.png). Não foi iniciada nova aventura nessa conferência.

## Instalação e preservação de dados

App e testes instalados com `adb install -r` no emulador Android 15/API 35 x86_64, `emulator-5554`, sem desinstalação. A configuração de assinatura passa a selecionar explicitamente a chave debug original do workspace. A chave privada permanece fora da entrega.

Os hashes dos arquivos reais do app antes/depois da atualização ficaram iguais:

| Arquivo | SHA-256 preservado |
| --- | --- |
| `ressonancia_save_v1.json` | `f490260e61435eafe3fd5e9f63f1c15e1ff10cbe4ecf1d6ee07faddcc5c79dcf` |
| `ressonancia_latest_report.json` | `b9386d55b9a1eeb684a69535112bc10dff55d2035203a7eafda31232313f7d61` |

[Antes](evidencias-0.1.17/verificacao/save-before-update.txt) · [depois](evidencias-0.1.17/verificacao/save-after-update.txt). O arquivo de preferências consultado não existia e não foi incluído nessa comparação.

A comparação foi repetida após a instalação final e toda a matriz Android: [save e relatório continuam com os mesmos hashes](evidencias-0.1.17/verificacao/save-final-after-tests.txt).

## Ocorrências corrigidas

A primeira compilação apontou a importação ausente de `Canvas`; corrigida antes da geração bem-sucedida. Uma tentativa inicial de atualização com a chave debug padrão diferente foi recusada pelo Android, sem desinstalação nem perda de dados; o build foi refeito com a chave original e a atualização passou.

A primeira suíte Android completa teve duas falhas de interface: o ícone de função no topo da primeira carta ultrapassava a faixa exposta, e o novo ícone do menu não usava o pigmento de destaque ao trocar o tema. A inclinação do leque foi reduzida para até três graus e o menu passou a usar o destaque do mundo ativo. As asserções de limites e pigmento foram preservadas. [Rodada inicial](evidencias-0.1.17/verificacao/android-360dp-inicial.log).

A rodada seguinte passou em 320/360/414 dp, mas encontrou o lobo distante com apenas 60,4 dp de altura em 320 dp e fonte 130%, abaixo do mínimo de presença exigido pelo teste. O posicionamento dos pés passou a reservar no mínimo 64 dp dentro do espaço disponível, preservando a proporção da imagem e a área de leitura abaixo. A asserção de tamanho não foi reduzida. [Ocorrência](evidencias-0.1.17/verificacao/android-320dp-font130-inicial.log).

## Limites

Validação em emulador, sem telefone físico, medição de FPS/energia, audição ou nova aventura jogada manualmente de ponta a ponta. Os testes automáticos de fluxo não avaliam diversão ou conforto humano. A pose dos lobos permanece parada; superfícies ocultas e sobreposições ainda precisam ser preparadas antes de animar as peças. Nenhuma publicação em loja ou cobrança.

[Instalação e roteiro de teste](LEIA-ME-INSTALACAO.md).

# Validação — APK 0.1.21

23/10/2026 · regras `5.0-T.1` · conteúdo `0.2.0` · bot `bridge-4-coordenacao` · schema 1.

## Entrega

Correção das dependências de Ponte e Elo no bot. Reserva conservadora da Ponte exposta sem exigir sinal, atualização da mão pública após as ações próprias, promoção na primeira janela disponível e proteção contra fusões de rank/trânsito incompatíveis. Sem alterar números, arte, motor de resolução ou comandos já confirmados. [Investigação e limites](../docs/bot-coordenacao-0.1.21.md).

| Item | Valor conferido |
|---|---|
| APK | `ressonancia-0.1.21-debug.apk` |
| Pacote | `br.com.ressonancia.prototype` |
| versionName / versionCode | `0.1.21` / `22` |
| Android mínimo / alvo | API 26 (8.0) / API 35 |
| Tamanho | 61.115.299 bytes |
| SHA-256 | `41fc9ec7fe38b2e69ea15be7fd479b5f69aa0ac4f50107f72f72c8af910612af` |
| Certificado SHA-256 | `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda` |

[Metadados](evidencias-0.1.21/verificacao/apk-metadata.txt) · [assinatura](evidencias-0.1.21/verificacao/signature.txt) · [assinatura 0.1.20](evidencias-0.1.21/verificacao/signature-previous.txt) · [checksum](ressonancia-0.1.21-debug.apk.sha256).

## JVM e build

Ambiente local reutilizado: JDK 21.0.12.1+1, Gradle Wrapper 8.11.1, SDK/Build Tools 35. Sem instalação de dependências, acesso remoto ou mudança de chave.

```powershell
.\android\gradlew.bat -p android :core:botCoordinationProbe :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug --offline --no-daemon --console=plain
```

[Build entregue aprovado](evidencias-0.1.21/verificacao/build-release.log): **76 testes do motor, 85 do app, zero falhas/erros/skips**, executados nessa rodada. [Contagens](evidencias-0.1.21/verificacao/test-counts.json), [regressões novas](evidencias-0.1.21/verificacao/jvm-core/TEST-br.com.ressonancia.core.BotCoordinationTest.xml) e [retomada/idempotência](evidencias-0.1.21/verificacao/jvm-app/TEST-br.com.ressonancia.prototype.PersistenceAndContinuityTest.xml).

Nove testes novos exercitam ambos os receptores, envio sem ping nos três marcadores, borda exposta pela própria jogada, dano de Ponte sem risco de fusão, promoção antes de controle, mão atualizada após envio, ranks incompatíveis, fusão do alvo com a borda que recebe e falha legítima por comando secreto. Conferem IDs/donos, não mutação do snapshot, não leitura de plano/monte/RNG secretos e ausência de retarget. Os demais testes protegem regras, determinismo, salvamento, falha de escrita, perfil, repetição de confirmação e retomada.

Lint: **zero erros, 12 avisos**, mesmos IDs/quantidades da 0.1.20. [XML](evidencias-0.1.21/verificacao/lint.xml). A matriz exploratória de agência B.3 teve a caracterização de vitórias com parceiro passivo atualizada de 8 para 12, pois a política mudou; permanecem os testes de ausência de ação/Ressonância do parceiro passivo e comparação com dupla ativa. Esse resultado é simulação, não uma regra de balanceamento.

Rodadas anteriores estão preservadas: `baseline.log` falhou pela comunicação local do daemon no sandbox; `baseline-authorized.log` mediu a política original fora dele. `regression-before.log` registra seis casos iniciais, com três falhas; uma fixture pressupunha dano antes da prioridade de envio e foi corrigida. `build.log` detectou duas fixtures incorretas e a expectativa histórica da política antiga; `build-second.log` ainda detectou uma expectativa numérica ajustada incorretamente. `build-final.log` e `build-fourth.log` aprovaram versões intermediárias, mas o probe ainda encontrou quatro promoções em trânsito. A reprodução da seed 18 levou à proteção final e à nona regressão. Somente `build-release.log` corresponde ao fonte/APK entregue. Não contar falhas/intermediários como validação final.

## Comparação de coordenação

[Método e resultados](../docs/bot-coordenacao-0.1.21.md): 264 aventuras por política, seeds 1–32 e 20261019, ambas as rotas/fogueiras, sinal de Ponte presente/ausente. Comandos de Rhen gerados por bot, sem reconstruir os comandos humanos do relatório recebido. Todos os grupos concluíram 264/264 aventuras.

Ilsa: ações em trânsito 96→0; promoções inválidas 566→110; promoções válidas 456→542. Rhen: ações em trânsito 32→0. Envios de Ponte 692→622. Turnos 2070→2048. As 110 falhas finais foram somente `PROMOTION_TARGET_NOT_IN_HAND`; a repetição própria de cada turno sem comandos de Rhen não gerou ação/promoção inválida da Ilsa (`ownPlanFailures=0`). Isso separa dependências próprias de mudanças causadas pelo parceiro, sem afirmar que nenhuma estratégia pública poderia reduzir mais as falhas.

[Antes](evidencias-0.1.21/verificacao/coordination-before.txt) · [depois](evidencias-0.1.21/verificacao/coordination-after.txt) · [exemplos sintéticos restantes](evidencias-0.1.21/verificacao/coordination-after-examples.txt). O relatório recebido não contém planos/IDs suficientes para atribuir uma causa exata a cada promoção daquela partida.

## Android

Emulador existente `emulator-5554`, Android 15 / API 35 x86_64. Configuração observada: 828×1472, densidade 320 (414 dp), fonte 100%. [Dimensões](evidencias-0.1.21/verificacao/android-size.txt), [densidade](evidencias-0.1.21/verificacao/android-density.txt), [fonte](evidencias-0.1.21/verificacao/android-font-scale.txt).

```powershell
adb -s emulator-5554 install -r entregas/ressonancia-0.1.21-debug.apk
adb -s emulator-5554 install -r android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5554 shell am instrument -w -r -e class br.com.ressonancia.prototype.ui.NaturalAdventureTelemetryTest,br.com.ressonancia.prototype.ui.ImpactoInteractionTest br.com.ressonancia.prototype.test/androidx.test.runner.AndroidJUnitRunner
```

**6/6 testes aprovados no APK entregue**, [log](evidencias-0.1.21/verificacao/android-flows.log): quatro fluxos naturais automáticos e dois testes de interação. Cada aventura restaura ViewModel/repositório durante a reprodução, repete a confirmação e confere o mesmo resultado/relatório e a soma de dano efetivo. Repositórios de teste ficam no cache temporário, separados do save real. São entradas substitutas de bot no fluxo Android; não partidas humanas.

| Humano representado | Sinal de Ponte | Rota / fogueira | Turnos encontro / Kael | Resultado | Promoções inválidas |
|---|---|---|---|---|---:|
| Ilsa | Sem | Vila / Ponte | 1 / 6 | Duas vitórias | 0 |
| Ilsa | Com | Vila / Ponte | 1 / 6 | Duas vitórias | 0 |
| Rhen | Sem | Vila / descanso | 1 / 5 | Duas vitórias | 0 |
| Rhen | Com | Vila / descanso | 1 / 6 | Duas vitórias | 1 |

Todos tiveram zero ações falhas, incluindo zero `ORIGIN_IN_TRANSIT`, e registros do herói automático com a política nova. A promoção inválida remanescente continua registrada, não suprimida. [Resumo](evidencias-0.1.21/verificacao/android-report-summary.json) · [relatórios completos](evidencias-0.1.21/bot-bridge-evidence/natural-rhen-bridge-signal.json). Os dois testes de interação verificaram alvo por toque, onda confirmada/retomada e abertura dos três treinos por rank. Não foi repetida a matriz visual completa de 320/360/414 dp ou fonte 130%, pois esta revisão não muda a UI.

## Instalação e dados

[Atualização instalada](evidencias-0.1.21/verificacao/install-app.txt), [instrumentação](evidencias-0.1.21/verificacao/install-tests.txt), sem desinstalar. [Hash do APK instalado](evidencias-0.1.21/verificacao/installed-apk-sha256.txt) idêntico ao entregue. [Abertura fria](evidencias-0.1.21/verificacao/cold-start.txt): Status ok.

Save e relatório reais tiveram hashes idênticos [antes da atualização](evidencias-0.1.21/verificacao/save-before-update.txt), [depois dos testes](evidencias-0.1.21/verificacao/save-after-tests.txt) e [depois da abertura](evidencias-0.1.21/verificacao/save-after-launch.txt). As primeiras consultas de hash usaram caminhos incorretos e não contaram como verificação; o diretório correto foi confirmado antes da instalação.

Saves T.1 permanecem compatíveis, perfil e preferências preservados. Planos já confirmados mantêm suas ações e possíveis falhas antigas; a correção vale para novos planejamentos. Não é necessário começar outra aventura para continuar T.1. Para uma amostra inteira com a nova política, exportar antes o relatório e começar nova aventura. Saves B.3 e anteriores continuam preservados/incompatíveis conforme a 0.1.20.

## Limites

Não executados nesta revisão: telefone físico, partida humana completa, avaliação de diversão/balanceamento, audição, FPS/energia, rede ou publicação. Não se garante ausência de falha diante de comandos secretos diferentes; não há retarget automático. Alguns assets básicos continuam provisórios. A dupla continua no mesmo aparelho. Nenhuma loja, cobrança, anúncio ou IA online foi adicionada.

## Investigação posterior, fora do APK entregue

O [estudo de alvos com informação pública](../docs/estudo-promocoes-publicas-0.1.21.md) compara alternativas à política entregue, em fontes de teste. O candidato sinal de Ponte + primeira janela de U pronto reduziu falhas 110→38 na exploração e 100→24 em seeds reservadas, com custos de suporte/Vida documentados. Foram executados 80 testes JVM, incluindo quatro novos do estudo; isso não substitui nem amplia as seis verificações Android do APK acima. Fontes de produção e APK mantiveram seus hashes; o candidato ainda não foi incorporado ao app.

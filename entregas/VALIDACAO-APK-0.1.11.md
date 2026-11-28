# Validação do APK 0.1.11

22 de outubro de 2026 · telemetria de dano e cadência natural de Kael

## Artefato

- Pacote `br.com.ressonancia.prototype`, versão `0.1.11`, `versionCode 12`.
- [APK debug assinado](ressonancia-0.1.11-debug.apk): **50.961.363 bytes**.
- SHA-256: `e69e447dcd56769edda896cd000e47b1ed6331bee1e97034aee85ed233fbf8cb`; [checksum](ressonancia-0.1.11-debug.apk.sha256).
- Assinatura v2 verificada por `apksigner`; certificado SHA-256 `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda`, igual à 0.1.10. [Verificação](evidencias-0.1.11/verificacao/assinatura.txt).
- `aapt` confirmou minSdk 26, target/compileSdk 35 e ausência de permissão INTERNET. [Metadados](evidencias-0.1.11/verificacao/apk-metadata.txt).
- Regras `5.0-B.2`, conteúdo `0.1.0`, schema de save 1. Instalado com `adb install -r` no emulador Android 15/API 35, sem desinstalar. Não foi comparado o save real do emulador antes/depois da instalação; a preservação de save incompatível é coberta por teste JVM.
- O `base.apk` extraído da instalação tem SHA-256 idêntico ao entregue. Abertura após `force-stop` retornou `Status: ok` e `LaunchState: COLD`; [log](evidencias-0.1.11/verificacao/cold-start.txt). Isso confirma abertura, não jogo manual nem benchmark.

## Comportamento entregue

Vida efetivamente removida, absorção de Guarda e excesso são parcelas distintas, com identidade `recebido = Guarda + Vida efetiva + excesso`. Mesmo cálculo para execução, prévia e bot. Remoção de Guarda antes do golpe não é absorção. Eventos de heróis e inimigos recebem a contabilidade nova; contribuições excluem excesso do dano útil.

O relatório JSON usa `damageAccountingVersion=2` nos registros novos, acrescenta excesso causado/recebido e mantém a parcela compartilhada de Ressonância em `sharedTurnDamageLogs`. Markdown distingue dano em Vida, Guarda inimiga, excesso e proteção absorvida pela Guarda do próprio herói. Ausência da versão significa legado: o total antigo é identificado como incluindo excesso não separável, sem fingir recuperação dos dados que faltam.

A Calmaria de T+1 deixa de aparecer no relatório de T. Carreira e Brasa fecham no turno correto. Uma confirmação repetida enquanto o resultado está aberto não avança outro turno; esse caso foi detectado pelo teste de retomada e corrigido.

Kael passa a 640 de Vida, Fase 2 em 320; dano, Centelhas/U, controle, Fúria, RNG e regras da Ponte permanecem. Texto da preparação e cenário de transição consultam o catálogo. IDs físicos/donos não mudam. [Investigação completa e dados](../docs/balanceamento-kael-0.1.11.md).

## Build, testes JVM e lint

Build final: [log](evidencias-0.1.11/verificacao/build.log), `BUILD SUCCESSFUL`. A compilação adicional do teste visual de dano também passou: [log de instrumentação](evidencias-0.1.11/verificacao/instrumentacao-build.log).

Com JDK/SDK e diretórios locais definidos conforme README:

```powershell
.\android\gradlew.bat -p android :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest --offline --no-daemon --console=plain
```

- **41 testes do motor e 60 do app**, zero falhas/erros/ignorados nos XML preservados em `evidencias-0.1.11/verificacao/`.
- Testes novos do motor: dano letal/exato/zero, conservação das parcelas, prévia sem mutação, Guarda removida, inimigo já morto, golpe letal recebido, área por alvo, Ressonância compartilhada, serialização/commit duplicado, relatório legado/misto e atribuição da Calmaria.
- Testes novos do app: oito combinações naturais (dois heróis humanos substituídos por bot × duas rotas × duas fogueiras) com retomada durante cada resultado e conservação da Vida; Ressonância compartilhada preservada sem repetição. São fluxos automáticos JVM, não jogo em aparelho.
- O teste de incompatibilidade usa explicitamente `5.0-B.1`, preserva o arquivo e recupera o relatório. Os cenários que dependiam do antigo limiar de Fase 2 passaram a usar o catálogo.
- Lint: **zero erros, nove avisos**, mesmos avisos anteriores. [XML](evidencias-0.1.11/verificacao/lint.xml).

## Android executado

Emulador `emulator-5554`, Android 15/API 35 x86_64, renderização por software. App e APK de instrumentação instalados com sucesso. A suíte original de 27 testes passou primeiro em 360 dp; foi acrescentado um teste específico de apresentação das três parcelas, executado separadamente nessa largura. `scripts/test-telemetry-release.ps1` registrou as demais rodadas.

| Configuração | Execuções aprovadas | Evidência |
|---|---:|---|
| 360 dp, fonte 100% | 27 + 1 = 28 | `emulator-0.1.11-360dp.log`, `emulator-0.1.11-360dp-damage.log` |
| 320 dp, fonte 100% | 28 | `emulator-0.1.11-320dp.log` |
| 414 dp, fonte 100% | 28 | `emulator-0.1.11-414dp.log` |
| 320 dp, fonte 130% | 16 | `emulator-0.1.11-320dp-font130.log` |

**100 execuções Android aprovadas**, zero falhas finais. Os logs da tabela estão em [verificação](evidencias-0.1.11/verificacao/). A rodada de fonte ampliada executou a seleção de layouts, gestos, tema, materiais, dicas, aventura natural e apresentação de dano. Os 28 testes distintos foram cobertos nas três larguras. As capturas de dano em 320/360 dp e 320 dp com fonte 130% foram conferidas visualmente.

O teste Android novo percorre o arco natural como Ilsa, vila e preparar Ponte, seed 20261019, por comandos de bot enviados ao ViewModel de produção. Recria o ViewModel e recarrega o arquivo a cada resultado, verifica o mesmo relatório/snapshot, tenta repetir a confirmação e continua até o desfecho. Não encerra o processo Android entre esses turnos. Na campanha automática do emulador, os lobos terminaram em dois turnos e Kael em seis, sem Ressonância. Esse fluxo não reproduz os comandos humanos truncados do relato original.

O relatório exportado somou **70 de Vida efetiva dos lobos e 640 de Kael**, excluindo excesso. No chefe foram 446 de Rhen e 194 de Ilsa, com três de excesso de Rhen. [Relatório Android em Markdown](evidencias-0.1.11/360dp-damage/telemetry-evidence/natural-ilsa-vila-ponte.md) e [JSON](evidencias-0.1.11/360dp-damage/telemetry-evidence/natural-ilsa-vila-ponte.json).

O teste visual prepara deliberadamente um alvo com 3 de Vida e 2 de Guarda e aplica um golpe de 10: a tela mostra **3 em Vida · 2 na Guarda · 5 excesso**. É ferramenta de referência, separada da campanha e da amostra de cadência. [Captura em 360 dp](evidencias-0.1.11/360dp-damage/telemetry-evidence/damage-summary-360dp-font1.0.png) e [320 dp](evidencias-0.1.11/320dp/telemetry-evidence/damage-summary-320dp-font1.0.png), conferidas visualmente.

## Balanceamento: o que foi e não foi demonstrado

3.640 aventuras simuladas na exploração e 1.024 em seeds reservadas, com duas políticas. Em bot normal, a mediana de Kael foi de 4 para 7 turnos; Ressonância de zero para 30% na exploração e 21,1% na reserva. Todas alcançaram/venceram Kael; isso não valida a dificuldade com pessoas. Os dados completos e denominadores estão na investigação.

Ponte repetida continua atrasando U de Rhen e não produziu Ressonância no grupo reservado. Na seed original e na estratégia automática do Android, a luta ainda terminou sem U. Os alvos T de cadência de Centelhas não foram satisfeitos por todas as políticas. Não foi imposto Supremo pronto, imunidade, turno mínimo ou Vida adaptativa para fabricar o resultado.

## Limites e atualização

Não houve jogo manual completo nesta revisão, telefone físico, audição ou nova aventura completa em dupla local por pessoas. O teste Android é um fluxo real do app no emulador com entradas automáticas; a varredura de balanceamento é execução JVM do motor. Não são teste de diversão ou de toque humano.

Saves B.1 não são continuados com B.2: ficam preservados, com aviso e relatório exportável. Exportar o relatório anterior e iniciar nova aventura. Não desinstalar para atualizar. [Instruções](LEIA-ME-INSTALACAO.md). Não houve publicação em loja ou criação de cobranças.

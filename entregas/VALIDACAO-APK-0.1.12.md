# Validação do APK 0.1.12

22 de outubro de 2026 · coordenação do bot ao receber sinal de Ponte

## Artefato

- Pacote `br.com.ressonancia.prototype`, `versionName 0.1.12`, `versionCode 13`.
- [APK debug assinado](ressonancia-0.1.12-debug.apk), **50.349.729 bytes**.
- SHA-256 `3d86eca031493ff7eba7583d725a4ef582207a1581577b8459fe230ea341e092`; [checksum](ressonancia-0.1.12-debug.apk.sha256).
- Assinatura v2 conferida, certificado SHA-256 `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda`, mesmo das entregas anteriores. [Assinatura](evidencias-0.1.12/verificacao/assinatura.txt).
- `aapt`: minSdk 26, target/compileSdk 35, sem permissão INTERNET. [Metadados](evidencias-0.1.12/verificacao/apk-metadata.txt).
- Instalado com `adb install -r`, sem desinstalar, no emulador Android 15/API 35 x86_64. O `base.apk` extraído tem o mesmo hash do entregue. Após `force-stop`, a abertura retornou `Status: ok`, `LaunchState: COLD`; [log](evidencias-0.1.12/verificacao/cold-start.txt). Não é benchmark.

## Alteração e compatibilidade

Política `bridge-2`: verificar par público elegível antes de reservar; preservar a fusão própria de Rhen; manter o suporte de Ilsa a Rhen ainda carregando; coordenar o emissor pela borda/Iniciativa entre bots ou responder ao sinal já confirmado do humano. O ping não bloqueia todo envio. Uma reserva receptora não gera outro ping de envio.

As prioridades de U, evitar queda, controle e Elo permanecem. Não foram alterados dano, Vida de Kael (640/320), RNG, Centelhas, janela de U, regras da Ponte, IDs ou donos físicos. [Método e comparação completa](../docs/bot-ponte-0.1.12.md).

Regras `5.0-B.2`, conteúdo `0.1.0`, schema 1. Saves B.2 continuam compatíveis; os planos já confirmados não são recalculados na atualização. Novos planos usam a política corrigida. O campo opcional `HeroTurnTelemetry.botPolicyVersion` marca o herói automático como `bridge-2`; turnos humanos e registros antigos ficam `null`. O teste de relatório antigo verifica a ausência do campo. Para comparar sem misturar políticas, iniciar aventura nova. B.1 permanece incompatível/preservado para exportação.

## Compilação e JVM

[Build final](evidencias-0.1.12/verificacao/build.log): `BUILD SUCCESSFUL`. [Verificação final do core](evidencias-0.1.12/verificacao/core-final.log): `BUILD SUCCESSFUL`, após acrescentar a checagem do campo opcional ausente.

```powershell
.\android\gradlew.bat -p android :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest --offline --no-daemon --console=plain
```

- **48 testes do motor e 60 do app**, zero falhas/erros/ignorados finais; XML em [verificação](evidencias-0.1.12/verificacao/).
- Sete regressões novas do bot cobrem emissor único sob sinal simétrico nas duas Iniciativas, IDs/donos e ganho compartilhado, M de Rhen + recepção no mesmo turno, sinal sem par, Ouro/Inspirada/Em trânsito/parceiro Caído, preparação de Ilsa para sinal confirmado de Rhen, U pronto antes de Ponte, ausência de movimentos pagos, determinismo e ausência de leitura de plano secreto/monte futuro/RNG.
- Os fluxos JVM existentes percorreram as oito combinações de herói/rota/fogueira com retomada e verificaram que só o herói automático registra `bridge-2`. As regressões de confirmação única, dados legados, cartas físicas e dano continuam aprovadas.
- Lint: **zero erros e nove avisos existentes**, sem supressões. [XML](evidencias-0.1.12/verificacao/lint.xml).

## Simulação pareada

2.080 aventuras na comparação exploratória final e 2.048 em seeds reservadas (2001–2064), incluindo antes/depois, quatro padrões de sinais, duas rotas e duas fogueiras. Não são jogadores humanos independentes. Nenhuma começa com U pronto. Todas alcançaram e venceram Kael; não houve Caído na reserva, o que não valida a dificuldade com pessoas.

Na reserva, sinal dos dois lados: U de Rhen **10/256 → 204/256**, Ressonância **2/256 → 134/256**, mediana da luta **9 → 7**. Sinal só de Ilsa, bot Rhen: U **76 → 180**, Ressonância **16 → 98**, mediana **8 → 7**. Sem sinal, cada linha CSV permaneceu idêntica. No sinal só de Rhen, a Ressonância cresceu **154 → 170**, mas a disponibilidade de U de Rhen caiu **246 → 228**, com mediana condicional T6 em ambas; não há melhora universal por seed.

Dados/denominadores, fonte histórica do bot e comandos de reprodução estão na [investigação](../docs/bot-ponte-0.1.12.md). Os valores numéricos B do combate permaneceram iguais durante todo o comparativo.

## Android executado

O emulador estava ausente na primeira tentativa de instalação. O AVD já provisionado `ressonancia_api35` foi reaberto com emulator 36.2.12, sem janela, GPU por software e sem apagar dados. Só depois de `sys.boot_completed=1` foram instalados app e instrumentação. A tentativa com aparelho ausente não é contabilizada como teste aprovado.

| Configuração | Escopo | Resultado |
|---|---|---:|
| 360 dp, fonte 100% | Suíte Android completa | **29 testes aprovados**, 85,62 s |
| 320 dp, fonte 100% | Dois fluxos naturais: com/sem sinal confirmado | **2 aprovados** |
| 414 dp, fonte 100% | Mesmos dois fluxos | **2 aprovados** |
| 320 dp, fonte 130% | Mesmos dois fluxos | **2 aprovados** |

**35 execuções Android aprovadas**, zero falhas finais. Os logs `emulator-0.1.12-*.log` estão em [verificação](evidencias-0.1.12/verificacao/). A suíte completa não foi repetida nas outras larguras; os seis testes adicionais verificam os fluxos do bot/relatório nessas configurações, sem afirmar nova validação visual completa.

O teste `NaturalAdventureTelemetryTest` usa o ViewModel e o arquivo de save de produção como Ilsa, vila, preparar Ponte, seed 20261019, com entradas de bot substituindo o humano. Recria o ViewModel/recarrega o arquivo depois de cada resultado, tenta repetir a confirmação, verifica o mesmo snapshot/relatório e continua até o desfecho. Não encerra o processo Android a cada turno; o `force-stop` separado verifica somente abertura.

- **Com sinal confirmado:** Kael derrotado em T7, Rhen pronto/usado em T7, Ilsa pronta em T6 e usada em T7, **Ressonância disparada**. [JSON](evidencias-0.1.12/android/bot-bridge-evidence/natural-ilsa-bridge-signal.json) e [Markdown](evidencias-0.1.12/android/bot-bridge-evidence/natural-ilsa-bridge-signal.md).
- **Sem sinal:** vitória em T6, nenhum U/Ressonância. [JSON](evidencias-0.1.12/android/bot-bridge-evidence/natural-ilsa-no-signal.json).
- Ambos conservam 70 de dano efetivo em Vida no encontro e 640 em Kael, contando Ressonância compartilhada uma única vez. Novos turnos do bot têm `botPolicyVersion=bridge-2`, humanos `null`; os campos permanecem iguais ao restaurar o resultado.

## Limites

Nenhum telefone físico, audição ou jogo manual completo foi avaliado. O fluxo automático no Android não reproduz os comandos humanos truncados do relato inicial e não mede diversão/qualidade de cooperação. Dupla local mantém as regressões existentes de passagem/privacidade; não houve nova aventura completa jogada por duas pessoas.

Sinal humano continua sendo intenção: o bot não lê o plano oculto para garantir a entrega. Algumas ações podem falhar por interferência legal do parceiro e nem toda seed melhora em toda métrica. A Ressonância supera a faixa T anterior em algumas políticas; não foram alteradas as regras para forçar essa frequência a um alvo.

[Instalação e atualização](LEIA-ME-INSTALACAO.md). Não houve publicação em loja nem cobrança.

# Validação do APK 0.1 — revisão de interface e toque

Registro histórico do APK 0.1. A revisão atual de combate visual e seu novo pacote estão em [Validação do APK 0.1.1](VALIDACAO-APK-0.1.1.md).

Data: 20/10/2026. Fonte de regras: GDD 5.0 (`rulesetVersion` `5.0-B.1`). Este registro separa compilação, testes JVM, compilação de testes Compose, execução em Android e playtest.

## Artefato

| Item | Resultado |
|---|---|
| APK gerado | `android/app/build/outputs/apk/debug/app-debug.apk` |
| APK entregue | `entregas/ressonancia-0.1-debug.apk`, cópia idêntica pelo SHA-256 |
| Tamanho | 21.633.370 bytes |
| SHA-256 | `12ae9e7a8ce510e4b443b137facf037936e438cb2d266e561a8ac2d1ce8750bb` |
| Aplicativo | `br.com.ressonancia.prototype`, `versionCode 1`, `versionName 0.1.0`, `minSdk 26` |
| Assinatura | `apksigner verify --print-certs` passou; `C=US, O=Android, CN=Android Debug`; certificado SHA-256 `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda` |

O hash entregue também está em `entregas/ressonancia-0.1-debug.apk.sha256`. A chave debug permite instalação manual; nenhuma publicação em loja foi feita.

## Execução automatizada

Baseline antes das mudanças: `:core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --rerun-tasks --no-daemon --console=plain` passou. Naquele ponto havia 28 testes do motor e 9 testes JVM do app.

Após a revisão, foi executado em `android/`, com JDK 21 local, Android SDK 35 local, Gradle 8.11.1 e dependências já provisionadas:

```powershell
.\gradlew.bat :core:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --rerun-tasks --no-daemon --offline --console=plain
```

Resultado final: **BUILD SUCCESSFUL**, 65 tarefas executadas, em 1m02s. Os XMLs de resultado registram **34 testes do motor** e **16 testes JVM do app**, todos aprovados, sem falhas. `:app:compileDebugAndroidTestKotlin` compilou os dois testes Compose instrumentados; `:app:lintDebug` e `:app:assembleDebug` passaram. O relatório do lint registra 0 erros e 31 avisos, sobretudo versões de dependências; o build também mostrou avisos de versão XML do SDK e empacotamento de `libandroidx.graphics.path.so`.

| Camada | Verificado por execução | Escopo da evidência |
|---|---|---|
| Motor Kotlin/JVM | 34/34 testes | regras, IDs/donos, RNG, prévia/execução, Ponte, bot, eventos, ordem visual, posições lógicas e fluxo do arco |
| App JVM | 16/16 testes | persistência/retomada, dupla local, ações por ID físico, geometria e opções do arrasto, divisão visual por dono |
| Testes Compose | compilação passou; **não executados** | consequência antes do commit e drop inválido sem mudar plano/RNG |
| Lint Android | passou | análise estática da variante debug |
| APK debug | montado e assinatura verificada | pacote instalável gerado; não equivale a instalação |
| ADB | `adb devices -l`: lista vazia | nenhum aparelho ou emulador conectado |
| Instalação e playtest | **não realizados** | toque real, telas de 320/360/414 dp, fonte ampliada, leitor de tela e partida humana aguardam dispositivo |

## Implementação revisada

- Especificação curta em `docs/ux-touch-sdd.md` registra jornadas, destinos, estados, invariantes e aceite em aparelho.
- Cena, ajuda, detalhe da carta, Supremo e resolução revelam texto longo sob demanda. A cena mostra a consequência mecânica antes de confirmar. O planejamento mantém o comando principal alcançável e suporta lista acessível.
- O leque usa arrasto real em Compose: a pilha acompanha o dedo, destaca destino/custo e só chama o ViewModel após opção legal. Toque e comandos por menu continuam disponíveis. Seleção e âncoras usam IDs físicos. Drop fora ou cancelamento não envia comando.
- O core compartilha o cálculo de acerto entre prévia e execução. O caso enfraquecido do Supremo, antes divergente, usa a mesma regra. O catálogo fornece os números de mitigação exibidos.
- Eventos confirmados carregam `CardMotion` com IDs físicos, zonas, posições de mão, slot e dono. A linha do tempo apresenta compra/movimento/Ponte antes das fusões, Elo antes da promoção e carta jogada antes do descarte, sem mudar a ordem de execução do motor. Descarte e Exílio de pilhas mistas mostram uma rota por dono. A reprodução não aplica efeitos novamente.
- A tela de passagem em dupla bloqueia callbacks de cena e planejamento até liberar o aparelho. O resultado e o índice da reprodução são persistidos para retomada.

Uma revisão independente de código encontrou risco de corte do botão principal, excesso de largura do leque, alvo pequeno para fechar painel, áreas de drop transitórias, movimentos sem evidência e inversões causais na linha do tempo. Esses pontos foram corrigidos e o build integrado foi repetido. O estágio visual usa uma trilha de posições **lógicas** confirmadas pelos eventos; a trajetória não é uma captura das coordenadas do tabuleiro em tela.

## Aceite pendente em Android

Ao conectar aparelho ou emulador, instalar o APK conforme `entregas/LEIA-ME-INSTALACAO.md` e registrar: cena com consequência antes de confirmar; toque versus arrasto; carta acompanhando dedo; destinos válidos e inválidos; M grátis/pago, fusão, Ponte, slot e alvo; cancelamento/desfazer; solo e dupla com passagem; fechar/reabrir em cena, plano e resolução; velocidades, pausa e movimento reduzido; 320/360/414 dp, fonte ampliada e leitor de tela. Nenhuma dessas verificações foi alegada como concluída aqui.

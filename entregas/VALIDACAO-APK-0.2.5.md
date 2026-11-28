# Validação — Ressonância 0.2.5

28/10/2026 · pacote `br.com.ressonancia.prototype` · versionCode 31 · Android mínimo API 26 · protocolo remoto 2 (inalterado).

**Regras:**
- **`5.0-T.2`** continua o padrão para aventuras e salas novas;
- **`5.0-T.1`** continua mantida para saves e salas existentes;
- **novo:** o candidato **`5.0-T.3-cand4`** pode ser escolhido de propósito, só em aventuras **locais**. Para isso, ligue o interruptor "Regras de teste (T.3 candidato)" em Início › Nova aventura. Ele vem desligado. [O que o candidato muda e como foi medido](../docs/ruleset-5.0-T.3-cand4.md) · [protocolo do teste com pessoas](../docs/playtest-humano-T3V4.md).

O servidor não mudou: continua o 0.2.4, que recusa o candidato, como qualquer versão de regras não suportada.

## Entrega

- [APK debug assinado](ressonancia-0.2.5-debug.apk): **61.300.322 bytes**, [SHA-256](ressonancia-0.2.5-debug.apk.sha256) `71615f223633d6f1d7f849858a66ca698656ff1c944d8e3f0a0e151d5bfcc836`. O `aapt2` confirma code 31 / 0.2.5.
- O certificado debug tem SHA-256 `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda`, o mesmo das versões anteriores (conferido com `apksigner verify --print-certs`). Por isso o APK atualiza por cima do 0.2.4 sem perder dados.
- Servidor: use o [servidor 0.2.4](ressonancia-server-0.2.4.zip). Não há servidor 0.2.5.

## O que foi executado

| Verificação | Resultado |
|---|---|
| JVM core (com digests de 200 seeds: `BOT_DIGEST_SEEDS=200 BEHAVIOR_DIGEST_SEEDS=200`) | **223** testes, 2 ignorados (opt-in), 0 falhas. Goldens T.1/T.2 byte a byte iguais ao backup |
| JVM app | **135** testes, 0 falhas. Inclui `PlaytestRulesetTest` (10): padrão T.2, opção ligada leva ao candidato, save e retomada do candidato, save desconhecido recusado, bytes do save T.2 inalterados |
| JVM servidor | **43** testes, 0 falhas. Código do servidor idêntico ao 0.2.4 |
| `assembleDebug`, `assembleDebugAndroidTest` | compilam |
| Emulador API 35, 414 dp (828×1472, densidade 320), fonte 100%, classe por classe, com o 0.2.5 instalado e a versão conferida | **24 de 25 classes aprovadas**, entre elas a nova `PlaytestRulesetTest` (4/4: interruptor desligado por padrão, alvo ≥48 dp, etiqueta só com a opção ligada, solo e dupla) e `UsabilityAccessibilityTest` (13/13) |
| Falha restante | `DamageAccountingPresentationTest`: "The component is not displayed" (texto cortado no painel de 128 dp). Já falhava com o APK 0.2.4 original; não é regressão |

**Simulação do candidato (JVM, perfis de jogador, não pessoas):** 1.200 seeds e 67.200 aventuras por braço. Resultado: 18 de 23 metas da régua revisada e guardas G1–G6 válidas. Dupla local com 800 seeds e 0 violações. Detalhes em [ruleset-5.0-T.3-cand4.md](../docs/ruleset-5.0-T.3-cand4.md).

**Incidente durante a validação:** a primeira regressão no emulador foi descartada. O emulador (2 GB) quebrou e voltou ao APK 0.2.4 instalado antes. A regressão válida foi refeita reinstalando o 0.2.5 e conferindo `versionName=0.2.5` a cada reinício.

## O que não foi feito

- **Nenhuma partida em telefone físico nem com pessoas.** O teste com pessoas é o próximo passo ([protocolo](../docs/playtest-humano-T3V4.md)).
- **Nenhuma aventura completa com o candidato jogada no emulador.**
  - O teste instrumentado só cobre o interruptor e a etiqueta.
  - A Carga 3 na cena do Portão e o Juízo no turno 1 estão cobertos só por testes JVM.
- **A classe remota (`RemoteRoomInteractionTest`) não foi reexecutada nesta versão.**
  - Os arquivos remotos do app e do core e o protocolo estão byte a byte iguais aos do 0.2.4, que passou 10/10 contra um servidor 0.2.4 isolado.
  - Portanto, o app 0.2.5 com o servidor 0.2.4 deve se comportar como o 0.2.4, mas isso não foi exercitado.
- **Não verificado:** a etiqueta "Regras de teste" no cabeçalho do combate em 320 dp com fonte 130%, e o TalkBack real.
- Nada foi publicado em loja e nenhuma cobrança foi criada.

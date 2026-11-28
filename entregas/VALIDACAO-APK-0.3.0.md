# Validação — Ressonância 0.3.0

28/10/2026 · pacote `br.com.ressonancia.prototype` · versionCode 32 · Android mínimo API 26 · targetSdk 35 · protocolo remoto 3 (compatível desde 2; nível de visão 4).

**Regras:**
- **`5.0-J.1`** (conteúdo `0.3.0`) é a jornada de cinco atos, em solo com bot, dupla no mesmo aparelho e dupla remota em sala de Jornada. Ela é o modo de "Nova jornada". [Especificação](../docs/jornada-0.3.0.md) · [calibração por simulação](../docs/jornada-0.3.0-calibracao.md) · [jornada remota](../docs/multiplayer-jornada-0.3.0.md).
- **`5.0-T.2`** continua o padrão para aventuras clássicas e salas clássicas novas. **`5.0-T.1`** continua mantida para saves e salas existentes. Os bytes do save T.2 não mudam.
- **`5.0-T.3-cand4`** segue selecionável só na aventura clássica local, em Mais › Regras de teste. Ele não está em `supportedRulesets` do servidor, então continua recusado nas salas.

## Entrega

- [APK debug assinado](ressonancia-0.3.0-debug.apk): **62.591.497 bytes**, [SHA-256](ressonancia-0.3.0-debug.apk.sha256) `c7e569558b8a5523a16edc7db8893d117fea4b72a669b7124982fa66d031a94e`. O `aapt2` confirma pacote, versionCode 32, versionName 0.3.0, minSdk 26 e targetSdk 35.
- O certificado debug tem SHA-256 `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda`, o mesmo de 0.2.5 (conferido com `apksigner verify --print-certs`). A assinatura é a mesma das versões anteriores.
- [Servidor 0.3.0](ressonancia-server-0.3.0.zip): **4.882.886 bytes**, [SHA-256](ressonancia-server-0.3.0.zip.sha256) `fec3ad59c0b2c1c6ddc60502a87f963d1e262e4335675f588f65e506305dda46`. Use-o para salas de Jornada. Salas clássicas T.1/T.2 continuam abrindo.
- Evidências: [entregas/evidencias-0.3.0](evidencias-0.3.0/) (logs de JVM, dois logs instrumentados, três roteiros de toque e capturas).

## O que foi executado

| Verificação | Resultado |
|---|---|
| JVM core (com digests de 200 seeds: `BOT_DIGEST_SEEDS=200 BEHAVIOR_DIGEST_SEEDS=200`) | **283** testes, 2 ignorados (opt-in), 0 falhas. Inclui os goldens T.1/T.2 |
| JVM app | **163** testes, 0 falhas |
| JVM servidor | **49** testes, 0 falhas. Inclui `JourneyRoomTest`: dois clientes-bot por HTTP até `FINISHED`, com reinícios, decks e mercador validados e idempotentes, dados privados fora da visão do parceiro, e cliente 0.2 recusado com mensagem clara sem alterar a sala |
| `assembleDebug`, `assembleDebugAndroidTest` | compilam (`BUILD SUCCESSFUL` no log de gate) |
| Lint | não consta dos logs desta entrega |
| Emulador API 35, 360×640 dp (versão final), classe por classe, versionName 0.3.0 conferido | **30** classes, **29** aprovadas, incluindo `PolishV2LayoutTest` (7/7) e `RemoteRoomInteractionTest` (10/10) contra o servidor 0.3.0 local. O `RemoteRoomInteractionTest` cobre o caminho de sala clássica |
| Emulador API 35, primeira passagem em 414 dp (conforme a integração; o log não traz cabeçalho) | 29 classes, 28 aprovadas (mesma falha) |
| Falha restante | `DamageAccountingPresentationTest`: "The component is not displayed". Já falhava com 0.2.4 e 0.2.5; não é regressão desta versão |
| Jogo no emulador por roteiro de toques adb (não por pessoa) | três sessões, descritas abaixo |

**Jogo no emulador (roteiro de toques, não pessoas):**
- **Jornada 1, solo com Rhen (Ilsa pelo bot), 360 dp:** a dupla perdeu para Kael no turno 10, com Kael ainda em 119 de 640 de Vida. Na repetição com Vida cheia, venceu. Cinco de cinco atos concluídos. Ao fim, **+75 ◆ nesta jornada**, mais **+10 ◆** pela conquista da primeira vitória sobre Kael, e saldo de **85 ◆**. Depois, compra de Corte Solar por 20 ◆ (primeira compra) e uma segunda por 40 ◆. Roteiros: `play-log-1.txt` e `play-log-2.txt`.
- **Jornada 2, 414 dp:** o roteiro chegou ao ato 3 e parou depois da escolha desse ato (`play-log-3.txt` termina em `STOP act3`). Há capturas do mercador nesse tamanho (`414-j-merchant*.png`). Esta sessão não comprova a compra em 414 dp além do que as capturas mostram.
- Telas de deck, bênção, combate com três inimigos e coleção aparecem nas capturas da pasta de evidências.

**Simulação (calibração, perfis de jogador, não pessoas):**
- Harness `JourneyPlaytestHarness`: 1.000 seeds (antes, 600) em solo e dupla no mesmo aparelho, decks padrão e aleatório, coleção base e toda, 40 cenários de 1.000 jornadas. Foram 122.000 jornadas concluídas, com 0 violações de invariante.
- Kael para competentes: mediana de 6 turnos (bot, coop, ego) e 7 (caut). Derrota do novato (nov+nov) na primeira tentativa contra Kael: **8,1%** [IC95 6,9; 9,3]; com ruído de 20%, **17,8%**. Competentes: 0 de 2.000 derrotas.
- Degrau Kael / ato 4: **1,00–1,16** sem ruído e 1,03–1,17 com ruído (antes, 2,20–3,78). Meta ≤ 1,6.
- Vida perdida % monotônica de ato a ato nos cinco pares. Cooperar segue mais rápido que jogar sozinho em Kael (coop 6,31 contra ego 6,42 turnos), mas com diferença menor que antes (0,32).
- Kael passa de 600 para **640** de Vida; Fase 2 em `maxHp / 2` (320). Nenhuma carta nova domina. Nenhuma bênção isolada move a derrota de Kael em mais de 3,8 pp.
- **Limites declarados** (calibração, §9):
  - A curva ficou **plana**: Kael é o pico, por pouco.
  - Para o novato, o elite pesa mais em Vida perdida (44%) que Kael (39%), embora quase nunca perca a luta.
  - As margens são estreitas: 8,1% contra teto de 10%; 17,8% contra teto de 20%.
  - Quatro bênçãos rendem quase nada (Cristal Quebradiço, Gelo e Brasa, Elo Reforçado e Ponte Protetora, com no máximo 0,05 turno de efeito). Alerta de design, não corrigido.
  - Os perfis são substitutos heurísticos. A transferência para pessoas é hipótese (H).

## Incidentes

- **Queda do emulador:** o emulador quebrou uma vez e voltou ao APK 0.2.4 instalado antes. A instalação do 0.3.0 foi refeita e a versão conferida em `versionName=0.3.0` depois da reinicialização.
- **Capturas em branco:** com renderização por software (swiftshader) as capturas saíram em branco. A coleta passou a usar `-gpu guest`.
- **Crash ao abrir Mais:** o emulador revelou um crash causado pela altura de linha em Em/Sp no rótulo de `OutlinedTextField`. Foi corrigido antes da entrega.
- **Polimento v2:** a jornada terminada não é mais oferecida como "Continuar" (aparece "Última jornada concluída"); a barra de ação fixa "Confirmar escolha" ficou nas cenas da jornada; as siglas curtas dos atos entraram na faixa de mapa; alvos do combate com três inimigos ganharam chips e texto de intenção; cartas do modo têm o mesmo tamanho; o painel de sinergias do deck foi redimensionado; o preço da primeira compra aparece como ~~40~~ 20.

## O que não foi feito

- **Nenhuma partida com pessoas.** Os testes de jogo foram roteiros automáticos e simulação.
- **Nenhum telefone físico.** Nenhum aparelho real foi usado.
- **Dupla remota de jornada não jogada no emulador.** Ela foi coberta pelo `JourneyRoomTest` na JVM, com dois clientes-bot por HTTP. A UI remota da jornada não foi exercitada em aparelho.
- **Dupla no mesmo aparelho:** não jogada além da tela de preparo.
- **Candidato T.3:** não jogado nesta versão.
- **TalkBack, fonte a 130%, 320 dp:** não verificados nesta versão.
- **Atualização sobre 0.2.5 com save e relatório preservados:** não consta nos logs desta entrega. A assinatura é a mesma, mas esse teste não foi registrado.
- **Limites visuais conhecidos:** no combate com três inimigos, os quadros dos lobos se sobrepõem, porque o sprite é mais largo que a faixa. A barra fixa pode cobrir uma opção selecionada lá embaixo na lista. O teste de layout mostra os números base do ruleset (Eco-Lobo 55), não a tabela de nível.
- **Arte provisória:** seis cartas novas usam arte provisória, exceto Corte Solar. A Sentinela Ancestral usa a arte da Lasca de forma provisória. Os fundos dos atos e o mapa seguem pendentes.
- Nada foi publicado em loja e nenhuma cobrança foi criada. Não há anúncio, SDK, rede de compras nem compra com dinheiro.
</content>

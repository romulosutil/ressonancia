# Validação — Ressonância 0.2.1

24/10/2026 · pacote `br.com.ressonancia.prototype` · versionCode 27 · Android mínimo API 26 · protocolo remoto 2. Regras `5.0-T.1`, conteúdo `0.2.0`, bot offline `bridge-7-elo-janela` e save offline schema 1 preservados.

## Entrega e escopo

- [APK debug assinado](ressonancia-0.2.1-debug.apk), [SHA-256](ressonancia-0.2.1-debug.apk.sha256): `e2ba833819cf34bbd52bfdce23eb00dd3ce2487fb84a52af89f6c5f91520a4c6`.
- [Servidor JVM](ressonancia-server-0.2.1.zip), [SHA-256](ressonancia-server-0.2.1.zip.sha256): `2ff73ff1dd75a2d272e79ccf406546f091929a983aac4a89fea2d024b50a2511`.
- Assinatura debug SHA-256 `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda`, mesma das entregas anteriores. Verificada com `apksigner verify --print-certs`.
- [Instalação](LEIA-ME-INSTALACAO.md) e [contrato de gameplay/endereço](../docs/multiplayer-gameplay-0.2.1.md).

O autor relatou conexão entre dois celulares físicos na 0.2.0. O print e o relatório não validaram gameplay: a interface de listas impediu compreender as ações. A revisão substitui essa tela pelos componentes reais da aventura, arena, mão, alvos, plano e reprodução. A troca de endereço conserva a identidade da conexão e sua caixa de saída.

## Compilação e JVM

Build offline com JDK 21 e Gradle do projeto: `:core:test :server:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug :server:distZip`. Resultado **BUILD SUCCESSFUL**. Lint: zero erros e 12 avisos existentes.

| Módulo | Testes | Falhas/erros |
|---|---:|---:|
| Motor | 110 | 0 |
| App | 102 | 0 |
| Servidor | 17 | 0 |

Os testes novos verificam assistência calculada pelo motor central, Elo por posições públicas, remoção de nomes/compras/fusões/descartes secretos da reprodução, snapshots sem monte/RNG/plano alheio, retomada do resultado sem reiniciar animação e abertura de salas antigas sem replanejar ou reescrever. Cartas apenas movidas usam tipo/rank público sem inventar uma habilidade secreta. Permanecem aprovadas as aventuras HTTP completas pelas duas rotas, reinício, efeitos únicos, falhas de gravação, concorrência e IDs/donos.

[Build](evidencias-0.2.1/verificacao/build.log) · [contagens JVM](evidencias-0.2.1/verificacao/jvm-results.json) · [lint](evidencias-0.2.1/verificacao/lint-results-debug.xml) · [assinatura](evidencias-0.2.1/verificacao/signature.txt).

## Android executado

Emulador Android 15 / API 35, 828×1472, densidade 320, largura 414 dp, fonte 100%. Instalado por cima da 0.2.0 com `adb install -r`, sem desinstalar. Servidor de teste real e isolado na porta 18082; segundo participante por cliente HTTP autenticado. Fixtures não acessam a sala humana da porta 18080.

**21 testes Android aprovados** no APK entregue:

- Seis remotos: criar/entrar e votar na cena real; tocar carta/alvo com Rhen e Ilsa, confirmar e mostrar efeitos reais na animação; concluir leitura dos dois participantes e retomar; editar endereço durante criação pendente; mudar para outro endereço da mesma sala preservando identidade/pedido/rascunho; recusar candidato inválido sem trocar o endereço; recuperar confirmação cuja resposta foi perdida; pedir decisão explícita para passar vazio; abrir conexão dentro da arena.
- Quinze dos fluxos compartilhados: quatro de aventura natural/telemetria, dois de Impacto, quatro de alvo direto, dois de reprodução cooperativa, um de layout, um de cancelamento do arrasto e um de consequência narrativa.

[Execução final 414 dp](evidencias-0.2.1/verificacao/android-delivery-414dp.log). Os **seis testes remotos também passaram em 320 dp, fonte 130%**, totalizando 27 execuções Android aprovadas nesta matriz. [Execução compacta](evidencias-0.2.1/verificacao/android-delivery-320dp-font130.log). Tamanho, densidade e fonte do emulador foram restaurados depois.

Na rodada intermediária, 19/21 passaram: uma captura do diálogo tinha duas raízes Compose e a captura de Impacto sofreu timeout no PixelCopy durante compilação simultânea. O seletor da captura foi corrigido e a rodada completa repetida após o build: **21/21 aprovados**. As capturas remotas passaram depois a usar screenshot da janela completa, incluindo diálogos; mudança somente no APK de testes. Logs intermediários são conservados como diagnóstico, sem contar como aprovação.

Capturas da arena de Rhen/Ilsa, resolução e editor de conexão foram inspecionadas visualmente. Elas mostram ações preparadas ou confirmadas por testes, e não uma partida humana. [Rhen](evidencias-0.2.1/arena-414dp/real-arena-rhen-attack-planned.png) · [Ilsa](evidencias-0.2.1/arena-414dp/real-arena-ilsa-card-planned.png) · [reprodução confirmada](evidencias-0.2.1/arena-414dp/real-confirmed-playback.png) · [arena compacta](evidencias-0.2.1/arena-320dp-font130/real-arena-rhen-attack-planned.png) · [editar servidor com fonte ampliada](evidencias-0.2.1/arena-320dp-font130/server-editor-inside-gameplay.png).

Após as duas rodadas, abertura fria executada. Hash do APK instalado igual ao entregue. Save e relatório offline reais continuaram com os mesmos hashes de antes da atualização/testes:

| Arquivo privado offline | SHA-256 antes e depois |
|---|---|
| `ressonancia_save_v1.json` | `f490260e61435eafe3fd5e9f63f1c15e1ff10cbe4ecf1d6ee07faddcc5c79dcf` |
| `ressonancia_latest_report.json` | `b9386d55b9a1eeb684a69535112bc10dff55d2035203a7eafda31232313f7d61` |

[Abertura fria](evidencias-0.2.1/verificacao/cold-start.txt) · [hash instalado](evidencias-0.2.1/verificacao/installed-apk-sha256.txt) · [arquivos anteriores](evidencias-0.2.1/verificacao/save-before.txt) · [arquivos posteriores](evidencias-0.2.1/verificacao/save-after.txt).

## Servidor e conservação

Servidor principal atualizado em `http://192.168.15.197:18080`, bind `0.0.0.0`, protocolo 2 confirmado por `/health` no endereço LAN. O processo anterior foi parado pelo script que verifica classe e diretório do projeto; a distribuição nova foi instalada e iniciada com o mesmo diretório de dados. JARs do motor/servidor coincidem com os da instância isolada testada.

Os **sete arquivos de salas existentes**, incluindo `MKT7GQLR`, têm SHA-256 idênticos antes/depois. Não houve exclusão, reset, nova resolução ou substituição de credenciais. Nenhuma regra de firewall foi criada ou alterada nesta revisão. Os arquivos privados com tokens/snapshots não fazem parte da entrega.

[Saúde e upgrade](evidencias-0.2.1/verificacao/server-upgrade.json) · [hashes anteriores](evidencias-0.2.1/verificacao/server-rooms-before.json) · [hashes posteriores](evidencias-0.2.1/verificacao/server-rooms-after.json).

Os dois celulares precisam atualizar o APK sem desinstalar; o servidor novo usa protocolo 2. Resultados de salas antigas sem os novos eventos animados exibem o resumo persistido. Resultados novos usam a reprodução filtrada. Código e credencial já salvos continuam valendo. Trocar um endereço exige alcançar a mesma instância/dados; não migra salas entre servidores independentes.

O servidor isolado de testes da porta 18082 foi parado ao concluir; o principal da porta 18080 continuou respondendo com protocolo 2.

## Limites

Não instalei nem joguei este APK em telefone físico. A avaliação humana da nova interface nos dois celulares permanece pendente. Testes de emulador + HTTP comprovam os fluxos descritos e efeitos do motor, sem comprovar diversão ou balanceamento humano. Não há hospedagem pública/HTTPS, contas, IA conectada, loja ou cobranças. O Diário/perfil offline não recebe progresso remoto.

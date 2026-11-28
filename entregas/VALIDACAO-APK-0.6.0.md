# Validação — Ressonância 0.6.0

05/11/2026 · pacote `br.com.ressonancia.prototype` · versionName 0.6.0 · versionCode 44 · Android mínimo API 26 · targetSdk 35 · protocolo remoto 3 (igual ao 0.3.0).

**O que mudou em relação à 0.5.1: Voltéria como era futura, offline e sem Diamantes; 13 técnicas emprestadas, nenhuma à venda; três cartas novas no Presente; coleção v2 com Diamantes por descoberta e a Crônica; loja como catálogo e posse com fonte; Narrador offline com registro de cada decisão; bot do solo por utilidade; paridade das técnicas medida em simulação.** O motor (`:core`) e o app mudaram. No servidor, só mudou a compatibilidade: a vista traduzida para apps 0.2.2 (`LegacyViewCompat`) e a recusa de sala com as regras do jogo local (J.2). O protocolo e as regras das salas não mudaram, e o servidor publicado continua o 0.3.0.

## O que mudou em relação à 0.5.1

A 0.6.0 foi feita em 10 etapas. As Etapas 0 a 2 não têm relatório final próprio; o link vai para o contrato.

- **Etapa 0, coleção sem perda** ([contrato](../docs/prompts-0.6.0/etapa-0-colecao-sem-perda.md)). Um arquivo de coleção de versão mais nova é recusado sem gravar nada. Um arquivo ilegível é guardado como `.corrupt`, e o jogo volta ao `.bak`.
- **Etapa 1, efeitos das cartas como dados** ([contrato](../docs/prompts-0.6.0/etapa-1-effect-interpreter.md)). `EffectOp`, `LegacyCardCompiler` e `EffectInterpreter`. Nada muda para o jogador: os replays gravados ficaram idênticos.
- **Etapa 2, três cartas do Presente** ([contrato](../docs/prompts-0.6.0/etapa-2-cartas-do-presente.md), [paridade do Presente](evidencias-0.6.0/sidegrade-presente.md)). Bigorna Firme, Runa da Fissura e Ponte de Geada, no ruleset `5.0-J.2`, só na jornada local. A jornada remota continua no J.1. A Bigorna passou na paridade e está à venda. A Runa e a Ponte de Geada falharam e ficaram fora da venda. 5 das 6 cartas que já eram vendidas também falham na tolerância e continuam à venda (decisão D1, abaixo).
- **Etapa 3, coleção v2 e Crônica** ([relatório](evidencias-0.6.0/etapa-3-relatorio.md)). A coleção passou para `ressonancia_collection_v2.json`. O Diamante agora paga por descoberta: rota nova paga, rota repetida diz "Já descoberto". O final paga 5 ◆ uma vez por perfil, em vez de 20 a cada jornada concluída. A migração da v1 não estorna nada: saldo, cartas, deck e compras ficam iguais. A Crônica grava as escolhas do Presente. Orçamento do Presente: P = 90, C = 260, r = 0,346.
- **Etapa 4, Voltéria** ([relatório](evidencias-0.6.0/etapa-4-relatorio.md)). Era futura de Solvarra, aberta depois de concluir o Presente. Cinco atos, só offline (solo e dupla no aparelho). Regra Sobrecarga nos turnos 4, 8 e 12, e a cada 2 turnos na Fase 2 da Aurora. Cinco ecos que leem a Crônica. Códex na Coleção. Piloto sem Diamantes. APK `0.6.0-dev.4`.
- **Etapa 5, técnicas de Voltéria** ([relatório](evidencias-0.6.0/etapa-5-relatorio.md)). 6 cartas de Rhen, 6 de Ilsa e a Ponte Alvorada Dupla, fora da loja. Chegam emprestadas: cada luta vencida que não é a final deixa cada herói escolher 1 de 2, e a oficina empresta a Alvorada. O motor ganhou Sincronia, golpe adiado (Sentença em Contagem), corte de Carga por carta e bônus no próprio próximo Ataque. Orçamento de Voltéria: P = 155, C = 520, r = 0,298. O crédito retroativo do piloto está pronto e dormente. APK `0.6.0-dev.5`.
- **Etapa 6, loja e direitos** ([relatório](evidencias-0.6.0/etapa-6-relatorio.md)). A loja virou um catálogo de 25 itens, e a posse virou um direito com fonte. Nenhum preço nem regra mudou. Textos novos: a fonte no detalhe da carta, "Emprestada até o fim desta jornada" no mercador e a linha "Eras abertas" na Coleção. Pacotes e mundo pago existem só como dado, sem preço, sem venda e sem tela. APK `0.6.0-dev.6`.
- **Etapa 7, Narrador offline** ([relatório](evidencias-0.6.0/etapa-7-relatorio.md)). Cada cena de ato e cada oferta de bênçãos viram uma proposta só de IDs. Um validador confere a proposta contra o catálogo e um orçamento de ameaça, e a decisão é gravada antes de ser aplicada. O único provedor decide o mesmo que antes. Sem IA, sem chave, sem rede. O relatório local ganhou "Decisões do mestre (cenas preparadas)". APK `0.6.0-dev.7`.
- **Correção de 04/11/2026, promoção pelo Elo** ([ROADMAP](../docs/ROADMAP.md), "Correções durante a 0.6.0"). Só apresentação. O evento `CardPromoted` ganhou o nome da carta promovida e o da carta que promoveu, em campos opcionais, removidos para clientes 0.2.2. O texto diz quem promoveu qual carta e que não é fusão.
- **Etapa 8, bot por utilidade** ([relatório](evidencias-0.6.0/etapa-8-relatorio.md), [medição](evidencias-0.6.0/etapa-8-medicao.md)). O parceiro bot do solo (`bridge-8-utilidade`) testa as sequências possíveis numa cópia da luta e fica com a que deixa a dupla melhor. A coordenação de antes (Ponte, Supremo, promoção, sinais) continua regra. O bot respeita o pedido de promoção do humano. O bot antigo ficou congelado para os harnesses. O relatório local ganhou "Decisões do bot". APK `0.6.0-dev.8`.
- **Etapa 9, paridade das alternativas** ([relatório](evidencias-0.6.0/etapa-9-relatorio.md), [medição](evidencias-0.6.0/etapa-9-medicao/sidegrade-volteria.md)). As 13 técnicas foram medidas em simulação contra a carta que cada uma substitui. Pela D1-A, 4 estão aptas: Fornalha Azul, Último Compasso, Fio Condutor e Ignição Compartilhada. Nenhuma foi posta à venda, e o teste `SidegradeSaleGateTest` impede vender carta sem aprovação. Nada muda para o jogador. Não houve build novo: o `0.6.0-dev.8` foi só recompilado.

## Entrega

- [APK debug assinado](ressonancia-0.6.0-debug.apk): **53.388.464 bytes**, [SHA-256](ressonancia-0.6.0-debug.apk.sha256) `f3d06b41e4824330a26d492b59ee8a498fc8806b86203441e2779be67a8bb2c6`. É o `app-debug.apk` do build final, copiado sem alteração. Segundo o `aapt2`: versionCode 44, versionName 0.6.0, minSdk 26, targetSdk 35.
- Certificado debug SHA-256 `b32160ef…cbecda` (conferido com `apksigner verify --print-certs`), o mesmo das versões anteriores: atualiza por cima da 0.5.1 sem desinstalar.
- **Servidor: sem entrega nova.** O publicado continua o 0.3.0 ([zip](ressonancia-server-0.3.0.zip)), protocolo 3. Na árvore, o código do servidor mudou em dois pontos, conferidos contra o backup `.work-backups/pre-correcao-etapa2-20261101/`:
  - `LegacyViewCompat.kt`: os mapeamentos dos inimigos, cartas e eventos novos para a vista dos apps 0.2.2 (Etapas 2, 4 e 5);
  - `RoomService.kt`: uma sala pedida com um ruleset de cartas colecionáveis que não seja de jornada remota (o J.2 local) é recusada com 409 "VERSION" (Etapa 2). O app 0.6.0 não pede essa sala: a jornada remota usa o J.1.

  Os testes do servidor passaram de 49 (0.5.1) para 51: 50 antes da Etapa 3 e 51 desde a Etapa 5. O `RemoteProtocol.kt` do motor é igual ao de antes da Etapa 1, exceto pelo nome da constante do ruleset remoto (`remoteJourneyRuleset`, ainda J.1). Pela leitura do código, o app 0.6.0 não exige servidor novo.
- Evidências em [evidencias-0.6.0](evidencias-0.6.0/): os relatórios das etapas, as medições das Etapas 8 e 9 e o log da bateria de fechamento em `fechamento/gate-gradle.log`.

## O que foi executado

| Verificação | Resultado |
|---|---|
| `.\android\gradlew.bat -p android :core:test :server:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest --offline --no-daemon --console=plain --rerun-tasks` (log em [evidencias-0.6.0/fechamento/gate-gradle.log](evidencias-0.6.0/fechamento/gate-gradle.log)) | Motor 665 (6 ignorados, opt-in) · servidor 51 · app 343 · lint 0 erros (19 avisos: os 7 de antes e 12 de "versão mais nova disponível" de dependência) |
| Aparelho | Não foi testado em aparelho. Nenhum telefone estava ligado ao adb, e o emulador do projeto não subiu: com WHPX, ele trava na inicialização desde 02/11 (4 tentativas). Em 05/11 a emulação por software (`-accel off`) fechou sozinha em menos de 1 minuto, com o aviso "x86_64 emulation may not work without hardware acceleration". Os testes instrumentados foram só compilados (`assembleDebugAndroidTest`). |
| Bateria ao fim de cada etapa (relatórios das Etapas 3 a 9) | Verde, 0 falhas. Na Etapa 9: motor 665 (6 ignorados), servidor 51, app 343, lint 0 erros e 7 avisos, 15 goldens idênticos |
| Medições em simulação | Etapa 2: paridade do Presente (36.000 jornadas). Etapa 8: bot antigo × bot novo. Etapa 9: paridade das 13 técnicas, 3.000 sementes por braço, e 75 ajustes rodados à parte. Todas com bots e com o perfil substituto `NOVATO`, não com pessoas |
| Auditorias independentes, só de leitura | Etapas 4 a 9: nenhum achado alto aberto. Achados corrigidos ou registrados nos relatórios |

## Decisões do autor que ficaram no padrão A

Nenhuma destas foi decidida pelo autor. A 0.6.0 sai com o padrão. Mudar qualquer uma é trabalho de outra etapa.

- **D1 = D1-A (tolerância de paridade ±0,5 turno e ±3 pp).** Em Voltéria, 4 das 13 técnicas estão aptas, e nenhuma está à venda. No Presente, 2 cartas passam, e a loja não mudou: 5 das 6 cartas já vendidas falham e continuam à venda, contra eras §2.3. A Etapa 9 calculou as opções D1-B a D1-E ([relatório](evidencias-0.6.0/etapa-9-relatorio.md) §8).
- **PS-1 A:** não ligar a venda das técnicas aptas. Com só 4 à venda, r(Voltéria) = 0,969, fora da faixa.
- **PS-2 A:** o solo real (`nov+bot`) é medido e relatado, mas não entra no veredito.
- **PS-3 A:** a Alvorada só passa se passar com os pesos do catálogo **e** com (g) = (h) = 0. Ela falha pelo `nov+nov`.
- **PS-4 A:** com 9 técnicas reprovadas, r(Voltéria) sai da faixa, e nada muda no orçamento agora.
- **PS-5 A:** os ajustes de número que destravariam técnicas ficam como hipótese T, fora do catálogo.
- **PB-1 A:** aceitar que o bot melhor deixa o solo um pouco mais fácil (derrota na Aurora −2,5 e −2,2 pp em simulação). Nada foi recalibrado.
- **PB-2 A:** os dois bots só foram comparados em simulação. Não há interruptor "Bot anterior" no app.
- **PB-3 A:** o porquê de cada jogada do bot fica só no relatório local ("Decisões do bot"), não na tela.
- **PB-4 A:** o empréstimo do bot por variedade (lugar novo no deck, depois rotação) basta.
- **PB-6 A:** a paridade de Voltéria foi medida com o bot novo, e a do Presente com o bot antigo.

Sem opção com letra no relatório; ficaram como estão (nada aplicado):
- **PN-1:** a variação "roguelike" por semente do modo grátis foi adiada. Hoje cada opção tem um só encontro. Adiar uma regra D precisa do sim do autor.
- **PN-2:** os pontos de ameaça continuam B/T, sem remedição. A simulação vai contra eles: "sinal" pesa menos que "mercado".
- **PN-3:** toda jornada nova usa a semente fixa `20261019`. Layout, bênçãos, empréstimos e lutas se repetem pela mesma rota.
- **PN-4:** não há provedor pago. Layout de Prova e oferta de bênçãos seguem a semente.
- **PA-2:** não está definido quem "joga de graça" em Voltéria se ela virar compra. Hoje ela é piloto grátis.
- **PA-3:** quem explora todo o Presente termina com 30 ◆ parados, 10 a menos que uma carta. Nada mudou.

Fechadas pelo autor: PA-1 (A, em 03/11) e PB-5 (A, em 04/11). Também abertas, sem padrão aplicado: D2 (Voltéria grátis ou compra), D3 (nomes), D4 (Pontes com a dupla em pose) e D7 (a "Rota de manutenção" do ato 1 de Voltéria).

## O que não foi feito ou não está provado

- **Nenhuma partida com pessoas registrada desde a 0.3.0.** A única exceção é um relato do autor no `0.6.0-dev.7` (solo, com Rhen), que levou à correção do texto da promoção. A 0.6.0 final não foi jogada por ninguém. A última validação humana registrada é das versões até a 0.2.5: o jogo foi aprovado, mas a jogabilidade foi considerada "vazia".
- **Teste em aparelho:** o que houve no fechamento está na linha "Aparelho" acima. Nas Etapas 0 a 9, nenhum (P7): o emulador do projeto travou na inicialização do WHPX de 02/11 a 04/11. Os testes instrumentados novos das etapas foram só compilados.
- **Simulação não é playtest.** Os números do bot (Etapa 8) e da paridade (Etapas 2 e 9) vêm de bots e do perfil `NOVATO`. Na Etapa 9, o veredito foi decidido só pela Aurora em `nov+nov` (P21).
- **Dupla remota não testada.** Nem o app 0.6.0 com o servidor 0.3.0, nem com um servidor da árvore atual, em aparelho. Com o servidor 0.3.0, a promoção pelo Elo aparece sem o nome das cartas na reprodução remota.
- **Cuidados com o save (P6):**
  - um APK antigo instalado por cima (0.5.1 ou anterior) volta a ler e gravar o arquivo antigo da coleção (v1). O que for ganho nele não chega à coleção v2, e a 0.6.0 ignora esses ganhos ao voltar;
  - voltar a um APK anterior apaga o registro do Códex na próxima gravação, porque o arquivo antigo não conhece essa chave;
  - o emulador do projeto reverte o APK ao reiniciar: em todo teste em aparelho, conferir o versionName antes.
- **Arte de Voltéria provisória (P10):** fundos desenhados pelo jogo, inimigos tingidos e a arte da carta substituída nas 13 técnicas.
- **Pendências abertas:**
  - **P5:** r(Presente) = 0,346, encostado no teto de 0,35. Tirar uma carta da loja ou criar conquista nova quebra o teste.
  - **P13:** documentos divergem do código no desconto da primeira compra e no total de Voltéria (12/480 × 13/520).
  - **P14:** nenhum teste fixa, byte a byte, o texto da prévia das opções contra a dev.6.
  - **P15:** o feixe do bot não descarta planos que só trocam a ordem das mesmas ações.
  - **P16:** a utilidade do bot não dá valor à Centelha nem à fusão que uma ordem ou promoção abre.
  - **P17:** o movimento grátis do bot não respeita o pedido de promoção do parceiro.
  - **P18:** a Sentença em Contagem não melhorou de forma mensurável em `bot+bot` (17,0% → 16,6%).
  - **P20:** o perfil `NOVATO` quase não joga a Sentença, porque lê só o dano impresso.
  - **P21:** os critérios de derrota só têm poder de medida na Aurora `nov+nov`.
  - **P22:** a marca "pouco uso" não acusa quando as duas cartas do par quase não são jogadas.
  - **P23:** não há teste do sentido "a carta nova domina a antiga".
  - **P24:** em `nov+bot`, de 162 a 878 jogadas da Ponte do `NOVATO` são recusadas por célula, sem registro por carta e motivo.
  - **P25:** documentos: "Brasa 30%" é a passiva de Rhen, e a Gaiola corta Carga desde o Bronze.
  - **P26:** a evidência da Etapa 9 pesa ~390 MB; falta decidir o que guardar.
  - **P27:** `SIDEGRADE_HEAP`, opt-in, no build do motor, fora do contrato; inerte sem a variável.
  - A P19 foi fechada na Etapa 9.
- Desempenho, TalkBack e fonte a 130% não foram verificados nesta versão.
- **Nada foi publicado em loja e nenhuma cobrança foi criada.** Pacotes e mundo pago existem só como dado, sem preço em reais e sem tela.

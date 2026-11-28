# Instalação e teste — Ressonância 0.6.0

**0.6.0 (versionCode 44):** Voltéria, era futura de Solvarra, com 13 técnicas emprestadas (nenhuma à venda); três cartas novas no Presente; Diamantes por descoberta; parceiro bot que testa as jogadas. [Baixar APK 0.6.0](ressonancia-0.6.0-debug.apk) · [SHA-256](ressonancia-0.6.0-debug.apk.sha256) · [validação](VALIDACAO-APK-0.6.0.md). Instale por cima da 0.5.1 (`adb install -r entregas/ressonancia-0.6.0-debug.apk`), sem desinstalar: a desinstalação apaga a coleção e o save.
- **Na primeira abertura**, a coleção é copiada para um arquivo novo (v2), com o mesmo saldo, as mesmas cartas e as mesmas compras. O arquivo antigo (v1) não é apagado nem alterado.
- **Voltéria** abre depois de concluir a jornada do Presente: aparece o botão **Voltéria (piloto)** no início, que leva a **Entrar em Voltéria**. É só offline (solo com bot ou dupla no aparelho) e não paga Diamantes nesta versão.
- **Não volte a um APK anterior** depois de jogar a 0.6.0. Um APK antigo instalado por cima volta a ler e gravar o arquivo v1: o que você ganhar nele não aparece quando a 0.6.0 voltar. Voltar a um APK anterior também apaga o registro do Códex na próxima gravação.
- Em teste no emulador, confira o versionName (0.6.0) depois de cada reinício: o emulador do projeto já voltou a um APK antigo sozinho.
- **Dupla remota:** o servidor continua o **0.3.0** (protocolo 3), e não há servidor 0.6.0. A jornada remota segue como na 0.5.1, sem Voltéria nem as cartas novas. Com a 0.6.0, ela **não foi testada**.

**0.5.0 (versionCode 37):** voz do narrador na jornada, Provas (Travessia do Pântano no ato 2, Selos da Sentinela no ato 4), bênçãos com emblema e gatilho, poses do lote 5. [Baixar APK 0.5.0](ressonancia-0.5.0-debug.apk) · [SHA-256](ressonancia-0.5.0-debug.apk.sha256) · [validação](VALIDACAO-APK-0.5.0.md). Instale por cima da 0.4.0 (`adb install -r entregas/ressonancia-0.5.0-debug.apk`), sem desinstalar. O servidor continua o 0.3.0. As Provas aparecem só em **Nova jornada** offline (solo ou dupla no aparelho); jornadas já em andamento seguem sem elas.

**0.4.0 (versionCode 36):** inimigos e chefe imersivos (barra e tamanho do Kael, ataques com peso, entrada do chefe, Fase 2, queda, efeitos e música de chefe). [Baixar APK 0.4.0](ressonancia-0.4.0-debug.apk) · [SHA-256](ressonancia-0.4.0-debug.apk.sha256) · [validação](VALIDACAO-APK-0.4.0.md). Instale por cima da 0.3.3 (`adb install -r entregas/ressonancia-0.4.0-debug.apk`), sem desinstalar. O servidor continua o 0.3.0. Na primeira luta contra o Kael há uma entrada de 2,5 s; um toque pula.

**0.3.3 (versionCode 35):** só arte: fundos dos atos 2, 3 e 4 (cena, mercador e lutas) e sprite da Sentinela Ancestral. [Baixar APK 0.3.3](ressonancia-0.3.3-debug.apk) · [SHA-256](ressonancia-0.3.3-debug.apk.sha256) · [validação](VALIDACAO-APK-0.3.3.md). Instale por cima da 0.3.2 (`adb install -r entregas/ressonancia-0.3.3-debug.apk`), sem desinstalar; mesma assinatura. **O servidor continua o 0.3.0**; não há servidor 0.3.3. Onde o guia abaixo diz "0.3.0", "0.3.1" ou "0.3.2" para o APK, use o 0.3.3.

**0.3.2 (versionCode 34):** só arte: retratos novos de Rhen e Ilsa e arte final das sete cartas-base (todas as 13 cartas agora têm ilustração própria). [Baixar APK 0.3.2](ressonancia-0.3.2-debug.apk) · [SHA-256](ressonancia-0.3.2-debug.apk.sha256) · [validação](VALIDACAO-APK-0.3.2.md). Instale por cima da 0.3.1 (`adb install -r entregas/ressonancia-0.3.2-debug.apk`), sem desinstalar; mesma assinatura. **O servidor continua o 0.3.0**; não há servidor 0.3.2. Onde o guia abaixo diz "0.3.0" ou "0.3.1" para o APK, use o 0.3.2.

**0.3.1 (versionCode 33):** só arte final das seis cartas novas. [Baixar APK 0.3.1](ressonancia-0.3.1-debug.apk) · [SHA-256](ressonancia-0.3.1-debug.apk.sha256) · [validação](VALIDACAO-APK-0.3.1.md). Instale por cima da 0.3.0 (`adb install -r entregas/ressonancia-0.3.1-debug.apk`), sem desinstalar; mesma assinatura. **O servidor continua o 0.3.0** ([zip](ressonancia-server-0.3.0.zip)); não há servidor 0.3.1. O resto deste guia, escrito para a 0.3.0, continua valendo: onde estiver "0.3.0" para o APK, use o 0.3.1.

## Novidade 0.3.0: jornada de cinco atos

[Baixar APK 0.3.0](ressonancia-0.3.0-debug.apk) · [SHA-256](ressonancia-0.3.0-debug.apk.sha256) · [servidor 0.3.0](ressonancia-server-0.3.0.zip) ([SHA-256](ressonancia-server-0.3.0.zip.sha256)) · [validação](VALIDACAO-APK-0.3.0.md) · [especificação da jornada](../docs/jornada-0.3.0.md) · [jornada remota](../docs/multiplayer-jornada-0.3.0.md).

Android mínimo **8.0 / API 26**. Pacote `br.com.ressonancia.prototype`, versionCode **32**, mesma assinatura debug das versões anteriores. Não é publicação na Google Play.

### Instalar ou atualizar

1. Transfira `ressonancia-0.3.0-debug.apk` ao aparelho e abra pelo gerenciador de arquivos. Com USB e depuração ativa: `adb install -r entregas/ressonancia-0.3.0-debug.apk`.
2. Escolha instalar/atualizar sobre o 0.2.5. Não desinstale: a desinstalação apaga o save, o perfil e a coleção do aparelho.
3. Por precaução, exporte o relatório de qualquer aventura em andamento (Opções e relatório) antes de começar uma **Nova jornada**. Saves T.1/T.2 não são convertidos nem alterados.

### Jogar a jornada

- Início › **Nova jornada** › modo (Solo com bot ou Dupla no mesmo aparelho) e herói › **Começar**.
- Antes de cada luta, confirme o deck. Ele já vem com o último usado.
- Cada escolha mostra a consequência antes da confirmação (**Confirmar escolha**).
- Ao subir de nível, escolha uma de três bênçãos. Elas valem até o fim da jornada.
- Repetir a luta é grátis e não paga Diamantes de novo.
- Diamantes aparecem no saldo, em **Coleção e loja** (início) e no mercador do ato 3. A primeira compra de carta custa 20; as seguintes, 40.

### Atualizar o servidor (para jornada remota)

Só a dupla remota em sala de jornada precisa do servidor 0.3.0. A dupla no mesmo aparelho não usa servidor.

1. Copie a pasta `.tooling/remote-data` por segurança. Como nas versões anteriores, um servidor mais antigo pode não abrir as salas que o novo regravar.
2. Pare o servidor atual: `./scripts/stop-remote-server.ps1`.
3. Extraia `entregas/ressonancia-server-0.3.0.zip` em `.tooling/remote-server-0.3.0`. Os arquivos ficam em `.tooling/remote-server-0.3.0/server/lib/...`.
4. Inicie com os mesmos dados: `./scripts/start-remote-server.ps1 -ListenAddress 0.0.0.0 -DistributionDirectory .tooling/remote-server-0.3.0/server`.

**Dupla remota com jornada:** os dois celulares precisam do app 0.3.0. Um app até 0.2.4 que tente entrar numa sala de jornada recebe recusa clara, e nada é gravado. Com o app 0.3.0, entrar por código numa sala clássica é recusado com "crie uma sala nova", e o app só cria salas de jornada. Salas clássicas T.1/T.2 continuam abrindo para quem já tem lugar nelas. O servidor não aceita o candidato T.3. A jornada remota não foi testada com dois celulares reais; foi verificada só na JVM, com dois clientes-bot. [Protocolo 3](../docs/multiplayer-jornada-0.3.0.md).

---

# Instalação e teste — Ressonância 0.2.5

## Novidade 0.2.5: "Regras de teste" (T.3 candidato)

[Baixar APK 0.2.5](ressonancia-0.2.5-debug.apk) · [SHA-256](ressonancia-0.2.5-debug.apk.sha256) · [validação](VALIDACAO-APK-0.2.5.md) · [protocolo do teste com pessoas](../docs/playtest-humano-T3V4.md) · [o que o candidato muda](../docs/ruleset-5.0-T.3-cand4.md).

1. Transfira `ressonancia-0.2.5-debug.apk` ao aparelho e abra pelo gerenciador de arquivos. Ele atualiza o 0.2.4 por cima, com a mesma assinatura, e preserva o save. Com USB, use `adb install -r entregas/ressonancia-0.2.5-debug.apk`.
2. Para jogar o candidato: Início › **Nova aventura** › **Solo com bot** ou **Dupla no mesmo aparelho** › ligue **Regras de teste (T.3 candidato)** › **Entrar na Taverna do Elo**. A etiqueta "Regras de teste · 5.0-T.3-cand4" confirma que o candidato está ativo.
3. Com a opção desligada (padrão), nada muda: aventuras novas usam `5.0-T.2`.
4. Dupla remota: o candidato não é aceito pelo servidor. Para salas clássicas, o servidor **0.2.4** (instruções abaixo) continua válido. Para a jornada remota, use o **0.3.0** (seção acima).

As instruções abaixo, da 0.2.4, continuam válidas para a aventura clássica. Onde estiver escrito "0.2.4" para o APK, use o 0.2.5 (ou o 0.3.0 para a jornada). Para salas clássicas, o servidor 0.2.4 segue válido; só o 0.3.0 aceita jornada.

---
# Instalação e teste — Ressonância 0.2.4 (servidor e instruções gerais)

27/10/2026 · APK debug assinado · Android mínimo **8.0 / API 26**.

[Baixar APK 0.2.4](ressonancia-0.2.4-debug.apk) · [SHA-256](ressonancia-0.2.4-debug.apk.sha256) · [servidor local 0.2.4](ressonancia-server-0.2.4.zip) ([SHA-256](ressonancia-server-0.2.4.zip.sha256)) · [validação e limites](VALIDACAO-APK-0.2.4.md) · [ruleset 5.0-T.2 e remedição](../docs/ruleset-5.0-T.2.md) · [playtest coop 0.2.3](../docs/playtest-coop-0.2.3.md).

## Instalar ou atualizar

1. Transfira `ressonancia-0.2.4-debug.apk` aos dois celulares e abra pelo gerenciador de arquivos.
2. Se o Android solicitar, permita a instalação para esse gerenciador e retorne ao instalador.
3. Escolha instalar/atualizar e abra **Ressonância**. A permissão do gerenciador pode ser desativada depois.

Pacote `br.com.ressonancia.prototype`, versionCode **30**, mesma assinatura debug das revisões anteriores. Atualize por cima, **sem desinstalar nem remover a conexão**. Não é publicação na Google Play.

## Atualizar o servidor local (necessário para o T.2 em dupla remota)

Salas novas criadas pelo app 0.2.4 usam as regras `5.0-T.2`, e só o **servidor 0.2.4** as aceita. Ele também traz as correções de sincronização da 0.2.3. As salas existentes, inclusive a atual, continuam em `5.0-T.1`:

1. Copie a pasta de salas por segurança: `.tooling/remote-data`. Um servidor 0.2.1 não abre as salas depois que um servidor novo as regravar.
2. Pare o servidor atual: `./scripts/stop-remote-server.ps1`.
3. Extraia `entregas/ressonancia-server-0.2.4.zip` em `.tooling/remote-server-0.2.4`. Os arquivos ficam em `.tooling/remote-server-0.2.4/server/lib/...`.
4. Inicie com os mesmos dados: `./scripts/start-remote-server.ps1 -ListenAddress 0.0.0.0 -DistributionDirectory .tooling/remote-server-0.2.4/server`.

Quem atualizar só os apps continua jogando a sala atual em T.1 no servidor antigo. Ao criar uma sala nova, porém, o app pede para atualizar o servidor. Os dois aparelhos precisam da mesma versão do app para entrar numa sala nova: uma sala criada por um app 0.2.3 é T.1 e não aceita um app 0.2.4, e o contrário também vale. A mensagem diz o que fazer. [Convivência de versões](../docs/ruleset-5.0-T.2.md#como-versões-diferentes-convivem).

## Antes de começar

**Novidade 0.2.4: ruleset `5.0-T.2`.**
- **O que muda nas aventuras novas:**
  - Eco-Lobo 55 e Sentinela 70 de Vida;
  - dano de inimigos, Kael e Fúria ×1,5;
  - Ressonância Dupla 100.
- **Efeito medido em simulação:**
  - o encontro dura mais;
  - Kael pesa mais;
  - cooperar passa a acelerar a vitória.
- **O que não muda:** a aventura offline salva e a sala atual continuam em `5.0-T.1` até o fim. A próxima **Nova aventura** já usa T.2.
- **O que observar no teste humano:** se a luta ficou tensa sem ficar frustrante, se a Ressonância é percebida e se vale a pena cooperar. [Números e medições](../docs/ruleset-5.0-T.2.md).

**Mantido da 0.2.3: playtest coop automatizado e correções.** Partidas simuladas (300 remotas com falhas de rede e reinícios, 800 da dupla local, 8.400 com perfis de jogadores) encontraram e corrigiram: envios recusados porque o parceiro mexeu no próprio plano, número do botão de alvo diferente da prévia em 23% das jogadas, Ressonância Dupla mostrada como −100 de Vida, Ponte/Véu oferecidos a parceiro Caído, selo de fusão errado e avisos novos para Elo e Ponte. [Relatório](../docs/playtest-coop-0.2.3.md).

**Mantido da 0.2.2: espera e reconexão mais amigáveis.** A arena permanece visível durante falhas, com consulta das cartas, tentativa automática e **Tentar agora**. [Correção e limites](../docs/sincronizacao-amigavel-0.2.2.md).

Uma pessoa cria a sala, a outra entra por código e cada uma prepara seu próprio herói com cartas, alvos e animações do jogo. [Gameplay e troca de endereço](../docs/multiplayer-gameplay-0.2.1.md).

**Motor e bot offline preservados:** Elo por janela pública continua com a política da 0.1.24. [Implementação e limites](../docs/bot-elo-janela-0.1.24.md).

**Continuidade:** saves T.1 da 0.1.20 até a 0.2.3 continuam compatíveis e seguem em T.1. Planos já confirmados e resultados salvos permanecem; comandos e política anteriores são preservados. Sem versão registra `legacy-unknown` se precisar ser resolvido na retomada. Não é obrigatório iniciar outra aventura offline. Salas remotas têm salvamento separado no servidor e não importam a aventura offline.

Regras `5.0-T.2` em aventuras novas (`5.0-T.1` nas existentes), conteúdo `0.2.0`, bot `bridge-7-elo-janela`, schema 1. Impacto continua no lugar das três cópias de Corte Solar; deck 12, cartas, arte e motor de resolução mantidos; o T.2 muda só números de inimigos e da Ressonância.

Saves B.3 e anteriores continuam preservados e incompatíveis, como na 0.1.20. A abertura informa incompatibilidade e permite exportar o relatório antigo. **Exporte antes de iniciar uma nova aventura ou treino**, que passa a ocupar o save de aventura. Perfil/diário e preferências continuam preservados; não precisa desinstalar. Não há conversão de cartas no meio de uma partida antiga. Se a instalação anterior tiver outra assinatura, exporte o relatório antes de considerar desinstalar, pois desinstalação apaga dados locais.

## Experimentar o Impacto rapidamente

1. Na abertura, toque em **Treinar combos · Cenários de teste**.
2. Escolha **Rhen** e **Solo com bot** para o teste rápido.
3. Procure **Impacto do Alvorecer · Bronze**, **Prata** ou **Ouro**, e toque em **Experimentar este combo** no painel correspondente.
4. Toque no Impacto na mão e depois no inimigo que será o alvo principal. Abra **Ler carta e opções** para os efeitos e palavras-chave. A seleção e a prévia não aplicam dano.
5. Confirme em **Lutar** para resolver. Prata causa 18 no principal e 6 em cada outro; Ouro causa 26 no principal, 10 nos demais e tenta Atordoar só o principal. Bronze causa 12 no escolhido. Guarda e modificadores normais podem alterar a perda efetiva de Vida.

Atordoar respeita Resistência e não acumula cancelamentos com Congelar. Impacto não remove Guarda nem aplica Chamuscar. Os treinos têm ranks preparados, são identificados como referência e **não concedem progresso**.

Para testar a compra, fusão e cadência naturais, inicie **Nova aventura**, escolha solo com Rhen ou Ilsa e uma rota. A técnica também está no deck do bot Rhen. Complete encontro → fogueira → Kael → desfecho. Diário, relatório, áudio, pausa, velocidade e movimento reduzido continuam disponíveis.

## Jogar em dupla

**Dupla no mesmo aparelho** continua offline: duas pessoas compartilham o celular e a tela **Passe o aparelho** protege a próxima mão.

**Dupla online · teste local:** inicie `scripts/start-remote-server.ps1` no computador. No emulador use `http://10.0.2.2:18080`. Para dois celulares na mesma rede, inicie com `-ListenAddress 0.0.0.0` e informe nos dois APKs `http://IP-LOCAL-DO-COMPUTADOR:18080`. Neste computador o endereço é `http://192.168.15.197:18080`. Uma pessoa cria a sala e copia o código; a outra entra. Se a conexão já estiver salva, a atualização retoma a mesma sala. [Preparar servidor e parar a execução](../docs/multiplayer-remoto-0.2.0.md) (usar o ZIP 0.2.4, veja acima).

Na arena, toque na carta e depois no alvo; confira a fila do plano e toque **Lutar**. Aguarde a confirmação da dupla e acompanhe os efeitos animados. Leia/conclua a reprodução nos dois aparelhos para avançar.

**Para trocar o endereço sem perder sua conexão**, abra **Editar endereço e conexão** na espera, **Conexão** na aventura/reprodução ou toque no indicador da sala/Menu no combate. Informe o endereço e toque **Salvar endereço e reconectar**. O novo endereço precisa apontar para a mesma sala no mesmo servidor/dados; salas não são transferidas entre servidores independentes. Uma falha mantém o endereço anterior.

Cada aparelho guarda sua credencial e pedidos pendentes. Se perder conexão, o app tenta retomar automaticamente enquanto essa tela estiver aberta. A faixa **Reconectando** oferece **Tentar** e **Conexão**; no diálogo, veja a orientação completa, use **Tentar retomar agora** ou confira o endereço. O computador/servidor precisa estar ligado e acessível pela mesma rede. A sala espera a dupla, sem prazo ou penalidade; pode voltar ao início e retomar depois. Não desinstale nem remova a conexão para testar retomada; isso remove a credencial do lugar ocupado. O código sozinho não recupera um lugar já ocupado. **Copiar e salvar relatório remoto**, no menu da conexão, copia o JSON filtrado, sem credencial. Não há conta nem chave de IA. Para jogar pela internet será necessária hospedagem HTTPS, ainda não preparada.

## Visual e relatório

Moldura pintada de Solvarra, medalhão de função, metal Bronze/Prata/Ouro e nome horizontal centralizado em todas as faces. Rank permanece na acessibilidade e no leitor; a seleção tem contorno próprio. Os versos não mostram a habilidade secreta do parceiro. Algumas ilustrações básicas continuam provisórias, identificadas no leitor.

Em **Opções e relatório de teste**, exporte o relatório para compartilhar regras/seed, turnos, contribuições e falhas. Compare somente tentativas identificadas pela mesma versão; cenários preparados ficam separados das aventuras naturais. O mestre continua usando cenas preparadas, sem IA conectada.

## USB opcional

Com aparelho autorizado e depuração USB habilitada: `adb install -r entregas/ressonancia-0.2.4-debug.apk`. Não foi executado em telefone físico nesta entrega.

Mercado Pago foi registrado como opção futura do autor. Este APK não contém cobrança, Pix, loja ou publicação; a futura integração deve considerar o canal de distribuição e as regras aplicáveis da Google Play.

## Validação humana pendente

Jogar as duas rotas como cada herói e em dupla local; conferir compreensão dos metais/funções, toque no leque, áudio, retomada após interrupção, derrota/repetição e vontade de repetir. Testes automatizados e simulação de bots não demonstram diversão ou balanceamento humano.

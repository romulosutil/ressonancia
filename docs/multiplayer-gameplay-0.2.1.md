# Multiplayer 0.2.1 — gameplay visual e endereço editável

24/10/2026. O autor relatou que os dois celulares se conectaram, mas a tela de listas impediu compreender e testar a gameplay. O relatório anexado continha turnos sem ações; isso não demonstra falha de rede nem valida gameplay. A correção usa os componentes reais do jogo e mantém a identidade da conexão durante a troca de endereço.

## Uso

Atualizar os dois celulares com o APK 0.2.1, sem desinstalar. O servidor precisa estar na mesma revisão, com protocolo remoto 2, usando o diretório de salas já existente. Os códigos, credenciais, resultados e planos confirmados antigos não são replanejados ou apagados. A nova reprodução animada usa eventos registrados a partir desta revisão; resultados antigos sem esses eventos continuam disponíveis pelo resumo salvo.

Na abertura, criar/entrar continua por código. Em celular físico o campo de endereço começa vazio; o endereço `10.0.2.2` só é sugerido quando o dispositivo é identificado como emulador.

Para trocar endereço, abrir **Editar endereço e conexão** na sala de espera, **Conexão** na aventura/reprodução ou tocar no indicador da sala/Menu durante o combate. Editar o endereço e escolher **Salvar endereço e reconectar**. O app conserva token, ID de criação/entrada, código, rascunho e caixa de saída. Para um lugar já ocupado, autentica a mesma sala no novo endereço antes de substituir o anterior. Se a tentativa falhar, o endereço anterior permanece. Um endereço diferente precisa apontar para a mesma instância/dados de servidor; essa função não transfere salas entre servidores independentes.

O editor fica acessível durante uma tentativa de conexão. A gravação do novo endereço aguarda o pedido atual terminar, dentro do timeout, e suspende novas consultas automáticas enquanto o editor estiver aberto. Não é necessário remover a conexão. Timeouts continuam preservando o pedido exato para retomada.

## Combate

- Mesma arena, fundos, inimigos, retratos, barras, intenções e mão ilustrada do offline.
- Toque numa carta e depois no inimigo/herói para selecionar o alvo, ou use o arrasto e o leitor existentes. A faixa do plano mostra a jogada; o botão **Lutar** confirma o plano secreto.
- Movimento, fusão, Ponte, Elo, descartes e Supremo usam as opções e números calculados no servidor pelo core. Não há um motor alternativo no cliente.
- O parceiro recebe sinais públicos e indicação de confirmação. Um plano confirmado não pode ser editado. O botão mostra o estado da conexão/confirmação em vez de continuar convidando a confirmar.
- Passar com o plano vazio pede uma decisão explícita: voltar às cartas ou passar o turno.
- Após os dois planos, a reprodução mostra cartas realmente usadas, dano, Guarda, controle e demais eventos confirmados na arena. A leitura é gravada antes da confirmação de continuidade; reconectar não aplica os efeitos novamente.
- O resultado espera a leitura dos dois jogadores. O modo remoto não concede conquistas locais ou bônus de poder e não mostra o Diário offline como recompensa remota.

As dicas da primeira partida e o menu **Como jogar** usam o mesmo material do jogo. Cena, votação e encerramento também usam a apresentação preparada já existente.

## Fronteira de dados

`CombatActions` separa as ações da UI de suas implementações offline e remota. `CombatScreen`, `BattlefieldStage`, leitor de carta e `BattlePlaybackScreen` são compartilhados. O cliente remoto recebe `CardActionEvaluation`, oportunidades de fusão e prévia calculadas pelo motor central. A arena renderiza o plano aceito correspondente a esses dados; um rascunho não confirmado pelo servidor não altera dano ou estado mostrado.

`RemoteBattleSnapshot` não é um `CombatState` completo: contém própria mão, dados públicos da dupla e inimigos. Não envia seed, RNG, monte futuro ou plano do parceiro. O adaptador visual usa mão/monte/descarte vazios para o parceiro, sem inventar habilidades ocultas. Os versos da dupla são desenhados por tipo/rank/IDs públicos. O valor de RNG neutro exigido pelo tipo de apresentação não é usado pelo motor nem pela assistência remota.

Os eventos de reprodução são filtrados por observador: compras, fusões e descartes secretos do parceiro são removidos; movimentos do parceiro perdem habilidade, rank resolvido e texto com nome. A linha de reprodução e suas contribuições são construídas a partir desses eventos filtrados. Cartas efetivamente jogadas e seus efeitos podem ser revelados após confirmar os dois planos. Os nomes dos alvos públicos de Elo são substituídos por posição da carta de Rhen, preservando os IDs físicos.

O snapshot privado no servidor passa a guardar também a última resolução. O campo é opcional para abrir arquivos anteriores sem reescrever ou resolver seus planos. Protocolo 2 exige atualização coordenada dos aplicativos. Registro de criação anterior ainda pendente pode atualizar somente a versão de handshake, conservando seu UUID/token para recuperar uma resposta de criação perdida.

## Execução

O endereço local continua `http://192.168.15.197:18080` neste computador, agora com protocolo 2 e as sete salas antigas preservadas por comparação de hashes. Ele pode mudar com a rede. Não se criou hospedagem externa. Os scripts e os requisitos de rede permanecem em [teste local](multiplayer-remoto-0.2.0.md); usar o APK/ZIP novos. O servidor de validação rodou isolado na porta 18082, sem acesso das fixtures à sala humana da porta 18080, e foi parado ao concluir.

[Registro de validação da revisão](../entregas/VALIDACAO-APK-0.2.1.md).

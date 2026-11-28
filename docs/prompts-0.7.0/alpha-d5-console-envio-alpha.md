# D5 — Play Console, parte 2: política, `beta.2` no teste interno, relatório de pré-lançamento e envio do Alpha

Você vai fechar a preparação do **Teste Fechado #1** do jogo **Ressonância** na Google Play Console. Use o navegador logado na conta do autor e o `adb` para o celular. App: pacote `br.com.ressonancia.game`, ID `4972098522465445094`.

**Pré-requisitos.** Confira cada um antes de começar. Se algum faltar, pare e avise.
- A **D1** publicou a política de privacidade. A URL `https://` está em `entregas/play-store-0.7.0/FICHA-PLAY-STORE.md`.
- A **D2** salvou a ficha, a Declaração de IA, o contato e o teste interno com a versão 49.
- A **D4** terminou com o veredito **"pronto para pessoas: sim"** em `entregas/evidencias-0.7.0/etapa-d4-verificacao.md`.
- O `app-release.aab` `50 (0.7.0-beta.2)` está em `android/app/build/outputs/bundle/release/`, e o SHA-256 bate com o registrado na D3 ou na D4.

## Passos

1. **Política de privacidade.** Em "Conteúdo do app" → "Política de privacidade", cole a URL da D1 e **salve**.
2. **Segurança dos dados.** As respostas já estão em rascunho ("Não coleta, não compartilha"). Antes de salvar:
   - Releia as respostas contra os fatos: o release não tem `INTERNET`, os dados ficam só no aparelho, e o relatório de feedback só sai quando a pessoa toca em compartilhar e escolhe outro app.
   - Leia na ajuda oficial da Google Play o que conta como "coleta" e as exceções para compartilhamento iniciado pelo usuário.
   - Se a ajuda indicar resposta diferente da atual, **mostre ao autor e não salve**. Se confirmar, **salve**.
3. **`beta.2` no teste interno.**
   - Em "Teste interno", crie uma versão nova enviando o `.aab` 50, com as notas pt-BR da seção `0.7.0-beta.2` da FICHA. Publique para o teste interno.
   - Espere a versão ficar disponível.
4. **Instalar pela Play no S25 Ultra** (conta do autor), pelo link de participação de `entregas/play-store-0.7.0/LINKS-TESTE.md`:
   - Se ainda houver no celular um `br.com.ressonancia.game` assinado localmente, ele precisa sair antes, porque a assinatura é diferente. **Peça a confirmação do autor antes de desinstalar**, já que isso apaga o save desse pacote. Não mexa em `.debug` nem em `br.com.ressonancia.prototype`.
   - Instale pela **Play Store**.
   - Confira com `adb shell dumpsys package br.com.ressonancia.game` o `versionName 0.7.0-beta.2`, o `versionCode 50` e o **instalador `com.android.vending`**.
   - Jogue a luta 1 e abra Coleção → Técnicas, com as artes novas.
   - Toque em "Exportar relatório de feedback".
   - Capture tudo em `entregas/evidencias-0.7.0/etapa-d5/`.
5. **Relatório de pré-lançamento** ("Testar e lançar" → "Testes" → "Relatório de pré-lançamento"). Ele pode levar cerca de 1 hora depois do envio. Registre:
   - falhas, ANRs, avisos de estabilidade, de desempenho, de acessibilidade e de segurança;
   - os aparelhos testados.

   **Qualquer falha ou ANR bloqueia:** pare aqui e devolva o problema para a D4 ou a D3. Os avisos de acessibilidade entram como pendência, sem bloquear.
6. **Capturas da loja** (opcional, se melhorarem): troque as capturas da `versionCode 48` por capturas da `beta.2` tiradas no passo 4, mostrando as cartas novas. Pelo menos 4, sem caixas do sistema.
7. **Faixa Alpha** (`Teste fechado - Alpha`):
   - Edite o rascunho para usar o **bundle 50** no lugar do 49. Não apague o 49 da biblioteca.
   - Notas pt-BR da `beta.2`.
   - País: Brasil.
   - Canal de feedback preenchido.
   - Testadores: só a lista **"Autor"**. A lista "Teste fechado MVP" entra depois, pelo autor, quando a revisão aprovar e a lista tiver 15 a 20 pessoas.
8. **Painel e envio** (autorizado pelo autor neste prompt):
   - Confira se as 11 tarefas do painel estão concluídas.
   - Em "Visão geral da publicação", leia a lista de alterações e **salve uma captura**.
   - Clique em **"Enviar alterações para revisão"**.
   - Se aparecer erro, aviso de política ou pedido de verificação da conta, **pare e mostre ao autor**.
9. **Registro.**
   - `entregas/play-store-0.7.0/FICHA-PLAY-STORE.md`: o estado final de cada formulário, a data do envio e o link de participação do Alpha (web e Android), também em `LINKS-TESTE.md`.
   - `docs/ROADMAP.md`: linha **D5** na tabela da 0.7.0 (o que foi enviado, o resultado do relatório de pré-lançamento, a instalação pela Play no S25 Ultra) e "Última atualização".

## Não faça

- Não publique em **produção**, não crie cobrança e não mexa em Play App Signing, pacote nem preços.
- Não adicione testadores além da lista "Autor".
- Não apague bundles nem versões.
- Não imprima credenciais.

## Pronto quando

- Política e Segurança dos dados estão salvas.
- A `beta.2` foi instalada **pela Play Store** no S25 Ultra e jogada, com captura.
- O relatório de pré-lançamento não tem falhas nem ANRs.
- O Alpha foi enviado para revisão com o bundle 50.
- A ficha e o roadmap estão atualizados.

## Depois da aprovação (com o autor)

1. Acrescente a lista "Teste fechado MVP", com 12 testadores no mínimo e o ideal entre 15 e 20, na faixa Alpha.
2. Mande o **link de participação** do Alpha. Cada pessoa aceita com a **mesma conta Google** da lista e instala pela Play.
3. Os 14 dias contam a partir do aceite de cada pessoa. Só peça acesso à produção quando houver 12 ou mais inscritos há 14 dias seguidos.

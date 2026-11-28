# D5b — Submeter o Alpha (`0.7.0-beta.2`) para revisão da Google Play

Substitui a [D5](alpha-d5-console-envio-alpha.md). Os passos 1 e 2 da D5 (política de privacidade e Segurança dos dados) **já foram salvos em 25/11/2026**: não refaça. Esta versão leva em conta o que a D4 encontrou.

Você vai trabalhar na **Google Play Console**, num navegador logado na conta do autor, e no S25 Ultra pelo `adb`. App: **Ressonância**, pacote `br.com.ressonancia.game`, ID `4972098522465445094`. Projeto: `C:\Users\sutil\dev\Pessoal\rpg-coop`.

Leia antes:
- `entregas/play-store-0.7.0/FICHA-PLAY-STORE.md` (estado de cada formulário)
- `entregas/play-store-0.7.0/LINKS-TESTE.md`
- `entregas/evidencias-0.7.0/etapa-d4-verificacao.md` (o veredito da D4)
- `docs/ROADMAP.md`, linhas C, D3 e D4 da 0.7.0, e P28 e P30

## Rodando junto com a E1

A [E1](alpha-e1-arte-por-nivel-beta3.md) pode estar mexendo no código ao mesmo tempo. Siga estas regras para não atrapalhar uma à outra:
- Envie só a cópia congelada do `.aab` (item 3 abaixo). Não rode Gradle.
- O S25 Ultra é **seu até terminar o passo 2**. Registre o fim do passo 2 em `.tooling\d5-envio-50\CELULAR-LIBERADO.txt` (data e hora), para a E1 saber que pode usar o celular.
- No `docs/ROADMAP.md` e na `FICHA-PLAY-STORE.md`, **releia o arquivo logo antes de cada edição** e mexa só na sua linha ou seção (D5, P28, P30, estado da Console). A E1 edita a linha E1 e a seção `0.7.0-beta.3`.

## Portão: não comece sem os 5 itens abaixo

Confira cada um e escreva o resultado no relatório. Se algum faltar, **pare e avise o autor**. A Play não deixa reaproveitar um `versionCode`: um `.aab` 50 enviado com defeito obriga a gerar o 51.

1. **D4 fechada.**
   - `etapa-d4-verificacao.md` existe e diz **"pronto para pessoas: sim"**.
   - Ignore o `.claude/roadmap-hold`: se existir, é da E1, que roda em paralelo.
   - A linha D4 está no `docs/ROADMAP.md`.
2. **Defeitos bloqueantes da D4 resolvidos ou reclassificados com prova.** No mínimo:
   - o crash da captura de tela longa (`ComposeScrollCaptureCallback`, "LayoutNode should be attached to an owner");
   - o **ANR da dupla local** no voto da Ilsa (defeito 1 do roteiro D);
   - os cortes de texto com fonte 1.3 e 1.5 nos botões de compra e em Montar deck.

   Para cada um, o relatório da D4 deve mostrar a correção com teste ou a prova de que é assinatura do emulador.
3. **O `.aab` final é o que a D4 aprovou.** O arquivo a enviar é a **cópia congelada** `.tooling\d5-envio-50\app-release-50.aab`, com SHA-256 `52D43A31FB49E7985B9EF5F3E072392FB958993FE5511450C53569ADA36A818A` e 37.180.027 bytes (o hash está em `SHA256.txt`, na mesma pasta). O mapping é o `mapping-50.txt` dessa pasta.
   - **Não use** `android/app/build/outputs/bundle/release/app-release.aab`: a E1 roda em paralelo e vai gerar a 51 ali.
   - Recalcule o hash da cópia congelada antes do envio. Também precisa:
   - `jarsigner -verify` resultar em `jar verified.`;
   - `aapt2 dump badging`, rodado num APK gerado pelo bundletool, mostrar `versionCode 50`, `0.7.0-beta.2` e nenhuma `INTERNET`.

   Se o hash da cópia congelada não bater, pare.
4. **O autor aprovou as artes.** Ele aprovou as 15 artes da D3 em 26/11/2026 (registre isso na P28). Ele também quer usar as variantes que sobraram, mas isso **não entra neste envio**: segue em etapa própria, na `beta.3`, como atualização durante o teste fechado. Se o `.aab` já trouxer variantes novas, ele não é o que a D4 aprovou. Pare.
5. **Nenhum bundle 50 na biblioteca da Play.** Confira em "Explorador de pacotes de apps" ou na biblioteca: só deve existir o 49. Se já houver um 50 enviado, pare e avise. Pode ser preciso subir para o 51.

## Passos

1. **Teste interno com o 50.**
   - Em "Testar e lançar" → "Teste interno", crie uma versão nova **enviando** o `.aab` 50, com as notas pt-BR da seção `0.7.0-beta.2` da FICHA. Publique para o teste interno.
   - Espere ficar "Disponível para testadores internos".
2. **Instalar pela Play no S25 Ultra** (`SM-S938B`, conta do autor).
   - **ADB por Wi-Fi.** O celular está na mesma rede do PC, com a depuração sem fio ligada. Em 26/11/2026, o `adb mdns services` (`.tooling\android-sdk\platform-tools\adb.exe`) mostrou `adb-RXCY203VRWM-… _adb-tls-connect._tcp 192.168.15.2:41187`. A porta muda a cada vez que a depuração sem fio é ligada, então rode o `adb mdns services` de novo e faça `adb connect <ip>:<porta>`.
     - Se o `connect` falhar por falta de pareamento: peça ao autor para abrir, no celular, "Opções do desenvolvedor" → "Depuração sem fio" → "Parear com código". Receba o código pelo canal seguro de segredos, nunca pelo chat, e rode `adb pair <ip>:<porta-de-pareamento> <código>`.
     - O emulador `emulator-5554` da D4 pode estar ligado. Use **sempre `-s <serial do celular>`** em todo comando `adb` e não desligue o emulador.
   - Se houver um `br.com.ressonancia.game` assinado localmente, ele precisa sair antes, porque a assinatura é diferente. **Peça a confirmação do autor antes de desinstalar**, porque o save desse pacote se perde. Não mexa em `br.com.ressonancia.game.debug` nem em `br.com.ressonancia.prototype`.
   - Abra o link de participação de `LINKS-TESTE.md`, aceite e instale pela **Play Store**.
   - Prove com `adb shell dumpsys package br.com.ressonancia.game`: `versionName=0.7.0-beta.2`, `versionCode=50` e `installerPackageName=com.android.vending`.
   - **Jogue em aparelho real** (a D4 só rodou em emulador): luta 1 até a vitória, Coleção → Técnicas com as artes novas, um turno de **dupla local** (onde houve o ANR), Mais → Sobre e privacidade e um toque no link (abre o navegador), e Exportar relatório de feedback (só abrir a tela de compartilhamento e cancelar).
   - Repita uma captura de tela longa ("Capturar mais") numa tela que rola, para confirmar o D4-FIX.
   - Grave `logcat` do pacote durante tudo e procure `FATAL EXCEPTION` e `ANR in`.
   - Capturas e log em `entregas/evidencias-0.7.0/etapa-d5/`.
   - **Qualquer crash ou ANR bloqueia o envio.**
3. **Relatório de pré-lançamento** ("Testar e lançar" → "Testes" → "Relatório de pré-lançamento" da versão 50). Ele pode levar cerca de 1 hora. Registre:
   - falhas e ANRs;
   - avisos de estabilidade, desempenho, acessibilidade e segurança;
   - os aparelhos testados.

   **Falha ou ANR bloqueia.** Os avisos de acessibilidade entram como pendência, sem bloquear.
4. **Capturas da loja.** Troque as 4 capturas da `versionCode 48` por 4 a 6 capturas do passo 2 que mostrem as cartas novas, sem caixas do sistema nem dados pessoais. Marque cada uma como **gerada ou editada com IA**, como o autor decidiu na D2 para todos os recursos da ficha. Salve a ficha.
5. **Faixa Alpha** (`Teste fechado - Alpha`):
   - Edite o rascunho para usar o **bundle 50** no lugar do 49. Não apague o 49 da biblioteca.
   - Notas pt-BR da `beta.2`.
   - Confira país **Brasil**, canal de feedback com o e-mail de contato e testadores **só na lista "Autor"**. A lista "Teste fechado MVP" o autor marca depois da aprovação, quando tiver 15 a 20 pessoas.
6. **Enviar para revisão** (autorizado pelo autor neste prompt):
   - Em "Visão geral da publicação", confira a lista de mudanças. Ela deve incluir ficha, Conteúdo do app, teste interno e Alpha com o 50. **Salve uma captura** antes de clicar.
   - Clique em **"Enviar mudanças para revisão"**.
   - Se aparecer erro, aviso de política, pedido de verificação da conta ou um termo novo para aceitar, **pare e mostre ao autor**.
   - **Status de comerciante** (aviso "Ação necessária", prazo fevereiro de 2027). O autor mandou resolver em 26/11/2026. Declare **"Não sou comerciante"** (*non-trader*). Hoje isso é verdade: é uma conta pessoal, o jogo é grátis, não tem compra com dinheiro real nem anúncio, e a distribuição é só no Brasil.
     - Antes de confirmar, leia o texto da Console. Se ele disser que essa escolha tira o app de algum país da faixa (hoje só o Brasil) ou pedir algo além da declaração, **pare e mostre ao autor**.
     - Registre na FICHA que isso **precisa mudar para "comerciante"** antes de qualquer venda com dinheiro real (Play Billing, assinatura do narrador) ou de distribuir na União Europeia.
7. **Registrar.**
   - `FICHA-PLAY-STORE.md`: estado final, data e hora do envio, versão enviada e SHA-256.
   - `LINKS-TESTE.md`: o link de participação do teste interno com o 50, e o do Alpha quando aparecer depois da aprovação.
   - `docs/ROADMAP.md`: linha **D5** na tabela da 0.7.0 e "Última atualização". A linha traz o que foi enviado, o portão (os 5 itens), o resultado em aparelho real, o pré-lançamento e o envio. Feche a P28 com a aprovação do autor e a P30 com o link testado no aparelho.

## Não faça

- Não publique em **produção**, não crie cobrança e não mexa em Play App Signing, pacote, preços nem países de produção.
- Não adicione testadores além da lista "Autor".
- Não apague bundles, versões nem rascunhos.
- Não imprima credenciais.
- Não gere um build novo. Se precisar de correção, pare e devolva para a D4.

## Pronto quando

- Os 5 itens do portão foram conferidos e estão registrados.
- A `beta.2` foi instalada **pela Play Store** no S25 Ultra e jogada, com dupla local, sem crash nem ANR.
- O relatório de pré-lançamento não tem falhas.
- O Alpha foi enviado para revisão com o bundle 50 e a captura da tela de envio foi salva.
- A ficha, os links e o roadmap estão atualizados.

## Depois da aprovação (com o autor)

1. Marque a lista "Teste fechado MVP" na faixa Alpha. Ela precisa de 12 testadores no mínimo, e o ideal é ter de 15 a 20. Mexer na lista não pede nova revisão.
2. Mande o link de participação do Alpha. Cada pessoa aceita com a **mesma conta Google** da lista e instala pela Play.
3. Os 14 dias contam a partir do aceite de cada pessoa. Só peça acesso à produção quando houver 12 ou mais inscritos há 14 dias seguidos.

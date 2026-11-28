# D2 — Play Console, parte 1: ficha da loja, Declaração de IA, contato e teste interno

Você vai trabalhar na **Google Play Console** num navegador já logado na conta do autor. App: **Ressonância**, pacote `br.com.ressonancia.game`, ID `4972098522465445094`. Hoje o painel mostra **8 de 11** tarefas concluídas. O rascunho #2 da faixa `Teste fechado - Alpha` tem o `app-release.aab` `49 (0.7.0-beta.1)`, com SDK de destino 36.

O autor percebeu que **o app aparece sem ícone (thumb) na Console**. O motivo é que o ícone da ficha principal da loja ainda não foi enviado nem salvo.

Projeto local: `C:\Users\sutil\dev\Pessoal\rpg-coop`. Leia antes:
- `entregas/play-store-0.7.0/FICHA-PLAY-STORE.md` (textos prontos e estado de cada formulário)
- `entregas/play-store-0.7.0/ASSINATURA-E-UPLOAD.md` (seção 4)

## Arquivos para enviar

- Ícone `512×512` PNG 32-bit: `entregas/play-store-0.7.0/icon-512x512.png`
- Gráfico de recursos `1024×500`: `entregas/play-store-0.7.0/feature-graphic-1024x500.png`
- Capturas de celular, de 4 a 8, em `entregas/evidencias-0.7.0/etapa-c-emulador/` (`720×1280`). Comece por `01-release-home.png`, `04-release-deck-j4.png`, `05-release-luta1-vitoria.png` e `07-release-loja.png`. **Abra cada imagem antes de enviar** e descarte as que tiverem caixa do sistema, teclado, barra de debug ou texto cortado. Estas capturas são da `versionCode 48`. A D5 pode trocá-las por capturas da `beta.2`.

## Passos

1. **Ficha principal da loja** ("Presença na loja" → "Página principal da loja" / "Detalhes do app"):
   - Confira nome, descrição curta e descrição completa contra a FICHA, e corrija o que estiver diferente.
   - Envie o ícone, o gráfico de recursos e as capturas de celular. Não envie capturas de tablet.
   - **Salve.** Depois volte em "Todos os apps" e confira se o ícone apareceu. Pode demorar alguns minutos. Se não aparecer, registre como estava.
2. **Declaração de recursos de IA** (Etapa 2 da ficha):
   - Leia as opções **ao pé da letra** e salve uma captura delas.
   - No jogo, **não roda nenhum recurso de IA**: não tem modelo, o release não tem internet, e o mestre usa cenas preparadas.
   - Já as **ilustrações estáticas** das cartas foram geradas pelo autor no Google Flow.
   - Se a pergunta for só sobre recursos de IA *no app*, responda que não há.
   - Se perguntar sobre *conteúdo ou ativos gerados por IA*, **não escolha sozinho**. Mostre ao autor o texto exato e as opções, peça a decisão e só então salve.
3. **Categoria e contato** ("Configurações da loja"):
   - Categoria **Jogo**, subcategoria **RPG**. Se não houver RPG, use **Cartas** e registre a escolha.
   - **E-mail de contato:** o e-mail público do desenvolvedor, o mesmo da D1. Se não souber, pergunte ao autor.
   - Site: opcional. Deixe vazio, a menos que o autor indique um.
4. **Faixa Alpha** (`Teste fechado - Alpha`):
   - Configure o **canal de feedback** (e-mail ou URL) com o e-mail de contato.
   - Confira o país: **Brasil**.
   - Crie a lista de e-mails **"Autor"**, só com a conta Google do autor, sem marcar outras listas. Não marque a lista "Teste fechado MVP" e **não envie para revisão** (isso é da D5).
5. **Teste interno**, autorizado pelo autor:
   - Em "Testar e lançar" → "Teste interno", crie uma versão usando o bundle **`49` já presente na biblioteca** ("Adicionar da biblioteca"), sem gerar build novo.
   - Testadores: a lista "Autor".
   - Notas pt-BR: as mesmas da FICHA.
   - Publique para o teste interno, que não passa pela revisão demorada.
   - Copie o **link de participação** (web e Android) para `entregas/play-store-0.7.0/LINKS-TESTE.md` (arquivo local, sem senhas).
6. **Estado da conta**, sem alterar nada:
   - Anote o tipo de conta (pessoal ou organização) e o estado da **verificação de identidade** e do **acesso ao aparelho Android**.
   - Anote se o painel mostra a exigência de "12 testadores por 14 dias" para pedir acesso à produção.
7. **Evidências.** Salve capturas de cada tela salva em `entregas/evidencias-0.7.0/etapa-d2-console/`, sem e-mails de terceiros visíveis (borre ou corte). Atualize, na FICHA, o estado de cada formulário e, no `docs/ROADMAP.md`, a linha "C" e "Última atualização".

## Não faça

- Não envie nada para revisão, não mexa em produção e não altere preços, países de produção, Play App Signing nem o pacote.
- Não apague versões, bundles nem rascunhos.
- Se aparecer um termo novo para aceitar ou um pedido de pagamento ou verificação, **pare e mostre ao autor**.

## Pronto quando

- O ícone aparece em "Todos os apps".
- A ficha principal está salva com ícone, gráfico de recursos e pelo menos 4 capturas.
- A Declaração de IA está salva com a escolha do autor.
- O contato e o canal de feedback estão preenchidos.
- A versão `49` está **disponível no teste interno** e o link de participação está guardado.
- O relatório traz o estado das 11 tarefas do painel, mais o que ainda falta para a D5 (política e Segurança dos dados).

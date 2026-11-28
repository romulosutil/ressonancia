# D1 — Política de privacidade numa URL `https://` pública

Você vai publicar a política de privacidade do jogo **Ressonância** (Android, pacote `br.com.ressonancia.game`) numa URL `https://` pública e estável. A Google Play Console exige essa URL. Sem ela, o formulário "Segurança dos dados" não salva, e o Teste Fechado não pode ser enviado para revisão.

Projeto: `C:\Users\sutil\dev\Pessoal\rpg-coop`. Leia antes:
- `entregas/play-store-0.7.0/PRIVACIDADE.html` (o texto atual)
- `entregas/play-store-0.7.0/FICHA-PLAY-STORE.md` (o que foi declarado à Google)
- `docs/ROADMAP.md`, linha "C" da seção 0.7.0

## Fatos do app (não contradiga)

- O build `release` **não tem a permissão `INTERNET`**. Não tem login, analytics, anúncios, SDK de terceiros nem telemetria.
- Saves, coleção, baralhos e preferências ficam só no aparelho. `allowBackup="false"`, e o backup na nuvem exclui `ressonancia_data`.
- O "relatório de feedback" só sai do aparelho quando a pessoa toca em **Exportar relatório de feedback** e escolhe outro app na tela de compartilhamento do Android. O jogo não envia nada sozinho.
- Classificação: Brasil 10 anos. Público-alvo: 13 anos ou mais, não direcionado a crianças.
- Sem compras com dinheiro real. Os Diamantes (◆) são ganhos jogando.

## Passos

1. **Contato.** A seção "7. Contato" não tem e-mail. Use o **e-mail de contato público do desenvolvedor**, o mesmo que aparece (ou vai aparecer) na ficha da Play Store. Se não souber qual é, **pergunte ao autor**. Não invente e não use um e-mail encontrado em outro lugar do computador.
2. **Revisar o texto** sem mudar o sentido. Confira se tem nome do app, pacote, data de "Última atualização: 25/11/2026", o que fica no aparelho, o relatório exportado manualmente, a ausência de coleta e de compartilhamento, crianças, alterações da política e contato. Precisa ter `lang="pt-BR"` e `<meta name="viewport">`, e ler bem num celular de 360 px.
3. **A página não pode rastrear ninguém**, porque a política diz que nada é coletado. Nada de scripts, fontes, imagens ou analytics de terceiros. Mantenha **desligados** o Vercel Web Analytics e o Speed Insights. Tudo deve vir embutido no próprio HTML.
4. **Hospedar.** Prefira o Vercel: um projeto estático novo, por exemplo `ressonancia-privacidade`, com só o `index.html`, publicado em produção. Se o Vercel não estiver disponível, use o GitHub Pages. A URL final precisa:
   - abrir **sem login** e **sem a Proteção de Deploy do Vercel** (confira em `curl` sem cookie, com resposta `200`, `content-type: text/html` e o texto "Ressonância" no corpo);
   - ser a URL de **produção** estável, não a de um deploy de prévia com hash.
5. **Provar.** Salve em `entregas/evidencias-0.7.0/etapa-d1-privacidade/`:
   - a saída do `curl -sSI` e do `curl -sS | Select-String "Ressonância"`;
   - uma captura da página em 360 px de largura, se tiver navegador.
6. **Registrar.** Ponha a URL em `entregas/play-store-0.7.0/FICHA-PLAY-STORE.md`, seção "Política de Privacidade", e atualize a cópia local de `PRIVACIDADE.html`. Acrescente uma linha curta na linha "C" do `docs/ROADMAP.md` ("Política publicada em <URL> em <data>") e atualize "Última atualização".

## Não faça

- Não mexa na Play Console. Colar a URL lá é tarefa da D5.
- Não mude nada em `android/`.
- Não compre domínio e não crie nada pago.

## Pronto quando

A URL `https://` responde `200` para um cliente anônimo, o texto bate com os fatos acima e traz o e-mail de contato confirmado pelo autor, e a URL está registrada na ficha e no roadmap. No final, devolva a URL e as evidências.

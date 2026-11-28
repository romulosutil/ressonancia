# D1 — Política de privacidade publicada (25/11/2026)

- **URL de produção:** https://ressonancia-privacidade.vercel.app/
- **Hospedagem:** Vercel, equipe `romulodesigns`, projeto estático `ressonancia-privacidade` (só `index.html`, sem build). Deploy `dpl_B7kn6WAUbC6G9kM7MiBff38hhgJ5`, alvo `production`.
- **Fonte:** `entregas/play-store-0.7.0/PRIVACIDADE.html`. O arquivo publicado é idêntico: SHA-1 `2C8BF966C09711C53043FD5505C255339E4305BD`, 5.545 bytes nos dois.
- **Contato:** `sutil.romulo@gmail.com`, confirmado pelo autor nesta etapa.

## Evidências

| Arquivo | O que prova |
|---|---|
| `curl-headers.txt` | `curl.exe -sSI` sem cookie: `HTTP/1.1 200 OK`, `Content-Type: text/html; charset=utf-8`, `Server: Vercel` |
| `curl-body-ressonancia.txt` | `curl.exe -sS` + `Select-String "Ressonância"`: o nome do app aparece no corpo |
| `pagina-publicada.html` | corpo baixado pelo `curl`, igual à cópia local |
| `pagina-360px.png` | captura da página inteira no Chrome (contexto isolado, sem login), viewport `360×780` móvel; `scrollWidth = 360`, sem rolagem horizontal |

## Rastreamento

- A página não tem `<script>`, fontes, imagens nem links externos. O ícone é `data:,` para o navegador não pedir `/favicon.ico`.
- No Chrome, a página fez **1** requisição (o próprio documento).
- O Web Analytics e o Speed Insights do Vercel não foram ativados nesta etapa. Mesmo que alguém os ligue no painel, eles só funcionam com um script na página, e esta página não tem nenhum. A única requisição foi o documento, sem `/_vercel/insights` nem `/_vercel/speed-insights`.

## Observação sobre a proteção

O projeto mantém o padrão do Vercel: a autenticação vale para todas as URLs, exceto os domínios de produção (`all_except_custom_domains`). Por isso `https://ressonancia-privacidade.vercel.app/` abre para qualquer pessoa, enquanto as URLs com hash e a `…-romulodesigns.vercel.app` redirecionam para o login do Vercel. Use só a URL de produção acima.

## Fora do escopo

Nada mudou em `android/` e nada foi feito na Play Console. Colar a URL lá é tarefa da D5.

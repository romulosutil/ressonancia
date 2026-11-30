# Kit da Ficha — Google Play Console (`0.7.0-beta.1` · Teste Fechado #1)

Pacote imutável: `br.com.ressonancia.game` (App ID Play Console: `4972098522465445094`)  
Versão inicial na Play Store: `0.7.0-beta.1` (`versionCode = 49`, `targetSdk = 36`)

---

## 1. Textos principais da ficha da loja (Português — Brasil)

### Nome do app (máx. 30 caracteres)
```text
Ressonância
```

### Descrição curta (máx. 80 caracteres)
```text
RPG cooperativo tático de cartas com Rhen e Ilsa: solo ou dupla offline.
```
*(72 caracteres)*

### Descrição completa (máx. 4.000 caracteres)
```text
Lute lado a lado em Ressonância, um RPG cooperativo tático de cartas onde duas forças precisam agir em sincronia para salvar Solvarra.

Controle Rhen, um ferreiro de lâmina flamejante focado em impacto e defesa física, e Ilsa, uma maga capaz de tecer escudos, controle e laços dourados de apoio. Jogue sozinho com um parceiro tático inteligente ou divida o mesmo aparelho com outra pessoa no modo dupla local.

• Combate tático por turnos e posição
A ordem das cartas importa. Planeje ações em dois blocos, reposicione cartas na mão com movimentos táticos e acerte os inimigos certos antes que executem suas intenções anunciadas.

• Cooperação pelo Elo
Cada herói brilha mais quando apoia o parceiro. Carregue o medidor de Elo para liberar promoções que fortalecem as cartas do aliado no calor da batalha e vire lutas difíceis com combos combinados.

• Jornada com escolhas e consequências
Avance por cinco atos em Solvarra, enfrente encontros crescentes até o confronto contra Kael, tome decisões narrativas registradas na Crônica e personalize os baralhos com técnicas alternativas desbloqueadas jogando — sem anúncios e sem compras com dinheiro real.

• Voltéria, o futuro de Solvarra
Depois de concluir Solvarra, abra uma segunda jornada de cinco atos em Voltéria. Reencontre consequências das escolhas registradas na Crônica e experimente outras técnicas nos combates dessa era.

• Feito para jogar offline
Todo o progresso, coleção, baralhos e preferências ficam salvos localmente no seu aparelho. Em caso de sugestão ou bug durante o Teste Fechado, você pode exportar um relatório técnico de feedback diretamente pela tela Mais.
```

### Notas da versão — `0.7.0-beta.1` (máx. 500 caracteres)
```text
Primeira edição do Teste Fechado #1 (0.7.0-beta.1):
- Conjunto 5.0-J.4 como padrão das jornadas em Solvarra, com 18 técnicas disponíveis em empréstimo para teste e 7 técnicas aprovadas desbloqueáveis com Diamantes ganhos jogando.
- Otimização de tamanho com WebP lossless, redução por R8 e modo 100% offline sem permissão de internet.
- Adicionada seção Sobre e Privacidade em Mais e fluxo dedicado para exportar relatório de feedback.
```

### Notas da versão — `0.7.0-beta.2` (`versionCode 50`, máx. 500 caracteres)
```text
Novas ilustrações (0.7.0-beta.2):
- As 15 cartas que ainda usavam a arte de outra carta ganharam ilustração própria: o kit base de Rhen e Ilsa (Golpe de Forja, Muralha Rubra, Clamor da Forja, Agulha de Cristal e Elo de Ressonância) e 10 técnicas.
- Agora as 18 técnicas de Rhen e Ilsa têm arte própria na Coleção, no baralho e no combate.
- Regras, números e preços não mudaram.
```

### Notas da versão — `0.7.0-beta.3` (`versionCode 51`, máx. 500 caracteres)
```text
A arte evolui com a carta (0.7.0-beta.3):
- Quando uma carta sobe de nível no combate (Bronze, Prata e Ouro), a ilustração muda junto, no momento da promoção ou da fusão.
- Na Coleção, o detalhe da carta mostra a arte dos três níveis.
- Cartas sem arte por nível continuam com a ilustração de sempre.
- Com movimento reduzido, a troca é direta, sem animação.
- Regras, números e preços não mudaram.
```

---

### Notas da versão — `0.7.0-beta.5` (`versionCode 53`, máx. 500 caracteres)

```text
Todas as cartas e Pontes de cada mundo estão disponíveis por empréstimo neste Teste Fechado. Jogue com o baralho inicial ou experimente suas próprias combinações desde a primeira luta. Conclua Solvarra para abrir Voltéria. Suas compras e descobertas continuam salvas no perfil.
```

---

### Notas da versão — `0.7.0-beta.6` (`versionCode 54`, máx. 500 caracteres)

```text
As técnicas de Rhen e Ilsa têm novas faixas ilustradas e impactos próprios. Veja as cartas mudarem de nível no ritmo da fusão e do Elo, e acompanhe a Ponte e a Ressonância Dupla pelo arco dourado. Voltéria ganhou trilha original, com pulso de Sobrecarga e música mais calma nas Provas. A opção de movimento reduzido mantém os sinais de combate em versões estáticas.
```

---

### Notas da versão — `0.7.0-beta.19` (`versionCode 67`)

As rodadas avançam automaticamente ao fim da reprodução. A fusão manual foi corrigida e Bronze, Prata e Ouro ficaram mais fáceis de distinguir. O combate ganhou animações, impactos e cenários pintados. Em Solvarra e Voltéria, cartas e Pontes ficam disponíveis por empréstimo durante o teste. Conclua Solvarra para abrir Voltéria, que ganhou trilha original.

## 2. Gráficos da loja (já prontos nesta pasta)

- **Ícone do app (`512×512`, PNG 32-bit):** [`icon-512x512.png`](icon-512x512.png)
- **Gráfico de recursos (`1024×500`, PNG):** [`feature-graphic-1024x500.png`](feature-graphic-1024x500.png) *(opcionalmente substituível via Google Flow com os prompts em [`PROMPT-ARTE-LOJA.md`](PROMPT-ARTE-LOJA.md))*
- **Capturas de tela de celular:** atualizadas em `26/11/2026` (D5b) com **6 capturas originais do Galaxy S25 Ultra (`1440×3120`)** da `0.7.0-beta.2` (`12-s25-abertura.png`, `14-s25-preparo-decks-luta1.png`, `15-s25-luta1-inicio.png`, `23-s25-colecao-rhen-tecnicas.png`, `24-s25-detalhe-cruz-do-amanhecer.png`, `32-s25-dupla-vez-da-ilsa.png`), substituindo as 4 capturas da `versionCode 48`.

**Estado na Play Console (26/11/2026, após D5b):** a página principal da loja foi **atualizada e enviada para revisão** com nome, descrição curta e descrição completa iguais a esta ficha (11, 72 e 1405 caracteres), ícone `512×512`, gráfico de recursos e as **6 capturas de celular do S25 Ultra** (`versionCode 50`). Não há capturas de tablet. Captura salva em [`../evidencias-0.7.0/etapa-d5/51-ficha-capturas-50.png`](../evidencias-0.7.0/etapa-d5/51-ficha-capturas-50.png).

**Declaração de recursos de IA (Etapa 2), atualizada na D5b em 26/11/2026 por decisão do autor:** todos os **8 recursos** da ficha (o ícone `512×512`, o gráfico de recursos `1024×500` e as **6 novas capturas do S25 Ultra**) foram marcados como **"gerados ou editados com IA"** (`Rotular recursos e enviar`). Capturas da decisão original em [`01-declaracao-ia-opcoes.png`](../evidencias-0.7.0/etapa-d2-console/01-declaracao-ia-opcoes.png) e [`02-declaracao-ia-rotulos.png`](../evidencias-0.7.0/etapa-d2-console/02-declaracao-ia-rotulos.png).

**Capturas de gameplay enviadas em 26/11/2026.** O conjunto traz combate, plano, dupla local, escolha de jornada e vitória da beta.2, além de duas telas de baralho e arte por nível da beta.4. As sete capturas foram rotuladas na declaração de IA por exibirem as ilustrações geradas e publicadas junto com o Alpha 52 em 26/11 às 15h18. [Prévia](gameplay/previa-gameplay.jpg) · [Arquivos e ordem](gameplay/LEIA-ME.md)

---

## 3. Guia de formulários obrigatórios da Play Console

### Política de Privacidade
- **URL pública (produção):** `https://ressonancia-privacidade.vercel.app/` *(publicada em 25/11/2026 no Vercel, projeto estático `ressonancia-privacidade`; responde `200` sem login; evidências em [`../evidencias-0.7.0/etapa-d1-privacidade/`](../evidencias-0.7.0/etapa-d1-privacidade/)).*
- Cópia local idêntica ao publicado: [`PRIVACIDADE.html`](PRIVACIDADE.html). Contato público: `sutil.romulo@gmail.com`.
- Ao mudar o texto, atualize a data de "Última atualização" e publique de novo no mesmo projeto, para a URL continuar a mesma.
- A Google Play exige uma URL `https://` pública mesmo quando o app é 100% offline e não coleta dados.
- **Salva na Play Console em 25/11/2026** (Conteúdo do app → Política de Privacidade). Captura: [`../evidencias-0.7.0/etapa-d5/01-politica-privacidade-salva.png`](../evidencias-0.7.0/etapa-d5/01-politica-privacidade-salva.png).
- **Link dentro do app (P30):** a Console exige o link também **dentro do app**. Desde 25/11/2026 o código tem isso: o modal "Sobre e privacidade" mostra a URL e o botão "Ler a política completa no navegador". A URL fica centralizada em `AppLinks.PRIVACY_POLICY_URL`, e o `AppLinksTest` confere que ela é igual à desta ficha. A mudança chega aos testadores no build `beta.2` (D3). O `0.7.0-beta.1` (49) que está no rascunho ainda não tem o link.

### Segurança dos Dados (Data Safety)
- **Seu app coleta ou compartilha algum dos tipos de dados do usuário obrigatórios?** → **Não** *(**salvo em 25/11/2026**. Prévia na loja: "Nenhuma coleta de dados foi declarada" e "Os dados não são compartilhados com terceiros". Captura: [`../evidencias-0.7.0/etapa-d5/02-seguranca-dos-dados-salva.png`](../evidencias-0.7.0/etapa-d5/02-seguranca-dos-dados-salva.png). Depois disso, "Conteúdo do app" ficou "Tudo em dia").*
  - Conferido contra a [ajuda oficial](https://support.google.com/googleplay/android-developer/answer/10787469?hl=pt-BR). Ali, "coletar" quer dizer o app transmitir dados para fora do aparelho, e o processamento só no aparelho não precisa ser declarado. A transferência para outro app por "ação iniciada pelo usuário, em que ele espera que os dados sejam compartilhados" não conta como compartilhamento.
  - O build `release` não declara `android.permission.INTERNET`, não envia telemetria, não possui login nem SDKs de analytics/anúncios.
  - O relatório de feedback só sai quando o usuário clica manualmente em *Exportar relatório de feedback* e escolhe um aplicativo externo no compartilhamento do Android.

### Anúncios *(Concluída em 25/11/2026)*
- **Seu app contém anúncios?** → **Não, meu app não contém anúncios.**

### Acesso ao app (App Access) *(Concluída em 25/11/2026)*
- **Todas as funcionalidades estão disponíveis sem restrição especial / login?** → **Todas as funcionalidades estão disponíveis sem acesso especial.** *(App offline sem conta ou senha).*

### Classificação indicativa (IARC) *(Concluída em 25/11/2026 — Brasil: 10 anos · ESRB: 10+ · PEGI: 7)*
- Categoria aplicada: **Jogo** (`Role Playing` / RPG tático de cartas).
- Violência: **Violência fantasiosa contra humanos e não humanos** (ambiente fantástico, reações irrealistas, retratada à distância, sem sangue/gore).
- Medo, linguagem imprópria, drogas, sexo, apostas em dinheiro real, compras digitais ou interação/localização entre usuários: **Não**.

### Público-alvo e conteúdo *(Concluída em 25/11/2026)*
- Faixas etárias aplicadas: **13 a 15, 16 a 17 e Maiores de 18 anos** *(não direcionado especificamente a crianças menores de 13 anos)*.
- **ID de publicidade, Apps governamentais, Recursos financeiros e Apps de saúde** *(Concluídas em 25/11/2026)*: **Não / sem recursos financeiros / sem recursos de saúde**.

### Play App Signing e upload do `.aab`
- **Pacote enviado ao Teste interno e ao Alpha (D5b, `26/11/2026`):** cópia congelada `.tooling/d5-envio-50/app-release-50.aab` (`50 (0.7.0-beta.2)`, `37.180.027` bytes, SHA-256 `52D43A31FB49E7985B9EF5F3E072392FB958993FE5511450C53569ADA36A818A`, `SDK de destino: 36`, ReTrace embutido `mapping-50.txt`, `34,1 MB` estimados para novas instalações na faixa Alpha; o pacote `49` permaneceu na biblioteca).
- **Pacote local da etapa seguinte (`0.7.0-beta.3`, E1 — ainda não enviado à Play Console):** `.tooling/e1-envio-51/app-release-51.aab` (`51 (0.7.0-beta.3)`, `42.482.885` bytes, SHA-256 `860D767081FDDDE44A429F97DE973A9B2BA94B72175B6A3970DFBC67FEF5F761`).
- **Desofuscação R8:** `mapping-50.txt` / `mapping-51.txt` (embutidos automaticamente nos respectivos `.aab` com ReTrace confirmado).
- A chave permanente em `C:\Users\sutil\OneDrive\Documentos\Ressonancia-Play-Keys\ressonancia-upload.jks` (`CN=Ressonancia Studio`) atua como chave de assinatura/upload local para o Play App Signing.

### Configurações da loja — 30/11/2026
- App ou jogo: **Jogo**; categoria: **RPG**.
- Tags aplicadas: **Batalha de cartas**, **RPG por turnos** e **RPG tático**.
- E-mail de contato público: `sutil.romulo@gmail.com`. Telefone e site: vazios.
- Descrição pt-BR com Voltéria em análise no Google. Ícone, gráfico e sete capturas com rótulos de IA conferidos no Console.

### Teste interno — 30/11/2026
- Versão **`67 (0.7.0-beta.19)`** publicada em **30/11/2026** e confirmada no S25 Ultra pelo instalador `com.android.vending`. [Relatório do build 67](../evidencias-0.7.0/beta19-play-console.md)
- Versão **`50 (0.7.0-beta.2)`** publicada em **`26/11/2026 01:04`** (horário da Console) com as notas `pt-BR` desta ficha. Status: **"Disponível para testadores internos"** (instalada e validada via Play Store no Galaxy S25 Ultra `SM-S938B` em [`../evidencias-0.7.0/etapa-d5-relatorio.md`](../evidencias-0.7.0/etapa-d5-relatorio.md)).
- Testadores: lista **"Autor"**. Link de participação em [`LINKS-TESTE.md`](LINKS-TESTE.md).
- Aviso não bloqueante: o bundle tem código nativo sem símbolos de depuração enviados.

### Estado do painel e faixa Alpha *(26/11/2026, após D5b)*
- **Envio para revisão (`Teste fechado - Alpha`):** todas as **15 mudanças** (faixa Alpha com `50 (0.7.0-beta.2)`, país **Brasil**, lista **"Autor"** apenas, feedback `sutil.romulo@gmail.com`, ficha `pt-BR` com 6 capturas S25 Ultra + 8 rótulos de IA, Conteúdo do app completo e configurações) foram confirmadas e enviadas para revisão em **`26/11/2026 ~10:59 -03:00`**. Status atual: **"Alterações em análise — As mudanças estão sendo revisadas"** ([`53`](../evidencias-0.7.0/etapa-d5/53-visao-geral-antes-envio.png), [`54`](../evidencias-0.7.0/etapa-d5/54-enviado-revisao.png)).
- **Relatório de pré-lançamento:** ainda vazio antes e logo após a submissão ([`50`](../evidencias-0.7.0/etapa-d5/50-pre-lancamento.png), [`56`](../evidencias-0.7.0/etapa-d5/56-pre-lancamento-pos-envio.png)), pois o Google Play não gera o relatório apenas com Teste Interno. **Conferir ~1 h após este envio** antes de marcar `"Teste fechado MVP"`.
- **Produção:** exige teste fechado com **12 testadores por 14 dias** (a contagem começa após a aprovação do Alpha e marcação da lista `"Teste fechado MVP"`).
- **Status de comerciante e verificação da conta:** conta **pessoal**, contatos verificados ✓. Em **`26/11/2026 ~11:06 -03:00`**, por decisão do autor, foi declarada como **`"Não comerciante"`** após conferir que o texto da Console mantém o **Brasil** sem restrição e não exige documentos adicionais ([`55-nao-comerciante.png`](../evidencias-0.7.0/etapa-d5/55-nao-comerciante.png)). **Obrigatório alterar para "comerciante" antes de habilitar qualquer venda com dinheiro real (Play Billing / assinatura do narrador) ou distribuir na União Europeia.**

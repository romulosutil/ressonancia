# Alpha da Google Play: ordem dos prompts D1–D5

Criado em 25/11/2026. Objetivo: deixar o **Teste Fechado #1** (`Teste fechado - Alpha`) pronto para receber pessoas, com cada item comprovado por execução real, não só por documento. O autor cuida de arrumar os testadores.

| Prompt | O que faz | Tipo de agente | Depende de |
|---|---|---|---|
| [D1](alpha-d1-politica-privacidade.md) | Publica `PRIVACIDADE.html` numa URL `https://` pública e acrescenta o e-mail de contato | Agente de código com Vercel (ou GitHub Pages) | — |
| [D2](alpha-d2-console-ficha-e-interno.md) | Play Console, parte 1: ícone (o "thumb"), gráfico de recursos, capturas, Declaração de IA, contato, canal de feedback e **teste interno** com a `versionCode 49` | Agente com navegador logado na conta do autor | — |
| [D3](alpha-d3-artes-flow-beta2.md) | Baixa as artes do Flow, liga as 15 cartas que ainda usam arte provisória e gera a `0.7.0-beta.2` (`versionCode 50`) | Agente de código com navegador logado no Google Flow | — |
| [D4](alpha-d4-verificacao-empirica.md) | Verificação empírica independente da `beta.2`: bateria completa, emulador API 36, build de release, atualização 49→50, monkey, desempenho e aparelhos físicos | Agente de código com `adb` (de preferência **outro** agente, não o que fez a D3) | D3 |
| ~~[D5](alpha-d5-console-envio-alpha.md)~~ | Substituída pela D5b. Os passos 1 e 2 (política e Segurança dos dados) foram salvos em 25/11/2026 | — | — |
| [D5b](alpha-d5b-submeter-alpha.md) | Portão (D4 fechada, `.aab` aprovado, artes aprovadas pelo autor, nenhum 50 na Play), depois o 50 no teste interno, instalação e jogo pela Play no S25 Ultra, pré-lançamento, capturas novas, Alpha e **envio para revisão** | Agente com navegador e `adb` | D4 fechada |

| [E1](alpha-e1-arte-por-nivel-beta3.md) | Uma arte por nível (Bronze, Prata e Ouro) com as variantes do Flow, e a `0.7.0-beta.3` (`versionCode 51`) como atualização do teste fechado | Agente de código, com Flow e `adb` | D4 fechada. Roda em paralelo com a D5b: o `.aab` 50 está congelado em `.tooling\d5-envio-50\` e o celular é dividido pelas regras dos dois prompts |

## Como rodar

- **Agora, em paralelo:** D1, D2 e D3. Não mexem nos mesmos arquivos. D1 e D2 só tocam em `entregas/play-store-0.7.0/`. D3 mexe em `android/` e `entregas/arte-flow-0.7.0/`.
- **Depois da D3:** a D4.
- **Por último:** a D5, quando a D4 der o veredito "pronto para pessoas".

## Estratégia de testadores (sugerida)

- A primeira revisão de um app novo é a mais lenta. A D5 envia o Alpha para revisão com uma lista **"Autor"**, que tem só a conta do autor. Quando a revisão aprovar e a lista real estiver pronta, o autor acrescenta a lista **"Teste fechado MVP"** na faixa Alpha. Mexer na lista de testadores não pede nova revisão.
- Conta pessoal criada depois de novembro de 2023: a produção só libera com **12 ou mais testadores inscritos por 14 dias seguidos**. Mire em 15 a 20. Cada pessoa precisa aceitar o convite pelo link de participação com a **mesma conta Google** da lista.

## Regras fixas para todos os prompts

- Nunca colocar `.jks`, `.keystore`, senhas nem o conteúdo de `CREDENCIAIS-UPLOAD-PLAY.txt` em arquivos do projeto, em logs ou em capturas.
- Não publicar em **produção**, não criar cobranças, não mudar o pacote `br.com.ressonancia.game` nem o Play App Signing.
- Reportar com precisão o que foi **compilado**, **instalado**, **jogado** ou só **conferido em documento**. Não chamar verificação documental de teste em aparelho.
- Não usar worktrees nem branches extras.
- Toda mudança em `android/*/src` atualiza, na mesma entrega, o `docs/ROADMAP.md` e o mapa Floorplan (`.\scripts\floorplan.ps1 refresh`, `describe`, `android/floorplan/recent-work.json`, `build`), conforme `AGENTS.md`.

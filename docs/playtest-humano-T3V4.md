# Protocolo de playtest humano — ruleset 5.0-T.3-cand4 (T3V4), APK 0.2.5

27/10/2026. Sessão com **2 a 4 duplas reais** nos modos locais (dupla no mesmo aparelho; solo com bot opcional). O padrão do app segue **T.2**; o T3V4 é candidato e só roda com a opção de teste ligada. Marcas: **(H)** hipótese não medida. Números de simulação vêm de `docs/ruleset-5.0-T.3-cand4.md` (seção indicada) e são de perfis simulados, não de pessoas.

## 1. Perguntas da sessão

A simulação mede o motor com perfis caricatos. Só pessoas respondem:

- **(a) Juízo no T1 nos rastros.** Com Carga de abertura 3, o Juízo das Cinzas é anunciado já no turno 1 e executado no fim dele, sem turno de aviso; a única defesa é cancelar (Congelar/Atordoar) (cand4 §1). É lido como **desafio legível** ou como **injusto/armadilha**?
- **(b) Novato após derrota.** Na simulação, nov+nov perde 13,46% das aventuras na 1ª tentativa de Kael (faixa-alvo 2–8%) e 22,2% com 20% de ruído (cand4 §5). Quem perde desiste ou aprende? A semente variada no "Tentar de novo" ajuda ou irrita?
- **(c) Cooperar vale mais?** A dupla percebe que Ponte, Elo e Ressonância compensam (a simulação diz coop+coop vence Kael ~0,56 turno mais rápido que ego+ego, cand4 §4)? Ou só percebe depois, ou nunca?
- **(d) Descansar × Preparar a Ponte** é uma escolha de verdade ou há uma resposta óbvia? (Descansar dá +1 Centelha inicial em Kael; a Ponte cura 10 e dá bônus 4 por carta Ponte.)
- **(e) Duração e ritmo.** Kael leva ~6 turnos para competentes (mediana 6, p90 7) e até 8 para nov+nov (cand4 §3, B1). A aventura inteira cabe em tempo confortável? Há cansaço ou tédio?

## 2. Recrutamento e grupos

- **Duplas:** 2 a 4. Pelo menos **1 dupla com alguém que nunca jogou** (responde a (a) e (b)); idealmente **1 dupla experiente neste jogo** (responde a (c), (d) e dá o contraste de leitura do Juízo). Se possível 1 dupla "intermediária" (já viu o jogo, sem domínio).
- **Sessões:** 1 por dupla, ~75–90 min com folga (seção 4). Não repetir a mesma dupla no mesmo dia: o segundo jogo já vem com aprendizado. Segunda sessão da mesma dupla só se o autor quiser medir aprendizado, e vira um registro separado.
- **Rotas:** alternar. **Metade das duplas pelos rastros, metade pela vila.** Motivo: o Juízo no T1 só existe nos rastros (Carga 3); na vila a abertura é Carga 0 e o primeiro Juízo vem em T2–T4 (cand4 §1). A vila é o contraste interno sobre o que é "ritmo normal" de Kael. Com 2 duplas: uma em cada rota. Com 3: 2 nos rastros, 1 na vila. Com 4: 2 e 2. Quem joga a vila não responde a (a); responde às demais.
- **Fogueira:** **deixar a dupla escolher livremente** (não induzir) e registrar a escolha e o porquê dito em voz alta. Isso alimenta (d). Se todas escolherem a mesma opção, anotar; não forçar.
- **Ordem de papéis:** deixar a dupla decidir quem joga Rhen e quem joga Ilsa; registrar. No mesmo aparelho, anotar também quem segura o aparelho primeiro.
- **Solo com bot (opcional):** só com jogador novato, depois da sessão de dupla, em rota diferente da já jogada. Registrar em linha separada.

## 3. Preparação

- **Aparelho:** 1 telefone Android 8.0+ (API 26) por dupla (modo mesmo aparelho); carga acima de 80%, brilho médio-alto, modo não perturbe, rede desligada (jogo é offline). Mesmo modelo para todas as duplas, se possível; senão registrar o modelo.
- **Instalação manual do APK:** transferir o `ressonancia-0.2.5-debug.apk` ao aparelho, abrir pelo gerenciador de arquivos e permitir a instalação quando solicitado (arquivo `entregas/ressonancia-0.2.5-debug.apk`, com `.sha256` ao lado; procedimento em `entregas/LEIA-ME-INSTALACAO.md`). Atualizar por cima, sem desinstalar. Conferir o SHA-256 se houver arquivo `.sha256`.
- **Conferir a versão 0.2.5**: o app não mostra a versão na tela; conferir em Configurações do Android › Apps › Ressonância (versão 0.2.5). O relatório exportado também traz `appVersion`. e que o save anterior, se houver, não interfere: iniciar **Nova aventura**.
- **Ligar "Regras de teste":** Início › **Nova aventura** › escolher **Solo com bot** ou **Dupla no mesmo aparelho** › rolar até o interruptor **Regras de teste (T.3 candidato)** (abaixo do código de teste, acima do botão) e ligar › **Entrar na Taverna do Elo**. Vem desligado; o app lembra a escolha só para aventuras novas. Durante a partida aparece a etiqueta **"Regras de teste · 5.0-T.3-cand4"** (cena, cabeçalho e menu do combate, cartão "Aventura em andamento" e relatório). Sem a etiqueta, a sessão está em T.2: recomeçar.
- **Conferir o rótulo "Regras de teste"** visível na partida (e a versão de regras `5.0-T.3-cand4` no relatório, seção 7). Se o rótulo não aparecer, descartar a partida e recomeçar; nunca jogar T.2 achando que é T3V4.
- **Rota rastros:** conferir na cena do Portão a frase "Kael abre o combate com Carga 3." (cand4 §1). Se a dupla de rastros não vir isso, a partida não vale como T3V4.
- **Gravação de tela:** só com consentimento escrito ou gravado (seção 9); testar antes que grava e que não dispara notificações por cima da tela. Gravar também o áudio da dupla, se aceitarem (as frases da folha de observação vêm daí).
- **Condutor:** 1 pessoa por dupla (ou 1 observando 2 duplas em salas separadas), com folha impressa (seção 5) e cronômetro. Sem explicar regras além do tutorial do jogo.
- **Materiais:** folha de observação, questionário (seção 6), modelo de registro (seção 10), caneta, carregador.

## 4. Roteiro da sessão (tempo estimado)

| Etapa | Tempo | O que acontece |
|---|---|---|
| Recepção e consentimento | 5–8 min | Explicar o objetivo ("testar o jogo, não vocês"), assinar/gravar consentimento, perguntar experiência prévia com jogos de cartas/RPG. |
| Aquecimento | 5 min | Abrir o app, criar a aventura com **Regras de teste** ligado, escolher heróis. Só o tutorial do jogo; nenhuma regra falada. |
| Aventura: Taverna | 3–5 min | Dupla lê e escolhe a rota (a rota é **definida pelo condutor** conforme a seção 2; o condutor só diz "hoje vocês seguem os rastros/protegem a vila" ou deixa a dupla escolher se for a dupla sem restrição). |
| Aventura: Encontro | 10–15 min | Primeiro combate (lobos / Sentinela + lobo). Condutor só observa. |
| Fogueira | 3 min | Dupla escolhe Descansar ou Preparar a Ponte. Registrar a escolha. |
| Aventura: Kael | 15–30 min | Portão de Cinzas, luta de Kael, até 4 tentativas. Se a dupla perder, usa as opções de repetir/recomeçar do app (botões **"Repetir esta luta com Vida cheia"** e **"Recomeçar a aventura"**; no candidato, repetir abre com outra ordem de cartas e intenções — semente variada, GDD §10 — e isso não é anunciado na tela; "Recomeçar" mantém as regras de teste). |
| Questionário | 8–10 min | Cada jogador responde sozinho, sem conversar (seção 6). |
| Conversa livre | 5–10 min | Perguntas abertas, sem defender o jogo. |

**Total esperado:** ~60–80 min; teto 90. Se uma derrota longa estourar o tempo, a dupla pode parar (pausa a qualquer momento, seção 9) e o relatório mostra até onde foi.

### O que o condutor faz e NÃO faz

- **Faz:** anotar na folha; cronometrar; responder **dúvidas de interface** ("onde fica X", "como volto"); parar a sessão se alguém pedir; avisar se o aparelho travar ou se o rótulo "Regras de teste" sumir.
- **NÃO faz:** ensinar regras, sugerir jogada, comentar o que o Kael vai fazer, dizer "esse turno é perigoso", reagir ao acerto/erro com expressão ou som. Se perguntarem "o que eu faço?", responder "o que vocês acharem melhor".
- **Quando intervir:** (1) bug ou travamento: anotar, fotografar a tela, tentar retomar; (2) confusão de interface que bloqueie por mais de ~1 min: responder só a pergunta de interface e anotar o momento; (3) desconforto, frustração intensa ou pedido de parar: pausar e oferecer encerrar (seção 9). Nunca intervir por causa de uma derrota ou jogada ruim.
- **Perguntas ao fim de cada luta (opcionais, 1 por luta, sempre as mesmas):** "O que aconteceu nesse turno que vocês não esperavam?" Anotar a resposta literal.

## 5. Folha de observação (uma linha por luta; preencher à mão)

Preencher durante a partida; as frases literais valem mais que interpretação.

| Dupla | Luta (Enc./Kael #tent.) | Turno de cada Caído / derrota | Juízo no T1 percebido? Reação verbal (só rastros/Kael) | Ponte (nº) | Elo (nº) | Ressonância (turno) | "Tentar de novo" usado? Resultado | Confusão de interface (onde, quanto tempo) | Frases ditas | Clima (1-5) |
|---|---|---|---|---|---|---|---|---|---|---|
| | | | | | | | | | | |
| | | | | | | | | | | |
| | | | | | | | | | | |

**Frases-gatilho a anotar literalmente** (marcar se disseram): "injusto", "não vi chegando", "não deu pra fazer nada", "sem chance", "ok, agora entendi", "dessa vez eu sei", "vamos de novo", "quero parar", "isso foi legal". Incluir quem disse e em que turno.

**Observações específicas por pergunta:**
- **(a)** No T1 de Kael nos rastros: a dupla percebeu o anúncio do Juízo antes de jogar? Tentou cancelar (Congelar/Atordoar)? Leu o aviso do Portão ("Carga 3")? Reação ao dano no fim do T1.
- **(b)** Depois de uma derrota: quanto tempo até decidir; falam em estratégia nova ou em desistir; mudam o plano na tentativa seguinte? (A semente variada muda a ordem inicial: perguntar, ao fim, se notaram.)
- **(c)** Falam em "combinar", "te passo a Ponte", "usa o Elo"? Quem inicia a coordenação?
- **(d)** Na Fogueira: quanto tempo discutem, que razão dão, se se arrependem na luta de Kael.
- **(e)** Cronometrar a aventura e cada etapa; anotar bocejo, celular fora do jogo, pedido de pausa.

## 6. Questionário pós-sessão (por jogador, sem combinar respostas)

Escala 1 = discordo totalmente ... 5 = concordo totalmente.

1. (a) "Os ataques mais fortes do Kael foram **justos**: eu entendi o que ia acontecer antes de acontecer." (1–5) Aberta: "Teve algum momento em que você sentiu que não dava pra fazer nada? Qual?"
2. (a) "Se o chefe agiu forte logo no primeiro turno, isso me pareceu **um desafio** e não uma armadilha." (1–5; só rastros; na vila marcar "não houve")
3. (b) "Depois de perder (ou de quase perder), eu quis **tentar de novo**." (1–5; se não perdeu, "não perdi") Aberta: "O que você faria diferente na próxima vez?"
4. (c) "Jogar **junto** (passar Ponte, usar Elo, fazer Ressonância) valeu a pena." (1–5) Aberta: "Quando cooperar mais ajudou? Quando atrapalhou?"
5. (d) "A escolha da Fogueira (Descansar × Preparar a Ponte) **importou**." (1–5) Aberta: "Você teria escolhido a outra? Por quê?"
6. (e) "A aventura teve um **tamanho bom**." (1–5) Marcar: curta demais / boa / longa demais.
7. Geral: "Eu jogaria de novo." (1–5) e "Eu recomendaria a um amigo." (1–5)
8. Aberta: "O que mais te frustrou? O que mais te empolgou?" e "Algo na tela que você não entendeu?"

Registrar também: idade (faixa), experiência prévia com RPG/cartas (nenhuma/pouca/muita), nome **codificado** (J1, J2).

## 7. Dados a coletar do app

- **Relatório de playtest:** em **Opções e relatório de teste**, exportar o relatório (compartilha regras/seed, turnos, contribuições e falhas; `entregas/LEIA-ME-INSTALACAO.md`). O relatório identifica tentativas pela versão de regras (`rulesetVersion`); conferir que consta `5.0-T.3-cand4`.
- **Onde fica e como enviar ao autor:** "Exportar relatório de teste" grava `relatorio_<sessão>.json` e `.md` na pasta privada do app (não acessível pelo gerenciador de arquivos) e abre a **folha de compartilhar do Android** com o texto do relatório. O condutor envia ao autor (e-mail/mensageiro) logo após cada sessão e anota o nome `relatorio_<sessão>` na seção 10.
- **Exportar logo após a aventura**, antes de iniciar outra: o LEIA-ME avisa para exportar o relatório antigo antes de começar nova aventura/treino. Não apagar a aventura antes de exportar.
- **Também guardar:** gravação de tela (se consentida), fotos de bug, folha de observação digitalizada, questionários.
- **Comparar só relatórios da mesma versão de regras.** Partidas T.2 ou sem o rótulo "Regras de teste" ficam de fora das conclusões.

## 8. Critérios de leitura

Com 2–4 duplas não há estatística: **a leitura é qualitativa e serve para decidir o próximo passo, não para provar nada.** A simulação prevê, para dois novatos, ~13% de derrota na 1ª tentativa de Kael (13,46%) e ~21% de Caído (cand4 §5); para competentes, ~0% (G1). Portanto, esperar que a maioria das duplas **vença** na 1ª.

| Sinal | Leitura | Ação sugerida |
|---|---|---|
| **(H)** ≥2 duplas chamam o Juízo do T1 de injusto ("não vi chegando", "sem chance") | A Carga 3 sem aviso é percebida como armadilha | Testar o braço **`V4-onlyR140`** (Carga 2 com aviso no T2, Ressonância 140; 17/23 metas, A1 9,7%, F4 +5,9 fora; cand4 §3/§9). |
| **(H)** O Juízo do T1 é notado, discutido e a dupla tenta cancelar; ninguém fala em injusto | Desafio legível | Manter o T3V4 como candidato; levar à decisão do autor com F4 preservado. |
| **(H)** O novato perde, mas quer tentar de novo e muda de tática | Derrota ensina | Aceitar o custo de A1 (13,5%) no T3V4. |
| **(H)** O novato perde e desiste/abandona ("não quero mais") | Custo de A1 alto demais | Recuar para `V4-onlyR140` ou rever o texto/aviso do Portão antes de qualquer promoção. |
| **Ninguém perde** (todas as duplas vencem Kael na 1ª) | Compatível com a simulação (competentes ~0%; 13% é a taxa de dois novatos) | Não concluir "fácil demais": a amostra é pequena. Olhar Vida perdida, turnos e o relato de tensão. Se também ninguém sentiu risco, registrar para o autor decidir. |
| Duas ou mais duplas descrevem Descansar ou a Ponte como "óbvia" | (d) sem dilema | Anotar; F1 simulado está dentro da faixa (+0,08), mas a leitura humana vale. |
| A dupla não percebe a diferença de cooperar | (c) fraco | Ver se Ponte/Elo/Ressonância foram usados; se sim e não notaram, é problema de clareza (UI/texto), não de número. |
| Duração >90 min ou queixa de tamanho | (e) ruim | Anotar por etapa onde cansou. |
| Kael dura muito além de 6–8 turnos | Fora do esperado (B1) | Anotar seeds, enviar o relatório. |

Não promover nada (default, GDD, `defaultRuleset`) com base nesta sessão. O resultado é insumo para a decisão do autor.

## 9. Ética e cuidado

- **Consentimento:** explicar objetivo, gravação (tela e áudio), uso dos dados e que podem parar quando quiserem. Gravação só com consentimento por escrito ou gravado; quem recusar joga sem gravação.
- **Anonimização:** nomes codificados (J1, J2, Dupla A/B/C...) em folhas, relatórios e arquivos; não guardar nome real junto das respostas. Apagar gravações brutas depois da transcrição, se combinado.
- **Pausa a qualquer momento**, sem justificativa. Pausar sem constrangimento; perguntar se querem continuar.
- **Desconforto com a derrota:** o objetivo é testar o jogo, não a pessoa. Se alguém ficar visivelmente frustrado, oferecer parar, lembrar que a dificuldade é parte do teste.
- **Nada de cobrança.** Sem compra, sem anúncio, sem Play Console; é instalação manual de APK de teste. Sem pagamento obrigatório pelo teste; agradecimento é opcional.
- Menores de idade só com autorização do responsável.

## 10. Modelo de registro (uma linha por dupla; o autor consolida)

| Campo | Dupla A | Dupla B | Dupla C | Dupla D |
|---|---|---|---|---|
| Data / duração total (min) | | | | |
| Perfil (novato / intermediária / experiente) | | | | |
| Modo (mesmo aparelho / solo+bot) | | | | |
| Aparelho / Android | | | | |
| Versão do app e `rulesetVersion` conferidos | | | | |
| Rótulo "Regras de teste" visto? | | | | |
| Rota (rastros / vila) | | | | |
| Fogueira escolhida (e razão dita) | | | | |
| Encontro: turnos, quem caiu | | | | |
| Kael: tentativas, turno de cada Caído/derrota | | | | |
| Venceu Kael? (tentativa) | | | | |
| Juízo no T1 (só rastros): percebido? reação | | | | |
| "Tentar de novo": usado? resultado | | | | |
| Ponte / Elo / Ressonância: usos e comentários | | | | |
| Confusão de interface (resumo) | | | | |
| Frases-gatilho | | | | |
| Questionário: médias (a)–(e) | | | | |
| Gravação (sim/não) / nome do arquivo | | | | |
| Relatório exportado (nome do arquivo) | | | | |
| Observações do condutor | | | | |

**Uso:** preencher logo após cada sessão. O autor lê (a)–(e) lado a lado por rota e por perfil de dupla, cruza com o relatório do app e aplica a seção 8.

## Itens confirmados pelo orquestrador (27/10/2026)

Conferidos no código e, quando indicado, no emulador (API 35, 414 dp):
- Caminho da opção, nome do interruptor e etiqueta: seção 3. O teste instrumentado `PlaytestRulesetTest` passou: interruptor desligado por padrão, alvo de toque ≥48 dp, etiqueta só com a opção ligada, solo e dupla.
- APK, `.sha256` e versão: seção 3.
- Exportação do relatório: seção 7. O relatório traz `rulesetVersion` = `5.0-T.3-cand4` (teste JVM do app).
- Botões de repetição e semente variada: seção 4 e GDD §10 (nota T de 27/10).
- A cena do Portão nos rastros mostra a Carga 3 vinda do catálogo (teste JVM do v4). **Não foi vista no emulador.**

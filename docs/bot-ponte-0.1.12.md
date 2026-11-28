# Bot e sinal de Ponte — APK 0.1.12

22 de outubro de 2026 · política `bridge-2` · regras `5.0-B.2` · conteúdo `0.1.0`

## Causa e correção

Na 0.1.11, qualquer sinal de Ponte substituía o movimento de fusão do bot por posicionar sua própria Ponte na borda e preservá-la. Não se verificava se o emissor tinha uma Ponte elegível para enviar. Ao mesmo tempo, o sinal proibia o bot de enviar. Com sinais dos dois lados, ambos podiam reservar cartas e nenhum enviar: na exploração inicial foram **zero envios e apenas 64 Centelhas de movimento de Rhen em 260 lutas**. A preparação consumia a oportunidade de fusão que alimenta o Supremo de Rhen.

O bot agora coordena com o estado público, sem ler o plano secreto:

1. Exige Ponte elegível de ambos: abaixo de Ouro, sem Inspirada/Em trânsito e parceiro de pé. Sinal sem par não reserva carta.
2. Um sinal já confirmado do humano propõe recepção pelo bot. Entre bots ainda negociando, prefere a borda já disponível; em situação simétrica, a Iniciativa define o emissor. Isso usa apenas `planConfirmed`, tipo/rank/posição/estados públicos, não os verbos ou alvos ocultos.
3. **Rhen mantém a fusão própria como prioridade.** Prefere uma fusão que conserve a borda receptora; se não houver, faz outra fusão útil e deixa de reservar uma borda que se tornou inviável. Só posiciona Ponte sem fusão quando não foi escolhida uma fusão útil e existe recepção viável.
4. **Ilsa conserva seu papel de suporte:** ao receber para Rhen ainda com U apagado e abaixo do limiar, prioriza manter/preparar a borda. Uma fusão que também preserve essa borda é preferida; quando Rhen já está carregado, Ilsa volta a priorizar suas próprias fusões para alcançá-lo. Calmaria continua sendo a passiva existente, sem ganho adicional.
5. O emissor pode enviar mesmo com sinal do parceiro, desde que não seja o receptor reservado e o parceiro tenha borda elegível. Envio motivado pelo sinal exige que pelo menos um herói possa aproveitar Centelha segundo a informação disponível. O teto já gasto oculto do parceiro não é presumido.
6. O bot só emite seu próprio sinal de Ponte quando **planejou enviar**, não por ter guardado uma carta para receber. U, evitar queda, controle e Elo continuam acima do envio nas prioridades. Não foram adicionados movimentos pagos.

A reserva vale para o plano desse turno e é reavaliada no seguinte. Uma intenção humana pode não se concretizar; isso não autoriza ler suas ações. O bot não promete a fusão quando o parceiro muda a borda ou faz outra jogada. A correção remove o bloqueio automático entre bots e a reserva sem fonte elegível, sem garantir Supremo em toda seed ou contra um sinal humano enganoso.

Não houve alteração em Vida/dano de Kael (640/320), teto/limiar de Centelhas, janela de U, regras da Ponte, efeitos ou RNG. As cartas mantêm IDs e donos. Não existe uma fórmula nova de dano no bot; a política continua consultando o motor/prévia.

## Método

Comparação pareada antes/depois com `AdventureEngine`, `BotPlanner` e `GameEngine`, percorrendo encontro, fogueira e Kael. Mão e medidores naturais; nenhum cenário com U pronto. Em cada política, duas rotas × duas fogueiras. A Vida do encontro passa para a fogueira conforme as regras.

- Exploração: seeds 1–64 e 20261019, **260 aventuras por política/versão**, 2.080 no comparativo final.
- Reserva: seeds **2001–2064**, não usadas para escolher a política, **256 por política/versão**, 2.048 no comparativo.
- `BOT`: nenhum sinal forçado.
- `BOT_PONTE`: ambos sinalizam antes de planejar; expõe a espera simétrica.
- `PING_ILSA`: só Ilsa sinaliza, com seu plano marcado confirmado; Rhen é o bot que responde. Ilsa usa entradas de bot como substituto do humano, sem revelar as ações ao outro.
- `PING_RHEN`: situação inversa, bot Ilsa respondendo a Rhen.
- A sinalização unilateral confirmada espelha o fluxo do solo. A política anterior não consultava esse indicador; o comparativo reservado foi executado com os mesmos indicadores em ambas as versões.

Cada CSV registra alcance/resultado, duração, primeira disponibilidade/uso de U, Ressonância, quedas, falhas, Centelhas de movimento/Ponte de Rhen, envios e fusões reais de Ponte. O teto de segurança é 40 turnos. Todas as aventuras alcançaram e venceram Kael; isso não valida dificuldade ou diversão humana. Seeds/rotas/preparos são comparações pareadas, não jogadores independentes.

## Resultados exploratórios

260 lutas por linha/versão. `U Rhen` conta lutas em que ficou pronto, mesmo quando não usado; turno é a mediana **condicional às que chegaram a U**, sem atribuir um turno fictício às restantes.

| Sinal | U Rhen antes → depois | Turno pronto antes → depois | Ressonância antes → depois | Mediana da luta antes → depois |
|---|---:|---:|---:|---:|
| Nenhum | 128 → 128 | 7 → 7 | 78 → 78 (30% → 30%) | 7 → 7 |
| Ambos | 8 → 230 | 9,5 → 7 | 0 → 178 (0% → 68,5%) | 9 → 7 |
| Só Ilsa, bot Rhen | 68 → 190 | 8 → 7 | 20 → 126 (7,7% → 48,5%) | 8 → 7 |
| Só Rhen, bot Ilsa | 248 → 238 | 6 → 6 | 144 → 186 (55,4% → 71,5%) | 7 → 7 |

## Validação reservada

256 lutas por linha/versão, seeds 2001–2064.

| Sinal | U Rhen antes → depois | Turno pronto antes → depois | Ressonância antes → depois | Mediana da luta antes → depois |
|---|---:|---:|---:|---:|
| Nenhum | 130 → 130 | 7 → 7 | 72 → 72 (28,1% → 28,1%) | 7 → 7 |
| Ambos | 10 → 204 (3,9% → 79,7%) | 9 → 6,5 | 2 → 134 (0,8% → 52,3%) | 9 → 7 |
| Só Ilsa, bot Rhen | 76 → 180 (29,7% → 70,3%) | 8 → 7 | 16 → 98 (6,3% → 38,3%) | 8 → 7 |
| Só Rhen, bot Ilsa | 246 → 228 (96,1% → 89,1%) | 6 → 6 | 154 → 170 (60,2% → 66,4%) | 7 → 7 |

Na reserva com ambos sinalizando, as Centelhas de movimento de Rhen passaram de **62 para 1.526**; as de fusão de Ponte, de **zero para 404**. Houve **458 envios, 426 com fusão**, contra zero antes. Isso confirma cooperação efetiva, além da recuperação das fusões próprias. As falhas de ação nesse grupo passaram de zero para duas; planos continuam sujeitos à interferência permitida do parceiro.

No sinal só de Ilsa, as Centelhas de movimento de Rhen foram de **202 para 1.582**, enquanto as de Ponte caíram de 698 para 268: ele deixa de depender quase só das entregas do parceiro. As falhas passaram de zero para 16. Sem sinal, **todas as linhas CSV permaneceram idênticas** antes/depois nas duas amostras, incluindo falhas.

**Limite observado:** no sinal só de Rhen, o número de lutas com U pronto de Rhen caiu 246 → 228 na reserva, embora a mediana condicional continue T6 e a Ressonância aumente. A melhoria não significa que cada seed ficou melhor em cada métrica. Não foi imposto um turno mínimo ou Supremo pronto para esconder isso. A faixa T anterior de 20–40% de Ressonância é ultrapassada em algumas estratégias; permanece hipótese de playtest, não teto a impor ao motor.

## Android e seed do relato

O teste Android usa o ViewModel/repositório de produção como Ilsa, vila, preparar Ponte e seed `20261019`, com ações de bot substituindo o humano. Ele confirma ou omite o sinal de Ponte, recria o ViewModel após cada resultado e verifica que recarregar/repetir a confirmação não duplica o turno nem muda o relatório.

- **Sem sinal:** Kael foi derrotado em seis turnos; nenhum U, sem Ressonância.
- **Com sinal confirmado de Ilsa:** vitória em sete turnos; Rhen pronto/usado em T7, Ilsa usada em T7, **Ressonância disparada**.
- Ambos os relatórios conservam 70 de Vida efetiva nos lobos e 640 em Kael, somando a parcela compartilhada da Ressonância quando presente.

É fluxo automático real do app no emulador, não reprodução dos comandos humanos truncados da sessão original e não teste manual de diversão. [JSON com sinal](../entregas/evidencias-0.1.12/android/bot-bridge-evidence/natural-ilsa-bridge-signal.json) · [Markdown](../entregas/evidencias-0.1.12/android/bot-bridge-evidence/natural-ilsa-bridge-signal.md) · [sem sinal](../entregas/evidencias-0.1.12/android/bot-bridge-evidence/natural-ilsa-no-signal.json).

## Compatibilidade e reprodução

O app é 0.1.12; regras e save permanecem B.2/schema 1. Não apagar saves B.2. Planos já confirmados continuam iguais; novos planos usam `bridge-2`. Novos turnos do herói automático registram `botPolicyVersion=bridge-2`; turnos humanos/dupla e dados antigos sem identificação ficam `null`. O cabeçalho de um relatório retomado pode continuar representando a versão de sua criação: para uma amostra limpa, iniciar nova aventura e observar a versão de política por turno no JSON. Saves B.1 continuam preservados e incompatíveis como na entrega anterior.

Após definir JDK/SDK conforme README:

```powershell
.\android\gradlew.bat -p android :core:kaelBalanceProbe -PprobeLabel=bridge-after -PprobeSeeds=64 -PprobeHp=640 '-PprobePolicies=BOT,BOT_PONTE,PING_ILSA,PING_RHEN' --offline --no-daemon --console=plain
.\android\gradlew.bat -p android :core:kaelBalanceProbe -PprobeLabel=bridge-holdout-after -PprobeSeeds=64 -PprobeSeedStart=2001 -PprobeHp=640 '-PprobePolicies=BOT,BOT_PONTE,PING_ILSA,PING_RHEN' --offline --no-daemon --console=plain
python scripts/summarize-kael-balance.py android/core/build/reports/kael-balance/bridge-holdout-after.csv holdout-summary.json
```

A versão anterior do planejador está preservada como [fonte histórica](../entregas/evidencias-0.1.12/balanceamento/BotPlanner-0.1.11.kt.txt). Para a comparação anterior, ela foi usada temporariamente no runner do core e restaurada em `finally`; nenhum APK histórico foi gerado. Não deixar a fonte histórica no lugar da corrigida. Os dois grupos finais estão nos [dados exploratórios antes](../entregas/evidencias-0.1.12/balanceamento/bridge-before.csv), [depois](../entregas/evidencias-0.1.12/balanceamento/bridge-after.csv), [reservados antes](../entregas/evidencias-0.1.12/balanceamento/bridge-holdout-before.csv), [depois](../entregas/evidencias-0.1.12/balanceamento/bridge-holdout-after.csv); resumos JSON estão na mesma pasta.

[Validação do APK e limites de aparelho](../entregas/VALIDACAO-APK-0.1.12.md).

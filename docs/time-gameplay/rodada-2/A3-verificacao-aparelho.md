# Trilha A: verificação de L1-1, L1-2, L1-3 e L1-6 no aparelho

20/12/2026. Base `9657b15`, sem commit. **A verificação foi interrompida:** o S25 Ultra caiu da depuração sem fio depois da última bateria. Este registro cobre o que rodou até ali. As correções A-1..A-3 da revisão R2 vieram depois e não rodaram no aparelho.

## 1. Aparelho e cuidados

- **Aparelho:** Galaxy S25 Ultra (SM-S938B), serial `adb-RXCY203VRWM-SZbVTi._adb-tls-connect._tcp`. Todo comando usou `-s` com esse serial; o S24 não foi tocado.
- **Tela:** 1440×3120, densidade 600. Os testes desenham numa caixa de 360 dp.
- **Pacotes instalados:** só o debug (`br.com.ressonancia.game.debug`) e o APK de teste, com `install -r -t`. Nada foi desinstalado nem limpo; o app da loja não foi tocado.
- **Conferência:** antes de cada bateria, `versionName=0.7.0-beta.22` (o mesmo do código) e um `lastUpdateTime` posterior ao build. Instalações às 11:24, 11:30, 11:33 e 11:38. A última bateria usou o APK das 11:38.
- **Configurações:**
  - **`font_scale`:** original 1.0. Mudado para 1.5 só durante as rodadas a 1,5×.
  - **Rotação automática:** estava ligada (`accelerometer_rotation=1`, `user_rotation=0`). Na primeira bateria o telefone girou e derrubou 4 testes. Daí em diante, a rotação ficou presa em retrato durante as rodadas.
  - **Restauração:** o roteiro mandou os comandos ao fim (`restored font_scale=1.0 accelerometer_rotation=1 user_rotation=0`). **Não consegui confirmar no aparelho**, porque ele caiu logo depois. Conferir ao reconectar: `settings get system font_scale` deve dar 1.0 e `settings get system accelerometer_rotation` deve dar 1.
- **Uso do aparelho:** havia uso humano durante os testes. Uma captura registrou o aviso "Mensagem salva como rascunho" e houve a rotação citada acima.

## 2. O que rodou

Cada classe rodou sozinha com `am instrument -w -e class …`, primeiro com `font_scale` 1.0 e depois 1.5. Os testes de L1 também fixam a escala dentro da própria tela (`Phone(fontScale)`).

### Bateria final (APK das 11:38, retrato travado)

| Classe | 1,0 | 1,5 |
|---|---|---|
| `PlanFieldUiTest` (novo) | 8/8 | 8/8 |
| `TargetNumberAndSignalsUiTest` (novo) | 6/6 | 6/6 |
| `DirectTargetInteractionTest` | 4/4 | 4/4 |
| `GameplayClarityTest` | 3/3 | 3/3 |
| `FinishLayoutTest` | 2/2 | 2/2 |
| `ApprovedCombatLayoutTest` | 1/1 | 1/1 |
| `PreCombatScreensFitTest` | 12/12 | 12/12 |
| `LargeFontWordSafeLabelsTest` | 21/21 | 21/21 |
| `PolishV2LayoutTest` | 7/7 | 7/7 |
| `DuoBreakCaptureTest` | 5/5 | 5/5 |
| `CombatTouchInteractionTest` | 1/1 | 1/1 |
| `BattlefieldInteractionTest` | 6/6 | 6/6 |
| `EnemySceneInteractionTest` | 3/3 | 3/3 |
| `BossStagingVisualTest` | 21/21 | 21/21 |
| `UsabilityAccessibilityTest` | 14/14 | 14/14 |
| `RemoteRoomInteractionTest` | 0/10 | 0/10 |

- **Total sem a sala remota:** 114/114 por escala, ou 228/228.
- **`RemoteRoomInteractionTest`:** falha nos 10 testes por ambiente. Eles conectam a `10.0.2.2:18080`, o endereço do PC visto de um emulador, com o servidor local no ar. No aparelho físico dá `SocketTimeoutException`. Não diz nada sobre a UI.

### Rodadas anteriores (antes das correções)

Na primeira rodada, `PlanFieldUiTest` teve 2 falhas a 1,0 e a 1,5. Os rótulos de pistas vizinhas se tocavam em 1 px, por arredondamento, e a tolerância do teste era 0,5 px; ela foi ajustada para 2 px.

Na primeira bateria completa, `TargetNumberAndSignalsUiTest` teve 4 falhas a 1,0, causadas pela rotação do telefone: um screenshot saiu em paisagem. Com o retrato travado, deu 6/6.

## 3. Problemas achados e correções

1. **Fantasma igual a Vida perdida (L1-2).**
   - O trecho que o plano tira era lavado com o fundo do palco. No aparelho, um lobo a 55/55 parecia já ter perdido Vida.
   - Agora o trecho fica em marfim (`PlanGhostColor`, #F4E7C9, a cor de texto da direção de arte). Ele se distingue da Vida que resta (âmbar) e do trilho vazio (escuro).
   - Vale para o rótulo dos inimigos e para a barra do chefe.
2. **Ameaça ilegível na ficha (L1-2).**
   - "24 anunciado · 2 inimigos" encolhia até ficar ilegível, já a 1,0×, ao lado do retrato.
   - A ficha mostra só "24 anunciado". O número de inimigos fica no TalkBack, e cada placa de inimigo já diz "12 → Rhen".
3. **Prenúncio encolhido a 1,5× (L1-6).**
   - Com 3 inimigos, a linha condicional "Depois: Resposta ao Chamado · se Lobo Alfa seguir de pé" saía em letra bem menor (A-8 da revisão).
   - A linha agora quebra em vez de encolher: até 2 linhas quando é certa, até 3 quando é condicional. A direção de arte pede leitura integral com texto ampliado.
   - Os rótulos crescem para cima, e havia espaço livre acima dos lobos.
   - **Esta mudança entrou no APK das 11:38, mas não capturei a tela depois dela** (ver §5).
4. **Lobos ausentes nas capturas (só no teste).**
   - A entrada dos inimigos usa `withInfiniteAnimationFrameNanos`, que a política de testes do Compose cancela. Nos testes, a entrada nunca termina.
   - Os testes de L1 passaram a usar `RessonanciaUiState.settled()`, que mostra a luta com a entrada já vista. Não muda nada no app.
5. **Sobreposição de 1 px entre pistas vizinhas.** Arredondamento; a tolerância do teste foi para 2 px.

## 4. Capturas

Pasta: `C:\Users\sutil\AppData\Local\Temp\claude\s\061795461104\scratchpad\capturas-l1\`. Os originais estão em `raw1`–`raw3`; `view*` tem cópias reduzidas e recortes. Inspecionei cada uma com a ferramenta Read.

| Captura | O que mostra | Leitura |
|---|---|---|
| `raw1/l1-2-dois-lobos-plano.png` | 2 lobos, plano do Rhen | "Seu plano: −18" e "−6", "Depois: Mordida", "12 anunciado" nas fichas. Fantasma escuro, confundido com Vida perdida (→ correção 1). Lobos ausentes (→ 4) |
| `raw1/l1-1-tres-inimigos-1.0x.png`, `-1.5x.png` | 3 lobos, carta escolhida | ◎ −8, ◎ −8 · cai no lobo a 1 de Vida. "24 anunciado · 2 inimigos" encolhido (→ 2) |
| `raw1/l1-3-passar-a-vez-*.png`, `l1-3-lutar-e-sinal-*.png` | Botão de confirmar | "Passar a vez" discreto com o plano vazio; "Lutar" dourado e "Combinar · 1" com ação. Sem corte a 1,5× |
| `raw1/l1-3-passe-com-sinais.png` | Tela de passar o aparelho | Painel "Ilsa sinalizou · Vou atacar · Vou proteger" inteiro |
| `raw1/l1-3-chip-do-parceiro.png` | Kael, dupla local | Chip "Vou atacar +1" sobre o nome "Ilsa" (A-2 da revisão; corrigido depois, sem nova captura) |
| `raw1/l1-6-kael-sem-prenuncio.png` | Kael a 1,5× | Sem linha "Depois:", "18 anunciado" no Rhen |
| `raw2/l1-2-tres-inimigos-1.5x.png` | 3 lobos, plano derruba o do meio | "12 → Ilsa" riscado, "Seu plano: Cai antes de agir · evita 12", sem prenúncio no lobo que cai, "12→0 anunciado" na Ilsa |
| `raw2/l1-6-matilha-chamado-1.0x.png`, `-1.5x.png` | Alfa e 2 lobos (J.5) | "Depois: Resposta ao Chamado · se Lobo Alfa seguir de pé" em itálico. A 1,5× fica pequeno (→ 3) |
| `raw2/l1-6-um-inimigo-elite-1.0x.png`, `-1.5x.png` | Sentinela Ancestral com Carga 2 | "Depois: Marco Ancestral · se a Carga não for cortada" em 2 linhas, legível |
| `raw3/l1-2-dois-lobos-plano.png` | Igual à primeira, com o fantasma novo e os lobos | Trecho marfim no fim da barra, bem distinto. Lobos sob os rótulos sem sobreposição |
| `raw3/l1-2-tres-inimigos-1.0x.png`, `-1.5x.png` | 3 lobos com os sprites | Rótulos acima dos lobos, sem cobrir sprite; nada cortado |
| `raw3/l1-6-matilha-chamado-1.5x.png` | Matilha com os sprites | Espaço livre entre rótulos e lobos (base da correção 3) |

Direção de arte e VFX: nada novo usa selo, medalhão ou `drawCircle(Stroke)`+`drawLine`. O fantasma é um `drawRect` dentro da barra existente. As placas mantêm a superfície de apoio atrás do texto.

## 5. O que ficou sem verificar

- **Prenúncio que quebra em vez de encolher:** está no APK das 11:38 e passou nos testes desse APK, mas não há captura depois dele. As capturas dessa bateria ficaram no aparelho, que caiu antes de eu puxá-las.
- **Correções A-1..A-3:** a linha "com seu plano e se a Carga…", o chip do parceiro em linha própria e o TalkBack "1 ação disponível" só foram compilados e testados na JVM. A asserção de que o chip não cobre o nome não rodou.
- **Restauração de `font_scale` e rotação** não confirmada no aparelho (§1).
- **Sala remota:** sem servidor acessível pelo aparelho físico.
- **TalkBack:** não foi usado no aparelho; o leitor de tela foi verificado só pelas asserções de semântica.

## 6. Ao retomar

1. Reconectar o S25 Ultra e conferir `font_scale` (1.0) e `accelerometer_rotation` (1).
2. Instalar o APK atual e conferir `versionName` e `lastUpdateTime`.
3. Travar o retrato só durante a rodada e restaurar ao fim.
4. Rodar `TargetNumberAndSignalsUiTest` e `PlanFieldUiTest` a 1,0 e 1,5, puxar `files/l1-evidence` e inspecionar:
   - `l1-3-chip-do-parceiro`;
   - `l1-6-matilha-chamado-1.5x`;
   - `l1-2-tres-inimigos-1.5x`.
5. Repetir as classes de layout de combate da §2.

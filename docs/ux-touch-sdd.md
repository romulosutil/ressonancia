# Revisão 0.1.3 — decisões na mão e cenas narradas

21 de outubro de 2026. Esta seção prevalece sobre os registros históricos abaixo.

O movimento é decidido no leque: arrastar diretamente para a posição, ou selecionar carta/Mover/M e tocar num ponto de encaixe. M inicia a escolha física, sem diálogo de posições. O encaixe mostra custo e possíveis fusões fornecidas pelo motor; escolher espaço pago com múltiplos alvos inicia seleção no campo. A revisão da carta também devolve a escolha da posição à mão, sem lista textual de âncoras. Enquanto a posição estiver pendente, Lutar fica desativado; cancelar/voltar não envia comando.

A mão principal é `GameEngine.preview(...).simulatedHandAfterPlan`. Movimentos, fusões e recolhimento de cartas jogadas são visíveis imediatamente, identificados como plano. O estado confirmado, RNG, Vida inimiga e donos não mudam. Desfazer na faixa recompõe a mão. A geometria de âncoras é congelada no início do arrasto para que o espaço animado não mude o destino sob o dedo.

A apresentação recupera a identidade/arte de um movimento sem `abilityId` a partir do ID físico. Guarda pode preceder seu marcador PLAY: a ilustração vem do marcador confirmado correspondente, sem tomar emprestada a última carta de outro herói. Artes maiores, sombra somente no rodapé e retenção breve após impacto. Postura tem seu próprio passo visual. Cartas não jogadas do parceiro continuam ocultas; as jogadas ficam públicas.

Cenas preparadas agora usam uma imagem com deslocamento suave, fala curta e legenda por frase. Os intervalos são medidos nos arquivos gerados localmente; o relógio vem do player. Escolhas ficam disponíveis sem esperar o áudio. Só a consequência da escolha aberta é mostrada; relato completo em Ler. Rota, preparação, votação, liderança e consequências continuam as do GDD. Voz não confirma comandos. Fontes e integração em [áudio](audio-combate.md).

Evidências e pendências em [validação 0.1.3](../entregas/VALIDACAO-APK-0.1.3.md).

---

# Revisão de gesto, ritmo e áudio — APK 0.1.2

21 de outubro de 2026. Esta revisão prevalece sobre as descrições históricas abaixo quando tratar da interação e reprodução atuais.

- Fluxo principal: carta → alvo → **Lutar**, por toque ou arrasto direto para cima. M/1/2/3 permanecem acima da mão, medidos nos próprios espaços visuais, sem substituição por outra faixa durante o gesto.
- A faixa de seleção tem altura fixa; seleção/cancelamento não relocaliza a mão. A área de entrada é um contêiner sem rotação, com `localToRoot` para seguir o ponteiro absoluto. Só a arte recebe rotação/mola. Soltura fora ou cancelada retorna visualmente sem comando; soltura aceita recolhe a cópia para o espaço de ação.
- Arrasto na mão usa o M grátis legal por padrão. Sem M, conserva a alternativa paga; opções completas continuam permitindo escolha explícita. Soltar num espaço pago prioriza jogar a carta; alvos distintos continuam exigindo escolha, sem inventar alvo. O inimigo inteiro, incluindo rótulo, aceita o destino.
- Leitura detalhada, comandos completos e revisão ficam sob pedido; prévia de mão movida fica na revisão, identificada como simulação própria. A mão pública do parceiro abre num diálogo para não comprimir a arena.
- A reprodução seleciona os passos visuais relevantes a partir da lista completa. Mantém índices originais no save/histórico e usa os estados projetados que já incorporam os eventos pulados. Compra, descarte, declaração da ação e outros registros administrativos deixam de ser pausas de leitura.
- Voo acelera sempre em direção ao alvo; chegada, atualização de Vida/Guarda, reação e som compartilham 56% do passo. Hit-stop breve, trilhas e estilhaços reforçam o contato. Pausa, passo, histórico, 1x/2x, pulo e movimento reduzido são preservados. Nenhuma mudança de regra, dano ou RNG.
- Temas de aventura/batalha e efeitos originais locais: [origem e integração](audio-combate.md). Evidências e pendências em [validação 0.1.2](../entregas/VALIDACAO-APK-0.1.2.md).

---

# Revisão de interface e toque — contrato executável

Fonte: GDD 5.0 e `INICIO_DESENVOLVIMENTO_ANDROID.md`. O pedido do autor torna o arrasto obrigatório. Este documento descreve o APK local; números e resultados vêm do catálogo e do motor.

## Revisão de combate visual 0.1.1

A resolução principal agora ocupa o próprio campo de batalha em `BattlePlaybackScreen` e `BattlefieldStage`. Kael, Eco-Lobo e Sentinela usam sprites transparentes; Kael tem um novo cenário vazio. A mão, os alvos e os indicadores são componentes Compose reais. A janela antiga permanece para consultar histórico, sem dirigir a reprodução principal.

Tocar numa carta abre seleção compacta, eleva a carta e habilita a escolha direta de alvo no campo. “Opções” mantém a leitura completa e as alternativas por toque para movimento, descarte e promoção. O leque, o arrasto, a lista acessível e os comandos validados pelo motor continuam disponíveis. Miniaturas mostram M e ações 1–3; tocar numa ação preenchida desfaz essa escolha. Uma prévia separada mostra a mão após o plano quando há movimento, com aviso de que o parceiro pode alterar o resultado.

O resultado carrega um snapshot inicial opcional e cada passo referencia seu evento confirmado. `CombatPresentation` projeta esses dados sem executar regras ou sorteios. Ataque preserva a arte/rank da carta, viaja até o alvo e produz reação, efeito, números separados de Vida/Guarda e atualização no impacto. Fusões exibem as pilhas de entrada e o rank resultante após convergir. A Ponte preserva membros, donos e Em trânsito; Elo liga Ilsa à carta promovida. Cartas ainda na mão do parceiro usam verso com tipo/rank públicos, inclusive durante compras e fusões. Cartas efetivamente jogadas podem aparecer no golpe.

O estado lógico final continua salvo antes da reprodução. O índice permanece persistido; ao reabrir, o passo visual pode recomeçar, sem repetir seus efeitos. Pulo mostra diretamente o estado final confirmado. Resultados antigos sem snapshot inicial mostram o resultado final e permitem consultar o histórico, sem inventar animação intermediária. Pausa, passo, 1x/2x e movimento reduzido permanecem disponíveis.

Os recursos e prompts estão em [assets do combate visual](assets-combate-visual.md). Compilação, suíte JVM, testes de interface compilados e pendências de aparelho ficam no [registro 0.1.1](../entregas/VALIDACAO-APK-0.1.1.md). As seções seguintes registram o contrato e a revisão anterior; em apresentação da resolução e seleção compacta, esta revisão prevalece.

## Estado comprovado antes da revisão

- `CombatScreen.kt` guarda a carta inspecionada por índice e o leque usa `clickable` e elevação animada, sem `pointerInput`; a carta não acompanha o dedo.
- `AdventureSceneScreen` mostra narrativa e todas as consequências com botões de confirmação ao mesmo tempo.
- `TurnResolutionSequencerDialog` abre sinergia, linha do tempo, IDs e causa/efeito por padrão; `ActiveStepStageCard` é textual.
- `RessonanciaViewModel` valida comandos de plano no `GameEngine` e salva o rascunho. O resultado e o passo de reprodução são persistidos antes/ao longo da animação. `GameEngine` concentra validação, prévia, ações, efeitos e transição, mas permanece a fachada pública.

## Jornadas e visibilidade

1. Cena: título, contexto curto, opções compactas e selo “Aventura de teste com cenas preparadas” aparecem. Tocar uma opção mostra sua narrativa e consequência mecânica completas. Confirmar só fica disponível para a opção aberta; em dupla o voto anterior continua oculto.
2. Planejamento: cenário, inimigos/intenção, Vida/Guarda/Centelhas, mão, M/1/2/3, U e confirmação ficam à vista. Ajuda, regras completas, prévia, detalhes do parceiro, revisão e histórico abrem por pedido. Tocar carta abre detalhe; arrastar cria apenas intenção de UI.
3. Drop: destino candidato recebe validade e custo das opções do core. Se verbo, alvo ou custo forem ambíguos, abrir escolha curta. Só uma confirmação chama o ViewModel; o estado persistido redesenha mão e plano. Soltar fora, cancelar, voltar ou perder o destino restaura a posição sem comando.
4. Resolução: mostrar o evento confirmado atual, deslocamento visual da carta e feedback de dano/Guarda/cura/controle. Linha do tempo, IDs, sinergia, causa/efeito e log bruto abrem por pedido. Pausa, 1x/2x, passo, pular, movimento reduzido e passo salvo continuam disponíveis.
5. Retomada: cena e plano reabrem do save; gesto transitório desaparece. Resultado salvo é apenas reproduzido, sem `resolveTurn` adicional. Passagem do aparelho continua ocultando plano/voto confirmado.

## Destinos de gesto

| Origem → destino | Comando do motor | Custo | Visual | Inválido |
|---|---|---|---|---|
| Carta → lacuna/início da mão (inclui Borda) | `FREE_MOVE` ou `PAID_MOVE`, `MoveTarget` legal | M grátis ou 1 slot pago | pilha segue dedo, lacuna e possível fusão destacadas | retorna sem alterar plano/RNG |
| Carta → outra carta compatível | mesmo movimento, âncora física legal | M ou 1 ação | prévia de fusão/rank; após commit mão redesenha | sem fusão legal: oferecer só posição legal |
| Ponte → parceiro | `BRIDGE` | 1 ação | trajeto à mão pública do parceiro | opção ilegal retorna |
| Carta → M/1/2/3 | movimento ou ação legal para slot escolhido | M ou ação | slot preenchido e carta marcada | cheio/incompatível retorna |
| Carta → inimigo/aliado/parceiro | `PLAY_CARD` com `ActionTarget` legal | 1 ação | alvo destacado; prévia do motor | alvo ilegal retorna |
| Carta → fora/cancelamento | nenhum | zero | anima retorno | plano, RNG e IDs intactos |

Para origem e âncora, usar `primaryPhysicalId`/`members`, nunca índice persistido. `PlanAssistanceRules.evaluateCardOptions` fornece opções de movimento, alvo e custo; a confirmação ainda passa por `GameEngine.validatePlannedAction` no ViewModel. Não criar fórmula de dano na UI.

## Máquina do gesto

`Repouso → Toque pendente → Arrasto iniciado → Sobre destino válido/inválido → Drop → escolha curta se ambíguo → comando → retorno/estado atualizado`. `Toque pendente → soltar` abre detalhe. `Arrasto → cancelamento/interrupção/fora` retorna. Limiar de toque evita confundir rolagem com arrasto. Enquanto arrasta, uma cópia elevada da pilha acompanha continuamente a posição do dedo sobre o leque. O modo de lista e todos os comandos por toque permanecem funcionais.

## Invariantes

- Motor Kotlin/JVM puro e fachada `GameEngine`; catálogo central; mesmo cálculo de dano na prévia, bot e execução; prévia sem consumir RNG real.
- IDs físicos, membros e donos preservados na Ponte/fusão; determinismo e ordem dos eventos tipados; efeito confirmado uma vez, inclusive após reabrir.
- Em dupla local, passagem bloqueia interação e plano/voto confirmado do parceiro não aparece. O gesto não modifica `CombatState` diretamente.
- Ajuda e detalhes fecham por botão e Voltar, rolam com fonte ampliada e preservam plano.

## Matriz de verificação

| Requisito | Teste/observação | Responsável |
|---|---|---|
| IDs, custo, RNG, prévia, eventos, retomada | `ContractRulesTest.kt` e `GameEngineCharacterizationTest.kt` (JVM executados) | `core` |
| Passagem, confirmação única, save e reprodução | `PersistenceAndContinuityTest.kt` (JVM executado) | `RessonanciaViewModel.kt` |
| Cena com consequência antes do commit | `AdventureSceneDisclosureTest.kt` (compilado; execução em aparelho pendente) | `HomeAndAdventureScreens.kt` |
| Tap, drag, drop válido/inválido, cancelar, M grátis/pago, fusão, Ponte, slots e alvos | `CombatTouchDragTest.kt` (JVM executado), `CombatTouchInteractionTest.kt` (compilado); gesto real e matriz completa pendentes em aparelho | `CombatScreen.kt`, `CombatHandComponents.kt`, `CombatTouchDrag.kt` |
| Texto progressivo, ajuda, 320/360/414 dp, fonte ampliada, leitor de tela | inspeção de código; roteiro em aparelho pendente | telas Compose |
| Movimento confirmado, ordem visual e donos sem reaplicar efeito | `GameEngineCharacterizationTest.kt` e `ContractRulesTest.kt` (JVM executados); reprodução visual em aparelho pendente | `TurnPlaybackAndAssistanceRules.kt`, `CombatPlaybackAndHelpComponents.kt` |

Aceite em aparelho: jogar cena → planejar por toque e arrasto → confirmar → assistir/pausar/retomar resolução → continuar partida em solo e dupla; repetir em 320, 360 e 414 dp e fonte ampliada. Registrar separadamente build, JVM, UI instrumentada, instalação e partida manual; ausência de dispositivo não conta como teste tátil.

Na implementação, a ordem dos eventos de domínio permanece a mesma. A linha do tempo de apresentação reposiciona eventos causadores antes das fusões, promoções e descarte consequentes. `CardMotion` registra IDs, zonas, posições lógicas e donos; pilhas mistas são exibidas em rotas separadas por dono. Sem metadado físico confirmado, o palco não inventa movimento. O resultado salvo é reproduzido sem nova resolução. A validação executada e o que depende de aparelho constam em `entregas/VALIDACAO-APK-0.1.md`.

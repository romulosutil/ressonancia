# UX, Interação Tátil, Acessibilidade e Guia de Textos

> **Resumo para o Stitch Loop:** Toda alteração de interface deve preservar a mão de 6 cartas em leque sobreposto, funcionar tanto por toque quanto por arrasto, caber de `320 dp` a `414+ dp` com `font_scale = 1.5×`, respeitar `reducedMotion` e seguir rigorosamente o vocabulário `pt-BR` do jogo.

---

## 1. Contrato Tátil e Fluxo de Combate (`docs/ux-touch-sdd.md`)

- **Mão em leque de 6 posições sobrepostas:** composição aprovada e obrigatória. **Nunca** reconstruir grade de 2 linhas nem reduzir para 4 cartas. A 1ª posição à esquerda destaca a borda da Ponte; o slot `U` (Supremo) fica fora da mão.
- **Toque + Arrasto equivalentes:**
  - Fluxo principal por toque: tocar na carta abre seleção/detalhe → escolher verbo/alvo no campo → **Confirmar ações / Lutar**.
  - Arrasto direto (`CombatTouchDrag.kt`): área de captura em contêiner sem rotação com `localToRoot`; apenas a arte anima/inclina; geometria das âncoras congela no início do arrasto; soltar fora ou cancelar devolve sem enviar comando.
  - Movimento `M` (Mover grátis) e ações `1/2/3` ficam em faixa de altura fixa acima da mão (seleção nunca empurra a mão para cima ou para baixo).
- **Prévia viva sem mutar estado:** a mão visível durante o planejamento reflete `GameEngine.preview(...).simulatedHandAfterPlan`, sinalizada como simulação própria (*"A jogada do parceiro ainda pode mudar esta prévia."*).
- **Fluxo pós-turno sem flash (`BattlePlaybackScreen.kt` + `CombatScreen.kt`):**
  - Turnos comuns em `CombatPhase.PLANNING` avançam automaticamente ao fim do replay (`autoAdvanceNormalTurns = true`) usando `combatPlaybackTransition` (crossfade suave sem tela vazia intermediária).
  - Pausas manuais permanecem apenas em **Vitória** (`BattleVictoryCrest` + `"Vitória · Continuar"`), **Derrota** (`"Ver resultado"`) e **Descarte por excesso** (`AWAITING_EXCESS_DISCARD`).
  - Controles de replay (`Pausar`, `Passo`, `1x/2x`, `Pular animação`) sempre acessíveis.
- **Sigilo cooperativo na UI:**
  - **Dupla local:** tela **"Passe o aparelho"** bloqueia a visualização antes de exibir a mão da próxima pessoa; nunca reabre plano ou voto já confirmado.
  - **Mão do parceiro:** mostra apenas ordem, tipo, rank, estados públicos necessários (`Inspirada`, `Em trânsito`) e pedido público de promoção — nunca arte, nome ou números de cartas não jogadas.

---

## 2. Matriz de Responsividade e Acessibilidade

Qualquer tela nova ou refatorada deve passar nestas condições sem truncar palavras nem sobrepor alvos:

| Critério | Requisito obrigatório |
|---|---|
| Larguras lógicas | `320 dp` (compacta), `360×640 dp` (padrão de corte/teste) e `414×736 dp`, além de telas altas (`1440×3120 px` no S25 Ultra). |
| Escala de fonte (`font_scale`) | **`1.0×` e `1.5×`** sem partir palavras no meio (`WordSafeText.kt`) nem cortar linhas essenciais (ex.: 2ª linha da legenda em `battle-caption-surface`, linha Bronze em `PostFightLoanScreen`). |
| Altura mínima de palco | Em `360×640 dp` com `font_scale = 1.5×`, Kael deve manter `>= 165 dp` (caixa) e `>= 158 dp` (pintura) — trava **P36** em `BossStagingVisualTest`. |
| Alvos de toque | Buscar `>= 48.dp` para botões e alvos interativos (especialmente na mão sobreposta e botões do palco). |
| Navegação alternativa | Suporte a leitura por lista acessível da mão e navegação *Ler carta anterior / Ler próxima carta*. |
| Redundância visual | Nenhuma informação de regra/estado depende apenas de cor (usar ícones pintados, estrelas/gemas de rank e rótulos escritos). |
| Movimento reduzido (`reducedMotionEnabled`) | Desliga tremor de palco, flash de 2 quadros, partículas contínuas, salto frontal e animações longas de travessia/abertura/flip, trocando para transições diretas ou cartões estáticos. |

---

## 3. Guia de Textos e Vocabulário Oficial (`guia_de_textos_do_jogo.md`)

### Vocabulário obrigatório para o jogador

| Termo técnico / inglês | Usar na UI (`pt-BR`) | Observação |
|---|---|---|
| HP | **Vida** | Sempre com inicial maiúscula nos indicadores |
| PA | **Ações** | Contador de ações restantes (`3 ações restantes`) |
| Grid / Slots da mão | **Mão** | Posição e adjacência explicadas de forma direta |
| Tier I / II / III | **Bronze, Prata, Ouro** (+ estrelas) | Sem sugerir raridade de gacha/comercial |
| Buff / Debuff | **Efeito positivo / Efeito negativo** | Linguagem acessível |
| Ultimate | **Supremo** | Alimentado por **Centelhas** |
| Termos próprios mantidos | **Guarda, Chamuscar, Centelhas, Ponte, Exílio, Provocar, Congelar, Estilhaçar, Inspirada, Em trânsito** | Explicados no detalhe sob demanda |
| Referência ao aliado | **"parceiro"** (neutro) | Obrigatório no `5.0-J.4` |

### O que EVITAR nos textos de interface
- **Jargões de engenharia fora do relatório/ajuda técnica:** evitar *"ID físico"*, *"slot"*, *"determinístico"*, *"ruleset"* e *"log"* nas telas de gameplay.
- **Promessas enganosas:**
  - Não chamar cenas preparadas de geração de IA (exibir *"Aventura de teste com cenas preparadas"* onde aplicável).
  - Separar explicitamente **"Valores base"** (texto da carta) de **"Dano previsto"** (prévia calculada do plano).
  - Distinguir **"Escolher para este turno"** (reserva ação) de **"Confirmar ações"** (encerra o planejamento).
  - Na Economia/Empréstimo, mostrar claramente *"Emprestada até o fim desta jornada"* / *"Emprestada nesta versão"* sem esconder status de compra.
- **Concisão:** textos de cena, Provas e tela de Bênçãos devem ser curtos e escaneáveis; telas de recompensa recentes (Feedback 03) eliminam caixas redundantes (*"O que muda"* repetido) e tiras de mapa desnecessárias.

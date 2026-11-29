# Palco de combate em camadas

28/11/2026 · Ressonância 0.7.0-beta.14 · build 62

## Apresentação

- O horizonte tem desfoque no Android 12 ou mais novo. Nos Androids anteriores, uma vinheta escurece o plano distante. As construções têm parallax e o piso mantém a perspectiva na linha de apoio.
- Rhen e Ilsa entram na arena com recortes das fichas `ref_rhen_3q_final.jpg` e `ref_ilsa_3q_final.jpg` do acervo `assets-staging/herois/`. Os WebPs transparentes conservam as pinturas originais. As figuras respiram a partir da base, e as sombras acompanham o recuo.
- Vida e intenção ocupam a faixa superior. A faixa de turno fica abaixo da ação. Cartas em execução, fusão e promoção usam a coluna lateral. Impactos, partículas e números têm limites próprios dentro da arena. Em telas baixas com fonte ampliada, os controles do replay ocupam uma linha. Os retratos continuam disponíveis quando a altura só comporta figuras menores.
- O fogo usa um núcleo turbulento com AGSL a partir da API 33 e camadas aditivas no Canvas quando o shader está indisponível. O gelo tem facetas, sombras, névoa baixa e estilhaços em rotação. O corte ganha pontas afiladas, faíscas e luz no instante do impacto.
- Os eventos e valores confirmados do motor alimentam a apresentação do replay, inclusive dano em Vida e Guarda, ordem das ações, dono das cartas, fusões, promoções e ocultação da mão da dupla.

## Diagnóstico antes da edição

| Achado | Arquivos Kotlin |
|---|---|
| Ordem de desenho e espaço compartilhado entre carta, impacto e HUD | `CombatScreen.kt`, `BattlePlaybackScreen.kt`, `BattlefieldStage.kt`, `BattleSceneBackdrop.kt`, `BattleEffects.kt` |
| Cenário movido como uma peça e efeitos de profundidade com pouca separação | `ArenaAtmosphere.kt`, `ArenaGround.kt`, `ArenaParticles.kt`, `CombatDepth.kt`, `VolteriaVisuals.kt`, `VolteriaArena.kt` |
| Efeitos com geometria uniforme e flash sobre a pintura | `ArenaElementalEffects.kt`, `BattleImpactVisuals.kt`, `EnemySceneVisuals.kt`, `EnemySceneMotion.kt`, `EnemyImmersion.kt`, `EnemyStaging.kt`, `TechniqueCutInPresentation.kt`, `CombatReadyGlow.kt`, `PerkTriggerPresentation.kt` |
| Símbolos de intenção, estado, aviso ou reprodução gravados como texto | `BattlefieldStage.kt`, `EnemySceneVisuals.kt`, `EnemyStaging.kt`, `CombatScreen.kt`, `CombatPlaybackAndHelpComponents.kt`, `CombatDecisionDialogs.kt`, `CombatHandComponents.kt`, `CombatTouchDrag.kt`, `VolteriaCombatTexts.kt`, `JourneyScreens.kt`, `NarratedAdventureScreen.kt`, `JourneyNarration.kt` |

## APK e instalação

[APK debug assinado](../../.tooling/palco-combate/ressonancia-0.7.0-beta.14-debug.apk)

```powershell
adb -s SERIAL install -r .\.tooling\palco-combate\ressonancia-0.7.0-beta.14-debug.apk
```

Instale pelo arquivo no Android ou pelo ADB. Abra o app debug, inicie uma partida Solo e confirme as ações para ver a carta lateral e os efeitos no replay.

## Validação

- APK com assinatura Android Debug v2 verificada. SHA-256 `9f54dc7146a7f917b4a68313a5924a443b3b16b38bc7d7d612ab323f335d5be7`. [Assinatura](palco-combate/apksigner.txt) · [Soma de verificação](palco-combate/apk-sha256.txt).
- JVM com 387 testes no app, 694 no motor (7 ignorados) e 51 no servidor. Gradle reaproveitou os resultados do motor e do servidor. Os 18 arquivos de digest foram conferidos por SHA-256. O lint concluiu com 0 erros e 9 avisos.
- Emulador API 36 a 360 × 640 dp com 28 testes instrumentados. A bateria abrangeu técnicas, fonte a 150% com movimento reduzido, fusão, promoção, mão oculta do parceiro, alvos e cancelamento de arraste. [Instalação](palco-combate/emulator/instalacao.txt) · [Replay](palco-combate/emulator/01-replay.txt) · [Arena](palco-combate/emulator/02-arena.txt) · [Alvos e chefe](palco-combate/emulator/03-alvos-chefe.txt).
- Galaxy S25 Ultra API 37 com 3 testes instrumentados de arraste, replay e compilação do shader. [Instalação](palco-combate/galaxy/instalacao.txt) · [Arraste](palco-combate/galaxy/01-arraste.txt) · [AGSL](palco-combate/galaxy/02-agsl.txt) · [Replay](palco-combate/galaxy/03-replay.txt).
- O teste de fallback desenhou fogo e gelo em um Canvas de software. A validação em Android API 26–32 e a medição de 60 fps em aparelho intermediário seguem em P37. [Guia de AGSL do Android](https://developer.android.com/develop/ui/views/graphics/agsl/using-agsl) · [Guia de desenho do Compose](https://developer.android.com/develop/ui/compose/graphics/draw/modifiers).
- Floorplan atualizado com 431 de 431 arquivos descritos. Os testes executaram turnos de referência, planejamento e reprodução. Uma jornada completa fica para o playtest.

## Capturas

- Arena de planejamento. [Eco-Lobos, Rhen e Ilsa no Galaxy](palco-combate/galaxy/wolves-idle.png).
- Replay. [Brasa](palco-combate/emulator/01b-impacto-brasa.png) · [Geada](palco-combate/emulator/03b-impacto-cristal.png) · [Fusão](palco-combate/emulator/04-fusao-prata.png) · [Promoção com fonte a 150% e movimento reduzido](palco-combate/emulator/05-elo-ouro-reduzido.png).

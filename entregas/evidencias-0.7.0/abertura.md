# Abertura animada de Ressonância

27/11/2026 · Android · APK de desenvolvimento

A tela inicial reenquadra a ilustração da Taverna do Elo para dar destaque a Rhen, Ilsa e ao fogo da espada. Os dois losangos se unem, o título surge em dourado e a energia do Elo se espalha entre os heróis em uma onda de luz e brasas. A abertura se acomoda em 2,8 segundos. O menu fica disponível desde o primeiro quadro.

O movimento roda uma vez por sessão e segue a preferência de movimento reduzido do jogo e a configuração de animações do Android. O fundo do carregamento do sistema acompanha a cor da abertura. Continuar aventura, Nova jornada, Voltéria quando liberada, Diário, Coleção e loja e Mais seguem disponíveis conforme o perfil. O Guia de como jogar identifica as cenas preparadas.

## Botões do jogo · build 58

Em 27/11/2026, o menu inicial voltou a usar os botões do design system, com suas molduras, tipografia e tamanhos originais. A arte ocupa o espaço restante e o título, o Elo e as brasas seguem a sequência de abertura.

- APK debug `0.7.0-beta.10` (build `58`) e APK de testes compilados, com assinatura v2 verificada e instalação em emulador API 36.
- Os 387 testes de JVM do app passaram. O Gradle reaproveitou 694 aprovações do motor (7 ignorados) e 51 do servidor. O lint debug terminou com 0 erros.
- Os 8 testes focados no emulador passaram. Incluem o toque durante a animação, o menu a 360×640 dp com e sem save, fonte a 150% com movimento reduzido em 320 dp e os perfis com e sem Voltéria. A conferência em aparelho físico está pendente.
- O menu com as molduras originais foi conferido em uma captura do build 58 instalado. Nas regravações do emulador, houve um ANR e pausas que impediram uma captura fluida da sequência completa.

## Validação da abertura · build 57

- APK debug `0.7.0-beta.9` (build `57`) e APK de testes compilados. Assinatura v2 verificada com `apksigner`. Instalação no emulador Android API 36.
- A suíte do app executou 387 casos na JVM. Passaram 385. `BossStageTest.headroomCoversTheRaisedSwordAndTheStrike` e `EnemySceneMotionTest.theWolfApproachesFromCoverAndTouchesTheFloorBeforeSettling` falharam no código de combate presente no mesmo build. O Gradle reaproveitou os resultados de 694 testes aprovados do motor (7 ignorados) e 51 do servidor. Lint debug com 0 erros.
- Os 27 testes instrumentados passaram no emulador. Cobrem toque em Nova jornada com a animação em andamento, ações prontas em 360×640 dp e uso do menu em 320 dp com fonte a 150%, movimento reduzido, save e Voltéria liberada. A verificação em aparelho físico está pendente.
- O emulador registrou um ANR de foco durante uma tentativa de gravação a frio. O registro refere-se a `FocusEvent(hasFocus=true)` após cinco segundos de espera. Na conferência seguinte, o menu foi capturado no APK instalado e o toque em Nova jornada abriu a tela de modo e escolha de herói.
- [Vídeo da abertura no build 57](abertura/intro-completa.mp4).

## Instalação manual

Com a depuração USB habilitada e o aparelho selecionado, execute na raiz do projeto. O APK tem assinatura de debug e pode atualizar uma instalação de debug com a mesma assinatura.

```powershell
adb install -r .tooling/home-intro/ressonancia-abertura-debug-58.apk
```

[APK debug build 58](../../.tooling/home-intro/ressonancia-abertura-debug-58.apk) · [Captura com os botões do jogo](abertura/inicio-botoes-originais.png)

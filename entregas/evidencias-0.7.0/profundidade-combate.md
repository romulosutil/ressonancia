# Profundidade e alvos no combate

27/11/2026 · Ressonância 0.7.0-beta.13 · build 61

- **Inimigos:** a mira fica no plano dos pés. A sombra de contato permanece junto das patas, e a sombra difusa se projeta na direção oposta à luz do cenário. O efeito reage à altura do salto.
- **Heróis:** o destaque acompanha o retrato. Um arco indica que o herói pode receber a jogada. O aviso de ameaça fica junto do retrato e da indicação textual.
- **Cartas:** o leque ganha uma base escura com a borda frontal iluminada. O encaixe aparece na base durante o movimento. As miniaturas na fila repousam em espaços sombreados. Cartas em fusão e promoção ganham elevação no replay.
- **Efeitos:** o contato da ação continua legível no alvo. O fogo e o gelo se assentam perto dos pés e a luz colore o piso.

## APK e instalação

[APK debug assinado da beta.13](../../.tooling/arena-depth/ressonancia-0.7.0-beta.13-debug.apk)

```powershell
adb -s SERIAL install -r .\.tooling\arena-depth\ressonancia-0.7.0-beta.13-debug.apk
```

Assinatura Android Debug v2 verificada. SHA-256 `27e5bf2164ba9cba1bc76745ea1890fc5b1e27c11d727e31003a7e0fbb45d0d3`. [Assinatura](profundidade-combate/apksigner.txt) · [Soma de verificação](profundidade-combate/apk-sha256.txt).

## Validação

App 387 testes aprovados. Motor 694 testes aprovados (7 ignorados) e servidor 51 aprovados, com resultados reaproveitados. Os 18 arquivos de digest foram conferidos por SHA-256. [Somas dos goldens](evolucao-visual/goldens-sha256.txt).

- Lint Android com zero erros e nove avisos.
- Emulador API 36 com 17 testes instrumentados aprovados, incluindo alvos válidos, fila de ações e replay com movimento normal e reduzido. [Instalação](profundidade-combate/emulador/instalacao.txt) · [Testes](profundidade-combate/emulador/instrumentacao.txt).
- Galaxy S25 Ultra API 37 com um teste instrumentado de arraste aprovado. O teste confere a seleção de alvo e a estabilidade do estado de combate durante o gesto. [Instalação](profundidade-combate/galaxy/instalacao.txt) · [Teste](profundidade-combate/galaxy/instrumentacao.txt).

## Capturas

- Alvos e sombras. [Mira no piso](profundidade-combate/emulador/alvo-no-piso.png) · [Postura em Rhen](profundidade-combate/emulador/alvo-rhen.png) · [Retrato de Ilsa selecionável](profundidade-combate/emulador/alvo-parceiro.png).
- Cartas. [Encaixes da fila](profundidade-combate/emulador/two-actions.png) · [Arraste no Galaxy](profundidade-combate/galaxy/wolves-drag.png).
- Efeitos. [Fogo de Rhen](profundidade-combate/emulador/01b-impacto-brasa.png) · [Gelo de Ilsa](profundidade-combate/emulador/03b-impacto-cristal.png) · [Fusão Prata](profundidade-combate/emulador/04-fusao-prata.png) · [Elo Ouro](profundidade-combate/emulador/05-elo-ouro.png).

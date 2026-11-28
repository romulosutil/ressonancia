# Ressonância 0.7.0-beta.7 · Leitura e movimento no celular

27 de novembro de 2026 · build 55

## O que mudou

- **Combate.** A faixa da carta orienta o próximo toque. A fila de jogadas usa miniaturas numeradas e o Supremo informa sua disponibilidade junto ao botão. A carta aberta prioriza efeito, alvo e ação. História, glossário e cálculo ficam em **Detalhes da carta**. Inimigos iguais têm números consistentes na arena e na seleção, também para o leitor de tela.
- **Jornada.** As opções ilustradas aparecem primeiro. **Ler cena** abre a história completa e a opção selecionada mostra a descrição e a consequência antes da confirmação. A carga inicial do chefe continua visível com a história recolhida.
- **Reprodução.** As cartas convergem no instante da fusão e revelam o nível resultante. Brasa, gelo e Guarda têm formas próprias no ponto de impacto. O replay conserva a opção de pular e a apresentação estática de movimento reduzido.

## Referências e aplicação

| Referência | O que aproveitar no Ressonância |
| --- | --- |
| [The Adventures of Sinbad](https://br.pinterest.com/pin/666321707413373517/) · [Aetheric Quest](https://dribbble.com/shots/27431833-Aetheric-Quest-Fantasy-Game-Setting-Mobile-UI) | A cena ilustrada e a ação principal dão contexto. Na Jornada, a arte, o nome das opções e a confirmação ganham espaço. O jogador abre a narração completa quando quiser e confere a consequência antes de decidir. |
| [Arcana Weaves](https://mike_chromik.artstation.com/projects/Z0aWk0) · [Valgrind](https://rephael2801.artstation.com/projects/BklrrA) | Custos, alvos e próximos passos merecem leitura rápida. As explicações de regras ficam disponíveis na carta, na revisão e na ajuda. |
| [Projectiles Realtime VFX](https://br.pinterest.com/pin/270497521362832541/) · [Slash Game VFX](https://sinihaapanen.artstation.com/projects/KKazx) | A forma do efeito ajuda a distinguir a ação mesmo com cores próximas. O ponto do impacto indica quem recebeu o golpe. A fusão precisa mostrar a convergência antes de revelar o resultado. |

As duas buscas do Pinterest foram consultadas. A busca do Dribbble pediu verificação humana e o projeto vinculado foi localizado no índice público.

## Validação

| Verificação | Resultado |
| --- | --- |
| Motor (`:core:test`) | 694 aprovados e 7 ignorados. Inclui a comparação com os registros determinísticos de referência. |
| Servidor (`:server:test`) | 51 aprovados. |
| App (`:app:testDebugUnitTest`) | 386 aprovados. Inclui o instante do contato na fusão e o movimento reduzido. |
| Lint (`:app:lintDebug`) | 0 erros e 7 avisos. |
| APK | 54.857.101 bytes, assinatura Android Debug v2 conferida com `apksigner`. |
| Emulador API 36 | Build 55 instalado e aberto, com SHA-256 do APK instalado igual ao entregue. A rodada final passou em 17 testes, incluindo Jornada, toques e alvos numerados, fase de fusão, pausa e salto no replay, fonte 1,5 e movimento reduzido. |

Na primeira rodada ampla em 360 × 640 dp, 29 testes foram aprovados antes de o Android do emulador interromper a instrumentação. As verificações em emulador usam fixtures e roteiros automatizados. A primeira partida com pessoas em Android físico está registrada em P35 no [Roadmap](../../docs/ROADMAP.md).

Capturas do emulador com o build 55. [Combate em dupla](refino-mobile-beta7/combate-dupla.png) · [Carta aberta com os dois Eco-Lobos numerados](refino-mobile-beta7/carta-aberta.png) · [Ataque de Rhen](refino-mobile-beta7/ataque-rhen.png) · [Ataque de Ilsa](refino-mobile-beta7/ataque-ilsa.png) · [Fusão Prata com movimento reduzido](refino-mobile-beta7/fusao-prata-reduzido.png)

### Galaxy S25 Ultra

O debug 55 foi instalado por cima do 54 no Galaxy S25 Ultra (SM-S938B, Android 17/API 37). O hash do APK instalado coincide com o arquivo entregue. A primeira luta da Jornada de Solvarra, **Matilha na vila**, foi exercitada diretamente na interface pelo agente via ADB. O teste usou o baralho inicial, Rhen solo com o bot de Ilsa, regras `5.0-J.4`, semente `2904428056381918396`, fonte 1,0 e replay a 1× com movimento reduzido desligado.

- **Leitura.** Foi possível chegar à luta sem rolar desde o início. Antes da decisão, a Jornada mostrou os dois encontros possíveis. No combate, a arena e a carta aberta usaram os mesmos números para os dois Eco-Lobos. O comando **Mover** indicou quais encaixes fundiam, e a fila confirmou o alvo dos dois ataques. Na revisão de um turno cheio, foi preciso rolar para alcançar **Confirmar ações**.
- **Primeiro turno.** Duas Muralhas Rubras Bronze se aproximaram e formaram uma carta Prata. Ilsa a promoveu a Ouro, e os efeitos seguintes mostraram o golpe de Rhen e a Agulha de Cristal no Eco-Lobo 1. O turno foi salvo e os inimigos ficaram com 14 e 78 de Vida. A gravação cobre oito segundos do começo da reprodução. [Vídeo da fusão e dos ataques](refino-mobile-beta7/s25-ultra/replay-fusao-e-ataques-galaxy.mp4)
- **Fluidez.** Entre o início do planejamento e a primeira reprodução, o Android registrou 20.298 quadros, dos quais 65 com jank (0,32%), p50 de 11 ms e p95 de 17 ms. A medição inclui as pausas para escolher cartas e a gravação de tela. [Coleta de quadros](refino-mobile-beta7/s25-ultra/gfxinfo-ate-primeiro-replay.txt)

Na retomada, o jogo voltou à etapa 17 da reprodução do primeiro turno e chegou à etapa 47. O segundo turno começou com os lobos a 14 e 78 de Vida, conforme o resultado já salvo. No segundo turno, Rhen preparou outra fusão de Muralha Rubra e a dupla derrotou o Eco-Lobo 1. No terceiro, a reprodução mostrou uma fusão Ouro, a Ponte de Ilsa e o Golpe de Forja que derrotou o Eco-Lobo 2. O replay chegou a **12 de 12 etapas** e a tela de resultado confirmou **vitória em três turnos**, com Rhen a 74/80 e Ilsa a 48/60 de Vida. [Golpe final e vitória](refino-mobile-beta7/s25-ultra/golpe-final-e-vitoria-galaxy.mp4) · [Tela de vitória](refino-mobile-beta7/s25-ultra/11-vitoria-galaxy.png)

| Janela de `gfxinfo` na retomada | Quadros | Jank | p50 | p95 | p99 |
| --- | ---: | ---: | ---: | ---: | ---: |
| [Replay do turno 2](refino-mobile-beta7/s25-ultra/gfxinfo-replay-turno2.txt) | 1.457 | 19 (1,30%) | 12 ms | 22 ms | 61 ms |
| [Replay do turno 3, com gravação](refino-mobile-beta7/s25-ultra/gfxinfo-replay-turno3.txt) | 576 | 12 (2,08%) | 10 ms | 22 ms | 69 ms |

O Android contou os quadros desde antes da confirmação até a primeira verificação do replay concluído. O trecho final mostra a fusão, o ataque e o aviso de vitória. Os percentis mais altos indicam atrasos pontuais apesar da cadência da maior parte dos quadros. Na preparação final, a prévia já mostrava que as duas primeiras ações derrotariam o lobo. A terceira carta ficou sem alvo. Foi preciso fechar sua seleção para habilitar **Lutar** com as duas jogadas prontas.

O save de vitória ficou arquivado no perfil de teste. O save debug original foi restaurado e conferido por SHA-256 arquivo a arquivo. O build 55 segue instalado no Galaxy.

[Escolha da vila](refino-mobile-beta7/s25-ultra/02-escolha-proteger-a-vila.png) · [Carta e alvos numerados](refino-mobile-beta7/s25-ultra/05-carta-e-alvos.png) · [A fila do turno](refino-mobile-beta7/s25-ultra/06-fila-do-turno.png) · [Fusão ao vivo](refino-mobile-beta7/s25-ultra/09-fusao-prata.png)

## Instalação do debug

Use um Android 8.0 ou superior. Transfira o APK para o celular, abra-o e permita a instalação para o aplicativo que abriu o arquivo se o Android pedir. A versão debug usa o pacote `br.com.ressonancia.game.debug`, que pode coexistir com a versão da Play Store. Para atualizar uma instalação debug com a mesma assinatura, instale por cima. O Android preserva o save nessa atualização.

Com o Android autorizado no ADB por USB ou depuração sem fio, use o serial listado para instalar o APK a partir da raiz do projeto.

```powershell
adb devices
adb -s SERIAL install -r .tooling/mobile-beta7/ressonancia-0.7.0-beta.7-debug.apk
```

[APK debug assinado](../../.tooling/mobile-beta7/ressonancia-0.7.0-beta.7-debug.apk) · [SHA-256](../../.tooling/mobile-beta7/ressonancia-0.7.0-beta.7-debug.apk.sha256)

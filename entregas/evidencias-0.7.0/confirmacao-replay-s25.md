# Ressonância 0.7.0-beta.8 · Confirmação e reprodução

27 de novembro de 2026 · build 56

**Editar** e **Confirmar ações** ficam no rodapé da revisão. O plano pode ter movimento, três ações, avisos e detalhes de cálculo. A reprodução prepara e reaproveita as imagens das cartas do turno e atualiza a animação na arena sem repintar os controles a cada quadro. Na fusão, a escala das cartas muda durante a aproximação sem recalcular o tamanho delas no painel.

## Primeira luta completa no Galaxy S25 Ultra

O APK debug 56 foi instalado por cima do 55 no Galaxy S25 Ultra (SM-S938B, Android 17/API 37). O SHA-256 do APK instalado coincidiu com o do arquivo entregue. O agente abriu **Nova jornada**, escolheu **Proteger a vila**, manteve o baralho inicial e venceu a **Matilha na vila** em três turnos, usando só toques na interface do aparelho. Rhen jogou com o bot de Ilsa, regras `5.0-J.4`, semente `4039054080357549474`, fonte 1,0 e movimento a 1×.

| Turno | Ações e resultado |
| --- | --- |
| 1 | Fusão de Golpe de Forja em Prata, Clamor para Ilsa, ataque ao Eco-Lobo 1 e Muralha Rubra. O replay chegou à etapa 42 e deixou os lobos com 4 e 84 de Vida. [Fusão](confirmacao-replay-s25/turno-1-fusao-prata.png) |
| 2 | Revisão com movimento grátis e três ações. Os dois botões apareceram ao abrir o plano. O replay chegou a 42/42, o Eco-Lobo 1 caiu e o Eco-Lobo 2 ficou com 48 de Vida. [Confirmação](confirmacao-replay-s25/turno-2-confirmar-acoes.png) |
| 3 | **Confirmar ações** ficou à vista novamente. Rhen usou Ponte Flamejante Ouro e Golpe de Forja Prata contra o Eco-Lobo 2. O replay chegou a 17/17, os dois lobos ficaram a 0 e a tela de vitória confirmou três turnos. Rhen terminou com 68/80 e Ilsa com 52/60. [Confirmação](confirmacao-replay-s25/turno-3-confirmar-acoes.png) · [Vitória](confirmacao-replay-s25/vitoria-galaxy-s25-ultra.png) |

A primeira confirmação foi pelo atalho **Lutar**. A revisão foi aberta e confirmada nos turnos 2 e 3. O perfil de teste foi arquivado no aparelho e os arquivos do perfil debug anterior foram restaurados e conferidos por SHA-256.

## Investigação das travadas

O trecho de referência foi o mesmo replay salvo de 12 etapas, do golpe final do build 55, executado uma vez em cada build no mesmo aparelho, a 1×. A medição começou antes do toque para continuar da taverna e inclui a entrada no replay, com trace do Android ativo e sem gravação de tela. Os dois builds chegaram ao fim.

| Medida no mesmo trecho | Build 55 | Build 56 |
| --- | ---: | ---: |
| Quadros fora do prazo do Android | 47/372 (12,63%) | 17/432 (3,94%) |
| Tempo de quadro p50 / p95 / p99 | 19 / 57 / 105 ms | 14 / 29 / 93 ms |
| Tempo para atualizar a tela no Compose, p95 | 15,2 ms | 4,6 ms |
| Decodificações `ImageDecoder` na thread da interface | 19 | 10 |

No build 55, decodificações de imagem chegaram a 29 ms na thread da interface, inclusive em transições do replay. A sincronização de cada arquivo de save levou menos de 1 ms nessa rodada. No 56, o número de decodificações caiu, e ainda houve decodificações na interface próximas de 31 ms e quadros isolados fora do prazo. Os resultados acima correspondem à amostra coletada com trace. [Build 55](confirmacao-replay-s25/gfxinfo-antes-55.txt) · [Build 56](confirmacao-replay-s25/gfxinfo-depois-56.txt)

Na jornada nova, a janela entre a confirmação e o fim do turno 2 teve p95 de 19 ms e 23 de 1.412 quadros fora do prazo (1,63%). No turno 3, p95 de 18 ms e 9 de 698 (1,29%). [Turno 2](confirmacao-replay-s25/gfxinfo-partida-turno-2.txt) · [Turno 3](confirmacao-replay-s25/gfxinfo-partida-turno-3.txt)

## Verificação de compilação

| Verificação | Resultado do build 56 |
| --- | --- |
| Motor | 694 aprovados, 7 ignorados. Resultado reutilizado pelo Gradle. |
| Servidor | 51 aprovados. Resultado reutilizado pelo Gradle. |
| App, testes locais | 386 aprovados |
| Lint | 0 erros e 7 avisos |
| APK | 53.378.829 bytes, assinatura Android Debug v2 verificada |

A suíte instrumentada compilou nesta rodada. O emulador separado ficou indisponível durante a primeira tentativa. Na sessão seguinte, a conferência do APK por SHA-256 confirmou o build 56 no Galaxy, e o teste do plano longo passou com fonte 1,5. [Validação de fonte ampliada e análise dos picos](picos-replay-fonte-ampliada-s25.md).

## Instalação manual

Baixe o APK em um Android 8.0 ou superior, abra o arquivo e permita a instalação para o aplicativo que o abriu se o Android pedir. O pacote debug `br.com.ressonancia.game.debug` pode coexistir com a versão da Play Store. O Android atualiza um debug anterior com a mesma assinatura e preserva seus dados.

```powershell
adb devices
adb -s SERIAL install -r .tooling/beta8-s25/ressonancia-0.7.0-beta.8-debug.apk
```

[APK debug assinado](../../.tooling/beta8-s25/ressonancia-0.7.0-beta.8-debug.apk) · [SHA-256](../../.tooling/beta8-s25/ressonancia-0.7.0-beta.8-debug.apk.sha256)

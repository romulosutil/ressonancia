# Validação do APK 0.1.1 com combate visual

21 de outubro de 2026 · Fonte de regras GDD 5.0 · `rulesetVersion 5.0-B.1` · `contentVersion 0.1.0`

## Artefato entregue

| Item | Resultado verificado |
|---|---|
| APK compilado | `android/app/build/outputs/apk/debug/app-debug.apk` |
| APK entregue | `entregas/ressonancia-0.1.1-debug.apk`, cópia idêntica pelo SHA-256 |
| Tamanho | 30,510,069 bytes |
| SHA-256 | `39f4c6eae3def6fcf40cb28d08e8f7117c019fe1e941af10a55e66eaf70d96d0` |
| Aplicativo | `br.com.ressonancia.prototype`, `versionName 0.1.1`, `versionCode 2` |
| Android | `minSdk 26`, `targetSdk 35`, `compileSdk 35` |
| Assinatura | `apksigner verify --print-certs` passou; `C=US, O=Android, CN=Android Debug` |
| Certificado SHA-256 | `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda` |
| Comparação com APK 0.1 | Mesmo certificado, pacote preservado e versionCode maior; atualização em aparelho não executada |

O APK 0.1 anterior foi preservado. Não houve publicação em loja. Os recursos necessários ao novo combate estão empacotados localmente; não há dependência de IA, navegador, servidor ou geração de imagens em tempo de execução.

## Implementação entregue

`BattlefieldStage` é compartilhado entre planejamento e reprodução. Kael, Eco-Lobo e Sentinela são sprites transparentes independentes dos cenários; Kael usa um novo cenário sem personagem. Corpos e retratos dos heróis recebem áreas de alvo reais. Cartas selecionadas podem ser apontadas diretamente aos alvos por toque, mantendo arrasto e opções completas.

M e ações 1–3 mostram miniaturas, alvos e possibilidade de desfazer. Movimentos planejados têm uma área de mão projetada identificada como prévia própria, sujeita a alterações do parceiro. O leque de seis posições, Supremo separado, três ações, custos, Iniciativa e regras de fusão não foram substituídos.

A reprodução principal usa o campo em tela cheia. Cartas exibem arte e rank; as pilhas convergem na fusão e o ataque avança até o alvo confirmado. A reação, o efeito visual, o som e a barra acompanham o impacto; os números diferenciam dano em Vida e Guarda. Compras/descartes são mais rápidos que ataques e fusões. Há pausa, avanço/recuo, 1x/2x, pulo, histórico e movimento reduzido. Elo liga Ilsa à carta promovida, e Ponte conserva a transferência e Em trânsito. Cartas ainda na mão do parceiro mostram verso com tipo/rank, preservando a informação permitida.

O novo cenário **Fusão e impacto · Comece aqui** prepara mãos de seis cartas com pares separados, usando apenas as 12 cartas físicas originais por herói e Centelhas zero. É identificado como referência e separado da campanha e das métricas naturais. A abertura comunica a proposta em uma frase curta.

## Regras e continuidade

Os parâmetros do catálogo e as fórmulas de dano não foram alterados. O motor acrescenta somente dados opcionais de apresentação ao resultado: snapshot inicial e referência tipada do evento em cada passo. `CombatPresentation` copia valores confirmados e projeta mãos, ranks, Guarda e Vida; não executa comandos, sorteios ou cálculo de dano.

O resultado final continua salvo antes da animação. A retomada conserva o resultado e o índice do passo; um passo visual pode recomeçar sem repetir seu efeito. Pular usa diretamente o estado final autoritativo. O marcador de celebração da Ressonância não aplica o dano uma segunda vez. IDs físicos, donos e membros de pilhas mistas são preservados.

O schema do save permanece 1; campos opcionais mantêm resultados antigos legíveis. Sem snapshot inicial, o resultado antigo mostra o estado final e oferece o histórico, sem inventar passos visuais. Novos relatórios de sessão usam a versão gerada pelo build. Sessões já existentes conservam metadados de origem; iniciar sessão nova evita misturar testes entre versões.

## Verificações executadas

Ambiente: Windows, JDK 21.0.12.1+1 local, Gradle 8.11.1 e Android SDK 35 locais. Build final sem cache, offline, com 65 tarefas executadas em **1m31s**, encerrado em **BUILD SUCCESSFUL**:

```powershell
.\android\gradlew.bat -p android :core:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --rerun-tasks --offline --no-daemon --console=plain
```

As variáveis de ambiente estão no README. O log local da execução final está em `.tooling/build-combat-visual-final.log`.

| Camada | Resultado executado | Limite da evidência |
|---|---|---|
| Motor JVM | **34 testes, zero falhas/erros** | Contratos e caracterização existentes de regras, determinismo, prévia, Ponte, eventos e aventura |
| Aplicativo JVM | **26 testes, zero falhas/erros** | 11 de persistência/continuidade, 5 de arrasto e 10 de projeção visual |
| Novos casos de projeção | **10 aprovados** | Momento da mudança de Vida/Guarda, identidade/rank na fusão e no ataque, Ponte/donos/Em trânsito, Ressonância sem dano duplicado, dano em herói, área, serialização, legado, conservação das cartas no cenário e parada após vitória; inclui visibilidade das cartas do parceiro |
| Testes Compose instrumentados | **4 testes compilados; não executados** | Cena, drop inválido, toque carta→inimigo sem aplicar dano e ocultação da mão do parceiro no campo |
| Lint Android | **0 erros, 4 avisos** | Análise estática, sem comprovação de layout ou desempenho em aparelho |
| APK e assinatura | **Montagem, assinatura, manifesto e hash conferidos** | Não equivale a instalação |
| Recursos gráficos | **4 PNGs incluídos e inspecionados; transparência conferida nos sprites** | A composição final no Android ainda depende de dispositivo |
| Dispositivos | **ADB iniciou e `adb devices -l` retornou lista vazia** | Nenhum aparelho/emulador conectado para instalação ou teste de interface |
| Instalação e partida humana | **Não executadas** | Não se afirma que o APK foi instalado, aberto ou jogado em Android |

Os quatro avisos de lint se referem à orientação em retrato, uso da sobrecarga de posição do leque e ausência de ícone de aplicativo. O build também registrou avisos sobre versão XML do SDK, empacotamento de `libandroidx.graphics.path.so` e condições redundantes de nulidade após o desvio para a nova reprodução. Nenhum impediu a compilação ou permaneceu como erro de lint.

## Validação ainda necessária em Android

Instalar/atualizar e experimentar o cenário rápido; depois jogar solo com Rhen e Ilsa e dupla local, ambas as rotas e Kael. Observar o ritmo, a leitura da intenção, a precisão dos alvos, cancelamento de gesto, prévia de fusão, suporte e falhas. Testar pausa/pulo e encerrar/reabrir durante planejamento, passagem do aparelho e reprodução.

Conferir 320/360/414 dp, texto ampliado, lista acessível, leitor de tela e movimento reduzido. Medir fluidez e memória em aparelho, principalmente com dois inimigos e efeitos sobrepostos. A matriz tátil e a composição visual não foram validadas por compilação ou testes JVM.

Os sprites têm animação por transformação 2D e efeitos em Compose; não incluem animação esquelética nem poses desenhadas quadro a quadro. Postura, Investida e Prisão ainda usam artes provisórias. O tratamento visual e os tempos são hipóteses T para playtest, sem alegação de balanceamento ou diversão já validados.

## Arquivos relacionados

- [Instalação e teste rápido](LEIA-ME-INSTALACAO.md)
- [Recursos finais e prompts de geração](../docs/assets-combate-visual.md)
- [Contrato atualizado de interface](../docs/ux-touch-sdd.md)
- [Relatório de game design que orientou a revisão](../analises/06-combate-visual-e-clareza.md)
- [Registro histórico do APK 0.1](VALIDACAO-APK-0.1.md)

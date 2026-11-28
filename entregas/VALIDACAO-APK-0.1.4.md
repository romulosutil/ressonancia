# Validação do APK 0.1.4 — cartas do Coop e linguagem de dupla

21 de outubro de 2026 · GDD 5.0 · `rulesetVersion 5.0-B.1` · `contentVersion 0.1.0`

## Artefato

| Item | Resultado conferido |
|---|---|
| Build | `android/app/build/outputs/apk/debug/app-debug.apk` |
| Entrega | `entregas/ressonancia-0.1.4-debug.apk`, hash idêntico ao build |
| Tamanho | 34.028.883 bytes |
| SHA-256 | `8b9c18385f710101bcf7025216e929c7476de3edb96d3fa2c5b1d2e3f9b13df4` |
| Pacote | `br.com.ressonancia.prototype` |
| Versão | `versionName 0.1.4`, `versionCode 5` |
| Android | mínimo 8.0/API 26; target/compile 35 |
| Assinatura | `apksigner verify --print-certs` passou |
| Certificado SHA-256 | `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda` |
| Atualização | Mesmo pacote/certificado de 0.1.3 e code superior; instalação não executada |

APK, checksum e versões anteriores preservados. Não houve publicação, cobrança, chamada de IA nem download de assets. Nenhuma chave nova foi criada ou incluída no app.

## Correções de apresentação

**Movimento sem salto.** A origem das cartas deixou de depender de retângulos de cartas removidas ou fundidas. A apresentação usa a faixa da mão e a ordem física de cada evento, antes/depois. M e movimento pago percorrem origem e destino. A projeção continua somente de leitura, sobre o resultado já confirmado.

**Veja quem agiu.** A carta jogada é ampliada para 112 × 164 dp e se firma na arena enquanto o efeito viaja ao alvo. O rosto permanece visível durante o impacto, com identificação do herói e “Com você” para o parceiro. Som e mudança de Vida/Guarda continuam ligados ao marco de impacto. Em movimento reduzido, a face permanece parada e conserva tempo de leitura. Pausa, 1x/2x, histórico e pular continuam disponíveis.

**Apoio tem rosto.** Elo Bronze antes podia desaparecer da sequência principal porque não causava dano nem promoção. Elo agora tem apresentação própria em todos os ranks. A Guarda de Reescrever Destino aplicada a Rhen antes podia tomar a última carta de Rhen como origem; agora corresponde à carta de Ilsa que confirmou o efeito. Véu Ouro apresenta a mesma pilha jogada nos dois destinatários. Suas cópias/IDs não são recriadas.

**Mão protegida.** Mover, fundir, comprar ou promover uma carta ainda não jogada do parceiro mantém verso e informação pública. A face se revela quando a técnica é usada. A promoção mostra a transformação sem revelar o nome/arte da carta alvo para quem não é seu controlador. Passagem do aparelho e planos confirmados continuam protegidos.

## Textos e coordenação

“Combinar” substitui Pings no fluxo principal. Sinais como “Vou proteger”, “Vou tentar congelar” e “Vamos de Ponte?” convidam à coordenação sem garantir um resultado. Sinais e pedido de Elo vêm antes dos status na faixa resumida e reaparecem no painel da dupla. O sinal de cura informa que não há cartas de cura nesta aventura.

Escolha de modo/herói, alvos, Elo, revisão, ajuda, derrota e resultado receberam frases curtas e vocabulário de dupla. Custos, duração e consequências continuam acessíveis. A cena anuncia “O que muda” antes de confirmar. A ajuda usa “Supremos em dupla” e “Proteção e controle”, com a duração da Resistência vinda do catálogo. Informações de investigação permanecem no relatório/ferramentas de teste.

Os seletores do treino ganharam rolagem horizontal para evitar comprimir o seletor de herói em telas estreitas. Diálogos longos mantêm rolagem; o painel do parceiro reserva largura para o botão Fechar. Essas são mudanças implementadas e compiladas, ainda sem evidência visual em Android.

## Regras e continuidade

Nenhum arquivo do módulo `:core` foi alterado nesta revisão. Motor/UI continuam separados: sem fórmula nova de dano, alteração de bot, balanço, RNG ou confirmação. IDs/donos da Ponte são preservados. O resultado continua salvo antes de animar; reabrir a reprodução não chama a resolução de novo. O schema do save permanece 1 e o índice salvo continua sendo o índice original dos eventos.

## Verificações executadas

Windows, JDK 21.0.12.1+1, Gradle 8.11.1 e SDK 35 locais. Comando final, com as variáveis do README:

```powershell
.\android\gradlew.bat -p android :core:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --offline --no-daemon --console=plain
```

Primeira rodada integrada passou em 52 s, 65 tarefas, 15 executadas (`.tooling/build-0.1.4-final.log`). A rodada depois dos ajustes de legibilidade encontrou uma importação ausente de `horizontalScroll`; foi corrigida. A rodada de entrega passou em **1 min, 65 tarefas, 16 executadas e 49 atualizadas**, incluindo recompilação do app, testes JVM do app, compilação Compose, lint e APK (`.tooling/build-0.1.4-delivery-verified.log`). As primeiras tentativas dos agentes não chegaram à compilação por restrição de comunicação local do Gradle no sandbox; a execução autorizada fora dele concluiu sem downloads.

| Verificação | Executado | Limite |
|---|---|---|
| Motor JVM | 34 testes aprovados, zero falhas/erros/ignorados | Regras existentes; tarefa atualizada na rodada final |
| App JVM | 45 testes aprovados, zero falhas/erros/ignorados | Persistência, projeção, associação das cartas, gestos e geometria |
| Regressões novas | 6 testes JVM: 2 de posição/ritmo, 4 de apoio/revelação | Testam dados e geometria; não percepção humana |
| Instrumentação Compose | 10 testes compilados, **não executados** | Inclui 2 novos de carta jogada do parceiro visível, restante oculto e movimento reduzido |
| Lint Android | 0 erros, 3 avisos conhecidos | Orientação fixa (2) e ícone ausente |
| Assinatura e manifesto | Conferidos com apksigner/aapt | Não equivale a instalar |
| Cópia de entrega | SHA-256 igual ao build | Não equivale a partida |
| Android conectado | `adb devices -l`: lista vazia | Consulta concluída fora do sandbox |
| Instalação, atualização, toque, audição e partida | **Não executados** | Nenhum aparelho/emulador disponível |

Os testes lógicos preservam cenários de retomada e confirmação única. O teste de divulgação da consequência foi atualizado para a nova frase sem alterar o caminho de confirmação. Metadados desta entrega: `.tooling/release-0.1.4-metadata.json`.

## Próximo playtest em Android

Instalar/atualizar sem apagar o save. Em Treinar combos, jogar como Rhen e observar Prisão/Véu/Elo de Ilsa; jogar como Ilsa e observar ataques/Postura de Rhen. Conferir movimento, Ponte com fusão, promoção, dois Supremos, pausa, pular, 1x/2x e movimento reduzido. Testar a identificação do ator em ambos os modos e retomar após fechar durante a animação, sem repetir efeitos.

Conferir 320/360/414 dp, texto ampliado, sinais e pedido de Elo com muitos status, seletores do treino, leitura de cartas e acesso aos botões. Perguntar aos jogadores quem ajudou em cada jogada e observar se combinam Ponte/Elo sem explicação externa. Fluidez, compreensão e diversão continuam hipóteses para esse playtest, sem alegação de aprovação humana nesta entrega.

As artes provisórias continuam: Postura e Investida reutilizam Rhen; Prisão reutiliza Ilsa. Esta revisão exibe e associa melhor as imagens disponíveis; não criou ilustrações novas. Áudio e falas são os assets locais da versão anterior.

O relatório fica em **Opções e relatório de teste** → exportar/compartilhar. Ele continua local até o usuário escolher exportar.

## Arquivos

- [APK 0.1.4](ressonancia-0.1.4-debug.apk) e [checksum](ressonancia-0.1.4-debug.apk.sha256)
- [Instalação e teste rápido](LEIA-ME-INSTALACAO.md)
- [Guia de textos](../guia_de_textos_do_jogo.md)
- [Validação anterior](VALIDACAO-APK-0.1.3.md)

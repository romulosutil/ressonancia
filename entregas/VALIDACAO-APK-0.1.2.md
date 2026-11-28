# Validação do APK 0.1.2 — gesto, ritmo e áudio

21 de outubro de 2026 · GDD 5.0 · `rulesetVersion 5.0-B.1` · `contentVersion 0.1.0`

## Artefato

| Item | Resultado verificado |
|---|---|
| APK compilado | `android/app/build/outputs/apk/debug/app-debug.apk` |
| APK entregue | `entregas/ressonancia-0.1.2-debug.apk`; cópia idêntica ao compilado |
| Tamanho | 31,723,546 bytes |
| SHA-256 | `a45696e4d4c63da7f52d7854e97aacdd3b6de35e8f271fcdc5e13705cbb31bb0` |
| Aplicativo | `br.com.ressonancia.prototype`, `versionName 0.1.2`, `versionCode 3` |
| Android | `minSdk 26`, `targetSdk 35`, `compileSdk 35` |
| Assinatura | `apksigner verify --print-certs` aprovado, Android Debug |
| Certificado SHA-256 | `b32160efe5f269b650fba61aaefe35d49a6a71ed8bc0273f9fd811ad55cbecda` |
| Atualização | Mesmo pacote e certificado conferidos contra APK 0.1.1; instalação/atualização não executada |

APKs 0.1 e 0.1.1 preservados. Sem publicação em loja, cobrança ou dependência de rede/IA para jogar.

## Alterações

**Interação.** M e 1–3 ficam acima da mão, como espaços visuais e alvos de arrasto permanentes. Seleção usa uma faixa de altura fixa; não insere conteúdo empurrando o leque. A rotação fica na ilustração; o contêiner de toque não gira, e a posição absoluta do ponteiro é convertida para coordenadas de tela. Isso elimina a mistura anterior de deslocamento local com origem de tela. Seleção usa mola; soltura inválida/cancelada retorna visualmente, e soltura aceita recolhe a cópia em direção ao espaço escolhido.

O caminho principal é **carta → alvo → Lutar**, mantendo a confirmação do plano e o salvamento. Um movimento direto na mão escolhe o M grátis quando legal; a alternativa paga continua disponível sem M e nas opções completas. Soltar num espaço pago prioriza jogar a carta, sem apresentar também todos os movimentos quando há jogo possível. Mais de um alvo continua exigindo escolha. A área inteira do inimigo, inclusive o rótulo, aceita o destino. Tocar novamente na carta cancela a seleção. Revisão, carta completa, seleção de âncora por toque, Ponte, promoção e descarte permanecem disponíveis. Prévia de mão movida fica na revisão, identificada; mão pública do parceiro abre em diálogo sem comprimir o campo.

**Animação.** Voo acelera para a frente, com curva lateral leve, rastro e escala discreta. Chegada, dano/Guarda projetados e som compartilham 56% do passo. Golpes têm parada de 55 ms em 1x, reação, pulso, corte e partículas; controle ganha estilhaços. Ataques comuns passaram de 780 para 620 ms de animação (+55 ms de impacto); fusões de 900 para 700 ms. Movimento reduzido evita deslocamento/tremor e conserva feedback estático.

**Ritmo.** A arena pula declarações de ataque, compras, descartes e demais passos administrativos. A lista de eventos completa não é alterada: projeções anteriores incorporam as mudanças puladas, e o cursor continua usando índices originais, compatíveis com saves e histórico. Pausa, anterior/próximo passo visual, 1x/2x, pulo e histórico integral continuam disponíveis. Pausar/retomar ou trocar velocidade não deve repetir a deixa sonora do mesmo passo na composição; voltar deliberadamente permite nova audição.

**Áudio.** Duas trilhas instrumentais originais por síntese procedural, aventura (45,714 s/84 BPM) e batalha (35,556 s/108 BPM), com transição de 500 ms. Quatorze efeitos, incluindo golpe inimigo e fase 2 distintos. Música abaixa por 400 ms em golpes/Supremo/final. Preferências independentes de efeitos/música; volume de mídia do Android, pausa em segundo plano e tratamento de perda/ganho de foco. A sincronização inicial cobre uma composição já em estado RESUMED. Arquivos locais, sem samples de terceiros ou geração externa no runtime. Detalhes em [áudio](../docs/audio-combate.md).

## Regras e retomada

Nenhum arquivo do motor foi modificado; fórmulas, catálogo, bot e seed mecânica permanecem iguais. A interface só organiza comandos existentes e projeta eventos já confirmados. Resultado final continua persistido antes da animação. IDs físicos, donos, Ponte, Em trânsito, informação oculta, passagem do aparelho, confirmação única e schema 1 são preservados. As suítes de regras/persistência existentes passaram novamente.

## Verificações executadas

Ambiente: Windows, JDK 21.0.12.1+1, Gradle 8.11.1 e SDK 35 locais. Build final offline sem cache de tarefas, **BUILD SUCCESSFUL em 1m41s, 65 tarefas executadas**:

```powershell
.\android\gradlew.bat -p android :core:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --rerun-tasks --offline --no-daemon --console=plain
```

Variáveis de ambiente no README. Log local: `.tooling/build-refino-final.log`. O primeiro ensaio no isolamento não conectou ao processo local do Gradle; a compilação final autorizada fora desse isolamento passou.

| Camada | Evidência | Limite |
|---|---|---|
| Motor JVM | **34 testes aprovados**, zero erros/falhas | Regras e caracterização existentes |
| Aplicativo JVM | **30 testes aprovados**, zero erros/falhas | 11 persistência, 10 projeção, 5 arrasto e 4 novos casos de movimento/ritmo |
| Novos casos JVM | Ponteiro absoluto mantém eixos; voo avança e chega no marco de impacto; gesto prefere M sem inventar opção; reprodução compacta conserva eventos, estado e índices de retomada | Não mede sensação tátil nem desempenho |
| Compose instrumentado | **6 testes compilados, não executados** | Inclui os novos casos de arrastar para cima sem dano antecipado e seleção/cancelamento sem deslocar mão/espaços |
| Lint | **0 erros, 3 avisos** | Dois avisos de orientação fixa e ausência de ícone; orientação retrato é direção do projeto |
| Áudio | **16 arquivos decodificados pelo FFmpeg sem erro** | Integridade/codec; não é audição humana |
| Empacotamento | Os **16 recursos de áudio conferidos byte a byte dentro do APK**; cópia entregue igual ao build | Não prova funcionamento do SoundPool/MediaPlayer no telefone |
| Assinatura/manifesto | Assinatura válida, certificado igual ao anterior, pacote/versão/SDK conferidos | Não prova instalação/atualização |
| Dispositivos | `adb devices -l` retornou lista vazia | Nenhum Android/emulador conectado |
| Instalação, execução e playtest em Android | **Não executados** | Não se afirma fluidez, toque, som ouvido ou partida jogada em aparelho |

O build registrou o aviso já existente de empacotamento de `libandroidx.graphics.path.so` sem strip e aviso de versão XML do SDK. Sem erros finais de compilação. Métricas e hashes de áudio em `.tooling/audio-refino/`; metadados de entrega em `.tooling/release-0.1.2-metadata.json`.

## Pendências reais de aparelho

Instalar/atualizar mantendo save e testar primeiro o cenário de fusão. Verificar toque/arrasto para cima, precisão em cartas sobrepostas, retorno inválido, M/pago, troca de carta, plano cheio, defesa, Ponte, promoção e informação do parceiro. Conferir 320/360/414 dp, fonte ampliada, lista acessível, leitor de tela e botão voltar.

Ouvir as duas trilhas e efeitos no alto-falante/fones, conferir volumes e emenda dos loops, interrupção por chamada/outro app, mudo separado, retomar e ausência de áudio em segundo plano. Latência real entre toque/impacto e SoundPool não foi medida. Arranjo, timbre, mix e sensação de movimento precisam desse playtest.

Repetir campanha solo com Rhen/Ilsa e dupla, duas rotas, derrota/repetição, pausa/pulo e fechamento durante planejamento/passagem/animação. Regras e persistência têm cobertura JVM; o caminho completo em Android continua pendente. Recursos visuais e animação 2D continuam os da 0.1.1, agora com nova coreografia; não há novas poses quadro a quadro.

## Arquivos

- [APK 0.1.2](ressonancia-0.1.2-debug.apk) e [checksum](ressonancia-0.1.2-debug.apk.sha256)
- [Instalação e teste rápido](LEIA-ME-INSTALACAO.md)
- [Origem e integração do áudio](../docs/audio-combate.md)
- [Contrato de interface atualizado](../docs/ux-touch-sdd.md)
- [Validação histórica 0.1.1](VALIDACAO-APK-0.1.1.md)

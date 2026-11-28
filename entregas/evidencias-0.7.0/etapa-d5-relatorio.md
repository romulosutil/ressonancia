# Relatório D5b — Submissão do Alpha (`0.7.0-beta.2`, `versionCode 50`) na Google Play Console

Data: `26/11/2026` · Pacote: `br.com.ressonancia.game` (`App ID 4972098522465445094`)  
Contrato: [alpha-d5b-submeter-alpha.md](../../docs/prompts-0.7.0/alpha-d5b-submeter-alpha.md)  
Evidências: [`entregas/evidencias-0.7.0/etapa-d5/`](etapa-d5/)

---

## Portão de entrada (5/5 conferidos)

| # | Requisito | Conferência | Evidência |
|---|---|---|---|
| 1 | D4 fechada | [etapa-d4-verificacao.md](etapa-d4-verificacao.md) registra veredito **"pronto para pessoas: sim"** e linha `D4` está registrada em [`docs/ROADMAP.md`](../../docs/ROADMAP.md) (`.claude/roadmap-hold` pertence à E1 em paralelo). | [etapa-d4-verificacao.md](etapa-d4-verificacao.md) |
| 2 | Bloqueios da D4 resolvidos ou reclassificados | `ScrollCaptureGuard` e `WordSafeText` corrigidos e testados no `.aab` corrigido; ANR da dupla local no emulador (`D4-04`) reclassificado na D4 como específico do emulador e reverificado sem ANR no aparelho físico no Passo 2 abaixo. | [etapa-d4-verificacao.md](etapa-d4-verificacao.md) |
| 3 | Cópia congelada `.aab` 50 íntegra | `.tooling/d5-envio-50/app-release-50.aab` com `37.180.027` bytes, SHA-256 `52D43A31FB49E7985B9EF5F3E072392FB958993FE5511450C53569ADA36A818A`, `mapping-50.txt` (`48.179.133` bytes, SHA-256 `A738F9068FCEA6ADFDDBA08BBE658A21A5510E4D5E00E65D571F77349AD3C4A9`), `jarsigner -verify` → `jar verified.`, `aapt2 dump badging` / `permissions` no universal APK: `br.com.ressonancia.game`, `versionCode='50'`, `versionName='0.7.0-beta.2'`, `targetSdkVersion` / `platformBuildVersionCode='36'`, `INTERNET presente: False`. | [portao-03-artefato.txt](etapa-d5/portao-03-artefato.txt) |
| 4 | Aprovação das artes D3 / separação da `beta.3` | Autor aprovou as 15 artes da D3 em `26/11/2026`. Variantes por nível seguem exclusivamente na E1 (`0.7.0-beta.3`, `versionCode 51`), fora deste `.aab` congelado. | [MAPA.md](../arte-flow-0.7.0/MAPA.md) |
| 5 | Biblioteca sem bundle `50` antes do envio | Conferido no Explorador de pacotes antes do Passo 1: somente a versão `49` constava antes da subida da `50`. | [03-portao-biblioteca-sem-50.png](etapa-d5/03-portao-biblioteca-sem-50.png) |

---

## Execução dos passos (separando o que foi feito na Play Console e em aparelho físico)

### Passo 1 — Teste interno com a `50 (0.7.0-beta.2)` *(Play Console)*
- `.aab` congelado `50 (0.7.0-beta.2)` enviado na faixa **Teste interno** com as notas `pt-BR` da seção `0.7.0-beta.2` da [FICHA-PLAY-STORE.md](../play-store-0.7.0/FICHA-PLAY-STORE.md).
- Publicado em `26/11/2026 01:04` (horário da Console) com status **"Disponível para testadores internos"**.
- Evidências: [04-teste-interno-50-revisar.png](etapa-d5/04-teste-interno-50-revisar.png) · [05-teste-interno-50-publicado.png](etapa-d5/05-teste-interno-50-publicado.png).

### Passo 2 — Instalação pela Play Store e jogo em aparelho físico *(Galaxy S25 Ultra `SM-S938B`)*
- **Instalação oficial via Google Play:** link de teste interno aceito e aplicativo instalado pela Play Store (`10-s25-play-store-pagina-teste-interno.png`).
- **Prova via `adb shell dumpsys package br.com.ressonancia.game` ([11-s25-dumpsys-package.txt](etapa-d5/11-s25-dumpsys-package.txt)):**
  - `versionCode=50 minSdk=26 targetSdk=36`
  - `versionName=0.7.0-beta.2`
  - `installerPackageName=com.android.vending`
- **Sessão jogada no S25 Ultra (sem crash nem ANR):**
  - Abertura, seleção de jornada solo e preparo de baralhos (`12`–`14`).
  - Luta 1 até vitória e recompensa (`+5 ◆`, saldo atualizado) (`15`–`21`).
  - Coleção → Técnicas com as 15 artes novas da D3 e leitura do detalhe de carta (`22`–`26`).
  - Captura de tela longa (**Capturar mais**) bloqueada sem crash pelo `ScrollCaptureGuard`: `ScrollCapture: No scrollable targets found in window [br.com.ressonancia.game/br.com.ressonancia.prototype.MainActivity]` em [27-s25-captura-longa-logcat.txt](etapa-d5/27-s25-captura-longa-logcat.txt) ([27-s25-captura-longa-capturar-mais.png](etapa-d5/27-s25-captura-longa-capturar-mais.png)).
  - **Dupla local** (voto da Ilsa, passe do aparelho, turnos 1 → 2 e retomada do início): concluída sem ANR nem travamento (`28`–`37`).
  - **Mais → Sobre e privacidade** e toque no link abrindo https://ressonancia-privacidade.vercel.app/ no navegador do aparelho (`38`–`40`).
  - **Exportar relatório de feedback:** abertura da folha de compartilhamento e cancelamento limpo (`41`–`43`).
- **Logcat completo (`.tooling/d5-envio-50-tmp/logcat-s25-completo.txt`, resumido em [44-s25-logcat-resumo.txt](etapa-d5/44-s25-logcat-resumo.txt)):**
  - Tamanho `143.294.464` bytes, `1.045.361` linhas (`11-26 01:04:57.128` a `11-26 03:06:29.312`).
  - `FATAL EXCEPTION`: **`0`** · `ANR in`: **`0`** · `AndroidRuntime (E)`: **`0`**.
  - `1.073` linhas de nível `E` citando `br.com.ressonancia` verificadas como entradas de componentes externos/sistema (Play Store `Volley`/`Finsky` antes da disponibilidade da página, Samsung `LStar|AppWidgetSupplier`, `PriorityManager`, `AppOps` sem attributionTag), com `0` erros do PID do aplicativo.
- Liberação do aparelho registrada em `.tooling/d5-envio-50/CELULAR-LIBERADO.txt` (`2026-11-26 02:00:44 -03:00`).

### Passo 3 — Relatório de pré-lançamento *(Play Console)*
- Conferido antes do envio ([50-pre-lancamento.png](etapa-d5/50-pre-lancamento.png)) e imediatamente após o envio para revisão ([56-pre-lancamento-pos-envio.png](etapa-d5/56-pre-lancamento-pos-envio.png)).
- **Estado observado:** nenhum relatório foi gerado após >9 h da publicação no **Teste interno**, pois o Google Play Console informa explicitamente: *"Para testar o app e gerar um relatório de pré-lançamento, sugerimos fazer upload de um pacote para sua faixa de teste fechado"*.
- **Impacto / pendência:** como o envio ao **Teste fechado - Alpha** acabou de ser submetido, o relatório automatizado ainda não existia no momento do envio e **precisa ser conferido ~1 h após esta submissão** (antes de marcar a lista `"Teste fechado MVP"`).

### Passo 4 — Capturas da loja e Declaração de IA *(Play Console)*
- As 4 capturas antigas (`versionCode 48`, emulador) foram removidas e substituídas por **6 capturas originais do Galaxy S25 Ultra (`1440×3120`)** da `0.7.0-beta.2` (`12-s25-abertura.png`, `14-s25-preparo-decks-luta1.png`, `15-s25-luta1-inicio.png`, `23-s25-colecao-rhen-tecnicas.png`, `24-s25-detalhe-cruz-do-amanhecer.png`, `32-s25-dupla-vez-da-ilsa.png`), aceitas diretamente pela Play Console sem necessidade de recorte.
- Na etapa **Avaliação → Declaração de recursos de IA**, todos os **8 recursos** da ficha (`icon-512x512.png`, `feature-graphic-1024x500.png` e as 6 novas capturas) foram marcados como criados ou editados com IA (`Rotular recursos e enviar`) e a página foi salva ([51-ficha-capturas-50.png](etapa-d5/51-ficha-capturas-50.png)).

### Passo 5 — Faixa `Teste fechado - Alpha` *(Play Console)*
- Conferidos: país **Brasil** (`1 país / região`), canal de feedback `sutil.romulo@gmail.com` e testadores restritos à lista **`"Autor"`** (`"Testadores iniciais"` e `"Teste fechado MVP"` permaneceram desmarcadas).
- Rascunho confirmado com o bundle **`50 (0.7.0-beta.2)`** (mantendo `49` na biblioteca), notas `<pt-BR>` da `FICHA-PLAY-STORE.md`, tamanho estimado de nova instalação `34,1 MB`, `0` erros e apenas `1` aviso não bloqueante sobre ausência de símbolos de depuração nativos ([52-alpha-50-revisado.png](etapa-d5/52-alpha-50-revisado.png)).

### Passo 6 — Envio para revisão e declaração de comerciante *(Play Console)*
- Em **Visão geral da publicação**, conferidas todas as **15 mudanças** pendentes (Teste fechado Alpha com `50 (0.7.0-beta.2)`, Brasil, remoção da sincronização com produção, retomada da faixa, testadores `Autor`, feedback `sutil.romulo@gmail.com`, Ficha da Loja `pt-BR`, Conteúdo do app completo, Google Play Games no PC, categoria Jogo de RPG) ([53-visao-geral-antes-envio.png](etapa-d5/53-visao-geral-antes-envio.png)).
- Submissão confirmada em **`26/11/2026 ~10:59 -03:00`**: após verificações rápidas da Console, o status passou para **"Alterações em análise — As mudanças estão sendo revisadas"** ([54-enviado-revisao.png](etapa-d5/54-enviado-revisao.png)).
- **Status de comerciante (`26/11/2026 ~11:06 -03:00`):** leitura integral da declaração confirmou que **"Não comerciante"** não remove o Brasil nem exige documentos extras; a declaração foi confirmada ([55-nao-comerciante.png](etapa-d5/55-nao-comerciante.png)), eliminando o banner `"Ação necessária"`.
  - **Regra obrigatória para o futuro:** alterar o status para **"comerciante"** antes de habilitar qualquer venda com dinheiro real (Play Billing / assinatura do narrador) ou distribuir na União Europeia.

---

## Próximos passos após aprovação do Google Play
1. Conferir o **Relatório de pré-lançamento** da versão `50` (~1 h após o envio) para confirmar zero falhas/ANRs automatizados.
2. Quando a faixa Alpha for aprovada, marcar a lista **`"Teste fechado MVP"`** e enviar o link de participação aos 12–20 testadores para iniciar a contagem dos 14 dias.

# Etapa 0 da 0.6.0 — A coleção nunca é zerada por versão ou arquivo ruim

Você vai trabalhar no repositório `C:\Users\sutil\dev\Pessoal\rpg-coop` (jogo de cartas cooperativo, Android, Kotlin e Compose). Responda e comente em português; identificadores de código em inglês, como o código atual.

## O problema

`android/app/src/main/kotlin/br/com/ressonancia/prototype/persistence/CollectionRepository.kt`, função `load()`:

```kotlin
val profile = json.decodeFromString<CollectionProfile>(file.readText(Charsets.UTF_8))
require(profile.schemaVersion == CollectionProfile.CURRENT_SCHEMA_VERSION) { ... }
...
} catch (e: Exception) {
    Files.copy(file, backupFile, REPLACE_EXISTING)   // .bak
    val fresh = CollectionProfile()
    saveAtomic(fresh)                                 // grava perfil novo por cima
    CollectionLoad(fresh, true)
}
```

Consequências:
1. Um arquivo de **schema mais novo** (o app antigo abrindo a coleção gravada por um app mais novo, por exemplo depois de reinstalar um APK antigo) é tratado como corrompido e substituído por um perfil vazio. A pessoa perde Diamantes, cartas compradas e o livro-razão.
2. Um arquivo de **schema mais antigo** também é tratado como corrompido (hoje não existe, mas a Etapa 2 vai criar a coleção v2 e precisa de uma cadeia de migração).
3. Num arquivo de fato corrompido, o app grava um perfil vazio mesmo que exista uma cópia boa anterior. E uma segunda corrupção sobrescreve o `.bak` da primeira.

Esta etapa é **só de segurança de dados**. Não muda o formato do arquivo, não cria a coleção v2 e não mexe na economia (chaves `ach:`, Crônica: isso é a Etapa 2).

## Leia antes de mexer

- `AGENTS.md` (regras do projeto).
- `docs/etapa-cartas-0.6-arquitetura.md` §2 (último item, "Risco crítico") e §5 item 1.
- `docs/eras-e-economia-0.6.md` §2.5 (o que a Etapa 2 vai precisar desta base).
- Código:
  - `app/.../persistence/CollectionRepository.kt` (inteiro).
  - `app/.../persistence/SaveRepository.kt` (padrão de escrita atômica e o `sealed class SaveLoadOutcome`, para seguir o mesmo estilo).
  - `app/.../economy/ProfileEconomy.kt` (`commit`: toda escrita da coleção passa por aqui).
  - `app/.../ui/RessonanciaViewModel.kt` linhas ~100–135 (`collectionLoad`, `collectionNotice`) e onde `economy.purchase`, `applyRewardEvents`, `grantAchievement` e `saveLastDeck` são chamados.
  - `core/.../collection/PlayerCollection.kt` (o `require(diamonds >= 0)` faz parte da validação).
  - Testes: `app/src/test/kotlin/br/com/ressonancia/prototype/CollectionRepositoryTest.kt` e `CollectionEconomyViewModelTest.kt`.

## Comportamento esperado

Ao carregar, leia primeiro **só o `schemaVersion`** (por exemplo, com `Json.parseToJsonElement`), sem decodificar o perfil inteiro. Depois:

| Situação | O que fazer |
|---|---|
| Arquivo não existe | Perfil novo, sem aviso (igual a hoje). |
| `schemaVersion` == atual e válido | Carrega (igual a hoje). |
| `schemaVersion` **maior** que o atual | **Recusa sem apagar.** Não grava nada no arquivo nem no `.bak`. O app abre com a coleção em **somente leitura**: mostra o perfil se o conteúdo puder ser lido com `ignoreUnknownKeys`; senão, mostra um perfil vazio sem gravá-lo. Toda escrita (`saveAtomic`) fica bloqueada nesta sessão e as operações de economia devolvem falha sem crash. Aviso na UI: "Esta coleção foi salva por uma versão mais nova do jogo. Atualize o app para usar seus Diamantes e cartas. Nada foi apagado." |
| `schemaVersion` **menor** que o atual | Passa por uma cadeia de migração (`CollectionMigrations`, uma função por passo `n → n+1`). Hoje a cadeia está vazia, porque v1 é a primeira versão; um schema menor sem passo registrado é tratado como ilegível (linha de baixo), **nunca** como perfil vazio direto. Deixe a estrutura pronta para a Etapa 2 acrescentar `1 → 2`. |
| Ilegível ou inválido (JSON quebrado, `schemaVersion` ausente ou não numérico, Diamantes negativos, qualquer exceção ao decodificar) | 1) Guarda os bytes ruins em `ressonancia_collection_v1.json.corrupt` sem sobrescrever um `.corrupt` anterior (use sufixo numérico: `.corrupt`, `.corrupt.1`, …). 2) Se houver um `.bak` válido (mesmo schema e passa na validação), restaura esse perfil e grava. 3) Só se não houver `.bak` válido, começa um perfil novo. O aviso na UI diz qual dos dois aconteceu. |

Mudança no `.bak`: ele passa a ser a **última cópia boa**. Antes de cada `saveAtomic` bem-sucedido sobrescrever o arquivo principal, copie o arquivo principal válido atual para `.bak` (também de forma atômica: `.tmp` + move). Assim um arquivo corrompido cai na versão anterior, e não no zero.

Atenção ao `schemaVersion` ausente: hoje o campo tem default `CURRENT_SCHEMA_VERSION`, então um arquivo v1 sem o campo decodifica como v1. Arquivos gravados pelo app sempre têm o campo (`encodeDefaults = true`). Decida e documente: ausente = 1 (compatível com o que existe) é aceitável; o que não pode é ausente virar "mais novo" ou "perfil vazio".

## Modelo sugerido

Troque `CollectionLoad(profile, recoveredFromCorruption)` por um resultado explícito, no estilo de `SaveLoadOutcome`:

```kotlin
sealed class CollectionLoad {
    abstract val profile: CollectionProfile
    data class Loaded(...)
    data class Migrated(..., val fromSchema: Int)
    data class NewerSchemaReadOnly(..., val fileSchema: Int)
    data class RestoredFromBackup(..., val corruptCopy: File)
    data class StartedFresh(..., val corruptCopy: File?)   // corruptCopy null = arquivo não existia
}
```

O repositório guarda um estado `readOnly`. Com `readOnly = true`, `saveAtomic` devolve `Result.failure` sem tocar em nenhum arquivo. `ProfileEconomy.commit` já trata falha de escrita sem mudar o estado em memória; confirme que compra, recompensa, conquista e "salvar último deck" respeitam isso e que a UI mostra a falha de forma clara.

**Recompensas durante o somente leitura:** hoje o ViewModel sincroniza a jornada com o perfil e o livro-razão paga cada vitória uma vez pelo `entryId`. Confirme (e teste) que uma recompensa que falhou por somente leitura **não é marcada como paga** em lugar nenhum. Assim ela é paga quando a pessoa atualizar o app e a jornada ainda existir. Se isso não for verdade em algum caminho, relate e não invente uma fila nova.

## Fora do escopo

- Formato v2, chave `ach:`, Crônica, migração da economia (Etapa 2).
- `SaveRepository` (save da aventura). Se notar o mesmo problema lá, **só relate**, não corrija.
- Motor (`android/core`), bot, servidor e números do catálogo.

## Testes (em `CollectionRepositoryTest` e, para a UI, `CollectionEconomyViewModelTest`)

Substitua o teste atual `negative balance or unsupported schema in the file counts as corrupted`, porque ele afirma o comportamento errado. Cubra no mínimo:

1. Schema 99: `NewerSchemaReadOnly`; os bytes do arquivo ficam **idênticos** depois do `load` e depois de tentar compra, recompensa, conquista e salvar deck; nenhum `.bak` ou `.corrupt` é criado; reabrir dá o mesmo resultado.
2. Schema 99 com conteúdo legível: o saldo e as cartas aparecem em memória (somente leitura).
3. Schema 0 (menor, sem passo de migração): tratado como ilegível, cai no `.bak` se houver; nunca vira perfil vazio quando há `.bak` válido.
4. Cadeia de migração: com um passo falso registrado só no teste (por exemplo `0 → 1`), o perfil migrado é gravado e o resultado é `Migrated(fromSchema = 0)`.
5. JSON quebrado com `.bak` válido: `RestoredFromBackup`, saldo do `.bak` preservado, bytes ruins em `.corrupt`.
6. JSON quebrado sem `.bak`: `StartedFresh` com `.corrupt` (comportamento atual preservado para esse caso).
7. Duas corrupções seguidas: o primeiro `.corrupt` não é sobrescrito.
8. Diamantes negativos: tratado como ilegível (passo 5 ou 6).
9. `.bak` vira a última cópia boa: depois de duas gravações, `.bak` tem o conteúdo da primeira.
10. Falha de escrita injetada (`writeFailureInjector`): arquivo principal e `.bak` intactos, sem `.tmp` sobrando (o teste atual de falha de escrita continua valendo).
11. Os testes existentes de ida e volta e de "não toca no save da aventura" continuam passando.
12. ViewModel: com schema 99, o aviso de somente leitura aparece, comprar não muda saldo nem arquivo, e nada quebra.

## Como rodar

Windows, sem rede (use `--offline`):

```
.\android\gradlew.bat -p android :app:testDebugUnitTest --offline --no-daemon --console=plain
```

No fim, a bateria completa do README:

```
.\android\gradlew.bat -p android :core:test :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintDebug :app:assembleDebug --offline --no-daemon --console=plain
```

## Regras de trabalho

- O projeto **não é um repositório git**: não rode `git init`, não crie branches nem worktrees. Não apague nada em `.work-backups/`.
- Não mude o nome do arquivo (`ressonancia_collection_v1.json`) nem o formato do JSON gravado.
- Nada de `System.currentTimeMillis()` ou aleatório nos nomes de arquivo (os testes precisam ser determinísticos).
- Textos de UI em português claro, sem jargão técnico ("schema", "JSON") para quem joga.
- Não atualize README nem docs de design; isso fica para o fechamento da 0.6.0.
- Não instale o APK nem diga que testou em aparelho: esta etapa se verifica por testes de unidade.

## Pronto quando

- Nenhum caminho de `load()` grava perfil vazio por cima de um arquivo de schema mais novo ou quando existe `.bak` válido.
- O modo somente leitura bloqueia toda escrita da coleção, sem crash.
- A estrutura de migração existe e está testada com um passo falso.
- Os 12 testes acima passam, junto com a bateria completa do README.

## Relatório final (formato obrigatório)

1. Arquivos criados e alterados, com uma linha sobre cada.
2. A tabela de situações acima, com o tipo de `CollectionLoad` e o texto de aviso que cada uma produz.
3. Saída resumida de cada comando gradle (tarefas, testes executados, falhas = 0).
4. Como o somente leitura afeta compra, recompensa, conquista e deck, e se uma recompensa que falhou é paga depois.
5. Problemas parecidos que você viu no `SaveRepository` ou em outro lugar (só relatados).
6. O que não foi feito ou não foi verificado.

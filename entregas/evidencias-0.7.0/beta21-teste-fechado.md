# Ressonância 0.7.0-beta.21 no Teste fechado Alpha

02/12/2026 · `versionCode 69` · `br.com.ressonancia.game`

A build reúne as otimizações do Bloco C e as alterações de Solvarra e Voltéria do Bloco D. As 18 técnicas alternativas de Solvarra entram na loja de Diamantes. O bot recebeu ajustes na busca de jogadas, nos pedidos de promoção e no uso de marcas adiadas. A rota de manutenção de Voltéria oferece um empréstimo à escolha entre Fornalha Azul e Fio Condutor. [Bloco C](bloco-c-desempenho-qualidade.md) · [Bloco D](bloco-d-paridade-bot-d7.md)

## Artefatos

| Arquivo | Bytes | SHA-256 |
|---|---:|---|
| [AAB release](../../.tooling/play-alpha-69/ressonancia-0.7.0-beta.21-release.aab) | 49.292.280 | `C9C2E6DE03449C79D1419A3D170B906C967ADAA844A2E4A47B22FD62C1627F99` |
| [APK release](../../.tooling/play-alpha-69/ressonancia-0.7.0-beta.21-release.apk) | 46.199.966 | `FB3453C9527B9EBCB97CFC0E76BC2946EAC06BA9BEB00C85148153F95EE43D76` |
| [APK debug](../../.tooling/play-alpha-69/ressonancia-0.7.0-beta.21-debug.apk) | 57.947.552 | `9DA972674661294C229B80A6619069B900095F338FC8EC31FC7A800BBBFB9372` |

O AAB passou no `bundletool validate` e no `jarsigner -verify`. O certificado de upload é o mesmo da build 68 da Play Console. O manifesto de release identifica a build 69 de `br.com.ressonancia.game`, com API mínima 26, alvo 36 e sem permissão `INTERNET`. Os dois APKs passaram no `apksigner` com assinatura v2. O APK release também passou no `zipalign` de 16 KiB. [Verificação dos artefatos](../../.tooling/play-alpha-69/validacao-artefatos.txt)

## Verificação

| Módulo ou ambiente | Resultado |
|---|---|
| Motor JVM | 697 aprovados, 7 opt-in ignorados, 0 falhas em 109 suítes. O Gradle reaproveitou os resultados por entradas inalteradas. |
| Servidor JVM | 51 aprovados, 0 falhas em 8 suítes. O Gradle reaproveitou os resultados por entradas inalteradas. |
| App debug JVM | 419 aprovados, 0 falhas em 64 suítes. |
| App release JVM | `ReleaseSerializationSmokeTest` 1/1 aprovado. [Gradle release](../../.tooling/play-alpha-69/gradle-release-smoke.log) |
| Android Lint | 0 erros em ambas as variantes, 27 avisos em debug e 20 em release. |
| Galaxy S25 Ultra, API 37 | 15/15 instrumentados em 5 suítes, cobrindo empréstimo de Voltéria, clareza do combate, reprodução, diorama das Ruínas e áudio. |

No Galaxy, uma jornada de teste criada na build debug 68 foi avançada até o combate contra os Eco-Lobos. A atualização `68 → 69` preservou o SHA-256 dos cinco arquivos antes da primeira abertura e **Continuar aventura** voltou ao combate ativo. O pacote instalado pela Play Store seguia na build 67 antes da verificação. O teste de retomada desta rodada foi no pacote debug separado. [Gradle](../../.tooling/play-alpha-69/gradle-build.log) · [Hashes da atualização](../../.tooling/play-alpha-69/device-s25-migration.txt) · [Retomada e testes](../../.tooling/play-alpha-69/device-s25-resume-and-tests.txt)

## Play Console

A build 69 e a inclusão da lista **Teste fechado MVP**, com oito contas cadastradas, foram submetidas juntas no **Teste fechado - Alpha**, no envio 4 de 02/12 às 12h48 (horário de Brasília). A faixa está configurada para o Brasil e mantém a lista **Autor**. A validação do Console aceitou o AAB com um aviso de símbolos de depuração nativa ausentes. O envio 4 consta como **Publicado**. A faixa registra a versão como disponível para testadores selecionados desde 02/12 às 13h14, e a aba de testadores confirma a lista MVP habilitada. [Envio 4](https://play.google.com/console/u/0/developers/6759171071905571011/app/4972098522465445094/publishing/submission-activity/4/details) · [Faixa Alpha](https://play.google.com/console/u/0/developers/6759171071905571011/app/4972098522465445094/tracks/4700794464944448341)

Cada pessoa aceita o teste usando a conta Google cadastrada. Seguem pendentes a retomada de um save na build distribuída pela Play Store e a medição de desempenho num Android intermediário. [Participar do teste fechado](https://play.google.com/apps/testing/br.com.ressonancia.game)

Em 02/12, o painel de pré-lançamento ainda não exibia um relatório para a build 69. [Relatório de pré-lançamento](https://play.google.com/console/u/0/developers/6759171071905571011/app/4972098522465445094/pre-launch-report/overview)

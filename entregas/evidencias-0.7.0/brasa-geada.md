# Moldura pintada, arraste, fogo e gelo

27/11/2026 · Ressonância 0.7.0-beta.12 · build 60

A face das cartas voltou à moldura pintada da beta.10, com o recorte original, o título horizontal, os ícones de função e as cores de Bronze, Prata e Ouro. A Coleção recuperou as três miniaturas de arte por nível. [Leque de referência na beta.10](evolucao-visual/antes/wolves-idle.png) · [Moldura restaurada na beta.12](brasa-geada/emulador/impacto_alvorecer.png).

Durante o arraste, a carta recebe um filete fino com cantos iluminados. Os alvos ganham marcas nos cantos. A luz ganha intensidade quando há um destino válido. A sombra tem um núcleo escuro e bordas suaves que se afastam da carta conforme ela é levantada. O gesto conserva as áreas de toque e os destinos do plano de combate. [Captura do arraste no emulador](brasa-geada/emulador/wolves-drag.png).

Os golpes de Rhen usam chamas com núcleo claro, contorno vermelho e brasas. Ilsa usa cristais com faces claras e escuras, reflexos nas arestas e geada junto à base. Os brilhos de fantasia acompanham movimentos de carta, fusões, promoções e Ponte. Os desenhos são procedurais e seguem os eventos confirmados do motor. [Fogo de Rhen](brasa-geada/emulador/01b-impacto-brasa.png) · [Gelo de Ilsa](brasa-geada/emulador/03b-impacto-cristal.png) · [Fusão](brasa-geada/emulador/04-fusao-prata.png) · [Promoção](brasa-geada/emulador/05-elo-ouro.png).

## APK

[APK debug assinado da beta.12](../../.tooling/brasa-geada/ressonancia-0.7.0-beta.12-debug.apk)

```powershell
adb -s SERIAL install -r .\.tooling\brasa-geada\ressonancia-0.7.0-beta.12-debug.apk
```

Assinatura Android Debug v2 verificada. SHA-256 `741b29c61383f95aa936186eb6f6e5ca279f852dbb3c0f9380d83b6a1b8b7dbc`. [Verificação da assinatura](brasa-geada/apksigner.txt) · [Soma de verificação](brasa-geada/apk-sha256.txt).

## Validação

O app passou 387 testes JVM. O Gradle reutilizou os resultados dos módulos sem mudanças nesta rodada, com 694 casos aprovados e 7 ignorados no motor e 51 aprovados no servidor. O lint debug terminou com 0 erros e 9 avisos. [Arquivo do lint](../../android/app/build/reports/lint-results-debug.html).

Os 18 arquivos de digest foram conferidos por SHA-256 contra o registro da beta.11. [Somas dos goldens](evolucao-visual/goldens-sha256.txt).

- **Emulador API 36:** instalação conferida por SHA-256 e 19 testes instrumentados aprovados. A rodada passou pela moldura, pelo detalhe de arte, pela privacidade da mão, pelo gesto de arraste e pela reprodução com movimento normal e reduzido. O replay normal também passou na rodada de capturas dos brilhos. [Instalação](brasa-geada/emulador/instalacao.txt) · [Testes](brasa-geada/emulador/instrumentacao.txt) · [Captura dos efeitos](brasa-geada/emulador/instrumentacao-efeitos.txt).
- **Galaxy S25 Ultra, API 37:** instalação conferida por SHA-256 e teste de arraste aprovado. A rodada de replay perdeu acesso à interface de teste antes de terminar. [Instalação](brasa-geada/galaxy/instalacao.txt) · [Testes](brasa-geada/galaxy/instrumentacao.txt) · [Captura de arraste](brasa-geada/galaxy/wolves-drag.png).

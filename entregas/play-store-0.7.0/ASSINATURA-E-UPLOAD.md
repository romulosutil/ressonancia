# Assinatura de Upload e Envio para a Google Play Console (`0.7.0-beta.1`)

Este documento descreve como gerar a **chave de upload** (Upload Key) fora do repositório, assinar o **Android App Bundle (`.aab`)** `release` e enviar a versão para a faixa de **Teste Fechado** com o **Play App Signing** ativado.

> **Regra de segurança:** nunca salve arquivos `.jks` / `.keystore` nem senhas dentro do repositório Git. O arquivo `.gitignore` já bloqueia `*.jks`, `*.keystore` e `android/local.properties`, mas mantenha sua chave de upload em uma pasta pessoal externa com backup criptografado.

---

## 1. Gerar a chave de upload fora do repositório

Crie uma pasta fora do projeto (por exemplo `C:\Users\<seu-usuario>\keys\`) e execute o comando `keytool`:

```powershell
New-Item -ItemType Directory -Force "$env:USERPROFILE\keys" | Out-Null

keytool -genkeypair `
  -v `
  -keystore "$env:USERPROFILE\keys\ressonancia-upload.jks" `
  -alias ressonancia-upload `
  -keyalg RSA `
  -keysize 4096 `
  -validity 10000 `
  -storetype PKCS12
```

Durante a execução:
1. Defina uma **senha do keystore** forte e uma **senha da chave** (anote ambas no seu gerenciador de senhas).
2. Preencha os campos de identificação (ex.: `CN=Ressonancia Studio`, `O=Ressonancia`, `L=Sao Paulo`, `ST=SP`, `C=BR`).

### Backup obrigatório
- Se você perder a chave de upload, poderá solicitar redefinição pelo suporte do **Play App Signing**, mas perderá agilidade em atualizações.
- Faça backup imediato de `ressonancia-upload.jks`, do alias (`ressonancia-upload`) e das senhas em dois locais seguros fora do projeto (gerenciador de senhas + cofres/nuvem privada criptografada).

---

## 2. Configurar a leitura das credenciais sem colocá-las no código

O arquivo `android/app/build.gradle.kts` procura as 4 propriedades abaixo primeiro nas **variáveis de ambiente** e depois em `android/local.properties` (ignorado pelo Git):

- `RESSONANCIA_UPLOAD_STORE_FILE`
- `RESSONANCIA_UPLOAD_STORE_PASSWORD`
- `RESSONANCIA_UPLOAD_KEY_ALIAS`
- `RESSONANCIA_UPLOAD_KEY_PASSWORD`

### Opção A — Variáveis de ambiente na sessão PowerShell (recomendada para build pontual)

```powershell
$env:RESSONANCIA_UPLOAD_STORE_FILE = "$env:USERPROFILE\keys\ressonancia-upload.jks"
$env:RESSONANCIA_UPLOAD_STORE_PASSWORD = "SUA_SENHA_DO_KEYSTORE"
$env:RESSONANCIA_UPLOAD_KEY_ALIAS = "ressonancia-upload"
$env:RESSONANCIA_UPLOAD_KEY_PASSWORD = "SUA_SENHA_DA_CHAVE"
```

### Opção B — `android/local.properties` (local, nunca commitado)

Adicione ao final de `android/local.properties` (usando barras duplas `\\` ou barras normais `/` no caminho Windows):

```properties
RESSONANCIA_UPLOAD_STORE_FILE=C:/Users/<seu-usuario>/keys/ressonancia-upload.jks
RESSONANCIA_UPLOAD_STORE_PASSWORD=SUA_SENHA_DO_KEYSTORE
RESSONANCIA_UPLOAD_KEY_ALIAS=ressonancia-upload
RESSONANCIA_UPLOAD_KEY_PASSWORD=SUA_SENHA_DA_CHAVE
```

---

## 3. Gerar e verificar o `.aab` assinado

Da raiz do repositório (`rpg-coop`):

```powershell
.\android\gradlew.bat -p android :app:bundleRelease --no-daemon
```

O artefato gerado sairá em:
- `android/app/build/outputs/bundle/release/app-release.aab`

Confira se o `.aab` realmente foi assinado pela sua chave de upload (e **não** está sem assinatura):

```powershell
jarsigner -verify -verbose -certs android\app\build\outputs\bundle\release\app-release.aab
```

O comando deve encerrar com **`jar verified.`** e exibir o certificado `CN=...` da sua chave `ressonancia-upload`.

Se quiser testar localmente no celular o exatamente o mesmo `.aab` que irá para a Play Store (gerando o `.apks` universal via `bundletool`):

```powershell
java -jar <caminho-para-bundletool.jar> build-apks `
  --bundle=android\app\build\outputs\bundle\release\app-release.aab `
  --output="$env:TEMP\ressonancia-release.apks" `
  --mode=universal `
  --ks="$env:USERPROFILE\keys\ressonancia-upload.jks" `
  --ks-pass=pass:SUA_SENHA_DO_KEYSTORE `
  --ks-key-alias=ressonancia-upload `
  --key-pass=pass:SUA_SENHA_DA_CHAVE

java -jar <caminho-para-bundletool.jar> install-apks --apks="$env:TEMP\ressonancia-release.apks"
```

---

## 4. Checklist de upload no Google Play Console (Teste Fechado #1)

- **ID do pacote:** `br.com.ressonancia.game` (imutável após o primeiro upload do `.aab`).
- **Versão:** `0.7.0-beta.1` (`versionCode = 49`, `compileSdk/targetSdk = 36`).
- **Play App Signing:** no 1º envio em **Teste Fechado**, escolha **"Deixar o Google gerenciar e proteger sua chave de assinatura de apps (recomendado)"**; a chave `ressonancia-upload.jks` servirá apenas como chave de upload.
- **Mapeamento R8 (`mapping.txt`):** `android/app/build/outputs/mapping/release/mapping.txt` já vai embutido automaticamente no `app-release.aab` pelo AGP 8.7.3 (confirmado como anexo ReTrace na Play Console).
- **Permissões e Segurança dos Dados (Data Safety):**
  - O build `release` **não declara `android.permission.INTERNET`**.
  - Na declaração de **Segurança dos Dados**, marque que o app **não coleta nem compartilha automaticamente dados do usuário com terceiros** (saves e coleção são 100% locais; o relatório só é exportado quando a pessoa toca em **Exportar relatório de feedback** e escolhe compartilhar).
- **Artes da ficha da loja (nesta pasta):**
  - Ícone do app (`512×512` PNG 32-bit opaco): [`icon-512x512.png`](icon-512x512.png)
  - Gráfico de recursos (`1024×500` PNG): [`feature-graphic-1024x500.png`](feature-graphic-1024x500.png) (ver [`PROMPT-ARTE-LOJA.md`](PROMPT-ARTE-LOJA.md) caso deseje gerar variação definitiva no Google Flow).

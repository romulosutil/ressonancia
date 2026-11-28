$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
$toolRoot = Join-Path $projectRoot '.tooling'
$downloadRoot = Join-Path $toolRoot 'downloads'
New-Item -ItemType Directory -Force -Path $downloadRoot | Out-Null

function Get-Archive($url, $path, $hash, $algorithm = 'SHA256') {
    if (!(Test-Path -LiteralPath $path)) { Invoke-WebRequest -Uri $url -OutFile $path }
    if ((Get-FileHash -LiteralPath $path -Algorithm $algorithm).Hash.ToLowerInvariant() -ne $hash.ToLowerInvariant()) {
        throw "Checksum inválido: $path"
    }
}

$jdkMetadata = Join-Path $downloadRoot 'jdk-metadata.json'
if (!(Test-Path -LiteralPath $jdkMetadata)) {
    Invoke-WebRequest -Uri 'https://api.adoptium.net/v3/assets/latest/21/hotspot?architecture=x64&image_type=jdk&os=windows&vendor=eclipse' -OutFile $jdkMetadata
}
$jdk = (Get-Content -LiteralPath $jdkMetadata -Raw | ConvertFrom-Json)[0]
$jdkRoot = Join-Path $toolRoot $jdk.binary.package.name.Replace('OpenJDK21U-jdk_x64_windows_hotspot_', 'jdk-').Replace('.zip', '')
$java = Get-ChildItem -LiteralPath $toolRoot -Directory -Filter 'jdk-*' | Where-Object { Test-Path -LiteralPath (Join-Path $_.FullName 'bin\java.exe') } | Select-Object -First 1
if (!$java) {
    $jdkZip = Join-Path $downloadRoot 'jdk.zip'
    Get-Archive $jdk.binary.package.link $jdkZip $jdk.binary.package.checksum
    Expand-Archive -LiteralPath $jdkZip -DestinationPath $toolRoot -Force
    $java = Get-ChildItem -LiteralPath $toolRoot -Directory -Filter 'jdk-*' | Where-Object { Test-Path -LiteralPath (Join-Path $_.FullName 'bin\java.exe') } | Select-Object -First 1
}
if (!$java) { throw 'JDK não encontrado após extração.' }
$env:JAVA_HOME = $java.FullName
$env:PATH = "$($java.FullName)\bin;$env:PATH"

$gradleRoot = Join-Path $toolRoot 'gradle-8.11.1'
if (!(Test-Path -LiteralPath $gradleRoot)) {
    $gradleHashPath = Join-Path $downloadRoot 'gradle.sha256'
    if (!(Test-Path -LiteralPath $gradleHashPath)) { Invoke-WebRequest -Uri 'https://services.gradle.org/distributions/gradle-8.11.1-bin.zip.sha256' -OutFile $gradleHashPath }
    $gradleZip = Join-Path $downloadRoot 'gradle.zip'
    Get-Archive 'https://services.gradle.org/distributions/gradle-8.11.1-bin.zip' $gradleZip (Get-Content -LiteralPath $gradleHashPath -Raw).Trim()
    Expand-Archive -LiteralPath $gradleZip -DestinationPath $toolRoot -Force
}

$sdkRoot = Join-Path $toolRoot 'android-sdk'
$sdkManager = Join-Path $sdkRoot 'cmdline-tools\latest\bin\sdkmanager.bat'
if (!(Test-Path -LiteralPath $sdkManager)) {
    $repositoryPath = Join-Path $downloadRoot 'android-repository.xml'
    if (!(Test-Path -LiteralPath $repositoryPath)) { Invoke-WebRequest -Uri 'https://dl.google.com/android/repository/repository2-1.xml' -OutFile $repositoryPath }
    [xml]$repository = Get-Content -LiteralPath $repositoryPath -Raw
    $packages = $repository.SelectNodes("//*[local-name()='remotePackage']")
    $commandline = $packages | Where-Object { $_.path -match '^cmdline-tools;[0-9.]+$' -and $_.channelRef.ref -eq 'channel-0' } | Sort-Object { [version]($_.path.Split(';')[1]) } -Descending | Select-Object -First 1
    $archive = $commandline.archives.archive | Where-Object { $_.'host-os' -eq 'windows' } | Select-Object -First 1
    if (!$archive) { throw 'Pacote oficial de ferramentas Android para Windows não encontrado.' }
    $toolsZip = Join-Path $downloadRoot 'android-commandline.zip'
    $checksumValue = if ($archive.complete.checksum -is [string]) { $archive.complete.checksum.Trim() } else { $archive.complete.checksum.'#text'.Trim() }
    $algorithm = if ($checksumValue.Length -eq 40) { 'SHA1' } else { 'SHA256' }
    Get-Archive ('https://dl.google.com/android/repository/' + $archive.complete.url) $toolsZip $checksumValue $algorithm
    $unpackRoot = Join-Path $toolRoot 'android-commandline-unpacked'
    Expand-Archive -LiteralPath $toolsZip -DestinationPath $unpackRoot -Force
    New-Item -ItemType Directory -Force -Path (Join-Path $sdkRoot 'cmdline-tools') | Out-Null
    Move-Item -LiteralPath (Join-Path $unpackRoot 'cmdline-tools') -Destination (Join-Path $sdkRoot 'cmdline-tools\latest')
}
$env:ANDROID_HOME = $sdkRoot
$env:ANDROID_USER_HOME = Join-Path $toolRoot 'android-user'
$env:GRADLE_USER_HOME = Join-Path $toolRoot 'gradle-user'
$androidCli = Join-Path $sdkRoot 'cmdline-tools\latest\bin\android.exe'
& $androidCli --no-metrics "--sdk=$sdkRoot" sdk install 'platform-tools' 'platforms;android-35' 'build-tools;35.0.0'
if ($LASTEXITCODE -ne 0) { throw 'Falha ao preparar Android SDK.' }
Write-Output "JAVA_HOME=$env:JAVA_HOME"
Write-Output "ANDROID_HOME=$sdkRoot"
Write-Output "GRADLE=$gradleRoot"

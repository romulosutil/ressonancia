param(
    [switch]$Headless,
    [ValidateSet('host', 'swiftshader_indirect')][string]$Gpu = 'host',
    [switch]$ColdBoot,
    [switch]$NoAdbMdns
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
$toolRoot = Join-Path $projectRoot '.tooling'
$sdkRoot = Join-Path $toolRoot 'android-sdk'
$userHome = Join-Path $toolRoot 'android-user'
$avdHome = Join-Path $toolRoot 'avd'
$avdDir = Join-Path $avdHome 'ressonancia_api35.avd'
$systemImageDir = Join-Path $sdkRoot 'system-images\android-35\default\x86_64'
$emulatorExe = Join-Path $toolRoot 'emulator36\emulator\emulator.exe'

if (!(Test-Path -LiteralPath $emulatorExe)) {
    throw "Emulador 36.2.12.0 não encontrado em: $emulatorExe"
}
if (!(Test-Path -LiteralPath $systemImageDir)) {
    throw "System image android-35/default/x86_64 não encontrada em: $systemImageDir"
}
if (!(Test-Path -LiteralPath $avdDir)) {
    throw "AVD ressonancia_api35 não encontrado em: $avdDir"
}

$runningQemu = Get-Process -Name 'qemu-system-x86_64*' -ErrorAction SilentlyContinue
if ($runningQemu) {
    throw 'Já existe um processo qemu-system-x86_64 em execução. Encerre o emulador atual antes de iniciar outro.'
}

Get-ChildItem -Path $avdDir -Filter '*.lock' -Force -ErrorAction SilentlyContinue |
    Remove-Item -Recurse -Force -ErrorAction SilentlyContinue

$env:ANDROID_HOME = $sdkRoot
$env:ANDROID_SDK_ROOT = $sdkRoot
$env:ANDROID_USER_HOME = $userHome
$env:ANDROID_AVD_HOME = $avdHome
if ($NoAdbMdns) {
    $env:ADB_MDNS = '0'
}

$emuArgs = @(
    '-avd', 'ressonancia_api35',
    '-gpu', $Gpu,
    '-feature', '-Vulkan',
    '-no-audio',
    '-no-boot-anim',
    '-no-snapshot-save'
)
if ($Headless) {
    $emuArgs += '-no-window'
}
if ($ColdBoot) {
    $emuArgs += '-no-snapshot-load'
}

Write-Output "Iniciando ressonancia_api35 com Emulator 36.2.12.0 ($Gpu, sem Vulkan)..."
& $emulatorExe @emuArgs
exit $LASTEXITCODE

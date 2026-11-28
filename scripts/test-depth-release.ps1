param([switch]$Skip360)
$ErrorActionPreference = 'Stop'
$depthRoot = Split-Path $PSScriptRoot -Parent
$depthAdb = Join-Path $depthRoot '.tooling/android-sdk/platform-tools/adb.exe'
$depthEvidence = Join-Path $depthRoot 'entregas/evidencias-0.1.15'
$depthClasses = @('EnemySceneInteractionTest', 'DirectTargetInteractionTest', 'BattlePlaybackFlowTest', 'BattlefieldInteractionTest') |
    ForEach-Object { "br.com.ressonancia.prototype.ui.$_" }

function Invoke-DepthCheck($Label, $Pixels, $Density, $Font, $Classes = '') {
    & $depthAdb -s emulator-5554 shell wm size $Pixels
    & $depthAdb -s emulator-5554 shell wm density $Density
    & $depthAdb -s emulator-5554 shell settings put system font_scale $Font
    $depthArgs = @('-s', 'emulator-5554', 'shell', 'am', 'instrument', '-w', '-r')
    if ($Classes) { $depthArgs += @('-e', 'class', $Classes) }
    $depthArgs += 'br.com.ressonancia.prototype.test/androidx.test.runner.AndroidJUnitRunner'
    $depthLog = Join-Path $depthEvidence "verificacao/android-$Label.log"
    & $depthAdb @depthArgs *> $depthLog
    if ((Get-Content -LiteralPath $depthLog -Raw) -notmatch 'OK \(\d+ tests\)') {
        Get-Content -LiteralPath $depthLog -Tail 100
        throw "Falha em $Label"
    }
    $depthFolder = Join-Path $depthEvidence $Label
    New-Item -ItemType Directory -Path $depthFolder -Force | Out-Null
    & $depthAdb -s emulator-5554 pull '/sdcard/Android/data/br.com.ressonancia.prototype/files/depth-evidence' $depthFolder | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao recolher capturas' }
    Write-Output "$Label aprovado."
}

try {
    Invoke-DepthCheck '320dp-font130' '720x1440' 360 '1.3' ($depthClasses -join ',')
    if (!$Skip360) { Invoke-DepthCheck '360dp' '720x1280' 320 '1.0' }
    Invoke-DepthCheck '320dp' '720x1440' 360 '1.0' ($depthClasses -join ',')
    Invoke-DepthCheck '414dp' '828x1472' 320 '1.0' ($depthClasses -join ',')
} finally {
    & $depthAdb -s emulator-5554 shell settings put system font_scale 1.0
    & $depthAdb -s emulator-5554 shell wm size 828x1472
    & $depthAdb -s emulator-5554 shell wm density 320
}

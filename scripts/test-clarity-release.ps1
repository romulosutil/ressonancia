$ErrorActionPreference = 'Stop'
$clarityRoot = Split-Path $PSScriptRoot -Parent
$clarityAdb = Join-Path $clarityRoot '.tooling/android-sdk/platform-tools/adb.exe'
$clarityEvidence = Join-Path $clarityRoot 'entregas/evidencias-0.1.14'
New-Item -ItemType Directory -Path "$clarityEvidence/verificacao" -Force | Out-Null
$clarityClasses = @('GameplayClarityTest', 'FirstMatchTipsInteractionTest', 'WorldVisualThemeTest',
    'PortraitAndAlignmentTest', 'DirectTargetInteractionTest') | ForEach-Object { "br.com.ressonancia.prototype.ui.$_" }

function Invoke-ClarityCheck($Label, $Pixels, $Density, $Font, $Classes = '') {
    & $clarityAdb -s emulator-5554 shell wm size $Pixels
    & $clarityAdb -s emulator-5554 shell wm density $Density
    & $clarityAdb -s emulator-5554 shell settings put system font_scale $Font
    $clarityArgs = @('-s', 'emulator-5554', 'shell', 'am', 'instrument', '-w', '-r')
    if ($Classes) { $clarityArgs += @('-e', 'class', $Classes) }
    $clarityArgs += 'br.com.ressonancia.prototype.test/androidx.test.runner.AndroidJUnitRunner'
    $clarityLog = Join-Path $clarityEvidence "verificacao/android-$Label.log"
    & $clarityAdb @clarityArgs *> $clarityLog
    if ((Get-Content -LiteralPath $clarityLog -Raw) -notmatch 'OK \(\d+ tests\)') {
        Get-Content -LiteralPath $clarityLog -Tail 90
        throw "Falha em $Label"
    }
    $clarityFolder = Join-Path $clarityEvidence $Label
    New-Item -ItemType Directory -Path $clarityFolder -Force | Out-Null
    foreach ($folder in @('clarity-evidence', 'world-evidence', 'tips-evidence')) {
        & $clarityAdb -s emulator-5554 pull "/sdcard/Android/data/br.com.ressonancia.prototype/files/$folder" $clarityFolder | Out-Null
        if ($LASTEXITCODE -ne 0) { throw "Falha ao recolher $folder" }
    }
    Write-Output "$Label aprovado."
}

try {
    Invoke-ClarityCheck '360dp' '720x1280' 320 '1.0'
    Invoke-ClarityCheck '320dp' '720x1440' 360 '1.0' ($clarityClasses -join ',')
    Invoke-ClarityCheck '414dp' '828x1472' 320 '1.0' ($clarityClasses -join ',')
    Invoke-ClarityCheck '320dp-font130' '720x1440' 360 '1.3' ($clarityClasses -join ',')
} finally {
    & $clarityAdb -s emulator-5554 shell settings put system font_scale 1.0
    & $clarityAdb -s emulator-5554 shell wm size 828x1472
    & $clarityAdb -s emulator-5554 shell wm density 320
}

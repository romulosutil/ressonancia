$ErrorActionPreference = 'Stop'
$portraitRoot = Split-Path $PSScriptRoot -Parent
$portraitAdb = Join-Path $portraitRoot '.tooling/android-sdk/platform-tools/adb.exe'
$portraitEvidenceRoot = Join-Path $portraitRoot 'entregas/evidencias-0.1.13'
New-Item -ItemType Directory -Path "$portraitEvidenceRoot/verificacao" -Force | Out-Null
$portraitClasses = @(
    'PortraitAndAlignmentTest', 'WorldVisualThemeTest', 'FinishLayoutTest',
    'PaintedMaterialsTest', 'DirectTargetInteractionTest', 'BattleCoopPlaybackTest'
) | ForEach-Object { "br.com.ressonancia.prototype.ui.$_" }

function Invoke-PortraitCheck($Label, $Pixels, $Density, $Font, $Count, $Classes = '') {
    & $portraitAdb -s emulator-5554 shell wm size $Pixels
    & $portraitAdb -s emulator-5554 shell wm density $Density
    & $portraitAdb -s emulator-5554 shell settings put system font_scale $Font
    $portraitLog = Join-Path $portraitEvidenceRoot "verificacao/android-$Label.log"
    $portraitArgs = @('-s','emulator-5554','shell','am','instrument','-w','-r')
    if ($Classes) { $portraitArgs += @('-e','class',$Classes) }
    $portraitArgs += 'br.com.ressonancia.prototype.test/androidx.test.runner.AndroidJUnitRunner'
    & $portraitAdb @portraitArgs *> $portraitLog
    if ((Get-Content -LiteralPath $portraitLog -Raw) -notmatch "OK \($Count tests\)") {
        Get-Content -LiteralPath $portraitLog -Tail 80
        throw "Falha na configuração $Label"
    }
    $portraitFolder = Join-Path $portraitEvidenceRoot $Label
    New-Item -ItemType Directory -Path $portraitFolder -Force | Out-Null
    $portraitCaptureFolders = @('portrait-evidence','world-evidence')
    if ($Count -gt 5) { $portraitCaptureFolders += @('finish-evidence','painted-evidence') }
    foreach ($folder in $portraitCaptureFolders) {
        & $portraitAdb -s emulator-5554 pull "/sdcard/Android/data/br.com.ressonancia.prototype/files/$folder" $portraitFolder
        if ($LASTEXITCODE -ne 0) { throw "Falha ao recolher $folder em $Label" }
    }
    if ($Count -gt 5) {
        & $portraitAdb -s emulator-5554 pull /sdcard/Android/data/br.com.ressonancia.prototype/files/design-evidence/ilsa-played-and-backs.png $portraitFolder
    }
    Write-Output "$Label : $Count testes aprovados."
}

try {
    Invoke-PortraitCheck '320dp-font130' '720x1440' 360 '1.3' 15 ($portraitClasses -join ',')
    Invoke-PortraitCheck '360dp' '720x1280' 320 '1.0' 31
    # The final change only adjusts hero selection under nonlinear text scaling.
    $portraitSelectionClasses = 'br.com.ressonancia.prototype.ui.PortraitAndAlignmentTest,br.com.ressonancia.prototype.ui.WorldVisualThemeTest'
    Invoke-PortraitCheck '320dp' '720x1440' 360 '1.0' 5 $portraitSelectionClasses
    Invoke-PortraitCheck '414dp' '828x1472' 320 '1.0' 5 $portraitSelectionClasses
} finally {
    & $portraitAdb -s emulator-5554 shell settings put system font_scale 1.0
    & $portraitAdb -s emulator-5554 shell wm size 828x1472
    & $portraitAdb -s emulator-5554 shell wm density 320
}

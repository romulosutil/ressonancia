$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path $PSScriptRoot -Parent
$telemetryAdb = Join-Path $repoRoot '.tooling/android-sdk/platform-tools/adb.exe'
& $telemetryAdb -s emulator-5554 install -r (Join-Path $repoRoot 'android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk')
if ($LASTEXITCODE -ne 0) { throw 'Falha ao instalar instrumentação' }
function Invoke-TelemetryCheck($Label, $Pixels, $Density, $Font, $Count, $Classes = '') {
    & $telemetryAdb -s emulator-5554 shell wm size $Pixels
    & $telemetryAdb -s emulator-5554 shell wm density $Density
    & $telemetryAdb -s emulator-5554 shell settings put system font_scale $Font
    $log = Join-Path $repoRoot ".tooling/emulator-0.1.11-$Label.log"
    $runnerArgs = @('-s','emulator-5554','shell','am','instrument','-w','-r')
    if ($Classes) { $runnerArgs += @('-e','class',$Classes) }
    $runnerArgs += 'br.com.ressonancia.prototype.test/androidx.test.runner.AndroidJUnitRunner'
    & $telemetryAdb @runnerArgs *> $log
    if ((Get-Content -LiteralPath $log -Raw) -notmatch "OK \($Count tests?\)") {
        Get-Content -LiteralPath $log -Tail 70
        throw "Falha em $Label"
    }
    $folder = Join-Path $repoRoot "entregas/evidencias-0.1.11/$Label"
    New-Item -ItemType Directory -Path $folder -Force | Out-Null
    & $telemetryAdb -s emulator-5554 pull /sdcard/Android/data/br.com.ressonancia.prototype/files/telemetry-evidence $folder
    Write-Output "$Label : $Count execuções aprovadas."
}
try {
    # The other 27 tests were already run on the final application at 360 dp.
    Invoke-TelemetryCheck '360dp-damage' '720x1280' 320 '1.0' 1 'br.com.ressonancia.prototype.ui.DamageAccountingPresentationTest'
    Invoke-TelemetryCheck '320dp' '720x1440' 360 '1.0' 28
    Invoke-TelemetryCheck '414dp' '828x1472' 320 '1.0' 28
    Invoke-TelemetryCheck '320dp-font130' '720x1440' 360 '1.3' 16 'br.com.ressonancia.prototype.ui.FinishLayoutTest,br.com.ressonancia.prototype.ui.DirectTargetInteractionTest,br.com.ressonancia.prototype.ui.WorldVisualThemeTest,br.com.ressonancia.prototype.ui.FirstMatchTipsInteractionTest,br.com.ressonancia.prototype.ui.PaintedMaterialsTest,br.com.ressonancia.prototype.ui.NaturalAdventureTelemetryTest,br.com.ressonancia.prototype.ui.DamageAccountingPresentationTest'
} finally {
    & $telemetryAdb -s emulator-5554 shell settings put system font_scale 1.0
    & $telemetryAdb -s emulator-5554 shell wm size 828x1472
    & $telemetryAdb -s emulator-5554 shell wm density 320
}

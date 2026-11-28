param([string[]]$Only = @('360dp', '320dp', '414dp', '320dp-font130'), [switch]$ResourceOnly)
$ErrorActionPreference = 'Stop'
$gameplayRoot = Split-Path $PSScriptRoot -Parent
$gameplayAdb = Join-Path $gameplayRoot '.tooling/android-sdk/platform-tools/adb.exe'
$gameplayEvidence = Join-Path $gameplayRoot 'entregas/evidencias-0.1.18'
$targetClasses = @('ApprovedCombatLayoutTest', 'GameplayClarityTest', 'FirstMatchTipsInteractionTest',
    'PortraitAndAlignmentTest', 'DirectTargetInteractionTest', 'BattlefieldInteractionTest',
    'WolfRigRenderingTest', 'EnemySceneInteractionTest', 'VictoryAndResourcesTest') |
    ForEach-Object { "br.com.ressonancia.prototype.ui.$_" }
if ($ResourceOnly) { $targetClasses = @('br.com.ressonancia.prototype.ui.VictoryAndResourcesTest') }
New-Item -ItemType Directory -Path (Join-Path $gameplayEvidence 'verificacao') -Force | Out-Null

function Invoke-GameplayTests($Label, $Pixels, $Density, $Font, $Classes = '') {
    & $gameplayAdb -s emulator-5554 shell wm size $Pixels
    & $gameplayAdb -s emulator-5554 shell wm density $Density
    & $gameplayAdb -s emulator-5554 shell settings put system font_scale $Font
    $instrumentArgs = @('-s', 'emulator-5554', 'shell', 'am', 'instrument', '-w', '-r')
    if ($Classes) { $instrumentArgs += @('-e', 'class', $Classes) }
    $instrumentArgs += 'br.com.ressonancia.prototype.test/androidx.test.runner.AndroidJUnitRunner'
    $logSuffix = if ($ResourceOnly) { '-resources' } else { '' }
    $log = Join-Path $gameplayEvidence "verificacao/android-$Label$logSuffix.log"
    & $gameplayAdb @instrumentArgs *> $log
    $result = Get-Content -LiteralPath $log -Raw
    if ($result -notmatch 'OK \((\d+) tests?\)') {
        Get-Content -LiteralPath $log -Tail 100
        throw "Testes Android falharam em $Label"
    }
    $passed = $Matches[1]
    $folder = Join-Path $gameplayEvidence $Label
    New-Item -ItemType Directory -Path $folder -Force | Out-Null
    $artifacts = if ($ResourceOnly) { @('victory-evidence') } else { @('victory-evidence', 'approved-evidence') }
    if (!$Classes) { $artifacts += @('bot-bridge-evidence', 'telemetry-evidence') }
    foreach ($artifact in $artifacts) {
        & $gameplayAdb -s emulator-5554 pull "/sdcard/Android/data/br.com.ressonancia.prototype/files/$artifact" $folder *> $null
    }
    Write-Output "$Label aprovado: $passed testes"
}

try {
    if ('360dp' -in $Only) { Invoke-GameplayTests '360dp' '720x1280' 320 '1.0' $(if ($ResourceOnly) { $targetClasses -join ',' } else { '' }) }
    if ('320dp' -in $Only) { Invoke-GameplayTests '320dp' '720x1440' 360 '1.0' ($targetClasses -join ',') }
    if ('414dp' -in $Only) { Invoke-GameplayTests '414dp' '828x1472' 320 '1.0' ($targetClasses -join ',') }
    if ('320dp-font130' -in $Only) { Invoke-GameplayTests '320dp-font130' '720x1440' 360 '1.3' ($targetClasses -join ',') }
} finally {
    & $gameplayAdb -s emulator-5554 shell settings put system font_scale 1.0
    & $gameplayAdb -s emulator-5554 shell wm size 828x1472
    & $gameplayAdb -s emulator-5554 shell wm density 320
}

param([string[]]$Only = @('360dp','320dp','414dp','320dp-font130'))
$ErrorActionPreference = 'Stop'
$releaseRoot = Split-Path $PSScriptRoot -Parent
$releaseAdb = Join-Path $releaseRoot '.tooling/android-sdk/platform-tools/adb.exe'
$releaseEvidence = Join-Path $releaseRoot 'entregas/evidencias-0.1.17'
$targetClasses = @('ApprovedCombatLayoutTest','GameplayClarityTest','FirstMatchTipsInteractionTest',
    'PortraitAndAlignmentTest','DirectTargetInteractionTest','BattlefieldInteractionTest','WolfRigRenderingTest','EnemySceneInteractionTest') |
    ForEach-Object { "br.com.ressonancia.prototype.ui.$_" }

function Invoke-ReleaseTest($Label,$Pixels,$Density,$Font,$Classes = '') {
    & $releaseAdb -s emulator-5554 shell wm size $Pixels
    & $releaseAdb -s emulator-5554 shell wm density $Density
    & $releaseAdb -s emulator-5554 shell settings put system font_scale $Font
    $instrumentArgs = @('-s','emulator-5554','shell','am','instrument','-w','-r')
    if ($Classes) { $instrumentArgs += @('-e','class',$Classes) }
    $instrumentArgs += 'br.com.ressonancia.prototype.test/androidx.test.runner.AndroidJUnitRunner'
    $log = Join-Path $releaseEvidence "verificacao/android-$Label.log"
    & $releaseAdb @instrumentArgs *> $log
    $result = Get-Content -LiteralPath $log -Raw
    if ($result -notmatch 'OK \(\d+ tests?\)') {
        Get-Content -LiteralPath $log -Tail 90
        throw "Falha em $Label"
    }
    $folder = Join-Path $releaseEvidence $Label
    New-Item -ItemType Directory -Force -Path $folder | Out-Null
    foreach ($artifact in @('approved-evidence','depth-evidence','rig-evidence','design-evidence','clarity-evidence','tips-evidence','portrait-evidence')) {
        & $releaseAdb -s emulator-5554 pull "/sdcard/Android/data/br.com.ressonancia.prototype/files/$artifact" $folder | Out-Null
        if ($LASTEXITCODE -ne 0) { throw "Falha ao recolher $artifact" }
    }
    if ($Classes) {
        # BattleCoopPlaybackTest is only in the complete suite: omit its older capture.
        $unrunPlayback = Join-Path $folder 'design-evidence/ilsa-played-and-backs.png'
        if (Test-Path -LiteralPath $unrunPlayback) { Remove-Item -LiteralPath $unrunPlayback }
    }
    Write-Output "$Label aprovado: $($Matches[0])"
}

try {
    if ('360dp' -in $Only) { Invoke-ReleaseTest '360dp' '720x1280' 320 '1.0' }
    if ('320dp' -in $Only) { Invoke-ReleaseTest '320dp' '720x1440' 360 '1.0' ($targetClasses -join ',') }
    if ('414dp' -in $Only) { Invoke-ReleaseTest '414dp' '828x1472' 320 '1.0' ($targetClasses -join ',') }
    if ('320dp-font130' -in $Only) { Invoke-ReleaseTest '320dp-font130' '720x1440' 360 '1.3' ($targetClasses -join ',') }
} finally {
    & $releaseAdb -s emulator-5554 shell settings put system font_scale 1.0
    & $releaseAdb -s emulator-5554 shell wm size 828x1472
    & $releaseAdb -s emulator-5554 shell wm density 320
}

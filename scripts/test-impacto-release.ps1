param([string[]]$Only = @('360dp', '320dp', '414dp', '320dp-font130'), [switch]$CardsOnly, [switch]$FinalRail)
$ErrorActionPreference = 'Stop'
$cardsRoot = Split-Path $PSScriptRoot -Parent
$cardsAdb = Join-Path $cardsRoot '.tooling/android-sdk/platform-tools/adb.exe'
$cardsEvidence = Join-Path $cardsRoot 'entregas/evidencias-0.1.20'
$cardsClasses = @('FullBleedCardsTest', 'ImpactoInteractionTest', 'ApprovedCombatLayoutTest', 'PortraitAndAlignmentTest',
    'DirectTargetInteractionTest', 'BattlefieldInteractionTest', 'PaintedMaterialsTest',
    'WorldVisualThemeTest', 'BattleCoopPlaybackTest', 'GameplayClarityTest', 'FinishLayoutTest') |
    ForEach-Object { "br.com.ressonancia.prototype.ui.$_" }
if ($CardsOnly) { $cardsClasses = @('br.com.ressonancia.prototype.ui.FullBleedCardsTest','br.com.ressonancia.prototype.ui.ImpactoInteractionTest','br.com.ressonancia.prototype.ui.ApprovedCombatLayoutTest') }
if ($FinalRail) { $cardsClasses = @('FullBleedCardsTest','ApprovedCombatLayoutTest','PortraitAndAlignmentTest','PaintedMaterialsTest') |
    ForEach-Object { "br.com.ressonancia.prototype.ui.$_" } }
New-Item -ItemType Directory -Path (Join-Path $cardsEvidence 'verificacao') -Force | Out-Null

function Invoke-CardsCheck($Label, $Pixels, $Density, $Font) {
    & $cardsAdb -s emulator-5554 shell wm size $Pixels
    & $cardsAdb -s emulator-5554 shell wm density $Density
    & $cardsAdb -s emulator-5554 shell settings put system font_scale $Font
    $suffix = if ($CardsOnly) { '-cards' } elseif ($FinalRail) { '-final-rail' } else { '' }
    $log = Join-Path $cardsEvidence "verificacao/android-$Label$suffix.log"
    & $cardsAdb -s emulator-5554 shell am instrument -w -r -e class ($cardsClasses -join ',') `
        br.com.ressonancia.prototype.test/androidx.test.runner.AndroidJUnitRunner *> $log
    $result = Get-Content -LiteralPath $log -Raw
    if ($result -notmatch 'OK \((\d+) tests?\)') {
        Get-Content -LiteralPath $log -Tail 90
        throw "Testes Android falharam em $Label"
    }
    $passed = $Matches[1]
    $folder = Join-Path $cardsEvidence $Label
    New-Item -ItemType Directory -Path $folder -Force | Out-Null
    foreach ($artifact in @('cards-c-evidence', 'impacto-evidence', 'approved-evidence', 'portrait-evidence', 'painted-evidence', 'world-evidence', 'finish-evidence')) {
        & $cardsAdb -s emulator-5554 pull "/sdcard/Android/data/br.com.ressonancia.prototype/files/$artifact" $folder *> $null
    }
    Write-Output "$Label aprovado: $passed testes"
}

try {
    if ('360dp' -in $Only) { Invoke-CardsCheck '360dp' '720x1280' 320 '1.0' }
    if ('320dp' -in $Only) { Invoke-CardsCheck '320dp' '720x1440' 360 '1.0' }
    if ('414dp' -in $Only) { Invoke-CardsCheck '414dp' '828x1472' 320 '1.0' }
    if ('320dp-font130' -in $Only) { Invoke-CardsCheck '320dp-font130' '720x1440' 360 '1.3' }
} finally {
    & $cardsAdb -s emulator-5554 shell settings put system font_scale 1.0
    & $cardsAdb -s emulator-5554 shell wm size 828x1472
    & $cardsAdb -s emulator-5554 shell wm density 320
}


# Roda os scripts do plugin Floorplan sobre android/, contornando o limite de profundidade de pastas.
#
# Fora de um repositório git o scanner do plugin só desce 8 pastas, e o Kotlin do app fica na 9ª
# (app/src/main/kotlin/br/com/ressonancia/prototype/ui/...). Este script copia a skill instalada
# para .tooling/floorplan-skill/<versão>, sobe o limite para 14 e roda o comando pedido de lá.
#
# Uso (da raiz do projeto):
#   .\scripts\floorplan.ps1 refresh        # re-scan, carrega descrições, rebuild e lista o que falta
#   .\scripts\floorplan.ps1 describe       # worksheets só para arquivos novos ou marcados para revisão
#   .\scripts\floorplan.ps1 recent         # lista o que mudou, para escrever recent-work.json
#   .\scripts\floorplan.ps1 build
#   .\scripts\floorplan.ps1 open [--no-open]
#   .\scripts\floorplan.ps1 status
param(
    [Parameter(Mandatory = $true, Position = 0)]
    [ValidateSet('scan', 'build', 'describe', 'recent', 'refresh', 'open', 'status')]
    [string]$Command,
    [Parameter(ValueFromRemainingArguments = $true)]
    [string[]]$Rest
)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$cache = Join-Path $env:USERPROFILE '.claude\plugins\cache\floorplan\floorplan'
if (-not (Test-Path $cache)) {
    throw "Plugin Floorplan não instalado. Instale com: claude plugin marketplace add haydenschmitty/floorplan; claude plugin install floorplan@floorplan"
}
$installed = Get-ChildItem $cache -Directory |
    Where-Object { Test-Path (Join-Path $_.FullName 'skills\floorplan\SKILL.md') } |
    Sort-Object { try { [version]$_.Name } catch { [version]'0.0' } } |
    Select-Object -Last 1
if (-not $installed) { throw "Nenhuma versão da skill Floorplan encontrada em $cache" }

$skill = Join-Path $root ".tooling\floorplan-skill\$($installed.Name)"
if (-not (Test-Path (Join-Path $skill 'SKILL.md'))) {
    New-Item -ItemType Directory -Force (Split-Path $skill) | Out-Null
    Copy-Item (Join-Path $installed.FullName 'skills\floorplan') $skill -Recurse -Force
    $common = Join-Path $skill 'scripts\lib\common.mjs'
    $text = Get-Content $common -Raw
    if ($text -notmatch 'if \(depth > 8\) return;') {
        Write-Warning "A versão $($installed.Name) do Floorplan mudou o limite de profundidade; confira scripts\lib\common.mjs. Seguindo sem o ajuste."
    } else {
        $text.Replace('if (depth > 8) return;', 'if (depth > 14) return;') | Set-Content $common -NoNewline -Encoding utf8
    }
}

Push-Location $root
try {
    & node (Join-Path $skill "scripts\$Command.mjs") 'android' @Rest
    exit $LASTEXITCODE
} finally {
    Pop-Location
}

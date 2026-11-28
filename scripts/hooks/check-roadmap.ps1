# Hook de fim de turno do Claude Code (Stop): não deixa encerrar com o roadmap ou o mapa atrás do código.
#
# Bloqueia uma vez quando algum arquivo em android/{core,app,server}/src é mais novo que docs/ROADMAP.md
# ou que android/floorplan/graph.json, e diz o que atualizar. Na segunda tentativa do mesmo turno
# (stop_hook_active = true) libera, para nunca prender a sessão em laço.
#
# Etapa em andamento com trabalhadores editando o código: crie .claude/roadmap-hold (uma linha com o motivo).
# Enquanto ele tiver menos de 12 h, o hook só avisa, sem bloquear. Apague-o ao fechar a etapa.
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.UTF8Encoding]::new($false)
$root = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)

$payload = $null
try { $payload = [Console]::In.ReadToEnd() | ConvertFrom-Json } catch { }
if ($payload -and $payload.stop_hook_active) { exit 0 }

$sources = foreach ($module in 'core', 'app', 'server') {
    $dir = Join-Path $root "android\$module\src"
    if (Test-Path $dir) { Get-ChildItem $dir -Recurse -File }
}
$newest = $sources | Sort-Object LastWriteTimeUtc -Descending | Select-Object -First 1
if (-not $newest) { exit 0 }

$late = @()
$roadmap = Join-Path $root 'docs\ROADMAP.md'
if (-not (Test-Path $roadmap) -or (Get-Item $roadmap).LastWriteTimeUtc -lt $newest.LastWriteTimeUtc) {
    $late += 'docs/ROADMAP.md (estado da etapa, testes executados, pendências e decisões; no mínimo a linha "Última atualização")'
}
$graph = Join-Path $root 'android\floorplan\graph.json'
if ((Test-Path (Split-Path $graph)) -and (-not (Test-Path $graph) -or (Get-Item $graph).LastWriteTimeUtc -lt $newest.LastWriteTimeUtc)) {
    $late += 'o mapa Floorplan: rode .\scripts\floorplan.ps1 refresh, descreva os arquivos novos ou marcados (describe), reescreva android/floorplan/recent-work.json com o que mudou e rode build'
}
if (-not $late) { exit 0 }

$changed = $newest.FullName.Substring($root.Length + 1).Replace('\', '/')
$reason = "O código mudou (mais recente: $changed) e ainda falta atualizar: " + ($late -join '; ') +
    '. Regra em AGENTS.md, seção "Roadmap e mapa". Se a mudança não altera nada no roadmap, atualize só a data.'

$hold = Join-Path $root '.claude\roadmap-hold'
if ((Test-Path $hold) -and ((Get-Date) - (Get-Item $hold).LastWriteTime).TotalHours -lt 12) {
    $why = (Get-Content $hold -TotalCount 1)
    @{ systemMessage = "Roadmap e mapa em pausa ($why). Ao fechar a etapa: $reason" } | ConvertTo-Json -Compress
    exit 0
}
@{ decision = 'block'; reason = $reason } | ConvertTo-Json -Compress
exit 0

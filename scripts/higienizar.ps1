# Higiene da pasta: apaga o que é regenerável ou obsoleto, sem tocar em código, docs ou ferramentas.
# Uso: .\scripts\higienizar.ps1            (mostra o que seria apagado)
#      .\scripts\higienizar.ps1 -Aplicar   (apaga)
# Parâmetros: -DiasTooling (padrão 14), -ManterEvidencias (padrão 2 versões mais recentes).
param([switch]$Aplicar, [int]$DiasTooling = 14, [int]$ManterEvidencias = 2)
$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)

# Ferramentas necessárias para compilar/jogar: nunca apagar.
$manter = 'android-sdk','jdk-21.0.12.1+1','gradle-8.11.1','gradle-user','emulator36','android-user','tts-libs','floorplan-skill','android-commandline-unpacked'

$alvos = @()
# 1) Saídas de build (regeneráveis)
$alvos += 'android\build','android\app\build','android\core\build','android\server\build','android\.gradle','android\.kotlin' | ? { Test-Path $_ }
# 2) Backups temporários de etapa
$alvos += Get-ChildItem .work-backups -Force -ErrorAction SilentlyContinue | % FullName
# 3) Pastas de trabalho em .tooling sem uso recente (exceto ferramentas)
$corte = (Get-Date).AddDays(-$DiasTooling)
$alvos += Get-ChildItem .tooling -Force -ErrorAction SilentlyContinue |
  ? { $_.Name -notin $manter -and $_.LastWriteTime -lt $corte } | % FullName
# 4) scratch
$alvos += Get-ChildItem scratch -Force -ErrorAction SilentlyContinue | % FullName

$total = 0
foreach ($a in $alvos) {
  $s = (Get-ChildItem $a -Recurse -Force -File -ErrorAction SilentlyContinue | Measure-Object Length -Sum).Sum
  $total += $s
  '{0,9:N1} MB  {1}' -f ($s/1MB), $a
  if ($Aplicar) { Remove-Item $a -Recurse -Force -ErrorAction SilentlyContinue }
}

# 5) Binários ignorados pelo git em evidências antigas (os .md versionados ficam)
$ev = Get-ChildItem entregas -Directory | ? { $_.Name -like 'evidencias-*' } |
  Sort-Object { try { [version]($_.Name -replace '^evidencias-(\d+\.\d+(\.\d+)?).*','$1') } catch { [version]'0.0' } } -Descending |
  Select-Object -Skip $ManterEvidencias
foreach ($d in $ev) {
  if ($Aplicar) { git clean -fdXq -- $d.FullName } else { git clean -fdXn -- $d.FullName | Select-Object -First 3 }
}
if ($ev) { 'Evidências antigas (somente ignorados pelo git): ' + (($ev | % Name) -join ', ') }
'Total ~{0:N1} GB {1}' -f ($total/1GB), $(if ($Aplicar) { 'apagados' } else { '(simulação; use -Aplicar)' })

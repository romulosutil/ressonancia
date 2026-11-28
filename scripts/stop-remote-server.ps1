param([string]$DataDirectory)
$ErrorActionPreference = 'Stop'
$remoteRoot = Split-Path $PSScriptRoot -Parent
if (-not $DataDirectory) { $DataDirectory = Join-Path $remoteRoot '.tooling/remote-data' }
$remotePidFile = Join-Path ([IO.Path]::GetFullPath($DataDirectory)) 'server.pid'
if (-not (Test-Path -LiteralPath $remotePidFile)) { throw 'Não há PID registrado neste diretório.' }
$remoteServerPid = [int](Get-Content -LiteralPath $remotePidFile -Raw)
$remoteProcess = Get-CimInstance Win32_Process -Filter "ProcessId = $remoteServerPid"
if (-not $remoteProcess) { Write-Output 'Servidor já está parado.'; return }
if (-not ($remoteProcess.CommandLine.Contains('br.com.ressonancia.server.RemoteServerKt') -and $remoteProcess.CommandLine.Contains($remoteRoot))) {
    throw 'O PID não corresponde ao servidor deste projeto. Nenhum processo foi encerrado.'
}
Stop-Process -Id $remoteServerPid
Write-Output 'Servidor parado. Salas persistidas foram mantidas.'

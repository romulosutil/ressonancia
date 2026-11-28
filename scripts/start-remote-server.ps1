param(
    [ValidateRange(1,65535)][int]$Port = 18080,
    [string]$ListenAddress = '127.0.0.1',
    [string]$DataDirectory,
    [string]$DistributionDirectory
)
$ErrorActionPreference = 'Stop'
$remoteRoot = Split-Path $PSScriptRoot -Parent
$remoteDistribution = if ($DistributionDirectory) { [IO.Path]::GetFullPath($DistributionDirectory) } else { Join-Path $remoteRoot 'android/server/build/install/server' }
if (-not (Test-Path -LiteralPath (Join-Path $remoteDistribution 'lib/server.jar'))) {
    throw 'Compile o servidor primeiro: android/gradlew.bat -p android :server:installDist --offline'
}
$remoteJava = Join-Path $remoteRoot '.tooling/jdk-21.0.12.1+1/bin/java.exe'
if (-not (Test-Path -LiteralPath $remoteJava)) { $remoteJava = (Get-Command java -ErrorAction Stop).Source }
if (-not $DataDirectory) { $DataDirectory = Join-Path $remoteRoot '.tooling/remote-data' }
$remoteData = [IO.Path]::GetFullPath($DataDirectory)
New-Item -ItemType Directory -Path $remoteData -Force | Out-Null
$env:ROOM_DATA_DIR = $remoteData
$env:HOST = $ListenAddress
$env:PORT = [string]$Port
$remoteStdout = Join-Path $remoteData 'server-stdout.log'
$remoteStderr = Join-Path $remoteData 'server-stderr.log'
# A previous listener must not make a failed new process appear healthy or overwrite its PID.
$remoteProbe = [Net.Sockets.TcpClient]::new()
try {
    $remoteConnect = $remoteProbe.ConnectAsync('127.0.0.1', $Port)
    if ($remoteConnect.Wait(500) -and $remoteProbe.Connected) {
        throw "Porta $Port já está em uso. Pare a instância anterior antes de iniciar outra."
    }
} catch [AggregateException] {
    # Connection refused means the local port is available.
} finally { $remoteProbe.Dispose() }
$remoteProcess = Start-Process -FilePath $remoteJava -ArgumentList @('-cp', ('"' + (Join-Path $remoteDistribution 'lib/*') + '"'), 'br.com.ressonancia.server.RemoteServerKt') `
    -WorkingDirectory $remoteRoot -WindowStyle Hidden -PassThru -RedirectStandardOutput $remoteStdout -RedirectStandardError $remoteStderr
$remoteReady = $false
for ($remoteAttempt = 0; $remoteAttempt -lt 40; $remoteAttempt++) {
    if ($remoteProcess.HasExited) { throw "Servidor encerrou ao iniciar. Consulte $remoteStderr" }
    try {
        $remoteHealth = Invoke-RestMethod -Uri "http://127.0.0.1:$Port/health" -TimeoutSec 1
        if ($remoteHealth.status -eq 'ok') { $remoteReady = $true; break }
    } catch { Start-Sleep -Milliseconds 150 }
}
if (-not $remoteReady) { throw "Servidor não confirmou prontidão. Consulte $remoteStderr" }
$remoteProcess.Refresh()
if ($remoteProcess.HasExited) { throw "Servidor encerrou ao iniciar. Consulte $remoteStderr" }
$remoteProcess.Id | Set-Content -LiteralPath (Join-Path $remoteData 'server.pid')
Write-Output "Servidor iniciado (PID $($remoteProcess.Id)): http://${ListenAddress}:$Port"
Write-Output "Dados privados persistentes: $remoteData"
Write-Output "Emulador: http://10.0.2.2:$Port"
Write-Output 'Para dois celulares na mesma rede, use -ListenAddress 0.0.0.0 e o IP do computador no APK.'

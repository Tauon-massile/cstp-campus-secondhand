# CSTP one-click startup: MySQL (3306) -> backend (8080) -> frontend (5173)
# Usage:  powershell -ExecutionPolicy Bypass -File .\start.ps1
#         (PowerShell 7 optional: pwsh -ExecutionPolicy Bypass -File .\start.ps1)
# Compatible with Windows PowerShell 5.1 - no pwsh required.
# Each service runs in its own window; close that window to stop the service.

$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$serverDir = Join-Path $root 'cstp-server'
$webDir     = Join-Path $root 'cstp-web'

# 本机路径均可由环境变量覆盖；未设置时按常见位置探测，避免脚本写死个人目录。
$mysqlExe = if ($env:CSTP_MYSQL_EXE) { $env:CSTP_MYSQL_EXE } else { 'C:\Program Files\MySQL\MySQL Server 8.4\bin\mysqld.exe' }
$myIni    = if ($env:CSTP_MY_INI) { $env:CSTP_MY_INI } else { Join-Path $env:USERPROFILE 'dev\my.ini' }
$mvn      = if ($env:CSTP_MVN) { $env:CSTP_MVN } else { (Get-Command mvn -ErrorAction SilentlyContinue).Source }
$javaHome = if ($env:JAVA_HOME) { $env:JAVA_HOME } else { 'C:\Program Files\Microsoft\jdk-17' }
if (-not $mvn) { Write-Warning 'Maven not found; set CSTP_MVN to mvn.cmd path.'; $mvn = 'mvn' }

function Test-Port($port) {
    return [bool](Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue)
}

# 1. MySQL (3306)
if (Test-Port 3306) {
    Write-Host '[MySQL] port 3306 already listening.'
} else {
    Write-Host '[MySQL] starting ...'
    $mysqlArgs = @('--console')
    if ($myIni -and (Test-Path -LiteralPath $myIni)) { $mysqlArgs = @("--defaults-file=`"$myIni`"", '--console') }
    Start-Process -FilePath $mysqlExe -ArgumentList $mysqlArgs
    for ($i = 0; $i -lt 30; $i++) { Start-Sleep -Seconds 2; if (Test-Port 3306) { break } }
}
if (-not (Test-Port 3306)) { Write-Warning 'MySQL not ready on 3306; continue anyway.' }

# 2. Backend (8080)
$env:JAVA_HOME = $javaHome
if (Test-Port 8080) {
    Write-Host '[Backend] port 8080 already listening.'
} else {
    Write-Host '[Backend] starting (first build may take a while) ...'
    $backendCmd = "`$env:JAVA_HOME='$javaHome'; & '$mvn' spring-boot:run"
    Start-Process -FilePath 'powershell' -WorkingDirectory $serverDir `
        -ArgumentList @('-NoExit', '-Command', $backendCmd)
}

# Wait for backend health check
Write-Host '[Backend] waiting for health check ...'
$ready = $false
for ($i = 0; $i -lt 45; $i++) {
    Start-Sleep -Seconds 2
    try {
        $resp = Invoke-RestMethod -TimeoutSec 2 'http://localhost:8080/api/health'
        if ($resp.code -eq 0) {
            Write-Host "[Backend] healthy, dbName=$($resp.data.dbName)"
            $ready = $true
            break
        }
    } catch { }
}
if (-not $ready) { Write-Warning 'Backend health check timed out; check the backend window.' }

# 3. Frontend (5173)
if (Test-Port 5173) {
    Write-Host '[Frontend] port 5173 already listening.'
} else {
    Write-Host '[Frontend] starting ...'
    Start-Process -FilePath 'powershell' -WorkingDirectory $webDir `
        -ArgumentList @('-NoExit', '-Command', 'npm run dev -- --host 0.0.0.0')
}

for ($i = 0; $i -lt 15; $i++) { Start-Sleep -Seconds 1; if (Test-Port 5173) { break } }
if (Test-Port 5173) {
    Start-Process 'http://localhost:5173'
    Write-Host 'Done. App: http://localhost:5173'
} else {
    Write-Warning 'Frontend not ready on 5173; check the frontend window.'
}

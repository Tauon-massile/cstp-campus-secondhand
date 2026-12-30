# CSTP shutdown: stop frontend (5173), backend (8080), then MySQL (3306)
# Usage:  powershell -ExecutionPolicy Bypass -File .\stop.ps1
#         (PowerShell 7 optional: pwsh -ExecutionPolicy Bypass -File .\stop.ps1)
# Compatible with Windows PowerShell 5.1 - no pwsh required.

function Test-Port($port) {
    return [bool](Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue)
}

function Stop-Port($port, $label) {
    $conns = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
    if (-not $conns) { Write-Host "[$label] port $port not running."; return }
    foreach ($c in $conns) {
        try {
            Stop-Process -Id $c.OwningProcess -Force -ErrorAction Stop
            Write-Host "[$label] stopped PID $($c.OwningProcess) on port $port."
        } catch {
            Write-Warning "[$label] could not stop PID $($c.OwningProcess): $($_.Exception.Message)"
        }
    }
}

# 1. Frontend
Stop-Port 5173 'Frontend'

# 2. Backend
Stop-Port 8080 'Backend'

# 3. MySQL: graceful shutdown first; fall back to killing the listener
# 口令不写死在脚本里：设置环境变量 CSTP_DB_PASSWORD 后才会走 mysqladmin 优雅关闭，
#   例如：$env:CSTP_DB_PASSWORD="你的口令"; .\stop.ps1
# 未设置时直接结束监听进程（可能影响 InnoDB 一致性，正式环境请务必用优雅关闭）。
$mysqlAdmin = if ($env:CSTP_MYSQLADMIN) { $env:CSTP_MYSQLADMIN } else { 'C:\Program Files\MySQL\MySQL Server 8.4\bin\mysqladmin.exe' }
if (Test-Port 3306) {
    if ((Test-Path $mysqlAdmin) -and $env:CSTP_DB_PASSWORD) {
        try {
            & $mysqlAdmin -uroot "-p$($env:CSTP_DB_PASSWORD)" shutdown
            Start-Sleep -Seconds 3
        } catch { }
    } elseif (-not $env:CSTP_DB_PASSWORD) {
        Write-Host '[MySQL] CSTP_DB_PASSWORD not set; skipping graceful shutdown.'
    }
    if (Test-Port 3306) { Stop-Port 3306 'MySQL' } else { Write-Host '[MySQL] shutdown complete.' }
} else {
    Write-Host '[MySQL] port 3306 not running.'
}

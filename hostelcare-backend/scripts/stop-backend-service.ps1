$ErrorActionPreference = 'SilentlyContinue'
$BackendRoot = Split-Path -Parent $PSScriptRoot
$PidFile = Join-Path $BackendRoot 'logs\service.pid'

$stopped = $false
if (Test-Path $PidFile) {
    $rawPid = (Get-Content $PidFile -ErrorAction SilentlyContinue | Select-Object -First 1)
    $parsedPid = 0
    if ([int]::TryParse($rawPid, [ref]$parsedPid) -and $parsedPid -gt 0) {
        $proc = Get-Process -Id $parsedPid -ErrorAction SilentlyContinue
        if ($proc -and $proc.ProcessName -eq 'node') {
            Stop-Process -Id $parsedPid -Force
            Write-Output "Stopped HostelCare background service (PID: $parsedPid)"
            $stopped = $true
        }
    }
    Remove-Item $PidFile -Force -ErrorAction SilentlyContinue
}

# Also clean up any detached node dist/server.js running out of this backend folder
$procs = Get-CimInstance Win32_Process -Filter "Name = 'node.exe'" | Where-Object {
    $_.CommandLine -like "*hostelcare-backend*" -and $_.CommandLine -like "*dist/server.js*"
}
foreach ($p in $procs) {
    Stop-Process -Id $p.ProcessId -Force
    Write-Output "Stopped HostelCare node process (PID: $($p.ProcessId))"
    $stopped = $true
}

if (-not $stopped) {
    Write-Output "No HostelCare background service process was running."
}

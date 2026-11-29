param(
    [int]$Port = 3000,
    [int]$WaitSeconds = 20
)

$ErrorActionPreference = 'Stop'
$BackendRoot = Split-Path -Parent $PSScriptRoot
$LogDir = Join-Path $BackendRoot 'logs'
$OutLog = Join-Path $LogDir 'service.log'
$ErrLog = Join-Path $LogDir 'service-error.log'
$PidFile = Join-Path $LogDir 'service.pid'
$ServerEntry = Join-Path $BackendRoot 'dist\server.js'
$HealthUrl = "http://127.0.0.1:$Port/api/v1/health"

function Test-BackendHealth {
    param([string]$Url)
    try {
        $resp = Invoke-WebRequest -Uri $Url -TimeoutSec 2 -UseBasicParsing -ErrorAction Stop
        return ($resp.StatusCode -eq 200)
    } catch {
        return $false
    }
}

if (Test-BackendHealth -Url $HealthUrl) {
    Write-Output "HostelCare backend is already running on $HealthUrl"
    exit 0
}

if (-not (Test-Path $LogDir)) {
    New-Item -ItemType Directory -Path $LogDir -Force | Out-Null
}

# Rotate logs larger than 5 MB
foreach ($logPath in @($OutLog, $ErrLog)) {
    if ((Test-Path $logPath) -and ((Get-Item $logPath).Length -gt 5MB)) {
        Move-Item -Path $logPath -Destination "$logPath.bak" -Force
    }
}

if (-not (Test-Path $ServerEntry)) {
    Push-Location $BackendRoot
    try {
        & npm.cmd run build | Out-Null
    } finally {
        Pop-Location
    }
}

$NodeCmd = Get-Command node.exe -ErrorAction SilentlyContinue
$NodeExe = if ($NodeCmd) { $NodeCmd.Source } else { Join-Path $env:ProgramFiles 'nodejs\node.exe' }

if (-not (Test-Path $NodeExe)) {
    Write-Error "node.exe not found. Ensure Node.js is installed."
    exit 1
}

# Pass PORT override if caller specified a custom test port; otherwise .env PORT is used
$prevPort = $env:PORT
$env:PORT = "$Port"
try {
    $proc = Start-Process `
        -FilePath $NodeExe `
        -ArgumentList 'dist/server.js' `
        -WorkingDirectory $BackendRoot `
        -WindowStyle Hidden `
        -RedirectStandardOutput $OutLog `
        -RedirectStandardError $ErrLog `
        -PassThru
} finally {
    if ($null -eq $prevPort) {
        Remove-Item Env:PORT -ErrorAction SilentlyContinue
    } else {
        $env:PORT = $prevPort
    }
}

Set-Content -Path $PidFile -Value $proc.Id -Encoding ASCII

$deadline = (Get-Date).AddSeconds($WaitSeconds)
while ((Get-Date) -lt $deadline) {
    if ($proc.HasExited) {
        Write-Error "HostelCare backend exited early with code $($proc.ExitCode). Check $ErrLog"
        exit 1
    }
    if (Test-BackendHealth -Url $HealthUrl) {
        Write-Output "HostelCare backend started cleanly in background (PID: $($proc.Id), Port: $Port)"
        exit 0
    }
    Start-Sleep -Milliseconds 500
}

Write-Warning "HostelCare backend process (PID: $($proc.Id)) launched, waiting on $HealthUrl timed out. Check $OutLog"
exit 0

param(
    [string]$TaskName = 'HostelCareBackend'
)

$ErrorActionPreference = 'Stop'
$StartScript = Join-Path $PSScriptRoot 'start-backend-service.ps1'

if (-not (Test-Path $StartScript)) {
    Write-Error "Missing startup script: $StartScript"
    exit 1
}

$Action = New-ScheduledTaskAction `
    -Execute 'powershell.exe' `
    -Argument "-NoProfile -NonInteractive -WindowStyle Hidden -ExecutionPolicy Bypass -File `"$StartScript`""

$Trigger = New-ScheduledTaskTrigger -AtLogOn -User $env:USERNAME

$Settings = New-ScheduledTaskSettingsSet `
    -AllowStartIfOnBatteries `
    -DontStopIfGoingOnBatteries `
    -StartWhenAvailable `
    -ExecutionTimeLimit ([TimeSpan]::Zero) `
    -RestartCount 3 `
    -RestartInterval (New-TimeSpan -Minutes 1)

Register-ScheduledTask `
    -TaskName $TaskName `
    -Action $Action `
    -Trigger $Trigger `
    -Settings $Settings `
    -Description 'Automatically runs the HostelCare Node/Express backend in the background on Windows logon.' `
    -Force | Out-Null

Write-Output "Registered Windows Scheduled Task '$TaskName' (AtLogOn for $env:USERNAME)."

# Launch via Task Scheduler so node.exe runs in an independent OS process tree (won't die when terminals/Gradle exit)
try {
    Start-ScheduledTask -TaskName $TaskName
    $deadline = (Get-Date).AddSeconds(15)
    while ((Get-Date) -lt $deadline) {
        try {
            $resp = Invoke-WebRequest -Uri 'http://127.0.0.1:3000/api/v1/health' -TimeoutSec 2 -UseBasicParsing -ErrorAction Stop
            if ($resp.StatusCode -eq 200) {
                Write-Output "HostelCare backend is running via '$TaskName' on port 3000."
                exit 0
            }
        } catch {
            Start-Sleep -Milliseconds 500
        }
    }
} catch {
    & $StartScript
}

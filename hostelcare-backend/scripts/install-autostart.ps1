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

# Ensure the backend is running immediately
& $StartScript

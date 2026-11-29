param(
    [string]$TaskName = 'HostelCareBackend'
)

$ErrorActionPreference = 'SilentlyContinue'
$StopScript = Join-Path $PSScriptRoot 'stop-backend-service.ps1'

if (Get-ScheduledTask -TaskName $TaskName -ErrorAction SilentlyContinue) {
    Unregister-ScheduledTask -TaskName $TaskName -Confirm:$false
    Write-Output "Removed Windows Scheduled Task '$TaskName'."
} else {
    Write-Output "Scheduled Task '$TaskName' was not registered."
}

if (Test-Path $StopScript) {
    & $StopScript
}

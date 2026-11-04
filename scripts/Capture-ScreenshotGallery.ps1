[CmdletBinding()]
param(
    [string]$Serial,
    [ValidateSet('main', 'ringing', 'edit', 'blocked', 'listening', 'unlocked', 'survey', 'block-targets')]
    [string[]]$Scene = @('main', 'ringing', 'edit', 'blocked', 'listening', 'unlocked', 'survey', 'block-targets'),
    [ValidateSet('MissedReason', 'SleepTime', 'SleepQuality', 'ProductivityScore', 'GoalAchievement', 'NextGoal')]
    [string]$SurveyStep = 'SleepTime',
    [string]$OutputDirectory = (Join-Path $PSScriptRoot '..\captures\screenshots'),
    [ValidateRange(500, 10000)]
    [int]$RenderDelayMs = 1500
)

$ErrorActionPreference = 'Stop'
$adbCommand = Get-Command adb -ErrorAction SilentlyContinue
if (-not $adbCommand) {
    throw 'adb was not found. Add Android SDK platform-tools to PATH.'
}
$adbPath = $adbCommand.Source
$deviceArgs = @()
if ($Serial) { $deviceArgs = @('-s', $Serial) }

function Invoke-Adb {
    param([string[]]$Arguments)
    $result = & $adbPath @deviceArgs @Arguments 2>&1
    if ($LASTEXITCODE -ne 0) {
        throw "adb failed: $($result -join [Environment]::NewLine)"
    }
    return $result
}

$state = Invoke-Adb -Arguments @('get-state')
if (($state -join '').Trim() -ne 'device') {
    throw 'Start an emulator first. If multiple devices are connected, pass -Serial emulator-5554.'
}

# One-time device setup also enables automatic clocks when navigating the gallery manually.
Invoke-Adb -Arguments @('shell', 'settings', 'put', 'global', 'sysui_demo_allowed', '1') | Out-Null
Invoke-Adb -Arguments @('shell', 'pm', 'grant', 'lab.p4c.nextup', 'android.permission.DUMP') | Out-Null
Invoke-Adb -Arguments @('shell', 'pm', 'grant', 'lab.p4c.nextup', 'android.permission.WRITE_SECURE_SETTINGS') | Out-Null

New-Item -ItemType Directory -Path $OutputDirectory -Force | Out-Null
$outputPath = (Resolve-Path -LiteralPath $OutputDirectory).Path
$component = 'lab.p4c.nextup/lab.p4c.nextup.debug.screenshot.ScreenshotGalleryActivity'

foreach ($screen in $Scene) {
    # NEW_TASK | CLEAR_TASK prevents a previous screen's saved state overriding the extras.
    $launchArgs = @(
        'shell', 'am', 'start', '-W', '-f', '0x10008000',
        '-n', $component, '--es', 'screen', $screen,
        '--es', 'survey_step', $SurveyStep
    )
    $launchResult = Invoke-Adb -Arguments $launchArgs
    if (($launchResult -join "`n") -match 'Error:|Exception') {
        throw "Could not open gallery. Install app-debug.apk first. $($launchResult -join ' ')"
    }
    Start-Sleep -Milliseconds $RenderDelayMs

    # Reapply immediately before capture, after Activity transition cleanup has finished.
    $clockTime = switch ($screen) {
        'ringing' { '0730' }
        { $_ -in 'blocked', 'listening', 'unlocked' } { '0732' }
        'survey' { '2102' }
        default { '2035' }
    }
    Invoke-Adb -Arguments @('shell', 'settings', 'put', 'global', 'sysui_tuner_demo_on', '1') | Out-Null
    Invoke-Adb -Arguments @('shell', 'am', 'broadcast', '-a', 'com.android.systemui.demo', '--es', 'command', 'clock', '--es', 'hhmm', $clockTime) | Out-Null
    Start-Sleep -Milliseconds 250

    $fileName = if ($screen -eq 'survey') { "survey-$SurveyStep.png" } else { "$screen.png" }
    $remotePath = "/sdcard/nextup-gallery-$([Guid]::NewGuid().ToString('N')).png"
    try {
        # Pull a device-side file to avoid Windows PowerShell binary-redirection corruption.
        Invoke-Adb -Arguments @('shell', 'screencap', '-p', $remotePath) | Out-Null
        Invoke-Adb -Arguments @('pull', $remotePath, (Join-Path $outputPath $fileName)) | Out-Null
        Write-Host "Saved $fileName"
    } finally {
        Invoke-Adb -Arguments @('shell', 'rm', '-f', $remotePath) | Out-Null
    }
}

# Leave the device at the gallery menu, ready for manual screenshots.
Invoke-Adb -Arguments @('shell', 'am', 'start', '-W', '--activity-clear-top', '-n', $component) | Out-Null
Invoke-Adb -Arguments @('shell', 'settings', 'put', 'global', 'sysui_tuner_demo_on', '0') | Out-Null
Write-Host "Screenshots: $outputPath"

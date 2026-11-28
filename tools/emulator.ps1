# The Android SDK's adb and emulator, and the running emulator's serial: shared by the scripts in
# tools/ (dot-source it). The SDK is ANDROID_HOME's, or local.properties' sdk.dir.
$sdk = $env:ANDROID_HOME
if (-not $sdk) {
    $sdk = ((Get-Content "$PSScriptRoot\..\local.properties" | Select-String '^sdk.dir=') -replace '^sdk.dir=', '' -replace '\\:', ':').Trim()
}
$adb = Join-Path $sdk 'platform-tools\adb.exe'
$emulatorExe = Join-Path $sdk 'emulator\emulator.exe'

function Get-EmulatorSerial {
    (& $adb devices) -match '^emulator-\d+\s+device$' | ForEach-Object { ($_ -split '\s+')[0] } | Select-Object -First 1
}

# Whether the emulator [Serial] is still there for adb (get-state answers at once either way). Asked
# before reading its log after a run: adb's logcat waits for a device that's gone ("- waiting for
# device -"), and when the emulator died during a run (2026-11-17) the run's device log waited for
# it for hours, holding the lock. adb's shell commands fail at once instead.
function Test-Emulator([string]$Serial) {
    $Serial -and ((& $adb -s $Serial get-state 2>$null) -eq 'device')
}

# Asks the emulator [Serial] to quit, waits for its qemu processes to end, and stops them if
# they're still there [TimeoutSeconds] on (default: 60). [Ids] are the qemu PIDs recorded at
# startup; [Before] are the qemu PIDs that were already running before this emulator started,
# excluded from the name-based sweep that catches children missed by the PID diff (a child spawned
# after the snapshot). The sweep assumes no second emulator is started between [Before] and the
# stop — the same assumption the PID diff itself makes. Only those: another emulator open at the
# time was stopped too, mid-write.

# Selects the qemu-system-* processes that belong to this run from [Candidates]: those in [Ids]
# (the recorded PIDs) and those whose PID is not in [Before] (children missed by the PID diff),
# provided [Ids] is non-empty (otherwise we have no evidence of which qemu is ours).
function Select-OurQemu {
    param([object[]]$Candidates, [int[]]$Ids, [int[]]$Before)
    $idsArr = @($Ids); $beforeArr = @($Before)
    $Candidates | Where-Object { $idsArr -contains $_.Id -or
        ($idsArr -and -not ($beforeArr -contains $_.Id)) }
}

function Stop-Emulator([string]$Serial, [int[]]$Ids, [int[]]$Before = @(), [int]$TimeoutSeconds = 60) {
    & $adb -s $Serial emu kill 2>$null | Out-Null
    function Running { Select-OurQemu (Get-Process -Name 'qemu-system-*' -ErrorAction SilentlyContinue) $Ids $Before }
    $until = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Running) -and (Get-Date) -lt $until) { Start-Sleep 2 }
    Running | Stop-Process -Force
}

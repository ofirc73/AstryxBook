# The Android SDK's adb and emulator, the running emulator's serial, Git's bash, the GitHub repository
# and the debug app's package: shared by the scripts in tools/ (dot-source it). The SDK is
# ANDROID_HOME's, or local.properties' sdk.dir.
$ghRepo = 'ofirc73/AstryxBook'
$debugApp = 'com.astryx.book.test' # the debug build, the one the tests and live checks run
$sdk = $env:ANDROID_HOME
if (-not $sdk) {
    $sdk = ((Get-Content "$PSScriptRoot\..\local.properties" | Select-String '^sdk.dir=') -replace '^sdk.dir=', '' -replace '\\:', ':').Trim()
}
$adb = Join-Path $sdk 'platform-tools\adb.exe'
$emulatorExe = Join-Path $sdk 'emulator\emulator.exe'
# Git's own bash, for the scripts in .github/scripts (a plain `bash` can be WSL's). Found from git's
# exec path (<Git>/mingw64/libexec/git-core, or ucrt64): the git.exe first on PATH can be Git's
# cmd\ one or its ucrt64\bin\ one.
$gitBash = Join-Path (Split-Path (Split-Path (Split-Path (git --exec-path)))) 'bin\bash.exe'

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
# provided [Ids] is non-empty (otherwise we have no evidence of which qemu is ours). No qemu left
# comes as a null candidate (Get-Process finding none), which isn't one: passed on, Stop-Process
# failed on it ("Cannot bind argument to parameter 'InputObject' because it is null", 2026-12-11).
function Select-OurQemu {
    param([object[]]$Candidates, [int[]]$Ids, [int[]]$Before)
    $idsArr = @($Ids); $beforeArr = @($Before)
    $Candidates | Where-Object { $_ -and ($idsArr -contains $_.Id -or
        ($idsArr -and -not ($beforeArr -contains $_.Id))) }
}

# Ties the processes [Ids] to this PowerShell process: Windows ends them when it ends, however it
# ends (a Windows job, kill-on-close, its handle held only here and never inherited). Stop-Emulator
# runs in the daily check's `finally`, which a run Windows ends never reaches: on 2026-11-30 the PC
# was in standby, the run stalled, the scheduled task's 2-hour limit ended it, and its emulator
# ran on until the PC woke. The emulator's own launcher and its qemu are both added (a qemu it
# started before the launcher was added isn't in the job by inheritance).
function Add-ToRunJob([int[]]$Ids) {
    if (-not $Ids) { return }
    if (-not ('AstryxRunJob' -as [type])) {
        Add-Type -TypeDefinition @'
using System;
using System.Runtime.InteropServices;
public static class AstryxRunJob {
    [StructLayout(LayoutKind.Sequential)] struct Basic {
        public long PerProcessUserTimeLimit, PerJobUserTimeLimit; public uint LimitFlags;
        public UIntPtr MinimumWorkingSetSize, MaximumWorkingSetSize; public uint ActiveProcessLimit;
        public UIntPtr Affinity; public uint PriorityClass, SchedulingClass;
    }
    [StructLayout(LayoutKind.Sequential)] struct Extended {
        public Basic BasicLimitInformation;
        public ulong ReadOperationCount, WriteOperationCount, OtherOperationCount, ReadTransferCount, WriteTransferCount, OtherTransferCount;
        public UIntPtr ProcessMemoryLimit, JobMemoryLimit, PeakProcessMemoryUsed, PeakJobMemoryUsed;
    }
    [DllImport("kernel32.dll", SetLastError = true)] static extern IntPtr CreateJobObject(IntPtr attributes, string name);
    [DllImport("kernel32.dll", SetLastError = true)] static extern bool SetInformationJobObject(IntPtr job, int infoClass, ref Extended info, int length);
    [DllImport("kernel32.dll", SetLastError = true)] static extern bool AssignProcessToJobObject(IntPtr job, IntPtr process);
    static IntPtr job = IntPtr.Zero;
    public static void Add(IntPtr process) {
        if (job == IntPtr.Zero) {
            IntPtr created = CreateJobObject(IntPtr.Zero, null);
            if (created == IntPtr.Zero) throw new System.ComponentModel.Win32Exception();
            Extended info = new Extended();
            info.BasicLimitInformation.LimitFlags = 0x2000; // JOB_OBJECT_LIMIT_KILL_ON_JOB_CLOSE
            if (!SetInformationJobObject(created, 9, ref info, Marshal.SizeOf(typeof(Extended)))) throw new System.ComponentModel.Win32Exception();
            job = created;
        }
        if (!AssignProcessToJobObject(job, process)) throw new System.ComponentModel.Win32Exception();
    }
}
'@
    }
    foreach ($process in @(Get-Process -Id $Ids -ErrorAction SilentlyContinue)) { [AstryxRunJob]::Add($process.Handle) }
}

# Turns the Play Store on the emulator (ANDROID_SERIAL's) off, or back [On]. A cold-booted emulator's
# Play Store updates apps a few minutes in, and an update of Android System WebView force-stops
# every app that uses it, the app under test included: the test run ended "Process crashed"
# (2026-12-08; issue 340, 2026-12-20). Off only while the checks run, so WebView still updates
# between runs, as phones' does. A Play Store adb couldn't turn is said, not thrown: no reason to
# stop a run.
function Set-PlayStore([bool]$On) {
    $verb = if ($On) { 'enable' } else { 'disable-user' }
    $said = & $adb shell pm $verb --user 0 com.android.vending 2>&1
    if ($LASTEXITCODE -ne 0) { Write-Host "Couldn't turn the Play Store $(if ($On) { 'on' } else { 'off' }): $(@($said)[0..1] -join ' ')" }
}

function Stop-Emulator([string]$Serial, [int[]]$Ids, [int[]]$Before = @(), [int]$TimeoutSeconds = 60) {
    # Without a serial (adb never saw it boot) there's nothing to ask: its qemu is stopped at once.
    if ($Serial) { & $adb -s $Serial emu kill 2>$null | Out-Null } else { $TimeoutSeconds = 0 }
    function Running { Select-OurQemu (Get-Process -Name 'qemu-system-*' -ErrorAction SilentlyContinue) $Ids $Before }
    $until = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Running) -and (Get-Date) -lt $until) { Start-Sleep 2 }
    Running | Stop-Process -Force
}

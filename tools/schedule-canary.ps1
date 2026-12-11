<#
.SYNOPSIS
  Registers the daily live Facebook check on this PC: a Windows scheduled task, "Astryxbook daily
  Facebook check", that runs tools/canary.ps1 every day (-Remove takes it off): main's newest copy,
  from the check's worktree (../astryx-canary, -FromMain), whatever branch this checkout is on.

.DESCRIPTION
  The check runs on this PC's emulator, where the debug app is logged in to the test account
  (log in by hand once): no cookies to copy, so nothing to renew. GitHub's emulators replayed that
  login's cookies from a new machine each run, and Facebook ended the session every few days.
  The task runs while you're logged on, hidden. It starts at every logon and unlock and at
  $DailyFallback (canary-run.ps1), and the run (canary.ps1 -Daily) goes once a day, from $DailyFrom
  on: at the day's first logon or unlock, or at the fallback time on a day with none by then.
  Once started it runs on locked or asleep: this laptop's Modern Standby keeps the network (all
  checks passed in 13 minutes there, 2026-12-08), but after a night in it the emulator was starved
  (a 4:00 start, 2026-12-11). The task doesn't wake the PC (its wake came 46 minutes late,
  2026-12-04 to -07) and nothing keeps it awake; a PC switched off or hibernating at the fallback
  time runs it when it's back (StartWhenAvailable). A run takes about 15-25 minutes; it starts the
  emulator headless and stops it after (an emulator already running is used and left running).
  canary.ps1 reads $DailyFrom from main's copy as it runs; re-run this after changing the
  fallback time or the arguments.

.PARAMETER Chat
  The test account's chat for the Messages layer checks (canary.ps1 -Chat).
.PARAMETER Pin
  The emulator's screen lock PIN (canary.ps1 -Pin; without it, canary.ps1 reads
  $env:ASTRYX_EMULATOR_PIN when it runs).
.PARAMETER Remove
  Takes the task off.
#>
param(
    [string]$Chat = '',
    [string]$Pin = '',
    [switch]$Remove
)

$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\canary-run.ps1" # $DailyFrom, $DailyFallback, $CanaryTask, $CanaryRepo, $CanaryWorktree, $CanaryLogDir, Update-CanaryWorktree

if ($Remove) {
    Unregister-ScheduledTask -TaskName $CanaryTask -Confirm:$false
    Write-Host "Removed the task '$CanaryTask'"
    return
}

# Run from the check's own worktree, on main whatever branch this checkout is on, moved to the
# newest main by -FromMain before each run (Update-CanaryWorktree).
Write-Host "Moving $CanaryWorktree to main: $(Update-CanaryWorktree $CanaryRepo $CanaryWorktree)"
$canary = Join-Path $CanaryWorktree 'tools\canary.ps1'
$arguments = "-NoProfile -WindowStyle Hidden -File `"$canary`" -FromMain -Daily" +
    $(if ($Chat) { " -Chat `"$Chat`"" } else { '' }) +
    $(if ($Pin) { " -Pin `"$Pin`"" } else { '' })
$action = New-ScheduledTaskAction -Execute (Get-Command pwsh).Source -Argument $arguments -WorkingDirectory (Split-Path $canary -Parent)
# At each logon and unlock, and at the fallback time (canary.ps1 -Daily decides whether a start runs).
$user = "$env:USERDOMAIN\$env:USERNAME"
$unlockClass = Get-CimClass -Namespace ROOT\Microsoft\Windows\TaskScheduler -ClassName MSFT_TaskSessionStateChangeTrigger
$triggers = @(
    (New-ScheduledTaskTrigger -AtLogOn -User $user),
    (New-CimInstance -CimClass $unlockClass -ClientOnly -Property @{ StateChange = 8; UserId = $user }), # 8: session unlock
    (New-ScheduledTaskTrigger -Daily -At $DailyFallback)
)
$settings = New-ScheduledTaskSettingsSet -StartWhenAvailable -RunOnlyIfNetworkAvailable -MultipleInstances IgnoreNew `
    -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries -ExecutionTimeLimit (New-TimeSpan -Hours 2)
$principal = New-ScheduledTaskPrincipal -UserId $user -LogonType Interactive
Register-ScheduledTask -TaskName $CanaryTask -Action $action -Trigger $triggers -Settings $settings -Principal $principal `
    -Description 'Runs Astryxbook''s live checks against Facebook on the emulator and reports to GitHub (tools/canary.ps1).' -Force | Out-Null
Write-Host "Registered '$CanaryTask': at the first logon or unlock from $DailyFrom, else at $DailyFallback. Logs: $CanaryLogDir"
Write-Host "Run it now: Start-ScheduledTask -TaskName '$CanaryTask'"

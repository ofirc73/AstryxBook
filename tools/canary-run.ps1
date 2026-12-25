# What tools/canary.ps1 decides about a run, apart from the emulator, so it can be tried alone
# (dot-source this file and call the functions), and the daily check's settings it shares with
# tools/schedule-canary.ps1.

# The daily run goes at the first logon or unlock from $DailyFrom on (canary.ps1 -Daily runs no
# earlier, so a late night's unlock leaves it for the morning), or at $DailyFallback on a day with
# none by then (the scheduled task's own time). It started at 11:30 until 2026-12-10, then at 4:00:
# after hours of the PC's night-time Modern Standby the emulator was starved there (2026-12-11: Android's own apps
# froze and the app never started; a rerun's emulator never came up), where a daytime run in
# standby had passed (2026-12-08).
$DailyFrom = '04:00'
$DailyFallback = '11:30'
$CanaryTask = 'Astryxbook daily Facebook check' # the scheduled task's name
# This checkout, and the check's own worktree next to it (Update-CanaryWorktree), where the app is
# built and the scheduled task runs the script from. In that worktree's copy they're the same folder.
$CanaryRepo = (Resolve-Path "$PSScriptRoot\..").Path
$CanaryWorktree = Join-Path (Split-Path $CanaryRepo -Parent) 'astryx-canary'
# The runs' logs, their gaps and notes, the lock and the last daily run's day.
$CanaryLogDir = Join-Path $env:LOCALAPPDATA 'Astryxbook\canary'

# The daily check's scheduled task ends a run at 2 hours; a lock older than that (with a margin)
# was left by a run Windows ended, or by a shutdown mid-run.
$LockLimit = [TimeSpan]::FromMinutes(135)

# The process holding the daily check's lock file ("<process id> <time>"), or $null when no run
# holds it: no lock, the lock is this process's own ($self), or it's stale. A lock is stale when
# its process is gone, isn't PowerShell, started after the lock was written (Windows reused the
# id: this PC always runs several pwsh processes, the Claude sessions'), or the lock is older than
# a run can be. Before 2026-11-13 only the first two counted: a reused id skipped the check every
# day, and every session waited on an emulator nothing was using.
function Get-LockHolder([string]$Path, [int]$Self, [datetime]$Now = (Get-Date)) {
    if (-not (Test-Path $Path)) { return $null }
    $parts = (Get-Content $Path -Raw).Trim() -split '\s+'
    $held = 0
    if (-not [int]::TryParse($parts[0], [ref]$held) -or $held -eq $Self) { return $null }
    $since = [datetime]::MinValue
    if ($parts.Count -lt 2 -or -not [datetime]::TryParse($parts[1], [ref]$since)) { return $null }
    if ($Now - $since -gt $LockLimit) { return $null }
    $holder = Get-Process -Id $held -ErrorAction SilentlyContinue
    if (-not $holder -or $holder.ProcessName -notmatch '^(pwsh|powershell)$') { return $null }
    if ($holder.StartTime -gt $since) { return $null }
    return $holder
}

# Moves the daily check's worktree ([Worktree], ../astryx-canary, made from [Repo] when missing) to
# the newest origin/main, with [Repo]'s local.properties, and returns its commit. The check builds
# the app there, and the scheduled task runs the script from there (canary.ps1 -FromMain): it ran
# this checkout's copy, whatever branch was checked out, and a fix merged to main didn't run until
# that branch had it (2026-11-30).
function Update-CanaryWorktree([string]$Repo, [string]$Worktree) {
    git -C $Repo fetch -q origin main
    if ($LASTEXITCODE -ne 0) { throw "git fetch failed (exit $LASTEXITCODE)" }
    if (-not (Test-Path $Worktree)) { git -C $Repo worktree add -q --detach $Worktree origin/main }
    git -C $Worktree checkout -q --detach origin/main
    if ($LASTEXITCODE -ne 0) { throw "git checkout failed in $Worktree (exit $LASTEXITCODE)" }
    $properties = Join-Path $Repo 'local.properties'
    if ((Resolve-Path $Repo).Path -ne (Resolve-Path $Worktree).Path) { Copy-Item $properties $Worktree -Force }
    (git -C $Worktree rev-parse --short HEAD).Trim()
}

# The check a hung run was in: the last "started:" line the test runner wrote ($Lines, logcat's
# TestRunner lines), or "an unknown check" when the log no longer has one (the app's logging over
# the run can push it out of logcat's buffer). It used to index into nothing there and throw,
# before the app was stopped.
function Get-HungCheck([string[]]$Lines) {
    $last = $Lines | Select-String 'started: (.+)' | Select-Object -Last 1
    if ($last) { $last.Matches[0].Groups[1].Value.Trim() } else { 'an unknown check' }
}

# This run's gaps or notes ($Items, "[key] message") whose key every earlier run had too ($Earlier:
# each run's file of them as text, "" for a run with none). An empty file's text is $null, and its
# .Contains threw (2026-12-01: the first run with a gap after runs with none failed its GitHub report).
function Get-Repeated([string[]]$Items, [string[]]$Earlier) {
    $Items | Where-Object {
        $key = ($_ -split '\]')[0] + ']'
        @($Earlier | Where-Object { "$_".Contains($key) }).Count -eq @($Earlier).Count
    }
}

# Each kind of "[key] message" line the checks print ($Repeats: Prefix, Dir), this run's ($Lines,
# the output's lines) as its Items, kept in its Dir as <Stamp>.txt for the runs after it: only for a
# run where the checks ran ($Ran; a run that broke before them says nothing about them).
function Save-RunItems($Repeats, [string[]]$Lines, [string]$Stamp, [bool]$Ran) {
    foreach ($r in $Repeats) {
        $r.Items = @($Lines | Where-Object { $_.StartsWith($r.Prefix) } | ForEach-Object { $_.Substring($r.Prefix.Length) })
        if ($Ran) { Set-Content -Path (Join-Path $r.Dir "$Stamp.txt") -Value $r.Items }
    }
}

# For each kind with Runs-1 runs kept before this one (<Stamp>.txt): its Items every one of them had
# too, as Long (empty: none repeats, its issue closes). A kind with fewer runs kept says nothing yet.
function Get-RepeatedReports($Repeats, [string]$Stamp) {
    foreach ($r in $Repeats) {
        $earlier = @(Get-ChildItem $r.Dir -Filter *.txt | Where-Object Name -ne "$Stamp.txt" |
            Sort-Object Name -Descending | Select-Object -First ($r.Runs - 1))
        if ($earlier.Count -lt $r.Runs - 1) { continue }
        @{ Repeat = $r; Long = @(Get-Repeated $r.Items @($earlier | ForEach-Object { "$(Get-Content $_.FullName -Raw)" })) }
    }
}

# The minutes the PC spent in Modern Standby between [Start] and [End], from Windows's
# Kernel-Power events ($Events: TimeCreated and Id, 506 entering standby, 507 leaving it, in any
# order; the last one before [Start] says whether the run began in it). A run in standby runs the
# emulator starved: on 2026-12-02 the PC slept from 8:54 to 10:40, the checks took 34 minutes, not
# the usual 11-13, and five failed that passed again with the PC awake.
function Get-StandbyMinutes($Events, [datetime]$Start, [datetime]$End) {
    $sorted = @($Events | Where-Object { $_.Id -in 506, 507 } | Sort-Object TimeCreated)
    $before = $sorted | Where-Object { $_.TimeCreated -le $Start } | Select-Object -Last 1
    $asleepSince = if ($before -and $before.Id -eq 506) { $Start } else { $null }
    $minutes = 0.0
    foreach ($e in ($sorted | Where-Object { $_.TimeCreated -gt $Start -and $_.TimeCreated -lt $End })) {
        if ($e.Id -eq 506 -and -not $asleepSince) { $asleepSince = $e.TimeCreated }
        elseif ($e.Id -eq 507 -and $asleepSince) {
            $minutes += ($e.TimeCreated - $asleepSince).TotalMinutes
            $asleepSince = $null
        }
    }
    if ($asleepSince) { $minutes += ($End - $asleepSince).TotalMinutes }
    [int][Math]::Round($minutes)
}

# Whether the checks never started because the app's process didn't start in time ($Output, the
# test runner's text: "Process ProcessRecord{...} failed to attach"). On 2026-12-11 the 4:00 run
# cold-booted the emulator with the PC in Modern Standby: Android's own apps froze for the first
# minute after boot (Play services, the phone app, the media provider: ANRs, killed), and the debug
# app's process, started at 04:13, never attached. canary.ps1 runs the checks once more then.
function Test-AttachFailed([string]$Output) {
    $Output -match 'shortMsg=failed to attach'
}

# What a finished run's checks ($Output, the test runner's text) say failed, or '' when they
# passed: the failing checks and their messages, without stack traces (a crash's line follows the
# passed checks' dots, and the class's name when it crashed in the first check). Every check stops
# at once when the debug app has no Facebook login: one line says that instead of all of them
# (2026-12-04 to 12-07: the emulator's data was wiped, its login with it, and each day's issue
# listed every check).
function Get-ChecksFailure([string]$Output) {
    if ($Output -match 'OK \(\d+ tests?\)') { return '' }
    # Logged out, every check fails the same way: said once. Its login cookie gone at the start, or
    # a session Facebook ended, the cookie kept and its login page in the feed's place (2026-12-21:
    # all 64 checks listed, too long a text to report).
    if ($Output -match 'Not logged in to Facebook|Facebook session expired') {
        $counts = @($Output -split "`r?`n" | Where-Object { $_ -match '^Tests run:' }) -join "`n"
        return 'The debug app on the emulator is not logged in to Facebook (or Facebook ended its ' +
            'session), so the checks failed: log in to the test account in it again (its data may ' +
            'have been wiped: the screen lock PIN goes with it).' + $(if ($counts) { "`n$counts" } else { '' })
    }
    # A check's message is its exception's line: JUnit's assertEquals throws a ComparisonFailure (its
    # message was missing from the 2026-12-25 issue, the reel comments check's).
    $failure = ($Output -split "`r?`n" | Where-Object {
        $_ -match '^(\S+:)?\.*(Error in|\d+\) |[a-z][a-z0-9_]*(\.[A-Za-z0-9_$]+)+(Error|Exception|Failure)|Process crashed|INSTRUMENTATION_RESULT: shortMsg|Tests run:)'
    }) -join "`n"
    if ($failure) { $failure } else { 'No test result (see the log on the PC)' }
}

# [Text] cut at a line's end to at most [Max] characters, saying how many lines were left out:
# GitHub refuses an issue's text or comment over 65,536 characters (a run's failure list, every
# check failing with its message, came to 42,000 on 2026-12-21).
function Get-Shortened([string]$Text, [int]$Max) {
    if ($Text.Length -le $Max) { return $Text }
    $lines = $Text -split "`n"
    $kept = New-Object System.Text.StringBuilder
    $n = 0
    while ($n -lt $lines.Count -and $kept.Length + $lines[$n].Length + 1 -le $Max) {
        [void]$kept.Append($lines[$n]).Append("`n")
        $n++
    }
    "$kept... and $($lines.Count - $n) more lines (in the log on the PC)"
}

# Why the scheduled task's run (canary.ps1 -Daily) shouldn't start now, or $null to start it. The
# task starts at every logon and unlock and at $DailyFallback, and the run goes once a day, from
# [NotBefore] (a time of day): [LastRun] is the day of the last daily run (yyyy-MM-dd, '' for none).
# Once started it runs on locked or asleep: this laptop sleeps in Modern Standby (network connected)
# once its screen goes off, and a whole run there passed in 13 minutes (2026-12-08), but not after
# a night in it ($DailyFrom). Waiting for an unlock alone (2026-12-07) skipped days the user was
# away: the fallback time runs those.
function Get-DailySkipReason([datetime]$Now, [string]$NotBefore, [string]$LastRun) {
    if ($LastRun -eq $Now.ToString('yyyy-MM-dd')) { return 'it already ran today' }
    if ($Now.TimeOfDay -lt [timespan]::Parse($NotBefore)) { return "it's before $NotBefore" }
    return $null
}

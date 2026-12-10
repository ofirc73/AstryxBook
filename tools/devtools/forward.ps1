<#
.SYNOPSIS
  Forwards a local port to the debug app's WebView DevTools socket on the emulator, for
  tools/devtools/cdp.js.
.DESCRIPTION
  WebView's DevTools socket is named after the app's process id (webview_devtools_remote_<pid>), so
  it changes each time the app starts again. -NewProcess waits for a process other than the one
  running now: start a check first (am instrument starts the app again), then this, then attach.
  Check the daily run's lock before using the emulator (CLAUDE.md).
.EXAMPLE
  .\tools\devtools\forward.ps1; node tools\devtools\cdp.js eval 9333 "location.href"
#>
param(
    [int]$Port = 9333,
    [string]$Package = '', # the debug app ($debugApp) when not given
    [string]$Serial = 'emulator-5554',
    [switch]$NewProcess,
    [int]$TimeoutSeconds = 30
)
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\..\emulator.ps1" # $adb, $debugApp
if (-not $Package) { $Package = $debugApp }

function Get-AppPid { "$(& $adb -s $Serial shell pidof $Package 2>$null)".Trim() }

$old = Get-AppPid
$appPid = if ($NewProcess) { '' } else { $old }
$until = (Get-Date).AddSeconds($TimeoutSeconds)
while (-not $appPid) {
    if ((Get-Date) -gt $until) { throw "No $(if ($NewProcess) { 'new ' })$Package process within $TimeoutSeconds s" }
    Start-Sleep -Milliseconds 500
    $now = Get-AppPid
    if ($now -and $now -ne $old) { $appPid = $now }
}
& $adb -s $Serial forward "tcp:$Port" "localabstract:webview_devtools_remote_$appPid" | Out-Null
Write-Host "tcp:$Port -> $Package ($appPid)"

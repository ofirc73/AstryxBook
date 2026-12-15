#!/usr/bin/env bash
# The device's log after a failed test run, saved to $1: the app's and the test runner's lines, why
# a process ended (ActivityManager's kill reasons, lmkd, a native crash), and why one didn't start
# (the zygotes, which fork every app and WebView renderer, and Chromium's side of a renderer's
# start: on 2026-12-15 no process started for 12 minutes, and nothing in this log said why). Shared
# by ci.yml (a failed part's artifact) and tools/canary.ps1 (a failed daily check, kept on the PC).
# $ADB names adb when it isn't on PATH; ANDROID_SERIAL picks the device.
set -euo pipefail
"${ADB:-adb}" logcat -d -v time -s AstryxbookPiP:D Astryxbook:D TestRunner:I ActivityTaskManager:I \
  WindowManager:W AndroidRuntime:E ActivityManager:I lmkd:I DEBUG:F libc:F \
  Zygote:I ZygoteProcess:I WebViewZygote:I WebViewZygoteInit:I ChildZygoteInit:I \
  cr_ChildProcessConn:I cr_ChildConnAllocator:I cr_ChildProcLH:I cr_ChildProcLauncher:I chromium:W > "$1"

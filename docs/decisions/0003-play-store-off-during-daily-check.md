# 0003: The Play Store is off while the daily check runs

Date: 2026-12-20.

## Context

The daily check (`tools/canary.ps1`) cold-boots the emulator, and a few minutes in, the emulator's
Play Store updates apps. When the update is Android System WebView, Android force-stops every app
that uses it, the debug app under test included, and the test run ends "Process crashed" with no
exception of the app's. It happened on 2026-12-08 (seen afterwards in that run's device log) and on
2026-12-20 (issue 340: WebView updated about three minutes after the boot, in the third check). On
five other days that month, the Play Store updated other apps during the run with no harm. Until
now CLAUDE.md said only to rerun before chasing such a failure.

- Inherited from upstream: nothing. The daily check and its scripts are the fork's own.

## Decision

`canary.ps1` turns the emulator's Play Store off (`pm disable-user --user 0 com.android.vending`)
as soon as it has the device, and on again (`pm enable`) in its `finally`, before it stops the
emulator. The helper is `Set-PlayStore` in `tools/emulator.ps1`.

## Options considered

Proposed by Claude, decided by Ofir:

- (1) Turn the Play Store off for each run, in the script, and back on at its end. Chosen.
  Downside: a run Windows ends (it skips `finally`) leaves the Play Store off until the next run's
  end.
- (2) Turn off auto-update once, by hand, in the emulator's Play Store settings. Rejected. It needs
  no code, but WebView would stop updating and drift from the version phones have, and a wiped
  emulator would quietly lose the setting.

## Details chosen by Claude, not yet reviewed

- The end of every run turns the Play Store on, whether or not that run turned it off, so a run
  Windows ended is undone by the next one. A Play Store someone turned off by hand on this emulator
  would be turned on too.
- It's turned off right after the device is found, before the wait for another test run on the
  emulator, so a run that waits for half an hour is covered too.
- If adb can't turn it off or on, the run says so in its log and goes on: this isn't a reason to
  lose the day's check.
- Not done: having the report notice an `installPackageLI` kill and call the run interrupted rather
  than failed. It was mentioned as a possible addition, but Ofir chose only the pause.

## Attribution

- Decision: Ofir, choosing option (1) on 2026-12-20.
- Reasoning: proposed by Claude, as above. Ofir's own reason: none beyond Claude's recommendation,
  which he took as proposed (asked on 2026-12-20).

## Tried

On the `astryx_api36` emulator, 2026-12-20: `pm disable-user` and `pm enable` both work from adb's
shell (no root), and a failure exits 255. A turned-off Play Store isn't running, and can't be
started until it's turned on again. The emulator, cold-booted at 10:57, installed no update in the
nine minutes it stayed off, but none in the five minutes after it was turned back on either. WebView
had already updated in the morning's run, so that soak doesn't show the pause stopping an update.
The next runs with an update waiting will.

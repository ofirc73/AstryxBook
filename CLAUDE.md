# Astryxbook

Android wrapper around m.facebook.com (Kotlin, Jetpack Compose,
compose-webview-multiplatform, Media3). Package `com.eepiemi.materialbook`,
applicationId `com.astryx.book`. Fork-specific changes are documented in
`FORK_CHANGES.md` (upstream's own log is `CHANGE.md`); update it with every
user-visible change.

- **Packages (since 2026-10-28):** the fork's own Kotlin files live in `com.astryx.book.*`
  (`app/src/{main,test,androidTest}/java/com/astryx/book/…`, with the same sub-packages: `.utils`,
  `.ui.screens`, …); a new one goes there too. Only upstream's files (the 29 also in
  `upstream/main`, e.g. `MainActivity.kt`, `MaterialbookWV.kt`, `SettingsDataStore.kt`) stay in
  `com.eepiemi.materialbook.*`, and so does the Android `namespace` (`R`, `BuildConfig` and the
  manifest's relative class names come from it), so upstream merges don't conflict and
  `MainActivity` keeps its name (renamed, it would drop the launcher icon from users' home
  screens). A fork activity, service or receiver goes in the manifest by its full name (a
  relative `.Name` resolves to `com.eepiemi.materialbook`); a class something creates by
  reflection needs its keep rule under the new package. A class name saved on the device must
  survive a move: the Facebook notifications job is re-enqueued with `ExistingPeriodicWorkPolicy.UPDATE`,
  which rewrites the worker class WorkManager saved (tried on the emulator: a job saved by v1.36.4
  named `com.eepiemi…FacebookCountsWorker`, the update rewrote it, schedule kept). Paths below like
  `ui/screens/MessagesLayer.kt` are under whichever of the two packages holds the file.

## Build, install, test (Windows / PowerShell)

- Release build for a device: `.\gradlew.bat assembleRelease "-PversionNameOverride=99.99.N"`.
  The quotes are required in PowerShell. A plain local build is `versionCode`
  13, lower than the installed app, so `adb install -r` needs the override
  (bump N for each install).
- Debug builds install as a separate app (`com.astryx.book.test`). Use it
  for device checks when the phone has an official (release-key) build:
  a local release APK won't install over it. `connectedDebugAndroidTest`
  uninstalls that app when it finishes (losing its Facebook login), so run
  instrumented tests before or after a device session, not in the middle.
  To keep the app (and its login), install with `installDebug installDebugAndroidTest` and run
  `adb shell am instrument -w [-e class <fqcn>] com.astryx.book.test.test/androidx.test.runner.AndroidJUnitRunner`.
- `installDebug` installs on every connected device: with the phone plugged in too, set
  `ANDROID_SERIAL` (or use `adb -e`) so the debug app doesn't land on the user's phone.
- `.\gradlew.bat testDebugUnitTest` (use the variant task; `--tests` filtering
  doesn't work on plain `test`), `.\gradlew.bat connectedDebugAndroidTest`
  (needs a device), `.\gradlew.bat lintDebug`. CI (`ci.yml`) gates on
  `test`, `:app:lintDebug` and `connectedAndroidTest`. The instrumented tests run in six parts on
  six emulators (`instrumented-shard`, the runner's `numShards`/`shardIndex`; four until 2026-11-13,
  when a part's tests had grown to 5 to 6 minutes; the parts are split by hash, so a change in
  their number gives every test new neighbours in its process) next to the release
  APK's launch check (`release-launch`, the build job's APK); the required `instrumented-tests`
  check passes when all three do. A PR that changes only `*.md`, `docs/`, `LICENSE`, `tools/` or
  `.claude/` skips them all (`ci.yml`'s `changes` job; skipped, not passed, and a skipped required
  check doesn't block the merge; docs/decisions/0004). Gradle's build cache is kept between runs (`setup-gradle`,
  `--build-cache`), written only by main's release runs: entries from a by-hand `ci.yml` run on main
  (workflow "CI" in their key) were what every PR restored first, and once stale they doubled each
  test part's time (2026-10-27; found in the parts' "Build App and Test APKs" step). The emulator's
  AVD cache (`ci.yml`, `facebook-canary.yml`) is saved right after the AVD is made, never at a job's
  end: saved then, a release run's AVD kept v1.36.6 installed and every branch build failed to
  install as a downgrade (2026-10-30). A newer CI run for the same PR (a push, a reopen) cancels the older one; on
  `main` and inside `create-release.yml` nothing is cancelled. Run CI by hand on a branch with
  `gh workflow run ci.yml --ref <branch>`. CI's emulator (software drawing) now and then shows
  Android's "Pixel Launcher isn't responding" dialog over the app: it takes the tests' taps and is the
  window screen reads see, so a test failed only there with the app fine underneath (2026-11-12).
  `AppHarness.dismissNotResponding` presses its Wait before every tap and screen read and waits for
  one of the app's windows (a dialog of its own included) to be the active one; a new input path in
  the harness calls it too. Screen reads (`textShown`, `tapText`) look at the active window and every
  window of the app's: with the launcher still hung the dialog came straight back, and the app's
  camera-or-files choice under it went unseen (`AttachFromCameraTest`, CI 2026-11-14 and 11-16).
  Run shell commands through `AppHarness.shell` (it waits for the command to end).
  A tap on a page (`tapIn`/`tapOn`) also checks the page saw its `pointerdown` and taps again (up
  to 3 times, same page only): there the first tap after a test closed the app reached nothing. A
  `pointerdown` a page script stops counts as seen (`tab_bar_copy.js`'s tabs were tapped twice, 2026-12-31). To raise the dialog
  locally: the API 34 Google APIs image (rootable, CI's), `adb root`, `settings put global
  anr_show_background 1`, `kill -STOP` the launcher while it has the focus, tap twice, `kill -CONT`.
  The coverage report (`coverage.yml`) is its own
  workflow, started after each CI or release run that passed (`workflow_run`); it gates nothing.
- A local release APK is signed with the **debug** key (`app/build.gradle.kts`): it's for testing
  only and never distributable. The published APK is re-signed with the release keystore by
  `create-release.yml` (GitHub secrets); that's also why a local release build can't update a phone
  that has an official one. It signs with build-tools 37.0.0's apksigner (named in the workflow, not
  the newest on the runner), and `.github/scripts/check-release-signer.sh` stops the release unless
  each range of Android versions sees the expected certificate. A key rotation or the post-quantum
  signing planned in issue 263 edits that script's `EXPECTED` lines in the same PR, and the
  README's "Signing certificate SHA-256" line (users check downloads against it). Two keys sign
  since issue 263's phase 1: the release key (K0, `astryxbook-release.jks`, secrets `KEYSTORE_*`,
  `KEY_*`) for Android 10-12L, and the rotated key (K3, RSA 4096, `astryxbook-rotated.p12`, secrets
  `ROTATED_KEYSTORE_*`) for 13+, with `signing/lineage-v31.bin` (public, K0 signing K3 in) in the
  APK; both sign through `.github/scripts/sign-release.sh`, the release job and
  `tools/rotate-signing-key.ps1` (the owner's, which made K3, the lineage and the secrets, and signs
  local builds for the emulator tests) alike. Keystores are kept outside the repo, in `~\.signing-keys\astryxbook`
  (`rotate-signing-key.ps1 -KeyDir`; moved there 2026-12-17), are gitignored too (`*.jks`, `*.p12`), and
  never leave the owner's PC but as secrets. K0's rollback right is revoked since 2026-12-11
  (`rotate-signing-key.ps1 -RevokeRollback`, the owner typing the passwords; v1.63.2 the last
  release with it): Android 13+ refuses a K0-only update over a rotated install. An APK carrying the
  older lineage gives K0 its rollback back (tried on the API 34 emulator), so
  `check-release-signer.sh` fails a release whose lineage grants it. Phase 2 (2027) adds the hybrid ML-DSA pair, its
  lineages extending this one.
- Fixed-page tests (`*JsTest`) load their test page through `PageFixture` (one WebView setup:
  load, eval, run a bundled script, wait; laid out only when given a size; a page's own navigations
  kept, not loaded, with `blockNavigations`). `AppHarness` also holds
  what the app-level tests and the live checks share: Messages on screen (`layerOpen`) and a real
  touch on an element (`tapOn` with a JS expression for it; `tapIn` with its box). Keep test code
  free of repeats: reuse or generalize those, and the live checks' `shownJs(selector)` (elements
  with a size) and `MESSAGE_BOX_FIND_JS`, before writing a new snippet; check through the app's own
  behaviour (its log lines, its state) rather than re-reading Facebook's page where that's enough.
  A wait's failure message that reads state goes in a lambda, `assertTrue({ "…${pageShape()}" },
  app.waitFor { … })`: a plain string is built before the wait (issue 167 reported the page as it
  was 30 s earlier).
- App-level tests drive the real `MainActivity` through `AppHarness` (androidTest; one class per
  feature, listed in FORK_CHANGES' Testing). Test pages loaded with `loadPage` have no WebView
  history (`asHistory` gives them one, but a reload then fetches the real page). Loading a second
  test page at the same address leaves `evaluateJavascript` unanswered: give each its own
  (`?n=2`). The lock-screen
  and app-lock tests need the screen lock's PIN: `-e pin 1234` on the emulator. An emulator stuck
  on its lock screen (plain `input swipe` and `input text` ignored): `input touchscreen swipe`
  brings up the PIN pad. A cold boot keeps the app's storage locked until the PIN is entered:
  tests then fail with `ActivityNotFoundException` for `MainActivity` and `ENOENT` in its cache.
  Don't `adb reboot` it (tests then failed at random, "evaluateJavascript
  never returned"); `adb emu kill` and start it again (minimized: a windowed start may not come
  up) cold, `emulator -avd astryx_api36 -no-snapshot-load -no-snapshot-save -feature -QuickbootFileBacked`
  (the last two: no 4 GB snapshot written at exit, no 4 GB `snapshots\default_boot\ram.img` for the guest's
  RAM; delete a `default_boot` an older start left, with the emulator stopped; keep `logged_in`: it, with the
  data image, holds the test account's login), so reinstall the APKs before testing. The live
  checks against real Facebook (`LiveFacebookCanaryTest`; "canary" in file, class and argument names
  means these, and docs call them live checks) are skipped unless run with
  `-e canary true` on a device where the debug app is logged in; `tools/canary.ps1` builds main
  in `../astryx-canary` and runs them on the emulator (`-NoBuild` for the installed app).
  Every test added or changed goes with the live checks: add or adjust the live check for what it
  covers, or say in FORK_CHANGES' Testing why it has none (it doesn't depend on Facebook's page, or
  can't be checked live). The fixed-page tests keep passing when Facebook changes. A change to the
  Messages layer or to Back runs the whole live suite on the local emulator, with the chat
  (`-e fbChat`), before it's merged: each check starts a fresh app, so only the sequence check
  (`aPostThenAReelFromAChat_backEndsOnTheFeed_withNothingLeftBehind`) catches one flow breaking the
  next (v1.35.16 shipped a reel that replayed on every Back that way). The daily check runs on the
  owner's PC since 2026-11-01: a Windows scheduled task (`tools/schedule-canary.ps1`, registers it;
  `-Remove`) runs `tools/canary.ps1 -FromMain -Daily -Chat … -Pin …` once a day: at the first logon
  or unlock from 4:00 on, or at 11:30 on a day with none by then (since 2026-12-11; `$DailyFrom`
  and `$DailyFallback` in `tools/canary-run.ps1`, with the check's other shared values;
  `Get-DailySkipReason`), and once started it runs on locked or asleep (this laptop's Modern Standby
  keeps the network and ran a whole run, all passing, in 13 minutes, 2026-12-08; waiting for an
  unlock alone, 12-07, skipped the days the user was away; a 4:00 start, 12-11, failed: after hours
  of night-time standby the emulator was starved, Android's own apps froze, a rerun's never came up),
  from the check's worktree `../astryx-canary`: `-FromMain` moves it to the newest `origin/main` and
  runs its copy (`Update-CanaryWorktree`, `tools/canary-run.ps1`), whatever branch this checkout is
  on (it ran this checkout's copy until 2026-11-30, and a fix merged to main waited for the branch);
  re-run `schedule-canary.ps1` after changing what the task runs,
  on the emulator's own login, the Messages layer checks included. It shares the emulator with the
  work on the app: an install or force-stop during its run killed it ("Process crashed", issue 147).
  While it runs it holds `%LOCALAPPDATA%\Astryxbook\canary\running.lock` (its PowerShell process's
  id first, then its time; the Claude desktop app's shells see their own copy of any file a session
  wrote there, in `%LOCALAPPDATA%\Packages\Claude_*\LocalCache\Local\Astryxbook\canary`, over the
  task's: a stale `last-daily-run.txt` there showed 12-08 on 2026-12-10, when the task's said 12-10): before installing on, force-stopping or testing on the emulator, check
  the lock, and while it's there with that process running, wait; a lock older than 2 h 15 min, or
  whose process started after it was written (Windows reuses ids), is stale (`Get-LockHolder`,
  `tools/canary-run.ps1`, which also names a hung run's check, `Get-HungCheck`; try them by
  dot-sourcing that file). Two sessions sharing the emulator ask each other first: neither the lock
  nor `ActiveInstrumentation` shows by-hand DevTools work (a run takes about 20 minutes plus the build). It
  waits for another test run itself (`ActiveInstrumentation` in `dumpsys activity processes`), up
  to half an hour, then skips the day. It must end inside the scheduled task's 2-hour limit (a task
  Windows ends runs none of its cleanup: the 11-08 and 11-09 runs hung, reported nothing and left
  qemu running): the checks get `-ChecksMinutes` (60), their output streams to `<date>.checks.txt`,
  and a hung run is reported with the check it hung in (logcat's `TestRunner` `started:`); a failed
  run keeps the device's log, `<date>.device.txt` (`.github/scripts/device-log.sh`, the lines CI keeps
  for a failed part), named in the issue, only while adb still has the emulator (`Test-Emulator`,
  `get-state`: `adb logcat` waits for a device that's gone, and a run whose emulator died mid-run
  waited 4.5 h for it, 2026-11-17; such a run reports "The emulator stopped during the checks"); the
  emulator it started is stopped with `Stop-Emulator` (`tools/emulator.ps1`: `emu kill`, then
  `Select-OurQemu` waits up to a minute and force-stops any `qemu-system-*` process in `$Ids` or
  (when `$Ids` is non-empty) not in `$Before` — the qemu PIDs running before the run started —
  so processes spawned after the PID diff are caught while pre-existing emulators are left alone;
  its qemu is recorded as soon as it shows, not once adb sees the emulator, so a boot that never
  came up is stopped too, at once, with no serial to ask: one left its qemu running, 2026-12-11;
  `tools/emulator.Tests.ps1` tests it and `Add-ToRunJob` with Pester 3, `powershell.exe`;
  `tools/canary-run.Tests.ps1` the run's own decisions, such as `Get-Repeated`). That
  `finally` never runs in a run Windows ends, so the emulator's launcher and qemu are also put in a
  kill-on-close Windows job (`Add-ToRunJob`) and end with the run's PowerShell however it ends: on
  2026-11-30 the PC was in Modern Standby at 9:09, the run stalled, the 2-hour limit ended it and
  the emulator ran on until the PC woke. The checks' deadline is read from the clock (a wait's
  timeout can leave out standby). Nothing wakes the PC or keeps it awake (a wake timer, 12-02 to
  -07, came 46 minutes late; the failures then blamed on standby were the debug app logged out).
  A run with the debug app logged out, or its session ended by Facebook ("Facebook session
  expired"), says only that (`Get-ChecksFailure`): log in on the emulator again. A failed run's issue says the minutes it spent in standby (`Get-StandbyMinutes`), as a
  fact. A cold-booted emulator's Play Store updates apps a few minutes in, and an update of Android
  System WebView stops the app under test ("Process crashed"; the device log names
  `installPackageLI`, 2026-12-08): rerun before chasing those failures. Since 2026-12-20 the daily
  check keeps the Play Store off while it runs (`Set-PlayStore`, `tools/emulator.ps1`;
  docs/decisions/0003); a by-hand test run on a freshly cold-booted emulator can still be hit. A cold boot in standby (the 4:00
  run of 12-11) starved Android's own apps for a minute (ANRs) and the debug app's process
  "failed to attach", so no check ran (2026-12-11): the checks then run once more two minutes on
  (`Test-AttachFailed`), with a `[attach]` note. It reports through
  `.github/scripts/canary-issue.sh`, as the workflow does, its text on stdin (`-`; as an argument,
  a 42,000-character failure list went over Windows' 32,767-character command line and the report
  never ran, 2026-12-21; a failure list is cut at 60,000, `Get-Shortened`): failures in one "Daily Facebook check
  failed" issue, closed when the checks pass again; a check that passed only after a workaround (the
  reel check's second Home) prints a `CANARY NOTE:` line (`note(key, …)`), listed in the issue; the
  same key 3 runs in a row opens a "workarounds needed" issue (a workaround needed every run hides a
  regression: the copy check's second hold, every run 2026-11-27 to 12-10). A part
  Facebook gave nothing to check this run (no ad came) is a `gap(key, …)`; the same key 7 runs in a
  row opens a "parts unchecked" issue (each run's gaps and notes kept in the `gaps` and `notes`
  folders of `%LOCALAPPDATA%\Astryxbook\canary`; `$repeats` in `tools/canary.ps1`).
  A part no run can check (the test account never sees it) is `untestable(…)`: in the output, not a
  warning. A check that finds none of what it checks fails: never a note or gap for that (the feed
  check's "no feed posts" note hid Remove ads breaking for days). `facebook-canary.yml` (GitHub, by
  hand only now) runs them logged in through the `FB_TEST_COOKIES` secret (`-e fbCookies`, base64);
  every run there is a new emulator on a new IP replaying the same cookies, and Facebook ended the
  session every few days (and sooner after a day of many runs, local ones on the same account
  included: keep local live runs to what a change needs). At most 2 of its runs a UTC day
  (`MAX_A_DAY`); `tools/renew-fb-cookies.ps1` renews the secret from the emulator's login (it never
  shows the values; the user runs it). Never put a personal account's cookies there. The Messages
  layer checks open the chat in `-e fbChat` (its address, `e2ee/t/<id>` or a bare id; skipped
  without it) and run only on the local emulator: the test account's chat is end-to-end encrypted,
  and GitHub's emulator, logged in by cookies alone, gets its restore prompt instead of its messages
  (tried 2026-10-24 with an `FB_TEST_CHAT` secret: all three failed). Leave that secret unset.
- Release builds are minified (R8 full mode); debug builds and the tests aren't. A class or
  constructor something creates by reflection needs a keep rule in `proguard-rules.pro` (v1.25.1
  and v1.25.2 crashed at launch: WorkManager's Room database). The instrumented-tests job also
  launches the release APK (`.github/scripts/release-smoke-test.sh`); locally, check a release
  build with `assembleRelease` and the same script, passing the APK path.
- Kotlin sources: write bidirectional marks and icon-font glyphs as `\u` escapes, never as the
  characters themselves (lint `BidiSpoofing` fails the build on literal bidi marks).
- Pushing to `main` runs `create-release.yml` (which calls `ci.yml`); it
  auto-versions from conventional commits (`feat:` = minor bump) and
  publishes a release (every commit type bumps at least the patch, `test:` too). A push
  touching only docs, tests or repo tooling (`*.md`, `LICENSE`, `fastlane/`, `assets/`,
  `app/src/test/`, `app/src/androidTest/`, `.github/`, `.gitignore`, `lint.xml`, `tools/`, `.claude/`,
  `.pre-commit-config.yaml`)
  skips it via `paths-ignore`; those commits go out with the next release. So does a push whose commits since the last release are all
  Dependabot's (`compute-version`'s check; its security updates touch the Gradle files): they go
  out with the next real release. A release run that fails opens (or comments on) the issue
  "Release run failed", and the next run that releases closes it (`create-release.yml`'s `report`
  job, `.github/scripts/release-report.sh`, through `canary-issue.sh`): a PR's green CI doesn't
  mean main's release run passes, and until then what's on main isn't out. Running the failed jobs
  again (`gh run rerun <id> --failed`) runs the report again. To try the script without GitHub,
  put a stand-in `gh` first on `PATH` and set GitHub's run variables.

## WebView and PiP code (`ui/screens/MaterialbookWV.kt`)

- compose-webview's navigator replays only its *last* event to a WebView that
  isn't attached yet. Never call `navigator.evaluateJavaScript` unconditionally
  at composition: guard on `state.loadingState is LoadingState.Finished` or a
  trigger counter `> 0`, or it replaces the initial `loadUrl` and the page
  never loads.
- Native -> JS uses Compose trigger counters/state passed from `MainActivity`
  into `MaterialbookWebView`; JS -> native goes through the `AstryxPage` message listener
  (`PageBridge.kt`, main Facebook frame only), with `PipBridge` etc. as the fallback on
  WebViews older than 83. New page -> app calls go there, not in a new `addJavascriptInterface`.
  WebView hands each message over in a later turn of the main thread, so one can come after the page's
  screen is closed and its WebView destroyed: a call that starts something must check for that
  (`Posting.startedTooLate`: a late "posting" held every later share back, 2027-01-01).
- PiP focus mode (`PIP_FOCUS_MODE_JS` / `PIP_RESTORE_MODE_JS`) was tuned
  through live DevTools sessions and is covered by `PipFocusModeJsTest`. Never
  restyle or resize the video's ancestor elements: Facebook's reels controller
  watches them and pauses the reel. Add new PiP behaviour as separate scripts
  and effects instead of editing focus mode. PiP applies it as `PIP_APPLY_FOCUS_MODE_JS` (the old
  video unmarked first, then focus mode, the keep chain and the gone watch), every time; a kept
  ancestor is forced visible and given its style back only through `PIP_STYLE_FNS_JS`
  (`__astryxForceVisible`, `__astryxRestoreStyle`), shared by focus mode, the chain and restore.
  Forced visible also means `content-visibility` turned off: Facebook gives feed cards
  `content-visibility: auto`, which makes such a box the one a `position: fixed` video is placed in
  (a post's video sat 100 px down the PiP window, cut off; 2026-12-21).
- The page scripts in `res/raw` always run from the copy bundled in the APK
  (`bundledScripts.kt`); nothing is fetched at runtime, so script changes ship
  only with an app release. Read one with `resources.pageScript(R.raw.x)` (read from the APK once
  for the process), in the app and in tests alike, never `openRawResource` again.
- Messages in desktop mode opens `MessagesLayer` (`ui/screens/MessagesLayer.kt`), a
  second WebView with the desktop user agent over the main one. The main view never
  switches user agent for Messages; Facebook pages opened from a chat stay in the layer
  (`messagesLayerRoute`), but Facebook's own sections (Home, Friends, the Reels tab…) and a
  reel's or a post's own page (`/reel/<id>`, `/share/p/<id>`, `/<page>/posts/<id>`, as a chat
  opens them; the layer is then kept hidden behind it and Back shows it again,
  `MessagesLayerState`; m.facebook.com shows a post as Home at Home's address, so the post counts
  by the main view's history position) close the layer and open in the main view (`messagesLayerExit`; the desktop site navigates
  in-page, so `messages_layer_nav.js` reports URL changes too). Each WebView is a separate
  DevTools target. The layer pinch-zooms (not in the creators) and runs the page scripts with
  `window.__astryxMessagesLayer` set (`pinch_to_zoom.js` leaves it zoomable); `layer_photo_viewer.js`
  widens the desktop photo viewer's photo over its arrow columns, `layer_popups.js` keeps Facebook's
  popups (emoji pickers) open: their own focus of a search box is let go (the keyboard's resize
  closes them), one placed off the screen is moved onto it, and Back closes an open one by Escape
  (then by its corner close button, only in a popup 200 px or more each way, or the nearest dialog
  around it that is: a story's reactions bar is a dialog too, in no other, its corner button a reaction), `layer_story_viewer.js` hides the
  stories viewer's Stories column and top bar at phone width and fits a story's reply bar to it
  (the box's text area takes its width, so a reply wraps before its buttons). m.facebook.com answers a story's Send message with "Reply to Stories on the app"
  (2026-12-01; told in any language by its shape after a tap at the story's foot): `story_reply.js`
  (main view) opens the story at its desktop address in the layer
  (`#astryx-reply`, which has `layer_story_viewer.js` press "Click to view story" and ask for a real
  tap on the message box, AstryxPage `tapReplyBox`, given once within a minute, `StoryReplyTap`, asked
  for once the story plays and the box has held still for a second, docs/decisions/0006) and
  goes Back out of the stories viewer (each story it moved on to and the sheet have history entries
  of their own, `leaveStories`). Its live check runs only when a friend's story is in the test
  account's row (no account can reply to its own story, and the test account's one friend is the
  owner's account): a change to story replies asks the owner to post a story with a Custom audience,
  the test account alone, and runs that check before it's merged (it found `leaveStories`' bug that
  way, 2026-12-16); other days it's untestable, and `StoryReplyJsTest` covers the logic. Never type or send in a story's reply box when testing (a real person gets it). After Share to story the creator
  moves in-page to `www.facebook.com/stories`, which already has the new story (the feed's tray
  gets it ~30 s later): `open_own_story.js` opens the user's own card there (found by its Add to
  story link), and Back closes the layer. `story_layout.js` stops itself once the page leaves
  `/stories/create`, and `layer_story_viewer.js` marks what it hides with its own attribute
  (`data-astryx-viewer-hide`): with one name between them, the creator's script, still running on
  the stories page after Share, took the viewer's marks off several times a second. PiP effects act on
  `pipNavigator`/`pipState` (the layer's while it's open, see `PipTarget`), never on
  `navigator` directly.
- `m.facebook.com` redirects full loads of some pages (profiles) to
  `intent://…;package=com.facebook.katana;S.browser_fallback_url=…`; the interceptors open
  the web fallback (`intentFallbackUrl`). Never launch the app an `intent://` link names. For some
  accounts it redirects full reel loads too (2026-10-30; not the test account): a Back step that
  bounces is cancelled and the fallback lands on top, so `BackHistory` counts it as that step. To
  try it on the emulator, answer the reel's document load over DevTools (`Fetch.fulfillRequest`, a
  302 to the `intent://` link). Pages a script opens by `location.href` without a tap are skipped
  by Back (Chromium's history intervention): in tests open them with `loadUrl` or an app link.
  m.facebook.com answers a desktop user agent with a 301 to www.facebook.com that the WebView
  caches; the mobile view then followed it to the desktop site (after Desktop layout): the app
  clears the cache and goes back to the mobile page (`mobileSiteUrl`). The same `wtsid` on every
  redirect means a cached one. A post's
  Share > Send as a message opens `intent://share/?link=<post>…;package=com.facebook.orca`:
  `messengerShareLink` reads the post, the Messages layer opens the chat list, and the chat the user
  opens gets the link in its message box (`put_link_in_chat.js`: `execCommand('insertText')` into
  Messenger's Lexical editor, which needs the page focused, as a real tap gives it; a
  MutationObserver puts it in as the box appears, and an insert made before Lexical takes the box
  over is lost, so it's tried again 0.2 s on; both through `chat_box.js`, which also keeps each
  chat's unsent text in localStorage and puts it back, the layer's WebView taking the focus on
  each load for its insertText). Don't use the
  desktop Send in Messenger dialog (`share_as_message`, `dialog/send`): in end-to-end encrypted
  chats it sends an empty message (2026-10-28). Never send from the test account except to the
  user's own account, with their OK.
- `MainActivity` is `singleTask`: a link sent while the app runs arrives in `onNewIntent`
  and reaches the WebView as `openLinkRequest`. Start links are checked with `appLinkUrl`
  (the start page skips the request interceptor); outgoing links with `externalLinkAction`.
  What `onCreate`'s intent asks for goes through `startRequest` (`IncomingIntents.kt`): Android
  hands the activity its first intent again when it creates it again (font size, language, a
  process killed in the background) and from Recents (`FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY`), and
  a share must not be taken twice. Leaving the app is `moveTaskToBack`, so the activity is rarely
  finished; `activity.recreate()` in a test gives the created-again case.
- Both WebViews share one `WebViewClient` (`RendererGoneClient`, built on `RequestBlockingClient`
  in `utils/AdsPixel.kt`), the only place requests are seen below navigations
  (`shouldInterceptRequest`; it can't see WebSocket traffic, which carries the main view's feed
  data). It answers Facebook's Google Ads pixel frames (`www.fbsbx.com/paid_ads_pixel/`) with an
  empty 204, and the story creator's text-story backgrounds (`scontent…/v/t39.10873-6/`, 30
  preloaded 1350x2400 JPEGs, 16 MB) during a story share (`StoryBackgrounds`: at 1 Mbps the
  editor was usable after 84 s with them, 3.9 s without). To see what a page requests, record `Network.*` events over DevTools from every
  target (the page, its service worker, the layer's workers).
- Back asks the page first (the main view `backHandlerNB`, the layer `__astryxLayerBack`) through
  `askPageForBack` (`ui/screens/PageBack.kt`), which goes on without an answer after 3 s (a busy
  renderer or a page whose scripts haven't run gives none); a new Back that asks the page uses it.
- Effects that act on each new page key on `pageStarts` (`PageStarts`, counted by the WebView
  client) next to `loadingState`: a page that starts and finishes within one frame leaves the
  loading state at Finished, and an effect keyed on it alone never runs on that page.
- `state.nativeWebView` throws until the WebView exists (it's created during layout, which
  doesn't happen with the screen off): guard it in effects.
- A page Facebook can't be reached for (`isConnectionError`) is covered by `ConnectionErrorScreen`
  (zIndex 3, above the loading screen's 2, below app lock's 10; the Messages layer shows its own over
  its page, and the main view's waits while the layer is on screen); the WebView stays in the
  composition, and the library clears `errorsForCurrentRequest` when the next page starts. Never
  return early from `MaterialbookWebView` to show something in the page's place: the WebView is
  destroyed with its history. To get the error in a test, `loadUrl` a loopback address nothing
  listens on (refused at once; a `.invalid` name took CI's emulator over 30 s to give up on).
- A lost renderer process (`RendererGoneClient`, `utils/RendererRecovery.kt`) replaces the
  WebView: the main view re-keys its `WebView` and reloads through the navigator, the Messages
  layer is re-keyed at its page. Per-WebView setup belongs in `onCreated` (it runs again for
  the replacement), not in effects that hold on to the first WebView. To try it on a debug
  build, send `Page.crash` over DevTools.
- Instrumented tests reset the debug app's settings (not its Facebook login).
- On Android 12+ PiP auto-enters and `onUserLeaveHint` is NOT called (verified on API 34
  and 36), so anything that must run on every PiP entry goes on
  `onPictureInPictureModeChanged`/`isInPipMode`, not `pipEnteringTrigger`. Facebook's
  players pause the video on each resize; the keep-playing guard
  (`pipKeepPlayingActivateJs`) undoes that while in PiP.
- Lock-screen audio hand-off (`LockScreenAudioController`, the `PIP_HANDOFF_*` scripts): at a lock
  the page's video stops as the page is hidden (Chromium pauses it too, not only Facebook), so the
  native player must already be playing: in PiP it plays the video's sound at volume 0 in step
  with the page (`sync` page calls every second: moved past 0.5 s off, else at the page's own speed,
  the emulator's WebView playing PiP video at 0.84x), and the page's `hidden` (not
  `ACTION_SCREEN_OFF`, 0.5 s later) only turns it up. Started at the lock, it was heard 0.13 s after
  the page stopped plus the phone's output latency (Galaxy A56). Silent, `LockScreenAudioService`
  takes no audio focus (Chromium pauses the page on losing it) and shows no notification; turned
  up, it takes both, which also brings it to the foreground (`triggerNotificationUpdate`: Media3
  decides foreground from the player). On unlock the native player plays on while `pipHandbackJs`
  gets the page's video, muted, in step with it, then unmutes it (`handbackDone` stops the native
  player). Getting a video in step with a sound elsewhere is `video_catch_up.js` (a page script,
  before `reel_comments_audio.js`), shared by this and the reel back from its comments: one
  instance per use, each with its own clock and its own remembered seek time (`localStorage` keys
  `astryxHandbackLead`, `astryxReelBackLead`); keep use-specific steps (silencing, muting, waiting
  for the page to be visible or the reel to load) in the callers. The emulator's native player ran
  slower than the wall clock (2.5 s behind in 9 s), so unlocks there can end by the 8 s timeout.
  To read the timing, `dumpsys audio` lists each player's start and stop and the focus changes.
  The native player takes only an https address on Facebook's media servers (`isHandoffEligible`,
  `isFacebookCdnHost`): a test page's video elsewhere isn't handed off.
- Page scripts use optional chaining (`?.`, Chrome 80+), so on a WebView older than
  that (Android 10 without Play updates) `scripts.js` and most others
  fail to parse. Keep new PiP scripts ES5-style; they also run there. On such a WebView the app
  asks the user to update it at start (`utils/WebViewVersion.kt`, `MIN_WEBVIEW_MAJOR`).
- All PiP, lock-screen audio and fullscreen logs use the tag `AstryxbookPiP`:
  `adb logcat AstryxbookPiP:D *:S`.
- WebView debugging is always on in debug builds; on a release build turn it on in
  Settings (tap the version at the bottom seven times, then *WebView debugging*). Keep the
  setting: live DevTools sessions against the release build are how most PiP fixes were
  found. Live debugging on the device: forward `localabstract:webview_devtools_remote_<pid>`
  and use the DevTools protocol (`/json`, `Runtime.evaluate`). On the emulator's debug app,
  `tools/devtools/` does it: `forward.ps1` (`-NewProcess` for a check that starts the app), then
  `cdp.js eval|attach|history` with a recorder from `recorders/` (`input-events.js`: touches,
  selections, the page's calls to the app; `removals.js`: who removes an element, with the stack of
  Facebook's code, and resizes and history; `graphql.js`: the desktop site's GraphQL queries, their
  variables and answers; `editor-steps.js`: the story creator's load, upload and tools, timed). `attach` runs one in a live check's page as it loads.
  Start there before writing a new probe; a new recorder goes in `recorders/`.

- Facebook's desktop player pauses videos less than 50% inside the viewport (an
  `IntersectionObserver` rule that outranks a user's Play). The PiP window is smaller
  than its player, so `pip_visibility.js` (a document-start script, both WebViews) reports
  the PiP video's player as fully visible while PiP is engaged. To see why Facebook
  pauses/plays, hook `require('CoreVideoPlayerAutoplayClientUtils').log` in DevTools: it
  names the deciding autoplay rule.
- Remove ads (`adblock.js`): a reel is an ad when one of its spans *is* the label, e.g.
  `<span class="f19">Ad</span>` at the reel's bottom left (English "Ad" even with Facebook in
  Hebrew, read on a phone). Feed ads are found by their label's colour instead. To read a real
  reel ad, turn *Remove ads* off (otherwise the reel is emptied first). Each ad hidden is reported
  to the app (AstryxPage `adHidden`, kind `feed` or `reel`) and counted for the process
  (`utils/AdsHidden.kt`): *Ads removed* in developer options, and `Ads hidden:` under `Astryxbook`
  in the log. The test account is shown no ads, so that count on a phone whose feed has them is the
  only check that the colour still finds them: 0 there with ads on screen means it changed (read
  on the phone 2026-11-13, v1.46.0: feed 90, reels 6, the feed's figure too high: see next). Facebook
  draws an ad's post again while it sits in the feed (its rows shown again or replaced), so the
  script hides it again on the next change and counts a post once, by its list and its
  `data-tracking-duration-id` (`countOnce`): v1.46.0 counted every hide, and the phone's count
  grew by itself. The feed also loads ahead by itself (to 29 posts in 20 s on the emulator, idle,
  then stops), so a few ads are counted before any scrolling.
- The Download and Copy buttons over a photo, story or reel (`download_content.js`,
  `copy_to_clipboard.js`) share `media_viewer.js` (run before both, `window.__astryxMediaViewer`):
  the viewers' selectors and addresses, the fallback picture (largest image, then a background
  image), the round button and the page watch. Which media is "on screen" stays each script's own
  (a download: the video mostly on screen; a copy: an image wholly on it). A new viewer selector
  goes in `media_viewer.js`; a test that runs either script runs it first.
- Facebook plays most videos through Media Source Extensions, so a `<video>`'s
  `currentSrc` is `blob:`. The mobile site's player (`data-mcomponent="MVideo"`) carries
  the whole MP4 in `data-video-url`; downloads (`download_content.js`) use that: an https address
  goes to the app (`AstryxDownloads` `{url, video}`), which fetches it from Facebook's media servers
  only (`isFacebookCdnHost`, redirects included) and writes it to Downloads as it arrives
  (`DownloadBridge.downloadUrl`/`save`, logged `Download saved: N bytes`); only `blob:`/`data:`
  ones still cross as base64, which a long video can't (the heap is 192 MB). Its sound is
  quieter than what the player streams
  (8.7 dB on the emulator's test reel, read 2026-10-31): the stream's own tracks are in the player's
  `data-extra` (`dash_prefetch_representations`; a track's `base_url` without byte ranges is its
  whole fragmented MP4, which `decodeAudioData` and ExoPlayer read). The reel comments sound and the
  lock-screen hand-off play that (`reel_comments_audio.js` `soundUrl`).
- A reel's comments (mobile site) are a screen of their own at "/" (pushState; a reel is at `/reel/<id>`,
  or at its Page's `/<page>/videos/<title>/<id>/`, as a Page's reel opens from the feed on the phone; the
  phone's Reels tab opens reels at `/reel/<id>`, through `/watch/`, as on the emulator, 2026-12-10): Facebook removes the
  reel's `<video>` (about a second after the tap, set back to 0 on the way out), and Back draws it again from 0, passing through `/watch/` (the new
  reel's `play` fires there, its `playing` at the reel's path, the query comes back later; since
  2026-11-11 on the emulator, straight to the reel's path, its `<video>` emptied there unpaused, at ready 0,
  just before its `play`).
  `reel_comments_audio.js` plays the stream's audio track meanwhile through Web Audio (an `<audio>` took
  seconds to play after a seek). Facebook's player ignores a seek outside what it has loaded, and
  stalls loading a reel set `muted`: the returning reel is silenced through a Web Audio gain
  instead, and moved only once. Facebook brings it back from its own memory (no network requests),
  and moved before that had loaded it from its start, Facebook loaded it from there on only and, at
  its end, started it again with its start missing and never loaded it: frozen for good. So it's
  moved once loaded from its start to the sound (`loadedTo`; within about a second on the emulator; after 3 s anyway, for a long reel),
  held still meanwhile (`playbackRate` 0.0625, Chromium's slowest). Facebook brings the reel back in
  the same `<video>`, which Web Audio routes only once (`InvalidStateError` after): the silencing
  gain is kept on the element. To check the sound's timing against the reel, record the reel through
  a `ScriptProcessor` and calibrate the recording's delay with a click in a generated WAV: uncalibrated,
  one run showed a 64 ms offset that wasn't there. The stream's audio track is a fragmented MP4 with an
  index (`sidx`, fragments of about 2 s): `decodeAudioData` decodes the init plus any run of fragments
  (20 s in ~30 ms; the whole 165 s took 0.7 s on the phone), its sound starting 105-115 ms after the
  first fragment's start (the padding it drops from every decode), which the script measures against
  the whole sound and keeps (`astryxSliceDelay`). A sound over 5 minutes is never decoded whole
  (about 23 MB a minute in the renderer): it plays slice after slice (`roll()`). The touch on the
  comment button only fetches; the tap decodes and makes the page's AudioContext. A reel routed
  through Web Audio is known by its own `__astryxSilencer`, never by a list (a list forgot a reel off
  the page, and it came back silent).
- *Wrap text when zoomed* (`text_wrap.js`, main view only, with pinch to zoom on) narrows text
  blocks to the visual viewport after a pinch settles. m.facebook.com is laid out on the
  server: text is `white-space: pre` with the line breaks in the text, and every box has a
  fixed inline `height` (overlays use negative margins as tall as what they cover, so
  `height: auto` breaks them). The script joins the server's breaks (canvas-measured,
  `server_lines.js`, which `copy_post_text.js` shares),
  switches to `pre-wrap` and adds each block's growth to the fixed heights around it, up to
  the first content-sized box. A test WebView can't pinch, so `TextWrapJsTest` fakes
  `visualViewport`; on the emulator, CDP `Input.synthesizePinchGesture` on the WebView target
  does a real pinch (its x/y must be inside the visual viewport, in CSS px).
- A long press on a post's body copies it (`copy_post_text.js`, main view; AstryxPage `copyText`).
  m.facebook.com's body is `user-select: none` and does nothing on a held post; a comment's long
  press is Facebook's (its menu, on a `touchend` it prevents), which the script leaves alone. A
  post is a row of a `data-type="vscroller"` list; its body the row's first text block as wide as
  the post, before its media (`isPostBody`). A real long press over DevTools:
  `Input.synthesizeTapGesture` with a `duration` (`dispatchTouchEvent` gives a plain tap); in tests
  `AppHarness.tapOn(…, holdMs = LONG_PRESS_MS)`.
- m.facebook.com cancels WebView's `textZoom` on every load (it divides its font-size variables
  by it). *Page zoom* (`page_zoom.js`, document-start, main view) zooms whole pages instead: it
  rewrites the viewport `<meta>`s and Facebook's `vpd` cookie (the viewport its server lays pages
  out for). Page scripts that read `visualViewport.scale` must count from
  `__astryxPageZoomScale()`, not 1. Zooming out needs `useWideViewPort`.
- m.facebook.com's client sends the device's details (screen size included) once per session and
  notes when in `sessionStorage` (`sharedprefs.web.last_device_info`); pages loaded while the app is
  in PiP leave Facebook laying pages out for the PiP window's width, even after reloads. Removing that
  key and reloading makes it send them again (`RELAYOUT_PAGE_JS`, after an empty PiP window closes).
- A feed memory ("5 years ago") opens each photo alone (`photo.php?fbid=…`, "1 of 1"; even with
  `set=`, a full load is always 1 of 1). `memory_photos.js` (main view) catches a photo opened from
  a card with several photo tiles (the tap is kept in `sessionStorage`: soon after the feed loads,
  Facebook may open the photo as a new page, which then asks), asks the app (`AstryxPage` call `photoPost`, answered through the
  listener's reply) and opens the post (`m.facebook.com/<owner>/posts/<id>/`, shown at the top of the
  feed as "From your link"), then taps the same tile. `PhotoPost.kt` reads the post from the desktop
  photo page's tracking data (`top_level_post_id`, `photo_attachments_list`). Memories show only now
  and then (often after an app update) and only in the app's feed, not the sites'.
- m.facebook.com is drawn by its server over a WebSocket (screens as HTML, toasts as text): a post's
  id never reaches the page, and its posts have no links (a post's time, a `data-action-id`, opens
  it). After a post from the composer (`/composer/`) the server shows a `.snackbar-container`
  ("Uploading your post...", then "Posted"); from Home it then opens the new post, from elsewhere it
  goes back. `open_new_post.js` opens the profile's newest post then, for a composer opened from
  Memories or the profile itself (`postsToProfile`): the composer is at `/composer/` whatever it
  posts to (a group, a Page, a friend's profile), so the page it came from decides. Since 2026-10-30 Home draws a
  post as several rows of its feed list (`data-type="vscroller"`; header, text, actions) sharing a
  `data-tracking-duration-id`, where a post opened from a link is still one card
  (`data-dcm-id="1"`): hide a post through `scripts.js` `hideFeedPost`, never one box. A list asks
  for more when its loading row (last row, `data-on-first-visibility-action-id`) fires Facebook's
  plain IntersectionObserver; `feed_prefetch.js` (document start) fires it thirty screens early, and once more if
  nothing came 9 s later. The
  page's code is GWT-compiled, in `rsrc.php` scripts: a stack trace from a hooked DOM getter names
  the file to fetch and read. Posting tests: the emulator's
  test account, audience Only me, deleted right after, only with the user's OK for each.
- m.facebook.com's Edit post can't add or remove a posted post's photos (only its text and audience);
  `edit_post_photos.js` puts "Edit photos" on its "Photos/videos" row (the screen told by its shape:
  a text box and a sideways strip of server images, outside `/composer/`), opening `OWN_PROFILE_URL`
  (www.facebook.com/me) in the Messages layer, whose Edit post can, with the post's first line after
  `#astryx-edit=`: `find_edited_post.js` scrolls the profile to the post and opens its ⋯ > Edit post.
  The main view's `layerUrl` opens only the story creator and that address (`mainViewOpensInLayer`).
  The test account keeps ONE post for its live check (`EDIT_PHOTOS_POST`: one photo, Only me, posted
  2026-12-02 with the owner's OK): never delete it, never post another; the check never saves. It
  also keeps ONE reel (`KEPT_REEL_URL`, Only me, posted 2026-12-15 with the owner's OK), which the
  reel checks open since its Reels tab has none: never delete it, never post another. The daily run
  posts the day's story (`-e postStory true`, `postTheDaysStory`: the own-story checks need one and
  a story lasts 24 hours; audience Friends, its one friend the owner's own account since 2026-12-15);
  nothing else posts.
- m.facebook.com ignores the phone's theme: its server draws every page by the menu's own Dark mode
  switch, an account setting; a dark page's screen (`data-mcomponent="MScreen"`) has the class
  `dark-mode`. *Follow the phone's dark mode* (`ui/screens/PageLook.kt`, docs/decisions/0013) never
  touches it (a flip isn't reliably kept): the phone light and the page dark, `page_look.js` (document
  start, both WebViews) gives the page's dark greys Facebook's light ones in one style sheet of its own;
  the phone dark and the page light, the WebView darkens the page (algorithmic darkening, set through
  the library's `androidWebSettings`, which overwrites it otherwise). The desktop site has both looks in
  every page (`__fb-dark-mode`/`__fb-light-mode`): `desktop_look.js` picks one. The viewers, told by
  address (`media_address.js`, which `scripts.js` uses too), and the story creator stay as sent.
  `page_look.js`'s colours are today's exact greys: when Facebook writes new ones, its own check of each
  screen (`__astryxLook.lastCheck`) turns lightening off for the session (`Dark mode: lightening off`
  under `Astryxbook`), and the live check `facebooksDarkPages_areShownLight_andCanBeRead` fails. The app
  asks once; `AppHarness` turns the question off (`FollowDarkMode.asks`), since the test account is dark
  and the emulator light. Keep the test account's Dark mode on. A script or style that reads or paints
  the page's colours has to work on a lightened page too.
- m.facebook.com has no URL for Feeds (`?sk=h_chr` redirects to Home). *Start on Feeds* opens the
  menu at `/bookmarks/#astryx-feeds` and `open_feeds.js` presses its Feeds entry, found by its icon.
- m.facebook.com's tab bar keeps each badge in the page: its layers under one `data-hidden-ref-key`
  (`feed.pill.jewel.hidden`, Home's new-posts pill), its number's text under
  `data-markup-text-ref-key` (`….count`). Facebook's updater sets every badge's hidden state on each
  update but a number only when it changed, and empties Home's count on a tap on Home, so a badge
  can come back empty (a red blob): `empty_badges.js` hides a tab badge with no number.
- m.facebook.com now and then sends Home with no posts ("Add friends to see more", only Create story;
  the user's phone, 2026-12-14): `empty_home.js` loads it again when Home's list has had no post (a
  `vscroller` row with a `data-tracking-duration-id` and no `data-on-first-visibility-action-id`, the
  end cards' mark) and no change for 10 s on screen (a Home loaded with the screen off gets its posts
  only once shown), once in 10 minutes; logged `Home came with no posts`.
- m.facebook.com draws a group (`/groups/<id>/…`), a profile, a Page and a post opened by a tap
  (`/story.php`) with their own top bar and no tab bar at all (a profile and a Page have their sections' tab list, Posts/About, which is
  `role="tablist"` too: Facebook's own is the one with a `feed` tab). `tab_bar_copy.js` keeps the
  tab bar from pages that have one (`localStorage` `astryxTabBar`: each tab's key, the last word of
  its aria-label's name, English in any language: "Home feed, 1 of 5" is `feed`, and plain icon) and draws a copy under the screen's bar
  (found through `scripts.js`'s `__astryxPageTopBar`; which screens: `wantsCopy`), in the page's
  theme colour and the icons' colour kept for that theme (Facebook's dark mode is its own menu's
  setting, not the phone's; in Hebrew its tabs run right to left, kept in their screen order). Facebook's page
  handles every touch itself (cancels the click; its CSS takes `pointer-events` off links and spans
  and off the screen's box), so the copy takes its touches in window capture and opens the tab under
  the finger by a full load; it sits right after the screen's bar so Facebook's sheets cover it. A
  new tab key goes in its `PAGES`.
- *Facebook notifications* (`notifications/FacebookCountsWorker.kt`, WorkManager, 15 min) fetches
  `m.facebook.com/notifications/` with the WebView's cookies and reads the tab bar's English
  `aria-label`s ("Notifications, 3 new, 4 of 5", in any case: lower case until 2026-12-15). Without WebView's navigation headers
  (`Sec-Fetch-*` etc.) Facebook answers 400. A periodic job can't be forced early (WorkManager
  delays it); turning the setting off and on runs it at once. Logs `Facebook counts:` under
  `Astryxbook`.
- A page the app fetches itself with the login's cookies (the counts, `PhotoPost`) goes through
  `openFacebookPage` (`utils/FacebookFetch.kt`): `HttpURLConnection` sends a request's headers,
  cookies included, on to whatever site a redirect names, so redirects are followed there by hand,
  to facebook.com's https pages only. A new fetch uses it too, never `instanceFollowRedirects`.
- Sharing photos/videos into Facebook (`utils/ShareMedia.kt`, `share_media.js`): the `ShareTo...`
  activity-aliases (Your story, Feed, Set as profile picture, Your groups, Reels, in the Facebook app's
  order); files are copied to the cache and handed to the page through the `AstryxShare` listener:
  a header, then each file in 4 MB pieces (the next read only once the last is posted) and its end
  (`{"end":true}`, `"failed"` when unreadable); one message per file ran out of memory on a big video.
  Story and Feed show the native share screen first, unless its setting is off (Settings, Sharing,
  `NATIVE_SHARE`: Facebook's editor and composer straight away, for when its pages change under the
  screen) (`NativeShareScreen`, `NativeShareController`,
  zIndex 5; its share kept for the process): a story's creator preloads hidden under it
  (`ShareOpen.PRELOAD`, so its Back doesn't outrank the screen's), photos with texts are drawn with
  `StoryText`, and Share hands them over as an auto share (`ShareMediaQueue.auto`): `share_media.js`
  presses Share to story, or types the text (the composer's box is Lexical: the app focuses the
  WebView first, `focus`) and taps Post, and the app goes back once `Posting.starts` counts it; Edit
  in Facebook is the flow below. A story's alternative texts (by the file name the page gets) and AI
  label go into Facebook's editor before Share (`storyExtras`: the Alternative text panel's CUSTOM
  radio and text box, once the tool is usable; the hidden `input[role=switch]`). The music picker
  (♪, a story of one photo; `MusicPicker`, `StoryMusic`, `story_music.js`) is a remote control for
  Facebook's music panel: the photo goes to the creator first (`ShareOpen.STAGE`: shown but under the
  screen, as its search needs a focused page, the layer's Back off meanwhile; `keepFiles`; texts
  fixed until Remove music reloads it); the songs come from the panel's own GraphQL answers
  (`StoriesCreateMusicSelectorMainPageQuery`, read by a document-start XHR wrap); a search is
  `insertText` plus Enter; previews play in the page (a row's in an Audio outside the page, found by a
  `play` wrap; the picker polls `playback()` without focusing the page, which would take its search
  box's focus). The clip start is the scroll of Facebook's waveform strip (the whole song: scroll over
  width is the start's share), which only real input moves: finger drags (`dragPage`, held still before lifting,
  or it flings), then the bar's Pause and Play, from which Facebook plays the start it took (a script's
  scroll is put back, script-made mouse events are ignored, and a real mouse release, the only other
  way, needs button events Android apps can't make); its start is read from the strip, never from
  where the replayed preview plays (early by the audio's load time). A story of one photo: Share then
  only presses (`pressOnly`). A story of several (each photo its own story): a song per photo
  (`NativeShare.musics`; a thumbnail row shows every photo and its song, and Share asks when some
  have none, `photosWithoutSong`), the editor loaded again for the photo on screen; on Share `share_media.js`
  asks for each story's song (`storySong`, AstryxShare `song`) and `StoryMusic.apply` puts it in
  (For you, else a search by title; chosen; its start; Done) before that story's Share. Songs for the
  photo ("For this photo", `PhotoTags`): Facebook's description of it (the editor's Alternative text
  panel's answer, opened and closed before the music panel; written a while after the upload, so its
  request is sent again, `captionAgain`; a photo reaches Facebook only at ♪, Share or Edit in Facebook,
  never as the screen opens, docs/decisions/0009, and ♪ gives a large JPEG as a 2048 px copy, `musicFile`,
  as the songs wait for Facebook to take it; the layer shown under the screen doesn't turn the phone,
  `turnsScreen`) read as a search per
  scene (`PhotoTags` `Scene.search`: well-known songs, "flowers" gives Miley Cyrus; a raw word can
  miss, "narcissus" gave songs about narcissists) and as music tags (their moods: mostly library
  songs; in a holiday of today or of the day the photo was taken, by its EXIF, `Holidays`, from
  Android's Hebrew, Islamic and Chinese calendars, what shows it searches the holiday first:
  Facebook calls a lit Hanukkiah a "candle holder"; a short text written on the photo, any
  language, before all, `PhotoTags.textSearch`), the searches' (three at most) first eight each before the tags', most relevant first (`forPhoto`; a holiday's searches asked for, shown nowhere, as soon as the panel opens, `askHolidays`, so a photo that shows the holiday has them at once when Facebook writes its description about 11 s after the photo reaches the editor; a photo only shared in a holiday gets no holiday songs; `byRelevance`: list by list in their order, songs another list found too first; shown
  once the searches' have come, then as the rest come; the log times each step from the ♪ tap);
  each asked for with the
  panel's own request (`askSearch`: its `params.search_text`, nothing typed; `askTag`), a tag's
  songs shown in the panel for their rows through Browse's next category given the tag (`showTag`:
  Facebook's search doesn't find them; a category once a page), a search's by that search. The panel
  keeps the pages it pushes, hiding all but the top one by `aria-hidden`: rows come from the shown
  page, and a search goes back first (`home()`); its first page in search mode has a Back in place
  of the Saved/Browse tabs. `tool(kind)` and `altTextPanel()` are shared with `share_media.js`. Facebook's
  own Add music can go dead for the test account for hours (2026-12-16 from midday: a click, with
  `__astryxStoryLayout.stop()`, sent no request and opened nothing; `known: 0` in the checks' music
  state; once in five it opened; plain Chrome on the emulator, the test account's desktop creator with
  a photo, the same), failing the music checks: try Facebook's button over DevTools
  before chasing them; after many music runs it answered with no songs instead (2026-12-11).
  Feed, group and profile picture: a mobile button's click on its hidden file input is answered with
  the files. A Feed share with Home showing opens the composer from Home's box instead of loading
  `/composer/` (which has the server draw Home's whole feed first: 9 s at 1 Mbps), and a group share
  from the group's box (its composer given photos one at a time drew the earlier ones empty,
  2026-12-08): the app taps the box for real (`AstryxShare` `tap`; after a script's `click()`
  Chromium's Back skipped the composer and left the app), and the composer's Photos button gets
  every photo at once; where the box can't, the app loads the composer (`openComposer`; a group, its
  Photo button). Story and reel: the desktop creators in the Messages layer (m.facebook.com sends them to
  the app). The story editor is laid out like the app's by `story_layout.js` (phone width, tools on
  the story, a bottom bar; the frame sized through a reported `innerHeight`, and an auto share's Share to story pressed only once
  that frame holds still, `frameSettled`: pressed mid-fit, a story was posted 10% too tall, 2026-12-23; finger drags replayed
  as mouse drags, which is all Facebook's editor follows); the reel creator is laid out wide
  (`useWideViewPort` + a viewport rewrite). A reel share keeps `/reel/` in the layer. To iterate on
  story_layout.js live, `window.__astryxStoryLayout.stop()` undoes it, then evaluate the new copy;
  after a few rounds Facebook's page keeps stale sizes, so check a fresh share before trusting it.
  The emulator account joined the public group "Android Developer With Android Studio" (2026-10-15)
  for testing group shares; never post there, discard drafts. A group page's Photo button has no
  `role="button"` (a `data-action-id` container), so composer buttons are looked up by both.
  Nothing presses Post/Share except the native share screen's auto share (below), after the user's
  own Share there, and the daily run's story (`postTheDaysStory`, only with `-e postStory true`): when testing, discard drafts, and run an auto share with `ShareMediaQueue.noPress`
  (`window.__astryxShareNoPress`), checked in the page's script before Share is pressed (a dry run
  posted for real on 2026-11-17 when its guard hadn't gone in). A story posting
  (`story_posting.js`, Share to story's `aria-busy`) hides the layer and keeps it, with
  `PostingService`'s notification, until the page moves to `/stories`, Home or the story's own page
  (posted, `StoryPage`: Facebook has used all three) or the editor
  comes back (failed). A creator gone while posting leaves it unknown whether the story is up: the
  notification says so, and the log how it went (`Posting: the story creator went while posting: …`;
  a process that ended, at the next start, `App: its process ended …`, `LastExits.kt`;
  docs/decisions/0014). `MessagesLayerState.storyPosting` makes opening anything else show it
  instead. To see Facebook's posting and failure screens without posting, hold every request of
  every DevTools target (`Fetch.enable`, pattern `*`) before Share, then fail them: the story's
  photo goes over HTTP. Not the feed's: m.facebook.com's Post goes over its WebSocket (a held test
  posted, 2026-11-02), and much of a post's photo only after Post, while its snackbar says
  "Uploading your post...": closed then, the app lost the post (2026-11-03). While either posts,
  `PostingBar` shows over the page (`Posting.current`); a posted story (`Posting.lastPosted`) gets a
  snackbar (once a story: not again from an activity created again) whose View, like its notification (`ACTION_VIEW_STORY`), opens `OWN_STORY_URL` in the
  layer, and Home reloads 30 s later if at its top (the feed's stories row is that slow), again every
  20 s while the row lacks the user's card (`STORIES_ROW_JS`: "View your story", English only; other
  languages get two reloads), and only once the app is on screen again (after an auto share it's away). `feed_posting.js`
  (document start, main view) wraps the page's WebSocket and reports a post posting from the tap
  on the composer's Post (the top row's button right of back) with a photo in it until its snackbar
  shows a second text ("Posted"; `bufferedAmount` was 0 long before it, and a post closed 2.6 s after
  Post was lost); `FeedPosting` keeps `PostingService` going meanwhile. Throttle with DevTools,
  which slows only connections opened after it's set (reload the page first); the emulator's own
  `network speed` (Wi-Fi off, cellular) stalled every load at any speed. `am start --eu` can't
  grant a gallery item or pass several files; serve test files through the app's own FileProvider
  instead.
- "Keep screen on" uses the host view's `keepScreenOn`, not the window flag the fullscreen
  host adds and clears.
- A PiP window stops growing at Android's largest PiP size (longest side about the screen's width
  less margins, every app alike): a 4:7 reel's window at about half the screen's width. The app's
  `setPictureInPictureParams` updates don't undo a user's resize (One UI 9 logs, `PipBoundsState`
  in SystemUI's `setBounds` lines). On the phone `sendevent` is denied, so pinch the PiP window in
  tests with `UiAutomation.injectInputEvent` (`MainActivityPipTest.resizePipWindow`: smaller, or
  bigger when it can't shrink, since Android remembers the last size); on the emulator
  `adb emu event send` with `ABS_MT_*` codes pinches too (positions 0-32767).
- A zoom the page takes in PiP outlives it: Chromium keeps the width the window showed when the
  window grows back. Leaving PiP resets the zoom (`PipEffects`, `pipExitZoomBy`). Facebook's
  `/videos/` pages (a Page's reel opened from the feed on the phone) showed zoomed out in PiP; the
  emulator account's open as `/reel/` and don't, so that case was only seen on the phone. Since the
  PiP window no longer narrows the page (`pipKeepsFullWidth`), both show unzoomed in PiP, the reel
  filling the window (read on the phone 2026-12-10, v1.58.6: 384x671 CSS px at scale 1, a Page's
  `/videos/` reel playing on and looping).
- In PiP Facebook can write the PiP window's size into a host-only session `vpd` cookie on
  `m.facebook.com`, which shadows the `.facebook.com` one, so later pages are laid out PiP-narrow
  (seen on the emulator after the PiP tests; WebView keeps session cookies across restarts).
  Since v1.35.19 the app expires that host-only cookie when PiP ends and whenever it comes back out
  of PiP (`MainActivity.dropPipViewportCookie`; a PiP window entered and left within a moment can
  end with no PiP callback). By hand: `Network.deleteCookies` over DevTools.
- m.facebook.com measures the window half a second after each resize, focus or blur (`ysb` in its
  GWT code) and draws every screen again when the width changed, unmounting a reel's `<video>`
  (seen 2026-12-10: PiP closed itself a second in). It skips that while the document is fullscreen
  or its `Env.vpdlen`/`Env.cssr` is set: PiP holds `Env.vpdlen` (`PIP_HOLD_PAGE_WIDTH_JS`, with the
  keep-playing guard) and gives the page its value back after.
- In PiP both WebViews keep their full-screen width (`pipKeepsFullWidth`, `ui/screens/PipFullWidth.kt`):
  measured at that width and the PiP window's shape, drawn scaled down into the window, so Facebook's
  page never sees the PiP window's width (its redraw above, the `vpd` cookie and the zoom below came
  from that width; their fixes stay as second guards). Chromium caps the page's visual viewport at
  the window's own height then (227 of 720 CSS px): focus mode's fit takes the layout viewport when
  the visual one is as wide. A WebView first laid out in PiP (a renderer replaced there) has no full
  width to keep and gets the window's.
- Facebook's video viewer re-lays out only on a real fullscreen transition
  (`fullscreenchange`), not on `resize`/`orientationchange`, and writes its
  widths into inline styles. Chromium ends HTML5 fullscreen by itself when
  PiP starts from landscape (see `PIP_HOLD_FULLSCREENCHANGE_JS`).

## Settings, permissions and strings

- The "new version" notice (`utils/NewVersion.kt`, docs/decisions/0015) never asks GitHub in a debug build
  (`NewVersion.asks`; its test turns it on, GitHub's answer stood in for by `latestTag`). To try it, build a
  release with an old `versionNameOverride` (1.60.0); don't leave a debug app built with an override on the
  emulator: the daily check's own build is then a downgrade and won't install.
- Every new settings key must be listed in `data/local/SettingsBackup.kt`, either as exported
  or in `NOT_EXPORTED` (developer options, device-specific state). `SettingsBackupTest`
  fails on a key in neither list.
- Camera and microphone go to web pages only through `webMediaGrant`
  (`utils/MediaPermissions.kt`, used by `onPermissionRequest` in `FilePicker.kt`): Facebook
  origins only, after the Android permission. Don't fall back to the library's grant-all.
- A page's file request (`onShowFileChooser` in `FilePicker.kt`) goes through
  `FileRequestEffects` (`ui/screens/FileRequests.kt`): Android's picker, or a choice first where
  the camera fits the input's `accept` (`captureKinds`). Every request must be answered
  (`onFiles` or `onCancel`), or the page's next one never comes. The app declares CAMERA, so
  Android refuses `ACTION_IMAGE_CAPTURE` without the permission held: ask for it first. In tests
  the picker and the camera app are answered by an `Instrumentation.ActivityMonitor`
  (`onStartActivity`, which also sees the camera's output file); `pm revoke` kills the app.
- `MainActivity` is a `FragmentActivity` because app lock uses `BiometricPrompt`.
- Words a page script shows (a label, a card) come from the app's strings: `pageStrings`
  (`utils/bundledScripts.kt`) sets `window.__astryxStrings` before the page scripts (the main view's
  bundle, built again when the app's language changes), and a script keeps an English word for a
  page without it (the fixed-page tests). A new one goes there, never `navigator.language`.
- New fork strings go in `brand_strings.xml`, `extra_strings.xml` or `privacy_strings.xml`
  (with a copy in every translated locale: `values-iw`, `-ar`, `-bn`, `-de`, `-es`, `-fr`,
  `-in`, `-it`, `-pl`, `-pt`, `-zh-rTW`), not upstream's `strings.xml`.

## Facebook behaviour, not ours

Verify against Chrome/Opera on the phone before "fixing" these: Reels can
re-pause a resumed video; finished videos auto-advance (and leave
fullscreen). A real landscape page is broken on Facebook's side (reel skip
on rotation, oversized still frame after leaving fullscreen), which is why
phones are held in portrait except during fullscreen video and while the
Messages layer is open (`appOrientation`). See Known
limitations in `FORK_CHANGES.md`.

## Repo housekeeping

- No duplicated code anywhere: app code, tests and live checks, workflows and scripts. Reuse or
  generalize what's there (`AppHarness`: `tapOn`, `pinch`, `screenBox`; the live checks' helpers
  such as `openFeed`, `loadInMain`, `scrollDown`; `.github/actions/avd` for the emulator setup)
  and read each diff for repeats before committing. This is a standing rule: apply it unasked,
  including to a variant of an existing function (delegate or add a parameter instead of a copy).

- Never spawn subagents (the Agent tool, any type) unless the owner explicitly asks for one in that
  request: do the reading, searching and checking with the session's own tools (2026-11-13).
- Plan files (`*_PLAN.md`) and `spike.log` are working notes; don't commit them.
- The `stats` branch is data-only (weekly release download counts written by
  `download-stats.yml`, and `badge.json`, the README's downloads total, by `download-badge.yml`);
  never merge it into `main`.
- On Windows, `git worktree remove` can fail with "Filename too long"; delete
  the folder with PowerShell, then `git worktree prune`.
- Every task ends with a cleanup, unasked (the owner, 2026-12-16), once its PR has merged or its
  work is done:
  - this checkout goes back to `main`, pulled;
  - the task's merged local branches are deleted (`git fetch -p`; `[gone]` in `git branch -vv`),
    and so are the worktrees it made;
  - an emulator it started is stopped, with no `qemu-system-*` left;
  - its `adb forward`s are removed;
  - its by-hand test drafts are discarded;
  - its done items come out of the session's notes.

  Leave what isn't the task's: the daily check's `../astryx-canary`, and another session's
  worktree or branch. Say in the closing message what was cleaned up and what was left, and why.

# Authorship and provenance (Astryxbook)

Follow the global authorship rules. Additions for this repo:

This is a fork of Materialbook. Upstream code belongs to its original authors under the upstream license.

- Before any work that touches licensing, read `LICENSE` and tell me which license applies.
- Never remove or change upstream copyright notices, license headers, or upstream's lines in the
  `LICENSE` file. Our own notice is added next to theirs, never in their place (LICENSE's sample
  notice: upstream's Nobook and Materialbook lines, then Astryxbook's), and an upstream change to
  `LICENSE` comes in as it is on merge.
- Changes from upstream are recorded in `FORK_CHANGES.md`, in its area's section. For each feature
  or significant change (for example picture-in-picture, the ads-removed variant), add a dated
  entry: what changed, which files, and the brief or decision record it came from. Older entries
  stay as they are.
- New files we write get a short header naming this project and the year they're written:
  `Astryxbook, 2026` (`2027` from January; a header keeps its year). It's the first comment line
  after any XML declaration or shebang, since those must come first; any description comment
  follows it:
  `// Astryxbook, 2026` in Kotlin and JS, `# Astryxbook, 2026` in PowerShell and shell,
  `<!-- Astryxbook, 2026 -->` in XML. Markdown files (briefs and decision records included) and
  files that can't hold a comment (JSON, binaries, images) get none.
- Briefs go in `docs/briefs/` and decision records in `docs/decisions/`, as the global rules say
  (both since 2026-12-19; earlier decisions aren't backfilled).
- PRs merge with a merge commit, never squash (since 2026-12-19): each commit, Ofir's and
  Claude's, stays separate, and the SHAs on `main` match what was reviewed in the PR. A rebase merge
  is acceptable (it keeps authors, author dates and trailers, changing only SHAs and committer
  dates), and is the one to use in a repo whose branch protection requires a linear history (this
  one's doesn't). Auto-versioning reads every commit's prefix since the last tag, so one `feat:`
  commit in a PR makes a minor release.
- In decision records, distinguish clearly between what we inherited from upstream and what we added.

These answers are Ofir's, 2026-12-19: `docs/decisions/0001-authorship-clashes.md`.
